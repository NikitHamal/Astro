package com.jyotish.sakha.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitMeter
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyRemedy
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.ephemeris.remedy.*
import com.jyotish.sakha.ephemeris.remedy.RemediesCalculator
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.Language
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.NeoVedicTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemediesScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val language = LocalLanguage.current

    var remediesResult by remember { mutableStateOf<RemediesResult?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<RemedyCategory?>(null) }
    var expandedRemedyId by remember { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchVisible by rememberSaveable { mutableStateOf(false) }

    val tabs = listOf(
        stringResource(StringKeyMatch.TAB_OVERVIEW),
        stringResource(StringKeyMatch.TAB_REMEDIES),
        stringResource(StringKeyMatch.TAB_PLANETS)
    )

    val overviewListState = rememberLazyListState()
    val remediesListState = rememberLazyListState()
    val planetsListState = rememberLazyListState()

    suspend fun calculateRemedies(chartData: VedicChart, lang: Language) {
        isLoading = true
        errorMessage = null
        try {
            withContext(Dispatchers.Default) {
                remediesResult = RemediesCalculator.calculateRemedies(chartData, lang)
            }
        } catch (e: Exception) {
            errorMessage = e.message ?: StringResources.get(StringKeyUIExtra.REMEDIES_UNKNOWN_ERROR, lang)
        } finally {
            isLoading = false
        }
    }

    LaunchedEffect(chart, language) {
        chart?.let { calculateRemedies(it, language) }
    }

    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyMatch.REMEDY_TITLE),
                onBack = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isSearchVisible) {
                                isSearchVisible = false
                                searchQuery = ""
                            } else {
                                onBack()
                            }
                        },
                actions = {
                    if (selectedTab == 1 && !isSearchVisible) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                isSearchVisible = true
                            }
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = stringResource(StringKeyMatch.REMEDY_SEARCH),
                                tint = AppTheme.TextPrimary
                            )
                        }
                    }
                }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        when {
            chart == null -> {
                EmptyState(
                    modifier = Modifier.padding(paddingValues)
                )
            }
            errorMessage != null -> {
                ErrorState(
                    message = errorMessage!!,
                    onRetry = { scope.launch { calculateRemedies(chart, language) } },
                    modifier = Modifier.padding(paddingValues)
                )
            }
            isLoading && remediesResult == null -> {
                LoadingState(
                    modifier = Modifier.padding(paddingValues)
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = AppTheme.AccentPrimary,
                        divider = { HorizontalDivider(color = AppTheme.DividerColor.copy(alpha = 0.5f)) }
                    ) {
                        tabs.forEachIndexed { index, title ->
                            com.jyotish.sakha.ui.components.common.NeoVedicNavItem(
                                selected = selectedTab == index,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedTab = index
                                },
                                text = {
                                    Text(
                                        title,
                                        fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selectedTab == index) AppTheme.AccentPrimary else AppTheme.TextMuted
                                    )
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = StringResources.get(StringKeyUIExtra.REMEDIES_TAB_A11Y, language, title)
                                }
                            )
                        }
                    }

                    // The search action toggled `isSearchVisible` and nothing
                    // else happened: SearchTextField existed but was never
                    // placed. Here it is, directly under the tabs it filters.
                    AnimatedVisibility(visible = isSearchVisible && selectedTab == 1) {
                        Box(
                            modifier = Modifier.padding(
                                horizontal = ScreenSpacing.ScreenHorizontal,
                                vertical = ScreenSpacing.TightGap
                            )
                        ) {
                            SearchTextField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onClear = { searchQuery = "" }
                            )
                        }
                    }

                    remediesResult?.let { result ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    val direction = if (targetState > initialState) {
                                        AnimatedContentTransitionScope.SlideDirection.Left
                                    } else {
                                        AnimatedContentTransitionScope.SlideDirection.Right
                                    }
                                    slideIntoContainer(direction, tween(300)) togetherWith
                                            slideOutOfContainer(direction, tween(300))
                                },
                                label = "TabContent"
                            ) { tab ->
                                when (tab) {
                                    0 -> OverviewTab(
                                        result = result,
                                        listState = overviewListState
                                    )
                                    1 -> RemediesTab(
                                        result = result,
                                        selectedCategory = selectedCategory,
                                        onCategoryChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            selectedCategory = it
                                        },
                                        expandedId = expandedRemedyId,
                                        onExpandChange = { id ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            expandedRemedyId = if (expandedRemedyId == id) null else id
                                        },
                                        searchQuery = searchQuery,
                                        listState = remediesListState
                                    )
                                    2 -> PlanetsTab(
                                        result = result,
                                        listState = planetsListState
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
private fun SearchTextField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = stringResource(StringKeyMatch.REMEDIES_SEARCH),
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S15,
                color = AppTheme.TextMuted
            )
        },
        textStyle = androidx.compose.ui.text.TextStyle(
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            color = AppTheme.TextPrimary
        ),
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AppTheme.AccentPrimary.copy(alpha = 0.5f),
            unfocusedBorderColor = AppTheme.BorderColor,
            focusedContainerColor = AppTheme.CardBackground,
            unfocusedContainerColor = AppTheme.CardBackground,
            cursorColor = AppTheme.AccentPrimary
        ),
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(StringKeyMatch.ACTION_CLEAR_SEARCH),
                        tint = AppTheme.TextMuted
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
        // A hard `height(48.dp)` clipped the text at larger system font scales.
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .focusRequester(focusRequester)
    )
}

