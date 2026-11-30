package com.tarms.app.security.biometric

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

sealed interface BiometricAvailability {
    data object Available : BiometricAvailability
    data class Unavailable(val reason: String) : BiometricAvailability
}

sealed interface BiometricOutcome {
    data object Authenticated : BiometricOutcome
    data object Cancelled : BiometricOutcome
    data class Error(val errorCode: Int, val message: String) : BiometricOutcome
    data class Unavailable(val reason: String) : BiometricOutcome
}

@Singleton
class BiometricGateHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val authenticators =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun checkAvailability(): BiometricAvailability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.Available
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                BiometricAvailability.Unavailable("No biometric hardware present on this device.")
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                BiometricAvailability.Unavailable("Biometric hardware is currently unavailable.")
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                BiometricAvailability.Unavailable("No biometric or device PIN/pattern credential enrolled.")
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
                BiometricAvailability.Unavailable("Biometric security update required.")
            else -> BiometricAvailability.Unavailable("Biometric authentication is not supported.")
        }
    }

    suspend fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        description: String = "T.A.R.M.S. requires owner verification before executing this sensitive action.",
    ): BiometricOutcome {
        val availability = checkAvailability()
        if (availability is BiometricAvailability.Unavailable) {
            return BiometricOutcome.Unavailable(availability.reason)
        }

        return suspendCancellableCoroutine { cont ->
            val executor = ContextCompat.getMainExecutor(activity)
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    if (cont.isActive) cont.resume(BiometricOutcome.Authenticated)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (!cont.isActive) return
                    if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        cont.resume(BiometricOutcome.Cancelled)
                    } else {
                        cont.resume(BiometricOutcome.Error(errorCode, errString.toString()))
                    }
                }

                override fun onAuthenticationFailed() {
                    // BiometricPrompt handles retries internally until terminal error or cancel.
                }
            }

            val prompt = BiometricPrompt(activity, executor, callback)
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDescription(description)
                .setAllowedAuthenticators(authenticators)
                .setConfirmationRequired(true)
                .build()

            prompt.authenticate(promptInfo)
            cont.invokeOnCancellation {
                runCatching { prompt.cancelAuthentication() }
            }
        }
    }
}
