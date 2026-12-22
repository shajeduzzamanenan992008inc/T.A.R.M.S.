package com.tarms.app.command

import android.content.Context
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
import javax.inject.Inject
import javax.inject.Singleton

data class PollerStatus(
    val isListening: Boolean = false,
    val lastUpdateId: Long? = null,
    val lastPollError: String? = null,
    val commandsProcessed: Int = 0,
    val pendingRepliesCount: Int = 0,
    val callbacksHandled: Int = 0,
    val voiceNoticesSent: Int = 0,
    val voiceCommandsExecuted: Int = 0,
)

@Serializable
internal data class PendingTelegramReply(
    val id: String,
    val chatId: String,
    val text: String,
    val attempts: Int = 0,
)

/**
 * Direct HTTPS Telegram Bot command receiver (`getUpdates`, `sendMessage`, `sendPhoto`,
 * `editMessageText`, and `answerCallbackQuery`).
 *
 * - Accepts messages AND inline callback queries ONLY from the configured owner Chat ID stored in Keystore.
 * - Never exposes the Bot Token in logs, exceptions, or outgoing messages.
 * - Routes every real device action button directly through the single existing [CommandPipeline].
 * - Uses official welcome photo derivative (`res/raw/tarms_telegram_welcome.jpg`) with HTML/plain fallback.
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
    internal var customWelcomePhotoLoaderForTest: (() -> ByteArray?)? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null
    private val stateMutex = Mutex()
    private val pollMutex = Mutex()
    private val handledCallbackIds = LinkedHashSet<String>()
    private var hydrated = false

    private val statusFlow = MutableStateFlow(PollerStatus())
    val status: StateFlow<PollerStatus> = statusFlow.asStateFlow()

    @Volatile
    private var nextOffset: Long? = null

    fun start() {
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            var backoffMs = pollIntervalMs
            statusFlow.value = statusFlow.value.copy(isListening = true, lastPollError = null)
            try {
                while (isActive) {
                    val result = pollOnce()
                    if (result.shouldStop) {
                        break
                    }
                    if (result.succeeded) {
                        backoffMs = pollIntervalMs
                        delay(pollIntervalMs)
                    } else {
                        val waitMs = result.retryAfterMs?.coerceIn(pollIntervalMs, MAX_RETRY_AFTER_MS)
                            ?: backoffMs
                        delay(waitMs)
                        backoffMs = (backoffMs * 2).coerceAtMost(maxBackoffMs)
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } finally {
                statusFlow.value = statusFlow.value.copy(isListening = false)
            }
        }
    }

    fun stop() {
        pollingJob?.cancel()
        pollingJob = null
        statusFlow.value = statusFlow.value.copy(isListening = false)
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
                val code = response.code()
                val retryAfterMs = if (code == 429) {
                    parseRetryAfterMs(response.headers()["Retry-After"], response.errorBody()?.string(), body)
                } else {
                    null
                }
                val safeMsg = when (code) {
                    401, 403 -> "Telegram Bot Token was revoked or unauthorized (HTTP $code)."
                    429 -> "Telegram rate limit reached (HTTP 429). Pausing before retrying."
                    else -> "Telegram polling error (HTTP $code)."
                }
                statusFlow.value = statusFlow.value.copy(lastPollError = safeMsg)
                return@withLock PollResult(
                    succeeded = false,
                    shouldStop = code == 401 || code == 403,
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
            statusFlow.value = statusFlow.value.copy(
                lastUpdateId = nextOffset?.minus(1L),
                lastPollError = null,
                commandsProcessed = statusFlow.value.commandsProcessed + processed,
                pendingRepliesCount = pendingCount,
            )
            PollResult(succeeded = true, processedCount = processed)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            val safeError = securityValidator.redactSecrets(
                e.message ?: "Network interruption during Telegram polling.",
            )
            statusFlow.value = statusFlow.value.copy(lastPollError = safeError)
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
                        val notice = TelegramMessageTemplates.voiceMessageReceivedNotice(receiveResult.durationSeconds)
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
                        )
                        return sendRenderedMessage(base, token, ownerChatId, notice)
                    }
                    is VoiceReceiveResult.ValidationRejected -> {
                        val notice = TelegramMessageTemplates.voiceCommandErrorNotice(
                            reason = receiveResult.reason,
                            durationSeconds = receiveResult.durationSeconds,
                        )
                        return sendRenderedMessage(base, token, ownerChatId, notice)
                    }
                    is VoiceReceiveResult.DownloadFailed -> {
                        val notice = TelegramMessageTemplates.voiceCommandErrorNotice(
                            reason = receiveResult.reason,
                            durationSeconds = receiveResult.durationSeconds,
                        )
                        return sendRenderedMessage(base, token, ownerChatId, notice)
                    }
                    is VoiceReceiveResult.TranscriptionFailed -> {
                        val notice = TelegramMessageTemplates.voiceCommandErrorNotice(
                            reason = receiveResult.reason,
                            durationSeconds = receiveResult.durationSeconds,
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
        val incoming = IncomingTelegramCommand(
            commandId = commandId,
            telegramUpdateId = updateId,
            senderChatId = pipelineSenderChatId,
            text = text,
            receivedAtEpochMs = timeProvider.nowEpochMs(),
        )
        val record = commandPipeline.process(
            command = incoming,
            authorizedChatId = ownerChatId,
            isTelegramConnected = true,
            onProcessed = { cmdId, updId ->
                prefs.recordTelegramProcessedCommand(cmdId, updId)
            },
            responseSender = { targetChatId, _ ->
                // Send formatted branded result using real execution record & user style preference.
                val latest = commandPipeline.executionHistory.value.firstOrNull { it.commandId == commandId }
                val rendered = if (latest != null && voiceTranscript != null) {
                    TelegramMessageTemplates.voiceCommandResult(
                        transcript = voiceTranscript,
                        durationSeconds = voiceDurationSeconds,
                        record = latest,
                        style = settings.telegramResponseStyle,
                    )
                } else if (latest != null) {
                    TelegramMessageTemplates.commandResult(latest, settings.telegramResponseStyle)
                } else {
                    TelegramRenderedMessage(
                        textHtml = TelegramMessageTemplates.escapeHtml(securityValidator.redactSecrets(text)),
                        plainFallback = securityValidator.redactSecrets(text),
                    )
                }
                val delivered = sendRenderedMessage(base, token, targetChatId, rendered)
                if (!delivered) {
                    enqueuePendingReply(
                        PendingTelegramReply(
                            id = commandId,
                            chatId = targetChatId,
                            text = securityValidator.redactSecrets(rendered.plainFallback).take(MAX_TELEGRAM_MESSAGE_LENGTH),
                            attempts = 1,
                        ),
                    )
                }
            },
        )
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
    ): Boolean {
        val currentStatus = statusFlow.value
        val rendered = when (cmdToken) {
            "/start", "/welcome" -> {
                val welcome = TelegramMessageTemplates.welcome(
                    connected = true,
                    language = language,
                    commandsProcessed = currentStatus.commandsProcessed,
                    pendingReplies = currentStatus.pendingRepliesCount,
                )
                if (trySendWelcomePhoto(base, token, ownerChatId, welcome)) {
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
            "/controls" -> TelegramMessageTemplates.androidControls()
            "/voice" -> TelegramMessageTemplates.voiceIntelligenceInfo(language)
            "/tasks" -> appendTaskMonitorSummary(
                TelegramMessageTemplates.taskMonitor(commandPipeline.executionHistory.value, currentStatus),
            )
            "/status" -> TelegramMessageTemplates.systemStatus(true, currentStatus, language, style)
            "/lang" -> TelegramMessageTemplates.languageMenu(language)
            "/settings" -> TelegramMessageTemplates.settingsMenu(language, style)
            "/help" -> TelegramMessageTemplates.helpGuide()
            else -> return false
        }
        return sendRenderedMessage(base, token, ownerChatId, rendered)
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
                responseSender = { targetChatId, _ ->
                    val latest = commandPipeline.executionHistory.value.firstOrNull { it.commandId == commandId }
                    if (latest != null) {
                        val rendered = TelegramMessageTemplates.commandResult(latest, style)
                        sendRenderedMessage(base, token, targetChatId, rendered)
                    }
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
            TelegramMessageTemplates.CB_CONTROLS -> TelegramMessageTemplates.androidControls()
            TelegramMessageTemplates.CB_VOICE -> TelegramMessageTemplates.voiceIntelligenceInfo(language)
            TelegramMessageTemplates.CB_TASKS, TelegramMessageTemplates.CB_HISTORY -> appendTaskMonitorSummary(
                TelegramMessageTemplates.taskMonitor(commandPipeline.executionHistory.value, currentStatus),
            )
            TelegramMessageTemplates.CB_STATUS, TelegramMessageTemplates.CB_DIAG ->
                TelegramMessageTemplates.systemStatus(true, currentStatus, language, style)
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
            -> TelegramMessageTemplates.responseStyleMenu(style)
            TelegramMessageTemplates.CB_SETTINGS -> TelegramMessageTemplates.settingsMenu(language, style)
            TelegramMessageTemplates.CB_DISCONNECT_PROMPT -> TelegramMessageTemplates.disconnectConfirmation()
            TelegramMessageTemplates.CB_HELP -> TelegramMessageTemplates.helpGuide()
            TelegramMessageTemplates.CB_PERMS -> TelegramMessageTemplates.systemStatus(true, currentStatus, language, style)
            else -> {
                answerCallback(base, token, cbId, "Unsupported menu action.")
                return false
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

    private fun appendTaskMonitorSummary(base: TelegramRenderedMessage): TelegramRenderedMessage {
        val hub = taskMonitoringHub ?: return base
        if (hub.snapshot.value.tasks.isEmpty()) return base
        val extraPlain = hub.formatTelegramStatusSummary(maxTasks = 4)
        val extraHtml = TelegramMessageTemplates.escapeHtml(extraPlain)
        return base.copy(
            textHtml = "${base.textHtml}\n\n<b>Orchestrated Tasks</b>\n$extraHtml",
            plainFallback = "${base.plainFallback}\n\nOrchestrated Tasks\n$extraPlain",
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

    private suspend fun trySendWelcomePhoto(
        baseUrl: String,
        botToken: String,
        chatId: String,
        rendered: TelegramRenderedMessage,
    ): Boolean {
        val loader = customWelcomePhotoLoaderForTest ?: welcomePhotoLoader
        val bytes = loader() ?: return false
        if (!TARMSBrandSystem.isWelcomePhotoSizeSafe(bytes.size.toLong())) return false
        val safeCaption = securityValidator.redactSecrets(rendered.photoCaptionHtml ?: rendered.textHtml)
            .take(TelegramMessageTemplates.TELEGRAM_CAPTION_MAX)
        val markupJson = rendered.replyMarkup?.let { json.encodeToString(InlineKeyboardMarkupDto.serializer(), it) }
        return try {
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
            response.isSuccessful && response.body()?.ok == true
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun editRenderedMessage(
        baseUrl: String,
        botToken: String,
        chatId: String,
        messageId: Long,
        rendered: TelegramRenderedMessage,
    ): Boolean {
        val safeHtml = securityValidator.redactSecrets(rendered.textHtml).take(MAX_TELEGRAM_MESSAGE_LENGTH)
        return try {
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
            response.isSuccessful && response.body()?.ok == true
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            false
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
        } catch (_: Exception) {
            // Best-effort toast acknowledgement.
        }
    }

    private suspend fun sendRenderedMessage(
        baseUrl: String,
        botToken: String,
        chatId: String,
        rendered: TelegramRenderedMessage,
    ): Boolean {
        val safeHtml = securityValidator.redactSecrets(rendered.textHtml).take(MAX_TELEGRAM_MESSAGE_LENGTH)
        var shouldFallbackPlain = false
        val htmlSent = try {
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
            if (response.isSuccessful && response.body()?.ok == true) {
                true
            } else {
                // Fall back to plain text only when Telegram rejects HTML formatting (HTTP 400).
                shouldFallbackPlain = response.code() == 400
                false
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            false
        }
        if (htmlSent) return true
        if (!shouldFallbackPlain) return false

        return sendTelegramReply(baseUrl, botToken, chatId, rendered.plainFallback)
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
        } else {
            prefs.saveTelegramPendingRepliesJson(json.encodeToString(replies.takeLast(MAX_PENDING_REPLIES)))
        }
        statusFlow.value = statusFlow.value.copy(pendingRepliesCount = replies.size.coerceAtMost(MAX_PENDING_REPLIES))
    }

    private suspend fun enqueuePendingReply(reply: PendingTelegramReply) = stateMutex.withLock {
        val existing = loadPendingReplies().filterNot { it.id == reply.id }
        savePendingReplies(existing + reply)
    }

    private suspend fun flushPendingReplies(baseUrl: String, botToken: String) {
        val pending = stateMutex.withLock { loadPendingReplies() }
        if (pending.isEmpty()) return
        val remaining = mutableListOf<PendingTelegramReply>()
        for (item in pending) {
            val delivered = sendTelegramReply(baseUrl, botToken, item.chatId, item.text)
            if (!delivered && item.attempts + 1 < MAX_REPLY_ATTEMPTS) {
                remaining += item.copy(attempts = item.attempts + 1)
            }
        }
        stateMutex.withLock {
            savePendingReplies(remaining)
        }
    }

    private suspend fun sendTelegramReply(
        baseUrl: String,
        botToken: String,
        chatId: String,
        text: String,
    ): Boolean {
        val safeText = securityValidator.redactSecrets(text).take(MAX_TELEGRAM_MESSAGE_LENGTH)
        return try {
            val response = telegramBotApi.sendMessage(
                url = "$baseUrl/bot$botToken/sendMessage",
                request = SendMessageRequestDto(
                    chatId = chatId,
                    text = safeText,
                ),
            )
            response.isSuccessful && response.body()?.ok == true
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            false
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

    internal fun resetHydrationForTest() {
        hydrated = false
        nextOffset = null
    }

    private companion object {
        const val DEFAULT_TELEGRAM_API_BASE_URL = "https://api.telegram.org"
        const val ALLOWED_UPDATES_JSON = "[\"message\",\"callback_query\"]"
        const val MAX_TELEGRAM_MESSAGE_LENGTH = 3900
        const val MAX_PENDING_REPLIES = 20
        const val MAX_REPLY_ATTEMPTS = 5
        const val MAX_RETRY_AFTER_MS = 120_000L
        const val MAX_HANDLED_CALLBACK_IDS = 256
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
