package com.jyotish.sakha.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.theme.AppTheme
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pocket Astrologer Celestial Arc Visual
 * Based on SVG:
 * <svg width="160" height="160" viewBox="0 0 160 160" fill="none">
 *   <path d="M16 120 Q80 16 144 120" stroke="#111" stroke-width="1.2" opacity="0.18"/>
 *   <circle cx="80" cy="28" r="12" fill="#6C5CE7"/>
 * </svg>
 */
@Composable
fun PocketAstrologerArcVisual(
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    contentColor: Color = AppTheme.TextPrimary,
    isDark: Boolean = false
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pocket_astrologer_anim")

    // Vertical hover float of the celestial sphere
    val floatY by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_float_y"
    )

    // Breathing cosmic aura/halo behind the periwinkle sphere
    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    // Subtle breathing scale of the orb
    val orbScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    // Starlight pulse traveling smoothly along the celestial arc
    val sparkT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arc_spark"
    )

    val orbColor = AppTheme.AccentPrimary
    val baseStrokeColor = if (isDark) Color.White.copy(alpha = 0.22f) else contentColor.copy(alpha = 0.18f)

    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val scale = s / 160f

        // 1. Draw Sky Arc: M16 120 Q80 16 144 120
        val arcStartX = 16f * scale
        val arcStartY = 120f * scale
        val arcControlX = 80f * scale
        val arcControlY = 16f * scale
        val arcEndX = 144f * scale
        val arcEndY = 120f * scale

        val arcPath = Path().apply {
            moveTo(arcStartX, arcStartY)
            quadraticBezierTo(arcControlX, arcControlY, arcEndX, arcEndY)
        }

        // Arc baseline stroke
        drawPath(
            path = arcPath,
            color = baseStrokeColor,
            style = Stroke(
                width = 1.2f * scale,
                cap = StrokeCap.Round
            )
        )

        // Subtle starlight spark traveling across the arc
        val u = 1f - sparkT
        val sparkX = (u * u * 16f + 2f * u * sparkT * 80f + sparkT * sparkT * 144f) * scale
        val sparkY = (u * u * 120f + 2f * u * sparkT * 16f + sparkT * sparkT * 120f) * scale
        val sparkAlpha = (sin(sparkT * Math.PI.toFloat()) * 0.75f).coerceIn(0f, 1f)

        if (sparkAlpha > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        orbColor.copy(alpha = sparkAlpha * 0.9f),
                        orbColor.copy(alpha = sparkAlpha * 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(sparkX, sparkY),
                    radius = 8f * scale
                ),
                radius = 8f * scale,
                center = Offset(sparkX, sparkY)
            )
            drawCircle(
                color = Color.White.copy(alpha = sparkAlpha * 0.9f),
                radius = 1.5f * scale,
                center = Offset(sparkX, sparkY)
            )
        }

        // 2. Celestial Orb: cx="80" cy="28" r="12" fill="#6C5CE7"
        val orbCenterX = 80f * scale
        val orbCenterY = (28f + floatY) * scale
        val baseRadius = 12f * scale
        val currentRadius = baseRadius * orbScale

        // Ambient radial periwinkle aura/glow behind the sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    orbColor.copy(alpha = auraAlpha * 0.65f),
                    orbColor.copy(alpha = auraAlpha * 0.22f),
                    Color.Transparent
                ),
                center = Offset(orbCenterX, orbCenterY),
                radius = currentRadius * 2.3f
            ),
            radius = currentRadius * 2.3f,
            center = Offset(orbCenterX, orbCenterY)
        )

        // Core solid purple circle
        drawCircle(
            color = orbColor,
            radius = currentRadius,
            center = Offset(orbCenterX, orbCenterY)
        )

        // Specular 3D celestial highlight on top-left of the sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.38f),
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(orbCenterX - currentRadius * 0.32f, orbCenterY - currentRadius * 0.32f),
                radius = currentRadius * 0.85f
            ),
            radius = currentRadius,
            center = Offset(orbCenterX, orbCenterY)
        )
    }
}

/**
 * Cosmic Celestial Eye Artwork
 * Handcrafted minimalist celestial eye motif from the video (00:06)
 */
