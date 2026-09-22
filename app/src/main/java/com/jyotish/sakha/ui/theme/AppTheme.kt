package com.jyotish.sakha.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign

// ============================================================================
// NEO-VEDIC APP THEME COLORS
// "Ethereal Vedic Grid" Design Language
// Synchronized with AstroWeb design system
// ============================================================================

data class AppThemeColors(
    // Primary Background Colors
    val ScreenBackground: Color,
    val CardBackground: Color,
    val CardBackgroundElevated: Color,
    val SurfaceColor: Color,

    // Accent Colors
    val AccentPrimary: Color,
    val AccentSecondary: Color,
    val AccentGold: Color,
    val AccentTeal: Color,

    // Text Colors
    val TextPrimary: Color,
    val TextSecondary: Color,
    val TextMuted: Color,
    val TextSubtle: Color,

    // Border and Divider Colors
    val BorderColor: Color,
    val DividerColor: Color,

    // Interactive Element Colors
    val ChipBackground: Color,
    val ChipBackgroundSelected: Color,
    val ButtonBackground: Color,
    val ButtonText: Color,

    // Status Colors
    val SuccessColor: Color,
    val WarningColor: Color,
    val ErrorColor: Color,
    val InfoColor: Color,

    // Chart-Specific Colors
    val ChartBackground: Color,
    val ChartBorder: Color,

    // Planet Colors
    val PlanetSun: Color,
    val PlanetMoon: Color,
    val PlanetMars: Color,
    val PlanetMercury: Color,
    val PlanetJupiter: Color,
    val PlanetVenus: Color,
    val PlanetSaturn: Color,
    val PlanetRahu: Color,
    val PlanetKetu: Color,

    // Navigation Colors
    val NavBarBackground: Color,
    val NavItemSelected: Color,
    val NavItemUnselected: Color,
    val NavIndicator: Color,

    // Bottom Sheet Colors
    val BottomSheetBackground: Color,
    val BottomSheetHandle: Color,

    // Prediction Card Colors
    val PredictionCardToday: Color,
    val PredictionCardTomorrow: Color,
    val PredictionCardWeekly: Color,

    // Life Area Colors
    val LifeAreaCareer: Color,
    val LifeAreaLove: Color,
    val LifeAreaHealth: Color,
    val LifeAreaGrowth: Color,
    val LifeAreaFinance: Color,
    val LifeAreaSpiritual: Color,

    // Feature Accent Colors (paired bg/fg)
    val OrangeBg: Color,
    val OrangeFg: Color,
    val PurpleBg: Color,
    val PurpleFg: Color,
    val GreenBg: Color,
    val GreenFg: Color,
    val BlueBg: Color,
    val BlueFg: Color,
    val RedBg: Color,
    val RedFg: Color,
    val AmberBg: Color,
    val AmberFg: Color,
    val TealBg: Color,
    val TealFg: Color,
    val IndigoBg: Color,
    val IndigoFg: Color,
    val CyanBg: Color,
    val CyanFg: Color,
    val PinkBg: Color,
    val PinkFg: Color,

    // Additional Colors
    val InputBackground: Color,
    val DialogBackground: Color,
    val ScrimColor: Color,

    // Is dark theme flag
    val isDark: Boolean
)

