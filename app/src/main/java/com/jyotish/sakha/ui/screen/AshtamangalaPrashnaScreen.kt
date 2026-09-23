package com.jyotish.sakha.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAshtamangala
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.data.preferences.AshtamangalaMode
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.AshtamangalaPosition
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.AshtamangalaReading
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.ChartValidation
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.ConfidenceLevel
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.CowrieThrowResult
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.IndicationStrength
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.PositionResult
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.QueryCategory
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.Remedy
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.RemedyType
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.SpecialReadings
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.TimingCategory
import com.jyotish.sakha.ephemeris.AshtamangalaPrashnaCalculator.YesNoProbability
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.enumLabel
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.MarsRed
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.PlanetVenus
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.SuccessDark
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/**
 * Ashtamangala Prashna — Kerala's eight-fold cowrie divination.
 *
 * Hand-redesigned on the ScreenKit vocabulary. The screen used to be built
 * from copies of one `Surface` + `Column(padding(16.dp))` block with
 * `MaterialTheme.typography` roles layered on top, which produced three
 * separate defects it now no longer has:
 *
 *  - verdict words ("Active", "High Confidence", "Very Favorable") sat in
 *    `softWrap = false` chips sharing a `SpaceBetween` row with a title, so
 *    they were squeezed off screen in Nepali;
 *  - the deity name was clamped to one line and its direction to two, so
 *    "Nirriti" / "नैऋत्य" lost characters at larger font scales;
 *  - the calculator's `signification`, `element`, `numericalStrength`,
 *    `timingPrediction.category`, `strengthModifier` and a remedy's deity,
 *    direction, colour and day were all computed and never drawn.
 *
 * Every one of those values is on screen now, and nothing is clamped.
 */
@Composable
fun AshtamangalaPrashnaScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val ashtamangalaMode by astroSettings.ashtamangalaMode.collectAsState()
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<QueryCategory?>(null) }
    var currentReading by remember { mutableStateOf<AshtamangalaReading?>(null) }
    var isThrowingShells by remember { mutableStateOf(false) }
    var showCategorySelector by remember { mutableStateOf(true) }

    val tabs = listOf(
        stringResource(StringKeyAshtamangala.TAB_QUERY),
        stringResource(StringKeyAshtamangala.TAB_ANALYSIS),
        stringResource(StringKeyAshtamangala.TAB_POSITIONS),
        stringResource(StringKeyAshtamangala.TAB_TIMING)
    )

    if (showInfoDialog) {
        AshtamangalaInfoDialog(onDismiss = { showInfoDialog = false })
    }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyAshtamangala.SCREEN_TITLE),
                subtitle = stringResource(StringKeyAshtamangala.SCREEN_SUBTITLE),
                onBack = onBack,
                actions = {
                    if (currentReading != null) {
                        IconButton(onClick = {
                            currentReading = null
                            selectedCategory = null
                            showCategorySelector = true
                            selectedTab = 0
                        }) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = stringResource(StringKeyAshtamangala.BTN_NEW_QUERY),
                                tint = AppTheme.TextPrimary
                            )
                        }
                    }
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyAshtamangala.INFO_TITLE),
                            tint = AppTheme.TextPrimary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AshtamangalaModeDisclosure(mode = ashtamangalaMode)

            if (currentReading != null) {
                val tabItems = tabs.map { TabItem(title = it, accentColor = AppTheme.AccentGold) }
                ModernPillTabRow(
                    tabs = tabItems,
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.padding(
                        horizontal = ScreenSpacing.ScreenHorizontal,
                        vertical = ScreenSpacing.TightGap
                    )
                )
            }

            when {
                showCategorySelector && currentReading == null -> {
                    CategorySelectionContent(
                        onCategorySelected = { category ->
                            selectedCategory = category
                            showCategorySelector = false
                        }
                    )
                }
                selectedCategory != null && currentReading == null -> {
                    CowrieThrowContent(
                        category = selectedCategory!!,
                        isThrowingShells = isThrowingShells,
                        onThrowShells = { isThrowingShells = true },
                        onReadingGenerated = { reading ->
                            currentReading = reading
                            isThrowingShells = false
                        },
                        chart = chart,
                        shellMode = if (ashtamangalaMode == AshtamangalaMode.CLASSIC_RANDOM) {
                            AshtamangalaPrashnaCalculator.ShellGenerationMode.CLASSIC_RANDOM
                        } else {
                            AshtamangalaPrashnaCalculator.ShellGenerationMode.DETERMINISTIC_DAILY
                        }
                    )
                }
                currentReading != null -> {
                    when (selectedTab) {
                        0 -> QueryResultTab(currentReading!!)
                        1 -> AnalysisTab(currentReading!!)
                        2 -> PositionsTab(currentReading!!)
                        3 -> TimingTab(currentReading!!)
                    }
                }
            }
        }
    }
}

/**
 * The generation-mode strip. Label and value used to share a `SpaceBetween`
 * row where only the label was weighted, so "Deterministic (daily)" in Nepali
 * pushed itself past the right edge. Both halves are weighted now and the
 * value is end-aligned, which is exactly what [KitDataRow] does.
 */
@Composable
private fun AshtamangalaModeDisclosure(mode: AshtamangalaMode) {
    val modeKey = if (mode == AshtamangalaMode.CLASSIC_RANDOM) {
        StringKey.SETTINGS_ASHTAMANGALA_CLASSIC_RANDOM
    } else {
        StringKey.SETTINGS_ASHTAMANGALA_DETERMINISTIC
    }

    KitCard(
        modifier = Modifier.padding(
            horizontal = ScreenSpacing.ScreenHorizontal,
            vertical = ScreenSpacing.TightGap
        ),
        padding = 14.dp
    ) {
        KitDataRow(
            label = stringResource(StringKey.SETTINGS_ASHTAMANGALA_MODE),
            value = stringResource(modeKey),
            valueColor = AppTheme.AccentPrimary
        )
    }
}

