package com.jyotish.sakha.ui.components.dasha

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale

/*
 * Dasha kit: the three shapes every redesigned dasha screen is built from.
 *   DashaNowCard   the inked hero for the running period, tiles switch the level it shows
 *   DashaLifeBar   the whole life as one proportional strip, the chosen period inverts
 *   DashaRow       one period in a connected list, the running one inverted
 * They carry no calculation. Screens hand them already-formatted strings.
 */

/** One level of the running period (maha, antar, pratyantar or the system's own names). */
data class DashaLevel(
    val label: String,
    val name: String,
    val range: String,
    val progress: Float,
    val planet: Planet? = null
)

/** A period on the life strip. [weight] is its length; any unit, only the ratio matters. */
data class LifeSegment(
    val label: String,
    val weight: Float,
    val running: Boolean,
    val planet: Planet? = null
)

private val Outer = 20.dp
private val Inner = 6.dp
private const val SELECT_MS = 260

/** Round outside, tight where segments meet; a chosen segment rounds out fully. */
@Composable
private fun joinedShape(index: Int, count: Int, selected: Boolean, outer: Dp = Outer, inner: Dp = Inner): RoundedCornerShape {
    val first = index == 0
    val last = index == count - 1
    val spec = tween<Dp>(SELECT_MS, easing = FastOutSlowInEasing)
    val tl by animateDpAsState(if (selected || first) outer else inner, spec, label = "tl")
    val bl by animateDpAsState(if (selected || first) outer else inner, spec, label = "bl")
    val tr by animateDpAsState(if (selected || last) outer else inner, spec, label = "tr")
    val br by animateDpAsState(if (selected || last) outer else inner, spec, label = "br")
    return RoundedCornerShape(topStart = tl, topEnd = tr, bottomEnd = br, bottomStart = bl)
}

@Composable
private fun PlanetOrInitial(planet: Planet?, name: String, color: Color, size: Dp) {
    if (planet != null) {
        PixelPlanet(planet = planet, size = size, color = color)
    } else {
        Text(
            text = name.take(1),
            style = JyotishTypeScale.RowTitle.copy(fontWeight = FontWeight.SemiBold),
            color = color
        )
    }
}

