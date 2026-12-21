package com.tarms.app.control.validation

import android.os.Build
import com.tarms.app.control.ledger.CommandExecutionLedger
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.control.registry.CommandExecutionRequest
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.registry.RegisteredActionSpec
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.intelligence.ParameterType
import com.tarms.app.security.vault.TelegramCredentialVault
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

sealed interface CommandValidationOutcome {
    data class Valid(val spec: RegisteredActionSpec) : CommandValidationOutcome
    data class DuplicateReplay(val existingSummary: String) : CommandValidationOutcome
    data class NeedsOwnerConfirmation(val spec: RegisteredActionSpec, val promptMessage: String) : CommandValidationOutcome
    data class Rejected(val code: String, val reason: String) : CommandValidationOutcome
}

/**
 * Fail-closed security & schema gate executed after AI command translation and BEFORE
 * any Android API or Accessibility action runs.
 */
@Singleton
class CommandValidator(
    private val registry: AndroidActionRegistry,
    private val ledger: CommandExecutionLedger,
    private val prefs: TarmsPreferencesDataSource,
    private val telegramVault: TelegramCredentialVault,
    private val sdkIntProvider: () -> Int = { Build.VERSION.SDK_INT },
) {
    @Inject
    constructor(
        registry: AndroidActionRegistry,
        ledger: CommandExecutionLedger,
        prefs: TarmsPreferencesDataSource,
        telegramVault: TelegramCredentialVault,
    ) : this(
        registry = registry,
        ledger = ledger,
        prefs = prefs,
        telegramVault = telegramVault,
        sdkIntProvider = { Build.VERSION.SDK_INT },
    )

    suspend fun validate(request: CommandExecutionRequest): CommandValidationOutcome {
        if (request.commandId.isBlank()) {
            return CommandValidationOutcome.Rejected(
                code = "COMMAND_ID_MISSING",
                reason = "Every remote or local command requires a unique commandId for replay protection.",
            )
        }

        val previous = ledger.getCachedResult(request.commandId)
        if (previous != null) {
            return CommandValidationOutcome.DuplicateReplay(
                existingSummary = "Duplicate command '${request.commandId}' already processed (${previous.status.name}): ${previous.summary}",
            )
        }

        val spec = registry.findSpec(request.structuredCommand.actionId)
            ?: return CommandValidationOutcome.Rejected(
                code = "ACTION_NOT_REGISTERED",
                reason = "Action '${request.structuredCommand.actionId}' is not in the T.A.R.M.S. AndroidActionRegistry.",
            )

        val consent: ConsentRecord = prefs.consentFlow.first()
        if (!consent.isAccepted) {
            return CommandValidationOutcome.Rejected(
                code = "OWNER_CONSENT_REQUIRED",
                reason = "Device owner policy consent has not been accepted or was revoked.",
            )
        }

        when (request.origin) {
            CommandOrigin.TELEGRAM_DIRECT -> {
                val meta: TelegramConnectionMetadata = prefs.telegramMetadataFlow.first()
                val creds = telegramVault.load()
                if (!meta.isConnected || creds == null || creds.botToken.isBlank() || creds.chatId.isBlank()) {
                    return CommandValidationOutcome.Rejected(
                        code = "TELEGRAM_NOT_CONNECTED",
                        reason = "Direct Telegram command execution is disabled because no verified Telegram bot connection is active.",
                    )
                }
                val sender = request.senderChatId?.trim().orEmpty()
                if (sender.isEmpty() || sender != creds.chatId.trim()) {
                    return CommandValidationOutcome.Rejected(
                        code = "UNAUTHORIZED_TELEGRAM_SENDER",
                        reason = "Blocked Telegram command from non-owner chat ID.",
                    )
                }
            }

            CommandOrigin.TELEGRAM_BACKEND_PROXY -> {
                val pairing = prefs.pairingStateFlow.first()
                val session: RemoteSessionState = prefs.remoteSessionFlow.first()
                val now = request.requestedAtEpochMs
                if (pairing !is PairingState.Paired || pairing.isExpired(now)) {
                    return CommandValidationOutcome.Rejected(
                        code = "DEVICE_NOT_PAIRED",
                        reason = "Device must hold an active, unexpired owner pairing to execute backend-proxied commands.",
                    )
                }
                if (!session.isActive || session.isExpired(now) || !session.isAuthorizedByServer) {
                    return CommandValidationOutcome.Rejected(
                        code = "REMOTE_SESSION_INACTIVE",
                        reason = "An active server-verified support session is required for backend command execution.",
                    )
                }
                if (!request.deviceId.isNullOrBlank() && request.deviceId != pairing.deviceId) {
                    return CommandValidationOutcome.Rejected(
                        code = "DEVICE_IDENTITY_MISMATCH",
                        reason = "Command target deviceId does not match this device.",
                    )
                }
            }

            CommandOrigin.IN_APP_OWNER_CONSOLE -> {
                // Local owner interacting directly on device UI; consent already verified above.
            }
        }

        val sdk = sdkIntProvider()
        if (sdk < spec.minSdk) {
            return CommandValidationOutcome.Rejected(
                code = "ANDROID_SDK_TOO_LOW",
                reason = "${spec.schema.actionId} requires Android API ${spec.minSdk}+ (device runs API $sdk). ${spec.apiCompatibilityNote}",
            )
        }

        val paramError = validateParameters(spec, request.structuredCommand.parameters)
        if (paramError != null) {
            return CommandValidationOutcome.Rejected(
                code = "INVALID_ACTION_PARAMETERS",
                reason = paramError,
            )
        }

        if (spec.requiresOwnerConfirmation && !request.ownerConfirmed) {
            return CommandValidationOutcome.NeedsOwnerConfirmation(
                spec = spec,
                promptMessage = "${spec.schema.actionId} requires explicit owner confirmation on-device (${spec.apiCompatibilityNote}).",
            )
        }

        return CommandValidationOutcome.Valid(spec)
    }

    private fun validateParameters(
        spec: RegisteredActionSpec,
        params: Map<String, String>,
    ): String? {
        val allowedNames = spec.schema.parameters.map { it.name }.toSet()
        val unknown = params.keys.firstOrNull { it !in allowedNames }
        if (unknown != null) {
            return "Unexpected parameter '$unknown' for ${spec.schema.actionId}."
        }

        for (p in spec.schema.parameters) {
            val raw = params[p.name]
            if (raw.isNullOrBlank()) {
                if (p.required) {
                    return "Missing required parameter '${p.name}' for ${spec.schema.actionId}."
                }
                continue
            }

            when (p.type) {
                ParameterType.INTEGER_PERCENT,
                ParameterType.INTEGER_SECONDS,
                ParameterType.INTEGER_COORDINATE,
                -> {
                    val intVal = raw.toIntOrNull()
                        ?: return "Parameter '${p.name}' must be an integer (got '$raw')."
                    if (p.minInt != null && intVal < p.minInt) {
                        return "Parameter '${p.name}' ($intVal) is below minimum ${p.minInt}."
                    }
                    if (p.maxInt != null && intVal > p.maxInt) {
                        return "Parameter '${p.name}' ($intVal) exceeds maximum ${p.maxInt}."
                    }
                }

                ParameterType.BOOLEAN_TOGGLE,
                ParameterType.SCROLL_DIRECTION,
                -> {
                    val normalized = raw.trim().lowercase()
                    if (p.allowedValues.isNotEmpty() && normalized !in p.allowedValues) {
                        return "Parameter '${p.name}' ('$raw') must be one of ${p.allowedValues.joinToString()}."
                    }
                }

                ParameterType.STRING -> {
                    if (raw.length > 240) {
                        return "Parameter '${p.name}' exceeds safe length limit (240 chars)."
                    }
                }
            }
        }
        return null
    }
}
