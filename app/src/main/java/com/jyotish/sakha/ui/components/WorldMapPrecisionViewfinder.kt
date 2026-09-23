
package com.jyotish.sakha.ui.components

import android.util.Base64
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun WorldMapPrecisionViewfinder(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier,
    isDark: Boolean = false,
    contentColor: Color = MaterialTheme.colorScheme.onBackground,
    showCountryBorders: Boolean = true,
    showTargetMarker: Boolean = true,
    initialZoom4x: Boolean = false,
    onCoordinatesChange: ((Double, Double) -> Unit)? = null
) {
    var isZoomed4x by remember { mutableStateOf(initialZoom4x) }

    val currentZoom by animateFloatAsState(
        targetValue = if (isZoomed4x) 4.0f else 1.0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "globe_zoom"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "marker_pulse_transition")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "marker_pulse_progress"
    )

    var isUserInteracting by remember { mutableStateOf(false) }
    var currentLat by remember { mutableDoubleStateOf(latitude) }
    var currentLon by remember { mutableDoubleStateOf(longitude) }

    LaunchedEffect(latitude, longitude) {
        if (!isUserInteracting) {
            currentLat = latitude
            currentLon = longitude
        }
    }

    var previousLongitude by remember { mutableFloatStateOf(normalizeLongitude(longitude).toFloat()) }
    var accumulatedLongitude by remember { mutableFloatStateOf(previousLongitude) }

    LaunchedEffect(currentLon) {
        val normalized = normalizeLongitude(currentLon).toFloat()
        var delta = normalized - previousLongitude
        while (delta > 180f) delta -= 360f
        while (delta < -180f) delta += 360f
        accumulatedLongitude += delta
        previousLongitude = normalized
    }

    val centerLatitude by animateFloatAsState(
        targetValue = currentLat.coerceIn(-89.9, 89.9).toFloat(),
        animationSpec = if (isUserInteracting) snap() else tween(600, easing = FastOutSlowInEasing),
        label = "globe_latitude"
    )
    val centerLongitude by animateFloatAsState(
        targetValue = accumulatedLongitude,
        animationSpec = if (isUserInteracting) snap() else tween(600, easing = FastOutSlowInEasing),
        label = "globe_longitude"
    )

    val countries = remember { decodeWorldGeometry() }
    val accentColor = AppTheme.AccentGold
    val markerCore = AppTheme.CardBackground

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(JyotishTokens.CardCornerRadius))
            .background(AppTheme.CardBackgroundElevated)
            .border(
                width = JyotishTokens.HairlineWidth,
                color = AppTheme.BorderColor,
                shape = RoundedCornerShape(JyotishTokens.CardCornerRadius)
            )
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            isZoomed4x = !isZoomed4x
                        }
                    )
                }
                .pointerInput(isZoomed4x) {
                    detectDragGestures(
                        onDragStart = { isUserInteracting = true },
                        onDragEnd = { isUserInteracting = false },
                        onDragCancel = { isUserInteracting = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val zoom = if (isZoomed4x) 4.0f else 1.0f
                            val sensitivity = 0.40 / zoom
                            val newLon = normalizeLongitude(currentLon - dragAmount.x.toDouble() * sensitivity)
                            val newLat = (currentLat + dragAmount.y.toDouble() * sensitivity).coerceIn(-85.0, 85.0)
                            currentLat = newLat
                            currentLon = newLon
                            onCoordinatesChange?.invoke(newLat, newLon)
                        }
                    )
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = min(size.width, size.height) * 0.425f
            val radius = baseRadius * currentZoom
            val globeRect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
            val globeClip = Path().apply { addOval(globeRect) }

            // Land and sea are cartography, not chrome — the only literals in
            // the app outside the theme. A globe tinted with the UI palette
            // stops reading as a globe.
            val landColor = if (isDark) Color(0xFF6F9D87) else Color(0xFF5E8F79)
            val oceanTop = if (isDark) Color(0xFF123447) else Color(0xFFE9F4F2)
            val oceanBottom = if (isDark) Color(0xFF071923) else Color(0xFFD9ECE8)
            val gridColor = contentColor.copy(alpha = if (isDark) 0.22f else 0.18f)
            val borderColor = contentColor.copy(alpha = if (isDark) 0.30f else 0.24f)
            val rimColor = contentColor.copy(alpha = if (isDark) 0.72f else 0.48f)
            val glowColor = if (isDark) contentColor.copy(alpha = 0.18f) else contentColor.copy(alpha = 0.10f)

            // The marker is the one thing on the globe that belongs to the app
            // rather than to the map, so it takes the app's accent.
            val markerAccentColor = accentColor
            val markerCoreColor = markerCore

            val phi0 = Math.toRadians(centerLatitude.toDouble())
            val lambda0 = Math.toRadians(centerLongitude.toDouble())
            val sinPhi0 = sin(phi0)
            val cosPhi0 = cos(phi0)

            fun toView(point: GeoPoint): ViewPoint {
                val phi = Math.toRadians(point.latitude)
                val delta = Math.toRadians(point.longitude) - lambda0
                val cosPhi = cos(phi)
                val sinPhi = sin(phi)
                val cosDelta = cos(delta)
                val sinDelta = sin(delta)
                return ViewPoint(
                    x = cosPhi * sinDelta,
                    y = cosPhi0 * sinPhi - sinPhi0 * cosPhi * cosDelta,
                    z = sinPhi0 * sinPhi + cosPhi0 * cosPhi * cosDelta
                )
            }

            fun toScreen(point: ViewPoint): Offset = Offset(
                center.x + point.x.toFloat() * radius,
                center.y - point.y.toFloat() * radius
            )

            fun horizonPoint(a: ViewPoint, b: ViewPoint): ViewPoint {
                val t = a.z / (a.z - b.z)
                val x = a.x + (b.x - a.x) * t
                val y = a.y + (b.y - a.y) * t
                val length = hypot(x, y)
                return ViewPoint(x / length, y / length, 0.0)
            }

            fun appendHorizonArcInto(path: Path, from: Offset, to: Offset) {
                val fromAngle = Math.toDegrees(atan2((from.y - center.y).toDouble(), (from.x - center.x).toDouble()))
                val toAngle = Math.toDegrees(atan2((to.y - center.y).toDouble(), (to.x - center.x).toDouble()))
                var sweep = fromAngle - toAngle
                while (sweep > 180.0) sweep -= 360.0
                while (sweep < -180.0) sweep += 360.0
                path.arcTo(globeRect, toAngle.toFloat(), sweep.toFloat(), false)
            }

            fun appendRingInto(path: Path, ring: List<GeoPoint>) {
                if (ring.size < 3) return
                val sampled = ArrayList<ViewPoint>(ring.size * 2)
                for (index in ring.indices) {
                    val start = toView(ring[index])
                    val end = toView(ring[(index + 1) % ring.size])
                    val dot = (start.x * end.x + start.y * end.y + start.z * end.z).coerceIn(-1.0, 1.0)
                    val steps = max(1, ceil(acos(dot) / Math.toRadians(3.5)).toInt())
                    for (step in 0 until steps) {
                        val t = step.toDouble() / steps.toDouble()
                        val x = start.x + (end.x - start.x) * t
                        val y = start.y + (end.y - start.y) * t
                        val z = start.z + (end.z - start.z) * t
                        val length = sqrt(x * x + y * y + z * z)
                        sampled.add(ViewPoint(x / length, y / length, z / length))
                    }
                }
                if (sampled.isEmpty()) return

                if (sampled.all { it.z >= 0.0 }) {
                    val first = toScreen(sampled[0])
                    path.moveTo(first.x, first.y)
                    for (index in 1 until sampled.size) {
                        val point = toScreen(sampled[index])
                        path.lineTo(point.x, point.y)
                    }
                    path.close()
                    return
                }
                if (sampled.none { it.z >= 0.0 }) return

                val startIndex = sampled.indexOfFirst { it.z < 0.0 }
                var open = false
                var entry: Offset? = null
                for (offset in sampled.indices) {
                    val index = (startIndex + offset) % sampled.size
                    val nextIndex = (index + 1) % sampled.size
                    val a = sampled[index]
                    val b = sampled[nextIndex]
                    val aVisible = a.z >= 0.0
                    val bVisible = b.z >= 0.0
                    when {
                        !aVisible && bVisible -> {
                            val horizon = toScreen(horizonPoint(a, b))
                            path.moveTo(horizon.x, horizon.y)
                            val end = toScreen(b)
                            path.lineTo(end.x, end.y)
                            entry = horizon
                            open = true
                        }
                        aVisible && bVisible -> {
                            if (!open) {
                                val start = toScreen(a)
                                path.moveTo(start.x, start.y)
                                entry = start
                                open = true
                            }
                            val end = toScreen(b)
                            path.lineTo(end.x, end.y)
                        }
                        aVisible && !bVisible && open -> {
                            val horizon = toScreen(horizonPoint(a, b))
                            path.lineTo(horizon.x, horizon.y)
                            entry?.let { appendHorizonArcInto(path, horizon, it) }
                            path.close()
                            open = false
                            entry = null
                        }
                    }
                }
                if (open) path.close()
            }

            fun buildCountryPath(country: CountryGeometry): Path = Path().apply {
                fillType = PathFillType.EvenOdd
                for (ring in country.rings) appendRingInto(this, ring)
            }

            // Outer glow around globe
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = center,
                    radius = radius * 1.34f
                ),
                radius = radius * 1.34f,
                center = center
            )

            clipPath(globeClip) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(oceanTop, oceanBottom),
                        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f),
                        radius = radius * 1.45f
                    ),
                    radius = radius,
                    center = center
                )

                for (country in countries) {
                    drawPath(path = buildCountryPath(country), color = landColor)
                }

                drawGraticule(
                    center = center,
                    radius = radius,
                    phi0 = phi0,
                    lambda0 = lambda0,
                    sinPhi0 = sinPhi0,
                    cosPhi0 = cosPhi0,
                    color = gridColor
                )

                if (showCountryBorders) {
                    val borderStrokeWidth = (0.55.dp * (if (currentZoom > 1.5f) 1.25f else 1.0f)).toPx()
                    for (country in countries) {
                        drawPath(
                            path = buildCountryPath(country),
                            color = borderColor,
                            style = Stroke(width = borderStrokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                if (showTargetMarker) {
                    val target = toView(GeoPoint(longitude, latitude))
                    if (target.z >= 0.0) {
                        val targetPos = toScreen(target)

                        // 1. Radar pulse expanding ring
                        val pulseRadius = (7.dp + (16.dp * pulseProgress)).toPx()
                        val pulseAlpha = (1f - pulseProgress).coerceIn(0f, 1f) * 0.65f
                        drawCircle(
                            color = markerAccentColor.copy(alpha = pulseAlpha),
                            radius = pulseRadius,
                            center = targetPos,
                            style = Stroke(width = 1.3.dp.toPx())
                        )

                        // 2. Precision target ring
                        drawCircle(
                            color = markerAccentColor.copy(alpha = 0.95f),
                            radius = 6.dp.toPx(),
                            center = targetPos,
                            style = Stroke(width = 1.6.dp.toPx())
                        )

                        // 3. Center solid core dot
                        drawCircle(
                            color = markerCoreColor,
                            radius = 2.8.dp.toPx(),
                            center = targetPos
                        )

                        // 4. Fine crosshair tick marks (N, S, E, W)
                        val tickInner = 7.5.dp.toPx()
                        val tickOuter = 12.dp.toPx()
                        val tickColor = markerAccentColor.copy(alpha = 0.9f)
                        val tickWidth = 1.3.dp.toPx()
                        // North
                        drawLine(tickColor, Offset(targetPos.x, targetPos.y - tickInner), Offset(targetPos.x, targetPos.y - tickOuter), strokeWidth = tickWidth)
                        // South
                        drawLine(tickColor, Offset(targetPos.x, targetPos.y + tickInner), Offset(targetPos.x, targetPos.y + tickOuter), strokeWidth = tickWidth)
                        // West
                        drawLine(tickColor, Offset(targetPos.x - tickInner, targetPos.y), Offset(targetPos.x - tickOuter, targetPos.y), strokeWidth = tickWidth)
                        // East
                        drawLine(tickColor, Offset(targetPos.x + tickInner, targetPos.y), Offset(targetPos.x + tickOuter, targetPos.y), strokeWidth = tickWidth)
                    }
                }
            }

            // Globe rim (smoothly fades when zoomed in)
            val rimAlpha = (1f - (currentZoom - 1f) / 1.5f).coerceIn(0f, 1f)
            if (rimAlpha > 0.01f) {
                drawCircle(
                    color = rimColor.copy(alpha = rimColor.alpha * rimAlpha),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // 4 Corner Precision Viewfinder Brackets
            val bracketLen = 14.dp.toPx()
            val bracketPad = 12.dp.toPx()
            val bracketColor = contentColor.copy(alpha = if (isDark) 0.35f else 0.25f)
            val bracketStroke = 1.5.dp.toPx()

            // Top-Left
            drawLine(bracketColor, Offset(bracketPad, bracketPad), Offset(bracketPad + bracketLen, bracketPad), strokeWidth = bracketStroke)
            drawLine(bracketColor, Offset(bracketPad, bracketPad), Offset(bracketPad, bracketPad + bracketLen), strokeWidth = bracketStroke)

            // Top-Right
            drawLine(bracketColor, Offset(size.width - bracketPad, bracketPad), Offset(size.width - bracketPad - bracketLen, bracketPad), strokeWidth = bracketStroke)
            drawLine(bracketColor, Offset(size.width - bracketPad, bracketPad), Offset(size.width - bracketPad, bracketPad + bracketLen), strokeWidth = bracketStroke)

            // Bottom-Left
            drawLine(bracketColor, Offset(bracketPad, size.height - bracketPad), Offset(bracketPad + bracketLen, size.height - bracketPad), strokeWidth = bracketStroke)
            drawLine(bracketColor, Offset(bracketPad, size.height - bracketPad), Offset(bracketPad, size.height - bracketPad - bracketLen), strokeWidth = bracketStroke)

            // Bottom-Right
            drawLine(bracketColor, Offset(size.width - bracketPad, size.height - bracketPad), Offset(size.width - bracketPad - bracketLen, size.height - bracketPad), strokeWidth = bracketStroke)
            drawLine(bracketColor, Offset(size.width - bracketPad, size.height - bracketPad), Offset(size.width - bracketPad, size.height - bracketPad - bracketLen), strokeWidth = bracketStroke)
        }

        // Sleek 1x and 4x Zoom Pill Toggle (strictly "1x" and "4x" only, no emojis or focus text)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(AppTheme.CardBackground.copy(alpha = 0.92f))
                .border(
                    width = 1.dp,
                    color = AppTheme.BorderColor,
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1x button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (!isZoomed4x) {
                            AppTheme.DividerColor
                        } else Color.Transparent
                    )
                    .clickable { isZoomed4x = false }
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "1x",
                    style = TextStyle(
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 13.sp,
                        fontWeight = if (!isZoomed4x) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.5.sp,
                        color = if (!isZoomed4x) contentColor else contentColor.copy(alpha = 0.45f)
                    )
                )
            }

            // 4x button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isZoomed4x) {
                            AppTheme.DividerColor
                        } else Color.Transparent
                    )
                    .clickable { isZoomed4x = true }
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "4x",
                    style = TextStyle(
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 13.sp,
                        fontWeight = if (isZoomed4x) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.5.sp,
                        color = if (isZoomed4x) contentColor else contentColor.copy(alpha = 0.45f)
                    )
                )
            }
        }
    }
}

