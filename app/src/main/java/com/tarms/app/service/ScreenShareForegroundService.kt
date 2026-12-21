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
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.IntentCompat
import com.tarms.app.R
import com.tarms.app.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ScreenShareForegroundService : Service() {

    @Inject
    lateinit var controller: AndroidScreenShareController

    private var mediaProjection: MediaProjection? = null
    private var projectionCallback: MediaProjection.Callback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SCREEN_SHARE -> {
                val reason = intent.getStringExtra(EXTRA_STOP_REASON)
                    ?: "Guided screen share stopped by device owner."
                stopProjectionAndSelf(reason)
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
                startProjection(resultCode, data, sessionId)
                return START_NOT_STICKY
            }
            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    private fun startProjection(resultCode: Int, data: Intent, sessionId: String) {
        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            if (manager == null) {
                controller.markFailed("MediaProjection service is unavailable on this device.")
                stopForegroundAndSelf()
                return
            }
            val projection = manager.getMediaProjection(resultCode, data)
            if (projection == null) {
                controller.markFailed("System did not issue a MediaProjection session.")
                stopForegroundAndSelf()
                return
            }
            val callback = object : MediaProjection.Callback() {
                override fun onStop() {
                    controller.markStopped("Screen share stopped by Android system.")
                    cleanupProjectionOnly()
                    stopForegroundAndSelf()
                }
            }
            projection.registerCallback(callback, Handler(Looper.getMainLooper()))
            mediaProjection = projection
            projectionCallback = callback
            controller.markStarted(sessionId)
        } catch (e: Exception) {
            controller.markFailed(e.message ?: "Unable to start MediaProjection.")
            stopForegroundAndSelf()
        }
    }

    private fun stopProjectionAndSelf(reason: String) {
        cleanupProjectionOnly()
        controller.markStopped(reason)
        stopForegroundAndSelf()
    }

    private fun cleanupProjectionOnly() {
        val proj = mediaProjection
        val cb = projectionCallback
        mediaProjection = null
        projectionCallback = null
        if (proj != null) {
            runCatching {
                if (cb != null) proj.unregisterCallback(cb)
            }
            runCatching { proj.stop() }
        }
    }

    private fun stopForegroundAndSelf() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        val hadActiveProjection = mediaProjection != null
        cleanupProjectionOnly()
        if (hadActiveProjection || controller.state.value.isSharing || controller.state.value.isPendingStart) {
            controller.markStopped("Guided screen share ended.")
        }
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
