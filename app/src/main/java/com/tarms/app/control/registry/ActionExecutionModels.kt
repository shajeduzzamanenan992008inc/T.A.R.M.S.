package com.tarms.app.control.registry

import com.tarms.app.intelligence.ActionSchema
import com.tarms.app.intelligence.StructuredCommand
import kotlinx.serialization.Serializable

@Serializable
enum class CommandOrigin {
    TELEGRAM_DIRECT,
    TELEGRAM_BACKEND_PROXY,
    IN_APP_OWNER_CONSOLE,
}

@Serializable
enum class ActionExecutionStatus {
    SUCCESS,
    NEEDS_USER_ACTION,
    UNSUPPORTED,
    FAILED,
    REJECTED,
}

@Serializable
enum class RiskLevel {
    READ_ONLY,
    STANDARD_CONTROL,
    SENSITIVE_CONFIRMATION,
}

data class RegisteredActionSpec(
    val schema: ActionSchema,
    val minSdk: Int = 26,
    val requiredRuntimePermissions: List<String> = emptyList(),
    val requiresWriteSettings: Boolean = false,
    val requiresAccessibilityService: Boolean = false,
    val requiresUserSafConsent: Boolean = false,
    val requiresOwnerConfirmation: Boolean = false,
    val riskLevel: RiskLevel = RiskLevel.STANDARD_CONTROL,
    val timeoutMs: Long = 10_000L,
    val apiCompatibilityNote: String = "Supported on Android 8.0+ (API 26+).",
)

data class CommandExecutionRequest(
    val commandId: String,
    val rawCommandText: String,
    val structuredCommand: StructuredCommand,
    val origin: CommandOrigin,
    val senderChatId: String? = null,
    val deviceId: String? = null,
    val sessionId: String? = null,
    val ownerConfirmed: Boolean = false,
    val requestedAtEpochMs: Long,
)

@Serializable
data class ActionExecutionResult(
    val commandId: String,
    val actionId: String,
    val status: ActionExecutionStatus,
    val summary: String,
    val errorCode: String = "",
    val userActionHint: String = "",
    val diagnosticsData: Map<String, String> = emptyMap(),
    val executedAtEpochMs: Long,
)

@Serializable
data class ExecutedCommandLedgerEntry(
    val commandId: String,
    val actionId: String,
    val origin: CommandOrigin,
    val status: ActionExecutionStatus,
    val summary: String,
    val errorCode: String = "",
    val executedAtEpochMs: Long,
)
