package com.tarms.app

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.tarms.app.command.AndroidActionExecutor
import com.tarms.app.command.TelegramCommandPoller
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase
import com.tarms.app.work.TarmsWorkScheduler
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
    lateinit var workScheduler: TarmsWorkScheduler

    @Inject
    lateinit var packageInstallOutcomeTracker: com.tarms.app.command.PackageInstallOutcomeTracker

    @Inject
    lateinit var androidActionExecutor: AndroidActionExecutor

    @Inject
    lateinit var disconnectTelegramBotUseCase: DisconnectTelegramBotUseCase

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var networkCallbackRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            telegramCommandPoller.onNetworkConnectivityChanged(true)
        }

        override fun onLost(network: Network) {
            telegramCommandPoller.onNetworkConnectivityChanged(hasValidatedInternet())
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            telegramCommandPoller.onNetworkConnectivityChanged(online)
        }
    }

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
                    registerNetworkObserver()
                    runCatching { workScheduler.updateTelegramRecoverySchedule(true) }
                    telegramCommandPoller.start()
                } else {
                    unregisterNetworkObserver()
                    runCatching { workScheduler.updateTelegramRecoverySchedule(false) }
                    telegramCommandPoller.stop()
                }
            }
        }
    }

    private fun registerNetworkObserver() {
        if (networkCallbackRegistered) return
        runCatching {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, networkCallback)
            networkCallbackRegistered = true
            telegramCommandPoller.onNetworkConnectivityChanged(hasValidatedInternet())
        }
    }

    private fun unregisterNetworkObserver() {
        if (!networkCallbackRegistered) return
        runCatching {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            cm.unregisterNetworkCallback(networkCallback)
        }
        networkCallbackRegistered = false
    }

    private fun hasValidatedInternet(): Boolean = runCatching {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)
}
