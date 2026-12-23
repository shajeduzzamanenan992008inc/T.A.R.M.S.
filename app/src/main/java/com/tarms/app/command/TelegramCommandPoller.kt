package com.tarms.app.command

import android.content.Context
import android.util.Log
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.TelegramLanguagePreference
import com.tarms.app.domain.model.TelegramResponseStyle
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.AnswerCallbackQueryRequestDto
import com.tarms.app.networking.dto.EditMessageTextRequestDto
import com.tarms.app.networking.dto.InlineKeyboardMarkupDto
import com.tarms.app.networking.dto.SendMessageRequestDto
import com.tarms.app.networking.dto.TelegramApiResponse
import com.tarms.app.networking.dto.TelegramCallbackQueryDto
import com.tarms.app.networking.dto.TelegramMessageDto
import com.tarms.app.presentation.brand.TARMSBrandSystem
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

enum class TelegramAvailabilityState {
    ONLINE,
    CONNECTING,
    RECONNECTING,
    OFFLINE,
    DEGRADED,
    RECOVERING,
}

data class TelegramHealthSnapshot(
    val availabilityState: TelegramAvailabilityState = TelegramAvailabilityState.OFFLINE,
    val lastSuccessfulUpdateEpochMs: Long? = null,
    val lastSuccessfulDeliveryEpochMs: Long? = null,
    val uptimeStartedEpochMs: Long? = null,
    val pendingRepliesCount: Int = 0,
    val totalRetryCount: Long = 0L,
    val consecutiveFailures: Int = 0,
    val networkAvailable: Boolean? = null,
    val isPollingActive: Boolean = false,
    val lastErrorCategory: SmartErrorCategory? = null,
    val recoveryStatus: String = "Standby",
) {
    /** Overflow-safe elapsed runtime in milliseconds using monotonic-safe clamping; never negative or fabricated. */
    fun continuousRuntimeMs(nowEpochMs: Long): Long? {
        val start = uptimeStartedEpochMs ?: return null
        if (nowEpochMs < start) return 0L
        return nowEpochMs - start
    }
}

data class PollerStatus(
    val isListening: Boolean = false,
    val lastUpdateId: Long? = null,
    val lastPollError: String? = null,
    val commandsProcessed: Int = 0,
    val pendingRepliesCount: Int = 0,
    val callbacksHandled: Int = 0,
    val voiceNoticesSent: Int = 0,
    val voiceCommandsExecuted: Int = 0,
    val repliesDelivered: Int = 0,
    val repliesFailed: Int = 0,
    val permanentReplyFailures: Int = 0,
    val lastReplyError: String? = null,
    val lastDeliveryStatus: String? = null,
    val availabilityState: TelegramAvailabilityState = TelegramAvailabilityState.OFFLINE,
    val lastSuccessfulUpdateEpochMs: Long? = null,
    val lastSuccessfulDeliveryEpochMs: Long? = null,
    val totalRetryCount: Long = 0L,
    val consecutiveFailures: Int = 0,
    val networkAvailable: Boolean? = null,
    val uptimeStartedEpochMs: Long? = null,
)

enum class TelegramDeliveryStage {
    COMMAND_RECEIVED,
    AUTH_RESULT,
    PIPELINE_RESULT,
    REPLY_SEND_ATTEMPT,
    REPLY_API_RESPONSE,
    REPLY_HTML_FALLBACK,
    REPLY_DELIVERED,
    REPLY_ENQUEUED,
    REPLY_RETRY_SCHEDULED,
    REPLY_PERMANENT_FAILURE,
}

data class TelegramDeliveryEvent(
    val stage: TelegramDeliveryStage,
    val commandId: String,
    val timestampEpochMs: Long,
    val detail: String,
    val httpCode: Int? = null,
    val apiErrorCode: Int? = null,
)

internal data class TelegramDeliveryResult(
    val delivered: Boolean,
    val httpCode: Int? = null,
    val apiErrorCode: Int? = null,
    val apiErrorDescription: String? = null,
    val usedPlainFallback: Boolean = false,
    val error: String? = null,
    val messageId: Long? = null,
    val retryAfterMs: Long? = null,
) {
    val summary: String
        get() = when {
            delivered && usedPlainFallback -> "Delivered (plain-text fallback)"
            delivered -> "Delivered"
            !error.isNullOrBlank() -> error
            apiErrorCode != null && !apiErrorDescription.isNullOrBlank() ->
                "Telegram API error $apiErrorCode: $apiErrorDescription"
            !apiErrorDescription.isNullOrBlank() -> apiErrorDescription
            httpCode != null -> "Telegram sendMessage failed (HTTP $httpCode)"
            else -> "Telegram sendMessage failed"
        }
}

@Serializable
internal data class PendingTelegramReply(
    val id: String,
    val chatId: String,
    val text: String,
    val attempts: Int = 0,
    val lastError: String? = null,
    val commandStatus: String? = null,
    val actionName: String? = null,
    val nextRetryEpochMs: Long = 0L,
)

/**
 * Direct HTTPS Telegram Bot command receiver (`getUpdates`, `sendMessage`, `sendPhoto`,
 * `editMessageText`, and `answerCallbackQuery`).
 *
 * - Accepts messages AND inline callback queries ONLY from the configured owner Chat ID stored in Keystore.
 * - Never exposes the Bot Token in logs, exceptions, or outgoing messages.
 * - Routes every real device action button directly through the single existing [CommandPipeline].
 * - Uses official original welcome PNG (`res/raw/tarms_telegram_welcome_original.png`, exact copy of `assets/tarms-welcome.png`) with HTML/plain fallback.
 * - Persists update offset, processed command/update IDs, and pending reply deliveries in DataStore.
 * - Honors HTTP 429 `retry_after`, backs off exponentially on transient errors, and stops on HTTP 401/403.
 */
