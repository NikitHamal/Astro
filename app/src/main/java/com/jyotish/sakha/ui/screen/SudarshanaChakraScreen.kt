package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.ChakraAnalysis
import com.jyotish.sakha.ephemeris.InfluenceNature
import com.jyotish.sakha.ephemeris.StrengthLevel
import com.jyotish.sakha.ephemeris.SudarshanaChakraDashaCalculator
import com.jyotish.sakha.ephemeris.SudarshanaChakraResult
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.KitFieldLabel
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
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sudarshana Chakra - one year of life read from three birth points at once.
 *
 * The lagna, the moon and the sun each advance one house per year, so the same
 * year of life carries three different readings. The screen keeps those three
 * side by side without ever cramming them onto one row: every chakra owns a
 * full-width card, every number sits on its own labelled line, and nothing is
 * clamped to a single line, so a long Devanagari phrase simply wraps.
 *
 * The year being read is a first-class control. Stepping to another year
 * recalculates off the frame thread and leaves the previous reading on screen
 * until the new one is ready, so the layout never collapses mid-scroll.
 */

private const val DOT_SEPARATOR = "  ·  "
private const val MIN_YEAR = 1
private const val MAX_YEAR = 100
private const val TIMELINE_BACK = 5
private const val TIMELINE_FORWARD = 10

