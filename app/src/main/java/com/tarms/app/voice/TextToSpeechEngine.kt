package com.tarms.app.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.annotation.VisibleForTesting
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abstraction over Android [TextToSpeech] for testable voice response handling.
 */
interface TextToSpeechEngine {
    val events: SharedFlow<TtsEvent>
    val capabilities: StateFlow<TtsCapabilities>
    fun ensureInitialized()
    fun speak(
        text: String,
        languageTag: String?,
        speechRate: Float,
        pitch: Float,
        interrupt: Boolean = true,
    ): Boolean
    fun stop()
    fun shutdown()
}

@Singleton
class AndroidTextToSpeechEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) : TextToSpeechEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _events = MutableSharedFlow<TtsEvent>(extraBufferCapacity = 24)
    override val events: SharedFlow<TtsEvent> = _events.asSharedFlow()

    private val _capabilities = MutableStateFlow(TtsCapabilities())
    override val capabilities: StateFlow<TtsCapabilities> = _capabilities.asStateFlow()

    private var tts: TextToSpeech? = null
    private var initializing = false
    private var isReady = false
    private var pendingSpeech: PendingUtterance? = null

    private data class PendingUtterance(
        val text: String,
        val languageTag: String?,
        val speechRate: Float,
        val pitch: Float,
        val interrupt: Boolean,
    )

    override fun ensureInitialized() {
        runOnMain {
            if (isReady || initializing) return@runOnMain
            initializing = true
            runCatching {
                tts = TextToSpeech(context) { status ->
                    mainHandler.post { handleInitResult(status) }
                }
            }.onFailure {
                initializing = false
                isReady = false
                val failedCaps = TtsCapabilities(
                    initialized = false,
                    initFailed = true,
                    statusNote = "Text-to-speech engine could not be initialized on this device.",
                )
                _capabilities.value = failedCaps
                _events.tryEmit(TtsEvent.CapabilitiesUpdated(failedCaps))
                _events.tryEmit(TtsEvent.Error(null, failedCaps.statusNote))
            }
        }
    }

    override fun speak(
        text: String,
        languageTag: String?,
        speechRate: Float,
        pitch: Float,
        interrupt: Boolean,
    ): Boolean {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return false
        runOnMain {
            if (!isReady) {
                pendingSpeech = PendingUtterance(cleaned, languageTag, speechRate, pitch, interrupt)
                if (!initializing) {
                    ensureInitialized()
                }
                return@runOnMain
            }
            speakImmediate(cleaned, languageTag, speechRate, pitch, interrupt)
        }
        return true
    }

    override fun stop() {
        runOnMain {
            pendingSpeech = null
            runCatching { tts?.stop() }
        }
    }

    override fun shutdown() {
        runOnMain {
            pendingSpeech = null
            initializing = false
            isReady = false
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            tts = null
        }
    }

    @VisibleForTesting
    internal fun handleInitResult(status: Int, injectedEngine: TextToSpeech? = tts) {
        initializing = false
        val engine = injectedEngine
        if (status != TextToSpeech.SUCCESS || engine == null) {
            isReady = false
            val failedCaps = TtsCapabilities(
                initialized = false,
                initFailed = true,
                statusNote = "Text-to-speech unavailable. Responses will remain visible on screen.",
            )
            _capabilities.value = failedCaps
            _events.tryEmit(TtsEvent.CapabilitiesUpdated(failedCaps))
            _events.tryEmit(TtsEvent.Error(null, failedCaps.statusNote))
            pendingSpeech = null
            return
        }

        isReady = true
        engine.setOnUtteranceProgressListener(progressListener)

        val bnAvailable = isLocaleAvailable(engine, LOCALE_BN_BD) || isLocaleAvailable(engine, LOCALE_BN_IN)
        val enAvailable = isLocaleAvailable(engine, Locale.US) || isLocaleAvailable(engine, Locale.ENGLISH)
        val langs = buildList {
            if (bnAvailable) add("bn")
            if (enAvailable) add("en")
        }
        val note = when {
            bnAvailable && enAvailable -> "Bangla and English TTS voices available."
            enAvailable -> "English TTS available. Bangla voice pack not installed on this device; Bangla responses fall back cleanly."
            bnAvailable -> "Bangla TTS available. English voice pack not installed."
            else -> "No Bangla or English TTS voice pack detected. Text responses remain visible on screen."
        }
        val caps = TtsCapabilities(
            initialized = true,
            initFailed = false,
            banglaAvailable = bnAvailable,
            englishAvailable = enAvailable,
            availableLanguages = langs,
            statusNote = note,
        )
        _capabilities.value = caps
        _events.tryEmit(TtsEvent.CapabilitiesUpdated(caps))

        val queued = pendingSpeech
        pendingSpeech = null
        if (queued != null) {
            speakImmediate(queued.text, queued.languageTag, queued.speechRate, queued.pitch, queued.interrupt)
        }
    }

    private fun speakImmediate(
        text: String,
        languageTag: String?,
        speechRate: Float,
        pitch: Float,
        interrupt: Boolean,
    ) {
        val engine = tts ?: return
        val locale = chooseLocale(engine, languageTag, text)
        if (locale != null) {
            runCatching { engine.language = locale }
        }
        engine.setSpeechRate(speechRate.coerceIn(VoiceUiState.MIN_SPEECH_RATE, VoiceUiState.MAX_SPEECH_RATE))
        engine.setPitch(pitch.coerceIn(VoiceUiState.MIN_PITCH, VoiceUiState.MAX_PITCH))
        val queueMode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val utteranceId = "tarms_tts_${UUID.randomUUID().toString().take(8)}"
        val result = runCatching {
            engine.speak(text, queueMode, null, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (result == TextToSpeech.ERROR) {
            _events.tryEmit(TtsEvent.Error(utteranceId, "Unable to play spoken response on this device."))
        }
    }

    @VisibleForTesting
    internal fun chooseLocale(engine: TextToSpeech, languageTag: String?, text: String): Locale? {
        val hasBanglaScript = text.any { it in '\u0980'..'\u09FF' }
        val wantsBangla = hasBanglaScript || languageTag?.startsWith("bn", ignoreCase = true) == true
        return when {
            wantsBangla && isLocaleAvailable(engine, LOCALE_BN_BD) -> LOCALE_BN_BD
            wantsBangla && isLocaleAvailable(engine, LOCALE_BN_IN) -> LOCALE_BN_IN
            isLocaleAvailable(engine, Locale.US) -> Locale.US
            isLocaleAvailable(engine, Locale.ENGLISH) -> Locale.ENGLISH
            else -> Locale.getDefault()
        }
    }

    @VisibleForTesting
    internal fun isLocaleAvailable(engine: TextToSpeech, locale: Locale): Boolean {
        val availability = runCatching { engine.isLanguageAvailable(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        return availability >= TextToSpeech.LANG_AVAILABLE
    }

    @VisibleForTesting
    internal val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            if (utteranceId != null) {
                _events.tryEmit(TtsEvent.Started(utteranceId))
            }
        }

        override fun onDone(utteranceId: String?) {
            if (utteranceId != null) {
                _events.tryEmit(TtsEvent.Done(utteranceId))
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            _events.tryEmit(TtsEvent.Error(utteranceId, "Speech output interrupted or failed."))
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            _events.tryEmit(TtsEvent.Error(utteranceId, "Speech output failed (code $errorCode)."))
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private companion object {
        val LOCALE_BN_BD = Locale.forLanguageTag("bn-BD")
        val LOCALE_BN_IN = Locale.forLanguageTag("bn-IN")
    }
}
