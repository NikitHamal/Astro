package com.jyotish.sakha.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.ripple
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.common.DateSystem
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalDateSystem
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.YoginiDashaCalculator
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.viewmodel.YoginiDashaUiState
import com.jyotish.sakha.ui.viewmodel.YoginiDashaViewModel
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private data class YoginiActivePeriod(
    val mahadasha: YoginiDashaCalculator.YoginiMahadasha?,
    val antardasha: YoginiDashaCalculator.YoginiAntardasha?
)

@Composable
private fun rememberZonedDate(
    zoneId: ZoneId,
    refreshMs: Long = 60_000L
): LocalDate {
    val today by produceState(initialValue = LocalDate.now(zoneId), key1 = zoneId) {
        while (true) {
            value = LocalDate.now(zoneId)
            delay(refreshMs)
        }
    }
    return today
}

private fun resolveActiveYoginiPeriod(
    result: YoginiDashaCalculator.YoginiDashaResult,
    asOfDate: LocalDate
): YoginiActivePeriod {
    val currentMahadasha = result.mahadashas.find { it.isActiveOn(asOfDate) }
    val currentAntardasha = currentMahadasha?.getAntardashaOn(asOfDate)
    return YoginiActivePeriod(
        mahadasha = currentMahadasha,
        antardasha = currentAntardasha
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YoginiDashaScreen(
    chart: VedicChart?,
    onBack: () -> Unit,
    viewModel: YoginiDashaViewModel = hiltViewModel()
) {
    val language = LocalLanguage.current
    val zoneId = remember(chart?.birthData?.timezone) { resolveZoneId(chart?.birthData?.timezone) }
    val asOfDate = rememberZonedDate(zoneId)

    val chartKey = remember(chart) {
        chart?.generateUniqueKey()
    }

    LaunchedEffect(chartKey, language) {
        viewModel.loadYoginiDasha(chart, language)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activePeriod = remember(uiState, asOfDate) {
        (uiState as? YoginiDashaUiState.Success)?.result?.let { result ->
            resolveActiveYoginiPeriod(result, asOfDate)
        }
    }

    val currentPeriodInfo = remember(uiState, language, activePeriod) {
        extractCurrentYoginiPeriodInfo(uiState, language, activePeriod)
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            YoginiDashaTopBar(
                chartName = chart?.birthData?.name ?: stringResource(StringKeyMatch.MISC_UNKNOWN),
                currentPeriodInfo = currentPeriodInfo,
                onBack = onBack
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(AppTheme.ScreenBackground)
        ) {
            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith
                            fadeOut(animationSpec = tween(200))
                },
                label = "YoginiDashaStateTransition",
                contentKey = { state -> state::class.simpleName }
            ) { state ->
                when (state) {
                    is YoginiDashaUiState.Loading -> {
                        YoginiDashaLoadingContent()
                    }
                    is YoginiDashaUiState.Success -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            YoginiDashaTabRow(
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it }
                            )
                            when (selectedTab) {
                                0 -> CurrentYoginiTab(
                                    result = state.result,
                                    asOfDate = asOfDate,
                                    activePeriod = activePeriod
                                )
                                1 -> TimelineYoginiTab(
                                    result = state.result,
                                    asOfDate = asOfDate,
                                    activePeriod = activePeriod
                                )
                                2 -> DetailsYoginiTab(result = state.result)
                            }
                        }
                    }
                    is YoginiDashaUiState.Error -> {
                        YoginiDashaErrorContent(
                            message = state.message,
                            onRetry = { viewModel.loadYoginiDasha(chart) }
                        )
                    }
                    is YoginiDashaUiState.Idle -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(paddingValues),
                            contentAlignment = Alignment.Center
                        ) {
                            NeoVedicEmptyState(
                                title = stringResource(StringKeyDosha.YOGINI_DASHA_TITLE),
                                subtitle = stringResource(StringKey.NO_PROFILE_MESSAGE),
                                icon = Icons.Outlined.Timeline
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun VedicChart.generateUniqueKey(): String {
    return buildString {
        append(birthData.dateTime.toString())
        append("|")
        append(String.format("%.6f", birthData.latitude))
        append("|")
        append(String.format("%.6f", birthData.longitude))
    }
}

private data class CurrentYoginiPeriodInfo(
    val mahadasha: String?,
    val antardasha: String?,
    val isLoading: Boolean,
    val hasError: Boolean
)

private fun extractCurrentYoginiPeriodInfo(
    uiState: YoginiDashaUiState,
    language: Language,
    activePeriod: YoginiActivePeriod?
): CurrentYoginiPeriodInfo {
    return when (uiState) {
        is YoginiDashaUiState.Success -> {
            val md = activePeriod?.mahadasha ?: uiState.result.currentMahadasha
            val ad = activePeriod?.antardasha ?: uiState.result.currentAntardasha
            CurrentYoginiPeriodInfo(
                mahadasha = md?.yogini?.getLocalizedName(language),
                antardasha = ad?.yogini?.getLocalizedName(language),
                isLoading = false,
                hasError = false
            )
        }
        is YoginiDashaUiState.Loading -> CurrentYoginiPeriodInfo(null, null, true, false)
        is YoginiDashaUiState.Error -> CurrentYoginiPeriodInfo(null, null, false, true)
        is YoginiDashaUiState.Idle -> CurrentYoginiPeriodInfo(null, null, false, false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YoginiDashaTopBar(
    chartName: String,
    currentPeriodInfo: CurrentYoginiPeriodInfo,
    onBack: () -> Unit
) {
    NeoVedicPageHeader(
        title = stringResource(StringKeyDosha.YOGINI_DASHA_TITLE),
        subtitle = chartName,
        onBack = onBack,
    )
}

@Composable
private fun YoginiDashaTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        TabItem(title = stringResource(StringKeyDosha.SCREEN_ABOUT)),
        TabItem(title = stringResource(StringKeyDosha.SCREEN_TIMELINE)),
        TabItem(title = stringResource(StringKeyDosha.SCREEN_INTERPRETATION))
    )

    ModernPillTabRow(
        tabs = tabs,
        selectedIndex = selectedTab,
        onTabSelected = onTabSelected,
        modifier = Modifier.padding(
            horizontal = com.jyotish.sakha.ui.theme.NeoVedicTokens.ScreenPadding,
            vertical = com.jyotish.sakha.ui.theme.NeoVedicTokens.SpaceXS
        )
    )
}

@Composable
private fun CurrentYoginiTab(
    result: YoginiDashaCalculator.YoginiDashaResult,
    asOfDate: LocalDate,
    activePeriod: YoginiActivePeriod?
) {
    val language = LocalLanguage.current
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = com.jyotish.sakha.ui.theme.NeoVedicTokens.ScreenPadding,
            vertical = com.jyotish.sakha.ui.theme.NeoVedicTokens.ScreenPadding
        ),
        verticalArrangement = Arrangement.spacedBy(com.jyotish.sakha.ui.theme.NeoVedicTokens.SpaceMD)
    ) {
        item(key = "current_period") {
            CurrentYoginiPeriodCard(
                asOfDate = asOfDate,
                activePeriod = activePeriod
            )
        }

        item(key = "birth_balance") {
            BirthBalanceCard(balance = result.balanceAtBirth, language = language)
        }

        item(key = "applicability") {
            ApplicabilityCard(applicability = result.applicability, language = language)
        }

        item(key = "yogini_sequence") {
            YoginiSequenceCard(startingYogini = result.startingYogini, language = language)
        }

        item(key = "about_yogini") {
            AboutYoginiDashaCard()
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(com.jyotish.sakha.ui.theme.NeoVedicTokens.SpaceLG))
        }
    }
}

@Composable
private fun TimelineYoginiTab(
    result: YoginiDashaCalculator.YoginiDashaResult,
    asOfDate: LocalDate,
    activePeriod: YoginiActivePeriod?
) {
    val language = LocalLanguage.current
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = com.jyotish.sakha.ui.theme.NeoVedicTokens.ScreenPadding,
            vertical = com.jyotish.sakha.ui.theme.NeoVedicTokens.ScreenPadding
        ),
        verticalArrangement = Arrangement.spacedBy(com.jyotish.sakha.ui.theme.NeoVedicTokens.SpaceMD)
    ) {
        item(key = "timeline_header") {
            TimelineHeaderCard(result = result, language = language)
        }

        items(
            items = result.mahadashas,
            key = { mahadasha -> "${mahadasha.yogini.ordinal}_${mahadasha.startDate.toEpochDay()}" }
        ) { mahadasha ->
            YoginiMahadashaCard(
                mahadasha = mahadasha,
                isCurrent = mahadasha == activePeriod?.mahadasha,
                currentAntardasha = if (mahadasha == activePeriod?.mahadasha) activePeriod.antardasha else null,
                language = language,
                asOfDate = asOfDate
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(com.jyotish.sakha.ui.theme.NeoVedicTokens.SpaceLG))
        }
    }
}

