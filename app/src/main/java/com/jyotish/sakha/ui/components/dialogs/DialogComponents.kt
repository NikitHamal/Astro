package com.jyotish.sakha.ui.components.dialogs

import com.jyotish.sakha.ui.components.common.JyotishCard
import com.jyotish.sakha.ui.theme.JyotishTokens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.theme.JyotishTypeScale

/**
 * Reusable dialog card with icon and title.
 */
@Composable
fun DialogCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    JyotishCard(
        modifier = modifier
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = DialogColors.AccentGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = JyotishTypeScale.RowTitle,
                    color = DialogColors.TextPrimary
                )
            }
            content()
        }
    }
}

/**
 * Detail row displaying a label-value pair.
 */
@Composable
fun DetailRow(
    label: String,
    value: String,
    valueColor: Color = DialogColors.TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = label,
            style = JyotishTypeScale.Meta,
            color = DialogColors.TextMuted
        )
        Text(
            text = value,
            style = JyotishTypeScale.Meta,
            color = valueColor
        )
    }
}

/**
 * Status chip for displaying conditions.
 */
@Composable
fun StatusChip(
    label: String,
    value: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = label,
            style = JyotishTypeScale.Meta,
            color = DialogColors.TextSecondary
        )
        Surface(
            shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius),
            color = color.copy(alpha = 0.15f)
        ) {
            Text(
                text = value,
                style = JyotishTypeScale.StatusLabel,
                color = color,
                modifier = Modifier.padding(
                    horizontal = JyotishTokens.SpaceSM,
                    vertical = JyotishTokens.SpaceXXS
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Strength progress row with label, bar, and value.
 */
@Composable
fun StrengthRow(
    label: String,
    value: Double,
    maxValue: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = DialogColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { (value / maxValue).coerceIn(0.0, 1.0).toFloat() },
                modifier = Modifier
                    .width(60.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius)),
                color = DialogColors.AccentTeal,
                trackColor = DialogColors.DividerColor
            )
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            Text(
                text = String.format("%.1f", value),
                style = JyotishTypeScale.Meta,
                color = DialogColors.TextPrimary,
                modifier = Modifier.width(40.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

/**
 * Summary badge for statistics display.
 */
@Composable
fun SummaryBadge(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = JyotishTypeScale.SectionTitle,
            color = color
        )
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = DialogColors.TextMuted
        )
    }
}

/**
 * Styled divider for dialog sections.
 */
@Composable
fun DialogDivider() {
    HorizontalDivider(
        color = DialogColors.DividerColor,
        modifier = Modifier.padding(vertical = JyotishTokens.SpaceXS)
    )
}
