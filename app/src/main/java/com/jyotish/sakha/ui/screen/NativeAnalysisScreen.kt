package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDeepHealth
import com.jyotish.sakha.core.common.StringKeyNative
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.nativeanalysis.*
import com.jyotish.sakha.ephemeris.yoga.YogaLocalization
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.JyotishLabelTabs
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitLine
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.enumLabel
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.viewmodel.NativeAnalysisUiState
import com.jyotish.sakha.ui.viewmodel.NativeAnalysisViewModel
import com.jyotish.sakha.ui.viewmodel.NativeSection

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
            JyotishPageHeader(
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
            is NativeAnalysisUiState.Success -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(AppTheme.ScreenBackground)
            ) {
                // The tab strip used to be the list's first item, so it
                // scrolled away and the reader lost track of which section they
                // were in -- which is why every section repeated its own name
                // in a card underneath. Pinned, it answers that on its own.
                Spacer(modifier = Modifier.height(ScreenSpacing.ScreenTop))
                NativeTabSelector(
                    tabs = tabs,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    language = language
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = ScreenSpacing.CardGap,
                        bottom = ScreenSpacing.ScreenBottom
                    ),
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                ) {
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
    // These were KitCard pills that inverted to TextPrimary when selected, with
    // their own scroll-into-view effect — the app's tab row already does both,
    // in the accent every other screen's tabs use.
    JyotishLabelTabs(
        tabs = tabs.map { section ->
            if (language == Language.NEPALI) section.displayNameNe else section.displayName
        },
        selectedIndex = selectedTab,
        onTabSelected = onTabSelected
    )
}

