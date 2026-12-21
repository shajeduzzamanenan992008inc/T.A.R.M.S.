package com.tarms.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.lang.ref.WeakReference

/**
 * Thread-safe bridge between the explicit owner-enabled [TarmsAccessibilityService] and
 * [com.tarms.app.control.controllers.AccessibilityController].
 *
 * SECURITY & PRIVACY RULES:
 * - Never exports UI trees or screen text outside local element matching.
 * - Never auto-interacts with system permission/security/uninstall/accessibility dialogs.
 */
object TarmsAccessibilityBridge {

    private val serviceRef = MutableStateFlow<WeakReference<TarmsAccessibilityService>?>(null)
    private val enabledState = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = enabledState.asStateFlow()

    internal fun setControlServiceConnected(connected: Boolean) {
        enabledState.value = connected || serviceRef.value?.get() != null
    }

    internal fun attach(service: TarmsAccessibilityService) {
        serviceRef.value = WeakReference(service)
        enabledState.value = true
    }

    internal fun detach(service: TarmsAccessibilityService) {
        val current = serviceRef.value?.get()
        if (current === service || current == null) {
            serviceRef.value = null
            enabledState.value = com.tarms.app.control.TarmsAccessibilityService.isConnected
        }
    }

    fun isServiceEnabled(context: Context): Boolean {
        if (com.tarms.app.control.TarmsAccessibilityService.isConnected) return true
        if (serviceRef.value?.get() != null) return true
        val enabledServices = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
        }.getOrNull().orEmpty()
        val controlClass = com.tarms.app.control.TarmsAccessibilityService::class.java.name
        return enabledServices.contains(controlClass) ||
            enabledServices.contains("${context.packageName}/.control.TarmsAccessibilityService") ||
            enabledServices.contains(TarmsAccessibilityService::class.java.name) ||
            enabledServices.contains("${context.packageName}/.service.TarmsAccessibilityService")
    }

    private fun controlService(): com.tarms.app.control.TarmsAccessibilityService? =
        com.tarms.app.control.TarmsAccessibilityService.activeInstance

    private fun activeService(): AccessibilityService? =
        controlService() ?: serviceRef.value?.get()

    suspend fun tap(x: Float, y: Float): Result<Unit> {
        controlService()?.let { ctrl ->
            return mapGestureResult(ctrl.performTap(x, y))
        }
        val service = activeService()
            ?: return Result.failure(IllegalStateException("ACCESSIBILITY_NOT_ENABLED"))
        if (x < 0f || y < 0f) {
            return Result.failure(IllegalArgumentException("Coordinates must be non-negative."))
        }
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGestureAwait(service, gesture)
    }

    suspend fun swipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long = 280L,
    ): Result<Unit> {
        controlService()?.let { ctrl ->
            return mapGestureResult(ctrl.performSwipe(startX, startY, endX, endY, durationMs))
        }
        val service = activeService()
            ?: return Result.failure(IllegalStateException("ACCESSIBILITY_NOT_ENABLED"))
        if (startX < 0f || startY < 0f || endX < 0f || endY < 0f) {
            return Result.failure(IllegalArgumentException("Swipe coordinates must be non-negative."))
        }
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(100L, 1_500L))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGestureAwait(service, gesture)
    }

    fun performBack(): Result<Unit> {
        val service = activeService()
            ?: return Result.failure(IllegalStateException("ACCESSIBILITY_NOT_ENABLED"))
        return if (service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("GLOBAL_ACTION_BACK failed."))
        }
    }

    fun performHome(): Result<Unit> {
        val service = activeService()
            ?: return Result.failure(IllegalStateException("ACCESSIBILITY_NOT_ENABLED"))
        return if (service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("GLOBAL_ACTION_HOME failed."))
        }
    }

    fun performLockScreen(): Result<Unit> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return Result.failure(UnsupportedOperationException("GLOBAL_ACTION_LOCK_SCREEN requires Android 9+ (API 28+)."))
        }
        val service = activeService()
            ?: return Result.failure(IllegalStateException("ACCESSIBILITY_NOT_ENABLED"))
        return if (service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("GLOBAL_ACTION_LOCK_SCREEN failed."))
        }
    }

    suspend fun scroll(direction: String): Result<Unit> {
        controlService()?.let { ctrl ->
            val dir = when (direction.lowercase()) {
                "up" -> com.tarms.app.command.ScrollDirection.UP
                "down" -> com.tarms.app.command.ScrollDirection.DOWN
                "left" -> com.tarms.app.command.ScrollDirection.LEFT
                "right" -> com.tarms.app.command.ScrollDirection.RIGHT
                else -> return Result.failure(IllegalArgumentException("Unsupported scroll direction '$direction'."))
            }
            return mapGestureResult(ctrl.performScroll(dir))
        }
        val service = activeService()
            ?: return Result.failure(IllegalStateException("ACCESSIBILITY_NOT_ENABLED"))
        val root = service.rootInActiveWindow
        if (root != null) {
            try {
                if (isProtectedSystemPackage(root.packageName?.toString())) {
                    return Result.failure(SecurityException("Blocked scrolling inside protected system security UI."))
                }
                val scrollable = findFirstScrollable(root)
                if (scrollable != null) {
                    val action = when (direction.lowercase()) {
                        "up", "left" -> AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                        else -> AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                    }
                    if (scrollable.performAction(action)) {
                        return Result.success(Unit)
                    }
                }
            } finally {
                @Suppress("DEPRECATION")
                root.recycle()
            }
        }
        return when (direction.lowercase()) {
            "up" -> swipe(540f, 600f, 540f, 1400f)
            "down" -> swipe(540f, 1400f, 540f, 600f)
            "left" -> swipe(200f, 900f, 880f, 900f)
            "right" -> swipe(880f, 900f, 200f, 900f)
            else -> Result.failure(IllegalArgumentException("Unsupported scroll direction '$direction'."))
        }
    }

    fun openElementByLabel(label: String): Result<Unit> {
        val service = activeService()
            ?: return Result.failure(IllegalStateException("ACCESSIBILITY_NOT_ENABLED"))
        val root = service.rootInActiveWindow
            ?: return Result.failure(
                UnsupportedOperationException(
                    "UI element lookup is disabled because canRetrieveWindowContent=false enforces privacy isolation. Use coordinate tap/swipe or global navigation instead.",
                ),
            )
        try {
            if (isProtectedSystemPackage(root.packageName?.toString())) {
                return Result.failure(SecurityException("Cannot automate protected system security/permission dialogs."))
            }
            val target = findMatchingElement(root, label.trim())
                ?: return Result.failure(NoSuchElementException("No non-sensitive clickable element matching '$label' found."))
            if (target.isPassword) {
                return Result.failure(SecurityException("Blocked accessibility interaction with password field."))
            }
            var clickable: AccessibilityNodeInfo? = target
            while (clickable != null && !clickable.isClickable) {
                clickable = clickable.parent
            }
            val acted = clickable?.performAction(AccessibilityNodeInfo.ACTION_CLICK) ?: false
            return if (acted) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Matched element '$label' could not be clicked."))
            }
        } finally {
            @Suppress("DEPRECATION")
            root.recycle()
        }
    }

    fun enterTextInFocusedField(text: String): Result<Unit> {
        val service = activeService()
            ?: return Result.failure(IllegalStateException("ACCESSIBILITY_NOT_ENABLED"))
        val root = service.rootInActiveWindow
            ?: return Result.failure(
                UnsupportedOperationException(
                    "Automated text entry is disabled because canRetrieveWindowContent=false enforces privacy isolation.",
                ),
            )
        try {
            if (isProtectedSystemPackage(root.packageName?.toString())) {
                return Result.failure(SecurityException("Cannot enter text inside protected system security UI."))
            }
            val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                ?: findFirstEditable(root)
                ?: return Result.failure(NoSuchElementException("No focused editable field found."))
            if (focused.isPassword) {
                return Result.failure(SecurityException("Blocked entering text into password field."))
            }
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            }
            return if (focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Unable to set text on focused input field."))
            }
        } finally {
            @Suppress("DEPRECATION")
            root.recycle()
        }
    }

    private fun mapGestureResult(result: com.tarms.app.control.GestureDispatchResult): Result<Unit> = when (result) {
        com.tarms.app.control.GestureDispatchResult.Completed -> Result.success(Unit)
        com.tarms.app.control.GestureDispatchResult.Cancelled -> Result.failure(IllegalStateException("Accessibility gesture cancelled."))
        com.tarms.app.control.GestureDispatchResult.TimedOut -> Result.failure(IllegalStateException("Accessibility gesture timed out."))
        com.tarms.app.control.GestureDispatchResult.Rejected -> Result.failure(IllegalStateException("Accessibility gesture dispatch rejected."))
        is com.tarms.app.control.GestureDispatchResult.InvalidParameters -> Result.failure(IllegalArgumentException(result.reason))
    }

    private suspend fun dispatchGestureAwait(
        service: AccessibilityService,
        gesture: GestureDescription,
    ): Result<Unit> {
        val deferred = CompletableDeferred<Boolean>()
        val dispatched = service.dispatchGesture(
            gesture,
            object : AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    deferred.complete(true)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    deferred.complete(false)
                }
            },
            null,
        )
        if (!dispatched) {
            return Result.failure(IllegalStateException("Accessibility gesture dispatch rejected."))
        }
        val completed = withTimeoutOrNull(3_000L) { deferred.await() } ?: false
        return if (completed) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Accessibility gesture cancelled or timed out."))
        }
    }

    private fun isProtectedSystemPackage(pkg: String?): Boolean {
        if (pkg.isNullOrBlank()) return false
        return pkg in PROTECTED_SYSTEM_PACKAGES
    }

    private fun findFirstScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findFirstScrollable(child)
            if (match != null) return match
        }
        return null
    }

    private fun findFirstEditable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable && !node.isPassword) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findFirstEditable(child)
            if (match != null) return match
        }
        return null
    }

    private fun findMatchingElement(node: AccessibilityNodeInfo, label: String): AccessibilityNodeInfo? {
        if (node.isPassword) return null
        val text = node.text?.toString()?.trim().orEmpty()
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        if (text.equals(label, ignoreCase = true) ||
            desc.equals(label, ignoreCase = true) ||
            (label.length >= 2 && (text.contains(label, ignoreCase = true) || desc.contains(label, ignoreCase = true)))
        ) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findMatchingElement(child, label)
            if (match != null) return match
        }
        return null
    }

    private val PROTECTED_SYSTEM_PACKAGES = setOf(
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
    )
}
