package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.displayCaps

// ============================================================================
// JYOTISHSAKHA PRIMITIVES
//
// The shared vocabulary every screen is assembled from. These carry the design
// system; screens carry only content. Changing a primitive here is how the app
// gets restyled — sixty-one screens share the header alone.
// ============================================================================

/**
 * Screen header.
 *
 * A circular back affordance, an optional tracked eyebrow, and the title —
 * with a single hairline underneath instead of a bar. Nothing is boxed and
 * nothing casts a shadow: the rule is the only thing separating the header
 * from the content, which keeps a scrolled page feeling like one surface.
 */
@Composable
fun JyotishPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
    onAction: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    subtitleContent: @Composable (ColumnScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    horizontal = JyotishTokens.ScreenPadding,
                    vertical = JyotishTokens.TopBarVerticalPadding
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = JyotishTokens.SpaceSM),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    JyotishIconAction(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onBack,
                        contentDescription = "Back"
                    )
                    Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
                }
                Column {
                    // Eyebrow above the title, not beside it: a long Nepali
                    // section name then lengthens the column instead of
                    // stealing width from the title.
                    if (subtitleContent != null) {
                        subtitleContent()
                    } else if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = displayCaps(subtitle),
                            style = JyotishTypeScale.Eyebrow,
                            color = AppTheme.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = AppTheme.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (actionIcon != null && onAction != null) {
                JyotishIconAction(icon = actionIcon, onClick = onAction)
            }

            actions()
        }
        JyotishHairline()
    }
}

/** The app's one hairline. Every divider in the system routes through here. */
@Composable
fun JyotishHairline(
    modifier: Modifier = Modifier,
    color: Color = AppTheme.DividerColor
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(JyotishTokens.HairlineWidth)
            .background(color)
    )
}

/**
 * Circular icon affordance used in headers and toolbars. Round rather than
 * boxed, so it reads as a target instead of as a second piece of chrome.
 */
@Composable
fun JyotishIconAction(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = AppTheme.TextPrimary
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(JyotishTokens.TopBarIconSize)
            .clip(CircleShape)
            .background(AppTheme.ChipBackground)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * The app card: a flat surface, one hairline, one radius. No elevation, ever —
 * in light mode the white against the page grey is the separation, and in dark
 * mode the border does the work.
 */
@Composable
fun JyotishCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = AppTheme.CardBackground,
    borderColor: Color = AppTheme.BorderColor,
    onClick: (() -> Unit)? = null,
    padding: androidx.compose.ui.unit.Dp = JyotishTokens.CardPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressableCard(onClick = onClick) else Modifier),
        color = backgroundColor,
        shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
        border = BorderStroke(JyotishTokens.HairlineWidth, borderColor)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/**
 * Section header used between card groups: a tracked caps label and a rule
 * that runs to the edge. The rule takes the leftover width, so a long title
 * shortens the line rather than wrapping.
 */
@Composable
fun JyotishSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    val language = LocalLanguage.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = JyotishTokens.SpaceXS, bottom = JyotishTokens.SpaceXXS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayCaps(title),
            style = JyotishTypeScale.Eyebrow,
            color = AppTheme.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
        Box(modifier = Modifier.weight(1f)) { JyotishHairline() }
        if (!trailing.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = AppTheme.TextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
fun JyotishTimelineSectionHeader(
    title: String,
    trailingLabel: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.ScreenBackground)
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceSM
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = AppTheme.TextPrimary
        )
        if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.labelMedium,
                color = AppTheme.TextMuted
            )
        }
    }
}

/**
 * A status chip. Tinted fill, no border, sized to its own content — placing
 * one opposite text of any length is safe because it never wraps.
 */
@Composable
fun JyotishStatusPill(
    text: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius)
    ) {
        Text(
            text = displayCaps(text),
            modifier = Modifier.padding(
                horizontal = JyotishTokens.SpaceXS + 2.dp,
                vertical = 5.dp
            ),
            style = JyotishTypeScale.ChipLabel,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun JyotishStatRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppTheme.TextPrimary
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AppTheme.TextMuted
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor
        )
    }
}

