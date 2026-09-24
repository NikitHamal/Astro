package com.jyotish.sakha.ui.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.PositiveWash
import com.jyotish.sakha.ui.theme.NegativeWash
import com.jyotish.sakha.ui.theme.JyotishFontSizes
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.capsTracking
import com.jyotish.sakha.ui.theme.displayCaps

// ============================================================================
// EDITORIAL GRAMMAR
//
// The reading rhythm a long analysis screen is set in:
//
//     eyebrow -> headline -> body -> text link
//
// Two rules do most of the work. Colour is a highlighter, never a text colour:
// tint the wash behind a phrase rather than the phrase itself, so prose stays
// at full contrast. And a press is a full inversion — ink and paper trade
// places — which is the same move the primary button makes.
// ============================================================================

private fun caps(text: String, language: Language): String =
    displayCaps(text, language)

/** Tracked caps eyebrow. Sits above a headline, never beside one. */
@Composable
fun EyebrowLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextMuted
) {
    val language = LocalLanguage.current
    Text(
        text = caps(text, language),
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Statement headline: the one line on a screen allowed to be large.
 *
 * Set in Space Grotesk, not a serif — the name is historical. Cormorant is
 * reserved for [JyotishTypeScale.Voice], and a heading is structure.
 */
@Composable
fun StatementHeadline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextPrimary
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.displaySmall.copy(fontFamily = SpaceGroteskFamily),
        color = color
    )
}

/** A tracked caps text link. Deliberately not a button: secondary routes
 *  through the page, primary actions through JyotishButton. */
@Composable
fun TextLinkCta(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextPrimary
) {
    val language = LocalLanguage.current
    Text(
        text = "${caps(text, language)} >",
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
        color = color
    )
}

/** Full section rhythm: eyebrow + serif H2 + body + text-link CTA. */
@Composable
fun SectionHeader(
    eyebrow: String,
    headline: String,
    body: String? = null,
    ctaText: String? = null,
    onCta: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS)
    ) {
        EyebrowLabel(text = eyebrow)
        StatementHeadline(text = headline)
        if (!body.isNullOrBlank()) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextSecondary
            )
        }
        if (!ctaText.isNullOrBlank() && onCta != null) {
            TextLinkCta(text = ctaText, onClick = onCta)
        }
    }
}

/**
 * App card: white ~24px surface floating over the grid.
 * Light: white fill, no visible border. Dark: dark fill + hairline.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = AppTheme.current
    val shape = RoundedCornerShape(JyotishTokens.CardCornerRadius)
    val cardModifier = modifier.fillMaxWidth().then(
        if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    )
    Surface(
        modifier = cardModifier,
        shape = shape,
        color = if (colors.isDark) colors.CardBackground else Color.White,
        tonalElevation = JyotishTokens.CardElevation,
        shadowElevation = JyotishTokens.CardElevation,
        border = if (colors.isDark) {
            androidx.compose.foundation.BorderStroke(JyotishTokens.HairlineWidth, colors.BorderColor)
        } else null
    ) {
        Column(modifier = Modifier.padding(JyotishTokens.ScreenPadding)) {
            content()
        }
    }
}

/** Black header-bar card: 335px outlined card with ink header. */
@Composable
fun HeaderCard(
    header: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val language = LocalLanguage.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
        color = AppTheme.CardBackground,
        border = androidx.compose.foundation.BorderStroke(JyotishTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppTheme.AccentPrimary)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = caps(header, language),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpaceGroteskFamily),
                    color = AppTheme.ButtonText
                )
            }
            Column(modifier = Modifier.padding(JyotishTokens.ScreenPadding)) {
                content()
            }
        }
    }
}

/**
 * Analysis block: PLANET · SIGN + DEGREE · HOUSE + prose.
 * Coordinates to arcseconds (19°12'33") as a precision signal.
 */
@Composable
fun PlacementAnalysisBlock(
    planet: String,
    signDegree: String,
    house: String,
    prose: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val language = LocalLanguage.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (highlighted) PositiveWash else Color.Transparent)
            .padding(vertical = JyotishTokens.SpaceSM),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = caps(planet, language),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
            color = AppTheme.TextMuted
        )
        Text(
            text = caps(signDegree, language),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
            color = AppTheme.TextPrimary
        )
        Text(
            text = caps(house, language),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
            color = AppTheme.TextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = prose,
            style = MaterialTheme.typography.bodyMedium,
            color = AppTheme.TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(JyotishTokens.HairlineWidth)
                .background(AppTheme.DividerColor)
        )
    }
}

/**
 * Big Three identity unit: Sun, Moon and Ascendant as three labelled columns
 *.
 *
 * This used to render the astronomical glyphs inline. Poppins carries none of
 * them, so Android fell back per-glyph and the ascendant arrow in particular
 * came out as stray letters. Spelled-out labels also localise, which the
 * symbols never did.
 */
