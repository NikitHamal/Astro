package com.jyotish.sakha.ui.screen.chartdetail.tabs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalDateSystem
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.data.localization.formatDate
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ui.screen.chartdetail.ChartDetailColors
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
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Immutable
private data class VimshottariPeriod(
    val planet: Planet,
    val years: Int
)

private val VIMSHOTTARI_SEQUENCE: List<VimshottariPeriod> = listOf(
    VimshottariPeriod(Planet.KETU, 7),
    VimshottariPeriod(Planet.VENUS, 20),
    VimshottariPeriod(Planet.SUN, 6),
    VimshottariPeriod(Planet.MOON, 10),
    VimshottariPeriod(Planet.MARS, 7),
    VimshottariPeriod(Planet.RAHU, 18),
    VimshottariPeriod(Planet.JUPITER, 16),
    VimshottariPeriod(Planet.SATURN, 19),
    VimshottariPeriod(Planet.MERCURY, 17)
)

@Composable
private fun rememberTimelineNow(
    timeline: DashaCalculator.DashaTimeline,
    refreshMs: Long = 60_000L
): LocalDateTime {
    val now by produceState(initialValue = timeline.nowInTimelineZone(), key1 = timeline) {
        while (true) {
            value = timeline.nowInTimelineZone()
            delay(refreshMs)
        }
    }
    return now
}

