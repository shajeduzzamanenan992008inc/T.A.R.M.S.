package com.tarms.app.voice

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.control.controllers.AccessibilityController
import com.tarms.app.control.controllers.AppManagementController
import com.tarms.app.control.controllers.AuthorizedFileEntry
import com.tarms.app.control.controllers.DiagnosticsActionController
import com.tarms.app.control.controllers.FileManagementController
import com.tarms.app.control.controllers.PendingSafUiAction
import com.tarms.app.control.controllers.ScreenSessionController
import com.tarms.app.control.controllers.SystemSettingsController
import com.tarms.app.control.dispatch.AndroidActionDispatcher
import com.tarms.app.control.dispatch.NaturalLanguageCommandEnvelope
import com.tarms.app.control.ledger.CommandExecutionLedger
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.validation.CommandValidator
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.HybridLexicalSemanticScorer
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_BATTERY_STATUS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BRIGHTNESS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_VOLUME
import com.tarms.app.intelligence.StructuredCommand
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.lang.reflect.Proxy

/**
 * End-to-end multilingual integration test verifying that SpeechRecognizer transcriptions
 * flow through the EXACT shared TARMS command pipeline:
 * Voice -> VoiceIntelligenceController -> AndroidActionDispatcher
 * -> OnDeviceAiCommandTranslator -> CommandValidator -> Controller -> Ledger -> Truthful TTS.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VoiceMultilingualPipelineRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var app: Application
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var dispatcher: AndroidActionDispatcher
    private lateinit var ledger: CommandExecutionLedger
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val clock = object : TimeProvider {
        var nowMs: Long = 1_760_000_000_000L
        override fun nowEpochMs(): Long = nowMs
    }

    private var lastVolumeSet: Int? = null
    private var lastBrightnessSet: Int? = null
    private var lockExecuted = false

    private class FakeVault(var creds: TelegramCredentials? = null) : TelegramCredentialVault {
        override fun save(credentials: TelegramCredentials) { creds = credentials }
        override fun load(): TelegramCredentials? = creds
        override fun hasCredentials(): Boolean = creds != null
        override fun clear() { creds = null }
    }

    private class FakeSpeechEngine : SpeechRecognitionEngine {
        private val _events = MutableSharedFlow<SpeechRecognitionEvent>(extraBufferCapacity = 32)
        override val events: SharedFlow<SpeechRecognitionEvent> = _events.asSharedFlow()
        override fun isAvailable(): Boolean = true
        override fun startListening(languageTag: String?, preferOffline: Boolean): Boolean = true
        override fun stopListening() = Unit
        override fun cancel() = Unit
        override fun destroy() = Unit
        suspend fun emit(event: SpeechRecognitionEvent) = _events.emit(event)
    }

    private class FakeTtsEngine : TextToSpeechEngine {
        private val _events = MutableSharedFlow<TtsEvent>(extraBufferCapacity = 24)
        override val events: SharedFlow<TtsEvent> = _events.asSharedFlow()
        private val _caps = MutableStateFlow(
            TtsCapabilities(
                initialized = true,
                banglaAvailable = true,
                englishAvailable = true,
                availableLanguages = listOf("bn", "en"),
            ),
        )
        override val capabilities: StateFlow<TtsCapabilities> = _caps.asStateFlow()
        val spoken = mutableListOf<Pair<String, String?>>()
        override fun ensureInitialized() = Unit
        override fun speak(text: String, languageTag: String?, speechRate: Float, pitch: Float, interrupt: Boolean): Boolean {
            spoken.add(text to languageTag)
            return true
        }
        override fun stop() = Unit
        override fun shutdown() = Unit
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        lastVolumeSet = null
        lastBrightnessSet = null
        lockExecuted = false

        val prefsStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "voice_prefs.preferences_pb") },
        )
        val ledgerStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "voice_ledger.preferences_pb") },
        )
        prefs = TarmsPreferencesDataSource(prefsStore, json)
        runBlocking {
            prefs.saveConsent(
                ConsentRecord(
                    isAccepted = true,
                    acceptedAtEpochMs = clock.nowEpochMs(),
                ),
            )
        }
        ledger = CommandExecutionLedger(ledgerStore, json)
        val registry = AndroidActionRegistry()
        val translator = OnDeviceAiCommandTranslator(HybridLexicalSemanticScorer())
        val validator = CommandValidator(registry, ledger, prefs, FakeVault())

        val systemController = object : SystemSettingsController {
            override fun currentVolumePercent(): Int = lastVolumeSet ?: 50
            override fun currentBrightnessPercent(): Int = lastBrightnessSet ?: 50
            override fun hasBluetoothConnectPermission(): Boolean = true
            override fun canWriteSystemSettings(): Boolean = true
            override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult =
                when (command.actionId) {
                    ACTION_SET_VOLUME -> {
                        val pct = command.parameters["level_percent"]?.toIntOrNull() ?: 50
                        lastVolumeSet = pct
                        ok(commandId, command.actionId, "Media volume set to $pct%.")
                    }
                    ACTION_SET_BRIGHTNESS -> {
                        val pct = command.parameters["level_percent"]?.toIntOrNull() ?: 50
                        lastBrightnessSet = pct
                        ok(commandId, command.actionId, "Screen brightness set to $pct%.")
                    }
                    else -> ok(commandId, command.actionId, "Handled ${command.actionId}.")
                }
        }

        val fileController = object : FileManagementController {
            override val authorizedFilesFlow: StateFlow<List<AuthorizedFileEntry>> = MutableStateFlow(emptyList())
            override val pendingUiAction: StateFlow<PendingSafUiAction?> = MutableStateFlow(null)
            override fun clearPendingUiAction() = Unit
            override suspend fun registerUserSelectedUri(uri: Uri): AppResult<AuthorizedFileEntry> =
                AppResult.Failure("NA", "NA")
            override suspend fun removeAuthorizedUri(uriString: String) = Unit
            override suspend fun clearAllAuthorizedUris() = Unit
            override suspend fun createZipFromAuthorizedFiles(outputUri: Uri): AppResult<String> =
                AppResult.Failure("NA", "NA")
            override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult =
                ok(commandId, command.actionId, "File action ${command.actionId}.")
        }

        val screenController = object : ScreenSessionController {
            override val pendingScreenSharePrompt: StateFlow<Boolean> = MutableStateFlow(false)
            override fun clearPendingPrompt() = Unit
            override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
                lockExecuted = true
                return ok(commandId, command.actionId, "Device locked.")
            }
        }

        val appController = noOpProxy<AppManagementController>()
        val accessibilityController = noOpProxy<AccessibilityController>()
        val diagnosticsController = object : DiagnosticsActionController {
            override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult =
                when (command.actionId) {
                    ACTION_GET_BATTERY_STATUS -> ok(commandId, command.actionId, "Battery is 84% (Discharging).")
                    else -> ok(commandId, command.actionId, "Diagnostics ${command.actionId} OK.")
                }
        }

        dispatcher = AndroidActionDispatcher(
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
            temporalController = noOpProxy<com.tarms.app.temporal.TemporalActionController>(),
            temporalContext = com.tarms.app.temporal.TemporalConversationContext(),
            auditLogRepository = DefaultAuditLogRepository(prefs, clock),
            securityValidator = SecurityValidator(),
            timeProvider = clock,
        )
    }

    @Test
    fun `English, Bangla, and Banglish voice transcripts flow through shared dispatcher, ledger, and truthful TTS`() =
        runTest(UnconfinedTestDispatcher()) {
            val speech = FakeSpeechEngine()
            val tts = FakeTtsEngine()
            val controller = VoiceIntelligenceController(speech, tts, clock)
            val results = mutableListOf<ActionExecutionResult>()

            controller.attachHost(backgroundScope) { transcript, hint ->
                dispatchThroughPipeline(transcript, hint, controller, results)
            }
            controller.updateMicPermission(true)

            // 1) English command
            controller.setLanguage(VoiceLanguageOption.ENGLISH)
            controller.startListeningSession()
            speech.emit(SpeechRecognitionEvent.FinalResult("Volume 65%", 0.94f))
            assertEquals(65, lastVolumeSet)
            assertEquals(ActionExecutionStatus.SUCCESS, results.last().status)
            assertEquals("Media volume set to 65%.", tts.spoken.last().first)

            // 2) Banglish command with filler prefix
            clock.nowMs += 5_000L
            controller.setLanguage(VoiceLanguageOption.BANGLISH)
            controller.startListeningSession()
            speech.emit(SpeechRecognitionEvent.FinalResult("um Brightness 80% koro", 0.89f))
            assertEquals(80, lastBrightnessSet)
            assertEquals(ActionExecutionStatus.SUCCESS, results.last().status)
            assertEquals("Screen brightness set to 80%.", tts.spoken.last().first)

            // 3) Bangla script command
            clock.nowMs += 5_000L
            controller.setLanguage(VoiceLanguageOption.BANGLA)
            controller.startListeningSession()
            speech.emit(SpeechRecognitionEvent.FinalResult("ভলিউম ৩০% করো", 0.91f))
            assertEquals(30, lastVolumeSet)
            assertEquals(ActionExecutionStatus.SUCCESS, results.last().status)

            // 4) Bangla battery check
            clock.nowMs += 5_000L
            controller.startListeningSession()
            speech.emit(SpeechRecognitionEvent.FinalResult("ব্যাটারি স্ট্যাটাস দেখাও", 0.90f))
            assertEquals(ActionExecutionStatus.SUCCESS, results.last().status)
            assertEquals("Battery is 84% (Discharging).", tts.spoken.last().first)

            // Verify every executed voice command was audited in the shared ledger.
            val entries = ledger.entriesFlow.first()
            assertEquals(4, entries.size)
            assertTrue(entries.all { it.origin == CommandOrigin.IN_APP_OWNER_CONSOLE })
        }

    @Test
    fun `sensitive voice command hits owner confirmation gate and TTS does not announce success`() =
        runTest(UnconfinedTestDispatcher()) {
            val speech = FakeSpeechEngine()
            val tts = FakeTtsEngine()
            val controller = VoiceIntelligenceController(speech, tts, clock)
            val results = mutableListOf<ActionExecutionResult>()

            controller.attachHost(backgroundScope) { transcript, hint ->
                dispatchThroughPipeline(transcript, hint, controller, results)
            }
            controller.updateMicPermission(true)
            controller.setLanguage(VoiceLanguageOption.BANGLISH)
            controller.startListeningSession()

            speech.emit(SpeechRecognitionEvent.FinalResult("Phone lock koro", 0.96f))

            assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, results.single().status)
            assertEquals(1, dispatcher.pendingOwnerApprovals.value.size)
            assertFalse("Sensitive LOCK_DEVICE must not execute without owner confirmation", lockExecuted)
            assertTrue(
                "TTS must warn about required confirmation instead of claiming success",
                tts.spoken.single().first.startsWith("Action requires your confirmation or permission."),
            )
        }

    @Test
    fun `unsupported voice command is rejected honestly and TTS never announces success`() =
        runTest(UnconfinedTestDispatcher()) {
            val speech = FakeSpeechEngine()
            val tts = FakeTtsEngine()
            val controller = VoiceIntelligenceController(speech, tts, clock)
            val results = mutableListOf<ActionExecutionResult>()

            controller.attachHost(backgroundScope) { transcript, hint ->
                dispatchThroughPipeline(transcript, hint, controller, results)
            }
            controller.updateMicPermission(true)
            controller.setLanguage(VoiceLanguageOption.ENGLISH)
            controller.startListeningSession()

            speech.emit(SpeechRecognitionEvent.FinalResult("hack bank server now", 0.77f))

            val outcome = results.single()
            assertTrue(
                outcome.status == ActionExecutionStatus.REJECTED ||
                    outcome.status == ActionExecutionStatus.UNSUPPORTED ||
                    outcome.status == ActionExecutionStatus.NEEDS_USER_ACTION,
            )
            assertFalse(
                "Unsupported/rejected command must not be announced as completed",
                tts.spoken.single().first.contains("completed", ignoreCase = true),
            )
        }

    @Test
    fun `voice command fails closed with OWNER_CONSENT_REQUIRED when consent is revoked`() =
        runTest(UnconfinedTestDispatcher()) {
            runBlocking {
                prefs.saveConsent(ConsentRecord(isAccepted = false, acceptedAtEpochMs = null))
            }
            val speech = FakeSpeechEngine()
            val tts = FakeTtsEngine()
            val controller = VoiceIntelligenceController(speech, tts, clock)
            val results = mutableListOf<ActionExecutionResult>()

            controller.attachHost(backgroundScope) { transcript, hint ->
                dispatchThroughPipeline(transcript, hint, controller, results)
            }
            controller.updateMicPermission(true)
            controller.startListeningSession()
            speech.emit(SpeechRecognitionEvent.FinalResult("Volume 50%", 0.95f))

            val outcome = results.single()
            assertEquals(ActionExecutionStatus.REJECTED, outcome.status)
            assertEquals("OWNER_CONSENT_REQUIRED", outcome.errorCode)
            assertEquals(null, lastVolumeSet)
            assertTrue(tts.spoken.single().first.startsWith("Command rejected."))
        }

    private fun dispatchThroughPipeline(
        transcript: String,
        hint: CommandLanguageHint,
        controller: VoiceIntelligenceController,
        results: MutableList<ActionExecutionResult>,
    ) {
        val res = runBlocking {
            dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "voice_${clock.nowEpochMs()}_${results.size}",
                    rawText = transcript,
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                    ownerConfirmed = false,
                    languageHint = hint,
                ),
            )
        }
        results.add(res)
        controller.onCommandExecutionResult(res)
    }

    private fun ok(commandId: String, actionId: String, summary: String) = ActionExecutionResult(
        commandId = commandId,
        actionId = actionId,
        status = ActionExecutionStatus.SUCCESS,
        summary = summary,
        executedAtEpochMs = clock.nowEpochMs(),
    )

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified T : Any> noOpProxy(): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java),
    ) { _, method, _ ->
        when (method.returnType) {
            Boolean::class.javaPrimitiveType -> false
            Int::class.javaPrimitiveType -> 0
            Long::class.javaPrimitiveType -> 0L
            Intent::class.java -> Intent()
            else -> null
        }
    } as T
}
