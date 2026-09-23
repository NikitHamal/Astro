package com.jyotish.sakha.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.R

// ============================================================================
// EDITORIAL TYPOGRAPHY — three families, each with one job (DESIGN.md §4.2)
// Romana (Didone serif) -> CormorantGaramond : editorial / emotional voice
// Akkurat Pro (Swiss grotesque) -> Poppins : body / UI
// Akkurat Mono -> SpaceGrotesk : EVERY all-caps label, eyebrow, nav, button
// Almost all weight 400; tight serif leading (40/40, 30/34).
// ============================================================================

val CinzelDecorativeFamily = FontFamily(
    Font(R.font.cinzel_decorative_regular, FontWeight.Normal),
    Font(R.font.cinzel_decorative_bold, FontWeight.Bold)
)

// Editorial serif — the voice (Romana role)
val CormorantGaramondFamily = FontFamily(
    Font(R.font.cormorant_garamond_regular, FontWeight.Normal),
    Font(R.font.cormorant_garamond_medium, FontWeight.Medium),
    Font(R.font.cormorant_garamond_semibold, FontWeight.SemiBold),
    Font(R.font.cormorant_garamond_bold, FontWeight.Bold),
    Font(R.font.cormorant_garamond_italic, FontWeight.Normal, FontStyle.Italic)
)

// Mono-label voice — same-skeleton caps (Akkurat Mono role)
val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk_light, FontWeight.Light),
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

// Body/UI — Swiss grotesque role
val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins_light, FontWeight.Light),
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

// Editorial measured scale: serif 40/40 H1, 30/34 H2 (most common), 18/21 H3,
// 23/26 body-serif; mono 12/16 caps eyebrow; body 14/20 #575657.
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 40.sp, // tight — the single biggest upgrade (§11.12)
        letterSpacing = 0.sp
    ),
    displayMedium = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 34.sp, // canonical section H2
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 23.sp, // body-serif — most-used serif size
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    // Default body: AkkuratPro 14/20 #575657
    bodyLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    // Mono caps labels: 12/16 uppercase — eyebrow / nav / button (§4.2)
    labelLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.4.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 1.0.sp
    )
)

/**
 * Editorial semantic aliases: eyebrow -> serif H2 -> body -> text-link CTA.
 * (DESIGN.md §11.17 rhythm)
 */
object NeoVedicTypeScale {
    val Eyebrow: TextStyle = Typography.labelMedium
    val PageTitle: TextStyle = Typography.displaySmall
    val PageSubtitle: TextStyle = Typography.labelLarge
    val SectionTitle: TextStyle = Typography.displaySmall
    val CardTitle: TextStyle = Typography.headlineSmall
    val Body: TextStyle = Typography.bodyMedium
    val BodyCompact: TextStyle = Typography.bodySmall
    val SerifBody: TextStyle = Typography.headlineMedium
    val DataValue: TextStyle = Typography.titleSmall.copy(fontFamily = SpaceGroteskFamily)
    val DataLabel: TextStyle = Typography.labelMedium.copy(fontFamily = SpaceGroteskFamily)
    val ChipLabel: TextStyle = Typography.labelMedium
    val TimelineTime: TextStyle = Typography.titleSmall.copy(fontFamily = SpaceGroteskFamily)
    val MonoStandfirst: TextStyle = Typography.bodyLarge.copy(
        fontFamily = SpaceGroteskFamily,
        letterSpacing = 1.4.sp
    )
}

/**
 * Transitional centralized font-size scale for legacy UI code.
 */
object NeoVedicFontSizes {
    val S8 = 8.sp
    val S9 = 9.sp
    val S10 = 10.sp
    val S11 = 11.sp
    val S12 = 12.sp
    val S13 = 13.sp
    val S14 = 14.sp
    val S15 = 15.sp
    val S16 = 16.sp
    val S17 = 17.sp
    val S18 = 18.sp
    val S19 = 19.sp
    val S20 = 20.sp
    val S21 = 21.sp
    val S22 = 22.sp
    val S24 = 24.sp
    val S26 = 26.sp
    val S28 = 28.sp
    val S30 = 30.sp
    val S32 = 32.sp
    val S34 = 34.sp
    val S36 = 36.sp
    val S40 = 40.sp
}
