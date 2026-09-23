package com.jyotish.sakha.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.KalachakraDashaCalculator
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import androidx.compose.foundation.layout.ColumnScope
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
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.viewmodel.KalachakraDashaUiState
import com.jyotish.sakha.ui.viewmodel.KalachakraDashaViewModel
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId

/**
 * Kalachakra Dasha Screen - Production-grade UI
 *
 * Displays the Kalachakra Dasha analysis including:
 * - Current Mahadasha and Antardasha
 * - Deha (Body) and Jeeva (Soul) analysis
 * - Complete timeline of all Mahadashas
 * - Health and spiritual predictions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KalachakraDashaScreen(
    chart: VedicChart?,
    onBack: () -> Unit,
    viewModel: KalachakraDashaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    val zoneId = remember(chart?.birthData?.timezone) { resolveZoneId(chart?.birthData?.timezone) }
    val asOfDate = rememberZonedDate(zoneId)

    val chartKey = remember(chart, language) {
        chart?.let {
            buildString {
                append(it.birthData.dateTime.toString())
                append("|")
                append(String.format("%.6f", it.birthData.latitude))
                append("|")
                append(String.format("%.6f", it.birthData.longitude))
                append("|")
                append(language.name)
            }
        }
    }

    LaunchedEffect(chartKey) {
        viewModel.loadKalachakraDasha(chart, language)
    }

    val activePeriod = remember(uiState, asOfDate) {
        (uiState as? KalachakraDashaUiState.Success)?.result?.let { result ->
            resolveActiveKalachakraPeriod(result, asOfDate)
        }
    }

    val currentPeriodInfo = remember(uiState, language, activePeriod) {
        extractCurrentPeriodInfo(uiState, language, activePeriod)
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            KalachakraDashaTopBar(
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
                label = "KalachakraDashaStateTransition",
                contentKey = { state -> state::class.simpleName }
            ) { state ->
                when (state) {
                    is KalachakraDashaUiState.Loading -> {
                        LoadingContent()
                    }
                    is KalachakraDashaUiState.Success -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            KalachakraTabRow(
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it }
                            )
                            when (selectedTab) {
                                0 -> CurrentPeriodTab(
                                    result = state.result,
                                    asOfDate = asOfDate,
                                    activePeriod = activePeriod
                                )
                                1 -> DehaJeevaTab(result = state.result)
                                2 -> TimelineTab(
                                    result = state.result,
                                    asOfDate = asOfDate,
                                    activePeriod = activePeriod
                                )
                            }
                        }
                    }
                    is KalachakraDashaUiState.Error -> {
                        ErrorContent(
                            message = state.message,
                            onRetry = { viewModel.loadKalachakraDasha(chart, language) }
                        )
                    }
                    is KalachakraDashaUiState.Idle -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(paddingValues),
                            contentAlignment = Alignment.Center
                        ) {
                            NeoVedicEmptyState(
                                title = stringResource(StringKeyDosha.KALACHAKRA_DASHA_TITLE),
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

private data class CurrentPeriodInfo(
    val mahadasha: String?,
    val antardasha: String?,
    val isLoading: Boolean,
    val hasError: Boolean
)

private data class KalachakraActivePeriod(
    val mahadasha: KalachakraDashaCalculator.KalachakraMahadasha?,
    val antardasha: KalachakraDashaCalculator.KalachakraAntardasha?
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

private fun resolveActiveKalachakraPeriod(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    asOfDate: LocalDate
): KalachakraActivePeriod {
    val currentMahadasha = result.mahadashas.find { it.isActiveOn(asOfDate) }
    val currentAntardasha = currentMahadasha?.getAntardashaOn(asOfDate)
    return KalachakraActivePeriod(
        mahadasha = currentMahadasha,
        antardasha = currentAntardasha
    )
}

private fun extractCurrentPeriodInfo(
    uiState: KalachakraDashaUiState,
    language: Language,
    activePeriod: KalachakraActivePeriod?
): CurrentPeriodInfo {
    return when (uiState) {
        is KalachakraDashaUiState.Success -> {
            val md = activePeriod?.mahadasha
            val ad = activePeriod?.antardasha
            CurrentPeriodInfo(
                mahadasha = md?.sign?.getLocalizedName(language),
                antardasha = ad?.sign?.getLocalizedName(language),
                isLoading = false,
                hasError = false
            )
        }
        is KalachakraDashaUiState.Loading -> CurrentPeriodInfo(null, null, true, false)
        is KalachakraDashaUiState.Error -> CurrentPeriodInfo(null, null, false, true)
        is KalachakraDashaUiState.Idle -> CurrentPeriodInfo(null, null, false, false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KalachakraDashaTopBar(
    chartName: String,
    currentPeriodInfo: CurrentPeriodInfo,
    onBack: () -> Unit
) {
    NeoVedicPageHeader(
        title = stringResource(StringKeyDosha.KALACHAKRA_DASHA_TITLE),
        subtitle = chartName,
        onBack = onBack
    )
}

@Composable
private fun KalachakraTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        TabItem(title = stringResource(StringKeyDosha.KALACHAKRA_CURRENT)),
        TabItem(title = stringResource(StringKeyDosha.KALACHAKRA_DEHA_JEEVA)),
        TabItem(title = stringResource(StringKeyDosha.KALACHAKRA_TIMELINE))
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

// ============================================
// CURRENT PERIOD TAB
// ============================================

@Composable
private fun CurrentPeriodTab(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    asOfDate: LocalDate,
    activePeriod: KalachakraActivePeriod?
) {
    val language = LocalLanguage.current
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "current_period") {
            CurrentPeriodCard(activePeriod = activePeriod, language = language, asOfDate = asOfDate)
        }
        item(key = "nakshatra_info") {
            NakshatraGroupCard(result = result, language = language)
        }
        item(key = "health_indicator") {
            HealthIndicatorCard(currentMahadasha = activePeriod?.mahadasha, language = language)
        }
        item(key = "interpretation") {
            InterpretationCard(result = result, language = language)
        }
        item(key = "about_kalachakra") {
            AboutKalachakraCard()
        }
    }
}

@Composable
private fun CurrentPeriodCard(
    activePeriod: KalachakraActivePeriod?,
    language: Language,
    asOfDate: LocalDate
) {
    val currentMahadasha = activePeriod?.mahadasha
    val currentAntardasha = activePeriod?.antardasha

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KALACHAKRA_CURRENT),
            meta = stringResource(StringKey.DASHA_CURRENT_PERIOD),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Timeline,
                    color = AppTheme.AccentGold,
                    size = 40.dp
                )
            }
        )

        if (currentMahadasha != null) {
            ActiveKalachakraLevelRow(
                label = stringResource(StringKey.DASHA_MAHADASHA),
                sign = currentMahadasha.sign,
                dateRange = "${currentMahadasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} - ${currentMahadasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)}",
                progress = currentMahadasha.getProgressPercent(asOfDate).toFloat() / 100f,
                color = AppTheme.AccentPrimary
            )

            currentAntardasha?.let { ad ->
                ActiveKalachakraLevelRow(
                    label = stringResource(StringKey.DASHA_ANTARDASHA),
                    sign = ad.sign,
                    dateRange = "${ad.startDate.formatLocalized(DateFormat.DAY_MONTH)} - ${ad.endDate.formatLocalized(DateFormat.DAY_MONTH)}",
                    progress = ad.getProgressPercent(asOfDate).toFloat() / 100f,
                    color = AppTheme.AccentTeal
                )
            }

            KitInnerDivider()

            CurrentEffectsSection(
                mahadasha = currentMahadasha,
                language = language
            )
        } else {
            KitNote(
                text = stringResource(StringKeyMatch.DASHA_NO_CURRENT_PERIOD),
                icon = Icons.Outlined.Info
            )
        }
    }
}

/**
 * One level of the running dasha.
 *
 * The label carried `softWrap = false` opposite the sign name under
 * `SpaceBetween`, so in Nepali the two collided; below them a progress bar at
 * `weight(1f)` shared a row with the date range, which left the bar about a
 * finger wide on a narrow screen. Label and sign now share a wrapping row, and
 * the bar gets the full width with its dates on the line beneath.
 */
