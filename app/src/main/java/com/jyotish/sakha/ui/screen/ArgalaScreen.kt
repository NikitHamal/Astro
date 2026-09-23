package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.ArgalaCalculator
import com.jyotish.sakha.ephemeris.ArgalaCalculator.ArgalaAnalysis
import com.jyotish.sakha.ephemeris.ArgalaCalculator.ArgalaInfluence
import com.jyotish.sakha.ephemeris.ArgalaCalculator.ArgalaNature
import com.jyotish.sakha.ephemeris.ArgalaCalculator.ArgalaStrength
import com.jyotish.sakha.ephemeris.ArgalaCalculator.ArgalaType
import com.jyotish.sakha.ephemeris.ArgalaCalculator.EffectiveArgala
import com.jyotish.sakha.ephemeris.ArgalaCalculator.HouseArgalaResult
import com.jyotish.sakha.ephemeris.ArgalaCalculator.PlanetArgalaResult
import com.jyotish.sakha.ephemeris.ArgalaCalculator.SignificantArgala
import com.jyotish.sakha.ephemeris.ArgalaCalculator.SourceType
import com.jyotish.sakha.ephemeris.ArgalaCalculator.VirodhaArgala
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
 * Argala — the Jaimini "intervention" system.
 *
 * Hand-redesigned. The screen this replaces had four structural problems that
 * no amount of tweaking would fix:
 *
 *  1. It threw data away. `PlanetArgalaResult.argalasReceived` and
 *     `virodhasReceived` were never drawn at all — a comment in the old file
 *     admitted the block had simply been deleted after a compile error — so the
 *     Planets tab showed a single sentence and nothing else. The per-house
 *     `strengthDistribution`, every `SignificantArgala.recommendation`, every
 *     `ArgalaInfluence.description` and the `isSignificant` verdict were also
 *     computed and then dropped. `.take(3)` and `.take(5)` silently hid the
 *     rest of the recommendations and significant argalas.
 *  2. It clamped prose. Sixteen `maxLines` and three `softWrap = false` chips
 *     meant verdict words were cut mid-air or forced onto a second line inside
 *     a pill — the exact awkward wrapping this redesign exists to remove.
 *  3. It wrote English into a bilingual app: `ArgalaType.displayName`,
 *     "Caused by Planet", "Net: 1.2", "Source: Jaimini Sutras", and every
 *     `String.format("%.2f")` number, which never reached Nepali numerals.
 *  4. It nested horizontally-scrolling `LazyRow` planet strips inside a
 *     vertically-scrolling column, and typeset `planet.symbol` — a glyph with
 *     no coverage in any bundled font — beside the name.
 *
 * Everything here is built from the ScreenKit vocabulary: one column of
 * full-width cards, prose that is never clamped, numbers that always carry
 * their unit and their scale.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArgalaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.ARGALA_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = currentLanguage()
    var showInfo by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedHouse by rememberSaveable { mutableIntStateOf(1) }
    var selectedPlanet by remember { mutableStateOf<Planet?>(null) }
    var isCalculating by remember { mutableStateOf(true) }
    var analysis by remember { mutableStateOf<ArgalaAnalysis?>(null) }

    val tabs = listOf(
        TabItem(title = stringResource(StringKeyMatch.TAB_OVERVIEW)),
        TabItem(title = stringResource(StringKeyMatch.TAB_HOUSES)),
        TabItem(title = stringResource(StringKeyMatch.TAB_PLANETS))
    )

    LaunchedEffect(chart) {
        isCalculating = true
        analysis = null
        val computed = withContext(Dispatchers.Default) {
            runCatching { ArgalaCalculator.analyzeArgala(chart) }.getOrNull()
        }
        analysis = computed
        isCalculating = false
    }

    if (showInfo) {
        ArgalaInfoDialog(onDismiss = { showInfo = false })
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.ARGALA_TITLE),
                subtitle = chart.birthData.name,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfo = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyDosha.ARGALA_ABOUT),
                            tint = AppTheme.TextPrimary
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(AppTheme.ScreenBackground)
        ) {
            ModernPillTabRow(
                tabs = tabs,
                selectedIndex = selectedTab,
                onTabSelected = { selectedTab = it },
                modifier = Modifier.padding(vertical = ScreenSpacing.ScreenTop)
            )

            val current = analysis
            when {
                isCalculating -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CalculatingState(label = stringResource(StringKeyAnalysis.ARGALA_CALCULATING))
                }

                current == null -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(StringKeyAnalysis.ARGALA_FAILED),
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S15,
                        lineHeight = NeoVedicFontSizes.S22,
                        color = AppTheme.ErrorColor,
                        textAlign = TextAlign.Center
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = screenContentPadding(top = ScreenSpacing.HairGap),
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                ) {
                    when (selectedTab) {
                        0 -> argOverviewTab(current, language)
                        1 -> argHousesTab(
                            analysis = current,
                            selectedHouse = selectedHouse,
                            onSelectHouse = { selectedHouse = it },
                            language = language
                        )
                        else -> argPlanetsTab(
                            analysis = current,
                            selectedPlanet = selectedPlanet,
                            onSelectPlanet = { selectedPlanet = it },
                            language = language
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// Shared vocabulary
//
// Every label the calculator returns as an English constant is translated
// here, and every number is formatted through `decimalText` so Nepali gets
// Devanagari digits instead of Latin ones.
// ============================================================================

/**
 * The standard card for this screen: an icon badge, a title that is free to
 * wrap, an optional meta line, an optional status line, then content.
 */
@Composable
private fun ArgCard(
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
 * A labelled bar. The label sits above the bar rather than being typeset
 * inside it, so a long label simply wraps instead of being ellipsised.
 */
@Composable
private fun ArgMeterRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextSecondary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = value,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = color,
                textAlign = TextAlign.End
            )
        }
        KitMeter(fraction = fraction, color = color, height = 6.dp)
    }
}