@Composable
fun DashasTabContent(
    timeline: DashaCalculator.DashaTimeline,
    scrollToTodayEvent: SharedFlow<Unit>? = null,
    includeMicroLevels: Boolean = true,
    showInfoFooter: Boolean = true
) {
    val listState = rememberLazyListState()
    val asOf = rememberTimelineNow(timeline)
    val asOfDate = asOf.toLocalDate()
    val currentPeriod = remember(timeline, asOf) { timeline.getDashaAtDate(asOf) }

    var expandedMahadashaKeys by rememberSaveable { mutableStateOf(setOf<String>()) }
    var isDashaInfoExpanded by rememberSaveable { mutableStateOf(false) }
    var isSandhiSectionExpanded by rememberSaveable { mutableStateOf(true) }

    val upcomingSandhis = remember(timeline, asOf) {
        timeline.getUpcomingSandhisWithin(90, asOf)
    }

    val currentMahadashaIndex = remember(timeline, currentPeriod.mahadasha) {
        timeline.mahadashas.indexOfFirst { it == currentPeriod.mahadasha }
    }

    LaunchedEffect(scrollToTodayEvent) {
        scrollToTodayEvent?.collectLatest {
            if (currentMahadashaIndex >= 0) {
                val headerItemsCount = if (upcomingSandhis.isNotEmpty()) 4 else 3
                listState.animateScrollToItem(headerItemsCount + currentMahadashaIndex)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "current_period_header") {
            CurrentPeriodCard(
                timeline = timeline,
                asOf = asOf,
                includeMicroLevels = includeMicroLevels
            )
        }

        if (upcomingSandhis.isNotEmpty()) {
            item(key = "sandhi_alerts_section") {
                SandhiAlertsCard(
                    sandhis = upcomingSandhis,
                    asOfDate = asOfDate,
                    isExpanded = isSandhiSectionExpanded,
                    onToggleExpand = { isSandhiSectionExpanded = it }
                )
            }
        }

        item(key = "timeline_overview") {
            DashaTimelineCard(timeline = timeline, asOfDate = asOfDate)
        }

        item(key = "mahadasha_section_label") {
            SectionLabel(
                title = stringResource(StringKeyMatch.DASHA_LEVEL_MAHADASHA),
                count = timeline.mahadashas.size,
                accent = ChartDetailColors.AccentGold
            )
        }

        itemsIndexed(
            items = timeline.mahadashas,
            key = { index, mahadasha ->
                "mahadasha_${mahadasha.planet.name}_${mahadasha.startDate.toLocalDate().toEpochDay()}_$index"
            }
        ) { index, mahadasha ->
            val mahadashaKey = "${mahadasha.planet.name}_${mahadasha.startDate.toLocalDate().toEpochDay()}"
            val isCurrentMahadasha = mahadasha == currentPeriod.mahadasha
            val isExpanded = mahadashaKey in expandedMahadashaKeys

            MahadashaCard(
                mahadasha = mahadasha,
                currentAntardasha = if (isCurrentMahadasha) currentPeriod.antardasha else null,
                isCurrentMahadasha = isCurrentMahadasha,
                isExpanded = isExpanded,
                asOf = asOf,
                onToggleExpand = { expanded ->
                    expandedMahadashaKeys = if (expanded) {
                        expandedMahadashaKeys + mahadashaKey
                    } else {
                        expandedMahadashaKeys - mahadashaKey
                    }
                }
            )
        }

        if (showInfoFooter) {
            item(key = "dasha_info_footer") {
                DashaInfoCard(
                    isExpanded = isDashaInfoExpanded,
                    onToggleExpand = { isDashaInfoExpanded = it },
                    includeMicroLevels = includeMicroLevels
                )
            }
        }
    }
}

/**
 * A planet token that is not a glyph.
 *
 * Every circle in this screen used to hold `planet.symbol` — an astrological
 * character no bundled typeface covers, so Android fell back per glyph and
 * drew whatever it could find. The colour already identifies the planet and
 * the name is right beside it, so the orb carries no text at all.
 */
@Composable
private fun PlanetOrb(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.38f)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
private fun CurrentPeriodCard(
    timeline: DashaCalculator.DashaTimeline,
    asOf: LocalDateTime,
    includeMicroLevels: Boolean
) {
    val currentPeriod = remember(timeline, asOf) { timeline.getDashaAtDate(asOf) }
    val currentMahadasha = currentPeriod.mahadasha
    val currentAntardasha = currentPeriod.antardasha
    val currentPratyantardasha = currentPeriod.pratyantardasha
    val currentSookshmadasha = currentPeriod.sookshmadasha
    val currentPranadasha = currentPeriod.pranadasha
    val currentDehadasha = currentPeriod.dehadasha

    val language = LocalLanguage.current
    val asOfDate = asOf.toLocalDate()

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.DASHA_CURRENT_DASHA_PERIOD),
            meta = getLocalizedShortDescription(currentMahadasha, currentAntardasha, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Schedule,
                    color = ChartDetailColors.AccentGold,
                    size = 44.dp
                )
            }
        )

        BirthNakshatraInfo(timeline = timeline)

        if (currentMahadasha != null) {
            KitInnerDivider()

            DashaPeriodRow(
                label = stringResource(StringKeyMatch.DASHA_LEVEL_MAHADASHA),
                planet = currentMahadasha.planet,
                startDate = currentMahadasha.startDate.toLocalDate(),
                endDate = currentMahadasha.endDate.toLocalDate(),
                progress = currentMahadasha.getProgressPercent(asOf).toFloat() / 100f,
                remainingText = formatRemainingYearsLocalized(currentMahadasha.getRemainingYears(asOf), language)
            )

            currentAntardasha?.let { ad ->
                DashaPeriodRow(
                    label = stringResource(StringKeyMatch.DASHA_LEVEL_ANTARDASHA),
                    planet = ad.planet,
                    startDate = ad.startDate.toLocalDate(),
                    endDate = ad.endDate.toLocalDate(),
                    progress = ad.getProgressPercent(asOf).toFloat() / 100f,
                    remainingText = formatRemainingDaysLocalized(ChronoUnit.DAYS.between(asOf, ad.endDate), language)
                )
            }

            currentPratyantardasha?.let { pd ->
                DashaPeriodRow(
                    label = stringResource(StringKeyMatch.DASHA_LEVEL_PRATYANTARDASHA),
                    planet = pd.planet,
                    startDate = pd.startDate.toLocalDate(),
                    endDate = pd.endDate.toLocalDate(),
                    progress = calculateProgress(pd.startDate.toLocalDate(), pd.endDate.toLocalDate(), asOfDate),
                    remainingText = formatRemainingTimeLocalized(asOfDate, pd.endDate.toLocalDate(), language)
                )
            }

            if (includeMicroLevels) {
                currentSookshmadasha?.let { sd ->
                    DashaPeriodRow(
                        label = stringResource(StringKeyMatch.DASHA_LEVEL_SOOKSHMADASHA),
                        planet = sd.planet,
                        startDate = sd.startDate.toLocalDate(),
                        endDate = sd.endDate.toLocalDate(),
                        progress = calculateProgress(sd.startDate.toLocalDate(), sd.endDate.toLocalDate(), asOfDate),
                        remainingText = ""
                    )
                }

                currentPranadasha?.let { prd ->
                    DashaPeriodRow(
                        label = stringResource(StringKeyMatch.DASHA_LEVEL_PRANADASHA),
                        planet = prd.planet,
                        startDate = prd.startDate.toLocalDate(),
                        endDate = prd.endDate.toLocalDate(),
                        progress = calculateProgress(prd.startDate.toLocalDate(), prd.endDate.toLocalDate(), asOfDate),
                        remainingText = formatPranadashaDurationLocalized(prd.durationSeconds / 60, language)
                    )
                }

                currentDehadasha?.let { dd ->
                    DashaPeriodRow(
                        label = stringResource(StringKeyMatch.DASHA_LEVEL_DEHADASHA),
                        planet = dd.planet,
                        startDate = dd.startDate.toLocalDate(),
                        endDate = dd.endDate.toLocalDate(),
                        progress = calculateProgress(dd.startDate.toLocalDate(), dd.endDate.toLocalDate(), asOfDate),
                        remainingText = formatDehadashaDurationLocalized(dd.durationSeconds / 60, language)
                    )
                }
            }

            KitInnerDivider()

            CurrentPeriodSummary(
                mahadasha = currentMahadasha,
                antardasha = currentAntardasha
            )
        } else {
            KitNote(
                text = stringResource(StringKeyMatch.DASHA_UNABLE_CALCULATE),
                icon = Icons.Outlined.Info
            )
        }
    }
}

/**
 * Birth nakshatra and its lord.
 *
 * These were a symbol disc, a weighted column and an end-aligned column on one
 * row: at Nepali name lengths the lord column pushed the nakshatra name into
 * a wrap the row had no height for. Two full-width data rows instead.
 */
@Composable
private fun BirthNakshatraInfo(timeline: DashaCalculator.DashaTimeline) {
    val language = LocalLanguage.current
    val nakshatraLordColor = ChartDetailColors.getPlanetColor(timeline.birthNakshatraLord)

    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitDataRow(
            label = stringResource(StringKeyMatch.DASHA_BIRTH_NAKSHATRA),
            value = "${timeline.birthNakshatra.getLocalizedName(language)} \u00b7 ${stringResource(StringKeyMatch.DASHA_PADA)} ${formatNumber(timeline.birthNakshatraPada, language)}"
        )
        KitDataRow(
            label = stringResource(StringKeyMatch.DASHA_LORD),
            value = timeline.birthNakshatraLord.getLocalizedName(language),
            valueColor = nakshatraLordColor
        )
    }
}