@Composable
fun BigThreeLine(
    sun: String,
    moon: String,
    rising: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        BigThreeItem(
            label = stringResource(StringKey.PLANET_SUN),
            value = sun,
            modifier = Modifier.weight(1f)
        )
        BigThreeItem(
            label = stringResource(StringKey.PLANET_MOON),
            value = moon,
            modifier = Modifier.weight(1f)
        )
        BigThreeItem(
            label = stringResource(StringKey.CHART_ASCENDANT),
            value = rising,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BigThreeItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Column(modifier = modifier) {
        // Neither line is clamped. At a third of the screen "ASCENDANT" with
        // 1.4sp tracking does not fit on one line, and the old maxLines = 1
        // rendered it as "ASCENDAN…" directly above the reader's rising sign.
        Text(
            text = caps(label, language),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = JyotishFontSizes.S12,
            lineHeight = JyotishFontSizes.S16,
            letterSpacing = capsTracking(1.2.sp),
            color = AppTheme.TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = JyotishFontSizes.S20,
            lineHeight = JyotishFontSizes.S24,
            color = AppTheme.TextPrimary
        )
    }
}

/** Do / Don't two-column grid in serif with mono-caps labels. */
@Composable
fun DoDontGrid(
    doItems: List<String>,
    dontItems: List<String>,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceMD)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = caps("Do", language),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
                color = AppTheme.TextMuted
            )
            doItems.forEach {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = AppTheme.TextPrimary)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = caps("Don't", language),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
                color = AppTheme.TextMuted
            )
            dontItems.forEach {
                Text(text = it, style = MaterialTheme.typography.bodyMedium, color = AppTheme.TextPrimary)
            }
        }
    }
}

/**
 * Sentence-from-rows explainer: stacked rows of
 * serif phrase + mono-caps referent reading top-to-bottom as one sentence.
 */
@Composable
fun SentenceRows(
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { (phrase, referent) ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = phrase,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpaceGroteskFamily),
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = caps(referent, language),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

/** Numbered section index: `01 WHAT IS ASTROLOGY`. */
@Composable
fun NumberedIndex(
    items: List<String>,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onItemClick(index) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = String.format("%02d", index + 1),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
                    color = AppTheme.TextMuted
                )
                Text(
                    text = caps(item, language),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = SpaceGroteskFamily),
                    color = AppTheme.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(text = ">", style = MaterialTheme.typography.labelLarge, color = AppTheme.TextMuted)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(JyotishTokens.HairlineWidth)
                    .background(AppTheme.DividerColor)
            )
        }
    }
}

/**
 * Sentence form field: dashed underline instead of a box.
 * Errors turn the dashed underline red — no red box.
 */
@Composable
fun SentenceField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default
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
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = AppTheme.TextPrimary),
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            if (value.isEmpty()) {
                Text(text = placeholder, style = MaterialTheme.typography.bodyLarge, color = AppTheme.TextMuted)
            }
            inner()
        }
    )
}

/** Positive/negative highlight washes behind text. */
@Composable
fun WashHighlight(
    text: String,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        modifier = modifier.background(if (positive) PositiveWash else NegativeWash),
        style = MaterialTheme.typography.bodyMedium,
        color = AppTheme.TextPrimary
    )
}

/** Hairline definition-list row: mono label + value separated by hairlines. */
@Composable
fun SpecRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = caps(label, language),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
                color = AppTheme.TextMuted,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(JyotishTokens.HairlineWidth)
                .background(AppTheme.DividerColor)
        )
    }
}

/** Compatibility row: glyph + mono label + `Sign — Sign >` + hairline. */
@Composable
fun CompatRow(
    glyph: String,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = glyph, style = MaterialTheme.typography.titleMedium, color = AppTheme.TextPrimary)
            Text(
                text = caps(label, language),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
                color = AppTheme.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(text = "$value >", style = MaterialTheme.typography.bodySmall, color = AppTheme.TextMuted)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(JyotishTokens.HairlineWidth)
                .background(AppTheme.DividerColor)
        )
    }
}

/** Square mono button with full inversion. Radius 0–3px, no pills. */
@Composable
fun SquareButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = true,
    enabled: Boolean = true
) {
    val language = LocalLanguage.current
    val bg = if (dark) AppTheme.AccentPrimary else AppTheme.CardBackground
    val fg = if (dark) AppTheme.ButtonText else AppTheme.TextPrimary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
        color = if (enabled) bg else bg.copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(Dp.Hairline, AppTheme.BorderColor)
    ) {
        Box(
            modifier = Modifier
                .clickable(enabled = enabled, onClick = onClick)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = caps(text, language),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = if (enabled) fg else fg.copy(alpha = 0.5f)
            )
        }
    }
}

/** Square status chip: tinted wash background, ink text, 3px radius. No pills. */
@Composable
fun SquareChip(
    text: String,
    modifier: Modifier = Modifier,
    positive: Boolean? = null
) {
    val language = LocalLanguage.current
    val bg = when (positive) {
        true -> PositiveWash
        false -> NegativeWash
        null -> AppTheme.ChipBackground
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius),
        color = bg,
        border = androidx.compose.foundation.BorderStroke(JyotishTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Text(
            text = caps(text, language),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = SpaceGroteskFamily),
            color = AppTheme.TextPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}
