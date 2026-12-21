package com.tarms.app.intelligence.lid

/**
 * Six-class language category produced by the T.A.R.M.S. hybrid LID pipeline.
 */
enum class DetectedLanguage(val defaultTag: String) {
    BANGLA("bn"),
    BANGLISH("bn-Latn"),
    ENGLISH("en"),
    MIXED("mul"),
    OTHER("und"),
    UNKNOWN("und"),
}

/**
 * Which tier of the hybrid LID pipeline produced the final prediction.
 */
enum class LanguageIdSource {
    SCRIPT_DETECTOR,
    BANGLISH_CHAR_NGRAM_LR,
    ML_KIT_OFFLINE,
    CLOUD_FALLBACK,
}

/**
 * Tracks offline ML Kit model initialization health without blocking callers.
 */
enum class MlKitInitStatus {
    UNINITIALIZED,
    READY,
    UNAVAILABLE,
}

data class LanguageIdResult(
    val language: DetectedLanguage,
    val languageTag: String,
    val confidence: Float,
    val probabilities: Map<DetectedLanguage, Float> = emptyMap(),
    val source: LanguageIdSource,
    val needsCloudFallback: Boolean = false,
    val isMixedLanguage: Boolean = language == DetectedLanguage.MIXED,
    val modelVersion: String = BanglishModelWeights.MODEL_VERSION,
)

data class MlKitLanguageCandidate(
    val languageTag: String,
    val confidence: Float,
)

/**
 * Offline native-script & non-Banglish Latin language identifier (backed by Google ML Kit).
 */
interface NativeScriptLanguageIdentifier {
    val initStatus: MlKitInitStatus get() = MlKitInitStatus.UNAVAILABLE
    suspend fun identify(text: String): MlKitLanguageCandidate?
}

object NoOpNativeScriptLanguageIdentifier : NativeScriptLanguageIdentifier {
    override val initStatus: MlKitInitStatus = MlKitInitStatus.UNAVAILABLE
    override suspend fun identify(text: String): MlKitLanguageCandidate? = null
}

/**
 * Optional cloud API fallback invoked ONLY when local tiers return low confidence / ambiguous text.
 * Defaults to [NoOpCloudLanguageFallback] to preserve T.A.R.M.S.'s zero-data-egress offline guarantee.
 */
interface CloudLanguageFallback {
    suspend fun identify(text: String): LanguageIdResult?
}

object NoOpCloudLanguageFallback : CloudLanguageFallback {
    override suspend fun identify(text: String): LanguageIdResult? = null
}
