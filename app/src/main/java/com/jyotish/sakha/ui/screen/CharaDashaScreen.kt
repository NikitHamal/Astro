package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.formatDateRange
import com.jyotish.sakha.data.localization.formatDurationYearsMonths
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.formatRemainingDuration
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.CharaDashaCalculator
import com.jyotish.sakha.ephemeris.CharaDashaCalculator.CharaAntardasha
import com.jyotish.sakha.ephemeris.CharaDashaCalculator.CharaDashaResult
import com.jyotish.sakha.ephemeris.CharaDashaCalculator.CharaMahadasha
import com.jyotish.sakha.ephemeris.CharaDashaCalculator.CountDirection
import com.jyotish.sakha.ephemeris.CharaDashaCalculator.KarakaInfo
import com.jyotish.sakha.ephemeris.CharaDashaCalculator.KarakaType
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/**
 * Chara Dasha — Jaimini's sign-based timing system.
 *
 * Hand-redesigned. The screen this replaces had five structural problems:
 *
 *  1. It ran a heavy calculation on the main thread. Both the initial
 *     `LaunchedEffect` and the error-retry lambda called
 *     `CharaDashaCalculator.calculateCharaDasha(chart, numberOfCycles = 3)`
 *     directly — thirty-six mahadashas, each with twelve antardashas and a
 *     generated interpretation — with no dispatcher hop, so the first frame
 *     of the screen was a dropped frame.
 *  2. It threw data away. `CharaDashaInterpretation.currentPhaseAnalysis`,
 *     `.futureOutlook` and `.generalGuidance` were computed and never drawn.
 *     Neither was `CharaAntardasha.interpretation`, `CharaAntardasha.signLord`,
 *     `KarakaInfo.description`, `result.lagnaSign` or `result.isOddLagna`.
 *     `antardashas.take(12)` capped the sub-period list for no reason.
 *  3. It typeset `sign.symbol` and `planet.symbol` inside coloured discs.
 *     Those glyphs have no coverage in Poppins, Cinzel or Space Grotesk, so
 *     the renderer fell back per-glyph and drew garbage.
 *  4. It clamped prose: nine `maxLines`, four `softWrap = false`. A karaka
 *     title, a sign name and a date range were each cut mid-word to keep a
 *     `SpaceBetween` row from colliding with the value on its right.
 *  5. It wrote English into a bilingual app — "Forward", "Backward",
 *     "Navamsa:", "12m", "Calculating Chara Dasha periods..." — and mixed
 *     `MaterialTheme.typography` with `NeoVedicFontSizes` in the three
 *     full-screen states.
 *
 * Everything here is built from the ScreenKit vocabulary: one column of
 * full-width cards per tab, prose that is never clamped, and every number
 * carrying its unit through the localized number formatter.
 */
private data class CharaActivePeriod(
    val mahadasha: CharaMahadasha?,
    val antardasha: CharaAntardasha?
)

@Composable
private fun rememberZonedDate(
    zoneId: ZoneId,
    refreshMs: Long = 60_000L
): LocalDate {
    val today by produceState(initialValue = LocalDate.now(zoneId), key1 = zoneId) {
        while (true) {
            value = LocalDate.now(zoneId)
            delay(refreshMs)
        }
    }
    return today
}

