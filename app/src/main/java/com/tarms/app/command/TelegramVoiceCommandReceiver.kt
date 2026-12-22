package com.tarms.app.command

import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Configuration for optional, provider-independent HTTPS speech-to-text transcription
 * of incoming Telegram voice notes and audio messages.
 *
 * Security defaults:
 * - [enabled] defaults to `false` (strict local-only behavior; zero audio uploaded unless configured).
 * - Zero hardcoded API keys or vendor endpoints.
 * - Requires HTTPS unless running local unit tests with an explicit internal override.
 */
data class TelegramVoiceTranscriberConfig(
    val enabled: Boolean = false,
    val endpointUrl: String = "",
    val apiKey: String = "",
    val model: String = "whisper-1",
    val languageHint: String = "",
    val providerName: String = "disabled",
    val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    val maxDurationSeconds: Int = DEFAULT_MAX_DURATION_SECONDS,
    val maxFileBytes: Long = DEFAULT_MAX_FILE_BYTES,
) {
    val isReady: Boolean
        get() = enabled && endpointUrl.isNotBlank() && apiKey.isNotBlank()

    fun hasHttpsEndpoint(): Boolean =
        endpointUrl.trim().startsWith("https://", ignoreCase = true)

    companion object {
        const val DEFAULT_TIMEOUT_MS = 15_000L
        const val DEFAULT_MAX_DURATION_SECONDS = 60
        const val DEFAULT_MAX_FILE_BYTES = 2L * 1024L * 1024L // 2 MB cap
    }
}

/**
 * Bounded in-memory voice/audio payload downloaded strictly for an authorized owner.
 */
data class TelegramVoicePayload(
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String,
    val durationSeconds: Int,
    val languageHint: String? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TelegramVoicePayload) return false
        return bytes.contentEquals(other.bytes) &&
            fileName == other.fileName &&
            mimeType == other.mimeType &&
            durationSeconds == other.durationSeconds &&
            languageHint == other.languageHint
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + durationSeconds
        result = 31 * result + (languageHint?.hashCode() ?: 0)
        return result
    }
}

sealed interface TelegramVoiceTranscriptionResult {
    data class Transcribed(val text: String, val providerName: String) : TelegramVoiceTranscriptionResult
    data object Disabled : TelegramVoiceTranscriptionResult
    data class InsecureEndpoint(val reason: String) : TelegramVoiceTranscriptionResult
    data class EmptyTranscript(val reason: String) : TelegramVoiceTranscriptionResult
    data class RejectedPayload(val reason: String) : TelegramVoiceTranscriptionResult
    data class Timeout(val reason: String) : TelegramVoiceTranscriptionResult
    data class NetworkError(val reason: String) : TelegramVoiceTranscriptionResult
    data class ApiError(val httpCode: Int, val reason: String) : TelegramVoiceTranscriptionResult
}

interface TelegramVoiceTranscriber {
    val isEnabled: Boolean
    val providerName: String
    suspend fun transcribe(payload: TelegramVoicePayload): TelegramVoiceTranscriptionResult
}

object DisabledTelegramVoiceTranscriber : TelegramVoiceTranscriber {
    override val isEnabled: Boolean = false
    override val providerName: String = "disabled"
    override suspend fun transcribe(payload: TelegramVoicePayload): TelegramVoiceTranscriptionResult =
        TelegramVoiceTranscriptionResult.Disabled
}

/**
 * HTTPS-only OpenAI/Whisper-compatible multipart `/audio/transcriptions` client.
 * Never embeds credentials, never follows plaintext HTTP endpoints in production,
 * and redacts secrets from every error path.
 */
