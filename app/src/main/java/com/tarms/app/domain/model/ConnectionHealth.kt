package com.tarms.app.domain.model

sealed interface ConnectionState {
    data object NotConfigured : ConnectionState
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data class Connected(
        val endpointHost: String,
        val latencyMs: Long,
        val checkedAtEpochMs: Long,
    ) : ConnectionState
    data class AuthError(val reason: String) : ConnectionState
    data object NetworkUnavailable : ConnectionState
}

data class ConnectionStatusSnapshot(
    val backendBaseUrl: String,
    val telegramGatewayMode: String = "Backend-Mediated (No Client Bot Token)",
    val networkTransport: NetworkTransport = NetworkTransport.NONE,
    val connectionState: ConnectionState = ConnectionState.NotConfigured,
    val lastCheckedEpochMs: Long? = null,
)
