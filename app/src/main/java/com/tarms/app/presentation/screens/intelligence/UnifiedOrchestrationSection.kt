package com.tarms.app.presentation.screens.intelligence

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.tarms.app.command.AutomationExecutionProgress
import com.tarms.app.command.AutomationRunState
import com.tarms.app.command.AutomationWorkflow
import com.tarms.app.command.MonitoredTaskState
import com.tarms.app.command.RecoveryRecord
import com.tarms.app.command.TaskMonitorSnapshot
import com.tarms.app.intelligence.GoalPlan
import com.tarms.app.intelligence.GoalTaskStatus
import com.tarms.app.intelligence.MemoryInspectionSnapshot
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle

data class OrchestrationUiState(
    val activePlan: GoalPlan? = null,
    val lastSummary: String? = null,
    val workflows: List<AutomationWorkflow> = emptyList(),
    val workflowProgress: AutomationExecutionProgress = AutomationExecutionProgress(),
    val taskSnapshot: TaskMonitorSnapshot = TaskMonitorSnapshot(),
    val recoveryHistory: List<RecoveryRecord> = emptyList(),
    val memorySnapshot: MemoryInspectionSnapshot = MemoryInspectionSnapshot(
        sessionId = "default",
        memoryEnabled = true,
        ttlMs = 120_000L,
        activeEntryCount = 0,
        totalSessionCount = 0,
        lastActionName = null,
        entries = emptyList(),
    ),
)

