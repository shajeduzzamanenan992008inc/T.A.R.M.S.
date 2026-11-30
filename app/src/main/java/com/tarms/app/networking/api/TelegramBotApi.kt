package com.tarms.app.networking.api

import com.tarms.app.networking.dto.SendChatActionRequestDto
import com.tarms.app.networking.dto.TelegramApiResponse
import com.tarms.app.networking.dto.TelegramChatDto
import com.tarms.app.networking.dto.TelegramUserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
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
}