@Composable
private fun DetailsYoginiTab(result: YoginiDashaCalculator.YoginiDashaResult) {
    val language = LocalLanguage.current
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = com.jyotish.sakha.ui.theme.NeoVedicTokens.ScreenPadding,
            vertical = com.jyotish.sakha.ui.theme.NeoVedicTokens.ScreenPadding
        ),
        verticalArrangement = Arrangement.spacedBy(com.jyotish.sakha.ui.theme.NeoVedicTokens.SpaceMD)
    ) {
        items(
            items = YoginiDashaCalculator.Yogini.entries,
            key = { it.ordinal }
        ) { yogini ->
            YoginiDetailCard(yogini = yogini, language = language)
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(com.jyotish.sakha.ui.theme.NeoVedicTokens.SpaceLG))
        }
    }
}

@Composable
private fun CurrentYoginiPeriodCard(
    asOfDate: LocalDate,
    activePeriod: YoginiActivePeriod?
) {
    val language = LocalLanguage.current
    val currentMahadasha = activePeriod?.mahadasha
    val currentAntardasha = activePeriod?.antardasha

    Surface(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        color = AppTheme.CardBackground,
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(NeoVedicTokens.ScreenPadding)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(AppTheme.AccentGold.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timeline,
                        contentDescription = null,
                        tint = AppTheme.AccentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(StringKeyDosha.YOGINI_DASHA_CURRENT),
                        fontFamily = CinzelDecorativeFamily,
                        fontSize = NeoVedicFontSizes.S17,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(StringKey.DASHA_CURRENT_PERIOD),
                        fontFamily = PoppinsFontFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        color = AppTheme.TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (currentMahadasha != null) {
                // Mahadasha Level
                ActiveYoginiLevelRow(
                    label = stringResource(StringKey.DASHA_MAHADASHA),
                    yogini = currentMahadasha.yogini,
                    dateRange = "${currentMahadasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} - ${currentMahadasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)}",
                    progress = currentMahadasha.getProgressPercent(asOfDate).toFloat() / 100f,
                    color = AppTheme.AccentPrimary,
                    language = language
                )

                // Antardasha Level
                currentAntardasha?.let { ad ->
                    ActiveYoginiLevelRow(
                        label = stringResource(StringKeyDosha.YOGINI_DASHA_ANTARDASHA),
                        yogini = ad.yogini,
                        dateRange = "${ad.startDate.formatLocalized(DateFormat.DAY_MONTH)} - ${ad.endDate.formatLocalized(DateFormat.DAY_MONTH)}",
                        progress = ad.getProgressPercent(asOfDate).toFloat() / 100f,
                        color = AppTheme.AccentTeal,
                        language = language
                    )
                }
                
                HorizontalDivider(
                    color = AppTheme.DividerColor,
                    modifier = Modifier.padding(vertical = 18.dp)
                )

                CurrentYoginiEffects(
                    mahadasha = currentMahadasha,
                    antardasha = currentAntardasha
                )
            } else {
                 Text(
                    text = stringResource(StringKeyMatch.DASHA_NO_CURRENT_PERIOD),
                    color = AppTheme.TextMuted,
                    fontSize = NeoVedicFontSizes.S14,
                    fontFamily = PoppinsFontFamily,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveYoginiLevelRow(
    label: String,
    yogini: YoginiDashaCalculator.Yogini,
    dateRange: String,
    progress: Float,
    color: Color,
    language: Language
) {
    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = label.uppercase(),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S12,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextSecondary,
                letterSpacing = 1.sp,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = yogini.getLocalizedName(language),
                fontFamily = PoppinsFontFamily,
                fontSize = NeoVedicFontSizes.S14,
                color = AppTheme.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)),
                color = color,
                trackColor = AppTheme.DividerColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = dateRange,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S12,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun CurrentYoginiEffects(
    mahadasha: YoginiDashaCalculator.YoginiMahadasha,
    antardasha: YoginiDashaCalculator.YoginiAntardasha?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.CardCornerRadius),
        color = AppTheme.CardBackgroundElevated
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Star,
                    contentDescription = null,
                    tint = AppTheme.AccentGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(StringKeyDosha.YOGINI_GENERAL_EFFECTS),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.AccentGold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = mahadasha.interpretation.generalEffects,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                color = AppTheme.TextPrimary,
                lineHeight = 20.sp
            )

            if (antardasha != null) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = AppTheme.DividerColor)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = antardasha.interpretation,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextSecondary,
                    lineHeight = 18.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        }
    }
}

