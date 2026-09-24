package com.jyotish.sakha.ui.components.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishFontSizes
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.caps
import com.jyotish.sakha.ui.theme.displayCaps

// ============================================================================
// JYOTISHSAKHA PRIMITIVES
//
// The shared vocabulary every screen is assembled from. These carry the design
// system; screens carry only content. Changing a primitive here is how the app
// gets restyled — sixty-one screens share the header alone.
//
// Material 3 Expressive shows up here as three specific things, not as a
// repaint:
//
//   * **Shape responds to touch.** Every affordance in this file morphs its
//     corner while held. It is the cheapest possible feedback — no colour, no
//     elevation, no ripple to tune — and because the spring is the app's own,
//     a press feels like the same material as a page transition.
//   * **Containers, not discs.** Badges are squircles. A circle is what an
//     avatar is; a squircle reads as a slot something was placed into, which
//     is what a planet glyph in a table actually is.
//   * **Progress is shaped.** The loading state is the expressive
//     LoadingIndicator — a morphing polygon — rather than a spinning arc, so
//     waiting looks like part of this app instead of part of Android.
// ============================================================================

/**
 * A shape that tightens while pressed.
 *
 * The morph is deliberately small (a pill dropping to a rounded rectangle is
 * about as far as it goes) and deliberately fast. It is legible as *response*
 * rather than as animation; if you notice it as an animation, it is too big.
 */
@Composable
fun rememberPressShape(
    interactionSource: InteractionSource,
    rest: Dp,
    pressed: Dp
): Shape {
    val isPressed by interactionSource.collectIsPressedAsState()
    val radius by animateDpAsState(
        targetValue = if (isPressed) pressed else rest,
        animationSpec = JyotishMotion.short(),
        label = "press-shape"
    )
    return RoundedCornerShape(radius)
}

/**
 * Screen header.
 *
 * A circular back affordance, an optional tracked eyebrow, and the title —
 * with a single hairline underneath instead of a bar. Nothing is boxed and
 * nothing casts a shadow: the rule is the only thing separating the header
 * from the content, which keeps a scrolled page feeling like one surface.
 *
 * The rule is inset to the screen margin rather than running edge to edge.
 * Full-bleed, it reads as a bar — a second piece of chrome under the one we
 * removed. Inset, it lines up with the first character of the title and with
 * every card below it, so it reads as part of the same column of content.
 */
@Composable
fun JyotishPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
    onAction: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    subtitleContent: @Composable (ColumnScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = JyotishTokens.TopBarHorizontalPadding,
                    end = JyotishTokens.TopBarHorizontalPadding,
                    top = JyotishTokens.SpaceXS,
                    bottom = JyotishTokens.SpaceSM
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = JyotishTokens.SpaceXS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    JyotishIconAction(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        onClick = onBack,
                        contentDescription = "Back"
                    )
                    Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                }
                Column(modifier = Modifier.padding(start = JyotishTokens.SpaceXXS)) {
                    // Eyebrow above the title, not beside it: a long Nepali
                    // section name then lengthens the column instead of
                    // stealing width from the title.
                    if (subtitleContent != null) {
                        subtitleContent()
                    } else if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = displayCaps(subtitle),
                            style = JyotishTypeScale.Eyebrow.caps(),
                            color = AppTheme.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Text(
                        text = title,
                        // A size up from the old header. The title is the only
                        // thing on the screen that says where you are, and at
                        // 22sp it was competing with the card titles under it.
                        style = JyotishTypeScale.DisplayTitle,
                        color = AppTheme.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (actionIcon != null && onAction != null) {
                JyotishIconAction(icon = actionIcon, onClick = onAction)
            }

            actions()
        }
        JyotishHairline(
            modifier = Modifier.padding(horizontal = JyotishTokens.ScreenPadding)
        )
    }
}

/**
 * A label that shrinks rather than breaks.
 *
 * Compose falls back to breaking *inside* a word when the word alone is wider
 * than the line, which is how a tile ended up reading "Shodashvarg / a". A
 * proper noun split across two lines is worse than a proper noun set a point
 * smaller, and the app is full of single-word Sanskrit labels in fixed-width
 * tiles and chips. This steps the size down until the label fits and stops at
 * [minFontSize]; below that it ellipsizes, which at least breaks at a
 * character boundary the reader can see.
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextPrimary,
    maxLines: Int = 2,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = JyotishFontSizes.S10
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        textAlign = textAlign,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = style.fontSize,
            stepSize = 0.5.sp
        )
    )
}

/** The app's one hairline. Every divider in the system routes through here. */
@Composable
fun JyotishHairline(
    modifier: Modifier = Modifier,
    color: Color = AppTheme.DividerColor
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(JyotishTokens.HairlineWidth)
            .background(color)
    )
}

