package com.tarms.app.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.VisibleForTesting
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abstraction over Android's [SpeechRecognizer] so voice orchestration
 * can be deterministically unit-tested without device microphone hardware.
 */
interface SpeechRecognitionEngine {
    val events: SharedFlow<SpeechRecognitionEvent>
    fun isAvailable(): Boolean
    fun startListening(languageTag: String?, preferOffline: Boolean): Boolean
    fun stopListening()
    fun cancel()
    fun destroy()
}

@Singleton
class AndroidSpeechRecognitionEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeechRecognitionEngine {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _events = MutableSharedFlow<SpeechRecognitionEvent>(extraBufferCapacity = 32)
    override val events: SharedFlow<SpeechRecognitionEvent> = _events.asSharedFlow()

    private var recognizer: SpeechRecognizer? = null
    private var isListeningActive: Boolean = false

    private val sessionTimeoutRunnable = Runnable {
        if (isListeningActive) {
            isListeningActive = false
            runCatching { recognizer?.cancel() }
            emitEvent(SpeechRecognitionEvent.Error(SpeechErrorCode.SESSION_TIMEOUT))
            emitEvent(SpeechRecognitionEvent.Ended)
        }
    }

    override fun isAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    override fun startListening(languageTag: String?, preferOffline: Boolean): Boolean {
        if (!isAvailable()) {
            emitEvent(SpeechRecognitionEvent.Error(SpeechErrorCode.UNAVAILABLE))
            return false
        }
        val intent = buildRecognizerIntent(languageTag, preferOffline)
        runOnMain {
            val activeRecognizer = ensureRecognizer()
            if (activeRecognizer == null) {
                emitEvent(SpeechRecognitionEvent.Error(SpeechErrorCode.UNAVAILABLE))
                return@runOnMain
            }
            mainHandler.removeCallbacks(sessionTimeoutRunnable)
            runCatching {
                isListeningActive = true
                activeRecognizer.startListening(intent)
                mainHandler.postDelayed(sessionTimeoutRunnable, MAX_SESSION_MS)
            }.onFailure {
                isListeningActive = false
                mainHandler.removeCallbacks(sessionTimeoutRunnable)
                emitEvent(SpeechRecognitionEvent.Error(SpeechErrorCode.CLIENT_ERROR))
                emitEvent(SpeechRecognitionEvent.Ended)
            }
        }
        return true
    }

    override fun stopListening() {
        runOnMain {
            mainHandler.removeCallbacks(sessionTimeoutRunnable)
            if (isListeningActive) {
                runCatching { recognizer?.stopListening() }
            }
        }
    }

    override fun cancel() {
        runOnMain {
            mainHandler.removeCallbacks(sessionTimeoutRunnable)
            isListeningActive = false
            runCatching { recognizer?.cancel() }
        }
    }

    override fun destroy() {
        runOnMain {
            mainHandler.removeCallbacks(sessionTimeoutRunnable)
            isListeningActive = false
            runCatching { recognizer?.cancel() }
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        recognizer?.let { return it }
        return runCatching {
            SpeechRecognizer.createSpeechRecognizer(context).also { created ->
                created.setRecognitionListener(listener)
                recognizer = created
            }
        }.getOrNull()
    }

    @VisibleForTesting
    internal fun buildRecognizerIntent(languageTag: String?, preferOffline: Boolean): Intent {
        val resolvedTag = languageTag?.takeIf { it.isNotBlank() } ?: Locale.getDefault().toLanguageTag()
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, resolvedTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, resolvedTag)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, SILENCE_COMPLETE_MS)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, SILENCE_POSSIBLE_MS)
            if (preferOffline && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
    }

    @VisibleForTesting
    internal val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            emitEvent(SpeechRecognitionEvent.Ready)
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            emitEvent(SpeechRecognitionEvent.RmsChanged(rmsdB))
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            mainHandler.removeCallbacks(sessionTimeoutRunnable)
            isListeningActive = false
            emitEvent(SpeechRecognitionEvent.Ended)
        }

        override fun onError(error: Int) {
            mainHandler.removeCallbacks(sessionTimeoutRunnable)
            isListeningActive = false
            val code = mapErrorCode(error)
            emitEvent(SpeechRecognitionEvent.Error(code = code, rawCode = error))
            emitEvent(SpeechRecognitionEvent.Ended)
        }

        override fun onResults(results: Bundle?) {
            mainHandler.removeCallbacks(sessionTimeoutRunnable)
            isListeningActive = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val confidences = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
            val bestText = matches.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            val bestConfidence = confidences?.firstOrNull()?.takeIf { it in 0f..1f }
            if (bestText.isNotEmpty()) {
                emitEvent(SpeechRecognitionEvent.FinalResult(text = bestText, confidence = bestConfidence))
            } else {
                emitEvent(SpeechRecognitionEvent.Error(SpeechErrorCode.NO_MATCH))
            }
            emitEvent(SpeechRecognitionEvent.Ended)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val partial = matches.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                emitEvent(SpeechRecognitionEvent.PartialResult(partial))
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    @VisibleForTesting
    internal fun mapErrorCode(error: Int): SpeechErrorCode = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> SpeechErrorCode.AUDIO_ERROR
        SpeechRecognizer.ERROR_CLIENT -> SpeechErrorCode.CLIENT_ERROR
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechErrorCode.INSUFFICIENT_PERMISSIONS
        SpeechRecognizer.ERROR_NETWORK -> SpeechErrorCode.NETWORK_ERROR
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechErrorCode.NETWORK_TIMEOUT
        SpeechRecognizer.ERROR_NO_MATCH -> SpeechErrorCode.NO_MATCH
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> SpeechErrorCode.RECOGNIZER_BUSY
        SpeechRecognizer.ERROR_SERVER -> SpeechErrorCode.SERVER_ERROR
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechErrorCode.SPEECH_TIMEOUT
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> SpeechErrorCode.LANGUAGE_NOT_SUPPORTED
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> SpeechErrorCode.LANGUAGE_UNAVAILABLE
        else -> SpeechErrorCode.UNKNOWN
    }

    private fun emitEvent(event: SpeechRecognitionEvent) {
        _events.tryEmit(event)
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private companion object {
        const val MAX_SESSION_MS = 18_000L
        const val SILENCE_COMPLETE_MS = 2_000L
        const val SILENCE_POSSIBLE_MS = 1_500L
    }
}
