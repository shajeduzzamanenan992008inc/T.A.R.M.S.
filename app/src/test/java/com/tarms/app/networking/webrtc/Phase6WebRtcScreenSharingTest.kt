package com.tarms.app.networking.webrtc

import android.app.Activity
import android.content.Intent
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.WebRtcIceCandidateRecord
import com.tarms.app.domain.model.WebRtcIceServerConfig
import com.tarms.app.domain.model.WebRtcPeerConnectionState
import com.tarms.app.domain.model.WebRtcSignalingState
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.model.AlertEventItem
import com.tarms.app.domain.model.AppInventoryItem
import com.tarms.app.domain.model.DeviceGroupItem
import com.tarms.app.domain.model.DevicePolicyItem
import com.tarms.app.domain.model.FleetDeviceSummary
import com.tarms.app.domain.model.MaintenanceWindowItem
import com.tarms.app.domain.model.NetworkDiagnosticsSnapshot
import com.tarms.app.domain.model.NotificationPreferencesModel
import com.tarms.app.domain.model.RemoteCommandItem
import com.tarms.app.domain.model.SecurityEventItem
import com.tarms.app.domain.model.SecurityStatusModel
import com.tarms.app.domain.model.SessionTimelineItem
import com.tarms.app.domain.model.SignedDiagnosticReport
import com.tarms.app.domain.model.TelemetrySampleModel
import com.tarms.app.domain.model.TemporaryGrantItem
import com.tarms.app.domain.model.TotpEnrollmentResult
import com.tarms.app.service.AndroidScreenShareController
import com.tarms.app.service.NoOpScreenShareController
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Phase6WebRtcScreenSharingTest {

    private class FakeWebRtcMediaBackend : WebRtcMediaBackend {
        var startCalls = 0
        var stopCalls = 0
        var restartIceCalls = 0
        var appliedAnswerSdp: String? = null
        val appliedRemoteCandidates = mutableListOf<LocalIceCandidatePayload>()
        var failOnStart: String? = null
        var lastCallbacks: WebRtcMediaCallbacks? = null

        override fun startCaptureAndCreateOffer(
            projectionData: Intent,
            iceServers: List<WebRtcIceServerConfig>,
            profile: CaptureProfile,
            callbacks: WebRtcMediaCallbacks,
        ) {
            startCalls++
            lastCallbacks = callbacks
            val err = failOnStart
            if (err != null) {
                callbacks.onError(err)
                callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.FAILED)
                return
            }
            callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.CAPTURING)
            callbacks.onPeerConnectionStateChanged(WebRtcPeerConnectionState.NEGOTIATING)
            callbacks.onLocalOfferCreated("v=0\r\no=- 99999 2 IN IP4 127.0.0.1\r\ns=-\r\nt=0 0\r\nm=video 9 UDP/TLS/RTP/SAVPF 96\r\n")
            callbacks.onLocalIceCandidate(
                LocalIceCandidatePayload("0", 0, "candidate:1 1 udp 2122260223 192.0.2.10 51000 typ host"),
            )
        }

        override fun applyRemoteAnswer(answerSdp: String): Boolean {
            if (!answerSdp.contains("v=0")) return false
            appliedAnswerSdp = answerSdp
            return true
        }

        override fun addRemoteIceCandidate(candidate: LocalIceCandidatePayload): Boolean {
            appliedRemoteCandidates += candidate
            return true
        }

        override fun restartIce(): Boolean {
            restartIceCalls++
            return true
        }

        override fun stopAndRelease() {
            stopCalls++
        }
    }

    private class FakeWebRtcRepo(
        var iceConfigResult: AppResult<Pair<Boolean, List<WebRtcIceServerConfig>>> = AppResult.Success(
            true to listOf(
                WebRtcIceServerConfig(listOf("stun:stun.example.org:3478")),
                WebRtcIceServerConfig(listOf("turn:turn.example.org:3478"), "u", "p"),
            ),
        ),
    ) : AdvancedManagementRepository {
        var offerSubmitted: String? = null
        var consentSubmitted: Boolean? = null
        var closedReason: String? = null
        val postedDeviceCandidates = mutableListOf<Triple<String, String, Int>>()
        var pollResponse: WebRtcSignalingState = WebRtcSignalingState(
            webrtcId = "rtc_test_1",
            sessionId = "sess_1",
            state = "OFFER_CREATED",
            turnConfigured = true,
        )

        override suspend fun fetchWebRtcIceConfig() = iceConfigResult

        override suspend fun createWebRtcOffer(
            sessionId: String,
            consentGranted: Boolean,
            offerSdp: String,
        ): AppResult<WebRtcSignalingState> {
            offerSubmitted = offerSdp
            consentSubmitted = consentGranted
            pollResponse = pollResponse.copy(
                webrtcId = "rtc_test_1",
                sessionId = sessionId,
                state = "OFFER_CREATED",
                offerSdp = offerSdp,
            )
            return AppResult.Success(pollResponse)
        }

        override suspend fun pollWebRtcSession(webrtcId: String): AppResult<WebRtcSignalingState> =
            AppResult.Success(pollResponse)

        override suspend fun postIceCandidate(webrtcId: String, candidateSdp: String): AppResult<Unit> =
            postIceCandidate(webrtcId, candidateSdp, "0", 0)

        override suspend fun postIceCandidate(
            webrtcId: String,
            candidateSdp: String,
            sdpMid: String,
            sdpMLineIndex: Int,
        ): AppResult<Unit> {
            postedDeviceCandidates += Triple(candidateSdp, sdpMid, sdpMLineIndex)
            return AppResult.Success(Unit)
        }

        override suspend fun closeWebRtcSession(webrtcId: String, reason: String): AppResult<Unit> {
            closedReason = reason
            pollResponse = pollResponse.copy(state = "CLOSED", closedReason = reason)
            return AppResult.Success(Unit)
        }

        // Unused interface methods
        override suspend fun fetchFleetDevices(query: String, groupId: String, tag: String, status: String) = AppResult.Success(emptyList<FleetDeviceSummary>())
        override suspend fun uploadTelemetrySample(sample: TelemetrySampleModel) = AppResult.Success(Unit)
        override suspend fun fetchTelemetryHistory(deviceId: String, limit: Int) = AppResult.Success(emptyList<TelemetrySampleModel>())
        override suspend fun uploadAppInventory(deviceId: String, consentGranted: Boolean, apps: List<AppInventoryItem>) = AppResult.Success(Unit)
        override suspend fun fetchAppInventory(deviceId: String) = AppResult.Success(emptyList<AppInventoryItem>())
        override suspend fun uploadNetworkDiagnostics(deviceId: String, snapshot: NetworkDiagnosticsSnapshot) = AppResult.Success(Unit)
        override suspend fun fetchNetworkDiagnostics(deviceId: String) = AppResult.Failure("NA", "NA")
        override suspend fun fetchGroups() = AppResult.Success(emptyList<DeviceGroupItem>())
        override suspend fun createGroup(name: String, description: String) = AppResult.Failure("NA", "NA")
        override suspend fun assignDeviceToGroup(groupId: String, deviceId: String) = AppResult.Success(Unit)
        override suspend fun removeDeviceFromGroup(groupId: String, deviceId: String) = AppResult.Success(Unit)
        override suspend fun fetchPolicies() = AppResult.Success(emptyList<DevicePolicyItem>())
        override suspend fun createPolicy(name: String, lowBatteryPct: Int, maxSessionMinutes: Int) = AppResult.Failure("NA", "NA")
        override suspend fun assignPolicyToDevice(deviceId: String, policyId: String) = AppResult.Success(Unit)
        override suspend fun setDeviceTag(deviceId: String, tag: String) = AppResult.Success(Unit)
        override suspend fun fetchCommands(deviceId: String, status: String, commandType: String, query: String, fromEpochMs: Long?, toEpochMs: Long?, limit: Int, offset: Int) = AppResult.Success(emptyList<RemoteCommandItem>())
        override suspend fun enqueueCommand(deviceId: String, sessionId: String, commandType: String, target: String, note: String) = AppResult.Failure("NA", "NA")
        override suspend fun approveCommand(commandId: String, totpCode: String, biometricVerified: Boolean) = AppResult.Failure("NA", "NA")
        override suspend fun rejectCommand(commandId: String, reason: String) = AppResult.Success(Unit)
        override suspend fun cancelCommand(commandId: String) = AppResult.Success(Unit)
        override suspend fun fetchAlerts(deviceId: String, state: String) = AppResult.Success(emptyList<AlertEventItem>())
        override suspend fun acknowledgeAlert(alertId: String) = AppResult.Success(Unit)
        override suspend fun fetchNotificationPreferences() = AppResult.Success(NotificationPreferencesModel())
        override suspend fun updateNotificationPreferences(prefs: NotificationPreferencesModel) = AppResult.Success(prefs)
        override suspend fun fetchSecurityStatus() = AppResult.Success(SecurityStatusModel())
        override suspend fun enrollTotp() = AppResult.Failure("NA", "NA")
        override suspend fun verifyTotp(code: String) = AppResult.Failure("NA", "NA")
        override suspend fun disableTotp(code: String) = AppResult.Success(Unit)
        override suspend fun fetchSecurityEvents(deviceId: String) = AppResult.Success(emptyList<SecurityEventItem>())
        override suspend fun fetchGrants() = AppResult.Success(emptyList<TemporaryGrantItem>())
        override suspend fun createGrant(deviceId: String, scopes: List<String>, durationMinutes: Int, reason: String) = AppResult.Failure("NA", "NA")
        override suspend fun revokeGrant(grantId: String) = AppResult.Success(Unit)
        override suspend fun fetchMaintenanceWindows() = AppResult.Success(emptyList<MaintenanceWindowItem>())
        override suspend fun createMaintenanceWindow(deviceId: String, label: String, durationMinutes: Int, suppressOffline: Boolean, suppressBattery: Boolean) = AppResult.Failure("NA", "NA")
        override suspend fun deactivateMaintenanceWindow(windowId: String) = AppResult.Success(Unit)
        override suspend fun fetchReports() = AppResult.Success(emptyList<SignedDiagnosticReport>())
        override suspend fun generateSignedReport(cadence: String) = AppResult.Failure("NA", "NA")
        override suspend fun verifySignedReport(runId: String) = AppResult.Success(false)
        override suspend fun fetchTimeline(sessionId: String, deviceId: String) = AppResult.Success(emptyList<SessionTimelineItem>())
    }

    @Test
    fun `denies capture and never emits static SDP without explicit MediaProjection consent`() = runTest {
        val repo = FakeWebRtcRepo()
        val backend = FakeWebRtcMediaBackend()
        val client = WebRtcSignalingClient(repo, backend)

        // Legacy entrypoint without consent -> blocked
        assertTrue(client.startSignalingSession("sess_1", consentGranted = false) is AppResult.Failure)
        // Legacy entrypoint even WITH consent=true but NO real MediaProjection capture -> blocked (no fake 0.0.0.0 SDP!)
        val noFakeSdp = client.startSignalingSession("sess_1", consentGranted = true)
        assertTrue(noFakeSdp is AppResult.Failure)
        assertEquals("LIVE_CAPTURE_REQUIRED", (noFakeSdp as AppResult.Failure).code)

        // Live session without projection Intent -> blocked
        assertTrue(client.startLiveSession("sess_1", consentGranted = true, projectionData = null) is AppResult.Failure)
        assertEquals(0, backend.startCalls)
        assertEquals(null, repo.offerSubmitted)

        // NoOpScreenShareController rejects RESULT_CANCELED
        val noOp = NoOpScreenShareController()
        assertFalse(noOp.startSharing(Activity.RESULT_CANCELED, Intent(), "sess_1"))
        assertFalse(noOp.state.value.isSharing)
    }

    @Test
    fun `full live WebRTC offer-answer, ICE trickle, dedup, reconnect ICE restart, and cleanup succeed`() = runTest {
        val repo = FakeWebRtcRepo()
        val backend = FakeWebRtcMediaBackend()
        val client = WebRtcSignalingClient(repo, backend)

        val res = client.startLiveSession("sess_live", consentGranted = true, projectionData = Intent())
        assertTrue(res is AppResult.Success)
        // Wait briefly for IO coroutine handling onLocalOfferCreated & ICE flush
        var waited = 0
        while (repo.offerSubmitted == null && waited < 40) {
            delay(25)
            waited++
        }
        assertEquals(1, backend.startCalls)
        assertNotNull(repo.offerSubmitted)
        assertFalse(repo.offerSubmitted!!.contains("c=IN IP4 0.0.0.0"))
        assertEquals(true, repo.consentSubmitted)
        assertTrue(client.state.value.turnConfigured)

        // Local ICE candidate flushed to backend
        waited = 0
        while (repo.postedDeviceCandidates.isEmpty() && waited < 40) {
            delay(25)
            waited++
        }
        assertEquals(1, repo.postedDeviceCandidates.size)

        // Viewer answers & posts remote ICE candidate (with duplicate check)
        repo.pollResponse = repo.pollResponse.copy(
            state = "ANSWER_SET",
            answerSdp = "v=0\r\no=- 88888 2 IN IP4 127.0.0.1\r\ns=-\r\nt=0 0\r\n",
            iceCandidates = listOf(
                WebRtcIceCandidateRecord("cand_v1", "VIEWER", "0", 0, "candidate:2 1 udp 2122260223 198.51.100.5 52000 typ host"),
                WebRtcIceCandidateRecord("cand_d1", "DEVICE", "0", 0, "candidate:1 1 udp 2122260223 192.0.2.10 51000 typ host"),
            ),
        )
        client.refreshSignalingSession()
        client.refreshSignalingSession() // second poll must NOT re-apply cand_v1
        assertNotNull(backend.appliedAnswerSdp)
        assertEquals(1, backend.appliedRemoteCandidates.size)
        assertEquals("candidate:2 1 udp 2122260223 198.51.100.5 52000 typ host", backend.appliedRemoteCandidates.single().candidate)

        // Connection becomes CONNECTED -> live video streaming true
        backend.lastCallbacks?.onPeerConnectionStateChanged(WebRtcPeerConnectionState.CONNECTED)
        assertTrue(client.state.value.isLiveVideoStreaming)

        // Transient network interruption -> RECONNECTING triggers ICE restart
        backend.lastCallbacks?.onPeerConnectionStateChanged(WebRtcPeerConnectionState.RECONNECTING)
        assertEquals(1, backend.restartIceCalls)
        assertFalse(client.state.value.isLiveVideoStreaming)

        // Graceful disconnect releases backend & closes backend signaling
        client.stopSignalingSession("Stopped by device owner")
        assertTrue(backend.stopCalls >= 1)
        assertEquals("Stopped by device owner", repo.closedReason)
        assertEquals(WebRtcPeerConnectionState.CLOSED, client.state.value.peerState)
        assertFalse(client.state.value.isLiveVideoStreaming)
    }

    @Test
    fun `handles encoder failure, peer failure, ICE config failure, and projection revoke cleanly`() = runTest {
        // 1. ICE config auth failure fails closed without starting capture
        val failRepo = FakeWebRtcRepo(iceConfigResult = AppResult.Failure("UNAUTHORIZED", "Session expired"))
        val backend1 = FakeWebRtcMediaBackend()
        val client1 = WebRtcSignalingClient(failRepo, backend1)
        assertTrue(client1.startLiveSession("sess_fail", true, Intent()) is AppResult.Failure)
        assertEquals(0, backend1.startCalls)
        assertEquals(WebRtcPeerConnectionState.FAILED, client1.state.value.peerState)

        // 2. Encoder / VirtualDisplay init failure marks FAILED cleanly
        val okRepo = FakeWebRtcRepo()
        val failBackend = FakeWebRtcMediaBackend().apply { failOnStart = "Hardware VP8 encoder unavailable" }
        val client2 = WebRtcSignalingClient(okRepo, failBackend)
        client2.startLiveSession("sess_enc", true, Intent())
        assertEquals(WebRtcPeerConnectionState.FAILED, client2.state.value.peerState)
        assertEquals("Hardware VP8 encoder unavailable", client2.state.value.lastError)
        assertFalse(client2.state.value.isLiveVideoStreaming)

        // 3. System MediaProjection revoke terminates capture & signaling immediately
        val okBackend = FakeWebRtcMediaBackend()
        val client3 = WebRtcSignalingClient(okRepo, okBackend)
        client3.startLiveSession("sess_rev", true, Intent())
        okBackend.lastCallbacks?.onProjectionStopped()
        var waited = 0
        while (client3.state.value.peerState != WebRtcPeerConnectionState.CLOSED && waited < 40) {
            delay(25)
            waited++
        }
        assertEquals(WebRtcPeerConnectionState.CLOSED, client3.state.value.peerState)
        assertTrue(okBackend.stopCalls >= 1)
    }

    @Test
    fun `AndroidScreenShareController tracks honest WebRTC status and resets on stop`() {
        val ctx = RuntimeEnvironment.getApplication()
        val clock = object : com.tarms.app.core.common.TimeProvider {
            override fun nowEpochMs(): Long = 1_760_000_000_000L
        }
        val controller = AndroidScreenShareController(ctx, clock)
        assertFalse(controller.startSharing(Activity.RESULT_CANCELED, null, "sess_x"))
        assertFalse(controller.state.value.isSharing)

        controller.markStarted("sess_x")
        assertTrue(controller.state.value.isSharing)
        assertFalse(controller.state.value.isLiveVideoStreaming)

        controller.updateWebRtcStatus("CONNECTED", isLiveVideoStreaming = true, turnConfigured = true)
        assertTrue(controller.state.value.isLiveVideoStreaming)
        assertTrue(controller.state.value.turnConfigured)

        controller.stopSharing("Owner stopped share")
        assertFalse(controller.state.value.isSharing)
        assertFalse(controller.state.value.isLiveVideoStreaming)
        assertEquals("CLOSED", controller.state.value.webrtcPeerState)
    }
}
