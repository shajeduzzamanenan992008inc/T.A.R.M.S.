package com.tarms.app.control.delivery

import com.tarms.app.networking.dto.RemoteCommandDto
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-process event bus forwarding commands delivered during backend heartbeats
 * to [TelegramCommandCoordinator] without coupling [DefaultPairingRepository]
 * directly to Android device controllers or AI translation.
 */
@Singleton
class BackendDeliveredCommandBus @Inject constructor() {
    private val commandsFlow = MutableSharedFlow<List<RemoteCommandDto>>(extraBufferCapacity = 32)
    val deliveredCommands: SharedFlow<List<RemoteCommandDto>> = commandsFlow.asSharedFlow()

    fun publish(commands: List<RemoteCommandDto>) {
        if (commands.isNotEmpty()) {
            commandsFlow.tryEmit(commands)
        }
    }
}
