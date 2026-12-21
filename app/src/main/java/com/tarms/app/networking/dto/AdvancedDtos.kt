package com.tarms.app.networking.dto

import kotlinx.serialization.Serializable

@Serializable
data class TelemetrySampleUploadDto(
    val deviceId: String,
    val batteryPercent: Int,
    val batteryHealth: String,
    val batteryTemperatureC: Double,
    val isCharging: Boolean,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val storageUsedGb: Double,
    val storageTotalGb: Double,
    val networkTransport: String,
    val networkValidated: Boolean,
    val networkMetered: Boolean,
    val uptimeMs: Long,
    val capturedAtEpochMs: Long,
)

@Serializable
data class TelemetrySampleDto(
    val sampleId: String = "",
    val deviceId: String = "",
    val batteryPercent: Int = -1,
    val batteryHealth: String = "Unknown",
    val batteryTemperatureC: Double = 0.0,
    val isCharging: Boolean = false,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageUsedGb: Double = 0.0,
    val storageTotalGb: Double = 0.0,
    val networkTransport: String = "UNKNOWN",
    val networkValidated: Boolean = false,
    val networkMetered: Boolean = false,
    val uptimeMs: Long = 0L,
    val capturedAtEpochMs: Long = 0L,
)

@Serializable
data class TelemetryHistoryResponseDto(
    val deviceId: String = "",
    val samples: List<TelemetrySampleDto> = emptyList(),
    val serverTimeEpochMs: Long = 0L,
)

@Serializable
data class ManagedDeviceDto(
    val deviceId: String = "",
    val deviceModel: String = "",
    val androidRelease: String = "",
    val sdkInt: Int = 0,
    val appVersion: String = "",
    val status: String = "",
    val isCurrentDevice: Boolean = false,
    val hasActiveSession: Boolean = false,
    val activeSessionId: String? = null,
    val lastSeenEpochMs: Long = 0L,
    val stale: Boolean = false,
    val latestTelemetry: TelemetrySampleDto? = null,
    val groupIds: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val policyId: String? = null,
    val policyName: String? = null,
    val openAlertCount: Int = 0,
)

@Serializable
data class FleetDevicesResponseDto(
    val devices: List<ManagedDeviceDto> = emptyList(),
    val totalCount: Int = 0,
    val serverTimeEpochMs: Long = 0L,
)

@Serializable
data class InstalledAppDto(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
)

@Serializable
data class AppInventoryUploadRequestDto(
    val consentGranted: Boolean,
    val capturedAtEpochMs: Long,
    val apps: List<InstalledAppDto>,
)

@Serializable
data class AppInventoryResponseDto(
    val deviceId: String = "",
    val consentGranted: Boolean = false,
    val capturedAtEpochMs: Long = 0L,
    val appCount: Int = 0,
    val apps: List<InstalledAppDto> = emptyList(),
)

@Serializable
data class NetworkDiagnosticUploadRequestDto(
    val transport: String,
    val isValidated: Boolean,
    val isMetered: Boolean,
    val dnsHostname: String,
    val dnsResolved: Boolean,
    val dnsLatencyMs: Long,
    val httpEndpoint: String,
    val httpStatusCode: Int,
    val httpLatencyMs: Long,
    val capturedAtEpochMs: Long,
)

@Serializable
data class NetworkDiagnosticItemDto(
    val diagId: String = "",
    val deviceId: String = "",
    val transport: String = "",
    val isValidated: Boolean = false,
    val isMetered: Boolean = false,
    val dnsHostname: String = "",
    val dnsResolved: Boolean = false,
    val dnsLatencyMs: Long = -1L,
    val httpEndpoint: String = "",
    val httpStatusCode: Int = 0,
    val httpLatencyMs: Long = -1L,
    val capturedAtEpochMs: Long = 0L,
)

@Serializable
data class NetworkDiagnosticsHistoryResponseDto(
    val deviceId: String = "",
    val diagnostics: List<NetworkDiagnosticItemDto> = emptyList(),
)

@Serializable
data class CreateGroupRequestDto(
    val name: String,
    val description: String = "",
)

@Serializable
data class DeviceGroupDto(
    val groupId: String = "",
    val name: String = "",
    val description: String = "",
    val deviceIds: List<String> = emptyList(),
)

@Serializable
data class DeviceGroupsResponseDto(
    val groups: List<DeviceGroupDto> = emptyList(),
)

@Serializable
data class CreateGroupResponseDto(
    val group: DeviceGroupDto = DeviceGroupDto(),
)

@Serializable
data class GroupMemberRequestDto(
    val deviceId: String,
)

@Serializable
data class DeviceTagsRequestDto(
    val tags: List<String>,
)

@Serializable
data class DevicePolicyDto(
    val policyId: String = "",
    val name: String = "",
    val requireBiometric: Boolean = false,
    val requireTotpSensitive: Boolean = false,
    val maxSessionMinutes: Int = 30,
    val allowScreenShare: Boolean = true,
    val allowDiagnostics: Boolean = true,
    val allowAppInventory: Boolean = true,
    val lowBatteryThresholdPct: Int = 20,
    val offlineGraceSeconds: Int = 180,
)

