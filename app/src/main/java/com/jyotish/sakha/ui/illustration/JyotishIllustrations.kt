package com.jyotish.sakha.ui.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.theme.AppTheme
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The JyotishSakha illustration library.
 *
 * Every piece of decorative art in the app is drawn here, as geometry, in one shared
 * 100x100 coordinate space. That buys a few things a folder of PNGs or SVGs would not:
 * the art is resolution-independent, it recolours itself for light and dark without a
 * second copy, it animates, and it costs the APK nothing.
 *
 * Adding art: add a case to [JyotishArt], add a `private fun DrawScope.drawXxx(...)`,
 * wire it into the `when` in [JyotishIllustration]. Nothing else in the app needs to know.
 *
 * Usage from any screen or component:
 * ```
 * JyotishIllustration(JyotishArt.EmptyChart, sizeDp = 140.dp)
 * ```
 */
enum class JyotishArt {
    // --- Chart and sky -------------------------------------------------------
    NatalChart,
    ZodiacWheel,
    PlanetaryOrbit,
    NakshatraField,
    ConstellationLink,
    MoonPhases,
    Eclipse,

    // --- Time ----------------------------------------------------------------
    DashaTimeline,
    TransitArc,
    Hourglass,
    SunriseHorizon,

    // --- Ritual and remedy ---------------------------------------------------
    Lotus,
    Diya,
    Mandala,
    Yantra,
    Kalasha,
    Gemstone,
    Surya,

    // --- Journey and relationship -------------------------------------------
    Compatibility,
    Compass,
    MountainPath,
    Manuscript,

    // --- States --------------------------------------------------------------
    AiSpark,
    EmptyChart,
    SearchSky,
    Offline
}

/**
 * Four roles, not four colours. [line] carries the drawing, [soft] the secondary
 * structure, [accent] the single thing the eye should land on, and [fill] must match
 * whatever sits behind the illustration — some art punches holes through itself with it.
 */
@Immutable
data class IllustrationPalette(
    val line: Color,
    val soft: Color,
    val accent: Color,
    val fill: Color
)

@Composable
fun rememberIllustrationPalette(
    line: Color = AppTheme.current.TextPrimary,
    accent: Color = AppTheme.current.AccentPrimary,
    fill: Color = AppTheme.current.ScreenBackground
): IllustrationPalette = remember(line, accent, fill) {
    IllustrationPalette(
        line = line.copy(alpha = 0.82f),
        soft = line.copy(alpha = 0.26f),
        accent = accent,
        fill = fill
    )
}

/**
 * Draws [art] at [sizeDp] square.
 *
 * One Canvas, one `when`. The animation values are hoisted above the draw lambda so that
 * every illustration shares the same clock and no piece of art has to know how to animate.
 */
@Composable
fun JyotishIllustration(
    art: JyotishArt,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 120.dp,
    palette: IllustrationPalette = rememberIllustrationPalette(),
    strokeScale: Float = 1f
) {
    val breath = rememberBreath()
    val spin = rememberSpin()
    val phase = rememberPhase()
    val drift = rememberDrift()
    val reveal = rememberReveal(art)

    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val u = min(size.width, size.height) / 100f
            val c = center
            val w = 1.4f * u * strokeScale
            val ctx = ArtContext(u, c, w, palette, breath, spin, phase, drift, reveal)
            when (art) {
                JyotishArt.NatalChart -> drawNatalChart(ctx)
                JyotishArt.ZodiacWheel -> drawZodiacWheel(ctx)
                JyotishArt.PlanetaryOrbit -> drawPlanetaryOrbit(ctx)
                JyotishArt.NakshatraField -> drawNakshatraField(ctx)
                JyotishArt.ConstellationLink -> drawConstellationLink(ctx)
                JyotishArt.MoonPhases -> drawMoonPhases(ctx)
                JyotishArt.Eclipse -> drawEclipse(ctx)
                JyotishArt.DashaTimeline -> drawDashaTimeline(ctx)
                JyotishArt.TransitArc -> drawTransitArc(ctx)
                JyotishArt.Hourglass -> drawHourglass(ctx)
                JyotishArt.SunriseHorizon -> drawSunriseHorizon(ctx)
                JyotishArt.Lotus -> drawLotus(ctx)
                JyotishArt.Diya -> drawDiya(ctx)
                JyotishArt.Mandala -> drawMandala(ctx)
                JyotishArt.Yantra -> drawYantra(ctx)
                JyotishArt.Kalasha -> drawKalasha(ctx)
                JyotishArt.Gemstone -> drawGemstone(ctx)
                JyotishArt.Surya -> drawSurya(ctx)
                JyotishArt.Compatibility -> drawCompatibility(ctx)
                JyotishArt.Compass -> drawCompass(ctx)
                JyotishArt.MountainPath -> drawMountainPath(ctx)
                JyotishArt.Manuscript -> drawManuscript(ctx)
                JyotishArt.AiSpark -> drawAiSpark(ctx)
                JyotishArt.EmptyChart -> drawEmptyChart(ctx)
                JyotishArt.SearchSky -> drawSearchSky(ctx)
                JyotishArt.Offline -> drawOffline(ctx)
            }
        }
    }
}

