package com.jyotish.sakha.ui.illustration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Sakha — the app's companion.
 *
 * The name means "friend", and that is the whole brief: a small monoline figure who sits
 * beside the reading rather than performing it. Drawn in the same 100x100 space and the
 * same hairline weight as [JyotishIllustration], so a mascot and an illustration can share
 * a card without one shouting over the other.
 *
 * Poses exist to give a screen an emotional register it would otherwise have to find in
 * copy. Use [SakhaPose.Namaste] on arrival, [SakhaPose.Consulting] while the app thinks,
 * [SakhaPose.Resting] when there is nothing to show, and so on.
 */
enum class SakhaPose {
    /** Hands joined. Greetings, onboarding, empty-but-welcoming states. */
    Namaste,

    /** One hand raised, head tilted. Loading, reasoning, "let me look". */
    Consulting,

    /** Pointing outward. Tips, callouts, drawing the eye to an action. */
    Guiding,

    /** Seated, eyes closed. Meditation, remedies, calm confirmation. */
    Meditating,

    /** Arms up. Completion, a good match, a finished chart. */
    Rejoicing,

    /** Holding a leaf-page. Reports, readings, long-form content. */
    Reading,

    /** Curled, asleep. Nothing scheduled, no notifications, empty history. */
    Resting,

    /** Shrugging beside a broken line. Errors and dead ends. */
    Puzzled
}

@Composable
fun SakhaMascot(
    pose: SakhaPose,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 140.dp,
    palette: IllustrationPalette = rememberIllustrationPalette()
) {
    val breath = rememberBreath(periodMillis = 3600, from = 0.985f, to = 1.015f, label = "sakha_breath")
    val drift = rememberDrift(distance = 2.5f, label = "sakha_drift")
    val phase = rememberPhase(label = "sakha_phase")

    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val u = min(size.width, size.height) / 100f
            val w = 1.5f * u
            val body = SakhaBody(u, w, palette, breath, drift, phase)
            when (pose) {
                SakhaPose.Namaste -> drawNamaste(body)
                SakhaPose.Consulting -> drawConsulting(body)
                SakhaPose.Guiding -> drawGuiding(body)
                SakhaPose.Meditating -> drawMeditating(body)
                SakhaPose.Rejoicing -> drawRejoicing(body)
                SakhaPose.Reading -> drawReading(body)
                SakhaPose.Resting -> drawResting(body)
                SakhaPose.Puzzled -> drawPuzzled(body)
            }
        }
    }
}

// ============================================================================
// Shared anatomy
// ============================================================================

/**
 * Sakha is always built from the same parts in the same places. Poses only change the
 * arms, the eyes and what sits in the space around the figure — never the proportions,
 * which is what keeps the character recognisable across screens.
 */
private class SakhaBody(
    val u: Float,
    val w: Float,
    val p: IllustrationPalette,
    val breath: Float,
    val drift: Float,
    val phase: Float
) {
    val headCenter = Offset(50f * u, 36f * u)
    val headRadius = 15f * u
    val shoulderY = 54f * u
    val hemY = 86f * u
}

private enum class Eyes { Open, Closed, Soft }

