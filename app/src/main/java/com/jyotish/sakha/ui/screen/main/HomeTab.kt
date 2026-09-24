package com.jyotish.sakha.ui.screen.main

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAdvanced
import com.jyotish.sakha.core.common.StringKeyDashboard
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyShadbala
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ui.illustration.SakhaMascot
import com.jyotish.sakha.ui.illustration.SakhaPose
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.components.common.FitText
import com.jyotish.sakha.ui.components.common.BigThreeLine
import com.jyotish.sakha.ui.components.common.JyotishOutlinedButton
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.rememberPressShape
import com.jyotish.sakha.ui.components.common.EyebrowLabel
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ui.theme.displayCaps
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// ============================================================================
// NEO-VEDIC DESIGN TOKENS
// "Ethereal Vedic Grid" - Sharp, parchment-flat, scripture-like
// ============================================================================
private object HomeDesignTokens {
    val ScreenPadding = JyotishTokens.ScreenPadding
    val SectionSpacing = JyotishTokens.SectionSpacing
    val CardSpacing = JyotishTokens.CardSpacing
    val CardCornerRadius = JyotishTokens.CardCornerRadius
    val QuickActionCardHeight = 104.dp
    val QuickActionIconContainer = 40.dp
    val QuickActionIconSize = 21.dp
    val SnapshotCardMinHeight = 136.dp
    val BorderWidth = JyotishTokens.BorderWidth
}

/**
 * Every card on the home screen.
 *
 * They were six separate `Surface` calls with the same six arguments, which is
 * how one of them ended up without the press response and how the radius drifted
 * between them. One function now owns the paper, the hairline, the absence of
 * shadow, and the press morph: tapping a card pulls its corners in, so the whole
 * screen answers a finger the same way.
 */
@Composable
private fun HomeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = AppTheme.CardBackground,
    content: @Composable () -> Unit
) {
    val border = BorderStroke(HomeDesignTokens.BorderWidth, AppTheme.BorderColor)
    if (onClick == null) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
            color = color,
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
        rest = HomeDesignTokens.CardCornerRadius,
        pressed = JyotishTokens.NestedCornerRadius
    )
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = color,
        border = border,
        tonalElevation = JyotishTokens.SurfaceElevation,
        shadowElevation = JyotishTokens.SurfaceElevation,
        interactionSource = interactionSource,
        content = content
    )
}

private fun homeLocale(language: Language): Locale =
    if (language == Language.NEPALI) Locale.forLanguageTag("ne-NP") else Locale.ENGLISH

private fun homeMonthYearFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy", homeLocale(language))

private fun homeWeekdayFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE", homeLocale(language))

private fun homeFullDateFormatter(language: Language): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM d, yyyy", homeLocale(language))

private fun homeLabelText(text: String, language: Language): String =
    displayCaps(text, language)

private fun homeLabelFont(language: Language): FontFamily =
    if (language == Language.NEPALI) PoppinsFontFamily else SpaceGroteskFamily

private fun homeLabelSpacing(default: TextUnit, language: Language): TextUnit =
    if (language == Language.NEPALI) 0.2.sp else default

private fun homeLabelSize(default: TextUnit, language: Language, nepaliScale: Float = 1.15f): TextUnit =
    if (language == Language.NEPALI) (default.value * nepaliScale).sp else default

/**
 * The small tracked label that opens a card or a section.
 *
 * Deliberately unclamped. Every one of these used to be `maxLines = 1` at 12sp
 * in `TextMuted`, which is how "ASCENDANT" became "ASCENDAN…" and how the
 * section titles disappeared into the page.
 */
@Composable
private fun HomeEyebrow(
    text: String,
    language: Language,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.TextSecondary
) {
    Text(
        text = homeLabelText(text, language),
        modifier = modifier,
        style = JyotishTypeScale.MonoStandfirst,
        color = color
    )
}

@Composable
private fun rememberZonedNow(
    timeline: DashaCalculator.DashaTimeline?,
    fallbackZone: ZoneId,
    refreshMs: Long = 60_000L
): LocalDateTime {
    val now by produceState(
        initialValue = timeline?.nowInTimelineZone() ?: LocalDateTime.now(fallbackZone),
        key1 = timeline,
        key2 = fallbackZone
    ) {
        while (true) {
            value = timeline?.nowInTimelineZone() ?: LocalDateTime.now(fallbackZone)
            delay(refreshMs)
        }
    }
    return now
}