@Composable
private fun NativeOverviewSection(result: NativeAnalysisResult, language: Language) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        OverallScoreCard(result.overallScore)

        KeySignsCard(result.characterAnalysis, language)

        // Moved directly under the signs: these three are the reader's map of
        // the tabs below, so they belong before the long prose cards.
        QuickInsightsRow(result, language)

        KeyStrengthsCard(result.keyStrengths, language)

        KeyChallengesCard(result.keyChallenges, language)

        NarrativeStyleCard(result.styleProfile, result.karmicDebt, language)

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

    KitCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(scoreColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${score.toInt()}",
                    style = JyotishTypeScale.PageTitle,
                    color = scoreColor
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            // The verdict word used to sit centred under the dial at S12, which
            // is where "अत्यन्त बलियो" broke in two. On its own column beside the
            // number it has the full card width and reads as the headline.
            Column(modifier = Modifier.weight(1f)) {
                KitFieldLabel(stringResource(StringKeyNative.LABEL_OVERVIEW))
                Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                Text(
                    text = getScoreDescription(score),
                    style = JyotishTypeScale.SectionTitle,
                    color = scoreColor
                )
                Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
                KitMeter(
                    fraction = (score / 100.0).toFloat().coerceIn(0f, 1f),
                    color = scoreColor
                )
            }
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
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyNative.LABEL_PLANETARY_INFLUENCE),
            badge = { KitIconBadge(icon = Icons.Outlined.Star, color = AppTheme.AccentGold) }
        )

        // Three equal columns rather than SpaceEvenly: with SpaceEvenly each
        // badge was measured at its own width, so the longest sign name pushed
        // the others out of alignment and wrapped under its dot.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
        ) {
            SignBadge(
                label = stringResource(StringKeyAnalysis.CHART_LAGNA),
                sign = character.ascendantSign.getLocalizedName(language),
                color = AppTheme.AccentPrimary,
                modifier = Modifier.weight(1f)
            )
            SignBadge(
                label = Planet.MOON.getLocalizedName(language),
                sign = character.moonSign.getLocalizedName(language),
                color = AppTheme.AccentTeal,
                modifier = Modifier.weight(1f)
            )
            SignBadge(
                label = Planet.SUN.getLocalizedName(language),
                sign = character.sunSign.getLocalizedName(language),
                color = AppTheme.AccentGold,
                modifier = Modifier.weight(1f)
            )
        }

        KitInnerDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            ElementFact(
                label = stringResource(StringKeyAnalysis.PANCHANGA_ELEMENT),
                value = if (language == Language.NEPALI) {
                    character.dominantElement.displayNameNe
                } else {
                    character.dominantElement.displayName
                },
                modifier = Modifier.weight(1f)
            )
            ElementFact(
                label = stringResource(StringKeyAnalysis.DIALOG_MOTION),
                value = if (language == Language.NEPALI) {
                    character.dominantModality.displayNameNe
                } else {
                    character.dominantModality.displayName
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ElementFact(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        KitFieldLabel(label)
        Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
        Text(
            text = value,
            style = JyotishTypeScale.DataValue,
            color = AppTheme.TextPrimary
        )
    }
}

@Composable
private fun SignBadge(
    label: String,
    sign: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            // A single initial, not `sign.take(3)`: three letters of a Devanagari
            // sign name overflowed the circle, and three Latin ones read as a
            // different sign ("Sag" for Sagittarius was the only honest one).
            Text(
                text = sign.trim().take(1),
                style = JyotishTypeScale.SectionTitle,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = AppTheme.TextMuted,
            textAlign = TextAlign.Center
        )
        Text(
            text = sign,
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun KeyStrengthsCard(
    strengths: List<TraitInfo>,
    language: Language
) {
    if (strengths.isEmpty()) return

    TraitListCard(
        title = stringResource(StringKeyNative.LABEL_STRENGTHS),
        icon = Icons.Outlined.TrendingUp,
        tone = AppTheme.SuccessColor,
        traits = strengths,
        language = language
    )
}

@Composable
private fun KeyChallengesCard(
    challenges: List<TraitInfo>,
    language: Language
) {
    if (challenges.isEmpty()) return

    TraitListCard(
        title = stringResource(StringKeyNative.LABEL_CHALLENGES),
        icon = Icons.Outlined.Lightbulb,
        tone = AppTheme.WarningColor,
        traits = challenges,
        language = language
    )
}

/**
 * Strengths and challenges were two copies of the same card. Each trait used to
 * be a SpaceBetween row with the attributed planet in a `softWrap = false` chip,
 * so a long trait squeezed the chip until "Jupiter" lost its tail. The planet is
 * now an overline above the sentence and the sentence owns the full width.
 */
@Composable
private fun TraitListCard(
    title: String,
    icon: ImageVector,
    tone: Color,
    traits: List<TraitInfo>,
    language: Language
) {
    KitCard {
        KitCardHeader(
            title = title,
            badge = { KitIconBadge(icon = icon, color = tone) }
        )

        traits.forEachIndexed { index, trait ->
            if (index > 0) KitInnerDivider()
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
                trait.planet?.let { planet ->
                    KitFieldLabel(planet.getLocalizedName(language), color = tone)
                }
                Text(
                    text = if (language == Language.NEPALI) trait.trait.ne else trait.trait.en,
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun QuickInsightsRow(result: NativeAnalysisResult, language: Language) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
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
    KitCard(
        modifier = modifier,
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Both lines were clamped to one line inside a third of the screen,
            // so "Relationships" and "अत्यन्त बलियो" were cut. Three tiles wrap
            // to two lines now and the row simply grows.
            Text(
                text = title,
                style = JyotishTypeScale.Meta,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
            Text(
                text = value,
                style = JyotishTypeScale.RowTitle,
                color = color,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NarrativeStyleCard(
    styleProfile: NarrativeStyleProfile,
    karmicDebt: KarmicDebtProfile,
    language: Language
) {
    KitCard {
        KitCardHeader(
            title = if (language == Language.NEPALI) "वर्णन शैली" else "Narrative style",
            meta = styleProfile.toneLabel
        )
        KitBody(styleProfile.toneDescription)
        KitInnerDivider()
        KitDataRow(
            label = if (language == Language.NEPALI) "कर्मिक ऋण सूचकांक" else "Karmic debt index",
            value = NativeVoice.digits(karmicDebt.index, language)
        )
        KitBody(karmicDebt.summary, color = AppTheme.TextMuted)
    }
}

@Composable
private fun TemporalPatternsCard(patterns: List<TemporalPattern>, language: Language) {
    KitCard {
        KitCardHeader(
            title = if (language == Language.NEPALI) "कालिक रूपक" else "Temporal patterns"
        )
        patterns.forEachIndexed { index, pattern ->
            if (index > 0) KitInnerDivider()
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
                Text(
                    text = if (language == Language.NEPALI && pattern.motifNe.isNotBlank()) pattern.motifNe else pattern.motif,
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
                KitBody(if (language == Language.NEPALI && pattern.summaryNe.isNotBlank()) pattern.summaryNe else pattern.summary)
            }
        }
    }
}

@Composable
private fun ContradictionsCard(items: List<ContradictionInsight>, language: Language) {
    KitCard {
        KitCardHeader(
            title = if (language == Language.NEPALI) "विरोधाभास र मूल्य" else "Contradictions and cost",
            badge = { KitIconBadge(icon = Icons.Outlined.Warning, color = AppTheme.WarningColor) }
        )
        items.forEach {
            // The tension and the way through it used to run together in one
            // bullet; the tension is the label and the path is the sentence.
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
                KitFieldLabel(it.tension, color = AppTheme.WarningColor)
                KitBody(it.growthPath)
            }
        }
    }
}

@Composable
private fun RoadmapCard(roadmap: LifeRoadmap, language: Language) {
    if (roadmap.corePattern.isBlank() && roadmap.growthMechanism.isBlank()) return
    KitCard {
        KitCardHeader(
            title = if (language == Language.NEPALI) "जीवन रोडम्याप" else "Life roadmap",
            meta = roadmap.currentTiming.takeIf { it.isNotBlank() },
            badge = { KitIconBadge(icon = Icons.Outlined.AutoAwesome, color = AppTheme.AccentPrimary) }
        )
        if (roadmap.corePattern.isNotBlank()) {
            KitBody(roadmap.corePattern)
        }
        // Each list was a single joined sentence prefixed with its own label,
        // which is exactly the shape that wraps badly. Label above, items below.
        RoadmapList(
            label = if (language == Language.NEPALI) "यसतर्फ झुक्नु" else "Lean into",
            items = roadmap.leanInto,
            tone = AppTheme.SuccessColor
        )
        RoadmapList(
            label = if (language == Language.NEPALI) "अर्को पक्दै गरेको" else "Ripening next",
            items = roadmap.ripeningNext,
            tone = AppTheme.AccentTeal
        )
    }
}

@Composable
private fun RoadmapList(label: String, items: List<String>, tone: Color) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        KitFieldLabel(label, color = tone)
        items.forEach { KitLine(text = it) }
    }
}

@Composable
private fun WhatNotToForceCard(items: List<String>, language: Language) {
    KitCard {
        KitCardHeader(
            title = if (language == Language.NEPALI) "अहिले जबरजस्ती नगर्नु" else "What not to force now"
        )
        items.forEach { KitLine(text = it) }
    }
}

@Composable
private fun PlanetRegulationCard(items: List<PlanetRegulation>, language: Language) {
    KitCard {
        KitCardHeader(
            title = if (language == Language.NEPALI) "ग्रह नियमन" else "Planet regulation"
        )
        items.forEachIndexed { index, item ->
            if (index > 0) KitInnerDivider()
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
                KitFieldLabel(item.planet.getLocalizedName(language), color = AppTheme.AccentPrimary)
                KitBody(item.risk, color = AppTheme.TextPrimary)
                KitLine(text = item.corrective)
            }
        }
    }
}

@Composable
private fun SubdomainInsightsCard(title: String, color: Color, entries: List<Pair<String, String>>) {
    KitCard {
        KitCardHeader(title = title)
        entries.forEachIndexed { index, entry ->
            if (index > 0) KitInnerDivider()
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
                Text(
                    text = entry.first,
                    style = JyotishTypeScale.RowTitle,
                    color = color
                )
                KitBody(entry.second)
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
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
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

        TemperamentCard(character.temperamentProfile, language)

        SummaryCard(
            summary = if (language == Language.NEPALI) character.summaryNe else character.summaryEn,
            color = AppTheme.AccentPrimary
        )
    }
}

/**
 * How the chart actually behaves: thinking, feeling, duty, attachment,
 * ambition, and where it goes wrong.
 *
 * The calculator has been working this out for every chart and then throwing
 * it away -- six of the eight fields reached no screen at all, and the other
 * two only leaked into a summary sentence. It is the most concrete writing the
 * engine produces, so it gets a card.
 */
@Composable
private fun TemperamentCard(profile: TemperamentProfile, language: Language) {
    val rows = listOf(
        (if (language == Language.NEPALI) "सोच्ने तरिका" else "How you think") to profile.cognitiveStyle,
        (if (language == Language.NEPALI) "भावनाको नियमन" else "How feeling settles") to profile.emotionalRegulation,
        (if (language == Language.NEPALI) "कर्तव्य र चाहना" else "Duty and desire") to profile.dutyVsDesireConflict,
        (if (language == Language.NEPALI) "जोडिने ढाँचा" else "How you attach") to profile.relationalAttachmentPattern,
        (if (language == Language.NEPALI) "महत्त्वाकांक्षा" else "Ambition") to profile.ambitionStyle,
        (if (language == Language.NEPALI) "आध्यात्मिक दिशा" else "Spiritual direction") to profile.spiritualOrientation
    ).filter { it.second.isNotBlank() }
    if (rows.isEmpty()) return

    KitCard {
        KitCardHeader(title = if (language == Language.NEPALI) "स्वभाव" else "Temperament")
        rows.forEachIndexed { index, (label, body) ->
            if (index > 0) KitInnerDivider()
            KitFieldLabel(label)
            KitBody(body)
        }
        if (profile.shadowExpression.isNotBlank()) {
            KitInnerDivider()
            KitFieldLabel(
                if (language == Language.NEPALI) "छायाँ" else "Shadow",
                color = AppTheme.AccentGold
            )
            KitBody(profile.shadowExpression)
        }
        if (profile.integratedExpression.isNotBlank()) {
            KitInnerDivider()
            KitFieldLabel(
                if (language == Language.NEPALI) "उत्कृष्ट रूप" else "At its best",
                color = AppTheme.AccentTeal
            )
            KitBody(profile.integratedExpression)
        }
    }
}

@Composable
private fun PersonalityStrengthCard(strength: StrengthLevel, language: Language) {
    // Was a hand-copied StrengthIndicatorCard with a narrower bar and a
    // different font; there is no reason for the two to disagree.
    StrengthIndicatorCard(
        title = stringResource(StringKeyNative.LABEL_PERSONALITY_FOUNDATION),
        strength = strength,
        language = language
    )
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
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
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
    NativeListCard(
        title = stringResource(StringKeyNative.LABEL_FAVORABLE_CAREER_FIELDS),
        items = fields,
        tone = color
    )
}

@Composable
private fun CareerIndicatorsCard(
    indicators: List<StringKeyNative>,
    language: Language
) {
    NativeListCard(
        title = stringResource(StringKeyNative.LABEL_CAREER_INDICATORS),
        items = indicators.map { if (language == Language.NEPALI) it.ne else it.en },
        tone = AppTheme.LifeAreaCareer
    )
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
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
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

    NativeVerdictCard(
        label = stringResource(StringKeyNative.LABEL_MARRIAGE_TIMING),
        value = if (language == Language.NEPALI) timing.displayNameNe else timing.displayName,
        tone = color,
        icon = Icons.Outlined.Favorite
    )
}

@Composable
private fun VenusStrengthCard(strength: StrengthLevel, language: Language) {
    StrengthIndicatorCard(
        title = stringResource(StringKeyNative.LABEL_VENUS_STRENGTH),
        strength = strength,
        language = language
    )
}

@Composable
private fun SpouseNatureCard(nature: String) {
    if (nature.isBlank()) return

    TraitCard(
        title = stringResource(StringKeyNative.LABEL_SPOUSE_NATURE),
        content = nature,
        color = AppTheme.LifeAreaLove
    )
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
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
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

    NativeVerdictCard(
        label = stringResource(StringKeyDeepHealth.CONSTITUTION_TITLE),
        value = if (language == Language.NEPALI) constitution.displayNameNe else constitution.displayName,
        tone = color,
        icon = Icons.Outlined.HealthAndSafety
    )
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

    NativeVerdictCard(
        label = stringResource(StringKeyNative.LABEL_LONGEVITY_INDICATOR),
        value = if (language == Language.NEPALI) longevity.displayNameNe else longevity.displayName,
        tone = color,
        background = AppTheme.CardBackground
    )
}

@Composable
private fun VulnerableAreasCard(areas: StringKeyNative, language: Language) {
    // The body was S12 with a 20sp line height, the smallest prose on the
    // screen, for the one paragraph people read most carefully.
    TraitCard(
        title = stringResource(StringKeyNative.LABEL_VULNERABLE_AREAS),
        content = if (language == Language.NEPALI) areas.ne else areas.en,
        color = AppTheme.TextPrimary
    )
}

@Composable
private fun HealthConcernsCard(concerns: List<String>) {
    NativeListCard(
        title = stringResource(StringKeyNative.LABEL_HEALTH_CONCERNS),
        items = concerns,
        tone = AppTheme.WarningColor,
        icon = Icons.Outlined.Warning
    )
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
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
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
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyNative.LABEL_DHANA_YOGA_PRESENT),
            badge = { KitIconBadge(icon = Icons.Outlined.Star, color = AppTheme.SuccessColor) }
        )
        KitBody(stringResource(StringKeyNative.WEALTH_DHANA_YOGA))
    }
}

@Composable
private fun WealthLordsCard(wealth: WealthAnalysis, language: Language) {
    KitCard {
        KitCardHeader(title = stringResource(StringKeyNative.LABEL_WEALTH_LORDS))
        // Three SpaceEvenly columns each carried a planet name over a strength
        // word inside a third of the screen, so both wrapped; and the third
        // column printed the Jupiter glyph U+2643, which Poppins has no cover
        // for, so Android fell back and drew something else entirely.
        LordStrengthRow(
            label = stringResource(StringKeyAnalysis.HOUSE_LORD_2),
            planet = wealth.secondLord.getLocalizedName(language),
            strength = wealth.secondLordStrength,
            language = language
        )
        KitInnerDivider()
        LordStrengthRow(
            label = stringResource(StringKeyAnalysis.HOUSE_LORD_11),
            planet = wealth.eleventhLord.getLocalizedName(language),
            strength = wealth.eleventhLordStrength,
            language = language
        )
        KitInnerDivider()
        LordStrengthRow(
            label = Planet.JUPITER.getLocalizedName(language),
            planet = null,
            strength = wealth.jupiterStrength,
            language = language
        )
    }
}

@Composable
private fun WealthSourcesCard(sources: List<String>) {
    NativeListCard(
        title = stringResource(StringKeyNative.LABEL_PRIMARY_WEALTH_SOURCES),
        items = sources,
        tone = AppTheme.LifeAreaFinance
    )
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
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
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
    StrengthIndicatorCard(
        title = stringResource(StringKeyNative.LABEL_MERCURY_STRENGTH),
        strength = strength,
        language = language
    )
}

@Composable
private fun JupiterBlessingCard() {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyNative.LABEL_JUPITER_BLESSING),
            badge = { KitIconBadge(icon = Icons.Outlined.Star, color = AppTheme.SuccessColor) }
        )
        KitBody(stringResource(StringKeyNative.EDUCATION_JUPITER_ASPECT))
    }
}

@Composable
private fun FavorableSubjectsCard(subjects: List<String>) {
    NativeListCard(
        title = stringResource(StringKeyNative.LABEL_FAVORABLE_SUBJECTS),
        items = subjects,
        tone = AppTheme.AccentTeal
    )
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
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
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
    KitCard {
        KitCardHeader(title = stringResource(StringKeyNative.LABEL_SPIRITUAL_INDICATORS))
        KitDataRow(
            label = stringResource(StringKeyAnalysis.HOUSE_LORD_9),
            value = spiritual.ninthLord.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.HOUSE_LORD_12),
            value = spiritual.twelfthLord.getLocalizedName(language)
        )
        KitInnerDivider()
        LordStrengthRow(
            label = Planet.JUPITER.getLocalizedName(language),
            planet = null,
            strength = spiritual.jupiterStrength,
            language = language
        )
        spiritual.ketuPosition?.let { ketu ->
            KitInnerDivider()
            // Was a centred line that reused the "Planets in house %d" string
            // for a single planet and printed the sign name in English only.
            KitDataRow(
                label = Planet.KETU.getLocalizedName(language),
                value = String.format(
                    stringResource(StringKeyAnalysis.UI_IN_HOUSE_FMT),
                    ketu.house
                ) + " \u00B7 " + ketu.sign.getLocalizedName(language),
                valueColor = AppTheme.LifeAreaSpiritual
            )
        }
    }
}

