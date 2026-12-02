package com.jyotish.sakha.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign

// ============================================================================
// JYOTISHSAKHA THEME COLOURS
//
// The resolved palette for one appearance. Screens read it through
// `AppTheme.*` (or `LocalAppThemeColors.current`) and never hold a literal
// colour of their own, so light and dark stay in step by construction.
//
// Marked @Immutable: every field is a value type that never changes after
// construction, which lets Compose skip any composable taking one as a
// parameter instead of re-running it on each theme read.
// ============================================================================

@Immutable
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
    /** A sheet that holds raised cards (profile switcher): darker than the page so the cards read. */
    val SheetSurface: Color,
    val SheetItem: Color,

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
// DARK — cool ink. The night ramp is blue-black so the app reads as sky.
// ============================================================================
val DarkAppThemeColors = AppThemeColors(
    ScreenBackground = NightBase,
    CardBackground = NightCard,
    CardBackgroundElevated = NightSunken,
    SurfaceColor = NightSheet,

    AccentPrimary = MoonBase,
    AccentSecondary = MoonMuted,
    AccentGold = PlanetJupiterDark,
    AccentTeal = DarkTealFg,

    TextPrimary = MoonBase,
    TextSecondary = MoonBody,
    TextMuted = MoonMuted,
    TextSubtle = MoonFaint,

    BorderColor = NightLine,
    DividerColor = NightLine,

    ChipBackground = NightChip,
    ChipBackgroundSelected = MoonBase,
    ButtonBackground = MoonBase,
    ButtonText = NightBase,

    SuccessColor = PositiveDark,
    WarningColor = CautionDark,
    ErrorColor = NegativeDark,
    InfoColor = InfoDark,

    ChartBackground = NightCard,
    ChartBorder = NightLineStrong,

    PlanetSun = PlanetSunDark,
    PlanetMoon = PlanetMoonDark,
    PlanetMars = PlanetMarsDark,
    PlanetMercury = PlanetMercuryDark,
    PlanetJupiter = PlanetJupiterDark,
    PlanetVenus = PlanetVenusDark,
    PlanetSaturn = PlanetSaturnDark,
    PlanetRahu = PlanetRahuDark,
    PlanetKetu = PlanetKetuDark,

    NavBarBackground = NightSheet,
    NavItemSelected = MoonBase,
    NavItemUnselected = MoonMuted,
    NavIndicator = NightSunken,

    BottomSheetBackground = NightSheet,
    BottomSheetHandle = NightLineStrong,
    SheetSurface = NightSheet,
    SheetItem = NightSheetRaised,

    PredictionCardToday = NightCard,
    PredictionCardTomorrow = NightCard,
    PredictionCardWeekly = NightCard,

    LifeAreaCareer = PlanetJupiterDark,
    LifeAreaLove = PlanetMarsDark,
    LifeAreaHealth = PositiveDark,
    LifeAreaGrowth = InfoDark,
    LifeAreaFinance = CautionDark,
    LifeAreaSpiritual = PlanetVenusDark,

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

    InputBackground = NightSunken,
    DialogBackground = NightSheet,
    ScrimColor = Color(0xB3000000),

    isDark = true
)

