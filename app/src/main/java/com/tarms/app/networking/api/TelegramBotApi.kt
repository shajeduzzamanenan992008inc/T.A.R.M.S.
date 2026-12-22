package com.tarms.app.networking.api

import com.tarms.app.networking.dto.AnswerCallbackQueryRequestDto
import com.tarms.app.networking.dto.BotCommandDto
import com.tarms.app.networking.dto.BotDescriptionDto
import com.tarms.app.networking.dto.BotNameDto
import com.tarms.app.networking.dto.BotShortDescriptionDto
import com.tarms.app.networking.dto.EditMessageTextRequestDto
import com.tarms.app.networking.dto.SendChatActionRequestDto
import com.tarms.app.networking.dto.SendMessageRequestDto
import com.tarms.app.networking.dto.SetMyCommandsRequestDto
import com.tarms.app.networking.dto.SetMyDescriptionRequestDto
import com.tarms.app.networking.dto.SetMyNameRequestDto
import com.tarms.app.networking.dto.SetMyShortDescriptionRequestDto
import com.tarms.app.networking.dto.TelegramApiResponse
import com.tarms.app.networking.dto.TelegramChatDto
import com.tarms.app.networking.dto.TelegramFileDto
import com.tarms.app.networking.dto.TelegramMessageDto
import com.tarms.app.networking.dto.TelegramUpdateDto
import com.tarms.app.networking.dto.TelegramUserDto
import com.tarms.app.networking.dto.UserProfilePhotosDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface TelegramBotApi {

    @GET
    suspend fun getMe(
        @Url url: String,
    ): Response<TelegramApiResponse<TelegramUserDto>>

    @GET
    suspend fun getChat(
        @Url url: String,
        @Query("chat_id") chatId: String,
    ): Response<TelegramApiResponse<TelegramChatDto>>

    @POST
    suspend fun sendChatAction(
        @Url url: String,
        @Body request: SendChatActionRequestDto,
    ): Response<TelegramApiResponse<Boolean>>

    @GET
    suspend fun getUpdates(
        @Url url: String,
        @Query("offset") offset: Long? = null,
        @Query("timeout") timeoutSeconds: Int = 0,
        @Query("limit") limit: Int = 20,
        @Query("allowed_updates") allowedUpdates: String? = null,
    ): Response<TelegramApiResponse<List<TelegramUpdateDto>>>

    @POST
    suspend fun sendMessage(
        @Url url: String,
        @Body request: SendMessageRequestDto,
    ): Response<TelegramApiResponse<TelegramMessageDto>>

    @POST
    suspend fun editMessageText(
        @Url url: String,
        @Body request: EditMessageTextRequestDto,
    ): Response<TelegramApiResponse<TelegramMessageDto>>

    @POST
    suspend fun answerCallbackQuery(
        @Url url: String,
        @Body request: AnswerCallbackQueryRequestDto,
    ): Response<TelegramApiResponse<Boolean>>

    @Multipart
    @POST
    suspend fun sendPhoto(
        @Url url: String,
        @Part("chat_id") chatId: RequestBody,
        @Part photo: MultipartBody.Part,
        @Part("caption") caption: RequestBody? = null,
        @Part("parse_mode") parseMode: RequestBody? = null,
        @Part("reply_markup") replyMarkupJson: RequestBody? = null,
    ): Response<TelegramApiResponse<TelegramMessageDto>>

    @GET
    suspend fun getMyCommands(
        @Url url: String,
    ): Response<TelegramApiResponse<List<BotCommandDto>>>

    @POST
    suspend fun setMyCommands(
        @Url url: String,
        @Body request: SetMyCommandsRequestDto,
    ): Response<TelegramApiResponse<Boolean>>

    @GET
    suspend fun getMyName(
        @Url url: String,
    ): Response<TelegramApiResponse<BotNameDto>>

    @POST
    suspend fun setMyName(
        @Url url: String,
        @Body request: SetMyNameRequestDto,
    ): Response<TelegramApiResponse<Boolean>>

    @GET
    suspend fun getMyDescription(
        @Url url: String,
    ): Response<TelegramApiResponse<BotDescriptionDto>>

    @POST
    suspend fun setMyDescription(
        @Url url: String,
        @Body request: SetMyDescriptionRequestDto,
    ): Response<TelegramApiResponse<Boolean>>

    @GET
    suspend fun getMyShortDescription(
        @Url url: String,
    ): Response<TelegramApiResponse<BotShortDescriptionDto>>

    @POST
    suspend fun setMyShortDescription(
        @Url url: String,
        @Body request: SetMyShortDescriptionRequestDto,
    ): Response<TelegramApiResponse<Boolean>>

    @Multipart
    @POST
    suspend fun setMyProfilePhoto(
        @Url url: String,
        @Part("photo") photoSpecJson: RequestBody,
        @Part avatar: MultipartBody.Part,
    ): Response<TelegramApiResponse<Boolean>>

    @GET
    suspend fun getUserProfilePhotos(
        @Url url: String,
        @Query("user_id") userId: Long,
        @Query("limit") limit: Int = 1,
    ): Response<TelegramApiResponse<UserProfilePhotosDto>>

    @GET
    suspend fun getFile(
        @Url url: String,
        @Query("file_id") fileId: String,
    ): Response<TelegramApiResponse<TelegramFileDto>>

    @Streaming
    @GET
    suspend fun downloadFile(
        @Url url: String,
    ): Response<ResponseBody>
}
