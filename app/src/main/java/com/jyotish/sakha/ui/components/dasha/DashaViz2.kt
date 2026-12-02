package com.jyotish.sakha.ui.components.dasha

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKeyDashaViz
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/* Boards, chords, wheels, time travel and the junction radar: the other half of the dasha components. */

private val SIGN_POS = mapOf(
    11 to (0 to 0), 0 to (0 to 1), 1 to (0 to 2), 2 to (0 to 3),
    3 to (1 to 3), 4 to (2 to 3), 5 to (3 to 3), 6 to (3 to 2),
    7 to (3 to 1), 8 to (3 to 0), 9 to (2 to 0), 10 to (1 to 0)
)

private fun polar(cx: Float, cy: Float, r: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(cx + r * sin(a).toFloat(), cy - r * cos(a).toFloat())
}

// ---------------------------------------------------------------------------
// Narayana: the South Indian sign board with a token that plays through the order
// ---------------------------------------------------------------------------

@Composable
fun DashaBoardSection(segs: List<DashaSeg>, modifier: Modifier = Modifier) {
    if (segs.isEmpty()) return
    val curIdx = segs.indexOfFirst { it.running }.coerceAtLeast(0)
    var index by rememberSaveable(segs.size, curIdx) { mutableIntStateOf(curIdx) }
    var play by rememberSaveable { mutableStateOf(false) }
    val i = index.coerceIn(0, segs.lastIndex)
    val seg = segs[i]
    val ink = vizInk()
    val paper = vizPaper()

    LaunchedEffect(play, segs.size) {
        while (play) {
            delay(900)
            index = (index + 1) % segs.size
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DashaVizCard(padding = 7.dp) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                Column(Modifier.matchParentSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0..3) {
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0..3) {
                                val n = segs.indexOfFirst { SIGN_POS[it.sign] == (r to c) }
                                if (n < 0) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    val s = segs[n]
                                    val on = n == i
                                    val corner by animateDpAsState(if (on) 26.dp else 14.dp, tween(300), label = "board-r")
                                    val shape = RoundedCornerShape(corner)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(shape)
                                            .background(if (on) ink else if (n < i) AppTheme.ChipBackgroundSelected else AppTheme.ChipBackground)
                                            .then(if (s.running && !on) Modifier.border(2.dp, ink, shape) else Modifier)
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                                play = false
                                                index = n
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${n + 1}",
                                            modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 6.dp),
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
                                    }
                                }
                            }
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize(0.49f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(AppTheme.CardBackground)
                        .padding(7.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        seg.label,
                        style = JyotishTypeScale.Meta.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(seg.range, style = JyotishTypeScale.Meta.copy(fontSize = 11.sp), color = AppTheme.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(seg.length, style = JyotishTypeScale.Meta.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium), color = ink, maxLines = 1)
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(ink)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { play = !play }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(if (play) StringKeyDashaViz.PAUSE else StringKeyDashaViz.PLAY),
                            style = JyotishTypeScale.Meta.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                            color = paper,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        AnimatedContent(
            targetState = seg,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(120)) },
            contentKey = { it.key },
            label = "board-subs"
        ) { s -> DashaPeriodList(s.subs, s.days) }
    }
}

// ---------------------------------------------------------------------------
// Drig: chord diagram of Jaimini sign aspects
// ---------------------------------------------------------------------------

/** Movable signs see fixed ones but the next; fixed see movable but the previous; duals see duals. */
fun jaiminiAspects(i: Int): List<Int> {
    val kind = i % 3
    val out = ArrayList<Int>()
    for (j in 0 until 12) {
        if (j == i) continue
        val jk = j % 3
        if (kind == 0 && jk == 1 && j != (i + 1) % 12) out.add(j)
        if (kind == 1 && jk == 0 && j != (i + 11) % 12) out.add(j)
        if (kind == 2 && jk == 2) out.add(j)
    }
    return out
}

