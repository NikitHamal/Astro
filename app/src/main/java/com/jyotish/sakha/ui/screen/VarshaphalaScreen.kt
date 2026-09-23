package com.jyotish.sakha.ui.screen

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.varshaphala.*
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaCalculator
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ephemeris.varshaphala.TajikaYogaCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily

/**
 * VarshaphalaScreen - Annual Horoscope (Tajika System)
 *
 * This screen uses VarshaphalaCalculator for all astronomical calculations
 * and displays comprehensive annual horoscope with:
 * - Solar Return Chart
 * - Year Lord & Muntha
 * - Tajika Aspects & Yogas
 * - Sahams (Arabic Parts)
 * - Mudda Dasha (Annual Periods)
 * - House-wise Predictions
 */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VarshaphalaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val calculator = remember { VarshaphalaCalculator(context) }
    val zoneId = remember(chart) { resolveZoneId(chart?.birthData?.timezone) }

    val currentYear = LocalDate.now(zoneId).year
    val birthYear = chart?.birthData?.dateTime?.year ?: currentYear
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var varshaphalaResult by remember { mutableStateOf<VarshaphalaResult?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        stringResource(StringKeyMatch.TAB_OVERVIEW),
        stringResource(StringKeyMatch.TAB_TAJIKA),
        stringResource(StringKeyMatch.TAB_SAHAMS),
        stringResource(StringKeyMatch.TAB_DASHA),
        stringResource(StringKeyMatch.TAB_HOUSES)
    )

    val lang = currentLanguage()
    LaunchedEffect(chart, selectedYear, lang) {
        if (chart != null && selectedYear >= birthYear) {
            isLoading = true
            error = null
            withContext(Dispatchers.IO) {
                try {
                    varshaphalaResult = calculator.calculateVarshaphala(chart, selectedYear, lang)
                } catch (e: Exception) {
                    error = StringResources.get(StringKeyAnalysis.ERROR_CALCULATION, lang, e.message ?: "Unknown error")
                }
            }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyMatch.VARSHAPHALA_TITLE),
                subtitle = varshaphalaResult?.let { stringResource(StringKey.VARSHAPHALA_AGE, it.age) },
                onBack = onBack,
                actions = {
                    varshaphalaResult?.let { result ->
                        YearRatingBadge(result.yearRating)
                    }
                }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        if (chart == null) {
            EmptyState()
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            YearSelector(
                currentYear = selectedYear,
                birthYear = birthYear,
                referenceYear = currentYear,
                onYearChange = { selectedYear = it }
            )

            if (isLoading) {
                LoadingState()
                return@Scaffold
            }

            error?.let { errorMsg ->
                ErrorState(errorMsg) { selectedYear = currentYear }
                return@Scaffold
            }

            val tabItems = tabs.map { TabItem(title = it, accentColor = AppTheme.AccentPrimary) }
            
            ModernPillTabRow(
                tabs = tabItems,
                selectedIndex = selectedTab,
                onTabSelected = { selectedTab = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            
            HorizontalDivider(color = AppTheme.DividerColor.copy(alpha = 0.3f))

            varshaphalaResult?.let { result ->
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val direction = if (targetState > initialState) 1 else -1
                        slideInHorizontally { direction * it / 4 } + fadeIn() togetherWith
                                slideOutHorizontally { -direction * it / 4 } + fadeOut()
                    },
                    label = "tab_transition"
                ) { tab ->
                    when (tab) {
                        0 -> OverviewTab(result)
                        1 -> TajikaAspectsTab(result)
                        2 -> SahamsTab(result)
                        3 -> DashaTab(result)
                        4 -> HousesTab(result)
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// COMMON UI COMPONENTS
// -----------------------------------------------------------------------------

@Composable
private fun YearRatingBadge(rating: Float) {
    val color = when {
        rating >= 4.0f -> AppTheme.SuccessColor
        rating >= 3.0f -> AppTheme.AccentGold
        rating >= 2.0f -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }

    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        modifier = Modifier.padding(end = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                String.format("%.1f", rating),
                fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun YearSelector(
    currentYear: Int,
    birthYear: Int,
    referenceYear: Int,
    onYearChange: (Int) -> Unit
) {
    val maxYear = referenceYear + 10
    val years = (birthYear..maxYear).toList()
    val scrollState = rememberScrollState()
    val currentYearIndex = years.indexOf(currentYear)

    LaunchedEffect(currentYearIndex) {
        if (currentYearIndex >= 0) {
            scrollState.animateScrollTo(currentYearIndex * 80)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (currentYear > birthYear) onYearChange(currentYear - 1) },
                    enabled = currentYear > birthYear
                ) {
                    Icon(
                        Icons.Filled.ChevronLeft,
                        contentDescription = stringResource(StringKeyMatch.NAV_PREVIOUS_YEAR),
                        tint = if (currentYear > birthYear) AppTheme.TextPrimary else AppTheme.TextSubtle
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(StringKeyAnalysis.VARSHAPHALA_YEAR_RANGE, currentYear, currentYear + 1),
                        fontFamily = CinzelDecorativeFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S21,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        stringResource(StringKeyMatch.VARSHAPHALA_YEAR_OF_LIFE, currentYear - birthYear + 1),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextMuted
                    )
                }

                IconButton(
                    onClick = { if (currentYear < maxYear) onYearChange(currentYear + 1) },
                    enabled = currentYear < maxYear
                ) {
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = stringResource(StringKeyMatch.NAV_NEXT_YEAR),
                        tint = if (currentYear < maxYear) AppTheme.TextPrimary else AppTheme.TextSubtle
                    )
                }
            }

            Row(
                modifier = Modifier
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                years.forEach { year ->
                    val isSelected = year == currentYear
                    val isFuture = year > referenceYear

                    com.jyotish.sakha.ui.components.common.NeoVedicChoicePill(
                        selected = isSelected,
                        onClick = { onYearChange(year) },
                        label = {
                            Text(
                                year.toString(),
                                fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppTheme.AccentPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = AppTheme.AccentPrimary
                        ),
                        border = if (isFuture) FilterChipDefaults.filterChipBorder(
                            borderColor = AppTheme.AccentGold.copy(alpha = 0.5f),
                            enabled = true,
                            selected = isSelected
                        ) else null
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                Icons.Outlined.WbSunny,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                stringResource(StringKeyAnalysis.VARSHAPHALA_NO_CHART),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(StringKeyAnalysis.VARSHAPHALA_NO_CHART_DESC),
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun resolveZoneId(timezone: String?): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = AppTheme.AccentPrimary,
                modifier = Modifier.size(48.dp),
                strokeWidth = 3.dp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                stringResource(StringKey.VARSHAPHALA_COMPUTING),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.Medium,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                stringResource(StringKey.VARSHAPHALA_COMPUTING_DESC),
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = AppTheme.ErrorColor,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                stringResource(StringKey.VARSHAPHALA_ERROR),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.ErrorColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                message,
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedButton(
                onClick = onRetry,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppTheme.AccentPrimary)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(StringKeyAnalysis.VARSHA_RESET_YEAR))
            }
        }
    }
}

// -----------------------------------------------------------------------------
// OVERVIEW TAB
// -----------------------------------------------------------------------------

@Composable
private fun OverviewTab(result: VarshaphalaResult) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item { SolarReturnCard(result) }
        item { YearLordMunthaCard(result) }
        item { AnnualChartVisualization(result) }
        item { PanchaVargiyaBalaCard(result) }
        item { TriPatakiChakraCard(result) }
        item { MajorThemesCard(result) }
        item { MonthsCard(result) }
        item { KeyDatesCard(result) }
        item { OverallPredictionCard(result) }
    }
}

@Composable
private fun SolarReturnCard(result: VarshaphalaResult) {
    val locale = varshaphalaLocale()
    val language = currentLanguage()
    val dateFormatter = DateTimeFormatter.ofPattern(stringResource(StringKeyAnalysis.VARSHA_FORMAT_DATE_FULL), locale)
    val timeFormatter = DateTimeFormatter.ofPattern(stringResource(StringKeyAnalysis.VARSHA_FORMAT_TIME_FULL), locale)
    val returnTime = result.solarReturnChart.solarReturnTime

    KitCard {
        KitCardHeader(
            title = stringResource(StringKey.VARSHAPHALA_SOLAR_RETURN),
            meta = stringResource(StringKeyAnalysis.VARSHAPHALA_SUN_RETURNS),
            badge = { KitIconBadge(icon = Icons.Outlined.WbSunny, color = AppTheme.PlanetSun) },
            trailing = {
                Text(
                    text = stringResource(StringKeyAnalysis.VARSHAPHALA_AGE_FORMAT, result.age),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                    lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S24,
                    color = AppTheme.AccentPrimary,
                    maxLines = 1
                )
            }
        )

        KitInnerDivider()

        // Two 50%-width InfoChips used to hold these values, which left a 14sp
        // "Pisces 12°34'" about 130dp to sit in. Label left, value right means
        // both sides can use the full card width and neither gets chopped.
        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            KitDataRow(
                label = stringResource(StringKeyAnalysis.VARSHAPHALA_RETURN_DATE),
                value = returnTime.format(dateFormatter) + "\n" + returnTime.format(timeFormatter)
            )
            KitDataRow(
                label = stringResource(StringKey.CHART_ASCENDANT),
                value = stringResource(
                    StringKeyAnalysis.VARSHA_SIGN_DEGREE_FORMAT,
                    result.solarReturnChart.ascendant.getLocalizedName(language),
                    result.solarReturnChart.ascendantDegree
                )
            )
            KitDataRow(
                label = stringResource(StringKey.PLANET_MOON),
                value = result.solarReturnChart.moonSign.getLocalizedName(language) +
                    " · " + result.solarReturnChart.moonNakshatra
            )
        }
    }
}

@Composable
private fun YearLordMunthaCard(result: VarshaphalaResult) {
    val language = currentLanguage()
    val yearLordColor = getPlanetColor(result.yearLord)
    val munthaLordColor = getPlanetColor(result.muntha.lord)

    KitCard {
        // Year lord.
        KitFieldLabel(text = stringResource(StringKey.VARSHAPHALA_YEAR_LORD))
        KitCardHeader(
            title = result.yearLord.getLocalizedName(language),
            badge = {
                KitBadge(
                    text = result.yearLord.getLocalizedName(language).take(2),
                    color = yearLordColor
                )
            },
            status = {
                StatusLine(
                    label = result.yearLordStrength,
                    color = getStrengthColor(result.yearLordStrength, language),
                    detail = stringResource(StringKeyAnalysis.VARSHAPHALA_IN_HOUSE, result.yearLordHouse)
                )
            }
        )
        if (result.yearLordDignity.isNotBlank()) {
            KitBody(result.yearLordDignity)
        }

        KitInnerDivider()

        // Muntha. The lord used to sit in a right-hand column under
        // SpaceBetween, so it stole width from the sign name beside it.
        KitFieldLabel(text = stringResource(StringKey.VARSHAPHALA_MUNTHA))
        KitCardHeader(
            title = result.muntha.sign.getLocalizedName(language),
            meta = stringResource(
                StringKeyAnalysis.VARSHA_MUNTHA_POS_FORMAT,
                result.muntha.house,
                result.muntha.degree
            ),
            badge = { KitIconBadge(icon = Icons.Outlined.Adjust, color = AppTheme.AccentGold) },
            status = {
                StatusLine(
                    label = stringResource(
                        StringKeyAnalysis.VARSHAPHALA_LORD_PREFIX,
                        result.muntha.lord.getLocalizedName(language)
                    ),
                    color = munthaLordColor,
                    detail = stringResource(StringKeyAnalysis.VARSHAPHALA_IN_HOUSE, result.muntha.lordHouse)
                )
            }
        )
        if (result.muntha.themes.isNotEmpty()) {
            // Was a LazyRow of softWrap = false chips inside a weighted column,
            // so every theme past the second scrolled off with no affordance.
            ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                result.muntha.themes.forEach { theme ->
                    VarshaTag(label = theme, tone = AppTheme.AccentGold)
                }
            }
        }
        if (result.muntha.interpretation.isNotBlank()) {
            KitBody(result.muntha.interpretation)
        }
    }
}

/** Small wrapping tag used for themes and keywords across this screen. */
@Composable
private fun VarshaTag(label: String, tone: Color) {
    Surface(
        color = tone.copy(alpha = 0.10f),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        border = androidx.compose.foundation.BorderStroke(
            com.jyotish.sakha.ui.theme.NeoVedicTokens.HairlineWidth,
            tone.copy(alpha = 0.28f)
        )
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
            lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
            color = AppTheme.TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun AnnualChartVisualization(result: VarshaphalaResult) {
    val language = currentLanguage()
    var isExpanded by remember { mutableStateOf(false) }

    VarshaExpandableCard(
        title = stringResource(StringKey.VARSHAPHALA_TAJIKA_CHART),
        subtitle = stringResource(StringKeyAnalysis.VARSHAPHALA_CHART_LEGEND_ASC) + " " +
            result.solarReturnChart.ascendant.getLocalizedName(language),
        icon = Icons.Outlined.GridView,
        expanded = isExpanded,
        onToggle = { isExpanded = !isExpanded }
    ) {
        SouthIndianChart(
            planetPositions = result.solarReturnChart.planetPositions,
            ascendantSign = result.solarReturnChart.ascendant,
            munthaSign = result.muntha.sign,
            title = stringResource(StringKeyMatch.VARSHAPHALA_TITLE),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )

        // SpaceEvenly across four legend entries gave each about 80dp, so the
        // longer words wrapped under their dot. Flowing them lets a pair drop
        // to a second line intact instead.
        ChipFlowRow(horizontalSpacing = 14.dp, verticalSpacing = 8.dp) {
            ChartLegendItem(stringResource(StringKeyAnalysis.VARSHAPHALA_CHART_LEGEND_ASC), AppTheme.AccentPrimary)
            ChartLegendItem(stringResource(StringKeyAnalysis.VARSHAPHALA_CHART_LEGEND_MUNTHA), AppTheme.AccentGold)
            ChartLegendItem(stringResource(StringKeyAnalysis.VARSHAPHALA_CHART_LEGEND_BENEFIC), AppTheme.SuccessColor)
            ChartLegendItem(stringResource(StringKeyAnalysis.VARSHAPHALA_CHART_LEGEND_MALEFIC), AppTheme.ErrorColor)
        }
    }
}

@Composable
private fun SouthIndianChart(
    planetPositions: Map<Planet, SolarReturnPlanetPosition>,
    ascendantSign: ZodiacSign,
    munthaSign: ZodiacSign,
    title: String,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    // Read colors outside Canvas
    val cardBackgroundElevated = AppTheme.CardBackgroundElevated
    val dividerColor = AppTheme.DividerColor
    val textMuted = AppTheme.TextMuted
    val accentPrimary = AppTheme.AccentPrimary
    val accentGold = AppTheme.AccentGold
    val warningColor = AppTheme.WarningColor
    val cardBackground = AppTheme.CardBackground
    val textPrimary = AppTheme.TextPrimary

    // Precompute planet colors
    val planetColors = planetPositions.keys.associateWith { planet -> getPlanetColor(planet) }

    Canvas(modifier = modifier) {
        val cellSize = size.width / 4
        val strokeWidth = 2.dp.toPx()

        drawRect(
            color = cardBackgroundElevated,
            size = size
        )

        // Draw grid
        for (i in 0..4) {
            drawLine(
                color = dividerColor,
                start = Offset(i * cellSize, 0f),
                end = Offset(i * cellSize, size.height),
                strokeWidth = strokeWidth
            )
            drawLine(
                color = dividerColor,
                start = Offset(0f, i * cellSize),
                end = Offset(size.width, i * cellSize),
                strokeWidth = strokeWidth
            )
        }

        // House positions for South Indian chart
        val housePositions = listOf(
            Pair(1, Offset(1.5f * cellSize, 0.5f * cellSize)),
            Pair(2, Offset(0.5f * cellSize, 0.5f * cellSize)),
            Pair(3, Offset(0.5f * cellSize, 1.5f * cellSize)),
            Pair(4, Offset(0.5f * cellSize, 2.5f * cellSize)),
            Pair(5, Offset(0.5f * cellSize, 3.5f * cellSize)),
            Pair(6, Offset(1.5f * cellSize, 3.5f * cellSize)),
            Pair(7, Offset(2.5f * cellSize, 3.5f * cellSize)),
            Pair(8, Offset(3.5f * cellSize, 3.5f * cellSize)),
            Pair(9, Offset(3.5f * cellSize, 2.5f * cellSize)),
            Pair(10, Offset(3.5f * cellSize, 1.5f * cellSize)),
            Pair(11, Offset(3.5f * cellSize, 0.5f * cellSize)),
            Pair(12, Offset(2.5f * cellSize, 0.5f * cellSize))
        )

        val signOrder = ZodiacSign.entries
        val ascIndex = signOrder.indexOf(ascendantSign)

        // Draw house signs and highlights
        housePositions.forEach { (house, position) ->
            val signIndex = (ascIndex + house - 1) % 12
            val sign = signOrder[signIndex]

            val textLayout = textMeasurer.measure(
                text = getZodiacSymbol(sign),
                style = TextStyle(
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = textMuted
                )
            )

            val textX = position.x - cellSize / 2 + 8.dp.toPx()
            val textY = position.y - cellSize / 2 + 8.dp.toPx()

            drawText(
                textLayoutResult = textLayout,
                topLeft = Offset(textX, textY)
            )

            if (sign == ascendantSign) {
                drawCircle(
                    color = accentPrimary.copy(alpha = 0.2f),
                    radius = cellSize / 3,
                    center = position
                )
            }

            if (sign == munthaSign) {
                drawCircle(
                    color = accentGold,
                    radius = 6.dp.toPx(),
                    center = Offset(position.x + cellSize / 3, position.y - cellSize / 3),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Draw planets
        planetPositions.forEach { (planet, pos) ->
            val houseIndex = pos.house - 1
            if (houseIndex in 0..11) {
                val basePosition = housePositions[houseIndex].second
                val planetIndex = planetPositions.filter { it.value.house == pos.house }
                    .keys.toList().indexOf(planet)

                // Arrange planets in a circle around the center of the cell
                val totalPlanetsInHouse = planetPositions.count { it.value.house == pos.house }
                
                // Offset calculation (circular distribution if multiple planets)
                val offsetX = if (totalPlanetsInHouse == 1) 0f else {
                    val angle = (planetIndex.toFloat() / totalPlanetsInHouse) * 2 * Math.PI
                    (Math.cos(angle) * 16.dp.toPx()).toFloat()
                }
                
                val offsetY = if (totalPlanetsInHouse == 1) 0f else {
                    val angle = (planetIndex.toFloat() / totalPlanetsInHouse) * 2 * Math.PI
                    (Math.sin(angle) * 16.dp.toPx()).toFloat()
                }

                val planetPos = Offset(
                    basePosition.x + offsetX,
                    basePosition.y + offsetY
                )

                val textLayout = textMeasurer.measure(
                    text = planet.symbol,
                    style = TextStyle(
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Bold,
                        color = planetColors[planet] ?: textPrimary
                    )
                )

                if (pos.isRetrograde) {
                    drawCircle(
                        color = warningColor.copy(alpha = 0.3f),
                        radius = 12.dp.toPx(),
                        center = planetPos
                    )
                }

                drawText(
                    textLayoutResult = textLayout,
                    topLeft = Offset(
                        planetPos.x - textLayout.size.width / 2,
                        planetPos.y - textLayout.size.height / 2
                    )
                )
            }
        }

        // Draw center box
        drawRect(
            color = cardBackground,
            topLeft = Offset(cellSize, cellSize),
            size = Size(cellSize * 2, cellSize * 2)
        )

        val titleLayout = textMeasurer.measure(
            text = title,
            style = TextStyle(
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                fontWeight = FontWeight.Bold,
                color = textPrimary
            )
        )
        drawText(
            textLayoutResult = titleLayout,
            topLeft = Offset(
                (size.width - titleLayout.size.width) / 2,
                size.height / 2 - titleLayout.size.height
            )
        )
    }
}

@Composable
private fun ChartLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            label,
            fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
            color = AppTheme.TextMuted
        )
    }
}

/**
 * Shared shell for this screen's collapsible sections. The heading used to be
 * a 15sp Cinzel title clamped to one line beside a two-line subtitle and a
 * chevron; all three fought for the same row. Here the chevron is the only
 * thing on the right and the text block owns everything else, so nothing needs
 * a clamp.
 */
@Composable
private fun VarshaExpandableCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    accent: Color = AppTheme.AccentPrimary,
    summary: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    KitCard(onClick = onToggle) {
        KitCardHeader(
            title = title,
            meta = subtitle,
            badge = { KitIconBadge(icon = icon, color = accent, size = 40.dp) },
            trailing = {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        )
        summary?.invoke()
        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            content()
        }
    }
}

@Composable
private fun PanchaVargiyaBalaCard(result: VarshaphalaResult) {
    var isExpanded by remember { mutableStateOf(false) }

    VarshaExpandableCard(
        title = stringResource(StringKey.VARSHAPHALA_PANCHA_VARGIYA),
        subtitle = stringResource(StringKeyAnalysis.VARSHAPHALA_FIVEFOLD_STRENGTH),
        icon = Icons.Outlined.Assessment,
        expanded = isExpanded,
        onToggle = { isExpanded = !isExpanded }
    ) {
        result.panchaVargiyaBala.forEachIndexed { index, bala ->
            PlanetBalaRow(bala)
            if (index != result.panchaVargiyaBala.lastIndex) {
                KitInnerDivider()
            }
        }
    }
}

@Composable
private fun PlanetBalaRow(bala: PanchaVargiyaBala) {
    val language = currentLanguage()
    val categoryColor = getStrengthColor(bala.category, language)

    // Six items used to share one row behind three fixed widths (32/80/36dp),
    // which left the category chip whatever was left over — hence the
    // `.take(3)` that turned "Moderate" into "Mod". Two lines, no fixed
    // widths, no truncation.
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KitBadge(
                text = bala.planet.getLocalizedAbbr(language),
                color = getPlanetColor(bala.planet),
                size = 34.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                bala.planet.getLocalizedName(language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
                color = AppTheme.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                String.format("%.1f", bala.total),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
                color = AppTheme.TextPrimary,
                maxLines = 1
            )
        }
        KitMeter(
            fraction = (bala.total.toFloat() / 20f),
            color = categoryColor
        )
        StatusLine(label = bala.category, color = categoryColor)
    }
}

@Composable
private fun TriPatakiChakraCard(result: VarshaphalaResult) {
    var isExpanded by remember { mutableStateOf(false) }
    val chakra = result.triPatakiChakra

    VarshaExpandableCard(
        title = stringResource(StringKey.VARSHAPHALA_TRI_PATAKI),
        subtitle = stringResource(StringKeyAnalysis.VARSHAPHALA_THREE_FLAG),
        icon = Icons.Outlined.Hub,
        expanded = isExpanded,
        onToggle = { isExpanded = !isExpanded },
        summary = {
            if (chakra.dominantInfluence.isNotBlank()) {
                KitNote(text = chakra.dominantInfluence, tone = AppTheme.AccentPrimary)
            }
        }
    ) {
        chakra.sectors.forEach { sector ->
            TriPatakiSectorRow(sector)
        }
        if (chakra.interpretation.isNotBlank()) {
            KitBody(chakra.interpretation)
        }
    }
}

@Composable
private fun TriPatakiSectorRow(sector: TriPatakiSector) {
    val language = currentLanguage()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                AppTheme.ChipBackground,
                RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        Text(
            sector.name,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
            lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
            color = AppTheme.TextPrimary
        )
        if (sector.planets.isNotEmpty()) {
            // A plain Row of abbreviations overflowed once a sector held five
            // or six planets; wrapping keeps them all on screen.
            ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                sector.planets.forEach { planet ->
                    VarshaTag(
                        label = planet.getLocalizedAbbr(language),
                        tone = getPlanetColor(planet)
                    )
                }
            }
        } else {
            Text(
                stringResource(StringKeyAnalysis.VARSHAPHALA_NO_PLANETS),
                fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S19,
                color = AppTheme.TextMuted
            )
        }
        if (sector.influence.isNotBlank()) {
            Text(
                sector.influence,
                fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
                color = AppTheme.TextSecondary
            )
        }
    }
}