@Composable
fun CelestialEyeArtwork(
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val infiniteTransition = rememberInfiniteTransition(label = "eye_anim")
    
    val irisBreath by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iris_breath"
    )

    val highlightColor = MaterialTheme.colorScheme.surface

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val w = this.size.width * 0.8f
        val h = this.size.height * 0.45f

        // Outer Eye Almond Shape
        val eyePath = Path().apply {
            moveTo(center.x - w / 2f, center.y)
            cubicTo(
                center.x - w / 4f, center.y - h,
                center.x + w / 4f, center.y - h,
                center.x + w / 2f, center.y
            )
            cubicTo(
                center.x + w / 4f, center.y + h,
                center.x - w / 4f, center.y + h,
                center.x - w / 2f, center.y
            )
            close()
        }

        drawPath(
            path = eyePath,
            color = tint.copy(alpha = 0.6f),
            style = Stroke(width = 1.6f, cap = StrokeCap.Round)
        )

        // Eyeball circle
        drawCircle(
            color = tint.copy(alpha = 0.25f),
            radius = h * 0.75f,
            center = center,
            style = Stroke(width = 1.2f)
        )

        // Pupil / Iris with breathing animation
        drawCircle(
            color = tint,
            radius = (h * 0.42f) * irisBreath,
            center = center
        )

        // Inner star highlight in the pupil
        drawCircle(
            color = highlightColor,
            radius = 3.5f,
            center = Offset(center.x - 4f, center.y - 4f)
        )

        // Ethereal surrounding radiance dashes
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30.0))
            val startDist = w * 0.52f
            val endDist = startDist + 8f
            val startX = center.x + startDist * cos(angle).toFloat()
            val startY = center.y + (startDist * 0.55f) * sin(angle).toFloat()
            val endX = center.x + endDist * cos(angle).toFloat()
            val endY = center.y + (endDist * 0.55f) * sin(angle).toFloat()

            drawLine(
                color = tint.copy(alpha = 0.35f),
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Celestial Calendar Artwork for Birth Date (Video 00:08)
 */
@Composable
fun CelestialCalendarArtwork(
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val w = this.size.width * 0.7f
        val h = this.size.height * 0.75f
        val left = center.x - w / 2f
        val top = center.y - h / 2f

        // Outer Calendar Card Outline
        drawRoundRect(
            color = tint.copy(alpha = 0.7f),
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f),
            style = Stroke(width = 1.8f)
        )

        // Top Header Banner line
        val headerHeight = h * 0.28f
        drawLine(
            color = tint.copy(alpha = 0.35f),
            start = Offset(left, top + headerHeight),
            end = Offset(left + w, top + headerHeight),
            strokeWidth = 1.2f
        )

        // Spiral binder loops at top
        val loopCount = 4
        for (i in 0 until loopCount) {
            val loopX = left + (w / (loopCount + 1)) * (i + 1)
            drawLine(
                color = tint,
                start = Offset(loopX, top - 6f),
                end = Offset(loopX, top + 6f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
        }

        // Star glyph in the center of calendar
        val starCenter = Offset(center.x, center.y + headerHeight * 0.4f)
        val starSize = 18f
        val starPath = Path().apply {
            moveTo(starCenter.x, starCenter.y - starSize)
            lineTo(starCenter.x + starSize * 0.3f, starCenter.y - starSize * 0.3f)
            lineTo(starCenter.x + starSize, starCenter.y)
            lineTo(starCenter.x + starSize * 0.3f, starCenter.y + starSize * 0.3f)
            lineTo(starCenter.x, starCenter.y + starSize)
            lineTo(starCenter.x - starSize * 0.3f, starCenter.y + starSize * 0.3f)
            lineTo(starCenter.x - starSize, starCenter.y)
            lineTo(starCenter.x - starSize * 0.3f, starCenter.y - starSize * 0.3f)
            close()
        }
        drawPath(path = starPath, color = tint)
    }
}

/**
 * Celestial Hourglass Artwork for Birth Time (Video 00:10)
 */
@Composable
fun CelestialHourglassArtwork(
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sand_anim")
    val sandAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sand_alpha"
    )

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val w = this.size.width * 0.5f
        val h = this.size.height * 0.75f
        val halfW = w / 2f
        val halfH = h / 2f

        // Top & Bottom horizontal plates
        drawLine(
            color = tint,
            start = Offset(center.x - halfW, center.y - halfH),
            end = Offset(center.x + halfW, center.y - halfH),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(center.x - halfW, center.y + halfH),
            end = Offset(center.x + halfW, center.y + halfH),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )

        // Glass contours
        val glassPath = Path().apply {
            moveTo(center.x - halfW + 4f, center.y - halfH)
            cubicTo(
                center.x - halfW + 6f, center.y - halfH * 0.3f,
                center.x - 4f, center.y - 8f,
                center.x - 3f, center.y
            )
            cubicTo(
                center.x - 4f, center.y + 8f,
                center.x - halfW + 6f, center.y + halfH * 0.3f,
                center.x - halfW + 4f, center.y + halfH
            )
            lineTo(center.x + halfW - 4f, center.y + halfH)
            cubicTo(
                center.x + halfW - 6f, center.y + halfH * 0.3f,
                center.x + 4f, center.y + 8f,
                center.x + 3f, center.y
            )
            cubicTo(
                center.x + 4f, center.y - 8f,
                center.x + halfW - 6f, center.y - halfH * 0.3f,
                center.x + halfW - 4f, center.y - halfH
            )
            close()
        }

        drawPath(
            path = glassPath,
            color = tint.copy(alpha = 0.6f),
            style = Stroke(width = 1.6f)
        )

        // Flowing starlight sand stream
        drawLine(
            color = tint.copy(alpha = sandAlpha),
            start = Offset(center.x, center.y - 12f),
            end = Offset(center.x, center.y + halfH * 0.6f),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round
        )

        // Accumulated celestial mound at bottom
        drawCircle(
            color = tint.copy(alpha = 0.5f),
            radius = 12f,
            center = Offset(center.x, center.y + halfH - 8f)
        )
    }
}

