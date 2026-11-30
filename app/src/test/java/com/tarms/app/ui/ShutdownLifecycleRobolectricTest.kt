package com.tarms.app.ui

import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelProvider
import com.tarms.app.presentation.MainActivity
import com.tarms.app.presentation.ShutdownPhase
import com.tarms.app.presentation.ShutdownViewModel
import com.tarms.app.presentation.animation.TarmsShutdownAnimation
import com.tarms.app.presentation.theme.TarmsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class ShutdownLifecycleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TarmsShutdownAnimation with externalProgress tracks ViewModel progress without self-finishing`() {
        var progress by mutableFloatStateOf(0.1f)
        var standaloneFinishedCount = 0

        composeRule.setContent {
            TarmsTheme {
                TarmsShutdownAnimation(
                    visible = true,
                    statusLabel = "Finalizing Shutdown…",
                    onShutdownAnimationFinished = { standaloneFinishedCount++ },
                    externalProgress = progress,
                )
            }
        }

        composeRule.onNodeWithTag("tarms_shutdown_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("Securing Keystore Enclave…").assertIsDisplayed()

        progress = 0.5f
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Closing Encrypted TLS Channels…").assertIsDisplayed()

        progress = 1.0f
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Finalizing Shutdown…").assertIsDisplayed()
        assertEquals(0, standaloneFinishedCount)
    }

    @Test
    fun `TarmsShutdownAnimation standalone mode invokes updated lambda after recomposition mid-animation`() {
        var visible by mutableStateOf(false)
        var oldLambdaCalls = 0
        var latestLambdaCalls = 0
        var useLatestLambda by mutableStateOf(false)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            TarmsTheme {
                val callback: () -> Unit = if (useLatestLambda) {
                    { latestLambdaCalls++ }
                } else {
                    { oldLambdaCalls++ }
                }
                TarmsShutdownAnimation(
                    visible = visible,
                    durationMs = 300,
                    onShutdownAnimationFinished = callback,
                )
            }
        }

        // Commit composition with visible = true so LaunchedEffect starts animateTo(300ms)
        visible = true
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.waitForIdle()
        assertEquals(0, oldLambdaCalls)
        assertEquals(0, latestLambdaCalls)

        // Swap callback mid-flight (simulating Activity/parent recomposition)
        useLatestLambda = true
        composeRule.waitForIdle()

        composeRule.mainClock.advanceTimeBy(320L)
        composeRule.waitForIdle()

        assertEquals(0, oldLambdaCalls)
        assertEquals(1, latestLambdaCalls)
    }

    @Test
    fun `MainActivity renders TarmsNavHost shutdown overlay driven by ShutdownViewModel`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val vm = ViewModelProvider(activity)[ShutdownViewModel::class.java]

        vm.requestShutdown(reducedMotion = false, durationMs = 500)
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40))

        assertTrue(vm.uiState.value.isOverlayVisible)
        assertEquals(ShutdownPhase.SHUTTING_DOWN, vm.uiState.value.phase)
        assertFalse(activity.isFinishing)

        // Drive past completion and ensure Activity finishes once cleanly
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600))
        assertTrue(activity.isFinishing)
        assertEquals(ShutdownPhase.EXIT_DISPATCHED, vm.uiState.value.phase)
    }

    @Test
    fun `MainActivity completes ViewModel-scoped shutdown even when backgrounded to CREATED`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val vm = ViewModelProvider(activity)[ShutdownViewModel::class.java]

        vm.requestShutdown(reducedMotion = false, durationMs = 96)
        assertEquals(ShutdownPhase.SHUTTING_DOWN, vm.uiState.value.phase)

        controller.pause().stop()
        assertFalse(activity.isFinishing)

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200))

        assertTrue("Activity should finish once ViewModel completes shutdown even while stopped", activity.isFinishing)
        assertEquals(ShutdownPhase.EXIT_DISPATCHED, vm.uiState.value.phase)
    }

    @Test
    fun `MainActivity preserves in-flight shutdown across configuration recreation`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val initialVm = ViewModelProvider(controller.get())[ShutdownViewModel::class.java]

        initialVm.requestShutdown(reducedMotion = false, durationMs = 200)
        assertEquals(ShutdownPhase.SHUTTING_DOWN, initialVm.uiState.value.phase)

        controller.recreate()
        val recreatedActivity = controller.get()
        val recreatedVm = ViewModelProvider(recreatedActivity)[ShutdownViewModel::class.java]

        assertTrue(recreatedVm.uiState.value.isOverlayVisible)
        assertEquals(ShutdownPhase.SHUTTING_DOWN, recreatedVm.uiState.value.phase)

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350))

        assertTrue("Recreated activity should finish once preserved shutdown completes", recreatedActivity.isFinishing)
        assertEquals(ShutdownPhase.EXIT_DISPATCHED, recreatedVm.uiState.value.phase)
    }
}
