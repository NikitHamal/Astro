package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Brightness2
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.jyotish.sakha.core.common.StringKeyNative
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.varga.CourageLevel
import com.jyotish.sakha.ephemeris.varga.DashamsaAnalysis
import com.jyotish.sakha.ephemeris.varga.DivisionalChartAnalyzer
import com.jyotish.sakha.ephemeris.varga.DrekkanaAnalysis
import com.jyotish.sakha.ephemeris.varga.DwadasamsaAnalysis
import com.jyotish.sakha.ephemeris.varga.GenericVargaAnalysis
import com.jyotish.sakha.ephemeris.varga.HoraAnalysis
import com.jyotish.sakha.ephemeris.varga.HouseAnalysisSummary
import com.jyotish.sakha.ephemeris.varga.NavamsaMarriageAnalysis
import com.jyotish.sakha.ephemeris.varga.ParentAnalysis
import com.jyotish.sakha.ephemeris.varga.RelationshipQuality
import com.jyotish.sakha.ephemeris.varga.WealthPotential
import com.jyotish.sakha.ephemeris.varga.WealthType
import com.jyotish.sakha.ui.chart.ChartRenderer
import com.jyotish.sakha.ui.components.FullScreenChartDialog
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.KitBullet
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Divisional charts, D-1 through D-144.
 *
 * The six vargas the analyser understands in depth (Hora, Drekkana, Navamsa,
 * Dashamsa, Dwadasamsa) each get a purpose-built tab; everything else falls
 * back to the generic varga reading. All of them share one vertical list so
 * there is never a horizontal scroller hiding content inside a vertical one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DivisionalChartsScreen(
    chart: VedicChart?,
    chartRenderer: ChartRenderer,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.DIVISIONAL_CHARTS_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = currentLanguage()
    val vargaTypes = remember { DivisionalChartType.entries.toList() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showFullScreenChart by rememberSaveable { mutableStateOf(false) }

    val currentType = vargaTypes[selectedTab.coerceIn(0, vargaTypes.lastIndex)]

    // One holder for every varga instead of six parallel `mutableStateOf`s:
    // switching tabs can no longer leave the previous chart's numbers on
    // screen under the new chart's title.
    var reading by remember { mutableStateOf<VargaReading?>(null) }
    var isCalculating by remember { mutableStateOf(true) }

    LaunchedEffect(chart, currentType, language) {
        isCalculating = true
        reading = null
        val computed = withContext(Dispatchers.Default) {
            when (currentType) {
                DivisionalChartType.D2_HORA ->
                    VargaReading.Hora(DivisionalChartAnalyzer.analyzeHora(chart, language))
                DivisionalChartType.D3_DREKKANA ->
                    VargaReading.Drekkana(DivisionalChartAnalyzer.analyzeDrekkana(chart, language))
                DivisionalChartType.D9_NAVAMSA ->
                    VargaReading.Navamsa(DivisionalChartAnalyzer.analyzeNavamsaForMarriage(chart, language))
                DivisionalChartType.D10_DASAMSA ->
                    VargaReading.Dashamsa(DivisionalChartAnalyzer.analyzeDashamsa(chart, language))
                DivisionalChartType.D12_DWADASAMSA ->
                    VargaReading.Dwadasamsa(DivisionalChartAnalyzer.analyzeDwadasamsa(chart, language))
                else ->
                    VargaReading.Generic(DivisionalChartAnalyzer.analyzeGenericVarga(chart, currentType, language))
            }
        }
        reading = computed
        isCalculating = false
    }

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.DIVISIONAL_CHARTS_TITLE),
                subtitle = currentType.getLocalizedDisplayName(language),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showFullScreenChart = true }) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = stringResource(StringKeyDosha.DV_OPEN_CHART),
                            tint = AppTheme.TextPrimary
                        )
                    }
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKey.A11Y_SHOW_INFO),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ModernPillTabRow(
                tabs = vargaTypes.map { TabItem(title = it.shortName) },
                selectedIndex = selectedTab,
                onTabSelected = { selectedTab = it },
                modifier = Modifier.padding(vertical = ScreenSpacing.ScreenTop)
            )

            val snapshot = reading
            if (isCalculating || snapshot == null) {
                CalculatingState(label = stringResource(StringKeyDosha.SCREEN_CALCULATING))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = screenContentPadding(top = ScreenSpacing.HairGap),
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                ) {
                    when (snapshot) {
                        is VargaReading.Hora -> dvHoraTab(snapshot.value, language)
                        is VargaReading.Drekkana -> dvDrekkanaTab(snapshot.value, language)
                        is VargaReading.Navamsa -> dvNavamsaTab(snapshot.value, language)
                        is VargaReading.Dashamsa -> dvDashamsaTab(snapshot.value, language)
                        is VargaReading.Dwadasamsa -> dvDwadasamsaTab(snapshot.value, language)
                        is VargaReading.Generic -> dvGenericTab(snapshot.value, language)
                    }
                }
            }
        }
    }

    if (showFullScreenChart) {
        FullScreenChartDialog(
            chart = chart,
            chartRenderer = chartRenderer,
            chartTitle = currentType.getLocalizedDisplayName(language),
            divisionalChartData = DivisionalChartCalculator.calculateDivisionalChart(chart, currentType),
            onDismiss = { showFullScreenChart = false }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = {
                // The title used to be clamped to a single line, which cut the
                // Nepali heading in half on a narrow dialog.
                Text(
                    text = stringResource(StringKeyDosha.DIVISIONAL_CHARTS_ABOUT),
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S22,
                    lineHeight = NeoVedicFontSizes.S28,
                    color = AppTheme.TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(StringKeyDosha.DIVISIONAL_CHARTS_ABOUT_DESC),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = AppTheme.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text(
                        text = stringResource(StringKey.BTN_CLOSE),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = NeoVedicFontSizes.S14,
                        color = AppTheme.AccentPrimary
                    )
                }
            },
            containerColor = AppTheme.CardBackground,
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
        )
    }
}

