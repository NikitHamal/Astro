package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.ShodashvargaCalculator
import com.jyotish.sakha.ephemeris.ShodashvargaCalculator.PlanetShodashvargaStrength
import com.jyotish.sakha.ephemeris.ShodashvargaCalculator.ShodashvargaAnalysis
import com.jyotish.sakha.ephemeris.ShodashvargaCalculator.StrengthGrade
import com.jyotish.sakha.ephemeris.ShodashvargaCalculator.VargaDignity
import com.jyotish.sakha.ephemeris.ShodashvargaCalculator.VargaType
import com.jyotish.sakha.ephemeris.ShodashvargaCalculator.VargottamaInfo
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicChoicePill
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shodashvarga strength — hand-redesigned.
 *
 * The screen it replaces had four structural problems.
 *
 * 1. Every tab was emitted as a single `item { }` inside a `LazyColumn`, so the
 *    list virtualised nothing at all: the Varga Positions tab composed a
 *    sixteen-row table, a full interpretation and four metric blocks in one
 *    measure pass. Here each tab is a `LazyListScope` extension that emits many
 *    items, so scrolling is incremental.
 * 2. Numbers were typeset with `String.format("%.2f", …)`, which pins them to
 *    Western digits even when the app is in Nepali. Everything now goes through
 *    `Double.localized(precision)` / `Int.localized()`.
 * 3. The average strength was drawn as a 160dp ring with the number set inside
 *    it — the one place in the layout where text cannot grow. It is now a
 *    labelled meter row: label and value share a line, the bar sits underneath.
 * 4. Verdict words sat in `maxLines = 1, softWrap = false` chips on the same row
 *    as a planet name, which is exactly the Saturn/"Moderate" wrap the owner
 *    reported. Verdicts are now `StatusLine`s on their own row.
 *
 * Data the old screen computed and then never showed is restored: the
 * Saptavarga (7-varga) bala, the overall recommendations, the per-varga dignity
 * points, each varga's division number and life domain, and the full five-grade
 * strength distribution (it previously folded Average away and merged Weak with
 * Very Weak).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShodashvargaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.SHODASHVARGA_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = LocalLanguage.current
    val errorString = stringResource(StringKeyDosha.SHODASHVARGA_CALCULATION_ERROR)

    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedPlanet by rememberSaveable { mutableStateOf<String?>(null) }
    var isCalculating by remember { mutableStateOf(true) }
    var failure by remember { mutableStateOf<String?>(null) }
    var analysis by remember { mutableStateOf<ShodashvargaAnalysis?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        TabItem(title = stringResource(StringKeyDosha.SHADBALA_OVERVIEW)),
        TabItem(title = stringResource(StringKeyUIExtra.SHO_TAB_PLANETS)),
        TabItem(title = stringResource(StringKeyDosha.VIMSOPAKA_BALA)),
        TabItem(title = stringResource(StringKeyDosha.VARGOTTAMA_TITLE))
    )

    // The old screen swallowed the exception in an empty catch block and left
    // the user staring at a bare red line with no way to try again.
    LaunchedEffect(chart, attempt) {
        isCalculating = true
        failure = null
        analysis = null
        val computed = withContext(Dispatchers.Default) {
            runCatching { ShodashvargaCalculator.analyzeShodashvarga(chart) }
        }
        computed
            .onSuccess { analysis = it }
            .onFailure { failure = it.message ?: errorString }
        isCalculating = false
    }

    if (showInfoDialog) {
        ShoInfoDialog(language = language, onDismiss = { showInfoDialog = false })
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.SHODASHVARGA_TITLE),
                subtitle = chart.birthData.name,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyDosha.SHODASHVARGA_ABOUT),
                            tint = AppTheme.TextPrimary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val current = analysis
            when {
                isCalculating -> CalculatingState(
                    label = stringResource(StringKey.DASHA_CALCULATING)
                )

                failure != null -> ShoErrorBlock(
                    message = failure ?: errorString,
                    onRetry = { attempt += 1 }
                )

                current == null -> ShoErrorBlock(
                    message = errorString,
                    onRetry = { attempt += 1 }
                )

                else -> {
                    ModernPillTabRow(
                        tabs = tabs,
                        selectedIndex = selectedTab,
                        onTabSelected = { selectedTab = it },
                        modifier = Modifier.padding(vertical = ScreenSpacing.ScreenTop)
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = screenContentPadding(top = ScreenSpacing.HairGap),
                        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                    ) {
                        when (selectedTab) {
                            0 -> shoOverviewTab(current, language)
                            1 -> shoPlanetsTab(
                                analysis = current,
                                selectedPlanet = selectedPlanet,
                                onSelectPlanet = { planet ->
                                    selectedPlanet = if (selectedPlanet == planet.name) null else planet.name
                                },
                                language = language
                            )
                            2 -> shoVimsopakaTab(current, language)
                            else -> shoVargottamaTab(current, language)
                        }

                        item(key = "reference") {
                            KitNote(
                                text = stringResource(StringKeyUIExtra.SHO_REFERENCE),
                                icon = Icons.Outlined.MenuBook
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-height failure state. The screen previously had no retry path at all:
 * a single failed calculation left the tab bar hidden for the whole session.
 */
@Composable
private fun ShoErrorBlock(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Insights,
            contentDescription = null,
            tint = AppTheme.TextMuted,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Text(
            text = stringResource(StringKey.ERROR_SOMETHING_WRONG),
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S24,
            lineHeight = NeoVedicFontSizes.S30,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = message,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            colors = ButtonDefaults.buttonColors(containerColor = AppTheme.AccentPrimary),
            modifier = Modifier.heightIn(min = 52.dp)
        ) {
            Text(
                text = stringResource(StringKey.BTN_RETRY),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                color = AppTheme.ButtonText
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Shared vocabulary
// ---------------------------------------------------------------------------

/**
 * A card with an icon badge, a freely-wrapping title and an optional verdict
 * line underneath it. Replaces the `Card` + hand-built `Row` that the old
 * screen repeated fourteen times, each with its own padding and border.
 */
@Composable
private fun ShoCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    meta: String? = null,
    status: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    KitCard {
        KitCardHeader(
            title = title,
            meta = meta,
            badge = { KitIconBadge(icon = icon, color = tint) },
            status = status
        )
        content()
    }
}

/**
 * Label and value on one line, bar underneath.
 *
 * The old screen put its numbers inside the graphic — a 160dp ring, a 60dp-wide
 * column, a proportional bar segment. A number set inside a fixed shape has
 * nowhere to grow when the system font scale rises or when Devanagari digits
 * replace Latin ones. Here the number is ordinary text with its own column, so
 * it wraps or ellipsises never — it simply takes the width it needs.
 */
@Composable
private fun ShoMeterRow(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))
            Text(
                text = valueText,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = color,
                textAlign = TextAlign.End
            )
        }
        KitMeter(fraction = fraction.coerceIn(0f, 1f), color = color)
    }
}



private fun LazyListScope.shoSection(
    key: String,
    titleKey: StringKeyInterface,
    count: Int? = null
) {
    item(key = key) {
        SectionLabel(
            title = stringResource(titleKey),
            count = count,
            modifier = Modifier.padding(top = ScreenSpacing.TightGap)
        )
    }
}

// ---------------------------------------------------------------------------
// Number and label formatting
// ---------------------------------------------------------------------------

/**
 * "8.42 / 16", in Devanagari digits when the app is in Nepali.
 *
 * Every score on the old screen went through `String.format("%.2f", …)`, so a
 * Nepali reader saw Nepali labels wrapped around Latin numerals.
 */
@Composable
private fun shoScore(value: Double, max: Int): String =
    value.localized(precision = 2) + " / " + max.localized()

@Composable
private fun shoGradeName(grade: StrengthGrade): String = stringResource(
    when (grade) {
        StrengthGrade.EXCELLENT -> StringKeyDosha.STRENGTH_EXCELLENT
        StrengthGrade.GOOD -> StringKeyDosha.STRENGTH_GOOD
        StrengthGrade.AVERAGE -> StringKeyDosha.STRENGTH_AVERAGE
        StrengthGrade.WEAK -> StringKeyDosha.STRENGTH_WEAK
        StrengthGrade.VERY_WEAK -> StringKeyDosha.STRENGTH_VERY_WEAK
    }
)

@Composable
private fun shoGradeColor(grade: StrengthGrade): Color = when (grade) {
    StrengthGrade.EXCELLENT -> AppTheme.SuccessColor
    StrengthGrade.GOOD -> com.jyotish.sakha.ui.theme.SuccessDark
    StrengthGrade.AVERAGE -> AppTheme.AccentPrimary
    StrengthGrade.WEAK -> AppTheme.WarningColor
    StrengthGrade.VERY_WEAK -> AppTheme.ErrorColor
}

@Composable
private fun shoBalaColor(bala: Double): Color = when {
    bala >= 15.0 -> AppTheme.SuccessColor
    bala >= 12.0 -> com.jyotish.sakha.ui.theme.SuccessDark
    bala >= 9.0 -> AppTheme.AccentPrimary
    bala >= 6.0 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

@Composable
private fun shoDignityName(dignity: VargaDignity): String = stringResource(
    when (dignity) {
        VargaDignity.EXALTED -> StringKeyDosha.DIGNITY_EXALTED
        VargaDignity.MOOLATRIKONA -> StringKeyDosha.DIGNITY_MOOLATRIKONA
        VargaDignity.OWN_SIGN -> StringKeyDosha.DIGNITY_OWN_SIGN
        VargaDignity.GREAT_FRIEND -> StringKeyDosha.DIGNITY_GREAT_FRIEND
        VargaDignity.FRIEND -> StringKeyDosha.DIGNITY_FRIEND
        VargaDignity.NEUTRAL -> StringKeyDosha.DIGNITY_NEUTRAL
        VargaDignity.ENEMY -> StringKeyDosha.DIGNITY_ENEMY
        VargaDignity.GREAT_ENEMY -> StringKeyDosha.DIGNITY_GREAT_ENEMY
        VargaDignity.DEBILITATED -> StringKeyDosha.DIGNITY_DEBILITATED
    }
)

@Composable
private fun shoDignityColor(dignity: VargaDignity): Color = when (dignity) {
    VargaDignity.EXALTED -> AppTheme.SuccessColor
    VargaDignity.MOOLATRIKONA -> com.jyotish.sakha.ui.theme.SuccessDark
    VargaDignity.OWN_SIGN -> AppTheme.AccentPrimary
    VargaDignity.GREAT_FRIEND -> com.jyotish.sakha.ui.theme.SuccessDark
    VargaDignity.FRIEND -> com.jyotish.sakha.ui.theme.SuccessDark
    VargaDignity.NEUTRAL -> AppTheme.TextMuted
    VargaDignity.ENEMY -> AppTheme.WarningColor
    VargaDignity.GREAT_ENEMY -> com.jyotish.sakha.ui.theme.WarningDark
    VargaDignity.DEBILITATED -> AppTheme.ErrorColor
}

/**
 * "D9", used as the badge on a varga card.
 *
 * The old screen printed `vargaType.name` — the raw enum constant, so the table
 * read "D9_NAVAMSA", "D60_SHASHTIAMSHA" in a 60dp-wide column. The division
 * number is the badge; the localized name is the card title.
 */
@Composable
private fun shoDivisionBadge(vargaType: VargaType): String = "D" + vargaType.division.localized()

// ---------------------------------------------------------------------------
// Overview
// ---------------------------------------------------------------------------

/** The grade bands the calculator itself uses, applied to an averaged score. */
private fun shoGradeForBala(bala: Double): StrengthGrade = when {
    bala >= StrengthGrade.EXCELLENT.minPoints -> StrengthGrade.EXCELLENT
    bala >= StrengthGrade.GOOD.minPoints -> StrengthGrade.GOOD
    bala >= StrengthGrade.AVERAGE.minPoints -> StrengthGrade.AVERAGE
    bala >= StrengthGrade.WEAK.minPoints -> StrengthGrade.WEAK
    else -> StrengthGrade.VERY_WEAK
}

/**
 * One planet, one score, one verdict — the unit the ranking list and the
 * strongest/weakest pair are both built from.
 *
 * The old screen laid the strongest and weakest planets out as two
 * `Modifier.weight(1f)` cards in a `Row`. Because a Nepali planet name is
 * longer than its English counterpart, and because "Strongest Planet" wraps to
 * two lines in a half-width card while "Weakest Planet" does not, the pair grew
 * to different heights and the border of the shorter one stopped short. Each is
 * now full width.
 */
@Composable
private fun ShoPlanetScoreCard(
    planet: Planet,
    strength: PlanetShodashvargaStrength?,
    language: Language,
    meta: String? = null
) {
    val bala = strength?.shodashvargaBala ?: 0.0
    val tone = shoBalaColor(bala)
    val verdict: (@Composable () -> Unit)? = if (strength != null) {
        {
            StatusLine(
                label = shoGradeName(strength.strengthGrade),
                color = shoGradeColor(strength.strengthGrade)
            )
        }
    } else {
        null
    }

    KitCard {
        KitCardHeader(
            title = planet.getLocalizedName(language),
            meta = meta,
            badge = { KitBadge(text = planet.localizedAbbr(), color = tone) },
            status = verdict
        )
        if (strength != null) {
            ShoMeterRow(
                label = stringResource(StringKeyDosha.SHODASHVARGA_BALA),
                valueText = shoScore(bala, 16),
                fraction = (bala / 16.0).toFloat(),
                color = tone
            )
            if (strength.vargottamaCount > 0) {
                KitNote(
                    text = stringResource(
                        StringKeyUIExtra.SHO_VARGOTTAMA_IN_CHARTS,
                        strength.vargottamaCount.localized()
                    ),
                    icon = Icons.Filled.Star,
                    tone = AppTheme.AccentGold
                )
            }
        }
    }
}

private fun LazyListScope.shoOverviewTab(
    analysis: ShodashvargaAnalysis,
    language: Language
) {
    val assessment = analysis.overallAssessment
    val average = assessment.averageStrength
    val ranked = analysis.planetStrengths.entries.sortedByDescending { it.value.shodashvargaBala }
    val total = assessment.strengthDistribution.size.coerceAtLeast(1)

    item(key = "overall") {
        val tone = shoBalaColor(average)
        ShoCard(
            title = stringResource(StringKeyUIExtra.SHO_OVERALL_STRENGTH),
            icon = Icons.Outlined.Insights,
            tint = tone,
            meta = stringResource(StringKeyDosha.SHODASHVARGA_SUBTITLE),
            status = {
                StatusLine(
                    label = shoGradeName(shoGradeForBala(average)),
                    color = tone
                )
            }
        ) {
            ShoMeterRow(
                label = stringResource(StringKeyDosha.AVERAGE_STRENGTH),
                valueText = shoScore(average, 16),
                fraction = (average / 16.0).toFloat(),
                color = tone
            )
            KitNote(text = stringResource(StringKeyUIExtra.SHO_ALL_SIXTEEN))
        }
    }

    // The old distribution row showed three badges and dropped Average
    // entirely, folding Weak and Very Weak together. All five bands are here.
    shoSection(key = "sec_distribution", titleKey = StringKeyUIExtra.SHO_DISTRIBUTION)

    item(key = "distribution") {
        KitCard {
            StrengthGrade.entries.forEach { grade ->
                val count = assessment.strengthDistribution.count { it.value == grade }
                ShoMeterRow(
                    label = shoGradeName(grade),
                    valueText = count.localized(),
                    fraction = count.toFloat() / total.toFloat(),
                    color = shoGradeColor(grade)
                )
            }
        }
    }

    val strongest = assessment.strongestPlanet
    val weakest = assessment.weakestPlanet
    if (strongest != null || weakest != null) {
        shoSection(key = "sec_extremes", titleKey = StringKeyUIExtra.SHO_STRENGTH_SUMMARY)
    }

    if (strongest != null) {
        item(key = "strongest") {
            ShoPlanetScoreCard(
                planet = strongest,
                strength = analysis.planetStrengths[strongest],
                language = language,
                meta = stringResource(StringKeyDosha.STRONGEST_PLANET)
            )
        }
    }

    if (weakest != null) {
        item(key = "weakest") {
            ShoPlanetScoreCard(
                planet = weakest,
                strength = analysis.planetStrengths[weakest],
                language = language,
                meta = stringResource(StringKeyDosha.WEAKEST_PLANET)
            )
        }
    }

    if (assessment.keyInsights.isNotEmpty()) {
        item(key = "insights") {
            ShoCard(
                title = stringResource(StringKeyDosha.KEY_INSIGHTS),
                icon = Icons.Outlined.Lightbulb,
                tint = AppTheme.AccentGold
            ) {
                assessment.keyInsights.forEach { insight ->
                    KitBullet(text = insight)
                }
            }
        }
    }

    // Never rendered before: the calculator produced these and the screen
    // dropped them on the floor.
    if (assessment.recommendations.isNotEmpty()) {
        item(key = "recommendations") {
            ShoCard(
                title = stringResource(StringKeyDosha.SCREEN_RECOMMENDATIONS),
                icon = Icons.Outlined.TipsAndUpdates,
                tint = AppTheme.AccentTeal
            ) {
                assessment.recommendations.forEach { line ->
                    KitBullet(text = line)
                }
            }
        }
    }

    shoSection(
        key = "sec_ranking",
        titleKey = StringKeyUIExtra.SHO_PLANET_RANKING,
        count = ranked.size
    )

    items(
        count = ranked.size,
        key = { index -> "rank_" + ranked[index].key.name }
    ) { index ->
        val entry = ranked[index]
        ShoPlanetScoreCard(
            planet = entry.key,
            strength = entry.value,
            language = language
        )
    }
}

// ---------------------------------------------------------------------------
// Planets — the sixteen divisional positions of one planet
// ---------------------------------------------------------------------------

/**
 * The planet picker.
 *
 * It used to be a `LazyRow` nested inside the vertical `LazyColumn`. A lazy row
 * inside a lazy column measures with unbounded width, which meant the row
 * silently kept all nine chips composed and the last two sat off-screen with no
 * indication they existed. A `ChipFlowRow` wraps instead, so every planet is
 * visible without horizontal scrolling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShoPlanetChips(
    planets: List<Planet>,
    selected: Planet?,
    onSelect: (Planet) -> Unit,
    language: Language
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitFieldLabel(text = stringResource(StringKeyUIExtra.SHO_SELECT_PLANET))
        ChipFlowRow {
            planets.forEach { planet ->
                val tone = AppTheme.getPlanetColor(planet)
                NeoVedicChoicePill(
                    selected = selected == planet,
                    onClick = { onSelect(planet) },
                    label = {
                        Text(
                            text = planet.getLocalizedName(language),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = NeoVedicFontSizes.S13
                        )
                    },
                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tone.copy(alpha = 0.16f),
                        selectedLabelColor = tone,
                        containerColor = AppTheme.ChipBackground,
                        labelColor = AppTheme.TextSecondary
                    )
                )
            }
        }
    }
}

/**
 * One divisional chart's verdict for the selected planet.
 *
 * The row this replaces crammed the raw enum name into a 60dp column, the sign
 * into a weighted column and the dignity into a `softWrap = false` chip on the
 * same line — so "Moolatrikona" in English, and every dignity in Nepali, either
 * ran past its own chip or pushed the sign into an ellipsis. Each value now has
 * its own row and wraps freely. The division number and life domain, which the
 * table never showed, are the badge and the subtitle.
 */
@Composable
private fun ShoVargaCard(
    vargaType: VargaType,
    position: ShodashvargaCalculator.VargaPosition,
    language: Language
) {
    val tone = shoDignityColor(position.dignity)
    val vargottama: (@Composable () -> Unit)? = if (position.isVargottama) {
        {
            StatusLine(
                label = stringResource(StringKeyUIExtra.SHO_VARGOTTAMA_FLAG),
                color = AppTheme.AccentGold
            )
        }
    } else {
        null
    }

    KitCard(
        border = if (position.isVargottama) {
            AppTheme.AccentGold.copy(alpha = 0.4f)
        } else {
            AppTheme.BorderColor
        }
    ) {
        KitCardHeader(
            title = vargaType.getLocalizedName(language),
            meta = vargaType.getLocalizedDomain(language),
            badge = { KitBadge(text = shoDivisionBadge(vargaType), color = tone) },
            status = vargottama
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.SHO_SIGN),
            value = position.sign.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.SHO_DIGNITY),
            value = shoDignityName(position.dignity),
            valueColor = tone
        )
        ShoMeterRow(
            label = stringResource(StringKeyUIExtra.SHO_DIGNITY_POINTS),
            valueText = position.dignityPoints.localized(precision = 1) + " / " + (4).localized(),
            fraction = (position.dignityPoints / 4.0).toFloat(),
            color = tone
        )
    }
}

private fun LazyListScope.shoPlanetsTab(
    analysis: ShodashvargaAnalysis,
    selectedPlanet: String?,
    onSelectPlanet: (Planet) -> Unit,
    language: Language
) {
    val planets = analysis.planetStrengths.keys.toList()
    val resolved = planets.firstOrNull { it.name == selectedPlanet }
        ?: analysis.planetStrengths.entries.maxByOrNull { it.value.shodashvargaBala }?.key
    val strength = resolved?.let { analysis.planetStrengths[it] }

    item(key = "planet_chips") {
        ShoPlanetChips(
            planets = planets,
            selected = resolved,
            onSelect = onSelectPlanet,
            language = language
        )
    }

    if (resolved == null || strength == null) {
        item(key = "planet_none") {
            KitCard {
                KitNote(text = stringResource(StringKeyDosha.SHODASHVARGA_CALCULATION_ERROR))
            }
        }
        return
    }

    item(key = "planet_summary_" + resolved.name) {
        val tone = shoBalaColor(strength.shodashvargaBala)
        KitCard {
            KitCardHeader(
                title = resolved.getLocalizedName(language),
                meta = stringResource(StringKeyDosha.SHODASHVARGA_SUBTITLE),
                badge = { KitBadge(text = resolved.localizedAbbr(), color = tone) },
                status = {
                    StatusLine(
                        label = shoGradeName(strength.strengthGrade),
                        color = shoGradeColor(strength.strengthGrade)
                    )
                }
            )
            // Four cumulative scales, not the two the old header found room for.
            // Saptavarga was computed on every recomposition and never drawn.
            ShoMeterRow(
                label = stringResource(StringKeyDosha.SHODASHVARGA_BALA),
                valueText = shoScore(strength.shodashvargaBala, 16),
                fraction = (strength.shodashvargaBala / 16.0).toFloat(),
                color = tone
            )
            KitInnerDivider()
            ShoMeterRow(
                label = stringResource(StringKeyDosha.SHADVARGA_BALA),
                valueText = shoScore(strength.shadvargaBala, 6),
                fraction = (strength.shadvargaBala / 6.0).toFloat(),
                color = AppTheme.TextSecondary
            )
            ShoMeterRow(
                label = stringResource(StringKeyDosha.SAPTAVARGA_BALA),
                valueText = shoScore(strength.saptavargaBala, 7),
                fraction = (strength.saptavargaBala / 7.0).toFloat(),
                color = AppTheme.TextSecondary
            )
            ShoMeterRow(
                label = stringResource(StringKeyDosha.DASHAVARGA_BALA),
                valueText = shoScore(strength.dashavargaBala, 10),
                fraction = (strength.dashavargaBala / 10.0).toFloat(),
                color = AppTheme.TextSecondary
            )
            if (strength.vargottamaCount > 0) {
                KitNote(
                    text = stringResource(
                        StringKeyUIExtra.SHO_VARGOTTAMA_IN_CHARTS,
                        strength.vargottamaCount.localized()
                    ),
                    icon = Icons.Filled.Star,
                    tone = AppTheme.AccentGold
                )
            }
        }
    }

    if (strength.interpretation.isNotBlank()) {
        item(key = "planet_reading_" + resolved.name) {
            ShoCard(
                title = stringResource(StringKeyDosha.SHADBALA_INTERPRETATION),
                icon = Icons.Outlined.AutoAwesome,
                tint = AppTheme.AccentPrimary
            ) {
                KitBody(text = strength.interpretation)
            }
        }
    }

    val positions = VargaType.entries.mapNotNull { vargaType ->
        strength.vargaPositions[vargaType]?.let { vargaType to it }
    }

    shoSection(
        key = "sec_vargas",
        titleKey = StringKeyDosha.VARGA_POSITIONS,
        count = positions.size
    )

    items(
        count = positions.size,
        key = { index -> "varga_" + resolved.name + "_" + positions[index].first.name }
    ) { index ->
        val (vargaType, position) = positions[index]
        ShoVargaCard(
            vargaType = vargaType,
            position = position,
            language = language
        )
    }
}

// ---------------------------------------------------------------------------
// Vimsopaka — the three classical weighting schemes
// ---------------------------------------------------------------------------

private fun LazyListScope.shoVimsopakaTab(
    analysis: ShodashvargaAnalysis,
    language: Language
) {
    val ranked = analysis.planetStrengths.entries.sortedByDescending { it.value.vimsopakaBalaPara }

    item(key = "vimsopaka_intro") {
        ShoCard(
            title = stringResource(StringKeyDosha.VIMSOPAKA_BALA),
            icon = Icons.Outlined.Shield,
            tint = AppTheme.AccentPrimary
        ) {
            KitBody(text = stringResource(StringKeyDosha.VIMSOPAKA_DESC))
        }
    }

    shoSection(
        key = "sec_schemes",
        titleKey = StringKeyUIExtra.SHO_SCHEMES,
        count = ranked.size
    )

    items(
        count = ranked.size,
        key = { index -> "vim_" + ranked[index].key.name }
    ) { index ->
        val planet = ranked[index].key
        val strength = ranked[index].value
        val tone = AppTheme.getPlanetColor(planet)

        KitCard {
            KitCardHeader(
                title = planet.getLocalizedName(language),
                meta = stringResource(StringKeyDosha.VIMSOPAKA_BALA),
                badge = { KitBadge(text = planet.localizedAbbr(), color = tone) },
                status = {
                    StatusLine(
                        label = shoGradeName(strength.strengthGrade),
                        color = shoGradeColor(strength.strengthGrade)
                    )
                }
            )
            // Three columns of `String.format("%.2f", …)` under a 60dp bar used
            // to share one `SpaceBetween` row; "Madhya Scheme" wrapped to two
            // lines in the middle column and shoved its number out of line with
            // the other two. One labelled meter per scheme, stacked.
            ShoMeterRow(
                label = stringResource(StringKeyDosha.VIMSOPAKA_POORVA),
                valueText = shoScore(strength.vimsopakaBalaPoorva, 20),
                fraction = (strength.vimsopakaBalaPoorva / 20.0).toFloat(),
                color = AppTheme.TextSecondary
            )
            ShoMeterRow(
                label = stringResource(StringKeyDosha.VIMSOPAKA_MADHYA),
                valueText = shoScore(strength.vimsopakaBalaMadhya, 20),
                fraction = (strength.vimsopakaBalaMadhya / 20.0).toFloat(),
                color = AppTheme.TextSecondary
            )
            ShoMeterRow(
                label = stringResource(StringKeyDosha.VIMSOPAKA_PARA),
                valueText = shoScore(strength.vimsopakaBalaPara, 20),
                fraction = (strength.vimsopakaBalaPara / 20.0).toFloat(),
                color = tone
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Vargottama
// ---------------------------------------------------------------------------

private fun LazyListScope.shoVargottamaTab(
    analysis: ShodashvargaAnalysis,
    language: Language
) {
    item(key = "vargottama_intro") {
        ShoCard(
            title = stringResource(StringKeyDosha.VARGOTTAMA_TITLE),
            icon = Icons.Filled.Star,
            tint = AppTheme.AccentGold
        ) {
            KitBody(text = stringResource(StringKeyDosha.VARGOTTAMA_DESC))
        }
    }

    val grouped = analysis.vargottamaPlanets
        .groupBy { it.planet }
        .entries
        .sortedByDescending { it.value.size }

    if (grouped.isEmpty()) {
        // The old empty state was a 40dp-padded `Box` with a 48dp icon and one
        // line of text, and it explained nothing. This says what the absence
        // means.
        item(key = "vargottama_empty") {
            ShoCard(
                title = stringResource(StringKeyDosha.SHODASHVARGA_NO_VARGOTTAMA),
                icon = Icons.Outlined.Insights,
                tint = AppTheme.TextMuted
            ) {
                KitBody(text = stringResource(StringKeyUIExtra.SHO_NO_VARGOTTAMA_HINT))
            }
        }
        return
    }

    shoSection(
        key = "sec_vargottama",
        titleKey = StringKeyUIExtra.SHO_VARGOTTAMA_FLAG,
        count = grouped.size
    )

    items(
        count = grouped.size,
        key = { index -> "vgt_" + grouped[index].key.name }
    ) { index ->
        ShoVargottamaCard(
            planet = grouped[index].key,
            vargottamas = grouped[index].value,
            language = language
        )
    }
}

@Composable
private fun ShoVargottamaCard(
    planet: Planet,
    vargottamas: List<VargottamaInfo>,
    language: Language
) {
    KitCard(border = AppTheme.AccentGold.copy(alpha = 0.4f)) {
        KitCardHeader(
            title = planet.getLocalizedName(language),
            meta = stringResource(StringKeyDosha.VARGOTTAMA_TITLE),
            badge = { KitBadge(text = planet.localizedAbbr(), color = AppTheme.AccentGold) },
            status = {
                StatusLine(
                    label = stringResource(
                        StringKeyUIExtra.SHO_VARGOTTAMA_IN_CHARTS,
                        vargottamas.size.localized()
                    ),
                    color = AppTheme.AccentGold
                )
            }
        )
        vargottamas.forEachIndexed { index, info ->
            if (index > 0) {
                KitInnerDivider()
            }
            KitDataRow(
                label = info.vargaType.getLocalizedName(language),
                value = info.sign.getLocalizedName(language),
                valueColor = AppTheme.AccentGold
            )
            // `significance` was typeset at 16sp line height under a
            // `bodySmall` style, so a three-line sentence overlapped itself.
            if (info.significance.isNotBlank()) {
                KitBody(text = info.significance)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// About dialog
// ---------------------------------------------------------------------------

/**
 * The reference table of all sixteen divisions.
 *
 * The old dialog gave the varga name a hard `Modifier.width(120.dp)`, which is
 * narrower than "Chaturvimshamsha" and much narrower than its Nepali name, so
 * the left column ellipsised on every row. Both columns are weighted now, and
 * the division number leads the row so the table can be read down.
 */
@Composable
private fun ShoInfoDialog(language: Language, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.CardBackground,
        title = {
            Text(
                text = stringResource(StringKeyDosha.SHODASHVARGA_ABOUT),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
            ) {
                KitBody(text = stringResource(StringKeyDosha.SHODASHVARGA_ABOUT_DESC))
                KitFieldLabel(text = stringResource(StringKeyDosha.SHODASHVARGA_16_DIAGRAMS_HEADER))
                VargaType.entries.forEach { varga ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = shoDivisionBadge(varga),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = NeoVedicFontSizes.S13,
                            lineHeight = NeoVedicFontSizes.S20,
                            color = AppTheme.AccentPrimary,
                            modifier = Modifier.width(40.dp)
                        )
                        Text(
                            text = varga.getLocalizedName(language),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = NeoVedicFontSizes.S13,
                            lineHeight = NeoVedicFontSizes.S20,
                            color = AppTheme.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
                        Text(
                            text = varga.getLocalizedDomain(language),
                            fontFamily = SpaceGroteskFamily,
                            fontSize = NeoVedicFontSizes.S13,
                            lineHeight = NeoVedicFontSizes.S20,
                            color = AppTheme.TextMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKey.BTN_CLOSE),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.AccentGold
                )
            }
        }
    )
}
