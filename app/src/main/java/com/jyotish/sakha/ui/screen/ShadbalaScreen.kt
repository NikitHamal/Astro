package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.localizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.PlanetaryShadbala
import com.jyotish.sakha.ephemeris.ShadbalaAnalysis
import com.jyotish.sakha.ephemeris.ShadbalaCalculator
import com.jyotish.sakha.ephemeris.platform.asEphemerisAssetSource
import com.jyotish.sakha.ephemeris.StrengthRating
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.components.common.JyotishTabRow
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitLine
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shadbala - the six-fold strength of the seven classical planets.
 *
 * Three tabs, each a list of full-width cards:
 *  - Overview: the chart score, then every planet ranked by strength.
 *  - Planets: one expandable card per planet carrying the complete breakdown,
 *    including the five Sthana and six Kala sub-components.
 *  - Comparison: one card per source of strength, every planet measured
 *    against the leader in that source.
 *
 * Nothing is clamped to a single line and nothing is typeset inside a bar or a
 * ring, so a long Devanagari label simply wraps instead of being cut off.
 */

/** Top of the rating scale; the same ceiling every strength meter is drawn against. */
private val RATING_CEILING = StrengthRating.EXTREMELY_STRONG.minPercentage

/** The gap that tells two facts apart on a meta line. There is no glyph in it. */
private const val META_GAP = "   "

/** The six sources of strength, in the order Parasara lists them. */
private enum class BalaSource { STHANA, DIG, KALA, CHESTA, NAISARGIKA, DRIK }

private val BALA_SOURCES = listOf(
    BalaSource.STHANA,
    BalaSource.DIG,
    BalaSource.KALA,
    BalaSource.CHESTA,
    BalaSource.NAISARGIKA,
    BalaSource.DRIK
)

