package com.jyotish.sakha.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * Data class representing a falling shooting star / starlight streak.
 */
private data class FallingStar(
    val id: Int,
    val xRatio: Float,          // 0f..1f across screen width
    val initialYRatio: Float,   // Starting relative Y position
    val speed: Float,           // Speed multiplier
    val length: Float,          // Length of the streak in pixels
    val strokeWidth: Float,     // Thickness
    val baseAlpha: Float,       // Brightness
    val delayProgress: Float    // Phase delay
)

/**
 * Pixel-perfect, Reusable Starfall Animation Component.
 * Specifically built to be easily dropped into any screen or layout (e.g. top of onboarding, headers, banners).
 *
 * Features:
 * - Vertical streaking stars falling gracefully from top to bottom
 * - Tapered tails with vertical alpha gradients
 * - Static twinkling celestial starlight specks
 * - Graceful fade-in at top edge and soft fade-out at bottom edge
 */
@Composable
fun CosmicStarFall(
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    starColor: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
    starCount: Int = 26,
    staticStarCount: Int = 32
) {
    val infiniteTransition = rememberInfiniteTransition(label = "starfall_anim")

    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "starfall_progress"
    )

    val twinkleAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starfall_twinkle"
    )

    val fallingStars = remember(starCount) {
        val random = Random(42)
        List(starCount) { index ->
            FallingStar(
                id = index,
                xRatio = random.nextFloat(),
                initialYRatio = random.nextFloat() * -0.4f,
                speed = 0.7f + random.nextFloat() * 0.8f,
                length = 16f + random.nextFloat() * 30f,
                strokeWidth = 1f + random.nextFloat() * 1.5f,
                baseAlpha = 0.35f + random.nextFloat() * 0.55f,
                delayProgress = random.nextFloat()
            )
        }
    }

    val staticStars = remember(staticStarCount) {
        val random = Random(1337)
        List(staticStarCount) {
            Triple(
                random.nextFloat(),
                random.nextFloat() * 0.95f,
                0.7f + random.nextFloat() * 1.4f
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val heightPx = size.height

            // 1. Static twinkling stars
            for (star in staticStars) {
                val sx = star.first * width
                val sy = star.second * heightPx
                val radius = star.third
                val depthAlpha = (1f - (sy / heightPx) * 0.5f) * twinkleAlpha

                drawCircle(
                    color = starColor.copy(alpha = (depthAlpha * 0.65f).coerceIn(0f, 1f)),
                    radius = radius,
                    center = Offset(sx, sy)
                )
            }

            // 2. Vertical falling streaks
            for (star in fallingStars) {
                val progress = (animProgress * star.speed + star.delayProgress) % 1f
                val yHead = star.initialYRatio * heightPx + progress * (heightPx + 60f)
                val yTail = yHead - star.length

                if (yHead > -20f && yTail < heightPx) {
                    val x = star.xRatio * width

                    val fadeDist = heightPx * 0.35f
                    val distToBottom = (heightPx - yHead).coerceAtLeast(0f)
                    val edgeFade = (distToBottom / fadeDist).coerceIn(0f, 1f)
                    val topFade = (yHead / 30f).coerceIn(0f, 1f)

                    val currentAlpha = star.baseAlpha * edgeFade * topFade

                    if (currentAlpha > 0.03f) {
                        val brush = Brush.verticalGradient(
                            colors = listOf(
                                starColor.copy(alpha = 0f),
                                starColor.copy(alpha = currentAlpha * 0.35f),
                                starColor.copy(alpha = currentAlpha)
                            ),
                            startY = yTail,
                            endY = yHead
                        )

                        drawLine(
                            brush = brush,
                            start = Offset(x, yTail),
                            end = Offset(x, yHead),
                            strokeWidth = star.strokeWidth,
                            cap = StrokeCap.Round
                        )

                        drawCircle(
                            color = starColor.copy(alpha = currentAlpha),
                            radius = star.strokeWidth * 0.9f,
                            center = Offset(x, yHead)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Cosmic Falling Stars Background for full screen usage.
 */
@Composable
fun CosmicFallingStarsBackground(
    modifier: Modifier = Modifier,
    starColor: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
    starCount: Int = 32,
    staticStarCount: Int = 45
) {
    CosmicStarFall(
        modifier = modifier,
        height = 300.dp,
        starColor = starColor,
        starCount = starCount,
        staticStarCount = staticStarCount
    )
}
