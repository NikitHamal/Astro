package com.jyotish.sakha.ui.screen.chartdetail.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.screen.chartdetail.ChartDetailColors
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.components.common.KitCard

/**
 * Info row displaying a label-value pair.
 */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = ChartDetailColors.TextPrimary
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = JyotishTokens.SpaceXXS),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = label,
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextMuted
        )
        Text(
            text = value,
            style = JyotishTypeScale.Meta,
            color = valueColor
        )
    }
}

/**
 * Status badge showing a count with label.
 */
@Composable
fun StatusBadge(
    count: Int,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(JyotishTokens.ListItemMinHeight)
                .background(color.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                style = JyotishTypeScale.SectionTitle,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextMuted
        )
    }
}

/**
 * Summary badge displaying a value with a label below.
 */
@Composable
fun SummaryBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Text(
            text = value,
            style = JyotishTypeScale.SectionTitle,
            color = color
        )
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextMuted
        )
    }
}

/**
 * Condition chip for displaying planet conditions.
 */
@Composable
fun ConditionChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(JyotishTokens.ThinBorderWidth, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = color,
            modifier = Modifier.padding(
                horizontal = JyotishTokens.SpaceXS,
                vertical = JyotishTokens.SpaceXXS
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Legend chip for charts.
 */
@Composable
fun LegendChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(JyotishTokens.SpaceXS)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXXS))
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextMuted
        )
    }
}

/**
 * Expandable section card with header and animated content.
 */
@Composable
fun ExpandableSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color = ChartDetailColors.AccentGold,
    initiallyExpanded: Boolean = false,
    hint: String? = null,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "rotation"
    )

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        border = ChartDetailColors.DividerColor,
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(JyotishTokens.ScreenPadding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                    Text(
                        text = title,
                        style = JyotishTypeScale.RowTitle,
                        color = ChartDetailColors.TextPrimary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    hint?.let {
                        Text(
                            text = it,
                            style = JyotishTypeScale.Meta,
                            color = ChartDetailColors.TextMuted
                        )
                        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                    }
                    Icon(
                        Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = ChartDetailColors.TextMuted,
                        modifier = Modifier.rotate(rotation)
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = expanded,
                enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = JyotishTokens.SpaceSM)) {
                    content()
                }
            }
        }
    }
}

/**
 * Section card with icon and title.
 */
@Composable
fun SectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color = ChartDetailColors.AccentGold,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    KitCard(
        modifier = modifier.fillMaxWidth(),
        border = ChartDetailColors.DividerColor,
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(JyotishTokens.ScreenPadding)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = JyotishTokens.SpaceSM)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
                Column {
                    Text(
                        text = title,
                        style = JyotishTypeScale.SectionTitle,
                        color = ChartDetailColors.TextPrimary
                    )
                    subtitle?.let {
                        Text(
                            text = it,
                            style = JyotishTypeScale.Meta,
                            color = ChartDetailColors.TextMuted
                        )
                    }
                }
            }
            content()
        }
    }
}

/**
 * Progress indicator with label.
 */
@Composable
fun LabeledProgressIndicator(
    progress: Float,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    Column(modifier = modifier) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(height / 2)),
            color = color,
            trackColor = ChartDetailColors.DividerColor
        )
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextMuted
        )
    }
}

/**
 * Strength progress row with label, bar, and value.
 */
@Composable
fun StrengthProgressRow(
    label: String,
    value: Double,
    maxValue: Double,
    modifier: Modifier = Modifier,
    color: Color = ChartDetailColors.AccentTeal
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { (value / maxValue).coerceIn(0.0, 1.0).toFloat() },
                modifier = Modifier
                    .width(60.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)),
                color = color,
                trackColor = ChartDetailColors.DividerColor
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = String.format("%.1f", value),
                style = JyotishTypeScale.Meta,
                color = ChartDetailColors.TextPrimary,
                modifier = Modifier.width(40.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

/**
 * Styled divider with padding.
 */
@Composable
fun StyledDivider(
    modifier: Modifier = Modifier,
    verticalPadding: Dp = JyotishTokens.SpaceXS
) {
    HorizontalDivider(
        color = ChartDetailColors.DividerColor,
        modifier = modifier.padding(vertical = verticalPadding)
    )
}