// ============================================================================
// LIGHT — paper. One page grey, one white card, one line.
// ============================================================================
val LightAppThemeColors = AppThemeColors(
    ScreenBackground = PaperBase,
    CardBackground = PaperCard,
    CardBackgroundElevated = PaperCard,
    SurfaceColor = PaperCard,

    AccentPrimary = InkBase,
    AccentSecondary = InkMuted,
    AccentGold = PlanetJupiter,
    AccentTeal = TealFg,

    TextPrimary = InkBase,
    TextSecondary = InkBody,
    TextMuted = InkMuted,
    TextSubtle = InkFaint,

    BorderColor = PaperLine,
    DividerColor = PaperLine,

    ChipBackground = PaperChip,
    ChipBackgroundSelected = InkBase,
    ButtonBackground = InkBase,
    ButtonText = PaperCard,

    SuccessColor = PositiveLight,
    WarningColor = CautionLight,
    ErrorColor = NegativeLight,
    InfoColor = InfoLight,

    ChartBackground = PaperCard,
    ChartBorder = PaperLineStrong,

    PlanetSun = PlanetSun,
    PlanetMoon = PlanetMoon,
    PlanetMars = PlanetMars,
    PlanetMercury = PlanetMercury,
    PlanetJupiter = PlanetJupiter,
    PlanetVenus = PlanetVenus,
    PlanetSaturn = PlanetSaturn,
    PlanetRahu = PlanetRahu,
    PlanetKetu = PlanetKetu,

    NavBarBackground = PaperCard,
    NavItemSelected = InkBase,
    NavItemUnselected = InkMuted,
    NavIndicator = PaperSunken,

    BottomSheetBackground = PaperCard,
    BottomSheetHandle = PaperLineStrong,
    SheetSurface = PaperSheetWell,
    SheetItem = PaperCard,

    PredictionCardToday = PaperCard,
    PredictionCardTomorrow = PaperCard,
    PredictionCardWeekly = PaperCard,

    LifeAreaCareer = PlanetJupiter,
    LifeAreaLove = PlanetMars,
    LifeAreaHealth = PositiveLight,
    LifeAreaGrowth = InfoLight,
    LifeAreaFinance = CautionLight,
    LifeAreaSpiritual = PlanetVenus,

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

    InputBackground = PaperSunken,
    DialogBackground = PaperCard,
    ScrimColor = Color(0x66141414),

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

    val SheetSurface: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.SheetSurface

    val SheetItem: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppThemeColors.current.SheetItem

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

    // Surfaces that are not cards: fields, dialogs, and the scrim behind them.
    val InputBackground: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.InputBackground
    val DialogBackground: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.DialogBackground
    val ScrimColor: Color
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.ScrimColor

    /** True when the night ramp is active. For code that must branch on it. */
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalAppThemeColors.current.isDark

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
        else -> LocalAppThemeColors.current.TextSecondary
    }

    /**
     * Element colour for a zodiac sign, resolved against the current ramp.
     *
     * The four elements keep their families across both appearances — fire
     * warm, earth green, air blue, water violet — but the dark set is lifted
     * so a sign badge stays legible on the night card.
     */
    @Composable
    @ReadOnlyComposable
    fun getSignColor(sign: ZodiacSign): Color =
        signColor(sign, LocalAppThemeColors.current.isDark)

    /** Non-composable variant for draw scopes and Canvas code. */
    fun signColor(sign: ZodiacSign, isDark: Boolean): Color = if (isDark) {
        when (sign) {
            ZodiacSign.ARIES -> Color(0xFFF09A86)
            ZodiacSign.LEO -> Color(0xFFE9A972)
            ZodiacSign.SAGITTARIUS -> Color(0xFFE2B98A)
            ZodiacSign.TAURUS -> Color(0xFF6FD3A6)
            ZodiacSign.VIRGO -> Color(0xFFA8CE96)
            ZodiacSign.CAPRICORN -> Color(0xFFD1AC97)
            ZodiacSign.GEMINI -> Color(0xFF8FBCE0)
            ZodiacSign.LIBRA -> Color(0xFF86C4C4)
            ZodiacSign.AQUARIUS -> Color(0xFF9E9ED0)
            ZodiacSign.CANCER -> Color(0xFFB2A2E4)
            ZodiacSign.SCORPIO -> Color(0xFFD292BC)
            ZodiacSign.PISCES -> Color(0xFF8FB4E4)
        }
    } else {
        when (sign) {
            ZodiacSign.ARIES -> Color(0xFFB4543F)
            ZodiacSign.LEO -> Color(0xFFB05A1C)
            ZodiacSign.SAGITTARIUS -> Color(0xFF9C6230)
            ZodiacSign.TAURUS -> Color(0xFF2E7D5B)
            ZodiacSign.VIRGO -> Color(0xFF5E8250)
            ZodiacSign.CAPRICORN -> Color(0xFF7A5A4C)
            ZodiacSign.GEMINI -> Color(0xFF3C6E93)
            ZodiacSign.LIBRA -> Color(0xFF3F7373)
            ZodiacSign.AQUARIUS -> Color(0xFF4E4E7C)
            ZodiacSign.CANCER -> Color(0xFF63509C)
            ZodiacSign.SCORPIO -> Color(0xFF7A3B63)
            ZodiacSign.PISCES -> Color(0xFF3A67A0)
        }
    }

    /** Planet colour outside composition (Canvas, exporters, notifications). */
    fun planetColor(planet: Planet, isDark: Boolean): Color =
        (if (isDark) DarkAppThemeColors else LightAppThemeColors).let { c ->
            when (planet) {
                Planet.SUN -> c.PlanetSun
                Planet.MOON -> c.PlanetMoon
                Planet.MARS -> c.PlanetMars
                Planet.MERCURY -> c.PlanetMercury
                Planet.JUPITER -> c.PlanetJupiter
                Planet.VENUS -> c.PlanetVenus
                Planet.SATURN -> c.PlanetSaturn
                Planet.RAHU -> c.PlanetRahu
                Planet.KETU -> c.PlanetKetu
                else -> c.TextSecondary
            }
        }

    /**
     * Verdict colour: the one place a value's *meaning* is allowed to pick a
     * hue. Screens that score something (strength, compatibility, dosha
     * severity) route through here so "good" looks the same everywhere.
     */
    @Composable
    @ReadOnlyComposable
    fun verdictColor(fraction: Float): Color {
        val c = LocalAppThemeColors.current
        return when {
            fraction >= 0.66f -> c.SuccessColor
            fraction >= 0.33f -> c.WarningColor
            else -> c.ErrorColor
        }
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