@Composable
private fun OverviewTab(
    result: RemediesResult,
    listState: LazyListState
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "summary") {
            SummaryCard(result)
        }

        if (result.weakestPlanets.isNotEmpty()) {
            item(key = "weak_planets") {
                WeakPlanetsCard(result.weakestPlanets)
            }
        }

        item(key = "essential_remedies") {
            EssentialRemediesPreview(result)
        }

        if (result.lifeAreaFocus.isNotEmpty()) {
            item(key = "life_area") {
                LifeAreaFocusCard(result.lifeAreaFocus)
            }
        }

        if (result.generalRecommendations.isNotEmpty()) {
            item(key = "recommendations") {
                GeneralRecommendationsCard(result.generalRecommendations)
            }
        }

        item(key = "weekly_schedule") {
            WeeklyRemedyScheduleCard(result)
        }
    }
}

/**
 * Opening card: who the reading is for, how much of it there is, and how the
 * chart scores overall.
 *
 * The two counts used to sit in a `SpaceBetween` row beside the title, which
 * left the chart name about half the width it needed and clamped it to one
 * ellipsised line. They now have a full-width row of their own below the
 * header, so the name can simply wrap.
 */
@Composable
private fun SummaryCard(result: RemediesResult) {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.REMEDIES_ANALYSIS),
            meta = result.chart.birthData.name
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            StatItem(
                value = "${result.totalRemediesCount}",
                label = stringResource(StringKeyMatch.REMEDIES_TOTAL),
                modifier = Modifier.weight(1f)
            )
            StatItem(
                value = "${result.essentialRemediesCount}",
                label = stringResource(StringKeyMatch.REMEDIES_ESSENTIAL_COUNT),
                color = AppTheme.WarningColor,
                modifier = Modifier.weight(1f)
            )
        }

        KitInnerDivider()

        KitBody(result.summary)

        OverallChartHealthIndicator(result)
    }
}

/**
 * Chart strength, as a bar rather than a dial.
 *
 * The 56dp ring it replaces had a percentage printed inside it at 12sp and a
 * two-line caption squeezed against it; at the narrow end of the range the
 * caption wrapped mid-word. A meter spans the card, so the numbers get a
 * whole line each and nothing competes for the same pixels.
 */
@Composable
private fun OverallChartHealthIndicator(result: RemediesResult) {
    val totalPlanets = result.planetaryAnalyses.size
    val strongPlanets = result.planetaryAnalyses.count {
        it.strength == PlanetaryStrength.STRONG ||
                it.strength == PlanetaryStrength.VERY_STRONG
    }
    val healthPercentage = if (totalPlanets > 0) (strongPlanets.toFloat() / totalPlanets) * 100 else 0f
    val progressColor = when {
        healthPercentage >= 70 -> AppTheme.SuccessColor
        healthPercentage >= 40 -> AppTheme.WarningColor
        else -> AppTheme.ErrorColor
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            KitFieldLabel(
                text = stringResource(StringKeyMatch.REMEDIES_CHART_STRENGTH),
                modifier = Modifier.weight(1f),
                color = AppTheme.TextSecondary
            )
            Text(
                text = "${healthPercentage.toInt()}%",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S18,
                color = progressColor
            )
        }

        KitMeter(
            fraction = healthPercentage / 100f,
            color = progressColor
        )

        Text(
            text = stringResource(StringKeyMatch.REMEDIES_PLANETS_WELL_PLACED, strongPlanets, totalPlanets),
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S19,
            color = AppTheme.TextSecondary
        )
    }
}

/** One number with its caption, left aligned so a long caption can wrap under it. */
@Composable
private fun StatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextPrimary
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S28,
            lineHeight = NeoVedicFontSizes.S32,
            color = color
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
        KitFieldLabel(text = label, color = AppTheme.TextSecondary)
    }
}

