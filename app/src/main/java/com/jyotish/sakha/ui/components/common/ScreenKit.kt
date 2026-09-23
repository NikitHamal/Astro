package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily

/**
 * Screen kit — the layout vocabulary the redesigned detail screens are built from.
 *
 * Every piece here exists to remove one of the three failure modes the old
 * screens shared:
 *
 *  1. **Awkward wrapping.** A title and a status badge used to share one row,
 *     so the badge was squeezed down to the width of its longest syllable and
 *     "Moderate" broke across two lines. Here a status never competes with a
 *     title for horizontal space: it sits on its own baseline below the title
 *     as a dot plus a word, which cannot be squeezed.
 *  2. **Cut-off text.** Prose is never clamped. Only single-token values
 *     (a planet name, a degree) get maxLines, and they get enough lines to
 *     survive Nepali, which runs roughly 1.3x longer than English.
 *  3. **Missing gaps.** Spacing comes from one scale (4 / 8 / 12 / 16 / 20 / 24)
 *     applied by these containers, not ad-hoc Spacers at each call site.
 */
object ScreenSpacing {
    val ScreenHorizontal = 16.dp
    val ScreenTop = 12.dp
    val ScreenBottom = 40.dp
    val SectionGap = 24.dp
    val CardGap = 12.dp
    val CardPadding = 18.dp
    val RowGap = 12.dp
    val TightGap = 8.dp
    val HairGap = 4.dp
}

/** Standard content padding for a detail screen's LazyColumn. */
fun screenContentPadding(
    top: Dp = ScreenSpacing.ScreenTop,
    bottom: Dp = ScreenSpacing.ScreenBottom
) = PaddingValues(
    start = ScreenSpacing.ScreenHorizontal,
    end = ScreenSpacing.ScreenHorizontal,
    top = top,
    bottom = bottom
)

/**
 * Section label: an uppercase eyebrow with an optional count and a hairline
 * that runs to the edge. Replaces the old icon + serif-title row, which set
 * a 20dp icon against an 18sp serif and left the two optically unaligned.
 */
@Composable
fun SectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    accent: Color = AppTheme.TextMuted
) {
    val language = LocalLanguage.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = ScreenSpacing.TightGap, bottom = ScreenSpacing.HairGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (language == Language.NEPALI) title else title.uppercase(),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (language == Language.NEPALI) NeoVedicFontSizes.S13 else NeoVedicFontSizes.S12,
            lineHeight = NeoVedicFontSizes.S18,
            letterSpacing = if (language == Language.NEPALI) 0.sp else 1.6.sp,
            color = AppTheme.TextSecondary,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (count != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = count.toString(),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S12,
                color = AppTheme.TextMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        // The title keeps the lion's share of the row: a long Nepali heading
        // shortens the rule instead of wrapping onto a second line.
        HorizontalDivider(
            modifier = Modifier.weight(0.3f),
            thickness = NeoVedicTokens.HairlineWidth,
            color = AppTheme.DividerColor
        )
    }
}

/** The single card shell every redesigned screen uses. */
@Composable
fun KitCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    background: Color = AppTheme.CardBackground,
    border: Color = AppTheme.BorderColor,
    padding: Dp = ScreenSpacing.CardPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = background,
        border = BorderStroke(NeoVedicTokens.HairlineWidth, border),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap),
            content = content
        )
    }
}

/**
 * Card header. The badge, the title block and the status are stacked, never
 * squeezed: the title column owns the full width minus the badge, and the
 * status line below it is free to run as wide as it likes.
 */
