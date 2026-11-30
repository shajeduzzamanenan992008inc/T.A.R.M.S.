package com.tarms.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AuditSeverity {
    INFO,
    WARNING,
    SECURITY_ALERT,
}

@Serializable
enum class AuditCategory {
    PAIRING,
    CONSENT,
    SESSION,
    CONNECTION,
    SYSTEM,
}

@Serializable
data class AuditLogEntry(
    val id: String,
    val timestampEpochMs: Long,
    val category: AuditCategory,
    val severity: AuditSeverity,
    val title: String,
    val detail: String,
)
