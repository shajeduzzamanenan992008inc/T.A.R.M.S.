package com.tarms.app.presentation.animation

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tarms.app.R
import com.tarms.app.presentation.theme.LocalTarmsColors
import com.tarms.app.presentation.theme.TARMSColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

object TarmsMotion {
    const val BUTTON_PRESS_MS = TARMSAnimationEngine.BUTTON_PRESS_MS
    const val STATE_TRANSITION_MS = TARMSAnimationEngine.STATE_TRANSITION_MS
    const val NAVIGATION_MS = TARMSAnimationEngine.NAVIGATION_MS
    const val CARD_ENTRANCE_MS = TARMSAnimationEngine.CARD_ENTRANCE_MS
    const val FAST_MS = TARMSAnimationEngine.FAST_MS
    const val MEDIUM_MS = TARMSAnimationEngine.MEDIUM_MS
    const val SLOW_MS = TARMSAnimationEngine.SLOW_MS
    const val STARTUP_REVEAL_MS = TARMSAnimationEngine.SPLASH_REVEAL_MS
    const val STARTUP_EXIT_MS = TARMSAnimationEngine.STARTUP_EXIT_MS
    const val STARTUP_DURATION_MS = TARMSAnimationEngine.STARTUP_DURATION_MS
    const val SHUTDOWN_DURATION_MS = TARMSAnimationEngine.SHUTDOWN_DURATION_MS
    const val SHUTDOWN_INTERACTIVE_MS = TARMSAnimationEngine.SHUTDOWN_INTERACTIVE_MS
    const val STAGGER_STEP_MS = TARMSAnimationEngine.STAGGER_STEP_MS
    const val MAX_STAGGER_INDEX = TARMSAnimationEngine.MAX_STAGGER_INDEX

    val StartupTweenSpec = TARMSAnimationEngine.StartupTweenSpec
    val ShutdownTweenSpec = TARMSAnimationEngine.ShutdownTweenSpec
    val SnappySpring = TARMSAnimationEngine.SnappySpring
    val GentleSpring = TARMSAnimationEngine.GentleSpring
    val PressSpring = TARMSAnimationEngine.PressSpring
    val EaseOut = TARMSAnimationEngine.EaseOut
}

@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Tracks whether the host lifecycle is at least [Lifecycle.State.STARTED] so infinite
 * ambient animations automatically suspend when the app moves into the background.
 */
@Composable
fun rememberIsLifecycleStarted(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return isStarted
}

fun Modifier.tarmsStaggeredEntrance(
    index: Int,
    visible: Boolean = true,
): Modifier = composed {
    val reducedMotion = rememberReducedMotionEnabled()
    val skipDelay = reducedMotion || index > TarmsMotion.MAX_STAGGER_INDEX
    var revealed by remember(visible, skipDelay) {
        mutableStateOf(skipDelay || (visible && index == 0))
    }

    LaunchedEffect(visible, index, skipDelay) {
        if (skipDelay) {
            revealed = visible
        } else if (visible) {
            delay((index * TarmsMotion.STAGGER_STEP_MS).toLong())
            revealed = true
        } else {
            revealed = false
        }
    }

    val alphaState = animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = if (skipDelay) tween(0) else tween(TarmsMotion.CARD_ENTRANCE_MS, easing = TarmsMotion.EaseOut),
        label = "staggerAlpha",
    )
    val offsetYState = animateFloatAsState(
        targetValue = if (revealed || skipDelay) 0f else 18f,
        animationSpec = if (skipDelay) tween(0) else TarmsMotion.GentleSpring,
        label = "staggerOffsetY",
    )

    this.graphicsLayer {
        this.alpha = alphaState.value
        this.translationY = offsetYState.value
    }
}

fun Modifier.tarmsPressableScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.974f,
): Modifier = composed {
    val reducedMotion = rememberReducedMotionEnabled()
    var pressed by remember { mutableStateOf(false) }

    LaunchedEffect(enabled, reducedMotion) {
        if (!enabled || reducedMotion) {
            pressed = false
        }
    }

    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = if (reducedMotion) tween(0) else tween(TarmsMotion.BUTTON_PRESS_MS, easing = TarmsMotion.EaseOut),
        label = "pressScale",
    )
    this
        .pointerInput(enabled, reducedMotion) {
            if (enabled && !reducedMotion) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scaleState.value
            scaleY = scaleState.value
        }
}

