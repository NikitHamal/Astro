package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.data.repository.SavedChart
import com.jyotish.sakha.ephemeris.synastry.AspectNature
import com.jyotish.sakha.ephemeris.synastry.CompatibilityCategory
import com.jyotish.sakha.ephemeris.synastry.HouseOverlay
import com.jyotish.sakha.ephemeris.synastry.SynastryAnalysisResult
import com.jyotish.sakha.ephemeris.synastry.SynastryAspect
import com.jyotish.sakha.ephemeris.synastry.SynastryCalculator
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitExpandable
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
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.viewmodel.ChartViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Synastry — comparing two charts.
 *
 * Redesigned by hand. What the previous version got wrong, in the order a
 * user meets it:
 *
 *  * The two chart pickers were half-width cards side by side under
 *    `SpaceEvenly`, each with `maxLines = 1, overflow = Ellipsis` on the
 *    name. Any name longer than about eight characters was cut, which on a
 *    screen whose entire job is telling you which two people are being
 *    compared is the worst possible place to truncate. They are full-width
 *    rows now and names wrap.
 *  * The score was a 140dp ring with `36.sp` inside it and a bare "%" on the
 *    line below, so the percent sign read as though it belonged to nothing.
 *  * Three "mini chips" were labelled "Astro", "Daily Life" and "Vedic Core"
 *    in hardcoded English, at `labelSmall` with `maxLines = 1` inside a
 *    `weight(1f)` third of the row — guaranteed truncation in either
 *    language.
 *  * Each aspect read `Sun B Moon`, because `aspectType.symbol` is the
 *    single letter "B" for a benefic drishti. The letter was also drawn at
 *    22.sp inside a 44dp disc as though it were an astrological glyph.
 *  * `result.aspects.take(20)` silently dropped the rest.
 *  * The house overlay headings were English string concatenation:
 *    `"${name}'s planets in ${other}'s houses"`.
 *  * `overlay.planet.displayName` and `ZodiacSign.displayName` printed raw
 *    English enum labels in the Nepali build.
 *  * Every tab body was a single `item { Column { … } }` inside a
 *    `LazyColumn`, so the list virtualised nothing at all.
 *
 * Data the calculator produced that nothing rendered: `aspect.interpretation`,
 * `aspect.strength`, which chart each planet came from, `overlay.interpretation`,
 * `result.sunMoonAspects`, `result.venusMarsAspects`,
 * `result.ascendantConnections` and `result.relationshipReadiness`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynastryScreen(
    savedCharts: List<SavedChart>,
    viewModel: ChartViewModel,
    onBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val language = currentLanguage()

    var selectedChart1Id by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedChart2Id by rememberSaveable { mutableStateOf<Long?>(null) }
    var chart1 by remember { mutableStateOf<VedicChart?>(null) }
    var chart2 by remember { mutableStateOf<VedicChart?>(null) }

    var synastryResult by remember { mutableStateOf<SynastryAnalysisResult?>(null) }
    var isCalculating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }

    var showChart1Selector by remember { mutableStateOf(false) }
    var showChart2Selector by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(selectedChart1Id) {
        val id = selectedChart1Id
        chart1 = if (id == null) null else withContext(Dispatchers.IO) { viewModel.getChartById(id) }
    }

    LaunchedEffect(selectedChart2Id) {
        val id = selectedChart2Id
        chart2 = if (id == null) null else withContext(Dispatchers.IO) { viewModel.getChartById(id) }
    }

    // Retry used to work by nulling both charts and putting them straight
    // back, which relied on the recomposition ordering to re-fire this
    // effect. A counter says what was meant.
    LaunchedEffect(chart1, chart2, language, retryToken) {
        val a = chart1
        val b = chart2
        if (a != null && b != null) {
            isCalculating = true
            errorMessage = null
            try {
                synastryResult = withContext(Dispatchers.Default) {
                    SynastryCalculator.calculate(chart1 = a, chart2 = b, language = language)
                }
            } catch (e: Exception) {
                synastryResult = null
                errorMessage = e.message
                    ?: StringResources.get(StringKeyDosha.SYNASTRY_CALC_FAILED, language)
            }
            isCalculating = false
        } else {
            synastryResult = null
            errorMessage = null
        }
    }

    if (showInfoDialog) {
        SynastryInfoDialog(onDismiss = { showInfoDialog = false })
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.SYNASTRY_TITLE),
                subtitle = stringResource(StringKeyDosha.SYNASTRY_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyDosha.SYNASTRY_INFO_TITLE),
                            tint = AppTheme.TextPrimary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        val result = synastryResult
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (result != null) {
                ModernPillTabRow(
                    tabs = listOf(
                        TabItem(title = stringResource(StringKeyDosha.SYNASTRY_OVERVIEW)),
                        TabItem(title = stringResource(StringKeyDosha.SYNASTRY_ASPECTS)),
                        TabItem(title = stringResource(StringKeyDosha.SYNASTRY_HOUSES)),
                        TabItem(title = stringResource(StringKeyDosha.SYNASTRY_COMPATIBILITY))
                    ),
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.padding(top = ScreenSpacing.ScreenTop)
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = screenContentPadding(),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
            ) {
                item(key = "pick-label") {
                    SectionLabel(title = stringResource(StringKeyDosha.SYNASTRY_SELECT_CHARTS))
                }

                item(key = "pick") {
                    SynPickerCard(
                        chart1 = chart1,
                        chart2 = chart2,
                        hasSelection = selectedChart1Id != null || selectedChart2Id != null,
                        canSwap = selectedChart1Id != null && selectedChart2Id != null,
                        language = language,
                        onSelectChart1 = { showChart1Selector = true },
                        onSelectChart2 = { showChart2Selector = true },
                        onSwap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val temp = selectedChart1Id
                            selectedChart1Id = selectedChart2Id
                            selectedChart2Id = temp
                        },
                        onClear = {
                            selectedChart1Id = null
                            selectedChart2Id = null
                        }
                    )
                }

                if (savedCharts.isEmpty()) {
                    item(key = "no-charts") {
                        KitCard {
                            KitNote(
                                text = stringResource(StringKeyMatch.MATCH_CREATE_CHARTS_FIRST),
                                icon = Icons.Outlined.Info
                            )
                        }
                    }
                }

                val error = errorMessage
                when {
                    isCalculating -> item(key = "calculating") {
                        CalculatingState(label = stringResource(StringKeyDosha.SYNASTRY_ANALYZING))
                    }

                    error != null -> item(key = "error") {
                        SynErrorCard(error = error, onRetry = { retryToken++ })
                    }

                    result == null && savedCharts.isNotEmpty() -> item(key = "prompt") {
                        KitCard {
                            KitCardHeader(
                                title = stringResource(StringKeyUIExtra.SYN_PICK_BOTH),
                                badge = {
                                    KitIconBadge(
                                        icon = Icons.Outlined.Favorite,
                                        color = AppTheme.AccentPrimary
                                    )
                                }
                            )
                            KitBody(text = stringResource(StringKeyUIExtra.SYN_PICK_BOTH_BODY))
                        }
                    }
                }

                if (result != null) {
                    val a = chart1
                    val b = chart2
                    when (selectedTab) {
                        0 -> synOverviewTab(result, a, b, language)
                        1 -> synAspectsTab(result, language)
                        2 -> synHousesTab(result, a, b, language)
                        else -> synCompatibilityTab(result, language)
                    }
                }
            }
        }
    }

    if (showChart1Selector) {
        SynChartSheet(
            title = stringResource(StringKeyDosha.SYNASTRY_CHART_1),
            accentColor = AppTheme.AccentPrimary,
            charts = savedCharts,
            selectedId = selectedChart1Id,
            excludeId = selectedChart2Id,
            onSelect = { id ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedChart1Id = id
                showChart1Selector = false
            },
            onDismiss = { showChart1Selector = false }
        )
    }

    if (showChart2Selector) {
        SynChartSheet(
            title = stringResource(StringKeyDosha.SYNASTRY_CHART_2),
            accentColor = AppTheme.AccentTeal,
            charts = savedCharts,
            selectedId = selectedChart2Id,
            excludeId = selectedChart1Id,
            onSelect = { id ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedChart2Id = id
                showChart2Selector = false
            },
            onDismiss = { showChart2Selector = false }
        )
    }
}