// ============================================================================
// MAIN HOME TAB COMPOSABLE - CELESTIAL DASHBOARD
// ============================================================================
@Composable
fun HomeTab(
    chart: VedicChart?,
    onFeatureClick: (InsightFeature) -> Unit,
    onAddNewChart: () -> Unit = {},
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 100.dp)
) {
    if (chart == null) {
        EmptyHomeState(
            onCreateProfile = onAddNewChart,
            modifier = modifier
        )
        return
    }

    val listState = rememberLazyListState()
    val colors = AppTheme.current
    val language = LocalLanguage.current

    // Pre-calculate dasha data once
    val dashaTimeline = remember(chart) {
        try {
            DashaCalculator.calculateDashaTimeline(chart)
        } catch (e: Exception) {
            null
        }
    }
    val fallbackZone = remember(chart.birthData.timezone) { resolveZoneId(chart.birthData.timezone) }
    val now = rememberZonedNow(timeline = dashaTimeline, fallbackZone = fallbackZone)
    val today = now.toLocalDate()
    val currentDasha = remember(dashaTimeline, now) {
        dashaTimeline?.getDashaAtDate(now)?.mahadasha
    }

    // Fifty-six tools behind six accordions is a filing cabinet, not a menu.
    // The query matches a feature's name, its description and its enum name, so
    // "varga", "saturn" and "shodashvarga" all land somewhere; while it is
    // empty the screen is exactly what it was.
    var featureQuery by rememberSaveable { mutableStateOf("") }
    val featureMatches = remember(featureQuery, language) {
        val needle = featureQuery.trim()
        if (needle.isBlank()) {
            emptyList()
        } else {
            InsightFeature.entries.filter { feature ->
                feature.getLocalizedTitle(language).contains(needle, ignoreCase = true) ||
                    feature.getLocalizedDescription(language).contains(needle, ignoreCase = true) ||
                    feature.name.replace('_', ' ').contains(needle, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(colors.ScreenBackground),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(HomeDesignTokens.SectionSpacing)
    ) {
        // Identity header — dated masthead + Big Three inline (glyph + sign)
        item(key = "identity_header") {
            val sunSign = remember(chart) {
                chart.planetPositions.find { it.planet == Planet.SUN }?.sign
                    ?: ZodiacSign.fromLongitude(chart.planetPositions.firstOrNull()?.longitude ?: 0.0)
            }
            val moonSign = remember(chart) {
                chart.planetPositions.find { it.planet == Planet.MOON }?.sign ?: sunSign
            }
            val risingSign = remember(chart) { ZodiacSign.fromLongitude(chart.ascendant) }
            // A masthead, not a card. The first thing on the screen should be the
            // reader's own name and sky, set on the page rather than boxed on it —
            // and the date replaces the old hardcoded English greeting, so the
            // header finally localises.
            //
            // It used to spend about 150dp saying four short things: a 28sp name
            // with 16 and 20dp of air around it, and a Big Three stacked two lines
            // deep. The name is the same name every time the app opens, so it does
            // not need display size to be recognised — it needs to be first. At
            // section weight with the Big Three folded onto one line the whole
            // block reads in the same glance and gives back a third of the fold.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HomeDesignTokens.ScreenPadding)
                    .padding(top = JyotishTokens.SpaceSM)
            ) {
                EyebrowLabel(
                    text = today.format(homeFullDateFormatter(language)),
                    color = colors.TextSecondary
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                Text(
                    text = chart.birthData.name,
                    style = JyotishTypeScale.SectionTitleEmphasized,
                    color = colors.TextPrimary
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
                BigThreeLine(
                    sun = sunSign.getLocalizedName(language),
                    moon = moonSign.getLocalizedName(language),
                    rising = risingSign.getLocalizedName(language)
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))
                HorizontalDivider(
                    thickness = HomeDesignTokens.BorderWidth,
                    color = colors.DividerColor
                )
            }
        }

        // Hero Section - Current Maha Dasha
        item(key = "hero_dasha") {
            HeroDashaCard(
                currentDasha = currentDasha,
                today = today,
                language = language,
                onClick = { onFeatureClick(InsightFeature.DASHAS) }
            )
        }

        // Quick Actions - Bento Grid
        item(key = "quick_actions") {
            QuickActionsSection(
                onFeatureClick = onFeatureClick,
                language = language
            )
        }

        // Today's Snapshot - Panchanga Strip
        item(key = "today_snapshot") {
            TodaySnapshotSection(
                today = today,
                language = language,
                onPanchangaClick = { onFeatureClick(InsightFeature.PANCHANGA) },
                onTransitsClick = { onFeatureClick(InsightFeature.TRANSITS) }
            )
        }

        // Chart Analysis Section Header
        item(key = "chart_analysis_header") {
            SectionHeader(
                title = stringResource(StringKey.HOME_CHART_ANALYSIS),
                subtitle = stringResource(StringKey.HOME_EXPLORE_FEATURES),
                modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding)
            )
        }

        item(key = "feature_finder") {
            FeatureFinderField(
                query = featureQuery,
                onQueryChange = { featureQuery = it },
                modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding)
            )
        }

        if (featureQuery.isNotBlank()) {
            item(key = "feature_matches") {
                FeatureFinderResults(
                    matches = featureMatches,
                    query = featureQuery,
                    language = language,
                    onFeatureClick = onFeatureClick
                )
            }
        } else {
            // Feature Categories
            item(key = "category_core") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_CORE_ANALYSIS),
                    subtitle = stringResource(StringKey.CATEGORY_CORE_DESC),
                    icon = Icons.Outlined.GridView,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.CORE.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_dashas") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_TIMING_SYSTEMS),
                    subtitle = stringResource(StringKey.CATEGORY_TIMING_DESC),
                    icon = Icons.Outlined.Timeline,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.TIMING_SYSTEMS.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_predictions") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_PREDICTIONS),
                    subtitle = stringResource(StringKey.CATEGORY_PREDICTIONS_DESC),
                    icon = Icons.Outlined.AutoAwesome,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.PREDICTIONS.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_strength") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_STRENGTH_ANALYSIS),
                    subtitle = stringResource(StringKey.CATEGORY_STRENGTH_DESC),
                    icon = Icons.Outlined.Speed,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.STRENGTH_ANALYSIS.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_advanced") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_ADVANCED),
                    subtitle = stringResource(StringKey.CATEGORY_ADVANCED_DESC),
                    icon = Icons.Outlined.Psychology,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.ADVANCED.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }

            item(key = "category_remedial") {
                FeatureCategoryCard(
                    title = stringResource(StringKey.CATEGORY_REMEDIAL),
                    subtitle = stringResource(StringKey.CATEGORY_REMEDIAL_DESC),
                    icon = Icons.Outlined.Spa,
                    accentColor = colors.TextPrimary,
                    features = FeatureCategory.REMEDIAL.features,
                    onFeatureClick = onFeatureClick,
                    language = language
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * The feature finder.
 *
 * Six accordions is a reasonable way to *store* fifty-six tools and a poor way
 * to find one, because finding one means knowing which of six words it was
 * filed under. Typing does not.
 */
@Composable
private fun FeatureFinderField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.current
    val keyboardController = LocalSoftwareKeyboardController.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = stringResource(StringKeyDashboard.FINDER_HINT, InsightFeature.entries.size),
                style = JyotishTypeScale.DataValue,
                color = colors.TextMuted
            )
        },
        textStyle = JyotishTypeScale.DataValue.copy(color = colors.TextPrimary),
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = colors.TextMuted,
                modifier = Modifier.size(JyotishTokens.IconRow)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(StringKeyDashboard.FINDER_CLEAR),
                        tint = colors.TextMuted,
                        modifier = Modifier.size(JyotishTokens.IconRow)
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.AccentPrimary.copy(alpha = 0.5f),
            unfocusedBorderColor = colors.BorderColor,
            focusedContainerColor = colors.CardBackground,
            unfocusedContainerColor = colors.CardBackground,
            cursorColor = colors.AccentPrimary
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
        shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
        // heightIn, not height: a hard height clips the text at large system
        // font scales, which is the bug the remedies search field already fixed.
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
    )
}

