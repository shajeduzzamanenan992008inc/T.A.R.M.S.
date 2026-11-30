package com.tarms.app.presentation.screens.alertpreferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AlertPreferenceItem
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.security.session.AuthSessionEventBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlertPreferencesUiState(
    val items: List<AlertPreferenceItem> = emptyList(),
    val isLoading: Boolean = false,
    val savingAlertType: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val sessionInvalidated: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && errorMessage == null && items.isEmpty()
}

@HiltViewModel
class AlertPreferencesViewModel @Inject constructor(
    private val advancedRepository: AdvancedManagementRepository,
    private val authSessionEventBus: AuthSessionEventBus,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlertPreferencesUiState())
    val uiState: StateFlow<AlertPreferencesUiState> = _uiState.asStateFlow()

    private var inFlightJob: Job? = null

    init {
        viewModelScope.launch {
            authSessionEventBus.state.collect { state ->
                if (state is AuthSessionEventBus.State.Invalidated) {
                    onSessionInvalidated()
                }
            }
        }
        refresh()
    }

    private fun onSessionInvalidated() {
        inFlightJob?.cancel()
        inFlightJob = null
        _uiState.value = AlertPreferencesUiState(sessionInvalidated = true)
    }

    fun refresh() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null, sessionInvalidated = false) }
        inFlightJob = viewModelScope.launch {
            when (val res = advancedRepository.fetchAlertPreferences()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(items = res.data, isLoading = false)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    /**
     * Saves a single alert-type preference. The row is updated optimistically and
     * reverted when the backend rejects the change; the backend remains the source
     * of truth and enforces the preference when raising alerts.
     */
    fun setEnabled(alertType: String, enabled: Boolean) {
        val state = _uiState.value
        if (state.savingAlertType != null) return
        val existing = state.items.firstOrNull { it.alertType == alertType } ?: return
        _uiState.update {
            it.copy(
                items = it.items.map { item -> if (item.alertType == alertType) item.copy(enabled = enabled) else item },
                savingAlertType = alertType,
                errorMessage = null,
                successMessage = null,
            )
        }
        inFlightJob = viewModelScope.launch {
            val result = advancedRepository.saveAlertPreference(
                alertType = alertType,
                enabled = enabled,
                batteryThresholdPct = existing.batteryThresholdPct,
                offlineGraceMs = existing.offlineGraceMs,
            )
            when (result) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        savingAlertType = null,
                        successMessage = if (enabled) "Alert enabled." else "Alert disabled.",
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(
                        items = it.items.map { item -> if (item.alertType == alertType) item.copy(enabled = existing.enabled) else item },
                        savingAlertType = null,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    fun clearSensitiveState() {
        inFlightJob?.cancel()
        inFlightJob = null
        _uiState.value = AlertPreferencesUiState()
    }
}
