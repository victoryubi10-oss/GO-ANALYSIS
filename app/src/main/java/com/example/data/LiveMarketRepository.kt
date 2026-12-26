package com.example.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class LiveMarketSnapshot(
    val assets: List<MarketAsset>,
    val liveSymbols: Set<String>,
    val lastUpdatedUtc: String?,
    val feedMessage: String,
)

/**
 * Fetches live, no-key public reference quotes for Forex (open.er-api.com) and
 * Digital Asset Market Intelligence (CoinGecko simple price endpoint).
 * Non-covered assets remain clearly marked as reference snapshots.
 */
class LiveMarketRepository(
    providedClient: OkHttpClient? = null,
) {
    private val client: OkHttpClient by lazy {
        providedClient ?: OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }
    private val tag = "LiveMarketRepo"

    suspend fun fetchMergedSnapshot(): LiveMarketSnapshot = withContext(Dispatchers.IO) {
        val updatedPrices = mutableMapOf<String, Pair<Double, Double?>>() // symbol -> (price, 24hChange?)
        val errors = mutableListOf<String>()

        // 1. Live Forex reference rates relative to USD
        try {
            val req = Request.Builder()
                .url("https://open.er-api.com/v6/latest/USD")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val rates = json.optJSONObject("rates")
                    if (rates != null) {
                        val eur = rates.optDouble("EUR", 0.0)
                        val gbp = rates.optDouble("GBP", 0.0)
                        val jpy = rates.optDouble("JPY", 0.0)
                        val ngn = rates.optDouble("NGN", 0.0)
                        if (eur > 0.0) updatedPrices["EUR/USD"] = (1.0 / eur) to null
                        if (gbp > 0.0) updatedPrices["GBP/USD"] = (1.0 / gbp) to null
                        if (jpy > 0.0) updatedPrices["USD/JPY"] = jpy to null
                        if (ngn > 0.0) updatedPrices["USD/NGN"] = ngn to null
                        if (eur > 0.0 && gbp > 0.0) updatedPrices["EUR/GBP"] = (gbp / eur) to null
                    }
                } else {
                    errors.add("FX feed HTTP ${resp.code}")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(tag, "FX feed fetch failed: ${e.message}")
            errors.add("FX feed unavailable")
        }

        // 2. Live Digital Asset informational reference quotes (read-only analytics)
        try {
            val req = Request.Builder()
                .url("https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana&vs_currencies=usd&include_24hr_change=true")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    json.optJSONObject("bitcoin")?.let {
                        val p = it.optDouble("usd", 0.0)
                        val ch = it.optDouble("usd_24h_change", Double.NaN).takeIf { c -> !c.isNaN() }
                        if (p > 0.0) updatedPrices["BTC/USD"] = p to ch
                    }
                    json.optJSONObject("ethereum")?.let {
                        val p = it.optDouble("usd", 0.0)
                        val ch = it.optDouble("usd_24h_change", Double.NaN).takeIf { c -> !c.isNaN() }
                        if (p > 0.0) updatedPrices["ETH/USD"] = p to ch
                    }
                    json.optJSONObject("solana")?.let {
                        val p = it.optDouble("usd", 0.0)
                        val ch = it.optDouble("usd_24h_change", Double.NaN).takeIf { c -> !c.isNaN() }
                        if (p > 0.0) updatedPrices["SOL/USD"] = p to ch
                    }
                } else {
                    errors.add("Crypto ref HTTP ${resp.code}")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(tag, "Crypto reference fetch failed: ${e.message}")
            errors.add("Crypto ref unavailable")
        }

        val mergedAssets = MarketCatalog.assets.map { base ->
            val live = updatedPrices[base.symbol]
            if (live != null) {
                val (newPrice, newChange) = live
                val nextSpark = base.sparkline.drop(1) + newPrice.toFloat()
                base.copy(
                    price = newPrice,
                    changePercent24h = newChange ?: base.changePercent24h,
                    sparkline = nextSpark,
                )
            } else {
                base
            }
        }

        val timestamp = if (updatedPrices.isNotEmpty()) {
            SimpleDateFormat("HH:mm 'UTC'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date())
        } else {
            null
        }

        val message = when {
            updatedPrices.isNotEmpty() && errors.isEmpty() ->
                "Live FX & digital asset feeds synced ($timestamp)"
            updatedPrices.isNotEmpty() ->
                "Partial live sync: ${updatedPrices.size} feeds updated ($timestamp)"
            else ->
                "Showing reference snapshots (${errors.firstOrNull() ?: "offline"})"
        }

        LiveMarketSnapshot(
            assets = mergedAssets,
            liveSymbols = updatedPrices.keys,
            lastUpdatedUtc = timestamp,
            feedMessage = message,
        )
    }
}
