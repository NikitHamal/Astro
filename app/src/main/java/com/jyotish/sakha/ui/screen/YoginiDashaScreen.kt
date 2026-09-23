package com.jyotish.sakha.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.YoginiDashaCalculator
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
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.viewmodel.YoginiDashaUiState
import com.jyotish.sakha.ui.viewmodel.YoginiDashaViewModel
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

private data class YoginiActivePeriod(
    val mahadasha: YoginiDashaCalculator.YoginiMahadasha?,
    val antardasha: YoginiDashaCalculator.YoginiAntardasha?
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

private fun resolveActiveYoginiPeriod(
    result: YoginiDashaCalculator.YoginiDashaResult,
    asOfDate: LocalDate
): YoginiActivePeriod {
    val currentMahadasha = result.mahadashas.find { it.isActiveOn(asOfDate) }
    val currentAntardasha = currentMahadasha?.getAntardashaOn(asOfDate)
    return YoginiActivePeriod(
        mahadasha = currentMahadasha,
        antardasha = currentAntardasha
    )
}

/**
 * Yogini Dasha, redrawn.
 *
 * The old screen leaned on a handful of layouts that could not survive a long
 * word or a Nepali locale: a `SpaceBetween` row whose label carried
 * `softWrap = false`, two `InfoItem`s sharing a row with no weights at all, a
 * two-up grid built from `chunked(2)`, a timeline rail whose connector was a
 * hard `height(60.dp)` regardless of the card beside it, and an `ACTIVE` badge
 * sitting inline with the period name. Everything below is built on the shared
 * ScreenKit vocabulary instead: one card shell, one header, one data row, and
 * no text that is allowed to be clipped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YoginiDashaScreen(
    chart: VedicChart?,
    onBack: () -> Unit,
    viewModel: YoginiDashaViewModel = hiltViewModel()
) {
    val language = LocalLanguage.current
    val zoneId = remember(chart?.birthData?.timezone) { resolveZoneId(chart?.birthData?.timezone) }
    val asOfDate = rememberZonedDate(zoneId)

    val chartKey = remember(chart) {
        chart?.generateUniqueKey()
    }

    LaunchedEffect(chartKey, language) {
        viewModel.loadYoginiDasha(chart, language)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activePeriod = remember(uiState, asOfDate) {
        (uiState as? YoginiDashaUiState.Success)?.result?.let { result ->
            resolveActiveYoginiPeriod(result, asOfDate)
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            // The header used to be handed a `currentPeriodInfo` it never read,
            // so the whole extraction ran on every recomposition for nothing.
            // The running period is the first thing on the first tab instead.
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.YOGINI_DASHA_TITLE),
                subtitle = chart?.birthData?.name ?: stringResource(StringKeyMatch.MISC_UNKNOWN),
                onBack = onBack
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(AppTheme.ScreenBackground)
        ) {
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith
                            fadeOut(animationSpec = tween(200))
                },
                label = "YoginiDashaStateTransition",
                contentKey = { state -> state::class.simpleName }
            ) { state ->
                when (state) {
                    is YoginiDashaUiState.Loading -> {
                        YoginiDashaLoadingContent()
                    }
                    is YoginiDashaUiState.Success -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            YoginiDashaTabRow(
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it }
                            )
                            when (selectedTab) {
                                0 -> CurrentYoginiTab(
                                    result = state.result,
                                    asOfDate = asOfDate,
                                    activePeriod = activePeriod
                                )
                                1 -> TimelineYoginiTab(
                                    result = state.result,
                                    asOfDate = asOfDate,
                                    activePeriod = activePeriod
                                )
                                2 -> DetailsYoginiTab(result = state.result)
                            }
                        }
                    }
                    is YoginiDashaUiState.Error -> {
                        YoginiDashaErrorContent(
                            message = state.message,
                            onRetry = { viewModel.loadYoginiDasha(chart) }
                        )
                    }
                    is YoginiDashaUiState.Idle -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            NeoVedicEmptyState(
                                title = stringResource(StringKeyDosha.YOGINI_DASHA_TITLE),
                                subtitle = stringResource(StringKey.NO_PROFILE_MESSAGE),
                                icon = Icons.Outlined.Timeline
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun VedicChart.generateUniqueKey(): String {
    return buildString {
        append(birthData.dateTime.toString())
        append("|")
        append(String.format("%.6f", birthData.latitude))
        append("|")
        append(String.format("%.6f", birthData.longitude))
    }
}

@Composable
private fun YoginiDashaTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        TabItem(title = stringResource(StringKeyDosha.SCREEN_ABOUT)),
        TabItem(title = stringResource(StringKeyDosha.SCREEN_TIMELINE)),
        TabItem(title = stringResource(StringKeyDosha.SCREEN_INTERPRETATION))
    )

    ModernPillTabRow(
        tabs = tabs,
        selectedIndex = selectedTab,
        onTabSelected = onTabSelected,
        modifier = Modifier.padding(
            horizontal = ScreenSpacing.ScreenHorizontal,
            vertical = ScreenSpacing.HairGap
        )
    )
}

// ---------------------------------------------------------------------------
// Tab 1 — the running period
// ---------------------------------------------------------------------------

@Composable
private fun CurrentYoginiTab(
    result: YoginiDashaCalculator.YoginiDashaResult,
    asOfDate: LocalDate,
    activePeriod: YoginiActivePeriod?
) {
    val language = LocalLanguage.current
    val mahadasha = activePeriod?.mahadasha
    val antardasha = activePeriod?.antardasha

    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "current_period") {
            CurrentYoginiPeriodCard(
                mahadasha = mahadasha,
                antardasha = antardasha,
                asOfDate = asOfDate,
                language = language
            )
        }

        if (mahadasha != null) {
            item(key = "current_effects") {
                CurrentYoginiEffectsCard(
                    mahadasha = mahadasha,
                    antardasha = antardasha
                )
            }

            // The calculator has always produced career, relationship, health
            // and spiritual readings plus recommendations and cautions. The
            // screen rendered exactly one of them and threw the rest away.
            item(key = "life_areas") {
                LifeAreasCard(interpretation = mahadasha.interpretation)
            }

            if (mahadasha.interpretation.recommendations.isNotEmpty() ||
                mahadasha.interpretation.cautionAreas.isNotEmpty()
            ) {
                item(key = "guidance") {
                    GuidanceCard(interpretation = mahadasha.interpretation)
                }
            }
        }

        item(key = "birth_balance") {
            BirthBalanceCard(balance = result.balanceAtBirth, language = language)
        }

        item(key = "applicability") {
            ApplicabilityCard(applicability = result.applicability, language = language)
        }

        item(key = "yogini_sequence") {
            YoginiSequenceCard(startingYogini = result.startingYogini, language = language)
        }

        item(key = "about_yogini") {
            AboutYoginiDashaCard()
        }
    }
}

@Composable
private fun CurrentYoginiPeriodCard(
    mahadasha: YoginiDashaCalculator.YoginiMahadasha?,
    antardasha: YoginiDashaCalculator.YoginiAntardasha?,
    asOfDate: LocalDate,
    language: Language
) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.YOGINI_DASHA_CURRENT),
            meta = stringResource(StringKey.DASHA_CURRENT_PERIOD),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Timeline,
                    color = AppTheme.AccentGold,
                    size = 46.dp
                )
            }
        )

        if (mahadasha == null) {
            KitNote(
                text = stringResource(StringKeyMatch.DASHA_NO_CURRENT_PERIOD),
                icon = Icons.Outlined.Info
            )
        } else {
            KitInnerDivider()

            ActiveYoginiLevelBlock(
                label = stringResource(StringKey.DASHA_MAHADASHA),
                name = mahadasha.yogini.getLocalizedName(language),
                dateRange = "${mahadasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} – ${mahadasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)}",
                remaining = formatRemainingLocalized(mahadasha.getRemainingDays(asOfDate), language),
                percent = mahadasha.getProgressPercent(asOfDate),
                color = getYoginiColor(mahadasha.yogini),
                language = language
            )

            if (antardasha != null) {
                KitInnerDivider()

                ActiveYoginiLevelBlock(
                    label = stringResource(StringKeyDosha.YOGINI_DASHA_ANTARDASHA),
                    name = antardasha.yogini.getLocalizedName(language),
                    dateRange = "${antardasha.startDate.formatLocalized(DateFormat.DAY_MONTH)} – ${antardasha.endDate.formatLocalized(DateFormat.DAY_MONTH)}",
                    remaining = formatRemainingDaysLocalized(antardasha.getRemainingDays(asOfDate), language),
                    percent = antardasha.getProgressPercent(asOfDate),
                    color = getYoginiColor(antardasha.yogini),
                    language = language
                )
            }
        }
    }
}

/**
 * One dasha level.
 *
 * The previous version put the level label and the yogini name at opposite
 * ends of a `SpaceBetween` row, and because the label carried
 * `maxLines = 1, softWrap = false` the Nepali "अन्तर्दशा" simply pushed the
 * name off the card. The label now owns its own line, the name and its
 * percentage are weighted against each other, the bar spans the full width and
 * the date range sits underneath where it is free to wrap.
 */
@Composable
private fun ActiveYoginiLevelBlock(
    label: String,
    name: String,
    dateRange: String,
    remaining: String,
    percent: Double,
    color: Color,
    language: Language
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        KitFieldLabel(text = label)

        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = name,
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = formatPercentLocalized(percent, language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S18,
                lineHeight = NeoVedicFontSizes.S24,
                color = color
            )
        }

        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))

        KitMeter(fraction = (percent / 100.0).toFloat(), color = color, height = 8.dp)

        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))

        Text(
            text = dateRange,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = AppTheme.TextMuted,
            modifier = Modifier.fillMaxWidth()
        )

        if (remaining.isNotEmpty()) {
            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
            Text(
                text = remaining,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.AccentTeal,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CurrentYoginiEffectsCard(
    mahadasha: YoginiDashaCalculator.YoginiMahadasha,
    antardasha: YoginiDashaCalculator.YoginiAntardasha?
) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.YOGINI_GENERAL_EFFECTS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Star,
                    color = AppTheme.AccentGold,
                    size = 46.dp
                )
            }
        )

        KitBody(text = mahadasha.interpretation.generalEffects, color = AppTheme.TextPrimary)

        if (antardasha != null) {
            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyDosha.YOGINI_DASHA_ANTARDASHA))
            KitBody(text = antardasha.interpretation)
        }
    }
}