// ---------------------------------------------------------------------------
// Picking the two charts
// ---------------------------------------------------------------------------

/**
 * Both pickers, stacked full width.
 *
 * Side by side at half width each, a name had roughly sixteen characters of
 * room before the ellipsis took over — and the ascendant underneath it had
 * less. Stacked, each row has the whole screen and nothing is clamped.
 */
@Composable
private fun SynPickerCard(
    chart1: VedicChart?,
    chart2: VedicChart?,
    hasSelection: Boolean,
    canSwap: Boolean,
    language: Language,
    onSelectChart1: () -> Unit,
    onSelectChart2: () -> Unit,
    onSwap: () -> Unit,
    onClear: () -> Unit
) {
    KitCard {
        SynPickerRow(
            label = stringResource(StringKeyDosha.SYNASTRY_CHART_1),
            chart = chart1,
            accent = AppTheme.AccentPrimary,
            language = language,
            onClick = onSelectChart1
        )

        KitInnerDivider()

        SynPickerRow(
            label = stringResource(StringKeyDosha.SYNASTRY_CHART_2),
            chart = chart2,
            accent = AppTheme.AccentTeal,
            language = language,
            onClick = onSelectChart2
        )

        if (hasSelection) {
            KitInnerDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
            ) {
                if (canSwap) {
                    SynTextAction(
                        label = stringResource(StringKeyDosha.SYNASTRY_SWAP),
                        icon = Icons.Filled.SwapHoriz,
                        tint = AppTheme.AccentPrimary,
                        onClick = onSwap
                    )
                }
                SynTextAction(
                    label = stringResource(StringKeyDosha.SYNASTRY_CLEAR),
                    icon = Icons.Filled.Close,
                    tint = AppTheme.TextMuted,
                    onClick = onClear
                )
            }
        }
    }
}

