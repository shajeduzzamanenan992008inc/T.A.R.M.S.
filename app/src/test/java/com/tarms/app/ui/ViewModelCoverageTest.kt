package com.tarms.app.ui

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.ConnectionState
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceRegistrationSummary
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConnectionRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.GeneratePairingCodeUseCase
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import com.tarms.app.domain.usecase.VerifyPairingSessionUseCase
import com.tarms.app.presentation.animation.TARMSAnimationEngine
import com.tarms.app.presentation.screens.connection.ConnectionViewModel
import com.tarms.app.presentation.screens.pairing.PairingViewModel
import com.tarms.app.presentation.screens.splash.SplashDestination
import com.tarms.app.presentation.screens.splash.SplashViewModel
import com.tarms.app.security.consent.ConsentPolicy
import com.tarms.app.security.identity.DeviceIdentity
import com.tarms.app.security.identity.DeviceIdentityManager
import com.tarms.app.security.pairing.PairingCodeGenerator
import com.tarms.app.security.validation.SecurityValidator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelCoverageTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ConnectionViewModel validates HTTPS URL saving, rejects insecure input, and checks health`() = runTest(testDispatcher) {
        val validator = SecurityValidator()
        val settingsFlow = MutableStateFlow(AppSettings())
        val connFlow = MutableStateFlow(
            ConnectionStatusSnapshot(
                backendBaseUrl = "",
                networkTransport = NetworkTransport.WIFI,
                connectionState = ConnectionState.NotConfigured,
            ),
        )
        val settingsRepo = object : SettingsRepository {
            override val settings: Flow<AppSettings> = settingsFlow
            override suspend fun setThemePreference(preference: ThemePreference) {}
            override suspend fun setSessionTimeoutMinutes(minutes: Int) {}
            override suspend fun setTelemetryOptIn(enabled: Boolean) {}
            override suspend fun setOnboardingCompleted(completed: Boolean) {}
            override suspend fun setBackendEndpointUrl(url: String): AppResult<String> {
                val trimmed = url.trim().trimEnd('/')
                return when (val v = validator.validateHttpsEndpoint(trimmed)) {
                    is com.tarms.app.security.validation.ValidationResult.Valid -> {
                        settingsFlow.value = settingsFlow.value.copy(backendEndpointUrl = trimmed)
                        connFlow.value = connFlow.value.copy(backendBaseUrl = trimmed)
                        AppResult.Success(trimmed)
                    }
                    is com.tarms.app.security.validation.ValidationResult.Invalid -> AppResult.Failure(v.code, v.reason)
                }
            }
        }
        val connRepo = object : ConnectionRepository {
            override val connectionSnapshot: Flow<ConnectionStatusSnapshot> = connFlow
            override suspend fun checkHealth(): AppResult<ConnectionStatusSnapshot> {
                val ok = connFlow.value.copy(
                    connectionState = ConnectionState.Connected("api.tarms.example", 24L, 1_000L),
                    lastCheckedEpochMs = 1_000L,
                )
                connFlow.value = ok
                return AppResult.Success(ok)
            }
        }
        val tgRepo = object : TelegramConnectionRepository {
            override val connectionState: Flow<TelegramConnectionStatus> =
                MutableStateFlow(TelegramConnectionStatus.Disconnected())
            override suspend fun initializeFromStorage() = TelegramConnectionStatus.Disconnected()
            override suspend fun connect(rawBotToken: String, rawChatId: String) = AppResult.Failure("NA", "NA")
            override suspend fun verifyActiveConnection() = AppResult.Failure("NA", "NA")
            override suspend fun disconnect(reason: String) {}
        }

        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ConnectionViewModel(connRepo, settingsRepo, tgRepo) as T
        }
        val vm = ViewModelProvider(store, factory)[ConnectionViewModel::class.java]
        val job = backgroundScope.launch { vm.uiState.collect() }
        try {
            runCurrent()

            // Cleartext HTTP rejected
            vm.onEndpointChanged("http://insecure.example.com")
            vm.saveEndpoint()
            runCurrent()
            assertTrue(vm.uiState.value.isErrorFeedback)

            // Valid HTTPS saved + health checked
            vm.onEndpointChanged("https://api.tarms.example/")
            vm.saveEndpoint()
            runCurrent()
            assertFalse(vm.uiState.value.isErrorFeedback)
            assertEquals("https://api.tarms.example", vm.uiState.value.endpointInput)

            vm.checkHealth()
            runCurrent()
            assertFalse(vm.uiState.value.isErrorFeedback)
            assertTrue(vm.uiState.value.snapshot.connectionState is ConnectionState.Connected)
        } finally {
            job.cancel()
            store.clear()
            runCurrent()
        }
    }

    @Test
    fun `PairingViewModel coordinates registration, code generation, verification, and unpair rotation`() = runTest(testDispatcher) {
        val now = 10_000_000L
        val clock = object : TimeProvider {
            override fun nowEpochMs(): Long = now
        }
        val pairingFlow = MutableStateFlow<PairingState>(PairingState.Unpaired)
        val regFlow = MutableStateFlow(DeviceRegistrationSummary())
        val consentFlow = MutableStateFlow(ConsentRecord(isAccepted = true, acceptedAtEpochMs = now))
        val settingsFlow = MutableStateFlow(AppSettings(backendEndpointUrl = "https://api.tarms.example"))

        var keySeq = 1
        val identityManager = object : DeviceIdentityManager {
            override fun getOrCreateDeviceIdentity() = DeviceIdentity(
                deviceId = "dev_identity_$keySeq",
                publicKeyBase64 = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEtest",
                publicKeyFingerprint = "AA:BB:CC:0$keySeq",
            )
            override fun hasDeviceIdentity() = true
            override fun signPayload(payload: ByteArray) = "sig"
            override fun verifySignature(payload: ByteArray, signatureBase64: String, publicKeyBase64: String) = true
            override fun resetIdentity() { keySeq++ }
        }
        val pairingRepo = object : PairingRepository {
            override val pairingState: Flow<PairingState> = pairingFlow
            override val remoteSessionState: Flow<RemoteSessionState> = MutableStateFlow(RemoteSessionState())
            override val deviceRegistration: Flow<DeviceRegistrationSummary> = regFlow
            override suspend fun ensureDeviceRegistered(): AppResult<DeviceRegistrationSummary> {
                val id = identityManager.getOrCreateDeviceIdentity()
                val sum = DeviceRegistrationSummary(id.deviceId, id.publicKeyFingerprint, true, now)
                regFlow.value = sum
                return AppResult.Success(sum)
            }
            override suspend fun initiatePairingOnBackend(pairingCode: PairingCode) = AppResult.Success(Unit)
            override suspend fun savePairingState(state: PairingState) { pairingFlow.value = state }
            override suspend fun verifyWithBackend(code: String, operatorHint: String): AppResult<PairingState.Paired> {
                val paired = PairingState.Paired(
                    sessionId = "sess_vm_pair",
                    operatorLabel = operatorHint.ifBlank { "Operator" },
                    pairedAtEpochMs = now,
                    expiresAtEpochMs = now + 600_000L,
                    grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
                    deviceId = identityManager.getOrCreateDeviceIdentity().deviceId,
                    keyFingerprint = identityManager.getOrCreateDeviceIdentity().publicKeyFingerprint,
                )
                pairingFlow.value = paired
                return AppResult.Success(paired)
            }
            override suspend fun refreshAuthorizationStatus() = AppResult.Success(pairingFlow.value)
            override suspend fun revokePairing(reason: String) {
                pairingFlow.value = PairingState.Revoked(now, reason)
            }
            override suspend fun unpairDevice(reason: String) {
                identityManager.resetIdentity()
                regFlow.value = DeviceRegistrationSummary()
                pairingFlow.value = PairingState.Unpaired
            }
            override suspend fun startSupportSession(scopes: Set<ManagedScope>) = AppResult.Failure("NA", "NA")
            override suspend fun stopSupportSession(reason: String) {}
        }
        val consentRepo = object : ConsentRepository {
            override val consentRecord: Flow<ConsentRecord> = consentFlow
            override suspend fun acceptConsent(allowDiagnostics: Boolean, allowSessionNotifications: Boolean) {}
            override suspend fun updateDiagnosticsOptIn(enabled: Boolean) {}
            override suspend fun updateSessionNotificationsOptIn(enabled: Boolean) {}
            override suspend fun revokeAllConsent() {}
        }
        val settingsRepo = object : SettingsRepository {
            override val settings: Flow<AppSettings> = settingsFlow
            override suspend fun setThemePreference(preference: ThemePreference) {}
            override suspend fun setSessionTimeoutMinutes(minutes: Int) {}
            override suspend fun setTelemetryOptIn(enabled: Boolean) {}
            override suspend fun setOnboardingCompleted(completed: Boolean) {}
            override suspend fun setBackendEndpointUrl(url: String) = AppResult.Success(url)
        }
        val auditRepo = object : AuditLogRepository {
            override val logs: Flow<List<AuditLogEntry>> = MutableStateFlow(emptyList())
            override suspend fun append(category: AuditCategory, severity: AuditSeverity, title: String, detail: String) {}
            override suspend fun clearNonSecurityLogs() {}
        }
        val codeGen = object : PairingCodeGenerator {
            override fun generate(ttlMs: Long) = PairingCode("MNPQ-2345", now, now + ttlMs, codeId = "cid-vm")
        }

        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PairingViewModel(
                pairingRepository = pairingRepo,
                consentRepository = consentRepo,
                settingsRepository = settingsRepo,
                generatePairingCodeUseCase = GeneratePairingCodeUseCase(consentRepo, pairingRepo, auditRepo, ConsentPolicy(), codeGen, clock),
                verifyPairingSessionUseCase = VerifyPairingSessionUseCase(consentRepo, pairingRepo, auditRepo, ConsentPolicy(), SecurityValidator(), clock),
                revokeSessionUseCase = RevokeSessionUseCase(pairingRepo),
                deviceIdentityManager = identityManager,
                timeProvider = clock,
            ) as T
        }
        val vm = ViewModelProvider(store, factory)[PairingViewModel::class.java]
        val job = backgroundScope.launch { vm.uiState.collect() }
        try {
            runCurrent()

            vm.registerDevice()
            runCurrent()
            assertTrue(vm.uiState.value.deviceRegistration.isRegistered)
            assertEquals("dev_identity_1", vm.uiState.value.localDeviceId)

            vm.generateCode()
            runCurrent()
            assertEquals("MNPQ-2345", vm.uiState.value.codeInput)

            vm.onOperatorHintChanged("Enan")
            vm.verifyPairing()
            runCurrent()
            assertTrue(vm.uiState.value.pairingState is PairingState.Paired)

            vm.requestUnpairConfirmation()
            runCurrent()
            assertTrue(vm.uiState.value.showUnpairDialog)

            vm.confirmUnpairDevice()
            runCurrent()
            assertFalse(vm.uiState.value.showUnpairDialog)
            assertEquals("dev_identity_2", vm.uiState.value.localDeviceId)
            assertEquals(PairingState.Unpaired, vm.uiState.value.pairingState)
        } finally {
            job.cancel()
            store.clear()
            runCurrent()
        }
    }

    @Test
    fun `SplashViewModel separates initialization from 5s cinematic specs and routes promptly at SPLASH_HOLD_MS`() = runTest(testDispatcher) {
        val fastRepo = object : TelegramConnectionRepository {
            override val connectionState: Flow<TelegramConnectionStatus> =
                MutableStateFlow(TelegramConnectionStatus.Disconnected())
            override suspend fun initializeFromStorage(): TelegramConnectionStatus {
                delay(10L)
                return TelegramConnectionStatus.Connected(
                    botId = 100L,
                    botUsername = "tarms_bot",
                    botDisplayName = "TARMS Bot",
                    chatIdMasked = "••99",
                    chatTitle = "Owner",
                    chatType = "private",
                    mode = TelegramConnectionMode.DIRECT_HTTPS,
                    verifiedAtEpochMs = 1_000L,
                )
            }
            override suspend fun connect(rawBotToken: String, rawChatId: String) = AppResult.Failure("NA", "NA")
            override suspend fun verifyActiveConnection() = AppResult.Failure("NA", "NA")
            override suspend fun disconnect(reason: String) {}
        }

        val fastStore = ViewModelStore()
        val fastVm = ViewModelProvider(
            fastStore,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = SplashViewModel(fastRepo) as T
            },
        )[SplashViewModel::class.java]
        try {
            runCurrent()
            assertEquals(SplashDestination.Loading, fastVm.destination.value)

            advanceTimeBy(TARMSAnimationEngine.SPLASH_HOLD_MS - 1L)
            runCurrent()
            assertEquals(SplashDestination.Loading, fastVm.destination.value)

            advanceTimeBy(1L)
            runCurrent()
            assertEquals(SplashDestination.Dashboard, fastVm.destination.value)
        } finally {
            fastStore.clear()
            runCurrent()
        }

        // Slow storage initialization beyond SPLASH_HOLD_MS blocks safely until init completes
        val slowRepo = object : TelegramConnectionRepository {
            override val connectionState: Flow<TelegramConnectionStatus> =
                MutableStateFlow(TelegramConnectionStatus.Disconnected())
            override suspend fun initializeFromStorage(): TelegramConnectionStatus {
                delay(1_400L)
                return TelegramConnectionStatus.Disconnected()
            }
            override suspend fun connect(rawBotToken: String, rawChatId: String) = AppResult.Failure("NA", "NA")
            override suspend fun verifyActiveConnection() = AppResult.Failure("NA", "NA")
            override suspend fun disconnect(reason: String) {}
        }

        val slowStore = ViewModelStore()
        val slowVm = ViewModelProvider(
            slowStore,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = SplashViewModel(slowRepo) as T
            },
        )[SplashViewModel::class.java]
        try {
            advanceTimeBy(TARMSAnimationEngine.SPLASH_HOLD_MS)
            runCurrent()
            assertEquals(SplashDestination.Loading, slowVm.destination.value)

            advanceTimeBy(500L)
            runCurrent()
            assertEquals(SplashDestination.TelegramSetup, slowVm.destination.value)
        } finally {
            slowStore.clear()
            runCurrent()
        }
    }
}
