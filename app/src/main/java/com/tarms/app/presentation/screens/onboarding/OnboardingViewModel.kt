package com.tarms.app.presentation.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.domain.usecase.UpdateConsentUseCase
import com.tarms.app.security.consent.ConsentPolicy
import com.tarms.app.security.consent.ConsentPrinciple
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val principles: List<ConsentPrinciple> = emptyList(),
    val excludedCapabilities: List<String> = emptyList(),
    val consentChecked: Boolean = false,
    val allowDiagnosticsSharing: Boolean = false,
    val allowSessionNotifications: Boolean = true,
    val isSubmitting: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    consentPolicy: ConsentPolicy,
    private val updateConsentUseCase: UpdateConsentUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(
            principles = consentPolicy.onboardingPrinciples,
            excludedCapabilities = consentPolicy.excludedCapabilities,
        ),
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun setConsentChecked(checked: Boolean) {
        _uiState.update { it.copy(consentChecked = checked) }
    }

    fun setDiagnosticsSharing(enabled: Boolean) {
        _uiState.update { it.copy(allowDiagnosticsSharing = enabled) }
    }

    fun setSessionNotifications(enabled: Boolean) {
        _uiState.update { it.copy(allowSessionNotifications = enabled) }
    }

    fun submitConsent(onSuccess: () -> Unit) {
        val current = _uiState.value
        if (!current.consentChecked || current.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            updateConsentUseCase.accept(
                allowDiagnostics = current.allowDiagnosticsSharing,
                allowSessionNotifications = current.allowSessionNotifications,
            )
            _uiState.update { it.copy(isSubmitting = false) }
            onSuccess()
        }
    }
}
