package com.jyotish.sakha.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator.ArudhaPadaAnalysis
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator.ArudhaPada
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator.ArudhaPadaDetail
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator.ArudhaYoga
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator.ArudhaRelationship
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator.ArudhaStrength
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator.YogaStrength
import com.jyotish.sakha.ui.components.common.JyotishTabRow
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.BorderStroke
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.components.common.KitCard

/**
 * Arudha Pada Analysis Screen
 *
 * Comprehensive Jaimini Arudha Pada analysis showing:
 * - All 12 Arudha Padas and their positions
 * - Special Arudhas (AL, UL, A7, A10, A11) with detailed analysis
 * - Arudha Yogas (Raja Yoga, Dhana Yoga from Arudhas)
 * - Arudha relationships and their effects
 * - Transit and Dasha activation
 *
 * References: Jaimini Sutras, BPHS, Sanjay Rath's works
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArudhaPadaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.ARUDHA_SCREEN_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = currentLanguage()
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedArudha by remember { mutableStateOf<ArudhaPada?>(null) }
    var isCalculating by remember { mutableStateOf(true) }
    var arudhaAnalysis by remember { mutableStateOf<ArudhaPadaAnalysis?>(null) }

    val tabs = listOf(
        stringResource(StringKeyDosha.ARUDHA_TAB_OVERVIEW),
        stringResource(StringKeyDosha.ARUDHA_TAB_ALL),
        stringResource(StringKeyDosha.ARUDHA_TAB_YOGAS),
        stringResource(StringKeyDosha.ARUDHA_TAB_RELATIONSHIPS)
    )

    // Calculate Arudha Padas
    LaunchedEffect(chart) {
        isCalculating = true
        try {
            arudhaAnalysis = withContext(Dispatchers.Default) {
                ArudhaPadaCalculator.analyzeArudhaPadas(chart, language)
            }
        } catch (e: Exception) {
            // Handle error silently
        }
        isCalculating = false
    }

    if (showInfoDialog) {
        ArudhaPadaInfoDialog(onDismiss = { showInfoDialog = false })
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            JyotishPageHeader(
                title = stringResource(StringKeyDosha.ARUDHA_SCREEN_TITLE),
                subtitle = chart.birthData.name,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyDosha.ARUDHA_ABOUT_BTN),
                            tint = AppTheme.TextPrimary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        if (isCalculating) {
            LoadingContent(paddingValues)
        } else if (arudhaAnalysis != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Tab row
                val tabItems = tabs.map { TabItem(title = it, accentColor = AppTheme.AccentPrimary) }
                
                JyotishTabRow(
                    tabs = tabItems,
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                // Content based on selected tab
                when (selectedTab) {
                    0 -> OverviewTab(arudhaAnalysis!!)
                    1 -> AllArudhasTab(
                        arudhaAnalysis!!,
                        selectedArudha = selectedArudha,
                        onArudhaSelected = { selectedArudha = it }
                    )
                    2 -> YogasTab(arudhaAnalysis!!)
                    3 -> RelationshipsTab(arudhaAnalysis!!)
                }
            }
        }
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
        CalculatingState(label = stringResource(StringKeyDosha.ARUDHA_CALCULATING))
    }
}

// ============================================
// OVERVIEW TAB
// ============================================

@Composable
private fun OverviewTab(analysis: ArudhaPadaAnalysis) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary card
        item {
            SummaryCard(analysis)
        }

        // Key Arudhas highlight
        item {
            KeyArudhasCard(analysis)
        }

        // Overall Assessment
        item {
            AssessmentCard(analysis.overallAssessment)
        }

        // Key Yogas preview
        if (analysis.arudhaYogas.isNotEmpty()) {
            item {
                KeyYogasPreview(analysis.arudhaYogas.take(3))
            }
        }

        // Recommendations
        item {
            RecommendationsCard(analysis.interpretation.recommendations)
        }
    }
}

@Composable
private fun SummaryCard(analysis: ArudhaPadaAnalysis) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(StringKeyDosha.ARUDHA_ANALYSIS_TITLE),
                    style = JyotishTypeScale.SectionTitle,
                    color = AppTheme.TextPrimary
                )
            }

            Text(
                text = analysis.interpretation.summary,
                style = JyotishTypeScale.Body,
                color = AppTheme.TextSecondary
            )
        }
    }
}

@Composable
private fun KeyArudhasCard(analysis: ArudhaPadaAnalysis) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(StringKeyDosha.ARUDHA_KEY_POSITIONS),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary
            )

            // Key Arudhas in a grid-like layout
            val keyArudhas = listOf(
                analysis.specialArudhas.arudhaLagna to Icons.Outlined.Person,
                analysis.specialArudhas.rajyaPada to Icons.Outlined.Work,
                analysis.specialArudhas.labhaPada to Icons.Outlined.TrendingUp,
                analysis.specialArudhas.darapada to Icons.Outlined.Handshake,
                analysis.specialArudhas.upapada to Icons.Outlined.Favorite
            )

            keyArudhas.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { (detail, icon) ->
                        KeyArudhaChip(
                            detail = detail,
                            icon = icon,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Fill empty space if odd number
                    if (row.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyArudhaChip(
    detail: ArudhaPadaDetail,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val strengthColor = when (detail.arudha.strength) {
        ArudhaStrength.VERY_STRONG -> AppTheme.SuccessColor
        ArudhaStrength.STRONG -> com.jyotish.sakha.ui.theme.SuccessDark
        ArudhaStrength.MODERATE -> AppTheme.AccentGold
        ArudhaStrength.WEAK -> AppTheme.WarningColor
        ArudhaStrength.VERY_WEAK -> AppTheme.ErrorColor
    }

    Surface(
        modifier = modifier,
        color = AppTheme.ChipBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(strengthColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = strengthColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = detail.arudha.name,
                    style = JyotishTypeScale.StatusLabel,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = detail.arudha.sign.displayName,
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun AssessmentCard(assessment: ArudhaPadaCalculator.ArudhaOverallAssessment) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(StringKeyDosha.ARUDHA_MANIFESTATION),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary
            )

            // Strength bars
            StrengthBar(
                label = stringResource(StringKeyDosha.ARUDHA_PUBLIC_IMAGE),
                value = assessment.publicImageStrength,
                icon = Icons.Outlined.Person
            )
            StrengthBar(
                label = stringResource(StringKeyDosha.ARUDHA_CAREER),
                value = assessment.careerManifestationStrength,
                icon = Icons.Outlined.Work
            )
            StrengthBar(
                label = stringResource(StringKeyDosha.ARUDHA_GAINS),
                value = assessment.gainsAndFulfillment,
                icon = Icons.Outlined.TrendingUp
            )
            StrengthBar(
                label = stringResource(StringKeyDosha.ARUDHA_RELATIONSHIPS),
                value = assessment.relationshipIndicator,
                icon = Icons.Outlined.Favorite
            )

            HorizontalDivider(color = AppTheme.BorderColor, modifier = Modifier.padding(vertical = 4.dp))

            // Key themes
            if (assessment.keyThemes.isNotEmpty()) {
                Text(
                    text = stringResource(StringKeyDosha.ARUDHA_KEY_THEMES),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextPrimary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(assessment.keyThemes) { theme ->
                        Surface(
                            shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius),
                            color = AppTheme.AccentPrimary.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = theme,
                                style = JyotishTypeScale.BodyCompact,
                                color = AppTheme.AccentPrimary,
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
private fun StrengthBar(
    label: String,
    value: Int,
    icon: ImageVector
) {
    val color = when {
        value >= 70 -> AppTheme.SuccessColor
        value >= 50 -> AppTheme.AccentGold
        value >= 30 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppTheme.TextMuted,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = JyotishTypeScale.BodyCompact,
            color = AppTheme.TextSecondary,
            modifier = Modifier.width(80.dp)
        )
        LinearProgressIndicator(
            progress = { value / 100f },
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)),
            color = color,
            trackColor = AppTheme.ChipBackground
        )
        Text(
            text = "$value%",
            style = JyotishTypeScale.Meta,
            color = color
        )
    }
}

@Composable
private fun KeyYogasPreview(yogas: List<ArudhaYoga>) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Stars,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyDosha.ARUDHA_YOGAS_TITLE),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
            }

            yogas.forEach { yoga ->
                YogaPreviewItem(yoga)
            }
        }
    }
}

@Composable
private fun YogaPreviewItem(yoga: ArudhaYoga) {
    val strengthColor = when (yoga.strength) {
        YogaStrength.EXCEPTIONAL -> AppTheme.AccentGold
        YogaStrength.STRONG -> AppTheme.SuccessColor
        YogaStrength.MODERATE -> AppTheme.AccentPrimary
        YogaStrength.MILD -> AppTheme.TextMuted
        YogaStrength.WEAK -> AppTheme.TextSubtle
    }

    Surface(
        color = AppTheme.ChipBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(strengthColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = yoga.name,
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = yoga.effects,
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyDosha.ARUDHA_RECOMMENDATIONS),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
            }

            recommendations.take(5).forEach { rec ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "\u2022",
                        color = AppTheme.AccentPrimary
                    )
                    Text(
                        text = rec,
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

// ============================================
// ALL ARUDHAS TAB
// ============================================

@Composable
private fun AllArudhasTab(
    analysis: ArudhaPadaAnalysis,
    selectedArudha: ArudhaPada?,
    onArudhaSelected: (ArudhaPada?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(analysis.arudhaPadas) { arudha ->
            ArudhaPadaCard(
                arudha = arudha,
                isExpanded = selectedArudha == arudha,
                onClick = {
                    onArudhaSelected(if (selectedArudha == arudha) null else arudha)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArudhaPadaCard(
    arudha: ArudhaPada,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val strengthColor = when (arudha.strength) {
        ArudhaStrength.VERY_STRONG -> AppTheme.SuccessColor
        ArudhaStrength.STRONG -> com.jyotish.sakha.ui.theme.SuccessDark
        ArudhaStrength.MODERATE -> AppTheme.AccentGold
        ArudhaStrength.WEAK -> AppTheme.WarningColor
        ArudhaStrength.VERY_WEAK -> AppTheme.ErrorColor
    }

    KitCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f, fill = false), 
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Arudha badge
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        strengthColor.copy(alpha = 0.3f),
                                        strengthColor.copy(alpha = 0.1f)
                                    )
                                )
                            )
                            .border(1.dp, strengthColor.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = arudha.name,
                            style = JyotishTypeScale.StatusLabel,
                            color = strengthColor
                        )
                    }

                    Column {
                        Text(
                            text = arudha.fullName,
                            style = JyotishTypeScale.DataValue,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = arudha.sign.symbol,
                                style = JyotishTypeScale.Body
                            )
                            Text(
                                text = arudha.sign.displayName,
                                style = JyotishTypeScale.BodyCompact,
                                color = AppTheme.TextMuted
                            )
                        }
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            // Strength indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(StringKeyDosha.ARUDHA_STRENGTH_LABEL),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
                Surface(
                    color = strengthColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                ) {
                    Text(
                        text = arudha.strength.name.replace("_", " "),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = JyotishTypeScale.Meta,
                        color = strengthColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Text(
                    text = "\u2022 " + stringResource(
                        StringKeyDosha.ARUDHA_LORD_IN_SIGN,
                        arudha.houseLord.displayName,
                        arudha.houseLordSign.displayName
                    ),
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted
                )
            }

            // Expanded content
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = AppTheme.BorderColor)

                    // Interpretation
                    Text(
                        text = arudha.interpretation,
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary
                    )

                    // Planets in Arudha
                    if (arudha.planetsInArudha.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Circle,
                                contentDescription = null,
                                tint = AppTheme.AccentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(StringKeyDosha.ARUDHA_PLANETS_IN_LABEL, arudha.name),
                                style = JyotishTypeScale.Meta,
                                color = AppTheme.TextPrimary
                            )
                            val language = LocalLanguage.current
                            Text(
                                text = arudha.planetsInArudha.joinToString { it.planet.getLocalizedName(language) },
                                style = JyotishTypeScale.BodyCompact,
                                color = AppTheme.TextSecondary
                            )
                        }
                    }

                    // Significations
                    Text(
                        text = stringResource(StringKeyDosha.ARUDHA_SIGNIFICATIONS_LABEL),
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextPrimary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(arudha.significations) { signification ->
                            Surface(
                                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius),
                                color = AppTheme.ChipBackground
                            ) {
                                Text(
                                    text = signification,
                                    style = JyotishTypeScale.BodyCompact,
                                    color = AppTheme.TextSecondary,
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
}

// ============================================
// YOGAS TAB
// ============================================

@Composable
private fun YogasTab(analysis: ArudhaPadaAnalysis) {
    if (analysis.arudhaYogas.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Stars,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = stringResource(StringKeyDosha.UI_NO_ARUDHA_YOGAS),
                    style = JyotishTypeScale.Body,
                    color = AppTheme.TextMuted
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(analysis.arudhaYogas) { yoga ->
                YogaCard(yoga)
            }
        }
    }
}

@Composable
private fun YogaCard(yoga: ArudhaYoga) {
    val strengthColor = when (yoga.strength) {
        YogaStrength.EXCEPTIONAL -> AppTheme.AccentGold
        YogaStrength.STRONG -> AppTheme.SuccessColor
        YogaStrength.MODERATE -> AppTheme.AccentPrimary
        YogaStrength.MILD -> AppTheme.TextMuted
        YogaStrength.WEAK -> AppTheme.TextSubtle
    }

    val typeIcon = when (yoga.type) {
        ArudhaPadaCalculator.ArudhaYogaType.RAJA_YOGA -> Icons.Outlined.MilitaryTech
        ArudhaPadaCalculator.ArudhaYogaType.DHANA_YOGA -> Icons.Outlined.AttachMoney
        ArudhaPadaCalculator.ArudhaYogaType.PARIVARTANA -> Icons.Outlined.SwapHoriz
        ArudhaPadaCalculator.ArudhaYogaType.ARGALA_YOGA -> Icons.Outlined.Shield
        ArudhaPadaCalculator.ArudhaYogaType.BHAVA_YOGA -> Icons.Outlined.Home
        ArudhaPadaCalculator.ArudhaYogaType.GRAHA_YOGA -> Icons.Outlined.Stars
    }

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .background(strengthColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = null,
                            tint = strengthColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = yoga.name,
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = yoga.type.name.replace("_", " "),
                            style = JyotishTypeScale.Meta,
                            color = AppTheme.TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = strengthColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                ) {
                    Text(
                        text = yoga.strength.name,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = JyotishTypeScale.Meta,
                        color = strengthColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Involved Arudhas
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                yoga.involvedArudhas.forEach { arudha ->
                    Surface(
                        color = AppTheme.AccentPrimary.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                    ) {
                        Text(
                            text = arudha,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = JyotishTypeScale.Meta,
                            color = AppTheme.AccentPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Text(
                    text = stringResource(StringKeyDosha.ARUDHA_IN_CONNECTOR),
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                yoga.involvedSigns.forEach { sign ->
                    Text(
                        text = "${sign.symbol} ${sign.displayName}",
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }

            // Effects
            Text(
                text = yoga.effects,
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextSecondary
            )

            // Timing
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = yoga.timing,
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
            }

            // Recommendations
            if (yoga.recommendations.isNotEmpty()) {
                HorizontalDivider(color = AppTheme.BorderColor)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    yoga.recommendations.forEach { rec ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("\u2022", color = AppTheme.AccentPrimary, style = JyotishTypeScale.Meta)
                            Text(
                                text = rec,
                                style = JyotishTypeScale.BodyCompact,
                                color = AppTheme.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// RELATIONSHIPS TAB
// ============================================

@Composable
private fun RelationshipsTab(analysis: ArudhaPadaAnalysis) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(analysis.arudhaRelationships) { relationship ->
            RelationshipCard(relationship)
        }
    }
}

@Composable
private fun RelationshipCard(relationship: ArudhaRelationship) {
    val isPositiveColor = if (relationship.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Arudha 1
            Surface(
                color = AppTheme.AccentPrimary.copy(alpha = 0.1f),
                shape = CircleShape
            ) {
                Text(
                    text = relationship.arudha1,
                    modifier = Modifier.padding(12.dp),
                    style = JyotishTypeScale.StatusLabel,
                    color = AppTheme.AccentPrimary
                )
            }

            // Relationship indicator
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.width(20.dp),
                        color = isPositiveColor
                    )
                    Icon(
                        imageVector = if (relationship.isPositive)
                            Icons.Outlined.CheckCircle else Icons.Outlined.Warning,
                        contentDescription = null,
                        tint = isPositiveColor,
                        modifier = Modifier.size(16.dp)
                    )
                    HorizontalDivider(
                        modifier = Modifier.width(20.dp),
                        color = isPositiveColor
                    )
                }
                Text(
                    text = relationship.relationship.name.replace("_", " "),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = "${relationship.distanceInSigns} signs",
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextSubtle
                )
            }

            // Arudha 2
            Surface(
                color = AppTheme.AccentPrimary.copy(alpha = 0.1f),
                shape = CircleShape
            ) {
                Text(
                    text = relationship.arudha2,
                    modifier = Modifier.padding(12.dp),
                    style = JyotishTypeScale.StatusLabel,
                    color = AppTheme.AccentPrimary
                )
            }
        }

        // Effect description
        Text(
            text = relationship.effect,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = JyotishTypeScale.BodyCompact,
            color = AppTheme.TextSecondary,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ============================================
// INFO DIALOG
// ============================================

@Composable
private fun ArudhaPadaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(StringKeyDosha.ARUDHA_INFO_TITLE),
                style = JyotishTypeScale.SectionTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(StringKeyDosha.ARUDHA_WHAT_IS_TITLE),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(StringKeyDosha.ARUDHA_WHAT_IS_DESC),
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary
                    )
                }

                Column {
                    Text(
                        text = stringResource(StringKeyDosha.ARUDHA_KEY_ARUDHAS_TITLE),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            "AL (A1)" to stringResource(StringKeyDosha.ARUDHA_KEY_AL_DESC),
                            "A7" to stringResource(StringKeyDosha.ARUDHA_KEY_A7_DESC),
                            "A10" to stringResource(StringKeyDosha.ARUDHA_KEY_A10_DESC),
                            "A11" to stringResource(StringKeyDosha.ARUDHA_KEY_A11_DESC),
                            "UL (A12)" to stringResource(StringKeyDosha.ARUDHA_KEY_UL_DESC)
                        ).forEach { (name, desc) ->
                            Row {
                                Text(
                                    text = "$name: ",
                                    style = JyotishTypeScale.Meta,
                                    color = AppTheme.AccentPrimary
                                )
                                Text(
                                    text = desc,
                                    style = JyotishTypeScale.BodyCompact,
                                    color = AppTheme.TextSecondary
                                )
                            }
                        }
                    }
                }

                Column {
                    Text(
                        text = stringResource(StringKeyDosha.ARUDHA_CALC_METHOD_TITLE),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(StringKeyDosha.ARUDHA_CALC_METHOD_DESC),
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary
                    )
                }

                Column {
                    Text(
                        text = stringResource(StringKeyDosha.ARUDHA_REFERENCES_TITLE),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(StringKeyDosha.ARUDHA_REFERENCES_DESC),
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(StringKeyDosha.BTN_GOT_IT), color = AppTheme.AccentPrimary, style = JyotishTypeScale.DataValue)
            }
        },
        containerColor = AppTheme.CardBackground
    )
}
