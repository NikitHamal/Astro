package com.jyotish.sakha.ui.screen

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyWisdom
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.components.dasha.DashaPageHeader
import com.jyotish.sakha.ui.components.wisdom.DrawnCard
import com.jyotish.sakha.ui.components.wisdom.WisdomDraw
import com.jyotish.sakha.ui.components.wisdom.WisdomQuotes
import com.jyotish.sakha.ui.components.wisdom.WisdomStore
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.displayCaps
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val N = 9
private const val CARD_W = 190
private const val CARD_H = 266
private const val STAGE_H = 332
private const val DECK_SCALE = 0.8f
private val Lift = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val Overshoot = CubicBezierEasing(0.3f, 1.35f, 0.5f, 1f)

private enum class Phase { Idle, Shuffling, Drawing, Shown, Returning }

/**
 * Draw a card. The deck is riffled twice and cut, then the top card lifts and flips where it lies. The
 * line of wisdom that belongs to the card's nakshatra, graha or rashi is typed beneath it. Today's draw
 * is remembered, so the screen reopens on the card already turned and the home screen can show its line.
 */
@Composable
fun DrawCardScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val language = LocalLanguage.current
    val scope = rememberCoroutineScope()
    val px = LocalDensity.current.density
    val ink = AppTheme.TextPrimary
    val paper = AppTheme.ScreenBackground
    val shape = RoundedCornerShape(20.dp)
    val saved = remember { WisdomStore.read(context) }

    val split = remember { Animatable(0f) }
    val cut = remember { Animatable(0f) }
    val lift = remember { Animatable(if (saved != null) 1f else 0f) }
    val flip = remember { Animatable(if (saved != null) 180f else 0f) }
    val burst = remember { Animatable(0f) }
    var phase by remember { mutableStateOf(if (saved != null) Phase.Shown else Phase.Idle) }
    var pick by remember { mutableIntStateOf(saved?.nakshatra ?: 0) }
    var quote by remember { mutableIntStateOf(saved?.quote ?: 0) }
    val line = WisdomQuotes.all[quote]
    var typed by remember { mutableStateOf(if (saved != null) line.text else "") }
    val nak = Nakshatra.entries[pick]
    val busy = phase == Phase.Shuffling || phase == Phase.Drawing || phase == Phase.Returning

    LaunchedEffect(phase, quote) {
        if (phase == Phase.Shown && typed != line.text) {
            typed = ""
            for (i in 1..line.text.length) {
                typed = line.text.take(i)
                delay(14)
            }
        }
    }

    fun ritual() {
        if (busy) return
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
            val drawnIndex = (Math.random() * Nakshatra.entries.size).toInt()
            pick = drawnIndex
            quote = WisdomDraw.pickQuote(Nakshatra.entries[drawnIndex])
            phase = Phase.Drawing
            launch { lift.animateTo(1f, tween(560, easing = Lift)) }
            delay(200)
            flip.animateTo(180f, tween(620, easing = Overshoot))
            phase = Phase.Shown
            WisdomStore.save(context, DrawnCard(pick, quote, WisdomStore.today()))
            burst.snapTo(0f)
            burst.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        DashaPageHeader(title = stringResource(StringKeyWisdom.DRAW), onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(STAGE_H.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button
                    ) { ritual() },
                contentAlignment = Alignment.Center
            ) {
                for (k in 0 until N) {
                    val top = k == N - 1
                    val side = if (k % 2 == 0) -1f else 1f
                    val drawn = top && (phase == Phase.Drawing || phase == Phase.Shown || phase == Phase.Returning)
                    Box(
                        modifier = Modifier
                            .size(CARD_W.dp, CARD_H.dp)
                            .graphicsLayer {
                                val s = split.value
                                val c = cut.value
                                val lf = if (drawn) lift.value else 0f
                                translationX = (side * s * 44f + (if (k >= N / 2) c * 52f else 0f)) * px
                                translationY = (-k * 1.1f + (if (top) -c * 34f else 0f) - lf * 6f) * px
                                rotationZ = sin(k * 12.9898f) * 1.7f + side * s * 5f
                                val sc = DECK_SCALE + (1f - DECK_SCALE) * lf
                                scaleX = sc
                                scaleY = sc
                                rotationY = if (drawn) flip.value else 0f
                                cameraDistance = 16f * px
                            }
                            .clip(shape)
                    ) {
                        if (drawn && flip.value > 90f) {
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
                        for (i in 0 until 12) {
                            val a = i / 12f * 2f * PI.toFloat()
                            val d = (CARD_H / 2f + 12f + b * 46f) * px
                            drawCircle(
                                ink.copy(alpha = (1f - b) * 0.9f),
                                radius = (3.2f - 2f * b) * px,
                                center = Offset(center.x + cos(a) * d * 0.62f, center.y + sin(a) * d * 0.62f)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 150.dp)
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (phase == Phase.Shown) {
                    Text(
                        text = typed,
                        style = JyotishTypeScale.Voice.copy(fontSize = 22.sp, lineHeight = 30.sp),
                        color = ink,
                        textAlign = TextAlign.Center
                    )
                    if (typed.length >= line.text.length) {
                        Text(
                            text = displayCaps(line.tag),
                            style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp),
                            color = AppTheme.TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .height(54.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(if (busy) ink.copy(alpha = 0.45f) else ink)
                .clickable(
                    enabled = !busy,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button
                ) { ritual() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(if (phase == Phase.Idle) StringKeyWisdom.DRAW else StringKeyWisdom.DRAW_AGAIN),
                style = JyotishTypeScale.Meta.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = paper
            )
        }
    }
}

@Composable
private fun CardBack(ink: Color, paper: Color) {
    Box(Modifier.fillMaxSize().background(ink)) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            drawRoundRect(paper.copy(alpha = 0.25f), cornerRadius = CornerRadius(14.dp.toPx()), style = Stroke(1.dp.toPx()))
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
            drawArc(paper, 0f, 180f, true, topLeft = Offset(c.x - 17f * u, c.y - 9f * u), size = Size(34f * u, 34f * u))
        }
    }
}

@Composable
private fun CardFront(nak: Nakshatra, language: Language, ink: Color) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.CardBackground)
            .border(1.dp, AppTheme.BorderColor, shape)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(Modifier.fillMaxWidth()) {
            Text(
                "%02d".format(nak.number),
                style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = AppTheme.TextMuted,
                modifier = Modifier.align(Alignment.CenterStart)
            )
            Text(
                "27",
                style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = AppTheme.TextMuted,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
            val tick = AppTheme.BorderColor
            Canvas(Modifier.fillMaxSize()) {
                val u = size.minDimension / 120f
                for (i in 0 until 27) {
                    val a = i / 27f * 2f * PI.toFloat() - PI.toFloat() / 2f
                    val on = i == nak.number - 1
                    val r1 = if (on) 46f else 50f
                    drawLine(
                        if (on) ink else tick,
                        Offset(center.x + cos(a) * r1 * u, center.y + sin(a) * r1 * u),
                        Offset(center.x + cos(a) * 56f * u, center.y + sin(a) * 56f * u),
                        strokeWidth = (if (on) 3f else 1.6f) * u,
                        cap = StrokeCap.Round
                    )
                }
            }
            PixelPlanet(planet = nak.ruler, size = 64.dp, color = ink)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = nak.getLocalizedName(language),
                style = JyotishTypeScale.Meta.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${nak.ruler.getLocalizedName(language)} / ${nak.pada1Sign.getLocalizedName(language)}",
                style = JyotishTypeScale.Meta.copy(fontSize = 11.sp),
                color = AppTheme.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