// ============================================================================
// DARK THEME - Deep Cosmic Night (synchronized with AstroWeb .dark-theme)
// ============================================================================
val DarkAppThemeColors = AppThemeColors(
    // Primary Background Colors — dark inversion of Editorial ramp
    ScreenBackground = DarkVellum,
    CardBackground = DarkPaper,
    CardBackgroundElevated = DarkPaperHover,
    SurfaceColor = DarkPaper,

    // Accent Colors — monochrome: ink/white inversion on press (§5.2)
    AccentPrimary = Color(0xFFFBFBFB),
    AccentSecondary = MutedGrey,
    AccentGold = Color(0xFFD4AF37),
    AccentTeal = MutedGrey,

    // Text Colors
    TextPrimary = Color(0xFFFBFBFB),
    TextSecondary = DarkBodyGrey,
    TextMuted = DarkSlateMuted,
    TextSubtle = Color(0xFF8A8A8A),

    // Border and Divider Colors — hairlines
    BorderColor = DarkBorderStrong,
    DividerColor = Color(0xFF3A3A3A),

    // Interactive Element Colors — full inversion on press, no tint
    ChipBackground = DarkChipGrey,
    ChipBackgroundSelected = Color(0xFF3A3A3A),
    ButtonBackground = Color(0xFFFBFBFB),
    ButtonText = InkBlack,

    // Status Colors — washes carry meaning, type stays full contrast
    SuccessColor = Color(0xFFA0D8A0),
    WarningColor = Color(0xFFE8C060),
    ErrorColor = ErrorRed,
    InfoColor = Color(0xFF8A9AB0),

    // Chart-Specific Colors — hairline SVG wheel
    ChartBackground = DarkVellum,
    ChartBorder = Color(0xFFFBFBFB),

    // Planet Colors
    PlanetSun = Color(0xFFD2691E),
    PlanetMoon = Color(0xFF8C8F96),
    PlanetMars = MarsRedLight,
    PlanetMercury = Color(0xFF5AAF6E),
    PlanetJupiter = Color(0xFFD4AF37),
    PlanetVenus = Color(0xFF9370DB),
    PlanetSaturn = Color(0xFF4169E1),
    PlanetRahu = Color(0xFF7A7AAF),
    PlanetKetu = Color(0xFFA08070),

    // Navigation Colors — active by weight, not colour (§8.1)
    NavBarBackground = DarkVellum,
    NavItemSelected = Color(0xFFFBFBFB),
    NavItemUnselected = DarkSlateMuted,
    NavIndicator = Color(0x14FFFFFF),

    // Bottom Sheet Colors
    BottomSheetBackground = DarkCard,
    BottomSheetHandle = DarkBorderStrong,

    // Prediction Card Colors
    PredictionCardToday = DarkCard,
    PredictionCardTomorrow = DarkCardElevated,
    PredictionCardWeekly = Color(0xFF222222),

    // Life Area Colors
    LifeAreaCareer = Color(0xFFD4AF37),
    LifeAreaLove = MarsRedLight,
    LifeAreaHealth = Color(0xFFA0E8C0),
    LifeAreaGrowth = Color(0xFF80B0E0),
    LifeAreaFinance = Color(0xFFE8C060),
    LifeAreaSpiritual = Color(0xFFC0A0E0),

    // Feature Accent Colors (dark theme)
    OrangeBg = DarkOrangeBg,
    OrangeFg = DarkOrangeFg,
    PurpleBg = DarkPurpleBg,
    PurpleFg = DarkPurpleFg,
    GreenBg = DarkGreenBg,
    GreenFg = DarkGreenFg,
    BlueBg = DarkBlueBg,
    BlueFg = DarkBlueFg,
    RedBg = DarkRedBg,
    RedFg = DarkRedFg,
    AmberBg = DarkAmberBg,
    AmberFg = DarkAmberFg,
    TealBg = DarkTealBg,
    TealFg = DarkTealFg,
    IndigoBg = DarkIndigoBg,
    IndigoFg = DarkIndigoFg,
    CyanBg = DarkCyanBg,
    CyanFg = DarkCyanFg,
    PinkBg = DarkPinkBg,
    PinkFg = DarkPinkFg,

    // Additional Colors
    InputBackground = SoftInk,
    DialogBackground = DarkCard,
    ScrimColor = Color(0x80000000),

    // Is dark theme flag
    isDark = true
)

