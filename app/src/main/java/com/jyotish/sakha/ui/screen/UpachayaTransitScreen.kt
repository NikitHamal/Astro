package com.jyotish.sakha.ui.screen

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.IconButton
import com.jyotish.sakha.ui.components.common.JyotishTabRow
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.UpachayaTransitTracker
import com.jyotish.sakha.ephemeris.UpachayaTransitAnalysis
import com.jyotish.sakha.ephemeris.UpachayaTransit
import com.jyotish.sakha.ephemeris.UpachayaLevel
import com.jyotish.sakha.ephemeris.HouseStrength
import com.jyotish.sakha.ephemeris.TransitQuality
import com.jyotish.sakha.ephemeris.AlertType
import com.jyotish.sakha.ephemeris.AlertPriority
import com.jyotish.sakha.ephemeris.TransitReference
import com.jyotish.sakha.ephemeris.HouseTransitAnalysis
import com.jyotish.sakha.ephemeris.UpachayaAlert
import com.jyotish.sakha.ephemeris.UpcomingUpachayaTransit
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.caps
import com.jyotish.sakha.ui.components.common.KitCard

/**
 * Upachaya Transit Screen
 *
 * Tracks beneficial transits through Upachaya houses (3, 6, 10, 11) where
 * natural malefics give especially good results. Provides:
 * - Current transit positions relative to Moon and Lagna
 * - House-wise analysis of growth opportunities
 * - Alerts for significant planetary transits
 * - Recommendations for maximizing transit benefits
 *
 * Based on: Phaladeepika, BPHS transit rules
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpachayaTransitScreen(
    chart: VedicChart?,
    transitPositions: List<PlanetPosition>,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.UPACHAYA_SCREEN_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = currentLanguage()
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var isCalculating by remember { mutableStateOf(true) }
    var analysisResult by remember { mutableStateOf<UpachayaTransitAnalysis?>(null) }
    var upcomingTransits by remember { mutableStateOf<List<UpcomingUpachayaTransit>>(emptyList()) }

    val tabs = listOf(
        stringResource(StringKeyDosha.SCREEN_OVERVIEW),
        stringResource(StringKeyDosha.UPACHAYA_HOUSE_ANALYSIS),
        stringResource(StringKeyDosha.UPACHAYA_TRANSIT_DETAILS),
        stringResource(StringKeyDosha.UPACHAYA_UPCOMING_TRANSITS)
    )

    // Calculate analysis
    LaunchedEffect(chart, transitPositions, language) {
        isCalculating = true
        withContext(Dispatchers.Default) {
            analysisResult = UpachayaTransitTracker.analyzeUpachayaTransits(chart, transitPositions, language)
            upcomingTransits = UpachayaTransitTracker.getUpcomingTransits(chart, language)
        }
        isCalculating = false
    }

    Scaffold(
        topBar = {
            JyotishPageHeader(
                title = stringResource(StringKeyDosha.UPACHAYA_SCREEN_TITLE),
                subtitle = stringResource(StringKeyDosha.UPACHAYA_SCREEN_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyDosha.UPACHAYA_SCREEN_ABOUT),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        when {
            isCalculating -> LoadingContent(paddingValues)
            analysisResult == null -> ErrorContent(
                paddingValues = paddingValues,
                message = stringResource(StringKeyDosha.SCREEN_ERROR_CALCULATION)
            )
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(AppTheme.ScreenBackground),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    // Tab Row
                    item {
                        TabSelector(
                            tabs = tabs,
                            selectedIndex = selectedTab,
                            onTabSelected = { selectedTab = it }
                        )
                    }

                    // Content based on selected tab
                    when (selectedTab) {
                        0 -> item { OverviewTab(analysisResult!!, language) }
                        1 -> item { HouseAnalysisTab(analysisResult!!, language) }
                        2 -> item { TransitDetailsTab(analysisResult!!, language) }
                        3 -> item { UpcomingTransitsTab(upcomingTransits, language) }
                    }
                }
            }
        }
    }

    // Info Dialog
    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = {
                Text(
                    stringResource(StringKeyDosha.UPACHAYA_SCREEN_ABOUT),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column {
                    Text(
                        stringResource(StringKeyDosha.UPACHAYA_SCREEN_ABOUT_DESC),
                        style = JyotishTypeScale.BodyLarge,
                        color = AppTheme.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = AppTheme.InfoColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                stringResource(StringKeyDosha.UPACHAYA_ACTIVE_TRANSITS),
                                style = JyotishTypeScale.StatusLabel,
                                color = AppTheme.TextPrimary
                            )
                            Text(
                                "${getHouseName(3, language)}, ${getHouseName(6, language)}, ${getHouseName(10, language)}, ${getHouseName(11, language)}",
                                style = JyotishTypeScale.BodyCompact,
                                color = AppTheme.TextSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text(
                        stringResource(StringKey.BTN_CLOSE),
                        color = AppTheme.AccentPrimary,
                        style = JyotishTypeScale.DataValue
                    )
                }
            },
            containerColor = AppTheme.CardBackground,
            shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
        )
    }
}

@Composable
private fun LoadingContent(paddingValues: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentAlignment = Alignment.Center
    ) {
        CalculatingState(label = stringResource(StringKeyDosha.SCREEN_CALCULATING))
    }
}

@Composable
private fun ErrorContent(paddingValues: PaddingValues, message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentAlignment = Alignment.Center
    ) {
        JyotishEmptyState(
            title = stringResource(StringKeyDosha.UPACHAYA_SCREEN_TITLE),
            subtitle = message,
            icon = Icons.Outlined.ErrorOutline
        )
    }
}

@Composable
private fun TabSelector(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    JyotishTabRow(
        tabs = tabs.mapIndexed { index, title ->
            TabItem(
                title = title,
                accentColor = if (selectedIndex == index) AppTheme.AccentPrimary else Color.Unspecified
            )
        },
        selectedIndex = selectedIndex,
        onTabSelected = onTabSelected,
        modifier = Modifier.padding(
            horizontal = com.jyotish.sakha.ui.theme.JyotishTokens.ScreenPadding,
            vertical = com.jyotish.sakha.ui.theme.JyotishTokens.SpaceXS
        )
    )
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector, tint: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, style = JyotishTypeScale.RowTitle, color = AppTheme.TextPrimary)
    }
}

// ============================================
// OVERVIEW TAB
// ============================================
@Composable
private fun OverviewTab(analysis: UpachayaTransitAnalysis, language: Language) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Overall Assessment Card
        OverallAssessmentCard(analysis, language)

        // Reference Points
        ReferencePointsCard(analysis, language)

        // Active Alerts
        if (analysis.alerts.isNotEmpty()) {
            SectionHeader(
                title = stringResource(StringKeyDosha.UPACHAYA_ACTIVE_ALERTS),
                icon = Icons.Filled.Notifications,
                tint = AppTheme.AccentGold
            )
            analysis.alerts.forEach { alert ->
                AlertCard(alert, language)
            }
        }

        // Most Significant Transits
        if (analysis.mostSignificantTransits.isNotEmpty()) {
            SectionHeader(
                title = stringResource(StringKeyDosha.UPACHAYA_SIGNIFICANT_TRANSITS),
                icon = Icons.Filled.Star,
                tint = AppTheme.AccentPrimary
            )
            analysis.mostSignificantTransits.forEach { transit ->
                SignificantTransitCard(transit, language)
            }
        }

        // Recommendations
        if (analysis.recommendations.isNotEmpty()) {
            RecommendationsCard(analysis.recommendations)
        }
    }
}

@Composable
private fun OverallAssessmentCard(analysis: UpachayaTransitAnalysis, language: Language) {
    val assessment = analysis.overallAssessment

    val (backgroundColor, iconColor, icon) = when (assessment.level) {
        UpachayaLevel.EXCEPTIONAL -> Triple(
            AppTheme.SuccessColor.copy(alpha = 0.15f),
            AppTheme.SuccessColor,
            Icons.Filled.Star
        )
        UpachayaLevel.HIGH -> Triple(
            AppTheme.SuccessColor.copy(alpha = 0.1f),
            AppTheme.SuccessColor,
            Icons.Filled.TrendingUp
        )
        UpachayaLevel.MODERATE -> Triple(
            AppTheme.AccentGold.copy(alpha = 0.1f),
            AppTheme.AccentGold,
            Icons.Filled.TrendingFlat
        )
        UpachayaLevel.LOW -> Triple(
            AppTheme.TextMuted.copy(alpha = 0.1f),
            AppTheme.TextMuted,
            Icons.Filled.HourglassEmpty
        )
    }

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        border = iconColor.copy(alpha = 0.3f),
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        stringResource(StringKeyDosha.UPACHAYA_TRANSIT_ASSESSMENT),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        "${stringResource(StringKeyDosha.QUALITY_LABEL)}: ${assessment.level.getLocalizedName(language)}",
                        style = JyotishTypeScale.DataValue,
                        color = iconColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Progress Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(StringKeyDosha.UPACHAYA_SIGNIFICANCE),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    "${assessment.score.toInt()}%",
                    style = JyotishTypeScale.RowTitle,
                    color = iconColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (assessment.score / 100.0).coerceIn(0.0, 1.0).toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)),
                color = iconColor,
                trackColor = AppTheme.ChipBackground
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                assessment.summary,
                style = JyotishTypeScale.Body,
                color = AppTheme.TextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = AppTheme.ChipBackground,
                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        tint = AppTheme.InfoColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        assessment.keyPeriod,
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferencePointsCard(analysis: UpachayaTransitAnalysis, language: Language) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(StringKeyDosha.UPACHAYA_REFERENCE_POINTS),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AppTheme.PlanetMoon.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.NightsStay,
                            contentDescription = null,
                            tint = AppTheme.PlanetMoon,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(stringResource(StringKeyDosha.UPACHAYA_MOON_SIGN), style = JyotishTypeScale.Meta, color = AppTheme.TextMuted)
                    Text(
                        analysis.moonSign.getLocalizedName(language),
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AppTheme.AccentPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Home,
                            contentDescription = null,
                            tint = AppTheme.AccentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(stringResource(StringKeyDosha.UPACHAYA_LAGNA), style = JyotishTypeScale.Meta, color = AppTheme.TextMuted)
                    Text(
                        analysis.lagnaSign.getLocalizedName(language),
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AppTheme.SuccessColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${analysis.activeUpachayaTransits.size}",
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.SuccessColor
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(stringResource(StringKeyDosha.UPACHAYA_ACTIVE), style = JyotishTypeScale.Meta, color = AppTheme.TextMuted)
                    Text(
                        stringResource(StringKeyDosha.UPACHAYA_SCREEN_TITLE),
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertCard(alert: UpachayaAlert, language: Language) {
    val (backgroundColor, iconColor, icon) = when (alert.type) {
        AlertType.OPPORTUNITY -> Triple(
            AppTheme.SuccessColor.copy(alpha = 0.1f),
            AppTheme.SuccessColor,
            Icons.Filled.TrendingUp
        )
        AlertType.MAJOR_TRANSIT -> Triple(
            AppTheme.AccentPrimary.copy(alpha = 0.1f),
            AppTheme.AccentPrimary,
            Icons.Filled.Star
        )
        AlertType.FORTUNE -> Triple(
            AppTheme.AccentGold.copy(alpha = 0.1f),
            AppTheme.AccentGold,
            Icons.Filled.AutoAwesome
        )
        AlertType.CAUTION -> Triple(
            AppTheme.WarningColor.copy(alpha = 0.1f),
            AppTheme.WarningColor,
            Icons.Outlined.Warning
        )
    }

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        background = backgroundColor,
        border = AppTheme.BorderColor,
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    alert.message,
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextPrimary
                )
            }
            if (alert.priority == AlertPriority.HIGH) {
                Surface(
                    color = iconColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                ) {
                    Text(
                        stringResource(com.jyotish.sakha.core.common.StringKeySaham.ACTIVATED),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = JyotishTypeScale.StatusLabel,
                        color = iconColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun SignificantTransitCard(transit: UpachayaTransit, language: Language) {
    val qualityColor = when (transit.transitQuality) {
        TransitQuality.EXCELLENT -> AppTheme.SuccessColor
        TransitQuality.GOOD -> AppTheme.SuccessColor.copy(alpha = 0.8f)
        TransitQuality.FAVORABLE -> AppTheme.AccentGold
        TransitQuality.NEUTRAL -> AppTheme.TextMuted
    }

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AppTheme.getPlanetColor(transit.planet).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    transit.planet.displayName.take(2),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.getPlanetColor(transit.planet)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        transit.planet.getLocalizedName(language),
                        modifier = Modifier.weight(1f, fill = false),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                    Surface(
                        color = qualityColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                    ) {
                        Text(
                            transit.transitQuality.getLocalizedName(language),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = JyotishTypeScale.Meta,
                            color = qualityColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Text(
                    "${transit.transitSign.getLocalizedName(language)} \u2022 ${getHouseName(transit.houseFromReference, language)} ${stringResource(StringKeyDosha.FROM_LABEL)} ${transit.reference.getLocalizedName(language)}",
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted
                )
                Text(
                    "${stringResource(StringKeyDosha.UPACHAYA_SIGNIFICANCE)}: ${transit.significance.toInt()}%",
                    style = JyotishTypeScale.Meta,
                    color = qualityColor
                )
            }
        }
    }
}

@Composable
private fun RecommendationsCard(recommendations: List<String>) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Lightbulb,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    stringResource(StringKeyDosha.SCREEN_RECOMMENDATIONS),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            recommendations.forEach { rec ->
                Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = AppTheme.SuccessColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(rec, style = JyotishTypeScale.BodyCompact, color = AppTheme.TextSecondary)
                }
            }
        }
    }
}

// ============================================
// HOUSE ANALYSIS TAB
// ============================================
@Composable
private fun HouseAnalysisTab(analysis: UpachayaTransitAnalysis, language: Language) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Introduction Card
        item {
            KitCard(
                modifier = Modifier.fillMaxWidth(),
                background = AppTheme.AccentPrimary.copy(alpha = 0.08f),
                border = AppTheme.AccentPrimary.copy(alpha = 0.30f),
                padding = 0.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        stringResource(StringKeyDosha.UPACHAYA_ABOUT),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        stringResource(StringKeyDosha.UPACHAYA_TRANSIT_ABOUT_DESC),
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }

        // House-wise Analysis Cards
        items(analysis.houseWiseAnalysis.entries.toList().sortedBy { it.key }) { (house, houseAnalysis) ->
            HouseAnalysisCard(houseAnalysis, language)
        }
    }
}

@Composable
private fun HouseAnalysisCard(analysis: HouseTransitAnalysis, language: Language) {
    val strengthColor = when (analysis.strength) {
        HouseStrength.VERY_STRONG -> AppTheme.SuccessColor
        HouseStrength.STRONG -> AppTheme.SuccessColor.copy(alpha = 0.8f)
        HouseStrength.MODERATE -> AppTheme.AccentGold
        HouseStrength.MILD -> AppTheme.TextMuted
        HouseStrength.INACTIVE -> AppTheme.TextMuted.copy(alpha = 0.5f)
    }

    val houseIcon = when (analysis.house) {
        3 -> Icons.Filled.Shield
        6 -> Icons.Filled.Security
        10 -> Icons.Filled.Work
        11 -> Icons.Filled.Paid
        else -> Icons.Filled.Home
    }

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        background = if (analysis.strength != HouseStrength.INACTIVE)
                strengthColor.copy(alpha = 0.05f)
            else AppTheme.CardBackground,
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(strengthColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            houseIcon,
                            contentDescription = null,
                            tint = strengthColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "${getHouseName(analysis.house, language)} ${stringResource(StringKeyDosha.HOUSE_LABEL)}",
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            analysis.houseTheme,
                            style = JyotishTypeScale.BodyCompact,
                            color = AppTheme.TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = strengthColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                ) {
                    Text(
                        analysis.strength.getLocalizedName(language),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = JyotishTypeScale.Meta,
                        color = strengthColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Transiting Planets
            if (analysis.transitingPlanets.isNotEmpty()) {
                Text(
                    stringResource(StringKeyDosha.PLANETS_TITLE),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(analysis.transitingPlanets) { planet ->
                        Surface(
                            color = AppTheme.getPlanetColor(planet).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                        ) {
                            Text(
                                planet.getLocalizedName(language),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = JyotishTypeScale.Meta,
                                color = AppTheme.getPlanetColor(planet),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Effects
            if (analysis.effects.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                analysis.effects.forEach { effect ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("\u2022", color = strengthColor, style = JyotishTypeScale.Meta)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            effect,
                            style = JyotishTypeScale.BodyCompact,
                            color = AppTheme.TextSecondary
                        )
                    }
                }
            }

            // Timing
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                analysis.timing,
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
            )
        }
    }
}

// ============================================
// TRANSIT DETAILS TAB
// ============================================
@Composable
private fun TransitDetailsTab(analysis: UpachayaTransitAnalysis, language: Language) {
    var selectedReference by remember { mutableStateOf(TransitReference.MOON) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Reference Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                com.jyotish.sakha.ui.components.common.JyotishChoicePill(
                    selected = selectedReference == TransitReference.MOON,
                    onClick = { selectedReference = TransitReference.MOON },
                    label = { Text(stringResource(StringKeyDosha.UPACHAYA_FROM_MOON), style = JyotishTypeScale.DataValue) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppTheme.PlanetMoon.copy(alpha = 0.2f),
                        selectedLabelColor = AppTheme.PlanetMoon
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                com.jyotish.sakha.ui.components.common.JyotishChoicePill(
                    selected = selectedReference == TransitReference.LAGNA,
                    onClick = { selectedReference = TransitReference.LAGNA },
                    label = { Text(stringResource(StringKeyDosha.UPACHAYA_FROM_LAGNA), style = JyotishTypeScale.DataValue) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppTheme.AccentPrimary.copy(alpha = 0.2f),
                        selectedLabelColor = AppTheme.AccentPrimary
                    )
                )
            }
        }

        val transits = if (selectedReference == TransitReference.MOON)
            analysis.transitsFromMoon
        else
            analysis.transitsFromLagna

        items(transits.sortedByDescending { it.significance }) { transit ->
            TransitDetailCard(transit, language)
        }
    }
}

@Composable
private fun TransitDetailCard(transit: UpachayaTransit, language: Language) {
    var expanded by remember { mutableStateOf(false) }

    val cardColor = if (transit.isInUpachaya)
        AppTheme.SuccessColor.copy(alpha = 0.05f)
    else
        AppTheme.CardBackground

    KitCard(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
        background = cardColor,
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AppTheme.getPlanetColor(transit.planet).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            transit.planet.displayName.take(2),
                            style = JyotishTypeScale.StatusLabel,
                            color = AppTheme.getPlanetColor(transit.planet)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            transit.planet.getLocalizedName(language),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${transit.transitSign.getLocalizedName(language)} ${String.format("%.1f", transit.transitDegree)}\u00B0",
                            style = JyotishTypeScale.Meta,
                            color = AppTheme.TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${getHouseName(transit.houseFromReference, language)} ${stringResource(StringKeyDosha.HOUSE_LABEL)}",
                        style = JyotishTypeScale.Meta,
                        color = if (transit.isInUpachaya) AppTheme.SuccessColor else AppTheme.TextSecondary
                    )
                    if (transit.isInUpachaya) {
                        Text(
                            stringResource(StringKeyDosha.UPACHAYA_SCREEN_TITLE).uppercase(),
                            style = JyotishTypeScale.MonoStandfirst.caps(),
                            color = AppTheme.SuccessColor
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded && transit.isInUpachaya) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Duration
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = AppTheme.TextMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            transit.approximateDuration,
                            style = JyotishTypeScale.BodyCompact,
                            color = AppTheme.TextMuted
                        )
                    }

                    // Effects
                    if (transit.effects.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            stringResource(StringKeyDosha.EFFECTS_LABEL),
                            style = JyotishTypeScale.StatusLabel,
                            color = AppTheme.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        transit.effects.forEach { effect ->
                            Row(
                                modifier = Modifier.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text("\u2022", color = AppTheme.TextMuted, style = JyotishTypeScale.Meta)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    effect,
                                    style = JyotishTypeScale.BodyCompact,
                                    color = AppTheme.TextSecondary
                                )
                            }
                        }
                    }

                    // Recommendations
                    if (transit.recommendations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            stringResource(StringKeyDosha.SCREEN_RECOMMENDATIONS),
                            style = JyotishTypeScale.StatusLabel,
                            color = AppTheme.SuccessColor
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        transit.recommendations.forEach { rec ->
                            Row(
                                modifier = Modifier.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = AppTheme.SuccessColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    rec,
                                    style = JyotishTypeScale.BodyCompact,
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

// ============================================
// UPCOMING TRANSITS TAB
// ============================================
@Composable
private fun UpcomingTransitsTab(upcomingTransits: List<UpcomingUpachayaTransit>, language: Language) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                stringResource(StringKeyDosha.UPACHAYA_UPCOMING_TRANSITS),
                style = JyotishTypeScale.SectionTitle,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                stringResource(StringKeyDosha.UPACHAYA_TRANSIT_SUBTITLE),
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Group by house
        val groupedByHouse = upcomingTransits.groupBy { it.targetHouse }

        groupedByHouse.forEach { (house, transits) ->
            item {
                Text(
                    "${getHouseName(house, language)} ${stringResource(StringKeyDosha.UPACHAYA_TRANSITS_LABEL)}",
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            items(transits) { transit ->
                UpcomingTransitCard(transit, language)
            }
        }
    }
}

@Composable
private fun UpcomingTransitCard(transit: UpcomingUpachayaTransit, language: Language) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppTheme.getPlanetColor(transit.planet).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    transit.planet.displayName.take(2),
                    style = JyotishTypeScale.StatusLabel,
                    color = AppTheme.getPlanetColor(transit.planet)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${transit.planet.getLocalizedName(language)} \u2192 ${transit.targetSign.getLocalizedName(language)}",
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
                Text(
                    transit.significance,
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = AppTheme.AccentPrimary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius)
                ) {
                    Text(
                        transit.expectedDate.toString(),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.AccentPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

// Helper to get house name (1st House, 2nd House etc.)
@Composable
private fun getHouseName(house: Int, language: Language): String {
    return stringResource(StringKeyDosha.HOUSE_LABEL, house)
}