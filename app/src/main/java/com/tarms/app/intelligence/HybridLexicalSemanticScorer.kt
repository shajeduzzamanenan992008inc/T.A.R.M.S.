package com.tarms.app.intelligence

import java.util.Locale

/**
 * Real, deterministic, offline lexical + phonetic [SemanticCommandScorer].
 *
 * Replaces [NoOpSemanticCommandScorer] as the default extension point inside
 * [OnDeviceAiCommandTranslator].
 *
 * Honest disclosure: this is a lightweight deterministic token/phonetic/edit-similarity
 * scorer over public [ActionSchema] metadata — NOT a neural embedding model or LLM.
 *
 * Safety invariants:
 * - Only scores parameter-free schemas (never fabricates app names, percentages, or coordinates).
 * - Never matches destructive/high-risk schemas (uninstall, backup, zip, file operations, lock).
 * - Requires both minimum score ([MIN_SCORE]) and clear margin ([MIN_MARGIN]) over the runner-up.
 */
class HybridLexicalSemanticScorer(
    private val spellingCorrector: HybridSpellingCorrector = HybridSpellingCorrector.Default,
) : SemanticCommandScorer {

    override fun score(
        normalizedText: String,
        detectedLanguage: CommandLanguageHint,
        supportedActions: List<ActionSchema>,
    ): StructuredCommand? {
        val rawTokens = normalizedText.lowercase(Locale.ROOT)
            .replace(NON_WORD_REGEX, " ")
            .split(' ')
            .filter { it.length >= 2 && it !in STOP_WORDS }
        if (rawTokens.isEmpty()) return null

        val correctedTokens = rawTokens.map { tok ->
            spellingCorrector.correctToken(tok, rawTokens.toSet()).corrected
        }
        val inputPhonetics = correctedTokens.map { spellingCorrector.phoneticKey(it) }.toSet()
        val inputSet = correctedTokens.toSet()

        var bestSchema: ActionSchema? = null
        var bestScore = 0f
        var secondBestScore = 0f

        for (schema in supportedActions) {
            if (!isEligibleForLexicalScoring(schema)) continue
            val candidateScore = scoreSchema(inputSet, inputPhonetics, schema)
            if (candidateScore > bestScore) {
                secondBestScore = bestScore
                bestScore = candidateScore
                bestSchema = schema
            } else if (candidateScore > secondBestScore) {
                secondBestScore = candidateScore
            }
        }

        val winner = bestSchema ?: return null
        if (bestScore < MIN_SCORE || (bestScore - secondBestScore) < MIN_MARGIN) {
            return null
        }

        return StructuredCommand(
            actionId = winner.actionId,
            parameters = emptyMap(),
            confidence = bestScore.coerceIn(0f, 0.90f),
            detectedLanguage = detectedLanguage,
            normalizedCommand = correctedTokens.joinToString(" "),
            parserSource = "HYBRID_LEXICAL_SCORER_V1",
        )
    }

    private fun isEligibleForLexicalScoring(schema: ActionSchema): Boolean {
        if (schema.parameters.any { it.required }) return false
        val idUpper = schema.actionId.uppercase(Locale.ROOT)
        return BLOCKED_ID_FRAGMENTS.none { idUpper.contains(it) }
    }

    private fun scoreSchema(
        inputTokens: Set<String>,
        inputPhonetics: Set<String>,
        schema: ActionSchema,
    ): Float {
        val schemaText = buildString {
            append(schema.actionId.replace('_', ' '))
            append(' ')
            append(schema.description)
            for (alias in schema.aliases) {
                append(' ')
                append(alias)
            }
        }.lowercase(Locale.ROOT)

        val schemaTokens = schemaText
            .replace(NON_WORD_REGEX, " ")
            .split(' ')
            .filter { it.length >= 2 && it !in STOP_WORDS }
            .toSet()
        if (schemaTokens.isEmpty()) return 0f

        val schemaPhonetics = schemaTokens.map { spellingCorrector.phoneticKey(it) }.toSet()

        var exactHits = 0
        var phoneticHits = 0
        for (tok in inputTokens) {
            if (tok in schemaTokens) {
                exactHits++
            }
        }
        for (pk in inputPhonetics) {
            if (pk in schemaPhonetics) {
                phoneticHits++
            }
        }

        val tokenPrecision = exactHits.toFloat() / inputTokens.size.toFloat()
        val phoneticPrecision = phoneticHits.toFloat() / inputPhonetics.size.coerceAtLeast(1).toFloat()

        val aliasBonus = schema.aliases.maxOfOrNull { alias ->
            val aliasTokens = alias.lowercase(Locale.ROOT)
                .replace(NON_WORD_REGEX, " ")
                .split(' ')
                .filter { it.length >= 2 && it !in STOP_WORDS }
                .toSet()
            if (aliasTokens.isNotEmpty() && inputTokens.containsAll(aliasTokens)) 0.25f else 0f
        } ?: 0f

        val combined = 0.55f * tokenPrecision + 0.30f * phoneticPrecision + aliasBonus
        return combined.coerceIn(0f, 0.90f)
    }

    companion object {
        const val MIN_SCORE = 0.72f
        const val MIN_MARGIN = 0.10f

        private val NON_WORD_REGEX = Regex("""[^a-z0-9\s]""")
        private val STOP_WORDS = setOf(
            "the", "a", "an", "to", "for", "of", "in", "my", "me", "is", "are",
            "please", "plz", "koro", "kore", "dao", "ta", "ti", "er", "amar",
        )
        private val BLOCKED_ID_FRAGMENTS = listOf(
            "UNINSTALL",
            "LOCK",
            "BACKUP",
            "ZIP",
            "FILE",
            "DELETE",
            "REMOVE",
            "SWIPE",
            "TAP",
            "INPUT_TEXT",
            "ELEMENT",
            "DISCONNECT",
        )
    }
}
