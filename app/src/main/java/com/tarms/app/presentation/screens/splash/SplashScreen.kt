package com.tarms.app.presentation.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
    var startupVisible by remember { mutableStateOf(reducedMotion) }
    val bootProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion) {
        startupVisible = true
        if (!reducedMotion) {
            bootProgress.animateTo(
                targetValue = 1f,
                animationSpec = TARMSAnimationEngine.SplashProgressAnimationSpec,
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

    val isInitialBootStage by remember {
        derivedStateOf { bootProgress.value < 0.55f }
    }
    val bootStageLabel = if (isInitialBootStage) {
        "Initializing Encrypted Vault…"
    } else {
        "T.A.R.M.S. Control Center Ready"
    }

    val extended = LocalTarmsColors.current
    val primary = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(extended.navyBackdrop, bg),
                    radius = 1280f,
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("tarms_startup_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 52.dp.toPx()
            val gridColor = primary.copy(alpha = 0.055f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        TarmsRadarSweep(
            modifier = Modifier
                .size(320.dp)
                .alpha(0.26f),
            active = true,
            accentColor = primary,
        )

        TarmsStartupAnimation(visible = startupVisible) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TarmsAnimatedEmblem(size = 136.dp, animate = true)

                Spacer(modifier = Modifier.height(4.dp))

                Image(
                    painter = painterResource(id = R.drawable.tarms_logo_wordmark),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(228.dp)
                        .height(66.dp),
                )

                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelLarge,
                    color = primary,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.app_full_name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(8.dp))

                TarmsPulseDivider(modifier = Modifier.width(200.dp))

                LinearProgressIndicator(
                    progress = { bootProgress.value },
                    modifier = Modifier
                        .width(200.dp)
                        .height(5.dp)
                        .clip(CircleShape),
                    color = primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )

                Text(
                    text = bootStageLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
