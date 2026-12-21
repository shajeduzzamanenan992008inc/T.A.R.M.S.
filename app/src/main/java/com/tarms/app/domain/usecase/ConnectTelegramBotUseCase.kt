package com.tarms.app.domain.usecase

import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import javax.inject.Inject

class ConnectTelegramBotUseCase @Inject constructor(
    private val validator: SecurityValidator,
    private val telegramConnectionRepository: TelegramConnectionRepository,
) {
    suspend operator fun invoke(
        rawBotToken: String,
        rawChatId: String,
    ): AppResult<TelegramConnectionStatus.Connected> {
        val token = rawBotToken.trim()
        val chatId = rawChatId.trim()

        if (token.isEmpty() && chatId.isEmpty()) {
            return AppResult.Failure(
                code = "CREDENTIALS_EMPTY",
                message = "Enter your Telegram Bot Token and Chat ID to connect.",
            )
        }
        when (val tokenCheck = validator.validateTelegramBotToken(token)) {
            is ValidationResult.Invalid -> return AppResult.Failure(tokenCheck.code, tokenCheck.reason)
            ValidationResult.Valid -> Unit
        }
        when (val chatCheck = validator.validateTelegramChatId(chatId)) {
            is ValidationResult.Invalid -> return AppResult.Failure(chatCheck.code, chatCheck.reason)
            ValidationResult.Valid -> Unit
        }
        val botNumericId = token.substringBefore(':')
        if (chatId == botNumericId) {
            return AppResult.Failure(
                code = "CHAT_ID_IS_BOT_ID",
                message = "That Chat ID is the bot's own ID. Enter your personal Telegram User ID (e.g. from @userinfobot) or a group Chat ID (-100…), and tap Start in your bot chat first.",
            )
        }
        return telegramConnectionRepository.connect(token, chatId)
    }
}
