package com.jyotish.sakha.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.R
import com.jyotish.sakha.ui.theme.JyotishTokens

/**
 * JyotishSakha Logo Component
 * Renders the custom SVG vector logo with responsive theming (Light/Dark),
 * optional celestial orbital halo and subtle breathing animation.
 */
@Composable
fun JyotishSakhaLogo(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    animateGlow: Boolean = false,
    showHalo: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "astro_logo_anim")
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )

    val haloRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_rotation"
    )

    Box(
        modifier = modifier.size(size + if (showHalo) 28.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showHalo) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(haloRotation)
            ) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val radius = (this.size.minDimension / 2f) - 6f

                // Outer delicate astrological ring
                drawCircle(
                    color = tint.copy(alpha = 0.18f),
                    radius = radius,
                    style = Stroke(width = 1.2f)
                )

                // Dotted satellite points
                for (i in 0 until 4) {
                    val angle = Math.toRadians((i * 90.0))
                    val dotX = center.x + radius * Math.cos(angle).toFloat()
                    val dotY = center.y + radius * Math.sin(angle).toFloat()
                    drawCircle(
                        color = tint.copy(alpha = 0.45f),
                        radius = 2.5f,
                        center = Offset(dotX, dotY)
                    )
                }
            }
        }

        Image(
            painter = painterResource(id = R.drawable.ic_jyotishsakha),
            contentDescription = "JyotishSakha Logo",
            colorFilter = ColorFilter.tint(tint),
            modifier = Modifier
                .size(size)
                .then(if (animateGlow) Modifier.scale(pulseScale) else Modifier)
        )
    }
}

/**
 * Editorial Logo Badge Card as seen in the Stelari onboarding
 * Rounded squircle container with subtle glowing outline
 */
@Composable
fun JyotishSakhaLogoCard(
    modifier: Modifier = Modifier,
    cardSize: Dp = 100.dp,
    logoSize: Dp = 56.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
) {
    Box(
        modifier = modifier
            .size(cardSize)
            .clip(RoundedCornerShape(JyotishTokens.GroupCornerRadius))
            .background(containerColor)
            .padding(1.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        borderColor,
                        borderColor.copy(alpha = 0.2f)
                    )
                ),
                shape = RoundedCornerShape(JyotishTokens.GroupCornerRadius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(1.5.dp)
                .clip(RoundedCornerShape(JyotishTokens.GroupCornerRadius - 1.5.dp))
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            JyotishSakhaLogo(
                size = logoSize,
                tint = tint,
                animateGlow = true,
                showHalo = false
            )
        }
    }
}