@OptIn(ExperimentalLayoutApi::class)
/** [signNames] are the twelve localized names, Aries first. [chips] are the sign periods in dasha order. */
@Composable
fun DashaChordSection(
    chips: List<DashaSeg>,
    signNames: List<String>,
    currentSign: Int,
    occupants: (Int) -> String,
    modifier: Modifier = Modifier
) {
    if (signNames.size < 12) return
    var sel by rememberSaveable(currentSign) { mutableIntStateOf(currentSign.coerceIn(0, 11)) }
    val sees = jaiminiAspects(sel)
    val seenBy = (0 until 12).filter { jaiminiAspects(it).contains(sel) }
    val ink = vizInk()
    val paper = vizPaper()
    val chip = AppTheme.ChipBackground
    val card = AppTheme.CardBackground
    val muted = AppTheme.TextMuted
    val line = AppTheme.BorderColor
    val measurer = rememberTextMeasurer()
    val kinds = listOf(
        stringResource(StringKeyDashaViz.MOVABLE),
        stringResource(StringKeyDashaViz.FIXED),
        stringResource(StringKeyDashaViz.DUAL)
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            chips.forEach { s ->
                val on = s.sign == sel
                val shape = CircleShape
                Row(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (on) ink else chip)
                        .then(if (s.running && !on) Modifier.border(2.dp, ink, shape) else Modifier)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (s.sign >= 0) sel = s.sign }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(s.label.take(3), style = JyotishTypeScale.Meta.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium), color = if (on) paper else ink, maxLines = 1)
                    Spacer(Modifier.width(4.dp))
                    Text("${s.years.toInt()}", style = JyotishTypeScale.Meta.copy(fontSize = 11.sp), color = (if (on) paper else ink).copy(alpha = 0.6f), maxLines = 1)
                }
            }
        }
        DashaVizCard(padding = 7.dp) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .align(Alignment.CenterHorizontally)
                    .aspectRatio(1f)
                    .pointerInput(Unit) {
                        detectTapGestures { p ->
                            val k = size.width / 320f
                            var best = -1
                            var bestD = 30f * k
                            for (i in 0 until 12) {
                                val q = polar(size.width / 2f, size.height / 2f, 112f * k, i * 30f)
                                val d = kotlin.math.hypot((q.x - p.x).toDouble(), (q.y - p.y).toDouble()).toFloat()
                                if (d < bestD) {
                                    bestD = d
                                    best = i
                                }
                            }
                            if (best >= 0) sel = best
                        }
                    }
            ) {
                val k = size.width / 320f
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = 112f * k
                drawCircle(line, radius = r, center = c, style = Stroke(1.dp.toPx()))
                sees.forEach { j ->
                    val a = polar(c.x, c.y, r, sel * 30f)
                    val b = polar(c.x, c.y, r, j * 30f)
                    val path = Path().apply {
                        moveTo(a.x, a.y)
                        quadraticTo(c.x, c.y, b.x, b.y)
                    }
                    drawPath(path, ink, style = Stroke(1.6f * k * 1.5f))
                }
                for (i in 0 until 12) {
                    val p = polar(c.x, c.y, r, i * 30f)
                    val lp = polar(c.x, c.y, r + 28f * k, i * 30f)
                    val on = i == sel
                    val hit = sees.contains(i)
                    val rad = (if (on) 17f else 13f) * k
                    drawCircle(if (on) ink else if (hit) card else chip, radius = rad, center = p, style = Fill)
                    if (hit) drawCircle(ink, radius = rad, center = p, style = Stroke(2f * k))
                    val t = measurer.measure(signNames[i].take(2), TextStyle(fontSize = ((if (on) 11f else 10f) * k).toSp(), fontWeight = FontWeight.SemiBold))
                    drawText(t, color = if (on) paper else ink, topLeft = Offset(p.x - t.size.width / 2f, p.y - t.size.height / 2f))
                    val occ = occupants(i)
                    if (occ.isNotEmpty()) {
                        val o = measurer.measure(occ, TextStyle(fontSize = (9f * k).toSp()))
                        drawText(o, color = muted, topLeft = Offset(lp.x - o.size.width / 2f, lp.y - o.size.height / 2f))
                    }
                }
                val name = measurer.measure(signNames[sel], TextStyle(fontSize = (20f * k).toSp(), fontWeight = FontWeight.SemiBold))
                drawText(name, color = ink, topLeft = Offset(c.x - name.size.width / 2f, c.y - 6f * k - name.size.height))
                val kind = measurer.measure(kinds[sel % 3], TextStyle(fontSize = (12f * k).toSp()))
                drawText(kind, color = muted, topLeft = Offset(c.x - kind.size.width / 2f, c.y + 6f * k))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(stringResource(StringKeyDashaViz.SEES) to sees, stringResource(StringKeyDashaViz.SEEN_BY) to seenBy).forEach { (k, list) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(chip)
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DashaVizLabel(k)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        list.forEach { j ->
                            Text(
                                signNames[j].take(3),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(card)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { sel = j }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                                color = ink,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sudarshana: three wheels, one age spoke
// ---------------------------------------------------------------------------

/** [baseSigns] are the lagna, moon and sun signs (0 = Aries). [occupants] returns abbreviation and benefic flag per planet in a sign. */
@Composable
fun DashaWheelsSection(
    baseSigns: List<Int>,
    signNames: List<String>,
    initialAge: Int,
    occupants: (Int) -> List<Triple<String, String, Boolean>>,
    modifier: Modifier = Modifier,
    onAgeChange: ((Int) -> Unit)? = null,
    showReading: Boolean = true
) {
    if (baseSigns.size < 3 || signNames.size < 12) return
    var localAge by rememberSaveable(initialAge) { mutableIntStateOf(initialAge.coerceIn(0, 95)) }
    val age = if (onAgeChange != null) initialAge.coerceIn(0, 95) else localAge
    val setAge: (Int) -> Unit = { v -> if (onAgeChange != null) onAgeChange(v) else localAge = v }
    val h = age % 12
    val ink = vizInk()
    val paper = vizPaper()
    val chip = AppTheme.ChipBackground
    val muted = AppTheme.TextMuted
    val measurer = rememberTextMeasurer()
    val names = listOf(
        stringResource(StringKeyDashaViz.LAGNA),
        stringResource(StringKeyDashaViz.MOON),
        stringResource(StringKeyDashaViz.SUN)
    )
    val radii = listOf(112f to 150f, 74f to 110f, 36f to 72f)
    val pos = AppTheme.SuccessColor
    val neg = AppTheme.ErrorColor

    data class Reading(val name: String, val sign: Int, val occ: List<Triple<String, String, Boolean>>, val net: Int)
    val reading = (0 until 3).map { r ->
        val sign = (baseSigns[r] + h) % 12
        val occ = occupants(sign)
        val good = occ.count { it.third }
        Reading(names[r], sign, occ, good - (occ.size - good))
    }
    val score = reading.sumOf { it.net }
    val ageLabel = stringResource(StringKeyDashaViz.AGE).uppercase()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DashaVizCard(padding = 7.dp) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .align(Alignment.CenterHorizontally)
                    .aspectRatio(1f)
            ) {
                val k = size.width / 320f
                val c = Offset(size.width / 2f, size.height / 2f)
                for (ri in 0 until 3) {
                    val (r0, r1) = radii[ri]
                    for (i in 0 until 12) {
                        val a0 = i * 30f
                        val on = i == h
                        val sign = (baseSigns[ri] + i) % 12
                        drawPath(ringPath(c, r0 * k, r1 * k, a0 + 0.6f, a0 + 29.4f), if (on) ink else chip)
                        val mid = polar(c.x, c.y, (r0 + r1) / 2f * k, a0 + 15f)
                        val occ = occupants(sign)
                        val t = measurer.measure(signNames[sign].take(3), TextStyle(fontSize = ((if (r1 > 100f) 10f else 9f) * k).toSp(), fontWeight = FontWeight.SemiBold))
                        val ty = if (occ.isNotEmpty()) mid.y - 4f * k else mid.y
                        drawText(t, color = if (on) paper else ink, topLeft = Offset(mid.x - t.size.width / 2f, ty - t.size.height / 2f))
                        if (occ.isNotEmpty()) {
                            val o = measurer.measure(occ.joinToString("") { it.first }.take(6), TextStyle(fontSize = (8f * k).toSp()))
                            drawText(o, color = if (on) paper else muted, topLeft = Offset(mid.x - o.size.width / 2f, mid.y + 7f * k - o.size.height / 2f))
                        }
                    }
                }
                val big = measurer.measure("$age", TextStyle(fontSize = (22f * k).toSp(), fontWeight = FontWeight.SemiBold))
                drawText(big, color = ink, topLeft = Offset(c.x - big.size.width / 2f, c.y - 2f * k - big.size.height / 2f))
                val small = measurer.measure(ageLabel, TextStyle(fontSize = (9f * k).toSp()))
                drawText(small, color = muted, topLeft = Offset(c.x - small.size.width / 2f, c.y + 15f * k - small.size.height / 2f))
            }
            Row(Modifier.fillMaxWidth().padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
                StepButton("-") { setAge(max(0, age - 1)) }
                DashaSlider(
                    value = age.toFloat(),
                    range = 0f..95f,
                    onChange = { setAge(it.roundToInt()) },
                    modifier = Modifier.weight(1f).padding(horizontal = 7.dp)
                )
                StepButton("+") { setAge(min(95, age + 1)) }
            }
        }
        if (showReading) DashaVizCard(padding = 0.dp) {
            reading.forEachIndexed { i, r ->
                val verdict = when {
                    r.occ.isEmpty() -> StringKeyDashaViz.NEUTRAL
                    r.net > 0 -> StringKeyDashaViz.SUPPORTIVE
                    r.net < 0 -> StringKeyDashaViz.TESTING
                    else -> StringKeyDashaViz.MIXED
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.name, modifier = Modifier.width(56.dp), style = JyotishTypeScale.Meta.copy(fontSize = 11.sp), color = muted, maxLines = 1)
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(StringKeyDashaViz.HOUSE_N, h + 1, signNames[r.sign]),
                            style = JyotishTypeScale.Meta.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                            color = ink,
                            maxLines = 1
                        )
                        Text(
                            if (r.occ.isEmpty()) stringResource(StringKeyDashaViz.EMPTY) else r.occ.joinToString(", ") { it.second },
                            style = JyotishTypeScale.Meta.copy(fontSize = 10.sp),
                            color = muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val fg = if (r.net > 0) pos else if (r.net < 0) neg else ink
                    Text(
                        stringResource(verdict),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (r.net > 0) pos.copy(alpha = 0.14f) else if (r.net < 0) neg.copy(alpha = 0.14f) else chip)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                        color = fg,
                        maxLines = 1
                    )
                }
                if (i < 2) Box(Modifier.fillMaxWidth().height(JyotishTokens.HairlineWidth).background(AppTheme.BorderColor))
            }
        }
        if (showReading) Text(
            stringResource(if (score > 0) StringKeyDashaViz.YEAR_SUPPORTIVE else if (score < 0) StringKeyDashaViz.YEAR_TESTING else StringKeyDashaViz.YEAR_STEADY),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (score > 0) pos.copy(alpha = 0.14f) else if (score < 0) neg.copy(alpha = 0.14f) else chip)
                .padding(13.dp),
            style = JyotishTypeScale.Meta.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            color = ink
        )
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(AppTheme.ChipBackground)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = JyotishTypeScale.Meta.copy(fontSize = 15.5.sp), color = AppTheme.TextPrimary)
    }
}

