package com.tarms.app.command

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.core.permissions.AndroidPermissionReadinessChecker
import com.tarms.app.core.permissions.PermissionReadinessChecker
import com.tarms.app.core.permissions.PermissionReadinessSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PermissionPolicyItem
import com.tarms.app.domain.model.PermissionState
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.presentation.screens.permissions.PermissionsPrivacyContent
import com.tarms.app.presentation.screens.permissions.PermissionsUiState
import com.tarms.app.presentation.theme.TarmsTheme
import com.tarms.app.service.NoOpScreenShareController
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PermissionAndExecutorRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val fakeDiagnostics = object : DeviceDiagnosticsProvider {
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
            batteryPercent = 80,
            isCharging = true,
            networkTransport = NetworkTransport.WIFI,
            capturedAtEpochMs = 1_700_000_000_000L,
        )

        override fun currentNetworkTransport(): NetworkTransport = NetworkTransport.WIFI
    }

    private val fakeApps = object : AppInventoryProvider {
        override suspend fun loadLauncherApps(): List<InstalledAppInfo> = listOf(
            InstalledAppInfo("com.google.android.youtube", "YouTube", "1.0", 1L, false),
            InstalledAppInfo("com.android.chrome", "Chrome", "1.0", 1L, false),
        )
    }

    private fun fakePermissionChecker(context: Context): PermissionReadinessChecker =
        object : PermissionReadinessChecker {
            override fun snapshot() = PermissionReadinessSnapshot(
                internetGranted = true,
                networkStateGranted = true,
                notificationsState = PermissionState.DENIED,
                writeSettingsGranted = false,
                accessibilityEnabled = false,
                deviceAdminEnabled = false,
            )
            override fun isNotificationGranted() = false
            override fun canWriteSettings() = false
            override fun isAccessibilityEnabled() = false
            override fun isDeviceAdminEnabled() = false
            override fun buildWriteSettingsIntent() = Intent("test.WRITE_SETTINGS")
            override fun buildAccessibilitySettingsIntent() = Intent("test.ACCESSIBILITY")
            override fun buildDeviceAdminIntent() = Intent("test.DEVICE_ADMIN")
            override fun buildAppSettingsIntent() = Intent("test.APP_SETTINGS")
        }

    @Test
    fun `AndroidPermissionReadinessChecker never falsely reports ungranted special permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val checker = AndroidPermissionReadinessChecker(context)
        val snap = checker.snapshot()

        assertEquals(android.provider.Settings.System.canWrite(context), snap.writeSettingsGranted)
        assertEquals(PermissionState.DENIED, snap.notificationsState)
        assertFalse(snap.accessibilityEnabled)
        assertFalse(snap.deviceAdminEnabled)
        assertFalse(snap.allOptionalControlsReady)
        assertTrue(snap.readyCount < snap.totalControlChecks)
    }

    @Test
    fun `executor honestly handles restricted Android APIs and permission gates`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val executor = DefaultAndroidActionExecutor(
            context = context,
            permissionChecker = fakePermissionChecker(context),
            diagnosticsProvider = fakeDiagnostics,
            appInventoryProvider = fakeApps,
            screenShareController = NoOpScreenShareController(),
        )

        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.SetBluetooth(true)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.SetWifi(true)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.SetBrightness(80)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.NavigateBack).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.NavigateHome).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.LockDevice).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.StartScreenShare).status)

        assertEquals(CommandStatus.UNSUPPORTED, executor.execute(CommandAction.FileOperationUnsupported).status)
        assertEquals(CommandStatus.SUCCESS, executor.execute(CommandAction.Help).status)
        assertEquals(CommandStatus.SUCCESS, executor.execute(CommandAction.StopScreenShare).status)

        val storage = executor.execute(CommandAction.CheckStorage)
        assertEquals(CommandStatus.SUCCESS, storage.status)
        assertTrue(storage.message.contains("64.0 GB free"))

        val battery = executor.execute(CommandAction.CheckBattery)
        assertEquals(CommandStatus.SUCCESS, battery.status)
        assertTrue(battery.message.contains("80%"))

        val apps = executor.execute(CommandAction.ListInstalledApps)
        assertEquals(CommandStatus.SUCCESS, apps.status)
        assertTrue(apps.message.contains("YouTube"))

        val volume = executor.execute(CommandAction.SetVolume(50))
        assertEquals(CommandStatus.SUCCESS, volume.status)

        val ringVol = executor.execute(CommandAction.SetStreamVolume(AudioStream.RINGTONE, 40))
        assertTrue(ringVol.status == CommandStatus.SUCCESS || ringVol.status == CommandStatus.WAITING_FOR_PERMISSION)

        val unmute = executor.execute(CommandAction.AdjustVolume(VolumeDirection.UNMUTE))
        assertEquals(CommandStatus.SUCCESS, unmute.status)

        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.SetScreenTimeout(60)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.GestureTap(540, 960)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.GestureSwipe(100, 900, 100, 200, 350L)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.GestureLongPress(540, 960, 700L)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.GestureScroll(ScrollDirection.DOWN)).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.NavigateRecents).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.OpenNotifications).status)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, executor.execute(CommandAction.OpenQuickSettings).status)
        assertEquals(CommandStatus.SUCCESS, executor.execute(CommandAction.OpenAppDetails("youtube")).status)
        assertEquals(CommandStatus.SUCCESS, executor.execute(CommandAction.OpenAppPermissions("youtube")).status)
        assertEquals(CommandStatus.SUCCESS, executor.execute(CommandAction.OpenSettings(SettingsSection.NETWORK)).status)
        assertEquals(CommandStatus.SUCCESS, executor.execute(CommandAction.OpenSettings(SettingsSection.AIRPLANE_MODE)).status)
        assertEquals(CommandStatus.UNSUPPORTED, executor.execute(CommandAction.Ambiguous("Clarify")).status)
        assertEquals(CommandStatus.UNSUPPORTED, executor.execute(CommandAction.UiElementInteractionUnsupported("Privacy")).status)

        // Verify StartScreenShare reports active session honestly when ScreenShareController is already sharing.
        val activeShareController = NoOpScreenShareController()
        activeShareController.startSharing(android.app.Activity.RESULT_OK, Intent("consent"), "sess-12345")
        val shareExecutor = DefaultAndroidActionExecutor(
            context = context,
            permissionChecker = fakePermissionChecker(context),
            diagnosticsProvider = fakeDiagnostics,
            appInventoryProvider = fakeApps,
            screenShareController = activeShareController,
        )
        assertEquals(CommandStatus.SUCCESS, shareExecutor.execute(CommandAction.StartScreenShare).status)
        assertEquals(CommandStatus.SUCCESS, shareExecutor.execute(CommandAction.StopScreenShare).status)
        assertFalse(activeShareController.state.value.isSharing)

        // Feature-specific readiness does not block audio/apps/diagnostics when optional permissions are off.
        val readiness = fakePermissionChecker(context).snapshot().featureReadiness()
        assertTrue(readiness.first { it.id == "audio_and_apps" }.isReady)
        assertFalse(readiness.first { it.id == "display_controls" }.isReady)
        assertFalse(readiness.first { it.id == "accessibility_gestures" }.isReady)
        assertFalse(readiness.first { it.id == "device_lock" }.isReady)
    }

    @Test
    fun `PermissionsPrivacyContent renders special permission controls and invokes callbacks`() {
        var writeSettingsClicked = false
        var accessibilityClicked = false
        var deviceAdminClicked = false
        var appSettingsClicked = false

        val items = listOf(
            PermissionPolicyItem("write_settings", "Brightness", "WRITE_SETTINGS", "Needed for brightness.", PermissionState.DENIED, true),
            PermissionPolicyItem("accessibility", "Navigation", "BIND_ACCESSIBILITY_SERVICE", "Needed for Back/Home/Lock.", PermissionState.DENIED, true),
            PermissionPolicyItem("device_admin", "Device Lock", "BIND_DEVICE_ADMIN", "Force-lock only.", PermissionState.DENIED, true),
            PermissionPolicyItem("media_projection", "Screen Share", "MEDIA_PROJECTION", "Prompted per session.", PermissionState.DENIED, true),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                PermissionsPrivacyContent(
                    state = PermissionsUiState(
                        consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = 1_000L),
                        permissionItems = items,
                        excludedCapabilities = listOf("No SMS"),
                    ),
                    onNavigateBack = {},
                    onDiagnosticsChanged = {},
                    onSessionNotificationsChanged = {},
                    onRevokeAllConsent = {},
                    onGrantOwnerConsent = {},
                    onRequestNotifications = {},
                    onRequestWriteSettings = { writeSettingsClicked = true },
                    onRequestAccessibility = { accessibilityClicked = true },
                    onRequestDeviceAdmin = { deviceAdminClicked = true },
                    onOpenAppSettings = { appSettingsClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("permissions_request_write_settings_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("permissions_request_accessibility_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("accessibility_disclosure_agree_button").performClick()
        composeRule.onNodeWithTag("permissions_request_device_admin_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("permissions_open_app_settings_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("permission_item_media_projection").performScrollTo().assertIsDisplayed()

        assertTrue(writeSettingsClicked)
        assertTrue(accessibilityClicked)
        assertTrue(deviceAdminClicked)
        assertTrue(appSettingsClicked)
    }
}