@Singleton
class TelegramCommandPoller private constructor(
    private val telegramBotApi: TelegramBotApi,
    private val credentialVault: TelegramCredentialVault,
    private val prefs: TarmsPreferencesDataSource,
    private val commandPipeline: CommandPipeline,
    private val securityValidator: SecurityValidator,
    private val timeProvider: TimeProvider,
    private val json: Json,
    private val voiceCommandReceiver: TelegramVoiceCommandReceiver,
    private val welcomePhotoLoader: () -> ByteArray?,
    private val taskMonitoringHub: TaskMonitoringHub? = null,
    @Suppress("UNUSED_PARAMETER") constructorTag: Byte,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        telegramBotApi: TelegramBotApi,
        credentialVault: TelegramCredentialVault,
        prefs: TarmsPreferencesDataSource,
        commandPipeline: CommandPipeline,
        securityValidator: SecurityValidator,
        timeProvider: TimeProvider,
        json: Json,
        voiceCommandReceiver: TelegramVoiceCommandReceiver,
        taskMonitoringHub: TaskMonitoringHub,
    ) : this(
        telegramBotApi = telegramBotApi,
        credentialVault = credentialVault,
        prefs = prefs,
        commandPipeline = commandPipeline,
        securityValidator = securityValidator,
        timeProvider = timeProvider,
        json = json,
        voiceCommandReceiver = voiceCommandReceiver,
        welcomePhotoLoader = {
            runCatching {
                context.resources.openRawResource(TARMSBrandSystem.telegramWelcomePhotoRes).use { it.readBytes() }
            }.getOrNull()
        },
        taskMonitoringHub = taskMonitoringHub,
        constructorTag = 0,
    )

    /**
     * Backwards-compatible 7-arg constructor for unit and Robolectric tests.
     */
    constructor(
        telegramBotApi: TelegramBotApi,
        credentialVault: TelegramCredentialVault,
        prefs: TarmsPreferencesDataSource,
        commandPipeline: CommandPipeline,
        securityValidator: SecurityValidator,
        timeProvider: TimeProvider,
        json: Json,
    ) : this(
        telegramBotApi = telegramBotApi,
        credentialVault = credentialVault,
        prefs = prefs,
        commandPipeline = commandPipeline,
        securityValidator = securityValidator,
        timeProvider = timeProvider,
        json = json,
        voiceCommandReceiver = TelegramVoiceCommandReceiver(
            telegramBotApi = telegramBotApi,
            voiceTranscriber = DisabledTelegramVoiceTranscriber,
            config = TelegramVoiceTranscriberConfig(enabled = false),
            securityValidator = securityValidator,
        ),
        welcomePhotoLoader = { null },
        constructorTag = 0,
    )

    /**
     * Test constructor allowing injection of a custom [TelegramVoiceCommandReceiver].
     */
    internal constructor(
        telegramBotApi: TelegramBotApi,
        credentialVault: TelegramCredentialVault,
        prefs: TarmsPreferencesDataSource,
        commandPipeline: CommandPipeline,
        securityValidator: SecurityValidator,
        timeProvider: TimeProvider,
        json: Json,
        voiceCommandReceiver: TelegramVoiceCommandReceiver,
    ) : this(
        telegramBotApi = telegramBotApi,
        credentialVault = credentialVault,
        prefs = prefs,
        commandPipeline = commandPipeline,
        securityValidator = securityValidator,
        timeProvider = timeProvider,
        json = json,
        voiceCommandReceiver = voiceCommandReceiver,
        welcomePhotoLoader = { null },
        constructorTag = 0,
    )

    internal var telegramApiBaseUrl: String = DEFAULT_TELEGRAM_API_BASE_URL
    internal var pollIntervalMs: Long = 2_000L
    internal var maxBackoffMs: Long = 30_000L
    internal var enableProgressEdits: Boolean = false
    internal var reducedMotionForTelegram: Boolean = false
    internal var customWelcomePhotoLoaderForTest: (() -> ByteArray?)? = null

    internal var testScope: CoroutineScope? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val effectiveScope: CoroutineScope
        get() = testScope ?: scope
    private var pollingJob: Job? = null
    private val stateMutex = Mutex()
    private val pollMutex = Mutex()
    private val handledCallbackIds = LinkedHashSet<String>()
    private val handledWelcomeUpdateIds = LinkedHashSet<Long>()
    private val progressFingerprints = ConcurrentHashMap<String, String>()
    private val commandDeliveryStatus = LinkedHashMap<String, String>(32, 0.75f, true)
    private val commandRetryAttempts = LinkedHashMap<String, Int>(32, 0.75f, true)
    private var welcomeSentForSessionChat: String? = null
    private var hydrated = false

    private val statusFlow = MutableStateFlow(PollerStatus())
    val status: StateFlow<PollerStatus> = statusFlow.asStateFlow()

    private val healthSnapshotFlow = MutableStateFlow(TelegramHealthSnapshot())
    val healthSnapshot: StateFlow<TelegramHealthSnapshot> = healthSnapshotFlow.asStateFlow()

    private val deliveryEventsFlow = MutableStateFlow<List<TelegramDeliveryEvent>>(emptyList())
    val deliveryEvents: StateFlow<List<TelegramDeliveryEvent>> = deliveryEventsFlow.asStateFlow()

    private val botMotionStateFlow = MutableStateFlow(TelegramBotMotionState.IDLE)
    val botMotionState: StateFlow<TelegramBotMotionState> = botMotionStateFlow.asStateFlow()

    /** Optional deterministic jitter supplier (returns 0.0..1.0) for testing retry storms safely. */
    internal var jitterFactorProvider: () -> Double = { kotlin.random.Random.nextDouble() }

    @Volatile
    private var nextOffset: Long? = null

    @Volatile
    private var wakeRetryRequested: Boolean = false

    private fun updateHealth(
        availabilityState: TelegramAvailabilityState = healthSnapshotFlow.value.availabilityState,
        lastSuccessfulUpdateEpochMs: Long? = healthSnapshotFlow.value.lastSuccessfulUpdateEpochMs,
        lastSuccessfulDeliveryEpochMs: Long? = healthSnapshotFlow.value.lastSuccessfulDeliveryEpochMs,
        uptimeStartedEpochMs: Long? = healthSnapshotFlow.value.uptimeStartedEpochMs,
        pendingRepliesCount: Int = statusFlow.value.pendingRepliesCount,
        totalRetryCount: Long = healthSnapshotFlow.value.totalRetryCount,
        consecutiveFailures: Int = healthSnapshotFlow.value.consecutiveFailures,
        networkAvailable: Boolean? = healthSnapshotFlow.value.networkAvailable,
        isPollingActive: Boolean = statusFlow.value.isListening,
        lastErrorCategory: SmartErrorCategory? = healthSnapshotFlow.value.lastErrorCategory,
        recoveryStatus: String = healthSnapshotFlow.value.recoveryStatus,
    ) {
        val snap = TelegramHealthSnapshot(
            availabilityState = availabilityState,
            lastSuccessfulUpdateEpochMs = lastSuccessfulUpdateEpochMs,
            lastSuccessfulDeliveryEpochMs = lastSuccessfulDeliveryEpochMs,
            uptimeStartedEpochMs = uptimeStartedEpochMs,
            pendingRepliesCount = pendingRepliesCount,
            totalRetryCount = totalRetryCount,
            consecutiveFailures = consecutiveFailures,
            networkAvailable = networkAvailable,
            isPollingActive = isPollingActive,
            lastErrorCategory = lastErrorCategory,
            recoveryStatus = recoveryStatus,
        )
        healthSnapshotFlow.value = snap
        statusFlow.value = statusFlow.value.copy(
            availabilityState = availabilityState,
            lastSuccessfulUpdateEpochMs = lastSuccessfulUpdateEpochMs,
            lastSuccessfulDeliveryEpochMs = lastSuccessfulDeliveryEpochMs,
            totalRetryCount = totalRetryCount,
            consecutiveFailures = consecutiveFailures,
            networkAvailable = networkAvailable,
            uptimeStartedEpochMs = uptimeStartedEpochMs,
        )
    }

    /**
     * Computes exponential backoff with bounded jitter to prevent synchronized retry storms.
     * Safe against integer overflow even across thousands of consecutive interruptions.
     */
    internal fun computeBackoffWithJitterMs(
        baseMs: Long = pollIntervalMs,
        attempt: Int,
        maxMs: Long = maxBackoffMs,
        jitterRatio: Double = 0.25,
    ): Long {
        val safeBase = baseMs.coerceAtLeast(100L)
        val safeMax = maxMs.coerceAtLeast(safeBase)
        val shift = (attempt - 1).coerceIn(0, 10)
        val multiplier = 1L shl shift
        val raw = if (safeBase > Long.MAX_VALUE / multiplier) safeMax else (safeBase * multiplier).coerceAtMost(safeMax)
        val clampedJitter = jitterRatio.coerceIn(0.0, 0.5)
        val factor = (jitterFactorProvider().coerceIn(0.0, 1.0) * 2.0 - 1.0) * clampedJitter
        return (raw.toDouble() * (1.0 + factor)).toLong().coerceIn(safeBase, safeMax)
    }

    /**
     * Invoked by Android `ConnectivityManager.NetworkCallback` when network status changes.
     * Never spawns a duplicate poller; updates honest health state and flags immediate recovery.
     */
    fun onNetworkConnectivityChanged(available: Boolean) {
        val prev = healthSnapshotFlow.value
        val nextState = when {
            !available && prev.isPollingActive -> TelegramAvailabilityState.RECONNECTING
            !available -> TelegramAvailabilityState.OFFLINE
            available && prev.isPollingActive && prev.consecutiveFailures > 0 -> TelegramAvailabilityState.RECOVERING
            else -> prev.availabilityState
        }
        val statusText = when {
            !available -> "Network unavailable — waiting for connectivity"
            prev.consecutiveFailures > 0 -> "Network restored — recovering connection"
            else -> "Network available"
        }
        updateHealth(
            availabilityState = nextState,
            networkAvailable = available,
            lastErrorCategory = if (!available) SmartErrorCategory.NETWORK_INTERRUPTION else prev.lastErrorCategory,
            recoveryStatus = statusText,
        )
        if (available) {
            wakeRetryRequested = true
        }
    }

    /**
     * Starts the single continuous 24/7 polling loop (no daily limit, no inactivity shutdown,
     * no artificial session expiry). Calling [start] while already active is a safe no-op.
     */
    fun start() {
        if (pollingJob?.isActive == true) return
        val startedAt = timeProvider.nowEpochMs()
        botMotionStateFlow.value = TelegramBotMotionState.BOT_STARTING
        updateHealth(
            availabilityState = TelegramAvailabilityState.CONNECTING,
            uptimeStartedEpochMs = startedAt,
            isPollingActive = true,
            recoveryStatus = "Connecting to Telegram Bot API",
        )
        pollingJob = effectiveScope.launch {
            var failureAttempt = 0
            statusFlow.value = statusFlow.value.copy(isListening = true, lastPollError = null)
            botMotionStateFlow.value = TelegramBotMotionState.CONNECTING
            try {
                while (isActive) {
                    val result = pollOnce()
                    if (result.shouldStop) {
                        botMotionStateFlow.value = TelegramBotMotionState.DISCONNECTED
                        updateHealth(
                            availabilityState = TelegramAvailabilityState.OFFLINE,
                            isPollingActive = false,
                            uptimeStartedEpochMs = null,
                            recoveryStatus = result.error ?: "Polling stopped (authorization or disconnect)",
                        )
                        break
                    }
                    if (result.succeeded) {
                        failureAttempt = 0
                        wakeRetryRequested = false
                        delay(pollIntervalMs)
                    } else {
                        failureAttempt = (failureAttempt + 1).coerceAtMost(10_000)
                        botMotionStateFlow.value = TelegramBotMotionState.RETRYING
                        val waitMs = result.retryAfterMs?.coerceIn(pollIntervalMs, MAX_RETRY_AFTER_MS)
                            ?: computeBackoffWithJitterMs(
                                baseMs = pollIntervalMs,
                                attempt = failureAttempt,
                                maxMs = maxBackoffMs,
                            )
                        // Slice long waits so network restoration can wake recovery promptly without spawning duplicate pollers.
                        var remaining = waitMs
                        while (remaining > 0L && isActive && !wakeRetryRequested) {
                            val step = remaining.coerceAtMost(1_000L)
                            delay(step)
                            remaining -= step
                        }
                        wakeRetryRequested = false
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } finally {
                statusFlow.value = statusFlow.value.copy(isListening = false)
                botMotionStateFlow.value = TelegramBotMotionState.DISCONNECTED
                updateHealth(
                    availabilityState = TelegramAvailabilityState.OFFLINE,
                    isPollingActive = false,
                    uptimeStartedEpochMs = null,
                    recoveryStatus = "Stopped",
                )
            }
        }
    }

    fun stop() {
        botMotionStateFlow.value = TelegramBotMotionState.SHUTTING_DOWN
        pollingJob?.cancel()
        pollingJob = null
        wakeRetryRequested = false
        progressFingerprints.clear()
        statusFlow.value = statusFlow.value.copy(isListening = false)
        botMotionStateFlow.value = TelegramBotMotionState.DISCONNECTED
        updateHealth(
            availabilityState = TelegramAvailabilityState.OFFLINE,
            isPollingActive = false,
            uptimeStartedEpochMs = null,
            recoveryStatus = "Stopped by owner/app",
        )
    }

    data class PollResult(
        val succeeded: Boolean,
        val processedCount: Int = 0,
        val shouldStop: Boolean = false,
        val retryAfterMs: Long? = null,
        val error: String? = null,
    )

    suspend fun pollOnce(): PollResult = pollMutex.withLock {
        val metadata = prefs.telegramMetadataFlow.first()
        val creds = credentialVault.load()
        if (!metadata.isConnected || creds == null || creds.botToken.isBlank() || creds.chatId.isBlank()) {
            statusFlow.value = statusFlow.value.copy(
                isListening = false,
                lastPollError = null,
                pendingRepliesCount = 0,
            )
            botMotionStateFlow.value = TelegramBotMotionState.DISCONNECTED
            updateHealth(
                availabilityState = TelegramAvailabilityState.OFFLINE,
                isPollingActive = false,
                pendingRepliesCount = 0,
                uptimeStartedEpochMs = null,
                recoveryStatus = "Disconnected",
            )
            return@withLock PollResult(succeeded = false, shouldStop = true, error = "Telegram not connected")
        }

        ensureHydrated()

        val base = telegramApiBaseUrl.trimEnd('/')
        val token = creds.botToken
        val ownerChatId = creds.chatId.trim()

        // First retry any previously undelivered replies without re-executing their Android actions.
        flushPendingReplies(base, token)

        try {
            val response = telegramBotApi.getUpdates(
                url = "$base/bot$token/getUpdates",
                offset = nextOffset,
                timeoutSeconds = 0,
                limit = 20,
                allowedUpdates = ALLOWED_UPDATES_JSON,
            )
            val body = response.body()
            if (!response.isSuccessful || body == null || !body.ok) {
                val rawErrorBody = if (body?.description.isNullOrBlank()) {
                    runCatching { response.errorBody()?.string()?.take(512) }.getOrNull()
                } else {
                    null
                }
                val code = body?.errorCode ?: response.code()
                val retryAfterMs = if (code == 429) {
                    parseRetryAfterMs(response.headers()["Retry-After"], rawErrorBody, body)
                } else {
                    null
                }
                val safeMsg = when (code) {
                    401, 403 -> "Telegram Bot Token was revoked or unauthorized (HTTP $code)."
                    429 -> "Telegram rate limit reached (HTTP 429). Pausing before retrying."
                    else -> "Telegram polling error (HTTP $code)."
                }
                val shouldStop = code == 401 || code == 403
                val prev = healthSnapshotFlow.value
                statusFlow.value = statusFlow.value.copy(lastPollError = safeMsg)
                updateHealth(
                    availabilityState = if (shouldStop) TelegramAvailabilityState.OFFLINE else TelegramAvailabilityState.RECONNECTING,
                    consecutiveFailures = prev.consecutiveFailures + 1,
                    totalRetryCount = if (shouldStop) prev.totalRetryCount else prev.totalRetryCount + 1L,
                    lastErrorCategory = SmartErrorCategory.TELEGRAM_API_FAILURE,
                    recoveryStatus = if (shouldStop) "Stopped: token unauthorized" else "Retrying after HTTP $code",
                )
                return@withLock PollResult(
                    succeeded = false,
                    shouldStop = shouldStop,
                    retryAfterMs = retryAfterMs,
                    error = safeMsg,
                )
            }

            val updates = body.result.orEmpty().sortedBy { it.updateId }
            var processed = 0
            for (update in updates) {
                val callback = update.callbackQuery
                val msg = update.message
                when {
                    callback != null -> {
                        if (handleCallbackQuery(base, token, ownerChatId, callback, update.updateId)) {
                            processed++
                        }
                    }
                    msg != null -> {
                        if (handleIncomingMessage(base, token, ownerChatId, msg, update.updateId)) {
                            processed++
                        }
                    }
                }

                // Advance and persist offset strictly AFTER handling the update so crashes never drop commands.
                val updatedOffset = update.updateId + 1L
                commitNextOffset(updatedOffset)
            }

            val pendingCount = loadPendingReplies().size
            val nowMs = timeProvider.nowEpochMs()
            val prevHealth = healthSnapshotFlow.value
            val wasRecovering = prevHealth.consecutiveFailures > 0
            val nextAvailability = when {
                pendingCount > 0 -> TelegramAvailabilityState.DEGRADED
                wasRecovering -> TelegramAvailabilityState.RECOVERING
                else -> TelegramAvailabilityState.ONLINE
            }
            statusFlow.value = statusFlow.value.copy(
                lastUpdateId = nextOffset?.minus(1L),
                lastPollError = null,
                commandsProcessed = statusFlow.value.commandsProcessed + processed,
                pendingRepliesCount = pendingCount,
            )
            updateHealth(
                availabilityState = nextAvailability,
                lastSuccessfulUpdateEpochMs = nowMs,
                pendingRepliesCount = pendingCount,
                consecutiveFailures = 0,
                networkAvailable = true,
                lastErrorCategory = if (pendingCount > 0) SmartErrorCategory.DELIVERY_PENDING else null,
                recoveryStatus = when {
                    pendingCount > 0 -> "Online with $pendingCount pending reply delivery"
                    wasRecovering -> "Recovered and online"
                    else -> "Continuous 24/7 polling active"
                },
            )
            if (wasRecovering && pendingCount == 0) {
                updateHealth(
                    availabilityState = TelegramAvailabilityState.ONLINE,
                    recoveryStatus = "Continuous 24/7 polling active",
                )
            }
            if (processed == 0 && pendingCount == 0) {
                botMotionStateFlow.value = TelegramBotMotionState.IDLE
            } else if (pendingCount == 0) {
                botMotionStateFlow.value = TelegramBotMotionState.CONNECTED
            }
            PollResult(succeeded = true, processedCount = processed)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            val safeError = securityValidator.redactSecrets(
                e.message ?: "Network interruption during Telegram polling.",
            )
            logWarn("pollOnce failed: ${e::class.java.simpleName}: $safeError")
            val prev = healthSnapshotFlow.value
            statusFlow.value = statusFlow.value.copy(lastPollError = safeError)
            updateHealth(
                availabilityState = TelegramAvailabilityState.RECONNECTING,
                consecutiveFailures = prev.consecutiveFailures + 1,
                totalRetryCount = prev.totalRetryCount + 1L,
                lastErrorCategory = SmartErrorCategory.NETWORK_INTERRUPTION,
                recoveryStatus = "Temporary network interruption — retrying with backoff",
            )
            PollResult(succeeded = false, error = safeError)
        }
    }

    private suspend fun handleIncomingMessage(
        base: String,
        token: String,
        ownerChatId: String,
        msg: TelegramMessageDto,
        updateId: Long,
    ): Boolean {
        val senderChatId = msg.chat.id.toString()
        val isSenderAuthorized = isAuthorizedMessageSender(msg, ownerChatId)
        val voice = msg.voice
        val audio = msg.audio
        val rawText = msg.text?.trim().orEmpty()
        val caption = msg.caption?.trim().orEmpty()
        var voiceTranscript: String? = null
        var voiceDurationSeconds = 0

        // Reject unauthorized voice/audio notes (and captions) BEFORE calling getFile or downloading any bytes.
        if ((voice != null || audio != null) && !isSenderAuthorized) {
            return false
        }

        val text = when {
            rawText.isNotEmpty() -> rawText
            (voice != null || audio != null) && caption.isNotEmpty() -> caption
            voice != null || audio != null -> {
                // Already owner-verified above before calling getFile or downloading any audio bytes.
                val fileId = voice?.fileId ?: audio?.fileId.orEmpty()
                val duration = voice?.duration ?: audio?.duration ?: 0
                val mimeType = voice?.mimeType ?: audio?.mimeType
                val fileSize = voice?.fileSize ?: audio?.fileSize
                val fileName = audio?.fileName
                voiceDurationSeconds = duration
                val settings = prefs.settingsFlow.first()
                val languageHint = when (settings.telegramLanguage) {
                    TelegramLanguagePreference.BANGLA -> "bn"
                    TelegramLanguagePreference.ENGLISH -> "en"
                    TelegramLanguagePreference.BANGLISH,
                    TelegramLanguagePreference.AUTO,
                    -> null
                }
                when (
                    val receiveResult = voiceCommandReceiver.receiveAndTranscribe(
                        baseUrl = base,
                        botToken = token,
                        fileId = fileId,
                        durationSeconds = duration,
                        mimeType = mimeType,
                        fileSize = fileSize,
                        fileName = fileName,
                        languageHint = languageHint,
                    )
                ) {
                    is VoiceReceiveResult.Transcribed -> {
                        voiceTranscript = receiveResult.text
                        receiveResult.text
                    }
                    is VoiceReceiveResult.TranscriberDisabled -> {
                        val notice = TelegramMessageTemplates.voiceMessageReceivedNotice(
                            durationSeconds = receiveResult.durationSeconds,
                            language = settings.telegramLanguage,
                        )
                        val sent = sendRenderedMessage(base, token, ownerChatId, notice)
                        if (sent) {
                            statusFlow.value = statusFlow.value.copy(voiceNoticesSent = statusFlow.value.voiceNoticesSent + 1)
                        }
                        return sent
                    }
                    is VoiceReceiveResult.EmptySpeech -> {
                        val notice = TelegramMessageTemplates.voiceCommandErrorNotice(
                            reason = "Could not hear a clear command in that voice note.",
                            durationSeconds = receiveResult.durationSeconds,
                            emptySpeech = true,
                            language = settings.telegramLanguage,
                            category = SmartErrorCategory.INVALID_INPUT,
                        )
                        return sendRenderedMessage(base, token, ownerChatId, notice)
                    }
                    is VoiceReceiveResult.ValidationRejected -> {
                        val notice = TelegramMessageTemplates.voiceCommandErrorNotice(
                            reason = receiveResult.reason,
                            durationSeconds = receiveResult.durationSeconds,
                            language = settings.telegramLanguage,
                            category = SmartErrorCategory.INVALID_INPUT,
                        )
                        return sendRenderedMessage(base, token, ownerChatId, notice)
                    }
                    is VoiceReceiveResult.DownloadFailed -> {
                        val notice = TelegramMessageTemplates.voiceCommandErrorNotice(
                            reason = receiveResult.reason,
                            durationSeconds = receiveResult.durationSeconds,
                            language = settings.telegramLanguage,
                            category = SmartErrorCategory.NETWORK_INTERRUPTION,
                        )
                        return sendRenderedMessage(base, token, ownerChatId, notice)
                    }
                    is VoiceReceiveResult.TranscriptionFailed -> {
                        val notice = TelegramMessageTemplates.voiceCommandErrorNotice(
                            reason = receiveResult.reason,
                            durationSeconds = receiveResult.durationSeconds,
                            language = settings.telegramLanguage,
                            category = TelegramBotAnimationEngine.classifySmartError(message = receiveResult.reason),
                        )
                        return sendRenderedMessage(base, token, ownerChatId, notice)
                    }
                }
            }
            else -> ""
        }

        if (text.isEmpty()) return false

        // Slash UI navigation shortcuts (strictly owner-gated first!).
        if (text.startsWith("/")) {
            val cmdToken = text.split(Regex("\\s+")).first().substringBefore('@').lowercase()
            if (cmdToken in UI_NAVIGATION_COMMANDS) {
                if (!isSenderAuthorized) {
                    return false
                }
                val settings = prefs.settingsFlow.first()
                return handleNavigationCommand(
                    base = base,
                    token = token,
                    ownerChatId = ownerChatId,
                    cmdToken = cmdToken,
                    language = settings.telegramLanguage,
                    style = settings.telegramResponseStyle,
                    updateId = updateId,
                )
            }
        }

        // Standard natural-language command path (single authoritative CommandPipeline).
        // When chat.type != "private" or from.id mismatches owner, pass a non-matching sentinel sender ID
        // so CommandPipeline records an UNAUTHORIZED/CANCELLED audit entry without translating, executing, or replying.
        val pipelineSenderChatId = when {
            isSenderAuthorized -> senderChatId
            !isAuthorizedChatId(senderChatId, ownerChatId) -> senderChatId
            else -> "unauthorized:${msg.chat.type.ifBlank { "nonprivate" }}:${msg.from?.id ?: "unknown"}"
        }
        val settings = prefs.settingsFlow.first()
        val commandId = "tg-$updateId-${msg.messageId}"
        recordDeliveryEvent(
            stage = TelegramDeliveryStage.COMMAND_RECEIVED,
            commandId = commandId,
            detail = if (voiceTranscript != null) "Voice command received" else "Text command received",
        )
        recordDeliveryEvent(
            stage = TelegramDeliveryStage.AUTH_RESULT,
            commandId = commandId,
            detail = if (isSenderAuthorized) "Owner authorized" else "Rejected: unauthorized sender/chat",
        )
        if (!isSenderAuthorized) {
            botMotionStateFlow.value = TelegramBotMotionState.SECURITY_ALERT
        }

        val lang = settings.telegramLanguage
        var progressMessageId: Long? = null
        var progressEditsEmitted = 0

        val incoming = IncomingTelegramCommand(
            commandId = commandId,
            telegramUpdateId = updateId,
            senderChatId = pipelineSenderChatId,
            text = text,
            receivedAtEpochMs = timeProvider.nowEpochMs(),
        )
        val record = try {
            commandPipeline.process(
                command = incoming,
                authorizedChatId = ownerChatId,
                isTelegramConnected = true,
                onProcessed = { cmdId, updId ->
                    prefs.recordTelegramProcessedCommand(cmdId, updId)
                },
                onStageChanged = if (enableProgressEdits && isSenderAuthorized) {
                    stage@{ stage ->
                        when (stage) {
                            CommandStatus.RECEIVED -> {
                                botMotionStateFlow.value = TelegramBotMotionState.COMMAND_RECEIVED
                                val receivedMsg = TelegramMessageTemplates.commandProgress(
                                    stage = CommandStatus.RECEIVED,
                                    sanitizedInput = text,
                                    language = lang,
                                    frameIndex = 0,
                                    reducedMotion = reducedMotionForTelegram,
                                    contextHint = TelegramBotAnimationEngine.contextAwareProgressHint(text, CommandStatus.RECEIVED, lang),
                                )
                                val progressRes = sendRenderedMessageDetailed(base, token, ownerChatId, receivedMsg, commandId)
                                if (progressRes.delivered && progressRes.messageId != null && progressRes.messageId > 0L) {
                                    progressMessageId = progressRes.messageId
                                    progressFingerprints[commandId] = TelegramBotAnimationEngine.fingerprint(receivedMsg)
                                }
                            }
                            CommandStatus.VALIDATING -> {
                                val msgId = progressMessageId ?: return@stage
                                if (!TelegramBotAnimationEngine.isWithinProgressBudget(progressEditsEmitted + 1)) return@stage
                                botMotionStateFlow.value = TelegramBotMotionState.COMMAND_PROCESSING
                                val processingMsg = TelegramMessageTemplates.commandProgress(
                                    stage = CommandStatus.VALIDATING,
                                    sanitizedInput = text,
                                    language = lang,
                                    frameIndex = 1,
                                    reducedMotion = reducedMotionForTelegram,
                                    contextHint = TelegramBotAnimationEngine.contextAwareProgressHint(text, CommandStatus.VALIDATING, lang),
                                )
                                editProgressIfChanged(base, token, ownerChatId, msgId, commandId, processingMsg)
                                progressEditsEmitted++
                            }
                            CommandStatus.EXECUTING -> {
                                val msgId = progressMessageId ?: return@stage
                                if (!TelegramBotAnimationEngine.isWithinProgressBudget(progressEditsEmitted + 1)) return@stage
                                botMotionStateFlow.value = TelegramBotMotionState.EXECUTING
                                val execMsg = TelegramMessageTemplates.commandProgress(
                                    stage = CommandStatus.EXECUTING,
                                    sanitizedInput = text,
                                    language = lang,
                                    frameIndex = 2,
                                    reducedMotion = reducedMotionForTelegram,
                                    contextHint = TelegramBotAnimationEngine.contextAwareProgressHint(text, CommandStatus.EXECUTING, lang),
                                )
                                editProgressIfChanged(base, token, ownerChatId, msgId, commandId, execMsg)
                                progressEditsEmitted++
                            }
                            else -> Unit
                        }
                    }
                } else {
                    null
                },
                resultSender = { targetChatId, executedRecord ->
                    recordDeliveryEvent(
                        stage = TelegramDeliveryStage.PIPELINE_RESULT,
                        commandId = executedRecord.commandId,
                        detail = "${executedRecord.actionName} -> ${executedRecord.status.name}",
                    )
                    botMotionStateFlow.value = TelegramBotAnimationEngine.fromCommandStatus(executedRecord.status)
                    val rendered = try {
                        if (voiceTranscript != null) {
                            TelegramMessageTemplates.voiceCommandResult(
                                transcript = voiceTranscript,
                                durationSeconds = voiceDurationSeconds,
                                record = executedRecord,
                                style = settings.telegramResponseStyle,
                                language = lang,
                                reducedMotion = reducedMotionForTelegram,
                            )
                        } else {
                            TelegramMessageTemplates.commandResult(
                                record = executedRecord,
                                style = settings.telegramResponseStyle,
                                language = lang,
                                reducedMotion = reducedMotionForTelegram,
                            )
                        }
                    } catch (c: CancellationException) {
                        throw c
                    } catch (_: Exception) {
                        val fallbackText = TelegramMessageTemplates.sanitizeErrorForUser(executedRecord.resultMessage, maxLen = 600)
                        TelegramRenderedMessage(
                            textHtml = TelegramMessageTemplates.escapeHtml("[${executedRecord.status.name}] ${executedRecord.actionName}\n$fallbackText"),
                            plainFallback = "[${executedRecord.status.name}] ${executedRecord.actionName}\n$fallbackText",
                        )
                    }
                    deliverRenderedReplyWithQueue(
                        base = base,
                        token = token,
                        targetChatId = targetChatId,
                        commandId = executedRecord.commandId,
                        record = executedRecord,
                        rendered = rendered,
                        progressMessageId = progressMessageId,
                    )
                },
                onResponseError = { cmdId, errorMessage ->
                    val safeError = TelegramMessageTemplates.sanitizeErrorForUser(
                        securityValidator.redactSecrets(errorMessage),
                        maxLen = 200,
                    )
                    statusFlow.value = statusFlow.value.copy(
                        repliesFailed = statusFlow.value.repliesFailed + 1,
                        lastReplyError = safeError,
                        lastDeliveryStatus = "FAILED",
                    )
                    botMotionStateFlow.value = TelegramBotMotionState.DELIVERY_FAILED
                    recordDeliveryEvent(
                        stage = TelegramDeliveryStage.REPLY_API_RESPONSE,
                        commandId = cmdId,
                        detail = "Reply callback exception: $safeError",
                    )
                },
            )
        } finally {
            progressFingerprints.remove(commandId)
        }
        if (voiceTranscript != null && record.status != CommandStatus.CANCELLED) {
            statusFlow.value = statusFlow.value.copy(
                voiceCommandsExecuted = statusFlow.value.voiceCommandsExecuted + 1,
            )
        }
        return record.status != CommandStatus.CANCELLED
    }

    private suspend fun handleNavigationCommand(
        base: String,
        token: String,
        ownerChatId: String,
        cmdToken: String,
        language: TelegramLanguagePreference,
        style: TelegramResponseStyle,
        updateId: Long? = null,
    ): Boolean {
        val currentStatus = statusFlow.value
        val rendered = when (cmdToken) {
            "/start", "/welcome" -> {
                if (updateId != null && !recordWelcomeUpdateHandled(updateId)) {
                    return false
                }
                val welcome = TelegramMessageTemplates.welcome(
                    connected = true,
                    language = language,
                    commandsProcessed = currentStatus.commandsProcessed,
                    pendingReplies = currentStatus.pendingRepliesCount,
                )
                if (trySendWelcomePhoto(base, token, ownerChatId, welcome)) {
                    welcomeSentForSessionChat = ownerChatId
                    return true
                }
                welcome
            }
            "/menu" -> TelegramMessageTemplates.welcome(
                connected = true,
                language = language,
                commandsProcessed = currentStatus.commandsProcessed,
                pendingReplies = currentStatus.pendingRepliesCount,
            )
            "/controls" -> TelegramMessageTemplates.androidControls(language)
            "/voice" -> TelegramMessageTemplates.voiceIntelligenceInfo(language)
            "/tasks" -> appendTaskMonitorSummary(
                base = TelegramMessageTemplates.taskMonitor(
                    records = commandPipeline.executionHistory.value,
                    pollerStatus = currentStatus,
                    language = language,
                    deliveryStatusByCommandId = snapshotDeliveryStatuses(),
                    retryAttemptsByCommandId = snapshotRetryAttempts(),
                ),
                language = language,
            )
            "/status" -> TelegramMessageTemplates.systemStatus(
                connected = true,
                pollerStatus = currentStatus,
                language = language,
                responseStyle = style,
                motionState = botMotionStateFlow.value,
                healthSnapshot = healthSnapshotFlow.value,
                nowEpochMs = timeProvider.nowEpochMs(),
            )
            "/lang" -> TelegramMessageTemplates.languageMenu(language)
            "/settings" -> TelegramMessageTemplates.settingsMenu(language, style)
            "/help" -> TelegramMessageTemplates.helpGuide(language)
            else -> return false
        }
        val delivered = sendRenderedMessage(base, token, ownerChatId, rendered)
        if (delivered && (cmdToken == "/start" || cmdToken == "/welcome")) {
            welcomeSentForSessionChat = ownerChatId
        }
        return delivered
    }

    private suspend fun handleCallbackQuery(
        base: String,
        token: String,
        ownerChatId: String,
        cb: TelegramCallbackQueryDto,
        updateId: Long,
    ): Boolean {
        val cbId = cb.id
        if (cbId.isBlank()) return false

        // Strictly authorize BEFORE answering or running any action!
        val fromId = cb.from.id.toString()
        val msgChat = cb.message?.chat
        val msgChatId = msgChat?.id?.toString()
        val msgChatType = msgChat?.type?.trim()?.lowercase()
        val isPrivateChatType = msgChatType.isNullOrEmpty() || msgChatType == "private"
        val fromAuthorized = isAuthorizedChatId(fromId, ownerChatId)
        val chatAuthorized = msgChatId == null || isAuthorizedChatId(msgChatId, ownerChatId)
        if (!fromAuthorized || !chatAuthorized || !isPrivateChatType) {
            answerCallback(base, token, cbId, "Unauthorized operator.", showAlert = true)
            return false
        }

        // Bounded callback deduplication.
        if (!recordCallbackHandled(cbId)) {
            answerCallback(base, token, cbId, "Already handled.")
            return false
        }

        val data = cb.data?.trim().orEmpty()
        val messageId = cb.message?.messageId
        val settings = prefs.settingsFlow.first()
        var language = settings.telegramLanguage
        var style = settings.telegramResponseStyle
        var toast = "Updated"

        // Preference updates (DataStore-backed, real state!)
        when (data) {
            TelegramMessageTemplates.CB_SET_LANG_AUTO -> {
                language = TelegramLanguagePreference.AUTO
                prefs.setTelegramLanguagePreference(language)
                toast = "Language: Auto"
            }
            TelegramMessageTemplates.CB_SET_LANG_EN -> {
                language = TelegramLanguagePreference.ENGLISH
                prefs.setTelegramLanguagePreference(language)
                toast = "Language: English"
            }
            TelegramMessageTemplates.CB_SET_LANG_BN -> {
                language = TelegramLanguagePreference.BANGLA
                prefs.setTelegramLanguagePreference(language)
                toast = "ভাষা: বাংলা"
            }
            TelegramMessageTemplates.CB_SET_LANG_BANGLISH -> {
                language = TelegramLanguagePreference.BANGLISH
                prefs.setTelegramLanguagePreference(language)
                toast = "Language: Banglish"
            }
            TelegramMessageTemplates.CB_SET_STYLE_EXEC -> {
                style = TelegramResponseStyle.EXECUTIVE
                prefs.setTelegramResponseStyle(style)
                toast = "Style: Executive"
            }
            TelegramMessageTemplates.CB_SET_STYLE_CONCISE -> {
                style = TelegramResponseStyle.CONCISE
                prefs.setTelegramResponseStyle(style)
                toast = "Style: Concise"
            }
            TelegramMessageTemplates.CB_SET_STYLE_TECH -> {
                style = TelegramResponseStyle.TECHNICAL
                prefs.setTelegramResponseStyle(style)
                toast = "Style: Technical"
            }
        }

        // Real device action buttons route directly through the existing CommandPipeline!
        val mappedNaturalCommand = mapCallbackToCommand(data)
        if (mappedNaturalCommand != null) {
            answerCallback(base, token, cbId, "Executing…")
            val commandId = "tg-cb-$updateId-${cbId.take(12)}"
            recordDeliveryEvent(
                stage = TelegramDeliveryStage.COMMAND_RECEIVED,
                commandId = commandId,
                detail = "Callback action received",
            )
            recordDeliveryEvent(
                stage = TelegramDeliveryStage.AUTH_RESULT,
                commandId = commandId,
                detail = "Owner authorized",
            )
            val record = commandPipeline.process(
                command = IncomingTelegramCommand(
                    commandId = commandId,
                    telegramUpdateId = updateId,
                    senderChatId = fromId,
                    text = mappedNaturalCommand,
                    receivedAtEpochMs = timeProvider.nowEpochMs(),
                ),
                authorizedChatId = ownerChatId,
                isTelegramConnected = true,
                onProcessed = { cmdId, updId -> prefs.recordTelegramProcessedCommand(cmdId, updId) },
                resultSender = { targetChatId, executedRecord ->
                    recordDeliveryEvent(
                        stage = TelegramDeliveryStage.PIPELINE_RESULT,
                        commandId = executedRecord.commandId,
                        detail = "${executedRecord.actionName} -> ${executedRecord.status.name}",
                    )
                    val rendered = TelegramMessageTemplates.commandResult(
                        record = executedRecord,
                        style = style,
                        language = language,
                        reducedMotion = reducedMotionForTelegram,
                    )
                    deliverRenderedReplyWithQueue(
                        base = base,
                        token = token,
                        targetChatId = targetChatId,
                        commandId = executedRecord.commandId,
                        record = executedRecord,
                        rendered = rendered,
                    )
                },
                onResponseError = { cmdId, errorMessage ->
                    val safeError = securityValidator.redactSecrets(errorMessage)
                    statusFlow.value = statusFlow.value.copy(
                        repliesFailed = statusFlow.value.repliesFailed + 1,
                        lastReplyError = safeError,
                        lastDeliveryStatus = "FAILED",
                    )
                    recordDeliveryEvent(
                        stage = TelegramDeliveryStage.REPLY_API_RESPONSE,
                        commandId = cmdId,
                        detail = "Callback reply exception: $safeError",
                    )
                },
            )
            statusFlow.value = statusFlow.value.copy(callbacksHandled = statusFlow.value.callbacksHandled + 1)
            return record.status != CommandStatus.CANCELLED
        }

        // UI navigation & preference views (prefer editing existing message to avoid chat flooding).
        val currentStatus = statusFlow.value
        val rendered = when (data) {
            TelegramMessageTemplates.CB_HOME -> TelegramMessageTemplates.welcome(
                connected = true,
                language = language,
                commandsProcessed = currentStatus.commandsProcessed,
                pendingReplies = currentStatus.pendingRepliesCount,
            )
            TelegramMessageTemplates.CB_AI_CENTER -> TelegramMessageTemplates.aiCommandCenter(language)
            TelegramMessageTemplates.CB_CONTROLS -> TelegramMessageTemplates.androidControls(language)
            TelegramMessageTemplates.CB_VOICE -> TelegramMessageTemplates.voiceIntelligenceInfo(language)
            TelegramMessageTemplates.CB_TASKS, TelegramMessageTemplates.CB_HISTORY -> appendTaskMonitorSummary(
                base = TelegramMessageTemplates.taskMonitor(
                    records = commandPipeline.executionHistory.value,
                    pollerStatus = currentStatus,
                    language = language,
                    deliveryStatusByCommandId = snapshotDeliveryStatuses(),
                    retryAttemptsByCommandId = snapshotRetryAttempts(),
                ),
                language = language,
            )
            TelegramMessageTemplates.CB_STATUS, TelegramMessageTemplates.CB_DIAG ->
                TelegramMessageTemplates.systemStatus(
                    connected = true,
                    pollerStatus = currentStatus,
                    language = language,
                    responseStyle = style,
                    motionState = botMotionStateFlow.value,
                    healthSnapshot = healthSnapshotFlow.value,
                    nowEpochMs = timeProvider.nowEpochMs(),
                )
            TelegramMessageTemplates.CB_LANG_MENU,
            TelegramMessageTemplates.CB_SET_LANG_AUTO,
            TelegramMessageTemplates.CB_SET_LANG_EN,
            TelegramMessageTemplates.CB_SET_LANG_BN,
            TelegramMessageTemplates.CB_SET_LANG_BANGLISH,
            -> TelegramMessageTemplates.languageMenu(language)
            TelegramMessageTemplates.CB_STYLE_MENU,
            TelegramMessageTemplates.CB_SET_STYLE_EXEC,
            TelegramMessageTemplates.CB_SET_STYLE_CONCISE,
            TelegramMessageTemplates.CB_SET_STYLE_TECH,
            -> TelegramMessageTemplates.responseStyleMenu(style, language)
            TelegramMessageTemplates.CB_SETTINGS -> TelegramMessageTemplates.settingsMenu(language, style)
            TelegramMessageTemplates.CB_DISCONNECT_PROMPT -> TelegramMessageTemplates.disconnectConfirmation(language)
            TelegramMessageTemplates.CB_HELP -> TelegramMessageTemplates.helpGuide(language)
            TelegramMessageTemplates.CB_PERMS -> TelegramMessageTemplates.systemStatus(
                connected = true,
                pollerStatus = currentStatus,
                language = language,
                responseStyle = style,
                motionState = botMotionStateFlow.value,
                healthSnapshot = healthSnapshotFlow.value,
                nowEpochMs = timeProvider.nowEpochMs(),
            )
            else -> {
                val pageRequest = TelegramMessageTemplates.parseTasksPageCallback(data)
                if (pageRequest != null) {
                    toast = "Tasks (${pageRequest.second}, page ${pageRequest.first + 1})"
                    appendTaskMonitorSummary(
                        base = TelegramMessageTemplates.taskMonitor(
                            records = commandPipeline.executionHistory.value,
                            pollerStatus = currentStatus,
                            language = language,
                            deliveryStatusByCommandId = snapshotDeliveryStatuses(),
                            retryAttemptsByCommandId = snapshotRetryAttempts(),
                            page = pageRequest.first,
                            statusFilter = pageRequest.second,
                        ),
                        language = language,
                    )
                } else {
                    answerCallback(base, token, cbId, "Unsupported menu action.")
                    return false
                }
            }
        }

        answerCallback(base, token, cbId, toast)
        val delivered = if (messageId != null && messageId > 0L) {
            editRenderedMessage(base, token, ownerChatId, messageId, rendered) ||
                sendRenderedMessage(base, token, ownerChatId, rendered)
        } else {
            sendRenderedMessage(base, token, ownerChatId, rendered)
        }
        if (delivered) {
            statusFlow.value = statusFlow.value.copy(callbacksHandled = statusFlow.value.callbacksHandled + 1)
        }
        return delivered
    }

    internal fun appendTaskMonitorSummary(
        base: TelegramRenderedMessage,
        language: TelegramLanguagePreference = TelegramLanguagePreference.AUTO,
    ): TelegramRenderedMessage {
        val hub = taskMonitoringHub ?: return base
        if (hub.snapshot.value.tasks.isEmpty()) return base
        val extraPlain = hub.formatTelegramStatusSummary(maxTasks = 4, language = language)
        val extraHtml = TelegramMessageTemplates.escapeHtml(extraPlain)
        val sectionHeader = if (language == TelegramLanguagePreference.BANGLA) "অর্কেস্ট্রেটেড টাস্ক" else "Orchestrated Tasks"
        return base.copy(
            textHtml = TelegramMessageTemplates.truncateHtmlSafely(
                "${base.textHtml}\n\n<b>$sectionHeader</b>\n$extraHtml",
                TelegramMessageTemplates.TELEGRAM_TEXT_MAX,
            ),
            plainFallback = "${base.plainFallback}\n\n$sectionHeader\n$extraPlain"
                .take(TelegramMessageTemplates.TELEGRAM_TEXT_MAX),
        )
    }

    private fun mapCallbackToCommand(callbackData: String): String? = when (callbackData) {
        TelegramMessageTemplates.CB_ACT_WIFI -> "open wifi settings"
        TelegramMessageTemplates.CB_ACT_BT -> "open bluetooth settings"
        TelegramMessageTemplates.CB_ACT_FLASH_ON -> "flashlight on"
        TelegramMessageTemplates.CB_ACT_FLASH_OFF -> "flashlight off"
        TelegramMessageTemplates.CB_ACT_LOCK -> "lock phone"
        TelegramMessageTemplates.CB_ACT_CALL_END -> "call end"
        TelegramMessageTemplates.CB_ACT_BATTERY -> "battery status"
        TelegramMessageTemplates.CB_ACT_STORAGE -> "storage check"
        TelegramMessageTemplates.CB_ACT_APPS -> "list installed apps"
        TelegramMessageTemplates.CB_ACT_DIAG -> "diagnostics"
        TelegramMessageTemplates.CB_ACT_PERMS -> "permissions check"
        TelegramMessageTemplates.CB_ACT_CONN -> "connection status"
        TelegramMessageTemplates.CB_ACT_STOP -> "emergency stop"
        TelegramMessageTemplates.CB_DISCONNECT_CONFIRM -> "disconnect"
        else -> null
    }

    internal fun isAuthorizedMessageSender(msg: TelegramMessageDto, expected: String): Boolean {
        val chatType = msg.chat.type.trim().lowercase()
        if (chatType.isNotEmpty() && chatType != "private") return false
        if (!isAuthorizedChatId(msg.chat.id.toString(), expected)) return false
        val from = msg.from ?: return true
        return isAuthorizedChatId(from.id.toString(), expected)
    }

    private fun isAuthorizedChatId(candidate: String, expected: String): Boolean {
        val a = candidate.trim()
        val b = expected.trim()
        if (a.isEmpty() || b.isEmpty()) return false
        return java.security.MessageDigest.isEqual(
            a.toByteArray(Charsets.UTF_8),
            b.toByteArray(Charsets.UTF_8),
        )
    }

    private fun recordCallbackHandled(cbId: String): Boolean {
        synchronized(handledCallbackIds) {
            if (!handledCallbackIds.add(cbId)) return false
            if (handledCallbackIds.size > MAX_HANDLED_CALLBACK_IDS) {
                val oldest = handledCallbackIds.iterator().next()
                handledCallbackIds.remove(oldest)
            }
            return true
        }
    }

    private fun recordWelcomeUpdateHandled(updateId: Long): Boolean {
        synchronized(handledWelcomeUpdateIds) {
            if (!handledWelcomeUpdateIds.add(updateId)) return false
            if (handledWelcomeUpdateIds.size > MAX_HANDLED_CALLBACK_IDS) {
                val oldest = handledWelcomeUpdateIds.iterator().next()
                handledWelcomeUpdateIds.remove(oldest)
            }
            return true
        }
    }

    private suspend fun trySendWelcomePhoto(
        baseUrl: String,
        botToken: String,
        chatId: String,
        rendered: TelegramRenderedMessage,
    ): Boolean {
        val loader = customWelcomePhotoLoaderForTest ?: welcomePhotoLoader
        val bytes = loader()
        if (bytes == null) {
            logWarn("trySendWelcomePhoto: welcomePhotoLoader returned null")
            return false
        }
        if (!TARMSBrandSystem.isWelcomePhotoSizeSafe(bytes.size.toLong())) {
            logWarn("trySendWelcomePhoto: unsafe photo size=${bytes.size}")
            return false
        }
        val safeCaption = TelegramMessageTemplates.truncateHtmlSafely(
            securityValidator.redactSecrets(rendered.photoCaptionHtml ?: rendered.textHtml),
            TelegramMessageTemplates.TELEGRAM_CAPTION_MAX,
        )
        return try {
            val markupJson = rendered.replyMarkup?.let { json.encodeToString(InlineKeyboardMarkupDto.serializer(), it) }
            val part = MultipartBody.Part.createFormData(
                name = "photo",
                filename = TARMSBrandSystem.WELCOME_PHOTO_FILENAME,
                body = bytes.toRequestBody(TARMSBrandSystem.WELCOME_PHOTO_MIME.toMediaType()),
            )
            val response = telegramBotApi.sendPhoto(
                url = "$baseUrl/bot$botToken/sendPhoto",
                chatId = chatId.toRequestBody("text/plain".toMediaType()),
                photo = part,
                caption = safeCaption.toRequestBody("text/plain".toMediaType()),
                parseMode = rendered.parseMode.toRequestBody("text/plain".toMediaType()),
                replyMarkupJson = markupJson?.toRequestBody("text/plain".toMediaType()),
            )
            val ok = response.isSuccessful && response.body()?.ok == true
            if (!ok) {
                val safeDesc = securityValidator.redactSecrets(
                    response.body()?.description ?: "http=${response.code()} ok=${response.body()?.ok}",
                ).take(200)
                logWarn("trySendWelcomePhoto API rejected: code=${response.code()} detail=$safeDesc")
            }
            ok
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            val safeErr = securityValidator.redactSecrets(e.message ?: "unknown")
            logError("trySendWelcomePhoto exception: ${e::class.java.simpleName}: $safeErr")
            false
        }
    }

    internal suspend fun editProgressIfChanged(
        baseUrl: String,
        botToken: String,
        chatId: String,
        messageId: Long,
        commandId: String,
        rendered: TelegramRenderedMessage,
    ): Boolean {
        val prev = progressFingerprints[commandId]
        if (!TelegramBotAnimationEngine.shouldEmitProgressEdit(prev, rendered)) {
            return true // Deduplicated no-op: avoid flicker & HTTP 400 "message is not modified".
        }
        val edited = editRenderedMessageDetailed(baseUrl, botToken, chatId, messageId, rendered)
        if (edited.delivered) {
            progressFingerprints[commandId] = TelegramBotAnimationEngine.fingerprint(rendered)
        }
        return edited.delivered
    }

    private suspend fun editRenderedMessage(
        baseUrl: String,
        botToken: String,
        chatId: String,
        messageId: Long,
        rendered: TelegramRenderedMessage,
    ): Boolean = editRenderedMessageDetailed(baseUrl, botToken, chatId, messageId, rendered).delivered

    private suspend fun editRenderedMessageDetailed(
        baseUrl: String,
        botToken: String,
        chatId: String,
        messageId: Long,
        rendered: TelegramRenderedMessage,
    ): TelegramDeliveryResult {
        val safeHtml = securityValidator.redactSecrets(rendered.textHtml).take(MAX_TELEGRAM_MESSAGE_LENGTH)
        val htmlResult = try {
            val response = telegramBotApi.editMessageText(
                url = "$baseUrl/bot$botToken/editMessageText",
                request = EditMessageTextRequestDto(
                    chatId = chatId,
                    messageId = messageId,
                    text = safeHtml,
                    parseMode = rendered.parseMode,
                    replyMarkup = rendered.replyMarkup,
                    disableWebPagePreview = true,
                ),
            )
            interpretSendMessageResponse(response)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            TelegramDeliveryResult(
                delivered = false,
                error = securityValidator.redactSecrets(e.message ?: "Network error during editMessageText"),
            )
        }
        if (htmlResult.delivered) return htmlResult

        val lowerDesc = htmlResult.apiErrorDescription.orEmpty().lowercase()
        // Telegram returns HTTP 400 "message is not modified" if identical content is re-edited.
        if (lowerDesc.contains("message is not modified")) {
            return TelegramDeliveryResult(delivered = true, httpCode = 200, messageId = messageId)
        }

        val isHtmlParseError = htmlResult.httpCode == 400 && (
            lowerDesc.contains("can't parse entities") ||
                lowerDesc.contains("parse") ||
                lowerDesc.contains("entity")
            )
        if (!isHtmlParseError) return htmlResult

        val safePlain = securityValidator.redactSecrets(rendered.plainFallback).take(MAX_TELEGRAM_MESSAGE_LENGTH)
        return try {
            val fallbackResponse = telegramBotApi.editMessageText(
                url = "$baseUrl/bot$botToken/editMessageText",
                request = EditMessageTextRequestDto(
                    chatId = chatId,
                    messageId = messageId,
                    text = safePlain,
                    parseMode = null,
                    replyMarkup = rendered.replyMarkup,
                    disableWebPagePreview = true,
                ),
            )
            val parsed = interpretSendMessageResponse(fallbackResponse)
            parsed.copy(usedPlainFallback = parsed.delivered)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            TelegramDeliveryResult(
                delivered = false,
                error = securityValidator.redactSecrets(e.message ?: "Plain-text edit fallback failed"),
            )
        }
    }

    private suspend fun answerCallback(
        baseUrl: String,
        botToken: String,
        callbackQueryId: String,
        text: String? = null,
        showAlert: Boolean = false,
    ) {
        try {
            telegramBotApi.answerCallbackQuery(
                url = "$baseUrl/bot$botToken/answerCallbackQuery",
                request = AnswerCallbackQueryRequestDto(
                    callbackQueryId = callbackQueryId,
                    text = text?.take(180),
                    showAlert = showAlert,
                ),
            )
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            val safeErr = securityValidator.redactSecrets(e.message ?: "unknown")
            logWarn("answerCallback failed: ${e::class.java.simpleName}: $safeErr")
        }
    }

    private suspend fun deliverRenderedReplyWithQueue(
        base: String,
        token: String,
        targetChatId: String,
        commandId: String,
        record: CommandExecutionRecord,
        rendered: TelegramRenderedMessage,
        progressMessageId: Long? = null,
    ) {
        val delivery = if (progressMessageId != null && progressMessageId > 0L) {
            val editResult = editRenderedMessageDetailed(base, token, targetChatId, progressMessageId, rendered)
            if (editResult.delivered) {
                editResult
            } else {
                sendRenderedMessageDetailed(base, token, targetChatId, rendered, commandId)
            }
        } else {
            sendRenderedMessageDetailed(base, token, targetChatId, rendered, commandId)
        }

        if (delivery.delivered) {
            val statusLabel = if (delivery.usedPlainFallback) "DELIVERED_PLAIN_FALLBACK" else "DELIVERED"
            recordCommandDeliveryState(commandId, statusLabel, attempts = null)
            val nowMs = timeProvider.nowEpochMs()
            statusFlow.value = statusFlow.value.copy(
                repliesDelivered = statusFlow.value.repliesDelivered + 1,
                lastDeliveryStatus = statusLabel,
                lastReplyError = null,
            )
            updateHealth(lastSuccessfulDeliveryEpochMs = nowMs)
            recordDeliveryEvent(
                stage = TelegramDeliveryStage.REPLY_DELIVERED,
                commandId = commandId,
                detail = delivery.summary,
                httpCode = delivery.httpCode,
                apiErrorCode = delivery.apiErrorCode,
            )
        } else {
            val safeError = TelegramMessageTemplates.sanitizeErrorForUser(
                securityValidator.redactSecrets(delivery.summary),
                maxLen = 200,
            )
            val now = timeProvider.nowEpochMs()
            val retryAfterDelayMs = delivery.retryAfterMs?.coerceIn(pollIntervalMs, MAX_RETRY_AFTER_MS) ?: 0L
            recordCommandDeliveryState(commandId, "QUEUED_FOR_RETRY", attempts = 1)
            statusFlow.value = statusFlow.value.copy(
                repliesFailed = statusFlow.value.repliesFailed + 1,
                lastReplyError = safeError,
                lastDeliveryStatus = "QUEUED_FOR_RETRY",
            )
            botMotionStateFlow.value = TelegramBotMotionState.DELIVERY_PENDING
            enqueuePendingReply(
                PendingTelegramReply(
                    id = commandId,
                    chatId = targetChatId,
                    text = securityValidator.redactSecrets(rendered.plainFallback).take(MAX_TELEGRAM_MESSAGE_LENGTH),
                    attempts = 1,
                    lastError = safeError,
                    commandStatus = record.status.name,
                    actionName = record.actionName,
                    nextRetryEpochMs = if (retryAfterDelayMs > 0L && now > 0L) safeAddEpochMs(now, retryAfterDelayMs) else now,
                ),
            )
            recordDeliveryEvent(
                stage = TelegramDeliveryStage.REPLY_ENQUEUED,
                commandId = commandId,
                detail = "Queued for retry (attempt 1/$MAX_REPLY_ATTEMPTS): $safeError",
                httpCode = delivery.httpCode,
                apiErrorCode = delivery.apiErrorCode,
            )
        }
    }

    private fun recordCommandDeliveryState(commandId: String, status: String, attempts: Int?) {
        synchronized(commandDeliveryStatus) {
            commandDeliveryStatus[commandId] = status
            while (commandDeliveryStatus.size > MAX_TRACKED_COMMAND_DELIVERY_STATES) {
                val oldestKey = commandDeliveryStatus.entries.iterator().next().key
                commandDeliveryStatus.remove(oldestKey)
            }
        }
        if (attempts != null) {
            synchronized(commandRetryAttempts) {
                commandRetryAttempts[commandId] = attempts
                while (commandRetryAttempts.size > MAX_TRACKED_COMMAND_DELIVERY_STATES) {
                    val oldestKey = commandRetryAttempts.entries.iterator().next().key
                    commandRetryAttempts.remove(oldestKey)
                }
            }
        }
    }

    internal fun snapshotDeliveryStatuses(): Map<String, String> =
        synchronized(commandDeliveryStatus) { commandDeliveryStatus.toMap() }

    internal fun snapshotRetryAttempts(): Map<String, Int> =
        synchronized(commandRetryAttempts) { commandRetryAttempts.toMap() }

    internal fun safeAddEpochMs(baseEpochMs: Long, deltaMs: Long): Long {
        if (deltaMs <= 0L) return baseEpochMs
        return if (baseEpochMs > Long.MAX_VALUE - deltaMs) Long.MAX_VALUE else baseEpochMs + deltaMs
    }

    private suspend fun sendRenderedMessage(
        baseUrl: String,
        botToken: String,
        chatId: String,
        rendered: TelegramRenderedMessage,
        commandId: String = "nav",
    ): Boolean = sendRenderedMessageDetailed(baseUrl, botToken, chatId, rendered, commandId).delivered

    private suspend fun sendRenderedMessageDetailed(
        baseUrl: String,
        botToken: String,
        chatId: String,
        rendered: TelegramRenderedMessage,
        commandId: String,
    ): TelegramDeliveryResult {
        val safeHtml = securityValidator.redactSecrets(rendered.textHtml).take(MAX_TELEGRAM_MESSAGE_LENGTH)
        recordDeliveryEvent(
            stage = TelegramDeliveryStage.REPLY_SEND_ATTEMPT,
            commandId = commandId,
            detail = "Sending HTML reply via sendMessage",
        )
        val htmlResult = try {
            val response = telegramBotApi.sendMessage(
                url = "$baseUrl/bot$botToken/sendMessage",
                request = SendMessageRequestDto(
                    chatId = chatId,
                    text = safeHtml,
                    parseMode = rendered.parseMode,
                    replyMarkup = rendered.replyMarkup,
                    disableWebPagePreview = true,
                ),
            )
            interpretSendMessageResponse(response)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            val safeErr = securityValidator.redactSecrets(e.message ?: "Network error during sendMessage")
            logError("sendMessage failed (cmd=$commandId): ${e::class.java.simpleName}: $safeErr")
            TelegramDeliveryResult(delivered = false, error = safeErr)
        }

        recordDeliveryEvent(
            stage = TelegramDeliveryStage.REPLY_API_RESPONSE,
            commandId = commandId,
            detail = htmlResult.summary,
            httpCode = htmlResult.httpCode,
            apiErrorCode = htmlResult.apiErrorCode,
        )

        if (htmlResult.delivered) return htmlResult

        val lowerDesc = htmlResult.apiErrorDescription.orEmpty().lowercase()
        val isHtmlParseError = htmlResult.httpCode == 400 && (
            lowerDesc.contains("can't parse entities") ||
                lowerDesc.contains("parse") ||
                lowerDesc.contains("entity")
            )
        if (!isHtmlParseError) return htmlResult

        recordDeliveryEvent(
            stage = TelegramDeliveryStage.REPLY_HTML_FALLBACK,
            commandId = commandId,
            detail = "Falling back to plain text after HTML rejection (${htmlResult.summary})",
            httpCode = htmlResult.httpCode,
            apiErrorCode = htmlResult.apiErrorCode,
        )
        val plainResult = sendTelegramReplyDetailed(
            baseUrl = baseUrl,
            botToken = botToken,
            chatId = chatId,
            text = rendered.plainFallback,
            replyMarkup = rendered.replyMarkup,
        )
        return plainResult.copy(usedPlainFallback = plainResult.delivered)
    }

    private fun interpretSendMessageResponse(
        response: retrofit2.Response<TelegramApiResponse<TelegramMessageDto>>,
    ): TelegramDeliveryResult {
        val code = response.code()
        val body = response.body()
        if (response.isSuccessful && body != null && body.ok) {
            return TelegramDeliveryResult(
                delivered = true,
                httpCode = code,
                messageId = body.result?.messageId,
            )
        }
        var rawErrForRetry: String? = null
        val parsedError = if (body == null || !body.ok) {
            val rawErr = if (body?.description.isNullOrBlank()) {
                runCatching { response.errorBody()?.string()?.take(512) }.getOrNull()
            } else {
                null
            }
            rawErrForRetry = rawErr
            val errDto = if (!rawErr.isNullOrBlank()) {
                runCatching { json.decodeFromString<TelegramApiResponse<TelegramMessageDto>>(rawErr) }.getOrNull()
            } else {
                null
            }
            val apiCode = body?.errorCode ?: errDto?.errorCode
            val apiDesc = securityValidator.redactSecrets(
                (body?.description ?: errDto?.description ?: rawErr.orEmpty()).take(240),
            ).ifBlank { null }
            apiCode to apiDesc
        } else {
            null to null
        }
        val errorSummary = securityValidator.redactSecrets(
            buildString {
                append("HTTP $code")
                if (parsedError.first != null) append(" / API ${parsedError.first}")
                if (!parsedError.second.isNullOrBlank()) append(": ${parsedError.second}")
                else if (body == null) append(": empty response body")
                else if (!body.ok) append(": Telegram returned ok=false")
            },
        )
        val retryAfterMs = if (code == 429) {
            parseRetryAfterMs(response.headers()["Retry-After"], rawErrForRetry, body)
        } else {
            null
        }
        return TelegramDeliveryResult(
            delivered = false,
            httpCode = code,
            apiErrorCode = parsedError.first,
            apiErrorDescription = parsedError.second,
            error = errorSummary,
            retryAfterMs = retryAfterMs,
        )
    }

    private fun recordDeliveryEvent(
        stage: TelegramDeliveryStage,
        commandId: String,
        detail: String,
        httpCode: Int? = null,
        apiErrorCode: Int? = null,
    ) {
        val event = TelegramDeliveryEvent(
            stage = stage,
            commandId = commandId,
            timestampEpochMs = timeProvider.nowEpochMs(),
            detail = securityValidator.redactSecrets(detail).take(240),
            httpCode = httpCode,
            apiErrorCode = apiErrorCode,
        )
        synchronized(deliveryEventsFlow) {
            val updated = (deliveryEventsFlow.value + event).takeLast(MAX_DELIVERY_EVENTS)
            deliveryEventsFlow.value = updated
        }
    }

    private suspend fun ensureHydrated() = stateMutex.withLock {
        if (hydrated) return@withLock
        val storedOffset = prefs.telegramNextUpdateOffsetFlow.first()
        if (storedOffset != null && (nextOffset == null || storedOffset > (nextOffset ?: 0L))) {
            nextOffset = storedOffset
        }
        val processedCmds = prefs.telegramProcessedCommandIdsFlow.first()
        val processedUpdates = prefs.telegramProcessedUpdateIdsFlow.first()
        commandPipeline.hydrateProcessedIds(processedCmds, processedUpdates)
        statusFlow.value = statusFlow.value.copy(
            lastUpdateId = nextOffset?.minus(1L),
            pendingRepliesCount = loadPendingReplies().size,
        )
        hydrated = true
    }

    private suspend fun commitNextOffset(offset: Long) = stateMutex.withLock {
        if (nextOffset == null || offset > (nextOffset ?: 0L)) {
            nextOffset = offset
            prefs.saveTelegramNextUpdateOffset(offset)
        }
    }

    private suspend fun loadPendingReplies(): List<PendingTelegramReply> {
        val raw = prefs.telegramPendingRepliesJsonFlow.first() ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<PendingTelegramReply>>(raw)
        }.getOrDefault(emptyList())
    }

    private suspend fun savePendingReplies(replies: List<PendingTelegramReply>) {
        if (replies.isEmpty()) {
            prefs.saveTelegramPendingRepliesJson(null)
            statusFlow.value = statusFlow.value.copy(pendingRepliesCount = 0)
            return
        }
        val evicted = if (replies.size > MAX_PENDING_REPLIES) {
            replies.dropLast(MAX_PENDING_REPLIES)
        } else {
            emptyList()
        }
        val retained = replies.takeLast(MAX_PENDING_REPLIES)
        prefs.saveTelegramPendingRepliesJson(json.encodeToString(retained))
        if (evicted.isNotEmpty()) {
            val evictedMsg = "Queue capacity ($MAX_PENDING_REPLIES) reached — evicted ${evicted.size} oldest undelivered reply(ies)."
            evicted.forEach { dropped ->
                recordCommandDeliveryState(dropped.id, "PERMANENT_FAILURE", attempts = dropped.attempts)
                recordDeliveryEvent(
                    stage = TelegramDeliveryStage.REPLY_PERMANENT_FAILURE,
                    commandId = dropped.id,
                    detail = evictedMsg,
                )
            }
            val current = statusFlow.value
            statusFlow.value = current.copy(
                pendingRepliesCount = retained.size,
                permanentReplyFailures = current.permanentReplyFailures + evicted.size,
                lastReplyError = evictedMsg,
                lastDeliveryStatus = "PERMANENT_FAILURE",
            )
        } else {
            statusFlow.value = statusFlow.value.copy(pendingRepliesCount = retained.size)
        }
    }

    private suspend fun enqueuePendingReply(reply: PendingTelegramReply) = stateMutex.withLock {
        val existing = loadPendingReplies().filterNot { it.id == reply.id }
        savePendingReplies(existing + reply)
    }

    private suspend fun flushPendingReplies(baseUrl: String, botToken: String) {
        val pending = stateMutex.withLock { loadPendingReplies() }
        if (pending.isEmpty()) return
        val now = timeProvider.nowEpochMs()
        val remaining = mutableListOf<PendingTelegramReply>()
        var deliveredCount = 0
        var permanentFailures = 0
        var latestError: String? = null
        var latestStatus: String? = null

        for (item in pending) {
            if (item.nextRetryEpochMs > 0L && now < item.nextRetryEpochMs) {
                remaining += item
                continue
            }
            val result = sendTelegramReplyDetailed(baseUrl, botToken, item.chatId, item.text)
            if (result.delivered) {
                deliveredCount++
                latestStatus = "DELIVERED_AFTER_RETRY"
                recordCommandDeliveryState(item.id, "DELIVERED_AFTER_RETRY", attempts = item.attempts + 1)
                updateHealth(lastSuccessfulDeliveryEpochMs = timeProvider.nowEpochMs())
                recordDeliveryEvent(
                    stage = TelegramDeliveryStage.REPLY_DELIVERED,
                    commandId = item.id,
                    detail = "Delivered queued reply on attempt ${item.attempts + 1}/$MAX_REPLY_ATTEMPTS",
                    httpCode = result.httpCode,
                )
            } else {
                val nextAttempts = item.attempts + 1
                val safeError = securityValidator.redactSecrets(result.summary)
                latestError = safeError
                if (nextAttempts < MAX_REPLY_ATTEMPTS) {
                    val backoffMs = result.retryAfterMs?.coerceIn(pollIntervalMs, MAX_RETRY_AFTER_MS)
                        ?: computeReplyBackoffMs(nextAttempts)
                    remaining += item.copy(
                        attempts = nextAttempts,
                        lastError = safeError,
                        nextRetryEpochMs = if (now > 0L && nextAttempts >= 2) safeAddEpochMs(now, backoffMs) else 0L,
                    )
                    latestStatus = "RETRY_SCHEDULED"
                    recordCommandDeliveryState(item.id, "RETRY_SCHEDULED", attempts = nextAttempts)
                    updateHealth(
                        totalRetryCount = healthSnapshotFlow.value.totalRetryCount + 1L,
                        lastErrorCategory = if (result.httpCode == 429) SmartErrorCategory.TELEGRAM_API_FAILURE else SmartErrorCategory.DELIVERY_PENDING,
                        recoveryStatus = "Retrying queued reply ($nextAttempts/$MAX_REPLY_ATTEMPTS)",
                    )
                    recordDeliveryEvent(
                        stage = TelegramDeliveryStage.REPLY_RETRY_SCHEDULED,
                        commandId = item.id,
                        detail = "Retry scheduled (attempt $nextAttempts/$MAX_REPLY_ATTEMPTS): $safeError",
                        httpCode = result.httpCode,
                        apiErrorCode = result.apiErrorCode,
                    )
                } else {
                    permanentFailures++
                    latestStatus = "PERMANENT_FAILURE"
                    recordCommandDeliveryState(item.id, "PERMANENT_FAILURE", attempts = nextAttempts)
                    recordDeliveryEvent(
                        stage = TelegramDeliveryStage.REPLY_PERMANENT_FAILURE,
                        commandId = item.id,
                        detail = "Permanent delivery failure after $nextAttempts attempts: $safeError",
                        httpCode = result.httpCode,
                        apiErrorCode = result.apiErrorCode,
                    )
                }
            }
        }
        stateMutex.withLock {
            savePendingReplies(remaining)
        }
        if (deliveredCount > 0 || permanentFailures > 0 || latestError != null) {
            val current = statusFlow.value
            statusFlow.value = current.copy(
                repliesDelivered = current.repliesDelivered + deliveredCount,
                permanentReplyFailures = current.permanentReplyFailures + permanentFailures,
                lastReplyError = if (permanentFailures > 0 || latestError != null) latestError else null,
                lastDeliveryStatus = latestStatus ?: current.lastDeliveryStatus,
            )
            botMotionStateFlow.value = when {
                permanentFailures > 0 -> TelegramBotMotionState.DELIVERY_FAILED
                remaining.isNotEmpty() -> TelegramBotMotionState.RETRYING
                deliveredCount > 0 -> TelegramBotMotionState.CONNECTED
                else -> botMotionStateFlow.value
            }
        }
    }

    private fun computeReplyBackoffMs(attemptCount: Int): Long {
        val factor = 1L shl (attemptCount - 1).coerceIn(0, 4)
        return (pollIntervalMs * factor).coerceAtMost(maxBackoffMs)
    }

    private suspend fun sendTelegramReply(
        baseUrl: String,
        botToken: String,
        chatId: String,
        text: String,
        replyMarkup: InlineKeyboardMarkupDto? = null,
    ): Boolean = sendTelegramReplyDetailed(baseUrl, botToken, chatId, text, replyMarkup).delivered

    private suspend fun sendTelegramReplyDetailed(
        baseUrl: String,
        botToken: String,
        chatId: String,
        text: String,
        replyMarkup: InlineKeyboardMarkupDto? = null,
    ): TelegramDeliveryResult {
        val safeText = securityValidator.redactSecrets(text).take(MAX_TELEGRAM_MESSAGE_LENGTH)
        return try {
            val response = telegramBotApi.sendMessage(
                url = "$baseUrl/bot$botToken/sendMessage",
                request = SendMessageRequestDto(
                    chatId = chatId,
                    text = safeText,
                    replyMarkup = replyMarkup,
                    disableWebPagePreview = true,
                ),
            )
            interpretSendMessageResponse(response)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            val safeErr = securityValidator.redactSecrets(e.message ?: "Network error during sendMessage")
            TelegramDeliveryResult(delivered = false, error = safeErr)
        }
    }

    private fun parseRetryAfterMs(
        headerValue: String?,
        errorBodyJson: String?,
        parsedBody: TelegramApiResponse<*>?,
    ): Long? {
        val fromHeader = headerValue?.trim()?.toLongOrNull()
        val fromParsed = parsedBody?.parameters?.retryAfter?.toLong()
        val fromErrorBody = if (!errorBodyJson.isNullOrBlank()) {
            runCatching {
                json.decodeFromString<TelegramApiResponse<Unit>>(errorBodyJson).parameters?.retryAfter?.toLong()
            }.getOrNull()
        } else {
            null
        }
        val seconds = fromParsed ?: fromErrorBody ?: fromHeader ?: return null
        return (seconds.coerceAtLeast(1L) * 1_000L).coerceAtMost(MAX_RETRY_AFTER_MS)
    }

    suspend fun notifyOwner(message: String): Boolean {
        val metadata = prefs.telegramMetadataFlow.first()
        val creds = credentialVault.load()
        if (!metadata.isConnected || creds == null || creds.botToken.isBlank() || creds.chatId.isBlank()) {
            return false
        }
        val settings = prefs.settingsFlow.first()
        if (!settings.telegramNotificationsEnabled) return false
        val base = telegramApiBaseUrl.trimEnd('/')
        val ownerChatId = creds.chatId.trim()
        return sendTelegramReply(base, creds.botToken, ownerChatId, message)
    }

    data class WelcomeDispatchResult(
        val delivered: Boolean,
        val usedPhoto: Boolean,
        val skippedDuplicate: Boolean = false,
        val detail: String,
    )

    /**
     * Dispatches the official T.A.R.M.S. welcome experience (photo + HTML caption + inline menu)
     * with automatic HTML message fallback if photo upload fails.
     * Deduplicates automatic post-connect sends per owner chat session unless [force] is true.
     */
    suspend fun sendWelcomeExperience(force: Boolean = false): WelcomeDispatchResult {
        val metadata = prefs.telegramMetadataFlow.first()
        val creds = credentialVault.load()
        if (!metadata.isConnected || creds == null || creds.botToken.isBlank() || creds.chatId.isBlank()) {
            return WelcomeDispatchResult(
                delivered = false,
                usedPhoto = false,
                detail = "Telegram bot is not connected.",
            )
        }
        val ownerChatId = creds.chatId.trim()
        if (!force && welcomeSentForSessionChat == ownerChatId) {
            return WelcomeDispatchResult(
                delivered = true,
                usedPhoto = false,
                skippedDuplicate = true,
                detail = "Welcome message already sent for this session.",
            )
        }
        val settings = prefs.settingsFlow.first()
        val currentStatus = statusFlow.value
        val welcome = TelegramMessageTemplates.welcome(
            connected = true,
            language = settings.telegramLanguage,
            commandsProcessed = currentStatus.commandsProcessed,
            pendingReplies = currentStatus.pendingRepliesCount,
        )
        val base = telegramApiBaseUrl.trimEnd('/')
        if (trySendWelcomePhoto(base, creds.botToken, ownerChatId, welcome)) {
            welcomeSentForSessionChat = ownerChatId
            return WelcomeDispatchResult(
                delivered = true,
                usedPhoto = true,
                detail = "Welcome banner photo and interactive Command Center sent.",
            )
        }
        val fallbackSent = sendRenderedMessage(base, creds.botToken, ownerChatId, welcome)
        if (fallbackSent) {
            welcomeSentForSessionChat = ownerChatId
            return WelcomeDispatchResult(
                delivered = true,
                usedPhoto = false,
                detail = "Welcome Command Center sent via HTML fallback (photo unavailable).",
            )
        }
        logError("sendWelcomeExperience failed: both sendPhoto and HTML fallback failed")
        return WelcomeDispatchResult(
            delivered = false,
            usedPhoto = false,
            detail = "Could not deliver welcome message to owner chat.",
        )
    }

    internal fun resetWelcomeSessionFlag() {
        welcomeSentForSessionChat = null
    }

    internal fun resetHydrationForTest() {
        hydrated = false
        nextOffset = null
        welcomeSentForSessionChat = null
        synchronized(handledWelcomeUpdateIds) { handledWelcomeUpdateIds.clear() }
    }

    private companion object {
        const val TAG = "TarmsTelegram"

        fun logWarn(message: String) {
            try {
                Log.w(TAG, message)
            } catch (_: RuntimeException) {
                // android.util.Log is stubbed in pure JVM unit tests.
            }
        }

        fun logError(message: String) {
            try {
                Log.e(TAG, message)
            } catch (_: RuntimeException) {
                // android.util.Log is stubbed in pure JVM unit tests.
            }
        }
        const val DEFAULT_TELEGRAM_API_BASE_URL = "https://api.telegram.org"
        const val ALLOWED_UPDATES_JSON = "[\"message\",\"callback_query\"]"
        const val MAX_TELEGRAM_MESSAGE_LENGTH = 3900
        const val MAX_PENDING_REPLIES = 20
        const val MAX_REPLY_ATTEMPTS = 5
        const val MAX_RETRY_AFTER_MS = 120_000L
        const val MAX_HANDLED_CALLBACK_IDS = 256
        const val MAX_DELIVERY_EVENTS = 50
        const val MAX_TRACKED_COMMAND_DELIVERY_STATES = 128
        val UI_NAVIGATION_COMMANDS = setOf(
            "/start",
            "/welcome",
            "/menu",
            "/controls",
            "/voice",
            "/tasks",
            "/status",
            "/lang",
            "/settings",
            "/help",
        )
    }
}
