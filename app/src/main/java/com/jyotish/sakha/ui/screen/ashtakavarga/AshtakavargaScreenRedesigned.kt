package com.jyotish.sakha.ui.screen.ashtakavarga

import com.jyotish.sakha.ui.components.common.vedicCornerMarkers

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.ripple
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.screen.chartdetail.ChartDetailColors
import com.jyotish.sakha.ui.theme.AppTheme

/**
 * Redesigned Ashtakavarga Screen
 *
 * A modern, clean UI for displaying Ashtakavarga analysis with:
 * - Summary overview with total bindus
 * - Tab navigation (Overview, Sarvashtakavarga, By Planet, By House)
 * - Visual grid displays
 * - Detailed planet-wise and house-wise analysis
 * - Strength interpretations
 * - Smooth animations throughout
 */

enum class AshtakavargaViewType(val titleKey: StringKey) {
    OVERVIEW(StringKey.TAB_OVERVIEW),
    SARVASHTAKAVARGA(StringKey.TAB_SARVASHTAKAVARGA),
    BY_PLANET(StringKey.TAB_BY_PLANET),
    BY_HOUSE(StringKey.TAB_BY_HOUSE)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AshtakavargaScreenRedesigned(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val language = LocalLanguage.current
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var expandedPlanets by rememberSaveable { mutableStateOf(setOf<String>()) }
    var showInfoDialog by remember { mutableStateOf(false) }

    // Calculate Ashtakavarga
    val ashtakavarga = remember(chart) {
        chart?.let {
            try {
                AshtakavargaCalculator.calculateAshtakavarga(it)
            } catch (e: Exception) {
                null
            }
        }
    }

    // Read colors outside remember
    val accentPrimary = AppTheme.AccentPrimary
    val successColor = AppTheme.SuccessColor
    val accentGold = AppTheme.AccentGold
    val accentTeal = AppTheme.AccentTeal

    // Get tab titles outside remember to avoid Composable calls inside remember
    val overviewTitle = stringResource(AshtakavargaViewType.OVERVIEW.titleKey, language)
    val sarvaTitle = stringResource(AshtakavargaViewType.SARVASHTAKAVARGA.titleKey, language)
    val byPlanetTitle = stringResource(AshtakavargaViewType.BY_PLANET.titleKey, language)
    val byHouseTitle = stringResource(AshtakavargaViewType.BY_HOUSE.titleKey, language)

    val tabs = remember(accentPrimary, successColor, accentGold, accentTeal, overviewTitle, sarvaTitle, byPlanetTitle, byHouseTitle) {
        listOf(
            TabItem(title = overviewTitle, accentColor = accentPrimary),
            TabItem(title = sarvaTitle, accentColor = successColor),
            TabItem(title = byPlanetTitle, accentColor = accentGold),
            TabItem(title = byHouseTitle, accentColor = accentTeal)
        )
    }

    if (showInfoDialog) {
        AshtakavargaInfoDialog(onDismiss = { showInfoDialog = false })
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            AshtakavargaTopBar(
                chartName = chart?.birthData?.name ?: "",
                onBack = onBack,
                onInfoClick = { showInfoDialog = true }
            )
        }
    ) { paddingValues ->
        if (chart == null || ashtakavarga == null) {
            EmptyAshtakavargaContent(modifier = Modifier.padding(paddingValues))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(AppTheme.ScreenBackground)
            ) {
                // Tab row
                ModernPillTabRow(
                    tabs = tabs,
                    selectedIndex = selectedTabIndex,
                    onTabSelected = { selectedTabIndex = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )

                // Content
                AnimatedContent(
                    targetState = selectedTabIndex,
                    transitionSpec = {
                        fadeIn(tween(300)) togetherWith fadeOut(tween(200))
                    },
                    label = "AshtakavargaTabContent"
                ) { tabIndex ->
                    when (AshtakavargaViewType.entries[tabIndex]) {
                        AshtakavargaViewType.OVERVIEW -> {
                            AshtakavargaOverviewContent(
                                ashtakavarga = ashtakavarga,
                                chart = chart
                            )
                        }
                        AshtakavargaViewType.SARVASHTAKAVARGA -> {
                            SarvashtakavargaContent(ashtakavarga = ashtakavarga, language = language)
                        }
                        AshtakavargaViewType.BY_PLANET -> {
                            AshtakavargaByPlanetContent(
                                ashtakavarga = ashtakavarga,
                                expandedPlanets = expandedPlanets,
                                onTogglePlanet = { planet ->
                                    expandedPlanets = if (planet in expandedPlanets) {
                                        expandedPlanets - planet
                                    } else {
                                        expandedPlanets + planet
                                    }
                                }
                            )
                        }
                        AshtakavargaViewType.BY_HOUSE -> {
                            AshtakavargaByHouseContent(ashtakavarga = ashtakavarga)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AshtakavargaTopBar(
    chartName: String,
    onBack: () -> Unit,
    onInfoClick: () -> Unit
) {
    NeoVedicPageHeader(
        title = stringResource(StringKey.FEATURE_ASHTAKAVARGA),
        subtitle = stringResource(StringKeyDosha.ASHTAKAVARGA_DESC_FMT, chartName),
        onBack = onBack,
        actions = {
            IconButton(onClick = onInfoClick) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(StringKeyDosha.ASHTAKAVARGA_INFO_A11Y),
                    tint = AppTheme.TextPrimary
                )
            }
        }
    )
}

@Composable
private fun AshtakavargaOverviewContent(
    ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis,
    chart: VedicChart
) {
    val language = LocalLanguage.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary card
        item(key = "summary") {
            AshtakavargaSummaryCard(ashtakavarga = ashtakavarga)
        }

        // House strength distribution
        item(key = "house_distribution") {
            HouseStrengthDistribution(ashtakavarga = ashtakavarga)
        }

        // Key insights
        item(key = "insights") {
            AshtakavargaInsightsCard(ashtakavarga = ashtakavarga, chart = chart)
        }

        // Quick planet view
        item(key = "planet_quick") {
            PlanetQuickView(ashtakavarga = ashtakavarga)
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

@Composable
private fun AshtakavargaSummaryCard(
    ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis
) {
    val language = LocalLanguage.current
    val totalBindus = ashtakavarga.sarvashtakavarga.totalBindus
    val averageBindus = totalBindus / 12.0
    val strengthPercent = (totalBindus / 337.0 * 100).coerceIn(0.0, 100.0)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .vedicCornerMarkers(color = AppTheme.AccentGold),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        color = AppTheme.CardBackground
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    AppTheme.SuccessColor.copy(alpha = 0.2f),
                                    AppTheme.SuccessColor.copy(alpha = 0.1f)
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.BarChart,
                        contentDescription = null,
                        tint = AppTheme.SuccessColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = stringResource(StringKeyDosha.ASHTAKAVARGA_SUMMARY_TITLE),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.TextPrimary,
                        letterSpacing = (-0.3).sp
                    )
                    val language = LocalLanguage.current
                    Text(
                        text = stringResource(StringKeyDosha.ASHTAKAVARGA_DISTRIBUTION_DESC),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextMuted,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AshtakavargaStatItem(
                    value = totalBindus.toString(),
                    label = stringResource(StringKeyDosha.ASHTAKAVARGA_TOTAL_BINDUS),
                    color = AppTheme.SuccessColor,
                    modifier = Modifier.weight(1f)
                )
                AshtakavargaStatItem(
                    value = String.format("%.1f", averageBindus),
                    label = stringResource(StringKeyDosha.ASHTAKAVARGA_AVG_PER_HOUSE),
                    color = AppTheme.AccentPrimary,
                    modifier = Modifier.weight(1f)
                )
                AshtakavargaStatItem(
                    value = "${strengthPercent.toInt()}%",
                    label = stringResource(StringKeyDosha.ASHTAKAVARGA_STRENGTH),
                    color = getBinduStrengthColor(strengthPercent),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Overall strength bar
            Surface(
                modifier = Modifier.fillMaxWidth().vedicCornerMarkers(color = AppTheme.AccentGold),
                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
                color = AppTheme.CardBackgroundElevated
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(StringKeyDosha.ASHTAKAVARGA_CHART_STRENGTH),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.Medium,
                            color = AppTheme.TextMuted
                        )
                        Text(
                            text = getStrengthLabel(strengthPercent, language),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.SemiBold,
                            color = getBinduStrengthColor(strengthPercent)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (strengthPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)),
                        color = getBinduStrengthColor(strengthPercent),
                        trackColor = AppTheme.DividerColor
                    )
                }
            }
        }
    }
}

@Composable
private fun AshtakavargaStatItem(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.ThinBorderWidth, color.copy(alpha = 0.3f)),
        color = color.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S19,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S11,
                fontWeight = FontWeight.Medium,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun HouseStrengthDistribution(
    ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis
) {
    Surface(
        modifier = Modifier.fillMaxWidth().vedicCornerMarkers(color = AppTheme.AccentGold),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        color = AppTheme.CardBackground
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(
                    Icons.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = AppTheme.AccentTeal,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(StringKeyDosha.ASHTAKAVARGA_DISTRIBUTION_TITLE),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            // Horizontal scrollable bar chart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ZodiacSign.entries.forEachIndexed { index, sign ->
                    val house = index + 1
                    val bindus = ashtakavarga.sarvashtakavarga.getBindusForSign(sign)
                    val maxBindus = 56 // Maximum possible per house
                    val heightPercent = (bindus.toFloat() / maxBindus).coerceIn(0f, 1f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(45.dp)
                    ) {
                        // Bindu count
                        Text(
                            text = bindus.toString(),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.Bold,
                            color = getBinduColor(bindus)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // Bar
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(80.dp)
                                .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius))
                                .background(AppTheme.DividerColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((80 * heightPercent).dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                getBinduColor(bindus),
                                                getBinduColor(bindus).copy(alpha = 0.7f)
                                            )
                                        ),
                                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        // Sign
                        Text(
                            text = sign.symbol,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                            fontWeight = FontWeight.Medium,
                            color = AppTheme.TextPrimary
                        )
                        Text(
                            text = "${house}H",
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                            color = AppTheme.TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendItem(color = AppTheme.SuccessColor, label = stringResource(StringKeyDosha.ASHTAKAVARGA_LEGEND_STRONG))
                LegendItem(color = AppTheme.AccentGold, label = stringResource(StringKeyDosha.ASHTAKAVARGA_LEGEND_GOOD))
                LegendItem(color = AppTheme.WarningColor, label = stringResource(StringKeyDosha.ASHTAKAVARGA_LEGEND_WEAK))
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
            color = AppTheme.TextMuted
        )
    }
}

@Composable
private fun AshtakavargaInsightsCard(
    ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis,
    chart: VedicChart
) {
    val strongHouses = ashtakavarga.sarvashtakavarga.binduMatrix.entries
        .sortedByDescending { it.value }
        .take(3)
        .map { it.key to it.value }

    val weakHouses = ashtakavarga.sarvashtakavarga.binduMatrix.entries
        .sortedBy { it.value }
        .take(3)
        .map { it.key to it.value }

    Surface(
        modifier = Modifier.fillMaxWidth().vedicCornerMarkers(color = AppTheme.AccentGold),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        color = AppTheme.CardBackground
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(StringKeyDosha.ASHTAKAVARGA_KEY_INSIGHTS),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            // Strongest houses
            Text(
                text = stringResource(StringKeyDosha.ASHTAKAVARGA_STRONGEST),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S11,
                fontWeight = FontWeight.Medium,
                color = AppTheme.SuccessColor,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for ((sign, bindus) in strongHouses) {
                    val house = ZodiacSign.entries.indexOf(sign) + 1
                    InsightHouseChip(
                        house = house,
                        sign = sign,
                        bindus = bindus,
                        isStrong = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Weakest houses
            Text(
                text = stringResource(StringKeyDosha.ASHTAKAVARGA_WEAKEST),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S11,
                fontWeight = FontWeight.Medium,
                color = AppTheme.WarningColor,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for ((sign, bindus) in weakHouses) {
                    val house = ZodiacSign.entries.indexOf(sign) + 1
                    InsightHouseChip(
                        house = house,
                        sign = sign,
                        bindus = bindus,
                        isStrong = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightHouseChip(
    house: Int,
    sign: ZodiacSign,
    bindus: Int,
    isStrong: Boolean,
    modifier: Modifier = Modifier
) {
    val color = if (isStrong) AppTheme.SuccessColor else AppTheme.WarningColor

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.ThinBorderWidth, color.copy(alpha = 0.3f)),
        color = color.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = sign.symbol,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = "${house}H",
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S11,
                fontWeight = FontWeight.Medium,
                color = AppTheme.TextPrimary
            )
            Text(
                text = "$bindus " + stringResource(StringKeyDosha.ASHTAKAVARGA_BINDUS_SUFFIX),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun PlanetQuickView(
    ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis
) {
    val language = LocalLanguage.current

    Surface(
        modifier = Modifier.fillMaxWidth().vedicCornerMarkers(color = AppTheme.AccentGold),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        color = AppTheme.CardBackground
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(StringKeyDosha.ASHTAKAVARGA_PLANET_TOTALS),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            val planets = listOf(
                Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
                Planet.JUPITER, Planet.VENUS, Planet.SATURN
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                planets.forEach { planet ->
                    val bhinnashtakavarga = ashtakavarga.bhinnashtakavarga[planet]
                    val totalBindus = bhinnashtakavarga?.totalBindus ?: 0
                    val planetColor = ChartDetailColors.getPlanetColor(planet)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(planetColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = planet.localizedAbbr(),
                                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = totalBindus.toString(),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                            fontWeight = FontWeight.Bold,
                            color = planetColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SarvashtakavargaContent(
    ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis,
    language: Language
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "sarva_header") {
            Text(
                text = stringResource(StringKeyDosha.ASHTAKAVARGA_SARVA_DESC),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                color = AppTheme.TextMuted,
                lineHeight = 19.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Grid of all houses
        items(ZodiacSign.entries.chunked(3)) { rowSigns ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowSigns.forEach { sign ->
                    val house = ZodiacSign.entries.indexOf(sign) + 1
                    val bindus = ashtakavarga.sarvashtakavarga.getBindusForSign(sign)
                    SarvashtakavargaHouseCard(
                        house = house,
                        sign = sign,
                        bindus = bindus,
                        language = language,
                        modifier = Modifier.weight(1f)
                    )
                }
                // Fill remaining space if less than 3
                repeat(3 - rowSigns.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

@Composable
private fun SarvashtakavargaHouseCard(
    house: Int,
    sign: ZodiacSign,
    bindus: Int,
    language: Language,
    modifier: Modifier = Modifier
) {
    val color = getBinduColor(bindus)
    val strengthPercent = (bindus.toFloat() / 56f).coerceIn(0f, 1f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        color = AppTheme.CardBackground
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // House and sign
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${house}H",
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextSecondary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = sign.symbol,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bindu count
            Text(
                text = bindus.toString(),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S24,
                fontWeight = FontWeight.Bold,
                color = color
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = { strengthPercent },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)),
                color = color,
                trackColor = AppTheme.DividerColor
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = getBinduLabel(bindus, language),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AshtakavargaByPlanetContent(
    ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis,
    expandedPlanets: Set<String>,
    onTogglePlanet: (String) -> Unit
) {
    val language = LocalLanguage.current

    val planets = listOf(
        Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
        Planet.JUPITER, Planet.VENUS, Planet.SATURN
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(
            items = planets,
            key = { "planet_${it.symbol}" }
        ) { planet ->
            val isExpanded = planet.symbol in expandedPlanets
            val planetAshtakavarga = ashtakavarga.bhinnashtakavarga[planet]?.binduMatrix ?: emptyMap()

            PlanetAshtakavargaCard(
                planet = planet,
                ashtakavarga = planetAshtakavarga,
                isExpanded = isExpanded,
                onToggleExpand = { onTogglePlanet(planet.symbol) }
            )
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

@Composable
private fun PlanetAshtakavargaCard(
    planet: Planet,
    ashtakavarga: Map<ZodiacSign, Int>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(250),
        label = "planetRotation"
    )

    val language = LocalLanguage.current
    val planetColor = ChartDetailColors.getPlanetColor(planet)
    val totalBindus = ashtakavarga.values.sum()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .vedicCornerMarkers(color = planetColor)
            .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = planetColor.copy(alpha = 0.3f))
            ) { onToggleExpand() },
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        color = AppTheme.CardBackground
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(animationSpec = tween(250))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(planetColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = planet.localizedAbbr(),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = planet.getLocalizedName(language),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.TextPrimary
                        )
                        Text(
                            text = StringResources.get(StringKeyDosha.ASHTAKAVARGA_TOTAL_BINDUS, language) + ": $totalBindus " + stringResource(StringKeyDosha.ASHTAKAVARGA_BINDUS_SUFFIX),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            color = planetColor
                        )
                    }
                }

                // Strength indicator
                Surface(
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                    border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.ThinBorderWidth, getBinduColor(totalBindus / 12).copy(alpha = 0.3f)),
                    color = getBinduColor(totalBindus / 12).copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "${(totalBindus.toFloat() / 48 * 100).toInt()}%",
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        fontWeight = FontWeight.Bold,
                        color = getBinduColor(totalBindus / 12),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) stringResource(StringKey.ACC_COLLAPSE) else stringResource(StringKey.ACC_EXPAND),
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(250)) + fadeIn(tween(250)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
            ) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    HorizontalDivider(color = AppTheme.DividerColor, modifier = Modifier.padding(bottom = 14.dp))

                    // Grid of bindus
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ZodiacSign.entries.forEach { sign ->
                            val bindus = ashtakavarga[sign] ?: 0
                            val house = ZodiacSign.entries.indexOf(sign) + 1

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = sign.symbol,
                                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                                    color = AppTheme.TextMuted
                                )
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            getBinduColor(bindus).copy(alpha = 0.15f),
                                            RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = bindus.toString(),
                                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                                        fontWeight = FontWeight.Bold,
                                        color = getBinduColor(bindus)
                                    )
                                }
                                Text(
                                    text = "${house}H",
                                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S9,
                                    color = AppTheme.TextMuted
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
private fun AshtakavargaByHouseContent(
    ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(12) { index ->
            val house = index + 1
            val sign = ZodiacSign.entries[index]
            val totalBindus = ashtakavarga.sarvashtakavarga.getBindusForSign(sign)

            // Get individual planet contributions
            val planetContributions = listOf(
                Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
                Planet.JUPITER, Planet.VENUS, Planet.SATURN
            ).associateWith { planet ->
                ashtakavarga.bhinnashtakavarga[planet]?.getBindusForSign(sign) ?: 0
            }

            HouseDetailCard(
                house = house,
                sign = sign,
                totalBindus = totalBindus,
                planetContributions = planetContributions
            )
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

@Composable
private fun HouseDetailCard(
    house: Int,
    sign: ZodiacSign,
    totalBindus: Int,
    planetContributions: Map<Planet, Int>
) {
    val language = LocalLanguage.current

    Surface(
        modifier = Modifier.fillMaxWidth().vedicCornerMarkers(color = AppTheme.AccentGold),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor),
        color = AppTheme.CardBackground
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
                        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.ThinBorderWidth, getBinduColor(totalBindus).copy(alpha = 0.3f)),
                        color = getBinduColor(totalBindus).copy(alpha = 0.15f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${house}H",
                                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                                fontWeight = FontWeight.Bold,
                                color = getBinduColor(totalBindus)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = sign.symbol,
                                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                                fontWeight = FontWeight.Bold,
                                color = getBinduColor(totalBindus)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = sign.displayName,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                            fontWeight = FontWeight.Medium,
                            color = AppTheme.TextPrimary
                        )
                        Text(
                            text = getHouseSignification(house, language),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S11,
                            color = AppTheme.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = totalBindus.toString(),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S19,
                        fontWeight = FontWeight.Bold,
                        color = getBinduColor(totalBindus)
                    )
                    Text(
                        text = stringResource(StringKeyDosha.ASHTAKAVARGA_BINDUS_SUFFIX),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Planet contributions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                planetContributions.forEach { (planet, bindus) ->
                    val planetColor = ChartDetailColors.getPlanetColor(planet)

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(planetColor.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = planet.localizedAbbr(),
                                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                                fontWeight = FontWeight.Bold,
                                color = planetColor
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = bindus.toString(),
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S11,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAshtakavargaContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.BarChart,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(StringKeyDosha.UI_NO_ASHTAKAVARGA_DATA),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(StringKeyDosha.UI_SELECT_CHART),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AshtakavargaInfoDialog(onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(StringKeyDosha.ASHTAKAVARGA_ABOUT_TITLE),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(StringKeyDosha.ASHTAKAVARGA_ABOUT_DESC),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                    color = AppTheme.TextSecondary,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(StringKeyDosha.ASHTAKAVARGA_INTERPRETATION),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(StringKeyDosha.ASHTAKAVARGA_GUIDE_TEXT),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted,
                    lineHeight = 18.sp
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(stringResource(StringKeyDosha.BTN_GOT_IT), color = AppTheme.AccentPrimary)
            }
        },
        containerColor = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
    )
}

@Composable
private fun getBinduColor(bindus: Int): Color {
    return when {
        bindus >= 30 -> AppTheme.SuccessColor
        bindus >= 25 -> AppTheme.AccentGold
        bindus >= 20 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }
}

@Composable
private fun getBinduStrengthColor(percent: Double): Color {
    return when {
        percent >= 75 -> AppTheme.SuccessColor
        percent >= 55 -> AppTheme.AccentTeal
        percent >= 40 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }
}

@Composable
private fun getBinduLabel(bindus: Int, language: Language): String {
    val key = when {
        bindus >= 30 -> StringKeyAnalysis.STRENGTH_STRONG
        bindus >= 25 -> StringKeyAnalysis.STRENGTH_GOOD
        bindus >= 20 -> StringKeyAnalysis.STRENGTH_AVERAGE
        else -> StringKeyAnalysis.STRENGTH_WEAK
    }
    return stringResource(key, language)
}

@Composable
private fun getStrengthLabel(percent: Double, language: Language): String {
    val key = when {
        percent >= 75 -> StringKeyAnalysis.STRENGTH_EXCELLENT
        percent >= 55 -> StringKeyAnalysis.STRENGTH_GOOD
        percent >= 40 -> StringKeyAnalysis.STRENGTH_AVERAGE
        else -> StringKeyAnalysis.STRENGTH_BELOW_AVERAGE
    }
    return stringResource(key, language)
}

private fun getHouseSignification(house: Int, language: Language): String {
    val key = when (house) {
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
    return key?.let { StringResources.get(it, language) } ?: ""
}






