package com.tarms.app.control.controllers

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_BACK
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_HOME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_INPUT_TEXT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_OPEN_ELEMENT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SCROLL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SWIPE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_TAP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LOCK_DEVICE
import com.tarms.app.intelligence.StructuredCommand
import com.tarms.app.service.TarmsAccessibilityBridge
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface AccessibilityController {
    fun isServiceEnabled(): Boolean
    fun openAccessibilitySettingsIntent(): Intent
    suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult
}

@Singleton
class AndroidAccessibilityController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val timeProvider: TimeProvider,
) : AccessibilityController {

    override fun isServiceEnabled(): Boolean = TarmsAccessibilityBridge.isServiceEnabled(context)

    override fun openAccessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        if (!isServiceEnabled()) {
            val opened = runCatching {
                context.startActivity(openAccessibilitySettingsIntent())
                true
            }.getOrDefault(false)
            return ActionExecutionResult(
                commandId = commandId,
                actionId = command.actionId,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = if (opened) {
                    "T.A.R.M.S. Accessibility Service is disabled. Opened Android Accessibility Settings for explicit owner activation."
                } else {
                    "T.A.R.M.S. Accessibility Service is disabled. Enable it in Android Settings > Accessibility."
                },
                errorCode = "ACCESSIBILITY_SERVICE_DISABLED",
                userActionHint = "Enable T.A.R.M.S. Command Accessibility in Android Settings > Accessibility.",
                executedAtEpochMs = now,
            )
        }

        val outcome: Result<String> = when (command.actionId) {
            ACTION_ACCESSIBILITY_TAP -> {
                val x = command.parameters["x"]?.toFloatOrNull() ?: 0f
                val y = command.parameters["y"]?.toFloatOrNull() ?: 0f
                TarmsAccessibilityBridge.tap(x, y).map { "Dispatched accessibility tap at (${x.toInt()}, ${y.toInt()})." }
            }
            ACTION_ACCESSIBILITY_SWIPE -> {
                val x1 = command.parameters["start_x"]?.toFloatOrNull() ?: 0f
                val y1 = command.parameters["start_y"]?.toFloatOrNull() ?: 0f
                val x2 = command.parameters["end_x"]?.toFloatOrNull() ?: 0f
                val y2 = command.parameters["end_y"]?.toFloatOrNull() ?: 0f
                TarmsAccessibilityBridge.swipe(x1, y1, x2, y2).map {
                    "Dispatched accessibility swipe (${x1.toInt()},${y1.toInt()}) -> (${x2.toInt()},${y2.toInt()})."
                }
            }
            ACTION_ACCESSIBILITY_SCROLL -> {
                val dir = command.parameters["direction"].orEmpty().ifBlank { "down" }
                TarmsAccessibilityBridge.scroll(dir).map { "Performed accessibility scroll ($dir)." }
            }
            ACTION_ACCESSIBILITY_BACK -> {
                TarmsAccessibilityBridge.performBack().map { "Performed global Back navigation." }
            }
            ACTION_ACCESSIBILITY_HOME -> {
                TarmsAccessibilityBridge.performHome().map { "Performed global Home navigation." }
            }
            ACTION_ACCESSIBILITY_OPEN_ELEMENT -> {
                val label = command.parameters["label"].orEmpty()
                TarmsAccessibilityBridge.openElementByLabel(label).map { "Activated visible UI element '$label'." }
            }
            ACTION_ACCESSIBILITY_INPUT_TEXT -> {
                val text = command.parameters["text"].orEmpty()
                TarmsAccessibilityBridge.enterTextInFocusedField(text).map { "Entered text (${text.length} chars) into focused field." }
            }
            ACTION_LOCK_DEVICE -> {
                TarmsAccessibilityBridge.performLockScreen().map { "Locked device screen via official Accessibility GLOBAL_ACTION_LOCK_SCREEN." }
            }
            else -> Result.failure(IllegalArgumentException("Unsupported accessibility action ${command.actionId}."))
        }

        return outcome.fold(
            onSuccess = { msg ->
                ActionExecutionResult(
                    commandId = commandId,
                    actionId = command.actionId,
                    status = ActionExecutionStatus.SUCCESS,
                    summary = msg,
                    executedAtEpochMs = now,
                )
            },
            onFailure = { err ->
                val msg = err.message ?: "Accessibility action failed."
                val status = when {
                    msg.contains("ACCESSIBILITY_NOT_ENABLED") -> ActionExecutionStatus.NEEDS_USER_ACTION
                    err is UnsupportedOperationException -> ActionExecutionStatus.UNSUPPORTED
                    err is SecurityException -> ActionExecutionStatus.REJECTED
                    else -> ActionExecutionStatus.FAILED
                }
                ActionExecutionResult(
                    commandId = commandId,
                    actionId = command.actionId,
                    status = status,
                    summary = msg,
                    errorCode = when (status) {
                        ActionExecutionStatus.NEEDS_USER_ACTION -> "ACCESSIBILITY_SERVICE_DISABLED"
                        ActionExecutionStatus.UNSUPPORTED -> "ANDROID_SDK_UNSUPPORTED"
                        ActionExecutionStatus.REJECTED -> "PROTECTED_UI_BLOCKED"
                        else -> "ACCESSIBILITY_ACTION_FAILED"
                    },
                    executedAtEpochMs = now,
                )
            },
        )
    }
}