// ============================================================================
// Drawing context and shared geometry helpers
// ============================================================================

/**
 * `u` is one unit of the shared 100x100 space. Every illustration is authored against
 * it, so art composed at 48.dp and at 240.dp is the same drawing.
 */
private class ArtContext(
    val u: Float,
    val c: Offset,
    val w: Float,
    val p: IllustrationPalette,
    val breath: Float,
    val spin: Float,
    val phase: Float,
    val drift: Float,
    val reveal: Float
)

private val DEG: Float = (Math.PI / 180.0).toFloat()

private fun polar(c: Offset, r: Float, degrees: Float): Offset =
    Offset(c.x + r * cos(degrees * DEG), c.y + r * sin(degrees * DEG))

private fun DrawScope.ring(c: Offset, r: Float, color: Color, w: Float) {
    drawCircle(color = color, radius = r, center = c, style = Stroke(width = w))
}

private fun DrawScope.bindu(c: Offset, r: Float, color: Color) {
    drawCircle(color = color, radius = r, center = c)
}

private fun DrawScope.edge(a: Offset, b: Offset, color: Color, w: Float) {
    drawLine(color = color, start = a, end = b, strokeWidth = w, cap = StrokeCap.Round)
}

private fun strokeOf(w: Float) =
    Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round)

private fun dashedStroke(w: Float, on: Float, off: Float, phase: Float = 0f) = Stroke(
    width = w,
    cap = StrokeCap.Round,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(on, off), phase)
)

/**
 * A four-pointed Vedic sparkle — concave diamond, not a star polygon.
 * Shared with the mascot, which uses it for the same "a good thing happened" beat.
 */
internal fun sparklePath(c: Offset, r: Float): Path = Path().apply {
    val waist = r * 0.24f
    moveTo(c.x, c.y - r)
    quadraticTo(c.x + waist, c.y - waist, c.x + r, c.y)
    quadraticTo(c.x + waist, c.y + waist, c.x, c.y + r)
    quadraticTo(c.x - waist, c.y + waist, c.x - r, c.y)
    quadraticTo(c.x - waist, c.y - waist, c.x, c.y - r)
    close()
}

// ============================================================================
// Chart and sky
// ============================================================================

/** North Indian kundali: outer square, both diagonals, inner diamond. Draws itself on. */
private fun DrawScope.drawNatalChart(ctx: ArtContext) = with(ctx) {
    val half = 36f * u
    val l = c.x - half
    val t = c.y - half
    val r = c.x + half
    val b = c.y + half

    val frame = Path().apply {
        moveTo(l, t); lineTo(r, t); lineTo(r, b); lineTo(l, b); close()
    }
    drawPath(frame, p.line, alpha = reveal, style = strokeOf(w))

    // Diagonals and diamond arrive after the frame so the reveal reads as construction.
    val inner = ((reveal - 0.35f) / 0.65f).coerceIn(0f, 1f)
    if (inner > 0f) {
        edge(Offset(l, t), Offset(r, b), p.soft.copy(alpha = p.soft.alpha * inner), w)
        edge(Offset(r, t), Offset(l, b), p.soft.copy(alpha = p.soft.alpha * inner), w)
        val diamond = Path().apply {
            moveTo(c.x, t); lineTo(r, c.y); lineTo(c.x, b); lineTo(l, c.y); close()
        }
        drawPath(diamond, p.line, alpha = inner, style = strokeOf(w))
    }
    if (reveal > 0.9f) bindu(c, 2.6f * u * breath, p.accent)
}

/** Twelve rashi sectors between two rings, turning slowly. */
private fun DrawScope.drawZodiacWheel(ctx: ArtContext) = with(ctx) {
    val outer = 40f * u
    val inner = 27f * u
    ring(c, outer, p.line, w)
    ring(c, inner, p.soft, w)
    rotate(degrees = spin, pivot = c) {
        for (i in 0 until 12) {
            val angle = i * 30f
            edge(polar(c, inner, angle), polar(c, outer, angle), p.soft, w * 0.8f)
            bindu(polar(c, (inner + outer) / 2f, angle + 15f), 1.6f * u, p.soft)
        }
        bindu(polar(c, (inner + outer) / 2f, 15f), 2.6f * u, p.accent)
    }
    ring(c, 8f * u * breath, p.accent.copy(alpha = 0.5f), w * 0.8f)
}