private fun PlanetaryShadbala.sourceValue(source: BalaSource): Double = when (source) {
    BalaSource.STHANA -> sthanaBala.total
    BalaSource.DIG -> digBala
    BalaSource.KALA -> kalaBala.total
    BalaSource.CHESTA -> chestaBala
    BalaSource.NAISARGIKA -> naisargikaBala
    BalaSource.DRIK -> drikBala
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShadbalaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.SHADBALA_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var expandedPlanet by rememberSaveable { mutableIntStateOf(-1) }
    var outcome by remember(chart) { mutableStateOf<Result<ShadbalaAnalysis>?>(null) }

    LaunchedEffect(chart) {
        outcome = withContext(Dispatchers.Default) {
            runCatching { ShadbalaCalculator.calculateShadbala(context.asEphemerisAssetSource(), chart) }
        }
    }

    val analysis = outcome?.getOrNull()
    val ranked = remember(analysis) { analysis?.getPlanetsByStrength().orEmpty() }

    val tabs = listOf(
        TabItem(stringResource(StringKeyDosha.SHADBALA_OVERVIEW)),
        TabItem(stringResource(StringKey.FEATURE_PLANETS)),
        TabItem(stringResource(StringKeyDosha.SHADBALA_COMPARISON))
    )

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            JyotishPageHeader(
                title = stringResource(StringKeyDosha.SHADBALA_TITLE),
                subtitle = chart.birthData.name,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                outcome == null -> CalculatingState(
                    label = stringResource(StringKeyDosha.SHADBALA_CALCULATING),
                    modifier = Modifier.padding(top = ScreenSpacing.SectionGap)
                )

                analysis == null -> JyotishEmptyState(
                    title = stringResource(StringKeyUIExtra.SHB_ERROR),
                    subtitle = outcome?.exceptionOrNull()?.message
                        ?: stringResource(StringKeyUICommon.NO_DATA),
                    icon = Icons.Outlined.Warning
                )

                else -> {
                    JyotishTabRow(
                        tabs = tabs,
                        selectedIndex = selectedTab,
                        onTabSelected = { selectedTab = it },
                        modifier = Modifier.padding(
                            horizontal = JyotishTokens.ScreenPadding,
                            vertical = JyotishTokens.SpaceXS
                        )
                    )
                    // The planet list is far longer than the other two tabs, so
                    // each tab keeps its own scroll position.
                    key(selectedTab) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = screenContentPadding(),
                            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                        ) {
                            when (selectedTab) {
                                0 -> overviewItems(analysis, ranked)
                                1 -> planetItems(ranked, expandedPlanet) { index ->
                                    expandedPlanet = if (expandedPlanet == index) -1 else index
                                }
                                else -> comparisonItems(ranked)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ shared

@Composable
private fun strengthTone(percentage: Double): Color = when {
    percentage >= StrengthRating.ABOVE_AVERAGE.minPercentage -> AppTheme.SuccessColor
    percentage >= StrengthRating.AVERAGE.minPercentage -> AppTheme.AccentTeal
    percentage >= StrengthRating.BELOW_AVERAGE.minPercentage -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

@Composable
private fun sourceName(source: BalaSource): String = when (source) {
    BalaSource.STHANA -> stringResource(StringKeyDosha.SHADBALA_STHANA_BALA)
    BalaSource.DIG -> stringResource(StringKeyDosha.SHADBALA_DIG_BALA)
    BalaSource.KALA -> stringResource(StringKeyDosha.SHADBALA_KALA_BALA)
    BalaSource.CHESTA -> stringResource(StringKeyDosha.SHADBALA_CHESTA_BALA)
    BalaSource.NAISARGIKA -> stringResource(StringKeyDosha.SHADBALA_NAISARGIKA_BALA)
    BalaSource.DRIK -> stringResource(StringKeyDosha.SHADBALA_DRIK_BALA)
}

@Composable
private fun sourceDescription(source: BalaSource): String = when (source) {
    BalaSource.STHANA -> stringResource(StringKeyDosha.SHADBALA_STHANA_BALA_DESC)
    BalaSource.DIG -> stringResource(StringKeyDosha.SHADBALA_DIG_BALA_DESC)
    BalaSource.KALA -> stringResource(StringKeyDosha.SHADBALA_KALA_BALA_DESC)
    BalaSource.CHESTA -> stringResource(StringKeyDosha.SHADBALA_CHESTA_BALA_DESC)
    BalaSource.NAISARGIKA -> stringResource(StringKeyDosha.SHADBALA_NAISARGIKA_BALA_DESC)
    BalaSource.DRIK -> stringResource(StringKeyDosha.SHADBALA_DRIK_BALA_DESC)
}

/** Percentage of the strength a planet needs, e.g. "104.6%". */
@Composable
private fun percentLabel(value: Double): String =
    value.localized(1) + stringResource(StringKeyUIExtra.PERCENT_SIGN)

/** A strength in Rupas, the unit the classical texts quote. */
@Composable
private fun rupaLabel(value: Double): String =
    stringResource(StringKeyDosha.SHADBALA_RUPAS_VALUE, value.localized(2))

/** A strength in Virupas; sixty of them make one Rupa. */
@Composable
private fun virupaLabel(value: Double): String = value.localized(0)

/**
 * A label and its value on one line, with the bar beneath rather than a number
 * typeset inside the bar. Both halves wrap, so nothing is ever cut off.
 */
@Composable
private fun MeterRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
    ) {
        KitDataRow(label = label, value = value, valueColor = color)
        KitMeter(fraction = fraction, color = color)
    }
}

// ---------------------------------------------------------------- overview

private fun LazyListScope.overviewItems(
    analysis: ShadbalaAnalysis,
    ranked: List<PlanetaryShadbala>
) {
    item(key = "chart-strength") {
        KitCard {
            KitCardHeader(
                title = stringResource(StringKeyDosha.SHADBALA_CHART_ANALYSIS),
                meta = stringResource(StringKeyDosha.SHADBALA_SUBTITLE)
            )
            MeterRow(
                label = stringResource(StringKeyDosha.SHADBALA_OVERALL_STRENGTH),
                value = percentLabel(analysis.overallStrengthScore),
                fraction = (analysis.overallStrengthScore / RATING_CEILING).toFloat(),
                color = strengthTone(analysis.overallStrengthScore)
            )
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyUIExtra.SHB_ABOVE_REQUIRED),
                value = ranked.count { it.isStrong }.localized(),
                valueColor = AppTheme.SuccessColor
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.SHB_BELOW_REQUIRED),
                value = ranked.count { !it.isStrong }.localized(),
                valueColor = AppTheme.WarningColor
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_STRONGEST_PLANET),
                value = stringResource(analysis.strongestPlanet.stringKey)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_WEAKEST_PLANET),
                value = stringResource(analysis.weakestPlanet.stringKey)
            )
            KitNote(
                text = stringResource(StringKeyUIExtra.SHB_CHART_NOTE),
                icon = Icons.Outlined.Info
            )
        }
    }

    item(key = "ranked-label") {
        SectionLabel(
            title = stringResource(StringKeyUIExtra.SHB_ALL_PLANETS),
            count = ranked.size
        )
    }

    items(count = ranked.size, key = { index -> "rank-" + index }) { index ->
        PlanetSummaryCard(shadbala = ranked[index], rank = index + 1)
    }

    item(key = "about") { AboutCard() }
}

