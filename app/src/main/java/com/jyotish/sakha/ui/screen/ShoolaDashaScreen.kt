package com.jyotish.sakha.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAdvanced
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.shoola.DashaDirection
import com.jyotish.sakha.ephemeris.shoola.HealthSeverity
import com.jyotish.sakha.ephemeris.shoola.HealthVulnerabilityPeriod
import com.jyotish.sakha.ephemeris.shoola.LongevityAssessment
import com.jyotish.sakha.ephemeris.shoola.LongevityCategory
import com.jyotish.sakha.ephemeris.shoola.PeriodNature
import com.jyotish.sakha.ephemeris.shoola.RemedyType
import com.jyotish.sakha.ephemeris.shoola.ShoolaAntardasha
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaPeriod
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaResult
import com.jyotish.sakha.ephemeris.shoola.ShoolaRemedy
import com.jyotish.sakha.ephemeris.shoola.ShoolaRuleApplication
import com.jyotish.sakha.ephemeris.shoola.TriMurtiAnalysis
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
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
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.WarningDark
import com.jyotish.sakha.ui.viewmodel.ShoolaDashaUiState
import com.jyotish.sakha.ui.viewmodel.ShoolaDashaViewModel
import com.jyotish.sakha.util.TimezoneSanitizer
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private fun shoolaLocale(language: Language): Locale =
    if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH

private fun shoolaMonthYearFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy", shoolaLocale(language))

@Composable
private fun rememberZonedNow(
    zoneId: ZoneId,
    refreshMs: Long = 60_000L
): LocalDateTime {
    val now by produceState(initialValue = LocalDateTime.now(zoneId), key1 = zoneId) {
        while (true) {
            value = LocalDateTime.now(zoneId)
            delay(refreshMs)
        }
    }
    return now
}

private fun isShoolaPeriodActive(period: ShoolaDashaPeriod, asOf: LocalDateTime): Boolean =
    !asOf.isBefore(period.startDate) && asOf.isBefore(period.endDate)

private fun shoolaProgress(start: LocalDateTime, end: LocalDateTime, asOf: LocalDateTime): Double {
    if (asOf.isBefore(start)) return 0.0
    if (!asOf.isBefore(end)) return 1.0
    val total = ChronoUnit.SECONDS.between(start, end).coerceAtLeast(1L)
    val elapsed = ChronoUnit.SECONDS.between(start, asOf).coerceAtLeast(0L)
    return (elapsed.toDouble() / total.toDouble()).coerceIn(0.0, 1.0)
}

private fun resolveZoneId(timezone: String?): ZoneId =
    TimezoneSanitizer.resolveZoneIdOrNull(timezone) ?: ZoneId.systemDefault()

