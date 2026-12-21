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
import androidx.compose.animation.slideInVertically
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.presentation.animation.TarmsHexEmblemCore
import com.tarms.app.presentation.animation.TarmsHexVaultBackdropCanvas
import com.tarms.app.presentation.animation.TarmsStartupAnimation
import com.tarms.app.presentation.animation.rememberIsLifecycleStarted
import com.tarms.app.presentation.animation.rememberReducedMotionEnabled
import com.tarms.app.presentation.theme.LocalTarmsColors
import kotlinx.coroutines.delay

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
    var bootAnimationFinished by remember { mutableStateOf(reducedMotion) }
    val bootProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    val cinematicDurationMs = 3_200
    val settleHoldMs = 350L
    val exitDurationMs = 550

    LaunchedEffect(reducedMotion) {
        startupVisible = true
        if (!reducedMotion) {
            bootProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = cinematicDurationMs,
                    easing = FastOutSlowInEasing,
                ),
            )
            delay(settleHoldMs)
            bootAnimationFinished = true
        } else {
            bootProgress.snapTo(1f)
            bootAnimationFinished = true
        }
    }

    LaunchedEffect(destination, bootAnimationFinished, reducedMotion) {
        if (!bootAnimationFinished && !reducedMotion) return@LaunchedEffect
        when (destination) {
            SplashDestination.TelegramSetup -> {
                if (!reducedMotion) {
                    startupVisible = false
                    delay(exitDurationMs.toLong())
                }
                onNavigateToTelegramSetup()
            }
            SplashDestination.Dashboard -> {
                if (!reducedMotion) {
                    startupVisible = false
                    delay(exitDurationMs.toLong())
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
            tween(exitDurationMs, easing = FastOutSlowInEasing)
        },
        label = "splashApertureExit",
    )

    val ambientSpinState: State<Float>
    if (!reducedMotion && isLifecycleStarted) {
        val infinite = rememberInfiniteTransition(label = "splashHexAmbient")
        ambientSpinState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(16_000, easing = LinearEasing)),
            label = "hexAmbientSpin",
        )
    } else {
        ambientSpinState = remember { mutableFloatStateOf(0f) }
    }

    val bootProgressState = remember(bootProgress) { bootProgress.asState() }
    val bootStageLabel by remember {
        derivedStateOf {
            when {
                bootProgress.value < 0.34f -> "Unlocking Hex-Vault Core…"
                bootProgress.value < 0.68f -> "Verifying Keystore Integrity…"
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
        // Brand-new Hex-Vault Aperture Canvas backdrop
        TarmsHexVaultBackdropCanvas(
            progressState = bootProgressState,
            ambientSpinState = ambientSpinState,
            primary = primary,
            secondary = secondary,
            success = success,
            navyBackdrop = extended.navyBackdrop,
            background = bg,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val exitScale = 1f + (1f - exitFade) * 0.10f
                    scaleX = exitScale
                    scaleY = exitScale
                    alpha = exitFade
                },
        )

        TarmsStartupAnimation(visible = startupVisible) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.graphicsLayer {
                        val p = (bootProgress.value / 0.50f).coerceIn(0f, 1f)
                        val s = 0.72f + 0.28f * p
                        scaleX = s
                        scaleY = s
                        alpha = 0.30f + 0.70f * p
                    },
                ) {
                    TarmsHexEmblemCore(
                        progressState = bootProgressState,
                        primary = primary,
                        secondary = secondary,
                        success = success,
                        size = 138.dp,
                        animateSheen = !reducedMotion && isLifecycleStarted,
                        sheenDurationMs = 3_600,
                    )
                }

                // Crisp status beacon pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer {
                        val p = ((bootProgress.value - 0.10f) / 0.45f).coerceIn(0f, 1f)
                        alpha = p
                        translationY = (1f - p) * 10f
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (bootProgress.value >= 0.96f) success else primary),
                    )
                    Text(
                        text = if (bootProgress.value >= 0.96f) "SYSTEM ONLINE" else "BOOT SEQUENCE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.sp,
                        ),
                        color = if (bootProgress.value >= 0.96f) success else primary,
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.tarms_logo_wordmark),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(236.dp)
                        .height(64.dp)
                        .graphicsLayer {
                            val p = ((bootProgress.value - 0.08f) / 0.46f).coerceIn(0f, 1f)
                            translationY = (1f - p) * 18f
                            alpha = 0.2f + 0.8f * p
                        },
                )

                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelLarge,
                    color = primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val p = ((bootProgress.value - 0.14f) / 0.44f).coerceIn(0f, 1f)
                        translationY = (1f - p) * 12f
                        alpha = 0.15f + 0.85f * p
                    },
                )

                Text(
                    text = stringResource(R.string.app_full_name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        val p = ((bootProgress.value - 0.20f) / 0.44f).coerceIn(0f, 1f)
                        translationY = (1f - p) * 10f
                        alpha = 0.15f + 0.85f * p
                    },
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 3-Stage segmented boot rail (Vault -> Keystore -> Ready)
                Row(
                    modifier = Modifier.width(228.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val segRanges = listOf(0f to 0.34f, 0.34f to 0.68f, 0.68f to 1f)
                    segRanges.forEachIndexed { idx, (start, end) ->
                        val segColor = when (idx) {
                            0 -> secondary
                            1 -> primary
                            else -> success
                        }
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(CircleShape),
                        ) {
                            val corner = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = primary.copy(alpha = 0.14f),
                                cornerRadius = corner,
                            )
                            val localP = ((bootProgressState.value - start) / (end - start)).coerceIn(0f, 1f)
                            if (localP > 0f) {
                                val fillW = size.width * localP
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(segColor.copy(alpha = 0.72f), segColor),
                                        startX = 0f,
                                        endX = size.width,
                                    ),
                                    size = Size(fillW, size.height),
                                    cornerRadius = corner,
                                )
                                if (localP < 1f) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.85f),
                                        radius = size.height * 0.55f,
                                        center = Offset(fillW.coerceAtMost(size.width), size.height / 2f),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.width(228.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = bootStageLabel,
                        transitionSpec = {
                            (fadeIn(tween(150, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(150)) { it / 3 }) togetherWith
                                fadeOut(tween(120, easing = FastOutSlowInEasing))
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
                        text = "${bootPercent.toString().padStart(2, '0')}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = primary,
                    )
                }
            }
        }
    }
}
