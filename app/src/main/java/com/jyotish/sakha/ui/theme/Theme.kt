package com.jyotish.sakha.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage

// ============================================================================
// JYOTISHSAKHA THEME
//
// Built on Material 3 Expressive: the expressive motion scheme is installed
// here, so every spring in the app — Material's own and JyotishSakha's — is
// resolved in one place.
//
// Material's ColorScheme is kept deliberately plain: ink on paper, inverted at
// night. Colour that carries meaning — a planet, an element, a verdict — comes
// from AppTheme, never from `primary`. That separation is what stops the app
// from acquiring a purple tint the moment a Material default leaks through.
// ============================================================================

private val DarkColorScheme = darkColorScheme(
    // Night: paper ink on a cool near-black ground.
    primary = MoonBase,
    onPrimary = NightBase,
    primaryContainer = NightSunken,
    onPrimaryContainer = MoonBase,

    secondary = MoonBody,
    onSecondary = NightBase,
    secondaryContainer = NightChip,
    onSecondaryContainer = MoonBody,

    tertiary = MoonMuted,
    onTertiary = NightBase,
    tertiaryContainer = NightChip,
    onTertiaryContainer = MoonBody,

    background = NightBase,
    onBackground = MoonBase,
    surface = NightCard,
    onSurface = MoonBase,
    surfaceVariant = NightSunken,
    onSurfaceVariant = MoonBody,
    surfaceContainerLowest = NightBase,
    surfaceContainerLow = NightSheet,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightSunken,
    surfaceContainerHighest = NightChip,
    surfaceBright = NightSunken,
    surfaceDim = NightBase,

    outline = NightLineStrong,
    outlineVariant = NightLine,

    inverseSurface = MoonBase,
    inverseOnSurface = NightBase,
    inversePrimary = InkBase,

    error = NegativeDark,
    onError = NightBase,
    errorContainer = NightChip,
    onErrorContainer = NegativeDark,

    surfaceTint = Color.Transparent,
    scrim = Color(0x99000000)
)

private val LightColorScheme = lightColorScheme(
    // Day: near-black ink on a warm-neutral page, white cards.
    primary = InkBase,
    onPrimary = PaperCard,
    primaryContainer = PaperChip,
    onPrimaryContainer = InkBase,

    secondary = InkBody,
    onSecondary = PaperCard,
    secondaryContainer = PaperChip,
    onSecondaryContainer = InkBase,

    tertiary = InkMuted,
    onTertiary = PaperCard,
    tertiaryContainer = PaperChip,
    onTertiaryContainer = InkBase,

    background = PaperBase,
    onBackground = InkBase,
    surface = PaperCard,
    onSurface = InkBase,
    surfaceVariant = PaperSunken,
    onSurfaceVariant = InkBody,
    surfaceContainerLowest = PaperCard,
    surfaceContainerLow = PaperCard,
    surfaceContainer = PaperBase,
    surfaceContainerHigh = PaperSunken,
    surfaceContainerHighest = PaperChip,
    surfaceBright = PaperCard,
    surfaceDim = PaperLine,

    outline = PaperLineStrong,
    outlineVariant = PaperLine,

    inverseSurface = InkBase,
    inverseOnSurface = PaperCard,
    inversePrimary = MoonBase,

    error = NegativeLight,
    onError = PaperCard,
    errorContainer = NegativeWash,
    onErrorContainer = NegativeLight,

    surfaceTint = Color.Transparent,
    scrim = Color(0x40000000)
)

/**
 * The app theme.
 *
 * Provides three things at once: Material's scheme/typography/shapes, the
 * JyotishSakha colour ramp via [LocalAppThemeColors], and — for Nepali — a
 * slightly larger font scale, because Devanagari carries more detail per glyph
 * and needs the extra height to stay readable at label sizes.
 *
 * @param darkTheme Whether to use the night ramp. Defaults to the system setting.
 * @param dynamicColor Accepted for call-site compatibility; deliberately unused.
 *   Material You would recolour a system whose colours mean something.
 */
@Composable
fun JyotishSakhaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val appThemeColors = if (darkTheme) DarkAppThemeColors else LightAppThemeColors

    val language = LocalLanguage.current
    val baseDensity = LocalDensity.current
    val typographyScale = if (language == Language.NEPALI) 1.12f else 1f
    val effectiveDensity = remember(baseDensity, typographyScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * typographyScale
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            // The activity is already edge-to-edge, so the bars are transparent
            // and `statusBarColor` would be a no-op. The only thing left worth
            // setting is icon contrast — and it has to follow the *app's* theme
            // choice, which can differ from the system's.
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    ProvideAppThemeColors(colors = appThemeColors) {
        CompositionLocalProvider(LocalDensity provides effectiveDensity) {
            MaterialTheme(
                colorScheme = colorScheme,
                // Material 3 Expressive's spring set. Everything Material draws
                // for itself — ripples, sheets, the app bar collapse, chip
                // selection — then moves on the same springs the JyotishSakha
                // components use, so house and Material widgets never disagree
                // about how fast the app is.
                motionScheme = MotionScheme.expressive(),
                typography = Typography,
                shapes = JyotishShapes,
                content = content
            )
        }
    }
}