/** Slider drawn in the ink and chip colours of the gallery. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashaSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val ink = vizInk()
    Slider(
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = onChange,
        valueRange = range,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = ink,
            activeTrackColor = ink,
            inactiveTrackColor = AppTheme.ChipBackground,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent
        )
    )
}

// ---------------------------------------------------------------------------
// Vimshottari: time-travel slider, life band, drill-down ladder
// ---------------------------------------------------------------------------

/** [mahas] carry antars in [DashaSeg.subs], which carry pratyantars. Days are epoch days. */
@Composable
fun DashaTimeTravelSection(
    mahas: List<DashaSeg>,
    birthDay: Long,
    todayDay: Long,
    formatDay: (Long) -> String,
    modifier: Modifier = Modifier
) {
    if (mahas.isEmpty()) return
    val endDay = mahas.last().endDay
    val curMaha = mahas.indexOfFirst { todayDay >= it.startDay && todayDay < it.endDay }.coerceAtLeast(0)
    var t by rememberSaveable(mahas.size, todayDay) { mutableFloatStateOf(todayDay.toFloat()) }
    var mi by rememberSaveable(mahas.size, todayDay) { mutableIntStateOf(curMaha) }
    var ai by rememberSaveable(mahas.size, todayDay) { mutableIntStateOf(-1) }
    val ink = vizInk()
    val paper = vizPaper()

    fun within(list: List<DashaSeg>, day: Float): DashaSeg? =
        list.firstOrNull { day >= it.startDay && day < it.endDay } ?: list.firstOrNull()

    val maha = mahas[mi.coerceIn(0, mahas.lastIndex)]
    val antar = if (ai >= 0) maha.subs.getOrNull(ai) else null
    val tm = within(mahas, t)
    val ta = tm?.subs?.let { within(it, t) }
    val tp = ta?.subs?.let { within(it, t) }
    val tiles = listOfNotNull(tm, ta, tp)
    val levels = listOf(StringKeyDashaViz.MAHA, StringKeyDashaViz.ANTAR, StringKeyDashaViz.PRATYANTAR)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DashaVizCard(padding = 13.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatDay(t.toLong()),
                    style = JyotishTypeScale.Meta.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                    color = ink,
                    maxLines = 1
                )
                Text(
                    stringResource(StringKeyDashaViz.TODAY),
                    modifier = Modifier
                        .height(29.dp)
                        .clip(CircleShape)
                        .background(AppTheme.ChipBackground)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            t = todayDay.toFloat()
                            mi = curMaha
                            ai = -1
                        }
                        .padding(horizontal = 13.dp, vertical = 6.dp),
                    style = JyotishTypeScale.Meta.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    color = ink,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                tiles.forEachIndexed { i, s ->
                    val first = i == 0
                    val last = i == tiles.lastIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(
                                RoundedCornerShape(
                                    topStart = if (first) 20.dp else 8.dp, topEnd = if (last) 20.dp else 8.dp,
                                    bottomEnd = if (last) 20.dp else 8.dp, bottomStart = if (first) 20.dp else 8.dp
                                )
                            )
                            .background(AppTheme.ChipBackground)
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (s.planet != null) PixelPlanet(planet = s.planet, size = 27.dp, color = ink)
                        Text(s.label, style = JyotishTypeScale.Meta.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(levels[i]), style = JyotishTypeScale.Meta.copy(fontSize = 10.sp), color = AppTheme.TextMuted, maxLines = 1)
                    }
                }
            }
            DashaSlider(
                value = t,
                range = birthDay.toFloat()..endDay.toFloat(),
                onChange = { t = it },
                modifier = Modifier.padding(top = 7.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDay(birthDay), style = JyotishTypeScale.Meta.copy(fontSize = 10.sp), color = AppTheme.TextMuted, maxLines = 1)
                Text(formatDay(endDay), style = JyotishTypeScale.Meta.copy(fontSize = 10.sp), color = AppTheme.TextMuted, maxLines = 1)
            }
        }

        DashaVizLabel(stringResource(StringKeyDashaViz.LIFE))
        Row(Modifier.fillMaxWidth().height(68.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            mahas.forEachIndexed { i, m ->
                val on = i == mi
                val run = todayDay >= m.startDay && todayDay < m.endDay
                val corner by animateDpAsState(if (on) 18.dp else 10.dp, tween(260), label = "life-r")
                val span = max(1L, m.endDay - max(m.startDay, birthDay)).toFloat()
                Box(
                    modifier = Modifier
                        .weight(span)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(corner))
                        .background(if (on) ink else AppTheme.ChipBackground)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            mi = i
                            ai = -1
                            t = max(m.startDay, birthDay).toFloat()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (m.planet != null) PixelPlanet(planet = m.planet, size = 22.dp, color = if (on) paper else ink)
                        Text(
                            m.label.take(3),
                            style = JyotishTypeScale.Meta.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                            color = if (on) paper else ink,
                            maxLines = 1
                        )
                    }
                    if (run) {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp)
                                .width(20.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (on) paper else ink)
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(StringKeyDashaViz.ANTARS_OF, maha.label),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (antar == null) ink else AppTheme.ChipBackground)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { ai = -1 }
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                style = JyotishTypeScale.Meta.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                color = if (antar == null) paper else ink,
                maxLines = 1
            )
            if (antar != null) {
                Text(
                    stringResource(StringKeyDashaViz.PRATYANTARS_OF, antar.label),
                    modifier = Modifier.clip(CircleShape).background(ink).padding(horizontal = 13.dp, vertical = 7.dp),
                    style = JyotishTypeScale.Meta.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    color = paper,
                    maxLines = 1
                )
            }
        }

        AnimatedContent(
            targetState = mi to ai,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(120)) },
            label = "time-rows"
        ) { (m, a) ->
            val parent = mahas[m.coerceIn(0, mahas.lastIndex)]
            val sub = if (a >= 0) parent.subs.getOrNull(a) else null
            if (sub != null) {
                DashaPeriodList(sub.subs, sub.days)
            } else {
                DashaPeriodList(parent.subs, parent.days, onPick = { picked -> ai = parent.subs.indexOf(picked) })
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sandhi: junction radar with a time slider
// ---------------------------------------------------------------------------

/** A junction between two periods; [windowDays] is how far either side of it the change is felt. */
data class DashaJunction(
    val day: Float,
    val major: Boolean,
    val from: Planet?,
    val to: Planet?,
    val fromLabel: String,
    val toLabel: String,
    val windowDays: Float,
    val dateLabel: String,
    val levelLabel: String
)

@Composable
fun DashaRadarSection(
    junctions: List<DashaJunction>,
    todayDay: Float,
    loDay: Float,
    hiDay: Float,
    modifier: Modifier = Modifier
) {
    if (junctions.isEmpty()) return
    var t by rememberSaveable(todayDay) { mutableFloatStateOf(todayDay) }
    val ink = vizInk()
    val neg = AppTheme.ErrorColor
    val warn = AppTheme.WarningColor
    val upcoming = junctions.filter { it.day > t - it.windowDays }.take(5)
    val active = junctions.firstOrNull { abs(it.day - t) <= it.windowDays }
    val next = junctions.firstOrNull { it.day >= t } ?: junctions.last()
    val shown = active ?: next
    val strength = if (active != null) 1f - abs(active.day - t) / active.windowDays else 0f
    val animatedStrength by animateDpAsState((strength * 100f).dp, tween(300), label = "radar-strength")

    @Composable
    fun whenText(days: Float): String {
        val d = abs(days)
        return if (d >= 60f) stringResource(StringKeyDashaViz.MONTHS_N, (d / 30f).roundToInt())
        else stringResource(StringKeyDashaViz.DAYS_N, d.roundToInt())
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        val tint by animateColorAsState(if (active != null) neg.copy(alpha = 0.14f) else Color.Transparent, tween(300), label = "radar-tint")
        DashaVizCard(padding = 0.dp) {
            Column(Modifier.fillMaxWidth().background(tint).padding(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                        if (shown.from != null) PixelPlanet(planet = shown.from, size = 31.dp, color = ink)
                        if (shown.to != null) PixelPlanet(planet = shown.to, size = 31.dp, color = ink)
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${shown.fromLabel} - ${shown.toLabel}",
                            style = JyotishTypeScale.Meta.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${shown.levelLabel}, ${shown.dateLabel}",
                            style = JyotishTypeScale.Meta.copy(fontSize = 11.sp),
                            color = AppTheme.TextSecondary,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(9.dp))
                val delta = if (active != null) active.day - t else next.day - t
                Text(
                    (if (delta < 0f) "-" else "") + whenText(delta),
                    style = JyotishTypeScale.Meta.copy(fontSize = 23.5.sp, fontWeight = FontWeight.SemiBold),
                    color = ink,
                    maxLines = 1
                )
                Spacer(Modifier.height(9.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(AppTheme.ChipBackground)) {
                    Box(Modifier.fillMaxWidth((animatedStrength.value / 100f).coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(neg))
                }
            }
        }

        DashaVizLabel(stringResource(StringKeyDashaViz.TIME_TRAVEL))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(47.dp)
                .clip(RoundedCornerShape(JyotishTokens.CardCornerRadius))
                .background(AppTheme.CardBackground)
                .border(JyotishTokens.HairlineWidth, AppTheme.BorderColor, RoundedCornerShape(JyotishTokens.CardCornerRadius))
        ) {
            Canvas(Modifier.matchParentSize()) {
                val span = (hiDay - loDay).coerceAtLeast(1f)
                junctions.filter { it.day > loDay && it.day < hiDay }.forEach { e ->
                    val x0 = (e.day - e.windowDays - loDay) / span * size.width
                    val w = e.windowDays * 2f / span * size.width
                    val c = if (e.major) neg else warn
                    drawRect(c.copy(alpha = 0.14f), topLeft = Offset(x0, 0f), size = androidx.compose.ui.geometry.Size(w, size.height))
                    drawRect(c, topLeft = Offset(x0 + w / 2f - 1.dp.toPx(), 0f), size = androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height))
                }
                val x = (t - loDay) / span * size.width
                drawRect(ink, topLeft = Offset(x - 1.dp.toPx(), 0f), size = androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height))
            }
        }
        DashaSlider(value = t, range = loDay..hiDay, onChange = { t = it })

        if (upcoming.isNotEmpty()) {
            DashaVizCard(padding = 0.dp) {
                upcoming.forEachIndexed { i, e ->
                    val c = if (e.major) neg else warn
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { t = e.day - e.windowDays * 0.4f }
                            .padding(horizontal = 13.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                            if (e.from != null) PixelPlanet(planet = e.from, size = 23.dp, color = ink)
                            if (e.to != null) PixelPlanet(planet = e.to, size = 23.dp, color = ink)
                        }
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${e.fromLabel} - ${e.toLabel}", style = JyotishTypeScale.Meta.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(e.dateLabel, style = JyotishTypeScale.Meta.copy(fontSize = 10.sp), color = AppTheme.TextMuted, maxLines = 1)
                        }
                        Text(
                            e.levelLabel,
                            modifier = Modifier.clip(CircleShape).background(c.copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 4.dp),
                            style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                            color = c,
                            maxLines = 1
                        )
                    }
                    if (i < upcoming.lastIndex) Box(Modifier.fillMaxWidth().height(JyotishTokens.HairlineWidth).background(AppTheme.BorderColor))
                }
            }
        }
    }
}
