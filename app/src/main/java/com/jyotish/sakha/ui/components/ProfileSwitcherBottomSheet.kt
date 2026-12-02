package com.jyotish.sakha.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ripple
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.data.repository.SavedChart
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.rememberPressShape
import com.jyotish.sakha.ui.components.common.rememberSelectionShape
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import java.time.format.DateTimeFormatter
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.emphasized
import com.jyotish.sakha.ui.components.common.badgeShape

private val SpringSpec = JyotishMotion.colorSpec
private val SpringSpecDp: FiniteAnimationSpec<Dp> = JyotishMotion.indicatorSpec

/**
 * Profile Switcher Bottom Sheet
 *
 * A Material3 modal bottom sheet for switching between saved birth charts.
 * Features:
 * - Full expansion by default (no partial state)
 * - Deduplication of charts by ID
 * - Proper navigation bar padding
 * - Theme-aware colors
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSwitcherBottomSheet(
    savedCharts: List<SavedChart>,
    selectedChartId: Long?,
    onChartSelected: (SavedChart) -> Unit,
    onAddNewChart: () -> Unit,
    onEditChart: (SavedChart) -> Unit = {},
    onDeleteChart: (SavedChart) -> Unit = {},
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val hapticFeedback = LocalHapticFeedback.current
    val colors = AppTheme.current

    // State for delete confirmation dialog
    var chartToDelete by remember { mutableStateOf<SavedChart?>(null) }

    // Deduplicate charts by ID to prevent duplicate entries
    val uniqueCharts = remember(savedCharts) {
        savedCharts.distinctBy { it.id }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.BottomSheetBackground,
        contentColor = colors.TextPrimary,
        shape = RoundedCornerShape(
            topStart = JyotishTokens.SheetCornerRadius,
            topEnd = JyotishTokens.SheetCornerRadius
        ),
        dragHandle = { ProfileSwitcherDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = JyotishTokens.SpaceXS)
        ) {
            ProfileSwitcherHeader(count = uniqueCharts.size)

            if (uniqueCharts.isEmpty()) {
                ProfileSwitcherEmptyState()
            } else {
                ProfileChartsList(
                    charts = uniqueCharts,
                    selectedChartId = selectedChartId,
                    onChartSelected = { chart ->
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onChartSelected(chart)
                    },
                    onEditChart = { chart ->
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEditChart(chart)
                    },
                    onDeleteChart = { chart ->
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        chartToDelete = chart
                    }
                )
            }

            AddNewChartButton(
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAddNewChart()
                }
            )

            // Extra spacer for navigation bar area
            Spacer(modifier = Modifier.height(JyotishTokens.SectionSpacing))
        }
    }

    // Delete confirmation dialog
    chartToDelete?.let { chart ->
        DeleteChartConfirmationDialog(
            chartName = chart.name,
            onConfirm = {
                onDeleteChart(chart)
                chartToDelete = null
            },
            onDismiss = { chartToDelete = null }
        )
    }
}

/**
 * Confirmation dialog for deleting a birth chart/profile
 */
@Composable
private fun DeleteChartConfirmationDialog(
    chartName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.CardBackground,
        shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
        title = {
            Text(
                text = stringResource(StringKey.PROFILE_DELETE_TITLE),
                color = colors.TextPrimary,
                style = JyotishTypeScale.RowTitle
            )
        },
        text = {
            Text(
                text = stringResource(StringKey.PROFILE_DELETE_MESSAGE).replace("{name}", chartName),
                color = colors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(StringKey.BTN_DELETE),
                    color = colors.ErrorColor,
                    style = JyotishTypeScale.RowTitle
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKey.BTN_CANCEL),
                    color = colors.TextSecondary
                )
            }
        }
    )
}

