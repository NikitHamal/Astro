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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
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
import com.jyotish.sakha.ephemeris.NarayanaDashaCalculator
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.viewmodel.NarayanaDashaUiState
import com.jyotish.sakha.ui.viewmodel.NarayanaDashaViewModel
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NarayanaDashaScreen(
    chart: VedicChart?,
    onBack: () -> Unit,
    viewModel: NarayanaDashaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    val zoneId = remember(chart?.birthData?.timezone) {
        try {
            ZoneId.of(chart?.birthData?.timezone ?: "UTC")
        } catch (e: Exception) {
            ZoneId.systemDefault()
        }
    }
    val asOfDate = rememberZonedDate(zoneId)

    LaunchedEffect(chart) {
        viewModel.loadNarayanaDasha(chart)
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = "Narayana Dasha",
                subtitle = chart?.birthData?.name ?: "Unknown Chart",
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
                label = "NarayanaDashaStateTransition"
            ) { state ->
                when (state) {
                    is NarayanaDashaUiState.Loading -> {
                        LoadingContent()
                    }
                    is NarayanaDashaUiState.Success -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            NarayanaTabRow(
                                selectedTab = selectedTab,
                                onTabSelected = { selectedTab = it }
                            )
                            when (selectedTab) {
                                0 -> OverviewTab(result = state.result, language = language, asOfDate = asOfDate)
                                1 -> TimelineTab(result = state.result, language = language, asOfDate = asOfDate)
                                2 -> InterpretationTab(result = state.result, language = language)
                            }
                        }
                    }
                    is NarayanaDashaUiState.Error -> {
                        ErrorContent(
                            message = state.message,
                            onRetry = { viewModel.loadNarayanaDasha(chart) }
                        )
                    }
                    is NarayanaDashaUiState.Idle -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            NeoVedicEmptyState(
                                title = "Narayana Dasha",
                                subtitle = "No Vedic Chart profile loaded.",
                                icon = Icons.Outlined.Timeline
                            )
                        }
                    }
                }
            }
        }
    }
}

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

@Composable
private fun NarayanaTabRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        TabItem(title = "Overview"),
        TabItem(title = "Timeline"),
        TabItem(title = "Interpretation")
    )

    ModernPillTabRow(
        tabs = tabs,
        selectedIndex = selectedTab,
        onTabSelected = onTabSelected,
        modifier = Modifier.padding(
            horizontal = NeoVedicTokens.ScreenPadding,
            vertical = NeoVedicTokens.SpaceXS
        )
    )
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CalculatingState(label = "Calculating Narayana Dasha...")
    }
}

@Composable
private fun ErrorContent(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = AppTheme.ErrorColor,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(message, color = AppTheme.TextMuted, textAlign = TextAlign.Center, fontFamily = PoppinsFontFamily)
        }
    }
}

