package com.tarms.app.command

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.core.permissions.PermissionReadinessChecker
import com.tarms.app.core.permissions.PermissionReadinessSnapshot
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PermissionState
import com.tarms.app.service.AndroidScreenShareController
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase2RuntimeRepairRobolectricTest {

    private val clock = object : TimeProvider {
        var now = 1_700_000_000_000L
        override fun nowEpochMs(): Long = now
    }

    private val diagnostics = object : DeviceDiagnosticsProvider {
        override suspend fun captureSnapshot(): DeviceSnapshot = DeviceSnapshot(
            manufacturer = "Google",
            model = "Pixel Phase2",
            androidRelease = "14",
            sdkInt = 34,
            securityPatch = "2026-01-01",
            primaryAbi = "arm64-v8a",
            totalRamMb = 8192L,
            usedRamMb = 3072L,
            availableRamMb = 5120L,
            totalStorageGb = 128.0,
            availableStorageGb = 80.0,
            batteryPercent = 90,
            isCharging = false,
            networkTransport = NetworkTransport.WIFI,
            capturedAtEpochMs = clock.now,
        )

        override fun currentNetworkTransport(): NetworkTransport = NetworkTransport.WIFI
    }

    private val apps = object : AppInventoryProvider {
        override suspend fun loadLauncherApps(): List<InstalledAppInfo> = listOf(
            InstalledAppInfo("com.google.android.youtube", "YouTube", "19.0", 1L, isSystemApp = false),
            InstalledAppInfo("com.google.android.apps.youtube.music", "YouTube Music", "7.0", 2L, isSystemApp = false),
            InstalledAppInfo("com.facebook.katana", "Facebook", "450.0", 3L, isSystemApp = false),
            InstalledAppInfo("com.google.android.apps.maps", "Google Maps", "11.0", 4L, isSystemApp = false),
            InstalledAppInfo("com.google.android.apps.photos", "Google Photos", "6.0", 5L, isSystemApp = false),
            InstalledAppInfo("com.android.settings", "Settings", "14.0", 6L, isSystemApp = true),
        )
    }

    private val permChecker = object : PermissionReadinessChecker {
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
    fun `AndroidScreenShareController stays pending until MediaProjection markStarted is called`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = AndroidScreenShareController(context, clock)
        val tracker = PackageInstallOutcomeTracker(context)
        val executor = DefaultAndroidActionExecutor(context, permChecker, diagnostics, apps, controller, tracker)

        // Rejected consent leaves both flags false
        assertFalse(controller.startSharing(Activity.RESULT_CANCELED, null, "sess-cancel"))
        assertFalse(controller.state.value.isSharing)
        assertFalse(controller.state.value.isPendingStart)

        // Accepted consent marks pending start, NEVER premature active isSharing=true
        assertTrue(controller.startSharing(Activity.RESULT_OK, Intent("consent"), "sess-real"))
        assertFalse(controller.state.value.isSharing)
        assertTrue(controller.state.value.isPendingStart)

        val pendingStartOutcome = executor.execute(CommandAction.StartScreenShare)
        assertEquals(CommandStatus.WAITING_FOR_PERMISSION, pendingStartOutcome.status)
        assertEquals(OutcomeCodes.OWNER_ACTION_REQUIRED, pendingStartOutcome.outcomeCode)
        assertTrue(pendingStartOutcome.message.contains("starting"))

        val diagWhilePending = executor.execute(CommandAction.CheckDiagnostics)
        assertTrue(diagWhilePending.message.contains("Screen Share: Starting"))

        // Only after MediaProjection actually starts does isSharing become true
        controller.markStarted("sess-real")
        assertTrue(controller.state.value.isSharing)
        assertFalse(controller.state.value.isPendingStart)

        val activeOutcome = executor.execute(CommandAction.StartScreenShare)
        assertEquals(CommandStatus.SUCCESS, activeOutcome.status)
        assertTrue(activeOutcome.message.contains("already active"))

        // Failure resets both flags cleanly
        controller.markFailed("MediaProjection stopped")
        assertFalse(controller.state.value.isSharing)
        assertFalse(controller.state.value.isPendingStart)
        assertEquals("MediaProjection stopped", controller.state.value.lastError)

        // Stop cancels pending start cleanly
        assertTrue(controller.startSharing(Activity.RESULT_OK, Intent("consent"), "sess-stop"))
        assertTrue(controller.state.value.isPendingStart)
        val stopOutcome = executor.execute(CommandAction.StopScreenShare)
        assertEquals(CommandStatus.SUCCESS, stopOutcome.status)
        assertTrue(stopOutcome.message.contains("pending"))
        assertFalse(controller.state.value.isSharing)
        assertFalse(controller.state.value.isPendingStart)
    }

    @Test
    fun `app search, Play Store fallback, ambiguous and system-app uninstall, and package outcome tracker behave honestly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = AndroidScreenShareController(context, clock)
        val tracker = PackageInstallOutcomeTracker(context)
        val observed = mutableListOf<PackageOutcomeEvent>()
        tracker.startObserving { observed += it }
        try {
            val executor = DefaultAndroidActionExecutor(context, permChecker, diagnostics, apps, controller, tracker)

            // Alias-aware multi-match search
            val ytSearch = executor.execute(CommandAction.SearchApps("yt"))
            assertEquals(CommandStatus.SUCCESS, ytSearch.status)
            assertEquals(OutcomeCodes.SUCCESS, ytSearch.outcomeCode)
            assertTrue(ytSearch.message.contains("Found 2 installed app(s)"))
            assertTrue(ytSearch.message.contains("YouTube"))
            assertTrue(ytSearch.message.contains("YouTube Music"))

            // Not found returns NOT_FOUND outcomeCode and suggests Play Store
            val missingSearch = executor.execute(CommandAction.SearchApps("nonexistentapp"))
            assertEquals(CommandStatus.SUCCESS, missingSearch.status)
            assertEquals(OutcomeCodes.NOT_FOUND, missingSearch.outcomeCode)

            // Play Store for missing app reports OWNER_ACTION_REQUIRED and tracks pending install
            val playStoreNew = executor.execute(CommandAction.OpenPlayStore("whatsapp"))
            assertEquals(CommandStatus.WAITING_FOR_PERMISSION, playStoreNew.status)
            assertEquals(OutcomeCodes.OWNER_ACTION_REQUIRED, playStoreNew.outcomeCode)
            assertTrue(playStoreNew.message.contains("Not yet installed"))
            assertEquals(1, tracker.pendingSnapshot().size)

            // Unrelated package add does NOT confirm whatsapp install
            assertNull(tracker.handleObservedEvent(PendingPackageActionType.INSTALL, "com.example.other"))
            assertTrue(observed.isEmpty())

            // Actual whatsapp install broadcast confirms pending request once
            val installEvent = tracker.handleObservedEvent(PendingPackageActionType.INSTALL, "com.whatsapp")
            assertNotNull(installEvent)
            assertEquals(PendingPackageActionType.INSTALL, installEvent?.type)
            assertEquals(1, observed.size)
            assertTrue(tracker.pendingSnapshot().isEmpty())

            // Ambiguous partial uninstall ("google" matches Maps & Photos) asks for clarification
            val ambiguousUninstall = executor.execute(CommandAction.RequestUninstallApp("google"))
            assertEquals(CommandStatus.UNSUPPORTED, ambiguousUninstall.status)
            assertEquals(OutcomeCodes.AMBIGUOUS, ambiguousUninstall.outcomeCode)
            assertTrue(ambiguousUninstall.message.contains("Google Maps"))
            assertTrue(ambiguousUninstall.message.contains("Google Photos"))

            // System app uninstall explains OS restriction instead of pretending
            val sysUninstall = executor.execute(CommandAction.RequestUninstallApp("settings"))
            assertEquals(CommandStatus.UNSUPPORTED, sysUninstall.status)
            assertEquals(OutcomeCodes.UNSUPPORTED, sysUninstall.outcomeCode)
            assertTrue(sysUninstall.message.contains("system app"))

            // Unambiguous user app uninstall opens ACTION_DELETE and tracks pending uninstall
            val fbUninstall = executor.execute(CommandAction.RequestUninstallApp("facebook"))
            assertEquals(CommandStatus.WAITING_FOR_PERMISSION, fbUninstall.status)
            assertEquals(OutcomeCodes.OWNER_ACTION_REQUIRED, fbUninstall.outcomeCode)
            assertTrue(fbUninstall.message.contains("Not uninstalled yet"))
            val removedEvent = tracker.handleObservedEvent(PendingPackageActionType.UNINSTALL, "com.facebook.katana")
            assertNotNull(removedEvent)
            assertEquals(2, observed.size)

            // Missing app uninstall returns NOT_FOUND
            val missingUninstall = executor.execute(CommandAction.RequestUninstallApp("doesnotexist"))
            assertEquals(CommandStatus.FAILED, missingUninstall.status)
            assertEquals(OutcomeCodes.NOT_FOUND, missingUninstall.outcomeCode)
        } finally {
            tracker.stopObserving()
        }
    }
}
