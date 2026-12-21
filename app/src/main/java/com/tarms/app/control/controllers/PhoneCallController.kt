package com.tarms.app.control.controllers

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_END_PHONE_CALL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_MAKE_PHONE_CALL
import com.tarms.app.intelligence.StructuredCommand
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class CallOutcomeType {
    DIRECT_CALL_STARTED,
    DIALER_OPENED,
    DIALER_OPENED_NEEDS_PERMISSION,
    CALL_ENDED,
    NO_ACTIVE_CALL,
    PERMISSION_REQUIRED,
    UNSUPPORTED,
    INVALID_NUMBER,
    FAILED,
}

data class CallOutcome(
    val type: CallOutcomeType,
    val message: String,
    val phoneNumber: String? = null,
    val missingPermission: String? = null,
)

data class PhoneCallState(
    val hasTelephonyHardware: Boolean = true,
    val callPhonePermissionGranted: Boolean = false,
    val answerPhoneCallsPermissionGranted: Boolean = false,
    val supportsEndCallApi: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
    val lastDialedNumber: String? = null,
    val lastStatus: String = "Type a phone number in Telegram (or enter it below) to place a call. Grant permissions for one-step calling and remote call end.",
    val lastError: String? = null,
)

/**
 * Owner-authorized phone calling and call termination controller.
 *
 * - Strictly uses ONLY `CALL_PHONE` (optional direct call; falls back to zero-permission `ACTION_DIAL`)
 *   and `ANSWER_PHONE_CALLS` (optional `TelecomManager.endCall()` on Android 9+ / API 28+).
 * - Never requests `READ_CALL_LOG`, `READ_CONTACTS`, `READ_PHONE_STATE`, `READ_SMS`, or `SEND_SMS`.
 * - Blocks remote USSD/MMI codes (`*` and `#`).
 */