@Composable
private fun RecommendedPracticesCard(practices: List<String>) {
    NativeListCard(
        title = stringResource(StringKeyNative.LABEL_RECOMMENDED_PRACTICES),
        items = practices,
        tone = AppTheme.LifeAreaSpiritual,
        icon = Icons.Outlined.Spa
    )
}

// -----------------------------------------------------------------------------
// SHARED COMPONENTS
// -----------------------------------------------------------------------------

// The section banner that used to sit here is gone. It was a tinted card
// carrying an icon and the name of the section -- which is the label on the
// tab the reader had just pressed to get here, restated one line below it in a
// second colour. The tab strip is pinned now, so it stays on screen and says it
// once.

/**
 * Strength readout. The label and the verdict used to share a SpaceBetween row
 * with a fixed 100dp bar, which left the verdict about half the card wide; the
 * bar now sits on its own line and spans the card.
 */
@Composable
private fun StrengthIndicatorCard(title: String, strength: StrengthLevel, language: Language) {
    val color = getStrengthColor(strength)
    KitCard {
        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
            KitFieldLabel(title)
            Text(
                text = getStrengthLabel(strength, language),
                style = JyotishTypeScale.DisplayTitle,
                color = color
            )
        }
        KitMeter(
            fraction = (strength.value / 5f).coerceIn(0f, 1f),
            color = color
        )
    }
}

