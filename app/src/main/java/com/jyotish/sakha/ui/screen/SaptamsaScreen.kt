package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyNative
import com.jyotish.sakha.core.common.StringKeySaptamsa
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.ChildCountFactors
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.ChildIndication
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.ConceptionTiming
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.D7LagnaAnalysis
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.FertilityAnalysis
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.FifthHouseAnalysis
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.JupiterAnalysis
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.SanthanaYoga
import com.jyotish.sakha.ephemeris.varga.SaptamsaAnalyzer.SaptamsaAnalysis
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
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
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Saptamsa (D7) — children and progeny.
 *
 * Four tabs: the D7 chart itself, the individual child indications the
 * analyzer derives, the fertility picture, and the Santhana yogas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaptamsaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val language = LocalLanguage.current
    var analysis by remember { mutableStateOf<SaptamsaAnalysis?>(null) }
    var isLoading by remember { mutableStateOf(chart != null) }
    var failure by remember { mutableStateOf<String?>(null) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(chart, language) {
        if (chart == null) {
            analysis = null
            failure = null
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        failure = null
        val outcome = withContext(Dispatchers.Default) {
            runCatching { SaptamsaAnalyzer.analyzeSaptamsa(chart, language) }
        }
        analysis = outcome.getOrNull()
        failure = outcome.exceptionOrNull()?.message
        isLoading = false
    }

    val tabs = listOf(
        TabItem(title = stringOf(StringKeySaptamsa.TAB_OVERVIEW, language)),
        TabItem(title = stringOf(StringKeySaptamsa.TAB_CHILDREN, language)),
        TabItem(title = stringOf(StringKeySaptamsa.TAB_FERTILITY, language)),
        TabItem(title = stringOf(StringKeySaptamsa.TAB_YOGAS, language))
    )

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringOf(StringKeySaptamsa.TITLE, language),
                subtitle = stringOf(StringKeySaptamsa.SUBTITLE, language),
                onBack = onBack
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { padding ->
        val result = analysis
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                isLoading -> CalculatingState(
                    label = stringOf(StringKeySaptamsa.ANALYZING_SAPTAMSA, language),
                    modifier = Modifier.padding(top = ScreenSpacing.SectionGap)
                )

                chart == null -> NeoVedicEmptyState(
                    title = stringOf(StringKeySaptamsa.NO_CHART_AVAILABLE, language),
                    subtitle = stringOf(StringKeyNative.LABEL_NO_CHART_SELECTED, language),
                    icon = Icons.Outlined.ChildCare
                )

                result == null -> NeoVedicEmptyState(
                    title = stringOf(StringKeySaptamsa.ERROR_ANALYZING, language),
                    subtitle = failure ?: stringOf(StringKeyUICommon.NO_DATA, language),
                    icon = Icons.Outlined.Warning
                )

                else -> {
                    ModernPillTabRow(
                        tabs = tabs,
                        selectedIndex = selectedTab,
                        onTabSelected = { selectedTab = it },
                        modifier = Modifier.padding(
                            horizontal = NeoVedicTokens.ScreenPadding,
                            vertical = NeoVedicTokens.SpaceXS
                        )
                    )
                    // Each tab owns its scroll position; sharing one would
                    // carry an offset from a long tab into a short one.
                    key(selectedTab) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = screenContentPadding(),
                            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                        ) {
                            when (selectedTab) {
                                0 -> overviewItems(result)
                                1 -> childrenItems(result.childIndications)
                                2 -> fertilityItems(result.fertilityAnalysis)
                                else -> yogaItems(result.santhanaYogas, result.challengingYogas)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- helpers

private fun stringOf(key: StringKeyInterface, language: Language): String =
    StringResources.get(key, language)

/** Analyzer strengths arrive on a 0..100 scale; scores arrive on 0..1. */
private fun fractionOf(value: Double, outOf: Double): Float =
    (value / outOf).toFloat().coerceIn(0f, 1f)

@Composable
private fun percentOf(fraction: Float): String =
    (fraction * 100f).roundToInt().localized() + "%"

@Composable
private fun toneForFraction(fraction: Float): Color = when {
    fraction >= 0.7f -> AppTheme.SuccessColor
    fraction >= 0.4f -> AppTheme.AccentGold
    else -> AppTheme.WarningColor
}

@Composable
private fun dignityLabel(dignity: VedicAstrologyUtils.PlanetaryDignity?, language: Language): String {
    val key: StringKeyInterface = when (dignity) {
        VedicAstrologyUtils.PlanetaryDignity.EXALTED -> StringKeyUICommon.EXALTED
        VedicAstrologyUtils.PlanetaryDignity.MOOLATRIKONA -> StringKeyUICommon.MOOLATRIKONA
        VedicAstrologyUtils.PlanetaryDignity.OWN_SIGN -> StringKeyUICommon.OWN_SIGN
        VedicAstrologyUtils.PlanetaryDignity.FRIEND_SIGN -> StringKeyUICommon.FRIEND_SIGN
        VedicAstrologyUtils.PlanetaryDignity.NEUTRAL_SIGN -> StringKeyUICommon.NEUTRAL_SIGN
        VedicAstrologyUtils.PlanetaryDignity.ENEMY_SIGN -> StringKeyUICommon.ENEMY_SIGN
        VedicAstrologyUtils.PlanetaryDignity.DEBILITATED -> StringKeyUICommon.DEBILITATED
        null -> StringKeyUICommon.NO_DATA
    }
    return stringOf(key, language)
}

@Composable
private fun planetList(planets: List<Planet>, language: Language): String {
    if (planets.isEmpty()) return stringOf(StringKeyUICommon.NO_DATA, language)
    return planets.joinToString(", ") { it.getLocalizedName(language) }
}

@Composable
private fun positionList(positions: List<PlanetPosition>, language: Language): String =
    planetList(positions.map { it.planet }, language)

/**
 * A labelled meter. The number sits beside the label on its own line so it
 * can never be typeset inside the bar or clipped by it.
 */
@Composable
private fun MeterRow(
    label: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KitFieldLabel(text = label, modifier = Modifier.weight(1f))
            Text(
                text = percentOf(fraction),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.End
            )
        }
        KitMeter(fraction = fraction, color = color)
    }
}

/** A titled list of bullets, emitted as its own card so nothing nests. */
@Composable
private fun BulletCard(
    title: String,
    lines: List<String>,
    icon: ImageVector,
    tone: Color
) {
    KitCard {
        KitCardHeader(
            title = title,
            badge = { KitIconBadge(icon = icon, color = tone) }
        )
        KitInnerDivider()
        lines.forEach { line ->
            KitBullet(text = line, markerColor = tone)
        }
    }
}

@Composable
private fun genderTone(gender: SaptamsaAnalyzer.ChildGender): Color = when (gender) {
    SaptamsaAnalyzer.ChildGender.MALE -> AppTheme.AccentTeal
    SaptamsaAnalyzer.ChildGender.FEMALE -> AppTheme.LifeAreaLove
    else -> AppTheme.TextMuted
}

@Composable
private fun relationshipTone(quality: SaptamsaAnalyzer.RelationshipQuality): Color = when (quality) {
    SaptamsaAnalyzer.RelationshipQuality.EXCELLENT -> AppTheme.SuccessColor
    SaptamsaAnalyzer.RelationshipQuality.GOOD -> AppTheme.SuccessColor
    SaptamsaAnalyzer.RelationshipQuality.MODERATE -> AppTheme.AccentGold
    SaptamsaAnalyzer.RelationshipQuality.CHALLENGING -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

// ---------------------------------------------------------------- overview

private fun LazyListScope.overviewItems(analysis: SaptamsaAnalysis) {
    item(key = "ov-estimate-label") {
        SectionLabel(title = stringOf(StringKeySaptamsa.ESTIMATED_CHILDREN, LocalLanguage.current))
    }
    item(key = "ov-estimate") {
        ChildCountCard(estimate = analysis.childCountEstimate, overallScore = analysis.overallScore)
    }
    item(key = "ov-chart-label") {
        SectionLabel(title = stringOf(StringKeySaptamsa.TITLE, LocalLanguage.current))
    }
    item(key = "ov-lagna") { D7LagnaCard(lagna = analysis.d7LagnaAnalysis) }
    item(key = "ov-fifth") { FifthHouseCard(fifth = analysis.fifthHouseAnalysis) }
    item(key = "ov-jupiter") { JupiterCard(jupiter = analysis.jupiterAnalysis) }

    if (analysis.keyInsights.isNotEmpty()) {
        item(key = "ov-insights-label") {
            SectionLabel(
                title = stringOf(StringKeyDosha.KEY_INSIGHTS, LocalLanguage.current),
                count = analysis.keyInsights.size
            )
        }
        item(key = "ov-insights") {
            BulletCard(
                title = stringOf(StringKeyDosha.KEY_INSIGHTS, LocalLanguage.current),
                lines = analysis.keyInsights,
                icon = Icons.Outlined.Star,
                tone = AppTheme.AccentGold
            )
        }
    }
    if (analysis.recommendations.isNotEmpty()) {
        item(key = "ov-recs") {
            BulletCard(
                title = stringOf(StringKeySaptamsa.RECOMMENDATIONS, LocalLanguage.current),
                lines = analysis.recommendations,
                icon = Icons.Outlined.TipsAndUpdates,
                tone = AppTheme.AccentTeal
            )
        }
    }
}

@Composable
private fun ChildCountCard(estimate: ChildCountFactors, overallScore: Double) {
    val language = LocalLanguage.current
    val range = StringResources.get(
        StringKeyUIExtra.SAP_RANGE,
        language,
        estimate.estimatedRange.first.localized(),
        estimate.estimatedRange.last.localized()
    )
    val unitKey: StringKeyInterface =
        if (estimate.estimatedRange.last == 1) StringKeySaptamsa.CHILD else StringKeySaptamsa.CHILDREN
    val fifthFraction = fractionOf(estimate.fifthLordStrength, 100.0)
    val jupiterFraction = fractionOf(estimate.jupiterStrength, 100.0)
    val overallFraction = fractionOf(overallScore, 100.0)

    KitCard {
        KitCardHeader(
            title = range + " " + stringOf(unitKey, language),
            meta = stringOf(StringKeySaptamsa.ESTIMATED_CHILDREN, language),
            badge = { KitIconBadge(icon = Icons.Outlined.ChildCare, color = AppTheme.AccentGold) }
        )
        KitInnerDivider()
        KitFieldLabel(text = stringOf(StringKeyUIExtra.SAP_COUNT_FACTORS, language))
        KitDataRow(
            label = stringOf(StringKeyUIExtra.SAP_PLANETS_IN_FIFTH_COUNT, language),
            value = estimate.fifthHousePlanets.localized()
        )
        KitDataRow(
            label = stringOf(StringKeyUIExtra.SAP_BENEFIC_INFLUENCE, language),
            value = estimate.beneficInfluence.localized()
        )
        KitDataRow(
            label = stringOf(StringKeyUIExtra.SAP_MALEFIC_INFLUENCE, language),
            value = estimate.maleficInfluence.localized()
        )
        MeterRow(
            label = stringOf(StringKeyUIExtra.SAP_FIFTH_LORD_STRENGTH, language),
            fraction = fifthFraction,
            color = toneForFraction(fifthFraction)
        )
        MeterRow(
            label = stringOf(StringKeyUIExtra.SAP_JUPITER_STRENGTH, language),
            fraction = jupiterFraction,
            color = toneForFraction(jupiterFraction)
        )
        MeterRow(
            label = stringOf(StringKeyUIExtra.SAP_OVERALL_PROGENY, language),
            fraction = overallFraction,
            color = toneForFraction(overallFraction)
        )
        estimate.modifyingFactors.forEach { factor ->
            KitBullet(text = stringOf(factor, language), markerColor = AppTheme.TextMuted)
        }
        KitNote(text = stringOf(StringKeyUIExtra.SAP_ESTIMATE_NOTE, language), icon = Icons.Outlined.Info)
    }
}

@Composable
private fun D7LagnaCard(lagna: D7LagnaAnalysis) {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(
            title = lagna.lagnaSign.getLocalizedName(language),
            meta = stringOf(StringKeySaptamsa.D7_LAGNA_TITLE, language),
            badge = { KitIconBadge(icon = Icons.Outlined.Public, color = AppTheme.AccentPrimary) }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringOf(StringKeySaptamsa.LAGNA_LORD, language),
            value = lagna.lagnaLord.getLocalizedName(language)
        )
        val lordPosition = lagna.lagnaLordPosition
        if (lordPosition != null) {
            KitDataRow(
                label = stringOf(StringKeySaptamsa.LORD_POSITION, language),
                value = lordPosition.sign.getLocalizedName(language)
            )
            KitDataRow(
                label = stringOf(StringKeyUIExtra.SAP_LORD_HOUSE, language),
                value = lordPosition.house.localized()
            )
        }
        KitDataRow(
            label = stringOf(StringKeyAnalysis.DIALOG_DIGNITY, language),
            value = dignityLabel(lagna.lagnaLordDignity, language)
        )
        if (lagna.planetsInLagna.isNotEmpty()) {
            KitDataRow(
                label = stringOf(StringKeyUIExtra.SAP_PLANETS_IN_LAGNA, language),
                value = positionList(lagna.planetsInLagna, language)
            )
        }
        if (lagna.interpretation.isNotBlank()) {
            KitBody(text = lagna.interpretation)
        }
        KitNote(
            text = stringOf(StringKeyUIExtra.SAP_APPROACH, language) + ": " +
                stringOf(lagna.approachToChildren, language),
            icon = Icons.Outlined.Favorite,
            tone = AppTheme.LifeAreaLove
        )
    }
}

@Composable
private fun FifthHouseCard(fifth: FifthHouseAnalysis) {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(
            title = fifth.fifthSign.getLocalizedName(language),
            meta = stringOf(StringKeySaptamsa.FIFTH_HOUSE_ANALYSIS, language),
            badge = { KitIconBadge(icon = Icons.Outlined.ChildCare, color = AppTheme.AccentGold) }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringOf(StringKeySaptamsa.LORD, language),
            value = fifth.fifthLord.getLocalizedName(language)
        )
        val lordPosition = fifth.fifthLordPosition
        if (lordPosition != null) {
            KitDataRow(
                label = stringOf(StringKeySaptamsa.LORD_POSITION, language),
                value = lordPosition.sign.getLocalizedName(language)
            )
            KitDataRow(
                label = stringOf(StringKeyUIExtra.SAP_LORD_HOUSE, language),
                value = lordPosition.house.localized()
            )
        }
        KitDataRow(
            label = stringOf(StringKeyAnalysis.DIALOG_DIGNITY, language),
            value = dignityLabel(fifth.fifthLordDignity, language)
        )
        if (fifth.planetsInFifth.isNotEmpty()) {
            KitDataRow(
                label = stringOf(StringKeySaptamsa.PLANETS_IN_FIFTH, language),
                value = positionList(fifth.planetsInFifth, language)
            )
        }
        if (fifth.aspectsOnFifth.isNotEmpty()) {
            KitDataRow(
                label = stringOf(StringKeyUIExtra.SAP_ASPECTS_ON_FIFTH, language),
                value = planetList(fifth.aspectsOnFifth, language)
            )
        }
        if (fifth.interpretation.isNotBlank()) {
            KitBody(text = fifth.interpretation)
        }
    }
}

@Composable
private fun JupiterCard(jupiter: JupiterAnalysis) {
    val language = LocalLanguage.current
    val fraction = fractionOf(jupiter.strength, 100.0)
    KitCard {
        KitCardHeader(
            title = stringOf(StringKeyUIExtra.SAP_PUTRAKARAKA, language),
            meta = stringOf(StringKeyUIExtra.SAP_JUPITER_SUBTITLE, language),
            badge = { KitIconBadge(icon = Icons.Outlined.Star, color = AppTheme.PlanetJupiter) }
        )
        KitInnerDivider()
        val position = jupiter.position
        if (position != null) {
            KitDataRow(
                label = stringOf(StringKeyUICommon.SIGN, language),
                value = position.sign.getLocalizedName(language)
            )
        }
        KitDataRow(
            label = stringOf(StringKeyUICommon.HOUSE, language),
            value = jupiter.house.localized()
        )
        KitDataRow(
            label = stringOf(StringKeyAnalysis.DIALOG_DIGNITY, language),
            value = dignityLabel(jupiter.dignity, language)
        )
        KitDataRow(
            label = stringOf(StringKey.PLANET_RETROGRADE, language),
            value = stringOf(
                if (jupiter.isRetrograde) StringKeyUICommon.YES else StringKeyUICommon.NO,
                language
            )
        )
        KitDataRow(
            label = stringOf(StringKeyAnalysis.CHART_LEGEND_COMBUST, language),
            value = stringOf(
                if (jupiter.isCombust) StringKeyUICommon.YES else StringKeyUICommon.NO,
                language
            ),
            valueColor = if (jupiter.isCombust) AppTheme.WarningColor else AppTheme.TextPrimary
        )
        if (jupiter.aspects.isNotEmpty()) {
            KitDataRow(
                label = stringOf(StringKey.TAB_ASPECTS, language),
                value = planetList(jupiter.aspects, language)
            )
        }
        MeterRow(
            label = stringOf(StringKeyUICommon.STRENGTH, language),
            fraction = fraction,
            color = toneForFraction(fraction)
        )
        if (jupiter.interpretation.isNotBlank()) {
            KitBody(text = jupiter.interpretation)
        }
    }
}

// ---------------------------------------------------------------- children

private fun LazyListScope.childrenItems(indications: List<ChildIndication>) {
    item(key = "ch-label") {
        SectionLabel(
            title = stringOf(StringKeySaptamsa.INDIVIDUAL_CHILD_INDICATIONS, LocalLanguage.current),
            count = indications.size
        )
    }
    if (indications.isEmpty()) {
        item(key = "ch-empty") {
            val language = LocalLanguage.current
            KitCard {
                KitNote(
                    text = stringOf(StringKeySaptamsa.EMPTY_CHILD_INDICATIONS, language),
                    icon = Icons.Outlined.Info
                )
            }
        }
        return
    }
    item(key = "ch-intro") {
        val language = LocalLanguage.current
        KitCard {
            KitBody(text = stringOf(StringKeySaptamsa.CHILD_CHARACTERISTICS_DESC, language))
        }
    }
    itemsIndexed(
        items = indications,
        key = { index, indication -> "ch-" + index + "-" + indication.indicatingPlanet.name }
    ) { index, indication ->
        ChildCard(indication = indication, fallbackOrder = index + 1)
    }
}

@Composable
private fun ChildCard(indication: ChildIndication, fallbackOrder: Int) {
    val language = LocalLanguage.current
    val order = if (indication.orderNumber > 0) indication.orderNumber else fallbackOrder
    val tone = genderTone(indication.gender)
    val qualityTone = relationshipTone(indication.relationshipQuality)
    val confidence = indication.genderConfidence.toFloat().coerceIn(0f, 1f)

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKeySaptamsa.CHILD_NUMBER, language, order),
            meta = stringOf(indication.gender.key, language),
            badge = { KitBadge(text = order.localized(), color = tone) },
            status = {
                StatusLine(
                    label = stringOf(indication.relationshipQuality.key, language),
                    color = qualityTone
                )
            }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringOf(StringKeySaptamsa.SIGNIFICATOR, language),
            value = indication.indicatingPlanet.getLocalizedName(language)
        )
        KitDataRow(
            label = stringOf(StringKeyUIExtra.SAP_BIRTH_ORDER, language),
            value = order.localized()
        )
        MeterRow(
            label = stringOf(StringKeyUIExtra.SAP_CONFIDENCE, language),
            fraction = confidence,
            color = tone
        )
        MeterRow(
            label = stringOf(StringKeySaptamsa.RELATIONSHIP, language),
            fraction = fractionOf(indication.relationshipQuality.score.toDouble(), 100.0),
            color = qualityTone
        )
        if (indication.characteristics.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(text = stringOf(StringKeyUICommon.CHARACTERISTICS, language))
            indication.characteristics.forEach { trait ->
                KitBullet(text = stringOf(trait, language), markerColor = tone)
            }
        }
        if (indication.timingIndicators.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(text = stringOf(StringKeySaptamsa.TIMING_INDICATORS, language))
            indication.timingIndicators.forEach { timing ->
                KitBullet(text = timing, icon = Icons.Outlined.Schedule, markerColor = AppTheme.TextMuted)
            }
        }
        if (indication.careerIndications.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(text = stringOf(StringKeySaptamsa.CAREER_INDICATIONS, language))
            indication.careerIndications.forEach { career ->
                KitBullet(
                    text = stringOf(career, language),
                    icon = Icons.Outlined.Work,
                    markerColor = AppTheme.AccentTeal
                )
            }
        }
        if (indication.healthIndications.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(text = stringOf(StringKeySaptamsa.HEALTH_INDICATIONS, language))
            indication.healthIndications.forEach { health ->
                KitBullet(
                    text = stringOf(health, language),
                    icon = Icons.Outlined.HealthAndSafety,
                    markerColor = AppTheme.AccentGold
                )
            }
        }
    }
}

