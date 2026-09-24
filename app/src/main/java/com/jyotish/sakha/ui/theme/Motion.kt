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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * JyotishSakha motion — Material 3 Expressive.
 *
 * Every animation in the app is drawn from one [MotionScheme]. The scheme
 * splits motion into two families and the split is the whole idea:
 *
 *  - **Spatial** specs move things. They are springs, and expressive springs
 *    are slightly underdamped, so a card that slides in overshoots a hair and
 *    settles. That overshoot is what makes the app feel like it has weight
 *    rather than like it is playing back a timeline.
 *  - **Effects** specs change things without moving them — colour, alpha,
 *    elevation. They are critically damped: never bounce a colour.
 *
 * Nothing here is a duration any more. A spring interrupted mid-flight
 * continues from its current velocity, which is why a user who taps three tabs
 * in a row sees one continuous movement instead of three restarts. Durations
 * are kept below only for the two things that genuinely need a clock: the
 * stagger delay and the shimmer sweep.
 *
 * The onboarding flow is still the reference — its step transition is
 * [forwardStep] / [backwardStep], and the rest of the app shares it.
 */
object JyotishMotion {

    /**
     * The scheme, resolved once. [MotionScheme.expressive] is a plain factory,
     * not a composable, so the specs below can be read from draw scopes and
     * from Navigation's non-composable transition lambdas alike — the one
     * reason this object exists instead of call sites reading
     * `MaterialTheme.motionScheme` directly.
     */
    private val Scheme: MotionScheme = MotionScheme.expressive()

    // --- Spatial: things that move ----------------------------------------

    /** Press feedback and anything that must land before the finger lifts. */
    fun <T> quick(): FiniteAnimationSpec<T> = Scheme.fastSpatialSpec()

    /** Chip selection, inline expand, indicator travel. */
    fun <T> short(): FiniteAnimationSpec<T> = Scheme.fastSpatialSpec()

    /** The default: content swaps, list reveals, sheet movement. */
    fun <T> standard(): FiniteAnimationSpec<T> = Scheme.defaultSpatialSpec()

    /** Arrivals. Same spring as [standard]; entrance is a direction, not a speed. */
    fun <T> enter(): FiniteAnimationSpec<T> = Scheme.defaultSpatialSpec()

    /** Departures. Faster, because nobody watches a thing leave. */
    fun <T> exit(): FiniteAnimationSpec<T> = Scheme.fastSpatialSpec()

    /** Hero moments: the splash reveal, a chart finishing its first draw. */
    fun <T> emphasized(): FiniteAnimationSpec<T> = Scheme.slowSpatialSpec()

    /**
     * Data animating *as information* — a meter filling, a score counting up.
     * Slow and spatial on purpose: the travel is the message, so it is given
     * enough time to be read as a quantity rather than a state flip.
     */
    fun <T> data(): FiniteAnimationSpec<T> = Scheme.slowSpatialSpec()

    // --- Effects: things that change in place ------------------------------

    /** Colour transitions. Critically damped — a hue must never overshoot. */
    val colorSpec: FiniteAnimationSpec<Color> = Scheme.fastEffectsSpec()

    /** Alpha, tint and elevation cross-fades. */
    fun <T> effects(): FiniteAnimationSpec<T> = Scheme.defaultEffectsSpec()

    /** The fastest fade the system has; for state that must not read as motion. */
    fun <T> fastEffects(): FiniteAnimationSpec<T> = Scheme.fastEffectsSpec()

    // --- Typed conveniences ------------------------------------------------

    /** Layout size changes inside a card (expand/collapse). */
    val sizeSpec: FiniteAnimationSpec<IntSize> = Scheme.defaultSpatialSpec()

    /** Offsets that should feel physical rather than timed. */
    val offsetSpec: FiniteAnimationSpec<IntOffset> = Scheme.defaultSpatialSpec()

    /** The tab indicator and anything else that tracks a finger. */
    val indicatorSpec: FiniteAnimationSpec<Dp> = Scheme.fastSpatialSpec()

    /** The same curve for an indicator animated as a fraction of its track. */
    val indicatorFractionSpec: FiniteAnimationSpec<Float> = Scheme.fastSpatialSpec()

    /** Press scale — just enough to acknowledge the touch. */
    val pressSpec: FiniteAnimationSpec<Float> = Scheme.fastSpatialSpec()

    /** How far a pressed surface dips. */
    const val PressedScale = 0.97f

    /** How far a pressed *tile* dips — larger targets can take more. */
    const val PressedScaleLarge = 0.96f

    // --- The two places a clock is still the right tool --------------------

    /** Per-item delay when a list staggers in. Kept short so long lists finish. */
    const val StaggerStepMs = 36

