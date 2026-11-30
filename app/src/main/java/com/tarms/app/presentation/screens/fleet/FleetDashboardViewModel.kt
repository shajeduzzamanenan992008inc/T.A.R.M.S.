package com.tarms.app.presentation.screens.fleet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.DeviceGroupSummary
import com.tarms.app.domain.model.DevicePolicyProfile
import com.tarms.app.domain.model.ManagedDeviceItem
import com.tarms.app.domain.repository.AdvancedManagementRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FleetDashboardUiState(
    val devices: List<ManagedDeviceItem> = emptyList(),
    val groups: List<DeviceGroupSummary> = emptyList(),
    val policies: List<DevicePolicyProfile> = emptyList(),
    val searchQuery: String = "",
    val selectedGroupId: String = "",
    val selectedStatusFilter: String = "",
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
)

@HiltViewModel
class FleetDashboardViewModel @Inject constructor(
    private val advancedRepository: AdvancedManagementRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FleetDashboardUiState())
    val uiState: StateFlow<FleetDashboardUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectGroupFilter(groupId: String) {
        _uiState.update { it.copy(selectedGroupId = if (it.selectedGroupId == groupId) "" else groupId) }
        refreshDevices()
    }

    fun selectStatusFilter(status: String) {
        _uiState.update { it.copy(selectedStatusFilter = if (it.selectedStatusFilter == status) "" else status) }
        refreshDevices()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, feedbackMessage = null) }
            val current = _uiState.value
            val devRes = advancedRepository.fetchFleetDevices(
                query = current.searchQuery.trim(),
                groupId = current.selectedGroupId,
                status = current.selectedStatusFilter,
            )
            val grpRes = advancedRepository.fetchGroups()
            val polRes = advancedRepository.fetchPolicies()

            val firstError = (devRes as? AppResult.Failure)?.message
                ?: (grpRes as? AppResult.Failure)?.message
                ?: (polRes as? AppResult.Failure)?.message

            _uiState.update { state ->
                state.copy(
                    devices = (devRes as? AppResult.Success)?.data ?: state.devices,
                    groups = (grpRes as? AppResult.Success)?.data ?: state.groups,
                    policies = (polRes as? AppResult.Success)?.data ?: state.policies,
                    isLoading = false,
                    feedbackMessage = firstError,
                    isErrorFeedback = firstError != null,
                )
            }
        }
    }

    fun refreshDevices() {
        viewModelScope.launch {
            val current = _uiState.value
            when (val res = advancedRepository.fetchFleetDevices(
                query = current.searchQuery.trim(),
                groupId = current.selectedGroupId,
                status = current.selectedStatusFilter,
            )) {
                is AppResult.Success -> _uiState.update { it.copy(devices = res.data, feedbackMessage = null) }
                is AppResult.Failure -> _uiState.update { it.copy(feedbackMessage = res.message, isErrorFeedback = true) }
            }
        }
    }

    fun createGroup(name: String, description: String) {
        if (name.isBlank() || _uiState.value.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.createGroup(name.trim(), description.trim())) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Group '${res.data.name}' created.",
                            isErrorFeedback = false,
                        )
                    }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun assignDeviceToGroup(groupId: String, deviceId: String) {
        viewModelScope.launch {
            when (val res = advancedRepository.addDeviceToGroup(groupId, deviceId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(feedbackMessage = "Device assigned to group.", isErrorFeedback = false) }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun updateDeviceTags(deviceId: String, rawTagsCsv: String) {
        val tags = rawTagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        viewModelScope.launch {
            when (val res = advancedRepository.updateDeviceTags(deviceId, tags)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(feedbackMessage = "Device tags updated.", isErrorFeedback = false) }
                    refreshDevices()
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun createPolicy(
        name: String,
        requireBiometric: Boolean,
        requireTotpSensitive: Boolean,
        maxSessionMinutes: Int,
        lowBatteryThresholdPct: Int,
    ) {
        if (name.isBlank() || _uiState.value.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.createPolicy(
                name = name.trim(),
                requireBiometric = requireBiometric,
                requireTotpSensitive = requireTotpSensitive,
                maxSessionMinutes = maxSessionMinutes,
                lowBatteryThresholdPct = lowBatteryThresholdPct,
            )) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Policy profile '${res.data.name}' created.",
                            isErrorFeedback = false,
                        )
                    }
                    refreshAll()
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isSubmitting = false, feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun assignPolicyToDevice(deviceId: String, policyId: String) {
        viewModelScope.launch {
            when (val res = advancedRepository.assignPolicyToDevice(deviceId, policyId)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(feedbackMessage = "Policy profile assigned to device.", isErrorFeedback = false) }
                    refreshDevices()
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }
}