// --------------------------------------------------------------- fertility

private fun LazyListScope.fertilityItems(fertility: FertilityAnalysis) {
    item(key = "fe-label") {
        SectionLabel(title = stringOf(StringKeySaptamsa.FERTILITY_ANALYSIS, LocalLanguage.current))
    }
    item(key = "fe-overview") { FertilityCard(fertility = fertility) }

    if (fertility.supportingFactors.isNotEmpty()) {
        item(key = "fe-support") {
            val language = LocalLanguage.current
            BulletCard(
                title = stringOf(StringKeyUIExtra.SAP_SUPPORTING_FACTORS, language),
                lines = fertility.supportingFactors.map { stringOf(it, language) },
                icon = Icons.Outlined.Star,
                tone = AppTheme.SuccessColor
            )
        }
    }
    if (fertility.challengingFactors.isNotEmpty()) {
        item(key = "fe-challenge") {
            val language = LocalLanguage.current
            BulletCard(
                title = stringOf(StringKeyUIExtra.SAP_CHALLENGING_FACTORS, language),
                lines = fertility.challengingFactors.map { stringOf(it, language) },
                icon = Icons.Outlined.Warning,
                tone = AppTheme.WarningColor
            )
        }
    }

    item(key = "fe-periods-label") {
        SectionLabel(
            title = stringOf(StringKeySaptamsa.FAVORABLE_PERIODS, LocalLanguage.current),
            count = fertility.timingForConception.size
        )
    }
    if (fertility.timingForConception.isEmpty()) {
        item(key = "fe-periods-empty") {
            KitCard {
                KitNote(
                    text = stringOf(StringKeyUIExtra.SAP_NO_PERIODS, LocalLanguage.current),
                    icon = Icons.Outlined.Info
                )
            }
        }
    } else {
        items(
            items = fertility.timingForConception,
            key = { timing -> "fe-period-" + timing.dashaLord.name }
        ) { timing ->
            ConceptionCard(timing = timing)
        }
    }

    if (fertility.remedies.isNotEmpty()) {
        item(key = "fe-remedies") {
            val language = LocalLanguage.current
            BulletCard(
                title = stringOf(StringKeySaptamsa.RECOMMENDATIONS, language),
                lines = fertility.remedies.map { stringOf(it, language) },
                icon = Icons.Outlined.TipsAndUpdates,
                tone = AppTheme.AccentTeal
            )
        }
    }
    item(key = "fe-note") {
        KitCard {
            KitNote(
                text = stringOf(StringKeyUIExtra.SAP_FERTILITY_NOTE, LocalLanguage.current),
                icon = Icons.Outlined.Info
            )
        }
    }
}

