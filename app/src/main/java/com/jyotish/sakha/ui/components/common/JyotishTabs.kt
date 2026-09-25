package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.caps
import com.jyotish.sakha.ui.theme.displayCaps

// ============================================================================
// JYOTISHSAKHA TABS
//
// Three shapes for three jobs:
//
//   JyotishTabRow       — many tabs, scrolls. Selected tab inverts to ink.
//   JyotishChipTabs     — a handful, equal width, sliding indicator.
//   JyotishSegmentedTabs— two or three, boxed, sliding indicator.
//
// The fixed-width variants share one sliding indicator so the selection reads
// as a thing that *moved* rather than two things that blinked.
//
// Under Material 3 Expressive, selection is carried by *shape* as well as by
// fill. A selected tab is a full pill; an unselected one is a rounded
// rectangle, and the corner travels between the two on the same spring as
// everything else. This matters for the same reason a colour-blind-safe chart
// does: colour alone was the only signal, and colour alone is the weakest
// signal a control can have.
// ============================================================================

/**
 * The corner radius that means "selected".
 *
 * Animated, not switched: the tab you tap visibly rounds out, so the selection
 * has a direction and the eye follows it to the tab that now owns the state.
 */
@Composable
fun rememberSelectionShape(
    selected: Boolean,
    selectedRadius: Dp = JyotishTokens.PillCornerRadius,
    unselectedRadius: Dp = JyotishTokens.ChipCornerRadius
): Shape {
    val radius by animateDpAsState(
        targetValue = if (selected) selectedRadius else unselectedRadius,
        animationSpec = JyotishMotion.short(),
        label = "selection-shape"
    )
    return RoundedCornerShape(radius)
}

/**
 * One segment of a sliding segmented control.
 *
 * [enabled] dims the label and shows [icon] beside it rather than blocking the
 * tap: a period with nothing calculated for it yet is still a place the reader
 * is allowed to go and be told so.
 */
data class SegmentItem(
    val title: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true
)

/** Tab descriptor. [accentColor] tints the selected fill when a tab owns a hue. */
data class TabItem(
    val title: String,
    val icon: ImageVector? = null,
    val badge: String? = null,
    val accentColor: Color = Color.Unspecified
)

/**
 * Scrolling tab row.
 *
 * Selected tabs fill with ink and set their label in paper — the same
 * inversion the primary button uses, so "this one is active" and "this one
 * acts" look related. Unselected tabs carry no border at all; the row reads as
 * text until you engage with it.
 *
 * The selected tab is kept scrolled into view, centred where there is room.
 */
@Composable
fun JyotishTabRow(
    tabs: List<TabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    contentPadding: Dp = 0.dp
) {
    val listState = rememberLazyListState()
    val language = LocalLanguage.current

    LaunchedEffect(selectedIndex, tabs.size) {
        if (selectedIndex in tabs.indices) {
            // Centre the selected tab rather than pinning it to the left edge,
            // so the tabs on either side stay discoverable.
            val viewport = listState.layoutInfo.viewportSize.width
            val item = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.index == selectedIndex }
            val offset = if (viewport > 0 && item != null) {
                -((viewport - item.size) / 2)
            } else {
                0
            }
            listState.animateScrollToItem(selectedIndex, offset)
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor),
        horizontalArrangement = Arrangement.spacedBy(JyotishTokens.PillGap),
        contentPadding = PaddingValues(
            horizontal = JyotishTokens.ScreenPadding + contentPadding,
            vertical = JyotishTokens.SpaceXS
        )
    ) {
        itemsIndexed(
            items = tabs,
            // Keyed on the title: reordering or filtering tabs then keeps each
            // tab's own state instead of recycling it into a neighbour.
            key = { index, tab -> "${index}_${tab.title}" }
        ) { index, tab ->
            JyotishTab(
                tab = tab,
                selected = index == selectedIndex,
                language = language,
                onClick = { onTabSelected(index) }
            )
        }
    }
}