@Composable
private fun WeakPlanetsCard(weakPlanets: List<Planet>) {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.REMEDIES_PLANETS_ATTENTION),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Warning,
                    color = AppTheme.WarningColor,
                    size = 36.dp
                )
            }
        )

        // Was a LazyRow, so the fourth and later planets sat off the card edge
        // with no affordance saying so. A flow row wraps them into view.
        ChipFlowRow {
            weakPlanets.forEach { planet ->
                PlanetChip(planet = planet, language = language)
            }
        }
    }
}

/**
 * A planet as a word, not a glyph.
 *
 * The circular medallion here drew `planet.symbol`; none of the app's faces
 * cover those astronomy codepoints, so Android fell back per-glyph and the
 * chip showed whatever the fallback happened to have. The localized name is
 * the thing the reader wanted anyway.
 */
@Composable
private fun PlanetChip(planet: Planet, language: Language) {
    val planetColor = getPlanetColor(planet)
    val name = planet.getLocalizedName(language)
    val attentionDesc = stringResource(StringKeyUIExtra.REMEDIES_REQUIRES_ATTENTION, name)

    Surface(
        color = planetColor.copy(alpha = 0.08f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            planetColor.copy(alpha = 0.32f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
        modifier = Modifier.semantics {
            contentDescription = attentionDesc
        }
    ) {
        Text(
            text = name,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S18,
            color = planetColor
        )
    }
}

@Composable
private fun EssentialRemediesPreview(result: RemediesResult) {
    val language = LocalLanguage.current
    val essentialRemedies = remember(result) {
        result.prioritizedRemedies
            .filter { it.priority == RemedyPriority.ESSENTIAL }
            .take(3)
    }

    if (essentialRemedies.isEmpty()) return

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.REMEDIES_ESSENTIAL),
            badge = {
                KitIconBadge(
                    icon = Icons.Filled.Star,
                    color = AppTheme.AccentGold,
                    size = 36.dp
                )
            }
        )

        essentialRemedies.forEachIndexed { index, remedy ->
            if (index > 0) KitInnerDivider()
            EssentialRemedyRow(remedy = remedy, language = language)
        }
    }
}

/**
 * One essential remedy: icon, then everything else in a single column.
 *
 * The old row put the title against a trailing planet medallion and clamped
 * it to one line, so the longer remedy titles were cut off mid-phrase in
 * favour of a symbol that did not render. Category and planet now share a
 * meta line underneath, and the title wraps.
 */
@Composable
private fun EssentialRemedyRow(remedy: Remedy, language: Language) {
    val accent = remedy.planet?.let { getPlanetColor(it) } ?: AppTheme.TextSecondary
    val meta = listOfNotNull(
        remedy.category.getLocalizedName(language),
        remedy.planet?.getLocalizedName(language)
    ).joinToString(" · ")

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
    ) {
        Icon(
            imageVector = getCategoryIcon(remedy.category),
            contentDescription = null,
            tint = accent,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = remedy.title,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S21,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
            Text(
                text = meta,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextSecondary
            )
        }
    }
}

@Composable
private fun WeeklyRemedyScheduleCard(result: RemediesResult) {
    val weekDays = listOf(
        Planet.SUN to stringResource(StringKeyMatch.DAY_SUNDAY),
        Planet.MOON to stringResource(StringKeyMatch.DAY_MONDAY),
        Planet.MARS to stringResource(StringKeyMatch.DAY_TUESDAY),
        Planet.MERCURY to stringResource(StringKeyMatch.DAY_WEDNESDAY),
        Planet.JUPITER to stringResource(StringKeyMatch.DAY_THURSDAY),
        Planet.VENUS to stringResource(StringKeyMatch.DAY_FRIDAY),
        Planet.SATURN to stringResource(StringKeyMatch.DAY_SATURDAY)
    )

    val remediesByPlanet = remember(result) {
        weekDays.associate { (planet, _) ->
            planet to result.remedies.filter { it.planet == planet }
        }
    }

    KitCard {
        KitCardHeader(
            title = stringResource(StringKeyMatch.REMEDIES_WEEKLY_SCHEDULE),
            meta = stringResource(StringKeyMatch.REMEDIES_WEEKLY_SCHEDULE_DESC),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.CalendarMonth,
                    color = AppTheme.TextPrimary,
                    size = 36.dp
                )
            }
        )

        ChipFlowRow {
            weekDays.forEach { (planet, localizedDay) ->
                WeekDayChip(
                    day = localizedDay,
                    planet = planet,
                    remedyCount = remediesByPlanet[planet]?.size ?: 0
                )
            }
        }
    }
}

