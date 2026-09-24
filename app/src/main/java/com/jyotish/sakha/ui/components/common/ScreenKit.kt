package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.caps
import com.jyotish.sakha.ui.theme.displayCaps

/**
 * Screen kit — the layout vocabulary every detail screen is built from.
 *
 * Every piece here exists to remove one of the three failure modes the screens
 * used to share:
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
 *
 * **Type comes from the scale, not from this file.** An earlier version set
 * every string here with an explicit family and size, which quietly put prose
 * in the structural face and made the detail screens the one corner of the app
 * the type scale did not reach. Each component below now names a role —
 * `Body`, `DataValue`, `Eyebrow` — and the scale decides what that looks like.
 */
object ScreenSpacing {
    // Aliases, not values. The kit predates JyotishTokens and a lot of screens
    // name these; pointing them at the tokens means a change to the grid still
    // reaches every one of those screens.
    val ScreenHorizontal = JyotishTokens.ScreenPadding
    val ScreenTop = JyotishTokens.SpaceSM
    val ScreenBottom = JyotishTokens.ScreenBottomInset
    val SectionGap = JyotishTokens.SpaceXXL
    val CardGap = JyotishTokens.CardSpacing
    val CardPadding = JyotishTokens.CardPadding
    val RowGap = JyotishTokens.SpaceSM
    val TightGap = JyotishTokens.SpaceXS
    val HairGap = JyotishTokens.SpaceXXS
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
 * Section label: a tracked eyebrow with an optional count.
 *
 * The count used to be a bare number and the row ended in a rule that ran to
 * the screen edge. Both are gone. The rule was the third horizontal line in
 * every viewport — card top, card bottom, section rule — and at that density a
 * line stops separating anything. The count is now a tonal pill, which reads
 * as a quantity at a glance instead of as a stray digit beside a word.
 */
@Composable
fun SectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    accent: Color = AppTheme.TextMuted
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = ScreenSpacing.TightGap, bottom = ScreenSpacing.HairGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KitMarker(color = accent)
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
        Text(
            text = displayCaps(title),
            style = JyotishTypeScale.Eyebrow.caps(),
            color = AppTheme.TextSecondary,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (count != null) {
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            Surface(
                color = AppTheme.ChipBackground,
                shape = RoundedCornerShape(JyotishTokens.PillCornerRadius)
            ) {
                Text(
                    text = count.toString(),
                    style = JyotishTypeScale.ChipLabel,
                    color = AppTheme.TextMuted,
                    modifier = Modifier.padding(horizontal = JyotishTokens.SpaceXS, vertical = 2.dp)
                )
            }
        }
    }
}

/** The single card shell every detail screen uses. */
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
            .then(if (onClick != null) Modifier.pressableCard(onClick = onClick) else Modifier),
        color = background,
        border = BorderStroke(JyotishTokens.HairlineWidth, border),
        shape = RoundedCornerShape(JyotishTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap),
            content = content
        )
    }
}

/**
 * A group of related rows sharing one container.
 *
 * Use this where a screen would otherwise stack four small cards that all say
 * the same kind of thing. One container with inset rules reads as a single
 * list; four cards read as four topics, and the reader has to work out that
 * they are not. The corner is a size larger than [KitCard]'s so the difference
 * is legible even when the group holds only two rows.
 */
@Composable
fun KitGroup(
    modifier: Modifier = Modifier,
    background: Color = AppTheme.CardBackground,
    border: Color = AppTheme.BorderColor,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = background,
        border = BorderStroke(JyotishTokens.HairlineWidth, border),
        shape = RoundedCornerShape(JyotishTokens.GroupCornerRadius)
    ) {
        Column(content = content)
    }
}

/**
 * One row of a [KitGroup]. Draws its own leading rule unless it is the first,
 * inset past the label column so the rule separates rows rather than boxing
 * them.
 */
@Composable
fun KitGroupRow(
    modifier: Modifier = Modifier,
    first: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!first) {
            HorizontalDivider(
                modifier = Modifier.padding(start = JyotishTokens.RowPadding),
                thickness = JyotishTokens.HairlineWidth,
                color = AppTheme.DividerColor
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.pressableCard(onClick = onClick) else Modifier)
                .padding(JyotishTokens.RowPadding),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap),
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
                style = JyotishTypeScale.CardTitle,
                color = AppTheme.TextPrimary
            )
            if (meta != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = meta,
                    style = JyotishTypeScale.DataLabel,
                    color = AppTheme.TextMuted
                )
            }
            if (status != null) {
                Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
                status()
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
            trailing()
        }
    }
}

/**
 * The marker that used to be a dot.
 *
 * A small filled circle in front of a word is a bullet no matter what it is
 * standing in for — a state, an intensity, a planet's colour — and a bullet
 * says "list item". The app carries structure in hairlines, so the marker is
 * a hairline too: a short rule in the colour that was doing the talking.
 */
@Composable
fun KitMarker(
    color: Color,
    modifier: Modifier = Modifier,
    length: Dp = 10.dp
) {
    Box(
        modifier = modifier
            .size(width = length, height = JyotishTokens.HairlineWidth * 2)
            .background(color)
    )
}

