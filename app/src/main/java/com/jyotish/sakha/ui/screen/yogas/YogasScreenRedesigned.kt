package com.jyotish.sakha.ui.screen.yogas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyYogaExpanded
import com.jyotish.sakha.core.common.StringKeyYogasUi
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.KemadrumaYogaCalculator
import com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator
import com.jyotish.sakha.ephemeris.VipareetaRajaYogaCalculator
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.ephemeris.yoga.YogaAnalysis
import com.jyotish.sakha.ephemeris.yoga.YogaCategory
import com.jyotish.sakha.ephemeris.yoga.YogaLocalization
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.viewmodel.AsyncAnalysisState
import com.jyotish.sakha.ui.viewmodel.ChartAnalysisCacheViewModel
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.FilterOption
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.components.common.JyotishFilterBar
import com.jyotish.sakha.ui.components.common.JyotishFilterSheet
import com.jyotish.sakha.ui.components.common.JyotishFilteredEmptyState
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitDisclosureCard
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitGlyphChip
import com.jyotish.sakha.ui.components.common.KitGroup
import com.jyotish.sakha.ui.components.common.KitGroupRow
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitLine
import com.jyotish.sakha.ui.components.common.KitMetricRow
import com.jyotish.sakha.ui.components.common.KitStat
import com.jyotish.sakha.ui.components.common.KitStatStrip
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale

/**
 * The Yogas screen.
 *
 * What was here before was a screen assembled out of one-off parts: a gradient
 * circle nobody else in the app had, three tinted tiles held to a common
 * height by `IntrinsicSize.Min`, two `LinearProgressIndicator`s where every
 * other screen draws a [KitMeter], four nested `Surface`s per expanded card,
 * and a horizontally scrolling row of category pills whose later entries could
 * only be reached by a drag that fought the vertical scroll.
 *
 * It is now the same three parts every analysis screen in this app is made of
 * — a page header, a summary card, and a list of [KitDisclosureCard]s — so
 * changing how a finding looks is one edit in `CardKit`, not one edit here and
 * another in Doshas and another in Remedies.
 *
 * Two content decisions carried over from the redesign brief:
 *
 * - The card leads with what the yoga *means* and hides the apparatus. The
 *   strength percentage, the houses and the cancellation factors are all still
 *   there; they are simply below the sentence that tells you why you care.
 * - The Devanagari `sanskritName` is gone from the subtitle. It was printed
 *   verbatim under an English title, so an English reader got a line of script
 *   they could not read and a Nepali reader got the title twice. The Roman
 *   classical name now appears inside the expansion, and only when it differs
 *   from the title being shown.
 */
@Composable
fun YogasScreenRedesigned(
    chart: VedicChart?,
    onBack: () -> Unit,
    onNavigateToDetailedYoga: (Yoga) -> Unit = {}
) {
    var showInfo by remember { mutableStateOf(false) }

    if (showInfo) {
        YogasInfoDialog(onDismiss = { showInfo = false })
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            JyotishPageHeader(
                title = stringResource(StringKey.FEATURE_YOGAS),
                subtitle = chart?.birthData?.name.orEmpty(),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfo = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKey.YOGA_ABOUT_TITLE),
                            tint = AppTheme.TextPrimary
                        )
                    }
                }
            )
        }
    ) { padding ->
        YogasContent(
            chart = chart,
            modifier = Modifier.padding(padding),
            onNavigateToDetailedYoga = onNavigateToDetailedYoga
        )
    }
}

/**
 * The yogas themselves, without a scaffold around them.
 *
 * This exists because there were two of these screens. `YogasTabContent` in
 * the chart-detail tabs was an 810-line copy of this file with its own summary
 * card, its own filter chips, its own strength badge and its own idea of what
 * a yoga card looks like — so a fix here landed in one of the two places a
 * reader could see a yoga and not the other. The tab is now a call to this.
 */
