package com.jyotish.sakha.ui.components.common

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.caps
import com.jyotish.sakha.ui.theme.displayCaps

// ============================================================================
// EDITORIAL GRAMMAR
//
// The reading rhythm a long analysis screen is set in:
//
//     eyebrow -> headline -> body -> action
//
// Two rules do most of the work. Colour is a highlighter, never a text colour:
// tint the wash behind a phrase rather than the phrase itself, so prose stays
// at full contrast. And a press is a shape change — the control deforms under
// the finger — which is the same move every other affordance in the app makes.
//
// Twelve components that were written for screens since rebuilt on the screen
// kit have been removed from this file. What is left is what the onboarding
// and home screens actually compose.
// ============================================================================

/** Tracked caps eyebrow. Sits above a headline, never beside one. */
@Composable
fun EyebrowLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextMuted
) {
    Text(
        text = displayCaps(text),
        modifier = modifier,
        style = JyotishTypeScale.Eyebrow.caps(),
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Big Three identity unit: Sun, Moon and Ascendant as three labelled columns.
 *
 * This used to render the astronomical glyphs inline. Poppins carries none of
 * them, so Android fell back per-glyph and the ascendant arrow in particular
 * came out as stray letters. Spelled-out labels also localise, which the
 * symbols never did.
 *
 * The three columns used to be held apart by 20dp of nothing and set at
 * subheading size, which made a three-word fact as tall as a paragraph. A
 * hairline between them separates more definitively than the gap did, so the
 * gap can close and the values can come down a step without the row reading as
 * one run-on line.
 */
@Composable
fun BigThreeLine(
    sun: String,
    moon: String,
    rising: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BigThreeItem(
            label = stringResource(StringKey.PLANET_SUN),
            value = sun,
            modifier = Modifier.weight(1f)
        )
        BigThreeRule()
        BigThreeItem(
            label = stringResource(StringKey.PLANET_MOON),
            value = moon,
            modifier = Modifier.weight(1f)
        )
        BigThreeRule()
        BigThreeItem(
            label = stringResource(StringKey.CHART_ASCENDANT),
            value = rising,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BigThreeRule() {
    VerticalDivider(
        modifier = Modifier
            .padding(horizontal = JyotishTokens.SpaceMD)
            .fillMaxHeight(),
        thickness = JyotishTokens.HairlineWidth,
        color = AppTheme.DividerColor
    )
}

@Composable
private fun BigThreeItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Neither line is clamped. At a third of the screen "ASCENDANT" with
        // its tracking does not fit on one line, and the old maxLines = 1
        // rendered it as "ASCENDAN…" directly above the reader's rising sign.
        Text(
            text = displayCaps(label),
            style = JyotishTypeScale.FieldLabel.caps(),
            color = AppTheme.TextSecondary
        )
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
        Text(
            text = value,
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary
        )
    }
}

/**
 * Sentence form field: a dashed underline instead of a box.
 *
 * The one input in the app that is not a [JyotishTextField], and deliberately
 * so — it sits inside a running sentence ("I was born in ____ on ____"), where
 * a filled well would break the line into boxes and stop it reading as a
 * sentence. Errors turn the dash red; there is no red box.
 */
@Composable
fun SentenceField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val underline = if (isError) AppTheme.ErrorColor else AppTheme.TextMuted
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.drawBehind {
            val strokeWidth = 1.dp.toPx()
            val y = size.height - strokeWidth / 2
            drawLine(
                color = underline,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokeWidth,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
            )
        },
        textStyle = JyotishTypeScale.BodyLarge.copy(color = AppTheme.TextPrimary),
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = JyotishTypeScale.BodyLarge,
                    color = AppTheme.TextMuted
                )
            }
            inner()
        }
    )
}

/**
 * The action an illustrated empty state ends with.
 *
 * Geometry and press morph are [JyotishButton]'s, so the button a user meets
 * at the end of a dead end behaves exactly like the one they met in
 * onboarding. [dark] picks inversion: ink fill when the action is the point of
 * the screen, paper fill when it is merely available.
 */
@Composable
fun SquareButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = true,
    enabled: Boolean = true
) {
    val bg = if (dark) AppTheme.AccentPrimary else AppTheme.CardBackground
    val fg = if (dark) AppTheme.ButtonText else AppTheme.TextPrimary
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = JyotishTokens.PillCornerRadius,
        pressed = JyotishTokens.ElementCornerRadius
    )
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        shape = shape,
        color = if (enabled) bg else bg.copy(alpha = 0.5f),
        interactionSource = interactionSource
    ) {
        Box(
            modifier = Modifier.padding(vertical = JyotishTokens.SpaceLG),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayCaps(text),
                style = JyotishTypeScale.Action.caps(),
                color = if (enabled) fg else fg.copy(alpha = 0.5f)
            )
        }
    }
}
