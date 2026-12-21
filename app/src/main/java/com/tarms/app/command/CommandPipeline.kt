package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * End-to-end command pipeline:
 * Telegram Message → RECEIVED → TRANSLATING (text only!) → VALIDATING →
 * WAITING_FOR_PERMISSION / EXECUTING → Native Android Executor → Result →
 * separate Telegram response channel (never sent back to [CommandTranslator]).
 */
@Singleton
class CommandPipeline @Inject constructor(
    private val translator: CommandTranslator,
    private val validator: CommandValidator,
    private val executor: AndroidActionExecutor,
    private val securityValidator: SecurityValidator,
    private val timeProvider: TimeProvider,
) {
    private val historyFlow = MutableStateFlow<List<CommandExecutionRecord>>(emptyList())
    val executionHistory: StateFlow<List<CommandExecutionRecord>> = historyFlow.asStateFlow()

    suspend fun process(
        command: IncomingTelegramCommand,
        authorizedChatId: String,
        isTelegramConnected: Boolean,
        responseSender: (suspend (chatId: String, message: String) -> Unit)? = null,
    ): CommandExecutionRecord {
        val statusHistory = mutableListOf<CommandStatus>()
        fun transition(status: CommandStatus) {
            statusHistory += status
        }

        // 1. RECEIVED
        transition(CommandStatus.RECEIVED)
        val safeText = securityValidator.redactSecrets(command.text)
        val maskedChat = securityValidator.maskChatId(command.senderChatId)

        // 2. TRANSLATING — strictly ONLY the raw command text is passed to the translator.
        transition(CommandStatus.TRANSLATING)
        val translated = translator.translate(command.text)

        // 3. VALIDATING
        transition(CommandStatus.VALIDATING)
        val validation = validator.validate(
            command = command,
            translated = translated,
            authorizedChatId = authorizedChatId,
            isTelegramConnected = isTelegramConnected,
        )

        val record = when (validation) {
            is CommandValidationResult.Duplicate -> {
                transition(CommandStatus.CANCELLED)
                CommandExecutionRecord(
                    commandId = command.commandId,
                    telegramUpdateId = command.telegramUpdateId,
                    chatIdMasked = maskedChat,
                    sanitizedCommandText = safeText,
                    actionName = translated.action.actionName,
                    status = CommandStatus.CANCELLED,
                    resultMessage = validation.reason,
                    statusHistory = statusHistory.toList(),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
            is CommandValidationResult.Unauthorized -> {
                transition(CommandStatus.CANCELLED)
                // Do NOT reply to unauthorized senders!
                CommandExecutionRecord(
                    commandId = command.commandId,
                    telegramUpdateId = command.telegramUpdateId,
                    chatIdMasked = maskedChat,
                    sanitizedCommandText = safeText,
                    actionName = translated.action.actionName,
                    status = CommandStatus.CANCELLED,
                    resultMessage = validation.reason,
                    statusHistory = statusHistory.toList(),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
            is CommandValidationResult.Prohibited -> {
                validator.markProcessed(command.commandId, command.telegramUpdateId)
                transition(CommandStatus.UNSUPPORTED)
                val safeMsg = securityValidator.redactSecrets(validation.reason)
                CommandExecutionRecord(
                    commandId = command.commandId,
                    telegramUpdateId = command.telegramUpdateId,
                    chatIdMasked = maskedChat,
                    sanitizedCommandText = safeText,
                    actionName = translated.action.actionName,
                    status = CommandStatus.UNSUPPORTED,
                    resultMessage = safeMsg,
                    statusHistory = statusHistory.toList(),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
            is CommandValidationResult.Invalid -> {
                validator.markProcessed(command.commandId, command.telegramUpdateId)
                transition(CommandStatus.FAILED)
                val safeMsg = securityValidator.redactSecrets(validation.reason)
                CommandExecutionRecord(
                    commandId = command.commandId,
                    telegramUpdateId = command.telegramUpdateId,
                    chatIdMasked = maskedChat,
                    sanitizedCommandText = safeText,
                    actionName = translated.action.actionName,
                    status = CommandStatus.FAILED,
                    resultMessage = safeMsg,
                    statusHistory = statusHistory.toList(),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
            CommandValidationResult.Valid -> {
                // Mark processed before executing so concurrent retries cannot double-run.
                validator.markProcessed(command.commandId, command.telegramUpdateId)
                transition(CommandStatus.EXECUTING)
                val outcome = try {
                    executor.execute(translated.action)
                } catch (e: Exception) {
                    ExecutionOutcome(
                        status = CommandStatus.FAILED,
                        message = securityValidator.redactSecrets(
                            e.message ?: "Unexpected command execution error.",
                        ),
                    )
                }
                transition(outcome.status)
                CommandExecutionRecord(
                    commandId = command.commandId,
                    telegramUpdateId = command.telegramUpdateId,
                    chatIdMasked = maskedChat,
                    sanitizedCommandText = safeText,
                    actionName = translated.action.actionName,
                    status = outcome.status,
                    resultMessage = securityValidator.redactSecrets(outcome.message),
                    statusHistory = statusHistory.toList(),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
        }

        appendRecord(record)

        // Separate Telegram response channel — ONLY authorized owner chat receives result,
        // and the result is NEVER fed back into the translator.
        if (validation !is CommandValidationResult.Unauthorized &&
            validation !is CommandValidationResult.Duplicate &&
            responseSender != null
        ) {
            val reply = formatTelegramReply(record)
            runCatching {
                responseSender(authorizedChatId, securityValidator.redactSecrets(reply))
            }
        }

        return record
    }

    private fun appendRecord(record: CommandExecutionRecord) {
        historyFlow.update { current ->
            (listOf(record) + current).take(MAX_HISTORY)
        }
    }

    private fun formatTelegramReply(record: CommandExecutionRecord): String {
        return "[${record.status.name}] (${record.actionName})\n${record.resultMessage}"
    }

    private companion object {
        const val MAX_HISTORY = 100
    }
}
