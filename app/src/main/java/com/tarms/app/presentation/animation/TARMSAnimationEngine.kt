package com.tarms.app.presentation.animation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut

/**
 * Unified T.A.R.M.S. motion and 5-second transition specification engine.
 *
 * Centralizes [AnimationSpec] and [TweenSpec] constants so startup (splash) and shutdown
 * sequences stay strictly synchronized across controllers, ViewModels, and Compose UI layers.
 */
object TARMSAnimationEngine {

    // Standard 5-second transition durations for startup and shutdown controllers
    const val TRANSITION_DURATION_5S_MS: Int = 5_000
    const val TRANSITION_DURATION_5S_LONG: Long = 5_000L
    const val STARTUP_DURATION_MS: Int = TRANSITION_DURATION_5S_MS
    const val SHUTDOWN_DURATION_MS: Int = TRANSITION_DURATION_5S_MS

    // Responsive UI interaction & navigation timings (Phase 4 motion refinement)
    const val BUTTON_PRESS_MS: Int = 140
    const val STATE_TRANSITION_MS: Int = 220
    const val NAVIGATION_MS: Int = 280
    const val CARD_ENTRANCE_MS: Int = 300
    const val FAST_MS: Int = 160
    const val MEDIUM_MS: Int = 260
    const val SLOW_MS: Int = 360
    const val STARTUP_EXIT_MS: Int = 240
    const val STAGGER_STEP_MS: Int = 35
    const val MAX_STAGGER_INDEX: Int = 6
    const val SPLASH_HOLD_MS: Long = TRANSITION_DURATION_5S_LONG
    const val SPLASH_REVEAL_MS: Int = 520
    const val SHUTDOWN_INTERACTIVE_MS: Int = TRANSITION_DURATION_5S_MS

    val EaseOut: Easing = FastOutSlowInEasing

    // Unified 5-second AnimationSpec constants using tween(5000) (retained for explicit 5s controller sequences)
    val StartupTweenSpec: TweenSpec<Float> = tween(
        durationMillis = 5000,
        easing = FastOutSlowInEasing,
    )

    val StartupLinearTweenSpec: TweenSpec<Float> = tween(
        durationMillis = 5000,
        easing = LinearEasing,
    )

    val StartupAlphaAnimationSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = 5000,
        easing = FastOutSlowInEasing,
    )

    val StartupScaleAnimationSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = 5000,
        easing = FastOutSlowInEasing,
    )

    val StartupProgressAnimationSpec: AnimationSpec<Float> = tween(
        durationMillis = 5000,
        easing = LinearEasing,
    )

    // Responsive splash reveal & progress specs (prevents multi-second launch blocking)
    val SplashRevealAlphaSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = SPLASH_REVEAL_MS,
        easing = FastOutSlowInEasing,
    )

    val SplashRevealScaleSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = SPLASH_REVEAL_MS,
        easing = FastOutSlowInEasing,
    )

    val SplashProgressAnimationSpec: AnimationSpec<Float> = tween(
        durationMillis = TRANSITION_DURATION_5S_MS,
        easing = LinearEasing,
    )

    val ShutdownTweenSpec: TweenSpec<Float> = tween(
        durationMillis = 5000,
        easing = LinearEasing,
    )

    val ShutdownEaseTweenSpec: TweenSpec<Float> = tween(
        durationMillis = 5000,
        easing = FastOutSlowInEasing,
    )

    val ShutdownAlphaAnimationSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = 5000,
        easing = FastOutSlowInEasing,
    )

    val ShutdownScaleAnimationSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = 5000,
        easing = FastOutSlowInEasing,
    )

    val ShutdownProgressAnimationSpec: AnimationSpec<Float> = tween(
        durationMillis = 5000,
        easing = LinearEasing,
    )

    val InstantSpec: FiniteAnimationSpec<Float> = tween(durationMillis = 0)

    // Interactive spring specs
    val SnappySpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMedium,
    )

    val GentleSpring = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = Spring.StiffnessMediumLow,
    )

    val PressSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessHigh,
    )

    fun startupTransitionSpec(reducedMotion: Boolean): AnimationSpec<Float> =
        if (reducedMotion) InstantSpec else SplashProgressAnimationSpec

    fun shutdownTransitionSpec(
        reducedMotion: Boolean,
        durationMs: Int = SHUTDOWN_DURATION_MS,
    ): AnimationSpec<Float> = when {
        reducedMotion -> InstantSpec
        durationMs == SHUTDOWN_DURATION_MS -> ShutdownTweenSpec
        else -> tween(durationMillis = durationMs, easing = LinearEasing)
    }

    fun startupEnterTransition(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            EnterTransition.None
        } else {
            fadeIn(
                animationSpec = SplashRevealAlphaSpec,
                initialAlpha = 0.15f,
            ) + scaleIn(
                animationSpec = SplashRevealScaleSpec,
                initialScale = 0.90f,
            )
        }

    fun startupExitTransition(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) {
            ExitTransition.None
        } else {
            fadeOut(tween(STARTUP_EXIT_MS)) +
                scaleOut(tween(STARTUP_EXIT_MS), targetScale = 1.03f)
        }

    fun shutdownEnterTransition(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) EnterTransition.None else fadeIn(tween(STATE_TRANSITION_MS))

    fun shutdownExitTransition(reducedMotion: Boolean): ExitTransition =
        if (reducedMotion) ExitTransition.None else fadeOut(tween(STATE_TRANSITION_MS))
}
