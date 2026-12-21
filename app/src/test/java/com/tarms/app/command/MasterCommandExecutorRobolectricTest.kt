package com.tarms.app.command

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.core.permissions.PermissionReadinessChecker
import com.tarms.app.core.permissions.PermissionReadinessSnapshot
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PermissionState
import com.tarms.app.service.NoOpScreenShareController
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MasterCommandExecutorRobolectricTest {

    private val diagnostics = object : DeviceDiagnosticsProvider {
        override suspend fun captureSnapshot(): DeviceSnapshot = DeviceSnapshot(
            manufacturer = "Google",
            model = "Pixel Test",
            androidRelease = "14",
            sdkInt = 34,
            securityPatch = "2026-01-01",
            primaryAbi = "arm64-v8a",
            totalRamMb = 8192L,
            usedRamMb = 4096L,
            availableRamMb = 4096L,
            totalStorageGb = 128.0,
            availableStorageGb = 64.0,
            batteryPercent = 82,
            isCharging = true,
            networkTransport = NetworkTransport.WIFI,
            capturedAtEpochMs = 1_700_000_000_000L,
            batteryHealth = "Good",
            batteryTemperatureCelsius = 31.5,
            uptimeMs = 600_000L,
            isNetworkValidated = true,
            isNetworkMetered = false,
        )

        override fun currentNetworkTransport(): NetworkTransport = NetworkTransport.WIFI
    }

    private val apps = object : AppInventoryProvider {
        override suspend fun loadLauncherApps(): List<InstalledAppInfo> = listOf(
            InstalledAppInfo("com.google.android.youtube", "YouTube", "19.0", 1L, false),
            InstalledAppInfo("com.facebook.katana", "Facebook", "450.0", 2L, false),
        )
    }

    private fun permissionChecker() = object : PermissionReadinessChecker {
        override fun snapshot() = PermissionReadinessSnapshot(
            internetGranted = true,
            networkStateGranted = true,
            notificationsState = PermissionState.GRANTED,
            writeSettingsGranted = false,
            accessibilityEnabled = false,
            deviceAdminEnabled = false,
        )

        override fun isNotificationGranted() = true
        override fun canWriteSettings() = false
        override fun isAccessibilityEnabled() = false
        override fun isDeviceAdminEnabled() = false
        override fun buildWriteSettingsIntent() = Intent("test.WRITE_SETTINGS")
        override fun buildAccessibilitySettingsIntent() = Intent("test.ACCESSIBILITY")
        override fun buildDeviceAdminIntent() = Intent("test.DEVICE_ADMIN")
        override fun buildAppSettingsIntent() = Intent("test.APP_SETTINGS")
    }

    @Test
    fun `executes app search, Play Store, uninstall dialog, permission gates, monitoring, and emergency stop honestly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shareController = NoOpScreenShareController()
        val executor = DefaultAndroidActionExecutor(
            context = context,
            permissionChecker = permissionChecker(),
            diagnosticsProvider = diagnostics,
            appInventoryProvider = apps,
            screenShareController = shareController,
        )

        val searchHit = executor.execute(CommandAction.SearchApps("youtube"))
        assertEquals(CommandStatus.SUCCESS, searchHit.status)
        assertTrue(searchHit.message.contains("YouTube"))
        assertTrue(searchHit.message.contains("com.google.android.youtube"))

        val searchMiss = executor.execute(CommandAction.SearchApps("nonexistent"))
        assertEquals(CommandStatus.SUCCESS, searchMiss.status)
        assertTrue(searchMiss.message.contains("play store"))

        val playStore = executor.execute(CommandAction.OpenPlayStore("whatsapp"))
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, playStore.status)
        assertTrue(playStore.requiresUserInteraction)

        val uninstall = executor.execute(CommandAction.RequestUninstallApp("facebook"))
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, uninstall.status)
        assertTrue(uninstall.requiresUserInteraction)
        assertTrue(uninstall.message.contains("official uninstall confirmation dialog"))

        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.AdjustBrightness(VolumeDirection.DOWN)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.SetAutoRotation(true)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.OpenSettings(SettingsSection.HOTSPOT)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.OpenSettings(SettingsSection.MOBILE_DATA)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.OpenSettings(SettingsSection.DND)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.OpenSettings(SettingsSection.DARK_MODE)).status)

        val torchResult = executor.execute(CommandAction.SetFlashlight(true))
        assertTrue(
            torchResult.status == CommandStatus.UNSUPPORTED ||
                torchResult.status == CommandStatus.FAILED ||
                torchResult.status == CommandStatus.SUCCESS,
        )

        val battery = executor.execute(CommandAction.CheckBattery)
        assertEquals(CommandStatus.SUCCESS, battery.status)
        assertTrue(battery.message.contains("31.5°C"))

        val diag = executor.execute(CommandAction.CheckDiagnostics)
        assertEquals(CommandStatus.SUCCESS, diag.status)
        assertTrue(diag.message.contains("SDK 34"))
        assertTrue(diag.message.contains("Accessibility: OFF"))
        assertTrue(diag.message.contains("Screen Share: Off"))

        val perms = executor.execute(CommandAction.CheckPermissions)
        assertEquals(CommandStatus.SUCCESS, perms.status)
        assertTrue(perms.message.contains("1/4"))

        val conn = executor.execute(CommandAction.CheckConnectionStatus)
        assertEquals(CommandStatus.SUCCESS, conn.status)
        assertTrue(conn.message.contains("ONLINE"))

        shareController.startSharing(Activity.RESULT_OK, Intent("consent"), "sess-emergency")
        val stop = executor.execute(CommandAction.EmergencyStop)
        assertEquals(CommandStatus.SUCCESS, stop.status)
        assertFalse(shareController.state.value.isSharing)
    }
}
