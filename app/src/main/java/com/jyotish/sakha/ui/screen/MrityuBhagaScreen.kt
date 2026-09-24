package com.jyotish.sakha.ui.screen

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyFinder
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.MrityuBhagaCalculator
import com.jyotish.sakha.ephemeris.SensitiveDegreesAnalysis
import com.jyotish.sakha.ephemeris.MrityuBhagaResult
import com.jyotish.sakha.ephemeris.MrityuBhagaSeverity
import com.jyotish.sakha.ephemeris.GandantaResult
import com.jyotish.sakha.ephemeris.GandantaSeverity
import com.jyotish.sakha.ephemeris.GandantaType
import com.jyotish.sakha.ephemeris.PushkaraNavamsaResult
import com.jyotish.sakha.ephemeris.PushkaraBhagaResult
import com.jyotish.sakha.ephemeris.AssessmentLevel
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.components.common.JyotishTabRow
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.emphasized
import com.jyotish.sakha.ui.components.common.KitCard

/**
 * Mrityu Bhaga Analysis Screen
 *
 * Comprehensive sensitive degrees analysis showing:
 * - Mrityu Bhaga (death portion) degrees where planets are vulnerable
 * - Gandanta (karmic knot) junctions at water-fire sign boundaries
 * - Pushkara Navamsa (auspicious degrees) for protection
 * - Pushkara Bhaga (nourishing degrees) benefits
 *
 * Based on classical texts: Phaladeepika, BPHS, Saravali
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MrityuBhagaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.MRITYU_BHAGA_SCREEN_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = currentLanguage()
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var isCalculating by remember { mutableStateOf(true) }
    var analysisResult by remember { mutableStateOf<SensitiveDegreesAnalysis?>(null) }

    val tabs = listOf(
        stringResource(StringKeyDosha.SCREEN_OVERVIEW),
        stringResource(StringKeyDosha.MRITYU_BHAGA_SIGN_DEGREES),
        stringResource(StringKeyDosha.MRITYU_BHAGA_REMEDIES_SECTION)
    )

    // Calculate analysis
    LaunchedEffect(chart, language) {
        isCalculating = true
        withContext(Dispatchers.Default) {
            analysisResult = MrityuBhagaCalculator.analyzeSensitiveDegrees(chart, language)
        }
        isCalculating = false
    }

    Scaffold(
        topBar = {
            JyotishPageHeader(
                title = stringResource(StringKeyDosha.MRITYU_BHAGA_SCREEN_TITLE),
                subtitle = stringResource(StringKeyDosha.MRITYU_BHAGA_SCREEN_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyDosha.MRITYU_BHAGA_SCREEN_ABOUT),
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
                        MrityuBhagaTabSelector(
                            tabs = tabs,
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it }
                        )
                    }

                    // Content based on selected tab
                    when (selectedTab) {
                        0 -> item { OverviewTab(analysisResult!!, language) }
                        1 -> item { SignDegreesTab(analysisResult!!, language) }
                        2 -> item { RemediesTab(analysisResult!!, language) }
                    }
                }
            }
        }
    }

    // Info Dialog
    if (showInfoDialog) {
        MrityuBhagaInfoDialog(onDismiss = { showInfoDialog = false })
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
            title = stringResource(StringKeyDosha.MRITYU_BHAGA_SCREEN_TITLE),
            subtitle = message,
            icon = Icons.Outlined.ErrorOutline
        )
    }
}

@Composable
private fun MrityuBhagaTabSelector(
    tabs: List<String>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabItems = tabs.mapIndexed { index, title ->
        TabItem(
            title = title,
            accentColor = when (index) {
                0 -> AppTheme.AccentGold
                1 -> AppTheme.AccentTeal
                else -> AppTheme.AccentPrimary
            }
        )
    }

    JyotishTabRow(
        tabs = tabItems,
        selectedIndex = selectedTab,
        onTabSelected = onTabSelected,
        modifier = Modifier.padding(horizontal = JyotishTokens.ScreenPadding, vertical = JyotishTokens.SpaceXS)
    )
}

@Composable
private fun OverviewTab(analysis: SensitiveDegreesAnalysis, language: Language) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Overall Assessment Card
        OverallAssessmentCard(analysis)

        // Critical Placements (Mrityu Bhaga)
        val criticalMrityu = analysis.mrityuBhagaAnalysis.filter { it.isInMrityuBhaga }
        if (criticalMrityu.isNotEmpty()) {
            SectionHeader(
                title = stringResource(StringKeyDosha.MRITYU_BHAGA_PLANETS_AFFECTED),
                icon = Icons.Filled.Warning,
                tint = AppTheme.WarningColor
            )
            criticalMrityu.forEach { result ->
                MrityuBhagaPlanetCard(result, language)
            }
        }

        // Gandanta Placements
        val gandantaPlanets = analysis.gandantaAnalysis.filter { it.isInGandanta }
        if (gandantaPlanets.isNotEmpty()) {
            SectionHeader(
                title = stringResource(StringKeyDosha.MRITYU_BHAGA_GANDANTA_PLACEMENTS),
                icon = Icons.Filled.Waves,
                tint = AppTheme.ErrorColor
            )
            gandantaPlanets.forEach { result ->
                GandantaPlanetCard(result, language)
            }
        }

        // Auspicious Placements (Pushkara)
        val pushkaraNavamsa = analysis.pushkaraNavamsaAnalysis.filter { it.isInPushkaraNavamsa }
        val pushkaraBhaga = analysis.pushkaraBhagaAnalysis.filter { it.isInPushkaraBhaga }

        if (pushkaraNavamsa.isNotEmpty() || pushkaraBhaga.isNotEmpty()) {
            SectionHeader(
                title = stringResource(StringKeyDosha.MRITYU_BHAGA_AUSPICIOUS_PLACEMENTS),
                icon = Icons.Filled.Star,
                tint = AppTheme.SuccessColor
            )
            pushkaraNavamsa.forEach { result ->
                PushkaraNavamsaCard(result, language)
            }
            pushkaraBhaga.forEach { result ->
                PushkaraBhagaCard(result, language)
            }
        }

        // No Critical Placements Message
        if (criticalMrityu.isEmpty() && gandantaPlanets.isEmpty()) {
            KitCard(
                modifier = Modifier.fillMaxWidth(),
                background = AppTheme.SuccessColor.copy(alpha = 0.1f),
                border = AppTheme.SuccessColor.copy(alpha = 0.2f),
                padding = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = AppTheme.SuccessColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            stringResource(StringKeyDosha.MRITYU_BHAGA_NO_PLANETS),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                        Text(
                            stringResource(StringKeyDosha.MRITYU_BHAGA_NO_CRITICAL),
                            style = JyotishTypeScale.BodyCompact,
                            color = AppTheme.TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverallAssessmentCard(analysis: SensitiveDegreesAnalysis) {
    val assessment = analysis.overallAssessment

    val (backgroundColor, iconColor, icon) = when (assessment.level) {
        AssessmentLevel.NEEDS_ATTENTION -> Triple(
            AppTheme.ErrorColor.copy(alpha = 0.1f),
            AppTheme.ErrorColor,
            Icons.Filled.Warning
        )
        AssessmentLevel.MODERATE_CONCERN -> Triple(
            AppTheme.WarningColor.copy(alpha = 0.1f),
            AppTheme.WarningColor,
            Icons.Outlined.Info
        )
        AssessmentLevel.BALANCED -> Triple(
            AppTheme.AccentGold.copy(alpha = 0.1f),
            AppTheme.AccentGold,
            Icons.Filled.Balance
        )
        AssessmentLevel.GENERALLY_POSITIVE -> Triple(
            AppTheme.SuccessColor.copy(alpha = 0.1f),
            AppTheme.SuccessColor,
            Icons.Filled.CheckCircle
        )
        AssessmentLevel.HIGHLY_AUSPICIOUS -> Triple(
            AppTheme.SuccessColor.copy(alpha = 0.15f),
            AppTheme.SuccessColor,
            Icons.Filled.Star
        )
    }

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        border = iconColor.copy(alpha = 0.3f),
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        stringResource(StringKeyDosha.MRITYU_BHAGA_OVERALL_ASSESSMENT),
                        style = JyotishTypeScale.SectionTitle,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        when (assessment.level) {
                            AssessmentLevel.NEEDS_ATTENTION -> stringResource(StringKeyDosha.MRITYU_BHAGA_LEVEL_NEEDS_ATTENTION)
                            AssessmentLevel.MODERATE_CONCERN -> stringResource(StringKeyDosha.MRITYU_BHAGA_LEVEL_MODERATE_CONCERN)
                            AssessmentLevel.BALANCED -> stringResource(StringKeyDosha.MRITYU_BHAGA_LEVEL_BALANCED)
                            AssessmentLevel.GENERALLY_POSITIVE -> stringResource(StringKeyDosha.MRITYU_BHAGA_LEVEL_GENERALLY_POSITIVE)
                            AssessmentLevel.HIGHLY_AUSPICIOUS -> stringResource(StringKeyDosha.MRITYU_BHAGA_LEVEL_HIGHLY_AUSPICIOUS)
                        },
                        style = JyotishTypeScale.DataValue,
                        color = iconColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                assessment.summary,
                style = JyotishTypeScale.Body,
                color = AppTheme.TextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem(
                    label = stringResource(StringKeyDosha.MRITYU_BHAGA_CRITICAL_COUNT),
                    value = assessment.criticalPlacementCount.toString(),
                    color = if (assessment.criticalPlacementCount > 0) AppTheme.ErrorColor else AppTheme.TextMuted
                )
                StatItem(
                    label = stringResource(StringKeyDosha.MRITYU_BHAGA_AUSPICIOUS_COUNT),
                    value = assessment.auspiciousPlacementCount.toString(),
                    color = if (assessment.auspiciousPlacementCount > 0) AppTheme.SuccessColor else AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = JyotishTypeScale.DisplayTitle,
            color = color
        )
        Text(
            label,
            style = JyotishTypeScale.BodyCompact,
            color = AppTheme.TextMuted
        )
    }
}

@Composable
private fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            title,
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary
        )
    }
}

@Composable
private fun MrityuBhagaPlanetCard(result: MrityuBhagaResult, language: Language) {
    var expanded by remember { mutableStateOf(false) }

    val severityColor = when (result.severity) {
        MrityuBhagaSeverity.EXACT -> AppTheme.ErrorColor
        MrityuBhagaSeverity.VERY_CLOSE -> AppTheme.ErrorColor.copy(alpha = 0.8f)
        MrityuBhagaSeverity.WITHIN_ORB -> AppTheme.WarningColor
        MrityuBhagaSeverity.APPROACHING -> AppTheme.WarningColor.copy(alpha = 0.7f)
        MrityuBhagaSeverity.SAFE -> AppTheme.SuccessColor
    }

    KitCard(
        onClick = { expanded = !expanded },
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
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
                            .background(AppTheme.getPlanetColor(result.planet).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            result.planet.displayName.take(2),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.getPlanetColor(result.planet)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            result.planet.getLocalizedName(language),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${result.sign.getLocalizedName(language)} ${String.format("%.1f", result.actualDegree)}\u00B0",
                            style = JyotishTypeScale.Meta,
                            color = AppTheme.TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Severity Badge
                Surface(
                    color = severityColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                ) {
                    Text(
                        result.severity.getLocalizedName(language),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = JyotishTypeScale.Meta,
                        color = severityColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Mrityu Bhaga degree info
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(StringKeyDosha.MRITYU_BHAGA_SENSITIVE_DEGREE),
                    modifier = Modifier.weight(1f, fill = false),
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted
                )
                Text(
                    "${String.format("%.1f", result.mrityuBhagaDegree)}\u00B0",
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(StringKeyDosha.MRITYU_BHAGA_ORB),
                    modifier = Modifier.weight(1f, fill = false),
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted
                )
                Text(
                    "${String.format("%.2f", result.distanceFromMrityuBhaga)}\u00B0",
                    style = JyotishTypeScale.Meta,
                    color = severityColor
                )
            }

            // Expandable content
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (result.effects.isNotEmpty()) {
                        Text(
                            stringResource(StringKeyDosha.EFFECTS_LABEL),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        result.effects.forEach { effect ->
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

                    if (result.vulnerabilityAreas.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            stringResource(StringKeyDosha.MRITYU_BHAGA_LIFE_AREAS),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(result.vulnerabilityAreas) { area ->
                                Surface(
                                    color = AppTheme.ChipBackground,
                                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                                ) {
                                    Text(
                                        area,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = JyotishTypeScale.BodyCompact,
                                        color = AppTheme.TextSecondary,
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
}

@Composable
private fun GandantaPlanetCard(result: GandantaResult, language: Language) {
    var expanded by remember { mutableStateOf(false) }

    val severityColor = when (result.severity) {
        GandantaSeverity.EXACT_JUNCTION -> AppTheme.ErrorColor
        GandantaSeverity.CRITICAL -> AppTheme.ErrorColor.copy(alpha = 0.8f)
        GandantaSeverity.SEVERE -> AppTheme.WarningColor
        GandantaSeverity.MODERATE -> AppTheme.WarningColor.copy(alpha = 0.7f)
        GandantaSeverity.MILD -> AppTheme.AccentGold
    }

    val gandantaTypeName = when (result.gandantaType) {
        GandantaType.BRAHMA_GANDANTA -> stringResource(StringKeyDosha.MRITYU_BHAGA_GANDANTA_BRAHMA)
        GandantaType.VISHNU_GANDANTA -> stringResource(StringKeyDosha.MRITYU_BHAGA_GANDANTA_VISHNU)
        GandantaType.SHIVA_GANDANTA -> stringResource(StringKeyDosha.MRITYU_BHAGA_GANDANTA_SHIVA)
    }

    KitCard(
        onClick = { expanded = !expanded },
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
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
                            .background(AppTheme.getPlanetColor(result.planet).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Waves,
                            contentDescription = null,
                            tint = AppTheme.getPlanetColor(result.planet),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            result.planet.getLocalizedName(language),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            gandantaTypeName,
                            style = JyotishTypeScale.Meta,
                            color = severityColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = severityColor.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
                ) {
                    Text(
                        result.severity.getLocalizedName(language),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = JyotishTypeScale.Meta,
                        color = severityColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                stringResource(StringKeyDosha.MRITYU_BHAGA_JUNCTION_DESC, result.waterSign.getLocalizedName(language), result.fireSign.getLocalizedName(language)),
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted
            )
            Text(
                stringResource(StringKeyDosha.MRITYU_BHAGA_DISTANCE_JUNCTION, String.format("%.2f", result.distanceFromJunction) + "\u00B0"),
                style = JyotishTypeScale.Meta,
                color = severityColor
            )

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (result.effects.isNotEmpty()) {
                        Text(
                            stringResource(StringKeyDosha.EFFECTS_LABEL),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        result.effects.forEach { effect ->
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
                }
            }
        }
    }
}

@Composable
private fun PushkaraNavamsaCard(result: PushkaraNavamsaResult, language: Language) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        background = AppTheme.SuccessColor.copy(alpha = 0.08f),
        border = AppTheme.SuccessColor.copy(alpha = 0.2f),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = AppTheme.SuccessColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${result.planet.getLocalizedName(language)} " + stringResource(StringKeyFinder.LABEL_PUSH_NAV_IN),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
                Text(
                    "${result.sign.getLocalizedName(language)} ${String.format("%.1f", result.degree)}\u00B0",
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
                if (result.benefits.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        result.benefits.first(),
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.SuccessColor
                    )
                }
            }
        }
    }
}

@Composable
private fun PushkaraBhagaCard(result: PushkaraBhagaResult, language: Language) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        background = AppTheme.AccentGold.copy(alpha = 0.08f),
        border = AppTheme.AccentGold.copy(alpha = 0.2f),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Spa,
                contentDescription = null,
                tint = AppTheme.AccentGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${result.planet.getLocalizedName(language)} " + stringResource(StringKeyFinder.LABEL_PUSH_BHAGA_IN),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
                Text(
                    StringResources.get(StringKeyFinder.LABEL_NOURISHING_DEGREE, language, String.format("%.1f", result.pushkaraBhagaDegree), String.format("%.2f", result.distance)),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun SignDegreesTab(analysis: SensitiveDegreesAnalysis, language: Language) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(StringKeyDosha.MRITYU_BHAGA_ALL_SIGNS),
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Group by planet
        val planetGroups = analysis.mrityuBhagaAnalysis.groupBy { it.planet }

        planetGroups.entries.forEach { (planet, results) ->
            KitCard(
                modifier = Modifier.fillMaxWidth(),
                padding = 0.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(AppTheme.getPlanetColor(planet).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                planet.displayName.take(2),
                                style = JyotishTypeScale.StatusLabel,
                                color = AppTheme.getPlanetColor(planet)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            planet.getLocalizedName(language),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    results.forEach { result ->
                        val isInMrityu = result.isInMrityuBhaga
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                result.sign.getLocalizedName(language),
                                modifier = Modifier.weight(1f, fill = false),
                                style = JyotishTypeScale.BodyCompact,
                                color = if (isInMrityu) AppTheme.WarningColor else AppTheme.TextSecondary
                            )
                            Row {
                                Text(
                                    StringResources.get(StringKeyFinder.LABEL_MB_DEGREE, language, String.format("%.0f", result.mrityuBhagaDegree)),
                                    style = JyotishTypeScale.Meta,
                                    color = AppTheme.TextMuted
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    StringResources.get(StringKeyFinder.LABEL_ACTUAL_DEGREE, language, String.format("%.1f", result.actualDegree)),
                                    style = if (isInMrityu) JyotishTypeScale.Meta.emphasized() else JyotishTypeScale.Meta,
                                    color = if (isInMrityu) AppTheme.WarningColor else AppTheme.TextSecondary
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
private fun RemediesTab(analysis: SensitiveDegreesAnalysis, language: Language) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // General Recommendations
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

                analysis.recommendations.forEach { recommendation ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = AppTheme.SuccessColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            recommendation,
                            style = JyotishTypeScale.Body,
                            color = AppTheme.TextSecondary
                        )
                    }
                }
            }
        }

        // Planet-specific remedies
        val criticalPlanets = analysis.mrityuBhagaAnalysis.filter { it.isInMrityuBhaga }

        if (criticalPlanets.isNotEmpty()) {
            Text(
                stringResource(StringKeyFinder.LABEL_PLANET_SPEC_REM),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(top = 8.dp)
            )

            criticalPlanets.forEach { result ->
                if (result.remedies.isNotEmpty()) {
                    KitCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = 0.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(AppTheme.getPlanetColor(result.planet).copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        result.planet.displayName.take(2),
                                        style = JyotishTypeScale.StatusLabel,
                                        color = AppTheme.getPlanetColor(result.planet)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    StringResources.get(StringKeyFinder.LABEL_PLANET_REM, language, result.planet.getLocalizedName(language)),
                                    style = JyotishTypeScale.RowTitle,
                                    color = AppTheme.TextPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            result.remedies.forEach { remedy ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("\u2022", color = AppTheme.AccentPrimary, style = JyotishTypeScale.Body)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        remedy,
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

        // Gandanta remedies
        val gandantaPlanets = analysis.gandantaAnalysis.filter { it.isInGandanta }

        if (gandantaPlanets.isNotEmpty()) {
            Text(
                stringResource(StringKeyFinder.LABEL_GAND_REM),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(top = 8.dp)
            )

            gandantaPlanets.forEach { result ->
                if (result.remedies.isNotEmpty()) {
                    KitCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = 0.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Waves,
                                    contentDescription = null,
                                    tint = AppTheme.AccentTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    "${result.planet.getLocalizedName(language)} - ${result.gandantaType.name.replace("_", " ")}",
                                    style = JyotishTypeScale.RowTitle,
                                    color = AppTheme.TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))

                            result.remedies.forEach { remedy ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("\u2022", color = AppTheme.AccentTeal, style = JyotishTypeScale.Body)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        remedy,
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

        // Precautionary Measures
        KitCard(
            modifier = Modifier.fillMaxWidth(),
            background = AppTheme.InfoColor.copy(alpha = 0.08f),
            border = AppTheme.InfoColor.copy(alpha = 0.2f),
            padding = 0.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = AppTheme.InfoColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        stringResource(StringKeyDosha.MRITYU_BHAGA_PRECAUTIONS),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource(StringKeyDosha.MRITYU_BHAGA_SCREEN_ABOUT_DESC),
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MrityuBhagaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(StringKeyDosha.MRITYU_BHAGA_SCREEN_ABOUT),
                style = JyotishTypeScale.SectionTitle,
                color = AppTheme.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
            text = {
                Text(
                    stringResource(StringKeyDosha.MRITYU_BHAGA_SCREEN_ABOUT_DESC), // Using fallback valid string
                    color = AppTheme.TextSecondary,
                    lineHeight = 22.sp
                )
            },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(StringKey.BTN_CLOSE),
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.AccentPrimary
                )
            }
        },
        containerColor = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)
    )
}