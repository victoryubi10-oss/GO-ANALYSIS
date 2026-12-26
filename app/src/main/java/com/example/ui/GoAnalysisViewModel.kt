package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AuditLog
import com.example.data.CalendarAlert
import com.example.data.DemoPosition
import com.example.data.EconomicEvent
import com.example.data.FinancialNewsArticle
import com.example.data.FirestoreRepository
import com.example.data.LiveMarketRepository
import com.example.data.MarketAsset
import com.example.data.MarketCatalog
import com.example.data.MarketPredictionResult
import com.example.data.PlatformConfig
import com.example.data.SavedPrediction
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false,
)

class GoAnalysisViewModel(
    private val firestoreRepository: FirestoreRepository,
    private val aiRepository: AiRepository,
    private val liveMarketRepository: LiveMarketRepository = LiveMarketRepository(),
) : ViewModel() {

    private fun <T> Flow<T>.asUiStateFlow(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: "Unable to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        firestoreRepository.observeProfile().asUiStateFlow()

    val watchlistState: StateFlow<UiState<List<WatchlistItem>>> =
        firestoreRepository.observeWatchlist().asUiStateFlow()

    val positionsState: StateFlow<UiState<List<DemoPosition>>> =
        firestoreRepository.observePositions().asUiStateFlow()

    val alertsState: StateFlow<UiState<List<CalendarAlert>>> =
        firestoreRepository.observeAlerts().asUiStateFlow()

    val predictionsState: StateFlow<UiState<List<SavedPrediction>>> =
        firestoreRepository.observePredictions().asUiStateFlow()

    val platformConfigState: StateFlow<UiState<PlatformConfig?>> =
        firestoreRepository.observePlatformConfig().asUiStateFlow()

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        firestoreRepository.observeAuditLogs().asUiStateFlow()

    // Status snackbar message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Selected asset for prediction or detail navigation
    private val _selectedPredictionSymbol = MutableStateFlow("EUR/USD")
    val selectedPredictionSymbol: StateFlow<String> = _selectedPredictionSymbol.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow("4H")
    val selectedTimeframe: StateFlow<String> = _selectedTimeframe.asStateFlow()

    private val _predictionResult = MutableStateFlow<UiState<MarketPredictionResult>?>(null)
    val predictionResult: StateFlow<UiState<MarketPredictionResult>?> = _predictionResult.asStateFlow()

    // GO AI Multi-turn Chat
    private val chatHistory = mutableListOf<Content>()
    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Welcome to GO AI. Ask me about Forex pairs, global equities, commodities, real estate yields, economic announcements, or your paper portfolio.",
            ),
        ),
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    // News AI Summaries keyed by articleId
    private val _newsSummaries = MutableStateFlow<Map<String, UiState<String>>>(emptyMap())
    val newsSummaries: StateFlow<Map<String, UiState<String>>> = _newsSummaries.asStateFlow()

    val isCurrentUserAdmin: Boolean
        get() {
            val user = Firebase.auth.currentUser
            return user?.email == "victoryubi10@gmail.com" && user.isEmailVerified
        }

    // Live Market Feed State
    private val _marketAssets = MutableStateFlow(MarketCatalog.assets)
    val marketAssets: StateFlow<List<MarketAsset>> = _marketAssets.asStateFlow()

    private val _liveSymbols = MutableStateFlow<Set<String>>(emptySet())
    val liveSymbols: StateFlow<Set<String>> = _liveSymbols.asStateFlow()

    private val _feedStatusMessage = MutableStateFlow("Reference snapshot ready")
    val feedStatusMessage: StateFlow<String> = _feedStatusMessage.asStateFlow()

    private val _isRefreshingFeed = MutableStateFlow(false)
    val isRefreshingFeed: StateFlow<Boolean> = _isRefreshingFeed.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null) {
                firestoreRepository.ensureProfileExists(
                    displayName = user.displayName ?: "GO Investor",
                    email = user.email,
                )
            }
        }
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500L)
            refreshLiveQuotes(silent = true)
        }
    }

    fun refreshLiveQuotes(silent: Boolean = false) {
        if (_isRefreshingFeed.value) return
        _isRefreshingFeed.value = true
        viewModelScope.launch {
            try {
                val snapshot = liveMarketRepository.fetchMergedSnapshot()
                _marketAssets.value = snapshot.assets
                _liveSymbols.value = snapshot.liveSymbols
                _feedStatusMessage.value = snapshot.feedMessage
                if (!silent) {
                    _toastMessage.value = snapshot.feedMessage
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("GoAiVM", "Live feed refresh failed: ${e.message}")
                if (!silent) _toastMessage.value = "Using reference snapshots"
            } finally {
                _isRefreshingFeed.value = false
            }
        }
    }

    fun findLiveAsset(symbol: String): MarketAsset? =
        _marketAssets.value.firstOrNull { it.symbol == symbol }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun selectPredictionAsset(symbol: String) {
        _selectedPredictionSymbol.value = symbol
    }

    fun selectTimeframe(tf: String) {
        _selectedTimeframe.value = tf
    }

    fun toggleWatchlist(asset: MarketAsset, isSaved: Boolean) {
        viewModelScope.launch {
            firestoreRepository.toggleWatchlist(asset, isSaved)
                .onSuccess { added ->
                    _toastMessage.value = if (added) {
                        "${asset.symbol} added to watchlist"
                    } else {
                        "${asset.symbol} removed from watchlist"
                    }
                }
                .onFailure {
                    _toastMessage.value = "Watchlist update failed: ${it.localizedMessage}"
                }
        }
    }

    fun placeDemoOrder(
        asset: MarketAsset,
        side: String,
        orderType: String,
        quantity: Double,
        entryPrice: Double,
        stopLoss: Double?,
        takeProfit: Double?,
    ) {
        viewModelScope.launch {
            val currentCash = (profileState.value as? UiState.Success)?.data?.virtualCash ?: 100000.0
            firestoreRepository.placeDemoOrder(
                asset = asset,
                side = side,
                orderType = orderType,
                quantity = quantity,
                entryPrice = entryPrice,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                currentVirtualCash = currentCash,
            ).onSuccess {
                _toastMessage.value = "Simulated $orderType $side order submitted for ${asset.symbol}"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to submit demo order"
            }
        }
    }

    fun closePosition(position: DemoPosition) {
        viewModelScope.launch {
            val liveAsset = findLiveAsset(position.symbol)
            val closePrice = liveAsset?.price ?: position.entryPrice
            val currentCash = (profileState.value as? UiState.Success)?.data?.virtualCash ?: 100000.0
            firestoreRepository.closeDemoPosition(position, closePrice, currentCash)
                .onSuccess {
                    _toastMessage.value = "Closed simulated ${position.symbol} position"
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Unable to close position"
                }
        }
    }

    fun toggleCalendarAlert(event: EconomicEvent, existing: CalendarAlert?) {
        viewModelScope.launch {
            firestoreRepository.toggleCalendarAlert(event, existing)
                .onSuccess { active ->
                    _toastMessage.value = if (active) "Alert enabled for ${event.title}" else "Alert paused for ${event.title}"
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Could not update alert"
                }
        }
    }

    fun updatePlanTier(tier: String) {
        viewModelScope.launch {
            firestoreRepository.updateProfileFields(mapOf("planTier" to tier))
                .onSuccess {
                    firestoreRepository.logAudit("SUBSCRIPTION_PREVIEW", "Switched simulated tier to $tier", "INFO")
                    _toastMessage.value = "Plan preview switched to $tier"
                }
                .onFailure {
                    _toastMessage.value = "Could not switch plan"
                }
        }
    }

    fun toggleThemePreference(enableDark: Boolean) {
        viewModelScope.launch {
            firestoreRepository.updateProfileFields(mapOf("darkThemeEnabled" to enableDark))
        }
    }

    fun toggleTwoFactor(enable: Boolean) {
        viewModelScope.launch {
            firestoreRepository.updateProfileFields(mapOf("twoFactorEnabled" to enable))
                .onSuccess {
                    firestoreRepository.logAudit(
                        "SECURITY_2FA_UPDATED",
                        if (enable) "Enabled 2FA verification preference" else "Disabled 2FA verification preference",
                        "SECURITY",
                    )
                    _toastMessage.value = if (enable) "2FA preference enabled" else "2FA preference disabled"
                }
        }
    }

    fun updateAdminConfig(proUsd: Double, premiumUsd: Double, aiStatus: String) {
        viewModelScope.launch {
            firestoreRepository.updatePlatformConfig(proUsd, premiumUsd, aiStatus)
                .onSuccess {
                    _toastMessage.value = "Platform configuration saved"
                }
                .onFailure {
                    _toastMessage.value = "Admin update failed: ${it.localizedMessage}"
                }
        }
    }

    fun runAiPrediction(asset: MarketAsset, timeframe: String) {
        _selectedPredictionSymbol.value = asset.symbol
        _selectedTimeframe.value = timeframe
        _predictionResult.value = UiState.Loading
        viewModelScope.launch {
            try {
                val result = aiRepository.generatePrediction(asset, timeframe)
                _predictionResult.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e("GoAiVM", "Prediction timed out", e)
                _predictionResult.value = UiState.Error("Analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GoAiVM", "Prediction failed", e)
                _predictionResult.value = UiState.Error(
                    e.localizedMessage ?: "AI analysis failed. Check connectivity or App Check.",
                )
            }
        }
    }

    fun savePredictionReport(result: MarketPredictionResult) {
        viewModelScope.launch {
            val doc = SavedPrediction(
                symbol = result.symbol,
                timeframe = result.timeframe,
                bias = result.bias,
                confidencePercent = result.confidencePercent,
                entryScenario = result.entryScenario,
                stopLossScenario = result.stopLossScenario,
                takeProfitScenario = result.takeProfitScenario,
                riskRewardRatio = result.riskRewardRatio,
                summary = "${result.trendSummary} ${result.shortTermOutlook}",
                limitations = result.limitations,
            )
            firestoreRepository.savePrediction(doc)
                .onSuccess { _toastMessage.value = "Saved ${result.symbol} AI report" }
                .onFailure { _toastMessage.value = "Could not save report" }
        }
    }

    fun summarizeNews(article: FinancialNewsArticle) {
        _newsSummaries.value = _newsSummaries.value + (article.id to UiState.Loading)
        viewModelScope.launch {
            try {
                val final = aiRepository.summarizeNewsImpact(article) { partial ->
                    _newsSummaries.value = _newsSummaries.value + (article.id to UiState.Success(partial))
                }
                if (final.isBlank()) {
                    _newsSummaries.value = _newsSummaries.value + (article.id to UiState.Error("Empty summary returned."))
                }
            } catch (e: TimeoutCancellationException) {
                _newsSummaries.value = _newsSummaries.value + (article.id to UiState.Error("Summary timed out. Tap to retry."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GoAiVM", "News summary failed", e)
                _newsSummaries.value = _newsSummaries.value + (
                    article.id to UiState.Error(e.localizedMessage ?: "Failed to summarize article.")
                )
            }
        }
    }

    fun sendGoAiMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isChatStreaming.value) return

        val userMsgId = "u_${System.currentTimeMillis()}"
        val botMsgId = "m_${System.currentTimeMillis()}"
        _chatMessages.value = _chatMessages.value + ChatMessage(userMsgId, isUser = true, text = prompt) +
            ChatMessage(botMsgId, isUser = false, text = "Analyzing global markets...")
        _isChatStreaming.value = true

        val openPositions = (positionsState.value as? UiState.Success)?.data
            ?.filter { it.status == "OPEN" }
            ?.joinToString(", ") { "${it.side} ${it.quantity} ${it.symbol}" }
            .orEmpty()
        val portfolioContext = if (openPositions.isBlank()) {
            "User holds $100,000 simulated paper cash with no open demo positions."
        } else {
            "Open simulated paper positions: $openPositions."
        }

        viewModelScope.launch {
            try {
                val reply = aiRepository.streamGoAiReply(
                    history = chatHistory.toList(),
                    userPrompt = prompt,
                    portfolioContext = portfolioContext,
                ) { partial ->
                    _chatMessages.value = _chatMessages.value.map {
                        if (it.id == botMsgId) it.copy(text = partial, isError = false) else it
                    }
                }
                if (reply.isNotBlank()) {
                    chatHistory.add(content("user") { text(prompt) })
                    chatHistory.add(content("model") { text(reply) })
                } else {
                    _chatMessages.value = _chatMessages.value.map {
                        if (it.id == botMsgId) it.copy(text = "No response received from GO AI.", isError = true) else it
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _chatMessages.value = _chatMessages.value.map {
                    if (it.id == botMsgId) it.copy(text = "GO AI request timed out. Please try again.", isError = true) else it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GoAiVM", "GO AI chat error", e)
                _chatMessages.value = _chatMessages.value.map {
                    if (it.id == botMsgId) {
                        it.copy(text = e.localizedMessage ?: "GO AI encountered an error.", isError = true)
                    } else it
                }
            } finally {
                _isChatStreaming.value = false
            }
        }
    }
}