private fun DrawScope.drawGraticule(
    center: Offset,
    radius: Float,
    phi0: Double,
    lambda0: Double,
    sinPhi0: Double,
    cosPhi0: Double,
    color: Color
) {
    fun project(latitude: Double, longitude: Double): ViewPoint {
        val phi = Math.toRadians(latitude)
        val delta = Math.toRadians(longitude) - lambda0
        val cosPhi = cos(phi)
        val sinPhi = sin(phi)
        return ViewPoint(
            x = cosPhi * sin(delta),
            y = cosPhi0 * sinPhi - sinPhi0 * cosPhi * cos(delta),
            z = sinPhi0 * sinPhi + cosPhi0 * cosPhi * cos(delta)
        )
    }

    fun strokeSegment(from: ViewPoint, to: ViewPoint) {
        if (from.z < 0.0 || to.z < 0.0) return
        drawLine(
            color = color,
            start = Offset(center.x + from.x.toFloat() * radius, center.y - from.y.toFloat() * radius),
            end = Offset(center.x + to.x.toFloat() * radius, center.y - to.y.toFloat() * radius),
            strokeWidth = 0.65.dp.toPx()
        )
    }

    for (latitude in -75..75 step 25) {
        var previous: ViewPoint? = null
        var longitude = -180
        while (longitude <= 180) {
            val current = project(latitude.toDouble(), longitude.toDouble())
            previous?.let { strokeSegment(it, current) }
            previous = current
            longitude += 8
        }
    }
    for (longitude in -180 until 180 step 30) {
        var previous: ViewPoint? = null
        var latitude = -85
        while (latitude <= 85) {
            val current = project(latitude.toDouble(), longitude.toDouble())
            previous?.let { strokeSegment(it, current) }
            previous = current
            latitude += 8
        }
    }
}

