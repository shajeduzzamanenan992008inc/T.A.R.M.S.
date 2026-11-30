package com.tarms.app.presentation.screens.deviceinfo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.repository.DiagnosticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DeviceInfoUiState {
    data object Loading : DeviceInfoUiState
    data class Success(val snapshot: DeviceSnapshot) : DeviceInfoUiState
    data class Error(val message: String) : DeviceInfoUiState
}

@HiltViewModel
class DeviceInfoViewModel @Inject constructor(
    private val diagnosticsRepository: DiagnosticsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<DeviceInfoUiState>(DeviceInfoUiState.Loading)
    val uiState: StateFlow<DeviceInfoUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = DeviceInfoUiState.Loading
            _uiState.value = when (val res = diagnosticsRepository.getDeviceSnapshot()) {
                is AppResult.Success -> DeviceInfoUiState.Success(res.data)
                is AppResult.Failure -> DeviceInfoUiState.Error(res.message)
            }
        }
    }
}