private fun resolveActiveCharaPeriod(
    result: CharaDashaResult,
    asOfDate: LocalDate
): CharaActivePeriod {
    val currentMahadasha = result.mahadashas.find { it.isActiveOn(asOfDate) }
    return CharaActivePeriod(
        mahadasha = currentMahadasha,
        antardasha = currentMahadasha?.getAntardashaOn(asOfDate)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharaDashaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.CHARA_DASHA_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = currentLanguage()
    val zoneId = remember(chart.birthData.timezone) { resolveZoneId(chart.birthData.timezone) }
    val asOfDate = rememberZonedDate(zoneId)
    val errorString = stringResource(StringKeyAnalysis.CHARA_DASHA_CALC_ERROR)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var expandedIds by rememberSaveable { mutableStateOf(setOf<String>()) }
    var isCalculating by remember { mutableStateOf(true) }
    var failure by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CharaDashaResult?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        TabItem(title = stringResource(StringKeyMatch.MISC_CURRENT)),
        TabItem(title = stringResource(StringKeyUIExtra.CHARA_TAB_KARAKAS)),
        TabItem(title = stringResource(StringKeyDosha.SCREEN_TIMELINE))
    )

    // The calculation walks three full twelve-sign cycles and generates an
    // interpretation for every one of them. It belongs off the main thread.
    LaunchedEffect(chart, attempt) {
        isCalculating = true
        failure = null
        result = null
        val computed = withContext(Dispatchers.Default) {
            runCatching { CharaDashaCalculator.calculateCharaDasha(chart, numberOfCycles = 3) }
        }
        computed
            .onSuccess { result = it }
            .onFailure { failure = it.message ?: errorString }
        isCalculating = false
    }

    val active = remember(result, asOfDate) {
        result?.let { resolveActiveCharaPeriod(it, asOfDate) }
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.CHARA_DASHA_TITLE),
                subtitle = chart.birthData.name,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(AppTheme.ScreenBackground)
        ) {
            val current = result
            val error = failure

            when {
                isCalculating -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CalculatingState(label = stringResource(StringKeyAnalysis.CALCULATING_CHARA_DASHA))
                }

                error != null -> ChaErrorBlock(
                    message = error,
                    onRetry = { attempt += 1 }
                )

                current == null -> ChaErrorBlock(
                    message = errorString,
                    onRetry = { attempt += 1 }
                )

                else -> {
                    ModernPillTabRow(
                        tabs = tabs,
                        selectedIndex = selectedTab,
                        onTabSelected = { selectedTab = it },
                        modifier = Modifier.padding(vertical = ScreenSpacing.ScreenTop)
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = screenContentPadding(top = ScreenSpacing.HairGap),
                        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                    ) {
                        when (selectedTab) {
                            0 -> chaNowTab(
                                result = current,
                                active = active,
                                asOfDate = asOfDate,
                                language = language
                            )
                            1 -> chaKarakasTab(result = current, language = language)
                            else -> chaTimelineTab(
                                result = current,
                                active = active,
                                asOfDate = asOfDate,
                                language = language,
                                expandedIds = expandedIds,
                                onToggle = { id ->
                                    expandedIds = if (id in expandedIds) {
                                        expandedIds - id
                                    } else {
                                        expandedIds + id
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The error state. The old one centred `MaterialTheme.typography.bodyMedium`
 * inside a fixed 80.dp box and clamped the button label to one line with
 * `softWrap = false`, so "फेरि प्रयास गर्नुहोस्" was cut. This one lets both
 * the message and the button label wrap.
 */
@Composable
private fun ChaErrorBlock(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(StringKey.DASHA_CALCULATION_FAILED),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S18,
            lineHeight = NeoVedicFontSizes.S26,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = message,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            colors = ButtonDefaults.buttonColors(containerColor = AppTheme.AccentPrimary),
            modifier = Modifier.heightIn(min = 52.dp)
        ) {
            Text(
                text = stringResource(StringKey.BTN_TRY_AGAIN),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                color = AppTheme.ButtonText
            )
        }
    }
}

private fun resolveZoneId(timezone: String?): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}

// ============================================================================
// Shared vocabulary
// ============================================================================

/**
 * Every card on this screen has the same shape: an icon badge, a title that
 * is free to wrap onto a second line, an optional one-line meta beneath it,
 * an optional status line, and a body.
 */
@Composable
private fun ChaCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    meta: String? = null,
    status: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    KitCard {
        KitCardHeader(
            title = title,
            meta = meta,
            badge = { KitIconBadge(icon = icon, color = tint) },
            status = status
        )
        content()
    }
}

/** A labelled paragraph. The label never competes with the prose for width. */
@Composable
private fun ChaProse(label: String, body: String) {
    if (body.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        KitFieldLabel(text = label)
        KitBody(text = body)
    }
}

/** A labelled list of bullets. Renders nothing at all when the list is empty. */
@Composable
private fun ChaBullets(label: String, items: List<String>) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        KitFieldLabel(text = label)
        items.forEach { item ->
            KitBullet(text = item)
        }
    }
}

/**
 * The 8.dp dot that replaces the `sign.symbol` and `planet.symbol` glyphs the
 * old screen drew. Those code points have no coverage in any bundled font.
 */
@Composable
private fun ChaDot(color: Color) {
    Box(
        modifier = Modifier
            .size(8.dp)
            .background(color = color, shape = CircleShape)
    )
}

@Composable
private fun chaDirectionName(direction: CountDirection): String = when (direction) {
    CountDirection.FORWARD -> stringResource(StringKeyDosha.CHARA_DASHA_DIRECT)
    CountDirection.BACKWARD -> stringResource(StringKeyDosha.CHARA_DASHA_REVERSE)
}

@Composable
private fun chaParityName(isOdd: Boolean): String = if (isOdd) {
    stringResource(StringKeyDosha.CHARA_DASHA_ODD_LAGNA)
} else {
    stringResource(StringKeyDosha.CHARA_DASHA_EVEN_LAGNA)
}

@Composable
private fun chaKarakaTitle(type: KarakaType): String = when (type) {
    KarakaType.ATMAKARAKA -> stringResource(StringKeyDosha.KARAKA_AK)
    KarakaType.AMATYAKARAKA -> stringResource(StringKeyDosha.KARAKA_AMK)
    KarakaType.BHRATRIKARAKA -> stringResource(StringKeyDosha.KARAKA_BK)
    KarakaType.MATRIKARAKA -> stringResource(StringKeyDosha.KARAKA_MK)
    KarakaType.PITRIKARAKA -> stringResource(StringKeyDosha.KARAKA_PIK)
    KarakaType.PUTRAKARAKA -> stringResource(StringKeyDosha.KARAKA_PUK)
    KarakaType.GNATIKARAKA -> stringResource(StringKeyDosha.KARAKA_GK)
    KarakaType.DARAKARAKA -> stringResource(StringKeyDosha.KARAKA_DK)
}

@Composable
private fun chaKarakaDescription(type: KarakaType): String = when (type) {
    KarakaType.ATMAKARAKA -> stringResource(StringKeyDosha.KARAKA_AK_DESC)
    KarakaType.AMATYAKARAKA -> stringResource(StringKeyDosha.KARAKA_AMK_DESC)
    KarakaType.BHRATRIKARAKA -> stringResource(StringKeyDosha.KARAKA_BK_DESC)
    KarakaType.MATRIKARAKA -> stringResource(StringKeyDosha.KARAKA_MK_DESC)
    KarakaType.PITRIKARAKA -> stringResource(StringKeyDosha.KARAKA_PIK_DESC)
    KarakaType.PUTRAKARAKA -> stringResource(StringKeyDosha.KARAKA_PUK_DESC)
    KarakaType.GNATIKARAKA -> stringResource(StringKeyDosha.KARAKA_GK_DESC)
    KarakaType.DARAKARAKA -> stringResource(StringKeyDosha.KARAKA_DK_DESC)
}

/** Percentage, 0..100, in the reader's own numerals. */
@Composable
private fun chaPercentText(value: Double): String {
    val rounded = value.coerceIn(0.0, 100.0).toInt()
    return rounded.localized() + "%"
}

/** Degrees to two decimal places, in the reader's own numerals. */
@Composable
private fun chaDegreeText(value: Double): String {
    val magnitude = kotlin.math.abs(value)
    val whole = magnitude.toInt()
    val hundredths = ((magnitude - whole) * 100.0).toInt().coerceIn(0, 99)
    val fraction = if (hundredths < 10) {
        (0).localized() + hundredths.localized()
    } else {
        hundredths.localized()
    }
    return whole.localized() + "." + fraction + stringResource(StringKeyUIExtra.DEGREE)
}

@Composable
private fun chaYearsText(years: Int): String =
    years.localized() + " " + stringResource(StringKeyMatch.MISC_YEARS)

/**
 * One dasha period, at either level.
 *
 * The old `SignDashaRow` put the sign name and the remaining-time text in a
 * `SpaceBetween` row and clamped the label to one line with
 * `softWrap = false` so the two would not collide. Here the label sits above
 * on its own line, the remaining time is a status line under the title, and
 * the dates and duration are ordinary data rows that wrap freely.
 */
@Composable
private fun ChaPeriodCard(
    level: String,
    sign: ZodiacSign,
    lord: Planet,
    startDate: LocalDate,
    endDate: LocalDate,
    progressPercent: Double,
    remainingText: String,
    accent: Color,
    language: Language
) {
    KitCard {
        KitCardHeader(
            title = sign.getLocalizedName(language),
            meta = level,
            badge = { KitBadge(text = lord.localizedAbbr(), color = accent) },
            status = {
                StatusLine(label = remainingText, color = accent)
            }
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.CHARA_SIGN_LORD),
            value = lord.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.CHARA_PERIOD_WINDOW),
            value = startDate.formatLocalized(DateFormat.FULL) + " – " +
                    endDate.formatLocalized(DateFormat.FULL)
        )
        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = stringResource(StringKeyUIExtra.CHARA_PROGRESS_LABEL),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S20,
                    color = AppTheme.TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))
                Text(
                    text = chaPercentText(progressPercent),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S20,
                    color = AppTheme.TextPrimary,
                    textAlign = TextAlign.End
                )
            }
            KitMeter(
                fraction = (progressPercent / 100.0).coerceIn(0.0, 1.0).toFloat(),
                color = accent
            )
        }
    }
}

