package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.AvasthaCalculator
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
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
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Avastha — the four classical state systems for each planet.
 *
 * Redesigned by hand. What the previous version got wrong:
 *
 *  * Four of the six tabs (`BaladiSection`, `JagradadiSection`,
 *    `DeeptadiSection`, `LajjitadiSection`) and their four cards were
 *    copy-paste duplicates differing only in which field they read. They are
 *    one parameterised tab and one card here, which is why the file loses
 *    roughly six hundred lines without losing a single reading.
 *  * Each of those cards ended in a chip carrying the state name with
 *    `maxLines = 1, softWrap = false` — the exact defect that prompted this
 *    work. "औसतभन्दा कम" or "Below Average" simply ran off the card. The
 *    state is a `StatusLine` under the heading now and has the full width.
 *  * `AvasthaBadge` called `.take(10)` on an already-localized name. In
 *    Devanagari that cuts a consonant away from its vowel sign and renders a
 *    dotted-circle placeholder.
 *  * The whole tab body was a single `item { }` inside a `LazyColumn`, so
 *    every planet card was composed and measured on every frame no matter
 *    how far off screen it was.
 *  * `planet.displayName` and `sign.displayName` printed English enum labels
 *    in the Nepali build, and the position line read
 *    `"${sign.displayName} at ${String.format("%.1f", degree)}°"` with a
 *    hardcoded English "at" and Western digits.
 *  * Data the calculator produced that nothing ever rendered: every planet's
 *    `interpretation` paragraph, its house, and — on the four family tabs —
 *    the `getLocalizedDescription()` of the very state the tab exists to
 *    explain. A user could read "Vriddha" and never learn what Vriddha is.
 *  * The strongest/weakest pair were half-width cards stacking five lines of
 *    centred text each, one with `CardCornerRadius` and the other with
 *    `ElementCornerRadius` — visibly mismatched.
 *  * The three quick-stat tiles split the row into thirds for a single digit
 *    apiece while their captions ("Average") had to fit in a third of the
 *    screen.
 *  * A local `getPlanetColor` re-implemented `AppTheme.getPlanetColor`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvasthaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val language = currentLanguage()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isCalculating by remember { mutableStateOf(chart != null) }
    var analysis by remember { mutableStateOf<AvasthaCalculator.AvasthaAnalysis?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(chart, language) {
        if (chart == null) {
            analysis = null
            isCalculating = false
            return@LaunchedEffect
        }
        isCalculating = true
        errorMessage = null
        try {
            analysis = withContext(Dispatchers.Default) {
                AvasthaCalculator.analyzeAvasthas(chart, language)
            }
        } catch (e: Exception) {
            // The old catch block was empty with an `// Handle error` comment,
            // so a failure left the screen on a permanent empty state that
            // claimed there was no chart.
            analysis = null
            errorMessage = e.message
        }
        isCalculating = false
    }

    if (showInfoDialog) {
        AvasthaInfoDialog(onDismiss = { showInfoDialog = false })
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.AVASTHA_SCREEN_TITLE),
                subtitle = stringResource(StringKeyDosha.AVASTHA_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKey.MISC_INFO),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        val result = analysis
        val error = errorMessage

        when {
            isCalculating -> CalculatingState(
                label = stringResource(StringKeyDosha.AVASTHA_ANALYZING),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )

            error != null -> NeoVedicEmptyState(
                title = stringResource(StringKey.ERROR_SOMETHING_WRONG),
                subtitle = error,
                icon = Icons.Outlined.Info,
                modifier = Modifier.padding(paddingValues)
            )

            result == null -> NeoVedicEmptyState(
                title = stringResource(StringKeyDosha.UI_NO_CHART_DATA),
                subtitle = stringResource(StringKeyDosha.AVASTHA_NO_CHART_DESC),
                icon = Icons.Outlined.Psychology,
                modifier = Modifier.padding(paddingValues)
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                ModernPillTabRow(
                    tabs = listOf(
                        TabItem(title = stringResource(StringKeyAnalysis.AVASTHA_TAB_OVERVIEW)),
                        TabItem(title = stringResource(StringKeyAnalysis.AVASTHA_TAB_PLANETS)),
                        TabItem(title = stringResource(StringKeyAnalysis.AVASTHA_TAB_BALADI)),
                        TabItem(title = stringResource(StringKeyAnalysis.AVASTHA_TAB_JAGRADADI)),
                        TabItem(title = stringResource(StringKeyAnalysis.AVASTHA_TAB_DEEPTADI)),
                        TabItem(title = stringResource(StringKeyAnalysis.AVASTHA_TAB_LAJJITADI))
                    ),
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.padding(top = ScreenSpacing.ScreenTop)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = screenContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                ) {
                    if (result.planetaryAvasthas.isEmpty()) {
                        item(key = "no-planets") {
                            KitCard {
                                KitNote(
                                    text = stringResource(StringKeyUIExtra.AVS_NO_PLANETS),
                                    icon = Icons.Outlined.Info
                                )
                            }
                        }
                        return@LazyColumn
                    }

                    when (selectedTab) {
                        0 -> avasthaOverviewTab(result, language)
                        1 -> avasthaPlanetsTab(result.planetaryAvasthas, language)
                        2 -> avasthaFamilyTab(AvasthaFamily.BALADI, result.planetaryAvasthas, language)
                        3 -> avasthaFamilyTab(AvasthaFamily.JAGRADADI, result.planetaryAvasthas, language)
                        4 -> avasthaFamilyTab(AvasthaFamily.DEEPTADI, result.planetaryAvasthas, language)
                        else -> avasthaFamilyTab(AvasthaFamily.LAJJITADI, result.planetaryAvasthas, language)
                    }
                }
            }
        }
    }
}

