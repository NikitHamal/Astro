package com.jyotish.sakha.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyRemedy
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.AreaInfluence
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.AspectType
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.FactorInfluence
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.LifeArea
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.LordStrength
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.OverallStrength
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.PeriodNature
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.RemedyCategory
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.RemedyPriority
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.TransitSignificance
import com.jyotish.sakha.ephemeris.BhriguBinduCalculator.TransitType
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.ui.components.common.ChipFlowRow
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
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.util.TimezoneSanitizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Bhrigu Bindu — the Rahu/Moon midpoint used in Bhrigu Nandi Nadi to time
 * karmic events.
 *
 * Rebuilt by hand. What was wrong with the previous screen:
 *
 *  * **Every tab was one `item { }`** inside a single `LazyColumn`, and each
 *    tab then wrapped its whole body in `Column(Modifier.padding(16.dp))`.
 *    Nothing virtualised, and the list's own `contentPadding` fought the
 *    column's. Content now enters the list as real items under one
 *    `screenContentPadding()`.
 *  * **Sixty `MaterialTheme.typography` styles** in a screen whose type scale
 *    is `NeoVedicFontSizes` + Cormorant/Space Grotesk. The two never agreed on
 *    size, weight or line height, which is where most of the cramped text came
 *    from.
 *  * **Four `planet.symbol` glyph discs.** `Planet.symbol` is an astronomy
 *    codepoint with no coverage in Poppins, Cinzel or Space Grotesk, so
 *    Android fell back per glyph and drew whatever it found — the same class of
 *    bug as the "ij" lagna. Planets are named, with a coloured `KitIconBadge`.
 *  * **Three `softWrap = false` verdict chips** ("Conjunction", the priority
 *    word, the area-influence word) plus four `maxLines = 1` and two
 *    `maxLines = 2` clamps. Nothing in the screen clamps now; verdicts are
 *    `StatusLine`s on their own baseline.
 *  * **A `SpaceEvenly` pair of stacked icon chips** for sign and house, with
 *    the sign name under a 40dp disc in `labelSmall`; and eight
 *    `SpaceBetween` rows whose two halves grew into each other. All are
 *    `KitDataRow`s.
 *  * **A 120dp radial-gradient circle with a hardcoded `32.sp` number inside
 *    it.** The degree figure is a header value now.
 *  * **Hardcoded English in the Nepali build:** `"%.2f° from BB"`, `"Health"`,
 *    `"Family/Domestic"`, `"Education"`, `"Foreign Connections"`, `"Aspect"`,
 *    `upcomingTransit.transitType.name`, `remedy.category.name.replace("_"," ")`,
 *    `remedy.priority.name`, and both paragraphs of the info dialog — which
 *    existed as `BHRIGU_BINDU_ABOUT_DESC` all along.
 *  * **A wrong string.** `getAreaInfluenceName` mapped NEUTRAL to
 *    `TRANSIT_OVERVIEW`, so a neutral life area was labelled "Transit
 *    Overview". `AreaInfluence` has five values and the old mapping collapsed
 *    them to three.
 *  * **`OverallStrength.CHALLENGING` and `DIFFICULT` both read "Weak"**, even
 *    though `BHRIGU_BINDU_CHALLENGING` and `BHRIGU_BINDU_DIFFICULT` exist.
 *  * **Dropped data.** `aspectingPlanets.take(5)` and
 *    `currentTransits.take(6)` discarded the rest. Never rendered at all:
 *    `transitAnalysis.significantPeriods` (an entire list, with dates, nature
 *    and triggering planet), `upcomingTransit.significance`,
 *    `strengthAssessment.lordStrength`, `nakshatraLordStrength`,
 *    `transit.aspectType`, `transit.longitude`, `remedy.timing`, and the
 *    unlabelled `String.format("%.1f", …)` benefic/malefic figures.
 *  * Counts, degrees and percentages were in Arabic digits regardless of
 *    language; they go through `localized()` now.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BhriguBinduScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.BHRIGU_BINDU_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = currentLanguage()
    val context = LocalContext.current
    var showInfoDialog by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val analysisDate = remember(chart) {
        val zoneId = TimezoneSanitizer.resolveZoneIdOrNull(chart.birthData.timezone) ?: ZoneOffset.UTC
        LocalDate.now(zoneId)
    }

    val analysis = remember(chart, analysisDate, context) {
        runCatching {
            val zoneId = TimezoneSanitizer.resolveZoneIdOrNull(chart.birthData.timezone) ?: ZoneOffset.UTC
            val transitBirthData = BirthData(
                name = chart.birthData.name,
                dateTime = LocalDateTime.of(analysisDate, LocalTime.NOON),
                latitude = chart.birthData.latitude,
                longitude = chart.birthData.longitude,
                timezone = zoneId.id,
                location = chart.birthData.location
            )
            val transitPositions = runCatching {
                SwissEphemerisEngine.getInstance(context)
                    .calculateVedicChart(transitBirthData)
                    .planetPositions
            }.getOrNull()
            BhriguBinduCalculator.analyzeBhriguBindu(
                chart = chart,
                currentDate = analysisDate,
                currentTransitPositions = transitPositions
            )
        }.getOrNull()
    }

    if (analysis == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.BHRIGU_BINDU_TITLE),
            message = stringResource(StringKeyDosha.BHRIGU_BINDU_CALC_ERROR),
            onBack = onBack
        )
        return
    }

    val tabs = listOf(
        TabItem(title = stringResource(StringKeyMatch.TAB_OVERVIEW), accentColor = AppTheme.AccentGold),
        TabItem(title = stringResource(StringKeyMatch.TAB_ANALYSIS), accentColor = AppTheme.AccentTeal),
        TabItem(title = stringResource(StringKeyDosha.BHRIGU_BINDU_TRANSITS), accentColor = AppTheme.AccentPrimary),
        TabItem(title = stringResource(StringKeyDosha.BHRIGU_BINDU_REMEDIES), accentColor = AppTheme.AccentPrimary)
    )

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.BHRIGU_BINDU_TITLE),
                subtitle = chart.birthData.name,
                onBack = onBack,
                actionIcon = Icons.Outlined.Info,
                onAction = { showInfoDialog = true }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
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
                    0 -> bbOverviewTab(analysis, language)
                    1 -> bbAnalysisTab(analysis, language)
                    2 -> bbTransitsTab(analysis, language)
                    else -> bbRemediesTab(analysis)
                }
            }
        }
    }

    if (showInfoDialog) {
        BhriguBinduInfoDialog(onDismiss = { showInfoDialog = false })
    }
}

