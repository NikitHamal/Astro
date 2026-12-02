package com.jyotish.sakha.ui.components.dasha

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKeyDashaViz
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.capsTracking
import com.jyotish.sakha.ui.theme.displayCaps
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/*
 * Interactive dasha components, ported one to one from the gallery (variants/src/dasha).
 * They draw and select; they never calculate. Screens hand them [DashaSeg]s that were
 * produced by the existing calculators, already formatted for the reader's language.
 */

/** One period. [years] is its weight; [subs] are the periods inside it. */
data class DashaSeg(
    val key: String,
    val label: String,
    val years: Float,
    val startDay: Long,
    val endDay: Long,
    val startLabel: String,
    val endLabel: String,
    val length: String,
    val running: Boolean = false,
    val planet: Planet? = null,
    val caption: String = "",
    val subs: List<DashaSeg> = emptyList(),
    val sign: Int = -1,
    val note: String = ""
) {
    val range: String get() = "$startLabel - $endLabel"
    val days: Long get() = max(1L, endDay - startDay)
}

data class DialItem(val key: String, val label: String, val weight: Float, val sub: String = "")

private val CardShape = RoundedCornerShape(JyotishTokens.CardCornerRadius)
private val DialEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
internal fun vizInk(): Color = AppTheme.TextPrimary

@Composable
internal fun vizPaper(): Color = AppTheme.ScreenBackground

/** Card frame shared by every viz: card surface, hairline, no shadow. */
@Composable
fun DashaVizCard(modifier: Modifier = Modifier, padding: Dp = 7.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(AppTheme.CardBackground)
            .border(JyotishTokens.HairlineWidth, AppTheme.BorderColor, CardShape)
            .padding(padding),
        content = content
    )
}

@Composable
fun DashaVizLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = displayCaps(text),
        modifier = modifier.padding(start = 2.dp, top = 2.dp),
        style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = capsTracking(1.0.sp)),
        color = AppTheme.TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** Small key and value tiles in one row. */
@Composable
fun DashaPairs(pairs: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        pairs.forEach { (k, v) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppTheme.ChipBackground)
                    .padding(horizontal = 9.dp, vertical = 7.dp)
            ) {
                Text(k, style = JyotishTypeScale.Meta.copy(fontSize = 10.sp), color = AppTheme.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    v,
                    style = JyotishTypeScale.Meta.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = AppTheme.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun dashaSegPairs(seg: DashaSeg): List<Pair<String, String>> = listOf(
    stringResource(StringKeyDashaViz.STARTS) to seg.startLabel,
    stringResource(StringKeyDashaViz.ENDS) to seg.endLabel,
    stringResource(StringKeyDashaViz.LENGTH) to seg.length
)

private fun polar(cx: Float, cy: Float, r: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(cx + r * sin(a).toFloat(), cy - r * cos(a).toFloat())
}

/** A ring slice between two radii, angles in degrees clockwise from twelve o'clock. */
internal fun ringPath(c: Offset, r0: Float, r1: Float, a0: Float, a1: Float): Path {
    val sweep = a1 - a0
    return Path().apply {
        arcTo(Rect(c.x - r1, c.y - r1, c.x + r1, c.y + r1), a0 - 90f, sweep, true)
        arcTo(Rect(c.x - r0, c.y - r0, c.x + r0, c.y + r0), a1 - 90f, -sweep, false)
        close()
    }
}

/** One period per row: planet, name, dates, length and its share of the parent. The running one inverts. */
@Composable
fun DashaPeriodList(segs: List<DashaSeg>, span: Long, modifier: Modifier = Modifier, onPick: ((DashaSeg) -> Unit)? = null) {
    val ink = vizInk()
    val paper = vizPaper()
    DashaVizCard(modifier = modifier, padding = 0.dp) {
        segs.forEachIndexed { i, s ->
            val run = s.running
            val fg = if (run) paper else ink
            val sub = if (run) paper.copy(alpha = 0.7f) else AppTheme.TextMuted
            val share = (s.days.toFloat() / max(1L, span).toFloat()).coerceIn(0.02f, 1f)
            var open by remember(s.key) { androidx.compose.runtime.mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (run) ink else Color.Transparent)
                    .then(
                        if (onPick != null) Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onPick(s) } else if (s.note.isNotEmpty()) Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { open = !open } else Modifier
                    )
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (s.planet != null) {
                    PixelPlanet(planet = s.planet, size = 27.dp, color = fg)
                } else {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (run) paper else AppTheme.ChipBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            s.label.take(2),
                            style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (run) ink else AppTheme.TextPrimary
                        )
                    }
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            s.label,
                            modifier = Modifier.weight(1f),
                            style = JyotishTypeScale.Meta.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(s.length, style = JyotishTypeScale.Meta.copy(fontSize = 10.sp), color = sub, maxLines = 1)
                    }
                    Text(s.range, style = JyotishTypeScale.Meta.copy(fontSize = 10.sp), color = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (run) paper.copy(alpha = 0.25f) else AppTheme.ChipBackground)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(share)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(if (run) paper else AppTheme.TextMuted)
                        )
                    }
                    if (s.note.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            s.note,
                            modifier = Modifier.animateContentSize(),
                            style = JyotishTypeScale.Meta.copy(fontSize = 11.sp),
                            color = sub,
                            maxLines = if (open) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (i < segs.lastIndex) {
                Box(Modifier.fillMaxWidth().height(JyotishTokens.HairlineWidth).background(AppTheme.BorderColor))
            }
        }
    }
}

