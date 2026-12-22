package com.tarms.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tarms.app.command.TelegramCommandPoller
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first

/**
 * Play-policy-compliant deferred recovery worker for continuous Telegram availability.
 *
 * Uses Android's standard WorkManager (`NetworkType.CONNECTED`) to re-check connection state,
 * flush persisted pending reply deliveries, and ensure the single [TelegramCommandPoller]
 * resumes after process death or transient network loss.
 *
 * No wake locks, no battery-optimization bypasses, and no duplicate pollers are created.
 * Note: Android OS Doze and OEM process limits govern exact execution cadence.
 */
class TelegramAvailabilityRecoveryWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface RecoveryEntryPoint {
        fun telegramConnectionRepository(): TelegramConnectionRepository
        fun telegramCommandPoller(): TelegramCommandPoller
    }

    override suspend fun doWork(): Result {
        return try {
            val entryPoint = EntryPointAccessors.fromApplication(
                applicationContext,
                RecoveryEntryPoint::class.java,
            )
            val repo = entryPoint.telegramConnectionRepository()
            val poller = entryPoint.telegramCommandPoller()
            repo.initializeFromStorage()
            if (repo.connectionState.first() is TelegramConnectionStatus.Connected) {
                poller.onNetworkConnectivityChanged(true)
                poller.pollOnce()
                poller.start()
            }
            Result.success()
        } catch (c: kotlinx.coroutines.CancellationException) {
            throw c
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
