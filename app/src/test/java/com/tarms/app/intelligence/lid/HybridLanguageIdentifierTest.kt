package com.tarms.app.intelligence.lid

import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.CommandNormalizer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridLanguageIdentifierTest {

    @Test
    fun `char n-gram classifier distinguishes Banglish chat, commands, English, and Other`() {
        val classifier = CharNgramBanglishClassifier.Default

        // Informal Banglish chat + commands
        val banglishInputs = listOf(
            "kmn aso",
            "vlo asi",
            "ami bhalo achi",
            "tmi koi",
            "blutooth on koro",
            "wifi bondo koro",
            "wifai on kro",
            "torch jalau",
            "foner status bolo",
            "chrome ta ber koro",
            "facebook uninstall koro",
            "brightnes komao",
        )
        for (text in banglishInputs) {
            val res = classifier.classify(text)
            assertEquals("Expected BANGLISH for '$text' but got ${res.language} (${res.probabilities})", DetectedLanguage.BANGLISH, res.language)
            assertEquals("bn-Latn", res.languageTag)
            assertEquals(LanguageIdSource.BANGLISH_CHAR_NGRAM_LR, res.source)
        }

        // English
        val englishInputs = listOf(
            "how are you",
            "turn on bluetooth",
            "open youtube",
            "set volume to fifty percent",
            "check battery status",
            "uninstall facebook app",
        )
        for (text in englishInputs) {
            val res = classifier.classify(text)
            assertEquals("Expected ENGLISH for '$text' but got ${res.language} (${res.probabilities})", DetectedLanguage.ENGLISH, res.language)
            assertEquals("en", res.languageTag)
        }

        // Other Latin languages / Hinglish
        val otherInputs = listOf(
            "hola como estas amigo",
            "kya haal hai bhai",
            "mujhe paani chahiye",
        )
        for (text in otherInputs) {
            val res = classifier.classify(text)
            assertEquals("Expected OTHER for '$text' but got ${res.language} (${res.probabilities})", DetectedLanguage.OTHER, res.language)
        }

        // Low-confidence out-of-distribution French phrase honestly flags fallback so ML Kit confirms `fr`
        val french = classifier.classify("bonjour comment allez vous")
        assertTrue(
            "Expected low-confidence French phrase to flag fallback, got ${french.language} (${french.confidence})",
            french.language == DetectedLanguage.OTHER || french.needsCloudFallback,
        )
    }

    @Test
    fun `hybrid pipeline routes native Bangla to script detector, Arabic to ML Kit, and ambiguous text to cloud fallback`() = runTest {
        var cloudCalledCount = 0
        var mlKitCalledCount = 0

        val fakeMlKit = object : NativeScriptLanguageIdentifier {
            override suspend fun identify(text: String): MlKitLanguageCandidate? {
                mlKitCalledCount++
                return when {
                    text.contains("مرحبا") -> MlKitLanguageCandidate("ar", 0.96f)
                    text.contains("hola") -> MlKitLanguageCandidate("es", 0.92f)
                    else -> MlKitLanguageCandidate("en", 0.30f)
                }
            }
        }
        val fakeCloud = object : CloudLanguageFallback {
            override suspend fun identify(text: String): LanguageIdResult? {
                cloudCalledCount++
                return LanguageIdResult(
                    language = DetectedLanguage.BANGLISH,
                    languageTag = "bn-Latn",
                    confidence = 0.88f,
                    source = LanguageIdSource.CLOUD_FALLBACK,
                )
            }
        }
        val hybrid = HybridLanguageIdentifier(
            nativeScriptIdentifier = fakeMlKit,
            banglishClassifier = CharNgramBanglishClassifier.Default,
            cloudFallback = fakeCloud,
        )

        // 1. Native Bangla script -> instant script detector (no ML Kit, no cloud)
        val bn = hybrid.identify("ব্লুটুথ চালু করো")
        assertEquals(DetectedLanguage.BANGLA, bn.language)
        assertEquals(LanguageIdSource.SCRIPT_DETECTOR, bn.source)
        assertEquals(0, mlKitCalledCount)
        assertEquals(0, cloudCalledCount)

        // 2. Confident Banglish -> custom n-gram LR (no ML Kit, no cloud)
        val banglish = hybrid.identify("kmn aso bhai")
        assertEquals(DetectedLanguage.BANGLISH, banglish.language)
        assertEquals(LanguageIdSource.BANGLISH_CHAR_NGRAM_LR, banglish.source)
        assertFalse(banglish.needsCloudFallback)
        assertEquals(0, mlKitCalledCount)
        assertEquals(0, cloudCalledCount)

        // 3. Arabic native script -> ML Kit offline (no cloud)
        val ar = hybrid.identify("مرحبا كيف حالك")
        assertEquals(DetectedLanguage.OTHER, ar.language)
        assertEquals("ar", ar.languageTag)
        assertEquals(LanguageIdSource.ML_KIT_OFFLINE, ar.source)
        assertEquals(0, cloudCalledCount)

        // 4. Ambiguous single short token -> falls back to optional cloud API ONLY when local confidence is low
        val ambiguous = hybrid.identify("xz")
        assertEquals(LanguageIdSource.CLOUD_FALLBACK, ambiguous.source)
        assertFalse(ambiguous.needsCloudFallback)
        assertEquals(1, cloudCalledCount)
    }

    @Test
    fun `unconfigured cloud fallback honestly flags needsCloudFallback on ambiguous input`() = runTest {
        val hybrid = HybridLanguageIdentifier.LocalOnly
        val res = hybrid.identify("xz")
        assertTrue(res.needsCloudFallback)
        assertEquals(LanguageIdSource.BANGLISH_CHAR_NGRAM_LR, res.source)
    }

    @Test
    fun `CommandNormalizer AUTO detects informal Banglish chat phrases via hybrid LID`() {
        assertEquals(CommandLanguageHint.BANGLISH, CommandNormalizer.normalize("kmn aso").detectedLanguage)
        assertEquals(CommandLanguageHint.BANGLISH, CommandNormalizer.normalize("vlo asi").detectedLanguage)
        assertEquals(CommandLanguageHint.BANGLA, CommandNormalizer.normalize("আলো ৮০%").detectedLanguage)
        assertEquals(CommandLanguageHint.ENGLISH, CommandNormalizer.normalize("turn on bluetooth").detectedLanguage)
    }
}
