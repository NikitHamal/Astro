package com.jyotish.sakha.ui.screen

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
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.StringKeyPrediction
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import android.content.Context
import com.jyotish.sakha.ephemeris.inference.CanonicalInferenceEngine
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.components.common.vedicCornerMarkers
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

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
    val context = LocalContext.current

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
                    calculatePredictions(context, chart, language)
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
                                    calculatePredictions(context, chart, language)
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
                        modifier = Modifier.padding(horizontal = com.jyotish.sakha.ui.theme.NeoVedicTokens.ScreenPadding, vertical = com.jyotish.sakha.ui.theme.NeoVedicTokens.SpaceXS)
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
    val karmicPatterns: List<KarmicPatternView>,
    val challengesOpportunities: ChallengesOpportunities,
    val timing: TimingAnalysis,
    val remedies: List<String>
)

data class KarmicPatternView(
    val name: String,
    val description: String,
    val intensity: Int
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
    val area: com.jyotish.sakha.core.model.LifeArea,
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

        // Karmic Patterns
        if (data.karmicPatterns.isNotEmpty()) {
            item {
                KarmicPatternsCard(data.karmicPatterns)
            }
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
private fun KarmicPatternsCard(patterns: List<KarmicPatternView>) {
    val language = currentLanguage()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .vedicCornerMarkers(color = AppTheme.AccentGold),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.AllInclusive,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Karmic Patterns",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            patterns.forEachIndexed { index, pattern ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(verticalAlignment = Alignment.Top) {
                    Surface(
                        color = AppTheme.AccentGold.copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = pattern.intensity.coerceIn(1, 5).toString(),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = AppTheme.AccentGold,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = pattern.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = pattern.description,
                            fontFamily = PoppinsFontFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AppTheme.TextSecondary,
                            lineHeight = 20.sp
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
                        .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius))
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
                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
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
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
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
private fun calculatePredictions(context: Context, chart: VedicChart, language: Language): PredictionData {
    val report = CanonicalInferenceEngine.analyze(context, chart, language)

    val lifeOverview = LifeOverview(
        overallPath = report.narratives.overview.overallPath,
        keyStrengths = report.narratives.overview.keyStrengths,
        lifeTheme = report.narratives.overview.lifeTheme,
        spiritualPath = report.narratives.overview.spiritualPath
    )

    val currentPeriod = CurrentPeriodAnalysis(
        dashaInfo = report.narratives.currentPeriod.dashaInfo,
        dashaEffect = report.narratives.currentPeriod.dashaEffect,
        transitHighlights = report.judgments.currentPeriod.transitActivations.take(5).map { activation ->
            TransitHighlight(
                planet = activation.planet,
                description = activation.summary,
                impact = ((kotlin.math.abs(activation.score) * 3.0).roundToInt()).coerceIn(1, 10),
                isPositive = activation.score >= 0
            )
        },
        overallEnergy = report.judgments.currentPeriod.overallEnergy.roundToInt().coerceIn(1, 10),
        period = report.narratives.currentPeriod.periodLabel
    )

    val lifeAreas = report.narratives.areas.map { narrative ->
        val judgment = report.judgments.areas.first { it.area == narrative.area }
        LifeAreaPrediction(
            area = narrative.area,
            rating = (((judgment.netScore + 10.0) / 4.0).roundToInt()).coerceIn(1, 5),
            shortTerm = narrative.shortTerm,
            mediumTerm = narrative.mediumTerm,
            longTerm = narrative.longTerm,
            keyFactors = (listOf(narrative.headline) + narrative.keyFactors).distinct().take(6),
            advice = narrative.advice
        )
    }

    val activeYogas = report.activeYogas.map { yoga ->
        ActiveYoga(
            name = yoga.name,
            description = yoga.description,
            strength = ((yoga.strengthPercentage / 20.0).roundToInt()).coerceIn(1, 5),
            effects = yoga.effects,
            planets = yoga.planets
        )
    }

    val karmicPatterns = report.judgments.karmicPatterns.map { pattern ->
        KarmicPatternView(
            name = pattern.name,
            description = pattern.summary,
            intensity = pattern.intensity.roundToInt().coerceIn(1, 5)
        )
    }

    val challenges = report.judgments.areas
        .sortedByDescending { it.resistanceScore }
        .take(3)
        .map { area ->
            val narrative = report.narratives.areas.first { it.area == area.area }
            Challenge(
                area = area.area.getLocalizedName(language),
                description = narrative.mediumTerm,
                severity = area.resistanceScore.roundToInt().coerceIn(1, 5),
                mitigation = narrative.advice
            )
        }

    val opportunities = report.judgments.areas
        .sortedByDescending { it.netScore }
        .take(3)
        .map { area ->
            val narrative = report.narratives.areas.first { it.area == area.area }
            val nextSupportive = report.judgments.timing.favorableWindows.firstOrNull { area.area in it.focusAreas }
            Opportunity(
                area = area.area.getLocalizedName(language),
                description = narrative.headline,
                timing = nextSupportive?.let { "${it.startDate} - ${it.endDate}" } ?: report.narratives.currentPeriod.periodLabel,
                howToLeverage = narrative.advice
            )
        }

    val timing = TimingAnalysis(
        favorablePeriods = report.judgments.timing.favorableWindows.map { window ->
            FavorablePeriod(
                startDate = window.startDate,
                endDate = window.endDate,
                reason = window.summary,
                bestFor = window.focusAreas.map { it.getLocalizedName(language) }
            )
        },
        unfavorablePeriods = report.judgments.timing.challengingWindows.map { window ->
            UnfavorablePeriod(
                startDate = window.startDate,
                endDate = window.endDate,
                reason = window.summary,
                avoid = window.focusAreas.map { it.getLocalizedName(language) }
            )
        },
        keyDates = report.judgments.timing.keyDates.map { key ->
            KeyDate(
                date = key.date,
                event = key.event,
                significance = key.significance,
                isPositive = key.isPositive
            )
        }
    )

    val remedies = buildList {
        report.remedies.prioritizedRemedies.take(5).forEach { remedy ->
            add(listOf(remedy.title, remedy.description, remedy.method).filter { it.isNotBlank() }.joinToString(": "))
        }
        addAll(report.remedies.generalRecommendations.take(3))
    }.distinct()

    return PredictionData(
        chart = chart,
        lifeOverview = lifeOverview,
        currentPeriod = currentPeriod,
        lifeAreas = lifeAreas,
        activeYogas = activeYogas,
        karmicPatterns = karmicPatterns,
        challengesOpportunities = ChallengesOpportunities(
            currentChallenges = challenges,
            opportunities = opportunities
        ),
        timing = timing,
        remedies = remedies
    )
}

// Remaining UI helpers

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





