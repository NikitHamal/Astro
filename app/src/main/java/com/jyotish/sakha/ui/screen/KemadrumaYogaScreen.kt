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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Brightness2
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TipsAndUpdates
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.KemadrumaYogaCalculator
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
import com.jyotish.sakha.ui.theme.WarningDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Kemadruma Yoga — the Moon standing alone.
 *
 * Hand-rebuilt on ScreenKit. What the previous layout did wrong:
 *
 *  * **Nothing was virtualised.** The body was a `LazyColumn` in which each
 *    tab's entire content was a single `item { }` wrapping a `Column`, so the
 *    list measured every card on every frame and each inner section re-applied
 *    its own `padding(horizontal = 16.dp)`. Content now goes into the list as
 *    real, keyed items with one `screenContentPadding()`.
 *  * **Six chips lived in a `LazyRow`.** The tab strip is the app's standard
 *    `ModernPillTabRow`, which scrolls the selected tab into view instead of
 *    leaving the fifth tab off-screen with no hint it exists.
 *  * **Five `softWrap = false` chips and eight one-line clamps.** Every verdict
 *    word — the cancellation strength, the impact level, the intensity, the
 *    remedy priority — shared a row with a title and was squeezed to the width
 *    left over, which is exactly how "Moderate" ends up broken across two
 *    lines. Each is now a `StatusLine` on its own baseline, or a meter row
 *    whose label and value each own a side of the row.
 *  * **Three 56dp squares stood in for the houses around the Moon,** labelled
 *    "11H"/"12H"/"1H" with a colour that meant "empty" and no way to see which
 *    planets were actually there. The card now names the planets.
 *  * **English leaked into Nepali.** The status came from `displayName`, the
 *    cancellation type and the remedy category from `enum.name.replace("_"," ")`,
 *    the impact level from `overallLevel.name`, the remedy text and timing from
 *    the raw string — while every one of those carries a localized key. They
 *    are all read through their keys now. "Via X", "Timing: X" and "NH" were
 *    hardcoded English; the first two now use string keys, the third is gone.
 *  * **The empty-remedies card explained itself with the words "Fully
 *    Cancelled"** — `KEMADRUMA_FULLY_CANCELLED` was passed where
 *    `KEMA_NO_REMEDIES_DESC` was meant.
 *  * **A calculation failure rendered as "No Chart Data".** The `catch` block
 *    was empty, so a thrown exception was indistinguishable from an absent
 *    chart. Failure now has its own state.
 *  * **Measured data was computed and never shown.** The Moon's dignity,
 *    tithi, dispositor and dispositor strength; the planets in the 2nd, the
 *    12th and conjunct the Moon; each cancellation's house and whether it
 *    counts; the fourteen 0-100 scores inside the emotional, financial and
 *    social impacts — all present in the model, none of it on screen. Every
 *    one of them is rendered here.
 *  * **`periods.take(5)` silently dropped activation periods** and the raw
 *    `reason` was shown in place of the localized `reasonKey`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KemadrumaYogaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var isCalculating by remember { mutableStateOf(true) }
    var analysis by remember { mutableStateOf<KemadrumaYogaCalculator.KemadrumaAnalysis?>(null) }
    var failed by remember { mutableStateOf(false) }
    var showInfoDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(chart) {
        if (chart == null) {
            analysis = null
            failed = false
            isCalculating = false
            return@LaunchedEffect
        }
        isCalculating = true
        val result = try {
            withContext(Dispatchers.Default) {
                KemadrumaYogaCalculator.analyzeKemadruma(chart)
            }
        } catch (e: Exception) {
            null
        }
        analysis = result
        // A thrown calculator is not the same thing as a missing chart, and the
        // old screen showed "No Chart Data" for both.
        failed = result == null
        isCalculating = false
    }

    val tabs = listOf(
        TabItem(title = stringResource(StringKeyDosha.KEMA_TAB_OVERVIEW)),
        TabItem(title = stringResource(StringKeyDosha.KEMA_MOON)),
        TabItem(title = stringResource(StringKeyDosha.KEMA_CANCELLATIONS)),
        TabItem(title = stringResource(StringKeyDosha.KEMA_IMPACTS)),
        TabItem(title = stringResource(StringKey.FEATURE_REMEDIES))
    )

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.KEMA_SCREEN_TITLE),
                subtitle = stringResource(StringKeyDosha.KEMA_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyDosha.KEMA_ABOUT_TITLE),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        val current = analysis
        when {
            isCalculating -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CalculatingState(label = stringResource(StringKeyDosha.KEMA_ANALYZING))
                }
            }

            current == null && failed -> {
                KemaStateBlock(
                    modifier = Modifier.padding(paddingValues),
                    icon = Icons.Default.Warning,
                    tone = AppTheme.ErrorColor,
                    title = stringResource(StringKeyDosha.KEMA_ERROR_TITLE),
                    body = stringResource(StringKeyDosha.KEMA_ERROR_DESC)
                )
            }

            current == null -> {
                KemaStateBlock(
                    modifier = Modifier.padding(paddingValues),
                    icon = Icons.Outlined.Brightness2,
                    tone = AppTheme.TextMuted,
                    title = stringResource(StringKeyDosha.KEMA_NO_CHART_DATA),
                    body = stringResource(StringKeyDosha.KEMA_SELECT_CHART_DESC)
                )
            }

            else -> {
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
                            0 -> overviewTab(current)
                            1 -> moonTab(current)
                            2 -> cancellationsTab(current)
                            3 -> impactsTab(current)
                            else -> remediesTab(current)
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        KemadrumaInfoDialog(onDismiss = { showInfoDialog = false })
    }
}

