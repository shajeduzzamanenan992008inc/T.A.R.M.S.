package com.tarms.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class TelegramConnectionMode(val label: String) {
    DIRECT_HTTPS("Encrypted Direct HTTPS"),
    BACKEND_PROXY("Authenticated Backend Proxy"),
}

@Serializable
data class TelegramConnectionMetadata(
    val isConnected: Boolean = false,
    val botId: Long = 0L,
    val botUsername: String = "",
    val botDisplayName: String = "",
    val chatIdMasked: String = "",
    val chatTitle: String = "",
    val chatType: String = "",
    val mode: TelegramConnectionMode = TelegramConnectionMode.DIRECT_HTTPS,
    val verifiedAtEpochMs: Long = 0L,
)

sealed interface TelegramConnectionStatus {
    data class Disconnected(
        val reason: String = "No Telegram bot connected.",
    ) : TelegramConnectionStatus

    data object Connecting : TelegramConnectionStatus

    data class Connected(
        val botId: Long,
        val botUsername: String,
        val botDisplayName: String,
        val chatIdMasked: String,
        val chatTitle: String,
        val chatType: String,
        val mode: TelegramConnectionMode,
        val verifiedAtEpochMs: Long,
    ) : TelegramConnectionStatus

    data class Failed(
        val code: String,
        val message: String,
        val isTokenRevokedOrExpired: Boolean = false,
    ) : TelegramConnectionStatus
}
