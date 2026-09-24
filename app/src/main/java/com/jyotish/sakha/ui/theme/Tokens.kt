package com.jyotish.sakha.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * JyotishSakha geometry and spacing.
 *
 * Three rules hold the whole system together:
 *
 *  1. **One line weight.** Every border and divider in the app is [HairlineWidth].
 *     There is no second stroke, no "emphasis" border, and no shadow — depth is
 *     expressed by surface colour alone.
 *  2. **Soft, consistent radii.** Cards at [CardCornerRadius], controls at
 *     [ElementCornerRadius], chips at [ChipCornerRadius], primary actions at
 *     [PillCornerRadius]. Nothing in the app picks a radius of its own.
 *  3. **A 4dp spacing grid.** Every gap is a multiple of four, drawn from the
 *     Space* scale, so vertical rhythm survives translation into Nepali (which
 *     runs ~1.3x longer) without anything collapsing.
 *
 * Changing a value here restyles every screen at once; that is the point.
 */
object JyotishTokens {
    // --- Spacing -----------------------------------------------------------
    val SpaceXXS = 4.dp
    val SpaceXS = 8.dp
    val SpaceSM = 12.dp
    val SpaceMD = 12.dp
    val SpaceLG = 16.dp
    val SpaceXL = 20.dp
    val SpaceXXL = 24.dp

    val ScreenPadding = 16.dp
    val SectionSpacing = 28.dp
    val CardSpacing = 12.dp
    val CardPadding = 18.dp
    val PillGap = 8.dp
    val PillHorizontalPadding = 4.dp
    val PillVerticalPadding = 8.dp

    // --- Shape -------------------------------------------------------------
    /** The app card. Soft enough to feel current, tight enough to stack densely. */
    val CardCornerRadius = 18.dp
    val CardCornerRadiusLarge = 22.dp
    val SheetCornerRadius = 24.dp
    /** Buttons, fields, tiles — anything the finger lands on. */
    val ElementCornerRadius = 12.dp
    val ChipCornerRadius = 10.dp
    /** Primary calls to action; resolved against the control height at use. */
    val PillCornerRadius = 26.dp
    val SharpRadius = 0.dp

    // --- Stroke ------------------------------------------------------------
    /** The single line weight in the system. */
    val HairlineWidth = 1.dp
    /**
     * The one sanctioned exception: interior rules of a dense data grid
     * (ashtakavarga, the sarvatobhadra chakra). At a 9x12 table, hairlines at
     * full weight stop being structure and start being texture.
     */
    val GridLineWidth = 0.5.dp
    val BorderWidth = 1.dp
    val ThinBorderWidth = 1.dp
    val InputBorderWidth = 1.dp
    val FocusRingWidth = 2.dp

    // --- Elevation ---------------------------------------------------------
    // Surfaces never lift. Only transient overlays (menus) cast anything.
    val CardElevation = 0.dp
    val SurfaceElevation = 0.dp
    val DropdownElevation = 8.dp

    // --- Controls ----------------------------------------------------------
    val PrimaryButtonHeight = 54.dp
    val ButtonHeight = 48.dp
    val FieldHeight = 52.dp
    val TabHeight = 38.dp
    val ListItemMinHeight = 52.dp
    val TouchTarget = 44.dp

    // --- Top bar -----------------------------------------------------------
    val TopBarHeight = 56.dp
    val TopBarHorizontalPadding = 16.dp
    val TopBarVerticalPadding = 8.dp
    val TopBarIconSize = 40.dp

    // --- Content -----------------------------------------------------------
    val SectionHorizontalPadding = 16.dp
    val SectionVerticalPadding = 12.dp
    val ContentInset = 16.dp
    val ScreenBottomInset = 40.dp

    // --- Dense data --------------------------------------------------------
    val DataRowVerticalPadding = 10.dp
    val DataRowHorizontalPadding = 12.dp
    val TimelineConnectorHeight = 56.dp
    val MeterHeight = 6.dp

    // --- Measures ----------------------------------------------------------
    val AnalysisColumnWidth = 360.dp
    val ProseMeasureNarrow = 340.dp
    val GridUnit = 32.dp
}

/** Material's shape slots, bound to the tokens above. */
val JyotishShapes = Shapes(
    extraSmall = RoundedCornerShape(JyotishTokens.ChipCornerRadius),
    small = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
    medium = RoundedCornerShape(JyotishTokens.CardCornerRadius),
    large = RoundedCornerShape(JyotishTokens.CardCornerRadiusLarge),
    extraLarge = RoundedCornerShape(JyotishTokens.SheetCornerRadius)
)
