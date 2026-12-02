package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens

/**
 * Shared motion behaviours.
 *
 * Anything that animates in more than one place lives here so the app moves
 * with one hand. All of it animates on the render thread where it can —
 * `graphicsLayer` for scale and alpha, `drawWithCache` for the shimmer — so a
 * running animation never invalidates layout or re-runs composition.
 */

/**
 * Press feedback: the surface dips [JyotishMotion.PressedScale] and springs
 * back. Applied via `graphicsLayer`, so pressing a card costs a draw, not a
 * relayout of everything inside it.
 */
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) JyotishMotion.PressedScale else 1f,
        animationSpec = JyotishMotion.pressSpec,
        label = "press-scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * A clickable that both scales on press and keeps the platform ripple.
 * Prefer this over a bare `clickable` on cards and tiles.
 */
fun Modifier.pressableCard(
    enabled: Boolean = true,
    indication: Indication? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val effectiveIndication = indication ?: ripple()
    this
        .pressScale(interactionSource)
        .clickable(
            interactionSource = interactionSource,
            indication = effectiveIndication,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Staggered entrance for a list item.
 *
 * [index] delays the reveal so a screen's content arrives as a cascade rather
 * than a slab. The delay is capped at [JyotishMotion.StaggerMaxItems] because
 * a hundred-row list staggered end to end just reads as slow.
 */
@Composable
fun StaggeredReveal(
    index: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        content()
        return
    }
    // `visible` starts false and flips after this item's turn in the cascade,
    // so the item has a state to animate *from*. The delay lives here rather
    // than in the animation spec because the animation is now a spring, and a
    // spring has no timeline to hang a `delayMillis` on. Waiting to *start* is
    // also the better model: each item runs the identical spring, staggered,
    // instead of N differently-parameterised tweens.
    //
    // Keyed on Unit: a scroll back to this item must not replay the entrance.
    var visible by remember { mutableStateOf(false) }
    val delayMs = (index.coerceAtMost(JyotishMotion.StaggerMaxItems)) *
        JyotishMotion.StaggerStepMs
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = JyotishMotion.effects()) +
            slideInVertically(
                animationSpec = JyotishMotion.enter(),
                initialOffsetY = { height -> height / 6 }
            )
    ) {
        content()
    }
}

/**
 * Skeleton placeholder. A single sweeping highlight drawn straight into the
 * layer — no child composables, no recomposition while it runs.
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    cornerRadius: Dp = JyotishTokens.ChipCornerRadius
) {
    val base = AppTheme.ChipBackground
    val highlight = AppTheme.DividerColor
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(JyotishMotion.ShimmerSweepMs, easing = JyotishMotion.Standard_),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer-progress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .drawWithCache {
                // The brush is rebuilt only when size or progress changes, and
                // the draw itself is a single rect — cheap enough to run at
                // 120Hz behind a whole loading screen.
                val width = size.width
                val sweep = width * 0.6f
                val start = -sweep + (width + sweep) * progress
                val brush = Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(start, 0f),
                    end = Offset(start + sweep, 0f)
                )
                onDrawBehind { drawRect(brush) }
            }
    )
}

/**
 * Loading state, centred in whatever space it is given.
 *
 * Material 3 Expressive's [LoadingIndicator]: a shape that morphs through the
 * shape family while it rotates, rather than an arc chasing its own tail. The
 * difference is not decoration — a spinning arc is the single most generic
 * thing an Android app can put on screen, and this app spends a lot of time
 * computing ephemerides. What the user waits in front of should look like it
 * belongs to the thing they are waiting for.
 *
 * @param contained Draw the indicator inside its own container. Use it when
 *   the indicator sits over content rather than in empty space, where a bare
 *   shape has nothing to read against.
 */
@Composable
fun JyotishLoadingState(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    contained: Boolean = false
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        if (contained) {
            ContainedLoadingIndicator(
                modifier = Modifier.size(size),
                indicatorColor = AppTheme.AccentPrimary,
                containerColor = AppTheme.ChipBackground
            )
        } else {
            LoadingIndicator(
                modifier = Modifier.size(size),
                color = AppTheme.AccentPrimary
            )
        }
    }
}

/**
 * Skeleton for a card that is still loading. Mirrors the real card's shape so
 * the swap to content does not shift the page.
 */
@Composable
fun JyotishCardSkeleton(
    modifier: Modifier = Modifier,
    lines: Int = 3
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(JyotishTokens.CardCornerRadius))
            .background(AppTheme.CardBackground)
            .border(
                JyotishTokens.HairlineWidth,
                AppTheme.BorderColor,
                RoundedCornerShape(JyotishTokens.CardCornerRadius)
            )
            .padding(JyotishTokens.CardPadding),
        verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
    ) {
        ShimmerBox(height = 20.dp, modifier = Modifier.fillMaxWidth(0.5f))
        repeat(lines) { line ->
            ShimmerBox(
                height = 12.dp,
                modifier = Modifier.fillMaxWidth(if (line == lines - 1) 0.7f else 1f)
            )
        }
    }
}

/** Rotates a chevron to track an expanded/collapsed state. */
@Composable
fun rememberChevronRotation(expanded: Boolean): State<Float> =
    animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = JyotishMotion.short(),
        label = "chevron"
    )

/** Animated fill fraction for meters and progress bars. */
@Composable
fun rememberAnimatedFraction(target: Float): State<Float> =
    animateFloatAsState(
        targetValue = target.coerceIn(0f, 1f),
        animationSpec = JyotishMotion.data(),
        label = "fraction"
    )

/** Fade/slide wrapper used by screens that reveal a whole section at once. */
@Composable
fun SectionReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = JyotishMotion.enter()) +
            slideInVertically(
                animationSpec = JyotishMotion.enter(),
                initialOffsetY = { it / 8 }
            )
    ) {
        content()
    }
}

/** Shorthand for a hairline-thin tinted scrim behind a highlighted row. */
@Composable
fun BoxScope.HighlightWash(color: Color, alpha: Float = 0.08f) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(color.copy(alpha = alpha))
    )
}