/**
 * One antardasha inside an expanded mahadasha.
 *
 * The old `AntardashaRow` was a `SpaceBetween` row with the sign name clamped
 * to one line, the date range clamped to two, and `antardasha.interpretation`
 * never drawn at all. This one shows the interpretation, names the sign lord,
 * and lets everything wrap.
 */
@Composable
private fun ChaAntardashaBlock(
    antardasha: CharaAntardasha,
    isCurrent: Boolean,
    language: Language
) {
    val accent = if (isCurrent) AppTheme.AccentGold else AppTheme.TextMuted
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier.padding(top = 6.dp)
            ) {
                ChaDot(color = accent)
            }
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = antardasha.sign.getLocalizedName(language),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = if (isCurrent) AppTheme.TextPrimary else AppTheme.TextSecondary
                )
                Text(
                    text = antardasha.signLord.getLocalizedName(language) + " · " +
                            formatDateRange(antardasha.startDate, antardasha.endDate),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S18,
                    color = AppTheme.TextMuted
                )
            }
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Text(
                text = formatDurationYearsMonths(antardasha.durationMonths / 12.0),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextSecondary,
                textAlign = TextAlign.End
            )
        }
        if (antardasha.interpretation.isNotBlank()) {
            KitBody(text = antardasha.interpretation)
        }
    }
}

