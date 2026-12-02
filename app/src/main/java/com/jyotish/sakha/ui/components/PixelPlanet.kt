package com.jyotish.sakha.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.model.Planet
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A graha drawn on a 16x16 pixel grid.
 *
 * One ink colour, two strengths: full cells carry the body, dim cells carry
 * rings, shading and rays. Gaps are simply not drawn, so the same sprite sits
 * on any surface. The grids are generated from a few geometric rules rather
 * than stored as strings, which keeps the nine sprites in one small file and
 * makes a new one a ten-line function.
 */
@Composable
fun PixelPlanet(
    planet: Planet,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    color: Color = Color.White,
    dimAlpha: Float = 0.55f
) {
    val cells = remember(planet) { PixelPlanetGrids.of(planet) }
    Canvas(modifier = modifier.size(size)) {
        val cell = this.size.minDimension / PixelPlanetGrids.GRID
        for (y in 0 until PixelPlanetGrids.GRID) {
            for (x in 0 until PixelPlanetGrids.GRID) {
                val v = cells[y * PixelPlanetGrids.GRID + x]
                if (v == 0) continue
                drawRect(
                    color = if (v == 1) color else color.copy(alpha = color.alpha * dimAlpha),
                    topLeft = Offset(x * cell, y * cell),
                    // A hair of overlap hides the seams anti-aliasing leaves
                    // between neighbouring cells at fractional densities.
                    size = Size(cell + 0.6f, cell + 0.6f)
                )
            }
        }
    }
}

/** 0 = empty, 1 = full, 2 = dim. */
private object PixelPlanetGrids {
    const val GRID = 16
    private const val C = GRID / 2f

    fun of(planet: Planet): IntArray = IntArray(GRID * GRID) { i ->
        val x = i % GRID
        val y = i / GRID
        val px = x + 0.5f
        val py = y + 0.5f
        when (planet) {
            Planet.SUN -> sun(px, py)
            Planet.MOON -> moon(px, py)
            Planet.MARS -> mars(x, y, px, py)
            Planet.MERCURY -> mercury(x, y, px, py)
            Planet.JUPITER -> jupiter(x, y, px, py)
            Planet.VENUS -> venus(x, y, px, py)
            Planet.SATURN -> saturn(px, py)
            Planet.RAHU -> omega(x, y, px, py, flip = false)
            Planet.KETU -> omega(x, y, px, py, flip = true)
            else -> if (inDisc(px, py, C, C, 5f)) 1 else 0
        }
    }

    private fun dist(px: Float, py: Float, cx: Float, cy: Float): Float {
        val dx = px - cx
        val dy = py - cy
        return sqrt(dx * dx + dy * dy)
    }

    private fun inDisc(px: Float, py: Float, cx: Float, cy: Float, r: Float) =
        dist(px, py, cx, cy) <= r

    private fun saturn(px: Float, py: Float): Int {
        val body = inDisc(px, py, C, C, 4.6f)
        // Ring: an ellipse tilted about 20 degrees, tested in its own frame.
        val a = Math.toRadians(20.0)
        val dx = px - C
        val dy = py - C
        val u = (dx * cos(a) + dy * sin(a)).toFloat()
        val v = (-dx * sin(a) + dy * cos(a)).toFloat()
        val e = (u / 7.8f) * (u / 7.8f) + (v / 2.5f) * (v / 2.5f)
        val ring = e in 0.55f..1.08f
        return when {
            ring && !body -> 2
            ring && body && v > 0f -> 0
            body -> 1
            else -> 0
        }
    }

    private fun sun(px: Float, py: Float): Int {
        val d = dist(px, py, C, C)
        if (d <= 3.7f) return 1
        val dx = abs(px - C)
        val dy = abs(py - C)
        if (d in 5.0f..7.6f) {
            if (dx < 0.9f || dy < 0.9f) return 1
            if (abs(dx - dy) < 0.9f && d < 7.0f) return 2
        }
        return 0
    }

    private fun moon(px: Float, py: Float): Int {
        val outer = inDisc(px, py, C, C, 5.8f)
        val bite = inDisc(px, py, C + 2.8f, C - 1.4f, 4.8f)
        return if (outer && !bite) 1 else 0
    }

    private fun mars(x: Int, y: Int, px: Float, py: Float): Int {
        if (!inDisc(px, py, C, C, 5.2f)) return 0
        if ((x == 6 && y == 7) || (x == 10 && y == 9) || (x == 7 && y == 11)) return 0
        return if (y <= 4) 2 else 1
    }

    private fun mercury(x: Int, y: Int, px: Float, py: Float): Int {
        if (!inDisc(px, py, C, C, 3.9f)) return 0
        if ((x == 6 && y == 6) || (x == 8 && y == 9)) return 0
        return if (x >= 9) 2 else 1
    }

    private fun jupiter(x: Int, y: Int, px: Float, py: Float): Int {
        if (!inDisc(px, py, C, C, 5.6f)) return 0
        return when {
            y == 6 || y == 9 -> 0
            x in 9..10 && y == 8 -> 2
            y == 11 -> 2
            else -> 1
        }
    }

    private fun venus(x: Int, y: Int, px: Float, py: Float): Int {
        if (!inDisc(px, py, C, C, 5.1f)) return 0
        return if (x >= 8 && (x + y) % 2 == 0) 2 else 1
    }

    /** The lunar node glyph: an arch with two feet. Ketu is the same glyph upside down. */
    private fun omega(x: Int, y: Int, px: Float, py: Float, flip: Boolean): Int {
        val yy = if (flip) GRID - 1 - y else y
        val pyy = if (flip) GRID - py else py
        val d = dist(px, pyy, C, 7.2f)
        if (d in 3.4f..5.4f && yy <= 9) return 1
        if (yy == 10 && (x in 2..4 || x in 11..13)) return 1
        if (yy == 11 && (x in 1..5 || x in 10..14)) return 1
        if (d < 3.4f && yy in 5..8 && abs(px - C) < 1.6f) return 2
        return 0
    }
}
