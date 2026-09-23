package com.jyotish.sakha.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChildFriendly
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.prashna.*
import com.jyotish.sakha.ephemeris.prashna.PrashnaCalculator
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
import com.jyotish.sakha.ui.components.common.NeoVedicChoicePill
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

/**
 * UI State for Prashna Screen
 */
private sealed interface PrashnaUiState {
    data object Initial : PrashnaUiState
    data object Loading : PrashnaUiState
    data class Success(val result: PrashnaResult) : PrashnaUiState
    data class Error(val message: String) : PrashnaUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrashnaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val currentLang = currentLanguage()

    var question by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(PrashnaCategory.YES_NO) }
    var uiState by remember { mutableStateOf<PrashnaUiState>(PrashnaUiState.Initial) }

    // Location from chart or defaults
    val latitude = remember(chart) { chart?.birthData?.latitude ?: 28.6139 }
    val longitude = remember(chart) { chart?.birthData?.longitude ?: 77.2090 }
    val fallbackLocationName = stringResource(StringKeyAnalysis.PRASHNA_CURRENT_LOCATION)
    val timezone = remember(chart) {
        chart?.birthData?.timezone?.takeIf { it.isNotBlank() } ?: ZoneId.systemDefault().id
    }
    val locationName = remember(chart, fallbackLocationName) {
        chart?.birthData?.location?.takeIf { it.isNotBlank() } ?: fallbackLocationName
    }

    val calculator = remember(context) { PrashnaCalculator(context) }
    val analyzeErrorMessage = stringResource(StringKeyAnalysis.PRASHNA_ANALYZE_ERROR)

    DisposableEffect(calculator) {
        onDispose { calculator.close() }
    }

    val performAnalysis: () -> Unit = remember(calculator, question, selectedCategory, latitude, longitude, timezone, analyzeErrorMessage, currentLang) {
        {
            if (question.isNotBlank()) {
                scope.launch {
                    uiState = PrashnaUiState.Loading
                    try {
                        withContext(Dispatchers.IO) {
                            val result = calculator.generatePrashnaChart(
                                question = question.trim(),
                                category = selectedCategory,
                                latitude = latitude,
                                longitude = longitude,
                                timezone = timezone,
                                language = currentLang
                            )
                            uiState = PrashnaUiState.Success(result)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        uiState = PrashnaUiState.Error(e.message ?: analyzeErrorMessage)
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyAnalysis.PRASHNA_KUNDALI),
                onBack = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onBack()
                },
                actions = {
                    if (uiState is PrashnaUiState.Success) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                question = ""
                                uiState = PrashnaUiState.Initial
                            }
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = stringResource(StringKeyAnalysis.PRASHNA_NEW_QUESTION),
                                tint = AppTheme.TextPrimary
                            )
                        }
                    }
                }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            label = "prashna_state"
        ) { state ->
            when (state) {
                is PrashnaUiState.Initial -> {
                    PrashnaInputContent(
                        question = question,
                        onQuestionChange = { question = it },
                        selectedCategory = selectedCategory,
                        onCategoryChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedCategory = it
                        },
                        locationName = locationName,
                        onAnalyze = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            performAnalysis()
                        }
                    )
                }
                is PrashnaUiState.Loading -> {
                    PrashnaLoadingContent()
                }
                is PrashnaUiState.Success -> {
                    PrashnaResultContent(result = state.result)
                }
                is PrashnaUiState.Error -> {
                    PrashnaErrorContent(
                        message = state.message,
                        onRetry = performAnalysis
                    )
                }
            }
        }
    }
}