@Composable
private fun LifeAreasCard(interpretation: YoginiDashaCalculator.YoginiInterpretation) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKey.INSIGHTS_LIFE_AREAS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Insights,
                    color = AppTheme.AccentTeal,
                    size = 46.dp
                )
            }
        )

        EffectSection(
            title = stringResource(StringKeyAnalysis.AREA_CAREER),
            text = interpretation.careerEffects,
            accent = AppTheme.AccentPrimary
        )
        EffectSection(
            title = stringResource(StringKeyAnalysis.AREA_RELATIONSHIPS),
            text = interpretation.relationshipEffects,
            accent = AppTheme.AccentGold
        )
        EffectSection(
            title = stringResource(StringKeyAnalysis.AREA_HEALTH),
            text = interpretation.healthEffects,
            accent = AppTheme.SuccessColor
        )
        EffectSection(
            title = stringResource(StringKeyAnalysis.AREA_SPIRITUALITY),
            text = interpretation.spiritualEffects,
            accent = AppTheme.AccentTeal
        )
    }
}

@Composable
private fun EffectSection(title: String, text: String, accent: Color) {
    if (text.isNotBlank()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            KitFieldLabel(text = title, color = accent)
            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
            KitBody(text = text)
        }
    }
}

@Composable
private fun GuidanceCard(interpretation: YoginiDashaCalculator.YoginiInterpretation) {
    val recommendations = interpretation.recommendations
    val cautions = interpretation.cautionAreas
    val recommendationsLabel = stringResource(StringKeyDosha.UI_RECOMMENDATIONS)
    val cautionsLabel = stringResource(StringKeyAnalysis.CAUTIONS)
    val tone = if (recommendations.isNotEmpty()) AppTheme.SuccessColor else AppTheme.WarningColor

    KitCard {
        KitCardHeader(
            title = if (recommendations.isNotEmpty()) recommendationsLabel else cautionsLabel,
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Lightbulb,
                    color = tone,
                    size = 46.dp
                )
            }
        )

        recommendations.forEach { recommendation ->
            KitBullet(
                text = recommendation,
                icon = Icons.Outlined.CheckCircle,
                markerColor = AppTheme.SuccessColor
            )
        }

        if (cautions.isNotEmpty()) {
            if (recommendations.isNotEmpty()) {
                KitInnerDivider()
                KitFieldLabel(text = cautionsLabel, color = AppTheme.WarningColor)
            }
            cautions.forEach { caution ->
                KitBullet(
                    text = caution,
                    icon = Icons.Outlined.Warning,
                    markerColor = AppTheme.WarningColor
                )
            }
        }
    }
}