@Composable
private fun SandhiAlertsCard(
    sandhis: List<DashaCalculator.DashaSandhi>,
    asOfDate: LocalDate,
    isExpanded: Boolean,
    onToggleExpand: (Boolean) -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "sandhi_rotation"
    )

    KitCard(
        onClick = { onToggleExpand(!isExpanded) },
        background = ChartDetailColors.AccentOrange.copy(alpha = 0.06f),
        border = ChartDetailColors.AccentOrange.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyMatch.DASHA_SANDHI_ALERTS),
            meta = stringResource(StringKeyMatch.DASHA_UPCOMING_TRANSITIONS, sandhis.size, 90),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.NotificationsActive,
                    color = ChartDetailColors.AccentOrange,
                    size = 44.dp
                )
            },
            trailing = {
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) {
                        stringResource(StringKeyMatch.DASHA_COLLAPSE)
                    } else {
                        stringResource(StringKeyMatch.DASHA_EXPAND)
                    },
                    tint = ChartDetailColors.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }
        )

        KitExpandable(expanded = isExpanded) {
            KitBody(text = stringResource(StringKeyMatch.DASHA_SANDHI_EXPLANATION))

            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                sandhis.forEach { sandhi ->
                    SandhiAlertRow(sandhi = sandhi, asOfDate = asOfDate)
                }
            }
        }
    }
}

/**
 * One upcoming transition.
 *
 * Two symbol discs, a swap icon, a weighted name column and an end-aligned
 * timing column shared one row, which left the transition name about a third
 * of the screen. The planets are named in full on their own line now and the
 * timing sits below as a status, where it cannot be compressed.
 */
@Composable
private fun SandhiAlertRow(
    sandhi: DashaCalculator.DashaSandhi,
    asOfDate: LocalDate,
    modifier: Modifier = Modifier
) {
    val toColor = ChartDetailColors.getPlanetColor(sandhi.toPlanet)
    val daysUntil = ChronoUnit.DAYS.between(asOfDate, sandhi.transitionDate.toLocalDate())
    val isImminent = daysUntil in 0..7
    val isWithinSandhi = sandhi.isWithinSandhi(asOfDate.atStartOfDay())

    val language = LocalLanguage.current
    val levelLabel = getDashaLevelName(sandhi.level, language)

    val timingText = when {
        isWithinSandhi -> stringResource(StringKeyMatch.DASHA_ACTIVE_NOW)
        daysUntil == 0L -> stringResource(StringKeyMatch.DASHA_TODAY)
        daysUntil == 1L -> stringResource(StringKeyMatch.DASHA_TOMORROW)
        isImminent -> stringResource(StringKeyMatch.DASHA_IN_DAYS, daysUntil.toInt())
        else -> formatDate(sandhi.transitionDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.MONTH_YEAR)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        color = when {
            isWithinSandhi -> ChartDetailColors.AccentOrange.copy(alpha = 0.14f)
            isImminent -> ChartDetailColors.AccentOrange.copy(alpha = 0.08f)
            else -> ChartDetailColors.CardBackgroundElevated
        },
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            if (isWithinSandhi || isImminent) {
                ChartDetailColors.AccentOrange.copy(alpha = 0.30f)
            } else {
                ChartDetailColors.BorderColor
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Text(
                text = "${sandhi.fromPlanet.getLocalizedName(language)} \u2192 ${sandhi.toPlanet.getLocalizedName(language)}",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S21,
                color = ChartDetailColors.TextPrimary
            )
            Text(
                text = "$levelLabel ${stringResource(StringKeyMatch.DASHA_TRANSITION)}",
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = ChartDetailColors.TextMuted
            )
            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
            StatusLine(
                label = timingText,
                color = if (isWithinSandhi || isImminent) ChartDetailColors.AccentOrange else toColor
            )
            if (!isWithinSandhi && daysUntil > 0) {
                Text(
                    text = "${formatDate(sandhi.sandhiStartDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.MONTH_YEAR)} \u2013 ${formatDate(sandhi.sandhiEndDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.MONTH_YEAR)}",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S19,
                    color = ChartDetailColors.TextMuted
                )
            }
        }
    }
}

/**
 * One level of the running dasha.
 *
 * The old row scaled itself down per level — the dehadasha line was set at
 * 7sp with its dates clamped to one line and its progress bar squeezed into
 * a 70dp end column. Every level now reads at the same size: label and planet
 * on one line, a full-width meter under it, dates and percentage beneath.
 */
@Composable
private fun DashaPeriodRow(
    label: String,
    planet: Planet,
    startDate: LocalDate,
    endDate: LocalDate,
    progress: Float,
    remainingText: String
) {
    val language = LocalLanguage.current
    val planetColor = ChartDetailColors.getPlanetColor(planet)
    val clampedProgress = progress.coerceIn(0f, 1f)

    val startDateFormatted = startDate.formatLocalized(DateFormat.FULL)
    val endDateFormatted = endDate.formatLocalized(DateFormat.FULL)
    val percentComplete = formatNumber((clampedProgress * 100).toInt(), language)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "$label: ${planet.getLocalizedName(language)}, $percentComplete percent complete"
            },
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            KitFieldLabel(
                text = label,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = planet.getLocalizedName(language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S21,
                color = planetColor
            )
        }

        KitMeter(fraction = clampedProgress, color = planetColor)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            Text(
                text = "$startDateFormatted \u2013 $endDateFormatted",
                modifier = Modifier.weight(1f),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = ChartDetailColors.TextMuted
            )
            Text(
                text = "$percentComplete%",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = planetColor
            )
        }

        if (remainingText.isNotEmpty()) {
            Text(
                text = remainingText,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = ChartDetailColors.AccentTeal
            )
        }
    }
}