@Composable
private fun SynPickerRow(
    label: String,
    chart: VedicChart?,
    accent: Color,
    language: Language,
    onClick: () -> Unit
) {
    val name = chart?.birthData?.name?.takeIf { it.isNotBlank() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius))
            .clickable(onClick = onClick)
            .padding(vertical = ScreenSpacing.TightGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (chart == null) {
            KitIconBadge(icon = Icons.Outlined.Add, color = AppTheme.TextMuted)
        } else {
            KitIconBadge(icon = Icons.Outlined.Person, color = accent)
        }

        Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S12,
                lineHeight = NeoVedicFontSizes.S18,
                letterSpacing = 1.2.sp,
                color = AppTheme.TextMuted
            )
            Text(
                text = name ?: stringResource(StringKeyMatch.MATCH_TAP_TO_SELECT),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S20,
                lineHeight = NeoVedicFontSizes.S26,
                color = if (name == null) AppTheme.TextMuted else AppTheme.TextPrimary
            )
            if (chart != null) {
                Text(
                    text = ZodiacSign.fromLongitude(chart.ascendant).getLocalizedName(language) +
                        "  ·  " + chart.birthData.dateTime.formatLocalized(DateFormat.FULL),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S20,
                    color = AppTheme.TextSecondary
                )
            }
        }

        if (chart != null) {
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Text(
                text = stringResource(StringKeyUIExtra.SYN_CHANGE),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S20,
                color = accent
            )
        }
    }
}

/**
 * A labelled action. The two icon-only `IconButton`s this replaces were 36dp
 * — under the 48dp minimum touch target — and carried their meaning only in
 * a content description no sighted user ever hears.
 */
@Composable
private fun SynTextAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(NeoVedicTokens.ChipCornerRadius))
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = NeoVedicTokens.PillHorizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S20,
            color = tint
        )
    }
}