/**
 * Balance of the first yogini at birth.
 *
 * Four figures used to sit in two `SpaceBetween` rows of unweighted `Column`s,
 * which meant a long Nepali value in the left slot grew straight through the
 * right one. They are `KitDataRow`s now: label left, value right-aligned, both
 * weighted, both free to wrap.
 */
@Composable
private fun BirthBalanceCard(
    balance: YoginiDashaCalculator.BalanceAtBirth,
    language: Language
) {
    val color = getYoginiColor(balance.yogini)
    val elapsedPercent = if (balance.totalYears > 0) {
        (balance.elapsed / balance.totalYears) * 100.0
    } else {
        0.0
    }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.YOGINI_DASHA_BALANCE),
            badge = {
                KitBadge(
                    text = balance.yogini.planet.localizedAbbr(),
                    color = color,
                    size = 46.dp
                )
            },
            status = {
                StatusLine(
                    label = balance.yogini.getLocalizedName(language),
                    color = color
                )
            }
        )

        KitInnerDivider()

        KitDataRow(
            label = stringResource(StringKey.DASHA_DURATION),
            value = formatYearsLocalized(balance.totalYears, language)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.YOGINI_DASHA_BALANCE),
            value = formatNumber(balance.balanceDays.toInt(), language) + " " + stringResource(StringKey.DAYS),
            valueColor = AppTheme.AccentTeal
        )
        KitDataRow(
            label = stringResource(StringKey.DASHA_PROGRESS),
            value = formatPercentLocalized(elapsedPercent, language)
        )

        KitMeter(fraction = (elapsedPercent / 100.0).toFloat(), color = color)
    }
}