@Composable
private fun AvasthaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            // The title was clamped to one line with an ellipsis inside a
            // dialog that had the whole width available to it.
            Text(
                text = stringResource(StringKeyDosha.AVASTHA_ABOUT_TITLE),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S24,
                lineHeight = NeoVedicFontSizes.S30,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Text(
                text = stringResource(StringKeyDosha.AVASTHA_ABOUT_DESC),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S24,
                color = AppTheme.TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKeyDosha.BTN_GOT_IT),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.AccentPrimary
                )
            }
        },
        containerColor = AppTheme.CardBackground
    )
}

// ---------------------------------------------------------------------------
// Shared vocabulary
// ---------------------------------------------------------------------------

/**
 * The four classical state systems.
 *
 * Each used to have its own section composable and its own card composable,
 * identical except for the field they read. One enum replaces eight functions.
 */
private enum class AvasthaFamily {
    BALADI,
    JAGRADADI,
    DEEPTADI,
    LAJJITADI
}

/** The part of a [AvasthaCalculator.PlanetaryAvastha] one family contributes. */
private data class AvasthaFacet(
    val name: String,
    val description: String,
    val capacity: Int?
)

private fun AvasthaFamily.facetOf(
    avastha: AvasthaCalculator.PlanetaryAvastha,
    language: Language
): AvasthaFacet = when (this) {
    AvasthaFamily.BALADI -> AvasthaFacet(
        name = avastha.baladiAvastha.getLocalizedName(language),
        description = avastha.baladiAvastha.getLocalizedDescription(language),
        capacity = avastha.baladiAvastha.resultPercentage
    )

    AvasthaFamily.JAGRADADI -> AvasthaFacet(
        name = avastha.jagradadiAvastha.getLocalizedName(language),
        description = avastha.jagradadiAvastha.getLocalizedDescription(language),
        capacity = avastha.jagradadiAvastha.resultPercentage
    )

    AvasthaFamily.DEEPTADI -> AvasthaFacet(
        name = avastha.deeptadiAvastha.getLocalizedName(language),
        description = avastha.deeptadiAvastha.getLocalizedDescription(language),
        capacity = null
    )

    AvasthaFamily.LAJJITADI -> AvasthaFacet(
        name = avastha.lajjitadiAvastha.getLocalizedName(language),
        description = avastha.lajjitadiAvastha.getLocalizedDescription(language),
        capacity = null
    )
}

