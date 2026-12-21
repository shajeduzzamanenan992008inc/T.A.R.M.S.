package com.tarms.app.intelligence

import com.tarms.app.command.AndroidActionExecutor
import com.tarms.app.command.CommandAction
import com.tarms.app.command.CommandPipeline
import com.tarms.app.command.CommandStatus
import com.tarms.app.command.CommandValidator
import com.tarms.app.command.ExecutionOutcome
import com.tarms.app.command.IncomingTelegramCommand
import com.tarms.app.command.LocalNaturalLanguageCommandTranslator
import com.tarms.app.command.VolumeDirection
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.config.AppConfig
import com.tarms.app.intelligence.cloud.CloudCommandIntelligenceProvider
import com.tarms.app.intelligence.cloud.CloudCommandRequest
import com.tarms.app.intelligence.cloud.CloudProviderResult
import com.tarms.app.intelligence.lid.BanglishModelWeights
import com.tarms.app.intelligence.lid.HybridLanguageIdentifier
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5UnifiedEngineTest {

    private val translator = LocalNaturalLanguageCommandTranslator()
    private val lid = HybridLanguageIdentifier.LocalOnly
    private val fixedClock = object : TimeProvider {
        override fun nowEpochMs(): Long = 1_750_000_000_000L
    }

    @Test
    fun `handles Phase 5 Banglish command examples accurately and safely`() {
        assertEquals(CommandAction.SetWifi(true), translator.translate("wifi on koro").action)
        assertEquals(CommandAction.SetWifi(true), translator.translate("wi fi chalu koro").action)
        assertEquals(CommandAction.SetFlashlight(true), translator.translate("flashlight ta jalao").action)
        assertEquals(CommandAction.AdjustBrightness(VolumeDirection.DOWN), translator.translate("phone er brightness komao").action)
        assertEquals(CommandAction.SetBluetooth(false), translator.translate("bluetooth bondho koro").action)
        assertEquals(CommandAction.StartScreenShare, translator.translate("screen share start koro").action)
        assertEquals(CommandAction.StopScreenShare, translator.translate("screen sharing bondho koro").action)
        assertEquals(CommandAction.AdjustVolume(VolumeDirection.UP), translator.translate("volume ektu barai dao").action)
        assertEquals(CommandAction.SetAutoRotation(true), translator.translate("auto rotation on kore dao").action)

        // Generic app search with no specific app name must NOT invent an app name.
        val genericSearch = translator.translate("amar phone e app ta search koro").action
        assertTrue(
            "Expected Ambiguous, Unknown, or ListInstalledApps for generic search, got $genericSearch",
            genericSearch is CommandAction.Ambiguous ||
                genericSearch is CommandAction.Unknown ||
                genericSearch is CommandAction.ListInstalledApps,
        )
    }

    @Test
    fun `translateWithLanguage returns unified CommandUnderstandingResult metadata`() {
        val lidResult = lid.identifyLocal("flashlight ta jalao")
        val understanding = translator.translateWithLanguage("flashlight ta jalao", lidResult)

        assertEquals("flashlight ta jalao", understanding.rawText)
        assertEquals(lidResult.language, understanding.detectedLanguage)
        assertEquals(lidResult.languageTag, understanding.languageTag)
        assertEquals(lidResult.source, understanding.languageSource)
        assertEquals(lidResult.isMixedLanguage, understanding.isMixedLanguage)
        assertEquals(BanglishModelWeights.MODEL_VERSION, understanding.modelVersion)
        assertEquals(CommandAction.SetFlashlight(true), understanding.translatedCommand.action)
        assertEquals(understanding.translatedCommand.translatorEngine, understanding.parserSource)
        assertFalse(understanding.needsCloudFallback)

        // Unknown command should flag cloud fallback eligibility in the unified result.
        val unknownResult = translator.translateWithLanguage("zzqxjkwp unknown phrase", lid.identifyLocal("zzqxjkwp unknown phrase"))
        assertTrue(unknownResult.translatedCommand.action is CommandAction.Unknown)
        assertTrue(unknownResult.needsCloudFallback)
    }

    @Test
    fun `HybridLexicalSemanticScorer matches safe parameter-free schema and blocks risky or parameterized schemas`() {
        val scorer = HybridLexicalSemanticScorer()
        val schemas = listOf(
            ActionSchema(
                actionId = "CHECK_BATTERY",
                category = "DEVICE_INFO",
                description = "Check battery charge level status",
                aliases = listOf("battery health", "power status"),
            ),
            ActionSchema(
                actionId = "UNINSTALL_APP",
                category = "APPS",
                description = "Uninstall battery monitor app",
                aliases = listOf("uninstall battery"),
            ),
            ActionSchema(
                actionId = "SET_VOLUME",
                category = "AUDIO",
                description = "Set audio volume percentage",
                parameters = listOf(
                    ActionParameterSpec(
                        name = "percent",
                        type = ParameterType.INTEGER_PERCENT,
                        required = true,
                        minInt = 0,
                        maxInt = 100,
                    ),
                ),
            ),
        )

        val matched = scorer.score("battery health status", CommandLanguageHint.ENGLISH, schemas)
        assertNotNull(matched)
        assertEquals("CHECK_BATTERY", matched?.actionId)
        assertEquals("HYBRID_LEXICAL_SCORER_V1", matched?.parserSource)

        // Destructive schema must be blocked even on exact lexical match.
        val blocked = scorer.score("uninstall battery", CommandLanguageHint.ENGLISH, schemas)
        assertNull(blocked)

        // Parameterized schema must never fabricate required parameters.
        val paramBlocked = scorer.score("set audio volume percentage", CommandLanguageHint.ENGLISH, schemas)
        assertNull(paramBlocked)

        // Default OnDeviceAiCommandTranslator uses HybridLexicalSemanticScorer (not NoOp).
        val aiTranslator = OnDeviceAiCommandTranslator()
        val outcome = aiTranslator.translate(
            CommandTranslationInput(
                commandText = "ambient reading mode",
                supportedActions = listOf(
                    ActionSchema(
                        actionId = "CUSTOM_AMBIENT_MODE",
                        category = "DISPLAY",
                        description = "Enable ambient reading mode",
                        aliases = listOf("ambient reading mode"),
                    ),
                ),
            ),
        )
        assertTrue(outcome is CommandTranslationOutcome.Translated)
        assertEquals(
            "HYBRID_LEXICAL_SCORER_V1",
            (outcome as CommandTranslationOutcome.Translated).command.parserSource,
        )
    }

    @Test
    fun `AppConfig defaults do not embed BuildConfig Telegram tokens or chat IDs`() {
        val config = AppConfig()
        assertEquals("", config.telegramBotTokenSecret)
        assertEquals("", config.telegramChatIdSecret)
        assertEquals("", config.telegramAllowedChatIdsSecret)
        assertFalse(config.isTelegramSecretConfigured)
    }

    @Test
    fun `CommandPipeline gates owner auth before LID or cloud and propagates unified metadata`() = runTest {
        var cloudCalls = 0
        val spyCloud = object : CloudCommandIntelligenceProvider {
            override val providerName: String = "spy-cloud"
            override val isEnabled: Boolean = true
            override suspend fun interpret(request: CloudCommandRequest): CloudProviderResult {
                cloudCalls++
                return CloudProviderResult.NetworkUnavailable("test")
            }
        }
        val fakeExecutor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome =
                ExecutionOutcome(CommandStatus.SUCCESS, "ok")
        }
        val pipeline = CommandPipeline(
            translator = translator,
            validator = CommandValidator(SecurityValidator()),
            executor = fakeExecutor,
            securityValidator = SecurityValidator(),
            timeProvider = fixedClock,
            languageIdentifier = lid,
            contextTracker = ConversationContextTracker(fixedClock),
            cloudProvider = spyCloud,
        )

        // Unauthorized sender must NEVER reach cloud provider.
        val unauthorized = pipeline.process(
            command = IncomingTelegramCommand(
                commandId = "cmd-unauth",
                telegramUpdateId = 1L,
                senderChatId = "999999",
                text = "totally unknown gibberish zzz",
                receivedAtEpochMs = fixedClock.nowEpochMs(),
            ),
            authorizedChatId = "123456",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.CANCELLED, unauthorized.status)
        assertEquals(0, cloudCalls)

        // Ambiguous command from owner must NOT reach cloud provider.
        val ambiguous = pipeline.process(
            command = IncomingTelegramCommand(
                commandId = "cmd-ambig",
                telegramUpdateId = 2L,
                senderChatId = "123456",
                text = "wifi on and wifi off",
                receivedAtEpochMs = fixedClock.nowEpochMs(),
            ),
            authorizedChatId = "123456",
            isTelegramConnected = true,
        )
        assertEquals("AMBIGUOUS", ambiguous.actionName)
        assertEquals(0, cloudCalls)

        // Valid Banglish command succeeds offline with unified metadata and zero cloud calls.
        val ok = pipeline.process(
            command = IncomingTelegramCommand(
                commandId = "cmd-ok",
                telegramUpdateId = 3L,
                senderChatId = "123456",
                text = "flashlight ta jalao",
                receivedAtEpochMs = fixedClock.nowEpochMs(),
            ),
            authorizedChatId = "123456",
            isTelegramConnected = true,
        )
        assertEquals(CommandStatus.SUCCESS, ok.status)
        assertEquals("SET_FLASHLIGHT", ok.actionName)
        assertEquals("offline-hybrid-v4", ok.translationSource)
        assertTrue(!ok.languageTag.isNullOrBlank())
        assertEquals(0, cloudCalls)
    }
}
