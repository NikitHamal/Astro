package com.jyotish.sakha.ui.screen

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartData
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.viewmodel.AsyncAnalysisState
import com.jyotish.sakha.ui.viewmodel.ChartAnalysisCacheViewModel
import com.jyotish.sakha.ui.chart.ChartColorConfig
import com.jyotish.sakha.ui.chart.ChartRenderer
import com.jyotish.sakha.ui.components.FullScreenChartDialog
import com.jyotish.sakha.ui.components.HouseDetailDialog
import com.jyotish.sakha.ui.components.NakshatraDetailDialog
import com.jyotish.sakha.ui.components.dialogs.PlanetDetailDialog
import com.jyotish.sakha.ui.components.ShadbalaDialog
import com.jyotish.sakha.ui.screen.chartdetail.tabs.*
import com.jyotish.sakha.ui.screen.main.InsightFeature
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.viewmodel.ChartViewModel
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.emphasized

/**
 * Chart Analysis Screen - Clean Navigation for Chart Details
 *
 * This screen provides access to all the detailed chart analysis features
 * with a modern, clean navigation approach using horizontal scrolling tabs
 * instead of the cluttered bottom navigation.
 *
 * Features:
 * - Horizontal scrolling tab bar for feature navigation
 * - Clean top app bar with back navigation
 * - Full-screen content area for each analysis type
 * - Maintains all existing functionality with improved UX
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartAnalysisScreen(
    chart: VedicChart,
    initialFeature: InsightFeature = InsightFeature.FULL_CHART,
    viewModel: ChartViewModel,
    onBack: () -> Unit,
    onNavigateToDetailedYoga: (Yoga) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(mapFeatureToTab(initialFeature)) }
    val context = LocalContext.current
    // Use theme-aware chart colors - dark theme uses light-on-dark, light theme uses dark-on-light
    val isDarkTheme = AppTheme.current.isDark
    val chartRenderer = remember(isDarkTheme) {
        ChartRenderer(context, if (isDarkTheme) ChartColorConfig.Dark else ChartColorConfig.Light)
    }

    val defaultTitle = stringResource(StringKeyAnalysis.CHART_LAGNA)
    var fullScreenChartTitle by remember { mutableStateOf(defaultTitle) }
    var fullScreenDivisionalData by remember { mutableStateOf<DivisionalChartData?>(null) }
    var showShadbalaDialog by remember { mutableStateOf(false) }
    var selectedPlanetPosition by remember { mutableStateOf<PlanetPosition?>(null) }
    var selectedNakshatra by remember { mutableStateOf<Pair<Nakshatra, Int>?>(null) }
    var selectedHouse by remember { mutableStateOf<Int?>(null) }
    var showFullScreenChart by remember { mutableStateOf(false) }

    // Render dialogs
    if (showFullScreenChart) {
        FullScreenChartDialog(
            chart = chart,
            chartRenderer = chartRenderer,
            chartTitle = fullScreenChartTitle,
            divisionalChartData = fullScreenDivisionalData,
            onDismiss = { showFullScreenChart = false }
        )
    }

    if (showShadbalaDialog) {
        ShadbalaDialog(
            chart = chart,
            onDismiss = { showShadbalaDialog = false }
        )
    }

    selectedPlanetPosition?.let { position ->
        PlanetDetailDialog(
            planetPosition = position,
            chart = chart,
            onDismiss = { selectedPlanetPosition = null }
        )
    }

    selectedNakshatra?.let { (nakshatra, pada) ->
        NakshatraDetailDialog(
            nakshatra = nakshatra,
            pada = pada,
            onDismiss = { selectedNakshatra = null }
        )
    }

    selectedHouse?.let { houseNum ->
        val houseCusp = if (houseNum in 1..chart.houseCusps.size) chart.houseCusps[houseNum - 1] else 0.0
        val planetsInHouse = chart.planetPositions.filter { it.house == houseNum }
        HouseDetailDialog(
            houseNumber = houseNum,
            houseCusp = houseCusp,
            planetsInHouse = planetsInHouse,
            chart = chart,
            onDismiss = { selectedHouse = null }
        )
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            ChartAnalysisTopBar(
                chartName = chart.birthData.name,
                onBack = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Horizontal Tab Bar
            AnalysisTabBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )

            // Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppTheme.ScreenBackground)
            ) {
                Crossfade(
                    targetState = selectedTab,
                    label = "analysis_content"
                ) { tab ->
                    when (tab) {
                        AnalysisTab.CHART -> ChartTabContentWrapper(
                            chart = chart,
                            chartRenderer = chartRenderer,
                            onChartClick = { title, divisionalData ->
                                fullScreenChartTitle = title
                                fullScreenDivisionalData = divisionalData
                                showFullScreenChart = true
                            },
                            onPlanetClick = { selectedPlanetPosition = it },
                            onHouseClick = { selectedHouse = it }
                        )
                        AnalysisTab.PLANETS -> PlanetsTabContentWrapper(
                            chart = chart,
                            onPlanetClick = { selectedPlanetPosition = it },
                            onNakshatraClick = { nakshatra, pada -> selectedNakshatra = nakshatra to pada },
                            onShadbalaClick = { showShadbalaDialog = true }
                        )
                        AnalysisTab.YOGAS -> YogasTabContentWrapper(chart, onNavigateToDetailedYoga)
                        AnalysisTab.DASHAS -> DashasTabContentWrapper(chart)
                        AnalysisTab.TRANSITS -> TransitsTabContentWrapper(chart)
                        AnalysisTab.ASHTAKAVARGA -> AshtakavargaTabContentWrapper(chart)
                        AnalysisTab.PANCHANGA -> PanchangaTabContentWrapper(chart)
                        AnalysisTab.DEEP_ANALYSIS -> DeepAnalysisTabContentWrapper(chart = chart)
                        AnalysisTab.PREDICTIONS -> DeepPredictionsTabContentWrapper(chart = chart)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChartAnalysisTopBar(
    chartName: String,
    onBack: () -> Unit
) {
    JyotishPageHeader(
                title = stringResource(StringKeyAnalysis.ANALYSIS_CHART_ANALYSIS),
                subtitle = chartName,
                onBack = onBack
            )
}

@Composable
private fun AnalysisTabBar(
    selectedTab: AnalysisTab,
    onTabSelected: (AnalysisTab) -> Unit
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .background(AppTheme.ScreenBackground)
            .padding(horizontal = JyotishTokens.SpaceSM, vertical = JyotishTokens.SpaceXS),
        horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXS)
    ) {
        AnalysisTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab

            com.jyotish.sakha.ui.components.common.JyotishChoicePill(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                label = {
                    Text(
                        text = tab.localizedTitle(),
                        style = if (isSelected) JyotishTypeScale.Meta.emphasized() else JyotishTypeScale.Meta
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        modifier = Modifier.size(JyotishTokens.SpaceMD + JyotishTokens.SpaceXXS)
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = AppTheme.ChipBackground,
                    labelColor = AppTheme.TextSecondary,
                    iconColor = AppTheme.TextMuted,
                    selectedContainerColor = AppTheme.AccentPrimary.copy(alpha = 0.15f),
                    selectedLabelColor = AppTheme.AccentPrimary,
                    selectedLeadingIconColor = AppTheme.AccentPrimary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    borderColor = Color.Transparent,
                    selectedBorderColor = AppTheme.AccentPrimary.copy(alpha = 0.2f),
                    enabled = true,
                    selected = isSelected
                )
            )
        }
    }
}

/**
 * Analysis tabs available in the chart analysis screen
 */
