package com.tarms.app.networking

import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.SendChatActionRequestDto
import com.tarms.app.networking.dto.TelegramApiResponse
import com.tarms.app.security.validation.SecurityValidator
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
    val mode: TelegramConnectionMode = TelegramConnectionMode.DIRECT_HTTPS,
)

interface TelegramVerificationService {
    suspend fun verifyDirectHttpsConnection(
        botToken: String,
        chatId: String,
    ): AppResult<VerifiedTelegramDetails>
}

@Singleton
class DefaultTelegramVerificationService @Inject constructor(
    private val telegramBotApi: TelegramBotApi,
    private val validator: SecurityValidator,
    private val json: Json,
) : TelegramVerificationService {

    internal var telegramApiBaseUrl: String = TELEGRAM_API_BASE_URL

    /** Additional attempts made when a verification fails for a transient transport reason. */
    internal var maxTransientRetries: Int = 1

    /** Base backoff between transient retries; grows linearly per attempt. */
    internal var transientRetryDelayMs: Long = 400L

    override suspend fun verifyDirectHttpsConnection(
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
            is SocketTimeoutException -> "Connection timed out while contacting Telegram."
            is UnknownHostException -> "Unable to resolve api.telegram.org. Check internet connectivity."
            is IOException -> validator.redactSecrets(
                e.message ?: "HTTPS network failure during Telegram verification.",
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
