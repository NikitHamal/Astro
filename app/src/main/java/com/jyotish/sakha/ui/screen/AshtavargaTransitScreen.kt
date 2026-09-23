package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyAshtavarga
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyNative
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.AshtavargaTransitResult
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.CurrentTransitInfo
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.EventProbability
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.FavorableSign
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.LifeArea
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.TransitQuality
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.TransitStrength
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.UnfavorableSign
import com.jyotish.sakha.ephemeris.AshtavargaTransitCalculator.UpcomingTransit
import com.jyotish.sakha.ui.components.common.ChipFlowRow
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
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.viewmodel.AshtavargaTransitViewModel
import com.jyotish.sakha.ui.viewmodel.AshtavargaTransitViewModel.AshtavargaTransitUiState
import com.jyotish.sakha.ui.viewmodel.AshtavargaTransitViewModel.PlanetTransitDetails
import com.jyotish.sakha.ui.viewmodel.AshtavargaTransitViewModel.TransitSortCriteria
import com.jyotish.sakha.ui.viewmodel.AshtavargaTransitViewModel.TransitSummary
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Ashtavarga transit predictions.
 *
 * Redesigned by hand. The screen this replaces had five tabs, and the fifth
 * one — "Chart Analysis" — simply called the Overview tab again with
 * `summary = null`, so a user who tapped it got the first tab back with one
 * of its cards missing. Meanwhile the calculator's `favorableSigns`,
 * `unfavorableSigns` and the view model's `getMostAffectedLifeAreas()` were
 * computed on every run and never rendered anywhere. That tab is now the
 * Signs tab and shows exactly those.
 *
 * The layout problems it carried were the usual family:
 *
 *  * a 120dp ring with the score typeset inside it, so a three-digit score in
 *    Devanagari collided with the stroke;
 *  * `maxLines = 1, softWrap = false` on five separate verdict chips, which
 *    is what turns "Below Average" into a clipped word;
 *  * three statistics under `SpaceEvenly`, a `horizontalScroll` row of life
 *    area chips and a `LazyRow` of planet pills nested inside a `LazyColumn`;
 *  * `planet.getLocalizedName(language).take(2)` for the avatar disc, which
 *    splits a Devanagari consonant from its vowel sign;
 *  * "Aries → Taurus" built with U+2192, a glyph no bundled font covers.
 *
 * Numbers now go through `localized()` so the Nepali build shows Devanagari
 * numerals, and dates go through `formatLocalized`, which also means they
 * follow the Bikram Sambat setting. The old code asked Java for a
 * `Locale("ne")` date pattern, which has no CLDR data behind it and silently
 * returned English.
 *
 * `TransitQuality.VERY_GOOD` and `BELOW_AVERAGE` also had no branch in the
 * colour map and fell through to muted grey — a "Very Good" transit was
 * painted as though it were unrated.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AshtavargaTransitScreen(
    chart: VedicChart?,
    onNavigateBack: () -> Unit,
    viewModel: AshtavargaTransitViewModel = hiltViewModel()
) {
    val language = LocalLanguage.current
    val uiState by viewModel.uiState.collectAsState()
    val transitSummary by viewModel.transitSummary.collectAsState()
    val planetDetails by viewModel.planetDetails.collectAsState()

    LaunchedEffect(chart, language) {
        viewModel.calculateTransits(chart, language)
    }

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyAnalysis.ASHTAVARGA_TRANSIT_TITLE),
                subtitle = chart?.birthData?.name,
                onBack = onNavigateBack,
                actionIcon = Icons.Default.Refresh,
                onAction = { viewModel.refresh(chart, language) }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val state = uiState) {
                is AshtavargaTransitUiState.Initial,
                is AshtavargaTransitUiState.Loading -> {
                    CalculatingState(label = stringResource(StringKeyAnalysis.ASHTAVARGA_TRANSIT_DESC))
                }

                is AshtavargaTransitUiState.NoChart -> {
                    AvtNotice(
                        icon = Icons.Outlined.Public,
                        title = stringResource(StringKeyAnalysis.ASHTAVARGA_TRANSIT_TITLE),
                        message = stringResource(StringKey.NO_PROFILE_MESSAGE)
                    )
                }

                is AshtavargaTransitUiState.Error -> {
                    // The old error state accepted an `onRetry` lambda and then
                    // never drew a control that called it.
                    AvtNotice(
                        icon = Icons.Outlined.Warning,
                        title = stringResource(StringKeyUIExtra.AVT_ERROR_TITLE),
                        message = if (language == Language.NEPALI) state.messageNe else state.message,
                        onRetry = { viewModel.refresh(chart, language) }
                    )
                }

                is AshtavargaTransitUiState.Success -> {
                    AvtContent(
                        result = state.result,
                        summary = transitSummary,
                        planetDetails = planetDetails,
                        viewModel = viewModel,
                        language = language
                    )
                }
            }
        }
    }
}