@Composable
private fun ApplicabilityCard(
    applicability: YoginiDashaCalculator.Applicability,
    language: Language
) {
    val tone = if (applicability.isRecommended) AppTheme.SuccessColor else AppTheme.InfoColor
    val recommendedLabel = stringResource(StringKeyDosha.YOGINI_DASHA_RECOMMENDED)
    // Hoisted so the composable lambda is never the body of one `if` branch
    // with `null` in the other — that shape does not infer.
    val status: (@Composable () -> Unit)? = if (applicability.isRecommended) {
        { StatusLine(label = recommendedLabel, color = tone) }
    } else {
        null
    }

    KitCard(
        background = tone.copy(alpha = 0.07f),
        border = tone.copy(alpha = 0.24f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.YOGINI_DASHA_APPLICABILITY),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Info,
                    color = tone,
                    size = 46.dp
                )
            },
            status = status
        )

        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_SCORE),
            value = formatPercentLocalized(applicability.applicabilityScore * 100.0, language),
            valueColor = tone
        )
        KitMeter(fraction = applicability.applicabilityScore.toFloat(), color = tone)

        if (applicability.reasons.isNotEmpty()) {
            KitInnerDivider()
            applicability.reasons.forEach { reason ->
                KitBullet(text = reason)
            }
        }
    }
}

