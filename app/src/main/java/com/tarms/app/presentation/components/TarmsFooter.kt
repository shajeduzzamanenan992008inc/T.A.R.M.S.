package com.tarms.app.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.tarms.app.R
import com.tarms.app.presentation.animation.rememberIsLifecycleStarted
import com.tarms.app.presentation.animation.rememberReducedMotionEnabled
import com.tarms.app.presentation.theme.PlusJakartaSansFamily
import com.tarms.app.presentation.theme.SpaceGroteskFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val TarmsFooterHeight = 76.dp

private val FooterBackdrop = Color(0xFF070B14)
private val FooterHexFill = Color(0xFF06112A)
private val FooterBlue = Color(0xFF2AABEE)
private val FooterCyan = Color(0xFF5CF2FF)
private val FooterGreen = Color(0xFF3DDC84)
private val FooterSubtitleColor = Color(0xFFB9CCE6)

private data class FooterParticleSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val color: Color,
    val driftXFraction: Float,
    val riseYFraction: Float,
    val phaseOffset: Float,
    val peakAlpha: Float,
)

private val FOOTER_PARTICLES = listOf(
    FooterParticleSpec(0.925f, 0.974f, 1.5f, FooterBlue, -0.004f, 0.33f, 0.36f, 0.66f),
    FooterParticleSpec(0.267f, 0.507f, 1.3f, FooterBlue, 0.000f, 0.47f, 0.02f, 0.61f),
    FooterParticleSpec(0.431f, 0.885f, 1.0f, FooterBlue, 0.004f, 0.40f, 0.97f, 0.48f),
    FooterParticleSpec(0.760f, 0.684f, 1.3f, FooterGreen, 0.009f, 0.39f, 0.18f, 0.54f),
    FooterParticleSpec(0.791f, 0.838f, 1.0f, FooterBlue, 0.001f, 0.41f, 0.58f, 0.34f),
    FooterParticleSpec(0.426f, 0.784f, 1.5f, FooterCyan, -0.004f, 0.33f, 0.29f, 0.45f),
    FooterParticleSpec(0.778f, 0.774f, 1.1f, FooterBlue, 0.009f, 0.29f, 0.49f, 0.46f),
    FooterParticleSpec(0.142f, 0.873f, 0.9f, FooterCyan, -0.013f, 0.47f, 0.42f, 0.31f),
    FooterParticleSpec(0.810f, 0.844f, 1.6f, FooterGreen, 0.015f, 0.38f, 0.75f, 0.47f),
    FooterParticleSpec(0.974f, 0.688f, 1.0f, FooterBlue, 0.008f, 0.38f, 0.46f, 0.45f),
    FooterParticleSpec(0.092f, 0.778f, 1.4f, FooterGreen, -0.007f, 0.44f, 0.42f, 0.75f),
    FooterParticleSpec(0.445f, 0.671f, 1.5f, FooterBlue, -0.003f, 0.41f, 0.69f, 0.71f),
    FooterParticleSpec(0.639f, 0.619f, 1.1f, FooterCyan, 0.003f, 0.45f, 0.05f, 0.44f),
    FooterParticleSpec(0.025f, 0.570f, 1.6f, FooterGreen, 0.014f, 0.31f, 0.08f, 0.58f),
    FooterParticleSpec(0.542f, 0.618f, 1.3f, FooterCyan, -0.007f, 0.48f, 0.34f, 0.31f),
    FooterParticleSpec(0.957f, 0.875f, 1.2f, FooterGreen, 0.007f, 0.40f, 0.95f, 0.51f),
    FooterParticleSpec(0.277f, 0.799f, 1.6f, FooterGreen, -0.006f, 0.38f, 0.90f, 0.34f),
    FooterParticleSpec(0.877f, 0.932f, 1.2f, FooterBlue, -0.006f, 0.39f, 0.32f, 0.47f),
    FooterParticleSpec(0.302f, 0.980f, 1.1f, FooterCyan, 0.005f, 0.45f, 0.76f, 0.74f),
    FooterParticleSpec(0.539f, 0.846f, 1.2f, FooterCyan, -0.004f, 0.29f, 0.62f, 0.79f),
    FooterParticleSpec(0.278f, 0.885f, 0.9f, FooterBlue, -0.008f, 0.45f, 0.98f, 0.62f),
    FooterParticleSpec(0.043f, 0.904f, 1.1f, FooterCyan, 0.008f, 0.40f, 0.18f, 0.55f),
)