@Composable
private fun PrashnaInputContent(
    question: String,
    onQuestionChange: (String) -> Unit,
    selectedCategory: PrashnaCategory,
    onCategoryChange: (PrashnaCategory) -> Unit,
    locationName: String,
    onAnalyze: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Every card used to carry its own `padding(horizontal = 16, vertical = 8)`
        // while the list spaced them by 4: 20dp between cards, 16dp gutters that
        // the list itself knew nothing about. The list owns both now.
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "header") {
            PrashnaHeaderCard()
        }

        item(key = "question_input") {
            QuestionInputCard(
                question = question,
                onQuestionChange = onQuestionChange,
                onSubmit = onAnalyze
            )
        }

        item(key = "category_selector") {
            CategorySelectorCard(
                selectedCategory = selectedCategory,
                onCategoryChange = onCategoryChange
            )
        }

        item(key = "location_info") {
            LocationInfoCard(locationName = locationName)
        }

        item(key = "analyze_button") {
            AnalyzeButton(
                enabled = question.isNotBlank(),
                onClick = onAnalyze
            )
        }

        item(key = "instructions") {
            PrashnaInstructionsCard()
        }
    }
}

@Composable
private fun PrashnaHeaderCard() {
    KitCard(
        background = AppTheme.AccentTeal.copy(alpha = 0.07f),
        border = AppTheme.AccentTeal.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyAnalysis.PRASHNA_KUNDALI),
            meta = stringResource(StringKeyAnalysis.PRASHNA_HORARY),
            badge = {
                KitIconBadge(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    color = AppTheme.AccentTeal,
                    size = 48.dp
                )
            }
        )
        KitBody(text = stringResource(StringKeyAnalysis.PRASHNA_INTRO))
    }
}

@Composable
private fun QuestionInputCard(
    question: String,
    onQuestionChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    KitCard {
        KitFieldLabel(
            text = stringResource(StringKeyAnalysis.PRASHNA_YOUR_QUESTION),
            color = AppTheme.AccentPrimary
        )

        OutlinedTextField(
            value = question,
            onValueChange = onQuestionChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = stringResource(StringKeyAnalysis.PRASHNA_QUESTION_HINT),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S15,
                    color = AppTheme.TextMuted
                )
            },
            textStyle = androidx.compose.ui.text.TextStyle(
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextPrimary
            ),
            minLines = 3,
            maxLines = 6,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { if (question.isNotBlank()) onSubmit() }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppTheme.AccentPrimary,
                unfocusedBorderColor = AppTheme.BorderColor,
                cursorColor = AppTheme.AccentPrimary,
                focusedTextColor = AppTheme.TextPrimary,
                unfocusedTextColor = AppTheme.TextPrimary,
                focusedContainerColor = AppTheme.CardBackgroundElevated,
                unfocusedContainerColor = AppTheme.CardBackgroundElevated
            ),
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
        )

        Text(
            text = stringResource(StringKeyAnalysis.PRASHNA_QUESTION_HELP),
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S19,
            color = AppTheme.TextMuted
        )
    }
}

@Composable
private fun CategorySelectorCard(
    selectedCategory: PrashnaCategory,
    onCategoryChange: (PrashnaCategory) -> Unit
) {
    val categories = remember { PrashnaCategory.entries.toList() }
    val language = currentLanguage()

    KitCard {
        KitFieldLabel(
            text = stringResource(StringKeyAnalysis.PRASHNA_CATEGORY),
            color = AppTheme.AccentPrimary
        )

        // Fifteen categories in a LazyRow meant the user had to scroll a strip
        // blind to find one. They wrap now, so the whole set is visible at once.
        ChipFlowRow {
            categories.forEach { category ->
                NeoVedicChoicePill(
                    selected = category == selectedCategory,
                    onClick = { onCategoryChange(category) },
                    label = {
                        Text(
                            text = category.getLocalizedName(language),
                            fontFamily = SpaceGroteskFamily,
                            fontSize = NeoVedicFontSizes.S14
                        )
                    },
                    leadingIcon = {
                        Icon(
                            getCategoryIcon(category),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppTheme.AccentTeal.copy(alpha = 0.2f),
                        selectedLabelColor = AppTheme.AccentTeal,
                        selectedLeadingIconColor = AppTheme.AccentTeal,
                        containerColor = AppTheme.ChipBackground,
                        labelColor = AppTheme.TextSecondary,
                        iconColor = AppTheme.TextMuted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = category == selectedCategory,
                        borderColor = Color.Transparent,
                        selectedBorderColor = AppTheme.AccentTeal.copy(alpha = 0.5f)
                    )
                )
            }
        }

        KitInnerDivider()

        Text(
            text = selectedCategory.getLocalizedName(language),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S21,
            color = AppTheme.AccentTeal
        )
        KitBody(text = selectedCategory.getLocalizedDescription(language))
    }
}

@Composable
private fun LocationInfoCard(locationName: String) {
    KitCard {
        KitFieldLabel(text = stringResource(StringKeyAnalysis.PRASHNA_LOCATION))
        KitCardHeader(
            title = locationName,
            meta = stringResource(StringKeyAnalysis.PRASHNA_TIME_NOW),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.MyLocation,
                    color = AppTheme.InfoColor,
                    size = 44.dp
                )
            }
        )
    }
}