/**
 * Plain (non-collapsible) section card. The old heading put a 20dp icon beside
 * a 15sp Cinzel title with no weight on either, so a long localized title
 * pushed the icon off its baseline.
 */
@Composable
private fun VarshaSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color = AppTheme.AccentPrimary,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    KitCard {
        KitCardHeader(
            title = title,
            badge = { KitIconBadge(icon = icon, color = accent, size = 40.dp) }
        )
        KitInnerDivider()
        content()
    }
}

@Composable
private fun MajorThemesCard(result: VarshaphalaResult) {
    VarshaSectionCard(
        title = stringResource(StringKey.VARSHAPHALA_MAJOR_THEMES),
        icon = Icons.Outlined.AutoAwesome,
        accent = AppTheme.AccentGold
    ) {
        result.majorThemes.forEachIndexed { index, theme ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(AppTheme.AccentGold.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${index + 1}",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.AccentGold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    theme,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                    lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S22,
                    color = AppTheme.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MonthsCard(result: VarshaphalaResult) {
    VarshaSectionCard(
        title = stringResource(StringKey.VARSHAPHALA_MONTHLY_OUTLOOK),
        icon = Icons.Outlined.CalendarMonth
    ) {
        // Favourable and challenging months were two half-width LazyRows, so a
        // year with five good months showed two of them and silently hid the
        // rest. Stacked and wrapping: all twelve fit if they need to.
        if (result.favorableMonths.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                KitFieldLabel(
                    text = stringResource(StringKey.VARSHAPHALA_FAVORABLE),
                    color = AppTheme.SuccessColor
                )
                ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    result.favorableMonths.forEach { month ->
                        VarshaTag(label = getMonthName(month), tone = AppTheme.SuccessColor)
                    }
                }
            }
        }
        if (result.challengingMonths.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                KitFieldLabel(
                    text = stringResource(StringKeyAnalysis.VARSHAPHALA_CHALLENGING),
                    color = AppTheme.WarningColor
                )
                ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    result.challengingMonths.forEach { month ->
                        VarshaTag(label = getMonthName(month), tone = AppTheme.WarningColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyDatesCard(result: VarshaphalaResult) {
    var isExpanded by remember { mutableStateOf(false) }
    val locale = varshaphalaLocale()
    val dateFormatter = DateTimeFormatter.ofPattern(
        stringResource(StringKeyAnalysis.VARSHA_FORMAT_DATE_FULL),
        locale
    )

    VarshaExpandableCard(
        title = stringResource(StringKey.VARSHAPHALA_KEY_DATES),
        subtitle = stringResource(StringKeyAnalysis.VARSHAPHALA_IMPORTANT_DATES, result.keyDates.size),
        icon = Icons.Outlined.Event,
        expanded = isExpanded,
        onToggle = { isExpanded = !isExpanded }
    ) {
        result.keyDates.take(10).forEachIndexed { index, keyDate ->
            val color = when (keyDate.type) {
                KeyDateType.FAVORABLE -> AppTheme.SuccessColor
                KeyDateType.CHALLENGING -> AppTheme.WarningColor
                KeyDateType.IMPORTANT -> AppTheme.AccentPrimary
                KeyDateType.TRANSIT -> AppTheme.AccentGold
            }
            // The date used to be a third, unweighted column at the end of the
            // row, so a long event title squeezed it until it broke across
            // lines. It is the row's overline now.
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .background(color, CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        keyDate.date.format(dateFormatter),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                        letterSpacing = 0.6.sp,
                        color = color
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        keyDate.event,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
                        color = AppTheme.TextPrimary
                    )
                    if (keyDate.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            keyDate.description,
                            fontFamily = SpaceGroteskFamily,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                            lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S19,
                            color = AppTheme.TextSecondary
                        )
                    }
                }
            }
            if (index != result.keyDates.take(10).lastIndex) {
                KitInnerDivider()
            }
        }
    }
}

@Composable
private fun OverallPredictionCard(result: VarshaphalaResult) {
    VarshaSectionCard(
        title = stringResource(StringKey.VARSHAPHALA_OVERALL_PREDICTION),
        icon = Icons.Outlined.Insights
    ) {
        KitBody(result.overallPrediction)
    }
}

// -----------------------------------------------------------------------------
// TAJIKA ASPECTS TAB
// -----------------------------------------------------------------------------

@Composable
private fun TajikaAspectsTab(result: VarshaphalaResult) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item {
            TajikaYogasCard(result.tajikaYogas)
        }
        item {
            TajikaAspectsHeader(result.tajikaAspects)
        }

        items(result.tajikaAspects, key = { "${it.planet1}-${it.planet2}-${it.type}" }) { aspect ->
            TajikaAspectCard(aspect)
        }
    }
}

/** One figure in a stat strip: big numeral, wrapping caption beneath it. */
@Composable
private fun VarshaStat(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S28,
            lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S28,
            color = color,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        // A third of the card is about 90dp, so "Challenging" has to be allowed
        // two lines rather than being clipped at one.
        Text(
            label,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
            lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
            color = AppTheme.TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TajikaAspectsHeader(aspects: List<TajikaAspectResult>) {
    val positive = aspects.count { it.type.isPositive }
    val challenging = aspects.size - positive

    VarshaSectionCard(
        title = stringResource(StringKey.VARSHAPHALA_TAJIKA_SUMMARY),
        icon = Icons.Outlined.Insights
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VarshaStat(
                value = "$positive",
                label = stringResource(StringKey.VARSHAPHALA_FAVORABLE),
                color = AppTheme.SuccessColor,
                modifier = Modifier.weight(1f)
            )
            VarshaStat(
                value = "$challenging",
                label = stringResource(StringKeyAnalysis.VARSHAPHALA_CHALLENGING),
                color = AppTheme.WarningColor,
                modifier = Modifier.weight(1f)
            )
            VarshaStat(
                value = "${aspects.size}",
                label = stringResource(StringKeyAnalysis.VARSHAPHALA_TOTAL),
                color = AppTheme.AccentPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TajikaAspectCard(aspect: TajikaAspectResult) {
    val language = currentLanguage()
    val color = if (aspect.type.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor

    KitCard {
        // The old header crammed two planet glyphs, an arrow, an aspect-name
        // chip forced to one line and the orb into a single row. The arrow was
        // also set in Poppins, which has no U+2194, so it rendered from a
        // fallback font at the wrong weight. Pair name up top, everything else
        // on its own line.
        KitCardHeader(
            title = aspect.planet1.getLocalizedName(language) + " · " +
                aspect.planet2.getLocalizedName(language),
            badge = {
                KitBadge(
                    text = aspect.planet1.getLocalizedAbbr(language),
                    color = getPlanetColor(aspect.planet1),
                    size = 40.dp
                )
            },
            status = {
                StatusLine(
                    label = aspect.type.getDisplayName(language),
                    color = color
                )
            }
        )

        if (aspect.effectDescription.isNotBlank()) {
            KitBody(aspect.effectDescription)
        }

        KitInnerDivider()

        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            KitDataRow(
                label = stringResource(StringKeyAnalysis.VARSHAPHALA_HOUSES_PREFIX),
                value = aspect.relatedHouses.joinToString(", ")
            )
            KitDataRow(
                label = stringResource(StringKeyAnalysis.VARSHAPHALA_TOTAL),
                value = stringResource(
                    StringKeyAnalysis.VARSHA_SIGN_DEGREE_FORMAT,
                    aspect.aspectAngle,
                    aspect.orb
                )
            )
            KitDataRow(
                label = stringResource(StringKeyMatch.TAB_TAJIKA),
                value = aspect.strength.getDisplayName(language),
                valueColor = getAspectStrengthColor(aspect.strength)
            )
        }
    }
}

// -----------------------------------------------------------------------------
// SAHAMS TAB
// -----------------------------------------------------------------------------

@Composable
private fun SahamsTab(result: VarshaphalaResult) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item {
            SahamsHeader()
        }

        items(result.sahams, key = { it.type.name }) { saham ->
            SahamCard(saham)
        }
    }
}

@Composable
private fun SahamsHeader() {
    VarshaSectionCard(
        title = stringResource(StringKey.VARSHAPHALA_SAHAMS_TITLE),
        icon = Icons.Outlined.Stars,
        accent = AppTheme.AccentGold
    ) {
        KitBody(stringResource(StringKey.VARSHAPHALA_SAHAMS_DESC), color = AppTheme.TextMuted)
    }
}

@Composable
private fun SahamCard(saham: SahamResult) {
    val language = currentLanguage()
    val isActive = saham.isActive

    KitCard(
        border = if (isActive) AppTheme.SuccessColor.copy(alpha = 0.35f) else AppTheme.BorderColor
    ) {
        // "Active" was a one-line chip opposite a two-line title block, so a
        // long saham name pushed it to the edge. It is a status line now.
        KitCardHeader(
            title = saham.name,
            meta = saham.sanskritName,
            status = if (isActive) {
                {
                    StatusLine(
                        label = stringResource(StringKeyAnalysis.VARSHAPHALA_ACTIVE),
                        color = AppTheme.SuccessColor
                    )
                }
            } else null
        )

        KitInnerDivider()

        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            KitDataRow(
                label = stringResource(StringKey.VARSHAPHALA_POSITION),
                value = stringResource(
                    StringKeyAnalysis.VARSHA_SIGN_DEGREE_FORMAT,
                    saham.sign.getLocalizedName(language),
                    saham.degree
                )
            )
            KitDataRow(
                label = stringResource(StringKey.VARSHAPHALA_HOUSE),
                value = "${saham.house}"
            )
            KitDataRow(
                label = stringResource(StringKeyAnalysis.VARSHAPHALA_LORD_PREFIX, ""),
                value = saham.lord.getLocalizedName(language),
                valueColor = getPlanetColor(saham.lord)
            )
        }

        if (saham.interpretation.isNotBlank()) {
            KitBody(saham.interpretation)
        }
    }
}

// -----------------------------------------------------------------------------
// DASHA TAB
// -----------------------------------------------------------------------------

@Composable
private fun DashaTab(result: VarshaphalaResult) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item {
            DashaHeader()
        }

        items(result.muddaDasha, key = { "${it.planet.name}-${it.startDate}" }) { period ->
            MuddaDashaPeriodCard(period)
        }
    }
}

@Composable
private fun DashaHeader() {
    VarshaSectionCard(
        title = stringResource(StringKey.VARSHAPHALA_MUDDA_DASHA),
        icon = Icons.Outlined.Timeline
    ) {
        KitBody(stringResource(StringKey.VARSHAPHALA_MUDDA_DASHA_DESC), color = AppTheme.TextMuted)
    }
}

@Composable
private fun MuddaDashaPeriodCard(period: MuddaDashaPeriod) {
    val language = currentLanguage()
    val locale = varshaphalaLocale()
    val shortDateFormatter = DateTimeFormatter.ofPattern(
        stringResource(StringKeyAnalysis.VARSHA_FORMAT_DATE_SHORT),
        locale
    )
    var isExpanded by remember { mutableStateOf(period.isCurrent) }
    val planetColor = getPlanetColor(period.planet)

    KitCard(
        onClick = { isExpanded = !isExpanded },
        background = if (period.isCurrent) {
            AppTheme.AccentPrimary.copy(alpha = 0.06f)
        } else {
            AppTheme.CardBackground
        },
        border = if (period.isCurrent) {
            AppTheme.AccentPrimary.copy(alpha = 0.40f)
        } else {
            AppTheme.BorderColor
        }
    ) {
        // Four things used to share this row: the planet name, a "Current"
        // chip inline with it, the date range, and a right-hand column holding
        // both the day count and a strength badge. At 360dp the badge had
        // almost nothing left. Name and dates on the left, day count alone on
        // the right, status on its own line.
        KitCardHeader(
            title = period.planet.getLocalizedName(language),
            meta = "${period.startDate.format(shortDateFormatter)} – ${period.endDate.format(shortDateFormatter)}",
            badge = {
                KitBadge(
                    text = period.planet.getLocalizedAbbr(language),
                    color = planetColor
                )
            },
            status = {
                StatusLine(
                    label = period.planetStrength,
                    color = getStrengthColor(period.planetStrength, language),
                    detail = if (period.isCurrent) {
                        stringResource(StringKeyAnalysis.VARSHAPHALA_CURRENT)
                    } else null
                )
            },
            trailing = {
                Text(
                    stringResource(StringKeyAnalysis.VARSHAPHALA_DAYS_FORMAT, period.days),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                    lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                    color = AppTheme.TextMuted,
                    maxLines = 1
                )
            }
        )

        if (period.isCurrent) {
            KitMeter(fraction = period.progressPercent, color = AppTheme.AccentPrimary, height = 5.dp)
        }

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()
            if (period.keywords.isNotEmpty()) {
                ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    period.keywords.forEach { keyword ->
                        VarshaTag(label = keyword, tone = planetColor)
                    }
                }
            }
            if (period.prediction.isNotBlank()) {
                KitBody(period.prediction)
            }
            if (period.houseRuled.isNotEmpty()) {
                KitDataRow(
                    label = stringResource(StringKeyAnalysis.VARSHAPHALA_HOUSES_PREFIX).trim().trimEnd(':'),
                    value = period.houseRuled.joinToString(", ")
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// HOUSES TAB
// -----------------------------------------------------------------------------

@Composable
private fun HousesTab(result: VarshaphalaResult) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        items(result.housePredictions, key = { it.house }) { prediction ->
            HousePredictionCard(prediction)
        }
    }
}

@Composable
private fun HousePredictionCard(prediction: HousePrediction) {
    val language = currentLanguage()
    var isExpanded by remember { mutableStateOf(false) }

    KitCard(onClick = { isExpanded = !isExpanded }) {
        // The star rating is a fixed 5 x 12dp strip, so it is safe as the
        // trailing element; the strength word is not, and used to be crammed
        // underneath it against the card edge. It now gets a full-width line.
        KitCardHeader(
            title = stringResource(
                StringKeyAnalysis.VARSHAPHALA_HOUSE_SIGN,
                prediction.house,
                prediction.signOnCusp.getLocalizedName(language)
            ),
            meta = stringResource(
                StringKeyAnalysis.VARSHAPHALA_LORD_IN_HOUSE,
                prediction.houseLord.getLocalizedName(language),
                prediction.lordPosition
            ),
            badge = {
                KitBadge(text = "${prediction.house}", color = AppTheme.AccentPrimary)
            },
            status = {
                StatusLine(
                    label = prediction.strength,
                    color = getStrengthColor(prediction.strength, language)
                )
            },
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(5) { index ->
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (index < prediction.rating) AppTheme.AccentGold else AppTheme.DividerColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        )

        if (prediction.planetsInHouse.isNotEmpty()) {
            ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                prediction.planetsInHouse.forEach { planet ->
                    VarshaTag(
                        label = planet.getLocalizedName(language),
                        tone = getPlanetColor(planet)
                    )
                }
            }
        }

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()
            if (prediction.keywords.isNotEmpty()) {
                ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    prediction.keywords.forEach { keyword ->
                        VarshaTag(label = keyword, tone = AppTheme.TextMuted)
                    }
                }
            }
            if (prediction.prediction.isNotBlank()) {
                KitBody(prediction.prediction)
            }
            if (prediction.specificEvents.isNotEmpty()) {
                KitFieldLabel(stringResource(StringKeyAnalysis.VARSHAPHALA_SPECIFIC_INDICATIONS))
                prediction.specificEvents.forEach { event ->
                    KitBullet(text = event, markerColor = AppTheme.AccentPrimary)
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// HELPER FUNCTIONS
// -----------------------------------------------------------------------------

@Composable
private fun getPlanetColor(planet: Planet): Color {
    return when (planet) {
        Planet.SUN -> AppTheme.PlanetSun
        Planet.MOON -> AppTheme.PlanetMoon
        Planet.MARS -> AppTheme.PlanetMars
        Planet.MERCURY -> AppTheme.PlanetMercury
        Planet.JUPITER -> AppTheme.PlanetJupiter
        Planet.VENUS -> AppTheme.PlanetVenus
        Planet.SATURN -> AppTheme.PlanetSaturn
        Planet.RAHU -> AppTheme.PlanetRahu
        Planet.KETU -> AppTheme.PlanetKetu
        else -> AppTheme.TextPrimary
    }
}

@Composable
private fun getStrengthColor(strength: String, language: com.jyotish.sakha.core.common.Language): Color {
    val excellent = stringResource(StringKeyAnalysis.VARSHA_STRENGTH_EXCELLENT)
    val strong = stringResource(StringKeyAnalysis.VARSHA_STRENGTH_STRONG)
    val exalted = stringResource(StringKeyAnalysis.VARSHA_STRENGTH_EXALTED)
    val moderate = stringResource(StringKeyAnalysis.VARSHA_STRENGTH_MODERATE)
    val weak = stringResource(StringKeyAnalysis.VARSHA_STRENGTH_WEAK)
    val challenged = stringResource(StringKeyAnalysis.VARSHA_STRENGTH_CHALLENGED)
    val debilitated = stringResource(StringKeyAnalysis.VARSHA_STRENGTH_DEBILITATED)

    return when {
        strength.equals(excellent, ignoreCase = true) || strength.equals(exalted, ignoreCase = true) -> AppTheme.SuccessColor
        strength.equals(strong, ignoreCase = true) -> AppTheme.SuccessColor
        strength.equals(moderate, ignoreCase = true) -> AppTheme.AccentGold
        strength.equals(weak, ignoreCase = true) -> AppTheme.WarningColor
        strength.equals(challenged, ignoreCase = true) || strength.equals(debilitated, ignoreCase = true) -> AppTheme.ErrorColor
        // Fallback for English literals if resources not matching exactly
        strength.contains("Excellent", ignoreCase = true) || strength.contains("Exalted", ignoreCase = true) -> AppTheme.SuccessColor
        strength.contains("Strong", ignoreCase = true) -> AppTheme.SuccessColor
        strength.contains("Moderate", ignoreCase = true) -> AppTheme.AccentGold
        strength.contains("Weak", ignoreCase = true) -> AppTheme.WarningColor
        strength.contains("Challenged", ignoreCase = true) || strength.contains("Debilitated", ignoreCase = true) -> AppTheme.ErrorColor
        else -> AppTheme.TextMuted
    }
}

@Composable
private fun getAspectStrengthColor(strength: AspectStrength): Color {
    return when (strength) {
        AspectStrength.VERY_STRONG -> AppTheme.SuccessColor
        AspectStrength.STRONG -> AppTheme.SuccessColor
        AspectStrength.MODERATE -> AppTheme.AccentGold
        AspectStrength.WEAK -> AppTheme.WarningColor
        AspectStrength.VERY_WEAK -> AppTheme.ErrorColor
    }
}

private fun getZodiacSymbol(sign: ZodiacSign): String {
    return when (sign) {
        ZodiacSign.ARIES -> "\u2648"
        ZodiacSign.TAURUS -> "\u2649"
        ZodiacSign.GEMINI -> "\u264A"
        ZodiacSign.CANCER -> "\u264B"
        ZodiacSign.LEO -> "\u264C"
        ZodiacSign.VIRGO -> "\u264D"
        ZodiacSign.LIBRA -> "\u264E"
        ZodiacSign.SCORPIO -> "\u264F"
        ZodiacSign.SAGITTARIUS -> "\u2650"
        ZodiacSign.CAPRICORN -> "\u2651"
        ZodiacSign.AQUARIUS -> "\u2652"
        ZodiacSign.PISCES -> "\u2653"
    }
}

@Composable
private fun varshaphalaLocale(): Locale {
    val language = currentLanguage()
    return remember(language) {
        if (language == com.jyotish.sakha.core.common.Language.NEPALI) {
            Locale.forLanguageTag("ne-NP")
        } else {
            Locale.ENGLISH
        }
    }
}

@Composable
private fun getMonthName(month: Int): String {
    return when (month) {
        1 -> stringResource(StringKeyAnalysis.MONTH_JAN)
        2 -> stringResource(StringKeyAnalysis.MONTH_FEB)
        3 -> stringResource(StringKeyAnalysis.MONTH_MAR)
        4 -> stringResource(StringKeyAnalysis.MONTH_APR)
        5 -> stringResource(StringKeyAnalysis.MONTH_MAY)
        6 -> stringResource(StringKeyAnalysis.MONTH_JUN)
        7 -> stringResource(StringKeyAnalysis.MONTH_JUL)
        8 -> stringResource(StringKeyAnalysis.MONTH_AUG)
        9 -> stringResource(StringKeyAnalysis.MONTH_SEP)
        10 -> stringResource(StringKeyAnalysis.MONTH_OCT)
        11 -> stringResource(StringKeyAnalysis.MONTH_NOV)
        12 -> stringResource(StringKeyAnalysis.MONTH_DEC)
        else -> ""
    }
}

@Composable
private fun TajikaYogasCard(analysis: TajikaYogaCalculator.TajikaYogaAnalysis) {
    var isExpanded by remember { mutableStateOf(false) }
    val topYoga = remember(analysis) { analysis.yogasFound.maxByOrNull { it.strength } }

    VarshaExpandableCard(
        title = stringResource(StringKeyAnalysis.VARSHAPHALA_TAJIKA_YOGAS),
        subtitle = if (analysis.yogasFound.isEmpty()) {
            stringResource(StringKeyAnalysis.VARSHAPHALA_NO_MAJOR_YOGAS)
        } else {
            stringResource(StringKeyAnalysis.VARSHAPHALA_YOGAS_ACTIVE_FMT, analysis.yogasFound.size)
        },
        icon = Icons.Outlined.Stars,
        expanded = isExpanded,
        onToggle = { isExpanded = !isExpanded },
        summary = if (!isExpanded && topYoga != null) {
            {
                KitNote(
                    text = "${topYoga.yogaType.displayName} · ${String.format(Locale.US, "%.0f", topYoga.strength)}",
                    tone = AppTheme.AccentPrimary
                )
            }
        } else null
    ) {
        if (analysis.yogasFound.isEmpty()) {
            KitBody(stringResource(StringKeyAnalysis.VARSHAPHALA_NO_YOGAS_DESC), color = AppTheme.TextMuted)
        } else {
            analysis.yogasFound.sortedByDescending { it.strength }.forEachIndexed { index, yoga ->
                if (index > 0) KitInnerDivider()
                TajikaYogaItem(yoga)
            }
        }
    }
}

@Composable
private fun TajikaYogaItem(yoga: TajikaYogaCalculator.TajikaYoga) {
    val language = currentLanguage()
    // Name and strength used to share one row with the strength forced not to
    // wrap, so a long yoga name pushed the number off the card edge. The name
    // now owns its line and the strength reads as a status beneath it.
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        Text(
            yoga.yogaType.displayName,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
            lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S26,
            color = if (yoga.strength >= 7) AppTheme.SuccessColor else AppTheme.TextPrimary
        )
        StatusLine(
            label = "${stringResource(StringKeyAnalysis.VARSHAPHALA_STRENGTH_SHORT)} ${String.format(Locale.US, "%.1f", yoga.strength)}",
            color = if (yoga.strength >= 7) AppTheme.SuccessColor else AppTheme.AccentGold,
            detail = yoga.primaryPlanet.getLocalizedName(language) + " · " +
                yoga.aspect.displayName + " · " +
                yoga.secondaryPlanet.getLocalizedName(language)
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
        KitBody(yoga.interpretation)
    }
}