// ---------------------------------------------------------------------------
// Overview
// ---------------------------------------------------------------------------

private fun LazyListScope.overviewTab(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    item(key = "ov-verdict") { KemadrumaVerdictCard(analysis) }
    item(key = "ov-interpretation") { InterpretationCard(analysis.interpretation) }
    if (analysis.isKemadrumaFormed) {
        item(key = "ov-formation") { FormationCard(analysis.formationDetails) }
    }
}

/**
 * The verdict. The old card centred a 72dp disc over a serif status word over
 * a sentence over a pill, then put severity, cancellation and period counts
 * into three equal columns underneath — where a Nepali label under a large
 * numeral had roughly a third of the screen and wrapped. Here the status is a
 * card header and the three numbers are full-width rows.
 */
@Composable
private fun KemadrumaVerdictCard(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    val language = LocalLanguage.current
    val status = analysis.effectiveStatus
    val tone = statusColor(status)
    val isClear = status == KemadrumaYogaCalculator.KemadrumaStatus.NOT_PRESENT ||
            status == KemadrumaYogaCalculator.KemadrumaStatus.FULLY_CANCELLED

    KitCard(
        background = tone.copy(alpha = 0.07f),
        border = tone.copy(alpha = 0.32f)
    ) {
        KitCardHeader(
            title = status.getLocalizedName(language),
            meta = if (analysis.isKemadrumaFormed) {
                stringResource(StringKeyDosha.KEMA_FORMED)
            } else {
                stringResource(StringKeyDosha.KEMA_NOT_FORMED)
            },
            badge = {
                KitIconBadge(
                    icon = if (isClear) Icons.Default.CheckCircle else Icons.Default.Warning,
                    color = tone,
                    size = 52.dp
                )
            }
        )
        KitInnerDivider()
        KemaMeterRow(
            label = stringResource(StringKeyDosha.KEMA_SEVERITY_LABEL),
            value = status.severity.localized() + " / " + (5).localized(),
            fraction = status.severity / 5f,
            color = tone
        )
        if (analysis.isKemadrumaFormed) {
            KemaMeterRow(
                label = stringResource(StringKeyDosha.KEMA_CANCEL_STRENGTH),
                value = percentText(analysis.totalCancellationScore),
                fraction = analysis.totalCancellationScore / 100f,
                color = AppTheme.SuccessColor
            )
        }
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_CANCELLATION_LABEL),
            value = analysis.cancellations.size.localized()
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_PERIODS_LABEL),
            value = analysis.activationPeriods.size.localized()
        )
    }
}

@Composable
private fun InterpretationCard(interpretation: String) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KEMA_INTERPRETATION_LABEL),
            badge = { KitIconBadge(icon = Icons.Outlined.Psychology, color = AppTheme.AccentGold) }
        )
        KitBody(interpretation)
    }
}

/**
 * Why the yoga forms. The reasons used to be a hand-rolled `Row { Text("•");
 * Text(reason) }` at 12sp with the marker sharing the text baseline, so a
 * two-line reason hung under its own bullet.
 */