@Singleton
class PhoneCallController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider,
) {
    private val mutableState = MutableStateFlow(buildSnapshot())
    val state: StateFlow<PhoneCallState> = mutableState.asStateFlow()

    private fun buildSnapshot(): PhoneCallState = PhoneCallState(
        hasTelephonyHardware = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
        callPhonePermissionGranted = hasCallPhonePermission(),
        answerPhoneCallsPermissionGranted = hasAnswerPhoneCallsPermission(),
        supportsEndCallApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
    )

    fun refreshPermissions() {
        mutableState.value = mutableState.value.copy(
            hasTelephonyHardware = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
            callPhonePermissionGranted = hasCallPhonePermission(),
            answerPhoneCallsPermissionGranted = hasAnswerPhoneCallsPermission(),
            supportsEndCallApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P,
        )
    }

    fun hasCallPhonePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
            PackageManager.PERMISSION_GRANTED

    fun hasAnswerPhoneCallsPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            false
        }

    fun onCallPhonePermissionResult(granted: Boolean) {
        val actual = granted && hasCallPhonePermission()
        mutableState.value = mutableState.value.copy(
            callPhonePermissionGranted = actual,
            lastStatus = if (actual) {
                "Direct Calling (CALL_PHONE) granted. Numbers sent in Telegram will place calls directly."
            } else {
                "CALL_PHONE denied. Numbers sent in Telegram will open the Phone dialer pre-filled instead."
            },
            lastError = if (actual) null else "CALL_PHONE permission was denied.",
        )
    }

    fun onAnswerPhoneCallsPermissionResult(granted: Boolean) {
        val actual = granted && hasAnswerPhoneCallsPermission()
        mutableState.value = mutableState.value.copy(
            answerPhoneCallsPermissionGranted = actual,
            lastStatus = if (actual) {
                "End Call permission (ANSWER_PHONE_CALLS) granted. You can end active calls via Telegram or in-app."
            } else {
                "ANSWER_PHONE_CALLS denied. Remote call ending requires this permission on Android 9+."
            },
            lastError = if (actual) null else "ANSWER_PHONE_CALLS permission was denied.",
        )
    }

    fun placeCall(rawNumber: String): CallOutcome {
        refreshPermissions()
        val sanitized = sanitizePhoneNumber(rawNumber)
            ?: return failOutcome(
                type = CallOutcomeType.INVALID_NUMBER,
                message = "Invalid phone number '$rawNumber'. Use 3–15 digits with an optional leading '+' (USSD codes with * or # are blocked).",
            )

        val telUri = Uri.parse("tel:$sanitized")
        if (hasCallPhonePermission()) {
            val callIntent = Intent(Intent.ACTION_CALL, telUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val started = try {
                context.startActivity(callIntent)
                true
            } catch (_: SecurityException) {
                false
            } catch (_: Exception) {
                false
            }
            if (started) {
                mutableState.value = mutableState.value.copy(
                    lastDialedNumber = sanitized,
                    lastStatus = "Calling $sanitized via Phone app…",
                    lastError = null,
                )
                return CallOutcome(
                    type = CallOutcomeType.DIRECT_CALL_STARTED,
                    message = "Calling $sanitized (handed off to Android Phone app).",
                    phoneNumber = sanitized,
                )
            }
        }

        // Graceful fallback to zero-permission dialer with number pre-filled.
        val dialIntent = Intent(Intent.ACTION_DIAL, telUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val openedDialer = runCatching { context.startActivity(dialIntent) }.isSuccess
        return if (openedDialer) {
            val needsPerm = !hasCallPhonePermission()
            val msg = if (needsPerm) {
                "Opened Phone dialer with $sanitized. Grant CALL_PHONE inside T.A.R.M.S. → AI Command Control for direct calling."
            } else {
                "Opened Phone dialer with $sanitized (direct call was blocked by Android)."
            }
            mutableState.value = mutableState.value.copy(
                lastDialedNumber = sanitized,
                lastStatus = msg,
                lastError = null,
            )
            CallOutcome(
                type = if (needsPerm) CallOutcomeType.DIALER_OPENED_NEEDS_PERMISSION else CallOutcomeType.DIALER_OPENED,
                message = msg,
                phoneNumber = sanitized,
                missingPermission = if (needsPerm) Manifest.permission.CALL_PHONE else null,
            )
        } else {
            failOutcome(
                type = CallOutcomeType.FAILED,
                message = "No Phone app is available on this device to call $sanitized.",
            )
        }
    }

    fun openDialer(rawNumber: String = ""): CallOutcome {
        val trimmed = rawNumber.trim()
        val sanitized = if (trimmed.isEmpty()) {
            ""
        } else {
            sanitizePhoneNumber(trimmed)
                ?: return failOutcome(
                    type = CallOutcomeType.INVALID_NUMBER,
                    message = "Invalid phone number '$rawNumber'.",
                )
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (runCatching { context.startActivity(intent) }.isSuccess) {
            val msg = if (sanitized.isBlank()) "Opened Phone dialer." else "Opened Phone dialer with $sanitized."
            mutableState.value = mutableState.value.copy(
                lastDialedNumber = sanitized.ifBlank { mutableState.value.lastDialedNumber },
                lastStatus = msg,
                lastError = null,
            )
            CallOutcome(
                type = CallOutcomeType.DIALER_OPENED,
                message = msg,
                phoneNumber = sanitized.ifBlank { null },
            )
        } else {
            failOutcome(
                type = CallOutcomeType.FAILED,
                message = "No Phone dialer app is installed on this device.",
            )
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun endActiveCall(): CallOutcome {
        refreshPermissions()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return failOutcome(
                type = CallOutcomeType.UNSUPPORTED,
                message = "Ending calls programmatically requires Android 9 (API 28) or higher.",
            )
        }
        if (!hasAnswerPhoneCallsPermission()) {
            val msg = "End Call permission (ANSWER_PHONE_CALLS) is required. Open T.A.R.M.S. → AI Command Control and tap Grant End Call."
            mutableState.value = mutableState.value.copy(
                lastStatus = msg,
                lastError = "Missing ANSWER_PHONE_CALLS permission.",
            )
            return CallOutcome(
                type = CallOutcomeType.PERMISSION_REQUIRED,
                message = msg,
                missingPermission = Manifest.permission.ANSWER_PHONE_CALLS,
            )
        }
        val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            ?: return failOutcome(
                type = CallOutcomeType.UNSUPPORTED,
                message = "TelecomManager is unavailable on this device.",
            )
        return try {
            val ended = telecomManager.endCall()
            if (ended) {
                val msg = "Active call ended."
                mutableState.value = mutableState.value.copy(lastStatus = msg, lastError = null)
                CallOutcome(type = CallOutcomeType.CALL_ENDED, message = msg)
            } else {
                val msg = "No active or ringing call found to end."
                mutableState.value = mutableState.value.copy(lastStatus = msg, lastError = null)
                CallOutcome(type = CallOutcomeType.NO_ACTIVE_CALL, message = msg)
            }
        } catch (e: SecurityException) {
            failOutcome(
                type = CallOutcomeType.PERMISSION_REQUIRED,
                message = e.message ?: "Android denied ending the call (check ANSWER_PHONE_CALLS permission).",
                missingPermission = Manifest.permission.ANSWER_PHONE_CALLS,
            )
        } catch (e: Exception) {
            failOutcome(
                type = CallOutcomeType.FAILED,
                message = e.message ?: "Unable to end call.",
            )
        }
    }

    suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        val outcome = when (command.actionId) {
            ACTION_MAKE_PHONE_CALL -> placeCall(command.parameters["phone_number"].orEmpty())
            ACTION_END_PHONE_CALL -> endActiveCall()
            else -> CallOutcome(CallOutcomeType.UNSUPPORTED, "Unsupported call action '${command.actionId}'.")
        }
        val status = when (outcome.type) {
            CallOutcomeType.DIRECT_CALL_STARTED,
            CallOutcomeType.DIALER_OPENED,
            CallOutcomeType.CALL_ENDED,
            CallOutcomeType.NO_ACTIVE_CALL,
            -> ActionExecutionStatus.SUCCESS
            CallOutcomeType.DIALER_OPENED_NEEDS_PERMISSION,
            CallOutcomeType.PERMISSION_REQUIRED,
            -> ActionExecutionStatus.NEEDS_USER_ACTION
            CallOutcomeType.UNSUPPORTED,
            CallOutcomeType.INVALID_NUMBER,
            -> ActionExecutionStatus.UNSUPPORTED
            CallOutcomeType.FAILED -> ActionExecutionStatus.FAILED
        }
        return ActionExecutionResult(
            commandId = commandId,
            actionId = command.actionId,
            status = status,
            summary = outcome.message,
            errorCode = outcome.type.name,
            userActionHint = if (outcome.missingPermission != null) {
                "Grant ${outcome.missingPermission.substringAfterLast('.')} inside T.A.R.M.S. → AI Command Control."
            } else {
                ""
            },
            executedAtEpochMs = now,
        )
    }

    private fun failOutcome(
        type: CallOutcomeType,
        message: String,
        missingPermission: String? = null,
    ): CallOutcome {
        mutableState.value = mutableState.value.copy(
            lastStatus = message,
            lastError = message,
        )
        return CallOutcome(
            type = type,
            message = message,
            missingPermission = missingPermission,
        )
    }

    companion object {
        val STRICT_PHONE_REGEX = Regex("""^\+?[0-9]{3,15}$""")
        val BARE_TELEGRAM_PHONE_REGEX = Regex("""^\+?[0-9]{7,15}$""")
        private val VISUAL_SEPARATORS_REGEX = Regex("""[\s\-().]+""")

        /**
         * Strips benign formatting characters (`space`, `-`, `(`, `)`, `.`) and validates
         * a safe dialable number. Rejects letters and USSD/MMI symbols (`*`, `#`).
         */
        fun sanitizePhoneNumber(raw: String): String? {
            val cleaned = raw.trim().replace(VISUAL_SEPARATORS_REGEX, "")
            if (cleaned.isEmpty()) return null
            if ('*' in cleaned || '#' in cleaned) return null
            return if (STRICT_PHONE_REGEX.matches(cleaned)) cleaned else null
        }

        /**
         * Converts Bangla digits (`০-৯`) to ASCII digits (`0-9`) and checks whether the entire
         * trimmed message is a bare dialable phone number (7–15 digits, optional leading `+`).
         */
        fun extractBarePhoneNumber(raw: String): String? {
            val ascii = normalizeBanglaDigits(raw.trim())
            val cleaned = ascii.replace(VISUAL_SEPARATORS_REGEX, "")
            if ('*' in cleaned || '#' in cleaned) return null
            return if (BARE_TELEGRAM_PHONE_REGEX.matches(cleaned)) cleaned else null
        }

        fun normalizeBanglaDigits(input: String): String = buildString(input.length) {
            for (ch in input) {
                append(
                    when (ch) {
                        '০' -> '0'
                        '১' -> '1'
                        '২' -> '2'
                        '৩' -> '3'
                        '৪' -> '4'
                        '৫' -> '5'
                        '৬' -> '6'
                        '৭' -> '7'
                        '৮' -> '8'
                        '৯' -> '9'
                        else -> ch
                    },
                )
            }
        }
    }
}