/** The antar list that follows every viz; it fades when the chosen period changes. */
@Composable
fun DashaSubsBlock(seg: DashaSeg, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DashaVizLabel(stringResource(StringKeyDashaViz.ANTARS_OF, seg.label))
        AnimatedContent(
            targetState = seg,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(120)) },
            contentKey = { it.key },
            label = "dasha-subs"
        ) { s -> DashaPeriodList(s.subs, s.days) }
    }
}

// ---------------------------------------------------------------------------
// Dial: donut of slices sized by weight, turns to the chosen slice
// ---------------------------------------------------------------------------

@Composable
fun DashaDial(
    items: List<DialItem>,
    selected: String,
    current: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    center: @Composable ColumnScope.() -> Unit
) {
    if (items.isEmpty()) return
    val ink = vizInk()
    val paper = vizPaper()
    val chip = AppTheme.ChipBackground
    val muted = AppTheme.TextMuted
    val total = items.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.0001f)
    val bounds = remember(items) {
        var acc = 0f
        items.map {
            val a0 = acc / total * 360f
            acc += it.weight
            a0 to acc / total * 360f
        }
    }
    val chosen = items.indexOfFirst { it.key == selected }
    val target = if (chosen >= 0) -((bounds[chosen].first + bounds[chosen].second) / 2f) else 0f
    val rot by animateFloatAsState(target, tween(700, easing = DialEase), label = "dial-rot")
    val rotNow = rememberUpdatedState(rot)
    val measurer = rememberTextMeasurer()

    Box(modifier = modifier.fillMaxWidth().widthIn(max = 340.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .pointerInput(items) {
                    detectTapGestures { p ->
                        val dx = p.x - size.width / 2f
                        val dy = p.y - size.height / 2f
                        var deg = Math.toDegrees(atan2(dx.toDouble(), -dy.toDouble())).toFloat()
                        deg = (((deg - rotNow.value) % 360f) + 360f) % 360f
                        val i = bounds.indexOfFirst { deg >= it.first && deg < it.second }
                        if (i >= 0) onSelect(items[i].key)
                    }
                }
        ) {
            val k = size.width / 320f
            val c = Offset(size.width / 2f, size.height / 2f)
            val r0 = 78f * k
            val r1 = 148f * k
            rotate(rot, pivot = c) {
                items.forEachIndexed { i, it ->
                    val (a0, a1) = bounds[i]
                    val on = it.key == selected
                    val run = it.key == current
                    val path = ringPath(c, r0, r1, a0 + 1.4f, a1 - 1.4f)
                    drawPath(path, if (on) ink else chip, style = Fill)
                    if (run && !on) drawPath(path, ink, style = Stroke(2f * k))
                    val mid = (a0 + a1) / 2f
                    val wide = a1 - a0 > 20f
                    val lp = polar(c.x, c.y, (r0 + r1) / 2f + if (on) 2f * k else 0f, mid)
                    rotate(-rot, pivot = lp) {
                        val txt = if (wide) it.label.take(4) else it.label.take(2)
                        val main = measurer.measure(txt, TextStyle(fontSize = ((if (wide) 12.5f else 11f) * k).toSp(), fontWeight = FontWeight.Medium))
                        val dy = 0f
                        drawText(
                            main,
                            color = if (on) paper else ink,
                            topLeft = Offset(lp.x - main.size.width / 2f, lp.y + dy - main.size.height / 2f)
                        )
                        if (false) {
                            val sub = measurer.measure(it.sub, TextStyle(fontSize = (9f * k).toSp()))
                            drawText(
                                sub,
                                color = if (on) paper.copy(alpha = 0.8f) else muted,
                                topLeft = Offset(lp.x - sub.size.width / 2f, lp.y + 9f * k - sub.size.height / 2f)
                            )
                        }
                    }
                }
            }
            val pointer = Path().apply {
                moveTo(c.x - 8f * k, c.y - r1 - 8f * k)
                lineTo(c.x + 8f * k, c.y - r1 - 8f * k)
                lineTo(c.x, c.y - r1 + 4f * k)
                close()
            }
            drawPath(pointer, ink)
        }
        Column(
            modifier = Modifier.fillMaxWidth(0.36f),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = center
        )
    }
}