/**
 * Shoola Dasha — the Jaimini sign dasha used for health and critical events.
 *
 * Rebuilt by hand. What was wrong with the previous screen:
 *
 *  * **Each tab was a single `item { }`** inside one `LazyColumn`, so nothing
 *    virtualised and every section re-applied its own `padding(horizontal =
 *    16.dp)`. Content now enters the list as real items under one
 *    `screenContentPadding()`.
 *  * **Eight `softWrap = false` chips and ten one-line clamps.** Every verdict
 *    word — period nature, health severity, remedy type, status — was typeset
 *    inside a chip that refused to wrap, sharing a row with a title and a
 *    chevron. They are `StatusLine`s now, each on its own baseline.
 *  * **Arrow glyphs as data.** The dasha direction was shown as "↻" or "↺" —
 *    characters with no coverage in Poppins, Cinzel or Space Grotesk, so
 *    Android fell back per glyph. The direction now reads as words.
 *  * **`"✓"` and `"⚠"` bullets** in the longevity factor lists had the same
 *    problem. Replaced with `KitBullet` and real vector icons.
 *  * **Truncation as layout.** `startingSign.displayName.take(3)` and
 *    `period.sign.displayName.take(2)` cut sign names to fit a stat card and a
 *    44dp disc; on a Devanagari name `.take(2)` splits a consonant from its
 *    vowel sign and draws a dotted circle. Names are shown whole.
 *  * **English leaked into Nepali.** `"${sign.displayName} Dasha"`,
 *    `"${sign.displayName} Period"` and every `ZodiacSign`/`Planet`
 *    `.displayName` bypassed `getLocalizedName(language)`.
 *  * **`SpaceEvenly` label-over-value pairs** with no width guarantee wrapped
 *    a Nepali label onto three lines. They are `KitDataRow`s now.
 *  * **A nested `LazyRow`** of planet chips inside a vertically scrolling card;
 *    now a wrapping `ChipFlowRow`.
 *  * **Twenty-six `MaterialTheme.typography` styles** in a screen whose
 *    neighbours all use the app's own scale.
 *
 * Data the calculator produced and the screen never rendered: the overall
 * assessment, system applicability, all three Tri-Murti interpretations, the
 * Rudra type, the secondary Rudra, the estimated longevity range, every
 * applied Jaimini rule, the entire antardasha level, period durations, the
 * full vulnerability list, and each vulnerability's concerns, recommendations
 * and antardasha sign.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoolaDashaScreen(
    chart: VedicChart?,
    onBack: () -> Unit,
    viewModel: ShoolaDashaViewModel = hiltViewModel()
) {
    val language = LocalLanguage.current
    val uiState by viewModel.uiState.collectAsState()
    val zoneId = remember(chart?.birthData?.timezone) { resolveZoneId(chart?.birthData?.timezone) }
    val asOf = rememberZonedNow(zoneId)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showInfoDialog by rememberSaveable { mutableStateOf(false) }

    val tabs = listOf(
        TabItem(title = stringResource(StringKeyAdvanced.SHOOLA_TAB_OVERVIEW)),
        TabItem(title = stringResource(StringKeyAdvanced.SHOOLA_TAB_PERIODS)),
        TabItem(title = stringResource(StringKeyAdvanced.SHOOLA_TAB_HEALTH)),
        TabItem(title = stringResource(StringKeyAdvanced.SHOOLA_TAB_REMEDIES))
    )

    LaunchedEffect(chart) {
        viewModel.loadShoolaDasha(chart, language)
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyAdvanced.SHOOLA_TITLE),
                subtitle = chart?.birthData?.name ?: stringResource(StringKeyMatch.MISC_UNKNOWN),
                onBack = onBack,
                actionIcon = Icons.Outlined.Info,
                onAction = { showInfoDialog = true }
            )
        }
    ) { paddingValues ->
        when (val state = uiState) {
            is ShoolaDashaUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CalculatingState(label = stringResource(StringKeyAdvanced.COMMON_LOADING))
                }
            }

            is ShoolaDashaUiState.Error -> {
                ShoolaStateBlock(
                    modifier = Modifier.padding(paddingValues),
                    icon = Icons.Default.Warning,
                    tone = AppTheme.ErrorColor,
                    title = stringResource(StringKeyAdvanced.SHOOLA_UNABLE_CALCULATE),
                    body = state.message
                )
            }

            is ShoolaDashaUiState.Idle -> {
                ShoolaStateBlock(
                    modifier = Modifier.padding(paddingValues),
                    icon = Icons.Outlined.AccessTime,
                    tone = AppTheme.TextMuted,
                    title = stringResource(StringKeyAdvanced.SHOOLA_TITLE),
                    body = stringResource(StringKeyAnalysis.TRANSIT_SELECT_CHART)
                )
            }

            is ShoolaDashaUiState.Success -> {
                val result = state.result
                val current = remember(result, asOf) {
                    result.mahadashas.find { period -> isShoolaPeriodActive(period, asOf) }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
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
                            0 -> overviewTab(result, language, current, asOf)
                            1 -> periodsTab(result, language, asOf)
                            2 -> healthTab(result, language, current)
                            else -> remediesTab(result, language)
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        ShoolaInfoDialog(onDismiss = { showInfoDialog = false })
    }
}

// ---------------------------------------------------------------------------
// Overview
// ---------------------------------------------------------------------------

private fun LazyListScope.overviewTab(
    result: ShoolaDashaResult,
    language: Language,
    current: ShoolaDashaPeriod?,
    asOf: LocalDateTime
) {
    item(key = "ov-longevity") { LongevityCard(result.longevityAssessment, language) }
    item(key = "ov-summary") { OverallAssessmentCard(result, language) }
    if (current != null) {
        item(key = "ov-current") { CurrentPeriodCard(current, language, asOf) }
    }
    if (result.antardashas.isNotEmpty()) {
        item(key = "ov-antar-label") {
            SectionLabel(
                title = stringResource(StringKeyAdvanced.SHOOLA_SUB_PERIODS),
                count = result.antardashas.size
            )
        }
        item(key = "ov-antar") { AntardashaCard(result.antardashas, result.currentAntardasha, language, asOf) }
    }
    item(key = "ov-trimurti") { TriMurtiCard(result.triMurti, language) }
    item(key = "ov-frame") { DashaFrameCard(result, language) }
}

/**
 * Longevity. Was a centred 72dp disc over a Cinzel word over a range over a
 * paragraph, all centre-aligned inside a tinted card — and it printed
 * `category.yearsRange` ("32-70") while the calculator's own
 * `estimatedRange` string sat unused.
 */
@Composable
private fun LongevityCard(longevity: LongevityAssessment, language: Language) {
    val tone = longevityColor(longevity.category)
    val categoryName = if (language == Language.NEPALI) {
        longevity.category.displayNameNe
    } else {
        longevity.category.displayName
    }
    val range = if (language == Language.NEPALI) longevity.estimatedRangeNe else longevity.estimatedRange

    KitCard(
        background = tone.copy(alpha = 0.07f),
        border = tone.copy(alpha = 0.30f)
    ) {
        KitCardHeader(
            title = categoryName,
            meta = stringResource(StringKeyAdvanced.SHOOLA_LONGEVITY_CATEGORY),
            badge = { KitIconBadge(icon = Icons.Outlined.Favorite, color = tone, size = 52.dp) }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_LONGEVITY_RANGE),
            value = range.ifBlank { longevity.category.yearsRange },
            valueColor = tone
        )
        KitBody(if (language == Language.NEPALI) longevity.interpretationNe else longevity.interpretation)
    }
}

/**
 * The calculator writes an overall assessment and an applicability score and
 * the old screen showed neither.
 */