@Composable
private fun BirthBalanceCard(
    balance: YoginiDashaCalculator.BalanceAtBirth,
    language: Language
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        color = AppTheme.CardBackground,
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(AppTheme.AccentTeal.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Timeline,
                        contentDescription = null,
                        tint = AppTheme.AccentTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(StringKeyDosha.YOGINI_DASHA_BALANCE),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InfoItem(
                    label = stringResource(StringKeyDosha.YOGINI_DASHA_CURRENT),
                    value = balance.yogini.getLocalizedName(language),
                    color = getYoginiColor(balance.yogini)
                )
                InfoItem(
                    label = stringResource(StringKey.DASHA_DURATION),
                    value = formatYearsLocalized(balance.totalYears, language),
                    color = AppTheme.TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InfoItem(
                    label = stringResource(StringKeyDosha.YOGINI_DASHA_BALANCE),
                    value = "${formatNumber(balance.balanceDays.toInt(), language)} ${stringResource(StringKey.DAYS)}",
                    color = AppTheme.AccentTeal
                )
                InfoItem(
                    label = stringResource(StringKey.DASHA_PROGRESS),
                    value = String.format("%.1f", (balance.elapsed / balance.totalYears) * 100) + stringResource(StringKeyUIExtra.PERCENT),
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun ApplicabilityCard(
    applicability: YoginiDashaCalculator.Applicability,
    language: Language
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        color = if (applicability.isRecommended) {
            AppTheme.SuccessColor.copy(alpha = 0.08f)
        } else {
            AppTheme.InfoColor.copy(alpha = 0.08f)
        }
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = if (applicability.isRecommended) AppTheme.SuccessColor else AppTheme.InfoColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(StringKeyDosha.YOGINI_DASHA_APPLICABILITY),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (applicability.isRecommended) {
                Text(
                    text = stringResource(StringKeyDosha.YOGINI_DASHA_RECOMMENDED),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.SuccessColor
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            applicability.reasons.forEach { reason ->
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = stringResource(StringKeyUIExtra.BULLET),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextSecondary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = reason,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        color = AppTheme.TextSecondary,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(StringKeyMatch.MUHURTA_SCORE) + stringResource(StringKeyUIExtra.COLON_SPACE) + String.format("%.0f", applicability.applicabilityScore * 100) + stringResource(StringKeyUIExtra.PERCENT),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                fontWeight = FontWeight.Medium,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun YoginiSequenceCard(
    startingYogini: YoginiDashaCalculator.Yogini,
    language: Language
) {
    val sequence = YoginiDashaCalculator.getYoginiSequence(startingYogini)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        color = AppTheme.CardBackground,
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = stringResource(StringKeyDosha.YOGINI_DASHA_SEQUENCE),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            sequence.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    row.forEach { yogini ->
                        YoginiSequenceItem(yogini = yogini, language = language)
                    }
                    if (row.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun RowScope.YoginiSequenceItem(
    yogini: YoginiDashaCalculator.Yogini,
    language: Language
) {
    Surface(
        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        color = AppTheme.CardBackgroundElevated
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(getYoginiColor(yogini).copy(alpha = 0.15f), CircleShape)
                    .border(1.dp, getYoginiColor(yogini).copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = yogini.planet.localizedAbbr(),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    fontWeight = FontWeight.Bold,
                    color = getYoginiColor(yogini)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = yogini.getLocalizedName(language),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = formatYearsLocalized(yogini.years, language),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

@Composable
private fun TimelineHeaderCard(
    result: YoginiDashaCalculator.YoginiDashaResult,
    language: Language
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        color = AppTheme.CardBackground,
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(AppTheme.AccentGold.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Timeline,
                        contentDescription = null,
                        tint = AppTheme.AccentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(StringKeyDosha.YOGINI_DASHA_TIMELINE),
                        fontSize = NeoVedicFontSizes.S16,
                        fontWeight = FontWeight.Bold,
                        fontFamily = CinzelDecorativeFamily,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = "${result.mahadashas.size} ${stringResource(StringKey.DASHA_PERIOD)}",
                        fontSize = NeoVedicFontSizes.S12,
                        fontFamily = PoppinsFontFamily,
                        color = AppTheme.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun YoginiMahadashaCard(
    mahadasha: YoginiDashaCalculator.YoginiMahadasha,
    isCurrent: Boolean,
    currentAntardasha: YoginiDashaCalculator.YoginiAntardasha?,
    language: Language,
    asOfDate: LocalDate
) {
    var isExpanded by rememberSaveable { mutableStateOf(isCurrent) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "expand_rotation"
    )

    val yoginiColor = getYoginiColor(mahadasha.yogini)

    // Timeline Item Container
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NeoVedicTokens.ScreenPadding),
        verticalAlignment = Alignment.Top
    ) {
        // Left Column: Connector Line & Dot
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 18.dp) // Align with card title top
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(AppTheme.ScreenBackground, CircleShape)
                    .border(2.dp, if (isCurrent) yoginiColor else AppTheme.BorderColor, CircleShape)
            )
            Spacer(
                modifier = Modifier
                    .width(2.dp)
                    .height(60.dp) // Dynamic height based on content would be better, but fixed is safe for now
                    .background(AppTheme.BorderColor.copy(alpha = 0.5f))
            )
        }

        Spacer(modifier = Modifier.width(NeoVedicTokens.SpaceMD))

        // Right Column: Card Content
        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = NeoVedicTokens.SpaceSM)
                .clip(RoundedCornerShape(NeoVedicTokens.CardCornerRadius))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = yoginiColor.copy(alpha = 0.3f))
                ) { isExpanded = !isExpanded },
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            color = if (isCurrent) {
                yoginiColor.copy(alpha = 0.05f) // Very subtle background
            } else {
                AppTheme.CardBackground
            },
            border = if (isCurrent) {
                androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.NeoVedicTokens.HairlineWidth, yoginiColor.copy(alpha = 0.3f))
            } else {
                androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
            }
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .animateContentSize(animationSpec = tween(durationMillis = 250))
            ) {
                // ... (Existing Card Content Logic) ...
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(yoginiColor.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mahadasha.yogini.planet.localizedAbbr(),
                                fontSize = NeoVedicFontSizes.S15,
                                fontWeight = FontWeight.Bold,
                                fontFamily = SpaceGroteskFamily,
                                color = yoginiColor
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = mahadasha.yogini.getLocalizedName(language),
                                    fontSize = NeoVedicFontSizes.S16,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = CinzelDecorativeFamily,
                                    color = AppTheme.TextPrimary
                                )
                                if (isCurrent) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
                                        color = yoginiColor.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = stringResource(StringKey.DASHA_ACTIVE).uppercase(),
                                            fontSize = NeoVedicFontSizes.S12,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = SpaceGroteskFamily,
                                            color = yoginiColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${mahadasha.startDate.formatLocalized(DateFormat.YEAR_ONLY)} - ${mahadasha.endDate.formatLocalized(DateFormat.YEAR_ONLY)}",
                                fontSize = NeoVedicFontSizes.S12,
                                color = AppTheme.TextMuted,
                                fontFamily = SpaceGroteskFamily
                            )
                        }
                    }

                    Icon(
                        Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = AppTheme.TextMuted,
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(rotation)
                    )
                }

                // Expanded Content
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(tween(250)) + fadeIn(tween(250)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                ) {
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        HorizontalDivider(color = AppTheme.DividerColor, modifier = Modifier.padding(bottom = 14.dp))
                        
                        // Antardashas List
                        mahadasha.antardashas.forEach { antardasha ->
                            YoginiAntardashaRow(
                                antardasha = antardasha,
                                isCurrent = antardasha == currentAntardasha,
                                language = language,
                                asOfDate = asOfDate
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YoginiAntardashaRow(
    antardasha: YoginiDashaCalculator.YoginiAntardasha,
    isCurrent: Boolean,
    language: Language,
    asOfDate: LocalDate
) {
    val yoginiColor = getYoginiColor(antardasha.yogini)
    val today = asOfDate
    val isPast = antardasha.endDate.isBefore(today)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isCurrent) yoginiColor.copy(alpha = 0.12f) else Color.Transparent,
                shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(
                        color = if (isPast) yoginiColor.copy(alpha = 0.4f) else yoginiColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = antardasha.yogini.planet.localizedAbbr(),
                    fontSize = NeoVedicFontSizes.S11,
                    fontWeight = FontWeight.Bold,
                    fontFamily = SpaceGroteskFamily,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = antardasha.yogini.getLocalizedName(language),
                        fontSize = NeoVedicFontSizes.S13,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = PoppinsFontFamily,
                        color = when {
                            isCurrent -> yoginiColor
                            isPast -> AppTheme.TextMuted
                            else -> AppTheme.TextPrimary
                        }
                    )
                    if (isCurrent) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = String.format("%.0f", antardasha.getProgressPercent(asOfDate)) + stringResource(StringKeyUIExtra.PERCENT),
                            fontSize = NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.Bold,
                            fontFamily = SpaceGroteskFamily,
                            color = yoginiColor.copy(alpha = 0.9f)
                        )
                    }
                }
                if (isCurrent) {
                    val remaining = formatRemainingDaysLocalized(antardasha.getRemainingDays(asOfDate), language)
                    if (remaining.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = remaining,
                            fontSize = NeoVedicFontSizes.S12,
                            color = AppTheme.AccentTeal,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${antardasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} \u2013 ${antardasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)}",
                fontSize = NeoVedicFontSizes.S13,
                fontFamily = SpaceGroteskFamily,
                color = AppTheme.TextMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = String.format("%.1f", antardasha.durationMonths) + " " + stringResource(StringKey.UNIT_MONTHS),
                fontSize = NeoVedicFontSizes.S12,
                fontFamily = SpaceGroteskFamily,
                color = AppTheme.TextMuted.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun YoginiDetailCard(
    yogini: YoginiDashaCalculator.Yogini,
    language: Language
) {
    var isExpanded by rememberSaveable(key = "yogini_detail_${yogini.ordinal}") { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "detail_rotation"
    )

    val yoginiColor = getYoginiColor(yogini)
    val natureColor = getNatureColor(yogini.nature)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NeoVedicTokens.CardCornerRadius))
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        color = AppTheme.CardBackground,
        border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .animateContentSize(animationSpec = tween(durationMillis = 250))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(yoginiColor.copy(alpha = 0.15f), CircleShape)
                            .border(2.dp, yoginiColor.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = yogini.planet.localizedAbbr(),
                            fontSize = NeoVedicFontSizes.S18,
                            fontWeight = FontWeight.Bold,
                            color = yoginiColor,
                            fontFamily = SpaceGroteskFamily
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = yogini.getLocalizedName(language),
                            fontSize = NeoVedicFontSizes.S16,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CinzelDecorativeFamily,
                            color = AppTheme.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatYearsLocalized(yogini.years, language),
                                fontSize = NeoVedicFontSizes.S12,
                                fontFamily = SpaceGroteskFamily,
                                color = AppTheme.TextMuted
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius),
                                color = natureColor.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = yogini.nature.getLocalizedName(language).uppercase(),
                                    fontSize = NeoVedicFontSizes.S12,
                                    fontWeight = FontWeight.Bold,
                                    color = natureColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontFamily = SpaceGroteskFamily,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    HorizontalDivider(color = AppTheme.DividerColor, modifier = Modifier.padding(bottom = 14.dp))

                    Text(
                        text = stringResource(StringKeyDosha.YOGINI_GENERAL_EFFECTS),
                        fontSize = NeoVedicFontSizes.S13,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.TextPrimary,
                        fontFamily = SpaceGroteskFamily
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = yogini.getDescription(language),
                        fontSize = NeoVedicFontSizes.S13,
                        color = AppTheme.TextSecondary,
                        lineHeight = 20.sp,
                        fontFamily = PoppinsFontFamily
                    )
                }
            }
        }
    }
}


