package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.SendMessageRequestDto
import com.tarms.app.networking.dto.TelegramApiResponse
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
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
import javax.inject.Inject
import javax.inject.Singleton

data class PollerStatus(
    val isListening: Boolean = false,
    val lastUpdateId: Long? = null,
    val lastPollError: String? = null,
    val commandsProcessed: Int = 0,
    val pendingRepliesCount: Int = 0,
)

@Serializable
internal data class PendingTelegramReply(
    val id: String,
    val chatId: String,
    val text: String,
    val attempts: Int = 0,
)

/**
 * Direct HTTPS Telegram Bot command receiver (`getUpdates` + `sendMessage`).
 *
 * - Accepts messages ONLY from the configured owner Chat ID stored in Android Keystore.
 * - Never exposes the Bot Token in logs, exceptions, or outgoing messages.
 * - Never routes command execution results back into [CommandTranslator].
 * - Persists update offset, processed command/update IDs, and pending reply deliveries
 *   in DataStore so process restarts never replay commands and transient network drops
 *   can retry replying without re-executing Android actions.
 * - Honors Telegram HTTP 429 `retry_after` responses, backs off exponentially on transient
 *   errors, and stops immediately on HTTP 401/403 or when credentials are cleared.
 *
 * Background note: polling runs while the app process is alive; Android Doze/App Standby or
 * process termination by the OS can pause polling until the app is opened again.
 */
@Singleton
class TelegramCommandPoller @Inject constructor(
    private val telegramBotApi: TelegramBotApi,
    private val credentialVault: TelegramCredentialVault,
    private val prefs: TarmsPreferencesDataSource,
    private val commandPipeline: CommandPipeline,
    private val securityValidator: SecurityValidator,
    private val timeProvider: TimeProvider,
    private val json: Json,
) {
    internal var telegramApiBaseUrl: String = DEFAULT_TELEGRAM_API_BASE_URL
    internal var pollIntervalMs: Long = 2_000L
    internal var maxBackoffMs: Long = 30_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null
    private val stateMutex = Mutex()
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

    suspend fun pollOnce(): PollResult {
        val metadata = prefs.telegramMetadataFlow.first()
        val creds = credentialVault.load()
        if (!metadata.isConnected || creds == null || creds.botToken.isBlank() || creds.chatId.isBlank()) {
            statusFlow.value = statusFlow.value.copy(
                isListening = false,
                lastPollError = null,
                pendingRepliesCount = 0,
            )
            return PollResult(succeeded = false, shouldStop = true, error = "Telegram not connected")
        }

        ensureHydrated()

        val base = telegramApiBaseUrl.trimEnd('/')
        val token = creds.botToken
        val ownerChatId = creds.chatId.trim()

        // First retry any previously undelivered replies without re-executing their Android actions.
        flushPendingReplies(base, token)

        return try {
            val response = telegramBotApi.getUpdates(
                url = "$base/bot$token/getUpdates",
                offset = nextOffset,
                timeoutSeconds = 0,
                limit = 20,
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
                return PollResult(
                    succeeded = false,
                    shouldStop = code == 401 || code == 403,
                    retryAfterMs = retryAfterMs,
                    error = safeMsg,
                )
            }

            val updates = body.result.orEmpty().sortedBy { it.updateId }
            var processed = 0
            for (update in updates) {
                val msg = update.message
                val text = msg?.text?.trim().orEmpty()
                if (msg != null && text.isNotEmpty()) {
                    val senderChatId = msg.chat.id.toString()
                    val commandId = "tg-${update.updateId}-${msg.messageId}"
                    val incoming = IncomingTelegramCommand(
                        commandId = commandId,
                        telegramUpdateId = update.updateId,
                        senderChatId = senderChatId,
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
                        responseSender = { targetChatId, replyText ->
                            val delivered = sendTelegramReply(base, token, targetChatId, replyText)
                            if (!delivered) {
                                enqueuePendingReply(
                                    PendingTelegramReply(
                                        id = commandId,
                                        chatId = targetChatId,
                                        text = securityValidator.redactSecrets(replyText).take(MAX_TELEGRAM_MESSAGE_LENGTH),
                                        attempts = 1,
                                    ),
                                )
                            }
                        },
                    )
                    if (record.status != CommandStatus.CANCELLED) {
                        processed++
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
        const val MAX_TELEGRAM_MESSAGE_LENGTH = 3900
        const val MAX_PENDING_REPLIES = 20
        const val MAX_REPLY_ATTEMPTS = 5
        const val MAX_RETRY_AFTER_MS = 120_000L
    }
}