@Composable
private fun AnalyzeButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        // The button used to add its own 16dp gutter on top of the list's;
        // the list pads it now, and the height is a minimum rather than a
        // fixed 56dp so the label survives a large system font scale.
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppTheme.AccentTeal,
            disabledContainerColor = AppTheme.AccentTeal.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        enabled = enabled
    ) {
        Icon(
            Icons.Outlined.Psychology,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = if (enabled) AppTheme.ButtonText else AppTheme.ButtonText.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(StringKeyAnalysis.PRASHNA_ANALYZE),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S15,
            letterSpacing = 0.6.sp,
            color = if (enabled) AppTheme.ButtonText else AppTheme.ButtonText.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun PrashnaInstructionsCard() {
    var isExpanded by remember { mutableStateOf(false) }
    val rotationAngle by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(300),
        label = "expand_rotation"
    )

    val instructions = listOf(
        stringResource(StringKeyAnalysis.PRASHNA_INST_1),
        stringResource(StringKeyAnalysis.PRASHNA_INST_2),
        stringResource(StringKeyAnalysis.PRASHNA_INST_3),
        stringResource(StringKeyAnalysis.PRASHNA_INST_4),
        stringResource(StringKeyAnalysis.PRASHNA_INST_5)
    )

    KitCard(onClick = { isExpanded = !isExpanded }) {
        KitCardHeader(
            title = stringResource(StringKeyAnalysis.PRASHNA_ABOUT),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Info,
                    color = AppTheme.InfoColor,
                    size = 44.dp
                )
            },
            trailing = {
                Icon(
                    Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) {
                        stringResource(StringKeyMatch.MISC_COLLAPSE)
                    } else {
                        stringResource(StringKeyMatch.MISC_EXPAND)
                    },
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotationAngle)
                )
            }
        )

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()
            instructions.forEachIndexed { index, instruction ->
                KitBullet(
                    text = instruction,
                    marker = "${(index + 1).localized()}.",
                    markerColor = AppTheme.InfoColor
                )
            }
        }
    }
}

/**
 * The shared shape of the loading and error states.
 *
 * Both centred a column in a full-screen Box with a flat 32dp pad, which let
 * a long error message run nearly edge to edge at 14sp.
 */
@Composable
private fun PrashnaStateBlock(
    title: String,
    body: String,
    icon: ImageVector? = null,
    tint: Color = AppTheme.AccentTeal,
    action: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(56.dp)
            )
        } else {
            CircularProgressIndicator(
                color = tint,
                strokeWidth = 3.dp,
                modifier = Modifier.size(52.dp)
            )
        }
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
        if (action != null) {
            Spacer(modifier = Modifier.height(ScreenSpacing.SectionGap))
            action()
        }
    }
}

@Composable
private fun PrashnaLoadingContent() {
    PrashnaStateBlock(
        title = stringResource(StringKeyAnalysis.PRASHNA_ANALYZING),
        body = stringResource(StringKeyAnalysis.PRASHNA_CALCULATING)
    )
}

@Composable
private fun PrashnaErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    PrashnaStateBlock(
        title = stringResource(StringKeyAnalysis.PRASHNA_ANALYSIS_FAILED),
        body = message,
        icon = Icons.Outlined.ErrorOutline,
        tint = AppTheme.ErrorColor
    ) {
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = AppTheme.AccentTeal),
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            modifier = Modifier.heightIn(min = 52.dp)
        ) {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Text(
                text = stringResource(StringKey.BTN_TRY_AGAIN),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                color = AppTheme.ButtonText
            )
        }
    }
}