@Composable
private fun OverallAssessmentCard(result: ShoolaDashaResult, language: Language) {
    val applicability = result.systemApplicability.coerceIn(0.0, 1.0)
    val applicabilityLabel = when {
        applicability >= 0.66 -> stringResource(StringKeyAdvanced.SHOOLA_APPLICABILITY_HIGH)
        applicability >= 0.33 -> stringResource(StringKeyAdvanced.SHOOLA_APPLICABILITY_MEDIUM)
        else -> stringResource(StringKeyAdvanced.SHOOLA_APPLICABILITY_LOW)
    }
    val applicabilityTone = when {
        applicability >= 0.66 -> AppTheme.SuccessColor
        applicability >= 0.33 -> AppTheme.AccentGold
        else -> AppTheme.TextMuted
    }
    val summary = if (language == Language.NEPALI) result.overallAssessmentNe else result.overallAssessment

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAdvanced.SHOOLA_OVERALL_ASSESSMENT),
            badge = { KitIconBadge(icon = Icons.Outlined.Psychology, color = AppTheme.AccentGold) },
            status = { StatusLine(label = applicabilityLabel, color = applicabilityTone) }
        )
        if (summary.isNotBlank()) {
            KitBody(summary)
        }
        KitInnerDivider()
        ShoolaMeterRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_SYSTEM_APPLICABILITY),
            value = percentText((applicability * 100).toInt()),
            fraction = applicability.toFloat(),
            color = applicabilityTone
        )
    }
}

/**
 * The running mahadasha. The old card put an eyebrow, a Cinzel title, a
 * `softWrap = false` nature chip, a bar, three dates under `SpaceBetween` and
 * two `SpaceEvenly` label/value stacks into one 16dp box, and never showed the
 * period's duration or its interpretation.
 */
@Composable
private fun CurrentPeriodCard(
    period: ShoolaDashaPeriod,
    language: Language,
    asOf: LocalDateTime
) {
    val tone = natureColor(period.nature)
    val formatter = remember(language) { shoolaMonthYearFormatter(language) }
    val progress = remember(period, asOf) { shoolaProgress(period.startDate, period.endDate, asOf) }
    val natureName = if (language == Language.NEPALI) period.nature.displayNameNe else period.nature.displayName

    KitCard(
        background = tone.copy(alpha = 0.07f),
        border = tone.copy(alpha = 0.30f)
    ) {
        KitCardHeader(
            title = period.sign.getLocalizedName(language),
            meta = stringResource(StringKeyAdvanced.SHOOLA_CURRENT_PERIOD),
            badge = { KitIconBadge(icon = Icons.Outlined.AccessTime, color = tone, size = 52.dp) },
            status = { StatusLine(label = natureName, color = tone) }
        )
        KitInnerDivider()
        ShoolaMeterRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_PROGRESS_LABEL),
            value = percentText((progress * 100).toInt()),
            fraction = progress.toFloat(),
            color = tone
        )
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_BEGINS),
            value = period.startDate.format(formatter)
        )
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_ENDS),
            value = period.endDate.format(formatter)
        )
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_DURATION),
            value = yearsText(period.durationYears)
        )
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_SIGN_LORD),
            value = period.signLord.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_HEALTH_SEVERITY),
            value = severityName(period.healthSeverity, language),
            valueColor = severityColor(period.healthSeverity)
        )
        val interpretation = if (language == Language.NEPALI) period.interpretationNe else period.interpretation
        if (interpretation.isNotBlank()) {
            KitInnerDivider()
            KitBody(interpretation)
        }
    }
}

/** The antardasha level existed in the result and had no UI at all. */
@Composable
private fun AntardashaCard(
    antardashas: List<ShoolaAntardasha>,
    currentAntardasha: ShoolaAntardasha?,
    language: Language,
    asOf: LocalDateTime
) {
    val formatter = remember(language) { shoolaMonthYearFormatter(language) }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAdvanced.SHOOLA_ANTARDASHA),
            meta = currentAntardasha?.sign?.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.AccessTime, color = AppTheme.AccentPrimary) }
        )
        antardashas.forEach { antardasha ->
            val isCurrent = !asOf.isBefore(antardasha.startDate) && asOf.isBefore(antardasha.endDate)
            val tone = natureColor(antardasha.nature)
            KitInnerDivider()
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = antardasha.sign.getLocalizedName(language),
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = NeoVedicFontSizes.S18,
                        lineHeight = NeoVedicFontSizes.S24,
                        color = if (isCurrent) tone else AppTheme.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = antardasha.startDate.format(formatter) + " — " + antardasha.endDate.format(formatter),
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        lineHeight = NeoVedicFontSizes.S20,
                        color = AppTheme.TextMuted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                }
                StatusLine(
                    label = if (language == Language.NEPALI) {
                        antardasha.nature.displayNameNe
                    } else {
                        antardasha.nature.displayName
                    },
                    color = tone,
                    detail = severityName(antardasha.healthSeverity, language)
                )
                if (isCurrent) {
                    val interpretation = if (language == Language.NEPALI) {
                        antardasha.interpretationNe
                    } else {
                        antardasha.interpretation
                    }
                    if (interpretation.isNotBlank()) {
                        KitBody(interpretation)
                    }
                }
            }
        }
    }
}

/**
 * Tri-Murti. Was three `SpaceBetween` rows of title/subtitle on the left and
 * planet/sign/60dp-bar on the right — a layout that gave a Nepali subtitle and
 * a Nepali sign name the same row and let them collide. Each figure is now its
 * own block, and each one's interpretation, the Rudra type and the secondary
 * Rudra — all computed, none previously rendered — are shown.
 */