@Composable
private fun JyotishTab(
    tab: TabItem,
    selected: Boolean,
    language: Language,
    onClick: () -> Unit
) {
    val accent = if (tab.accentColor == Color.Unspecified) AppTheme.AccentPrimary else tab.accentColor
    val background by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = JyotishMotion.colorSpec,
        label = "tab-bg"
    )
    val content by animateColorAsState(
        targetValue = if (selected) AppTheme.ButtonText else AppTheme.TextMuted,
        animationSpec = JyotishMotion.colorSpec,
        label = "tab-fg"
    )

    val shape = rememberSelectionShape(selected)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .then(
                // An unselected tab still has to look like a target. A hairline
                // gives it an edge without giving it a fill, which would make
                // the row read as five selected tabs.
                if (selected) {
                    Modifier
                } else {
                    Modifier.border(
                        BorderStroke(JyotishTokens.HairlineWidth, AppTheme.BorderColor),
                        shape
                    )
                }
            )
            .pressableCard(onClick = onClick)
            .padding(
                horizontal = JyotishTokens.SpaceLG,
                vertical = JyotishTokens.PillVerticalPadding + 1.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS + 2.dp)
    ) {
        if (tab.icon != null) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            // Nepali is never uppercased — Devanagari has no case, and the
            // transform only ever risks mangling a conjunct.
            text = displayCaps(tab.title),
            style = JyotishTypeScale.Eyebrow.caps(),
            color = content,
            maxLines = 1,
            softWrap = false
        )
        if (!tab.badge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
                    .background(content.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = tab.badge,
                    style = JyotishTypeScale.ChipLabel,
                    color = content,
                    maxLines = 1
                )
            }
        }
    }
}

/** Scrollable row. Same component as [JyotishTabRow], which already scrolls. */
@Composable
fun JyotishScrollableTabRow(
    tabs: List<TabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    @Suppress("UNUSED_PARAMETER") indicatorColor: Color = Color.Unspecified
) {
    JyotishTabRow(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        modifier = modifier,
        containerColor = containerColor
    )
}

/**
 * Equal-width tabs with a sliding indicator.
 *
 * The indicator is one Box that animates its x-offset, so switching tabs costs
 * an offset animation rather than two colour cross-fades, and the eye is given
 * something continuous to follow.
 */
@Composable
fun JyotishChipTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AppTheme.AccentPrimary
) {
    SlidingTabs(
        segments = tabs.map { SegmentItem(it) },
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        modifier = modifier.padding(horizontal = JyotishTokens.ScreenPadding),
        indicatorColor = accentColor,
        selectedLabelColor = AppTheme.ButtonText,
        unselectedLabelColor = AppTheme.TextMuted,
        trackColor = Color.Transparent,
        trackBorder = null,
        indicatorShape = RoundedCornerShape(JyotishTokens.PillCornerRadius)
    )
}

/**
 * Segmented control. Same mechanism as [JyotishChipTabs], but the group sits
 * inside a sunken track so a two-way choice reads as a single control.
 */
@Composable
fun JyotishSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AppTheme.AccentPrimary
) {
    SlidingTabs(
        segments = tabs.map { SegmentItem(it) },
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        modifier = modifier.padding(horizontal = JyotishTokens.ScreenPadding),
        indicatorColor = accentColor,
        selectedLabelColor = AppTheme.ButtonText,
        unselectedLabelColor = AppTheme.TextMuted,
        trackColor = AppTheme.ChipBackground,
        trackBorder = null,
        // The indicator is a pill inside a slightly-less-round track. Matching
        // the two makes the indicator look like a hole cut in the track; a
        // rounder indicator looks like an object sitting in a groove, which is
        // what a segmented control is meant to be.
        indicatorShape = RoundedCornerShape(JyotishTokens.PillCornerRadius),
        trackShape = RoundedCornerShape(JyotishTokens.PillCornerRadius)
    )
}

/**
 * Segmented control whose selected face is paper rather than ink.
 *
 * The same one-indicator mechanism as [JyotishSegmentedTabs], exposed for the
 * controls that want the selection to read as a card lifted out of a groove
 * instead of as a filled accent — and that need to say a segment has nothing
 * behind it yet without taking the segment away.
 *
 * Anything that switches between mutually exclusive views should come through
 * here. A control that instead cross-fades a fill on each segment shows two
 * lit segments for the length of the fade, which reads as two selections and
 * gives the eye nothing continuous to follow.
 */
@Composable
fun JyotishSlidingSegments(
    segments: List<SegmentItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    indicatorColor: Color = AppTheme.CardBackground,
    selectedLabelColor: Color = AppTheme.TextPrimary,
    unselectedLabelColor: Color = AppTheme.TextSecondary,
    disabledLabelColor: Color = AppTheme.TextMuted.copy(alpha = 0.5f),
    trackColor: Color = AppTheme.ChipBackground
) {
    SlidingTabs(
        segments = segments,
        selectedIndex = selectedIndex,
        onTabSelected = onSelect,
        modifier = modifier,
        indicatorColor = indicatorColor,
        selectedLabelColor = selectedLabelColor,
        unselectedLabelColor = unselectedLabelColor,
        disabledLabelColor = disabledLabelColor,
        trackColor = trackColor,
        trackBorder = null,
        indicatorShape = RoundedCornerShape(JyotishTokens.PillCornerRadius)
    )
}