/** One precomputed row of the timeline tab. */
private data class SudarshanaYear(
    val year: Int,
    val lagnaSign: ZodiacSign,
    val lagnaHouse: Int,
    val moonSign: ZodiacSign,
    val moonHouse: Int,
    val sunSign: ZodiacSign,
    val sunHouse: Int,
    val score: Double,
    val level: StrengthLevel
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudarshanaChakraScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.SUDARSHANA_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = LocalLanguage.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var expandedChakra by rememberSaveable { mutableIntStateOf(-1) }
    // 0 asks the calculator for the year of life that is running right now.
    var requestedYear by rememberSaveable { mutableIntStateOf(0) }
    var presentYear by remember(chart) { mutableIntStateOf(0) }
    var outcome by remember(chart, language) {
        mutableStateOf<Result<SudarshanaChakraResult>?>(null)
    }
    var timeline by remember(chart, language) {
        mutableStateOf<List<SudarshanaYear>?>(null)
    }

    // The reading for the selected year. The previous result deliberately stays
    // on screen while this runs, so stepping years does not flash an empty page.
    LaunchedEffect(chart, language, requestedYear) {
        val computed = withContext(Dispatchers.Default) {
            runCatching {
                SudarshanaChakraDashaCalculator.calculateSudarshanaChakra(
                    chart = chart,
                    targetAge = requestedYear,
                    language = language
                )
            }
        }
        // The calculator owns the definition of "this year of life"; the screen
        // reads it back rather than keeping a second, different age formula.
        if (requestedYear == 0) presentYear = computed.getOrNull()?.currentAge ?: 0
        outcome = computed
    }

    // Sixteen years is sixteen full calculations, so only pay for them once and
    // only when the timeline tab is actually opened.
    LaunchedEffect(chart, language, presentYear, selectedTab) {
        if (selectedTab != 1 || presentYear <= 0 || timeline != null) return@LaunchedEffect
        timeline = withContext(Dispatchers.Default) {
            val first = (presentYear - TIMELINE_BACK).coerceAtLeast(MIN_YEAR)
            val last = (presentYear + TIMELINE_FORWARD).coerceAtMost(MAX_YEAR)
            (first..last).mapNotNull { year ->
                runCatching {
                    val reading = SudarshanaChakraDashaCalculator.calculateSudarshanaChakra(
                        chart = chart,
                        targetAge = year,
                        language = language
                    )
                    SudarshanaYear(
                        year = year,
                        lagnaSign = reading.lagnaChakra.activeSign,
                        lagnaHouse = reading.lagnaChakra.activeHouse,
                        moonSign = reading.chandraChakra.activeSign,
                        moonHouse = reading.chandraChakra.activeHouse,
                        sunSign = reading.suryaChakra.activeSign,
                        sunHouse = reading.suryaChakra.activeHouse,
                        score = reading.synthesis.combinedStrengthScore,
                        level = reading.synthesis.combinedStrengthScore.toStrengthLevel()
                    )
                }.getOrNull()
            }
        }
    }

    val result = outcome?.getOrNull()

    val tabs = listOf(
        TabItem(title = StringResources.get(StringKeyDosha.SUDARSHANA_TRIPLE_VIEW, language)),
        TabItem(title = StringResources.get(StringKeyDosha.SCREEN_TIMELINE, language)),
        TabItem(title = StringResources.get(StringKeyDosha.SCREEN_INTERPRETATION, language))
    )

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.SUDARSHANA_TITLE),
                subtitle = chart.birthData.name,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                outcome == null -> CalculatingState(
                    label = stringResource(StringKeyDosha.SCREEN_CALCULATING),
                    modifier = Modifier.padding(top = ScreenSpacing.SectionGap)
                )

                result == null -> NeoVedicEmptyState(
                    title = stringResource(StringKeyUIExtra.SUD_ERROR),
                    subtitle = outcome?.exceptionOrNull()?.message
                        ?: stringResource(StringKeyUICommon.NO_DATA),
                    icon = Icons.Outlined.Warning
                )

                else -> {
                    ModernPillTabRow(
                        tabs = tabs,
                        selectedIndex = selectedTab,
                        onTabSelected = { selectedTab = it },
                        modifier = Modifier.padding(
                            horizontal = NeoVedicTokens.ScreenPadding,
                            vertical = NeoVedicTokens.SpaceXS
                        )
                    )
                    // The timeline is far longer than the other two tabs; a
                    // shared scroll position would drop them mid-page.
                    key(selectedTab) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = screenContentPadding(),
                            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                        ) {
                            when (selectedTab) {
                                0 -> tripleViewItems(
                                    result = result,
                                    presentYear = presentYear,
                                    expandedChakra = expandedChakra,
                                    onStep = { requestedYear = it },
                                    onReturnToPresent = { requestedYear = 0 },
                                    onToggleChakra = { index ->
                                        expandedChakra = if (expandedChakra == index) -1 else index
                                    }
                                )

                                1 -> timelineItems(
                                    timeline = timeline,
                                    presentYear = presentYear,
                                    selectedYear = result.currentAge,
                                    onSelect = { year ->
                                        requestedYear = if (year == presentYear) 0 else year
                                        selectedTab = 0
                                    }
                                )

                                else -> interpretationItems(
                                    result = result,
                                    presentYear = presentYear,
                                    onStep = { requestedYear = it },
                                    onReturnToPresent = { requestedYear = 0 }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------- small helpers

/** The synthesis only hands back a score, so the band is derived the same way. */
private fun Double.toStrengthLevel(): StrengthLevel = when {
    this >= 75.0 -> StrengthLevel.EXCELLENT
    this >= 60.0 -> StrengthLevel.GOOD
    this >= 40.0 -> StrengthLevel.MODERATE
    this >= 25.0 -> StrengthLevel.WEAK
    else -> StrengthLevel.VERY_WEAK
}

@Composable
private fun strengthLabel(level: StrengthLevel): String = when (level) {
    StrengthLevel.EXCELLENT -> stringResource(StringKeyDosha.SUDARSHANA_EXCELLENT)
    StrengthLevel.GOOD -> stringResource(StringKeyDosha.SUDARSHANA_GOOD)
    StrengthLevel.MODERATE -> stringResource(StringKeyDosha.SUDARSHANA_MODERATE)
    StrengthLevel.WEAK -> stringResource(StringKeyDosha.SUDARSHANA_WEAK)
    StrengthLevel.VERY_WEAK -> stringResource(StringKeyDosha.SUDARSHANA_VERY_WEAK)
}

@Composable
private fun strengthTone(level: StrengthLevel): Color = when (level) {
    StrengthLevel.EXCELLENT, StrengthLevel.GOOD -> AppTheme.SuccessColor
    StrengthLevel.MODERATE -> AppTheme.WarningColor
    StrengthLevel.WEAK, StrengthLevel.VERY_WEAK -> AppTheme.ErrorColor
}

@Composable
private fun natureLabel(nature: InfluenceNature): String = when (nature) {
    InfluenceNature.STRONGLY_POSITIVE ->
        stringResource(StringKeyUIExtra.SUD_NATURE_STRONGLY_POSITIVE)
    InfluenceNature.POSITIVE -> stringResource(StringKeyUIExtra.SUD_NATURE_POSITIVE)
    InfluenceNature.MIXED -> stringResource(StringKeyUIExtra.SUD_NATURE_MIXED)
    InfluenceNature.CHALLENGING -> stringResource(StringKeyUIExtra.SUD_NATURE_CHALLENGING)
    InfluenceNature.STRONGLY_CHALLENGING ->
        stringResource(StringKeyUIExtra.SUD_NATURE_STRONGLY_CHALLENGING)
}

@Composable
private fun natureTone(nature: InfluenceNature): Color = when (nature) {
    InfluenceNature.STRONGLY_POSITIVE, InfluenceNature.POSITIVE -> AppTheme.SuccessColor
    InfluenceNature.MIXED -> AppTheme.WarningColor
    InfluenceNature.CHALLENGING, InfluenceNature.STRONGLY_CHALLENGING -> AppTheme.ErrorColor
}

@Composable
private fun percentLabel(fraction: Float): String =
    (fraction * 100f).toInt().localized() + "%"

@Composable
private fun houseLabel(house: Int): String =
    stringResource(StringKeyUIExtra.ASK_HOUSE_FMT, house.localized())

@Composable
private fun yearLabel(year: Int): String =
    stringResource(StringKeyUIExtra.SUD_YEAR_FMT, year.localized())

/**
 * Label left, value right. Both sides wrap onto as many lines as they need,
 * which is what stops a long Devanagari value from being clipped.
 */
@Composable
private fun LabelValueRow(
    label: String,
    value: String,
    valueColor: Color = AppTheme.TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontFamily = PoppinsFontFamily,
            fontSize = NeoVedicFontSizes.S13,
            color = AppTheme.TextMuted
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f, fill = false),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S14,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}

/**
 * A labelled meter. The number sits beside its label on a full-width row rather
 * than inside the bar, so the fill can never clip it.
 */
@Composable
private fun MeterRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        LabelValueRow(label = label, value = value, valueColor = color)
        KitMeter(fraction = fraction, color = color, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ThemeChip(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .clip(RoundedCornerShape(NeoVedicTokens.ChipCornerRadius))
            .background(AppTheme.ChipBackground)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        fontFamily = PoppinsFontFamily,
        fontSize = NeoVedicFontSizes.S13,
        color = AppTheme.TextSecondary
    )
}

/** A text-labelled step button. Nothing here depends on an icon to be read. */
@Composable
private fun StepButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Text(
            text = label,
            fontFamily = PoppinsFontFamily,
            fontSize = NeoVedicFontSizes.S13,
            color = if (enabled) AppTheme.TextPrimary else AppTheme.TextSubtle,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * The year being read, plus the controls that move it. Sits at the top of both
 * year-scoped tabs so the reader always knows which year is on screen.
 */
@Composable
private fun YearCard(
    result: SudarshanaChakraResult,
    presentYear: Int,
    onStep: (Int) -> Unit,
    onReturnToPresent: () -> Unit
) {
    val year = result.currentAge
    val isPresent = presentYear > 0 && year == presentYear
    val score = result.synthesis.combinedStrengthScore
    val level = score.toStrengthLevel()
    val tone = strengthTone(level)
    val statusSlot: (@Composable () -> Unit)? = if (isPresent) {
        {
            StatusLine(
                label = stringResource(StringKeyDosha.CURRENT_LABEL),
                color = AppTheme.SuccessColor
            )
        }
    } else {
        null
    }

    KitCard {
        KitCardHeader(
            title = yearLabel(year),
            meta = strengthLabel(level),
            badge = { KitBadge(text = year.localized(), color = tone) },
            status = statusSlot
        )
        MeterRow(
            label = stringResource(StringKeyDosha.SUDARSHANA_COMBINED_STRENGTH),
            value = percentLabel((score / 100.0).toFloat()),
            fraction = (score / 100.0).toFloat(),
            color = tone
        )
        KitBody(text = result.synthesis.overallAssessment)
        KitInnerDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            StepButton(
                label = stringResource(StringKeyDosha.SUDARSHANA_PREVIOUS_YEAR),
                enabled = year > MIN_YEAR,
                onClick = { onStep((year - 1).coerceAtLeast(MIN_YEAR)) },
                modifier = Modifier.weight(1f)
            )
            StepButton(
                label = stringResource(StringKeyDosha.SUDARSHANA_NEXT_YEAR),
                enabled = year < MAX_YEAR,
                onClick = { onStep((year + 1).coerceAtMost(MAX_YEAR)) },
                modifier = Modifier.weight(1f)
            )
        }
        if (!isPresent) {
            KitNote(
                text = stringResource(StringKeyUIExtra.SUD_RETURN_NOTE),
                icon = Icons.Outlined.Info
            )
            TextButton(
                onClick = onReturnToPresent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(StringKeyUIExtra.SUD_GO_TO_CURRENT),
                    fontFamily = PoppinsFontFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    color = AppTheme.AccentPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ---------------------------------------------------------- triple view tab

private fun LazyListScope.tripleViewItems(
    result: SudarshanaChakraResult,
    presentYear: Int,
    expandedChakra: Int,
    onStep: (Int) -> Unit,
    onReturnToPresent: () -> Unit,
    onToggleChakra: (Int) -> Unit
) {
    item(key = "year") {
        YearCard(
            result = result,
            presentYear = presentYear,
            onStep = onStep,
            onReturnToPresent = onReturnToPresent
        )
    }

    item(key = "chakras-label") {
        SectionLabel(title = stringResource(StringKeyDosha.SUDARSHANA_PERSPECTIVES_TITLE))
    }

    item(key = "chakra-lagna") {
        ChakraCard(
            chakra = result.lagnaChakra,
            title = stringResource(StringKeyDosha.SUDARSHANA_LAGNA_CHAKRA),
            description = stringResource(StringKeyDosha.SUDARSHANA_LAGNA_CHAKRA_DESC),
            expanded = expandedChakra == 0,
            onToggle = { onToggleChakra(0) }
        )
    }

    item(key = "chakra-chandra") {
        ChakraCard(
            chakra = result.chandraChakra,
            title = stringResource(StringKeyDosha.SUDARSHANA_CHANDRA_CHAKRA),
            description = stringResource(StringKeyDosha.SUDARSHANA_MOON_CHAKRA_DESC),
            expanded = expandedChakra == 1,
            onToggle = { onToggleChakra(1) }
        )
    }

    item(key = "chakra-surya") {
        ChakraCard(
            chakra = result.suryaChakra,
            title = stringResource(StringKeyDosha.SUDARSHANA_SURYA_CHAKRA),
            description = stringResource(StringKeyDosha.SUDARSHANA_SUN_CHAKRA_DESC),
            expanded = expandedChakra == 2,
            onToggle = { onToggleChakra(2) }
        )
    }

    item(key = "birth-reference") { BirthReferenceCard(result) }
}

/**
 * One chakra. The header carries the active house, the sign and the score; the
 * expanded body carries every field the calculator produced for it, one
 * labelled row or bullet at a time.
 */
@Composable
private fun ChakraCard(
    chakra: ChakraAnalysis,
    title: String,
    description: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val level = chakra.strength.level
    val tone = strengthTone(level)
    val fraction = (chakra.strength.score / 100.0).toFloat()

    KitCard(
        onClick = onToggle,
        border = if (expanded) AppTheme.AccentPrimary else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = title,
            meta = description,
            badge = { KitBadge(text = chakra.activeHouse.localized(), color = tone) },
            status = {
                StatusLine(label = strengthLabel(level), color = tone)
            }
        )
        MeterRow(
            label = stringResource(StringKeyUICommon.STRENGTH),
            value = percentLabel(fraction),
            fraction = fraction,
            color = tone
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.SUDARSHANA_ACTIVE_HOUSE),
            value = houseLabel(chakra.activeHouse)
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.SUDARSHANA_ACTIVE_SIGN),
            value = chakra.activeSign.localizedName()
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.SUDARSHANA_SIGN_LORD),
            value = stringResource(chakra.signLord.stringKey)
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.SUDARSHANA_CYCLE_NUMBER),
            value = chakra.cycleNumber.localized()
        )
        KitBody(text = chakra.houseSignificance.description)
        KitNote(
            text = if (expanded) {
                stringResource(StringKeyUIExtra.SUD_TAP_COLLAPSE)
            } else {
                stringResource(StringKeyUIExtra.SUD_TAP_EXPAND)
            }
        )

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_HOUSE_THEMES))
            chakra.houseSignificance.primaryThemes.forEach { theme ->
                KitBullet(text = theme)
            }
            if (chakra.houseSignificance.secondaryThemes.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyUIExtra.SUD_SECONDARY_THEMES))
                ChipFlowRow {
                    chakra.houseSignificance.secondaryThemes.forEach { theme ->
                        ThemeChip(text = theme)
                    }
                }
            }
            if (chakra.houseSignificance.karakas.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyUIExtra.SUD_KARAKAS))
                ChipFlowRow {
                    chakra.houseSignificance.karakas.forEach { karaka ->
                        ThemeChip(text = stringResource(karaka.stringKey))
                    }
                }
            }

            KitInnerDivider()
            val lordPosition = chakra.signLordPosition
            if (lordPosition != null) {
                LabelValueRow(
                    label = stringResource(StringKeyUIExtra.SUD_LORD_PLACEMENT),
                    value = houseLabel(lordPosition.house) +
                        DOT_SEPARATOR +
                        lordPosition.sign.localizedName()
                )
            }

            KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_PLANETS_IN_SIGN))
            if (chakra.planetsInSign.isEmpty()) {
                KitNote(text = stringResource(StringKeyUIExtra.SUD_NO_PLANETS))
            } else {
                chakra.planetsInSign.forEach { position ->
                    val retrograde = if (position.isRetrograde) {
                        DOT_SEPARATOR + stringResource(StringKey.PLANET_RETROGRADE)
                    } else {
                        ""
                    }
                    LabelValueRow(
                        label = stringResource(position.planet.stringKey),
                        value = position.degree.toInt().localized() + "° " +
                            position.minutes.toInt().localized() + "'" + retrograde
                    )
                }
            }

            KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_ASPECTS_RECEIVED))
            if (chakra.aspectingPlanets.isEmpty()) {
                KitNote(text = stringResource(StringKeyUIExtra.SUD_NO_ASPECTS))
            } else {
                chakra.aspectingPlanets.forEach { aspect ->
                    val quality = if (aspect.isBenefic) {
                        stringResource(StringKeyUIExtra.SUD_BENEFIC)
                    } else {
                        stringResource(StringKeyUIExtra.SUD_MALEFIC)
                    }
                    LabelValueRow(
                        label = stringResource(aspect.planet.stringKey),
                        value = aspect.fromSign.localizedName() +
                            DOT_SEPARATOR + quality +
                            DOT_SEPARATOR + percentLabel(aspect.aspectStrength.toFloat()),
                        valueColor = if (aspect.isBenefic) {
                            AppTheme.SuccessColor
                        } else {
                            AppTheme.WarningColor
                        }
                    )
                }
            }

            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyUIExtra.SUD_INFLUENCE))
            StatusLine(
                label = natureLabel(chakra.planetaryInfluences.nature),
                color = natureTone(chakra.planetaryInfluences.nature)
            )
            LabelValueRow(
                label = stringResource(StringKeyUIExtra.SUD_BENEFICS),
                value = chakra.planetaryInfluences.beneficCount.localized()
            )
            LabelValueRow(
                label = stringResource(StringKeyUIExtra.SUD_MALEFICS),
                value = chakra.planetaryInfluences.maleficCount.localized()
            )
            chakra.planetaryInfluences.effects.forEach { effect ->
                KitBullet(text = effect)
            }

            if (chakra.signEffects.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyUIExtra.SUD_SIGN_EFFECTS))
                chakra.signEffects.forEach { effect ->
                    KitBullet(text = effect)
                }
            }

            if (chakra.strength.factors.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyUIExtra.SUD_STRENGTH_FACTORS))
                chakra.strength.factors.forEach { factor ->
                    KitBullet(text = factor)
                }
            }
        }
    }
}

