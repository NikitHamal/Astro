package com.jyotish.sakha.ui.screen.main

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.ripple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAdvanced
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
import com.jyotish.sakha.ui.components.SnakeWavyProgressBar
import com.jyotish.sakha.ui.illustration.JyotishArt
import com.jyotish.sakha.ui.illustration.JyotishIllustration
import com.jyotish.sakha.ui.illustration.SakhaMascot
import com.jyotish.sakha.ui.illustration.SakhaPose
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.components.common.BigThreeLine
import com.jyotish.sakha.ui.components.common.EyebrowLabel
import com.jyotish.sakha.ui.components.common.SerifHeadline
import com.jyotish.sakha.core.model.ZodiacSign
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
    val ScreenPadding = NeoVedicTokens.ScreenPadding
    val SectionSpacing = NeoVedicTokens.SectionSpacing
    val CardSpacing = NeoVedicTokens.CardSpacing
    val CardCornerRadius = NeoVedicTokens.CardCornerRadius
    val QuickActionCardHeight = 108.dp
    val QuickActionIconContainer = 38.dp
    val QuickActionIconSize = 20.dp
    val HeroCardMinHeight = 160.dp
    val SnapshotCardMinHeight = 148.dp
    val BorderWidth = NeoVedicTokens.BorderWidth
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
    if (language == Language.NEPALI) text else text.uppercase()

private fun homeLabelFont(language: Language): FontFamily =
    if (language == Language.NEPALI) PoppinsFontFamily else SpaceGroteskFamily

private fun homeLabelSpacing(default: TextUnit, language: Language): TextUnit =
    if (language == Language.NEPALI) 0.2.sp else default

