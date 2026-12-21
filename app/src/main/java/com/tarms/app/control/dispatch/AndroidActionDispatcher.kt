package com.tarms.app.control.dispatch

import com.tarms.app.control.controllers.AccessibilityController
import com.tarms.app.control.controllers.AppManagementController
import com.tarms.app.control.controllers.DiagnosticsActionController
import com.tarms.app.control.controllers.FileManagementController
import com.tarms.app.control.controllers.PhoneCallController
import com.tarms.app.control.controllers.ScreenSessionController
import com.tarms.app.control.controllers.SystemSettingsController
import com.tarms.app.control.ledger.CommandExecutionLedger
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.control.registry.CommandExecutionRequest
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.validation.CommandValidationOutcome
import com.tarms.app.control.validation.CommandValidator
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.intelligence.AiCommandTranslator
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.CommandTranslationInput
import com.tarms.app.intelligence.CommandTranslationOutcome
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_BACK
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_HOME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_INPUT_TEXT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_OPEN_ELEMENT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SCROLL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SWIPE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_TAP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CHECK_APP_INSTALLED
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_AUTHORIZED_BACKUP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_AUTHORIZED_ZIP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_BATTERY_STATUS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_DEVICE_IDENTITY
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_DIAGNOSTICS_SUMMARY
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_MEMORY_USAGE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_NETWORK_STATUS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_STORAGE_USAGE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_AUTHORIZED_FILES
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_INSTALLED_APPS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LOCK_DEVICE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_ACCESSIBILITY_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_AIRPLANE_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP_DETAILS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP_PERMISSIONS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_BLUETOOTH_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_DISPLAY_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_FILE_PICKER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_SOUND_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_WIFI_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BLUETOOTH
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BRIGHTNESS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_SCREEN_TIMEOUT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_VOLUME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_WIFI
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_START_SCREEN_SHARE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_STOP_SCREEN_SHARE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CANCEL_REMINDER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CANCEL_TIMER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_CALENDAR_EVENT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_REMINDER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_REMINDERS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_TIMERS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_ALARM
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_END_PHONE_CALL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_MAKE_PHONE_CALL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_TIMER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_UNINSTALL_APP
import com.tarms.app.intelligence.StructuredCommand
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.temporal.PendingTemporalConfirmation
import com.tarms.app.temporal.TemporalActionController
import com.tarms.app.temporal.TemporalActionType
import com.tarms.app.temporal.TemporalConversationContext
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

data class PendingOwnerCommandApproval(
    val request: CommandExecutionRequest,
    val promptMessage: String,
)

data class NaturalLanguageCommandEnvelope(
    val commandId: String,
    val rawText: String,
    val origin: CommandOrigin,
    val senderChatId: String? = null,
    val deviceId: String? = null,
    val sessionId: String? = null,
    val ownerConfirmed: Boolean = false,
    val languageHint: CommandLanguageHint = CommandLanguageHint.AUTO,
)

/**
 * Central Android Execution Engine orchestrator:
 * 1. Feeds ONLY raw command text + public [AndroidActionRegistry.allSchemas] into [AiCommandTranslator].
 * 2. Validates every translated [StructuredCommand] through fail-closed [CommandValidator].
 * 3. Dispatches validated actions under per-action timeouts to native Android controllers.
 * 4. Persists execution outcomes in [CommandExecutionLedger] and redacts audit logs.
 */