@Composable
private fun FormationCard(formation: KemadrumaYogaCalculator.KemadrumaFormation) {
    val description = buildString {
        append(stringResource(StringKeyDosha.KEMA_FORMATION_MAIN))
        if (formation.hasSecondHouseEmpty) {
            append(" ")
            append(stringResource(StringKeyDosha.KEMA_FORMATION_2ND_EMPTY))
        }
        if (formation.hasTwelfthHouseEmpty) {
            append(" ")
            append(stringResource(StringKeyDosha.KEMA_FORMATION_12TH_EMPTY))
        }
        if (formation.isMoonUnaspected) {
            append(" ")
            append(stringResource(StringKeyDosha.KEMA_FORMATION_UNASPECTED))
        }
    }

    val reasons = listOfNotNull(
        if (formation.hasSecondHouseEmpty) stringResource(StringKeyDosha.KEMA_REASON_2ND) else null,
        if (formation.hasTwelfthHouseEmpty) stringResource(StringKeyDosha.KEMA_REASON_12TH) else null,
        if (formation.isMoonUnaspected) stringResource(StringKeyDosha.KEMA_REASON_CONJUNCT) else null
    )

    KitCard(
        background = AppTheme.WarningColor.copy(alpha = 0.06f),
        border = AppTheme.WarningColor.copy(alpha = 0.28f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KEMA_FORMATION_DETAILS),
            badge = { KitIconBadge(icon = Icons.Default.Warning, color = AppTheme.WarningColor) }
        )
        KitBody(description)
        if (reasons.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(stringResource(StringKeyDosha.KEMA_WHY_FORMED))
            reasons.forEach { reason ->
                KitBullet(text = reason, markerColor = AppTheme.WarningColor)
            }
        }
        KitInnerDivider()
        KemaMeterRow(
            label = stringResource(StringKeyDosha.KEMA_FORMATION_STRENGTH_LABEL),
            value = percentText(formation.formationStrength),
            fraction = formation.formationStrength / 100f,
            color = AppTheme.WarningColor
        )
    }
}

// ---------------------------------------------------------------------------
// Moon
// ---------------------------------------------------------------------------

private fun LazyListScope.moonTab(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    item(key = "moon-position") { MoonPositionCard(analysis.moonPosition) }
    item(key = "moon-support") { MoonSupportCard(analysis.formationDetails) }
}

/**
 * The Moon's own condition. The old card put a "☽" in a 56dp disc — a glyph
 * with no coverage in any of the app's three families, so Android fell back
 * per-glyph and drew whatever it found — beside a two-line column, then listed
 * four details as `SpaceBetween` rows. Six more fields the calculator produces
 * (dignity, tithi, dispositor and its strength) were never shown at all.
 */
@Composable
private fun MoonPositionCard(moon: KemadrumaYogaCalculator.MoonAnalysis) {
    val language = LocalLanguage.current
    val dignity = when {
        moon.isExalted -> stringResource(StringKey.DIGNITY_EXALTED_STATUS)
        moon.isDebilitated -> stringResource(StringKey.DIGNITY_DEBILITATED_STATUS)
        moon.isInOwnSign -> stringResource(StringKey.DIGNITY_OWN_SIGN_STATUS)
        else -> stringResource(StringKeyDosha.KEMA_DIGNITY_NEUTRAL)
    }
    val dignityColor = when {
        moon.isExalted || moon.isInOwnSign -> AppTheme.SuccessColor
        moon.isDebilitated -> AppTheme.ErrorColor
        else -> AppTheme.TextPrimary
    }
    val dispositorStrength = moon.dispositorStrengthKey?.let { stringResource(it) }
        ?: moon.dispositorStrength

    KitCard {
        KitCardHeader(
            title = moon.sign.getLocalizedName(language),
            meta = stringResource(StringKeyDosha.KEMADRUMA_MOON_ANALYSIS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Brightness2,
                    color = AppTheme.PlanetMoon,
                    size = 52.dp
                )
            }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKey.CHART_HOUSE),
            value = moon.house.localized()
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.DIALOG_DEGREE),
            value = degreeText(moon.degree)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_NAKSHATRA),
            value = moon.nakshatra
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_TITHI),
            value = moon.tithi.localized()
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_PAKSHA),
            value = moon.paksha.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_DIGNITY),
            value = dignity,
            valueColor = dignityColor
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_DISPOSITOR),
            value = moon.dispositor.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_DISPOSITOR_STRENGTH),
            value = dispositorStrength
        )
        KitInnerDivider()
        KemaMeterRow(
            label = stringResource(StringKeyDosha.KEMA_BRIGHTNESS),
            value = moon.brightness.getLocalizedName(language),
            fraction = brightnessFraction(moon.brightness),
            color = brightnessColor(moon.brightness)
        )
    }
}