/** A central luminary with three grahas on elliptical orbits. */
private fun DrawScope.drawPlanetaryOrbit(ctx: ArtContext) = with(ctx) {
    val radii = floatArrayOf(18f, 28f, 38f)
    val speeds = floatArrayOf(2.6f, 1.6f, 1f)
    val tilts = floatArrayOf(-18f, 12f, -6f)
    radii.forEachIndexed { i, rx ->
        val rr = rx * u
        rotate(degrees = tilts[i], pivot = c) {
            drawOval(
                color = p.soft,
                topLeft = Offset(c.x - rr, c.y - rr * 0.62f),
                size = Size(rr * 2f, rr * 1.24f),
                style = Stroke(width = w * 0.8f)
            )
        }
        val angle = spin * speeds[i] + i * 120f
        rotate(degrees = tilts[i], pivot = c) {
            val at = Offset(c.x + rr * cos(angle * DEG), c.y + rr * 0.62f * sin(angle * DEG))
            bindu(at, (2.4f - i * 0.3f) * u, if (i == 1) p.accent else p.line)
        }
    }
    bindu(c, 6.5f * u * breath, p.line)
    ring(c, 9.5f * u, p.soft, w * 0.7f)
}

/** Scattered stars of varying magnitude, two of them sparkling. */
private fun DrawScope.drawNakshatraField(ctx: ArtContext) = with(ctx) {
    val stars = arrayOf(
        floatArrayOf(22f, 26f, 2.2f), floatArrayOf(48f, 16f, 1.4f),
        floatArrayOf(72f, 30f, 2.6f), floatArrayOf(34f, 50f, 1.6f),
        floatArrayOf(62f, 56f, 2.0f), floatArrayOf(18f, 70f, 1.5f),
        floatArrayOf(45f, 78f, 2.4f), floatArrayOf(80f, 68f, 1.4f),
        floatArrayOf(88f, 46f, 1.8f)
    )
    stars.forEachIndexed { i, s ->
        val at = Offset(s[0] * u, s[1] * u + drift * u * 0.25f * (if (i % 2 == 0) 1f else -1f))
        bindu(at, s[2] * u, if (i == 2) p.accent else p.line.copy(alpha = 0.55f))
    }
    drawPath(sparklePath(Offset(72f * u, 30f * u), 9f * u * breath), p.accent, alpha = 0.55f)
    drawPath(sparklePath(Offset(45f * u, 78f * u), 6f * u), p.soft)
}

/** Six nodes linked into an asterism; the links draw on in sequence. */
private fun DrawScope.drawConstellationLink(ctx: ArtContext) = with(ctx) {
    val nodes = arrayOf(
        Offset(20f * u, 68f * u), Offset(34f * u, 40f * u), Offset(52f * u, 52f * u),
        Offset(66f * u, 24f * u), Offset(80f * u, 46f * u), Offset(62f * u, 76f * u)
    )
    val segments = nodes.size - 1
    for (i in 0 until segments) {
        val segmentProgress = (reveal * segments - i).coerceIn(0f, 1f)
        if (segmentProgress <= 0f) continue
        val a = nodes[i]
        val b = nodes[i + 1]
        edge(a, Offset(a.x + (b.x - a.x) * segmentProgress, a.y + (b.y - a.y) * segmentProgress), p.soft, w)
    }
    nodes.forEachIndexed { i, n ->
        val visible = (reveal * segments - i + 1f).coerceIn(0f, 1f)
        if (visible <= 0f) return@forEachIndexed
        bindu(n, (if (i == 3) 3.2f else 2.2f) * u * visible, if (i == 3) p.accent else p.line)
    }
}

/** Five tithi moons. The dark part is punched out with the background colour. */
private fun DrawScope.drawMoonPhases(ctx: ArtContext) = with(ctx) {
    val r = 8.5f * u
    val lit = floatArrayOf(0.05f, 0.35f, 0.5f, 0.78f, 1f)
    for (i in 0 until 5) {
        val at = Offset((14f + i * 18f) * u, c.y)
        drawCircle(p.line.copy(alpha = 0.7f), r, at)
        if (lit[i] < 1f) {
            // Shifting a background-coloured disc across the moon carves the terminator.
            val shift = r * 2f * (1f - lit[i])
            drawCircle(p.fill, r, Offset(at.x - shift, at.y))
        }
        ring(at, r, p.soft, w * 0.7f)
    }
    bindu(Offset((14f + 4 * 18f) * u, c.y - 14f * u), 1.8f * u * breath, p.accent)
}

/** Grahana: a luminary occulted, corona flaring. */
private fun DrawScope.drawEclipse(ctx: ArtContext) = with(ctx) {
    val r = 26f * u
    for (i in 0 until 16) {
        val a = i * 22.5f + spin * 0.2f
        val len = if (i % 2 == 0) 13f else 8f
        edge(polar(c, r + 4f * u, a), polar(c, r + (4f + len) * u * breath, a), p.soft, w * 0.8f)
    }
    drawCircle(p.accent.copy(alpha = 0.85f), r, c)
    drawCircle(p.fill, r * 0.94f, Offset(c.x + 6f * u, c.y - 4f * u))
    ring(c, r, p.line, w * 0.8f)
}