@Composable
private fun PrashnaResultContent(result: PrashnaResult) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "verdict") {
            VerdictCard(result = result)
        }

        item(key = "question_summary") {
            QuestionSummaryCard(result = result)
        }

        item(key = "moon_analysis") {
            MoonAnalysisCard(moonAnalysis = result.moonAnalysis)
        }

        item(key = "lagna_analysis") {
            LagnaAnalysisCard(lagnaAnalysis = result.lagnaAnalysis)
        }

        if (result.timingPrediction.willEventOccur) {
            item(key = "timing") {
                TimingPredictionCard(timing = result.timingPrediction)
            }
        }

        if (result.specialYogas.isNotEmpty()) {
            item(key = "yogas") {
                SpecialYogasCard(yogas = result.specialYogas)
            }
        }

        item(key = "factors") {
            FactorsCard(judgment = result.judgment)
        }

        if (result.recommendations.isNotEmpty()) {
            item(key = "recommendations") {
                RecommendationsCard(recommendations = result.recommendations)
            }
        }
    }
}

/**
 * The answer.
 *
 * The confidence and certainty badges sat side by side under `softWrap = false`,
 * so at Nepali lengths each was measured at the width of its longest syllable
 * and broke anyway. They wrap as tags now, and nothing in this card is clamped.
 */
@Composable
private fun VerdictCard(result: PrashnaResult) {
    val language = currentLanguage()
    val verdictColor = getVerdictColor(result.judgment.verdict)
    val verdictIcon = getVerdictIcon(result.judgment.verdict)
    val confidenceColor = when {
        result.confidence >= 70 -> AppTheme.SuccessColor
        result.confidence >= 50 -> AppTheme.WarningColor
        else -> AppTheme.TextMuted
    }

    KitCard(
        background = verdictColor.copy(alpha = 0.07f),
        border = verdictColor.copy(alpha = 0.24f),
        padding = 24.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            KitIconBadge(
                icon = verdictIcon,
                color = verdictColor,
                size = 72.dp
            )

            Text(
                text = result.judgment.verdict.getLocalizedName(language),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S28,
                lineHeight = NeoVedicFontSizes.S34,
                color = verdictColor,
                textAlign = TextAlign.Center
            )

            ChipFlowRow(horizontalSpacing = 8.dp, verticalSpacing = 8.dp) {
                VerdictTag(
                    text = stringResource(StringKeyAnalysis.PRASHNA_CONFIDENCE, result.confidence.localized()),
                    color = confidenceColor
                )
                VerdictTag(
                    text = result.judgment.certaintyLevel.getLocalizedName(language),
                    color = AppTheme.InfoColor
                )
            }

            Text(
                text = result.judgment.primaryReason,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        ScoreIndicator(score = result.judgment.overallScore)
    }
}

@Composable
private fun VerdictTag(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            color.copy(alpha = 0.30f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = color
        )
    }
}

/**
 * The -100..+100 judgment scale.
 *
 * Three labels used to share one `SpaceBetween` row — "Unfavourable", the
 * score and "Favourable" — so in Nepali the two ends collided with the middle.
 * The score has its own line above the bar; the ends split the row evenly.
 */
