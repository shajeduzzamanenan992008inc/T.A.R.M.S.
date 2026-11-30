package com.tarms.app.core.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.NetworkTransport
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface DeviceDiagnosticsProvider {
    suspend fun captureSnapshot(): DeviceSnapshot
    fun currentNetworkTransport(): NetworkTransport
}

class AndroidDeviceDiagnosticsProvider @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider,
) : DeviceDiagnosticsProvider {

    override suspend fun captureSnapshot(): DeviceSnapshot {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val totalRamMb = (memInfo.totalMem / BYTES_PER_MB).coerceAtLeast(0L)
        val availRamMb = (memInfo.availMem / BYTES_PER_MB).coerceAtLeast(0L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalStorageBytes = statFs.blockCountLong * statFs.blockSizeLong
        val availStorageBytes = statFs.availableBlocksLong * statFs.blockSizeLong
        val totalStorageGb = totalStorageBytes / BYTES_PER_GB.toDouble()
        val availStorageGb = availStorageBytes / BYTES_PER_GB.toDouble()

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val healthCode = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN,
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val batteryHealth = mapBatteryHealth(healthCode)
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val batteryTempCelsius = tempTenths / 10.0

        val (validated, metered) = currentNetworkFlags()

        return DeviceSnapshot(
            manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Unknown" },
            model = Build.MODEL.orEmpty().ifBlank { "Android Device" },
            androidRelease = Build.VERSION.RELEASE.orEmpty().ifBlank { "Unknown" },
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty().ifBlank { "Unavailable" },
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "Unknown" },
            totalRamMb = totalRamMb,
            usedRamMb = usedRamMb,
            availableRamMb = availRamMb,
            totalStorageGb = totalStorageGb,
            availableStorageGb = availStorageGb,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            networkTransport = currentNetworkTransport(),
            capturedAtEpochMs = timeProvider.nowEpochMs(),
            batteryHealth = batteryHealth,
            batteryTemperatureCelsius = batteryTempCelsius,
            uptimeMs = SystemClock.elapsedRealtime().coerceAtLeast(0L),
            isNetworkValidated = validated,
            isNetworkMetered = metered,
        )
    }

    override fun currentNetworkTransport(): NetworkTransport {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkTransport.NONE
        val network = cm.activeNetwork ?: return NetworkTransport.NONE
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkTransport.NONE
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return NetworkTransport.NONE
        }
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> NetworkTransport.VPN
            else -> NetworkTransport.OTHER
        }
    }

    private fun currentNetworkFlags(): Pair<Boolean, Boolean> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return Pair(false, false)
        val network = cm.activeNetwork ?: return Pair(false, false)
        val caps = cm.getNetworkCapabilities(network) ?: return Pair(false, false)
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        return Pair(validated, metered)
    }

    private fun mapBatteryHealth(code: Int): String = when (code) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-Voltage"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
        else -> "Unknown"
    }

    private companion object {
        const val BYTES_PER_MB = 1024L * 1024L
        const val BYTES_PER_GB = 1024L * 1024L * 1024L
    }
}
