package com.jyotish.sakha.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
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
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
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
                        modifier = Modifier.padding(
                            horizontal = ScreenSpacing.ScreenHorizontal,
                            vertical = ScreenSpacing.TightGap
                        )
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

    // Every card in this screen carried its own `padding(horizontal = 16,
    // vertical = 8)` while the list added nothing but a leading 8dp spacer.
    // The list owns the gutters and the gaps now, and the cards own neither.
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "life_path") {
            LifePathCard(data.lifeOverview)
        }

        if (data.karmicPatterns.isNotEmpty()) {
            item(key = "karmic") {
                KarmicPatternsCard(data.karmicPatterns)
            }
        }

        item(key = "current_period") {
            CurrentPeriodCard(data.currentPeriod)
        }

        if (data.activeYogas.isNotEmpty()) {
            item(key = "yogas") {
                ActiveYogasSummaryCard(data.activeYogas)
            }
        }

        item(key = "challenges") {
            ChallengesOpportunitiesCard(data.challengesOpportunities)
        }

        item(key = "areas_glance") {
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
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "areas_label") {
            SectionLabel(
                title = StringResources.get(StringKey.PREDICTIONS_TAB_LIFE_AREAS, currentLanguage()),
                count = data.lifeAreas.size,
                accent = AppTheme.AccentPrimary
            )
        }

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
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        if (data.timing.favorablePeriods.isNotEmpty()) {
            item(key = "favorable") {
                FavorablePeriodsCard(data.timing.favorablePeriods)
            }
        }

        if (data.timing.unfavorablePeriods.isNotEmpty()) {
            item(key = "unfavorable") {
                UnfavorablePeriodsCard(data.timing.unfavorablePeriods)
            }
        }

        if (data.timing.keyDates.isNotEmpty()) {
            item(key = "key_dates") {
                KeyDatesCard(data.timing.keyDates)
            }
        }
    }
}

@Composable
private fun RemediesTabContent(data: PredictionData) {
    // Was a verticalScroll Column with its own 16dp pad and a stray 8dp
    // spacer; it is the same list as the other three tabs now.
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "remedies") {
            RemedialSuggestionsCard(data.remedies, data.currentPeriod.dashaInfo)
        }
    }
}

// Card Composables
@Composable
private fun LifePathCard(overview: LifeOverview) {
    val language = currentLanguage()

    KitCard {
        KitFieldLabel(
            text = StringResources.get(StringKey.PREDICTIONS_YOUR_LIFE_PATH, language),
            color = AppTheme.AccentPrimary
        )

        KitCardHeader(
            title = overview.lifeTheme,
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.TrendingUp,
                    color = AppTheme.AccentPrimary,
                    size = 48.dp
                )
            }
        )

        KitBody(text = overview.overallPath)

        if (overview.keyStrengths.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(
                text = StringResources.get(StringKey.PREDICTIONS_KEY_STRENGTHS, language),
                color = AppTheme.SuccessColor
            )
            overview.keyStrengths.forEach { strength ->
                KitBullet(
                    text = strength,
                    icon = Icons.Filled.CheckCircle,
                    markerColor = AppTheme.SuccessColor
                )
            }
        }

        KitInnerDivider()

        KitFieldLabel(
            text = StringResources.get(StringKey.PREDICTIONS_SPIRITUAL_PATH, language),
            color = AppTheme.LifeAreaSpiritual
        )
        KitBody(text = overview.spiritualPath)
    }
}

@Composable
private fun KarmicPatternsCard(patterns: List<KarmicPatternView>) {
    val language = currentLanguage()

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKeyPrediction.PRED_LABEL_KARMIC_PATTERNS, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.AllInclusive,
                    color = AppTheme.AccentGold,
                    size = 44.dp
                )
            }
        )

        patterns.forEach { pattern ->
            KarmicPatternRow(pattern)
        }
    }
}

/**
 * The intensity used to sit in a pill with `softWrap = false` beside a title
 * that had no weight, so a long pattern name pushed the pill off the card.
 */
@Composable
private fun KarmicPatternRow(pattern: KarmicPatternView) {
    val language = currentLanguage()
    val intensity = pattern.intensity.coerceIn(1, 5)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.AccentGold.copy(alpha = 0.07f),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.AccentGold.copy(alpha = 0.22f)),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            KitBadge(
                text = intensity.localized(),
                color = AppTheme.AccentGold,
                size = 40.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
            ) {
                Text(
                    text = pattern.name,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = StringResources.get(StringKeyPrediction.PRED_LABEL_INTENSITY, language) +
                        stringResource(StringKeyUICommon.COLON) + " " + intensity.localized(),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S19,
                    color = AppTheme.TextMuted
                )
                KitBody(text = pattern.description)
            }
        }
    }
}

