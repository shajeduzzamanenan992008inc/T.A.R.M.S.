package com.tarms.app.control.controllers

import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_START_SCREEN_SHARE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_STOP_SCREEN_SHARE
import com.tarms.app.intelligence.StructuredCommand
import com.tarms.app.service.ScreenShareController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

interface ScreenSessionController {
    val pendingScreenSharePrompt: StateFlow<Boolean>
    fun clearPendingPrompt()
    suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult
}

/**
 * Coordinates official MediaProjection screen sharing consent & foreground stop control.
 * Screen content is NEVER sent to the AI translator.
 */
@Singleton
class AndroidScreenSessionController @Inject constructor(
    private val screenShareController: ScreenShareController,
    private val timeProvider: TimeProvider,
) : ScreenSessionController {

    private val pendingPromptState = MutableStateFlow(false)
    override val pendingScreenSharePrompt: StateFlow<Boolean> = pendingPromptState.asStateFlow()

    override fun clearPendingPrompt() {
        pendingPromptState.value = false
    }

    override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        return when (command.actionId) {
            ACTION_START_SCREEN_SHARE -> {
                if (screenShareController.state.value.isSharing) {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_START_SCREEN_SHARE,
                        status = ActionExecutionStatus.SUCCESS,
                        summary = "Guided MediaProjection screen share is already active with persistent foreground notification.",
                        executedAtEpochMs = now,
                    )
                } else {
                    pendingPromptState.value = true
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_START_SCREEN_SHARE,
                        status = ActionExecutionStatus.NEEDS_USER_ACTION,
                        summary = "Guided screen share requires interactive Android MediaProjection consent on the device.",
                        errorCode = "MEDIA_PROJECTION_CONSENT_REQUIRED",
                        userActionHint = "Open T.A.R.M.S. Session or AI Control Center and approve Android's screen capture dialog.",
                        executedAtEpochMs = now,
                    )
                }
            }

            ACTION_STOP_SCREEN_SHARE -> {
                val wasSharing = screenShareController.state.value.isSharing
                screenShareController.stopSharing("Stopped via owner command")
                pendingPromptState.value = false
                ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_STOP_SCREEN_SHARE,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = if (wasSharing) {
                        "Guided screen share stopped immediately and foreground service terminated."
                    } else {
                        "Guided screen share is already inactive."
                    },
                    executedAtEpochMs = now,
                )
            }

            else -> ActionExecutionResult(
                commandId = commandId,
                actionId = command.actionId,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "Unsupported screen action '${command.actionId}'.",
                errorCode = "UNSUPPORTED_ACTION",
                executedAtEpochMs = now,
            )
        }
    }
}