/** What the analyser produced for the varga currently on screen. */
private sealed interface VargaReading {
    data class Hora(val value: HoraAnalysis) : VargaReading
    data class Drekkana(val value: DrekkanaAnalysis) : VargaReading
    data class Navamsa(val value: NavamsaMarriageAnalysis) : VargaReading
    data class Dashamsa(val value: DashamsaAnalysis) : VargaReading
    data class Dwadasamsa(val value: DwadasamsaAnalysis) : VargaReading
    data class Generic(val value: GenericVargaAnalysis) : VargaReading
}

// ---------------------------------------------------------------------------
// Shared vocabulary
// ---------------------------------------------------------------------------

/** A card with an icon badge, a title, optional meta line and a verdict line. */
@Composable
private fun DvCard(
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

/** Small caps label with the sentence it introduces directly underneath. */
@Composable
private fun DvField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        KitFieldLabel(text = label)
        KitBody(text = value)
    }
}

/** A labelled block of chips. Wraps instead of scrolling sideways. */
@Composable
private fun DvChipField(label: String, items: List<String>, tint: Color) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitFieldLabel(text = label)
        ChipFlowRow {
            items.forEach { DvChip(text = it, tint = tint) }
        }
    }
}

@Composable
private fun DvChip(text: String, tint: Color) {
    Surface(
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, tint.copy(alpha = 0.30f)),
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
    ) {
        // No `softWrap = false` and no line clamp: a long industry name wraps
        // inside its own chip and the chip grows, rather than being cut.
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = AppTheme.TextPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/** Label on the left, figure on the right, magnitude bar underneath. */
@Composable
private fun DvMeterRow(label: String, value: String, fraction: Float, color: Color) {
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
private fun DvStrengthMeter(label: String, strength: Double) {
    val tone = strengthTone(strength)
    DvMeterRow(
        label = label,
        value = percentText(strength),
        fraction = (strength / 100.0).toFloat().coerceIn(0f, 1f),
        color = tone
    )
}

/** One planet placement rendered as sign, house and retrogression in words. */
@Composable
private fun DvPlanetRow(label: String, position: PlanetPosition?, language: Language) {
    KitDataRow(
        label = label,
        value = position?.let { positionText(it, language) }
            ?: stringResource(StringKeyAnalysis.UI_NONE),
        valueColor = if (position == null) AppTheme.TextMuted else AppTheme.TextPrimary
    )
}

@Composable
private fun positionText(position: PlanetPosition, language: Language): String {
    val house = stringResource(StringKeyDosha.DV_HOUSE_NUMBER_FMT, position.house.localized())
    val base = position.sign.getLocalizedName(language) + " · " + house
    return if (position.isRetrograde) {
        base + " · " + stringResource(StringKeyMatch.PLANETARY_STATUS_RETROGRADE)
    } else {
        base
    }
}

@Composable
private fun percentText(value: Double): String =
    value.toInt().coerceIn(0, 100).localized() + "%"

@Composable
private fun degreeText(value: Double): String {
    val whole = value.toInt()
    val minutes = ((value - whole) * 60.0).toInt().coerceIn(0, 59)
    return whole.localized() + stringResource(StringKeyUIExtra.DEGREE) + " " + minutes.localized() + "'"
}

@Composable
private fun planetNames(planets: List<Planet>, language: Language): String =
    if (planets.isEmpty()) stringResource(StringKeyAnalysis.DIVISIONAL_HOUSE_EMPTY)
    else planets.joinToString(" · ") { it.getLocalizedName(language) }

@Composable
private fun strengthTone(strength: Double): Color = when {
    strength >= 75.0 -> AppTheme.SuccessColor
    strength >= 50.0 -> AppTheme.AccentTeal
    strength >= 25.0 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

/** Closing block every tab ends with. */
private fun LazyListScope.dvRecommendations(items: List<String>) {
    if (items.isEmpty()) return
    item(key = "rec-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.SCREEN_RECOMMENDATIONS),
            count = items.size,
            modifier = Modifier.padding(top = ScreenSpacing.SectionGap - ScreenSpacing.CardGap)
        )
    }
    item(key = "rec-card") {
        KitCard {
            items.forEach { KitBullet(text = it, icon = Icons.Outlined.TipsAndUpdates) }
        }
    }
}

private fun LazyListScope.dvSection(key: String, titleKey: StringKeyInterface, count: Int? = null) {
    item(key = key) {
        SectionLabel(
            title = stringResource(titleKey),
            count = count,
            modifier = Modifier.padding(top = ScreenSpacing.SectionGap - ScreenSpacing.CardGap)
        )
    }
}

private fun LazyListScope.dvBulletCard(
    key: String,
    titleKey: StringKeyInterface,
    icon: ImageVector,
    items: List<String>
) {
    if (items.isEmpty()) return
    item(key = key) {
        DvCard(title = stringResource(titleKey), icon = icon, tint = AppTheme.TextMuted) {
            items.forEach { KitBullet(text = it) }
        }
    }
}

// ---------------------------------------------------------------------------
// D-2 Hora — wealth
// ---------------------------------------------------------------------------

private fun LazyListScope.dvHoraTab(analysis: HoraAnalysis, language: Language) {
    item(key = "hora-potential") {
        DvCard(
            title = stringResource(StringKeyDosha.HORA_POTENTIAL),
            icon = Icons.Outlined.AttachMoney,
            tint = AppTheme.AccentGold,
            meta = stringResource(StringKeyDosha.DIVISIONAL_WEALTH_ANALYSIS),
            status = {
                StatusLine(
                    label = analysis.overallWealthPotential.getLocalizedName(language),
                    color = wealthPotentialColor(analysis.overallWealthPotential)
                )
            }
        ) {
            // Both hora lords used to be computed and then thrown away.
            DvPlanetSignRow(
                label = stringResource(StringKeyDosha.DV_SECOND_LORD_HORA),
                sign = analysis.secondLordHoraSign?.getLocalizedName(language)
            )
            DvPlanetSignRow(
                label = stringResource(StringKeyDosha.DV_ELEVENTH_LORD_HORA),
                sign = analysis.eleventhLordHoraSign?.getLocalizedName(language)
            )
        }
    }

    item(key = "hora-sun") {
        DvCard(
            title = stringResource(StringKeyDosha.HORA_SUN_TITLE),
            icon = Icons.Outlined.WbSunny,
            tint = AppTheme.PlanetSun,
            meta = stringResource(StringKeyDosha.HORA_SUN_DESC)
        ) {
            DvChipField(
                label = stringResource(StringKeyDosha.HORA_SELF_EARNED),
                items = analysis.sunHoraPlanets.map { it.getLocalizedName(language) },
                tint = AppTheme.PlanetSun
            )
            if (analysis.sunHoraPlanets.isEmpty()) {
                KitBody(text = stringResource(StringKeyAnalysis.DIVISIONAL_HOUSE_EMPTY))
            }
        }
    }

    item(key = "hora-moon") {
        DvCard(
            title = stringResource(StringKeyDosha.HORA_MOON_TITLE),
            icon = Icons.Outlined.Brightness2,
            tint = AppTheme.PlanetMoon,
            meta = stringResource(StringKeyDosha.HORA_MOON_DESC)
        ) {
            DvChipField(
                label = stringResource(StringKeyDosha.HORA_INHERITED),
                items = analysis.moonHoraPlanets.map { it.getLocalizedName(language) },
                tint = AppTheme.PlanetMoon
            )
            if (analysis.moonHoraPlanets.isEmpty()) {
                KitBody(text = stringResource(StringKeyAnalysis.DIVISIONAL_HOUSE_EMPTY))
            }
        }
    }

    if (analysis.wealthIndicators.isNotEmpty()) {
        dvSection(
            key = "hora-ind-label",
            titleKey = StringKeyNative.LABEL_WEALTH_LORDS,
            count = analysis.wealthIndicators.size
        )
        items(analysis.wealthIndicators.size, key = { "hora-ind-$it" }) { index ->
            val indicator = analysis.wealthIndicators[index]
            DvCard(
                title = indicator.planet.getLocalizedName(language),
                icon = Icons.Outlined.Diamond,
                tint = AppTheme.AccentGold,
                meta = wealthTypeName(indicator.type)
            ) {
                DvStrengthMeter(
                    label = stringResource(StringKeyDosha.DIVISIONAL_STRENGTH_ASSESSMENT),
                    strength = indicator.strength
                )
                DvChipField(
                    label = stringResource(StringKeyDosha.HORA_WEALTH_SOURCES),
                    items = indicator.sources,
                    tint = AppTheme.AccentGold
                )
            }
        }
    }

    if (analysis.wealthTimingPeriods.isNotEmpty()) {
        dvSection(
            key = "hora-timing-label",
            titleKey = StringKeyDosha.DV_WEALTH_TIMING,
            count = analysis.wealthTimingPeriods.size
        )
        items(analysis.wealthTimingPeriods.size, key = { "hora-timing-$it" }) { index ->
            val period = analysis.wealthTimingPeriods[index]
            val favourable = period.favorableForWealth
            val tone = if (favourable) AppTheme.SuccessColor else AppTheme.WarningColor
            val verdict = if (favourable) {
                stringResource(StringKeyDosha.DV_FAVORABLE_FOR_WEALTH)
            } else {
                stringResource(StringKeyDosha.DV_CAUTION_FOR_WEALTH)
            }
            DvCard(
                title = period.planet.getLocalizedName(language),
                icon = Icons.Outlined.Schedule,
                tint = tone,
                meta = wealthTypeName(period.type),
                status = { StatusLine(label = verdict, color = tone) }
            ) {
                KitBody(text = period.periodDescription)
                DvChipField(
                    label = stringResource(StringKeyDosha.HORA_WEALTH_SOURCES),
                    items = period.wealthSources,
                    tint = tone
                )
            }
        }
    }

    dvRecommendations(analysis.recommendations)
}

@Composable
private fun DvPlanetSignRow(label: String, sign: String?) {
    KitDataRow(
        label = label,
        value = sign ?: stringResource(StringKeyAnalysis.UI_NONE),
        valueColor = if (sign == null) AppTheme.TextMuted else AppTheme.TextPrimary
    )
}

@Composable
private fun wealthTypeName(type: WealthType): String = when (type) {
    WealthType.SELF_EARNED -> stringResource(StringKeyDosha.HORA_SELF_EARNED)
    WealthType.INHERITED_LIQUID -> stringResource(StringKeyDosha.HORA_INHERITED)
}

@Composable
private fun wealthPotentialColor(potential: WealthPotential): Color = when (potential) {
    WealthPotential.EXCEPTIONAL -> AppTheme.AccentGold
    WealthPotential.HIGH -> AppTheme.SuccessColor
    WealthPotential.MODERATE -> AppTheme.AccentTeal
    WealthPotential.AVERAGE -> AppTheme.TextSecondary
    WealthPotential.LOW -> AppTheme.WarningColor
}

// ---------------------------------------------------------------------------
// D-3 Drekkana — siblings, courage, communication
// ---------------------------------------------------------------------------

private fun LazyListScope.dvDrekkanaTab(analysis: DrekkanaAnalysis, language: Language) {
    item(key = "d3-positions") {
        DvCard(
            title = stringResource(StringKeyDosha.VARGA_PLANETARY_POSITIONS),
            icon = Icons.Outlined.Insights,
            tint = AppTheme.AccentTeal
        ) {
            // Four placements the analyser produced that the old screen showed
            // nowhere at all.
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_MARS_IN_D3),
                position = analysis.marsInDrekkana,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_THIRD_LORD_D3),
                position = analysis.thirdLordPosition,
                language = language
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.DV_THIRD_HOUSE_PLANETS),
                value = planetNames(analysis.thirdHousePlanets.map { it.planet }, language)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.DV_ELEVENTH_HOUSE_PLANETS),
                value = planetNames(analysis.eleventhHousePlanets.map { it.planet }, language)
            )
        }
    }

    item(key = "d3-courage") {
        val courage = analysis.courageAnalysis
        DvCard(
            title = stringResource(StringKeyDosha.DREKKANA_COURAGE_TITLE),
            icon = Icons.Outlined.Shield,
            tint = courageColor(courage.overallCourageLevel),
            meta = stringResource(StringKeyDosha.COURAGE_LEVEL),
            status = {
                StatusLine(
                    label = courage.overallCourageLevel.getLocalizedName(language),
                    color = courageColor(courage.overallCourageLevel)
                )
            }
        ) {
            DvStrengthMeter(
                label = stringResource(StringKeyDosha.DV_MARS_STRENGTH),
                strength = courage.marsStrength
            )
            DvField(
                label = stringResource(StringKeyDosha.COURAGE_INITIATIVE),
                value = courage.initiativeAbility
            )
            DvField(
                label = stringResource(StringKeyDosha.COURAGE_PHYSICAL),
                value = courage.physicalCourage
            )
            DvField(
                label = stringResource(StringKeyDosha.COURAGE_MENTAL),
                value = courage.mentalCourage
            )
        }
    }

    item(key = "d3-siblings") {
        val siblings = analysis.siblingIndicators
        DvCard(
            title = stringResource(StringKeyDosha.DIVISIONAL_SIBLING_ANALYSIS),
            icon = Icons.Outlined.ChildCare,
            tint = relationshipColor(siblings.relationshipQuality),
            meta = stringResource(StringKeyDosha.DREKKANA_RELATIONSHIP),
            status = {
                StatusLine(
                    label = siblings.relationshipQuality.getLocalizedName(language),
                    color = relationshipColor(siblings.relationshipQuality)
                )
            }
        ) {
            // Counts used to sit in three fixed-width columns under
            // `SpaceEvenly`, each clamped to one line; they are plain rows now.
            KitDataRow(
                label = stringResource(StringKeyDosha.DREKKANA_YOUNGER),
                value = rangeText(siblings.estimatedYoungerSiblings.first, siblings.estimatedYoungerSiblings.last)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.DREKKANA_ELDER),
                value = rangeText(siblings.estimatedElderSiblings.first, siblings.estimatedElderSiblings.last)
            )
            DvChipField(
                label = stringResource(StringKeyDosha.DV_YOUNGER_SIBLING_PLANETS),
                items = siblings.youngerSiblingPlanets.map { it.getLocalizedName(language) },
                tint = AppTheme.AccentTeal
            )
            DvChipField(
                label = stringResource(StringKeyDosha.DV_ELDER_SIBLING_PLANETS),
                items = siblings.elderSiblingPlanets.map { it.getLocalizedName(language) },
                tint = AppTheme.AccentTeal
            )
            siblings.siblingWelfareIndicators.forEach { KitBullet(text = it) }
        }
    }

    item(key = "d3-communication") {
        val comm = analysis.communicationSkills
        DvCard(
            title = stringResource(StringKeyDosha.DREKKANA_COMMUNICATION_TITLE),
            icon = Icons.Outlined.RecordVoiceOver,
            tint = AppTheme.AccentPrimary,
            meta = stringResource(StringKeyDosha.DREKKANA_OVERALL),
            status = {
                StatusLine(
                    label = comm.overallSkillLevel,
                    color = AppTheme.AccentPrimary
                )
            }
        ) {
            DvStrengthMeter(
                label = stringResource(StringKeyNative.LABEL_MERCURY_STRENGTH),
                strength = comm.mercuryStrength
            )
            DvField(
                label = stringResource(StringKeyDosha.DREKKANA_WRITING),
                value = comm.writingAbility
            )
            DvField(
                label = stringResource(StringKeyDosha.DREKKANA_SPEAKING),
                value = comm.speakingAbility
            )
            DvChipField(
                label = stringResource(StringKeyDosha.DREKKANA_ARTISTIC_TALENTS),
                items = comm.artisticTalents,
                tint = AppTheme.AccentPrimary
            )
        }
    }

    dvBulletCard(
        key = "d3-journeys",
        titleKey = StringKeyDosha.DREKKANA_SHORT_JOURNEYS,
        icon = Icons.Outlined.Flight,
        items = analysis.shortJourneyIndicators
    )

    dvRecommendations(analysis.recommendations)
}

