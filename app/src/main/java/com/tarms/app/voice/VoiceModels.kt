package com.tarms.app.voice

import com.tarms.app.intelligence.CommandLanguageHint

/**
 * User-selectable speech recognition and response language preference.
 *
 * Note: Android device speech recognizers vary by vendor and OS version.
 * Offline Bangla (`bn-BD`) and Banglish recognition are not guaranteed across
 * all devices and should always be checked at runtime with honest UI notes.
 */
enum class VoiceLanguageOption(
    val displayLabel: String,
    val bcp47Tag: String?,
    val commandLanguageHint: CommandLanguageHint,
    val offlineNote: String,
) {
    AUTO(
        displayLabel = "Auto",
        bcp47Tag = null,
        commandLanguageHint = CommandLanguageHint.AUTO,
        offlineNote = "Uses device default speech recognizer and auto-detects English, Bangla, or Banglish.",
    ),
    BANGLA(
        displayLabel = "বাংলা",
        bcp47Tag = "bn-BD",
        commandLanguageHint = CommandLanguageHint.BANGLA,
        offlineNote = "Offline Bangla speech recognition depends on whether your device recognizer has bn-BD packs installed.",
    ),
    BANGLISH(
        displayLabel = "Banglish",
        bcp47Tag = "en-IN",
        commandLanguageHint = CommandLanguageHint.BANGLISH,
        offlineNote = "Romanized Banglish uses Latin speech recognition with on-device Banglish normalization. Accuracy varies by recognizer.",
    ),
    ENGLISH(
        displayLabel = "English",
        bcp47Tag = "en-US",
        commandLanguageHint = CommandLanguageHint.ENGLISH,
        offlineNote = "Standard en-US recognition. Offline support depends on installed device speech packs.",
    ),
}

enum class VoiceSessionState {
    IDLE,
    PERMISSION_REQUIRED,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR,
    UNAVAILABLE,
}

enum class VoiceMode {
    PUSH_TO_TALK,
    CONTINUOUS,
}

enum class SpeechErrorCode(
    val displayMessage: String,
    val recoverable: Boolean,
) {
    AUDIO_ERROR("Microphone audio capture error. Check that no other app is using the mic.", true),
    CLIENT_ERROR("Speech recognizer client error. Try starting again or use text input.", true),
    INSUFFICIENT_PERMISSIONS("Microphone permission is required for voice commands.", false),
    NETWORK_ERROR("Network error during speech recognition. Try again or type your command below.", true),
    NETWORK_TIMEOUT("Speech recognition network request timed out. Try again or use text input.", true),
    NO_MATCH("No matching speech recognized. Speak clearly or type your command below.", true),
    RECOGNIZER_BUSY("Speech recognizer is busy. Wait a moment and retry.", true),
    SERVER_ERROR("Speech recognition service returned an error. Try again or use text input.", true),
    SPEECH_TIMEOUT("No speech detected before timeout. Tap the microphone to try again.", true),
    LANGUAGE_NOT_SUPPORTED("Selected speech language is not supported by this device recognizer.", false),
    LANGUAGE_UNAVAILABLE("Selected speech language pack is unavailable on this device.", false),
    SESSION_TIMEOUT("Voice listening session timed out automatically.", true),
    UNAVAILABLE("Speech recognition service is not available on this device.", false),
    UNKNOWN("Speech recognition failed. You can retry or enter a text command below.", true),
}

sealed interface SpeechRecognitionEvent {
    data object Ready : SpeechRecognitionEvent
    data class RmsChanged(val rmsDb: Float) : SpeechRecognitionEvent
    data class PartialResult(val text: String) : SpeechRecognitionEvent
    data class FinalResult(
        val text: String,
        val confidence: Float?,
    ) : SpeechRecognitionEvent
    data class Error(
        val code: SpeechErrorCode,
        val rawCode: Int? = null,
        val message: String = code.displayMessage,
    ) : SpeechRecognitionEvent
    data object Ended : SpeechRecognitionEvent
}

data class TtsCapabilities(
    val initialized: Boolean = false,
    val initFailed: Boolean = false,
    val banglaAvailable: Boolean = false,
    val englishAvailable: Boolean = false,
    val availableLanguages: List<String> = emptyList(),
    val statusNote: String = "Text-to-speech initializes on demand when voice responses are enabled.",
)

sealed interface TtsEvent {
    data class CapabilitiesUpdated(val capabilities: TtsCapabilities) : TtsEvent
    data class Started(val utteranceId: String) : TtsEvent
    data class Done(val utteranceId: String) : TtsEvent
    data class Error(val utteranceId: String?, val message: String) : TtsEvent
}

data class VoiceUiState(
    val mode: VoiceMode = VoiceMode.PUSH_TO_TALK,
    val sessionState: VoiceSessionState = VoiceSessionState.IDLE,
    val selectedLanguage: VoiceLanguageOption = VoiceLanguageOption.AUTO,
    val recognizerAvailable: Boolean = false,
    val micPermissionGranted: Boolean = false,
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val confidence: Float? = null,
    val rmsLevel: Float = 0f,
    val speechRate: Float = DEFAULT_SPEECH_RATE,
    val pitch: Float = DEFAULT_PITCH,
    val speakResponsesEnabled: Boolean = true,
    val continuousModeEnabled: Boolean = false,
    val preferOfflineRecognition: Boolean = false,
    val ttsCapabilities: TtsCapabilities = TtsCapabilities(),
    val lastSpokenText: String = "",
    val errorMessage: String? = null,
    val statusNote: String = "Tap Speak to start an explicit microphone session.",
    val retryCount: Int = 0,
    val maxRetries: Int = MAX_CONSECUTIVE_RETRIES,
) {
    companion object {
        const val DEFAULT_SPEECH_RATE = 1.0f
        const val MIN_SPEECH_RATE = 0.6f
        const val MAX_SPEECH_RATE = 1.6f
        const val DEFAULT_PITCH = 1.0f
        const val MIN_PITCH = 0.7f
        const val MAX_PITCH = 1.4f
        const val MAX_CONSECUTIVE_RETRIES = 2
    }
}
