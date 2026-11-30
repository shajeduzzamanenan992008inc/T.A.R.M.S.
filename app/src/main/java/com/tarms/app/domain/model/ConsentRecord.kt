package com.tarms.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ConsentRecord(
    val isAccepted: Boolean = false,
    val policyVersion: String = CURRENT_POLICY_VERSION,
    val acceptedAtEpochMs: Long? = null,
    val allowDiagnosticsSharing: Boolean = false,
    val allowSessionNotifications: Boolean = true,
) {
    companion object {
        const val CURRENT_POLICY_VERSION = "2026.1-phase1"
    }
}

enum class PermissionState {
    GRANTED,
    DENIED,
    NOT_REQUIRED_ON_OS,
    PERMANENTLY_EXCLUDED,
}

data class PermissionPolicyItem(
    val id: String,
    val title: String,
    val manifestName: String,
    val rationale: String,
    val state: PermissionState,
    val isUserToggleable: Boolean,
)
