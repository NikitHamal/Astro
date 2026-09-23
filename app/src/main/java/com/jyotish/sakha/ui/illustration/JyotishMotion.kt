package com.jyotish.sakha.ui.illustration

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * Shared motion vocabulary for JyotishSakha illustrations.
 *
 * Every illustrative animation in the app pulls its timing and easing from here so that a
 * diya flame, an orbiting graha and a revealing kundali all feel like they belong to the
 * same hand. Screens never hand-roll `rememberInfiniteTransition` for decorative art.
 */
object JyotishMotion {

    /** Slow in-and-out swell. Flames, halos, anything that should feel alive but still. */
    const val BreathMillis = 3200

    /** Gentle vertical float. Objects suspended in space. */
    const val DriftMillis = 5200

    /** One full revolution. Deliberately slow — the sky is not in a hurry. */
    const val OrbitMillis = 24000

    /** Entry reveal for an illustration appearing on screen. */
    const val RevealMillis = 900

    /** Travelling highlight along a path or edge. */
    const val ShimmerMillis = 2200

    /** The house easing: calm, slightly weighted, never bouncy. */
    val Calm: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    /** For anything that rotates or travels at a constant rate. */
    val Steady: Easing = LinearEasing
}

/**
 * Set to false to freeze every illustration in this subtree at its resting pose.
 *
 * Useful for screenshot tests, low-power modes, and for screens that are already busy
 * enough without decorative motion competing for attention.
 */
val LocalIllustrationMotion = compositionLocalOf { true }

@Composable
@ReadOnlyComposable
fun illustrationMotionEnabled(): Boolean =
    LocalIllustrationMotion.current && !LocalInspectionMode.current

/**
 * Swells between [from] and [to] and back. Returns the midpoint when motion is disabled,
 * so a frozen illustration sits at its average weight rather than at an extreme.
 */
@Composable
fun rememberBreath(
    periodMillis: Int = JyotishMotion.BreathMillis,
    from: Float = 0.96f,
    to: Float = 1.04f,
    label: String = "breath"
): Float {
    if (!illustrationMotionEnabled()) return (from + to) / 2f
    val transition = rememberInfiniteTransition(label = label)
    val value by transition.animateFloat(
        initialValue = from,
        targetValue = to,
        animationSpec = infiniteRepeatable(
            animation = tween(periodMillis, easing = JyotishMotion.Calm),
            repeatMode = RepeatMode.Reverse
        ),
        label = label
    )
    return value
}

/** Signed offset in the range -[distance]..[distance]. Feed straight into a translation. */
@Composable
fun rememberDrift(
    periodMillis: Int = JyotishMotion.DriftMillis,
    distance: Float = 4f,
    label: String = "drift"
): Float = rememberBreath(periodMillis, -distance, distance, label)

/** Continuous rotation in degrees, 0..360, restarting cleanly. */
@Composable
fun rememberSpin(
    periodMillis: Int = JyotishMotion.OrbitMillis,
    label: String = "spin"
): Float {
    if (!illustrationMotionEnabled()) return 0f
    val transition = rememberInfiniteTransition(label = label)
    val value by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(periodMillis, easing = JyotishMotion.Steady),
            repeatMode = RepeatMode.Restart
        ),
        label = label
    )
    return value
}

/** Normalised 0..1 sawtooth. For dash phases, travelling highlights and progress sweeps. */
@Composable
fun rememberPhase(
    periodMillis: Int = JyotishMotion.ShimmerMillis,
    label: String = "phase"
): Float {
    if (!illustrationMotionEnabled()) return 0f
    val transition = rememberInfiniteTransition(label = label)
    val value by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(periodMillis, easing = JyotishMotion.Steady),
            repeatMode = RepeatMode.Restart
        ),
        label = label
    )
    return value
}

/**
 * Runs 0 -> 1 once when [key] changes. Illustrations use this to draw themselves on
 * instead of popping into existence. Returns 1f (fully drawn) when motion is disabled.
 */
@Composable
fun rememberReveal(
    key: Any? = Unit,
    durationMillis: Int = JyotishMotion.RevealMillis,
    delayMillis: Int = 0
): Float {
    if (!illustrationMotionEnabled()) return 1f
    var started by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) { started = true }
    val value by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis, delayMillis, JyotishMotion.Calm),
        label = "reveal"
    )
    return value
}

/** Scale swell. Prefer this over animating a Dp size — it never triggers relayout. */
@Composable
fun Modifier.breathingScale(
    periodMillis: Int = JyotishMotion.BreathMillis,
    from: Float = 0.97f,
    to: Float = 1.03f
): Modifier {
    val scale = rememberBreath(periodMillis, from, to, "breathing_scale")
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Slow vertical float, in pixels at the current density. */
@Composable
fun Modifier.floating(
    periodMillis: Int = JyotishMotion.DriftMillis,
    distanceDp: Float = 4f
): Modifier {
    val offset = rememberDrift(periodMillis, distanceDp, "floating")
    return this.graphicsLayer { translationY = offset * density }
}

/** Constant rotation. */
@Composable
fun Modifier.orbiting(periodMillis: Int = JyotishMotion.OrbitMillis): Modifier {
    val angle = rememberSpin(periodMillis, "orbiting")
    return this.graphicsLayer { rotationZ = angle }
}