private fun homeLabelSize(default: TextUnit, language: Language, nepaliScale: Float = 1.15f): TextUnit =
    if (language == Language.NEPALI) (default.value * nepaliScale).sp else default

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HomeDesignTokens.ScreenPadding)
                    .padding(top = 10.dp)
            ) {
                EyebrowLabel(text = today.format(homeFullDateFormatter(language)))
                Spacer(modifier = Modifier.height(6.dp))
                SerifHeadline(
                    text = chart.birthData.name,
                    color = colors.TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                BigThreeLine(
                    sun = sunSign.getLocalizedName(language),
                    moon = moonSign.getLocalizedName(language),
                    rising = risingSign.getLocalizedName(language)
                )
                Spacer(modifier = Modifier.height(18.dp))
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

        // AI Astrologer Card
        item(key = "ai_astrologer_card") {
            AiAstrologerCard(
                language = language,
                onClick = { onFeatureClick(InsightFeature.AI_CHAT) }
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

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ============================================================================
// HERO DASHA CARD - Maha Dasha Period Display
// Neo-Vedic: Monochromatic hairline border, sacred corner markers, SnakeWavyProgressBar
// ============================================================================
@Composable
private fun HeroDashaCard(
    currentDasha: DashaCalculator.Mahadasha?,
    today: LocalDate,
    language: Language,
    onClick: () -> Unit
) {
    val colors = AppTheme.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HomeDesignTokens.ScreenPadding)
            .padding(top = HomeDesignTokens.ScreenPadding)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
            color = colors.CardBackground,
            border = androidx.compose.foundation.BorderStroke(
                HomeDesignTokens.BorderWidth,
                colors.BorderColor
            ),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = HomeDesignTokens.HeroCardMinHeight)
                    .padding(22.dp)
            ) {
                // Guarded: a zero-length dasha would previously divide by zero and
                // feed NaN straight into the progress bar.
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        modifier = Modifier.weight(1f, fill = false),
                        text = homeLabelText(stringResource(StringKey.CURRENT_MAHA_DASHA), language),
                        fontFamily = homeLabelFont(language),
                        fontWeight = FontWeight.Medium,
                        fontSize = homeLabelSize(com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12, language, nepaliScale = 1.25f),
                        letterSpacing = homeLabelSpacing(2.sp, language),
                        color = colors.TextMuted
                    )

                    // The elapsed share of the period reads as information; the old
                    // chevron pointed at a card that is already entirely tappable.
                    if (progress != null) {
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                            letterSpacing = 0.5.sp,
                            color = colors.TextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                if (currentDasha != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .border(
                                    width = HomeDesignTokens.BorderWidth,
                                    color = colors.BorderColor,
                                    shape = CircleShape
                                )
                                .background(colors.TextPrimary.copy(alpha = 0.04f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentDasha.planet.getLocalizedName(language).take(2),
                                fontFamily = CormorantGaramondFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                                color = colors.TextPrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${currentDasha.planet.getLocalizedName(language)} ${stringResource(StringKey.HOME_DASHA_LABEL)}",
                                fontFamily = CormorantGaramondFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S22,
                                lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S26,
                                color = colors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            val remainingDays = ChronoUnit.DAYS.between(today, currentDasha.endDate.toLocalDate())
                            val years = remainingDays / 365
                            val months = (remainingDays % 365) / 30

                            Text(
                                text = if (years > 0) {
                                    stringResource(StringKey.REMAINING_PERIOD_YEARS, years.toString(), months.toString())
                                } else {
                                    stringResource(StringKey.REMAINING_PERIOD_MONTHS, months.toString())
                                },
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                                color = colors.TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    SnakeWavyProgressBar(
                        progress = progress ?: 0f,
                        modifier = Modifier.fillMaxWidth(),
                        activeColor = colors.TextPrimary,
                        trackColor = colors.DividerColor,
                        strokeWidth = 3.dp,
                        amplitude = 3.dp,
                        waveLength = 22.dp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            modifier = Modifier.weight(1f, fill = false),
                            text = currentDasha.startDate.format(homeMonthYearFormatter(language)),
                            fontFamily = SpaceGroteskFamily,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            letterSpacing = 0.5.sp,
                            color = colors.TextMuted
                        )
                        Text(
                            text = currentDasha.endDate.format(homeMonthYearFormatter(language)),
                            fontFamily = SpaceGroteskFamily,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                            letterSpacing = 0.5.sp,
                            color = colors.TextMuted
                        )
                    }
                } else {
                    Text(
                        text = stringResource(StringKey.TAP_TO_VIEW_DASHAS),
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                        color = colors.TextMuted
                    )
                }
            }
        }
    }
}

// ============================================================================
// AI ASTROLOGER CARD - Neo-Vedic monochromatic card below Dasha Card
// ============================================================================
@Composable
private fun AiAstrologerCard(
    language: Language,
    onClick: () -> Unit
) {
    val colors = AppTheme.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HomeDesignTokens.ScreenPadding)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
            color = colors.CardBackground,
            border = androidx.compose.foundation.BorderStroke(
                HomeDesignTokens.BorderWidth,
                colors.BorderColor
            ),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 18.dp, bottom = 18.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.FEATURE_AI_CHAT),
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                        color = colors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(StringKey.FEATURE_AI_CHAT_DESC),
                        fontFamily = PoppinsFontFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                        color = colors.TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // The drawn spark carries the affordance now, so the bordered icon
                // chip and the trailing chevron both come out.
                JyotishIllustration(
                    art = JyotishArt.AiSpark,
                    sizeDp = 62.dp,
                    strokeScale = 0.9f
                )
            }
        }
    }
}

