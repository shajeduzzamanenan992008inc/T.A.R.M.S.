package com.tarms.app.intelligence.lid

import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Six-label hybrid Language Identification pipeline combining:
 * 1. Fast Unicode script detection (instant, zero-cost for Bangla script `bn` and Bangla+Latin `MIXED`).
 * 2. Pure-Kotlin character 2-4 n-gram logistic regression classifier ([BanglishModelWeights])
 *    for Latin-script `BANGLISH` (`bn-Latn`), `ENGLISH` (`en`), `MIXED` (`bn-Latn-en`),
 *    `OTHER` (`und`), and `UNKNOWN` (`und`).
 * 3. Offline Google ML Kit Language ID (`~900 KB` bundled) for 100+ native scripts and
 *    romanized languages supported by ML Kit (Spanish, French, Hindi-Latn, Arabic-Latn, etc.).
 * 4. Optional [CloudLanguageFallback] invoked ONLY when local confidence is low/ambiguous.
 */
@Singleton
class HybridLanguageIdentifier @Inject constructor(
    private val nativeScriptIdentifier: NativeScriptLanguageIdentifier,
    private val banglishClassifier: CharNgramBanglishClassifier,
    private val cloudFallback: CloudLanguageFallback,
) {
    private val cacheLock = Any()
    private val asyncCache = object : LinkedHashMap<String, LanguageIdResult>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LanguageIdResult>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    /**
     * Synchronous local-only path (Unicode script + compact Banglish char n-gram LR model).
     * Suitable for pure Kotlin/JVM pipelines such as [com.tarms.app.intelligence.CommandNormalizer].
     */
    fun identifyLocal(text: String): LanguageIdResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return LanguageIdResult(
                language = DetectedLanguage.UNKNOWN,
                languageTag = "und",
                confidence = 0f,
                source = LanguageIdSource.SCRIPT_DETECTOR,
                needsCloudFallback = false,
                modelVersion = banglishClassifier.modelVersion,
            )
        }

        val stats = inspectScript(trimmed)
        if (stats.totalLetters == 0) {
            return LanguageIdResult(
                language = DetectedLanguage.UNKNOWN,
                languageTag = "und",
                confidence = 0f,
                source = LanguageIdSource.SCRIPT_DETECTOR,
                needsCloudFallback = false,
                modelVersion = banglishClassifier.modelVersion,
            )
        }

        // Mixed Bangla + Latin text (e.g., "YouTube খোলো" or "wifi বন্ধ করো").
        if (stats.bengaliLetters >= MIN_MIXED_SCRIPT_LETTERS && stats.latinLetters >= MIN_MIXED_SCRIPT_LETTERS) {
            return LanguageIdResult(
                language = DetectedLanguage.MIXED,
                languageTag = "bn-en",
                confidence = 0.88f,
                probabilities = mapOf(
                    DetectedLanguage.BANGLA to (stats.bengaliLetters.toFloat() / stats.totalLetters),
                    DetectedLanguage.ENGLISH to (stats.latinLetters.toFloat() / stats.totalLetters),
                    DetectedLanguage.MIXED to 0.88f,
                ),
                source = LanguageIdSource.SCRIPT_DETECTOR,
                needsCloudFallback = false,
                isMixedLanguage = true,
                modelVersion = banglishClassifier.modelVersion,
            )
        }

        if (stats.bengaliLetters > 0 && stats.bengaliLetters >= stats.latinLetters) {
            val ratio = stats.bengaliLetters.toFloat() / stats.totalLetters.coerceAtLeast(1)
            val conf = (0.85f + 0.14f * ratio).coerceAtMost(0.99f)
            return LanguageIdResult(
                language = DetectedLanguage.BANGLA,
                languageTag = "bn",
                confidence = conf,
                probabilities = mapOf(DetectedLanguage.BANGLA to conf),
                source = LanguageIdSource.SCRIPT_DETECTOR,
                needsCloudFallback = false,
                modelVersion = banglishClassifier.modelVersion,
            )
        }

        // Predominantly non-Latin, non-Bengali script (needs ML Kit async path).
        if (stats.otherScriptLetters > stats.latinLetters) {
            return LanguageIdResult(
                language = DetectedLanguage.OTHER,
                languageTag = "und",
                confidence = 0.25f,
                source = LanguageIdSource.SCRIPT_DETECTOR,
                needsCloudFallback = true,
                modelVersion = banglishClassifier.modelVersion,
            )
        }

        if (stats.bengaliLetters > 0) {
            return LanguageIdResult(
                language = DetectedLanguage.BANGLA,
                languageTag = "bn",
                confidence = 0.80f,
                probabilities = mapOf(DetectedLanguage.BANGLA to 0.80f),
                source = LanguageIdSource.SCRIPT_DETECTOR,
                needsCloudFallback = false,
                modelVersion = banglishClassifier.modelVersion,
            )
        }

        return banglishClassifier.classify(trimmed)
    }

    /**
     * Full async hybrid identification: Script -> Banglish Char N-gram LR -> ML Kit Offline ->
     * optional Cloud API fallback on hard/low-confidence cases.
     */
    suspend fun identify(text: String): LanguageIdResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return identifyLocal(trimmed)
        }

        val cacheKey = trimmed.lowercase(Locale.ROOT)
        synchronized(cacheLock) {
            asyncCache[cacheKey]?.let { return it }
        }

        val result = identifyUncached(trimmed)
        // Cache only finalized offline predictions so cloud availability changes can take effect.
        if (result.source != LanguageIdSource.CLOUD_FALLBACK && !result.needsCloudFallback) {
            synchronized(cacheLock) {
                asyncCache[cacheKey] = result
            }
        }
        return result
    }

    fun clearCache() {
        synchronized(cacheLock) {
            asyncCache.clear()
        }
    }

    private suspend fun identifyUncached(trimmed: String): LanguageIdResult {
        val stats = inspectScript(trimmed)
        if (stats.totalLetters == 0) {
            return identifyLocal(trimmed)
        }

        // 1. Native Bengali script or Bangla+Latin code-mix ("YouTube খোলো").
        if (stats.bengaliLetters > 0) {
            return identifyLocal(trimmed)
        }

        // 2. Other non-Latin scripts (Arabic, Devanagari, Cyrillic, CJK, etc.) -> ML Kit first.
        if (stats.otherScriptLetters > stats.latinLetters) {
            val mlKit = nativeScriptIdentifier.identify(trimmed)
            if (mlKit != null && mlKit.confidence >= ML_KIT_STRONG_CONFIDENCE) {
                return LanguageIdResult(
                    language = mapTagToDetectedLanguage(mlKit.languageTag),
                    languageTag = mlKit.languageTag,
                    confidence = mlKit.confidence,
                    source = LanguageIdSource.ML_KIT_OFFLINE,
                    needsCloudFallback = false,
                    modelVersion = banglishClassifier.modelVersion,
                )
            }
            val fallback = cloudFallback.identify(trimmed)
            if (fallback != null) {
                return fallback.copy(source = LanguageIdSource.CLOUD_FALLBACK, needsCloudFallback = false)
            }
            return mlKit?.let {
                LanguageIdResult(
                    language = mapTagToDetectedLanguage(it.languageTag),
                    languageTag = it.languageTag,
                    confidence = it.confidence,
                    source = LanguageIdSource.ML_KIT_OFFLINE,
                    needsCloudFallback = true,
                    modelVersion = banglishClassifier.modelVersion,
                )
            } ?: LanguageIdResult(
                language = DetectedLanguage.UNKNOWN,
                languageTag = "und",
                confidence = 0.20f,
                source = LanguageIdSource.SCRIPT_DETECTOR,
                needsCloudFallback = true,
                modelVersion = banglishClassifier.modelVersion,
            )
        }

        // 3. Latin-script text: run our custom Banglish/English/Mixed/Other/Unknown char n-gram LR model first.
        val localNgram = banglishClassifier.classify(trimmed)
        if (localNgram.language == DetectedLanguage.BANGLISH && localNgram.confidence >= BANGLISH_ACCEPT_THRESHOLD) {
            return localNgram.copy(needsCloudFallback = false)
        }
        if (localNgram.language == DetectedLanguage.MIXED && localNgram.confidence >= CharNgramBanglishClassifier.MIXED_ACCEPT_THRESHOLD) {
            return localNgram.copy(needsCloudFallback = false)
        }

        // 4. Cross-check non-Banglish Latin text with ML Kit (handles es/fr/de/pt/hi-Latn/id/tr/etc.).
        val mlKit = nativeScriptIdentifier.identify(trimmed)
        if (mlKit != null && mlKit.confidence >= ML_KIT_STRONG_CONFIDENCE) {
            val mapped = mapTagToDetectedLanguage(mlKit.languageTag)
            if (mapped == DetectedLanguage.OTHER) {
                return LanguageIdResult(
                    language = DetectedLanguage.OTHER,
                    languageTag = mlKit.languageTag,
                    confidence = mlKit.confidence,
                    probabilities = localNgram.probabilities,
                    source = LanguageIdSource.ML_KIT_OFFLINE,
                    needsCloudFallback = false,
                    modelVersion = banglishClassifier.modelVersion,
                )
            }
            if (mapped == DetectedLanguage.ENGLISH && localNgram.language == DetectedLanguage.ENGLISH) {
                val combined = maxOf(mlKit.confidence, localNgram.confidence)
                return LanguageIdResult(
                    language = DetectedLanguage.ENGLISH,
                    languageTag = "en",
                    confidence = combined,
                    probabilities = localNgram.probabilities,
                    source = LanguageIdSource.ML_KIT_OFFLINE,
                    needsCloudFallback = false,
                    modelVersion = banglishClassifier.modelVersion,
                )
            }
        }

        // 5. Return confident local classification (excluding UNKNOWN).
        if (localNgram.language != DetectedLanguage.UNKNOWN && localNgram.confidence >= LOCAL_ACCEPT_THRESHOLD) {
            return localNgram.copy(needsCloudFallback = false)
        }

        // 6. Hard / ambiguous case: invoke optional cloud API fallback ONLY when configured.
        val cloud = cloudFallback.identify(trimmed)
        if (cloud != null) {
            return cloud.copy(source = LanguageIdSource.CLOUD_FALLBACK, needsCloudFallback = false)
        }

        // Honest low-confidence local result flagging that cloud fallback would help.
        return localNgram.copy(needsCloudFallback = true)
    }

    private fun mapTagToDetectedLanguage(tag: String): DetectedLanguage = when {
        tag.equals("bn", ignoreCase = true) -> DetectedLanguage.BANGLA
        tag.equals("bn-Latn", ignoreCase = true) -> DetectedLanguage.BANGLISH
        tag.equals("en", ignoreCase = true) -> DetectedLanguage.ENGLISH
        tag.equals("mul", ignoreCase = true) -> DetectedLanguage.MIXED
        tag.equals("und", ignoreCase = true) -> DetectedLanguage.UNKNOWN
        else -> DetectedLanguage.OTHER
    }

    private fun inspectScript(text: String): ScriptStats {
        var bengali = 0
        var latin = 0
        var other = 0
        for (ch in text) {
            when {
                ch.code in 0x0980..0x09FF -> bengali++
                ch in 'a'..'z' || ch in 'A'..'Z' -> latin++
                ch.isLetter() -> other++
            }
        }
        return ScriptStats(bengaliLetters = bengali, latinLetters = latin, otherScriptLetters = other)
    }

    private data class ScriptStats(
        val bengaliLetters: Int,
        val latinLetters: Int,
        val otherScriptLetters: Int,
    ) {
        val totalLetters: Int get() = bengaliLetters + latinLetters + otherScriptLetters
    }

    companion object {
        const val BANGLISH_ACCEPT_THRESHOLD = 0.55f
        const val LOCAL_ACCEPT_THRESHOLD = 0.55f
        const val ML_KIT_STRONG_CONFIDENCE = 0.65f
        const val MIN_MIXED_SCRIPT_LETTERS = 2
        const val MAX_CACHE_ENTRIES = 128

        /**
         * Local-only instance usable without Hilt or Android Context (e.g., [CommandNormalizer]).
         */
        val LocalOnly = HybridLanguageIdentifier(
            nativeScriptIdentifier = NoOpNativeScriptLanguageIdentifier,
            banglishClassifier = CharNgramBanglishClassifier.Default,
            cloudFallback = NoOpCloudLanguageFallback,
        )
    }
}
