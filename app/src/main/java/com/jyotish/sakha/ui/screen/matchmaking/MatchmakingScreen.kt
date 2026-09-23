package com.jyotish.sakha.ui.screen.matchmaking

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.data.repository.SavedChart
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.*
import com.jyotish.sakha.ephemeris.MatchmakingCalculator
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import java.util.Locale
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.viewmodel.ChartViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchmakingScreen(
    savedCharts: List<SavedChart>,
    viewModel: ChartViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedBrideId by remember { mutableStateOf<Long?>(null) }
    var selectedGroomId by remember { mutableStateOf<Long?>(null) }
    var brideChart by remember { mutableStateOf<VedicChart?>(null) }
    var groomChart by remember { mutableStateOf<VedicChart?>(null) }

    var matchingResult by remember { mutableStateOf<MatchmakingResult?>(null) }
    var isCalculating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showBrideSelector by remember { mutableStateOf(false) }
    var showGroomSelector by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(StringKeyMatch.MATCH_OVERVIEW),
        stringResource(StringKeyMatch.MATCH_GUNAS),
        stringResource(StringKeyMatch.MATCH_DOSHAS),
        stringResource(StringKeyMatch.MATCH_NAKSHATRAS),
        stringResource(StringKeyMatch.MATCH_REMEDIES)
    )

    val animatedProgress by animateFloatAsState(
        targetValue = matchingResult?.let {
            val displayScore = if (it.relationshipReadinessScore > 0.0) it.relationshipReadinessScore else it.percentage
            (displayScore / 100.0).toFloat()
        } ?: 0f,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "progress"
    )

    LaunchedEffect(selectedBrideId) {
        selectedBrideId?.let { id ->
            brideChart = withContext(Dispatchers.IO) { viewModel.getChartById(id) }
        } ?: run { brideChart = null }
    }

    LaunchedEffect(selectedGroomId) {
        selectedGroomId?.let { id ->
            groomChart = withContext(Dispatchers.IO) { viewModel.getChartById(id) }
        } ?: run { groomChart = null }
    }

    // Pre-fetch localized strings and language for use in LaunchedEffect and scope.launch (stringResource is @Composable)
    val errorCalculationFailedText = stringResource(StringKey.ERROR_CALCULATION_FAILED)
    val language = currentLanguage()

    LaunchedEffect(brideChart, groomChart) {
        if (brideChart != null && groomChart != null) {
            isCalculating = true
            errorMessage = null
            try {
                matchingResult = withContext(Dispatchers.Default) {
                    MatchmakingCalculator.calculateMatchmaking(
                        brideChart = brideChart!!,
                        groomChart = groomChart!!,
                        language = language
                    )
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: errorCalculationFailedText
            }
            isCalculating = false
        } else {
            matchingResult = null
        }
    }

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyMatch.MATCH_TITLE),
                subtitle = stringResource(StringKeyMatch.MATCH_ASHTAKOOTA),
                onBack = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBack()
                    }
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = AppTheme.CardBackground,
                    contentColor = AppTheme.TextPrimary,
                    shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
                )
            }
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            // Each section owns its horizontal inset so the score card can bleed
            // its gradient to the card edge; the list only owns vertical rhythm.
            contentPadding = PaddingValues(
                top = ScreenSpacing.ScreenTop,
                bottom = ScreenSpacing.ScreenBottom
            ),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
        ) {
            item {
                EnhancedProfileSelectionSection(
                    savedCharts = savedCharts,
                    selectedBrideId = selectedBrideId,
                    selectedGroomId = selectedGroomId,
                    brideChart = brideChart,
                    groomChart = groomChart,
                    onSelectBride = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showBrideSelector = true
                    },
                    onSelectGroom = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showGroomSelector = true
                    },
                    onSwapProfiles = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val tempId = selectedBrideId
                        selectedBrideId = selectedGroomId
                        selectedGroomId = tempId
                    },
                    onClearSelection = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedBrideId = null
                        selectedGroomId = null
                        brideChart = null
                        groomChart = null
                        matchingResult = null
                    }
                )
            }

            if (isCalculating) {
                item {
                    CalculatingState()
                }
            }

            errorMessage?.let { error ->
                item {
                    ErrorCard(error) {
                        errorMessage = null
                        scope.launch {
                            delay(100)
                            if (brideChart != null && groomChart != null) {
                                isCalculating = true
                                try {
                                    matchingResult = withContext(Dispatchers.Default) {
                                        MatchmakingCalculator.calculateMatchmaking(
                                            brideChart = brideChart!!,
                                            groomChart = groomChart!!,
                                            language = language
                                        )
                                    }
                                } catch (e: Exception) {
                                    errorMessage = e.message
                                }
                                isCalculating = false
                            }
                        }
                    }
                }
            }

            matchingResult?.let { result ->
                item {
                    EnhancedCompatibilityScoreCard(result, animatedProgress)
                }

                item {
                    QuickInsightsRow(result)
                }

                item {
                    TabSelector(
                        tabs = tabs,
                        selectedTab = selectedTab,
                        onTabSelected = { index ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedTab = index
                        }
                    )
                }

                when (selectedTab) {
                    0 -> {
                        item {
                            OverviewSection(result, brideChart, groomChart)
                        }
                    }
                    1 -> {
                        item {
                            GunaSummaryHeader(result)
                        }
                        items(
                            items = result.gunaAnalyses,
                            key = { guna -> guna.gunaType.name }
                        ) { guna ->
                            AnimatedGunaCard(guna, language)
                        }
                    }
                    2 -> {
                        item {
                            DoshaSection(result)
                        }
                    }
                    3 -> {
                        item {
                            NakshatraSection(result, brideChart, groomChart)
                        }
                    }
                    4 -> {
                        item {
                            EnhancedRemediesSection(result)
                        }
                    }
                }
            }

            if (matchingResult == null && !isCalculating && errorMessage == null) {
                item {
                    EmptyMatchingState(
                        hasBride = brideChart != null,
                        hasGroom = groomChart != null,
                        hasCharts = savedCharts.isNotEmpty()
                    )
                }
            }
        }
    }

    if (showBrideSelector) {
        EnhancedProfileSelectorBottomSheet(
            title = stringResource(StringKeyMatch.MATCH_SELECT_BRIDE),
            icon = Icons.Filled.Female,
            accentColor = AppTheme.LifeAreaLove,
            charts = savedCharts,
            selectedId = selectedBrideId,
            excludeId = selectedGroomId,
            onSelect = { id ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedBrideId = id
                showBrideSelector = false
            },
            onDismiss = { showBrideSelector = false }
        )
    }

    if (showGroomSelector) {
        EnhancedProfileSelectorBottomSheet(
            title = stringResource(StringKeyMatch.MATCH_SELECT_GROOM),
            icon = Icons.Filled.Male,
            accentColor = AppTheme.AccentTeal,
            charts = savedCharts,
            selectedId = selectedGroomId,
            excludeId = selectedBrideId,
            onSelect = { id ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedGroomId = id
                showGroomSelector = false
            },
            onDismiss = { showGroomSelector = false }
        )
    }
}

