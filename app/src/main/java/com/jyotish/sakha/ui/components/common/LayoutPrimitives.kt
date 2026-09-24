package com.jyotish.sakha.ui.components.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.emphasized

/**
 * Layout primitives that make cramped rows behave.
 *
 * The recurring defect these replace: a `Row` with `SpaceBetween`, a title block
 * on the left and a short status chip on the right, neither carrying a weight.
 * Compose then splits the shortfall between them, so a one-word chip like
 * "MODERATE" breaks across two lines while the title still has room. The rule
 * is always the same — the elastic side takes the weight, the chip keeps its
 * intrinsic width — and these wrappers encode it so call sites cannot get it
 * wrong.
 */

/**
 * A status/severity chip. Sized to its own content and never wrapped, so it is
 * safe to place opposite text of any length.
 *
 * [color] is used twice — as the label and, at wash strength, as the fill.
 * Keeping the fill that faint is what lets the label stay at full saturation
 * and still read; a 20% tint behind a 100% label is where chips go muddy.
 *
 * Fully round, matching [JyotishStatusPill]. The two are the same object
 * reached from two layers of the kit, and until now they disagreed by 12dp of
 * corner — visible whenever a screen used both, which several did.
 */
@Composable
fun StatusChip(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = JyotishTokens.SpaceSM - 2.dp,
    verticalPadding: Dp = 5.dp
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(JyotishTokens.PillCornerRadius)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            style = JyotishTypeScale.ChipLabel.emphasized(),
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * A card header: elastic content on the left, a fixed-size accessory on the right.
 *
 * [leading] is measured against whatever the accessory leaves behind, so clamp
 * its text with `maxLines` and it will ellipsize instead of pushing the
 * accessory around.
 */
@Composable
fun HeaderRow(
    modifier: Modifier = Modifier,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    spacing: Dp = JyotishTokens.SpaceSM,
    trailing: (@Composable () -> Unit)? = null,
    leading: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = verticalAlignment
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = verticalAlignment,
            horizontalArrangement = Arrangement.spacedBy(spacing),
            content = leading
        )
        if (trailing != null) {
            Row(
                modifier = Modifier.padding(start = spacing),
                verticalAlignment = verticalAlignment
            ) {
                trailing()
            }
        }
    }
}

/**
 * A label on the left and its value on the right. The label yields first, since
 * the value is usually the shorter and less compressible of the two.
 */
@Composable
fun LabelValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelColor: Color = AppTheme.TextMuted,
    valueColor: Color = AppTheme.TextPrimary,
    maxLabelLines: Int = 2
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f, fill = false),
            style = JyotishTypeScale.DataLabel,
            color = labelColor,
            maxLines = maxLabelLines,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            modifier = Modifier.padding(start = JyotishTokens.SpaceSM),
            style = JyotishTypeScale.DataValue,
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * A group of chips that wraps between chips rather than inside them. Use this
 * instead of a plain `Row` whenever the number of chips is data-driven.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipFlowRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = JyotishTokens.SpaceXS,
    verticalSpacing: Dp = JyotishTokens.SpaceXS,
    content: @Composable FlowRowScopeShim.() -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing)
    ) {
        FlowRowScopeShim.content()
    }
}

/**
 * Keeps [ChipFlowRow]'s content lambda free of the experimental FlowRow scope,
 * so call sites do not each need their own opt-in.
 */
object FlowRowScopeShim