/**
 * One fact and its verdict. The label sits above the verdict instead of beside
 * it: in the old SpaceBetween row the verdict shared its line with a 32dp icon
 * and "ढिलो विवाह" broke across two lines inside a half-empty card.
 */
@Composable
private fun NativeVerdictCard(
    label: String,
    value: String,
    tone: Color,
    icon: ImageVector? = null,
    background: Color = tone.copy(alpha = 0.07f),
    detail: String? = null
) {
    KitCard(background = background) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                KitFieldLabel(label)
                Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                Text(
                    text = value,
                    style = JyotishTypeScale.DisplayTitle,
                    color = tone
                )
            }
            if (icon != null) {
                Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))
                KitIconBadge(icon = icon, color = tone)
            }
        }
        if (detail != null) {
            KitBody(detail)
        }
    }
}

/**
 * Title over a bulleted list — the shape a dozen cards on this screen repeated
 * by hand, each with its own bullet glyph, its own S12 body and no hanging
 * indent, so a wrapped line started under the bullet rather than under the text.
 */
@Composable
private fun NativeListCard(
    title: String,
    items: List<String>,
    tone: Color,
    icon: ImageVector? = null
) {
    if (items.isEmpty()) return
    // The `background` parameter is gone with the rest of the washes: a card in
    // this app is paper, and the colour rides on the phrase inside it.
    KitCard {
        if (icon != null) {
            KitCardHeader(
                title = title,
                badge = { KitIconBadge(icon = icon, color = tone) }
            )
        } else {
            KitCardHeader(title = title)
        }
        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            items.forEach { KitLine(text = it) }
        }
    }
}

