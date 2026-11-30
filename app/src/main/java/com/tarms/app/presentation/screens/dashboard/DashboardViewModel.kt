package com.tarms.app.presentation.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingUninstallRequest
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConnectionRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.DiagnosticsRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val consent: ConsentRecord = ConsentRecord(),
    val pairingState: PairingState = PairingState.Unpaired,
    val sessionState: RemoteSessionState = RemoteSessionState(),
    val connection: ConnectionStatusSnapshot = ConnectionStatusSnapshot(backendBaseUrl = ""),
    val telegramStatus: TelegramConnectionStatus = TelegramConnectionStatus.Disconnected(),
    val deviceSnapshot: DeviceSnapshot? = null,
    val isLoadingDiagnostics: Boolean = true,
    val isRevoking: Boolean = false,
    val diagnosticsError: String? = null,
    val recentLogs: List<AuditLogEntry> = emptyList(),
    val pendingUninstallRequest: PendingUninstallRequest? = null,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    consentRepository: ConsentRepository,
    pairingRepository: PairingRepository,
    connectionRepository: ConnectionRepository,
    telegramConnectionRepository: TelegramConnectionRepository,
    auditLogRepository: AuditLogRepository,
    private val diagnosticsRepository: DiagnosticsRepository,
    private val revokeSessionUseCase: RevokeSessionUseCase,
) : ViewModel() {

    private val diagnosticsState = MutableStateFlow(DiagnosticsHolder(isLoading = false))
    private val revokingState = MutableStateFlow(false)

    val uiState: StateFlow<DashboardUiState> = combine(
        consentRepository.consentRecord,
        pairingRepository.pairingState,
        combine(
            pairingRepository.remoteSessionState,
            pairingRepository.pendingUninstallRequest,
        ) { session, pendingUninstall -> session to pendingUninstall },
        connectionRepository.connectionSnapshot,
        telegramConnectionRepository.connectionState,
        auditLogRepository.logs,
        combine(diagnosticsState, revokingState) { diag, revoking -> diag to revoking },
    ) { values ->
        val consent = values[0] as ConsentRecord
        val pairing = values[1] as PairingState
        @Suppress("UNCHECKED_CAST")
        val sessionAndUninstall = values[2] as Pair<RemoteSessionState, PendingUninstallRequest?>
        val session = sessionAndUninstall.first
        val pendingUninstall = sessionAndUninstall.second
        val connection = values[3] as ConnectionStatusSnapshot
        val telegramStatus = values[4] as TelegramConnectionStatus
        @Suppress("UNCHECKED_CAST")
        val logs = values[5] as List<AuditLogEntry>
        @Suppress("UNCHECKED_CAST")
        val diagAndRevoke = values[6] as Pair<DiagnosticsHolder, Boolean>
        val diag = diagAndRevoke.first
        val isRevoking = diagAndRevoke.second

        DashboardUiState(
            consent = consent,
            pairingState = pairing,
            sessionState = session,
            connection = connection,
            telegramStatus = telegramStatus,
            deviceSnapshot = diag.snapshot,
            isLoadingDiagnostics = diag.isLoading,
            isRevoking = isRevoking,
            diagnosticsError = diag.error,
            recentLogs = logs.take(3),
            pendingUninstallRequest = pendingUninstall,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    init {
        refreshDiagnostics()
    }

    fun refreshDiagnostics() {
        var acquired = false
        diagnosticsState.update { current ->
            if (current.isLoading) {
                current
            } else {
                acquired = true
                current.copy(isLoading = true, error = null)
            }
        }
        if (!acquired) return
        viewModelScope.launch {
            when (val result = diagnosticsRepository.getDeviceSnapshot()) {
                is AppResult.Success -> {
                    diagnosticsState.value = DiagnosticsHolder(
                        isLoading = false,
                        snapshot = result.data,
                    )
                }
                is AppResult.Failure -> {
                    diagnosticsState.value = DiagnosticsHolder(
                        isLoading = false,
                        error = result.message,
                    )
                }
            }
        }
    }

    fun emergencyRevoke() {
        var acquired = false
        revokingState.update { revoking ->
            if (revoking) {
                revoking
            } else {
                acquired = true
                true
            }
        }
        if (!acquired) return
        viewModelScope.launch {
            try {
                revokeSessionUseCase("Emergency revoke triggered from Dashboard")
            } finally {
                revokingState.value = false
            }
        }
    }

    private data class DiagnosticsHolder(
        val isLoading: Boolean = false,
        val snapshot: DeviceSnapshot? = null,
        val error: String? = null,
    )
}
