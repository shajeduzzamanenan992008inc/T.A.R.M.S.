package com.tarms.app

import android.app.Application
import com.tarms.app.command.TelegramCommandPoller
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.TelegramConnectionRepository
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

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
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