/** A lord, its house and how strong it is, stacked so nothing is squeezed. */
@Composable
private fun LordStrengthRow(
    label: String,
    planet: String?,
    strength: StrengthLevel,
    language: Language
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        KitFieldLabel(label)
        if (planet != null) {
            Text(
                text = planet,
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary
            )
        }
        StatusLine(
            label = getStrengthLabel(strength, language),
            color = getStrengthColor(strength)
        )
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

    KitCard {
        KitCardHeader(
            title = String.format(
                stringResource(StringKeyAnalysis.DIALOG_HOUSE_PLACEMENT),
                houseNumber
            ),
            status = {
                StatusLine(
                    label = if (language == Language.NEPALI) dignity.displayNameNe else dignity.displayName,
                    color = dignityColor
                )
            }
        )
        // Three SpaceEvenly columns put the dignity word in a third of the card,
        // where "Moolatrikona" and "नीच" alike broke; label-left value-right rows
        // give each value the width it needs and stack cleanly.
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PANCHANGA_LORD),
            value = lord
        )
        KitDataRow(
            label = stringResource(StringKeyNative.LABEL_IN_HOUSE),
            value = String.format(stringResource(StringKeyAnalysis.UI_IN_HOUSE_FMT), house)
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.DIALOG_DIGNITY),
            value = if (language == Language.NEPALI) dignity.displayNameNe else dignity.displayName,
            valueColor = dignityColor
        )
    }
}