// ============================================================================
// Time
// ============================================================================

/** A mahadasha ribbon: unequal segments, the current one marked. */
private fun DrawScope.drawDashaTimeline(ctx: ArtContext) = with(ctx) {
    val spans = floatArrayOf(10f, 16f, 7f, 20f, 13f, 12f)
    val total = spans.sum()
    val left = 10f * u
    val width = 80f * u
    val y = c.y
    var x = left
    spans.forEachIndexed { i, span ->
        val segment = width * (span / total)
        val current = i == 3
        edge(
            Offset(x + 1f * u, y), Offset(x + segment - 1f * u, y),
            if (current) p.accent else p.soft,
            if (current) w * 2.6f else w * 1.6f
        )
        edge(Offset(x, y - 6f * u), Offset(x, y + 6f * u), p.soft, w * 0.7f)
        if (current) {
            val marker = Offset(x + segment * 0.55f, y)
            bindu(marker, 3.4f * u * breath, p.accent)
            drawCircle(p.fill, 1.4f * u, marker)
        }
        x += segment
    }
    edge(Offset(x, y - 6f * u), Offset(x, y + 6f * u), p.soft, w * 0.7f)
}

/** A graha travelling a dashed arc across the natal sky. */
private fun DrawScope.drawTransitArc(ctx: ArtContext) = with(ctx) {
    val r = 34f * u
    val arcTopLeft = Offset(c.x - r, c.y - r + 8f * u)
    drawArc(
        color = p.soft,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = Size(r * 2f, r * 2f),
        style = dashedStroke(w, 3f * u, 4f * u, -phase * 7f * u)
    )
    val travel = 200f + 140f * ((phase * 2f) % 1f)
    val at = polar(Offset(c.x, c.y + 8f * u), r, travel)
    bindu(at, 3.4f * u, p.accent)
    ring(at, 6.5f * u * breath, p.accent.copy(alpha = 0.35f), w * 0.7f)
    bindu(Offset(c.x, c.y + 8f * u), 5f * u, p.line)
    edge(Offset(c.x - 30f * u, c.y + 30f * u), Offset(c.x + 30f * u, c.y + 30f * u), p.soft, w * 0.7f)
}

/** Kala: sand crossing the waist, one grain at a time. */
private fun DrawScope.drawHourglass(ctx: ArtContext) = with(ctx) {
    val halfW = 22f * u
    val halfH = 30f * u
    val body = Path().apply {
        moveTo(c.x - halfW, c.y - halfH)
        lineTo(c.x + halfW, c.y - halfH)
        lineTo(c.x + 2f * u, c.y)
        lineTo(c.x + halfW, c.y + halfH)
        lineTo(c.x - halfW, c.y + halfH)
        lineTo(c.x - 2f * u, c.y)
        close()
    }
    drawPath(body, p.line, style = strokeOf(w))
    edge(Offset(c.x - halfW - 4f * u, c.y - halfH), Offset(c.x + halfW + 4f * u, c.y - halfH), p.line, w * 1.2f)
    edge(Offset(c.x - halfW - 4f * u, c.y + halfH), Offset(c.x + halfW + 4f * u, c.y + halfH), p.line, w * 1.2f)

    val upper = Path().apply {
        val fill = halfH * 0.5f
        moveTo(c.x - halfW * 0.62f, c.y - fill)
        lineTo(c.x + halfW * 0.62f, c.y - fill)
        lineTo(c.x + 2f * u, c.y - 1f * u)
        lineTo(c.x - 2f * u, c.y - 1f * u)
        close()
    }
    drawPath(upper, p.soft)
    drawPath(
        Path().apply {
            moveTo(c.x - halfW * 0.7f, c.y + halfH - 1f * u)
            lineTo(c.x + halfW * 0.7f, c.y + halfH - 1f * u)
            lineTo(c.x + 2f * u, c.y + halfH * 0.45f)
            lineTo(c.x - 2f * u, c.y + halfH * 0.45f)
            close()
        },
        p.accent.copy(alpha = 0.55f)
    )
    bindu(Offset(c.x, c.y + halfH * phase * 0.8f), 1.5f * u, p.accent)
}

/** Suryodaya: the disc breaking the horizon. */
private fun DrawScope.drawSunriseHorizon(ctx: ArtContext) = with(ctx) {
    val horizon = c.y + 16f * u
    val sunCenter = Offset(c.x, horizon - 2f * u + drift * u * 0.4f)
    val r = 16f * u
    for (i in 0 until 9) {
        val a = 180f + i * 22.5f
        edge(polar(sunCenter, r + 4f * u, a), polar(sunCenter, r + (4f + 9f * breath) * u, a), p.soft, w * 0.8f)
    }
    drawArc(
        color = p.accent.copy(alpha = 0.75f),
        startAngle = 180f, sweepAngle = 180f, useCenter = true,
        topLeft = Offset(sunCenter.x - r, sunCenter.y - r),
        size = Size(r * 2f, r * 2f)
    )
    edge(Offset(10f * u, horizon), Offset(90f * u, horizon), p.line, w * 1.2f)
    edge(Offset(18f * u, horizon + 9f * u), Offset(44f * u, horizon + 9f * u), p.soft, w * 0.7f)
    edge(Offset(54f * u, horizon + 16f * u), Offset(82f * u, horizon + 16f * u), p.soft, w * 0.7f)
}

