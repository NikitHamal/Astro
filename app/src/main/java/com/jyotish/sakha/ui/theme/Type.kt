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
// JYOTISHSAKHA TYPOGRAPHY
//
// Two working families and one voice:
//
//   Space Grotesk — every heading, every value, every all-caps label. Its
//                   tall x-height and single-storey 'a' are what make the app
//                   read as modern rather than as a document.
//   Poppins       — running prose at 13–15sp. Nothing else.
//   Cormorant     — reserved for the poetic register (a sign's one-line
//                   character, a reveal, a quote). Never structural.
//
// Sizes are the ones the onboarding flow settled on: 28 hero, 22 card title,
// 17 row title, 14 body, 12 label. Headings are SemiBold; body is Regular.
// ============================================================================

val CinzelDecorativeFamily = FontFamily(
    Font(R.font.cinzel_decorative_regular, FontWeight.Normal),
    Font(R.font.cinzel_decorative_bold, FontWeight.Bold)
)

/** The voice. Used sparingly and always at a size where a serif earns its keep. */
val CormorantGaramondFamily = FontFamily(
    Font(R.font.cormorant_garamond_regular, FontWeight.Normal),
    Font(R.font.cormorant_garamond_medium, FontWeight.Medium),
    Font(R.font.cormorant_garamond_semibold, FontWeight.SemiBold),
    Font(R.font.cormorant_garamond_bold, FontWeight.Bold),
    Font(R.font.cormorant_garamond_italic, FontWeight.Normal, FontStyle.Italic)
)

/** Headings, data and labels — the structural family. */
val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk_light, FontWeight.Light),
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

/** Prose. */
val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins_light, FontWeight.Light),
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold)
)

val Typography = Typography(
    // --- Hero. One per screen, at most. -----------------------------------
    displayLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp
    ),
    displayMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),

    // --- Headings ---------------------------------------------------------
    headlineLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp
    ),

    // --- Titles -----------------------------------------------------------
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),

    // --- Body: Poppins, generous leading ----------------------------------
    bodyLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),

    // --- Labels: Space Grotesk caps, tracked -------------------------------
    labelLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.0.sp
    )
)

/**
 * Semantic aliases. Call sites should reach for these rather than naming a
 * family and a size, so a change to the scale lands everywhere at once.
 */
object JyotishTypeScale {
    /** Tracked caps above a title. */
    val Eyebrow: TextStyle = Typography.labelMedium
    val PageTitle: TextStyle = Typography.displayMedium
    val PageSubtitle: TextStyle = Typography.bodyMedium
    val SectionTitle: TextStyle = Typography.headlineLarge
    val CardTitle: TextStyle = Typography.headlineSmall
    val Body: TextStyle = Typography.bodyMedium
    val BodyCompact: TextStyle = Typography.bodySmall

    /** The poetic register — a sign's character line, a reveal, a blessing. */
    val Voice: TextStyle = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Medium,
        fontStyle = FontStyle.Italic,
        fontSize = 22.sp,
        lineHeight = 30.sp
    )
    val SerifBody: TextStyle = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 19.sp,
        lineHeight = 27.sp
    )

    /** Numbers that must align in a column. */
    val DataValue: TextStyle = Typography.titleMedium
    val DataLabel: TextStyle = Typography.bodySmall
    val ChipLabel: TextStyle = Typography.labelSmall
    val TimelineTime: TextStyle = Typography.titleSmall
    val MonoStandfirst: TextStyle = Typography.labelLarge
    /** The button face: caps, tracked, never shouting at body size. */
    val Action: TextStyle = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.5.sp
    )
}

/** Raw sizes for the dense data screens that still set type by hand. */
object JyotishFontSizes {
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