/**
 * Circular icon affordance used in headers and toolbars.
 *
 * Round at rest, squircle while held. Round-to-squircle is the one morph the
 * eye reads instantly at 44dp — a corner appearing where there was none — and
 * it gives the back button a physical quality that a ripple alone never had.
 */
@Composable
fun JyotishIconAction(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = AppTheme.TextPrimary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val size = JyotishTokens.TopBarIconSize
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = size / 2,
        pressed = size * 0.32f
    )
    Surface(
        onClick = onClick,
        modifier = modifier.size(size),
        shape = shape,
        color = AppTheme.ChipBackground,
        interactionSource = interactionSource
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * The app card: a flat surface, one hairline, one radius. No elevation, ever —
 * in light mode the white against the page grey is the separation, and in dark
 * mode the border does the work.
 */
@Composable
fun JyotishCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = AppTheme.CardBackground,
    borderColor: Color = AppTheme.BorderColor,
    onClick: (() -> Unit)? = null,
    padding: Dp = JyotishTokens.CardPadding,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressableCard(onClick = onClick) else Modifier),
        color = backgroundColor,
        shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
        border = BorderStroke(JyotishTokens.HairlineWidth, borderColor)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

/**
 * Section header used between card groups.
 *
 * The rule that used to run from the label to the screen edge is gone. Between
 * a card that ends in a border and a card that begins with one, a third
 * horizontal line in the same 12dp of vertical space stopped separating
 * anything and became texture. The tracked caps label alone marks the break,
 * and the trailing string — when there is one — sits in a tonal chip so it
 * reads as a value rather than as a fragment of the heading.
 */
@Composable
fun JyotishSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = JyotishTokens.SpaceXS, bottom = JyotishTokens.SpaceXXS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayCaps(title),
            style = JyotishTypeScale.Eyebrow.caps(),
            color = AppTheme.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (!trailing.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            Surface(
                color = AppTheme.ChipBackground,
                shape = RoundedCornerShape(JyotishTokens.PillCornerRadius)
            ) {
                Text(
                    text = trailing,
                    style = JyotishTypeScale.ChipLabel,
                    color = AppTheme.TextMuted,
                    maxLines = 1,
                    modifier = Modifier.padding(
                        horizontal = JyotishTokens.SpaceXS,
                        vertical = 2.dp
                    )
                )
            }
        }
    }
}

/** Sticky section header for a timeline list. */
@Composable
fun JyotishTimelineSectionHeader(
    title: String,
    trailingLabel: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.ScreenBackground)
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceSM
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = title,
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary
        )
        if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                style = JyotishTypeScale.DataLabel,
                color = AppTheme.TextMuted
            )
        }
    }
}

/**
 * A status chip. Tinted fill, no border, sized to its own content — placing
 * one opposite text of any length is safe because it never wraps.
 *
 * Fully round. A 12dp corner on a 22sp-tall chip is neither one thing nor the
 * other; at full round it reads unambiguously as a tag, and it stops looking
 * like a very small card sitting inside a card.
 */
@Composable
fun JyotishStatusPill(
    text: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(JyotishTokens.PillCornerRadius)
    ) {
        Text(
            text = displayCaps(text),
            modifier = Modifier.padding(
                horizontal = JyotishTokens.SpaceSM - 2.dp,
                vertical = 5.dp
            ),
            style = JyotishTypeScale.ChipLabel.caps(),
            color = textColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Label left, value right. The workhorse row of every summary card. */
@Composable
fun JyotishStatRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppTheme.TextPrimary
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = label,
            style = JyotishTypeScale.DataLabel,
            color = AppTheme.TextMuted
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
        Text(
            text = value,
            style = JyotishTypeScale.DataValue,
            color = valueColor
        )
    }
}