@Composable
private fun ProfileSwitcherDragHandle() {
    Box(
        modifier = Modifier
            .padding(top = JyotishTokens.SpaceSM, bottom = JyotishTokens.SpaceXS)
            .width(32.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
            .background(AppTheme.BottomSheetHandle.copy(alpha = 0.4f))
    )
}

@Composable
private fun ProfileSwitcherHeader(count: Int) {
    // The sheet's own title, with the number of profiles beside it rather than
    // under it — a count is a fact about the list, not a subtitle.
    SectionLabel(
        title = stringResource(StringKey.PROFILE_SWITCH),
        count = if (count > 0) count else null,
        modifier = Modifier.padding(
            start = JyotishTokens.SectionHorizontalPadding,
            end = JyotishTokens.SectionHorizontalPadding,
            top = JyotishTokens.SpaceXS,
            bottom = JyotishTokens.SpaceSM
        )
    )
}

@Composable
private fun ProfileSwitcherEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 52.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
        ) {
            // The same twelve-sided cookie the full-screen empty states use.
            // A dead end should look the same wherever the reader hits it.
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(AppTheme.ChipBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = stringResource(StringKey.PROFILE_NO_SAVED_CHARTS),
                style = JyotishTypeScale.DataValue,
                color = AppTheme.TextMuted
            )

            Text(
                text = stringResource(StringKey.PROFILE_ADD_FIRST_CHART),
                style = JyotishTypeScale.Body,
                color = AppTheme.TextSubtle
            )
        }
    }
}

@Composable
private fun ProfileChartsList(
    charts: List<SavedChart>,
    selectedChartId: Long?,
    onChartSelected: (SavedChart) -> Unit,
    onEditChart: (SavedChart) -> Unit,
    onDeleteChart: (SavedChart) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 380.dp),
        contentPadding = PaddingValues(horizontal = JyotishTokens.SpaceSM),
        verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
    ) {
        items(
            items = charts,
            key = { chart -> chart.id }
        ) { chart ->
            ProfileItem(
                chart = chart,
                isSelected = chart.id == selectedChartId,
                onClick = { onChartSelected(chart) },
                onEdit = { onEditChart(chart) },
                onDelete = { onDeleteChart(chart) }
            )
        }
    }
}

@Composable
private fun ProfileItem(
    chart: SavedChart,
    isSelected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    // Selection is a container, not a tint on the text. The row grows a wash
    // behind it and the wash is a rounded rectangle inset from the sheet edge —
    // the same move the grouped rows make elsewhere, so a chosen profile reads
    // as an object rather than as a highlighted line of a list.
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            AppTheme.AccentPrimary.copy(alpha = 0.08f)
        } else {
            Color.Transparent
        },
        animationSpec = SpringSpec,
        label = "profile_item_bg"
    )
    val containerShape = rememberSelectionShape(
        selected = isSelected,
        selectedRadius = JyotishTokens.GroupCornerRadius,
        unselectedRadius = JyotishTokens.ElementCornerRadius
    )

    val birthChartFallback = stringResource(StringKey.PROFILE_BIRTH_CHART)
    val formattedDetails = remember(chart.dateTime, chart.location, birthChartFallback) {
        formatChartDetails(chart, birthChartFallback)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val selectedText = stringResource(StringKey.PROFILE_SELECTED)

    val accessibilityDesc = buildString {
        append(chart.name)
        append(", ")
        append(formattedDetails)
        if (isSelected) append(", $selectedText")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = AppTheme.AccentPrimary.copy(alpha = 0.12f)),
                onClick = onClick,
                role = Role.Button
            )
            .semantics {
                contentDescription = accessibilityDesc
                selected = isSelected
                role = Role.Button
            }
            .padding(
                start = JyotishTokens.SpaceSM,
                end = JyotishTokens.SpaceXXS,
                top = JyotishTokens.SpaceXS,
                bottom = JyotishTokens.SpaceXS
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAvatar(
            name = chart.name,
            isSelected = isSelected,
            size = 44.dp
        )

        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = chart.name,
                style = if (isSelected) JyotishTypeScale.BodyLarge.emphasized() else JyotishTypeScale.BodyLarge,
                color = if (isSelected) AppTheme.TextPrimary else AppTheme.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = formattedDetails,
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Selected checkmark
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(JyotishMotion.effects()) +
                    scaleIn(JyotishMotion.standard(), initialScale = 0.7f),
            exit = fadeOut(JyotishMotion.fastEffects()) +
                    scaleOut(JyotishMotion.exit(), targetScale = 0.7f)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(badgeShape(24.dp))
                    .background(AppTheme.AccentPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = AppTheme.ButtonText,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        // Edit button
        IconButton(
            onClick = onEdit,
            modifier = Modifier.size(JyotishTokens.TopBarIconSize)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = stringResource(StringKey.BTN_EDIT),
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }

        // Delete button
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(JyotishTokens.TopBarIconSize)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = stringResource(StringKey.BTN_DELETE),
                tint = AppTheme.ErrorColor.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Stable
@Composable
fun ProfileAvatar(
    name: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val initials = remember(name) {
        extractInitials(name)
    }

    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 1.dp,
        animationSpec = SpringSpecDp,
        label = "avatar_border_width"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) AppTheme.AccentPrimary else AppTheme.BorderColor,
        animationSpec = SpringSpec,
        label = "avatar_border_color"
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) AppTheme.AccentPrimary else AppTheme.TextSecondary,
        animationSpec = SpringSpec,
        label = "avatar_text_color"
    )

    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            AppTheme.AccentPrimary.copy(alpha = 0.1f)
        } else {
            AppTheme.CardBackground
        },
        animationSpec = SpringSpec,
        label = "avatar_bg"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(
                width = borderWidth,
                color = borderColor,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        // The one place a proportional size is right: the avatar is drawn at
        // three different diameters and the initials have to track it.
        Text(
            text = initials,
            style = JyotishTypeScale.BadgeLabel.copy(fontSize = (size.value / 2.4f).sp),
            color = textColor
        )
    }
}

