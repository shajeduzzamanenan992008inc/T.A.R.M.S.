package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.ConversationContextTracker
import com.tarms.app.intelligence.cloud.CloudCommandIntelligenceProvider
import com.tarms.app.intelligence.cloud.CloudCommandRequest
import com.tarms.app.intelligence.cloud.CloudIntelligenceConfig
import com.tarms.app.intelligence.cloud.CloudProviderResult
import com.tarms.app.intelligence.cloud.DisabledCloudCommandIntelligenceProvider
import com.tarms.app.intelligence.lid.HybridLanguageIdentifier
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * End-to-end Phase 4 command pipeline:
 * Telegram Message → RECEIVED → OWNER AUTH VALIDATING (strictly before LID/translator/cloud!) →
 * Language Detection (ML Kit + Banglish Char N-gram LR) → Offline Command Understanding
 * (+ TTL conversation context follow-up) → Optional Cloud Fallback (disabled by default;
 * minimal payload; strict schema check) → Action Validation → Permission Readiness →
 * Native Android Executor → Actual Result Verification → Separate Telegram Response Channel.
 */
@Singleton
class CommandPipeline @Inject constructor(
    private val translator: CommandTranslator,
    private val validator: CommandValidator,
    private val executor: AndroidActionExecutor,
    private val securityValidator: SecurityValidator,
    private val timeProvider: TimeProvider,
    private val languageIdentifier: HybridLanguageIdentifier,
    private val contextTracker: ConversationContextTracker,
    private val cloudProvider: CloudCommandIntelligenceProvider,
) {
    /**
     * Backwards-compatible constructor preserving existing unit & Robolectric tests.
     */
    constructor(
        translator: CommandTranslator,
        validator: CommandValidator,
        executor: AndroidActionExecutor,
        securityValidator: SecurityValidator,
        timeProvider: TimeProvider,
    ) : this(
        translator = translator,
        validator = validator,
        executor = executor,
        securityValidator = securityValidator,
        timeProvider = timeProvider,
        languageIdentifier = HybridLanguageIdentifier.LocalOnly,
        contextTracker = ConversationContextTracker(timeProvider),
        cloudProvider = DisabledCloudCommandIntelligenceProvider,
    )

    private val historyFlow = MutableStateFlow<List<CommandExecutionRecord>>(emptyList())
    val executionHistory: StateFlow<List<CommandExecutionRecord>> = historyFlow.asStateFlow()

    @Volatile
    private var lastEligibleAction: CommandAction? = null

    suspend fun process(
        command: IncomingTelegramCommand,
        authorizedChatId: String,
        isTelegramConnected: Boolean,
        onProcessed: (suspend (commandId: String, telegramUpdateId: Long?) -> Unit)? = null,
        responseSender: (suspend (chatId: String, message: String) -> Unit)? = null,
        resultSender: (suspend (chatId: String, record: CommandExecutionRecord) -> Unit)? = null,
        onResponseError: ((commandId: String, errorMessage: String) -> Unit)? = null,
        onStageChanged: (suspend (CommandStatus) -> Unit)? = null,
    ): CommandExecutionRecord {
        val statusHistory = mutableListOf<CommandStatus>()
        suspend fun transition(status: CommandStatus) {
            statusHistory += status
            if (onStageChanged != null) {
                try {
                    onStageChanged(status)
                } catch (c: CancellationException) {
                    throw c
                } catch (_: Exception) {
                    // UI/progress rendering failures must never fail or interrupt command execution.
                }
            }
        }

        // 1. RECEIVED
        transition(CommandStatus.RECEIVED)
        val safeText = securityValidator.redactSecrets(command.text)
        val maskedChat = securityValidator.maskChatId(command.senderChatId)

        // 2. OWNER CHAT AUTHORIZATION & REPLAY CHECK — strictly BEFORE LID, translator, or cloud!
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

            if (authResult !is CommandValidationResult.Unauthorized &&
                authResult !is CommandValidationResult.Duplicate
            ) {
                dispatchReply(
                    authorizedChatId = authorizedChatId,
                    record = rejectedRecord,
                    responseSender = responseSender,
                    resultSender = resultSender,
                    onResponseError = onResponseError,
                )
            }
            return rejectedRecord
        }

        // 2b. ATOMIC IN-FLIGHT RESERVATION (prevents concurrent duplicate commandId/updateId races)
        if (!validator.reserveInFlight(command.commandId, command.telegramUpdateId)) {
            transition(CommandStatus.CANCELLED)
            val dupRecord = CommandExecutionRecord(
                commandId = command.commandId,
                telegramUpdateId = command.telegramUpdateId,
                chatIdMasked = maskedChat,
                sanitizedCommandText = safeText,
                actionName = "DUPLICATE",
                status = CommandStatus.CANCELLED,
                resultMessage = "Duplicate concurrent command ignored to prevent repeat execution.",
                statusHistory = statusHistory.toList(),
                timestampEpochMs = timeProvider.nowEpochMs(),
            )
            appendRecord(dupRecord)
            return dupRecord
        }

        try {
            // 3. UNIFIED HYBRID LANGUAGE DETECTION + TRANSLATION + CONTEXT + OPTIONAL CLOUD FALLBACK
            transition(CommandStatus.TRANSLATING)
            val lidResult = languageIdentifier.identify(command.text)
            val understanding = translator.translateWithLanguage(command.text, lidResult)
            val offlineTranslated = understanding.translatedCommand

            val contextResolved = if (shouldTryContextFollowUp(offlineTranslated)) {
                contextTracker.resolveFollowUp(command.text, offlineTranslated)
            } else {
                null
            }
            val localCandidate = contextResolved ?: offlineTranslated

        var translationSource = when {
            contextResolved != null -> "offline-context-v4"
            understanding.parserSource.isBlank() || understanding.parserSource == "local-deterministic-v3" -> "offline-hybrid-v4"
            else -> understanding.parserSource
        }

        val translated = if (shouldInvokeCloudFallback(localCandidate, understanding.needsCloudFallback)) {
            val cloudResult = cloudProvider.interpret(
                CloudCommandRequest(
                    commandText = command.text,
                    detectedLanguageTag = understanding.languageTag,
                ),
            )
            when (cloudResult) {
                is CloudProviderResult.Success -> {
                    translationSource = "cloud-${cloudProvider.providerName}"
                    cloudResult.command.toTranslatedCommand(engine = translationSource)
                }
                else -> {
                    if (cloudResult !is CloudProviderResult.Disabled) {
                        translationSource = "offline-fallback-after-cloud-${cloudResult::class.simpleName}"
                    }
                    localCandidate
                }
            }
        } else {
            localCandidate
        }

        // 4. STRICT LOCAL ACTION VALIDATING (applies identically to offline AND cloud outputs!)
        val validation = validator.validateAction(translated)

        val record = when (validation) {
            is CommandValidationResult.Prohibited -> {
                validator.markProcessed(command.commandId, command.telegramUpdateId)
                onProcessed?.invoke(command.commandId, command.telegramUpdateId)
                contextTracker.clear()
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
                    languageTag = understanding.languageTag,
                    translationSource = translationSource,
                    requiresConfirmation = translated.requiresConfirmation,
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
                    languageTag = understanding.languageTag,
                    translationSource = translationSource,
                    requiresConfirmation = translated.requiresConfirmation,
                )
            }
            CommandValidationResult.Valid -> {
                validator.markProcessed(command.commandId, command.telegramUpdateId)
                onProcessed?.invoke(command.commandId, command.telegramUpdateId)
                transition(CommandStatus.EXECUTING)
                val execStartMs = timeProvider.nowEpochMs()
                val outcome = try {
                    when (val action = translated.action) {
                        CommandAction.ShowCommandHistory -> buildHistoryOutcome()
                        CommandAction.RepeatLastCommand -> {
                            val previous = lastEligibleAction
                            if (previous == null) {
                                ExecutionOutcome(
                                    status = CommandStatus.UNSUPPORTED,
                                    message = "No eligible previous command to repeat yet. Send a command first.",
                                )
                            } else {
                                executor.execute(previous)
                            }
                        }
                        CommandAction.EmergencyStop -> {
                            lastEligibleAction = null
                            contextTracker.clear()
                            executor.execute(action)
                        }
                        CommandAction.Disconnect -> {
                            lastEligibleAction = null
                            contextTracker.clear()
                            executor.execute(action)
                        }
                        else -> {
                            val result = executor.execute(action)
                            if (isRepeatableAction(action) &&
                                (result.status == CommandStatus.SUCCESS || result.status == CommandStatus.WAITING_FOR_PERMISSION)
                            ) {
                                lastEligibleAction = action
                                contextTracker.recordAction(action)
                            } else if (action is CommandAction.Ambiguous) {
                                contextTracker.clear()
                            }
                            result
                        }
                    }
                } catch (c: CancellationException) {
                    throw c
                } catch (e: Exception) {
                    ExecutionOutcome(
                        status = CommandStatus.FAILED,
                        message = securityValidator.redactSecrets(
                            e.message ?: "Unexpected command execution error.",
                        ),
                    )
                }
                val execEndMs = timeProvider.nowEpochMs()
                val executionDurationMs = if (execEndMs >= execStartMs && execStartMs > 0L) {
                    (execEndMs - execStartMs)
                } else {
                    null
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
                    timestampEpochMs = execEndMs,
                    outcomeCode = outcome.outcomeCode,
                    languageTag = understanding.languageTag,
                    translationSource = translationSource,
                    requiresConfirmation = translated.requiresConfirmation || outcome.requiresUserInteraction,
                    executionDurationMs = executionDurationMs,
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
                    languageTag = understanding.languageTag,
                    translationSource = translationSource,
                )
            }
        }

        appendRecord(record)

        dispatchReply(
            authorizedChatId = authorizedChatId,
            record = record,
            responseSender = responseSender,
            resultSender = resultSender,
            onResponseError = onResponseError,
        )

        return record
        } finally {
            validator.releaseInFlight(command.commandId, command.telegramUpdateId)
        }
    }

    fun hydrateProcessedIds(commandIds: Collection<String>, updateIds: Collection<Long>) {
        validator.hydrateProcessedIds(commandIds, updateIds)
    }

    private fun shouldTryContextFollowUp(offlineTranslated: TranslatedCommand): Boolean = when (offlineTranslated.action) {
        is CommandAction.Unknown,
        is CommandAction.OpenApp,
        is CommandAction.Ambiguous,
        -> true
        else -> false
    }

    private fun shouldInvokeCloudFallback(
        localCandidate: TranslatedCommand,
        lidNeedsCloudFallback: Boolean,
    ): Boolean {
        if (!cloudProvider.isEnabled) return false
        return when (localCandidate.action) {
            is CommandAction.Prohibited,
            is CommandAction.Ambiguous,
            -> false
            is CommandAction.Unknown -> true
            else -> localCandidate.confidence < CloudIntelligenceConfig.DEFAULT_MIN_OFFLINE_CONFIDENCE ||
                (lidNeedsCloudFallback && localCandidate.confidence < 0.72f)
        }
    }

    private fun appendRecord(record: CommandExecutionRecord) {
        historyFlow.update { current ->
            (listOf(record) + current).take(MAX_HISTORY)
        }
    }

    private suspend fun dispatchReply(
        authorizedChatId: String,
        record: CommandExecutionRecord,
        responseSender: (suspend (chatId: String, message: String) -> Unit)?,
        resultSender: (suspend (chatId: String, record: CommandExecutionRecord) -> Unit)?,
        onResponseError: ((commandId: String, errorMessage: String) -> Unit)?,
    ) {
        if (resultSender == null && responseSender == null) return
        try {
            if (resultSender != null) {
                resultSender(authorizedChatId, record)
            } else if (responseSender != null) {
                val reply = formatTelegramReply(record)
                responseSender(authorizedChatId, securityValidator.redactSecrets(reply))
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            val safeError = securityValidator.redactSecrets(
                e.message ?: "Unexpected error delivering command reply.",
            )
            onResponseError?.invoke(record.commandId, safeError)
        }
    }

    private fun formatTelegramReply(record: CommandExecutionRecord): String {
        val codeSuffix = record.outcomeCode?.takeIf { it.isNotBlank() && it != record.status.name }
            ?.let { " / $it" }
            .orEmpty()
        return "[${record.status.name}$codeSuffix] (${record.actionName})\n${record.resultMessage}"
    }

    private fun isRepeatableAction(action: CommandAction): Boolean = when (action) {
        is CommandAction.RequestUninstallApp,
        CommandAction.Disconnect,
        is CommandAction.Prohibited,
        is CommandAction.Ambiguous,
        is CommandAction.Unknown,
        is CommandAction.UiElementInteractionUnsupported,
        CommandAction.FileOperationUnsupported,
        CommandAction.EmergencyStop,
        CommandAction.RepeatLastCommand,
        CommandAction.ShowCommandHistory,
        CommandAction.Help,
        -> false
        else -> true
    }

    private fun buildHistoryOutcome(): ExecutionOutcome {
        val recent = historyFlow.value.take(8)
        if (recent.isEmpty()) {
            return ExecutionOutcome(CommandStatus.SUCCESS, "No command history recorded in this session yet.")
        }
        val lines = recent.mapIndexed { idx, rec ->
            val preview = TelegramMessageTemplates.maskSensitivePreview(rec.sanitizedCommandText.take(40))
            val durSuffix = TelegramMessageTemplates.formatDurationMs(rec.executionDurationMs)
                ?.let { " ($it)" }
                .orEmpty()
            "${idx + 1}. [${rec.status.name}] ${rec.actionName}$durSuffix — $preview"
        }.joinToString("\n")
        return ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = "Recent commands (${recent.size}):\n$lines",
        )
    }

    private companion object {
        const val MAX_HISTORY = 100
    }
}