// ---------------------------------------------------------------------------
// Shared vocabulary
// ---------------------------------------------------------------------------

@Composable
private fun synScoreColor(score: Double): Color = when {
    // The original had two branches returning the same green, so 60 and 85
    // were indistinguishable. Four bands, four colours.
    score >= 80 -> AppTheme.SuccessColor
    score >= 60 -> AppTheme.AccentTeal
    score >= 40 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

@Composable
private fun synNatureColor(nature: AspectNature): Color = when (nature) {
    AspectNature.HARMONIOUS -> AppTheme.SuccessColor
    AspectNature.CHALLENGING -> AppTheme.WarningColor
    AspectNature.MAJOR -> AppTheme.AccentPrimary
    AspectNature.MINOR -> AppTheme.TextSecondary
}

@Composable
private fun synNatureLabel(nature: AspectNature): String = when (nature) {
    AspectNature.HARMONIOUS -> stringResource(StringKeyDosha.SYNASTRY_HARMONIOUS)
    AspectNature.CHALLENGING -> stringResource(StringKeyDosha.SYNASTRY_CHALLENGING)
    AspectNature.MAJOR -> stringResource(StringKeyDosha.SYNASTRY_STRONG)
    AspectNature.MINOR -> stringResource(StringKeyDosha.SYNASTRY_WEAK)
}

/**
 * Caption and number on one line, bar underneath.
 *
 * This single shape absorbs the 140dp ring, the three truncated mini chips,
 * the category rows whose label sat directly on top of its own progress bar
 * with no gap, and the practical metric rows.
 */
@Composable
private fun SynMeterRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextMuted,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))
            Text(
                text = value,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S16,
                lineHeight = NeoVedicFontSizes.S22,
                color = color,
                textAlign = TextAlign.End
            )
        }
        KitMeter(fraction = fraction.coerceIn(0f, 1f), color = color)
    }
}

@Composable
private fun SynErrorCard(error: String, onRetry: () -> Unit) {
    KitCard(border = AppTheme.ErrorColor) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.SYNASTRY_CALC_FAILED),
            badge = { KitIconBadge(icon = Icons.Outlined.Warning, color = AppTheme.ErrorColor) }
        )
        KitBody(text = error)
        SynTextAction(
            label = stringResource(StringKey.BTN_RETRY),
            icon = Icons.Filled.Refresh,
            tint = AppTheme.AccentPrimary,
            onClick = onRetry
        )
    }
}

@Composable
private fun SynastryInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            // The old title was clamped to one line with an ellipsis, on a
            // dialog whose entire width was free.
            Text(
                text = stringResource(StringKeyDosha.SYNASTRY_INFO_TITLE),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Text(
                text = stringResource(StringKeyDosha.SYNASTRY_INFO_DESC),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKey.BTN_CLOSE),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.AccentPrimary
                )
            }
        },
        containerColor = AppTheme.CardBackground
    )
}

// ---------------------------------------------------------------------------
// Overview
// ---------------------------------------------------------------------------