/**
 * The 36-year cycle.
 *
 * It used to be a hand-rolled two-up grid (`sequence.chunked(2)` into a
 * `SpaceBetween` row of half-width tiles), so every name and duration had a
 * little over a third of the screen to itself and the two columns never lined
 * up. Eight full-width rows read faster and cannot crop.
 */
@Composable
private fun YoginiSequenceCard(
    startingYogini: YoginiDashaCalculator.Yogini,
    language: Language
) {
    val sequence = remember(startingYogini) {
        YoginiDashaCalculator.getYoginiSequence(startingYogini)
    }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.YOGINI_DASHA_SEQUENCE),
            meta = formatYearsLocalized(sequence.sumOf { it.years }, language)
        )

        KitInnerDivider()

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
        ) {
            sequence.forEachIndexed { index, yogini ->
                YoginiSequenceRow(
                    yogini = yogini,
                    isStart = index == 0,
                    language = language
                )
            }
        }
    }
}

@Composable
private fun YoginiSequenceRow(
    yogini: YoginiDashaCalculator.Yogini,
    isStart: Boolean,
    language: Language
) {
    val color = getYoginiColor(yogini)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KitBadge(
            text = yogini.planet.localizedAbbr(),
            color = color,
            size = 38.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = yogini.getLocalizedName(language),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S18,
                lineHeight = NeoVedicFontSizes.S22,
                color = if (isStart) color else AppTheme.TextPrimary
            )
            Text(
                text = yogini.nature.getLocalizedName(language),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S12,
                lineHeight = NeoVedicFontSizes.S17,
                color = AppTheme.TextMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = formatYearsLocalized(yogini.years, language),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.7f, fill = false)
        )
    }
}

@Composable
private fun AboutYoginiDashaCard() {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "yogini-about-rotation"
    )

    KitCard(onClick = { isExpanded = !isExpanded }) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.YOGINI_DASHA_ABOUT),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Info,
                    color = AppTheme.InfoColor,
                    size = 46.dp
                )
            },
            trailing = { ExpandChevron(rotation = rotation) }
        )

        KitExpandable(expanded = isExpanded) {
            KitBody(text = stringResource(StringKeyDosha.YOGINI_DASHA_ABOUT_DESC))
        }
    }
}

@Composable
private fun ExpandChevron(rotation: Float) {
    Icon(
        imageVector = Icons.Default.ExpandMore,
        contentDescription = null,
        tint = AppTheme.TextMuted,
        modifier = Modifier
            .padding(top = 10.dp)
            .size(24.dp)
            .rotate(rotation)
    )
}

// ---------------------------------------------------------------------------
// Tab 2 — the timeline
// ---------------------------------------------------------------------------

@Composable
private fun TimelineYoginiTab(
    result: YoginiDashaCalculator.YoginiDashaResult,
    asOfDate: LocalDate,
    activePeriod: YoginiActivePeriod?
) {
    val language = LocalLanguage.current

    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "timeline_header") {
            TimelineHeaderCard(result = result, language = language)
        }

        items(
            items = result.mahadashas,
            key = { mahadasha -> "${mahadasha.yogini.ordinal}_${mahadasha.startDate.toEpochDay()}" }
        ) { mahadasha ->
            YoginiMahadashaCard(
                mahadasha = mahadasha,
                isCurrent = mahadasha == activePeriod?.mahadasha,
                currentAntardasha = if (mahadasha == activePeriod?.mahadasha) activePeriod.antardasha else null,
                language = language,
                asOfDate = asOfDate
            )
        }
    }
}

@Composable
private fun TimelineHeaderCard(
    result: YoginiDashaCalculator.YoginiDashaResult,
    language: Language
) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.YOGINI_DASHA_TIMELINE),
            meta = formatNumber(result.mahadashas.size, language) + " " + stringResource(StringKey.DASHA_PERIOD),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Timeline,
                    color = AppTheme.AccentGold,
                    size = 46.dp
                )
            }
        )

        KitInnerDivider()

        // Both of these were computed on every load and shown nowhere.
        KitDataRow(
            label = stringResource(StringKeyDosha.BIRTH_NAKSHATRA),
            value = result.birthNakshatra.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.DASHA_YOGINI),
            value = result.startingYogini.getLocalizedName(language),
            valueColor = getYoginiColor(result.startingYogini)
        )
    }
}

