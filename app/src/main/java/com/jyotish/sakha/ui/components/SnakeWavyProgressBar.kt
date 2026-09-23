package com.jyotish.sakha.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Material 3 Expressive Wavy (Snake-Shaped) Progress Bar.
 * Features an undulating continuous sinusoidal wave track and an active
 * snake-shaped animated progress indicator with smooth rounded caps.
 */
@Composable
fun SnakeWavyProgressBar(
    progress: Float, // 0.0f to 1.0f
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f),
    strokeWidth: Dp = 4.5.dp,
    amplitude: Dp = 4.5.dp,
    waveLength: Dp = 26.dp
) {
    val clampedProgress = progress.coerceIn(0f, 1f)

    // Continuous wave phase animation for the expressive undulating snake motion
    val infiniteTransition = rememberInfiniteTransition(label = "snake_wave_motion")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .width(230.dp)
            .height(26.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx()
        val waveLenPx = waveLength.toPx().coerceAtLeast(10f)

        // 1. Draw Inactive Wavy Track across the full width
        val trackPath = Path()
        val stepPx = 2f
        var x = 0f
        trackPath.moveTo(0f, midY + ampPx * sin((x / waveLenPx * 2 * PI).toFloat() - phase))
        while (x <= w) {
            val y = midY + ampPx * sin((x / waveLenPx * 2 * PI).toFloat() - phase)
            trackPath.lineTo(x, y)
            x += stepPx
        }
        drawPath(
            path = trackPath,
            color = trackColor,
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // 2. Draw Active Snake Wave Progress
        val activeEnd = w * clampedProgress
        if (activeEnd > 1f) {
            val activePath = Path()
            var ax = 0f
            val startY = midY + ampPx * sin((ax / waveLenPx * 2 * PI).toFloat() - phase)
            activePath.moveTo(0f, startY)
            while (ax <= activeEnd) {
                val ay = midY + ampPx * sin((ax / waveLenPx * 2 * PI).toFloat() - phase)
                activePath.lineTo(ax, ay)
                ax += stepPx
            }
            // Draw exact end point
            val endY = midY + ampPx * sin((activeEnd / waveLenPx * 2 * PI).toFloat() - phase)
            activePath.lineTo(activeEnd, endY)

            drawPath(
                path = activePath,
                color = activeColor,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Snake head jewel/spark at the lead tip
            drawCircle(
                color = activeColor,
                radius = strokePx * 0.75f,
                center = Offset(activeEnd, endY)
            )
        }
    }
}