/**
 * Section headings. `SectionLabel` reads a `String`, and a `LazyListScope`
 * extension is not composable, so the key travels in and is resolved inside
 * the `item { }` lambda.
 */
private fun LazyListScope.chaSection(
    key: String,
    titleKey: StringKeyInterface,
    count: Int? = null
) {
    item(key = key) {
        SectionLabel(
            title = stringResource(titleKey),
            count = count,
            modifier = Modifier.padding(top = ScreenSpacing.SectionGap - ScreenSpacing.CardGap)
        )
    }
}

// ============================================================================
// Tab 1 — what is running right now
// ============================================================================

private fun LazyListScope.chaNowTab(
    result: CharaDashaResult,
    active: CharaActivePeriod?,
    asOfDate: LocalDate,
    language: Language
) {
    val maha = active?.mahadasha
    val antar = active?.antardasha

    chaSection("sec_now", StringKeyDosha.CHARA_DASHA_CURRENT)

    if (maha == null) {
        item(key = "no_period") {
            KitCard {
                KitCardHeader(
                    title = stringResource(StringKeyMatch.DASHA_NO_CURRENT_PERIOD),
                    badge = { KitIconBadge(icon = Icons.Outlined.Schedule, color = AppTheme.TextMuted) }
                )
                KitBody(text = stringResource(StringKeyUIExtra.CHARA_NO_ACTIVE_PERIOD))
            }
        }
    } else {
        item(key = "maha_now") {
            ChaPeriodCard(
                level = stringResource(StringKeyMatch.DASHA_LEVEL_MAHADASHA),
                sign = maha.sign,
                lord = maha.signLord,
                startDate = maha.startDate,
                endDate = maha.endDate,
                progressPercent = maha.getProgressPercent(asOfDate),
                remainingText = formatRemainingDuration(maha.getRemainingDays(asOfDate)),
                accent = AppTheme.AccentGold,
                language = language
            )
        }

        item(key = "antar_now") {
            if (antar == null) {
                KitCard {
                    KitCardHeader(
                        title = stringResource(StringKeyDosha.CHARA_DASHA_ANTARDASHA),
                        badge = { KitIconBadge(icon = Icons.Outlined.Schedule, color = AppTheme.TextMuted) }
                    )
                    KitBody(text = stringResource(StringKeyUIExtra.CHARA_NO_ANTARDASHA))
                }
            } else {
                ChaPeriodCard(
                    level = stringResource(StringKeyMatch.DASHA_LEVEL_ANTARDASHA),
                    sign = antar.sign,
                    lord = antar.signLord,
                    startDate = antar.startDate,
                    endDate = antar.endDate,
                    progressPercent = antar.getProgressPercent(asOfDate),
                    remainingText = formatDurationYearsMonths(antar.durationMonths / 12.0),
                    accent = AppTheme.AccentTeal,
                    language = language
                )
            }
        }

        if (antar != null && antar.interpretation.isNotBlank()) {
            item(key = "antar_reading") {
                ChaCard(
                    title = stringResource(StringKeyDosha.CHARA_DASHA_ANTARDASHA),
                    icon = Icons.Outlined.Insights,
                    tint = AppTheme.AccentTeal,
                    meta = antar.sign.getLocalizedName(language)
                ) {
                    KitBody(text = antar.interpretation)
                }
            }
        }
    }

    // ---- what this phase means, in the calculator's own words -------------
    chaSection("sec_reading", StringKeyMatch.INTERPRETATION_TITLE)

    if (result.interpretation.currentPhaseAnalysis.isNotBlank()) {
        item(key = "phase_reading") {
            ChaCard(
                title = stringResource(StringKeyUIExtra.CHARA_PHASE_NOW),
                icon = Icons.Outlined.Psychology,
                tint = AppTheme.AccentPrimary
            ) {
                KitBody(text = result.interpretation.currentPhaseAnalysis)
            }
        }
    }

    if (result.interpretation.futureOutlook.isNotBlank()) {
        item(key = "outlook") {
            ChaCard(
                title = stringResource(StringKeyUIExtra.CHARA_OUTLOOK),
                icon = Icons.Outlined.TrendingUp,
                tint = AppTheme.AccentGold
            ) {
                KitBody(text = result.interpretation.futureOutlook)
            }
        }
    }

    if (result.interpretation.generalGuidance.isNotEmpty()) {
        item(key = "guidance") {
            ChaCard(
                title = stringResource(StringKeyUIExtra.CHARA_GUIDANCE),
                icon = Icons.Outlined.Lightbulb,
                tint = AppTheme.AccentTeal
            ) {
                result.interpretation.generalGuidance.forEach { line ->
                    KitBullet(text = line)
                }
            }
        }
    }

    if (maha != null) {
        item(key = "maha_reading") {
            ChaCard(
                title = maha.sign.getLocalizedName(language),
                icon = Icons.Outlined.AutoAwesome,
                tint = AppTheme.AccentGold,
                meta = stringResource(StringKeyMatch.DASHA_LEVEL_MAHADASHA)
            ) {
                if (maha.specialSignificance.isNotBlank()) {
                    ChaProse(
                        label = stringResource(StringKeyUIExtra.CHARA_SPECIAL_SIGNIFICANCE),
                        body = maha.specialSignificance
                    )
                }
                ChaProse(
                    label = stringResource(StringKeyMatch.INTERPRETATION_GENERAL),
                    body = maha.interpretation.generalEffects
                )
                ChaProse(
                    label = stringResource(StringKeyMatch.INTERPRETATION_LORD_EFFECTS),
                    body = maha.interpretation.signLordEffects
                )
                ChaBullets(
                    label = stringResource(StringKeyAnalysis.KARAKA_ACTIVATION),
                    items = maha.interpretation.karakaActivation
                )
                ChaBullets(
                    label = stringResource(StringKeyMatch.INTERPRETATION_FAVORABLE),
                    items = maha.interpretation.favorableAreas
                )
                ChaBullets(
                    label = stringResource(StringKeyMatch.INTERPRETATION_CHALLENGES),
                    items = maha.interpretation.challengingAreas
                )
                ChaBullets(
                    label = stringResource(StringKeyMatch.INTERPRETATION_RECOMMENDATIONS),
                    items = maha.interpretation.recommendations
                )
            }
        }
    }

    // ---- how the sequence was derived -------------------------------------
    chaSection("sec_system", StringKeyDosha.CHARA_DASHA_ABOUT)

    item(key = "system") {
        ChaCard(
            title = stringResource(StringKeyUIExtra.CHARA_HOW_IT_WORKS),
            icon = Icons.Outlined.MenuBook,
            tint = AppTheme.AccentPrimary
        ) {
            KitBody(text = stringResource(StringKeyDosha.CHARA_DASHA_ABOUT_DESC))
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyUIExtra.CHARA_LAGNA_SIGN),
                value = result.lagnaSign.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.CHARA_LAGNA_PARITY),
                value = chaParityName(result.isOddLagna)
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.CHARA_STARTING_SIGN),
                value = result.startingSign.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.CHARA_DASHA_DIRECTION),
                value = chaDirectionName(result.countDirection)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.KARAKAMSHA_TITLE),
                value = result.karakamsha.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.CHARA_PERIODS_MAPPED),
                value = result.mahadashas.size.localized()
            )
            KitNote(
                text = stringResource(StringKeyUIExtra.CHARA_REFERENCE),
                icon = Icons.Outlined.MenuBook
            )
        }
    }
}