/**
 * The full-screen notice used for "no chart" and for a failed calculation.
 *
 * `NeoVedicEmptyState` was used for both, which is why the failure case had
 * nowhere to put a retry button.
 */
@Composable
private fun AvtNotice(
    icon: ImageVector,
    title: String,
    message: String,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppTheme.TextMuted,
            modifier = Modifier.size(52.dp)
        )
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
            text = message,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.Center
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = AppTheme.AccentPrimary),
                modifier = Modifier.heightIn(min = 52.dp)
            ) {
                Text(
                    text = stringResource(StringKey.BTN_RETRY),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.ButtonText
                )
            }
        }
    }
}

@Composable
private fun AvtContent(
    result: AshtavargaTransitResult,
    summary: TransitSummary?,
    planetDetails: Map<Planet, PlanetTransitDetails>,
    viewModel: AshtavargaTransitViewModel,
    language: Language
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var sortName by rememberSaveable { mutableStateOf(TransitSortCriteria.BY_QUALITY_DESC.name) }
    var significantOnly by rememberSaveable { mutableStateOf(false) }
    var selectedPlanetName by rememberSaveable { mutableStateOf<String?>(null) }

    val sortCriteria = remember(sortName) {
        runCatching { TransitSortCriteria.valueOf(sortName) }
            .getOrDefault(TransitSortCriteria.BY_QUALITY_DESC)
    }
    // The old code called this straight from the composition body, so every
    // recomposition re-sorted the whole list.
    val sortedTransits = remember(result, sortCriteria) {
        viewModel.getCurrentTransitsSorted(sortCriteria)
    }
    val affectedAreas = remember(result) { viewModel.getMostAffectedLifeAreas() }
    val upcoming = remember(result, significantOnly) {
        if (significantOnly) result.upcomingTransits.filter { it.isSignificant } else result.upcomingTransits
    }

    val tabs = listOf(
        TabItem(title = stringResource(StringKeyNative.LABEL_OVERVIEW)),
        TabItem(title = stringResource(StringKeyAnalysis.VARSHAPHALA_CURRENT)),
        TabItem(title = stringResource(StringKeyAnalysis.UI_UPCOMING_TRANSITS)),
        TabItem(title = stringResource(StringKeyAnalysis.ANALYSIS_TAB_PLANETS)),
        TabItem(title = stringResource(StringKeyUIExtra.AVT_TAB_SIGNS))
    )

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
            0 -> avtOverviewTab(result, summary, language)
            1 -> avtCurrentTab(
                transits = sortedTransits,
                sortCriteria = sortCriteria,
                onSort = { sortName = it.name },
                language = language
            )
            2 -> avtUpcomingTab(
                transits = upcoming,
                asOf = result.analysisDate.toLocalDate(),
                significantOnly = significantOnly,
                onToggleSignificant = { significantOnly = !significantOnly },
                language = language
            )
            3 -> avtPlanetsTab(
                details = planetDetails,
                selectedPlanetName = selectedPlanetName,
                onSelectPlanet = { planet ->
                    selectedPlanetName = if (selectedPlanetName == planet.name) null else planet.name
                },
                language = language
            )
            else -> avtSignsTab(result, affectedAreas, language)
        }

        item(key = "reference") {
            KitNote(
                text = stringResource(StringKeyUIExtra.AVT_REFERENCE),
                icon = Icons.Outlined.Shield
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Shared vocabulary
// ---------------------------------------------------------------------------

/**
 * Quality is the screen's primary signal, so it needs a colour for every one
 * of the seven grades. The version this replaces had branches for five of
 * them; `VERY_GOOD` and `BELOW_AVERAGE` fell through to the muted grey that
 * elsewhere means "no data", so the second-best transit on the chart was
 * painted as though it had not been rated.
 */
@Composable
private fun qualityColor(quality: TransitQuality): Color = when (quality) {
    TransitQuality.EXCELLENT -> AppTheme.SuccessColor
    TransitQuality.VERY_GOOD -> AppTheme.SuccessColor
    TransitQuality.GOOD -> AppTheme.AccentTeal
    TransitQuality.AVERAGE -> AppTheme.TextSecondary
    TransitQuality.BELOW_AVERAGE -> AppTheme.WarningColor
    TransitQuality.CHALLENGING -> AppTheme.WarningColor
    TransitQuality.DIFFICULT -> AppTheme.ErrorColor
}

@Composable
private fun strengthColor(strength: TransitStrength): Color = when (strength) {
    TransitStrength.VERY_STRONG -> AppTheme.SuccessColor
    TransitStrength.STRONG -> AppTheme.AccentTeal
    TransitStrength.MODERATE -> AppTheme.TextSecondary
    TransitStrength.WEAK -> AppTheme.WarningColor
    TransitStrength.VERY_WEAK -> AppTheme.ErrorColor
}

private fun TransitQuality.label(language: Language): String =
    if (language == Language.NEPALI) displayNameNe else displayName

private fun TransitStrength.label(language: Language): String =
    if (language == Language.NEPALI) displayNameNe else displayName

private fun EventProbability.label(language: Language): String =
    if (language == Language.NEPALI) displayNameNe else displayName

private fun LifeArea.label(language: Language): String =
    if (language == Language.NEPALI) displayNameNe else displayName

/**
 * A labelled measurement: caption and number share one line and each takes
 * only the width it needs, and the bar sits underneath at full width.
 *
 * This is what replaces the 120dp ring with `32.sp` typeset through its
 * middle. A ring cannot grow when the number inside it does, which is why the
 * Nepali build — where every digit is wider — had the score touching the
 * stroke on both sides.
 */
@Composable
private fun AvtMeterRow(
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
        KitMeter(fraction = fraction, color = color)
    }
}

/**
 * A planet's identity, as a badge plus its full name. The screen before this
 * drew a disc containing `planet.getLocalizedName(language).take(2)`, which
 * in Nepali cuts "मंगल" after "मं" — a consonant separated from the vowel
 * sign that belongs to it, which Android renders with a dotted circle. The
 * localised three-letter abbreviation is a real string in the resource table,
 * so it is safe to slice nothing at all.
 */
@Composable
private fun AvtPlanetHeading(
    planet: Planet,
    meta: String?,
    language: Language,
    status: (@Composable () -> Unit)? = null
) {
    KitCardHeader(
        title = planet.getLocalizedName(language),
        meta = meta,
        badge = { KitBadge(text = planet.localizedAbbr(), color = AppTheme.getPlanetColor(planet)) },
        status = status
    )
}

/**
 * "Aries to Taurus" as two labelled rows rather than "Aries → Taurus" on one.
 *
 * U+2192 is not in Poppins, Cinzel or Space Grotesk, so Android substituted
 * it per-glyph from whatever fallback it had; on many devices the arrow came
 * out at a different weight and baseline from the sign names beside it, and
 * on some it came out as a box.
 */
@Composable
private fun AvtSignChange(
    fromSign: ZodiacSign,
    toSign: ZodiacSign,
    language: Language
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitDataRow(
            label = stringResource(StringKeyUIExtra.AVT_FROM_LABEL),
            value = fromSign.getLocalizedName(language),
            valueColor = AppTheme.TextSecondary
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.AVT_TO_LABEL),
            value = toSign.getLocalizedName(language)
        )
    }
}

