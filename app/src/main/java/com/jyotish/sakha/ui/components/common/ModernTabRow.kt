package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.NeoVedicTokens

/**
 * Tab data class for modern tab row
 */
data class TabItem(
    val title: String,
    val icon: ImageVector? = null,
    val badge: String? = null,
    val accentColor: Color = Color.Unspecified
)

/**
 * Square mono-caps tab row with full inversion.
 * Selected tab: ink fill + paper text. Unselected: transparent + hairline border.
 * No pills, no tinted backgrounds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernPillTabRow(
    tabs: List<TabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent, // Ignored in new style
    contentPadding: Dp = 0.dp // Kept for source compatibility; ignored in new style
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0 && selectedIndex < tabs.size) {
            listState.animateScrollToItem(
                index = selectedIndex,
                scrollOffset = -100
            )
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor),
        horizontalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceXS),
        contentPadding = PaddingValues(horizontal = NeoVedicTokens.PillHorizontalPadding + contentPadding)
    ) {
        itemsIndexed(tabs) { index, tab ->
            val isSelected = index == selectedIndex
            FilterChip(
                selected = isSelected,
                onClick = { onTabSelected(index) },
                label = {
                    Text(
                        text = tab.title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                leadingIcon = tab.icon?.let { icon ->
                    {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(NeoVedicTokens.SpaceMD + NeoVedicTokens.SpaceXXS)
                        )
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppTheme.AccentPrimary,
                    selectedLabelColor = AppTheme.ButtonText,
                    containerColor = Color.Transparent,
                    labelColor = AppTheme.TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = AppTheme.BorderColor,
                    selectedBorderColor = AppTheme.AccentPrimary,
                    borderWidth = NeoVedicTokens.HairlineWidth,
                    selectedBorderWidth = NeoVedicTokens.HairlineWidth
                ),
                shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
            )
        }
    }
}

/**
 * Modern scrollable tab row using chip style.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernScrollableTabRow(
    tabs: List<TabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent, // Ignored
    indicatorColor: Color = AppTheme.AccentPrimary // Ignored
) {
    // Use the same implementation as ModernPillTabRow as it's already scrollable
    ModernPillTabRow(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

/**
 * Compact chip-style tab selector for dense layouts
 */
@Composable
fun CompactChipTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AppTheme.AccentPrimary
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = NeoVedicTokens.SpaceMD),
        horizontalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceXS)
    ) {
        tabs.forEachIndexed { index, title ->
            val isSelected = index == selectedIndex
            val backgroundColor by animateColorAsState(
                targetValue = if (isSelected) accentColor
                else Color.Transparent,
                animationSpec = tween(200),
                label = "chipBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) AppTheme.ButtonText else AppTheme.TextMuted,
                animationSpec = tween(200),
                label = "chipText"
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(NeoVedicTokens.ChipCornerRadius))
                    .clickable { onTabSelected(index) },
                color = backgroundColor,
                shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius),
                border = BorderStroke(
                    NeoVedicTokens.HairlineWidth,
                    if (isSelected) accentColor else AppTheme.BorderColor
                )
            ) {
                Box(
                    modifier = Modifier.padding(vertical = NeoVedicTokens.PillVerticalPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Segmented control style tabs
 */
@Composable
fun SegmentedControlTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = AppTheme.AccentPrimary
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = NeoVedicTokens.SpaceMD),
        color = Color.Transparent,
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier.padding(NeoVedicTokens.SpaceXXS)
        ) {
            tabs.forEachIndexed { index, title ->
                val isSelected = index == selectedIndex
                val backgroundColor by animateColorAsState(
                    targetValue = if (isSelected) accentColor else Color.Transparent,
                    animationSpec = tween(200),
                    label = "segmentBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) AppTheme.ButtonText else AppTheme.TextMuted,
                    animationSpec = tween(200),
                    label = "segmentText"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(NeoVedicTokens.ChipCornerRadius))
                        .background(backgroundColor)
                        .clickable { onTabSelected(index) }
                        .padding(vertical = NeoVedicTokens.PillVerticalPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor
                    )
                }
            }
        }
    }
}

/**
 * Standardized entrypoint for feature-level tab navigation.
 * Use this wrapper from screens instead of direct Material tab APIs.
 */
@Composable
fun NeoVedicFeatureTabs(
    tabs: List<TabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ModernPillTabRow(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeoVedicChoicePill(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius),
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
    elevation: SelectableChipElevation? = FilterChipDefaults.filterChipElevation(),
    border: BorderStroke? = FilterChipDefaults.filterChipBorder(enabled = enabled, selected = selected),
    interactionSource: MutableInteractionSource = MutableInteractionSource()
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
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

@Composable
fun NeoVedicNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    text: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    selectedContentColor: Color = LocalContentColor.current,
    unselectedContentColor: Color = selectedContentColor.copy(alpha = 0.7f),
    interactionSource: MutableInteractionSource = MutableInteractionSource()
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
