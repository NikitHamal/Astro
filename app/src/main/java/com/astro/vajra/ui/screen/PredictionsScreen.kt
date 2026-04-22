package com.astro.vajra.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.astro.vajra.ui.components.common.NeoVedicPageHeader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astro.vajra.core.common.Language
import com.astro.vajra.data.localization.LocalLanguage
import com.astro.vajra.data.localization.stringResource
import com.astro.vajra.core.common.StringKey
import com.astro.vajra.core.common.StringKeyUICommon
import com.astro.vajra.core.common.StringResources
import com.astro.vajra.core.common.StringKeyPrediction
import com.astro.vajra.data.localization.currentLanguage
import com.astro.vajra.core.common.getLocalizedName
import com.astro.vajra.core.model.LifeArea
import com.astro.vajra.core.model.Planet
import com.astro.vajra.core.model.VedicChart
import com.astro.vajra.core.model.ZodiacSign
import com.astro.vajra.ephemeris.DashaCalculator
import com.astro.vajra.ephemeris.YogaCalculator
import com.astro.vajra.ephemeris.VedicAstrologyUtils
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisCalculator
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisResult
import com.astro.vajra.ephemeris.nativeanalysis.StrengthLevel
import com.astro.vajra.ephemeris.remedy.RemediesCalculator
import com.astro.vajra.ephemeris.remedy.RemediesResult
import com.astro.vajra.ephemeris.yoga.Yoga
import com.astro.vajra.ephemeris.yoga.YogaAnalysis
import com.astro.vajra.ui.components.common.ModernPillTabRow
import com.astro.vajra.ui.components.common.TabItem
import com.astro.vajra.ui.theme.AppTheme
import com.astro.vajra.ui.theme.CinzelDecorativeFamily
import com.astro.vajra.ui.theme.SpaceGroteskFamily
import com.astro.vajra.ui.theme.PoppinsFontFamily
import com.astro.vajra.ui.components.common.vedicCornerMarkers
import com.astro.vajra.ui.components.common.NeoVedicEmptyState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class PredictionsTab(val stringKey: StringKey) {
    OVERVIEW(StringKey.PREDICTIONS_TAB_OVERVIEW),
    LIFE_AREAS(StringKey.PREDICTIONS_TAB_LIFE_AREAS),
    TIMING(StringKey.PREDICTIONS_TAB_TIMING),
    REMEDIES(StringKey.PREDICTIONS_TAB_REMEDIES);

    fun getLocalizedTitle(language: Language): String = StringResources.get(stringKey, language)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PredictionsScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val language = currentLanguage()

    var selectedTab by remember { mutableStateOf(PredictionsTab.OVERVIEW) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var predictionData by remember { mutableStateOf<PredictionData?>(null) }

    LaunchedEffect(chart) {
        if (chart != null) {
            isLoading = true
            errorMessage = null
            try {
                predictionData = withContext(Dispatchers.Default) {
                    calculatePredictions(chart, language)
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: StringResources.get(StringKey.PREDICTIONS_CALC_FAILED, language)
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = StringResources.get(StringKey.FEATURE_PREDICTIONS, language),
                onBack = onBack
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        when {
            chart == null -> {
                EmptyPredictionsState(modifier = Modifier.padding(paddingValues))
            }
            errorMessage != null -> {
                ErrorState(
                    message = errorMessage!!,
                    onRetry = {
                        scope.launch {
                            isLoading = true
                            errorMessage = null
                            try {
                                predictionData = withContext(Dispatchers.Default) {
                                    calculatePredictions(chart, language)
                                }
                            } catch (e: Exception) {
                                errorMessage = e.message ?: StringResources.get(StringKey.PREDICTIONS_CALC_FAILED, language)
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier.padding(paddingValues)
                )
            }
            isLoading && predictionData == null -> {
                LoadingState(modifier = Modifier.padding(paddingValues))
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    // Tab Row
                    val tabItems = PredictionsTab.entries.map { tab ->
                        TabItem(title = tab.getLocalizedTitle(language), accentColor = AppTheme.AccentPrimary)
                    }
                    
                    ModernPillTabRow(
                        tabs = tabItems,
                        selectedIndex = selectedTab.ordinal,
                        onTabSelected = { selectedTab = PredictionsTab.entries[it] },
                        modifier = Modifier.padding(horizontal = com.astro.vajra.ui.theme.NeoVedicTokens.ScreenPadding, vertical = com.astro.vajra.ui.theme.NeoVedicTokens.SpaceXS)
                    )
                    
                    HorizontalDivider(color = AppTheme.DividerColor.copy(alpha = 0.5f))

                    // Tab Content
                    predictionData?.let { data ->
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                val direction = if (targetState.ordinal > initialState.ordinal) {
                                    AnimatedContentTransitionScope.SlideDirection.Left
                                } else {
                                    AnimatedContentTransitionScope.SlideDirection.Right
                                }
                                slideIntoContainer(direction, tween(300)) togetherWith
                                        slideOutOfContainer(direction, tween(300))
                            },
                            label = "TabContent"
                        ) { tab ->
                            when (tab) {
                                PredictionsTab.OVERVIEW -> OverviewTabContent(data)
                                PredictionsTab.LIFE_AREAS -> LifeAreasTabContent(data)
                                PredictionsTab.TIMING -> TimingTabContent(data)
                                PredictionsTab.REMEDIES -> RemediesTabContent(data)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Data Models
data class PredictionData(
    val chart: VedicChart,
    val lifeOverview: LifeOverview,
    val currentPeriod: CurrentPeriodAnalysis,
    val lifeAreas: List<LifeAreaPrediction>,
    val activeYogas: List<ActiveYoga>,
    val challengesOpportunities: ChallengesOpportunities,
    val timing: TimingAnalysis,
    val remedies: List<String>
)

data class LifeOverview(
    val overallPath: String,
    val keyStrengths: List<String>,
    val lifeTheme: String,
    val spiritualPath: String
)

data class CurrentPeriodAnalysis(
    val dashaInfo: String,
    val dashaEffect: String,
    val transitHighlights: List<TransitHighlight>,
    val overallEnergy: Int,
    val period: String
)

data class TransitHighlight(
    val planet: Planet,
    val description: String,
    val impact: Int,
    val isPositive: Boolean
)

data class LifeAreaPrediction(
    val area: com.astro.vajra.core.model.LifeArea,
    val rating: Int,
    val shortTerm: String,
    val mediumTerm: String,
    val longTerm: String,
    val keyFactors: List<String>,
    val advice: String
)

data class ActiveYoga(
    val name: String,
    val description: String,
    val strength: Int,
    val effects: String,
    val planets: List<Planet>
)

data class ChallengesOpportunities(
    val currentChallenges: List<Challenge>,
    val opportunities: List<Opportunity>
)

data class Challenge(
    val area: String,
    val description: String,
    val severity: Int,
    val mitigation: String
)

data class Opportunity(
    val area: String,
    val description: String,
    val timing: String,
    val howToLeverage: String
)

data class TimingAnalysis(
    val favorablePeriods: List<FavorablePeriod>,
    val unfavorablePeriods: List<UnfavorablePeriod>,
    val keyDates: List<KeyDate>
)

data class FavorablePeriod(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val reason: String,
    val bestFor: List<String>
)

data class UnfavorablePeriod(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val reason: String,
    val avoid: List<String>
)

data class KeyDate(
    val date: LocalDate,
    val event: String,
    val significance: String,
    val isPositive: Boolean
)

// Tab Content Composables
@Composable
private fun OverviewTabContent(data: PredictionData) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // Life Path Overview
        item {
            LifePathCard(data.lifeOverview)
        }

        // Current Period Analysis
        item {
            CurrentPeriodCard(data.currentPeriod)
        }

        // Active Yogas Summary
        if (data.activeYogas.isNotEmpty()) {
            item {
                ActiveYogasSummaryCard(data.activeYogas.take(3))
            }
        }

        // Challenges & Opportunities Overview
        item {
            ChallengesOpportunitiesCard(data.challengesOpportunities)
        }

        // Quick Life Areas Summary
        item {
            QuickLifeAreasSummary(data.lifeAreas)
        }
    }
}

@Composable
private fun LifeAreasTabContent(data: PredictionData) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        items(data.lifeAreas, key = { it.area }) { area ->
            LifeAreaDetailCard(area)
        }
    }
}

@Composable
private fun TimingTabContent(data: PredictionData) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // Favorable Periods
        if (data.timing.favorablePeriods.isNotEmpty()) {
            item {
                FavorablePeriodsCard(data.timing.favorablePeriods)
            }
        }

        // Unfavorable Periods
        if (data.timing.unfavorablePeriods.isNotEmpty()) {
            item {
                UnfavorablePeriodsCard(data.timing.unfavorablePeriods)
            }
        }

        // Key Dates
        if (data.timing.keyDates.isNotEmpty()) {
            item {
                KeyDatesCard(data.timing.keyDates)
            }
        }
    }
}

@Composable
private fun RemediesTabContent(data: PredictionData) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        RemedialSuggestionsCard(data.remedies, data.currentPeriod.dashaInfo)
    }
}

// Card Composables
@Composable
private fun LifePathCard(overview: LifeOverview) {
    val language = currentLanguage()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .vedicCornerMarkers(color = AppTheme.AccentPrimary),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    Icons.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    StringResources.get(StringKey.PREDICTIONS_YOUR_LIFE_PATH, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Text(
                overview.lifeTheme,
                fontFamily = CinzelDecorativeFamily,
                    style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = AppTheme.AccentPrimary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Text(
                overview.overallPath,
                fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextSecondary,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = AppTheme.DividerColor)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                StringResources.get(StringKey.PREDICTIONS_KEY_STRENGTHS, language),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            overview.keyStrengths.forEach { strength ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = AppTheme.SuccessColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        strength,
                        fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                        color = AppTheme.TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = AppTheme.LifeAreaSpiritual.copy(alpha = 0.1f),
                shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = null,
                        tint = AppTheme.LifeAreaSpiritual,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            StringResources.get(StringKey.PREDICTIONS_SPIRITUAL_PATH, language),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.LifeAreaSpiritual
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            overview.spiritualPath,
                            fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentPeriodCard(period: CurrentPeriodAnalysis) {
    val language = currentLanguage()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .vedicCornerMarkers(color = AppTheme.AccentPrimary),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        StringResources.get(StringKey.PREDICTIONS_CURRENT_PERIOD, language),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = CinzelDecorativeFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.TextPrimary
                    )
                }

                // Energy Indicator
                Surface(
                    color = getEnergyColor(period.overallEnergy).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${period.overallEnergy}/10",
                            fontFamily = SpaceGroteskFamily,
                    style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = getEnergyColor(period.overallEnergy)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                period.period,
                fontFamily = SpaceGroteskFamily,
                    style = MaterialTheme.typography.labelMedium,
                color = AppTheme.TextMuted
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                period.dashaInfo,
                fontFamily = CinzelDecorativeFamily,
                    style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = AppTheme.AccentPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                period.dashaEffect,
                fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextSecondary,
                lineHeight = 20.sp
            )

            if (period.transitHighlights.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = AppTheme.DividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    StringResources.get(StringKey.PREDICTIONS_ACTIVE_TRANSITS, language),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(period.transitHighlights, key = { it.planet.name }) { transit ->
                        TransitHighlightChip(transit)
                    }
                }
            }
        }
    }
}

@Composable
private fun TransitHighlightChip(transit: TransitHighlight) {
    val language = currentLanguage()
    val planetColor = getPlanetColor(transit.planet)

    Surface(
        color = planetColor.copy(alpha = 0.15f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius),
        modifier = Modifier.width(140.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    transit.planet.symbol,
                    fontFamily = CinzelDecorativeFamily,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = planetColor
                )
                Icon(
                    if (transit.isPositive) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                    contentDescription = null,
                    tint = if (transit.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                transit.planet.getLocalizedName(language),
                style = MaterialTheme.typography.labelSmall,
                color = AppTheme.TextMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                transit.description,
                fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun ActiveYogasSummaryCard(yogas: List<ActiveYoga>) {
    val language = currentLanguage()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    StringResources.get(StringKey.PREDICTIONS_ACTIVE_YOGAS, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            yogas.forEach { yoga ->
                YogaItem(yoga)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun YogaItem(yoga: ActiveYoga) {
    Surface(
        color = AppTheme.AccentGold.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    yoga.name,
                    fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.TextPrimary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(yoga.strength) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = AppTheme.AccentGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                yoga.description,
                fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextMuted
            )

            if (yoga.planets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    yoga.planets.forEach { planet ->
                        Text(
                            planet.symbol,
                            fontFamily = SpaceGroteskFamily,
                    style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = getPlanetColor(planet)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengesOpportunitiesCard(data: ChallengesOpportunities) {
    val language = currentLanguage()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Opportunities
            if (data.opportunities.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = AppTheme.SuccessColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        StringResources.get(StringKey.PREDICTIONS_OPPORTUNITIES, language),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CinzelDecorativeFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.SuccessColor
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                data.opportunities.take(2).forEach { opportunity ->
                    OpportunityItem(opportunity)
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Challenges
            if (data.currentChallenges.isNotEmpty()) {
                if (data.opportunities.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        tint = AppTheme.WarningColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        StringResources.get(StringKey.PREDICTIONS_CURRENT_CHALLENGES, language),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = CinzelDecorativeFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.WarningColor
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                data.currentChallenges.take(2).forEach { challenge ->
                    ChallengeItem(challenge)
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun OpportunityItem(opportunity: Opportunity) {
    Surface(
        color = AppTheme.SuccessColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = AppTheme.SuccessColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    opportunity.area,
                    fontFamily = SpaceGroteskFamily,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.SuccessColor
                )
                Text(
                    opportunity.description,
                    fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ChallengeItem(challenge: Challenge) {
    Surface(
        color = AppTheme.WarningColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Filled.Warning,
                contentDescription = null,
                tint = AppTheme.WarningColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    challenge.area,
                    fontFamily = SpaceGroteskFamily,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.WarningColor
                )
                Text(
                    challenge.description,
                    fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun QuickLifeAreasSummary(areas: List<LifeAreaPrediction>) {
    val language = currentLanguage()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                StringResources.get(StringKey.PREDICTIONS_LIFE_AREAS_GLANCE, language),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = CinzelDecorativeFamily,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            areas.forEach { area ->
                QuickLifeAreaRow(area)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun QuickLifeAreaRow(area: LifeAreaPrediction) {
    val language = currentLanguage()
    val areaColor = area.area.color

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            area.area.icon,
            contentDescription = null,
            tint = areaColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            area.area.getLocalizedName(language),
            style = MaterialTheme.typography.bodyMedium,
            color = AppTheme.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(5) { index ->
                Icon(
                    if (index < area.rating) Icons.Filled.Star else Icons.Outlined.Star,
                    contentDescription = null,
                    tint = if (index < area.rating) areaColor else AppTheme.TextSubtle,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun LifeAreaDetailCard(area: LifeAreaPrediction) {
    val language = currentLanguage()
    var expanded by remember { mutableStateOf(false) }
    val areaColor = area.area.color

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            .clickable { expanded = !expanded },
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius))
                        .background(areaColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        area.area.icon,
                        contentDescription = null,
                        tint = areaColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        area.area.getLocalizedName(language),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(5) { index ->
                            Icon(
                                if (index < area.rating) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = null,
                                tint = if (index < area.rating) areaColor else AppTheme.TextSubtle,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    PredictionTimeframe(
                        StringResources.get(StringKey.PREDICTIONS_SHORT_TERM, language),
                        area.shortTerm,
                        areaColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PredictionTimeframe(
                        StringResources.get(StringKey.PREDICTIONS_MEDIUM_TERM, language),
                        area.mediumTerm,
                        areaColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PredictionTimeframe(
                        StringResources.get(StringKey.PREDICTIONS_LONG_TERM, language),
                        area.longTerm,
                        areaColor
                    )

                    if (area.keyFactors.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = AppTheme.DividerColor)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            StringResources.get(StringKeyPrediction.PRED_LABEL_KEY_FACTORS, language),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = areaColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        area.keyFactors.forEach { factor ->
                            Row(
                                modifier = Modifier.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(stringResource(StringKeyUICommon.BULLET) + " ", color = areaColor)
                                Text(
                                    factor,
                                    fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                                    color = AppTheme.TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        color = areaColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = areaColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    StringResources.get(StringKeyPrediction.PRED_LABEL_ADVICE, language),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = areaColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    area.advice,
                                    fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                                    color = AppTheme.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PredictionTimeframe(title: String, prediction: String, color: Color) {
    Column {
        Text(
            title,
            fontFamily = SpaceGroteskFamily,
                    style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            prediction,
            fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
            color = AppTheme.TextSecondary,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun FavorablePeriodsCard(periods: List<FavorablePeriod>) {
    val language = currentLanguage()
    val dateFormatter = predictionDateFormatter(language, "MMM dd, yyyy")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = AppTheme.SuccessColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    StringResources.get(StringKey.PREDICTIONS_FAVORABLE_PERIODS, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            periods.forEach { period ->
                Surface(
                    color = AppTheme.SuccessColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "${period.startDate.format(dateFormatter)} - ${period.endDate.format(dateFormatter)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.SuccessColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            period.reason,
                            fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.TextSecondary
                        )
                        if (period.bestFor.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                StringResources.get(StringKey.PREDICTIONS_BEST_FOR, language) + stringResource(StringKeyUICommon.COLON),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = SpaceGroteskFamily,
                                color = AppTheme.TextMuted
                            )
                            period.bestFor.forEach { item ->
                                Row {
                                    Text(stringResource(StringKeyUICommon.BULLET) + " ", color = AppTheme.SuccessColor)
                                    Text(
                                        item,
                                        fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                                        color = AppTheme.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun UnfavorablePeriodsCard(periods: List<UnfavorablePeriod>) {
    val language = currentLanguage()
    val dateFormatter = predictionDateFormatter(language, "MMM dd, yyyy")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.TrendingDown,
                    contentDescription = null,
                    tint = AppTheme.WarningColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    StringResources.get(StringKey.PREDICTIONS_CAUTION_PERIODS, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            periods.forEach { period ->
                Surface(
                    color = AppTheme.WarningColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "${period.startDate.format(dateFormatter)} - ${period.endDate.format(dateFormatter)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.WarningColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            period.reason,
                            fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.TextSecondary
                        )
                        if (period.avoid.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                StringResources.get(StringKey.PREDICTIONS_CAUTION_FOR, language) + stringResource(StringKeyUICommon.COLON),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = SpaceGroteskFamily,
                                color = AppTheme.TextMuted
                            )
                            period.avoid.forEach { item ->
                                Row {
                                    Text(stringResource(StringKeyUICommon.BULLET) + " ", color = AppTheme.WarningColor)
                                    Text(
                                        item,
                                        fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                                        color = AppTheme.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun KeyDatesCard(dates: List<KeyDate>) {
    val language = currentLanguage()
    val dateFormatter = predictionDateFormatter(language, "EEEE, MMM dd")

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    StringResources.get(StringKey.PREDICTIONS_IMPORTANT_DATES, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            dates.forEach { keyDate ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (keyDate.isPositive) AppTheme.SuccessColor.copy(alpha = 0.15f)
                                else AppTheme.WarningColor.copy(alpha = 0.15f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            keyDate.date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (keyDate.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            keyDate.date.format(dateFormatter),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = SpaceGroteskFamily,
                            color = AppTheme.TextMuted
                        )
                        Text(
                            keyDate.event,
                            fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = AppTheme.TextPrimary
                        )
                        Text(
                            keyDate.significance,
                            fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.TextSecondary
                        )
                    }
                }
                if (dates.last() != keyDate) {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = AppTheme.DividerColor)
                }
            }
        }
    }
}

@Composable
private fun RemedialSuggestionsCard(remedies: List<String>, currentPeriod: String) {
    val language = currentLanguage()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Spa,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    StringResources.get(StringKey.PREDICTIONS_REMEDIAL_SUGGESTIONS, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                StringResources.get(StringKeyPrediction.PRED_REMEDY_FOR_PERIOD, language, currentPeriod),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            remedies.forEachIndexed { index, remedy ->
                Surface(
                    color = AppTheme.AccentPrimary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(AppTheme.AccentPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                (index + 1).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                color = AppTheme.AccentPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            remedy,
                            fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                            color = AppTheme.TextSecondary,
                            lineHeight = 20.sp
                        )
                    }
                }
                if (index < remedies.lastIndex) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

// Empty and Error States
@Composable
private fun EmptyPredictionsState(modifier: Modifier = Modifier) {
    val language = currentLanguage()

    NeoVedicEmptyState(
        title = StringResources.get(StringKey.PREDICTIONS_NO_CHART_SELECTED, language),
        subtitle = StringResources.get(StringKey.PREDICTIONS_SELECT_CHART_MESSAGE, language),
        icon = Icons.Outlined.InsertChart,
        modifier = modifier
    )
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    val language = currentLanguage()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = AppTheme.AccentPrimary,
                strokeWidth = 3.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                StringResources.get(StringKey.PREDICTIONS_CALCULATING, language),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = currentLanguage()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = AppTheme.ErrorColor,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                StringResources.get(StringKey.PREDICTIONS_ERROR_LOADING, language),
                style = MaterialTheme.typography.titleMedium,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                message,
                fontFamily = PoppinsFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppTheme.AccentPrimary
                )
            ) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(StringResources.get(StringKey.BTN_RETRY, language))
            }
        }
    }
}

// Helper Functions
private fun calculatePredictions(chart: VedicChart, language: Language): PredictionData {
    val dashaTimeline = DashaCalculator.calculateDashaTimeline(chart)
    val yogaAnalysis = YogaCalculator.calculateYogas(chart)
    val nativeAnalysis = NativeAnalysisCalculator.analyzeNative(chart)
    val remediesResult = RemediesCalculator.calculateRemedies(chart, language)

    val lifeOverview = calculateLifeOverview(chart, dashaTimeline, nativeAnalysis, yogaAnalysis, language)
    val currentPeriod = calculateCurrentPeriod(chart, dashaTimeline, nativeAnalysis, yogaAnalysis, language)
    val lifeAreas = calculateLifeAreasPredictions(chart, dashaTimeline, nativeAnalysis, yogaAnalysis, language)
    val activeYogas = calculateActiveYogas(yogaAnalysis)
    val challengesOpportunities = calculateChallengesOpportunities(dashaTimeline, yogaAnalysis, language)
    val timing = calculateTiming(chart, dashaTimeline, language)
    val remedies = calculateRemedies(dashaTimeline, remediesResult, language)

    return PredictionData(
        chart = chart,
        lifeOverview = lifeOverview,
        currentPeriod = currentPeriod,
        lifeAreas = lifeAreas,
        activeYogas = activeYogas,
        challengesOpportunities = challengesOpportunities,
        timing = timing,
        remedies = remedies
    )
}

private fun calculateLifeOverview(
    chart: VedicChart,
    dashaTimeline: DashaCalculator.DashaTimeline,
    nativeAnalysis: NativeAnalysisResult,
    yogaAnalysis: YogaAnalysis,
    language: Language
): LifeOverview {
    val ascendant = ZodiacSign.fromLongitude(chart.ascendant)
    val moonPosition = chart.planetPositions.find { it.planet == Planet.MOON }

    val ascendantPath = getAscendantPath(ascendant, language)
    val moonPath = getMoonPath(moonPosition?.sign, language)
    val overallPath = listOf(
        nativeAnalysis.characterAnalysis.summaryFor(language),
        StringResources.get(
            StringKeyPrediction.PRED_PATH_TEMPLATE,
            language,
            ascendant.getLocalizedName(language),
            ascendantPath,
            moonPosition?.sign?.getLocalizedName(language) ?: StringResources.get(StringKeyPrediction.PRED_CURRENT, language),
            moonPath
        )
    ).joinToString(" ")

    val keyStrengths = buildList {
        addAll(nativeAnalysis.keyStrengths.take(3).map { StringResources.get(it.trait, language) })
        addAll(
            yogaAnalysis.allYogas
                .filter { it.isAuspicious }
                .take(3)
                .map { it.name }
        )
    }.distinct().take(5)

    val lifeTheme = nativeAnalysis.characterAnalysis.summaryFor(language)
    val spiritualPath = listOf(
        nativeAnalysis.spiritualAnalysis.summaryFor(language),
        dashaTimeline.currentMahadasha?.planet?.let { planet ->
            StringResources.get(
                StringKeyPrediction.PRED_SPIRIT_TEMPLATE,
                language,
                getSpiritualPath(moonPosition?.sign, language),
                planet.getLocalizedName(language)
            )
        } ?: StringResources.get(StringKeyPrediction.PRED_SPIRIT_TEMPLATE, language, getSpiritualPath(moonPosition?.sign, language), StringResources.get(StringKeyPrediction.PRED_CURRENT, language))
    ).joinToString(" ")

    return LifeOverview(
        overallPath = overallPath,
        keyStrengths = keyStrengths,
        lifeTheme = lifeTheme,
        spiritualPath = spiritualPath
    )
}

private fun calculateCurrentPeriod(
    chart: VedicChart,
    dashaTimeline: DashaCalculator.DashaTimeline,
    nativeAnalysis: NativeAnalysisResult,
    yogaAnalysis: YogaAnalysis,
    language: Language
): CurrentPeriodAnalysis {
    val currentMahadasha = dashaTimeline.currentMahadasha
    val currentAntardasha = dashaTimeline.currentAntardasha
    val asOf = dashaTimeline.nowInTimelineZone()

    val dashaInfo = currentMahadasha?.let { md ->
        val mdName = md.planet.getLocalizedName(language)
        if (currentAntardasha != null) {
            val adName = currentAntardasha.planet.getLocalizedName(language)
            StringResources.get(StringKeyPrediction.PRED_DASHA_INFO_TEMPLATE, language, mdName, adName)
        } else {
            StringResources.get(StringKeyPrediction.PRED_MAHADASHA_LABEL, language, mdName)
        }
    } ?: StringResources.get(StringKeyPrediction.PRED_DASHA_PERIOD_DEFAULT, language)

    val dashaEffect = currentMahadasha?.let { md ->
        val mdPos = chart.planetPositions.find { it.planet == md.planet }
        buildString {
            append(StringResources.get(StringKeyPrediction.PRED_DASHA_EFFECT_TEMPLATE, language, md.planet.getLocalizedName(language), getDashaEffect(md.planet, language), ""))
            mdPos?.let {
                append(" ")
                append(md.planet.getLocalizedName(language))
                append(" in ")
                append(it.sign.getLocalizedName(language))
                append(" / house ")
                append(it.house)
                append(" anchors the period.")
            }
        }
    } ?: nativeAnalysis.characterAnalysis.summaryFor(language)

    val highlightedPlanets = dashaTimeline.getActiveDashaLords(asOf)
        .map { it.second }
        .distinct()
        .mapNotNull { planet -> chart.planetPositions.find { it.planet == planet } }
        .ifEmpty { chart.planetPositions.sortedByDescending { scorePlanetProminence(it, yogaAnalysis) }.take(3) }

    val transitHighlights = highlightedPlanets.take(5).map { pos ->
        val impact = scorePlanetProminence(pos, yogaAnalysis)
        TransitHighlight(
            planet = pos.planet,
            description = buildPlanetHighlightDescription(pos, language),
            impact = impact,
            isPositive = impact >= 6
        )
    }

    val positiveYogaWeight = yogaAnalysis.allYogas.count { it.isAuspicious }.coerceAtMost(10)
    val negativeYogaWeight = yogaAnalysis.allYogas.count { !it.isAuspicious }.coerceAtMost(10)
    val overallEnergy = (((nativeAnalysis.overallScore / 20.0) * 1.2) + (positiveYogaWeight * 0.15) - (negativeYogaWeight * 0.1))
        .toInt()
        .coerceIn(1, 10)

    val period = currentMahadasha?.let { md ->
        val remainingYears = md.getRemainingYears(asOf)
        StringResources.get(StringKeyPrediction.PRED_YEARS_REMAINING, language, remainingYears)
    } ?: ""

    return CurrentPeriodAnalysis(
        dashaInfo = dashaInfo,
        dashaEffect = dashaEffect,
        transitHighlights = transitHighlights,
        overallEnergy = overallEnergy,
        period = period
    )
}

private fun calculateLifeAreasPredictions(
    chart: VedicChart,
    dashaTimeline: DashaCalculator.DashaTimeline,
    nativeAnalysis: NativeAnalysisResult,
    yogaAnalysis: YogaAnalysis,
    language: Language
): List<LifeAreaPrediction> {
    return LifeArea.entries.map { area ->
        val rating = strengthToRating(areaStrength(area, nativeAnalysis))
        LifeAreaPrediction(
            area = area,
            rating = rating,
            shortTerm = buildAreaHorizonSummary(area, nativeAnalysis, dashaTimeline, Horizon.SHORT, language),
            mediumTerm = buildAreaHorizonSummary(area, nativeAnalysis, dashaTimeline, Horizon.MEDIUM, language),
            longTerm = buildAreaHorizonSummary(area, nativeAnalysis, dashaTimeline, Horizon.LONG, language),
            keyFactors = buildAreaKeyFactors(area, chart, nativeAnalysis, yogaAnalysis, language),
            advice = getAdvice(area, language)
        )
    }
}

private fun calculateActiveYogas(yogaAnalysis: YogaAnalysis): List<ActiveYoga> {
    return yogaAnalysis.allYogas
        .sortedByDescending { it.strengthPercentage }
        .take(5)
        .map { yoga ->
            ActiveYoga(
                name = yoga.name,
                description = yoga.description,
                strength = ((yoga.strengthPercentage / 20.0).toInt()).coerceIn(1, 5),
                effects = yoga.effects,
                planets = yoga.planets
            )
        }
}

private fun calculateChallengesOpportunities(
    dashaTimeline: DashaCalculator.DashaTimeline,
    yogaAnalysis: YogaAnalysis,
    language: Language
): ChallengesOpportunities {
    val challenges = yogaAnalysis.allYogas
        .filter { !it.isAuspicious }
        .sortedByDescending { it.strengthPercentage }
        .take(3)
        .map { yoga ->
            Challenge(
                area = yoga.name,
                description = yoga.description,
                severity = ((yoga.strengthPercentage / 20.0).toInt()).coerceIn(1, 5),
                mitigation = yoga.cancellationFactors.firstOrNull()
                    ?: StringResources.get(StringKeyPrediction.PRED_REMEDY_YOGA, language)
            )
        }

    val nextPeriods = dashaTimeline.currentMahadasha?.antardashas
        ?.filter { it.endDate.isAfter(dashaTimeline.nowInTimelineZone()) }
        ?.take(6)
        .orEmpty()

    val opportunities = yogaAnalysis.allYogas
        .filter { it.isAuspicious }
        .sortedByDescending { it.strengthPercentage }
        .take(3)
        .mapIndexed { index, yoga ->
            val timing = nextPeriods.getOrNull(index)?.let {
                "${it.planet.getLocalizedName(language)} period (${it.startDate.toLocalDate()} - ${it.endDate.toLocalDate()})"
            } ?: yoga.activationPeriod
            Opportunity(
                area = yoga.name,
                description = yoga.description,
                timing = timing,
                howToLeverage = yoga.effects
            )
        }

    return ChallengesOpportunities(
        currentChallenges = challenges,
        opportunities = opportunities
    )
}

private fun calculateTiming(
    chart: VedicChart,
    dashaTimeline: DashaCalculator.DashaTimeline,
    language: Language
): TimingAnalysis {
    val asOf = dashaTimeline.nowInTimelineZone()
    val futureAntardashas = dashaTimeline.currentMahadasha?.antardashas
        ?.filter { it.endDate.isAfter(asOf) }
        ?.take(8)
        .orEmpty()

    val favorablePeriods = futureAntardashas
        .filter { isSupportiveTimingPlanet(it.planet) }
        .take(3)
        .map { ad ->
            FavorablePeriod(
                startDate = ad.startDate.toLocalDate(),
                endDate = ad.endDate.toLocalDate(),
                reason = "${ad.planet.getLocalizedName(language)} antardasha is comparatively supportive for growth, agreements, and forward movement.",
                bestFor = bestForPlanet(ad.planet, language)
            )
        }

    val unfavorablePeriods = futureAntardashas
        .filterNot { isSupportiveTimingPlanet(it.planet) }
        .take(3)
        .map { ad ->
            UnfavorablePeriod(
                startDate = ad.startDate.toLocalDate(),
                endDate = ad.endDate.toLocalDate(),
                reason = "${ad.planet.getLocalizedName(language)} antardasha may demand caution, discipline, and slower decision cycles.",
                avoid = avoidForPlanet(ad.planet, language)
            )
        }

    val keyDates = dashaTimeline.getUpcomingSandhisWithin(365, asOf)
        .take(6)
        .map { sandhi ->
            KeyDate(
                date = sandhi.transitionDate.toLocalDate(),
                event = "${sandhi.fromPlanet.getLocalizedName(language)} → ${sandhi.toPlanet.getLocalizedName(language)} ${sandhi.level.getLocalizedName(language)}",
                significance = "A dasha transition window that can shift emphasis, priorities, and felt momentum.",
                isPositive = isSupportiveTimingPlanet(sandhi.toPlanet)
            )
        }

    return TimingAnalysis(
        favorablePeriods = favorablePeriods,
        unfavorablePeriods = unfavorablePeriods,
        keyDates = keyDates
    )
}

private fun calculateRemedies(
    dashaTimeline: DashaCalculator.DashaTimeline,
    remediesResult: RemediesResult,
    language: Language
): List<String> {
    val activePlanet = dashaTimeline.currentMahadasha?.planet
    val prioritized = remediesResult.prioritizedRemedies.take(5).map { remedy ->
        listOf(
            remedy.title,
            remedy.description,
            remedy.method
        ).filter { it.isNotBlank() }.joinToString(": ")
    }
    val general = remediesResult.generalRecommendations.take(3)
    val dashaLead = activePlanet?.let { planet ->
        listOf(
            StringResources.get(StringKeyPrediction.PRED_REMEDY_MANTRA, language, planet.getLocalizedName(language)),
            StringResources.get(StringKeyPrediction.PRED_REMEDY_DONATE, language, planet.getLocalizedName(language))
        )
    }.orEmpty()
    return (dashaLead + prioritized + general).distinct().take(8)
}

private enum class Horizon { SHORT, MEDIUM, LONG }

private fun areaStrength(area: LifeArea, nativeAnalysis: NativeAnalysisResult): StrengthLevel = when (area) {
    LifeArea.GENERAL -> strengthFromScore(nativeAnalysis.overallScore)
    LifeArea.CAREER -> nativeAnalysis.careerAnalysis.careerStrength
    LifeArea.RELATIONSHIPS -> nativeAnalysis.marriageAnalysis.relationshipStrength
    LifeArea.HEALTH -> nativeAnalysis.healthAnalysis.ascendantStrength
    LifeArea.FINANCE -> nativeAnalysis.wealthAnalysis.wealthPotential
    LifeArea.EDUCATION -> nativeAnalysis.educationAnalysis.academicPotential
    LifeArea.SPIRITUAL -> nativeAnalysis.spiritualAnalysis.spiritualInclination
    LifeArea.FAMILY -> nativeAnalysis.marriageAnalysis.relationshipStrength
    LifeArea.PROPERTY -> nativeAnalysis.wealthAnalysis.wealthPotential
    LifeArea.FOREIGN -> nativeAnalysis.spiritualAnalysis.spiritualInclination
}

private fun strengthFromScore(score: Double): StrengthLevel = when {
    score >= 80.0 -> StrengthLevel.EXCELLENT
    score >= 65.0 -> StrengthLevel.STRONG
    score >= 45.0 -> StrengthLevel.MODERATE
    score >= 30.0 -> StrengthLevel.WEAK
    else -> StrengthLevel.AFFLICTED
}

private fun strengthToRating(strength: StrengthLevel): Int = strength.value.coerceIn(1, 5)

private fun buildAreaHorizonSummary(
    area: LifeArea,
    nativeAnalysis: NativeAnalysisResult,
    dashaTimeline: DashaCalculator.DashaTimeline,
    horizon: Horizon,
    language: Language
): String {
    val base = when (area) {
        LifeArea.GENERAL -> nativeAnalysis.characterAnalysis.summaryFor(language)
        LifeArea.CAREER -> nativeAnalysis.careerAnalysis.summaryFor(language)
        LifeArea.RELATIONSHIPS -> nativeAnalysis.marriageAnalysis.summaryFor(language)
        LifeArea.HEALTH -> nativeAnalysis.healthAnalysis.summaryFor(language)
        LifeArea.FINANCE -> nativeAnalysis.wealthAnalysis.summaryFor(language)
        LifeArea.EDUCATION -> nativeAnalysis.educationAnalysis.summaryFor(language)
        LifeArea.SPIRITUAL -> nativeAnalysis.spiritualAnalysis.summaryFor(language)
        LifeArea.FAMILY -> nativeAnalysis.marriageAnalysis.summaryFor(language)
        LifeArea.PROPERTY -> nativeAnalysis.wealthAnalysis.summaryFor(language)
        LifeArea.FOREIGN -> nativeAnalysis.spiritualAnalysis.summaryFor(language)
    }
    val periodText = when (horizon) {
        Horizon.SHORT -> dashaTimeline.currentAntardasha?.planet?.getLocalizedName(language)
            ?: dashaTimeline.currentMahadasha?.planet?.getLocalizedName(language)
            ?: StringResources.get(StringKeyPrediction.PRED_CURRENT, language)
        Horizon.MEDIUM -> dashaTimeline.currentMahadasha?.planet?.getLocalizedName(language)
            ?: StringResources.get(StringKeyPrediction.PRED_CURRENT, language)
        Horizon.LONG -> dashaTimeline.getNextMahadasha()?.planet?.getLocalizedName(language)
            ?: dashaTimeline.currentMahadasha?.planet?.getLocalizedName(language)
            ?: StringResources.get(StringKeyPrediction.PRED_CURRENT, language)
    }
    return "$base Active timing emphasis: $periodText."
}

private fun buildAreaKeyFactors(
    area: LifeArea,
    chart: VedicChart,
    nativeAnalysis: NativeAnalysisResult,
    yogaAnalysis: YogaAnalysis,
    language: Language
): List<String> {
    val houses = when (area) {
        LifeArea.GENERAL -> listOf(1)
        LifeArea.CAREER -> listOf(10, 6, 2)
        LifeArea.RELATIONSHIPS -> listOf(7, 5, 11)
        LifeArea.HEALTH -> listOf(1, 6, 8)
        LifeArea.FINANCE -> listOf(2, 11, 5)
        LifeArea.EDUCATION -> listOf(4, 5, 9)
        LifeArea.SPIRITUAL -> listOf(9, 12, 5)
        LifeArea.FAMILY -> listOf(4, 2)
        LifeArea.PROPERTY -> listOf(4, 11)
        LifeArea.FOREIGN -> listOf(9, 12)
    }

    val factorList = mutableListOf<String>()
    houses.forEach { house ->
        val lord = VedicAstrologyUtils.getHouseLord(chart, house)
        val pos = chart.planetPositions.find { it.planet == lord }
        if (pos != null) {
            factorList += "$house house lord ${lord.getLocalizedName(language)} in ${pos.sign.getLocalizedName(language)} / house ${pos.house}"
        }
    }

    yogaAnalysis.allYogas
        .filter { yoga -> yoga.houses.any { it in houses } || yoga.planets.any { planet -> factorList.any { planet.getLocalizedName(language) in it } } }
        .sortedByDescending { it.strengthPercentage }
        .take(2)
        .forEach { factorList += "Yoga: ${it.name}" }

    when (area) {
        LifeArea.CAREER -> factorList += "Career strength: ${nativeAnalysis.careerAnalysis.careerStrength.displayName}"
        LifeArea.RELATIONSHIPS -> factorList += "Relationship strength: ${nativeAnalysis.marriageAnalysis.relationshipStrength.displayName}"
        LifeArea.HEALTH -> factorList += "Health resilience: ${nativeAnalysis.healthAnalysis.ascendantStrength.displayName}"
        LifeArea.FINANCE -> factorList += "Wealth potential: ${nativeAnalysis.wealthAnalysis.wealthPotential.displayName}"
        LifeArea.EDUCATION -> factorList += "Academic potential: ${nativeAnalysis.educationAnalysis.academicPotential.displayName}"
        LifeArea.SPIRITUAL, LifeArea.FOREIGN -> factorList += "Spiritual inclination: ${nativeAnalysis.spiritualAnalysis.spiritualInclination.displayName}"
        LifeArea.FAMILY -> factorList += "Family/relationship baseline: ${nativeAnalysis.marriageAnalysis.relationshipStrength.displayName}"
        LifeArea.PROPERTY -> factorList += "Property/asset baseline: ${nativeAnalysis.wealthAnalysis.wealthPotential.displayName}"
        LifeArea.GENERAL -> factorList += "Overall chart score: ${String.format(Locale.US, "%.1f", nativeAnalysis.overallScore)}"
    }

    return factorList.distinct().take(5)
}

private fun buildPlanetHighlightDescription(position: com.astro.vajra.core.model.PlanetPosition, language: Language): String {
    return "${position.planet.getLocalizedName(language)} in ${position.sign.getLocalizedName(language)} / house ${position.house}. ${getTransitDescription(position.planet, language)}"
}

private fun scorePlanetProminence(position: com.astro.vajra.core.model.PlanetPosition, yogaAnalysis: YogaAnalysis): Int {
    var score = 4
    if (position.house in listOf(1, 4, 5, 7, 9, 10)) score += 2
    if (position.isRetrograde) score -= 1
    score += yogaAnalysis.allYogas.count { position.planet in it.planets }.coerceAtMost(3)
    return score.coerceIn(1, 10)
}

private fun isSupportiveTimingPlanet(planet: Planet): Boolean = when (planet) {
    Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON -> true
    else -> false
}

private fun bestForPlanet(planet: Planet, language: Language): List<String> = when (planet) {
    Planet.JUPITER -> listOf(
        StringResources.get(StringKeyPrediction.PRED_TIMING_JUPITER_BEST_1, language),
        StringResources.get(StringKeyPrediction.PRED_TIMING_JUPITER_BEST_2, language),
        StringResources.get(StringKeyPrediction.PRED_TIMING_JUPITER_BEST_3, language)
    )
    Planet.VENUS -> listOf(
        StringResources.get(StringKeyPrediction.PRED_REL_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_FINANCE_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_FAMILY_KEY_1, language)
    )
    Planet.MERCURY -> listOf(
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_EDU_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_FINANCE_KEY_2, language)
    )
    else -> listOf(
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_FAMILY_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_SPIRIT_KEY_1, language)
    )
}

private fun avoidForPlanet(planet: Planet, language: Language): List<String> = when (planet) {
    Planet.SATURN -> listOf(
        StringResources.get(StringKeyPrediction.PRED_TIMING_SATURN_AVOID_1, language),
        StringResources.get(StringKeyPrediction.PRED_TIMING_SATURN_AVOID_2, language),
        StringResources.get(StringKeyPrediction.PRED_TIMING_SATURN_AVOID_3, language)
    )
    Planet.MARS -> listOf(
        StringResources.get(StringKeyPrediction.PRED_HEALTH_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_REL_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_3, language)
    )
    else -> listOf(
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_3, language),
        StringResources.get(StringKeyPrediction.PRED_REL_KEY_3, language),
        StringResources.get(StringKeyPrediction.PRED_HEALTH_KEY_2, language)
    )
}

private fun NativeAnalysisResult.characterSummaryFor(language: Language): String = characterAnalysis.summaryFor(language)
private fun NativeAnalysisResult.careerSummaryFor(language: Language): String = careerAnalysis.summaryFor(language)

private fun com.astro.vajra.ephemeris.nativeanalysis.CharacterAnalysis.summaryFor(language: Language): String =
    if (language == Language.NEPALI) summaryNe else summaryEn

private fun com.astro.vajra.ephemeris.nativeanalysis.CareerAnalysis.summaryFor(language: Language): String =
    if (language == Language.NEPALI) summaryNe else summaryEn

private fun com.astro.vajra.ephemeris.nativeanalysis.MarriageAnalysis.summaryFor(language: Language): String =
    if (language == Language.NEPALI) summaryNe else summaryEn

private fun com.astro.vajra.ephemeris.nativeanalysis.HealthAnalysis.summaryFor(language: Language): String =
    if (language == Language.NEPALI) summaryNe else summaryEn

private fun com.astro.vajra.ephemeris.nativeanalysis.WealthAnalysis.summaryFor(language: Language): String =
    if (language == Language.NEPALI) summaryNe else summaryEn

private fun com.astro.vajra.ephemeris.nativeanalysis.EducationAnalysis.summaryFor(language: Language): String =
    if (language == Language.NEPALI) summaryNe else summaryEn

private fun com.astro.vajra.ephemeris.nativeanalysis.SpiritualAnalysis.summaryFor(language: Language): String =
    if (language == Language.NEPALI) summaryNe else summaryEn

private fun getAscendantPath(sign: ZodiacSign, language: Language): String = when (sign) {
    ZodiacSign.ARIES -> StringResources.get(StringKeyPrediction.PRED_ASC_ARIES, language)
    ZodiacSign.TAURUS -> StringResources.get(StringKeyPrediction.PRED_ASC_TAURUS, language)
    ZodiacSign.GEMINI -> StringResources.get(StringKeyPrediction.PRED_ASC_GEMINI, language)
    ZodiacSign.CANCER -> StringResources.get(StringKeyPrediction.PRED_ASC_CANCER, language)
    ZodiacSign.LEO -> StringResources.get(StringKeyPrediction.PRED_ASC_LEO, language)
    ZodiacSign.VIRGO -> StringResources.get(StringKeyPrediction.PRED_ASC_VIRGO, language)
    ZodiacSign.LIBRA -> StringResources.get(StringKeyPrediction.PRED_ASC_LIBRA, language)
    ZodiacSign.SCORPIO -> StringResources.get(StringKeyPrediction.PRED_ASC_SCORPIO, language)
    ZodiacSign.SAGITTARIUS -> StringResources.get(StringKeyPrediction.PRED_ASC_SAGITTARIUS, language)
    ZodiacSign.CAPRICORN -> StringResources.get(StringKeyPrediction.PRED_ASC_CAPRICORN, language)
    ZodiacSign.AQUARIUS -> StringResources.get(StringKeyPrediction.PRED_ASC_AQUARIUS, language)
    ZodiacSign.PISCES -> StringResources.get(StringKeyPrediction.PRED_ASC_PISCES, language)
}

private fun getMoonPath(sign: ZodiacSign?, language: Language): String = when (sign) {
    ZodiacSign.ARIES -> StringResources.get(StringKeyPrediction.PRED_MOON_ARIES, language)
    ZodiacSign.TAURUS -> StringResources.get(StringKeyPrediction.PRED_MOON_TAURUS, language)
    ZodiacSign.GEMINI -> StringResources.get(StringKeyPrediction.PRED_MOON_GEMINI, language)
    ZodiacSign.CANCER -> StringResources.get(StringKeyPrediction.PRED_MOON_CANCER, language)
    ZodiacSign.LEO -> StringResources.get(StringKeyPrediction.PRED_MOON_LEO, language)
    ZodiacSign.VIRGO -> StringResources.get(StringKeyPrediction.PRED_MOON_VIRGO, language)
    ZodiacSign.LIBRA -> StringResources.get(StringKeyPrediction.PRED_MOON_LIBRA, language)
    ZodiacSign.SCORPIO -> StringResources.get(StringKeyPrediction.PRED_MOON_SCORPIO, language)
    ZodiacSign.SAGITTARIUS -> StringResources.get(StringKeyPrediction.PRED_MOON_SAGITTARIUS, language)
    ZodiacSign.CAPRICORN -> StringResources.get(StringKeyPrediction.PRED_MOON_CAPRICORN, language)
    ZodiacSign.AQUARIUS -> StringResources.get(StringKeyPrediction.PRED_MOON_AQUARIUS, language)
    ZodiacSign.PISCES -> StringResources.get(StringKeyPrediction.PRED_MOON_PISCES, language)
    else -> StringResources.get(StringKeyPrediction.PRED_MOON_DEFAULT, language)
}

private fun getLifeTheme(sign: ZodiacSign, language: Language): String = when (sign) {
    ZodiacSign.ARIES -> StringResources.get(StringKeyPrediction.PRED_THEME_ARIES, language)
    ZodiacSign.TAURUS -> StringResources.get(StringKeyPrediction.PRED_THEME_TAURUS, language)
    ZodiacSign.GEMINI -> StringResources.get(StringKeyPrediction.PRED_THEME_GEMINI, language)
    ZodiacSign.CANCER -> StringResources.get(StringKeyPrediction.PRED_THEME_CANCER, language)
    ZodiacSign.LEO -> StringResources.get(StringKeyPrediction.PRED_THEME_LEO, language)
    ZodiacSign.VIRGO -> StringResources.get(StringKeyPrediction.PRED_THEME_VIRGO, language)
    ZodiacSign.LIBRA -> StringResources.get(StringKeyPrediction.PRED_THEME_LIBRA, language)
    ZodiacSign.SCORPIO -> StringResources.get(StringKeyPrediction.PRED_THEME_SCORPIO, language)
    ZodiacSign.SAGITTARIUS -> StringResources.get(StringKeyPrediction.PRED_THEME_SAGITTARIUS, language)
    ZodiacSign.CAPRICORN -> StringResources.get(StringKeyPrediction.PRED_THEME_CAPRICORN, language)
    ZodiacSign.AQUARIUS -> StringResources.get(StringKeyPrediction.PRED_THEME_AQUARIUS, language)
    ZodiacSign.PISCES -> StringResources.get(StringKeyPrediction.PRED_THEME_PISCES, language)
}

private fun getSpiritualPath(sign: ZodiacSign?, language: Language): String = when (sign) {
    ZodiacSign.ARIES -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_ARIES, language)
    ZodiacSign.TAURUS -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_TAURUS, language)
    ZodiacSign.GEMINI -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_GEMINI, language)
    ZodiacSign.CANCER -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_CANCER, language)
    ZodiacSign.LEO -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_LEO, language)
    ZodiacSign.VIRGO -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_VIRGO, language)
    ZodiacSign.LIBRA -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_LIBRA, language)
    ZodiacSign.SCORPIO -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_SCORPIO, language)
    ZodiacSign.SAGITTARIUS -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_SAGITTARIUS, language)
    ZodiacSign.CAPRICORN -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_CAPRICORN, language)
    ZodiacSign.AQUARIUS -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_AQUARIUS, language)
    ZodiacSign.PISCES -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_PISCES, language)
    else -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_DEFAULT, language)
}

private fun getDashaEffect(planet: Planet, language: Language): String = when (planet) {
    Planet.SUN -> StringResources.get(StringKeyPrediction.PRED_DASHA_SUN, language)
    Planet.MOON -> StringResources.get(StringKeyPrediction.PRED_DASHA_MOON, language)
    Planet.MARS -> StringResources.get(StringKeyPrediction.PRED_DASHA_MARS, language)
    Planet.MERCURY -> StringResources.get(StringKeyPrediction.PRED_DASHA_MERCURY, language)
    Planet.JUPITER -> StringResources.get(StringKeyPrediction.PRED_DASHA_JUPITER, language)
    Planet.VENUS -> StringResources.get(StringKeyPrediction.PRED_DASHA_VENUS, language)
    Planet.SATURN -> StringResources.get(StringKeyPrediction.PRED_DASHA_SATURN, language)
    Planet.RAHU -> StringResources.get(StringKeyPrediction.PRED_DASHA_RAHU, language)
    Planet.KETU -> StringResources.get(StringKeyPrediction.PRED_DASHA_KETU, language)
    else -> StringResources.get(StringKeyPrediction.PRED_DASHA_DEFAULT, language)
}

private fun getAntardashaEffect(planet: Planet, language: Language): String = when (planet) {
    Planet.SUN -> StringResources.get(StringKeyPrediction.PRED_AD_SUN, language)
    Planet.MOON -> StringResources.get(StringKeyPrediction.PRED_AD_MOON, language)
    Planet.MARS -> StringResources.get(StringKeyPrediction.PRED_AD_MARS, language)
    Planet.MERCURY -> StringResources.get(StringKeyPrediction.PRED_AD_MERCURY, language)
    Planet.JUPITER -> StringResources.get(StringKeyPrediction.PRED_AD_JUPITER, language)
    Planet.VENUS -> StringResources.get(StringKeyPrediction.PRED_AD_VENUS, language)
    Planet.SATURN -> StringResources.get(StringKeyPrediction.PRED_AD_SATURN, language)
    Planet.RAHU -> StringResources.get(StringKeyPrediction.PRED_AD_RAHU, language)
    Planet.KETU -> StringResources.get(StringKeyPrediction.PRED_AD_KETU, language)
    else -> StringResources.get(StringKeyPrediction.PRED_AD_DEFAULT, language)
}

private fun getTransitDescription(planet: Planet, language: Language): String = when (planet) {
    Planet.SUN -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_SUN, language)
    Planet.MOON -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_MOON, language)
    Planet.MARS -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_MARS, language)
    Planet.MERCURY -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_MERCURY, language)
    Planet.JUPITER -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_JUPITER, language)
    Planet.VENUS -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_VENUS, language)
    Planet.SATURN -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_SATURN, language)
    Planet.RAHU -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_RAHU, language)
    Planet.KETU -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_KETU, language)
    else -> StringResources.get(StringKeyPrediction.PRED_TRANSIT_DEFAULT, language)
}

private fun getShortTermPrediction(area: LifeArea, language: Language): String = when (area) {
    LifeArea.CAREER -> StringResources.get(StringKeyPrediction.PRED_CAREER_SHORT, language)
    LifeArea.FINANCE -> StringResources.get(StringKeyPrediction.PRED_FINANCE_SHORT, language)
    LifeArea.RELATIONSHIPS -> StringResources.get(StringKeyPrediction.PRED_REL_SHORT, language)
    LifeArea.HEALTH -> StringResources.get(StringKeyPrediction.PRED_HEALTH_SHORT, language)
    LifeArea.EDUCATION -> StringResources.get(StringKeyPrediction.PRED_EDU_SHORT, language)
    LifeArea.FAMILY -> StringResources.get(StringKeyPrediction.PRED_FAMILY_SHORT, language)
    LifeArea.SPIRITUAL -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_SHORT, language)
    else -> StringResources.get(StringKeyPrediction.PRED_CAREER_SHORT, language)
}

private fun getMediumTermPrediction(area: LifeArea, language: Language): String = when (area) {
    LifeArea.CAREER -> StringResources.get(StringKeyPrediction.PRED_CAREER_MED, language)
    LifeArea.FINANCE -> StringResources.get(StringKeyPrediction.PRED_FINANCE_MED, language)
    LifeArea.RELATIONSHIPS -> StringResources.get(StringKeyPrediction.PRED_REL_MED, language)
    LifeArea.HEALTH -> StringResources.get(StringKeyPrediction.PRED_HEALTH_MED, language)
    LifeArea.EDUCATION -> StringResources.get(StringKeyPrediction.PRED_EDU_MED, language)
    LifeArea.FAMILY -> StringResources.get(StringKeyPrediction.PRED_FAMILY_MED, language)
    LifeArea.SPIRITUAL -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_MED, language)
    else -> StringResources.get(StringKeyPrediction.PRED_CAREER_MED, language)
}

private fun getLongTermPrediction(area: LifeArea, language: Language): String = when (area) {
    LifeArea.CAREER -> StringResources.get(StringKeyPrediction.PRED_CAREER_LONG, language)
    LifeArea.FINANCE -> StringResources.get(StringKeyPrediction.PRED_FINANCE_LONG, language)
    LifeArea.RELATIONSHIPS -> StringResources.get(StringKeyPrediction.PRED_REL_LONG, language)
    LifeArea.HEALTH -> StringResources.get(StringKeyPrediction.PRED_HEALTH_LONG, language)
    LifeArea.EDUCATION -> StringResources.get(StringKeyPrediction.PRED_EDU_LONG, language)
    LifeArea.FAMILY -> StringResources.get(StringKeyPrediction.PRED_FAMILY_LONG, language)
    LifeArea.SPIRITUAL -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_LONG, language)
    else -> StringResources.get(StringKeyPrediction.PRED_CAREER_LONG, language)
}

private fun getKeyFactors(area: LifeArea, language: Language): List<String> = when (area) {
    LifeArea.CAREER -> listOf(
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_3, language)
    )
    LifeArea.FINANCE -> listOf(
        StringResources.get(StringKeyPrediction.PRED_FINANCE_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_FINANCE_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_FINANCE_KEY_3, language)
    )
    LifeArea.RELATIONSHIPS -> listOf(
        StringResources.get(StringKeyPrediction.PRED_REL_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_REL_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_REL_KEY_3, language)
    )
    LifeArea.HEALTH -> listOf(
        StringResources.get(StringKeyPrediction.PRED_HEALTH_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_HEALTH_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_HEALTH_KEY_3, language)
    )
    LifeArea.EDUCATION -> listOf(
        StringResources.get(StringKeyPrediction.PRED_EDU_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_EDU_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_EDU_KEY_3, language)
    )
    LifeArea.FAMILY -> listOf(
        StringResources.get(StringKeyPrediction.PRED_FAMILY_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_FAMILY_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_FAMILY_KEY_3, language)
    )
    LifeArea.SPIRITUAL -> listOf(
        StringResources.get(StringKeyPrediction.PRED_SPIRIT_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_SPIRIT_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_SPIRIT_KEY_3, language)
    )
    else -> listOf(
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_1, language),
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_2, language),
        StringResources.get(StringKeyPrediction.PRED_CAREER_KEY_3, language)
    )
}

private fun getAdvice(area: LifeArea, language: Language): String = when (area) {
    LifeArea.CAREER -> StringResources.get(StringKeyPrediction.PRED_CAREER_ADVICE, language)
    LifeArea.FINANCE -> StringResources.get(StringKeyPrediction.PRED_FINANCE_ADVICE, language)
    LifeArea.RELATIONSHIPS -> StringResources.get(StringKeyPrediction.PRED_REL_ADVICE, language)
    LifeArea.HEALTH -> StringResources.get(StringKeyPrediction.PRED_HEALTH_ADVICE, language)
    LifeArea.EDUCATION -> StringResources.get(StringKeyPrediction.PRED_EDU_ADVICE, language)
    LifeArea.FAMILY -> StringResources.get(StringKeyPrediction.PRED_FAMILY_ADVICE, language)
    LifeArea.SPIRITUAL -> StringResources.get(StringKeyPrediction.PRED_SPIRIT_ADVICE, language)
    else -> StringResources.get(StringKeyPrediction.PRED_CAREER_ADVICE, language)
}

private fun predictionDateFormatter(language: Language, pattern: String): DateTimeFormatter {
    val locale = if (language == Language.NEPALI) Locale("ne", "NP") else Locale.ENGLISH
    return DateTimeFormatter.ofPattern(pattern, locale)
}

@Composable
private fun getEnergyColor(energy: Int): Color = when {
    energy >= 8 -> AppTheme.SuccessColor
    energy >= 6 -> AppTheme.AccentGold
    energy >= 4 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

@Composable
private fun getPlanetColor(planet: Planet): Color = AppTheme.getPlanetColor(planet)