/** One event on a vertical timeline: a node, a connector, and a tonal body. */
@Composable
fun JyotishTimelineItem(
    timeLabel: String,
    glyphText: String,
    title: String,
    subtitle: String,
    severityColor: Color,
    isHighlighted: Boolean,
    showConnector: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = JyotishTokens.ScreenPadding),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = JyotishTokens.SpaceSM)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        if (isHighlighted) severityColor else AppTheme.ScreenBackground,
                        CircleShape
                    )
                    .border(JyotishTokens.HairlineWidth, severityColor, CircleShape)
            )
            if (showConnector) {
                Spacer(
                    modifier = Modifier
                        .height(JyotishTokens.TimelineConnectorHeight)
                        .width(JyotishTokens.HairlineWidth)
                        .background(AppTheme.DividerColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = JyotishTokens.SpaceXS),
            color = if (isHighlighted) severityColor.copy(alpha = 0.08f) else Color.Transparent,
            shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(JyotishTokens.SpaceSM),
                verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeLabel,
                        // Tabular: a column of times must not shuffle sideways
                        // as the minutes change.
                        style = JyotishTypeScale.DataValue,
                        color = if (isHighlighted) severityColor else AppTheme.TextMuted
                    )
                    Text(
                        text = glyphText,
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextPrimary
                    )
                }
                Text(
                    text = title,
                    style = JyotishTypeScale.CardTitle,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = JyotishTypeScale.DataLabel,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

/**
 * Empty state.
 *
 * The icon sits in an expressive container — a twelve-sided cookie rather than
 * a disc. An empty screen is the one place in the app with room to spare and
 * nothing to report, so it is the right place to spend a shape: it turns "we
 * found nothing" from a dead end into something that still looks designed.
 */
@Composable
fun JyotishEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        StaggeredReveal(index = 0) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM),
                modifier = Modifier.padding(horizontal = JyotishTokens.SpaceXXL)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(MaterialShapes.Cookie12Sided.toShape())
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AppTheme.TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                Text(
                    text = title,
                    style = JyotishTypeScale.Subheading,
                    color = AppTheme.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = JyotishTypeScale.Body,
                    color = AppTheme.TextMuted,
                    textAlign = TextAlign.Center
                )
                if (action != null) {
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                    action()
                }
            }
        }
    }
}

/** Date section header for ephemeris and transit lists. */
@Composable
fun JyotishEphemerisDateHeader(
    dateLabel: String,
    badgeText: String? = null,
    badgeColor: Color = AppTheme.AccentPrimary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppTheme.ScreenBackground)
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceSM
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = dateLabel,
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary
        )
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            JyotishStatusPill(
                text = badgeText,
                textColor = badgeColor,
                containerColor = badgeColor.copy(alpha = 0.12f)
            )
        }
    }
}

/** Transit row with planet/aspect glyphs, for ephemeris timelines. */
@Composable
fun JyotishEphemerisTransitItem(
    timeLabel: String,
    planetGlyph: String,
    aspectGlyph: String? = null,
    targetPlanetGlyph: String? = null,
    title: String,
    positionText: String,
    statusText: String? = null,
    statusColor: Color = AppTheme.AccentPrimary,
    isHighlighted: Boolean = false,
    showConnector: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressableCard(onClick = onClick) else Modifier)
            .background(
                if (isHighlighted) statusColor.copy(alpha = 0.06f) else Color.Transparent
            )
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceXS
            ),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = JyotishTokens.SpaceXS)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        if (isHighlighted) statusColor else AppTheme.DividerColor,
                        CircleShape
                    )
            )
            if (showConnector) {
                Spacer(
                    modifier = Modifier
                        .height(JyotishTokens.ListItemMinHeight)
                        .width(JyotishTokens.HairlineWidth)
                        .background(AppTheme.DividerColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = timeLabel,
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.TextMuted
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = planetGlyph,
                        style = JyotishTypeScale.DataValue,
                        color = AppTheme.TextPrimary
                    )
                    if (!aspectGlyph.isNullOrBlank()) {
                        Text(
                            text = aspectGlyph,
                            style = JyotishTypeScale.Eyebrow,
                            color = statusColor
                        )
                    }
                    if (!targetPlanetGlyph.isNullOrBlank()) {
                        Text(
                            text = targetPlanetGlyph,
                            style = JyotishTypeScale.DataValue,
                            color = AppTheme.TextPrimary
                        )
                    }
                }
            }

            Text(
                text = title,
                style = JyotishTypeScale.BodyLarge,
                color = AppTheme.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = positionText,
                    style = JyotishTypeScale.DataLabel,
                    color = AppTheme.TextMuted
                )
                if (!statusText.isNullOrBlank()) {
                    JyotishStatusPill(
                        text = statusText,
                        textColor = statusColor,
                        containerColor = statusColor.copy(alpha = 0.12f)
                    )
                }
            }
        }
    }
}