// ---------------------------------------------------------------------------
// Overview
// ---------------------------------------------------------------------------

private fun LazyListScope.bbOverviewTab(
    analysis: BhriguBinduCalculator.BhriguBinduAnalysis,
    language: Language
) {
    item(key = "ov-point") { BBPointCard(analysis, language) }
    item(key = "ov-strength") { BBStrengthCard(analysis.strengthAssessment) }
    item(key = "ov-lords") { BBLordsCard(analysis, language) }
    if (analysis.conjunctPlanets.isNotEmpty()) {
        item(key = "ov-conjunct") { BBConjunctCard(analysis.conjunctPlanets, language) }
    }
}

/**
 * The point itself. Replaces the 120dp gradient disc: the degree is the title,
 * and the sign, house, nakshatra, pada and the Rahu/Moon halves of the
 * midpoint — previously only visible inside a one-line formula string — are
 * plain rows.
 */
@Composable
private fun BBPointCard(
    analysis: BhriguBinduCalculator.BhriguBinduAnalysis,
    language: Language
) {
    KitCard(
        background = AppTheme.AccentGold.copy(alpha = 0.07f),
        border = AppTheme.AccentGold.copy(alpha = 0.30f)
    ) {
        KitCardHeader(
            title = degreeText(analysis.bhriguBindu),
            meta = stringResource(StringKeyDosha.BHRIGU_BINDU_LONGITUDE),
            badge = { KitIconBadge(icon = Icons.Outlined.Explore, color = AppTheme.AccentGold, size = 52.dp) },
            status = {
                StatusLine(
                    label = stringResource(StringKeyDosha.BB_DESTINY_POINT),
                    color = AppTheme.AccentGold,
                    detail = analysis.bhriguBinduSign.getLocalizedName(language)
                )
            }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyDosha.BHRIGU_BINDU_SIGN),
            value = analysis.bhriguBinduSign.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.BHRIGU_BINDU_HOUSE),
            value = analysis.bhriguBinduHouse.localized()
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.BHRIGU_BINDU_NAKSHATRA),
            value = analysis.bhriguBinduNakshatra.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.BHRIGU_BINDU_PADA),
            value = analysis.bhriguBinduPada.localized()
        )
        KitInnerDivider()
        KitFieldLabel(stringResource(StringKeyDosha.BHRIGU_BINDU_CALCULATION))
        KitDataRow(
            label = stringResource(StringKeyDosha.BHRIGU_BINDU_RAHU_POSITION),
            value = degreeText(analysis.rahuLongitude)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.BHRIGU_BINDU_MOON_POSITION),
            value = degreeText(analysis.moonLongitude)
        )
        KitNote(
            text = stringResource(StringKeyDosha.BB_MIDPOINT_NOTE),
            icon = Icons.Outlined.Info
        )
    }
}

/**
 * Strength. The old card put the verdict word next to a 48dp trend icon under
 * `SpaceBetween`, then two unlabelled `String.format("%.1f", …)` figures with a
 * tiny filled circle beside each. Both lord strengths were computed and never
 * shown.
 */
@Composable
private fun BBStrengthCard(assessment: BhriguBinduCalculator.StrengthAssessment) {
    val tone = strengthColor(assessment.overallStrength)
    val benefic = assessment.beneficInfluence.coerceAtLeast(0.0)
    val malefic = assessment.maleficInfluence.coerceAtLeast(0.0)
    val scale = maxOf(benefic, malefic, 1.0)

    KitCard(
        background = tone.copy(alpha = 0.07f),
        border = tone.copy(alpha = 0.30f)
    ) {
        KitCardHeader(
            title = strengthName(assessment.overallStrength),
            meta = stringResource(StringKeyDosha.BHRIGU_BINDU_STRENGTH),
            badge = { KitIconBadge(icon = strengthIcon(assessment.overallStrength), color = tone, size = 52.dp) }
        )
        KitInnerDivider()
        BBMeterRow(
            label = stringResource(StringKeyDosha.BB_BENEFIC_INFLUENCE),
            value = scoreText(benefic),
            fraction = (benefic / scale).toFloat(),
            color = AppTheme.SuccessColor
        )
        BBMeterRow(
            label = stringResource(StringKeyDosha.BB_MALEFIC_INFLUENCE),
            value = scoreText(malefic),
            fraction = (malefic / scale).toFloat(),
            color = AppTheme.WarningColor
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyDosha.BB_SIGN_LORD_STRENGTH),
            value = lordStrengthName(assessment.lordStrength),
            valueColor = lordStrengthColor(assessment.lordStrength)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.BB_NAKSHATRA_LORD_STRENGTH),
            value = lordStrengthName(assessment.nakshatraLordStrength),
            valueColor = lordStrengthColor(assessment.nakshatraLordStrength)
        )
    }
}