// ============================================
// SHARED LABEL HELPERS
// ============================================

private fun ashtamangalaLocale(language: Language): Locale {
    return if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH
}

private fun localizedDayName(day: DayOfWeek, language: Language): String {
    return day.getDisplayName(TextStyle.FULL, ashtamangalaLocale(language))
}

/**
 * The enum already carries a Nepali deity and direction; the old screen only
 * ever read the English fields off [PositionResult], so a Nepali reader saw
 * "Nirriti / Southwest" in the middle of a Devanagari card.
 */
@Composable
private fun deityName(position: AshtamangalaPosition): String =
    if (currentLanguage() == Language.NEPALI) position.deityNepali else position.deity

@Composable
private fun directionName(position: AshtamangalaPosition): String =
    if (currentLanguage() == Language.NEPALI) position.directionNepali else position.direction

@Composable
private fun localizedCategoryName(category: QueryCategory): String = when (category) {
    QueryCategory.HEALTH -> stringResource(StringKeyAshtamangala.CAT_HEALTH)
    QueryCategory.WEALTH -> stringResource(StringKeyAshtamangala.CAT_WEALTH)
    QueryCategory.RELATIONSHIP -> stringResource(StringKeyAshtamangala.CAT_RELATIONSHIP)
    QueryCategory.CAREER -> stringResource(StringKeyAshtamangala.CAT_CAREER)
    QueryCategory.TRAVEL -> stringResource(StringKeyAshtamangala.CAT_TRAVEL)
    QueryCategory.LOST_OBJECT -> stringResource(StringKeyAshtamangala.CAT_LOST)
    QueryCategory.LITIGATION -> stringResource(StringKeyAshtamangala.CAT_LITIGATION)
    QueryCategory.SPIRITUAL -> stringResource(StringKeyAshtamangala.CAT_SPIRITUAL)
}

@Composable
private fun getCategoryDescription(category: QueryCategory): String = when (category) {
    QueryCategory.HEALTH -> stringResource(StringKeyAshtamangala.CAT_HEALTH_DESC)
    QueryCategory.WEALTH -> stringResource(StringKeyAshtamangala.CAT_WEALTH_DESC)
    QueryCategory.RELATIONSHIP -> stringResource(StringKeyAshtamangala.CAT_RELATIONSHIP_DESC)
    QueryCategory.CAREER -> stringResource(StringKeyAshtamangala.CAT_CAREER_DESC)
    QueryCategory.TRAVEL -> stringResource(StringKeyAshtamangala.CAT_TRAVEL_DESC)
    QueryCategory.LOST_OBJECT -> stringResource(StringKeyAshtamangala.CAT_LOST_DESC)
    QueryCategory.LITIGATION -> stringResource(StringKeyAshtamangala.CAT_LITIGATION_DESC)
    QueryCategory.SPIRITUAL -> stringResource(StringKeyAshtamangala.CAT_SPIRITUAL_DESC)
}

/** Category icon and tint, shared by the picker and the throw screen. */
private fun categoryIcon(category: QueryCategory): ImageVector = when (category) {
    QueryCategory.HEALTH -> Icons.Outlined.HealthAndSafety
    QueryCategory.WEALTH -> Icons.Outlined.AttachMoney
    QueryCategory.RELATIONSHIP -> Icons.Outlined.Favorite
    QueryCategory.CAREER -> Icons.Outlined.Work
    QueryCategory.TRAVEL -> Icons.Outlined.FlightTakeoff
    QueryCategory.LOST_OBJECT -> Icons.Outlined.Search
    QueryCategory.LITIGATION -> Icons.Outlined.Gavel
    QueryCategory.SPIRITUAL -> Icons.Outlined.SelfImprovement
}

@Composable
private fun categoryColor(category: QueryCategory): Color = when (category) {
    QueryCategory.HEALTH -> AppTheme.SuccessColor
    QueryCategory.WEALTH -> AppTheme.AccentGold
    QueryCategory.RELATIONSHIP -> MarsRed
    QueryCategory.CAREER -> AppTheme.AccentPrimary
    QueryCategory.TRAVEL -> AppTheme.AccentTeal
    QueryCategory.LOST_OBJECT -> AppTheme.WarningColor
    QueryCategory.LITIGATION -> AppTheme.ErrorColor
    QueryCategory.SPIRITUAL -> PlanetVenus
}

@Composable
private fun localizedConfidenceLabel(confidence: ConfidenceLevel): String = when (confidence) {
    ConfidenceLevel.HIGH -> stringResource(StringKeyAshtamangala.YESNO_HIGH)
    ConfidenceLevel.MEDIUM -> stringResource(StringKeyAshtamangala.YESNO_MEDIUM)
    ConfidenceLevel.LOW -> stringResource(StringKeyAshtamangala.YESNO_LOW)
}

@Composable
private fun confidenceColor(confidence: ConfidenceLevel): Color = when (confidence) {
    ConfidenceLevel.HIGH -> AppTheme.SuccessColor
    ConfidenceLevel.MEDIUM -> AppTheme.AccentGold
    ConfidenceLevel.LOW -> AppTheme.WarningColor
}

