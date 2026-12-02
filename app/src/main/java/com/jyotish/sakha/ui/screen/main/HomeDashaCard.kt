package com.jyotish.sakha.ui.screen.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDashboard
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.components.common.rememberPressShape
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * The timeline card: the running maha dasha as an arc from its first month to
 * its last, the ruling graha riding the arc at the elapsed share, and the
 * big three set as a connected row of tiles underneath.
 *
 * Geometry is expressed once, in [ArcGeometry], and read by both the canvas
 * (line and dots) and the layout (where the planet sprite sits), so the two
 * can never disagree about where "35%" is.
 */
@Composable
fun HomeDashaCard(
    currentDasha: DashaCalculator.Mahadasha?,
    today: LocalDate,
    language: Language,
    sun: String,
    moon: String,
    rising: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = AppTheme.isDark
    // Ink on paper by day. At night the card is a night surface with the one
    // hairline every card has, so it does not become the brightest thing on
    // the screen.
    val card = if (dark) AppTheme.CardBackground else AppTheme.TextPrimary
    val onCard = if (dark) AppTheme.TextPrimary else AppTheme.ScreenBackground
    val tile = onCard.copy(alpha = if (dark) 0.07f else 0.12f).compositeOver(card)

    val progress = remember(currentDasha, today) { dashaProgress(currentDasha, today) }
    val sweep by animateFloatAsState(
        targetValue = progress,
        animationSpec = JyotishMotion.data(),
        label = "dashaSweep"
    )

    val interaction = remember { MutableInteractionSource() }
    val shape = rememberPressShape(
        interactionSource = interaction,
        rest = JyotishTokens.CardCornerRadiusLarge,
        pressed = JyotishTokens.CardCornerRadius
    )
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = card,
        border = if (dark) BorderStroke(JyotishTokens.HairlineWidth, AppTheme.BorderColor) else null,
        interactionSource = interaction
    ) {
        Column(modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 20.dp, bottom = 6.dp)) {
            TimelineArc(
                dasha = currentDasha,
                sweep = sweep,
                today = today,
                language = language,
                ink = onCard,
                paper = card,
                modifier = Modifier.padding(horizontal = 0.dp)
            )
            Spacer(Modifier.height(12.dp))
            BigThreeTiles(
                sun = sun,
                moon = moon,
                rising = rising,
                ink = onCard,
                tile = tile
            )
        }
    }
}

private fun dashaProgress(dasha: DashaCalculator.Mahadasha?, today: LocalDate): Float {
    if (dasha == null) return 0f
    val total = ChronoUnit.DAYS.between(dasha.startDate.toLocalDate(), dasha.endDate.toLocalDate()).toFloat()
    if (total <= 0f) return 0f
    val elapsed = ChronoUnit.DAYS.between(dasha.startDate.toLocalDate(), today).toFloat()
    return (elapsed / total).coerceIn(0f, 1f)
}

/** The remaining span as "12y 1m", "7m 3d" or "9d": two units, never three. */
@Composable
private fun remainingText(dasha: DashaCalculator.Mahadasha, today: LocalDate, progress: Float): String {
    val days = ChronoUnit.DAYS.between(today, dasha.endDate.toLocalDate()).coerceAtLeast(0)
    val y = stringResource(StringKeyDashboard.UNIT_YEAR_SHORT)
    val m = stringResource(StringKeyDashboard.UNIT_MONTH_SHORT)
    val d = stringResource(StringKeyDashboard.UNIT_DAY_SHORT)
    val pct = (progress * 100).toInt().toString()
    val span = when {
        days >= 365 -> "${days / 365}$y ${(days % 365) / 30}$m"
        days >= 30 -> "${days / 30}$m ${days % 30}$d"
        days > 0 -> "$days$d"
        else -> null
    }
    return if (span == null) {
        stringResource(StringKeyDashboard.DASHA_ENDING, pct)
    } else {
        stringResource(StringKeyDashboard.DASHA_LEFT, pct, span)
    }
}

private object ArcGeometry {
    val Height = 150.dp
    val BaseY = 122.dp
    val RiseY = 100.dp
    val SideInset = 20.dp
    val PlanetSize = 44.dp
    const val Steps = 180

    fun x(center: Float, radius: Float, s: Float) = center - radius * cos(PI.toFloat() * s)
    fun y(base: Float, rise: Float, s: Float) = base - rise * sin(PI.toFloat() * s)
}