/** The three birth points the houses are counted from. */
@Composable
private fun BirthReferenceCard(result: SudarshanaChakraResult) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.SUDARSHANA_BIRTH_REF_TITLE),
            meta = stringResource(StringKeyDosha.SUDARSHANA_BIRTH_REF_DESC)
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.LAGNA_LABEL),
            value = result.lagnaReference.localizedName()
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.MOON_LABEL),
            value = result.moonReference.localizedName()
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.SUN_LABEL),
            value = result.sunReference.localizedName()
        )
        KitNote(text = stringResource(StringKeyUIExtra.SUD_REFERENCE_NOTE))
    }
}

// ------------------------------------------------------------- timeline tab

private fun LazyListScope.timelineItems(
    timeline: List<SudarshanaYear>?,
    presentYear: Int,
    selectedYear: Int,
    onSelect: (Int) -> Unit
) {
    if (timeline == null) {
        item(key = "timeline-loading") {
            CalculatingState(label = stringResource(StringKeyDosha.SCREEN_CALCULATING))
        }
        return
    }

    item(key = "timeline-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.SCREEN_TIMELINE),
            count = timeline.size
        )
    }
    item(key = "timeline-note") {
        KitNote(
            text = stringResource(StringKeyUIExtra.SUD_TIMELINE_NOTE),
            icon = Icons.Outlined.Info
        )
    }

    items(count = timeline.size, key = { index -> "year-" + index }) { index ->
        val entry = timeline[index]
        TimelineYearCard(
            entry = entry,
            isPresent = entry.year == presentYear,
            isSelected = entry.year == selectedYear,
            onClick = { onSelect(entry.year) }
        )
    }
}

