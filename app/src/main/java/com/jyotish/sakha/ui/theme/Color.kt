package com.jyotish.sakha.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// JYOTISHSAKHA — MODERN MINIMALIST PALETTE
//
// One ink, one paper, one card, one line. Colour is spent only where it
// carries meaning (a verdict, a planet, a sign element); everything that is
// merely structure is drawn in the neutral ramp.
//
// The dark ramp is not a neutral grey: it is a cool ink (#0E0E16 -> #2C2C3E)
// so night reads as sky rather than as switched-off paper. Values are lifted
// verbatim from the onboarding flow, which is the reference implementation.
// ============================================================================

// ---------------------------------------------------------------------------
// Light ramp — paper
// ---------------------------------------------------------------------------
val PaperBase = Color(0xFFF7F7F7)       // page
val PaperCard = Color(0xFFFFFFFF)       // card / raised surface
val PaperSunken = Color(0xFFF2F2F6)     // inputs, wells, unselected track
val PaperLine = Color(0xFFE5E5EB)       // 1dp card outline — the only rule
val PaperLineStrong = Color(0xFFD4D4DE) // dividers that must be seen
val PaperChip = Color(0xFFEDEDF2)       // inline chip fill

val InkBase = Color(0xFF141414)         // headings, primary ink, filled buttons
val InkBody = Color(0xFF52525E)         // workhorse body text (7.4:1 on paper)
val InkMuted = Color(0xFF7A7A88)        // labels, meta (4.6:1 on paper)
val PaperSheetWell = Color(0xFFE6E6EE)  // a sheet that cards stand on
val InkFaint = Color(0xFF9A9AA8)        // decorative only — never load-bearing

// ---------------------------------------------------------------------------
// Dark ramp — cool ink
// ---------------------------------------------------------------------------
val NightBase = Color(0xFF0E0E16)       // page
val NightCard = Color(0xFF181824)       // card / raised surface
val NightSunken = Color(0xFF20202C)     // inputs, wells
val NightSheet = Color(0xFF14141E)      // sheets, dialogs, nav bar
val NightLine = Color(0xFF2C2C3E)       // 1dp card outline
val NightLineStrong = Color(0xFF3A3A4E) // dividers that must be seen
val NightChip = Color(0xFF232332)       // inline chip fill
val NightSheetRaised = Color(0xFF262638) // a card standing on a sheet

val MoonBase = Color(0xFFFBFBFB)        // headings, primary ink on night
val MoonBody = Color(0xFFB9B9C8)        // body text
val MoonMuted = Color(0xFF8E8EA2)       // labels, meta
val MoonFaint = Color(0xFF6A6A7E)       // decorative only

// ---------------------------------------------------------------------------
// Semantic — the only hues in the structural UI. Low chroma on purpose:
// each pair clears 4.5:1 against its own surface.
// ---------------------------------------------------------------------------
val PositiveLight = Color(0xFF1F7A5A)
val PositiveDark = Color(0xFF63D2A4)
val NegativeLight = Color(0xFFBE3244)
val NegativeDark = Color(0xFFFF8797)
val CautionLight = Color(0xFF8A6015)
val CautionDark = Color(0xFFE5B45E)
val InfoLight = Color(0xFF2F6398)
val InfoDark = Color(0xFF8CB8E8)

/** Meaning washes — used as highlight *backgrounds*, never as text colour. */
val PositiveWash = Color(0x1F1F7A5A)
val NegativeWash = Color(0x1FBE3244)
val CautionWash = Color(0x1F8A6015)
val InfoWash = Color(0x1F2F6398)
val PositiveWashDark = Color(0x2963D2A4)
val NegativeWashDark = Color(0x29FF8797)
val CautionWashDark = Color(0x29E5B45E)
val InfoWashDark = Color(0x298CB8E8)

val ErrorRed = NegativeLight
val FocusRing = Color(0xFF5B7CFA)

// Backdrop grid inks — the faint perspective rules behind hero sections.
val GridLine = Color(0x14141414)
val GridConverge = Color(0x0A141414)
val GridLineDark = Color(0x14FFFFFF)
val GridConvergeDark = Color(0x0AFFFFFF)

// ============================================================================
// COMPATIBILITY ALIASES
//
// ~100 screens still name colours by their old identifiers. They are mapped
// onto the ramp above so a single edit here restyles the whole app; no call
// site keeps a value of its own.
// ============================================================================

val PagePaper = PaperBase
val PaperWhite = PaperCard
val InkBlack = InkBase
val SoftInk = NightSunken
val BodyGrey = InkBody
val MutedGrey = InkMuted
val HairlineGrey = PaperLine
val BorderAltGrey = PaperLineStrong
val ChipGrey = PaperChip
val PressedPaper = PaperSunken
val PaperHover = PaperSunken
val PaperDark = PaperLineStrong
val PaleYellowChip = CautionWash
val PaleGreenChip = PositiveWash
val FocusCyan = FocusRing

val DarkPage = NightBase
val DarkCard = NightCard
val DarkCardElevated = NightSunken
val DarkBodyGrey = MoonBody
val DarkMutedGrey = MoonMuted
val DarkHairline = NightLine
val DarkBorderAlt = NightLineStrong
val DarkChipGrey = NightChip

val CosmicIndigo = InkBase
val CosmicIndigoLight = Color(0xFF2E2E3A)
val CosmicIndigoDark = InkBase

val Vellum = PaperBase
val VedicGold = InkBase
val VedicGoldLight = InkBody
val VedicGoldDark = InkBase
val VedicGoldSubtle = Color(0x14141414)

val MarsRed = NegativeLight
val MarsRedLight = NegativeDark
val MarsRedDark = Color(0xFF8E2231)
val MarsRedSubtle = NegativeWash