private data class GeoPoint(val longitude: Double, val latitude: Double)
private data class ViewPoint(val x: Double, val y: Double, val z: Double)
private data class CountryGeometry(val rings: List<List<GeoPoint>>)

private class GeometryReader(private val bytes: ByteArray) {
    private var index = 0

    fun readU8(): Int = (bytes[index++].toInt() and 0xFF)

    fun readU16(): Int = (readU8() or (readU8() shl 8))

    fun readSignedVarInt(): Int {
        var value = 0
        var shift = 0
        while (true) {
            val byte = readU8()
            value = value or ((byte and 0x7F) shl shift)
            if ((byte and 0x80) == 0) break
            shift += 7
        }
        return (value ushr 1) xor (-(value and 1))
    }
}

private fun decodeWorldGeometry(): List<CountryGeometry> {
    val bytes = Base64.decode(WORLD_GEOGRAPHY_BASE64.filterNot { it.isWhitespace() }, Base64.DEFAULT)
    val reader = GeometryReader(bytes)
    val countryCount = reader.readU16()
    val countries = ArrayList<CountryGeometry>(countryCount)
    for (countryIndex in 0 until countryCount) {
        val ringCount = reader.readU16()
        val rings = ArrayList<List<GeoPoint>>(ringCount)
        for (ringIndex in 0 until ringCount) {
            val pointCount = reader.readU16()
            var x = 0
            var y = 0
            val ring = ArrayList<GeoPoint>(pointCount)
            for (pointIndex in 0 until pointCount) {
                x += reader.readSignedVarInt()
                y += reader.readSignedVarInt()
                ring.add(GeoPoint(longitude = x / 32767.0 * 180.0, latitude = y / 32767.0 * 90.0))
            }
            rings.add(ring)
        }
        countries.add(CountryGeometry(rings))
    }
    return countries
}

