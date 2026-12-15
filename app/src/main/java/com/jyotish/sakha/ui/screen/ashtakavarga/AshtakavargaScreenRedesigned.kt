package com.jyotish.sakha.ui.screen.ashtakavarga

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyNative
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.viewmodel.AsyncAnalysisState
import com.jyotish.sakha.ui.viewmodel.ChartAnalysisCacheViewModel
import com.jyotish.sakha.ui.components.common.ChipFlowRow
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
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import kotlin.math.roundToInt

/**
 * Ashtakavarga — the bindu strength of every house and every planet.
 *
 * Three tabs: an overview of how the 337 bindus are distributed, the twelve
 * houses one card at a time, and the seven Bhinnashtakavargas with their
 * contributor breakdown.
 *
 * Two things the previous screen got wrong are fixed here. Houses were
 * numbered from Aries rather than from the ascendant, so every label was off
 * for anyone not born with Aries rising; and the summary showed a "chart
 * strength" derived from the grand total, which is the same 337 in every
 * chart and therefore always read 100%. What varies is the distribution, so
 * that is what the overview now measures.
 */

private val ASHTAKAVARGA_PLANETS = listOf(
    Planet.SUN,
    Planet.MOON,
    Planet.MARS,
    Planet.MERCURY,
    Planet.JUPITER,
    Planet.VENUS,
    Planet.SATURN
)

/** Highest bindu count a single house can hold in the Sarvashtakavarga. */
private const val MAX_SAV = 56f

/** Highest bindu count a single sign can hold in one Bhinnashtakavarga. */
private const val MAX_BAV = 8f

private val HOUSE_GROUPS: List<Pair<StringKeyInterface, List<Int>>> = listOf(
    StringKeyUIExtra.ASK_GROUP_KENDRA to listOf(1, 4, 7, 10),
    StringKeyUIExtra.ASK_GROUP_TRIKONA to listOf(1, 5, 9),
    StringKeyUIExtra.ASK_GROUP_UPACHAYA to listOf(3, 6, 10, 11),
    StringKeyUIExtra.ASK_GROUP_DUSTHANA to listOf(6, 8, 12)
)

