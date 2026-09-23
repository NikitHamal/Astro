package com.jyotish.sakha.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.jyotish.sakha.core.common.StringKeyMuhurta
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.LocalLanguage
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.SectionLabel
import androidx.compose.foundation.layout.heightIn
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.muhurta.*
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaCalculator
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily

private sealed interface MuhurtaUiState {
    data object Loading : MuhurtaUiState
    data class Success(
        val muhurta: MuhurtaDetails,
        val dayChoghadiyaList: List<ChoghadiyaInfo>,
        val nightChoghadiyaList: List<ChoghadiyaInfo>,
        val highlightTime: LocalTime?,
        val panchakaAnalysis: PanchakaAnalyzer.PanchakaAnalysis
    ) : MuhurtaUiState
    data class Error(val message: String) : MuhurtaUiState
}

private sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Searching : SearchUiState
    data class Results(val results: List<MuhurtaSearchResult>) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

@Stable
private object MuhurtaFormatters {
    private fun locale(language: com.jyotish.sakha.core.common.Language): Locale {
        return if (language == com.jyotish.sakha.core.common.Language.NEPALI) {
            Locale.forLanguageTag("ne-NP")
        } else {
            Locale.ENGLISH
        }
    }

    fun dateFormatter(language: com.jyotish.sakha.core.common.Language): DateTimeFormatter {
        return DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", locale(language))
    }

    fun shortDateFormatter(language: com.jyotish.sakha.core.common.Language): DateTimeFormatter {
        return DateTimeFormatter.ofPattern("EEE, MMM d", locale(language))
    }

    fun timeFormatter(language: com.jyotish.sakha.core.common.Language): DateTimeFormatter {
        return DateTimeFormatter.ofPattern("h:mm a", locale(language))
    }
}

private enum class InauspiciousSeverity { HIGH, MEDIUM, LOW }

