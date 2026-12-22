package com.tarms.app.control

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import com.tarms.app.command.ScrollDirection
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

sealed interface GestureDispatchResult {
    data object Completed : GestureDispatchResult
    data object Cancelled : GestureDispatchResult
    data object TimedOut : GestureDispatchResult
    data object Rejected : GestureDispatchResult
    data class InvalidParameters(val reason: String) : GestureDispatchResult
}

/**
 * Privacy-isolated AccessibilityService limited to owner-authorized global actions
 * (Back, Home, Recents, Notifications, Quick Settings, Lock Screen on API 28+) and
 * explicit on-demand gesture dispatch (tap, swipe, long press, scroll).
 *
 * `canRetrieveWindowContent` is permanently false in `tarms_accessibility_service.xml`, and
 * [onAccessibilityEvent] performs zero inspection, reading, or logging of screen content.
 */
class TarmsAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        com.tarms.app.service.TarmsAccessibilityBridge.setControlServiceConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no-op: screen content reading and UI monitoring are permanently disabled.
    }

    override fun onInterrupt() {
        // No continuous feedback state held.
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
            com.tarms.app.service.TarmsAccessibilityBridge.setControlServiceConnected(false)
        }
        super.onDestroy()
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun performRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun performNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    fun performQuickSettings(): Boolean = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)

    fun performLockScreen(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }

    fun takeScreenshotBitmap(onResult: (Result<Bitmap>) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            onResult(Result.failure(UnsupportedOperationException("Accessibility screenshot requires Android 11+ (API 30+).")))
            return
        }
        try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(screenshot: ScreenshotResult) {
                        val buffer = screenshot.hardwareBuffer
                        try {
                            val wrapped = Bitmap.wrapHardwareBuffer(buffer, screenshot.colorSpace)
                            if (wrapped == null) {
                                onResult(Result.failure(IllegalStateException("Failed to wrap screenshot buffer.")))
                                return
                            }
                            val software = wrapped.copy(Bitmap.Config.ARGB_8888, false)
                            wrapped.recycle()
                            if (software == null) {
                                onResult(Result.failure(IllegalStateException("Failed to copy screenshot bitmap.")))
                                return
                            }
                            onResult(Result.success(software))
                        } catch (e: Exception) {
                            onResult(Result.failure(e))
                        } finally {
                            buffer.close()
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        val reason = when (errorCode) {
                            ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT -> "Please wait a moment before taking another screenshot."
                            ERROR_TAKE_SCREENSHOT_NO_ACCESSIBILITY_ACCESS -> "Re-enable T.A.R.M.S. Accessibility Service to allow screenshots."
                            else -> {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                    errorCode == ERROR_TAKE_SCREENSHOT_SECURE_WINDOW
                                ) {
                                    "Blocked by a secure/protected window (FLAG_SECURE)."
                                } else {
                                    "Android screenshot failed (code $errorCode)."
                                }
                            }
                        }
                        onResult(Result.failure(IllegalStateException(reason)))
                    }
                },
            )
        } catch (e: Exception) {
            onResult(Result.failure(e))
        }
    }

    suspend fun performTap(x: Float, y: Float): GestureDispatchResult {
        if (!x.isFinite() || !y.isFinite() || x < 0f || y < 0f) {
            return GestureDispatchResult.InvalidParameters("Tap coordinates must be non-negative finite numbers.")
        }
        val path = Path().apply { moveTo(x, y) }
        return dispatchStroke(path, durationMs = DEFAULT_TAP_DURATION_MS)
    }

    suspend fun performLongPress(
        x: Float,
        y: Float,
        durationMs: Long = DEFAULT_LONG_PRESS_DURATION_MS,
    ): GestureDispatchResult {
        if (!x.isFinite() || !y.isFinite() || x < 0f || y < 0f) {
            return GestureDispatchResult.InvalidParameters("Long-press coordinates must be non-negative finite numbers.")
        }
        if (durationMs !in MIN_LONG_PRESS_MS..MAX_GESTURE_DURATION_MS) {
            return GestureDispatchResult.InvalidParameters(
                "Long-press duration must be between ${MIN_LONG_PRESS_MS}ms and ${MAX_GESTURE_DURATION_MS}ms.",
            )
        }
        val path = Path().apply { moveTo(x, y) }
        return dispatchStroke(path, durationMs = durationMs)
    }

    suspend fun performSwipe(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        durationMs: Long = DEFAULT_SWIPE_DURATION_MS,
    ): GestureDispatchResult {
        if (!x1.isFinite() || !y1.isFinite() || !x2.isFinite() || !y2.isFinite() ||
            x1 < 0f || y1 < 0f || x2 < 0f || y2 < 0f
        ) {
            return GestureDispatchResult.InvalidParameters("Swipe coordinates must be non-negative finite numbers.")
        }
        if (durationMs !in MIN_SWIPE_DURATION_MS..MAX_GESTURE_DURATION_MS) {
            return GestureDispatchResult.InvalidParameters(
                "Swipe duration must be between ${MIN_SWIPE_DURATION_MS}ms and ${MAX_GESTURE_DURATION_MS}ms.",
            )
        }
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        return dispatchStroke(path, durationMs = durationMs)
    }

    suspend fun performScroll(direction: ScrollDirection): GestureDispatchResult {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.coerceAtLeast(100).toFloat()
        val h = dm.heightPixels.coerceAtLeast(100).toFloat()
        val midX = w * 0.5f
        val midY = h * 0.5f
        val (x1, y1, x2, y2) = when (direction) {
            // Scroll down drags finger upward to reveal content below.
            ScrollDirection.DOWN -> listOf(midX, h * 0.72f, midX, h * 0.28f)
            ScrollDirection.UP -> listOf(midX, h * 0.28f, midX, h * 0.72f)
            ScrollDirection.RIGHT -> listOf(w * 0.80f, midY, w * 0.20f, midY)
            ScrollDirection.LEFT -> listOf(w * 0.20f, midY, w * 0.80f, midY)
        }
        return performSwipe(x1, y1, x2, y2, durationMs = DEFAULT_SWIPE_DURATION_MS)
    }

    private suspend fun dispatchStroke(path: Path, durationMs: Long): GestureDispatchResult {
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val description = GestureDescription.Builder()
            .addStroke(stroke)
            .build()
        val deferred = CompletableDeferred<GestureDispatchResult>()
        val dispatched = try {
            dispatchGesture(
                description,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        deferred.complete(GestureDispatchResult.Completed)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        deferred.complete(GestureDispatchResult.Cancelled)
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        } catch (_: Exception) {
            false
        }
        if (!dispatched) {
            return GestureDispatchResult.Rejected
        }
        return withTimeoutOrNull(durationMs + GESTURE_TIMEOUT_PADDING_MS) {
            deferred.await()
        } ?: GestureDispatchResult.TimedOut
    }

    companion object {
        private const val DEFAULT_TAP_DURATION_MS = 80L
        private const val DEFAULT_SWIPE_DURATION_MS = 350L
        private const val DEFAULT_LONG_PRESS_DURATION_MS = 700L
        private const val MIN_SWIPE_DURATION_MS = 50L
        private const val MIN_LONG_PRESS_MS = 250L
        private const val MAX_GESTURE_DURATION_MS = 5_000L
        private const val GESTURE_TIMEOUT_PADDING_MS = 2_000L

        @Volatile
        internal var activeInstance: TarmsAccessibilityService? = null

        val isConnected: Boolean
            get() = activeInstance != null
    }
}