@Composable
private fun EnhancedProfileSelectionSection(
    savedCharts: List<SavedChart>,
    selectedBrideId: Long?,
    selectedGroomId: Long?,
    brideChart: VedicChart?,
    groomChart: VedicChart?,
    onSelectBride: () -> Unit,
    onSelectGroom: () -> Unit,
    onSwapProfiles: () -> Unit,
    onClearSelection: () -> Unit
) {
    val hasSelection = brideChart != null || groomChart != null

    KitCard(modifier = Modifier.padding(horizontal = ScreenSpacing.ScreenHorizontal)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(StringKeyMatch.MATCH_SELECT_PROFILES),
                modifier = Modifier.weight(1f),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S20,
                lineHeight = NeoVedicFontSizes.S26,
                color = AppTheme.TextPrimary
            )

            AnimatedVisibility(visible = hasSelection) {
                Row {
                    if (brideChart != null && groomChart != null) {
                        IconButton(onClick = onSwapProfiles, modifier = Modifier.size(36.dp)) {
                            Icon(
                                Icons.Filled.SwapHoriz,
                                contentDescription = stringResource(StringKeyMatch.MATCH_SWAP_PROFILES),
                                tint = AppTheme.AccentPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = onClearSelection, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(StringKeyMatch.MATCH_CLEAR_SELECTION),
                            tint = AppTheme.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))

        // IntrinsicSize.Min makes both cards as tall as the taller one, which
        // is what lets the names inside wrap freely without the pair going
        // ragged.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EnhancedProfileCard(
                label = stringResource(StringKeyMatch.MATCH_BRIDE),
                chart = brideChart,
                icon = Icons.Filled.Female,
                color = AppTheme.LifeAreaLove,
                onClick = onSelectBride,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            ConnectionIndicator(isConnected = brideChart != null && groomChart != null)

            EnhancedProfileCard(
                label = stringResource(StringKeyMatch.MATCH_GROOM),
                chart = groomChart,
                icon = Icons.Filled.Male,
                color = AppTheme.AccentTeal,
                onClick = onSelectGroom,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        if (savedCharts.isEmpty()) {
            KitNote(
                text = stringResource(StringKeyMatch.MATCH_CREATE_CHARTS_FIRST),
                icon = Icons.Outlined.Info,
                tone = AppTheme.InfoColor
            )
        }
    }
}

@Composable
private fun EnhancedProfileCard(
    label: String,
    chart: VedicChart?,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSelected = chart != null

    Surface(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        color = if (isSelected) color.copy(alpha = 0.07f) else AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        shadowElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.BorderWidth,
            if (isSelected) color.copy(alpha = 0.45f) else AppTheme.BorderColor
        )
    ) {
        // The name was clamped to one line inside a half-width card, so almost
        // every real name was ellipsised. It wraps now; the two cards keep the
        // same height because the caller measures them on IntrinsicSize.Min.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ScreenSpacing.CardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) color.copy(alpha = 0.14f) else AppTheme.ChipBackground)
                    .border(
                        width = NeoVedicTokens.BorderWidth,
                        color = if (isSelected) color else AppTheme.BorderColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (isSelected) color else AppTheme.TextMuted,
                    modifier = Modifier.size(26.dp)
                )
            }

            KitFieldLabel(text = label, color = if (isSelected) color else AppTheme.TextMuted)

            Text(
                chart?.birthData?.name ?: stringResource(StringKeyMatch.MATCH_TAP_TO_SELECT),
                fontFamily = SpaceGroteskFamily,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S20,
                color = if (isSelected) AppTheme.TextPrimary else AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )

            chart?.let {
                Text(
                    getNakshatraName(it),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S18,
                    color = AppTheme.TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// SHARED SHELLS
//
// Almost every card below was the same shape: a 22dp icon, a one-line clamped
// title, a two-line clamped subtitle, and a verdict word in a chip pinned with
// softWrap = false. On a 360dp screen in Nepali the verdict was what broke.
// These two shells put the verdict on its own baseline and stop clamping.
// -----------------------------------------------------------------------------

@Composable
private fun MatchSectionCard(
    title: String,
    icon: ImageVector,
    subtitle: String? = null,
    accent: Color = AppTheme.AccentPrimary,
    background: Color = AppTheme.CardBackground,
    border: Color = AppTheme.BorderColor,
    content: @Composable ColumnScope.() -> Unit
) {
    KitCard(background = background, border = border) {
        KitCardHeader(
            title = title,
            meta = subtitle,
            badge = { KitIconBadge(icon = icon, color = accent, size = 40.dp) }
        )
        content()
    }
}

@Composable
private fun MatchStatusCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    statusLabel: String,
    statusColor: Color,
    background: Color = AppTheme.CardBackground,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    KitCard(background = background) {
        KitCardHeader(
            title = title,
            meta = subtitle,
            badge = { KitIconBadge(icon = icon, color = statusColor, size = 40.dp) },
            status = { StatusLine(label = statusLabel, color = statusColor) }
        )
        content()
    }
}

/**
 * Bride and groom values side by side. SpaceEvenly used to centre two columns
 * of unbounded text, which let a long rashi name from one side push into the
 * other; each half is now weighted and anchored to its own edge.
 */
@Composable
private fun MatchPairRow(
    brideLabel: String,
    brideValue: String,
    groomLabel: String,
    groomValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            KitFieldLabel(brideLabel)
            Text(
                brideValue,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.LifeAreaLove
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            KitFieldLabel(groomLabel)
            Text(
                groomValue,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.AccentTeal,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun EnhancedCompatibilityScoreCard(
    result: MatchmakingResult,
    animatedProgress: Float
) {
    val language = LocalLanguage.current
    val displayScore = if (result.relationshipReadinessScore > 0.0) {
        result.relationshipReadinessScore
    } else {
        result.percentage
    }
    val ratingColor = getRatingColor(result.rating)

    KitCard(
        modifier = Modifier.padding(horizontal = ScreenSpacing.ScreenHorizontal),
        padding = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ratingColor.copy(alpha = 0.06f), Color.Transparent)
                    )
                )
                .padding(horizontal = ScreenSpacing.CardPadding, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            Box(
                modifier = Modifier.size(156.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 12.dp,
                    color = AppTheme.ChipBackground,
                    strokeCap = StrokeCap.Round
                )
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 12.dp,
                    color = ratingColor,
                    strokeCap = StrokeCap.Round
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(Locale.US, "%.1f", displayScore),
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = NeoVedicFontSizes.S40,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(StringKeyMatch.MATCH_OUT_OF, 100),
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        color = AppTheme.TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))

            // Icon plus rating word, wrapping as a unit rather than as a chip
            // that clipped its own label.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    getRatingIcon(result.rating),
                    contentDescription = null,
                    tint = ratingColor,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    result.rating.getLocalizedName(language),
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S24,
                    lineHeight = NeoVedicFontSizes.S28,
                    color = ratingColor,
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = ratingColor)) {
                        append(String.format(Locale.US, "%.1f", displayScore))
                        append(StringResources.get(StringKeyUIExtra.PERCENT, language))
                    }
                    append(" ${stringResource(StringKeyMatch.MATCH_COMPATIBILITY)}")
                },
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextSecondary,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(StringKeyMatch.MATCH_CLASSICAL_GUNA) + " " +
                    String.format(Locale.US, "%.1f", result.totalPoints) +
                    StringResources.get(StringKeyUIExtra.SLASH, language) +
                    result.maxPoints.toInt(),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )

            Text(
                text = result.rating.getLocalizedDescription(language),
                fontFamily = PoppinsFontFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun QuickInsightsRow(result: MatchmakingResult) {
    val language = LocalLanguage.current
    val hasNadiDosha = result.gunaAnalyses.find { it.gunaType == GunaType.NADI }?.hasDosha == true
    val hasBhakootDosha = result.gunaAnalyses.find { it.gunaType == GunaType.BHAKOOT }?.hasDosha == true

    // These were in a LazyRow, so the last chips sat off-screen with nothing
    // to say they were there. They flow onto a second line instead.
    ChipFlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenSpacing.ScreenHorizontal),
        horizontalSpacing = 8.dp,
        verticalSpacing = 8.dp
    ) {
        QuickInsightChip(
            label = stringResource(StringKeyMatch.MATCH_MANGLIK),
            value = result.getManglikQuickStatus(language),
            color = getManglikStatusColor(result.manglikCompatibilityLevel)
        )

        if (result.calibratedCompatibilityScore > 0.0) {
            QuickInsightChip(
                label = stringResource(StringKeyMatch.MATCH_MARRIAGE_CORE),
                value = "${result.calibratedCompatibilityScore.toInt()}/100",
                color = if (result.calibratedCompatibilityScore >= 60.0) AppTheme.SuccessColor else AppTheme.WarningColor
            )
        }

        if (result.practicalCompatibilityScore > 0.0) {
            QuickInsightChip(
                label = stringResource(StringKeyMatch.MATCH_DAILY_LIFE),
                value = "${result.practicalCompatibilityScore.toInt()}/100",
                color = if (result.practicalCompatibilityScore >= 60.0) AppTheme.SuccessColor else AppTheme.WarningColor
            )
        }

        if (hasNadiDosha) {
            QuickInsightChip(
                label = stringResource(StringKeyMatch.MATCH_NADI),
                value = stringResource(StringKeyMatch.MATCH_DOSHA_PRESENT),
                color = AppTheme.ErrorColor
            )
        }

        if (hasBhakootDosha) {
            QuickInsightChip(
                label = stringResource(StringKeyMatch.MATCH_BHAKOOT),
                value = stringResource(StringKeyMatch.MATCH_NEEDS_ATTENTION),
                color = AppTheme.WarningColor
            )
        }

        QuickInsightChip(
            label = stringResource(StringKeyMatch.MATCH_GUNAS),
            value = "${result.totalPoints.toInt()}/${result.maxPoints.toInt()}",
            color = if (result.totalPoints >= 18) AppTheme.SuccessColor else AppTheme.WarningColor
        )
    }
}

@Composable
private fun TabSelector(
    tabs: List<String>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    com.jyotish.sakha.ui.components.common.ModernPillTabRow(
        tabs = tabs.mapIndexed { index, title ->
            com.jyotish.sakha.ui.components.common.TabItem(
                title = title,
                accentColor = if (selectedTab == index) AppTheme.AccentPrimary else Color.Unspecified
            )
        },
        selectedIndex = selectedTab,
        onTabSelected = onTabSelected,
        modifier = Modifier.padding(
            horizontal = ScreenSpacing.ScreenHorizontal,
            vertical = ScreenSpacing.TightGap
        )
    )
}

@Composable
private fun OverviewSection(
    result: MatchmakingResult,
    brideChart: VedicChart?,
    groomChart: VedicChart?
) {
    Column(
        modifier = Modifier.padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        MatchSectionCard(
            title = stringResource(StringKeyMatch.MATCH_GUNA_DISTRIBUTION),
            icon = Icons.Outlined.BarChart
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                result.gunaAnalyses.forEach { guna ->
                    EnhancedGunaScoreBar(guna)
                }
            }
        }

        if (brideChart != null && groomChart != null) {
            ProfileComparisonCard(brideChart, groomChart)
        }

        if (result.specialConsiderations.isNotEmpty()) {
            SpecialConsiderationsCard(result.specialConsiderations)
        }
    }
}

