package com.tarms.app.core.config

import com.tarms.app.BuildConfig

data class AppConfig(
    val backendBaseUrl: String = BuildConfig.DEFAULT_BACKEND_URL,
    val pairingCodeTtlMs: Long = DEFAULT_PAIRING_CODE_TTL_MS,
    val defaultSessionTimeoutMinutes: Int = DEFAULT_SESSION_TIMEOUT_MINUTES,
    val maxAuditLogEntries: Int = MAX_AUDIT_LOG_ENTRIES,
    val enforceHttpsOnly: Boolean = true,
) {
    val isBackendConfigured: Boolean
        get() = backendBaseUrl.isNotBlank()

    companion object {
        const val DEFAULT_PAIRING_CODE_TTL_MS: Long = 5 * 60 * 1000L
        const val DEFAULT_SESSION_TIMEOUT_MINUTES: Int = 30
        const val DEFAULT_MAX_PAIRING_ATTEMPTS: Int = 3
        const val MAX_CONSUMED_PAIRING_CODES: Int = 50
        const val DEFAULT_HEARTBEAT_INTERVAL_MS: Long = 30_000L
        const val MAX_HEARTBEAT_STALENESS_MS: Long = 120_000L
        const val MAX_AUDIT_LOG_ENTRIES: Int = 200
        const val CLIENT_PROTOCOL_VERSION: String = "1"
    }
}