val VedicTeal = InkBase
val VedicTealLight = InkMuted
val VedicTealDark = InkBase

val SlateMuted = InkBody
val SlateLight = InkMuted
val SlateDark = InkBody

val BorderSubtle = PaperLine
val BorderStrong = PaperLineStrong

val DarkVellum = NightBase
val DarkPaper = NightCard
val DarkPaperHover = NightSunken
val DarkBorderSubtle = NightLine
val DarkBorderStrong = NightLineStrong
val DarkSlateMuted = MoonMuted

// ---------------------------------------------------------------------------
// Feature accents (paired background/foreground)
//
// Used by category badges and analysis tags. Backgrounds are ~8% washes so a
// grid of them still reads as one quiet surface; foregrounds carry the hue.
// ---------------------------------------------------------------------------
val OrangeBg = Color(0x1FC2662B)
val OrangeFg = Color(0xFF9A4E1E)
val PurpleBg = Color(0x1F6D4EC4)
val PurpleFg = Color(0xFF59409E)
val GreenBg = PositiveWash
val GreenFg = PositiveLight
val BlueBg = InfoWash
val BlueFg = InfoLight
val RedBg = NegativeWash
val RedFg = NegativeLight
val AmberBg = CautionWash
val AmberFg = CautionLight
val TealBg = Color(0x1F1E7A76)
val TealFg = Color(0xFF186460)
val IndigoBg = Color(0x1F41539E)
val IndigoFg = Color(0xFF364684)
val CyanBg = Color(0x1F1A7C93)
val CyanFg = Color(0xFF146277)
val PinkBg = Color(0x1FB03E7E)
val PinkFg = Color(0xFF8E3265)

val DarkOrangeBg = Color(0x29E09A5E)
val DarkOrangeFg = Color(0xFFEFAE76)
val DarkPurpleBg = Color(0x29A98EF0)
val DarkPurpleFg = Color(0xFFBCA6F5)
val DarkGreenBg = PositiveWashDark
val DarkGreenFg = PositiveDark
val DarkBlueBg = InfoWashDark
val DarkBlueFg = InfoDark
val DarkRedBg = NegativeWashDark
val DarkRedFg = NegativeDark
val DarkAmberBg = CautionWashDark
val DarkAmberFg = CautionDark
val DarkTealBg = Color(0x295ECFC8)
val DarkTealFg = Color(0xFF7ADCD5)
val DarkIndigoBg = Color(0x298A9AE8)
val DarkIndigoFg = Color(0xFFA3B0EE)
val DarkCyanBg = Color(0x2960C4DC)
val DarkCyanFg = Color(0xFF7FD2E5)
val DarkPinkBg = Color(0x29E883B8)
val DarkPinkFg = Color(0xFFF09FC8)

// ---------------------------------------------------------------------------
// Legacy Material aliases
// ---------------------------------------------------------------------------
val PrimaryDark = InkBase
val PrimaryLight = CosmicIndigoLight
val PrimaryContainer = PaperChip
val OnPrimaryContainer = InkBase

val SecondaryDark = InkBase
val SecondaryLight = PaperChip
val SecondaryContainer = NightSunken
val OnSecondaryContainer = MoonBody

val TertiaryDark = NegativeLight
val TertiaryLight = NegativeDark
val TertiaryContainer = NegativeWash
val OnTertiaryContainer = MarsRedDark

val BackgroundDark = NightBase
val SurfaceDark = NightCard
val SurfaceVariant = NightSunken
val SurfaceElevated = NightSunken
val SurfaceHighest = Color(0xFF2A2A38)

val OnBackgroundDark = MoonBase
val OnSurfaceDark = MoonBase
val OnSurfaceVariant = MoonMuted
val TextMuted = InkBody
val TextSubtle = InkMuted

val OutlineDark = NightLine
val OutlineVariant = NightLineStrong

val ErrorDark = NegativeDark
val ErrorContainer = NegativeWashDark
val SuccessDark = PositiveDark
val SuccessContainer = PositiveWashDark
val WarningDark = CautionDark
val WarningContainer = CautionWashDark

// Chart wheel — drawn as a hairline diagram, inheriting the ink ramp.
val ChartBackground = PaperCard
val ChartBorder = InkBase
val ChartHouseLine = InkBase
val ChartPlanetText = InkBase
val ChartAscendant = InkBase
val ChartHouseNumber = InkMuted
val ChartRetrogradeIndicator = NegativeLight

// ---------------------------------------------------------------------------
// Graha identity
//
// Nine hues that stay recognisable across both ramps without ever shouting.
// These are the one place the app spends saturation freely, because a planet's
// colour is data: the same graha must read the same on every screen.
// ---------------------------------------------------------------------------
val PlanetSun = Color(0xFFC2662B)
val PlanetMoon = Color(0xFF6E7C96)
val PlanetMars = Color(0xFFBE3244)
val PlanetMercury = Color(0xFF2E7D5B)
val PlanetJupiter = Color(0xFFB08526)
val PlanetVenus = Color(0xFF7D5BC4)
val PlanetSaturn = Color(0xFF3B5A9E)
val PlanetRahu = Color(0xFF5C5C8A)
val PlanetKetu = Color(0xFF8B6B5C)

val PlanetSunDark = Color(0xFFE9A972)
val PlanetMoonDark = Color(0xFFAFBCD4)
val PlanetMarsDark = Color(0xFFF08A96)
val PlanetMercuryDark = Color(0xFF6FD3A6)
val PlanetJupiterDark = Color(0xFFE2C271)
val PlanetVenusDark = Color(0xFFB69BEE)
val PlanetSaturnDark = Color(0xFF8FA8E4)
val PlanetRahuDark = Color(0xFF9E9ED0)
val PlanetKetuDark = Color(0xFFD1AC97)
