package com.jyotish.sakha.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * JyotishSakha geometry and spacing.
 *
 * Four rules hold the whole system together:
 *
 *  1. **One line weight.** Every border and divider in the app is [HairlineWidth].
 *     There is no second stroke, no "emphasis" border, and no shadow — depth is
 *     expressed by surface colour alone.
 *  2. **A rounded, expressive shape family.** Material 3 Expressive reads
 *     rounder than the system it replaces, and the radii below are set to its
 *     scale: containers at [CardCornerRadius], groups at [GroupCornerRadius],
 *     controls at [ElementCornerRadius], anything you tap at [PillCornerRadius],
 *     which is full-round. Nothing in the app picks a radius of its own.
 *  3. **A 4dp spacing grid.** Every gap is a multiple of four, drawn from the
 *     Space* scale, so vertical rhythm survives translation into Nepali (which
 *     runs ~1.3x longer) without anything collapsing.
 *  4. **Targets are 48dp.** Expressive components are larger than their
 *     predecessors; the control heights here match the M3 Expressive sizes so a
 *     JyotishSakha button and a Material button can stand in the same row.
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
    /** Interior padding of a card. On the grid, and generous enough for the
     *  expressive radii not to crowd the first line of text. */
    val CardPadding = 20.dp
    /** Interior padding of a *row* inside a grouped container. */
    val RowPadding = 16.dp
    val PillGap = 8.dp
    val PillHorizontalPadding = 4.dp
    val PillVerticalPadding = 10.dp

    // --- Shape -------------------------------------------------------------
    /** The app card. Round enough to read as expressive, tight enough to stack. */
    val CardCornerRadius = 22.dp
    val CardCornerRadiusLarge = 28.dp
    /**
     * A group of rows sharing one container. Larger than a card because it
     * holds more, and because the difference is what tells the eye "this is one
     * thing with parts" rather than "these are several things".
     */
    val GroupCornerRadius = 26.dp
    val SheetCornerRadius = 28.dp
    /** Buttons, fields, tiles — anything the finger lands on. */
    val ElementCornerRadius = 16.dp
    /** A control nested inside an already-rounded container. */
    val NestedCornerRadius = 12.dp
    val ChipCornerRadius = 12.dp
    /** Primary calls to action and selected tabs: fully round. */
    val PillCornerRadius = 100.dp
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
    /** M3 Expressive's large button height. The one full-width action. */
    val PrimaryButtonHeight = 56.dp
    val ButtonHeight = 48.dp
    val FieldHeight = 56.dp
    val TabHeight = 40.dp
    val ListItemMinHeight = 56.dp
    /** The minimum an adult thumb reliably hits. Nothing tappable is smaller. */
    val TouchTarget = 48.dp

    // --- Top bar -----------------------------------------------------------
    val TopBarHeight = 56.dp
    val TopBarHorizontalPadding = 12.dp
    val TopBarVerticalPadding = 8.dp
    /** The circular back/action affordance. A full 44dp disc, 48dp of slop. */
    val TopBarIconSize = 44.dp

    // --- Content -----------------------------------------------------------
    val SectionHorizontalPadding = 16.dp
    val SectionVerticalPadding = 12.dp
    val ContentInset = 16.dp
    val ScreenBottomInset = 40.dp

    // --- Dense data --------------------------------------------------------
    val DataRowVerticalPadding = 10.dp
    val DataRowHorizontalPadding = 12.dp
    val TimelineConnectorHeight = 56.dp
    /** Wavy progress needs amplitude to be legible; flat meters share the height. */
    val MeterHeight = 8.dp
    val MeterHeightCompact = 6.dp

    // --- Measures ----------------------------------------------------------
    val AnalysisColumnWidth = 360.dp
    val ProseMeasureNarrow = 340.dp
    val GridUnit = 32.dp
}

/**
 * Material's shape slots, bound to the tokens above.
 *
 * Note that `extraLarge` and the card radius are deliberately different: the
 * sheet is the largest thing on screen and gets the largest corner, so a sheet
 * sliding over a card never looks like the same object resized.
 */
val JyotishShapes = Shapes(
    extraSmall = RoundedCornerShape(JyotishTokens.NestedCornerRadius),
    small = RoundedCornerShape(JyotishTokens.ChipCornerRadius),
    medium = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
    large = RoundedCornerShape(JyotishTokens.CardCornerRadius),
    extraLarge = RoundedCornerShape(JyotishTokens.SheetCornerRadius)
)