@Serializable
data class PoliciesResponseDto(
    val policies: List<DevicePolicyDto> = emptyList(),
)

@Serializable
data class CreatePolicyRequestDto(
    val name: String,
    val requireBiometric: Boolean = false,
    val requireTotpSensitive: Boolean = false,
    val maxSessionMinutes: Int = 30,
    val allowScreenShare: Boolean = true,
    val allowDiagnostics: Boolean = true,
    val allowAppInventory: Boolean = true,
    val lowBatteryThresholdPct: Int = 20,
    val offlineGraceSeconds: Int = 180,
)

@Serializable
data class CreatePolicyResponseDto(
    val policy: DevicePolicyDto = DevicePolicyDto(),
)

@Serializable
data class AssignPolicyRequestDto(
    val policyId: String,
)

@Serializable
data class RemoteCommandDto(
    val commandId: String = "",
    val deviceId: String = "",
    val sessionId: String = "",
    val commandType: String = "",
    val source: String = "",
    val status: String = "",
    val requiresApproval: Boolean = false,
    val requiresTotp: Boolean = false,
    val requiresBiometric: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val authorizedAtEpochMs: Long? = null,
    val deliveredAtEpochMs: Long? = null,
    val executedAtEpochMs: Long? = null,
    val expiresAtEpochMs: Long = 0L,
    val expired: Boolean = false,
    val resultSummary: String = "",
    val errorCode: String = "",
    val payload: Map<String, String> = emptyMap(),
)

@Serializable
data class CommandsListResponseDto(
    val commands: List<RemoteCommandDto> = emptyList(),
    val total: Int = 0,
    val returned: Int = 0,
    val limit: Int = 0,
    val offset: Int = 0,
    val hasMore: Boolean = false,
)

@Serializable
data class EnqueueCommandRequestDto(
    val deviceId: String,
    val sessionId: String = "",
    val commandType: String,
    val source: String = "ANDROID",
    val autoAuthorize: Boolean = false,
)

@Serializable
data class SingleCommandResponseDto(
    val command: RemoteCommandDto = RemoteCommandDto(),
)

@Serializable
data class AuthorizeCommandRequestDto(
    val decision: String,
    val totpCode: String = "",
    val summary: String = "",
)

@Serializable
data class AckCommandRequestDto(
    val status: String,
    val resultSummary: String = "",
    val errorCode: String = "",
)