@Composable
private fun CurrentPeriodCard(period: CurrentPeriodAnalysis) {
    val language = currentLanguage()
    val energyColor = getEnergyColor(period.overallEnergy)

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKey.PREDICTIONS_CURRENT_PERIOD, language),
            meta = period.period,
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Schedule,
                    color = AppTheme.AccentPrimary,
                    size = 44.dp
                )
            },
            // The dasha name used to be a lone line under the header; it is
            // the period's status, so it reads as one.
            status = {
                StatusLine(
                    label = period.dashaInfo,
                    color = AppTheme.AccentPrimary
                )
            }
        )

        // The energy pill used to share a SpaceBetween row with the title and
        // squeezed it; it spans the card as a meter instead.
        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
            ) {
                KitFieldLabel(
                    text = StringResources.get(StringKey.PREDICTIONS_ENERGY_LEVEL, language),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = period.overallEnergy.localized() + "/" + 10.localized(),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S20,
                    color = energyColor
                )
            }
            KitMeter(
                fraction = period.overallEnergy.coerceIn(0, 10) / 10f,
                color = energyColor
            )
        }

        KitBody(text = period.dashaEffect)

        if (period.transitHighlights.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(text = StringResources.get(StringKey.PREDICTIONS_ACTIVE_TRANSITS, language))
            period.transitHighlights.forEach { transit ->
                TransitHighlightRow(transit)
            }
        }
    }
}

/**
 * A transit.
 *
 * This was a 140dp-wide chip in a horizontally scrolling row: the planet was
 * drawn as a `planet.symbol` glyph that no bundled font covers, and the
 * description was clamped to two ellipsised lines. Full width, real names,
 * nothing cut off.
 */
@Composable
private fun TransitHighlightRow(transit: TransitHighlight) {
    val language = currentLanguage()
    val planetColor = getPlanetColor(transit.planet)
    val trendColor = if (transit.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = planetColor.copy(alpha = 0.07f),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, planetColor.copy(alpha = 0.22f)),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            KitIconBadge(
                icon = if (transit.isPositive) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                color = trendColor,
                size = 38.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
            ) {
                Text(
                    text = transit.planet.getLocalizedName(language),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = planetColor
                )
                KitBody(text = transit.description)
            }
        }
    }
}

@Composable
private fun ActiveYogasSummaryCard(yogas: List<ActiveYoga>) {
    val language = currentLanguage()

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKey.PREDICTIONS_ACTIVE_YOGAS, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.AutoAwesome,
                    color = AppTheme.AccentGold,
                    size = 44.dp
                )
            }
        )

        // Used to show only the first three with no indication there were more.
        yogas.forEach { yoga ->
            YogaItem(yoga)
        }
    }
}

@Composable
private fun YogaItem(yoga: ActiveYoga) {
    val language = currentLanguage()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.AccentGold.copy(alpha = 0.07f),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.AccentGold.copy(alpha = 0.22f)),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
            ) {
                Text(
                    text = yoga.name,
                    modifier = Modifier.weight(1f),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = AppTheme.TextPrimary
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    repeat(yoga.strength.coerceIn(0, 5)) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = AppTheme.AccentGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Text(
                text = yoga.description,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = AppTheme.TextMuted
            )

            if (yoga.effects.isNotBlank()) {
                KitBody(text = yoga.effects)
            }

            // The contributing planets were drawn as bare `planet.symbol`
            // glyphs in a fixed Row; they are named tags that wrap now.
            if (yoga.planets.isNotEmpty()) {
                ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    yoga.planets.forEach { planet ->
                        PredictionTag(
                            text = planet.getLocalizedName(language),
                            color = getPlanetColor(planet)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PredictionTag(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = color
        )
    }
}

@Composable
private fun ChallengesOpportunitiesCard(data: ChallengesOpportunities) {
    val language = currentLanguage()

    KitCard {
        if (data.opportunities.isNotEmpty()) {
            KitFieldLabel(
                text = StringResources.get(StringKey.PREDICTIONS_OPPORTUNITIES, language),
                color = AppTheme.SuccessColor
            )
            // Both lists were capped at two with nothing to say so.
            data.opportunities.forEach { opportunity ->
                OpportunityItem(opportunity)
            }
        }

        if (data.currentChallenges.isNotEmpty()) {
            if (data.opportunities.isNotEmpty()) {
                KitInnerDivider()
            }
            KitFieldLabel(
                text = StringResources.get(StringKey.PREDICTIONS_CURRENT_CHALLENGES, language),
                color = AppTheme.WarningColor
            )
            data.currentChallenges.forEach { challenge ->
                ChallengeItem(challenge)
            }
        }
    }
}

/**
 * The shared body of an opportunity and a challenge: a tinted block whose
 * text column takes the full remaining width and is never clamped.
 */
@Composable
private fun OutlookItem(
    icon: ImageVector,
    color: Color,
    area: String,
    description: String,
    detailLabel: String,
    detail: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, color.copy(alpha = 0.22f)),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
            ) {
                Text(
                    text = area,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = color
                )
                KitBody(text = description)
                if (detail.isNotBlank()) {
                    Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                    KitFieldLabel(text = detailLabel, color = color)
                    KitBody(text = detail)
                }
            }
        }
    }
}

