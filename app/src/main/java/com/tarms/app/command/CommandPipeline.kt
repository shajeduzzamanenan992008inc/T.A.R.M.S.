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
 * Telegram Message → RECEIVED → OWNER AUTH VALIDATING (before translator!) →
 * TRANSLATING (authorized raw text only!) → ACTION VALIDATING →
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
        onProcessed: (suspend (commandId: String, telegramUpdateId: Long?) -> Unit)? = null,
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

        // 2. OWNER CHAT AUTHORIZATION & REPLAY CHECK — strictly BEFORE invoking translator!
        transition(CommandStatus.VALIDATING)
        val authResult = validator.authorizeSender(
            command = command,
            authorizedChatId = authorizedChatId,
            isTelegramConnected = isTelegramConnected,
        )
        if (authResult !is CommandValidationResult.Valid) {
            val (finalStatus, actionLabel, message) = when (authResult) {
                is CommandValidationResult.Unauthorized -> Triple(
                    CommandStatus.CANCELLED,
                    "UNAUTHORIZED",
                    authResult.reason,
                )
                is CommandValidationResult.Duplicate -> Triple(
                    CommandStatus.CANCELLED,
                    "DUPLICATE",
                    authResult.reason,
                )
                is CommandValidationResult.Prohibited -> {
                    validator.markProcessed(command.commandId, command.telegramUpdateId)
                    onProcessed?.invoke(command.commandId, command.telegramUpdateId)
                    Triple(
                        CommandStatus.UNSUPPORTED,
                        "PROHIBITED",
                        securityValidator.redactSecrets(authResult.reason),
                    )
                }
                is CommandValidationResult.Invalid -> {
                    validator.markProcessed(command.commandId, command.telegramUpdateId)
                    onProcessed?.invoke(command.commandId, command.telegramUpdateId)
                    Triple(
                        CommandStatus.FAILED,
                        "INVALID",
                        securityValidator.redactSecrets(authResult.reason),
                    )
                }
                CommandValidationResult.Valid -> error("Unreachable")
            }
            transition(finalStatus)
            val rejectedRecord = CommandExecutionRecord(
                commandId = command.commandId,
                telegramUpdateId = command.telegramUpdateId,
                chatIdMasked = maskedChat,
                sanitizedCommandText = safeText,
                actionName = actionLabel,
                status = finalStatus,
                resultMessage = message,
                statusHistory = statusHistory.toList(),
                timestampEpochMs = timeProvider.nowEpochMs(),
            )
            appendRecord(rejectedRecord)

            // Only notify the authorized owner for non-unauthorized, non-duplicate rejections.
            if (authResult !is CommandValidationResult.Unauthorized &&
                authResult !is CommandValidationResult.Duplicate &&
                responseSender != null
            ) {
                val reply = formatTelegramReply(rejectedRecord)
                runCatching {
                    responseSender(authorizedChatId, securityValidator.redactSecrets(reply))
                }
            }
            return rejectedRecord
        }

        // 3. TRANSLATING — strictly ONLY the authorized raw command text reaches the translator.
        transition(CommandStatus.TRANSLATING)
        val translated = translator.translate(command.text)

        // 4. ACTION VALIDATING
        val validation = validator.validateAction(translated)

        val record = when (validation) {
            is CommandValidationResult.Prohibited -> {
                validator.markProcessed(command.commandId, command.telegramUpdateId)
                onProcessed?.invoke(command.commandId, command.telegramUpdateId)
                transition(CommandStatus.UNSUPPORTED)
                CommandExecutionRecord(
                    commandId = command.commandId,
                    telegramUpdateId = command.telegramUpdateId,
                    chatIdMasked = maskedChat,
                    sanitizedCommandText = safeText,
                    actionName = translated.action.actionName,
                    status = CommandStatus.UNSUPPORTED,
                    resultMessage = securityValidator.redactSecrets(validation.reason),
                    statusHistory = statusHistory.toList(),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
            is CommandValidationResult.Invalid -> {
                validator.markProcessed(command.commandId, command.telegramUpdateId)
                onProcessed?.invoke(command.commandId, command.telegramUpdateId)
                transition(CommandStatus.FAILED)
                CommandExecutionRecord(
                    commandId = command.commandId,
                    telegramUpdateId = command.telegramUpdateId,
                    chatIdMasked = maskedChat,
                    sanitizedCommandText = safeText,
                    actionName = translated.action.actionName,
                    status = CommandStatus.FAILED,
                    resultMessage = securityValidator.redactSecrets(validation.reason),
                    statusHistory = statusHistory.toList(),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
            CommandValidationResult.Valid -> {
                // Record processed durably before executing so crashes/retries cannot double-run.
                validator.markProcessed(command.commandId, command.telegramUpdateId)
                onProcessed?.invoke(command.commandId, command.telegramUpdateId)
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
            is CommandValidationResult.Unauthorized,
            is CommandValidationResult.Duplicate,
            -> {
                transition(CommandStatus.CANCELLED)
                CommandExecutionRecord(
                    commandId = command.commandId,
                    telegramUpdateId = command.telegramUpdateId,
                    chatIdMasked = maskedChat,
                    sanitizedCommandText = safeText,
                    actionName = "CANCELLED",
                    status = CommandStatus.CANCELLED,
                    resultMessage = "Command cancelled.",
                    statusHistory = statusHistory.toList(),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
        }

        appendRecord(record)

        // Separate Telegram response channel — ONLY authorized owner chat receives result,
        // and the result is NEVER fed back into the translator.
        if (responseSender != null) {
            val reply = formatTelegramReply(record)
            runCatching {
                responseSender(authorizedChatId, securityValidator.redactSecrets(reply))
            }
        }

        return record
    }

    fun hydrateProcessedIds(commandIds: Collection<String>, updateIds: Collection<Long>) {
        validator.hydrateProcessedIds(commandIds, updateIds)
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
