package com.tarms.app.presentation.screens.splash

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.presentation.animation.TARMSAnimationEngine
import com.tarms.app.presentation.animation.TarmsAnimatedEmblem
import com.tarms.app.presentation.animation.TarmsPulseDivider
import com.tarms.app.presentation.animation.TarmsRadarSweep
import com.tarms.app.presentation.animation.TarmsStartupAnimation
import com.tarms.app.presentation.animation.rememberIsLifecycleStarted
import com.tarms.app.presentation.animation.rememberReducedMotionEnabled
import com.tarms.app.presentation.theme.LocalTarmsColors
import kotlinx.coroutines.delay

private data class StartupParticle(
    val xFraction: Float,
    val startYFraction: Float,
    val speed: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val peakAlpha: Float,
)

private val STARTUP_PARTICLES = listOf(
    StartupParticle(0.12f, 0.88f, 0.42f, 1.8f, 0.05f, 0.55f),
    StartupParticle(0.24f, 0.74f, 0.52f, 1.3f, 0.22f, 0.48f),
    StartupParticle(0.36f, 0.92f, 0.36f, 2.0f, 0.44f, 0.62f),
    StartupParticle(0.49f, 0.82f, 0.48f, 1.5f, 0.14f, 0.50f),
    StartupParticle(0.62f, 0.95f, 0.40f, 1.7f, 0.68f, 0.58f),
    StartupParticle(0.75f, 0.78f, 0.54f, 1.4f, 0.31f, 0.44f),
    StartupParticle(0.86f, 0.90f, 0.38f, 1.9f, 0.81f, 0.60f),
    StartupParticle(0.18f, 0.58f, 0.34f, 1.2f, 0.52f, 0.38f),
    StartupParticle(0.81f, 0.62f, 0.44f, 1.3f, 0.73f, 0.42f),
    StartupParticle(0.43f, 0.66f, 0.30f, 1.1f, 0.90f, 0.35f),
    StartupParticle(0.57f, 0.54f, 0.36f, 1.4f, 0.11f, 0.40f),
    StartupParticle(0.31f, 0.48f, 0.32f, 1.2f, 0.63f, 0.34f),
)