// ============================================================================
// Ritual and remedy
// ============================================================================

/** Ashtadala padma — eight petals around a bindu. */
private fun DrawScope.drawLotus(ctx: ArtContext) = with(ctx) {
    val petal = 34f * u * (0.94f + 0.06f * breath)
    for (i in 0 until 8) {
        val a = i * 45f
        val tip = polar(c, petal, a)
        val leftWing = polar(c, petal * 0.52f, a - 26f)
        val rightWing = polar(c, petal * 0.52f, a + 26f)
        val path = Path().apply {
            moveTo(c.x, c.y)
            quadraticTo(leftWing.x, leftWing.y, tip.x, tip.y)
            quadraticTo(rightWing.x, rightWing.y, c.x, c.y)
            close()
        }
        drawPath(path, if (i % 2 == 0) p.line else p.soft, style = strokeOf(w * 0.9f))
    }
    ring(c, 9f * u, p.line, w)
    bindu(c, 4f * u, p.accent)
}

/** A lit diya. The flame is the only thing in the app that flickers off-beat. */
private fun DrawScope.drawDiya(ctx: ArtContext) = with(ctx) {
    val bowlY = c.y + 18f * u
    val bowl = Path().apply {
        moveTo(c.x - 28f * u, bowlY)
        quadraticTo(c.x, bowlY + 24f * u, c.x + 28f * u, bowlY)
        close()
    }
    drawPath(bowl, p.soft)
    drawPath(bowl, p.line, style = strokeOf(w))
    edge(Offset(c.x - 28f * u, bowlY), Offset(c.x + 28f * u, bowlY), p.line, w)

    // Wick pinched out at the lip, as a real diya is.
    edge(Offset(c.x + 20f * u, bowlY), Offset(c.x + 30f * u, bowlY - 4f * u), p.line, w)

    val flameH = 26f * u * breath
    val flame = Path().apply {
        moveTo(c.x, bowlY - 4f * u - flameH)
        quadraticTo(c.x + 10f * u, bowlY - flameH * 0.45f, c.x, bowlY - 3f * u)
        quadraticTo(c.x - 10f * u, bowlY - flameH * 0.45f, c.x, bowlY - 4f * u - flameH)
        close()
    }
    drawPath(flame, p.accent.copy(alpha = 0.9f))
    drawCircle(p.accent.copy(alpha = 0.16f), 20f * u * breath, Offset(c.x, bowlY - 12f * u))
}

/** Concentric rings, radial ticks and a petal course. */
private fun DrawScope.drawMandala(ctx: ArtContext) = with(ctx) {
    ring(c, 42f * u, p.soft, w * 0.7f)
    ring(c, 34f * u, p.line, w)
    ring(c, 20f * u, p.soft, w * 0.8f)
    rotate(degrees = -spin * 0.5f, pivot = c) {
        for (i in 0 until 24) {
            val a = i * 15f
            edge(polar(c, 34f * u, a), polar(c, 40f * u, a), p.soft, w * 0.6f)
        }
    }
    rotate(degrees = spin * 0.3f, pivot = c) {
        for (i in 0 until 6) {
            val a = i * 60f
            val tip = polar(c, 30f * u, a)
            val l = polar(c, 16f * u, a - 30f)
            val r = polar(c, 16f * u, a + 30f)
            drawPath(
                Path().apply {
                    moveTo(c.x, c.y)
                    quadraticTo(l.x, l.y, tip.x, tip.y)
                    quadraticTo(r.x, r.y, c.x, c.y)
                    close()
                },
                p.soft, style = strokeOf(w * 0.7f)
            )
        }
    }
    bindu(c, 4.5f * u * breath, p.accent)
}

