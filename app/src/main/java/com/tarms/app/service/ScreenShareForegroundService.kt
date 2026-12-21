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
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.IntentCompat
import com.tarms.app.R
import com.tarms.app.control.capture.DeviceCaptureManager
import com.tarms.app.core.common.AppResult
import com.tarms.app.networking.webrtc.CaptureProfile
import com.tarms.app.networking.webrtc.WebRtcSignalingClient
import com.tarms.app.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

/**
 * Foreground service (`foregroundServiceType="mediaProjection"`) owning the single-use
 * Android `MediaProjection` consent token for:
 * 1. Live WebRTC screen sharing (paired remote support session with backend ICE/TURN).
 * 2. Real local on-device `MediaProjection` + `VirtualDisplay` live capture (when started
 *    from AI Control Center without a paired remote backend).
 * 3. One-shot real `MediaProjection` screenshot capture saved to `Pictures/T.A.R.M.S.`.
 */
@AndroidEntryPoint
class ScreenShareForegroundService : Service() {

    @Inject
    lateinit var controller: AndroidScreenShareController

    @Inject
    lateinit var webRtcSignalingClient: WebRtcSignalingClient

    @Inject
    lateinit var deviceCaptureManager: DeviceCaptureManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var stateObserverJob: Job? = null
    private var sessionActive = false
    private var sawActiveRtcState = false

