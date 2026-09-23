package com.jyotish.sakha.ui.components

import androidx.compose.ui.unit.dp

/**
 * High-fidelity normalized coordinates for Equirectangular World Map projection.
 * Coordinates are normalized in [0.0..1.0] for X (Longitude: -180° to +180°)
 * and [0.0..1.0] for Y (Latitude: +90° to -90°).
 * Triple: (xNorm, yNorm, radiusPx)
 */
fun generateWorldContinentDots(): List<Triple<Float, Float, Float>> {
    val dots = mutableListOf<Triple<Float, Float, Float>>()

    fun addDot(x: Float, y: Float, r: Float = 2.2f) {
        dots.add(Triple(x, y, r))
    }

    fun addGrid(xRange: ClosedFloatingPointRange<Float>, yRange: ClosedFloatingPointRange<Float>, stepX: Float = 0.024f, stepY: Float = 0.038f, predicate: (Float, Float) -> Boolean = { _, _ -> true }) {
        var x = xRange.start
        while (x <= xRange.endInclusive) {
            var y = yRange.start
            while (y <= yRange.endInclusive) {
                if (predicate(x, y)) {
                    val jitterX = ((x * 1000f) % 0.006f) - 0.003f
                    val jitterY = ((y * 1000f) % 0.006f) - 0.003f
                    addDot((x + jitterX).coerceIn(0.01f, 0.99f), (y + jitterY).coerceIn(0.02f, 0.98f))
                }
                y += stepY
            }
            x += stepX
        }
    }

    // 1. North America (Alaska, Canada, US, Mexico)
    addGrid(0.10f..0.34f, 0.14f..0.46f) { x, y ->
        when {
            // Alaska
            x < 0.17f && y in 0.16f..0.27f -> true
            // Canada / Hudson bay mask
            x in 0.17f..0.32f && y in 0.14f..0.29f && !(x in 0.24f..0.28f && y in 0.20f..0.25f) -> true
            // Contiguous USA
            x in 0.16f..0.31f && y in 0.29f..0.40f -> true
            // Mexico / Central America
            x in 0.18f..0.27f && y in 0.40f..0.46f && (x + y * 0.4f < 0.45f) -> true
            else -> false
        }
    }

    // Greenland
    addGrid(0.35f..0.44f, 0.09f..0.19f) { x, y ->
        (x - 0.39f) * (x - 0.39f) * 2f + (y - 0.14f) * (y - 0.14f) < 0.0035f
    }

    // 2. South America
    addGrid(0.24f..0.38f, 0.47f..0.85f) { x, y ->
        val yProg = (y - 0.47f) / 0.38f // 0 to 1
        when {
            // Northern SA (Colombia, Venezuela, Amazon)
            yProg < 0.35f && x in 0.24f..0.37f -> true
            // Central Brazil
            yProg in 0.35f..0.65f && x in 0.26f..0.38f -> true
            // Argentina / Chile taper
            yProg >= 0.65f && x in 0.27f..(0.34f - (yProg - 0.65f) * 0.15f) -> true
            else -> false
        }
    }

    // 3. Europe
    addGrid(0.46f..0.60f, 0.18f..0.38f) { x, y ->
        when {
            // British Isles
            x in 0.46f..0.49f && y in 0.22f..0.28f -> true
            // Scandinavia
            x in 0.51f..0.56f && y in 0.14f..0.24f -> true
            // Western & Central Europe
            x in 0.47f..0.58f && y in 0.26f..0.36f -> true
            // Mediterranean coast
            x in 0.47f..0.59f && y in 0.34f..0.38f && !(x in 0.50f..0.53f && y > 0.36f) -> true
            else -> false
        }
    }

    // 4. Africa
    addGrid(0.46f..0.63f, 0.38f..0.76f) { x, y ->
        val yProg = (y - 0.38f) / 0.38f
        when {
            // North Africa / Sahara bulge
            yProg < 0.42f && x in 0.46f..0.62f -> true
            // Horn of Africa
            yProg in 0.30f..0.45f && x in 0.60f..0.64f -> true
            // Central & Southern Africa taper
            yProg >= 0.42f && x in (0.50f + (yProg - 0.42f) * 0.05f)..(0.60f - (yProg - 0.42f) * 0.08f) -> true
            else -> false
        }
    }
    // Madagascar
    addDot(0.64f, 0.68f)
    addDot(0.645f, 0.71f)

    // 5. Asia
    addGrid(0.58f..0.89f, 0.14f..0.55f) { x, y ->
        when {
            // Russia / Siberia northern belt
            x in 0.58f..0.88f && y in 0.14f..0.28f -> true
            // Middle East
            x in 0.57f..0.65f && y in 0.36f..0.46f && !(x in 0.59f..0.61f && y > 0.42f) -> true
            // Central Asia / Kazakhstan
            x in 0.60f..0.74f && y in 0.28f..0.36f -> true
            // India peninsula
            x in 0.68f..0.74f && y in 0.38f..0.51f && (x - 0.71f) * (x - 0.71f) + (y - 0.42f) * (y - 0.42f) * 0.6f < 0.005f -> true
            // China / Mongolia / East Asia
            x in 0.72f..0.86f && y in 0.26f..0.44f -> true
            // Southeast Asia
            x in 0.75f..0.83f && y in 0.44f..0.54f && (x + y * 0.5f < 1.05f) -> true
            // Japan archipelago
            x in 0.86f..0.89f && y in 0.30f..0.38f -> true
            else -> false
        }
    }

    // 6. Australia & New Zealand
    addGrid(0.78f..0.92f, 0.64f..0.83f) { x, y ->
        when {
            // Australian mainland
            (x - 0.84f) * (x - 0.84f) * 1.2f + (y - 0.73f) * (y - 0.73f) * 1.5f < 0.006f -> true
            // New Zealand
            x in 0.90f..0.93f && y in 0.77f..0.83f -> true
            else -> false
        }
    }

    // Indonesia archipelago
    addDot(0.79f, 0.54f)
    addDot(0.81f, 0.55f)
    addDot(0.83f, 0.55f)
    addDot(0.85f, 0.56f)

    return dots
}