@Composable
fun SplashScreen(
    onNavigateToTelegramSetup: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotionEnabled()
    val isLifecycleStarted = rememberIsLifecycleStarted()
    var startupVisible by remember { mutableStateOf(reducedMotion) }
    val bootProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        startupVisible = true
        if (!reducedMotion) {
            bootProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = TARMSAnimationEngine.SPLASH_HOLD_MS.toInt(),
                    easing = FastOutSlowInEasing,
                ),
            )
        } else {
            bootProgress.snapTo(1f)
        }
    }

    LaunchedEffect(destination, reducedMotion) {
        when (destination) {
            SplashDestination.TelegramSetup -> {
                if (!reducedMotion) {
                    startupVisible = false
                    delay(TARMSAnimationEngine.STARTUP_EXIT_MS.toLong())
                }
                onNavigateToTelegramSetup()
            }
            SplashDestination.Dashboard -> {
                if (!reducedMotion) {
                    startupVisible = false
                    delay(TARMSAnimationEngine.STARTUP_EXIT_MS.toLong())
                }
                onNavigateToDashboard()
            }
            SplashDestination.Loading -> Unit
        }
    }

    val exitFade by animateFloatAsState(
        targetValue = if (startupVisible) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            tween(TARMSAnimationEngine.STARTUP_EXIT_MS, easing = FastOutSlowInEasing)
        },
        label = "splashBackdropExit",
    )

    val ambientClockState: State<Float>
    val ringRotationState: State<Float>
    val shimmerPhaseState: State<Float>

    if (!reducedMotion && isLifecycleStarted) {
        val infinite = rememberInfiniteTransition(label = "splashAmbient")
        ambientClockState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
            label = "ambientClock",
        )
        ringRotationState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
            label = "hudRingRotation",
        )
        shimmerPhaseState = infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
            label = "barShimmer",
        )
    } else {
        ambientClockState = remember { mutableFloatStateOf(0.45f) }
        ringRotationState = remember { mutableFloatStateOf(24f) }
        shimmerPhaseState = remember { mutableFloatStateOf(0.5f) }
    }

    val bootStageLabel by remember {
        derivedStateOf {
            when {
                bootProgress.value < 0.36f -> "Initializing Encrypted Vault…"
                bootProgress.value < 0.72f -> "Verifying Keystore Integrity…"
                else -> "T.A.R.M.S. Control Center Ready"
            }
        }
    }
    val bootPercent by remember {
        derivedStateOf { (bootProgress.value * 100f).toInt().coerceIn(0, 100) }
    }

    val extended = LocalTarmsColors.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val success = extended.success
    val bg = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("tarms_startup_screen"),
        contentAlignment = Alignment.Center,
    ) {
        // Choreographed atmospheric startup backdrop: responsive radial aura, tactical grid,
        // diagonal scanner wave, shockwave rings, tightening HUD lock-on arcs, and rising particles.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = exitFade },
        ) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)
            val progress = bootProgress.value.coerceIn(0f, 1f)
            val clock = ambientClockState.value
            val minDim = size.minDimension
            val maxDim = size.maxDimension

            // Responsive breathing radial backdrop aura
            val auraRadius = (maxDim * (0.42f + 0.32f * progress)).coerceAtLeast(1f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.14f * (0.6f + 0.4f * progress)),
                        extended.navyBackdrop.copy(alpha = 0.92f),
                        bg,
                    ),
                    center = center,
                    radius = auraRadius,
                ),
            )

            // Tactical grid
            val step = 48.dp.toPx()
            val gridAlpha = 0.045f + 0.03f * progress
            val gridColor = primary.copy(alpha = gridAlpha)
            var x = 0f
            while (x < w) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            // Sweeping horizontal energy scanline
            val scanY = ((progress * 1.15f) % 1f) * h
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        primary.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    startY = scanY - 56.dp.toPx(),
                    endY = scanY + 56.dp.toPx(),
                ),
                topLeft = Offset(0f, scanY - 56.dp.toPx()),
                size = Size(w, 112.dp.toPx()),
            )

            // Two staggered expanding shockwave rings radiating from emblem center
            listOf(0f, 0.38f).forEach { delayOffset ->
                val localP = ((progress + delayOffset) % 1f).coerceIn(0f, 1f)
                val ringRadius = minDim * (0.14f + 0.56f * localP)
                val ringAlpha = (1f - localP) * 0.34f
                drawCircle(
                    color = primary.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = (2.2f - 1.4f * localP).dp.toPx()),
                )
            }

            // Rotating segmented HUD lock-on bracket arcs tightening toward emblem
            val lockScale = 1.16f - 0.16f * progress
            val hudRadius = (minDim * 0.41f) * lockScale
            rotate(degrees = ringRotationState.value, pivot = center) {
                for (i in 0 until 4) {
                    drawArc(
                        color = if (i % 2 == 0) primary.copy(alpha = 0.32f) else success.copy(alpha = 0.24f),
                        startAngle = i * 90f + 16f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = Offset(center.x - hudRadius, center.y - hudRadius),
                        size = Size(hudRadius * 2f, hudRadius * 2f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Rising telemetry micro-particles
            STARTUP_PARTICLES.forEachIndexed { idx, p ->
                val t = (clock * (0.85f + p.speed) + p.phaseOffset) % 1f
                val alpha = when {
                    t < 0.2f -> (t / 0.2f) * p.peakAlpha
                    t < 0.72f -> p.peakAlpha
                    else -> ((1f - t) / 0.28f) * p.peakAlpha
                }.coerceIn(0f, 1f)
                val px = p.xFraction * w
                val py = (p.startYFraction - t * 0.46f) * h
                val color = when (idx % 3) {
                    0 -> primary
                    1 -> secondary
                    else -> success
                }
                drawCircle(
                    color = color.copy(alpha = alpha * (0.4f + 0.6f * progress)),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(px, py),
                )
            }
        }

        TarmsRadarSweep(
            modifier = Modifier
                .size(320.dp)
                .graphicsLayer {
                    val s = 0.88f + 0.14f * bootProgress.value
                    scaleX = s
                    scaleY = s
                    alpha = 0.30f * exitFade
                },
            active = true,
            accentColor = primary,
        )

        TarmsStartupAnimation(visible = startupVisible) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.graphicsLayer {
                        val p = (bootProgress.value / 0.55f).coerceIn(0f, 1f)
                        val s = 0.76f + 0.24f * p
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + 0.65f * p
                    },
                ) {
                    TarmsAnimatedEmblem(size = 140.dp, animate = true)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Image(
                    painter = painterResource(id = R.drawable.tarms_logo_wordmark),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(232.dp)
                        .height(68.dp)
                        .graphicsLayer {
                            val p = ((bootProgress.value - 0.08f) / 0.50f).coerceIn(0f, 1f)
                            translationY = (1f - p) * 20f
                            alpha = 0.25f + 0.75f * p
                        },
                )

                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelLarge,
                    color = primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val p = ((bootProgress.value - 0.14f) / 0.48f).coerceIn(0f, 1f)
                        translationY = (1f - p) * 14f
                        alpha = 0.2f + 0.8f * p
                    },
                )

                Text(
                    text = stringResource(R.string.app_full_name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val p = ((bootProgress.value - 0.18f) / 0.48f).coerceIn(0f, 1f)
                        translationY = (1f - p) * 10f
                        alpha = 0.2f + 0.8f * p
                    },
                )

                Spacer(modifier = Modifier.height(6.dp))

                TarmsPulseDivider(modifier = Modifier.width(216.dp))

                // Smooth cyan-to-green gradient progress bar with specular shimmer
                Canvas(
                    modifier = Modifier
                        .width(216.dp)
                        .height(6.dp)
                        .clip(CircleShape),
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = primary.copy(alpha = 0.14f),
                        cornerRadius = corner,
                    )
                    val fillW = (size.width * bootProgress.value.coerceIn(0f, 1f)).coerceAtLeast(0f)
                    if (fillW > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(secondary, primary, success),
                                startX = 0f,
                                endX = size.width,
                            ),
                            size = Size(fillW, size.height),
                            cornerRadius = corner,
                        )
                        val shimmerX = fillW * shimmerPhaseState.value
                        val shimmerW = 44.dp.toPx()
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.48f),
                                    Color.Transparent,
                                ),
                                startX = shimmerX - shimmerW / 2f,
                                endX = shimmerX + shimmerW / 2f,
                            ),
                            size = Size(fillW, size.height),
                            cornerRadius = corner,
                        )
                    }
                }

                Row(
                    modifier = Modifier.width(216.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = bootStageLabel,
                        transitionSpec = {
                            fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(140, easing = FastOutSlowInEasing))
                        },
                        modifier = Modifier.weight(1f),
                        label = "bootStageCrossfade",
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$bootPercent%",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                    )
                }
            }
        }
    }
}