enum class AnalysisTab(
    val stringKey: com.jyotish.sakha.core.common.StringKeyInterface,
    val icon: ImageVector
) {
    CHART(StringKeyAnalysis.ANALYSIS_TAB_CHART, Icons.Outlined.GridView),
    PLANETS(StringKeyAnalysis.ANALYSIS_TAB_PLANETS, Icons.Outlined.Public),
    YOGAS(StringKeyAnalysis.ANALYSIS_TAB_YOGAS, Icons.Outlined.AutoAwesome),
    DASHAS(StringKeyAnalysis.ANALYSIS_TAB_DASHAS, Icons.Outlined.Timeline),
    TRANSITS(StringKeyAnalysis.ANALYSIS_TAB_TRANSITS, Icons.Outlined.Sync),
    ASHTAKAVARGA(StringKeyAnalysis.ANALYSIS_TAB_ASHTAKAVARGA, Icons.Outlined.BarChart),
    PANCHANGA(StringKeyAnalysis.ANALYSIS_TAB_PANCHANGA, Icons.Outlined.CalendarMonth),
    DEEP_ANALYSIS(StringKey.FEATURE_NATIVE_ANALYSIS, Icons.Outlined.Person),
    PREDICTIONS(StringKey.FEATURE_PREDICTIONS, Icons.Outlined.AutoAwesome)
}

/**
 * Get localized title for analysis tab
 */
@Composable
fun AnalysisTab.localizedTitle(): String = stringResource(stringKey)

