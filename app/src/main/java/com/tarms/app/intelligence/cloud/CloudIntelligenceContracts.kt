package com.tarms.app.intelligence.cloud

import com.tarms.app.intelligence.CommandIntentSchema
import kotlinx.serialization.json.JsonObject

/**
 * Configuration for optional, provider-independent cloud AI fallback.
 *
 * Security defaults:
 * - [enabled] defaults to `false` (strict offline-first behavior).
 * - Zero hardcoded API keys or vendor endpoints.
 * - Requires HTTPS unless running unit tests with an explicit internal override.
 */
data class CloudIntelligenceConfig(
    val enabled: Boolean = false,
    val endpointUrl: String = "",
    val apiKey: String = "",
    val providerName: String = "disabled",
    val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    val minOfflineConfidenceToSkipCloud: Float = DEFAULT_MIN_OFFLINE_CONFIDENCE,
    val maxRequestsPerMinute: Int = DEFAULT_MAX_REQUESTS_PER_MINUTE,
) {
    val isReady: Boolean
        get() = enabled && endpointUrl.isNotBlank() && apiKey.isNotBlank()

    fun hasHttpsEndpoint(): Boolean =
        endpointUrl.trim().startsWith("https://", ignoreCase = true)

    companion object {
        const val DEFAULT_TIMEOUT_MS = 5_000L
        const val DEFAULT_MIN_OFFLINE_CONFIDENCE = 0.72f
        const val DEFAULT_MAX_REQUESTS_PER_MINUTE = 10
    }
}

/**
 * Minimal cloud prompt contract enforcing strict privacy isolation.
 *
 * Contains ONLY the normalized/raw single command text, its detected language tag,
 * and the controlled intent whitelist. NEVER contains chat IDs, contacts, SMS,
 * files, location, diagnostics, or command history.
 */
data class CloudCommandRequest(
    val commandText: String,
    val detectedLanguageTag: String,
    val allowedIntents: List<String> = CommandIntentSchema.ALLOWED_INTENTS.toList(),
)

/**
 * Raw structured response parsed from a cloud provider before local schema validation.
 */
data class CloudCommandResponse(
    val intent: String,
    val parameters: JsonObject,
    val languageTag: String,
    val confidence: Float,
    val requiresConfirmation: Boolean,
    val providerName: String,
)

/**
 * Exhaustive result union covering normal execution plus all required failure modes.
 */
sealed interface CloudProviderResult {
    data class Success(val command: CommandIntentSchema.ValidatedHybridCommand) : CloudProviderResult
    data object Disabled : CloudProviderResult
    data class InsecureEndpoint(val reason: String) : CloudProviderResult
    data class Timeout(val reason: String) : CloudProviderResult
    data class NetworkUnavailable(val reason: String) : CloudProviderResult
    data class Unauthorized(val httpCode: Int, val reason: String) : CloudProviderResult
    data class RateLimited(val reason: String) : CloudProviderResult
    data class ServerError(val httpCode: Int, val reason: String) : CloudProviderResult
    data class EmptyResponse(val reason: String) : CloudProviderResult
    data class MalformedResponse(val reason: String) : CloudProviderResult
    data class InvalidSchema(val reason: String) : CloudProviderResult
}

/**
 * Provider-independent contract for optional cloud-assisted command understanding.
 */
interface CloudCommandIntelligenceProvider {
    val isEnabled: Boolean
    val providerName: String
    suspend fun interpret(request: CloudCommandRequest): CloudProviderResult
}

/**
 * Default no-op offline implementation used whenever cloud intelligence is disabled.
 */
object DisabledCloudCommandIntelligenceProvider : CloudCommandIntelligenceProvider {
    override val isEnabled: Boolean = false
    override val providerName: String = "disabled"
    override suspend fun interpret(request: CloudCommandRequest): CloudProviderResult =
        CloudProviderResult.Disabled
}