/**
 * A mahadasha in the timeline.
 *
 * The old card hung off a hand-drawn rail whose connector was a literal
 * `height(60.dp)` — its own comment conceded the height should follow the
 * content — so the line stopped halfway down any expanded card and floated
 * past any short one. The rail is gone; the card carries its own state through
 * a tinted background, a border and a `StatusLine`, and the `ACTIVE` badge no
 * longer shares a row with the period name.
 */
@Composable
private fun YoginiMahadashaCard(
    mahadasha: YoginiDashaCalculator.YoginiMahadasha,
    isCurrent: Boolean,
    currentAntardasha: YoginiDashaCalculator.YoginiAntardasha?,
    language: Language,
    asOfDate: LocalDate
) {
    var isExpanded by rememberSaveable(
        key = "yogini_md_${mahadasha.yogini.ordinal}_${mahadasha.startDate.toEpochDay()}"
    ) { mutableStateOf(isCurrent) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "yogini-mahadasha-rotation"
    )

    val color = getYoginiColor(mahadasha.yogini)
    val isPast = mahadasha.endDate.isBefore(asOfDate)
    val statusLabel = when {
        isCurrent -> stringResource(StringKey.DASHA_ACTIVE)
        isPast -> stringResource(StringKeyAnalysis.KEYWORD_PAST)
        else -> stringResource(StringKeyDosha.UI_UPCOMING)
    }
    val statusColor = when {
        isCurrent -> color
        isPast -> AppTheme.TextSubtle
        else -> AppTheme.TextMuted
    }

    KitCard(
        onClick = { isExpanded = !isExpanded },
        background = if (isCurrent) color.copy(alpha = 0.06f) else AppTheme.CardBackground,
        border = if (isCurrent) color.copy(alpha = 0.30f) else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = mahadasha.yogini.getLocalizedName(language),
            meta = "${mahadasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} – ${mahadasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)} · ${formatYearsLocalized(mahadasha.durationYears, language)}",
            badge = {
                KitBadge(
                    text = mahadasha.yogini.planet.localizedAbbr(),
                    color = color,
                    size = 46.dp
                )
            },
            status = { StatusLine(label = statusLabel, color = statusColor) },
            trailing = { ExpandChevron(rotation = rotation) }
        )

        if (isCurrent) {
            KitMeter(
                fraction = (mahadasha.getProgressPercent(asOfDate) / 100.0).toFloat(),
                color = color,
                height = 8.dp
            )
        }

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
            ) {
                mahadasha.antardashas.forEach { antardasha ->
                    YoginiAntardashaRow(
                        antardasha = antardasha,
                        isCurrent = antardasha == currentAntardasha,
                        language = language,
                        asOfDate = asOfDate
                    )
                }
            }
        }
    }
}

/**
 * One antardasha.
 *
 * Previously a weighted start block fought an unweighted end column under
 * `SpaceBetween`, and the live percentage was wedged in beside the name. Now
 * the dates and the duration live in the same growing column as the name, and
 * only the percentage — a value of fixed width — sits to the right.
 */