@Composable
fun KitCardHeader(
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    badge: (@Composable () -> Unit)? = null,
    status: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        if (badge != null) {
            badge()
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S20,
                lineHeight = NeoVedicFontSizes.S26,
                color = AppTheme.TextPrimary
            )
            if (meta != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = meta,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S18,
                    color = AppTheme.TextMuted
                )
            }
            if (status != null) {
                Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
                status()
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

/**
 * A status as a dot and a word on its own baseline. Because nothing shares its
 * row it is measured at its intrinsic width and always sets on one line — this
 * is the direct replacement for the chip that wrapped "Moderate".
 */
@Composable
fun StatusLine(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            letterSpacing = 0.3.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (detail != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = detail,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Round glyph badge — planet initials, a house number, a rank. */
@Composable
fun KitBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S15,
            letterSpacing = 0.sp,
            color = color,
            maxLines = 1
        )
    }
}

/** Icon badge variant of [KitBadge]. */
@Composable
fun KitIconBadge(
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(size * 0.45f)
        )
    }
}

/**
 * Bulleted prose. The marker is a fixed-width column so every line of body
 * text starts at the same x, and the text itself takes the remaining width
 * with no line clamp.
 */
@Composable
fun KitBullet(
    text: String,
    modifier: Modifier = Modifier,
    marker: String = "•",
    markerColor: Color = AppTheme.TextMuted,
    textColor: Color = AppTheme.TextSecondary,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier.width(18.dp),
            contentAlignment = Alignment.TopStart
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = markerColor,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .size(14.dp)
                )
            } else {
                Text(
                    text = marker,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = markerColor
                )
            }
        }
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S22,
            color = textColor,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Small caps label used above a block of bullets or a value. */
@Composable
fun KitFieldLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextMuted
) {
    val language = LocalLanguage.current
    Text(
        text = if (language == Language.NEPALI) text else text.uppercase(),
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = if (language == Language.NEPALI) NeoVedicFontSizes.S12 else NeoVedicFontSizes.S11,
        lineHeight = NeoVedicFontSizes.S16,
        letterSpacing = if (language == Language.NEPALI) 0.sp else 1.2.sp,
        color = color,
        modifier = modifier
    )
}

/** Body paragraph at the screen's reading size. Never clamped. */
@Composable
fun KitBody(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextSecondary
) {
    Text(
        text = text,
        fontFamily = SpaceGroteskFamily,
        fontSize = NeoVedicFontSizes.S14,
        lineHeight = NeoVedicFontSizes.S22,
        color = color,
        modifier = modifier
    )
}

/**
 * Label on the left, value on the right. The label is allowed to wrap onto a
 * second line and the value keeps its intrinsic width, so neither is ever
 * chopped; when both are long the value drops its own ellipsis rather than
 * crushing the label.
 */
@Composable
fun KitDataRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppTheme.TextPrimary
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = AppTheme.TextMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = valueColor,
            modifier = Modifier.weight(1.2f, fill = false),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

/** Framed note: an icon in its own column, text taking the rest. */
@Composable
fun KitNote(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: Color = AppTheme.TextMuted
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tone.copy(alpha = 0.06f),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, tone.copy(alpha = 0.22f)),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = text,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S21,
                color = AppTheme.TextSecondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Horizontal meter. Used where a number alone reads as noise. */
@Composable
fun KitMeter(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    val safe = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = safe,
        animationSpec = tween(durationMillis = 420),
        label = "kit-meter"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(AppTheme.DividerColor.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(color)
        )
    }
}

/** Divider used inside a card to separate the summary from expanded detail. */
@Composable
fun KitInnerDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = NeoVedicTokens.HairlineWidth,
        color = AppTheme.DividerColor
    )
}

/** Expand/collapse wrapper with the gap already built in. */
@Composable
fun KitExpandable(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    AnimatedVisibility(
        visible = expanded,
        modifier = modifier,
        enter = fadeIn(tween(160)) + expandVertically(tween(220)),
        exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap),
            content = content
        )
    }
}

/**
 * Title-cases a SCREAMING_CASE enum name so severities and categories read as
 * words instead of shouting. Nepali strings pass through untouched.
 */
fun enumLabel(raw: String): String =
    raw.split('_')
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            if (word.any { it.code > 127 }) word
            else word.lowercase().replaceFirstChar { it.uppercase() }
        }