private fun LazyListScope.synOverviewTab(
    result: SynastryAnalysisResult,
    chart1: VedicChart?,
    chart2: VedicChart?,
    language: Language
) {
    item(key = "ov-label") {
        SectionLabel(title = stringResource(StringKeyDosha.SYNASTRY_OVERALL_SCORE))
    }

    item(key = "ov-scores") {
        KitCard {
            SynMeterRow(
                label = stringResource(StringKeyDosha.SYNASTRY_OVERALL_SCORE),
                value = stringResource(
                    StringKeyUIExtra.SYN_PERCENT,
                    result.overallCompatibility.localized(0)
                ),
                fraction = (result.overallCompatibility / 100.0).toFloat(),
                color = synScoreColor(result.overallCompatibility)
            )
            KitInnerDivider()
            SynMeterRow(
                label = stringResource(StringKeyUIExtra.SYN_ASTRO_SCORE),
                value = stringResource(
                    StringKeyUIExtra.SYN_PERCENT,
                    result.astroCompatibility.localized(0)
                ),
                fraction = (result.astroCompatibility / 100.0).toFloat(),
                color = synScoreColor(result.astroCompatibility)
            )
            SynMeterRow(
                label = stringResource(StringKeyUIExtra.SYN_DAILY_LIFE),
                value = stringResource(
                    StringKeyUIExtra.SYN_PERCENT,
                    result.practicalCompatibility.overallScore.localized(0)
                ),
                fraction = (result.practicalCompatibility.overallScore / 100.0).toFloat(),
                color = synScoreColor(result.practicalCompatibility.overallScore)
            )
            SynMeterRow(
                label = stringResource(StringKeyUIExtra.SYN_VEDIC_CORE),
                value = stringResource(
                    StringKeyUIExtra.SYN_PERCENT,
                    result.structuralVedicScore.localized(0)
                ),
                fraction = (result.structuralVedicScore / 100.0).toFloat(),
                color = synScoreColor(result.structuralVedicScore)
            )
            // relationshipReadiness was computed by the calculator and had no
            // reader anywhere in the app.
            SynMeterRow(
                label = stringResource(StringKeyUIExtra.SYN_READINESS),
                value = stringResource(
                    StringKeyUIExtra.SYN_PERCENT,
                    result.relationshipReadiness.localized(0)
                ),
                fraction = (result.relationshipReadiness / 100.0).toFloat(),
                color = synScoreColor(result.relationshipReadiness)
            )
        }
    }

    if (chart1 != null && chart2 != null) {
        item(key = "ov-profiles-label") {
            SectionLabel(title = stringResource(StringKeyUIExtra.SYN_PROFILES))
        }
        item(key = "ov-profiles") {
            KitCard {
                KitDataRow(
                    label = chart1.birthData.name,
                    value = ZodiacSign.fromLongitude(chart1.ascendant).getLocalizedName(language)
                )
                KitDataRow(
                    label = chart2.birthData.name,
                    value = ZodiacSign.fromLongitude(chart2.ascendant).getLocalizedName(language)
                )
            }
        }
    }

    item(key = "ov-aspects-label") {
        SectionLabel(title = stringResource(StringKeyDosha.SYNASTRY_KEY_ASPECTS))
    }

    item(key = "ov-aspect-counts") {
        KitCard {
            KitDataRow(
                label = stringResource(StringKeyDosha.SYNASTRY_MUTUAL_ASPECTS),
                value = result.aspects.size.localized()
            )
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyDosha.SYNASTRY_HARMONIOUS),
                value = result.harmoniousAspects.size.localized(),
                valueColor = AppTheme.SuccessColor
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SYNASTRY_CHALLENGING),
                value = result.challengingAspects.size.localized(),
                valueColor = AppTheme.WarningColor
            )
            KitInnerDivider()
            // The three specialised aspect sets the calculator singles out
            // were never shown; they are the most-asked-about part of a
            // synastry reading.
            KitDataRow(
                label = stringResource(StringKeyDosha.SYNASTRY_SUN_MOON),
                value = result.sunMoonAspects.size.localized()
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SYNASTRY_VENUS_MARS),
                value = result.venusMarsAspects.size.localized()
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SYNASTRY_ASCENDANT),
                value = result.ascendantConnections.size.localized()
            )
        }
    }

    if (result.compatibilityCategories.isNotEmpty()) {
        item(key = "ov-cat-label") {
            SectionLabel(
                title = stringResource(StringKeyUIExtra.SYN_CATEGORIES),
                count = result.compatibilityCategories.size
            )
        }
        item(key = "ov-cats") {
            KitCard {
                result.compatibilityCategories.forEach { category ->
                    SynMeterRow(
                        label = category.name,
                        value = stringResource(
                            StringKeyUIExtra.SYN_SCORE_OF,
                            category.score.localized(1),
                            category.maxScore.localized(0)
                        ),
                        fraction = (category.score / category.maxScore).toFloat(),
                        color = synScoreColor(category.score * 10.0)
                    )
                }
            }
        }
    }

    if (result.keyFindings.isNotEmpty()) {
        item(key = "ov-find-label") {
            SectionLabel(title = stringResource(StringKeyUIExtra.SYN_KEY_FINDINGS))
        }
        item(key = "ov-findings") {
            KitCard {
                result.keyFindings.forEach { finding ->
                    KitBullet(text = finding, icon = Icons.Outlined.Star)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Inter-chart aspects
// ---------------------------------------------------------------------------

private fun LazyListScope.synAspectsTab(
    result: SynastryAnalysisResult,
    language: Language
) {
    if (result.aspects.isEmpty()) {
        item(key = "as-empty") {
            KitCard {
                KitNote(
                    text = stringResource(StringKeyDosha.SYNASTRY_NO_ASPECTS),
                    icon = Icons.Outlined.Info
                )
            }
        }
        return
    }

    item(key = "as-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.SYNASTRY_MUTUAL_ASPECTS),
            count = result.aspects.size
        )
    }

    // `.take(20)` used to cut the list here.
    items(
        count = result.aspects.size,
        key = { index ->
            val a = result.aspects[index]
            "as-" + a.planet1.name + "-" + a.planet2.name + "-" + a.aspectType.name + "-" + index
        }
    ) { index ->
        SynAspectCard(aspect = result.aspects[index], language = language)
    }
}

@Composable
private fun SynAspectCard(aspect: SynastryAspect, language: Language) {
    var expanded by rememberSaveable(
        aspect.planet1.name + aspect.planet2.name + aspect.aspectType.name
    ) { mutableStateOf(false) }

    val tone = synNatureColor(aspect.aspectType.nature)

    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            // "Sun B Moon" is what the old title produced: `aspectType.symbol`
            // is a bare initial, not a glyph. The two planets are joined by a
            // middle dot and the aspect is named underneath instead.
            title = aspect.planet1.getLocalizedName(language) + "  ·  " +
                aspect.planet2.getLocalizedName(language),
            meta = aspect.aspectType.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.Balance, color = tone) },
            status = {
                StatusLine(label = synNatureLabel(aspect.aspectType.nature), color = tone)
            }
        )

        KitInnerDivider()

        KitDataRow(
            label = stringResource(StringKeyUIExtra.SYN_ORB),
            value = aspect.orb.localized(1) + "°"
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.SYN_DIRECTION),
            value = if (aspect.isApplying) {
                stringResource(StringKeyDosha.SYNASTRY_APPLYING)
            } else {
                stringResource(StringKeyDosha.SYNASTRY_SEPARATING)
            }
        )

        SynMeterRow(
            label = stringResource(StringKeyUIExtra.SYN_STRENGTH),
            value = aspect.strength.localized(2),
            fraction = aspect.strength.toFloat(),
            color = tone
        )

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitDataRow(
                label = aspect.planet1.getLocalizedName(language),
                value = stringResource(
                    if (aspect.planet1Chart == 1) StringKeyDosha.SYNASTRY_CHART_1
                    else StringKeyDosha.SYNASTRY_CHART_2
                )
            )
            KitDataRow(
                label = aspect.planet2.getLocalizedName(language),
                value = stringResource(
                    if (aspect.planet2Chart == 1) StringKeyDosha.SYNASTRY_CHART_1
                    else StringKeyDosha.SYNASTRY_CHART_2
                )
            )
            if (aspect.interpretation.isNotBlank()) {
                KitInnerDivider()
                // The calculator writes a full localised sentence for every
                // aspect; the card never showed it.
                KitBody(text = aspect.interpretation)
            }
        }

        SynExpandHint(expanded = expanded)
    }
}

