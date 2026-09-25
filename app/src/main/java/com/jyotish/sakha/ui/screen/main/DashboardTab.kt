package com.jyotish.sakha.ui.screen.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDashboard
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.yoga.YogaLocalization
import com.jyotish.sakha.ui.components.common.JyotishCardSkeleton
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.components.common.JyotishOutlinedButton
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitGroup
import com.jyotish.sakha.ui.components.common.KitGroupRow
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.viewmodel.DashboardSummary
import com.jyotish.sakha.ui.viewmodel.DashboardUiState
import com.jyotish.sakha.ui.viewmodel.DashboardViewModel
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The dashboard: one screen that carries the headline of every reading the
 * app performs.
 *
 * The app computes a great deal and then scatters it. A reader who wants to
 * know where they stand has to open the dasha screen for the running period,
 * the yoga screen for the combinations, the shadbala screen for strength, the
 * ashtakavarga screen for bindus — and two of the findings here, Manglik dosha
 * and Sade Sati, had no screen at all: they were being calculated for the
 * exporter and the matchmaker and never shown.
 *
 * So this is a contents page, not a seventh analysis. Every card states the one
 * or two figures its subject leads with and then hands off: tapping a card
 * opens the screen that owns it, and that screen is unchanged. Nothing was
 * moved off the screen it lived on.
 */
@Composable
fun DashboardTab(
    chart: VedicChart?,
    onFeatureClick: (InsightFeature) -> Unit,
    onAddNewChart: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    LaunchedEffect(chart) {
        viewModel.load(chart)
    }

    when (val state = viewModel.uiState.collectAsState().value) {
        is DashboardUiState.Idle -> JyotishEmptyState(
            title = stringResource(StringKeyDashboard.DASH_EMPTY_TITLE),
            subtitle = stringResource(StringKeyDashboard.DASH_EMPTY_DESC),
            icon = Icons.Outlined.AutoAwesome,
            modifier = modifier,
            action = {
                JyotishOutlinedButton(
                    text = stringResource(StringKey.BTN_CREATE_CHART),
                    onClick = onAddNewChart
                )
            }
        )

        is DashboardUiState.Loading -> DashboardSkeleton(modifier = modifier)

        is DashboardUiState.Error -> JyotishEmptyState(
            title = stringResource(StringKeyDashboard.DASH_ERROR_TITLE),
            subtitle = state.message.ifBlank { stringResource(StringKey.ERROR_SOMETHING_WRONG) },
            icon = Icons.Outlined.AutoAwesome,
            modifier = modifier,
            action = {
                JyotishOutlinedButton(
                    text = stringResource(StringKeyDashboard.DASH_RETRY),
                    onClick = { viewModel.retry(chart) }
                )
            }
        )

        is DashboardUiState.Success -> DashboardContent(
            summary = state.summary,
            onFeatureClick = onFeatureClick,
            modifier = modifier
        )
    }
}

@Composable
private fun DashboardSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
            .padding(horizontal = ScreenSpacing.ScreenHorizontal, vertical = ScreenSpacing.ScreenTop),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        repeat(4) { JyotishCardSkeleton(lines = 3) }
    }
}