/** The running period: an inked card on light, a raised card on dark, the same as the home card. */
@Composable
fun DashaNowCard(
    levels: List<DashaLevel>,
    modifier: Modifier = Modifier
) {
    if (levels.isEmpty()) return
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val index = selected.coerceIn(0, levels.lastIndex)
    val level = levels[index]
    val dark = AppTheme.isDark
    val card = if (dark) AppTheme.CardBackground else AppTheme.TextPrimary
    val ink = if (dark) AppTheme.TextPrimary else AppTheme.ScreenBackground
    val soft = ink.copy(alpha = 0.62f)
    val tile = if (dark) ink.copy(alpha = 0.07f) else ink.copy(alpha = 0.12f)
    val progress by animateFloatAsState(
        targetValue = level.progress.coerceIn(0f, 1f),
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "dasha-progress"
    )
    val percent = (progress * 100).toInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(JyotishTokens.CardCornerRadius + 4.dp))
            .background(card)
            .then(if (dark) Modifier.border(JyotishTokens.HairlineWidth, AppTheme.BorderColor, RoundedCornerShape(JyotishTokens.CardCornerRadius + 4.dp)) else Modifier)
            .padding(5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 11.dp, end = 11.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ink),
                contentAlignment = Alignment.Center
            ) {
                PlanetOrInitial(level.planet, level.name, card, 32.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = level.label,
                    style = JyotishTypeScale.Meta,
                    color = soft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = level.name,
                    style = JyotishTypeScale.RowTitle.copy(fontSize = 22.sp, fontWeight = FontWeight.Medium),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$percent%",
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ink)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                style = JyotishTypeScale.Meta.copy(fontWeight = FontWeight.Medium),
                color = card
            )
        }

        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(ink)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = level.range,
                style = JyotishTypeScale.Meta,
                color = soft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (levels.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                levels.forEachIndexed { i, l ->
                    val on = i == index
                    val shape = joinedShape(i, levels.size, on, outer = 18.dp, inner = 7.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(if (on) ink else tile)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { selected = i }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = l.label,
                            style = JyotishTypeScale.Meta,
                            color = if (on) card.copy(alpha = 0.7f) else soft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = l.name,
                            style = JyotishTypeScale.DataValue.copy(fontWeight = FontWeight.Medium),
                            color = if (on) card else ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/** The whole life as one strip. Width follows length; the chosen period inverts and rounds out. */
@Composable
fun DashaLifeBar(
    segments: List<LifeSegment>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (segments.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        segments.forEachIndexed { i, s ->
            val on = i == selected
            val radius by animateDpAsState(if (on) 18.dp else 10.dp, tween(SELECT_MS, easing = FastOutSlowInEasing), label = "life-radius")
            val fg = if (on) AppTheme.ScreenBackground else AppTheme.TextPrimary
            Column(
                modifier = Modifier
                    .weight(s.weight.coerceAtLeast(0.2f))
                    .height(64.dp)
                    .clip(RoundedCornerShape(radius))
                    .background(if (on) AppTheme.TextPrimary else AppTheme.ChipBackground)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (s.planet != null) PixelPlanet(planet = s.planet, size = 20.dp, color = fg)
                Text(
                    text = s.label.take(3),
                    style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                    color = fg,
                    maxLines = 1
                )
                if (s.running) {
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(fg)
                    )
                }
            }
        }
    }
}

/** One period in a connected list. The running period is inverted; a bar shows how far through it is. */
@Composable
fun DashaRow(
    name: String,
    range: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    planet: Planet? = null,
    trailing: String? = null,
    progress: Float? = null,
    running: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val fg = if (running) AppTheme.ScreenBackground else AppTheme.TextPrimary
    val sub = if (running) AppTheme.ScreenBackground.copy(alpha = 0.65f) else AppTheme.TextMuted
    val bg = if (running) AppTheme.TextPrimary else AppTheme.CardBackground
    val shape = joinedShape(index, count, running, outer = 18.dp, inner = 7.dp)
    val animated by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "row-progress"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .then(if (running) Modifier else Modifier.border(JyotishTokens.HairlineWidth, AppTheme.BorderColor, shape))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (running) fg.copy(alpha = 0.16f) else AppTheme.ChipBackground),
            contentAlignment = Alignment.Center
        ) {
            PlanetOrInitial(planet, name, fg, 22.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = JyotishTypeScale.DataValue.copy(fontWeight = FontWeight.Medium),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = range,
                style = JyotishTypeScale.Meta,
                color = sub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animated)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(fg)
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = trailing,
                style = JyotishTypeScale.Meta.copy(fontWeight = FontWeight.Medium),
                color = sub,
                maxLines = 1
            )
        }
    }
}

/**
 * A half-dial gauge that sweeps from empty to [progress], with a knob riding the end of the sweep.
 * Three ticks mark the thirds so the reading has a scale without any helper text.
 */
@Composable
fun DashaGauge(
    progress: Float,
    color: Color,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val sweep by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(1100, easing = FastOutSlowInEasing),
        label = "gauge-sweep"
    )
    val track = AppTheme.DividerColor
    val tick = AppTheme.TextMuted
    val knobRing = AppTheme.CardBackground
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(132.dp)) {
            val stroke = 14.dp.toPx()
            val diameter = minOf(size.width - stroke, (size.height - stroke) * 2f)
            val left = (size.width - diameter) / 2f
            val top = stroke / 2f
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = track,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(left, top),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (sweep > 0.001f) {
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f * sweep,
                    useCenter = false,
                    topLeft = Offset(left, top),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            val cx = size.width / 2f
            val cy = top + diameter / 2f
            val r = diameter / 2f
            for (t in 1..2) {
                val a = Math.PI * (1.0 + t / 3.0)
                val inner = r - stroke * 0.9f
                val outer = r + stroke * 0.9f
                drawLine(
                    color = tick.copy(alpha = 0.5f),
                    start = Offset(cx + (inner * cos(a)).toFloat(), cy + (inner * sin(a)).toFloat()),
                    end = Offset(cx + (outer * cos(a)).toFloat(), cy + (outer * sin(a)).toFloat()),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
            val ka = Math.PI * (1.0 + sweep)
            val kx = cx + (r * cos(ka)).toFloat()
            val ky = cy + (r * sin(ka)).toFloat()
            drawCircle(color = knobRing, radius = stroke * 0.62f, center = Offset(kx, ky))
            drawCircle(color = color, radius = stroke * 0.38f, center = Offset(kx, ky))
        }
        Column(
            modifier = Modifier.padding(bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = JyotishTypeScale.PageTitle,
                color = color
            )
            Text(
                text = caption,
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted
            )
        }
    }
}