@Composable
private fun BBLordsCard(
    analysis: BhriguBinduCalculator.BhriguBinduAnalysis,
    language: Language
) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAnalysis.LORDS),
            badge = { KitIconBadge(icon = Icons.Outlined.Explore, color = AppTheme.AccentPrimary) }
        )
        KitInnerDivider()
        BBPlanetRow(
            label = stringResource(StringKeyDosha.BHRIGU_BINDU_LORD),
            planet = analysis.bhriguBinduLord,
            language = language
        )
        BBPlanetRow(
            label = stringResource(StringKeyDosha.BHRIGU_BINDU_NAKSHATRA_LORD),
            planet = analysis.nakshatraLord,
            language = language
        )
    }
}

@Composable
private fun BBConjunctCard(planets: List<Planet>, language: Language) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.BHRIGU_BINDU_CONJUNCTIONS),
            meta = planets.size.localized(),
            badge = { KitIconBadge(icon = Icons.Outlined.Explore, color = AppTheme.AccentGold) }
        )
        // Each planet used to be a full-width chip stacked with a manual
        // 8dp Spacer; a flow row fits them on as few lines as they need.
        ChipFlowRow {
            planets.forEach { planet ->
                BBPlanetChip(planet = planet, language = language)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Analysis
// ---------------------------------------------------------------------------

private fun LazyListScope.bbAnalysisTab(
    analysis: BhriguBinduCalculator.BhriguBinduAnalysis,
    language: Language
) {
    val interpretation = analysis.interpretation
    val factors = analysis.strengthAssessment.factors

    item(key = "an-meaning") { BBProseCard(analysis, language) }

    if (factors.isNotEmpty()) {
        item(key = "an-factors-label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.STRENGTH_FACTORS),
                count = factors.size
            )
        }
        items(factors.size, key = { "an-factor-$it" }) { index ->
            BBFactorCard(factors[index])
        }
    }

    if (interpretation.lifeAreas.isNotEmpty()) {
        item(key = "an-areas-label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.BHRIGU_BINDU_LIFE_AREAS),
                count = interpretation.lifeAreas.size
            )
        }
        items(interpretation.lifeAreas.size, key = { "an-area-$it" }) { index ->
            BBLifeAreaCard(interpretation.lifeAreas[index])
        }
    }

    item(key = "an-aspects-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.BHRIGU_BINDU_ASPECTS),
            count = analysis.aspectingPlanets.size
        )
    }
    if (analysis.aspectingPlanets.isEmpty()) {
        item(key = "an-aspects-empty") {
            BBEmptyCard(
                icon = Icons.Outlined.Explore,
                text = stringResource(StringKeyDosha.BB_NO_ASPECTS)
            )
        }
    } else {
        // The old screen ran `.take(5)` here and gave no sign that anything
        // had been cut. Every aspect is listed.
        items(analysis.aspectingPlanets.size, key = { "an-aspect-$it" }) { index ->
            BBAspectCard(analysis.aspectingPlanets[index], language)
        }
    }
}

@Composable
private fun BBProseCard(
    analysis: BhriguBinduCalculator.BhriguBinduAnalysis,
    language: Language
) {
    val interpretation = analysis.interpretation
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.POSITION_INTERPRETATION),
            meta = analysis.bhriguBinduSign.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.Lightbulb, color = AppTheme.AccentGold) }
        )
        KitBody(interpretation.generalMeaning)
        KitInnerDivider()
        KitFieldLabel(stringResource(StringKeyDosha.BHRIGU_BINDU_KARMIC_SIGNIFICANCE))
        KitBody(interpretation.karmicSignificance)
    }
}

/**
 * A strength factor. Previously the description sat behind a tap on a card
 * whose only affordance was a rotating chevron with no label, and the
 * influence word was a coloured pill on the title row — the title clamped to
 * one line to make room for it. Title, influence and description now stack.
 */
@Composable
private fun BBFactorCard(factor: BhriguBinduCalculator.StrengthFactor) {
    var expanded by rememberSaveable(factor.factor) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "bb-factor-chevron"
    )
    val tone = factorColor(factor.influence)

    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = factor.factor,
            badge = { KitIconBadge(icon = factorIcon(factor.influence), color = tone) },
            status = { StatusLine(label = factorName(factor.influence), color = tone) },
            trailing = { BBChevron(rotation) }
        )
        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitBody(factor.description)
        }
    }
}

@Composable
private fun BBLifeAreaCard(area: BhriguBinduCalculator.LifeAreaInfluence) {
    var expanded by rememberSaveable(area.area.name) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "bb-area-chevron"
    )
    val tone = areaInfluenceColor(area.influence)

    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = lifeAreaName(area.area),
            badge = { KitIconBadge(icon = lifeAreaIcon(area.area), color = tone) },
            // Was a `softWrap = false` chip beside the title, which is how
            // "Needs Attention" ended up clipped mid-word.
            status = { StatusLine(label = areaInfluenceName(area.influence), color = tone) },
            trailing = { BBChevron(rotation) }
        )
        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitBody(area.description)
        }
    }
}

/**
 * An aspecting planet. `aspectStrength` used to render as a bare percentage
 * with no label; whether the aspect was applying or separating was shown only
 * when applying, so a separating aspect looked like missing data.
 */
