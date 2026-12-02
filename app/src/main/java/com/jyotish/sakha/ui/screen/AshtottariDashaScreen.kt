package com.jyotish.sakha.ui.screen

import com.jyotish.sakha.ui.components.dasha.DashaNowCard
import com.jyotish.sakha.ui.components.dasha.DashaLevel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.localizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.AshtottariAntardasha
import com.jyotish.sakha.ephemeris.AshtottariDashaCalculator
import com.jyotish.sakha.ephemeris.AshtottariDashaResult
import com.jyotish.sakha.ephemeris.AshtottariInterpretation
import com.jyotish.sakha.ephemeris.AshtottariMahadasha
import com.jyotish.sakha.ephemeris.PlanetRelationship
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.components.common.JyotishTabRow
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitLine
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.KitTag
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Ashtottari Dasha - the 108-year conditional cycle.
 *
 * Three tabs answer three different questions: does this cycle apply to this
 * chart at all, when does each lord rule, and what is it held to mean. Every
 * figure the calculator produces is shown on a full-width labelled row, so
 * nothing is clipped or wrapped into a second line inside a chip.
 *
 * Reference: BPHS Chapter 46, Uttara Kalamrita.
 */

/** The fixed Ashtottari order and the years each lord holds. Ketu has none. */
private val ASHTOTTARI_ORDER: List<Pair<Planet, Int>> = listOf(
    Planet.SUN to 6,
    Planet.MOON to 15,
    Planet.MARS to 8,
    Planet.MERCURY to 17,
    Planet.SATURN to 10,
    Planet.JUPITER to 19,
    Planet.RAHU to 12,
    Planet.VENUS to 21
)

private val KENDRA_HOUSES = listOf(1, 4, 7, 10)
private val TRIKONA_HOUSES = listOf(1, 5, 9)

/** The gap that tells two facts apart on a meta line. There is no glyph in it. */
private const val META_GAP = "   "

private data class AshtottariActivePeriod(
    val mahadasha: AshtottariMahadasha?,
    val antardasha: AshtottariAntardasha?
)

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

private fun resolveActiveAshtottariPeriod(
    result: AshtottariDashaResult,
    asOf: LocalDateTime
): AshtottariActivePeriod {
    val currentMahadasha = result.mahadashas.find { md ->
        !asOf.isBefore(md.startDate) && asOf.isBefore(md.endDate)
    }
    val currentAntardasha = currentMahadasha?.let { md ->
        AshtottariDashaCalculator.calculateAntardashas(md, asOf).find { ad ->
            !asOf.isBefore(ad.startDate) && asOf.isBefore(ad.endDate)
        }
    }
    return AshtottariActivePeriod(currentMahadasha, currentAntardasha)
}

private fun resolveZoneId(timezone: String?): ZoneId =
    com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone) ?: ZoneId.systemDefault()

private fun periodFraction(
    start: LocalDateTime,
    end: LocalDateTime,
    asOf: LocalDateTime
): Float {
    if (!asOf.isAfter(start)) return 0f
    if (!asOf.isBefore(end)) return 1f
    val total = ChronoUnit.DAYS.between(start, end).toDouble()
    if (total <= 0.0) return 0f
    val elapsed = ChronoUnit.DAYS.between(start, asOf).toDouble()
    return (elapsed / total).coerceIn(0.0, 1.0).toFloat()
}

