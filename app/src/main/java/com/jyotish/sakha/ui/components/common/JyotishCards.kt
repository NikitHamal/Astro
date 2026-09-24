package com.jyotish.sakha.ui.components.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.caps
import com.jyotish.sakha.ui.theme.displayCaps

// ============================================================================
// CARDS
//
// Every card in the app is the same object: paper, a hairline, one corner
// radius, no shadow. What varies is what sits inside it. These are the two
// arrangements that recur often enough to be worth a name — a metric tile and
// the heading that runs above a group of cards.
//
// This file used to hold five more. They were written for screens that were
// since rebuilt on the screen kit and had no call sites left, so they are
// gone; a component nobody composes is not a design system, it is a second
// design system nobody reads.
// ============================================================================

/** A single number, centred, with its label under it. For grids of metrics. */
@Composable
fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppTheme.TextPrimary,
    icon: ImageVector? = null,
    iconTint: Color = AppTheme.AccentPrimary
) {
    JyotishCard(
        modifier = modifier,
        backgroundColor = AppTheme.CardBackgroundElevated
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
            }
            Text(
                text = value,
                // The tile exists for this number; nothing else in it competes.
                style = JyotishTypeScale.DataValueEmphasized,
                color = valueColor
            )
            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
            Text(
                text = displayCaps(label),
                style = JyotishTypeScale.FieldLabel.caps(),
                color = AppTheme.TextMuted
            )
        }
    }
}

/**
 * A heading over a run of cards, with an optional link on the right.
 *
 * The link is a tonal pill with a chevron rather than a filled button: it
 * leads somewhere, it does not commit anything, and at this size the
 * distinction has to be carried by weight rather than by wording. Nepali is
 * left in its own case — Devanagari has none, and forcing it only breaks the
 * shaping.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = JyotishTypeScale.CardTitle,
                color = AppTheme.TextPrimary
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                Text(
                    text = subtitle,
                    style = JyotishTypeScale.DataLabel,
                    color = AppTheme.TextMuted
                )
            }
        }

        if (actionText != null && onActionClick != null) {
            Surface(
                color = AppTheme.ChipBackground,
                shape = RoundedCornerShape(JyotishTokens.PillCornerRadius),
                modifier = Modifier.padding(start = JyotishTokens.SpaceXS)
            ) {
                Row(
                    modifier = Modifier
                        .pressableCard(onClick = onActionClick)
                        .padding(
                            start = JyotishTokens.SpaceSM,
                            end = JyotishTokens.SpaceXS,
                            top = JyotishTokens.SpaceXXS + 2.dp,
                            bottom = JyotishTokens.SpaceXXS + 2.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayCaps(actionText),
                        style = JyotishTypeScale.ChipLabel.caps(),
                        color = AppTheme.TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = AppTheme.TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