@Composable
private fun TriMurtiCard(triMurti: TriMurtiAnalysis, language: Language) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "trimurti-chevron"
    )

    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = stringResource(StringKeyAdvanced.SHOOLA_TRI_MURTI),
            meta = triMurti.rudra.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.Psychology, color = AppTheme.AccentGold) },
            trailing = { ExpandChevron(rotation) }
        )
        KitExpandable(expanded) {
            triMurti.brahma?.let { brahma ->
                KitInnerDivider()
                TriMurtiBlock(
                    title = stringResource(StringKeyAdvanced.SHOOLA_BRAHMA),
                    subtitle = stringResource(StringKeyAdvanced.SHOOLA_BRAHMA_DESC),
                    planet = brahma,
                    sign = triMurti.brahmaSign,
                    strengthLabel = stringResource(StringKeyAdvanced.SHOOLA_BRAHMA_STRENGTH),
                    strength = triMurti.brahmaStrength,
                    interpretation = triMurti.brahmaInterpretation,
                    tone = AppTheme.SuccessColor,
                    language = language
                )
            }
            KitInnerDivider()
            TriMurtiBlock(
                title = stringResource(StringKeyAdvanced.SHOOLA_RUDRA),
                subtitle = stringResource(StringKeyAdvanced.SHOOLA_RUDRA_DESC),
                planet = triMurti.rudra,
                sign = triMurti.rudraSign,
                strengthLabel = stringResource(StringKeyAdvanced.SHOOLA_RUDRA_STRENGTH),
                strength = triMurti.rudraStrength,
                interpretation = triMurti.rudraInterpretation,
                tone = AppTheme.ErrorColor,
                language = language,
                extraLabel = stringResource(StringKeyAdvanced.SHOOLA_RUDRA_TYPE),
                extraValue = if (language == Language.NEPALI) {
                    triMurti.rudraType.descriptionNe
                } else {
                    triMurti.rudraType.description
                }
            )
            triMurti.maheshwara?.let { maheshwara ->
                KitInnerDivider()
                TriMurtiBlock(
                    title = stringResource(StringKeyAdvanced.SHOOLA_MAHESHWARA),
                    subtitle = stringResource(StringKeyAdvanced.SHOOLA_MAHESHWARA_DESC),
                    planet = maheshwara,
                    sign = triMurti.maheshwaraSign,
                    strengthLabel = null,
                    strength = null,
                    interpretation = triMurti.maheshwaraInterpretation,
                    tone = AppTheme.AccentPrimary,
                    language = language
                )
            }
            triMurti.secondaryRudra?.let { secondary ->
                KitInnerDivider()
                TriMurtiBlock(
                    title = stringResource(StringKeyAdvanced.SHOOLA_SECONDARY_RUDRA),
                    subtitle = null,
                    planet = secondary,
                    sign = triMurti.secondaryRudraSign,
                    strengthLabel = null,
                    strength = null,
                    interpretation = "",
                    tone = WarningDark,
                    language = language
                )
            }
        }
    }
}

@Composable
private fun TriMurtiBlock(
    title: String,
    subtitle: String?,
    planet: Planet,
    sign: ZodiacSign?,
    strengthLabel: String?,
    strength: Double?,
    interpretation: String,
    tone: Color,
    language: Language,
    extraLabel: String? = null,
    extraValue: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        Text(
            text = title,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S18,
            lineHeight = NeoVedicFontSizes.S24,
            color = tone
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextMuted
            )
        }
        KitDataRow(
            label = stringResource(StringKeyUICommon.PLANET),
            value = planet.getLocalizedName(language)
        )
        sign?.let {
            KitDataRow(
                label = stringResource(StringKeyUICommon.SIGN),
                value = it.getLocalizedName(language)
            )
        }
        if (strength != null && strengthLabel != null) {
            ShoolaMeterRow(
                label = strengthLabel,
                value = percentText((strength.coerceIn(0.0, 1.0) * 100).toInt()),
                fraction = strength.coerceIn(0.0, 1.0).toFloat(),
                color = tone
            )
        }
        if (extraLabel != null && !extraValue.isNullOrBlank()) {
            KitFieldLabel(extraLabel)
            KitBody(extraValue)
        }
        if (interpretation.isNotBlank()) {
            KitBody(interpretation)
        }
    }
}

