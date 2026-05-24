package com.astro.vajra.ui.theme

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
import com.astro.vajra.core.common.Language
import com.astro.vajra.data.localization.LocalLanguage

// ============================================================================
// NEO-VEDIC MATERIAL 3 COLOR SCHEMES
// "Ethereal Vedic Grid" Design Language
// Synchronized with AstroWeb design system
// ============================================================================

private val DarkColorScheme = darkColorScheme(
    // Primary colors - Deep Indigo inverted for dark
    primary = Color(0xFFE0E4EC),
    onPrimary = Color(0xFF0F1018),
    primaryContainer = Color(0xFF1E2030),
    onPrimaryContainer = Color(0xFFE8EAEE),

    // Secondary colors - Teal for accent
    secondary = VedicTealLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1A3040),
    onSecondaryContainer = Color(0xFFA8D4E8),

    // Tertiary colors - Mars Red accent
    tertiary = MarsRedLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF3A1A1A),
    onTertiaryContainer = Color(0xFFF8DADA),

    // Background & Surface - Deep Cosmic Night
    background = DarkVellum,
    onBackground = Color(0xFFE8EAEE),
    surface = DarkPaper,
    onSurface = Color(0xFFE8EAEE),
    surfaceVariant = DarkPaperHover,
    onSurfaceVariant = Color(0xFFA0A4B0),

    // Outline
    outline = DarkBorderStrong,
    outlineVariant = Color(0xFF303440),

    // Inverse
    inverseSurface = Vellum,
    inverseOnSurface = CosmicIndigo,
    inversePrimary = CosmicIndigo,

    // Error
    error = Color(0xFFEF5350),
    onError = Color.White,
    errorContainer = Color(0xFF3A1414),
    onErrorContainer = Color(0xFFF8DADA),

    // Surface tints
    surfaceTint = Color(0xFFE0E4EC),
    scrim = Color(0xFF000000)
)

private val LightColorScheme = lightColorScheme(
    // Primary colors - Deep Indigo as ink
    primary = CosmicIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E9EE),
    onPrimaryContainer = CosmicIndigo,

    // Secondary colors - Teal accent
    secondary = VedicTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEAF0),
    onSecondaryContainer = VedicTealDark,

    // Tertiary colors - Mars Red
    tertiary = MarsRed,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0DFDF),
    onTertiaryContainer = MarsRedDark,

    // Background & Surface - Clean Neutral
    background = Vellum,
    onBackground = CosmicIndigo,
    surface = Color.White,
    onSurface = CosmicIndigo,
    surfaceVariant = PressedPaper,
    onSurfaceVariant = SlateMuted,

    // Outline - Borders
    outline = BorderStrong,
    outlineVariant = BorderSubtle,

    // Inverse
    inverseSurface = CosmicIndigo,
    inverseOnSurface = Color.White,
    inversePrimary = Color(0xFFE0E4EC),

    // Error
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFDEAEA),
    onErrorContainer = Color(0xFF7F1D1D),

    // Surface tints
    surfaceTint = CosmicIndigo,
    scrim = Color(0x40000000)
)

/**
 * Main theme composable for AstroVajra
 *
 * @param darkTheme Whether to use dark theme. If not specified, follows system preference.
 * @param dynamicColor Whether to use dynamic color (Material You). Not currently used.
 * @param content The content to render with this theme.
 */
@Composable
fun AstroVajraTheme(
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