@Composable
private fun PlanetSummaryCard(shadbala: PlanetaryShadbala, rank: Int) {
    val tone = strengthTone(shadbala.percentageOfRequired)
    KitCard {
        KitCardHeader(
            title = stringResource(shadbala.planet.stringKey),
            meta = shadbala.strengthRating.localizedName(),
            badge = { KitBadge(text = rank.localized(), color = tone) },
            status = {
                StatusLine(
                    label = if (shadbala.isStrong) {
                        stringResource(StringKeyUIExtra.SHB_MEETS)
                    } else {
                        stringResource(StringKeyUIExtra.SHB_BELOW)
                    },
                    color = if (shadbala.isStrong) AppTheme.SuccessColor else AppTheme.WarningColor
                )
            }
        )
        MeterRow(
            label = stringResource(StringKeyUIExtra.SHB_OF_REQUIRED),
            value = percentLabel(shadbala.percentageOfRequired),
            fraction = (shadbala.percentageOfRequired / RATING_CEILING).toFloat(),
            color = tone
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.SHADBALA_TOTAL_STRENGTH),
            value = rupaLabel(shadbala.totalRupas)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.SHADBALA_REQUIRED),
            value = rupaLabel(shadbala.requiredRupas)
        )
    }
}

@Composable
private fun AboutCard() {
    KitCard {
        KitCardHeader(title = stringResource(StringKeyDosha.SHADBALA_INFO_TITLE))
        KitBody(text = stringResource(StringKeyDosha.SHADBALA_INFO_DESC))
        KitFieldLabel(text = stringResource(StringKeyDosha.SHADBALA_INFO_INTRO))
        BALA_SOURCES.forEach { source ->
            KitLine(text = sourceName(source) + META_GAP + sourceDescription(source))
        }
        KitNote(text = stringResource(StringKeyUIExtra.SHB_VIRUPA_NOTE))
    }
}

// ----------------------------------------------------------------- planets

private fun LazyListScope.planetItems(
    ranked: List<PlanetaryShadbala>,
    expandedIndex: Int,
    onToggle: (Int) -> Unit
) {
    item(key = "planets-note") {
        KitNote(
            text = stringResource(StringKeyUIExtra.SHB_VIRUPA_NOTE),
            icon = Icons.Outlined.Info
        )
    }

    items(count = ranked.size, key = { index -> "planet-" + index }) { index ->
        PlanetDetailCard(
            shadbala = ranked[index],
            expanded = expandedIndex == index,
            onToggle = { onToggle(index) }
        )
    }
}

@Composable
private fun PlanetDetailCard(
    shadbala: PlanetaryShadbala,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val tone = strengthTone(shadbala.percentageOfRequired)
    val sourceValues = BALA_SOURCES.map { shadbala.sourceValue(it) }
    val sourceMax = sourceValues.maxOrNull() ?: 0.0
    val difference = shadbala.totalRupas - shadbala.requiredRupas

    KitCard(
        onClick = onToggle,
        border = if (expanded) AppTheme.AccentPrimary else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = stringResource(shadbala.planet.stringKey),
            meta = shadbala.strengthRating.localizedName(),
            badge = { KitBadge(text = shadbala.planet.localizedAbbr(), color = tone) },
            status = {
                StatusLine(
                    label = if (shadbala.isStrong) {
                        stringResource(StringKeyUIExtra.SHB_MEETS)
                    } else {
                        stringResource(StringKeyUIExtra.SHB_BELOW)
                    },
                    color = if (shadbala.isStrong) AppTheme.SuccessColor else AppTheme.WarningColor
                )
            }
        )
        MeterRow(
            label = stringResource(StringKeyUIExtra.SHB_OF_REQUIRED),
            value = percentLabel(shadbala.percentageOfRequired),
            fraction = (shadbala.percentageOfRequired / RATING_CEILING).toFloat(),
            color = tone
        )
        KitFieldLabel(
            text = if (expanded) {
                stringResource(StringKeyUIExtra.SHB_TAP_COLLAPSE)
            } else {
                stringResource(StringKeyUIExtra.SHB_TAP_EXPAND)
            }
        )

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyDosha.SHADBALA_BREAKDOWN))
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_TOTAL_STRENGTH),
                value = rupaLabel(shadbala.totalRupas)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_REQUIRED),
                value = rupaLabel(shadbala.requiredRupas)
            )
            KitDataRow(
                label = if (difference >= 0.0) {
                    stringResource(StringKeyUIExtra.SHB_SURPLUS)
                } else {
                    stringResource(StringKeyUIExtra.SHB_SHORTFALL)
                },
                value = rupaLabel(abs(difference)),
                valueColor = if (difference >= 0.0) AppTheme.SuccessColor else AppTheme.WarningColor
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_VIRUPAS),
                value = virupaLabel(shadbala.totalVirupas)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_PERCENTAGE),
                value = percentLabel(shadbala.percentageOfRequired)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_RATING),
                value = shadbala.strengthRating.localizedName(),
                valueColor = tone
            )

            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyUIExtra.SHB_SIX_SOURCES))
            BALA_SOURCES.forEachIndexed { index, source ->
                val value = sourceValues[index]
                MeterRow(
                    label = sourceName(source) + META_GAP + sourceDescription(source),
                    value = virupaLabel(value),
                    fraction = if (sourceMax > 0.0) (value / sourceMax).toFloat() else 0f,
                    color = AppTheme.AccentPrimary
                )
            }

            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyUIExtra.SHB_STHANA_PARTS))
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_UCCHA_BALA),
                value = virupaLabel(shadbala.sthanaBala.ucchaBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_SAPTAVARGAJA_BALA),
                value = virupaLabel(shadbala.sthanaBala.saptavargajaBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_OJHAYUGMA_BALA),
                value = virupaLabel(shadbala.sthanaBala.ojhayugmarasyamsaBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_KENDRADI_BALA),
                value = virupaLabel(shadbala.sthanaBala.kendradiBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_DREKKANA_BALA),
                value = virupaLabel(shadbala.sthanaBala.drekkanaBala)
            )

            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyUIExtra.SHB_KALA_PARTS))
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_NATHONNATHA_BALA),
                value = virupaLabel(shadbala.kalaBala.nathonnathaBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_PAKSHA_BALA),
                value = virupaLabel(shadbala.kalaBala.pakshaBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_TRIBHAGA_BALA),
                value = virupaLabel(shadbala.kalaBala.tribhagaBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_HORA_BALA),
                value = virupaLabel(shadbala.kalaBala.horaAdiBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_AYANA_BALA),
                value = virupaLabel(shadbala.kalaBala.ayanaBala)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.SHADBALA_YUDDHA_BALA),
                value = virupaLabel(shadbala.kalaBala.yuddhaBala)
            )
        }
    }
}