@Composable
private fun ScoreIndicator(score: Int) {
    val normalizedScore = ((score + 100) / 2f) / 100f
    val scoreColor = when {
        score >= 50 -> AppTheme.SuccessColor
        score >= 20 -> com.jyotish.sakha.ui.theme.SuccessDark
        score >= -20 -> AppTheme.WarningColor
        score >= -50 -> com.jyotish.sakha.ui.theme.WarningDark
        else -> AppTheme.ErrorColor
    }

    Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
        Text(
            text = stringResource(StringKeyAnalysis.PRASHNA_SCORE, score.localized()),
            modifier = Modifier.fillMaxWidth(),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = scoreColor,
            textAlign = TextAlign.Center
        )

        KitMeter(
            fraction = normalizedScore.coerceIn(0.02f, 1f),
            color = scoreColor,
            height = 8.dp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            Text(
                text = stringResource(StringKeyAnalysis.PRASHNA_UNFAVORABLE),
                modifier = Modifier.weight(1f),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted
            )
            Text(
                text = stringResource(StringKeyAnalysis.PRASHNA_FAVORABLE),
                modifier = Modifier.weight(1f),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun QuestionSummaryCard(result: PrashnaResult) {
    val language = currentLanguage()

    KitCard {
        KitFieldLabel(
            text = stringResource(StringKeyAnalysis.PRASHNA_QUESTION_DETAILS),
            color = AppTheme.AccentTeal
        )

        Text(
            text = "“${result.question}”",
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S20,
            lineHeight = NeoVedicFontSizes.S28,
            color = AppTheme.TextPrimary
        )

        KitInnerDivider()

        // Two `weight(1f)` chips clamped to one line each: a category name and
        // a timestamp took half the screen apiece and ellipsised. Data rows.
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_CATEGORY),
            value = result.category.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_TIME_NOW),
            value = result.questionTime.formatLocalized(DateFormat.TIME_ONLY)
        )
    }
}

@Composable
private fun MoonAnalysisCard(moonAnalysis: MoonAnalysis) {
    val language = currentLanguage()
    val strengthColor = getMoonStrengthColor(moonAnalysis.moonStrength)

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAnalysis.PRASHNA_MOON_ANALYSIS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.NightsStay,
                    color = AppTheme.AccentPrimary,
                    size = 44.dp
                )
            },
            // The strength verdict used to sit at the end of the title row
            // under `softWrap = false`. Own baseline, cannot be squeezed.
            status = {
                StatusLine(
                    label = moonAnalysis.moonStrength.getLocalizedName(language),
                    color = strengthColor
                )
            }
        )

        // Six values in three rows of two half-width tiles, each clamped to a
        // single line, so "Purva Bhadrapada Pada 3" ellipsised to "Purva Bha…".
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_SIGN),
            value = moonAnalysis.moonSign.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKey.VARSHAPHALA_HOUSE),
            value = moonAnalysis.moonHouse.localized()
        )
        KitDataRow(
            label = stringResource(StringKey.CHART_NAKSHATRA),
            value = stringResource(
                StringKey.NAKSHATRA_PADA_ACCESSIBILITY,
                moonAnalysis.nakshatra.localizedName(),
                moonAnalysis.nakshatraPada.localized()
            )
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_NAKSHATRA_LORD),
            value = moonAnalysis.nakshatraLord.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_PHASE),
            value = if (moonAnalysis.isWaxing) {
                stringResource(StringKeyAnalysis.UI_WAXING)
            } else {
                stringResource(StringKeyAnalysis.UI_WANING)
            }
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_TITHI),
            value = moonAnalysis.tithiName
        )

        if (moonAnalysis.isVoidOfCourse) {
            KitNote(
                text = stringResource(StringKeyAnalysis.PRASHNA_MOON_VOID),
                icon = Icons.Filled.Warning,
                tone = AppTheme.WarningColor
            )
        }

        KitInnerDivider()

        KitBody(text = moonAnalysis.interpretation)
    }
}

@Composable
private fun LagnaAnalysisCard(lagnaAnalysis: LagnaAnalysis) {
    val language = currentLanguage()
    val housePositionFormat = stringResource(StringKeyAnalysis.UI_IN_HOUSE_FMT)

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAnalysis.PRASHNA_LAGNA_ANALYSIS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.TrendingUp,
                    color = AppTheme.AccentPrimary,
                    size = 44.dp
                )
            }
        )

        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_RISING_SIGN),
            value = lagnaAnalysis.lagnaSign.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_LAGNA_LORD),
            value = lagnaAnalysis.lagnaLord.getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_LORD_POSITION),
            value = String.format(housePositionFormat, lagnaAnalysis.lagnaLordPosition.house)
        )
        KitDataRow(
            label = stringResource(StringKeyAnalysis.PRASHNA_CONDITION),
            value = lagnaAnalysis.lagnaCondition.getLocalizedName(language)
        )

        if (lagnaAnalysis.planetsInLagna.isNotEmpty()) {
            KitNote(
                text = stringResource(StringKeyAnalysis.PRASHNA_PLANETS_IN_LAGNA_TEMPLATE)
                    .format(lagnaAnalysis.planetsInLagna.joinToString { it.planet.getLocalizedName(language) }),
                icon = Icons.Outlined.Info,
                tone = AppTheme.InfoColor
            )
        }

        KitInnerDivider()

        KitBody(text = lagnaAnalysis.interpretation)
    }
}