@Composable
private fun PlanetsInHouseCard(houseNumber: Int, planets: List<String>, color: Color) {
    KitCard {
        KitCardHeader(
            title = String.format(
                stringResource(StringKeyNative.LABEL_PLANETS_IN_HOUSE),
                houseNumber
            )
        )
        // A LazyRow with no scroll affordance hid the fourth and fifth planet
        // off the card edge; the chips wrap onto a second line instead.
        ChipFlowRow {
            planets.forEach { planet ->
                Surface(
                    shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
                    color = color.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(
                        JyotishTokens.HairlineWidth,
                        color.copy(alpha = 0.3f)
                    )
                ) {
                    Text(
                        text = planet,
                        style = JyotishTypeScale.Meta,
                        color = color,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TraitCard(title: String, content: String, color: Color) {
    KitCard {
        Text(
            text = title,
            style = JyotishTypeScale.SectionTitle,
            color = color
        )
        KitBody(content)
    }
}

@Composable
private fun SummaryCard(summary: String, color: Color) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyNative.LABEL_OVERVIEW),
            badge = { KitIconBadge(icon = Icons.Outlined.Psychology, color = color) }
        )
        KitBody(summary, color = AppTheme.TextPrimary)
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
        CalculatingState(label = stringResource(StringKeyNative.LABEL_ANALYZING_CHART))
    }
}

@Composable
private fun NativeErrorContent(message: String, modifier: Modifier = Modifier) {
    NativeStateMessage(
        modifier = modifier,
        icon = Icons.Outlined.Warning,
        iconTint = AppTheme.ErrorColor,
        title = stringResource(StringKeyNative.LABEL_ANALYSIS_ERROR),
        body = message
    )
}

@Composable
private fun NativeEmptyContent(modifier: Modifier = Modifier) {
    NativeStateMessage(
        modifier = modifier,
        icon = Icons.Outlined.Person,
        iconTint = AppTheme.TextMuted,
        title = stringResource(StringKeyNative.LABEL_NO_CHART_SELECTED),
        body = stringResource(StringKeyNative.LABEL_SELECT_CHART_DESC)
    )
}

/** Shared full-screen message. Both states were the same block twice over. */
@Composable
private fun NativeStateMessage(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap),
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = title,
                style = JyotishTypeScale.DisplayTitle,
                color = AppTheme.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = JyotishTypeScale.DataValue,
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
            // The title was clamped to one line, which cut the Nepali heading
            // in a dialog that has the whole screen width to spend.
            Text(
                text = stringResource(StringKeyNative.NATIVE_ANALYSIS_TITLE),
                style = JyotishTypeScale.DisplayTitle,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)) {
                KitBody(stringResource(StringKeyNative.LABEL_COMPREHENSIVE_DESC))
                Text(
                    text = stringResource(StringKeyNative.REPORT_DISCLAIMER),
                    style = JyotishTypeScale.Meta,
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
        containerColor = AppTheme.CardBackground,
        shape = RoundedCornerShape(JyotishTokens.CardCornerRadius)
    )
}





// -----------------------------------------------------------------------------
// CORE JYOTISH METRICS CARDS (NEW)
// -----------------------------------------------------------------------------

@Composable
private fun JyotishAvasthaCard(
    planet: Planet,
    avastha: com.jyotish.sakha.ephemeris.AvasthaCalculator.PlanetaryAvastha,
    language: Language
) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyNative.LABEL_PLANETARY_AVASTHA),
            meta = planet.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.Psychology, color = AppTheme.AccentPrimary) }
        )
        // Was one English sentence with the raw enum names spliced in
        // ("is in BALA (Age) and JAGRAD (Alertness) states"). Two labelled
        // rows read in either language and never run past the card.
        KitDataRow(
            label = if (language == Language.NEPALI) "बाल्यादि" else "Baladi",
            value = enumLabel(avastha.baladiAvastha.name)
        )
        KitDataRow(
            label = if (language == Language.NEPALI) "जाग्रदादि" else "Jagradadi",
            value = enumLabel(avastha.jagradadiAvastha.name)
        )
    }
}

