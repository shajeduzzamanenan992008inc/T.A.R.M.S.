package com.tarms.app.presentation.animation

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen Security Lockdown Blast-Shutter & Hex Seal Collapse backdrop.
 * Top and bottom beveled obsidian shutters close inward while a 3-stage hexagonal vault seal
 * locks down in sync with Keystore, TLS Channel, and Ephemeral Buffer shutdown phases.
 */
@Composable
fun TarmsShutdownLockdownCanvas(
    collapseProgressState: State<Float>,
    ambientSpinState: State<Float>,
    primary: Color,
    warning: Color,
    errorAccent: Color,
    backdrop: Color,
    modifier: Modifier = Modifier,
) {
    val outerHex = remember { Path() }
    val innerHex = remember { Path() }
    val shutterTop = remember { Path() }
    val shutterBottom = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)
        val minDim = size.minDimension
        val maxDim = size.maxDimension
        val remaining = collapseProgressState.value.coerceIn(0f, 1f) // 1 -> 0
        val elapsed = 1f - remaining // 0 -> 1
        val easedElapsed = easeInOutCubic(elapsed)
        val spin = ambientSpinState.value

        // Phase color smoothly shifts: cyan -> warning amber -> sealed crimson
        val phaseAccent = when {
            elapsed < 0.45f -> lerp(primary, warning, (elapsed / 0.45f).coerceIn(0f, 1f))
            else -> lerp(warning, errorAccent, ((elapsed - 0.45f) / 0.40f).coerceIn(0f, 1f))
        }

        // Deep dramatic darkening radial core
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    phaseAccent.copy(alpha = (0.20f * remaining + 0.04f).coerceIn(0f, 0.24f)),
                    backdrop.copy(alpha = 0.96f),
                    Color.Black.copy(alpha = 0.98f),
                ),
                center = center,
                radius = (maxDim * (0.48f + 0.26f * remaining)).coerceAtLeast(1f),
            ),
        )

        // Concentric 3-stage hexagonal vault seal contracting inward
        val baseSealR = minDim * 0.42f
        val stageCutoffs = listOf(0.28f, 0.62f, 0.90f)
        val stageColors = listOf(primary, warning, errorAccent)

        stageCutoffs.forEachIndexed { idx, cutoff ->
            val prevCutoff = if (idx == 0) 0f else stageCutoffs[idx - 1]
            val localLock = ((elapsed - prevCutoff) / (cutoff - prevCutoff)).coerceIn(0f, 1f)
            val isLocked = elapsed >= cutoff
            val ringR = baseSealR * (0.98f - idx * 0.16f) * (1.06f - 0.34f * easedElapsed)
            val rot = -90f + (if (idx % 2 == 0) -1f else 1f) * (spin * 0.12f * remaining + (1f - localLock) * 28f)

            outerHex.setRegularHexagon(center = center, radius = ringR, rotationDeg = rot)
            val ringAlpha = when {
                isLocked -> 0.52f * (0.35f + 0.65f * remaining)
                else -> 0.18f + 0.44f * localLock
            }
            drawPath(
                path = outerHex,
                color = stageColors[idx].copy(alpha = ringAlpha.coerceIn(0f, 0.72f)),
                style = Stroke(width = if (isLocked) 2.2.dp.toPx() else 1.4.dp.toPx()),
            )
        }

        // Precision circular lockdown sweep shrinking inward around the emblem
        val sweepR = (minDim * 0.27f * (0.58f + 0.42f * remaining)).coerceAtLeast(24f)
        val sweepTopLeft = Offset(center.x - sweepR, center.y - sweepR)
        val sweepSize = Size(sweepR * 2f, sweepR * 2f)
        rotate(degrees = -90f - spin * 0.22f * remaining, pivot = center) {
            drawArc(
                color = phaseAccent.copy(alpha = (0.28f + 0.58f * remaining).coerceIn(0f, 0.85f)),
                startAngle = 0f,
                sweepAngle = (360f * remaining).coerceAtLeast(8f),
                useCenter = false,
                topLeft = sweepTopLeft,
                size = sweepSize,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // 6 radial iris lock pins converging smoothly on the center hex
        for (i in 0 until 6) {
            val angle = Math.toRadians((i * 60f - 90f).toDouble())
            val outerDist = minDim * (0.48f - 0.14f * easedElapsed)
            val innerDist = outerDist - 18.dp.toPx() * (0.5f + 0.5f * remaining)
            drawLine(
                color = phaseAccent.copy(alpha = (0.32f + 0.42f * remaining).coerceIn(0f, 0.75f)),
                start = Offset(center.x + (innerDist * cos(angle)).toFloat(), center.y + (innerDist * sin(angle)).toFloat()),
                end = Offset(center.x + (outerDist * cos(angle)).toFloat(), center.y + (outerDist * sin(angle)).toFloat()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Subtle inner contracting hex mask behind emblem
        innerHex.setRegularHexagon(
            center = center,
            radius = (minDim * 0.18f * (0.55f + 0.45f * remaining)).coerceAtLeast(16f),
            rotationDeg = -90f,
        )
        drawPath(
            path = innerHex,
            color = phaseAccent.copy(alpha = 0.08f * remaining),
        )

        // Top and bottom precision beveled blast shutters closing toward center seam
        // Opens fully at start, reaches near-seal during final 18%, then snaps shut cleanly.
        val shutterProgress = easeInOutCubic(((elapsed - 0.08f) / 0.88f).coerceIn(0f, 1f))
        val shutterHeight = (h * 0.5f) * (shutterProgress * 0.99f)
        val bevelDepth = (minDim * 0.06f) * (1f - shutterProgress * 0.72f)
        val seamColor = phaseAccent.copy(alpha = (0.30f + 0.65f * shutterProgress).coerceIn(0f, 0.95f))

        if (shutterHeight > 1f) {
            // Top shutter with subtle center notch bevel
            shutterTop.reset()
            shutterTop.moveTo(0f, 0f)
            shutterTop.lineTo(w, 0f)
            shutterTop.lineTo(w, shutterHeight)
            shutterTop.lineTo(w * 0.66f, shutterHeight)
            shutterTop.lineTo(w * 0.58f, (shutterHeight - bevelDepth).coerceAtLeast(0f))
            shutterTop.lineTo(w * 0.42f, (shutterHeight - bevelDepth).coerceAtLeast(0f))
            shutterTop.lineTo(w * 0.34f, shutterHeight)
            shutterTop.lineTo(0f, shutterHeight)
            shutterTop.close()

            drawPath(
                path = shutterTop,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black, backdrop.copy(alpha = 0.97f)),
                    startY = 0f,
                    endY = shutterHeight,
                ),
            )
            // Illuminated leading bevel edge (top)
            drawLine(seamColor, Offset(0f, shutterHeight), Offset(w * 0.34f, shutterHeight), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(seamColor, Offset(w * 0.34f, shutterHeight), Offset(w * 0.42f, (shutterHeight - bevelDepth).coerceAtLeast(0f)), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(seamColor, Offset(w * 0.42f, (shutterHeight - bevelDepth).coerceAtLeast(0f)), Offset(w * 0.58f, (shutterHeight - bevelDepth).coerceAtLeast(0f)), 2.2.dp.toPx(), StrokeCap.Round)
            drawLine(seamColor, Offset(w * 0.58f, (shutterHeight - bevelDepth).coerceAtLeast(0f)), Offset(w * 0.66f, shutterHeight), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(seamColor, Offset(w * 0.66f, shutterHeight), Offset(w, shutterHeight), 1.8.dp.toPx(), StrokeCap.Round)

            // Bottom shutter mirroring top bevel
            val bottomTopY = h - shutterHeight
            shutterBottom.reset()
            shutterBottom.moveTo(0f, h)
            shutterBottom.lineTo(w, h)
            shutterBottom.lineTo(w, bottomTopY)
            shutterBottom.lineTo(w * 0.66f, bottomTopY)
            shutterBottom.lineTo(w * 0.58f, (bottomTopY + bevelDepth).coerceAtMost(h))
            shutterBottom.lineTo(w * 0.42f, (bottomTopY + bevelDepth).coerceAtMost(h))
            shutterBottom.lineTo(w * 0.34f, bottomTopY)
            shutterBottom.lineTo(0f, bottomTopY)
            shutterBottom.close()

            drawPath(
                path = shutterBottom,
                brush = Brush.verticalGradient(
                    colors = listOf(backdrop.copy(alpha = 0.97f), Color.Black),
                    startY = bottomTopY,
                    endY = h,
                ),
            )
            // Illuminated leading bevel edge (bottom)
            drawLine(seamColor, Offset(0f, bottomTopY), Offset(w * 0.34f, bottomTopY), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(seamColor, Offset(w * 0.34f, bottomTopY), Offset(w * 0.42f, (bottomTopY + bevelDepth).coerceAtMost(h)), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(seamColor, Offset(w * 0.42f, (bottomTopY + bevelDepth).coerceAtMost(h)), Offset(w * 0.58f, (bottomTopY + bevelDepth).coerceAtMost(h)), 2.2.dp.toPx(), StrokeCap.Round)
            drawLine(seamColor, Offset(w * 0.58f, (bottomTopY + bevelDepth).coerceAtMost(h)), Offset(w * 0.66f, bottomTopY), 1.8.dp.toPx(), StrokeCap.Round)
            drawLine(seamColor, Offset(w * 0.66f, bottomTopY), Offset(w, bottomTopY), 1.8.dp.toPx(), StrokeCap.Round)
        }

        // Optical corner lock-on brackets pulling tightly inward as system locks
        drawCornerBrackets(
            w = w,
            h = h,
            inset = 20.dp.toPx() + easedElapsed * 32.dp.toPx(),
            armLength = 20.dp.toPx(),
            strokePx = 2.dp.toPx(),
            color = phaseAccent.copy(alpha = (0.55f * remaining + 0.12f).coerceIn(0f, 0.7f)),
        )

        // Final crisp horizontal vault-seam extinguish spark (last 16%)
        if (elapsed > 0.84f) {
            val t = ((elapsed - 0.84f) / 0.16f).coerceIn(0f, 1f)
            val halfSpan = (w * 0.48f) * (1f - t * 0.90f)
            val seamAlpha = (1f - t * 0.65f).coerceIn(0f, 1f)
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, errorAccent, Color.White, errorAccent, Color.Transparent),
                    startX = center.x - halfSpan,
                    endX = center.x + halfSpan,
                ),
                start = Offset(center.x - halfSpan, center.y),
                end = Offset(center.x + halfSpan, center.y),
                strokeWidth = ((3.4f - 1.8f * t).coerceAtLeast(1f)).dp.toPx(),
                cap = StrokeCap.Round,
                alpha = seamAlpha,
            )
            drawCircle(
                color = Color.White.copy(alpha = seamAlpha * 0.9f),
                radius = (4.5f * (1f - t * 0.6f)).dp.toPx(),
                center = center,
            )
        }
    }
}