/**
 * Phase 2 Unified AI Orchestration Panel embedded directly into Command Intelligence.
 *
 * Strictly backed by live StateFlow values from GoalPlanningEngine, AutomationWorkflowEngine,
 * TaskMonitoringHub, FailureRecoveryEngine, and ConversationContextTracker — zero fake metrics.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnifiedOrchestrationSection(
    state: OrchestrationUiState,
    onPreviewGoal: (String) -> Unit,
    onRunGoal: (String) -> Unit,
    onCancelGoal: () -> Unit,
    onRunWorkflow: (String) -> Unit,
    onToggleWorkflow: (String, Boolean) -> Unit,
    onPauseWorkflow: () -> Unit,
    onResumeWorkflow: () -> Unit,
    onCancelWorkflow: () -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onClearMemory: () -> Unit,
    onClearRecoveryHistory: () -> Unit,
    onClearCompletedTasks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var goalInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Goal Planning Dashboard
        TARMSCard(modifier = Modifier.testTag("phase2_goal_planner_card")) {
            TARMSSectionHeader(
                title = "Goal Planning Dashboard",
                subtitle = "MULTI-STEP · DEPENDENCY-CHECKED",
                icon = Icons.Outlined.AccountTree,
            )
            OutlinedTextField(
                value = goalInput,
                onValueChange = { goalInput = it },
                label = { Text("Compound goal (EN / বাংলা / Banglish)") },
                placeholder = { Text("e.g. turn on flashlight then check battery") },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase2_goal_input"),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TARMSButton(
                    label = "Preview Plan",
                    onClick = { if (goalInput.isNotBlank()) onPreviewGoal(goalInput) },
                    style = TarmsButtonStyle.SECONDARY,
                    testTag = "phase2_preview_goal_button",
                )
                TARMSButton(
                    label = "Run Goal",
                    onClick = { if (goalInput.isNotBlank()) onRunGoal(goalInput) },
                    icon = Icons.Outlined.PlayArrow,
                    testTag = "phase2_run_goal_button",
                )
                TARMSButton(
                    label = "Cancel",
                    onClick = onCancelGoal,
                    style = TarmsButtonStyle.DANGER,
                    icon = Icons.Outlined.Stop,
                    testTag = "phase2_cancel_goal_button",
                )
            }
            state.activePlan?.let { plan ->
                val progress = plan.computeProgress()
                KeyValueRow(
                    key = "Plan",
                    value = "${plan.goalId} v${plan.planVersion} · ${progress.completedSteps}/${progress.totalSteps}",
                    monospaceValue = true,
                )
                if (plan.blockedReasons.isNotEmpty()) {
                    Text(
                        text = plan.blockedReasons.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                plan.steps.forEach { step ->
                    val tone = when (step.executionStatus) {
                        GoalTaskStatus.COMPLETED -> StatusTone.SUCCESS
                        GoalTaskStatus.FAILED -> StatusTone.ERROR
                        GoalTaskStatus.AWAITING_CONFIRMATION -> StatusTone.WARNING
                        else -> StatusTone.INFO
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${step.order}. ${step.translated.action.actionName}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Text(
                                    text = step.rawClause,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TARMSStatusIndicator(label = step.executionStatus.name, tone = tone)
                        }
                    }
                }
            }
            state.lastSummary?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // 2. Workflow Management Center
        TARMSCard(modifier = Modifier.testTag("phase2_workflow_center_card")) {
            TARMSSectionHeader(
                title = "Workflow Management Center",
                subtitle = "${state.workflows.size} TEMPLATES",
                icon = Icons.Outlined.AutoMode,
            )
            val wp = state.workflowProgress
            KeyValueRow(
                key = "Runner State",
                value = "${wp.state.name} (${wp.currentStepIndex}/${wp.totalSteps})",
                monospaceValue = true,
            )
            if (wp.state == AutomationRunState.RUNNING || wp.state == AutomationRunState.PAUSED) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (wp.state == AutomationRunState.RUNNING) {
                        TARMSButton(
                            label = "Pause",
                            onClick = onPauseWorkflow,
                            style = TarmsButtonStyle.SECONDARY,
                            testTag = "phase2_pause_workflow_button",
                        )
                    } else {
                        TARMSButton(
                            label = "Resume",
                            onClick = onResumeWorkflow,
                            testTag = "phase2_resume_workflow_button",
                        )
                    }
                    TARMSButton(
                        label = "Stop",
                        onClick = onCancelWorkflow,
                        style = TarmsButtonStyle.DANGER,
                        testTag = "phase2_stop_workflow_button",
                    )
                }
            }
            state.workflows.forEach { wf ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase2_workflow_${wf.id}"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = wf.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${wf.steps.size} steps · v${wf.version}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = wf.enabled,
                                onCheckedChange = { onToggleWorkflow(wf.id, it) },
                                modifier = Modifier.testTag("phase2_workflow_toggle_${wf.id}"),
                            )
                        }
                        Text(
                            text = wf.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TARMSButton(
                            label = "Run ${wf.name}",
                            onClick = { onRunWorkflow(wf.id) },
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = wf.enabled,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "phase2_run_workflow_${wf.id}",
                        )
                    }
                }
            }
        }

        // 3. Task Monitoring Dashboard (Real States Only)
        val snap = state.taskSnapshot
        TARMSCard(modifier = Modifier.testTag("phase2_task_monitor_card")) {
            TARMSSectionHeader(
                title = "Task Monitoring Dashboard",
                subtitle = "LIVE · ${snap.activeCount} ACTIVE",
                icon = Icons.Outlined.MonitorHeart,
            )
            KeyValueRow(key = "Running / Pending", value = "${snap.runningCount} / ${snap.pendingCount}", monospaceValue = true)
            KeyValueRow(key = "Done / Failed / Cancelled", value = "${snap.completedCount} / ${snap.failedCount} / ${snap.cancelledCount}", monospaceValue = true)
            snap.tasks.take(5).forEach { task ->
                val tone = when (task.state) {
                    MonitoredTaskState.COMPLETED -> StatusTone.SUCCESS
                    MonitoredTaskState.FAILED -> StatusTone.ERROR
                    MonitoredTaskState.AWAITING_CONFIRMATION -> StatusTone.WARNING
                    else -> StatusTone.INFO
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = task.title, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${task.source.label} · ${task.completedSteps}/${task.totalSteps}" +
                                if (task.isTerminal) " · ${task.durationMs}ms" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TARMSStatusIndicator(label = task.state.label, tone = tone)
                }
            }
            if (snap.tasks.any { it.isTerminal }) {
                TARMSButton(
                    label = "Clear Completed Tasks",
                    onClick = onClearCompletedTasks,
                    style = TarmsButtonStyle.SECONDARY,
                    testTag = "phase2_clear_tasks_button",
                )
            }
        }

        // 4. Memory & Context Manager
        val mem = state.memorySnapshot
        TARMSCard(modifier = Modifier.testTag("phase2_memory_card")) {
            TARMSSectionHeader(
                title = "Memory & Context Manager",
                subtitle = "SESSION: ${mem.sessionId.uppercase()} · TTL ${mem.ttlMs / 1000}s",
                icon = Icons.Outlined.Memory,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Short-term command context (${mem.activeEntryCount} entries)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = mem.memoryEnabled,
                    onCheckedChange = onToggleMemory,
                    modifier = Modifier.testTag("phase2_memory_toggle"),
                )
            }
            KeyValueRow(key = "Last Action", value = mem.lastActionName ?: "None", monospaceValue = true)
            TARMSButton(
                label = "Clear Session Memory",
                onClick = onClearMemory,
                style = TarmsButtonStyle.SECONDARY,
                testTag = "phase2_clear_memory_button",
            )
        }

        // 5. Failure Recovery Panel
        TARMSCard(modifier = Modifier.testTag("phase2_recovery_card")) {
            TARMSSectionHeader(
                title = "Failure Recovery Panel",
                subtitle = "${state.recoveryHistory.size} RECORDED",
                icon = Icons.Outlined.Healing,
            )
            if (state.recoveryHistory.isEmpty()) {
                Text(
                    text = "No failures recorded in this session.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.recoveryHistory.take(4).forEach { rec ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${rec.category.label} · ${rec.actionName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(text = rec.explanation, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Next: ${rec.suggestion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                TARMSButton(
                    label = "Clear Recovery History",
                    onClick = onClearRecoveryHistory,
                    style = TarmsButtonStyle.SECONDARY,
                    testTag = "phase2_clear_recovery_button",
                )
            }
        }
    }
}