@Composable
private fun FertilityCard(fertility: FertilityAnalysis) {
    val language = LocalLanguage.current
    val overall = fertility.overallScore.toFloat().coerceIn(0f, 1f)
    val tone = toneForFraction(overall)
    KitCard {
        KitCardHeader(
            title = stringOf(fertility.fertilityStatus.key, language),
            meta = stringOf(StringKeySaptamsa.OVERALL_FERTILITY_SCORE, language),
            badge = { KitIconBadge(icon = Icons.Outlined.Favorite, color = tone) }
        )
        KitInnerDivider()
        MeterRow(
            label = stringOf(StringKeySaptamsa.OVERALL_FERTILITY_SCORE, language),
            fraction = overall,
            color = tone
        )
        val fifth = fertility.fifthHouseScore.toFloat().coerceIn(0f, 1f)
        MeterRow(
            label = stringOf(StringKeySaptamsa.FIFTH_HOUSE, language),
            fraction = fifth,
            color = toneForFraction(fifth)
        )
        val jupiter = fertility.jupiterScore.toFloat().coerceIn(0f, 1f)
        MeterRow(
            label = stringOf(StringKeySaptamsa.JUPITER, language),
            fraction = jupiter,
            color = toneForFraction(jupiter)
        )
        val moon = fertility.moonScore.toFloat().coerceIn(0f, 1f)
        MeterRow(
            label = stringOf(StringKey.PLANET_MOON, language),
            fraction = moon,
            color = toneForFraction(moon)
        )
        KitBody(text = stringOf(StringKeySaptamsa.FERTILITY_SUBTITLE, language))
    }
}