@Composable
private fun AvasthaFamily.toneFor(avastha: AvasthaCalculator.PlanetaryAvastha): Color = when (this) {
    AvasthaFamily.BALADI -> when (avastha.baladiAvastha) {
        AvasthaCalculator.BaladiAvastha.YUVA -> AppTheme.SuccessColor
        AvasthaCalculator.BaladiAvastha.KUMARA -> AppTheme.AccentTeal
        AvasthaCalculator.BaladiAvastha.BALA -> AppTheme.AccentGold
        AvasthaCalculator.BaladiAvastha.VRIDDHA -> AppTheme.WarningColor
        AvasthaCalculator.BaladiAvastha.MRITA -> AppTheme.ErrorColor
    }

    AvasthaFamily.JAGRADADI -> when (avastha.jagradadiAvastha) {
        AvasthaCalculator.JagradadiAvastha.JAGRAT -> AppTheme.SuccessColor
        AvasthaCalculator.JagradadiAvastha.SWAPNA -> AppTheme.AccentGold
        AvasthaCalculator.JagradadiAvastha.SUSHUPTI -> AppTheme.ErrorColor
    }

    AvasthaFamily.DEEPTADI -> when (avastha.deeptadiAvastha) {
        AvasthaCalculator.DeeptadiAvastha.DEEPTA -> AppTheme.SuccessColor
        AvasthaCalculator.DeeptadiAvastha.SWASTHA -> AppTheme.AccentTeal
        AvasthaCalculator.DeeptadiAvastha.MUDITA -> AppTheme.AccentGold
        AvasthaCalculator.DeeptadiAvastha.SHANTA -> AppTheme.AccentPrimary
        AvasthaCalculator.DeeptadiAvastha.DINA -> AppTheme.TextMuted
        AvasthaCalculator.DeeptadiAvastha.VIKALA -> AppTheme.WarningColor
        AvasthaCalculator.DeeptadiAvastha.KHALA -> AppTheme.ErrorColor
        AvasthaCalculator.DeeptadiAvastha.KOPA -> AppTheme.WarningColor
        AvasthaCalculator.DeeptadiAvastha.BHITA -> AppTheme.ErrorColor
    }

    AvasthaFamily.LAJJITADI -> when (avastha.lajjitadiAvastha) {
        AvasthaCalculator.LajjitadiAvastha.GARVITA -> AppTheme.SuccessColor
        AvasthaCalculator.LajjitadiAvastha.MUDITA -> AppTheme.AccentTeal
        AvasthaCalculator.LajjitadiAvastha.LAJJITA -> AppTheme.WarningColor
        AvasthaCalculator.LajjitadiAvastha.KSHUDITA -> AppTheme.WarningColor
        AvasthaCalculator.LajjitadiAvastha.TRUSHITA -> AppTheme.AccentPrimary
        AvasthaCalculator.LajjitadiAvastha.KSHOBHITA -> AppTheme.ErrorColor
    }
}

private val AvasthaFamily.rowLabelKey: StringKeyInterface
    get() = when (this) {
        AvasthaFamily.BALADI -> StringKeyAnalysis.AVASTHA_AGE_STATE
        AvasthaFamily.JAGRADADI -> StringKeyAnalysis.AVASTHA_ALERTNESS
        AvasthaFamily.DEEPTADI -> StringKeyAnalysis.AVASTHA_DIGNITY
        AvasthaFamily.LAJJITADI -> StringKeyAnalysis.AVASTHA_EMOTIONAL
    }

