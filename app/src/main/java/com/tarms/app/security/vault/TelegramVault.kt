package com.tarms.app.security.vault

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class TelegramCredentials(
    val botToken: String = "",
    val chatId: String = "",
    val backendProxyToken: String = "",
)

interface VaultCryptoEngine {
    fun encrypt(plaintext: ByteArray): ByteArray
    fun decrypt(ciphertext: ByteArray): ByteArray?
    fun hasKey(): Boolean
    fun deleteKey()
}

@Singleton
class AndroidKeyStoreCryptoEngine @Inject constructor() : VaultCryptoEngine {

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun getOrCreateKey(): SecretKey {
        val ks = keyStore()
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return existing.secretKey
        }
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun getExistingKey(): SecretKey? {
        return try {
            val ks = keyStore()
            (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        } catch (_: Exception) {
            null
        }
    }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext)
        return ByteBuffer.allocate(2 + iv.size + encrypted.size)
            .put(FORMAT_VERSION)
            .put(iv.size.toByte())
            .put(iv)
            .put(encrypted)
            .array()
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray? {
        if (ciphertext.size < 4) return null
        val key = getExistingKey() ?: return null
        return try {
            val buffer = ByteBuffer.wrap(ciphertext)
            val version = buffer.get()
            if (version != FORMAT_VERSION) return null
            val ivLength = buffer.get().toInt() and 0xFF
            if (ivLength !in 12..16 || buffer.remaining() <= ivLength) return null
            val iv = ByteArray(ivLength)
            buffer.get(iv)
            val encrypted = ByteArray(buffer.remaining())
            buffer.get(encrypted)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(encrypted)
        } catch (_: Exception) {
            null
        }
    }

    override fun hasKey(): Boolean = getExistingKey() != null

    override fun deleteKey() {
        try {
            val ks = keyStore()
            if (ks.containsAlias(KEY_ALIAS)) {
                ks.deleteEntry(KEY_ALIAS)
            }
        } catch (_: Exception) {
            // Best-effort cleanup; vault file wipe still invalidates stored ciphertext.
        }
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "tarms_telegram_vault_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val FORMAT_VERSION: Byte = 1
        const val GCM_TAG_BITS = 128
    }
}

interface TelegramCredentialVault {
    fun save(credentials: TelegramCredentials)
    fun load(): TelegramCredentials?
    fun hasCredentials(): Boolean
    fun clear()
}

@Singleton
class KeystoreTelegramCredentialVault @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val cryptoEngine: VaultCryptoEngine,
    private val json: Json,
) : TelegramCredentialVault {

    private val lock = Any()
    private val vaultFile: File
        get() = File(context.filesDir, VAULT_FILE_NAME)

    override fun save(credentials: TelegramCredentials) {
        synchronized(lock) {
            val encoded = json.encodeToString(credentials).toByteArray(Charsets.UTF_8)
            var sealed: ByteArray? = null
            val temp = File(context.filesDir, "$VAULT_FILE_NAME.tmp")
            try {
                sealed = cryptoEngine.encrypt(encoded)
                temp.writeBytes(sealed)
                if (!temp.renameTo(vaultFile)) {
                    vaultFile.writeBytes(sealed)
                }
            } finally {
                encoded.fill(0)
                sealed?.fill(0)
                if (temp.exists()) {
                    temp.delete()
                }
            }
        }
    }

    override fun load(): TelegramCredentials? {
        synchronized(lock) {
            val file = vaultFile
            if (!file.exists() || !cryptoEngine.hasKey()) {
                return null
            }
            val ciphertext = try {
                file.readBytes()
            } catch (_: Exception) {
                return null
            }
            val plaintext = try {
                cryptoEngine.decrypt(ciphertext)
            } catch (_: Exception) {
                null
            } ?: return null
            return try {
                val payload = String(plaintext, Charsets.UTF_8)
                val creds = json.decodeFromString<TelegramCredentials>(payload)
                if (creds.chatId.isBlank() || (creds.botToken.isBlank() && creds.backendProxyToken.isBlank())) {
                    null
                } else {
                    creds
                }
            } catch (_: Exception) {
                null
            } finally {
                plaintext.fill(0)
            }
        }
    }

    override fun hasCredentials(): Boolean = load() != null

    override fun clear() {
        synchronized(lock) {
            val file = vaultFile
            if (file.exists()) {
                try {
                    val overwriteSize = file.length().coerceIn(0L, 65_536L).toInt()
                    if (overwriteSize > 0) {
                        file.writeBytes(ByteArray(overwriteSize))
                    }
                } catch (_: Exception) {
                    // Continue directly to file and key deletion if overwrite fails.
                }
                try {
                    file.delete()
                } catch (_: Exception) {
                }
            }
            try {
                val temp = File(context.filesDir, "$VAULT_FILE_NAME.tmp")
                if (temp.exists()) temp.delete()
            } catch (_: Exception) {
            }
            try {
                cryptoEngine.deleteKey()
            } catch (_: Exception) {
            }
        }
    }

    private companion object {
        const val VAULT_FILE_NAME = "tarms_telegram_vault.bin"
    }
}
