package com.tarms.app.presentation.screens.commandhistory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.CommandHistoryQuery
import com.tarms.app.domain.model.RemoteCommandItem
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

/** Preset time windows; the server still owns the authoritative clock. */
enum class CommandHistoryRange(val label: String, val durationMs: Long?) {
    ALL("All time", null),
    LAST_24_HOURS("24h", 86_400_000L),
    LAST_7_DAYS("7 days", 7L * 86_400_000L),
    LAST_30_DAYS("30 days", 30L * 86_400_000L),
}

data class CommandHistoryUiState(
    val commands: List<RemoteCommandItem> = emptyList(),
    val commandTypeFilter: String = "",
    val statusFilter: String = "",
    val range: CommandHistoryRange = CommandHistoryRange.ALL,
    val total: Int = 0,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    val sessionInvalidated: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && errorMessage == null && commands.isEmpty()
    val isFiltered: Boolean
        get() = commandTypeFilter.isNotBlank() || statusFilter.isNotBlank() || range != CommandHistoryRange.ALL
}

@HiltViewModel
class CommandHistoryViewModel @Inject constructor(
    private val advancedRepository: AdvancedManagementRepository,
    private val timeProvider: TimeProvider,
    private val authSessionEventBus: AuthSessionEventBus,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CommandHistoryUiState())
    val uiState: StateFlow<CommandHistoryUiState> = _uiState.asStateFlow()

    private var loadedPageCount = 0
    private var inFlightJob: Job? = null
    private var reloadPending = false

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

    /** Cancels in-flight work and drops every server-derived row immediately. */
    private fun onSessionInvalidated() {
        inFlightJob?.cancel()
        inFlightJob = null
        reloadPending = false
        loadedPageCount = 0
        _uiState.value = CommandHistoryUiState(sessionInvalidated = true)
    }

    fun refresh() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, isLoadingMore = false, errorMessage = null, feedbackMessage = null, sessionInvalidated = false) }
        inFlightJob = viewModelScope.launch {
            val page = runCatching { fetchPage(offset = 0) }.getOrElse { AppResult.Failure("NETWORK_ERROR", it.message ?: "Unable to load command history.") }
            when (page) {
                is AppResult.Success -> {
                    loadedPageCount = 1
                    _uiState.update {
                        it.copy(
                            commands = page.data.commands,
                            total = page.data.total,
                            hasMore = page.data.hasMore,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                    runPendingReloadIfNeeded()
                }
                is AppResult.Failure -> {
                    loadedPageCount = 0
                    val sessionInvalid = page.code in SESSION_INVALID_CODES
                    _uiState.update {
                        it.copy(
                            commands = if (sessionInvalid) emptyList() else it.commands,
                            total = if (sessionInvalid) 0 else it.total,
                            hasMore = false,
                            isLoading = false,
                            errorMessage = page.message,
                        )
                    }
                    runPendingReloadIfNeeded()
                }
            }
        }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
        inFlightJob = viewModelScope.launch {
            val page = runCatching { fetchPage(offset = current.commands.size) }
                .getOrElse { AppResult.Failure("NETWORK_ERROR", it.message ?: "Unable to load more commands.") }
            when (page) {
                is AppResult.Success -> {
                    loadedPageCount += 1
                    _uiState.update { state ->
                        val merged = (state.commands + page.data.commands).distinctBy { it.commandId }
                        state.copy(
                            commands = merged,
                            total = page.data.total,
                            hasMore = page.data.hasMore,
                            isLoadingMore = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update { it.copy(isLoadingMore = false, errorMessage = page.message) }
                }
            }
        }
    }

    fun onCommandTypeFilterChange(commandType: String) {
        if (_uiState.value.commandTypeFilter == commandType) return
        _uiState.update { it.copy(commandTypeFilter = commandType) }
        reloadWithFilters()
    }

    fun onStatusFilterChange(status: String) {
        if (_uiState.value.statusFilter == status) return
        _uiState.update { it.copy(statusFilter = status) }
        reloadWithFilters()
    }

    fun onRangeChange(range: CommandHistoryRange) {
        if (_uiState.value.range == range) return
        _uiState.update { it.copy(range = range) }
        reloadWithFilters()
    }

    fun clearFilters() {
        _uiState.update { it.copy(commandTypeFilter = "", statusFilter = "", range = CommandHistoryRange.ALL) }
        reloadWithFilters()
    }

    /**
     * Drops every server-derived value so a revoked/expired session cannot leave
     * command metadata visible on screen.
     */
    fun clearSensitiveState() {
        inFlightJob?.cancel()
        inFlightJob = null
        reloadPending = false
        loadedPageCount = 0
        _uiState.value = CommandHistoryUiState()
    }

    private fun reloadWithFilters() {
        if (_uiState.value.isLoading) {
            // A filter change during an in-flight load is applied once that load finishes,
            // so a page is never appended under stale filters.
            reloadPending = true
            return
        }
        refresh()
    }

    private fun runPendingReloadIfNeeded() {
        if (reloadPending) {
            reloadPending = false
            refresh()
        }
    }

    private suspend fun fetchPage(offset: Int): AppResult<com.tarms.app.domain.model.CommandHistoryPage> {
        val state = _uiState.value
        val now = timeProvider.nowEpochMs()
        val from = state.range.durationMs?.let { now - it }
        return advancedRepository.fetchCommandHistory(
            CommandHistoryQuery(
                commandType = state.commandTypeFilter,
                status = state.statusFilter,
                fromEpochMs = from,
                limit = CommandHistoryQuery.DEFAULT_PAGE_SIZE,
                offset = offset,
            ),
        )
    }

    private companion object {
        val SESSION_INVALID_CODES = setOf(
            "SESSION_INVALID",
            "SESSION_EXPIRED",
            "SESSION_REVOKED_OR_EXPIRED",
            "SESSION_STALE_OR_REVOKED",
            "UNAUTHORIZED",
            "AUTH_REQUIRED",
            "AUTH_MISSING",
            "INVALID_TOKEN",
            "TOKEN_EXPIRED_OR_REVOKED",
            "TOKEN_REVOKED_OR_UNAUTHORIZED",
            "DEVICE_NOT_REGISTERED",
            "BACKEND_NOT_CONFIGURED",
        )
    }
}