object TarmsNavTransitions {
    fun enter(reducedMotion: Boolean): AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        if (reducedMotion) {
            EnterTransition.None
        } else {
            fadeIn(tween(TarmsMotion.NAVIGATION_MS, easing = TarmsMotion.EaseOut)) +
                slideInHorizontally(tween(TarmsMotion.NAVIGATION_MS, easing = TarmsMotion.EaseOut)) { it / 16 }
        }
    }

    fun exit(reducedMotion: Boolean): AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        if (reducedMotion) {
            ExitTransition.None
        } else {
            fadeOut(tween(TarmsMotion.FAST_MS)) +
                slideOutHorizontally(tween(TarmsMotion.NAVIGATION_MS)) { -it / 20 }
        }
    }

    fun popEnter(reducedMotion: Boolean): AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        if (reducedMotion) {
            EnterTransition.None
        } else {
            fadeIn(tween(TarmsMotion.NAVIGATION_MS, easing = TarmsMotion.EaseOut)) +
                slideInHorizontally(tween(TarmsMotion.NAVIGATION_MS, easing = TarmsMotion.EaseOut)) { -it / 16 }
        }
    }

    fun popExit(reducedMotion: Boolean): AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        if (reducedMotion) {
            ExitTransition.None
        } else {
            fadeOut(tween(TarmsMotion.FAST_MS)) +
                slideOutHorizontally(tween(TarmsMotion.NAVIGATION_MS)) { it / 16 }
        }
    }

    fun modalEnter(reducedMotion: Boolean): EnterTransition =
        if (reducedMotion) {
            EnterTransition.None
        } else {
            fadeIn(tween(TarmsMotion.FAST_MS)) + scaleIn(tween(TarmsMotion.STATE_TRANSITION_MS), initialScale = 0.95f)
        }
}

/**
 * Animated orbital emblem derived directly from assets/logo.svg rings and T.A.R.M.S. core emblem.
 * Reads animated [State] values exclusively inside draw/graphicsLayer phases to eliminate 60fps recomposition.
 */
@Composable
fun TarmsAnimatedEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    animate: Boolean = true,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val isLifecycleStarted = rememberIsLifecycleStarted()
    val shouldAnimate = animate && !reducedMotion && isLifecycleStarted
    val extended = LocalTarmsColors.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val success = extended.success

    val rotationOuterState: State<Float>
    val rotationInnerState: State<Float>
    val pulseScaleState: State<Float>

    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "tarmsEmblem")
        rotationOuterState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "outerRing",
        )
        rotationInnerState = infinite.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing)),
            label = "innerRing",
        )
        pulseScaleState = infinite.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(2200, easing = TarmsMotion.EaseOut), RepeatMode.Reverse),
            label = "emblemPulse",
        )
    } else {
        rotationOuterState = remember { mutableFloatStateOf(24f) }
        rotationInnerState = remember { mutableFloatStateOf(-18f) }
        pulseScaleState = remember { mutableFloatStateOf(1f) }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val pulseScale = pulseScaleState.value

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.16f * pulseScale),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )

            rotate(degrees = rotationOuterState.value, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            primary.copy(alpha = 0.85f),
                            secondary.copy(alpha = 0.35f),
                            success.copy(alpha = 0.75f),
                            Color.Transparent,
                        ),
                        center = center,
                    ),
                    startAngle = 0f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.92f),
                    size = Size(radius * 1.84f, radius * 1.84f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            rotate(degrees = rotationInnerState.value, pivot = center) {
                drawCircle(
                    color = primary.copy(alpha = 0.28f),
                    radius = radius * 0.78f,
                    center = center,
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f)),
                    ),
                )
            }
        }

        Image(
            painter = painterResource(id = R.drawable.tarms_logo_emblem),
            contentDescription = stringResource(R.string.cd_brand_shield),
            modifier = Modifier
                .size(size * 0.68f)
                .graphicsLayer {
                    val s = pulseScaleState.value
                    scaleX = s
                    scaleY = s
                },
        )
    }
}

