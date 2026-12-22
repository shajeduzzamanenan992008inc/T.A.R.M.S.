package com.tarms.app.intelligence

import com.tarms.app.command.AutomationWorkflowEngine
import com.tarms.app.command.CommandExecutionRecord
import com.tarms.app.command.CommandPipeline
import com.tarms.app.command.CommandStatus
import com.tarms.app.command.FailureAssessment
import com.tarms.app.command.FailureRecoveryEngine
import com.tarms.app.command.IncomingTelegramCommand
import com.tarms.app.command.MonitoredTaskState
import com.tarms.app.command.TaskMonitoringHub
import com.tarms.app.command.TaskSource
import com.tarms.app.core.common.TimeProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

data class OrchestrationResult(
    val goalId: String,
    val source: TaskSource,
    val plan: GoalPlan,
    val records: List<CommandExecutionRecord>,
    val status: MonitoredTaskState,
    val summary: String,
    val voiceAnnouncement: String,
    val pendingConfirmationStepId: String? = null,
    val lastFailure: FailureAssessment? = null,
)

/**
 * Unified AI Orchestration Engine (Phase 2).
 *
 * Connects Manual Text, Telegram, Voice, [GoalPlanningEngine], [AutomationWorkflowEngine],
 * [ConversationContextTracker], [TaskMonitoringHub], and [FailureRecoveryEngine] on top of
 * the single authoritative [CommandPipeline] — ZERO duplicate executors or pipelines.
 */