@Composable
private fun rangeText(first: Int, last: Int): String =
    if (first == last) first.localized() else first.localized() + "-" + last.localized()

@Composable
private fun courageColor(level: CourageLevel): Color = when (level) {
    CourageLevel.EXCEPTIONAL -> AppTheme.AccentGold
    CourageLevel.HIGH -> AppTheme.SuccessColor
    CourageLevel.MODERATE -> AppTheme.AccentTeal
    CourageLevel.LOW -> AppTheme.WarningColor
    CourageLevel.VERY_LOW -> AppTheme.ErrorColor
}

@Composable
private fun relationshipColor(quality: RelationshipQuality): Color = when (quality) {
    RelationshipQuality.EXCELLENT -> AppTheme.AccentGold
    RelationshipQuality.GOOD -> AppTheme.SuccessColor
    RelationshipQuality.NEUTRAL -> AppTheme.AccentTeal
    RelationshipQuality.CHALLENGING -> AppTheme.WarningColor
    RelationshipQuality.DIFFICULT -> AppTheme.ErrorColor
}

// ---------------------------------------------------------------------------
// D-9 Navamsa — marriage
// ---------------------------------------------------------------------------

private fun LazyListScope.dvNavamsaTab(analysis: NavamsaMarriageAnalysis, language: Language) {
    item(key = "d9-key-planets") {
        DvCard(
            title = stringResource(StringKeyDosha.NAVAMSA_KEY_PLANETS_TITLE),
            icon = Icons.Outlined.Favorite,
            tint = AppTheme.LifeAreaLove
        ) {
            DvPlanetRow(
                label = stringResource(StringKeyDosha.NAVAMSA_VENUS),
                position = analysis.venusInNavamsa,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.NAVAMSA_JUPITER),
                position = analysis.jupiterInNavamsa,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.NAVAMSA_7TH_LORD_LABEL),
                position = analysis.seventhLordNavamsa,
                language = language
            )
            // Three more placements the old layout computed and discarded.
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_NAVAMSA_LAGNA_LORD),
                position = analysis.navamsaLagnaLordPosition,
                language = language
            )
            DvPlanetSignRow(
                label = stringResource(StringKeyDosha.NAVAMSA_UPAPADA),
                sign = analysis.upapadaSign.getLocalizedName(language)
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_UPAPADA_LORD),
                position = analysis.upapadaLordNavamsa,
                language = language
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAVAMSA_DARAKARAKA),
                value = analysis.darakaraka.getLocalizedName(language)
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.NAVAMSA_DARAKARAKA),
                position = analysis.darakarakaNavamsa,
                language = language
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAVAMSA_DIRECTION),
                value = analysis.spouseDirection
            )
        }
    }

    item(key = "d9-spouse") {
        val spouse = analysis.spouseCharacteristics
        DvCard(
            title = stringResource(StringKeyDosha.NAVAMSA_SPOUSE_TITLE),
            icon = Icons.Outlined.Psychology,
            tint = AppTheme.AccentPrimary
        ) {
            DvField(
                label = stringResource(StringKeyDosha.NAVAMSA_NATURE),
                value = spouse.generalNature
            )
            DvField(
                label = stringResource(StringKeyDosha.NAVAMSA_PHYSICAL_TRAITS),
                value = spouse.physicalTraits
            )
            DvField(
                label = stringResource(StringKeyDosha.NAVAMSA_FAMILY_BACKGROUND),
                value = spouse.familyBackground
            )
            DvChipField(
                label = stringResource(StringKeyDosha.NAVAMSA_PROBABLE_PROFESSIONS),
                items = spouse.probableProfessions,
                tint = AppTheme.AccentPrimary
            )
        }
    }

    item(key = "d9-timing") {
        val timing = analysis.marriageTimingFactors
        DvCard(
            title = stringResource(StringKeyDosha.NAVAMSA_TIMING_TITLE),
            icon = Icons.Outlined.Schedule,
            tint = AppTheme.AccentGold
        ) {
            // These three used to be a `SpaceEvenly` row of stat columns whose
            // labels were clamped to one line and lost their ends.
            DvStrengthMeter(
                label = stringResource(StringKeyNative.LABEL_VENUS_STRENGTH),
                strength = timing.venusNavamsaStrength
            )
            DvStrengthMeter(
                label = stringResource(StringKeyDosha.DV_SEVENTH_LORD_STRENGTH),
                strength = timing.seventhLordStrength
            )
            DvStrengthMeter(
                label = stringResource(StringKeyDosha.DV_DARAKARAKA_STRENGTH),
                strength = timing.darakarakaStrength
            )
            DvChipField(
                label = stringResource(StringKeyDosha.NAVAMSA_FAVORABLE_DASHA),
                items = timing.favorableDashaPlanets.map { it.getLocalizedName(language) },
                tint = AppTheme.AccentGold
            )
            DvField(
                label = stringResource(StringKeyDosha.DV_TRANSIT_CONSIDERATIONS),
                value = timing.transitConsiderations
            )
            DvField(
                label = stringResource(StringKeyDosha.DV_MUHURTA_COMPATIBILITY),
                value = analysis.marriageMuhurtaCompatibility
            )
        }
    }

    item(key = "d9-multiple") {
        val multiple = analysis.multipleMarriageIndicators
        val tone = if (multiple.hasStrongIndicators) AppTheme.WarningColor else AppTheme.SuccessColor
        DvCard(
            title = stringResource(StringKeyDosha.NAVAMSA_RELATIONSHIP_STABILITY),
            icon = Icons.Outlined.Balance,
            tint = tone
        ) {
            if (multiple.riskFactors.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyDosha.NAVAMSA_AREAS_ATTENTION))
                multiple.riskFactors.forEach {
                    KitBullet(text = it, markerColor = tone, textColor = AppTheme.TextSecondary)
                }
            }
            if (multiple.mitigatingFactors.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyDosha.NAVAMSA_PROTECTIVE_FACTORS))
                multiple.mitigatingFactors.forEach {
                    KitBullet(text = it, markerColor = AppTheme.SuccessColor, textColor = AppTheme.TextSecondary)
                }
            }
            if (multiple.riskFactors.isEmpty() && multiple.mitigatingFactors.isEmpty()) {
                KitBody(text = stringResource(StringKeyAnalysis.UI_NONE))
            }
        }
    }

    dvRecommendations(analysis.recommendations)
}

