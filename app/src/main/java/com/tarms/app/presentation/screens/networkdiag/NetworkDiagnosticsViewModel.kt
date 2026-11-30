package com.tarms.app.presentation.screens.networkdiag

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.NetworkDiagnosticResult
import com.tarms.app.domain.repository.AdvancedManagementRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NetworkDiagnosticsUiState(
    val dnsHostnameInput: String = "api.telegram.org",
    val latestResult: NetworkDiagnosticResult? = null,
    val history: List<NetworkDiagnosticResult> = emptyList(),
    val isRunning: Boolean = false,
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
)

@HiltViewModel
class NetworkDiagnosticsViewModel @Inject constructor(
    private val advancedRepository: AdvancedManagementRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NetworkDiagnosticsUiState())
    val uiState: StateFlow<NetworkDiagnosticsUiState> = _uiState.asStateFlow()

    init {
        refreshHistory()
    }

    fun onHostnameChanged(host: String) {
        _uiState.update { it.copy(dnsHostnameInput = host, feedbackMessage = null) }
    }

    fun runDiagnostics() {
        val host = _uiState.value.dnsHostnameInput.trim().ifBlank { "api.telegram.org" }
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(isRunning = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.runAndUploadNetworkDiagnostics(host)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            latestResult = res.data,
                            isRunning = false,
                            feedbackMessage = "Live ConnectivityManager, DNS, and HTTPS health probes completed.",
                            isErrorFeedback = false,
                        )
                    }
                    refreshHistory()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isRunning = false,
                            feedbackMessage = res.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun refreshHistory() {
        viewModelScope.launch {
            when (val res = advancedRepository.fetchNetworkDiagnosticsHistory()) {
                is AppResult.Success -> _uiState.update { it.copy(history = res.data) }
                is AppResult.Failure -> Unit
            }
        }
    }
}