private fun mapFeatureToTab(feature: InsightFeature): AnalysisTab {
    return when (feature) {
        InsightFeature.FULL_CHART -> AnalysisTab.CHART
        InsightFeature.PLANETS -> AnalysisTab.PLANETS
        InsightFeature.YOGAS -> AnalysisTab.YOGAS
        InsightFeature.DASHAS -> AnalysisTab.DASHAS
        InsightFeature.TRANSITS -> AnalysisTab.TRANSITS
        InsightFeature.ASHTAKAVARGA -> AnalysisTab.ASHTAKAVARGA
        InsightFeature.PANCHANGA -> AnalysisTab.PANCHANGA
        InsightFeature.NATIVE_ANALYSIS -> AnalysisTab.DEEP_ANALYSIS
        InsightFeature.PREDICTIONS -> AnalysisTab.PREDICTIONS
        else -> AnalysisTab.CHART
    }
}

// Content wrappers that integrate with existing tab content components

@Composable
private fun ChartTabContentWrapper(
    chart: VedicChart,
    chartRenderer: ChartRenderer,
    onChartClick: (String, DivisionalChartData?) -> Unit,
    onPlanetClick: (PlanetPosition) -> Unit,
    onHouseClick: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        ChartTabContent(
            chart = chart,
            chartRenderer = chartRenderer,
            onChartClick = onChartClick,
            onPlanetClick = onPlanetClick,
            onHouseClick = onHouseClick
        )
    }
}

@Composable
private fun PlanetsTabContentWrapper(
    chart: VedicChart,
    onPlanetClick: (PlanetPosition) -> Unit,
    onNakshatraClick: (Nakshatra, Int) -> Unit,
    onShadbalaClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        PlanetsTabContent(
            chart = chart,
            onPlanetClick = onPlanetClick,
            onNakshatraClick = onNakshatraClick,
            onShadbalaClick = onShadbalaClick
        )
    }
}

@Composable
private fun YogasTabContentWrapper(
    chart: VedicChart,
    onNavigateToDetailedYoga: (Yoga) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        YogasTabContent(
            chart = chart,
            onNavigateToDetailedYoga = onNavigateToDetailedYoga
        )
    }
}

@Composable
private fun DashasTabContentWrapper(
    chart: VedicChart,
    cacheViewModel: ChartAnalysisCacheViewModel = hiltViewModel()
) {
    val ayanamsa by cacheViewModel.ayanamsa.collectAsStateWithLifecycle()
    val dashaYearBasis by cacheViewModel.dashaYearBasis.collectAsStateWithLifecycle()
    val dashaState by cacheViewModel.dashaState.collectAsStateWithLifecycle()
    val expectedKey = remember(chart, dashaYearBasis, ayanamsa) {
        cacheViewModel.dashaKey(chart)
    }

    LaunchedEffect(expectedKey) {
        cacheViewModel.loadDasha(chart)
    }

    val cachedTimeline = remember(expectedKey) { cacheViewModel.peekDasha(chart) }
    val matchingSuccess = (dashaState as? AsyncAnalysisState.Success)?.takeIf { it.key == expectedKey }
    val matchingError = (dashaState as? AsyncAnalysisState.Error)?.takeIf { it.key == expectedKey }
    val timeline = matchingSuccess?.data ?: cachedTimeline

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        when {
            timeline != null -> {
                DashasTabContent(timeline = timeline)
            }
            matchingError != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    JyotishEmptyState(
                        title = stringResource(StringKeyAnalysis.ANALYSIS_TAB_DASHAS),
                        subtitle = matchingError.message ?: stringResource(StringKeyUICommon.NO_DATA),
                        icon = Icons.Outlined.Timeline
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CalculatingState(label = stringResource(StringKey.DASHA_CALCULATING))
                }
            }
        }
    }
}

@Composable
private fun TransitsTabContentWrapper(chart: VedicChart) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        TransitsTabContent(chart = chart)
    }
}

@Composable
private fun AshtakavargaTabContentWrapper(chart: VedicChart) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        AshtakavargaTabContent(chart = chart)
    }
}

@Composable
private fun PanchangaTabContentWrapper(chart: VedicChart) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        PanchangaTabContent(chart = chart)
    }
}

@Composable
private fun DeepAnalysisTabContentWrapper(chart: VedicChart) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        NativeAnalysisScreen(
            chart = chart,
            onBack = {}
        )
    }
}

@Composable
private fun DeepPredictionsTabContentWrapper(chart: VedicChart) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        PredictionsScreen(
            chart = chart,
            onBack = {}
        )
    }
}