/**
 * Who stands with the Moon. This replaces three fixed 56dp squares reading
 * "11H", "12H" and "1H" — which were the houses on either side of the Moon's
 * *house*, while the yoga is judged from the signs on either side of the
 * Moon's *sign*, and which named none of the planets involved. The three
 * lists the calculator fills in are now shown by name.
 */
@Composable
private fun MoonSupportCard(formation: KemadrumaYogaCalculator.KemadrumaFormation) {
    val isolated = formation.planetsInSecondFromMoon.isEmpty() &&
            formation.planetsInTwelfthFromMoon.isEmpty() &&
            formation.planetsConjunctMoon.isEmpty()

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KEMA_SURROUNDING_HOUSES),
            badge = { KitIconBadge(icon = Icons.Outlined.Shield, color = AppTheme.AccentPrimary) }
        )
        KitInnerDivider()
        PlanetGroup(
            label = stringResource(StringKeyDosha.KEMA_PLANETS_2ND),
            planets = formation.planetsInSecondFromMoon
        )
        PlanetGroup(
            label = stringResource(StringKeyDosha.KEMA_PLANETS_12TH),
            planets = formation.planetsInTwelfthFromMoon
        )
        PlanetGroup(
            label = stringResource(StringKeyDosha.KEMA_PLANETS_WITH_MOON),
            planets = formation.planetsConjunctMoon
        )
        if (isolated) {
            KitNote(
                text = stringResource(StringKeyDosha.KEMA_CONDITION_MET),
                icon = Icons.Default.Warning,
                tone = AppTheme.WarningColor
            )
        }
    }
}

@Composable
private fun PlanetGroup(label: String, planets: List<Planet>) {
    val language = LocalLanguage.current
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitFieldLabel(label)
        if (planets.isEmpty()) {
            Text(
                text = stringResource(StringKeyDosha.KEMA_HOUSE_EMPTY),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextMuted
            )
        } else {
            ChipFlowRow {
                planets.forEach { planet ->
                    PlanetChip(name = planet.getLocalizedName(language))
                }
            }
        }
    }
}

/** A name, never an abbreviation and never a symbol — both used to garble. */
@Composable
private fun PlanetChip(name: String) {
    Surface(
        color = AppTheme.ChipBackground,
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
    ) {
        Text(
            text = name,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = AppTheme.TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Cancellations
// ---------------------------------------------------------------------------

private fun LazyListScope.cancellationsTab(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    val cancellations = analysis.cancellations
    if (cancellations.isEmpty()) {
        item(key = "cx-empty") {
            KitCard {
                KitCardHeader(
                    title = if (analysis.isKemadrumaFormed) {
                        stringResource(StringKeyDosha.KEMA_NO_CANCELLATIONS)
                    } else {
                        stringResource(StringKeyDosha.KEMA_NA)
                    },
                    badge = { KitIconBadge(icon = Icons.Outlined.Shield, color = AppTheme.TextMuted) }
                )
                KitBody(
                    // The "not applicable" branch used to be a hardcoded English
                    // sentence sitting in the middle of a localized screen.
                    if (analysis.isKemadrumaFormed) {
                        stringResource(StringKeyDosha.KEMA_NO_CANCELLATIONS_DESC)
                    } else {
                        stringResource(StringKeyDosha.KEMA_NOT_APPLICABLE_DESC)
                    }
                )
            }
        }
        return
    }

    item(key = "cx-total") {
        TotalCancellationCard(
            score = analysis.totalCancellationScore,
            count = cancellations.size
        )
    }
    item(key = "cx-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.KEMA_ACTIVE_CANCELLATIONS),
            count = cancellations.size
        )
    }
    // Keyed by index: several cancellations legitimately share a BhangaType
    // (one per qualifying planet), so the type cannot be the key.
    items(count = cancellations.size, key = { index -> "cx-item-$index" }) { index ->
        BhangaCard(bhanga = cancellations[index])
    }
}

/**
 * Replaces an 80dp `CircularProgressIndicator` with "63%" typeset inside it
 * and a two-line column crammed against its right edge.
 */
@Composable
private fun TotalCancellationCard(score: Int, count: Int) {
    KitCard(
        background = AppTheme.SuccessColor.copy(alpha = 0.07f),
        border = AppTheme.SuccessColor.copy(alpha = 0.30f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KEMA_TOTAL_CANCELLATION),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Shield,
                    color = AppTheme.SuccessColor,
                    size = 52.dp
                )
            }
        )
        KitInnerDivider()
        KemaMeterRow(
            label = stringResource(StringKeyDosha.KEMA_CANCEL_STRENGTH),
            value = percentText(score),
            fraction = score / 100f,
            color = AppTheme.SuccessColor
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KEMA_CANCELLATION_LABEL),
            value = count.localized()
        )
    }
}

