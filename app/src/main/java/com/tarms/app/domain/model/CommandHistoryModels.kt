package com.tarms.app.domain.model

/**
 * Client-side query for `GET /v1/commands`.
 *
 * Ownership is never supplied here: the backend resolves the caller from the
 * bearer token and filters by the devices that operator actually owns.
 */
data class CommandHistoryQuery(
    val commandType: String = "",
    val status: String = "",
    val deviceId: String = "",
    val fromEpochMs: Long? = null,
    val toEpochMs: Long? = null,
    val limit: Int = DEFAULT_PAGE_SIZE,
    val offset: Int = 0,
) {
    companion object {
        const val DEFAULT_PAGE_SIZE = 25
        const val MAX_PAGE_SIZE = 200
    }
}

/**
 * One server page of command history. [total] and [hasMore] come from the
 * backend so the UI never assumes it holds the complete history.
 */
data class CommandHistoryPage(
    val commands: List<RemoteCommandItem> = emptyList(),
    val total: Int = 0,
    val returned: Int = 0,
    val limit: Int = CommandHistoryQuery.DEFAULT_PAGE_SIZE,
    val offset: Int = 0,
    val hasMore: Boolean = false,
)

/**
 * Alert types whose backend event *and* notification-preference gating are
 * implemented. Anything not listed here must not be offered in the UI.
 *
 * `PAIRING_REQUESTED` is intentionally absent: the backend emits `DEVICE_PAIRED`
 * after a verified pairing, never a "requested" event.
 * `SESSION_EXPIRED` is intentionally absent: expiry writes audit + timeline
 * entries but raises no alert.
 */
object TarmsAlertTypes {
    const val DEVICE_OFFLINE = "DEVICE_OFFLINE"
    const val DEVICE_RECOVERED = "DEVICE_RECOVERED"
    const val LOW_BATTERY = "LOW_BATTERY"
    const val DEVICE_PAIRED = "DEVICE_PAIRED"
    const val SESSION_STARTED = "SESSION_STARTED"
    const val SESSION_REVOKED = "SESSION_REVOKED"
    const val DIAGNOSTIC_COMPLETED = "DIAGNOSTIC_COMPLETED"
    const val COMMAND_FAILED = "COMMAND_FAILED"

    /** Ordered alert catalogue with owner-facing copy. */
    val entries: List<AlertTypeDescriptor> = listOf(
        AlertTypeDescriptor(
            DEVICE_OFFLINE,
            "Device offline",
            "Raised once a device misses its heartbeat past the configured grace window, after a delayed check to avoid false positives.",
        ),
        AlertTypeDescriptor(
            DEVICE_RECOVERED,
            "Device recovered",
            "Sent when a device that was alerted offline starts reporting again.",
        ),
        AlertTypeDescriptor(
            LOW_BATTERY,
            "Low battery",
            "Triggered below the configured threshold while discharging, with hysteresis so a device near the threshold does not flap.",
        ),
        AlertTypeDescriptor(
            DEVICE_PAIRED,
            "Device paired",
            "Sent after a pairing code and signed device challenge are verified. There is no separate \"pairing requested\" alert.",
        ),
        AlertTypeDescriptor(
            SESSION_STARTED,
            "Session started",
            "Sent when an owner-approved support session becomes active with scoped permissions.",
        ),
        AlertTypeDescriptor(
            SESSION_REVOKED,
            "Session revoked",
            "Security alert sent the moment a support session is revoked; it is never suppressed by maintenance windows.",
        ),
        AlertTypeDescriptor(
            DIAGNOSTIC_COMPLETED,
            "Diagnostic completed",
            "Sent after the owner approves and the device uploads a signed diagnostic report.",
        ),
        AlertTypeDescriptor(
            COMMAND_FAILED,
            "Command failed",
            "Sent when the target device acknowledges that an authorized command could not complete.",
        ),
    )

    fun descriptorFor(alertType: String): AlertTypeDescriptor? =
        entries.firstOrNull { it.alertType == alertType }
}

data class AlertTypeDescriptor(
    val alertType: String,
    val title: String,
    val description: String,
)

/** One owner-facing alert preference row (device scope `*` = all devices). */
data class AlertPreferenceItem(
    val alertType: String,
    val title: String,
    val description: String,
    val enabled: Boolean,
    val batteryThresholdPct: Int = 20,
    val offlineGraceMs: Long = 180_000L,
)