@Composable
private fun EffectSection(title: String, text: String) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(
            text = title,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.AccentTeal
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = text,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
            color = AppTheme.TextSecondary,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun AboutYoginiDashaCard() {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "about_rotation"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple()
            ) { isExpanded = !isExpanded },
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        color = AppTheme.CardBackground
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .animateContentSize(animationSpec = tween(durationMillis = 250))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(AppTheme.InfoColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = AppTheme.InfoColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(StringKeyDosha.YOGINI_DASHA_ABOUT),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.TextPrimary
                    )
                }
                Icon(
                    Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(250)) + fadeIn(tween(250)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
            ) {
                Column(modifier = Modifier.padding(top = 18.dp)) {
                    Text(
                        text = stringResource(StringKeyDosha.YOGINI_DASHA_ABOUT_DESC),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                        color = AppTheme.TextSecondary,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoItem(label: String, value: String, color: Color) {
    Column {
        Text(
            text = label,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
            color = AppTheme.TextMuted,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun EmptyYoginiState() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
        color = AppTheme.CardBackgroundElevated
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(StringKey.DASHA_NO_ACTIVE_PERIOD),
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun YoginiDashaLoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                AppTheme.AccentPrimary.copy(alpha = 0.15f),
                                AppTheme.AccentPrimary.copy(alpha = 0.05f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(40.dp),
                    color = AppTheme.AccentPrimary,
                    strokeWidth = 3.dp
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(StringKey.DASHA_CALCULATING_TIMELINE),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(StringKey.DASHA_CALCULATING_DESC),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun YoginiDashaErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius))
                    .background(AppTheme.ErrorColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = AppTheme.ErrorColor
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(StringKey.DASHA_CALCULATION_FAILED),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppTheme.AccentPrimary
                ),
                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
            ) {
                Text(
                    text = stringResource(StringKey.BTN_TRY_AGAIN),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun YoginiDashaEmptyContent(onBack: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius))
                    .background(AppTheme.CardBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonOff,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = AppTheme.TextMuted
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(StringKey.DASHA_NO_CHART_SELECTED),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(StringKey.DASHA_NO_CHART_MESSAGE),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(32.dp))
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
            ) {
                Text(
                    text = stringResource(StringKey.BTN_GO_BACK),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun getYoginiColor(yogini: YoginiDashaCalculator.Yogini): Color {
    return AppTheme.getPlanetColor(yogini.planet)
}

@Composable
private fun getNatureColor(nature: YoginiDashaCalculator.YoginiNature): Color {
    return when (nature) {
        YoginiDashaCalculator.YoginiNature.HIGHLY_AUSPICIOUS -> AppTheme.SuccessColor
        YoginiDashaCalculator.YoginiNature.AUSPICIOUS -> com.jyotish.sakha.ui.theme.SuccessDark
        YoginiDashaCalculator.YoginiNature.MIXED -> AppTheme.InfoColor
        YoginiDashaCalculator.YoginiNature.CHALLENGING -> AppTheme.WarningColor
        YoginiDashaCalculator.YoginiNature.DIFFICULT -> AppTheme.ErrorColor
    }
}

private fun formatNumber(number: Int, language: Language): String {
    return when (language) {
        Language.ENGLISH -> number.toString()
        Language.NEPALI -> BikramSambatConverter.toNepaliNumerals(number)
    }
}

private fun formatYearsLocalized(years: Int, language: Language): String {
    return if (years == 1) {
        StringResources.get(StringKey.DURATION_YEAR_FMT, language)
    } else {
        StringResources.get(StringKey.DURATION_YEARS_FMT, language, formatNumber(years, language))
    }
}

private fun formatRemainingYearsLocalized(years: Double, language: Language): String {
    if (years <= 0) return ""
    val wholeYears = years.toInt()
    val remainingMonths = ((years - wholeYears) * 12).toInt()

    return when {
        wholeYears > 0 && remainingMonths > 0 -> 
            StringResources.get(StringKey.REMAINING_PERIOD_YEARS, language, formatNumber(wholeYears, language), formatNumber(remainingMonths, language))
        wholeYears > 0 -> 
            StringResources.get(StringKey.REMAINING_PERIOD_YEARS, language, formatNumber(wholeYears, language), "0").substringBefore(",") // Simplified
        remainingMonths > 0 -> 
            StringResources.get(StringKey.REMAINING_PERIOD_MONTHS, language, formatNumber(remainingMonths, language))
        else -> ""
    }
}

private fun formatRemainingDaysLocalized(days: Long, language: Language): String {
    if (days <= 0) return ""
    val months = days / 30
    val remainingDays = days % 30

    return when {
        months > 0 && remainingDays > 0 -> 
            StringResources.get(StringKey.REMAINING_PERIOD_MONTHS_DAYS, language, formatNumber(months.toInt(), language), formatNumber(remainingDays.toInt(), language))
        months > 0 -> 
            StringResources.get(StringKey.REMAINING_PERIOD_MONTHS, language, formatNumber(months.toInt(), language))
        else -> 
            StringResources.get(StringKey.REMAINING_PERIOD_DAYS, language, formatNumber(remainingDays.toInt(), language))
    }
}

private fun resolveZoneId(timezone: String?): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}