/** The centre of a dial: planet, name, caption. */
@Composable
fun ColumnScope.DashaDialCenter(seg: DashaSeg) {
    if (seg.planet != null) {
        PixelPlanet(planet = seg.planet, size = 32.dp, color = vizInk())
        Spacer(Modifier.height(4.dp))
    }
    Text(
        seg.label,
        style = JyotishTypeScale.Meta.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
        color = AppTheme.TextPrimary,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    if (seg.caption.isNotEmpty()) {
        Text(seg.caption, style = JyotishTypeScale.Meta.copy(fontSize = 10.sp), color = AppTheme.TextMuted, maxLines = 1)
    }
}

/** Yogini and Chara: a dial, its facts, and the antars of the chosen slice. */
@Composable
fun DashaDialSection(segs: List<DashaSeg>, equalWeight: Boolean, modifier: Modifier = Modifier) {
    if (segs.isEmpty()) return
    val cur = segs.firstOrNull { it.running } ?: segs.first()
    var sel by rememberSaveable(segs.size, cur.key) { androidx.compose.runtime.mutableStateOf(cur.key) }
    val seg = segs.firstOrNull { it.key == sel } ?: cur
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DashaVizCard(padding = 7.dp) {
            Spacer(Modifier.height(9.dp))
            DashaDial(
                items = segs.map { DialItem(it.key, it.label, if (equalWeight) 1f else it.years, it.caption.ifEmpty { "${it.years.toInt()}y" }) },
                selected = seg.key,
                current = cur.key,
                onSelect = { sel = it }
            ) { DashaDialCenter(seg) }
            Spacer(Modifier.height(13.dp))
            DashaPairs(dashaSegPairs(seg))
        }
        DashaSubsBlock(seg)
    }
}

// ---------------------------------------------------------------------------
// Dock: bar height is the period's years
// ---------------------------------------------------------------------------

