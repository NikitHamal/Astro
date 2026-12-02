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


@Composable
internal fun FeatureFinderResults(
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
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (matches.isEmpty()) {
                Text(
                    text = stringResource(StringKeyDashboard.FINDER_EMPTY, query),
                    style = JyotishTypeScale.CardTitle,
                    color = colors.TextPrimary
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
// QUICK ACTIONS
// ============================================================================
@Composable
internal fun QuickActionsSection(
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
internal fun TodaySnapshotSection(
    today: LocalDate,
    language: Language,
    onPanchangaClick: () -> Unit,
    onTransitsClick: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = HomeDesignTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                support = null,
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
                .padding(14.dp),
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
internal fun FeatureCategoryCard(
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
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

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
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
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
internal fun SectionHeader(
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
