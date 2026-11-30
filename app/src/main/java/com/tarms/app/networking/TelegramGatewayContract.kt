package com.tarms.app.networking

import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.ManagedScope

data class TelegramGatewayCommand(
    val requestId: String,
    val deviceId: String,
    val sessionId: String,
    val action: String,
    val requestedBy: String,
    val serverAuthorized: Boolean,
    val issuedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val requestedScope: ManagedScope = ManagedScope.SESSION_STATUS_SYNC,
    val payloadSummary: String = "",
)

/**
 * Architectural boundary for authenticated backend session forwarding to Telegram.
 *
 * Telegram Bot connection verification and Keystore-backed credential lifecycle are handled by
 * [TelegramVerificationService] and [com.tarms.app.domain.repository.TelegramConnectionRepository].
 * Remote management commands and status events require active backend pairing, owner consent, and
 * [com.tarms.app.domain.model.TelegramConnectionMode.BACKEND_PROXY] — a Telegram Bot connection
 * alone never authorizes device access, and direct-mode tokens are never reused for backend RPCs.
 */
interface TelegramGatewayContract {
    suspend fun publishConsentedDiagnosticSummary(
        sessionId: String,
        snapshot: DeviceSnapshot,
    ): AppResult<Unit>

    suspend fun notifySessionStateChanged(
        sessionId: String,
        stateSummary: String,
    ): AppResult<Unit>

    suspend fun authorizeGatewayCommand(
        command: TelegramGatewayCommand,
    ): AppResult<Unit>
}

class UnconfiguredTelegramGateway : TelegramGatewayContract {
    override suspend fun publishConsentedDiagnosticSummary(
        sessionId: String,
        snapshot: DeviceSnapshot,
    ): AppResult<Unit> = AppResult.Failure(
        code = "BACKEND_REQUIRED",
        message = "Telegram gateway notifications require an authenticated T.A.R.M.S. backend.",
    )

    override suspend fun notifySessionStateChanged(
        sessionId: String,
        stateSummary: String,
    ): AppResult<Unit> = AppResult.Failure(
        code = "BACKEND_REQUIRED",
        message = "Telegram gateway notifications require an authenticated T.A.R.M.S. backend.",
    )

    override suspend fun authorizeGatewayCommand(
        command: TelegramGatewayCommand,
    ): AppResult<Unit> = AppResult.Failure(
        code = "BACKEND_REQUIRED",
        message = "Telegram gateway commands require an authenticated T.A.R.M.S. backend.",
    )
}