@Composable
private fun BBAspectCard(
    aspect: BhriguBinduCalculator.AspectingPlanet,
    language: Language
) {
    val tone = aspectColor(aspect.aspectType)
    val fraction = (aspect.aspectStrength / 100.0).coerceIn(0.0, 1.0).toFloat()

    KitCard {
        KitCardHeader(
            title = aspect.planet.getLocalizedName(language),
            meta = aspectName(aspect.aspectType),
            badge = { KitIconBadge(icon = Icons.Outlined.Explore, color = AppTheme.getPlanetColor(aspect.planet)) },
            status = {
                StatusLine(
                    label = if (aspect.isApplying) {
                        stringResource(StringKeyDosha.APPLYING)
                    } else {
                        stringResource(StringKeyDosha.BB_SEPARATING)
                    },
                    color = if (aspect.isApplying) AppTheme.AccentGold else AppTheme.TextMuted
                )
            }
        )
        KitInnerDivider()
        BBMeterRow(
            label = stringResource(StringKeyDosha.BB_ASPECT_STRENGTH),
            value = percentText(aspect.aspectStrength.toInt()),
            fraction = fraction,
            color = tone
        )
    }
}

// ---------------------------------------------------------------------------
// Transits
// ---------------------------------------------------------------------------

private fun LazyListScope.bbTransitsTab(
    analysis: BhriguBinduCalculator.BhriguBinduAnalysis,
    language: Language
) {
    val transits = analysis.transitAnalysis
    if (transits == null) {
        item(key = "tr-none") {
            BBEmptyCard(
                icon = Icons.Outlined.CalendarMonth,
                text = stringResource(StringKeyDosha.BHRIGU_BINDU_TRANSIT_NOT_AVAILABLE)
            )
        }
        return
    }

    item(key = "tr-note") {
        KitNote(
            text = stringResource(StringKeyDosha.TRANSIT_TIMING_DESC),
            icon = Icons.Outlined.Info
        )
    }

    if (transits.currentTransits.isNotEmpty()) {
        item(key = "tr-cur-label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.CURRENT_PLANETARY_POSITIONS),
                count = transits.currentTransits.size
            )
        }
        // `.take(6)` used to hide the tail of this list.
        items(transits.currentTransits.size, key = { "tr-cur-$it" }) { index ->
            BBTransitCard(transits.currentTransits[index], language)
        }
    }

    item(key = "tr-up-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.UPCOMING_TRANSITS),
            count = transits.upcomingTransits.size
        )
    }
    if (transits.upcomingTransits.isEmpty()) {
        item(key = "tr-up-empty") {
            BBEmptyCard(
                icon = Icons.Outlined.CalendarMonth,
                text = stringResource(StringKeyDosha.BB_NO_UPCOMING)
            )
        }
    } else {
        items(transits.upcomingTransits.size, key = { "tr-up-$it" }) { index ->
            BBUpcomingCard(transits.upcomingTransits[index], language)
        }
    }

    // Never rendered before: the calculator returns these and the screen
    // dropped the whole list on the floor.
    item(key = "tr-per-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.BB_SIGNIFICANT_PERIODS),
            count = transits.significantPeriods.size
        )
    }
    if (transits.significantPeriods.isEmpty()) {
        item(key = "tr-per-empty") {
            BBEmptyCard(
                icon = Icons.Outlined.CalendarMonth,
                text = stringResource(StringKeyDosha.BB_NO_SIGNIFICANT_PERIODS)
            )
        }
    } else {
        items(transits.significantPeriods.size, key = { "tr-per-$it" }) { index ->
            BBPeriodCard(transits.significantPeriods[index], language)
        }
    }
}

/**
 * A transiting planet. The old card showed the planet glyph, a `maxLines = 1`
 * name, a `softWrap = false` "Conjunction" chip and a `maxLines = 2` effect
 * line — and never showed the aspect type or the transit longitude it had
 * already computed.
 */
@Composable
private fun BBTransitCard(
    transit: BhriguBinduCalculator.TransitingPlanet,
    language: Language
) {
    val tone = if (transit.isConjunct) AppTheme.AccentGold else AppTheme.TextMuted
    val conjunctLabel = stringResource(StringKeyDosha.BB_CONJUNCT_POINT)
    val status: (@Composable () -> Unit)? = if (transit.isConjunct) {
        { StatusLine(label = conjunctLabel, color = tone) }
    } else {
        null
    }
    KitCard {
        KitCardHeader(
            title = transit.planet.getLocalizedName(language),
            meta = degreeText(transit.longitude),
            badge = { KitIconBadge(icon = Icons.Outlined.Explore, color = AppTheme.getPlanetColor(transit.planet)) },
            status = status
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyDosha.BB_DISTANCE_FROM_POINT),
            value = degreeText(transit.distanceFromBB)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.BB_TRANSIT_LONGITUDE),
            value = degreeText(transit.longitude)
        )
        transit.aspectType?.let { aspect ->
            KitDataRow(
                label = stringResource(StringKeyDosha.BB_TRANSIT_ASPECT),
                value = aspectName(aspect),
                valueColor = aspectColor(aspect)
            )
        }
        if (transit.effectDescription.isNotBlank()) {
            KitBody(transit.effectDescription)
        }
    }
}

/**
 * An upcoming transit. `significance` was computed and never displayed, and
 * the transit type printed as the raw enum name — "ENTERING_SIGN" — in both
 * languages.
 */
