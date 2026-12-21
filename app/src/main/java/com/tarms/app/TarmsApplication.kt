package com.tarms.app

import android.app.Application
import com.tarms.app.command.AndroidActionExecutor
import com.tarms.app.command.TelegramCommandPoller
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class TarmsApplication : Application() {

    @Inject
    lateinit var telegramConnectionRepository: TelegramConnectionRepository

    @Inject
    lateinit var telegramCommandPoller: TelegramCommandPoller

    @Inject
    lateinit var packageInstallOutcomeTracker: com.tarms.app.command.PackageInstallOutcomeTracker

    @Inject
    lateinit var androidActionExecutor: AndroidActionExecutor

    @Inject
    lateinit var disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        androidActionExecutor.setDisconnectHandler {
            disconnectTelegramBotUseCase()
        }
        packageInstallOutcomeTracker.startObserving { event ->
            appScope.launch {
                val msg = when (event.type) {
                    com.tarms.app.command.PendingPackageActionType.INSTALL ->
                        "[SUCCESS / INSTALL_CONFIRMED] ${event.appLabel} (${event.packageName}) was installed on the device."
                    com.tarms.app.command.PendingPackageActionType.UNINSTALL ->
                        "[SUCCESS / UNINSTALL_CONFIRMED] ${event.appLabel} (${event.packageName}) was uninstalled from the device."
                }
                telegramCommandPoller.notifyOwner(msg)
            }
        }
        appScope.launch {
            telegramConnectionRepository.initializeFromStorage()
            telegramConnectionRepository.connectionState.collect { status ->
                if (status is TelegramConnectionStatus.Connected) {
                    telegramCommandPoller.start()
                } else {
                    telegramCommandPoller.stop()
                }
            }
        }
    }
}
