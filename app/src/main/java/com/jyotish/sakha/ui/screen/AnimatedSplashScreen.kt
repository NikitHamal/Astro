package com.jyotish.sakha.ui.screen

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.components.JyotishSakhaLogo
import kotlinx.coroutines.delay

/**
 * Animated Logo Splash Screen (2 seconds)
 * Minimalist, elegant, logo-only screen displayed at launch before onboarding or main app.
 */
@Composable
fun AnimatedSplashScreen(
    onSplashComplete: () -> Unit
) {
    val scaleAnim = remember { Animatable(0.85f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Smooth entrance animation
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 700, easing = LinearOutSlowInEasing)
        )
    }

    // Exact 2 seconds splash duration
    LaunchedEffect(Unit) {
        delay(2000L)
        onSplashComplete()
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        // Minimalist JyotishSakha Logo only
        Box(
            modifier = Modifier
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value),
            contentAlignment = Alignment.Center
        ) {
            JyotishSakhaLogo(
                size = 96.dp,
                tint = primaryColor,
                animateGlow = false,
                showHalo = false
            )
        }
    }
}