/**
 * Celestial Globe / Map Artwork for Birth Place (Video 00:11)
 */
@Composable
fun CelestialWorldArtwork(
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val infiniteTransition = rememberInfiniteTransition(label = "world_anim")
    val pinPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pin_pulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension * 0.42f

        // Outer Globe Sphere
        drawCircle(
            color = tint.copy(alpha = 0.6f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.6f)
        )

        // Equator and Latitude parallels
        drawOval(
            color = tint.copy(alpha = 0.25f),
            topLeft = Offset(center.x - radius, center.y - radius * 0.3f),
            size = Size(radius * 2f, radius * 0.6f),
            style = Stroke(width = 1f)
        )
        drawLine(
            color = tint.copy(alpha = 0.35f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.2f
        )

        // Longitude meridian ellipse
        drawOval(
            color = tint.copy(alpha = 0.35f),
            topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
            size = Size(radius * 0.9f, radius * 2f),
            style = Stroke(width = 1.2f)
        )

        // Prime meridian line
        drawLine(
            color = tint.copy(alpha = 0.35f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.2f
        )

        // Star location pin on globe
        val pinPos = Offset(center.x + radius * 0.35f, center.y - radius * 0.25f)
        drawCircle(
            color = tint.copy(alpha = 0.3f),
            radius = 10f * pinPulse,
            center = pinPos
        )
        drawCircle(
            color = tint,
            radius = 3.5f,
            center = pinPos
        )
    }
}

/**
 * Animated Cosmic Planetary Rings for the Calculating State (Video 00:15 - 00:20)
 * Revolving orbital paths with sparkling celestial stars
 */
@Composable
fun CosmicOrbitalRings(
    modifier: Modifier = Modifier,
    size: Dp = 240.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rings_anim")

    val angle1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_1"
    )

    val angle2 by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_2"
    )

    val angle3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_3"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = (this.size.minDimension / 2f) * 0.92f

            // Three orbital concentric rings
            val r1 = maxR * 0.42f * pulse
            val r2 = maxR * 0.70f
            val r3 = maxR * 0.95f

            drawCircle(
                color = tint.copy(alpha = 0.2f),
                radius = r1,
                center = center,
                style = Stroke(width = 1.2f)
            )

            drawCircle(
                color = tint.copy(alpha = 0.35f),
                radius = r2,
                center = center,
                style = Stroke(width = 1.4f)
            )

            drawCircle(
                color = tint.copy(alpha = 0.18f),
                radius = r3,
                center = center,
                style = Stroke(width = 1.2f)
            )

            // Planet 1 on Ring 1 (e.g. Moon)
            val rad1 = Math.toRadians(angle1.toDouble())
            val p1X = center.x + r1 * cos(rad1).toFloat()
            val p1Y = center.y + r1 * sin(rad1).toFloat()
            drawCircle(
                color = tint,
                radius = 4f,
                center = Offset(p1X, p1Y)
            )

            // Planet 2 on Ring 2 (e.g. Sun)
            val rad2 = Math.toRadians(angle2.toDouble())
            val p2X = center.x + r2 * cos(rad2).toFloat()
            val p2Y = center.y + r2 * sin(rad2).toFloat()
            drawCircle(
                color = tint,
                radius = 5.5f,
                center = Offset(p2X, p2Y)
            )

            // Planet 3 on Ring 3 (e.g. Jupiter)
            val rad3 = Math.toRadians(angle3.toDouble())
            val p3X = center.x + r3 * cos(rad3).toFloat()
            val p3Y = center.y + r3 * sin(rad3).toFloat()
            drawCircle(
                color = tint.copy(alpha = 0.85f),
                radius = 4.5f,
                center = Offset(p3X, p3Y)
            )
        }

        // Center JyotishSakha logo with subtle breathing
        JyotishSakhaLogo(
            size = 46.dp,
            tint = tint,
            animateGlow = true,
            showHalo = false
        )
    }
}