private fun calculateProgress(startDate: LocalDate, endDate: LocalDate, asOfDate: LocalDate): Float {
    val today = asOfDate
    if (endDate.isBefore(startDate) || endDate == startDate) return 1f
    val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toFloat()
    val elapsedDays = ChronoUnit.DAYS.between(startDate, today).coerceIn(0L, totalDays.toLong()).toFloat()
    return (elapsedDays / totalDays).coerceIn(0f, 1f)
}

@Composable
private fun CurrentPeriodSummary(
    mahadasha: DashaCalculator.Mahadasha,
    antardasha: DashaCalculator.Antardasha?
) {
    val interpretation = remember(mahadasha, antardasha) {
        getDashaPeriodInterpretation(
            mahadasha.planet,
            antardasha?.planet
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitFieldLabel(
            text = stringResource(StringKeyMatch.DASHA_PERIOD_INSIGHTS),
            color = ChartDetailColors.AccentGold
        )
        KitBody(text = interpretation)
    }
}

/**
 * The whole 120-year cycle at a glance.
 *
 * Each entry used to hang off a decorative rail: a symbol disc, a 2dp line
 * pinned to 22dp, then a name fixed to 72dp, a weighted date range and a
 * duration chip carrying `softWrap = false`. At Nepali lengths the name
 * column clipped and the chip shoved the dates aside. The rail is gone and
 * each row is a dot, a name that can wrap, and a duration.
 */
@Composable
private fun DashaTimelineCard(
    timeline: DashaCalculator.DashaTimeline,
    asOfDate: LocalDate
) {
    val language = LocalLanguage.current

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.DASHA_TIMELINE),
            meta = stringResource(StringKeyMatch.DASHA_COMPLETE_CYCLE),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Timeline,
                    color = ChartDetailColors.AccentTeal,
                    size = 44.dp
                )
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            timeline.mahadashas.forEach { dasha ->
                val isPast = dasha.endDate.toLocalDate().isBefore(asOfDate)
                val isCurrent = dasha.isActiveOn(asOfDate.atStartOfDay())
                val planetColor = ChartDetailColors.getPlanetColor(dasha.planet)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(if (isCurrent) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> planetColor
                                    isPast -> planetColor.copy(alpha = 0.35f)
                                    else -> planetColor.copy(alpha = 0.6f)
                                }
                            )
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = dasha.planet.getLocalizedName(language),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            fontSize = NeoVedicFontSizes.S15,
                            lineHeight = NeoVedicFontSizes.S21,
                            color = when {
                                isCurrent -> planetColor
                                isPast -> ChartDetailColors.TextMuted
                                else -> ChartDetailColors.TextPrimary
                            }
                        )
                        Text(
                            text = "${formatDate(dasha.startDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.YEAR_ONLY)} \u2013 ${formatDate(dasha.endDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.YEAR_ONLY)}",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = NeoVedicFontSizes.S13,
                            lineHeight = NeoVedicFontSizes.S19,
                            color = ChartDetailColors.TextMuted
                        )
                    }

                    Text(
                        text = formatDurationYearsLocalized(dasha.durationYears, language),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = NeoVedicFontSizes.S13,
                        lineHeight = NeoVedicFontSizes.S21,
                        color = if (isCurrent) planetColor else ChartDetailColors.TextMuted
                    )
                }
            }
        }
    }
}

/**
 * One mahadasha, expandable into its antardashas.
 *
 * The header put the planet name, an ACTIVE chip under `softWrap = false` and
 * a chevron on one row, then clamped a duration-plus-two-full-dates string to
 * a single line under it. Title, meta and status are stacked now, and the
 * dates are free to take the two lines they need.
 */
@Composable
private fun MahadashaCard(
    mahadasha: DashaCalculator.Mahadasha,
    currentAntardasha: DashaCalculator.Antardasha?,
    isCurrentMahadasha: Boolean,
    isExpanded: Boolean,
    asOf: LocalDateTime,
    onToggleExpand: (Boolean) -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "expand_rotation"
    )

    val language = LocalLanguage.current
    val planetColor = ChartDetailColors.getPlanetColor(mahadasha.planet)

    KitCard(
        onClick = { onToggleExpand(!isExpanded) },
        background = if (isCurrentMahadasha) {
            planetColor.copy(alpha = 0.06f)
        } else {
            ChartDetailColors.CardBackground
        },
        border = if (isCurrentMahadasha) {
            planetColor.copy(alpha = 0.34f)
        } else {
            ChartDetailColors.BorderColor
        }
    ) {
        KitCardHeader(
            title = "${mahadasha.planet.getLocalizedName(language)} ${stringResource(StringKeyMatch.DASHA_LEVEL_MAHADASHA)}",
            meta = "${formatDurationYearsLocalized(mahadasha.durationYears, language)} \u00b7 ${formatDate(mahadasha.startDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.FULL)} \u2013 ${formatDate(mahadasha.endDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.FULL)}",
            badge = {
                PlanetOrb(color = planetColor, size = 44.dp)
            },
            status = if (isCurrentMahadasha) {
                {
                    val percentComplete = String.format(java.util.Locale.ENGLISH, "%.1f", mahadasha.getProgressPercent(asOf))
                    StatusLine(
                        label = stringResource(StringKey.DASHA_ACTIVE),
                        color = planetColor,
                        detail = "${stringResource(StringKeyMatch.DASHA_PERCENT_COMPLETE, percentComplete)} \u00b7 ${formatRemainingYearsLocalized(mahadasha.getRemainingYears(asOf), language)}"
                    )
                }
            } else {
                null
            },
            trailing = {
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) {
                        stringResource(StringKeyMatch.DASHA_COLLAPSE)
                    } else {
                        stringResource(StringKeyMatch.DASHA_EXPAND)
                    },
                    tint = ChartDetailColors.TextMuted,
                    modifier = Modifier
                        .size(26.dp)
                        .rotate(rotation)
                )
            }
        )

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
            ) {
                KitFieldLabel(
                    text = stringResource(StringKeyMatch.DASHA_LEVEL_ANTARDASHA),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(StringKeyMatch.DASHA_SUB_PERIODS, mahadasha.antardashas.size),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S18,
                    color = ChartDetailColors.TextMuted
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                mahadasha.antardashas.forEach { antardasha ->
                    AntardashaRow(
                        antardasha = antardasha,
                        isCurrent = antardasha == currentAntardasha,
                        asOf = asOf
                    )
                }
            }
        }
    }
}

