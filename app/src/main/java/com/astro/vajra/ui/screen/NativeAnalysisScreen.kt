package com.astro.vajra.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TextButton
import com.astro.vajra.ui.components.common.NeoVedicPageHeader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.astro.vajra.core.common.Language
import com.astro.vajra.data.localization.LocalLanguage
import com.astro.vajra.core.common.StringKey
import com.astro.vajra.core.common.StringKeyAnalysis
import com.astro.vajra.core.common.StringKeyNative
import com.astro.vajra.core.common.getLocalizedName
import com.astro.vajra.core.common.StringKeyDeepHealth
import com.astro.vajra.data.localization.stringResource
import com.astro.vajra.core.model.Planet
import com.astro.vajra.core.model.VedicChart
import com.astro.vajra.ephemeris.nativeanalysis.*
import com.astro.vajra.ephemeris.nativeanalysis.NativeAnalysisCalculator
import com.astro.vajra.ui.theme.AppTheme
import com.astro.vajra.ui.viewmodel.NativeAnalysisUiState
import com.astro.vajra.ui.viewmodel.NativeAnalysisViewModel
import com.astro.vajra.ui.viewmodel.NativeSection
import androidx.compose.ui.text.style.TextOverflow
import com.astro.vajra.ui.theme.NeoVedicTokens
import com.astro.vajra.ui.theme.CinzelDecorativeFamily
import com.astro.vajra.ui.theme.SpaceGroteskFamily
import com.astro.vajra.ui.theme.PoppinsFontFamily
import com.astro.vajra.ui.components.common.vedicCornerMarkers