enum class IntentSymbolType {
    SUN, MOON, STAR
}

/**
 * High-precision vector art icons matching Image 2 ("What brings you to the stars?")
 */
@Composable
fun CosmicIntentSymbol(
    type: IntentSymbolType,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f

        when (type) {
            IntentSymbolType.SUN -> {
                // Outer radiating rays (8 rays)
                val coreRadius = r * 0.42f
                val innerRay = r * 0.58f
                val outerRay = r * 0.92f

                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val cosA = cos(angle).toFloat()
                    val sinA = sin(angle).toFloat()
                    drawLine(
                        color = tint,
                        start = Offset(center.x + innerRay * cosA, center.y + innerRay * sinA),
                        end = Offset(center.x + outerRay * cosA, center.y + outerRay * sinA),
                        strokeWidth = 1.4f,
                        cap = StrokeCap.Round
                    )
                }

                // Inner circle outline
                drawCircle(
                    color = tint,
                    radius = coreRadius,
                    center = center,
                    style = Stroke(width = 1.4f)
                )
            }

            IntentSymbolType.MOON -> {
                // Elegant crescent moon
                val moonRadius = r * 0.78f
                val path = Path().apply {
                    // Outer arc
                    arcTo(
                        rect = androidx.compose.ui.geometry.Rect(
                            center.x - moonRadius,
                            center.y - moonRadius,
                            center.x + moonRadius,
                            center.y + moonRadius
                        ),
                        startAngleDegrees = -110f,
                        sweepAngleDegrees = 220f,
                        forceMoveTo = true
                    )
                    // Inner subtracting arc to create crescent
                    arcTo(
                        rect = androidx.compose.ui.geometry.Rect(
                            center.x - moonRadius * 0.35f,
                            center.y - moonRadius,
                            center.x + moonRadius * 1.05f,
                            center.y + moonRadius
                        ),
                        startAngleDegrees = 110f,
                        sweepAngleDegrees = -220f,
                        forceMoveTo = false
                    )
                    close()
                }

                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(width = 1.4f, cap = StrokeCap.Round)
                )
            }

            IntentSymbolType.STAR -> {
                // 4-pointed sparkle celestial star
                val starPath = Path().apply {
                    val longR = r * 0.95f
                    val shortR = r * 0.24f

                    moveTo(center.x, center.y - longR)
                    quadraticTo(center.x, center.y, center.x + longR, center.y)
                    quadraticTo(center.x, center.y, center.x, center.y + longR)
                    quadraticTo(center.x, center.y, center.x - longR, center.y)
                    quadraticTo(center.x, center.y, center.x, center.y - longR)
                    close()
                }

                drawPath(
                    path = starPath,
                    color = tint
                )
            }
        }
    }
}

/**
 * Zodiac Wheel Visual — Twelve sign glyphs placed at exact 30° sectors.
 * Renders in full monochrome with:
 * - Fixed apex pointer at 0° marker
 * - 90s linear infinite spinning zodiac band with degree ticks and spokes
 * - 12 exact sign glyphs
 * - Center pulsing star (3.2s ease-in-out pulse)
 */