@Composable
fun YogasContent(
    chart: VedicChart?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = screenContentPadding(top = ScreenSpacing.ScreenTop),
    onNavigateToDetailedYoga: (Yoga) -> Unit = {},
    cacheViewModel: ChartAnalysisCacheViewModel = hiltViewModel()
) {
    val language = currentLanguage()
    var selectedCategory by rememberSaveable { mutableStateOf<YogaCategory?>(null) }
    var expandedYogaKeys by rememberSaveable { mutableStateOf(setOf<String>()) }
    var filterOpen by remember { mutableStateOf(false) }

    val ayanamsa by cacheViewModel.ayanamsa.collectAsStateWithLifecycle()
    val yogasState by cacheViewModel.yogasState.collectAsStateWithLifecycle()
    val expectedKey = remember(chart, ayanamsa) { chart?.let { cacheViewModel.chartKey(it) } }

    LaunchedEffect(expectedKey) {
        cacheViewModel.loadYogas(chart)
    }

    val cachedYogaAnalysis = remember(expectedKey) {
        chart?.let { cacheViewModel.peekYogas(it) }
    }
    val matchingSuccess = (yogasState as? AsyncAnalysisState.Success)?.takeIf { it.key == expectedKey }
    val matchingError = (yogasState as? AsyncAnalysisState.Error)?.takeIf { it.key == expectedKey }
    val yogaAnalysis = matchingSuccess?.data ?: cachedYogaAnalysis
    val isLoading = chart != null && yogaAnalysis == null && matchingError == null

    if (isLoading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.ScreenBackground),
            contentAlignment = Alignment.Center
        ) {
            CalculatingState(label = stringResource(StringKeyDosha.SCREEN_CALCULATING))
        }
        return
    }

    val categoryStats = remember(yogaAnalysis) {
        yogaAnalysis?.allYogas?.groupingBy { it.category }?.eachCount().orEmpty()
    }

    val filteredYogas = remember(yogaAnalysis, selectedCategory) {
        val all = yogaAnalysis?.allYogas.orEmpty()
        val scoped = selectedCategory?.let { category -> all.filter { it.category == category } } ?: all
        scoped.sortedByDescending { it.strengthPercentage }
    }

    if (chart == null || yogaAnalysis == null || yogaAnalysis.allYogas.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(AppTheme.ScreenBackground),
            contentAlignment = Alignment.Center
        ) {
            JyotishEmptyState(
                title = stringResource(StringKey.YOGA_NO_YOGAS_FOUND),
                subtitle = stringResource(StringKey.YOGA_NO_CHART_MESSAGE),
                icon = Icons.Outlined.AutoAwesome
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "summary") {
            YogaSummaryCard(analysis = yogaAnalysis)
        }

        item(key = "filter") {
            // Ten categories used to sit here as pills on a rail. The bar
            // states the current scope in words and hands the choice to a
            // sheet, which is also the only place a Nepali category name and
            // its count both fit on one line.
            SectionLabel(
                title = stringResource(StringKey.YOGA_FILTER_BY_CATEGORY),
                count = filteredYogas.size
            )
            JyotishFilterBar(
                summary = selectedCategory?.getLocalizedName(language)
                    ?: stringResource(StringKeyYogasUi.YOGAS_SORTED_BY_STRENGTH),
                active = selectedCategory != null,
                onOpenFilters = { filterOpen = true }
            )
        }

        if (filteredYogas.isEmpty()) {
            item(key = "filtered_empty") { JyotishFilteredEmptyState() }
        }

        items(
            count = filteredYogas.size,
            key = { index ->
                val yoga = filteredYogas[index]
                "yoga_${index}_${yoga.name}_${yoga.category}"
            }
        ) { index ->
            val yoga = filteredYogas[index]
            val yogaKey = "${index}_${yoga.name}_${yoga.category}"

            YogaCard(
                yoga = yoga,
                expanded = yogaKey in expandedYogaKeys,
                onToggle = {
                    expandedYogaKeys = if (yogaKey in expandedYogaKeys) {
                        expandedYogaKeys - yogaKey
                    } else {
                        expandedYogaKeys + yogaKey
                    }
                },
                onViewDeepAnalysis = { onNavigateToDetailedYoga(yoga) }
            )
        }
    }

    if (filterOpen) {
        JyotishFilterSheet(
            title = stringResource(StringKeyYogasUi.YOGAS_CATEGORY),
            options = YogaCategory.entries
                .filter { categoryStats.containsKey(it) }
                .map { category ->
                    FilterOption(
                        value = category,
                        label = category.getLocalizedName(language),
                        count = categoryStats[category],
                        icon = getCategoryIcon(category),
                        tint = getCategoryColor(category)
                    )
                },
            selected = selectedCategory,
            onSelect = {
                selectedCategory = it
                filterOpen = false
            },
            onDismiss = { filterOpen = false },
            allCount = yogaAnalysis.allYogas.size
        )
    }
}

