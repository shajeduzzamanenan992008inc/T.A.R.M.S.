package com.tarms.app.networking.dto

import kotlinx.serialization.Serializable

@Serializable
data class BackendErrorDto(
    val code: String = "",
    val message: String = "",
    val requestId: String = "",
    val retryable: Boolean = false,
    val serverTimeEpochMs: Long = 0L,
)

@Serializable
data class DeviceRegisterRequestDto(
    val requestId: String,
    val idempotencyKey: String,
    val deviceId: String,
    val deviceModel: String,
    val androidRelease: String,
    val sdkInt: Int,
    val publicKeyAlgorithm: String,
    val devicePublicKeyBase64: String,
    val publicKeyFingerprint: String,
    val appVersion: String,
    val clientProtocolVersion: String,
)

@Serializable
data class DeviceRegisterResponseDto(
    val registered: Boolean = false,
    val deviceId: String = "",
    val deviceToken: String = "",
    val serverSigningPublicKeyBase64: String = "",
    val registeredAtEpochMs: Long = 0L,
    val serverTimeEpochMs: Long = 0L,
    val status: String = "",
    val message: String = "",
)

@Serializable
data class PairingInitiateRequestDto(
    val requestId: String = "",
    val idempotencyKey: String = "",
    val deviceId: String = "",
    val deviceModel: String,
    val androidRelease: String,
    val pairingCode: String,
    val pairingCodeHash: String = "",
    val devicePublicKeyFingerprint: String = "",
    val deviceSignatureBase64: String = "",
    val expiresAtEpochMs: Long,
    val maxAttempts: Int = 3,
    val clientProtocolVersion: String = "1",
)

@Serializable
data class PairingInitiateResponseDto(
    val accepted: Boolean = false,
    val pairingRequestId: String = "",
    val expiresAtEpochMs: Long = 0L,
    val maxAttempts: Int = 3,
    val serverTimeEpochMs: Long = 0L,
    val message: String = "",
)

@Serializable
data class PairingVerifyRequestDto(
    val requestId: String = "",
    val idempotencyKey: String = "",
    val deviceId: String = "",
    val pairingCode: String,
    val operatorHint: String,
    val devicePublicKeyFingerprint: String = "",
    val deviceSignatureBase64: String = "",
    val clientTimestampEpochMs: Long = 0L,
    val clientProtocolVersion: String,
)

@Serializable
data class PairingVerifyResponseDto(
    val authorized: Boolean = false,
    val deviceId: String = "",
    val sessionId: String = "",
    val sessionToken: String = "",
    val refreshToken: String = "",
    val operatorLabel: String = "",
    val serverSigningPublicKeyBase64: String = "",
    val pairedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val serverTimeEpochMs: Long = 0L,
    val scopes: List<String> = emptyList(),
    val attemptsRemaining: Int? = null,
    val errorCode: String = "",
    val message: String = "",
)

@Serializable
data class DeviceAuthorizationStatusResponseDto(
    val deviceId: String = "",
    val registered: Boolean = false,
    val paired: Boolean = false,
    val authorized: Boolean = false,
    val revoked: Boolean = false,
    val revocationReason: String = "",
    val activeSessionId: String = "",
    val expiresAtEpochMs: Long = 0L,
    val serverSigningPublicKeyBase64: String = "",
    val serverTimeEpochMs: Long = 0L,
    val grantedScopes: List<String> = emptyList(),
    val message: String = "",
)

@Serializable
data class SessionCreateRequestDto(
    val requestId: String,
    val idempotencyKey: String,
    val deviceId: String,
    val pairingSessionId: String,
    val requestedScopes: List<String>,
    val requestedTimeoutMinutes: Int,
    val clientTimestampEpochMs: Long,
    val deviceSignatureBase64: String,
    val clientProtocolVersion: String,
)

@Serializable
data class SessionStatusResponseDto(
    val authorized: Boolean = false,
    val deviceId: String = "",
    val sessionId: String = "",
    val sessionToken: String = "",
    val status: String = "",
    val activeScopes: List<String> = emptyList(),
    val startedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val heartbeatIntervalSeconds: Int = 30,
    val serverSigningPublicKeyBase64: String = "",
    val serverTimeEpochMs: Long = 0L,
    val revoked: Boolean = false,
    val revocationReason: String = "",
    val pendingUninstallRequest: PendingUninstallRequestDto? = null,
    val message: String = "",
)

@Serializable
data class SessionRevokeRequestDto(
    val requestId: String = "",
    val idempotencyKey: String = "",
    val deviceId: String = "",
    val sessionId: String,
    val reason: String,
    val revokedByDeviceOwner: Boolean = true,
)

@Serializable
data class DeviceUnpairRequestDto(
    val requestId: String,
    val idempotencyKey: String,
    val deviceId: String,
    val sessionId: String = "",
    val reason: String,
    val wipeServerSession: Boolean = true,
)