// ---------------------------------------------------------------------------
// Overview
// ---------------------------------------------------------------------------

private fun LazyListScope.avtOverviewTab(
    result: AshtavargaTransitResult,
    summary: TransitSummary?,
    language: Language
) {
    item(key = "ov-label-score") {
        SectionLabel(title = stringResource(StringKeyAnalysis.ASHTAVARGA_TRANSIT_SCORE))
    }

    item(key = "ov-score") {
        val score = result.overallTransitScore
        val quality = result.overallTransitQuality
        KitCard {
            KitCardHeader(
                title = quality.label(language),
                meta = stringResource(
                    StringKeyUIExtra.AVT_AS_OF,
                    result.analysisDate.formatLocalized(DateFormat.FULL)
                ),
                badge = { KitIconBadge(icon = Icons.Outlined.Insights, color = qualityColor(quality)) }
            )
            KitInnerDivider()
            AvtMeterRow(
                label = stringResource(StringKeyAnalysis.ASHTAVARGA_TRANSIT_SCORE),
                value = stringResource(StringKeyUIExtra.AVT_SCORE_OUT_OF, score.localized(0)),
                fraction = (score / 100.0).toFloat().coerceIn(0f, 1f),
                color = qualityColor(quality)
            )
        }
    }

    if (summary != null) {
        item(key = "ov-label-summary") {
            SectionLabel(title = stringResource(StringKeyAnalysis.ASHTAVARGA_TRANSIT_SUMMARY))
        }

        item(key = "ov-counts") {
            // Three numbers under SpaceEvenly with `maxLines = 1` captions is
            // where "Challenging" used to lose its tail. Stacked rows let each
            // caption take the width the language needs.
            KitCard {
                KitDataRow(
                    label = stringResource(StringKeyUIExtra.AVT_TRANSITS_TRACKED),
                    value = summary.totalCurrentTransits.localized()
                )
                KitInnerDivider()
                KitDataRow(
                    label = stringResource(StringKeyAnalysis.TRANSIT_FAVORABLE),
                    value = summary.favorableCount.localized(),
                    valueColor = AppTheme.SuccessColor
                )
                KitDataRow(
                    label = stringResource(StringKeyMatch.MATCH_AVERAGE),
                    value = summary.averageCount.localized()
                )
                KitDataRow(
                    label = stringResource(StringKeyAnalysis.TRANSIT_CHALLENGING),
                    value = summary.challengingCount.localized(),
                    valueColor = AppTheme.WarningColor
                )
                KitInnerDivider()
                KitDataRow(
                    label = stringResource(StringKeyUIExtra.AVT_SIGNIFICANT_AHEAD),
                    value = summary.upcomingSignificantCount.localized()
                )
            }
        }

        // `strongestTransit` and `weakestTransit` were computed by the view
        // model on every run and never shown anywhere.
        val strongest = summary.strongestTransit
        if (strongest != null) {
            item(key = "ov-strongest") {
                AvtHighlightCard(
                    caption = stringResource(StringKeyUIExtra.AVT_STRONGEST),
                    transit = strongest,
                    icon = Icons.Outlined.TrendingUp,
                    language = language
                )
            }
        }
        val weakest = summary.weakestTransit
        if (weakest != null && weakest.planet != strongest?.planet) {
            item(key = "ov-weakest") {
                AvtHighlightCard(
                    caption = stringResource(StringKeyUIExtra.AVT_WEAKEST),
                    transit = weakest,
                    icon = Icons.Outlined.TrendingDown,
                    language = language
                )
            }
        }

        val next = summary.nextSignificantTransit
        if (next != null) {
            item(key = "ov-next-label") {
                SectionLabel(title = stringResource(StringKeyAnalysis.ASHTAVARGA_TRANSIT_NEXT))
            }
            item(key = "ov-next") {
                KitCard {
                    AvtPlanetHeading(
                        planet = next.planet,
                        meta = next.transitDate.formatLocalized(DateFormat.FULL),
                        language = language,
                        status = {
                            StatusLine(
                                label = next.quality.label(language),
                                color = qualityColor(next.quality)
                            )
                        }
                    )
                    KitInnerDivider()
                    AvtSignChange(next.fromSign, next.toSign, language)
                }
            }
        }

        if (summary.dominantLifeAreas.isNotEmpty()) {
            item(key = "ov-areas-label") {
                SectionLabel(title = stringResource(StringKeyAnalysis.UI_AFFECTED_AREAS))
            }
            item(key = "ov-areas") {
                KitCard {
                    // Previously a `Row(horizontalScroll(...))`, so the fourth
                    // and later areas were off the right edge with nothing to
                    // suggest they were there.
                    ChipFlowRow {
                        summary.dominantLifeAreas.forEach { area ->
                            AvtChip(text = area.label(language))
                        }
                    }
                }
            }
        }
    }

    val interpretation = if (language == Language.NEPALI) result.interpretationNe else result.interpretation
    if (interpretation.isNotBlank()) {
        item(key = "ov-interp-label") {
            SectionLabel(title = stringResource(StringKeyUIExtra.AVT_INTERPRETATION))
        }
        item(key = "ov-interp") {
            KitCard { KitBody(text = interpretation) }
        }
    }

    val recommendations = if (language == Language.NEPALI) result.recommendationsNe else result.recommendations
    if (recommendations.isNotEmpty()) {
        item(key = "ov-rec-label") {
            SectionLabel(title = stringResource(StringKeyUIExtra.AVT_RECOMMENDATIONS))
        }
        item(key = "ov-rec") {
            KitCard {
                recommendations.forEach { line ->
                    KitBullet(text = line, icon = Icons.Outlined.AutoAwesome)
                }
            }
        }
    }
}