@Composable
private fun ActiveKalachakraLevelRow(
    label: String,
    sign: ZodiacSign,
    dateRange: String,
    progress: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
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
                text = sign.localizedName(),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S21,
                color = AppTheme.TextPrimary
            )
        }

        KitMeter(fraction = progress.coerceIn(0f, 1f), color = color)

        Text(
            text = dateRange,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S19,
            color = AppTheme.TextMuted
        )
    }
}

@Composable
private fun CurrentEffectsSection(
    mahadasha: KalachakraDashaCalculator.KalachakraMahadasha,
    language: Language
) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        KitFieldLabel(
            text = stringResource(StringKeyDosha.KALACHAKRA_EFFECTS),
            color = AppTheme.AccentGold
        )
        KitBody(mahadasha.interpretation.generalEffects)
    }
}

@Composable
private fun NakshatraGroupCard(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    language: Language
) {
    val groupColor = when (result.nakshatraGroup) {
        KalachakraDashaCalculator.NakshatraGroup.SAVYA -> AppTheme.SuccessColor
        KalachakraDashaCalculator.NakshatraGroup.APSAVYA -> AppTheme.WarningColor
    }
    val applicabilityColor = getApplicabilityColor(result.applicabilityScore)

    KitCard(
        background = groupColor.copy(alpha = 0.06f),
        border = groupColor.copy(alpha = 0.24f)
    ) {
        KitCardHeader(
            title = result.nakshatraGroup.getLocalizedName(language),
            meta = stringResource(StringKeyDosha.KALACHAKRA_NAKSHATRA_GROUP),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Timeline,
                    color = groupColor,
                    size = 40.dp
                )
            }
        )

        KitDataRow(
            label = stringResource(StringKeyDosha.KALACHAKRA_BIRTH_NAKSHATRA),
            value = result.birthNakshatra.localizedName()
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KALACHAKRA_PADA),
            value = result.birthNakshatraPada.localized()
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KALACHAKRA_APPLICABILITY),
            value = "${result.applicabilityScore}%",
            valueColor = applicabilityColor
        )

        KitInnerDivider()

        KitBody(result.nakshatraGroup.getLocalizedDescription(language))
    }
}