@Composable
private fun SynExpandHint(expanded: Boolean) {
    // Hoisted with an explicit type: a bare `if` over two different key enums
    // infers an intersection type that does not always resolve the overload.
    val key: StringKeyInterface =
        if (expanded) StringKey.BTN_CLOSE else StringKeyUIExtra.SYN_INTERPRETATION
    Text(
        text = stringResource(key),
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = NeoVedicFontSizes.S12,
        lineHeight = NeoVedicFontSizes.S18,
        letterSpacing = 1.2.sp,
        color = AppTheme.TextMuted
    )
}

// ---------------------------------------------------------------------------
// House overlays
// ---------------------------------------------------------------------------

private fun LazyListScope.synHousesTab(
    result: SynastryAnalysisResult,
    chart1: VedicChart?,
    chart2: VedicChart?,
    language: Language
) {
    synOverlaySection(
        keyPrefix = "ov1",
        sourceName = chart1?.birthData?.name,
        hostName = chart2?.birthData?.name,
        overlays = result.houseOverlays1In2,
        // The accent is resolved inside `item { }`: AppTheme colours are
        // composable reads and a LazyListScope extension body is not.
        primaryAccent = true,
        language = language
    )
    synOverlaySection(
        keyPrefix = "ov2",
        sourceName = chart2?.birthData?.name,
        hostName = chart1?.birthData?.name,
        overlays = result.houseOverlays2In1,
        primaryAccent = false,
        language = language
    )
}

