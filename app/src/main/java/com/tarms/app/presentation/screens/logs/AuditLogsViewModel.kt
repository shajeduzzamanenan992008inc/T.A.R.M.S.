package com.tarms.app.presentation.screens.logs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.repository.AuditLogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuditLogsUiState(
    val selectedCategory: AuditCategory? = null,
    val allEntriesCount: Int = 0,
    val visibleEntries: List<AuditLogEntry> = emptyList(),
)

@HiltViewModel
class AuditLogsViewModel @Inject constructor(
    private val auditLogRepository: AuditLogRepository,
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<AuditCategory?>(null)

    val uiState: StateFlow<AuditLogsUiState> = combine(
        auditLogRepository.logs,
        selectedCategory,
    ) { logs, category ->
        val filtered = if (category == null) logs else logs.filter { it.category == category }
        AuditLogsUiState(
            selectedCategory = category,
            allEntriesCount = logs.size,
            visibleEntries = filtered,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AuditLogsUiState(),
    )

    fun selectCategory(category: AuditCategory?) {
        selectedCategory.value = category
    }

    fun clearNonSecurityLogs() {
        viewModelScope.launch {
            auditLogRepository.clearNonSecurityLogs()
        }
    }
}
