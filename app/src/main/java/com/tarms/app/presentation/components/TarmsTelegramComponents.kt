package com.tarms.app.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tarms.app.presentation.animation.rememberReducedMotionEnabled
import com.tarms.app.presentation.brand.TARMSBrandSystem
import com.tarms.app.presentation.brand.TarmsGradients
import com.tarms.app.presentation.brand.TarmsVisualState
import com.tarms.app.presentation.theme.LocalTarmsColors

/**
 * Reusable T.A.R.M.S. B21 Design System components aligned to the official
 * Hex-Vault Radar Smartphone "T" emblem and OMEGA cosmic palette.
 */
@Composable
fun TarmsHeroBannerCard(
    visualState: TarmsVisualState = TarmsVisualState.IDLE_AMBIENT,
    subtitle: String = TARMSBrandSystem.TAGLINE,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val accent = TARMSBrandSystem.accentColorFor(visualState)
    val orbitDegrees = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "heroOrbit")
        val deg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orbitAngle",
        )
        deg
    } else {
        35f
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tarms_hero_banner_card"),
        shape = RoundedCornerShape(TARMSBrandSystem.CardCornerRadius),
        color = TARMSBrandSystem.DeepSpace,
        border = BorderStroke(1.dp, TarmsGradients.NeuralAurora),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(TarmsGradients.DeepNebula)
                .padding(horizontal = 20.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    TARMSBrandSystem.ElectricCyan.copy(alpha = 0.24f),
                                    TARMSBrandSystem.PlasmaViolet.copy(alpha = 0.12f),
                                    TARMSBrandSystem.Background.copy(alpha = 0f),
                                ),
                                center = center,
                                radius = size.minDimension / 2f,
                            ),
                        )
                        val stroke = 2.dp.toPx()
                        val pad = 4.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        rotate(degrees = orbitDegrees) {
                            drawArc(
                                color = accent.copy(alpha = 0.72f),
                                startAngle = 0f,
                                sweepAngle = 82f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = TARMSBrandSystem.PlasmaViolet.copy(alpha = 0.55f),
                                startAngle = 180f,
                                sweepAngle = 64f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                    }
                    Image(
                        painter = painterResource(id = TARMSBrandSystem.logoEmblemRes),
                        contentDescription = TARMSBrandSystem.OFFICIAL_NAME,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape),
                    )
                }

                Image(
                    painter = painterResource(id = TARMSBrandSystem.logoWordmarkRes),
                    contentDescription = TARMSBrandSystem.OFFICIAL_NAME,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(28.dp)
                        .fillMaxWidth(0.68f),
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TARMSBrandSystem.SecondaryText,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                StatusIndicator(state = visualState)

                Text(
                    text = TARMSBrandSystem.FOUNDER_CREDIT,
                    style = MaterialTheme.typography.labelSmall,
                    color = TARMSBrandSystem.ElectricCyan.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun BrandHeader(
    modifier: Modifier = Modifier,
    subtitle: String = TARMSBrandSystem.TAGLINE,
    visualState: TarmsVisualState = TarmsVisualState.IDLE_AMBIENT,
) {
    val extended = LocalTarmsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tarms_brand_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(
            painter = painterResource(id = TARMSBrandSystem.logoEmblemRes),
            contentDescription = TARMSBrandSystem.OFFICIAL_NAME,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = TARMSBrandSystem.OFFICIAL_NAME,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extended.cyanGlow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        StatusIndicator(state = visualState)
    }
}

@Composable
fun StatusIndicator(
    state: TarmsVisualState,
    modifier: Modifier = Modifier,
    labelOverride: String? = null,
) {
    val accent = TARMSBrandSystem.accentColorFor(state)
    val reducedMotion = rememberReducedMotionEnabled()
    val pulseAlpha = if (!reducedMotion && state.animateWhenEnabled) {
        val transition = rememberInfiniteTransition(label = "statusPulse")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(state.baseDurationMs.coerceAtLeast(450), easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dotAlpha",
        )
        a
    } else {
        1f
    }

    Surface(
        modifier = modifier.testTag("tarms_status_indicator"),
        shape = RoundedCornerShape(TARMSBrandSystem.PillCornerRadius),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = labelOverride ?: state.label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun PremiumMessageCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    state: TarmsVisualState = TarmsVisualState.IDLE_AMBIENT,
    metaLabel: String? = null,
    footer: @Composable (() -> Unit)? = null,
) {
    val accent = TARMSBrandSystem.accentColorFor(state)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tarms_premium_message_card"),
        shape = RoundedCornerShape(TARMSBrandSystem.CardCornerRadius),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(accent.copy(alpha = 0.58f), MaterialTheme.colorScheme.outlineVariant),
            ),
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                StatusIndicator(state = state)
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!metaLabel.isNullOrBlank()) {
                Text(
                    text = metaLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
            if (footer != null) {
                Spacer(Modifier.height(4.dp))
                footer()
            }
        }
    }
}

@Composable
fun CommandCard(
    commandTitle: String,
    commandSummary: String,
    state: TarmsVisualState,
    modifier: Modifier = Modifier,
    commandId: String? = null,
) {
    PremiumMessageCard(
        title = commandTitle,
        body = commandSummary,
        state = state,
        metaLabel = commandId?.let { "ID: $it" },
        modifier = modifier.testTag("tarms_command_card"),
    )
}

@Composable
fun TaskProgressCard(
    taskName: String,
    stepLabel: String,
    state: TarmsVisualState,
    modifier: Modifier = Modifier,
    progressFraction: Float? = null,
) {
    val accent = TARMSBrandSystem.accentColorFor(state)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tarms_task_progress"),
        shape = RoundedCornerShape(TARMSBrandSystem.CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = taskName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                StatusIndicator(state = state)
            }
            Text(
                text = stepLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (progressFraction != null) {
                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            } else if (state.animateWhenEnabled) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

@Composable
fun AIThinkingIndicator(
    label: String = "Understanding your request…",
    modifier: Modifier = Modifier,
) {
    TaskProgressCard(
        taskName = "AI Command Engine",
        stepLabel = label,
        state = TarmsVisualState.AI_THINKING,
        modifier = modifier.testTag("tarms_ai_thinking_indicator"),
    )
}

@Composable
fun VoiceStateIndicator(
    isListening: Boolean,
    isProcessing: Boolean,
    statusText: String,
    modifier: Modifier = Modifier,
) {
    val state = when {
        isListening -> TarmsVisualState.LISTENING
        isProcessing -> TarmsVisualState.VOICE_PROCESSING
        else -> TarmsVisualState.IDLE_AMBIENT
    }
    TaskProgressCard(
        taskName = "Voice Intelligence",
        stepLabel = statusText,
        state = state,
        modifier = modifier.testTag("tarms_voice_state_indicator"),
    )
}

@Composable
fun ConnectionStateCard(
    connected: Boolean,
    detail: String,
    modifier: Modifier = Modifier,
    reconnecting: Boolean = false,
) {
    val state = when {
        reconnecting -> TarmsVisualState.RECONNECTING
        connected -> TarmsVisualState.SUCCESS
        else -> TarmsVisualState.DISCONNECTED
    }
    PremiumMessageCard(
        title = when {
            reconnecting -> "Reconnecting to Telegram"
            connected -> "Telegram Connected"
            else -> "Telegram Disconnected"
        },
        body = detail,
        state = state,
        modifier = modifier.testTag("tarms_connection_state_card"),
    )
}
