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
// The whole ramp sits one step below a conventional Material scale: 24 hero,
// 19 section, 15 card title, 14 row title, 13 body, 11 label. Headings are
// SemiBold; body is Regular. The app is a reference tool before it is a
// reading app — a screen is judged by how much of a chart it can hold at
// once, and a scale that shouts costs two or three rows of that per card.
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
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    displayMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.2).sp
    ),

    // --- Headings ---------------------------------------------------------
    headlineLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),

    // --- Titles -----------------------------------------------------------
    titleLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),

    // --- Body: Poppins, generous leading ----------------------------------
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
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp
    ),

    // --- Labels: Space Grotesk caps, tracked -------------------------------
    labelLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 1.0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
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

    /**
     * The four steps the analysis screens needed and used to set by hand.
     *
     * Sixty-odd screens named a family and a size at every call site, which is
     * how the app ended up with eleven sizes between 12 and 24sp and with
     * Cinzel Decorative — a display face with only a Regular and a Bold —
     * carrying card titles in a synthetic SemiBold. These are aliases, not new
     * sizes: each one is a step that already existed in the scale, given the
     * name of the thing it is used for.
     */

    /** A reveal, a category, a longevity verdict: the one large word on a card. */
    val DisplayTitle: TextStyle = Typography.displaySmall

    /** Between a section and a card title — a group heading inside a long screen. */
    val Subheading: TextStyle = Typography.headlineMedium

    /** The title of a row or of a card in a list. Emphasis over size. */
    val RowTitle: TextStyle = Typography.titleLarge

    /** A lead paragraph, or prose that carries a screen on its own. */
    val BodyLarge: TextStyle = Typography.bodyLarge

    /**
     * Small structural text that is not prose: a house number, a degree, a
     * count, a date fragment, the second line of a data row. Space Grotesk at
     * 12 rather than Poppins, because these sit next to values and should read
     * as part of the same apparatus.
     */
    val Meta: TextStyle = Typography.titleSmall

    /** The poetic register — a sign's character line, a reveal, a blessing. */
    val Voice: TextStyle = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Medium,
        fontStyle = FontStyle.Italic,
        fontSize = 19.sp,
        lineHeight = 26.sp
    )
    val SerifBody: TextStyle = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 24.sp
    )

    /**
     * Numbers that must align in a column.
     *
     * Tabular figures. Proportional digits are correct for prose and wrong for
     * a table: a column of degrees set with a narrow '1' shifts left and right
     * row to row, and the eye reads that jitter as the numbers themselves being
     * inconsistent. `tnum` gives every digit the same advance width, so a
     * right-aligned column of values lines up on the decimal for free.
     */
    val DataValue: TextStyle = Typography.titleMedium.copy(fontFeatureSettings = "tnum")

    /** The label half of a data row, and any meta line under a title. */
    val DataLabel: TextStyle = Typography.bodySmall
    val ChipLabel: TextStyle = Typography.labelSmall

    /**
     * A one-word state beside its dot: "Strong", "Retrograde", "Combust".
     * Heavier than a title at the same size, because the word is carrying a
     * colour and has to hold its own against it.
     */
    val StatusLabel: TextStyle = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp
    )

    /**
     * The glyph inside a badge — two or three characters, optically centred.
     * Tracking is negative: at badge size, default spacing makes a pair of
     * capitals drift apart and stop reading as one token.
     */
    val BadgeLabel: TextStyle = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.2).sp
    )

    /** Caps label above a value or a block of bullets. */
    val FieldLabel: TextStyle = Typography.labelSmall
    val TimelineTime: TextStyle = Typography.titleSmall
    val MonoStandfirst: TextStyle = Typography.labelLarge
    /** The button face: caps, tracked, never shouting at body size. */
    val Action: TextStyle = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.5.sp
    )

    // --- Emphasized -------------------------------------------------------
    // Material 3 Expressive pairs each type role with an emphasized cut for
    // the one string on a screen that has to be louder than its neighbours.
    // Weight does the work, not size: a 24sp title next to a 24sp Bold title
    // stays on the same baseline grid, where bumping the size would not.

    /** The hero title of a screen that has something to announce. */
    val PageTitleEmphasized: TextStyle =
        Typography.displayMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)

    /** A section whose contents are the point of the screen. */
    val SectionTitleEmphasized: TextStyle =
        Typography.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)

    // --- Timeline card (home). Poppins throughout: the card is a poster. ----
    /** The ruling planet's name at the centre of the timeline arc. */
    val TimelineHero: TextStyle = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    )
    /** The dasha level and the arc's end dates. */
    val TimelineCaption: TextStyle = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
    /** The percentage pill and the tile values. */
    val TimelineValue: TextStyle = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
    /** The profile name in the top bar. */
    val TopBarName: TextStyle = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )

    /** A single value the whole card exists to show — a score, a count. */
    val DataValueEmphasized: TextStyle = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    )
}

/**
 * The same step of the scale, one weight heavier.
 *
 * Dozens of rows across the app say "this one is the current period" or "this
 * one is selected" by swapping the weight of a line while holding its size —
 * which is what Material 3 Expressive means by an emphasized cut, and the only
 * form of emphasis that does not reflow the row underneath it when the state
 * changes. Every one of those call sites used to write the swap by hand as a
 * conditional `fontWeight`, which meant the two branches could and did drift
 * to different sizes.
 */
fun TextStyle.emphasized(): TextStyle = copy(
    fontWeight = when (fontWeight) {
        FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black -> fontWeight
        FontWeight.SemiBold -> FontWeight.Bold
        else -> FontWeight.SemiBold
    }
)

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