@Composable
private fun EnhancedGunaScoreBar(guna: GunaAnalysis) {
    // Name, "(description)" and the score chip shared one row; the description
    // was ellipsised to nothing and the chip was pinned with softWrap = false.
    // The score is genuinely short, so it keeps the top row and the
    // description gets a line of its own.
    val fraction = (guna.obtainedPoints / guna.maxPoints).toFloat().coerceIn(0f, 1f)
    val accent = if (guna.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor

    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                guna.name,
                modifier = Modifier.weight(1f),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S18,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextPrimary
            )
            Text(
                "${guna.obtainedPoints.toInt()}${stringResource(StringKeyUIExtra.SLASH)}${guna.maxPoints.toInt()}",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S16,
                lineHeight = NeoVedicFontSizes.S22,
                color = accent,
                maxLines = 1
            )
        }

        if (guna.description.isNotBlank()) {
            Text(
                guna.description,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        KitMeter(fraction = fraction, color = accent, height = 7.dp)
    }
}

@Composable
private fun ProfileComparisonCard(
    brideChart: VedicChart,
    groomChart: VedicChart
) {
    val language = LocalLanguage.current

    MatchSectionCard(
        title = stringResource(StringKeyMatch.MATCH_PROFILE_COMPARISON),
        icon = Icons.Outlined.Compare,
        accent = AppTheme.AccentSecondary
    ) {
        MatchPairRow(
            brideLabel = stringResource(StringKeyMatch.MATCH_BRIDE),
            brideValue = brideChart.birthData.name ?: stringResource(StringKeyMatch.MATCH_BRIDE),
            groomLabel = stringResource(StringKeyMatch.MATCH_GROOM),
            groomValue = groomChart.birthData.name ?: stringResource(StringKeyMatch.MATCH_GROOM)
        )

        KitInnerDivider()

        ComparisonRow(
            stringResource(StringKeyMatch.MATCH_MOON_SIGN),
            MatchmakingReportUtils.getRashiName(brideChart, language),
            MatchmakingReportUtils.getRashiName(groomChart, language)
        )
        ComparisonRow(
            stringResource(StringKeyMatch.MATCH_NAKSHATRA),
            MatchmakingReportUtils.getNakshatraName(brideChart, language),
            MatchmakingReportUtils.getNakshatraName(groomChart, language)
        )
        ComparisonRow(
            stringResource(StringKeyMatch.MATCH_PADA),
            MatchmakingReportUtils.getPada(brideChart, language),
            MatchmakingReportUtils.getPada(groomChart, language)
        )
    }
}