private fun resolveZoneIdStrict(timezone: String): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: throw IllegalArgumentException("Invalid timezone: $timezone")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuhurtaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val latitude = remember(chart) { chart?.birthData?.latitude ?: 28.6139 }
    val longitude = remember(chart) { chart?.birthData?.longitude ?: 77.2090 }
    val timezone = remember(chart) { chart?.birthData?.timezone ?: "Asia/Kolkata" }
    val zoneId = remember(timezone) { resolveZoneIdStrict(timezone) }
    val nowInZone by rememberCurrentDateTime(zoneId)
    val todayInZone = nowInZone.toLocalDate()

    var selectedDate by remember(zoneId) { mutableStateOf(todayInZone) }
    var selectedActivity by remember { mutableStateOf(ActivityType.GENERAL) }
    var uiState by remember { mutableStateOf<MuhurtaUiState>(MuhurtaUiState.Loading) }
    var searchState by remember { mutableStateOf<SearchUiState>(SearchUiState.Idle) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val calculator = remember(context) { MuhurtaCalculator(context) }

    DisposableEffect(calculator) {
        onDispose { calculator.close() }
    }

    val loadMuhurtaData: suspend (LocalDate) -> Unit = remember(calculator, latitude, longitude, timezone) {
        { date ->
            uiState = MuhurtaUiState.Loading
            try {
                val data = withContext(Dispatchers.IO) {
                    val zoneId = resolveZoneIdStrict(timezone)
                    val nowInZone = LocalDateTime.now(zoneId)
                    val isTodayInZone = date == nowInZone.toLocalDate()
                    val referenceTime = if (isTodayInZone) nowInZone.toLocalTime() else LocalTime.NOON
                    val referenceDateTime = LocalDateTime.of(date, referenceTime)

                    val muhurta = calculator.calculateMuhurta(referenceDateTime, latitude, longitude, timezone)
                    val (dayChoghadiyas, nightChoghadiyas) = calculator.getDailyChoghadiya(date, latitude, longitude, timezone)
                    val panchaka = PanchakaAnalyzer.analyzePanchaka(muhurta)
                    MuhurtaUiState.Success(
                        muhurta = muhurta,
                        dayChoghadiyaList = dayChoghadiyas,
                        nightChoghadiyaList = nightChoghadiyas,
                        highlightTime = if (isTodayInZone) referenceTime else null,
                        panchakaAnalysis = panchaka
                    )
                }
                uiState = data
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState = MuhurtaUiState.Error(e.message ?: "Failed to calculate muhurta")
            }
        }
    }

    val refreshToken = remember(selectedDate, todayInZone, nowInZone) {
        if (selectedDate == todayInZone) {
            nowInZone.withSecond(0).withNano(0)
        } else {
            selectedDate.atStartOfDay()
        }
    }

    LaunchedEffect(selectedDate, refreshToken) {
        loadMuhurtaData(selectedDate)
    }

    val tabs = listOf(
        stringResource(StringKeyMatch.TAB_TODAY),
        stringResource(StringKeyMatch.TAB_FIND_MUHURTA)
    )

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyMatch.MUHURTA_TITLE),
                onBack = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onBack()
                        }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AnimatedVisibility(
                visible = selectedTab == 0,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                DateSelectorBar(
                    selectedDate = selectedDate,
                    todayDate = todayInZone,
                    onDateChange = { newDate ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedDate = newDate
                    },
                    onShowDatePicker = { showDatePicker = true }
                )
            }

            MuhurtaTabs(
                selectedTab = selectedTab,
                tabs = tabs,
                onTabSelected = { index ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    selectedTab = index
                }
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                },
                label = "tab_content"
            ) { tabIndex ->
                when (tabIndex) {
                    0 -> TodayTabContent(
                        uiState = uiState,
                        onRetry = {
                            scope.launch { loadMuhurtaData(selectedDate) }
                        }
                    )
                    1 -> FindMuhurtaTabContent(
                        todayDate = todayInZone,
                        selectedActivity = selectedActivity,
                        onActivityChange = { activity ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedActivity = activity
                        },
                        searchState = searchState,
                        onSearch = { startDate, endDate, activity ->
                            scope.launch {
                                searchState = SearchUiState.Searching
                                try {
                                    val results = withContext(Dispatchers.IO) {
                                        val results = calculator.findAuspiciousMuhurtas(
                                            activity, startDate, endDate, latitude, longitude, timezone
                                        )
                                        results
                                    }
                                    searchState = SearchUiState.Results(results)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    searchState = SearchUiState.Error(e.message ?: "Search failed")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        MuhurtaDatePickerDialog(
            selectedDate = selectedDate,
            onDateSelected = { date ->
                selectedDate = date
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MuhurtaDatePickerDialog(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedDate
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        onDateSelected(date)
                    }
                }
            ) {
                Text(stringResource(StringKey.BTN_OK), color = AppTheme.AccentPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(StringKey.BTN_CANCEL), color = AppTheme.TextMuted)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = AppTheme.CardBackground)
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = AppTheme.CardBackground,
                titleContentColor = AppTheme.TextPrimary,
                headlineContentColor = AppTheme.TextPrimary,
                weekdayContentColor = AppTheme.TextMuted,
                dayContentColor = AppTheme.TextPrimary,
                selectedDayContainerColor = AppTheme.AccentPrimary,
                todayContentColor = AppTheme.AccentPrimary,
                todayDateBorderColor = AppTheme.AccentPrimary
            )
        )
    }
}

@Composable
private fun MuhurtaTabs(
    selectedTab: Int,
    tabs: List<String>,
    onTabSelected: (Int) -> Unit
) {
    val tabItems = tabs.map { TabItem(title = it, accentColor = AppTheme.AccentPrimary) }

    ModernPillTabRow(
        tabs = tabItems,
        selectedIndex = selectedTab,
        onTabSelected = onTabSelected,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
private fun DateSelectorBar(
    selectedDate: LocalDate,
    todayDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    onShowDatePicker: () -> Unit
) {
    val isToday = selectedDate == todayDate
    val interactionSource = remember { MutableInteractionSource() }
    val prevDayDesc = stringResource(StringKeyMatch.MUHURTA_PREV_DAY_A11Y)
    val nextDayDesc = stringResource(StringKeyMatch.MUHURTA_NEXT_DAY_A11Y)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenSpacing.ScreenHorizontal, vertical = ScreenSpacing.TightGap),
        color = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onDateChange(selectedDate.minusDays(1)) },
                modifier = Modifier.semantics { contentDescription = prevDayDesc }
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronLeft,
                    contentDescription = null,
                    tint = AppTheme.TextPrimary
                )
            }

            // The date takes the whole middle. It used to be one of three
            // SpaceBetween children, so a long localized date pushed the
            // chevrons off their own touch targets.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current
                    ) { onShowDatePicker() }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = selectedDate.format(MuhurtaFormatters.dateFormatter(currentLanguage())),
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S22,
                    lineHeight = NeoVedicFontSizes.S28,
                    color = AppTheme.TextPrimary,
                    textAlign = TextAlign.Center
                )
                if (isToday) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(StringKeyMatch.MUHURTA_TODAY),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = NeoVedicFontSizes.S13,
                        lineHeight = NeoVedicFontSizes.S18,
                        color = AppTheme.AccentPrimary
                    )
                }
            }

            IconButton(
                onClick = { onDateChange(selectedDate.plusDays(1)) },
                modifier = Modifier.semantics { contentDescription = nextDayDesc }
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = AppTheme.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun TodayTabContent(
    uiState: MuhurtaUiState,
    onRetry: () -> Unit
) {
    when (uiState) {
        is MuhurtaUiState.Loading -> LoadingContent()
        is MuhurtaUiState.Error -> ErrorContent(message = uiState.message, onRetry = onRetry)
        is MuhurtaUiState.Success -> TodayTabList(
            muhurta = uiState.muhurta,
            dayChoghadiyaList = uiState.dayChoghadiyaList,
            nightChoghadiyaList = uiState.nightChoghadiyaList,
            highlightTime = uiState.highlightTime,
            panchaka = uiState.panchakaAnalysis
        )
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CalculatingState(label = stringResource(StringKeyMatch.MUHURTA_CALCULATING))
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = AppTheme.ErrorColor,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Text(
            text = stringResource(StringKeyMatch.MUHURTA_ERROR),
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
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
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

@Composable
private fun TodayTabList(
    muhurta: MuhurtaDetails,
    dayChoghadiyaList: List<ChoghadiyaInfo>,
    nightChoghadiyaList: List<ChoghadiyaInfo>,
    highlightTime: LocalTime?,
    panchaka: PanchakaAnalyzer.PanchakaAnalysis
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "current_muhurta") { CurrentMuhurtaCard(muhurta) }
        item(key = "panchanga") { PanchangaCard(muhurta) }
        item(key = "panchaka") { PanchakaCard(panchaka) }
        item(key = "inauspicious") { InauspiciousPeriodsCard(muhurta, highlightTime) }
        item(key = "choghadiya") { ChoghadiyaCard(dayChoghadiyaList, nightChoghadiyaList, highlightTime) }
        if (muhurta.suitableActivities.isNotEmpty()) {
            item(key = "suitable_activities") {
                ActivitiesCard(
                    title = stringResource(StringKeyMatch.MUHURTA_SUITABLE_ACTIVITIES),
                    activities = muhurta.suitableActivities,
                    isPositive = true
                )
            }
        }
        if (muhurta.avoidActivities.isNotEmpty()) {
            item(key = "avoid_activities") {
                ActivitiesCard(
                    title = stringResource(StringKeyMatch.MUHURTA_AVOID_ACTIVITIES),
                    activities = muhurta.avoidActivities,
                    isPositive = false
                )
            }
        }
        if (muhurta.recommendations.isNotEmpty()) {
            item(key = "recommendations") { RecommendationsCard(muhurta.recommendations) }
        }
    }
}

/**
 * The day's verdict.
 *
 * A 120dp ring used to hold the score at 24sp with the word "Score" under it
 * at 12sp, and below that sat a choghadiya chip carrying `softWrap = false`,
 * so in Nepali the chip simply ran past the card. The score is a badge, the
 * bar carries the same information without a caption inside a circle, and
 * choghadiya and hora share a meta line that wraps like any other text.
 */
@Composable
private fun CurrentMuhurtaCard(muhurta: MuhurtaDetails) {
    val language = currentLanguage()
    val scoreColor = remember(muhurta.overallScore) { getScoreColor(muhurta.overallScore) }
    val choghadiyaText = stringResource(
        StringKeyMatch.MUHURTA_CHOGHADIYA_SUFFIX,
        muhurta.choghadiya.choghadiya.getLocalizedName(language)
    )
    val horaText = stringResource(
        StringKeyMatch.MUHURTA_HORA_SUFFIX,
        muhurta.hora.lord.getLocalizedName(language)
    )

    KitCard {
        KitCardHeader(
            title = if (muhurta.isAuspicious) {
                stringResource(StringKeyMatch.MUHURTA_AUSPICIOUS_TIME)
            } else {
                stringResource(StringKeyMatch.MUHURTA_AVERAGE_TIME)
            },
            meta = "$choghadiyaText · $horaText",
            badge = {
                KitBadge(
                    text = "${muhurta.overallScore}",
                    color = scoreColor,
                    size = 54.dp
                )
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            KitFieldLabel(
                text = stringResource(StringKeyMatch.MUHURTA_SCORE),
                color = AppTheme.TextSecondary
            )
            KitMeter(
                fraction = muhurta.overallScore / 100f,
                color = scoreColor
            )
        }
    }
}

/**
 * The five limbs, as rows.
 *
 * These were six tiles in a two-column grid, each one a 12sp value clamped to
 * a single ellipsised line. At half the screen width that clamp ate the pada
 * off the nakshatra and the sunset off the sunrise-sunset pair. Full-width
 * rows give every value the room to say what it is.
 */
@Composable
private fun PanchangaCard(muhurta: MuhurtaDetails) {
    val language = currentLanguage()
    val timeFormatter = MuhurtaFormatters.timeFormatter(language)

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.MUHURTA_PANCHANGA),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.AutoAwesome,
                    color = AppTheme.AccentPrimary,
                    size = 36.dp
                )
            }
        )

        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_VARA),
            value = muhurta.vara.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_TITHI),
            value = muhurta.tithi.name,
            valueColor = if (muhurta.tithi.isAuspicious) AppTheme.SuccessColor else AppTheme.WarningColor
        )
        KitDataRow(
            label = stringResource(StringKey.CHART_NAKSHATRA),
            value = muhurta.nakshatra.nakshatra.getLocalizedName(language) +
                    " (${stringResource(StringKeyAnalysis.NAKSHATRA_PADA)} ${muhurta.nakshatra.pada})"
        )
        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_YOGA),
            value = muhurta.yoga.name,
            valueColor = if (muhurta.yoga.isAuspicious) AppTheme.SuccessColor else AppTheme.WarningColor
        )
        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_KARANA),
            value = muhurta.karana.name,
            valueColor = if (muhurta.karana.isAuspicious) AppTheme.SuccessColor else AppTheme.WarningColor
        )
        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_SUNRISE_SUNSET),
            value = "${muhurta.sunrise.format(timeFormatter)} - ${muhurta.sunset.format(timeFormatter)}"
        )
    }
}

