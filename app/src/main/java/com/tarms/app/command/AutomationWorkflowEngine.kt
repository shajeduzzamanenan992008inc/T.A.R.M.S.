package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

data class AutomationStep(
    val id: String,
    val label: String,
    val commandText: String,
    val maxRetries: Int = 1,
    val requiresConfirmation: Boolean = false,
    val dependsOnStepIds: List<String> = emptyList(),
    val skipIfPreviousFailed: Boolean = false,
    val timeoutMs: Long = AutomationWorkflowEngine.DEFAULT_STEP_TIMEOUT_MS,
)

data class AutomationWorkflow(
    val id: String,
    val name: String,
    val description: String,
    val steps: List<AutomationStep>,
    val enabled: Boolean = true,
    val version: Int = 1,
    val triggerHint: String = "Manual or Telegram command",
)

enum class AutomationRunState {
    IDLE,
    RUNNING,
    PAUSED,
    AWAITING_CONFIRMATION,
    COMPLETED,
    CANCELLED,
    FAILED,
}

data class AutomationStepLog(
    val stepId: String,
    val label: String,
    val status: CommandStatus,
    val attempts: Int,
    val message: String,
    val timestampEpochMs: Long,
    val failureCategory: FailureCategory? = null,
    val recoverySuggestion: String? = null,
)

data class AutomationExecutionProgress(
    val workflowId: String? = null,
    val workflowName: String? = null,
    val runId: String? = null,
    val state: AutomationRunState = AutomationRunState.IDLE,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val pendingConfirmationStep: AutomationStep? = null,
    val logs: List<AutomationStepLog> = emptyList(),
    val lastError: String? = null,
)

@Serializable
data class WorkflowCheckpoint(
    val runId: String,
    val workflowId: String,
    val workflowVersion: Int,
    val nextStepIndex: Int,
    val completedStepIds: List<String>,
    val paused: Boolean = false,
    val updatedAtEpochMs: Long,
)

data class WorkflowHistoryEntry(
    val runId: String,
    val workflowId: String,
    val workflowName: String,
    val finalState: AutomationRunState,
    val completedSteps: Int,
    val totalSteps: Int,
    val finishedAtEpochMs: Long,
    val summary: String,
)

interface WorkflowCheckpointStore {
    fun save(checkpoint: WorkflowCheckpoint)
    fun load(): WorkflowCheckpoint?
    fun clear()
}

class InMemoryWorkflowCheckpointStore : WorkflowCheckpointStore {
    @Volatile
    private var current: WorkflowCheckpoint? = null
    override fun save(checkpoint: WorkflowCheckpoint) { current = checkpoint }
    override fun load(): WorkflowCheckpoint? = current
    override fun clear() { current = null }
}

/**
 * Safe sequential & dependency-aware automation workflow engine (Phase 2 Enhanced).
 *
 * - Preserves all 3 original templates (Focus Mode, Battery Saver Routine, Evening Quiet Mode)
 *   and adds 2 more practical templates (Study Session, Commute Ready).
 * - Routes EVERY step strictly through the single authoritative [CommandPipeline].
 * - Integrates [FailureRecoveryEngine] (no blind high-impact retries) and [TaskMonitoringHub].
 * - Supports dependency cycle detection, conditional branching, pause/resume, cancellation,
 *   bounded step timeouts, checkpoints, restart recovery, versioning, and execution history.
 */