/**
 * One cancellation. The header used to hold a disc, a one-line-clamped serif
 * title, a "Via <planet>" subtitle and a `softWrap = false` "+30%" chip, all
 * on the same row — four things competing for one width. The strength now has
 * its own meter inside the expansion, and the type is read from its key
 * instead of `name.replace("_", " ")`.
 */
@Composable
private fun BhangaCard(bhanga: KemadrumaYogaCalculator.KemadrumaBhanga) {
    val language = LocalLanguage.current
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "bhanga-chevron"
    )
    val tone = if (bhanga.isEffective) AppTheme.SuccessColor else AppTheme.AccentGold

    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = bhanga.type.getLocalizedName(language),
            meta = bhanga.planet?.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.Shield, color = tone) },
            status = {
                StatusLine(
                    label = if (bhanga.isEffective) {
                        stringResource(StringKeyDosha.KEMA_CANCEL_COUNTED)
                    } else {
                        stringResource(StringKeyDosha.KEMA_CANCEL_PARTIAL)
                    },
                    color = tone
                )
            },
            trailing = { ExpandChevron(rotation) }
        )
        KitExpandable(expanded) {
            KitInnerDivider()
            KemaMeterRow(
                label = stringResource(StringKeyDosha.KEMA_CANCEL_STRENGTH),
                value = percentText(bhanga.strength),
                fraction = bhanga.strength / 100f,
                color = tone
            )
            bhanga.house?.let { house ->
                KitDataRow(
                    label = stringResource(StringKey.CHART_HOUSE),
                    value = house.localized()
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Impacts
// ---------------------------------------------------------------------------

/** One measured 0-100 score. [inverted] marks the ones where high is bad. */
private data class ImpactMetric(
    val label: String,
    val value: Int,
    val inverted: Boolean = false
)

private fun LazyListScope.impactsTab(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    item(key = "im-emotional") {
        val impact = analysis.emotionalImpact
        ImpactCard(
            title = stringResource(StringKeyDosha.KEMADRUMA_EMOTIONAL),
            icon = Icons.Outlined.Psychology,
            accent = AppTheme.LifeAreaLove,
            level = impact.overallLevel,
            metrics = listOf(
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_MENTAL_PEACE), impact.mentalPeace),
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_STABILITY), impact.emotionalStability),
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_CONFIDENCE), impact.confidenceLevel),
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_ANXIETY), impact.anxietyTendency, inverted = true),
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_DEPRESSION_RISK), impact.depressionRisk, inverted = true)
            ),
            recommendations = impact.recommendations
        )
    }
    item(key = "im-financial") {
        val impact = analysis.financialImpact
        ImpactCard(
            title = stringResource(StringKeyDosha.KEMADRUMA_FINANCIAL),
            icon = Icons.Outlined.TipsAndUpdates,
            accent = AppTheme.LifeAreaFinance,
            level = impact.overallLevel,
            metrics = listOf(
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_WEALTH_RETENTION), impact.wealthRetention),
                ImpactMetric(stringResource(StringKeyDosha.KEMA_FINANCIAL_STABILITY), impact.financialStability),
                ImpactMetric(stringResource(StringKeyDosha.KEMA_UNEXPECTED_EXPENSES), impact.unexpectedExpenses, inverted = true),
                ImpactMetric(stringResource(StringKeyDosha.KEMA_SUPPORT_OTHERS), impact.supportFromOthers)
            ),
            recommendations = impact.recommendations
        )
    }
    item(key = "im-social") {
        val impact = analysis.socialImpact
        ImpactCard(
            title = stringResource(StringKeyDosha.KEMADRUMA_SOCIAL),
            icon = Icons.Outlined.Brightness2,
            accent = AppTheme.AccentTeal,
            level = impact.overallLevel,
            metrics = listOf(
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_FAMILY_SUPPORT), impact.familySupport),
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_FRIENDSHIP), impact.friendshipQuality),
                ImpactMetric(stringResource(StringKeyDosha.KEMA_PUBLIC_IMAGE), impact.publicImage),
                ImpactMetric(stringResource(StringKeyDosha.KEMADRUMA_ISOLATION), impact.isolationTendency, inverted = true)
            ),
            recommendations = impact.recommendations
        )
    }
    if (analysis.activationPeriods.isNotEmpty()) {
        item(key = "im-periods") { ActivationPeriodsCard(analysis.activationPeriods) }
    }
}