@Composable
private fun PanchakaCard(panchaka: PanchakaAnalyzer.PanchakaAnalysis) {
    val language = LocalLanguage.current
    val isPanchaka = panchaka.isPanchakaActive
    val severityColor = if (isPanchaka) {
        when (panchaka.severity) {
            4, 5 -> AppTheme.ErrorColor
            2, 3 -> AppTheme.WarningColor
            else -> AppTheme.TextPrimary
        }
    } else {
        AppTheme.SuccessColor
    }

    KitCard {
        KitCardHeader(
            title = StringResources.get(StringKeyMuhurta.PANCHAKA_TITLE, language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Warning,
                    color = if (isPanchaka) AppTheme.WarningColor else AppTheme.SuccessColor,
                    size = 36.dp
                )
            },
            status = {
                StatusLine(
                    label = if (isPanchaka) {
                        StringResources.get(
                            StringKeyMuhurta.PANCHAKA_ACTIVE,
                            language,
                            StringResources.get(panchaka.panchakaType.key, language)
                        )
                    } else {
                        StringResources.get(StringKeyMuhurta.PANCHAKA_NONE, language)
                    },
                    color = severityColor
                )
            }
        )

        if (isPanchaka) {
            KitBody(
                StringResources.get(
                    StringKeyMuhurta.PANCHAKA_SEVERITY,
                    language,
                    panchaka.panchakaType.getSeverityDescription(language)
                )
            )
            if (panchaka.avoidActivities.isNotEmpty()) {
                KitNote(
                    text = StringResources.get(
                        StringKeyMuhurta.PANCHAKA_AVOID,
                        language,
                        panchaka.avoidActivities.take(2).joinToString(", ")
                    ),
                    icon = Icons.Filled.Cancel,
                    tone = AppTheme.ErrorColor
                )
            }
        } else {
            KitBody(StringResources.get(StringKeyMuhurta.PANCHAKA_FAVORABLE, language))
        }
    }
}