// -------------------------------------------------------------- comparison

private fun LazyListScope.comparisonItems(ranked: List<PlanetaryShadbala>) {
    item(key = "compare-intro") {
        KitCard {
            KitCardHeader(title = stringResource(StringKeyUIExtra.SHADBALA_SIXFOLD_COMP_TITLE))
            KitBody(text = stringResource(StringKeyUIExtra.SHB_COMPARE_NOTE))
            KitBody(text = stringResource(StringKeyUIExtra.SHB_VIRUPA_NOTE))
        }
    }

    item(key = "compare-total") {
        val maxRupas = ranked.maxOfOrNull { it.totalRupas } ?: 0.0
        KitCard {
            KitCardHeader(
                title = stringResource(StringKeyDosha.SHADBALA_TOTAL_STRENGTH),
                meta = stringResource(StringKeyDosha.SHADBALA_RUPAS)
            )
            ranked.forEach { shadbala ->
                MeterRow(
                    label = stringResource(shadbala.planet.stringKey),
                    value = rupaLabel(shadbala.totalRupas),
                    fraction = if (maxRupas > 0.0) {
                        (shadbala.totalRupas / maxRupas).toFloat()
                    } else {
                        0f
                    },
                    color = strengthTone(shadbala.percentageOfRequired)
                )
            }
        }
    }

    item(key = "sources-label") {
        SectionLabel(
            title = stringResource(StringKeyUIExtra.SHB_SIX_SOURCES),
            count = BALA_SOURCES.size
        )
    }

    items(count = BALA_SOURCES.size, key = { index -> "source-" + index }) { index ->
        SourceComparisonCard(source = BALA_SOURCES[index], ranked = ranked)
    }
}

@Composable
private fun SourceComparisonCard(
    source: BalaSource,
    ranked: List<PlanetaryShadbala>
) {
    val values = ranked.map { it.sourceValue(source) }
    val maxValue = values.maxOrNull() ?: 0.0
    val leaderIndex = values.indexOfFirst { it >= maxValue }
    val leader = ranked.getOrNull(leaderIndex)

    val statusSlot: (@Composable () -> Unit)? = if (leader != null) {
        {
            StatusLine(
                label = stringResource(StringKeyUIExtra.SHB_LEADER),
                color = AppTheme.AccentPrimary,
                detail = stringResource(leader.planet.stringKey)
            )
        }
    } else {
        null
    }

    KitCard {
        KitCardHeader(
            title = sourceName(source),
            meta = sourceDescription(source),
            status = statusSlot
        )
        ranked.forEachIndexed { index, shadbala ->
            val value = values[index]
            MeterRow(
                label = stringResource(shadbala.planet.stringKey),
                value = virupaLabel(value),
                fraction = if (maxValue > 0.0) (value / maxValue).toFloat() else 0f,
                color = if (index == leaderIndex) AppTheme.AccentPrimary else AppTheme.TextMuted
            )
        }
    }
}