@Composable
private fun HealthIndicatorCard(
    currentMahadasha: KalachakraDashaCalculator.KalachakraMahadasha?,
    language: Language
) {
    currentMahadasha ?: return
    val healthIndicator = currentMahadasha.healthIndicator
    val healthColor = getHealthColor(healthIndicator)

    KitCard {
        KitCardHeader(
            title = healthIndicator.getLocalizedName(language),
            meta = stringResource(StringKeyDosha.KALACHAKRA_HEALTH_INDICATOR),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.HealthAndSafety,
                    color = healthColor,
                    size = 40.dp
                )
            }
        )

        KitBody(healthIndicator.getLocalizedDescription(language))

        if (currentMahadasha.isParamaAyushSign) {
            KitNote(
                text = stringResource(StringKeyDosha.KALACHAKRA_PARAMA_AYUSH),
                icon = Icons.Outlined.Favorite,
                tone = AppTheme.SuccessColor
            )
        }
    }
}

@Composable
private fun InterpretationCard(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    language: Language
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "interpretation_rotation"
    )

    KitCard(onClick = { isExpanded = !isExpanded }) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KALACHAKRA_INTERPRETATION),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.SelfImprovement,
                    color = AppTheme.AccentPrimary,
                    size = 40.dp
                )
            },
            trailing = {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }
        )

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()
            KitBody(result.interpretation.systemOverview)
            KitFieldLabel(
                text = stringResource(StringKeyDosha.KALACHAKRA_GUIDANCE),
                color = AppTheme.AccentGold
            )
            result.interpretation.generalGuidance.forEach { guidance ->
                KitBullet(text = guidance, markerColor = AppTheme.AccentGold)
            }
        }
    }
}