/**
 * Labelled strength meter.
 *
 * The fill animates from zero on first composition, which is the point: the
 * bar is data, and watching it travel tells you how far it went. Colour comes
 * from [AppTheme.verdictColor] so "strong" is the same green on every screen.
 */
@Composable
fun JyotishStrengthIndicator(
    label: String,
    value: Float,
    maxValue: Float = 100f,
    valueText: String? = null,
    accentColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    val progress = if (maxValue <= 0f) 0f else (value / maxValue).coerceIn(0f, 1f)
    val verdict = AppTheme.verdictColor(progress)
    val displayColor = if (accentColor == Color.Unspecified) verdict else accentColor
    val animated by rememberAnimatedFraction(progress)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS - 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = label,
                style = JyotishTypeScale.DataLabel,
                color = AppTheme.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            Text(
                text = valueText ?: "${(progress * 100).toInt()}%",
                style = JyotishTypeScale.DataValue,
                color = displayColor
            )
        }
        JyotishMeter(fraction = animated, color = displayColor)
    }
}

/**
 * The meter itself, separated so bare progress bars share one look.
 *
 * Delegates to [KitMeter]: there is exactly one bar in this app, and the two
 * names are only about which layer a screen happens to be built from.
 */
@Composable
fun JyotishMeter(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = JyotishTokens.MeterHeight
) {
    KitMeter(
        fraction = fraction,
        color = color,
        modifier = modifier,
        height = height
    )
}

/** Planet card for strength and analysis screens. */
@Composable
fun JyotishPlanetCard(
    planetGlyph: String,
    planetName: String,
    primaryValue: String,
    primaryLabel: String,
    secondaryValue: String? = null,
    secondaryLabel: String? = null,
    accentColor: Color = AppTheme.AccentPrimary,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable (() -> Unit)? = null
) {
    JyotishCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
            ) {
                JyotishGlyphBadge(glyph = planetGlyph, color = accentColor)
                Column {
                    Text(
                        text = planetName,
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!secondaryLabel.isNullOrBlank() && !secondaryValue.isNullOrBlank()) {
                        Text(
                            text = "$secondaryLabel · $secondaryValue",
                            style = JyotishTypeScale.DataLabel,
                            color = AppTheme.TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = primaryValue,
                    // The number this card exists for. Emphasized rather than
                    // enlarged: it holds the eye without pushing the row taller.
                    style = JyotishTypeScale.DataValueEmphasized,
                    color = accentColor
                )
                Text(
                    text = displayCaps(primaryLabel),
                    style = JyotishTypeScale.FieldLabel.caps(),
                    color = AppTheme.TextMuted
                )
            }
        }

        content?.invoke()
    }
}

/**
 * Glyph container — a planet symbol, a house number, a rank.
 *
 * Squircle, matching [KitBadge]. The two used to differ (one round, one not)
 * purely because they were written a month apart, and screens that mixed the
 * layers showed both in the same list.
 */
@Composable
fun JyotishGlyphBadge(
    glyph: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.36f))
            .background(color.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            style = JyotishTypeScale.BadgeLabel,
            color = color,
            maxLines = 1
        )
    }
}

/** Compact stat tile for overview strips. */
@Composable
fun JyotishSummaryStatCard(
    value: String,
    label: String,
    icon: ImageVector? = null,
    accentColor: Color = AppTheme.TextPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
        border = BorderStroke(JyotishTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier.padding(JyotishTokens.SpaceLG),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
            }
            Text(
                text = value,
                style = JyotishTypeScale.DataValueEmphasized,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = displayCaps(label),
                style = JyotishTypeScale.FieldLabel.caps(),
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** A rule, optionally interrupted by a caps label. */
@Composable
fun JyotishSectionDivider(
    title: String? = null,
    modifier: Modifier = Modifier
) {
    if (title != null) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = JyotishTokens.SpaceSM),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
        ) {
            Box(modifier = Modifier.weight(1f)) { JyotishHairline() }
            Text(
                text = displayCaps(title),
                style = JyotishTypeScale.FieldLabel.caps(),
                color = AppTheme.TextMuted
            )
            Box(modifier = Modifier.weight(1f)) { JyotishHairline() }
        }
    } else {
        JyotishHairline(modifier = modifier)
    }
}

