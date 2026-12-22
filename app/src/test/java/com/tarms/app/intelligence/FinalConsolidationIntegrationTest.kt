package com.tarms.app.intelligence

import com.tarms.app.command.AndroidActionExecutor
import com.tarms.app.command.AutomationRunState
import com.tarms.app.command.AutomationWorkflowEngine
import com.tarms.app.command.CommandAction
import com.tarms.app.command.CommandPipeline
import com.tarms.app.command.CommandStatus
import com.tarms.app.command.CommandValidationResult
import com.tarms.app.command.CommandValidator
import com.tarms.app.command.ExecutionOutcome
import com.tarms.app.command.FailureCategory
import com.tarms.app.command.FailureRecoveryEngine
import com.tarms.app.command.IncomingTelegramCommand
import com.tarms.app.command.LocalNaturalLanguageCommandTranslator
import com.tarms.app.command.MonitoredTaskState
import com.tarms.app.command.OutcomeCodes
import com.tarms.app.command.TaskMonitoringHub
import com.tarms.app.command.TaskSource
import com.tarms.app.command.TranslatedCommand
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.cloud.CloudCommandIntelligenceProvider
import com.tarms.app.intelligence.cloud.CloudCommandRequest
import com.tarms.app.intelligence.cloud.CloudIntelligenceConfig
import com.tarms.app.intelligence.cloud.CloudProviderResult
import com.tarms.app.intelligence.cloud.OkHttpCloudIntelligenceProvider
import com.tarms.app.intelligence.lid.HybridLanguageIdentifier
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Final Consolidation End-to-End Integration Suite covering all 20 required verification scenarios.
 */
class FinalConsolidationIntegrationTest {

    private class FakeClock(var nowMs: Long = 1_750_000_000_000L) : TimeProvider {
        override fun nowEpochMs(): Long = nowMs
    }