/**
 * A day of the week with its remedy count.
 *
 * Two things were wrong here. The caller passed `localizedDay.take(3)`, which
 * in Devanagari slices a consonant away from its vowel sign and renders a
 * dotted-circle placeholder; and the planet was drawn as `planet.symbol`,
 * which has no coverage in any of the app's faces. Full day name, no symbol.
 */
@Composable
private fun WeekDayChip(
    day: String,
    planet: Planet,
    remedyCount: Int
) {
    val planetColor = getPlanetColor(planet)
    val active = remedyCount > 0
    val tint = if (active) planetColor else AppTheme.TextMuted

    Surface(
        color = if (active) planetColor.copy(alpha = 0.08f) else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            if (active) planetColor.copy(alpha = 0.32f) else AppTheme.BorderColor
        ),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = day,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S18,
                color = tint
            )
            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
            Text(
                text = if (active) "$remedyCount" else "—",
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S18,
                lineHeight = NeoVedicFontSizes.S22,
                color = tint
            )
        }
    }
}

@Composable
private fun LifeAreaFocusCard(lifeAreaFocus: Map<LifeArea, List<Remedy>>) {
    val language = LocalLanguage.current
    KitCard {
        KitCardHeader(title = stringResource(StringKeyMatch.REMEDIES_LIFE_AREA_FOCUS))

        lifeAreaFocus.forEach { (area, remedies) ->
            LifeAreaRow(area = area, remedyCount = remedies.size, language = language)
        }
    }
}

/**
 * A life area and how many remedies touch it.
 *
 * The count was a pill with `softWrap = false`, which is a promise the layout
 * could not keep: the pill refused to shrink and the area name lost its last
 * word instead. Both sides now wrap normally and the count keeps its baseline.
 */
@Composable
private fun LifeAreaRow(area: LifeArea, remedyCount: Int, language: Language) {
    val areaColor = area.color

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
    ) {
        Icon(
            imageVector = area.icon,
            contentDescription = null,
            tint = areaColor,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Text(
            text = area.getLocalizedName(language),
            modifier = Modifier.weight(1f),
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = AppTheme.TextPrimary
        )
        Text(
            text = "$remedyCount",
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = areaColor
        )
    }
}

@Composable
private fun GeneralRecommendationsCard(recommendations: List<String>) {
    KitCard(
        background = AppTheme.InfoColor.copy(alpha = 0.06f),
        border = AppTheme.InfoColor.copy(alpha = 0.22f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyMatch.REMEDIES_GENERAL_RECOMMENDATIONS),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Lightbulb,
                    color = AppTheme.InfoColor,
                    size = 36.dp
                )
            }
        )

        recommendations.forEach { rec ->
            KitBullet(text = rec, markerColor = AppTheme.InfoColor)
        }
    }
}

@Composable
private fun RemediesTab(
    result: RemediesResult,
    selectedCategory: RemedyCategory?,
    onCategoryChange: (RemedyCategory?) -> Unit,
    expandedId: String?,
    onExpandChange: (String) -> Unit,
    searchQuery: String,
    listState: LazyListState
) {
    val language = LocalLanguage.current
    val filteredRemedies = remember(result, selectedCategory, searchQuery, language) {
        val baseList = if (selectedCategory == null) {
            result.prioritizedRemedies
        } else {
            result.prioritizedRemedies.filter { it.category == selectedCategory }
        }

        if (searchQuery.isBlank()) {
            baseList
        } else {
            baseList.filter { remedy ->
                remedy.title.contains(searchQuery, ignoreCase = true) ||
                        remedy.description.contains(searchQuery, ignoreCase = true) ||
                        remedy.planet?.getLocalizedName(language)?.contains(searchQuery, ignoreCase = true) == true ||
                        remedy.planet?.displayName?.contains(searchQuery, ignoreCase = true) == true
            }
        }
    }

    val categoryCounts = remember(result) {
        result.remedies.groupBy { it.category }.mapValues { it.value.size }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "category_filter") {
            CategoryFilter(
                selectedCategory = selectedCategory,
                onCategoryChange = onCategoryChange,
                categoryCounts = categoryCounts
            )
        }

        if (filteredRemedies.isEmpty()) {
            item(key = "no_results") {
                NoResultsState(searchQuery = searchQuery)
            }
        } else {
            items(
                items = filteredRemedies,
                key = { it.id }
            ) { remedy ->
                RemedyCard(
                    remedy = remedy,
                    isExpanded = expandedId == remedy.id,
                    onExpand = { onExpandChange(remedy.id) }
                )
            }
        }
    }
}

