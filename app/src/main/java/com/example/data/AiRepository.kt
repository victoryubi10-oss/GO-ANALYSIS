package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GoAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class MarketPredictionResult(
    val symbol: String,
    val timeframe: String,
    val bias: String, // BULLISH, BEARISH, NEUTRAL
    val confidencePercent: Int,
    val bullishProbability: Int,
    val bearishProbability: Int,
    val trendSummary: String,
    val supportLevels: String,
    val resistanceLevels: String,
    val entryScenario: String,
    val stopLossScenario: String,
    val takeProfitScenario: String,
    val riskRewardRatio: String,
    val reversalWarning: String,
    val shortTermOutlook: String,
    val longTermOutlook: String,
    val supportingData: String,
    val limitations: String,
    val timestampUtc: String,
)

class AiRepository {

    private val assistantSystemPrompt = content {
        text(
            "You are GO AI, the institutional financial intelligence assistant inside GO-ANALYSIS. " +
                "Cover Forex, Digital Asset analytics, Global Stocks (US, UK, Nigerian NGX, Europe, Asia), " +
                "Indices, Commodities, Real Estate, and Heavy Equipment/Physical Asset valuations. " +
                "Provide evidence-based, educational, balanced analysis with explicit risks and limitations. " +
                "Never guarantee profits, never give personalized regulated investment advice, and never fabricate live data or news. " +
                "Keep answers crisp, structured, and easy to scan on mobile."
        )
    }

    private val predictionSchema = Schema.obj(
        properties = mapOf(
            "bias" to Schema.enumeration(listOf("BULLISH", "BEARISH", "NEUTRAL")),
            "confidencePercent" to Schema.integer(description = "Analytical confidence between 20 and 85"),
            "bullishProbability" to Schema.integer(description = "Estimated bullish probability 0-100"),
            "bearishProbability" to Schema.integer(description = "Estimated bearish probability 0-100"),
            "trendSummary" to Schema.string(description = "Current trend identification"),
            "supportLevels" to Schema.string(description = "Key support zone levels"),
            "resistanceLevels" to Schema.string(description = "Key resistance zone levels"),
            "entryScenario" to Schema.string(description = "Illustrative educational entry scenario"),
            "stopLossScenario" to Schema.string(description = "Illustrative invalidation/stop-loss zone"),
            "takeProfitScenario" to Schema.string(description = "Illustrative target/take-profit zone"),
            "riskRewardRatio" to Schema.string(description = "Ratio such as 1:2.1"),
            "reversalWarning" to Schema.string(description = "Key reversal signal to monitor"),
            "shortTermOutlook" to Schema.string(description = "Short-term scenario summary"),
            "longTermOutlook" to Schema.string(description = "Long-term structural view"),
            "supportingData" to Schema.string(description = "Factors supporting this analysis"),
            "limitations" to Schema.string(description = "Explicit analytical limitations and risk disclaimer"),
        ),
    )

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private fun createPredictionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = assistantSystemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = predictionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val primaryPredictionModel by lazy { createPredictionModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackPredictionModel by lazy { createPredictionModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generatePrediction(
        asset: MarketAsset,
        timeframe: String,
    ): MarketPredictionResult {
        val prompt = buildString {
            appendLine("Generate a probability-based analytical market outlook for ${asset.symbol} (${asset.name}).")
            appendLine("Asset Class: ${asset.category.displayName} (${asset.exchangeOrRegion})")
            appendLine("Reference Price: ${asset.price} | 24h Move: ${asset.changePercent24h}%")
            appendLine("Volume/Yield: ${asset.volumeOrYieldLabel} | Valuation: ${asset.marketCapOrValuation}")
            appendLine("Sentiment Snapshot: ${asset.sentimentLabel} | Context: ${asset.overview}")
            appendLine("Timeframe Focus: $timeframe")
            if (asset.isPhysicalAsset) {
                appendLine("Note: This is a physical/non-exchange asset. Frame entry/SL/TP as valuation acquisition zone, downside impairment threshold, and target resale/yield band.")
            }
            appendLine("Do not guarantee profits. Clearly state analytical limitations.")
        }

        val jsonString = runWithFallback(primaryPredictionModel, fallbackPredictionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI prediction returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val rawBias = json.optString("bias", "NEUTRAL")
        val bias = if (rawBias in listOf("BULLISH", "BEARISH", "NEUTRAL")) rawBias else "NEUTRAL"
        val bull = json.optInt("bullishProbability", 50).coerceIn(0, 100)
        val bear = json.optInt("bearishProbability", 100 - bull).coerceIn(0, 100)
        val nowIso = java.text.SimpleDateFormat("MMM dd, yyyy HH:mm 'UTC'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date())

        return MarketPredictionResult(
            symbol = asset.symbol,
            timeframe = timeframe,
            bias = bias,
            confidencePercent = json.optInt("confidencePercent", 62).coerceIn(20, 85),
            bullishProbability = bull,
            bearishProbability = bear,
            trendSummary = json.optString("trendSummary", "Mixed trend structure"),
            supportLevels = json.optString("supportLevels", "Monitor recent swing low"),
            resistanceLevels = json.optString("resistanceLevels", "Monitor recent swing high"),
            entryScenario = json.optString("entryScenario", "Wait for confirmation"),
            stopLossScenario = json.optString("stopLossScenario", "Below structural support"),
            takeProfitScenario = json.optString("takeProfitScenario", "Near primary resistance"),
            riskRewardRatio = json.optString("riskRewardRatio", "1:1.8"),
            reversalWarning = json.optString("reversalWarning", "Watch volume divergence and macro events."),
            shortTermOutlook = json.optString("shortTermOutlook", "Range-bound pending catalyst."),
            longTermOutlook = json.optString("longTermOutlook", "Structural drivers remain key."),
            supportingData = json.optString("supportingData", "Reference price action, volatility, and macro context."),
            limitations = json.optString(
                "limitations",
                "Educational, probability-based analysis based on reference snapshot data. Does not guarantee future returns.",
            ),
            timestampUtc = nowIso,
        )
    }

    suspend fun summarizeNewsImpact(
        article: FinancialNewsArticle,
        onStreamChunk: (String) -> Unit,
    ): String {
        val prompt = """
            Provide a concise institutional summary and cross-asset market impact analysis for this news headline.
            Source: ${article.source} (${article.date}, ${article.timeUtc})
            Category: ${article.category} | Related Asset: ${article.relatedAsset}
            Headline: ${article.headline}
            Summary: ${article.summary}
            Include: (1) Core Takeaway, (2) Potential Bullish/Bearish Channel Impact, (3) Key Risk to Watch.
            Do not fabricate facts beyond the provided summary and general macroeconomic mechanics.
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamGoAiReply(
        history: List<Content>,
        userPrompt: String,
        portfolioContext: String,
        onStreamChunk: (String) -> Unit,
    ): String {
        val enrichedPrompt = if (history.isEmpty()) {
            "[Context: $portfolioContext]\n\nUser Question: $userPrompt"
        } else {
            userPrompt
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
