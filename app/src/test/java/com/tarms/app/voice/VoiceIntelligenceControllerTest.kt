package com.tarms.app.voice

import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.CommandTranslationInput
import com.tarms.app.intelligence.CommandTranslationOutcome
import com.tarms.app.intelligence.HybridLexicalSemanticScorer
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceIntelligenceControllerTest {

    private class FakeTimeProvider(var nowMs: Long = 10_000L) : TimeProvider {
        override fun nowEpochMs(): Long = nowMs
    }

    private class FakeSpeechEngine(var available: Boolean = true) : SpeechRecognitionEngine {
        private val _events = MutableSharedFlow<SpeechRecognitionEvent>(extraBufferCapacity = 32)
        override val events: SharedFlow<SpeechRecognitionEvent> = _events.asSharedFlow()

        var startCalls = 0
        var stopCalls = 0
        var cancelCalls = 0
        var destroyCalls = 0
        var lastLanguageTag: String? = null
        var lastPreferOffline: Boolean? = null

        override fun isAvailable(): Boolean = available

        override fun startListening(languageTag: String?, preferOffline: Boolean): Boolean {
            if (!available) return false
            startCalls++
            lastLanguageTag = languageTag
            lastPreferOffline = preferOffline
            return true
        }

        override fun stopListening() {
            stopCalls++
        }

        override fun cancel() {
            cancelCalls++
        }

        override fun destroy() {
            destroyCalls++
        }

        suspend fun emit(event: SpeechRecognitionEvent) {
            _events.emit(event)
        }
    }

    private class FakeTtsEngine : TextToSpeechEngine {
        private val _events = MutableSharedFlow<TtsEvent>(extraBufferCapacity = 24)
        override val events: SharedFlow<TtsEvent> = _events.asSharedFlow()

        private val _capabilities = MutableStateFlow(TtsCapabilities())
        override val capabilities: StateFlow<TtsCapabilities> = _capabilities.asStateFlow()

        var initCalls = 0
        var stopCalls = 0
        var shutdownCalls = 0
        var spokenMessages = mutableListOf<String>()
        var lastSpokenLanguage: String? = null
        var lastSpeechRate: Float? = null
        var lastPitch: Float? = null
        var acceptSpeak = true

        override fun ensureInitialized() {
            initCalls++
        }

        override fun speak(
            text: String,
            languageTag: String?,
            speechRate: Float,
            pitch: Float,
            interrupt: Boolean,
        ): Boolean {
            if (!acceptSpeak) return false
            spokenMessages.add(text)
            lastSpokenLanguage = languageTag
            lastSpeechRate = speechRate
            lastPitch = pitch
            return true
        }

        override fun stop() {
            stopCalls++
        }

        override fun shutdown() {
            shutdownCalls++
        }

        fun setCapabilities(caps: TtsCapabilities) {
            _capabilities.value = caps
            _events.tryEmit(TtsEvent.CapabilitiesUpdated(caps))
        }

        suspend fun emit(event: TtsEvent) {
            _events.emit(event)
        }
    }

    private fun createController(
        speech: FakeSpeechEngine = FakeSpeechEngine(),
        tts: FakeTtsEngine = FakeTtsEngine(),
        time: FakeTimeProvider = FakeTimeProvider(),
    ) = Triple(VoiceIntelligenceController(speech, tts, time), speech, tts)

    @Test
    fun `permission denied blocks listening and sets PERMISSION_REQUIRED`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, _) = createController()
        controller.attachHost(backgroundScope) { _, _ -> }
        controller.updateMicPermission(false)

        val started = controller.startListeningSession()

        assertFalse(started)
        assertEquals(0, speech.startCalls)
        assertEquals(VoiceSessionState.PERMISSION_REQUIRED, controller.state.value.sessionState)
        assertNotNull(controller.state.value.errorMessage)
    }

    @Test
    fun `permission revoked mid-session cancels active recognition`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, _) = createController()
        controller.attachHost(backgroundScope) { _, _ -> }
        controller.updateMicPermission(true)
        assertTrue(controller.startListeningSession())

        controller.updateMicPermission(false)

        assertTrue(speech.cancelCalls >= 1)
        assertEquals(VoiceSessionState.PERMISSION_REQUIRED, controller.state.value.sessionState)
        assertEquals(SpeechErrorCode.INSUFFICIENT_PERMISSIONS.displayMessage, controller.state.value.errorMessage)
    }

    @Test
    fun `recognizer unavailable sets UNAVAILABLE and never starts mic`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, _) = createController(speech = FakeSpeechEngine(available = false))
        controller.attachHost(backgroundScope) { _, _ -> }
        controller.updateMicPermission(true)

        val started = controller.startListeningSession()

        assertFalse(started)
        assertEquals(0, speech.startCalls)
        assertEquals(VoiceSessionState.UNAVAILABLE, controller.state.value.sessionState)
    }

    @Test
    fun `partial and final transcription update state and route through shared callback`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, _) = createController()
        val routed = mutableListOf<Pair<String, CommandLanguageHint>>()
        controller.attachHost(backgroundScope) { text, hint ->
            routed.add(text to hint)
        }
        controller.updateMicPermission(true)
        controller.setLanguage(VoiceLanguageOption.BANGLISH)
        assertTrue(controller.startListeningSession())
        assertEquals("en-IN", speech.lastLanguageTag)

        speech.emit(SpeechRecognitionEvent.PartialResult("um volume"))
        advanceUntilIdle()
        assertEquals("volume", controller.state.value.partialTranscript)
        assertEquals(VoiceSessionState.LISTENING, controller.state.value.sessionState)

        speech.emit(SpeechRecognitionEvent.FinalResult("um volume 50% koro", 0.91f))
        advanceUntilIdle()

        assertEquals(1, routed.size)
        assertEquals("volume 50% koro", routed[0].first)
        assertEquals(CommandLanguageHint.BANGLISH, routed[0].second)
        assertEquals("volume 50% koro", controller.state.value.finalTranscript)
        assertEquals(0.91f, controller.state.value.confidence)
        assertEquals(VoiceSessionState.PROCESSING, controller.state.value.sessionState)
    }

    @Test
    fun `empty transcription is ignored and never dispatched`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, _) = createController()
        var dispatched = false
        controller.attachHost(backgroundScope) { _, _ -> dispatched = true }
        controller.updateMicPermission(true)
        controller.startListeningSession()

        speech.emit(SpeechRecognitionEvent.FinalResult("   um   ", null))
        advanceUntilIdle()

        assertFalse(dispatched)
        assertEquals(VoiceSessionState.ERROR, controller.state.value.sessionState)
    }

    @Test
    fun `duplicate rapid transcription is deduplicated`() = runTest(UnconfinedTestDispatcher()) {
        val time = FakeTimeProvider(5_000L)
        val (controller, speech, _) = createController(time = time)
        var dispatchCount = 0
        controller.attachHost(backgroundScope) { _, _ -> dispatchCount++ }
        controller.updateMicPermission(true)
        controller.startListeningSession()

        speech.emit(SpeechRecognitionEvent.FinalResult("Volume 50% koro", 0.9f))
        advanceUntilIdle()
        time.nowMs = 6_000L
        speech.emit(SpeechRecognitionEvent.FinalResult("volume 50% koro", 0.88f))
        advanceUntilIdle()

        assertEquals(1, dispatchCount)

        // Outside dedup window it is allowed again.
        time.nowMs = 9_000L
        speech.emit(SpeechRecognitionEvent.FinalResult("volume 50% koro", 0.88f))
        advanceUntilIdle()
        assertEquals(2, dispatchCount)
    }

    @Test
    fun `speech error retry limit stops retries and keeps error state`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, _) = createController()
        controller.attachHost(backgroundScope) { _, _ -> }
        controller.updateMicPermission(true)
        controller.startListeningSession()

        speech.emit(SpeechRecognitionEvent.Error(SpeechErrorCode.NETWORK_ERROR))
        advanceUntilIdle()
        assertEquals(VoiceSessionState.ERROR, controller.state.value.sessionState)

        assertTrue(controller.retrySession())
        assertEquals(1, controller.state.value.retryCount)
        assertTrue(controller.retrySession())
        assertEquals(2, controller.state.value.retryCount)
        assertFalse(controller.retrySession())
        assertEquals(VoiceSessionState.ERROR, controller.state.value.sessionState)
    }

    @Test
    fun `user cancel and host pause stop mic and TTS safely`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, tts) = createController()
        controller.attachHost(backgroundScope) { _, _ -> }
        controller.updateMicPermission(true)
        controller.startListeningSession()

        controller.cancelSession()
        assertEquals(VoiceSessionState.IDLE, controller.state.value.sessionState)
        assertTrue(speech.cancelCalls >= 1)
        assertTrue(tts.stopCalls >= 1)

        controller.startListeningSession()
        controller.onHostPause()
        assertEquals(VoiceSessionState.IDLE, controller.state.value.sessionState)

        controller.detachHost(destroyEngines = true)
        assertEquals(1, speech.destroyCalls)
        assertEquals(1, tts.shutdownCalls)
    }

    @Test
    fun `TTS only speaks success when status is SUCCESS and reports honest failures`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, tts) = createController()
        tts.setCapabilities(
            TtsCapabilities(
                initialized = true,
                banglaAvailable = true,
                englishAvailable = true,
                availableLanguages = listOf("bn", "en"),
            ),
        )
        controller.attachHost(backgroundScope) { _, _ -> }
        controller.updateMicPermission(true)
        controller.setSpeechRate(1.2f)
        controller.setPitch(0.95f)

        // SUCCESS
        controller.startListeningSession()
        speech.emit(SpeechRecognitionEvent.FinalResult("Volume 50%", 0.9f))
        advanceUntilIdle()
        controller.onCommandExecutionResult(
            ActionExecutionResult(
                commandId = "c1",
                actionId = "SET_VOLUME",
                status = ActionExecutionStatus.SUCCESS,
                summary = "Media volume set to 50%.",
                executedAtEpochMs = 1L,
            ),
        )
        assertEquals("Media volume set to 50%.", tts.spokenMessages.last())
        assertEquals(1.2f, tts.lastSpeechRate)
        assertEquals(0.95f, tts.lastPitch)

        // NEEDS_USER_ACTION must NOT claim success
        controller.startListeningSession()
        speech.emit(SpeechRecognitionEvent.FinalResult("Lock phone", 0.95f))
        advanceUntilIdle()
        controller.onCommandExecutionResult(
            ActionExecutionResult(
                commandId = "c2",
                actionId = "LOCK_DEVICE",
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = "Confirmation required.",
                userActionHint = "Approve on device screen.",
                executedAtEpochMs = 2L,
            ),
        )
        assertTrue(tts.spokenMessages.last().startsWith("Action requires your confirmation or permission."))

        // FAILED must NOT claim success
        controller.startListeningSession()
        speech.emit(SpeechRecognitionEvent.FinalResult("Turn on bluetooth", 0.9f))
        advanceUntilIdle()
        controller.onCommandExecutionResult(
            ActionExecutionResult(
                commandId = "c3",
                actionId = "TOGGLE_BLUETOOTH",
                status = ActionExecutionStatus.FAILED,
                summary = "Permission denied.",
                executedAtEpochMs = 3L,
            ),
        )
        assertTrue(tts.spokenMessages.last().startsWith("Action failed."))
    }

    @Test
    fun `missing Bangla TTS voice and TTS init failure fall back cleanly`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, tts) = createController()
        tts.setCapabilities(
            TtsCapabilities(
                initialized = true,
                banglaAvailable = false,
                englishAvailable = true,
                availableLanguages = listOf("en"),
            ),
        )
        controller.attachHost(backgroundScope) { _, _ -> }
        controller.updateMicPermission(true)
        controller.setLanguage(VoiceLanguageOption.BANGLA)
        controller.startListeningSession()

        speech.emit(SpeechRecognitionEvent.FinalResult("ভলিউম ৫০% করো", 0.85f))
        advanceUntilIdle()
        controller.onCommandExecutionResult(
            ActionExecutionResult(
                commandId = "bn1",
                actionId = "SET_VOLUME",
                status = ActionExecutionStatus.SUCCESS,
                summary = "ভলিউম ৫০% করা হয়েছে।",
                executedAtEpochMs = 1L,
            ),
        )

        assertTrue(tts.spokenMessages.isEmpty())
        assertTrue(controller.state.value.statusNote.contains("Bangla TTS voice pack"))

        // TTS init failure
        tts.setCapabilities(TtsCapabilities(initialized = false, initFailed = true))
        advanceUntilIdle()
        controller.startListeningSession()
        speech.emit(SpeechRecognitionEvent.FinalResult("Check battery", 0.9f))
        advanceUntilIdle()
        controller.onCommandExecutionResult(
            ActionExecutionResult(
                commandId = "en1",
                actionId = "BATTERY_STATUS",
                status = ActionExecutionStatus.SUCCESS,
                summary = "Battery at 80%.",
                executedAtEpochMs = 2L,
            ),
        )
        assertTrue(tts.spokenMessages.isEmpty())
        assertTrue(controller.state.value.statusNote.contains("TTS unavailable"))
    }

    @Test
    fun `continuous conversation mode resumes after TTS Done and stops on Cancel`() = runTest(UnconfinedTestDispatcher()) {
        val (controller, speech, tts) = createController()
        tts.setCapabilities(
            TtsCapabilities(initialized = true, banglaAvailable = true, englishAvailable = true),
        )
        controller.attachHost(backgroundScope) { _, _ -> }
        controller.updateMicPermission(true)
        controller.setContinuousModeEnabled(true)

        assertTrue(controller.startListeningSession())
        assertEquals(1, speech.startCalls)

        speech.emit(SpeechRecognitionEvent.FinalResult("Check battery", 0.92f))
        advanceUntilIdle()
        controller.onCommandExecutionResult(
            ActionExecutionResult(
                commandId = "cont1",
                actionId = "BATTERY_STATUS",
                status = ActionExecutionStatus.SUCCESS,
                summary = "Battery is 78%.",
                executedAtEpochMs = 1L,
            ),
        )
        tts.emit(TtsEvent.Done("utt_1"))
        advanceUntilIdle()
        assertEquals(2, speech.startCalls)
        assertEquals(VoiceSessionState.LISTENING, controller.state.value.sessionState)

        controller.cancelSession()
        tts.emit(TtsEvent.Done("utt_2"))
        advanceUntilIdle()
        assertEquals(2, speech.startCalls)
        assertNull(controller.state.value.errorMessage)
    }

    @Test
    fun `multilingual voice transcripts translate identically via existing OnDeviceAiCommandTranslator`() = runTest(UnconfinedTestDispatcher()) {
        val time = FakeTimeProvider(10_000L)
        val (controller, speech, _) = createController(time = time)
        val translator = OnDeviceAiCommandTranslator(HybridLexicalSemanticScorer())
        val schemas = AndroidActionRegistry().allSchemas()
        val routed = mutableListOf<Pair<String, CommandLanguageHint>>()

        controller.attachHost(backgroundScope) { text, hint -> routed.add(text to hint) }
        controller.updateMicPermission(true)

        val samples = listOf(
            Triple(VoiceLanguageOption.ENGLISH, "Volume 50%", "SET_VOLUME"),
            Triple(VoiceLanguageOption.BANGLISH, "Brightness 80% koro", "SET_BRIGHTNESS"),
            Triple(VoiceLanguageOption.BANGLA, "ভলিউম ৫০% করো", "SET_VOLUME"),
        )
        samples.forEachIndexed { idx, (langOpt, transcript, expectedAction) ->
            time.nowMs += 5_000L
            controller.setLanguage(langOpt)
            controller.startListeningSession()
            speech.emit(SpeechRecognitionEvent.FinalResult(transcript, 0.9f))
            advanceUntilIdle()
            val (routedText, routedHint) = routed[idx]
            val parsed = translator.translate(
                CommandTranslationInput(
                    commandText = routedText,
                    supportedActions = schemas,
                    languageHint = routedHint,
                ),
            )
            assertTrue("Expected Translated outcome for '$routedText' but got $parsed", parsed is CommandTranslationOutcome.Translated)
            assertEquals(expectedAction, (parsed as CommandTranslationOutcome.Translated).command.actionId)
        }
    }

    @Test
    fun `voice model invariants, parameter clamping, retry reset, bn-BD TTS routing, and dispatch skip work cleanly`() =
        runTest(UnconfinedTestDispatcher()) {
            // Every SpeechErrorCode must carry a non-empty user-facing message.
            SpeechErrorCode.entries.forEach { code ->
                assertTrue("Blank message for $code", code.displayMessage.isNotBlank())
            }
            // Every VoiceLanguageOption must carry an honest non-empty offline note.
            VoiceLanguageOption.entries.forEach { opt ->
                assertTrue("Blank label for $opt", opt.displayLabel.isNotBlank())
                assertTrue("Blank offline note for $opt", opt.offlineNote.isNotBlank())
            }

            val time = FakeTimeProvider(20_000L)
            val (controller, speech, tts) = createController(time = time)
            tts.setCapabilities(
                TtsCapabilities(initialized = true, banglaAvailable = true, englishAvailable = true),
            )
            controller.attachHost(backgroundScope) { _, _ -> }
            controller.updateMicPermission(true)

            // Rate and pitch clamping bounds.
            controller.setSpeechRate(9.0f)
            assertEquals(VoiceUiState.MAX_SPEECH_RATE, controller.state.value.speechRate)
            controller.setSpeechRate(0.1f)
            assertEquals(VoiceUiState.MIN_SPEECH_RATE, controller.state.value.speechRate)
            controller.setPitch(5.0f)
            assertEquals(VoiceUiState.MAX_PITCH, controller.state.value.pitch)
            controller.setPitch(0.1f)
            assertEquals(VoiceUiState.MIN_PITCH, controller.state.value.pitch)

            // retryCount resets after a valid final transcript.
            controller.startListeningSession()
            speech.emit(SpeechRecognitionEvent.Error(SpeechErrorCode.NETWORK_ERROR))
            assertTrue(controller.retrySession())
            assertEquals(1, controller.state.value.retryCount)
            speech.emit(SpeechRecognitionEvent.FinalResult("ভলিউম ২০% করো", 0.9f))
            assertEquals(0, controller.state.value.retryCount)

            // Bangla script summary forces bn-BD language tag for TTS.
            controller.onCommandExecutionResult(
                ActionExecutionResult(
                    commandId = "bn_tts",
                    actionId = "SET_VOLUME",
                    status = ActionExecutionStatus.SUCCESS,
                    summary = "ভলিউম ২০% করা হয়েছে।",
                    executedAtEpochMs = time.nowMs,
                ),
            )
            assertEquals("bn-BD", tts.lastSpokenLanguage)

            // onCommandDispatchSkipped resets PROCESSING back to IDLE without speaking.
            val beforeCount = tts.spokenMessages.size
            time.nowMs += 5_000L
            controller.startListeningSession()
            speech.emit(SpeechRecognitionEvent.FinalResult("Battery status", 0.9f))
            assertEquals(VoiceSessionState.PROCESSING, controller.state.value.sessionState)
            controller.onCommandDispatchSkipped("Busy")
            assertEquals(VoiceSessionState.IDLE, controller.state.value.sessionState)
            assertEquals("Busy", controller.state.value.statusNote)
            assertEquals(beforeCount, tts.spokenMessages.size)
        }
}