@Composable
private fun NoResultsState(searchQuery: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.SearchOff,
            contentDescription = null,
            tint = AppTheme.TextMuted,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.RowGap))
        Text(
            text = if (searchQuery.isNotBlank()) {
                stringResource(StringKeyMatch.REMEDIES_NO_RESULTS_SEARCH, searchQuery)
            } else {
                stringResource(StringKeyMatch.REMEDIES_NO_CATEGORY)
            },
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/**
 * Category pills.
 *
 * This was a LazyRow, so ten categories lived on a horizontal rail the user
 * had to discover by dragging, and each count sat in a `softWrap = false`
 * bubble that pushed the label out of its own pill. The counts are now part
 * of the label string, and the pills wrap into rows you can see all at once.
 */
@Composable
private fun CategoryFilter(
    selectedCategory: RemedyCategory?,
    onCategoryChange: (RemedyCategory?) -> Unit,
    categoryCounts: Map<RemedyCategory, Int>
) {
    val language = LocalLanguage.current
    val pillColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = AppTheme.AccentPrimary.copy(alpha = 0.16f),
        selectedLabelColor = AppTheme.AccentPrimary,
        selectedLeadingIconColor = AppTheme.AccentPrimary,
        containerColor = AppTheme.ChipBackground,
        labelColor = AppTheme.TextSecondary
    )

    ChipFlowRow {
        com.jyotish.sakha.ui.components.common.NeoVedicChoicePill(
            selected = selectedCategory == null,
            onClick = { onCategoryChange(null) },
            label = {
                Text(
                    text = stringResource(StringKeyMatch.REMEDIES_FILTER_ALL),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S18
                )
            },
            colors = pillColors
        )

        RemedyCategory.entries.forEach { category ->
            val count = categoryCounts[category] ?: 0
            val label = category.getLocalizedName(language) +
                    if (count > 0) "  $count" else ""
            com.jyotish.sakha.ui.components.common.NeoVedicChoicePill(
                selected = selectedCategory == category,
                onClick = { onCategoryChange(category) },
                label = {
                    Text(
                        text = label,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S14,
                        lineHeight = NeoVedicFontSizes.S18
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = getCategoryIcon(category),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = pillColors
            )
        }
    }
}

/**
 * One remedy, collapsed to a header and opened to the full method.
 *
 * The header used to be a `SpaceBetween` row with the title clamped to two
 * lines on the left and a priority chip on the right; the chip took whatever
 * width it wanted and the title lost its tail. Priority is now a status line
 * on its own baseline under the title, which is where a verdict belongs.
 */
@Composable
private fun RemedyCard(
    remedy: Remedy,
    isExpanded: Boolean,
    onExpand: () -> Unit
) {
    val language = LocalLanguage.current
    val categoryColor = getCategoryColor(remedy.category)
    val priorityColor = getPriorityColor(remedy.priority)

    val rotationAngle by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(300),
        label = "ChevronRotation"
    )

    val meta = listOfNotNull(
        remedy.category.getLocalizedName(language),
        remedy.planet?.getLocalizedName(language)
    ).joinToString(" · ")

    // The caller already fires haptics in onExpandChange; firing again here
    // would double-buzz every tap.
    KitCard(onClick = onExpand) {
        KitCardHeader(
            title = remedy.title,
            meta = meta,
            badge = {
                KitIconBadge(
                    icon = getCategoryIcon(remedy.category),
                    color = categoryColor,
                    size = 40.dp
                )
            },
            status = {
                StatusLine(
                    label = remedy.priority.getLocalizedName(language),
                    color = priorityColor
                )
            }
        )

        KitExpandable(expanded = isExpanded) {
            KitInnerDivider()

            KitBody(remedy.description)

            DetailSection(
                icon = Icons.Outlined.MenuBook,
                title = stringResource(StringKeyMatch.REMEDIES_METHOD),
                content = remedy.method
            )

            // Timing and duration used to share a row at half width each,
            // which is how "Saturday, before sunrise" became four lines.
            DetailSection(
                icon = Icons.Outlined.Schedule,
                title = stringResource(StringKeyMatch.REMEDIES_TIMING),
                content = remedy.timing
            )

            DetailSection(
                icon = Icons.Outlined.DateRange,
                title = stringResource(StringKeyMatch.REMEDIES_DURATION),
                content = remedy.duration
            )

            if (remedy.category == RemedyCategory.MANTRA && remedy.mantraText != null) {
                MantraSection(mantraText = remedy.mantraText!!)
            }

            if (remedy.benefits.isNotEmpty()) {
                BenefitsList(benefits = remedy.benefits)
            }

            if (remedy.cautions.isNotEmpty()) {
                CautionsList(cautions = remedy.cautions)
            }
        }

        Icon(
            imageVector = Icons.Filled.ExpandMore,
            contentDescription = if (isExpanded) {
                stringResource(StringKeyMatch.MISC_COLLAPSE)
            } else {
                stringResource(StringKeyMatch.MISC_EXPAND)
            },
            tint = AppTheme.TextMuted,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(20.dp)
                .rotate(rotationAngle)
        )
    }
}

@Composable
private fun MantraSection(mantraText: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.AccentGold.copy(alpha = 0.07f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            AppTheme.AccentGold.copy(alpha = 0.26f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            KitFieldLabel(
                text = stringResource(StringKeyMatch.REMEDIES_MANTRA_SECTION),
                color = AppTheme.AccentGold
            )
            Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
            Text(
                text = mantraText,
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S20,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary
            )
        }
    }
}

@Composable
private fun BenefitsList(benefits: List<String>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        KitFieldLabel(
            text = stringResource(StringKeyMatch.REMEDIES_BENEFITS),
            color = AppTheme.TextSecondary
        )
        benefits.forEach { benefit ->
            KitBullet(
                text = benefit,
                icon = Icons.Filled.Check,
                markerColor = AppTheme.SuccessColor
            )
        }
    }
}