@Composable
fun JyotishTimelineItem(
    timeLabel: String,
    glyphText: String,
    title: String,
    subtitle: String,
    severityColor: Color,
    isHighlighted: Boolean,
    showConnector: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = JyotishTokens.ScreenPadding),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = JyotishTokens.SpaceXS)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        if (isHighlighted) severityColor else AppTheme.ScreenBackground,
                        CircleShape
                    )
                    .border(JyotishTokens.HairlineWidth, severityColor, CircleShape)
            )
            if (showConnector) {
                Spacer(
                    modifier = Modifier
                        .height(JyotishTokens.TimelineConnectorHeight)
                        .width(JyotishTokens.HairlineWidth)
                        .background(AppTheme.DividerColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = JyotishTokens.SpaceXS),
            color = if (isHighlighted) severityColor.copy(alpha = 0.08f) else Color.Transparent,
            shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(JyotishTokens.SpaceSM),
                verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isHighlighted) severityColor else AppTheme.TextMuted
                    )
                    Text(
                        text = glyphText,
                        style = MaterialTheme.typography.titleSmall,
                        color = AppTheme.TextPrimary
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

/**
 * Empty state. The icon sits in a soft disc rather than floating loose, and
 * the whole group fades up on arrival so an empty screen still feels like it
 * finished loading rather than failed to.
 */
@Composable
fun JyotishEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        StaggeredReveal(index = 0) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM),
                modifier = Modifier.padding(horizontal = JyotishTokens.SpaceXXL)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AppTheme.TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppTheme.TextPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.TextMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                if (action != null) {
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                    action()
                }
            }
        }
    }
}

/** Date section header for ephemeris and transit lists. */
@Composable
fun JyotishEphemerisDateHeader(
    dateLabel: String,
    badgeText: String? = null,
    badgeColor: Color = AppTheme.AccentPrimary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.ScreenBackground)
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceSM
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = dateLabel,
            style = MaterialTheme.typography.titleLarge,
            color = AppTheme.TextPrimary
        )
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            JyotishStatusPill(
                text = badgeText,
                textColor = badgeColor,
                containerColor = badgeColor.copy(alpha = 0.12f)
            )
        }
    }
}

/** Transit row with planet/aspect glyphs, for ephemeris timelines. */
@Composable
fun JyotishEphemerisTransitItem(
    timeLabel: String,
    planetGlyph: String,
    aspectGlyph: String? = null,
    targetPlanetGlyph: String? = null,
    title: String,
    positionText: String,
    statusText: String? = null,
    statusColor: Color = AppTheme.AccentPrimary,
    isHighlighted: Boolean = false,
    showConnector: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressableCard(onClick = onClick) else Modifier)
            .background(
                if (isHighlighted) statusColor.copy(alpha = 0.06f) else Color.Transparent
            )
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceXS
            ),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = JyotishTokens.SpaceXS)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        if (isHighlighted) statusColor else AppTheme.DividerColor,
                        CircleShape
                    )
            )
            if (showConnector) {
                Spacer(
                    modifier = Modifier
                        .height(JyotishTokens.ListItemMinHeight)
                        .width(JyotishTokens.HairlineWidth)
                        .background(AppTheme.DividerColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = AppTheme.TextMuted
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = planetGlyph,
                        style = MaterialTheme.typography.titleMedium,
                        color = AppTheme.TextPrimary
                    )
                    if (!aspectGlyph.isNullOrBlank()) {
                        Text(
                            text = aspectGlyph,
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColor
                        )
                    }
                    if (!targetPlanetGlyph.isNullOrBlank()) {
                        Text(
                            text = targetPlanetGlyph,
                            style = MaterialTheme.typography.titleMedium,
                            color = AppTheme.TextPrimary
                        )
                    }
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = AppTheme.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = positionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.TextMuted
                )
                if (!statusText.isNullOrBlank()) {
                    JyotishStatusPill(
                        text = statusText,
                        textColor = statusColor,
                        containerColor = statusColor.copy(alpha = 0.12f)
                    )
                }
            }
        }
    }
}

/**
 * Labelled strength meter.
 *
 * The fill animates from zero on first composition, which is the point: the
 * bar is data, and watching it travel tells you how far it went. Colour comes
 * from [AppTheme.verdictColor] so "strong" is the same green on every screen.
 */
@Composable
fun JyotishStrengthIndicator(
    label: String,
    value: Float,
    maxValue: Float = 100f,
    valueText: String? = null,
    accentColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    val progress = if (maxValue <= 0f) 0f else (value / maxValue).coerceIn(0f, 1f)
    val verdict = AppTheme.verdictColor(progress)
    val displayColor = if (accentColor == Color.Unspecified) verdict else accentColor
    val animated by rememberAnimatedFraction(progress)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS + 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            Text(
                text = valueText ?: "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.titleSmall,
                color = displayColor
            )
        }
        JyotishMeter(fraction = animated, color = displayColor)
    }
}

/** The meter itself, separated so bare progress bars share one look. */
@Composable
fun JyotishMeter(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = JyotishTokens.MeterHeight
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(AppTheme.ChipBackground)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}