@Composable
fun DashaDockSection(segs: List<DashaSeg>, modifier: Modifier = Modifier) {
    if (segs.isEmpty()) return
    val cur = segs.firstOrNull { it.running } ?: segs.first()
    var sel by rememberSaveable(segs.size, cur.key) { androidx.compose.runtime.mutableStateOf(cur.key) }
    val seg = segs.firstOrNull { it.key == sel } ?: cur
    val maxYears = segs.maxOf { it.years }.coerceAtLeast(1f)
    val ink = vizInk()
    val paper = vizPaper()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DashaVizCard(padding = 13.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().height(210.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                segs.forEach { s ->
                    val on = s.key == seg.key
                    val run = s.key == cur.key
                    val h by animateDpAsState(max(64f, 210f * s.years / maxYears).dp, tween(500, easing = FastOutSlowInEasing), label = "dock-h")
                    val corner by animateDpAsState(if (on) 22.dp else 12.dp, tween(300), label = "dock-r")
                    val shape = RoundedCornerShape(corner)
                    val icon by animateDpAsState(if (on) 30.dp else 24.dp, tween(300), label = "dock-i")
                    Column(
                        modifier = Modifier
                            .width(56.dp)
                            .height(h)
                            .clip(shape)
                            .background(if (on) ink else AppTheme.ChipBackground)
                            .then(if (run && !on) Modifier.border(2.dp, ink, shape) else Modifier)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { sel = s.key }
                            .padding(vertical = 7.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            s.years.toInt().toString(),
                            style = JyotishTypeScale.Meta.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = if (on) paper else ink
                        )
                        if (s.planet != null) PixelPlanet(planet = s.planet, size = icon, color = if (on) paper else ink)
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
            DashaPairs(
                listOf(
                    stringResource(StringKeyDashaViz.PLANET) to seg.label,
                    stringResource(StringKeyDashaViz.STARTS) to seg.startLabel,
                    stringResource(StringKeyDashaViz.LENGTH) to seg.length
                )
            )
        }
        DashaSubsBlock(seg)
    }
}

// ---------------------------------------------------------------------------
// Snake board: nine signs on a 3 x 3 path
// ---------------------------------------------------------------------------

private val SNAKE = listOf(0 to 0, 0 to 1, 0 to 2, 1 to 2, 1 to 1, 1 to 0, 2 to 0, 2 to 1, 2 to 2)

/** Kalachakra: the chart's own path (savya or apasavya), tap a square to open its antars. */
@Composable
fun DashaSnakeSection(segs: List<DashaSeg>, modeLabel: String, modifier: Modifier = Modifier) {
    if (segs.isEmpty()) return
    val cur = segs.firstOrNull { it.running } ?: segs.first()
    var sel by rememberSaveable(segs.size, cur.key) { androidx.compose.runtime.mutableStateOf(cur.key) }
    val seg = segs.firstOrNull { it.key == sel } ?: cur
    val ink = vizInk()
    val paper = vizPaper()
    val line = AppTheme.BorderColor
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DashaSegmented(labels = listOf(modeLabel), selected = 0, onSelect = {})
        DashaVizCard(padding = 7.dp) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                Canvas(Modifier.matchParentSize()) {
                    val w = size.width / 3f
                    val path = Path()
                    SNAKE.forEachIndexed { i, (r, c) ->
                        val p = Offset((c + 0.5f) * w, (r + 0.5f) * w)
                        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    }
                    drawPath(path, line, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
                }
                Column(Modifier.matchParentSize()) {
                    for (r in 0..2) {
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            for (c in 0..2) {
                                val i = SNAKE.indexOf(r to c)
                                val s = segs.getOrNull(i)
                                Box(Modifier.weight(1f).fillMaxHeight().padding(6.dp)) {
                                    if (s != null) {
                                        val on = s.key == seg.key
                                        val corner by animateDpAsState(if (on) 28.dp else 16.dp, tween(300), label = "snake-r")
                                        val shape = RoundedCornerShape(corner)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(shape)
                                                .background(if (on) ink else AppTheme.ChipBackground)
                                                .then(if (s.running && !on) Modifier.border(2.dp, ink, shape) else Modifier)
                                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { sel = s.key },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${i + 1}",
                                                modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 6.dp),
                                                style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = if (on) paper.copy(alpha = 0.6f) else AppTheme.TextMuted
                                            )
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    s.label.take(3),
                                                    style = JyotishTypeScale.Meta.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                                                    color = if (on) paper else ink
                                                )
                                                Text(
                                                    "${s.years.toInt()}y",
                                                    style = JyotishTypeScale.Meta.copy(fontSize = 10.sp),
                                                    color = if (on) paper.copy(alpha = 0.7f) else AppTheme.TextMuted
                                                )
                                            }
                                            if (s.running) {
                                                Box(
                                                    Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 9.dp, end = 10.dp)
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(if (on) paper else ink)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DashaPairs(
                listOf(
                    stringResource(StringKeyDashaViz.SIGN) to seg.label,
                    stringResource(StringKeyDashaViz.STARTS) to seg.startLabel,
                    stringResource(StringKeyDashaViz.LENGTH) to seg.length
                ),
                modifier = Modifier.padding(7.dp)
            )
        }
        DashaSubsBlock(seg)
    }
}

/** Connected button group: round outside, tight where segments meet. */
@Composable
fun DashaSegmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, height: Dp = 38.dp) {
    val ink = vizInk()
    val paper = vizPaper()
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        labels.forEachIndexed { i, l ->
            val on = i == selected
            val big = height / 2
            val tl by animateDpAsState(if (on || i == 0) big else 6.dp, tween(200), label = "seg-tl")
            val tr by animateDpAsState(if (on || i == labels.lastIndex) big else 6.dp, tween(200), label = "seg-tr")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(height)
                    .clip(RoundedCornerShape(topStart = tl, topEnd = tr, bottomEnd = tr, bottomStart = tl))
                    .background(if (on) ink else AppTheme.ChipBackground)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    l,
                    style = JyotishTypeScale.Meta.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    color = if (on) paper else ink,
                    maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Year grid: a life as squares, nine per sign (Shoola)
// ---------------------------------------------------------------------------

@Composable
fun DashaYearGridSection(
    segs: List<DashaSeg>,
    age: Int,
    afflicted: Set<Int>,
    nextLabel: String,
    modifier: Modifier = Modifier
) {
    if (segs.isEmpty()) return
    val cur = segs.indexOfFirst { it.running }.takeIf { it >= 0 } ?: (age / 9).coerceIn(0, segs.lastIndex)
    var sel by rememberSaveable(segs.size, cur) { androidx.compose.runtime.mutableIntStateOf(cur) }
    val seg = segs[sel.coerceIn(0, segs.lastIndex)]
    val ink = vizInk()
    val neg = AppTheme.ErrorColor
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DashaVizCard(padding = 13.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                segs.forEachIndexed { row, s ->
                    val bad = row in afflicted
                    val on = row == sel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { sel = row },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            s.label.take(3),
                            modifier = Modifier.width(36.dp),
                            style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (on) ink else AppTheme.TextMuted,
                            maxLines = 1
                        )
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (k in 0 until 9) {
                                val a = row * 9 + k
                                val past = a < age
                                val here = a == age
                                val fill = when {
                                    here -> AppTheme.CardBackground
                                    past -> if (bad) neg else ink
                                    else -> if (bad) neg.copy(alpha = 0.14f) else AppTheme.ChipBackground
                                }
                                val corner by animateDpAsState(if (on) 9.dp else 5.dp, tween(300), label = "yr-r")
                                val shape = RoundedCornerShape(corner)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.25f)
                                        .clip(shape)
                                        .background(fill)
                                        .then(if (here) Modifier.border(3.dp, ink, shape) else Modifier)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
            DashaPairs(
                listOf(
                    stringResource(StringKeyDashaViz.AGE) to age.toString(),
                    stringResource(StringKeyDashaViz.NEXT_SHOOLA) to nextLabel
                )
            )
        }
        DashaSubsBlock(seg)
    }
}