private fun LazyListScope.synOverlaySection(
    keyPrefix: String,
    sourceName: String?,
    hostName: String?,
    overlays: List<HouseOverlay>,
    primaryAccent: Boolean,
    language: Language
) {
    item(key = keyPrefix + "-label") {
        val accent = if (primaryAccent) AppTheme.AccentPrimary else AppTheme.AccentTeal
        // The heading used to be assembled in English by hand:
        // "${a}'s planets in ${b}'s houses".
        SectionLabel(
            title = if (sourceName != null && hostName != null) {
                stringResource(StringKeyUIExtra.SYN_OVERLAY_HEADING, sourceName, hostName)
            } else {
                stringResource(StringKeyDosha.SYNASTRY_HOUSE_INFLUENCE)
            },
            count = overlays.size,
            accent = accent
        )
    }

    if (overlays.isEmpty()) {
        item(key = keyPrefix + "-empty") {
            KitCard {
                KitNote(
                    text = stringResource(StringKeyUIExtra.SYN_NO_OVERLAYS),
                    icon = Icons.Outlined.Home
                )
            }
        }
        return
    }

    items(
        count = overlays.size,
        key = { index -> keyPrefix + "-" + overlays[index].planet.name + "-" + index }
    ) { index ->
        SynOverlayCard(
            overlay = overlays[index],
            accent = if (primaryAccent) AppTheme.AccentPrimary else AppTheme.AccentTeal,
            language = language
        )
    }
}

@Composable
private fun SynOverlayCard(
    overlay: HouseOverlay,
    accent: Color,
    language: Language
) {
    KitCard {
        KitCardHeader(
            // `overlay.planet.displayName` printed the English enum label
            // regardless of the interface language.
            title = overlay.planet.getLocalizedName(language),
            meta = stringResource(StringKeyUIExtra.SYN_HOUSE_NUMBER, overlay.houseNumber.localized()),
            badge = { KitBadge(text = overlay.houseNumber.localized(), color = accent) }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyUIExtra.SYN_LIFE_AREA),
            value = overlay.lifeArea
        )
        if (overlay.interpretation.isNotBlank()) {
            // Another full localised sentence the calculator wrote and the
            // card threw away.
            KitBody(text = overlay.interpretation)
        }
    }
}

// ---------------------------------------------------------------------------
// Compatibility
// ---------------------------------------------------------------------------

