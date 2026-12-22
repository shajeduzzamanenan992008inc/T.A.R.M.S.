package com.tarms.app.control.delivery

import com.tarms.app.control.dispatch.AndroidActionDispatcher
import com.tarms.app.control.dispatch.NaturalLanguageCommandEnvelope
import com.tarms.app.control.ledger.CommandExecutionLedger
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.RemoteCommandDto
import com.tarms.app.networking.dto.SendMessageRequestDto
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

data class TelegramListenerState(
    val isRunning: Boolean = false,
    val transportMode: TelegramConnectionMode? = null,
    val lastPollEpochMs: Long = 0L,
    val commandsProcessed: Int = 0,
    val statusNote: String = "Idle — connect Telegram bot to enable remote commands.",
)

/**
 * Secondary command delivery coordinator supporting:
 * 1. BACKEND_PROXY commands delivered via [BackendDeliveredCommandBus] from authenticated heartbeats.
 * 2. Manual in-app console polling triggered explicitly by [com.tarms.app.presentation.screens.intelligence.CommandIntelligenceViewModel].
 *
 * NOTE (Phase 5): The single authoritative automatic direct-Telegram polling path launched by
 * [com.tarms.app.TarmsApplication] is `TelegramCommandPoller -> CommandPipeline ->
 * HybridLanguageIdentifier + LocalNaturalLanguageCommandTranslator (CommandUnderstandingResult)`.
 *
 * Every natural-language command here is forwarded strictly through [AndroidActionDispatcher] (never bypassing
 * the privacy-isolated translator or fail-closed [CommandValidator]).
 */