@Composable
private fun BBUpcomingCard(
    transit: BhriguBinduCalculator.UpcomingTransit,
    language: Language
) {
    val tone = significanceColor(transit.significance)
    KitCard {
        KitCardHeader(
            title = transit.planet.getLocalizedName(language),
            meta = transitTypeName(transit.transitType),
            badge = { KitIconBadge(icon = Icons.Outlined.CalendarMonth, color = tone) },
            status = { StatusLine(label = significanceName(transit.significance), color = tone) }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyDosha.BB_ESTIMATED_DATE),
            value = formatDate(transit.estimatedDate, language)
        )
    }
}

@Composable
private fun BBPeriodCard(
    period: BhriguBinduCalculator.SignificantPeriod,
    language: Language
) {
    val tone = periodColor(period.nature)
    KitCard(
        background = tone.copy(alpha = 0.06f),
        border = tone.copy(alpha = 0.26f)
    ) {
        KitCardHeader(
            title = periodName(period.nature),
            meta = formatDateRange(period.startDate, period.endDate, language),
            badge = { KitIconBadge(icon = Icons.Outlined.CalendarMonth, color = tone) }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyDosha.BB_TRIGGERED_BY),
            value = period.triggeringPlanet.getLocalizedName(language),
            valueColor = AppTheme.getPlanetColor(period.triggeringPlanet)
        )
        if (period.description.isNotBlank()) {
            KitBody(period.description)
        }
    }
}

// ---------------------------------------------------------------------------
// Remedies
// ---------------------------------------------------------------------------

private fun LazyListScope.bbRemediesTab(
    analysis: BhriguBinduCalculator.BhriguBinduAnalysis
) {
    val interpretation = analysis.interpretation

    if (interpretation.recommendations.isNotEmpty()) {
        item(key = "rm-rec") {
            KitCard {
                KitCardHeader(
                    title = stringResource(StringKeyDosha.BHRIGU_BINDU_RECOMMENDATIONS),
                    meta = interpretation.recommendations.size.localized(),
                    badge = { KitIconBadge(icon = Icons.Outlined.Lightbulb, color = AppTheme.AccentGold) }
                )
                // Each recommendation used to be its own card with a leading
                // check icon in a fixed 32dp box, so a two-line item pushed
                // the icon off its own baseline.
                interpretation.recommendations.forEach { recommendation ->
                    KitBullet(text = recommendation, icon = Icons.Outlined.CheckCircle)
                }
            }
        }
    }

    if (interpretation.auspiciousDays.isNotEmpty()) {
        item(key = "rm-days") {
            KitCard {
                KitCardHeader(
                    title = stringResource(StringKeyDosha.BHRIGU_BINDU_AUSPICIOUS_DAYS),
                    meta = interpretation.auspiciousDays.size.localized(),
                    badge = { KitIconBadge(icon = Icons.Outlined.CalendarMonth, color = AppTheme.AccentTeal) }
                )
                ChipFlowRow {
                    interpretation.auspiciousDays.forEach { day ->
                        BBChip(text = day)
                    }
                }
            }
        }
    }

    if (interpretation.remedialMeasures.isNotEmpty()) {
        item(key = "rm-label") {
            SectionLabel(
                title = stringResource(StringKey.CATEGORY_REMEDIAL),
                count = interpretation.remedialMeasures.size
            )
        }
        items(interpretation.remedialMeasures.size, key = { "rm-$it" }) { index ->
            BBRemedyCard(interpretation.remedialMeasures[index])
        }
    }

    item(key = "rm-timing") {
        KitNote(
            text = stringResource(StringKeyDosha.BHRIGU_BINDU_TRANSIT_TIMING),
            icon = Icons.Outlined.Info
        )
    }

    // Keeps the tab from reading as an orphan when the interpretation has
    // nothing in it at all.
    if (interpretation.recommendations.isEmpty() &&
        interpretation.auspiciousDays.isEmpty() &&
        interpretation.remedialMeasures.isEmpty()
    ) {
        item(key = "rm-empty") {
            KitNote(
                text = stringResource(StringKeyDosha.BHRIGU_BINDU_ABOUT_DESC),
                icon = Icons.Outlined.Spa
            )
        }
    }
}

/**
 * A remedial measure. The category printed as `name.replace("_", " ")` and the
 * priority as the bare enum name, both inside a `softWrap = false` pill; and
 * `timing` — the one field that tells the reader *when* to do the remedy —
 * was never shown.
 */
@Composable
private fun BBRemedyCard(remedy: BhriguBinduCalculator.RemedialMeasure) {
    val tone = priorityColor(remedy.priority)
    KitCard {
        KitCardHeader(
            title = remedyCategoryName(remedy.category),
            badge = { KitIconBadge(icon = remedyCategoryIcon(remedy.category), color = tone) },
            status = { StatusLine(label = priorityName(remedy.priority), color = tone) }
        )
        KitBody(remedy.remedy)
        if (remedy.timing.isNotBlank()) {
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyDosha.BB_REMEDY_TIMING),
                value = remedy.timing
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/**
 * Label left, figure right, bar underneath — never a number typeset inside the
 * bar, and never a figure with no label beside it.
 */
@Composable
private fun BBMeterRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextSecondary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = color,
                textAlign = TextAlign.End
            )
        }
        KitMeter(fraction = fraction, color = color, height = 6.dp)
    }
}