// ============================================================================
// Tab 2 — the eight Chara Karakas
// ============================================================================

private fun LazyListScope.chaKarakasTab(
    result: CharaDashaResult,
    language: Language
) {
    chaSection("sec_karaka_about", StringKeyDosha.KARAKA_ABOUT)

    item(key = "karaka_about") {
        ChaCard(
            title = stringResource(StringKeyDosha.KARAKA_SUBTITLE),
            icon = Icons.Outlined.MenuBook,
            tint = AppTheme.AccentPrimary
        ) {
            KitBody(text = stringResource(StringKeyDosha.KARAKA_ABOUT_DESC))
            KitNote(
                text = stringResource(StringKeyUIExtra.CHARA_KARAKA_ORDER),
                icon = Icons.Outlined.Insights
            )
        }
    }

    item(key = "karakamsha") {
        ChaCard(
            title = stringResource(StringKeyDosha.KARAKAMSHA_TITLE),
            icon = Icons.Outlined.Star,
            tint = AppTheme.AccentGold,
            meta = result.karakamsha.getLocalizedName(language)
        ) {
            KitBody(text = stringResource(StringKeyDosha.KARAKAMSHA_DESC))
            if (result.interpretation.karakamshaAnalysis.isNotBlank()) {
                KitInnerDivider()
                KitBody(text = result.interpretation.karakamshaAnalysis)
            }
        }
    }

    val karakas = result.charaKarakas.toList()
    chaSection("sec_karakas", StringKeyDosha.KARAKA_TITLE, count = karakas.size)

    items(
        count = karakas.size,
        key = { index -> "karaka_" + karakas[index].karakaType.name }
    ) { index ->
        ChaKarakaCard(karaka = karakas[index], language = language)
    }
}

