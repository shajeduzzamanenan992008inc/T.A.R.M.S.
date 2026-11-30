package com.tarms.app.security.identity

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceIdentity(
    val deviceId: String,
    val publicKeyBase64: String,
    val publicKeyFingerprint: String,
    val algorithm: String = "SHA256withECDSA",
)

interface DeviceIdentityManager {
    fun getOrCreateDeviceIdentity(): DeviceIdentity
    fun hasDeviceIdentity(): Boolean
    fun signPayload(payload: ByteArray): String
    fun verifySignature(payload: ByteArray, signatureBase64: String, publicKeyBase64: String): Boolean
    fun resetIdentity()
}

@Singleton
class AndroidKeyStoreDeviceIdentityManager @Inject constructor() : DeviceIdentityManager {

    private val lock = Any()

    override fun getOrCreateDeviceIdentity(): DeviceIdentity = synchronized(lock) {
        val publicKey = getOrCreateKeyPairPublicKey()
        val encoded = publicKey.encoded
        val digest = MessageDigest.getInstance("SHA-256").digest(encoded)
        val hex = digest.joinToString("") { "%02x".format(it) }
        val fingerprint = digest.take(16).joinToString(":") { "%02X".format(it) }
        DeviceIdentity(
            deviceId = "dev_${hex.take(24)}",
            publicKeyBase64 = Base64.getEncoder().encodeToString(encoded),
            publicKeyFingerprint = fingerprint,
            algorithm = SIGNATURE_ALGORITHM,
        )
    }

    override fun hasDeviceIdentity(): Boolean = synchronized(lock) {
        try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            ks.containsAlias(KEY_ALIAS)
        } catch (_: Exception) {
            false
        }
    }

    override fun signPayload(payload: ByteArray): String = synchronized(lock) {
        getOrCreateKeyPairPublicKey()
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val privateKey = ks.getKey(KEY_ALIAS, null) as? PrivateKey
            ?: error("Device identity private key unavailable in AndroidKeyStore.")
        val signature = Signature.getInstance(SIGNATURE_ALGORITHM)
        signature.initSign(privateKey)
        signature.update(payload)
        Base64.getEncoder().encodeToString(signature.sign())
    }

    override fun verifySignature(
        payload: ByteArray,
        signatureBase64: String,
        publicKeyBase64: String,
    ): Boolean {
        return try {
            val pubBytes = Base64.getDecoder().decode(publicKeyBase64)
            val sigBytes = Base64.getDecoder().decode(signatureBase64)
            val publicKey = KeyFactory.getInstance(KeyProperties.KEY_ALGORITHM_EC)
                .generatePublic(X509EncodedKeySpec(pubBytes))
            val verifier = Signature.getInstance(SIGNATURE_ALGORITHM)
            verifier.initVerify(publicKey)
            verifier.update(payload)
            verifier.verify(sigBytes)
        } catch (_: Exception) {
            false
        }
    }

    override fun resetIdentity() {
        synchronized(lock) {
            try {
                val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
                if (ks.containsAlias(KEY_ALIAS)) {
                    ks.deleteEntry(KEY_ALIAS)
                }
            } catch (_: Exception) {
                // Best-effort cleanup; vault wipe also invalidates device/session bearer tokens.
            }
        }
    }

    private fun getOrCreateKeyPairPublicKey(): PublicKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        ks.getCertificate(KEY_ALIAS)?.publicKey?.let { return it }

        val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .build()
        generator.initialize(spec)
        return generator.generateKeyPair().public
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "tarms_device_identity_v1"
        const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
    }
}