@Composable
private fun InauspiciousPeriodsCard(
    muhurta: MuhurtaDetails,
    highlightTime: LocalTime?
) {
    KitCard(
        background = AppTheme.ErrorColor.copy(alpha = 0.05f),
        border = AppTheme.ErrorColor.copy(alpha = 0.20f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyMatch.MUHURTA_INAUSPICIOUS_PERIODS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Warning,
                    color = AppTheme.ErrorColor,
                    size = 36.dp
                )
            }
        )

        InauspiciousPeriodRow(
            name = stringResource(StringKeyMatch.MUHURTA_RAHUKALA),
            description = stringResource(StringKeyMatch.MUHURTA_RAHUKALA_DESC),
            startTime = muhurta.inauspiciousPeriods.rahukala.startTime,
            endTime = muhurta.inauspiciousPeriods.rahukala.endTime,
            severity = InauspiciousSeverity.HIGH,
            highlightTime = highlightTime
        )
        InauspiciousPeriodRow(
            name = stringResource(StringKeyMatch.MUHURTA_YAMAGHANTA),
            description = stringResource(StringKeyMatch.MUHURTA_YAMAGHANTA_DESC),
            startTime = muhurta.inauspiciousPeriods.yamaghanta.startTime,
            endTime = muhurta.inauspiciousPeriods.yamaghanta.endTime,
            severity = InauspiciousSeverity.MEDIUM,
            highlightTime = highlightTime
        )
        InauspiciousPeriodRow(
            name = stringResource(StringKeyMatch.MUHURTA_GULIKA_KALA),
            description = stringResource(StringKeyMatch.MUHURTA_GULIKA_KALA_DESC),
            startTime = muhurta.inauspiciousPeriods.gulikaKala.startTime,
            endTime = muhurta.inauspiciousPeriods.gulikaKala.endTime,
            severity = InauspiciousSeverity.MEDIUM,
            highlightTime = highlightTime
        )
    }
}

@Composable
private fun rememberCurrentDateTime(zoneId: ZoneId) = produceState(
    initialValue = LocalDateTime.now(zoneId),
    key1 = zoneId
) {
    while (true) {
        value = LocalDateTime.now(zoneId)
        delay(60_000)
    }
}