/** One house of the chart and the bindus standing on it. */
private data class HouseBindu(
    val house: Int,
    val sign: ZodiacSign,
    val bindus: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AshtakavargaScreenRedesigned(
    chart: VedicChart?,
    onBack: () -> Unit,
    cacheViewModel: ChartAnalysisCacheViewModel = hiltViewModel()
) {
    val language = LocalLanguage.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var expandedPlanets by rememberSaveable { mutableStateOf(setOf<String>()) }

    val ayanamsa by cacheViewModel.ayanamsa.collectAsStateWithLifecycle()
    val ashtakavargaState by cacheViewModel.ashtakavargaState.collectAsStateWithLifecycle()
    val expectedKey = remember(chart, ayanamsa) { chart?.let { cacheViewModel.chartKey(it) } }

    LaunchedEffect(expectedKey) {
        cacheViewModel.loadAshtakavarga(chart)
    }

    val cachedAnalysis = remember(expectedKey) {
        chart?.let { cacheViewModel.peekAshtakavarga(it) }
    }
    val matchingSuccess = (ashtakavargaState as? AsyncAnalysisState.Success)?.takeIf { it.key == expectedKey }
    val matchingError = (ashtakavargaState as? AsyncAnalysisState.Error)?.takeIf { it.key == expectedKey }
    val analysis = matchingSuccess?.data ?: cachedAnalysis
    val isLoading = chart != null && analysis == null && matchingError == null
    val ascendant = chart?.let { ZodiacSign.fromLongitude(it.ascendant) }

    val tabs = listOf(
        TabItem(title = StringResources.get(StringKey.TAB_OVERVIEW, language)),
        TabItem(title = StringResources.get(StringKeyUIExtra.ASK_TAB_HOUSES, language)),
        TabItem(title = StringResources.get(StringKeyUIExtra.ASK_TAB_PLANETS, language))
    )

    Scaffold(
        topBar = {
            JyotishPageHeader(
                title = StringResources.get(StringKey.FEATURE_ASHTAKAVARGA, language),
                subtitle = StringResources.get(StringKeyDosha.ASHTAKAVARGA_DISTRIBUTION_DESC, language),
                onBack = onBack
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                chart == null -> JyotishEmptyState(
                    title = StringResources.get(StringKeyDosha.UI_NO_ASHTAKAVARGA_DATA, language),
                    subtitle = StringResources.get(StringKeyNative.LABEL_NO_CHART_SELECTED, language),
                    icon = Icons.Outlined.BarChart
                )

                isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CalculatingState(
                        label = StringResources.get(StringKeyDosha.SCREEN_CALCULATING, language)
                    )
                }

                analysis == null || ascendant == null -> JyotishEmptyState(
                    title = StringResources.get(StringKeyUIExtra.ASK_ERROR, language),
                    subtitle = matchingError?.message
                        ?: StringResources.get(StringKeyUICommon.NO_DATA, language),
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
                    // Each tab keeps its own scroll position; a shared one
                    // carries an offset from a long tab into a short one.
                    key(selectedTab) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = screenContentPadding(),
                            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                        ) {
                            when (selectedTab) {
                                0 -> overviewItems(analysis, ascendant)
                                1 -> houseItems(analysis, ascendant)
                                else -> planetItems(
                                    analysis = analysis,
                                    ascendant = ascendant,
                                    expandedPlanets = expandedPlanets,
                                    onToggle = { name ->
                                        expandedPlanets = if (name in expandedPlanets) {
                                            expandedPlanets - name
                                        } else {
                                            expandedPlanets + name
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
}

// ---------------------------------------------------------------- helpers

/** Whole-sign house of [sign] counted from the rising sign. */
private fun houseForSign(sign: ZodiacSign, ascendant: ZodiacSign): Int =
    ((sign.number - ascendant.number + 12) % 12) + 1

/** The sign standing on [house], counted from the rising sign. */
private fun signForHouse(house: Int, ascendant: ZodiacSign): ZodiacSign =
    ZodiacSign.entries[(ascendant.number - 1 + house - 1) % 12]

private fun housesOf(
    ascendant: ZodiacSign,
    bindusFor: (ZodiacSign) -> Int
): List<HouseBindu> = (1..12).map { house ->
    val sign = signForHouse(house, ascendant)
    HouseBindu(house = house, sign = sign, bindus = bindusFor(sign))
}

private fun binduLabel(bindus: Int, language: Language): String {
    val strengthKey: StringKeyInterface = when {
        bindus >= 30 -> StringKeyAnalysis.STRENGTH_STRONG
        bindus >= 25 -> StringKeyAnalysis.STRENGTH_GOOD
        bindus >= 20 -> StringKeyAnalysis.STRENGTH_AVERAGE
        else -> StringKeyAnalysis.STRENGTH_WEAK
    }
    return StringResources.get(strengthKey, language)
}

private fun houseSignification(house: Int, language: Language): String {
    val signKey: StringKeyInterface? = when (house) {
        1 -> StringKeyAnalysis.HOUSE_1_SIG
        2 -> StringKeyAnalysis.HOUSE_2_SIG
        3 -> StringKeyAnalysis.HOUSE_3_SIG
        4 -> StringKeyAnalysis.HOUSE_4_SIG
        5 -> StringKeyAnalysis.HOUSE_5_SIG
        6 -> StringKeyAnalysis.HOUSE_6_SIG
        7 -> StringKeyAnalysis.HOUSE_7_SIG
        8 -> StringKeyAnalysis.HOUSE_8_SIG
        9 -> StringKeyAnalysis.HOUSE_9_SIG
        10 -> StringKeyAnalysis.HOUSE_10_SIG
        11 -> StringKeyAnalysis.HOUSE_11_SIG
        12 -> StringKeyAnalysis.HOUSE_12_SIG
        else -> null
    }
    return signKey?.let { StringResources.get(it, language) } ?: ""
}

/**
 * The calculator stores contributors as English planet names plus the literal
 * "Ascendant"; map them back to real types so they read in the user's script.
 */
private fun contributorName(raw: String, language: Language): String {
    val planet = Planet.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    return planet?.getLocalizedName(language)
        ?: StringResources.get(StringKey.CHART_ASCENDANT, language)
}

@Composable
private fun binduTone(bindus: Int): Color = when {
    bindus >= 30 -> AppTheme.SuccessColor
    bindus >= 25 -> AppTheme.AccentTeal
    bindus >= 20 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

@Composable
private fun bavTone(bindus: Int): Color = when {
    bindus >= 6 -> AppTheme.SuccessColor
    bindus >= 4 -> AppTheme.AccentTeal
    bindus >= 2 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

@Composable
private fun outOf(value: Int, max: Int): String = StringResources.get(
    StringKeyUIExtra.ASK_OUT_OF_FMT,
    LocalLanguage.current,
    value.localized(),
    max.localized()
)

@Composable
private fun houseLabel(house: Int): String = StringResources.get(
    StringKeyUIExtra.ASK_HOUSE_FMT,
    LocalLanguage.current,
    house.localized()
)

@Composable
private fun signHouseLabel(sign: ZodiacSign, house: Int): String {
    val language = LocalLanguage.current
    return StringResources.get(
        StringKeyUIExtra.ASK_SIGN_HOUSE_FMT,
        language,
        sign.getLocalizedName(language),
        house.localized()
    )
}

/**
 * A labelled bar. The label and the number never share a fixed-width slot, so
 * a long Nepali label pushes the bar down rather than squeezing the number.
 */
@Composable
private fun MeterRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            KitFieldLabel(text = label, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                style = JyotishTypeScale.StatusLabel,
                color = color,
                textAlign = TextAlign.End
            )
        }
        KitMeter(fraction = fraction, color = color)
        if (detail != null) {
            Text(
                text = detail,
                style = JyotishTypeScale.Meta,
                color = AppTheme.TextMuted
            )
        }
    }
}

// --------------------------------------------------------------- overview

private fun LazyListScope.overviewItems(
    analysis: AshtakavargaCalculator.AshtakavargaAnalysis,
    ascendant: ZodiacSign
) {
    val sav = analysis.sarvashtakavarga
    val houses = housesOf(ascendant) { sign -> sav.getBindusForSign(sign) }
    val values = houses.map { it.bindus }
    val average = values.average()
    val strongest = HouseBindu(
        house = houseForSign(sav.strongestSign, ascendant),
        sign = sav.strongestSign,
        bindus = sav.getBindusForSign(sav.strongestSign)
    )
    val weakest = HouseBindu(
        house = houseForSign(sav.weakestSign, ascendant),
        sign = sav.weakestSign,
        bindus = sav.getBindusForSign(sav.weakestSign)
    )

    item(key = "ov-glance") {
        GlanceCard(
            ascendant = ascendant,
            average = average,
            lowest = values.minOrNull() ?: 0,
            highest = values.maxOrNull() ?: 0,
            strongest = strongest,
            weakest = weakest
        )
    }

    item(key = "ov-bands") {
        BandsCard(
            strong = values.count { it >= 30 },
            good = values.count { it in 25..29 },
            average = values.count { it in 20..24 },
            weak = values.count { it < 20 }
        )
    }

    item(key = "ov-groups") {
        GroupsCard(houses = houses)
    }

    item(key = "ov-reading") {
        ReadingCard()
    }
}

@Composable
private fun GlanceCard(
    ascendant: ZodiacSign,
    average: Double,
    lowest: Int,
    highest: Int,
    strongest: HouseBindu,
    weakest: HouseBindu
) {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(title = StringResources.get(StringKeyUIExtra.ASK_GLANCE, language))
        KitDataRow(
            label = StringResources.get(StringKeyUIExtra.ASK_RISING_SIGN, language),
            value = ascendant.getLocalizedName(language)
        )
        KitDataRow(
            label = StringResources.get(StringKeyUIExtra.ASK_AVERAGE_PER_HOUSE, language),
            value = average.localized(1)
        )
        KitDataRow(
            label = StringResources.get(StringKeyUIExtra.ASK_SPREAD, language),
            value = StringResources.get(
                StringKeyUIExtra.SAP_RANGE,
                language,
                lowest.localized(),
                highest.localized()
            )
        )
        KitInnerDivider()
        KitFieldLabel(text = StringResources.get(StringKeyUIExtra.ASK_STRONGEST_HOUSE, language))
        MeterRow(
            label = signHouseLabel(strongest.sign, strongest.house),
            value = outOf(strongest.bindus, 56),
            fraction = strongest.bindus / MAX_SAV,
            color = AppTheme.SuccessColor
        )
        KitFieldLabel(text = StringResources.get(StringKeyUIExtra.ASK_WEAKEST_HOUSE, language))
        MeterRow(
            label = signHouseLabel(weakest.sign, weakest.house),
            value = outOf(weakest.bindus, 56),
            fraction = weakest.bindus / MAX_SAV,
            color = AppTheme.WarningColor
        )
    }
}

@Composable
private fun BandsCard(strong: Int, good: Int, average: Int, weak: Int) {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(title = StringResources.get(StringKeyUIExtra.ASK_BANDS, language))
        BandRow(StringKeyUIExtra.ASK_BAND_STRONG, strong, AppTheme.SuccessColor)
        BandRow(StringKeyUIExtra.ASK_BAND_GOOD, good, AppTheme.AccentTeal)
        BandRow(StringKeyUIExtra.ASK_BAND_AVERAGE, average, AppTheme.WarningColor)
        BandRow(StringKeyUIExtra.ASK_BAND_WEAK, weak, AppTheme.ErrorColor)
    }
}

@Composable
private fun BandRow(bandKey: StringKeyInterface, count: Int, color: Color) {
    MeterRow(
        label = StringResources.get(bandKey, LocalLanguage.current),
        value = outOf(count, 12),
        fraction = count / 12f,
        color = color
    )
}

@Composable
private fun GroupsCard(houses: List<HouseBindu>) {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(title = StringResources.get(StringKeyUIExtra.ASK_HOUSE_GROUPS, language))
        HOUSE_GROUPS.forEach { group ->
            val members = houses.filter { it.house in group.second }
            val groupAverage = if (members.isEmpty()) 0.0 else members.map { it.bindus }.average()
            MeterRow(
                label = StringResources.get(group.first, language),
                value = groupAverage.localized(1),
                fraction = (groupAverage / MAX_SAV).toFloat(),
                color = binduTone(groupAverage.roundToInt())
            )
        }
        KitNote(text = StringResources.get(StringKeyUIExtra.ASK_GROUP_NOTE, language))
    }
}

@Composable
private fun ReadingCard() {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(title = StringResources.get(StringKeyUIExtra.ASK_READING, language))
        KitBody(text = StringResources.get(StringKeyDosha.ASHTAKAVARGA_ABOUT_DESC, language))
        KitInnerDivider()
        KitFieldLabel(text = StringResources.get(StringKeyDosha.ASHTAKAVARGA_INTERPRETATION, language))
        KitLine(text = StringResources.get(StringKeyUIExtra.ASK_BAND_STRONG, language))
        KitLine(text = StringResources.get(StringKeyUIExtra.ASK_BAND_GOOD, language))
        KitLine(text = StringResources.get(StringKeyUIExtra.ASK_BAND_AVERAGE, language))
        KitLine(text = StringResources.get(StringKeyUIExtra.ASK_BAND_WEAK, language))
        KitNote(text = StringResources.get(StringKeyUIExtra.ASK_CONSTANT_NOTE, language))
    }
}

// ----------------------------------------------------------------- houses

private fun LazyListScope.houseItems(
    analysis: AshtakavargaCalculator.AshtakavargaAnalysis,
    ascendant: ZodiacSign
) {
    item(key = "hs-label") {
        SectionLabel(
            title = StringResources.get(
                StringKeyDosha.ASHTAKAVARGA_DISTRIBUTION_TITLE,
                LocalLanguage.current
            ),
            count = 12
        )
    }

    items(count = 12, key = { index -> "hs-" + index }) { index ->
        val house = index + 1
        HouseCard(
            house = house,
            sign = signForHouse(house, ascendant),
            analysis = analysis
        )
    }
}

@Composable
private fun HouseCard(
    house: Int,
    sign: ZodiacSign,
    analysis: AshtakavargaCalculator.AshtakavargaAnalysis
) {
    val language = LocalLanguage.current
    val bindus = analysis.sarvashtakavarga.getBindusForSign(sign)
    val tone = binduTone(bindus)
    val favourable = analysis.sarvashtakavarga.isFavorableForTransit(sign)
    val transitKey: StringKeyInterface = if (favourable) {
        StringKeyUIExtra.ASK_TRANSIT_OK
    } else {
        StringKeyUIExtra.ASK_TRANSIT_NO
    }
    val signName = sign.getLocalizedName(language)
    val signification = houseSignification(house, language)

    KitCard {
        KitCardHeader(
            title = houseLabel(house),
            meta = if (signification.isBlank()) signName else signName + "   " + signification,
            badge = { KitBadge(text = bindus.localized(), color = tone) },
            status = { StatusLine(label = binduLabel(bindus, language), color = tone) }
        )
        KitMeter(fraction = bindus / MAX_SAV, color = tone)
        KitDataRow(
            label = StringResources.get(StringKeyUIExtra.ASK_TRANSIT_OUTLOOK, language),
            value = StringResources.get(transitKey, language),
            valueColor = if (favourable) AppTheme.SuccessColor else AppTheme.TextSecondary
        )
        KitInnerDivider()
        KitFieldLabel(text = StringResources.get(StringKeyUIExtra.ASK_CONTRIBUTIONS, language))
        ChipFlowRow {
            ASHTAKAVARGA_PLANETS.forEach { planet ->
                ContributionChip(
                    planet = planet,
                    bindus = analysis.bhinnashtakavarga[planet]?.getBindusForSign(sign) ?: 0
                )
            }
        }
    }
}

/**
 * One planet's contribution to a house. Abbreviation and count sit side by
 * side inside a chip that is sized by its content and wraps to the next line
 * rather than compressing.
 */
@Composable
private fun ContributionChip(planet: Planet, bindus: Int) {
    val tone = bavTone(bindus)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(JyotishTokens.ChipCornerRadius))
            .background(tone.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = planet.localizedAbbr(),
            style = JyotishTypeScale.Meta,
            color = AppTheme.TextSecondary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = bindus.localized(),
            style = JyotishTypeScale.StatusLabel,
            color = tone
        )
    }
}

// ---------------------------------------------------------------- planets

private fun LazyListScope.planetItems(
    analysis: AshtakavargaCalculator.AshtakavargaAnalysis,
    ascendant: ZodiacSign,
    expandedPlanets: Set<String>,
    onToggle: (String) -> Unit
) {
    item(key = "pl-label") {
        SectionLabel(
            title = StringResources.get(
                StringKeyDosha.ASHTAKAVARGA_PLANET_TOTALS,
                LocalLanguage.current
            ),
            count = ASHTAKAVARGA_PLANETS.size
        )
    }

    item(key = "pl-note") {
        KitNote(
            text = StringResources.get(
                StringKeyUIExtra.ASK_PLANET_TOTAL_NOTE,
                LocalLanguage.current
            )
        )
    }

    items(items = ASHTAKAVARGA_PLANETS, key = { planet -> "pl-" + planet.name }) { planet ->
        val bav = analysis.bhinnashtakavarga[planet]
        if (bav != null) {
            PlanetCard(
                planet = planet,
                bav = bav,
                prastara = analysis.prastarashtakavarga[planet],
                ascendant = ascendant,
                expanded = planet.name in expandedPlanets,
                onToggle = { onToggle(planet.name) }
            )
        }
    }
}

@Composable
private fun PlanetCard(
    planet: Planet,
    bav: AshtakavargaCalculator.Bhinnashtakavarga,
    prastara: AshtakavargaCalculator.Prastarashtakavarga?,
    ascendant: ZodiacSign,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val language = LocalLanguage.current
    val tone = AppTheme.getPlanetColor(planet)
    val rows = housesOf(ascendant) { sign -> bav.getBindusForSign(sign) }
    val best = rows.maxByOrNull { it.bindus }
    val worst = rows.minByOrNull { it.bindus }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = JyotishMotion.standard(),
        label = "ashtakavarga-chevron"
    )
    val hintKey: StringKeyInterface = if (expanded) {
        StringKeyUIExtra.ASK_HIDE_SIGNS
    } else {
        StringKeyUIExtra.ASK_SHOW_ALL_SIGNS
    }

    KitCard(onClick = onToggle) {
        KitCardHeader(
            title = planet.getLocalizedName(language),
            meta = StringResources.get(hintKey, language),
            badge = { KitBadge(text = planet.localizedAbbr(), color = tone) },
            trailing = {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(rotation)
                )
            }
        )
        KitDataRow(
            label = StringResources.get(StringKeyUIExtra.ASK_PLANET_TOTAL, language),
            value = bav.totalBindus.localized()
        )
        if (best != null) {
            KitDataRow(
                label = StringResources.get(StringKeyUIExtra.ASK_BEST_SIGN, language),
                value = signHouseLabel(best.sign, best.house) + "   " + outOf(best.bindus, 8)
            )
        }
        if (worst != null) {
            KitDataRow(
                label = StringResources.get(StringKeyUIExtra.ASK_WEAKEST_SIGN, language),
                value = signHouseLabel(worst.sign, worst.house) + "   " + outOf(worst.bindus, 8)
            )
        }

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitFieldLabel(text = StringResources.get(StringKeyUIExtra.ASK_PER_SIGN, language))
            rows.forEach { row ->
                val givers = bav.getContributorsForSign(row.sign)
                val detail = if (givers.isEmpty()) {
                    StringResources.get(StringKeyUIExtra.ASK_NO_SUPPORT, language)
                } else {
                    StringResources.get(StringKeyUIExtra.ASK_SUPPORTED_BY, language) + ": " +
                        givers.joinToString(", ") { giver -> contributorName(giver, language) }
                }
                MeterRow(
                    label = signHouseLabel(row.sign, row.house),
                    value = outOf(row.bindus, 8),
                    fraction = row.bindus / MAX_BAV,
                    color = bavTone(row.bindus),
                    detail = detail
                )
            }

            if (prastara != null) {
                KitInnerDivider()
                KitFieldLabel(text = StringResources.get(StringKeyUIExtra.ASK_CONTRIBUTORS, language))
                prastara.bindusByContributor.entries
                    .sortedByDescending { entry -> entry.value }
                    .forEach { entry ->
                        MeterRow(
                            label = contributorName(entry.key, language),
                            value = outOf(entry.value, 12),
                            fraction = entry.value / 12f,
                            color = tone
                        )
                    }
                KitNote(text = StringResources.get(StringKeyUIExtra.ASK_CONTRIBUTORS_NOTE, language))
            }
        }
    }
}
