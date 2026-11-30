package com.tarms.app.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.ConnectTelegramBotUseCase
import com.tarms.app.networking.interceptor.RedactingHttpLogger
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import com.tarms.app.security.vault.KeystoreTelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import com.tarms.app.security.vault.VaultCryptoEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TelegramValidationAndVaultTest {

    private val validator = SecurityValidator()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private class InMemoryAesCryptoEngine : VaultCryptoEngine {
        private var key: SecretKey? = generateKey()

        private fun generateKey(): SecretKey =
            KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

        override fun encrypt(plaintext: ByteArray): ByteArray {
            val activeKey = key ?: generateKey().also { key = it }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, activeKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plaintext)
            return byteArrayOf(iv.size.toByte()) + iv + encrypted
        }

        override fun decrypt(ciphertext: ByteArray): ByteArray? {
            val activeKey = key ?: return null
            if (ciphertext.size < 14) return null
            val ivLen = ciphertext[0].toInt() and 0xFF
            if (ivLen !in 12..16 || ciphertext.size <= 1 + ivLen) return null
            val iv = ciphertext.copyOfRange(1, 1 + ivLen)
            val encrypted = ciphertext.copyOfRange(1 + ivLen, ciphertext.size)
            return try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, activeKey, GCMParameterSpec(128, iv))
                cipher.doFinal(encrypted)
            } catch (_: Exception) {
                null
            }
        }

        override fun hasKey(): Boolean = key != null

        override fun deleteKey() {
            key = null
        }
    }

    private class StubTelegramRepo : TelegramConnectionRepository {
        var connectCalled = false
        override val connectionState: Flow<TelegramConnectionStatus> =
            MutableStateFlow(TelegramConnectionStatus.Disconnected())
        override suspend fun initializeFromStorage() = TelegramConnectionStatus.Disconnected()
        override suspend fun connect(rawBotToken: String, rawChatId: String): AppResult<TelegramConnectionStatus.Connected> {
            connectCalled = true
            return AppResult.Failure("STUB", "Not expected")
        }
        override suspend fun verifyActiveConnection(): AppResult<TelegramConnectionStatus.Connected> =
            AppResult.Failure("STUB", "Not expected")
        override suspend fun disconnect(reason: String) = Unit
    }

    @Test
    fun `validateTelegramBotToken and validateTelegramChatId accept valid formats and reject empty or malformed inputs`() {
        val validToken = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        assertTrue(validator.validateTelegramBotToken(validToken) is ValidationResult.Valid)
        assertTrue(validator.validateTelegramChatId("123456789") is ValidationResult.Valid)
        assertTrue(validator.validateTelegramChatId("-1001234567890") is ValidationResult.Valid)
        assertTrue(validator.validateTelegramChatId("@tarms_ops_channel") is ValidationResult.Valid)

        assertEquals("TOKEN_EMPTY", (validator.validateTelegramBotToken("   ") as ValidationResult.Invalid).code)
        assertEquals("TOKEN_FORMAT_INVALID", (validator.validateTelegramBotToken("invalid-token") as ValidationResult.Invalid).code)
        assertEquals("CHAT_ID_EMPTY", (validator.validateTelegramChatId("") as ValidationResult.Invalid).code)
        assertEquals("CHAT_ID_FORMAT_INVALID", (validator.validateTelegramChatId("abc") as ValidationResult.Invalid).code)
    }

    @Test
    fun `ConnectTelegramBotUseCase blocks empty and invalid inputs before touching network`() = runTest {
        val repo = StubTelegramRepo()
        val useCase = ConnectTelegramBotUseCase(validator, repo)

        val bothEmpty = useCase("", "  ")
        assertTrue(bothEmpty is AppResult.Failure)
        assertEquals("CREDENTIALS_EMPTY", (bothEmpty as AppResult.Failure).code)

        val badToken = useCase("not-a-bot-token", "123456789")
        assertTrue(badToken is AppResult.Failure)
        assertEquals("TOKEN_FORMAT_INVALID", (badToken as AppResult.Failure).code)

        val badChat = useCase("7123456789:AAFakeBotTokenExample_9876543210abcd", "bad_chat")
        assertTrue(badChat is AppResult.Failure)
        assertEquals("CHAT_ID_FORMAT_INVALID", (badChat as AppResult.Failure).code)

        assertFalse(repo.connectCalled)
    }

    @Test
    fun `redactSecrets and RedactingHttpLogger never expose raw Telegram bot tokens`() {
        val secretToken = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        val rawUrlLog = "--> GET https://api.telegram.org/bot$secretToken/getMe"
        val rawException = "Unexpected error calling /bot$secretToken/sendChatAction with $secretToken"

        val captured = mutableListOf<String>()
        val logger = RedactingHttpLogger(validator) { captured += it }
        logger.log(rawUrlLog)

        assertEquals(1, captured.size)
        assertFalse(captured.single().contains(secretToken))
        assertTrue(captured.single().contains("/bot[REDACTED]"))

        val redactedEx = validator.redactSecrets(rawException)
        assertFalse(redactedEx.contains(secretToken))
        assertTrue(redactedEx.contains("/bot[REDACTED]"))
        assertTrue(redactedEx.contains("[REDACTED_TOKEN]"))
    }

    @Test
    fun `vault encrypts credentials on disk, persists across reload, clears cleanly, and fails closed when key missing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val crypto = InMemoryAesCryptoEngine()
        val vault = KeystoreTelegramCredentialVault(context, crypto, json)

        val secretToken = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        val secretChatId = "-1009988776655"

        vault.save(TelegramCredentials(botToken = secretToken, chatId = secretChatId))
        val vaultFile = File(context.filesDir, "tarms_telegram_vault.bin")
        assertTrue(vaultFile.exists())

        // Disk ciphertext must NOT contain plaintext token or chat ID
        val rawDiskBytes = vaultFile.readBytes().toString(Charsets.UTF_8)
        assertFalse(rawDiskBytes.contains(secretToken))
        assertFalse(rawDiskBytes.contains(secretChatId))

        // Reload with same crypto engine succeeds
        val reloadedVault = KeystoreTelegramCredentialVault(context, crypto, json)
        val loaded = reloadedVault.load()
        assertNotNull(loaded)
        assertEquals(secretToken, loaded?.botToken)
        assertEquals(secretChatId, loaded?.chatId)

        // Simulating reinstall / missing Keystore key fails closed
        crypto.deleteKey()
        assertNull(reloadedVault.load())

        // Clear wipes encrypted file cleanly
        vault.save(TelegramCredentials(botToken = secretToken, chatId = secretChatId))
        assertTrue(vaultFile.exists())
        assertFalse(File(context.filesDir, "tarms_telegram_vault.bin.tmp").exists())
        vault.clear()
        assertFalse(vaultFile.exists())
        assertFalse(crypto.hasKey())
        assertNull(vault.load())
    }

    @Test
    fun `corrupted vault file fails closed and clear succeeds even if key deletion throws`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val flakyCrypto = object : VaultCryptoEngine {
            private val delegate = InMemoryAesCryptoEngine()
            var throwOnDelete = false
            override fun encrypt(plaintext: ByteArray) = delegate.encrypt(plaintext)
            override fun decrypt(ciphertext: ByteArray) = delegate.decrypt(ciphertext)
            override fun hasKey() = delegate.hasKey()
            override fun deleteKey() {
                if (throwOnDelete) error("Simulated Keystore delete failure")
                delegate.deleteKey()
            }
        }
        val vault = KeystoreTelegramCredentialVault(context, flakyCrypto, json)
        val vaultFile = File(context.filesDir, "tarms_telegram_vault.bin")

        // Valid save then overwrite ciphertext with corrupted bytes
        vault.save(TelegramCredentials(botToken = "7123456789:AAFakeBotTokenExample_9876543210abcd", chatId = "987654321"))
        vaultFile.writeBytes("corrupted-ciphertext-payload".toByteArray())
        assertNull(vault.load())

        // Partial deletion failure on Keystore key must not stop file deletion
        flakyCrypto.throwOnDelete = true
        vault.clear()
        assertFalse(vaultFile.exists())
    }
}