/** Direction and starting sign, as words rather than "↻" and a 3-letter stub. */
@Composable
private fun DashaFrameCard(result: ShoolaDashaResult, language: Language) {
    val directionName = if (language == Language.NEPALI) {
        result.dashaDirection.displayNameNe
    } else {
        result.dashaDirection.displayName
    }

    KitCard {
        KitCardHeader(
            title = directionName,
            meta = stringResource(StringKeyAdvanced.SHOOLA_DIRECTION),
            badge = {
                KitIconBadge(
                    icon = if (result.dashaDirection == DashaDirection.DIRECT) {
                        Icons.Outlined.CheckCircle
                    } else {
                        Icons.Outlined.Shield
                    },
                    color = AppTheme.AccentPrimary
                )
            }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_STARTING_SIGN),
            value = result.startingSign.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_ALL_PERIODS),
            value = result.mahadashas.size.localized()
        )
        KitDataRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_UPCOMING_CRITICAL),
            value = result.upcomingCriticalPeriods.size.localized(),
            valueColor = if (result.upcomingCriticalPeriods.isEmpty()) {
                AppTheme.SuccessColor
            } else {
                AppTheme.WarningColor
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Periods
// ---------------------------------------------------------------------------

private fun LazyListScope.periodsTab(
    result: ShoolaDashaResult,
    language: Language,
    asOf: LocalDateTime
) {
    item(key = "pd-label") {
        SectionLabel(
            title = stringResource(StringKeyAdvanced.SHOOLA_ALL_PERIODS),
            count = result.mahadashas.size
        )
    }
    // Keyed by index: the same sign can recur across a long life.
    items(count = result.mahadashas.size, key = { index -> "pd-$index" }) { index ->
        ShoolaPeriodCard(
            period = result.mahadashas[index],
            language = language,
            asOf = asOf
        )
    }
}

/**
 * One mahadasha. The old card was a 44dp disc holding two characters of the
 * sign name, a one-line-clamped `"<Sign> Dasha"`, a two-line date range, a
 * `softWrap = false` status chip and a chevron — five things on one row. Now
 * the sign owns the title line, the status is a `StatusLine`, and the dates,
 * duration and lord are rows.
 */
@Composable
private fun ShoolaPeriodCard(
    period: ShoolaDashaPeriod,
    language: Language,
    asOf: LocalDateTime
) {
    val isCurrent = remember(period, asOf) { isShoolaPeriodActive(period, asOf) }
    val progress = remember(period, asOf) { shoolaProgress(period.startDate, period.endDate, asOf) }
    var expanded by rememberSaveable(period.startDate.toString()) { mutableStateOf(isCurrent) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "period-chevron"
    )
    val formatter = remember(language) { shoolaMonthYearFormatter(language) }
    val tone = natureColor(period.nature)
    val statusLabel = when {
        isCurrent -> stringResource(StringKeyAdvanced.SHOOLA_CURRENT)
        progress >= 1.0 -> stringResource(StringKeyAdvanced.SHOOLA_PAST)
        else -> stringResource(StringKeyAdvanced.SHOOLA_FUTURE)
    }
    val statusTone = when {
        isCurrent -> tone
        progress >= 1.0 -> AppTheme.TextSubtle
        else -> AppTheme.TextMuted
    }

    KitCard(
        onClick = { expanded = !expanded },
        background = if (isCurrent) tone.copy(alpha = 0.07f) else AppTheme.CardBackground,
        border = if (isCurrent) tone.copy(alpha = 0.30f) else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = period.sign.getLocalizedName(language),
            meta = period.startDate.format(formatter) + " — " + period.endDate.format(formatter),
            badge = {
                KitIconBadge(
                    icon = if (isCurrent) Icons.Outlined.AccessTime else Icons.Outlined.Shield,
                    color = statusTone
                )
            },
            status = {
                StatusLine(
                    label = statusLabel,
                    color = statusTone,
                    detail = if (language == Language.NEPALI) {
                        period.nature.displayNameNe
                    } else {
                        period.nature.displayName
                    }
                )
            },
            trailing = { ExpandChevron(rotation) }
        )
        if (isCurrent) {
            ShoolaMeterRow(
                label = stringResource(StringKeyAdvanced.SHOOLA_PROGRESS_LABEL),
                value = percentText((progress * 100).toInt()),
                fraction = progress.toFloat(),
                color = tone
            )
        }
        KitExpandable(expanded) {
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyAdvanced.SHOOLA_DURATION),
                value = yearsText(period.durationYears)
            )
            KitDataRow(
                label = stringResource(StringKeyAdvanced.SHOOLA_SIGN_LORD),
                value = period.signLord.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyAdvanced.SHOOLA_PERIOD_NATURE),
                value = if (language == Language.NEPALI) {
                    period.nature.displayNameNe
                } else {
                    period.nature.displayName
                },
                valueColor = tone
            )
            KitDataRow(
                label = stringResource(StringKeyAdvanced.SHOOLA_HEALTH_SEVERITY),
                value = severityName(period.healthSeverity, language),
                valueColor = severityColor(period.healthSeverity)
            )
            val interpretation = if (language == Language.NEPALI) {
                period.interpretationNe
            } else {
                period.interpretation
            }
            if (interpretation.isNotBlank()) {
                KitBody(interpretation)
            }
            if (period.significantPlanets.isNotEmpty()) {
                KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_SIGNIFICANT_PLANETS))
                // Was a LazyRow nested inside a vertically scrolling card; the
                // chips beyond the fold could only be reached by a sideways
                // drag most people never tried.
                ChipFlowRow {
                    period.significantPlanets.forEach { planet ->
                        ShoolaChip(text = planet.getLocalizedName(language))
                    }
                }
            }
            val concerns = if (language == Language.NEPALI) period.healthConcernsNe else period.healthConcerns
            if (concerns.isNotEmpty()) {
                KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_HEALTH_CONCERNS))
                concerns.forEach { concern ->
                    KitBullet(text = concern, markerColor = severityColor(period.healthSeverity))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Health
// ---------------------------------------------------------------------------

private fun LazyListScope.healthTab(
    result: ShoolaDashaResult,
    language: Language,
    current: ShoolaDashaPeriod?
) {
    if (current != null && current.healthSeverity.level >= 2) {
        item(key = "hl-current") { HealthConcernsCard(current, language) }
    }

    val vulnerabilities = result.healthVulnerabilities
    if (vulnerabilities.isEmpty()) {
        item(key = "hl-none") {
            KitCard(
                background = AppTheme.SuccessColor.copy(alpha = 0.07f),
                border = AppTheme.SuccessColor.copy(alpha = 0.30f)
            ) {
                KitCardHeader(
                    title = stringResource(StringKeyAdvanced.SHOOLA_NO_CRITICAL),
                    badge = { KitIconBadge(icon = Icons.Outlined.Shield, color = AppTheme.SuccessColor, size = 52.dp) }
                )
                KitBody(stringResource(StringKeyAdvanced.SHOOLA_NO_VULNERABILITIES_DESC))
            }
        }
    } else {
        item(key = "hl-vuln-label") {
            SectionLabel(
                title = stringResource(StringKeyAdvanced.SHOOLA_ALL_VULNERABILITIES),
                count = vulnerabilities.size,
                accent = AppTheme.WarningColor
            )
        }
        // The old screen showed `upcomingCriticalPeriods.take(5)` and dropped
        // the rest of the calculated range entirely.
        items(count = vulnerabilities.size, key = { index -> "hl-vuln-$index" }) { index ->
            VulnerabilityCard(vulnerabilities[index], language)
        }
    }

    item(key = "hl-longevity") { LongevityFactorsCard(result.longevityAssessment, language) }

    if (result.longevityAssessment.appliedRules.isNotEmpty()) {
        item(key = "hl-rules") { AppliedRulesCard(result.longevityAssessment.appliedRules) }
    }
}

@Composable
private fun HealthConcernsCard(period: ShoolaDashaPeriod, language: Language) {
    val tone = severityColor(period.healthSeverity)
    val concerns = if (language == Language.NEPALI) period.healthConcernsNe else period.healthConcerns
    val precautions = if (language == Language.NEPALI) period.precautionsNe else period.precautions

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAdvanced.SHOOLA_HEALTH_CONCERNS),
            meta = period.sign.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.HealthAndSafety, color = tone, size = 52.dp) },
            status = { StatusLine(label = severityName(period.healthSeverity, language), color = tone) }
        )
        if (concerns.isNotEmpty()) {
            KitInnerDivider()
            concerns.forEach { concern ->
                KitBullet(text = concern, markerColor = tone)
            }
        }
        if (precautions.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_PRECAUTIONS))
            precautions.forEach { precaution ->
                // Was a bare "✓" Text — a glyph none of the three app families
                // cover, so it rendered from whatever fallback font was found.
                KitBullet(
                    text = precaution,
                    icon = Icons.Outlined.CheckCircle,
                    markerColor = AppTheme.AccentTeal
                )
            }
        }
    }
}

