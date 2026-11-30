package com.tarms.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.data.repository.DefaultTelegramConnectionRepository
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.networking.TelegramVerificationService
import com.tarms.app.networking.VerifiedTelegramDetails
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TelegramConnectionRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val validator = SecurityValidator()

    private class FakeVault : TelegramCredentialVault {
        var stored: TelegramCredentials? = null
        var keyPresent: Boolean = true
        var clearCount: Int = 0
        var throwOnSaveAfterWrite: Boolean = false

        override fun save(credentials: TelegramCredentials) {
            keyPresent = true
            stored = credentials
            if (throwOnSaveAfterWrite) {
                throw IllegalStateException("Simulated disk write failure after partial save")
            }
        }

        override fun load(): TelegramCredentials? = if (keyPresent) stored else null

        override fun hasCredentials(): Boolean = load() != null

        override fun clear() {
            clearCount++
            stored = null
            keyPresent = false
        }
    }

    private class FakeVerificationService : TelegramVerificationService {
        var nextResult: AppResult<VerifiedTelegramDetails> = AppResult.Failure("UNSET", "Unset")
        var nextBackendVerifyResult: AppResult<VerifiedTelegramDetails> = AppResult.Failure("UNSET", "Unset")
        var inFlightGate: CompletableDeferred<Unit>? = null
        var disconnectNotifiedCount = 0
        var backendVerifyCalls = 0
        var directVerifyCalls = 0
        var totalVerifyCalls = 0

        override suspend fun verifyAndTestConnection(
            botToken: String,
            chatId: String,
            backendBaseUrl: String,
        ): AppResult<VerifiedTelegramDetails> {
            totalVerifyCalls++
            inFlightGate?.await()
            return nextResult
        }

        override suspend fun verifyDirectHttpsConnection(
            botToken: String,
            chatId: String,
        ): AppResult<VerifiedTelegramDetails> {
            directVerifyCalls++
            totalVerifyCalls++
            inFlightGate?.await()
            return nextResult
        }

        override suspend fun verifyBackendConnection(
            backendBaseUrl: String,
            connectionToken: String,
            chatId: String,
        ): AppResult<VerifiedTelegramDetails> {
            backendVerifyCalls++
            totalVerifyCalls++
            inFlightGate?.await()
            return nextBackendVerifyResult
        }

        override suspend fun notifyBackendDisconnect(
            backendBaseUrl: String,
            connectionToken: String,
            reason: String,
        ) {
            disconnectNotifiedCount++
        }
    }

    private fun createPrefs(fileName: String = "test_prefs.preferences_pb"): Pair<File, TarmsPreferencesDataSource> {
        val file = File(tempFolder.root, fileName)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { file },
        )
        return file to TarmsPreferencesDataSource(dataStore, json)
    }

    private fun fixedTime(ms: Long) = object : TimeProvider {
        override fun nowEpochMs(): Long = ms
    }

    @Test
    fun `failed verification never stores credentials or marks metadata connected`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault()
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(1_000L))
        val verifier = FakeVerificationService().apply {
            nextResult = AppResult.Failure(
                code = "TOKEN_REVOKED_OR_INVALID",
                message = "Bad token 7123456789:AAFakeBotTokenExample_9876543210abcd",
            )
        }
        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(1_000L),
            okHttpClient = OkHttpClient(),
        )

        val result = repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "987654321")
        assertTrue(result is AppResult.Failure)
        assertNull(vault.load())
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)

        val status = repo.connectionState.first()
        assertTrue(status is TelegramConnectionStatus.Failed)
        assertFalse((status as TelegramConnectionStatus.Failed).message.contains("AAFakeBotTokenExample"))
        assertFalse(auditRepo.logs.first().any { it.detail.contains("AAFakeBotTokenExample") })
    }

    @Test
    fun `successful connection persists across simulated app restart without storing plaintext secrets in DataStore`() = runTest {
        val (prefsFile, prefs) = createPrefs()
        val vault = FakeVault()
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(5_000L))
        val secretToken = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        val secretChatId = "987654321"
        val verifier = FakeVerificationService().apply {
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 7123456789L,
                    botUsername = "tarms_ops_bot",
                    botDisplayName = "T.A.R.M.S. Ops",
                    chatTitle = "Owner Ops",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        }

        val repoBeforeRestart = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(5_000L),
            okHttpClient = OkHttpClient(),
        )

        val connectResult = repoBeforeRestart.connect(secretToken, secretChatId)
        assertTrue(connectResult is AppResult.Success)
        assertNotNull(vault.load())
        assertEquals(secretToken, vault.load()?.botToken)
        assertEquals(secretChatId, vault.load()?.chatId)

        // Verify DataStore file never contains raw token or raw chat ID
        val rawPrefsText = prefsFile.readBytes().toString(Charsets.UTF_8)
        assertFalse(rawPrefsText.contains(secretToken))
        assertFalse(rawPrefsText.contains(secretChatId))

        // Simulate app restart with new repository instance reading existing DataStore + Keystore vault
        val repoAfterRestart = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(6_000L),
            okHttpClient = OkHttpClient(),
        )
        val restored = repoAfterRestart.initializeFromStorage()
        assertTrue(restored is TelegramConnectionStatus.Connected)
        val connected = restored as TelegramConnectionStatus.Connected
        assertEquals("tarms_ops_bot", connected.botUsername)
        assertEquals("987••••21", connected.chatIdMasked)
    }

    @Test
    fun `disconnect wipes credentials, resets metadata, and simulated reinstall fails closed`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault()
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(9_000L))
        val verifier = FakeVerificationService().apply {
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 7123456789L,
                    botUsername = "tarms_ops_bot",
                    botDisplayName = "T.A.R.M.S. Ops",
                    chatTitle = "Owner Ops",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        }

        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(9_000L),
            okHttpClient = OkHttpClient(),
        )

        repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "987654321")
        assertTrue(repo.connectionState.first() is TelegramConnectionStatus.Connected)

        // Simulated reinstall: vault key wiped even if metadata had survived
        vault.keyPresent = false
        val afterReinstall = repo.initializeFromStorage()
        assertTrue(afterReinstall is TelegramConnectionStatus.Disconnected)
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)

        // Reconnect, then test full user disconnect
        vault.keyPresent = true
        repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "987654321")
        repo.disconnect("Owner disconnected")
        assertNull(vault.load())
        assertTrue(vault.clearCount >= 1)
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)
        assertTrue(repo.connectionState.first() is TelegramConnectionStatus.Disconnected)
    }

    @Test
    fun `duplicate concurrent connect request is rejected safely`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault()
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(10_000L))
        val gate = CompletableDeferred<Unit>()
        val verifier = FakeVerificationService().apply {
            inFlightGate = gate
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 1L,
                    botUsername = "tarms_bot",
                    botDisplayName = "TARMS",
                    chatTitle = "Ops",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        }
        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(10_000L),
            okHttpClient = OkHttpClient(),
        )

        val first = async { repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "987654321") }
        // Yield until first connect enters verification
        while (repo.connectionState.first() !is TelegramConnectionStatus.Connecting) {
            kotlinx.coroutines.yield()
        }
        val duplicate = repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "987654321")
        assertTrue(duplicate is AppResult.Failure)
        assertEquals("CONNECTION_IN_PROGRESS", (duplicate as AppResult.Failure).code)

        gate.complete(Unit)
        assertTrue(first.await() is AppResult.Success)
    }

    @Test
    fun `disconnect during in-flight verification prevents stale connect from writing credentials`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault()
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(11_000L))
        val gate = CompletableDeferred<Unit>()
        val verifier = FakeVerificationService().apply {
            inFlightGate = gate
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 1L,
                    botUsername = "tarms_race_bot",
                    botDisplayName = "TARMS Race",
                    chatTitle = "Ops",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        }
        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(11_000L),
            okHttpClient = OkHttpClient(),
        )

        val connectDeferred = async { repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "987654321") }
        while (repo.connectionState.first() !is TelegramConnectionStatus.Connecting) {
            kotlinx.coroutines.yield()
        }

        // Disconnect while verification is in flight, then release gate
        val disconnectJob = async { repo.disconnect("Cancelled by disconnect") }
        gate.complete(Unit)
        disconnectJob.await()
        val connectResult = connectDeferred.await()

        assertTrue(connectResult is AppResult.Failure)
        assertNull(vault.load())
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)
        assertTrue(repo.connectionState.first() is TelegramConnectionStatus.Disconnected)
    }

    @Test
    fun `disconnect is idempotent and does not duplicate alert audit logs`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault()
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(12_000L))
        val verifier = FakeVerificationService().apply {
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 2L,
                    botUsername = "tarms_bot",
                    botDisplayName = "TARMS",
                    chatTitle = "Ops",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        }
        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(12_000L),
            okHttpClient = OkHttpClient(),
        )

        repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "987654321")
        repo.disconnect("Owner disconnected")
        val afterFirst = auditRepo.logs.first().count { it.title == "Telegram Bot Disconnected" }
        assertEquals(1, afterFirst)

        // Second disconnect call must remain idempotent
        repo.disconnect("Owner disconnected again")
        val afterSecond = auditRepo.logs.first().count { it.title == "Telegram Bot Disconnected" }
        assertEquals(1, afterSecond)
        assertNull(vault.load())
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)
    }

    @Test
    fun `backend proxy re-verification queries live backend and fails on revoked token`() = runTest {
        val (_, prefs) = createPrefs()
        prefs.setBackendEndpointUrl("https://api.tarms.example")
        val vault = FakeVault()
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(13_000L))
        val verifier = FakeVerificationService().apply {
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 3L,
                    botUsername = "proxy_bot",
                    botDisplayName = "TARMS Proxy",
                    chatTitle = "SecOps",
                    chatType = "group",
                    mode = TelegramConnectionMode.BACKEND_PROXY,
                    backendProxyToken = "proxy-jwt-1",
                ),
            )
            nextBackendVerifyResult = AppResult.Failure(
                code = "TOKEN_REVOKED_OR_UNAUTHORIZED",
                message = "Backend session token expired or revoked.",
            )
        }
        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(13_000L),
            okHttpClient = OkHttpClient(),
        )

        val connected = repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "-1009988776655")
        assertTrue(connected is AppResult.Success)
        assertEquals(TelegramConnectionMode.BACKEND_PROXY, (connected as AppResult.Success).data.mode)

        // Re-verify must hit live backend verification instead of returning cached metadata
        val reverify = repo.verifyActiveConnection()
        assertEquals(1, verifier.backendVerifyCalls)
        assertTrue(reverify is AppResult.Failure)
        val status = repo.connectionState.first()
        assertTrue(status is TelegramConnectionStatus.Failed)
        assertTrue((status as TelegramConnectionStatus.Failed).isTokenRevokedOrExpired)
    }

    @Test
    fun `inconsistent metadata mode vs vault credential fails closed on initializeFromStorage`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault().apply {
            save(TelegramCredentials(botToken = "", chatId = "987654321", backendProxyToken = "proxy-1"))
        }
        prefs.saveTelegramMetadata(
            com.tarms.app.domain.model.TelegramConnectionMetadata(
                isConnected = true,
                botId = 1L,
                botUsername = "mismatch_bot",
                chatIdMasked = "987••••21",
                mode = TelegramConnectionMode.DIRECT_HTTPS, // Mismatch: DIRECT_HTTPS requires botToken!
                verifiedAtEpochMs = 1L,
            ),
        )
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(14_000L))
        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = FakeVerificationService(),
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(14_000L),
            okHttpClient = OkHttpClient(),
        )

        val status = repo.initializeFromStorage()
        assertTrue(status is TelegramConnectionStatus.Disconnected)
        assertNull(vault.load())
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)
    }

    @Test
    fun `partial persistence failure rolls back vault and metadata cleanly`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault().apply { throwOnSaveAfterWrite = true }
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(15_000L))
        val verifier = FakeVerificationService().apply {
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 4L,
                    botUsername = "rollback_bot",
                    botDisplayName = "TARMS Rollback",
                    chatTitle = "Ops",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        }
        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(15_000L),
            okHttpClient = OkHttpClient(),
        )

        val result = repo.connect("7123456789:AAFakeBotTokenExample_9876543210abcd", "987654321")
        assertTrue(result is AppResult.Failure)
        assertEquals("VERIFICATION_ERROR", (result as AppResult.Failure).code)
        assertNull(vault.load())
        assertTrue(vault.clearCount >= 1)
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)
        assertTrue(repo.connectionState.first() is TelegramConnectionStatus.Failed)
    }

    @Test
    fun `saved credentials never expire without an explicit user disconnect`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault()
        val connectTime = 20_000L
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(connectTime))
        val verifier = FakeVerificationService().apply {
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 7123456789L,
                    botUsername = "tarms_permanent_bot",
                    botDisplayName = "T.A.R.M.S. Permanent",
                    chatTitle = "Owner Ops",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        }
        val repo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(connectTime),
            okHttpClient = OkHttpClient(),
        )
        assertTrue(repo.connect(token, "987654321") is AppResult.Success)

        // 400 days later, with no app-side TTL, re-pairing, or background expiry job
        val farFuture = connectTime + 400L * 24L * 60L * 60L * 1000L
        val reopenedRepo = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(farFuture),
            okHttpClient = OkHttpClient(),
        )
        val restored = reopenedRepo.initializeFromStorage()
        assertTrue(restored is TelegramConnectionStatus.Connected)
        assertEquals("tarms_permanent_bot", (restored as TelegramConnectionStatus.Connected).botUsername)
        assertEquals(token, vault.load()?.botToken)
        assertEquals("987654321", vault.load()?.chatId)
        assertTrue(prefs.telegramMetadataFlow.first().isConnected)

        // Only an explicit disconnect removes the saved configuration
        reopenedRepo.disconnect("Owner disconnected")
        assertNull(vault.load())
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)
    }

    @Test
    fun `simulated device reboot restores connection without network verification and offline re-verify keeps credentials`() = runTest {
        val (_, prefs) = createPrefs()
        val vault = FakeVault()
        val token = "7123456789:AAFakeBotTokenExample_9876543210abcd"
        val auditRepo = DefaultAuditLogRepository(prefs, fixedTime(21_000L))
        val verifier = FakeVerificationService().apply {
            nextResult = AppResult.Success(
                VerifiedTelegramDetails(
                    botId = 7123456789L,
                    botUsername = "tarms_reboot_bot",
                    botDisplayName = "T.A.R.M.S. Reboot",
                    chatTitle = "Owner Ops",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                ),
            )
        }
        val beforeReboot = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(21_000L),
            okHttpClient = OkHttpClient(),
        )
        assertTrue(beforeReboot.connect(token, "987654321") is AppResult.Success)
        val verifyCallsBeforeReboot = verifier.totalVerifyCalls
        assertEquals(1, verifyCallsBeforeReboot)

        // Process death + device reboot: fresh repository instance, same Keystore vault and DataStore
        val afterReboot = DefaultTelegramConnectionRepository(
            prefs = prefs,
            credentialVault = vault,
            verificationService = verifier,
            auditLogRepository = auditRepo,
            validator = validator,
            timeProvider = fixedTime(21_500L),
            okHttpClient = OkHttpClient(),
        )
        val restored = afterReboot.initializeFromStorage()
        assertTrue(restored is TelegramConnectionStatus.Connected)
        // Restoring the saved configuration must not trigger any network re-verification
        assertEquals(verifyCallsBeforeReboot, verifier.totalVerifyCalls)

        // Offline re-verification reports a failure but must not delete valid saved credentials
        verifier.nextResult = AppResult.Failure(
            code = "NETWORK_VERIFICATION_FAILED",
            message = "Connection timed out while contacting Telegram verification service.",
        )
        val offline = afterReboot.verifyActiveConnection()
        assertTrue(offline is AppResult.Failure)
        assertEquals("NETWORK_VERIFICATION_FAILED", (offline as AppResult.Failure).code)
        assertTrue(afterReboot.connectionState.first() is TelegramConnectionStatus.Failed)
        assertNotNull(vault.load())
        assertEquals(token, vault.load()?.botToken)
        assertTrue(prefs.telegramMetadataFlow.first().isConnected)

        // Once connectivity returns, the stored configuration re-verifies and shows Connected again
        verifier.nextResult = AppResult.Success(
            VerifiedTelegramDetails(
                botId = 7123456789L,
                botUsername = "tarms_reboot_bot",
                botDisplayName = "T.A.R.M.S. Reboot",
                chatTitle = "Owner Ops",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
            ),
        )
        assertTrue(afterReboot.verifyActiveConnection() is AppResult.Success)
        assertTrue(afterReboot.connectionState.first() is TelegramConnectionStatus.Connected)
    }
}