// ---------------------------------------------------------------------------
// Summary
// ---------------------------------------------------------------------------

/**
 * Four facts about the chart's yogas, in one card the height of a thumb.
 *
 * The old card was three tinted tiles, a nested card holding a progress bar,
 * and a pill — four containers deep inside a container, for three numbers and
 * a percentage.
 */
@Composable
private fun YogaSummaryCard(analysis: YogaAnalysis) {
    val language = currentLanguage()
    val strengthColor = getStrengthColor(analysis.overallYogaStrength)

    KitCard {
        KitCardHeader(
            title = stringResource(StringKey.YOGA_ANALYSIS_SUMMARY),
            meta = stringResource(StringKey.YOGA_SUBTITLE),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.AutoAwesome,
                    color = AppTheme.AccentGold,
                    emphasized = true
                )
            }
        )

        KitStatStrip(
            stats = listOf(
                KitStat(
                    value = analysis.allYogas.size.toString(),
                    label = stringResource(StringKey.YOGA_TOTAL),
                    color = AppTheme.AccentPrimary
                ),
                KitStat(
                    value = analysis.allYogas.count { it.isAuspicious }.toString(),
                    label = stringResource(StringKey.YOGA_AUSPICIOUS),
                    color = AppTheme.SuccessColor
                ),
                KitStat(
                    value = analysis.allYogas.count { !it.isAuspicious }.toString(),
                    label = stringResource(StringKey.YOGA_CHALLENGING),
                    color = AppTheme.WarningColor
                )
            )
        )

        KitInnerDivider()

        KitMetricRow(
            label = stringResource(StringKey.YOGA_OVERALL_STRENGTH),
            value = "${analysis.overallYogaStrength.toInt()}%",
            fraction = (analysis.overallYogaStrength / 100.0).toFloat(),
            color = strengthColor
        )

        KitDataRow(
            label = stringResource(StringKey.YOGA_DOMINANT_CATEGORY),
            value = analysis.dominantYogaCategory.getLocalizedName(language),
            valueColor = getCategoryColor(analysis.dominantYogaCategory)
        )
    }
}

// ---------------------------------------------------------------------------
// One yoga
// ---------------------------------------------------------------------------