@Composable
private fun AboutKalachakraCard() {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "about_rotation"
    )

    KitCard(
        onClick = { isExpanded = !isExpanded },
        background = AppTheme.InfoColor.copy(alpha = 0.06f),
        border = AppTheme.InfoColor.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KALACHAKRA_DASHA_ABOUT),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Info,
                    color = AppTheme.InfoColor,
                    size = 40.dp
                )
            },
            trailing = {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }
        )

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()
            KitBody(stringResource(StringKeyDosha.KALACHAKRA_DASHA_ABOUT_DESC))
        }
    }
}

// ============================================
// DEHA-JEEVA TAB
// ============================================

@Composable
private fun DehaJeevaTab(result: KalachakraDashaCalculator.KalachakraDashaResult) {
    val language = LocalLanguage.current
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "deha_jeeva_overview") {
            DehaJeevaOverviewCard(result = result, language = language)
        }
        item(key = "deha_analysis") {
            DehaAnalysisCard(result = result, language = language)
        }
        item(key = "jeeva_analysis") {
            JeevaAnalysisCard(result = result, language = language)
        }
        item(key = "relationship") {
            RelationshipCard(result = result, language = language)
        }
        item(key = "recommendations") {
            RecommendationsCard(result = result, language = language)
        }
    }
}

/**
 * Body and soul, side by side.
 *
 * Both used to be a 60dp disc holding `ZodiacSign.symbol` — an astrological
 * glyph none of the app's three typefaces covers, so Android fell back per
 * glyph and drew whatever it found. Under them four stacked texts squeezed
 * into a `SpaceEvenly` third of the screen, with a heart icon taking the
 * middle third. Two equal panels now carry the names as text at a readable
 * size, and IntrinsicSize.Max keeps them the same height when one name wraps.
 */
@Composable
private fun DehaJeevaOverviewCard(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    language: Language
) {
    val dehaColor = AppTheme.getSignColor(result.dehaRashi)
    val jeevaColor = AppTheme.getSignColor(result.jeevaRashi)

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KALACHAKRA_DEHA_JEEVA_TITLE),
            meta = stringResource(StringKeyDosha.KALACHAKRA_DEHA_JEEVA_SUBTITLE),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.FavoriteBorder,
                    color = AppTheme.AccentPrimary,
                    size = 40.dp
                )
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            DehaJeevaPillar(
                label = stringResource(StringKeyDosha.KALACHAKRA_DEHA),
                signName = result.dehaRashi.getLocalizedName(language),
                caption = stringResource(StringKeyDosha.KALACHAKRA_BODY),
                color = dehaColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            DehaJeevaPillar(
                label = stringResource(StringKeyDosha.KALACHAKRA_JEEVA),
                signName = result.jeevaRashi.getLocalizedName(language),
                caption = stringResource(StringKeyDosha.KALACHAKRA_SOUL),
                color = jeevaColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun DehaJeevaPillar(
    label: String,
    signName: String,
    caption: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.08f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            color.copy(alpha = 0.30f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            KitFieldLabel(text = label, color = color)
            Text(
                text = signName,
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary
            )
            Text(
                text = caption,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun DehaAnalysisCard(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    language: Language
) {
    val analysis = result.dehaJeevaAnalysis

    KitCard(
        background = AppTheme.SuccessColor.copy(alpha = 0.06f),
        border = AppTheme.SuccessColor.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KALACHAKRA_DEHA_ANALYSIS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.HealthAndSafety,
                    color = AppTheme.SuccessColor,
                    size = 40.dp
                )
            }
        )

        KitDataRow(
            label = stringResource(StringKeyDosha.KALACHAKRA_DEHA_LORD),
            value = analysis.dehaLord.getLocalizedName(language)
        )
        // The strength string was truncated at its first " - " to make it fit
        // a half-width cell. Full width, it can say the whole thing.
        KitDataRow(
            label = stringResource(StringKeyDosha.KALACHAKRA_STRENGTH),
            value = analysis.dehaLordStrength
        )

        KitInnerDivider()

        KitBody(analysis.healthPrediction)
    }
}

@Composable
private fun JeevaAnalysisCard(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    language: Language
) {
    val analysis = result.dehaJeevaAnalysis

    KitCard(
        background = AppTheme.InfoColor.copy(alpha = 0.06f),
        border = AppTheme.InfoColor.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyDosha.KALACHAKRA_JEEVA_ANALYSIS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.SelfImprovement,
                    color = AppTheme.InfoColor,
                    size = 40.dp
                )
            }
        )

        KitDataRow(
            label = stringResource(StringKeyDosha.KALACHAKRA_JEEVA_LORD),
            value = analysis.jeevaLord.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyDosha.KALACHAKRA_STRENGTH),
            value = analysis.jeevaLordStrength
        )

        KitInnerDivider()

        KitBody(analysis.spiritualPrediction)
    }
}


