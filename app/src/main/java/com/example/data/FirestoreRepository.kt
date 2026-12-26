package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access cloud data.")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    // --- USER PROFILE ---

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(uid, OperationType.GET, path),
        )
    }

    suspend fun ensureProfileExists(displayName: String, email: String?): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.ifBlank { "GO Investor" }.take(100)
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.take(150),
                    "planTier" to "FREE",
                    "virtualCash" to 100000.0,
                    "twoFactorEnabled" to false,
                    "kycStatus" to "VERIFIED_DEMO",
                    "darkThemeEnabled" to true,
                    "riskDisclosureAccepted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
                logAudit("ACCOUNT_INITIALIZED", "Created paper trading profile with $100,000 virtual capital", "INFO")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(updates: Map<String, Any?>): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val clean = updates.filterValues { it != null }.toMutableMap()
            clean["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(clean).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- WATCHLIST ---

    fun observeWatchlist(): Flow<List<WatchlistItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/watchlist"
        emitAll(
            db.collection("users").document(uid).collection("watchlist")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WatchlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path),
        )
    }

    suspend fun toggleWatchlist(asset: MarketAsset, isCurrentlySaved: Boolean): Result<Boolean> {
        val docId = asset.symbol.toSafeDocId()
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/watchlist/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("watchlist").document(docId)
            if (isCurrentlySaved) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf<String, Any>(
                    "symbol" to asset.symbol.take(32),
                    "name" to asset.name.take(120),
                    "category" to asset.category.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SIMULATED DEMO POSITIONS ---

    fun observePositions(): Flow<List<DemoPosition>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/positions"
        emitAll(
            db.collection("users").document(uid).collection("positions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DemoPosition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path),
        )
    }

    suspend fun placeDemoOrder(
        asset: MarketAsset,
        side: String,
        orderType: String,
        quantity: Double,
        entryPrice: Double,
        stopLoss: Double?,
        takeProfit: Double?,
        currentVirtualCash: Double,
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/positions"
        return try {
            val uid = requireUserId()
            require(quantity > 0.0 && quantity <= 1_000_000.0) { "Quantity must be between 0 and 1,000,000." }
            require(entryPrice > 0.0 && entryPrice <= 100_000_000.0) { "Entry price must be positive." }
            val orderStatus = if (orderType == "MARKET") "OPEN" else "PENDING"
            val docRef = db.collection("users").document(uid).collection("positions").document()
            val payload = mutableMapOf<String, Any?>(
                "symbol" to asset.symbol.take(32),
                "name" to asset.name.take(120),
                "category" to asset.category.name,
                "side" to if (side == "SELL") "SELL" else "BUY",
                "orderType" to if (orderType in listOf("MARKET", "LIMIT", "STOP")) orderType else "MARKET",
                "quantity" to quantity,
                "entryPrice" to entryPrice,
                "stopLoss" to stopLoss?.takeIf { it > 0.0 },
                "takeProfit" to takeProfit?.takeIf { it > 0.0 },
                "status" to orderStatus,
                "simulationMode" to "PAPER_DEMO",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()

            val notionalReserve = (quantity * entryPrice).coerceAtMost(currentVirtualCash)
            val newCash = (currentVirtualCash - notionalReserve * 0.1).coerceAtLeast(0.0)
            updateProfileFields(mapOf("virtualCash" to newCash))
            logAudit(
                action = "PAPER_ORDER_CREATED",
                details = "Simulated $orderType $side ${"%.2f".format(quantity)} ${asset.symbol} @ ${"%.4f".format(entryPrice)}",
                severity = "INFO",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeDemoPosition(
        position: DemoPosition,
        currentMarketPrice: Double,
        currentVirtualCash: Double,
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/positions/${position.id}"
        return try {
            val uid = requireUserId()
            require(position.id.isNotBlank()) { "Invalid position ID." }
            require(position.status != "CLOSED") { "Position is already closed." }
            val diff = if (position.side == "BUY") {
                currentMarketPrice - position.entryPrice
            } else {
                position.entryPrice - currentMarketPrice
            }
            val pnl = (diff * position.quantity).coerceIn(-99_000_000.0, 99_000_000.0)
            val docRef = db.collection("users").document(uid).collection("positions").document(position.id)
            docRef.update(
                mapOf(
                    "status" to "CLOSED",
                    "realizedPnl" to pnl,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            val marginReturn = (position.quantity * position.entryPrice) * 0.1
            val updatedCash = (currentVirtualCash + marginReturn + pnl).coerceIn(0.0, 100_000_000.0)
            updateProfileFields(mapOf("virtualCash" to updatedCash))
            logAudit(
                action = "PAPER_ORDER_CLOSED",
                details = "Closed ${position.symbol} (${position.side}) PnL: ${"%.2f".format(pnl)} USD",
                severity = "INFO",
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ECONOMIC CALENDAR ALERTS ---

    fun observeAlerts(): Flow<List<CalendarAlert>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/alerts"
        emitAll(
            db.collection("users").document(uid).collection("alerts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CalendarAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path),
        )
    }

    suspend fun toggleCalendarAlert(event: EconomicEvent, existingAlert: CalendarAlert?): Result<Boolean> {
        val docId = event.id.toSafeDocId()
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/alerts/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("alerts").document(docId)
            if (existingAlert == null) {
                val payload = mapOf<String, Any>(
                    "eventId" to event.id.take(64),
                    "title" to event.title.take(160),
                    "currency" to event.currency.take(16),
                    "eventTime" to "${event.date} ${event.timeUtc}".take(64),
                    "importance" to event.importance,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(true)
            } else {
                val nextState = !existingAlert.active
                docRef.update(
                    mapOf(
                        "active" to nextState,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                Result.success(nextState)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SAVED AI PREDICTIONS ---

    fun observePredictions(): Flow<List<SavedPrediction>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/predictions"
        emitAll(
            db.collection("users").document(uid).collection("predictions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedPrediction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path),
        )
    }

    suspend fun savePrediction(prediction: SavedPrediction): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/predictions"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("predictions").document()
            val payload = mapOf<String, Any>(
                "symbol" to prediction.symbol.take(32),
                "timeframe" to prediction.timeframe.take(16),
                "bias" to if (prediction.bias in listOf("BULLISH", "BEARISH", "NEUTRAL")) prediction.bias else "NEUTRAL",
                "confidencePercent" to prediction.confidencePercent.coerceIn(0, 100),
                "entryScenario" to prediction.entryScenario.ifBlank { "Market watch" }.take(160),
                "stopLossScenario" to prediction.stopLossScenario.ifBlank { "Review volatility" }.take(160),
                "takeProfitScenario" to prediction.takeProfitScenario.ifBlank { "Key resistance" }.take(160),
                "riskRewardRatio" to prediction.riskRewardRatio.ifBlank { "1:1.5" }.take(40),
                "summary" to prediction.summary.ifBlank { "Analytical scenario saved." }.take(2000),
                "limitations" to prediction.limitations.ifBlank { "Probabilistic analysis; not financial advice." }.take(800),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            logAudit("AI_PREDICTION_SAVED", "Saved ${prediction.timeframe} outlook for ${prediction.symbol}", "INFO")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- PLATFORM CONFIG (Admin writable, all signed-in readable) ---

    fun observePlatformConfig(): Flow<PlatformConfig?> = flow {
        val uid = requireUserId()
        val path = "platform_config/global"
        emitAll(
            db.collection("platform_config").document("global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(uid, OperationType.GET, path),
        )
    }

    suspend fun updatePlatformConfig(
        proMonthlyUsd: Double,
        premiumMonthlyUsd: Double,
        aiEngineStatus: String,
    ): Result<Unit> {
        val path = "platform_config/global"
        return try {
            val uid = requireUserId()
            val payload = mapOf<String, Any>(
                "proMonthlyUsd" to proMonthlyUsd.coerceIn(0.0, 10000.0),
                "premiumMonthlyUsd" to premiumMonthlyUsd.coerceIn(0.0, 10000.0),
                "liveTradingEnabled" to false, // Regulatory lock
                "aiEngineStatus" to if (aiEngineStatus in listOf("OPERATIONAL", "DEGRADED", "MAINTENANCE")) aiEngineStatus else "OPERATIONAL",
                "updatedAt" to FieldValue.serverTimestamp(),
                "updatedBy" to uid.take(128),
            )
            db.collection("platform_config").document("global").set(payload).await()
            logAudit("ADMIN_CONFIG_UPDATED", "Updated tier pricing Pro=$$proMonthlyUsd, Premium=$$premiumMonthlyUsd", "SECURITY")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- AUDIT LOGS (Owner-filtered query matching rules) ---

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        val path = "audit_logs"
        emitAll(
            db.collection("audit_logs")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path),
        )
    }

    suspend fun logAudit(action: String, details: String, severity: String): Result<Unit> {
        val path = "audit_logs"
        return try {
            val uid = requireUserId()
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "action" to action.take(80),
                "details" to details.take(400),
                "severity" to if (severity in listOf("INFO", "WARNING", "SECURITY")) severity else "INFO",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("audit_logs").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