@Composable
private fun OpportunityItem(opportunity: Opportunity) {
    val language = currentLanguage()
    val detail = listOf(opportunity.timing, opportunity.howToLeverage)
        .filter { it.isNotBlank() }
        .joinToString(" " + stringResource(StringKeyUICommon.BULLET) + " ")

    OutlookItem(
        icon = Icons.Filled.CheckCircle,
        color = AppTheme.SuccessColor,
        area = opportunity.area,
        description = opportunity.description,
        // timing and howToLeverage were computed and then never rendered.
        detailLabel = StringResources.get(StringKeyPrediction.PRED_LABEL_HOW_TO_LEVERAGE, language),
        detail = detail
    )
}

@Composable
private fun ChallengeItem(challenge: Challenge) {
    val language = currentLanguage()

    OutlookItem(
        icon = Icons.Filled.Warning,
        color = AppTheme.WarningColor,
        area = challenge.area,
        description = challenge.description,
        // mitigation was computed and then never rendered.
        detailLabel = StringResources.get(StringKeyPrediction.PRED_LABEL_WHAT_HELPS, language),
        detail = challenge.mitigation
    )
}

@Composable
private fun QuickLifeAreasSummary(areas: List<LifeAreaPrediction>) {
    val language = currentLanguage()

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKey.PREDICTIONS_LIFE_AREAS_GLANCE, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.InsertChart,
                    color = AppTheme.AccentPrimary,
                    size = 44.dp
                )
            }
        )

        areas.forEach { area ->
            QuickLifeAreaRow(area)
        }
    }
}

@Composable
private fun QuickLifeAreaRow(area: LifeAreaPrediction) {
    val language = currentLanguage()
    val areaColor = area.area.color

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        Icon(
            area.area.icon,
            contentDescription = null,
            tint = areaColor,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Text(
            text = area.area.getLocalizedName(language),
            modifier = Modifier.weight(1f),
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = AppTheme.TextPrimary
        )
        RatingStars(rating = area.rating, color = areaColor, size = 14.dp)
    }
}

@Composable
private fun RatingStars(rating: Int, color: Color, size: Dp) {
    Row(
        modifier = Modifier.padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(5) { index ->
            Icon(
                if (index < rating) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = null,
                tint = if (index < rating) color else AppTheme.TextMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(size)
            )
        }
    }
}

@Composable
private fun LifeAreaDetailCard(area: LifeAreaPrediction) {
    val language = currentLanguage()
    var expanded by remember { mutableStateOf(false) }
    val areaColor = area.area.color
    val rotationAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(300),
        label = "area_rotation"
    )

    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = area.area.getLocalizedName(language),
            badge = {
                KitIconBadge(
                    icon = area.area.icon,
                    color = areaColor,
                    size = 46.dp
                )
            },
            status = { RatingStars(rating = area.rating, color = areaColor, size = 13.dp) },
            trailing = {
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotationAngle)
                )
            }
        )

        KitExpandable(expanded = expanded) {
            KitInnerDivider()

            PredictionTimeframe(
                StringResources.get(StringKey.PREDICTIONS_SHORT_TERM, language),
                area.shortTerm,
                areaColor
            )
            PredictionTimeframe(
                StringResources.get(StringKey.PREDICTIONS_MEDIUM_TERM, language),
                area.mediumTerm,
                areaColor
            )
            PredictionTimeframe(
                StringResources.get(StringKey.PREDICTIONS_LONG_TERM, language),
                area.longTerm,
                areaColor
            )

            if (area.keyFactors.isNotEmpty()) {
                KitInnerDivider()
                KitFieldLabel(
                    text = StringResources.get(StringKeyPrediction.PRED_LABEL_KEY_FACTORS, language),
                    color = areaColor
                )
                area.keyFactors.forEach { factor ->
                    KitBullet(text = factor, markerColor = areaColor)
                }
            }

            if (area.advice.isNotBlank()) {
                KitNote(
                    text = area.advice,
                    icon = Icons.Outlined.Lightbulb,
                    tone = areaColor
                )
            }
        }
    }
}

@Composable
private fun PredictionTimeframe(title: String, prediction: String, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        KitFieldLabel(text = title, color = color)
        KitBody(text = prediction)
    }
}