@Composable
private fun AvtHighlightCard(
    caption: String,
    transit: CurrentTransitInfo,
    icon: ImageVector,
    language: Language
) {
    KitCard {
        KitCardHeader(
            title = transit.planet.getLocalizedName(language),
            meta = caption,
            badge = { KitIconBadge(icon = icon, color = qualityColor(transit.quality)) },
            status = {
                StatusLine(
                    label = transit.quality.label(language),
                    color = qualityColor(transit.quality)
                )
            }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyUIExtra.AVT_CURRENT_SIGN),
            value = transit.currentSign.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyAshtavarga.BAV_LABEL),
            value = transit.bavScore.localized()
        )
    }
}

/**
 * A chip that wraps. Every verdict chip on the old screen carried
 * `maxLines = 1, softWrap = false`, which is precisely how "Below Average"
 * ends up clipped mid-word on a narrow phone. Here the label is allowed to
 * take a second line and the chip grows to hold it.
 */
@Composable
private fun AvtChip(
    text: String,
    color: Color = AppTheme.TextSecondary
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(NeoVedicTokens.ChipCornerRadius))
            .background(AppTheme.ChipBackground)
            .border(
                width = NeoVedicTokens.HairlineWidth,
                color = AppTheme.BorderColor,
                shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
            )
            .heightIn(min = 34.dp)
            .padding(horizontal = NeoVedicTokens.PillHorizontalPadding, vertical = 7.dp)
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = color,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

// ---------------------------------------------------------------------------
// Current transits
// ---------------------------------------------------------------------------