// ---------------------------------------------------------------------------
// D-10 Dashamsa — career
// ---------------------------------------------------------------------------

private fun LazyListScope.dvDashamsaTab(analysis: DashamsaAnalysis, language: Language) {
    item(key = "d10-positions") {
        DvCard(
            title = stringResource(StringKeyDosha.DASHAMSA_CAREER_HOUSES),
            icon = Icons.Outlined.Work,
            tint = AppTheme.AccentPrimary
        ) {
            DvPlanetSignRow(
                label = stringResource(StringKeyDosha.DASHAMSA_LAGNA_LORD),
                sign = analysis.dashamsaLagna.getLocalizedName(language)
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DASHAMSA_10TH_LORD),
                position = analysis.tenthLordInDashamsa,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_SUN_IN_D10),
                position = analysis.sunInDashamsa,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_SATURN_IN_D10),
                position = analysis.saturnInDashamsa,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_MERCURY_IN_D10),
                position = analysis.mercuryInDashamsa,
                language = language
            )
        }
    }

    if (analysis.careerTypes.isNotEmpty()) {
        dvSection(
            key = "d10-types-label",
            titleKey = StringKeyDosha.DIVISIONAL_CAREER_ANALYSIS,
            count = analysis.careerTypes.size
        )
        items(analysis.careerTypes.size, key = { "d10-type-$it" }) { index ->
            val career = analysis.careerTypes[index]
            DvCard(
                title = career.name,
                icon = Icons.Outlined.Business,
                tint = AppTheme.AccentTeal,
                status = {
                    StatusLine(
                        label = career.suitability,
                        color = AppTheme.AccentTeal,
                        detail = stringResource(StringKeyDosha.DV_SUITABILITY)
                    )
                }
            ) {
                // `industries.take(3)` used to silently drop the rest.
                DvChipField(
                    label = stringResource(StringKeyDosha.DV_INDUSTRIES),
                    items = career.industries,
                    tint = AppTheme.AccentTeal
                )
            }
        }
    }

    if (analysis.industryMappings.isNotEmpty()) {
        item(key = "d10-industry-map") {
            DvCard(
                title = stringResource(StringKeyDosha.DV_INDUSTRY_MAP),
                icon = Icons.Outlined.Insights,
                tint = AppTheme.AccentGold
            ) {
                analysis.industryMappings.forEach { (planet, industries) ->
                    DvChipField(
                        label = planet.getLocalizedName(language),
                        items = industries,
                        tint = AppTheme.AccentGold
                    )
                }
            }
        }
    }

    item(key = "d10-business") {
        val split = analysis.businessVsServiceAptitude
        DvCard(
            title = stringResource(StringKeyDosha.DASHAMSA_BUSINESS_VS_SERVICE),
            icon = Icons.Outlined.Balance,
            tint = AppTheme.AccentPrimary
        ) {
            // Was a single split bar with the two percentages typeset inside
            // its segments, so the smaller share had no room for its number.
            DvMeterRow(
                label = stringResource(StringKeyDosha.DASHAMSA_BUSINESS),
                value = percentText(split.businessAptitude.toDouble()),
                fraction = (split.businessAptitude / 100f).coerceIn(0f, 1f),
                color = AppTheme.AccentGold
            )
            DvMeterRow(
                label = stringResource(StringKeyDosha.DASHAMSA_SERVICE),
                value = percentText(split.serviceAptitude.toDouble()),
                fraction = (split.serviceAptitude / 100f).coerceIn(0f, 1f),
                color = AppTheme.AccentTeal
            )
            KitNote(text = split.recommendation, icon = Icons.Outlined.Lightbulb)
            DvChipField(
                label = stringResource(StringKeyDosha.DV_BUSINESS_SECTORS),
                items = split.businessSectors,
                tint = AppTheme.AccentGold
            )
        }
    }

    item(key = "d10-govt") {
        val govt = analysis.governmentServicePotential
        DvCard(
            title = stringResource(StringKeyDosha.DASHAMSA_GOVT_SERVICE_TITLE),
            icon = Icons.Filled.AccountBalance,
            tint = AppTheme.AccentPrimary,
            meta = stringResource(StringKeyDosha.DASHAMSA_POTENTIAL),
            status = { StatusLine(label = govt.potential, color = AppTheme.AccentPrimary) }
        ) {
            govt.favorableFactors.forEach { KitBullet(text = it) }
            DvChipField(
                label = stringResource(StringKeyDosha.DASHAMSA_RECOMMENDED_AREAS),
                items = govt.recommendedDepartments,
                tint = AppTheme.AccentPrimary
            )
        }
    }

    if (analysis.careerPeakPeriods.isNotEmpty()) {
        dvSection(
            key = "d10-peaks-label",
            titleKey = StringKeyDosha.DV_CAREER_PEAKS,
            count = analysis.careerPeakPeriods.size
        )
        items(analysis.careerPeakPeriods.size, key = { "d10-peak-$it" }) { index ->
            val peak = analysis.careerPeakPeriods[index]
            DvCard(
                title = peak.planet.getLocalizedName(language),
                icon = Icons.Outlined.TrendingUp,
                tint = AppTheme.SuccessColor,
                status = { StatusLine(label = peak.significance, color = AppTheme.SuccessColor) }
            ) {
                KitBody(text = peak.description)
            }
        }
    }

    dvBulletCard(
        key = "d10-multiple",
        titleKey = StringKeyDosha.DV_MULTIPLE_CAREERS,
        icon = Icons.Outlined.Insights,
        items = analysis.multipleCareerIndicators
    )

    dvBulletCard(
        key = "d10-strengths",
        titleKey = StringKeyDosha.DASHAMSA_PROFESSIONAL_STRENGTHS,
        icon = Icons.Outlined.Shield,
        items = analysis.professionalStrengths
    )

    dvRecommendations(analysis.recommendations)
}