@Composable
private fun RelationshipCard(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    language: Language
) {
    val relationship = result.dehaJeevaAnalysis.dehaJeevaRelationship
    val relationshipColor = getRelationshipColor(relationship)

    KitCard {
        KitCardHeader(
            title = relationship.getLocalizedName(language),
            meta = stringResource(StringKeyDosha.KALACHAKRA_RELATIONSHIP),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Favorite,
                    color = relationshipColor,
                    size = 40.dp
                )
            }
        )
        KitBody(relationship.getLocalizedDescription(language))
    }
}

@Composable
private fun RecommendationsCard(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    language: Language
) {
    val recommendations = result.dehaJeevaAnalysis.recommendations

    KitCard(
        background = AppTheme.AccentGold.copy(alpha = 0.06f),
        border = AppTheme.AccentGold.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyMatch.DASHA_RECOMMENDATIONS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Psychology,
                    color = AppTheme.AccentGold,
                    size = 40.dp
                )
            }
        )
        recommendations.forEach { recommendation ->
            KitBullet(text = recommendation, markerColor = AppTheme.AccentGold)
        }
    }
}

// ============================================
// TIMELINE TAB
// ============================================

@Composable
private fun TimelineTab(
    result: KalachakraDashaCalculator.KalachakraDashaResult,
    asOfDate: LocalDate,
    activePeriod: KalachakraActivePeriod?
) {
    val language = LocalLanguage.current
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "timeline_header") {
            SectionLabel(
                title = stringResource(StringKeyDosha.KALACHAKRA_TIMELINE),
                count = result.mahadashas.size,
                accent = AppTheme.AccentGold
            )
        }

        items(
            items = result.mahadashas,
            key = { mahadasha -> "${mahadasha.sign.ordinal}_${mahadasha.startDate.toEpochDay()}" }
        ) { mahadasha ->
            MahadashaCard(
                mahadasha = mahadasha,
                isCurrent = mahadasha == activePeriod?.mahadasha,
                currentAntardasha = if (mahadasha == activePeriod?.mahadasha) activePeriod.antardasha else null,
                dehaRashi = result.dehaRashi,
                jeevaRashi = result.jeevaRashi,
                language = language,
                asOfDate = asOfDate
            )
        }
    }
}

/**
 * One mahadasha in the timeline.
 *
 * The card sat beside a decorative connector rail whose line was pinned to
 * 60dp regardless of the card's height, so it never reached the next dot once
 * a card expanded. The card also added its own screen-padding on top of the
 * list's, insetting the timeline by 32dp. Both are gone; the sign glyph that
 * no bundled font covers is gone with them, and the ACTIVE pill that carried
 * `softWrap = false` is a StatusLine on its own baseline.
 */
