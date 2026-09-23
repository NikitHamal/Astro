package com.jyotish.sakha.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// EDITORIAL REFERENCE PALETTE — "Anti-tech print pamphlet"
// Source: design reference §4.1
// Monochrome warm-grey ramp, no brand colour. Two 30%-opacity washes carry
// positive/negative meaning as HIGHLIGHT BACKGROUNDS, never text colours.
// ============================================================================

// Core ramp (light)
val PagePaper = Color(0xFFF7F7F7)          // page background
val PaperCard = Color(0xFFFBFBFB)          // card / raised surface
val PaperWhite = Color(0xFFFFFFFF)         // forms, inputs
val InkBlack = Color(0xFF141414)           // ink / dark surface / headings
val SoftInk = Color(0xFF252525)        // inputs inside dark sections
val BodyGrey = Color(0xFF575657)          // workhorse body text
// Labels and secondary meta. Was #A6A6A6, which measures 2.4:1 on the white
// card and 2.3:1 on the page - under the 4.5:1 WCAG AA floor, and the reason
// the light theme read as washed out. #6E6E6E clears it at 5.1:1 / 4.7:1.
val MutedGrey = Color(0xFF6E6E6E)
val HairlineGrey = Color(0xFFC7C7C7)      // signature 0.5px card outline
val BorderAltGrey = Color(0xFFD6D6D6)     // input borders, dark-section borders
val ChipGrey = Color(0xFFE8E8E8)          // inline span chips in cards
val ErrorRed = Color(0xFFD0021B)         // error text, .red
val FocusCyan = Color(0xFF03B2CB)     // third-party focus ring only

// Semantic washes — 30% opacity HIGHLIGHT BACKGROUNDS (DESIGN.md §4.1)
val NegativeWash = Color(0x4DF39090)       // rgba(243,144,144,.3) — negative/retrograde
val PositiveWash = Color(0x4D90CAF3)      // rgba(144,202,243,.3) — positive/harmony
val PaleYellowChip = Color(0xFFFDEFC6)
val PaleGreenChip = Color(0xFFD9EAD3)

// Perspective-grid canvas inks (DESIGN.md §4.6)
val GridLine = Color(0x73E7E7E7)      // #e7e7e7 @45%
val GridConverge = Color(0xD1E8E8E8)  // #e8e8e8 @82%

// Dark-mode inversion of the same ramp (app keeps type+grid, inverts surface)
val DarkPage = Color(0xFF141414)
val DarkCard = Color(0xFF1E1E1E)
val DarkCardElevated = Color(0xFF252525)
val DarkBodyGrey = Color(0xFFC9C9C9)
val DarkMutedGrey = Color(0xFFA6A6A6)
val DarkHairline = Color(0xFF3A3A3A)
val DarkBorderAlt = Color(0xFF4A4A4A)
val DarkChipGrey = Color(0xFF2A2A2A)

// ============================================================================
// BACKWARD-COMPAT MAPPING — old Neo-Vedic names -> Editorial ramp
// Keeps ~100 existing screens compiling while the visual language changes.
// ============================================================================

// Primary Palette — ink replaces indigo
val CosmicIndigo = InkBlack
val CosmicIndigoLight = Color(0xFF2D2D2D)
val CosmicIndigoDark = InkBlack

// Background Palette — warm grey ramp
val Vellum = PagePaper
val PressedPaper = PaperCard
val PaperHover = Color(0xFFF0F0F0)
val PaperDark = BorderAltGrey

// Accent — Editorial refuses a brand colour; gold becomes ink, kept for API compat
val VedicGold = InkBlack
val VedicGoldLight = Color(0xFF4A4A4A)
val VedicGoldDark = InkBlack
val VedicGoldSubtle = Color(0x14000000)

// Mars Red -> Editorial error red
val MarsRed = ErrorRed
val MarsRedLight = Color(0xFFE07070)
val MarsRedDark = Color(0xFF8A0A1B)
val MarsRedSubtle = NegativeWash

// Secondary Accent — neutralised to ink/grey
val VedicTeal = InkBlack
val VedicTealLight = MutedGrey
val VedicTealDark = InkBlack

// Muted Text
val SlateMuted = BodyGrey
val SlateLight = MutedGrey
val SlateDark = BodyGrey

// Border Color — the signature hairline
val BorderSubtle = HairlineGrey
val BorderStrong = Color(0xFFBDBDBD)   // card outline: present without being a rule

// ============================================================================
// DARK MODE PALETTE
// ============================================================================
val DarkVellum = DarkPage
val DarkPaper = DarkCard
val DarkPaperHover = DarkCardElevated
val DarkBorderSubtle = DarkHairline
val DarkBorderStrong = DarkBorderAlt
val DarkSlateMuted = DarkMutedGrey

