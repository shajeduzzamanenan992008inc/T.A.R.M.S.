package com.tarms.app.domain.repository

import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AlertNotificationItem
import com.tarms.app.domain.model.AlertPreferenceItem
import com.tarms.app.domain.model.CommandHistoryPage
import com.tarms.app.domain.model.CommandHistoryQuery
import com.tarms.app.domain.model.DeviceGroupSummary
import com.tarms.app.domain.model.DevicePolicyProfile
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.domain.model.MaintenanceWindowItem
import com.tarms.app.domain.model.ManagedDeviceItem
import com.tarms.app.domain.model.NetworkDiagnosticResult
import com.tarms.app.domain.model.RemoteCommandItem
import com.tarms.app.domain.model.SecurityStatusSummary
import com.tarms.app.domain.model.SessionTimelineItem
import com.tarms.app.domain.model.SignedDiagnosticReport
import com.tarms.app.domain.model.TelemetrySamplePoint
import com.tarms.app.domain.model.TimeLimitedGrantItem
import com.tarms.app.domain.model.TotpEnrollmentResult
import com.tarms.app.domain.model.WebRtcIceServerConfig
import com.tarms.app.domain.model.WebRtcSignalingState

interface AdvancedManagementRepository {
    suspend fun fetchFleetDevices(
        query: String = "",
        groupId: String = "",
        tag: String = "",
        status: String = "",
    ): AppResult<List<ManagedDeviceItem>>

    suspend fun uploadTelemetrySample(): AppResult<Unit>
    suspend fun fetchTelemetryHistory(deviceId: String = "", limit: Int = 40): AppResult<List<TelemetrySamplePoint>>

    suspend fun loadLocalLauncherApps(): AppResult<List<InstalledAppInfo>>
    suspend fun syncAppInventory(apps: List<InstalledAppInfo>): AppResult<Unit>

    suspend fun runAndUploadNetworkDiagnostics(dnsHostname: String = "api.telegram.org"): AppResult<NetworkDiagnosticResult>
    suspend fun fetchNetworkDiagnosticsHistory(deviceId: String = ""): AppResult<List<NetworkDiagnosticResult>>

    suspend fun fetchGroups(): AppResult<List<DeviceGroupSummary>>
    suspend fun createGroup(name: String, description: String): AppResult<DeviceGroupSummary>
    suspend fun addDeviceToGroup(groupId: String, deviceId: String): AppResult<Unit>
    suspend fun updateDeviceTags(deviceId: String, tags: List<String>): AppResult<Unit>

    suspend fun fetchPolicies(): AppResult<List<DevicePolicyProfile>>
    suspend fun createPolicy(
        name: String,
        requireBiometric: Boolean,
        requireTotpSensitive: Boolean,
        maxSessionMinutes: Int,
        lowBatteryThresholdPct: Int,
    ): AppResult<DevicePolicyProfile>
    suspend fun assignPolicyToDevice(deviceId: String, policyId: String): AppResult<Unit>

    suspend fun fetchCommands(deviceId: String = "", status: String = ""): AppResult<List<RemoteCommandItem>>

    /** Paginated, server-filtered command history (owner-scoped by the backend). */
    suspend fun fetchCommandHistory(query: CommandHistoryQuery = CommandHistoryQuery()): AppResult<CommandHistoryPage>
    suspend fun enqueueCommand(
        deviceId: String = "",
        sessionId: String = "",
        commandType: String,
        autoAuthorize: Boolean = false,
    ): AppResult<RemoteCommandItem>
    suspend fun authorizeCommand(commandId: String, approve: Boolean, totpCode: String = ""): AppResult<RemoteCommandItem>
    suspend fun ackCommand(commandId: String, status: String, resultSummary: String): AppResult<RemoteCommandItem>

    suspend fun fetchAlerts(): AppResult<List<AlertNotificationItem>>
    suspend fun acknowledgeAlert(alertId: String): AppResult<Unit>
    suspend fun saveNotificationThresholds(
        enabled: Boolean,
        batteryThresholdPct: Int,
        offlineGraceSeconds: Int,
        dailyReportEnabled: Boolean,
        weeklyReportEnabled: Boolean,
    ): AppResult<Unit>

    /** Owner-wide (`deviceId = "*"`) alert preferences for every implemented alert type. */
    suspend fun fetchAlertPreferences(): AppResult<List<AlertPreferenceItem>>

    suspend fun saveAlertPreference(
        alertType: String,
        enabled: Boolean,
        batteryThresholdPct: Int = 20,
        offlineGraceMs: Long = 180_000L,
    ): AppResult<Unit>

    suspend fun fetchSecurityStatus(): AppResult<SecurityStatusSummary>
    suspend fun enrollTotp(): AppResult<TotpEnrollmentResult>
    suspend fun verifyTotp(code: String): AppResult<Int>
    suspend fun disableTotp(code: String): AppResult<Unit>
    suspend fun createTimeLimitedGrant(
        granteeLabel: String,
        scope: String,
        durationMinutes: Int,
        reason: String,
    ): AppResult<TimeLimitedGrantItem>
    suspend fun revokeTimeLimitedGrant(grantId: String): AppResult<Unit>
    suspend fun acknowledgeSecurityEvent(eventId: String): AppResult<Unit>

    suspend fun fetchMaintenanceWindows(): AppResult<List<MaintenanceWindowItem>>
    suspend fun createMaintenanceWindow(
        name: String,
        durationMinutes: Int,
        suppressOffline: Boolean,
        suppressBattery: Boolean,
    ): AppResult<MaintenanceWindowItem>
    suspend fun deactivateMaintenanceWindow(windowId: String): AppResult<Unit>

    suspend fun fetchReports(): AppResult<List<SignedDiagnosticReport>>
    suspend fun generateSignedReport(cadence: String = "ON_DEMAND"): AppResult<SignedDiagnosticReport>
    suspend fun verifySignedReport(runId: String): AppResult<Boolean>

    suspend fun fetchTimeline(sessionId: String = "", deviceId: String = ""): AppResult<List<SessionTimelineItem>>

    suspend fun fetchWebRtcIceConfig(): AppResult<Pair<Boolean, List<WebRtcIceServerConfig>>>
    suspend fun createWebRtcOffer(sessionId: String, consentGranted: Boolean, offerSdp: String): AppResult<WebRtcSignalingState>
    suspend fun pollWebRtcSession(webrtcId: String): AppResult<WebRtcSignalingState>
    suspend fun postIceCandidate(webrtcId: String, candidateSdp: String): AppResult<Unit>
    suspend fun postIceCandidate(
        webrtcId: String,
        candidateSdp: String,
        sdpMid: String = "0",
        sdpMLineIndex: Int = 0,
    ): AppResult<Unit> = postIceCandidate(webrtcId, candidateSdp)
    suspend fun closeWebRtcSession(webrtcId: String, reason: String): AppResult<Unit>
}