/**
 * One antardasha.
 *
 * The name used to read "<mahadasha symbol>-<planet>", where the symbol was
 * a glyph no bundled font covers; the card it sits in already names the
 * mahadasha. Progress, remaining time, dates and duration were split between
 * a weighted column and an end-aligned one on the same row, so the dates
 * wrapped mid-range. They stack now.
 */
@Composable
private fun AntardashaRow(
    antardasha: DashaCalculator.Antardasha,
    isCurrent: Boolean,
    asOf: LocalDateTime,
    modifier: Modifier = Modifier
) {
    val planetColor = ChartDetailColors.getPlanetColor(antardasha.planet)
    val today = asOf.toLocalDate()
    val isPast = antardasha.endDate.toLocalDate().isBefore(today)
    val language = LocalLanguage.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        color = if (isCurrent) planetColor.copy(alpha = 0.10f) else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            if (isCurrent) planetColor.copy(alpha = 0.34f) else ChartDetailColors.BorderColor
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            PlanetOrb(
                color = if (isPast) planetColor.copy(alpha = 0.45f) else planetColor,
                modifier = Modifier.padding(top = 2.dp),
                size = 30.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
                ) {
                    Text(
                        text = antardasha.planet.getLocalizedName(language),
                        modifier = Modifier.weight(1f),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        fontSize = NeoVedicFontSizes.S15,
                        lineHeight = NeoVedicFontSizes.S21,
                        color = when {
                            isCurrent -> planetColor
                            isPast -> ChartDetailColors.TextMuted
                            else -> ChartDetailColors.TextPrimary
                        }
                    )
                    Text(
                        text = formatDurationYearsLocalized(antardasha.durationYears, language),
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        lineHeight = NeoVedicFontSizes.S21,
                        color = ChartDetailColors.TextMuted
                    )
                }

                Text(
                    text = "${formatDate(antardasha.startDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.MONTH_YEAR)} \u2013 ${formatDate(antardasha.endDate.toLocalDate(), LocalDateSystem.current, LocalLanguage.current, DateFormat.MONTH_YEAR)}",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S19,
                    color = ChartDetailColors.TextMuted
                )

                if (isCurrent) {
                    val remaining = formatRemainingDaysLocalized(ChronoUnit.DAYS.between(asOf, antardasha.endDate), language)
                    val percent = String.format(java.util.Locale.ENGLISH, "%.0f", antardasha.getProgressPercent(asOf))
                    Spacer(modifier = Modifier.height(2.dp))
                    StatusLine(
                        label = "$percent%",
                        color = planetColor,
                        detail = remaining.ifEmpty { null }
                    )
                }
            }
        }
    }
}

@Composable
private fun DashaInfoCard(
    isExpanded: Boolean,
    onToggleExpand: (Boolean) -> Unit,
    includeMicroLevels: Boolean
) {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "info_rotation"
    )

    KitCard(onClick = { onToggleExpand(!isExpanded) }) {
        KitCardHeader(
            title = stringResource(StringKeyMatch.DASHA_ABOUT_VIMSHOTTARI),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Info,
                    color = ChartDetailColors.AccentPurple,
                    size = 44.dp
                )
            },
            trailing = {
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) {
                        stringResource(StringKeyMatch.DASHA_COLLAPSE)
                    } else {
                        stringResource(StringKeyMatch.DASHA_EXPAND)
                    },
                    tint = ChartDetailColors.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }
        )

        KitExpandable(expanded = isExpanded) {
            KitBody(text = stringResource(StringKeyMatch.DASHA_VIMSHOTTARI_DESC))

            KitInnerDivider()

            KitFieldLabel(text = stringResource(StringKeyMatch.DASHA_PERIODS_SEQUENCE))

            // Two half-width columns of nine planets meant every name had
            // roughly 130dp; one column gives each its full line.
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                VIMSHOTTARI_SEQUENCE.forEach { period ->
                    DashaDurationRow(planet = period.planet, years = period.years)
                }
            }

            KitNote(
                text = stringResource(StringKeyMatch.DASHA_TOTAL_CYCLE),
                tone = ChartDetailColors.AccentGold
            )

            KitInnerDivider()

            DashaLevelsInfo(includeMicroLevels = includeMicroLevels)

            KitNote(
                text = stringResource(StringKeyMatch.DASHA_SANDHI_NOTE),
                icon = Icons.Outlined.Info
            )
        }
    }
}

