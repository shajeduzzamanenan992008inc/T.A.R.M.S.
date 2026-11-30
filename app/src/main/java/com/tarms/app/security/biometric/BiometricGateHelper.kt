package com.tarms.app.security.biometric

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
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

    private val keyAlias = "TARMS_BIOMETRIC_GATE_KEY"
    private val keyStoreProvider = "AndroidKeyStore"
    private val transformation =
        "${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_CBC}/${KeyProperties.ENCRYPTION_PADDING_PKCS7}"

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(keyStoreProvider).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, keyStoreProvider)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun getCipherForAuthentication(): Cipher {
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        return cipher
    }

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
                    if (!cont.isActive) return
                    val cipher = result.cryptoObject?.cipher
                    if (cipher == null) {
                        cont.resume(
                            BiometricOutcome.Error(
                                BiometricPrompt.ERROR_UNABLE_TO_PROCESS,
                                "Authentication succeeded without required cryptographic proof.",
                            ),
                        )
                        return
                    }

                    val cryptoResult = runCatching {
                        cipher.doFinal("TARMS_AUTH_PROOF".toByteArray(Charsets.UTF_8))
                    }
                    if (cryptoResult.isSuccess) {
                        cont.resume(BiometricOutcome.Authenticated)
                    } else {
                        cont.resume(
                            BiometricOutcome.Error(
                                BiometricPrompt.ERROR_UNABLE_TO_PROCESS,
                                "Cryptographic verification failed after authentication.",
                            ),
                        )
                    }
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

            val cipher = runCatching { getCipherForAuthentication() }.getOrElse { error ->
                if (cont.isActive) {
                    cont.resume(
                        BiometricOutcome.Error(
                            BiometricPrompt.ERROR_UNABLE_TO_PROCESS,
                            "Unable to initialize biometric cryptography: ${error.message ?: "Unknown error"}",
                        ),
                    )
                }
                return@suspendCancellableCoroutine
            }

            prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
            cont.invokeOnCancellation {
                runCatching { prompt.cancelAuthentication() }
            }
        }
    }
}