@Singleton
class AutomationWorkflowEngine @Inject constructor(
    private val commandPipeline: CommandPipeline,
    private val timeProvider: TimeProvider,
    private val failureRecoveryEngine: FailureRecoveryEngine,
    private val taskMonitoringHub: TaskMonitoringHub,
) {
    /**
     * Backward-compatible constructor preserving existing unit tests.
     */
    constructor(
        commandPipeline: CommandPipeline,
        timeProvider: TimeProvider,
    ) : this(
        commandPipeline = commandPipeline,
        timeProvider = timeProvider,
        failureRecoveryEngine = FailureRecoveryEngine(timeProvider),
        taskMonitoringHub = TaskMonitoringHub(timeProvider),
    )

    private val runMutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)
    private val pauseRequested = AtomicBoolean(false)
    private val workflowsMap = LinkedHashMap<String, AutomationWorkflow>()
    private val executedRunKeys = LinkedHashSet<String>()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    var checkpointStore: WorkflowCheckpointStore = InMemoryWorkflowCheckpointStore()

    private val workflowsFlow = MutableStateFlow<List<AutomationWorkflow>>(emptyList())
    val workflows: StateFlow<List<AutomationWorkflow>> = workflowsFlow.asStateFlow()

    private val progressFlow = MutableStateFlow(AutomationExecutionProgress())
    val progress: StateFlow<AutomationExecutionProgress> = progressFlow.asStateFlow()

    private val historyFlow = MutableStateFlow<List<WorkflowHistoryEntry>>(emptyList())
    val history: StateFlow<List<WorkflowHistoryEntry>> = historyFlow.asStateFlow()

    init {
        defaultTemplates().forEach { template ->
            workflowsMap[template.id] = template
        }
        workflowsFlow.value = workflowsMap.values.toList()
    }

    fun registerWorkflow(workflow: AutomationWorkflow): Boolean {
        if (!validateWorkflow(workflow).isEmpty()) return false
        synchronized(workflowsMap) {
            workflowsMap[workflow.id] = workflow
            workflowsFlow.value = workflowsMap.values.toList()
        }
        return true
    }

    fun validateWorkflow(workflow: AutomationWorkflow): List<String> {
        val issues = mutableListOf<String>()
        if (workflow.id.isBlank()) issues += "Workflow ID cannot be empty."
        if (workflow.steps.isEmpty()) issues += "Workflow must define at least one step."
        val stepIds = workflow.steps.map { it.id }
        if (stepIds.size != stepIds.toSet().size) {
            issues += "Workflow contains duplicate step IDs."
        }
        val stepSet = stepIds.toSet()
        for (step in workflow.steps) {
            for (dep in step.dependsOnStepIds) {
                if (dep !in stepSet) issues += "Step '${step.id}' references unknown dependency '$dep'."
            }
        }
        if (hasCycle(workflow.steps)) {
            issues += "Workflow contains a circular step dependency."
        }
        return issues
    }

    private fun hasCycle(steps: List<AutomationStep>): Boolean {
        val adj = steps.associate { it.id to it.dependsOnStepIds }
        val state = mutableMapOf<String, Int>()
        fun dfs(node: String): Boolean {
            when (state[node] ?: 0) {
                1 -> return true
                2 -> return false
            }
            state[node] = 1
            for (dep in adj[node].orEmpty()) {
                if (dep in adj && dfs(dep)) return true
            }
            state[node] = 2
            return false
        }
        return steps.any { dfs(it.id) }
    }

    fun setWorkflowEnabled(workflowId: String, enabled: Boolean): Boolean {
        synchronized(workflowsMap) {
            val existing = workflowsMap[workflowId] ?: return false
            workflowsMap[workflowId] = existing.copy(enabled = enabled)
            workflowsFlow.value = workflowsMap.values.toList()
            return true
        }
    }

    fun getWorkflow(workflowId: String): AutomationWorkflow? = synchronized(workflowsMap) {
        workflowsMap[workflowId]
    }

    fun requestCancel() {
        cancelRequested.set(true)
    }

    fun requestPause() {
        pauseRequested.set(true)
    }

    fun exportCheckpointJson(): String? = checkpointStore.load()?.let { json.encodeToString(it) }

    fun restoreCheckpointFromJson(rawJson: String): WorkflowCheckpoint? {
        val decoded = runCatching { json.decodeFromString<WorkflowCheckpoint>(rawJson) }.getOrNull()
        if (decoded != null) {
            checkpointStore.save(decoded)
        } else {
            checkpointStore.clear()
        }
        return decoded
    }

    /**
     * Recovers an interrupted workflow from the stored checkpoint without re-running completed steps.
     */
    suspend fun resumeFromCheckpoint(
        authorizedChatId: String,
        isTelegramConnected: Boolean = true,
        confirmedStepIds: Set<String> = emptySet(),
    ): AutomationExecutionProgress {
        val cp = checkpointStore.load()
            ?: return failProgress(null, null, "No saved workflow checkpoint to resume.")
        return runWorkflow(
            workflowId = cp.workflowId,
            authorizedChatId = authorizedChatId,
            isTelegramConnected = isTelegramConnected,
            runId = "${cp.runId}-resume-${timeProvider.nowEpochMs()}",
            confirmedStepIds = confirmedStepIds,
            startAtStepIndex = cp.nextStepIndex,
            preCompletedStepIds = cp.completedStepIds.toSet(),
        )
    }

    suspend fun runWorkflow(
        workflowId: String,
        authorizedChatId: String,
        isTelegramConnected: Boolean = true,
        runId: String? = null,
        confirmedStepIds: Set<String> = emptySet(),
    ): AutomationExecutionProgress = runWorkflow(
        workflowId = workflowId,
        authorizedChatId = authorizedChatId,
        isTelegramConnected = isTelegramConnected,
        runId = runId,
        confirmedStepIds = confirmedStepIds,
        startAtStepIndex = 0,
        preCompletedStepIds = emptySet(),
    )

    private suspend fun runWorkflow(
        workflowId: String,
        authorizedChatId: String,
        isTelegramConnected: Boolean,
        runId: String?,
        confirmedStepIds: Set<String>,
        startAtStepIndex: Int,
        preCompletedStepIds: Set<String>,
    ): AutomationExecutionProgress = runMutex.withLock {
        val workflow = getWorkflow(workflowId)
            ?: return@withLock failProgress(workflowId, null, "Workflow not found: $workflowId")

        val validationErrors = validateWorkflow(workflow)
        if (validationErrors.isNotEmpty()) {
            return@withLock failProgress(workflow.id, workflow.name, validationErrors.joinToString("; "))
        }

        if (!workflow.enabled) {
            return@withLock failProgress(workflow.id, workflow.name, "Workflow is disabled by owner.")
        }

        val effectiveRunId = runId?.trim()?.takeIf { it.isNotEmpty() }
            ?: "auto-${workflow.id}-${timeProvider.nowEpochMs()}"

        if (runId != null && !recordRunKey(effectiveRunId)) {
            return@withLock progressFlow.value.copy(
                workflowId = workflow.id,
                workflowName = workflow.name,
                runId = effectiveRunId,
                state = AutomationRunState.FAILED,
                lastError = "Duplicate workflow run ignored: $effectiveRunId",
            )
        }

        cancelRequested.set(false)
        pauseRequested.set(false)
        val logs = mutableListOf<AutomationStepLog>()
        val completedIds = preCompletedStepIds.toMutableSet()
        var previousFailed = false

        taskMonitoringHub.registerTask(
            taskId = effectiveRunId,
            title = "Workflow: ${workflow.name}",
            source = TaskSource.WORKFLOW,
            totalSteps = workflow.steps.size,
            initialState = MonitoredTaskState.RUNNING,
            summary = "Running ${workflow.name} (v${workflow.version})",
        )

        progressFlow.value = AutomationExecutionProgress(
            workflowId = workflow.id,
            workflowName = workflow.name,
            runId = effectiveRunId,
            state = AutomationRunState.RUNNING,
            currentStepIndex = startAtStepIndex.coerceIn(0, workflow.steps.size),
            totalSteps = workflow.steps.size,
            logs = emptyList(),
        )

        val safeStart = startAtStepIndex.coerceIn(0, workflow.steps.size)
        for (index in safeStart until workflow.steps.size) {
            val step = workflow.steps[index]

            if (cancelRequested.get()) {
                checkpointStore.clear()
                return@withLock finishProgress(
                    workflow = workflow,
                    runId = effectiveRunId,
                    state = AutomationRunState.CANCELLED,
                    currentStepIndex = index,
                    logs = logs,
                    error = "Cancelled by owner.",
                    completedCount = completedIds.size,
                )
            }

            if (pauseRequested.get()) {
                checkpointStore.save(
                    WorkflowCheckpoint(
                        runId = effectiveRunId,
                        workflowId = workflow.id,
                        workflowVersion = workflow.version,
                        nextStepIndex = index,
                        completedStepIds = completedIds.toList(),
                        paused = true,
                        updatedAtEpochMs = timeProvider.nowEpochMs(),
                    ),
                )
                return@withLock finishProgress(
                    workflow = workflow,
                    runId = effectiveRunId,
                    state = AutomationRunState.PAUSED,
                    currentStepIndex = index,
                    logs = logs,
                    error = "Paused by owner; checkpoint saved.",
                    completedCount = completedIds.size,
                )
            }

            // Conditional branching & dependency gating.
            if (step.skipIfPreviousFailed && previousFailed) {
                logs += AutomationStepLog(
                    stepId = step.id,
                    label = step.label,
                    status = CommandStatus.CANCELLED,
                    attempts = 0,
                    message = "Skipped because previous step failed.",
                    timestampEpochMs = timeProvider.nowEpochMs(),
                )
                continue
            }

            val missingDeps = step.dependsOnStepIds.filter { it !in completedIds }
            if (missingDeps.isNotEmpty()) {
                return@withLock finishProgress(
                    workflow = workflow,
                    runId = effectiveRunId,
                    state = AutomationRunState.FAILED,
                    currentStepIndex = index,
                    logs = logs,
                    error = "Dependency not satisfied for '${step.label}': ${missingDeps.joinToString(", ")}",
                    completedCount = completedIds.size,
                )
            }

            if (step.requiresConfirmation && step.id !in confirmedStepIds) {
                checkpointStore.save(
                    WorkflowCheckpoint(
                        runId = effectiveRunId,
                        workflowId = workflow.id,
                        workflowVersion = workflow.version,
                        nextStepIndex = index,
                        completedStepIds = completedIds.toList(),
                        paused = true,
                        updatedAtEpochMs = timeProvider.nowEpochMs(),
                    ),
                )
                val awaiting = AutomationExecutionProgress(
                    workflowId = workflow.id,
                    workflowName = workflow.name,
                    runId = effectiveRunId,
                    state = AutomationRunState.AWAITING_CONFIRMATION,
                    currentStepIndex = index,
                    totalSteps = workflow.steps.size,
                    pendingConfirmationStep = step,
                    logs = logs.toList(),
                )
                progressFlow.value = awaiting
                taskMonitoringHub.updateProgress(
                    taskId = effectiveRunId,
                    state = MonitoredTaskState.AWAITING_CONFIRMATION,
                    completedSteps = completedIds.size,
                    summary = "Waiting for owner confirmation: ${step.label}",
                )
                return@withLock awaiting
            }

            val maxAllowedRetries = if (step.requiresConfirmation) 0 else step.maxRetries.coerceIn(0, MAX_RETRIES_PER_STEP)
            val maxAttempts = maxAllowedRetries + 1
            var lastRecord: CommandExecutionRecord? = null
            var lastAssessment: FailureAssessment? = null
            var attemptsUsed = 0

            for (attempt in 1..maxAttempts) {
                attemptsUsed = attempt
                if (cancelRequested.get()) break
                try {
                    val record = withTimeout(step.timeoutMs.coerceIn(500L, MAX_STEP_TIMEOUT_MS)) {
                        commandPipeline.process(
                            command = IncomingTelegramCommand(
                                commandId = "$effectiveRunId-${step.id}-a$attempt",
                                telegramUpdateId = null,
                                senderChatId = authorizedChatId,
                                text = step.commandText,
                                receivedAtEpochMs = timeProvider.nowEpochMs(),
                            ),
                            authorizedChatId = authorizedChatId,
                            isTelegramConnected = isTelegramConnected,
                        )
                    }
                    lastRecord = record
                    if (record.status == CommandStatus.SUCCESS) {
                        lastAssessment = null
                        break
                    }
                    val assessment = failureRecoveryEngine.classify(
                        status = record.status,
                        actionName = record.actionName,
                        message = record.resultMessage,
                        outcomeCode = record.outcomeCode,
                    )
                    lastAssessment = assessment
                    val willRetry = attempt < maxAttempts && assessment.safeToAutoRetry
                    failureRecoveryEngine.recordRecovery(
                        taskId = "$effectiveRunId:${step.id}",
                        actionName = record.actionName,
                        assessment = assessment,
                        retryAttempted = attempt > 1,
                        resolved = false,
                    )
                    if (!willRetry) break
                } catch (_: TimeoutCancellationException) {
                    val assessment = failureRecoveryEngine.classify(
                        status = CommandStatus.FAILED,
                        actionName = step.label,
                        message = "Step timed out after ${step.timeoutMs}ms.",
                        outcomeCode = OutcomeCodes.TIMEOUT,
                    )
                    lastAssessment = assessment
                    lastRecord = CommandExecutionRecord(
                        commandId = "$effectiveRunId-${step.id}-a$attempt",
                        telegramUpdateId = null,
                        chatIdMasked = "***",
                        sanitizedCommandText = step.commandText,
                        actionName = "TIMEOUT",
                        status = CommandStatus.FAILED,
                        resultMessage = assessment.explanation,
                        statusHistory = listOf(CommandStatus.FAILED),
                        timestampEpochMs = timeProvider.nowEpochMs(),
                        outcomeCode = OutcomeCodes.TIMEOUT,
                    )
                    failureRecoveryEngine.recordRecovery(
                        taskId = "$effectiveRunId:${step.id}",
                        actionName = step.label,
                        assessment = assessment,
                        retryAttempted = attempt > 1,
                        resolved = false,
                    )
                    if (attempt >= maxAttempts || !assessment.safeToAutoRetry) break
                } catch (c: CancellationException) {
                    throw c
                } catch (e: Exception) {
                    val assessment = failureRecoveryEngine.classify(
                        status = CommandStatus.FAILED,
                        actionName = step.label,
                        message = e.message ?: "Unexpected step failure.",
                    )
                    lastAssessment = assessment
                    lastRecord = CommandExecutionRecord(
                        commandId = "$effectiveRunId-${step.id}-a$attempt",
                        telegramUpdateId = null,
                        chatIdMasked = "***",
                        sanitizedCommandText = step.commandText,
                        actionName = "AUTOMATION_STEP",
                        status = CommandStatus.FAILED,
                        resultMessage = assessment.explanation,
                        statusHistory = listOf(CommandStatus.FAILED),
                        timestampEpochMs = timeProvider.nowEpochMs(),
                    )
                    if (attempt >= maxAttempts || !assessment.safeToAutoRetry) break
                }
            }

            val finalRecord = lastRecord
            if (finalRecord?.status == CommandStatus.SUCCESS) {
                completedIds += step.id
                previousFailed = false
            } else {
                previousFailed = true
            }

            logs += AutomationStepLog(
                stepId = step.id,
                label = step.label,
                status = finalRecord?.status ?: CommandStatus.CANCELLED,
                attempts = attemptsUsed,
                message = finalRecord?.resultMessage ?: "Cancelled before completion.",
                timestampEpochMs = timeProvider.nowEpochMs(),
                failureCategory = lastAssessment?.category,
                recoverySuggestion = lastAssessment?.suggestion,
            )

            checkpointStore.save(
                WorkflowCheckpoint(
                    runId = effectiveRunId,
                    workflowId = workflow.id,
                    workflowVersion = workflow.version,
                    nextStepIndex = index + 1,
                    completedStepIds = completedIds.toList(),
                    paused = false,
                    updatedAtEpochMs = timeProvider.nowEpochMs(),
                ),
            )

            progressFlow.value = AutomationExecutionProgress(
                workflowId = workflow.id,
                workflowName = workflow.name,
                runId = effectiveRunId,
                state = AutomationRunState.RUNNING,
                currentStepIndex = index + 1,
                totalSteps = workflow.steps.size,
                logs = logs.toList(),
            )

            taskMonitoringHub.updateProgress(
                taskId = effectiveRunId,
                state = MonitoredTaskState.RUNNING,
                completedSteps = completedIds.size,
                summary = "Completed step ${index + 1}/${workflow.steps.size}: ${step.label}",
            )

            if (finalRecord == null && cancelRequested.get()) {
                checkpointStore.clear()
                return@withLock finishProgress(
                    workflow = workflow,
                    runId = effectiveRunId,
                    state = AutomationRunState.CANCELLED,
                    currentStepIndex = index + 1,
                    logs = logs,
                    error = "Cancelled by owner.",
                    completedCount = completedIds.size,
                )
            }

            if (finalRecord?.status == CommandStatus.FAILED || finalRecord?.status == CommandStatus.CANCELLED) {
                return@withLock finishProgress(
                    workflow = workflow,
                    runId = effectiveRunId,
                    state = AutomationRunState.FAILED,
                    currentStepIndex = index + 1,
                    logs = logs,
                    error = "Step '${step.label}' stopped with ${finalRecord.status}: ${finalRecord.resultMessage}",
                    completedCount = completedIds.size,
                    suggestion = lastAssessment?.suggestion,
                )
            }
        }

        checkpointStore.clear()
        finishProgress(
            workflow = workflow,
            runId = effectiveRunId,
            state = AutomationRunState.COMPLETED,
            currentStepIndex = workflow.steps.size,
            logs = logs,
            error = null,
            completedCount = completedIds.size,
        )
    }

    private fun finishProgress(
        workflow: AutomationWorkflow,
        runId: String,
        state: AutomationRunState,
        currentStepIndex: Int,
        logs: List<AutomationStepLog>,
        error: String?,
        completedCount: Int,
        suggestion: String? = null,
    ): AutomationExecutionProgress {
        val result = AutomationExecutionProgress(
            workflowId = workflow.id,
            workflowName = workflow.name,
            runId = runId,
            state = state,
            currentStepIndex = currentStepIndex,
            totalSteps = workflow.steps.size,
            logs = logs.toList(),
            lastError = error,
        )
        progressFlow.value = result
        val taskState = when (state) {
            AutomationRunState.COMPLETED -> MonitoredTaskState.COMPLETED
            AutomationRunState.CANCELLED -> MonitoredTaskState.CANCELLED
            AutomationRunState.PAUSED -> MonitoredTaskState.PENDING
            AutomationRunState.AWAITING_CONFIRMATION -> MonitoredTaskState.AWAITING_CONFIRMATION
            AutomationRunState.FAILED -> MonitoredTaskState.FAILED
            else -> MonitoredTaskState.RUNNING
        }
        taskMonitoringHub.updateProgress(
            taskId = runId,
            state = taskState,
            completedSteps = completedCount,
            summary = error ?: "${workflow.name}: ${state.name} ($completedCount/${workflow.steps.size})",
            failureExplanation = if (state == AutomationRunState.FAILED) error else null,
            recoverySuggestion = suggestion,
        )
        if (state == AutomationRunState.COMPLETED || state == AutomationRunState.FAILED || state == AutomationRunState.CANCELLED) {
            historyFlow.update { current ->
                (listOf(
                    WorkflowHistoryEntry(
                        runId = runId,
                        workflowId = workflow.id,
                        workflowName = workflow.name,
                        finalState = state,
                        completedSteps = completedCount,
                        totalSteps = workflow.steps.size,
                        finishedAtEpochMs = timeProvider.nowEpochMs(),
                        summary = error ?: "Completed $completedCount/${workflow.steps.size} steps.",
                    ),
                ) + current).take(MAX_HISTORY_ENTRIES)
            }
        }
        return result
    }

    private fun failProgress(
        workflowId: String?,
        workflowName: String?,
        message: String,
    ): AutomationExecutionProgress {
        val state = AutomationExecutionProgress(
            workflowId = workflowId,
            workflowName = workflowName,
            state = AutomationRunState.FAILED,
            lastError = message,
        )
        progressFlow.value = state
        return state
    }

    private fun recordRunKey(key: String): Boolean {
        synchronized(executedRunKeys) {
            if (!executedRunKeys.add(key)) return false
            if (executedRunKeys.size > MAX_TRACKED_RUN_KEYS) {
                val oldest = executedRunKeys.iterator().next()
                executedRunKeys.remove(oldest)
            }
            return true
        }
    }

    companion object {
        const val TEMPLATE_FOCUS_MODE = "focus_mode"
        const val TEMPLATE_BATTERY_SAVER_ROUTINE = "battery_saver_routine"
        const val TEMPLATE_EVENING_QUIET_MODE = "evening_quiet_mode"
        const val TEMPLATE_STUDY_SESSION = "study_session"
        const val TEMPLATE_COMMUTE_READY = "commute_ready"

        const val DEFAULT_STEP_TIMEOUT_MS = 10_000L
        private const val MAX_STEP_TIMEOUT_MS = 30_000L
        private const val MAX_RETRIES_PER_STEP = 2
        private const val MAX_TRACKED_RUN_KEYS = 64
        private const val MAX_HISTORY_ENTRIES = 40

        fun defaultTemplates(): List<AutomationWorkflow> = listOf(
            AutomationWorkflow(
                id = TEMPLATE_FOCUS_MODE,
                name = "Focus Mode",
                description = "Enables Do Not Disturb, lowers volume to 15%, and verifies device modes.",
                steps = listOf(
                    AutomationStep(
                        id = "dnd-on",
                        label = "Enable Do Not Disturb",
                        commandText = "turn on dnd",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "volume-quiet",
                        label = "Set volume to 15%",
                        commandText = "set volume to 15",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "check-modes",
                        label = "Verify device modes",
                        commandText = "check all modes",
                        maxRetries = 0,
                    ),
                ),
            ),
            AutomationWorkflow(
                id = TEMPLATE_BATTERY_SAVER_ROUTINE,
                name = "Battery Saver Routine",
                description = "Checks battery level, dims brightness, turns off flashlight, and opens Battery Saver.",
                steps = listOf(
                    AutomationStep(
                        id = "battery-status",
                        label = "Check battery status",
                        commandText = "check battery",
                        maxRetries = 0,
                    ),
                    AutomationStep(
                        id = "brightness-low",
                        label = "Set brightness to 25%",
                        commandText = "set brightness to 25",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "torch-off",
                        label = "Turn off flashlight",
                        commandText = "turn off flashlight",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "battery-saver-on",
                        label = "Enable Battery Saver",
                        commandText = "turn on battery saver",
                        maxRetries = 0,
                    ),
                ),
            ),
            AutomationWorkflow(
                id = TEMPLATE_EVENING_QUIET_MODE,
                name = "Evening Quiet Mode",
                description = "Dims screen, switches to vibrate mode, and pauses for confirmation before locking.",
                steps = listOf(
                    AutomationStep(
                        id = "dim-screen",
                        label = "Set brightness to 15%",
                        commandText = "set brightness to 15",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "vibrate-on",
                        label = "Switch to vibrate mode",
                        commandText = "turn on vibrate mode",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "lock-device",
                        label = "Lock device",
                        commandText = "lock phone",
                        maxRetries = 0,
                        requiresConfirmation = true,
                    ),
                ),
            ),
            AutomationWorkflow(
                id = TEMPLATE_STUDY_SESSION,
                name = "Study Session",
                description = "Prepares a distraction-free study setup with DND, comfortable brightness, and low volume.",
                steps = listOf(
                    AutomationStep(
                        id = "study-dnd",
                        label = "Enable Do Not Disturb",
                        commandText = "turn on dnd",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "study-brightness",
                        label = "Set brightness to 55%",
                        commandText = "set brightness to 55",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "study-volume",
                        label = "Set volume to 10%",
                        commandText = "set volume to 10",
                        maxRetries = 1,
                    ),
                ),
            ),
            AutomationWorkflow(
                id = TEMPLATE_COMMUTE_READY,
                name = "Commute Ready",
                description = "Checks battery and device modes, raises media volume slightly, and turns off flashlight.",
                steps = listOf(
                    AutomationStep(
                        id = "commute-battery",
                        label = "Check battery status",
                        commandText = "check battery",
                        maxRetries = 0,
                    ),
                    AutomationStep(
                        id = "commute-torch-off",
                        label = "Turn off flashlight",
                        commandText = "turn off flashlight",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "commute-volume",
                        label = "Set volume to 65%",
                        commandText = "set volume to 65",
                        maxRetries = 1,
                    ),
                    AutomationStep(
                        id = "commute-modes",
                        label = "Check device modes",
                        commandText = "check all modes",
                        maxRetries = 0,
                    ),
                ),
            ),
        )
    }
}