@Composable
private fun FeatureFinderResults(
    matches: List<InsightFeature>,
    query: String,
    language: Language,
    onFeatureClick: (InsightFeature) -> Unit
) {
    val colors = AppTheme.current

    HomeCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HomeDesignTokens.ScreenPadding)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (matches.isEmpty()) {
                Text(
                    text = stringResource(StringKeyDashboard.FINDER_EMPTY, query),
                    style = JyotishTypeScale.CardTitle,
                    color = colors.TextPrimary
                )
                Text(
                    text = stringResource(StringKeyDashboard.FINDER_EMPTY_HINT),
                    style = JyotishTypeScale.DataValue,
                    color = colors.TextSecondary
                )
            } else {
                matches.forEach { feature ->
                    FeatureRow(
                        feature = feature,
                        language = language,
                        onClick = { onFeatureClick(feature) }
                    )
                }
            }
        }
    }
}

// ============================================================================
// HERO DASHA CARD - Maha Dasha Period Display
// ============================================================================
@Composable
private fun HeroDashaCard(
    currentDasha: DashaCalculator.Mahadasha?,
    today: LocalDate,
    language: Language,
    onClick: () -> Unit
) {
    val colors = AppTheme.current

    // Guarded: a zero-length dasha would divide by zero and feed NaN straight
    // into the ring.
    val progress = currentDasha?.let { dasha ->
        val totalDays = ChronoUnit.DAYS.between(
            dasha.startDate.toLocalDate(),
            dasha.endDate.toLocalDate()
        ).toFloat()
        if (totalDays <= 0f) {
            0f
        } else {
            val elapsedDays = ChronoUnit.DAYS.between(
                dasha.startDate.toLocalDate(),
                today
            ).toFloat()
            (elapsedDays / totalDays).coerceIn(0f, 1f)
        }
    }

    HomeCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HomeDesignTokens.ScreenPadding),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(JyotishTokens.SpaceLG),
            verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceMD)
        ) {
            HomeEyebrow(
                text = stringResource(StringKey.CURRENT_MAHA_DASHA),
                language = language
            )

            if (currentDasha != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DashaProgressRing(progress = progress ?: 0f)

                    Spacer(modifier = Modifier.width(JyotishTokens.SpaceLG))

                    // No clamp on the title: this is the one line the reader
                    // opened the app for, and in Nepali it runs to two.
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${currentDasha.planet.getLocalizedName(language)} ${stringResource(StringKey.HOME_DASHA_LABEL)}",
                            style = JyotishTypeScale.CardTitle,
                            color = colors.TextPrimary
                        )

                        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))

                        val remainingDays = ChronoUnit.DAYS.between(today, currentDasha.endDate.toLocalDate())
                        val years = remainingDays / 365
                        val months = (remainingDays % 365) / 30

                        Text(
                            text = if (years > 0) {
                                stringResource(StringKey.REMAINING_PERIOD_YEARS, years.toString(), months.toString())
                            } else {
                                stringResource(StringKey.REMAINING_PERIOD_MONTHS, months.toString())
                            },
                            style = JyotishTypeScale.DataValue,
                            color = colors.TextSecondary
                        )
                    }
                }

                HorizontalDivider(
                    thickness = HomeDesignTokens.BorderWidth,
                    color = colors.DividerColor
                )

                // Each date owns half the row and aligns outward. Under
                // SpaceBetween a long localised month name grew into the other
                // date until the two touched.
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = currentDasha.startDate.format(homeMonthYearFormatter(language)),
                        style = JyotishTypeScale.Meta,
                        color = colors.TextSecondary
                    )
                    Text(
                        modifier = Modifier.weight(1f),
                        text = currentDasha.endDate.format(homeMonthYearFormatter(language)),
                        textAlign = TextAlign.End,
                        style = JyotishTypeScale.Meta,
                        color = colors.TextSecondary
                    )
                }
            } else {
                Text(
                    text = stringResource(StringKey.TAP_TO_VIEW_DASHAS),
                    style = JyotishTypeScale.BodyLarge,
                    color = colors.TextSecondary
                )
            }
        }
    }
}

/**
 * The elapsed share of a dasha, drawn as the medallion rather than under it.
 *
 * The card used to state the same number three times: a percentage pill in the
 * header, a wavy bar across the middle, and the date range beneath. The ring
 * folds the first two into one object — the arc is the quantity, the numeral in
 * the middle is the same quantity read out — and the medallion it replaces was
 * only ever holding the planet's initial next to the planet's spelled-out name.
 *
 * A plain arc, not a wavy one. The wave was motion on a figure that moves once
 * a decade, and it read as a decoration rather than as a measurement.
 */
@Composable
private fun DashaProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    diameter: Dp = 62.dp,
    stroke: Dp = 3.dp
) {
    val colors = AppTheme.current
    val sweep by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = JyotishMotion.data(),
        label = "dashaRingSweep"
    )

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        val track = colors.DividerColor
        val active = colors.TextPrimary
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = stroke.toPx()
            val inset = width / 2f
            val arcSize = Size(size.width - width, size.height - width)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = width)
            )
            if (sweep > 0f) {
                drawArc(
                    color = active,
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = width, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "${(progress * 100).toInt()}%",
            style = JyotishTypeScale.DataValueEmphasized,
            color = colors.TextPrimary
        )
    }
}

