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
data class InlineKeyboardButtonDto(
    val text: String,
    @SerialName("callback_data")
    val callbackData: String? = null,
    val url: String? = null,
)

@Serializable
data class InlineKeyboardMarkupDto(
    @SerialName("inline_keyboard")
    val inlineKeyboard: List<List<InlineKeyboardButtonDto>>,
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
    @SerialName("parse_mode")
    val parseMode: String? = null,
    @SerialName("reply_markup")
    val replyMarkup: InlineKeyboardMarkupDto? = null,
    @SerialName("disable_web_page_preview")
    val disableWebPagePreview: Boolean? = null,
)

@Serializable
data class EditMessageTextRequestDto(
    @SerialName("chat_id")
    val chatId: String,
    @SerialName("message_id")
    val messageId: Long,
    val text: String,
    @SerialName("parse_mode")
    val parseMode: String? = null,
    @SerialName("reply_markup")
    val replyMarkup: InlineKeyboardMarkupDto? = null,
    @SerialName("disable_web_page_preview")
    val disableWebPagePreview: Boolean? = null,
)

@Serializable
data class AnswerCallbackQueryRequestDto(
    @SerialName("callback_query_id")
    val callbackQueryId: String,
    val text: String? = null,
    @SerialName("show_alert")
    val showAlert: Boolean = false,
)

@Serializable
data class TelegramVoiceDto(
    @SerialName("file_id")
    val fileId: String = "",
    @SerialName("file_unique_id")
    val fileUniqueId: String = "",
    val duration: Int = 0,
    @SerialName("mime_type")
    val mimeType: String? = null,
    @SerialName("file_size")
    val fileSize: Long? = null,
)

@Serializable
data class TelegramAudioDto(
    @SerialName("file_id")
    val fileId: String = "",
    @SerialName("file_unique_id")
    val fileUniqueId: String = "",
    val duration: Int = 0,
    @SerialName("mime_type")
    val mimeType: String? = null,
    @SerialName("file_name")
    val fileName: String? = null,
    @SerialName("file_size")
    val fileSize: Long? = null,
)

@Serializable
data class TelegramFileDto(
    @SerialName("file_id")
    val fileId: String = "",
    @SerialName("file_unique_id")
    val fileUniqueId: String = "",
    @SerialName("file_size")
    val fileSize: Long? = null,
    @SerialName("file_path")
    val filePath: String? = null,
)

@Serializable
data class TelegramMessageDto(
    @SerialName("message_id")
    val messageId: Long = 0L,
    val chat: TelegramChatDto = TelegramChatDto(),
    val from: TelegramUserDto? = null,
    val text: String? = null,
    val caption: String? = null,
    val voice: TelegramVoiceDto? = null,
    val audio: TelegramAudioDto? = null,
    val date: Long = 0L,
)

@Serializable
data class TelegramCallbackQueryDto(
    val id: String = "",
    val from: TelegramUserDto = TelegramUserDto(),
    val message: TelegramMessageDto? = null,
    val data: String? = null,
)

@Serializable
data class TelegramUpdateDto(
    @SerialName("update_id")
    val updateId: Long = 0L,
    val message: TelegramMessageDto? = null,
    @SerialName("callback_query")
    val callbackQuery: TelegramCallbackQueryDto? = null,
)

@Serializable
data class BotCommandDto(
    val command: String,
    val description: String,
)

@Serializable
data class SetMyCommandsRequestDto(
    val commands: List<BotCommandDto>,
)

@Serializable
data class BotNameDto(
    val name: String = "",
)

@Serializable
data class SetMyNameRequestDto(
    val name: String,
)

@Serializable
data class BotDescriptionDto(
    val description: String = "",
)

@Serializable
data class SetMyDescriptionRequestDto(
    val description: String,
)

@Serializable
data class BotShortDescriptionDto(
    @SerialName("short_description")
    val shortDescription: String = "",
)

@Serializable
data class SetMyShortDescriptionRequestDto(
    @SerialName("short_description")
    val shortDescription: String,
)

@Serializable
data class UserProfilePhotosDto(
    @SerialName("total_count")
    val totalCount: Int = 0,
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
