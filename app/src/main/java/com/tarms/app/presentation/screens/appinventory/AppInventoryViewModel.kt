package com.tarms.app.presentation.screens.appinventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppInventoryUiState(
    val consentGranted: Boolean = false,
    val apps: List<InstalledAppInfo> = emptyList(),
    val searchQuery: String = "",
    val includeSystemApps: Boolean = true,
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
) {
    val filteredApps: List<InstalledAppInfo>
        get() {
            val q = searchQuery.trim().lowercase()
            return apps.filter { app ->
                (includeSystemApps || !app.isSystemApp) &&
                    (q.isEmpty() || app.appName.lowercase().contains(q) || app.packageName.lowercase().contains(q))
            }
        }
}

@HiltViewModel
class AppInventoryViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val advancedRepository: AdvancedManagementRepository,
) : ViewModel() {

    private val localState = MutableStateFlow(LocalState())

    val uiState: StateFlow<AppInventoryUiState> = combine(
        settingsRepository.settings,
        localState,
    ) { settings, local ->
        AppInventoryUiState(
            consentGranted = settings.appInventoryConsentGranted,
            apps = local.apps,
            searchQuery = local.searchQuery,
            includeSystemApps = local.includeSystemApps,
            isLoading = local.isLoading,
            isSyncing = local.isSyncing,
            feedbackMessage = local.feedbackMessage,
            isErrorFeedback = local.isErrorFeedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppInventoryUiState(),
    )

    fun setConsentGranted(granted: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAppInventoryConsentGranted(granted)
            if (!granted) {
                localState.update {
                    it.copy(
                        apps = emptyList(),
                        feedbackMessage = "App inventory sharing consent withdrawn.",
                        isErrorFeedback = false,
                    )
                }
            } else {
                loadLocalApps()
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun toggleIncludeSystemApps() {
        localState.update { it.copy(includeSystemApps = !it.includeSystemApps) }
    }

    fun loadLocalApps() {
        if (localState.value.isLoading) return
        localState.update { it.copy(isLoading = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.loadLocalLauncherApps()) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            apps = res.data,
                            isLoading = false,
                            feedbackMessage = "Loaded ${res.data.size} launcher applications via PackageManager.",
                            isErrorFeedback = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    localState.update {
                        it.copy(
                            isLoading = false,
                            feedbackMessage = res.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun syncInventoryToBackend() {
        val currentApps = localState.value.apps
        if (localState.value.isSyncing) return
        if (currentApps.isEmpty()) {
            localState.update {
                it.copy(feedbackMessage = "Load local launcher apps before syncing.", isErrorFeedback = true)
            }
            return
        }
        localState.update { it.copy(isSyncing = true, feedbackMessage = null) }
        viewModelScope.launch {
            when (val res = advancedRepository.syncAppInventory(currentApps)) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isSyncing = false,
                            feedbackMessage = "Synced ${currentApps.size} launcher apps to authenticated backend.",
                            isErrorFeedback = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    localState.update {
                        it.copy(
                            isSyncing = false,
                            feedbackMessage = res.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    private data class LocalState(
        val apps: List<InstalledAppInfo> = emptyList(),
        val searchQuery: String = "",
        val includeSystemApps: Boolean = true,
        val isLoading: Boolean = false,
        val isSyncing: Boolean = false,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
    )
}