private fun LazyListScope.synCompatibilityTab(
    result: SynastryAnalysisResult,
    language: Language
) {
    item(key = "cp-practical-label") {
        SectionLabel(title = stringResource(StringKeyUIExtra.SYN_PRACTICAL))
    }

    item(key = "cp-practical") {
        val practical = result.practicalCompatibility
        KitCard {
            SynTenPointRow(
                label = stringResource(StringKeyDosha.SYNASTRY_COMMUNICATION),
                score = practical.communicationScore
            )
            SynTenPointRow(
                label = stringResource(StringKeyUIExtra.SYN_FINANCIAL),
                score = practical.financialAlignmentScore
            )
            SynTenPointRow(
                label = stringResource(StringKeyUIExtra.SYN_FAMILY_VALUES),
                score = practical.familyValuesScore
            )
            SynTenPointRow(
                label = stringResource(StringKeyUIExtra.SYN_CONFLICT_STYLE),
                score = practical.conflictStyleScore
            )
        }
    }

    if (result.compatibilityCategories.isEmpty()) return

    item(key = "cp-cat-label") {
        SectionLabel(
            title = stringResource(StringKeyUIExtra.SYN_CATEGORIES),
            count = result.compatibilityCategories.size
        )
    }

    items(
        count = result.compatibilityCategories.size,
        key = { index -> "cp-" + index }
    ) { index ->
        SynCategoryCard(category = result.compatibilityCategories[index])
    }
}

@Composable
private fun SynTenPointRow(label: String, score: Double) {
    SynMeterRow(
        label = label,
        // `String.format("%.1f/10", score)` gave Western digits in the
        // Nepali build and read as a fraction rather than a score.
        value = stringResource(
            StringKeyUIExtra.SYN_SCORE_OF,
            score.localized(1),
            (10).localized()
        ),
        fraction = (score / 10.0).toFloat(),
        color = synScoreColor(score * 10.0)
    )
}

@Composable
private fun SynCategoryCard(category: CompatibilityCategory) {
    val tone = synScoreColor(category.score * 10.0)
    KitCard {
        KitCardHeader(
            title = category.name,
            badge = { KitIconBadge(icon = category.icon, color = tone) },
            status = {
                StatusLine(
                    label = stringResource(
                        StringKeyUIExtra.SYN_SCORE_OF,
                        category.score.localized(1),
                        category.maxScore.localized(0)
                    ),
                    color = tone
                )
            }
        )
        KitMeter(
            fraction = (category.score / category.maxScore).toFloat().coerceIn(0f, 1f),
            color = tone
        )
        if (category.description.isNotBlank()) {
            KitBody(text = category.description)
        }
    }
}

// ---------------------------------------------------------------------------
// Chart picker sheet
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SynChartSheet(
    title: String,
    accentColor: Color,
    charts: List<SavedChart>,
    selectedId: Long?,
    excludeId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val available = remember(charts, excludeId) { charts.filter { it.id != excludeId } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppTheme.CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenSpacing.ScreenHorizontal)
                .padding(bottom = ScreenSpacing.ScreenBottom)
        ) {
            Text(
                text = title,
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S24,
                lineHeight = NeoVedicFontSizes.S30,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
            Text(
                text = stringResource(StringKeyDosha.SYNASTRY_AVAILABLE_CHARTS, available.size),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextMuted
            )
            Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))

            if (available.isEmpty()) {
                KitNote(
                    text = stringResource(StringKeyMatch.MATCH_NO_CHARTS_AVAILABLE),
                    icon = Icons.Outlined.Info
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
                ) {
                    items(count = available.size, key = { available[it].id }) { index ->
                        val chart = available[index]
                        SynSheetRow(
                            chart = chart,
                            selected = chart.id == selectedId,
                            accentColor = accentColor,
                            onClick = { onSelect(chart.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SynSheetRow(
    chart: SavedChart,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius))
            .background(if (selected) accentColor.copy(alpha = 0.10f) else Color.Transparent)
            .border(
                width = NeoVedicTokens.HairlineWidth,
                color = if (selected) accentColor else AppTheme.BorderColor,
                shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
            )
            .clickable(onClick = onClick)
            .padding(ScreenSpacing.RowGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KitIconBadge(
            icon = Icons.Outlined.Person,
            color = if (selected) accentColor else AppTheme.TextMuted
        )
        Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Text(
                text = chart.name,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S16,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextPrimary
            )
            Text(
                // The sheet showed only the place, so two charts for the same
                // city were indistinguishable.
                text = chart.dateTime.formatLocalized(DateFormat.FULL) + "  ·  " + chart.location,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextSecondary
            )
        }
        if (selected) {
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