/**
 * One inauspicious window.
 *
 * The name, an "ACTIVE" pill carrying `softWrap = false`, a description and a
 * boxed time range all shared one `SpaceBetween` row. In Nepali the pill
 * refused to shrink, so the name lost its tail and the description below it
 * was already clipped by the row's height. Everything is stacked now: name
 * and time on the first line, description on the second, the active marker on
 * its own baseline where it cannot squeeze anything.
 */
@Composable
private fun InauspiciousPeriodRow(
    name: String,
    description: String,
    startTime: LocalTime,
    endTime: LocalTime,
    severity: InauspiciousSeverity,
    highlightTime: LocalTime?
) {
    val severityColor = remember(severity) {
        when (severity) {
            InauspiciousSeverity.HIGH -> com.jyotish.sakha.ui.theme.MarsRed
            InauspiciousSeverity.MEDIUM -> com.jyotish.sakha.ui.theme.WarningDark
            InauspiciousSeverity.LOW -> com.jyotish.sakha.ui.theme.WarningDark
        }
    }

    val isActive = highlightTime?.let { time ->
        if (!endTime.isBefore(startTime)) {
            time >= startTime && time < endTime
        } else {
            time >= startTime || time < endTime
        }
    } ?: false

    val timeFormatter = MuhurtaFormatters.timeFormatter(currentLanguage())

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isActive) severityColor.copy(alpha = 0.10f) else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            if (isActive) severityColor.copy(alpha = 0.34f) else AppTheme.BorderColor
        ),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
            ) {
                Text(
                    text = name,
                    modifier = Modifier.weight(1f),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = "${startTime.format(timeFormatter)} - ${endTime.format(timeFormatter)}",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = AppTheme.TextSecondary
                )
            }

            Text(
                text = description,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = AppTheme.TextMuted
            )

            if (isActive) {
                Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                StatusLine(
                    label = stringResource(StringKeyMatch.MUHURTA_ACTIVE),
                    color = severityColor
                )
            }
        }
    }
}

@Composable
private fun ChoghadiyaCard(
    dayChoghadiyaList: List<ChoghadiyaInfo>,
    nightChoghadiyaList: List<ChoghadiyaInfo>,
    highlightTime: LocalTime?
) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMuhurta.CHOGHADIYA_TITLE),
            meta = stringResource(
                StringKeyMatch.MUHURTA_PERIODS,
                dayChoghadiyaList.size + nightChoghadiyaList.size
            ),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.AccessTime,
                    color = AppTheme.AccentPrimary,
                    size = 36.dp
                )
            }
        )

        KitFieldLabel(
            text = stringResource(StringKeyMuhurta.CHOGHADIYA_DAY_LABEL),
            color = AppTheme.TextSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            dayChoghadiyaList.forEach { chog ->
                val isCurrent = highlightTime?.let { isTimeInPeriod(chog.startTime, chog.endTime, it) } ?: false
                ChoghadiyaRow(chog, isCurrent)
            }
        }

        KitFieldLabel(
            text = stringResource(StringKeyMuhurta.CHOGHADIYA_NIGHT_LABEL),
            color = AppTheme.TextSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            nightChoghadiyaList.forEach { chog ->
                val isCurrent = highlightTime?.let { isTimeInPeriod(chog.startTime, chog.endTime, it) } ?: false
                ChoghadiyaRow(chog, isCurrent)
            }
        }
    }
}

private fun isTimeInPeriod(start: LocalTime, end: LocalTime, time: LocalTime): Boolean {
    return if (!end.isBefore(start)) {
        time >= start && time < end
    } else {
        time >= start || time < end
    }
}

/**
 * One choghadiya period.
 *
 * The 36dp medallion drew `getLocalizedName(language).take(2)`. In Devanagari
 * that cuts between a consonant and its vowel sign and Android draws a dotted
 * circle for the orphaned mark, so the badge read as a typo of the name
 * printed right beside it. It is gone, along with the "NOW" pill that carried
 * `softWrap = false` inside a nested row.
 */
@Composable
private fun ChoghadiyaRow(
    choghadiya: ChoghadiyaInfo,
    isCurrent: Boolean
) {
    val language = currentLanguage()
    val choghadiyaColor = remember(choghadiya.choghadiya) { getChoghadiyaColor(choghadiya.choghadiya) }
    val timeFormatter = MuhurtaFormatters.timeFormatter(language)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isCurrent) choghadiyaColor.copy(alpha = 0.10f) else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            if (isCurrent) choghadiyaColor.copy(alpha = 0.40f) else AppTheme.BorderColor
        ),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
            ) {
                Text(
                    text = choghadiya.choghadiya.getLocalizedName(language),
                    modifier = Modifier.weight(1f),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = "${choghadiya.startTime.format(timeFormatter)} - ${choghadiya.endTime.format(timeFormatter)}",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = AppTheme.TextSecondary
                )
            }

            Text(
                text = choghadiya.choghadiya.nature.getLocalizedName(language),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = choghadiyaColor
            )

            if (isCurrent) {
                Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                StatusLine(
                    label = stringResource(StringKeyMatch.MUHURTA_NOW),
                    color = choghadiyaColor
                )
            }
        }
    }
}

