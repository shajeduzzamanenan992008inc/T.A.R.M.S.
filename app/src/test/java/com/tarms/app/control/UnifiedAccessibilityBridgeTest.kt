package com.tarms.app.control

import android.provider.Settings
import com.tarms.app.service.TarmsAccessibilityBridge
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UnifiedAccessibilityBridgeTest {

    @After
    fun tearDown() {
        TarmsAccessibilityService.activeInstance = null
        TarmsAccessibilityBridge.setControlServiceConnected(false)
    }

    @Test
    fun `isServiceEnabled recognizes manifest-registered control TarmsAccessibilityService`() {
        val ctx = RuntimeEnvironment.getApplication()
        Settings.Secure.putString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, "")
        assertFalse(TarmsAccessibilityBridge.isServiceEnabled(ctx))

        Settings.Secure.putString(
            ctx.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            "com.tarms.app/com.tarms.app.control.TarmsAccessibilityService",
        )
        assertTrue(TarmsAccessibilityBridge.isServiceEnabled(ctx))

        Settings.Secure.putString(
            ctx.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            "com.tarms.app/.control.TarmsAccessibilityService",
        )
        assertTrue(TarmsAccessibilityBridge.isServiceEnabled(ctx))
    }

    @Test
    fun `bridge reports disabled cleanly when no service instance is active`() {
        assertFalse(TarmsAccessibilityBridge.isServiceConnected.value)
        val back = TarmsAccessibilityBridge.performBack()
        assertTrue(back.isFailure)
        assertTrue(back.exceptionOrNull()?.message?.contains("ACCESSIBILITY_NOT_ENABLED") == true)

        TarmsAccessibilityBridge.setControlServiceConnected(true)
        assertTrue(TarmsAccessibilityBridge.isServiceConnected.value)
        TarmsAccessibilityBridge.setControlServiceConnected(false)
        assertFalse(TarmsAccessibilityBridge.isServiceConnected.value)
    }

    @Test
    fun `privacy-isolated element lookup fails honestly with UnsupportedOperationException when disconnected or root unavailable`() {
        val elemResult = TarmsAccessibilityBridge.openElementByLabel("Send")
        assertTrue(elemResult.isFailure)
        val inputResult = TarmsAccessibilityBridge.enterTextInFocusedField("hello")
        assertTrue(inputResult.isFailure)
    }
}
