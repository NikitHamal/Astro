package com.jyotish.sakha.ui.screen.main

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.HoroscopeCalculator
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.displayCaps
import com.jyotish.sakha.ui.viewmodel.InsightsUiState
import com.jyotish.sakha.ui.viewmodel.InsightsViewModel
import com.jyotish.sakha.ui.viewmodel.InsightsData
import com.jyotish.sakha.ui.viewmodel.InsightError
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.ui.components.common.JyotishCardSkeleton
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.components.common.JyotishOutlinedButton
import com.jyotish.sakha.ui.components.common.JyotishStatusPill
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.rememberPressShape
import com.jyotish.sakha.ui.components.common.rememberSelectionShape
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.caps

enum class HoroscopePeriod(val titleKey: StringKey) {
    TODAY(StringKey.PERIOD_TODAY),
    TOMORROW(StringKey.PERIOD_TOMORROW),
    WEEKLY(StringKey.PERIOD_WEEKLY);

    fun getLocalizedTitle(language: Language): String = StringResources.get(titleKey, language)
}

private object InsightsFormatters {
    private fun localeForLanguage(language: Language): Locale =
        if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH

    fun getDayMonth(language: Language): DateTimeFormatter {
        return DateTimeFormatter.ofPattern("EEEE, MMMM d", localeForLanguage(language))
    }

    fun getMonthYear(language: Language): DateTimeFormatter {
        return DateTimeFormatter.ofPattern("MMM yyyy", localeForLanguage(language))
    }

    fun getMonthDay(language: Language): DateTimeFormatter {
        return DateTimeFormatter.ofPattern("MMM d", localeForLanguage(language))
    }

    fun getWeekdayShort(language: Language): DateTimeFormatter {
        return DateTimeFormatter.ofPattern("EEE", localeForLanguage(language))
    }
}

@Stable
private data class ChartIdentity(
    val name: String,
    val dateTimeHash: Int,
    val latitudeInt: Int,
    val longitudeInt: Int,
    val timezone: String
) {
    companion object {
        fun from(chart: VedicChart?): ChartIdentity? {
            if (chart == null) return null
            val birthData = chart.birthData
            return ChartIdentity(
                name = birthData.name,
                dateTimeHash = birthData.dateTime.hashCode(),
                latitudeInt = (birthData.latitude * 1000).toInt(),
                longitudeInt = (birthData.longitude * 1000).toInt(),
                timezone = birthData.timezone
            )
        }
    }
}

// ============================================================================
// INSIGHTS CHROME
//
// Sixteen cards on this screen, and before this revamp sixteen copies of the
// same Surface: card colour, hairline, radius, two zeroed elevations and the
// page inset, written out by hand each time. They are one object now. The
// clickable ones deform under the finger, which they never did — the screen
// had the app's press morph nowhere, so a card that expanded gave no signal
// that it was a control until it had already moved.
//
// The radii are the other repair. A sweep had put the *card* radius on
// everything it could find, which on a 20dp dot is a circle, on an 8dp meter
// is a pill, and on a chip is a card pretending to be a chip — the shapes were
// artefacts of a find-and-replace rather than decisions. Here cards take the
// card radius, badges take the squircle scaled to their size, meters and chips
// take a pill, and dots take a circle.
// ============================================================================

/** The page inset every top-level card on this screen carries. */
private val InsightsCardInset = PaddingValues(
    horizontal = JyotishTokens.ScreenPadding,
    vertical = JyotishTokens.SpaceXS
)

/**
 * The one card on the insights screen.
 *
 * [inset] is false for the cards that sit inside a section column, which has
 * already paid the page margin; passing it twice was how the old screen ended
 * up with two different left edges in the same viewport.
 */
