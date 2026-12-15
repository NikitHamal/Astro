package com.jyotish.sakha.ui.screen.main

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAdvanced
import com.jyotish.sakha.core.common.StringKeyDashboard
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyShadbala
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jyotish.sakha.ui.viewmodel.AsyncAnalysisState
import com.jyotish.sakha.ui.viewmodel.ChartAnalysisCacheViewModel
import com.jyotish.sakha.ui.illustration.SakhaMascot
import com.jyotish.sakha.ui.illustration.SakhaPose
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.components.common.FitText
import com.jyotish.sakha.ui.components.common.JyotishMorphSearch
import com.jyotish.sakha.ui.components.common.BigThreeLine
import com.jyotish.sakha.ui.components.common.JyotishOutlinedButton
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.rememberPressShape
import com.jyotish.sakha.ui.components.common.EyebrowLabel
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ui.theme.displayCaps
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale


// ============================================================================
// MAIN HOME TAB COMPOSABLE - CELESTIAL DASHBOARD
// ============================================================================
@Composable
fun HomeTab(
    chart: VedicChart?,
    onFeatureClick: (InsightFeature) -> Unit,
    onAddNewChart: () -> Unit = {},
    onDrawCard: () -> Unit = {},
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 100.dp),
    cacheViewModel: ChartAnalysisCacheViewModel = hiltViewModel()
) {
    if (chart == null) {
        EmptyHomeState(
            onCreateProfile = onAddNewChart,
            modifier = modifier
        )
        return
    }

    val listState = rememberLazyListState()
    val colors = AppTheme.current
    val language = LocalLanguage.current

    // Load dasha timeline asynchronously via the shared Hilt calculation cache
    val ayanamsa by cacheViewModel.ayanamsa.collectAsStateWithLifecycle()
    val dashaYearBasis by cacheViewModel.dashaYearBasis.collectAsStateWithLifecycle()
    val dashaState by cacheViewModel.dashaState.collectAsStateWithLifecycle()
    val expectedDashaKey = remember(chart, dashaYearBasis, ayanamsa) {
        cacheViewModel.dashaKey(chart)
    }
    LaunchedEffect(expectedDashaKey) {
        cacheViewModel.loadDasha(chart)
    }
    val cachedDashaTimeline = remember(expectedDashaKey) {
        cacheViewModel.peekDasha(chart)
    }
    val dashaTimeline = when (val state = dashaState) {
        is AsyncAnalysisState.Success -> state.data.takeIf { state.key == expectedDashaKey } ?: cachedDashaTimeline
        else -> cachedDashaTimeline
    }
    val fallbackZone = remember(chart.birthData.timezone) { resolveZoneId(chart.birthData.timezone) }
    val now = rememberZonedNow(timeline = dashaTimeline, fallbackZone = fallbackZone)
    val today = now.toLocalDate()
    val currentDasha = remember(dashaTimeline, now) {
        dashaTimeline?.getDashaAtDate(now)?.mahadasha
    }

    // Fifty-six tools behind six accordions is a filing cabinet, not a menu.
    // The query matches a feature's name, its description and its enum name, so
    // "varga", "saturn" and "shodashvarga" all land somewhere; while it is
    // empty the screen is exactly what it was.
    var featureQuery by rememberSaveable { mutableStateOf("") }
    val featureMatches = remember(featureQuery, language) {
        val needle = featureQuery.trim()
        if (needle.isBlank()) {
            emptyList()
        } else {
            InsightFeature.entries.filter { feature ->
                feature.getLocalizedTitle(language).contains(needle, ignoreCase = true) ||
                    feature.getLocalizedDescription(language).contains(needle, ignoreCase = true) ||
                    feature.name.replace('_', ' ').contains(needle, ignoreCase = true)
            }
        }
    }

    val sunSign = remember(chart) {
        chart.planetPositions.find { it.planet == Planet.SUN }?.sign
            ?: ZodiacSign.fromLongitude(chart.planetPositions.firstOrNull()?.longitude ?: 0.0)
    }
    val moonSign = remember(chart) {
        chart.planetPositions.find { it.planet == Planet.MOON }?.sign ?: sunSign
    }
    val risingSign = remember(chart) { ZodiacSign.fromLongitude(chart.ascendant) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(colors.ScreenBackground),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(HomeDesignTokens.SectionSpacing)
    ) {
        // The timeline card is the screen's headline: the running dasha as an
        // arc, and the big three beneath it. The profile's name lives in the
        // top bar, so nothing here repeats it.
        item(key = "timeline_card") {
            HomeDashaCard(
                currentDasha = currentDasha,
                today = today,
                language = language,
                sun = sunSign.getLocalizedName(language),
                moon = moonSign.getLocalizedName(language),
                rising = risingSign.getLocalizedName(language),
                onClick = { onFeatureClick(InsightFeature.DASHAS) },
                modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding)
            )
        }

        // One compact row: an invitation to draw, or today's line once drawn. The ritual has its own screen.
        item(key = "wisdom_card") {
            HomeDrawCard(
                onClick = onDrawCard,
                modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding)
            )
        }

        // Quick Actions - Bento Grid
        item(key = "quick_actions") {
            QuickActionsSection(
                onFeatureClick = onFeatureClick,
                language = language
            )
        }

        // Today's Snapshot - Panchanga Strip
        item(key = "today_snapshot") {
            TodaySnapshotSection(
                today = today,
                language = language,
                onPanchangaClick = { onFeatureClick(InsightFeature.PANCHANGA) },
                onTransitsClick = { onFeatureClick(InsightFeature.TRANSITS) }
            )
        }

        // One reusable search: the section title morphs into the field.
        item(key = "feature_finder") {
            JyotishMorphSearch(
                title = stringResource(StringKey.HOME_CHART_ANALYSIS),
                query = featureQuery,
                onQueryChange = { featureQuery = it },
                placeholder = stringResource(StringKeyDashboard.FINDER_HINT, InsightFeature.entries.size),
                hasResults = featureQuery.isBlank() || featureMatches.isNotEmpty(),
                modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding)
            )
        }

        if (featureQuery.isNotBlank()) {
            item(key = "feature_matches") {
                FeatureFinderResults(
                    matches = featureMatches,
                    query = featureQuery,
                    language = language,
                    onFeatureClick = onFeatureClick
                )
            }
        } else {
            // Feature Categories
            item(key = "category_core") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_CORE_ANALYSIS),
                    subtitle = stringResource(StringKey.CATEGORY_CORE_DESC),
                    icon = Icons.Outlined.GridView,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.CORE.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_dashas") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_TIMING_SYSTEMS),
                    subtitle = stringResource(StringKey.CATEGORY_TIMING_DESC),
                    icon = Icons.Outlined.Timeline,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.TIMING_SYSTEMS.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_predictions") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_PREDICTIONS),
                    subtitle = stringResource(StringKey.CATEGORY_PREDICTIONS_DESC),
                    icon = Icons.Outlined.AutoAwesome,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.PREDICTIONS.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_strength") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_STRENGTH_ANALYSIS),
                    subtitle = stringResource(StringKey.CATEGORY_STRENGTH_DESC),
                    icon = Icons.Outlined.Speed,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.STRENGTH_ANALYSIS.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_advanced") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_ADVANCED),
                    subtitle = stringResource(StringKey.CATEGORY_ADVANCED_DESC),
                    icon = Icons.Outlined.Psychology,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.ADVANCED.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_remedial") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_REMEDIAL),
                    subtitle = stringResource(StringKey.CATEGORY_REMEDIAL_DESC),
                    icon = Icons.Outlined.Spa,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.REMEDIAL.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