/**
 * Tactical telemetry radar sweep inspired by assets/radar.svg.
 * Suspends ticker automatically when lifecycle is paused/stopped or reduced motion is enabled.
 */
@Composable
fun TarmsRadarSweep(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val isLifecycleStarted = rememberIsLifecycleStarted()
    val sweepAngleState: State<Float>
    val pingRadiusFractionState: State<Float>

    if (active && !reducedMotion && isLifecycleStarted) {
        val infinite = rememberInfiniteTransition(label = "radarSweep")
        sweepAngleState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
            label = "radarAngle",
        )
        pingRadiusFractionState = infinite.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = TarmsMotion.EaseOut)),
            label = "radarPing",
        )
    } else {
        sweepAngleState = remember { mutableFloatStateOf(42f) }
        pingRadiusFractionState = remember { mutableFloatStateOf(0.55f) }
    }

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        listOf(0.32f, 0.62f, 0.92f).forEach { factor ->
            drawCircle(
                color = accentColor.copy(alpha = 0.18f),
                radius = radius * factor,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Crosshairs
        drawLine(
            color = accentColor.copy(alpha = 0.14f),
            start = Offset(center.x - radius * 0.92f, center.y),
            end = Offset(center.x + radius * 0.92f, center.y),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = accentColor.copy(alpha = 0.14f),
            start = Offset(center.x, center.y - radius * 0.92f),
            end = Offset(center.x, center.y + radius * 0.92f),
            strokeWidth = 1.dp.toPx(),
        )

        if (active) {
            rotate(degrees = sweepAngleState.value, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to accentColor.copy(alpha = 0.42f),
                        center = center,
                    ),
                    startAngle = 0f,
                    sweepAngle = 72f,
                    useCenter = true,
                    topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.92f),
                    size = Size(radius * 1.84f, radius * 1.84f),
                )
                drawLine(
                    color = accentColor.copy(alpha = 0.8f),
                    start = center,
                    end = Offset(center.x + radius * 0.92f, center.y),
                    strokeWidth = 1.6.dp.toPx(),
                )
            }
            val pingFraction = pingRadiusFractionState.value
            drawCircle(
                color = accentColor.copy(alpha = (1f - pingFraction) * 0.45f),
                radius = radius * 0.90f * pingFraction,
                center = center,
                style = Stroke(width = 1.4.dp.toPx()),
            )
        }

        // Core center beacon
        drawCircle(
            color = accentColor,
            radius = 3.5.dp.toPx(),
            center = center,
        )
    }
}

/**
 * Animated signal divider line inspired by assets/divider-pulse.svg.
 */