/**
 * Text field. A filled well with a hairline that thickens to the focus ring
 * when the field is active — the one place in the app a border changes weight,
 * and it earns the exception by being the only component that has to say
 * "the keyboard is talking to *this*".
 */
@Composable
fun JyotishTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    maxLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = {
            Text(
                text = label,
                style = JyotishTypeScale.Body,
                color = AppTheme.TextMuted
            )
        },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    style = JyotishTypeScale.Body,
                    color = AppTheme.TextSubtle
                )
            }
        },
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        trailingIcon = trailingIcon,
        textStyle = JyotishTypeScale.BodyLarge.copy(color = AppTheme.TextPrimary),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AppTheme.AccentPrimary,
            unfocusedBorderColor = AppTheme.BorderColor,
            focusedContainerColor = AppTheme.InputBackground,
            unfocusedContainerColor = AppTheme.InputBackground,
            cursorColor = AppTheme.AccentPrimary,
            focusedLabelColor = AppTheme.TextPrimary,
            unfocusedLabelColor = AppTheme.TextMuted
        ),
        shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions
    )
}

/**
 * Primary action. A full-width pill in ink (paper in dark mode) — the same
 * button the onboarding flow ends every step with, so the first tap a user
 * learns is the one they keep using.
 *
 * Two expressive details. The pill squares off to a rounded rectangle while
 * held, via Material's own [ButtonDefaults.shapes], so the button deforms
 * under the finger. And the busy state is a [LoadingIndicator] — a polygon
 * morphing through the shape family — not a spinning arc: after the tap, the
 * thing that was a pill becomes a shape that is still moving, which reads as
 * the same object working rather than as a generic spinner parked on top of it.
 */
@Composable
fun JyotishButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    containerColor: Color = AppTheme.ButtonBackground,
    contentColor: Color = AppTheme.ButtonText
) {
    val background by animateColorAsState(
        targetValue = if (enabled && !isLoading) containerColor else containerColor.copy(alpha = 0.3f),
        animationSpec = JyotishMotion.colorSpec,
        label = "button-bg"
    )
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(
            shape = RoundedCornerShape(JyotishTokens.PillCornerRadius),
            pressedShape = RoundedCornerShape(JyotishTokens.ElementCornerRadius)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(JyotishTokens.PrimaryButtonHeight),
        enabled = enabled && !isLoading,
        contentPadding = PaddingValues(horizontal = JyotishTokens.SpaceLG),
        colors = ButtonDefaults.buttonColors(
            containerColor = background,
            contentColor = contentColor,
            disabledContainerColor = background,
            disabledContentColor = contentColor.copy(alpha = 0.6f)
        )
    ) {
        if (isLoading) {
            LoadingIndicator(
                modifier = Modifier.size(28.dp),
                color = contentColor
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                }
                Text(text = text, style = JyotishTypeScale.Action)
            }
        }
    }
}

/**
 * Secondary action. Same geometry and the same press morph as [JyotishButton]
 * with the fill removed, so the two can sit side by side without the layout —
 * or the feel of the tap — shifting between them.
 */
@Composable
fun JyotishOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = JyotishTokens.PillCornerRadius,
        pressed = JyotishTokens.ElementCornerRadius
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(JyotishTokens.PrimaryButtonHeight)
            .pressableCard(enabled = enabled, onClick = onClick),
        color = Color.Transparent,
        shape = shape,
        border = BorderStroke(
            JyotishTokens.HairlineWidth,
            if (enabled) AppTheme.BorderColor else AppTheme.BorderColor.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppTheme.TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
            }
            Text(
                text = text,
                style = JyotishTypeScale.Action,
                color = if (enabled) AppTheme.TextPrimary else AppTheme.TextMuted
            )
        }
    }
}