/** Sri-yantra reading: gated square, interlocking trikonas, central bindu. */
private fun DrawScope.drawYantra(ctx: ArtContext) = with(ctx) {
    val half = 38f * u
    drawPath(
        Path().apply {
            moveTo(c.x - half, c.y - half); lineTo(c.x + half, c.y - half)
            lineTo(c.x + half, c.y + half); lineTo(c.x - half, c.y + half); close()
        },
        p.soft, style = strokeOf(w)
    )
    // Four gates.
    val gate = 9f * u
    edge(Offset(c.x - gate, c.y - half), Offset(c.x + gate, c.y - half - gate), p.soft, w * 0.7f)
    edge(Offset(c.x - gate, c.y + half), Offset(c.x + gate, c.y + half + gate), p.soft, w * 0.7f)

    val up = Path().apply {
        moveTo(c.x, c.y - 30f * u)
        lineTo(c.x + 26f * u, c.y + 16f * u)
        lineTo(c.x - 26f * u, c.y + 16f * u)
        close()
    }
    val down = Path().apply {
        moveTo(c.x, c.y + 30f * u)
        lineTo(c.x + 26f * u, c.y - 16f * u)
        lineTo(c.x - 26f * u, c.y - 16f * u)
        close()
    }
    drawPath(up, p.line, style = strokeOf(w))
    drawPath(down, p.line, style = strokeOf(w))
    ring(c, 12f * u, p.soft, w * 0.7f)
    bindu(c, 3.4f * u * breath, p.accent)
}

/** Purna kalasha — pot, coconut, mango leaves. */
private fun DrawScope.drawKalasha(ctx: ArtContext) = with(ctx) {
    val baseY = c.y + 34f * u
    val neckY = c.y - 2f * u
    val pot = Path().apply {
        moveTo(c.x - 16f * u, neckY)
        quadraticTo(c.x - 34f * u, neckY + 20f * u, c.x - 14f * u, baseY)
        lineTo(c.x + 14f * u, baseY)
        quadraticTo(c.x + 34f * u, neckY + 20f * u, c.x + 16f * u, neckY)
        close()
    }
    drawPath(pot, p.soft)
    drawPath(pot, p.line, style = strokeOf(w))
    edge(Offset(c.x - 20f * u, neckY), Offset(c.x + 20f * u, neckY), p.line, w * 1.3f)
    edge(Offset(c.x - 18f * u, baseY), Offset(c.x + 18f * u, baseY), p.line, w * 1.3f)

    for (i in -1..1) {
        val tip = Offset(c.x + i * 15f * u, neckY - 20f * u - (if (i == 0) 4f * u else 0f))
        drawPath(
            Path().apply {
                moveTo(c.x + i * 5f * u, neckY)
                quadraticTo(tip.x - 6f * u, (neckY + tip.y) / 2f, tip.x, tip.y)
                quadraticTo(tip.x + 6f * u, (neckY + tip.y) / 2f, c.x + i * 5f * u, neckY)
                close()
            },
            p.soft, style = strokeOf(w * 0.8f)
        )
    }
    bindu(Offset(c.x, neckY - 26f * u + drift * u * 0.2f), 7f * u * breath, p.accent.copy(alpha = 0.8f))
}

/** A faceted ratna. */
private fun DrawScope.drawGemstone(ctx: ArtContext) = with(ctx) {
    val top = c.y - 24f * u
    val shoulder = c.y - 6f * u
    val tip = c.y + 32f * u
    val hw = 28f * u
    val body = Path().apply {
        moveTo(c.x - hw * 0.55f, top); lineTo(c.x + hw * 0.55f, top)
        lineTo(c.x + hw, shoulder); lineTo(c.x, tip); lineTo(c.x - hw, shoulder); close()
    }
    drawPath(body, p.accent.copy(alpha = 0.18f))
    drawPath(body, p.line, style = strokeOf(w))
    edge(Offset(c.x - hw, shoulder), Offset(c.x + hw, shoulder), p.soft, w * 0.8f)
    edge(Offset(c.x - hw * 0.55f, top), Offset(c.x - hw * 0.28f, shoulder), p.soft, w * 0.7f)
    edge(Offset(c.x + hw * 0.55f, top), Offset(c.x + hw * 0.28f, shoulder), p.soft, w * 0.7f)
    edge(Offset(c.x - hw * 0.28f, shoulder), Offset(c.x, tip), p.soft, w * 0.7f)
    edge(Offset(c.x + hw * 0.28f, shoulder), Offset(c.x, tip), p.soft, w * 0.7f)
    drawPath(sparklePath(Offset(c.x - 14f * u, c.y - 2f * u), 7f * u * breath), p.accent.copy(alpha = 0.7f))
}

/** Surya with alternating rays. */
private fun DrawScope.drawSurya(ctx: ArtContext) = with(ctx) {
    val r = 20f * u
    rotate(degrees = spin * 0.25f, pivot = c) {
        for (i in 0 until 16) {
            val a = i * 22.5f
            val len = if (i % 2 == 0) 16f else 9f
            edge(polar(c, r + 5f * u, a), polar(c, r + (5f + len) * u * breath, a), p.soft, w * 0.9f)
        }
    }
    drawCircle(p.accent.copy(alpha = 0.16f), r, c)
    ring(c, r, p.line, w * 1.2f)
    ring(c, r * 0.55f, p.soft, w * 0.8f)
    bindu(c, 3f * u, p.accent)
}

// ============================================================================
// Journey and relationship
// ============================================================================