@Singleton
class AndroidActionDispatcher private constructor(
    private val translator: AiCommandTranslator,
    private val registry: AndroidActionRegistry,
    private val validator: CommandValidator,
    private val ledger: CommandExecutionLedger,
    private val systemController: SystemSettingsController,
    private val appController: AppManagementController,
    private val accessibilityController: AccessibilityController,
    private val screenController: ScreenSessionController,
    private val fileController: FileManagementController,
    private val diagnosticsController: DiagnosticsActionController,
    private val temporalController: TemporalActionController,
    private val temporalContext: TemporalConversationContext,
    private val auditLogRepository: AuditLogRepository,
    private val securityValidator: SecurityValidator,
    private val timeProvider: TimeProvider,
    private val phoneCallController: PhoneCallController?,
    @Suppress("UNUSED_PARAMETER") internalTag: Byte,
) {
    @Inject
    constructor(
        translator: AiCommandTranslator,
        registry: AndroidActionRegistry,
        validator: CommandValidator,
        ledger: CommandExecutionLedger,
        systemController: SystemSettingsController,
        appController: AppManagementController,
        accessibilityController: AccessibilityController,
        screenController: ScreenSessionController,
        fileController: FileManagementController,
        diagnosticsController: DiagnosticsActionController,
        temporalController: TemporalActionController,
        temporalContext: TemporalConversationContext,
        auditLogRepository: AuditLogRepository,
        securityValidator: SecurityValidator,
        timeProvider: TimeProvider,
        phoneCallController: PhoneCallController,
    ) : this(
        translator = translator,
        registry = registry,
        validator = validator,
        ledger = ledger,
        systemController = systemController,
        appController = appController,
        accessibilityController = accessibilityController,
        screenController = screenController,
        fileController = fileController,
        diagnosticsController = diagnosticsController,
        temporalController = temporalController,
        temporalContext = temporalContext,
        auditLogRepository = auditLogRepository,
        securityValidator = securityValidator,
        timeProvider = timeProvider,
        phoneCallController = phoneCallController,
        internalTag = 0,
    )

    constructor(
        translator: AiCommandTranslator,
        registry: AndroidActionRegistry,
        validator: CommandValidator,
        ledger: CommandExecutionLedger,
        systemController: SystemSettingsController,
        appController: AppManagementController,
        accessibilityController: AccessibilityController,
        screenController: ScreenSessionController,
        fileController: FileManagementController,
        diagnosticsController: DiagnosticsActionController,
        temporalController: TemporalActionController,
        temporalContext: TemporalConversationContext,
        auditLogRepository: AuditLogRepository,
        securityValidator: SecurityValidator,
        timeProvider: TimeProvider,
    ) : this(
        translator = translator,
        registry = registry,
        validator = validator,
        ledger = ledger,
        systemController = systemController,
        appController = appController,
        accessibilityController = accessibilityController,
        screenController = screenController,
        fileController = fileController,
        diagnosticsController = diagnosticsController,
        temporalController = temporalController,
        temporalContext = temporalContext,
        auditLogRepository = auditLogRepository,
        securityValidator = securityValidator,
        timeProvider = timeProvider,
        phoneCallController = null,
        internalTag = 0,
    )

    private val pendingApprovalsState = MutableStateFlow<List<PendingOwnerCommandApproval>>(emptyList())
    val pendingOwnerApprovals: StateFlow<List<PendingOwnerCommandApproval>> = pendingApprovalsState.asStateFlow()

    suspend fun processNaturalLanguage(envelope: NaturalLanguageCommandEnvelope): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()

        // Short-circuit duplicate commandIds before doing any translation/dispatch work.
        val cached = ledger.getCachedResult(envelope.commandId)
        if (cached != null) {
            return ActionExecutionResult(
                commandId = cached.commandId,
                actionId = cached.actionId,
                status = ActionExecutionStatus.REJECTED,
                summary = "Duplicate command '${envelope.commandId}' rejected (already executed as ${cached.status.name}).",
                errorCode = "DUPLICATE_COMMAND_REPLAY",
                executedAtEpochMs = now,
            )
        }

        // Multi-turn temporal confirmation reply (e.g., "হ্যাঁ"/"yes" or "না"/"cancel") for same origin/sender.
        val pendingConfirm = temporalContext.getActiveConfirmation(now)
        if (pendingConfirm != null &&
            pendingConfirm.origin == envelope.origin &&
            pendingConfirm.senderChatId == envelope.senderChatId
        ) {
            val reply = TemporalConversationContext.parseConfirmationReply(envelope.rawText)
            if (reply != null) {
                temporalContext.clearConfirmation()
                return resolvePendingApproval(pendingConfirm.commandId, approve = reply)
                    ?: ActionExecutionResult(
                        commandId = envelope.commandId,
                        actionId = pendingConfirm.actionId,
                        status = ActionExecutionStatus.REJECTED,
                        summary = "Pending confirmation expired or was already resolved.",
                        errorCode = "CONFIRMATION_EXPIRED",
                        executedAtEpochMs = now,
                    )
            }
        }

        // Multi-turn temporal clarification follow-up (e.g., "শুক্রবার একটা reminder দাও" -> "সকাল ৯টা").
        val pendingFollowUp = temporalContext.getActiveFollowUp(now)
        if (pendingFollowUp != null &&
            (pendingFollowUp.origin.isBlank() || pendingFollowUp.origin == envelope.origin.name) &&
            pendingFollowUp.senderChatId == envelope.senderChatId
        ) {
            val cancelReply = TemporalConversationContext.parseConfirmationReply(envelope.rawText)
            if (cancelReply == false) {
                temporalContext.clearFollowUp()
                return ActionExecutionResult(
                    commandId = envelope.commandId,
                    actionId = actionIdForTemporalType(pendingFollowUp.actionType),
                    status = ActionExecutionStatus.REJECTED,
                    summary = "Cancelled pending temporal request.",
                    errorCode = "TEMPORAL_FLOW_CANCELLED",
                    executedAtEpochMs = now,
                )
            }
            temporalContext.clearFollowUp()
            val mergedRaw = "${pendingFollowUp.partial.rawText} ${envelope.rawText}".trim().takeLast(240)
            val actionId = actionIdForTemporalType(pendingFollowUp.actionType)
            return dispatchStructured(
                CommandExecutionRequest(
                    commandId = envelope.commandId,
                    rawCommandText = mergedRaw,
                    structuredCommand = StructuredCommand(
                        actionId = actionId,
                        parameters = mapOf("raw_text" to mergedRaw),
                        confidence = 0.94f,
                        detectedLanguage = if (envelope.languageHint == CommandLanguageHint.AUTO) {
                            pendingFollowUp.partial.detectedLanguage
                        } else {
                            envelope.languageHint
                        },
                        normalizedCommand = mergedRaw.lowercase(),
                        parserSource = "TEMPORAL_FOLLOW_UP",
                    ),
                    origin = envelope.origin,
                    senderChatId = envelope.senderChatId,
                    deviceId = envelope.deviceId,
                    sessionId = envelope.sessionId,
                    ownerConfirmed = envelope.ownerConfirmed,
                    requestedAtEpochMs = now,
                ),
            )
        }

        // Strict Privacy Isolation: ONLY commandText, public ActionSchemas, and languageHint enter AI.
        val translationOutcome = translator.translate(
            CommandTranslationInput(
                commandText = envelope.rawText,
                supportedActions = registry.allSchemas(),
                languageHint = envelope.languageHint,
            ),
        )

        return when (translationOutcome) {
            is CommandTranslationOutcome.RejectedSecurity -> {
                val res = ActionExecutionResult(
                    commandId = envelope.commandId,
                    actionId = "SECURITY_BLOCKED",
                    status = ActionExecutionStatus.REJECTED,
                    summary = translationOutcome.reason,
                    errorCode = translationOutcome.code,
                    executedAtEpochMs = now,
                )
                ledger.recordExecution(envelope.origin, res)
                auditLogRepository.append(
                    category = AuditCategory.SYSTEM,
                    severity = AuditSeverity.SECURITY_ALERT,
                    title = "Blocked Disallowed Remote Command",
                    detail = "${translationOutcome.code} from ${envelope.origin.name}: ${securityValidator.redactSecrets(translationOutcome.reason)}",
                )
                res
            }

            is CommandTranslationOutcome.Unsupported -> {
                val res = ActionExecutionResult(
                    commandId = envelope.commandId,
                    actionId = "UNSUPPORTED",
                    status = ActionExecutionStatus.UNSUPPORTED,
                    summary = translationOutcome.reason,
                    errorCode = "UNSUPPORTED_COMMAND",
                    executedAtEpochMs = now,
                )
                ledger.recordExecution(envelope.origin, res)
                res
            }

            is CommandTranslationOutcome.ClarificationNeeded -> {
                val res = ActionExecutionResult(
                    commandId = envelope.commandId,
                    actionId = translationOutcome.candidateActions.firstOrNull().orEmpty().ifBlank { "CLARIFICATION" },
                    status = ActionExecutionStatus.NEEDS_USER_ACTION,
                    summary = translationOutcome.question,
                    errorCode = "CLARIFICATION_REQUIRED",
                    userActionHint = translationOutcome.question,
                    executedAtEpochMs = now,
                )
                ledger.recordExecution(envelope.origin, res)
                res
            }

            is CommandTranslationOutcome.Translated -> {
                dispatchStructured(
                    CommandExecutionRequest(
                        commandId = envelope.commandId,
                        rawCommandText = envelope.rawText,
                        structuredCommand = translationOutcome.command,
                        origin = envelope.origin,
                        senderChatId = envelope.senderChatId,
                        deviceId = envelope.deviceId,
                        sessionId = envelope.sessionId,
                        ownerConfirmed = envelope.ownerConfirmed,
                        requestedAtEpochMs = now,
                    ),
                )
            }
        }
    }

    suspend fun dispatchStructured(request: CommandExecutionRequest): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        return when (val outcome = validator.validate(request)) {
            is CommandValidationOutcome.DuplicateReplay -> {
                ActionExecutionResult(
                    commandId = request.commandId,
                    actionId = request.structuredCommand.actionId,
                    status = ActionExecutionStatus.REJECTED,
                    summary = outcome.existingSummary,
                    errorCode = "DUPLICATE_COMMAND_REPLAY",
                    executedAtEpochMs = now,
                )
            }

            is CommandValidationOutcome.Rejected -> {
                val res = ActionExecutionResult(
                    commandId = request.commandId,
                    actionId = request.structuredCommand.actionId,
                    status = ActionExecutionStatus.REJECTED,
                    summary = outcome.reason,
                    errorCode = outcome.code,
                    executedAtEpochMs = now,
                )
                ledger.recordExecution(request.origin, res)
                auditLogRepository.append(
                    category = AuditCategory.SYSTEM,
                    severity = AuditSeverity.SECURITY_ALERT,
                    title = "Command Validation Rejected",
                    detail = "${request.structuredCommand.actionId}: ${outcome.code} - ${securityValidator.redactSecrets(outcome.reason)}",
                )
                res
            }

            is CommandValidationOutcome.NeedsOwnerConfirmation -> {
                pendingApprovalsState.update { list ->
                    if (list.any { it.request.commandId == request.commandId }) list
                    else listOf(PendingOwnerCommandApproval(request, outcome.promptMessage)) + list
                }
                if (request.structuredCommand.actionId == ACTION_SET_ALARM ||
                    request.structuredCommand.actionId == ACTION_CREATE_CALENDAR_EVENT
                ) {
                    temporalContext.setPendingConfirmation(
                        PendingTemporalConfirmation(
                            commandId = request.commandId,
                            actionId = request.structuredCommand.actionId,
                            origin = request.origin,
                            senderChatId = request.senderChatId,
                            summary = outcome.promptMessage,
                            createdAtEpochMs = now,
                        ),
                    )
                }
                val res = ActionExecutionResult(
                    commandId = request.commandId,
                    actionId = request.structuredCommand.actionId,
                    status = ActionExecutionStatus.NEEDS_USER_ACTION,
                    summary = "${outcome.promptMessage} Reply 'Yes'/'হ্যাঁ' to confirm or 'No'/'না' to cancel.",
                    errorCode = "OWNER_CONFIRMATION_REQUIRED",
                    userActionHint = "Approve or deny this pending sensitive command inside T.A.R.M.S.",
                    executedAtEpochMs = now,
                )
                auditLogRepository.append(
                    category = AuditCategory.SYSTEM,
                    severity = AuditSeverity.WARNING,
                    title = "Command Awaiting Owner Confirmation",
                    detail = "${request.structuredCommand.actionId} (${request.origin.name}) queued for on-device confirmation.",
                )
                res
            }

            is CommandValidationOutcome.Valid -> {
                val result = try {
                    withTimeout(outcome.spec.timeoutMs) {
                        routeToController(request.commandId, request.structuredCommand)
                    }
                } catch (_: TimeoutCancellationException) {
                    ActionExecutionResult(
                        commandId = request.commandId,
                        actionId = request.structuredCommand.actionId,
                        status = ActionExecutionStatus.FAILED,
                        summary = "Command ${request.structuredCommand.actionId} timed out after ${outcome.spec.timeoutMs}ms.",
                        errorCode = "COMMAND_TIMEOUT",
                        executedAtEpochMs = timeProvider.nowEpochMs(),
                    )
                } catch (e: Exception) {
                    ActionExecutionResult(
                        commandId = request.commandId,
                        actionId = request.structuredCommand.actionId,
                        status = ActionExecutionStatus.FAILED,
                        summary = securityValidator.redactSecrets(e.message ?: "Execution failed."),
                        errorCode = "EXECUTION_EXCEPTION",
                        executedAtEpochMs = timeProvider.nowEpochMs(),
                    )
                }

                // Stamp origin/sender onto any newly created temporal clarification follow-up.
                if (result.errorCode == "TEMPORAL_CLARIFICATION_REQUIRED") {
                    temporalContext.getActiveFollowUp(timeProvider.nowEpochMs())?.let { followUp ->
                        temporalContext.setPendingFollowUp(
                            followUp.copy(
                                origin = request.origin.name,
                                senderChatId = request.senderChatId,
                            ),
                        )
                    }
                }

                ledger.recordExecution(request.origin, result)
                auditLogRepository.append(
                    category = AuditCategory.SYSTEM,
                    severity = when (result.status) {
                        ActionExecutionStatus.SUCCESS -> AuditSeverity.INFO
                        ActionExecutionStatus.NEEDS_USER_ACTION,
                        ActionExecutionStatus.UNSUPPORTED,
                        -> AuditSeverity.WARNING
                        ActionExecutionStatus.FAILED,
                        ActionExecutionStatus.REJECTED,
                        -> AuditSeverity.SECURITY_ALERT
                    },
                    title = "Command Executed: ${result.actionId} (${result.status.name})",
                    detail = securityValidator.redactSecrets(result.summary.take(220)),
                )
                result
            }
        }
    }

    suspend fun resolvePendingApproval(commandId: String, approve: Boolean): ActionExecutionResult? {
        val pending = pendingApprovalsState.value.firstOrNull { it.request.commandId == commandId }
            ?: return null
        pendingApprovalsState.update { list -> list.filterNot { it.request.commandId == commandId } }
        if (temporalContext.pendingConfirmationFlow.value?.commandId == commandId) {
            temporalContext.clearConfirmation()
        }
        return if (approve) {
            dispatchStructured(
                pending.request.copy(
                    ownerConfirmed = true,
                    requestedAtEpochMs = timeProvider.nowEpochMs(),
                ),
            )
        } else {
            val rejected = ActionExecutionResult(
                commandId = commandId,
                actionId = pending.request.structuredCommand.actionId,
                status = ActionExecutionStatus.REJECTED,
                summary = "Denied by device owner on-device.",
                errorCode = "OWNER_DENIED",
                executedAtEpochMs = timeProvider.nowEpochMs(),
            )
            ledger.recordExecution(pending.request.origin, rejected)
            rejected
        }
    }

    private suspend fun routeToController(
        commandId: String,
        command: StructuredCommand,
    ): ActionExecutionResult = when (command.actionId) {
        ACTION_SET_BLUETOOTH,
        ACTION_OPEN_BLUETOOTH_SETTINGS,
        ACTION_SET_WIFI,
        ACTION_OPEN_WIFI_SETTINGS,
        ACTION_SET_VOLUME,
        ACTION_SET_BRIGHTNESS,
        ACTION_SET_SCREEN_TIMEOUT,
        ACTION_OPEN_SETTINGS,
        ACTION_OPEN_AIRPLANE_SETTINGS,
        ACTION_OPEN_DISPLAY_SETTINGS,
        ACTION_OPEN_SOUND_SETTINGS,
        ACTION_OPEN_ACCESSIBILITY_SETTINGS,
        -> systemController.execute(commandId, command)

        ACTION_LOCK_DEVICE,
        ACTION_ACCESSIBILITY_TAP,
        ACTION_ACCESSIBILITY_SWIPE,
        ACTION_ACCESSIBILITY_SCROLL,
        ACTION_ACCESSIBILITY_BACK,
        ACTION_ACCESSIBILITY_HOME,
        ACTION_ACCESSIBILITY_OPEN_ELEMENT,
        ACTION_ACCESSIBILITY_INPUT_TEXT,
        -> accessibilityController.execute(commandId, command)

        ACTION_LIST_INSTALLED_APPS,
        ACTION_OPEN_APP,
        ACTION_OPEN_APP_DETAILS,
        ACTION_OPEN_APP_PERMISSIONS,
        ACTION_CHECK_APP_INSTALLED,
        ACTION_UNINSTALL_APP,
        -> appController.execute(commandId, command)

        ACTION_START_SCREEN_SHARE,
        ACTION_STOP_SCREEN_SHARE,
        -> screenController.execute(commandId, command)

        ACTION_OPEN_FILE_PICKER,
        ACTION_LIST_AUTHORIZED_FILES,
        ACTION_CREATE_AUTHORIZED_ZIP,
        ACTION_CREATE_AUTHORIZED_BACKUP,
        -> fileController.execute(commandId, command)

        ACTION_GET_BATTERY_STATUS,
        ACTION_GET_STORAGE_USAGE,
        ACTION_GET_MEMORY_USAGE,
        ACTION_GET_DEVICE_IDENTITY,
        ACTION_GET_NETWORK_STATUS,
        ACTION_GET_DIAGNOSTICS_SUMMARY,
        -> diagnosticsController.execute(commandId, command)

        ACTION_SET_ALARM,
        ACTION_SET_TIMER,
        ACTION_CANCEL_TIMER,
        ACTION_LIST_TIMERS,
        ACTION_CREATE_CALENDAR_EVENT,
        ACTION_CREATE_REMINDER,
        ACTION_LIST_REMINDERS,
        ACTION_CANCEL_REMINDER,
        -> temporalController.execute(commandId, command)

        ACTION_MAKE_PHONE_CALL,
        ACTION_END_PHONE_CALL,
        -> phoneCallController?.execute(commandId, command) ?: ActionExecutionResult(
            commandId = commandId,
            actionId = command.actionId,
            status = ActionExecutionStatus.UNSUPPORTED,
            summary = "Phone call controller is not attached.",
            errorCode = "NO_CONTROLLER",
            executedAtEpochMs = timeProvider.nowEpochMs(),
        )

        else -> ActionExecutionResult(
            commandId = commandId,
            actionId = command.actionId,
            status = ActionExecutionStatus.UNSUPPORTED,
            summary = "No controller registered for '${command.actionId}'.",
            errorCode = "NO_CONTROLLER",
            executedAtEpochMs = timeProvider.nowEpochMs(),
        )
    }

    private fun actionIdForTemporalType(type: TemporalActionType): String = when (type) {
        TemporalActionType.ALARM -> ACTION_SET_ALARM
        TemporalActionType.TIMER -> ACTION_SET_TIMER
        TemporalActionType.CALENDAR_EVENT -> ACTION_CREATE_CALENDAR_EVENT
        TemporalActionType.REMINDER -> ACTION_CREATE_REMINDER
    }
}
