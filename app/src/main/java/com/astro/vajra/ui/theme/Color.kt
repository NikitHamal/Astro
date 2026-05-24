package com.astro.vajra.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// NEO-VEDIC MINIMALIST COLOR SYSTEM
// "Ethereal Vedic Grid" Design Language
// Synchronized with AstroWeb design system
// ============================================================================

// Primary Palette - Deep Indigo
val CosmicIndigo = Color(0xFF1B1B2F)
val CosmicIndigoLight = Color(0xFF2D3654)
val CosmicIndigoDark = Color(0xFF0E0E1A)

// Background Palette - Clean Neutral
val Vellum = Color(0xFFFAFAFA)
val PressedPaper = Color(0xFFF0F1F3)
val PaperHover = Color(0xFFE8E9EE)
val PaperDark = Color(0xFFD8DAE0)

// Accent - Vedic Gold
val VedicGold = Color(0xFFC5A059)
val VedicGoldLight = Color(0xFFD4B574)
val VedicGoldDark = Color(0xFFA88840)
val VedicGoldSubtle = Color(0x1AC5A059)

// Accent Sub - Mars Red (Malefic indicators)
val MarsRed = Color(0xFF8B3A3A)
val MarsRedLight = Color(0xFFE07070)
val MarsRedDark = Color(0xFF5A2222)
val MarsRedSubtle = Color(0x0D8B3A3A)

// Secondary Accent - Teal
val VedicTeal = Color(0xFF2E5A6A)
val VedicTealLight = Color(0xFF5DA0B8)
val VedicTealDark = Color(0xFF1A3540)

// Muted Text - Slate
val SlateMuted = Color(0xFF4A4A5A)
val SlateLight = Color(0xFFA0A4B0)
val SlateDark = Color(0xFF5A6070)

// Border Color
val BorderSubtle = Color(0xFFD8DAE0)
val BorderStrong = Color(0xFFB8BAC0)

// ============================================================================
// DARK MODE PALETTE - Deep Cosmic Night
// ============================================================================
val DarkVellum = Color(0xFF0F1018)
val DarkPaper = Color(0xFF181922)
val DarkPaperHover = Color(0xFF222430)
val DarkBorderSubtle = Color(0xFF303440)
val DarkBorderStrong = Color(0xFF505468)
val DarkSlateMuted = Color(0xFF7A7E8A)

// ============================================================================
// FEATURE ACCENT TOKENS (paired bg/fg)
// Synchronized with AstroWeb --color-orange-bg/fg etc.
// ============================================================================
val OrangeBg = Color(0xFFFEF3C7)
val OrangeFg = Color(0xFF92400E)
val PurpleBg = Color(0xFFEDE9FE)
val PurpleFg = Color(0xFF5B21B6)
val GreenBg = Color(0xFFD1FAE5)
val GreenFg = Color(0xFF065F46)
val BlueBg = Color(0xFFDBEAFE)
val BlueFg = Color(0xFF1E40AF)
val RedBg = Color(0xFFFEE2E2)
val RedFg = Color(0xFF991B1B)
val AmberBg = Color(0xFFFEF3C7)
val AmberFg = Color(0xFF92400E)
val TealBg = Color(0xFFCCFBF1)
val TealFg = Color(0xFF115E59)
val IndigoBg = Color(0xFFE0E7FF)
val IndigoFg = Color(0xFF3730A3)
val CyanBg = Color(0xFFCFFAFE)
val CyanFg = Color(0xFF155E75)
val PinkBg = Color(0xFFFCE7F3)
val PinkFg = Color(0xFF9D174D)

// Dark theme feature accent tokens
val DarkOrangeBg = Color(0xFF3A2A0A)
val DarkOrangeFg = Color(0xFFF0C060)
val DarkPurpleBg = Color(0xFF2A1A4A)
val DarkPurpleFg = Color(0xFFC0A0E0)
val DarkGreenBg = Color(0xFF0A2A1A)
val DarkGreenFg = Color(0xFFA0E8C0)
val DarkBlueBg = Color(0xFF0A1A3A)
val DarkBlueFg = Color(0xFF80B0E0)
val DarkRedBg = Color(0xFF3A1414)
val DarkRedFg = Color(0xFFF0A0A0)
val DarkAmberBg = Color(0xFF3A2A0A)
val DarkAmberFg = Color(0xFFF0C060)
val DarkTealBg = Color(0xFF0A2A2A)
val DarkTealFg = Color(0xFF80D0D0)
val DarkIndigoBg = Color(0xFF1A1A4A)
val DarkIndigoFg = Color(0xFFA0A0E0)
val DarkCyanBg = Color(0xFF0A2A3A)
val DarkCyanFg = Color(0xFF80C0E0)
val DarkPinkBg = Color(0xFF3A1A2A)
val DarkPinkFg = Color(0xFFE0A0C0)

// ============================================================================
// LEGACY COMPAT - Keep old names mapped to new palette
// ============================================================================
val PrimaryDark = CosmicIndigo
val PrimaryLight = CosmicIndigoLight
val PrimaryContainer = Color(0xFFE8E9EE)
val OnPrimaryContainer = CosmicIndigo

val SecondaryDark = VedicTeal
val SecondaryLight = Color(0xFFDCEAF0)
val SecondaryContainer = Color(0xFF1A3540)
val OnSecondaryContainer = Color(0xFFA8D4E8)

val TertiaryDark = MarsRed
val TertiaryLight = MarsRedLight
val TertiaryContainer = Color(0xFFF0DFDF)
val OnTertiaryContainer = MarsRedDark

val BackgroundDark = DarkVellum
val SurfaceDark = DarkPaper
val SurfaceVariant = DarkPaperHover
val SurfaceElevated = Color(0xFF252B3B)
val SurfaceHighest = Color(0xFF2D3446)

val OnBackgroundDark = Color(0xFFE8EAEE)
val OnSurfaceDark = Color(0xFFE8EAEE)
val OnSurfaceVariant = Color(0xFFA0A4B0)
val TextMuted = SlateMuted
val TextSubtle = SlateDark

val OutlineDark = DarkBorderSubtle
val OutlineVariant = Color(0xFF303440)

val ErrorDark = Color(0xFFEF5350)
val ErrorContainer = Color(0xFF3A1414)
val SuccessDark = Color(0xFFA0E8C0)
val SuccessContainer = Color(0xFF0A2A1A)
val WarningDark = Color(0xFFE8A317)
val WarningContainer = Color(0xFF3A2A0A)

// Chart-specific colors
val ChartBackground = PressedPaper
val ChartBorder = CosmicIndigo
val ChartHouseLine = CosmicIndigo
val ChartPlanetText = CosmicIndigo
val ChartAscendant = VedicGold
val ChartHouseNumber = SlateMuted
val ChartRetrogradeIndicator = MarsRed

// Planet-specific colors - Traditional Vedic associations
val PlanetSun = Color(0xFFD2691E)
val PlanetMoon = Color(0xFF8C8F96)
val PlanetMars = Color(0xFFB85C5C)
val PlanetMercury = Color(0xFF4A8B5E)
val PlanetJupiter = Color(0xFFC5A059)
val PlanetVenus = Color(0xFF9370DB)
val PlanetSaturn = Color(0xFF4169E1)
val PlanetRahu = Color(0xFF5C5C8A)
val PlanetKetu = Color(0xFF8B6B5C)