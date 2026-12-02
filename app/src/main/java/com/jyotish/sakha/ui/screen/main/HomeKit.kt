package com.jyotish.sakha.ui.screen.main

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAdvanced
import com.jyotish.sakha.core.common.StringKeyDashboard
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyShadbala
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ui.illustration.SakhaMascot
import com.jyotish.sakha.ui.illustration.SakhaPose
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.components.common.FitText
import com.jyotish.sakha.ui.components.common.BigThreeLine
import com.jyotish.sakha.ui.components.common.JyotishOutlinedButton
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.rememberPressShape
import com.jyotish.sakha.ui.components.common.EyebrowLabel
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ui.theme.displayCaps
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale


// ============================================================================
// NEO-VEDIC DESIGN TOKENS
// "Ethereal Vedic Grid" - Sharp, parchment-flat, scripture-like
// ============================================================================
internal object HomeDesignTokens {
    val ScreenPadding = JyotishTokens.ScreenPadding
    val SectionSpacing = 16.dp
    val CardSpacing = 10.dp
    val CardCornerRadius = JyotishTokens.CardCornerRadius
    val QuickActionCardHeight = 88.dp
    val QuickActionIconContainer = 34.dp
    val QuickActionIconSize = 18.dp
    val SnapshotCardMinHeight = 116.dp
    val BorderWidth = JyotishTokens.BorderWidth
}

/**
 * Every card on the home screen.
 *
 * They were six separate `Surface` calls with the same six arguments, which is
 * how one of them ended up without the press response and how the radius drifted
 * between them. One function now owns the paper, the hairline, the absence of
 * shadow, and the press morph: tapping a card pulls its corners in, so the whole
 * screen answers a finger the same way.
 */
@Composable
internal fun HomeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = AppTheme.CardBackground,
    content: @Composable () -> Unit
) {
    val border = BorderStroke(HomeDesignTokens.BorderWidth, AppTheme.BorderColor)
    if (onClick == null) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
            color = color,
            border = border,
            tonalElevation = JyotishTokens.SurfaceElevation,
            shadowElevation = JyotishTokens.SurfaceElevation,
            content = content
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = HomeDesignTokens.CardCornerRadius,
        pressed = JyotishTokens.NestedCornerRadius
    )
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = color,
        border = border,
        tonalElevation = JyotishTokens.SurfaceElevation,
        shadowElevation = JyotishTokens.SurfaceElevation,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * One place that sets how large the home screen draws. Everything inside, dp and sp alike, is a notch
 * smaller than the rest of the app, so the screen reads as a compact dashboard without per-widget edits.
 */
@Composable
internal fun HomeCompact(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(d.density * 0.9f, d.fontScale * 0.95f),
        content = content
    )
}

internal fun homeLocale(language: Language): Locale =
    if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH

internal fun homeMonthYearFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy", homeLocale(language))

internal fun homeWeekdayFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE", homeLocale(language))

internal fun homeFullDateFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM d, yyyy", homeLocale(language))

internal fun homeLabelText(text: String, language: Language): String =
    displayCaps(text, language)

internal fun homeLabelFont(language: Language): FontFamily =
    if (language == Language.NEPALI) PoppinsFontFamily else SpaceGroteskFamily

internal fun homeLabelSpacing(default: TextUnit, language: Language): TextUnit =
    if (language == Language.NEPALI) 0.2.sp else default

internal fun homeLabelSize(default: TextUnit, language: Language, nepaliScale: Float = 1.15f): TextUnit =
    if (language == Language.NEPALI) (default.value * nepaliScale).sp else default

/**
 * The small tracked label that opens a card or a section.
 *
 * Deliberately unclamped. Every one of these used to be `maxLines = 1` at 12sp
 * in `TextMuted`, which is how "ASCENDANT" became "ASCENDAN…" and how the
 * section titles disappeared into the page.
 */
@Composable
internal fun HomeEyebrow(
    text: String,
    language: Language,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextSecondary
) {
    Text(
        text = homeLabelText(text, language),
        modifier = modifier,
        style = JyotishTypeScale.MonoStandfirst,
        color = color
    )
}

@Composable
internal fun rememberZonedNow(
    timeline: DashaCalculator.DashaTimeline?,
    fallbackZone: ZoneId,
    refreshMs: Long = 60_000L
): LocalDateTime {
    val now by produceState(
        initialValue = timeline?.nowInTimelineZone() ?: LocalDateTime.now(fallbackZone),
        key1 = timeline,
        key2 = fallbackZone
    ) {
        while (true) {
            value = timeline?.nowInTimelineZone() ?: LocalDateTime.now(fallbackZone)
            delay(refreshMs)
        }
    }
    return now
}

internal fun resolveZoneId(timezone: String): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}