@Singleton
class TelegramCommandCoordinator @Inject constructor(
    private val telegramConnectionRepository: TelegramConnectionRepository,
    private val telegramVault: TelegramCredentialVault,
    private val telegramBotApi: TelegramBotApi,
    private val backendDeliveredCommandBus: BackendDeliveredCommandBus,
    private val advancedManagementRepository: AdvancedManagementRepository,
    private val actionDispatcher: AndroidActionDispatcher,
    private val ledger: CommandExecutionLedger,
    private val securityValidator: SecurityValidator,
) {
    internal var telegramApiBaseUrl: String = TELEGRAM_API_BASE_URL
    internal var pollIntervalMs: Long = DEFAULT_POLL_INTERVAL_MS

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)
    private val pollMutex = Mutex()
    private var pollingJob: Job? = null

    private val listenerStateFlow = MutableStateFlow(TelegramListenerState())
    val listenerState: StateFlow<TelegramListenerState> = listenerStateFlow.asStateFlow()

    fun start() {
        if (!started.compareAndSet(false, true)) return

        scope.launch {
            telegramConnectionRepository.connectionState.collectLatest { status ->
                when (status) {
                    is TelegramConnectionStatus.Connected -> {
                        startDirectPolling()
                    }

                    is TelegramConnectionStatus.Disconnected -> {
                        stopDirectPolling(resetOffset = true)
                        listenerStateFlow.update {
                            it.copy(
                                isRunning = false,
                                transportMode = null,
                                statusNote = status.reason,
                            )
                        }
                    }

                    is TelegramConnectionStatus.Failed -> {
                        stopDirectPolling(resetOffset = false)
                        listenerStateFlow.update {
                            it.copy(
                                isRunning = false,
                                statusNote = "Telegram listener paused: ${status.message}",
                            )
                        }
                    }

                    TelegramConnectionStatus.Connecting -> Unit
                }
            }
        }

        scope.launch {
            backendDeliveredCommandBus.deliveredCommands.collect { commands ->
                processBackendCommands(commands)
            }
        }
    }

    private fun startDirectPolling() {
        if (pollingJob?.isActive == true) return
        listenerStateFlow.update {
            it.copy(
                isRunning = true,
                transportMode = TelegramConnectionMode.DIRECT_HTTPS,
                statusNote = "Direct Telegram HTTPS command listener active.",
            )
        }
        pollingJob = scope.launch {
            while (isActive) {
                pollDirectTelegramOnce()
                delay(pollIntervalMs)
            }
        }
    }

    private suspend fun stopDirectPolling(resetOffset: Boolean) {
        pollingJob?.cancel()
        pollingJob = null
        if (resetOffset) {
            ledger.resetTelegramUpdateOffset()
        }
    }

    suspend fun pollDirectTelegramOnce(): Int = pollMutex.withLock {
        val creds = telegramVault.load() ?: return@withLock 0
        if (creds.botToken.isBlank() || creds.chatId.isBlank()) {
            return@withLock 0
        }

        val base = telegramApiBaseUrl.trimEnd('/')
        val offset = ledger.getLastTelegramUpdateOffset()
        val response = runCatching {
            telegramBotApi.getUpdates(
                url = "$base/bot${creds.botToken}/getUpdates",
                offset = offset,
                timeoutSeconds = 0,
                limit = 20,
            )
        }.getOrElse { err ->
            listenerStateFlow.update {
                it.copy(
                    lastPollEpochMs = System.currentTimeMillis(),
                    statusNote = "Telegram poll error: ${securityValidator.redactSecrets(err.message ?: "network error")}",
                )
            }
            return@withLock 0
        }

        val body = response.body()
        if (!response.isSuccessful || body == null || !body.ok || body.result == null) {
            listenerStateFlow.update {
                it.copy(
                    lastPollEpochMs = System.currentTimeMillis(),
                    statusNote = "Telegram getUpdates HTTP ${response.code()}.",
                )
            }
            return@withLock 0
        }

        var processed = 0
        val updates = body.result.sortedBy { it.updateId }
        for (update in updates) {
            if (update.updateId > 0L) {
                ledger.advanceTelegramUpdateOffset(update.updateId + 1L)
            }
            val msg = update.message ?: continue
            val text = msg.text?.trim().orEmpty()
            if (text.isEmpty()) continue

            val incomingChatId = msg.chat.id.toString()
            if (!isAuthorizedDirectSender(msg, creds.chatId)) {
                continue
            }
            val cleanText = stripOptionalNlPrefix(text)

            if (isHelpSlashCommand(text)) {
                sendSafeReply(
                    base = base,
                    botToken = creds.botToken,
                    chatId = creds.chatId,
                    replyToMessageId = msg.messageId.takeIf { it > 0L },
                    text = buildTelegramHelpSummary(),
                )
                processed++
                continue
            }

            val result = actionDispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "tg_${update.updateId}",
                    rawText = cleanText,
                    origin = CommandOrigin.TELEGRAM_DIRECT,
                    senderChatId = incomingChatId,
                ),
            )
            processed++

            sendSafeReply(
                base = base,
                botToken = creds.botToken,
                chatId = creds.chatId,
                replyToMessageId = msg.messageId.takeIf { it > 0L },
                text = formatTelegramReply(result),
            )
        }

        listenerStateFlow.update {
            it.copy(
                lastPollEpochMs = System.currentTimeMillis(),
                commandsProcessed = it.commandsProcessed + processed,
                statusNote = if (processed > 0) {
                    "Processed $processed Telegram command(s)."
                } else {
                    "Direct Telegram listener active."
                },
            )
        }
        processed
    }

    internal fun isAuthorizedDirectSender(
        msg: com.tarms.app.networking.dto.TelegramMessageDto,
        expectedOwnerChatId: String,
    ): Boolean {
        val chatType = msg.chat.type.trim().lowercase()
        if (chatType.isNotEmpty() && chatType != "private") return false
        if (!constantTimeEquals(msg.chat.id.toString(), expectedOwnerChatId)) return false
        val from = msg.from ?: return true
        return constantTimeEquals(from.id.toString(), expectedOwnerChatId)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val left = a.trim()
        val right = b.trim()
        if (left.isEmpty() || right.isEmpty()) return false
        return java.security.MessageDigest.isEqual(
            left.toByteArray(Charsets.UTF_8),
            right.toByteArray(Charsets.UTF_8),
        )
    }

    suspend fun processBackendCommands(commands: List<RemoteCommandDto>) {
        for (cmd in commands) {
            if (!cmd.commandType.equals("NL_DEVICE_COMMAND", ignoreCase = true)) {
                continue
            }
            val rawText = cmd.payload["rawText"].orEmpty().trim()
            if (rawText.isEmpty()) {
                advancedManagementRepository.ackCommand(
                    commandId = cmd.commandId,
                    status = "FAILED",
                    resultSummary = "Empty natural-language command payload rejected.",
                )
                continue
            }

            val result = actionDispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = cmd.commandId,
                    rawText = stripOptionalNlPrefix(rawText),
                    origin = CommandOrigin.TELEGRAM_BACKEND_PROXY,
                    senderChatId = cmd.payload["chatId"],
                    deviceId = cmd.deviceId,
                    sessionId = cmd.sessionId,
                ),
            )

            val ackStatus = when (result.status) {
                ActionExecutionStatus.SUCCESS -> "COMPLETED"
                ActionExecutionStatus.NEEDS_USER_ACTION -> "AWAITING_DEVICE_APPROVAL"
                ActionExecutionStatus.REJECTED,
                ActionExecutionStatus.UNSUPPORTED,
                -> "REJECTED"
                ActionExecutionStatus.FAILED -> "FAILED"
            }

            advancedManagementRepository.ackCommand(
                commandId = cmd.commandId,
                status = ackStatus,
                resultSummary = formatTelegramReply(result),
            )

            listenerStateFlow.update {
                it.copy(
                    lastPollEpochMs = System.currentTimeMillis(),
                    commandsProcessed = it.commandsProcessed + 1,
                    statusNote = "Processed relayed command ${result.actionId} (${result.status.name}).",
                )
            }
        }
    }

    private suspend fun sendSafeReply(
        base: String,
        botToken: String,
        chatId: String,
        replyToMessageId: Long?,
        text: String,
    ) {
        val redacted = securityValidator.redactSecrets(text).take(MAX_TELEGRAM_TEXT_LEN)
        runCatching {
            telegramBotApi.sendMessage(
                url = "$base/bot$botToken/sendMessage",
                request = SendMessageRequestDto(
                    chatId = chatId,
                    text = redacted,
                    replyToMessageId = replyToMessageId,
                ),
            )
        }
    }

    private fun stripOptionalNlPrefix(text: String): String {
        val trimmed = text.trim()
        return when {
            trimmed.startsWith("/cmd ", ignoreCase = true) -> trimmed.removeRange(0, 5).trim()
            trimmed.startsWith("/nl ", ignoreCase = true) -> trimmed.removeRange(0, 4).trim()
            else -> trimmed
        }
    }

    private fun isHelpSlashCommand(text: String): Boolean {
        val firstToken = text.trim().substringBefore(' ').substringBefore('@').lowercase()
        return firstToken == "/start" || firstToken == "/help"
    }

    private fun formatTelegramReply(result: ActionExecutionResult): String {
        val header = "[T.A.R.M.S.] ${result.status.name} · ${result.actionId}"
        val hint = result.userActionHint.takeIf { it.isNotBlank() }?.let { "\nNext: $it" }.orEmpty()
        return securityValidator.redactSecrets("$header\n${result.summary}$hint")
    }

    private fun buildTelegramHelpSummary(): String = listOf(
        "T.A.R.M.S. AI Command Control (English · বাংলা · Banglish)",
        "• System: \"Bluetooth on koro\", \"Wi-Fi settings open koro\", \"Volume 50% koro\", \"Brightness 80% koro\"",
        "• Apps: \"YouTube open koro\", \"Installed apps show koro\", \"Chrome uninstall koro\"",
        "• Device: \"Phone storage check koro\", \"Battery check koro\", \"RAM status\", \"Phone lock koro\"",
        "• Phone Calls: type a number (e.g. \"01712345678\" or \"call +8801712345678\") to call, or \"call end\" / \"কল কাটো\" to hang up",
        "• Screen & Accessibility: \"Screen share start koro\", \"Scroll down\", \"Back jao\", \"Home jao\"",
        "• Authorized Files: \"File picker open koro\", \"Authorized files show koro\"",
        "Privacy: Only command text enters AI. Diagnostics, vaults, and files stay strictly on-device.",
    ).joinToString("\n")

    private companion object {
        const val TELEGRAM_API_BASE_URL = "https://api.telegram.org"
        const val DEFAULT_POLL_INTERVAL_MS = 4_000L
        const val MAX_TELEGRAM_TEXT_LEN = 3800
    }
}
