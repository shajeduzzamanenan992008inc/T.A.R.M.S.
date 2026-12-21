package com.tarms.app.intelligence

import com.tarms.app.command.TranslatedCommand
import com.tarms.app.intelligence.lid.BanglishModelWeights
import com.tarms.app.intelligence.lid.DetectedLanguage
import com.tarms.app.intelligence.lid.LanguageIdResult
import com.tarms.app.intelligence.lid.LanguageIdSource

/**
 * Shared authoritative result emitted by the unified T.A.R.M.S. command understanding pipeline.
 *
 * Bridges offline multilingual language identification ([HybridLanguageIdentifier]),
 * text normalization, hybrid spelling correction, deterministic intent/parameter parsing,
 * confidence/ambiguity checks, and optional cloud fallback without duplicating logic.
 *
 * Honest capability note: T.A.R.M.S.'s offline engine combines a compact character n-gram
 * logistic regression Banglish LID model ([BanglishModelWeights]) and offline ML Kit `17.0.6`
 * with a deterministic rule + hybrid lexical/phonetic command parser. It is NOT a neural LLM.
 */
data class CommandUnderstandingResult(
    val rawText: String,
    val normalizedText: String,
    val detectedLanguage: DetectedLanguage,
    val languageTag: String,
    val languageConfidence: Float,
    val languageSource: LanguageIdSource,
    val isMixedLanguage: Boolean,
    val modelVersion: String = BanglishModelWeights.MODEL_VERSION,
    val translatedCommand: TranslatedCommand,
    val parserSource: String = translatedCommand.translatorEngine,
    val needsCloudFallback: Boolean = false,
) {
    companion object {
        fun fromLanguageAndTranslation(
            rawText: String,
            normalizedText: String,
            languageResult: LanguageIdResult?,
            translatedCommand: TranslatedCommand,
            needsCloudFallback: Boolean = (languageResult?.needsCloudFallback == true),
        ): CommandUnderstandingResult {
            val lang = languageResult?.language ?: DetectedLanguage.UNKNOWN
            val tag = languageResult?.languageTag ?: "und"
            val langConf = languageResult?.confidence ?: 0f
            val langSource = languageResult?.source ?: LanguageIdSource.SCRIPT_DETECTOR
            val mixed = languageResult?.isMixedLanguage ?: false
            val modelVer = languageResult?.modelVersion ?: BanglishModelWeights.MODEL_VERSION
            return CommandUnderstandingResult(
                rawText = rawText,
                normalizedText = normalizedText,
                detectedLanguage = lang,
                languageTag = tag,
                languageConfidence = langConf,
                languageSource = langSource,
                isMixedLanguage = mixed,
                modelVersion = modelVer,
                translatedCommand = translatedCommand,
                parserSource = translatedCommand.translatorEngine,
                needsCloudFallback = needsCloudFallback,
            )
        }
    }
}