@Composable
private fun CautionsList(cautions: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppTheme.WarningColor.copy(alpha = 0.07f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            AppTheme.WarningColor.copy(alpha = 0.26f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
        ) {
            KitFieldLabel(
                text = stringResource(StringKeyMatch.REMEDIES_CAUTIONS),
                color = AppTheme.WarningColor
            )
            cautions.forEach { caution ->
                KitBullet(
                    text = caution,
                    icon = Icons.Filled.Warning,
                    markerColor = AppTheme.WarningColor
                )
            }
        }
    }
}

@Composable
private fun DetailSection(
    icon: ImageVector,
    title: String,
    content: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppTheme.TextMuted,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            KitFieldLabel(text = title, color = AppTheme.TextSecondary)
            Spacer(modifier = Modifier.height(ScreenSpacing.HairGap))
            KitBody(text = content)
        }
    }
}

@Composable
private fun PlanetsTab(
    result: RemediesResult,
    listState: LazyListState
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        items(
            items = result.planetaryAnalyses,
            key = { it.planet.name }
        ) { analysis ->
            PlanetAnalysisCard(analysis)
        }
    }
}

/**
 * A planet's standing and what to do about it.
 *
 * Three things were fighting for the header row: a 48dp medallion drawing
 * `analysis.planet.symbol` (a codepoint none of the app's faces cover, so it
 * rendered as fallback junk), a two-line name-and-placement column, and a
 * 44dp progress ring with a caption under it. Strength has moved to a meter
 * below the header, the medallion carries the score, and the placement line
 * is free to wrap.
 */
@Composable
private fun PlanetAnalysisCard(analysis: PlanetaryAnalysis) {
    val language = LocalLanguage.current
    val strengthColor = getStrengthColor(analysis.strength)

    val exaltedLabel = stringResource(StringKeyMatch.PLANETARY_STATUS_EXALTED)
    val debilitatedLabel = stringResource(StringKeyMatch.PLANETARY_STATUS_DEBILITATED)
    val retrogradeLabel = stringResource(StringKeyMatch.PLANETARY_STATUS_RETROGRADE)
    val combustLabel = stringResource(StringKeyMatch.PLANETARY_STATUS_COMBUST)
    val ownSignLabel = stringResource(StringKeyMatch.PLANETARY_STATUS_OWN_SIGN)
    val friendlyLabel = stringResource(StringKeyMatch.PLANETARY_STATUS_FRIENDLY)
    val enemySignLabel = stringResource(StringKeyMatch.PLANETARY_STATUS_ENEMY_SIGN)

    val statusIndicators = buildList {
        if (analysis.isExalted) add(exaltedLabel to AppTheme.SuccessColor)
        if (analysis.isDebilitated) add(debilitatedLabel to AppTheme.ErrorColor)
        if (analysis.isRetrograde) add(retrogradeLabel to AppTheme.WarningColor)
        if (analysis.isCombust) add(combustLabel to AppTheme.ErrorColor)
        if (analysis.isOwnSign) add(ownSignLabel to AppTheme.SuccessColor)
        if (analysis.isFriendlySign) add(friendlyLabel to com.jyotish.sakha.ui.theme.SuccessDark)
        if (analysis.isEnemySign) add(enemySignLabel to AppTheme.ErrorColor)
    }

    val placement = listOf(
        analysis.sign.getLocalizedName(language),
        stringResource(StringKeyAnalysis.DIALOG_HOUSE) + " ${analysis.housePosition}",
        analysis.nakshatra.getLocalizedName(language)
    ).joinToString(" · ")

    KitCard {
        KitCardHeader(
            title = analysis.planet.getLocalizedName(language),
            meta = placement,
            badge = {
                KitBadge(
                    text = "${analysis.strengthScore}",
                    color = strengthColor,
                    size = 46.dp
                )
            }
        )

        StrengthIndicator(
            score = analysis.strengthScore,
            strength = analysis.strength
        )

        if (statusIndicators.isNotEmpty()) {
            ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                statusIndicators.forEach { (text, color) ->
                    StatusChip(text = text, color = color)
                }
            }
        }

        if (analysis.issues.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
            ) {
                analysis.issues.forEach { issue ->
                    IssueRow(text = issue)
                }
            }
        }

        if (analysis.positives.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
            ) {
                analysis.positives.forEach { positive ->
                    PositiveRow(text = positive)
                }
            }
        }

        if (analysis.needsRemedy) {
            RemedyRecommendationBanner(planet = analysis.planet)
        }
    }
}