@Singleton
class UnifiedAiOrchestrator @Inject constructor(
    private val commandPipeline: CommandPipeline,
    private val goalPlanningEngine: GoalPlanningEngine,
    private val workflowEngine: AutomationWorkflowEngine,
    private val contextTracker: ConversationContextTracker,
    private val taskMonitoringHub: TaskMonitoringHub,
    private val failureRecoveryEngine: FailureRecoveryEngine,
    private val timeProvider: TimeProvider,
) {
    private val runMutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)

    private val activePlanFlow = MutableStateFlow<GoalPlan?>(null)
    val activePlan: StateFlow<GoalPlan?> = activePlanFlow.asStateFlow()

    private val lastResultFlow = MutableStateFlow<OrchestrationResult?>(null)
    val lastResult: StateFlow<OrchestrationResult?> = lastResultFlow.asStateFlow()

    /**
     * Generates a preview [GoalPlan] without executing any Android side effects.
     */
    fun previewPlan(goalText: String): GoalPlan {
        val plan = goalPlanningEngine.plan(goalText)
        activePlanFlow.value = plan
        return plan
    }

    fun requestCancel() {
        cancelRequested.set(true)
        workflowEngine.requestCancel()
    }

    /**
     * Orchestrates any single or compound natural-language instruction from Manual, Voice, or Telegram.
     */
    suspend fun orchestrate(
        rawText: String,
        source: TaskSource,
        authorizedChatId: String,
        sessionId: String = ConversationContextTracker.DEFAULT_SESSION_ID,
        isTelegramConnected: Boolean = true,
        confirmedStepIds: Set<String> = emptySet(),
        requestId: String? = null,
    ): OrchestrationResult = runMutex.withLock {
        cancelRequested.set(false)
        val trimmed = rawText.trim()
        val plan = goalPlanningEngine.plan(trimmed)
        activePlanFlow.value = plan
        val taskId = requestId?.trim()?.takeIf { it.isNotEmpty() } ?: "${plan.goalId}-${timeProvider.nowEpochMs()}"

        if (plan.isClarificationNeeded) {
            taskMonitoringHub.registerTask(
                taskId = taskId,
                title = trimmed.take(60),
                source = source,
                totalSteps = 1,
                initialState = MonitoredTaskState.FAILED,
                summary = plan.blockedReasons.firstOrNull().orEmpty(),
            )
            val msg = plan.blockedReasons.firstOrNull()
                ?: "Please specify the exact steps you want me to complete."
            return@withLock finish(
                OrchestrationResult(
                    goalId = plan.goalId,
                    source = source,
                    plan = plan,
                    records = emptyList(),
                    status = MonitoredTaskState.FAILED,
                    summary = msg,
                    voiceAnnouncement = msg,
                ),
            )
        }

        if (plan.steps.isEmpty() || !plan.overallExecutable) {
            val reason = plan.blockedReasons.joinToString(" | ").ifBlank { "Plan cannot execute safely." }
            taskMonitoringHub.registerTask(
                taskId = taskId,
                title = trimmed.take(60),
                source = source,
                totalSteps = plan.steps.size.coerceAtLeast(1),
                initialState = MonitoredTaskState.FAILED,
                summary = reason,
            )
            val assessment = failureRecoveryEngine.classify(
                status = CommandStatus.UNSUPPORTED,
                actionName = "GOAL_PLAN",
                message = reason,
            )
            failureRecoveryEngine.recordRecovery(
                taskId = taskId,
                actionName = "GOAL_PLAN",
                assessment = assessment,
                retryAttempted = false,
                resolved = false,
            )
            return@withLock finish(
                OrchestrationResult(
                    goalId = plan.goalId,
                    source = source,
                    plan = plan,
                    records = emptyList(),
                    status = MonitoredTaskState.FAILED,
                    summary = reason,
                    voiceAnnouncement = "I could not run that plan: ${assessment.explanation}",
                    lastFailure = assessment,
                ),
            )
        }

        taskMonitoringHub.registerTask(
            taskId = taskId,
            title = trimmed.take(60),
            source = source,
            totalSteps = plan.steps.size,
            initialState = MonitoredTaskState.RUNNING,
            summary = "Orchestrating ${plan.steps.size} step(s) via CommandPipeline.",
        )

        var currentPlan = plan
        val records = mutableListOf<CommandExecutionRecord>()
        var completedCount = 0

        for ((index, step) in plan.steps.withIndex()) {
            if (cancelRequested.get()) {
                currentPlan = goalPlanningEngine.cancelAllPending(currentPlan)
                activePlanFlow.value = currentPlan
                taskMonitoringHub.updateProgress(
                    taskId = taskId,
                    state = MonitoredTaskState.CANCELLED,
                    completedSteps = completedCount,
                    summary = "Goal cancelled by owner.",
                )
                return@withLock finish(
                    OrchestrationResult(
                        goalId = currentPlan.goalId,
                        source = source,
                        plan = currentPlan,
                        records = records,
                        status = MonitoredTaskState.CANCELLED,
                        summary = "Cancelled after $completedCount/${plan.steps.size} step(s).",
                        voiceAnnouncement = "Cancelled. $completedCount of ${plan.steps.size} steps finished.",
                    ),
                )
            }

            if (step.requiresConfirmation && step.stepId !in confirmedStepIds) {
                currentPlan = goalPlanningEngine.updateStepStatus(
                    currentPlan,
                    step.stepId,
                    GoalTaskStatus.AWAITING_CONFIRMATION,
                )
                activePlanFlow.value = currentPlan
                taskMonitoringHub.updateProgress(
                    taskId = taskId,
                    state = MonitoredTaskState.AWAITING_CONFIRMATION,
                    completedSteps = completedCount,
                    summary = "Confirmation required for step ${index + 1}: ${step.rawClause}",
                )
                val msg = "Paused before step ${index + 1} (${step.translated.action.actionName}). Please confirm to continue."
                return@withLock finish(
                    OrchestrationResult(
                        goalId = currentPlan.goalId,
                        source = source,
                        plan = currentPlan,
                        records = records,
                        status = MonitoredTaskState.AWAITING_CONFIRMATION,
                        summary = msg,
                        voiceAnnouncement = msg,
                        pendingConfirmationStepId = step.stepId,
                    ),
                )
            }

            currentPlan = goalPlanningEngine.updateStepStatus(currentPlan, step.stepId, GoalTaskStatus.RUNNING)
            activePlanFlow.value = currentPlan

            val record = try {
                commandPipeline.process(
                    command = IncomingTelegramCommand(
                        commandId = "$taskId-${step.stepId}",
                        telegramUpdateId = null,
                        senderChatId = authorizedChatId,
                        text = step.rawClause,
                        receivedAtEpochMs = timeProvider.nowEpochMs(),
                    ),
                    authorizedChatId = authorizedChatId,
                    isTelegramConnected = isTelegramConnected,
                )
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                CommandExecutionRecord(
                    commandId = "$taskId-${step.stepId}",
                    telegramUpdateId = null,
                    chatIdMasked = "***",
                    sanitizedCommandText = step.rawClause,
                    actionName = step.translated.action.actionName,
                    status = CommandStatus.FAILED,
                    resultMessage = e.message ?: "Unexpected orchestration failure.",
                    statusHistory = listOf(CommandStatus.FAILED),
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
            }
            records += record

            if (record.status == CommandStatus.SUCCESS || record.status == CommandStatus.WAITING_FOR_PERMISSION) {
                completedCount++
                currentPlan = goalPlanningEngine.updateStepStatus(currentPlan, step.stepId, GoalTaskStatus.COMPLETED)
                contextTracker.recordAction(
                    action = step.translated.action,
                    sessionId = sessionId,
                    taskId = taskId,
                )
                activePlanFlow.value = currentPlan
                taskMonitoringHub.updateProgress(
                    taskId = taskId,
                    state = MonitoredTaskState.RUNNING,
                    completedSteps = completedCount,
                    summary = "Step ${index + 1}/${plan.steps.size} done: ${record.actionName}",
                )
            } else {
                val assessment = failureRecoveryEngine.classify(
                    status = record.status,
                    actionName = record.actionName,
                    message = record.resultMessage,
                    outcomeCode = record.outcomeCode,
                )
                failureRecoveryEngine.recordRecovery(
                    taskId = "$taskId:${step.stepId}",
                    actionName = record.actionName,
                    assessment = assessment,
                    retryAttempted = false,
                    resolved = false,
                )
                currentPlan = goalPlanningEngine.replanAfterFailure(
                    plan = currentPlan,
                    failedStepId = step.stepId,
                    failureReason = assessment.explanation,
                )
                activePlanFlow.value = currentPlan
                taskMonitoringHub.updateProgress(
                    taskId = taskId,
                    state = MonitoredTaskState.FAILED,
                    completedSteps = completedCount,
                    summary = "Failed at step ${index + 1}: ${assessment.explanation}",
                    failureExplanation = assessment.explanation,
                    recoverySuggestion = assessment.suggestion,
                )
                val summary = "Stopped at step ${index + 1}/${plan.steps.size} (${assessment.category.label}): ${assessment.explanation}. Next: ${assessment.suggestion}"
                return@withLock finish(
                    OrchestrationResult(
                        goalId = currentPlan.goalId,
                        source = source,
                        plan = currentPlan,
                        records = records,
                        status = MonitoredTaskState.FAILED,
                        summary = summary,
                        voiceAnnouncement = "Stopped at step ${index + 1}. ${assessment.explanation}",
                        lastFailure = assessment,
                    ),
                )
            }
        }

        taskMonitoringHub.updateProgress(
            taskId = taskId,
            state = MonitoredTaskState.COMPLETED,
            completedSteps = completedCount,
            summary = "Completed $completedCount/${plan.steps.size} step(s).",
        )
        val summary = "Completed $completedCount/${plan.steps.size} step(s) via CommandPipeline."
        finish(
            OrchestrationResult(
                goalId = currentPlan.goalId,
                source = source,
                plan = currentPlan,
                records = records,
                status = MonitoredTaskState.COMPLETED,
                summary = summary,
                voiceAnnouncement = "Done. Completed $completedCount of ${plan.steps.size} steps.",
            ),
        )
    }

    private fun finish(result: OrchestrationResult): OrchestrationResult {
        lastResultFlow.value = result
        return result
    }
}
