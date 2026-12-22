package com.tarms.app.presentation.screens.telegramsetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.command.BotIdentityVerificationReport
import com.tarms.app.command.TelegramBotIdentityService
import com.tarms.app.command.TelegramCommandPoller
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.config.AppConfig
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.ConnectTelegramBotUseCase
import com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TelegramSetupUiState(
    val botTokenInput: String = "",
    val chatIdInput: String = "",
    val isTokenVisible: Boolean = false,
    val isConnecting: Boolean = false,
    val isDisconnecting: Boolean = false,
    val connectionStatus: TelegramConnectionStatus = TelegramConnectionStatus.Disconnected(),
    val validationError: String? = null,
    val statusMessage: String? = null,
    val hasConfiguredSecret: Boolean = false,
    val applyOfficialBrandingOnConnect: Boolean = true,
    val isSyncingBranding: Boolean = false,
    val isSendingWelcome: Boolean = false,
    val brandingReport: BotIdentityVerificationReport = BotIdentityVerificationReport(),
)

@HiltViewModel
class TelegramSetupViewModel private constructor(
    telegramConnectionRepository: TelegramConnectionRepository,
    private val connectTelegramBotUseCase: ConnectTelegramBotUseCase,
    private val disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase,
    private val botIdentityService: TelegramBotIdentityService?,
    private val telegramCommandPoller: TelegramCommandPoller?,
    @Suppress("UNUSED_PARAMETER") constructorTag: Byte,
) : ViewModel() {

    @Inject
    constructor(
        telegramConnectionRepository: TelegramConnectionRepository,
        connectTelegramBotUseCase: ConnectTelegramBotUseCase,
        disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase,
        botIdentityService: TelegramBotIdentityService,
        telegramCommandPoller: TelegramCommandPoller,
    ) : this(
        telegramConnectionRepository = telegramConnectionRepository,
        connectTelegramBotUseCase = connectTelegramBotUseCase,
        disconnectTelegramBotUseCase = disconnectTelegramBotUseCase,
        botIdentityService = botIdentityService,
        telegramCommandPoller = telegramCommandPoller,
        constructorTag = 0,
    )

    /**
     * Backwards-compatible 3-arg constructor preserving existing unit/Robolectric tests.
     */
    constructor(
        telegramConnectionRepository: TelegramConnectionRepository,
        connectTelegramBotUseCase: ConnectTelegramBotUseCase,
        disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase,
    ) : this(
        telegramConnectionRepository = telegramConnectionRepository,
        connectTelegramBotUseCase = connectTelegramBotUseCase,
        disconnectTelegramBotUseCase = disconnectTelegramBotUseCase,
        botIdentityService = null,
        telegramCommandPoller = null,
        constructorTag = 0,
    )

    private val formState = MutableStateFlow(FormControls())
    private val defaultReportFlow = MutableStateFlow(BotIdentityVerificationReport())

    val uiState: StateFlow<TelegramSetupUiState> = combine(
        telegramConnectionRepository.connectionState,
        formState,
        botIdentityService?.verificationReport ?: defaultReportFlow,
    ) { connState, form, report ->
        TelegramSetupUiState(
            botTokenInput = form.botToken,
            chatIdInput = form.chatId,
            isTokenVisible = form.isTokenVisible,
            isConnecting = form.isConnecting,
            isDisconnecting = form.isDisconnecting,
            connectionStatus = connState,
            validationError = form.validationError,
            statusMessage = form.statusMessage,
            hasConfiguredSecret = AppConfig.resolveConfiguredTelegramSecret() != null,
            applyOfficialBrandingOnConnect = form.applyOfficialBrandingOnConnect,
            isSyncingBranding = form.isSyncingBranding || report.isSyncInProgress,
            isSendingWelcome = form.isSendingWelcome,
            brandingReport = report,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TelegramSetupUiState(
            hasConfiguredSecret = AppConfig.resolveConfiguredTelegramSecret() != null,
        ),
    )

    fun onBotTokenChanged(value: String) {
        formState.update { it.copy(botToken = value, validationError = null, statusMessage = null) }
    }

    fun onChatIdChanged(value: String) {
        formState.update { it.copy(chatId = value, validationError = null, statusMessage = null) }
    }

    fun toggleTokenVisibility() {
        formState.update { it.copy(isTokenVisible = !it.isTokenVisible) }
    }

    fun setApplyOfficialBrandingOnConnect(enabled: Boolean) {
        formState.update { it.copy(applyOfficialBrandingOnConnect = enabled) }
    }

    fun connectBot(onConnected: () -> Unit) {
        var snapshot: FormControls? = null
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting) {
                current
            } else {
                snapshot = current
                current.copy(
                    isConnecting = true,
                    validationError = null,
                    statusMessage = "Verifying bot token (getMe) and testing chat access…",
                )
            }
        }
        val current = snapshot ?: return

        viewModelScope.launch {
            performConnectFlow(
                botToken = current.botToken,
                chatId = current.chatId,
                applyBrandingApproved = current.applyOfficialBrandingOnConnect,
                onConnected = onConnected,
            )
        }
    }

    fun connectWithSecret(onConnected: () -> Unit) {
        val secretCredentials = AppConfig.resolveConfiguredTelegramSecret()
        if (secretCredentials == null) {
            formState.update {
                it.copy(
                    validationError = "App secrets TELEGRAM_BOT_TOKEN and TELEGRAM_CHAT_ID are not configured. Add them in the AI Studio Secrets panel.",
                    statusMessage = null,
                )
            }
            return
        }

        var snapshot: FormControls? = null
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting) {
                current
            } else {
                snapshot = current
                current.copy(
                    isConnecting = true,
                    validationError = null,
                    statusMessage = "Verifying configured app secret bot token (getMe) and chat access…",
                )
            }
        }
        val current = snapshot ?: return

        viewModelScope.launch {
            performConnectFlow(
                botToken = secretCredentials.botToken,
                chatId = secretCredentials.chatId,
                applyBrandingApproved = current.applyOfficialBrandingOnConnect,
                onConnected = onConnected,
            )
        }
    }

    private suspend fun performConnectFlow(
        botToken: String,
        chatId: String,
        applyBrandingApproved: Boolean,
        onConnected: () -> Unit,
    ) {
        when (val result = connectTelegramBotUseCase(botToken, chatId)) {
            is AppResult.Success -> {
                val postConnectNotes = runPostConnectBrandingAndWelcome(applyBrandingApproved)
                val baseMsg = "Connected to @${result.data.botUsername}."
                formState.update {
                    it.copy(
                        botToken = "",
                        chatId = "",
                        isTokenVisible = false,
                        isConnecting = false,
                        isSyncingBranding = false,
                        isSendingWelcome = false,
                        validationError = null,
                        statusMessage = if (postConnectNotes.isNotBlank()) "$baseMsg $postConnectNotes" else baseMsg,
                    )
                }
                onConnected()
            }
            is AppResult.Failure -> {
                formState.update {
                    it.copy(
                        isConnecting = false,
                        validationError = result.message,
                        statusMessage = null,
                    )
                }
            }
        }
    }

    /**
     * Runs optional owner-approved official bot identity sync + read-back verification and
     * dispatches the initial welcome card. Failures here NEVER disconnect a valid connection.
     */
    private suspend fun runPostConnectBrandingAndWelcome(applyBrandingApproved: Boolean): String {
        val identitySvc = botIdentityService
        val poller = telegramCommandPoller
        val notes = mutableListOf<String>()

        if (identitySvc != null && applyBrandingApproved) {
            formState.update {
                it.copy(
                    isSyncingBranding = true,
                    statusMessage = "Connected. Syncing and verifying official T.A.R.M.S. bot identity…",
                )
            }
            try {
                val syncResult = identitySvc.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
                notes += if (syncResult.succeeded) {
                    "Official bot identity verified."
                } else {
                    "Bot stayed connected, but branding sync needs review."
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                notes += "Bot stayed connected, but branding sync encountered a network error."
            } finally {
                formState.update { it.copy(isSyncingBranding = false) }
            }
        }

        if (poller != null) {
            formState.update {
                it.copy(
                    isSendingWelcome = true,
                    statusMessage = "Sending official T.A.R.M.S. welcome experience…",
                )
            }
            try {
                val welcomeResult = poller.sendWelcomeExperience(force = false)
                identitySvc?.recordWelcomeOutcome(
                    succeeded = welcomeResult.delivered,
                    detail = welcomeResult.detail,
                )
                if (welcomeResult.delivered && !welcomeResult.skippedDuplicate) {
                    notes += "Welcome experience sent."
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                identitySvc?.recordWelcomeOutcome(
                    succeeded = false,
                    detail = "Welcome delivery failed (network error); send /start in Telegram anytime.",
                )
            } finally {
                formState.update { it.copy(isSendingWelcome = false) }
            }
        }

        return notes.joinToString(" ")
    }

    fun syncOfficialBranding(confirmedByOwner: Boolean = true) {
        val identitySvc = botIdentityService ?: return
        var acquired = false
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting || current.isSyncingBranding) {
                current
            } else {
                acquired = true
                current.copy(
                    isSyncingBranding = true,
                    validationError = null,
                    statusMessage = "Syncing & verifying official T.A.R.M.S. bot identity…",
                )
            }
        }
        if (!acquired) return

        viewModelScope.launch {
            try {
                val result = identitySvc.applyAndVerifyOfficialIdentity(confirmedByOwner = confirmedByOwner)
                formState.update {
                    it.copy(
                        isSyncingBranding = false,
                        validationError = null,
                        statusMessage = result.message,
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                formState.update {
                    it.copy(
                        isSyncingBranding = false,
                        statusMessage = "Branding sync failed due to a network error. Connection remains active.",
                    )
                }
            }
        }
    }

    fun retryBrandingItem(itemKey: String) {
        val identitySvc = botIdentityService ?: return
        var acquired = false
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting || current.isSyncingBranding) {
                current
            } else {
                acquired = true
                current.copy(
                    isSyncingBranding = true,
                    validationError = null,
                    statusMessage = "Retrying official branding update ($itemKey)…",
                )
            }
        }
        if (!acquired) return

        viewModelScope.launch {
            try {
                val result = identitySvc.applyAndVerifyOfficialIdentity(
                    confirmedByOwner = true,
                    updateName = itemKey == "display_name",
                    updateDescription = itemKey == "description" || itemKey == "short_description",
                    updateCommands = itemKey == "commands",
                    updateProfilePhoto = itemKey == "profile_photo",
                )
                formState.update {
                    it.copy(
                        isSyncingBranding = false,
                        validationError = null,
                        statusMessage = result.message,
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                formState.update {
                    it.copy(
                        isSyncingBranding = false,
                        statusMessage = "Retry failed for $itemKey due to a network error. Connection remains active.",
                    )
                }
            }
        }
    }

    fun sendWelcomeExperience() {
        val poller = telegramCommandPoller ?: return
        var acquired = false
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting || current.isSendingWelcome) {
                current
            } else {
                acquired = true
                current.copy(
                    isSendingWelcome = true,
                    validationError = null,
                    statusMessage = "Sending official T.A.R.M.S. welcome card to owner chat…",
                )
            }
        }
        if (!acquired) return

        viewModelScope.launch {
            try {
                val outcome = poller.sendWelcomeExperience(force = true)
                botIdentityService?.recordWelcomeOutcome(
                    succeeded = outcome.delivered,
                    detail = outcome.detail,
                )
                formState.update {
                    it.copy(
                        isSendingWelcome = false,
                        statusMessage = outcome.detail,
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Exception) {
                botIdentityService?.recordWelcomeOutcome(
                    succeeded = false,
                    detail = "Could not deliver welcome card due to a network error.",
                )
                formState.update {
                    it.copy(
                        isSendingWelcome = false,
                        statusMessage = "Could not deliver welcome card due to a network error.",
                    )
                }
            }
        }
    }

    fun disconnectBot() {
        var snapshot: FormControls? = null
        formState.update { current ->
            if (current.isConnecting || current.isDisconnecting) {
                current
            } else {
                snapshot = current
                current.copy(
                    isDisconnecting = true,
                    validationError = null,
                    statusMessage = "Deleting saved Bot Token and Chat ID from this device…",
                )
            }
        }
        snapshot ?: return

        viewModelScope.launch {
            try {
                disconnectTelegramBotUseCase("Disconnected by device owner from Connect screen")
                botIdentityService?.resetReport()
                telegramCommandPoller?.resetWelcomeSessionFlag()
                formState.update {
                    it.copy(
                        botToken = "",
                        chatId = "",
                        isTokenVisible = false,
                        isDisconnecting = false,
                        isSyncingBranding = false,
                        isSendingWelcome = false,
                        validationError = null,
                        statusMessage = "Disconnected. Saved Bot Token and Chat ID were deleted from this device.",
                    )
                }
            } catch (e: Exception) {
                formState.update {
                    it.copy(
                        isDisconnecting = false,
                        statusMessage = null,
                        validationError = "Disconnect failed. Saved credentials may still be on this device; try again.",
                    )
                }
            }
        }
    }

    private data class FormControls(
        val botToken: String = "",
        val chatId: String = "",
        val isTokenVisible: Boolean = false,
        val isConnecting: Boolean = false,
        val isDisconnecting: Boolean = false,
        val applyOfficialBrandingOnConnect: Boolean = true,
        val isSyncingBranding: Boolean = false,
        val isSendingWelcome: Boolean = false,
        val validationError: String? = null,
        val statusMessage: String? = null,
    )
}
