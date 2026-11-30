package com.tarms.app.networking

import com.tarms.app.networking.dto.BackendErrorDto
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedBackendError(
    val code: String,
    val message: String,
    val retryable: Boolean = false,
)

@Singleton
class BackendCallHelper @Inject constructor(
    private val json: Json,
    private val validator: SecurityValidator,
) {
    /**
     * Executes an idempotent HTTPS backend operation with bounded transient retry on I/O failures
     * or HTTP 502/503/504 responses. Auth/client errors (4xx) never retry automatically.
     */
    suspend fun <T> executeIdempotent(
        maxAttempts: Int = 2,
        initialBackoffMs: Long = 150L,
        call: suspend () -> Response<T>,
    ): Response<T> {
        var attempt = 0
        var backoff = initialBackoffMs
        var lastIo: IOException? = null
        while (attempt < maxAttempts) {
            attempt++
            try {
                val response = call()
                val code = response.code()
                if (code !in TRANSIENT_HTTP_CODES || attempt >= maxAttempts) {
                    return response
                }
            } catch (io: IOException) {
                lastIo = io
                if (attempt >= maxAttempts) {
                    throw io
                }
            }
            delay(backoff)
            backoff *= 2L
        }
        throw lastIo ?: IOException("Backend request failed after $maxAttempts attempts.")
    }

    fun <T> parseError(
        response: Response<T>,
        fallbackCode: String = "BACKEND_HTTP_${response.code()}",
        fallbackMessage: String = "Backend rejected request (HTTP ${response.code()}).",
    ): ParsedBackendError {
        val rawError = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        if (!rawError.isNullOrBlank()) {
            try {
                val dto = json.decodeFromString<BackendErrorDto>(rawError)
                val code = dto.code.ifBlank { fallbackCode }
                val msg = validator.redactSecrets(dto.message.ifBlank { fallbackMessage })
                return ParsedBackendError(code = code, message = msg, retryable = dto.retryable)
            } catch (_: Exception) {
            }
        }
        return ParsedBackendError(
            code = fallbackCode,
            message = validator.redactSecrets(fallbackMessage),
            retryable = response.code() in TRANSIENT_HTTP_CODES,
        )
    }

    private companion object {
        val TRANSIENT_HTTP_CODES = setOf(502, 503, 504)
    }
}