/** Strength as a labelled bar; the ring it replaces had no room for its caption. */
@Composable
private fun StrengthIndicator(
    score: Int,
    strength: PlanetaryStrength
) {
    val strengthColor = getStrengthColor(strength)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
    ) {
        StatusLine(
            label = strength.getLocalizedName(LocalLanguage.current),
            color = strengthColor,
            detail = "$score / 100"
        )
        KitMeter(
            fraction = score / 100f,
            color = strengthColor
        )
    }
}

@Composable
private fun IssueRow(text: String) {
    KitBullet(
        text = text,
        icon = Icons.Filled.Warning,
        markerColor = AppTheme.WarningColor
    )
}

@Composable
private fun PositiveRow(text: String) {
    KitBullet(
        text = text,
        icon = Icons.Filled.Check,
        markerColor = AppTheme.SuccessColor
    )
}

@Composable
private fun RemedyRecommendationBanner(planet: Planet) {
    val weekday = getWeekdayForPlanet(planet)
    KitNote(
        text = stringResource(StringKeyMatch.REMEDIES_RECOMMENDED, 1) +
                "\n" + stringResource(StringKeyMatch.REMEDIES_BEST_DAY, weekday),
        icon = Icons.Outlined.Spa,
        tone = AppTheme.AccentPrimary
    )
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.10f),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            color.copy(alpha = 0.30f)
        ),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
    ) {
        // No `softWrap = false` here any more. The flow row that owns this chip
        // can put it on the next line; refusing to wrap only ever pushed a
        // neighbour off the card.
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

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    StateBlock(
        modifier = modifier,
        icon = Icons.Outlined.Spa,
        tint = AppTheme.TextMuted,
        title = stringResource(StringKeyMatch.REMEDIES_NO_CHART),
        body = stringResource(StringKeyMatch.REMEDIES_SELECT_CHART)
    )
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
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
            text = stringResource(StringKeyMatch.REMEDIES_ANALYZING),
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S22,
            lineHeight = NeoVedicFontSizes.S28,
            color = AppTheme.TextPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = stringResource(StringKeyMatch.REMEDIES_PREPARING),
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    StateBlock(
        modifier = modifier,
        icon = Icons.Outlined.ErrorOutline,
        tint = AppTheme.ErrorColor,
        title = stringResource(StringKey.ERROR_SOMETHING_WRONG),
        body = message
    ) {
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
                letterSpacing = 0.6.sp
            )
        }
    }
}

/**
 * The shared shape of the three full-screen states.
 *
 * Each of them used to centre a `Column` inside a `Box` with no horizontal
 * inset at all, so a long error message ran edge to edge and the title and
 * body had no breathing room between them.
 */