/** Two charts meeting — vesica overlap with a spark in the shared field. */
private fun DrawScope.drawCompatibility(ctx: ArtContext) = with(ctx) {
    val r = 24f * u
    val offset = 14f * u
    val a = Offset(c.x - offset, c.y)
    val b = Offset(c.x + offset, c.y)
    drawCircle(p.accent.copy(alpha = 0.10f), r, a)
    drawCircle(p.accent.copy(alpha = 0.10f), r, b)
    ring(a, r, p.line, w)
    ring(b, r, p.soft, w)
    bindu(a, 2.4f * u, p.line)
    bindu(b, 2.4f * u, p.soft)
    drawPath(sparklePath(c, 11f * u * breath), p.accent.copy(alpha = 0.8f))
}

/** Dik: an eight-point compass rose. */
private fun DrawScope.drawCompass(ctx: ArtContext) = with(ctx) {
    ring(c, 38f * u, p.line, w)
    ring(c, 32f * u, p.soft, w * 0.6f)
    for (i in 0 until 8) {
        val a = i * 45f
        val len = if (i % 2 == 0) 8f else 4f
        edge(polar(c, 32f * u, a), polar(c, (32f - len) * u, a), p.soft, w * 0.8f)
    }
    rotate(degrees = drift * 1.5f, pivot = c) {
        drawPath(
            Path().apply {
                moveTo(c.x, c.y - 26f * u); lineTo(c.x + 7f * u, c.y)
                lineTo(c.x, c.y + 26f * u); lineTo(c.x - 7f * u, c.y); close()
            },
            p.soft, style = strokeOf(w * 0.9f)
        )
        drawPath(
            Path().apply {
                moveTo(c.x, c.y - 26f * u); lineTo(c.x + 7f * u, c.y); lineTo(c.x - 7f * u, c.y); close()
            },
            p.accent
        )
    }
    bindu(c, 2.6f * u, p.line)
}

/** The road ahead: peaks, a winding path, a marker at the summit. */
private fun DrawScope.drawMountainPath(ctx: ArtContext) = with(ctx) {
    val baseY = c.y + 30f * u
    drawPath(
        Path().apply {
            moveTo(14f * u, baseY); lineTo(40f * u, c.y - 20f * u); lineTo(64f * u, baseY); close()
        },
        p.soft, style = strokeOf(w)
    )
    drawPath(
        Path().apply {
            moveTo(46f * u, baseY); lineTo(70f * u, c.y - 30f * u); lineTo(92f * u, baseY); close()
        },
        p.line, style = strokeOf(w)
    )
    drawPath(
        Path().apply {
            moveTo(20f * u, baseY)
            quadraticTo(44f * u, baseY - 6f * u, 50f * u, c.y + 4f * u)
            quadraticTo(56f * u, c.y - 14f * u, 70f * u, c.y - 26f * u)
        },
        p.soft, style = dashedStroke(w, 3f * u, 3.5f * u, -phase * 6.5f * u)
    )
    edge(Offset(70f * u, c.y - 30f * u), Offset(70f * u, c.y - 42f * u), p.line, w)
    drawPath(
        Path().apply {
            moveTo(70f * u, c.y - 42f * u)
            lineTo(82f * u, c.y - 38f * u)
            lineTo(70f * u, c.y - 34f * u)
            close()
        },
        p.accent
    )
    edge(Offset(10f * u, baseY), Offset(94f * u, baseY), p.soft, w * 0.7f)
}

/** A palm-leaf manuscript page. */
private fun DrawScope.drawManuscript(ctx: ArtContext) = with(ctx) {
    val halfH = 22f * u
    val leaf = Path().apply {
        moveTo(14f * u, c.y - halfH)
        lineTo(86f * u, c.y - halfH)
        quadraticTo(94f * u, c.y, 86f * u, c.y + halfH)
        lineTo(14f * u, c.y + halfH)
        quadraticTo(6f * u, c.y, 14f * u, c.y - halfH)
        close()
    }
    drawPath(leaf, p.soft.copy(alpha = 0.18f))
    drawPath(leaf, p.line, style = strokeOf(w))
    for (i in 0 until 4) {
        val y = c.y - 12f * u + i * 8f * u
        val right = if (i == 3) 58f * u else 76f * u
        edge(Offset(22f * u, y), Offset(right, y), p.soft, w * 0.8f)
    }
    ring(Offset(c.x, c.y), 3.2f * u, p.accent, w)
}

// ============================================================================
// States
// ============================================================================