@Composable
private fun MahadashaCard(
    mahadasha: KalachakraDashaCalculator.KalachakraMahadasha,
    isCurrent: Boolean,
    currentAntardasha: KalachakraDashaCalculator.KalachakraAntardasha?,
    dehaRashi: ZodiacSign,
    jeevaRashi: ZodiacSign,
    language: Language,
    asOfDate: LocalDate
) {
    var isExpanded by rememberSaveable { mutableStateOf(isCurrent) }
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "expand_rotation"
    )

    val signColor = AppTheme.getSignColor(mahadasha.sign)
    val healthColor = getHealthColor(mahadasha.healthIndicator)

    KitCard(
        onClick = { isExpanded = !isExpanded },
        background = if (isCurrent) signColor.copy(alpha = 0.05f) else AppTheme.CardBackground,
        border = if (isCurrent) signColor.copy(alpha = 0.34f) else AppTheme.BorderColor
    ) {
        KitCardHeader(
            title = mahadasha.sign.localizedName(),
            meta = "${mahadasha.startDate.formatLocalized(DateFormat.YEAR_ONLY)} - ${mahadasha.endDate.formatLocalized(DateFormat.YEAR_ONLY)}",
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Timeline,
                    color = signColor,
                    size = 42.dp
                )
            },
            status = if (isCurrent) {
                {
                    StatusLine(
                        label = stringResource(StringKey.DASHA_ACTIVE),
                        color = signColor
                    )
                }
            } else {
                null
            },
            trailing = {
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation)
                )
            }
        )

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()

            StatusLine(
                label = getHealthLocalizedName(mahadasha.healthIndicator, language),
                color = healthColor
            )

            KitBody(mahadasha.interpretation.generalEffects)

            KitFieldLabel(text = stringResource(StringKey.DASHA_ANTARDASHA))

            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                mahadasha.antardashas.forEach { antardasha ->
                    AntardashaRow(
                        antardasha = antardasha,
                        isCurrent = antardasha == currentAntardasha,
                        dehaRashi = dehaRashi,
                        jeevaRashi = jeevaRashi,
                        language = language,
                        asOfDate = asOfDate
                    )
                }
            }
        }
    }
}

/**
 * One antardasha inside an expanded mahadasha.
 *
 * Name, progress, two `softWrap = false` Deha/Jeeva tags, a date range and a
 * duration were all competing inside one `SpaceBetween` row at 11-13sp. The
 * row is a small stacked block now: name and dates on one line, duration and
 * progress beneath, tags wrapping below that.
 */
