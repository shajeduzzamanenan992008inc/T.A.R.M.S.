package com.tarms.app.presentation.screens.permissions

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.permissions.PermissionReadinessChecker
import com.tarms.app.core.permissions.PermissionReadinessSnapshot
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
    private val permissionChecker: PermissionReadinessChecker,
    private val consentRepository: ConsentRepository,
    private val settingsRepository: SettingsRepository,
    private val updateConsentUseCase: UpdateConsentUseCase,
    private val auditLogRepository: AuditLogRepository,
    private val consentPolicy: ConsentPolicy,
) : ViewModel() {

    private val initialSnapshot = permissionChecker.snapshot()
    private val localRefresh = MutableStateFlow(LocalState(readiness = initialSnapshot))

    val uiState: StateFlow<PermissionsUiState> = combine(
        consentRepository.consentRecord,
        localRefresh,
    ) { consent, local ->
        PermissionsUiState(
            consent = consent,
            notificationPermissionState = local.readiness.notificationsState,
            permissionItems = buildPolicyItems(local.readiness),
            excludedCapabilities = consentPolicy.excludedCapabilities,
            feedbackMessage = local.feedbackMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PermissionsUiState(
            notificationPermissionState = initialSnapshot.notificationsState,
            permissionItems = buildPolicyItems(initialSnapshot),
            excludedCapabilities = consentPolicy.excludedCapabilities,
        ),
    )

    fun onNotificationPermissionResult(granted: Boolean) {
        val updated = permissionChecker.snapshot()
        localRefresh.update {
            it.copy(
                readiness = updated,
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
        localRefresh.update { it.copy(readiness = permissionChecker.snapshot()) }
    }

    fun writeSettingsIntent(): Intent = permissionChecker.buildWriteSettingsIntent()

    fun accessibilitySettingsIntent(): Intent = permissionChecker.buildAccessibilitySettingsIntent()

    fun deviceAdminIntent(): Intent = permissionChecker.buildDeviceAdminIntent()

    fun appSettingsIntent(): Intent = permissionChecker.buildAppSettingsIntent()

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

    private fun buildPolicyItems(readiness: PermissionReadinessSnapshot): List<PermissionPolicyItem> {
        return listOf(
            PermissionPolicyItem(
                id = "internet",
                title = "HTTPS Network Communication",
                manifestName = Manifest.permission.INTERNET,
                rationale = "Required for direct TLS-encrypted HTTPS communication with the Telegram Bot API (api.telegram.org).",
                state = if (readiness.internetGranted) PermissionState.GRANTED else PermissionState.DENIED,
                isUserToggleable = false,
            ),
            PermissionPolicyItem(
                id = "network_state",
                title = "Network Transport Inspection",
                manifestName = Manifest.permission.ACCESS_NETWORK_STATE,
                rationale = "Reads Wi-Fi vs Cellular transport status for connectivity and reconnect handling without scanning nearby networks.",
                state = if (readiness.networkStateGranted) PermissionState.GRANTED else PermissionState.DENIED,
                isUserToggleable = false,
            ),
            PermissionPolicyItem(
                id = "notifications",
                title = "Visible Session Notifications",
                manifestName = "android.permission.POST_NOTIFICATIONS",
                rationale = "Displays visible foreground notices whenever a remote support session or screen share is active on Android 13+.",
                state = readiness.notificationsState,
                isUserToggleable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            ),
            PermissionPolicyItem(
                id = "write_settings",
                title = "Brightness & Screen Timeout",
                manifestName = "android.permission.WRITE_SETTINGS",
                rationale = "Optional special access needed solely for explicit Brightness % and Screen Timeout commands. Opens official Android settings if disabled.",
                state = if (readiness.writeSettingsGranted) PermissionState.GRANTED else PermissionState.DENIED,
                isUserToggleable = true,
            ),
            PermissionPolicyItem(
                id = "accessibility",
                title = "Remote Navigation & Gestures",
                manifestName = "BIND_ACCESSIBILITY_SERVICE (gestures enabled, content reading disabled)",
                rationale = "Executes explicit Back, Home, Recents, Notifications, Quick Settings, Lock Screen, and coordinate gestures (tap, swipe, long press, scroll). Window content reading and keystroke monitoring are permanently disabled.",
                state = if (readiness.accessibilityEnabled) PermissionState.GRANTED else PermissionState.DENIED,
                isUserToggleable = true,
            ),
            PermissionPolicyItem(
                id = "device_admin",
                title = "Device Lock (Force-Lock Only)",
                manifestName = "BIND_DEVICE_ADMIN (force-lock policy)",
                rationale = "Optional fallback allowing remote screen lock without granting wipe or password reset capabilities.",
                state = if (readiness.deviceAdminEnabled) PermissionState.GRANTED else PermissionState.DENIED,
                isUserToggleable = true,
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
                title = "Guided Screen Share (Per-Session Consent)",
                manifestName = "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION",
                rationale = "Always prompts via Android's official dialog before every screen share session. Never starts automatically or saves video.",
                state = PermissionState.NOT_REQUIRED_ON_OS,
                isUserToggleable = false,
            ),
        )
    }

    private data class LocalState(
        val readiness: PermissionReadinessSnapshot,
        val feedbackMessage: String? = null,
    )
}