// ============================================================================
// LIGHT THEME - Clean Neutral (synchronized with AstroWeb :root)
// ============================================================================
val LightAppThemeColors = AppThemeColors(
    // Primary Background Colors — Editorial page + white app cards over grid (§8.1)
    ScreenBackground = Vellum,
    CardBackground = Color.White,
    CardBackgroundElevated = Color.White,
    SurfaceColor = Vellum,

    // Accent Colors — monochrome inversion
    AccentPrimary = CosmicIndigo,
    AccentSecondary = SlateMuted,
    AccentGold = CosmicIndigo,
    AccentTeal = SlateMuted,

    // Text Colors — body #575657, headline #141414, muted #a6a6a6
    TextPrimary = CosmicIndigo,
    TextSecondary = SlateMuted,
    TextMuted = SlateLight,
    TextSubtle = SlateLight,

    // Border and Divider Colors — .5px hairline #c7c7c7
    BorderColor = BorderStrong,
    DividerColor = BorderSubtle,

    // Interactive Element Colors — full inversion #141414<->#fbfbfb (§5.2)
    ChipBackground = ChipGrey,
    ChipBackgroundSelected = InkBlack,
    ButtonBackground = CosmicIndigo,
    ButtonText = Color.White,

    // Status Colors — washes as highlight backgrounds, type at full contrast
    SuccessColor = Color(0xFF2E6B34),
    WarningColor = Color(0xFF8A5A00),
    ErrorColor = ErrorRed,
    InfoColor = BodyGrey,

    // Chart-Specific Colors — hairline SVG wheel
    ChartBackground = PressedPaper,
    ChartBorder = CosmicIndigo,

    // Planet Colors
    PlanetSun = Color(0xFFD2691E),
    PlanetMoon = SlateMuted,
    PlanetMars = MarsRed,
    PlanetMercury = Color(0xFF4A8B5E),
    PlanetJupiter = VedicGold,
    PlanetVenus = Color(0xFF9370DB),
    PlanetSaturn = Color(0xFF4169E1),
    PlanetRahu = Color(0xFF5C5C8A),
    PlanetKetu = Color(0xFF8B6B5C),

    // Navigation Colors — active by weight not colour
    NavBarBackground = Vellum,
    NavItemSelected = CosmicIndigo,
    NavItemUnselected = SlateLight,
    NavIndicator = Color(0x14000000),

    // Bottom Sheet Colors
    BottomSheetBackground = Color.White,
    BottomSheetHandle = BorderStrong,

    // Prediction Card Colors
    PredictionCardToday = Color.White,
    PredictionCardTomorrow = PressedPaper,
    PredictionCardWeekly = ChipGrey,

    // Life Area Colors
    LifeAreaCareer = VedicGoldDark,
    LifeAreaLove = MarsRed,
    LifeAreaHealth = Color(0xFF065F46),
    LifeAreaGrowth = Color(0xFF1E40AF),
    LifeAreaFinance = VedicGold,
    LifeAreaSpiritual = Color(0xFF5B21B6),

    // Feature Accent Colors (light theme)
    OrangeBg = OrangeBg,
    OrangeFg = OrangeFg,
    PurpleBg = PurpleBg,
    PurpleFg = PurpleFg,
    GreenBg = GreenBg,
    GreenFg = GreenFg,
    BlueBg = BlueBg,
    BlueFg = BlueFg,
    RedBg = RedBg,
    RedFg = RedFg,
    AmberBg = AmberBg,
    AmberFg = AmberFg,
    TealBg = TealBg,
    TealFg = TealFg,
    IndigoBg = IndigoBg,
    IndigoFg = IndigoFg,
    CyanBg = CyanBg,
    CyanFg = CyanFg,
    PinkBg = PinkBg,
    PinkFg = PinkFg,

    // Additional Colors
    InputBackground = Color.White,
    DialogBackground = Color.White,
    ScrimColor = Color(0x40000000),

    // Is dark theme flag
    isDark = false
)

/**
 * CompositionLocal for accessing theme colors
 */
val LocalAppThemeColors = staticCompositionLocalOf { DarkAppThemeColors }

/**
 * App Theme object for accessing current theme colors
 *
 * IMPORTANT: In Composable functions, use LocalAppThemeColors.current for theme-aware colors.
 * The static getters on this object are DEPRECATED and only kept for backward compatibility.
 * They always return dark theme colors regardless of the actual theme setting.
 *
 * For new code, always use:
 *   val colors = LocalAppThemeColors.current
 *   colors.ScreenBackground // etc.
 */
object AppTheme {
    // Current theme accessor for Composables - USE THIS FOR THEME-AWARE COLORS
    val current: AppThemeColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current

    // COMPOSABLE THEME-AWARE ACCESSORS
    val ScreenBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.ScreenBackground

    val CardBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.CardBackground

    val CardBackgroundElevated: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.CardBackgroundElevated

    val SurfaceColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.SurfaceColor

    val AccentPrimary: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.AccentPrimary

    val AccentSecondary: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.AccentSecondary

    val AccentGold: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.AccentGold

    val AccentTeal: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.AccentTeal

    val TextPrimary: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.TextPrimary

    val TextSecondary: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.TextSecondary

    val TextMuted: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.TextMuted

    val TextSubtle: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.TextSubtle

    val BorderColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.BorderColor

    val DividerColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.DividerColor

    val ChipBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.ChipBackground

    val ChipBackgroundSelected: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.ChipBackgroundSelected

    val ButtonBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.ButtonBackground

    val ButtonText: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.ButtonText

    val SuccessColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.SuccessColor

    val WarningColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.WarningColor

    val ErrorColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.ErrorColor

    val InfoColor: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.InfoColor

    val ChartBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.ChartBackground

    val ChartBorder: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.ChartBorder

    val PlanetSun: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetSun

    val PlanetMoon: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetMoon

    val PlanetMars: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetMars

    val PlanetMercury: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetMercury

    val PlanetJupiter: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetJupiter

    val PlanetVenus: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetVenus

    val PlanetSaturn: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetSaturn

    val PlanetRahu: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetRahu

    val PlanetKetu: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PlanetKetu

    val NavBarBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.NavBarBackground

    val NavItemSelected: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.NavItemSelected

    val NavItemUnselected: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.NavItemUnselected

    val NavIndicator: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.NavIndicator

    val BottomSheetBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.BottomSheetBackground

    val BottomSheetHandle: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.BottomSheetHandle

    val PredictionCardToday: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PredictionCardToday

    val PredictionCardTomorrow: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PredictionCardTomorrow

    val PredictionCardWeekly: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.PredictionCardWeekly

    val LifeAreaCareer: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.LifeAreaCareer

    val LifeAreaLove: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.LifeAreaLove

    val LifeAreaHealth: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.LifeAreaHealth

    val LifeAreaGrowth: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.LifeAreaGrowth

    val LifeAreaFinance: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.LifeAreaFinance

    val LifeAreaSpiritual: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.LifeAreaSpiritual

    // Feature accent color accessors
    val OrangeBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.OrangeBg
    val OrangeFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.OrangeFg
    val PurpleBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.PurpleBg
    val PurpleFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.PurpleFg
    val GreenBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.GreenBg
    val GreenFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.GreenFg
    val BlueBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.BlueBg
    val BlueFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.BlueFg
    val RedBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.RedBg
    val RedFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.RedFg
    val AmberBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.AmberBg
    val AmberFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.AmberFg
    val TealBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.TealBg
    val TealFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.TealFg
    val IndigoBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.IndigoBg
    val IndigoFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.IndigoFg
    val CyanBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.CyanBg
    val CyanFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.CyanFg
    val PinkBg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.PinkBg
    val PinkFg: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.PinkFg

    // Alias for backward compatibility
    val CardElevated: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.CardBackgroundElevated

    /**
     * Get color for a specific planet - Theme-aware composable function
     */
    @Composable
    @ReadOnlyComposable
    fun getPlanetColor(planet: Planet): Color = when (planet) {
        Planet.SUN -> LocalAppThemeColors.current.PlanetSun
        Planet.MOON -> LocalAppThemeColors.current.PlanetMoon
        Planet.MARS -> LocalAppThemeColors.current.PlanetMars
        Planet.MERCURY -> LocalAppThemeColors.current.PlanetMercury
        Planet.JUPITER -> LocalAppThemeColors.current.PlanetJupiter
        Planet.VENUS -> LocalAppThemeColors.current.PlanetVenus
        Planet.SATURN -> LocalAppThemeColors.current.PlanetSaturn
        Planet.RAHU -> LocalAppThemeColors.current.PlanetRahu
        Planet.KETU -> LocalAppThemeColors.current.PlanetKetu
        else -> LocalAppThemeColors.current.AccentGold
    }

    /**
     * Get color for a specific zodiac sign based on its element
     * Neo-Vedic palette: muted, sophisticated tones
     */
    fun getSignColor(sign: ZodiacSign): Color = when (sign) {
        // Fire signs - warm, muted flame
        ZodiacSign.ARIES -> Color(0xFFC26B5A)
        ZodiacSign.LEO -> Color(0xFFD2691E)
        ZodiacSign.SAGITTARIUS -> Color(0xFFBF7840)

        // Earth signs - grounded, organic
        ZodiacSign.TAURUS -> Color(0xFF4A8B5E)
        ZodiacSign.VIRGO -> Color(0xFF7A9E6B)
        ZodiacSign.CAPRICORN -> Color(0xFF8B6B5C)

        // Air signs - cool, cerebral
        ZodiacSign.GEMINI -> Color(0xFF5A8BAF)
        ZodiacSign.LIBRA -> Color(0xFF5C8C8C)
        ZodiacSign.AQUARIUS -> Color(0xFF5C5C8A)

        // Water signs - deep, intuitive
        ZodiacSign.CANCER -> Color(0xFF7B68AE)
        ZodiacSign.SCORPIO -> Color(0xFF8B4573)
        ZodiacSign.PISCES -> Color(0xFF4A7EB5)
    }
}

/**
 * Provider composable for theme colors
 */
@Composable
fun ProvideAppThemeColors(
    colors: AppThemeColors,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppThemeColors provides colors) {
        content()
    }
}