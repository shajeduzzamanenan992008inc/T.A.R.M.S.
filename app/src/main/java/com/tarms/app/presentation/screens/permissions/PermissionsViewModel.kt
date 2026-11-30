package com.tarms.app.presentation.screens.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.PermissionPolicyItem
import com.tarms.app.domain.model.PermissionState
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.usecase.UpdateConsentUseCase
import com.tarms.app.security.consent.ConsentPolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PermissionsUiState(
    val consent: ConsentRecord = ConsentRecord(),
    val notificationPermissionState: PermissionState = PermissionState.NOT_REQUIRED_ON_OS,
    val permissionItems: List<PermissionPolicyItem> = emptyList(),
    val excludedCapabilities: List<String> = emptyList(),
    val feedbackMessage: String? = null,
)

@HiltViewModel
class PermissionsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val consentRepository: ConsentRepository,
    private val settingsRepository: SettingsRepository,
    private val updateConsentUseCase: UpdateConsentUseCase,
    private val auditLogRepository: AuditLogRepository,
    private val consentPolicy: ConsentPolicy,
) : ViewModel() {

    private val localRefresh = MutableStateFlow(LocalState(notificationState = readNotificationPermissionState()))

    val uiState: StateFlow<PermissionsUiState> = combine(
        consentRepository.consentRecord,
        localRefresh,
    ) { consent, local ->
        PermissionsUiState(
            consent = consent,
            notificationPermissionState = local.notificationState,
            permissionItems = buildPolicyItems(local.notificationState),
            excludedCapabilities = consentPolicy.excludedCapabilities,
            feedbackMessage = local.feedbackMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PermissionsUiState(
            notificationPermissionState = readNotificationPermissionState(),
            permissionItems = buildPolicyItems(readNotificationPermissionState()),
            excludedCapabilities = consentPolicy.excludedCapabilities,
        ),
    )

    fun onNotificationPermissionResult(granted: Boolean) {
        val updatedState = readNotificationPermissionState()
        localRefresh.update {
            it.copy(
                notificationState = updatedState,
                feedbackMessage = if (granted) {
                    "Session alert notifications enabled."
                } else {
                    "Notification permission denied. In-app indicators remain active."
                },
            )
        }
        viewModelScope.launch {
            auditLogRepository.append(
                category = AuditCategory.CONSENT,
                severity = if (granted) AuditSeverity.INFO else AuditSeverity.WARNING,
                title = if (granted) "Notification Permission Granted" else "Notification Permission Denied",
                detail = "User updated Android POST_NOTIFICATIONS runtime permission (granted=$granted).",
            )
        }
    }

    fun refreshPermissionState() {
        localRefresh.update { it.copy(notificationState = readNotificationPermissionState()) }
    }

    fun setDiagnosticsSharing(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTelemetryOptIn(enabled)
            consentRepository.updateDiagnosticsOptIn(enabled)
        }
    }

    fun setSessionNotificationsOptIn(enabled: Boolean) {
        viewModelScope.launch {
            consentRepository.updateSessionNotificationsOptIn(enabled)
        }
    }

    fun grantOwnerConsent() {
        viewModelScope.launch {
            val current = uiState.value.consent
            updateConsentUseCase.accept(
                allowDiagnostics = current.allowDiagnosticsSharing,
                allowSessionNotifications = current.allowSessionNotifications,
            )
            localRefresh.update {
                it.copy(feedbackMessage = "Explicit device-owner consent recorded.")
            }
        }
    }

    fun revokeAllConsent() {
        viewModelScope.launch {
            updateConsentUseCase.revokeAll()
            localRefresh.update {
                it.copy(feedbackMessage = "All consent revoked and active pairings cleared.")
            }
        }
    }

    private fun readNotificationPermissionState(): PermissionState {
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            PermissionState.NOT_REQUIRED_ON_OS
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) PermissionState.GRANTED else PermissionState.DENIED
        }
    }

    private fun buildPolicyItems(notificationState: PermissionState): List<PermissionPolicyItem> {
        return listOf(
            PermissionPolicyItem(
                id = "internet",
                title = "HTTPS Network Communication",
                manifestName = Manifest.permission.INTERNET,
                rationale = "Required strictly for TLS-encrypted health checks and pairing verification with your configured backend.",
                state = PermissionState.GRANTED,
                isUserToggleable = false,
            ),
            PermissionPolicyItem(
                id = "network_state",
                title = "Network Transport Inspection",
                manifestName = Manifest.permission.ACCESS_NETWORK_STATE,
                rationale = "Reads Wi-Fi vs Cellular transport status for Connection Status diagnostics without scanning nearby networks.",
                state = PermissionState.GRANTED,
                isUserToggleable = false,
            ),
            PermissionPolicyItem(
                id = "notifications",
                title = "Visible Session Notifications",
                manifestName = "android.permission.POST_NOTIFICATIONS",
                rationale = "Displays visible foreground notices whenever a remote support session is active on Android 13+.",
                state = notificationState,
                isUserToggleable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            ),
            PermissionPolicyItem(
                id = "foreground_service",
                title = "Visible Foreground Service Notification",
                manifestName = "android.permission.FOREGROUND_SERVICE",
                rationale = "Ensures any active guided session displays a persistent system notification with an instant Stop action.",
                state = PermissionState.GRANTED,
                isUserToggleable = false,
            ),
            PermissionPolicyItem(
                id = "media_projection",
                title = "User-Prompted Guided Screen Share",
                manifestName = "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION",
                rationale = "Used solely when you tap Start Guided Screen Share and accept the Android system MediaProjection dialog. Never starts automatically or writes video to disk.",
                state = PermissionState.GRANTED,
                isUserToggleable = false,
            ),
        )
    }

    private data class LocalState(
        val notificationState: PermissionState,
        val feedbackMessage: String? = null,
    )
}