@Composable
private fun InsightsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    background: Color = AppTheme.CardBackground,
    borderColor: Color = AppTheme.BorderColor,
    inset: Boolean = true,
    content: @Composable () -> Unit
) {
    val border = BorderStroke(JyotishTokens.HairlineWidth, borderColor)
    val layout = Modifier
        .then(if (inset) Modifier.padding(InsightsCardInset) else Modifier)
        .then(modifier)
        .fillMaxWidth()

    if (onClick == null) {
        Surface(
            modifier = layout,
            color = background,
            shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
            border = border,
            tonalElevation = JyotishTokens.SurfaceElevation,
            shadowElevation = JyotishTokens.SurfaceElevation,
            content = content
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = JyotishTokens.CardCornerRadius,
        pressed = JyotishTokens.NestedCornerRadius
    )
    Surface(
        onClick = onClick,
        modifier = layout,
        color = background,
        shape = shape,
        border = border,
        tonalElevation = JyotishTokens.SurfaceElevation,
        shadowElevation = JyotishTokens.SurfaceElevation,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * The caps heading inside a card.
 *
 * Every one of these used to name its own family, size, weight and tracking,
 * and they had drifted: the same role appeared at 11sp, 13sp, 1.5 and 2.0
 * tracking on cards stacked directly on top of each other.
 */
@Composable
private fun CardLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextPrimary
) {
    Text(
        text = displayCaps(text),
        modifier = modifier,
        style = JyotishTypeScale.MonoStandfirst.caps(),
        color = color,
        maxLines = 1,
        softWrap = false
    )
}

/**
 * A tonal aside inside a card: an advice line, a lucky element, a transit note.
 *
 * Tonal, never outlined. A note already sits inside a bordered card, and the
 * second border inside the first is what made this screen read as a grid of
 * boxes rather than a column of cards.
 */
@Composable
private fun InsightsChip(
    modifier: Modifier = Modifier,
    tone: Color = AppTheme.ChipBackground,
    shape: Shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = tone,
        shape = shape,
        content = content
    )
}

@Composable
fun InsightsTab(
    chart: VedicChart?,
    onCreateChart: () -> Unit = {},
    viewModel: InsightsViewModel = hiltViewModel()
) {
    val todayDate = remember(chart) { LocalDate.now(resolveZoneId(chart?.birthData?.timezone)) }
    val chartIdentity = remember(chart) { ChartIdentity.from(chart) }

    LaunchedEffect(chartIdentity) {
        viewModel.loadInsights(chart)
    }

    val insightsState by viewModel.uiState.collectAsState()

    val onRetry = remember(chart) {
        { viewModel.loadInsights(chart) }
    }

    when (val state = insightsState) {
        is InsightsUiState.Loading -> InsightsLoadingSkeleton()
        is InsightsUiState.Error -> InsightsErrorState(
            messageKey = state.messageKey,
            onRetry = onRetry
        )
        is InsightsUiState.Success -> {
            var selectedPeriod by remember { mutableStateOf(HoroscopePeriod.TODAY) }
            InsightsContent(
                data = state.data,
                todayDate = todayDate,
                selectedPeriod = selectedPeriod,
                onPeriodSelected = { selectedPeriod = it },
                onRetryFailed = onRetry
            )
        }
        is InsightsUiState.Idle -> EmptyInsightsState(onCreateChart = onCreateChart)
    }
}

@Composable
private fun InsightsContent(
    data: InsightsData,
    todayDate: LocalDate,
    selectedPeriod: HoroscopePeriod,
    onPeriodSelected: (HoroscopePeriod) -> Unit,
    onRetryFailed: () -> Unit
) {
    val listState = rememberLazyListState()
    val language = LocalLanguage.current

    val hasAnyContent by remember(data) {
        derivedStateOf {
            data.dashaTimeline != null ||
                    data.todayHoroscope != null ||
                    data.tomorrowHoroscope != null ||
                    data.weeklyHoroscope != null
        }
    }

    val hasHoroscopeContent by remember(data) {
        derivedStateOf {
            data.todayHoroscope != null ||
                    data.tomorrowHoroscope != null ||
                    data.weeklyHoroscope != null
        }
    }

    if (!hasAnyContent && data.errors.isNotEmpty()) {
        InsightsErrorState(
            messageKey = data.errors.firstOrNull()?.messageKey ?: StringKey.ERROR_EPHEMERIS_DATA,
            onRetry = onRetryFailed
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground),
        contentPadding = PaddingValues(
            top = JyotishTokens.SpaceXS,
            bottom = JyotishTokens.ScreenBottomInset
        )
    ) {
        if (data.errors.isNotEmpty()) {
            item(key = "partial_error_banner") {
                PartialErrorBanner(
                    errors = data.errors,
                    onRetry = onRetryFailed
                )
            }
        }

        data.dashaTimeline?.let { timeline ->
            item(key = "dasha_current") {
                CurrentDashaCard(timeline, todayDate)
            }

            item(key = "dasha_timeline") {
                DashaTimelinePreview(timeline, todayDate)
            }
        }

        if (data.planetaryInfluences.isNotEmpty()) {
            item(key = "transits") {
                PlanetaryTransitsSection(data.planetaryInfluences)
            }
        }

        if (hasHoroscopeContent) {
            item(key = "section_gap") {
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))
            }

            item(key = "period_selector") {
                PeriodSelector(
                    selectedPeriod = selectedPeriod,
                    onPeriodSelected = onPeriodSelected,
                    todayAvailable = data.todayHoroscope != null,
                    tomorrowAvailable = data.tomorrowHoroscope != null,
                    weeklyAvailable = data.weeklyHoroscope != null
                )
            }

            when (selectedPeriod) {
                HoroscopePeriod.TODAY -> {
                    data.todayHoroscope?.let { horoscope ->
                        item(key = "today_header") {
                            DailyHoroscopeHeader(horoscope, isTomorrow = false)
                        }
                        item(key = "today_energy") {
                            EnergyCard(horoscope.overallEnergy)
                        }
                        item(key = "today_areas") {
                            LifeAreasSection(horoscope.lifeAreas)
                        }
                        item(key = "today_lucky") {
                            LuckyElementsCard(horoscope.luckyElements)
                        }
                        item(key = "today_recs") {
                            RecommendationsCard(horoscope.recommendations, horoscope.cautions)
                        }
                        item(key = "today_affirmation") {
                            AffirmationCard(horoscope.affirmationKey)
                        }
                    } ?: item(key = "today_unavailable") {
                        HoroscopeUnavailableCard(periodKey = StringKey.PERIOD_TODAY, onRetry = onRetryFailed)
                    }
                }
                HoroscopePeriod.TOMORROW -> {
                    data.tomorrowHoroscope?.let { horoscope ->
                        item(key = "tomorrow_header") {
                            DailyHoroscopeHeader(horoscope, isTomorrow = true)
                        }
                        item(key = "tomorrow_energy") {
                            EnergyCard(horoscope.overallEnergy)
                        }
                        item(key = "tomorrow_areas") {
                            LifeAreasSection(horoscope.lifeAreas)
                        }
                        item(key = "tomorrow_lucky") {
                            LuckyElementsCard(horoscope.luckyElements)
                        }
                    } ?: item(key = "tomorrow_unavailable") {
                        HoroscopeUnavailableCard(periodKey = StringKey.PERIOD_TOMORROW, onRetry = onRetryFailed)
                    }
                }
                HoroscopePeriod.WEEKLY -> {
                    data.weeklyHoroscope?.let { weekly ->
                        item(key = "weekly_overview") {
                            WeeklyOverviewHeader(weekly)
                        }
                        item(key = "weekly_chart") {
                            WeeklyEnergyChart(weekly.dailyHighlights)
                        }
                        item(key = "weekly_dates") {
                            KeyDatesSection(weekly.keyDates)
                        }
                        item(key = "weekly_predictions") {
                            WeeklyPredictionsSection(weekly.weeklyPredictions)
                        }
                        item(key = "weekly_advice") {
                            WeeklyAdviceCard(weekly.weeklyAdvice)
                        }
                    } ?: item(key = "weekly_unavailable") {
                        HoroscopeUnavailableCard(periodKey = StringKey.PERIOD_WEEKLY, onRetry = onRetryFailed)
                    }
                }
            }
        }
    }
}

@Composable
private fun PartialErrorBanner(
    errors: List<InsightError>,
    onRetry: () -> Unit
) {
    val language = LocalLanguage.current
    val errorCount = remember(errors) { errors.size }
    val localizedCount = remember(errorCount, language) {
        if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(errorCount.toString())
        else errorCount.toString()
    }

    InsightsCard(
        background = AppTheme.WarningColor.copy(alpha = 0.10f),
        borderColor = AppTheme.WarningColor.copy(alpha = 0.30f)
    ) {
        Row(
            modifier = Modifier.padding(JyotishTokens.SpaceLG),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                tint = AppTheme.WarningColor,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(StringKey.ERROR_PARTIAL),
                    style = JyotishTypeScale.StatusLabel,
                    color = AppTheme.WarningColor
                )
                Text(
                    text = stringResource(StringKey.ERROR_CALCULATIONS_FAILED, localizedCount),
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted
                )
            }

            TextButton(onClick = onRetry) {
                Text(
                    text = displayCaps(stringResource(StringKey.BTN_RETRY)),
                    style = JyotishTypeScale.ChipLabel.caps(),
                    color = AppTheme.WarningColor
                )
            }
        }
    }
}

