package com.jyotish.sakha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.components.common.JyotishCard
import com.jyotish.sakha.ui.theme.displayCaps

/**
 * Common reusable UI components used across multiple screens.
 * These components help maintain consistency and reduce code duplication.
 */

/**
 * Standard section header used throughout the app
 *
 * @param title The section title
 * @param modifier Optional modifier
 * @param icon Optional icon to display before title
 * @param action Optional action button/text
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = JyotishTokens.SectionHorizontalPadding,
                vertical = JyotishTokens.SpaceXS
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = AppTheme.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        action?.invoke()
    }
}

/**
 * Standard information card used to display key-value pairs
 *
 * @param items List of label-value pairs to display
 * @param modifier Optional modifier
 */
@Composable
fun InfoCard(
    items: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    backgroundColor: Color = AppTheme.CardBackground
) {
    JyotishCard(
        modifier = modifier,
        backgroundColor = backgroundColor
    ) {
        Column {
            items.forEachIndexed { index, (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = JyotishTokens.SpaceXS),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayCaps(label),
                        style = MaterialTheme.typography.labelMedium,
                        color = AppTheme.TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(color = AppTheme.DividerColor, thickness = JyotishTokens.HairlineWidth)
                }
            }
        }
    }
}

/**
 * Standard loading state composable
 *
 * @param message Optional loading message
 */
@Composable
fun LoadingState(
    message: String = stringResource(StringKeyMatch.MISC_LOADING),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.ScreenPadding)
        ) {
            CircularProgressIndicator(
                color = AppTheme.AccentPrimary,
                strokeWidth = 2.dp
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextMuted
            )
        }
    }
}

/**
 * Standard empty state composable
 *
 * @param icon The icon to display
 * @param title The title text
 * @param message Optional message text
 * @param action Optional action button
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String? = null,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
            .padding(JyotishTokens.SectionSpacing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.ScreenPadding)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.TextMuted
                )
            }
            action?.invoke()
        }
    }
}

/**
 * Standard chip/tag component
 *
 * @param text The chip text
 * @param backgroundColor The background color
 * @param textColor The text color
 * @param modifier Optional modifier
 */
@Composable
fun Chip(
    text: String,
    backgroundColor: Color = AppTheme.ChipBackground,
    textColor: Color = AppTheme.TextPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius),
        color = backgroundColor,
        border = BorderStroke(
            width = JyotishTokens.HairlineWidth,
            color = AppTheme.BorderColor
        )
    ) {
        Text(
            text = displayCaps(text),
            modifier = Modifier.padding(
                horizontal = JyotishTokens.SpaceXS,
                vertical = JyotishTokens.SpaceXXS
            ),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Standard rating bar component
 *
 * @param rating The rating value (0.0 to 5.0)
 * @param maxRating Maximum rating value (default 5.0)
 * @param modifier Optional modifier
 */
@Composable
fun RatingBar(
    rating: Float,
    maxRating: Float = 5.0f,
    modifier: Modifier = Modifier,
    backgroundColor: Color = AppTheme.CardBackground,
    fillColor: Color = AppTheme.AccentPrimary
) {
    val progress = (rating / maxRating).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
            .background(backgroundColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                .background(fillColor)
        )
    }
}

/**
 * Standard info button that shows help/information
 *
 * @param onClick Callback when button is pressed
 */
@Composable
fun InfoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.TextMuted
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = stringResource(StringKeyUICommon.INFO),
            tint = tint
        )
    }
}

