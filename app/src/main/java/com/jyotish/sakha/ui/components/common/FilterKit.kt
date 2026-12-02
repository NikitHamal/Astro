package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKeyFilterUi
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.emphasized

/**
 * The filter control, in one place.
 *
 * Before this, narrowing a list meant a wrapping row of pills: ten categories
 * at three or four to a line, so the filter took a third of the screen before
 * a single result appeared, and every screen drew its own with its own
 * spacing, its own colours and its own idea of where the counts went.
 *
 * It is one button now. Tapping it opens a sheet with the options as full
 * width rows — which is also the only layout where a long Nepali category name
 * and a count can both be read. The button carries the state: at rest it is a
 * rounded cookie in the chip colour, and when something is selected it morphs
 * to [MaterialShapes.Sunny] in the accent, so "a filter is on" is visible from
 * across the screen without spending a line of text on it.
 */
@Immutable
data class FilterOption<T>(
    val value: T,
    val label: String,
    val count: Int? = null,
    val icon: ImageVector? = null,
    val tint: Color? = null
)

/** Size of the tap target. Matches [JyotishTokens.ChipHeight] so it lines up beside a pill or a search field. */
private val FilterButtonSize = 40.dp

/**
 * The button. Icon only — the sheet says what the options are, and a label
 * here would just be the word "Filter" taking up room next to a funnel.
 */
@Composable
fun JyotishFilterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    icon: ImageVector = Icons.Outlined.FilterList,
    contentDescription: String? = null
) {
    val colors = AppTheme.current
    val background by animateColorAsState(
        targetValue = if (active) colors.AccentPrimary.copy(alpha = 0.14f) else colors.ChipBackground,
        animationSpec = JyotishMotion.colorSpec,
        label = "filterButtonBackground"
    )
    val tint by animateColorAsState(
        targetValue = if (active) colors.AccentPrimary else colors.TextSecondary,
        animationSpec = JyotishMotion.colorSpec,
        label = "filterButtonTint"
    )
    // The shape is the state. Sunny is scalloped where the cookie is smooth,
    // which reads as "on" at a glance and at any font scale.
    val shape = if (active) MaterialShapes.Sunny.toShape() else MaterialShapes.Cookie4Sided.toShape()
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(FilterButtonSize)
            .clip(shape)
            .background(background)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription ?: stringResource(StringKeyFilterUi.FILTER_OPEN),
            tint = tint,
            modifier = Modifier.size(JyotishTokens.IconCard)
        )
    }
}

/**
 * The button plus the one line that says what it is currently doing.
 *
 * For a screen with no search field this is the whole filter affordance, and
 * it costs one row instead of four.
 */
@Composable
fun JyotishFilterBar(
    summary: String,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    icon: ImageVector = Icons.Outlined.FilterList
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = summary,
            style = JyotishTypeScale.DataValue,
            color = AppTheme.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
        JyotishFilterButton(onClick = onOpenFilters, active = active, icon = icon)
    }
}

/**
 * The sheet. Single choice with an explicit "All" at the top, which is what
 * every filter in this app actually is.
 *
 * [selected] of `null` means All. Picking a row selects and dismisses in one
 * gesture — there is no Apply button, because with one choice to make a second
 * tap is a tax rather than a confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> JyotishFilterSheet(
    title: String,
    options: List<FilterOption<T>>,
    selected: T?,
    onSelect: (T?) -> Unit,
    onDismiss: () -> Unit,
    allLabel: String = stringResource(StringKeyFilterUi.FILTER_ALL),
    allCount: Int? = null,
    allowAll: Boolean = true
) {
    val colors = AppTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.BottomSheetBackground,
        contentColor = colors.TextPrimary,
        shape = RoundedCornerShape(
            topStart = JyotishTokens.SheetCornerRadius,
            topEnd = JyotishTokens.SheetCornerRadius
        ),
        dragHandle = { FilterSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = JyotishTokens.ScreenPadding,
                    end = JyotishTokens.ScreenPadding,
                    bottom = JyotishTokens.SpaceXXL
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel(title = title, modifier = Modifier.weight(1f))
                if (allowAll && selected != null) {
                    Text(
                        text = stringResource(StringKeyFilterUi.FILTER_CLEAR),
                        style = JyotishTypeScale.DataValue,
                        color = colors.AccentPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
                            .clickable { onSelect(null) }
                            .padding(
                                horizontal = JyotishTokens.SpaceXS,
                                vertical = JyotishTokens.SpaceXXS
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.padding(top = JyotishTokens.SpaceXXS))

            KitGroup {
                // A picker with a required answer (which planet? which varga?)
                // has no "All" and nothing to clear; a filter over a list does.
                if (allowAll) {
                    FilterSheetRow(
                        label = allLabel,
                        count = allCount,
                        icon = null,
                        tint = null,
                        selected = selected == null,
                        first = true,
                        onClick = { onSelect(null) }
                    )
                }
                options.forEachIndexed { index, option ->
                    FilterSheetRow(
                        label = option.label,
                        count = option.count,
                        icon = option.icon,
                        tint = option.tint,
                        selected = selected == option.value,
                        first = !allowAll && index == 0,
                        onClick = { onSelect(option.value) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterSheetRow(
    label: String,
    count: Int?,
    icon: ImageVector?,
    tint: Color?,
    selected: Boolean,
    first: Boolean,
    onClick: () -> Unit
) {
    val colors = AppTheme.current
    val accent = tint ?: colors.AccentPrimary

    KitGroupRow(first = first, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = JyotishTokens.ListItemMinHeight - JyotishTokens.RowPadding * 2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accent else colors.TextMuted,
                    modifier = Modifier.size(JyotishTokens.IconRow)
                )
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
            }
            Text(
                text = label,
                style = if (selected) JyotishTypeScale.RowTitle.emphasized() else JyotishTypeScale.RowTitle,
                color = if (selected) accent else colors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (count != null) {
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                Text(
                    text = count.toString(),
                    style = JyotishTypeScale.DataValue,
                    color = colors.TextMuted
                )
            }
            if (selected) {
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(JyotishTokens.IconRow)
                )
            }
        }
    }
}

@Composable
private fun FilterSheetHandle() {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .padding(top = JyotishTokens.SpaceSM, bottom = JyotishTokens.SpaceXS)
                .size(width = 32.dp, height = 4.dp)
                .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
                .background(AppTheme.DividerColor)
        )
    }
}

/**
 * The empty state for a list that a filter has emptied.
 *
 * Distinct from "this chart has none of these", which is not the reader's
 * doing and has a different answer.
 */
@Composable
fun JyotishFilteredEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = JyotishTokens.SpaceXXL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
    ) {
        Text(
            text = stringResource(StringKeyFilterUi.FILTER_NONE_MATCH),
            style = JyotishTypeScale.CardTitle,
            color = AppTheme.TextPrimary
        )
        Text(
            text = stringResource(StringKeyFilterUi.FILTER_NONE_MATCH_HINT),
            style = JyotishTypeScale.DataValue,
            color = AppTheme.TextSecondary
        )
    }
}