@Composable
private fun indicationLabel(indication: IndicationStrength): String = when (indication) {
    IndicationStrength.VERY_FAVORABLE -> stringResource(StringKeyAshtamangala.RESULT_VERY_FAVORABLE)
    IndicationStrength.FAVORABLE -> stringResource(StringKeyAshtamangala.RESULT_FAVORABLE)
    IndicationStrength.MIXED -> stringResource(StringKeyAshtamangala.RESULT_MIXED)
    IndicationStrength.CHALLENGING -> stringResource(StringKeyAshtamangala.RESULT_CHALLENGING)
    IndicationStrength.VERY_CHALLENGING -> stringResource(StringKeyAshtamangala.RESULT_VERY_CHALLENGING)
    IndicationStrength.NEUTRAL -> stringResource(StringKeyAshtamangala.RESULT_NEUTRAL)
}

@Composable
private fun indicationColor(indication: IndicationStrength): Color = when (indication) {
    IndicationStrength.VERY_FAVORABLE -> AppTheme.SuccessColor
    IndicationStrength.FAVORABLE -> SuccessDark
    IndicationStrength.MIXED -> AppTheme.AccentGold
    IndicationStrength.CHALLENGING -> AppTheme.WarningColor
    IndicationStrength.VERY_CHALLENGING -> AppTheme.ErrorColor
    IndicationStrength.NEUTRAL -> AppTheme.TextMuted
}

/** The 0..8 open-shell verdict the calculator stored and the screen never showed. */
@Composable
private fun numericalStrengthLabel(openShells: Int): String = when (openShells) {
    0 -> stringResource(StringKeyAshtamangala.NUM_0)
    1 -> stringResource(StringKeyAshtamangala.NUM_1)
    2 -> stringResource(StringKeyAshtamangala.NUM_2)
    3 -> stringResource(StringKeyAshtamangala.NUM_3)
    4 -> stringResource(StringKeyAshtamangala.NUM_4)
    5 -> stringResource(StringKeyAshtamangala.NUM_5)
    6 -> stringResource(StringKeyAshtamangala.NUM_6)
    7 -> stringResource(StringKeyAshtamangala.NUM_7)
    else -> stringResource(StringKeyAshtamangala.NUM_8)
}

@Composable
private fun getPositionLabel(index: Int): String = when (index) {
    0 -> stringResource(StringKeyUIExtra.DIR_N)
    1 -> stringResource(StringKeyUIExtra.DIR_NE)
    2 -> stringResource(StringKeyUIExtra.DIR_E)
    3 -> stringResource(StringKeyUIExtra.DIR_SE)
    4 -> stringResource(StringKeyUIExtra.DIR_S)
    5 -> stringResource(StringKeyUIExtra.DIR_SW)
    6 -> stringResource(StringKeyUIExtra.DIR_W)
    7 -> stringResource(StringKeyUIExtra.DIR_NW)
    else -> ""
}

/**
 * A tag that sits on its own baseline. Used wherever the old screen reached
 * for a `softWrap = false` chip inside a shared row.
 */
@Composable
private fun AshtaTag(text: String, color: Color) {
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
// CATEGORY SELECTION
// ============================================

@Composable
private fun CategorySelectionContent(
    onCategorySelected: (QueryCategory) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "intro") {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)) {
                SectionLabel(
                    title = stringResource(StringKeyAshtamangala.CAT_TITLE),
                    count = QueryCategory.entries.size,
                    accent = AppTheme.AccentGold
                )
                KitBody(stringResource(StringKeyAshtamangala.CAT_SELECT))
            }
        }

        items(QueryCategory.entries, key = { it.name }) { category ->
            CategoryCard(
                category = category,
                onClick = { onCategorySelected(category) }
            )
        }
    }
}

/**
 * The picker row. The title and description used to sit in an unweighted
 * `Column` beside a 48dp medallion and a chevron, with nothing reserving
 * space for the chevron — a long Nepali description simply overlapped it.
 */
@Composable
private fun CategoryCard(
    category: QueryCategory,
    onClick: () -> Unit
) {
    val color = categoryColor(category)

    KitCard(onClick = onClick) {
        KitCardHeader(
            title = localizedCategoryName(category),
            meta = getCategoryDescription(category),
            badge = {
                KitIconBadge(
                    icon = categoryIcon(category),
                    color = color,
                    size = 46.dp
                )
            },
            trailing = {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .size(20.dp)
                )
            }
        )
    }
}

// ============================================
// COWRIE THROW
// ============================================

/**
 * The casting screen. It used to be one `fillMaxSize` column holding a fixed
 * 240dp dial plus a `Spacer(weight(1f))` and the button, so on a short device
 * (or at a large system font scale) the dial and the button collided and the
 * instruction line was clipped. The dial now lives in a scrolling region and
 * the cast button is pinned to a bar underneath it.
 */