@Composable
private fun DashboardContent(
    summary: DashboardSummary,
    onFeatureClick: (InsightFeature) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "dash_intro") {
            Column {
                SectionLabel(title = stringResource(StringKeyDashboard.DASH_EYEBROW))
                KitBody(stringResource(StringKeyDashboard.DASH_INTRO))
            }
        }

        item(key = "dash_period") {
            PeriodCard(summary = summary, language = language, onFeatureClick = onFeatureClick)
        }

        item(key = "dash_signature") {
            SignatureGroup(summary = summary, language = language, onFeatureClick = onFeatureClick)
        }

        summary.yogas?.let { yogas ->
            item(key = "dash_yogas") {
                DashCard(
                    title = stringResource(StringKeyDashboard.DASH_YOGA_TITLE),
                    onClick = { onFeatureClick(InsightFeature.YOGAS) }
                ) {
                    if (yogas.total == 0) {
                        KitBody(stringResource(StringKeyDashboard.DASH_YOGA_NONE))
                    } else {
                        KitDataRow(
                            label = stringResource(StringKeyDashboard.DASH_YOGA_TOTAL),
                            value = yogas.total.toString()
                        )
                        KitDataRow(
                            label = stringResource(StringKeyDashboard.DASH_YOGA_SUPPORTIVE),
                            value = yogas.supportive.toString()
                        )
                        KitDataRow(
                            label = stringResource(StringKeyDashboard.DASH_YOGA_CHALLENGING),
                            value = yogas.challenging.toString()
                        )
                        yogas.strongest?.let { strongest ->
                            KitDataRow(
                                label = stringResource(StringKeyDashboard.DASH_YOGA_STRONGEST),
                                // Through YogaLocalization, never off `sanskritName`:
                                // that field holds Devanagari whatever the app
                                // language is.
                                value = YogaLocalization.getLocalizedYogaName(strongest, language)
                            )
                        }
                        KitMeter(
                            fraction = yogas.overallStrength,
                            color = AppTheme.TextPrimary
                        )
                    }
                }
            }
        }

        summary.strength?.let { strength ->
            item(key = "dash_strength") {
                DashCard(
                    title = stringResource(StringKeyDashboard.DASH_BALA_TITLE),
                    onClick = { onFeatureClick(InsightFeature.SHADBALA) }
                ) {
                    KitDataRow(
                        label = stringResource(StringKeyDashboard.DASH_BALA_OVERALL),
                        value = "${strength.overallPercent.toInt()}%"
                    )
                    KitMeter(
                        fraction = (strength.overallPercent / 100.0).toFloat(),
                        color = AppTheme.TextPrimary
                    )
                    KitDataRow(
                        label = stringResource(StringKeyDashboard.DASH_BALA_STRONGEST),
                        value = strength.strongest.getLocalizedName(language)
                    )
                    KitDataRow(
                        label = stringResource(StringKeyDashboard.DASH_BALA_WEAKEST),
                        value = strength.weakest.getLocalizedName(language)
                    )
                    KitBody(
                        stringResource(
                            StringKeyDashboard.DASH_BALA_COUNTS,
                            strength.meetingRequirement,
                            strength.planetCount
                        )
                    )
                }
            }
        }

        summary.bindus?.let { bindus ->
            item(key = "dash_bindus") {
                DashCard(
                    title = stringResource(StringKeyDashboard.DASH_AV_TITLE),
                    onClick = { onFeatureClick(InsightFeature.ASHTAKAVARGA) }
                ) {
                    KitDataRow(
                        label = stringResource(StringKeyDashboard.DASH_AV_TOTAL),
                        value = bindus.total.toString()
                    )
                    KitDataRow(
                        label = stringResource(StringKeyDashboard.DASH_AV_BEST),
                        value = "${bindus.bestSign.getLocalizedName(language)}   " +
                            stringResource(StringKeyDashboard.DASH_AV_BINDUS, bindus.bestBindus)
                    )
                    KitDataRow(
                        label = stringResource(StringKeyDashboard.DASH_AV_WEAKEST),
                        value = "${bindus.weakestSign.getLocalizedName(language)}   " +
                            stringResource(StringKeyDashboard.DASH_AV_BINDUS, bindus.weakestBindus)
                    )
                }
            }
        }

        item(key = "dash_cautions") {
            CautionsCard(summary = summary, language = language, onFeatureClick = onFeatureClick)
        }
    }
}

/**
 * The card shell for this screen: the kit's card plus a chevron, because every
 * card here is a doorway to the screen that owns its subject.
 */
@Composable
private fun DashCard(
    title: String,
    onClick: () -> Unit,
    meta: String? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    KitCard(onClick = onClick) {
        KitCardHeader(
            title = title,
            meta = meta,
            trailing = {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(JyotishTokens.IconRow)
                )
            }
        )
        content()
    }
}

@Composable
private fun PeriodCard(
    summary: DashboardSummary,
    language: Language,
    onFeatureClick: (InsightFeature) -> Unit
) {
    val period = summary.period
    DashCard(
        title = stringResource(StringKeyDashboard.DASH_NOW_TITLE),
        onClick = { onFeatureClick(InsightFeature.DASHAS) }
    ) {
        if (period == null) {
            KitBody(stringResource(StringKeyDashboard.DASH_NOW_NONE))
            return@DashCard
        }
        val formatter = remember(language) { dashboardMonthYearFormatter(language) }
        KitDataRow(
            label = stringResource(StringKeyDashboard.DASH_NOW_MAHA),
            value = "${period.mahadasha.getLocalizedName(language)}   " +
                "${period.mahadashaStart.format(formatter)} – ${period.mahadashaEnd.format(formatter)}"
        )
        period.antardasha?.let { planet ->
            KitDataRow(
                label = stringResource(StringKeyDashboard.DASH_NOW_ANTAR),
                value = planet.getLocalizedName(language) +
                    (period.antardashaEnd?.let { "   ${it.format(formatter)}" } ?: "")
            )
        }
        period.pratyantardasha?.let { planet ->
            KitDataRow(
                label = stringResource(StringKeyDashboard.DASH_NOW_PRATYANTAR),
                value = planet.getLocalizedName(language) +
                    (period.pratyantardashaEnd?.let { "   ${it.format(formatter)}" } ?: "")
            )
        }
        KitDataRow(
            label = stringResource(StringKeyDashboard.DASH_NOW_ELAPSED),
            value = "${(period.elapsedFraction * 100).toInt()}%"
        )
        KitMeter(fraction = period.elapsedFraction, color = AppTheme.TextPrimary)
    }
}

