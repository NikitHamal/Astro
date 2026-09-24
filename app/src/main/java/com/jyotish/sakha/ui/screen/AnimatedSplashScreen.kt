package com.jyotish.sakha.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.components.JyotishSakhaLogo
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import kotlinx.coroutines.delay

/**
 * Launch screen. Two seconds, one mark.
 *
 * The logo used to arrive on a one-second ease, which at that size reads as a
 * slow fade and makes the app feel heavy before it has drawn anything. It now
 * settles on the expressive spring the rest of the app moves on — the same
 * motion the reader will see on every tab change, established on the first
 * frame they ever see.
 *
 * The loader underneath is Material 3 Expressive's shape-morphing indicator,
 * held back until the logo has settled so the two are read in order rather
 * than at once. It says the app is working, which on a cold start with a
 * database to open is true.
 */
@Composable
fun AnimatedSplashScreen(
    onSplashComplete: () -> Unit
) {
    val scaleAnim = remember { Animatable(0.82f) }
    val alphaAnim = remember { Animatable(0f) }
    var showLoader by remember { mutableStateOf(false) }
    val loaderAlpha by animateFloatAsState(
        targetValue = if (showLoader) 1f else 0f,
        animationSpec = JyotishMotion.effects(),
        label = "splash-loader"
    )

    LaunchedEffect(Unit) {
        scaleAnim.animateTo(targetValue = 1f, animationSpec = JyotishMotion.emphasized())
    }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(targetValue = 1f, animationSpec = JyotishMotion.effects())
    }

    LaunchedEffect(Unit) {
        delay(560L)
        showLoader = true
    }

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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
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

            // The slot is reserved whether or not the loader is showing, so its
            // arrival does not shift the logo off centre.
            Box(
                modifier = Modifier.height(72.dp),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator(
                    modifier = Modifier
                        .size(40.dp)
                        .alpha(loaderAlpha),
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}