// ---------------------------------------------------------------------------
// D-12 Dwadasamsa — parents and lineage
// ---------------------------------------------------------------------------

private fun LazyListScope.dvDwadasamsaTab(analysis: DwadasamsaAnalysis, language: Language) {
    item(key = "d12-positions") {
        DvCard(
            title = stringResource(StringKeyDosha.VARGA_PLANETARY_POSITIONS),
            icon = Icons.Outlined.Insights,
            tint = AppTheme.AccentTeal
        ) {
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DWADASAMSA_SUN_POSITION),
                position = analysis.sunInDwadasamsa,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DWADASAMSA_MOON_POSITION),
                position = analysis.moonInDwadasamsa,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_NINTH_LORD_D12),
                position = analysis.ninthLordPosition,
                language = language
            )
            DvPlanetRow(
                label = stringResource(StringKeyDosha.DV_FOURTH_LORD_D12),
                position = analysis.fourthLordPosition,
                language = language
            )
        }
    }

    item(key = "d12-father") {
        DvParentCard(
            title = stringResource(StringKeyDosha.DWADASAMSA_FATHER),
            icon = Icons.Outlined.WbSunny,
            tint = AppTheme.PlanetSun,
            parent = analysis.fatherAnalysis
        )
    }

    item(key = "d12-mother") {
        DvParentCard(
            title = stringResource(StringKeyDosha.DWADASAMSA_MOTHER),
            icon = Icons.Outlined.Brightness2,
            tint = AppTheme.PlanetMoon,
            parent = analysis.motherAnalysis
        )
    }

    item(key = "d12-inheritance") {
        val inheritance = analysis.inheritanceIndicators
        DvCard(
            title = stringResource(StringKeyDosha.DWADASAMSA_INHERITANCE_TITLE),
            icon = Icons.Outlined.Diamond,
            tint = AppTheme.AccentGold,
            meta = stringResource(StringKeyDosha.DWADASAMSA_POTENTIAL),
            status = { StatusLine(label = inheritance.potential, color = AppTheme.AccentGold) }
        ) {
            DvChipField(
                label = stringResource(StringKeyDosha.DWADASAMSA_SOURCES),
                items = inheritance.sources,
                tint = AppTheme.AccentGold
            )
            DvField(
                label = stringResource(StringKeyDosha.DWADASAMSA_TIMING),
                value = inheritance.timing
            )
        }
    }

    dvBulletCard(
        key = "d12-property",
        titleKey = StringKeyDosha.DWADASAMSA_ANCESTRAL_PROPERTY,
        icon = Icons.Outlined.Home,
        items = analysis.ancestralPropertyIndicators
    )

    dvBulletCard(
        key = "d12-lineage",
        titleKey = StringKeyDosha.DV_FAMILY_LINEAGE,
        icon = Icons.Outlined.MenuBook,
        items = analysis.familyLineageInsights
    )

    item(key = "d12-longevity") {
        val longevity = analysis.parentalLongevityIndicators
        DvCard(
            title = stringResource(StringKeyDosha.DWADASAMSA_LONGEVITY_TITLE),
            icon = Icons.Outlined.HealthAndSafety,
            tint = AppTheme.AccentTeal
        ) {
            DvField(
                label = stringResource(StringKeyDosha.DWADASAMSA_FATHER),
                value = longevity.fatherLongevity
            )
            DvField(
                label = stringResource(StringKeyDosha.DWADASAMSA_MOTHER),
                value = longevity.motherLongevity
            )
            longevity.healthConcerns.forEach {
                KitBullet(text = it, markerColor = AppTheme.WarningColor)
            }
        }
    }

    dvRecommendations(analysis.recommendations)
}