/**
 * Persistent animated footer derived directly from `assets/footer.svg`:
 * three layered glowing waves, rising particles, rotating-node hexagon T.A.R.M.S. mark,
 * and brand subtitle. Rendered natively via Compose Canvas for crisp scaling and 60fps efficiency.
 */
@Composable
fun TarmsAnimatedFooter(
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val isLifecycleStarted = rememberIsLifecycleStarted()
    val shouldAnimate = !reducedMotion && isLifecycleStarted
    val footerDesc = stringResource(R.string.cd_tarms_footer)

    val waveBackPhase: State<Float>
    val waveMidPhase: State<Float>
    val waveFrontPhase: State<Float>
    val orbitAngle: State<Float>
    val hexPulse: State<Float>
    val particleClock: State<Float>

    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "tarmsFooter")
        waveBackPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
            label = "waveBack",
        )
        waveMidPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(10000, easing = LinearEasing)),
            label = "waveMid",
        )
        waveFrontPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
            label = "waveFront",
        )
        orbitAngle = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
            label = "hexOrbit",
        )
        hexPulse = infinite.animateFloat(
            initialValue = 0.7f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
            label = "hexPulse",
        )
        particleClock = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "particles",
        )
    } else {
        waveBackPhase = remember { mutableFloatStateOf(0.15f) }
        waveMidPhase = remember { mutableFloatStateOf(0.35f) }
        waveFrontPhase = remember { mutableFloatStateOf(0.55f) }
        orbitAngle = remember { mutableFloatStateOf(30f) }
        hexPulse = remember { mutableFloatStateOf(0.88f) }
        particleClock = remember { mutableFloatStateOf(0.4f) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(FooterBackdrop)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(TarmsFooterHeight)
            .semantics { contentDescription = footerDesc }
            .testTag("tarms_persistent_footer"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // Top glowing hairline
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        FooterBlue.copy(alpha = 0.45f),
                        FooterCyan.copy(alpha = 0.55f),
                        FooterGreen.copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                ),
                start = Offset(0f, 0.5.dp.toPx()),
                end = Offset(w, 0.5.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )

            // Three layered flowing waves from assets/footer.svg
            drawFooterWaveLayer(
                width = w,
                height = h,
                baseY = h * 0.48f,
                amplitude = h * 0.055f,
                wavelength = (w * 0.55f).coerceAtLeast(180.dp.toPx()),
                phase = waveBackPhase.value,
                layerAlpha = 0.55f,
            )
            drawFooterWaveLayer(
                width = w,
                height = h,
                baseY = h * 0.58f,
                amplitude = h * 0.045f,
                wavelength = (w * 0.36f).coerceAtLeast(130.dp.toPx()),
                phase = waveMidPhase.value,
                layerAlpha = 0.80f,
            )
            drawFooterWaveLayer(
                width = w,
                height = h,
                baseY = h * 0.67f,
                amplitude = h * 0.035f,
                wavelength = (w * 0.27f).coerceAtLeast(100.dp.toPx()),
                phase = waveFrontPhase.value,
                layerAlpha = 1.0f,
            )

            // Floating rising particles
            val pClock = particleClock.value
            FOOTER_PARTICLES.forEach { p ->
                val progress = (pClock + p.phaseOffset) % 1f
                val alpha = when {
                    progress < 0.18f -> (progress / 0.18f) * p.peakAlpha
                    progress <= 0.70f -> p.peakAlpha
                    else -> ((1f - progress) / 0.30f) * p.peakAlpha
                }.coerceIn(0f, 1f)
                val px = (p.xFraction + p.driftXFraction * progress) * w
                val py = (p.yFraction - p.riseYFraction * progress) * h
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(px, py),
                )
            }

            // Center-top Hexagon T.A.R.M.S. Emblem with orbiting beacon
            val centerX = w / 2f
            val centerY = h * 0.27f
            val hexRadius = (h * 0.155f).coerceAtMost(13.dp.toPx())

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FooterCyan.copy(alpha = 0.28f),
                        FooterBlue.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(centerX, centerY),
                    radius = hexRadius * 2.2f,
                ),
                radius = hexRadius * 2.2f,
                center = Offset(centerX, centerY),
            )

            val hexPath = Path().apply {
                for (i in 0 until 6) {
                    val angleRad = (-90.0 + i * 60.0) * PI / 180.0
                    val vx = centerX + (hexRadius * cos(angleRad)).toFloat()
                    val vy = centerY + (hexRadius * sin(angleRad)).toFloat()
                    if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
                }
                close()
            }

            drawPath(
                path = hexPath,
                color = FooterHexFill,
            )
            drawPath(
                path = hexPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        FooterBlue.copy(alpha = hexPulse.value),
                        FooterCyan.copy(alpha = hexPulse.value),
                        FooterGreen.copy(alpha = hexPulse.value),
                    ),
                    startX = centerX - hexRadius,
                    endX = centerX + hexRadius,
                ),
                style = Stroke(
                    width = 1.7.dp.toPx(),
                    join = StrokeJoin.Round,
                ),
            )

            // Stylized 'T' inside the hexagon
            val tHalfWidth = hexRadius * 0.38f
            val tTopY = centerY - hexRadius * 0.28f
            val tBottomY = centerY + hexRadius * 0.38f
            val tStroke = 1.8.dp.toPx()
            drawLine(
                color = FooterCyan,
                start = Offset(centerX - tHalfWidth, tTopY),
                end = Offset(centerX + tHalfWidth, tTopY),
                strokeWidth = tStroke,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = FooterCyan,
                start = Offset(centerX, tTopY),
                end = Offset(centerX, tBottomY),
                strokeWidth = tStroke,
                cap = StrokeCap.Round,
            )

            // Orbiting green node around the hexagon
            val orbitRadius = hexRadius * 1.48f
            val orbitRad = (orbitAngle.value - 90.0) * PI / 180.0
            val dotX = centerX + (orbitRadius * cos(orbitRad)).toFloat()
            val dotY = centerY + (orbitRadius * sin(orbitRad)).toFloat()
            drawCircle(
                color = FooterGreen.copy(alpha = 0.35f),
                radius = 3.6.dp.toPx(),
                center = Offset(dotX, dotY),
            )
            drawCircle(
                color = FooterGreen,
                radius = 1.9.dp.toPx(),
                center = Offset(dotX, dotY),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 7.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = TextStyle(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 4.5.sp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(FooterBlue, FooterCyan, FooterGreen),
                    ),
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.footer_subtitle),
                style = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = FooterSubtitleColor,
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun DrawScope.drawFooterWaveLayer(
    width: Float,
    height: Float,
    baseY: Float,
    amplitude: Float,
    wavelength: Float,
    phase: Float,
    layerAlpha: Float,
) {
    val stepPx = 4.dp.toPx().coerceAtLeast(3f)
    val fillPath = Path()
    val strokePath = Path()
    val phaseRad = phase * 2f * PI.toFloat()

    var x = 0f
    var first = true
    while (x <= width + stepPx) {
        val clampedX = x.coerceAtMost(width)
        val angle = (clampedX / wavelength) * 2f * PI.toFloat() + phaseRad
        val y = baseY + amplitude * sin(angle)
        if (first) {
            fillPath.moveTo(clampedX, y)
            strokePath.moveTo(clampedX, y)
            first = false
        } else {
            fillPath.lineTo(clampedX, y)
            strokePath.lineTo(clampedX, y)
        }
        if (clampedX == width) break
        x += stepPx
    }

    fillPath.lineTo(width, height)
    fillPath.lineTo(0f, height)
    fillPath.close()

    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                FooterBlue.copy(alpha = 0.22f * layerAlpha),
                FooterGreen.copy(alpha = 0.06f * layerAlpha),
            ),
            startY = baseY - amplitude,
            endY = height,
        ),
    )

    drawPath(
        path = strokePath,
        brush = Brush.horizontalGradient(
            0.0f to Color.Transparent,
            0.2f to FooterBlue.copy(alpha = 0.9f * layerAlpha),
            0.8f to FooterGreen.copy(alpha = 0.9f * layerAlpha),
            1.0f to Color.Transparent,
        ),
        style = Stroke(
            width = 1.4.dp.toPx(),
            join = StrokeJoin.Round,
        ),
    )
}
