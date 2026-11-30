package com.tarms.app.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.presentation.animation.TARMSAnimationEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ShutdownPhase {
    IDLE,
    SHUTTING_DOWN,
    READY_TO_EXIT,
    EXIT_DISPATCHED,
}

data class ShutdownUiState(
    val phase: ShutdownPhase = ShutdownPhase.IDLE,
    val progress: Float = 0f,
    val stageLabel: String = TARMSAnimationEngine.shutdownStageLabel(0f),
) {
    val isOverlayVisible: Boolean
        get() = phase != ShutdownPhase.IDLE

    val shouldFinishActivity: Boolean
        get() = phase == ShutdownPhase.READY_TO_EXIT
}

/**
 * Activity-scoped ViewModel managing the T.A.R.M.S. shutdown sequence lifecycle.
 *
 * Keeping shutdown state and timing inside [viewModelScope] prevents:
 * - Config changes (e.g. rotation) resetting an in-flight shutdown back to interactive UI.
 * - Backgrounding stalling Compose frame clocks and leaving a stuck shutdown overlay on resume.
 * - Unbounded coroutines or Activity lambda references leaking past [onCleared].
 */
@HiltViewModel
class ShutdownViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(ShutdownUiState())
    val uiState: StateFlow<ShutdownUiState> = _uiState.asStateFlow()

    private var shutdownJob: Job? = null

    fun requestShutdown(
        reducedMotion: Boolean,
        durationMs: Int = TARMSAnimationEngine.SHUTDOWN_INTERACTIVE_MS,
        finalLabel: String = "Shutting down T.A.R.M.S. Control Center…",
    ) {
        if (_uiState.value.phase != ShutdownPhase.IDLE) return

        val totalDurationMs = TARMSAnimationEngine.shutdownDurationMs(
            reducedMotion = reducedMotion,
            durationMs = durationMs,
        )
        if (totalDurationMs == 0) {
            _uiState.value = ShutdownUiState(
                phase = ShutdownPhase.READY_TO_EXIT,
                progress = 1f,
                stageLabel = TARMSAnimationEngine.shutdownStageLabel(1f, finalLabel),
            )
            return
        }

        _uiState.value = ShutdownUiState(
            phase = ShutdownPhase.SHUTTING_DOWN,
            progress = 0f,
            stageLabel = TARMSAnimationEngine.shutdownStageLabel(0f, finalLabel),
        )

        shutdownJob = viewModelScope.launch {
            var elapsedMs = 0L
            val targetMs = totalDurationMs.toLong()
            while (isActive && elapsedMs < targetMs) {
                val stepMs = minOf(TARMSAnimationEngine.SHUTDOWN_STEP_MS, targetMs - elapsedMs)
                delay(stepMs)
                elapsedMs += stepMs
                val fraction = (elapsedMs.toFloat() / targetMs.toFloat()).coerceIn(0f, 1f)
                val finished = elapsedMs >= targetMs
                _uiState.value = ShutdownUiState(
                    phase = if (finished) ShutdownPhase.READY_TO_EXIT else ShutdownPhase.SHUTTING_DOWN,
                    progress = fraction,
                    stageLabel = TARMSAnimationEngine.shutdownStageLabel(fraction, finalLabel),
                )
            }
        }
    }

    fun markExitDispatched() {
        val current = _uiState.value
        if (current.phase == ShutdownPhase.READY_TO_EXIT || current.phase == ShutdownPhase.SHUTTING_DOWN) {
            shutdownJob?.cancel()
            shutdownJob = null
            _uiState.value = current.copy(
                phase = ShutdownPhase.EXIT_DISPATCHED,
                progress = 1f,
            )
        }
    }

    override fun onCleared() {
        shutdownJob?.cancel()
        shutdownJob = null
        super.onCleared()
    }
}
