package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.displayCaps

// ============================================================================
// CARDS
//
// Every card in the app is the same object: paper, a hairline, a 16dp corner,
// no shadow. What varies is what sits inside it. These are the recurring
// arrangements — a header that opens, a labelled value, a metric with its bar
// — so a screen composes them instead of re-laying them out by hand.
// ============================================================================

/**
 * The plain card. A thin wrapper over [JyotishCard] that adds a press
 * response when it is clickable.
 *
 * [elevation] is accepted and ignored: the system has no shadows. It stays in
 * the signature so the dozens of existing call sites keep compiling.
 */
@Composable
fun ModernCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = AppTheme.CardBackground,
    accentColor: Color? = null,
    @Suppress("UNUSED_PARAMETER") elevation: Dp = 0.dp,
    cornerRadius: Dp = JyotishTokens.CardCornerRadius,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    JyotishCard(
        modifier = modifier,
        backgroundColor = backgroundColor,
        borderColor = AppTheme.BorderColor,
        onClick = onClick,
        content = { content() }
    )
}

/**
 * A card whose body opens and closes.
 *
 * The header is the whole hit target — there is no separate chevron button —
 * and the chevron only reports the state.
 */
@Composable
fun ExpandableCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = AppTheme.AccentPrimary,
    isExpandedInitially: Boolean = false,
    modifier: Modifier = Modifier,
    headerContent: @Composable (() -> Unit)? = null,
    expandedContent: @Composable () -> Unit
) {
    var isExpanded by remember { mutableStateOf(isExpandedInitially) }
    val rotation by rememberChevronRotation(isExpanded)

    ModernCard(
        modifier = modifier,
        accentColor = iconTint,
        onClick = { isExpanded = !isExpanded }
    ) {
        Column(
            modifier = Modifier.animateContentSize(animationSpec = JyotishMotion.sizeSpec)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                                .background(AppTheme.ChipBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = AppTheme.TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = JyotishTypeScale.CardTitle,
                            color = AppTheme.TextPrimary
                        )
                        if (subtitle != null) {
                            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                headerContent?.invoke()

                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))

                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) {
                        stringResource(StringKeyMatch.MISC_COLLAPSE)
                    } else {
                        stringResource(StringKeyMatch.MISC_EXPAND)
                    },
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = JyotishMotion.expandIn(),
                exit = JyotishMotion.collapseOut()
            ) {
                Column(modifier = Modifier.padding(top = JyotishTokens.SpaceMD)) {
                    JyotishHairline(modifier = Modifier.padding(bottom = JyotishTokens.SpaceMD))
                    expandedContent()
                }
            }
        }
    }
}

/** A labelled value with its icon: the smallest complete card in the app. */
@Composable
fun InfoCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: Color = AppTheme.AccentPrimary,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    JyotishCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                    .background(AppTheme.ChipBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppTheme.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = AppTheme.TextMuted
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                Text(
                    text = value,
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.TextPrimary
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = AppTheme.TextMuted
                    )
                }
            }
        }
    }
}

/**
 * A metric and the bar that reads it. The bar animates to its value, so a
 * recalculated chart shows the number *moving* rather than jumping.
 */
@Composable
fun ProgressCard(
    title: String,
    value: String,
    progress: Float,
    progressColor: Color = AppTheme.AccentPrimary,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null
) {
    val animated by rememberAnimatedFraction(progress)

    JyotishCard(modifier = modifier) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = progressColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.TextMuted
                    )
                }
                Text(
                    text = value,
                    style = JyotishTypeScale.DataValue,
                    color = progressColor
                )
            }

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))

            JyotishMeter(fraction = animated, color = progressColor)

            if (subtitle != null) {
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

/** A single number, centred, with its label under it. For grids of metrics. */
@Composable
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppTheme.TextPrimary,
    icon: ImageVector? = null,
    iconTint: Color = AppTheme.AccentPrimary
) {
    JyotishCard(
        modifier = modifier,
        backgroundColor = AppTheme.CardBackgroundElevated
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor
            )
            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = AppTheme.TextMuted
            )
        }
    }
}

/**
 * A card that has been singled out — today's yoga, the strongest graha.
 *
 * The distinction is a tinted wash behind the whole card, not a coloured
 * border or a shadow. Text stays at full contrast on top of it.
 */
@Composable
fun HighlightCard(
    title: String,
    subtitle: String,
    primaryColor: Color,
    @Suppress("UNUSED_PARAMETER") secondaryColor: Color = primaryColor,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(JyotishTokens.CardCornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clip(shape).pressableCard(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = primaryColor.copy(alpha = 0.08f),
        border = BorderStroke(JyotishTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(JyotishTokens.CardPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                        .background(primaryColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AppTheme.TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = JyotishTypeScale.CardTitle,
                    color = AppTheme.TextPrimary
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.TextMuted
                )
            }

            trailingContent?.invoke()
        }
    }
}

/**
 * A heading over a run of cards, with an optional text link on the right.
 *
 * The link is caps-and-chevron rather than a button: it leads somewhere, it
 * does not commit anything. Nepali is left in its own case — Devanagari has
 * none, and forcing it only breaks the shaping.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val language = LocalLanguage.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = JyotishTypeScale.CardTitle,
                color = AppTheme.TextPrimary
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.TextMuted
                )
            }
        }

        if (actionText != null && onActionClick != null) {
            val label = displayCaps(actionText)
            Text(
                text = "$label  ›",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(JyotishTokens.ChipCornerRadius))
                    .pressableCard(onClick = onActionClick)
                    .padding(horizontal = JyotishTokens.SpaceXS, vertical = JyotishTokens.SpaceXXS)
            )
        }
    }
}