@Singleton
class OkHttpTelegramVoiceTranscriber internal constructor(
    private val config: TelegramVoiceTranscriberConfig,
    private val baseClient: OkHttpClient,
    private val json: Json,
    private val securityValidator: SecurityValidator,
    private val allowInsecureForTests: Boolean,
) : TelegramVoiceTranscriber {

    @Inject
    constructor(
        config: TelegramVoiceTranscriberConfig,
        baseClient: OkHttpClient,
        json: Json,
        securityValidator: SecurityValidator,
    ) : this(
        config = config,
        baseClient = baseClient,
        json = json,
        securityValidator = securityValidator,
        allowInsecureForTests = false,
    )

    override val isEnabled: Boolean
        get() = config.isReady

    override val providerName: String
        get() = config.providerName

    private val client: OkHttpClient by lazy {
        val timeout = config.timeoutMs.coerceIn(1_000L, 30_000L)
        baseClient.newBuilder()
            .connectTimeout(timeout, TimeUnit.MILLISECONDS)
            .readTimeout(timeout, TimeUnit.MILLISECONDS)
            .writeTimeout(timeout, TimeUnit.MILLISECONDS)
            .build()
    }

    override suspend fun transcribe(payload: TelegramVoicePayload): TelegramVoiceTranscriptionResult {
        if (!config.isReady) {
            return TelegramVoiceTranscriptionResult.Disabled
        }
        val endpoint = config.endpointUrl.trim()
        if (!allowInsecureForTests && !endpoint.startsWith("https://", ignoreCase = true)) {
            return TelegramVoiceTranscriptionResult.InsecureEndpoint("Transcription endpoint must use HTTPS.")
        }
        if (payload.bytes.isEmpty()) {
            return TelegramVoiceTranscriptionResult.RejectedPayload("Voice message payload is empty.")
        }
        if (payload.bytes.size.toLong() > config.maxFileBytes) {
            return TelegramVoiceTranscriptionResult.RejectedPayload("Voice message exceeds the ${config.maxFileBytes / 1024} KB limit.")
        }

        val mediaType = runCatching { payload.mimeType.ifBlank { "audio/ogg" }.toMediaType() }
            .getOrElse { "audio/ogg".toMediaType() }
        val multipartBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                name = "file",
                filename = payload.fileName.ifBlank { "voice.ogg" },
                body = payload.bytes.toRequestBody(mediaType),
            )
            .addFormDataPart("model", config.model.ifBlank { "whisper-1" })
            .addFormDataPart("response_format", "json")

        val hint = payload.languageHint?.takeIf { it.isNotBlank() } ?: config.languageHint.takeIf { it.isNotBlank() }
        if (hint != null) {
            multipartBuilder.addFormDataPart("language", hint)
        }

        val request = try {
            Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${config.apiKey}")
                .header("Accept", "application/json")
                .post(multipartBuilder.build())
                .build()
        } catch (e: IllegalArgumentException) {
            return TelegramVoiceTranscriptionResult.InsecureEndpoint(
                redact(e.message ?: "Invalid transcription endpoint URL."),
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                client.newCall(request).execute().use { response ->
                    val code = response.code
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext TelegramVoiceTranscriptionResult.ApiError(
                            httpCode = code,
                            reason = "Transcription service returned HTTP $code.",
                        )
                    }
                    val parsedText = runCatching {
                        json.parseToJsonElement(rawBody).jsonObject["text"]?.jsonPrimitive?.contentOrNull
                    }.getOrNull()?.trim().orEmpty()

                    if (parsedText.isEmpty()) {
                        TelegramVoiceTranscriptionResult.EmptyTranscript("No speech text returned by transcriber.")
                    } else {
                        TelegramVoiceTranscriptionResult.Transcribed(
                            text = parsedText.take(MAX_TRANSCRIPT_LENGTH),
                            providerName = config.providerName,
                        )
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (t: SocketTimeoutException) {
                TelegramVoiceTranscriptionResult.Timeout(redact(t.message ?: "Transcription request timed out."))
            } catch (io: IOException) {
                TelegramVoiceTranscriptionResult.NetworkError(redact(io.message ?: "Network error during transcription."))
            }
        }
    }

    private fun redact(value: String): String =
        securityValidator.redactSecrets(value)
            .replace(config.apiKey.ifBlank { "\u0000" }, "[REDACTED]")

    private companion object {
        const val MAX_TRANSCRIPT_LENGTH = 500
    }
}

sealed interface VoiceReceiveResult {
    data class Transcribed(
        val text: String,
        val durationSeconds: Int,
        val providerName: String,
    ) : VoiceReceiveResult

    data class TranscriberDisabled(val durationSeconds: Int) : VoiceReceiveResult
    data class EmptySpeech(val durationSeconds: Int) : VoiceReceiveResult
    data class ValidationRejected(val reason: String, val durationSeconds: Int) : VoiceReceiveResult
    data class DownloadFailed(val reason: String, val durationSeconds: Int) : VoiceReceiveResult
    data class TranscriptionFailed(val reason: String, val durationSeconds: Int) : VoiceReceiveResult
}

/**
 * Authorized Telegram voice/audio command receiver.
 *
 * Responsibilities:
 * - Short-circuits with [VoiceReceiveResult.TranscriberDisabled] when transcription is disabled (zero network calls).
 * - Enforces duration, file-size, and relative `file_path` safety checks (no path traversal or unbounded RAM reads).
 * - Downloads audio via Telegram `getFile` + `/file/bot<token>/<filePath>` using a strict byte ceiling.
 * - Delegates transcription to the pluggable [TelegramVoiceTranscriber] contract so the caller routes
 *   finalized text directly into the single authoritative [CommandPipeline].
 */
@Singleton
class TelegramVoiceCommandReceiver @Inject constructor(
    private val telegramBotApi: TelegramBotApi,
    private val voiceTranscriber: TelegramVoiceTranscriber,
    private val config: TelegramVoiceTranscriberConfig,
    private val securityValidator: SecurityValidator,
) {

    val isTranscriberEnabled: Boolean
        get() = voiceTranscriber.isEnabled

    suspend fun receiveAndTranscribe(
        baseUrl: String,
        botToken: String,
        fileId: String,
        durationSeconds: Int,
        mimeType: String?,
        fileSize: Long?,
        fileName: String?,
        languageHint: String? = null,
    ): VoiceReceiveResult {
        if (!voiceTranscriber.isEnabled) {
            return VoiceReceiveResult.TranscriberDisabled(durationSeconds)
        }
        if (fileId.isBlank()) {
            return VoiceReceiveResult.ValidationRejected("Missing Telegram audio file ID.", durationSeconds)
        }
        if (durationSeconds < 0 || durationSeconds > config.maxDurationSeconds) {
            return VoiceReceiveResult.ValidationRejected(
                "Voice command duration (${durationSeconds}s) exceeds the ${config.maxDurationSeconds}s limit.",
                durationSeconds,
            )
        }
        if (fileSize != null && fileSize > config.maxFileBytes) {
            return VoiceReceiveResult.ValidationRejected(
                "Voice file exceeds the ${config.maxFileBytes / 1024} KB limit.",
                durationSeconds,
            )
        }

        val cleanBase = baseUrl.trimEnd('/')
        val fileMetaResponse = try {
            telegramBotApi.getFile(
                url = "$cleanBase/bot$botToken/getFile",
                fileId = fileId,
            )
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            return VoiceReceiveResult.DownloadFailed(
                securityValidator.redactSecrets(e.message ?: "Unable to request voice file metadata from Telegram."),
                durationSeconds,
            )
        }

        val fileDto = fileMetaResponse.body()?.result
        if (!fileMetaResponse.isSuccessful || fileMetaResponse.body()?.ok != true || fileDto == null) {
            return VoiceReceiveResult.DownloadFailed(
                "Telegram getFile failed (HTTP ${fileMetaResponse.code()}).",
                durationSeconds,
            )
        }
        val reportedSize = fileDto.fileSize
        if (reportedSize != null && reportedSize > config.maxFileBytes) {
            return VoiceReceiveResult.ValidationRejected(
                "Voice file exceeds the ${config.maxFileBytes / 1024} KB limit.",
                durationSeconds,
            )
        }
        val remotePath = fileDto.filePath?.trim().orEmpty()
        if (!isSafeTelegramFilePath(remotePath)) {
            return VoiceReceiveResult.ValidationRejected(
                "Telegram returned an invalid audio file path.",
                durationSeconds,
            )
        }

        val downloadResponse = try {
            telegramBotApi.downloadFile("$cleanBase/file/bot$botToken/$remotePath")
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            return VoiceReceiveResult.DownloadFailed(
                securityValidator.redactSecrets(e.message ?: "Unable to download voice file from Telegram."),
                durationSeconds,
            )
        }

        if (!downloadResponse.isSuccessful) {
            return VoiceReceiveResult.DownloadFailed(
                "Telegram voice file download failed (HTTP ${downloadResponse.code()}).",
                durationSeconds,
            )
        }
        val body = downloadResponse.body()
            ?: return VoiceReceiveResult.DownloadFailed("Telegram returned an empty audio response.", durationSeconds)

        val audioBytes = try {
            withContext(Dispatchers.IO) {
                body.use { responseBody ->
                    val contentLength = responseBody.contentLength()
                    if (contentLength > config.maxFileBytes) {
                        return@withContext null
                    }
                    readBoundedBytes(responseBody.byteStream(), config.maxFileBytes)
                }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            return VoiceReceiveResult.DownloadFailed(
                securityValidator.redactSecrets(e.message ?: "Failed while reading voice audio stream."),
                durationSeconds,
            )
        } ?: return VoiceReceiveResult.ValidationRejected(
            "Voice file exceeds the ${config.maxFileBytes / 1024} KB limit.",
            durationSeconds,
        )

        if (audioBytes.isEmpty()) {
            return VoiceReceiveResult.DownloadFailed("Downloaded voice note was empty.", durationSeconds)
        }

        val safeFileName = fileName?.takeIf { it.isNotBlank() }
            ?: remotePath.substringAfterLast('/').ifBlank { "voice.ogg" }
        val payload = TelegramVoicePayload(
            bytes = audioBytes,
            fileName = safeFileName,
            mimeType = mimeType?.takeIf { it.isNotBlank() } ?: inferMimeType(safeFileName),
            durationSeconds = durationSeconds,
            languageHint = languageHint,
        )

        return when (val result = voiceTranscriber.transcribe(payload)) {
            is TelegramVoiceTranscriptionResult.Transcribed -> VoiceReceiveResult.Transcribed(
                text = result.text,
                durationSeconds = durationSeconds,
                providerName = result.providerName,
            )
            TelegramVoiceTranscriptionResult.Disabled -> VoiceReceiveResult.TranscriberDisabled(durationSeconds)
            is TelegramVoiceTranscriptionResult.EmptyTranscript -> VoiceReceiveResult.EmptySpeech(durationSeconds)
            is TelegramVoiceTranscriptionResult.RejectedPayload -> VoiceReceiveResult.ValidationRejected(
                securityValidator.redactSecrets(result.reason),
                durationSeconds,
            )
            is TelegramVoiceTranscriptionResult.InsecureEndpoint -> VoiceReceiveResult.TranscriptionFailed(
                securityValidator.redactSecrets(result.reason),
                durationSeconds,
            )
            is TelegramVoiceTranscriptionResult.Timeout -> VoiceReceiveResult.TranscriptionFailed(
                securityValidator.redactSecrets(result.reason),
                durationSeconds,
            )
            is TelegramVoiceTranscriptionResult.NetworkError -> VoiceReceiveResult.TranscriptionFailed(
                securityValidator.redactSecrets(result.reason),
                durationSeconds,
            )
            is TelegramVoiceTranscriptionResult.ApiError -> VoiceReceiveResult.TranscriptionFailed(
                securityValidator.redactSecrets(result.reason),
                durationSeconds,
            )
        }
    }

    private fun isSafeTelegramFilePath(path: String): Boolean {
        if (path.isBlank()) return false
        if (path.startsWith("/") || path.contains("..") || path.contains("\\")) return false
        if (path.contains("?") || path.contains("#") || path.contains("://")) return false
        return SAFE_FILE_PATH_REGEX.matches(path)
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Long): ByteArray? {
        val buffer = ByteArray(8192)
        val output = ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                return null
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun inferMimeType(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
        "ogg", "oga", "opus" -> "audio/ogg"
        "mp3" -> "audio/mpeg"
        "m4a", "mp4" -> "audio/mp4"
        "wav" -> "audio/wav"
        "flac" -> "audio/flac"
        else -> "audio/ogg"
    }

    private companion object {
        val SAFE_FILE_PATH_REGEX = Regex("""^[A-Za-z0-9._/\-]+$""")
    }
}
