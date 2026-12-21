package com.tarms.app.voice

import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.CommandLanguageHint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates explicit user-initiated voice sessions across [SpeechRecognitionEngine]
 * and [TextToSpeechEngine], routing finalized transcriptions into the exact existing
 * TARMS natural-language command pipeline.
 */
@Singleton
class VoiceIntelligenceController @Inject constructor(
    private val speechEngine: SpeechRecognitionEngine,
    private val ttsEngine: TextToSpeechEngine,
    private val timeProvider: TimeProvider,
) {
    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var hostScope: CoroutineScope? = null
    private var speechEventsJob: Job? = null
    private var ttsEventsJob: Job? = null
    private var ttsCapsJob: Job? = null

    private var onTranscriptReady: ((String, CommandLanguageHint) -> Unit)? = null
    private var continuousSessionActive: Boolean = false
    private var awaitingCommandResult: Boolean = false
    private var lastSubmittedNormalizedTranscript: String = ""
    private var lastSubmittedAtMs: Long = 0L

    fun attachHost(
        scope: CoroutineScope,
        onTranscript: (String, CommandLanguageHint) -> Unit,
    ) {
        detachHost(destroyEngines = false)
        hostScope = scope
        onTranscriptReady = onTranscript
        refreshAvailability()

        speechEventsJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            speechEngine.events.collect { event -> handleSpeechEvent(event) }
        }
        ttsEventsJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            ttsEngine.events.collect { event -> handleTtsEvent(event) }
        }
        ttsCapsJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            ttsEngine.capabilities.collect { caps ->
                _state.update { it.copy(ttsCapabilities = caps) }
            }
        }
    }

    fun detachHost(destroyEngines: Boolean = true) {
        continuousSessionActive = false
        awaitingCommandResult = false
        speechEngine.cancel()
        ttsEngine.stop()
        speechEventsJob?.cancel()
        ttsEventsJob?.cancel()
        ttsCapsJob?.cancel()
        speechEventsJob = null
        ttsEventsJob = null
        ttsCapsJob = null
        hostScope = null
        onTranscriptReady = null
        if (destroyEngines) {
            speechEngine.destroy()
            ttsEngine.shutdown()
        }
    }

    fun refreshAvailability() {
        val available = speechEngine.isAvailable()
        _state.update { current ->
            val nextSessionState = when {
                !available -> VoiceSessionState.UNAVAILABLE
                !current.micPermissionGranted && current.sessionState == VoiceSessionState.LISTENING ->
                    VoiceSessionState.PERMISSION_REQUIRED
                current.sessionState == VoiceSessionState.UNAVAILABLE && available ->
                    VoiceSessionState.IDLE
                else -> current.sessionState
            }
            val nextNote = when {
                !available -> "Speech recognition service is unavailable on this device. Use text input below."
                !current.micPermissionGranted -> "Microphone permission needed before starting voice input."
                else -> current.selectedLanguage.offlineNote
            }
            current.copy(
                recognizerAvailable = available,
                sessionState = nextSessionState,
                statusNote = if (current.sessionState == VoiceSessionState.LISTENING) current.statusNote else nextNote,
            )
        }
    }

    fun updateMicPermission(granted: Boolean) {
        val available = speechEngine.isAvailable()
        _state.update { current ->
            val revokedMidSession = !granted && (
                current.sessionState == VoiceSessionState.LISTENING || continuousSessionActive
                )
            if (revokedMidSession) {
                continuousSessionActive = false
                speechEngine.cancel()
            }
            current.copy(
                micPermissionGranted = granted,
                recognizerAvailable = available,
                sessionState = when {
                    !available -> VoiceSessionState.UNAVAILABLE
                    !granted -> VoiceSessionState.PERMISSION_REQUIRED
                    current.sessionState == VoiceSessionState.PERMISSION_REQUIRED -> VoiceSessionState.IDLE
                    else -> current.sessionState
                },
                errorMessage = if (revokedMidSession) {
                    SpeechErrorCode.INSUFFICIENT_PERMISSIONS.displayMessage
                } else {
                    if (granted && current.errorMessage == SpeechErrorCode.INSUFFICIENT_PERMISSIONS.displayMessage) {
                        null
                    } else {
                        current.errorMessage
                    }
                },
                statusNote = when {
                    !available -> "Speech recognition service is unavailable on this device. Use text input below."
                    !granted -> "Microphone permission denied or revoked. Voice input is disabled; text commands still work."
                    else -> current.selectedLanguage.offlineNote
                },
            )
        }
    }

    fun setLanguage(option: VoiceLanguageOption) {
        _state.update { current ->
            current.copy(
                selectedLanguage = option,
                statusNote = option.offlineNote,
                errorMessage = null,
            )
        }
    }

    fun setSpeechRate(rate: Float) {
        _state.update {
            it.copy(speechRate = rate.coerceIn(VoiceUiState.MIN_SPEECH_RATE, VoiceUiState.MAX_SPEECH_RATE))
        }
    }

    fun setPitch(pitch: Float) {
        _state.update {
            it.copy(pitch = pitch.coerceIn(VoiceUiState.MIN_PITCH, VoiceUiState.MAX_PITCH))
        }
    }

    fun setSpeakResponsesEnabled(enabled: Boolean) {
        if (!enabled) {
            ttsEngine.stop()
        } else {
            ttsEngine.ensureInitialized()
        }
        _state.update {
            it.copy(
                speakResponsesEnabled = enabled,
                sessionState = if (!enabled && it.sessionState == VoiceSessionState.SPEAKING) {
                    VoiceSessionState.IDLE
                } else {
                    it.sessionState
                },
                statusNote = if (enabled) {
                    "Spoken responses enabled. Only verified action outcomes are announced."
                } else {
                    "Spoken responses muted. Results appear visually on screen."
                },
            )
        }
    }

    fun setContinuousModeEnabled(enabled: Boolean) {
        if (!enabled) {
            continuousSessionActive = false
        }
        _state.update {
            it.copy(
                continuousModeEnabled = enabled,
                mode = if (enabled) VoiceMode.CONTINUOUS else VoiceMode.PUSH_TO_TALK,
                statusNote = if (enabled) {
                    "Continuous mode armed. Tap Speak to start; pauses or Cancel stop listening immediately."
                } else {
                    "Push-to-talk mode active. Tap Speak for each command."
                },
            )
        }
    }

    fun setPreferOfflineRecognition(preferOffline: Boolean) {
        _state.update {
            it.copy(
                preferOfflineRecognition = preferOffline,
                statusNote = if (preferOffline) {
                    "Offline recognition preferred where device packs exist. Bangla/Banglish offline support varies by device."
                } else {
                    it.selectedLanguage.offlineNote
                },
            )
        }
    }

    fun startListeningSession(): Boolean {
        val current = _state.value
        val available = speechEngine.isAvailable()
        if (!available) {
            continuousSessionActive = false
            _state.update {
                it.copy(
                    recognizerAvailable = false,
                    sessionState = VoiceSessionState.UNAVAILABLE,
                    errorMessage = SpeechErrorCode.UNAVAILABLE.displayMessage,
                    statusNote = "Use the text command console below as fallback.",
                )
            }
            return false
        }
        if (!current.micPermissionGranted) {
            continuousSessionActive = false
            _state.update {
                it.copy(
                    sessionState = VoiceSessionState.PERMISSION_REQUIRED,
                    errorMessage = SpeechErrorCode.INSUFFICIENT_PERMISSIONS.displayMessage,
                    statusNote = "Grant microphone permission to start a visible voice session.",
                )
            }
            return false
        }

        // User interruption: stop any ongoing TTS before opening the mic.
        ttsEngine.stop()
        if (current.speakResponsesEnabled && !current.ttsCapabilities.initialized && !current.ttsCapabilities.initFailed) {
            ttsEngine.ensureInitialized()
        }

        continuousSessionActive = current.continuousModeEnabled
        val started = speechEngine.startListening(
            languageTag = current.selectedLanguage.bcp47Tag,
            preferOffline = current.preferOfflineRecognition,
        )
        if (!started) {
            continuousSessionActive = false
            _state.update {
                it.copy(
                    recognizerAvailable = false,
                    sessionState = VoiceSessionState.UNAVAILABLE,
                    errorMessage = SpeechErrorCode.UNAVAILABLE.displayMessage,
                    statusNote = "Speech recognizer unavailable. Use text input below.",
                )
            }
            return false
        }

        _state.update {
            it.copy(
                recognizerAvailable = true,
                sessionState = VoiceSessionState.LISTENING,
                partialTranscript = "",
                finalTranscript = "",
                confidence = null,
                errorMessage = null,
                rmsLevel = 0f,
                statusNote = if (it.continuousModeEnabled) {
                    "Listening (continuous session)… Speak a command or tap Cancel."
                } else {
                    "Listening… Speak your command in English, বাংলা, or Banglish."
                },
            )
        }
        return true
    }

    fun stopListeningSession() {
        continuousSessionActive = false
        speechEngine.stopListening()
        _state.update { current ->
            if (current.sessionState == VoiceSessionState.LISTENING) {
                current.copy(
                    sessionState = VoiceSessionState.PROCESSING,
                    rmsLevel = 0f,
                    statusNote = "Finalizing speech transcription…",
                )
            } else {
                current
            }
        }
    }

    fun cancelSession() {
        continuousSessionActive = false
        awaitingCommandResult = false
        speechEngine.cancel()
        ttsEngine.stop()
        _state.update {
            it.copy(
                sessionState = if (!it.recognizerAvailable) {
                    VoiceSessionState.UNAVAILABLE
                } else if (!it.micPermissionGranted) {
                    VoiceSessionState.PERMISSION_REQUIRED
                } else {
                    VoiceSessionState.IDLE
                },
                partialTranscript = "",
                rmsLevel = 0f,
                errorMessage = null,
                retryCount = 0,
                statusNote = "Voice session cancelled.",
            )
        }
    }

    fun retrySession(): Boolean {
        val current = _state.value
        if (current.retryCount >= current.maxRetries) {
            _state.update {
                it.copy(
                    sessionState = VoiceSessionState.ERROR,
                    errorMessage = "Retry limit reached (${it.maxRetries}). Use text command input below or tap Speak to start fresh.",
                )
            }
            return false
        }
        _state.update { it.copy(retryCount = it.retryCount + 1) }
        return startListeningSession()
    }

    fun stopSpeaking() {
        continuousSessionActive = false
        ttsEngine.stop()
        _state.update { current ->
            if (current.sessionState == VoiceSessionState.SPEAKING) {
                current.copy(
                    sessionState = VoiceSessionState.IDLE,
                    statusNote = "Speech output stopped.",
                )
            } else {
                current
            }
        }
    }

    fun onHostPause() {
        // Never keep microphone open when screen/activity goes to background.
        continuousSessionActive = false
        speechEngine.cancel()
        ttsEngine.stop()
        _state.update { current ->
            if (current.sessionState == VoiceSessionState.LISTENING ||
                current.sessionState == VoiceSessionState.SPEAKING
            ) {
                current.copy(
                    sessionState = VoiceSessionState.IDLE,
                    rmsLevel = 0f,
                    partialTranscript = "",
                    statusNote = "Voice session paused safely while app is inactive.",
                )
            } else {
                current
            }
        }
    }

    /**
     * Truthfully announces the actual verified [ActionExecutionResult].
     * Never announces success unless [ActionExecutionResult.status] is [ActionExecutionStatus.SUCCESS].
     */
    fun onCommandExecutionResult(result: ActionExecutionResult) {
        if (!awaitingCommandResult) return
        awaitingCommandResult = false
        val spokenText = buildTruthfulSpokenResponse(result)
        val current = _state.value
        val shouldSpeak = current.speakResponsesEnabled && spokenText.isNotBlank()

        val containsBangla = spokenText.any { it in '\u0980'..'\u09FF' }
        val ttsCaps = current.ttsCapabilities
        val missingBanglaVoice = shouldSpeak && containsBangla && ttsCaps.initialized && !ttsCaps.banglaAvailable
        val ttsUnavailable = shouldSpeak && ttsCaps.initFailed

        if (!shouldSpeak || missingBanglaVoice || ttsUnavailable) {
            val note = when {
                ttsUnavailable -> "TTS unavailable. Result shown visually: ${result.status.name}."
                missingBanglaVoice -> "Bangla TTS voice pack is not installed; response shown visually instead."
                else -> "Command result: ${result.status.name}."
            }
            _state.update {
                it.copy(
                    sessionState = VoiceSessionState.IDLE,
                    lastSpokenText = if (!shouldSpeak) it.lastSpokenText else "",
                    statusNote = note,
                )
            }
            if (continuousSessionActive && current.continuousModeEnabled) {
                startListeningSession()
            }
            return
        }

        _state.update {
            it.copy(
                sessionState = VoiceSessionState.SPEAKING,
                lastSpokenText = spokenText,
                statusNote = "Speaking verified result (${result.status.name})…",
            )
        }
        val languageTag = if (containsBangla) "bn-BD" else current.selectedLanguage.bcp47Tag
        val queued = ttsEngine.speak(
            text = spokenText,
            languageTag = languageTag,
            speechRate = current.speechRate,
            pitch = current.pitch,
            interrupt = true,
        )
        if (!queued) {
            _state.update {
                it.copy(
                    sessionState = VoiceSessionState.IDLE,
                    statusNote = "Could not speak response. Result shown visually.",
                )
            }
        }
    }

    fun onCommandDispatchSkipped(reason: String = "Another command is currently running. Wait a moment and retry.") {
        awaitingCommandResult = false
        _state.update {
            it.copy(
                sessionState = VoiceSessionState.IDLE,
                statusNote = reason,
            )
        }
    }

    private fun handleSpeechEvent(event: SpeechRecognitionEvent) {
        when (event) {
            SpeechRecognitionEvent.Ready -> {
                _state.update {
                    it.copy(
                        sessionState = VoiceSessionState.LISTENING,
                        statusNote = "Listening… Speak now.",
                    )
                }
            }
            is SpeechRecognitionEvent.RmsChanged -> {
                _state.update { it.copy(rmsLevel = event.rmsDb.coerceIn(0f, 12f)) }
            }
            is SpeechRecognitionEvent.PartialResult -> {
                val cleaned = normalizeTranscript(event.text)
                if (cleaned.isNotEmpty()) {
                    _state.update {
                        it.copy(
                            partialTranscript = cleaned,
                            sessionState = VoiceSessionState.LISTENING,
                        )
                    }
                }
            }
            is SpeechRecognitionEvent.FinalResult -> {
                handleFinalTranscript(event.text, event.confidence)
            }
            is SpeechRecognitionEvent.Error -> {
                handleSpeechError(event)
            }
            SpeechRecognitionEvent.Ended -> {
                _state.update { current ->
                    if (current.sessionState == VoiceSessionState.LISTENING && !awaitingCommandResult) {
                        current.copy(
                            rmsLevel = 0f,
                            sessionState = VoiceSessionState.IDLE,
                        )
                    } else {
                        current.copy(rmsLevel = 0f)
                    }
                }
            }
        }
    }

    private fun handleFinalTranscript(rawText: String, confidence: Float?) {
        val cleaned = normalizeTranscript(rawText)
        if (cleaned.isEmpty()) {
            _state.update {
                it.copy(
                    sessionState = VoiceSessionState.ERROR,
                    rmsLevel = 0f,
                    partialTranscript = "",
                    errorMessage = "Empty speech transcription ignored. Speak again or type your command below.",
                )
            }
            return
        }

        val now = timeProvider.nowEpochMs()
        val dedupKey = cleaned.lowercase()
        if (dedupKey == lastSubmittedNormalizedTranscript &&
            (now - lastSubmittedAtMs) in 0L..DUPLICATE_TRANSCRIPT_WINDOW_MS
        ) {
            _state.update {
                it.copy(
                    sessionState = VoiceSessionState.IDLE,
                    rmsLevel = 0f,
                    statusNote = "Duplicate transcription ignored.",
                )
            }
            return
        }

        lastSubmittedNormalizedTranscript = dedupKey
        lastSubmittedAtMs = now
        awaitingCommandResult = true

        val currentLang = _state.value.selectedLanguage
        _state.update {
            it.copy(
                sessionState = VoiceSessionState.PROCESSING,
                partialTranscript = "",
                finalTranscript = cleaned,
                confidence = confidence,
                rmsLevel = 0f,
                retryCount = 0,
                errorMessage = null,
                statusNote = "Routing voice command through shared TARMS pipeline…",
            )
        }
        onTranscriptReady?.invoke(cleaned, currentLang.commandLanguageHint)
    }

    private fun handleSpeechError(event: SpeechRecognitionEvent.Error) {
        val current = _state.value
        val canAutoRetry = event.code.recoverable &&
            continuousSessionActive &&
            current.retryCount < current.maxRetries &&
            event.code != SpeechErrorCode.SESSION_TIMEOUT

        if (event.code == SpeechErrorCode.INSUFFICIENT_PERMISSIONS) {
            continuousSessionActive = false
            _state.update {
                it.copy(
                    micPermissionGranted = false,
                    sessionState = VoiceSessionState.PERMISSION_REQUIRED,
                    rmsLevel = 0f,
                    errorMessage = event.message,
                    statusNote = "Microphone permission required. Use text input below.",
                )
            }
            return
        }

        if (canAutoRetry) {
            _state.update {
                it.copy(
                    retryCount = it.retryCount + 1,
                    errorMessage = event.message,
                    statusNote = "Retrying voice capture (${it.retryCount + 1}/${it.maxRetries})…",
                )
            }
            startListeningSession()
            return
        }

        continuousSessionActive = false
        _state.update {
            it.copy(
                sessionState = if (event.code == SpeechErrorCode.UNAVAILABLE) {
                    VoiceSessionState.UNAVAILABLE
                } else {
                    VoiceSessionState.ERROR
                },
                rmsLevel = 0f,
                errorMessage = event.message,
                statusNote = "Voice capture stopped. Retry or use the text command console below.",
            )
        }
    }

    private fun handleTtsEvent(event: TtsEvent) {
        when (event) {
            is TtsEvent.CapabilitiesUpdated -> {
                _state.update { it.copy(ttsCapabilities = event.capabilities) }
            }
            is TtsEvent.Started -> {
                _state.update { it.copy(sessionState = VoiceSessionState.SPEAKING) }
            }
            is TtsEvent.Done -> {
                val shouldContinue = continuousSessionActive &&
                    _state.value.continuousModeEnabled &&
                    _state.value.micPermissionGranted &&
                    _state.value.recognizerAvailable
                _state.update {
                    it.copy(
                        sessionState = VoiceSessionState.IDLE,
                        statusNote = if (shouldContinue) {
                            "Ready for next command…"
                        } else {
                            "Response complete."
                        },
                    )
                }
                if (shouldContinue) {
                    startListeningSession()
                }
            }
            is TtsEvent.Error -> {
                continuousSessionActive = false
                _state.update {
                    it.copy(
                        sessionState = VoiceSessionState.IDLE,
                        statusNote = event.message,
                    )
                }
            }
        }
    }

    private fun normalizeTranscript(raw: String): String {
        val collapsed = raw.trim().replace(WHITESPACE_REGEX, " ")
        return collapsed.replace(LEADING_FILLER_REGEX, "").trim()
    }

    private fun buildTruthfulSpokenResponse(result: ActionExecutionResult): String {
        val summary = result.summary.trim()
        return when (result.status) {
            ActionExecutionStatus.SUCCESS -> summary.ifBlank { "Action completed." }
            ActionExecutionStatus.NEEDS_USER_ACTION -> {
                val hint = result.userActionHint.trim()
                if (hint.isNotBlank()) "Action requires your confirmation or permission. $hint"
                else "Action requires your confirmation or permission. $summary"
            }
            ActionExecutionStatus.REJECTED -> "Command rejected. $summary"
            ActionExecutionStatus.UNSUPPORTED -> "Action not supported. $summary"
            ActionExecutionStatus.FAILED -> "Action failed. $summary"
        }
    }

    private companion object {
        const val DUPLICATE_TRANSCRIPT_WINDOW_MS = 2_500L
        val WHITESPACE_REGEX = Regex("\\s+")
        val LEADING_FILLER_REGEX = Regex("^(?:um+|uh+|hmm+)(?:\\s+|$)", RegexOption.IGNORE_CASE)
    }
}