private fun LazyListScope.avtCurrentTab(
    transits: List<CurrentTransitInfo>,
    sortCriteria: TransitSortCriteria,
    onSort: (TransitSortCriteria) -> Unit,
    language: Language
) {
    item(key = "cur-sort-label") {
        SectionLabel(title = stringResource(StringKeyAnalysis.UI_SORT_BY))
    }

    item(key = "cur-sort") {
        // The old sort row offered four of the six criteria the view model
        // implements; sorting by planet and weakest-first were unreachable.
        ChipFlowRow {
            AvtSortOptions().forEach { (criteria, label) ->
                AvtSortPill(
                    label = label,
                    selected = criteria == sortCriteria,
                    onClick = { onSort(criteria) }
                )
            }
        }
    }

    item(key = "cur-count-label") {
        SectionLabel(
            title = stringResource(StringKeyAnalysis.VARSHAPHALA_CURRENT),
            count = transits.size
        )
    }

    items(count = transits.size, key = { "cur-" + transits[it].planet.name }) { index ->
        AvtCurrentCard(transit = transits[index], language = language)
    }
}

/**
 * The six sort criteria with their labels, resolved once inside a composable
 * so the list below stays a plain `forEach`.
 */
@Composable
private fun AvtSortOptions(): List<Pair<TransitSortCriteria, String>> = listOf(
    TransitSortCriteria.BY_QUALITY_DESC to stringResource(StringKeyUIExtra.AVT_SORT_QUALITY_DESC),
    TransitSortCriteria.BY_QUALITY_ASC to stringResource(StringKeyUIExtra.AVT_SORT_QUALITY_ASC),
    TransitSortCriteria.BY_BAV_DESC to stringResource(StringKeyAshtavarga.BAV_LABEL),
    TransitSortCriteria.BY_SAV_DESC to stringResource(StringKeyAshtavarga.SAV_LABEL),
    TransitSortCriteria.BY_PLANET to stringResource(StringKeyUIExtra.AVT_SORT_PLANET),
    TransitSortCriteria.BY_EXIT_DATE to stringResource(StringKeyAnalysis.UI_EXIT_DATE)
)

@Composable
private fun AvtSortPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val background = if (selected) AppTheme.AccentPrimary else AppTheme.CardBackground
    val content = if (selected) AppTheme.ButtonText else AppTheme.TextSecondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(NeoVedicTokens.ChipCornerRadius))
            .background(background)
            .border(
                width = NeoVedicTokens.HairlineWidth,
                color = if (selected) Color.Transparent else AppTheme.BorderColor,
                shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
            )
            .clickable(onClick = onClick)
            .heightIn(min = 38.dp)
            .padding(horizontal = NeoVedicTokens.PillHorizontalPadding, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = content,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

/**
 * One planet's current transit.
 *
 * Everything the calculator returns for a transit is on screen here. The
 * previous card showed the sign, two scores and a progress bar, and dropped
 * `strength`, `longitude`, the entry and exit dates and both house positions —
 * all of which were computed and carried around in the model.
 */
@Composable
private fun AvtCurrentCard(
    transit: CurrentTransitInfo,
    language: Language
) {
    var expanded by rememberSaveable(transit.planet.name) { mutableStateOf(false) }
    val quality = qualityColor(transit.quality)
    val interpretation =
        if (language == Language.NEPALI) transit.interpretationNe else transit.interpretation

    KitCard(onClick = { expanded = !expanded }) {
        AvtPlanetHeading(
            planet = transit.planet,
            meta = transit.currentSign.getLocalizedName(language),
            language = language,
            status = { StatusLine(label = transit.quality.label(language), color = quality) }
        )

        KitInnerDivider()

        AvtMeterRow(
            label = stringResource(StringKeyUIExtra.AVT_PROGRESS),
            value = stringResource(
                StringKeyUIExtra.AVT_PERCENT,
                transit.progressPercent.localized(0)
            ),
            fraction = (transit.progressPercent / 100.0).toFloat().coerceIn(0f, 1f),
            color = AppTheme.AccentPrimary
        )

        AvtMeterRow(
            label = stringResource(StringKeyAshtavarga.BAV_LABEL),
            value = transit.bavScore.localized(),
            // A bindu count runs 0..8, so eight is a full bar.
            fraction = (transit.bavScore / 8f).coerceIn(0f, 1f),
            color = quality
        )

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyAshtavarga.SAV_LABEL),
                value = transit.savScore.localized()
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.AVT_STRENGTH),
                value = transit.strength.label(language),
                valueColor = strengthColor(transit.strength)
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.AVT_DEGREE_IN_SIGN),
                // Degrees inside the sign, which the model carried as an
                // absolute ecliptic longitude and the screen never used.
                value = (transit.longitude % 30.0).localized(1) + "°"
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.AVT_HOUSE_FROM_MOON),
                value = transit.houseFromMoon.localized()
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.AVT_HOUSE_FROM_LAGNA),
                value = transit.houseFromAsc.localized()
            )

            val entry = transit.entryDate
            val exit = transit.exitDate
            if (entry != null || exit != null) {
                KitInnerDivider()
                if (entry != null) {
                    KitDataRow(
                        label = stringResource(StringKeyUIExtra.AVT_ENTRY_DATE),
                        value = entry.formatLocalized(DateFormat.FULL)
                    )
                }
                if (exit != null) {
                    KitDataRow(
                        label = stringResource(StringKeyAnalysis.UI_EXIT_DATE),
                        value = exit.formatLocalized(DateFormat.FULL)
                    )
                }
            }

            if (interpretation.isNotBlank()) {
                KitInnerDivider()
                KitBody(text = interpretation)
            }
        }

        AvtExpandHint(expanded = expanded)
    }
}

