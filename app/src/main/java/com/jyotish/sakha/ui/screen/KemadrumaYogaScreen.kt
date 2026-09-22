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
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Brightness2
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.KemadrumaYogaCalculator
import com.jyotish.sakha.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.style.TextOverflow
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.PoppinsFontFamily

/**
 * Kemadruma Yoga Screen - Displays Moon's isolation analysis
 *
 * Shows detailed analysis of Kemadruma Yoga (Moon without planetary support),
 * its cancellations (Bhanga), impacts, and remedies.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KemadrumaYogaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val language = LocalLanguage.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isCalculating by remember { mutableStateOf(true) }
    var kemadrumaAnalysis by remember { mutableStateOf<KemadrumaYogaCalculator.KemadrumaAnalysis?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        stringResource(StringKeyDosha.KEMA_TAB_OVERVIEW),
        stringResource(StringKeyDosha.KEMA_MOON),
        stringResource(StringKeyDosha.KEMA_CANCELLATIONS),
        stringResource(StringKeyDosha.KEMA_IMPACTS),
        stringResource(StringKey.FEATURE_REMEDIES)
    )

    // Calculate Kemadruma analysis
    LaunchedEffect(chart) {
        if (chart == null) {
            isCalculating = false
            return@LaunchedEffect
        }
        isCalculating = true
        try {
            kemadrumaAnalysis = withContext(Dispatchers.Default) {
                KemadrumaYogaCalculator.analyzeKemadruma(chart)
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
                title = stringResource(StringKeyDosha.KEMA_SCREEN_TITLE),
                subtitle = stringResource(StringKeyDosha.KEMA_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyAnalysis.UI_DETAILS),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        when {
            isCalculating -> {
                KemadrumaLoadingContent(modifier = Modifier.padding(paddingValues))
            }
            chart == null || kemadrumaAnalysis == null -> {
                KemadrumaEmptyContent(modifier = Modifier.padding(paddingValues))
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
                        KemadrumaTabSelector(
                            tabs = tabs,
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it }
                        )
                    }

                    // Content based on selected tab
                    when (selectedTab) {
                        0 -> item { KemadrumaOverviewSection(kemadrumaAnalysis!!) }
                        1 -> item { MoonAnalysisSection(kemadrumaAnalysis!!) }
                        2 -> item { CancellationsSection(kemadrumaAnalysis!!) }
                        3 -> item { ImpactsSection(kemadrumaAnalysis!!) }
                        4 -> item { RemediesSection(kemadrumaAnalysis!!) }
                    }
                }
            }
        }
    }

    // Info Dialog
    if (showInfoDialog) {
        KemadrumaInfoDialog(onDismiss = { showInfoDialog = false })
    }
}

@Composable
private fun KemadrumaTabSelector(
    tabs: List<String>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tabs.size) { index ->
            com.jyotish.sakha.ui.components.common.NeoVedicChoicePill(
                selected = selectedTab == index,
                onClick = { onTabSelected(index) },
                label = {
                    Text(
                        text = tabs[index],
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                        fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AppTheme.AccentPrimary.copy(alpha = 0.15f),
                    selectedLabelColor = AppTheme.AccentPrimary,
                    containerColor = AppTheme.CardBackground,
                    labelColor = AppTheme.TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    borderColor = AppTheme.BorderColor,
                    selectedBorderColor = AppTheme.AccentPrimary.copy(alpha = 0.3f),
                    enabled = true,
                    selected = selectedTab == index
                )
            )
        }
    }
}

@Composable
private fun KemadrumaOverviewSection(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Status Card
        KemadrumaStatusCard(analysis = analysis)

        // Quick Stats
        KemadrumaQuickStatsRow(analysis)

        // Interpretation
        InterpretationCard(interpretation = analysis.interpretation)

        // Formation details if present
        if (analysis.isKemadrumaFormed) {
            FormationDetailsCard(formation = analysis.formationDetails)
        }
    }
}

@Composable
private fun KemadrumaStatusCard(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    val statusColor = getStatusColor(analysis.effectiveStatus)
    val isPositive = analysis.effectiveStatus == KemadrumaYogaCalculator.KemadrumaStatus.NOT_PRESENT ||
            analysis.effectiveStatus == KemadrumaYogaCalculator.KemadrumaStatus.FULLY_CANCELLED

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = statusColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Status icon
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPositive) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = analysis.effectiveStatus.displayName,
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S21,
                fontWeight = FontWeight.Bold,
                color = statusColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (analysis.isKemadrumaFormed) {
                    stringResource(StringKeyDosha.KEMA_FORMED)
                } else {
                    stringResource(StringKeyDosha.KEMA_NOT_FORMED)
                },
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                textAlign = TextAlign.Center
            )

            if (analysis.isKemadrumaFormed && analysis.cancellations.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                    color = AppTheme.SuccessColor.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = AppTheme.SuccessColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(StringKeyDosha.KEMA_CANCELLATIONS_FOUND, analysis.cancellations.size),
                            fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.SuccessColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KemadrumaQuickStatsRow(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KemadrumaStatCard(
            title = stringResource(StringKeyDosha.KEMA_SEVERITY_LABEL),
            value = "${analysis.effectiveStatus.severity}/5",
            color = getStatusColor(analysis.effectiveStatus),
            modifier = Modifier.weight(1f)
        )
        KemadrumaStatCard(
            title = stringResource(StringKeyDosha.KEMA_CANCELLATION_LABEL),
            value = "${analysis.totalCancellationScore}%",
            color = AppTheme.SuccessColor,
            modifier = Modifier.weight(1f)
        )
        KemadrumaStatCard(
            title = stringResource(StringKeyDosha.KEMA_PERIODS_LABEL),
            value = "${analysis.activationPeriods.size}",
            color = AppTheme.AccentPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun KemadrumaStatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S24,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun InterpretationCard(interpretation: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyDosha.KEMA_INTERPRETATION_LABEL),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = interpretation,
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                lineHeight = 24.sp
            )
        }
    }
}

@Composable
private fun FormationDetailsCard(formation: KemadrumaYogaCalculator.KemadrumaFormation) {
    val formationDescription = buildString {
        append(stringResource(StringKeyDosha.KEMA_FORMATION_MAIN))
        if (formation.hasSecondHouseEmpty) append(" " + stringResource(StringKeyDosha.KEMA_FORMATION_2ND_EMPTY))
        if (formation.hasTwelfthHouseEmpty) append(" " + stringResource(StringKeyDosha.KEMA_FORMATION_12TH_EMPTY))
        if (formation.isMoonUnaspected) append(" " + stringResource(StringKeyDosha.KEMA_FORMATION_UNASPECTED))
    }

    val reasons = buildList {
        if (formation.hasSecondHouseEmpty) add(stringResource(StringKeyDosha.KEMA_REASON_2ND))
        if (formation.hasTwelfthHouseEmpty) add(stringResource(StringKeyDosha.KEMA_REASON_12TH))
        if (formation.isMoonUnaspected) add(stringResource(StringKeyDosha.KEMA_REASON_CONJUNCT))
        if (formation.formationStrength > 70) add(stringResource(StringKeyDosha.KEMA_FORMATION_STRENGTH, formation.formationStrength))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.WarningColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyDosha.KEMA_FORMATION_DETAILS),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = formationDescription,
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                lineHeight = 22.sp
            )

            if (reasons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "\u2022",
                            color = AppTheme.WarningColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = reason,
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

@Composable
private fun MoonAnalysisSection(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    val language = LocalLanguage.current
    val moonAnalysis = analysis.moonPosition

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Moon Position Card
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
            shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(AppTheme.PlanetMoon.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "\u263D",
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S28,
                            color = AppTheme.PlanetMoon
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(StringKeyDosha.KEMA_MOON_POSITION),
                            fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                            fontWeight = FontWeight.Bold,
                            color = AppTheme.TextPrimary
                        )
                        Text(
                            text = "${moonAnalysis.sign.getLocalizedName(language)} in ${stringResource(StringKey.CHART_HOUSE)} ${moonAnalysis.house}",
                            fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                            color = AppTheme.TextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = AppTheme.DividerColor)
                Spacer(modifier = Modifier.height(16.dp))

                // Moon details
                MoonDetailRow(label = stringResource(StringKeyAnalysis.DIALOG_DEGREE), value = String.format("%.2f\u00B0", moonAnalysis.degree))
                MoonDetailRow(label = stringResource(StringKeyDosha.KEMA_NAKSHATRA), value = moonAnalysis.nakshatra)
                MoonDetailRow(label = stringResource(StringKeyDosha.KEMA_PAKSHA), value = stringResource(if (moonAnalysis.paksha == KemadrumaYogaCalculator.LunarPaksha.SHUKLA) StringKeyAnalysis.PAKSHA_SHUKLA else StringKeyAnalysis.PAKSHA_KRISHNA))
                MoonDetailRow(label = stringResource(StringKeyDosha.KEMA_BRIGHTNESS), value = moonAnalysis.brightness.getLocalizedName(language))

                Spacer(modifier = Modifier.height(16.dp))

                // Brightness indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(StringKeyDosha.KEMA_MOON_STRENGTH),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    LinearProgressIndicator(
                        progress = { getMoonBrightnessProgress(moonAnalysis.brightness) },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)),
                        color = getMoonBrightnessColor(moonAnalysis.brightness),
                        trackColor = AppTheme.DividerColor
                    )
                    Text(
                        text = moonAnalysis.brightness.name.replace("_", " ").lowercase()
                            .replaceFirstChar { it.uppercase() },
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                        fontWeight = FontWeight.SemiBold,
                        color = getMoonBrightnessColor(moonAnalysis.brightness)
                    )
                }
            }
        }

        // Surrounding houses analysis
        SurroundingHousesCard(
            moonAnalysis = moonAnalysis,
            formationDetails = analysis.formationDetails
        )
    }
}

@Composable
private fun MoonDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(modifier = Modifier.weight(1f, fill = false), 
            text = label,
            fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
            color = AppTheme.TextMuted
        )
        Text(
            text = value,
            fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
            fontWeight = FontWeight.Medium,
            color = AppTheme.TextPrimary
        )
    }
}

@Composable
private fun SurroundingHousesCard(
    moonAnalysis: KemadrumaYogaCalculator.MoonAnalysis,
    formationDetails: KemadrumaYogaCalculator.KemadrumaFormation
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyDosha.KEMA_SURROUNDING_HOUSES),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            val houseBefore = if (moonAnalysis.house == 1) 12 else moonAnalysis.house - 1
            val houseAfter = if (moonAnalysis.house == 12) 1 else moonAnalysis.house + 1

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HouseStatusBox(
                    house = houseBefore,
                    label = stringResource(StringKeyDosha.KEMA_BEFORE_MOON),
                    hasplanets = formationDetails.planetsInTwelfthFromMoon.isEmpty(),
                    isKendra = false
                )
                HouseStatusBox(
                    house = moonAnalysis.house,
                    label = stringResource(StringKeyDosha.KEMA_MOON_HOUSE),
                    hasplanets = true,
                    isKendra = true
                )
                HouseStatusBox(
                    house = houseAfter,
                    label = stringResource(StringKeyDosha.KEMA_AFTER_MOON),
                    hasplanets = formationDetails.planetsInSecondFromMoon.isEmpty(),
                    isKendra = false
                )
            }

            if (formationDetails.planetsInSecondFromMoon.isEmpty() && formationDetails.planetsInTwelfthFromMoon.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                    color = AppTheme.WarningColor.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = stringResource(StringKeyDosha.KEMA_CONDITION_MET),
                        fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.WarningColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HouseStatusBox(
    house: Int,
    label: String,
    hasplanets: Boolean,
    isKendra: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius))
                .background(
                    if (isKendra) AppTheme.PlanetMoon.copy(alpha = 0.15f)
                    else if (hasplanets) AppTheme.WarningColor.copy(alpha = 0.1f)
                    else AppTheme.SuccessColor.copy(alpha = 0.1f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${house}H",
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.Bold,
                color = if (isKendra) AppTheme.PlanetMoon
                else if (hasplanets) AppTheme.WarningColor
                else AppTheme.SuccessColor
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
            color = AppTheme.TextMuted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CancellationsSection(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (analysis.cancellations.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppTheme.CardBackground,
                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = AppTheme.TextMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (analysis.isKemadrumaFormed) stringResource(StringKeyDosha.KEMA_NO_CANCELLATIONS) else stringResource(StringKeyDosha.KEMA_NA),
                        fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (analysis.isKemadrumaFormed) {
                            stringResource(StringKeyDosha.KEMA_NO_CANCELLATIONS_DESC)
                        } else {
                            "Kemadruma Yoga is not formed, so cancellations are not applicable."
                        },
                        fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        color = AppTheme.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Total cancellation score
            TotalCancellationCard(score = analysis.totalCancellationScore)

            // Individual cancellations
            Text(
                text = stringResource(StringKeyDosha.KEMA_ACTIVE_CANCELLATIONS),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            analysis.cancellations.forEach { bhanga ->
                BhangaCard(bhanga = bhanga)
            }
        }
    }
}

@Composable
private fun TotalCancellationCard(score: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.SuccessColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                val progress by animateFloatAsState(
                    targetValue = score / 100f,
                    animationSpec = tween(1000),
                    label = "cancellationProgress"
                )
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    color = AppTheme.SuccessColor,
                    trackColor = AppTheme.DividerColor,
                    strokeWidth = 8.dp,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "$score%",
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                    fontWeight = FontWeight.Bold,
                    color = AppTheme.SuccessColor
                )
            }

            Column {
                Text(
                    text = stringResource(StringKeyDosha.KEMA_TOTAL_CANCELLATION),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(StringKeyAnalysis.UI_NET_STRENGTH_FMT, score.toString()),
                    fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun BhangaCard(bhanga: KemadrumaYogaCalculator.KemadrumaBhanga) {
    val language = LocalLanguage.current
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AppTheme.SuccessColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = AppTheme.SuccessColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = bhanga.type.name.replace("_", " "),
                            fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        bhanga.planet?.let { planet ->
                            Text(
                                text = "Via ${planet.getLocalizedName(language)}",
                                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                                color = AppTheme.TextMuted
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                        color = AppTheme.SuccessColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "+${bhanga.strength}%",
                            fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.SuccessColor,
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

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = bhanga.description,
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
private fun ImpactsSection(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Emotional Impact
        ImpactCard(
            title = stringResource(StringKeyDosha.KEMADRUMA_EMOTIONAL),
            icon = Icons.Outlined.Psychology,
            impact = analysis.emotionalImpact,
            color = AppTheme.LifeAreaLove
        )

        // Financial Impact
        ImpactCard(
            title = stringResource(StringKeyDosha.KEMADRUMA_FINANCIAL),
            icon = Icons.Outlined.TipsAndUpdates,
            impact = analysis.financialImpact,
            color = AppTheme.LifeAreaFinance
        )

        // Social Impact
        ImpactCard(
            title = stringResource(StringKeyDosha.KEMADRUMA_SOCIAL),
            icon = Icons.Outlined.Brightness2,
            impact = analysis.socialImpact,
            color = AppTheme.AccentTeal
        )

        // Activation Periods
        if (analysis.activationPeriods.isNotEmpty()) {
            ActivationPeriodsCard(periods = analysis.activationPeriods)
        }
    }
}

@Composable
private fun ImpactCard(
    title: String,
    icon: ImageVector,
    impact: Any,
    color: Color
) {
    val level = when (impact) {
        is KemadrumaYogaCalculator.EmotionalImpact -> impact.overallLevel.name
        is KemadrumaYogaCalculator.FinancialImpact -> impact.overallLevel.name
        is KemadrumaYogaCalculator.SocialImpact -> impact.overallLevel.name
        else -> "NONE"
    }

    val recommendations = when (impact) {
        is KemadrumaYogaCalculator.EmotionalImpact -> impact.recommendations
        is KemadrumaYogaCalculator.FinancialImpact -> impact.recommendations
        is KemadrumaYogaCalculator.SocialImpact -> impact.recommendations
        else -> emptyList()
    }

    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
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
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = title,
                            fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(StringKeyDosha.KEMA_IMPACT_LEVEL_LABEL, level.replace("_", " ")),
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
                    Surface(
                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                        color = getImpactLevelColor(level).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = level.replace("_", " "),
                            fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                            fontWeight = FontWeight.SemiBold,
                            color = getImpactLevelColor(level),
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

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (recommendations.isNotEmpty()) {
                        Text(
                            text = stringResource(StringKeyDosha.KEMA_RECOMMENDATIONS_LABEL),
                            fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        recommendations.forEach { recommendation ->
                            Row(
                                modifier = Modifier.padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "\u2022",
                                    color = color,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = recommendation,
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
private fun ActivationPeriodsCard(periods: List<KemadrumaYogaCalculator.ActivationPeriod>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyDosha.KEMADRUMA_ACTIVATION),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            periods.take(5).forEach { period ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                    color = AppTheme.CardBackgroundElevated
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${period.planet.displayName} ${period.periodType}",
                                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                                fontWeight = FontWeight.Medium,
                                color = AppTheme.TextPrimary
                            )
                            Text(
                                text = period.reason,
                                fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                                color = AppTheme.TextMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                            color = getIntensityColorFromInt(period.intensity).copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = getIntensityLabel(period.intensity),
                                fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                                fontWeight = FontWeight.SemiBold,
                                color = getIntensityColorFromInt(period.intensity),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemediesSection(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (analysis.remedies.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppTheme.CardBackground,
                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Healing,
                        contentDescription = null,
                        tint = AppTheme.TextMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(StringKeyDosha.KEMA_NO_REMEDIES_NEEDED),
                        fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(StringKeyDosha.KEMADRUMA_FULLY_CANCELLED),
                        fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        color = AppTheme.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Text(
                text = stringResource(StringKeyDosha.DOSHA_REMEDIES_SECTION_TITLE),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Group by category
            val groupedRemedies = analysis.remedies.groupBy { it.category }

            groupedRemedies.forEach { (category, remedies) ->
                RemedyCategoryCard(category = category, remedies = remedies)
            }
        }
    }
}

@Composable
private fun RemedyCategoryCard(
    category: KemadrumaYogaCalculator.RemedyCategory,
    remedies: List<KemadrumaYogaCalculator.KemadrumaRemedy>
) {
    var expanded by remember { mutableStateOf(true) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Healing,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = category.name.replace("_", " "),
                        fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                        color = AppTheme.ChipBackground
                    ) {
                        Text(
                            text = "${remedies.size}",
                            fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                            color = AppTheme.TextMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    remedies.forEach { remedy ->
                        RemedyItem(remedy = remedy)
                    }
                }
            }
        }
    }
}

@Composable
private fun RemedyItem(remedy: KemadrumaYogaCalculator.KemadrumaRemedy) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        color = AppTheme.CardBackgroundElevated
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = remedy.description,
                    fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                    color = getPriorityColorFromInt(remedy.priority).copy(alpha = 0.15f)
                ) {
                    Text(
                        text = getPriorityLabelFromInt(remedy.priority),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                        fontWeight = FontWeight.Medium,
                        color = getPriorityColorFromInt(remedy.priority),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            if (remedy.timing.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Timing: ${remedy.timing}",
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S10,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun KemadrumaLoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = AppTheme.AccentPrimary)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(StringKeyDosha.KEMA_ANALYZING),
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun KemadrumaEmptyContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Brightness2,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(StringKeyDosha.KEMA_NO_CHART_DATA),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(StringKeyDosha.KEMA_SELECT_CHART_DESC),
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun KemadrumaInfoDialog(onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(StringKeyDosha.KEMA_ABOUT_TITLE_MODAL),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Text(
                text = stringResource(StringKeyDosha.KEMA_ABOUT_DESC),
                fontFamily = PoppinsFontFamily,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                lineHeight = 22.sp
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(stringResource(StringKeyDosha.BTN_GOT_IT), color = AppTheme.AccentPrimary)
            }
        },
        containerColor = AppTheme.CardBackground
    )
}

// Helper functions
@Composable
private fun getStatusColor(status: KemadrumaYogaCalculator.KemadrumaStatus): Color {
    return when (status) {
        KemadrumaYogaCalculator.KemadrumaStatus.NOT_PRESENT -> AppTheme.SuccessColor
        KemadrumaYogaCalculator.KemadrumaStatus.FULLY_CANCELLED -> AppTheme.SuccessColor
        KemadrumaYogaCalculator.KemadrumaStatus.MOSTLY_CANCELLED -> AppTheme.AccentTeal
        KemadrumaYogaCalculator.KemadrumaStatus.PARTIALLY_CANCELLED -> AppTheme.AccentGold
        KemadrumaYogaCalculator.KemadrumaStatus.WEAKLY_CANCELLED -> AppTheme.WarningColor
        KemadrumaYogaCalculator.KemadrumaStatus.ACTIVE_MODERATE -> com.jyotish.sakha.ui.theme.WarningDark
        KemadrumaYogaCalculator.KemadrumaStatus.ACTIVE_SEVERE -> AppTheme.ErrorColor
    }
}

@Composable
private fun getMoonBrightnessColor(brightness: KemadrumaYogaCalculator.MoonBrightness): Color {
    return when (brightness) {
        KemadrumaYogaCalculator.MoonBrightness.FULL -> AppTheme.SuccessColor
        KemadrumaYogaCalculator.MoonBrightness.BRIGHT -> AppTheme.AccentTeal
        KemadrumaYogaCalculator.MoonBrightness.AVERAGE -> AppTheme.AccentGold
        KemadrumaYogaCalculator.MoonBrightness.DIM -> AppTheme.WarningColor
        KemadrumaYogaCalculator.MoonBrightness.NEW -> AppTheme.ErrorColor
    }
}

private fun getMoonBrightnessProgress(brightness: KemadrumaYogaCalculator.MoonBrightness): Float {
    return when (brightness) {
        KemadrumaYogaCalculator.MoonBrightness.FULL -> 1f
        KemadrumaYogaCalculator.MoonBrightness.BRIGHT -> 0.8f
        KemadrumaYogaCalculator.MoonBrightness.AVERAGE -> 0.6f
        KemadrumaYogaCalculator.MoonBrightness.DIM -> 0.4f
        KemadrumaYogaCalculator.MoonBrightness.NEW -> 0.2f
    }
}

@Composable
private fun getImpactLevelColor(level: String): Color {
    return when (level.uppercase()) {
        "SEVERE", "HIGH" -> AppTheme.ErrorColor
        "MODERATE", "MEDIUM" -> AppTheme.WarningColor
        "MILD", "LOW" -> AppTheme.AccentGold
        "NONE", "MINIMAL" -> AppTheme.SuccessColor
        else -> AppTheme.TextMuted
    }
}

@Composable
private fun getIntensityColor(intensity: String): Color {
    return when (intensity.uppercase()) {
        "HIGH", "STRONG" -> AppTheme.ErrorColor
        "MODERATE", "MEDIUM" -> AppTheme.WarningColor
        "LOW", "MILD" -> AppTheme.AccentTeal
        else -> AppTheme.TextMuted
    }
}

@Composable
private fun getEffectivenessColor(effectiveness: String): Color {
    return when (effectiveness.uppercase()) {
        "HIGH", "VERY_HIGH" -> AppTheme.SuccessColor
        "MODERATE", "MEDIUM" -> AppTheme.AccentTeal
        "LOW" -> AppTheme.AccentGold
        else -> AppTheme.TextMuted
    }
}

@Composable
private fun getIntensityColorFromInt(intensity: Int): Color {
    return when (intensity) {
        5 -> AppTheme.ErrorColor
        4 -> com.jyotish.sakha.ui.theme.WarningDark
        3 -> AppTheme.WarningColor
        2 -> AppTheme.AccentGold
        1 -> AppTheme.AccentTeal
        else -> AppTheme.TextMuted
    }
}

@Composable
private fun getIntensityLabel(intensity: Int): String {
    return when (intensity) {
        5 -> stringResource(StringKeyDosha.KEMA_SEV_VERY_HIGH)
        4 -> stringResource(StringKeyDosha.KEMA_SEV_HIGH)
        3 -> stringResource(StringKeyDosha.KEMA_SEV_MODERATE)
        2 -> stringResource(StringKeyDosha.KEMA_SEV_LOW)
        1 -> stringResource(StringKeyDosha.KEMA_SEV_MILD)
        else -> stringResource(com.jyotish.sakha.core.common.StringKeyDosha.LABEL_UNKNOWN)
    }
}

@Composable
private fun getPriorityLabelFromInt(priority: Int): String {
    return when (priority) {
        1 -> stringResource(StringKeyDosha.KEMA_PRIORITY_ESSENTIAL)
        2 -> stringResource(StringKeyDosha.KEMA_PRIORITY_RECOMMENDED)
        3 -> stringResource(StringKeyDosha.KEMA_PRIORITY_OPTIONAL)
        else -> stringResource(StringKeyDosha.KEMA_PRIORITY_OPTIONAL)
    }
}

@Composable
private fun getPriorityColorFromInt(priority: Int): Color {
    return when (priority) {
        1 -> AppTheme.ErrorColor // Essential
        2 -> AppTheme.WarningColor // Recommended
        3 -> AppTheme.AccentTeal // Optional
        else -> AppTheme.TextMuted
    }
}