/** Head, shikha, tilak and eyes. Every pose starts here. */
private fun DrawScope.drawHead(b: SakhaBody, eyes: Eyes, tiltDegrees: Float = 0f) = with(b) {
    rotate(degrees = tiltDegrees, pivot = headCenter) {
        // Shikha — the topknot that reads as "this one studies the sky".
        drawLine(
            color = p.line,
            start = Offset(headCenter.x, headCenter.y - headRadius),
            end = Offset(headCenter.x, headCenter.y - headRadius - 7f * u),
            strokeWidth = w
        )
        drawCircle(p.accent, 3.6f * u * breath, Offset(headCenter.x, headCenter.y - headRadius - 9f * u))

        drawCircle(p.fill, headRadius, headCenter)
        drawCircle(p.line, headRadius, headCenter, style = Stroke(w))

        // Tilak.
        drawLine(
            color = p.accent,
            start = Offset(headCenter.x, headCenter.y - 9f * u),
            end = Offset(headCenter.x, headCenter.y - 4f * u),
            strokeWidth = w * 1.2f
        )

        val eyeY = headCenter.y + 1f * u
        val eyeDx = 5.5f * u
        when (eyes) {
            Eyes.Open -> {
                drawCircle(p.line, 1.8f * u, Offset(headCenter.x - eyeDx, eyeY))
                drawCircle(p.line, 1.8f * u, Offset(headCenter.x + eyeDx, eyeY))
            }
            Eyes.Closed -> {
                closedEye(Offset(headCenter.x - eyeDx, eyeY), 3f * u, p.line, w)
                closedEye(Offset(headCenter.x + eyeDx, eyeY), 3f * u, p.line, w)
            }
            Eyes.Soft -> {
                drawCircle(p.line, 1.8f * u, Offset(headCenter.x - eyeDx, eyeY))
                closedEye(Offset(headCenter.x + eyeDx, eyeY), 3f * u, p.line, w)
            }
        }

        // A small mouth, barely there. Sakha is calm, not cheerful.
        drawArc(
            color = p.soft,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(headCenter.x - 4f * u, headCenter.y + 4f * u),
            size = Size(8f * u, 5f * u),
            style = Stroke(w * 0.9f)
        )
    }
}

private fun DrawScope.closedEye(at: Offset, r: Float, color: Color, w: Float) {
    drawArc(
        color = color,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(at.x - r, at.y - r * 0.7f),
        size = Size(r * 2f, r * 1.4f),
        style = Stroke(w)
    )
}

/** The robe. [hemWidth] narrows for seated poses. */
private fun DrawScope.drawRobe(b: SakhaBody, hemWidth: Float = 24f, seated: Boolean = false) = with(b) {
    val hem = hemWidth * u
    val robe = Path().apply {
        moveTo(headCenter.x - 11f * u, shoulderY)
        quadraticTo(headCenter.x - hem, (shoulderY + hemY) / 2f, headCenter.x - hem, hemY)
        lineTo(headCenter.x + hem, hemY)
        quadraticTo(headCenter.x + hem, (shoulderY + hemY) / 2f, headCenter.x + 11f * u, shoulderY)
        close()
    }
    drawPath(robe, p.soft.copy(alpha = 0.16f))
    drawPath(robe, p.line, style = Stroke(w))
    // Sash.
    drawLine(
        color = p.soft,
        start = Offset(headCenter.x - 14f * u, shoulderY + 14f * u),
        end = Offset(headCenter.x + 14f * u, shoulderY + 10f * u),
        strokeWidth = w * 0.9f
    )
    if (seated) {
        drawLine(
            color = p.line,
            start = Offset(headCenter.x - hem, hemY),
            end = Offset(headCenter.x + hem, hemY),
            strokeWidth = w * 1.2f
        )
    }
}

/** An arm as a single curved stroke from shoulder to hand, plus the hand. */
private fun DrawScope.drawArm(b: SakhaBody, shoulder: Offset, elbow: Offset, hand: Offset) = with(b) {
    drawPath(
        Path().apply {
            moveTo(shoulder.x, shoulder.y)
            quadraticTo(elbow.x, elbow.y, hand.x, hand.y)
        },
        p.line,
        style = Stroke(
            width = w,
            cap = StrokeCap.Round
        )
    )
    drawCircle(p.line, 2.6f * u, hand)
}

private fun SakhaBody.leftShoulder() = Offset(headCenter.x - 10f * u, shoulderY + 3f * u)
private fun SakhaBody.rightShoulder() = Offset(headCenter.x + 10f * u, shoulderY + 3f * u)

// ============================================================================
// Poses
// ============================================================================

private fun DrawScope.drawNamaste(b: SakhaBody) = with(b) {
    drawRobe(b)
    val hands = Offset(headCenter.x, shoulderY + 14f * u)
    drawArm(b, leftShoulder(), Offset(headCenter.x - 18f * u, shoulderY + 16f * u), hands)
    drawArm(b, rightShoulder(), Offset(headCenter.x + 18f * u, shoulderY + 16f * u), hands)
    drawHead(b, Eyes.Closed)
    drawPath(sparklePath(Offset(headCenter.x + 26f * u, headCenter.y - 14f * u), 6f * u * breath), p.accent.copy(alpha = 0.65f))
}