@Composable
private fun YogaCard(
    yoga: Yoga,
    expanded: Boolean,
    onToggle: () -> Unit,
    onViewDeepAnalysis: () -> Unit
) {
    val language = currentLanguage()
    val categoryColor = getCategoryColor(yoga.category)
    val strengthColor = getStrengthColor(yoga.strengthPercentage)
    val title = YogaLocalization.getLocalizedYogaName(yoga, language)
    val effects = YogaLocalization.getLocalizedYogaEffects(yoga, language)
    val description = YogaLocalization.getLocalizedYogaDescription(yoga, language)

    KitDisclosureCard(
        title = title,
        expanded = expanded,
        onToggle = onToggle,
        meta = yoga.category.getLocalizedName(language),
        badge = {
            KitIconBadge(icon = getCategoryIcon(yoga.category), color = categoryColor)
        },
        status = {
            StatusLine(
                label = yoga.strength.getLocalizedName(language),
                color = strengthColor,
                detail = "${yoga.strengthPercentage.toInt()}%"
            )
        },
        summary = {
            // The one line you get without tapping says what the combination
            // does to a life, not which lords aspect which house.
            Text(
                text = description.ifBlank { effects },
                style = JyotishTypeScale.Body,
                color = AppTheme.TextSecondary,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    ) {
        if (effects.isNotBlank() && effects != description) {
            KitBody(text = effects, color = AppTheme.TextPrimary)
        }

        if (yoga.planets.isNotEmpty()) {
            YogaDetailSection(label = stringResource(StringKey.YOGA_PLANETS_INVOLVED)) {
                ChipFlowRow {
                    yoga.planets.forEach { planet ->
                        KitGlyphChip(
                            glyph = planet.symbol,
                            label = planet.getLocalizedName(language),
                            color = AppTheme.getPlanetColor(planet)
                        )
                    }
                }
            }
        }

        if (yoga.houses.isNotEmpty()) {
            // Houses used to print as "2H, 11H", which tells a reader who
            // already knows what the 2nd house is exactly what they already
            // knew. Each house now carries what it governs.
            YogaDetailSection(label = stringResource(StringKeyYogasUi.YOGAS_HOUSES)) {
                KitGroup(background = AppTheme.CardBackgroundElevated) {
                    yoga.houses.forEachIndexed { index, house ->
                        KitGroupRow(first = index == 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                KitBadge(
                                    text = house.toString(),
                                    color = categoryColor,
                                    size = HouseBadgeSize
                                )
                                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
                                Text(
                                    text = YogaLocalization.getLocalizedHouseSignifications(house, language),
                                    style = JyotishTypeScale.Meta,
                                    color = AppTheme.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        KitMetricRow(
            label = stringResource(StringKey.YOGA_STRENGTH_LABEL),
            value = yoga.strength.getLocalizedName(language),
            fraction = (yoga.strengthPercentage / 100.0).toFloat(),
            color = strengthColor
        )

        if (yoga.activationPeriod.isNotBlank()) {
            KitDataRow(
                label = stringResource(StringKeyYogasUi.YOGAS_ACTIVATION),
                value = yoga.activationPeriod
            )
        }

        // In English the localized title is already the Roman name, so this
        // row would only repeat it; in Nepali the title is Devanagari and the
        // classical name is the useful extra.
        if (yoga.name.isNotBlank() && !yoga.name.equals(title, ignoreCase = true)) {
            KitDataRow(
                label = stringResource(StringKeyYogasUi.YOGAS_CLASSICAL_NAME),
                value = yoga.name
            )
        }

        if (yoga.cancellationFactors.isNotEmpty()) {
            YogaDetailSection(
                label = stringResource(StringKey.YOGA_CANCELLATION_FACTORS),
                labelColor = AppTheme.WarningColor
            ) {
                KitGroup(background = AppTheme.CardBackgroundElevated) {
                    yoga.cancellationFactors.forEachIndexed { index, factor ->
                        KitGroupRow(first = index == 0) {
                            Text(
                                text = factor,
                                style = JyotishTypeScale.Meta,
                                color = AppTheme.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        yoga.detailedResult?.let { result ->
            DeepAnalysisRow(result = result, onOpen = onViewDeepAnalysis)
        }
    }
}

private val HouseBadgeSize = 28.dp

/** A labelled block inside an expanded card. */
@Composable
private fun YogaDetailSection(
    label: String,
    labelColor: Color = AppTheme.TextMuted,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        KitFieldLabel(text = label, color = labelColor)
        content()
    }
}

/**
 * The link into the per-yoga deep analysis.
 *
 * It used to be a bordered surface holding a header row with its own tappable
 * "View More" text, inside a card that was already tappable — two targets a
 * thumb apart doing different things. It is one row now, and the whole row is
 * the target.
 */
@Composable
private fun DeepAnalysisRow(result: Any, onOpen: () -> Unit) {
    val language = currentLanguage()
    val summary = when (result) {
        is KemadrumaYogaCalculator.KemadrumaAnalysis ->
            stringResource(StringKeyAnalysis.YOGA_STATUS_FMT, result.effectiveStatus.getLocalizedName(language))

        is PanchMahapurushaYogaCalculator.MahapurushaYoga ->
            stringResource(
                StringKeyAnalysis.YOGA_STATUS_FMT,
                stringResource(
                    if (result.isExalted) StringKeyAnalysis.YOGA_DIGNITY_EXALTED
                    else StringKeyAnalysis.YOGA_DIGNITY_OWN_SIGN
                )
            )

        is VipareetaRajaYogaCalculator.VipareetaYoga ->
            stringResource(
                StringKeyAnalysis.YOGA_STATUS_FMT,
                StringResources.get(result.activationStatus.key, language)
            )

        else -> stringResource(StringKeyYogaExpanded.EFFECT_GENERIC_GOOD)
    }

    KitGroup(background = AppTheme.CardBackgroundElevated) {
        KitGroupRow(first = true, onClick = onOpen) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(JyotishTokens.IconRow)
                )
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKeyAnalysis.YOGA_DEEP_ANALYSIS),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = summary,
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(JyotishTokens.IconRow)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// About
// ---------------------------------------------------------------------------

@Composable
private fun YogasInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.CardBackground,
        title = {
            Text(
                text = stringResource(StringKey.YOGA_ABOUT_TITLE),
                style = JyotishTypeScale.SectionTitle,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
            ) {
                KitBody(text = stringResource(StringKey.YOGA_ABOUT_DESCRIPTION))
                KitFieldLabel(text = stringResource(StringKey.YOGA_CATEGORIES_TITLE))
                KitLine(text = stringResource(StringKey.YOGA_CATEGORY_RAJA_DESC))
                KitLine(text = stringResource(StringKey.YOGA_CATEGORY_DHANA_DESC))
                KitLine(text = stringResource(StringKey.YOGA_CATEGORY_MAHAPURUSHA_DESC))
                KitLine(text = stringResource(StringKey.YOGA_CATEGORY_NEGATIVE_DESC))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKey.YOGA_GOT_IT),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.AccentGold
                )
            }
        }
    )
}

// ---------------------------------------------------------------------------
// Category and strength vocabulary
// ---------------------------------------------------------------------------

@Composable
internal fun getCategoryColor(category: YogaCategory): Color {
    val theme = AppTheme.current
    return when (category) {
        YogaCategory.RAJA_YOGA -> theme.AccentGold
        YogaCategory.DHANA_YOGA -> theme.LifeAreaFinance
        YogaCategory.MAHAPURUSHA_YOGA -> theme.LifeAreaSpiritual
        YogaCategory.NABHASA_YOGA -> theme.AccentTeal
        YogaCategory.CHANDRA_YOGA -> theme.LifeAreaLove
        YogaCategory.SOLAR_YOGA -> theme.PlanetSun
        YogaCategory.NEGATIVE_YOGA -> theme.ErrorColor
        YogaCategory.SPECIAL_YOGA -> theme.AccentPrimary
        YogaCategory.BHAVA_YOGA -> theme.AccentPrimary
        YogaCategory.CONJUNCTION_YOGA -> theme.AccentTeal
    }
}

internal fun getCategoryIcon(category: YogaCategory): ImageVector = when (category) {
    YogaCategory.RAJA_YOGA -> Icons.Outlined.WorkspacePremium
    YogaCategory.DHANA_YOGA -> Icons.Outlined.Diamond
    YogaCategory.MAHAPURUSHA_YOGA -> Icons.Outlined.Psychology
    YogaCategory.NABHASA_YOGA -> Icons.Outlined.AutoAwesome
    YogaCategory.CHANDRA_YOGA -> Icons.Outlined.NightsStay
    YogaCategory.SOLAR_YOGA -> Icons.Outlined.LightMode
    YogaCategory.NEGATIVE_YOGA -> Icons.Outlined.Info
    YogaCategory.SPECIAL_YOGA -> Icons.Outlined.MilitaryTech
    YogaCategory.BHAVA_YOGA -> Icons.Outlined.Home
    YogaCategory.CONJUNCTION_YOGA -> Icons.Outlined.Hub
}

@Composable
internal fun getStrengthColor(strength: Double): Color {
    val theme = AppTheme.current
    return when {
        strength >= 80 -> theme.SuccessColor
        strength >= 60 -> theme.AccentTeal
        strength >= 40 -> theme.AccentGold
        strength >= 20 -> theme.WarningColor
        else -> theme.ErrorColor
    }
}
