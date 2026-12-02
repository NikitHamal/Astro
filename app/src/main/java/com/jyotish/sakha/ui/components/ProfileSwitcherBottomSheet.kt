package com.jyotish.sakha.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import com.jyotish.sakha.ui.components.common.JyotishMorphSearch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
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

/** The chosen profile reads as a saffron card on the darker sheet; ink on it keeps the contrast high in both themes. */
private val ProfileHero = Color(0xFFF2C14E)
private val ProfileHeroInk = Color(0xFF1C1606)

private val SpringSpec = JyotishMotion.colorSpec
private val SpringSpecDp: FiniteAnimationSpec<Dp> = JyotishMotion.indicatorSpec

/**
 * Profile switcher, Material 3 Expressive.
 *
 * The sheet is a darker surface than the page ([AppTheme.SheetSurface]) so the
 * profile cards stand on it instead of dissolving into it. Cards are a
 * connected list: round at the ends of the list, tight where they meet. The
 * chosen card inverts to ink, rounds all the way, and opens its actions in
 * place, so there is no row of icon buttons on every profile.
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

    var chartToDelete by remember { mutableStateOf<SavedChart?>(null) }
    var query by remember { mutableStateOf("") }

    // Deduplicate charts by ID to prevent duplicate entries
    val uniqueCharts = remember(savedCharts) { savedCharts.distinctBy { it.id } }
    val visible = remember(uniqueCharts, query) {
        val q = query.trim()
        if (q.isEmpty()) uniqueCharts
        else uniqueCharts.filter { it.name.contains(q, ignoreCase = true) || it.location.contains(q, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppTheme.SheetSurface,
        contentColor = AppTheme.TextPrimary,
        shape = RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius),
        dragHandle = { ProfileSwitcherDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = JyotishTokens.SpaceSM)
                .padding(bottom = JyotishTokens.SpaceSM)
        ) {
            if (uniqueCharts.size > SearchThreshold) {
                // The shared morph search: the title at rest, a field that grows over it in use.
                JyotishMorphSearch(
                    title = stringResource(StringKey.PROFILE_SWITCH),
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(StringKey.PROFILE_SEARCH),
                    hasResults = visible.isNotEmpty(),
                    modifier = Modifier.padding(horizontal = JyotishTokens.SpaceXS, vertical = JyotishTokens.SpaceXS)
                )
            } else {
                ProfileSwitcherHeader(count = uniqueCharts.size)
            }

            Spacer(Modifier.height(JyotishTokens.SpaceXS))

            if (uniqueCharts.isEmpty()) {
                ProfileSwitcherEmptyState()
            } else {
                ProfileChartsList(
                    charts = visible,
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
        }
    }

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

private val SheetRadius = 32.dp
private val ListEndRadius = 28.dp
private val ListJoinRadius = 10.dp
private const val SearchThreshold = 4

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
            .background(AppTheme.TextMuted.copy(alpha = 0.6f))
    )
}

@Composable
private fun ProfileSwitcherHeader(count: Int) {
    SectionLabel(
        title = stringResource(StringKey.PROFILE_SWITCH),
        count = if (count > 0) count else null,
        modifier = Modifier.padding(
            start = JyotishTokens.SpaceXS,
            end = JyotishTokens.SpaceXS,
            top = JyotishTokens.SpaceXS,
            bottom = JyotishTokens.SpaceXS
        )
    )
}

@Composable
private fun ProfileSwitcherEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(MaterialShapes.Cookie12Sided.toShape())
                    .background(AppTheme.SheetItem),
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
    // Avatar tones come from the theme's semantic colours, handed out by id so
    // a profile keeps its colour for as long as it exists.
    val tones = listOf(AppTheme.SuccessColor, AppTheme.WarningColor, AppTheme.ErrorColor, AppTheme.InfoColor)
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 400.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        itemsIndexed(
            items = charts,
            key = { _, chart -> chart.id }
        ) { index, chart ->
            ProfileItem(
                chart = chart,
                isSelected = chart.id == selectedChartId,
                first = index == 0,
                last = index == charts.lastIndex,
                tone = tones[Math.floorMod(chart.id, tones.size.toLong()).toInt()],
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
    first: Boolean,
    last: Boolean,
    tone: Color,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val container by animateColorAsState(
        targetValue = if (isSelected) ProfileHero else AppTheme.SheetItem,
        animationSpec = SpringSpec,
        label = "profile_item_bg"
    )
    val content by animateColorAsState(
        targetValue = if (isSelected) ProfileHeroInk else AppTheme.TextPrimary,
        animationSpec = SpringSpec,
        label = "profile_item_fg"
    )
    val top by animateDpAsState(
        targetValue = if (isSelected || first) ListEndRadius else ListJoinRadius,
        animationSpec = JyotishMotion.short(),
        label = "profile_item_top"
    )
    val bottom by animateDpAsState(
        targetValue = if (isSelected || last) ListEndRadius else ListJoinRadius,
        animationSpec = JyotishMotion.short(),
        label = "profile_item_bottom"
    )

    val birthChartFallback = stringResource(StringKey.PROFILE_BIRTH_CHART)
    val formattedDetails = remember(chart.dateTime, chart.location, birthChartFallback) {
        formatChartDetails(chart, birthChartFallback)
    }
    val selectedText = stringResource(StringKey.PROFILE_SELECTED)
    val accessibilityDesc = buildString {
        append(chart.name)
        append(", ")
        append(formattedDetails)
        if (isSelected) append(", $selectedText")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
            .background(container)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = content.copy(alpha = 0.16f)),
                    onClick = onClick,
                    role = Role.Button
                )
                .semantics {
                    contentDescription = accessibilityDesc
                    selected = isSelected
                    role = Role.Button
                }
                .padding(JyotishTokens.SpaceSM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileTile(name = chart.name, selected = isSelected, tone = tone)

            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = chart.name,
                    style = JyotishTypeScale.BodyLarge.emphasized(),
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDetails,
                    style = JyotishTypeScale.BodyCompact,
                    color = content.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(JyotishMotion.effects()) +
                        scaleIn(JyotishMotion.standard(), initialScale = 0.7f),
                exit = fadeOut(JyotishMotion.fastEffects()) +
                        scaleOut(JyotishMotion.exit(), targetScale = 0.7f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(ProfileHeroInk),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = ProfileHero,
                        modifier = Modifier.size(JyotishTokens.IconRow)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isSelected,
            enter = expandVertically() + fadeIn(JyotishMotion.effects()),
            exit = shrinkVertically() + fadeOut(JyotishMotion.fastEffects())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = JyotishTokens.SpaceSM, end = JyotishTokens.SpaceSM, bottom = JyotishTokens.SpaceSM),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ProfileAction(
                    icon = Icons.Default.Edit,
                    label = stringResource(StringKey.BTN_EDIT),
                    tint = ProfileHeroInk,
                    shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                )
                ProfileAction(
                    icon = Icons.Default.Delete,
                    label = stringResource(StringKey.BTN_DELETE),
                    tint = ProfileHeroInk,
                    shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                    onClick = onDelete,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** The initials tile: a tonal squircle that rounds toward a circle when chosen. */