@Serializable
data class AlertEventDto(
    val alertId: String = "",
    val deviceId: String? = null,
    val alertType: String = "",
    val severity: String = "",
    val title: String = "",
    val message: String = "",
    val state: String = "",
    val dispatchedTelegram: Boolean = false,
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class AlertsResponseDto(
    val alerts: List<AlertEventDto> = emptyList(),
)

@Serializable
data class NotificationPreferenceDto(
    val prefId: String = "",
    val deviceId: String = "*",
    val alertType: String = "ALL",
    val enabled: Boolean = true,
    val batteryThresholdPct: Int = 20,
    val hysteresisPct: Int = 5,
    val offlineGraceMs: Long = 180_000L,
    val dailyReportEnabled: Boolean = false,
    val weeklyReportEnabled: Boolean = false,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class NotificationPreferencesResponseDto(
    val preferences: List<NotificationPreferenceDto> = emptyList(),
)

@Serializable
data class NotificationPrefUpdateRequestDto(
    val deviceId: String = "*",
    val alertType: String = "ALL",
    val enabled: Boolean = true,
    val batteryThresholdPct: Int = 20,
    val hysteresisPct: Int = 5,
    val offlineGraceMs: Long = 180_000L,
    val dailyReportEnabled: Boolean = false,
    val weeklyReportEnabled: Boolean = false,
)

@Serializable
data class TimeLimitedGrantDto(
    val grantId: String = "",
    val deviceId: String = "",
    val granteeLabel: String = "",
    val scope: String = "",
    val grantedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val revoked: Boolean = false,
    val reason: String = "",
)

@Serializable
data class CreateGrantRequestDto(
    val deviceId: String,
    val granteeLabel: String,
    val scope: String,
    val durationMinutes: Int,
    val reason: String = "Time-limited support window",
)

@Serializable
data class GrantSingleResponseDto(
    val grant: TimeLimitedGrantDto = TimeLimitedGrantDto(),
)

@Serializable
data class SecurityEventDto(
    val eventId: String = "",
    val deviceId: String = "",
    val ruleId: String = "",
    val severity: String = "",
    val title: String = "",
    val explanation: String = "",
    val acknowledged: Boolean = false,
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class SecurityStatusResponseDto(
    val totpEnrolled: Boolean = false,
    val totpVerified: Boolean = false,
    val totpEnabled: Boolean = false,
    val remainingBackupCodes: Int = 0,
    val lockedUntilEpochMs: Long = 0L,
    val activeGrants: List<TimeLimitedGrantDto> = emptyList(),
    val securityEvents: List<SecurityEventDto> = emptyList(),
)

@Serializable
data class TotpEnrollResponseDto(
    val enrolled: Boolean = false,
    val verified: Boolean = false,
    val secretBase32: String = "",
    val otpauthUri: String = "",
    val backupCodes: List<String> = emptyList(),
)

@Serializable
data class TotpCodeRequestDto(
    val code: String,
)

@Serializable
data class TotpVerifyResponseDto(
    val verified: Boolean = false,
    val totpEnabled: Boolean = false,
    val remainingBackupCodes: Int = 0,
)

@Serializable
data class MaintenanceWindowDto(
    val windowId: String = "",
    val name: String = "",
    val startEpochMs: Long = 0L,
    val endEpochMs: Long = 0L,
    val suppressOfflineAlerts: Boolean = true,
    val suppressBatteryAlerts: Boolean = true,
    val active: Boolean = true,
)

@Serializable
data class MaintenanceWindowsResponseDto(
    val windows: List<MaintenanceWindowDto> = emptyList(),
)

@Serializable
data class CreateMaintenanceWindowRequestDto(
    val name: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val suppressOfflineAlerts: Boolean = true,
    val suppressBatteryAlerts: Boolean = true,
)

@Serializable
data class MaintenanceWindowSingleResponseDto(
    val window: MaintenanceWindowDto = MaintenanceWindowDto(),
)

@Serializable
data class ReportSummaryPayloadDto(
    val deviceCount: Int = 0,
    val activeSessionCount: Int = 0,
    val openAlertCount: Int = 0,
    val generatedAtEpochMs: Long = 0L,
)

@Serializable
data class ReportRunDto(
    val runId: String = "",
    val cadence: String = "ON_DEMAND",
    val deviceId: String = "*",
    val status: String = "",
    val summary: ReportSummaryPayloadDto = ReportSummaryPayloadDto(),
    val signedDigestHex: String = "",
    val signatureBase64: String = "",
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class ReportsListResponseDto(
    val reports: List<ReportRunDto> = emptyList(),
    val serverSigningPublicKeyBase64: String = "",
)

@Serializable
data class GenerateReportRequestDto(
    val deviceId: String = "",
    val cadence: String = "ON_DEMAND",
)

@Serializable
data class GenerateReportResponseDto(
    val report: ReportRunDto = ReportRunDto(),
    val serverSigningPublicKeyBase64: String = "",
)

@Serializable
data class VerifyReportRequestDto(
    val runId: String,
)

@Serializable
data class VerifyReportResponseDto(
    val valid: Boolean = false,
    val digestMatches: Boolean = false,
    val computedDigest: String = "",
    val signedDigestHex: String = "",
)

@Serializable
data class TimelineEventDto(
    val eventId: String = "",
    val sessionId: String = "",
    val deviceId: String = "",
    val eventType: String = "",
    val actor: String = "",
    val summary: String = "",
    val timestampEpochMs: Long = 0L,
)

@Serializable
data class TimelineResponseDto(
    val events: List<TimelineEventDto> = emptyList(),
)

@Serializable
data class WebRtcIceServerDto(
    val urls: List<String> = emptyList(),
    val username: String = "",
    val credential: String = "",
)

@Serializable
data class WebRtcIceConfigResponseDto(
    val turnConfigured: Boolean = false,
    val stunConfigured: Boolean = false,
    val ttlSeconds: Int = 600,
    val expiresAtEpochMs: Long = 0L,
    val iceServers: List<WebRtcIceServerDto> = emptyList(),
)

@Serializable
data class WebRtcOfferRequestDto(
    val sessionId: String,
    val consentGranted: Boolean,
    val offerSdp: String,
)

@Serializable
data class WebRtcSessionDto(
    val webrtcId: String = "",
    val sessionId: String = "",
    val deviceId: String = "",
    val state: String = "",
    val offerSdp: String = "",
    val answerSdp: String = "",
    val turnConfigured: Boolean = false,
    val expiresAtEpochMs: Long = 0L,
    val closedReason: String = "",
)

@Serializable
data class WebRtcSessionResponseDto(
    val webrtcSession: WebRtcSessionDto = WebRtcSessionDto(),
    val iceConfig: WebRtcIceConfigResponseDto? = null,
    val iceCandidates: List<WebRtcIceCandidateItemDto> = emptyList(),
)

@Serializable
data class WebRtcIceCandidatePayloadDto(
    val sdpMid: String = "0",
    val sdpMLineIndex: Int = 0,
    val candidate: String = "",
)

@Serializable
data class WebRtcIceCandidateRequestDto(
    val senderRole: String = "DEVICE",
    val candidate: WebRtcIceCandidatePayloadDto,
)

@Serializable
data class WebRtcIceCandidateItemDto(
    val candidateId: String = "",
    val webrtcId: String = "",
    val senderRole: String = "",
    val candidate: WebRtcIceCandidatePayloadDto = WebRtcIceCandidatePayloadDto(),
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class WebRtcCloseRequestDto(
    val reason: String = "Stopped by owner",
)
