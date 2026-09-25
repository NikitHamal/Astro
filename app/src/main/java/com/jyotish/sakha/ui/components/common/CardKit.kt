package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.emphasized

/**
 * The four card layouts every analysis screen was drawing by hand.
 *
 * [ScreenKit] gave the app its containers — a card, a group, a header, a row.
 * What it did not give were the *arrangements*: the strip of counts at the top
 * of a summary, the label-value-bar triple, the chip that carries a glyph, and
 * the card that opens. Each screen wrote its own, which is why the same three
 * counts appeared in five different tile sizes, why half the screens measured
 * strength with `LinearProgressIndicator` and half with [KitMeter], and why
 * the chevron rotated at four different speeds.
 *
 * These are compositions of the Kit, not new primitives. Nothing here invents
 * a colour, a radius or a size: everything comes from [JyotishTokens] and
 * [AppTheme], so changing the look of a stat strip across the whole app is one
 * edit in this file rather than one edit per screen.
 */

// ---------------------------------------------------------------------------
// Stat strip
// ---------------------------------------------------------------------------

/** One count in a [KitStatStrip]: the number, what it counts, and its colour. */
@Immutable
data class KitStat(
    val value: String,
    val label: String,
    val color: Color
)

/**
 * Two to four counts across the width of a card.
 *
 * The old version of this was three tinted tiles, which needed
 * `IntrinsicSize.Min` to stop a wrapping label leaving its neighbours short —
 * and `IntrinsicSize` is exactly what cannot be measured inside a
 * `SubcomposeLayout`, so the pattern crashed wherever it met a lazy list.
 *
 * There are no tiles here. The numbers sit in the card's own background
 * separated by hairlines of a fixed height, the labels are clamped to one line
 * by [FitText], and nothing needs to know how tall anything else is.
 */
@Composable
fun KitStatStrip(
    stats: List<KitStat>,
    modifier: Modifier = Modifier
) {
    if (stats.isEmpty()) return
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stats.forEachIndexed { index, stat ->
            if (index > 0) {
                VerticalDivider(
                    modifier = Modifier.height(StatDividerHeight),
                    thickness = JyotishTokens.HairlineWidth,
                    color = AppTheme.DividerColor
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = JyotishTokens.SpaceXS),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stat.value,
                    style = JyotishTypeScale.Subheading,
                    color = stat.color,
                    maxLines = 1
                )
                FitText(
                    text = stat.label,
                    style = JyotishTypeScale.DataLabel,
                    color = AppTheme.TextMuted,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private val StatDividerHeight = 30.dp

// ---------------------------------------------------------------------------
// Metric row
// ---------------------------------------------------------------------------

/**
 * A named quantity with its bar: "Overall strength — 72%" over a [KitMeter].
 *
 * The value keeps the bar's colour, so the number and the fill are read as one
 * statement rather than as a label that happens to sit above a graphic.
 */
@Composable
fun KitMetricRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = JyotishTypeScale.DataLabel,
                color = AppTheme.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            Text(
                text = value,
                style = JyotishTypeScale.DataValue,
                color = color,
                maxLines = 1
            )
        }
        KitMeter(fraction = fraction, color = color)
    }
}

// ---------------------------------------------------------------------------
// Tag
// ---------------------------------------------------------------------------

/**
 * A word or short phrase in a chip: a quality, a theme, a weekday, an industry,
 * a planet's name.
 *
 * Eleven screens declared their own version of this — `AvtChip`, `ArgPlanetChip`,
 * `NakChip`, `ThemeChip` (twice, in two files, with different type styles),
 * `PlanetChip` (twice), `BBChip`, `BBPlanetChip`, `ShoolaChip`, `DvChip` — and
 * they had drifted apart in every dimension a chip has: 7dp of vertical padding
 * or 8, `Meta` or `BodyCompact`, a hairline border or none, a tint at 8% or 10%,
 * the tint on the text or `TextPrimary` on top of it. Nobody chose those
 * differences; they are what happens when the same component is written eleven
 * times.
 *
 * [tone] left [Color.Unspecified] gives the neutral chip — chip fill, hairline,
 * secondary text. Give it a colour and the chip carries that colour at a tenth
 * of its strength with the word itself in full, which is how the app tints
 * anything that belongs to a planet.
 *
 * The text is allowed to wrap. A chip is as wide as its word, and an industry
 * name or a Nepali compound that does not fit should make the chip taller
 * rather than lose its ending.
 */
@Composable
fun KitTag(
    text: String,
    modifier: Modifier = Modifier,
    tone: Color = Color.Unspecified,
    emphasized: Boolean = false
) {
    val toned = tone != Color.Unspecified
    val shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius)
    Text(
        text = text,
        style = if (emphasized) JyotishTypeScale.Meta.emphasized() else JyotishTypeScale.Meta,
        color = if (toned) tone else AppTheme.TextSecondary,
        modifier = modifier
            .clip(shape)
            .background(if (toned) tone.copy(alpha = 0.10f) else AppTheme.ChipBackground)
            .border(
                width = JyotishTokens.HairlineWidth,
                color = if (toned) tone.copy(alpha = 0.30f) else AppTheme.BorderColor,
                shape = shape
            )
            .padding(horizontal = JyotishTokens.SpaceSM, vertical = 7.dp)
    )
}

// ---------------------------------------------------------------------------
// Glyph chip
// ---------------------------------------------------------------------------

/**
 * A planet, a sign or a nakshatra as a chip: its glyph, then its name.
 *
 * The glyph used to be white on a filled circle, which put a saturated 20dp
 * disc beside every name and made a row of six planets read as a row of
 * traffic lights. Here the glyph carries the colour and the chip carries the
 * app's chip background, so the row reads as text with accents in it.
 */
@Composable
fun KitGlyphChip(
    glyph: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(
                color = AppTheme.ChipBackground,
                shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius)
            )
            .padding(horizontal = JyotishTokens.SpaceSM, vertical = JyotishTokens.SpaceXXS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = glyph,
            style = JyotishTypeScale.DataValue,
            color = color,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXXS + 2.dp))
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = AppTheme.TextSecondary,
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------------------
// Disclosure card
// ---------------------------------------------------------------------------

/**
 * A [KitCard] that opens.
 *
 * Every list of findings in this app — yogas, doshas, remedies, transits — is
 * the same shape: a badge, a title, a state, a line of meaning you can read
 * without tapping, and a body you only see if you ask. This is that shape,
 * once.
 *
 * [summary] is what the reader gets for free and should say what the finding
 * *means*; [detail] is the apparatus. The whole card is the tap target,
 * because a chevron is 18dp and a card is the width of the screen.
 */
@Composable
fun KitDisclosureCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    meta: String? = null,
    badge: (@Composable () -> Unit)? = null,
    status: (@Composable () -> Unit)? = null,
    summary: (@Composable ColumnScope.() -> Unit)? = null,
    detail: @Composable ColumnScope.() -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = JyotishMotion.standard(),
        label = "kit-disclosure-chevron"
    )

    KitCard(modifier = modifier, onClick = onToggle) {
        KitCardHeader(
            title = title,
            meta = meta,
            badge = badge,
            status = status,
            trailing = {
                Box(
                    modifier = Modifier.size(JyotishTokens.IconHero),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = AppTheme.TextMuted,
                        modifier = Modifier
                            .size(JyotishTokens.IconCard)
                            .rotate(rotation)
                    )
                }
            }
        )

        summary?.invoke(this)

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            detail()
        }
    }
}