/**
 * The "tap for more" line. The card this replaces put a chevron in its top
 * right corner, which is the corner arrow the whole redesign is removing:
 * it sat on the same baseline as the title and pushed a long planet name
 * into a second line for no reason.
 */
@Composable
private fun AvtExpandHint(expanded: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(
                if (expanded) StringKeyAshtavarga.COLLAPSE else StringKeyAshtavarga.EXPAND
            ),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S12,
            lineHeight = NeoVedicFontSizes.S18,
            letterSpacing = 1.2.sp,
            color = AppTheme.TextMuted
        )
        Spacer(modifier = Modifier.width(ScreenSpacing.HairGap))
        Icon(
            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = null,
            tint = AppTheme.TextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Upcoming transits
// ---------------------------------------------------------------------------

private fun LazyListScope.avtUpcomingTab(
    transits: List<UpcomingTransit>,
    asOf: LocalDate,
    significantOnly: Boolean,
    onToggleSignificant: () -> Unit,
    language: Language
) {
    item(key = "up-filter") {
        AvtSortPill(
            label = stringResource(StringKeyAshtavarga.SIGNIFICANT_ONLY),
            selected = significantOnly,
            onClick = onToggleSignificant
        )
    }

    if (transits.isEmpty()) {
        item(key = "up-empty") {
            KitCard {
                KitNote(
                    text = stringResource(StringKeyUIExtra.AVT_NO_UPCOMING),
                    icon = Icons.Outlined.CalendarMonth
                )
            }
        }
        return
    }

    item(key = "up-label") {
        SectionLabel(
            title = stringResource(StringKeyAnalysis.UI_UPCOMING_TRANSITS),
            count = transits.size
        )
    }

    // The list used to be cut off at `.take(20)` with nothing said about it,
    // so a chart with slow outer planets simply lost its later sign changes.
    items(
        count = transits.size,
        key = { "up-" + transits[it].planet.name + "-" + transits[it].transitDate }
    ) { index ->
        AvtUpcomingCard(transit = transits[index], asOf = asOf, language = language)
    }
}

@Composable
private fun AvtUpcomingCard(
    transit: UpcomingTransit,
    asOf: LocalDate,
    language: Language
) {
    var expanded by rememberSaveable(transit.planet.name + transit.transitDate) {
        mutableStateOf(false)
    }
    val quality = qualityColor(transit.quality)
    val daysUntil = ChronoUnit.DAYS.between(asOf, transit.transitDate).coerceAtLeast(0L)
    val interpretation =
        if (language == Language.NEPALI) transit.interpretationNe else transit.interpretation

    KitCard(onClick = { expanded = !expanded }) {
        AvtPlanetHeading(
            planet = transit.planet,
            meta = if (daysUntil == 0L) {
                stringResource(StringKey.PERIOD_TODAY)
            } else {
                stringResource(StringKeyUIExtra.AVT_IN_DAYS, daysUntil.toInt().localized())
            },
            language = language,
            status = { StatusLine(label = transit.quality.label(language), color = quality) }
        )

        KitInnerDivider()

        AvtSignChange(transit.fromSign, transit.toSign, language)

        KitDataRow(
            label = stringResource(StringKeyAnalysis.UI_EXIT_DATE),
            value = transit.transitDate.formatLocalized(DateFormat.FULL)
        )

        if (transit.isSignificant) {
            StatusLine(
                label = stringResource(StringKeyAshtavarga.SIGNIFICANT),
                color = AppTheme.AccentGold
            )
        }

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyAshtavarga.BAV_LABEL),
                value = transit.bavScore.localized()
            )
            KitDataRow(
                label = stringResource(StringKeyAshtavarga.SAV_LABEL),
                value = transit.savScore.localized()
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.AVT_STRENGTH),
                value = transit.strength.label(language),
                valueColor = strengthColor(transit.strength)
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.AVT_DURATION),
                value = stringResource(
                    StringKeyUIExtra.AVT_DURATION_DAYS,
                    transit.durationDays.localized()
                )
            )

            // `eventProbability` and `lifeAreas` were on the model from the
            // first version of the calculator and had never been rendered.
            AvtMeterRow(
                label = stringResource(StringKeyUIExtra.AVT_PROBABILITY),
                value = transit.eventProbability.label(language),
                fraction = (transit.eventProbability.percent / 100f).coerceIn(0f, 1f),
                color = quality
            )

            if (transit.lifeAreas.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyUIExtra.AVT_LIFE_AREAS))
                ChipFlowRow {
                    transit.lifeAreas.forEach { area ->
                        AvtChip(text = area.label(language))
                    }
                }
            }

            if (interpretation.isNotBlank()) {
                KitInnerDivider()
                KitBody(text = interpretation)
            }
        }

        AvtExpandHint(expanded = expanded)
    }
}

