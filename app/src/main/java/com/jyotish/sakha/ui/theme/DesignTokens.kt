package com.jyotish.sakha.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Editorial reference tokens for the Android app.
 * Source: design reference §§4.3–4.4, §8.1
 *
 * Key app rule (§8.1 "Keep the type system, invert the geometry"):
 * website cards use 0–3px radii; the APP uses ~24px white cards floating
 * over the same perspective grid. So CardCornerRadius is large, while
 * buttons/chips stay sharp (0–3px).
 */
object NeoVedicTokens {
    // Spacing — 36px base grid unit; section rhythm 90–100px desktop -> 24dp mobile
    val SpaceXXS = 4.dp
    val SpaceXS = 8.dp
    val SpaceSM = 10.dp
    val SpaceMD = 10.dp
    val ScreenPadding = 16.dp
    val SpaceLG = 16.dp
    val SectionSpacing = 24.dp
    val CardSpacing = 10.dp
    val PillGap = 6.dp
    val PillHorizontalPadding = 2.dp
    val PillVerticalPadding = 6.dp

    // Shapes — Editorial app geometry (§8.1)
    val CardCornerRadius = 20.dp       // app card: ~24px radius, white fill over grid
    val CardCornerRadiusLarge = 24.dp
    val ElementCornerRadius = 3.dp     // buttons: 3px (§4.4)
    val ChipCornerRadius = 3.dp        // no pills (§4.4)
    val SharpRadius = 0.dp             // default web radius 0px

    // Borders — the signature half-pixel hairline (§4.4)
    val BorderWidth = 1.dp
    val ThinBorderWidth = 0.5.dp
    val HairlineWidth = 0.5.dp
    val InputBorderWidth = 1.dp

    // Elevation — exactly one shadow in the whole system (§4.4): dropdowns only
    val CardElevation = 0.dp
    val SurfaceElevation = 0.dp
    val DropdownElevation = 6.dp

    // Header — 40px transparent fixed header (§5.5), hairline rule not a bar
    val TopBarHeight = 40.dp
    val TopBarHorizontalPadding = 16.dp
    val TopBarVerticalPadding = 10.dp
    val TopBarIconSize = 34.dp

    // Content
    val SectionHorizontalPadding = 16.dp
    val SectionVerticalPadding = 10.dp
    val ContentInset = 16.dp

    // Dense data/table-like UI
    val DataRowVerticalPadding = 8.dp
    val DataRowHorizontalPadding = 12.dp

    // Timeline and list rhythm
    val TimelineConnectorHeight = 56.dp
    val ListItemMinHeight = 48.dp

    // Editorial measures
    val AnalysisColumnWidth = 335.dp   // standard card max-width (.container)
    val ProseMeasureNarrow = 335.dp
    val GridUnit = 36.dp              // perspective-grid rule interval (§4.6)
}
