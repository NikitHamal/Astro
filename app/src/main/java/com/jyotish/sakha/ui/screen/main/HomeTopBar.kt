package com.jyotish.sakha.ui.screen.main

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.data.repository.SavedChart
import com.jyotish.sakha.ui.components.JyotishSakhaLogo
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale

private val BarControlHeight = 44.dp
private val OuterRadius = BarControlHeight / 2
private val InnerRadius = 8.dp

/**
 * The top bar: the mark on the left, then the profile switcher and the
 * assistant as one connected pair on the right.
 *
 * The pair is a Material 3 Expressive connected group: the outer ends are
 * fully round, the ends that meet are tight, and each control tightens a
 * little more while it is held. No rule underneath, no shadow; the bar is
 * only layout.
 */
@Composable
fun JyotishTopBar(
    currentChart: SavedChart?,
    onProfileClick: () -> Unit,
    onAiClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.ScreenBackground)
            .statusBarsPadding()
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceXXS
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        JyotishSakhaLogo(size = 34.dp, tint = AppTheme.TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            ProfilePill(currentChart = currentChart, onClick = onProfileClick)
            AssistantButton(onClick = onAiClick)
        }
    }
}

/** Corners for one end of a connected pair; [outerStart] picks which end is the round one. */
@Composable
private fun rememberConnectedShape(
    source: MutableInteractionSource,
    outerStart: Boolean
): Shape {
    val pressed by source.collectIsPressedAsState()
    val outer by animateDpAsState(
        targetValue = if (pressed) JyotishTokens.ElementCornerRadius else OuterRadius,
        animationSpec = JyotishMotion.short(),
        label = "connected-outer"
    )
    val inner by animateDpAsState(
        targetValue = if (pressed) 6.dp else InnerRadius,
        animationSpec = JyotishMotion.short(),
        label = "connected-inner"
    )
    val start: Dp = if (outerStart) outer else inner
    val end: Dp = if (outerStart) inner else outer
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

@Composable
private fun ProfilePill(
    currentChart: SavedChart?,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val shape = rememberConnectedShape(source, outerStart = true)
    val description = currentChart?.let {
        String.format(stringResource(StringKey.PROFILE_CURRENT_A11Y), it.name)
    } ?: stringResource(StringKey.PROFILE_NO_SELECTED_A11Y)

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = Modifier
            .height(BarControlHeight)
            .semantics { contentDescription = description },
        shape = shape,
        color = AppTheme.ChipBackground,
        interactionSource = source
    ) {
        Row(
            modifier = Modifier.padding(start = 5.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(AppTheme.TextPrimary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialsOf(currentChart?.name),
                    style = JyotishTypeScale.TopBarName,
                    color = AppTheme.ScreenBackground,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = currentChart?.name ?: stringResource(StringKey.PROFILE_SELECT),
                style = JyotishTypeScale.TopBarName,
                color = AppTheme.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 112.dp)
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = AppTheme.TextPrimary,
                modifier = Modifier.size(JyotishTokens.IconRow + 2.dp)
            )
        }
    }
}

@Composable
private fun AssistantButton(onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val shape = rememberConnectedShape(source, outerStart = false)
    Surface(
        onClick = onClick,
        modifier = Modifier.size(width = 48.dp, height = BarControlHeight),
        shape = shape,
        color = AppTheme.TextPrimary,
        interactionSource = source
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = StringResources.get(StringKey.TAB_INSIGHTS, LocalLanguage.current),
                tint = AppTheme.ScreenBackground,
                modifier = Modifier.size(JyotishTokens.IconCard + 2.dp)
            )
        }
    }
}

private fun initialsOf(name: String?): String {
    val letters = name.orEmpty()
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull { c -> c.isLetter() }?.uppercaseChar() }
    return if (letters.isEmpty()) "?" else letters.joinToString("")
}