// ---------------------------------------------------------------------------
// Planets
// ---------------------------------------------------------------------------

private fun LazyListScope.avtPlanetsTab(
    details: Map<Planet, PlanetTransitDetails>,
    selectedPlanetName: String?,
    onSelectPlanet: (Planet) -> Unit,
    language: Language
) {
    if (details.isEmpty()) {
        item(key = "pl-empty") {
            KitCard {
                KitNote(
                    text = stringResource(StringKeyUIExtra.AVT_NO_PLANET_DATA),
                    icon = Icons.Outlined.Public
                )
            }
        }
        return
    }

    item(key = "pl-label") {
        SectionLabel(
            title = stringResource(StringKeyAnalysis.ANALYSIS_TAB_PLANETS),
            count = details.size
        )
    }

    item(key = "pl-hint") {
        KitNote(
            text = stringResource(StringKeyUIExtra.AVT_SELECT_PLANET),
            icon = Icons.Outlined.Info
        )
    }

    // A LazyRow of planet pills used to live above this list, inside the
    // LazyColumn — a horizontal scroller nested in a vertical one, where the
    // selected pill could be off screen. Selection now lives on the cards
    // themselves: tapping one opens it.
    val entries = details.entries.toList()
    items(count = entries.size, key = { "pl-" + entries[it].key.name }) { index ->
        val entry = entries[index]
        AvtPlanetCard(
            planet = entry.key,
            details = entry.value,
            expanded = selectedPlanetName == entry.key.name,
            onToggle = { onSelectPlanet(entry.key) },
            language = language
        )
    }
}

@Composable
private fun AvtPlanetCard(
    planet: Planet,
    details: PlanetTransitDetails,
    expanded: Boolean,
    onToggle: () -> Unit,
    language: Language
) {
    val current = details.currentTransit
    val quality = current?.quality
    // Hoisted: a conditional composable slot written inline at the call site
    // infers as `Any?` and fails to compile.
    val statusSlot: (@Composable () -> Unit)? = if (quality != null) {
        { StatusLine(label = quality.label(language), color = qualityColor(quality)) }
    } else {
        null
    }

    KitCard(onClick = onToggle) {
        AvtPlanetHeading(
            planet = planet,
            meta = current?.currentSign?.getLocalizedName(language),
            language = language,
            status = statusSlot
        )

        KitInnerDivider()

        AvtMeterRow(
            label = stringResource(StringKeyUIExtra.AVT_AVERAGE_BAV),
            // `String.format("%.1f", …)` gave Western digits in the Nepali
            // build regardless of the numeral setting.
            value = details.averageBavScore.localized(1),
            fraction = (details.averageBavScore / 8.0).toFloat().coerceIn(0f, 1f),
            color = AppTheme.AccentPrimary
        )

        KitExpandable(expanded = expanded) {
            if (current == null) {
                KitNote(text = stringResource(StringKeyUIExtra.AVT_NO_TRANSIT))
            } else {
                KitInnerDivider()
                KitDataRow(
                    label = stringResource(StringKeyAshtavarga.BAV_LABEL),
                    value = current.bavScore.localized()
                )
                KitDataRow(
                    label = stringResource(StringKeyAshtavarga.SAV_LABEL),
                    value = current.savScore.localized()
                )
                KitDataRow(
                    label = stringResource(StringKeyUIExtra.AVT_STRENGTH),
                    value = current.strength.label(language),
                    valueColor = strengthColor(current.strength)
                )
            }

            val best = details.bestSign
            val worst = details.worstSign
            if (best != null || worst != null) {
                KitInnerDivider()
                if (best != null) {
                    KitDataRow(
                        label = stringResource(StringKeyAnalysis.ASHTAVARGA_TRANSIT_BEST_SIGN),
                        value = best.getLocalizedName(language),
                        valueColor = AppTheme.SuccessColor
                    )
                }
                if (worst != null) {
                    KitDataRow(
                        label = stringResource(StringKeyAshtavarga.WEAK_SIGN),
                        value = worst.getLocalizedName(language),
                        valueColor = AppTheme.WarningColor
                    )
                }
            }

            if (details.upcomingTransits.isNotEmpty()) {
                KitInnerDivider()
                KitFieldLabel(
                    text = stringResource(
                        StringKeyUIExtra.AVT_UPCOMING_COUNT,
                        details.upcomingTransits.size.localized()
                    )
                )
                details.upcomingTransits.forEach { upcoming ->
                    KitBullet(
                        text = upcoming.toSign.getLocalizedName(language) +
                            "  ·  " + upcoming.transitDate.formatLocalized(DateFormat.DAY_MONTH),
                        icon = Icons.Outlined.CalendarMonth
                    )
                }
            }
        }

        AvtExpandHint(expanded = expanded)
    }
}