@Composable
fun TarmsPulseDivider(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val isLifecycleStarted = rememberIsLifecycleStarted()
    val progressState: State<Float> = if (!reducedMotion && isLifecycleStarted) {
        val infinite = rememberInfiniteTransition(label = "pulseDivider")
        infinite.animateFloat(
            initialValue = -0.15f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
            label = "pulseX",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp),
    ) {
        val midY = size.height / 2f
        val progress = progressState.value
        drawLine(
            color = accentColor.copy(alpha = 0.16f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx(),
        )
        val highlightStart = (progress - 0.18f) * size.width
        val highlightEnd = (progress + 0.18f) * size.width
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.9f), Color.Transparent),
                startX = highlightStart,
                endX = highlightEnd,
            ),
            start = Offset(highlightStart.coerceAtLeast(0f), midY),
            end = Offset(highlightEnd.coerceAtMost(size.width), midY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Animated Telegram <-> Device TLS relay bridge visualization inspired by assets/telegram-chat.svg & architecture.svg.
 */
@Composable
fun TarmsTelegramBridgeVisual(
    isConnected: Boolean,
    isConnecting: Boolean,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val isLifecycleStarted = rememberIsLifecycleStarted()
    val extended = LocalTarmsColors.current
    val accent = when {
        isConnected -> extended.success
        isConnecting -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }

    val packetProgressState: State<Float> = if ((isConnected || isConnecting) && !reducedMotion && isLifecycleStarted) {
        val infinite = rememberInfiniteTransition(label = "bridgeRelay")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
            label = "packetProgress",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
    ) {
        val cy = size.height / 2f
        val leftX = 28.dp.toPx()
        val rightX = size.width - 28.dp.toPx()
        val midX = size.width / 2f
        val packetProgress = packetProgressState.value

        // Dashed encrypted channel
        drawLine(
            color = accent.copy(alpha = 0.35f),
            start = Offset(leftX, cy),
            end = Offset(rightX, cy),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
        )

        // Flowing packet pulse when active
        if (isConnected || isConnecting) {
            val px = leftX + (rightX - leftX) * packetProgress
            drawCircle(
                color = accent.copy(alpha = 0.25f),
                radius = 9.dp.toPx(),
                center = Offset(px, cy),
            )
            drawCircle(
                color = accent,
                radius = 4.dp.toPx(),
                center = Offset(px, cy),
            )
        }

        // Left node (Device)
        drawRoundRect(
            color = accent.copy(alpha = 0.16f),
            topLeft = Offset(leftX - 18.dp.toPx(), cy - 16.dp.toPx()),
            size = Size(36.dp.toPx(), 32.dp.toPx()),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(leftX - 18.dp.toPx(), cy - 16.dp.toPx()),
            size = Size(36.dp.toPx(), 32.dp.toPx()),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx()),
        )

        // Center TLS Shield Node
        val shieldRadius = 15.dp.toPx()
        drawCircle(
            color = accent.copy(alpha = 0.14f),
            radius = shieldRadius,
            center = Offset(midX, cy),
        )
        drawCircle(
            color = accent.copy(alpha = 0.7f),
            radius = shieldRadius,
            center = Offset(midX, cy),
            style = Stroke(width = 1.4.dp.toPx()),
        )

        // Right node (Telegram Bot)
        drawCircle(
            color = accent.copy(alpha = 0.16f),
            radius = 17.dp.toPx(),
            center = Offset(rightX, cy),
        )
        drawCircle(
            color = accent,
            radius = 17.dp.toPx(),
            center = Offset(rightX, cy),
            style = Stroke(width = 1.6.dp.toPx()),
        )

        // Subtle orbit dot on right node
        val angleRad = Math.toRadians((packetProgress * 360.0))
        drawCircle(
            color = accent,
            radius = 2.5.dp.toPx(),
            center = Offset(
                rightX + (17.dp.toPx() * cos(angleRad)).toFloat(),
                cy + (17.dp.toPx() * sin(angleRad)).toFloat(),
            ),
        )
    }
}

/**
 * Four-stage encrypted control topology diagram derived directly from assets/architecture.svg:
 * Operator -> Bot API -> Backend Core -> Android Device.
 */
