package com.tarms.app.intelligence

import com.tarms.app.command.AndroidActionExecutor
import com.tarms.app.command.AutomationRunState
import com.tarms.app.command.AutomationWorkflowEngine
import com.tarms.app.command.CommandAction
import com.tarms.app.command.CommandPipeline
import com.tarms.app.command.CommandStatus
import com.tarms.app.command.CommandValidator
import com.tarms.app.command.ExecutionOutcome
import com.tarms.app.command.LocalNaturalLanguageCommandTranslator
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EvolutionEnginesTest {

    private class MutableClock(var nowMs: Long = 1_700_000_000_000L) : TimeProvider {
        override fun nowEpochMs(): Long = nowMs
    }

    @Test
    fun goalPlanningEngine_decomposesCompoundGoalInOrderWithTrace() {
        val validator = CommandValidator(SecurityValidator())
        val planner = GoalPlanningEngine(LocalNaturalLanguageCommandTranslator(), validator)

        val plan = planner.plan("turn on flashlight then set volume to 30 and check battery")

        assertTrue(plan.overallExecutable)
        assertFalse(plan.requiresUserConfirmation)
        assertEquals(3, plan.steps.size)
        assertTrue(plan.steps[0].translated.action is CommandAction.SetFlashlight)
        assertTrue(plan.steps[1].translated.action is CommandAction.SetVolume)
        assertTrue(plan.steps[2].translated.action is CommandAction.CheckBattery)
        assertNull(plan.steps[0].dependsOnStepId)
        assertEquals("step-1", plan.steps[1].dependsOnStepId)
        assertEquals("step-2", plan.steps[2].dependsOnStepId)
        assertTrue(plan.reasoningTrace.isNotEmpty())
    }

    @Test
    fun goalPlanningEngine_blocksProhibitedStepAndFlagsConfirmationOnLock() {
        val validator = CommandValidator(SecurityValidator())
        val planner = GoalPlanningEngine(LocalNaturalLanguageCommandTranslator(), validator)

        val blockedPlan = planner.plan("turn on flashlight then read my sms")
        assertFalse(blockedPlan.overallExecutable)
        assertTrue(blockedPlan.blockedReasons.isNotEmpty())
        assertTrue(blockedPlan.steps[0].isExecutable)
        assertFalse(blockedPlan.steps[1].isExecutable)

        val confirmPlan = planner.plan("turn off flashlight then lock phone")
        assertTrue(confirmPlan.overallExecutable)
        assertTrue(confirmPlan.requiresUserConfirmation)
        assertTrue(confirmPlan.steps.last().requiresConfirmation)
    }

    @Test
    fun automationWorkflowEngine_runsTemplateAndPausesOnConfirmationStep() = runTest {
        val clock = MutableClock()
        val executedActions = mutableListOf<String>()
        val executor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome {
                executedActions += action.actionName
                return ExecutionOutcome(CommandStatus.SUCCESS, "Executed ${action.actionName}")
            }
        }
        val pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(SecurityValidator()),
            executor = executor,
            securityValidator = SecurityValidator(),
            timeProvider = clock,
        )
        val engine = AutomationWorkflowEngine(pipeline, clock)

        // Focus mode runs straight through CommandPipeline.
        val focusResult = engine.runWorkflow(
            workflowId = AutomationWorkflowEngine.TEMPLATE_FOCUS_MODE,
            authorizedChatId = "555123456",
            runId = "run-focus-1",
        )
        assertEquals(AutomationRunState.COMPLETED, focusResult.state)
        assertEquals(3, focusResult.logs.size)
        assertEquals(3, executedActions.size)

        // Duplicate runId is safely rejected.
        val dupResult = engine.runWorkflow(
            workflowId = AutomationWorkflowEngine.TEMPLATE_FOCUS_MODE,
            authorizedChatId = "555123456",
            runId = "run-focus-1",
        )
        assertEquals(AutomationRunState.FAILED, dupResult.state)
        assertEquals(3, executedActions.size)

        // Evening quiet mode pauses before lock-device confirmation step.
        val pausedResult = engine.runWorkflow(
            workflowId = AutomationWorkflowEngine.TEMPLATE_EVENING_QUIET_MODE,
            authorizedChatId = "555123456",
            runId = "run-evening-1",
        )
        assertEquals(AutomationRunState.AWAITING_CONFIRMATION, pausedResult.state)
        assertEquals("lock-device", pausedResult.pendingConfirmationStep?.id)
        assertEquals(5, executedActions.size)

        // Resuming with explicit confirmation executes all steps.
        val confirmedResult = engine.runWorkflow(
            workflowId = AutomationWorkflowEngine.TEMPLATE_EVENING_QUIET_MODE,
            authorizedChatId = "555123456",
            runId = "run-evening-2",
            confirmedStepIds = setOf("lock-device"),
        )
        assertEquals(AutomationRunState.COMPLETED, confirmedResult.state)
        assertEquals(8, executedActions.size)

        // Disabled workflow refuses to run.
        assertTrue(engine.setWorkflowEnabled(AutomationWorkflowEngine.TEMPLATE_FOCUS_MODE, false))
        val disabledResult = engine.runWorkflow(
            workflowId = AutomationWorkflowEngine.TEMPLATE_FOCUS_MODE,
            authorizedChatId = "555123456",
            runId = "run-focus-disabled",
        )
        assertEquals(AutomationRunState.FAILED, disabledResult.state)
    }

    @Test
    fun conversationContextTracker_supportsBoundedTtlHistoryAndDisableToggle() {
        val clock = MutableClock()
        val tracker = ConversationContextTracker(clock)

        repeat(15) { i ->
            tracker.recordAction(CommandAction.SetVolume(i * 5))
            clock.nowMs += 1_000L
        }

        val bounded = tracker.snapshotHistory()
        assertEquals(ConversationContextTracker.MAX_HISTORY_ENTRIES, bounded.size)
        assertEquals(CommandAction.SetVolume(70), bounded.last().action)

        // Disabling clears immediately and blocks future tracking.
        tracker.setMemoryEnabled(false)
        assertFalse(tracker.isMemoryEnabled)
        assertTrue(tracker.snapshotHistory().isEmpty())
        assertNull(tracker.snapshotLastAction())

        tracker.recordAction(CommandAction.SetBrightness(40))
        assertTrue(tracker.snapshotHistory().isEmpty())

        // Re-enabling works and respects TTL expiration.
        tracker.setMemoryEnabled(true)
        tracker.recordAction(CommandAction.SetBrightness(40))
        assertNotNull(tracker.snapshotLastAction())
        clock.nowMs += ConversationContextTracker.DEFAULT_CONTEXT_TTL_MS + 1_000L
        assertTrue(tracker.snapshotHistory().isEmpty())
        assertNull(tracker.snapshotLastAction())
    }
}
