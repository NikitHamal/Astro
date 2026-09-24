package com.jyotish.sakha.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * JyotishSakha motion.
 *
 * Every animation in the app is built from the four durations and three
 * easings below. The intent is that motion reads as one hand: things that
 * arrive decelerate, things that leave accelerate, and things that merely
 * change state cross-fade without moving.
 *
 * The onboarding flow is the reference — its step transition is [forwardStep]
 * / [backwardStep], and the rest of the app now shares it.
 */
object JyotishMotion {

    // --- Durations (ms) ----------------------------------------------------
    /** Colour and alpha flips that must not be noticed as motion. */
    const val Instant = 120
    /** Press feedback, ripple-adjacent scale. */
    const val Quick = 180
    /** Chip selection, inline expand, meter fill start. */
    const val Short = 240
    /** The default: content swaps, list reveals, tab indicator. */
    const val Standard = 320
    /** Screen-level entrances that should feel deliberate. */
    const val Emphasized = 380
    /** Data that animates *as information* — progress, counters, meters. */
    const val Slow = 520

    // --- Easings -----------------------------------------------------------
    /** Symmetric; the default for anything that both starts and ends on screen. */
    val Standard_: Easing = FastOutSlowInEasing
    /** Entering. Fast out of the gate, settles gently. */
    val Decelerate: Easing = LinearOutSlowInEasing
    /** Leaving. Starts calmly, exits quickly — keeps exits from lingering. */
    val Accelerate: Easing = FastOutLinearInEasing
    /** Expressive arrival, used for hero and reveal moments only. */
    val EmphasizedEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // --- Reusable specs ----------------------------------------------------
    fun <T> quick(): FiniteAnimationSpec<T> = tween(Quick, easing = Standard_)
    fun <T> short(): FiniteAnimationSpec<T> = tween(Short, easing = Standard_)
    fun <T> standard(): FiniteAnimationSpec<T> = tween(Standard, easing = Standard_)
    fun <T> enter(): FiniteAnimationSpec<T> = tween(Standard, easing = Decelerate)
    fun <T> exit(): FiniteAnimationSpec<T> = tween(Short, easing = Accelerate)
    fun <T> emphasized(): FiniteAnimationSpec<T> = tween(Emphasized, easing = EmphasizedEasing)
    fun <T> data(): FiniteAnimationSpec<T> = tween(Slow, easing = Standard_)

    /** Colour transitions — always [Instant], so a theme flip never "slides". */
    val colorSpec: FiniteAnimationSpec<Color> = tween(Instant, easing = Standard_)

    /** Layout size changes inside a card (expand/collapse). */
    val sizeSpec: FiniteAnimationSpec<IntSize> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    /** Offsets that should feel physical rather than timed. */
    val offsetSpec: FiniteAnimationSpec<IntOffset> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    /** The tab indicator and anything else that tracks a finger. */
    val indicatorSpec: FiniteAnimationSpec<Dp> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    /** Press scale — just enough to acknowledge the touch. */
    val pressSpec: FiniteAnimationSpec<Float> =
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh)
    const val PressedScale = 0.97f

    /** Per-item delay when a list staggers in. Kept short so long lists finish. */
    const val StaggerStepMs = 40
    /** Beyond this index items appear together; staggering a long list feels slow. */
    const val StaggerMaxItems = 8

    // --- Composed transitions ---------------------------------------------
    /** Horizontal step forward — the onboarding transition, shared app-wide. */
    fun forwardStep(offsetFraction: Float = 0.30f): ContentTransform =
        (slideInHorizontally(
            animationSpec = tween(Emphasized, easing = Standard_),
            initialOffsetX = { width -> (width * offsetFraction).toInt() }
        ) + fadeIn(animationSpec = tween(Standard, easing = Decelerate)))
            .togetherWith(
                slideOutHorizontally(
                    animationSpec = tween(Emphasized - 30, easing = Standard_),
                    targetOffsetX = { width -> -(width * offsetFraction).toInt() }
                ) + fadeOut(animationSpec = tween(Short, easing = Accelerate))
            )

    /** Horizontal step back — the mirror of [forwardStep]. */
    fun backwardStep(offsetFraction: Float = 0.30f): ContentTransform =
        (slideInHorizontally(
            animationSpec = tween(Emphasized, easing = Standard_),
            initialOffsetX = { width -> -(width * offsetFraction).toInt() }
        ) + fadeIn(animationSpec = tween(Standard, easing = Decelerate)))
            .togetherWith(
                slideOutHorizontally(
                    animationSpec = tween(Emphasized - 30, easing = Standard_),
                    targetOffsetX = { width -> (width * offsetFraction).toInt() }
                ) + fadeOut(animationSpec = tween(Short, easing = Accelerate))
            )

    // --- Disclosure --------------------------------------------------------
    // Expanding a card or a section. Opening is unhurried because the reader
    // asked for it; closing is quick because they are already done with it.

    /** A section opening: height leads, content fades in behind it. */
    fun expandIn(): EnterTransition =
        expandVertically(animationSpec = tween(Short, easing = Decelerate)) +
            fadeIn(animationSpec = tween(Standard, easing = Decelerate))

    /** The same section closing, in about half the time. */
    fun collapseOut(): ExitTransition =
        shrinkVertically(animationSpec = tween(Quick, easing = Accelerate)) +
            fadeOut(animationSpec = tween(Instant, easing = Accelerate))

    // --- Navigation --------------------------------------------------------
    // Destination transitions, split into the four slots Navigation asks for.
    // Same timings as [forwardStep]: pushing a screen and stepping through
    // onboarding should feel like the same gesture.

    /** A pushed destination arrives from the trailing edge. */
    fun navEnter(): EnterTransition =
        slideInHorizontally(
            animationSpec = tween(Emphasized, easing = Standard_),
            initialOffsetX = { width -> (width * NavOffsetFraction).toInt() }
        ) + fadeIn(animationSpec = tween(Standard, easing = Decelerate))

    /** The screen underneath recedes a little rather than leaving entirely. */
    fun navExit(): ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(Emphasized, easing = Standard_),
            targetOffsetX = { width -> -(width * NavOffsetFraction / 2).toInt() }
        ) + fadeOut(animationSpec = tween(Short, easing = Accelerate))

    /** Going back: the parent comes forward from where it receded to. */
    fun navPopEnter(): EnterTransition =
        slideInHorizontally(
            animationSpec = tween(Emphasized, easing = Standard_),
            initialOffsetX = { width -> -(width * NavOffsetFraction / 2).toInt() }
        ) + fadeIn(animationSpec = tween(Standard, easing = Decelerate))

    /** Going back: the child leaves the way it came in. */
    fun navPopExit(): ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(Emphasized, easing = Standard_),
            targetOffsetX = { width -> (width * NavOffsetFraction).toInt() }
        ) + fadeOut(animationSpec = tween(Short, easing = Accelerate))

    /**
     * How far a destination travels, as a fraction of screen width. Well under
     * a full screen: a partial slide reads as depth, a full one reads as a
     * carousel and costs more overdraw for the length of the animation.
     */
    private const val NavOffsetFraction = 0.28f

    /**
     * Swap in place. Used wherever content changes but its position does not —
     * tab bodies, a value that recalculates, an empty state becoming a list.
     */
    fun fadeThrough(): ContentTransform =
        fadeIn(animationSpec = tween(Standard, delayMillis = 60, easing = Decelerate))
            .togetherWith(fadeOut(animationSpec = tween(Instant, easing = Accelerate)))
}