// ------------------------------------------------------------------ screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AshtottariDashaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.ASHTOTTARI_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = LocalLanguage.current
    val zoneId = remember(chart.birthData.timezone) { resolveZoneId(chart.birthData.timezone) }
    val asOf = rememberZonedNow(zoneId)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var expandedIndex by rememberSaveable { mutableIntStateOf(-1) }
    var outcome by remember { mutableStateOf<Result<AshtottariDashaResult>?>(null) }

    LaunchedEffect(chart) {
        outcome = null
        // The whole 108-year run is built up front; keep it off the frame thread.
        outcome = withContext(Dispatchers.Default) {
            runCatching { AshtottariDashaCalculator.calculateAshtottariDasha(chart) }
        }
    }

    val result = outcome?.getOrNull()
    val activePeriod = remember(result, asOf) {
        result?.let { resolveActiveAshtottariPeriod(it, asOf) }
    }

    val tabs = listOf(
        TabItem(title = StringResources.get(StringKeyDosha.SCREEN_ABOUT, language)),
        TabItem(title = StringResources.get(StringKeyDosha.SCREEN_TIMELINE, language)),
        TabItem(title = StringResources.get(StringKeyDosha.SCREEN_INTERPRETATION, language))
    )

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            JyotishPageHeader(
                title = stringResource(StringKeyDosha.ASHTOTTARI_TITLE),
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

                result == null -> JyotishEmptyState(
                    title = stringResource(StringKeyUIExtra.ASH_ERROR),
                    subtitle = outcome?.exceptionOrNull()?.message
                        ?: stringResource(StringKeyUICommon.NO_DATA),
                    icon = Icons.Outlined.Warning
                )

                else -> {
                    JyotishTabRow(
                        tabs = tabs,
                        selectedIndex = selectedTab,
                        onTabSelected = { selectedTab = it },
                        modifier = Modifier.padding(
                            horizontal = JyotishTokens.ScreenPadding,
                            vertical = JyotishTokens.SpaceXS
                        )
                    )
                    // A shared scroll position carries an offset from the long
                    // timeline into the two short tabs, so give each its own.
                    key(selectedTab) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = screenContentPadding(),
                            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
                        ) {
                            when (selectedTab) {
                                0 -> aboutItems(result, activePeriod, asOf)
                                1 -> timelineItems(
                                    result = result,
                                    activePeriod = activePeriod,
                                    asOf = asOf,
                                    expandedIndex = expandedIndex,
                                    onToggle = { index ->
                                        expandedIndex = if (expandedIndex == index) -1 else index
                                    }
                                )
                                else -> interpretationItems(result.interpretation)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ shared

@Composable
private fun relationshipTone(relationship: PlanetRelationship): Color = when (relationship) {
    PlanetRelationship.FRIEND -> AppTheme.SuccessColor
    PlanetRelationship.ENEMY -> AppTheme.ErrorColor
    PlanetRelationship.NEUTRAL -> AppTheme.TextMuted
    PlanetRelationship.SAME -> AppTheme.AccentTeal
}

@Composable
private fun relationshipLabel(relationship: PlanetRelationship): String = when (relationship) {
    PlanetRelationship.FRIEND -> stringResource(StringKeyDosha.RELATIONSHIP_FRIEND)
    PlanetRelationship.ENEMY -> stringResource(StringKeyDosha.RELATIONSHIP_ENEMY)
    PlanetRelationship.NEUTRAL -> stringResource(StringKeyDosha.RELATIONSHIP_NEUTRAL)
    PlanetRelationship.SAME -> stringResource(StringKeyDosha.RELATIONSHIP_SAME)
}

@Composable
private fun yearsLabel(years: Double): String =
    stringResource(StringKeyUIExtra.ASH_YEARS_FMT, years.localized(1))

@Composable
private fun wholeYearsLabel(years: Int): String =
    stringResource(StringKeyUIExtra.ASH_YEARS_FMT, years.localized())

@Composable
private fun dateRange(start: LocalDateTime, end: LocalDateTime): String =
    stringResource(
        StringKeyUIExtra.SAP_RANGE,
        start.formatLocalized(DateFormat.SHORT),
        end.formatLocalized(DateFormat.SHORT)
    )

@Composable
private fun percentLabel(fraction: Float): String =
    (fraction * 100f).toInt().localized() + "%"

/**
 * Label left, value right. Both sides are free to wrap onto as many lines as
 * they need, which is what stops a long Devanagari value from being clipped.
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
            style = JyotishTypeScale.BodyCompact,
            color = AppTheme.TextMuted
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f, fill = false),
            style = JyotishTypeScale.RowTitle,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}

/**
 * A labelled meter. The number sits beside its label on a full-width row
 * rather than inside the bar, so the fill can never clip it.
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

// --------------------------------------------------------------- about tab

private fun LazyListScope.aboutItems(
    result: AshtottariDashaResult,
    activePeriod: AshtottariActivePeriod?,
    asOf: LocalDateTime
) {
    item(key = "applicability") { ApplicabilityCard(result) }
    item(key = "seed") { BirthSeedCard(result) }

    val mahadasha = activePeriod?.mahadasha
    val antardasha = activePeriod?.antardasha
    if (mahadasha != null) {
        item(key = "current") {
            CurrentPeriodCard(
                mahadasha = mahadasha,
                antardasha = antardasha,
                asOf = asOf
            )
        }
    } else {
        item(key = "current-none") {
            KitCard {
                KitCardHeader(title = stringResource(StringKeyDosha.ASHTOTTARI_CURRENT_PERIOD))
                KitNote(
                    text = stringResource(StringKeyUIExtra.ASH_NOT_RUNNING),
                    icon = Icons.Outlined.Info
                )
            }
        }
    }

    item(key = "cycle") { CycleCard() }
    item(key = "about") { AboutCard() }
}

@Composable
private fun ApplicabilityCard(result: AshtottariDashaResult) {
    val language = LocalLanguage.current
    val applicability = result.applicability
    val house = applicability.rahuFromLagnaLord
    val isApplicable = applicability.isApplicable
    val tone = if (isApplicable) AppTheme.SuccessColor else AppTheme.WarningColor
    val icon: ImageVector = if (isApplicable) Icons.Outlined.CheckCircle else Icons.Outlined.Info

    val verdict = when {
        house == null -> stringResource(StringKeyUIExtra.ASH_POSITIONS_MISSING)
        house in KENDRA_HOUSES -> stringResource(StringKeyUIExtra.ASH_IN_KENDRA)
        house in TRIKONA_HOUSES -> stringResource(StringKeyUIExtra.ASH_IN_TRIKONA)
        else -> stringResource(StringKeyUIExtra.ASH_NOT_IN)
    }
    val statusLabel = if (isApplicable) {
        stringResource(StringKeyDosha.ASHTOTTARI_APPLICABLE)
    } else {
        stringResource(StringKeyDosha.ASHTOTTARI_NOT_APPLICABLE)
    }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.ASHTOTTARI_APPLICABILITY),
            badge = { KitIconBadge(icon = icon, color = tone) },
            status = { StatusLine(label = statusLabel, color = tone) }
        )
        KitBody(text = verdict)

        if (house != null) {
            KitInnerDivider()
            applicability.lagnaLord?.let { lord ->
                LabelValueRow(
                    label = stringResource(StringKeyUIExtra.ASH_LAGNA_LORD),
                    value = lord.getLocalizedName(language)
                )
            }
            applicability.rahuSign?.let { sign ->
                LabelValueRow(
                    label = stringResource(StringKeyUIExtra.ASH_RAHU_SIGN),
                    value = sign.localizedName()
                )
            }
            LabelValueRow(
                label = stringResource(StringKeyDosha.ASHTOTTARI_RAHU_FROM_LAGNA_LORD),
                value = stringResource(StringKeyUIExtra.ASK_HOUSE_FMT, house.localized())
            )
        }

        KitNote(text = stringResource(StringKeyUIExtra.ASH_APPLICABILITY_RULE))
    }
}

@Composable
private fun BirthSeedCard(result: AshtottariDashaResult) {
    val language = LocalLanguage.current

    KitCard {
        KitCardHeader(title = stringResource(StringKeyUIExtra.ASH_BIRTH_SEED))
        LabelValueRow(
            label = stringResource(StringKeyDosha.BIRTH_NAKSHATRA),
            value = result.moonNakshatra.localizedName()
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.ASHTOTTARI_STARTING_LORD),
            value = result.startingLord.getLocalizedName(language)
        )
        LabelValueRow(
            label = stringResource(StringKeyDosha.ASHTOTTARI_BALANCE),
            value = yearsLabel(result.balanceAtBirth)
        )
        KitNote(text = stringResource(StringKeyUIExtra.ASH_BALANCE_NOTE))
    }
}

@Composable
private fun CurrentPeriodCard(
    mahadasha: AshtottariMahadasha,
    antardasha: AshtottariAntardasha?,
    asOf: LocalDateTime
) {
    val language = LocalLanguage.current
    val mahaLabel = stringResource(StringKeyDosha.ASHTOTTARI_MAHADASHA_LABEL)
    val antarLabel = stringResource(StringKeyDosha.ASHTOTTARI_ANTARDASHA_LABEL)
    val levels = buildList {
        add(
            DashaLevel(
                label = mahaLabel,
                name = mahadasha.planet.getLocalizedName(language),
                range = "${mahadasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} - ${mahadasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)}",
                progress = periodFraction(mahadasha.startDate, mahadasha.endDate, asOf),
                planet = mahadasha.planet
            )
        )
        if (antardasha != null) add(
            DashaLevel(
                label = antarLabel,
                name = antardasha.antardashaLord.getLocalizedName(language),
                range = "${antardasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} - ${antardasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)}",
                progress = (antardasha.getProgressPercent(asOf) / 100.0).toFloat(),
                planet = antardasha.antardashaLord
            )
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceMD)) {
        DashaNowCard(levels = levels, modifier = Modifier.fillMaxWidth())
        CurrentPeriodDetails(mahadasha, antardasha, asOf)
    }
}

@Composable
private fun CurrentPeriodDetails(
    mahadasha: AshtottariMahadasha,
    antardasha: AshtottariAntardasha?,
    asOf: LocalDateTime
) {
    val language = LocalLanguage.current
    val mahaFraction = periodFraction(mahadasha.startDate, mahadasha.endDate, asOf)

    KitCard {
        KitCardHeader(
            title = mahadasha.planet.getLocalizedName(language),
            meta = stringResource(StringKeyDosha.ASHTOTTARI_MAHADASHA_LABEL),
            badge = {
                KitBadge(
                    text = mahadasha.planet.localizedAbbr(),
                    color = AppTheme.getPlanetColor(mahadasha.planet)
                )
            },
            status = {
                StatusLine(
                    label = stringResource(StringKeyDosha.CURRENT_LABEL),
                    color = AppTheme.SuccessColor
                )
            }
        )
        LabelValueRow(
            label = stringResource(StringKeyUIExtra.ASH_STARTS),
            value = mahadasha.startDate.formatLocalized(DateFormat.FULL)
        )
        LabelValueRow(
            label = stringResource(StringKeyUIExtra.ASH_ENDS),
            value = mahadasha.endDate.formatLocalized(DateFormat.FULL)
        )
        LabelValueRow(
            label = stringResource(StringKey.DASHA_DURATION),
            value = yearsLabel(mahadasha.actualYears)
        )
        MeterRow(
            label = stringResource(StringKey.DASHA_PROGRESS),
            value = percentLabel(mahaFraction),
            fraction = mahaFraction,
            color = AppTheme.AccentPrimary
        )

        if (antardasha != null) {
            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyDosha.ASHTOTTARI_ANTARDASHA_LABEL))
            LabelValueRow(
                label = antardasha.antardashaLord.getLocalizedName(language),
                value = relationshipLabel(antardasha.relationship),
                valueColor = relationshipTone(antardasha.relationship)
            )
            LabelValueRow(
                label = stringResource(StringKeyUIExtra.ASH_STARTS),
                value = antardasha.startDate.formatLocalized(DateFormat.FULL)
            )
            LabelValueRow(
                label = stringResource(StringKeyUIExtra.ASH_ENDS),
                value = antardasha.endDate.formatLocalized(DateFormat.FULL)
            )
            val antarFraction = (antardasha.getProgressPercent(asOf) / 100.0).toFloat()
            MeterRow(
                label = stringResource(StringKeyUIExtra.ASH_ELAPSED),
                value = percentLabel(antarFraction),
                fraction = antarFraction,
                color = relationshipTone(antardasha.relationship)
            )
        }
    }
}

@Composable
private fun CycleCard() {
    val language = LocalLanguage.current

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyUIExtra.ASH_CYCLE),
            meta = stringResource(StringKeyDosha.ASHTOTTARI_TOTAL_YEARS)
        )
        ASHTOTTARI_ORDER.forEach { entry ->
            LabelValueRow(
                label = entry.first.getLocalizedName(language),
                value = wholeYearsLabel(entry.second)
            )
        }
        KitNote(text = stringResource(StringKeyUIExtra.ASH_CYCLE_NOTE))
    }
}

@Composable
private fun AboutCard() {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyUIExtra.ASH_ABOUT),
            meta = stringResource(StringKeyDosha.ASHTOTTARI_SUBTITLE)
        )
        KitBody(text = stringResource(StringKeyDosha.ASHTOTTARI_ABOUT_DESC))
        KitBody(text = stringResource(StringKeyDosha.ASHTOTTARI_ABOUT_DESC_FULL))
        KitNote(text = stringResource(StringKeyDosha.ASHTOTTARI_PLANETS_USED))
    }
}

// ------------------------------------------------------------ timeline tab

private fun LazyListScope.timelineItems(
    result: AshtottariDashaResult,
    activePeriod: AshtottariActivePeriod?,
    asOf: LocalDateTime,
    expandedIndex: Int,
    onToggle: (Int) -> Unit
) {
    item(key = "timeline-note") {
        KitCard {
            KitCardHeader(
                title = stringResource(StringKeyDosha.ASHTOTTARI_TIMELINE_TITLE),
                meta = stringResource(StringKeyDosha.ASHTOTTARI_TIMELINE_DESC)
            )
            KitNote(text = stringResource(StringKeyUIExtra.ASH_TIMELINE_NOTE))
        }
    }

    val mahadashas = result.mahadashas
    val current = activePeriod?.mahadasha
    val currentAntardashaLord = activePeriod?.antardasha?.antardashaLord

    items(count = mahadashas.size, key = { index -> "md-" + index }) { index ->
        val mahadasha = mahadashas[index]
        val isCurrent = mahadasha == current
        MahadashaCard(
            mahadasha = mahadasha,
            isCurrent = isCurrent,
            currentAntardashaLord = if (isCurrent) currentAntardashaLord else null,
            expanded = expandedIndex == index,
            onToggle = { onToggle(index) },
            asOf = asOf
        )
    }
}

@Composable
private fun MahadashaCard(
    mahadasha: AshtottariMahadasha,
    isCurrent: Boolean,
    currentAntardashaLord: Planet?,
    expanded: Boolean,
    onToggle: () -> Unit,
    asOf: LocalDateTime
) {
    val language = LocalLanguage.current
    // Keyed on the mahadasha alone: the antardasha boundaries never move, and
    // the running one is identified by its lord rather than by list equality.
    val antardashas = remember(mahadasha) {
        AshtottariDashaCalculator.calculateAntardashas(mahadasha, mahadasha.startDate)
    }
    val fraction = periodFraction(mahadasha.startDate, mahadasha.endDate, asOf)
    val planetColor = AppTheme.getPlanetColor(mahadasha.planet)
    val currentLabel = stringResource(StringKeyDosha.CURRENT_LABEL)
    val statusSlot: (@Composable () -> Unit)? = if (isCurrent) {
        { StatusLine(label = currentLabel, color = AppTheme.SuccessColor) }
    } else {
        null
    }
    val hint = if (expanded) {
        stringResource(StringKeyUIExtra.ASH_TAP_COLLAPSE)
    } else {
        stringResource(StringKeyUIExtra.ASH_SUB_PERIODS_FMT, antardashas.size.localized()) +
            META_GAP + stringResource(StringKeyUIExtra.ASH_TAP_EXPAND)
    }

    KitCard(
        onClick = onToggle,
        border = if (isCurrent) AppTheme.AccentPrimary else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = mahadasha.planet.getLocalizedName(language),
            meta = yearsLabel(mahadasha.actualYears),
            badge = { KitBadge(text = mahadasha.planet.localizedAbbr(), color = planetColor) },
            status = statusSlot
        )
        LabelValueRow(
            label = stringResource(StringKeyUIExtra.ASH_STARTS),
            value = mahadasha.startDate.formatLocalized(DateFormat.FULL)
        )
        LabelValueRow(
            label = stringResource(StringKeyUIExtra.ASH_ENDS),
            value = mahadasha.endDate.formatLocalized(DateFormat.FULL)
        )

        if (isCurrent) {
            MeterRow(
                label = stringResource(StringKey.DASHA_PROGRESS),
                value = percentLabel(fraction),
                fraction = fraction,
                color = AppTheme.AccentPrimary
            )
        }

        KitNote(text = hint)

        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyDosha.ASHTOTTARI_ANTARDASHAS_TITLE))
            KitNote(text = stringResource(StringKeyUIExtra.ASH_RELATION_NOTE))
            antardashas.forEach { antardasha ->
                AntardashaRow(
                    antardasha = antardasha,
                    isCurrent = antardasha.antardashaLord == currentAntardashaLord
                )
            }
        }
    }
}

@Composable
private fun AntardashaRow(
    antardasha: AshtottariAntardasha,
    isCurrent: Boolean
) {
    val language = LocalLanguage.current
    val tone = relationshipTone(antardasha.relationship)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
            .background(if (isCurrent) AppTheme.ChipBackground else Color.Transparent)
            .padding(
                horizontal = if (isCurrent) 10.dp else 0.dp,
                vertical = ScreenSpacing.TightGap
            ),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
    ) {
        LabelValueRow(
            label = antardasha.antardashaLord.getLocalizedName(language),
            value = relationshipLabel(antardasha.relationship),
            valueColor = tone
        )
        Text(
            text = dateRange(antardasha.startDate, antardasha.endDate),
            style = JyotishTypeScale.Meta,
            color = AppTheme.TextSubtle
        )
        if (isCurrent) {
            StatusLine(
                label = stringResource(StringKeyDosha.CURRENT_LABEL),
                color = AppTheme.SuccessColor
            )
        }
    }
}

// ------------------------------------------------------ interpretation tab

private fun LazyListScope.interpretationItems(interpretation: AshtottariInterpretation) {
    val isEmpty = interpretation.keyThemes.isEmpty() &&
        interpretation.combinedEffects.isBlank() &&
        interpretation.mahadashaEffects.isEmpty() &&
        interpretation.antardashaEffects.isEmpty() &&
        interpretation.recommendations.isEmpty()

    if (isEmpty) {
        item(key = "no-interpretation") {
            KitCard {
                KitNote(
                    text = stringResource(StringKeyUICommon.NO_DATA),
                    icon = Icons.Outlined.Info
                )
            }
        }
        return
    }

    if (interpretation.keyThemes.isNotEmpty()) {
        item(key = "themes") {
            KitCard {
                KitCardHeader(title = stringResource(StringKeyDosha.KEY_THEMES))
                ChipFlowRow {
                    interpretation.keyThemes.forEach { theme ->
                        KitTag(text = theme)
                    }
                }
            }
        }
    }

    if (interpretation.combinedEffects.isNotBlank()) {
        item(key = "combined") {
            KitCard {
                KitCardHeader(title = stringResource(StringKeyDosha.SUDARSHANA_COMBINED_ANALYSIS))
                KitBody(text = interpretation.combinedEffects)
            }
        }
    }

    if (interpretation.mahadashaEffects.isNotEmpty()) {
        item(key = "md-effects") {
            EffectsCard(
                title = stringResource(StringKeyUIExtra.ASH_MD_EFFECTS),
                effects = interpretation.mahadashaEffects
            )
        }
    }

    if (interpretation.antardashaEffects.isNotEmpty()) {
        item(key = "ad-effects") {
            EffectsCard(
                title = stringResource(StringKeyUIExtra.ASH_AD_EFFECTS),
                effects = interpretation.antardashaEffects
            )
        }
    }

    if (interpretation.recommendations.isNotEmpty()) {
        item(key = "recommendations") {
            KitCard {
                KitCardHeader(title = stringResource(StringKeyDosha.SCREEN_RECOMMENDATIONS))
                interpretation.recommendations.forEachIndexed { index, recommendation ->
                    KitLine(text = recommendation)
                }
            }
        }
    }
}

@Composable
private fun EffectsCard(title: String, effects: List<String>) {
    KitCard {
        KitCardHeader(title = title)
        effects.forEach { effect ->
            KitLine(text = effect)
        }
    }
}
