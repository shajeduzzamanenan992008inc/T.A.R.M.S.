package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.SendMessageRequestDto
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
import javax.inject.Inject
import javax.inject.Singleton

data class PollerStatus(
    val isListening: Boolean = false,
    val lastUpdateId: Long? = null,
    val lastPollError: String? = null,
    val commandsProcessed: Int = 0,
)

/**
 * Direct HTTPS Telegram Bot command receiver (`getUpdates` + `sendMessage`).
 *
 * - Accepts messages ONLY from the configured owner Chat ID stored in Android Keystore.
 * - Never exposes the Bot Token in logs, exceptions, or outgoing messages.
 * - Never routes command execution results back into [CommandTranslator].
 * - Survives network drops/timeouts with bounded exponential backoff and stops immediately
 *   when credentials are wiped or [stop] is called.
 */
@Singleton
class TelegramCommandPoller @Inject constructor(
    private val telegramBotApi: TelegramBotApi,
    private val credentialVault: TelegramCredentialVault,
    private val prefs: TarmsPreferencesDataSource,
    private val commandPipeline: CommandPipeline,
    private val securityValidator: SecurityValidator,
    private val timeProvider: TimeProvider,
) {
    internal var telegramApiBaseUrl: String = DEFAULT_TELEGRAM_API_BASE_URL
    internal var pollIntervalMs: Long = 2_000L
    internal var maxBackoffMs: Long = 30_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null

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
                        delay(backoffMs)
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
        val error: String? = null,
    )

    suspend fun pollOnce(): PollResult {
        val metadata = prefs.telegramMetadataFlow.first()
        val creds = credentialVault.load()
        if (!metadata.isConnected || creds == null || creds.botToken.isBlank() || creds.chatId.isBlank()) {
            statusFlow.value = statusFlow.value.copy(isListening = false, lastPollError = null)
            return PollResult(succeeded = false, shouldStop = true, error = "Telegram not connected")
        }

        val base = telegramApiBaseUrl.trimEnd('/')
        val token = creds.botToken
        val ownerChatId = creds.chatId.trim()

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
                val safeMsg = if (code == 401 || code == 403) {
                    "Telegram Bot Token was revoked or unauthorized (HTTP $code)."
                } else {
                    "Telegram polling error (HTTP $code)."
                }
                statusFlow.value = statusFlow.value.copy(lastPollError = safeMsg)
                return PollResult(
                    succeeded = false,
                    shouldStop = code == 401 || code == 403,
                    error = safeMsg,
                )
            }

            val updates = body.result.orEmpty().sortedBy { it.updateId }
            var processed = 0
            for (update in updates) {
                val updatedOffset = update.updateId + 1L
                if (nextOffset == null || updatedOffset > (nextOffset ?: 0L)) {
                    nextOffset = updatedOffset
                }
                val msg = update.message ?: continue
                val text = msg.text?.trim().orEmpty()
                if (text.isEmpty()) continue

                val senderChatId = msg.chat.id.toString()
                val incoming = IncomingTelegramCommand(
                    commandId = "tg-${update.updateId}-${msg.messageId}",
                    telegramUpdateId = update.updateId,
                    senderChatId = senderChatId,
                    text = text,
                    receivedAtEpochMs = timeProvider.nowEpochMs(),
                )

                val record = commandPipeline.process(
                    command = incoming,
                    authorizedChatId = ownerChatId,
                    isTelegramConnected = true,
                    responseSender = { targetChatId, replyText ->
                        sendTelegramReply(base, token, targetChatId, replyText)
                    },
                )
                if (record.status != CommandStatus.CANCELLED) {
                    processed++
                }
            }

            statusFlow.value = statusFlow.value.copy(
                lastUpdateId = nextOffset?.minus(1L),
                lastPollError = null,
                commandsProcessed = statusFlow.value.commandsProcessed + processed,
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

    private suspend fun sendTelegramReply(
        baseUrl: String,
        botToken: String,
        chatId: String,
        text: String,
    ) {
        val safeText = securityValidator.redactSecrets(text).take(MAX_TELEGRAM_MESSAGE_LENGTH)
        runCatching {
            telegramBotApi.sendMessage(
                url = "$baseUrl/bot$botToken/sendMessage",
                request = SendMessageRequestDto(
                    chatId = chatId,
                    text = safeText,
                ),
            )
        }
    }

    private companion object {
        const val DEFAULT_TELEGRAM_API_BASE_URL = "https://api.telegram.org"
        const val MAX_TELEGRAM_MESSAGE_LENGTH = 3900
    }
}