@Composable
private fun TimingPredictionCard(timing: TimingPrediction) {
    val language = currentLanguage()

    KitCard(
        background = AppTheme.AccentTeal.copy(alpha = 0.07f),
        border = AppTheme.AccentTeal.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyAnalysis.PRASHNA_TIMING),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Schedule,
                    color = AppTheme.AccentTeal,
                    size = 44.dp
                )
            },
            status = {
                StatusLine(
                    label = timing.timingMethod.getLocalizedName(language),
                    color = AppTheme.AccentTeal
                )
            }
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Text(
                text = timing.estimatedTime,
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S28,
                lineHeight = NeoVedicFontSizes.S34,
                color = AppTheme.AccentTeal,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(StringKeyAnalysis.PRASHNA_ESTIMATED_TIMEFRAME),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }

        KitInnerDivider()

        KitNote(
            text = stringResource(StringKeyAnalysis.PRASHNA_CONFIDENCE, timing.confidence.localized()),
            icon = Icons.Outlined.Info,
            tone = AppTheme.AccentTeal
        )

        KitBody(text = timing.explanation)
    }
}

@Composable
private fun SpecialYogasCard(yogas: List<PrashnaYoga>) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAnalysis.PRASHNA_SPECIAL_YOGAS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.AutoAwesome,
                    color = AppTheme.AccentGold,
                    size = 44.dp
                )
            }
        )

        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            yogas.forEach { yoga ->
                YogaItem(yoga = yoga)
            }
        }
    }
}

@Composable
private fun YogaItem(yoga: PrashnaYoga) {
    val color = if (yoga.isPositive) AppTheme.SuccessColor else AppTheme.ErrorColor
    val icon = if (yoga.isPositive) Icons.Filled.CheckCircle else Icons.Filled.Warning

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = color.copy(alpha = 0.07f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            color.copy(alpha = 0.22f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            // The name and its strength stars shared a centre-aligned row, so
            // a three-word yoga name pushed the stars off the edge.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .size(18.dp)
                )
                Text(
                    text = yoga.name,
                    modifier = Modifier.weight(1f),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    lineHeight = NeoVedicFontSizes.S21,
                    color = AppTheme.TextPrimary
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    repeat(yoga.strength) {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = null,
                            tint = AppTheme.AccentGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Text(
                text = yoga.description,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S19,
                color = AppTheme.TextMuted
            )
            KitBody(text = yoga.interpretation)
        }
    }
}

@Composable
private fun FactorsCard(judgment: PrashnaJudgment) {
    KitCard {
        if (judgment.supportingFactors.isNotEmpty()) {
            KitFieldLabel(
                text = stringResource(StringKeyAnalysis.PRASHNA_SUPPORTING_FACTORS),
                color = AppTheme.SuccessColor
            )
            // These were capped at five with no way to see the rest.
            judgment.supportingFactors.forEach { factor ->
                KitBullet(
                    text = factor,
                    icon = Icons.Filled.Check,
                    markerColor = AppTheme.SuccessColor
                )
            }
        }

        if (judgment.opposingFactors.isNotEmpty()) {
            if (judgment.supportingFactors.isNotEmpty()) {
                KitInnerDivider()
            }
            KitFieldLabel(
                text = stringResource(StringKeyAnalysis.PRASHNA_CHALLENGES),
                color = AppTheme.ErrorColor
            )
            judgment.opposingFactors.forEach { factor ->
                KitBullet(
                    text = factor,
                    icon = Icons.Filled.Close,
                    markerColor = AppTheme.ErrorColor
                )
            }
        }
    }
}

@Composable
private fun RecommendationsCard(recommendations: List<String>) {
    KitCard(
        background = AppTheme.InfoColor.copy(alpha = 0.07f),
        border = AppTheme.InfoColor.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyAnalysis.PRASHNA_RECOMMENDATIONS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Lightbulb,
                    color = AppTheme.InfoColor,
                    size = 44.dp
                )
            }
        )
        recommendations.forEachIndexed { index, rec ->
            KitBullet(
                text = rec,
                marker = "${(index + 1).localized()}.",
                markerColor = AppTheme.InfoColor
            )
        }
    }
}

