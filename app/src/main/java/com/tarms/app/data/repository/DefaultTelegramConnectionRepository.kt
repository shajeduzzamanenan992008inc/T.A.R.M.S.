package com.tarms.app.data.repository

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.networking.TelegramVerificationService
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultTelegramConnectionRepository @Inject constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val credentialVault: TelegramCredentialVault,
    private val verificationService: TelegramVerificationService,
    private val auditLogRepository: AuditLogRepository,
    private val validator: SecurityValidator,
    private val timeProvider: TimeProvider,
    private val okHttpClient: OkHttpClient,
) : TelegramConnectionRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateFlow = MutableStateFlow<TelegramConnectionStatus>(
        TelegramConnectionStatus.Disconnected(),
    )
    private val connectInFlight = AtomicBoolean(false)
    private val operationEpoch = AtomicLong(0L)
    private val persistenceMutex = Mutex()
    private val disconnectMutex = Mutex()

    @Volatile
    private var activeOperationJob: Job? = null

    override val connectionState: Flow<TelegramConnectionStatus> = stateFlow.asStateFlow()

    override suspend fun initializeFromStorage(): TelegramConnectionStatus = persistenceMutex.withLock {
        val metadata = prefs.telegramMetadataFlow.first()
        val credentials = credentialVault.load()

        if (!metadata.isConnected) {
            if (credentials != null || credentialVault.hasCredentials()) {
                credentialVault.clear()
            }
            val status = TelegramConnectionStatus.Disconnected("No Telegram bot connected.")
            stateFlow.value = status
            return@withLock status
        }

        if (credentials == null) {
            // Reinstall, backup mismatch, or corrupted/missing vault key -> fail closed & clear stale metadata.
            credentialVault.clear()
            prefs.clearTelegramMetadata()
            val status = TelegramConnectionStatus.Disconnected("Fresh setup required.")
            stateFlow.value = status
            return@withLock status
        }

        val modeMismatch = when (metadata.mode) {
            TelegramConnectionMode.DIRECT_HTTPS -> credentials.botToken.isBlank()
            TelegramConnectionMode.BACKEND_PROXY -> credentials.backendProxyToken.isBlank()
        }
        if (modeMismatch) {
            // Inconsistent stored credential for the recorded mode -> fail closed.
            credentialVault.clear()
            prefs.clearTelegramMetadata()
            val status = TelegramConnectionStatus.Disconnected("Credential storage inconsistent. Fresh setup required.")
            stateFlow.value = status
            return@withLock status
        }

        val connected = metadata.toConnectedStatus()
        stateFlow.value = connected
        connected
    }

    override suspend fun connect(
        rawBotToken: String,
        rawChatId: String,
    ): AppResult<TelegramConnectionStatus.Connected> {
        return executeVerificationOperation(
            overrideMode = null,
            rawBotToken = rawBotToken,
            rawChatId = rawChatId,
            existingProxyToken = "",
            expectedEpoch = operationEpoch.get(),
        )
    }

    override suspend fun verifyActiveConnection(): AppResult<TelegramConnectionStatus.Connected> {
        val (epochSnapshot, meta, creds) = persistenceMutex.withLock {
            Triple(operationEpoch.get(), prefs.telegramMetadataFlow.first(), credentialVault.load())
        }
        if (!meta.isConnected || creds == null) {
            persistenceMutex.withLock {
                credentialVault.clear()
                prefs.clearTelegramMetadata()
            }
            val status = TelegramConnectionStatus.Disconnected("Stored Telegram credentials are missing or cleared.")
            stateFlow.value = status
            return AppResult.Failure("CREDENTIALS_MISSING", status.reason)
        }

        return when (meta.mode) {
            TelegramConnectionMode.BACKEND_PROXY -> {
                if (creds.backendProxyToken.isBlank()) {
                    persistenceMutex.withLock {
                        credentialVault.clear()
                        prefs.clearTelegramMetadata()
                    }
                    val status = TelegramConnectionStatus.Disconnected("Backend connection token is missing.")
                    stateFlow.value = status
                    return AppResult.Failure("CREDENTIALS_MISSING", status.reason)
                }
                executeVerificationOperation(
                    overrideMode = TelegramConnectionMode.BACKEND_PROXY,
                    rawBotToken = "",
                    rawChatId = creds.chatId,
                    existingProxyToken = creds.backendProxyToken,
                    expectedEpoch = epochSnapshot,
                )
            }
            TelegramConnectionMode.DIRECT_HTTPS -> {
                if (creds.botToken.isBlank()) {
                    persistenceMutex.withLock {
                        credentialVault.clear()
                        prefs.clearTelegramMetadata()
                    }
                    val status = TelegramConnectionStatus.Disconnected("Stored Telegram Bot Token is missing.")
                    stateFlow.value = status
                    return AppResult.Failure("CREDENTIALS_MISSING", status.reason)
                }
                executeVerificationOperation(
                    overrideMode = TelegramConnectionMode.DIRECT_HTTPS,
                    rawBotToken = creds.botToken,
                    rawChatId = creds.chatId,
                    existingProxyToken = "",
                    expectedEpoch = epochSnapshot,
                )
            }
        }
    }

    private suspend fun executeVerificationOperation(
        overrideMode: TelegramConnectionMode?,
        rawBotToken: String,
        rawChatId: String,
        existingProxyToken: String,
        expectedEpoch: Long,
    ): AppResult<TelegramConnectionStatus.Connected> {
        if (!connectInFlight.compareAndSet(false, true)) {
            return AppResult.Failure(
                code = "CONNECTION_IN_PROGRESS",
                message = "A Telegram connection verification request is already in progress.",
            )
        }

        if (operationEpoch.get() != expectedEpoch) {
            connectInFlight.set(false)
            return AppResult.Failure("CANCELLED", "Telegram connection was superseded by disconnect.")
        }

        val deferred = CompletableDeferred<AppResult<TelegramConnectionStatus.Connected>>()
        val job = repoScope.launch(start = CoroutineStart.LAZY) {
            try {
                if (operationEpoch.get() != expectedEpoch) {
                    deferred.complete(AppResult.Failure("CANCELLED", "Telegram connection was superseded by disconnect."))
                    return@launch
                }
                stateFlow.value = TelegramConnectionStatus.Connecting
                val token = rawBotToken.trim()
                val chatId = rawChatId.trim()
                val backendUrl = prefs.settingsFlow.first().backendEndpointUrl

                val verificationResult = when (overrideMode) {
                    TelegramConnectionMode.DIRECT_HTTPS ->
                        verificationService.verifyDirectHttpsConnection(token, chatId)
                    TelegramConnectionMode.BACKEND_PROXY ->
                        verificationService.verifyBackendConnection(backendUrl, existingProxyToken, chatId)
                    null ->
                        verificationService.verifyAndTestConnection(token, chatId, backendUrl)
                }

                when (verificationResult) {
                    is AppResult.Success -> {
                        val verified = verificationResult.data
                        val now = timeProvider.nowEpochMs()
                        val maskedChat = validator.maskChatId(chatId)
                        val vaultPayload = if (verified.mode == TelegramConnectionMode.BACKEND_PROXY) {
                            TelegramCredentials(
                                botToken = "",
                                chatId = chatId,
                                backendProxyToken = verified.backendProxyToken,
                            )
                        } else {
                            TelegramCredentials(
                                botToken = token,
                                chatId = chatId,
                            )
                        }
                        val metadata = TelegramConnectionMetadata(
                            isConnected = true,
                            botId = verified.botId,
                            botUsername = verified.botUsername,
                            botDisplayName = verified.botDisplayName,
                            chatIdMasked = maskedChat,
                            chatTitle = verified.chatTitle,
                            chatType = verified.chatType,
                            mode = verified.mode,
                            verifiedAtEpochMs = now,
                        )

                        val persisted = persistenceMutex.withLock {
                            if (!currentCoroutineContext().isActive || operationEpoch.get() != expectedEpoch) {
                                return@withLock false
                            }
                            try {
                                credentialVault.save(vaultPayload)
                                prefs.saveTelegramMetadata(metadata)
                                true
                            } catch (persistError: Exception) {
                                // Roll back partial persistence so vault and DataStore never diverge.
                                try {
                                    credentialVault.clear()
                                } catch (_: Exception) {
                                }
                                try {
                                    prefs.clearTelegramMetadata()
                                } catch (_: Exception) {
                                }
                                throw persistError
                            }
                        }

                        if (!persisted) {
                            deferred.complete(
                                AppResult.Failure("CANCELLED", "Telegram connection was superseded by disconnect."),
                            )
                            return@launch
                        }

                        val connected = metadata.toConnectedStatus()
                        stateFlow.value = connected
                        auditLogRepository.append(
                            category = AuditCategory.CONNECTION,
                            severity = AuditSeverity.INFO,
                            title = "Telegram Bot Connected",
                            detail = "Verified @${metadata.botUsername} (${metadata.mode.label}) for chat $maskedChat.",
                        )
                        deferred.complete(AppResult.Success(connected))
                    }
                    is AppResult.Failure -> {
                        if (!currentCoroutineContext().isActive || operationEpoch.get() != expectedEpoch) {
                            deferred.complete(AppResult.Failure("CANCELLED", "Telegram connection cancelled."))
                            return@launch
                        }
                        val safeMessage = validator.redactSecrets(verificationResult.message)
                        val isRevoked = verificationResult.code == "TOKEN_REVOKED_OR_INVALID" ||
                            verificationResult.code == "TOKEN_REVOKED_OR_UNAUTHORIZED"
                        stateFlow.value = TelegramConnectionStatus.Failed(
                            code = verificationResult.code,
                            message = safeMessage,
                            isTokenRevokedOrExpired = isRevoked,
                        )
                        auditLogRepository.append(
                            category = AuditCategory.CONNECTION,
                            severity = AuditSeverity.WARNING,
                            title = "Telegram Connection Failed",
                            detail = "${verificationResult.code}: $safeMessage",
                        )
                        deferred.complete(AppResult.Failure(verificationResult.code, safeMessage, verificationResult.cause))
                    }
                }
            } catch (c: CancellationException) {
                if (operationEpoch.get() == expectedEpoch) {
                    stateFlow.value = TelegramConnectionStatus.Disconnected("Telegram connection cancelled.")
                }
                deferred.complete(AppResult.Failure("CANCELLED", "Telegram connection cancelled."))
                throw c
            } catch (e: Exception) {
                if (operationEpoch.get() == expectedEpoch) {
                    val safeMsg = validator.redactSecrets(e.message ?: "Unexpected connection error.")
                    stateFlow.value = TelegramConnectionStatus.Failed("VERIFICATION_ERROR", safeMsg)
                    deferred.complete(AppResult.Failure("VERIFICATION_ERROR", safeMsg, e))
                } else {
                    deferred.complete(AppResult.Failure("CANCELLED", "Telegram connection cancelled."))
                }
            } finally {
                if (activeOperationJob === coroutineContext[Job]) {
                    activeOperationJob = null
                }
                connectInFlight.set(false)
            }
        }
        activeOperationJob = job
        job.start()
        return deferred.await()
    }

    override suspend fun disconnect(reason: String) {
        // Immediately advance epoch so any in-flight verification cannot commit credentials afterwards.
        operationEpoch.incrementAndGet()
        disconnectMutex.withLock {
            val pendingJob = activeOperationJob
            okHttpClient.dispatcher.cancelAll()
            pendingJob?.cancelAndJoin()
            activeOperationJob = null
            connectInFlight.set(false)

            var hadActiveState = false
            var proxyToken = ""
            var backendUrl = ""

            persistenceMutex.withLock {
                val existingCreds = credentialVault.load()
                val existingMeta = prefs.telegramMetadataFlow.first()
                hadActiveState = existingCreds != null ||
                    existingMeta.isConnected ||
                    stateFlow.value !is TelegramConnectionStatus.Disconnected
                proxyToken = existingCreds?.backendProxyToken.orEmpty()
                backendUrl = prefs.settingsFlow.first().backendEndpointUrl

                credentialVault.clear()
                prefs.clearTelegramMetadata()
            }

            if (proxyToken.isNotBlank()) {
                verificationService.notifyBackendDisconnect(
                    backendBaseUrl = backendUrl,
                    connectionToken = proxyToken,
                    reason = reason,
                )
            }

            stateFlow.value = TelegramConnectionStatus.Disconnected(reason)
            if (hadActiveState) {
                val safeReason = validator.redactSecrets(reason)
                auditLogRepository.append(
                    category = AuditCategory.CONNECTION,
                    severity = AuditSeverity.SECURITY_ALERT,
                    title = "Telegram Bot Disconnected",
                    detail = "$safeReason. Local Keystore credentials and connection state wiped.",
                )
            }
        }
    }

    private fun TelegramConnectionMetadata.toConnectedStatus(): TelegramConnectionStatus.Connected =
        TelegramConnectionStatus.Connected(
            botId = botId,
            botUsername = botUsername,
            botDisplayName = botDisplayName,
            chatIdMasked = chatIdMasked,
            chatTitle = chatTitle,
            chatType = chatType,
            mode = mode,
            verifiedAtEpochMs = verifiedAtEpochMs,
        )
}