@Composable
private fun ConceptionCard(timing: ConceptionTiming) {
    val language = LocalLanguage.current
    val fraction = timing.favorabilityScore.toFloat().coerceIn(0f, 1f)
    val tone = toneForFraction(fraction)
    KitCard {
        KitCardHeader(
            title = timing.dashaLord.getLocalizedName(language),
            meta = stringOf(StringKeyUIExtra.SAP_DASHA_PERIOD, language),
            badge = { KitIconBadge(icon = Icons.Outlined.CalendarMonth, color = tone) }
        )
        KitInnerDivider()
        MeterRow(
            label = stringOf(StringKeyUIExtra.SAP_FAVOURABILITY, language),
            fraction = fraction,
            color = tone
        )
        if (timing.recommendation.isNotBlank()) {
            KitBody(text = timing.recommendation)
        }
    }
}

// ------------------------------------------------------------------- yogas

private fun LazyListScope.yogaItems(
    yogas: List<SanthanaYoga>,
    challenges: List<StringKeyInterface>
) {
    item(key = "yo-label") {
        SectionLabel(
            title = stringOf(StringKeySaptamsa.SANTHANA_YOGAS, LocalLanguage.current),
            count = yogas.size
        )
    }
    if (yogas.isEmpty()) {
        item(key = "yo-empty") {
            KitCard {
                KitNote(
                    text = stringOf(StringKeySaptamsa.EMPTY_SANTHANA_YOGAS, LocalLanguage.current),
                    icon = Icons.Outlined.Info
                )
            }
        }
    } else {
        items(items = yogas, key = { yoga -> "yo-" + yoga.nameKey.name }) { yoga ->
            SanthanaCard(yoga = yoga)
        }
    }

    item(key = "yo-challenge-label") {
        SectionLabel(
            title = stringOf(StringKeySaptamsa.CHALLENGING_YOGAS, LocalLanguage.current),
            count = challenges.size
        )
    }
    item(key = "yo-challenge") {
        val language = LocalLanguage.current
        KitCard {
            if (challenges.isEmpty()) {
                KitNote(
                    text = stringOf(StringKeyUIExtra.SAP_NO_CHALLENGES, language),
                    icon = Icons.Outlined.Info
                )
            } else {
                KitBody(text = stringOf(StringKeySaptamsa.CHALLENGING_YOGAS_SUBTITLE, language))
                KitInnerDivider()
                challenges.forEach { challenge ->
                    KitBullet(
                        text = stringOf(challenge, language),
                        icon = Icons.Outlined.Warning,
                        markerColor = AppTheme.WarningColor
                    )
                }
            }
        }
    }
}

@Composable
private fun SanthanaCard(yoga: SanthanaYoga) {
    val language = LocalLanguage.current
    val fraction = fractionOf(yoga.strength, 100.0)
    KitCard {
        KitCardHeader(
            title = stringOf(yoga.nameKey, language),
            meta = stringOf(yoga.sanskritKey, language),
            badge = { KitIconBadge(icon = Icons.Outlined.Star, color = AppTheme.SuccessColor) },
            status = {
                StatusLine(
                    label = stringOf(StringKeySaptamsa.YOGA_POSITIVE, language),
                    color = AppTheme.SuccessColor
                )
            }
        )
        KitInnerDivider()
        if (yoga.involvedPlanets.isNotEmpty()) {
            KitDataRow(
                label = stringOf(StringKeyUIExtra.SAP_PLANETS_INVOLVED, language),
                value = planetList(yoga.involvedPlanets, language)
            )
        }
        MeterRow(
            label = stringOf(StringKeyUICommon.STRENGTH, language),
            fraction = fraction,
            color = toneForFraction(fraction)
        )
        KitBody(text = stringOf(yoga.effectKey, language))
    }
}