/**
 * Three facts that never change, each one a door to the screen that expands it.
 * A group rather than three cards: they are one kind of statement, and three
 * cards would read as three topics.
 */
@Composable
private fun SignatureGroup(
    summary: DashboardSummary,
    language: Language,
    onFeatureClick: (InsightFeature) -> Unit
) {
    KitGroup {
        KitGroupRow(first = true, onClick = { onFeatureClick(InsightFeature.FULL_CHART) }) {
            KitDataRow(
                label = stringResource(StringKeyDashboard.DASH_SIG_LAGNA),
                value = summary.ascendant.getLocalizedName(language)
            )
        }
        summary.moonPosition?.let { moon ->
            KitGroupRow(onClick = { onFeatureClick(InsightFeature.NAKSHATRA_ANALYSIS) }) {
                KitDataRow(
                    label = stringResource(StringKeyDashboard.DASH_SIG_MOON),
                    value = "${moon.nakshatra.getLocalizedName(language)}   " +
                        stringResource(StringKeyDashboard.DASH_SIG_PADA, moon.nakshatraPada)
                )
            }
        }
        summary.sunSign?.let { sun ->
            KitGroupRow(onClick = { onFeatureClick(InsightFeature.PLANETS) }) {
                KitDataRow(
                    label = stringResource(StringKeyDashboard.DASH_SIG_SUN),
                    value = sun.getLocalizedName(language)
                )
            }
        }
    }
}

/**
 * Manglik dosha and Sade Sati are computed by the app and, before this screen,
 * shown nowhere: the calculators fed the exporter and the matchmaker only. The
 * rows read the same either way — a reader wants "not present" stated as much
 * as they want "present", and a row that only appears when something is wrong
 * teaches nothing when it is absent.
 */
@Composable
private fun CautionsCard(
    summary: DashboardSummary,
    language: Language,
    onFeatureClick: (InsightFeature) -> Unit
) {
    val absent = stringResource(StringKeyDashboard.DASH_CAUTION_ABSENT)
    DashCard(
        title = stringResource(StringKeyDashboard.DASH_CAUTION_TITLE),
        onClick = { onFeatureClick(InsightFeature.REMEDIES) }
    ) {
        summary.manglik?.let { manglik ->
            KitDataRow(
                label = stringResource(StringKeyDashboard.DASH_CAUTION_MANGLIK),
                value = if (manglik.present) manglik.level.getLocalizedName(language) else absent,
                valueColor = if (manglik.present) AppTheme.WarningColor else AppTheme.TextPrimary
            )
        }
        summary.sadeSati?.let { sadeSati ->
            KitDataRow(
                label = stringResource(StringKeyDashboard.DASH_CAUTION_SADE_SATI),
                value = if (sadeSati.active) {
                    sadeSati.phase?.getLocalizedName(language)
                        ?: stringResource(StringKeyDashboard.DASH_CAUTION_ACTIVE)
                } else {
                    absent
                },
                valueColor = if (sadeSati.active) AppTheme.WarningColor else AppTheme.TextPrimary
            )
        }
        summary.kaalSarpa?.let { present ->
            KitDataRow(
                label = stringResource(StringKeyDashboard.DASH_CAUTION_KAAL_SARPA),
                value = if (present) stringResource(StringKeyDashboard.DASH_CAUTION_PRESENT) else absent,
                valueColor = if (present) AppTheme.WarningColor else AppTheme.TextPrimary
            )
        }
        if (summary.cautionsClear) {
            KitBody(stringResource(StringKeyDashboard.DASH_CAUTION_CLEAR))
        } else {
            KitNote(text = stringResource(StringKeyDashboard.DASH_CAUTION_REMEDY_HINT))
        }
    }
}

private fun dashboardMonthYearFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern(
        "MMM yyyy",
        if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH
    )
