package com.tarms.app.domain.model

enum class NetworkTransport(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Cellular"),
    ETHERNET("Ethernet"),
    VPN("VPN"),
    OTHER("Connected"),
    NONE("Offline"),
}

data class DeviceSnapshot(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val primaryAbi: String,
    val totalRamMb: Long,
    val usedRamMb: Long,
    val availableRamMb: Long,
    val totalStorageGb: Double,
    val availableStorageGb: Double,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val networkTransport: NetworkTransport,
    val capturedAtEpochMs: Long,
    val batteryHealth: String = "Good",
    val batteryTemperatureCelsius: Double = 0.0,
    val uptimeMs: Long = 0L,
    val isNetworkValidated: Boolean = false,
    val isNetworkMetered: Boolean = false,
) {
    val ramUsageFraction: Float
        get() = if (totalRamMb > 0L) (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f

    val usedStorageGb: Double
        get() = (totalStorageGb - availableStorageGb).coerceAtLeast(0.0)

    val storageUsageFraction: Float
        get() = if (totalStorageGb > 0.0) (usedStorageGb / totalStorageGb).toFloat().coerceIn(0f, 1f) else 0f

    fun isStale(nowEpochMs: Long, staleThresholdMs: Long = 300_000L): Boolean =
        capturedAtEpochMs <= 0L || (nowEpochMs - capturedAtEpochMs) > staleThresholdMs
}
