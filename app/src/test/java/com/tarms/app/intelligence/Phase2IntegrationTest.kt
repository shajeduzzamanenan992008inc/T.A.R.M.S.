package com.tarms.app.intelligence

import com.tarms.app.command.AndroidActionExecutor
import com.tarms.app.command.AutomationRunState
import com.tarms.app.command.AutomationStep
import com.tarms.app.command.AutomationWorkflow
import com.tarms.app.command.AutomationWorkflowEngine
import com.tarms.app.command.CommandAction
import com.tarms.app.command.CommandPipeline
import com.tarms.app.command.CommandStatus
import com.tarms.app.command.CommandValidationResult
import com.tarms.app.command.CommandValidator
import com.tarms.app.command.ExecutionOutcome
import com.tarms.app.command.FailureCategory
import com.tarms.app.command.FailureRecoveryEngine
import com.tarms.app.command.LocalNaturalLanguageCommandTranslator
import com.tarms.app.command.MonitoredTaskState
import com.tarms.app.command.OutcomeCodes
import com.tarms.app.command.TaskMonitoringHub
import com.tarms.app.command.TaskSource
import com.tarms.app.command.TranslatedCommand
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2IntegrationTest {

    private class FakeClock(var nowMs: Long = 1_700_000_000_000L) : TimeProvider {
        override fun nowEpochMs(): Long = nowMs
    }

    private data class Stack(
        val clock: FakeClock,
        val validator: CommandValidator,
        val planner: GoalPlanningEngine,
        val tracker: ConversationContextTracker,
        val recovery: FailureRecoveryEngine,
        val monitor: TaskMonitoringHub,
        val pipeline: CommandPipeline,
        val workflows: AutomationWorkflowEngine,
        val orchestrator: UnifiedAiOrchestrator,
        val executed: MutableList<String>,
    )

    private fun buildStack(
        onExecute: suspend (CommandAction) -> ExecutionOutcome = { action ->
            ExecutionOutcome(CommandStatus.SUCCESS, "OK:${action.actionName}")
        },
    ): Stack {
        val clock = FakeClock()
        val security = SecurityValidator()
        val validator = CommandValidator(security)
        val translator = LocalNaturalLanguageCommandTranslator()
        val planner = GoalPlanningEngine(translator, validator)
        val tracker = ConversationContextTracker(clock)
        val recovery = FailureRecoveryEngine(clock)
        val monitor = TaskMonitoringHub(clock)
        val executed = mutableListOf<String>()
        val executor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome {
                executed += action.actionName
                return onExecute(action)
            }
        }
        val pipeline = CommandPipeline(
            translator = translator,
            validator = validator,
            executor = executor,
            securityValidator = security,
            timeProvider = clock,
        )
        val workflows = AutomationWorkflowEngine(pipeline, clock, recovery, monitor)
        val orchestrator = UnifiedAiOrchestrator(
            commandPipeline = pipeline,
            goalPlanningEngine = planner,
            workflowEngine = workflows,
            contextTracker = tracker,
            taskMonitoringHub = monitor,
            failureRecoveryEngine = recovery,
            timeProvider = clock,
        )
        return Stack(clock, validator, planner, tracker, recovery, monitor, pipeline, workflows, orchestrator, executed)
    }

    // Scenario A: Telegram -> CommandPipeline -> GoalPlanningEngine
    @Test
    fun scenarioA_telegramOrchestratesMultiStepGoalThroughPipeline() = runTest {
        val s = buildStack()
        val result = s.orchestrator.orchestrate(
            rawText = "turn on flashlight then set volume to 35 and check battery",
            source = TaskSource.TELEGRAM,
            authorizedChatId = "555123456",
            sessionId = "tg-owner",
        )
        assertEquals(MonitoredTaskState.COMPLETED, result.status)
        assertEquals(3, result.records.size)
        assertEquals(listOf("SET_FLASHLIGHT", "SET_VOLUME", "CHECK_BATTERY"), s.executed)
        assertEquals(3, result.plan.computeProgress().completedSteps)
    }

    // Scenario B: Voice -> CommandPipeline -> GoalPlanningEngine (+ vague clarification)
    @Test
    fun scenarioB_voiceRequestsClarificationOnVagueGoalAndExecutesConcreteBanglish() = runTest {
        val s = buildStack()
        val vague = s.orchestrator.orchestrate(
            rawText = "Amar jonno ei kaj ta step by step complete koro.",
            source = TaskSource.VOICE,
            authorizedChatId = "555123456",
        )
        assertTrue(vague.plan.isClarificationNeeded)
        assertEquals(MonitoredTaskState.FAILED, vague.status)
        assertTrue(s.executed.isEmpty())

        val concrete = s.orchestrator.orchestrate(
            rawText = "flashlight on koro then battery check koro",
            source = TaskSource.VOICE,
            authorizedChatId = "555123456",
        )
        assertEquals(MonitoredTaskState.COMPLETED, concrete.status)
        assertEquals(2, s.executed.size)
        assertTrue(concrete.voiceAnnouncement.contains("Completed 2 of 2"))
    }

    // Scenario C: GoalPlanningEngine cycle detection, deduplication & replanning
    @Test
    fun scenarioC_goalPlannerDetectsCyclesDuplicatesAndReplansAfterFailure() {
        val s = buildStack()
        val dupPlan = s.planner.plan("turn on flashlight then turn on flashlight then check battery")
        assertEquals(1, dupPlan.duplicateClauses.size)
        assertEquals(2, dupPlan.steps.size)

        val replanned = s.planner.replanAfterFailure(dupPlan, "step-1", "Hardware error")
        assertEquals(2, replanned.planVersion)
        assertEquals(GoalTaskStatus.FAILED, replanned.steps[0].executionStatus)
        assertEquals(GoalTaskStatus.SKIPPED, replanned.steps[1].executionStatus)

        val cyclicSteps = listOf(
            GoalPlanStep(
                stepId = "a", order = 1, rawClause = "check battery",
                translated = TranslatedCommand(CommandAction.CheckBattery, 1f),
                validationResult = CommandValidationResult.Valid,
                priority = GoalStepPriority.LOW, dependsOnStepIds = listOf("b"),
                isExecutable = true, recoveryHint = "", explanation = "",
            ),
            GoalPlanStep(
                stepId = "b", order = 2, rawClause = "check storage",
                translated = TranslatedCommand(CommandAction.CheckStorage, 1f),
                validationResult = CommandValidationResult.Valid,
                priority = GoalStepPriority.LOW, dependsOnStepIds = listOf("a"),
                isExecutable = true, recoveryHint = "", explanation = "",
            ),
        )
        assertTrue(s.planner.hasDependencyCycle(cyclicSteps))
    }

    // Scenario D: AutomationWorkflowEngine -> 5 templates + cycle reject + conditional branch
    @Test
    fun scenarioD_workflowEnginePreservesTemplatesAddsNewOnesAndRejectsCycles() = runTest {
        val s = buildStack()
        val ids = s.workflows.workflows.value.map { it.id }.toSet()
        assertTrue(AutomationWorkflowEngine.TEMPLATE_FOCUS_MODE in ids)
        assertTrue(AutomationWorkflowEngine.TEMPLATE_BATTERY_SAVER_ROUTINE in ids)
        assertTrue(AutomationWorkflowEngine.TEMPLATE_EVENING_QUIET_MODE in ids)
        assertTrue(AutomationWorkflowEngine.TEMPLATE_STUDY_SESSION in ids)
        assertTrue(AutomationWorkflowEngine.TEMPLATE_COMMUTE_READY in ids)

        val badWorkflow = AutomationWorkflow(
            id = "bad_cycle", name = "Cyclic", description = "Should fail validation",
            steps = listOf(
                AutomationStep("s1", "S1", "check battery", dependsOnStepIds = listOf("s2")),
                AutomationStep("s2", "S2", "check storage", dependsOnStepIds = listOf("s1")),
            ),
        )
        assertFalse(s.workflows.registerWorkflow(badWorkflow))

        val studyResult = s.workflows.runWorkflow(
            workflowId = AutomationWorkflowEngine.TEMPLATE_STUDY_SESSION,
            authorizedChatId = "555123456",
            runId = "study-1",
        )
        assertEquals(AutomationRunState.COMPLETED, studyResult.state)
        assertEquals(3, s.executed.size)
    }

    // Scenario E: ConversationContextTracker session isolation, conflict, dedupe & corrupt JSON recovery
    @Test
    fun scenarioE_contextTrackerIsolatesSessionsDetectsConflictsAndRecoversCorruptJson() {
        val s = buildStack()
        s.tracker.recordAction(CommandAction.SetFlashlight(true), sessionId = "alice", taskId = "t1")
        s.tracker.recordAction(CommandAction.SetFlashlight(true), sessionId = "alice", taskId = "t1")
        assertEquals(1, s.tracker.snapshotHistory("alice").size)
        assertTrue(s.tracker.snapshotHistory("bob").isEmpty())

        val conflict = s.tracker.detectConflict(CommandAction.SetFlashlight(false), sessionId = "alice")
        assertNotNull(conflict)
        assertNull(s.tracker.detectConflict(CommandAction.SetFlashlight(false), sessionId = "bob"))

        val exported = s.tracker.exportSnapshotJson()
        s.tracker.clear()
        assertTrue(s.tracker.restoreSnapshotJson(exported))
        assertEquals(1, s.tracker.snapshotHistory("alice").size)

        // Corrupt JSON must fail safely and clear memory cleanly.
        assertFalse(s.tracker.restoreSnapshotJson("{not valid json!!!"))
        assertTrue(s.tracker.snapshotHistory("alice").isEmpty())
    }

    // Scenario F: Task monitoring -> Telegram & Voice summaries
    @Test
    fun scenarioF_taskMonitoringReportsRealCountsToTelegramAndVoice() = runTest {
        val s = buildStack()
        s.orchestrator.orchestrate("turn on flashlight", TaskSource.MANUAL, "555123456")
        val tgSummary = s.monitor.formatTelegramStatusSummary()
        val voiceSummary = s.monitor.formatVoiceStatusSummary()
        assertTrue(tgSummary.contains("Done: 1"))
        assertTrue(tgSummary.contains("Active: 0"))
        assertTrue(voiceSummary.contains("1 tasks completed"))
    }

    // Scenario G: Failure recovery -> safe retry vs no blind retry on high-impact
    @Test
    fun scenarioG_failureRecoveryClassifiesFailuresAndBlocksBlindHighImpactRetry() {
        val s = buildStack()
        val perm = s.recovery.classify(CommandStatus.WAITING_FOR_PERMISSION, "SET_BRIGHTNESS", "Permission denied")
        assertEquals(FailureCategory.PERMISSION_DENIED, perm.category)
        assertFalse(perm.safeToAutoRetry)

        val net = s.recovery.classify(CommandStatus.FAILED, "OPEN_URL", "Network unreachable", OutcomeCodes.NETWORK_ERROR)
        assertEquals(FailureCategory.NETWORK_UNAVAILABLE, net.category)
        assertTrue(net.safeToAutoRetry)

        val highImpact = s.recovery.classify(CommandStatus.FAILED, "LOCK_DEVICE", "Unexpected error")
        assertFalse(highImpact.safeToAutoRetry)
        assertTrue(highImpact.requiresUserAssistance)
    }

    // Scenario H: Application restart -> workflow checkpoint export/restore/resume
    @Test
    fun scenarioH_workflowCheckpointResumesWithoutRepeatingCompletedSteps() = runTest {
        val s = buildStack()
        // Pauses at lock-device and saves checkpoint after steps 0 & 1.
        val paused = s.workflows.runWorkflow(
            workflowId = AutomationWorkflowEngine.TEMPLATE_EVENING_QUIET_MODE,
            authorizedChatId = "555123456",
            runId = "evening-restart",
        )
        assertEquals(AutomationRunState.AWAITING_CONFIRMATION, paused.state)
        assertEquals(2, s.executed.size)

        val savedJson = s.workflows.exportCheckpointJson()
        assertNotNull(savedJson)

        // Simulate restart with a fresh stack restoring the checkpoint JSON.
        val restarted = buildStack()
        assertNotNull(restarted.workflows.restoreCheckpointFromJson(savedJson!!))
        val resumed = restarted.workflows.resumeFromCheckpoint(
            authorizedChatId = "555123456",
            confirmedStepIds = setOf("lock-device"),
        )
        assertEquals(AutomationRunState.COMPLETED, resumed.state)
        // Only the 1 remaining confirmation step runs — steps 0 & 1 are NOT repeated!
        assertEquals(listOf("LOCK_DEVICE"), restarted.executed)
    }

    // Scenario I: Authorization -> execution prevention
    @Test
    fun scenarioI_unauthorizedGoalsAndWorkflowsDoNotExecuteDeviceActions() = runTest {
        val s = buildStack()
        val blocked = s.orchestrator.orchestrate(
            rawText = "turn on flashlight then read my sms",
            source = TaskSource.TELEGRAM,
            authorizedChatId = "555123456",
        )
        assertEquals(MonitoredTaskState.FAILED, blocked.status)
        assertTrue(s.executed.isEmpty())
    }

    // Scenario J: Concurrent requests -> duplicate prevention
    @Test
    fun scenarioJ_concurrentDuplicateWorkflowRunIdsExecuteOnce() = runTest {
        val s = buildStack()
        val results = listOf(
            async(Dispatchers.Default) {
                s.workflows.runWorkflow(AutomationWorkflowEngine.TEMPLATE_FOCUS_MODE, "555123456", runId = "dup-key")
            },
            async(Dispatchers.Default) {
                s.workflows.runWorkflow(AutomationWorkflowEngine.TEMPLATE_FOCUS_MODE, "555123456", runId = "dup-key")
            },
        ).awaitAll()

        assertEquals(1, results.count { it.state == AutomationRunState.COMPLETED })
        assertEquals(1, results.count { it.state == AutomationRunState.FAILED })
        assertEquals(3, s.executed.size)
    }
}