@Composable
private fun HoroscopeUnavailableCard(
    periodKey: StringKey,
    onRetry: () -> Unit
) {
    val language = LocalLanguage.current
    val displayPeriod = remember(periodKey, language) { StringResources.get(periodKey, language) }

    InsightsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(JyotishTokens.SpaceXXL),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KitIconBadge(
                icon = Icons.Outlined.CloudOff,
                color = AppTheme.TextMuted,
                size = 56.dp
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            Text(
                text = stringResource(StringKey.ERROR_HOROSCOPE_UNAVAILABLE, displayPeriod),
                style = JyotishTypeScale.CardTitle,
                color = AppTheme.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))

            Text(
                text = stringResource(StringKey.ERROR_EPHEMERIS_DATA),
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXL))

            JyotishOutlinedButton(
                text = stringResource(StringKey.BTN_TRY_AGAIN),
                onClick = onRetry,
                icon = Icons.Default.Refresh
            )
        }
    }
}

@Composable
private fun InsightsErrorState(
    messageKey: StringKey,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        JyotishEmptyState(
            title = stringResource(StringKey.ERROR_UNABLE_TO_LOAD),
            subtitle = stringResource(messageKey),
            icon = Icons.Outlined.ErrorOutline,
            action = {
                JyotishOutlinedButton(
                    text = stringResource(StringKey.BTN_TRY_AGAIN),
                    onClick = onRetry,
                    icon = Icons.Default.Refresh
                )
            }
        )
    }
}

/**
 * Loading placeholder.
 *
 * Was six gradient rectangles animated by a local infinite transition, sized
 * 180 / 140 / 100 / 48 / 200 / 120 to mimic cards that no longer had those
 * heights. The kit's skeleton is card-shaped, shimmers on the shared sweep,
 * and cannot fall out of step with what actually arrives.
 */
@Composable
private fun InsightsLoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceSM
            ),
        verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
    ) {
        JyotishCardSkeleton(lines = 4)
        JyotishCardSkeleton(lines = 3)
        JyotishCardSkeleton(lines = 2)
    }
}

/**
 * Today / Tomorrow / Weekly.
 *
 * Three separate outlined boxes became one tonal track with the selection
 * riding inside it. Three boxes are three decisions; a track with a thumb is
 * one control, and it says what the old version never did — that these are
 * mutually exclusive views of the same thing. The selected face is paper on a
 * tonal groove, which is how Material 3 Expressive draws a segmented button,
 * and it morphs to the pill as it takes the selection.
 */
