package com.tarms.app.networking

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.config.AppConfig
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.BackendTelegramConnectRequestDto
import com.tarms.app.networking.dto.BackendTelegramConnectResponseDto
import com.tarms.app.networking.dto.BackendTelegramDisconnectRequestDto
import com.tarms.app.networking.dto.BackendTelegramVerifyRequestDto
import com.tarms.app.networking.dto.SendChatActionRequestDto
import com.tarms.app.networking.dto.TelegramApiResponse
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

data class VerifiedTelegramDetails(
    val botId: Long,
    val botUsername: String,
    val botDisplayName: String,
    val chatTitle: String,
    val chatType: String,
    val mode: TelegramConnectionMode,
    val backendProxyToken: String = "",
)

interface TelegramVerificationService {
    suspend fun verifyAndTestConnection(
        botToken: String,
        chatId: String,
        backendBaseUrl: String,
    ): AppResult<VerifiedTelegramDetails>

    suspend fun verifyDirectHttpsConnection(
        botToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails> = verifyAndTestConnection(botToken, chatId, "")

    suspend fun verifyBackendConnection(
        backendBaseUrl: String,
        connectionToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails>

    suspend fun notifyBackendDisconnect(
        backendBaseUrl: String,
        connectionToken: String,
        reason: String,
    )
}

@Singleton
class DefaultTelegramVerificationService @Inject constructor(
    private val backendApi: TarmsBackendApi,
    private val telegramBotApi: TelegramBotApi,
    private val validator: SecurityValidator,
    private val json: Json,
) : TelegramVerificationService {

    internal var telegramApiBaseUrl: String = TELEGRAM_API_BASE_URL

    /** Additional attempts made when a verification fails for a transient transport reason. */
    internal var maxTransientRetries: Int = 1

    /** Base backoff between transient retries; grows linearly per attempt. */
    internal var transientRetryDelayMs: Long = 400L

    override suspend fun verifyAndTestConnection(
        botToken: String,
        chatId: String,
        backendBaseUrl: String,
    ): AppResult<VerifiedTelegramDetails> {
        val cleanBackend = backendBaseUrl.trim().trimEnd('/')
        return if (cleanBackend.isNotEmpty()) {
            verifyViaBackendProxy(cleanBackend, botToken, chatId)
        } else {
            verifyViaDirectHttps(botToken, chatId)
        }
    }

    override suspend fun verifyDirectHttpsConnection(
        botToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails> = verifyViaDirectHttps(botToken, chatId)

    override suspend fun verifyBackendConnection(
        backendBaseUrl: String,
        connectionToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails> {
        val cleanBackend = backendBaseUrl.trim().trimEnd('/')
        if (cleanBackend.isEmpty()) {
            return AppResult.Failure(
                code = "BACKEND_PROXY_NOT_CONFIGURED",
                message = "HTTPS backend proxy URL is no longer configured. Reconnect or restore the proxy endpoint.",
            )
        }
        val check = validator.validateHttpsEndpoint(cleanBackend)
        if (check is ValidationResult.Invalid) {
            return AppResult.Failure(check.code, check.reason)
        }
        if (connectionToken.isBlank()) {
            return AppResult.Failure(
                code = "TOKEN_REVOKED_OR_UNAUTHORIZED",
                message = "Stored backend connection token is missing. Reconnect your Telegram bot.",
            )
        }
        return try {
            val response = backendApi.verifyTelegramConnection(
                url = "$cleanBackend/v1/telegram/verify",
                request = BackendTelegramVerifyRequestDto(
                    connectionToken = connectionToken,
                    chatId = chatId,
                    clientProtocolVersion = AppConfig.CLIENT_PROTOCOL_VERSION,
                ),
            )
            mapBackendVerifyResponse(response, fallbackToken = connectionToken)
        } catch (e: Exception) {
            mapNetworkException(e)
        }
    }

    override suspend fun notifyBackendDisconnect(
        backendBaseUrl: String,
        connectionToken: String,
        reason: String,
    ) {
        val cleanBackend = backendBaseUrl.trim().trimEnd('/')
        if (cleanBackend.isEmpty() || connectionToken.isBlank()) return
        if (validator.validateHttpsEndpoint(cleanBackend) !is ValidationResult.Valid) return
        try {
            backendApi.disconnectTelegram(
                url = "$cleanBackend/v1/telegram/disconnect",
                request = BackendTelegramDisconnectRequestDto(
                    connectionToken = connectionToken,
                    reason = reason,
                ),
            )
        } catch (_: Exception) {
            // Local credential cleanup always proceeds even if remote server is unreachable.
        }
    }

    private suspend fun verifyViaBackendProxy(
        backendBaseUrl: String,
        botToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails> = retryTransientFailures {
        attemptBackendProxy(backendBaseUrl, botToken, chatId)
    }

    private suspend fun attemptBackendProxy(
        backendBaseUrl: String,
        botToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails> {
        val check = validator.validateHttpsEndpoint(backendBaseUrl)
        if (check is ValidationResult.Invalid) {
            return AppResult.Failure(check.code, check.reason)
        }
        return try {
            val response = backendApi.connectTelegram(
                url = "$backendBaseUrl/v1/telegram/connect",
                request = BackendTelegramConnectRequestDto(
                    botToken = botToken,
                    chatId = chatId,
                    clientProtocolVersion = AppConfig.CLIENT_PROTOCOL_VERSION,
                ),
            )
            mapBackendVerifyResponse(response, fallbackToken = "")
        } catch (e: Exception) {
            mapNetworkException(e)
        }
    }

    private fun mapBackendVerifyResponse(
        response: Response<BackendTelegramConnectResponseDto>,
        fallbackToken: String,
    ): AppResult<VerifiedTelegramDetails> {
        val body = response.body()
        if (response.isSuccessful && body != null && body.verified) {
            val tokenToUse = body.connectionToken.ifBlank { fallbackToken }
            if (tokenToUse.isBlank()) {
                return AppResult.Failure(
                    code = "BACKEND_TOKEN_MISSING",
                    message = "Backend proxy verified the bot but did not return a valid session token.",
                )
            }
            return AppResult.Success(
                VerifiedTelegramDetails(
                    botId = body.botId,
                    botUsername = body.botUsername.ifBlank { "verified_bot" },
                    botDisplayName = body.botDisplayName.ifBlank { "T.A.R.M.S. Bot" },
                    chatTitle = body.chatTitle.ifBlank { "Authorized Chat" },
                    chatType = body.chatType.ifBlank { "private" },
                    mode = TelegramConnectionMode.BACKEND_PROXY,
                    backendProxyToken = tokenToUse,
                ),
            )
        }
        val errorMsg = body?.message?.takeIf { it.isNotBlank() }
            ?: extractBackendErrorMessage(response)
            ?: "Backend proxy rejected Telegram verification (HTTP ${response.code()})."
        val safeMsg = validator.redactSecrets(errorMsg)
        val isRevoked = response.code() == 401 || response.code() == 403 || (body != null && !body.verified && response.isSuccessful)
        return AppResult.Failure(
            code = if (isRevoked) "TOKEN_REVOKED_OR_UNAUTHORIZED" else "PROXY_VERIFICATION_FAILED",
            message = safeMsg,
        )
    }

    private fun extractBackendErrorMessage(
        response: Response<BackendTelegramConnectResponseDto>,
    ): String? {
        val errorJson = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        } ?: return null
        if (errorJson.isBlank()) return null
        return try {
            json.decodeFromString<BackendTelegramConnectResponseDto>(errorJson).message.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun verifyViaDirectHttps(
        botToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails> = retryTransientFailures {
        attemptDirectHttps(botToken, chatId)
    }

    private suspend fun attemptDirectHttps(
        botToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails> {
        val base = telegramApiBaseUrl.trimEnd('/')
        return try {
            // 1. Verify bot identity via Telegram getMe
            val meResponse = telegramBotApi.getMe("$base/bot$botToken/getMe")
            val meBody = meResponse.body()
            if (!meResponse.isSuccessful || meBody == null || !meBody.ok || meBody.result == null) {
                val code = meResponse.code()
                return if (code == 401 || code == 404) {
                    AppResult.Failure(
                        code = "TOKEN_REVOKED_OR_INVALID",
                        message = "Telegram rejected the Bot Token (HTTP $code). Verify or regenerate the token in @BotFather.",
                    )
                } else {
                    val detail = extractTelegramErrorDescription(meResponse, meBody?.description)
                    AppResult.Failure(
                        code = if (code >= 500) SERVER_ERROR_CODE else "TELEGRAM_GETME_FAILED",
                        message = detail.ifBlank {
                            "Failed to verify bot with Telegram getMe (HTTP $code)."
                        },
                    )
                }
            }
            val botUser = meBody.result
            if (!botUser.isBot) {
                return AppResult.Failure(
                    code = "NOT_A_BOT_ACCOUNT",
                    message = "The verified Telegram account is not marked as a bot.",
                )
            }

            // 2. Verify Chat ID accessibility via Telegram getChat
            val chatResponse = telegramBotApi.getChat("$base/bot$botToken/getChat", chatId)
            val chatBody = chatResponse.body()
            if (!chatResponse.isSuccessful || chatBody == null || !chatBody.ok || chatBody.result == null) {
                val code = chatResponse.code()
                val detail = extractTelegramErrorDescription(chatResponse, chatBody?.description)
                return AppResult.Failure(
                    code = if (code == 401) "TOKEN_REVOKED_OR_INVALID" else "CHAT_INACCESSIBLE",
                    message = if (code == 401) {
                        "Telegram Bot Token was revoked or unauthorized."
                    } else if (detail.isNotBlank()) {
                        "Chat ID verification failed: $detail"
                    } else {
                        "Chat ID is unreachable (HTTP $code). Open the bot in Telegram and tap Start, or add it to the target group."
                    },
                )
            }
            val chat = chatBody.result

            // 3. Safe non-intrusive communication test via sendChatAction("typing")
            val actionResponse = telegramBotApi.sendChatAction(
                url = "$base/bot$botToken/sendChatAction",
                request = SendChatActionRequestDto(chatId = chatId, action = "typing"),
            )
            val actionBody = actionResponse.body()
            if (!actionResponse.isSuccessful || actionBody == null || !actionBody.ok) {
                val code = actionResponse.code()
                val detail = extractTelegramErrorDescription(actionResponse, actionBody?.description)
                return AppResult.Failure(
                    code = if (code == 401) "TOKEN_REVOKED_OR_INVALID" else "COMMUNICATION_TEST_FAILED",
                    message = if (detail.isNotBlank()) {
                        "Bot cannot communicate with this chat: $detail"
                    } else {
                        "Safe communication test failed (HTTP $code). Ensure the bot has permission to send messages to this chat."
                    },
                )
            }

            val resolvedTitle = chat.title
                ?: chat.username?.let { "@$it" }
                ?: chat.firstName
                ?: "Verified Chat"

            AppResult.Success(
                VerifiedTelegramDetails(
                    botId = botUser.id,
                    botUsername = botUser.username ?: "bot_${botUser.id}",
                    botDisplayName = botUser.firstName.ifBlank { "T.A.R.M.S. Bot" },
                    chatTitle = resolvedTitle,
                    chatType = chat.type.ifBlank { "private" },
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        } catch (e: Exception) {
            mapNetworkException(e)
        }
    }

    private fun <T> extractTelegramErrorDescription(
        response: Response<TelegramApiResponse<T>>,
        bodyDescription: String?,
    ): String {
        val raw = bodyDescription?.takeIf { it.isNotBlank() } ?: run {
            val errorJson = try {
                response.errorBody()?.string()
            } catch (_: Exception) {
                null
            }
            if (errorJson.isNullOrBlank()) {
                ""
            } else {
                try {
                    json.decodeFromString<TelegramApiResponse<Unit>>(errorJson).description.orEmpty()
                } catch (_: Exception) {
                    ""
                }
            }
        }
        return validator.redactSecrets(raw)
    }

    private fun mapNetworkException(e: Exception): AppResult.Failure {
        val safeMessage = when (e) {
            is SocketTimeoutException -> "Connection timed out while contacting Telegram verification service."
            is UnknownHostException -> "Unable to resolve verification host. Check internet connectivity."
            is IOException -> validator.redactSecrets(
                e.message ?: "HTTPS network failure during verification.",
            )
            else -> validator.redactSecrets(
                e.message ?: "Unexpected verification error.",
            )
        }
        return AppResult.Failure(
            code = NETWORK_FAILURE_CODE,
            message = safeMessage,
            cause = e,
        )
    }

    /**
     * Retries only transient transport failures (timeouts, DNS, dropped connections).
     * Telegram rejections (invalid token, inaccessible chat, HTTP 4xx) are never retried and
     * are reported to the user immediately.
     */
    private suspend fun retryTransientFailures(
        block: suspend () -> AppResult<VerifiedTelegramDetails>,
    ): AppResult<VerifiedTelegramDetails> {
        var attempt = 0
        var result = block()
        while (attempt < maxTransientRetries) {
            val failure = result as? AppResult.Failure ?: break
            if (failure.code !in TRANSIENT_FAILURE_CODES) break
            attempt++
            delay(transientRetryDelayMs * attempt)
            result = block()
        }
        return result
    }

    private companion object {
        const val TELEGRAM_API_BASE_URL = "https://api.telegram.org"
        const val NETWORK_FAILURE_CODE = "NETWORK_VERIFICATION_FAILED"
        const val SERVER_ERROR_CODE = "TELEGRAM_SERVER_ERROR"
        val TRANSIENT_FAILURE_CODES = setOf(NETWORK_FAILURE_CODE, SERVER_ERROR_CODE)
    }
}