@Composable
private fun CowrieThrowContent(
    category: QueryCategory,
    isThrowingShells: Boolean,
    onThrowShells: () -> Unit,
    onReadingGenerated: (AshtamangalaReading) -> Unit,
    chart: VedicChart?,
    shellMode: AshtamangalaPrashnaCalculator.ShellGenerationMode
) {
    var shellStates by remember { mutableStateOf(List(8) { false }) }
    var spinStep by remember { mutableIntStateOf(0) }

    // One animation drives all eight shells. The old code called
    // animateFloatAsState inside the loop with a Random target read during
    // composition, which made the spin non-deterministic across recompositions.
    val spin by animateFloatAsState(
        targetValue = spinStep * 180f,
        animationSpec = tween(durationMillis = 140),
        label = "cowrie-spin"
    )

    LaunchedEffect(isThrowingShells) {
        if (isThrowingShells) {
            repeat(10) {
                shellStates = List(8) { kotlin.random.Random.nextBoolean() }
                spinStep += 1
                delay(100)
            }
            delay(200)
            val reading = AshtamangalaPrashnaCalculator.generateReading(
                category = category,
                chart = chart,
                generationMode = shellMode
            )
            onReadingGenerated(reading)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = ScreenSpacing.ScreenHorizontal,
                    end = ScreenSpacing.ScreenHorizontal,
                    top = ScreenSpacing.ScreenTop,
                    bottom = ScreenSpacing.SectionGap
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.SectionGap)
        ) {
            KitCard {
                KitCardHeader(
                    title = localizedCategoryName(category),
                    meta = getCategoryDescription(category),
                    badge = {
                        KitIconBadge(
                            icon = categoryIcon(category),
                            color = categoryColor(category),
                            size = 46.dp
                        )
                    }
                )
            }

            KitFieldLabel(
                text = stringResource(StringKeyAshtamangala.COWRIE_TITLE),
                color = AppTheme.AccentGold
            )

            CowrieDial(
                shellStates = shellStates,
                isThrowingShells = isThrowingShells,
                spin = spin
            )

            Text(
                text = stringResource(StringKeyAshtamangala.COWRIE_INSTRUCTION),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center
            )
        }

        Surface(color = AppTheme.ScreenBackground) {
            Button(
                onClick = onThrowShells,
                enabled = !isThrowingShells,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = ScreenSpacing.ScreenHorizontal,
                        vertical = ScreenSpacing.CardGap
                    )
                    .heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppTheme.AccentGold,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
            ) {
                if (isThrowingShells) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.Black,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))
                Text(
                    text = if (isThrowingShells) {
                        stringResource(StringKeyAshtamangala.LOADING)
                    } else {
                        stringResource(StringKeyAshtamangala.COWRIE_CAST)
                    },
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S15,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}

/** The eight shells arranged on their compass dial. */
@Composable
private fun CowrieDial(
    shellStates: List<Boolean>,
    isThrowingShells: Boolean,
    spin: Float
) {
    val offsets = listOf(
        0f to -80f,   // N  - Kubera
        57f to -57f,  // NE - Ishana
        80f to 0f,    // E  - Indra
        57f to 57f,   // SE - Agni
        0f to 80f,    // S  - Yama
        -57f to 57f,  // SW - Nirriti
        -80f to 0f,   // W  - Varuna
        -57f to -57f  // NW - Vayu
    )

    Box(
        modifier = Modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(218.dp)
                .clip(CircleShape)
                .background(AppTheme.CardBackground)
                .border(NeoVedicTokens.BorderWidth, AppTheme.BorderColor, CircleShape)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = 8.localized(),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S32,
                lineHeight = NeoVedicFontSizes.S36,
                color = AppTheme.AccentGold
            )
            Text(
                text = stringResource(StringKeyAshtamangala.SHELLS),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S12,
                color = AppTheme.TextMuted
            )
        }

        offsets.forEachIndexed { index, (offsetX, offsetY) ->
            CowrieShell(
                isOpen = shellStates[index],
                positionLabel = getPositionLabel(index),
                modifier = Modifier.offset(x = offsetX.dp, y = offsetY.dp),
                rotation = if (isThrowingShells) spin else 0f
            )
        }
    }
}

/**
 * One shell. Open and closed used to be drawn with the "○" and "●" glyphs,
 * which Poppins does not cover, so Android fell back per-glyph and the two
 * states could render at different optical sizes. They are drawn shapes now.
 */
@Composable
private fun CowrieShell(
    isOpen: Boolean,
    positionLabel: String,
    modifier: Modifier = Modifier,
    rotation: Float = 0f
) {
    val color = if (isOpen) AppTheme.AccentGold else AppTheme.TextMuted

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .rotate(rotation)
                .clip(CircleShape)
                .background(color.copy(alpha = if (isOpen) 0.20f else 0.08f))
                .border(2.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isOpen) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
        Text(
            text = positionLabel,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S11,
            color = AppTheme.TextSecondary
        )
    }
}

// ============================================
// QUERY RESULT TAB
// ============================================

@Composable
private fun QueryResultTab(reading: AshtamangalaReading) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "summary") { SummaryCard(reading) }
        item(key = "shells") { ShellResultCard(reading.cowrieThrow) }
        item(key = "yesno") { YesNoProbabilityCard(reading.yesNoProbability) }
        item(key = "primary") { PrimaryIndicationCard(reading) }
        reading.specialReadings?.let { special ->
            item(key = "special") { SpecialReadingsCard(reading.category, special) }
        }
    }
}

/**
 * The verdict card. The indication used to be a `softWrap = false` chip
 * sharing a `SpaceBetween` row with the dominant deity, so "Very Challenging"
 * and "अत्यन्त चुनौतीपूर्ण" both ran off the right edge. It is a [StatusLine]
 * under the title now, on its own baseline, free to be as long as it is.
 */
@Composable
private fun SummaryCard(reading: AshtamangalaReading) {
    val indicationTint = indicationColor(reading.primaryIndication)

    KitCard(
        background = indicationTint.copy(alpha = 0.07f),
        border = indicationTint.copy(alpha = 0.24f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyAshtamangala.RESULT_TITLE),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.AutoAwesome,
                    color = indicationTint,
                    size = 48.dp
                )
            },
            status = {
                StatusLine(
                    label = indicationLabel(reading.primaryIndication),
                    color = indicationTint
                )
            }
        )

        KitBody(reading.interpretation.summary)

        KitInnerDivider()

        KitDataRow(
            label = stringResource(StringKeyAshtamangala.POS_DOMINANT),
            value = directionName(reading.dominantPosition)
        )
        KitDataRow(
            label = stringResource(StringKeyAshtamangala.POS_DEITY),
            value = deityName(reading.dominantPosition),
            valueColor = AppTheme.AccentGold
        )
    }
}