/**
 * One vulnerability window. Was a compact card showing only the sign, the date
 * range and a severity chip; the concerns, the recommendations and the
 * antardasha sign the calculator attaches to it were all dropped.
 */
@Composable
private fun VulnerabilityCard(
    vulnerability: HealthVulnerabilityPeriod,
    language: Language
) {
    val formatter = remember(language) { shoolaMonthYearFormatter(language) }
    val tone = severityColor(vulnerability.severity)
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "vuln-chevron"
    )
    val concerns = if (language == Language.NEPALI) vulnerability.concernsNe else vulnerability.concerns
    val bodyParts = if (language == Language.NEPALI) vulnerability.bodyPartsNe else vulnerability.bodyParts
    val recommendations = if (language == Language.NEPALI) {
        vulnerability.recommendationsNe
    } else {
        vulnerability.recommendations
    }
    val hasDetail = concerns.isNotEmpty() || bodyParts.isNotEmpty() || recommendations.isNotEmpty()
    val toggle: (() -> Unit)? = if (hasDetail) {
        { expanded = !expanded }
    } else {
        null
    }
    val trailing: (@Composable () -> Unit)? = if (hasDetail) {
        { ExpandChevron(rotation) }
    } else {
        null
    }

    KitCard(
        onClick = toggle,
        background = tone.copy(alpha = 0.06f),
        border = tone.copy(alpha = 0.26f)
    ) {
        KitCardHeader(
            title = vulnerability.dashaSign.getLocalizedName(language),
            meta = vulnerability.startDate.format(formatter) + " — " + vulnerability.endDate.format(formatter),
            badge = {
                KitIconBadge(
                    icon = if (vulnerability.severity.level >= 4) {
                        Icons.Default.Warning
                    } else {
                        Icons.Outlined.HealthAndSafety
                    },
                    color = tone
                )
            },
            status = {
                StatusLine(
                    label = severityName(vulnerability.severity, language),
                    color = tone,
                    detail = vulnerability.antardashSign?.getLocalizedName(language)
                )
            },
            trailing = trailing
        )
        KitExpandable(expanded) {
            if (bodyParts.isNotEmpty()) {
                KitInnerDivider()
                KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_BODY_PARTS))
                ChipFlowRow {
                    bodyParts.forEach { part ->
                        ShoolaChip(text = part)
                    }
                }
            }
            if (concerns.isNotEmpty()) {
                KitInnerDivider()
                KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_CONCERNS))
                concerns.forEach { concern ->
                    KitBullet(text = concern, markerColor = tone)
                }
            }
            if (recommendations.isNotEmpty()) {
                KitInnerDivider()
                KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_RECOMMENDATIONS))
                recommendations.forEach { recommendation ->
                    KitBullet(
                        text = recommendation,
                        icon = Icons.Outlined.CheckCircle,
                        markerColor = AppTheme.AccentTeal
                    )
                }
            }
        }
    }
}

