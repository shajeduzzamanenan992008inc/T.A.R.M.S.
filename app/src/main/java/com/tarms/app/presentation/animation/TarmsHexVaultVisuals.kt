package com.tarms.app.presentation.animation

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tarms.app.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal fun Path.setRegularHexagon(
    center: Offset,
    radius: Float,
    rotationDeg: Float = -90f,
) {
    reset()
    val rotRad = rotationDeg * (PI / 180.0)
    for (i in 0 until 6) {
        val angle = rotRad + i * (PI / 3.0)
        val x = center.x + (radius * cos(angle)).toFloat()
        val y = center.y + (radius * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

internal fun easeOutCubic(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return 1f - (1f - c).pow(3)
}

internal fun easeInOutCubic(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f).pow(3) / 2f
}

/**
 * Architectural Hex-Vault Aperture backdrop for the T.A.R.M.S. startup sequence.
 * Renders a concentric perspective hexagon tunnel, mechanical iris blades retracting outward,
 * sliding optical corner brackets, and dual-trace draw-on calibration arcs.
 */
@Composable
fun TarmsHexVaultBackdropCanvas(
    progressState: State<Float>,
    ambientSpinState: State<Float>,
    primary: Color,
    secondary: Color,
    success: Color,
    navyBackdrop: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val hexPath = remember { Path() }
    val bladePath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val minDim = size.minDimension
        val maxDim = size.maxDimension
        val rawP = progressState.value.coerceIn(0f, 1f)
        val easedP = easeOutCubic(rawP)
        val ambientSpin = ambientSpinState.value

        // Deep layered vault vignette with subtle vertical sheen
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = 0.16f * (0.35f + 0.65f * easedP)),
                    secondary.copy(alpha = 0.08f * easedP),
                    navyBackdrop.copy(alpha = 0.94f),
                    background,
                ),
                center = center,
                radius = (maxDim * (0.36f + 0.36f * easedP)).coerceAtLeast(1f),
            ),
        )

        // Subtle diagonal precision axis hairlines
        val rayAlpha = 0.06f + 0.08f * (1f - (rawP - 0.5f).let { kotlin.math.abs(it) * 2f })
        val axisRadius = maxDim * 0.62f
        for (i in 0 until 6) {
            val angle = Math.toRadians((i * 60f - 90f).toDouble())
            val startDist = minDim * (0.14f + 0.08f * easedP)
            val endDist = axisRadius
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = rayAlpha * 1.4f),
                        Color.Transparent,
                    ),
                    start = Offset(
                        center.x + (startDist * cos(angle)).toFloat(),
                        center.y + (startDist * sin(angle)).toFloat(),
                    ),
                    end = Offset(
                        center.x + (endDist * cos(angle)).toFloat(),
                        center.y + (endDist * sin(angle)).toFloat(),
                    ),
                ),
                start = Offset(
                    center.x + (startDist * cos(angle)).toFloat(),
                    center.y + (startDist * sin(angle)).toFloat(),
                ),
                end = Offset(
                    center.x + (endDist * cos(angle)).toFloat(),
                    center.y + (endDist * sin(angle)).toFloat(),
                ),
                strokeWidth = 1.dp.toPx(),
            )
        }

        // 5 nested perspective hexagonal iris rings zooming smoothly into lock
        val layerCount = 5
        for (i in 0 until layerCount) {
            val depthFrac = (i + 1).toFloat() / layerCount.toFloat()
            val zoomFactor = 1.38f - 0.38f * easedP
            val radius = minDim * (0.16f + depthFrac * 0.40f) * zoomFactor
            val twist = ((1f - easedP) * (if (i % 2 == 0) 26f else -20f)) +
                (if (i % 2 == 0) ambientSpin * 0.05f else -ambientSpin * 0.04f)
            hexPath.setRegularHexagon(center = center, radius = radius, rotationDeg = -90f + twist)

            val alpha = when {
                i == 0 -> 0.42f * (0.3f + 0.7f * easedP)
                i == layerCount - 1 -> 0.14f * easedP
                else -> (0.28f - i * 0.045f) * (0.25f + 0.75f * easedP)
            }
            val color = when (i % 3) {
                0 -> primary
                1 -> secondary
                else -> success
            }
            drawPath(
                path = hexPath,
                color = color.copy(alpha = alpha.coerceIn(0f, 0.55f)),
                style = Stroke(width = if (i == 0) 1.8.dp.toPx() else 1.1.dp.toPx()),
            )
        }

        // Retracting mechanical aperture corner blades (open outward during first 62% of boot)
        val openP = easeInOutCubic((rawP / 0.62f).coerceIn(0f, 1f))
        if (openP < 0.99f) {
            val innerHoleRadius = minDim * (0.04f + openP * 0.72f)
            val bladeAlpha = ((1f - openP) * 0.22f).coerceIn(0f, 0.22f)
            for (i in 0 until 6) {
                val a0 = Math.toRadians((i * 60f - 90f).toDouble())
                val a1 = Math.toRadians(((i + 1) * 60f - 90f).toDouble())
                val outerR = maxDim * 0.75f
                bladePath.reset()
                bladePath.moveTo(
                    center.x + (innerHoleRadius * cos(a0)).toFloat(),
                    center.y + (innerHoleRadius * sin(a0)).toFloat(),
                )
                bladePath.lineTo(
                    center.x + (outerR * cos(a0 - 0.12)).toFloat(),
                    center.y + (outerR * sin(a0 - 0.12)).toFloat(),
                )
                bladePath.lineTo(
                    center.x + (outerR * cos(a1 - 0.12)).toFloat(),
                    center.y + (outerR * sin(a1 - 0.12)).toFloat(),
                )
                bladePath.lineTo(
                    center.x + (innerHoleRadius * cos(a1)).toFloat(),
                    center.y + (innerHoleRadius * sin(a1)).toFloat(),
                )
                bladePath.close()
                drawPath(
                    path = bladePath,
                    color = primary.copy(alpha = bladeAlpha * 0.24f),
                )
                drawLine(
                    color = primary.copy(alpha = bladeAlpha * 2.2f),
                    start = Offset(
                        center.x + (innerHoleRadius * cos(a0)).toFloat(),
                        center.y + (innerHoleRadius * sin(a0)).toFloat(),
                    ),
                    end = Offset(
                        center.x + (innerHoleRadius * cos(a1)).toFloat(),
                        center.y + (innerHoleRadius * sin(a1)).toFloat(),
                    ),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Optical draw-on telemetry ring + glowing leading bead synced to bootProgress
        val traceRadius = minDim * 0.34f
        val traceTopLeft = Offset(center.x - traceRadius, center.y - traceRadius)
        val traceSize = Size(traceRadius * 2f, traceRadius * 2f)
        drawCircle(
            color = primary.copy(alpha = 0.09f),
            radius = traceRadius,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )
        val sweep = (easedP * 360f).coerceIn(0f, 360f)
        if (sweep > 1f) {
            rotate(degrees = -90f, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.0f to secondary.copy(alpha = 0.25f),
                            0.55f to primary,
                            1.0f to success,
                        ),
                        center = center,
                    ),
                    startAngle = 0f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = traceTopLeft,
                    size = traceSize,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            val headAngle = Math.toRadians((-90f + sweep).toDouble())
            val headPos = Offset(
                center.x + (traceRadius * cos(headAngle)).toFloat(),
                center.y + (traceRadius * sin(headAngle)).toFloat(),
            )
            drawCircle(
                color = success.copy(alpha = 0.36f),
                radius = 7.dp.toPx(),
                center = headPos,
            )
            drawCircle(
                color = Color.White,
                radius = 2.8.dp.toPx(),
                center = headPos,
            )
        }

        // Counter-rotating inner precision calibration ticks
        val innerTickR = traceRadius * 0.87f
        rotate(degrees = -ambientSpin * 0.35f + (1f - easedP) * -40f, pivot = center) {
            for (i in 0 until 12) {
                val a = Math.toRadians((i * 30f).toDouble())
                val isMajor = i % 2 == 0
                val r0 = innerTickR - (if (isMajor) 7.dp.toPx() else 3.5.dp.toPx())
                drawLine(
                    color = (if (isMajor) primary else secondary).copy(
                        alpha = (if (isMajor) 0.45f else 0.22f) * easedP,
                    ),
                    start = Offset(center.x + (r0 * cos(a)).toFloat(), center.y + (r0 * sin(a)).toFloat()),
                    end = Offset(center.x + (innerTickR * cos(a)).toFloat(), center.y + (innerTickR * sin(a)).toFloat()),
                    strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Optical corner lock-on brackets sliding cleanly inward
        drawCornerBrackets(
            w = w,
            h = h,
            inset = 22.dp.toPx() + (1f - easedP) * 28.dp.toPx(),
            armLength = 22.dp.toPx(),
            strokePx = 2.dp.toPx(),
            color = primary.copy(alpha = 0.18f + 0.38f * easedP),
        )
    }
}

internal fun DrawScope.drawCornerBrackets(
    w: Float,
    h: Float,
    inset: Float,
    armLength: Float,
    strokePx: Float,
    color: Color,
) {
    val right = w - inset
    val bottom = h - inset
    // Top-left
    drawLine(color, Offset(inset, inset), Offset(inset + armLength, inset), strokePx, StrokeCap.Round)
    drawLine(color, Offset(inset, inset), Offset(inset, inset + armLength), strokePx, StrokeCap.Round)
    // Top-right
    drawLine(color, Offset(right, inset), Offset(right - armLength, inset), strokePx, StrokeCap.Round)
    drawLine(color, Offset(right, inset), Offset(right, inset + armLength), strokePx, StrokeCap.Round)
    // Bottom-left
    drawLine(color, Offset(inset, bottom), Offset(inset + armLength, bottom), strokePx, StrokeCap.Round)
    drawLine(color, Offset(inset, bottom), Offset(inset, bottom - armLength), strokePx, StrokeCap.Round)
    // Bottom-right
    drawLine(color, Offset(right, bottom), Offset(right - armLength, bottom), strokePx, StrokeCap.Round)
    drawLine(color, Offset(right, bottom), Offset(right, bottom - armLength), strokePx, StrokeCap.Round)
}

/**
 * Hexagonal emblem core with an animated specular light sheen and crisp twin bezel.
 */
@Composable
fun TarmsHexEmblemCore(
    progressState: State<Float>,
    primary: Color,
    secondary: Color,
    success: Color,
    accentOverride: Color? = null,
    size: Dp = 132.dp,
    animateSheen: Boolean = true,
    sheenDurationMs: Int = 2600,
    modifier: Modifier = Modifier,
) {
    val sheenState: State<Float>
    if (animateSheen) {
        val infinite = rememberInfiniteTransition(label = "hexCoreSheen")
        sheenState = infinite.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(tween(sheenDurationMs, easing = LinearEasing)),
            label = "sheenSweep",
        )
    } else {
        sheenState = remember { mutableFloatStateOf(-1f) }
    }

    val outerHex = remember { Path() }
    val innerHex = remember { Path() }
    val sheenHex = remember { Path() }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension / 2f
            val p = easeOutCubic(progressState.value)
            val mainAccent = accentOverride ?: primary
            val edgeAccent = accentOverride ?: success

            // Soft core aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mainAccent.copy(alpha = 0.30f * (0.4f + 0.6f * p)),
                        secondary.copy(alpha = 0.12f * p),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = r * 1.15f,
                ),
                radius = r * 1.15f,
                center = center,
            )

            // Outer sharp hexagon bezel
            outerHex.setRegularHexagon(
                center = center,
                radius = r * 0.94f,
                rotationDeg = -90f + (1f - p) * 24f,
            )
            drawPath(
                path = outerHex,
                brush = Brush.linearGradient(
                    colors = listOf(mainAccent, secondary, edgeAccent),
                    start = Offset(center.x - r, center.y - r),
                    end = Offset(center.x + r, center.y + r),
                ),
                style = Stroke(width = 2.2.dp.toPx()),
            )

            // Inner tinted hex plate
            innerHex.setRegularHexagon(
                center = center,
                radius = r * 0.80f,
                rotationDeg = -90f,
            )
            drawPath(
                path = innerHex,
                color = mainAccent.copy(alpha = 0.11f),
            )
            drawPath(
                path = innerHex,
                color = mainAccent.copy(alpha = 0.38f),
                style = Stroke(width = 1.dp.toPx()),
            )

            // Vertex anchor dots
            for (i in 0 until 6) {
                val a = Math.toRadians((i * 60f - 90f + (1f - p) * 24f).toDouble())
                val vx = center.x + (r * 0.94f * cos(a)).toFloat()
                val vy = center.y + (r * 0.94f * sin(a)).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) edgeAccent else mainAccent,
                    radius = 2.6.dp.toPx(),
                    center = Offset(vx, vy),
                )
            }

            // Diagonal specular sheen sweep clipped cleanly inside inner hexagon
            if (animateSheen) {
                val sheenPos = sheenState.value
                val sweepX = this.size.width * sheenPos
                val bandW = r * 0.52f
                sheenHex.setRegularHexagon(center = center, radius = r * 0.80f, rotationDeg = -90f)
                clipPath(sheenHex) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                            start = Offset(sweepX - bandW, 0f),
                            end = Offset(sweepX + bandW, this.size.height),
                        ),
                    )
                }
            }
        }

        Image(
            painter = painterResource(id = R.drawable.tarms_logo_emblem),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size * 0.58f)
                .graphicsLayer {
                    val p = easeOutCubic(progressState.value)
                    val s = 0.84f + 0.16f * p
                    scaleX = s
                    scaleY = s
                },
        )
    }
}