// Helper functions
private fun getCategoryIcon(category: PrashnaCategory): ImageVector {
    return when (category) {
        PrashnaCategory.YES_NO -> Icons.Outlined.HelpOutline
        PrashnaCategory.CAREER -> Icons.Outlined.Work
        PrashnaCategory.MARRIAGE -> Icons.Outlined.Favorite
        PrashnaCategory.CHILDREN -> Icons.Outlined.ChildFriendly
        PrashnaCategory.HEALTH -> Icons.Outlined.LocalHospital
        PrashnaCategory.WEALTH -> Icons.Outlined.MonetizationOn
        PrashnaCategory.PROPERTY -> Icons.Outlined.Home
        PrashnaCategory.TRAVEL -> Icons.Outlined.Flight
        PrashnaCategory.EDUCATION -> Icons.Outlined.School
        PrashnaCategory.LEGAL -> Icons.Outlined.Gavel
        PrashnaCategory.LOST_OBJECT -> Icons.Outlined.Search
        PrashnaCategory.RELATIONSHIP -> Icons.Outlined.Favorite
        PrashnaCategory.BUSINESS -> Icons.Outlined.Business
        PrashnaCategory.SPIRITUAL -> Icons.Outlined.SelfImprovement
        PrashnaCategory.GENERAL -> Icons.Outlined.Star
    }
}

private fun getVerdictColor(verdict: PrashnaVerdict): Color {
    return when (verdict) {
        PrashnaVerdict.STRONGLY_YES -> com.jyotish.sakha.ui.theme.SuccessDark
        PrashnaVerdict.YES -> com.jyotish.sakha.ui.theme.SuccessDark
        PrashnaVerdict.LIKELY_YES -> com.jyotish.sakha.ui.theme.SuccessDark
        PrashnaVerdict.UNCERTAIN -> com.jyotish.sakha.ui.theme.WarningDark
        PrashnaVerdict.TIMING_DEPENDENT -> com.jyotish.sakha.ui.theme.WarningDark
        PrashnaVerdict.LIKELY_NO -> com.jyotish.sakha.ui.theme.WarningDark
        PrashnaVerdict.NO -> com.jyotish.sakha.ui.theme.MarsRed
        PrashnaVerdict.STRONGLY_NO -> com.jyotish.sakha.ui.theme.MarsRed
    }
}

private fun getVerdictIcon(verdict: PrashnaVerdict): ImageVector {
    return when (verdict) {
        PrashnaVerdict.STRONGLY_YES,
        PrashnaVerdict.YES,
        PrashnaVerdict.LIKELY_YES -> Icons.Outlined.ThumbUp

        PrashnaVerdict.UNCERTAIN,
        PrashnaVerdict.TIMING_DEPENDENT -> Icons.Outlined.HelpOutline

        PrashnaVerdict.LIKELY_NO,
        PrashnaVerdict.NO,
        PrashnaVerdict.STRONGLY_NO -> Icons.Outlined.ThumbDown
    }
}

private fun getMoonStrengthColor(strength: MoonStrength): Color {
    return when (strength) {
        MoonStrength.EXCELLENT -> com.jyotish.sakha.ui.theme.SuccessDark
        MoonStrength.GOOD -> com.jyotish.sakha.ui.theme.SuccessDark
        MoonStrength.AVERAGE -> com.jyotish.sakha.ui.theme.WarningDark
        MoonStrength.WEAK -> com.jyotish.sakha.ui.theme.WarningDark
        MoonStrength.VERY_WEAK -> com.jyotish.sakha.ui.theme.MarsRed
        MoonStrength.AFFLICTED -> com.jyotish.sakha.ui.theme.MarsRed
    }
}