    /** Beyond this index items appear together; staggering a long list feels slow. */
    const val StaggerMaxItems = 8

    /** One pass of the skeleton highlight. */
    const val ShimmerSweepMs = 1150

    // --- Legacy duration/easing constants ---------------------------------
    // Retained because a few Canvas-driven illustrations key their own
    // infinite transitions off a duration, which a spring cannot express.
    // Nothing in the component layer reads these.

    const val Instant = 120
    const val Quick = 180
    const val Short = 240
    const val Standard = 320
    const val Emphasized = 380
    const val Slow = 520

    val Standard_: Easing = FastOutSlowInEasing
    val Decelerate: Easing = LinearOutSlowInEasing
    val Accelerate: Easing = FastOutLinearInEasing
    val EmphasizedEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    // --- Composed transitions ---------------------------------------------

    /**
     * Horizontal step forward — the onboarding transition, shared app-wide.
     *
     * The outgoing panel travels half as far as the incoming one. Equal travel
     * reads as a filmstrip; unequal travel reads as one card being dealt over
     * another, which is what a step forward actually is.
     */
    fun forwardStep(offsetFraction: Float = StepOffsetFraction): ContentTransform =
        (slideInHorizontally(
            animationSpec = standard(),
            initialOffsetX = { width -> (width * offsetFraction).toInt() }
        ) + fadeIn(animationSpec = effects()))
            .togetherWith(
                slideOutHorizontally(
                    animationSpec = standard(),
                    targetOffsetX = { width -> -(width * offsetFraction / 2f).toInt() }
                ) + fadeOut(animationSpec = fastEffects())
            )

    /** Horizontal step back — the mirror of [forwardStep]. */
    fun backwardStep(offsetFraction: Float = StepOffsetFraction): ContentTransform =
        (slideInHorizontally(
            animationSpec = standard(),
            initialOffsetX = { width -> -(width * offsetFraction / 2f).toInt() }
        ) + fadeIn(animationSpec = effects()))
            .togetherWith(
                slideOutHorizontally(
                    animationSpec = standard(),
                    targetOffsetX = { width -> (width * offsetFraction).toInt() }
                ) + fadeOut(animationSpec = fastEffects())
            )

    // --- Disclosure --------------------------------------------------------

    /** A section opening: height leads, content fades in behind it. */
    fun expandIn(): EnterTransition =
        expandVertically(animationSpec = standard()) + fadeIn(animationSpec = effects())

    /** The same section closing, quicker — the reader is already done with it. */
    fun collapseOut(): ExitTransition =
        shrinkVertically(animationSpec = exit()) + fadeOut(animationSpec = fastEffects())

    // --- Navigation --------------------------------------------------------
    // Destination transitions, split into the four slots Navigation asks for.
    // Same springs as [forwardStep]: pushing a screen and stepping through
    // onboarding should feel like the same gesture.

    /** A pushed destination arrives from the trailing edge. */
    fun navEnter(): EnterTransition =
        slideInHorizontally(
            animationSpec = standard(),
            initialOffsetX = { width -> (width * NavOffsetFraction).toInt() }
        ) + fadeIn(animationSpec = effects())

    /** The screen underneath recedes a little rather than leaving entirely. */
    fun navExit(): ExitTransition =
        slideOutHorizontally(
            animationSpec = standard(),
            targetOffsetX = { width -> -(width * NavOffsetFraction / 2).toInt() }
        ) + fadeOut(animationSpec = fastEffects())

    /** Going back: the parent comes forward from where it receded to. */
    fun navPopEnter(): EnterTransition =
        slideInHorizontally(
            animationSpec = standard(),
            initialOffsetX = { width -> -(width * NavOffsetFraction / 2).toInt() }
        ) + fadeIn(animationSpec = effects())

    /** Going back: the child leaves the way it came in. */
    fun navPopExit(): ExitTransition =
        slideOutHorizontally(
            animationSpec = standard(),
            targetOffsetX = { width -> (width * NavOffsetFraction).toInt() }
        ) + fadeOut(animationSpec = fastEffects())

    /**
     * How far a destination travels, as a fraction of screen width. Well under
     * a full screen: a partial slide reads as depth, a full one reads as a
     * carousel and costs more overdraw for the length of the animation.
     */
    private const val NavOffsetFraction = 0.28f

    /** The onboarding step travels a little further than a navigation push. */
    private const val StepOffsetFraction = 0.32f

    /**
     * Swap in place. Used wherever content changes but its position does not —
     * tab bodies, a value that recalculates, an empty state becoming a list.
     */
    fun fadeThrough(): ContentTransform =
        fadeIn(animationSpec = effects()).togetherWith(fadeOut(animationSpec = fastEffects()))
}