@Composable
private fun OverviewTab(
    result: NarayanaDashaCalculator.NarayanaDashaResult,
    language: Language,
    asOfDate: LocalDate
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(NeoVedicTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceMD)
    ) {
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(),
                shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
                color = AppTheme.CardBackground,
                border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
            ) {
                Column(modifier = Modifier.padding(NeoVedicTokens.ScreenPadding)) {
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
                                text = "Starting Sign Strength",
                                fontFamily = CinzelDecorativeFamily,
                                fontSize = NeoVedicFontSizes.S17,
                                fontWeight = FontWeight.Bold,
                                color = AppTheme.TextPrimary
                            )
                            Text(
                                text = "Jaimini rule comparing 1st and 7th houses",
                                fontFamily = PoppinsFontFamily,
                                fontSize = NeoVedicFontSizes.S13,
                                color = AppTheme.TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        InfoItem(label = "Lagna (1st House)", value = result.lagnaSign.localizedName(), color = AppTheme.TextPrimary)
                        InfoItem(label = "Desha (7th House)", value = result.seventhSign.localizedName(), color = AppTheme.TextSecondary)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider(color = AppTheme.BorderColor)

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "The dasha starts from ${result.startingSign.localizedName()}, determined as the stronger of the ascendant and descendant signs according to Jaimini strength vectors (occupants, aspecting benefics, modality, and lord's degrees).",
                        fontFamily = PoppinsFontFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        color = AppTheme.TextPrimary,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        result.currentMahadasha?.let { md ->
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
                    color = AppTheme.CardBackground,
                    border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
                ) {
                    Column(modifier = Modifier.padding(NeoVedicTokens.ScreenPadding)) {
                        Text(
                            text = "ACTIVE TIMING INSIGHT",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.AccentGold,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Currently in ${md.sign.localizedName()} Mahadasha",
                            fontFamily = CinzelDecorativeFamily,
                            fontSize = NeoVedicFontSizes.S18,
                            fontWeight = FontWeight.Bold,
                            color = AppTheme.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${md.startDate.formatLocalized(DateFormat.MONTH_YEAR)} - ${md.endDate.formatLocalized(DateFormat.MONTH_YEAR)} (${md.durationYears} Years, Cycle ${md.cycle})",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = NeoVedicFontSizes.S12,
                            color = AppTheme.TextSecondary
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        val progress = md.getProgressPercent(asOfDate)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                modifier = Modifier.weight(1f, fill = false),
                                text = "Mahadasha Progress",
                                fontFamily = SpaceGroteskFamily,
                                color = AppTheme.TextMuted,
                                fontSize = NeoVedicFontSizes.S13
                            )
                            Text(
                                text = "${progress.toInt()}%",
                                fontFamily = SpaceGroteskFamily,
                                color = AppTheme.AccentGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = NeoVedicFontSizes.S13
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (progress / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)),
                            color = AppTheme.AccentGold,
                            trackColor = AppTheme.DividerColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineTab(
    result: NarayanaDashaCalculator.NarayanaDashaResult,
    language: Language,
    asOfDate: LocalDate
) {
    val listState = rememberLazyListState()
    var expandedIndex by remember { mutableIntStateOf(-1) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(NeoVedicTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceMD)
    ) {
        itemsIndexed(result.mahadashas) { index, md ->
            val isExpanded = expandedIndex == index
            val isActive = md.isActiveOn(asOfDate)
            val rotation by animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = tween(250),
                label = "rotation"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NeoVedicTokens.CardCornerRadius))
                    .clickable { expandedIndex = if (isExpanded) -1 else index },
                shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
                color = if (isActive) AppTheme.CardBackgroundElevated else AppTheme.CardBackground,
                border = androidx.compose.foundation.BorderStroke(
                    if (isActive) NeoVedicTokens.BorderWidth else NeoVedicTokens.ThinBorderWidth,
                    if (isActive) AppTheme.AccentGold else AppTheme.BorderColor
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = md.sign.localizedName(),
                                    fontFamily = CinzelDecorativeFamily,
                                    fontSize = NeoVedicFontSizes.S16,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) AppTheme.AccentGold else AppTheme.TextPrimary
                                )
                                if (isActive) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = AppTheme.AccentGold.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            color = AppTheme.AccentGold,
                                            fontFamily = SpaceGroteskFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${md.startDate.formatLocalized(DateFormat.MONTH_YEAR)} - ${md.endDate.formatLocalized(DateFormat.MONTH_YEAR)}",
                                fontFamily = SpaceGroteskFamily,
                                fontSize = NeoVedicFontSizes.S12,
                                color = AppTheme.TextSecondary
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${md.durationYears} Y",
                                fontFamily = SpaceGroteskFamily,
                                fontSize = NeoVedicFontSizes.S14,
                                fontWeight = FontWeight.Bold,
                                color = AppTheme.TextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = AppTheme.TextMuted,
                                modifier = Modifier.rotate(rotation)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        ) {
                            HorizontalDivider(color = AppTheme.DividerColor)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "ANTARDASHAS (SUB-PERIODS)",
                                fontFamily = SpaceGroteskFamily,
                                fontSize = NeoVedicFontSizes.S12,
                                fontWeight = FontWeight.SemiBold,
                                color = AppTheme.TextSecondary,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            md.antardashas.forEach { ad ->
                                val isAdActive = ad.isActiveOn(asOfDate)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isAdActive) AppTheme.AccentGold.copy(alpha = 0.08f) else Color.Transparent,
                                            RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f, fill = false)) {
                                        Text(
                                            text = ad.sign.localizedName(),
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = NeoVedicFontSizes.S13,
                                            fontWeight = if (isAdActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isAdActive) AppTheme.AccentGold else AppTheme.TextPrimary
                                        )
                                        Text(
                                            text = "${ad.startDate.formatLocalized(DateFormat.DAY_MONTH)} - ${ad.endDate.formatLocalized(DateFormat.DAY_MONTH)}",
                                            fontFamily = SpaceGroteskFamily,
                                            fontSize = NeoVedicFontSizes.S12,
                                            color = AppTheme.TextMuted
                                        )
                                    }
                                    Text(
                                        text = "${ad.signLord.displayName}",
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = NeoVedicFontSizes.S12,
                                        color = AppTheme.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InterpretationTab(
    result: NarayanaDashaCalculator.NarayanaDashaResult,
    language: Language
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(NeoVedicTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceMD)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
                color = AppTheme.CardBackground,
                border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = AppTheme.AccentGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SYSTEM OVERVIEW",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.Bold,
                            color = AppTheme.AccentGold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = result.interpretation.systemOverview,
                        fontFamily = PoppinsFontFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        color = AppTheme.TextPrimary,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
                color = AppTheme.CardBackground,
                border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = AppTheme.AccentGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CURRENT PHASE EFFECTS",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.Bold,
                            color = AppTheme.AccentGold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = result.interpretation.currentPhaseAnalysis,
                        fontFamily = PoppinsFontFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        color = AppTheme.TextPrimary,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
                color = AppTheme.CardBackground,
                border = androidx.compose.foundation.BorderStroke(NeoVedicTokens.HairlineWidth, AppTheme.BorderColor)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.SelfImprovement,
                            contentDescription = null,
                            tint = AppTheme.AccentGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "REMEDIES & GUIDANCE",
                            fontFamily = SpaceGroteskFamily,
                            fontSize = NeoVedicFontSizes.S12,
                            fontWeight = FontWeight.Bold,
                            color = AppTheme.AccentGold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    result.interpretation.guidance.forEach { guidance ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                color = AppTheme.AccentGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = guidance,
                                fontFamily = PoppinsFontFamily,
                                fontSize = NeoVedicFontSizes.S13,
                                color = AppTheme.TextPrimary,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoItem(label: String, value: String, color: Color) {
    Column {
        Text(
            text = label.uppercase(),
            fontFamily = SpaceGroteskFamily,
            fontSize = 12.sp,
            color = AppTheme.TextMuted,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = PoppinsFontFamily,
            fontSize = NeoVedicFontSizes.S14,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
