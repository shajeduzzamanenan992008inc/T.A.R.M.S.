package com.tarms.app.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.tarms.app.core.common.TimeProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class ScreenShareState(
    val isSharing: Boolean = false,
    val isLiveVideoStreaming: Boolean = false,
    val webrtcPeerState: String = "IDLE",
    val turnConfigured: Boolean = false,
    val sessionId: String? = null,
    val startedAtEpochMs: Long? = null,
    val statusText: String = "Guided screen share is off.",
    val lastError: String? = null,
    val isPendingStart: Boolean = false,
)

interface ScreenShareController {
    val state: StateFlow<ScreenShareState>
    fun startSharing(resultCode: Int, data: Intent?, sessionId: String): Boolean
    fun stopSharing(reason: String = "Stopped by device owner")
}

class NoOpScreenShareController : ScreenShareController {
    private val mutableState = MutableStateFlow(ScreenShareState())
    override val state: StateFlow<ScreenShareState> = mutableState.asStateFlow()

    override fun startSharing(resultCode: Int, data: Intent?, sessionId: String): Boolean {
        if (resultCode != Activity.RESULT_OK || data == null || sessionId.isBlank()) {
            mutableState.value = ScreenShareState(
                isSharing = false,
                lastError = "System screen capture consent was cancelled or denied.",
            )
            return false
        }
        mutableState.value = ScreenShareState(
            isSharing = true,
            sessionId = sessionId,
            statusText = "Guided screen share active.",
        )
        return true
    }

    override fun stopSharing(reason: String) {
        mutableState.value = ScreenShareState(
            isSharing = false,
            sessionId = null,
            startedAtEpochMs = null,
            statusText = reason,
        )
    }
}

@Singleton
class AndroidScreenShareController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider,
) : ScreenShareController {

    private val mutableState = MutableStateFlow(ScreenShareState())
    override val state: StateFlow<ScreenShareState> = mutableState.asStateFlow()

    override fun startSharing(resultCode: Int, data: Intent?, sessionId: String): Boolean {
        if (resultCode != Activity.RESULT_OK || data == null || sessionId.isBlank()) {
            mutableState.value = ScreenShareState(
                isSharing = false,
                isPendingStart = false,
                statusText = "Guided screen share is off.",
                lastError = "System screen capture consent was denied or cancelled.",
            )
            return false
        }
        val intent = ScreenShareForegroundService.createStartIntent(
            context = context,
            resultCode = resultCode,
            projectionData = data,
            sessionId = sessionId,
        )
        mutableState.value = ScreenShareState(
            isSharing = false,
            isPendingStart = true,
            sessionId = sessionId,
            startedAtEpochMs = null,
            statusText = "Starting MediaProjection foreground session…",
            lastError = null,
        )
        return try {
            ContextCompat.startForegroundService(context, intent)
            true
        } catch (e: Exception) {
            markFailed(e.message ?: "Android blocked starting the screen share foreground service.")
            false
        }
    }

    override fun stopSharing(reason: String) {
        val wasActiveOrPending = mutableState.value.isSharing || mutableState.value.isPendingStart
        mutableState.value = ScreenShareState(
            isSharing = false,
            isPendingStart = false,
            sessionId = null,
            startedAtEpochMs = null,
            statusText = reason,
            lastError = null,
        )
        if (wasActiveOrPending) {
            runCatching {
                context.startService(ScreenShareForegroundService.createStopIntent(context, reason))
            }
        }
    }

    internal fun markStarted(sessionId: String) {
        mutableState.value = ScreenShareState(
            isSharing = true,
            isPendingStart = false,
            sessionId = sessionId,
            startedAtEpochMs = timeProvider.nowEpochMs(),
            statusText = "Guided screen share active with foreground notification (zero disk capture).",
            lastError = null,
        )
    }

    internal fun markFailed(error: String) {
        mutableState.value = ScreenShareState(
            isSharing = false,
            isPendingStart = false,
            sessionId = null,
            startedAtEpochMs = null,
            statusText = "Guided screen share stopped.",
            lastError = error,
        )
    }

    internal fun updateWebRtcStatus(
        peerState: String,
        isLiveVideoStreaming: Boolean,
        turnConfigured: Boolean,
        error: String? = null,
    ) {
        val current = mutableState.value
        if (!current.isSharing && !current.isPendingStart && error == null) return
        mutableState.value = current.copy(
            isLiveVideoStreaming = isLiveVideoStreaming,
            webrtcPeerState = peerState,
            turnConfigured = turnConfigured,
            lastError = error ?: current.lastError,
            statusText = when {
                isLiveVideoStreaming -> "Live WebRTC screen share streaming (encrypted peer-to-peer, zero disk capture)."
                peerState == "RECONNECTING" -> "Screen share reconnecting (ICE restart in progress)…"
                peerState == "NEGOTIATING" -> "Negotiating WebRTC SDP/ICE with authenticated viewer…"
                peerState == "FAILED" -> error ?: "WebRTC peer connection failed."
                else -> current.statusText
            },
        )
    }

    internal fun markStopped(reason: String) {
        mutableState.value = ScreenShareState(
            isSharing = false,
            isLiveVideoStreaming = false,
            webrtcPeerState = "CLOSED",
            sessionId = null,
            startedAtEpochMs = null,
            statusText = reason,
            lastError = null,
        )
    }
}
