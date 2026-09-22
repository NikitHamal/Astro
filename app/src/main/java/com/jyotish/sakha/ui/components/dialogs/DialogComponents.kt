package com.jyotish.sakha.ui.components.dialogs

import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.components.common.NeoVedicCard
import com.jyotish.sakha.ui.theme.NeoVedicTokens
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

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
    NeoVedicCard(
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
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    fontWeight = FontWeight.SemiBold,
                    color = DialogColors.TextPrimary,
                    fontFamily = CinzelDecorativeFamily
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
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
            color = DialogColors.TextMuted,
            fontFamily = SpaceGroteskFamily
        )
        Text(
            text = value,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            fontFamily = SpaceGroteskFamily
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
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
            color = DialogColors.TextSecondary,
            fontFamily = SpaceGroteskFamily
        )
        Surface(
            shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius),
            color = color.copy(alpha = 0.15f)
        ) {
            Text(
                text = value,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                fontWeight = FontWeight.SemiBold,
                color = color,
                modifier = Modifier.padding(
                    horizontal = NeoVedicTokens.SpaceSM,
                    vertical = NeoVedicTokens.SpaceXXS
                ),
                fontFamily = SpaceGroteskFamily,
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
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
            color = DialogColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { (value / maxValue).coerceIn(0.0, 1.0).toFloat() },
                modifier = Modifier
                    .width(60.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)),
                color = DialogColors.AccentTeal,
                trackColor = DialogColors.DividerColor
            )
            Spacer(modifier = Modifier.width(NeoVedicTokens.SpaceXS))
            Text(
                text = String.format("%.1f", value),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                fontWeight = FontWeight.Medium,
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
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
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
        modifier = Modifier.padding(vertical = NeoVedicTokens.SpaceXS)
    )
}
