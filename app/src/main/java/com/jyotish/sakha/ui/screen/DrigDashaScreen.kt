package com.jyotish.sakha.ui.screen

import com.jyotish.sakha.ui.components.dasha.DashaNowCard
import com.jyotish.sakha.ui.components.dasha.DashaLevel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator.AyurSpan
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator.DrigAntardasha
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator.DrigDashaAnalysis
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator.DrigDashaPeriod
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator.SthiraKarakaInfo
import com.jyotish.sakha.ui.components.common.JyotishTabRow
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.components.dasha.DashaDrigChords
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.displayCaps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.caps
import com.jyotish.sakha.ui.components.common.KitCard

private fun drigLocale(language: Language): Locale =
    if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH

private fun drigLongDateFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM dd, yyyy", drigLocale(language))

private fun drigMonthYearFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy", drigLocale(language))

private fun drigShortDateFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yy", drigLocale(language))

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

/**
 * DrigDashaScreen - Jaimini Drig (Sthira) Dasha System Screen
 *
 * Displays the Drig Dasha system for longevity/Ayurdaya analysis,
 * including longevity spans, Maraka periods, and Antardasha calculations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrigDashaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val language = LocalLanguage.current
    val zoneId = remember(chart?.birthData?.timezone) { resolveZoneId(chart?.birthData?.timezone) }
    val asOf = rememberZonedNow(zoneId)
    var analysis by remember { mutableStateOf<DrigDashaAnalysis?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val liveCurrentDasha = remember(analysis, asOf) {
        analysis?.drigDashaSequence?.find { it.contains(asOf) }
    }

    // Calculate Drig Dasha Analysis
    LaunchedEffect(chart) {
        if (chart == null) {
            isLoading = false
            errorMessage = com.jyotish.sakha.core.common.StringResources.get(com.jyotish.sakha.core.common.StringKeyUICommon.NO_DATA, language)
            return@LaunchedEffect
        }

        isLoading = true
        errorMessage = null

        withContext(Dispatchers.Default) {
            try {
                analysis = DrigDashaCalculator.calculateDrigDasha(chart)
            } catch (e: Exception) {
                errorMessage = e.message ?: com.jyotish.sakha.core.common.StringResources.get(com.jyotish.sakha.core.common.StringKeyDosha.ERROR_CALCULATION, language)
            }
        }
        isLoading = false
    }

    Scaffold(
        topBar = {
            DrigDashaTopBar(
                chartName = chart?.birthData?.name ?: stringResource(StringKeyMatch.MISC_UNKNOWN),
                analysis = analysis,
                isLoading = isLoading,
                onBack = onBack
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { padding ->
        when {
            isLoading -> LoadingStateDD(modifier = Modifier.padding(padding))
            errorMessage != null -> ErrorStateDD(errorMessage!!, modifier = Modifier.padding(padding))
            analysis != null -> DrigDashaContent(
                analysis = analysis!!,
                language = language,
                asOf = asOf,
                currentDasha = liveCurrentDasha,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun DrigDashaTopBar(
    chartName: String,
    analysis: DrigDashaAnalysis?,
    isLoading: Boolean,
    onBack: () -> Unit
) {
    JyotishPageHeader(
        title = stringResource(com.jyotish.sakha.core.common.StringKeyDosha.DRIG_DASHA_TITLE),
        subtitle = chartName,
        onBack = onBack
    )
}

@Composable
private fun DrigDashaContent(
    analysis: DrigDashaAnalysis,
    language: Language,
    asOf: LocalDateTime,
    currentDasha: DrigDashaPeriod?,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(1) }
    val overviewTabTitle = stringResource(StringKeyDosha.DRIG_TAB_OVERVIEW)
    val periodsTabTitle = stringResource(StringKeyDosha.DRIG_TAB_PERIODS)
    val marakaTabTitle = stringResource(StringKeyDosha.DRIG_TAB_MARAKA)
    val karakasTabTitle = stringResource(StringKeyDosha.DRIG_TAB_KARAKAS)

    val tabs = listOf(
        overviewTabTitle,
        periodsTabTitle,
        marakaTabTitle,
        karakasTabTitle
    )

    Column(modifier = modifier.fillMaxSize()) {
        // Tabs
        JyotishTabRow(
            tabs = tabs.mapIndexed { index, title ->
                TabItem(
                    title = title,
                    accentColor = if (selectedTab == index) AppTheme.AccentPrimary else Color.Unspecified
                )
            },
            selectedIndex = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.padding(
                horizontal = com.jyotish.sakha.ui.theme.JyotishTokens.ScreenPadding,
                vertical = com.jyotish.sakha.ui.theme.JyotishTokens.SpaceXS
            )
        )

        // Tab Content
        when (selectedTab) {
            0 -> OverviewTab(analysis, language, asOf, currentDasha)
            1 -> DashaPeriodTab(analysis, language, currentDasha, asOf)
            2 -> MarakaAnalysisTab(analysis, language)
            3 -> SthiraKarakasTab(analysis, language)
        }
    }
}

@Composable
private fun OverviewTab(
    analysis: DrigDashaAnalysis,
    language: Language,
    asOf: LocalDateTime,
    currentDasha: DrigDashaPeriod?
) {
    val dateFormatter = remember(language) { drigLongDateFormatter(language) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(JyotishTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Longevity Card
        item {
            LongevityCard(analysis.longevitySpan)
        }

        // Current Period Card
        currentDasha?.let { activePeriod ->
            item {
                CurrentPeriodCard(
                    period = activePeriod,
                    language = language,
                    dateFormatter = dateFormatter,
                    asOf = asOf
                )
            }
        }

        // Key Signs Card
        item {
            KeySignsCard(
                brahmaSign = analysis.brahmaSign,
                rudraSign = analysis.rudraSign,
                maheshwaraSign = analysis.maheshwaraSign,
                language = language
            )
        }

        // Interpretation
        item {
            KitCard(
                modifier = Modifier.fillMaxWidth(),
                padding = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(JyotishTokens.ScreenPadding)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = AppTheme.AccentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(StringKeyDosha.UI_INTERPRETATION),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(
                            com.jyotish.sakha.core.common.StringKeyDosha.DRIG_RUDRA_SIGN_DESC,
                            analysis.longevitySpan.displayName
                        ) + " (${analysis.longevitySpan.minYears}-${analysis.longevitySpan.maxYears} " + stringResource(com.jyotish.sakha.core.common.StringKeyDosha.DRIG_YEARS) + "). " +
                                stringResource(com.jyotish.sakha.core.common.StringKeyDosha.DRIG_CURRENT_DASHA) + " is ruled by ${currentDasha?.signLord?.getLocalizedName(language) ?: stringResource(com.jyotish.sakha.core.common.StringKeyMatch.MISC_UNKNOWN)}, " +
                                stringResource(com.jyotish.sakha.core.common.StringKeyUICommon.FOR) + " ${currentDasha?.interpretation ?: stringResource(com.jyotish.sakha.core.common.StringKeyAnalysis.DASHA_KW_GENERAL)}.",
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun LongevityCard(
    longevitySpan: AyurSpan
) {
    val spanColor = when (longevitySpan) {
        AyurSpan.BALA_ARISHTA -> AppTheme.ErrorColor
        AyurSpan.ALPAYU -> AppTheme.WarningColor
        AyurSpan.MADHYAYU -> AppTheme.AccentGold
        AyurSpan.PURNAYU -> AppTheme.SuccessColor
    }

    KitCard(
        modifier = Modifier
            .fillMaxWidth(),
        background = spanColor.copy(alpha = 0.05f),
        border = spanColor.copy(alpha = 0.2f),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(JyotishTokens.CardPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                spanColor.copy(alpha = 0.3f),
                                spanColor.copy(alpha = 0.1f)
                            )
                        )
                    )
                    .border(2.dp, spanColor.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.HealthAndSafety,
                    contentDescription = null,
                    tint = spanColor,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(StringKeyDosha.DRIG_LONGEVITY_CLASSIFICATION),
                style = JyotishTypeScale.Eyebrow,
                color = AppTheme.TextMuted,
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = longevitySpan.name.replace("_", " "),
                style = JyotishTypeScale.SectionTitle,
                color = spanColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${longevitySpan.minYears}-${longevitySpan.maxYears} " + stringResource(StringKeyDosha.DRIG_YEARS),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = longevitySpan.description,
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CurrentPeriodCard(
    period: DrigDashaPeriod,
    language: Language,
    dateFormatter: DateTimeFormatter,
    asOf: LocalDateTime
) {
    val total = ChronoUnit.DAYS.between(period.startDate, period.endDate).toFloat()
    val elapsed = ChronoUnit.DAYS.between(period.startDate, asOf).toFloat()
    val level = DashaLevel(
        label = stringResource(StringKey.DASHA_CURRENT_PERIOD),
        name = period.sign.getLocalizedName(language),
        range = "${period.startDate.format(dateFormatter)} - ${period.endDate.format(dateFormatter)}",
        progress = if (total > 0f) (elapsed / total).coerceIn(0f, 1f) else 0f
    )
    Column(verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceMD)) {
        DashaNowCard(levels = listOf(level), modifier = Modifier.fillMaxWidth())
        CurrentPeriodDetails(period, language, dateFormatter, asOf)
    }
}

@Composable
private fun CurrentPeriodDetails(
    period: DrigDashaPeriod,
    language: Language,
    dateFormatter: DateTimeFormatter,
    asOf: LocalDateTime
) {
    val now = asOf
    val totalDays = ChronoUnit.DAYS.between(period.startDate, period.endDate).toFloat()
    val elapsedDays = ChronoUnit.DAYS.between(period.startDate, now).toFloat()
    val progress = (elapsedDays / totalDays).coerceIn(0f, 1f)

    val signColor = getSignColor(period.sign)

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(JyotishTokens.ScreenPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f, fill = false), 
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                            .background(signColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = period.sign.getLocalizedName(language).take(2),
                            style = JyotishTypeScale.RowTitle,
                            color = signColor
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = stringResource(StringKeyDosha.DRIG_CURRENT_DASHA),
                            style = JyotishTypeScale.Meta,
                            color = AppTheme.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = period.sign.getLocalizedName(language),
                            style = JyotishTypeScale.SectionTitle,
                            color = AppTheme.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Period Badge
                Surface(
                    shape = RoundedCornerShape(JyotishTokens.ChipCornerRadius),
                    color = if (period.isMarakaPeriod)
                        AppTheme.WarningColor.copy(alpha = 0.15f)
                    else
                        AppTheme.SuccessColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = if (period.isMarakaPeriod)
                            stringResource(StringKeyDosha.DRIG_MARAKA)
                        else
                            stringResource(StringKeyDosha.DRIG_NORMAL),
                        style = JyotishTypeScale.StatusLabel,
                        color = if (period.isMarakaPeriod)
                            AppTheme.WarningColor
                        else
                            AppTheme.SuccessColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = period.startDate.format(dateFormatter),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
                Text(
                    text = "${period.durationYears} " + stringResource(StringKeyDosha.DRIG_YEARS),
                    style = JyotishTypeScale.StatusLabel,
                    color = signColor
                )
                Text(
                    text = period.endDate.format(dateFormatter),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress Bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius)),
                color = signColor,
                trackColor = AppTheme.DividerColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Remaining time
            val remainingDays = ChronoUnit.DAYS.between(now, period.endDate)
            val remainingYears = remainingDays / 365
            val remainingMonths = (remainingDays % 365) / 30

            Text(
                text = if (remainingYears > 0)
                    stringResource(StringKeyDosha.DRIG_YEARS_REMAINING, remainingYears, remainingMonths)
                else
                    stringResource(StringKeyDosha.DRIG_MONTHS_REMAINING, remainingMonths),
                style = JyotishTypeScale.BodyCompact,
                color = AppTheme.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun resolveZoneId(timezone: String?): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}

@Composable
private fun KeySignsCard(
    brahmaSign: ZodiacSign,
    rudraSign: ZodiacSign,
    maheshwaraSign: ZodiacSign,
    language: Language
) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(StringKeyDosha.DRIG_TRIMURTI_SIGNS),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TrimurtiSignItem(
                    title = stringResource(StringKeyDosha.DRIG_BRAHMA),
                    sign = brahmaSign,
                    language = language,
                    icon = Icons.Outlined.AutoAwesome,
                    color = AppTheme.AccentGold,
                    description = stringResource(StringKeyDosha.DRIG_BRAHMA_DESC)
                )
                TrimurtiSignItem(
                    title = stringResource(StringKeyDosha.DRIG_RUDRA),
                    sign = rudraSign,
                    language = language,
                    icon = Icons.Outlined.Warning,
                    color = AppTheme.WarningColor,
                    description = stringResource(StringKeyDosha.DRIG_RUDRA_DESC)
                )
                TrimurtiSignItem(
                    title = stringResource(StringKeyDosha.DRIG_MAHESHWARA),
                    sign = maheshwaraSign,
                    language = language,
                    icon = Icons.Outlined.SelfImprovement,
                    color = AppTheme.LifeAreaSpiritual,
                    description = stringResource(StringKeyDosha.DRIG_MAHESHWARA_DESC)
                )
            }
        }
    }
}

@Composable
private fun TrimurtiSignItem(
    title: String,
    sign: ZodiacSign,
    language: Language,
    icon: ImageVector,
    color: Color,
    description: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(100.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            style = JyotishTypeScale.StatusLabel,
            color = color
        )

        Text(
            text = sign.getLocalizedName(language),
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary
        )

        Text(
            text = description,
            style = JyotishTypeScale.BodyCompact,
            color = AppTheme.TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DashaPeriodTab(
    analysis: DrigDashaAnalysis,
    language: Language,
    currentDasha: DrigDashaPeriod?,
    asOf: LocalDateTime
) {
    val dateFormatter = remember(language) { drigMonthYearFormatter(language) }
    var expandedIndex by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(JyotishTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "drig_chords") {
            DashaDrigChords(periods = analysis.drigDashaSequence, asOf = asOf)
        }

        item {
            Text(
                text = stringResource(StringKeyDosha.DRIG_DASHA_SEQUENCE),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        itemsIndexed(analysis.drigDashaSequence) { index, period ->
            DashaPeriodCard(
                period = period,
                language = language,
                dateFormatter = dateFormatter,
                isExpanded = expandedIndex == index,
                isCurrentPeriod = period == currentDasha,
                onExpandClick = {
                    expandedIndex = if (expandedIndex == index) null else index
                }
            )
        }
    }
}

@Composable
private fun DashaPeriodCard(
    period: DrigDashaPeriod,
    language: Language,
    dateFormatter: DateTimeFormatter,
    isExpanded: Boolean,
    isCurrentPeriod: Boolean,
    onExpandClick: () -> Unit
) {
    val signColor = getSignColor(period.sign)
    val borderColor = if (isCurrentPeriod)
        AppTheme.AccentPrimary
    else
        Color.Transparent

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isCurrentPeriod) 2.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius)
            )
            .clickable { onExpandClick() },
        shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
        color = if (isCurrentPeriod)
            AppTheme.AccentPrimary.copy(alpha = 0.05f)
        else
            AppTheme.CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                        .background(signColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = period.sign.getLocalizedName(language).take(2),
                        style = JyotishTypeScale.RowTitle,
                        color = signColor
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = period.sign.getLocalizedName(language),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )

                        if (isCurrentPeriod) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
                                color = AppTheme.AccentPrimary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = displayCaps(stringResource(StringKeyDosha.UI_CURRENT)),
                                    style = JyotishTypeScale.MonoStandfirst.caps(),
                                    color = AppTheme.AccentPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Text(
                        text = "${period.startDate.format(dateFormatter)} - ${period.endDate.format(dateFormatter)}",
                        style = JyotishTypeScale.BodyCompact,
                        color = AppTheme.TextMuted
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (period.isMarakaPeriod) {
                        Surface(
                            shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius),
                            color = AppTheme.WarningColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = displayCaps(stringResource(StringKeyDosha.DRIG_MARAKA)),
                                style = JyotishTypeScale.MonoStandfirst.caps(),
                                color = AppTheme.WarningColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Text(
                        text = "${period.durationYears}y",
                        style = JyotishTypeScale.StatusLabel,
                        color = signColor
                    )

                    Icon(
                        imageVector = if (isExpanded)
                            Icons.Default.KeyboardArrowUp
                        else
                            Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) 
                            stringResource(com.jyotish.sakha.core.common.StringKeyMatch.MISC_COLLAPSE) 
                        else 
                            stringResource(com.jyotish.sakha.core.common.StringKeyMatch.MISC_EXPAND),
                        tint = AppTheme.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Expanded content - Antardashas
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    HorizontalDivider(color = AppTheme.DividerColor)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(StringKeyDosha.DRIG_ANTARDASHAS),
                        style = JyotishTypeScale.StatusLabel,
                        color = AppTheme.TextMuted
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    period.criticalSubPeriods.forEach { antardasha ->
                        AntardashaRow(antardasha, language)
                    }
                }
            }
        }
    }
}

@Composable
private fun AntardashaRow(
    antardasha: DrigAntardasha,
    language: Language
) {
    val dateFormatter = remember(language) { drigShortDateFormatter(language) }
    val signColor = getSignColor(antardasha.sign)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(signColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = antardasha.sign.getLocalizedName(language).take(1),
                style = JyotishTypeScale.StatusLabel,
                color = signColor
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = antardasha.sign.getLocalizedName(language),
            style = JyotishTypeScale.Meta,
            color = AppTheme.TextSecondary,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = "${antardasha.startDate.format(dateFormatter)} - ${antardasha.endDate.format(dateFormatter)}",
            style = JyotishTypeScale.Meta,
            color = AppTheme.TextMuted
        )
    }
}

@Composable
private fun MarakaAnalysisTab(
    analysis: DrigDashaAnalysis,
    language: Language
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(com.jyotish.sakha.ui.theme.JyotishTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            KitCard(
                modifier = Modifier.fillMaxWidth(),
                background = AppTheme.WarningColor.copy(alpha = 0.1f),
                border = AppTheme.WarningColor.copy(alpha = 0.2f),
                padding = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Warning,
                        contentDescription = null,
                        tint = AppTheme.WarningColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(StringKeyDosha.DRIG_MARAKA_ANALYSIS_TITLE),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                        Text(
                            text = stringResource(StringKeyDosha.DRIG_MARAKA_ANALYSIS_DESC),
                            style = JyotishTypeScale.BodyCompact,
                            color = AppTheme.TextSecondary
                        )
                    }
                }
            }
        }

        // Maraka Periods
        val marakaPeriods = analysis.drigDashaSequence.filter { it.isMarakaPeriod }
        if (marakaPeriods.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius),
                    color = AppTheme.CardBackground,
                    border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.JyotishTokens.BorderWidth, AppTheme.BorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(JyotishTokens.CardPadding),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = AppTheme.SuccessColor,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(StringKeyDosha.DRIG_NO_MARAKA_DETECTED),
                            style = JyotishTypeScale.Body,
                            color = AppTheme.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(marakaPeriods) { period ->
                MarakaPeriodCard(period, language)
            }
        }

        // Rudra Sign Analysis
        item {
            KitCard(
                modifier = Modifier.fillMaxWidth(),
                padding = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(com.jyotish.sakha.ui.theme.JyotishTokens.ScreenPadding)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HealthAndSafety,
                            contentDescription = null,
                            tint = AppTheme.WarningColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(StringKeyDosha.DRIG_RUDRA_SIGN_ANALYSIS),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(
                            StringKeyDosha.DRIG_RUDRA_SIGN_DESC,
                            analysis.rudraSign.getLocalizedName(language)
                        ),
                        style = JyotishTypeScale.Body,
                        color = AppTheme.TextSecondary,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MarakaPeriodCard(
    period: DrigDashaPeriod,
    language: Language
) {
    val dateFormatter = remember(language) { drigMonthYearFormatter(language) }

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius))
                    .background(AppTheme.WarningColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = AppTheme.WarningColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = period.sign.getLocalizedName(language),
                    style = JyotishTypeScale.StatusLabel,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = "${period.startDate.format(dateFormatter)} - ${period.endDate.format(dateFormatter)}",
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextMuted
                )
            }

            Text(
                text = "${period.durationYears} years",
                style = JyotishTypeScale.StatusLabel,
                color = AppTheme.WarningColor
            )
        }
    }
}

@Composable
private fun SthiraKarakasTab(
    analysis: DrigDashaAnalysis,
    language: Language
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(com.jyotish.sakha.ui.theme.JyotishTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            KitCard(
                modifier = Modifier.fillMaxWidth(),
                background = AppTheme.AccentPrimary.copy(alpha = 0.1f),
                border = AppTheme.AccentPrimary.copy(alpha = 0.2f),
                padding = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stars,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(StringKeyDosha.DRIG_STHIRA_KARAKAS_TITLE),
                            style = JyotishTypeScale.RowTitle,
                            color = AppTheme.TextPrimary
                        )
                        Text(
                            text = stringResource(StringKeyDosha.DRIG_STHIRA_KARAKAS_DESC),
                            style = JyotishTypeScale.BodyCompact,
                            color = AppTheme.TextSecondary
                        )
                    }
                }
            }
        }

        items(analysis.sthiraKarakas) { karakaInfo ->
            SthiraKarakaCard(karakaInfo, language)
        }
    }
}

@Composable
private fun SthiraKarakaCard(
    karakaInfo: SthiraKarakaInfo,
    language: Language
) {
    val signColor = getSignColor(karakaInfo.position.sign)

    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius))
                    .background(signColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = karakaInfo.position.sign.getLocalizedName(language).take(2),
                    style = JyotishTypeScale.StatusLabel,
                    color = signColor
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = karakaInfo.sthiraKaraka.name.replace("_", " "),
                    style = JyotishTypeScale.StatusLabel,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = "${karakaInfo.position.sign.getLocalizedName(language)} (${karakaInfo.position.planet.displayName})",
                    style = JyotishTypeScale.Body,
                    color = AppTheme.TextSecondary
                )
                Text(
                    text = karakaInfo.sthiraKaraka.signification,
                    style = JyotishTypeScale.BodyCompact,
                    color = signColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun LoadingStateDD(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CalculatingState(label = stringResource(StringKeyDosha.DRIG_CALCULATING))
    }
}

@Composable
private fun ErrorStateDD(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        JyotishEmptyState(
            title = stringResource(StringKeyDosha.ERROR_CALCULATION),
            subtitle = message,
            icon = Icons.Outlined.Error
        )
    }
}

@Composable
private fun getSignColor(sign: ZodiacSign): Color {
    return when (sign.element) {
        "Fire" -> AppTheme.PlanetMars
        "Earth" -> AppTheme.PlanetMercury
        "Air" -> AppTheme.PlanetVenus
        "Water" -> AppTheme.PlanetMoon
        else -> AppTheme.PlanetMars
    }
}