@Composable
private fun SpecialConsiderationsCard(considerations: List<String>) {
    MatchSectionCard(
        title = stringResource(StringKeyMatch.MATCH_KEY_CONSIDERATIONS),
        icon = Icons.Outlined.Lightbulb,
        accent = AppTheme.InfoColor
    ) {
        considerations.forEach { consideration ->
            KitBullet(text = consideration, markerColor = AppTheme.AccentPrimary)
        }
    }
}

@Composable
private fun GunaSummaryHeader(result: MatchmakingResult) {
    val positiveCount = result.gunaAnalyses.count { it.isPositive }
    val totalCount = result.gunaAnalyses.size

    KitCard(
        modifier = Modifier.padding(
            horizontal = ScreenSpacing.ScreenHorizontal,
            vertical = ScreenSpacing.TightGap
        ),
        background = AppTheme.AccentPrimary.copy(alpha = 0.07f),
        border = AppTheme.AccentPrimary.copy(alpha = 0.25f)
    ) {
        // Three stats, each owning a third of the row with a caption that is
        // allowed to wrap instead of being centred under a divider it can't
        // fit beside.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
        ) {
            MatchStat(
                value = "$positiveCount",
                label = stringResource(StringKeyMatch.MATCH_FAVORABLE),
                color = AppTheme.SuccessColor,
                modifier = Modifier.weight(1f)
            )
            MatchStat(
                value = "${totalCount - positiveCount}",
                label = stringResource(StringKeyMatch.MATCH_NEEDS_ATTENTION),
                color = AppTheme.WarningColor,
                modifier = Modifier.weight(1f)
            )
            MatchStat(
                value = String.format(Locale.US, "%.1f", result.totalPoints),
                label = stringResource(StringKeyMatch.MATCH_TOTAL_SCORE),
                color = AppTheme.AccentPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MatchStat(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
    ) {
        Text(
            value,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S28,
            color = color,
            maxLines = 1
        )
        Text(
            label,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S12,
            lineHeight = NeoVedicFontSizes.S16,
            color = AppTheme.TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AnimatedGunaCard(
    guna: GunaAnalysis,
    language: Language = currentLanguage()
) {
    val gunaDescription = remember(guna.gunaType, language) {
        MatchmakingCalculator.getGunaDescription(guna.gunaType.displayName, language)
    }
    val accent = if (guna.isPositive) AppTheme.SuccessColor else AppTheme.WarningColor

    KitCard {
        KitCardHeader(
            title = guna.gunaType.getLocalizedName(language),
            meta = gunaDescription,
            badge = {
                KitIconBadge(
                    icon = if (guna.isPositive) Icons.Filled.CheckCircle else Icons.Outlined.Warning,
                    color = accent
                )
            },
            trailing = {
                Text(
                    "${guna.obtainedPoints.toInt()}/${guna.maxPoints.toInt()}",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S20,
                    lineHeight = NeoVedicFontSizes.S26,
                    color = accent,
                    maxLines = 1
                )
            }
        )

        KitInnerDivider()

        MatchPairRow(
            brideLabel = stringResource(StringKeyMatch.MATCH_BRIDE),
            brideValue = guna.brideValue,
            groomLabel = stringResource(StringKeyMatch.MATCH_GROOM),
            groomValue = guna.groomValue
        )

        Surface(
            color = AppTheme.ChipBackground,
            shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(14.dp)) {
                KitBody(guna.analysis)
            }
        }
    }
}

@Composable
private fun DoshaSection(result: MatchmakingResult) {
    val statusColor = getManglikStatusColor(result.manglikCompatibilityLevel)

    Column(
        modifier = Modifier.padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        MatchSectionCard(
            title = stringResource(StringKeyMatch.MATCH_MANGLIK_DOSHA_ANALYSIS),
            subtitle = stringResource(StringKeyMatch.MATCH_MARS_PLACEMENT),
            icon = Icons.Outlined.Shield,
            accent = AppTheme.PlanetMars
        ) {
            // The recommendation is a full sentence. It used to be centred in
            // a Row beside an icon with no weight, so it overflowed sideways.
            Surface(
                color = statusColor.copy(alpha = 0.10f),
                shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        getManglikStatusIcon(result.manglikCompatibilityLevel),
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        result.manglikCompatibilityRecommendation,
                        modifier = Modifier.weight(1f),
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = NeoVedicFontSizes.S14,
                        lineHeight = NeoVedicFontSizes.S22,
                        color = statusColor
                    )
                }
            }
        }

        EnhancedManglikPersonCard(result.brideManglik, stringResource(StringKeyMatch.MATCH_BRIDE), AppTheme.LifeAreaLove)
        EnhancedManglikPersonCard(result.groomManglik, stringResource(StringKeyMatch.MATCH_GROOM), AppTheme.AccentTeal)

        NadiDoshaCard(result)
        BhakootDoshaCard(result)
    }
}

@Composable
private fun EnhancedManglikPersonCard(
    analysis: ManglikAnalysis,
    label: String,
    accentColor: Color
) {
    val language = LocalLanguage.current
    val brideLabel = stringResource(StringKeyMatch.MATCH_BRIDE)

    KitCard {
        KitCardHeader(
            title = analysis.person,
            meta = if (analysis.marsHouse > 0) {
                stringResource(StringKeyMatch.MATCH_MARS_IN_HOUSE, analysis.marsHouse)
            } else null,
            badge = {
                KitIconBadge(
                    icon = if (label == brideLabel) Icons.Filled.Female else Icons.Filled.Male,
                    color = accentColor,
                    size = 40.dp
                )
            },
            status = {
                StatusLine(
                    label = analysis.effectiveDosha.getLocalizedName(language),
                    color = getManglikSeverityColor(analysis.effectiveDosha)
                )
            }
        )

        if (analysis.factors.isNotEmpty()) {
            ManglikFactorBlock(
                title = stringResource(StringKeyMatch.MATCH_CONTRIBUTING_FACTORS),
                items = analysis.factors,
                tone = AppTheme.WarningColor
            )
        }

        if (analysis.cancellations.isNotEmpty()) {
            ManglikFactorBlock(
                title = stringResource(StringKeyMatch.MATCH_CANCELLATION_FACTORS),
                items = analysis.cancellations,
                tone = AppTheme.SuccessColor,
                icon = Icons.Filled.Check
            )
        }
    }
}

@Composable
private fun NadiDoshaCard(result: MatchmakingResult) {
    val nadiGuna = result.gunaAnalyses.find { it.gunaType == GunaType.NADI }
    val hasNadiDosha = nadiGuna?.obtainedPoints == 0.0

    MatchStatusCard(
        title = stringResource(StringKeyMatch.MATCH_NADI_DOSHA),
        subtitle = stringResource(StringKeyMatch.MATCH_HEALTH_PROGENY),
        icon = Icons.Outlined.Bloodtype,
        statusLabel = if (hasNadiDosha) {
            stringResource(StringKeyMatch.MATCH_PRESENT)
        } else {
            stringResource(StringKeyMatch.MATCH_ABSENT)
        },
        statusColor = if (hasNadiDosha) AppTheme.ErrorColor else AppTheme.SuccessColor,
        background = if (hasNadiDosha) AppTheme.ErrorColor.copy(alpha = 0.05f) else AppTheme.CardBackground
    ) {
        nadiGuna?.let { guna ->
            MatchPairRow(
                brideLabel = stringResource(StringKeyMatch.MATCH_BRIDE),
                brideValue = guna.brideValue,
                groomLabel = stringResource(StringKeyMatch.MATCH_GROOM),
                groomValue = guna.groomValue
            )

            if (hasNadiDosha) {
                KitNote(
                    text = stringResource(StringKeyMatch.MATCH_NADI_WARNING),
                    icon = Icons.Outlined.Info,
                    tone = AppTheme.InfoColor
                )
            }
        }
    }
}

@Composable
private fun BhakootDoshaCard(result: MatchmakingResult) {
    val bhakootGuna = result.gunaAnalyses.find { it.gunaType == GunaType.BHAKOOT }
    val hasBhakootDosha = bhakootGuna?.obtainedPoints == 0.0

    MatchStatusCard(
        title = stringResource(StringKeyMatch.MATCH_BHAKOOT_DOSHA),
        subtitle = stringResource(StringKeyMatch.MATCH_FINANCIAL_HARMONY),
        icon = Icons.Outlined.CurrencyExchange,
        statusLabel = if (hasBhakootDosha) {
            stringResource(StringKeyMatch.MATCH_PRESENT)
        } else {
            stringResource(StringKeyMatch.MATCH_ABSENT)
        },
        statusColor = if (hasBhakootDosha) AppTheme.WarningColor else AppTheme.SuccessColor,
        background = if (hasBhakootDosha) AppTheme.WarningColor.copy(alpha = 0.05f) else AppTheme.CardBackground
    ) {
        bhakootGuna?.let { guna ->
            MatchPairRow(
                brideLabel = stringResource(StringKeyMatch.MATCH_BRIDE_RASHI),
                brideValue = guna.brideValue,
                groomLabel = stringResource(StringKeyMatch.MATCH_GROOM_RASHI),
                groomValue = guna.groomValue
            )
        }
    }
}

@Composable
private fun NakshatraSection(
    result: MatchmakingResult,
    brideChart: VedicChart?,
    groomChart: VedicChart?
) {
    Column(
        modifier = Modifier.padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        MatchSectionCard(
            title = stringResource(StringKeyMatch.MATCH_NAKSHATRA_COMPATIBILITY),
            subtitle = stringResource(StringKeyMatch.MATCH_BIRTH_STAR),
            icon = Icons.Outlined.AutoAwesome,
            accent = AppTheme.AccentSecondary
        ) {
            if (brideChart != null && groomChart != null) {
                NakshatraComparisonRow(
                    label = stringResource(StringKeyMatch.MATCH_BIRTH_NAKSHATRA),
                    brideValue = getNakshatraName(brideChart),
                    groomValue = getNakshatraName(groomChart)
                )
                NakshatraComparisonRow(
                    label = stringResource(StringKeyMatch.MATCH_NAKSHATRA_LORD),
                    brideValue = getNakshatraLord(brideChart),
                    groomValue = getNakshatraLord(groomChart)
                )
                NakshatraComparisonRow(
                    label = stringResource(StringKeyMatch.MATCH_PADA),
                    brideValue = getPada(brideChart),
                    groomValue = getPada(groomChart)
                )
                NakshatraComparisonRow(
                    label = stringResource(StringKeyMatch.MATCH_GANA),
                    brideValue = getGana(brideChart),
                    groomValue = getGana(groomChart)
                )
                NakshatraComparisonRow(
                    label = stringResource(StringKeyMatch.MATCH_YONI),
                    brideValue = getYoni(brideChart),
                    groomValue = getYoni(groomChart)
                )
            }
        }

        RajjuAnalysisCard(result)
        VedhaAnalysisCard(result)
        StreeDeerghCard(result, brideChart, groomChart)
    }
}

@Composable
private fun RajjuAnalysisCard(result: MatchmakingResult) {
    val hasRajjuDosha = !result.additionalFactors.rajjuCompatible

    MatchStatusCard(
        title = stringResource(StringKeyMatch.MATCH_RAJJU_MATCHING),
        subtitle = stringResource(StringKeyMatch.MATCH_LONGEVITY),
        icon = Icons.Outlined.Link,
        statusLabel = if (hasRajjuDosha) {
            stringResource(StringKeyMatch.MATCH_CONFLICT)
        } else {
            stringResource(StringKeyMatch.MATCH_COMPATIBLE)
        },
        statusColor = if (hasRajjuDosha) AppTheme.ErrorColor else AppTheme.SuccessColor,
        background = if (hasRajjuDosha) AppTheme.ErrorColor.copy(alpha = 0.05f) else AppTheme.CardBackground
    ) {
        KitBody(stringResource(StringKeyMatch.MATCH_RAJJU_DESCRIPTION))
    }
}

@Composable
private fun VedhaAnalysisCard(result: MatchmakingResult) {
    val hasVedha = result.additionalFactors.vedhaPresent

    MatchStatusCard(
        title = stringResource(StringKeyMatch.MATCH_VEDHA_ANALYSIS),
        subtitle = stringResource(StringKeyMatch.MATCH_OBSTRUCTION_CHECK),
        icon = Icons.Outlined.Block,
        statusLabel = if (hasVedha) {
            stringResource(StringKeyMatch.MATCH_PRESENT)
        } else {
            stringResource(StringKeyMatch.MATCH_NONE)
        },
        statusColor = if (hasVedha) AppTheme.WarningColor else AppTheme.SuccessColor,
        background = if (hasVedha) AppTheme.WarningColor.copy(alpha = 0.05f) else AppTheme.CardBackground
    ) {
        KitBody(stringResource(StringKeyMatch.MATCH_VEDHA_DESCRIPTION))
    }
}

@Composable
private fun StreeDeerghCard(
    result: MatchmakingResult,
    brideChart: VedicChart?,
    groomChart: VedicChart?
) {
    MatchSectionCard(
        title = stringResource(StringKeyMatch.MATCH_STREE_DEERGHA),
        subtitle = stringResource(StringKeyMatch.MATCH_PROSPERITY_FACTORS),
        icon = Icons.Outlined.WbTwilight
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap),
            verticalAlignment = Alignment.Top
        ) {
            StreeDeerghFactor(
                icon = Icons.Outlined.AccessTime,
                label = stringResource(StringKeyMatch.MATCH_STREE_DEERGHA_LABEL),
                value = stringResource(StringKeyMatch.MATCH_FAVORABLE),
                modifier = Modifier.weight(1f)
            )
            StreeDeerghFactor(
                icon = Icons.Outlined.TrendingUp,
                label = stringResource(StringKeyMatch.MATCH_MAHENDRA),
                value = stringResource(StringKeyMatch.MATCH_BENEFICIAL),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StreeDeerghFactor(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = AppTheme.SuccessColor,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            label,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S12,
            lineHeight = NeoVedicFontSizes.S16,
            color = AppTheme.TextMuted,
            textAlign = TextAlign.Center
        )
        Text(
            value,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S18,
            color = AppTheme.SuccessColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EnhancedRemediesSection(result: MatchmakingResult) {
    Column(
        modifier = Modifier.padding(horizontal = ScreenSpacing.ScreenHorizontal),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        MatchSectionCard(
            title = stringResource(StringKeyMatch.MATCH_SUGGESTED_REMEDIES),
            subtitle = stringResource(StringKeyMatch.MATCH_VEDIC_RECOMMENDATIONS),
            icon = Icons.Outlined.Spa,
            accent = AppTheme.LifeAreaHealth
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)) {
                result.remedies.forEachIndexed { index, remedy ->
                    RemedyItem(index + 1, remedy)
                }
            }
        }

        KitCard(
            background = AppTheme.InfoColor.copy(alpha = 0.07f),
            border = AppTheme.InfoColor.copy(alpha = 0.22f)
        ) {
            KitNote(
                text = stringResource(StringKeyMatch.MATCH_REMEDIES_DISCLAIMER),
                icon = Icons.Outlined.Info,
                tone = AppTheme.InfoColor
            )
        }
    }
}

@Composable
private fun EmptyMatchingState(
    hasBride: Boolean,
    hasGroom: Boolean,
    hasCharts: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
    ) {
        // Was a fixed 320dp Box, so in Nepali the two lines of copy ran past
        // the bottom edge. The column grows with its content instead.
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(AppTheme.ChipBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (hasCharts) Icons.Outlined.FavoriteBorder else Icons.Outlined.PersonAddAlt,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))

        Text(
            text = stringResource(
                when {
                    !hasCharts -> StringKeyMatch.MATCH_NO_CHARTS
                    !hasBride && !hasGroom -> StringKeyMatch.MATCH_SELECT_BOTH
                    !hasBride -> StringKeyMatch.MATCH_SELECT_BRIDE_PROFILE
                    !hasGroom -> StringKeyMatch.MATCH_SELECT_GROOM_PROFILE
                    else -> StringKeyMatch.MATCH_PREPARING_ANALYSIS
                }
            ),
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S24,
            lineHeight = NeoVedicFontSizes.S28,
            color = AppTheme.TextPrimary,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(
                when {
                    !hasCharts -> StringKeyMatch.MATCH_CREATE_CHARTS
                    !hasBride && !hasGroom -> StringKeyMatch.MATCH_SELECT_TAP_CARDS
                    !hasBride -> StringKeyMatch.MATCH_TAP_BRIDE_CARD
                    !hasGroom -> StringKeyMatch.MATCH_TAP_GROOM_CARD
                    else -> StringKeyMatch.MATCH_CALCULATING
                }
            ),
            fontFamily = PoppinsFontFamily,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnhancedProfileSelectorBottomSheet(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    charts: List<SavedChart>,
    selectedId: Long?,
    excludeId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableCharts = charts.filter { it.id != excludeId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppTheme.CardBackground,
        contentColor = AppTheme.TextPrimary,
        shape = RoundedCornerShape(
            topStart = NeoVedicTokens.CardCornerRadius,
            topEnd = NeoVedicTokens.CardCornerRadius
        ),
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(AppTheme.TextSubtle.copy(alpha = 0.35f))
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenSpacing.ScreenHorizontal)
                .padding(bottom = ScreenSpacing.ScreenBottom),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                KitIconBadge(icon = icon, color = accentColor)
                Spacer(modifier = Modifier.width(14.dp))
                // Title and count wrap freely. Clamped to one line the Nepali
                // titles ("वधूको कुण्डली छान्नुहोस्") lost their last word.
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = NeoVedicFontSizes.S22,
                        lineHeight = NeoVedicFontSizes.S28,
                        color = AppTheme.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                    Text(
                        text = stringResource(
                            StringKeyMatch.MATCH_CHARTS_AVAILABLE,
                            availableCharts.size
                        ),
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        lineHeight = NeoVedicFontSizes.S18,
                        color = AppTheme.TextMuted
                    )
                }
            }

            if (availableCharts.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
                ) {
                    Icon(
                        Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = AppTheme.TextSubtle,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = stringResource(StringKeyMatch.MATCH_NO_CHARTS_AVAILABLE),
                        fontFamily = PoppinsFontFamily,
                        fontSize = NeoVedicFontSizes.S14,
                        lineHeight = NeoVedicFontSizes.S22,
                        color = AppTheme.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
                ) {
                    items(availableCharts, key = { it.id }) { chart ->
                        ProfilePickerRow(
                            chart = chart,
                            selected = chart.id == selectedId,
                            accentColor = accentColor,
                            onClick = { onSelect(chart.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePickerRow(
    chart: SavedChart,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = if (selected) accentColor.copy(alpha = 0.08f) else Color.Transparent,
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
        border = BorderStroke(
            width = if (selected) 1.5.dp else NeoVedicTokens.BorderWidth,
            color = if (selected) accentColor else AppTheme.BorderColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KitBadge(
                text = chart.name.trim().firstOrNull()?.uppercase() ?: "?",
                color = if (selected) accentColor else AppTheme.TextMuted,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                // Saved names are free text and often two words; the old
                // one-line clamp truncated them right where they matter.
                Text(
                    text = chart.name,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S20,
                    color = AppTheme.TextPrimary
                )
                Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
                Text(
                    text = chart.location,
                    fontFamily = PoppinsFontFamily,
                    fontSize = NeoVedicFontSizes.S12,
                    lineHeight = NeoVedicFontSizes.S17,
                    color = AppTheme.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Spacer(modifier = Modifier.width(12.dp))
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = stringResource(StringKeyMatch.MATCH_SELECTED),
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Report generation functions moved to MatchmakingReportUtils.kt
 */

private fun getMoonPosition(chart: VedicChart) = chart.planetPositions.find {
    it.planet == Planet.MOON
}

@Composable
private fun getNakshatraName(chart: VedicChart): String {
    val language = LocalLanguage.current
    return getMoonPosition(chart)?.nakshatra?.getLocalizedName(language) ?: stringResource(StringKeyMatch.MISC_UNKNOWN)
}

@Composable
private fun getRashiName(chart: VedicChart): String {
    val unknownText = stringResource(StringKeyMatch.MISC_UNKNOWN)
    val language = LocalLanguage.current
    val moonPosition = getMoonPosition(chart) ?: return unknownText
    return moonPosition.sign.getLocalizedName(language)
}

@Composable
private fun getPada(chart: VedicChart): String {
    val unknownText = stringResource(StringKeyMatch.MISC_UNKNOWN)
    val moonPosition = getMoonPosition(chart) ?: return unknownText
    return stringResource(StringKeyMatch.MATCH_PADA_NUMBER, moonPosition.nakshatraPada)
}

@Composable
private fun getNakshatraLord(chart: VedicChart): String {
    val unknownText = stringResource(StringKeyMatch.MISC_UNKNOWN)
    val language = LocalLanguage.current
    val moonPosition = getMoonPosition(chart) ?: return unknownText
    return moonPosition.nakshatra.ruler.getLocalizedName(language)
}

@Composable
private fun getGana(chart: VedicChart): String {
    val unknownText = stringResource(StringKeyMatch.MISC_UNKNOWN)
    val language = LocalLanguage.current
    val moonPosition = getMoonPosition(chart) ?: return unknownText
    // Use centralized VedicAstrologyUtils for consistent Gana lookup
    return VedicAstrologyUtils.getGanaDisplayName(moonPosition.nakshatra, language)
}

@Composable
private fun getYoni(chart: VedicChart): String {
    val unknownText = stringResource(StringKeyMatch.MISC_UNKNOWN)
    val language = LocalLanguage.current
    val moonPosition = getMoonPosition(chart) ?: return unknownText
    // Use centralized VedicAstrologyUtils for consistent Yoni lookup
    return VedicAstrologyUtils.getYoniDisplayName(moonPosition.nakshatra, language)
}