@Composable
private fun PeriodSelector(
    selectedPeriod: HoroscopePeriod,
    onPeriodSelected: (HoroscopePeriod) -> Unit,
    todayAvailable: Boolean,
    tomorrowAvailable: Boolean,
    weeklyAvailable: Boolean
) {
    val availability = remember(todayAvailable, tomorrowAvailable, weeklyAvailable) {
        mapOf(
            HoroscopePeriod.TODAY to todayAvailable,
            HoroscopePeriod.TOMORROW to tomorrowAvailable,
            HoroscopePeriod.WEEKLY to weeklyAvailable
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = JyotishTokens.ScreenPadding,
                vertical = JyotishTokens.SpaceXS
            )
            .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
            .background(AppTheme.ChipBackground)
            .padding(JyotishTokens.SpaceXXS),
        horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS)
    ) {
        HoroscopePeriod.entries.forEach { period ->
            PeriodSelectorItem(
                period = period,
                isSelected = period == selectedPeriod,
                isAvailable = availability[period] ?: true,
                onSelect = { onPeriodSelected(period) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PeriodSelectorItem(
    period: HoroscopePeriod,
    isSelected: Boolean,
    isAvailable: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalLanguage.current

    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) AppTheme.CardBackground else Color.Transparent,
        animationSpec = JyotishMotion.colorSpec,
        label = "period_bg_${period.name}"
    )

    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> AppTheme.TextPrimary
            !isAvailable -> AppTheme.TextMuted.copy(alpha = 0.5f)
            else -> AppTheme.TextSecondary
        },
        animationSpec = JyotishMotion.colorSpec,
        label = "period_text_${period.name}"
    )

    // The unselected radius is the smaller one, so taking the selection is a
    // shape change as well as a colour change. On a track this narrow the
    // colour alone is easy to miss.
    val shape = rememberSelectionShape(isSelected)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onSelect() }
            .padding(vertical = JyotishTokens.SpaceSM - 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = displayCaps(period.getLocalizedTitle(language)),
                style = JyotishTypeScale.ChipLabel.caps(),
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
            if (!isAvailable) {
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXXS))
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = stringResource(StringKeyMatch.MISC_UNAVAILABLE),
                    tint = textColor,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyHoroscopeHeader(
    horoscope: HoroscopeCalculator.DailyHoroscope,
    isTomorrow: Boolean
) {
    val language = LocalLanguage.current
    val formattedDate = remember(horoscope.date, language) {
        horoscope.date.format(InsightsFormatters.getDayMonth(language))
    }
    val themeDescription = stringResource(horoscope.themeDescriptionKey)

    InsightsCard {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dateText = remember(formattedDate, language) {
                    if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(formattedDate)
                    else formattedDate
                }
                Text(
                    text = displayCaps(dateText),
                    style = JyotishTypeScale.Eyebrow.caps(),
                    color = AppTheme.TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
                if (isTomorrow) {
                    JyotishStatusPill(
                        text = stringResource(StringKey.BTN_PREVIEW),
                        textColor = AppTheme.AccentPrimary,
                        containerColor = AppTheme.AccentPrimary.copy(alpha = 0.10f)
                    )
                }
            }

            Spacer(Modifier.height(JyotishTokens.SpaceSM))

            // Theme title in Cinzel Decorative
            Text(
                text = stringResource(horoscope.themeKey),
                style = JyotishTypeScale.SectionTitle,
                color = AppTheme.TextPrimary
            )

            Spacer(Modifier.height(JyotishTokens.SpaceLG))

            // This paragraph used to be split into a 40sp gold first character
            // and a smaller remainder. Two things were wrong with it. In
            // Devanagari `first()` takes a single UTF-16 unit, which on a
            // conjunct or a vowel sign orphans the mark from its consonant and
            // renders as a dotted circle at 40sp — the loudest glyph on the
            // screen, and a broken one. And a drop cap needs the following
            // lines to wrap around it, which Compose text does not do, so the
            // effect read as one oversized letter rather than as a drop cap.
            // The serif voice carries the same editorial register honestly.
            if (themeDescription.isNotEmpty()) {
                Text(
                    text = themeDescription,
                    style = JyotishTypeScale.SerifBody,
                    color = AppTheme.TextSecondary
                )
            }

            Spacer(Modifier.height(JyotishTokens.SpaceLG))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
            ) {
                InfoChip(
                    icon = Icons.Outlined.NightlightRound,
                    label = stringResource(StringKey.TRANSITS_MOON_IN, horoscope.moonSign.getLocalizedName(language)),
                    modifier = Modifier.weight(1f)
                )
                InfoChip(
                    icon = Icons.Outlined.Schedule,
                    label = horoscope.activeDasha,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun InfoChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    InsightsChip(
        modifier = modifier,
        shape = RoundedCornerShape(JyotishTokens.PillCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = JyotishTokens.SpaceSM,
                vertical = JyotishTokens.SpaceXS
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AppTheme.AccentPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceXXS + 2.dp))
            Text(
                text = label,
                style = JyotishTypeScale.ChipLabel,
                color = AppTheme.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EnergyCard(overallEnergy: Int) {
    val language = LocalLanguage.current
    val animatedEnergy by animateIntAsState(
        targetValue = overallEnergy,
        animationSpec = JyotishMotion.data(),
        label = "energy_anim"
    )

    val energyColor = getEnergyColor(overallEnergy)
    val energyDescription = remember(overallEnergy, language) { getEnergyDescription(overallEnergy, language) }

    val localizedScore = stringResource(StringKeyUIExtra.ENERGY_SCORE_FMT, overallEnergy)

    InsightsCard {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            CardLabel(text = stringResource(StringKey.INSIGHTS_OVERALL_ENERGY))

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceXXS),
                    modifier = Modifier.weight(1f)
                ) {
                    repeat(10) { index ->
                        EnergyDot(
                            index = index,
                            isActive = index < animatedEnergy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

                Text(
                    text = localizedScore,
                    style = JyotishTypeScale.DataValueEmphasized,
                    color = energyColor
                )
            }

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))

            Text(
                text = energyDescription,
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted
            )
        }
    }
}

/**
 * One tenth of the energy gauge.
 *
 * These were 20dp squares carrying the card radius, which at that size is a
 * circle — ten circles in a row read as decoration, not as a scale. As pills
 * filling the row they read as a segmented gauge, which is what the number
 * beside them actually is.
 */
@Composable
private fun EnergyDot(index: Int, isActive: Boolean, modifier: Modifier = Modifier) {
    val dotColor by animateColorAsState(
        targetValue = if (isActive) {
            when {
                index < 3 -> AppTheme.ErrorColor
                index < 6 -> AppTheme.WarningColor
                else -> AppTheme.SuccessColor
            }
        } else {
            AppTheme.ChipBackground
        },
        animationSpec = JyotishMotion.colorSpec,
        label = "dot_$index"
    )

    Box(
        modifier = modifier
            .height(JyotishTokens.MeterHeight)
            .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
            .background(dotColor)
    )
}

@Composable
private fun getEnergyColor(energy: Int): Color = when {
    energy < 4 -> AppTheme.ErrorColor
    energy < 7 -> AppTheme.WarningColor
    else -> AppTheme.SuccessColor
}

private fun getEnergyDescription(energy: Int, language: Language): String = when {
    energy >= 9 -> StringResources.get(StringKey.ENERGY_EXCEPTIONAL, language)
    energy >= 8 -> StringResources.get(StringKey.ENERGY_EXCELLENT, language)
    energy >= 7 -> StringResources.get(StringKey.ENERGY_STRONG, language)
    energy >= 6 -> StringResources.get(StringKey.ENERGY_FAVORABLE, language)
    energy >= 5 -> StringResources.get(StringKey.ENERGY_BALANCED, language)
    energy >= 4 -> StringResources.get(StringKey.ENERGY_MODERATE, language)
    energy >= 3 -> StringResources.get(StringKey.ENERGY_LOWER, language)
    energy >= 2 -> StringResources.get(StringKey.ENERGY_CHALLENGING, language)
    else -> StringResources.get(StringKey.ENERGY_REST, language)
}

@Composable
private fun LifeAreasSection(lifeAreas: List<HoroscopeCalculator.LifeAreaPrediction>) {
    Column(modifier = Modifier.padding(InsightsCardInset)) {
        SectionLabel(
            title = stringResource(StringKey.INSIGHTS_LIFE_AREAS),
            count = lifeAreas.size
        )
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))

        lifeAreas.forEachIndexed { index, prediction ->
            key(prediction.area.name) {
                LifeAreaCard(prediction)
                if (index < lifeAreas.lastIndex) {
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                }
            }
        }
    }
}