/** The AI astrologer: a spoken reading with a spark of insight. */
private fun DrawScope.drawAiSpark(ctx: ArtContext) = with(ctx) {
    val l = 16f * u
    val r = 84f * u
    val t = c.y - 26f * u
    val b = c.y + 12f * u
    val radius = 10f * u
    val bubble = Path().apply {
        moveTo(l + radius, t)
        lineTo(r - radius, t)
        quadraticTo(r, t, r, t + radius)
        lineTo(r, b - radius)
        quadraticTo(r, b, r - radius, b)
        lineTo(l + 26f * u, b)
        lineTo(l + 16f * u, b + 12f * u)
        lineTo(l + 16f * u, b)
        lineTo(l + radius, b)
        quadraticTo(l, b, l, b - radius)
        lineTo(l, t + radius)
        quadraticTo(l, t, l + radius, t)
        close()
    }
    drawPath(bubble, p.line, style = strokeOf(w))
    edge(Offset(l + 12f * u, t + 13f * u), Offset(r - 24f * u, t + 13f * u), p.soft, w * 0.9f)
    edge(Offset(l + 12f * u, t + 24f * u), Offset(r - 38f * u, t + 24f * u), p.soft, w * 0.9f)
    drawPath(sparklePath(Offset(r - 12f * u, t - 6f * u), 12f * u * breath), p.accent)
    drawPath(sparklePath(Offset(r - 26f * u, t - 16f * u), 5f * u), p.accent.copy(alpha = 0.6f))
    drawPath(sparklePath(Offset(r + 2f * u, t + 12f * u), 4f * u), p.soft)
}

/** No chart yet: the kundali frame sketched but unfilled. */
private fun DrawScope.drawEmptyChart(ctx: ArtContext) = with(ctx) {
    val half = 34f * u
    val dash = dashedStroke(w, 4f * u, 4f * u)
    drawPath(
        Path().apply {
            moveTo(c.x - half, c.y - half); lineTo(c.x + half, c.y - half)
            lineTo(c.x + half, c.y + half); lineTo(c.x - half, c.y + half); close()
        },
        p.soft, style = dash
    )
    drawPath(
        Path().apply {
            moveTo(c.x, c.y - half); lineTo(c.x + half, c.y)
            lineTo(c.x, c.y + half); lineTo(c.x - half, c.y); close()
        },
        p.soft, style = dash
    )
    val plus = 9f * u * breath
    edge(Offset(c.x - plus, c.y), Offset(c.x + plus, c.y), p.accent, w * 1.6f)
    edge(Offset(c.x, c.y - plus), Offset(c.x, c.y + plus), p.accent, w * 1.6f)
}

/** Nothing found: a lens over an empty sky. */
private fun DrawScope.drawSearchSky(ctx: ArtContext) = with(ctx) {
    val lens = Offset(c.x - 6f * u, c.y - 8f * u)
    val r = 26f * u
    drawCircle(p.accent.copy(alpha = 0.07f), r, lens)
    ring(lens, r, p.line, w * 1.3f)
    edge(polar(lens, r, 45f), polar(lens, r + 22f * u, 45f), p.line, w * 2f)
    bindu(Offset(lens.x - 9f * u, lens.y - 6f * u), 2f * u, p.soft)
    bindu(Offset(lens.x + 7f * u, lens.y + 3f * u), 1.5f * u, p.soft)
    drawPath(sparklePath(Offset(lens.x + 2f * u, lens.y - 10f * u), 6f * u * breath), p.accent.copy(alpha = 0.6f))
}

/** No connection: the sky is there, the signal is not. */
private fun DrawScope.drawOffline(ctx: ArtContext) = with(ctx) {
    val baseY = c.y + 14f * u
    val cloud = Path().apply {
        moveTo(26f * u, baseY)
        quadraticTo(14f * u, baseY, 16f * u, baseY - 10f * u)
        quadraticTo(18f * u, baseY - 22f * u, 34f * u, baseY - 20f * u)
        quadraticTo(40f * u, baseY - 34f * u, 56f * u, baseY - 28f * u)
        quadraticTo(70f * u, baseY - 26f * u, 70f * u, baseY - 14f * u)
        quadraticTo(84f * u, baseY - 12f * u, 80f * u, baseY)
        close()
    }
    drawPath(cloud, p.soft.copy(alpha = 0.16f))
    drawPath(cloud, p.line, style = strokeOf(w))
    edge(Offset(28f * u, c.y + 34f * u), Offset(72f * u, c.y - 34f * u), p.accent, w * 1.8f)
    bindu(Offset(36f * u, baseY + 14f * u), 1.6f * u, p.soft)
    bindu(Offset(50f * u, baseY + 20f * u), 1.6f * u, p.soft)
    bindu(Offset(64f * u, baseY + 14f * u), 1.6f * u, p.soft)
}

// ============================================================================
// Convenience wrappers
// ============================================================================

/** Places a small piece of art inline — list rows, card corners, section headers. */
@Composable
fun JyotishGlyph(
    art: JyotishArt,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 36.dp,
    tint: Color = AppTheme.current.TextMuted
) {
    JyotishIllustration(
        art = art,
        modifier = modifier,
        sizeDp = sizeDp,
        palette = IllustrationPalette(
            line = tint,
            soft = tint.copy(alpha = 0.35f),
            accent = tint,
            fill = AppTheme.current.CardBackground
        ),
        strokeScale = 1.3f
    )
}