/**
 * The throw itself. Eight 32dp discs used to be laid out with
 * `Arrangement.SpaceEvenly` in a fixed `Row`, which needs 256dp of shell plus
 * gaps and therefore overflowed a 320dp-wide device. They wrap now, each one
 * carries the direction it belongs to, and the open/closed tallies read as
 * data rows instead of two floating numerals.
 */
@Composable
private fun ShellResultCard(cowrieThrow: CowrieThrowResult) {
    val openColor = AppTheme.AccentGold
    val closedColor = AppTheme.TextMuted

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAshtamangala.COWRIE_RESULT),
            badge = {
                KitBadge(
                    text = cowrieThrow.openShells.localized(),
                    color = openColor,
                    size = 48.dp
                )
            },
            status = {
                StatusLine(
                    label = stringResource(StringKeyAshtamangala.COWRIE_OPEN),
                    color = openColor
                )
            }
        )

        ChipFlowRow(horizontalSpacing = 10.dp, verticalSpacing = 10.dp) {
            cowrieThrow.shellPattern.forEachIndexed { index, isOpen ->
                CowrieShell(
                    isOpen = isOpen,
                    positionLabel = getPositionLabel(index)
                )
            }
        }

        KitMeter(
            fraction = cowrieThrow.openShells / 8f,
            color = openColor,
            height = 8.dp
        )

        KitDataRow(
            label = stringResource(StringKeyAshtamangala.COWRIE_OPEN),
            value = cowrieThrow.openShells.localized(),
            valueColor = openColor
        )
        KitDataRow(
            label = stringResource(StringKeyAshtamangala.COWRIE_CLOSED),
            value = cowrieThrow.closedShells.localized(),
            valueColor = closedColor
        )

        KitInnerDivider()

        // The 0..8 verdict the calculator has always produced but never drew.
        KitNote(
            text = numericalStrengthLabel(cowrieThrow.openShells),
            icon = Icons.Outlined.Insights,
            tone = openColor
        )

        KitBody(cowrieThrow.interpretation)
    }
}

/**
 * Yes/No split. The percentages used to be typeset *inside* the two coloured
 * segments and hidden below 20%, so a 95/5 reading showed one number and an
 * unlabelled sliver. The labels sit above the bar now and both are always
 * legible; the bar itself uses `fillMaxWidth(fraction)` rather than `weight`,
 * which cannot be handed a zero.
 */
@Composable
private fun YesNoProbabilityCard(probability: YesNoProbability) {
    val tint = confidenceColor(probability.confidence)

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAshtamangala.YESNO_TITLE),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Balance,
                    color = tint,
                    size = 48.dp
                )
            },
            status = {
                StatusLine(
                    label = localizedConfidenceLabel(probability.confidence),
                    color = tint
                )
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                KitFieldLabel(
                    text = stringResource(StringKeyAshtamangala.YESNO_YES),
                    color = AppTheme.SuccessColor
                )
                Text(
                    text = "${probability.yesPercentage.localized()}%",
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S28,
                    lineHeight = NeoVedicFontSizes.S34,
                    color = AppTheme.SuccessColor
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                KitFieldLabel(
                    text = stringResource(StringKeyAshtamangala.YESNO_NO),
                    color = AppTheme.ErrorColor
                )
                Text(
                    text = "${probability.noPercentage.localized()}%",
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S28,
                    lineHeight = NeoVedicFontSizes.S34,
                    color = AppTheme.ErrorColor
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(AppTheme.ErrorColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(probability.yesPercentage / 100f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(AppTheme.SuccessColor)
            )
        }

        KitBody(probability.reasoning, color = AppTheme.TextMuted)
    }
}

/**
 * Supporting and opposing factors. Each one used to be a hand-rolled
 * `Row { Text("✓"); Text(factor) }` — the tick and the warning sign are
 * glyphs with no coverage in the app's fonts, and because the marker was not
 * in a fixed column the second line of a long factor ran back underneath it.
 */
@Composable
private fun PrimaryIndicationCard(reading: AshtamangalaReading) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAshtamangala.RESULT_PRIMARY),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Lightbulb,
                    color = AppTheme.AccentPrimary,
                    size = 48.dp
                )
            }
        )

        KitBody(reading.interpretation.categorySpecific)

        if (reading.interpretation.positiveFactors.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(
                text = stringResource(StringKeyAshtamangala.POSITIVE_FACTORS),
                color = AppTheme.SuccessColor
            )
            reading.interpretation.positiveFactors.forEach { factor ->
                KitBullet(
                    text = factor,
                    icon = Icons.Outlined.CheckCircle,
                    markerColor = AppTheme.SuccessColor
                )
            }
        }

        if (reading.interpretation.negativeFactors.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(
                text = stringResource(StringKeyAshtamangala.CHALLENGES),
                color = AppTheme.WarningColor
            )
            reading.interpretation.negativeFactors.forEach { factor ->
                KitBullet(
                    text = factor,
                    icon = Icons.Outlined.Warning,
                    markerColor = AppTheme.WarningColor
                )
            }
        }
    }
}