private fun normalizeLongitude(value: Double): Double {
    var result = value % 360.0
    if (result > 180.0) result -= 360.0
    if (result < -180.0) result += 360.0
    return result
}

private val WORLD_GEOGRAPHY_BASE64 = """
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
eOAZ4BacIB8wGAARSEAZMBhAHjAd4DTsQBIdYC5QKuAb0BVzO0Af8CuAFzrgMf4AKvAagBngHoAW2mBYQCpAM1gAGeA5ID/QLaAtwIxgqKAfQC
mQTyA5QB2gPHAqAE9gHuBKcDvgbQAqQErQTmAzb+A6YCQuwEpgL2AvwB1gS3A+YHqwHgCrcGmALZAhbjA5ED/wLTBMEB2QyqBIkCW9IElQQuuQ
jWA90BnAK7ATDgAt0BuALoAZQC8gbDA7ICsAHzAZYE0AbIBc4CKdYC/QHSAfYDrQKyA7IBsgOLAsQD/AfpAc4BlwPLA1kCkwOeAvkBsgSeAVrQ
A/APzAeSAiHlArsDwgNJhgL4AaoFFJwErgKgA7UDnAPiA/sCpgO+AfABsgjbAfgD4wGoCr8G8gH8Au8CggMLmgG1A0h42ALBAboEC+gBoAWUBf
ABlgWOAo4BxAe/AUqTA9cCzQTiAekBdvsDU+UHlAO9A50B5QPHBYkIoANrkAGGApIDugFg6gK6AtoC0wGeA6oB4AONAz5XlAOkAtoF2QPSBIwF
6gNTiAS2ARC+AZMDjQG9BYQDhQGlAY4E4gSeAvQFJqAFnQPDAt4EI4gG+ASSAe4GH5QGYKcC/AKmA94DogMUxAXqAsIHYHjIAbwHRKoCowGyBo
QDnAUNZrwC2gK2AtwGqgLwBOsB7wOzAboGbWLnAswCsAGoCAe2BuMCpAKRAln5ApMD1wG7B5MDkQLXAd4HnQLIAooBugHRA6ABvAHGBHSQCXdY
0wL0C20SrASGBn/EBAbOBIEDqAHPA9kBsQLKA7sEvgSnAt4C/AXIBMcC7ATEAcIF3wGMAswB1ARlhwKkBeIDvALYGdkDtgKvA7gHqwS+C4oB1g
V3rgKtAiuTBMIDzQHmA5QBhgUUsAWPAbIFUvoEhwXCA+gBpQLSA6IBwgKKCckB9AUsmAjbAv37B70C/AarBLoH0wUdwwP0AbUBU5IE3AdtygWn
BekCvQLTBEkJyQWPAZUB1QIWlQL+AeMD1AFPvALzAnabA13FAYACTo4CswOrAaYB1wLPAbMC+v8HA9MDvwLXAzbIAoMD2AHZBKgBwwEqqwJbwQ
GnBaAB+QejBMMCVbsIvQeFAckChwT4A7UHuwSjAY4C3wK3AuUDZHXdA7MDwQUMpQKeA6MBL6MI0QIZmwHfBJgBuwL9BPMCfb0GnQSxAW3jBYsE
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
A60FYgkA09EDjb8D3gGQAqQFcewC4wGWAoECZMcCuwVj2wOAAuMBrAK4Af3/A/PhA9YCogOQBeMBrAOAAlwLjgSvAqAE2AKuCIIBrAjzA4oIuQ
GyBuMB/gqrAZgIyAGMDI0B7AbjAbgPngNO1gKZCxyXCawBsQKcAtEHngFAyAKQAroER6wC3QTIAZUCggKzBOQB9gYrygZyjgTxAYgF1gHYBI4C
pAL0AX+qAu0HngPrBSzRCqwB6wGOAtUD5AGbAoACcbwGsgFFyALjAZgJqgGsArkCwgRIrAfkApwD8gGmBEgNkAJ/jgJqgALYA4IB1AHxAa4Ejg
GkA7oB9AdUsArmA5YEY54EZOYDf/IDDt4DZIoIjQGaEBz0AtYBugNyyAObAbIDgAGKA4AC6gHjAYAB/wHsAfMB+gLYAbQDjwLsA1WkA8cBggQs
0AOAAaQEHeAH4wHAAboC6wHyAbEBggLVAzrPAY4CzQGuBpYCY94DK9YDLKwDcfQC1wGcAf8B7AMpigvIAvQCqwHkAzq6AqwEpgLHAqQDf8gDRq
wCmwLeAx26A1OyA50BngKQAo4BgALsAp0C9ANI8gKbAfoB8wHkA0jsBdYCjAueAuQCnAHWAeYBVrgCKa4CwQPYCBOcAiKeAroCvAQ6nAJx2ASy
AcgCsgPkA54EugOOAbwCrAOAA94CKuQB5gGCAo4BqgJWiAK4Ac4B5gGeAlbWAbkBhwHxAfEC1QGdAZ0BjQJyqwJHgQTjArEB1QExmwIWjwKsAf
EB+QGrAdUCN50D1wPjAbkCOY8CgAGpAsIB4wGsAqsBlgLjAZQBnQK6AasErAHxAWqPAjKdBWqPAh6dAnKbAjGBA8cBqQLTAfMB5QNjowH/Ad0B
8QGjBI8C5QNxswe5AqMCqwLxEjdynQKsBIEBmAPFAeQBgQKVA+MB8wRIhwS5ASXJBK4D7wFOjwLOA40ChAZzjgXHAaIJxwOIB3H8BscBkgrHA+
QC1wKyAY0CugOCAtIJugP8CoADigcO/AZh3gWrAewBugL6A9YBmAcO/Aq6ApoM5AG0BLoBgQKAApsBggIAjgLBBRvrBXHJBQBjjgIyngSkAZ4B
7gjWAvQGrAPIAp4C2AmeArQEHJgEZPoGugKKB5ADmAXIA2qeAv8CqgGAAawC8gHkAYoGugLyAuQBngKeArIB1gKIAsgBsgMpsgHzAbQDGw6QAr
oBnAKIA0dcjQKyAymgB9QBngMpnAGpApAD8AGmCcoC9AKsAZYDcLoCngHcAYACkAK5AfoCZNYD1QSeA44BpAGeAvICyAHgAyuMAY0CrgKOAoYD
Vq4GDqAGf6oB8QHsAdUBjgOAAeAJKu4FugHAAsgB1gKAAfQCSJYCyAHGAY4D0AH0AfoCcY4BgQK6AqkB+gI4gAL/AY4CuQH0AqoBgAG8AsgCgA
H6AvIBkAbyAeYG5gPWAlW0BMgD1gINrAKsAUiAArICyAGsAo4BvAWsAZYFcaQCxwEkuQKeBLkDsgNVoASPA9wCKaQCjgG6AqwC1gKbAbwFqwHO
BTesAvMFDbkBKccC3QK5AZ0CjQIynQKWAw4vnQLlArkElgLjAaYDR6QDgAHIAZ4CepACrAO6A1yAAsAB5ALkAUieAx7eBcYBsgGeAmyOAvoBkA
KWBcgCyAHyAdgD9AHqAkesBZwBkAMpiALIAboB5AOGAccBrAHVArQCjQHcAjneAlbKBUXkAUayAimWApsByAJiiAMAzgJk/AJjqgPmA/wByAHI
A54E6gFjlgLHAcIFuwW0BQ2QBroBpgSeA5YDHI4CngGeAo8BugHjAYAC4wGQAxz6AbcBsgO5AcgDR/oCOpAEyAPIAjjCBakB1gJyyAIAkAWNAd
AF8gGSBhyWBYABZOYCDqwC5AHHAUDHAnqrApYB8QGyAoEBxAlmtAYM9AZTgALlAUWNAuoB1QGeBuUCtgrjAp4DDewB8gHWBKsDwgKpAd4GmwGy
AZ0CngOrAZYC/wGWA3PgCQu0AzmWA2P0BbkCgALVASmdAr8B/wHPA/UG3QNx1QH/AdcDmwGjAZ0C/wPzA5UBqwJbjQIjxwIIjwLOAZ0CTo0CrA
H/AaQFY5ABuQKPBXOrBJsBswUbswKdAz/XAtsCnQTkA+8BugGtArgCjQK8A/EBngjJA8IG4wG6AeMCmgidAdYCjQLsB7oBtguTAwcABQDY1wKk
SLkBqgS4AhuAAYUCYfMECwDY3ALkOFrMASjEA8gBKjfpA4wCvgUhswWDAfEBcckDcdcB3wH4AxgAvOcC7i84+wZ5lwWFAeYFqQHxAnSXBGfVAq
sDpgNlkARu2gLlAdgCca0CqwEcjQKVAzvWAZAB5ATkAc4BxgGSAoIByQKWAsgBOsQCgAIUE7IEpgLXAggAiNECgDXhA7MFsgH+A4YCwgPaAfgD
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
PUAU5KxAKUAgVZkQQp3QRfxwK/AtkDmQHxAmPzAs8BiwSbBaMJkwLJAvsCmwK3ASUvyQHbAWy1AYkBiQOMAdsBV5cBJvUCnwK3AnPfAZECpQER
mQGEAnsMmwHGAhFjL8QBAqoDdegDdoQBCbAE7QGoBQoAtlLbpAGdAeABqQGTAcUBnQLBAcsDkgKvBIIBSELoAcwBcqwB0AQCAAgA+iSZG4MBlw
E5uwELvQJdS1+kBJIBugJuejsAhiPZIpYBYmoNgAFYsggJWp0EaLMD4AHnBPABOnhmygFlkgHeBOABHBR+ugEEH4cCugMICMsDSJcCNbcDHL0D
eo0CE+EGWkKeARHiAWymASkm4wEp3wJA0wI1kQIg+QH1BQgRjRL2AdEE7gHHA5sFpwLxBmb7Ad4CwwsfNzHXAcgC6wEWiQOFAiHKAzKABX6aBR
S6AnaOBVasAsYCoAYmnAQTnANrhAK5AfAGFJYBbqICtwGmCbUBzAMCACQAhJ0BloEBCqYCaq4CAKoCpgGQAUFkHtoDugEEpAHxA8wBhwLiA+MB
hgKTBYQBWwGhAb0B/wSZAecBhwHxA6MBJkutATnxAizlAyFXpwEC4wGPAiPjAlGZAeEBBo8BtwECowKvAcsBxwFG8wH1AacBKZMDrg3ECNoF8g
GwCwUAgqABpJIBQ/gBavgBLj0hrQICAAQA0NsDs1rmAaEDeV95wAIGALbaA5FZM8oBB64ErgHfATzLBGFcAgADAP7zApbwAQAAAAAnAMzzApbx
ATJ/iQEsnQH1AWv3AQyLBLsBnwHHAdcC8wF1nQHDAQu7AilPkgF1zgG/AjOvAZ0DU40BxwKhARoVQbEBigEriQFpOwuKAcEBtgFkwgJWVB+GAV
yIAxV21QFSqwHCAaoC0gOQA4gD+gGGBKwB4wG8Ahs5gAOyBLoCkgGYAwIACgDkSujIAS3XAYsEOwR4vQOOAUS0AsgB8wGcAiqOAjMHfygApEGU
6wGOAhOkAsgBgAL9AcoCRATqArIBvwFxxwNVUZsDWrcDvQH8AZkDtwF1yQEAwQH4AkOhAVKxA7YB1QKJAZ0BzAHPArIB0wEGmwPPAsIBavMC5Q
FLigGBBfEBCakCvAKHAcgEP+QDyQLuBRfQAaoB4AIU7gF4aAbAAfABQIoBoAHEAQ88gAECADMArH+60wGtAXt/ugGnA16bAW+dA3HDAQyhA5EC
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
kAGMAjnQApgB6AG9AgEADQDSE6CwAkT3AVuZBVmRAtsBAD75BccBqgHnAb4CzwKXAYsCOrwByAHAAq4I8gOyAgEAHwDZGaDuAYYBuAGUAWpc4w
LWAQA+XtQBGWbtAqcBwwEDtwQ7aQ3ZAp0BO5IBswNj3QN81wEvxQGHAZECHu8BkQG9Ab8BZrsBTzi6BCHAA6EBRFeUAhzcA5IBiAJm3AUHtAJJ
hgIBADEAmRWG0wEd8AGIAZICMMYBe9gBZN4DkQG0A54BPA7aAjxqBLgEqAHEAWXuAtMBGj1d1QEAW+QCkwFphQG3ARSGBJUBvAKCBI4EvgODAe
oDBIQDe6wCJs4EF5ABmQKeBckChAGcAZwDyQKmA2ASpwPXAuMD0QOZASH1Ad8BkwOLAc8EjgGfA9EBwwJN2QOTApEBgQKtBKcGAuMBgQKLAZEC
sQE8hQH0AWekAwEACwDPEbiyAjyHBJMCiQWFBa0DgQRspgL6Bb0B5AWCBo4HTIUDS4UD4gEKAQAKAMTXA/V36AORBokBrwHHAcYBgwLIAusBgg
PvAYAEMfgBnAEJzAH3AQEACQDQ6AHmKjX1BZcBzwG9AqUBqwHEBD+WCKQBngn8AZMDqgGBBAEACACw2gLiigHZAY0JmwHVBL8B5gQpnATWAcwF
pAKoBKYB2QEBABEAoSmG+gJT1QOaA/ED1wOrBNMK9QTVC9IC5ALAApcG5gKEBYwBDdYB/QWoAfgB3AOoBGq2BOsDqgSMA8oDzQHSBIQDAQAXAN
JxjPcBLla0AnuYBHfuA9sCQIcB3gF00gKZAXCpAuYBpwFdZbIBhwMxV8MBLo8C0AFXdfkDcd8C5gKDAyM4uAJb8APRAYwCyQFUAQAGALLIAv4e
JbUGrwEWS/cBowH6ApABkAIBABEApCfKiAKsAje2AaYBwAIQRHw+B0j1AaECwQEjpQJ/SQLLAY0BDnt4QXv9ARpQQle0AgEAJACqUfKIAzX9A6
4E5QPPAqMEqAO9BvUB7QTIAp8EkwHZA5oE8QOJAfMC2wjFCpMFOYEFiQLPBJkB0QGOA+EC7gFSzAWxAZIFsAGoA8oCygPABpQG8gGaASO0AvsD
2AJ5mgIJ4gi3BPAD5QPkAtwBwAGUA/8C2gMkiAOvAdoCwgK0AZYEtAT2AdQDoQIBACAAlkCelwJlvQFHowJLS4UD3gF3K1WrAakBWScurwFxkQ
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
8C/wECpQKpAeUBogE=
""".trimIndent()