@Composable
private fun TimelineArc(
    dasha: DashaCalculator.Mahadasha?,
    sweep: Float,
    today: LocalDate,
    language: Language,
    ink: Color,
    paper: Color,
    modifier: Modifier = Modifier
) {
    val dim = ink.copy(alpha = 0.38f)
    val pct = (sweep * 100).toInt()
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(ArcGeometry.Height)
    ) {
        val radiusDp = maxWidth / 2 - ArcGeometry.SideInset
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val radius = radiusDp.toPx()
            val base = ArcGeometry.BaseY.toPx()
            val rise = ArcGeometry.RiseY.toPx()
            val n = ArcGeometry.Steps
            val xs = FloatArray(n + 1) { ArcGeometry.x(cx, radius, it / n.toFloat()) }
            val ys = FloatArray(n + 1) { ArcGeometry.y(base, rise, it / n.toFloat()) }
            val len = FloatArray(n + 1)
            for (i in 1..n) len[i] = len[i - 1] + hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1])
            val total = len[n]

            fun at(l: Float): Offset {
                val target = l.coerceIn(0f, total)
                var i = 1
                while (i < n && len[i] < target) i++
                val span = (len[i] - len[i - 1]).coerceAtLeast(0.0001f)
                val t = (target - len[i - 1]) / span
                return Offset(xs[i - 1] + (xs[i] - xs[i - 1]) * t, ys[i - 1] + (ys[i] - ys[i - 1]) * t)
            }

            val planetLen = len[(sweep * n).toInt().coerceIn(0, n)]
            val lineEnd = planetLen - 20.dp.toPx()
            val strokeW = 3.dp.toPx()
            if (lineEnd > 2.dp.toPx()) {
                val path = Path().apply {
                    moveTo(xs[0], ys[0])
                    for (i in 1..n) {
                        if (len[i] >= lineEnd) break
                        lineTo(xs[i], ys[i])
                    }
                    val e = at(lineEnd)
                    lineTo(e.x, e.y)
                }
                drawPath(path, ink, style = Stroke(width = strokeW, cap = StrokeCap.Round))
            }

            // Dots are laid from the end backwards so the pattern never
            // shifts as the planet moves; the ones the planet covers are skipped.
            val spacing = 9.dp.toPx()
            val dotR = 1.7.dp.toPx()
            var l = total - 15.dp.toPx()
            val gate = planetLen + 24.dp.toPx()
            while (l > gate) {
                drawCircle(dim, dotR, at(l))
                l -= spacing
            }

            drawCircle(ink, 5.5.dp.toPx(), Offset(xs[0], ys[0]))
            drawCircle(paper, 5.dp.toPx(), Offset(xs[n], ys[n]))
            drawCircle(dim, 5.dp.toPx(), Offset(xs[n], ys[n]), style = Stroke(width = 2.dp.toPx()))
        }

        if (dasha != null) {
            val s = sweep
            val px = (maxWidth / 2) - radiusDp * cos(PI.toFloat() * s)
            val py = ArcGeometry.BaseY - ArcGeometry.RiseY * sin(PI.toFloat() * s)
            PixelPlanet(
                planet = dasha.planet,
                size = ArcGeometry.PlanetSize,
                color = ink,
                modifier = Modifier.offset(
                    x = px - ArcGeometry.PlanetSize / 2,
                    y = py - ArcGeometry.PlanetSize / 2
                )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 57.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (dasha != null) {
                Text(
                    text = dasha.planet.getLocalizedName(language),
                    style = JyotishTypeScale.TimelineHero,
                    color = ink,
                    maxLines = 1
                )
                Text(
                    text = stringResource(StringKeyDashboard.DASHA_MAHA),
                    style = JyotishTypeScale.TimelineCaption,
                    color = ink.copy(alpha = 0.62f)
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .background(ink, RoundedCornerShape(JyotishTokens.PillCornerRadius))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = remainingText(dasha, today, sweep),
                        style = JyotishTypeScale.TimelineValue,
                        color = paper,
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = stringResource(StringKey.TAP_TO_VIEW_DASHAS),
                    style = JyotishTypeScale.TimelineValue,
                    color = ink.copy(alpha = 0.62f),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (dasha != null) {
            val fmt = homeMonthYearFormatter(language)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = dasha.startDate.format(fmt),
                    style = JyotishTypeScale.TimelineCaption,
                    color = ink.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    modifier = Modifier.weight(1f),
                    text = dasha.endDate.format(fmt),
                    textAlign = TextAlign.End,
                    style = JyotishTypeScale.TimelineCaption,
                    color = ink.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Sun, Moon, Ascendant as one connected row. Outer corners follow the card
 * (concentric with it), inner corners are tight, so the three read as parts
 * of one piece, the way Material 3 Expressive connected groups do.
 */
@Composable
private fun BigThreeTiles(
    sun: String,
    moon: String,
    rising: String,
    ink: Color,
    tile: Color
) {
    val outer = JyotishTokens.CardCornerRadiusLarge - 6.dp
    val inner = 8.dp
    val items = listOf(
        stringResource(StringKey.PLANET_SUN) to sun,
        stringResource(StringKey.PLANET_MOON) to moon,
        stringResource(StringKey.CHART_ASCENDANT) to rising
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        items.forEachIndexed { index, (label, value) ->
            val shape = RoundedCornerShape(
                topStart = if (index == 0) outer else inner,
                bottomStart = if (index == 0) outer else inner,
                topEnd = if (index == items.lastIndex) outer else inner,
                bottomEnd = if (index == items.lastIndex) outer else inner
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(tile, shape)
                    .padding(horizontal = 6.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = label,
                    style = JyotishTypeScale.TimelineCaption,
                    color = ink.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = JyotishTypeScale.TimelineValue,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