@Composable
private fun LifeAreaCard(prediction: HoroscopeCalculator.LifeAreaPrediction) {
    var expanded by remember { mutableStateOf(false) }
    val areaConfig = getLifeAreaConfig(prediction.area)

    // Get localized area name
    val localizedAreaName = stringResource(prediction.area.displayNameKey)

    InsightsCard(
        modifier = Modifier.animateContentSize(animationSpec = JyotishMotion.sizeSpec),
        onClick = { expanded = !expanded },
        inset = false
    ) {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceLG)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KitIconBadge(
                    icon = areaConfig.icon,
                    color = areaConfig.color,
                    size = 42.dp
                )

                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = localizedAreaName,
                        style = JyotishTypeScale.CardTitle,
                        color = AppTheme.TextPrimary
                    )
                    StarRating(rating = prediction.rating, color = areaConfig.color)
                }

                ExpandIcon(expanded = expanded)
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(JyotishMotion.effects()) + expandVertically(JyotishMotion.enter()),
                exit = fadeOut(JyotishMotion.fastEffects()) + shrinkVertically(JyotishMotion.exit())
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Text(
                        text = prediction.prediction,
                        style = JyotishTypeScale.Body,
                        color = AppTheme.TextSecondary
                    )

                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                            .background(areaConfig.color.copy(alpha = 0.08f))
                            .padding(JyotishTokens.SpaceSM),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = areaConfig.color,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                        Text(
                            text = prediction.advice,
                            style = JyotishTypeScale.BodyCompact,
                            color = AppTheme.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StarRating(rating: Int, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(5) { index ->
            Icon(
                imageVector = if (index < rating) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = null,
                tint = if (index < rating) color else AppTheme.TextSubtle,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ExpandIcon(expanded: Boolean) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = JyotishMotion.standard(),
        label = "expand_rotation"
    )

    Icon(
        imageVector = Icons.Default.ExpandMore,
        contentDescription = if (expanded) stringResource(StringKeyMatch.MISC_COLLAPSE) else stringResource(StringKeyMatch.MISC_EXPAND),
        tint = AppTheme.TextMuted,
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer { rotationZ = rotation }
    )
}

@Stable
private data class LifeAreaConfig(val color: Color, val icon: ImageVector)

@Composable
private fun getLifeAreaConfig(area: HoroscopeCalculator.LifeArea): LifeAreaConfig {
    return when (area) {
        HoroscopeCalculator.LifeArea.CAREER -> LifeAreaConfig(AppTheme.LifeAreaCareer, Icons.Outlined.Work)
        HoroscopeCalculator.LifeArea.LOVE -> LifeAreaConfig(AppTheme.LifeAreaLove, Icons.Outlined.Favorite)
        HoroscopeCalculator.LifeArea.HEALTH -> LifeAreaConfig(AppTheme.LifeAreaHealth, Icons.Outlined.FavoriteBorder)
        HoroscopeCalculator.LifeArea.FINANCE -> LifeAreaConfig(AppTheme.LifeAreaFinance, Icons.Outlined.AccountBalance)
        HoroscopeCalculator.LifeArea.FAMILY -> LifeAreaConfig(AppTheme.AccentTeal, Icons.Outlined.Home)
        HoroscopeCalculator.LifeArea.SPIRITUALITY -> LifeAreaConfig(AppTheme.LifeAreaSpiritual, Icons.Outlined.Star)
    }
}

@Composable
private fun LuckyElementsCard(lucky: HoroscopeCalculator.LuckyElements) {
    val language = LocalLanguage.current
    val colorValue = remember(lucky.color) { lucky.color.split(",").first().trim() }

    InsightsCard {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            CardLabel(text = stringResource(StringKey.INSIGHTS_LUCKY_ELEMENTS))

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
            ) {
                LuckyElement(
                    Icons.Outlined.Numbers,
                    stringResource(StringKey.LUCKY_NUMBER),
                    lucky.number.toString().let {
                        if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(it) else it
                    }
                )
                LuckyElement(Icons.Outlined.Palette, stringResource(StringKey.LUCKY_COLOR), lucky.color)
                LuckyElement(Icons.Outlined.Explore, stringResource(StringKey.LUCKY_DIRECTION), lucky.direction)
                LuckyElement(Icons.Outlined.Diamond, stringResource(StringKey.LUCKY_GEMSTONE), lucky.gemstone)
            }
        }
    }
}