@Composable
private fun DashaLevelsInfo(includeMicroLevels: Boolean) {
    val levels = buildList {
        add(stringResource(StringKeyMatch.DASHA_LEVEL_MAHADASHA) to stringResource(StringKeyMatch.DASHA_MAJOR_PERIOD_YEARS))
        add("${stringResource(StringKeyMatch.DASHA_LEVEL_ANTARDASHA)} (${stringResource(StringKey.DASHA_BHUKTI)})" to stringResource(StringKeyMatch.DASHA_SUB_PERIOD_MONTHS))
        add(stringResource(StringKeyMatch.DASHA_LEVEL_PRATYANTARDASHA) to stringResource(StringKeyMatch.DASHA_SUB_SUB_PERIOD_WEEKS))
        if (includeMicroLevels) {
            add(stringResource(StringKeyMatch.DASHA_LEVEL_SOOKSHMADASHA) to stringResource(StringKeyMatch.DASHA_SUBTLE_PERIOD_DAYS))
            add(stringResource(StringKeyMatch.DASHA_LEVEL_PRANADASHA) to stringResource(StringKeyMatch.DASHA_BREATH_PERIOD_HOURS))
            add(stringResource(StringKeyMatch.DASHA_LEVEL_DEHADASHA) to stringResource(StringKeyMatch.DASHA_BODY_PERIOD_MINUTES))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitFieldLabel(text = stringResource(StringKeyMatch.DASHA_HIERARCHY))
        levels.forEachIndexed { index, (name, description) ->
            KitDataRow(
                label = "${index + 1}. $name",
                value = description
            )
        }
    }
}

@Composable
private fun DashaDurationRow(planet: Planet, years: Int) {
    val language = LocalLanguage.current
    val planetColor = ChartDetailColors.getPlanetColor(planet)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(planetColor)
        )
        Text(
            text = planet.getLocalizedName(language),
            modifier = Modifier.weight(1f),
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = ChartDetailColors.TextPrimary
        )
        Text(
            text = "${formatNumber(years, language)} ${stringResource(StringKeyMatch.DASHA_YEARS_ABBR)}",
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = ChartDetailColors.TextMuted
        )
    }
}

private fun getDashaPeriodInterpretation(
    mahadashaPlanet: Planet,
    antardashaPlanet: Planet?
): String {
    val mahaInterpretation = getMahadashaInterpretation(mahadashaPlanet)
    return if (antardashaPlanet != null && antardashaPlanet != mahadashaPlanet) {
        val antarInterpretation = getAntardashaInterpretation(antardashaPlanet)
        "$mahaInterpretation\n\n$antarInterpretation"
    } else {
        mahaInterpretation
    }
}

private fun getMahadashaInterpretation(planet: Planet): String = when (planet) {
    Planet.SUN -> "A period of heightened self-expression, authority, and recognition. Focus turns to career advancement, leadership roles, government dealings, and matters related to father. Soul purpose becomes clearer. Health of heart and vitality gains prominence. Good for developing confidence and establishing one's identity in the world."

    Planet.MOON -> "An emotionally rich and intuitive period emphasizing mental peace, nurturing, and receptivity. Focus on mother, home life, public image, travel across water, and emotional well-being. Creativity and imagination flourish. Memory and connection to the past strengthen. Relationships with women and the public become significant."

    Planet.MARS -> "A period of heightened energy, courage, initiative, and competitive drive. Focus on property matters, real estate, siblings, technical and engineering pursuits, sports, and surgery. Decisive action is favored. Physical vitality increases. Good for tackling challenges requiring strength and determination."

    Planet.MERCURY -> "A period of enhanced learning, communication, analytical thinking, and commerce. Focus on education, writing, publishing, accounting, trade, and intellectual pursuits. Social connections expand through skillful communication. Good for developing skills, starting businesses, and mastering information."

    Planet.JUPITER -> "A period of wisdom, expansion, prosperity, and divine grace (Guru's blessings). Focus on spirituality, higher learning, teaching, children, law, and philosophical pursuits. Fortune favors righteous endeavors. Faith and optimism increase. Excellent for marriage, progeny, and spiritual advancement."

    Planet.VENUS -> "A period of luxury, beauty, relationships, artistic expression, and material comforts. Focus on marriage, partnerships, arts, music, dance, vehicles, jewelry, and sensory pleasures. Creativity and romance blossom. Refinement in all areas of life. Good for enhancing beauty, wealth, and experiencing life's pleasures."

    Planet.SATURN -> "A period of discipline, karmic lessons, perseverance, and structural growth. Focus on service, responsibility, hard work, long-term projects, and lessons through patience. Delays and obstacles ultimately lead to lasting success and maturity. Time to build solid foundations and pay karmic debts."

    Planet.RAHU -> "A period of intense worldly ambition, unconventional paths, and material desires. Focus on foreign connections, technology, innovation, and breaking traditional boundaries. Sudden opportunities and unexpected changes arise. Material gains through unusual or non-traditional means. Beware of illusions."

    Planet.KETU -> "A period of spirituality, detachment, and profound inner transformation. Focus on liberation (moksha), occult research, healing practices, and resolving past-life karma. Deep introspection yields spiritual insights. Material attachments may dissolve. Excellent for meditation, research, and spiritual practices."

    else -> "A period of transformation and karmic unfolding according to planetary influences."
}