private val AvasthaFamily.aboutTitleKey: StringKeyInterface
    get() = when (this) {
        AvasthaFamily.BALADI -> StringKeyDosha.AVASTHA_AGE_TITLE
        AvasthaFamily.JAGRADADI -> StringKeyDosha.AVASTHA_ALERTNESS_TITLE
        AvasthaFamily.DEEPTADI -> StringKeyDosha.AVASTHA_DIGNITY_TITLE
        AvasthaFamily.LAJJITADI -> StringKeyDosha.AVASTHA_EMOTIONAL_TITLE
    }

private val AvasthaFamily.aboutBodyKey: StringKeyInterface
    get() = when (this) {
        AvasthaFamily.BALADI -> StringKeyDosha.AVASTHA_AGE_DESC
        AvasthaFamily.JAGRADADI -> StringKeyDosha.AVASTHA_ALERTNESS_DESC
        AvasthaFamily.DEEPTADI -> StringKeyDosha.AVASTHA_DIGNITY_DESC
        AvasthaFamily.LAJJITADI -> StringKeyDosha.AVASTHA_EMOTIONAL_DESC
    }

private val AvasthaFamily.icon: ImageVector
    get() = when (this) {
        AvasthaFamily.BALADI -> Icons.Outlined.SelfImprovement
        AvasthaFamily.JAGRADADI -> Icons.Outlined.Psychology
        AvasthaFamily.DEEPTADI -> Icons.Outlined.Balance
        AvasthaFamily.LAJJITADI -> Icons.Outlined.EmojiEmotions
    }

@Composable
private fun strengthTone(strength: Int): Color = when {
    strength >= 70 -> AppTheme.SuccessColor
    strength >= 50 -> AppTheme.AccentGold
    strength >= 30 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

/**
 * Caption and number on one line, bar underneath.
 *
 * Every number on this screen used to be typeset either inside a coloured
 * disc or at the far end of a `SpaceBetween` row opposite a caption that was
 * free to grow into it.
 */
@Composable
private fun AvMeterRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        KitDataRow(label = label, value = value, valueColor = color)
        KitMeter(fraction = fraction.coerceIn(0f, 1f), color = color)
    }
}

/** The planet line shared by every card on the screen. */
@Composable
private fun AvPlanetHeader(
    avastha: AvasthaCalculator.PlanetaryAvastha,
    language: Language,
    status: (@Composable () -> Unit)? = null
) {
    KitCardHeader(
        // `planet.displayName` and `sign.displayName` were English enum
        // labels; the separator was a hardcoded English "at".
        title = avastha.planet.getLocalizedName(language),
        meta = avastha.sign.getLocalizedName(language) + "  ·  " +
            avastha.degree.localized(1) + "°",
        badge = {
            KitBadge(
                text = avastha.planet.localizedAbbr(),
                color = AppTheme.getPlanetColor(avastha.planet)
            )
        },
        status = status
    )
}

@Composable
private fun AvExpandHint(expanded: Boolean) {
    val key: StringKeyInterface =
        if (expanded) StringKey.BTN_CLOSE else StringKeyUIExtra.AVS_SHOW_DETAIL
    Text(
        text = stringResource(key),
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = NeoVedicFontSizes.S12,
        lineHeight = NeoVedicFontSizes.S18,
        letterSpacing = 1.2.sp,
        color = AppTheme.TextMuted
    )
}

// ---------------------------------------------------------------------------
// Overview
// ---------------------------------------------------------------------------