// ============================================================================
// FEATURE ACCENT TOKENS — neutralised to washes + chip (no hue per Editorial)
// Positive = blue wash, negative = red wash, neutral = chip grey.
// Names kept for compat; values now monochrome.
// ============================================================================
val OrangeBg = PaleYellowChip
val OrangeFg = InkBlack
val PurpleBg = ChipGrey
val PurpleFg = InkBlack
val GreenBg = PaleGreenChip
val GreenFg = InkBlack
val BlueBg = Color(0x4D90CAF3)
val BlueFg = InkBlack
val RedBg = Color(0x4DF39090)
val RedFg = ErrorRed
val AmberBg = PaleYellowChip
val AmberFg = InkBlack
val TealBg = ChipGrey
val TealFg = InkBlack
val IndigoBg = ChipGrey
val IndigoFg = InkBlack
val CyanBg = Color(0x4D90CAF3)
val CyanFg = InkBlack
val PinkBg = Color(0x4DF39090)
val PinkFg = InkBlack

// Dark theme feature accent tokens — washes on dark
val DarkOrangeBg = Color(0xFF2A2415)
val DarkOrangeFg = Color(0xFFE8DCC0)
val DarkPurpleBg = DarkChipGrey
val DarkPurpleFg = DarkBodyGrey
val DarkGreenBg = Color(0xFF16241A)
val DarkGreenFg = Color(0xFFC8DCC8)
val DarkBlueBg = Color(0xFF15202A)
val DarkBlueFg = Color(0xFFB8D4E8)
val DarkRedBg = Color(0xFF2A1515)
val DarkRedFg = Color(0xFFE8B8B8)
val DarkAmberBg = Color(0xFF2A2415)
val DarkAmberFg = Color(0xFFE8DCC0)
val DarkTealBg = DarkChipGrey
val DarkTealFg = DarkBodyGrey
val DarkIndigoBg = DarkChipGrey
val DarkIndigoFg = DarkBodyGrey
val DarkCyanBg = Color(0xFF15202A)
val DarkCyanFg = Color(0xFFB8D4E8)
val DarkPinkBg = Color(0xFF2A1515)
val DarkPinkFg = Color(0xFFE8B8B8)

// ============================================================================
// LEGACY COMPAT
// ============================================================================
val PrimaryDark = CosmicIndigo
val PrimaryLight = CosmicIndigoLight
val PrimaryContainer = ChipGrey
val OnPrimaryContainer = CosmicIndigo

val SecondaryDark = VedicTeal
val SecondaryLight = ChipGrey
val SecondaryContainer = Color(0xFF1A1A1A)
val OnSecondaryContainer = Color(0xFFD8D8D8)

val TertiaryDark = MarsRed
val TertiaryLight = MarsRedLight
val TertiaryContainer = NegativeWash
val OnTertiaryContainer = MarsRedDark

val BackgroundDark = DarkVellum
val SurfaceDark = DarkPaper
val SurfaceVariant = DarkPaperHover
val SurfaceElevated = Color(0xFF252525)
val SurfaceHighest = Color(0xFF2D2D2D)

val OnBackgroundDark = Color(0xFFFBFBFB)
val OnSurfaceDark = Color(0xFFFBFBFB)
val OnSurfaceVariant = Color(0xFFA6A6A6)
val TextMuted = SlateMuted
val TextSubtle = SlateDark

val OutlineDark = DarkBorderSubtle
val OutlineVariant = Color(0xFF3A3A3A)

val ErrorDark = Color(0xFFEF5350)
val ErrorContainer = Color(0xFF2A1515)
val SuccessDark = Color(0xFFA0D8A0)
val SuccessContainer = Color(0xFF16241A)
val WarningDark = Color(0xFFE8C060)
val WarningContainer = Color(0xFF2A2415)

// Chart-specific colors — hairline SVG wheel (DESIGN.md §5.8: 36 paths/29 lines)
val ChartBackground = PressedPaper
val ChartBorder = CosmicIndigo
val ChartHouseLine = CosmicIndigo
val ChartPlanetText = CosmicIndigo
val ChartAscendant = CosmicIndigo
val ChartHouseNumber = SlateMuted
val ChartRetrogradeIndicator = MarsRed

// Planet glyphs — rendered as monochrome Unicode inline in prose per Editorial
// (DESIGN.md §5.8 / §10). Kept distinct only where calculation semantics need it.
val PlanetSun = Color(0xFF141414)
val PlanetMoon = Color(0xFF575657)
val PlanetMars = Color(0xFF8A0A1B)
val PlanetMercury = Color(0xFF3A3A3A)
val PlanetJupiter = Color(0xFF141414)
val PlanetVenus = Color(0xFF575657)
val PlanetSaturn = Color(0xFF141414)
val PlanetRahu = Color(0xFF575657)
val PlanetKetu = Color(0xFF575657)