/**
 * One karaka.
 *
 * The old card clamped the karaka title to one line and the planet name to
 * two, then put the degree and the sign in an end-aligned column that grew
 * into them. Here the planet abbreviation is the badge, the title wraps, and
 * the degree, sign and navamsa are data rows with room to breathe. The
 * calculator's own `description` — never drawn before — sits at the bottom.
 */
@Composable
private fun ChaKarakaCard(
    karaka: KarakaInfo,
    language: Language
) {
    val tint = AppTheme.getPlanetColor(karaka.planet)
    KitCard {
        KitCardHeader(
            title = chaKarakaTitle(karaka.karakaType),
            meta = karaka.planet.getLocalizedName(language),
            badge = { KitBadge(text = karaka.planet.localizedAbbr(), color = tint) }
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.SIGN_LABEL),
            value = karaka.sign.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.CHARA_DEGREE_LABEL),
            value = chaDegreeText(karaka.degreeInSign)
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.CHARA_NAVAMSA_LABEL),
            value = karaka.navamsaSign.getLocalizedName(language)
        )
        KitInnerDivider()
        KitBody(text = chaKarakaDescription(karaka.karakaType))
        if (karaka.description.isNotBlank()) {
            KitBody(text = karaka.description)
        }
    }
}

// ============================================================================
// Tab 3 — the whole sequence
// ============================================================================