/**
 * An impact. The old card typed the level twice — once as "Impact Level: HIGH"
 * clamped to two lines under the title, once as a `softWrap = false` chip on
 * the same row — and showed none of the four or five 0-100 scores behind it.
 * Now the level is one `StatusLine` and each score is a labelled meter.
 */
@Composable
private fun ImpactCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    level: KemadrumaYogaCalculator.ImpactLevel,
    metrics: List<ImpactMetric>,
    recommendations: List<String>
) {
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "impact-chevron"
    )
    val hasDetail = recommendations.isNotEmpty()
    // Hoisted: a conditional lambda written inline at the call site makes the
    // compiler infer the parameter type from the `else null` branch first.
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

    KitCard(onClick = toggle) {
        KitCardHeader(
            title = title,
            badge = { KitIconBadge(icon = icon, color = accent) },
            status = {
                StatusLine(
                    label = stringResource(level.key),
                    color = impactLevelColor(level)
                )
            },
            trailing = trailing
        )
        KitInnerDivider()
        metrics.forEach { metric ->
            KemaMeterRow(
                label = metric.label,
                value = percentText(metric.value),
                fraction = metric.value / 100f,
                color = if (metric.inverted) riskTone(metric.value) else scoreTone(metric.value)
            )
        }
        KitExpandable(expanded) {
            KitInnerDivider()
            KitFieldLabel(stringResource(StringKeyDosha.KEMA_RECOMMENDATIONS))
            recommendations.forEach { recommendation ->
                KitBullet(text = recommendation, markerColor = accent)
            }
        }
    }
}

/**
 * Activation periods. The old list was `periods.take(5)` — it silently dropped
 * anything past the fifth — inside rows that put a two-line reason beside a
 * `softWrap = false` intensity chip. It also printed the raw English `reason`
 * while `reasonKey` sat unused beside it.
 */