@Composable
private fun YoginiAntardashaRow(
    antardasha: YoginiDashaCalculator.YoginiAntardasha,
    isCurrent: Boolean,
    language: Language,
    asOfDate: LocalDate
) {
    val color = getYoginiColor(antardasha.yogini)
    val isPast = antardasha.endDate.isBefore(asOfDate)
    val nameColor = when {
        isCurrent -> color
        isPast -> AppTheme.TextMuted
        else -> AppTheme.TextPrimary
    }
    val remaining = if (isCurrent) {
        formatRemainingDaysLocalized(antardasha.getRemainingDays(asOfDate), language)
    } else {
        ""
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isCurrent) color.copy(alpha = 0.10f) else Color.Transparent,
                shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(
                    color = if (isPast) color.copy(alpha = 0.35f) else color,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = antardasha.yogini.planet.localizedAbbr(),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S12,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = antardasha.yogini.getLocalizedName(language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S20,
                color = nameColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${antardasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} – ${antardasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)} · ${formatMonthsLocalized(antardasha.durationMonths, language)}",
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted
            )
            if (remaining.isNotEmpty()) {
                Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                Text(
                    text = remaining,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S18,
                    color = AppTheme.AccentTeal
                )
            }
        }

        if (isCurrent) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = formatPercentLocalized(antardasha.getProgressPercent(asOfDate), language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S20,
                color = color
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Tab 3 — the eight yoginis
// ---------------------------------------------------------------------------

@Composable
private fun DetailsYoginiTab(result: YoginiDashaCalculator.YoginiDashaResult) {
    val language = LocalLanguage.current

    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "details_header") {
            SectionLabel(
                title = stringResource(StringKeyDosha.DASHA_YOGINI),
                count = YoginiDashaCalculator.Yogini.entries.size,
                accent = AppTheme.AccentGold
            )
        }

        items(
            items = YoginiDashaCalculator.Yogini.entries,
            key = { it.ordinal }
        ) { yogini ->
            YoginiDetailCard(
                yogini = yogini,
                isStarting = yogini == result.startingYogini,
                language = language
            )
        }
    }
}

/**
 * The name used to be clamped to one line with an ellipsis and the nature sat
 * beside it in a `softWrap = false` chip — the exact pairing that produced the
 * broken "Moderate" chip elsewhere in the app. The nature is a `StatusLine` on
 * its own baseline now and nothing is clipped.
 */
@Composable
private fun YoginiDetailCard(
    yogini: YoginiDashaCalculator.Yogini,
    isStarting: Boolean,
    language: Language
) {
    var isExpanded by rememberSaveable(key = "yogini_detail_${yogini.ordinal}") { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "yogini-detail-rotation"
    )

    val color = getYoginiColor(yogini)
    val natureColor = getNatureColor(yogini.nature)

    KitCard(
        onClick = { isExpanded = !isExpanded },
        background = if (isStarting) color.copy(alpha = 0.06f) else AppTheme.CardBackground,
        border = if (isStarting) color.copy(alpha = 0.30f) else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = yogini.getLocalizedName(language),
            meta = formatYearsLocalized(yogini.years, language) + " · " + yogini.planet.getLocalizedName(language),
            badge = {
                KitBadge(
                    text = yogini.planet.localizedAbbr(),
                    color = color,
                    size = 46.dp
                )
            },
            status = {
                StatusLine(
                    label = yogini.nature.getLocalizedName(language),
                    color = natureColor
                )
            },
            trailing = { ExpandChevron(rotation = rotation) }
        )

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyDosha.YOGINI_GENERAL_EFFECTS))
            KitBody(text = yogini.getDescription(language))
        }
    }
}

// ---------------------------------------------------------------------------
// Full-screen states
// ---------------------------------------------------------------------------

@Composable
private fun YoginiDashaLoadingContent() {
    YoginiStateBlock(
        title = stringResource(StringKey.DASHA_CALCULATING_TIMELINE),
        body = stringResource(StringKey.DASHA_CALCULATING_DESC),
        indicator = {
            CircularProgressIndicator(
                modifier = Modifier.size(44.dp),
                color = AppTheme.AccentPrimary,
                strokeWidth = 3.dp
            )
        }
    )
}

@Composable
private fun YoginiDashaErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    YoginiStateBlock(
        title = stringResource(StringKey.DASHA_CALCULATION_FAILED),
        body = message,
        indicator = {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = AppTheme.ErrorColor,
                modifier = Modifier.size(48.dp)
            )
        }
    ) {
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
                letterSpacing = 0.6.sp
            )
        }
    }
}

/**
 * The shared shape of the full-screen states. The three of them used to centre
 * a `Column` with no horizontal inset inside an 80dp gradient box and style the
 * text with `MaterialTheme.typography` roles no other screen uses; a long error
 * message ran edge to edge and the retry label was pinned to one line with
 * `softWrap = false` inside a button with no minimum height.
 */