@Composable
private fun LuckyElement(icon: ImageVector, label: String, value: String) {
    InsightsChip {
        Column(
            modifier = Modifier.padding(
                horizontal = JyotishTokens.SpaceLG,
                vertical = JyotishTokens.SpaceSM
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AppTheme.AccentGold,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
            Text(
                text = displayCaps(label),
                style = JyotishTypeScale.ChipLabel.caps(),
                color = AppTheme.TextMuted,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = JyotishTypeScale.DataValue,
                color = AppTheme.TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecommendationsCard(recommendations: List<StringKey>, cautions: List<StringKey>) {
    if (recommendations.isEmpty() && cautions.isEmpty()) return

    InsightsCard {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            if (recommendations.isNotEmpty()) {
                CardLabel(text = stringResource(StringKey.INSIGHTS_RECOMMENDATIONS),
                    color = AppTheme.SuccessColor)
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
                recommendations.forEach { recKey ->
                    key(recKey.name) {
                        BulletItem(
                            icon = Icons.Filled.CheckCircle,
                            textKey = recKey,
                            iconTint = AppTheme.SuccessColor
                        )
                    }
                }
            }

            if (cautions.isNotEmpty()) {
                if (recommendations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))
                }
                CardLabel(text = stringResource(StringKey.INSIGHTS_CAUTIONS),
                    color = AppTheme.WarningColor)
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
                cautions.forEach { cautionKey ->
                    key(cautionKey.name) {
                        BulletItem(
                            icon = Icons.Filled.Warning,
                            textKey = cautionKey,
                            iconTint = AppTheme.WarningColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BulletItem(
    icon: ImageVector,
    textKey: StringKey,
    iconTint: Color
) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
        Text(
            text = stringResource(textKey),
            style = JyotishTypeScale.Body,
            color = AppTheme.TextSecondary
        )
    }
}

/**
 * The day's affirmation.
 *
 * Was a 3dp gold rule down the left edge of a white card. The app has one line
 * weight — the hairline — and a rule three times that heavy reads as a bug
 * rather than as an accent. The whole card is tinted instead, which says
 * "different register" without adding a second line weight, and the sentence
 * sets in the serif voice used for every other spoken line in the app.
 */
@Composable
private fun AffirmationCard(affirmationKey: StringKey) {
    InsightsCard(
        background = AppTheme.AccentGold.copy(alpha = 0.07f),
        borderColor = AppTheme.AccentGold.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(JyotishTokens.SpaceXL),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.FormatQuote,
                contentDescription = null,
                tint = AppTheme.AccentGold,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
            Text(
                text = stringResource(affirmationKey),
                style = JyotishTypeScale.Voice,
                color = AppTheme.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
            CardLabel(
                text = stringResource(StringKey.INSIGHTS_TODAYS_AFFIRMATION),
                color = AppTheme.AccentGold
            )
        }
    }
}

@Composable
private fun WeeklyOverviewHeader(weekly: HoroscopeCalculator.WeeklyHoroscope) {
    val language = LocalLanguage.current
    val dateRange = remember(weekly.startDate, weekly.endDate, language) {
        val format = InsightsFormatters.getMonthDay(language)
        val range = "${weekly.startDate.format(format)} - ${weekly.endDate.format(format)}"
        if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(range)
        else range
    }

    InsightsCard {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            Text(
                text = displayCaps(dateRange),
                style = JyotishTypeScale.Eyebrow.caps(),
                color = AppTheme.TextMuted,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
            Text(
                text = stringResource(weekly.weeklyThemeKey),
                style = JyotishTypeScale.SectionTitle,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
            Text(
                text = weekly.weeklyOverview,
                style = JyotishTypeScale.Body,
                color = AppTheme.TextSecondary
            )
        }
    }
}

@Composable
private fun WeeklyEnergyChart(dailyHighlights: List<HoroscopeCalculator.DailyHighlight>) {
    InsightsCard {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            CardLabel(text = stringResource(StringKey.INSIGHTS_WEEKLY_ENERGY))

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dailyHighlights.forEach { highlight ->
                    key(highlight.dayOfWeek) {
                        DailyEnergyBar(highlight)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyEnergyBar(highlight: HoroscopeCalculator.DailyHighlight) {
    val language = LocalLanguage.current
    val animatedHeight by animateFloatAsState(
        targetValue = highlight.energy / 10f,
        animationSpec = JyotishMotion.standard(),
        label = "energy_bar_${highlight.dayOfWeek.name}"
    )

    val barColor = getEnergyColor(highlight.energy)
    val dayAbbrev = remember(highlight.dayOfWeek, language) {
        highlight.date.format(InsightsFormatters.getWeekdayShort(language))
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(84.dp)
                .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
                .background(AppTheme.ChipBackground),
            contentAlignment = Alignment.BottomCenter
        ) {
            // A floor on the fill, so a rest day still reads as a measured
            // low rather than as a column that failed to draw.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(animatedHeight.coerceAtLeast(0.08f))
                    .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
                    .background(barColor)
            )
        }
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
        Text(
            text = displayCaps(dayAbbrev),
            style = JyotishTypeScale.ChipLabel.caps(),
            color = AppTheme.TextMuted,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun KeyDatesSection(keyDates: List<HoroscopeCalculator.KeyDate>) {
    if (keyDates.isEmpty()) return

    Column(modifier = Modifier.padding(InsightsCardInset)) {
        SectionLabel(
            title = stringResource(StringKey.INSIGHTS_KEY_DATES),
            count = keyDates.size
        )
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))

        keyDates.forEachIndexed { index, keyDate ->
            key("${keyDate.date}_${keyDate.event}") {
                KeyDateCard(keyDate)
                if (index < keyDates.lastIndex) {
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                }
            }
        }
    }
}

@Composable
private fun KeyDateCard(keyDate: HoroscopeCalculator.KeyDate) {
    val language = LocalLanguage.current
    val indicatorColor = if (keyDate.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor
    val dayOfMonth = remember(keyDate.date, language) {
        val day = keyDate.date.dayOfMonth.toString()
        if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(day)
        else day
    }

    InsightsCard(inset = false) {
        Row(
            modifier = Modifier.padding(JyotishTokens.SpaceLG),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KitBadge(
                text = dayOfMonth,
                color = indicatorColor,
                size = 42.dp
            )

            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = keyDate.event,
                    style = JyotishTypeScale.CardTitle,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = keyDate.significance,
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted
                )
            }

            Icon(
                imageVector = if (keyDate.isPositive) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                contentDescription = null,
                tint = indicatorColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun WeeklyPredictionsSection(predictions: Map<HoroscopeCalculator.LifeArea, String>) {
    if (predictions.isEmpty()) return

    Column(modifier = Modifier.padding(InsightsCardInset)) {
        SectionLabel(
            title = stringResource(StringKey.INSIGHTS_WEEKLY_OVERVIEW),
            count = predictions.size
        )
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))

        val entries = remember(predictions) { predictions.entries.toList() }

        entries.forEachIndexed { index, (area, prediction) ->
            key(area.name) {
                WeeklyAreaCard(area, prediction)
                if (index < entries.size - 1) {
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                }
            }
        }
    }
}

@Composable
private fun WeeklyAreaCard(area: HoroscopeCalculator.LifeArea, prediction: String) {
    var expanded by remember { mutableStateOf(false) }
    val areaConfig = getLifeAreaConfig(area)

    // Get localized area name
    val localizedAreaName = stringResource(area.displayNameKey)

    InsightsCard(
        modifier = Modifier.animateContentSize(animationSpec = JyotishMotion.sizeSpec),
        onClick = { expanded = !expanded },
        inset = false
    ) {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceLG)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KitIconBadge(
                    icon = areaConfig.icon,
                    color = areaConfig.color,
                    size = 34.dp
                )

                Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

                Text(
                    text = localizedAreaName,
                    style = JyotishTypeScale.CardTitle,
                    color = AppTheme.TextPrimary,
                    modifier = Modifier.weight(1f)
                )

                ExpandIcon(expanded = expanded)
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(JyotishMotion.effects()) + expandVertically(JyotishMotion.enter()),
                exit = fadeOut(JyotishMotion.fastEffects()) + shrinkVertically(JyotishMotion.exit())
            ) {
                Text(
                    text = prediction,
                    style = JyotishTypeScale.Body,
                    color = AppTheme.TextSecondary,
                    modifier = Modifier.padding(top = JyotishTokens.SpaceSM)
                )
            }
        }
    }
}

/** The week's advice. Tinted like [AffirmationCard], for the same reason. */
@Composable
private fun WeeklyAdviceCard(advice: String) {
    InsightsCard(
        background = AppTheme.AccentPrimary.copy(alpha = 0.06f),
        borderColor = AppTheme.AccentPrimary.copy(alpha = 0.26f)
    ) {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                CardLabel(
                    text = stringResource(StringKey.INSIGHTS_WEEKLY_ADVICE),
                    color = AppTheme.AccentPrimary
                )
            }
            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
            Text(
                text = advice,
                style = JyotishTypeScale.Body,
                color = AppTheme.TextPrimary
            )
        }
    }
}

@Composable
private fun CurrentDashaCard(
    timeline: DashaCalculator.DashaTimeline,
    todayDate: LocalDate
) {
    val language = LocalLanguage.current
    val currentMahadasha = timeline.currentMahadasha ?: return
    val currentAntardasha = timeline.currentAntardasha

    val mahadashaProgress = remember(currentMahadasha, todayDate) {
        calculateProgress(currentMahadasha.startDate.toLocalDate(), currentMahadasha.endDate.toLocalDate(), todayDate)
    }

    InsightsCard {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardLabel(
                    text = stringResource(StringKey.DASHA_CURRENT_PERIOD),
                    modifier = Modifier.weight(1f, fill = false)
                )

                JyotishStatusPill(
                    text = stringResource(StringKey.DASHA_ACTIVE),
                    textColor = AppTheme.SuccessColor,
                    containerColor = AppTheme.SuccessColor.copy(alpha = 0.10f)
                )
            }

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            DashaPeriodRow(
                labelKey = StringKey.DASHA_MAHADASHA,
                planet = currentMahadasha.planet,
                startDate = currentMahadasha.startDate.toLocalDate(),
                endDate = currentMahadasha.endDate.toLocalDate(),
                todayDate = todayDate,
                isPrimary = true
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))

            DashaProgressBar(
                progress = mahadashaProgress,
                color = getPlanetColor(currentMahadasha.planet)
            )

            currentAntardasha?.let { antardasha ->
                val antardashaProgress = remember(antardasha, todayDate) {
                    calculateProgress(antardasha.startDate.toLocalDate(), antardasha.endDate.toLocalDate(), todayDate)
                }

                Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))
                HorizontalDivider(color = AppTheme.DividerColor)
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

                DashaPeriodRow(
                    labelKey = StringKey.DASHA_ANTARDASHA,
                    planet = antardasha.planet,
                    startDate = antardasha.startDate.toLocalDate(),
                    endDate = antardasha.endDate.toLocalDate(),
                    todayDate = todayDate,
                    isPrimary = false
                )

                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))

                DashaProgressBar(
                    progress = antardashaProgress,
                    color = getPlanetColor(antardasha.planet),
                    height = 6
                )

                timeline.currentPratyantardasha?.let { pratyantardasha ->
    Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
    PratyantardashaRow(pratyantardasha)
}
            }
        }
    }
}

