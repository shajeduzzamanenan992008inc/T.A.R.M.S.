package com.tarms.app.security.audit

import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.repository.AuditLogRepository
import javax.inject.Inject

class SecurityAuditLogger @Inject constructor(
    private val repository: AuditLogRepository,
) {
    suspend fun info(category: AuditCategory, title: String, detail: String) {
        repository.append(category, AuditSeverity.INFO, title, detail)
    }

    suspend fun warning(category: AuditCategory, title: String, detail: String) {
        repository.append(category, AuditSeverity.WARNING, title, detail)
    }

    suspend fun alert(category: AuditCategory, title: String, detail: String) {
        repository.append(category, AuditSeverity.SECURITY_ALERT, title, detail)
    }
}