@Composable
fun ZodiacWheelVisual(
    modifier: Modifier = Modifier,
    size: Dp = 270.dp,
    contentColor: Color = MaterialTheme.colorScheme.onBackground
) {
    val infiniteTransition = rememberInfiniteTransition(label = "zodiac_wheel_transition")

    // 90s linear infinite rotation of the wheel
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 90000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wheel_spin"
    )

    // Center star 3.2s ease-in-out pulse (scale 1.0 to 1.18)
    val starScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_pulse"
    )

    // Parse glyph path strings once
    val glyphPaths = remember {
        val parser = PathParser()
        fun p(d: String): Path = parser.parsePathString(d).toPath()
        listOf(
            // 0: Aries
            listOf(
                p("M0,-6 V34"),
                p("M0,-6 C-3,-22 -13,-32 -24,-31 C-35,-30 -40,-19 -35,-10 C-31,-3 -23,-4 -21,-11"),
                p("M0,-6 C3,-22 13,-32 24,-31 C35,-30 40,-19 35,-10 C31,-3 23,-4 21,-11")
            ),
            // 1: Taurus paths
            listOf(
                p("M-15,-2 C-26,-8 -32,-19 -30,-31"),
                p("M15,-2 C26,-8 32,-19 30,-31")
            ),
            // 2: Gemini
            listOf(
                p("M-15,-21 V21"),
                p("M15,-21 V21"),
                p("M-31,-27 C-19,-19 19,-19 31,-27"),
                p("M-31,27 C-19,19 19,19 31,27")
            ),
            // 3: Cancer paths
            listOf(
                p("M-6,-16 C5,-25 21,-23 31,-14"),
                p("M6,16 C-5,25 -21,23 -31,14")
            ),
            // 4: Leo paths
            listOf(
                p("M-17,-3 C-17,9 -9,16 1,15 C13,14 19,5 16,-3 C13,-10 4,-10 2,-3 C0,4 8,9 15,7 C23,5 27,-1 29,-9")
            ),
            // 5: Virgo
            listOf(
                p("M-31,17 V-5 C-31,-15 -19,-15 -19,-5 V17"),
                p("M-19,-5 C-19,-15 -7,-15 -7,-5 V17"),
                p("M-7,-5 C-7,-15 5,-15 5,-5 V23 C5,33 15,37 22,32 C29,27 28,17 20,16 C12,15 2,21 5,27 C8,33 18,34 26,29")
            ),
            // 6: Libra
            listOf(
                p("M-32,26 H32"),
                p("M-16,26 V12 C-16,-2 -9,-12 0,-12 C9,-12 16,-2 16,12 V26")
            ),
            // 7: Scorpio
            listOf(
                p("M-31,17 V-5 C-31,-15 -19,-15 -19,-5 V17"),
                p("M-19,-5 C-19,-15 -7,-15 -7,-5 V17"),
                p("M-7,-5 C-7,-15 5,-15 5,-5 V9 C5,21 13,27 21,23 C28,19 30,12 30,-4"),
                p("M23,2 L30,-4 L37,2")
            ),
            // 8: Sagittarius
            listOf(
                p("M-26,26 L26,-26"),
                p("M8,-26 H26 V-8"),
                p("M-14,-2 L2,14")
            ),
            // 9: Capricorn
            listOf(
                p("M-30,16 V-6 C-30,-16 -18,-16 -18,-6 V8 C-18,22 -10,29 0,28")
            ),
            // 10: Aquarius
            listOf(
                p("M-32,-9 L-24,-17 L-16,-9 L-8,-17 L0,-9 L8,-17 L16,-9 L24,-17 L32,-9"),
                p("M-32,9 L-24,1 L-16,9 L-8,1 L0,9 L8,1 L16,9 L24,1 L32,9")
            ),
            // 11: Pisces
            listOf(
                p("M-16,-32 C-26,-12 -26,12 -16,32"),
                p("M16,-32 C26,-12 26,12 16,32"),
                p("M-30,0 H30")
            )
        )
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val s = minOf(this.size.width, this.size.height) / 400f

            // Fixed apex pointer at 0° (top)
            val apexPath = Path().apply {
                moveTo(center.x, center.y - 194f * s)
                lineTo(center.x + 9f * s, center.y - 176f * s)
                lineTo(center.x - 9f * s, center.y - 176f * s)
                close()
            }
            drawPath(path = apexPath, color = contentColor)

            // Inner hairline circle (radius 92)
            drawCircle(
                color = contentColor.copy(alpha = 0.25f),
                radius = 92f * s,
                center = center,
                style = Stroke(width = 1f * s)
            )

            // Center pulsing star (zw-pop)
            val starS = s * starScale
            val starPath = Path().apply {
                moveTo(center.x, center.y - 18f * starS)
                lineTo(center.x + 4f * starS, center.y - 4f * starS)
                lineTo(center.x + 18f * starS, center.y)
                lineTo(center.x + 4f * starS, center.y + 4f * starS)
                lineTo(center.x, center.y + 18f * starS)
                lineTo(center.x - 4f * starS, center.y + 4f * starS)
                lineTo(center.x - 18f * starS, center.y)
                lineTo(center.x - 4f * starS, center.y - 4f * starS)
                close()
            }
            drawPath(path = starPath, color = contentColor)

            // Spinning Zodiac Wheel Group (90s linear rotation)
            withTransform({
                rotate(rotationAngle, pivot = center)
            }) {
                // Outer hairline (r = 186)
                drawCircle(
                    color = contentColor.copy(alpha = 0.35f),
                    radius = 186f * s,
                    center = center,
                    style = Stroke(width = 1f * s)
                )

                // Major degree ticks: every 30° (r 168 to 178)
                for (deg in 0 until 360 step 30) {
                    withTransform({
                        rotate(deg.toFloat(), pivot = center)
                    }) {
                        drawLine(
                            color = contentColor.copy(alpha = 0.8f),
                            start = Offset(center.x, center.y - 178f * s),
                            end = Offset(center.x, center.y - 168f * s),
                            strokeWidth = 1.6f * s
                        )
                    }
                }

                // Minor degree ticks: every 10° (r 168 to 174)
                for (deg in 0 until 360 step 10) {
                    if (deg % 30 != 0) {
                        withTransform({
                            rotate(deg.toFloat(), pivot = center)
                        }) {
                            drawLine(
                                color = contentColor.copy(alpha = 0.45f),
                                start = Offset(center.x, center.y - 174f * s),
                                end = Offset(center.x, center.y - 168f * s),
                                strokeWidth = 0.9f * s
                            )
                        }
                    }
                }

                // Glyph band: two concentric rings (r = 164 and r = 126)
                drawCircle(
                    color = contentColor,
                    radius = 164f * s,
                    center = center,
                    style = Stroke(width = 2.2f * s)
                )
                drawCircle(
                    color = contentColor,
                    radius = 126f * s,
                    center = center,
                    style = Stroke(width = 2.2f * s)
                )

                // Sector spokes at exact 15° + k·30° boundaries (from r 164 to 126)
                for (k in 0..11) {
                    val spokeDeg = 15f + k * 30f
                    withTransform({
                        rotate(spokeDeg, pivot = center)
                    }) {
                        drawLine(
                            color = contentColor.copy(alpha = 0.85f),
                            start = Offset(center.x, center.y - 164f * s),
                            end = Offset(center.x, center.y - 126f * s),
                            strokeWidth = 1.2f * s
                        )
                    }
                }

                // 12 sign glyphs in each 30° sector (centered at r = 145)
                val glyphStroke = Stroke(
                    width = 7f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
                for (k in 0..11) {
                    val angle = k * 30f
                    withTransform({
                        rotate(angle, pivot = center)
                        translate(left = center.x, top = center.y - 145f * s)
                        scale(scaleX = 0.32f * s, scaleY = 0.32f * s, pivot = Offset.Zero)
                    }) {
                        // Extra geometric elements for specific glyphs
                        when (k) {
                            1 -> { // Taurus circle
                                drawCircle(
                                    color = contentColor,
                                    radius = 21f,
                                    center = Offset(0f, 13f),
                                    style = glyphStroke
                                )
                            }
                            3 -> { // Cancer circles
                                drawCircle(
                                    color = contentColor,
                                    radius = 11f,
                                    center = Offset(-16f, -11f),
                                    style = glyphStroke
                                )
                                drawCircle(
                                    color = contentColor,
                                    radius = 11f,
                                    center = Offset(16f, 11f),
                                    style = glyphStroke
                                )
                            }
                            4 -> { // Leo circle
                                drawCircle(
                                    color = contentColor,
                                    radius = 10f,
                                    center = Offset(-17f, -13f),
                                    style = glyphStroke
                                )
                            }
                            9 -> { // Capricorn circle
                                drawCircle(
                                    color = contentColor,
                                    radius = 9f,
                                    center = Offset(12f, 20f),
                                    style = glyphStroke
                                )
                            }
                        }

                        // Draw path segments for this glyph
                        glyphPaths.getOrNull(k)?.forEach { path ->
                            drawPath(
                                path = path,
                                color = contentColor,
                                style = glyphStroke
                            )
                        }
                    }
                }
            }
        }
    }
}


