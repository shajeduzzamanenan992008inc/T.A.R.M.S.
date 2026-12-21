package com.tarms.app.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Dedicated owner-enabled Accessibility Service for T.A.R.M.S. remote UI control.
 *
 * Strictly obeys T.A.R.M.S. safety guarantees:
 * - Never enabled silently; requires explicit user activation in Android Accessibility Settings.
 * - Never collects, stores, or transmits screen text or user inputs to AI models.
 * - Never prevents disabling or bypasses system permission/security confirmations.
 */
class TarmsAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        TarmsAccessibilityBridge.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Deliberately no-op: T.A.R.M.S. never scrapes or monitors screen events in the background.
    }

    override fun onInterrupt() {
        TarmsAccessibilityBridge.detach(this)
    }

    override fun onDestroy() {
        TarmsAccessibilityBridge.detach(this)
        super.onDestroy()
    }
}