private fun getAntardashaInterpretation(planet: Planet): String = when (planet) {
    Planet.SUN -> "Current sub-period (Bhukti) activates themes of authority, self-confidence, recognition, and dealings with father figures or government. Leadership opportunities may arise."

    Planet.MOON -> "Current sub-period emphasizes emotional matters, mental peace, mother, public image, domestic affairs, and connection with women. Intuition heightens."

    Planet.MARS -> "Current sub-period brings increased energy, drive for action, courage, and matters involving property, siblings, competition, or technical endeavors."

    Planet.MERCURY -> "Current sub-period emphasizes communication, learning, business transactions, intellectual activities, and connections with younger people or merchants."

    Planet.JUPITER -> "Current sub-period brings wisdom, expansion, good fortune, and focus on spirituality, teachers, children, higher education, or legal matters."

    Planet.VENUS -> "Current sub-period emphasizes relationships, romance, creativity, luxury, artistic pursuits, material comforts, and partnership matters."

    Planet.SATURN -> "Current sub-period brings discipline, responsibility, hard work, delays, and lessons requiring patience. Focus on service and long-term efforts."

    Planet.RAHU -> "Current sub-period emphasizes worldly ambitions, unconventional approaches, foreign matters, technology, and sudden changes or opportunities."

    Planet.KETU -> "Current sub-period brings spiritual insights, detachment, introspection, research, and resolution of past karmic patterns. Material concerns recede."

    else -> "Current sub-period brings mixed planetary influences requiring careful navigation."
}

// ============================================
// LOCALIZATION HELPER FUNCTIONS
// ============================================

/**
 * Format a number according to the current language
 */
private fun formatNumber(number: Int, language: Language): String {
    return when (language) {
        Language.ENGLISH -> number.toString()
        Language.NEPALI -> BikramSambatConverter.toNepaliNumerals(number)
    }
}

/**
 * Get localized short description for the dasha timeline
 */
private fun getLocalizedShortDescription(
    mahadasha: DashaCalculator.Mahadasha?,
    antardasha: DashaCalculator.Antardasha?,
    language: Language
): String {
    return if (mahadasha != null && antardasha != null) {
        "${mahadasha.planet.getLocalizedName(language)}-${antardasha.planet.getLocalizedName(language)}"
    } else if (mahadasha != null) {
        mahadasha.planet.getLocalizedName(language)
    } else {
        ""
    }
}

/**
 * Get localized dasha level name
 */
private fun getDashaLevelName(level: DashaCalculator.DashaLevel, language: Language): String {
    return when (level) {
        DashaCalculator.DashaLevel.MAHADASHA -> when (language) {
            Language.ENGLISH -> "Mahadasha"
            Language.NEPALI -> "à¤®à¤¹à¤¾à¤¦à¤¶à¤¾"
        }
        DashaCalculator.DashaLevel.ANTARDASHA -> when (language) {
            Language.ENGLISH -> "Antardasha"
            Language.NEPALI -> "à¤…à¤¨à¥à¤¤à¤°à¥à¤¦à¤¶à¤¾"
        }
        DashaCalculator.DashaLevel.PRATYANTARDASHA -> when (language) {
            Language.ENGLISH -> "Pratyantardasha"
            Language.NEPALI -> "à¤ªà¥à¤°à¤¤à¥à¤¯à¤¨à¥à¤¤à¤°à¥à¤¦à¤¶à¤¾"
        }
        DashaCalculator.DashaLevel.SOOKSHMADASHA -> when (language) {
            Language.ENGLISH -> "Sookshmadasha"
            Language.NEPALI -> "à¤¸à¥‚à¤•à¥à¤·à¥à¤®à¤¦à¤¶à¤¾"
        }
        DashaCalculator.DashaLevel.PRANADASHA -> when (language) {
            Language.ENGLISH -> "Pranadasha"
            Language.NEPALI -> "à¤ªà¥à¤°à¤¾à¤£à¤¦à¤¶à¤¾"
        }
        DashaCalculator.DashaLevel.DEHADASHA -> when (language) {
            Language.ENGLISH -> "Dehadasha"
            Language.NEPALI -> "à¤¦à¥‡à¤¹à¤¦à¤¶à¤¾"
        }
    }
}

/**
 * Format localized remaining years string
 */
private fun formatRemainingYearsLocalized(years: Double, language: Language): String {
    if (years <= 0) return ""
    val wholeYears = years.toInt()
    val remainingMonths = ((years - wholeYears) * 12).toInt()

    return when (language) {
        Language.ENGLISH -> when {
            wholeYears > 0 && remainingMonths > 0 -> "${wholeYears}y ${remainingMonths}m remaining"
            wholeYears > 0 -> "${wholeYears}y remaining"
            remainingMonths > 0 -> "${remainingMonths}m remaining"
            else -> ""
        }
        Language.NEPALI -> when {
            wholeYears > 0 && remainingMonths > 0 -> "${BikramSambatConverter.toNepaliNumerals(wholeYears)} à¤µà¤°à¥à¤· ${BikramSambatConverter.toNepaliNumerals(remainingMonths)} à¤®à¤¹à¤¿à¤¨à¤¾ à¤¬à¤¾à¤à¤•à¥€"
            wholeYears > 0 -> "${BikramSambatConverter.toNepaliNumerals(wholeYears)} à¤µà¤°à¥à¤· à¤¬à¤¾à¤à¤•à¥€"
            remainingMonths > 0 -> "${BikramSambatConverter.toNepaliNumerals(remainingMonths)} à¤®à¤¹à¤¿à¤¨à¤¾ à¤¬à¤¾à¤à¤•à¥€"
            else -> ""
        }
    }
}

/**
 * Format localized remaining days string
 */