/**
 * Net strength is a signed quantity, so it gets a signed number and a bar
 * whose length is its magnitude against the largest magnitude on screen. The
 * old screen rendered it as a bare `String.format("%.2f")` in a pill, which
 * told the reader nothing about whether 1.25 was a lot.
 */
@Composable
private fun ArgSignedMeter(label: String, value: Double, scale: Double) {
    val safeScale = if (scale <= 0.0) 1.0 else scale
    val fraction = (kotlin.math.abs(value) / safeScale).toFloat().coerceIn(0f, 1f)
    ArgMeterRow(
        label = label,
        value = signedText(value),
        fraction = fraction,
        color = netTone(value)
    )
}

/** A planet, named in full, with its colour carried by a drawn dot. */
@Composable
private fun ArgPlanetChip(planet: Planet, language: Language) {
    val tint = AppTheme.getPlanetColor(planet)
    Surface(
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(NeoVedicTokens.HairlineWidth, tint.copy(alpha = 0.30f)),
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = planet.getLocalizedName(language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextPrimary
            )
        }
    }
}

/**
 * A wrapping row of planets. The old screen used a `LazyRow` here, nested
 * inside the vertical scroller: the chips past the fold could only be reached
 * by a horizontal drag that fought the page.
 */
@Composable
private fun ArgPlanetChips(label: String, planets: List<Planet>, language: Language) {
    if (planets.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitFieldLabel(text = label)
        ChipFlowRow {
            planets.forEach { planet ->
                ArgPlanetChip(planet = planet, language = language)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Localisation of calculator enums
// ---------------------------------------------------------------------------

@Composable
private fun argTypeName(type: ArgalaType): String = stringResource(
    when (type) {
        ArgalaType.SECONDARY_ARGALA -> StringKeyUIExtra.ARGALA_TYPE_SECONDARY
        ArgalaType.PRIMARY_ARGALA -> StringKeyUIExtra.ARGALA_TYPE_PRIMARY
        ArgalaType.GAINS_ARGALA -> StringKeyUIExtra.ARGALA_TYPE_GAINS
        ArgalaType.SPECIAL_ARGALA -> StringKeyUIExtra.ARGALA_TYPE_SPECIAL
    }
)

private fun argTypeIcon(type: ArgalaType): ImageVector = when (type) {
    ArgalaType.SECONDARY_ARGALA -> Icons.Outlined.Star
    ArgalaType.PRIMARY_ARGALA -> Icons.Outlined.AutoAwesome
    ArgalaType.GAINS_ARGALA -> Icons.Outlined.TrendingUp
    ArgalaType.SPECIAL_ARGALA -> Icons.Outlined.Hub
}

@Composable
private fun argNatureName(nature: ArgalaNature): String = stringResource(
    when (nature) {
        ArgalaNature.SHUBHA -> StringKeyDosha.ARGALA_SHUBHA
        ArgalaNature.ASHUBHA -> StringKeyDosha.ARGALA_ASHUBHA
        ArgalaNature.MIXED -> StringKeyDosha.ARGALA_MIXED
    }
)

@Composable
private fun argNatureColor(nature: ArgalaNature): Color = when (nature) {
    ArgalaNature.SHUBHA -> AppTheme.SuccessColor
    ArgalaNature.ASHUBHA -> AppTheme.WarningColor
    ArgalaNature.MIXED -> AppTheme.InfoColor
}

@Composable
private fun argStrengthName(strength: ArgalaStrength): String = stringResource(
    when (strength) {
        ArgalaStrength.VERY_STRONG -> StringKeyAnalysis.ARGALA_STRENGTH_VERY_STRONG
        ArgalaStrength.STRONG -> StringKeyAnalysis.ARGALA_STRENGTH_STRONG
        ArgalaStrength.MODERATE -> StringKeyAnalysis.ARGALA_STRENGTH_MODERATE
        ArgalaStrength.WEAK -> StringKeyAnalysis.ARGALA_STRENGTH_WEAK
        ArgalaStrength.OBSTRUCTED -> StringKeyAnalysis.ARGALA_STRENGTH_OBSTRUCTED
    }
)

@Composable
private fun argStrengthColor(strength: ArgalaStrength): Color = when (strength) {
    ArgalaStrength.VERY_STRONG -> AppTheme.SuccessColor
    ArgalaStrength.STRONG -> AppTheme.AccentTeal
    ArgalaStrength.MODERATE -> AppTheme.InfoColor
    ArgalaStrength.WEAK -> AppTheme.TextMuted
    ArgalaStrength.OBSTRUCTED -> AppTheme.ErrorColor
}

@Composable
private fun netTone(value: Double): Color = when {
    value > 1.0 -> AppTheme.SuccessColor
    value > 0.0 -> AppTheme.AccentTeal
    value == 0.0 -> AppTheme.TextMuted
    value > -1.0 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

private fun netIcon(value: Double): ImageVector =
    if (value >= 0.0) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown

// ---------------------------------------------------------------------------
// Houses
// ---------------------------------------------------------------------------

/** "Fourth House (Sukha)" — the classical name, not a bare ordinal. */
@Composable
private fun houseName(house: Int): String = stringResource(
    when (house) {
        1 -> StringKeyAnalysis.HOUSE_1_NAME
        2 -> StringKeyAnalysis.HOUSE_2_NAME
        3 -> StringKeyAnalysis.HOUSE_3_NAME
        4 -> StringKeyAnalysis.HOUSE_4_NAME
        5 -> StringKeyAnalysis.HOUSE_5_NAME
        6 -> StringKeyAnalysis.HOUSE_6_NAME
        7 -> StringKeyAnalysis.HOUSE_7_NAME
        8 -> StringKeyAnalysis.HOUSE_8_NAME
        9 -> StringKeyAnalysis.HOUSE_9_NAME
        10 -> StringKeyAnalysis.HOUSE_10_NAME
        11 -> StringKeyAnalysis.HOUSE_11_NAME
        else -> StringKeyAnalysis.HOUSE_12_NAME
    }
)

/** "Home, Mother, Happiness" — what the house actually governs. */
@Composable
private fun houseSignification(house: Int): String = stringResource(
    when (house) {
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
        else -> StringKeyAnalysis.HOUSE_12_SIG
    }
)

/**
 * "House 4" with the numeral in the reader's own script. The old screen passed
 * an Int into a `%d` template, which always produced a Latin digit even in
 * Nepali.
 */
@Composable
private fun houseLabel(house: Int): String =
    stringResource(StringKeyDosha.HOUSE_LABEL) + " " + house.localized()

// ---------------------------------------------------------------------------
// Numbers
// ---------------------------------------------------------------------------

/** Two decimal places, in Devanagari digits when the app is in Nepali. */
@Composable
private fun decimalText(value: Double): String {
    val magnitude = kotlin.math.abs(value)
    val whole = magnitude.toInt()
    val hundredths = ((magnitude - whole) * 100.0).toInt().coerceIn(0, 99)
    val fraction = if (hundredths < 10) {
        (0).localized() + hundredths.localized()
    } else {
        hundredths.localized()
    }
    return whole.localized() + "." + fraction
}

@Composable
private fun signedText(value: Double): String {
    val sign = when {
        value > 0.0 -> "+"
        value < 0.0 -> "-"
        else -> ""
    }
    return sign + decimalText(value)
}

@Composable
private fun percentText(value: Double): String =
    (value * 100.0).toInt().coerceIn(0, 100).localized() + "%"

// ============================================================================
// Overview
// ============================================================================

private fun LazyListScope.argOverviewTab(
    analysis: ArgalaAnalysis,
    language: Language
) {
    val assessment = analysis.overallAssessment

    item(key = "arg_intro") {
        ArgCard(
            title = stringResource(StringKeyDosha.ARGALA_TITLE),
            icon = Icons.Outlined.Insights,
            tint = AppTheme.AccentGold,
            meta = stringResource(StringKeyDosha.ARGALA_SUBTITLE)
        ) {
            KitBody(text = stringResource(StringKeyDosha.ARGALA_ABOUT_DESC))
        }
    }

    argSection("arg_types_label", StringKeyAnalysis.ARGALA_TYPES_TITLE, count = 4)

    item(key = "arg_types") {
        KitCard {
            ArgTypeRow(
                icon = Icons.Outlined.AutoAwesome,
                tint = AppTheme.AccentGold,
                title = stringResource(StringKeyUIExtra.ARGALA_TYPE_PRIMARY),
                description = stringResource(StringKeyAnalysis.ARGALA_PRIMARY_DESC)
            )
            KitInnerDivider()
            ArgTypeRow(
                icon = Icons.Outlined.Star,
                tint = AppTheme.AccentTeal,
                title = stringResource(StringKeyUIExtra.ARGALA_TYPE_SECONDARY),
                description = stringResource(StringKeyAnalysis.ARGALA_SECONDARY_DESC)
            )
            KitInnerDivider()
            ArgTypeRow(
                icon = Icons.Outlined.Hub,
                tint = AppTheme.InfoColor,
                title = stringResource(StringKeyUIExtra.ARGALA_TYPE_SPECIAL),
                description = stringResource(StringKeyAnalysis.ARGALA_FIFTH_HOUSE_DESC)
            )
            KitInnerDivider()
            ArgTypeRow(
                icon = Icons.Outlined.Block,
                tint = AppTheme.WarningColor,
                title = stringResource(StringKeyDosha.ARGALA_VIRODHA),
                description = stringResource(StringKeyAnalysis.ARGALA_VIRODHA_DESC)
            )
        }
    }

    // Chart-wide extremes. Each one names the house and says what that house
    // governs, instead of leaving the reader to decode "House 4".
    val highlights = listOfNotNull(
        assessment.strongestBeneficArgala?.let {
            ArgHighlight(
                labelKey = StringKeyAnalysis.ARGALA_STRONGEST_SUPPORT,
                house = it,
                icon = Icons.Outlined.TrendingUp
            )
        },
        assessment.strongestMaleficArgala?.let {
            ArgHighlight(
                labelKey = StringKeyAnalysis.ARGALA_GREATEST_CHALLENGE,
                house = it,
                icon = Icons.Outlined.TrendingDown
            )
        },
        assessment.mostObstructedHouse?.let {
            ArgHighlight(
                labelKey = StringKeyAnalysis.ARGALA_MOST_OBSTRUCTED,
                house = it,
                icon = Icons.Outlined.Block
            )
        },
        assessment.leastObstructedHouse?.let {
            ArgHighlight(
                labelKey = StringKeyAnalysis.ARGALA_LEAST_OBSTRUCTED,
                house = it,
                icon = Icons.Outlined.CheckCircle
            )
        }
    )

    if (highlights.isNotEmpty()) {
        argSection("arg_wide_label", StringKeyAnalysis.ARGALA_CHART_WIDE_PATTERNS)
        item(key = "arg_wide") {
            KitCard {
                highlights.forEachIndexed { index, highlight ->
                    if (index > 0) KitInnerDivider()
                    ArgHighlightBlock(highlight = highlight, index = index)
                }
            }
        }
    }

    // The per-house net strengths. The calculator has always produced these;
    // the old screen never drew a single one of them.
    val distribution = assessment.strengthDistribution
    if (distribution.isNotEmpty()) {
        argSection("arg_dist_label", StringKeyUIExtra.ARGALA_DISTRIBUTION, count = distribution.size)
        item(key = "arg_dist") {
            val scale = distribution.values.maxOfOrNull { kotlin.math.abs(it) } ?: 1.0
            KitCard {
                KitNote(
                    text = stringResource(StringKeyUIExtra.ARGALA_SCALE_NOTE),
                    icon = Icons.Outlined.Info
                )
                (1..12).forEach { house ->
                    val value = distribution[house] ?: 0.0
                    ArgSignedMeter(label = houseName(house), value = value, scale = scale)
                }
            }
        }
    }

    if (assessment.karmaPatterns.isNotEmpty()) {
        argSection("arg_karma_label", StringKeyAnalysis.ARGALA_KARMA_PATTERNS, count = assessment.karmaPatterns.size)
        item(key = "arg_karma") {
            KitCard {
                assessment.karmaPatterns.forEach { pattern ->
                    KitBullet(text = pattern, markerColor = AppTheme.LifeAreaSpiritual)
                }
            }
        }
    }

    // Every significant argala, not the first five.
    if (analysis.significantArgalas.isNotEmpty()) {
        argSection(
            "arg_sig_label",
            StringKeyAnalysis.ARGALA_SIGNIFICANT_ARGALAS,
            count = analysis.significantArgalas.size
        )
        items(analysis.significantArgalas.size, key = { "arg_sig_$it" }) { index ->
            ArgSignificantCard(argala = analysis.significantArgalas[index], language = language)
        }
    }

    // Every recommendation, not the first three.
    if (assessment.generalRecommendations.isNotEmpty()) {
        argSection(
            "arg_rec_label",
            StringKeyDosha.UI_RECOMMENDATIONS,
            count = assessment.generalRecommendations.size
        )
        item(key = "arg_rec") {
            KitCard {
                assessment.generalRecommendations.forEach { recommendation ->
                    KitBullet(text = recommendation, icon = Icons.Outlined.Lightbulb)
                }
            }
        }
    }
}

/** One of the four intervention types, explained. */
@Composable
private fun ArgTypeRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        KitIconBadge(icon = icon, color = tint, size = 38.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextPrimary
            )
            Text(
                text = description,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextMuted
            )
        }
    }
}

private data class ArgHighlight(
    val labelKey: StringKeyInterface,
    val house: Int,
    val icon: ImageVector
)

@Composable
private fun ArgHighlightBlock(highlight: ArgHighlight, index: Int) {
    val tint = when (index) {
        0 -> AppTheme.SuccessColor
        1 -> AppTheme.WarningColor
        2 -> AppTheme.ErrorColor
        else -> AppTheme.InfoColor
    }
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitFieldLabel(text = stringResource(highlight.labelKey))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = highlight.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .padding(top = 3.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
            ) {
                Text(
                    text = houseName(highlight.house),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = houseSignification(highlight.house),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S20,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun ArgSignificantCard(argala: SignificantArgala, language: Language) {
    ArgCard(
        title = argala.targetDescription,
        icon = argTypeIcon(argala.argalaType),
        tint = argNatureColor(argala.nature),
        meta = houseName(argala.targetHouse),
        status = {
            StatusLine(
                label = argStrengthName(argala.strength),
                color = argStrengthColor(argala.strength)
            )
        }
    ) {
        KitBody(text = argala.lifeAreaEffect)
        KitDataRow(
            label = stringResource(StringKeyUIExtra.ARGALA_SOURCE),
            value = argTypeName(argala.argalaType)
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.ARGALA_DOMINANT_NATURE),
            value = argNatureName(argala.nature),
            valueColor = argNatureColor(argala.nature)
        )
        ArgPlanetChips(
            label = stringResource(StringKeyUIExtra.ARGALA_INVOLVED_PLANETS),
            planets = argala.involvedPlanets,
            language = language
        )
        if (argala.recommendation.isNotBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                KitFieldLabel(text = stringResource(StringKeyUIExtra.ARGALA_WHAT_TO_DO))
                KitNote(
                    text = argala.recommendation,
                    icon = Icons.Outlined.Lightbulb,
                    tone = AppTheme.AccentGold
                )
            }
        }
    }
}

/**
 * A section heading. `stringResource` cannot be called at the top level of a
 * `LazyListScope` extension — those are ordinary functions — so the key is
 * carried in and resolved inside the `item` block.
 */
private fun LazyListScope.argSection(
    key: String,
    titleKey: StringKeyInterface,
    count: Int? = null
) {
    item(key = key) {
        SectionLabel(
            title = stringResource(titleKey),
            count = count,
            modifier = Modifier.padding(top = ScreenSpacing.SectionGap - ScreenSpacing.CardGap)
        )
    }
}

// ============================================================================
// Houses
// ============================================================================

private fun LazyListScope.argHousesTab(
    analysis: ArgalaAnalysis,
    selectedHouse: Int,
    onSelectHouse: (Int) -> Unit,
    language: Language
) {
    val scale = analysis.houseArgalas.values
        .maxOfOrNull { kotlin.math.abs(it.netArgalaStrength) } ?: 1.0

    argSection("arg_picker_label", StringKeyAnalysis.ARGALA_SELECT_HOUSE)

    item(key = "arg_grid") {
        ArgHouseGrid(
            selectedHouse = selectedHouse,
            onSelectHouse = onSelectHouse,
            houseArgalas = analysis.houseArgalas
        )
    }

    val result = analysis.houseArgalas[selectedHouse]
    if (result == null) {
        item(key = "arg_house_missing") {
            KitCard {
                KitBody(text = stringResource(StringKeyUIExtra.ARGALA_NO_INFLUENCES))
            }
        }
        return
    }

    item(key = "arg_house_head") {
        ArgHouseHeaderCard(house = selectedHouse, result = result, scale = scale)
    }

    argSection(
        "arg_infl_label",
        StringKeyAnalysis.UI_ARGALA_INFLUENCES,
        count = result.primaryArgalas.size
    )
    if (result.primaryArgalas.isEmpty()) {
        item(key = "arg_infl_none") {
            KitCard { KitBody(text = stringResource(StringKeyUIExtra.ARGALA_NO_INFLUENCES)) }
        }
    } else {
        val influenceScale = result.primaryArgalas.maxOf { it.strength }
        items(result.primaryArgalas.size, key = { "arg_infl_$it" }) { index ->
            ArgInfluenceCard(
                influence = result.primaryArgalas[index],
                scale = influenceScale,
                language = language
            )
        }
    }

    argSection(
        "arg_vir_label",
        StringKeyDosha.ARGALA_VIRODHA,
        count = result.virodhaArgalas.size
    )
    if (result.virodhaArgalas.isEmpty()) {
        item(key = "arg_vir_none") {
            KitCard { KitBody(text = stringResource(StringKeyUIExtra.ARGALA_NO_OBSTRUCTIONS)) }
        }
    } else {
        items(result.virodhaArgalas.size, key = { "arg_vir_$it" }) { index ->
            ArgVirodhaCard(virodha = result.virodhaArgalas[index], language = language)
        }
    }

    argSection("arg_net_label", StringKeyDosha.ARGALA_NET_EFFECT)
    item(key = "arg_net") {
        ArgNetEffectCard(effective = result.effectiveArgala)
    }
}

/**
 * Twelve houses as a 4 x 3 board. The old grid was twelve square tiles each
 * carrying nothing but an ordinal, so choosing a house meant guessing; and the
 * hard `aspectRatio(1f)` clipped the digit once the system font scale was
 * turned up. Each tile now carries its own net strength, and grows with the
 * text instead of being pinned to a square.
 */
@Composable
private fun ArgHouseGrid(
    selectedHouse: Int,
    onSelectHouse: (Int) -> Unit,
    houseArgalas: Map<Int, HouseArgalaResult>
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        (0..2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
            ) {
                (0..3).forEach { column ->
                    val house = row * 4 + column + 1
                    ArgHouseTile(
                        house = house,
                        net = houseArgalas[house]?.netArgalaStrength ?: 0.0,
                        selected = house == selectedHouse,
                        onClick = { onSelectHouse(house) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ArgHouseTile(
    house: Int,
    net: Double,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tone = netTone(net)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        color = if (selected) AppTheme.AccentPrimary.copy(alpha = 0.16f) else AppTheme.ChipBackground,
        border = BorderStroke(
            if (selected) NeoVedicTokens.BorderWidth else NeoVedicTokens.HairlineWidth,
            if (selected) AppTheme.AccentPrimary else AppTheme.BorderColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = house.localized(),
                fontFamily = SpaceGroteskFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S18,
                lineHeight = NeoVedicFontSizes.S22,
                color = if (selected) AppTheme.AccentPrimary else AppTheme.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = signedText(net),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S11,
                lineHeight = NeoVedicFontSizes.S14,
                color = tone,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ArgHouseHeaderCard(
    house: Int,
    result: HouseArgalaResult,
    scale: Double
) {
    val effective = result.effectiveArgala
    ArgCard(
        title = houseName(house),
        icon = netIcon(result.netArgalaStrength),
        tint = netTone(result.netArgalaStrength),
        meta = houseSignification(house),
        status = {
            StatusLine(
                label = argNatureShortName(effective.dominantNature),
                color = argNatureColor(effective.dominantNature)
            )
        }
    ) {
        KitBody(text = result.interpretation)
        ArgSignedMeter(
            label = stringResource(StringKeyUIExtra.ARGALA_NET_STRENGTH),
            value = result.netArgalaStrength,
            scale = scale
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.ARGALA_DOMINANT_NATURE),
            value = argNatureName(effective.dominantNature),
            valueColor = argNatureColor(effective.dominantNature)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.ARGALA_HOUSE_STRENGTH),
            value = stringResource(
                if (effective.isSignificant) {
                    StringKeyUIExtra.ARGALA_SIGNIFICANT_FLAG
                } else {
                    StringKeyUIExtra.ARGALA_MINOR_FLAG
                }
            )
        )
    }
}

@Composable
private fun ArgInfluenceCard(
    influence: ArgalaInfluence,
    scale: Double,
    language: Language
) {
    val tone = argNatureColor(influence.nature)
    val sourcePlanet = influence.sourcePlanet
    val source = if (influence.sourceType == SourceType.PLANET && sourcePlanet != null) {
        sourcePlanet.getLocalizedName(language)
    } else {
        houseLabel(influence.sourceHouse)
    }
    ArgCard(
        title = argTypeName(influence.argalaType),
        icon = argTypeIcon(influence.argalaType),
        tint = tone,
        meta = stringResource(StringKeyUIExtra.ARGALA_FROM_HOUSE_FMT, influence.argalaHouse.localized()),
        status = {
            StatusLine(
                label = argNatureShortName(influence.nature),
                color = tone
            )
        }
    ) {
        KitBody(text = influence.description)
        KitDataRow(
            label = stringResource(
                if (influence.sourceType == SourceType.PLANET) {
                    StringKeyUIExtra.ARGALA_SOURCE_PLANET
                } else {
                    StringKeyUIExtra.ARGALA_SOURCE_HOUSE
                }
            ),
            value = source
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.ARGALA_SIGNIFIES),
            value = houseSignification(influence.argalaHouse)
        )
        ArgPlanetChips(
            label = stringResource(StringKeyUIExtra.ARGALA_INVOLVED_PLANETS),
            planets = influence.planets,
            language = language
        )
        ArgMeterRow(
            label = stringResource(StringKeyUIExtra.ARGALA_STRENGTH_LABEL),
            value = decimalText(influence.strength),
            fraction = (influence.strength / (if (scale <= 0.0) 1.0 else scale))
                .toFloat()
                .coerceIn(0f, 1f),
            color = tone
        )
    }
}

@Composable
private fun ArgVirodhaCard(virodha: VirodhaArgala, language: Language) {
    val tone = if (virodha.isEffective) AppTheme.WarningColor else AppTheme.TextMuted
    ArgCard(
        title = houseLabel(virodha.obstructingHouse),
        icon = Icons.Outlined.Block,
        tint = tone,
        meta = stringResource(
            StringKeyUIExtra.ARGALA_OBSTRUCTS_FMT,
            virodha.obstructedArgalaHouse.localized()
        ),
        status = {
            StatusLine(
                label = stringResource(
                    if (virodha.isEffective) {
                        StringKeyUIExtra.ARGALA_EFFECTIVE
                    } else {
                        StringKeyUIExtra.ARGALA_NOT_EFFECTIVE
                    }
                ),
                color = tone
            )
        }
    ) {
        KitBody(text = virodha.description)
        KitDataRow(
            label = stringResource(StringKeyUIExtra.ARGALA_SIGNIFIES),
            value = houseSignification(virodha.obstructingHouse)
        )
        ArgPlanetChips(
            label = stringResource(StringKeyUIExtra.ARGALA_OBSTRUCTING_PLANETS),
            planets = virodha.obstructingPlanets,
            language = language
        )
        ArgMeterRow(
            label = stringResource(StringKeyUIExtra.ARGALA_OBSTRUCTION_LABEL),
            value = percentText(virodha.obstructionStrength),
            fraction = virodha.obstructionStrength.toFloat().coerceIn(0f, 1f),
            color = tone
        )
    }
}

@Composable
private fun ArgNetEffectCard(effective: EffectiveArgala) {
    val scale = maxOf(effective.netBeneficStrength, effective.netMaleficStrength, 1.0)
    ArgCard(
        title = stringResource(StringKeyDosha.ARGALA_NET_EFFECT),
        icon = Icons.Outlined.Balance,
        tint = AppTheme.AccentGold,
        status = {
            StatusLine(
                label = argNatureShortName(effective.dominantNature),
                color = argNatureColor(effective.dominantNature)
            )
        }
    ) {
        ArgMeterRow(
            label = stringResource(StringKeyUIExtra.ARGALA_BENEFIC_STRENGTH),
            value = decimalText(effective.netBeneficStrength),
            fraction = (effective.netBeneficStrength / scale).toFloat().coerceIn(0f, 1f),
            color = AppTheme.SuccessColor
        )
        ArgMeterRow(
            label = stringResource(StringKeyUIExtra.ARGALA_MALEFIC_STRENGTH),
            value = decimalText(effective.netMaleficStrength),
            fraction = (effective.netMaleficStrength / scale).toFloat().coerceIn(0f, 1f),
            color = AppTheme.WarningColor
        )
        KitInnerDivider()
        KitBody(text = effective.summary)
    }
}

/**
 * The one-word form of the nature, for the status line. The full form
 * ("Shubha Argala (Benefic)") is shown in the body as a data row, where it is
 * free to wrap.
 */
@Composable
private fun argNatureShortName(nature: ArgalaNature): String = stringResource(
    when (nature) {
        ArgalaNature.SHUBHA -> StringKeyDosha.ARGALA_POSITIVE
        ArgalaNature.ASHUBHA -> StringKeyDosha.ARGALA_NEGATIVE
        ArgalaNature.MIXED -> StringKeyDosha.ARGALA_MIXED
    }
)

// ============================================================================
// Planets
//
// This whole tab used to be one sentence. `PlanetArgalaResult` carries the
// argalas a planet receives and the obstructions that blunt them; the old file
// deleted the block that drew them and left a comment saying so.
// ============================================================================

private fun LazyListScope.argPlanetsTab(
    analysis: ArgalaAnalysis,
    selectedPlanet: Planet?,
    onSelectPlanet: (Planet) -> Unit,
    language: Language
) {
    val planets = analysis.planetArgalas.keys.toList()
    if (planets.isEmpty()) {
        item(key = "arg_planet_none") {
            KitCard {
                KitBody(text = stringResource(StringKeyUIExtra.ARGALA_NO_PLANET_INFLUENCES))
            }
        }
        return
    }

    val active = selectedPlanet?.takeIf { analysis.planetArgalas.containsKey(it) }
        ?: analysis.planetArgalas.maxByOrNull { it.value.netStrength }?.key
        ?: planets.first()

    argSection("arg_planet_label", StringKeyDosha.ARGALA_PLANET_CAUSES, count = planets.size)

    item(key = "arg_planet_picker") {
        ChipFlowRow {
            planets.forEach { planet ->
                ArgPlanetSelectChip(
                    planet = planet,
                    selected = planet == active,
                    onClick = { onSelectPlanet(planet) },
                    language = language
                )
            }
        }
    }

    val result = analysis.planetArgalas[active] ?: return
    val scale = analysis.planetArgalas.values
        .maxOfOrNull { kotlin.math.abs(it.netStrength) } ?: 1.0

    item(key = "arg_planet_head") {
        ArgPlanetHeaderCard(
            planet = active,
            result = result,
            scale = scale,
            language = language
        )
    }

    argSection(
        "arg_planet_infl_label",
        StringKeyUIExtra.ARGALA_INFLUENCES_RECEIVED,
        count = result.argalasReceived.size
    )
    if (result.argalasReceived.isEmpty()) {
        item(key = "arg_planet_infl_none") {
            KitCard { KitBody(text = stringResource(StringKeyUIExtra.ARGALA_NO_PLANET_INFLUENCES)) }
        }
    } else {
        val influenceScale = result.argalasReceived.maxOf { it.strength }
        items(result.argalasReceived.size, key = { "arg_planet_infl_$it" }) { index ->
            ArgInfluenceCard(
                influence = result.argalasReceived[index],
                scale = influenceScale,
                language = language
            )
        }
    }

    argSection(
        "arg_planet_vir_label",
        StringKeyUIExtra.ARGALA_OBSTRUCTIONS_RECEIVED,
        count = result.virodhasReceived.size
    )
    if (result.virodhasReceived.isEmpty()) {
        item(key = "arg_planet_vir_none") {
            KitCard { KitBody(text = stringResource(StringKeyUIExtra.ARGALA_NO_PLANET_OBSTRUCTIONS)) }
        }
    } else {
        items(result.virodhasReceived.size, key = { "arg_planet_vir_$it" }) { index ->
            ArgVirodhaCard(virodha = result.virodhasReceived[index], language = language)
        }
    }
}

/**
 * A selectable planet. No `planet.symbol`: none of the bundled faces carry the
 * astronomical glyphs, so the old chip fell through to whatever the system
 * could find and printed mojibake beside the name. A drawn dot in the planet's
 * own colour says the same thing and always renders.
 */
@Composable
private fun ArgPlanetSelectChip(
    planet: Planet,
    selected: Boolean,
    onClick: () -> Unit,
    language: Language
) {
    val tint = AppTheme.getPlanetColor(planet)
    Surface(
        onClick = onClick,
        color = if (selected) tint.copy(alpha = 0.16f) else AppTheme.ChipBackground,
        border = BorderStroke(
            if (selected) NeoVedicTokens.BorderWidth else NeoVedicTokens.HairlineWidth,
            if (selected) tint else AppTheme.BorderColor
        ),
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = planet.getLocalizedName(language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = if (selected) tint else AppTheme.TextSecondary
            )
        }
    }
}

@Composable
private fun ArgPlanetHeaderCard(
    planet: Planet,
    result: PlanetArgalaResult,
    scale: Double,
    language: Language
) {
    val tint = AppTheme.getPlanetColor(planet)
    KitCard {
        KitCardHeader(
            title = planet.getLocalizedName(language),
            meta = stringResource(StringKeyUIExtra.ARGALA_CAUSED_BY_PLANET),
            badge = { KitBadge(text = planet.localizedAbbr(), color = tint) },
            status = {
                StatusLine(
                    label = signedText(result.netStrength),
                    color = netTone(result.netStrength),
                    detail = stringResource(StringKeyUIExtra.ARGALA_NET_STRENGTH)
                )
            }
        )
        KitBody(text = result.interpretation)
        ArgSignedMeter(
            label = stringResource(StringKeyUIExtra.ARGALA_NET_STRENGTH),
            value = result.netStrength,
            scale = scale
        )
    }
}

// ============================================================================
// Reference
// ============================================================================

/**
 * The six classical points, scrollable, with the source named. The old dialog
 * showed one paragraph and a hardcoded English line — the six concept strings
 * had been written and translated months ago and never placed on screen.
 */
@Composable
private fun ArgalaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.CardBackground,
        title = {
            Text(
                text = stringResource(StringKeyDosha.ARGALA_ABOUT),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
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
                KitBody(text = stringResource(StringKeyDosha.ARGALA_ABOUT_DESC))
                KitFieldLabel(text = stringResource(StringKeyUIExtra.ARGALA_KEY_CONCEPTS))
                KitBullet(text = stringResource(StringKeyUIExtra.ARGALA_CONCEPT_1))
                KitBullet(text = stringResource(StringKeyUIExtra.ARGALA_CONCEPT_2))
                KitBullet(text = stringResource(StringKeyUIExtra.ARGALA_CONCEPT_3))
                KitBullet(text = stringResource(StringKeyUIExtra.ARGALA_CONCEPT_4))
                KitBullet(text = stringResource(StringKeyUIExtra.ARGALA_CONCEPT_5))
                KitBullet(text = stringResource(StringKeyUIExtra.ARGALA_CONCEPT_6))
                KitNote(
                    text = stringResource(StringKeyUIExtra.ARGALA_REFERENCE),
                    icon = Icons.Outlined.MenuBook
                )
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
