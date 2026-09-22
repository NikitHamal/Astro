package com.jyotish.sakha.ui.illustration

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.jyotish.sakha.ui.components.common.SquareButton
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.PoppinsFontFamily

/**
 * The one way to render "there is nothing here yet", "this broke", or "hold on" in
 * JyotishSakha.
 *
 * Screens used to hand-roll these blocks, which is why the app had several slightly
 * different empty states. Pass art and copy; the spacing, type and optional action are
 * the same everywhere.
 */
@Composable
fun IllustratedState(
    art: JyotishArt,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    artSize: Dp = 132.dp
) {
    val colors = AppTheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        JyotishIllustration(art = art, sizeDp = artSize)
        Text(
            text = title,
            modifier = Modifier.padding(top = 20.dp),
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S19,
            color = colors.TextPrimary,
            textAlign = TextAlign.Center
        )
        if (body != null) {
            Text(
                text = body,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 300.dp),
                fontFamily = PoppinsFontFamily,
                fontSize = NeoVedicFontSizes.S13,
                color = colors.TextMuted,
                textAlign = TextAlign.Center
            )
        }
        if (actionLabel != null && onAction != null) {
            Box(modifier = Modifier.padding(top = 22.dp)) {
                SquareButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

/** Sakha-led variant, for moments that deserve a face rather than a diagram. */
@Composable
fun MascotState(
    pose: SakhaPose,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    mascotSize: Dp = 150.dp
) {
    val colors = AppTheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SakhaMascot(pose = pose, sizeDp = mascotSize)
        Text(
            text = title,
            modifier = Modifier.padding(top = 16.dp),
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S19,
            color = colors.TextPrimary,
            textAlign = TextAlign.Center
        )
        if (body != null) {
            Text(
                text = body,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 300.dp),
                fontFamily = PoppinsFontFamily,
                fontSize = NeoVedicFontSizes.S13,
                color = colors.TextMuted,
                textAlign = TextAlign.Center
            )
        }
        if (actionLabel != null && onAction != null) {
            Box(modifier = Modifier.padding(top = 22.dp)) {
                SquareButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

/**
 * The one way to say "working on it".
 *
 * Every calculation screen had its own `Box(fillMaxSize) { CircularProgressIndicator + label }`.
 * A Material spinner is the one element on those screens that does not belong to
 * the editorial language, and it appears at the exact moment the user is waiting
 * and looking hardest. This turns the wait into the app's own drawing: a slowly
 * orbiting wheel over the caption the screen already supplied.
 */
@Composable
fun CalculatingState(
    label: String,
    modifier: Modifier = Modifier,
    art: JyotishArt = JyotishArt.ZodiacWheel,
    artSize: Dp = 104.dp
) {
    val colors = AppTheme.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        JyotishIllustration(
            art = art,
            modifier = Modifier.orbiting(JyotishMotion.OrbitMillis * 2),
            sizeDp = artSize
        )
        Text(
            text = label,
            modifier = Modifier
                .padding(top = 20.dp)
                .widthIn(max = 300.dp),
            fontFamily = PoppinsFontFamily,
            fontSize = NeoVedicFontSizes.S14,
            color = colors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