@Composable
private fun StateBlock(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(
        modifier = modifier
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
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        Text(
            text = body,
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S15,
            lineHeight = NeoVedicFontSizes.S22,
            color = AppTheme.TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        action?.invoke(this)
    }
}

private fun getPlanetColor(planet: Planet): Color {
    return when (planet) {
        Planet.SUN -> com.jyotish.sakha.ui.theme.WarningDark
        Planet.MOON -> com.jyotish.sakha.ui.theme.SlateLight
        Planet.MARS -> com.jyotish.sakha.ui.theme.MarsRed
        Planet.MERCURY -> com.jyotish.sakha.ui.theme.SuccessDark
        Planet.JUPITER -> com.jyotish.sakha.ui.theme.VedicGold
        Planet.VENUS -> com.jyotish.sakha.ui.theme.MarsRed
        Planet.SATURN -> com.jyotish.sakha.ui.theme.SlateDark
        Planet.RAHU -> com.jyotish.sakha.ui.theme.PlanetVenus
        Planet.KETU -> com.jyotish.sakha.ui.theme.PlanetKetu
        else -> com.jyotish.sakha.ui.theme.PlanetSaturn
    }
}

private fun getCategoryIcon(category: RemedyCategory): ImageVector {
    return when (category) {
        RemedyCategory.GEMSTONE -> Icons.Outlined.Diamond
        RemedyCategory.MANTRA -> Icons.Outlined.MusicNote
        RemedyCategory.YANTRA -> Icons.Outlined.GridView
        RemedyCategory.CHARITY -> Icons.Outlined.VolunteerActivism
        RemedyCategory.FASTING -> Icons.Outlined.Restaurant
        RemedyCategory.COLOR -> Icons.Outlined.Palette
        RemedyCategory.METAL -> Icons.Outlined.Circle
        RemedyCategory.RUDRAKSHA -> Icons.Outlined.Spa
        RemedyCategory.DEITY -> Icons.Outlined.TempleHindu
        RemedyCategory.LIFESTYLE -> Icons.Outlined.FavoriteBorder
    }
}

private fun getCategoryColor(category: RemedyCategory): Color {
    return when (category) {
        RemedyCategory.GEMSTONE -> com.jyotish.sakha.ui.theme.PlanetVenus
        RemedyCategory.MANTRA -> com.jyotish.sakha.ui.theme.WarningDark
        RemedyCategory.YANTRA -> com.jyotish.sakha.ui.theme.PlanetSaturn
        RemedyCategory.CHARITY -> com.jyotish.sakha.ui.theme.SuccessDark
        RemedyCategory.FASTING -> com.jyotish.sakha.ui.theme.MarsRed
        RemedyCategory.COLOR -> com.jyotish.sakha.ui.theme.PlanetMercury
        RemedyCategory.METAL -> com.jyotish.sakha.ui.theme.SlateDark
        RemedyCategory.RUDRAKSHA -> com.jyotish.sakha.ui.theme.PlanetKetu
        RemedyCategory.DEITY -> com.jyotish.sakha.ui.theme.MarsRed
        RemedyCategory.LIFESTYLE -> com.jyotish.sakha.ui.theme.SuccessDark
    }
}

private fun getPriorityColor(priority: RemedyPriority): Color {
    return when (priority) {
        RemedyPriority.ESSENTIAL -> com.jyotish.sakha.ui.theme.MarsRed
        RemedyPriority.HIGHLY_RECOMMENDED -> com.jyotish.sakha.ui.theme.WarningDark
        RemedyPriority.RECOMMENDED -> com.jyotish.sakha.ui.theme.SuccessDark
        RemedyPriority.OPTIONAL -> com.jyotish.sakha.ui.theme.SlateMuted
    }
}

private fun getStrengthColor(strength: PlanetaryStrength): Color {
    return when (strength) {
        PlanetaryStrength.VERY_STRONG -> com.jyotish.sakha.ui.theme.SuccessDark
        PlanetaryStrength.STRONG -> com.jyotish.sakha.ui.theme.SuccessDark
        PlanetaryStrength.MODERATE -> com.jyotish.sakha.ui.theme.WarningDark
        PlanetaryStrength.WEAK -> com.jyotish.sakha.ui.theme.WarningDark
        PlanetaryStrength.VERY_WEAK -> com.jyotish.sakha.ui.theme.MarsRed
        PlanetaryStrength.AFFLICTED -> com.jyotish.sakha.ui.theme.PlanetVenus
    }
}

@Composable
@Composable
private fun getWeekdayForPlanet(planet: Planet): String {
    return when (planet) {
        Planet.SUN -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_SUNDAY)
        Planet.MOON -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_MONDAY)
        Planet.MARS -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_TUESDAY)
        Planet.MERCURY -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_WEDNESDAY)
        Planet.JUPITER -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_THURSDAY)
        Planet.VENUS -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_FRIDAY)
        Planet.SATURN -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_SATURDAY)
        Planet.RAHU -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_SATURDAY)
        Planet.KETU -> stringResource(com.jyotish.sakha.core.common.StringKeyRemedy.WEEKDAY_TUESDAY)
        else -> ""
    }
}