/**
 * A status as a rule and a word on its own baseline. Because nothing shares
 * its row it is measured at its intrinsic width and always sets on one line —
 * this is the direct replacement for the chip that wrapped "Moderate".
 *
 * The marker is a short rule, not a dot. A dot in front of a word is a bullet
 * however it is drawn, and a bullet says "list item" when this is saying
 * "state". The rule is the same hairline the cards and dividers are built
 * from, so the status reads as part of the structure rather than as an
 * ornament sitting next to it.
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
                .size(width = 10.dp, height = JyotishTokens.HairlineWidth * 2)
                .background(color)
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
        Text(
            text = label,
            style = JyotishTypeScale.StatusLabel,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (detail != null) {
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            Text(
                text = detail,
                style = JyotishTypeScale.DataLabel,
                color = AppTheme.TextMuted,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * The badge container shape.
 *
 * Not a circle. A circle is what every avatar in every app is, and a planet
 * glyph is not an avatar — it is a token in a table. The squircle at 36% of
 * the badge size reads as a *container* (Material 3 Expressive's word for it),
 * which is what distinguishes the badge from the round status dot two lines
 * below it.
 */
/**
 * The badge silhouette: a squircle whose corner tracks its size, so a 24dp
 * check and a 44dp planet glyph read as the same shape rather than as a
 * rounded square and a nearly-circle. Public because the formula was being
 * copied out by hand wherever a badge appeared outside the kit.
 */
fun badgeShape(size: Dp): Shape = RoundedCornerShape(size * 0.36f)

/** Round glyph badge — planet initials, a house number, a rank. */
@Composable
fun KitBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    emphasized: Boolean = false
) {
    Box(
        modifier = modifier
            .size(size)
            // The cookie is reserved for the one badge a screen leads with.
            // Used on every row it becomes wallpaper; used once it is a focal
            // point, which is the only reason to spend a shape on it.
            .clip(if (emphasized) MaterialShapes.Cookie12Sided.toShape() else badgeShape(size))
            .background(color.copy(alpha = if (emphasized) 0.16f else 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = JyotishTypeScale.BadgeLabel,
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
    size: Dp = 44.dp,
    emphasized: Boolean = false
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(if (emphasized) MaterialShapes.Cookie12Sided.toShape() else badgeShape(size))
            .background(color.copy(alpha = if (emphasized) 0.16f else 0.10f)),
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
                    style = JyotishTypeScale.Body,
                    color = markerColor
                )
            }
        }
        Text(
            text = text,
            style = JyotishTypeScale.Body,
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
    Text(
        text = displayCaps(text),
        style = JyotishTypeScale.FieldLabel.caps(),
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
        style = JyotishTypeScale.Body,
        color = color,
        modifier = modifier
    )
}

/**
 * Label on the left, value on the right. The label is allowed to wrap onto a
 * second line and the value keeps its intrinsic width, so neither is ever
 * chopped; when both are long the value drops its own ellipsis rather than
 * crushing the label.
 *
 * The value sets in tabular figures — see [JyotishTypeScale.DataValue] — so a
 * column of degrees, percentages and durations lines up on the decimal instead
 * of jittering row to row.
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
        horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceLG)
    ) {
        Text(
            text = label,
            style = JyotishTypeScale.DataLabel,
            color = AppTheme.TextMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = JyotishTypeScale.DataValue,
            color = valueColor,
            modifier = Modifier.weight(1.2f, fill = false),
            textAlign = TextAlign.End
        )
    }
}

/**
 * Framed note: an icon in its own column, text taking the rest.
 *
 * Tonal rather than outlined. A note already sits inside a card, and a second
 * border inside a border is the thing that made the old detail screens look
 * boxed; the wash alone is enough to say "this is an aside".
 */
@Composable
fun KitNote(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: Color = AppTheme.TextMuted
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tone.copy(alpha = 0.08f),
        shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(JyotishTokens.SpaceLG),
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
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
            }
            Text(
                text = text,
                style = JyotishTypeScale.Body,
                color = AppTheme.TextSecondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Horizontal meter. Used where a number alone reads as noise.
 *
 * Drawn as Material 3 Expressive draws progress: the filled indicator and the
 * remaining track are two separate bars with a gap between them, and the track
 * ends in a stop dot. The gap is the whole point — a single two-tone bar makes
 * the eye hunt for the boundary, whereas a break in the line *is* the
 * boundary, readable at a glance and at any contrast.
 */
@Composable
fun KitMeter(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = JyotishTokens.MeterHeight
) {
    val safe = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = safe,
        animationSpec = JyotishMotion.data(),
        label = "kit-meter"
    )
    val trackColor = AppTheme.ChipBackground
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val stroke = size.height
        val radius = stroke / 2f
        val gap = stroke * 0.75f
        val y = size.height / 2f
        // Both bars are inset by the cap radius so the rounded ends land on
        // the component's bounds instead of overhanging them.
        val left = radius
        val right = size.width - radius
        val span = (right - left).coerceAtLeast(0f)
        val head = left + span * animated.coerceIn(0f, 1f)

        if (head > left) {
            drawLine(
                color = color,
                start = Offset(left, y),
                end = Offset(head, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        val trackStart = (head + gap + radius).coerceAtMost(right)
        if (right - trackStart > 0.5f) {
            drawLine(
                color = trackColor,
                start = Offset(trackStart, y),
                end = Offset(right, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        // The stop dot marks the maximum, so a bar at 90% still reads as
        // "nearly all of something" rather than as a bar that ran out of room.
        drawCircle(color = color, radius = radius * 0.7f, center = Offset(right, y))
    }
}

/** Divider used inside a card to separate the summary from expanded detail. */
@Composable
fun KitInnerDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = JyotishTokens.HairlineWidth,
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
        enter = JyotishMotion.expandIn(),
        exit = JyotishMotion.collapseOut()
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