private fun DrawScope.drawConsulting(b: SakhaBody) = with(b) {
    drawRobe(b)
    drawArm(b, leftShoulder(), Offset(headCenter.x - 22f * u, shoulderY + 18f * u), Offset(headCenter.x - 14f * u, hemY - 8f * u))
    // Raised hand, as if weighing something in the air.
    drawArm(b, rightShoulder(), Offset(headCenter.x + 24f * u, shoulderY), Offset(headCenter.x + 22f * u, headCenter.y - 6f * u + drift * u))
    drawHead(b, Eyes.Soft, tiltDegrees = -7f)
    // Three thinking bindus that fill in turn.
    for (i in 0 until 3) {
        val on = ((phase * 3f).toInt() % 3) >= i
        drawCircle(
            if (on) p.accent else p.soft,
            1.8f * u,
            Offset(headCenter.x + (30f + i * 7f) * u, headCenter.y - 20f * u)
        )
    }
}

private fun DrawScope.drawGuiding(b: SakhaBody) = with(b) {
    drawRobe(b)
    drawArm(b, leftShoulder(), Offset(headCenter.x - 20f * u, shoulderY + 18f * u), Offset(headCenter.x - 13f * u, hemY - 10f * u))
    drawArm(b, rightShoulder(), Offset(headCenter.x + 24f * u, shoulderY + 4f * u), Offset(headCenter.x + 34f * u, shoulderY - 4f * u))
    drawHead(b, Eyes.Open, tiltDegrees = 5f)
    // The thing being pointed at.
    val target = Offset(headCenter.x + 40f * u + drift * u, shoulderY - 8f * u)
    drawCircle(p.accent.copy(alpha = 0.18f), 7f * u * breath, target)
    drawCircle(p.accent, 2.6f * u, target)
}

private fun DrawScope.drawMeditating(b: SakhaBody) = with(b) {
    // A wider, grounded hem reads as padmasana without drawing legs.
    drawRobe(b, hemWidth = 30f, seated = true)
    drawArm(b, leftShoulder(), Offset(headCenter.x - 22f * u, shoulderY + 20f * u), Offset(headCenter.x - 24f * u, hemY - 6f * u))
    drawArm(b, rightShoulder(), Offset(headCenter.x + 22f * u, shoulderY + 20f * u), Offset(headCenter.x + 24f * u, hemY - 6f * u))
    drawHead(b, Eyes.Closed)
    // Halo.
    drawCircle(
        p.accent.copy(alpha = 0.30f),
        headRadius + 8f * u * breath,
        headCenter,
        style = Stroke(w * 0.8f)
    )
}

private fun DrawScope.drawRejoicing(b: SakhaBody) = with(b) {
    drawRobe(b)
    drawArm(b, leftShoulder(), Offset(headCenter.x - 26f * u, shoulderY - 8f * u), Offset(headCenter.x - 30f * u, headCenter.y - 14f * u))
    drawArm(b, rightShoulder(), Offset(headCenter.x + 26f * u, shoulderY - 8f * u), Offset(headCenter.x + 30f * u, headCenter.y - 14f * u))
    drawHead(b, Eyes.Closed)
    drawPath(sparklePath(Offset(headCenter.x - 30f * u, headCenter.y - 26f * u), 7f * u * breath), p.accent)
    drawPath(sparklePath(Offset(headCenter.x + 30f * u, headCenter.y - 28f * u), 5f * u), p.accent.copy(alpha = 0.7f))
    drawPath(sparklePath(Offset(headCenter.x, headCenter.y - 34f * u), 4f * u), p.soft)
}

