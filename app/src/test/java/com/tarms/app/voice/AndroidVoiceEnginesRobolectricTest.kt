package com.tarms.app.voice

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidVoiceEnginesRobolectricTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `manifest declares RECORD_AUDIO permission and preserves privacy-safe config`() {
        val pkgInfo = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS,
        )
        val perms = pkgInfo.requestedPermissions.orEmpty().toSet()
        assertTrue("Expected RECORD_AUDIO in AndroidManifest", perms.contains(Manifest.permission.RECORD_AUDIO))
        assertFalse("Broad READ_MEDIA_IMAGES must not be declared", perms.contains(Manifest.permission.READ_MEDIA_IMAGES))
        assertFalse("Broad READ_EXTERNAL_STORAGE must not be declared", perms.contains(Manifest.permission.READ_EXTERNAL_STORAGE))
    }

    @Test
    fun `buildRecognizerIntent configures multilingual language extras and offline preference`() {
        val engine = AndroidSpeechRecognitionEngine(app)
        try {
            val bnIntent = engine.buildRecognizerIntent(
                languageTag = VoiceLanguageOption.BANGLA.bcp47Tag,
                preferOffline = true,
            )
            assertEquals(RecognizerIntent.ACTION_RECOGNIZE_SPEECH, bnIntent.action)
            assertEquals(
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                bnIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL),
            )
            assertTrue(bnIntent.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false))
            assertEquals(3, bnIntent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 0))
            assertEquals("bn-BD", bnIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
            assertEquals("bn-BD", bnIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE))
            assertEquals(app.packageName, bnIntent.getStringExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE))
            assertTrue(bnIntent.getBooleanExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false))

            val enIntent = engine.buildRecognizerIntent(
                languageTag = VoiceLanguageOption.ENGLISH.bcp47Tag,
                preferOffline = false,
            )
            assertEquals("en-US", enIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
            assertFalse(enIntent.hasExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE))

            val autoIntent = engine.buildRecognizerIntent(languageTag = null, preferOffline = false)
            assertNotNull(autoIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE))
            assertTrue(autoIntent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE)!!.isNotBlank())
        } finally {
            engine.destroy()
        }
    }

    @Test
    fun `mapErrorCode maps every Android SpeechRecognizer error accurately`() {
        val engine = AndroidSpeechRecognitionEngine(app)
        try {
            assertEquals(SpeechErrorCode.AUDIO_ERROR, engine.mapErrorCode(SpeechRecognizer.ERROR_AUDIO))
            assertEquals(SpeechErrorCode.CLIENT_ERROR, engine.mapErrorCode(SpeechRecognizer.ERROR_CLIENT))
            assertEquals(
                SpeechErrorCode.INSUFFICIENT_PERMISSIONS,
                engine.mapErrorCode(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS),
            )
            assertEquals(SpeechErrorCode.NETWORK_ERROR, engine.mapErrorCode(SpeechRecognizer.ERROR_NETWORK))
            assertEquals(SpeechErrorCode.NETWORK_TIMEOUT, engine.mapErrorCode(SpeechRecognizer.ERROR_NETWORK_TIMEOUT))
            assertEquals(SpeechErrorCode.NO_MATCH, engine.mapErrorCode(SpeechRecognizer.ERROR_NO_MATCH))
            assertEquals(SpeechErrorCode.RECOGNIZER_BUSY, engine.mapErrorCode(SpeechRecognizer.ERROR_RECOGNIZER_BUSY))
            assertEquals(SpeechErrorCode.SERVER_ERROR, engine.mapErrorCode(SpeechRecognizer.ERROR_SERVER))
            assertEquals(SpeechErrorCode.SPEECH_TIMEOUT, engine.mapErrorCode(SpeechRecognizer.ERROR_SPEECH_TIMEOUT))
            assertEquals(
                SpeechErrorCode.LANGUAGE_NOT_SUPPORTED,
                engine.mapErrorCode(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED),
            )
            assertEquals(
                SpeechErrorCode.LANGUAGE_UNAVAILABLE,
                engine.mapErrorCode(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE),
            )
            assertEquals(SpeechErrorCode.UNKNOWN, engine.mapErrorCode(9999))
        } finally {
            engine.destroy()
        }
    }

    @Test
    fun `startListening returns false and emits UNAVAILABLE when no RecognitionService exists`() = runTest(UnconfinedTestDispatcher()) {
        val engine = AndroidSpeechRecognitionEngine(app)
        val emitted = mutableListOf<SpeechRecognitionEvent>()
        val job = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            engine.events.collect { emitted.add(it) }
        }
        try {
            if (!engine.isAvailable()) {
                val started = engine.startListening("bn-BD", preferOffline = false)
                assertFalse(started)
                assertTrue(emitted.any { it is SpeechRecognitionEvent.Error && it.code == SpeechErrorCode.UNAVAILABLE })
            }
            // Safe lifecycle calls even when uninitialized.
            engine.stopListening()
            engine.cancel()
            engine.destroy()
        } finally {
            job.cancel()
        }
    }

    @Test
    fun `RecognitionListener emits Ready, RmsChanged, PartialResult, FinalResult with confidence, blank NO_MATCH, and Error`() = runTest(UnconfinedTestDispatcher()) {
        val engine = AndroidSpeechRecognitionEngine(app)
        val emitted = mutableListOf<SpeechRecognitionEvent>()
        val job = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            engine.events.collect { emitted.add(it) }
        }
        try {
            engine.listener.onReadyForSpeech(null)
            engine.listener.onRmsChanged(6.5f)
            engine.listener.onPartialResults(
                Bundle().apply {
                    putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf("ভলিউম ৫০"))
                },
            )
            engine.listener.onResults(
                Bundle().apply {
                    putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf("ভলিউম ৫০% করো"))
                    putFloatArray(SpeechRecognizer.CONFIDENCE_SCORES, floatArrayOf(0.87f))
                },
            )
            // Blank final result must become NO_MATCH instead of empty FinalResult.
            engine.listener.onResults(
                Bundle().apply {
                    putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf("   "))
                },
            )
            // Out-of-range confidence must be discarded cleanly.
            engine.listener.onResults(
                Bundle().apply {
                    putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf("Volume 40%"))
                    putFloatArray(SpeechRecognizer.CONFIDENCE_SCORES, floatArrayOf(-1f))
                },
            )
            engine.listener.onError(SpeechRecognizer.ERROR_NETWORK)

            assertTrue(emitted.contains(SpeechRecognitionEvent.Ready))
            assertTrue(emitted.contains(SpeechRecognitionEvent.RmsChanged(6.5f)))
            assertTrue(emitted.contains(SpeechRecognitionEvent.PartialResult("ভলিউম ৫০")))
            assertTrue(emitted.contains(SpeechRecognitionEvent.FinalResult("ভলিউম ৫০% করো", 0.87f)))
            assertTrue(emitted.any { it is SpeechRecognitionEvent.Error && it.code == SpeechErrorCode.NO_MATCH })
            assertTrue(emitted.contains(SpeechRecognitionEvent.FinalResult("Volume 40%", null)))
            assertTrue(
                emitted.any {
                    it is SpeechRecognitionEvent.Error &&
                        it.code == SpeechErrorCode.NETWORK_ERROR &&
                        it.rawCode == SpeechRecognizer.ERROR_NETWORK
                },
            )
        } finally {
            job.cancel()
            engine.destroy()
        }
    }

    @Test
    fun `TextToSpeechEngine rejects blank speech, handles init failure honestly, and emits utterance events`() = runTest(UnconfinedTestDispatcher()) {
        val engine = AndroidTextToSpeechEngine(app)
        val emitted = mutableListOf<TtsEvent>()
        val job = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            engine.events.collect { emitted.add(it) }
        }
        try {
            assertFalse(engine.speak("   ", "en-US", 1.0f, 1.0f))

            // Simulate TTS init failure cleanly.
            engine.handleInitResult(TextToSpeech.ERROR, injectedEngine = null)
            assertFalse(engine.capabilities.value.initialized)
            assertTrue(engine.capabilities.value.initFailed)
            assertTrue(emitted.any { it is TtsEvent.CapabilitiesUpdated && it.capabilities.initFailed })
            assertTrue(emitted.any { it is TtsEvent.Error })

            // Verify UtteranceProgressListener emits Started, Done, and Error events.
            engine.progressListener.onStart("utt_1")
            engine.progressListener.onDone("utt_1")
            engine.progressListener.onError("utt_2", TextToSpeech.ERROR_SYNTHESIS)

            assertTrue(emitted.contains(TtsEvent.Started("utt_1")))
            assertTrue(emitted.contains(TtsEvent.Done("utt_1")))
            assertTrue(emitted.any { it is TtsEvent.Error && it.utteranceId == "utt_2" })

            engine.stop()
            engine.shutdown()
        } finally {
            job.cancel()
        }
    }

    @Test
    fun `TextToSpeechEngine chooses Bangla locale for Bengali script and falls back to English when missing`() {
        val engine = AndroidTextToSpeechEngine(app)
        val bnOnly = FakeTts(setOf(Locale.forLanguageTag("bn-BD")))
        val bnInAndEn = FakeTts(setOf(Locale.forLanguageTag("bn-IN"), Locale.US))
        val enOnly = FakeTts(setOf(Locale.US))
        try {
            assertEquals(
                Locale.forLanguageTag("bn-BD"),
                engine.chooseLocale(bnOnly, "en-US", "ভলিউম ৫০% করা হয়েছে"),
            )
            assertEquals(
                Locale.forLanguageTag("bn-IN"),
                engine.chooseLocale(bnInAndEn, "bn-BD", "Battery 80%"),
            )
            assertEquals(
                Locale.US,
                engine.chooseLocale(enOnly, "bn-BD", "ভলিউম ৫০% করা হয়েছে"),
            )
            assertEquals(
                Locale.US,
                engine.chooseLocale(bnInAndEn, "en-US", "Media volume set to 50%."),
            )
        } finally {
            engine.shutdown()
        }
    }

    private class FakeTts(
        private val supported: Set<Locale>,
    ) : TextToSpeech(ApplicationProvider.getApplicationContext(), null) {
        override fun isLanguageAvailable(loc: Locale?): Int {
            if (loc == null) return LANG_NOT_SUPPORTED
            val match = supported.any {
                it.language.equals(loc.language, ignoreCase = true) &&
                    (loc.country.isBlank() || it.country.equals(loc.country, ignoreCase = true))
            }
            return if (match) LANG_AVAILABLE else LANG_NOT_SUPPORTED
        }
    }
}