@Composable
private fun AddNewChartButton(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val addNewChartDesc = stringResource(StringKey.PROFILE_ADD_NEW_CHART)

    // This used to be a full-bleed row divided off from the list, which made
    // adding a profile look like one more profile. As an inset pill it reads as
    // the sheet's action, and it deforms under the finger like every other one.
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = JyotishTokens.PillCornerRadius,
        pressed = JyotishTokens.ElementCornerRadius
    )

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = JyotishTokens.SectionHorizontalPadding,
                end = JyotishTokens.SectionHorizontalPadding,
                top = JyotishTokens.SpaceSM
            )
            .semantics { contentDescription = addNewChartDesc },
        shape = shape,
        color = AppTheme.AccentPrimary.copy(alpha = 0.08f),
        interactionSource = interactionSource
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = JyotishTokens.SpaceSM,
                vertical = JyotishTokens.SpaceSM
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(badgeShape(36.dp))
                    .background(AppTheme.AccentPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = AppTheme.ButtonText,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

            Text(
                text = addNewChartDesc,
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary
            )
        }
    }
}

@Composable
fun ProfileHeaderRow(
    currentChart: SavedChart?,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val selectProfileText = stringResource(StringKey.PROFILE_SELECT)

    val accessibilityDesc = currentChart?.let {
        String.format(
            stringResource(StringKey.PROFILE_CURRENT_A11Y),
            it.name
        )
    } ?: stringResource(StringKey.PROFILE_NO_SELECTED_A11Y)

    // A tonal pill rather than a bare row. The switcher is a control, and in a
    // bar with no elevation the only way to say so is to give it a container —
    // it also lets the chevron sit inside something instead of floating beside
    // a name. Pressed, the pill deforms to a squircle, like every other
    // affordance in the app.
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = JyotishTokens.PillCornerRadius,
        pressed = JyotishTokens.ElementCornerRadius
    )

    Surface(
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onProfileClick()
        },
        modifier = modifier.semantics { contentDescription = accessibilityDesc },
        shape = shape,
        color = AppTheme.ChipBackground,
        interactionSource = interactionSource
    ) {
        Row(
            modifier = Modifier.padding(
                start = JyotishTokens.SpaceXXS + 2.dp,
                end = JyotishTokens.SpaceXS,
                top = JyotishTokens.SpaceXXS + 2.dp,
                bottom = JyotishTokens.SpaceXXS + 2.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentChart != null) {
                ProfileAvatar(
                    name = currentChart.name,
                    isSelected = true,
                    size = 28.dp
                )

                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))

                Text(
                    text = currentChart.name,
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 116.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(AppTheme.CardBackground)
                        .border(JyotishTokens.HairlineWidth, AppTheme.BorderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = AppTheme.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))

                Text(
                    text = selectProfileText,
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.TextMuted,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun extractInitials(name: String): String {
    return name
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { word ->
            word.firstOrNull { it.isLetter() }?.uppercaseChar()
        }
        .joinToString("")
        .ifEmpty { "?" }
}

private fun formatChartDetails(chart: SavedChart, fallback: String): String {
    val formattedDate = try {
        chart.dateTime.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
    } catch (_: Exception) {
        null
    }

    val location = chart.location.trim().takeIf { it.isNotBlank() }

    return when {
        formattedDate != null && location != null -> "$formattedDate   $location"
        formattedDate != null -> formattedDate
        location != null -> location
        else -> fallback
    }
}