private fun LazyListScope.avasthaOverviewTab(
    analysis: AvasthaCalculator.AvasthaAnalysis,
    language: Language
) {
    val planets = analysis.planetaryAvasthas
    val strong = planets.count { it.effectiveStrength >= 60 }
    val moderate = planets.count { it.effectiveStrength in 40..59 }
    val weak = planets.count { it.effectiveStrength < 40 }

    item(key = "ov-strength-label") {
        SectionLabel(title = stringResource(StringKeyDosha.AVASTHA_OVERALL_STRENGTH))
    }

    item(key = "ov-strength") {
        val tone = strengthTone(analysis.overallStrength)
        KitCard {
            // A 72dp disc, a headlineLarge percentage and a caption used to
            // stack in the centre of the card. One labelled meter says the
            // same thing in a third of the height.
            AvMeterRow(
                label = stringResource(StringKeyUIExtra.AVS_EFFECTIVE_STRENGTH),
                value = stringResource(
                    StringKeyUIExtra.AVS_PERCENT,
                    analysis.overallStrength.localized()
                ),
                fraction = analysis.overallStrength / 100f,
                color = tone
            )
            KitNote(
                text = when {
                    analysis.overallStrength >= 70 ->
                        stringResource(StringKeyAnalysis.AVASTHA_STRONG_CONFIG)

                    analysis.overallStrength >= 50 ->
                        stringResource(StringKeyAnalysis.AVASTHA_MODERATE_STRENGTH)

                    else -> stringResource(StringKeyAnalysis.AVASTHA_NEEDS_MEASURES)
                },
                icon = Icons.Outlined.AutoAwesome,
                tone = tone
            )
        }
    }

    item(key = "ov-spread-label") {
        SectionLabel(title = stringResource(StringKeyUIExtra.AVS_DISTRIBUTION))
    }

    item(key = "ov-spread") {
        // Three tiles at a third of the row each, holding one digit and a
        // caption that had to fit beside it. Three full-width meters instead.
        val total = planets.size.coerceAtLeast(1)
        KitCard {
            AvSpreadRow(
                label = stringResource(StringKeyAnalysis.STRENGTH_STRONG),
                count = strong,
                total = planets.size,
                fraction = strong.toFloat() / total,
                color = AppTheme.SuccessColor
            )
            AvSpreadRow(
                label = stringResource(StringKeyAnalysis.STRENGTH_AVERAGE),
                count = moderate,
                total = planets.size,
                fraction = moderate.toFloat() / total,
                color = AppTheme.AccentGold
            )
            AvSpreadRow(
                label = stringResource(StringKeyAnalysis.STRENGTH_WEAK),
                count = weak,
                total = planets.size,
                fraction = weak.toFloat() / total,
                color = AppTheme.WarningColor
            )
        }
    }

    val extremes = listOfNotNull(
        analysis.strongestPlanet?.let { Triple(it, true, Icons.Outlined.TrendingUp) },
        analysis.weakestPlanet?.let { Triple(it, false, Icons.Outlined.TrendingDown) }
    )

    if (extremes.isNotEmpty()) {
        item(key = "ov-extreme-label") {
            SectionLabel(title = stringResource(StringKeyAnalysis.AVASTHA_TAB_PLANETS))
        }
        items(
            count = extremes.size,
            key = { index -> "ov-extreme-" + extremes[index].first.planet.name }
        ) { index ->
            val (avastha, isStrongest, icon) = extremes[index]
            AvExtremeCard(
                avastha = avastha,
                isStrongest = isStrongest,
                icon = icon,
                language = language
            )
        }
    }

    if (analysis.interpretation.isNotBlank()) {
        item(key = "ov-reading-label") {
            SectionLabel(title = stringResource(StringKeyDosha.UI_INTERPRETATION))
        }
        item(key = "ov-reading") {
            KitCard { KitBody(text = analysis.interpretation) }
        }
    }

    if (analysis.recommendations.isNotEmpty()) {
        item(key = "ov-rec-label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.UI_RECOMMENDATIONS),
                count = analysis.recommendations.size
            )
        }
        items(
            count = analysis.recommendations.size,
            key = { index -> "ov-rec-" + analysis.recommendations[index].planet.name + "-" + index }
        ) { index ->
            AvRecommendationCard(
                recommendation = analysis.recommendations[index],
                language = language
            )
        }
    }
}