@Composable
private fun DvParentCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    parent: ParentAnalysis
) {
    DvCard(
        title = title,
        icon = icon,
        tint = tint,
        // `ParentAnalysis.parent` names which parent the block describes and
        // was never shown, so both cards read identically at a glance.
        meta = parent.parent,
        status = { StatusLine(label = parent.overallWellbeing, color = tint) }
    ) {
        DvStrengthMeter(
            label = stringResource(StringKeyDosha.DWADASAMSA_SIGNIFICATOR),
            strength = parent.significatorStrength
        )
        DvStrengthMeter(
            label = stringResource(StringKeyDosha.DWADASAMSA_HOUSE_LORD),
            strength = parent.houseLordStrength
        )
        DvField(
            label = stringResource(StringKeyDosha.DWADASAMSA_CHARACTERISTICS),
            value = parent.characteristics
        )
        DvField(
            label = stringResource(StringKeyDosha.DWADASAMSA_RELATIONSHIP),
            value = parent.relationship
        )
    }
}

// ---------------------------------------------------------------------------
// Every other varga
// ---------------------------------------------------------------------------

private fun LazyListScope.dvGenericTab(analysis: GenericVargaAnalysis, language: Language) {
    item(key = "gen-overview") {
        DvCard(
            title = analysis.vargaType.getLocalizedDisplayName(language),
            icon = Icons.Outlined.Insights,
            tint = AppTheme.AccentPrimary,
            meta = analysis.description.takeIf { it.isNotBlank() }
        ) {
            DvPlanetSignRow(
                label = stringResource(StringKeyAnalysis.CHART_ASCENDANT_LAGNA),
                sign = analysis.ascendantSign.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.DV_ASCENDANT_DEGREE),
                value = degreeText(analysis.ascendantLongitude % 30.0)
            )
            DvPlanetSignRow(
                label = stringResource(StringKeyAnalysis.DIVISIONAL_DOMINANT_PLANET),
                sign = analysis.dominantPlanet?.getLocalizedName(language)
            )
            DvStrengthMeter(
                label = stringResource(StringKeyAnalysis.DIVISIONAL_OVERALL_STRENGTH),
                strength = analysis.overallStrengthScore.toDouble()
            )
        }
    }

    if (analysis.vargottamaPlanets.isNotEmpty()) {
        item(key = "gen-vargottama") {
            DvCard(
                title = stringResource(StringKeyAnalysis.DIVISIONAL_VARGOTTAMA_PLANETS),
                icon = Icons.Outlined.Star,
                tint = AppTheme.AccentGold,
                meta = stringResource(StringKeyAnalysis.DIVISIONAL_PLANETS_SAME_SIGN_DESC)
            ) {
                ChipFlowRow {
                    analysis.vargottamaPlanets.forEach {
                        DvChip(text = it.getLocalizedName(language), tint = AppTheme.AccentGold)
                    }
                }
            }
        }
    }

    if (analysis.planetPositions.isNotEmpty()) {
        item(key = "gen-positions") {
            // The whole planet table was computed on every tab and rendered
            // nowhere; it is the point of a divisional chart.
            DvCard(
                title = stringResource(StringKeyAnalysis.CHART_PLANETARY_POSITIONS),
                icon = Icons.Outlined.Insights,
                tint = AppTheme.AccentTeal
            ) {
                analysis.planetPositions.forEach { position ->
                    KitDataRow(
                        label = position.planet.getLocalizedName(language),
                        value = positionText(position, language)
                    )
                }
            }
        }
    }

    if (analysis.houseAnalysis.isNotEmpty()) {
        item(key = "gen-houses") {
            // Used to be a two-column `chunked(2)` grid that left a half-width
            // orphan on an odd count and never showed status or house lord.
            DvCard(
                title = stringResource(StringKeyAnalysis.DIVISIONAL_HOUSE_PLACEMENTS),
                icon = Icons.Outlined.Home,
                tint = AppTheme.AccentPrimary
            ) {
                analysis.houseAnalysis.forEach { house ->
                    DvHouseBlock(house = house, language = language)
                }
            }
        }
    }

    dvBulletCard(
        key = "gen-significations",
        titleKey = StringKeyDosha.DV_KEY_SIGNIFICATIONS,
        icon = Icons.Outlined.Lightbulb,
        items = analysis.keySignifications
    )

    dvRecommendations(analysis.recommendations)
}

@Composable
private fun DvHouseBlock(house: HouseAnalysisSummary, language: Language) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Text(
                text = stringResource(StringKeyDosha.DV_HOUSE_NUMBER_FMT, house.houseNumber.localized()),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = house.houseLord.getLocalizedName(language),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.End
            )
        }
        KitBody(text = planetNames(house.planetsInHouse, language))
        if (house.status.isNotBlank()) {
            KitFieldLabel(text = house.status, color = AppTheme.TextSubtle)
        }
    }
}
