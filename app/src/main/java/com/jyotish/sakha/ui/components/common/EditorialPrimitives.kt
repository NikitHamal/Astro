package com.jyotish.sakha.ui.components.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.jyotish.sakha.ui.theme.GridConverge
import com.jyotish.sakha.ui.theme.GridLine
import com.jyotish.sakha.ui.theme.NegativeWash
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily

// ============================================================================
// EDITORIAL GRAMMAR — design reference §§5, 8, 11
// Eyebrow -> serif H2 -> body -> text-link CTA. Tint as highlighter, never as
// text colour. Underlines are deliberate. Hover/press = full inversion.
// App geometry: ~24px white cards floating over the perspective grid.
// ============================================================================

private fun caps(text: String, language: Language): String =
    if (language == Language.NEPALI) text else text.uppercase()

/** Mono-caps eyebrow: Akkurat-Mono 12/16 role (DESIGN.md §4.2). */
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

/** Serif statement headline with tight leading (40/40, 30/34). Ends with full stop. */
@Composable
fun SerifHeadline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextPrimary
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.displaySmall.copy(fontFamily = CormorantGaramondFamily),
        color = color
    )
}

/** Text-link CTA with `>` — not a button (DESIGN.md §11.17). */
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
        verticalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceXS)
    ) {
        EyebrowLabel(text = eyebrow)
        SerifHeadline(text = headline)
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
 * App card: white ~24px surface floating over the grid (DESIGN.md §8.1).
 * Light: white fill, no visible border. Dark: dark fill + hairline.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = AppTheme.current
    val shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    val cardModifier = modifier.fillMaxWidth().then(
        if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    )
    Surface(
        modifier = cardModifier,
        shape = shape,
        color = if (colors.isDark) colors.CardBackground else Color.White,
        tonalElevation = NeoVedicTokens.CardElevation,
        shadowElevation = NeoVedicTokens.CardElevation,
        border = if (colors.isDark) {
            androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, colors.BorderColor)
        } else null
    ) {
        Column(modifier = Modifier.padding(NeoVedicTokens.ScreenPadding)) {
            content()
        }
    }
}

/** Black header-bar card: 335px outlined card with ink header (DESIGN.md §5.3). */
@Composable
fun HeaderCard(
    header: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val language = LocalLanguage.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
        color = AppTheme.CardBackground,
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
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
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = CormorantGaramondFamily),
                    color = AppTheme.ButtonText
                )
            }
            Column(modifier = Modifier.padding(NeoVedicTokens.ScreenPadding)) {
                content()
            }
        }
    }
}

/**
 * Analysis block: PLANET · SIGN + DEGREE · HOUSE + prose (DESIGN.md §5.8).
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
            .padding(vertical = NeoVedicTokens.SpaceSM),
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
                .height(NeoVedicTokens.HairlineWidth)
                .background(AppTheme.DividerColor)
        )
    }
}

/**
 * Big Three identity unit: Sun, Moon and Ascendant as three labelled columns
 * (DESIGN.md §8.1).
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
            fontSize = NeoVedicFontSizes.S12,
            lineHeight = NeoVedicFontSizes.S16,
            letterSpacing = if (language == Language.NEPALI) 0.sp else 1.2.sp,
            color = AppTheme.TextSecondary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S20,
            lineHeight = NeoVedicFontSizes.S24,
            color = AppTheme.TextPrimary
        )
    }
}

/** Do / Don't two-column grid in serif with mono-caps labels (DESIGN.md §8.1). */
@Composable
fun DoDontGrid(
    doItems: List<String>,
    dontItems: List<String>,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceMD)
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
 * Sentence-from-rows explainer (DESIGN.md §8.1): stacked rows of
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
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = CormorantGaramondFamily),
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

/** Numbered section index: `01 WHAT IS ASTROLOGY` (DESIGN.md §4.7c). */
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
                    .height(NeoVedicTokens.HairlineWidth)
                    .background(AppTheme.DividerColor)
            )
        }
    }
}

/**
 * Sentence form field: dashed underline instead of a box (DESIGN.md §5.6).
 * Errors turn the dashed underline red — no red box (DESIGN.md §5.11).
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

/** Positive/negative highlight washes behind text (DESIGN.md §4.1). */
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

/**
 * Fixed perspective-grid background: vertical rules at 36px intervals +
 * converging horizontals, drawn once behind content (DESIGN.md §4.6).
 * Reads as space, not paper. Zero layout cost.
 */
@Composable
fun PerspectiveGridBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36.dp.toPx()
            var x = 0f
            while (x <= size.width) {
                drawLine(
                    color = GridLine,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            // Converging horizontals toward two vanishing points
            val rows = 14
            for (i in 0..rows) {
                val t = i / rows.toFloat()
                val y = size.height * t * t
                drawLine(
                    color = if (i % 4 == 0) GridConverge else GridLine,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }
        }
        content()
    }
}

/** Hairline definition-list row: mono label + value separated by hairlines (§6.4). */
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
                .height(NeoVedicTokens.HairlineWidth)
                .background(AppTheme.DividerColor)
        )
    }
}

/** Compatibility row: glyph + mono label + `Sign — Sign >` + hairline (§8.2). */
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
                .height(NeoVedicTokens.HairlineWidth)
                .background(AppTheme.DividerColor)
        )
    }
}

/** Square mono button with full inversion (DESIGN.md §5.2). Radius 0–3px, no pills. */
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
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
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
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius),
        color = bg,
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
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