@Composable
private fun TimelineYearCard(
    entry: SudarshanaYear,
    isPresent: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tone = strengthTone(entry.level)
    val fraction = (entry.score / 100.0).toFloat()
    val statusSlot: (@Composable () -> Unit)? = if (isPresent) {
        {
            StatusLine(
                label = stringResource(StringKeyDosha.CURRENT_LABEL),
                color = AppTheme.SuccessColor
            )
        }
    } else {
        null
    }

    KitCard(
        onClick = onClick,
        border = if (isSelected) AppTheme.AccentPrimary else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = yearLabel(entry.year),
            meta = strengthLabel(entry.level),
            badge = { KitBadge(text = entry.year.localized(), color = tone) },
            status = statusSlot
        )
        MeterRow(
            label = stringResource(StringKeyDosha.SUDARSHANA_COMBINED_STRENGTH),
            value = percentLabel(fraction),
            fraction = fraction,
            color = tone
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.LAGNA_LABEL),
            value = entry.lagnaSign.localizedName() + DOT_SEPARATOR + houseLabel(entry.lagnaHouse)
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.MOON_LABEL),
            value = entry.moonSign.localizedName() + DOT_SEPARATOR + houseLabel(entry.moonHouse)
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.SUN_LABEL),
            value = entry.sunSign.localizedName() + DOT_SEPARATOR + houseLabel(entry.sunHouse)
        )
    }
}

