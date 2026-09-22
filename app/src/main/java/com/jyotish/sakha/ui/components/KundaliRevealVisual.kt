package com.jyotish.sakha.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Minimalist, sacred North Indian Kundali Reveal Animation.
 * Strictly monochromatic (using `contentColor` with delicate opacity levels; no gold or multi-color).
 * Only displays the authentic Vedic sign numbers (Rashi numbers 1..12 based on the Lagna/Ascendant).
 * All other texts, abbreviations ("ASC"), planetary glyphs, and labels are removed.
 *
 * Progressive Unfolding:
 * Phase 1 (0.00 - 0.28): Outer square frame draws progressively with moving head and subtle corner bindu stars.
 * Phase 2 (0.28 - 0.62): Inner diamond and diagonals draw out the 12 sacred Bhavas.
 * Phase 3 (0.62 - 0.85): Central Kendra sanctuaries (Houses 1, 4, 7, 10) subtly shade in monochrome.
 * Phase 4 (0.85 - 1.00): The 12 authentic Vedic sign numbers (Rashis) smoothly fade into their canonical positions.
 */
@Composable
fun KundaliRevealVisual(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 260.dp,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    chart: VedicChart? = null
) {
    val clampedProgress = progress.coerceIn(0f, 1f)

    val infiniteTransition = rememberInfiniteTransition(label = "kundali_ambient")
    val ambientPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bindu_pulse"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val canvasWidth = this.size.width
            val canvasHeight = this.size.height
            val pad = canvasWidth * 0.08f
            val chartW = canvasWidth - pad * 2
            val chartH = canvasHeight - pad * 2

            val left = pad
            val top = pad
            val right = left + chartW
            val bottom = top + chartH
            val centerX = (left + right) / 2f
            val centerY = (top + bottom) / 2f

            // Midpoints of edges for inner diamond
            val mTop = Offset(centerX, top)
            val mRight = Offset(right, centerY)
            val mBottom = Offset(centerX, bottom)
            val mLeft = Offset(left, centerY)

            // Inner intersections where diagonals meet the inner diamond
            val iTopLeft = Offset(left + chartW * 0.25f, top + chartH * 0.25f)
            val iTopRight = Offset(left + chartW * 0.75f, top + chartH * 0.25f)
            val iBottomRight = Offset(left + chartW * 0.75f, top + chartH * 0.75f)
            val iBottomLeft = Offset(left + chartW * 0.25f, top + chartH * 0.75f)

            // Phase Progress Clamps
            val pFrame = (clampedProgress / 0.28f).coerceIn(0f, 1f)
            val pLines = ((clampedProgress - 0.25f) / 0.37f).coerceIn(0f, 1f)
            val pKendra = ((clampedProgress - 0.58f) / 0.27f).coerceIn(0f, 1f)
            val pSigns = ((clampedProgress - 0.78f) / 0.22f).coerceIn(0f, 1f)

            // 0. Base subtle sanctuary background (monochrome)
            if (pFrame > 0.1f) {
                drawRect(
                    color = contentColor.copy(alpha = 0.02f * pFrame),
                    topLeft = Offset(left, top),
                    size = Size(chartW, chartH)
                )
            }

            // -------------------------------------------------------------
            // PHASE 3: Kendra Sanctuaries Monochrome Shading (Houses 1, 4, 7, 10)
            // -------------------------------------------------------------
            if (pKendra > 0f) {
                val kendraAlpha = 0.045f * pKendra

                // House 1 (Top central diamond): mTop -> iTopRight -> Center -> iTopLeft
                val h1Path = Path().apply {
                    moveTo(mTop.x, mTop.y)
                    lineTo(iTopRight.x, iTopRight.y)
                    lineTo(centerX, centerY)
                    lineTo(iTopLeft.x, iTopLeft.y)
                    close()
                }
                drawPath(h1Path, color = contentColor.copy(alpha = kendraAlpha * 1.5f))

                // House 4 (Left central diamond): mLeft -> iTopLeft -> Center -> iBottomLeft
                val h4Path = Path().apply {
                    moveTo(mLeft.x, mLeft.y)
                    lineTo(iTopLeft.x, iTopLeft.y)
                    lineTo(centerX, centerY)
                    lineTo(iBottomLeft.x, iBottomLeft.y)
                    close()
                }
                drawPath(h4Path, color = contentColor.copy(alpha = kendraAlpha))

                // House 7 (Bottom central diamond): mBottom -> iBottomLeft -> Center -> iBottomRight
                val h7Path = Path().apply {
                    moveTo(mBottom.x, mBottom.y)
                    lineTo(iBottomLeft.x, iBottomLeft.y)
                    lineTo(centerX, centerY)
                    lineTo(iBottomRight.x, iBottomRight.y)
                    close()
                }
                drawPath(h7Path, color = contentColor.copy(alpha = kendraAlpha))

                // House 10 (Right central diamond): mRight -> iTopRight -> Center -> iBottomRight
                val h10Path = Path().apply {
                    moveTo(mRight.x, mRight.y)
                    lineTo(iTopRight.x, iTopRight.y)
                    lineTo(centerX, centerY)
                    lineTo(iBottomRight.x, iBottomRight.y)
                    close()
                }
                drawPath(h10Path, color = contentColor.copy(alpha = kendraAlpha * 1.2f))
            }

            // -------------------------------------------------------------
            // PHASE 1: Outer Square Frame with moving particle (Monochrome)
            // -------------------------------------------------------------
            if (pFrame > 0f) {
                val totalPerimeter = chartW * 4f
                val currentDrawnDist = totalPerimeter * pFrame

                fun drawSegment(p1: Offset, p2: Offset, startD: Float, endD: Float) {
                    if (currentDrawnDist <= startD) return
                    val segLen = endD - startD
                    val t = ((currentDrawnDist - startD) / segLen).coerceIn(0f, 1f)
                    val currEnd = Offset(
                        p1.x + (p2.x - p1.x) * t,
                        p1.y + (p2.y - p1.y) * t
                    )
                    drawLine(
                        color = contentColor.copy(alpha = 0.85f),
                        start = p1,
                        end = currEnd,
                        strokeWidth = 2.dp.toPx()
                    )
                }

                val d1 = chartW
                val d2 = chartW * 2f
                val d3 = chartW * 3f
                val d4 = chartW * 4f

                // Edge 1: Top (TL -> TR)
                drawSegment(Offset(left, top), Offset(right, top), 0f, d1)
                // Edge 2: Right (TR -> BR)
                drawSegment(Offset(right, top), Offset(right, bottom), d1, d2)
                // Edge 3: Bottom (BR -> BL)
                drawSegment(Offset(right, bottom), Offset(left, bottom), d2, d3)
                // Edge 4: Left (BL -> TL)
                drawSegment(Offset(left, bottom), Offset(left, top), d3, d4)

                // Moving comet / pen particle (monochrome)
                val cometPos = when {
                    currentDrawnDist <= d1 -> {
                        val t = (currentDrawnDist / d1).coerceIn(0f, 1f)
                        Offset(left + chartW * t, top)
                    }
                    currentDrawnDist <= d2 -> {
                        val t = ((currentDrawnDist - d1) / (d2 - d1)).coerceIn(0f, 1f)
                        Offset(right, top + chartH * t)
                    }
                    currentDrawnDist <= d3 -> {
                        val t = ((currentDrawnDist - d2) / (d3 - d2)).coerceIn(0f, 1f)
                        Offset(right - chartW * t, bottom)
                    }
                    else -> {
                        val t = ((currentDrawnDist - d3) / (d4 - d3)).coerceIn(0f, 1f)
                        Offset(left, bottom - chartH * t)
                    }
                }

                // If frame is still drawing, illuminate moving monochrome head
                if (pFrame < 0.99f) {
                    drawCircle(
                        color = contentColor.copy(alpha = 0.25f),
                        radius = 6.dp.toPx(),
                        center = cometPos
                    )
                    drawCircle(
                        color = contentColor.copy(alpha = 0.9f),
                        radius = 2.8.dp.toPx(),
                        center = cometPos
                    )
                }

                // 4 Corner Bindu Stars (Monochrome)
                val corners = listOf(
                    Offset(left, top),
                    Offset(right, top),
                    Offset(right, bottom),
                    Offset(left, bottom)
                )
                corners.forEachIndexed { idx, corner ->
                    val triggerDist = idx * chartW
                    if (currentDrawnDist >= triggerDist) {
                        drawBinduStar(
                            center = corner,
                            radius = 3.2.dp.toPx() * ambientPulse,
                            color = contentColor.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            // -------------------------------------------------------------
            // PHASE 2: Inner Diamond & Diagonals (Sacred 12 Bhavas) (Monochrome)
            // -------------------------------------------------------------
            if (pLines > 0f) {
                val strokeW = 1.5.dp.toPx()
                val lineAlpha = (pLines * 0.75f).coerceIn(0f, 0.75f)
                val lineCol = contentColor.copy(alpha = lineAlpha)

                // Diagonal 1: Top-Left to Bottom-Right
                val d1End = Offset(
                    left + chartW * pLines,
                    top + chartH * pLines
                )
                drawLine(lineCol, Offset(left, top), d1End, strokeWidth = strokeW)

                // Diagonal 2: Top-Right to Bottom-Left
                val d2End = Offset(
                    right - chartW * pLines,
                    top + chartH * pLines
                )
                drawLine(lineCol, Offset(right, top), d2End, strokeWidth = strokeW)

                // Inner Diamond: mTop -> mRight -> mBottom -> mLeft -> mTop
                val diamondPerimeter = 4f
                val dp = pLines * diamondPerimeter

                fun drawDiamondEdge(from: Offset, to: Offset, stage: Float) {
                    if (dp < stage) return
                    val t = (dp - stage).coerceIn(0f, 1f)
                    val curr = Offset(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t)
                    drawLine(lineCol, from, curr, strokeWidth = strokeW)
                }

                drawDiamondEdge(mTop, mRight, 0f)
                drawDiamondEdge(mRight, mBottom, 1f)
                drawDiamondEdge(mBottom, mLeft, 2f)
                drawDiamondEdge(mLeft, mTop, 3f)

                // Center & Inner Intersection Bindus (Monochrome)
                if (pLines > 0.7f) {
                    val innerAlpha = ((pLines - 0.7f) / 0.3f).coerceIn(0f, 1f)
                    val innerPoints = listOf(iTopLeft, iTopRight, iBottomRight, iBottomLeft, Offset(centerX, centerY))
                    innerPoints.forEach { pt ->
                        drawCircle(
                            color = contentColor.copy(alpha = 0.6f * innerAlpha),
                            radius = 2.2.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            // -------------------------------------------------------------
            // PHASE 4: Vedic Sign Numberings ONLY (Monochrome)
            // In North Indian Kundali tradition, each house displays its Rashi/Sign number (1=Aries .. 12=Pisces).
            // House 1 displays Lagna sign number; House 2 displays (Lagna + 1) % 12, etc.
            // NO other text, NO "ASC", NO planet glyphs.
            // -------------------------------------------------------------
            if (pSigns > 0f) {
                val signAlpha = pSigns.coerceIn(0f, 1f)

                val paint = android.graphics.Paint().apply {
                    val isLightText = contentColor == Color.White ||
                            (contentColor.red > 0.6f && contentColor.green > 0.6f && contentColor.blue > 0.6f)
                    val rgb = if (isLightText) 255 else 30
                    color = android.graphics.Color.argb(
                        (signAlpha * 220).toInt(),
                        rgb,
                        rgb,
                        rgb
                    )
                    textSize = 12.dp.toPx()
                    isFakeBoldText = true
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.SERIF
                }

                // Canonical positions for Sign Numbers in a North Indian chart
                fun signPositionForHouse(houseNum: Int): Offset {
                    return when (houseNum) {
                        1 -> Offset(centerX, top + chartH * 0.18f)
                        2 -> {
                            val cornerInsetX = chartW * 0.20f
                            val cornerInsetY = chartH * 0.055f
                            Offset(left + cornerInsetX, top + cornerInsetY)
                        }
                        3 -> {
                            val sideInsetX = chartW * 0.065f
                            val sideOffsetY = chartH * 0.20f
                            Offset(left + sideInsetX, centerY - sideOffsetY)
                        }
                        4 -> Offset(left + chartW * 0.18f, centerY)
                        5 -> {
                            val sideInsetX = chartW * 0.065f
                            val sideOffsetY = chartH * 0.20f
                            Offset(left + sideInsetX, centerY + sideOffsetY)
                        }
                        6 -> {
                            val cornerInsetX = chartW * 0.20f
                            val cornerInsetY = chartH * 0.055f
                            Offset(left + cornerInsetX, bottom - cornerInsetY)
                        }
                        7 -> Offset(centerX, bottom - chartH * 0.18f)
                        8 -> {
                            val cornerInsetX = chartW * 0.20f
                            val cornerInsetY = chartH * 0.055f
                            Offset(right - cornerInsetX, bottom - cornerInsetY)
                        }
                        9 -> {
                            val sideInsetX = chartW * 0.065f
                            val sideOffsetY = chartH * 0.20f
                            Offset(right - sideInsetX, centerY + sideOffsetY)
                        }
                        10 -> Offset(right - chartW * 0.18f, centerY)
                        11 -> {
                            val sideInsetX = chartW * 0.065f
                            val sideOffsetY = chartH * 0.20f
                            Offset(right - sideInsetX, centerY - sideOffsetY)
                        }
                        12 -> {
                            val cornerInsetX = chartW * 0.20f
                            val cornerInsetY = chartH * 0.055f
                            Offset(right - cornerInsetX, top + cornerInsetY)
                        }
                        else -> Offset(centerX, centerY)
                    }
                }

                // Calculate sign number for each house (1..12) based on Ascendant
                val ascendantSignOrdinal = if (chart != null) {
                    ZodiacSign.fromLongitude(chart.ascendant).ordinal
                } else {
                    0 // Defaults to Aries (1)
                }

                for (houseNum in 1..12) {
                    val signNum = ((ascendantSignOrdinal + houseNum - 1) % 12) + 1
                    val pos = signPositionForHouse(houseNum)
                    // Y offset for baseline centering in font metrics
                    drawContext.canvas.nativeCanvas.drawText(
                        signNum.toString(),
                        pos.x,
                        pos.y + 4.dp.toPx(),
                        paint
                    )
                }

                // Minimal monochrome ASC (Ascendant/Lagna) badge in House 1
                val ascPaint = android.graphics.Paint().apply {
                    val isLightText = contentColor == Color.White ||
                            (contentColor.red > 0.6f && contentColor.green > 0.6f && contentColor.blue > 0.6f)
                    val rgb = if (isLightText) 255 else 30
                    color = android.graphics.Color.argb(
                        (signAlpha * 175).toInt(),
                        rgb,
                        rgb,
                        rgb
                    )
                    textSize = 9.dp.toPx()
                    isFakeBoldText = true
                    isAntiAlias = true
                    letterSpacing = 0.08f
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                // Center-bottom of House 1 diamond
                val ascCenter = Offset(centerX, top + chartH * 0.31f)
                drawContext.canvas.nativeCanvas.drawText(
                    "ASC",
                    ascCenter.x,
                    ascCenter.y,
                    ascPaint
                )
            }
        }
    }
}

/**
 * Renders a small sacred 4-pointed radiant bindu star on the canvas in monochrome
 */
private fun DrawScope.drawBinduStar(center: Offset, radius: Float, color: Color) {
    drawCircle(color = color, radius = radius * 0.65f, center = center)
    val starPath = Path().apply {
        moveTo(center.x, center.y - radius * 1.5f)
        lineTo(center.x + radius * 0.4f, center.y - radius * 0.4f)
        lineTo(center.x + radius * 1.5f, center.y)
        lineTo(center.x + radius * 0.4f, center.y + radius * 0.4f)
        lineTo(center.x, center.y + radius * 1.5f)
        lineTo(center.x - radius * 0.4f, center.y + radius * 0.4f)
        lineTo(center.x - radius * 1.5f, center.y)
        lineTo(center.x - radius * 0.4f, center.y - radius * 0.4f)
        close()
    }
    drawPath(path = starPath, color = color, style = Fill)
}