    private data class Stack(
        val clock: FakeClock,
        val security: SecurityValidator,
        val validator: CommandValidator,
        val translator: LocalNaturalLanguageCommandTranslator,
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
        cloudProvider: CloudCommandIntelligenceProvider? = null,
        onExecute: suspend (CommandAction) -> ExecutionOutcome = { action ->
            ExecutionOutcome(CommandStatus.SUCCESS, "VERIFIED:${action.actionName}")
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
        val pipeline = if (cloudProvider != null) {
            CommandPipeline(
                translator = translator,
                validator = validator,
                executor = executor,
                securityValidator = security,
                timeProvider = clock,
                languageIdentifier = HybridLanguageIdentifier.LocalOnly,
                contextTracker = tracker,
                cloudProvider = cloudProvider,
            )
        } else {
            CommandPipeline(
                translator = translator,
                validator = validator,
                executor = executor,
                securityValidator = security,
                timeProvider = clock,
            )
        }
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
        return Stack(clock, security, validator, translator, planner, tracker, recovery, monitor, pipeline, workflows, orchestrator, executed)
    }

    // 1. Manual command -> Unified Pipeline
    @Test
    fun s01_manualCommandFlowsThroughUnifiedPipeline() = runTest {
        val s = buildStack()
        val result = s.orchestrator.orchestrate("turn on flashlight", TaskSource.MANUAL, "owner-1")
        assertEquals(MonitoredTaskState.COMPLETED, result.status)
        assertEquals(listOf("SET_FLASHLIGHT"), s.executed)
    }

    // 2. Voice -> Unified Pipeline
    @Test
    fun s02_voiceCommandFlowsThroughUnifiedPipeline() = runTest {
        val s = buildStack()
        val result = s.orchestrator.orchestrate("check battery", TaskSource.VOICE, "owner-1")
        assertEquals(MonitoredTaskState.COMPLETED, result.status)
        assertEquals(listOf("CHECK_BATTERY"), s.executed)
        assertTrue(result.voiceAnnouncement.contains("Completed 1 of 1"))
    }

    // 3. Telegram -> Unified Pipeline
    @Test
    fun s03_telegramCommandFlowsThroughUnifiedPipeline() = runTest {
        val s = buildStack()
        val result = s.orchestrator.orchestrate("set volume to 40", TaskSource.TELEGRAM, "555123456")
        assertEquals(MonitoredTaskState.COMPLETED, result.status)
        assertEquals(listOf("SET_VOLUME"), s.executed)
        assertTrue(s.monitor.formatTelegramStatusSummary().contains("Done: 1"))
    }

    // 4. Unified Pipeline -> GoalPlanningEngine
    @Test
    fun s04_unifiedOrchestratorUsesGoalPlanningEngineForMultiStepDecomposition() = runTest {
        val s = buildStack()
        val plan = s.orchestrator.previewPlan("turn on flashlight then check battery then check storage")
        assertEquals(3, plan.steps.size)
        assertTrue(plan.overallExecutable)
        val result = s.orchestrator.orchestrate("turn on flashlight then check battery then check storage", TaskSource.GOAL_PLAN, "owner-1")
        assertEquals(MonitoredTaskState.COMPLETED, result.status)
        assertEquals(3, result.plan.computeProgress().completedSteps)
    }

    // 5. GoalPlanningEngine -> AutomationWorkflowEngine
    @Test
    fun s05_goalTemplatesCoexistWithAutomationWorkflowEngine() = runTest {
        val s = buildStack()
        val wfIds = s.workflows.workflows.value.map { it.id }.toSet()
        assertEquals(5, wfIds.size)
        val res = s.workflows.runWorkflow(AutomationWorkflowEngine.TEMPLATE_FOCUS_MODE, "owner-1", runId = "wf-focus-1")
        assertEquals(AutomationRunState.COMPLETED, res.state)
        assertEquals(3, s.executed.size)
    }

    // 6. Automation -> Android Action Executor
    @Test
    fun s06_automationExecutesThroughSingleAndroidActionExecutor() = runTest {
        val s = buildStack()
        val res = s.workflows.runWorkflow(AutomationWorkflowEngine.TEMPLATE_COMMUTE_READY, "owner-1", runId = "wf-commute-1")
        assertEquals(AutomationRunState.COMPLETED, res.state)
        assertTrue(s.executed.isNotEmpty())
        assertTrue(s.monitor.snapshot.value.completedCount >= 1)
    }

    // 7. Context -> Follow-up command
    @Test
    fun s07_contextTrackerResolvesFollowUpWithinSession() {
        val s = buildStack()
        s.tracker.recordAction(CommandAction.SetFlashlight(true), sessionId = "sess-a")
        val resolved = s.tracker.resolveFollowUp(
            "turn it off",
            TranslatedCommand(CommandAction.Unknown("turn it off"), 0.1f),
            sessionId = "sess-a",
        )
        assertNotNull(resolved)
        assertEquals(CommandAction.SetFlashlight(false), resolved?.action)
    }

    // 8. Context TTL expiration
    @Test
    fun s08_contextExpiresCleanlyAfterTtl() {
        val s = buildStack()
        s.tracker.recordAction(CommandAction.SetFlashlight(true), sessionId = "sess-ttl")
        assertNotNull(s.tracker.snapshotLastAction("sess-ttl"))
        s.clock.nowMs += s.tracker.contextTtlMs + 1_000L
        assertNull(s.tracker.snapshotLastAction("sess-ttl"))
        assertTrue(s.tracker.snapshotHistory("sess-ttl").isEmpty())
    }

    // 9. Workflow pause and resume
    @Test
    fun s09_workflowPausesAtConfirmationAndResumes() = runTest {
        val s = buildStack()
        val paused = s.workflows.runWorkflow(AutomationWorkflowEngine.TEMPLATE_EVENING_QUIET_MODE, "owner-1", runId = "wf-eq-1")
        assertEquals(AutomationRunState.AWAITING_CONFIRMATION, paused.state)
        val countBeforeResume = s.executed.size
        val resumed = s.workflows.resumeFromCheckpoint("owner-1", confirmedStepIds = setOf("lock-device"))
        assertEquals(AutomationRunState.COMPLETED, resumed.state)
        assertEquals(countBeforeResume + 1, s.executed.size)
    }

    // 10. Workflow restart recovery
    @Test
    fun s10_workflowCheckpointSurvivesRestartWithoutRepeatingSteps() = runTest {
        val s = buildStack()
        s.workflows.runWorkflow(AutomationWorkflowEngine.TEMPLATE_EVENING_QUIET_MODE, "owner-1", runId = "wf-restart-1")
        val json = s.workflows.exportCheckpointJson()
        assertNotNull(json)

        val fresh = buildStack()
        assertNotNull(fresh.workflows.restoreCheckpointFromJson(json!!))
        val resumed = fresh.workflows.resumeFromCheckpoint("owner-1", confirmedStepIds = setOf("lock-device"))
        assertEquals(AutomationRunState.COMPLETED, resumed.state)
        assertEquals(listOf("LOCK_DEVICE"), fresh.executed)
    }

    // 11. Failure recovery
    @Test
    fun s11_failureRecoveryClassifiesAndPreventsBlindHighImpactRetries() = runTest {
        val s = buildStack { action ->
            if (action.actionName == "LOCK_DEVICE") {
                ExecutionOutcome(CommandStatus.FAILED, "Device admin error")
            } else {
                ExecutionOutcome(CommandStatus.SUCCESS, "OK")
            }
        }
        val net = s.recovery.classify(CommandStatus.FAILED, "OPEN_URL", "Network unreachable", OutcomeCodes.NETWORK_ERROR)
        assertEquals(FailureCategory.NETWORK_UNAVAILABLE, net.category)
        assertTrue(net.safeToAutoRetry)

        val lockFail = s.recovery.classify(CommandStatus.FAILED, "LOCK_DEVICE", "Device admin error")
        assertFalse(lockFail.safeToAutoRetry)
        assertTrue(lockFail.requiresUserAssistance)

        val res = s.orchestrator.orchestrate("turn on flashlight then lock phone", TaskSource.MANUAL, "owner-1", confirmedStepIds = setOf("step-2"))
        assertEquals(MonitoredTaskState.FAILED, res.status)
        assertTrue(s.recovery.recoveryHistory.value.isNotEmpty())
    }

    // 12. Duplicate execution prevention
    @Test
    fun s12_duplicateCommandIdIsBlockedFromReexecuting() = runTest {
        val s = buildStack()
        val first = s.pipeline.process(
            IncomingTelegramCommand("dup-cmd-1", 101L, "owner-1", "turn on flashlight", s.clock.nowMs),
            authorizedChatId = "owner-1",
            isTelegramConnected = true,
        )
        val second = s.pipeline.process(
            IncomingTelegramCommand("dup-cmd-1", 102L, "owner-1", "turn on flashlight", s.clock.nowMs),
            authorizedChatId = "owner-1",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, first.status)
        assertEquals(CommandStatus.CANCELLED, second.status)
        assertEquals("DUPLICATE", second.actionName)
        assertEquals(1, s.executed.size)
    }

    // 13. Telegram callback authorization (constant-time owner check)
    @Test
    fun s13_ownerCheckRejectsMismatchedOrDisconnectedCallbackSender() {
        val s = buildStack()
        val wrongSender = s.validator.authorizeSender(
            IncomingTelegramCommand("cb-1", 201L, "999999", "lock phone", s.clock.nowMs),
            authorizedChatId = "555123456",
            isTelegramConnected = true,
        )
        assertTrue(wrongSender is CommandValidationResult.Unauthorized)
        val disconnected = s.validator.authorizeSender(
            IncomingTelegramCommand("cb-2", 202L, "555123456", "lock phone", s.clock.nowMs),
            authorizedChatId = "555123456",
            isTelegramConnected = false,
        )
        assertTrue(disconnected is CommandValidationResult.Unauthorized)
    }

    // 14. Telegram sender authorization (strictly blocks before translation/execution)
    @Test
    fun s14_unauthorizedTelegramSenderNeverTriggersExecutor() = runTest {
        val s = buildStack()
        val rec = s.pipeline.process(
            IncomingTelegramCommand("unauth-1", 301L, "attacker-chat", "turn on flashlight", s.clock.nowMs),
            authorizedChatId = "555123456",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.CANCELLED, rec.status)
        assertEquals("UNAUTHORIZED", rec.actionName)
        assertTrue(s.executed.isEmpty())
    }

    // 15. Concurrent command execution (atomic in-flight reservation prevents race!)
    @Test
    fun s15_concurrentIdenticalCommandIdsExecuteExactlyOnce() = runTest {
        val s = buildStack { action ->
            delay(50)
            ExecutionOutcome(CommandStatus.SUCCESS, "OK:${action.actionName}")
        }
        val cmd = IncomingTelegramCommand("race-cmd-1", 401L, "owner-1", "turn on flashlight", s.clock.nowMs)
        val results = listOf(
            async(Dispatchers.Default) { s.pipeline.process(cmd, "owner-1", true) },
            async(Dispatchers.Default) { s.pipeline.process(cmd, "owner-1", true) },
        ).awaitAll()

        assertEquals(1, results.count { it.status == CommandStatus.SUCCESS })
        assertEquals(1, results.count { it.status == CommandStatus.CANCELLED && it.actionName == "DUPLICATE" })
        assertEquals(1, s.executed.size)
    }

    // 16. Multilingual interpretation (English, Bangla, Banglish, mixed)
    @Test
    fun s16_multilingualCommandsTranslateReliably() {
        val s = buildStack()
        val en = s.translator.translate("turn on flashlight")
        val bn = s.translator.translate("ব্যাটারি চেক করো")
        val banglish = s.translator.translate("flashlight on koro")
        val mixed = s.translator.translate("battery status check koro")

        assertEquals("SET_FLASHLIGHT", en.action.actionName)
        assertEquals("CHECK_BATTERY", bn.action.actionName)
        assertEquals("SET_FLASHLIGHT", banglish.action.actionName)
        assertEquals("CHECK_BATTERY", mixed.action.actionName)
    }

    // 17. Offline execution
    @Test
    fun s17_offlineDeterministicPipelineExecutesWithoutCloud() = runTest {
        val s = buildStack()
        val rec = s.pipeline.process(
            IncomingTelegramCommand("off-1", 501L, "owner-1", "check storage", s.clock.nowMs),
            authorizedChatId = "owner-1",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, rec.status)
        assertTrue(rec.translationSource?.startsWith("offline-") == true)
    }

    // 18. Online provider fallback (rejects plaintext HTTP & safely falls back on timeout)
    @Test
    fun s18_cloudProviderEnforcesHttpsAndFallsBackSafelyOnTimeout() = runTest {
        val sInsecure = buildStack()
        val insecureProvider = OkHttpCloudIntelligenceProvider(
            config = CloudIntelligenceConfig(
                enabled = true,
                endpointUrl = "http://insecure.example/interpret",
                apiKey = "test-placeholder-key",
                providerName = "test",
            ),
            baseClient = OkHttpClient(),
            json = Json { ignoreUnknownKeys = true },
            securityValidator = sInsecure.security,
            timeProvider = sInsecure.clock,
        )
        val insecureResult = insecureProvider.interpret(CloudCommandRequest("xyz", "en"))
        assertTrue(insecureResult is CloudProviderResult.InsecureEndpoint)

        val timingOutProvider = object : CloudCommandIntelligenceProvider {
            override val isEnabled: Boolean = true
            override val providerName: String = "mock-timeout"
            override suspend fun interpret(request: CloudCommandRequest): CloudProviderResult =
                CloudProviderResult.Timeout("Simulated timeout")
        }
        val sFallback = buildStack(cloudProvider = timingOutProvider)
        val rec = sFallback.pipeline.process(
            IncomingTelegramCommand("cloud-fb-1", 601L, "owner-1", "flurbulate widgets", sFallback.clock.nowMs),
            authorizedChatId = "owner-1",
            isTelegramConnected = true,
        )
        assertTrue(rec.translationSource?.startsWith("offline-fallback-after-cloud-Timeout") == true)
    }

    // 19. Task cancellation
    @Test
    fun s19_goalCancellationMarksPendingStepsCancelled() {
        val s = buildStack()
        val plan = s.planner.plan("turn on flashlight then check battery then check storage")
        val cancelled = s.planner.cancelAllPending(plan)
        assertTrue(cancelled.steps.all { it.executionStatus == GoalTaskStatus.CANCELLED })
    }

    // 20. Execution result verification
    @Test
    fun s20_executionOutcomeIsReportedHonestlyWithoutFakingSuccess() = runTest {
        val s = buildStack { _ ->
            ExecutionOutcome(CommandStatus.WAITING_FOR_PERMISSION, "Permission required in Settings")
        }
        val rec = s.pipeline.process(
            IncomingTelegramCommand("verify-1", 701L, "owner-1", "set brightness to 60", s.clock.nowMs),
            authorizedChatId = "owner-1",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, rec.status)
        assertTrue(rec.resultMessage.contains("Permission required"))
    }
}
