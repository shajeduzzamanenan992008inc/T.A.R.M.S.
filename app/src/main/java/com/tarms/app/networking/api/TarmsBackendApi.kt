package com.tarms.app.networking.api

import com.tarms.app.networking.dto.BackendTelegramConnectRequestDto
import com.tarms.app.networking.dto.BackendTelegramConnectResponseDto
import com.tarms.app.networking.dto.BackendTelegramDisconnectRequestDto
import com.tarms.app.networking.dto.BackendTelegramVerifyRequestDto
import com.tarms.app.networking.dto.DeviceAuthorizationStatusResponseDto
import com.tarms.app.networking.dto.DeviceRegisterRequestDto
import com.tarms.app.networking.dto.DeviceRegisterResponseDto
import com.tarms.app.networking.dto.DeviceUnpairRequestDto
import com.tarms.app.networking.dto.DeviceUnpairResponseDto
import com.tarms.app.networking.dto.DiagnosticReportRequestDto
import com.tarms.app.networking.dto.DiagnosticReportResponseDto
import com.tarms.app.networking.dto.HealthCheckResponseDto
import com.tarms.app.networking.dto.PairingInitiateRequestDto
import com.tarms.app.networking.dto.PairingInitiateResponseDto
import com.tarms.app.networking.dto.PairingVerifyRequestDto
import com.tarms.app.networking.dto.PairingVerifyResponseDto
import com.tarms.app.networking.dto.ScreenShareStateRequestDto
import com.tarms.app.networking.dto.ScreenShareStateResponseDto
import com.tarms.app.networking.dto.SessionCreateRequestDto
import com.tarms.app.networking.dto.SessionHeartbeatRequestDto
import com.tarms.app.networking.dto.SessionHeartbeatResponseDto
import com.tarms.app.networking.dto.SessionRefreshRequestDto
import com.tarms.app.networking.dto.SessionRefreshResponseDto
import com.tarms.app.networking.dto.SessionRevokeRequestDto
import com.tarms.app.networking.dto.SessionStatusResponseDto
import com.tarms.app.networking.dto.TelegramGatewayEventRequestDto
import com.tarms.app.networking.dto.TelegramGatewayEventResponseDto
import com.tarms.app.networking.dto.UninstallAckRequestDto
import com.tarms.app.networking.dto.UninstallAckResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

interface TarmsBackendApi {

    @POST
    suspend fun registerDevice(
        @Url url: String,
        @Body request: DeviceRegisterRequestDto,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<DeviceRegisterResponseDto>

    @POST
    suspend fun initiatePairing(
        @Url url: String,
        @Body request: PairingInitiateRequestDto,
        @Header("Authorization") authorization: String? = null,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<PairingInitiateResponseDto>

    @POST
    suspend fun verifyPairing(
        @Url url: String,
        @Body request: PairingVerifyRequestDto,
        @Header("Authorization") authorization: String? = null,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<PairingVerifyResponseDto>

    @GET
    suspend fun getDeviceAuthorizationStatus(
        @Url url: String,
        @Header("Authorization") authorization: String,
        @Header("X-Request-Id") requestId: String,
    ): Response<DeviceAuthorizationStatusResponseDto>

    @POST
    suspend fun createSession(
        @Url url: String,
        @Body request: SessionCreateRequestDto,
        @Header("Authorization") authorization: String,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<SessionStatusResponseDto>

    @GET
    suspend fun getSessionStatus(
        @Url url: String,
        @Header("Authorization") authorization: String,
        @Header("X-Request-Id") requestId: String,
    ): Response<SessionStatusResponseDto>

    @POST
    suspend fun revokeSession(
        @Url url: String,
        @Body request: SessionRevokeRequestDto,
        @Header("Authorization") authorization: String? = null,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<SessionStatusResponseDto>

    @POST
    suspend fun unpairDevice(
        @Url url: String,
        @Body request: DeviceUnpairRequestDto,
        @Header("Authorization") authorization: String? = null,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<DeviceUnpairResponseDto>

    @POST
    suspend fun sendHeartbeat(
        @Url url: String,
        @Body request: SessionHeartbeatRequestDto,
        @Header("Authorization") authorization: String,
        @Header("X-Request-Id") requestId: String = request.requestId,
    ): Response<SessionHeartbeatResponseDto>

    @POST
    suspend fun refreshSession(
        @Url url: String,
        @Body request: SessionRefreshRequestDto,
        @Header("X-Request-Id") requestId: String = request.requestId,
    ): Response<SessionRefreshResponseDto>

    @POST
    suspend fun updateScreenShareState(
        @Url url: String,
        @Body request: ScreenShareStateRequestDto,
        @Header("Authorization") authorization: String,
        @Header("X-Request-Id") requestId: String = request.requestId,
    ): Response<ScreenShareStateResponseDto>

    @POST
    suspend fun submitDiagnosticReport(
        @Url url: String,
        @Body request: DiagnosticReportRequestDto,
        @Header("Authorization") authorization: String,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<DiagnosticReportResponseDto>

    @POST
    suspend fun acknowledgeUninstallRequest(
        @Url url: String,
        @Body request: UninstallAckRequestDto,
        @Header("Authorization") authorization: String,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<UninstallAckResponseDto>

    @POST
    suspend fun publishTelegramGatewayEvent(
        @Url url: String,
        @Body request: TelegramGatewayEventRequestDto,
        @Header("Authorization") authorization: String,
        @Header("X-Request-Id") requestId: String = request.requestId,
        @Header("Idempotency-Key") idempotencyKey: String = request.idempotencyKey,
    ): Response<TelegramGatewayEventResponseDto>

    @POST
    suspend fun connectTelegram(
        @Url url: String,
        @Body request: BackendTelegramConnectRequestDto,
    ): Response<BackendTelegramConnectResponseDto>

    @POST
    suspend fun verifyTelegramConnection(
        @Url url: String,
        @Body request: BackendTelegramVerifyRequestDto,
    ): Response<BackendTelegramConnectResponseDto>

    @POST
    suspend fun disconnectTelegram(
        @Url url: String,
        @Body request: BackendTelegramDisconnectRequestDto,
    ): Response<Unit>

    @GET
    suspend fun checkHealth(
        @Url url: String,
    ): Response<HealthCheckResponseDto>
}