@Composable
private fun JyotishVargaCard(vargaName: String, ascendant: String, lord: String, language: Language) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyNative.LABEL_VARGA_ANALYSIS),
            meta = vargaName,
            badge = { KitIconBadge(icon = Icons.Outlined.AutoAwesome, color = AppTheme.AccentGold) }
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.CHART_LAGNA),
            value = ascendant
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PANCHANGA_LORD),
            value = lord
        )
    }
}

@Composable
private fun JyotishAshtakavargaCard(houseName: String, bindus: Int, language: Language) {
    // The verdict was four hardcoded English words in a `softWrap = false`
    // chip. The strength keys already exist in both languages.
    val strengthKey = when {
        bindus >= 30 -> StringKeyNative.STRENGTH_EXCELLENT
        bindus >= 25 -> StringKeyNative.STRENGTH_STRONG
        bindus >= 20 -> StringKeyNative.STRENGTH_MODERATE
        else -> StringKeyNative.STRENGTH_WEAK
    }
    val strengthColor = when {
        bindus >= 30 -> AppTheme.SuccessColor
        bindus >= 25 -> AppTheme.AccentTeal
        bindus >= 20 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyNative.LABEL_ASHTAKAVARGA_BINDUS),
            meta = houseName,
            status = {
                StatusLine(
                    label = stringResource(strengthKey),
                    color = strengthColor,
                    detail = bindus.toString()
                )
            },
            trailing = {
                KitBadge(text = bindus.toString(), color = strengthColor)
            }
        )
        // A house can hold at most 56 bindus in the sarvashtakavarga.
        KitMeter(
            fraction = (bindus / 56f).coerceIn(0f, 1f),
            color = strengthColor
        )
    }
}

@Composable
private fun JyotishYogasCard(
    title: String,
    yogas: List<com.jyotish.sakha.ephemeris.yoga.Yoga>,
    language: Language
) {
    KitCard {
        KitCardHeader(title = title, meta = yogas.size.toString())
        yogas.take(3).forEachIndexed { index, yoga ->
            if (index > 0) KitInnerDivider()
            val tone = if (yoga.isAuspicious) AppTheme.SuccessColor else AppTheme.WarningColor
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
                // `sanskritName` is stored in Devanagari, so printing it raw put
                // Nepali script in front of an English reader. The Yogas screen
                // goes through YogaLocalization for exactly this reason; the
                // effects paragraph carries a key too and was being read
                // straight off the model in English.
                Text(
                    text = YogaLocalization.getLocalizedYogaName(yoga, language),
                    style = JyotishTypeScale.RowTitle,
                    color = tone
                )
                // The effects paragraph used to be indented 12dp under a bullet
                // and set at S12; it is the substance of the card.
                KitBody(YogaLocalization.getLocalizedYogaEffects(yoga, language))
            }
        }
    }
}