// ------------------------------------------------------- interpretation tab

private fun LazyListScope.interpretationItems(
    result: SudarshanaChakraResult,
    presentYear: Int,
    onStep: (Int) -> Unit,
    onReturnToPresent: () -> Unit
) {
    item(key = "year") {
        YearCard(
            result = result,
            presentYear = presentYear,
            onStep = onStep,
            onReturnToPresent = onReturnToPresent
        )
    }

    item(key = "synthesis-label") {
        SectionLabel(title = stringResource(StringKeyDosha.SUDARSHANA_SYNTHESIS))
    }
    item(key = "focus") { FocusCard(result) }
    item(key = "themes") { ThemesCard(result) }
    item(key = "contributions") { ContributionsCard(result) }
    item(key = "progression") { ProgressionCard(result) }

    if (result.recommendations.isNotEmpty()) {
        item(key = "recommendations-label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.SCREEN_RECOMMENDATIONS),
                count = result.recommendations.size
            )
        }
        item(key = "recommendations") {
            KitCard {
                result.recommendations.forEach { recommendation ->
                    KitBullet(text = recommendation)
                }
            }
        }
    }

    item(key = "about") { AboutCard() }
}

@Composable
private fun FocusCard(result: SudarshanaChakraResult) {
    KitCard {
        KitCardHeader(title = stringResource(StringKeyUIExtra.SUD_FOCUS))
        LabelValueRow(
            label = stringResource(StringKeyDosha.SUDARSHANA_PRIMARY_FOCUS),
            value = result.synthesis.primaryFocus
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.SUDARSHANA_SECONDARY_FOCUS),
            value = result.synthesis.secondaryFocus
        )
    }
}