private fun LazyListScope.chaTimelineTab(
    result: CharaDashaResult,
    active: CharaActivePeriod?,
    asOfDate: LocalDate,
    language: Language,
    expandedIds: Set<String>,
    onToggle: (String) -> Unit
) {
    chaSection("sec_timeline_about", StringKeyDosha.CHARA_DASHA_TIMELINE)

    item(key = "timeline_overview") {
        ChaCard(
            title = stringResource(StringKeyUIExtra.CHARA_HOW_IT_WORKS),
            icon = Icons.Outlined.CalendarMonth,
            tint = AppTheme.AccentPrimary
        ) {
            if (result.interpretation.systemOverview.isNotBlank()) {
                KitBody(text = result.interpretation.systemOverview)
            }
        }
    }

    val mahadashas = result.mahadashas
    chaSection("sec_sequence", StringKeyDosha.CHARA_DASHA_SEQUENCE, count = mahadashas.size)

    items(
        count = mahadashas.size,
        key = { index ->
            val maha = mahadashas[index]
            "maha_" + maha.sign.name + "_" + maha.startDate.toEpochDay() + "_" + index
        }
    ) { index ->
        val maha = mahadashas[index]
        val id = maha.sign.name + "_" + maha.startDate.toEpochDay()
        ChaMahadashaCard(
            mahadasha = maha,
            ordinal = index + 1,
            isCurrent = maha.isActiveOn(asOfDate),
            isExpanded = id in expandedIds,
            activeAntardasha = active?.antardasha,
            asOfDate = asOfDate,
            language = language,
            onToggle = { onToggle(id) }
        )
    }
}

/**
 * One mahadasha in the sequence, collapsed by default.
 *
 * The old card carried a `softWrap = false` "CURRENT" pill wedged beside the
 * sign name, a one-line meta line that ellipsised the lord, and a
 * `take(12)` on the antardashas. Here the current marker is a status line of
 * its own, the meta wraps, and every antardasha is listed with the
 * interpretation the calculator wrote for it.
 */
@Composable
private fun ChaMahadashaCard(
    mahadasha: CharaMahadasha,
    ordinal: Int,
    isCurrent: Boolean,
    isExpanded: Boolean,
    activeAntardasha: CharaAntardasha?,
    asOfDate: LocalDate,
    language: Language,
    onToggle: () -> Unit
) {
    val accent = if (isCurrent) AppTheme.AccentGold else AppTheme.TextMuted
    val status: (@Composable () -> Unit)? = if (isCurrent) {
        {
            StatusLine(
                label = stringResource(StringKeyMatch.MISC_CURRENT),
                color = AppTheme.AccentGold,
                detail = chaPercentText(mahadasha.getProgressPercent(asOfDate))
            )
        }
    } else {
        null
    }

    KitCard(
        onClick = onToggle,
        background = if (isCurrent) AppTheme.CardBackgroundElevated else AppTheme.CardBackground,
        border = if (isCurrent) AppTheme.AccentGold.copy(alpha = 0.4f) else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = mahadasha.sign.getLocalizedName(language),
            meta = mahadasha.signLord.getLocalizedName(language) + " · " +
                    chaYearsText(mahadasha.durationYears),
            badge = { KitBadge(text = ordinal.localized(), color = accent) },
            status = status
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.CHARA_PERIOD_WINDOW),
            value = formatDateRange(mahadasha.startDate, mahadasha.endDate)
        )
        if (isCurrent) {
            KitMeter(
                fraction = (mahadasha.getProgressPercent(asOfDate) / 100.0)
                    .coerceIn(0.0, 1.0).toFloat(),
                color = AppTheme.AccentGold
            )
        }

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()
            if (mahadasha.specialSignificance.isNotBlank()) {
                ChaProse(
                    label = stringResource(StringKeyUIExtra.CHARA_SPECIAL_SIGNIFICANCE),
                    body = mahadasha.specialSignificance
                )
            }
            ChaProse(
                label = stringResource(StringKeyMatch.INTERPRETATION_GENERAL),
                body = mahadasha.interpretation.generalEffects
            )
            ChaProse(
                label = stringResource(StringKeyMatch.INTERPRETATION_LORD_EFFECTS),
                body = mahadasha.interpretation.signLordEffects
            )
            ChaBullets(
                label = stringResource(StringKeyMatch.INTERPRETATION_FAVORABLE),
                items = mahadasha.interpretation.favorableAreas
            )
            ChaBullets(
                label = stringResource(StringKeyMatch.INTERPRETATION_CHALLENGES),
                items = mahadasha.interpretation.challengingAreas
            )

            if (mahadasha.antardashas.isNotEmpty()) {
                KitInnerDivider()
                KitFieldLabel(text = stringResource(StringKeyMatch.DASHA_LEVEL_ANTARDASHAS))
                KitNote(text = stringResource(StringKeyUIExtra.CHARA_ANTARDASHA_SUB))
                mahadasha.antardashas.forEach { antar ->
                    ChaAntardashaBlock(
                        antardasha = antar,
                        isCurrent = antar == activeAntardasha,
                        language = language
                    )
                }
            }
        }
    }
}
