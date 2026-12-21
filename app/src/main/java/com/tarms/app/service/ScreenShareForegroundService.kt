package com.tarms.app.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.IntentCompat
import com.tarms.app.R
import com.tarms.app.networking.webrtc.WebRtcSignalingClient
import com.tarms.app.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Foreground service (`foregroundServiceType="mediaProjection"`) owning the single-use
 * Android `MediaProjection` consent token and coordinating live WebRTC screen sharing.
 *
 * Android 14+ correctness note:
 * The consent [Intent] is passed **once** to [WebRtcSignalingClient.startLiveSession] →
 * `ScreenCapturerAndroid` (which creates the real `VirtualDisplay` and registers a
 * `MediaProjection.Callback`). We intentionally do NOT call `getMediaProjection()` twice.
 */
@AndroidEntryPoint
class ScreenShareForegroundService : Service() {

    @Inject
    lateinit var controller: AndroidScreenShareController

    @Inject
    lateinit var webRtcSignalingClient: WebRtcSignalingClient

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var stateObserverJob: Job? = null
    private var sessionActive = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SCREEN_SHARE -> {
                val reason = intent.getStringExtra(EXTRA_STOP_REASON)
                    ?: "Guided screen share stopped by device owner."
                stopSessionAndSelf(reason)
                return START_NOT_STICKY
            }
            ACTION_START_SCREEN_SHARE -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data = IntentCompat.getParcelableExtra(intent, EXTRA_PROJECTION_DATA, Intent::class.java)
                val sessionId = intent.getStringExtra(EXTRA_SESSION_ID).orEmpty()
                if (resultCode != Activity.RESULT_OK || data == null || sessionId.isBlank()) {
                    controller.markFailed("Screen share consent payload was invalid.")
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureNotificationChannel()
                val notification = buildOngoingNotification(sessionId)
                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                } else {
                    0
                }
                try {
                    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
                } catch (e: Exception) {
                    controller.markFailed(e.message ?: "Android denied starting mediaProjection foreground service.")
                    stopSelf()
                    return START_NOT_STICKY
                }
                startLiveWebRtcSession(data, sessionId)
                return START_NOT_STICKY
            }
            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    private fun startLiveWebRtcSession(data: Intent, sessionId: String) {
        sessionActive = true
        controller.markStarted(sessionId)
        observeWebRtcState()

        serviceScope.launch {
            val result = webRtcSignalingClient.startLiveSession(
                sessionId = sessionId,
                consentGranted = true,
                projectionData = data,
            )
            if (result is com.tarms.app.core.common.AppResult.Failure) {
                controller.updateWebRtcStatus(
                    peerState = "FAILED",
                    isLiveVideoStreaming = false,
                    turnConfigured = false,
                    error = result.message,
                )
            }
        }
    }

    private fun observeWebRtcState() {
        stateObserverJob?.cancel()
        stateObserverJob = serviceScope.launch {
            webRtcSignalingClient.state.collectLatest { rtc ->
                if (!sessionActive) return@collectLatest
                controller.updateWebRtcStatus(
                    peerState = rtc.peerState.name,
                    isLiveVideoStreaming = rtc.isLiveVideoStreaming,
                    turnConfigured = rtc.turnConfigured,
                    error = rtc.lastError,
                )
                if (rtc.state == "CLOSED" && rtc.closedReason.isNotBlank()) {
                    sessionActive = false
                    controller.markStopped(rtc.closedReason)
                    stopForegroundAndSelf()
                }
            }
        }
    }

    private fun stopSessionAndSelf(reason: String) {
        sessionActive = false
        stateObserverJob?.cancel()
        stateObserverJob = null
        serviceScope.launch {
            runCatching { webRtcSignalingClient.stopSignalingSession(reason) }
        }
        controller.markStopped(reason)
        stopForegroundAndSelf()
    }

    private fun stopForegroundAndSelf() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        val wasActive = sessionActive
        sessionActive = false
        stateObserverJob?.cancel()
        stateObserverJob = null
        if (wasActive || controller.state.value.isSharing || controller.state.value.isPendingStart) {
            runCatching {
                kotlinx.coroutines.runBlocking {
                    webRtcSignalingClient.stopSignalingSession("Screen share service terminated.")
                }
            }
            controller.markStopped("Guided screen share ended.")
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager != null && manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.screen_share_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.screen_share_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildOngoingNotification(sessionId: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = createStopIntent(this, "Stopped from notification action")
        val stopPending = PendingIntent.getService(
            this,
            1002,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle(getString(R.string.screen_share_notif_title))
            .setContentText("Session ${sessionId.take(10)}… active · Tap Stop to end immediately")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(
                android.R.drawable.ic_media_pause,
                getString(R.string.action_stop_screen_share),
                stopPending,
            )
            .build()
    }

    companion object {
        const val ACTION_START_SCREEN_SHARE = "com.tarms.app.action.START_SCREEN_SHARE"
        const val ACTION_STOP_SCREEN_SHARE = "com.tarms.app.action.STOP_SCREEN_SHARE"
        private const val EXTRA_RESULT_CODE = "extra_result_code"
        private const val EXTRA_PROJECTION_DATA = "extra_projection_data"
        private const val EXTRA_SESSION_ID = "extra_session_id"
        private const val EXTRA_STOP_REASON = "extra_stop_reason"
        private const val CHANNEL_ID = "tarms_screen_share_channel"
        private const val NOTIFICATION_ID = 4102

        fun createStartIntent(
            context: Context,
            resultCode: Int,
            projectionData: Intent,
            sessionId: String,
        ): Intent = Intent(context, ScreenShareForegroundService::class.java).apply {
            action = ACTION_START_SCREEN_SHARE
            putExtra(EXTRA_RESULT_CODE, resultCode)
            putExtra(EXTRA_PROJECTION_DATA, projectionData)
            putExtra(EXTRA_SESSION_ID, sessionId)
        }

        fun createStopIntent(
            context: Context,
            reason: String = "Stopped by device owner",
        ): Intent = Intent(context, ScreenShareForegroundService::class.java).apply {
            action = ACTION_STOP_SCREEN_SHARE
            putExtra(EXTRA_STOP_REASON, reason)
        }
    }
}
