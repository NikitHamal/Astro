package com.jyotish.sakha.ui.components.wisdom

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val N = 9
private const val CARD_W = 150
private const val CARD_H = 210
private const val STAGE_H = 316
private const val DECK_SCALE = 0.62f
private val Lift = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val Overshoot = CubicBezierEasing(0.3f, 1.35f, 0.5f, 1f)

private enum class Phase { Idle, Shuffling, Drawing, Shown, Returning }

/**
 * Draw a card. The deck is riffled twice (split, then interleave), cut, and the top card is drawn
 * with a lift, a perspective flip and a ring of sparks. A line of wisdom is typed beneath it.
 * All motion runs on `graphicsLayer` so nothing re-lays out while it plays.
 */
@Composable
fun WisdomCard(modifier: Modifier = Modifier) {
    val language = LocalLanguage.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val ink = AppTheme.TextPrimary
    val paper = AppTheme.ScreenBackground
    val shape = RoundedCornerShape(16.dp)

    val split = remember { Animatable(0f) }
    val cut = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }
    val flip = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    var phase by remember { mutableStateOf(Phase.Idle) }
    var pick by remember { mutableIntStateOf(0) }
    var quote by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    val nak = Nakshatra.entries[pick % Nakshatra.entries.size]
    val line = WisdomQuotes.all[quote % WisdomQuotes.all.size]

    LaunchedEffect(phase, quote) {
        if (phase == Phase.Shown) {
            typed = ""
            for (i in 1..line.text.length) {
                typed = line.text.take(i)
                delay(14)
            }
        }
    }

    fun ritual() {
        if (phase == Phase.Shuffling || phase == Phase.Drawing || phase == Phase.Returning) return
        scope.launch {
            if (phase == Phase.Shown) {
                phase = Phase.Returning
                typed = ""
                burst.snapTo(0f)
                launch { flip.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }
                lift.animateTo(0f, tween(480, easing = FastOutSlowInEasing))
            }
            phase = Phase.Shuffling
            repeat(2) {
                split.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                split.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
            }
            cut.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            cut.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            pick = (Math.random() * Nakshatra.entries.size).toInt()
            quote = (Math.random() * WisdomQuotes.all.size).toInt()
            phase = Phase.Drawing
            launch { lift.animateTo(1f, tween(560, easing = Lift)) }
            delay(200)
            flip.animateTo(180f, tween(620, easing = Overshoot))
            phase = Phase.Shown
            burst.snapTo(0f)
            burst.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AppTheme.CardBackground)
            .border(1.dp, AppTheme.BorderColor, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(STAGE_H.dp), contentAlignment = Alignment.BottomCenter) {
            for (k in 0 until N) {
                val top = k == N - 1
                val side = if (k % 2 == 0) -1f else 1f
                val drawn = top && (phase == Phase.Drawing || phase == Phase.Shown || phase == Phase.Returning)
                Box(
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .size(CARD_W.dp, CARD_H.dp)
                        .graphicsLayer {
                            val s = split.value
                            val c = cut.value
                            val jitter = sin(k * 12.9898f) * 1.7f
                            val lf = if (drawn) lift.value else 0f
                            val homeY = (12f + CARD_H / 2f) - (STAGE_H - 16f - CARD_H / 2f)
                            translationX = (side * s * 38f + (if (k >= N / 2) c * 46f else 0f)) * density
                            translationY = (-k * 1.1f + (if (top) -c * 30f else 0f) + lf * homeY) * density
                            rotationZ = jitter + side * s * 5f
                            val sc = DECK_SCALE + (1f - DECK_SCALE) * lf
                            scaleX = sc
                            scaleY = sc
                            rotationY = if (drawn) flip.value else 0f
                            cameraDistance = 16f * density
                        }
                        .clip(shape)
                ) {
                    val showFront = drawn && flip.value > 90f
                    if (showFront) {
                        Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                            CardFront(nak = nak, language = language, ink = ink)
                        }
                    } else {
                        CardBack(ink = ink, paper = paper)
                    }
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val b = burst.value
                if (b > 0f && b < 1f) {
                    val cc = Offset(size.width / 2f, (12f + CARD_H / 2f) * density)
                    for (i in 0 until 12) {
                        val a = i / 12f * 2f * PI.toFloat()
                        val d = (CARD_H / 2f + 14f + b * 44f) * density
                        drawCircle(ink.copy(alpha = (1f - b) * 0.9f), radius = (3.2f - 2f * b) * density, center = Offset(cc.x + cos(a) * d * 0.78f, cc.y + sin(a) * d * 0.6f))
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 92.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (phase == Phase.Shown) {
                Text(
                    text = typed,
                    style = JyotishTypeScale.Meta.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
                    color = ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                if (typed.length >= line.text.length) {
                    Text(
                        text = line.source.uppercase(),
                        style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp),
                        color = AppTheme.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 7.dp, bottomEnd = 7.dp))
                    .background(ink)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { ritual() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        language == Language.NEPALI && phase == Phase.Idle -> "\u0915\u093E\u0930\u094D\u0921 \u0924\u093E\u0928\u094D\u0928\u0941\u0939\u094B\u0938\u094D"
                        language == Language.NEPALI -> "\u092B\u0947\u0930\u093F \u0924\u093E\u0928\u094D\u0928\u0941\u0939\u094B\u0938\u094D"
                        phase == Phase.Idle -> "Draw a card"
                        else -> "Draw again"
                    },
                    style = JyotishTypeScale.Meta.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    color = paper
                )
            }
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp, topEnd = 22.dp, bottomEnd = 22.dp))
                    .background(AppTheme.ChipBackground)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) { ritual() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CardBack(ink: Color, paper: Color) {
    Box(Modifier.fillMaxSize().background(ink)) {
        Canvas(Modifier.fillMaxSize().padding(7.dp)) {
            drawRoundRect(paper.copy(alpha = 0.25f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()), style = Stroke(1.dp.toPx()))
            val c = center
            val u = size.minDimension / 120f * 0.9f
            for (i in 0 until 27) {
                val a = i / 27f * 2f * PI.toFloat() - PI.toFloat() / 2f
                val big = i % 9 == 0
                drawLine(
                    paper.copy(alpha = if (big) 0.9f else 0.35f),
                    Offset(c.x + cos(a) * 49f * u, c.y + sin(a) * 49f * u),
                    Offset(c.x + cos(a) * 56f * u, c.y + sin(a) * 56f * u),
                    strokeWidth = (if (big) 3f else 1.6f) * u,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(paper.copy(alpha = 0.3f), radius = 38f * u, center = c, style = Stroke(1.2f * u))
            val star = Path().apply {
                moveTo(c.x, c.y - 22f * u)
                quadraticTo(c.x + 1.6f * u, c.y - 15f * u, c.x + 11f * u, c.y - 11f * u)
                quadraticTo(c.x + 1.6f * u, c.y - 7f * u, c.x, c.y)
                quadraticTo(c.x - 1.6f * u, c.y - 7f * u, c.x - 11f * u, c.y - 11f * u)
                quadraticTo(c.x - 1.6f * u, c.y - 15f * u, c.x, c.y - 22f * u)
                close()
            }
            drawPath(star, paper, style = Fill)
            drawArc(paper, 0f, 180f, true, topLeft = Offset(c.x - 17f * u, c.y - 9f * u), size = androidx.compose.ui.geometry.Size(34f * u, 34f * u))
        }
    }
}

@Composable
private fun CardFront(nak: Nakshatra, language: Language, ink: Color) {
    Column(
        modifier = Modifier.fillMaxSize().background(AppTheme.CardBackground).border(1.dp, AppTheme.BorderColor, RoundedCornerShape(16.dp)).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("%02d".format(nak.number), style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = AppTheme.TextMuted)
            Text("27", style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = AppTheme.TextMuted)
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
            val line = AppTheme.BorderColor
            Canvas(Modifier.fillMaxSize()) {
                val u = size.minDimension / 120f
                for (i in 0 until 27) {
                    val a = i / 27f * 2f * PI.toFloat() - PI.toFloat() / 2f
                    val on = i == nak.number - 1
                    val r1 = if (on) 46f else 50f
                    drawLine(
                        if (on) ink else line,
                        Offset(center.x + cos(a) * r1 * u, center.y + sin(a) * r1 * u),
                        Offset(center.x + cos(a) * 56f * u, center.y + sin(a) * 56f * u),
                        strokeWidth = (if (on) 3f else 1.6f) * u,
                        cap = StrokeCap.Round
                    )
                }
            }
            PixelPlanet(planet = nak.ruler, size = 52.dp, color = ink)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = nak.getLocalizedName(language),
                style = JyotishTypeScale.Meta.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${nak.ruler.getLocalizedName(language)} / ${nak.deity}",
                style = JyotishTypeScale.Meta.copy(fontSize = 10.sp),
                color = AppTheme.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
