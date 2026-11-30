package com.tarms.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ManagedScope(val label: String, val description: String) {
    DIAGNOSTICS_READ_ONLY(
        label = "Diagnostics Read-Only",
        description = "Share device hardware, memory, battery, and connectivity health when requested and approved.",
    ),
    SESSION_STATUS_SYNC(
        label = "Session Status Sync",
        description = "Report active support session status, heartbeats, and expiration to the authorized operator.",
    ),
    GUIDED_SCREEN_SHARE(
        label = "Guided Screen Share",
        description = "Share device screen only after explicit MediaProjection system consent, with persistent notification and instant stop.",
    ),
}

@Serializable
data class PairingCode(
    val code: String,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val codeId: String = "",
    val maxAttempts: Int = 3,
) {
    fun isExpired(nowEpochMs: Long): Boolean = nowEpochMs >= expiresAtEpochMs

    fun remainingSeconds(nowEpochMs: Long): Long =
        ((expiresAtEpochMs - nowEpochMs) / 1000L).coerceAtLeast(0L)
}

@Serializable
data class DeviceRegistrationSummary(
    val deviceId: String = "",
    val publicKeyFingerprint: String = "",
    val isRegistered: Boolean = false,
    val registeredAtEpochMs: Long? = null,
)

@Serializable
sealed interface PairingState {
    @Serializable
    data object Unpaired : PairingState

    @Serializable
    data class CodeGenerated(
        val pairingCode: PairingCode,
        val attemptsUsed: Int = 0,
        val maxAttempts: Int = pairingCode.maxAttempts,
        val isConsumed: Boolean = false,
        val backendInitiated: Boolean = false,
    ) : PairingState

    @Serializable
    data class PendingVerification(val code: String) : PairingState

    @Serializable
    data class Paired(
        val sessionId: String,
        val operatorLabel: String,
        val pairedAtEpochMs: Long,
        val expiresAtEpochMs: Long,
        val grantedScopes: Set<ManagedScope>,
        val deviceId: String = "",
        val keyFingerprint: String = "",
        val serverClockOffsetMs: Long = 0L,
        val lastServerVerifiedAtEpochMs: Long = pairedAtEpochMs,
        val serverSigningPublicKeyBase64: String = "",
    ) : PairingState {
        fun effectiveNow(localNowEpochMs: Long): Long = localNowEpochMs + serverClockOffsetMs

        fun isExpired(nowEpochMs: Long): Boolean = effectiveNow(nowEpochMs) >= expiresAtEpochMs
    }

    @Serializable
    data class Expired(val expiredAtEpochMs: Long, val reason: String) : PairingState

    @Serializable
    data class Revoked(val revokedAtEpochMs: Long, val reason: String) : PairingState

    @Serializable
    data class AuthFailed(val code: String, val message: String) : PairingState
}

@Serializable
data class RemoteSessionState(
    val isActive: Boolean = false,
    val sessionId: String? = null,
    val deviceId: String = "",
    val startedAtEpochMs: Long? = null,
    val expiresAtEpochMs: Long? = null,
    val serverClockOffsetMs: Long = 0L,
    val lastHeartbeatEpochMs: Long? = null,
    val isAuthorizedByServer: Boolean = false,
    val heartbeatFailureCount: Int = 0,
    val activeScopes: Set<ManagedScope> = emptySet(),
    val statusMessage: String = "No active remote support session.",
) {
    fun effectiveNow(localNowEpochMs: Long): Long = localNowEpochMs + serverClockOffsetMs

    fun isExpired(localNowEpochMs: Long): Boolean {
        val expiry = expiresAtEpochMs ?: return false
        return effectiveNow(localNowEpochMs) >= expiry
    }
}

@Serializable
data class PendingDiagnosticRequest(
    val requestId: String,
    val deviceId: String,
    val sessionId: String,
    val requestedScope: ManagedScope,
    val reason: String,
    val requestedByOperator: String,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val serverAuthorized: Boolean,
) {
    fun isExpired(effectiveNowEpochMs: Long): Boolean = effectiveNowEpochMs >= expiresAtEpochMs
}

@Serializable
enum class UninstallOutcome {
    USER_PRESENTED,
    UNINSTALL_REQUESTED_UNCONFIRMED,
    CANCELLED_BY_USER,
    REJECTED_EXPIRED,
    REJECTED_INVALID,
}

@Serializable
data class PendingUninstallRequest(
    val requestId: String,
    val deviceId: String,
    val sessionId: String,
    val targetPackageName: String,
    val requestedByOperator: String,
    val reason: String,
    val nonce: String,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val serverAuthorized: Boolean,
    val serverSignatureBase64: String,
) {
    fun canonicalSigningPayload(): String =
        "UNINSTALL_REQ|$requestId|$deviceId|$sessionId|$targetPackageName|$nonce|$issuedAtEpochMs|$expiresAtEpochMs"

    fun isExpired(effectiveNowEpochMs: Long): Boolean = effectiveNowEpochMs >= expiresAtEpochMs
}
