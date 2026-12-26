package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

enum class AssetCategory(val displayName: String, val shortLabel: String) {
    FOREX("Forex", "FX"),
    CRYPTO("Digital Assets", "Crypto"),
    STOCKS("Global Stocks", "Stocks"),
    INDICES("Indices", "Indices"),
    COMMODITIES("Commodities", "Cmdty"),
    REAL_ESTATE("Real Estate", "Property"),
    EQUIPMENT("Physical Assets", "Assets");

    val isExchangeInstrument: Boolean
        get() = this != REAL_ESTATE && this != EQUIPMENT

    companion object {
        fun fromRaw(raw: String): AssetCategory =
            entries.firstOrNull { it.name == raw } ?: STOCKS
    }
}

enum class PlanTier(val label: String) {
    FREE("Free"),
    PRO("Pro"),
    PREMIUM("Premium");

    companion object {
        fun fromRaw(raw: String): PlanTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val planTier: String = "FREE",
    val virtualCash: Double = 100000.0,
    val twoFactorEnabled: Boolean = false,
    val kycStatus: String = "VERIFIED_DEMO",
    val darkThemeEnabled: Boolean = true,
    val riskDisclosureAccepted: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val symbol: String = "",
    val name: String = "",
    val category: String = "FOREX",
    val targetAlertPrice: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DemoPosition(
    @DocumentId val id: String = "",
    val symbol: String = "",
    val name: String = "",
    val category: String = "FOREX",
    val side: String = "BUY",
    val orderType: String = "MARKET",
    val quantity: Double = 0.0,
    val entryPrice: Double = 0.0,
    val stopLoss: Double? = null,
    val takeProfit: Double? = null,
    val status: String = "OPEN",
    val realizedPnl: Double? = null,
    val simulationMode: String = "PAPER_DEMO",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CalendarAlert(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val title: String = "",
    val currency: String = "USD",
    val eventTime: String = "",
    val importance: String = "HIGH",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedPrediction(
    @DocumentId val id: String = "",
    val symbol: String = "",
    val timeframe: String = "4H",
    val bias: String = "NEUTRAL",
    val confidencePercent: Int = 50,
    val entryScenario: String = "",
    val stopLossScenario: String = "",
    val takeProfitScenario: String = "",
    val riskRewardRatio: String = "",
    val summary: String = "",
    val limitations: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val proMonthlyUsd: Double = 29.0,
    val premiumMonthlyUsd: Double = 79.0,
    val liveTradingEnabled: Boolean = false,
    val aiEngineStatus: String = "OPERATIONAL",
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val updatedBy: String = "",
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val details: String = "",
    val severity: String = "INFO",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

/**
 * Generates a Firestore-safe document ID matching ^[a-zA-Z0-9_\-]+$ (1..128 chars).
 */
fun String.toSafeDocId(): String =
    this.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "item" }
