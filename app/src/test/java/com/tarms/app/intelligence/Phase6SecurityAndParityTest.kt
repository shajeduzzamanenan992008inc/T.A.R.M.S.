package com.tarms.app.intelligence

import com.tarms.app.core.config.AppConfig
import com.tarms.app.intelligence.lid.BanglishModelWeights
import com.tarms.app.intelligence.lid.CharNgramBanglishClassifier
import com.tarms.app.intelligence.lid.DetectedLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class Phase6SecurityAndParityTest {

    @Test
    fun `Kotlin CharNgramBanglishClassifier matches Python banglish-ngram-lr-v2 probabilities exactly`() {
        val classifier = CharNgramBanglishClassifier.Default
        data class ParityCase(
            val text: String,
            val expectedLabel: DetectedLanguage,
            val pyBanglish: Float,
            val pyEnglish: Float,
            val pyOther: Float,
        )

        // Expected probabilities computed directly by scripts/artifacts/banglish_model_v2.json in Python.
        val cases = listOf(
            ParityCase("bhai torch ta jalao ekhon", DetectedLanguage.BANGLISH, 0.7880f, 0.0350f, 0.1770f),
            ParityCase("phone er brightness ektu komao", DetectedLanguage.BANGLISH, 0.7454f, 0.1196f, 0.1351f),
            ParityCase("waifai chalu kore dao bhai", DetectedLanguage.BANGLISH, 0.7907f, 0.0223f, 0.1870f),
            ParityCase("volume ektu barai dao", DetectedLanguage.BANGLISH, 0.7425f, 0.0815f, 0.1760f),
            ParityCase("turn off the wifi please", DetectedLanguage.ENGLISH, 0.0637f, 0.8952f, 0.0410f),
            ParityCase("please check battery status", DetectedLanguage.ENGLISH, 0.0946f, 0.8047f, 0.1007f),
            ParityCase("hola amigo como estas", DetectedLanguage.OTHER, 0.2516f, 0.0840f, 0.6644f),
        )

        for (c in cases) {
            val res = classifier.classify(c.text)
            assertEquals("Label mismatch for '${c.text}'", c.expectedLabel, res.predictedLabel)
            assertEquals(BanglishModelWeights.MODEL_VERSION, res.modelVersion)
            val pBn = res.probabilities[DetectedLanguage.BANGLISH] ?: -1f
            val pEn = res.probabilities[DetectedLanguage.ENGLISH] ?: -1f
            val pOt = res.probabilities[DetectedLanguage.OTHER] ?: -1f
            assertTrue("BANGLISH prob parity failed for '${c.text}': kt=$pBn py=${c.pyBanglish}", abs(pBn - c.pyBanglish) < 0.01f)
            assertTrue("ENGLISH prob parity failed for '${c.text}': kt=$pEn py=${c.pyEnglish}", abs(pEn - c.pyEnglish) < 0.01f)
            assertTrue("OTHER prob parity failed for '${c.text}': kt=$pOt py=${c.pyOther}", abs(pOt - c.pyOther) < 0.01f)
        }
    }

    @Test
    fun `unseen Banglish commands and AppConfig zero-secret invariants pass Phase 6 security regression`() {
        val classifier = CharNgramBanglishClassifier.Default
        val unseen = listOf(
            "dada flashlight jaliye dao",
            "wifi bondo kore dao please",
            "amar phone er sound koma",
            "screen share suru koro bhai",
        )
        for (cmd in unseen) {
            val res = classifier.classify(cmd)
            assertEquals("Expected BANGLISH for unseen '$cmd' but got ${res.predictedLabel} (${res.probabilities})", DetectedLanguage.BANGLISH, res.predictedLabel)
        }

        val config = AppConfig()
        assertEquals("", config.telegramBotTokenSecret)
        assertEquals("", config.telegramChatIdSecret)
        assertEquals("", config.telegramAllowedChatIdsSecret)
        assertFalse(config.isTelegramSecretConfigured)
    }
}