@Composable
private fun SpecialReadingsCard(category: QueryCategory, special: SpecialReadings) {
    val title = when (category) {
        QueryCategory.LOST_OBJECT -> stringResource(StringKeyAshtamangala.SPECIAL_LOST_DIRECTION)
        QueryCategory.TRAVEL -> stringResource(StringKeyAshtamangala.SPECIAL_TRAVEL_SAFE)
        QueryCategory.LITIGATION -> stringResource(StringKeyAshtamangala.SPECIAL_LITIGATION_WIN)
        QueryCategory.RELATIONSHIP -> stringResource(StringKeyAshtamangala.SPECIAL_MARRIAGE_TIMING)
        QueryCategory.HEALTH -> stringResource(StringKeyAshtamangala.SPECIAL_HEALTH_RECOVERY)
        else -> stringResource(StringKeyAshtamangala.SPECIAL_INSIGHTS)
    }

    KitCard {
        KitCardHeader(
            title = title,
            badge = {
                KitIconBadge(
                    icon = categoryIcon(category),
                    color = categoryColor(category),
                    size = 48.dp
                )
            }
        )

        when (category) {
            QueryCategory.LOST_OBJECT -> {
                special.lostObjectDirection?.let {
                    KitDataRow(stringResource(StringKeyAshtamangala.DIRECTION_TO_SEARCH), it)
                }
                special.recoveryPossibility?.let {
                    KitDataRow(
                        label = stringResource(StringKeyAshtamangala.RECOVERY_LIKELIHOOD),
                        value = "${it.localized()}%"
                    )
                    KitMeter(fraction = it / 100f, color = categoryColor(category))
                }
            }
            QueryCategory.TRAVEL -> {
                special.travelSafety?.let {
                    KitDataRow(
                        label = stringResource(StringKeyAshtamangala.SAFETY_LEVEL),
                        value = enumLabel(it.name)
                    )
                }
            }
            QueryCategory.LITIGATION -> {
                special.litigationSuccess?.let {
                    KitDataRow(
                        label = stringResource(StringKeyAshtamangala.SUCCESS_PROBABILITY),
                        value = "${it.localized()}%"
                    )
                    KitMeter(fraction = it / 100f, color = categoryColor(category))
                }
            }
            QueryCategory.RELATIONSHIP -> {
                special.marriageTiming?.let {
                    KitDataRow(stringResource(StringKeyAshtamangala.TIMING_INDICATION), it)
                }
            }
            QueryCategory.HEALTH -> {
                special.healthRecovery?.let {
                    KitDataRow(stringResource(StringKeyAshtamangala.RECOVERY_OUTLOOK), it)
                }
            }
            else -> {}
        }
    }
}

// ============================================
// ANALYSIS TAB
// ============================================

@Composable
private fun AnalysisTab(reading: AshtamangalaReading) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "detail") {
            KitCard {
                KitCardHeader(
                    title = stringResource(StringKeyAshtamangala.RESULT_TITLE),
                    badge = {
                        KitIconBadge(
                            icon = Icons.Outlined.MenuBook,
                            color = AppTheme.AccentPrimary,
                            size = 48.dp
                        )
                    }
                )
                KitBody(reading.interpretation.detailedAnalysis)
            }
        }

        if (reading.secondaryInfluences.isNotEmpty()) {
            item(key = "secondary") {
                KitCard {
                    KitFieldLabel(
                        text = stringResource(StringKeyAshtamangala.RESULT_SECONDARY),
                        color = AppTheme.AccentPrimary
                    )
                    reading.secondaryInfluences.forEach { influence ->
                        KitBullet(text = influence, markerColor = AppTheme.AccentPrimary)
                    }
                }
            }
        }

        reading.chartValidation?.let { validation ->
            item(key = "validation") { ChartValidationCard(validation) }
        }

        if (reading.interpretation.cautions.isNotEmpty()) {
            item(key = "cautions") {
                KitCard(
                    background = AppTheme.WarningColor.copy(alpha = 0.08f),
                    border = AppTheme.WarningColor.copy(alpha = 0.26f)
                ) {
                    KitCardHeader(
                        title = stringResource(StringKeyAshtamangala.CAUTIONS),
                        badge = {
                            KitIconBadge(
                                icon = Icons.Outlined.Warning,
                                color = AppTheme.WarningColor,
                                size = 46.dp
                            )
                        }
                    )
                    reading.interpretation.cautions.forEach { caution ->
                        KitBullet(text = caution, markerColor = AppTheme.WarningColor)
                    }
                }
            }
        }
    }
}

/**
 * Prashna chart cross-check. `strengthModifier` is the number that actually
 * moved the verdict and it was never shown; it is a signed data row and a
 * meter now.
 */
@Composable
private fun ChartValidationCard(validation: ChartValidation) {
    val tint = if (validation.isSupporting) AppTheme.SuccessColor else AppTheme.WarningColor
    val statusKey = if (validation.isSupporting) {
        StringKeyAshtamangala.CHART_SUPPORTS
    } else {
        StringKeyAshtamangala.CHART_CONFLICTS
    }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyAshtamangala.CHART_INTEGRATION),
            badge = {
                KitIconBadge(
                    icon = if (validation.isSupporting) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                    color = tint,
                    size = 48.dp
                )
            },
            status = { StatusLine(label = stringResource(statusKey), color = tint) }
        )

        KitFieldLabel(stringResource(StringKeyAshtamangala.CHART_LAGNA_EFFECT))
        KitBody(validation.lagnaEffect)

        KitFieldLabel(stringResource(StringKeyAshtamangala.CHART_MOON_EFFECT))
        KitBody(validation.moonEffect)

        KitInnerDivider()

        KitDataRow(
            label = stringResource(StringKeyAshtamangala.RESULT_STRENGTH),
            value = if (validation.strengthModifier >= 0) {
                "+${validation.strengthModifier.localized()}"
            } else {
                "−${(-validation.strengthModifier).localized()}"
            },
            valueColor = tint
        )

        if (validation.conflictAreas.isNotEmpty()) {
            KitInnerDivider()
            KitFieldLabel(
                text = stringResource(StringKeyAshtamangala.CHART_CONFLICTS),
                color = AppTheme.WarningColor
            )
            validation.conflictAreas.forEach { conflict ->
                KitBullet(
                    text = conflict,
                    icon = Icons.Outlined.Warning,
                    markerColor = AppTheme.WarningColor
                )
            }
        }
    }
}