@Composable
private fun ThemesCard(result: SudarshanaChakraResult) {
    val common = result.synthesis.commonThemes
    val conflicting = result.synthesis.conflictingThemes

    KitCard {
        KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_COMMON_THEMES))
        if (common.isEmpty()) {
            KitNote(text = stringResource(StringKeyUICommon.NO_DATA))
        } else {
            common.forEach { theme ->
                KitBullet(text = theme, markerColor = AppTheme.SuccessColor)
            }
        }

        KitInnerDivider()
        KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_CONFLICTING_THEMES))
        if (conflicting.isEmpty()) {
            KitNote(text = stringResource(StringKeyUICommon.NO_DATA))
        } else {
            conflicting.forEach { theme ->
                KitBullet(text = theme, markerColor = AppTheme.WarningColor)
            }
        }
    }
}

@Composable
private fun ContributionsCard(result: SudarshanaChakraResult) {
    KitCard {
        KitCardHeader(title = stringResource(StringKeyUIExtra.SUD_CONTRIBUTIONS))
        KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_LAGNA_INFLUENCE))
        KitBody(text = result.synthesis.lagnaContribution)
        KitInnerDivider()
        KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_CHANDRA_INFLUENCE))
        KitBody(text = result.synthesis.chandraContribution)
        KitInnerDivider()
        KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_SURYA_INFLUENCE))
        KitBody(text = result.synthesis.suryaContribution)
    }
}