// ============================================================================
// QUICK ACTIONS
// ============================================================================
@Composable
private fun QuickActionsSection(
    onFeatureClick: (InsightFeature) -> Unit,
    language: Language
) {
    val quickActions = listOf(
        QuickAction(InsightFeature.FULL_CHART, Icons.Outlined.GridView),
        QuickAction(InsightFeature.YOGAS, Icons.Outlined.AutoAwesome),
        QuickAction(InsightFeature.PREDICTIONS, Icons.Outlined.TipsAndUpdates),
        QuickAction(InsightFeature.MATCHMAKING, Icons.Outlined.Favorite),
        QuickAction(InsightFeature.REMEDIES, Icons.Outlined.Spa),
        QuickAction(InsightFeature.LAL_KITAB, Icons.Outlined.MenuBook)
    )

    Column(
        modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(title = stringResource(StringKey.QUICK_ACTIONS))

        // Two columns, not three. A third of the screen left the label about
        // 96dp, so every feature name longer than "Yogas" wrapped and was then
        // ellipsised; at two columns it owns ~130dp and sets whole.
        quickActions.chunked(2).forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(HomeDesignTokens.CardSpacing)
            ) {
                row.forEach { action ->
                    QuickActionItem(
                        feature = action.feature,
                        icon = action.icon,
                        language = language,
                        onClick = { onFeatureClick(action.feature) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuickActionItem(
    feature: InsightFeature,
    icon: ImageVector,
    language: Language,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.current

    HomeCard(
        modifier = modifier.heightIn(min = HomeDesignTokens.QuickActionCardHeight),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // A squircle, matching the badges and the icon actions. The bordered
            // circle read as a bullet point sitting on top of the tile.
            Box(
                modifier = Modifier
                    .size(HomeDesignTokens.QuickActionIconContainer)
                    .background(
                        color = colors.ChipBackground,
                        shape = RoundedCornerShape(HomeDesignTokens.QuickActionIconContainer * 0.36f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.TextPrimary,
                    modifier = Modifier.size(HomeDesignTokens.QuickActionIconSize)
                )
            }

            // Unclamped. The row measures IntrinsicSize.Max so a two-line label
            // makes both tiles taller instead of losing its second line.
            Text(
                text = feature.getLocalizedTitle(language),
                style = JyotishTypeScale.DataValue,
                color = colors.TextPrimary
            )
        }
    }
}

private data class QuickAction(
    val feature: InsightFeature,
    val icon: ImageVector
)

// ============================================================================
// TODAY'S SNAPSHOT
// ============================================================================
@Composable
private fun TodaySnapshotSection(
    today: LocalDate,
    language: Language,
    onPanchangaClick: () -> Unit,
    onTransitsClick: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(title = stringResource(StringKey.TODAYS_SNAPSHOT))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(HomeDesignTokens.CardSpacing)
        ) {
            SnapshotCard(
                label = stringResource(StringKey.FEATURE_PANCHANGA),
                icon = Icons.Outlined.CalendarMonth,
                headline = today.format(homeWeekdayFormatter(language)),
                support = stringResource(StringKey.FEATURE_PANCHANGA_DESC),
                onClick = onPanchangaClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            SnapshotCard(
                label = stringResource(StringKey.FEATURE_TRANSITS),
                icon = Icons.Outlined.Sync,
                headline = stringResource(StringKey.FEATURE_TRANSITS_DESC),
                support = null,
                onClick = onTransitsClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

/**
 * Half-width card: tracked label, serif headline, optional grey support line.
 *
 * Was a content slot whose label was clamped to one line beside the icon, so
 * "Panchanga" in Nepali lost its tail. Label and headline both wrap freely and
 * the pair of cards is measured at IntrinsicSize.Max, so they stay level.
 */
@Composable
private fun SnapshotCard(
    label: String,
    icon: ImageVector,
    headline: String,
    support: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.current
    val language = LocalLanguage.current

    HomeCard(
        modifier = modifier.heightIn(min = HomeDesignTokens.SnapshotCardMinHeight),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                HomeEyebrow(
                    text = label,
                    language = language,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = headline,
                style = JyotishTypeScale.SectionTitle,
                color = colors.TextPrimary
            )

            if (support != null) {
                Text(
                    text = support,
                    style = JyotishTypeScale.DataValue,
                    color = colors.TextSecondary
                )
            }
        }
    }
}

// ============================================================================
// FEATURE CATEGORY CARD - expandable group of features
// ============================================================================
@Composable
private fun FeatureCategoryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    features: List<InsightFeature>,
    onFeatureClick: (InsightFeature) -> Unit,
    language: Language
) {
    val colors = AppTheme.current
    var isExpanded by remember { mutableStateOf(false) }

    HomeCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HomeDesignTokens.ScreenPadding)
            .animateContentSize(animationSpec = JyotishMotion.sizeSpec)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(14.dp))

                // Both lines were clamped to one line and the subtitle sat in
                // TextSubtle at 13sp: the two longest category names and every
                // description were cut mid-word. Nothing here is clamped now.
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = title,
                        style = JyotishTypeScale.CardTitle,
                        color = colors.TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = JyotishTypeScale.DataValue,
                        color = colors.TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                KitBadge(
                    text = features.size.toString(),
                    color = colors.TextSecondary,
                    size = 30.dp
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Springs, not a 220ms curve: the chevron settles with the card
                // it belongs to instead of finishing before the rows arrive.
                val rotation by animateFloatAsState(
                    targetValue = if (isExpanded) 90f else 0f,
                    animationSpec = JyotishMotion.standard(),
                    label = "expand_rotation"
                )

                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = if (isExpanded) {
                        stringResource(StringKeyUICommon.COLLAPSE)
                    } else {
                        stringResource(StringKeyUICommon.EXPAND)
                    },
                    tint = colors.TextSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = JyotishMotion.expandIn(),
                exit = JyotishMotion.collapseOut()
            ) {
                Column(
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(
                        color = colors.DividerColor,
                        thickness = HomeDesignTokens.BorderWidth,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // One feature per row, each carrying the sentence that says
                    // what it does. The grid was two tiles wide and name-only,
                    // which is how a reader ends up with fifty-six tools and no
                    // idea what most of them are for. Every entry has had a
                    // `descriptionKey` since the enum was written and nothing
                    // had ever printed one.
                    features.forEach { feature ->
                        FeatureRow(
                            feature = feature,
                            language = language,
                            onClick = { onFeatureClick(feature) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * One feature, named and explained.
 *
 * The row is full width, so a name never has to be shrunk to fit half a tile —
 * which is what [FitText] was doing here, and what "Shodashvarg / a" was before
 * that. The second line is the feature's own `descriptionKey`, which the enum
 * has always carried and no screen has ever read.
 */
@Composable
private fun FeatureRow(
    feature: InsightFeature,
    language: Language,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.current

    HomeCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        color = colors.ChipBackground
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = JyotishTokens.ListItemMinHeight)
                .padding(horizontal = JyotishTokens.SpaceSM, vertical = JyotishTokens.SpaceXS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = feature.icon,
                contentDescription = null,
                tint = colors.TextPrimary,
                modifier = Modifier.size(JyotishTokens.IconSmall)
            )

            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = feature.getLocalizedTitle(language),
                    style = JyotishTypeScale.DataValue,
                    color = colors.TextPrimary
                )
                Text(
                    text = feature.getLocalizedDescription(language),
                    style = JyotishTypeScale.DataLabel,
                    color = colors.TextSubtle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ============================================================================
// SECTION HEADER
// ============================================================================
@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val colors = AppTheme.current
    val language = LocalLanguage.current

    Column(modifier = modifier) {
        HomeEyebrow(text = title, language = language)
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                style = JyotishTypeScale.BodyLarge,
                color = colors.TextSecondary
            )
        }
    }
}

// ============================================================================
// EMPTY STATE
// ============================================================================
@Composable
private fun EmptyHomeState(
    onCreateProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.current
    val language = LocalLanguage.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ScreenBackground)
            .padding(horizontal = 28.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Sakha greeting the reader: a first-run screen is the one place the
            // app can introduce itself rather than show an icon in a circle.
            SakhaMascot(pose = SakhaPose.Namaste, sizeDp = 152.dp)

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            Text(
                text = stringResource(StringKey.NO_PROFILE_SELECTED),
                style = JyotishTypeScale.SectionTitleEmphasized,
                color = colors.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(StringKey.NO_PROFILE_MESSAGE),
                style = JyotishTypeScale.BodyLarge,
                color = colors.TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXL))

            // The app's own outlined button: pill at rest, squircle under the
            // finger. A first-run screen is exactly where the reader should meet
            // the vocabulary the rest of the app is written in.
            JyotishOutlinedButton(
                text = stringResource(StringKey.BTN_CREATE_CHART),
                onClick = onCreateProfile,
                icon = Icons.Outlined.Add,
                modifier = Modifier.widthIn(max = 320.dp)
            )
        }
    }
}

// ============================================================================
// FEATURE CATEGORIES
// ============================================================================
enum class FeatureCategory(val features: List<InsightFeature>) {
    CORE(
        listOf(
            InsightFeature.FULL_CHART,
            InsightFeature.PLANETS,
            InsightFeature.NAKSHATRA_ANALYSIS,
            InsightFeature.DIVISIONAL_CHARTS,
            InsightFeature.SHODASHVARGA,
            InsightFeature.ASHTAKAVARGA
        )
    ),
    TIMING_SYSTEMS(
        listOf(
            InsightFeature.DASHAS,
            InsightFeature.YOGINI_DASHA,
            InsightFeature.CHARA_DASHA,
            InsightFeature.ASHTOTTARI_DASHA,
            InsightFeature.SUDARSHANA_CHAKRA,
            InsightFeature.KALACHAKRA_DASHA,
            InsightFeature.NARAYANA_DASHA,
            InsightFeature.SHOOLA_DASHA,
            InsightFeature.DASHA_SANDHI,
            InsightFeature.DRIG_DASHA
        )
    ),
    PREDICTIONS(
        listOf(
            InsightFeature.PREDICTIONS,
            InsightFeature.YOGAS,
            InsightFeature.TRANSITS,
            InsightFeature.VARSHAPHALA,
            InsightFeature.PRASHNA,
            InsightFeature.MUHURTA,
            InsightFeature.NATIVE_ANALYSIS,
            InsightFeature.SAPTAMSA
        )
    ),
    STRENGTH_ANALYSIS(
        listOf(
            InsightFeature.SHADBALA,
            InsightFeature.STHANA_BALA,
            InsightFeature.KALA_BALA,
            InsightFeature.DRIG_BALA,
            InsightFeature.ISHTA_KASHTA_PHALA,
            InsightFeature.AVASTHA
        )
    ),
    ADVANCED(
        listOf(
            InsightFeature.ARGALA,
            InsightFeature.ARUDHA_PADA,
            InsightFeature.BHRIGU_BINDU,
            InsightFeature.SARVATOBHADRA_CHAKRA,
            InsightFeature.GRAHA_YUDDHA,
            InsightFeature.MRITYU_BHAGA,
            InsightFeature.GOCHARA_VEDHA,
            InsightFeature.NADI_AMSHA,
            InsightFeature.NITYA_YOGA,
            InsightFeature.TARABALA,
            InsightFeature.UPACHAYA_TRANSIT,
            InsightFeature.ASHTAVARGA_TRANSIT,
            InsightFeature.KAKSHYA_TRANSIT,
            InsightFeature.JAIMINI_KARAKA
        )
    ),
    REMEDIAL(
        listOf(
            InsightFeature.REMEDIES,
            InsightFeature.LAL_KITAB,
            InsightFeature.SAHAM,
            InsightFeature.MARAKA,
            InsightFeature.BADHAKA,
            InsightFeature.KEMADRUMA_YOGA,
            InsightFeature.PANCH_MAHAPURUSHA,
            InsightFeature.VIPAREETA_RAJA_YOGA,
            InsightFeature.MATCHMAKING,
            InsightFeature.CHART_COMPARISON,
            InsightFeature.PANCHANGA
        )
    )
}

// ============================================================================
// HELPER FUNCTIONS
// ============================================================================

enum class FeatureColorToken {
    AccentPrimary,
    AccentGold,
    AccentTeal,
    SuccessColor,
    WarningColor,
    ErrorColor,
    LifeAreaCareer,
    LifeAreaLove,
    LifeAreaHealth,
    LifeAreaFinance,
    LifeAreaSpiritual,
    PlanetMoon
}

// ============================================================================
// INSIGHT FEATURE ENUM (Preserved from original)
// ============================================================================
@Stable
enum class InsightFeature(
    val titleKey: StringKeyInterface,
    val descriptionKey: StringKeyInterface,
    val icon: ImageVector,
    val colorToken: FeatureColorToken,
    val isImplemented: Boolean
) {
    FULL_CHART(
        titleKey = StringKey.FEATURE_BIRTH_CHART,
        descriptionKey = StringKey.FEATURE_BIRTH_CHART_DESC,
        icon = Icons.Outlined.GridView,
        colorToken = FeatureColorToken.AccentPrimary,
        isImplemented = true
    ),
    PLANETS(
        titleKey = StringKey.FEATURE_PLANETS,
        descriptionKey = StringKey.FEATURE_PLANETS_DESC,
        icon = Icons.Outlined.Public,
        colorToken = FeatureColorToken.LifeAreaCareer,
        isImplemented = true
    ),
    YOGAS(
        titleKey = StringKey.FEATURE_YOGAS,
        descriptionKey = StringKey.FEATURE_YOGAS_DESC,
        icon = Icons.Outlined.AutoAwesome,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    DASHAS(
        titleKey = StringKeyDosha.DASHA_TITLE_VIMSOTTARI,
        descriptionKey = StringKey.FEATURE_DASHAS_DESC,
        icon = Icons.Outlined.Timeline,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    TRANSITS(
        titleKey = StringKey.FEATURE_TRANSITS,
        descriptionKey = StringKey.FEATURE_TRANSITS_DESC,
        icon = Icons.Outlined.Sync,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    ASHTAKAVARGA(
        titleKey = StringKey.FEATURE_ASHTAKAVARGA,
        descriptionKey = StringKey.FEATURE_ASHTAKAVARGA_DESC,
        icon = Icons.Outlined.BarChart,
        colorToken = FeatureColorToken.SuccessColor,
        isImplemented = true
    ),
    PANCHANGA(
        titleKey = StringKey.FEATURE_PANCHANGA,
        descriptionKey = StringKey.FEATURE_PANCHANGA_DESC,
        icon = Icons.Outlined.CalendarMonth,
        colorToken = FeatureColorToken.LifeAreaFinance,
        isImplemented = true
    ),
    MATCHMAKING(
        titleKey = StringKey.FEATURE_MATCHMAKING,
        descriptionKey = StringKey.FEATURE_MATCHMAKING_DESC,
        icon = Icons.Outlined.Favorite,
        colorToken = FeatureColorToken.LifeAreaLove,
        isImplemented = true
    ),
    MUHURTA(
        titleKey = StringKey.FEATURE_MUHURTA,
        descriptionKey = StringKey.FEATURE_MUHURTA_DESC,
        icon = Icons.Outlined.AccessTime,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    REMEDIES(
        titleKey = StringKey.FEATURE_REMEDIES,
        descriptionKey = StringKey.FEATURE_REMEDIES_DESC,
        icon = Icons.Outlined.Spa,
        colorToken = FeatureColorToken.LifeAreaHealth,
        isImplemented = true
    ),
    VARSHAPHALA(
        titleKey = StringKey.FEATURE_VARSHAPHALA,
        descriptionKey = StringKey.FEATURE_VARSHAPHALA_DESC,
        icon = Icons.Outlined.Cake,
        colorToken = FeatureColorToken.LifeAreaCareer,
        isImplemented = true
    ),
    PRASHNA(
        titleKey = StringKey.FEATURE_PRASHNA,
        descriptionKey = StringKey.FEATURE_PRASHNA_DESC,
        icon = Icons.Outlined.HelpOutline,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    CHART_COMPARISON(
        titleKey = StringKey.FEATURE_SYNASTRY,
        descriptionKey = StringKey.FEATURE_SYNASTRY_DESC,
        icon = Icons.Outlined.CompareArrows,
        colorToken = FeatureColorToken.LifeAreaFinance,
        isImplemented = true
    ),
    NAKSHATRA_ANALYSIS(
        titleKey = StringKey.FEATURE_NAKSHATRAS,
        descriptionKey = StringKey.FEATURE_NAKSHATRAS_DESC,
        icon = Icons.Outlined.Stars,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    SHADBALA(
        titleKey = StringKey.FEATURE_SHADBALA,
        descriptionKey = StringKey.FEATURE_SHADBALA_DESC,
        icon = Icons.Outlined.Speed,
        colorToken = FeatureColorToken.SuccessColor,
        isImplemented = true
    ),
    SHODASHVARGA(
        titleKey = StringKey.FEATURE_SHODASHVARGA,
        descriptionKey = StringKey.FEATURE_SHODASHVARGA_DESC,
        icon = Icons.Outlined.Apps,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    YOGINI_DASHA(
        titleKey = StringKey.FEATURE_YOGINI_DASHA,
        descriptionKey = StringKey.FEATURE_YOGINI_DASHA_DESC,
        icon = Icons.Outlined.Waves,
        colorToken = FeatureColorToken.LifeAreaLove,
        isImplemented = true
    ),
    ARGALA(
        titleKey = StringKey.FEATURE_ARGALA,
        descriptionKey = StringKey.FEATURE_ARGALA_DESC,
        icon = Icons.Outlined.Lock,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    CHARA_DASHA(
        titleKey = StringKey.FEATURE_CHARA_DASHA,
        descriptionKey = StringKey.FEATURE_CHARA_DASHA_DESC,
        icon = Icons.Outlined.Loop,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    BHRIGU_BINDU(
        titleKey = StringKey.FEATURE_BHRIGU_BINDU,
        descriptionKey = StringKey.FEATURE_BHRIGU_BINDU_DESC,
        icon = Icons.Outlined.MyLocation,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    PREDICTIONS(
        titleKey = StringKey.FEATURE_PREDICTIONS,
        descriptionKey = StringKey.FEATURE_PREDICTIONS_DESC,
        icon = Icons.Outlined.TipsAndUpdates,
        colorToken = FeatureColorToken.AccentPrimary,
        isImplemented = true
    ),
    ASHTOTTARI_DASHA(
        titleKey = StringKey.FEATURE_ASHTOTTARI_DASHA,
        descriptionKey = StringKey.FEATURE_ASHTOTTARI_DASHA_DESC,
        icon = Icons.Outlined.Schedule,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    SUDARSHANA_CHAKRA(
        titleKey = StringKey.FEATURE_SUDARSHANA_CHAKRA,
        descriptionKey = StringKey.FEATURE_SUDARSHANA_CHAKRA_DESC,
        icon = Icons.Outlined.Adjust,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    MRITYU_BHAGA(
        titleKey = StringKey.FEATURE_MRITYU_BHAGA,
        descriptionKey = StringKey.FEATURE_MRITYU_BHAGA_DESC,
        icon = Icons.Outlined.ReportProblem,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    LAL_KITAB(
        titleKey = StringKey.FEATURE_LAL_KITAB,
        descriptionKey = StringKey.FEATURE_LAL_KITAB_DESC,
        icon = Icons.Outlined.MenuBook,
        colorToken = FeatureColorToken.LifeAreaHealth,
        isImplemented = true
    ),
    DIVISIONAL_CHARTS(
        titleKey = StringKey.FEATURE_DIVISIONAL_CHARTS,
        descriptionKey = StringKey.FEATURE_DIVISIONAL_CHARTS_DESC,
        icon = Icons.Outlined.Dashboard,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    UPACHAYA_TRANSIT(
        titleKey = StringKey.FEATURE_UPACHAYA_TRANSIT,
        descriptionKey = StringKey.FEATURE_UPACHAYA_TRANSIT_DESC,
        icon = Icons.Outlined.TrendingUp,
        colorToken = FeatureColorToken.SuccessColor,
        isImplemented = true
    ),
    KALACHAKRA_DASHA(
        titleKey = StringKey.FEATURE_KALACHAKRA_DASHA,
        descriptionKey = StringKey.FEATURE_KALACHAKRA_DASHA_DESC,
        icon = Icons.Outlined.Explore,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    NARAYANA_DASHA(
        titleKey = StringKey.FEATURE_NARAYANA_DASHA,
        descriptionKey = StringKey.FEATURE_NARAYANA_DASHA_DESC,
        icon = Icons.Outlined.Route,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    TARABALA(
        titleKey = StringKey.FEATURE_TARABALA,
        descriptionKey = StringKey.FEATURE_TARABALA_DESC,
        icon = Icons.Outlined.AutoGraph,
        colorToken = FeatureColorToken.PlanetMoon,
        isImplemented = true
    ),
    ARUDHA_PADA(
        titleKey = StringKey.FEATURE_ARUDHA_PADA,
        descriptionKey = StringKey.FEATURE_ARUDHA_PADA_DESC,
        icon = Icons.Outlined.Theaters,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    GRAHA_YUDDHA(
        titleKey = StringKey.FEATURE_GRAHA_YUDDHA,
        descriptionKey = StringKey.FEATURE_GRAHA_YUDDHA_DESC,
        icon = Icons.Outlined.FlashOn,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    DASHA_SANDHI(
        titleKey = StringKey.FEATURE_DASHA_SANDHI,
        descriptionKey = StringKey.FEATURE_DASHA_SANDHI_DESC,
        icon = Icons.Outlined.CallSplit,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    GOCHARA_VEDHA(
        titleKey = StringKey.FEATURE_GOCHARA_VEDHA,
        descriptionKey = StringKey.FEATURE_GOCHARA_VEDHA_DESC,
        icon = Icons.Outlined.Block,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    KEMADRUMA_YOGA(
        titleKey = StringKey.FEATURE_KEMADRUMA_YOGA,
        descriptionKey = StringKey.FEATURE_KEMADRUMA_YOGA_DESC,
        icon = Icons.Outlined.Brightness2,
        colorToken = FeatureColorToken.PlanetMoon,
        isImplemented = true
    ),
    PANCH_MAHAPURUSHA(
        titleKey = StringKey.FEATURE_PANCH_MAHAPURUSHA,
        descriptionKey = StringKey.FEATURE_PANCH_MAHAPURUSHA_DESC,
        icon = Icons.Outlined.NightsStay,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    NITYA_YOGA(
        titleKey = StringKey.FEATURE_NITYA_YOGA,
        descriptionKey = StringKey.FEATURE_NITYA_YOGA_DESC,
        icon = Icons.Outlined.Link,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    AVASTHA(
        titleKey = StringKey.FEATURE_AVASTHA,
        descriptionKey = StringKey.FEATURE_AVASTHA_DESC,
        icon = Icons.Outlined.Psychology,
        colorToken = FeatureColorToken.AccentPrimary,
        isImplemented = true
    ),
    MARAKA(
        titleKey = StringKey.FEATURE_MARAKA,
        descriptionKey = StringKey.FEATURE_MARAKA_DESC,
        icon = Icons.Outlined.Dangerous,
        colorToken = FeatureColorToken.ErrorColor,
        isImplemented = true
    ),
    BADHAKA(
        titleKey = StringKey.FEATURE_BADHAKA,
        descriptionKey = StringKey.FEATURE_BADHAKA_DESC,
        icon = Icons.Outlined.DoNotDisturbOn,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    VIPAREETA_RAJA_YOGA(
        titleKey = StringKey.FEATURE_VIPAREETA_RAJA_YOGA,
        descriptionKey = StringKey.FEATURE_VIPAREETA_RAJA_YOGA_DESC,
        icon = Icons.Outlined.Bolt,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    ISHTA_KASHTA_PHALA(
        titleKey = StringKey.FEATURE_ISHTA_KASHTA_PHALA,
        descriptionKey = StringKey.FEATURE_ISHTA_KASHTA_PHALA_DESC,
        icon = Icons.Outlined.Balance,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    SHOOLA_DASHA(
        titleKey = StringKey.FEATURE_SHOOLA_DASHA,
        descriptionKey = StringKey.FEATURE_SHOOLA_DASHA_DESC,
        icon = Icons.Outlined.Warning,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    ASHTAVARGA_TRANSIT(
        titleKey = StringKey.FEATURE_ASHTAVARGA_TRANSIT,
        descriptionKey = StringKey.FEATURE_ASHTAVARGA_TRANSIT_DESC,
        icon = Icons.Outlined.StackedLineChart,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    KAKSHYA_TRANSIT(
        titleKey = StringKey.FEATURE_KAKSHYA_TRANSIT,
        descriptionKey = StringKey.FEATURE_KAKSHYA_TRANSIT_DESC,
        icon = Icons.Outlined.Layers,
        colorToken = FeatureColorToken.AccentPrimary,
        isImplemented = true
    ),
    NADI_AMSHA(
        titleKey = StringKeyAdvanced.NADI_TITLE,
        descriptionKey = StringKeyAdvanced.NADI_DESC,
        icon = Icons.Outlined.Timer,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    SARVATOBHADRA_CHAKRA(
        titleKey = StringKeyShadbala.SARVATOBHADRA_TITLE,
        descriptionKey = StringKeyShadbala.SARVATOBHADRA_DESC,
        icon = Icons.Outlined.Grid4x4,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    DRIG_BALA(
        titleKey = StringKeyShadbala.DRIG_TITLE,
        descriptionKey = StringKeyShadbala.DRIG_DESC,
        icon = Icons.Outlined.Visibility,
        colorToken = FeatureColorToken.SuccessColor,
        isImplemented = true
    ),
    STHANA_BALA(
        titleKey = StringKeyShadbala.STHANA_TITLE,
        descriptionKey = StringKeyShadbala.STHANA_DESC,
        icon = Icons.Outlined.Home,
        colorToken = FeatureColorToken.LifeAreaCareer,
        isImplemented = true
    ),
    KALA_BALA(
        titleKey = StringKeyShadbala.KALA_TITLE,
        descriptionKey = StringKeyShadbala.KALA_DESC,
        icon = Icons.Outlined.Timelapse,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    SAHAM(
        titleKey = StringKeyShadbala.SAHAM_TITLE,
        descriptionKey = StringKeyShadbala.SAHAM_DESC,
        icon = Icons.Outlined.Calculate,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    NATIVE_ANALYSIS(
        titleKey = StringKey.FEATURE_NATIVE_ANALYSIS,
        descriptionKey = StringKey.FEATURE_NATIVE_ANALYSIS_DESC,
        icon = Icons.Outlined.Person,
        colorToken = FeatureColorToken.AccentPrimary,
        isImplemented = true
    ),
    JAIMINI_KARAKA(
        titleKey = StringKey.FEATURE_JAIMINI_KARAKA,
        descriptionKey = StringKey.FEATURE_JAIMINI_KARAKA_DESC,
        icon = Icons.Outlined.Groups,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    DRIG_DASHA(
        titleKey = StringKey.FEATURE_DRIG_DASHA,
        descriptionKey = StringKey.FEATURE_DRIG_DASHA_DESC,
        icon = Icons.Outlined.RemoveRedEye,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    SAPTAMSA(
        titleKey = StringKey.FEATURE_SAPTAMSA,
        descriptionKey = StringKey.FEATURE_SAPTAMSA_DESC,
        icon = Icons.Outlined.ChildCare,
        colorToken = FeatureColorToken.LifeAreaLove,
        isImplemented = true
    ),
    AI_CHAT(
        titleKey = StringKey.FEATURE_AI_CHAT,
        descriptionKey = StringKey.FEATURE_AI_CHAT_DESC,
        icon = Icons.Outlined.Forum,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    );

    fun getLocalizedTitle(language: Language): String {
        return StringResources.get(titleKey, language)
    }

    fun getLocalizedDescription(language: Language): String {
        return StringResources.get(descriptionKey, language)
    }

    companion object {
        val implementedFeatures: List<InsightFeature> by lazy(LazyThreadSafetyMode.PUBLICATION) {
            entries.filter { it.isImplemented }
        }

        val comingSoonFeatures: List<InsightFeature> by lazy(LazyThreadSafetyMode.PUBLICATION) {
            entries.filter { !it.isImplemented }
        }
    }
}

private fun resolveZoneId(timezone: String): ZoneId {
    return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
        ?: ZoneId.systemDefault()
}