@Composable
private fun LongevityFactorsCard(longevity: LongevityAssessment, language: Language) {
    val supporting = if (language == Language.NEPALI) {
        longevity.supportingFactorsNe
    } else {
        longevity.supportingFactors
    }
    val challenging = if (language == Language.NEPALI) {
        longevity.challengingFactorsNe
    } else {
        longevity.challengingFactors
    }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAdvanced.SHOOLA_LONGEVITY),
            badge = { KitIconBadge(icon = Icons.Outlined.Favorite, color = longevityColor(longevity.category)) }
        )
        if (supporting.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_SUPPORTING_FACTORS))
            supporting.forEach { factor ->
                KitBullet(
                    text = factor,
                    icon = Icons.Outlined.CheckCircle,
                    markerColor = AppTheme.SuccessColor
                )
            }
        }
        if (challenging.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_CHALLENGING_FACTORS))
            challenging.forEach { factor ->
                KitBullet(
                    text = factor,
                    icon = Icons.Default.Warning,
                    markerColor = AppTheme.WarningColor
                )
            }
        }
    }
}

/** The Jaimini rules behind the verdict. Computed, stored, never displayed. */
@Composable
private fun AppliedRulesCard(rules: List<ShoolaRuleApplication>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "rules-chevron"
    )

    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = stringResource(StringKeyAdvanced.SHOOLA_APPLIED_RULES),
            meta = rules.size.localized(),
            badge = { KitIconBadge(icon = Icons.Outlined.Psychology, color = AppTheme.AccentPrimary) },
            trailing = { ExpandChevron(rotation) }
        )
        KitExpandable(expanded) {
            rules.forEach { rule ->
                KitInnerDivider()
                Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                    Text(
                        text = rule.ruleName,
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = NeoVedicFontSizes.S18,
                        lineHeight = NeoVedicFontSizes.S24,
                        color = AppTheme.TextPrimary
                    )
                    if (rule.sutraReference.isNotBlank()) {
                        Text(
                            text = rule.sutraReference,
                            fontFamily = SpaceGroteskFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = NeoVedicFontSizes.S13,
                            lineHeight = NeoVedicFontSizes.S20,
                            color = AppTheme.TextMuted
                        )
                    }
                    if (rule.condition.isNotBlank()) {
                        KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_RULE_CONDITION))
                        KitBody(rule.condition)
                    }
                    if (rule.observation.isNotBlank()) {
                        KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_RULE_OBSERVATION))
                        KitBody(rule.observation)
                    }
                    if (rule.result.isNotBlank()) {
                        KitFieldLabel(stringResource(StringKeyAdvanced.SHOOLA_RULE_RESULT))
                        KitBody(rule.result)
                    }
                    // `weight` is a signed Jaimini score, roughly -20..+20 —
                    // not a fraction. Reading it as one would have printed
                    // "0%" for every life-shortening rule.
                    val magnitude = (kotlin.math.abs(rule.weight) / 20.0).coerceIn(0.0, 1.0)
                    val weightTone = if (rule.weight < 0) AppTheme.WarningColor else AppTheme.SuccessColor
                    ShoolaMeterRow(
                        label = stringResource(StringKeyAdvanced.SHOOLA_RULE_WEIGHT),
                        value = signedScoreText(rule.weight),
                        fraction = magnitude.toFloat(),
                        color = weightTone
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Remedies
// ---------------------------------------------------------------------------

private fun LazyListScope.remediesTab(result: ShoolaDashaResult, language: Language) {
    if (result.remedies.isEmpty()) {
        item(key = "rm-none") {
            KitCard {
                KitCardHeader(
                    title = stringResource(StringKeyDosha.KEMA_NO_REMEDIES),
                    badge = { KitIconBadge(icon = Icons.Outlined.Spa, color = AppTheme.TextMuted, size = 52.dp) }
                )
                KitBody(stringResource(StringKeyAdvanced.SHOOLA_NO_REMEDIES_DESC))
            }
        }
        return
    }

    val grouped = result.remedies.groupBy { it.remedyType }
    grouped.forEach { (type, remedies) ->
        item(key = "rm-label-${type.name}") {
            SectionLabel(
                title = if (language == Language.NEPALI) type.displayNameNe else type.displayName,
                count = remedies.size,
                accent = remedyColor(type)
            )
        }
        remedies.forEachIndexed { index, remedy ->
            item(key = "rm-${type.name}-$index") {
                ShoolaRemedyCard(remedy, language)
            }
        }
    }
}

/**
 * One remedy. The header used to be a `softWrap = false` type chip, an
 * optional planet name and a right-aligned "85%" all on one row, with the
 * effectiveness number carrying no label at all. The target sign was never
 * shown and the mantra was a loose gold paragraph.
 */
@Composable
private fun ShoolaRemedyCard(remedy: ShoolaRemedy, language: Language) {
    val tone = remedyColor(remedy.remedyType)
    val typeName = if (language == Language.NEPALI) {
        remedy.remedyType.displayNameNe
    } else {
        remedy.remedyType.displayName
    }
    val description = if (language == Language.NEPALI) remedy.descriptionNe else remedy.description
    val deity = remedy.deity?.let { fallback ->
        if (language == Language.NEPALI) remedy.deityNe ?: fallback else fallback
    }
    val bestDay = remedy.bestDay?.let { fallback ->
        if (language == Language.NEPALI) remedy.bestDayNe ?: fallback else fallback
    }

    KitCard {
        KitCardHeader(
            title = typeName,
            meta = remedy.targetPlanet?.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.Spa, color = tone) }
        )
        if (description.isNotBlank()) {
            KitBody(text = description, color = AppTheme.TextPrimary)
        }
        remedy.mantra?.takeIf { it.isNotBlank() }?.let { mantra ->
            KitNote(
                text = mantra,
                icon = Icons.Outlined.SelfImprovement,
                tone = AppTheme.AccentGold
            )
        }
        KitInnerDivider()
        ShoolaMeterRow(
            label = stringResource(StringKeyAdvanced.SHOOLA_EFFECTIVENESS),
            value = percentText(remedy.effectiveness),
            fraction = remedy.effectiveness / 100f,
            color = tone
        )
        remedy.targetSign?.let { sign ->
            KitDataRow(
                label = stringResource(StringKeyAdvanced.SHOOLA_TARGET_SIGN),
                value = sign.getLocalizedName(language)
            )
        }
        deity?.let {
            KitDataRow(label = stringResource(StringKeyAdvanced.SHOOLA_DEITY), value = it)
        }
        bestDay?.let {
            KitDataRow(label = stringResource(StringKeyAdvanced.SHOOLA_BEST_DAY), value = it)
        }
    }
}