private fun formatRemainingDaysLocalized(days: Long, language: Language): String {
    if (days <= 0) return ""
    val months = days / 30
    val remainingDays = days % 30

    return when (language) {
        Language.ENGLISH -> when {
            months > 0 && remainingDays > 0 -> "${months}m ${remainingDays}d remaining"
            months > 0 -> "${months}m remaining"
            else -> "${remainingDays}d remaining"
        }
        Language.NEPALI -> when {
            months > 0 && remainingDays > 0 -> "${BikramSambatConverter.toNepaliNumerals(months.toInt())} à¤®à¤¹à¤¿à¤¨à¤¾ ${BikramSambatConverter.toNepaliNumerals(remainingDays.toInt())} à¤¦à¤¿à¤¨ à¤¬à¤¾à¤à¤•à¥€"
            months > 0 -> "${BikramSambatConverter.toNepaliNumerals(months.toInt())} à¤®à¤¹à¤¿à¤¨à¤¾ à¤¬à¤¾à¤à¤•à¥€"
            else -> "${BikramSambatConverter.toNepaliNumerals(remainingDays.toInt())} à¤¦à¤¿à¤¨ à¤¬à¤¾à¤à¤•à¥€"
        }
    }
}

/**
 * Format localized time remaining (for pratyantardasha level)
 */
private fun formatRemainingTimeLocalized(today: LocalDate, endDate: LocalDate, language: Language): String {
    if (!endDate.isAfter(today)) return ""
    val totalDays = ChronoUnit.DAYS.between(today, endDate)
    val years = totalDays / 365
    val remainingDaysAfterYears = totalDays % 365
    val months = remainingDaysAfterYears / 30
    val days = remainingDaysAfterYears % 30

    return when (language) {
        Language.ENGLISH -> when {
            years > 0 -> "${years}y ${months}m remaining"
            months > 0 -> "${months}m ${days}d remaining"
            else -> "${days}d remaining"
        }
        Language.NEPALI -> when {
            years > 0 -> "${BikramSambatConverter.toNepaliNumerals(years.toInt())} à¤µà¤°à¥à¤· ${BikramSambatConverter.toNepaliNumerals(months.toInt())} à¤®à¤¹à¤¿à¤¨à¤¾ à¤¬à¤¾à¤à¤•à¥€"
            months > 0 -> "${BikramSambatConverter.toNepaliNumerals(months.toInt())} à¤®à¤¹à¤¿à¤¨à¤¾ ${BikramSambatConverter.toNepaliNumerals(days.toInt())} à¤¦à¤¿à¤¨ à¤¬à¤¾à¤à¤•à¥€"
            else -> "${BikramSambatConverter.toNepaliNumerals(days.toInt())} à¤¦à¤¿à¤¨ à¤¬à¤¾à¤à¤•à¥€"
        }
    }
}

/**
 * Format duration in years and months (localized)
 */
private fun formatDurationYearsLocalized(years: Double, language: Language): String {
    val wholeYears = years.toInt()
    val months = ((years - wholeYears) * 12).toInt()

    return when (language) {
        Language.ENGLISH -> when {
            months > 0 -> "${wholeYears}y ${months}m"
            else -> "$wholeYears yrs"
        }
        Language.NEPALI -> when {
            months > 0 -> "${BikramSambatConverter.toNepaliNumerals(wholeYears)} à¤µà¤°à¥à¤· ${BikramSambatConverter.toNepaliNumerals(months)} à¤®à¤¹à¤¿à¤¨à¤¾"
            else -> "${BikramSambatConverter.toNepaliNumerals(wholeYears)} à¤µà¤°à¥à¤·"
        }
    }
}

/**
 * Format pranadasha duration
 */
private fun formatPranadashaDurationLocalized(durationMinutes: Long, language: Language): String {
    if (durationMinutes <= 0) return ""
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60

    return when (language) {
        Language.ENGLISH -> when {
            hours >= 24 -> {
                val days = hours / 24
                val remainingHours = hours % 24
                if (remainingHours > 0) "${days}d ${remainingHours}h" else "${days}d"
            }
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
        Language.NEPALI -> when {
            hours >= 24 -> {
                val days = hours / 24
                val remainingHours = hours % 24
                if (remainingHours > 0) "${BikramSambatConverter.toNepaliNumerals(days.toInt())} à¤¦à¤¿à¤¨ ${BikramSambatConverter.toNepaliNumerals(remainingHours.toInt())} à¤˜à¤£à¥à¤Ÿà¤¾"
                else "${BikramSambatConverter.toNepaliNumerals(days.toInt())} à¤¦à¤¿à¤¨"
            }
            hours > 0 && mins > 0 -> "${BikramSambatConverter.toNepaliNumerals(hours.toInt())} à¤˜à¤£à¥à¤Ÿà¤¾ ${BikramSambatConverter.toNepaliNumerals(mins.toInt())} à¤®à¤¿à¤¨à¥‡à¤Ÿ"
            hours > 0 -> "${BikramSambatConverter.toNepaliNumerals(hours.toInt())} à¤˜à¤£à¥à¤Ÿà¤¾"
            else -> "${BikramSambatConverter.toNepaliNumerals(mins.toInt())} à¤®à¤¿à¤¨à¥‡à¤Ÿ"
        }
    }
}

/**
 * Format dehadasha duration
 */
private fun formatDehadashaDurationLocalized(durationMinutes: Long, language: Language): String {
    if (durationMinutes <= 0) return ""
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60

    return when (language) {
        Language.ENGLISH -> when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
        Language.NEPALI -> when {
            hours > 0 && mins > 0 -> "${BikramSambatConverter.toNepaliNumerals(hours.toInt())} à¤˜à¤£à¥à¤Ÿà¤¾ ${BikramSambatConverter.toNepaliNumerals(mins.toInt())} à¤®à¤¿à¤¨à¥‡à¤Ÿ"
            hours > 0 -> "${BikramSambatConverter.toNepaliNumerals(hours.toInt())} à¤˜à¤£à¥à¤Ÿà¤¾"
            else -> "${BikramSambatConverter.toNepaliNumerals(mins.toInt())} à¤®à¤¿à¤¨à¥‡à¤Ÿ"
        }
    }
}





