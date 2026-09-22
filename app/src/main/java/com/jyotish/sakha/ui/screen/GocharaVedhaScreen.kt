package com.jyotish.sakha.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.GocharaVedhaCalculator
import com.jyotish.sakha.ui.screen.chartdetail.ChartDetailColors
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun gocharaLocale(language: Language): Locale =
    if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH

private fun gocharaFullDateFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM d, yyyy", gocharaLocale(language))

/**
 * Gochara Vedha Screen - Displays transit obstruction analysis
 *
 * Shows detailed analysis of Vedha (obstruction) effects on planetary transits,
 * helping users understand when beneficial transits are blocked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GocharaVedhaScreen(
    chart: VedicChart?,
    vedhaCalculator: GocharaVedhaCalculator,
    onBack: () -> Unit
) {
    val language = LocalLanguage.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isCalculating by remember { mutableStateOf(true) }
    var vedhaAnalysis by remember { mutableStateOf<GocharaVedhaCalculator.CompleteVedhaAnalysis?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        stringResource(StringKeyDosha.UI_OVERVIEW),
        stringResource(StringKeyDosha.UI_TRANSITS),
        stringResource(StringKeyDosha.GOCHARA_VEDHAS),
        stringResource(StringKeyDosha.GOCHARA_FORECAST)
    )

    // Calculate Vedha analysis
    LaunchedEffect(chart) {
        if (chart == null) {
            isCalculating = false
            return@LaunchedEffect
        }
        isCalculating = true
        try {
            vedhaAnalysis = withContext(Dispatchers.Default) {
                vedhaCalculator.calculateCurrentVedha(chart, null)
            }
        } catch (e: Exception) {
            // Handle calculation error
        }
        isCalculating = false
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.GOCHARA_SCREEN_TITLE),
                subtitle = stringResource(StringKeyDosha.GOCHARA_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyUICommon.INFO),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        when {
            isCalculating -> {
                LoadingContentVedha(modifier = Modifier.padding(paddingValues))
            }
            chart == null || vedhaAnalysis == null -> {
                NeoVedicEmptyState(
                    title = stringResource(StringKeyDosha.UI_NO_CHART_DATA),
                    subtitle = stringResource(StringKeyDosha.GOCHARA_NO_CHART_DESC),
                    icon = Icons.Outlined.Public,
                    modifier = Modifier.padding(paddingValues)
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(AppTheme.ScreenBackground),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    // Tab selector
                    item {
                        VedhaTabSelector(
                            tabs = tabs,
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it }
                        )
                    }

                    // Content based on selected tab
                    when (selectedTab) {
                        0 -> item { VedhaOverviewSection(vedhaAnalysis!!) }
                        1 -> item { TransitsSection(vedhaAnalysis!!) }
                        2 -> item { ActiveVedhasSection(vedhaAnalysis!!) }
                        3 -> item { ForecastSection(vedhaAnalysis!!) }
                    }
                }
            }
        }
    }

    // Info Dialog
    if (showInfoDialog) {
        VedhaInfoDialog(
            onDismiss = { showInfoDialog = false }
        )
    }
}

@Composable
private fun VedhaTabSelector(
    tabs: List<String>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    ModernPillTabRow(
        tabs = tabs.mapIndexed { index, title ->
            TabItem(
                title = title,
                accentColor = if (selectedTab == index) AppTheme.AccentPrimary else Color.Unspecified
            )
        },
        selectedIndex = selectedTab,
        onTabSelected = onTabSelected,
        modifier = Modifier.padding(
            horizontal = NeoVedicTokens.ScreenPadding,
            vertical = NeoVedicTokens.SpaceXS
        )
    )
}

@Composable
private fun VedhaOverviewSection(analysis: GocharaVedhaCalculator.CompleteVedhaAnalysis) {
    val language = LocalLanguage.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Transit Score Card
        TransitScoreCard(
            score = analysis.overallTransitScore,
            favorable = analysis.favorableAspects,
            obstructed = analysis.obstructedAspects
        )

        // Moon Sign Card
        MoonSignCard(moonSign = analysis.natalMoonSign.getLocalizedName(language))

        // Quick Stats
        VedhaQuickStatsRow(analysis)

        // Key Insights
        if (analysis.keyInsights.isNotEmpty()) {
            KeyInsightsCard(insights = analysis.keyInsights)
        }

        // Recommendations
        if (analysis.recommendations.isNotEmpty()) {
            RecommendationsCard(recommendations = analysis.recommendations)
        }
    }
}

@Composable
private fun TransitScoreCard(
    score: Int,
    favorable: Int,
    obstructed: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(StringKeyDosha.GOCHARA_SCORE),
                fontFamily = CinzelDecorativeFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                color = AppTheme.TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Circular progress indicator
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                val progress by animateFloatAsState(
                    targetValue = score / 100f,
                    animationSpec = tween(1000),
                    label = "transitProgress"
                )
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    color = getTransitScoreColor(score),
                    trackColor = AppTheme.DividerColor,
                    strokeWidth = 10.dp,
                    strokeCap = StrokeCap.Round
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$score%",
                        fontFamily = SpaceGroteskFamily,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = getTransitScoreColor(score)
                    )
                    Text(
                        text = getTransitScoreLabel(score),
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Favorable vs Obstructed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AppTheme.SuccessColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$favorable",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                            color = AppTheme.SuccessColor
                        )
                    }
                    Text(
                        text = stringResource(StringKeyDosha.GOCHARA_FAVORABLE),
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextMuted
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            tint = AppTheme.ErrorColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$obstructed",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                            color = AppTheme.ErrorColor
                        )
                    }
                    Text(
                        text = stringResource(StringKeyDosha.GOCHARA_OBSTRUCTED),
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun MoonSignCard(moonSign: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppTheme.PlanetMoon.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\u263D",
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
                    color = AppTheme.PlanetMoon
                )
            }
            Column {
                Text(
                    text = stringResource(StringKeyDosha.GOCHARA_MOON_SIGN),
                    fontFamily = PoppinsFontFamily,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = moonSign,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    color = AppTheme.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun VedhaQuickStatsRow(analysis: GocharaVedhaCalculator.CompleteVedhaAnalysis) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VedhaStatCard(
            title = stringResource(StringKeyDosha.SANDHI_ACTIVE),
            value = "${analysis.activeVedhas.size}",
            subtitle = stringResource(StringKeyDosha.GOCHARA_VEDHAS),
            color = if (analysis.activeVedhas.isNotEmpty()) AppTheme.WarningColor else AppTheme.SuccessColor,
            modifier = Modifier.weight(1f)
        )
        VedhaStatCard(
            title = stringResource(StringKeyDosha.UI_TRANSITS),
            value = "${analysis.planetTransits.size}",
            subtitle = stringResource(StringKeyDosha.GOCHARA_TRANSITS_TRACKED),
            color = AppTheme.AccentPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun VedhaStatCard(
    title: String,
    value: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                color = AppTheme.TextMuted
            )
            Text(
                text = value,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
                color = color
            )
            Text(
                text = subtitle,
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun KeyInsightsCard(insights: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.TipsAndUpdates,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyDosha.UI_KEY_INSIGHTS),
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    color = AppTheme.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            insights.forEach { insight ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "\u2022",
                        color = AppTheme.AccentGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = insight,
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        color = AppTheme.TextSecondary,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendationsCard(recommendations: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.AccentPrimary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.ThinBorderWidth, AppTheme.AccentPrimary.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyDosha.UI_RECOMMENDATIONS),
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    color = AppTheme.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            recommendations.take(5).forEach { recommendation ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "\u2192",
                        color = AppTheme.AccentPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = recommendation,
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        color = AppTheme.TextSecondary,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransitsSection(analysis: GocharaVedhaCalculator.CompleteVedhaAnalysis) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(StringKeyDosha.GOCHARA_CURRENT_TRANSITS),
            fontFamily = CinzelDecorativeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
            color = AppTheme.TextPrimary,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        analysis.planetTransits.forEach { transit ->
            TransitCard(transit = transit)
        }
    }
}

@Composable
private fun TransitCard(transit: GocharaVedhaCalculator.PlanetTransitVedha) {
    val language = LocalLanguage.current
    var expanded by remember { mutableStateOf(false) }
    val planetColor = ChartDetailColors.getPlanetColor(transit.planet)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f, fill = false), 
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Planet indicator
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(planetColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = transit.planet.symbol,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                            fontWeight = FontWeight.Bold,
                            color = planetColor
                        )
                    }
                    Column {
                        Text(
                            text = transit.planet.getLocalizedName(language),
                            fontFamily = CinzelDecorativeFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "in ${transit.transitSign.getLocalizedName(language)} (${transit.houseFromMoon}H from Moon)",
                            fontFamily = PoppinsFontFamily,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            color = AppTheme.TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Effectiveness badge
                    Surface(
                        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
                        color = getEffectivenessColor(transit.effectiveStrength).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${transit.effectiveStrength.score * 20}%",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            color = getEffectivenessColor(transit.effectiveStrength),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = AppTheme.TextMuted
                    )
                }
            }

            // Natural effect indicator
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (transit.isNaturallyFavorable) Icons.Default.CheckCircle else Icons.Default.Block,
                    contentDescription = null,
                    tint = if (transit.isNaturallyFavorable) AppTheme.SuccessColor else AppTheme.WarningColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (transit.isNaturallyFavorable) stringResource(StringKeyDosha.GOCHARA_NATURALLY_FAVORABLE) else stringResource(StringKeyDosha.GOCHARA_NATURALLY_UNFAVORABLE),
                    fontFamily = PoppinsFontFamily,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                if (transit.hasVedha) {
                    Text(text = "\u2022", color = AppTheme.TextMuted)
                    Surface(
                        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
                        color = AppTheme.ErrorColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = stringResource(StringKeyDosha.GOCHARA_VEDHA_LABEL),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            color = AppTheme.ErrorColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Expanded content
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Transit effects
                    Text(
                        text = stringResource(StringKeyDosha.GOCHARA_TRANSIT_EFFECTS),
                        fontFamily = CinzelDecorativeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        color = AppTheme.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    transit.significations.forEach { effect ->
                        Text(
                            text = "\u2022 $effect",
                            fontFamily = PoppinsFontFamily,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            color = AppTheme.TextSecondary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    // Vedha details if present
                    if (transit.hasVedha) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
                            color = AppTheme.ErrorColor.copy(alpha = 0.08f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(StringKeyDosha.GOCHARA_VEDHA_OBSTRUCTION),
                                    fontFamily = CinzelDecorativeFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                                    color = AppTheme.ErrorColor
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${stringResource(StringKeyDosha.GOCHARA_FROM)} ${transit.vedhaSourcePlanets.joinToString { it.getLocalizedName(language) }}",
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                                    color = AppTheme.TextSecondary
                                )
                                Text(
                                    text = "${stringResource(StringKeyDosha.GOCHARA_SEVERITY)} ${transit.vedhaSeverity.displayName}",
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                                    color = AppTheme.TextSecondary
                                )
                                Text(
                                    text = "Reduction: ${transit.vedhaSeverity.reductionPercent}%",
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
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
private fun ActiveVedhasSection(analysis: GocharaVedhaCalculator.CompleteVedhaAnalysis) {
    val language = LocalLanguage.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (analysis.activeVedhas.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppTheme.SuccessColor.copy(alpha = 0.1f),
                shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
                border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.ThinBorderWidth, AppTheme.SuccessColor.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = AppTheme.SuccessColor,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(StringKeyDosha.GOCHARA_NO_VEDHAS_TITLE),
                        fontFamily = CinzelDecorativeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                        color = AppTheme.SuccessColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(StringKeyDosha.GOCHARA_NO_VEDHAS_DESC),
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        color = AppTheme.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Text(
                text = stringResource(StringKeyDosha.GOCHARA_ACTIVE_OBSTRUCTIONS),
                fontFamily = CinzelDecorativeFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            analysis.activeVedhas.forEach { vedha ->
                VedhaInteractionCard(vedha = vedha)
            }
        }
    }
}

@Composable
private fun VedhaInteractionCard(vedha: GocharaVedhaCalculator.VedhaInteraction) {
    val language = LocalLanguage.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = getVedhaSeverityColor(vedha.severity).copy(alpha = 0.08f),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.ThinBorderWidth, getVedhaSeverityColor(vedha.severity).copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${vedha.obstructedPlanet.getLocalizedName(language)} obstructed by ${vedha.obstructingPlanet.getLocalizedName(language)}",
                        fontFamily = CinzelDecorativeFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                        color = AppTheme.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Vedha from ${vedha.obstructingHouse}H to ${vedha.obstructedHouse}H",
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
                    color = getVedhaSeverityColor(vedha.severity).copy(alpha = 0.2f)
                ) {
                    Text(
                        text = vedha.severity.displayName,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = getVedhaSeverityColor(vedha.severity),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Effect reduction bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(StringKeyDosha.GOCHARA_EFFECT_REDUCTION),
                    fontFamily = PoppinsFontFamily,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                LinearProgressIndicator(
                    progress = { vedha.severity.reductionPercent / 100f },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)),
                    color = getVedhaSeverityColor(vedha.severity),
                    trackColor = AppTheme.DividerColor
                )
                Text(
                    text = "${vedha.severity.reductionPercent}%",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = getVedhaSeverityColor(vedha.severity)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Description
            Text(
                text = vedha.interpretation,
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun ForecastSection(analysis: GocharaVedhaCalculator.CompleteVedhaAnalysis) {
    val language = LocalLanguage.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Weekly overview would go here
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = AppTheme.CardBackground,
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(StringKeyDosha.GOCHARA_FORECAST_ANALYSIS),
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                    color = AppTheme.TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${stringResource(StringKeyAnalysis.EXPORT_GENERATED)} ${analysis.analysisDate.format(gocharaFullDateFormatter(language))}",
                    fontFamily = PoppinsFontFamily,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Summary stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ForecastStatItem(
                        label = stringResource(StringKeyDosha.GOCHARA_SCORE),
                        value = "${analysis.overallTransitScore}%",
                        color = getTransitScoreColor(analysis.overallTransitScore)
                    )
                    ForecastStatItem(
                        label = stringResource(StringKeyDosha.GOCHARA_VEDHAS),
                        value = "${analysis.activeVedhas.size}",
                        color = if (analysis.activeVedhas.isEmpty()) AppTheme.SuccessColor else AppTheme.WarningColor
                    )
                }
            }
        }

        // Transit summary for each planet
        Text(
            text = stringResource(StringKeyDosha.GOCHARA_PLANET_SUMMARY),
            fontFamily = CinzelDecorativeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
            color = AppTheme.TextPrimary,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        analysis.planetTransits.forEach { transit ->
            PlanetTransitSummaryCard(transit = transit)
        }
    }
}

@Composable
private fun ForecastStatItem(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
            color = color
        )
        Text(
            text = label,
            fontFamily = PoppinsFontFamily,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
            color = AppTheme.TextMuted
        )
    }
}

@Composable
private fun PlanetTransitSummaryCard(transit: GocharaVedhaCalculator.PlanetTransitVedha) {
    val language = LocalLanguage.current
    val planetColor = ChartDetailColors.getPlanetColor(transit.planet)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(planetColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = transit.planet.symbol,
                    fontFamily = CinzelDecorativeFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    color = planetColor
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transit.planet.getLocalizedName(language),
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = "${transit.transitSign.getLocalizedName(language)} \u2022 ${transit.houseFromMoon}H",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${transit.effectiveStrength.score * 20}%",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                    color = getEffectivenessColor(transit.effectiveStrength)
                )
                Text(
                    text = transit.effectiveStrength.name.replace("_", " "),
                    fontFamily = PoppinsFontFamily,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun LoadingContentVedha(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = AppTheme.AccentPrimary)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(StringKeyDosha.GOCHARA_ANALYZING),
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun VedhaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(StringKeyDosha.GOCHARA_ABOUT_TITLE),
                fontFamily = CinzelDecorativeFamily,
                fontWeight = FontWeight.Bold,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Text(
                text = stringResource(StringKeyDosha.GOCHARA_ABOUT_DESC),
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                lineHeight = 22.sp
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(StringKeyDosha.BTN_GOT_IT), color = AppTheme.AccentPrimary, fontFamily = SpaceGroteskFamily)
            }
        },
        containerColor = AppTheme.CardBackground
    )
}

// Helper functions
@Composable
private fun getTransitScoreColor(score: Int): Color {
    return when {
        score >= 80 -> AppTheme.SuccessColor
        score >= 60 -> AppTheme.AccentTeal
        score >= 40 -> AppTheme.AccentGold
        score >= 20 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }
}

@Composable
private fun getTransitScoreLabel(score: Int): String {
    return when {
        score >= 80 -> stringResource(StringKeyAnalysis.TRANSIT_QUALITY_EXCELLENT)
        score >= 60 -> stringResource(StringKeyAnalysis.TRANSIT_QUALITY_GOOD)
        score >= 40 -> stringResource(StringKeyAnalysis.TRANSIT_QUALITY_AVERAGE)
        score >= 20 -> stringResource(StringKeyAnalysis.TRANSIT_QUALITY_CHALLENGING)
        else -> stringResource(StringKeyAnalysis.TRANSIT_QUALITY_DIFFICULT)
    }
}

@Composable
private fun getVedhaSeverityColor(severity: GocharaVedhaCalculator.VedhaSeverity): Color {
    return when (severity) {
        GocharaVedhaCalculator.VedhaSeverity.COMPLETE -> AppTheme.ErrorColor
        GocharaVedhaCalculator.VedhaSeverity.STRONG -> com.jyotish.sakha.ui.theme.WarningDark
        GocharaVedhaCalculator.VedhaSeverity.MODERATE -> AppTheme.WarningColor
        GocharaVedhaCalculator.VedhaSeverity.PARTIAL -> AppTheme.AccentGold
        GocharaVedhaCalculator.VedhaSeverity.NONE -> AppTheme.SuccessColor
    }
}

@Composable
private fun getEffectivenessColor(effectiveness: GocharaVedhaCalculator.TransitEffectiveness): Color {
    return when (effectiveness) {
        GocharaVedhaCalculator.TransitEffectiveness.EXCELLENT -> AppTheme.SuccessColor
        GocharaVedhaCalculator.TransitEffectiveness.GOOD -> AppTheme.AccentTeal
        GocharaVedhaCalculator.TransitEffectiveness.MODERATE -> AppTheme.AccentGold
        GocharaVedhaCalculator.TransitEffectiveness.WEAK -> AppTheme.WarningColor
        GocharaVedhaCalculator.TransitEffectiveness.NULLIFIED -> AppTheme.ErrorColor
        GocharaVedhaCalculator.TransitEffectiveness.UNFAVORABLE -> AppTheme.ErrorColor
    }
}