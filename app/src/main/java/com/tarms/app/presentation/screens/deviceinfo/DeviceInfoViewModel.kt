package com.tarms.app.presentation.screens.deviceinfo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.TelemetrySamplePoint
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.DiagnosticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DeviceInfoUiState {
    data object Loading : DeviceInfoUiState
    data class Success(
        val snapshot: DeviceSnapshot,
        val telemetryHistory: List<TelemetrySamplePoint> = emptyList(),
        val isUploadingTelemetry: Boolean = false,
        val isLoadingHistory: Boolean = false,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
        val nowEpochMs: Long = snapshot.capturedAtEpochMs,
    ) : DeviceInfoUiState
    data class Error(val message: String) : DeviceInfoUiState
}

@HiltViewModel
class DeviceInfoViewModel @Inject constructor(
    private val diagnosticsRepository: DiagnosticsRepository,
    private val advancedRepository: AdvancedManagementRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow<DeviceInfoUiState>(DeviceInfoUiState.Loading)
    val uiState: StateFlow<DeviceInfoUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = DeviceInfoUiState.Loading
            when (val res = diagnosticsRepository.getDeviceSnapshot()) {
                is AppResult.Success -> {
                    _uiState.value = DeviceInfoUiState.Success(
                        snapshot = res.data,
                        nowEpochMs = timeProvider.nowEpochMs(),
                        isLoadingHistory = true,
                    )
                    loadTelemetryHistoryInternal()
                }
                is AppResult.Failure -> {
                    _uiState.value = DeviceInfoUiState.Error(res.message)
                }
            }
        }
    }

    fun uploadTelemetrySample() {
        val current = _uiState.value as? DeviceInfoUiState.Success ?: return
        if (current.isUploadingTelemetry) return
        _uiState.update {
            (it as? DeviceInfoUiState.Success)?.copy(isUploadingTelemetry = true, feedbackMessage = null) ?: it
        }
        viewModelScope.launch {
            when (val res = advancedRepository.uploadTelemetrySample()) {
                is AppResult.Success -> {
                    _uiState.update {
                        (it as? DeviceInfoUiState.Success)?.copy(
                            isUploadingTelemetry = false,
                            feedbackMessage = "Telemetry sample uploaded to backend trend store.",
                            isErrorFeedback = false,
                            nowEpochMs = timeProvider.nowEpochMs(),
                        ) ?: it
                    }
                    loadTelemetryHistoryInternal()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        (it as? DeviceInfoUiState.Success)?.copy(
                            isUploadingTelemetry = false,
                            feedbackMessage = res.message,
                            isErrorFeedback = true,
                        ) ?: it
                    }
                }
            }
        }
    }

    fun loadTelemetryHistory() {
        val current = _uiState.value as? DeviceInfoUiState.Success ?: return
        if (current.isLoadingHistory) return
        _uiState.update { (it as? DeviceInfoUiState.Success)?.copy(isLoadingHistory = true) ?: it }
        viewModelScope.launch {
            loadTelemetryHistoryInternal()
        }
    }

    private suspend fun loadTelemetryHistoryInternal() {
        when (val history = advancedRepository.fetchTelemetryHistory(limit = 24)) {
            is AppResult.Success -> {
                _uiState.update {
                    (it as? DeviceInfoUiState.Success)?.copy(
                        telemetryHistory = history.data,
                        isLoadingHistory = false,
                        nowEpochMs = timeProvider.nowEpochMs(),
                    ) ?: it
                }
            }
            is AppResult.Failure -> {
                _uiState.update {
                    (it as? DeviceInfoUiState.Success)?.copy(isLoadingHistory = false) ?: it
                }
            }
        }
    }
}