/**
 * Native Analysis Screen - Comprehensive personality and life profile
 *
 * Displays detailed analysis including:
 * - Character & Personality based on Ascendant, Moon, Sun
 * - Career prospects based on 10th house analysis
 * - Marriage & Relationships from 7th house
 * - Health & Longevity indicators
 * - Wealth & Finance potential
 * - Education & Knowledge
 * - Spiritual Path
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeAnalysisScreen(
    chart: VedicChart?,
    onBack: () -> Unit,
    viewModel: NativeAnalysisViewModel = hiltViewModel()
) {
    val language = LocalLanguage.current
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        NativeSection.OVERVIEW,
        NativeSection.CHARACTER,
        NativeSection.CAREER,
        NativeSection.MARRIAGE,
        NativeSection.HEALTH,
        NativeSection.WEALTH,
        NativeSection.EDUCATION,
        NativeSection.SPIRITUAL
    )

    LaunchedEffect(chart) {
        chart?.let { viewModel.calculateNativeAnalysis(it) }
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyNative.NATIVE_ANALYSIS_TITLE),
                subtitle = stringResource(StringKeyNative.NATIVE_ANALYSIS_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKey.A11Y_SHOW_INFO),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        when (val state = uiState) {
            is NativeAnalysisUiState.Loading -> NativeLoadingContent(
                modifier = Modifier.padding(paddingValues)
            )
            is NativeAnalysisUiState.Error -> NativeErrorContent(
                message = state.message,
                modifier = Modifier.padding(paddingValues)
            )
            is NativeAnalysisUiState.Idle -> NativeEmptyContent(
                modifier = Modifier.padding(paddingValues)
            )
            is NativeAnalysisUiState.Success -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(AppTheme.ScreenBackground),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item {
                        NativeTabSelector(
                            tabs = tabs,
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it },
                            language = language
                        )
                    }
                    when (tabs[selectedTab]) {
                        NativeSection.OVERVIEW -> item { NativeOverviewSection(state.result, language) }
                        NativeSection.CHARACTER -> item { NativeCharacterSection(state.result.characterAnalysis, language) }
                        NativeSection.CAREER -> item { NativeCareerSection(state.result.careerAnalysis, language) }
                        NativeSection.MARRIAGE -> item { NativeMarriageSection(state.result.marriageAnalysis, language) }
                        NativeSection.HEALTH -> item { NativeHealthSection(state.result.healthAnalysis, language) }
                        NativeSection.WEALTH -> item { NativeWealthSection(state.result.wealthAnalysis, language) }
                        NativeSection.EDUCATION -> item { NativeEducationSection(state.result.educationAnalysis, language) }
                        NativeSection.SPIRITUAL -> item { NativeSpiritualSection(state.result.spiritualAnalysis, language) }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        NativeInfoDialog(onDismiss = { showInfoDialog = false })
    }
}

@Composable
private fun NativeTabSelector(
    tabs: List<NativeSection>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    language: Language
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tabs.size) { index ->
            val section = tabs[index]
            val displayName = if (language == Language.NEPALI) section.displayNameNe else section.displayName
            com.astro.vajra.ui.components.common.NeoVedicChoicePill(
                selected = selectedTab == index,
                onClick = { onTabSelected(index) },
                label = {
                    Text(
                        text = displayName,
                        fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S13,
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

// -----------------------------------------------------------------------------
// OVERVIEW SECTION
// -----------------------------------------------------------------------------

@Composable
private fun NativeOverviewSection(result: NativeAnalysisResult, language: Language) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OverallScoreCard(result.overallScore)

        KeySignsCard(result.characterAnalysis, language)

        KeyStrengthsCard(result.keyStrengths, language)

        KeyChallengesCard(result.keyChallenges, language)

        QuickInsightsRow(result, language)

        NarrativeStyleCard(result.styleProfile, result.karmicDebt, language)

        if (result.houseLordAgendaMatrix.isNotEmpty()) {
            NativeAgendaMatrixCard(result.houseLordAgendaMatrix.take(5), language)
        }

        CareerFitProfileCard(result.careerFitProfile, language)

        if (result.temporalPatterns.isNotEmpty()) {
            TemporalPatternsCard(result.temporalPatterns.take(4), language)
        }

        if (result.contradictions.isNotEmpty()) {
            ContradictionsCard(result.contradictions.take(3), language)
        }

        RoadmapCard(result.roadmap, language)

        if (result.whatNotToForceNow.isNotEmpty()) {
            WhatNotToForceCard(result.whatNotToForceNow.take(4), language)
        }

        if (result.planetRegulation.isNotEmpty()) {
            PlanetRegulationCard(result.planetRegulation.take(4), language)
        }
    }
}

@Composable
private fun OverallScoreCard(score: Double) {
    val scoreColor = when {
        score >= 80 -> AppTheme.SuccessColor
        score >= 60 -> AppTheme.AccentGold
        score >= 40 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }

    Surface(
        modifier = Modifier.fillMaxWidth().vedicCornerMarkers(color = scoreColor, 12.dp),
        color = scoreColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(scoreColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${score.toInt()}",
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S24,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(StringKeyNative.LABEL_OVERVIEW),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Text(
                text = getScoreDescription(score),
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun getScoreDescription(score: Double): String {
    return when {
        score >= 80 -> stringResource(StringKeyNative.STRENGTH_EXCELLENT)
        score >= 60 -> stringResource(StringKeyNative.STRENGTH_STRONG)
        score >= 40 -> stringResource(StringKeyNative.STRENGTH_MODERATE)
        else -> stringResource(StringKeyNative.STRENGTH_WEAK)
    }
}

@Composable
private fun KeySignsCard(character: CharacterAnalysis, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Star,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyNative.LABEL_PLANETARY_INFLUENCE),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SignBadge(
                    label = stringResource(StringKeyAnalysis.CHART_LAGNA),
                    sign = character.ascendantSign.displayName,
                    color = AppTheme.AccentPrimary
                )
                SignBadge(
                    label = Planet.MOON.getLocalizedName(language),
                    sign = character.moonSign.displayName,
                    color = AppTheme.AccentTeal
                )
                SignBadge(
                    label = Planet.SUN.getLocalizedName(language),
                    sign = character.sunSign.displayName,
                    color = AppTheme.AccentGold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = AppTheme.DividerColor)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyAnalysis.PANCHANGA_ELEMENT),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = if (language == Language.NEPALI)
                            character.dominantElement.displayNameNe
                        else character.dominantElement.displayName,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyAnalysis.DIALOG_MOTION),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = if (language == Language.NEPALI)
                            character.dominantModality.displayNameNe
                        else character.dominantModality.displayName,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SignBadge(label: String, sign: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = sign.take(3),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
            color = AppTheme.TextMuted
        )
        Text(
            text = sign,
            fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
            fontWeight = FontWeight.Medium,
            color = AppTheme.TextSecondary
        )
    }
}

@Composable
private fun KeyStrengthsCard(
    strengths: List<TraitInfo>,
    language: Language
) {
    if (strengths.isEmpty()) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.SuccessColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = AppTheme.SuccessColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyNative.LABEL_STRENGTHS),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.SuccessColor
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            strengths.forEach { trait ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("\u2713", color = AppTheme.SuccessColor)
                        Text(
                            text = if (language == Language.NEPALI) trait.trait.ne else trait.trait.en,
                            fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                            color = AppTheme.TextPrimary
                        )
                    }
                    trait.planet?.let { planet ->
                        Surface(
                            shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius),
                            color = AppTheme.ChipBackground
                        ) {
                            Text(
                                text = planet.displayName,
                                fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                                color = AppTheme.TextMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyChallengesCard(
    challenges: List<TraitInfo>,
    language: Language
) {
    if (challenges.isEmpty()) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.WarningColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = AppTheme.WarningColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(StringKeyNative.LABEL_CHALLENGES),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.WarningColor
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            challenges.forEach { trait ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("\u26A0", color = AppTheme.WarningColor)
                        Text(
                            text = if (language == Language.NEPALI) trait.trait.ne else trait.trait.en,
                            fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                            color = AppTheme.TextPrimary
                        )
                    }
                    trait.planet?.let { planet ->
                        Surface(
                            shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius),
                            color = AppTheme.ChipBackground
                        ) {
                            Text(
                                text = planet.displayName,
                                fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                                color = AppTheme.TextMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickInsightsRow(result: NativeAnalysisResult, language: Language) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickInsightCard(
            title = stringResource(StringKeyNative.SECTION_CAREER),
            value = getStrengthLabel(result.careerAnalysis.careerStrength, language),
            color = getStrengthColor(result.careerAnalysis.careerStrength),
            modifier = Modifier.weight(1f)
        )
        QuickInsightCard(
            title = stringResource(StringKeyNative.SECTION_MARRIAGE),
            value = getStrengthLabel(result.marriageAnalysis.relationshipStrength, language),
            color = getStrengthColor(result.marriageAnalysis.relationshipStrength),
            modifier = Modifier.weight(1f)
        )
        QuickInsightCard(
            title = stringResource(StringKeyNative.SECTION_WEALTH),
            value = getStrengthLabel(result.wealthAnalysis.wealthPotential, language),
            color = getStrengthColor(result.wealthAnalysis.wealthPotential),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickInsightCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                color = AppTheme.TextMuted,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                fontWeight = FontWeight.SemiBold,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InsightGlassCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, color = AppTheme.TextPrimary, fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun NativeAgendaMatrixCard(entries: List<NativeAreaAgenda>, language: Language) {
    InsightGlassCard(title = if (language == Language.NEPALI) "क्षेत्रगत ग्रह-अजेन्डा" else "Area house-lord agendas") {
        entries.forEach { entry ->
            Text(text = entry.areaName, fontWeight = FontWeight.SemiBold, color = AppTheme.TextPrimary)
            Text(
                text = if (language == Language.NEPALI)
                    "समर्थन: ${entry.promiseLord} • अवरोध: ${entry.resistanceLord} • समय/डेलिभरी: ${entry.deliveryLord}"
                else
                    "Promise: ${entry.promiseLord} • Resistance: ${entry.resistanceLord} • Delivery: ${entry.deliveryLord}",
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextSecondary
            )
            Text(text = entry.summary, style = MaterialTheme.typography.bodySmall, color = AppTheme.TextMuted)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CareerFitProfileCard(profile: CareerFitProfile, language: Language) {
    InsightGlassCard(title = if (language == Language.NEPALI) "कामको पारिस्थितिकी मिलान" else "Career fit from work ecology") {
        Text(text = profile.summary, style = MaterialTheme.typography.bodyMedium, color = AppTheme.TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        listOf(
            (if (language == Language.NEPALI) "ब्युरोक्रेसी" else "Bureaucracy") to profile.bureaucracy,
            (if (language == Language.NEPALI) "स्वायत्तता" else "Autonomy") to profile.autonomy,
            (if (language == Language.NEPALI) "अनिश्चितता सहनशीलता" else "Ambiguity") to profile.ambiguity,
            (if (language == Language.NEPALI) "गति" else "Speed") to profile.speed,
            (if (language == Language.NEPALI) "शिक्षण" else "Teaching") to profile.teaching,
            (if (language == Language.NEPALI) "गहिरो काम" else "Deep work") to profile.deepWork,
            (if (language == Language.NEPALI) "प्रतिष्ठा-प्रणाली" else "Prestige systems") to profile.prestigeSystems,
            (if (language == Language.NEPALI) "सेवा-प्रणाली" else "Service systems") to profile.serviceSystems
        ).forEach { (label, score) ->
            Text(text = "$label • $score/100", style = MaterialTheme.typography.bodySmall, color = AppTheme.TextSecondary)
        }
    }
}

@Composable
private fun NarrativeStyleCard(styleProfile: NarrativeStyleProfile, karmicDebt: KarmicDebtProfile, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (language == Language.NEPALI) "वर्णन शैली • ${styleProfile.toneLabel}" else "Narrative style • ${styleProfile.toneLabel}",
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Text(
                text = styleProfile.toneDescription,
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S13,
                color = AppTheme.TextSecondary
            )
            Text(
                text = if (language == Language.NEPALI) "कर्मिक ऋण सूचकांक: ${karmicDebt.index} • ${karmicDebt.summary}" else "Karmic debt index: ${karmicDebt.index} • ${karmicDebt.summary}",
                fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun TemporalPatternsCard(patterns: List<TemporalPattern>, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (language == Language.NEPALI) "कालिक रूपक इन्जिन" else "Temporal pattern engine",
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            patterns.forEach { pattern ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = pattern.motif,
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = pattern.summary,
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ContradictionsCard(items: List<ContradictionInsight>, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.WarningColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (language == Language.NEPALI) "विरोधाभास र मूल्य" else "Contradictions and cost",
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            items.forEach {
                Text(
                    text = "• ${it.tension} ${it.growthPath}",
                    fontFamily = PoppinsFontFamily,
                    fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun RoadmapCard(roadmap: LifeRoadmap, language: Language) {
    if (roadmap.corePattern.isBlank() && roadmap.growthMechanism.isBlank()) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (language == Language.NEPALI) "जीवन रोडम्याप" else "Life roadmap",
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Text(text = roadmap.corePattern, fontFamily = PoppinsFontFamily, fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S13, color = AppTheme.TextSecondary)
            if (roadmap.currentTiming.isNotBlank()) {
                Text(text = if (language == Language.NEPALI) "हालको समय: ${roadmap.currentTiming}" else "Current timing: ${roadmap.currentTiming}", fontFamily = SpaceGroteskFamily, fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12, color = AppTheme.TextMuted)
            }
            if (roadmap.leanInto.isNotEmpty()) {
                Text(text = if (language == Language.NEPALI) "यसतर्फ झुक्नु: ${roadmap.leanInto.joinToString()}" else "Lean into: ${roadmap.leanInto.joinToString()}", fontFamily = PoppinsFontFamily, fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12, color = AppTheme.TextSecondary)
            }
            if (roadmap.stopRepeating.isNotEmpty()) {
                Text(text = if (language == Language.NEPALI) "दोहोऱ्याउन छोड्नु: ${roadmap.stopRepeating.joinToString()}" else "Stop repeating: ${roadmap.stopRepeating.joinToString()}", fontFamily = PoppinsFontFamily, fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12, color = AppTheme.TextSecondary)
            }
            if (roadmap.ripeningNext.isNotEmpty()) {
                Text(text = if (language == Language.NEPALI) "अर्को पक्दै गरेको: ${roadmap.ripeningNext.joinToString()}" else "Ripening next: ${roadmap.ripeningNext.joinToString()}", fontFamily = PoppinsFontFamily, fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12, color = AppTheme.TextSecondary)
            }
        }
    }
}

@Composable
private fun WhatNotToForceCard(items: List<String>, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.ErrorColor.copy(alpha = 0.06f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (language == Language.NEPALI) "अहिले जबरजस्ती नगर्नु" else "What not to force now",
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            items.forEach {
                Text(text = "• $it", fontFamily = PoppinsFontFamily, fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12, color = AppTheme.TextSecondary)
            }
        }
    }
}

@Composable
private fun PlanetRegulationCard(items: List<PlanetRegulation>, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (language == Language.NEPALI) "ग्रह नियमन" else "Planet regulation",
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            items.forEach {
                Text(
                    text = "• ${it.planet.displayName}: ${it.risk} ${it.corrective}",
                    fontFamily = PoppinsFontFamily,
                    fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SubdomainInsightsCard(title: String, color: Color, entries: List<Pair<String, String>>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            entries.forEach { (name, summary) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = name, fontFamily = PoppinsFontFamily, fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14, fontWeight = FontWeight.Medium, color = color)
                    Text(text = summary, fontFamily = PoppinsFontFamily, fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12, color = AppTheme.TextSecondary)
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// CHARACTER SECTION
// -----------------------------------------------------------------------------

@Composable
private fun NativeCharacterSection(
    character: CharacterAnalysis,
    language: Language
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeaderCard(
            title = stringResource(StringKeyNative.SECTION_CHARACTER),
            icon = Icons.Outlined.Person,
            color = AppTheme.AccentPrimary
        )

        PersonalityStrengthCard(character.personalityStrength, language)

        // NEW: Core Jyotish Metrics
        if (character.lagnaLordAvastha != null) {
            JyotishAvasthaCard(
                planet = character.lagnaLordAvastha.planet,
                avastha = character.lagnaLordAvastha,
                language = language
            )
        }

        JyotishAshtakavargaCard(
            houseName = "Ascendant (Lagna)",
            bindus = character.lagnaBindus,
            language = language
        )

        if (character.personalityYogas.isNotEmpty()) {
            JyotishYogasCard(
                title = stringResource(StringKeyNative.LABEL_YOGAS_PRESENT),
                yogas = character.personalityYogas,
                language = language
            )
        }
        // END NEW

        TraitCard(
            title = stringResource(StringKeyNative.TITLE_ASCENDANT_TRAITS),
            content = if (language == Language.NEPALI) character.ascendantTrait.ne else character.ascendantTrait.en,
            color = AppTheme.AccentPrimary
        )

        TraitCard(
            title = stringResource(StringKeyNative.TITLE_MOON_SIGN_INFLUENCE),
            content = if (language == Language.NEPALI) character.moonTrait.ne else character.moonTrait.en,
            color = AppTheme.AccentTeal
        )

        TraitCard(
            title = stringResource(StringKeyNative.TITLE_NAKSHATRA_INFLUENCE),
            content = if (language == Language.NEPALI) character.nakshatraInfluenceNe else character.nakshatraInfluence,
            color = AppTheme.AccentGold
        )

        SummaryCard(
            summary = if (language == Language.NEPALI) character.summaryNe else character.summaryEn,
            color = AppTheme.AccentPrimary
        )
    }
}

@Composable
private fun PersonalityStrengthCard(strength: StrengthLevel, language: Language) {
    val color = getStrengthColor(strength)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_PERSONALITY_FOUNDATION),
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = getStrengthLabel(strength, language),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            LinearProgressIndicator(
                progress = { strength.value / 5f },
                modifier = Modifier
                    .width(80.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)),
                color = color,
                trackColor = color.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

// -----------------------------------------------------------------------------
// CAREER SECTION
// -----------------------------------------------------------------------------

@Composable
private fun NativeCareerSection(
    career: CareerAnalysis,
    language: Language
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeaderCard(
            title = stringResource(StringKeyNative.SECTION_CAREER),
            icon = Icons.Outlined.Work,
            color = AppTheme.LifeAreaCareer
        )

        StrengthIndicatorCard(
            title = stringResource(StringKeyNative.TITLE_CAREER_STRENGTH),
            strength = career.careerStrength,
            language = language
        )

        // NEW: Core Jyotish Metrics
        if (career.tenthLordAvastha != null) {
            JyotishAvasthaCard(
                planet = career.tenthLord,
                avastha = career.tenthLordAvastha,
                language = language
            )
        }

        if (career.d10Ascendant != null && career.d10TenthLord != null) {
            JyotishVargaCard(
                vargaName = "Dashamsha (D-10)",
                ascendant = career.d10Ascendant.displayName,
                lord = career.d10TenthLord.displayName,
                language = language
            )
        }

        JyotishAshtakavargaCard(
            houseName = "10th House",
            bindus = career.tenthHouseBindus,
            language = language
        )

        if (career.careerYogas.isNotEmpty()) {
            JyotishYogasCard(
                title = stringResource(StringKeyNative.LABEL_YOGAS_PRESENT),
                yogas = career.careerYogas,
                language = language
            )
        }
        // END NEW

        HouseLordCard(
            houseNumber = 10,
            lord = career.tenthLord.displayName,
            house = career.tenthLordHouse,
            dignity = career.tenthLordDignity,
            language = language
        )

        if (career.tenthHousePlanets.isNotEmpty()) {
            PlanetsInHouseCard(
                houseNumber = 10,
                planets = career.tenthHousePlanets.map { it.displayName },
                color = AppTheme.LifeAreaCareer
            )
        }

        FavorableFieldsCard(
            fields = if (language == Language.NEPALI) career.favorableFieldsNe else career.favorableFields,
            color = AppTheme.LifeAreaCareer
        )

        if (career.careerIndicators.isNotEmpty()) {
            CareerIndicatorsCard(career.careerIndicators, language)
        }

        if (career.subdomains.isNotEmpty()) {
            SubdomainInsightsCard(
                title = "Career pathways",
                color = AppTheme.LifeAreaCareer,
                entries = career.subdomains.take(5).map { if (language == Language.NEPALI) it.nameNe to it.summaryNe else it.nameEn to it.summaryEn }
            )
        }

        SummaryCard(
            summary = if (language == Language.NEPALI) career.summaryNe else career.summaryEn,
            color = AppTheme.LifeAreaCareer
        )
    }
}

@Composable
private fun FavorableFieldsCard(fields: List<String>, color: Color) {
    if (fields.isEmpty()) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_FAVORABLE_CAREER_FIELDS),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            fields.forEach { field ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("\u2022", color = color)
                    Text(
                        text = field,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun CareerIndicatorsCard(
    indicators: List<StringKeyNative>,
    language: Language
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_CAREER_INDICATORS),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            indicators.forEach { indicator ->
                Text(
                    text = if (language == Language.NEPALI) indicator.ne else indicator.en,
                    fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextSecondary,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// MARRIAGE SECTION
// -----------------------------------------------------------------------------

@Composable
private fun NativeMarriageSection(
    marriage: MarriageAnalysis,
    language: Language
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeaderCard(
            title = stringResource(StringKeyNative.SECTION_MARRIAGE),
            icon = Icons.Outlined.Favorite,
            color = AppTheme.LifeAreaLove
        )

        StrengthIndicatorCard(
            title = stringResource(StringKeyNative.TITLE_RELATIONSHIP_STRENGTH),
            strength = marriage.relationshipStrength,
            language = language
        )

        // NEW: Core Jyotish Metrics
        if (marriage.venusAvastha != null) {
            JyotishAvasthaCard(
                planet = Planet.VENUS,
                avastha = marriage.venusAvastha,
                language = language
            )
        }

        if (marriage.d9Ascendant != null && marriage.d9SeventhLord != null) {
            JyotishVargaCard(
                vargaName = "Navamsha (D-9)",
                ascendant = marriage.d9Ascendant.displayName,
                lord = marriage.d9SeventhLord.displayName,
                language = language
            )
        }

        JyotishAshtakavargaCard(
            houseName = "7th House",
            bindus = marriage.seventhHouseBindus,
            language = language
        )

        if (marriage.marriageYogas.isNotEmpty()) {
            JyotishYogasCard(
                title = stringResource(StringKeyNative.LABEL_YOGAS_PRESENT),
                yogas = marriage.marriageYogas,
                language = language
            )
        }
        // END NEW

        HouseLordCard(
            houseNumber = 7,
            lord = marriage.seventhLord.displayName,
            house = marriage.seventhLordHouse,
            dignity = marriage.seventhLordDignity,
            language = language
        )

        MarriageTimingCard(marriage.marriageTiming, language)

        VenusStrengthCard(marriage.venusStrength, language)

        SpouseNatureCard(
            nature = if (language == Language.NEPALI) marriage.spouseNatureNe else marriage.spouseNature
        )

        if (marriage.subdomains.isNotEmpty()) {
            SubdomainInsightsCard(
                title = "Relationship patterns",
                color = AppTheme.LifeAreaLove,
                entries = marriage.subdomains.take(5).map { if (language == Language.NEPALI) it.nameNe to it.summaryNe else it.nameEn to it.summaryEn }
            )
        }

        SummaryCard(
            summary = if (language == Language.NEPALI) marriage.summaryNe else marriage.summaryEn,
            color = AppTheme.LifeAreaLove
        )
    }
}

@Composable
private fun MarriageTimingCard(
    timing: MarriageTiming,
    language: Language
) {
    val color = when (timing) {
        MarriageTiming.EARLY -> AppTheme.SuccessColor
        MarriageTiming.NORMAL -> AppTheme.AccentGold
        MarriageTiming.DELAYED -> AppTheme.WarningColor
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_MARRIAGE_TIMING),
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = if (language == Language.NEPALI) timing.displayNameNe else timing.displayName,
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
            Icon(
                imageVector = Icons.Outlined.Favorite,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun VenusStrengthCard(strength: StrengthLevel, language: Language) {
    val color = getStrengthColor(strength)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_VENUS_STRENGTH),
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = getStrengthLabel(strength, language),
                    fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                    fontWeight = FontWeight.Medium,
                    color = color
                )
            }
            LinearProgressIndicator(
                progress = { strength.value / 5f },
                modifier = Modifier
                    .width(80.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)),
                color = color,
                trackColor = color.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SpouseNatureCard(nature: String) {
    if (nature.isBlank()) return

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_SPOUSE_NATURE),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = nature,
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary
            )
        }
    }
}

// -----------------------------------------------------------------------------
// HEALTH SECTION
// -----------------------------------------------------------------------------

@Composable
private fun NativeHealthSection(
    health: HealthAnalysis,
    language: Language
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeaderCard(
            title = stringResource(StringKeyNative.SECTION_HEALTH),
            icon = Icons.Outlined.HealthAndSafety,
            color = AppTheme.LifeAreaHealth
        )

        ConstitutionCard(health.constitution, language)

        // NEW: Core Jyotish Metrics
        if (health.lagnaLordAvastha != null) {
            JyotishAvasthaCard(
                planet = health.lagnaLordAvastha.planet,
                avastha = health.lagnaLordAvastha,
                language = language
            )
        }

        JyotishAshtakavargaCard(
            houseName = "6th House",
            bindus = health.sixthHouseBindus,
            language = language
        )

        if (health.healthYogas.isNotEmpty()) {
            JyotishYogasCard(
                title = stringResource(StringKeyNative.LABEL_YOGAS_PRESENT),
                yogas = health.healthYogas,
                language = language
            )
        }
        // END NEW

        LongevityCard(health.longevityIndicator, language)

        VulnerableAreasCard(health.vulnerableAreas, language)

        if (health.healthConcerns.isNotEmpty()) {
            HealthConcernsCard(
                concerns = if (language == Language.NEPALI) health.healthConcernsNe else health.healthConcerns
            )
        }

        SummaryCard(
            summary = if (language == Language.NEPALI) health.summaryNe else health.summaryEn,
            color = AppTheme.LifeAreaHealth
        )
    }
}

@Composable
private fun ConstitutionCard(
    constitution: ConstitutionType,
    language: Language
) {
    val color = when (constitution) {
        ConstitutionType.STRONG -> AppTheme.SuccessColor
        ConstitutionType.MODERATE -> AppTheme.AccentGold
        ConstitutionType.SENSITIVE -> AppTheme.WarningColor
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(StringKeyDeepHealth.CONSTITUTION_TITLE),
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = if (language == Language.NEPALI) constitution.displayNameNe else constitution.displayName,
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
            Icon(
                imageVector = Icons.Outlined.HealthAndSafety,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun LongevityCard(
    longevity: LongevityIndicator,
    language: Language
) {
    val color = when (longevity) {
        LongevityIndicator.LONG -> AppTheme.SuccessColor
        LongevityIndicator.MEDIUM -> AppTheme.AccentGold
        LongevityIndicator.REQUIRES_CARE -> AppTheme.WarningColor
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_LONGEVITY_INDICATOR),
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = if (language == Language.NEPALI) longevity.displayNameNe else longevity.displayName,
                    fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                    fontWeight = FontWeight.Medium,
                    color = color
                )
            }
        }
    }
}

@Composable
private fun VulnerableAreasCard(areas: StringKeyNative, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_VULNERABLE_AREAS),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (language == Language.NEPALI) areas.ne else areas.en,
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                color = AppTheme.TextSecondary,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun HealthConcernsCard(concerns: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.WarningColor.copy(alpha = 0.08f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = AppTheme.WarningColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(StringKeyNative.LABEL_HEALTH_CONCERNS),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.WarningColor
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            concerns.forEach { concern ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("\u2022", color = AppTheme.WarningColor)
                    Text(
                        text = concern,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// WEALTH SECTION
// -----------------------------------------------------------------------------

@Composable
private fun NativeWealthSection(
    wealth: WealthAnalysis,
    language: Language
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeaderCard(
            title = stringResource(StringKeyNative.SECTION_WEALTH),
            icon = Icons.Outlined.AutoAwesome,
            color = AppTheme.LifeAreaFinance
        )

        StrengthIndicatorCard(
            title = stringResource(StringKeyNative.TITLE_WEALTH_POTENTIAL),
            strength = wealth.wealthPotential,
            language = language
        )

        // NEW: Core Jyotish Metrics
        if (wealth.jupiterAvastha != null) {
            JyotishAvasthaCard(
                planet = Planet.JUPITER,
                avastha = wealth.jupiterAvastha,
                language = language
            )
        }

        JyotishAshtakavargaCard(
            houseName = "2nd & 11th Houses",
            bindus = (wealth.secondHouseBindus + wealth.eleventhHouseBindus) / 2, // Average or show both
            language = language
        )

        if (wealth.wealthYogas.isNotEmpty()) {
            JyotishYogasCard(
                title = stringResource(StringKeyNative.LABEL_DHANA_YOGA_PRESENT),
                yogas = wealth.wealthYogas,
                language = language
            )
        } else if (wealth.dhanaYogaPresent) {
            DhanaYogaCard()
        }
        // END NEW

        WealthLordsCard(wealth, language)

        if (wealth.primarySources.isNotEmpty()) {
            WealthSourcesCard(
                sources = if (language == Language.NEPALI) wealth.primarySourcesNe else wealth.primarySources
            )
        }

        if (wealth.subdomains.isNotEmpty()) {
            SubdomainInsightsCard(
                title = "Money patterns",
                color = AppTheme.LifeAreaFinance,
                entries = wealth.subdomains.take(5).map { if (language == Language.NEPALI) it.nameNe to it.summaryNe else it.nameEn to it.summaryEn }
            )
        }

        SummaryCard(
            summary = if (language == Language.NEPALI) wealth.summaryNe else wealth.summaryEn,
            color = AppTheme.LifeAreaFinance
        )
    }
}

@Composable
private fun DhanaYogaCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.SuccessColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Star,
                contentDescription = null,
                tint = AppTheme.SuccessColor,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_DHANA_YOGA_PRESENT),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.SuccessColor
                )
                Text(
                    text = stringResource(StringKeyNative.WEALTH_DHANA_YOGA),
                    fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun WealthLordsCard(wealth: WealthAnalysis, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_WEALTH_LORDS),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyAnalysis.HOUSE_LORD_2),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = wealth.secondLord.displayName,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = getStrengthLabel(wealth.secondLordStrength, language),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = getStrengthColor(wealth.secondLordStrength)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyAnalysis.HOUSE_LORD_11),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = wealth.eleventhLord.displayName,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = getStrengthLabel(wealth.eleventhLordStrength, language),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = getStrengthColor(wealth.eleventhLordStrength)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Planet.JUPITER.getLocalizedName(language),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = "\u2643",
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = getStrengthLabel(wealth.jupiterStrength, language),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = getStrengthColor(wealth.jupiterStrength)
                    )
                }
            }
        }
    }
}

@Composable
private fun WealthSourcesCard(sources: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_PRIMARY_WEALTH_SOURCES),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            sources.forEach { source ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("\u2022", color = AppTheme.LifeAreaFinance)
                    Text(
                        text = source,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// EDUCATION SECTION
// -----------------------------------------------------------------------------

@Composable
private fun NativeEducationSection(
    education: EducationAnalysis,
    language: Language
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeaderCard(
            title = stringResource(StringKeyNative.SECTION_EDUCATION),
            icon = Icons.Outlined.School,
            color = AppTheme.AccentTeal
        )

        StrengthIndicatorCard(
            title = stringResource(StringKeyNative.TITLE_ACADEMIC_POTENTIAL),
            strength = education.academicPotential,
            language = language
        )

        // NEW: Core Jyotish Metrics
        if (education.mercuryAvastha != null) {
            JyotishAvasthaCard(
                planet = Planet.MERCURY,
                avastha = education.mercuryAvastha,
                language = language
            )
        }

        if (education.d24Ascendant != null) {
            JyotishVargaCard(
                vargaName = "Chaturvimshamsha (D-24)",
                ascendant = education.d24Ascendant.displayName,
                lord = education.d24Ascendant.ruler.displayName,
                language = language
            )
        }

        JyotishAshtakavargaCard(
            houseName = "5th House",
            bindus = education.fifthHouseBindus,
            language = language
        )

        if (education.educationYogas.isNotEmpty()) {
            JyotishYogasCard(
                title = stringResource(StringKeyNative.LABEL_YOGAS_PRESENT),
                yogas = education.educationYogas,
                language = language
            )
        }
        // END NEW

        MercuryStrengthCard(education.mercuryStrength, language)

        if (education.jupiterAspectOnEducation) {
            JupiterBlessingCard()
        }

        if (education.favorableSubjects.isNotEmpty()) {
            FavorableSubjectsCard(
                subjects = if (language == Language.NEPALI) education.favorableSubjectsNe else education.favorableSubjects
            )
        }

        SummaryCard(
            summary = if (language == Language.NEPALI) education.summaryNe else education.summaryEn,
            color = AppTheme.AccentTeal
        )
    }
}

@Composable
private fun MercuryStrengthCard(strength: StrengthLevel, language: Language) {
    val color = getStrengthColor(strength)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_MERCURY_STRENGTH),
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = getStrengthLabel(strength, language),
                    fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                    fontWeight = FontWeight.Medium,
                    color = color
                )
            }
            LinearProgressIndicator(
                progress = { strength.value / 5f },
                modifier = Modifier
                    .width(80.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)),
                color = color,
                trackColor = color.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun JupiterBlessingCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.SuccessColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Star,
                contentDescription = null,
                tint = AppTheme.SuccessColor,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_JUPITER_BLESSING),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.SuccessColor
                )
                Text(
                    text = stringResource(StringKeyNative.EDUCATION_JUPITER_ASPECT),
                    fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun FavorableSubjectsCard(subjects: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_FAVORABLE_SUBJECTS),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            subjects.forEach { subject ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("\u2022", color = AppTheme.AccentTeal)
                    Text(
                        text = subject,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// SPIRITUAL SECTION
// -----------------------------------------------------------------------------

@Composable
private fun NativeSpiritualSection(
    spiritual: SpiritualAnalysis,
    language: Language
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeaderCard(
            title = stringResource(StringKeyNative.SECTION_SPIRITUAL),
            icon = Icons.Outlined.Spa,
            color = AppTheme.LifeAreaSpiritual
        )

        StrengthIndicatorCard(
            title = stringResource(StringKeyNative.TITLE_SPIRITUAL_INCLINATION),
            strength = spiritual.spiritualInclination,
            language = language
        )

        // NEW: Core Jyotish Metrics
        JyotishAshtakavargaCard(
            houseName = "9th House",
            bindus = spiritual.ninthHouseBindus,
            language = language
        )

        if (spiritual.spiritualYogas.isNotEmpty()) {
            JyotishYogasCard(
                title = stringResource(StringKeyNative.LABEL_YOGAS_PRESENT),
                yogas = spiritual.spiritualYogas,
                language = language
            )
        }
        // END NEW

        SpiritualLordsCard(spiritual, language)

        if (spiritual.recommendedPractices.isNotEmpty()) {
            RecommendedPracticesCard(
                practices = if (language == Language.NEPALI) spiritual.recommendedPracticesNe else spiritual.recommendedPractices
            )
        }

        SummaryCard(
            summary = if (language == Language.NEPALI) spiritual.summaryNe else spiritual.summaryEn,
            color = AppTheme.LifeAreaSpiritual
        )
    }
}

@Composable
private fun SpiritualLordsCard(
    spiritual: SpiritualAnalysis,
    language: Language
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_SPIRITUAL_INDICATORS),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyAnalysis.HOUSE_LORD_9),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = spiritual.ninthLord.displayName,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyAnalysis.HOUSE_LORD_12),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = spiritual.twelfthLord.displayName,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Planet.JUPITER.getLocalizedName(language),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = getStrengthLabel(spiritual.jupiterStrength, language),
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        color = getStrengthColor(spiritual.jupiterStrength)
                    )
                }
            }

            spiritual.ketuPosition?.let { ketu ->
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = AppTheme.DividerColor)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = String.format(stringResource(StringKeyNative.LABEL_PLANETS_IN_HOUSE), ketu.house) + " (${ketu.sign.displayName})",
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.LifeAreaSpiritual
                    )
                }
            }
        }
    }
}

@Composable
private fun RecommendedPracticesCard(practices: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.LifeAreaSpiritual.copy(alpha = 0.08f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(StringKeyNative.LABEL_RECOMMENDED_PRACTICES),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.LifeAreaSpiritual
            )
            Spacer(modifier = Modifier.height(8.dp))
            practices.forEach { practice ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("\uD83D\uDE4F", fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12)
                    Text(
                        text = practice,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// SHARED COMPONENTS
// -----------------------------------------------------------------------------

@Composable
private fun SectionHeaderCard(title: String, icon: ImageVector, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = title,
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun StrengthIndicatorCard(title: String, strength: StrengthLevel, language: Language) {
    val color = getStrengthColor(strength)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = getStrengthLabel(strength, language),
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            LinearProgressIndicator(
                progress = { strength.value / 5f },
                modifier = Modifier
                    .width(100.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius)),
                color = color,
                trackColor = color.copy(alpha = 0.2f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun HouseLordCard(
    houseNumber: Int,
    lord: String,
    house: Int,
    dignity: PlanetaryDignity,
    language: Language
) {
    val dignityColor = when (dignity) {
        PlanetaryDignity.EXALTED -> AppTheme.SuccessColor
        PlanetaryDignity.MOOLATRIKONA,
        PlanetaryDignity.OWN_SIGN -> AppTheme.AccentTeal
        PlanetaryDignity.FRIEND_SIGN -> AppTheme.AccentGold
        PlanetaryDignity.NEUTRAL_SIGN -> AppTheme.TextSecondary
        PlanetaryDignity.ENEMY_SIGN -> AppTheme.WarningColor
        PlanetaryDignity.DEBILITATED -> AppTheme.ErrorColor
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = String.format(stringResource(StringKeyAnalysis.DIALOG_HOUSE_PLACEMENT), houseNumber),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyAnalysis.PANCHANGA_LORD),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = lord,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyNative.LABEL_IN_HOUSE),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = String.format(stringResource(StringKeyAnalysis.UI_IN_HOUSE_FMT), house),
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(StringKeyAnalysis.DIALOG_DIGNITY),
                        fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        text = if (language == Language.NEPALI) dignity.displayNameNe else dignity.displayName,
                        fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        fontWeight = FontWeight.Medium,
                        color = dignityColor
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanetsInHouseCard(houseNumber: Int, planets: List<String>, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = String.format(stringResource(StringKeyNative.LABEL_PLANETS_IN_HOUSE), houseNumber),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(planets) { planet ->
                    Surface(
                        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius),
                        color = color.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = planet,
                            fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.Medium,
                            color = color,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TraitCard(title: String, content: String, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun SummaryCard(summary: String, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.08f),
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(StringKeyNative.LABEL_OVERVIEW), // Summary -> Overview label
                    fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = summary,
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextSecondary,
                lineHeight = 22.sp
            )
        }
    }
}

// -----------------------------------------------------------------------------
// UTILITY FUNCTIONS
// -----------------------------------------------------------------------------

@Composable
private fun getStrengthColor(strength: StrengthLevel): Color {
    return when (strength) {
        StrengthLevel.EXCELLENT -> AppTheme.SuccessColor
        StrengthLevel.STRONG -> AppTheme.AccentTeal
        StrengthLevel.MODERATE -> AppTheme.AccentGold
        StrengthLevel.WEAK -> AppTheme.WarningColor
        StrengthLevel.AFFLICTED -> AppTheme.ErrorColor
    }
}

@Composable
private fun getStrengthLabel(strength: StrengthLevel, language: Language): String {
    return if (language == Language.NEPALI) strength.displayNameNe else strength.displayName
}

// -----------------------------------------------------------------------------
// LOADING / ERROR / EMPTY STATES
// -----------------------------------------------------------------------------

@Composable
private fun NativeLoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = AppTheme.AccentPrimary)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(StringKeyNative.LABEL_ANALYZING_CHART),
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun NativeErrorContent(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                tint = AppTheme.ErrorColor,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(StringKeyNative.LABEL_ANALYSIS_ERROR),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NativeEmptyContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(StringKeyNative.LABEL_NO_CHART_SELECTED),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(StringKeyNative.LABEL_SELECT_CHART_DESC),
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NativeInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(StringKeyNative.NATIVE_ANALYSIS_TITLE),
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S17,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_COMPREHENSIVE_DESC),
                    fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                    color = AppTheme.TextSecondary,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(StringKeyNative.REPORT_DISCLAIMER),
                    fontFamily = SpaceGroteskFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                    color = AppTheme.TextMuted,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(StringKey.BTN_OK), color = AppTheme.AccentPrimary)
            }
        },
        containerColor = AppTheme.CardBackground
    )
}





// -----------------------------------------------------------------------------
// CORE JYOTISH METRICS CARDS (NEW)
// -----------------------------------------------------------------------------

@Composable
private fun JyotishAvasthaCard(planet: Planet, avastha: com.astro.vajra.ephemeris.AvasthaCalculator.PlanetaryAvastha, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(StringKeyNative.LABEL_PLANETARY_AVASTHA),
                    fontFamily = CinzelDecorativeFamily,
                    fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            val baladi = avastha.baladiAvastha.name
            val jagradadi = avastha.jagradadiAvastha.name
            
            Text(
                text = "${planet.getLocalizedName(language)} is in $baladi (Age) and $jagradadi (Alertness) states.",
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                color = AppTheme.TextSecondary
            )
        }
    }
}

@Composable
private fun JyotishVargaCard(vargaName: String, ascendant: String, lord: String, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(StringKeyNative.LABEL_VARGA_ANALYSIS),
                    fontFamily = CinzelDecorativeFamily,
                    fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "$vargaName Ascendant is $ascendant, ruled by $lord.",
                fontFamily = PoppinsFontFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                color = AppTheme.TextSecondary
            )
        }
    }
}

@Composable
private fun JyotishAshtakavargaCard(houseName: String, bindus: Int, language: Language) {
    val strengthLabel = when {
        bindus >= 30 -> "Excellent"
        bindus >= 25 -> "Good"
        bindus >= 20 -> "Average"
        else -> "Weak"
    }
    val strengthColor = when {
        bindus >= 30 -> AppTheme.SuccessColor
        bindus >= 25 -> AppTheme.AccentTeal
        bindus >= 20 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(StringKeyNative.LABEL_ASHTAKAVARGA_BINDUS),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = "$houseName: $bindus points",
                    fontFamily = PoppinsFontFamily,
                    fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.TextPrimary
                )
            }
            Surface(
                shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.ElementCornerRadius),
                color = strengthColor.copy(alpha = 0.1f)
            ) {
                Text(
                    text = strengthLabel,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S10,
                    fontWeight = FontWeight.Bold,
                    color = strengthColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun JyotishYogasCard(title: String, yogas: List<com.astro.vajra.ephemeris.yoga.Yoga>, language: Language) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(com.astro.vajra.ui.theme.NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(com.astro.vajra.ui.theme.NeoVedicTokens.BorderWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontFamily = CinzelDecorativeFamily,
                fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            yogas.take(3).forEach { yoga ->
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        text = "• ${yoga.sanskritName}",
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.Medium,
                        color = if (yoga.isAuspicious) AppTheme.SuccessColor else AppTheme.WarningColor
                    )
                    Text(
                        text = yoga.effects,
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.astro.vajra.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextSecondary,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }
    }
}