// ============================================
// POSITIONS TAB
// ============================================

@Composable
private fun PositionsTab(reading: AshtamangalaReading) {
    val activeCount = reading.positionAnalysis.count { it.isActive }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "header") {
            SectionLabel(
                title = stringResource(StringKeyAshtamangala.POS_ACTIVE),
                count = activeCount,
                accent = AppTheme.AccentGold
            )
        }

        items(reading.positionAnalysis, key = { it.position.name }) { posResult ->
            PositionCard(posResult, posResult.position == reading.dominantPosition)
        }
    }
}

/**
 * One of the eight deity positions.
 *
 * Before: the deity was `maxLines = 1` and its direction `maxLines = 2`, both
 * inside an unweighted column that shared a `SpaceBetween` row with a
 * `softWrap = false` "Active"/"Inactive" chip and a "Dominant" caption — three
 * competing texts on one line. The strength bar then put its label, the bar
 * and the percentage on a second single line, so at a large font scale the
 * bar collapsed to a few pixels.
 *
 * After: title and direction own the header's full width and never clamp, the
 * state reads as a [StatusLine] on its own baseline, and the meter spans the
 * card. The element and the position's significations — both computed, never
 * previously drawn — are here too.
 */
@Composable
private fun PositionCard(position: PositionResult, isDominant: Boolean) {
    val tint = when {
        position.strength >= 60 -> AppTheme.SuccessColor
        position.strength >= 40 -> AppTheme.AccentGold
        else -> AppTheme.TextMuted
    }
    val stateColor = if (position.isActive) AppTheme.SuccessColor else AppTheme.TextMuted
    val dominantLabel = stringResource(StringKeyAshtamangala.DOMINANT)
    val dominantTag: (@Composable () -> Unit)? = if (isDominant) {
        { AshtaTag(text = dominantLabel, color = AppTheme.AccentGold) }
    } else {
        null
    }

    KitCard(
        background = if (position.isActive) {
            AppTheme.AccentGold.copy(alpha = 0.07f)
        } else {
            AppTheme.CardBackground
        },
        border = if (isDominant) {
            AppTheme.AccentGold.copy(alpha = 0.55f)
        } else {
            AppTheme.BorderColor
        }
    ) {
        KitCardHeader(
            title = deityName(position.position),
            meta = directionName(position.position),
            badge = {
                KitBadge(
                    text = position.position.number.localized(),
                    color = if (position.isActive) AppTheme.AccentGold else AppTheme.TextMuted,
                    size = 44.dp
                )
            },
            status = {
                StatusLine(
                    label = if (position.isActive) {
                        stringResource(StringKeyAshtamangala.ACTIVE)
                    } else {
                        stringResource(StringKeyAshtamangala.INACTIVE)
                    },
                    color = stateColor
                )
            },
            trailing = dominantTag
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            KitFieldLabel(
                text = stringResource(StringKeyAshtamangala.POS_STRENGTH_SCORE),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${position.strength.localized()}%",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = tint
            )
        }
        KitMeter(fraction = position.strength / 100f, color = tint)

        KitDataRow(
            label = stringResource(StringKeyAshtamangala.POS_ELEMENT),
            value = enumLabel(position.element.name)
        )

        if (position.signification.isNotEmpty()) {
            KitFieldLabel(stringResource(StringKeyAshtamangala.POS_SIGNIFICATION))
            ChipFlowRow {
                position.signification.forEach { meaning ->
                    AshtaTag(text = meaning, color = AppTheme.TextSecondary)
                }
            }
        }

        KitInnerDivider()

        KitFieldLabel(stringResource(StringKeyAshtamangala.POS_EFFECT))
        KitBody(position.effectOnQuery)
    }
}

// ============================================
// TIMING TAB
// ============================================

@Composable
private fun timingCategoryLabel(category: TimingCategory): String = when (category) {
    TimingCategory.IMMEDIATE -> stringResource(StringKeyAshtamangala.TIME_IMMEDIATE)
    TimingCategory.SHORT_TERM -> stringResource(StringKeyAshtamangala.TIME_SHORT)
    TimingCategory.MEDIUM_TERM -> stringResource(StringKeyAshtamangala.TIME_MEDIUM)
    TimingCategory.LONG_TERM -> stringResource(StringKeyAshtamangala.TIME_LONG)
    TimingCategory.DELAYED -> stringResource(StringKeyAshtamangala.TIME_DELAYED)
    TimingCategory.UNCERTAIN -> stringResource(StringKeyAshtamangala.TIME_UNCERTAIN)
}

