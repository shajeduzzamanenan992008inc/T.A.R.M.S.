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
    val sessionId: String? = null,
    val startedAtEpochMs: Long? = null,
    val statusText: String = "Guided screen share is off.",
    val lastError: String? = null,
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
            isSharing = true,
            sessionId = sessionId,
            startedAtEpochMs = timeProvider.nowEpochMs(),
            statusText = "Starting MediaProjection foreground session…",
            lastError = null,
        )
        ContextCompat.startForegroundService(context, intent)
        return true
    }

    override fun stopSharing(reason: String) {
        val wasSharing = mutableState.value.isSharing
        mutableState.value = ScreenShareState(
            isSharing = false,
            sessionId = null,
            startedAtEpochMs = null,
            statusText = reason,
            lastError = null,
        )
        if (wasSharing) {
            runCatching {
                context.startService(ScreenShareForegroundService.createStopIntent(context, reason))
            }
        }
    }

    internal fun markStarted(sessionId: String) {
        mutableState.value = ScreenShareState(
            isSharing = true,
            sessionId = sessionId,
            startedAtEpochMs = timeProvider.nowEpochMs(),
            statusText = "Guided screen share active with foreground notification (zero disk capture).",
            lastError = null,
        )
    }

    internal fun markFailed(error: String) {
        mutableState.value = ScreenShareState(
            isSharing = false,
            sessionId = null,
            startedAtEpochMs = null,
            statusText = "Guided screen share stopped.",
            lastError = error,
        )
    }

    internal fun markStopped(reason: String) {
        mutableState.value = ScreenShareState(
            isSharing = false,
            sessionId = null,
            startedAtEpochMs = null,
            statusText = reason,
            lastError = null,
        )
    }
}