@Composable
private fun PratyantardashaRow(pratyantardasha: DashaCalculator.Pratyantardasha) {
    val language = LocalLanguage.current
    val planetColor = getPlanetColor(pratyantardasha.planet)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayCaps(stringResource(StringKey.DASHA_PRATYANTARDASHA)),
            style = JyotishTypeScale.ChipLabel.caps(),
            color = AppTheme.TextMuted,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
        KitBadge(
            text = pratyantardasha.planet.symbol,
            color = planetColor,
            size = 26.dp
        )
        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
        Text(
            text = pratyantardasha.planet.getLocalizedName(language),
            style = JyotishTypeScale.StatusLabel,
            color = planetColor
        )
    }
}

@Composable
private fun DashaPeriodRow(
    labelKey: StringKey,
    planet: Planet,
    startDate: LocalDate,
    endDate: LocalDate,
    todayDate: LocalDate,
    isPrimary: Boolean
) {
    val language = LocalLanguage.current
    val planetColor = getPlanetColor(planet)
    val label = stringResource(labelKey)

    val dateRange = remember(startDate, endDate, language) {
        val format = InsightsFormatters.getMonthYear(language)
        val range = "${startDate.format(format)} - ${endDate.format(format)}"
        if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(range)
        else range
    }

    val daysRemaining = remember(endDate, todayDate) {
        ChronoUnit.DAYS.between(todayDate, endDate)
    }

    val formattedDuration = remember(daysRemaining, language) {
        formatDuration(daysRemaining, language)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The mahadasha is the one badge this card leads with, so it gets
        // the cookie; the antardasha under it stays a plain container. Giving
        // both the cookie would make neither of them the headline.
        KitBadge(
            text = planet.symbol,
            color = planetColor,
            size = if (isPrimary) 46.dp else 36.dp,
            emphasized = isPrimary
        )

        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(StringKey.DASHA_PERIOD_NAME, label, planet.getLocalizedName(language)),
                style = if (isPrimary) JyotishTypeScale.CardTitle else JyotishTypeScale.DataValue,
                color = AppTheme.TextPrimary
            )
            Text(
                text = dateRange,
                style = JyotishTypeScale.DataLabel,
                color = AppTheme.TextMuted
            )
        }

        if (daysRemaining > 0) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedDuration,
                    style = JyotishTypeScale.DataValue,
                    color = AppTheme.AccentPrimary
                )
                Text(
                    text = displayCaps(stringResource(StringKey.DASHA_REMAINING)),
                    style = JyotishTypeScale.ChipLabel.caps(),
                    color = AppTheme.TextMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Dasha progress.
 *
 * Two nested Boxes with the card radius on an 8dp bar became the kit's meter:
 * filled indicator, a gap, the remaining track, a stop dot at the maximum.
 * The gap is the reason — a single two-tone bar makes the eye hunt for the
 * boundary, and a period that is 3% elapsed has no visible boundary at all.
 */
@Composable
private fun DashaProgressBar(
    progress: Float,
    color: Color,
    height: Int = 8
) {
    KitMeter(
        fraction = progress,
        color = color,
        height = height.dp
    )
}

@Composable
private fun DashaTimelinePreview(
    timeline: DashaCalculator.DashaTimeline,
    todayDate: LocalDate
) {
    val currentMahadasha = timeline.currentMahadasha ?: return
    val currentAntardasha = timeline.currentAntardasha ?: return

    val upcomingAntardashas = remember(currentMahadasha, currentAntardasha) {
        val currentIndex = currentMahadasha.antardashas.indexOf(currentAntardasha)
        currentMahadasha.antardashas.drop(currentIndex + 1).take(3)
    }

    InsightsCard {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceXL)) {
            CardLabel(text = stringResource(StringKey.DASHA_UPCOMING))

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            if (upcomingAntardashas.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                        .background(AppTheme.ChipBackground)
                        .padding(JyotishTokens.SpaceSM),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                    Text(
                        text = stringResource(StringKey.DASHA_LAST_IN_MAHADASHA),
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextMuted
                    )
                }
            } else {
                upcomingAntardashas.forEachIndexed { index, antardasha ->
                    key("${antardasha.planet.name}_${antardasha.startDate}") {
                        UpcomingPeriodItem(
                            planet = antardasha.planet,
                            mahadashaPlanet = currentMahadasha.planet,
                            startDate = antardasha.startDate.toLocalDate(),
                            todayDate = todayDate,
                            isFirst = index == 0
                        )
                        if (index < upcomingAntardashas.lastIndex) {
                            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingPeriodItem(
    planet: Planet,
    mahadashaPlanet: Planet,
    startDate: LocalDate,
    todayDate: LocalDate,
    isFirst: Boolean
) {
    val language = LocalLanguage.current
    val planetColor = getPlanetColor(planet)

    val formattedDate = remember(startDate, language) {
        startDate.format(InsightsFormatters.getDayMonth(language))
    }

    val daysUntil = remember(startDate, todayDate) {
        ChronoUnit.DAYS.between(todayDate, startDate)
    }

    val durationText = formatDuration(daysUntil, language)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
            .then(
                if (isFirst) Modifier.background(AppTheme.ChipBackground) else Modifier
            )
            .padding(JyotishTokens.SpaceSM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KitBadge(
            text = planet.symbol,
            color = planetColor,
            size = 34.dp
        )

        Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(StringKey.DASHA_COMBINED_NAME, mahadashaPlanet.getLocalizedName(language), planet.getLocalizedName(language)),
                style = JyotishTypeScale.CardTitle,
                color = AppTheme.TextPrimary
            )
            Text(
                text = stringResource(StringKey.DASHA_STARTS, formattedDate),
                style = JyotishTypeScale.DataLabel,
                color = AppTheme.TextMuted
            )
        }

        if (daysUntil > 0) {
            Text(
                text = stringResource(StringKeyMatch.TIME_IN, durationText),
                style = JyotishTypeScale.ChipLabel,
                color = if (isFirst) AppTheme.AccentPrimary else AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun PlanetaryTransitsSection(influences: List<HoroscopeCalculator.PlanetaryInfluence>) {
    val displayedInfluences = remember(influences) { influences.take(6) }

    Column(modifier = Modifier.padding(InsightsCardInset)) {
        SectionLabel(
            title = stringResource(StringKey.TRANSITS_CURRENT),
            count = displayedInfluences.size
        )
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)) {
            items(
                items = displayedInfluences,
                key = { it.planet.name }
            ) { influence ->
                TransitCard(influence)
            }
        }
    }
}

@Composable
private fun TransitCard(influence: HoroscopeCalculator.PlanetaryInfluence) {
    val language = LocalLanguage.current
    val planetColor = getPlanetColor(influence.planet)
    val trendColor = if (influence.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor
    val strengthDots = remember(influence.strength) { (influence.strength / 2).coerceIn(0, 5) }

    InsightsCard(modifier = Modifier.width(172.dp), inset = false) {
        Column(modifier = Modifier.padding(JyotishTokens.SpaceLG)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KitBadge(
                    text = influence.planet.symbol,
                    color = planetColor,
                    size = 38.dp
                )

                Icon(
                    imageVector = if (influence.isPositive) Icons.Filled.TrendingUp
                    else Icons.Filled.TrendingDown,
                    contentDescription = null,
                    tint = trendColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))

            Text(
                text = influence.planet.getLocalizedName(language),
                style = JyotishTypeScale.CardTitle,
                color = AppTheme.TextPrimary
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))

            Text(
                text = influence.influence,
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))

            // Square indicators for the grid feel
            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(5) { index ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (index < strengthDots) trendColor else AppTheme.ChipBackground
                            )
                    )
                    if (index < 4) Spacer(modifier = Modifier.width(4.dp))
                }
            }
        }
    }
}

