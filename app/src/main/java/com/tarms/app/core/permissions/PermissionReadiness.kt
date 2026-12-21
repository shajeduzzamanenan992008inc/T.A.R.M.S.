package com.tarms.app.core.permissions

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.tarms.app.control.TarmsAccessibilityService
import com.tarms.app.control.TarmsDeviceAdminReceiver
import com.tarms.app.domain.model.PermissionState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class FeatureCapabilityReadiness(
    val id: String,
    val title: String,
    val isReady: Boolean,
    val statusDetail: String,
)

data class PermissionReadinessSnapshot(
    val internetGranted: Boolean,
    val networkStateGranted: Boolean,
    val notificationsState: PermissionState,
    val writeSettingsGranted: Boolean,
    val accessibilityEnabled: Boolean,
    val deviceAdminEnabled: Boolean,
) {
    val allOptionalControlsReady: Boolean
        get() = (notificationsState == PermissionState.GRANTED || notificationsState == PermissionState.NOT_REQUIRED_ON_OS) &&
            writeSettingsGranted &&
            accessibilityEnabled &&
            deviceAdminEnabled

    val readyCount: Int
        get() {
            var count = 0
            if (notificationsState == PermissionState.GRANTED || notificationsState == PermissionState.NOT_REQUIRED_ON_OS) count++
            if (writeSettingsGranted) count++
            if (accessibilityEnabled) count++
            if (deviceAdminEnabled) count++
            return count
        }

    val totalControlChecks: Int = 4

    fun featureReadiness(): List<FeatureCapabilityReadiness> = listOf(
        FeatureCapabilityReadiness(
            id = "telegram_commands",
            title = "Telegram Command Polling",
            isReady = internetGranted,
            statusDetail = if (internetGranted) "Ready over direct HTTPS." else "INTERNET permission missing.",
        ),
        FeatureCapabilityReadiness(
            id = "audio_and_apps",
            title = "Audio, App Launch & Diagnostics",
            isReady = true,
            statusDetail = "Available without Accessibility or Device Admin.",
        ),
        FeatureCapabilityReadiness(
            id = "display_controls",
            title = "Brightness & Screen Timeout",
            isReady = writeSettingsGranted,
            statusDetail = if (writeSettingsGranted) {
                "Ready (Modify System Settings granted)."
            } else {
                "Unavailable until Modify System Settings (WRITE_SETTINGS) is granted."
            },
        ),
        FeatureCapabilityReadiness(
            id = "accessibility_gestures",
            title = "Navigation & Coordinate Gestures",
            isReady = accessibilityEnabled,
            statusDetail = if (accessibilityEnabled) {
                "Ready (Back, Home, Recents, Shade, Tap/Swipe/Long-Press/Scroll; screen reading remains off)."
            } else {
                "Unavailable until T.A.R.M.S. Accessibility Service is enabled in Android Settings."
            },
        ),
        FeatureCapabilityReadiness(
            id = "device_lock",
            title = "Remote Device Lock",
            isReady = accessibilityEnabled || deviceAdminEnabled,
            statusDetail = if (accessibilityEnabled || deviceAdminEnabled) {
                "Ready via Accessibility (Android 9+) or Device Admin (force-lock only)."
            } else {
                "Unavailable until Accessibility Service (Android 9+) or Device Admin (force-lock only) is enabled."
            },
        ),
        FeatureCapabilityReadiness(
            id = "screen_share",
            title = "Guided Screen Share",
            isReady = false,
            statusDetail = "Requires on-screen Android MediaProjection consent before each session.",
        ),
        FeatureCapabilityReadiness(
            id = "foreground_alerts",
            title = "Foreground Session Alerts",
            isReady = notificationsState == PermissionState.GRANTED || notificationsState == PermissionState.NOT_REQUIRED_ON_OS,
            statusDetail = when (notificationsState) {
                PermissionState.GRANTED, PermissionState.NOT_REQUIRED_ON_OS -> "Ready."
                PermissionState.DENIED -> "Notification permission denied on Android 13+."
                PermissionState.PERMANENTLY_EXCLUDED -> "Excluded by policy."
            },
        ),
    )
}

interface PermissionReadinessChecker {
    fun snapshot(): PermissionReadinessSnapshot
    fun isNotificationGranted(): Boolean
    fun canWriteSettings(): Boolean
    fun isAccessibilityEnabled(): Boolean
    fun isDeviceAdminEnabled(): Boolean
    fun buildWriteSettingsIntent(): Intent
    fun buildAccessibilitySettingsIntent(): Intent
    fun buildDeviceAdminIntent(): Intent
    fun buildAppSettingsIntent(): Intent
}

@Singleton
class AndroidPermissionReadinessChecker @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PermissionReadinessChecker {

    override fun snapshot(): PermissionReadinessSnapshot = PermissionReadinessSnapshot(
        internetGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.INTERNET) == PackageManager.PERMISSION_GRANTED,
        networkStateGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_NETWORK_STATE) == PackageManager.PERMISSION_GRANTED,
        notificationsState = notificationPermissionState(),
        writeSettingsGranted = canWriteSettings(),
        accessibilityEnabled = isAccessibilityEnabled(),
        deviceAdminEnabled = isDeviceAdminEnabled(),
    )

    override fun isNotificationGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    private fun notificationPermissionState(): PermissionState = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> PermissionState.NOT_REQUIRED_ON_OS
        isNotificationGranted() -> PermissionState.GRANTED
        else -> PermissionState.DENIED
    }

    override fun canWriteSettings(): Boolean = runCatching {
        Settings.System.canWrite(context)
    }.getOrDefault(false)

    override fun isAccessibilityEnabled(): Boolean {
        if (TarmsAccessibilityService.isConnected) return true
        val expected = ComponentName(context, TarmsAccessibilityService::class.java)
        val enabledServices = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
        }.getOrNull() ?: return false
        return enabledServices.split(':').any { raw ->
            val candidate = ComponentName.unflattenFromString(raw.trim())
            candidate == expected
        }
    }

    override fun isDeviceAdminEnabled(): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return runCatching {
            dpm.isAdminActive(TarmsDeviceAdminReceiver.componentName(context))
        }.getOrDefault(false)
    }

    override fun buildWriteSettingsIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override fun buildAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override fun buildDeviceAdminIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, TarmsDeviceAdminReceiver.componentName(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Enables explicit remote screen lock from your connected Telegram bot. Cannot wipe data or monitor content.",
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    override fun buildAppSettingsIntent(): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
