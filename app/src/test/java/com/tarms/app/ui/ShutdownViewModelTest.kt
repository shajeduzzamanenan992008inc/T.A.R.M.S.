package com.tarms.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.tarms.app.presentation.ShutdownPhase
import com.tarms.app.presentation.ShutdownViewModel
import com.tarms.app.presentation.animation.TARMSAnimationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShutdownViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(store: ViewModelStore): ShutdownViewModel =
        ViewModelProvider(
            store,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ShutdownViewModel() as T
            },
        )[ShutdownViewModel::class.java]

    @Test
    fun `shutdownDurationMs and shutdownStageLabel follow TARMSAnimationEngine timing contracts`() {
        assertEquals(0, TARMSAnimationEngine.shutdownDurationMs(reducedMotion = true, durationMs = 850))
        assertEquals(850, TARMSAnimationEngine.shutdownDurationMs(reducedMotion = false, durationMs = 850))
        assertEquals(0, TARMSAnimationEngine.shutdownDurationMs(reducedMotion = false, durationMs = -50))

        assertEquals("Securing Keystore Enclave…", TARMSAnimationEngine.shutdownStageLabel(0.10f))
        assertEquals("Closing Encrypted TLS Channels…", TARMSAnimationEngine.shutdownStageLabel(0.45f))
        assertEquals("Clearing Ephemeral Buffers…", TARMSAnimationEngine.shutdownStageLabel(0.75f))
        assertEquals(
            "Custom Exit",
            TARMSAnimationEngine.shutdownStageLabel(0.95f, finalLabel = "Custom Exit"),
        )
    }

    @Test
    fun `requestShutdown progresses deterministically, ignores duplicates, and dispatches exit once`() = runTest(testDispatcher) {
        val store = ViewModelStore()
        val vm = createViewModel(store)
        try {
            assertEquals(ShutdownPhase.IDLE, vm.uiState.value.phase)
            assertFalse(vm.uiState.value.isOverlayVisible)
            assertFalse(vm.uiState.value.shouldFinishActivity)

            vm.requestShutdown(reducedMotion = false, durationMs = 160)
            runCurrent()
            assertEquals(ShutdownPhase.SHUTTING_DOWN, vm.uiState.value.phase)
            assertTrue(vm.uiState.value.isOverlayVisible)
            assertFalse(vm.uiState.value.shouldFinishActivity)

            // Mid-flight duplicate request is ignored
            advanceTimeBy(80L)
            runCurrent()
            val midProgress = vm.uiState.value.progress
            assertTrue("Expected mid-flight progress in (0, 1), got $midProgress", midProgress > 0f && midProgress < 1f)
            vm.requestShutdown(reducedMotion = false, durationMs = 5_000)
            runCurrent()
            assertEquals(ShutdownPhase.SHUTTING_DOWN, vm.uiState.value.phase)

            // Complete remaining shutdown duration
            advanceTimeBy(80L)
            runCurrent()
            assertEquals(ShutdownPhase.READY_TO_EXIT, vm.uiState.value.phase)
            assertEquals(1f, vm.uiState.value.progress, 0.001f)
            assertTrue(vm.uiState.value.shouldFinishActivity)

            // Single-exit transition
            vm.markExitDispatched()
            assertEquals(ShutdownPhase.EXIT_DISPATCHED, vm.uiState.value.phase)
            assertTrue(vm.uiState.value.isOverlayVisible)
            assertFalse(vm.uiState.value.shouldFinishActivity)

            // Subsequent requests after exit dispatch stay idempotent
            vm.requestShutdown(reducedMotion = false, durationMs = 160)
            assertEquals(ShutdownPhase.EXIT_DISPATCHED, vm.uiState.value.phase)
        } finally {
            store.clear()
            runCurrent()
        }
    }

    @Test
    fun `requestShutdown with reducedMotion completes immediately without delay`() = runTest(testDispatcher) {
        val store = ViewModelStore()
        val vm = createViewModel(store)
        try {
            vm.requestShutdown(reducedMotion = true)
            assertEquals(ShutdownPhase.READY_TO_EXIT, vm.uiState.value.phase)
            assertEquals(1f, vm.uiState.value.progress, 0.001f)
            assertTrue(vm.uiState.value.shouldFinishActivity)
        } finally {
            store.clear()
            runCurrent()
        }
    }

    @Test
    fun `clearing ViewModel cancels active shutdown coroutine cleanly without finishing`() = runTest(testDispatcher) {
        val store = ViewModelStore()
        val vm = createViewModel(store)

        vm.requestShutdown(reducedMotion = false, durationMs = 850)
        runCurrent()
        assertEquals(ShutdownPhase.SHUTTING_DOWN, vm.uiState.value.phase)

        store.clear()
        advanceTimeBy(2_000L)
        runCurrent()

        // Job was cancelled by onCleared() so phase never advances to READY_TO_EXIT
        assertEquals(ShutdownPhase.SHUTTING_DOWN, vm.uiState.value.phase)
        assertFalse(vm.uiState.value.shouldFinishActivity)
    }
}
