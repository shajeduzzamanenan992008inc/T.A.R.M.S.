package com.tarms.app.domain.model

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
)

data class NetworkDiagnosticResult(
    val diagId: String = "",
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

data class TelemetrySamplePoint(
    val sampleId: String = "",
    val batteryPercent: Int,
    val batteryHealth: String = "Good",
    val batteryTemperatureC: Double = 0.0,
    val isCharging: Boolean = false,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageUsedGb: Double = 0.0,
    val storageTotalGb: Double = 0.0,
    val networkTransport: String = "UNKNOWN",
    val uptimeMs: Long = 0L,
    val capturedAtEpochMs: Long,
)

data class ManagedDeviceItem(
    val deviceId: String,
    val deviceModel: String,
    val androidRelease: String,
    val sdkInt: Int,
    val status: String,
    val isCurrentDevice: Boolean,
    val hasActiveSession: Boolean,
    val activeSessionId: String? = null,
    val lastSeenEpochMs: Long,
    val stale: Boolean,
    val batteryPercent: Int? = null,
    val ramUsedMb: Long? = null,
    val ramTotalMb: Long? = null,
    val networkTransport: String? = null,
    val groupIds: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val policyId: String? = null,
    val policyName: String? = null,
    val openAlertCount: Int = 0,
)

data class DeviceGroupSummary(
    val groupId: String,
    val name: String,
    val description: String,
    val deviceIds: List<String> = emptyList(),
)

data class DevicePolicyProfile(
    val policyId: String,
    val name: String,
    val requireBiometric: Boolean,
    val requireTotpSensitive: Boolean,
    val maxSessionMinutes: Int,
    val allowScreenShare: Boolean,
    val allowDiagnostics: Boolean,
    val allowAppInventory: Boolean,
    val lowBatteryThresholdPct: Int,
    val offlineGraceSeconds: Int,
)

data class RemoteCommandItem(
    val commandId: String,
    val deviceId: String,
    val sessionId: String,
    val commandType: String,
    val source: String,
    val status: String,
    val requiresApproval: Boolean,
    val requiresTotp: Boolean,
    val requiresBiometric: Boolean,
    val createdAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val resultSummary: String,
    val completedAtEpochMs: Long? = null,
    val expired: Boolean = false,
    val errorCode: String = "",
)

data class AlertNotificationItem(
    val alertId: String,
    val deviceId: String,
    val alertType: String,
    val severity: String,
    val title: String,
    val message: String,
    val state: String,
    val dispatchedTelegram: Boolean,
    val createdAtEpochMs: Long,
)

data class TotpEnrollmentResult(
    val secretBase32: String,
    val otpauthUri: String,
    val backupCodes: List<String>,
)

data class TimeLimitedGrantItem(
    val grantId: String,
    val deviceId: String,
    val granteeLabel: String,
    val scope: String,
    val grantedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val revoked: Boolean,
    val reason: String,
)

data class SecurityRuleEvent(
    val eventId: String,
    val deviceId: String,
    val ruleId: String,
    val severity: String,
    val title: String,
    val explanation: String,
    val acknowledged: Boolean,
    val createdAtEpochMs: Long,
)

data class SecurityStatusSummary(
    val totpEnrolled: Boolean,
    val totpVerified: Boolean,
    val totpEnabled: Boolean,
    val remainingBackupCodes: Int,
    val lockedUntilEpochMs: Long,
    val activeGrants: List<TimeLimitedGrantItem>,
    val securityEvents: List<SecurityRuleEvent>,
)

data class MaintenanceWindowItem(
    val windowId: String,
    val name: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val suppressOfflineAlerts: Boolean,
    val suppressBatteryAlerts: Boolean,
    val active: Boolean,
)

data class SignedDiagnosticReport(
    val runId: String,
    val cadence: String,
    val deviceId: String,
    val signedDigestHex: String,
    val signatureBase64: String,
    val createdAtEpochMs: Long,
    val deviceCount: Int,
    val activeSessionCount: Int,
    val openAlertCount: Int,
    val rawJson: String,
)

data class SessionTimelineItem(
    val eventId: String,
    val sessionId: String,
    val deviceId: String,
    val eventType: String,
    val actor: String,
    val summary: String,
    val timestampEpochMs: Long,
)

data class WebRtcIceServerConfig(
    val urls: List<String>,
    val username: String = "",
    val credential: String = "",
)

enum class WebRtcPeerConnectionState {
    IDLE,
    INITIALIZING,
    CAPTURING,
    NEGOTIATING,
    CONNECTED,
    RECONNECTING,
    FAILED,
    CLOSED,
}

data class WebRtcIceCandidateRecord(
    val candidateId: String,
    val senderRole: String,
    val sdpMid: String = "0",
    val sdpMLineIndex: Int = 0,
    val candidate: String,
    val createdAtEpochMs: Long = 0L,
)

data class WebRtcSignalingState(
    val webrtcId: String = "",
    val sessionId: String = "",
    val state: String = "IDLE",
    val peerState: WebRtcPeerConnectionState = WebRtcPeerConnectionState.IDLE,
    val isLiveVideoStreaming: Boolean = false,
    val turnConfigured: Boolean = false,
    val iceServers: List<WebRtcIceServerConfig> = emptyList(),
    val offerSdp: String = "",
    val answerSdp: String = "",
    val iceCandidateCount: Int = 0,
    val iceCandidates: List<WebRtcIceCandidateRecord> = emptyList(),
    val expiresAtEpochMs: Long = 0L,
    val closedReason: String = "",
    val lastError: String? = null,
)

