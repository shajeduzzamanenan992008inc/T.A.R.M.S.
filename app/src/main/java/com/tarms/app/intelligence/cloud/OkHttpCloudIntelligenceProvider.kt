package com.tarms.app.intelligence.cloud

import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.CommandIntentSchema
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.ArrayDeque
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Optional HTTPS-only, provider-independent cloud fallback client.
 *
 * Guarantees:
 * - Disabled by default (returns [CloudProviderResult.Disabled] immediately with zero network traffic).
 * - Rejects plaintext `http://` endpoints unless [allowInsecureForTests] is explicitly set for local unit tests.
 * - Enforces a minimal privacy payload (`command`, `language`, `allowed_intents` only).
 * - Enforces sliding-window local rate limiting, strict timeout, secret redaction, and
 *   local [CommandIntentSchema] validation on every response.
 */
@Singleton
class OkHttpCloudIntelligenceProvider internal constructor(
    private val config: CloudIntelligenceConfig,
    private val baseClient: OkHttpClient,
    private val json: Json,
    private val securityValidator: SecurityValidator,
    private val timeProvider: TimeProvider,
    private val allowInsecureForTests: Boolean,
) : CloudCommandIntelligenceProvider {

    @Inject
    constructor(
        config: CloudIntelligenceConfig,
        baseClient: OkHttpClient,
        json: Json,
        securityValidator: SecurityValidator,
        timeProvider: TimeProvider,
    ) : this(
        config = config,
        baseClient = baseClient,
        json = json,
        securityValidator = securityValidator,
        timeProvider = timeProvider,
        allowInsecureForTests = false,
    )

    override val isEnabled: Boolean
        get() = config.isReady

    override val providerName: String
        get() = config.providerName

    private val rateLock = Any()
    private val requestTimestamps = ArrayDeque<Long>()

    private val client: OkHttpClient by lazy {
        val timeout = config.timeoutMs.coerceIn(500L, 15_000L)
        baseClient.newBuilder()
            .connectTimeout(timeout, TimeUnit.MILLISECONDS)
            .readTimeout(timeout, TimeUnit.MILLISECONDS)
            .writeTimeout(timeout, TimeUnit.MILLISECONDS)
            .build()
    }

    override suspend fun interpret(request: CloudCommandRequest): CloudProviderResult {
        if (!config.isReady) {
            return CloudProviderResult.Disabled
        }
        val endpoint = config.endpointUrl.trim()
        if (!allowInsecureForTests && !endpoint.startsWith("https://", ignoreCase = true)) {
            return CloudProviderResult.InsecureEndpoint("Cloud endpoint must use HTTPS.")
        }
        if (!allowLocalRateLimit()) {
            return CloudProviderResult.RateLimited("Local cloud fallback rate limit exceeded (${config.maxRequestsPerMinute}/min).")
        }

        val payload = buildMinimalPayloadJson(request)
        val httpRequest = try {
            Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${config.apiKey}")
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
        } catch (e: IllegalArgumentException) {
            return CloudProviderResult.InsecureEndpoint(redact(e.message ?: "Invalid cloud endpoint URL."))
        }

        return withContext(Dispatchers.IO) {
            try {
                client.newCall(httpRequest).execute().use { response ->
                    val code = response.code
                    when (code) {
                        401, 403 -> return@withContext CloudProviderResult.Unauthorized(
                            httpCode = code,
                            reason = "Cloud provider rejected credentials (HTTP $code).",
                        )
                        429 -> return@withContext CloudProviderResult.RateLimited(
                            reason = "Cloud provider rate limited request (HTTP 429).",
                        )
                        in 500..599 -> return@withContext CloudProviderResult.ServerError(
                            httpCode = code,
                            reason = "Cloud provider temporary failure (HTTP $code).",
                        )
                        !in 200..299 -> return@withContext CloudProviderResult.ServerError(
                            httpCode = code,
                            reason = "Cloud provider returned unexpected HTTP $code.",
                        )
                    }

                    val body = response.body?.string().orEmpty().trim()
                    if (body.isEmpty()) {
                        return@withContext CloudProviderResult.EmptyResponse("Cloud provider returned an empty body.")
                    }
                    parseAndValidateResponse(body, request.detectedLanguageTag)
                }
            } catch (e: SocketTimeoutException) {
                CloudProviderResult.Timeout(redact(e.message ?: "Cloud request timed out."))
            } catch (e: IOException) {
                CloudProviderResult.NetworkUnavailable(redact(e.message ?: "Network unavailable for cloud fallback."))
            } catch (e: Exception) {
                CloudProviderResult.MalformedResponse(redact(e.message ?: "Unexpected cloud fallback error."))
            }
        }
    }

    internal fun buildMinimalPayloadJson(request: CloudCommandRequest): String {
        // Guarantee only whitelisted intents and minimal command text are serialized.
        val safeIntents = request.allowedIntents.filter { it in CommandIntentSchema.ALLOWED_INTENTS }
        val sanitizedText = securityValidator.redactSecrets(request.commandText).take(MAX_COMMAND_CHARS)
        val obj = buildJsonObject {
            put("command", sanitizedText)
            put("language", request.detectedLanguageTag.take(16))
            put(
                "allowed_intents",
                JsonArray(safeIntents.map { JsonPrimitive(it) }),
            )
        }
        return json.encodeToString(JsonObject.serializer(), obj)
    }

    private fun parseAndValidateResponse(rawBody: String, fallbackLang: String): CloudProviderResult {
        val root = try {
            json.parseToJsonElement(rawBody) as? JsonObject
        } catch (_: Exception) {
            null
        } ?: return CloudProviderResult.MalformedResponse("Cloud response is not a valid JSON object.")

        val intent = (root["intent"] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.trim()
        if (intent.isNullOrEmpty()) {
            return CloudProviderResult.MalformedResponse("Cloud response is missing required string field 'intent'.")
        }

        val parameters = when (val paramEl = root["parameters"]) {
            null -> JsonObject(emptyMap())
            is JsonObject -> paramEl
            else -> return CloudProviderResult.MalformedResponse("Cloud response field 'parameters' must be a JSON object.")
        }

        val language = (root["language"] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.trim()
            ?.takeIf { it.isNotEmpty() } ?: fallbackLang

        val confidence = (root["confidence"] as? JsonPrimitive)?.floatOrNull
            ?: return CloudProviderResult.MalformedResponse("Cloud response is missing numeric field 'confidence'.")

        val requiresConfirmation = (root["requires_confirmation"] as? JsonPrimitive)?.booleanOrNull ?: false

        return when (
            val validated = CommandIntentSchema.validateAndConvert(
                intentRaw = intent,
                parameters = parameters,
                languageTag = language,
                confidence = confidence,
                requestedConfirmation = requiresConfirmation,
            )
        ) {
            is CommandIntentSchema.SchemaValidationResult.Accepted -> CloudProviderResult.Success(validated.command)
            is CommandIntentSchema.SchemaValidationResult.Rejected -> CloudProviderResult.InvalidSchema(validated.reason)
        }
    }

    private fun allowLocalRateLimit(): Boolean {
        val maxPerMin = config.maxRequestsPerMinute.coerceAtLeast(1)
        val now = timeProvider.nowEpochMs()
        val windowStart = now - 60_000L
        synchronized(rateLock) {
            while (requestTimestamps.isNotEmpty() && requestTimestamps.first() < windowStart) {
                requestTimestamps.removeFirst()
            }
            if (requestTimestamps.size >= maxPerMin) {
                return false
            }
            requestTimestamps.addLast(now)
            return true
        }
    }

    private fun redact(message: String): String {
        val secretRedacted = if (config.apiKey.isNotBlank()) {
            message.replace(config.apiKey, "[REDACTED_CLOUD_KEY]")
        } else {
            message
        }
        return securityValidator.redactSecrets(secretRedacted)
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val MAX_COMMAND_CHARS = 240
    }
}
