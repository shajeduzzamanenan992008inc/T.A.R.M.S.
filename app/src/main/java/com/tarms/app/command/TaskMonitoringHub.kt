package com.tarms.app.command

import com.tarms.app.core.common.TimeProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

enum class TaskSource(val label: String) {
    MANUAL("Manual"),
    TELEGRAM("Telegram"),
    VOICE("Voice"),
    WORKFLOW("Workflow"),
    GOAL_PLAN("Goal Plan"),
}

enum class MonitoredTaskState(val label: String) {
    PENDING("Pending"),
    RUNNING("Running"),
    AWAITING_CONFIRMATION("Awaiting Confirmation"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled"),
}

data class MonitoredTask(
    val taskId: String,
    val title: String,
    val source: TaskSource,
    val state: MonitoredTaskState,
    val completedSteps: Int = 0,
    val totalSteps: Int = 1,
    val startedAtEpochMs: Long,
    val completedAtEpochMs: Long? = null,
    val summary: String = "",
    val failureExplanation: String? = null,
    val recoverySuggestion: String? = null,
) {
    val durationMs: Long
        get() = ((completedAtEpochMs ?: startedAtEpochMs) - startedAtEpochMs).coerceAtLeast(0L)

    val isTerminal: Boolean
        get() = state == MonitoredTaskState.COMPLETED ||
            state == MonitoredTaskState.FAILED ||
            state == MonitoredTaskState.CANCELLED
}

data class TaskTimelineEvent(
    val id: String,
    val taskId: String,
    val state: MonitoredTaskState,
    val message: String,
    val timestampEpochMs: Long,
)

data class TaskMonitorSnapshot(
    val activeCount: Int = 0,
    val pendingCount: Int = 0,
    val runningCount: Int = 0,
    val awaitingConfirmationCount: Int = 0,
    val completedCount: Int = 0,
    val failedCount: Int = 0,
    val cancelledCount: Int = 0,
    val tasks: List<MonitoredTask> = emptyList(),
    val timeline: List<TaskTimelineEvent> = emptyList(),
)

/**
 * Centralized real-time task monitor and execution timeline.
 *
 * Strictly reflects ACTUAL task states, step counts, and elapsed durations —
 * never fabricates percentages or simulated progress animations.
 */
@Singleton
class TaskMonitoringHub @Inject constructor(
    private val timeProvider: TimeProvider,
) {
    private val snapshotFlow = MutableStateFlow(TaskMonitorSnapshot())
    val snapshot: StateFlow<TaskMonitorSnapshot> = snapshotFlow.asStateFlow()

    fun registerTask(
        taskId: String,
        title: String,
        source: TaskSource,
        totalSteps: Int = 1,
        initialState: MonitoredTaskState = MonitoredTaskState.PENDING,
        summary: String = "",
    ) {
        val now = timeProvider.nowEpochMs()
        val task = MonitoredTask(
            taskId = taskId,
            title = title.take(120),
            source = source,
            state = initialState,
            completedSteps = 0,
            totalSteps = totalSteps.coerceAtLeast(1),
            startedAtEpochMs = now,
            summary = summary,
        )
        mutate(
            task = task,
            eventMessage = "${source.label}: $title (${initialState.label})",
            now = now,
        )
    }

    fun updateProgress(
        taskId: String,
        state: MonitoredTaskState,
        completedSteps: Int? = null,
        totalSteps: Int? = null,
        summary: String? = null,
        failureExplanation: String? = null,
        recoverySuggestion: String? = null,
    ) {
        val now = timeProvider.nowEpochMs()
        snapshotFlow.update { current ->
            val existing = current.tasks.firstOrNull { it.taskId == taskId } ?: return@update current
            val terminalNow = state == MonitoredTaskState.COMPLETED ||
                state == MonitoredTaskState.FAILED ||
                state == MonitoredTaskState.CANCELLED
            val updated = existing.copy(
                state = state,
                completedSteps = (completedSteps ?: existing.completedSteps)
                    .coerceIn(0, (totalSteps ?: existing.totalSteps).coerceAtLeast(1)),
                totalSteps = (totalSteps ?: existing.totalSteps).coerceAtLeast(1),
                completedAtEpochMs = if (terminalNow) now else null,
                summary = summary ?: existing.summary,
                failureExplanation = failureExplanation ?: existing.failureExplanation,
                recoverySuggestion = recoverySuggestion ?: existing.recoverySuggestion,
            )
            val newTasks = (listOf(updated) + current.tasks.filterNot { it.taskId == taskId })
                .take(MAX_TASKS)
            val event = TaskTimelineEvent(
                id = "ev-$now-${current.timeline.size}",
                taskId = taskId,
                state = state,
                message = summary ?: failureExplanation ?: "${updated.title}: ${state.label}",
                timestampEpochMs = now,
            )
            buildSnapshot(
                tasks = newTasks,
                timeline = (listOf(event) + current.timeline).take(MAX_TIMELINE_EVENTS),
            )
        }
    }

    fun formatTelegramStatusSummary(maxTasks: Int = 5): String {
        val snap = snapshotFlow.value
        val header = "T.A.R.M.S. Task Monitor — Active: ${snap.activeCount} | Done: ${snap.completedCount} | Failed: ${snap.failedCount} | Cancelled: ${snap.cancelledCount}"
        if (snap.tasks.isEmpty()) return "$header\nNo tasks recorded yet."
        val lines = snap.tasks.take(maxTasks).map { task ->
            val stepText = if (task.totalSteps > 1) " [${task.completedSteps}/${task.totalSteps}]" else ""
            val durationText = if (task.isTerminal) " (${task.durationMs}ms)" else ""
            "• [${task.state.label}] ${task.title}$stepText$durationText"
        }
        return (listOf(header) + lines).joinToString("\n")
    }

    fun formatVoiceStatusSummary(): String {
        val snap = snapshotFlow.value
        return when {
            snap.runningCount > 0 ->
                "${snap.runningCount} task currently running. ${snap.completedCount} completed, ${snap.failedCount} failed."
            snap.awaitingConfirmationCount > 0 ->
                "${snap.awaitingConfirmationCount} task waiting for your confirmation."
            snap.tasks.isEmpty() ->
                "No active tasks right now."
            else ->
                "${snap.completedCount} tasks completed, ${snap.failedCount} failed, and ${snap.cancelledCount} cancelled."
        }
    }

    fun clearCompleted() {
        snapshotFlow.update { current ->
            val remaining = current.tasks.filterNot { it.isTerminal }
            buildSnapshot(tasks = remaining, timeline = current.timeline)
        }
    }

    private fun mutate(task: MonitoredTask, eventMessage: String, now: Long) {
        snapshotFlow.update { current ->
            val newTasks = (listOf(task) + current.tasks.filterNot { it.taskId == task.taskId })
                .take(MAX_TASKS)
            val event = TaskTimelineEvent(
                id = "ev-$now-${current.timeline.size}",
                taskId = task.taskId,
                state = task.state,
                message = eventMessage,
                timestampEpochMs = now,
            )
            buildSnapshot(
                tasks = newTasks,
                timeline = (listOf(event) + current.timeline).take(MAX_TIMELINE_EVENTS),
            )
        }
    }

    private fun buildSnapshot(
        tasks: List<MonitoredTask>,
        timeline: List<TaskTimelineEvent>,
    ): TaskMonitorSnapshot = TaskMonitorSnapshot(
        activeCount = tasks.count { !it.isTerminal },
        pendingCount = tasks.count { it.state == MonitoredTaskState.PENDING },
        runningCount = tasks.count { it.state == MonitoredTaskState.RUNNING },
        awaitingConfirmationCount = tasks.count { it.state == MonitoredTaskState.AWAITING_CONFIRMATION },
        completedCount = tasks.count { it.state == MonitoredTaskState.COMPLETED },
        failedCount = tasks.count { it.state == MonitoredTaskState.FAILED },
        cancelledCount = tasks.count { it.state == MonitoredTaskState.CANCELLED },
        tasks = tasks,
        timeline = timeline,
    )

    companion object {
        const val MAX_TASKS = 40
        const val MAX_TIMELINE_EVENTS = 80
    }
}