@Composable
private fun AvSpreadRow(
    label: String,
    count: Int,
    total: Int,
    fraction: Float,
    color: Color
) {
    AvMeterRow(
        label = label,
        value = stringResource(
            StringKeyUIExtra.AVS_PLANET_COUNT,
            count.localized(),
            total.localized()
        ),
        fraction = fraction,
        color = color
    )
}

@Composable
private fun AvExtremeCard(
    avastha: AvasthaCalculator.PlanetaryAvastha,
    isStrongest: Boolean,
    icon: ImageVector,
    language: Language
) {
    val tone = if (isStrongest) AppTheme.SuccessColor else AppTheme.WarningColor
    val captionKey: StringKeyInterface = if (isStrongest) {
        StringKeyDosha.AVASTHA_STRONGEST
    } else {
        StringKeyDosha.AVASTHA_NEEDS_ATTENTION
    }

    KitCard {
        // Half-width each before, with five centred lines apiece and two
        // different corner radii between them.
        KitCardHeader(
            title = avastha.planet.getLocalizedName(language),
            meta = avastha.sign.getLocalizedName(language),
            badge = { KitIconBadge(icon = icon, color = tone) },
            status = { StatusLine(label = stringResource(captionKey), color = tone) }
        )
        AvMeterRow(
            label = stringResource(StringKeyUIExtra.AVS_EFFECTIVE_STRENGTH),
            value = stringResource(
                StringKeyUIExtra.AVS_PERCENT,
                avastha.effectiveStrength.localized()
            ),
            fraction = avastha.effectiveStrength / 100f,
            color = tone
        )
    }
}

@Composable
private fun AvRecommendationCard(
    recommendation: AvasthaCalculator.AvasthaRecommendation,
    language: Language
) {
    val tone = when (recommendation.priority) {
        AvasthaCalculator.RemedyPriority.HIGH -> AppTheme.ErrorColor
        AvasthaCalculator.RemedyPriority.MEDIUM -> AppTheme.WarningColor
        AvasthaCalculator.RemedyPriority.LOW -> AppTheme.AccentTeal
    }

    KitCard {
        KitCardHeader(
            title = recommendation.planet.getLocalizedName(language),
            badge = {
                KitBadge(
                    text = recommendation.planet.localizedAbbr(),
                    color = AppTheme.getPlanetColor(recommendation.planet)
                )
            },
            // The priority sat in a `softWrap = false` chip wedged between
            // the planet name and the edge of the card. "उच्च प्राथमिकता"
            // never fit.
            status = {
                StatusLine(
                    label = recommendation.priority.getLocalizedName(language),
                    color = tone
                )
            }
        )
        KitInnerDivider()
        KitFieldLabel(text = stringResource(StringKeyUIExtra.AVS_ISSUE))
        KitBody(text = recommendation.issue)
        KitFieldLabel(text = stringResource(StringKeyUIExtra.AVS_REMEDY))
        KitNote(text = recommendation.remedy, icon = Icons.Outlined.Spa)
    }
}

// ---------------------------------------------------------------------------
// Per-planet detail
// ---------------------------------------------------------------------------

private fun LazyListScope.avasthaPlanetsTab(
    planets: List<AvasthaCalculator.PlanetaryAvastha>,
    language: Language
) {
    item(key = "pl-label") {
        SectionLabel(
            title = stringResource(StringKeyAnalysis.AVASTHA_TAB_PLANETS),
            count = planets.size
        )
    }

    // One `item { }` used to hold the whole list, so every card was measured
    // on every frame. One item per planet lets the list virtualise.
    items(
        count = planets.size,
        key = { index -> "pl-" + planets[index].planet.name }
    ) { index ->
        AvPlanetCard(avastha = planets[index], language = language)
    }
}