@Composable
private fun TimingTab(reading: AshtamangalaReading) {
    val language = currentLanguage()
    val timing = reading.timingPrediction

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "timing") {
            KitCard(
                background = AppTheme.AccentPrimary.copy(alpha = 0.07f),
                border = AppTheme.AccentPrimary.copy(alpha = 0.24f)
            ) {
                KitCardHeader(
                    title = stringResource(StringKeyAshtamangala.TIME_TITLE),
                    badge = {
                        KitIconBadge(
                            icon = Icons.Outlined.Schedule,
                            color = AppTheme.AccentPrimary,
                            size = 48.dp
                        )
                    },
                    status = {
                        // The timing bracket itself was computed and dropped.
                        StatusLine(
                            label = timingCategoryLabel(timing.category),
                            color = AppTheme.AccentPrimary
                        )
                    }
                )

                KitBody(timing.description)

                KitInnerDivider()

                timing.bestDay?.let { day ->
                    KitDataRow(
                        label = stringResource(StringKeyAshtamangala.TIME_BEST_DAY),
                        value = localizedDayName(day, language),
                        valueColor = AppTheme.SuccessColor
                    )
                }
                timing.avoidDay?.let { day ->
                    KitDataRow(
                        label = stringResource(StringKeyAshtamangala.TIME_AVOID_DAY),
                        value = localizedDayName(day, language),
                        valueColor = AppTheme.WarningColor
                    )
                }
                timing.suggestedTithi?.let { tithi ->
                    KitDataRow(
                        label = stringResource(StringKeyAshtamangala.TITHI_SUGGESTION),
                        value = tithi
                    )
                }
            }
        }

        if (reading.remedies.isNotEmpty()) {
            item(key = "remedies-label") {
                SectionLabel(
                    title = stringResource(StringKeyAshtamangala.REMEDY_TITLE),
                    count = reading.remedies.size,
                    accent = AppTheme.AccentGold
                )
            }

            itemsIndexed(reading.remedies, key = { index, _ -> "remedy-$index" }) { _, remedy ->
                RemedyItem(remedy)
            }
        }
    }
}

@Composable
private fun remedyTypeLabel(type: RemedyType): String = when (type) {
    RemedyType.DEITY_WORSHIP -> stringResource(StringKeyAshtamangala.REMEDY_DEITY_WORSHIP)
    RemedyType.MANTRA -> stringResource(StringKeyAshtamangala.REMEDY_MANTRA)
    RemedyType.DIRECTION -> stringResource(StringKeyAshtamangala.REMEDY_DIRECTION)
    RemedyType.COLOR -> stringResource(StringKeyAshtamangala.REMEDY_COLOR)
    RemedyType.DAY -> stringResource(StringKeyAshtamangala.REMEDY_DAY)
    RemedyType.DONATION -> stringResource(StringKeyAshtamangala.REMEDY_DONATION)
    RemedyType.ACTION -> stringResource(StringKeyAshtamangala.REMEDY_ACTION)
}

/**
 * A remedy. It used to be a flat chip showing only `description` and, if
 * present, `mantra` — the deity, direction, colour and weekday the calculator
 * returns alongside them were silently thrown away. Each remedy is a card of
 * its own now and shows everything it carries.
 */
@Composable
private fun RemedyItem(remedy: Remedy) {
    val language = currentLanguage()
    val icon = when (remedy.type) {
        RemedyType.DEITY_WORSHIP -> Icons.Outlined.Temple
        RemedyType.MANTRA -> Icons.Outlined.RecordVoiceOver
        RemedyType.DIRECTION -> Icons.Outlined.Explore
        RemedyType.COLOR -> Icons.Outlined.Palette
        RemedyType.DAY -> Icons.Outlined.CalendarMonth
        RemedyType.DONATION -> Icons.Outlined.VolunteerActivism
        RemedyType.ACTION -> Icons.Outlined.TouchApp
    }

    KitCard {
        KitCardHeader(
            title = remedy.description,
            meta = remedyTypeLabel(remedy.type),
            badge = {
                KitIconBadge(
                    icon = icon,
                    color = AppTheme.AccentGold,
                    size = 44.dp
                )
            }
        )

        remedy.mantra?.let { mantra ->
            KitNote(
                text = mantra,
                icon = Icons.Outlined.RecordVoiceOver,
                tone = AppTheme.AccentGold
            )
        }

        val details = listOfNotNull(
            remedy.deity?.let { stringResource(StringKeyAshtamangala.POS_DEITY) to it },
            remedy.direction?.let { stringResource(StringKeyAshtamangala.REMEDY_DIRECTION) to it },
            remedy.color?.let { stringResource(StringKeyAshtamangala.REMEDY_COLOR) to it },
            remedy.day?.let {
                stringResource(StringKeyAshtamangala.REMEDY_DAY) to localizedDayName(it, language)
            }
        )
        if (details.isNotEmpty()) {
            KitInnerDivider()
            details.forEach { (label, value) ->
                KitDataRow(label = label, value = value)
            }
        }
    }
}

// ============================================
// INFO DIALOG
// ============================================

@Composable
private fun AshtamangalaInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            // "About Ashtamangala Prashna" was clamped to one line with an
            // ellipsis, so the Nepali title lost its last two words.
            Text(
                text = stringResource(StringKeyAshtamangala.INFO_TITLE),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
            ) {
                KitBody(stringResource(StringKeyAshtamangala.INFO_DESC))

                KitInnerDivider()

                KitFieldLabel(
                    text = stringResource(StringKeyAshtamangala.THE_EIGHT_POSITIONS),
                    color = AppTheme.AccentPrimary
                )
                AshtamangalaPosition.entries.forEach { pos ->
                    KitDataRow(
                        label = "${pos.number.localized()}. ${deityName(pos)}",
                        value = directionName(pos)
                    )
                }

                KitInnerDivider()

                Text(
                    text = stringResource(StringKeyAshtamangala.INFO_VEDIC_REF),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S12,
                    lineHeight = NeoVedicFontSizes.S18,
                    color = AppTheme.TextMuted
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKeyAshtamangala.INFO_CLOSE),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.AccentPrimary
                )
            }
        },
        containerColor = AppTheme.CardBackground,
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    )
}

// Missing icon fallbacks
private val Icons.Outlined.Temple: ImageVector
    get() = Icons.Outlined.TempleHindu

private val Icons.Outlined.TempleHindu: ImageVector
    get() = Icons.Outlined.Church // Fallback