@Composable
private fun ActivationPeriodsCard(periods: List<KemadrumaYogaCalculator.ActivationPeriod>) {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KEMADRUMA_ACTIVATION),
            badge = { KitIconBadge(icon = Icons.Outlined.Schedule, color = AppTheme.AccentPrimary) }
        )
        periods.forEach { period ->
            KitInnerDivider()
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                Text(
                    text = period.planet.getLocalizedName(language),
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S18,
                    lineHeight = NeoVedicFontSizes.S24,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = periodTypeLabel(period.periodType),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S18,
                    color = AppTheme.TextMuted
                )
                KitBody(period.reasonKey?.let { stringResource(it) } ?: period.reason)
                KemaMeterRow(
                    label = stringResource(StringKeyDosha.KEMA_INTENSITY),
                    value = intensityLabel(period.intensity),
                    fraction = period.intensity / 5f,
                    color = intensityColor(period.intensity)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Remedies
// ---------------------------------------------------------------------------

private fun LazyListScope.remediesTab(analysis: KemadrumaYogaCalculator.KemadrumaAnalysis) {
    if (analysis.remedies.isEmpty()) {
        item(key = "rm-none") {
            KitCard {
                KitCardHeader(
                    title = stringResource(StringKeyDosha.KEMA_NO_REMEDIES_NEEDED),
                    badge = { KitIconBadge(icon = Icons.Outlined.Healing, color = AppTheme.SuccessColor) }
                )
                // This used to read "Fully Cancelled": the wrong key was passed,
                // so the explanation was a two-word status label.
                KitBody(stringResource(StringKeyDosha.KEMA_NO_REMEDIES_DESC))
            }
        }
        return
    }

    val grouped = analysis.remedies.groupBy { it.category }
    grouped.forEach { (category, remedies) ->
        item(key = "rm-${category.name}") {
            RemedyCategoryCard(category = category, remedies = remedies)
        }
    }
}

/**
 * A remedy group. The category was printed as `name.replace("_", " ")` — so a
 * Nepali reader got "GEMSTONE" — next to a count in a `softWrap = false` chip
 * wedged between the title and the chevron.
 */
@Composable
private fun RemedyCategoryCard(
    category: KemadrumaYogaCalculator.RemedyCategory,
    remedies: List<KemadrumaYogaCalculator.KemadrumaRemedy>
) {
    var expanded by remember { mutableStateOf(true) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "remedy-chevron"
    )

    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = stringResource(category.key),
            meta = stringResource(StringKey.FEATURE_REMEDIES) + " · " + remedies.size.localized(),
            badge = { KitIconBadge(icon = Icons.Outlined.Healing, color = AppTheme.AccentPrimary) },
            trailing = { ExpandChevron(rotation) }
        )
        KitExpandable(expanded) {
            remedies.forEach { remedy ->
                KitInnerDivider()
                RemedyBlock(remedy)
            }
        }
    }
}