@Serializable
data class DeviceUnpairResponseDto(
    val unpaired: Boolean = false,
    val deviceId: String = "",
    val serverTimeEpochMs: Long = 0L,
    val message: String = "",
)

@Serializable
data class SessionHeartbeatRequestDto(
    val requestId: String,
    val deviceId: String,
    val sessionId: String,
    val clientTimestampEpochMs: Long,
    val activeScopes: List<String>,
    val deviceSignatureBase64: String,
)

@Serializable
data class PendingDiagnosticRequestDto(
    val requestId: String,
    val deviceId: String = "",
    val sessionId: String = "",
    val requestedScope: String = "",
    val reason: String = "",
    val requestedByOperator: String = "",
    val issuedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val serverAuthorized: Boolean = false,
)

@Serializable
data class PendingUninstallRequestDto(
    val requestId: String,
    val deviceId: String = "",
    val sessionId: String = "",
    val targetPackageName: String = "",
    val requestedByOperator: String = "",
    val reason: String = "",
    val nonce: String = "",
    val issuedAtEpochMs: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val serverAuthorized: Boolean = false,
    val serverSignatureBase64: String = "",
)

@Serializable
data class UninstallAckRequestDto(
    val requestId: String,
    val idempotencyKey: String,
    val deviceId: String,
    val sessionId: String,
    val outcome: String,
    val detail: String = "",
    val clientTimestampEpochMs: Long,
    val deviceSignatureBase64: String,
)

@Serializable
data class UninstallAckResponseDto(
    val accepted: Boolean = false,
    val requestId: String = "",
    val status: String = "",
    val serverTimeEpochMs: Long = 0L,
    val message: String = "",
)

@Serializable
data class SessionHeartbeatResponseDto(
    val authorized: Boolean = false,
    val deviceId: String = "",
    val sessionId: String = "",
    val status: String = "",
    val expiresAtEpochMs: Long = 0L,
    val serverTimeEpochMs: Long = 0L,
    val revoked: Boolean = false,
    val revocationReason: String = "",
    val pendingDiagnosticRequest: PendingDiagnosticRequestDto? = null,
    val pendingUninstallRequest: PendingUninstallRequestDto? = null,
    val pendingCommands: List<RemoteCommandDto> = emptyList(),
    val message: String = "",
)

@Serializable
data class DiagnosticSnapshotSummaryDto(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val usedRamMb: Long,
    val totalRamMb: Long,
    val usedStorageGb: Double,
    val totalStorageGb: Double,
    val networkTransport: String,
    val capturedAtEpochMs: Long,
)

@Serializable
data class DiagnosticReportRequestDto(
    val requestId: String,
    val idempotencyKey: String,
    val deviceId: String,
    val sessionId: String,
    val approvedByOwner: Boolean,
    val scope: String,
    val deviceSignatureBase64: String,
    val snapshot: DiagnosticSnapshotSummaryDto,
)

@Serializable
data class DiagnosticReportResponseDto(
    val accepted: Boolean = false,
    val requestId: String = "",
    val serverTimeEpochMs: Long = 0L,
    val message: String = "",
)

@Serializable
data class TelegramGatewayEventRequestDto(
    val requestId: String,
    val idempotencyKey: String,
    val deviceId: String,
    val sessionId: String,
    val eventType: String,
    val summary: String,
    val clientTimestampEpochMs: Long,
)

@Serializable
data class TelegramGatewayEventResponseDto(
    val delivered: Boolean = false,
    val requestId: String = "",
    val serverTimeEpochMs: Long = 0L,
    val message: String = "",
)

@Serializable
data class HealthCheckResponseDto(
    val status: String,
    val serverTimeEpochMs: Long = 0L,
    val telegramBridgeReady: Boolean = false,
)

@Serializable
data class SessionRefreshRequestDto(
    val requestId: String,
    val sessionId: String,
    val refreshToken: String,
)

@Serializable
data class SessionRefreshResponseDto(
    val authorized: Boolean = false,
    val deviceId: String = "",
    val sessionId: String = "",
    val sessionToken: String = "",
    val refreshToken: String = "",
    val expiresAtEpochMs: Long = 0L,
    val serverTimeEpochMs: Long = 0L,
    val revoked: Boolean = false,
    val code: String = "",
    val message: String = "",
)

@Serializable
data class ScreenShareStateRequestDto(
    val requestId: String,
    val active: Boolean,
    val clientTimestampEpochMs: Long,
)

@Serializable
data class ScreenShareStateResponseDto(
    val accepted: Boolean = false,
    val sessionId: String = "",
    val screenShareActive: Boolean = false,
    val serverTimeEpochMs: Long = 0L,
    val message: String = "",
)