@Composable
private fun AvPlanetCard(
    avastha: AvasthaCalculator.PlanetaryAvastha,
    language: Language
) {
    var expanded by rememberSaveable(avastha.planet.name) { mutableStateOf(false) }
    val tone = strengthTone(avastha.effectiveStrength)
    val families = AvasthaFamily.entries.toList()

    KitCard(onClick = { expanded = !expanded }) {
        AvPlanetHeader(
            avastha = avastha,
            language = language,
            status = {
                StatusLine(
                    label = stringResource(
                        StringKeyUIExtra.AVS_PERCENT,
                        avastha.effectiveStrength.localized()
                    ),
                    color = tone
                )
            }
        )

        KitMeter(
            fraction = avastha.effectiveStrength / 100f,
            color = tone
        )

        KitInnerDivider()

        KitDataRow(
            label = stringResource(StringKey.CHART_HOUSE),
            // The house was in the model and on no card anywhere.
            value = avastha.position.house.localized()
        )

        // The two badges shown before were the age and alertness states only,
        // each truncated to ten characters. All four states, in full.
        families.forEach { family ->
            KitDataRow(
                label = stringResource(family.rowLabelKey),
                value = family.facetOf(avastha, language).name,
                valueColor = family.toneFor(avastha)
            )
        }

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            families.forEach { family ->
                val facet = family.facetOf(avastha, language)
                KitFieldLabel(text = stringResource(family.rowLabelKey))
                KitBody(text = facet.description)
            }
            if (avastha.interpretation.isNotBlank()) {
                KitInnerDivider()
                KitFieldLabel(text = stringResource(StringKeyUIExtra.AVS_READING))
                // The calculator writes a paragraph per planet. Nothing in
                // the app displayed it.
                KitBody(text = avastha.interpretation)
            }
        }

        AvExpandHint(expanded = expanded)
    }
}

// ---------------------------------------------------------------------------
// One tab per state family
// ---------------------------------------------------------------------------

private fun LazyListScope.avasthaFamilyTab(
    family: AvasthaFamily,
    planets: List<AvasthaCalculator.PlanetaryAvastha>,
    language: Language
) {
    item(key = family.name + "-about") {
        KitCard {
            KitCardHeader(
                title = stringResource(family.aboutTitleKey),
                badge = {
                    KitIconBadge(
                        icon = family.icon,
                        color = AppTheme.AccentPrimary
                    )
                }
            )
            KitBody(text = stringResource(family.aboutBodyKey))
        }
    }

    item(key = family.name + "-label") {
        SectionLabel(
            title = stringResource(family.rowLabelKey),
            count = planets.size
        )
    }

    items(
        count = planets.size,
        key = { index -> family.name + "-" + planets[index].planet.name }
    ) { index ->
        AvFamilyCard(
            family = family,
            avastha = planets[index],
            language = language
        )
    }
}

@Composable
private fun AvFamilyCard(
    family: AvasthaFamily,
    avastha: AvasthaCalculator.PlanetaryAvastha,
    language: Language
) {
    val facet = family.facetOf(avastha, language)
    val tone = family.toneFor(avastha)

    KitCard {
        AvPlanetHeader(
            avastha = avastha,
            language = language,
            // This was the `softWrap = false` chip at the right edge of the
            // row. It has the full card width now and wraps if it needs to.
            status = { StatusLine(label = facet.name, color = tone) }
        )

        facet.capacity?.let { capacity ->
            AvMeterRow(
                label = stringResource(StringKeyUIExtra.AVS_CAPACITY),
                value = stringResource(
                    StringKeyDosha.AVASTHA_RESULT_CAPACITY,
                    capacity.localized()
                ),
                fraction = capacity / 100f,
                color = tone
            )
        }

        KitInnerDivider()

        // The whole point of these four tabs is what the state means, and
        // the description was the one thing they never showed.
        KitBody(text = facet.description)
    }
}