@Composable
private fun ActivitiesCard(
    title: String,
    activities: List<ActivityType>,
    isPositive: Boolean
) {
    val accentColor = if (isPositive) AppTheme.SuccessColor else AppTheme.ErrorColor
    val icon = if (isPositive) Icons.Filled.CheckCircle else Icons.Filled.Cancel

    KitCard(
        background = accentColor.copy(alpha = 0.05f),
        border = accentColor.copy(alpha = 0.20f)
    ) {
        KitCardHeader(
            title = title,
            badge = {
                KitIconBadge(icon = icon, color = accentColor, size = 36.dp)
            }
        )

        ChipFlowRow {
            activities.forEach { activity ->
                ActivityChip(activity = activity, isPositive = isPositive)
            }
        }
    }
}

@Composable
private fun ActivityChip(
    activity: ActivityType,
    isPositive: Boolean
) {
    val contentColor = if (isPositive) AppTheme.SuccessColor else AppTheme.ErrorColor
    val icon = remember(activity) { getActivityIcon(activity) }

    Surface(
        color = contentColor.copy(alpha = 0.08f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            contentColor.copy(alpha = 0.28f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = contentColor
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Text(
                text = activity.getLocalizedName(currentLanguage()),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S18,
                color = contentColor
            )
        }
    }
}

@Composable
private fun RecommendationsCard(recommendations: List<String>) {
    KitCard(
        background = AppTheme.InfoColor.copy(alpha = 0.06f),
        border = AppTheme.InfoColor.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyMatch.MUHURTA_RECOMMENDATIONS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Lightbulb,
                    color = AppTheme.InfoColor,
                    size = 36.dp
                )
            }
        )

        recommendations.forEachIndexed { index, rec ->
            KitBullet(
                text = rec,
                marker = "${index + 1}.",
                markerColor = AppTheme.InfoColor
            )
        }
    }
}

@Composable
private fun FindMuhurtaTabContent(
    todayDate: LocalDate,
    selectedActivity: ActivityType,
    onActivityChange: (ActivityType) -> Unit,
    searchState: SearchUiState,
    onSearch: (LocalDate, LocalDate, ActivityType) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var startDate by remember(todayDate) { mutableStateOf(todayDate) }
    var endDate by remember(todayDate) { mutableStateOf(todayDate.plusDays(30)) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "activity_selector") {
            ActivitySelectorCard(
                selectedActivity = selectedActivity,
                onActivityChange = onActivityChange
            )
        }

        item(key = "activity_info") {
            ActivityInfoCard(selectedActivity = selectedActivity)
        }

        item(key = "date_range") {
            DateRangeCard(
                startDate = startDate,
                endDate = endDate,
                onStartDateChange = { startDate = it },
                onEndDateChange = { endDate = it }
            )
        }

        item(key = "search_button") {
            SearchButton(
                isSearching = searchState is SearchUiState.Searching,
                onSearch = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSearch(startDate, endDate, selectedActivity)
                }
            )
        }

        when (searchState) {
            is SearchUiState.Idle -> {
                item(key = "empty_state") { SearchEmptyState() }
            }
            is SearchUiState.Searching -> {
                item(key = "searching") { SearchingState() }
            }
            is SearchUiState.Results -> {
                if (searchState.results.isEmpty()) {
                    item(key = "no_results") { NoResultsState() }
                } else {
                    item(key = "results_header") {
                        ResultsHeader(count = searchState.results.size)
                    }
                    items(
                        items = searchState.results,
                        key = { it.dateTime.toString() }
                    ) { result ->
                        SearchResultCard(result = result)
                    }
                }
            }
            is SearchUiState.Error -> {
                item(key = "error") { SearchErrorState(message = searchState.message) }
            }
        }
    }
}

/**
 * Every activity, visible at once.
 *
 * Eleven pills sat in a `LazyRow`, which meant the list began mid-word at the
 * right edge and nothing on screen said there were more. A wrapping flow puts
 * all of them in view; the card grows by two rows and nothing is hidden.
 */