// ---------------------------------------------------------------------------
// Signs
// ---------------------------------------------------------------------------

/**
 * The tab that used to be "Chart Analysis".
 *
 * Its whole body was `OverviewTab(result, null, language)` — the first tab
 * again, with the summary argument nulled so the statistics card silently
 * disappeared. Meanwhile `favorableSigns`, `unfavorableSigns` and
 * `getMostAffectedLifeAreas()` were computed on every calculation and had no
 * reader at all. That is what this tab shows.
 */
private fun LazyListScope.avtSignsTab(
    result: AshtavargaTransitResult,
    affectedAreas: List<Pair<LifeArea, Int>>,
    language: Language
) {
    if (affectedAreas.isNotEmpty()) {
        item(key = "sg-areas-label") {
            SectionLabel(title = stringResource(StringKeyUIExtra.AVT_MOST_AFFECTED))
        }
        item(key = "sg-areas") {
            val maxCount = affectedAreas.maxOf { it.second }.coerceAtLeast(1)
            KitCard {
                affectedAreas.forEach { (area, count) ->
                    AvtMeterRow(
                        label = area.label(language),
                        value = count.localized(),
                        fraction = count.toFloat() / maxCount.toFloat(),
                        color = AppTheme.AccentTeal
                    )
                }
            }
        }
    }

    val planets = result.favorableSigns.keys + result.unfavorableSigns.keys
    val ordered = planets.toList().sortedBy { it.ordinal }

    item(key = "sg-label") {
        SectionLabel(
            title = stringResource(StringKeyAnalysis.ANALYSIS_CHART_ANALYSIS),
            count = ordered.size
        )
    }

    items(count = ordered.size, key = { "sg-" + ordered[it].name }) { index ->
        val planet = ordered[index]
        AvtSignsCard(
            planet = planet,
            favorable = result.favorableSigns[planet].orEmpty(),
            unfavorable = result.unfavorableSigns[planet].orEmpty(),
            language = language
        )
    }
}

@Composable
private fun AvtSignsCard(
    planet: Planet,
    favorable: List<FavorableSign>,
    unfavorable: List<UnfavorableSign>,
    language: Language
) {
    var expanded by rememberSaveable(planet.name) { mutableStateOf(false) }

    KitCard(onClick = { expanded = !expanded }) {
        AvtPlanetHeading(
            planet = planet,
            meta = stringResource(StringKeyUIExtra.AVT_TAB_SIGNS),
            language = language
        )

        if (favorable.isEmpty() && unfavorable.isEmpty()) {
            KitNote(text = stringResource(StringKeyUIExtra.AVT_NO_SIGN_DATA))
            return@KitCard
        }

        KitInnerDivider()

        if (favorable.isNotEmpty()) {
            KitFieldLabel(
                text = stringResource(StringKeyUIExtra.AVT_FAVORABLE_SIGNS),
                color = AppTheme.SuccessColor
            )
            favorable.forEach { sign ->
                AvtSignRow(
                    name = sign.sign.getLocalizedName(language),
                    rank = sign.rank,
                    bav = sign.bavScore,
                    color = AppTheme.SuccessColor
                )
            }
        }

        if (unfavorable.isNotEmpty()) {
            if (favorable.isNotEmpty()) KitInnerDivider()
            KitFieldLabel(
                text = stringResource(StringKeyUIExtra.AVT_UNFAVORABLE_SIGNS),
                color = AppTheme.WarningColor
            )
            unfavorable.forEach { sign ->
                AvtSignRow(
                    name = sign.sign.getLocalizedName(language),
                    rank = sign.rank,
                    bav = sign.bavScore,
                    color = AppTheme.WarningColor
                )
            }
        }

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            favorable.forEach { sign ->
                KitBullet(
                    text = if (language == Language.NEPALI) sign.reasonNe else sign.reason,
                    icon = Icons.Outlined.CheckCircle
                )
            }
            unfavorable.forEach { sign ->
                KitBullet(
                    text = if (language == Language.NEPALI) sign.cautionNe else sign.caution,
                    icon = Icons.Outlined.Warning
                )
            }
        }

        AvtExpandHint(expanded = expanded)
    }
}

/**
 * One ranked sign. The rank and the bindu count sit on the caption line, and
 * the bar underneath carries the magnitude — rather than the old arrangement,
 * which typeset the sign name inside a proportional bar segment and clipped
 * it whenever the segment was short.
 */
@Composable
private fun AvtSignRow(
    name: String,
    rank: Int,
    bav: Int,
    color: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = name,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))
            Text(
                text = stringResource(StringKeyUIExtra.AVT_RANK, rank.localized()),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S12,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Text(
                text = bav.localized(),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S22,
                color = color,
                textAlign = TextAlign.End
            )
        }
        KitMeter(fraction = (bav / 8f).coerceIn(0f, 1f), color = color)
    }
}
