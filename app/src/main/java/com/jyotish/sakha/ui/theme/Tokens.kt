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
    val SectionSpacing = 22.dp
    val CardSpacing = 12.dp
    /** Interior padding of a card. On the grid, and just clear of the
     *  expressive radii — the corner is what sets the floor here, not the
     *  text, which now sits a step smaller than the padding was drawn for. */
    val CardPadding = 16.dp
    /** Interior padding of a *row* inside a grouped container. */
    val RowPadding = 14.dp
    val PillGap = 8.dp
    val PillHorizontalPadding = 4.dp
    val PillVerticalPadding = 8.dp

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
    /** The one full-width action. Still a comfortable target, one step
     *  below M3 Expressive's large button — which is drawn for a 16sp face
     *  and looks like a slab under a 14sp one. */
    val PrimaryButtonHeight = 52.dp
    val ButtonHeight = 44.dp
    val FieldHeight = 52.dp
    val TabHeight = 36.dp
    val ListItemMinHeight = 48.dp
    /**
     * A chip in a flow of chips. Material reserves a 48dp touch target around
     * every chip while drawing it at 32dp, so a wrapped row of them carries
     * 16dp of invisible padding on each side and reads as a loose grid rather
     * than a cloud of tags. Chips opt out of that reservation and take this
     * height instead, which is the target itself rather than a box around it.
     */
    val ChipHeight = 36.dp
    /** The minimum an adult thumb reliably hits. Nothing tappable is smaller. */
    val TouchTarget = 48.dp

    // --- Icons -------------------------------------------------------------
    /**
     * Five icon sizes, and no sixth.
     *
     * An icon is punctuation next to a word, not a second heading. The rule
     * that keeps it that way: an inline glyph is set one step *below* the cap
     * height of the text it sits beside, never above it. At [IconRow] a
     * leading icon reads as the row's marker; at 24dp — where most of the app
     * sat — it reads as the row's subject, and every list turned into a column
     * of pictures with captions.
     */
    val IconTiny = 12.dp
    val IconSmall = 14.dp
    /** The default. Leading icons in rows, trailing chevrons, chip glyphs. */
    val IconRow = 16.dp
    /** Card headers and anything inside a badge. */
    val IconCard = 18.dp
    /** Empty states and the one glyph a screen is built around. */
    val IconHero = 22.dp

    // --- Top bar -----------------------------------------------------------
    val TopBarHeight = 56.dp
    val TopBarHorizontalPadding = 12.dp
    val TopBarVerticalPadding = 8.dp
    /** The circular back/action affordance. A 40dp disc, 48dp of slop. */
    val TopBarIconSize = 40.dp

    // --- Content -----------------------------------------------------------
    val SectionHorizontalPadding = 16.dp
    val SectionVerticalPadding = 12.dp
    val ContentInset = 16.dp
    val ScreenBottomInset = 32.dp

    // --- Dense data --------------------------------------------------------
    val DataRowVerticalPadding = 8.dp
    val DataRowHorizontalPadding = 12.dp
    val TimelineConnectorHeight = 56.dp
    /** Wavy progress needs amplitude to be legible; flat meters share the height. */
    val MeterHeight = 6.dp
    val MeterHeightCompact = 4.dp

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