@Composable
private fun ActivitySelectorCard(
    selectedActivity: ActivityType,
    onActivityChange: (ActivityType) -> Unit
) {
    val language = currentLanguage()
    val activities = remember { ActivityType.entries.toList() }
    val pillColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AppTheme.AccentPrimary.copy(alpha = 0.16f),
        selectedLabelColor = AppTheme.AccentPrimary,
        selectedLeadingIconColor = AppTheme.AccentPrimary,
        containerColor = AppTheme.ChipBackground,
        labelColor = AppTheme.TextSecondary,
        iconColor = AppTheme.TextMuted
    )

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.MUHURTA_SELECT_ACTIVITY),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Star,
                    color = AppTheme.AccentPrimary,
                    size = 36.dp
                )
            }
        )

        ChipFlowRow {
            activities.forEach { activity ->
                val isSelected = activity == selectedActivity
                com.jyotish.sakha.ui.components.common.NeoVedicChoicePill(
                    selected = isSelected,
                    onClick = { onActivityChange(activity) },
                    label = {
                        Text(
                            text = activity.getLocalizedName(language),
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = NeoVedicFontSizes.S14,
                            lineHeight = NeoVedicFontSizes.S18
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = getActivityIcon(activity),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = pillColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = Color.Transparent,
                        selectedBorderColor = AppTheme.AccentPrimary.copy(alpha = 0.5f)
                    )
                )
            }
        }
    }
}

@Composable
private fun ActivityInfoCard(selectedActivity: ActivityType) {
    val language = currentLanguage()
    val icon = remember(selectedActivity) { getActivityIcon(selectedActivity) }

    KitCard(background = AppTheme.CardBackgroundElevated) {
        KitCardHeader(
            title = selectedActivity.getLocalizedName(language),
            badge = {
                KitIconBadge(
                    icon = icon,
                    color = AppTheme.AccentPrimary,
                    size = 40.dp
                )
            }
        )
        KitBody(selectedActivity.getLocalizedDescription(language))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRangeCard(
    startDate: LocalDate,
    endDate: LocalDate,
    onStartDateChange: (LocalDate) -> Unit,
    onEndDateChange: (LocalDate) -> Unit
) {
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.MUHURTA_DATE_RANGE_LABEL),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.CalendarMonth,
                    color = AppTheme.AccentPrimary,
                    size = 36.dp
                )
            }
        )

        // IntrinsicSize.Max keeps the two buttons the same height when one
        // date wraps to a second line and the other does not.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            DatePickerButton(
                label = stringResource(StringKeyMatch.MUHURTA_FROM),
                date = startDate,
                onClick = { showStartPicker = true },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            DatePickerButton(
                label = stringResource(StringKeyMatch.MUHURTA_TO),
                date = endDate,
                onClick = { showEndPicker = true },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }

    if (showStartPicker) {
        MuhurtaDatePickerDialog(
            selectedDate = startDate,
            onDateSelected = { date ->
                onStartDateChange(date)
                if (date.isAfter(endDate)) {
                    onEndDateChange(date.plusDays(30))
                }
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false }
        )
    }

    if (showEndPicker) {
        MuhurtaDatePickerDialog(
            selectedDate = endDate,
            onDateSelected = { date ->
                if (!date.isBefore(startDate)) {
                    onEndDateChange(date)
                }
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false }
        )
    }
}

@Composable
private fun DatePickerButton(
    label: String,
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(NeoVedicTokens.CardCornerRadius))
            .clickable(onClick = onClick),
        color = AppTheme.CardBackgroundElevated,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            AppTheme.BorderColor
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            KitFieldLabel(text = label)
            Text(
                text = date.format(MuhurtaFormatters.shortDateFormatter(currentLanguage())),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S21,
                color = AppTheme.TextPrimary
            )
        }
    }
}

@Composable
private fun SearchButton(
    isSearching: Boolean,
    onSearch: () -> Unit
) {
    Button(
        onClick = onSearch,
        // The card gap around it already supplies the inset; the old hard
        // `height(52.dp)` clipped the label at large system font scales.
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AppTheme.AccentPrimary),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        enabled = !isSearching
    ) {
        AnimatedContent(
            targetState = isSearching,
            transitionSpec = {
                fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
            },
            label = "search_button_content"
        ) { searching ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (searching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = AppTheme.ButtonText,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = AppTheme.ButtonText
                    )
                }
                Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
                Text(
                    text = if (searching) {
                        stringResource(StringKeyMatch.MUHURTA_SEARCHING)
                    } else {
                        stringResource(StringKeyMatch.MUHURTA_FIND_DATES)
                    },
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    color = AppTheme.ButtonText
                )
            }
        }
    }
}

@Composable
private fun SearchEmptyState() {
    SearchStateBlock(
        icon = Icons.Outlined.Search,
        tint = AppTheme.TextMuted,
        title = stringResource(StringKeyMatch.MUHURTA_SEARCH_EMPTY),
        body = stringResource(StringKeyMatch.MUHURTA_SEARCH_HELP)
    )
}

/**
 * The shared shape of the three inline search states.
 *
 * Each used to be a `Box` pinned to a hard 200dp or 240dp: at a large font
 * scale, or with a long error message, the text simply ran out the bottom of
 * the box. Vertical padding lets the block be as tall as its content needs.
 */
@Composable
private fun SearchStateBlock(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Text(
            text = title,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S22,
            lineHeight = NeoVedicFontSizes.S28,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = body,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S21,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SearchingState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        CalculatingState(label = stringResource(StringKeyMatch.MUHURTA_FINDING))
    }
}