@Composable
private fun BBChevron(rotation: Float) {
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

@Composable
private fun BBChip(text: String) {
    Surface(
        color = AppTheme.ChipBackground,
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = AppTheme.TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/** A planet, named — not a fallback glyph. */
@Composable
private fun BBPlanetRow(label: String, planet: Planet, language: Language) {
    KitDataRow(
        label = label,
        value = planet.getLocalizedName(language),
        valueColor = AppTheme.getPlanetColor(planet)
    )
}

@Composable
private fun BBPlanetChip(planet: Planet, language: Language) {
    val tone = AppTheme.getPlanetColor(planet)
    Surface(
        color = tone.copy(alpha = 0.10f),
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
    ) {
        Text(
            text = planet.getLocalizedName(language),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = tone,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun BBEmptyCard(icon: ImageVector, text: String) {
    KitCard {
        KitCardHeader(
            title = text,
            badge = { KitIconBadge(icon = icon, color = AppTheme.TextMuted) }
        )
    }
}

// ---- formatting -----------------------------------------------------------

private fun bbLocale(language: Language): Locale =
    if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH

private fun bbDateFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", bbLocale(language))

@Composable
private fun formatDate(date: LocalDate, language: Language): String =
    date.format(bbDateFormatter(language))

@Composable
private fun formatDateRange(start: LocalDate, end: LocalDate, language: Language): String {
    val formatter = bbDateFormatter(language)
    return start.format(formatter) + " – " + end.format(formatter)
}

/** Degrees in the reader's own numerals — `%.2f` gave Arabic digits always. */
@Composable
private fun degreeText(value: Double): String {
    val whole = value.toInt()
    val minutes = ((value - whole) * 60.0).toInt().coerceIn(0, 59)
    return whole.localized() + stringResource(StringKeyUIExtra.DEGREE) +
        " " + minutes.localized() + "'"
}

@Composable
private fun percentText(value: Int): String =
    value.localized() + stringResource(StringKeyUIExtra.PERCENT)

@Composable
private fun scoreText(value: Double): String =
    kotlin.math.round(value).toInt().localized()

// ---- enum vocabulary ------------------------------------------------------

@Composable
private fun strengthName(strength: OverallStrength): String = when (strength) {
    OverallStrength.EXCELLENT -> stringResource(StringKeyDosha.BHRIGU_BINDU_EXCELLENT)
    OverallStrength.GOOD -> stringResource(StringKeyDosha.BHRIGU_BINDU_GOOD)
    OverallStrength.MODERATE -> stringResource(StringKeyDosha.BHRIGU_BINDU_MODERATE)
    // Both of these used to read "Weak".
    OverallStrength.CHALLENGING -> stringResource(StringKeyDosha.BHRIGU_BINDU_CHALLENGING)
    OverallStrength.DIFFICULT -> stringResource(StringKeyDosha.BHRIGU_BINDU_DIFFICULT)
}

@Composable
private fun strengthColor(strength: OverallStrength): Color = when (strength) {
    OverallStrength.EXCELLENT -> AppTheme.SuccessColor
    OverallStrength.GOOD -> AppTheme.AccentTeal
    OverallStrength.MODERATE -> AppTheme.AccentGold
    OverallStrength.CHALLENGING -> AppTheme.WarningColor
    OverallStrength.DIFFICULT -> AppTheme.ErrorColor
}

private fun strengthIcon(strength: OverallStrength): ImageVector = when (strength) {
    OverallStrength.EXCELLENT, OverallStrength.GOOD -> Icons.Outlined.TrendingUp
    OverallStrength.MODERATE -> Icons.Outlined.Explore
    OverallStrength.CHALLENGING, OverallStrength.DIFFICULT -> Icons.Outlined.TrendingDown
}

@Composable
private fun lordStrengthName(strength: LordStrength): String = when (strength) {
    LordStrength.VERY_STRONG -> stringResource(StringKeyAnalysis.STRENGTH_VERY_STRONG)
    LordStrength.STRONG -> stringResource(StringKeyAnalysis.ARGALA_STRENGTH_STRONG)
    LordStrength.MODERATE -> stringResource(StringKeyAnalysis.STRENGTH_MODERATE)
    LordStrength.WEAK -> stringResource(StringKeyAnalysis.STRENGTH_WEAK)
    LordStrength.VERY_WEAK -> stringResource(StringKeyDosha.STRENGTH_VERY_WEAK)
}

@Composable
private fun lordStrengthColor(strength: LordStrength): Color = when (strength) {
    LordStrength.VERY_STRONG -> AppTheme.SuccessColor
    LordStrength.STRONG -> AppTheme.AccentTeal
    LordStrength.MODERATE -> AppTheme.AccentGold
    LordStrength.WEAK -> AppTheme.WarningColor
    LordStrength.VERY_WEAK -> AppTheme.ErrorColor
}

@Composable
private fun factorName(influence: FactorInfluence): String = when (influence) {
    FactorInfluence.HIGHLY_POSITIVE -> stringResource(StringKeyDosha.BB_FACTOR_HIGHLY_POSITIVE)
    FactorInfluence.POSITIVE -> stringResource(StringKeyDosha.BB_FACTOR_POSITIVE)
    FactorInfluence.NEUTRAL -> stringResource(StringKeyDosha.BB_FACTOR_NEUTRAL)
    FactorInfluence.CHALLENGING -> stringResource(StringKeyDosha.BB_FACTOR_CHALLENGING)
    FactorInfluence.NEGATIVE -> stringResource(StringKeyDosha.BB_FACTOR_NEGATIVE)
    FactorInfluence.HIGHLY_NEGATIVE -> stringResource(StringKeyDosha.BB_FACTOR_HIGHLY_NEGATIVE)
}

@Composable
private fun factorColor(influence: FactorInfluence): Color = when (influence) {
    FactorInfluence.HIGHLY_POSITIVE -> AppTheme.SuccessColor
    FactorInfluence.POSITIVE -> AppTheme.AccentTeal
    FactorInfluence.NEUTRAL -> AppTheme.TextMuted
    FactorInfluence.CHALLENGING -> AppTheme.AccentGold
    FactorInfluence.NEGATIVE -> AppTheme.WarningColor
    FactorInfluence.HIGHLY_NEGATIVE -> AppTheme.ErrorColor
}

private fun factorIcon(influence: FactorInfluence): ImageVector = when (influence) {
    FactorInfluence.HIGHLY_POSITIVE, FactorInfluence.POSITIVE -> Icons.Outlined.TrendingUp
    FactorInfluence.NEUTRAL -> Icons.Outlined.Explore
    FactorInfluence.CHALLENGING -> Icons.Default.Warning
    FactorInfluence.NEGATIVE, FactorInfluence.HIGHLY_NEGATIVE -> Icons.Outlined.TrendingDown
}

@Composable
private fun areaInfluenceName(influence: AreaInfluence): String = when (influence) {
    AreaInfluence.VERY_FAVORABLE -> stringResource(StringKeyAnalysis.INFLUENCE_VERY_FAVORABLE)
    AreaInfluence.FAVORABLE -> stringResource(StringKeyAnalysis.INFLUENCE_FAVORABLE)
    // Was mapped to TRANSIT_OVERVIEW, which printed "Transit Overview" here.
    AreaInfluence.NEUTRAL -> stringResource(StringKeyAnalysis.INFLUENCE_NEUTRAL)
    AreaInfluence.CHALLENGING -> stringResource(StringKeyDosha.BB_INFLUENCE_CHALLENGING)
    AreaInfluence.NEEDS_ATTENTION -> stringResource(StringKeyAnalysis.INFLUENCE_NEEDS_ATTENTION)
}

@Composable
private fun areaInfluenceColor(influence: AreaInfluence): Color = when (influence) {
    AreaInfluence.VERY_FAVORABLE -> AppTheme.SuccessColor
    AreaInfluence.FAVORABLE -> AppTheme.AccentTeal
    AreaInfluence.NEUTRAL -> AppTheme.TextMuted
    AreaInfluence.CHALLENGING -> AppTheme.AccentGold
    AreaInfluence.NEEDS_ATTENTION -> AppTheme.WarningColor
}

@Composable
private fun lifeAreaName(area: LifeArea): String = when (area) {
    LifeArea.CAREER -> stringResource(StringKeyAnalysis.AREA_CAREER)
    LifeArea.RELATIONSHIPS -> stringResource(StringKeyAnalysis.AREA_RELATIONSHIPS)
    // Was the literal "Health", with a comment saying the key was unresolved.
    LifeArea.HEALTH -> stringResource(StringKeyAnalysis.AREA_HEALTH)
    LifeArea.SPIRITUALITY -> stringResource(StringKeyAnalysis.AREA_SPIRITUALITY)
    LifeArea.WEALTH -> stringResource(StringKeyAnalysis.AREA_WEALTH)
    LifeArea.FAMILY -> stringResource(StringKeyAnalysis.AREA_FAMILY)
    LifeArea.EDUCATION -> stringResource(StringKeyAnalysis.AREA_EDUCATION)
    LifeArea.FOREIGN_CONNECTIONS -> stringResource(StringKeyAnalysis.AREA_FOREIGN_CONNECTIONS)
}

private fun lifeAreaIcon(area: LifeArea): ImageVector = when (area) {
    LifeArea.CAREER -> Icons.Outlined.Work
    LifeArea.RELATIONSHIPS -> Icons.Outlined.Favorite
    LifeArea.HEALTH -> Icons.Outlined.HealthAndSafety
    LifeArea.SPIRITUALITY -> Icons.Outlined.SelfImprovement
    LifeArea.WEALTH -> Icons.Outlined.AttachMoney
    LifeArea.FAMILY -> Icons.Outlined.VolunteerActivism
    LifeArea.EDUCATION -> Icons.Outlined.School
    LifeArea.FOREIGN_CONNECTIONS -> Icons.Outlined.Flight
}

@Composable
private fun aspectName(aspect: AspectType): String = when (aspect) {
    AspectType.CONJUNCTION -> stringResource(StringKeyDosha.SYNASTRY_CONJUNCTION)
    AspectType.OPPOSITION -> stringResource(StringKeyDosha.SYNASTRY_OPPOSITION)
    AspectType.TRINE -> stringResource(StringKeyDosha.SYNASTRY_TRINE)
    AspectType.SQUARE -> stringResource(StringKeyDosha.SYNASTRY_SQUARE)
    AspectType.SEXTILE -> stringResource(StringKeyDosha.SYNASTRY_SEXTILE)
    // Printed as the bare word "Aspect" before.
    AspectType.SPECIAL_ASPECT -> stringResource(StringKeyDosha.BB_ASPECT_SPECIAL)
}

@Composable
private fun aspectColor(aspect: AspectType): Color = when (aspect) {
    AspectType.CONJUNCTION -> AppTheme.AccentGold
    AspectType.TRINE, AspectType.SEXTILE -> AppTheme.SuccessColor
    AspectType.OPPOSITION, AspectType.SQUARE -> AppTheme.WarningColor
    AspectType.SPECIAL_ASPECT -> AppTheme.AccentTeal
}

@Composable
private fun transitTypeName(type: TransitType): String = when (type) {
    TransitType.CONJUNCTION -> stringResource(StringKeyDosha.SYNASTRY_CONJUNCTION)
    TransitType.OPPOSITION -> stringResource(StringKeyDosha.SYNASTRY_OPPOSITION)
    TransitType.TRINE -> stringResource(StringKeyDosha.SYNASTRY_TRINE)
    TransitType.SQUARE -> stringResource(StringKeyDosha.SYNASTRY_SQUARE)
    TransitType.ENTERING_SIGN -> stringResource(StringKeyDosha.BB_TRANSIT_ENTERING_SIGN)
}

@Composable
private fun significanceName(significance: TransitSignificance): String = when (significance) {
    TransitSignificance.HIGHLY_SIGNIFICANT -> stringResource(StringKeyDosha.BB_SIG_HIGHLY_SIGNIFICANT)
    TransitSignificance.SIGNIFICANT -> stringResource(StringKeyDosha.BB_SIG_SIGNIFICANT)
    TransitSignificance.MODERATE -> stringResource(StringKeyDosha.BB_SIG_MODERATE)
    TransitSignificance.MINOR -> stringResource(StringKeyDosha.BB_SIG_MINOR)
}

@Composable
private fun significanceColor(significance: TransitSignificance): Color = when (significance) {
    TransitSignificance.HIGHLY_SIGNIFICANT -> AppTheme.AccentGold
    TransitSignificance.SIGNIFICANT -> AppTheme.AccentTeal
    TransitSignificance.MODERATE -> AppTheme.TextSecondary
    TransitSignificance.MINOR -> AppTheme.TextMuted
}

@Composable
private fun periodName(nature: PeriodNature): String = when (nature) {
    PeriodNature.HIGHLY_AUSPICIOUS -> stringResource(StringKeyDosha.BB_PERIOD_HIGHLY_AUSPICIOUS)
    PeriodNature.AUSPICIOUS -> stringResource(StringKeyDosha.BB_PERIOD_AUSPICIOUS)
    PeriodNature.MIXED -> stringResource(StringKeyDosha.BB_PERIOD_MIXED)
    PeriodNature.CHALLENGING -> stringResource(StringKeyDosha.BB_PERIOD_CHALLENGING)
    PeriodNature.TRANSFORMATIVE -> stringResource(StringKeyDosha.BB_PERIOD_TRANSFORMATIVE)
}

@Composable
private fun periodColor(nature: PeriodNature): Color = when (nature) {
    PeriodNature.HIGHLY_AUSPICIOUS -> AppTheme.SuccessColor
    PeriodNature.AUSPICIOUS -> AppTheme.AccentTeal
    PeriodNature.MIXED -> AppTheme.AccentGold
    PeriodNature.CHALLENGING -> AppTheme.WarningColor
    PeriodNature.TRANSFORMATIVE -> AppTheme.AccentPrimary
}

@Composable
private fun remedyCategoryName(category: RemedyCategory): String = when (category) {
    RemedyCategory.MANTRA -> stringResource(StringKeyMatch.REMEDY_CAT_MANTRA)
    RemedyCategory.CHARITY -> stringResource(StringKeyMatch.REMEDY_CAT_CHARITY)
    RemedyCategory.GEMSTONE -> stringResource(StringKeyMatch.REMEDY_CAT_GEMSTONE)
    RemedyCategory.FASTING -> stringResource(StringKeyMatch.REMEDY_CAT_FASTING)
    RemedyCategory.PILGRIMAGE -> stringResource(StringKeyDosha.BB_REMEDY_CAT_PILGRIMAGE)
    RemedyCategory.LIFESTYLE -> stringResource(StringKeyMatch.REMEDY_CAT_LIFESTYLE)
}

private fun remedyCategoryIcon(category: RemedyCategory): ImageVector = when (category) {
    RemedyCategory.MANTRA -> Icons.Outlined.SelfImprovement
    RemedyCategory.CHARITY -> Icons.Outlined.VolunteerActivism
    RemedyCategory.GEMSTONE -> Icons.Outlined.Spa
    RemedyCategory.FASTING -> Icons.Outlined.CalendarMonth
    RemedyCategory.PILGRIMAGE -> Icons.Outlined.Explore
    RemedyCategory.LIFESTYLE -> Icons.Outlined.Lightbulb
}

@Composable
private fun priorityName(priority: RemedyPriority): String = when (priority) {
    RemedyPriority.ESSENTIAL -> stringResource(StringKeyRemedy.PRIORITY_ESSENTIAL)
    RemedyPriority.RECOMMENDED -> stringResource(StringKeyRemedy.PRIORITY_RECOMMENDED)
    RemedyPriority.OPTIONAL -> stringResource(StringKeyRemedy.PRIORITY_OPTIONAL)
}

@Composable
private fun priorityColor(priority: RemedyPriority): Color = when (priority) {
    RemedyPriority.ESSENTIAL -> AppTheme.ErrorColor
    RemedyPriority.RECOMMENDED -> AppTheme.AccentGold
    RemedyPriority.OPTIONAL -> AppTheme.TextMuted
}

/**
 * Both paragraphs were hardcoded English with a `// … fallback` comment,
 * while `BHRIGU_BINDU_ABOUT_DESC` sat unused in the string table.
 */
@Composable
private fun BhriguBinduInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        title = {
            Text(
                text = stringResource(StringKeyDosha.BHRIGU_BINDU_ABOUT),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S24,
                lineHeight = NeoVedicFontSizes.S30,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)) {
                Text(
                    text = stringResource(StringKeyDosha.BHRIGU_BINDU_ABOUT_DESC),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = AppTheme.TextSecondary
                )
                Text(
                    text = stringResource(StringKeyDosha.BB_MIDPOINT_NOTE),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = AppTheme.TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKeyDosha.BTN_GOT_IT),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    color = AppTheme.AccentPrimary
                )
            }
        }
    )
}