@Composable
private fun AntardashaRow(
    antardasha: KalachakraDashaCalculator.KalachakraAntardasha,
    isCurrent: Boolean,
    dehaRashi: ZodiacSign,
    jeevaRashi: ZodiacSign,
    language: Language,
    asOfDate: LocalDate
) {
    val signColor = AppTheme.getSignColor(antardasha.sign)
    val isPast = antardasha.endDate.isBefore(asOfDate)
    val nameColor = when {
        isCurrent -> signColor
        isPast -> AppTheme.TextMuted
        else -> AppTheme.TextPrimary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isCurrent) signColor.copy(alpha = 0.10f) else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            if (isCurrent) signColor.copy(alpha = 0.34f) else AppTheme.BorderColor
        ),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
            ) {
                Text(
                    text = antardasha.sign.localizedName(),
                    modifier = Modifier.weight(1f),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = nameColor
                )
                Text(
                    text = "${antardasha.startDate.formatLocalized(DateFormat.MONTH_YEAR)} \u2013 ${antardasha.endDate.formatLocalized(DateFormat.MONTH_YEAR)}",
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = AppTheme.TextMuted
                )
            }

            Text(
                text = if (isCurrent) {
                    "${antardasha.durationMonths.localized(1)} ${stringResource(StringKey.UNIT_MONTHS)} \u00b7 ${antardasha.getProgressPercent(asOfDate).toInt().localized()}%"
                } else {
                    "${antardasha.durationMonths.localized(1)} ${stringResource(StringKey.UNIT_MONTHS)}"
                },
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = if (isCurrent) signColor else AppTheme.TextMuted
            )

            if (antardasha.isDehaSign || antardasha.isJeevaSign) {
                Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    if (antardasha.isDehaSign) {
                        AntardashaTag(
                            text = stringResource(StringKeyDosha.KALACHAKRA_DEHA),
                            color = AppTheme.SuccessColor
                        )
                    }
                    if (antardasha.isJeevaSign) {
                        AntardashaTag(
                            text = stringResource(StringKeyDosha.KALACHAKRA_JEEVA),
                            color = AppTheme.InfoColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AntardashaTag(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            color.copy(alpha = 0.30f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = color
        )
    }
}

// ============================================
// COMMON COMPONENTS
// ============================================

@Composable
private fun LoadingContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = AppTheme.AccentPrimary,
            strokeWidth = 3.dp
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        Text(
            text = stringResource(StringKey.DASHA_CALCULATING_TIMELINE),
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S22,
            lineHeight = NeoVedicFontSizes.S28,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = stringResource(StringKey.DASHA_CALCULATING_DESC),
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * The shared shape of the error and empty states.
 *
 * Both centred a column inside a full-screen Box with a 32dp pad and put the
 * button label under `softWrap = false`, so a long localized label pushed out
 * of its own button.
 */
@Composable
private fun KalachakraStateBlock(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String,
    action: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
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
        Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
        action()
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    KalachakraStateBlock(
        icon = Icons.Outlined.ErrorOutline,
        tint = AppTheme.ErrorColor,
        title = stringResource(StringKey.DASHA_CALCULATION_FAILED),
        body = message
    ) {
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = AppTheme.AccentPrimary),
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            modifier = Modifier.heightIn(min = 52.dp)
        ) {
            Text(
                text = stringResource(StringKey.BTN_TRY_AGAIN),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

@Composable
private fun EmptyContent(onBack: () -> Unit) {
    KalachakraStateBlock(
        icon = Icons.Outlined.PersonOff,
        tint = AppTheme.TextMuted,
        title = stringResource(StringKey.DASHA_NO_CHART_SELECTED),
        body = stringResource(StringKey.DASHA_NO_CHART_MESSAGE)
    ) {
        OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            modifier = Modifier.heightIn(min = 52.dp)
        ) {
            Text(
                text = stringResource(StringKey.BTN_GO_BACK),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

// ============================================
// HELPER FUNCTIONS
// ============================================



@Composable
private fun getHealthColor(health: KalachakraDashaCalculator.HealthIndicator): Color {
    return when (health) {
        KalachakraDashaCalculator.HealthIndicator.EXCELLENT -> AppTheme.SuccessColor
        KalachakraDashaCalculator.HealthIndicator.GOOD -> com.jyotish.sakha.ui.theme.SuccessDark
        KalachakraDashaCalculator.HealthIndicator.MODERATE -> AppTheme.InfoColor
        KalachakraDashaCalculator.HealthIndicator.CHALLENGING -> AppTheme.WarningColor
        KalachakraDashaCalculator.HealthIndicator.CRITICAL -> AppTheme.ErrorColor
    }
}

@Composable
private fun getRelationshipColor(relationship: KalachakraDashaCalculator.DehaJeevaRelationship): Color {
    return when (relationship) {
        KalachakraDashaCalculator.DehaJeevaRelationship.HARMONIOUS -> AppTheme.SuccessColor
        KalachakraDashaCalculator.DehaJeevaRelationship.SUPPORTIVE -> com.jyotish.sakha.ui.theme.SuccessDark
        KalachakraDashaCalculator.DehaJeevaRelationship.NEUTRAL -> AppTheme.InfoColor
        KalachakraDashaCalculator.DehaJeevaRelationship.CHALLENGING -> AppTheme.WarningColor
        KalachakraDashaCalculator.DehaJeevaRelationship.TRANSFORMATIVE -> AppTheme.AccentPrimary
    }
}

@Composable
private fun getApplicabilityColor(score: Int): Color {
    return when {
        score >= 70 -> AppTheme.SuccessColor
        score >= 50 -> AppTheme.InfoColor
        score >= 30 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }
}

/**
 * Get localized name for HealthIndicator
 */
private fun getHealthLocalizedName(health: KalachakraDashaCalculator.HealthIndicator, language: Language): String {
    return when (health) {
        KalachakraDashaCalculator.HealthIndicator.EXCELLENT -> StringResources.get(StringKeyDosha.STRENGTH_EXCELLENT, language)
        KalachakraDashaCalculator.HealthIndicator.GOOD -> StringResources.get(StringKeyDosha.STRENGTH_GOOD, language)
        KalachakraDashaCalculator.HealthIndicator.MODERATE -> StringResources.get(StringKeyDosha.STRENGTH_AVERAGE, language)
        KalachakraDashaCalculator.HealthIndicator.CHALLENGING -> StringResources.get(StringKeyDosha.YOGINI_NATURE_CHALLENGING, language)
        KalachakraDashaCalculator.HealthIndicator.CRITICAL -> StringResources.get(StringKeyDosha.STRENGTH_VERY_WEAK, language)
    }
}

private fun resolveZoneId(timezone: String?): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}