@Composable
private fun FavorablePeriodsCard(periods: List<FavorablePeriod>) {
    val language = currentLanguage()
    val dateFormatter = predictionDateFormatter(language, "MMM dd, yyyy")

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKey.PREDICTIONS_FAVORABLE_PERIODS, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.TrendingUp,
                    color = AppTheme.SuccessColor,
                    size = 44.dp
                )
            }
        )

        periods.forEach { period ->
            PeriodBlock(
                range = period.startDate.format(dateFormatter) + " – " +
                    period.endDate.format(dateFormatter),
                reason = period.reason,
                listLabel = StringResources.get(StringKey.PREDICTIONS_BEST_FOR, language),
                items = period.bestFor,
                color = AppTheme.SuccessColor
            )
        }
    }
}

@Composable
private fun UnfavorablePeriodsCard(periods: List<UnfavorablePeriod>) {
    val language = currentLanguage()
    val dateFormatter = predictionDateFormatter(language, "MMM dd, yyyy")

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKey.PREDICTIONS_CAUTION_PERIODS, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.TrendingDown,
                    color = AppTheme.WarningColor,
                    size = 44.dp
                )
            }
        )

        periods.forEach { period ->
            PeriodBlock(
                range = period.startDate.format(dateFormatter) + " – " +
                    period.endDate.format(dateFormatter),
                reason = period.reason,
                listLabel = StringResources.get(StringKey.PREDICTIONS_CAUTION_FOR, language),
                items = period.avoid,
                color = AppTheme.WarningColor
            )
        }
    }
}

/**
 * One dated window. The favourable and caution cards were byte-identical
 * apart from their tint, and each carried its own copy of the bullet rows
 * whose hand-rolled "• " prefix sat in the same Row as the wrapping text,
 * so the second line of every bullet ran back under the marker.
 */
@Composable
private fun PeriodBlock(
    range: String,
    reason: String,
    listLabel: String,
    items: List<String>,
    color: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, color.copy(alpha = 0.22f)),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
        ) {
            Text(
                text = range,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = color
            )
            KitBody(text = reason)

            if (items.isNotEmpty()) {
                KitFieldLabel(text = listLabel, color = color)
                items.forEach { item ->
                    KitBullet(text = item, markerColor = color)
                }
            }
        }
    }
}

@Composable
private fun KeyDatesCard(dates: List<KeyDate>) {
    val language = currentLanguage()
    val dateFormatter = predictionDateFormatter(language, "EEEE, MMM dd")

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKey.PREDICTIONS_IMPORTANT_DATES, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.CalendarToday,
                    color = AppTheme.AccentPrimary,
                    size = 44.dp
                )
            }
        )

        dates.forEachIndexed { index, keyDate ->
            // The divider used to be decided by `dates.last() != keyDate`,
            // which compares values: two identical entries dropped the rule.
            if (index > 0) {
                KitInnerDivider()
            }
            val dateColor = if (keyDate.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                KitBadge(
                    text = keyDate.date.dayOfMonth.localized(),
                    color = dateColor,
                    size = 42.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
                ) {
                    Text(
                        text = keyDate.date.format(dateFormatter),
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        lineHeight = NeoVedicFontSizes.S19,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = keyDate.event,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = NeoVedicFontSizes.S15,
                        lineHeight = NeoVedicFontSizes.S21,
                        color = AppTheme.TextPrimary
                    )
                    KitBody(text = keyDate.significance)
                }
            }
        }
    }
}

@Composable
private fun RemedialSuggestionsCard(remedies: List<String>, currentPeriod: String) {
    val language = currentLanguage()

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKey.PREDICTIONS_REMEDIAL_SUGGESTIONS, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Spa,
                    color = AppTheme.AccentPrimary,
                    size = 44.dp
                )
            }
        )

        KitNote(
            text = StringResources.get(StringKeyPrediction.PRED_REMEDY_FOR_PERIOD, language, currentPeriod),
            icon = Icons.Outlined.Info,
            tone = AppTheme.AccentPrimary
        )

        remedies.forEachIndexed { index, remedy ->
            KitBullet(
                text = remedy,
                marker = (index + 1).localized() + stringResource(StringKeyUICommon.DOT),
                markerColor = AppTheme.AccentPrimary
            )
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
        CalculatingState(label = StringResources.get(StringKey.PREDICTIONS_CALCULATING, language))
    }
}

/**
 * The error state had no horizontal inset at all, so a long message ran to
 * both edges, and the retry button was left at its default height.
 */
@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = currentLanguage()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = AppTheme.ErrorColor,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Text(
            text = StringResources.get(StringKey.PREDICTIONS_ERROR_LOADING, language),
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S24,
            lineHeight = NeoVedicFontSizes.S30,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = message,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = AppTheme.AccentPrimary),
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            modifier = Modifier.heightIn(min = 52.dp)
        ) {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Text(
                text = StringResources.get(StringKey.BTN_RETRY, language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                color = AppTheme.ButtonText
            )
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