@Composable
private fun YoginiStateBlock(
    title: String,
    body: String,
    indicator: @Composable () -> Unit,
    action: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        indicator()
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Text(
            text = title,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S24,
            lineHeight = NeoVedicFontSizes.S30,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = body,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.Center
        )
        action?.invoke(this)
    }
}

// ---------------------------------------------------------------------------
// Colours and number formatting
// ---------------------------------------------------------------------------

@Composable
private fun getYoginiColor(yogini: YoginiDashaCalculator.Yogini): Color {
    return AppTheme.getPlanetColor(yogini.planet)
}

@Composable
private fun getNatureColor(nature: YoginiDashaCalculator.YoginiNature): Color {
    return when (nature) {
        YoginiDashaCalculator.YoginiNature.HIGHLY_AUSPICIOUS -> AppTheme.SuccessColor
        YoginiDashaCalculator.YoginiNature.AUSPICIOUS -> com.jyotish.sakha.ui.theme.SuccessDark
        YoginiDashaCalculator.YoginiNature.MIXED -> AppTheme.InfoColor
        YoginiDashaCalculator.YoginiNature.CHALLENGING -> AppTheme.WarningColor
        YoginiDashaCalculator.YoginiNature.DIFFICULT -> AppTheme.ErrorColor
    }
}

private fun formatNumber(number: Int, language: Language): String {
    return when (language) {
        Language.ENGLISH -> number.toString()
        Language.NEPALI -> BikramSambatConverter.toNepaliNumerals(number)
    }
}

private fun formatPercentLocalized(percent: Double, language: Language): String {
    val rounded = percent.roundToInt().coerceIn(0, 100)
    return formatNumber(rounded, language) + StringResources.get(StringKeyUIExtra.PERCENT, language)
}

private fun formatMonthsLocalized(months: Double, language: Language): String {
    val rounded = months.roundToInt().coerceAtLeast(1)
    return formatNumber(rounded, language) + " " + StringResources.get(StringKey.UNIT_MONTHS, language)
}

/**
 * DURATION_YEARS_FMT is a `%d` template, and the old call handed it the
 * *string* produced by [formatNumber]. `String.format` threw, StringResources
 * swallowed the exception and returned the template, so every duration on this
 * screen rendered as the literal "%d years". Substituting directly keeps the
 * Nepali numerals and cannot throw.
 */
private fun formatYearsLocalized(years: Int, language: Language): String {
    return if (years == 1) {
        StringResources.get(StringKey.DURATION_YEAR_FMT, language)
    } else {
        StringResources.get(StringKey.DURATION_YEARS_FMT, language)
            .replace("%d", formatNumber(years, language))
    }
}

/**
 * A mahadasha runs for years, so counting it out in months is noise. Anything
 * shorter than a year falls through to [formatRemainingDaysLocalized].
 */
private fun formatRemainingLocalized(days: Long, language: Language): String {
    if (days <= 0) return ""
    if (days < 365L) return formatRemainingDaysLocalized(days, language)
    val years = (days / 365L).toInt()
    val months = ((days % 365L) / 30L).toInt()
    return StringResources.get(
        StringKey.REMAINING_PERIOD_YEARS,
        language,
        formatNumber(years, language),
        formatNumber(months, language)
    )
}

private fun formatRemainingDaysLocalized(days: Long, language: Language): String {
    if (days <= 0) return ""
    val months = days / 30
    val remainingDays = days % 30

    return when {
        months > 0 && remainingDays > 0 ->
            StringResources.get(StringKey.REMAINING_PERIOD_MONTHS_DAYS, language, formatNumber(months.toInt(), language), formatNumber(remainingDays.toInt(), language))
        months > 0 ->
            StringResources.get(StringKey.REMAINING_PERIOD_MONTHS, language, formatNumber(months.toInt(), language))
        else ->
            StringResources.get(StringKey.REMAINING_PERIOD_DAYS, language, formatNumber(remainingDays.toInt(), language))
    }
}

private fun resolveZoneId(timezone: String?): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}
