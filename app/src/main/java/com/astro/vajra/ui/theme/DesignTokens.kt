package com.astro.vajra.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Shared design tokens for the Neo-Vedic UI language.
 * Synchronized with AstroWeb CSS custom properties.
 */
object NeoVedicTokens {
    // Spacing - matches AstroWeb --space-* tokens
    val SpaceXXS = 4.dp    // --space-xs
    val SpaceXS = 8.dp     // --space-sm
    val SpaceSM = 10.dp    // --space-md
    val SpaceMD = 10.dp    // --space-md (same as SM, matches AstroWeb)
    val ScreenPadding = 16.dp  // --space-lg
    val SpaceLG = 16.dp    // --space-lg
    val SectionSpacing = 24.dp  // --space-xl
    val CardSpacing = 10.dp
    val PillGap = 6.dp
    val PillHorizontalPadding = 2.dp
    val PillVerticalPadding = 6.dp

    // Shapes - matches AstroWeb --radius-* tokens (all 2px for flat geometric aesthetic)
    val CardCornerRadius = 2.dp
    val ElementCornerRadius = 2.dp
    val ChipCornerRadius = 2.dp

    // Borders
    val BorderWidth = 1.dp
    val ThinBorderWidth = 0.5.dp

    // Elevation - flat, no shadows (matches AstroWeb box-shadow: none !important)
    val CardElevation = 0.dp
    val SurfaceElevation = 0.dp

    // Header and top-level layout defaults
    val TopBarHorizontalPadding = 16.dp
    val TopBarVerticalPadding = 10.dp
    val TopBarIconSize = 34.dp  // matches AstroWeb .icon-btn 34px

    // Common content block paddings
    val SectionHorizontalPadding = 16.dp
    val SectionVerticalPadding = 10.dp
    val ContentInset = 16.dp

    // Dense data/table-like UI
    val DataRowVerticalPadding = 8.dp
    val DataRowHorizontalPadding = 12.dp

    // Timeline and list rhythm
    val TimelineConnectorHeight = 56.dp
    val ListItemMinHeight = 48.dp
}