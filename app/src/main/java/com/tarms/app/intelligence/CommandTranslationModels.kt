package com.tarms.app.intelligence

import kotlinx.serialization.Serializable

/**
 * Detected or hinted language for a natural-language command.
 * Supports English, Bangla (Bengali script), and Banglish (Romanized Bangla).
 */
@Serializable
enum class CommandLanguageHint {
    AUTO,
    ENGLISH,
    BANGLA,
    BANGLISH,
}

@Serializable
enum class ParameterType {
    INTEGER_PERCENT,
    INTEGER_SECONDS,
    INTEGER_COORDINATE,
    STRING,
    BOOLEAN_TOGGLE,
    SCROLL_DIRECTION,
}

@Serializable
data class ActionParameterSpec(
    val name: String,
    val type: ParameterType,
    val required: Boolean = false,
    val minInt: Int? = null,
    val maxInt: Int? = null,
    val allowedValues: Set<String> = emptySet(),
    val description: String = "",
)

/**
 * Public, non-sensitive action definition provided to the isolated AI command translator.
 * Contains zero device state, zero user PII, and zero private app/file inventories.
 */
@Serializable
data class ActionSchema(
    val actionId: String,
    val category: String,
    val description: String,
    val parameters: List<ActionParameterSpec> = emptyList(),
    val aliases: List<String> = emptyList(),
)

/**
 * Strictly isolated AI translator input contract.
 * Enforces the privacy boundary: ONLY raw command text, public action schemas,
 * and a minimal language hint may enter the AI layer.
 */
data class CommandTranslationInput(
    val commandText: String,
    val supportedActions: List<ActionSchema>,
    val languageHint: CommandLanguageHint = CommandLanguageHint.AUTO,
)

@Serializable
data class StructuredCommand(
    val actionId: String,
    val parameters: Map<String, String> = emptyMap(),
    val confidence: Float,
    val detectedLanguage: CommandLanguageHint,
    val normalizedCommand: String,
    val parserSource: String,
)

sealed interface CommandTranslationOutcome {
    data class Translated(val command: StructuredCommand) : CommandTranslationOutcome

    data class ClarificationNeeded(
        val question: String,
        val candidateActions: List<String>,
        val normalizedCommand: String,
    ) : CommandTranslationOutcome

    data class RejectedSecurity(
        val reason: String,
        val code: String = "SECURITY_POLICY_BLOCKED",
    ) : CommandTranslationOutcome

    data class Unsupported(
        val reason: String,
        val normalizedCommand: String,
    ) : CommandTranslationOutcome
}

/**
 * Pure translation boundary: transforms natural-language commands into
 * structured, allowlisted action intents without accessing device or private data.
 */
interface AiCommandTranslator {
    fun translate(input: CommandTranslationInput): CommandTranslationOutcome
}

/**
 * Optional local semantic/ML scoring extension point (must also remain 100% offline
 * and isolated from device data). Deterministic parser validates and falls back safely.
 */
interface SemanticCommandScorer {
    fun score(
        normalizedText: String,
        detectedLanguage: CommandLanguageHint,
        supportedActions: List<ActionSchema>,
    ): StructuredCommand?
}

object NoOpSemanticCommandScorer : SemanticCommandScorer {
    override fun score(
        normalizedText: String,
        detectedLanguage: CommandLanguageHint,
        supportedActions: List<ActionSchema>,
    ): StructuredCommand? = null
}