/**
 * The shared sliding-indicator implementation.
 *
 * Height comes from [IntrinsicSize.Min] rather than a fixed dp: at the Nepali
 * font scale the labels are taller, and hard-coding a height would clip them.
 *
 * The indicator is *drawn*, not laid out. Measuring the track with a
 * `BoxWithConstraints` to get a tab width would put a `SubcomposeLayout`
 * underneath [IntrinsicSize.Min], and subcomposition cannot answer an
 * intrinsic query — it throws instead, taking the screen down the moment the
 * control scrolls into view. A `drawBehind` needs no measurement pass of its
 * own: it already knows the track's width when it paints.
 */
@Composable
private fun SlidingTabs(
    segments: List<SegmentItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier,
    indicatorColor: Color,
    selectedLabelColor: Color,
    unselectedLabelColor: Color,
    trackColor: Color,
    trackBorder: BorderStroke?,
    indicatorShape: Shape,
    trackShape: Shape = indicatorShape,
    disabledLabelColor: Color = unselectedLabelColor.copy(alpha = 0.5f)
) {
    if (segments.isEmpty()) return
    val language = LocalLanguage.current
    val inset = JyotishTokens.SpaceXXS

    val layoutDirection = LocalLayoutDirection.current
    val indicatorStop by animateFloatAsState(
        targetValue = selectedIndex.coerceIn(0, segments.lastIndex).toFloat(),
        animationSpec = JyotishMotion.indicatorFractionSpec,
        label = "tab-indicator"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(trackShape)
            .background(trackColor)
            .then(
                if (trackBorder != null) {
                    Modifier.border(trackBorder, trackShape)
                } else {
                    Modifier
                }
            )
            .padding(inset)
            .drawBehind {
                val tabWidth = size.width / segments.size
                val outline = indicatorShape.createOutline(
                    Size(tabWidth, size.height),
                    layoutDirection,
                    this
                )
                translate(left = tabWidth * indicatorStop) {
                    drawOutline(outline, color = indicatorColor)
                }
            }
    ) {
        segments.forEachIndexed { index, segment ->
            val selected = index == selectedIndex
            val textColor by animateColorAsState(
                targetValue = when {
                    selected -> selectedLabelColor
                    !segment.enabled -> disabledLabelColor
                    else -> unselectedLabelColor
                },
                animationSpec = JyotishMotion.colorSpec,
                label = "tab-label"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(indicatorShape)
                    // No ripple. The indicator already travels to the segment
                    // under the finger, and a ripple lighting up one segment
                    // while the indicator is still leaving another puts two
                    // highlights on a three-way control.
                    .pressableCard(
                        indication = null,
                        onClick = { onTabSelected(index) }
                    )
                    .padding(
                        horizontal = JyotishTokens.SpaceXS,
                        vertical = JyotishTokens.PillVerticalPadding
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
                ) {
                    Text(
                        text = displayCaps(segment.title),
                        style = JyotishTypeScale.Eyebrow.caps(),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (segment.icon != null) {
                        Icon(
                            imageVector = segment.icon,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(JyotishTokens.IconTiny)
                        )
                    }
                }
            }
        }
    }
}

/** Feature-level tab navigation. Screens call this rather than Material's tabs. */
@Composable
fun JyotishFeatureTabs(
    tabs: List<TabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    JyotishTabRow(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

/**
 * Filter chip wrapper. Defaults now resolve to the JyotishSakha palette
 * instead of Material's, so a bare call site looks right without arguments.
 *
 * The pill also opts out of Material's 48dp minimum-interactive reservation
 * and takes [JyotishTokens.ChipHeight] as its own height. The reservation is
 * invisible padding: a chip drawn 32dp tall still occupies 48, so a wrapped
 * row of them sits 16dp apart vertically and one fewer fits per line. The
 * chip is now the target rather than a box around the target.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JyotishChoicePill(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = rememberSelectionShape(selected),
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(
        containerColor = Color.Transparent,
        labelColor = AppTheme.TextSecondary,
        selectedContainerColor = AppTheme.AccentPrimary,
        selectedLabelColor = AppTheme.ButtonText,
        selectedLeadingIconColor = AppTheme.ButtonText
    ),
    elevation: SelectableChipElevation? = FilterChipDefaults.filterChipElevation(
        elevation = JyotishTokens.CardElevation,
        pressedElevation = JyotishTokens.CardElevation,
        focusedElevation = JyotishTokens.CardElevation,
        hoveredElevation = JyotishTokens.CardElevation
    ),
    border: BorderStroke? = BorderStroke(
        JyotishTokens.HairlineWidth,
        if (selected) Color.Transparent else AppTheme.BorderColor
    ),
    // Remembered: a fresh MutableInteractionSource on every recomposition drops
    // the press state mid-gesture and leaks the ripple.
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier.defaultMinSize(minHeight = JyotishTokens.ChipHeight),
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource
    )
    }
}

@Composable
fun JyotishNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    selectedContentColor: Color = LocalContentColor.current,
    unselectedContentColor: Color = selectedContentColor.copy(alpha = 0.7f),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    Tab(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        text = text,
        icon = icon,
        selectedContentColor = selectedContentColor,
        unselectedContentColor = unselectedContentColor,
        interactionSource = interactionSource
    )
}

/** A thin inline divider for tab strips that need separating from content. */
@Composable
fun JyotishTabDivider(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(JyotishTokens.HairlineWidth)
            .background(AppTheme.DividerColor)
    )
}

/**
 * [JyotishTabRow] for the common case: plain labels, the app accent, and the
 * screen's standard padding above the content.
 *
 * Ten analysis screens each declared their own `private fun XTabSelector` and
 * seven of those were byte-identical: a `LazyRow` of `JyotishChoicePill` with
 * a hand-built `FilterChipDefaults.filterChipColors` block and 16dp/12dp
 * literals. Three had already moved to [JyotishTabRow], so the app shipped two
 * different tab controls — one that slides a single indicator and one that
 * re-tints a pill — depending on which screen you were standing in.
 *
 * The overload cannot be called `JyotishTabRow`: `List<String>` and
 * `List<TabItem>` erase to the same JVM signature.
 */
@Composable
fun JyotishLabelTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = Color.Unspecified
) {
    JyotishTabRow(
        tabs = tabs.map { title -> TabItem(title = title, accentColor = accentColor) },
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        // Vertical only: [JyotishTabRow] already insets its own content by
        // ScreenPadding, and padding the row as well pushed the first tab in
        // by 32dp — half a pill further than every other screen's first tab.
        modifier = modifier.padding(vertical = JyotishTokens.SpaceXS)
    )
}

/**
 * A horizontal rail for picking one value out of a set — a planet, a divisional
 * chart, a first letter.
 *
 * This is the sibling of [JyotishTabRow], and the distinction is what the
 * selection *means*. A tab switches which page you are reading, so it is styled
 * as navigation: eyebrow caps, ink fill, and no notion of "nothing selected".
 * A rail picks a subject the page then talks about, so it keeps proper names in
 * their own case and it can be empty — tapping the selected item clears it when
 * [deselectable] is set, which is how the transit screens let you go back to
 * the all-planets view.
 *
 * Four screens hand-rolled this rail, and each one wrote its own
 * `FilterChipDefaults.filterChipColors` block: one filled the selected pill
 * with 20% accent, one with solid accent and white text, one with
 * `ChartDetailColors.AccentGold` and its own border spec, and one drew
 * [KitCard] pills that inverted to `TextPrimary`. Same gesture, four different
 * answers to "which one is selected". They agree now, and a rail added to a
 * fifth screen agrees for free.
 *
 * Like [JyotishTabRow] the rail keeps the selected item scrolled into view, so
 * a sixteen-varga rail does not open with the current chart off screen.
 */
@Composable
fun <T> JyotishSelectionRail(
    items: List<T>,
    selected: T?,
    onSelect: (T?) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    accentColor: Color = Color.Unspecified,
    deselectable: Boolean = false
) {
    val listState = rememberLazyListState()
    val accent = if (accentColor == Color.Unspecified) AppTheme.AccentPrimary else accentColor
    val selectedIndex = items.indexOf(selected)

    LaunchedEffect(selectedIndex, items.size) {
        if (selectedIndex >= 0) {
            val viewport = listState.layoutInfo.viewportSize.width
            val item = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.index == selectedIndex }
            val offset = if (viewport > 0 && item != null) -((viewport - item.size) / 2) else 0
            listState.animateScrollToItem(selectedIndex, offset)
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(JyotishTokens.PillGap),
        contentPadding = PaddingValues(
            horizontal = JyotishTokens.ScreenPadding,
            vertical = JyotishTokens.SpaceXS
        )
    ) {
        itemsIndexed(
            items = items,
            key = { index, item -> "${index}_${label(item)}" }
        ) { _, item ->
            val isSelected = item == selected
            JyotishChoicePill(
                selected = isSelected,
                onClick = { onSelect(if (isSelected && deselectable) null else item) },
                label = {
                    Text(
                        text = label(item),
                        style = JyotishTypeScale.ChipLabel,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.Transparent,
                    labelColor = AppTheme.TextSecondary,
                    selectedContainerColor = accent,
                    selectedLabelColor = AppTheme.ButtonText
                )
            )
        }
    }
}