/**
 * Minimal Empty State UI for Insights Screen
 * Neo-Vedic "The Oracle" design with Cinzel header, Cormorant body, outlined gold button
 */
/**
 * No chart yet.
 *
 * The same empty state the rest of the app uses, rather than a fourth hand-set
 * version of it. The button was an OutlinedButton with four zeroed elevations
 * and a gold hairline; it is now the kit's, so it morphs on press like every
 * other action the reader has already met.
 */
@Composable
private fun EmptyInsightsState(
    onCreateChart: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        JyotishEmptyState(
            title = stringResource(StringKey.SETTINGS_NO_PROFILE),
            subtitle = stringResource(StringKey.SETTINGS_TAP_TO_SELECT),
            icon = Icons.Outlined.Insights,
            action = {
                JyotishOutlinedButton(
                    text = stringResource(StringKey.BTN_CREATE_CHART),
                    onClick = onCreateChart,
                    icon = Icons.Outlined.Add
                )
            }
        )
    }
}

private fun calculateProgress(startDate: LocalDate, endDate: LocalDate, todayDate: LocalDate): Float {
    if (todayDate.isBefore(startDate)) return 0f
    if (todayDate.isAfter(endDate)) return 1f

    val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toFloat()
    if (totalDays <= 0) return 1f

    val elapsedDays = ChronoUnit.DAYS.between(startDate, todayDate).toFloat()
    return (elapsedDays / totalDays).coerceIn(0f, 1f)
}

private fun formatDuration(days: Long, language: Language): String {
    if (days <= 0) {
        val zero = "0"
        val d = StringResources.get(StringKey.DAYS_SHORT, language)
        return if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(zero) + d else zero + d
    }

    val d = StringResources.get(StringKey.DAYS_SHORT, language)
    val w = StringResources.get(StringKey.WEEKS_SHORT, language)
    val m = StringResources.get(StringKey.MONTHS_SHORT, language)
    val y = StringResources.get(StringKey.YEARS_SHORT, language)

    fun num(n: Long): String = if (language == Language.NEPALI) BikramSambatConverter.toNepaliNumerals(n.toString()) else n.toString()

    return when {
        days < 7 -> "${num(days)}$d"
        days < 30 -> {
            val weeks = days / 7
            val remainingDays = days % 7
            if (remainingDays == 0L) "${num(weeks)}$w" else "${num(weeks)}$w ${num(remainingDays)}$d"
        }
        days < 365 -> {
            val months = days / 30
            val remainingDays = days % 30
            when {
                remainingDays == 0L -> "${num(months)}$m"
                remainingDays < 7 -> "${num(months)}$m ${num(remainingDays)}$d"
                else -> "${num(months)}$m ${num(remainingDays / 7)}$w"
            }
        }
        else -> {
            val years = days / 365
            val remainingDays = days % 365
            val months = remainingDays / 30
            if (months == 0L) "${num(years)}$y" else "${num(years)}$y ${num(months)}$m"
        }
    }
}

private fun resolveZoneId(timezone: String?): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}

@Composable
private fun getPlanetColor(planet: Planet): Color {
    return when (planet) {
        Planet.SUN -> AppTheme.PlanetSun
        Planet.MOON -> AppTheme.PlanetMoon
        Planet.MARS -> AppTheme.PlanetMars
        Planet.MERCURY -> AppTheme.PlanetMercury
        Planet.JUPITER -> AppTheme.PlanetJupiter
        Planet.VENUS -> AppTheme.PlanetVenus
        Planet.SATURN -> AppTheme.PlanetSaturn
        Planet.RAHU -> AppTheme.PlanetRahu
        Planet.KETU -> AppTheme.PlanetKetu
        else -> AppTheme.AccentPrimary
    }
}