// ============================================================================
// QUICK ACTIONS - Compact 2-column Grid
// Dense vertical rhythm while preserving the original two-item horizontal layout
// ============================================================================
@Composable
private fun QuickActionsSection(
    onFeatureClick: (InsightFeature) -> Unit,
    language: Language
) {
    val colors = AppTheme.current
    val quickActions = listOf(
        QuickAction(InsightFeature.FULL_CHART, Icons.Outlined.GridView),
        QuickAction(InsightFeature.YOGAS, Icons.Outlined.AutoAwesome),
        QuickAction(InsightFeature.PREDICTIONS, Icons.Outlined.TipsAndUpdates),
        QuickAction(InsightFeature.MATCHMAKING, Icons.Outlined.Favorite),
        QuickAction(InsightFeature.REMEDIES, Icons.Outlined.Spa),
        QuickAction(InsightFeature.LAL_KITAB, Icons.Outlined.MenuBook)
    )

    Column(
        modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding)
    ) {
        SectionHeader(
            title = stringResource(StringKey.QUICK_ACTIONS),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        val actionRows = quickActions.chunked(3)
        Column(
            verticalArrangement = Arrangement.spacedBy(HomeDesignTokens.CardSpacing)
        ) {
            actionRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HomeDesignTokens.CardSpacing)
                ) {
                    row.forEach { action ->
                        QuickActionItem(
                            feature = action.feature,
                            icon = action.icon,
                            language = language,
                            onClick = { onFeatureClick(action.feature) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat((3 - row.size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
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
    val monoColor = colors.TextPrimary

    Surface(
        modifier = modifier
            .heightIn(min = HomeDesignTokens.QuickActionCardHeight),
        shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
        color = colors.CardBackground,
        border = androidx.compose.foundation.BorderStroke(
            HomeDesignTokens.BorderWidth,
            colors.BorderColor
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(HomeDesignTokens.QuickActionIconContainer)
                    .clip(CircleShape)
                    .border(1.dp, colors.BorderColor, CircleShape)
                    .background(monoColor.copy(alpha = 0.04f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = monoColor,
                    modifier = Modifier.size(HomeDesignTokens.QuickActionIconSize)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = feature.getLocalizedTitle(language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                letterSpacing = 0.1.sp,
                color = colors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class QuickAction(
    val feature: InsightFeature,
    val icon: ImageVector
)

// ============================================================================
// TODAY'S SNAPSHOT - Panchanga Strip
// Two side-by-side flat cards with hairline borders
// ============================================================================
@Composable
private fun TodaySnapshotSection(
    today: LocalDate,
    language: Language,
    onPanchangaClick: () -> Unit,
    onTransitsClick: () -> Unit
) {
    val colors = AppTheme.current

    Column(
        modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding)
    ) {
        SectionHeader(
            title = stringResource(StringKey.TODAYS_SNAPSHOT),
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(HomeDesignTokens.CardSpacing)
        ) {
            // Panchanga Card
            SnapshotCard(
                title = stringResource(StringKey.FEATURE_PANCHANGA),
                icon = Icons.Outlined.CalendarMonth,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onPanchangaClick
            ) {
                Text(
                    text = today.format(homeWeekdayFormatter(language)),
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                    color = colors.TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(StringKey.FEATURE_PANCHANGA_DESC),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                    letterSpacing = 0.5.sp,
                    color = colors.TextMuted
                )
            }

            // Transits Card
            SnapshotCard(
                title = stringResource(StringKey.FEATURE_TRANSITS),
                icon = Icons.Outlined.Sync,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onTransitsClick
            ) {
                Text(
                    text = stringResource(StringKey.VIEW_CURRENT_TRANSITS),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                    color = colors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SnapshotCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = AppTheme.current
    val language = LocalLanguage.current

    Surface(
        modifier = modifier.heightIn(min = HomeDesignTokens.SnapshotCardMinHeight),
        shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
        color = colors.CardBackground,
        border = androidx.compose.foundation.BorderStroke(
            HomeDesignTokens.BorderWidth,
            colors.BorderColor
        ),
        tonalElevation = NeoVedicTokens.CardElevation,
        shadowElevation = NeoVedicTokens.CardElevation,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = homeLabelText(title, language),
                    fontFamily = homeLabelFont(language),
                    fontWeight = FontWeight.Medium,
                    fontSize = homeLabelSize(com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12, language, nepaliScale = 1.2f),
                    letterSpacing = homeLabelSpacing(1.5.sp, language),
                    color = colors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            content()
        }
    }
}

// ============================================================================
// FEATURE CATEGORY CARD
// Expandable section with hairline border, Cinzel title, grid of features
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

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HomeDesignTokens.ScreenPadding)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            ),
        shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
        color = colors.CardBackground,
        border = androidx.compose.foundation.BorderStroke(
            HomeDesignTokens.BorderWidth,
            colors.BorderColor
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column {
            // Header - Always visible
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icon
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                        color = colors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                        color = colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Feature count
                Text(
                    text = features.size.toString(),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                    letterSpacing = 0.5.sp,
                    color = colors.TextSecondary
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Expand indicator
                val rotation by animateFloatAsState(
                    targetValue = if (isExpanded) 90f else 0f,
                    animationSpec = tween(300),
                    label = "expand_rotation"
                )

                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = if (isExpanded) stringResource(StringKeyUICommon.COLLAPSE) else stringResource(StringKeyUICommon.EXPAND),
                    tint = colors.TextMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = rotation }
                )
            }

            // Expanded Content
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = tween(300)) + fadeIn(),
                exit = shrinkVertically(animationSpec = tween(200)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 20.dp
                    )
                ) {
                    // Hairline divider
                    HorizontalDivider(
                        color = colors.DividerColor,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    // Features Grid - 2 columns
                    val chunkedFeatures = features.chunked(2)
                    chunkedFeatures.forEach { rowFeatures ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = if (rowFeatures != chunkedFeatures.last()) 8.dp else 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowFeatures.forEach { feature ->
                                CompactFeatureCard(
                                    feature = feature,
                                    language = language,
                                    onClick = { onFeatureClick(feature) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowFeatures.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactFeatureCard(
    feature: InsightFeature,
    language: Language,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.current

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius),
        color = colors.ChipBackground,
        border = androidx.compose.foundation.BorderStroke(
            HomeDesignTokens.BorderWidth,
            colors.BorderColor
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = feature.icon,
                contentDescription = null,
                tint = colors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = feature.getLocalizedTitle(language),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                lineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S18,
                color = colors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ============================================================================
// SECTION HEADER - Cinzel title, Space Grotesk subtitle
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
        Text(
            text = homeLabelText(title, language),
            fontFamily = homeLabelFont(language),
            fontWeight = FontWeight.SemiBold,
            fontSize = homeLabelSize(com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12, language, nepaliScale = 1.2f),
            letterSpacing = homeLabelSpacing(1.6.sp, language),
            color = colors.TextSecondary
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = colors.TextSubtle
            )
        }
    }
}

// ============================================================================
// EMPTY STATE - Neo-Vedic styled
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
            .padding(32.dp),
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

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(StringKey.NO_PROFILE_SELECTED),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S17,
                color = colors.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(StringKey.NO_PROFILE_MESSAGE),
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
                color = colors.TextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            // CTA button - flat, sharp corners, outlined
            OutlinedButton(
                onClick = onCreateProfile,
                modifier = Modifier
                    .height(48.dp)
                    .widthIn(min = 200.dp),
                shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    colors.TextPrimary
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.TextPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = homeLabelText(stringResource(StringKey.BTN_CREATE_CHART), language),
                    fontFamily = homeLabelFont(language),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = homeLabelSize(com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12, language, nepaliScale = 1.15f),
                    letterSpacing = homeLabelSpacing(1.5.sp, language)
                )
            }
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
@Composable
private fun getPlanetDisplayColor(planet: Planet): Color {
    return when (planet) {
        Planet.SUN -> AppTheme.PlanetSun
        Planet.MOON -> AppTheme.PlanetMoon
        Planet.MARS -> AppTheme.PlanetMars
        Planet.MERCURY -> AppTheme.PlanetMercury
        Planet.JUPITER -> AppTheme.PlanetJupiter
        Planet.VENUS -> AppTheme.PlanetVenus
        Planet.SATURN -> AppTheme.PlanetSaturn
        Planet.RAHU -> AppTheme.PlanetRahu
        Planet.KETU -> AppTheme.PlanetKetu
        else -> AppTheme.AccentPrimary
    }
}

@Composable
private fun featureDisplayColor(feature: InsightFeature): Color {
    return feature.colorToken.resolve()
}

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

@Composable
private fun FeatureColorToken.resolve(): Color {
    return when (this) {
        FeatureColorToken.AccentPrimary -> AppTheme.AccentPrimary
        FeatureColorToken.AccentGold -> AppTheme.AccentGold
        FeatureColorToken.AccentTeal -> AppTheme.AccentTeal
        FeatureColorToken.SuccessColor -> AppTheme.SuccessColor
        FeatureColorToken.WarningColor -> AppTheme.WarningColor
        FeatureColorToken.ErrorColor -> AppTheme.ErrorColor
        FeatureColorToken.LifeAreaCareer -> AppTheme.LifeAreaCareer
        FeatureColorToken.LifeAreaLove -> AppTheme.LifeAreaLove
        FeatureColorToken.LifeAreaHealth -> AppTheme.LifeAreaHealth
        FeatureColorToken.LifeAreaFinance -> AppTheme.LifeAreaFinance
        FeatureColorToken.LifeAreaSpiritual -> AppTheme.LifeAreaSpiritual
        FeatureColorToken.PlanetMoon -> AppTheme.PlanetMoon
    }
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
        icon = Icons.Outlined.GridView,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    YOGINI_DASHA(
        titleKey = StringKey.FEATURE_YOGINI_DASHA,
        descriptionKey = StringKey.FEATURE_YOGINI_DASHA_DESC,
        icon = Icons.Outlined.Timeline,
        colorToken = FeatureColorToken.LifeAreaLove,
        isImplemented = true
    ),
    ARGALA(
        titleKey = StringKey.FEATURE_ARGALA,
        descriptionKey = StringKey.FEATURE_ARGALA_DESC,
        icon = Icons.Outlined.CompareArrows,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    CHARA_DASHA(
        titleKey = StringKey.FEATURE_CHARA_DASHA,
        descriptionKey = StringKey.FEATURE_CHARA_DASHA_DESC,
        icon = Icons.Outlined.Sync,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    BHRIGU_BINDU(
        titleKey = StringKey.FEATURE_BHRIGU_BINDU,
        descriptionKey = StringKey.FEATURE_BHRIGU_BINDU_DESC,
        icon = Icons.Outlined.Stars,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    PREDICTIONS(
        titleKey = StringKey.FEATURE_PREDICTIONS,
        descriptionKey = StringKey.FEATURE_PREDICTIONS_DESC,
        icon = Icons.Outlined.AutoAwesome,
        colorToken = FeatureColorToken.AccentPrimary,
        isImplemented = true
    ),
    ASHTOTTARI_DASHA(
        titleKey = StringKey.FEATURE_ASHTOTTARI_DASHA,
        descriptionKey = StringKey.FEATURE_ASHTOTTARI_DASHA_DESC,
        icon = Icons.Outlined.Timeline,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    SUDARSHANA_CHAKRA(
        titleKey = StringKey.FEATURE_SUDARSHANA_CHAKRA,
        descriptionKey = StringKey.FEATURE_SUDARSHANA_CHAKRA_DESC,
        icon = Icons.Outlined.Sync,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    MRITYU_BHAGA(
        titleKey = StringKey.FEATURE_MRITYU_BHAGA,
        descriptionKey = StringKey.FEATURE_MRITYU_BHAGA_DESC,
        icon = Icons.Outlined.BarChart,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    LAL_KITAB(
        titleKey = StringKey.FEATURE_LAL_KITAB,
        descriptionKey = StringKey.FEATURE_LAL_KITAB_DESC,
        icon = Icons.Outlined.Spa,
        colorToken = FeatureColorToken.LifeAreaHealth,
        isImplemented = true
    ),
    DIVISIONAL_CHARTS(
        titleKey = StringKey.FEATURE_DIVISIONAL_CHARTS,
        descriptionKey = StringKey.FEATURE_DIVISIONAL_CHARTS_DESC,
        icon = Icons.Outlined.GridView,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    UPACHAYA_TRANSIT(
        titleKey = StringKey.FEATURE_UPACHAYA_TRANSIT,
        descriptionKey = StringKey.FEATURE_UPACHAYA_TRANSIT_DESC,
        icon = Icons.Outlined.Stars,
        colorToken = FeatureColorToken.SuccessColor,
        isImplemented = true
    ),
    KALACHAKRA_DASHA(
        titleKey = StringKey.FEATURE_KALACHAKRA_DASHA,
        descriptionKey = StringKey.FEATURE_KALACHAKRA_DASHA_DESC,
        icon = Icons.Outlined.HealthAndSafety,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    NARAYANA_DASHA(
        titleKey = StringKey.FEATURE_NARAYANA_DASHA,
        descriptionKey = StringKey.FEATURE_NARAYANA_DASHA_DESC,
        icon = Icons.Outlined.Timeline,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    TARABALA(
        titleKey = StringKey.FEATURE_TARABALA,
        descriptionKey = StringKey.FEATURE_TARABALA_DESC,
        icon = Icons.Outlined.Stars,
        colorToken = FeatureColorToken.PlanetMoon,
        isImplemented = true
    ),
    ARUDHA_PADA(
        titleKey = StringKey.FEATURE_ARUDHA_PADA,
        descriptionKey = StringKey.FEATURE_ARUDHA_PADA_DESC,
        icon = Icons.Outlined.Spa,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    GRAHA_YUDDHA(
        titleKey = StringKey.FEATURE_GRAHA_YUDDHA,
        descriptionKey = StringKey.FEATURE_GRAHA_YUDDHA_DESC,
        icon = Icons.Outlined.CompareArrows,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    DASHA_SANDHI(
        titleKey = StringKey.FEATURE_DASHA_SANDHI,
        descriptionKey = StringKey.FEATURE_DASHA_SANDHI_DESC,
        icon = Icons.Outlined.Timeline,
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
        icon = Icons.Outlined.Stars,
        colorToken = FeatureColorToken.AccentGold,
        isImplemented = true
    ),
    NITYA_YOGA(
        titleKey = StringKey.FEATURE_NITYA_YOGA,
        descriptionKey = StringKey.FEATURE_NITYA_YOGA_DESC,
        icon = Icons.Outlined.CalendarMonth,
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
        icon = Icons.Outlined.Warning,
        colorToken = FeatureColorToken.ErrorColor,
        isImplemented = true
    ),
    BADHAKA(
        titleKey = StringKey.FEATURE_BADHAKA,
        descriptionKey = StringKey.FEATURE_BADHAKA_DESC,
        icon = Icons.Outlined.Block,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    VIPAREETA_RAJA_YOGA(
        titleKey = StringKey.FEATURE_VIPAREETA_RAJA_YOGA,
        descriptionKey = StringKey.FEATURE_VIPAREETA_RAJA_YOGA_DESC,
        icon = Icons.Outlined.Stars,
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
        icon = Icons.Outlined.HealthAndSafety,
        colorToken = FeatureColorToken.WarningColor,
        isImplemented = true
    ),
    ASHTAVARGA_TRANSIT(
        titleKey = StringKey.FEATURE_ASHTAVARGA_TRANSIT,
        descriptionKey = StringKey.FEATURE_ASHTAVARGA_TRANSIT_DESC,
        icon = Icons.Outlined.BarChart,
        colorToken = FeatureColorToken.AccentTeal,
        isImplemented = true
    ),
    KAKSHYA_TRANSIT(
        titleKey = StringKey.FEATURE_KAKSHYA_TRANSIT,
        descriptionKey = StringKey.FEATURE_KAKSHYA_TRANSIT_DESC,
        icon = Icons.Outlined.Speed,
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
        icon = Icons.Outlined.Stars,
        colorToken = FeatureColorToken.LifeAreaSpiritual,
        isImplemented = true
    ),
    DRIG_DASHA(
        titleKey = StringKey.FEATURE_DRIG_DASHA,
        descriptionKey = StringKey.FEATURE_DRIG_DASHA_DESC,
        icon = Icons.Outlined.HealthAndSafety,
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
        icon = Icons.Outlined.AutoAwesome,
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