@Composable
fun TarmsArchitectureFlowVisual(
    backendConfigured: Boolean,
    telegramConnected: Boolean,
    sessionActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val isLifecycleStarted = rememberIsLifecycleStarted()
    val extended = LocalTarmsColors.current
    val primary = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val activeAccent = when {
        sessionActive -> extended.success
        telegramConnected || backendConfigured -> primary
        else -> MaterialTheme.colorScheme.secondary
    }

    val pulseProgressState: State<Float> = if ((telegramConnected || backendConfigured || sessionActive) && !reducedMotion && isLifecycleStarted) {
        val infinite = rememberInfiniteTransition(label = "archFlow")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
            label = "archPacket",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tarms_architecture_flow_visual"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            val cy = size.height / 2f
            val horizontalPad = 24.dp.toPx()
            val span = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
            val xs = listOf(0f, 0.333f, 0.666f, 1f).map { horizontalPad + span * it }
            val activeNodes = listOf(
                true,
                telegramConnected,
                backendConfigured,
                sessionActive || (telegramConnected && backendConfigured),
            )

            // Connecting TLS link lines
            drawLine(
                color = primary.copy(alpha = 0.25f),
                start = Offset(xs.first(), cy),
                end = Offset(xs.last(), cy),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
            )

            if (telegramConnected || backendConfigured || sessionActive) {
                val px = xs.first() + (xs.last() - xs.first()) * pulseProgressState.value
                drawCircle(
                    color = activeAccent.copy(alpha = 0.24f),
                    radius = 7.dp.toPx(),
                    center = Offset(px, cy),
                )
                drawCircle(
                    color = activeAccent,
                    radius = 3.dp.toPx(),
                    center = Offset(px, cy),
                )
            }

            xs.forEachIndexed { idx, x ->
                val nodeColor = if (activeNodes[idx]) activeAccent else outlineColor
                val boxSize = 26.dp.toPx()
                drawRoundRect(
                    color = nodeColor.copy(alpha = 0.16f),
                    topLeft = Offset(x - boxSize / 2f, cy - boxSize / 2f),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                )
                drawRoundRect(
                    color = nodeColor,
                    topLeft = Offset(x - boxSize / 2f, cy - boxSize / 2f),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawCircle(
                    color = nodeColor,
                    radius = 3.dp.toPx(),
                    center = Offset(x, cy),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("Operator", "Bot API", "HTTPS Core", "Android").forEach { nodeLabel ->
                Text(
                    text = nodeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Responsive startup reveal container driven by [TARMSAnimationEngine] interactive splash specs.
 */
@Composable
fun TarmsStartupAnimation(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = TARMSAnimationEngine.startupEnterTransition(reducedMotion),
        exit = TARMSAnimationEngine.startupExitTransition(reducedMotion),
    ) {
        content()
    }
}

/**
 * Full-screen Security Lockdown Blast-Shutter & Hex Seal Collapse controller driven by
 * [TARMSAnimationEngine]. Smoothly interpolates discrete external progress updates to eliminate
 * frame jitter and drives all animated geometry inside draw/graphicsLayer phases for silky 60fps playback.
 */
@Composable
fun TarmsShutdownAnimation(
    visible: Boolean,
    statusLabel: String = "Shutting down T.A.R.M.S. Control Center…",
    durationMs: Int = TARMSAnimationEngine.SHUTDOWN_INTERACTIVE_MS,
    modifier: Modifier = Modifier,
    onShutdownAnimationFinished: () -> Unit = {},
    externalProgress: Float? = null,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val currentOnFinished by rememberUpdatedState(onShutdownAnimationFinished)
    val isExternallyDriven = externalProgress != null
    val collapseProgress = remember { Animatable(1f) }
    var hasSnappedInitialExternal by remember(visible, isExternallyDriven) { mutableStateOf(false) }

    LaunchedEffect(visible, reducedMotion, durationMs, isExternallyDriven) {
        if (visible) {
            if (isExternallyDriven) {
                Unit
            } else if (reducedMotion) {
                collapseProgress.snapTo(0f)
                currentOnFinished()
            } else {
                collapseProgress.snapTo(1f)
                collapseProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = TARMSAnimationEngine.shutdownTransitionSpec(
                        reducedMotion = false,
                        durationMs = durationMs,
                    ),
                )
                currentOnFinished()
            }
        } else {
            collapseProgress.snapTo(1f)
        }
    }

    LaunchedEffect(visible, externalProgress, reducedMotion) {
        if (visible && externalProgress != null) {
            val target = 1f - externalProgress.coerceIn(0f, 1f)
            if (reducedMotion || !hasSnappedInitialExternal || externalProgress <= 0f || externalProgress >= 1f) {
                hasSnappedInitialExternal = true
                collapseProgress.snapTo(target)
            } else {
                collapseProgress.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 48, easing = LinearEasing),
                )
            }
        }
    }

    val spinState: State<Float>
    if (visible && !reducedMotion) {
        val infinite = rememberInfiniteTransition(label = "shutdownSealSpin")
        spinState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
            label = "sealSpin",
        )
    } else {
        spinState = remember { mutableFloatStateOf(0f) }
    }

    val collapseProgressState = remember(collapseProgress) { collapseProgress.asState() }
    val standaloneElapsedFraction by remember {
        derivedStateOf { (1f - collapseProgress.value).coerceIn(0f, 1f) }
    }
    val elapsedFraction = externalProgress?.coerceIn(0f, 1f) ?: standaloneElapsedFraction
    val shutdownPercent by remember {
        derivedStateOf { (elapsedFraction * 100f).toInt().coerceIn(0, 100) }
    }
    val dynamicStageLabel = TARMSAnimationEngine.shutdownStageLabel(
        elapsedFraction = elapsedFraction,
        finalLabel = statusLabel,
    )

    AnimatedVisibility(
        visible = visible,
        enter = TARMSAnimationEngine.shutdownEnterTransition(reducedMotion),
        exit = TARMSAnimationEngine.shutdownExitTransition(reducedMotion),
        modifier = modifier,
    ) {
        val extended = LocalTarmsColors.current
        val primary = TARMSColors.CyanPrimary
        val warning = TARMSColors.Warning
        val errorAccent = TARMSColors.Error
        val deepShutdownBg = TARMSColors.BackgroundPrimary
        val phaseAccent = when {
            elapsedFraction < 0.45f -> lerp(primary, warning, (elapsedFraction / 0.45f).coerceIn(0f, 1f))
            else -> lerp(warning, errorAccent, ((elapsedFraction - 0.45f) / 0.40f).coerceIn(0f, 1f))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(deepShutdownBg.copy(alpha = 0.96f))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
                .semantics { contentDescription = dynamicStageLabel }
                .testTag("tarms_shutdown_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            // Full-bleed edge-to-edge blast shutters, 3-stage hex vault seal, and seam collapse
            TarmsShutdownLockdownCanvas(
                collapseProgressState = collapseProgressState,
                ambientSpinState = spinState,
                primary = primary,
                warning = warning,
                errorAccent = errorAccent,
                backdrop = extended.navyBackdrop,
                modifier = Modifier.fillMaxSize(),
            )

            Column(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 28.dp, vertical = 24.dp)
                    .graphicsLayer {
                        val p = collapseProgress.value.coerceIn(0f, 1f)
                        val s = 0.86f + 0.14f * p
                        scaleX = s
                        scaleY = s
                        alpha = (0.18f + 0.82f * p).coerceIn(0f, 1f)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TarmsHexEmblemCore(
                    progressState = collapseProgressState,
                    primary = primary,
                    secondary = warning,
                    success = errorAccent,
                    accentOverride = phaseAccent,
                    size = 104.dp,
                    animateSheen = !reducedMotion,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(phaseAccent),
                    )
                    Text(
                        text = "SYSTEM SHUTDOWN",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.sp,
                        ),
                        color = phaseAccent,
                    )
                }

                AnimatedContent(
                    targetState = dynamicStageLabel,
                    transitionSpec = {
                        (fadeIn(tween(150, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(150)) { -it / 3 }) togetherWith
                            fadeOut(tween(110, easing = FastOutSlowInEasing))
                    },
                    label = "shutdownStageCrossfade",
                ) { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TARMSColors.TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // 3-Stage lockdown progress rail synced to Keystore / TLS / Ephemeral Buffers
                Row(
                    modifier = Modifier.width(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val stageBounds = listOf(0f to 0.28f, 0.28f to 0.62f, 0.62f to 1f)
                    val stageColors = listOf(primary, warning, errorAccent)
                    stageBounds.forEachIndexed { idx, (start, end) ->
                        val segColor = stageColors[idx]
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape),
                        ) {
                            val corner = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = TARMSColors.BorderOutline.copy(alpha = 0.7f),
                                cornerRadius = corner,
                            )
                            val elapsed = (1f - collapseProgressState.value).coerceIn(0f, 1f)
                            val segProgress = ((elapsed - start) / (end - start)).coerceIn(0f, 1f)
                            if (segProgress > 0f) {
                                drawRoundRect(
                                    color = segColor,
                                    size = Size(size.width * segProgress, size.height),
                                    cornerRadius = corner,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "${shutdownPercent.toString().padStart(2, '0')}%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = phaseAccent.copy(alpha = 0.92f),
                )
            }
        }
    }
}

