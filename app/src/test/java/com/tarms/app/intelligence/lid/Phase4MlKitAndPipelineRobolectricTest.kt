package com.tarms.app.intelligence.lid

import com.tarms.app.command.AndroidActionExecutor
import com.tarms.app.command.CommandAction
import com.tarms.app.command.CommandPipeline
import com.tarms.app.command.CommandStatus
import com.tarms.app.command.CommandValidator
import com.tarms.app.command.ExecutionOutcome
import com.tarms.app.command.IncomingTelegramCommand
import com.tarms.app.command.LocalNaturalLanguageCommandTranslator
import com.tarms.app.command.OutcomeCodes
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.CommandIntentSchema
import com.tarms.app.intelligence.ConversationContextTracker
import com.tarms.app.intelligence.cloud.CloudCommandIntelligenceProvider
import com.tarms.app.intelligence.cloud.CloudCommandRequest
import com.tarms.app.intelligence.cloud.CloudProviderResult
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase4MlKitAndPipelineRobolectricTest {

    private val clock = object : TimeProvider {
        var now = 1_750_000_000_000L
        override fun nowEpochMs(): Long = now
    }

    @Test
    fun `MlKitLanguageIdentifier degrades safely without crashing when native libs are absent in Robolectric`() = runTest {
        val mlKit = MlKitLanguageIdentifier()
        val result = mlKit.identify("مرحبا كيف حالك")
        // On Robolectric without device native .so, ML Kit returns null cleanly and never throws.
        assertTrue(result == null || result.languageTag.isNotBlank())
        assertTrue(mlKit.initStatus in setOf(MlKitInitStatus.READY, MlKitInitStatus.UNAVAILABLE, MlKitInitStatus.UNINITIALIZED))
        mlKit.close()
    }

    @Test
    fun `pipeline rejects unauthorized sender strictly before LID, translator, or cloud fallback`() = runTest {
        var cloudCalls = 0
        var executorCalls = 0
        val spyCloud = object : CloudCommandIntelligenceProvider {
            override val isEnabled: Boolean = true
            override val providerName: String = "spy"
            override suspend fun interpret(request: CloudCommandRequest): CloudProviderResult {
                cloudCalls++
                return CloudProviderResult.Disabled
            }
        }
        val spyExecutor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome {
                executorCalls++
                return ExecutionOutcome(CommandStatus.SUCCESS, "ok", outcomeCode = OutcomeCodes.SUCCESS)
            }
        }

        val pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(SecurityValidator()),
            executor = spyExecutor,
            securityValidator = SecurityValidator(),
            timeProvider = clock,
            languageIdentifier = HybridLanguageIdentifier.LocalOnly,
            contextTracker = ConversationContextTracker(clock),
            cloudProvider = spyCloud,
        )

        val record = pipeline.process(
            command = IncomingTelegramCommand(
                commandId = "cmd-unauth-1",
                telegramUpdateId = 1001L,
                senderChatId = "999999",
                text = "some ambiguous phrase",
                receivedAtEpochMs = clock.now,
            ),
            authorizedChatId = "123456",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.CANCELLED, record.status)
        assertEquals("UNAUTHORIZED", record.actionName)
        assertEquals(0, cloudCalls)
        assertEquals(0, executorCalls)
    }

    @Test
    fun `pipeline executes authorized end-to-end flow with context, cloud fallback, and disconnect confirmation metadata`() = runTest {
        val executed = mutableListOf<CommandAction>()
        var cloudCalls = 0

        val fakeBatteryCloud = object : CloudCommandIntelligenceProvider {
            override val isEnabled: Boolean = true
            override val providerName: String = "fake-cloud"
            override suspend fun interpret(request: CloudCommandRequest): CloudProviderResult {
                cloudCalls++
                val accepted = CommandIntentSchema.validateAndConvert(
                    intentRaw = "BATTERY_STATUS",
                    parameters = buildJsonObject { put("unused", "safe") },
                    languageTag = request.detectedLanguageTag,
                    confidence = 0.90f,
                    requestedConfirmation = false,
                )
                return when (accepted) {
                    is CommandIntentSchema.SchemaValidationResult.Accepted -> CloudProviderResult.Success(accepted.command)
                    is CommandIntentSchema.SchemaValidationResult.Rejected -> CloudProviderResult.InvalidSchema(accepted.reason)
                }
            }
        }

        val fakeExecutor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome {
                executed += action
                return if (action == CommandAction.Disconnect) {
                    ExecutionOutcome(
                        status = CommandStatus.WAITING_FOR_PERMISSION,
                        message = "Confirm disconnect in app.",
                        requiresUserInteraction = true,
                        outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
                    )
                } else {
                    ExecutionOutcome(CommandStatus.SUCCESS, "Executed ${action.actionName}", outcomeCode = OutcomeCodes.SUCCESS)
                }
            }
        }

        val contextTracker = ConversationContextTracker(clock)
        val pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(SecurityValidator()),
            executor = fakeExecutor,
            securityValidator = SecurityValidator(),
            timeProvider = clock,
            languageIdentifier = HybridLanguageIdentifier.LocalOnly,
            contextTracker = contextTracker,
            cloudProvider = fakeBatteryCloud,
        )

        // 1. Confident offline command skips cloud completely
        val r1 = pipeline.process(
            command = IncomingTelegramCommand("c1", 1L, "123456", "voluem 50 koro", clock.now),
            authorizedChatId = "123456",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, r1.status)
        assertEquals("SET_VOLUME", r1.actionName)
        assertEquals("offline-hybrid-v4", r1.translationSource)
        assertEquals(0, cloudCalls)

        // 2. Contextual follow-up resolves offline via ConversationContextTracker (still 0 cloud calls)
        val r2 = pipeline.process(
            command = IncomingTelegramCommand("c2", 2L, "123456", "aro komao", clock.now + 5_000L),
            authorizedChatId = "123456",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, r2.status)
        assertEquals("ADJUST_VOLUME", r2.actionName)
        assertEquals("offline-context-v4", r2.translationSource)
        assertEquals(0, cloudCalls)

        // 3. Unrecognized phrase triggers optional cloud fallback & executes validated intent
        val r3 = pipeline.process(
            command = IncomingTelegramCommand("c3", 3L, "123456", "juice remaining?", clock.now + 6_000L),
            authorizedChatId = "123456",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, r3.status)
        assertEquals("CHECK_BATTERY", r3.actionName)
        assertEquals("cloud-fake-cloud", r3.translationSource)
        assertEquals(1, cloudCalls)

        // 4. Disconnect requires explicit confirmation and clears context
        val r4 = pipeline.process(
            command = IncomingTelegramCommand("c4", 4L, "123456", "disconnect bot", clock.now + 7_000L),
            authorizedChatId = "123456",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, r4.status)
        assertTrue(r4.requiresConfirmation)
        assertEquals(OutcomeCodes.OWNER_ACTION_REQUIRED, r4.outcomeCode)
        assertEquals(null, contextTracker.snapshotLastAction())
    }
}
