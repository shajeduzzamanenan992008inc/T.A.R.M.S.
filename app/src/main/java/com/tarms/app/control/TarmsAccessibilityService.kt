package com.tarms.app.control

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Privacy-isolated AccessibilityService strictly limited to owner-authorized global actions
 * (Back, Home, and Lock Screen on API 28+).
 *
 * `canRetrieveWindowContent` is permanently false in `tarms_accessibility_service.xml`, and
 * [onAccessibilityEvent] performs zero inspection, reading, or logging of screen content.
 */
class TarmsAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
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
        }
        super.onDestroy()
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun performLockScreen(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }

    companion object {
        @Volatile
        internal var activeInstance: TarmsAccessibilityService? = null

        val isConnected: Boolean
            get() = activeInstance != null
    }
}
