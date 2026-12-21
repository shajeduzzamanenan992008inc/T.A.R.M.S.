package com.tarms.app.networking.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TelegramErrorParametersDto(
    @SerialName("retry_after")
    val retryAfter: Int? = null,
)

@Serializable
data class TelegramApiResponse<T>(
    val ok: Boolean = false,
    val result: T? = null,
    @SerialName("error_code")
    val errorCode: Int? = null,
    val description: String? = null,
    val parameters: TelegramErrorParametersDto? = null,
)

@Serializable
data class TelegramUserDto(
    val id: Long = 0L,
    @SerialName("is_bot")
    val isBot: Boolean = false,
    @SerialName("first_name")
    val firstName: String = "",
    val username: String? = null,
)

@Serializable
data class TelegramChatDto(
    val id: Long = 0L,
    val type: String = "",
    val title: String? = null,
    val username: String? = null,
    @SerialName("first_name")
    val firstName: String? = null,
)

@Serializable
data class SendChatActionRequestDto(
    @SerialName("chat_id")
    val chatId: String,
    val action: String = "typing",
)

@Serializable
data class SendMessageRequestDto(
    @SerialName("chat_id")
    val chatId: String,
    val text: String,
    @SerialName("reply_to_message_id")
    val replyToMessageId: Long? = null,
)

@Serializable
data class TelegramMessageDto(
    @SerialName("message_id")
    val messageId: Long = 0L,
    val chat: TelegramChatDto = TelegramChatDto(),
    val from: TelegramUserDto? = null,
    val text: String? = null,
    val date: Long = 0L,
)

@Serializable
data class TelegramUpdateDto(
    @SerialName("update_id")
    val updateId: Long = 0L,
    val message: TelegramMessageDto? = null,
)

@Serializable
data class SentTelegramMessageDto(
    @SerialName("message_id")
    val messageId: Long = 0L,
)

@Serializable
data class BackendTelegramConnectRequestDto(
    val botToken: String,
    val chatId: String,
    val clientProtocolVersion: String,
)

@Serializable
data class BackendTelegramConnectResponseDto(
    val verified: Boolean = false,
    val botId: Long = 0L,
    val botUsername: String = "",
    val botDisplayName: String = "",
    val chatTitle: String = "",
    val chatType: String = "",
    val connectionToken: String = "",
    val message: String = "",
)

@Serializable
data class BackendTelegramDisconnectRequestDto(
    val connectionToken: String,
    val reason: String,
)

@Serializable
data class BackendTelegramVerifyRequestDto(
    val connectionToken: String,
    val chatId: String,
    val clientProtocolVersion: String,
)
