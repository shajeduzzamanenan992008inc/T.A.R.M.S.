package com.tarms.app.networking.api

import com.tarms.app.networking.dto.AckCommandRequestDto
import com.tarms.app.networking.dto.AlertsResponseDto
import com.tarms.app.networking.dto.AppInventoryResponseDto
import com.tarms.app.networking.dto.AppInventoryUploadRequestDto
import com.tarms.app.networking.dto.AssignPolicyRequestDto
import com.tarms.app.networking.dto.AuthorizeCommandRequestDto
import com.tarms.app.networking.dto.BackendTelegramConnectRequestDto
import com.tarms.app.networking.dto.BackendTelegramConnectResponseDto
import com.tarms.app.networking.dto.BackendTelegramDisconnectRequestDto
import com.tarms.app.networking.dto.BackendTelegramVerifyRequestDto
import com.tarms.app.networking.dto.CommandsListResponseDto
import com.tarms.app.networking.dto.CreateGrantRequestDto
import com.tarms.app.networking.dto.CreateGroupRequestDto
import com.tarms.app.networking.dto.CreateGroupResponseDto
import com.tarms.app.networking.dto.CreateMaintenanceWindowRequestDto
import com.tarms.app.networking.dto.CreatePolicyRequestDto
import com.tarms.app.networking.dto.CreatePolicyResponseDto
import com.tarms.app.networking.dto.DeviceAuthorizationStatusResponseDto
import com.tarms.app.networking.dto.DeviceGroupsResponseDto
import com.tarms.app.networking.dto.DeviceRegisterRequestDto
import com.tarms.app.networking.dto.DeviceRegisterResponseDto
import com.tarms.app.networking.dto.DeviceTagsRequestDto
import com.tarms.app.networking.dto.DeviceUnpairRequestDto
import com.tarms.app.networking.dto.DeviceUnpairResponseDto
import com.tarms.app.networking.dto.DiagnosticReportRequestDto
import com.tarms.app.networking.dto.DiagnosticReportResponseDto
import com.tarms.app.networking.dto.EnqueueCommandRequestDto
import com.tarms.app.networking.dto.FleetDevicesResponseDto
import com.tarms.app.networking.dto.GenerateReportRequestDto
import com.tarms.app.networking.dto.GenerateReportResponseDto
import com.tarms.app.networking.dto.GrantSingleResponseDto
import com.tarms.app.networking.dto.GroupMemberRequestDto
import com.tarms.app.networking.dto.HealthCheckResponseDto
import com.tarms.app.networking.dto.MaintenanceWindowSingleResponseDto
import com.tarms.app.networking.dto.MaintenanceWindowsResponseDto
import com.tarms.app.networking.dto.NetworkDiagnosticUploadRequestDto
import com.tarms.app.networking.dto.NetworkDiagnosticsHistoryResponseDto
import com.tarms.app.networking.dto.NotificationPrefUpdateRequestDto
import com.tarms.app.networking.dto.NotificationPreferencesResponseDto
import com.tarms.app.networking.dto.PairingInitiateRequestDto
import com.tarms.app.networking.dto.PairingInitiateResponseDto
import com.tarms.app.networking.dto.PairingVerifyRequestDto
import com.tarms.app.networking.dto.PairingVerifyResponseDto
import com.tarms.app.networking.dto.PoliciesResponseDto
import com.tarms.app.networking.dto.ReportsListResponseDto
import com.tarms.app.networking.dto.ScreenShareStateRequestDto
import com.tarms.app.networking.dto.ScreenShareStateResponseDto
import com.tarms.app.networking.dto.SecurityStatusResponseDto
import com.tarms.app.networking.dto.SessionCreateRequestDto
import com.tarms.app.networking.dto.SessionHeartbeatRequestDto
import com.tarms.app.networking.dto.SessionHeartbeatResponseDto
import com.tarms.app.networking.dto.SessionRefreshRequestDto
import com.tarms.app.networking.dto.SessionRefreshResponseDto
import com.tarms.app.networking.dto.SessionRevokeRequestDto
import com.tarms.app.networking.dto.SessionStatusResponseDto
import com.tarms.app.networking.dto.SingleCommandResponseDto
import com.tarms.app.networking.dto.TelegramGatewayEventRequestDto
import com.tarms.app.networking.dto.TelegramGatewayEventResponseDto
import com.tarms.app.networking.dto.TelemetryHistoryResponseDto
import com.tarms.app.networking.dto.TelemetrySampleUploadDto
import com.tarms.app.networking.dto.TimelineResponseDto
import com.tarms.app.networking.dto.TotpCodeRequestDto
import com.tarms.app.networking.dto.TotpEnrollResponseDto
import com.tarms.app.networking.dto.TotpVerifyResponseDto
import com.tarms.app.networking.dto.UninstallAckRequestDto
import com.tarms.app.networking.dto.UninstallAckResponseDto
import com.tarms.app.networking.dto.VerifyReportRequestDto
import com.tarms.app.networking.dto.VerifyReportResponseDto
import com.tarms.app.networking.dto.WebRtcCloseRequestDto
import com.tarms.app.networking.dto.WebRtcIceCandidateRequestDto
import com.tarms.app.networking.dto.WebRtcIceConfigResponseDto
import com.tarms.app.networking.dto.WebRtcOfferRequestDto
import com.tarms.app.networking.dto.WebRtcSessionResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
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

    @GET
    suspend fun getFleetDevices(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<FleetDevicesResponseDto>

    @POST
    suspend fun uploadTelemetrySample(
        @Url url: String,
        @Body request: TelemetrySampleUploadDto,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET
    suspend fun getTelemetryHistory(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<TelemetryHistoryResponseDto>

    @POST
    suspend fun uploadAppInventory(
        @Url url: String,
        @Body request: AppInventoryUploadRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<AppInventoryResponseDto>

    @GET
    suspend fun getAppInventory(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<AppInventoryResponseDto>

    @POST
    suspend fun uploadNetworkDiagnostics(
        @Url url: String,
        @Body request: NetworkDiagnosticUploadRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET
    suspend fun getNetworkDiagnostics(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<NetworkDiagnosticsHistoryResponseDto>

    @GET
    suspend fun getGroups(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<DeviceGroupsResponseDto>

    @POST
    suspend fun createGroup(
        @Url url: String,
        @Body request: CreateGroupRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<CreateGroupResponseDto>

    @POST
    suspend fun addGroupMember(
        @Url url: String,
        @Body request: GroupMemberRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @DELETE
    suspend fun removeGroupMember(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @POST
    suspend fun setDeviceTags(
        @Url url: String,
        @Body request: DeviceTagsRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET
    suspend fun getPolicies(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<PoliciesResponseDto>

    @POST
    suspend fun createPolicy(
        @Url url: String,
        @Body request: CreatePolicyRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<CreatePolicyResponseDto>

    @POST
    suspend fun assignPolicy(
        @Url url: String,
        @Body request: AssignPolicyRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET
    suspend fun getCommands(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<CommandsListResponseDto>

    @POST
    suspend fun enqueueCommand(
        @Url url: String,
        @Body request: EnqueueCommandRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<SingleCommandResponseDto>

    @POST
    suspend fun authorizeCommand(
        @Url url: String,
        @Body request: AuthorizeCommandRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<SingleCommandResponseDto>

    @POST
    suspend fun ackCommand(
        @Url url: String,
        @Body request: AckCommandRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<SingleCommandResponseDto>

    @GET
    suspend fun getAlerts(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<AlertsResponseDto>

    @POST
    suspend fun ackAlert(
        @Url url: String,
        @Body body: Map<String, String> = emptyMap(),
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET
    suspend fun getNotificationPreferences(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<NotificationPreferencesResponseDto>

    @PUT
    suspend fun updateNotificationPreferences(
        @Url url: String,
        @Body request: NotificationPrefUpdateRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET
    suspend fun getSecurityStatus(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<SecurityStatusResponseDto>

    @POST
    suspend fun enrollTotp(
        @Url url: String,
        @Body body: Map<String, String> = emptyMap(),
        @Header("Authorization") authorization: String,
    ): Response<TotpEnrollResponseDto>

    @POST
    suspend fun verifyTotp(
        @Url url: String,
        @Body request: TotpCodeRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<TotpVerifyResponseDto>

    @POST
    suspend fun disableTotp(
        @Url url: String,
        @Body request: TotpCodeRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @POST
    suspend fun createTimeLimitedGrant(
        @Url url: String,
        @Body request: CreateGrantRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<GrantSingleResponseDto>

    @POST
    suspend fun revokeTimeLimitedGrant(
        @Url url: String,
        @Body body: Map<String, String> = emptyMap(),
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @POST
    suspend fun acknowledgeSecurityEvent(
        @Url url: String,
        @Body body: Map<String, String> = emptyMap(),
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET
    suspend fun getMaintenanceWindows(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<MaintenanceWindowsResponseDto>

    @POST
    suspend fun createMaintenanceWindow(
        @Url url: String,
        @Body request: CreateMaintenanceWindowRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<MaintenanceWindowSingleResponseDto>

    @DELETE
    suspend fun deactivateMaintenanceWindow(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @POST
    suspend fun runAutomationTick(
        @Url url: String,
        @Body body: Map<String, String> = emptyMap(),
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @GET
    suspend fun getReports(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<ReportsListResponseDto>

    @POST
    suspend fun generateReport(
        @Url url: String,
        @Body request: GenerateReportRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<GenerateReportResponseDto>

    @POST
    suspend fun verifyReport(
        @Url url: String,
        @Body request: VerifyReportRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<VerifyReportResponseDto>

    @GET
    suspend fun getTimeline(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<TimelineResponseDto>

    @GET
    suspend fun getWebRtcIceConfig(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<WebRtcIceConfigResponseDto>

    @POST
    suspend fun createWebRtcOffer(
        @Url url: String,
        @Body request: WebRtcOfferRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<WebRtcSessionResponseDto>

    @GET
    suspend fun getWebRtcSession(
        @Url url: String,
        @Header("Authorization") authorization: String,
    ): Response<WebRtcSessionResponseDto>

    @POST
    suspend fun postWebRtcIceCandidate(
        @Url url: String,
        @Body request: WebRtcIceCandidateRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<Unit>

    @POST
    suspend fun closeWebRtcSession(
        @Url url: String,
        @Body request: WebRtcCloseRequestDto,
        @Header("Authorization") authorization: String,
    ): Response<WebRtcSessionResponseDto>
}