@Composable
private fun RemedyBlock(remedy: KemadrumaYogaCalculator.KemadrumaRemedy) {
    val description = remedy.descriptionKey?.let { stringResource(it) } ?: remedy.description
    val timing = remedy.timingKey?.let { stringResource(it) } ?: remedy.timing

    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        StatusLine(
            label = priorityLabel(remedy.priority),
            color = priorityColor(remedy.priority)
        )
        KitBody(text = description, color = AppTheme.TextPrimary)
        if (timing.isNotBlank()) {
            Text(
                text = stringResource(StringKeyDosha.KEMA_TIMING_LABEL, timing),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun KemadrumaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(StringKeyDosha.KEMA_ABOUT_TITLE_MODAL),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Text(
                text = stringResource(StringKeyDosha.KEMA_ABOUT_DESC),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S22,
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
        containerColor = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    )
}

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/**
 * Label on one side, value on the other, meter underneath. The label owns the
 * slack, so a long Nepali metric name pushes the value right instead of being
 * clipped, and the value is never typeset inside the bar.
 */
@Composable
private fun KemaMeterRow(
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

/** Full-screen state. Grows with its text instead of sitting in a fixed box. */
@Composable
private fun KemaStateBlock(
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

/** Degrees and minutes, in the reader's own numerals. */
@Composable
private fun degreeText(degree: Double): String {
    val whole = degree.toInt()
    val minutes = ((degree - whole) * 60.0).toInt().coerceIn(0, 59)
    return whole.localized() + "° " + minutes.localized() + "'"
}

@Composable
private fun periodTypeLabel(raw: String): String =
    if (raw.contains("/")) {
        stringResource(StringKey.DASHA_MAHADASHA) + " / " + stringResource(StringKey.DASHA_ANTARDASHA)
    } else {
        raw
    }

@Composable
private fun statusColor(status: KemadrumaYogaCalculator.KemadrumaStatus): Color = when (status) {
    KemadrumaYogaCalculator.KemadrumaStatus.NOT_PRESENT -> AppTheme.SuccessColor
    KemadrumaYogaCalculator.KemadrumaStatus.FULLY_CANCELLED -> AppTheme.SuccessColor
    KemadrumaYogaCalculator.KemadrumaStatus.MOSTLY_CANCELLED -> AppTheme.AccentTeal
    KemadrumaYogaCalculator.KemadrumaStatus.PARTIALLY_CANCELLED -> AppTheme.AccentGold
    KemadrumaYogaCalculator.KemadrumaStatus.WEAKLY_CANCELLED -> AppTheme.WarningColor
    KemadrumaYogaCalculator.KemadrumaStatus.ACTIVE_MODERATE -> WarningDark
    KemadrumaYogaCalculator.KemadrumaStatus.ACTIVE_SEVERE -> AppTheme.ErrorColor
}

@Composable
private fun brightnessColor(brightness: KemadrumaYogaCalculator.MoonBrightness): Color = when (brightness) {
    KemadrumaYogaCalculator.MoonBrightness.FULL -> AppTheme.SuccessColor
    KemadrumaYogaCalculator.MoonBrightness.BRIGHT -> AppTheme.AccentTeal
    KemadrumaYogaCalculator.MoonBrightness.AVERAGE -> AppTheme.AccentGold
    KemadrumaYogaCalculator.MoonBrightness.DIM -> AppTheme.WarningColor
    KemadrumaYogaCalculator.MoonBrightness.NEW -> AppTheme.ErrorColor
}

private fun brightnessFraction(brightness: KemadrumaYogaCalculator.MoonBrightness): Float = when (brightness) {
    KemadrumaYogaCalculator.MoonBrightness.FULL -> 1f
    KemadrumaYogaCalculator.MoonBrightness.BRIGHT -> 0.8f
    KemadrumaYogaCalculator.MoonBrightness.AVERAGE -> 0.6f
    KemadrumaYogaCalculator.MoonBrightness.DIM -> 0.4f
    KemadrumaYogaCalculator.MoonBrightness.NEW -> 0.2f
}

@Composable
private fun impactLevelColor(level: KemadrumaYogaCalculator.ImpactLevel): Color = when (level) {
    KemadrumaYogaCalculator.ImpactLevel.SEVERE -> AppTheme.ErrorColor
    KemadrumaYogaCalculator.ImpactLevel.HIGH -> WarningDark
    KemadrumaYogaCalculator.ImpactLevel.MODERATE -> AppTheme.WarningColor
    KemadrumaYogaCalculator.ImpactLevel.MILD -> AppTheme.AccentGold
    KemadrumaYogaCalculator.ImpactLevel.MINIMAL -> AppTheme.AccentTeal
    KemadrumaYogaCalculator.ImpactLevel.POSITIVE -> AppTheme.SuccessColor
}

/** Higher is better. */
@Composable
private fun scoreTone(value: Int): Color = when {
    value >= 70 -> AppTheme.SuccessColor
    value >= 45 -> AppTheme.AccentTeal
    value >= 25 -> AppTheme.WarningColor
    else -> AppTheme.ErrorColor
}

/** Higher is worse. */
@Composable
private fun riskTone(value: Int): Color = when {
    value >= 70 -> AppTheme.ErrorColor
    value >= 45 -> AppTheme.WarningColor
    value >= 25 -> AppTheme.AccentGold
    else -> AppTheme.SuccessColor
}

@Composable
private fun intensityColor(intensity: Int): Color = when (intensity) {
    5 -> AppTheme.ErrorColor
    4 -> WarningDark
    3 -> AppTheme.WarningColor
    2 -> AppTheme.AccentGold
    1 -> AppTheme.AccentTeal
    else -> AppTheme.TextMuted
}

@Composable
private fun intensityLabel(intensity: Int): String = when (intensity) {
    5 -> stringResource(StringKeyDosha.KEMA_SEV_VERY_HIGH)
    4 -> stringResource(StringKeyDosha.KEMA_SEV_HIGH)
    3 -> stringResource(StringKeyDosha.KEMA_SEV_MODERATE)
    2 -> stringResource(StringKeyDosha.KEMA_SEV_LOW)
    1 -> stringResource(StringKeyDosha.KEMA_SEV_MILD)
    else -> stringResource(StringKeyDosha.LABEL_UNKNOWN)
}

@Composable
private fun priorityLabel(priority: Int): String = when (priority) {
    1 -> stringResource(StringKeyDosha.KEMA_PRIORITY_ESSENTIAL)
    2 -> stringResource(StringKeyDosha.KEMA_PRIORITY_RECOMMENDED)
    else -> stringResource(StringKeyDosha.KEMA_PRIORITY_OPTIONAL)
}

@Composable
private fun priorityColor(priority: Int): Color = when (priority) {
    1 -> AppTheme.ErrorColor
    2 -> AppTheme.WarningColor
    3 -> AppTheme.AccentTeal
    else -> AppTheme.TextMuted
}