@Composable
private fun ProgressionCard(result: SudarshanaChakraResult) {
    val progression = result.yearlyProgression
    val previous = progression.previousYearSummary

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.SUDARSHANA_YEARLY_PROGRESSION),
            meta = progression.trend
        )
        if (previous != null) {
            KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_PREVIOUS_YEAR))
            KitBody(text = previous)
            KitInnerDivider()
        }
        KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_CURRENT_YEAR))
        KitBody(text = progression.currentYearSummary, color = AppTheme.TextPrimary)
        KitInnerDivider()
        KitFieldLabel(text = stringResource(StringKeyDosha.SUDARSHANA_NEXT_YEAR))
        KitBody(text = progression.nextYearSummary)
    }
}

@Composable
private fun AboutCard() {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.SUDARSHANA_ABOUT_TITLE),
            meta = stringResource(StringKeyDosha.SUDARSHANA_SUBTITLE)
        )
        KitBody(text = stringResource(StringKeyDosha.SUDARSHANA_ABOUT_DESC))
        KitBody(text = stringResource(StringKeyDosha.SUDARSHANA_COMBINED_NOTE))
        KitNote(
            text = stringResource(StringKeyUIExtra.SUD_REFERENCE_NOTE),
            icon = Icons.Outlined.Info
        )
    }
}