@Composable
private fun NoResultsState() {
    SearchStateBlock(
        icon = Icons.Outlined.EventBusy,
        tint = AppTheme.WarningColor,
        title = stringResource(StringKeyMatch.MUHURTA_NO_RESULTS),
        body = stringResource(StringKeyMatch.MUHURTA_NO_RESULTS_HELP)
    )
}

@Composable
private fun SearchErrorState(message: String) {
    SearchStateBlock(
        icon = Icons.Outlined.ErrorOutline,
        tint = AppTheme.ErrorColor,
        title = stringResource(StringKeyMatch.MUHURTA_SEARCH_ERROR),
        body = message
    )
}

@Composable
private fun ResultsHeader(count: Int) {
    SectionLabel(
        title = stringResource(StringKeyMatch.MUHURTA_RESULTS_TITLE),
        count = count,
        accent = AppTheme.SuccessColor,
        modifier = Modifier.padding(top = ScreenSpacing.TightGap)
    )
}

/**
 * One candidate date.
 *
 * Day, nakshatra and choghadiya used to be three chips at `weight(1f)` each,
 * every value clamped to one ellipsised line. At a third of the screen that
 * is roughly eight characters, so "Uttara Bhadrapada" arrived as "Uttara B…"
 * and the chips taught the reader nothing. As stacked rows each value has the
 * full width and reads in any language.
 */
@Composable
private fun SearchResultCard(result: MuhurtaSearchResult) {
    val language = currentLanguage()
    val scoreColor = remember(result.score) { getScoreColor(result.score) }

    KitCard {
        KitCardHeader(
            title = result.dateTime.format(MuhurtaFormatters.shortDateFormatter(language)),
            meta = result.dateTime.format(MuhurtaFormatters.timeFormatter(language)),
            badge = {
                KitBadge(
                    text = "${result.score}",
                    color = scoreColor,
                    size = 50.dp
                )
            }
        )

        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_DETAIL_DAY),
            value = result.vara.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKey.CHART_NAKSHATRA),
            value = result.nakshatra.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_TITHI),
            value = result.tithi
        )
        KitDataRow(
            label = stringResource(StringKeyMatch.MUHURTA_DETAIL_CHOGHADIYA),
            value = result.choghadiya.getLocalizedName(language)
        )

        if (result.reasons.isNotEmpty() || result.warnings.isNotEmpty()) {
            KitInnerDivider()
        }

        result.reasons.forEach { reason ->
            KitBullet(
                text = reason,
                icon = Icons.Filled.Check,
                markerColor = AppTheme.SuccessColor
            )
        }

        result.warnings.forEach { warning ->
            KitBullet(
                text = warning,
                icon = Icons.Filled.Warning,
                markerColor = AppTheme.WarningColor
            )
        }
    }
}

private fun getScoreColor(score: Int): Color {
    return when {
        score >= 85 -> com.jyotish.sakha.ui.theme.SuccessDark
        score >= 70 -> com.jyotish.sakha.ui.theme.SuccessDark
        score >= 55 -> com.jyotish.sakha.ui.theme.SuccessDark
        score >= 40 -> com.jyotish.sakha.ui.theme.WarningDark
        score >= 25 -> com.jyotish.sakha.ui.theme.WarningDark
        else -> com.jyotish.sakha.ui.theme.MarsRed
    }
}

private fun getChoghadiyaColor(choghadiya: Choghadiya): Color {
    return when (choghadiya.nature) {
        ChoghadiyaNature.EXCELLENT -> com.jyotish.sakha.ui.theme.SuccessDark
        ChoghadiyaNature.VERY_GOOD -> com.jyotish.sakha.ui.theme.SuccessDark
        ChoghadiyaNature.GOOD -> com.jyotish.sakha.ui.theme.SuccessDark
        ChoghadiyaNature.NEUTRAL -> com.jyotish.sakha.ui.theme.SlateMuted
        ChoghadiyaNature.INAUSPICIOUS -> com.jyotish.sakha.ui.theme.MarsRed
    }
}

private fun getActivityIcon(activity: ActivityType): ImageVector {
    return when (activity) {
        ActivityType.MARRIAGE -> Icons.Outlined.Favorite
        ActivityType.TRAVEL -> Icons.Outlined.Flight
        ActivityType.BUSINESS -> Icons.Outlined.Business
        ActivityType.PROPERTY -> Icons.Outlined.Home
        ActivityType.EDUCATION -> Icons.Outlined.School
        ActivityType.MEDICAL -> Icons.Outlined.LocalHospital
        ActivityType.VEHICLE -> Icons.Outlined.DirectionsCar
        ActivityType.SPIRITUAL -> Icons.Outlined.SelfImprovement
        ActivityType.GENERAL -> Icons.Outlined.Star
        ActivityType.GRIHA_PRAVESHA -> Icons.Outlined.Home
        ActivityType.NAMING_CEREMONY -> Icons.Outlined.ChildCare
    }
}