    private var localProjection: MediaProjection? = null
    private var localVirtualDisplay: VirtualDisplay? = null
    private var localImageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private val localFrameCount = AtomicLong(0L)
    private val screenshotCompleted = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SCREEN_SHARE -> {
                val reason = intent.getStringExtra(EXTRA_STOP_REASON)
                    ?: "Guided screen share stopped by device owner."
                stopSessionAndSelf(reason)
                return START_NOT_STICKY
            }
            ACTION_CAPTURE_SCREENSHOT -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data = IntentCompat.getParcelableExtra(intent, EXTRA_PROJECTION_DATA, Intent::class.java)
                if (resultCode != Activity.RESULT_OK || data == null) {
                    deviceCaptureManager.markScreenshotFailed("Screen capture consent was cancelled or invalid.")
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (!startMediaProjectionForeground("Capturing one-shot screenshot…")) {
                    deviceCaptureManager.markScreenshotFailed("Android denied starting screenshot foreground service.")
                    stopSelf()
                    return START_NOT_STICKY
                }
                captureOneShotScreenshot(resultCode, data)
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
                if (!startMediaProjectionForeground("Session ${sessionId.take(10)}… active · Tap Stop to end immediately")) {
                    return START_NOT_STICKY
                }
                if (sessionId == LOCAL_OWNER_SESSION_ID) {
                    startLocalCaptureSession(resultCode, data, sessionId, "Local screen share active (zero disk capture · no remote viewer configured).")
                } else {
                    startLiveWebRtcSession(resultCode, data, sessionId)
                }
                return START_NOT_STICKY
            }
            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    private fun startMediaProjectionForeground(contentText: String): Boolean {
        ensureNotificationChannel()
        val notification = buildOngoingNotification(contentText)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        return try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            true
        } catch (e: Exception) {
            controller.markFailed(e.message ?: "Android denied starting mediaProjection foreground service.")
            stopSelf()
            false
        }
    }

    private fun computeCaptureProfile(): CaptureProfile {
        val dm = resources.displayMetrics
        val rawW = dm.widthPixels.coerceAtLeast(360)
        val rawH = dm.heightPixels.coerceAtLeast(360)
        val maxSide = 1280f
        val scale = (maxSide / maxOf(rawW, rawH).toFloat()).coerceAtMost(1f)
        val evenW = (((rawW * scale).toInt() / 2) * 2).coerceAtLeast(240)
        val evenH = (((rawH * scale).toInt() / 2) * 2).coerceAtLeast(240)
        return CaptureProfile(width = evenW, height = evenH, fps = 15)
    }

    private fun startLiveWebRtcSession(resultCode: Int, data: Intent, sessionId: String) {
        releaseLocalCapture()
        sessionActive = true
        sawActiveRtcState = false
        val profile = computeCaptureProfile()
        val resLabel = "${profile.width}×${profile.height}"
        controller.markStarted(sessionId, resolution = resLabel)

        serviceScope.launch {
            val result = webRtcSignalingClient.startLiveSession(
                sessionId = sessionId,
                consentGranted = true,
                projectionData = data,
                profile = profile,
            )
            if (!sessionActive) return@launch
            if (result is AppResult.Failure) {
                // If signaling backend is unavailable, fall back to real local MediaProjection capture
                // only when explicitly requested locally; otherwise report real failure & release cleanly.
                if (result.code.contains("NETWORK", ignoreCase = true) ||
                    result.code.contains("UNCONFIGURED", ignoreCase = true) ||
                    result.code.contains("BACKEND", ignoreCase = true)
                ) {
                    startLocalCaptureSession(
                        resultCode = resultCode,
                        data = data,
                        sessionId = sessionId,
                        note = "Local MediaProjection capture active ($resLabel). Remote signaling unavailable: ${result.message}",
                    )
                } else {
                    sessionActive = false
                    controller.markFailed(result.message)
                    stopForegroundAndSelf()
                }
            } else {
                observeWebRtcState()
            }
        }
    }

    private fun observeWebRtcState() {
        stateObserverJob?.cancel()
        stateObserverJob = serviceScope.launch {
            webRtcSignalingClient.state.collectLatest { rtc ->
                if (!sessionActive) return@collectLatest
                if (rtc.state != "CLOSED" && rtc.state != "IDLE") {
                    sawActiveRtcState = true
                }
                // Ignore the transient reset emission emitted while starting a brand-new session.
                val isStartupReset = !sawActiveRtcState &&
                    rtc.closedReason.equals("Starting new screen-share session", ignoreCase = true)
                if (isStartupReset) return@collectLatest

                controller.updateWebRtcStatus(
                    peerState = rtc.peerState.name,
                    isLiveVideoStreaming = rtc.isLiveVideoStreaming,
                    turnConfigured = rtc.turnConfigured,
                    error = rtc.lastError,
                )
                if (sawActiveRtcState && rtc.state == "CLOSED" && rtc.closedReason.isNotBlank()) {
                    sessionActive = false
                    controller.markStopped(rtc.closedReason)
                    stopForegroundAndSelf()
                }
            }
        }
    }

    private fun startLocalCaptureSession(resultCode: Int, data: Intent, sessionId: String, note: String) {
        releaseLocalCapture()
        sessionActive = true
        localFrameCount.set(0L)
        val profile = computeCaptureProfile()
        val resLabel = "${profile.width}×${profile.height}"
        val densityDpi = resources.displayMetrics.densityDpi

        val handlerThread = HandlerThread("TarmsLocalScreenCapture").apply { start() }
        captureThread = handlerThread
        val handler = Handler(handlerThread.looper)

        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                ?: throw IllegalStateException("MediaProjectionManager unavailable.")
            val projection = manager.getMediaProjection(resultCode, data)
                ?: throw IllegalStateException("Android returned null MediaProjection.")
            localProjection = projection

            // Android 14+ requires registering MediaProjection.Callback BEFORE createVirtualDisplay.
            projection.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        if (sessionActive) {
                            sessionActive = false
                            releaseLocalCapture()
                            controller.markStopped("Screen sharing stopped by system.")
                            stopForegroundAndSelf()
                        }
                    }
                },
                handler,
            )

            val reader = ImageReader.newInstance(profile.width, profile.height, PixelFormat.RGBA_8888, 2)
            localImageReader = reader
            reader.setOnImageAvailableListener({ ir ->
                val img = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                try {
                    val count = localFrameCount.incrementAndGet()
                    if (count == 1L || count % 15L == 0L) {
                        controller.updateLocalCaptureStats(count, resLabel)
                    }
                } finally {
                    img.close()
                }
            }, handler)

            localVirtualDisplay = projection.createVirtualDisplay(
                "TarmsLocalScreenShare",
                profile.width,
                profile.height,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                handler,
            )
            controller.markLocalStarted(sessionId, resLabel, note)
        } catch (e: Exception) {
            sessionActive = false
            releaseLocalCapture()
            controller.markFailed(e.message ?: "Failed to start local screen capture.")
            stopForegroundAndSelf()
        }
    }

    private fun captureOneShotScreenshot(resultCode: Int, data: Intent) {
        releaseLocalCapture()
        screenshotCompleted.set(false)
        deviceCaptureManager.markScreenshotStarted("Capturing screen frame via MediaProjection…")

        val dm = resources.displayMetrics
        val width = dm.widthPixels.coerceAtLeast(360)
        val height = dm.heightPixels.coerceAtLeast(360)
        val densityDpi = dm.densityDpi

        val handlerThread = HandlerThread("TarmsScreenshotCapture").apply { start() }
        captureThread = handlerThread
        val handler = Handler(handlerThread.looper)

        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                ?: throw IllegalStateException("MediaProjectionManager unavailable.")
            val projection = manager.getMediaProjection(resultCode, data)
                ?: throw IllegalStateException("Android returned null MediaProjection.")
            localProjection = projection

            projection.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        if (screenshotCompleted.compareAndSet(false, true)) {
                            deviceCaptureManager.markScreenshotFailed("Screen capture revoked before frame was ready.")
                        }
                        releaseLocalCapture()
                        stopForegroundAndSelf()
                    }
                },
                handler,
            )

            val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            localImageReader = reader
            reader.setOnImageAvailableListener({ ir ->
                val img = runCatching { ir.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                try {
                    if (!screenshotCompleted.compareAndSet(false, true)) return@setOnImageAvailableListener
                    val plane = img.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * img.width
                    val paddedWidth = img.width + rowPadding / pixelStride
                    val padded = Bitmap.createBitmap(paddedWidth, img.height, Bitmap.Config.ARGB_8888)
                    padded.copyPixelsFromBuffer(buffer)
                    val cropped = if (paddedWidth != img.width) {
                        Bitmap.createBitmap(padded, 0, 0, img.width, img.height).also { padded.recycle() }
                    } else {
                        padded
                    }
                    serviceScope.launch {
                        deviceCaptureManager.saveBitmapAsScreenshot(cropped, "MediaProjection")
                        cropped.recycle()
                        releaseLocalCapture()
                        stopForegroundAndSelf()
                    }
                } catch (e: Exception) {
                    deviceCaptureManager.markScreenshotFailed(e.message ?: "Failed to decode screenshot frame.")
                    releaseLocalCapture()
                    stopForegroundAndSelf()
                } finally {
                    img.close()
                }
            }, handler)

            localVirtualDisplay = projection.createVirtualDisplay(
                "TarmsOneShotScreenshot",
                width,
                height,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                handler,
            )

            // Safety timeout if compositor produces no frame
            serviceScope.launch {
                delay(SCREENSHOT_TIMEOUT_MS)
                if (screenshotCompleted.compareAndSet(false, true)) {
                    deviceCaptureManager.markScreenshotFailed("Timed out waiting for screen frame.")
                    releaseLocalCapture()
                    stopForegroundAndSelf()
                }
            }
        } catch (e: Exception) {
            screenshotCompleted.set(true)
            deviceCaptureManager.markScreenshotFailed(e.message ?: "Unable to capture screenshot.")
            releaseLocalCapture()
            stopForegroundAndSelf()
        }
    }

    private fun releaseLocalCapture() {
        runCatching { localVirtualDisplay?.release() }
        localVirtualDisplay = null
        runCatching { localImageReader?.setOnImageAvailableListener(null, null) }
        runCatching { localImageReader?.close() }
        localImageReader = null
        runCatching { localProjection?.stop() }
        localProjection = null
        runCatching { captureThread?.quitSafely() }
        captureThread = null
    }

    private fun stopSessionAndSelf(reason: String) {
        sessionActive = false
        sawActiveRtcState = false
        stateObserverJob?.cancel()
        stateObserverJob = null
        releaseLocalCapture()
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
        sawActiveRtcState = false
        stateObserverJob?.cancel()
        stateObserverJob = null
        releaseLocalCapture()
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

    private fun buildOngoingNotification(contentText: String): Notification {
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
            .setContentText(contentText)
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
        const val ACTION_CAPTURE_SCREENSHOT = "com.tarms.app.action.CAPTURE_SCREENSHOT"
        const val LOCAL_OWNER_SESSION_ID = "local-owner-share"
        private const val EXTRA_RESULT_CODE = "extra_result_code"
        private const val EXTRA_PROJECTION_DATA = "extra_projection_data"
        private const val EXTRA_SESSION_ID = "extra_session_id"
        private const val EXTRA_STOP_REASON = "extra_stop_reason"
        private const val CHANNEL_ID = "tarms_screen_share_channel"
        private const val NOTIFICATION_ID = 4102
        private const val SCREENSHOT_TIMEOUT_MS = 4_000L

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

        fun createScreenshotIntent(
            context: Context,
            resultCode: Int,
            projectionData: Intent,
        ): Intent = Intent(context, ScreenShareForegroundService::class.java).apply {
            action = ACTION_CAPTURE_SCREENSHOT
            putExtra(EXTRA_RESULT_CODE, resultCode)
            putExtra(EXTRA_PROJECTION_DATA, projectionData)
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