@Composable
private fun ProfileTile(name: String, selected: Boolean, tone: Color) {
    val radius by animateDpAsState(
        targetValue = if (selected) 24.dp else 16.dp,
        animationSpec = JyotishMotion.short(),
        label = "profile_tile_radius"
    )
    val background by animateColorAsState(
        targetValue = if (selected) ProfileHeroInk else tone.copy(alpha = 0.22f),
        animationSpec = SpringSpec,
        label = "profile_tile_bg"
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) ProfileHero else tone,
        animationSpec = SpringSpec,
        label = "profile_tile_fg"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(radius))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = remember(name) { extractInitials(name) },
            style = JyotishTypeScale.BadgeLabel.copy(fontSize = 17.sp),
            color = foreground
        )
    }
}

@Composable
private fun ProfileAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .background(tint.copy(alpha = 0.16f))
            .clickable(onClick = onClick, role = Role.Button),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(JyotishTokens.IconRow)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = JyotishTypeScale.BodyCompact, color = tint, maxLines = 1)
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

    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = JyotishTokens.PillCornerRadius,
        pressed = JyotishTokens.ElementCornerRadius
    )

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = JyotishTokens.SpaceSM)
            .semantics { contentDescription = addNewChartDesc },
        shape = shape,
        color = AppTheme.AccentPrimary,
        interactionSource = interactionSource
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(JyotishTokens.PrimaryButtonHeight),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = AppTheme.ButtonText,
                modifier = Modifier.size(JyotishTokens.IconCard)
            )
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            Text(
                text = addNewChartDesc,
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.ButtonText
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