private fun DrawScope.drawReading(b: SakhaBody) = with(b) {
    drawRobe(b)
    val pageTop = shoulderY + 8f * u
    val pageBottom = pageTop + 22f * u
    val page = Path().apply {
        moveTo(headCenter.x - 20f * u, pageTop)
        lineTo(headCenter.x + 20f * u, pageTop)
        quadraticTo(headCenter.x + 24f * u, (pageTop + pageBottom) / 2f, headCenter.x + 20f * u, pageBottom)
        lineTo(headCenter.x - 20f * u, pageBottom)
        quadraticTo(headCenter.x - 24f * u, (pageTop + pageBottom) / 2f, headCenter.x - 20f * u, pageTop)
        close()
    }
    drawPath(page, p.fill)
    drawPath(page, p.line, style = Stroke(w))
    for (i in 0 until 3) {
        val y = pageTop + (6f + i * 6f) * u
        drawLine(p.soft, Offset(headCenter.x - 13f * u, y), Offset(headCenter.x + (if (i == 2) 3f else 13f) * u, y), w * 0.8f)
    }
    drawArm(b, leftShoulder(), Offset(headCenter.x - 24f * u, shoulderY + 12f * u), Offset(headCenter.x - 19f * u, pageTop + 6f * u))
    drawArm(b, rightShoulder(), Offset(headCenter.x + 24f * u, shoulderY + 12f * u), Offset(headCenter.x + 19f * u, pageTop + 6f * u))
    drawHead(b, Eyes.Closed, tiltDegrees = 6f)
}

private fun DrawScope.drawResting(b: SakhaBody) = with(b) {
    // Curled: the whole figure sits lower and rounder.
    val restCenter = Offset(headCenter.x, headCenter.y + 22f * u)
    drawCircle(p.soft.copy(alpha = 0.16f), 26f * u, restCenter)
    drawCircle(p.line, 26f * u, restCenter, style = Stroke(w))
    drawHeadAt(b, Offset(restCenter.x - 4f * u, restCenter.y - 16f * u), 12f * u, Eyes.Closed)
    // Three drowsy marks rising and fading.
    for (i in 0 until 3) {
        val t = ((phase + i * 0.33f) % 1f)
        val at = Offset(restCenter.x + (20f + i * 6f) * u, restCenter.y - 20f * u - t * 20f * u)
        drawCircle(p.accent.copy(alpha = (1f - t) * 0.6f), (2.4f - i * 0.4f) * u, at)
    }
}

private fun DrawScope.drawPuzzled(b: SakhaBody) = with(b) {
    drawRobe(b)
    drawArm(b, leftShoulder(), Offset(headCenter.x - 26f * u, shoulderY + 4f * u), Offset(headCenter.x - 26f * u, shoulderY + 16f * u))
    drawArm(b, rightShoulder(), Offset(headCenter.x + 26f * u, shoulderY + 4f * u), Offset(headCenter.x + 26f * u, shoulderY + 16f * u))
    drawHead(b, Eyes.Open, tiltDegrees = 9f)
    // A line that stops where it should have continued.
    val y = headCenter.y - 20f * u
    drawLine(p.soft, Offset(headCenter.x + 24f * u, y), Offset(headCenter.x + 34f * u, y), w)
    drawLine(p.accent, Offset(headCenter.x + 38f * u, y - 4f * u), Offset(headCenter.x + 46f * u, y + 4f * u), w * 1.4f)
    drawLine(p.accent, Offset(headCenter.x + 38f * u, y + 4f * u), Offset(headCenter.x + 46f * u, y - 4f * u), w * 1.4f)
}

/** Head drawn at an arbitrary place and scale, for poses that break the standard rig. */
private fun DrawScope.drawHeadAt(b: SakhaBody, at: Offset, radius: Float, eyes: Eyes) = with(b) {
    drawCircle(p.fill, radius, at)
    drawCircle(p.line, radius, at, style = Stroke(w))
    drawLine(p.line, Offset(at.x, at.y - radius), Offset(at.x, at.y - radius - 5f * u), w)
    drawCircle(p.accent, 2.8f * u, Offset(at.x, at.y - radius - 7f * u))
    val eyeDx = radius * 0.36f
    val eyeY = at.y + 1f * u
    if (eyes == Eyes.Closed) {
        closedEye(Offset(at.x - eyeDx, eyeY), 2.6f * u, p.line, w)
        closedEye(Offset(at.x + eyeDx, eyeY), 2.6f * u, p.line, w)
    } else {
        drawCircle(p.line, 1.6f * u, Offset(at.x - eyeDx, eyeY))
        drawCircle(p.line, 1.6f * u, Offset(at.x + eyeDx, eyeY))
    }
}