@Composable
private fun ShoolaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            // Was clamped to one line, so the title ellipsised in Nepali.
            Text(
                text = stringResource(StringKeyAdvanced.SHOOLA_INFO_TITLE),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)) {
                Text(
                    text = stringResource(StringKeyAdvanced.SHOOLA_INFO_DESC),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = AppTheme.TextSecondary
                )
                Text(
                    text = stringResource(StringKeyAdvanced.SHOOLA_VEDIC_REF),
                    fontFamily = SpaceGroteskFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S20,
                    color = AppTheme.TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKey.BTN_OK),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.AccentGold
                )
            }
        },
        containerColor = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    )
}

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/** Label left, value right, bar below — never a number inside the bar. */
@Composable
private fun ShoolaMeterRow(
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

@Composable
private fun ShoolaChip(text: String) {
    Surface(
        color = AppTheme.ChipBackground,
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = AppTheme.TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ExpandChevron(rotation: Float) {
    Icon(
        imageVector = Icons.Default.ExpandMore,
        contentDescription = null,
        tint = AppTheme.TextMuted,
        modifier = Modifier
            .padding(top = 10.dp)
            .size(24.dp)
            .rotate(rotation)
    )
}

/** Full-screen state that grows with its text instead of clipping it. */
@Composable
private fun ShoolaStateBlock(
    icon: ImageVector,
    tone: Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tone,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Text(
            text = title,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S24,
            lineHeight = NeoVedicFontSizes.S30,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = body,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun percentText(value: Int): String =
    value.localized() + stringResource(StringKeyUIExtra.PERCENT)

/** Years, in the reader's own numerals, with the fraction kept when it matters. */
@Composable
private fun yearsText(years: Double): String {
    val whole = years.toInt()
    val months = ((years - whole) * 12.0).toInt().coerceIn(0, 11)
    val unitYears = stringResource(StringKeyAdvanced.SHOOLA_YEARS_SHORT)
    val unitMonths = stringResource(StringKeyAdvanced.SHOOLA_MONTHS_SHORT)
    return if (months == 0) {
        whole.localized() + " " + unitYears
    } else {
        whole.localized() + " " + unitYears + " " + months.localized() + " " + unitMonths
    }
}

/** A signed Jaimini rule score, in the reader's own numerals. */
@Composable
private fun signedScoreText(value: Double): String {
    val rounded = kotlin.math.round(value).toInt()
    return if (rounded > 0) "+" + rounded.localized() else rounded.localized()
}

@Composable
private fun severityName(severity: HealthSeverity, language: Language): String =
    if (language == Language.NEPALI) severity.displayNameNe else severity.displayName

@Composable
private fun severityColor(severity: HealthSeverity): Color = when (severity) {
    HealthSeverity.CRITICAL -> AppTheme.ErrorColor
    HealthSeverity.HIGH -> WarningDark
    HealthSeverity.MODERATE -> AppTheme.WarningColor
    HealthSeverity.LOW -> AppTheme.AccentGold
    HealthSeverity.MINIMAL -> AppTheme.AccentTeal
    HealthSeverity.NONE -> AppTheme.SuccessColor
}

@Composable
private fun natureColor(nature: PeriodNature): Color = when (nature) {
    PeriodNature.FAVORABLE -> AppTheme.SuccessColor
    PeriodNature.SUPPORTIVE -> AppTheme.AccentTeal
    PeriodNature.MIXED -> AppTheme.AccentGold
    PeriodNature.CHALLENGING -> AppTheme.WarningColor
    PeriodNature.VERY_CHALLENGING -> AppTheme.ErrorColor
}

@Composable
private fun longevityColor(category: LongevityCategory): Color = when (category) {
    LongevityCategory.AMITAYU, LongevityCategory.POORNAYU -> AppTheme.SuccessColor
    LongevityCategory.MADHYAYU -> AppTheme.AccentGold
    LongevityCategory.ALPAYU -> AppTheme.WarningColor
    LongevityCategory.BALARISHTA -> AppTheme.ErrorColor
}

@Composable
private fun remedyColor(type: RemedyType): Color = when (type) {
    RemedyType.MANTRA -> AppTheme.AccentGold
    RemedyType.PUJA -> AppTheme.LifeAreaSpiritual
    RemedyType.DONATION -> AppTheme.SuccessColor
    RemedyType.FASTING -> AppTheme.AccentTeal
    RemedyType.GEMSTONE -> AppTheme.AccentPrimary
    RemedyType.YANTRA -> AppTheme.WarningColor
    RemedyType.LIFESTYLE -> AppTheme.LifeAreaHealth
}
