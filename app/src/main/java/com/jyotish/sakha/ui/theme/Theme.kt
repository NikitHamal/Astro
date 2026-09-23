package com.jyotish.sakha.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage

// ============================================================================
// NEO-VEDIC MATERIAL 3 COLOR SCHEMES
// "Ethereal Vedic Grid" Design Language
// Synchronized with AstroWeb design system
// ============================================================================

private val DarkColorScheme = darkColorScheme(
    // Editorial dark inversion: ink ground, white cards, grey body
    primary = Color(0xFFFBFBFB),
    onPrimary = Color(0xFF141414),
    primaryContainer = Color(0xFF1E1E1E),
    onPrimaryContainer = Color(0xFFFBFBFB),

    secondary = MutedGrey,
    onSecondary = Color(0xFF141414),
    secondaryContainer = Color(0xFF252525),
    onSecondaryContainer = Color(0xFFC9C9C9),

    tertiary = Color(0xFFE07070),
    onTertiary = Color(0xFF141414),
    tertiaryContainer = Color(0xFF2A1515),
    onTertiaryContainer = Color(0xFFE8B8B8),

    background = DarkVellum,
    onBackground = Color(0xFFFBFBFB),
    surface = DarkPaper,
    onSurface = Color(0xFFFBFBFB),
    surfaceVariant = DarkPaperHover,
    onSurfaceVariant = Color(0xFFA6A6A6),

    outline = DarkBorderStrong,
    outlineVariant = Color(0xFF3A3A3A),

    inverseSurface = Vellum,
    inverseOnSurface = CosmicIndigo,
    inversePrimary = CosmicIndigo,

    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFF2A1515),
    onErrorContainer = Color(0xFFE8B8B8),

    surfaceTint = Color(0xFFFBFBFB),
    scrim = Color(0xFF000000)
)

private val LightColorScheme = lightColorScheme(
    // Editorial light: #f7f7f7 page, #141414 ink, #575657 body, #c7c7c7 hairline
    primary = CosmicIndigo,
    onPrimary = Color.White,
    primaryContainer = ChipGrey,
    onPrimaryContainer = CosmicIndigo,

    secondary = SlateMuted,
    onSecondary = Color.White,
    secondaryContainer = ChipGrey,
    onSecondaryContainer = CosmicIndigo,

    tertiary = MarsRed,
    onTertiary = Color.White,
    tertiaryContainer = NegativeWash,
    onTertiaryContainer = MarsRedDark,

    background = Vellum,
    onBackground = CosmicIndigo,
    surface = Color.White,
    onSurface = CosmicIndigo,
    surfaceVariant = PressedPaper,
    onSurfaceVariant = SlateMuted,

    outline = BorderStrong,
    outlineVariant = BorderSubtle,

    inverseSurface = CosmicIndigo,
    inverseOnSurface = Color.White,
    inversePrimary = Color(0xFFFBFBFB),

    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFFFDEAEA),
    onErrorContainer = Color(0xFF7F1D1D),

    surfaceTint = CosmicIndigo,
    scrim = Color(0x40000000)
)

/**
 * Main theme composable for JyotishSakha
 *
 * @param darkTheme Whether to use dark theme. If not specified, follows system preference.
 * @param dynamicColor Whether to use dynamic color (Material You). Not currently used.
 * @param content The content to render with this theme.
 */
@Composable
fun JyotishSakhaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // Select color scheme based on dark/light preference
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    // Select AppTheme colors based on dark/light preference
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
            val window = (view.context as Activity).window
            // Use appropriate status bar color based on theme
            window.statusBarColor = if (darkTheme) {
                DarkAppThemeColors.ScreenBackground.toArgb()
            } else {
                LightAppThemeColors.ScreenBackground.toArgb()
            }
            window.navigationBarColor = if (darkTheme) {
                DarkAppThemeColors.NavBarBackground.toArgb()
            } else {
                LightAppThemeColors.NavBarBackground.toArgb()
            }
            WindowCompat.getInsetsController(window, view).apply {
                // Light status bar icons for dark theme, dark icons for light theme
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    // Provide both Material theme and custom AppTheme colors
    ProvideAppThemeColors(colors = appThemeColors) {
        CompositionLocalProvider(LocalDensity provides effectiveDensity) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = Typography,
                content = content
            )
        }
    }
}