/** Planet card for strength and analysis screens. */
@Composable
fun JyotishPlanetCard(
    planetGlyph: String,
    planetName: String,
    primaryValue: String,
    primaryLabel: String,
    secondaryValue: String? = null,
    secondaryLabel: String? = null,
    accentColor: Color = AppTheme.AccentPrimary,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)? = null
) {
    JyotishCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
            ) {
                JyotishGlyphBadge(glyph = planetGlyph, color = accentColor)
                Column {
                    Text(
                        text = planetName,
                        style = MaterialTheme.typography.titleLarge,
                        color = AppTheme.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!secondaryLabel.isNullOrBlank() && !secondaryValue.isNullOrBlank()) {
                        Text(
                            text = "$secondaryLabel · $secondaryValue",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = primaryValue,
                    style = MaterialTheme.typography.headlineMedium,
                    color = accentColor
                )
                Text(
                    text = displayCaps(primaryLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = AppTheme.TextMuted
                )
            }
        }

        content?.invoke()
    }
}

/** Round glyph disc — a planet symbol, a house number, a rank. */
@Composable
fun JyotishGlyphBadge(
    glyph: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleLarge,
            color = color,
            maxLines = 1
        )
    }
}

/** Compact stat tile for overview strips. */
@Composable
fun JyotishSummaryStatCard(
    value: String,
    label: String,
    icon: ImageVector? = null,
    accentColor: Color = AppTheme.TextPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
        border = BorderStroke(JyotishTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier.padding(JyotishTokens.SpaceLG),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = displayCaps(label),
                style = MaterialTheme.typography.labelSmall,
                color = AppTheme.TextMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

/** A rule, optionally interrupted by a caps label. */
@Composable
fun JyotishSectionDivider(
    title: String? = null,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    if (title != null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = JyotishTokens.SpaceSM),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
        ) {
            Box(modifier = Modifier.weight(1f)) { JyotishHairline() }
            Text(
                text = displayCaps(title),
                style = MaterialTheme.typography.labelSmall,
                color = AppTheme.TextMuted
            )
            Box(modifier = Modifier.weight(1f)) { JyotishHairline() }
        }
    } else {
        JyotishHairline(modifier = modifier)
    }
}

/**
 * Text field. Flat filled well, hairline border, and a focus state that
 * animates the border to full ink rather than jumping — the only place in the
 * app a border changes colour.
 */
@Composable
fun JyotishTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    maxLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextMuted
            )
        },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.TextSubtle
                )
            }
        },
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingIcon = trailingIcon,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = AppTheme.TextPrimary),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AppTheme.AccentPrimary,
            unfocusedBorderColor = AppTheme.BorderColor,
            focusedContainerColor = AppTheme.InputBackground,
            unfocusedContainerColor = AppTheme.InputBackground,
            cursorColor = AppTheme.AccentPrimary,
            focusedLabelColor = AppTheme.TextPrimary,
            unfocusedLabelColor = AppTheme.TextMuted
        ),
        shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions
    )
}

/**
 * Primary action. A full-width pill in ink (paper in dark mode) — the same
 * button the onboarding flow ends every step with, so the first tap a user
 * learns is the one they keep using.
 */
@Composable
fun JyotishButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    containerColor: Color = AppTheme.ButtonBackground,
    contentColor: Color = AppTheme.ButtonText
) {
    val background by animateColorAsState(
        targetValue = if (enabled && !isLoading) containerColor else containerColor.copy(alpha = 0.3f),
        animationSpec = JyotishMotion.colorSpec,
        label = "button-bg"
    )
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(JyotishTokens.PrimaryButtonHeight),
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(JyotishTokens.PillCornerRadius),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = JyotishTokens.SpaceLG
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = background,
            contentColor = contentColor,
            disabledContainerColor = background,
            disabledContentColor = contentColor.copy(alpha = 0.6f)
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                }
                Text(text = text, style = JyotishTypeScale.Action)
            }
        }
    }
}

/**
 * Secondary action. Same geometry as [JyotishButton] with the fill removed, so
 * the two can sit side by side without the layout shifting between them.
 */
@Composable
fun JyotishOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(JyotishTokens.PrimaryButtonHeight)
            .pressableCard(enabled = enabled, onClick = onClick),
        color = Color.Transparent,
        shape = RoundedCornerShape(JyotishTokens.PillCornerRadius),
        border = BorderStroke(
            JyotishTokens.HairlineWidth,
            if (enabled) AppTheme.BorderColor else AppTheme.BorderColor.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppTheme.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            }
            Text(
                text = text,
                style = JyotishTypeScale.Action,
                color = if (enabled) AppTheme.TextPrimary else AppTheme.TextMuted
            )
        }
    }
}
