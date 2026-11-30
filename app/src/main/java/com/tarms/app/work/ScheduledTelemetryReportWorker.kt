package com.tarms.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

class ScheduledTelemetryReportWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WorkerEntryPoint {
        fun settingsRepository(): SettingsRepository
        fun consentRepository(): ConsentRepository
        fun advancedManagementRepository(): AdvancedManagementRepository
        fun auditLogRepository(): AuditLogRepository
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            WorkerEntryPoint::class.java,
        )
        val settings = entryPoint.settingsRepository().settings.first()
        val consent = entryPoint.consentRepository().consentRecord.first()

        if (!consent.isAccepted || !consent.allowDiagnosticsSharing || !settings.periodicTelemetryReportEnabled) {
            return Result.success()
        }
        if (settings.backendEndpointUrl.isBlank()) {
            return Result.success()
        }

        val repo = entryPoint.advancedManagementRepository()
        val uploadResult = repo.uploadTelemetrySample()
        if (uploadResult is AppResult.Failure && uploadResult.code == "NETWORK_ERROR") {
            return Result.retry()
        }
        if (uploadResult is AppResult.Success) {
            entryPoint.auditLogRepository().append(
                category = AuditCategory.SYSTEM,
                severity = AuditSeverity.INFO,
                title = "Scheduled Telemetry Sample Uploaded",
                detail = "WorkManager uploaded owner-consented periodic device telemetry snapshot.",
            )
        }
        return Result.success()
    }
}
