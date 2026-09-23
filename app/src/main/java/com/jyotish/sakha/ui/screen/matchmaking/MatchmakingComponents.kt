package com.jyotish.sakha.ui.screen.matchmaking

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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.CompatibilityRating
import com.jyotish.sakha.core.model.GunaAnalysis
import com.jyotish.sakha.core.model.ManglikAnalysis
import com.jyotish.sakha.core.model.ManglikDosha
import com.jyotish.sakha.core.model.ManglikCompatibilityLevel
import com.jyotish.sakha.core.model.MatchmakingResult
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitBullet
import com.jyotish.sakha.ui.components.common.KitFieldLabel
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import kotlinx.coroutines.delay

/**
 * Reusable UI components for matchmaking screens.
 *
 * These components handle:
 * - Score visualization (circular progress, bars)
 * - Profile comparison displays
 * - Dosha analysis cards
 * - Guna analysis cards
 * - Color/icon utilities for ratings and severity
 */

// ============================================
// COLOR & ICON UTILITIES
// ============================================

/**
 * Get the appropriate color for a compatibility rating.
 */
@Composable
fun getRatingColor(rating: CompatibilityRating): Color {
    return when (rating) {
        CompatibilityRating.EXCELLENT -> AppTheme.SuccessColor
        CompatibilityRating.GOOD -> AppTheme.SuccessColor
        CompatibilityRating.AVERAGE -> AppTheme.WarningColor
        CompatibilityRating.BELOW_AVERAGE -> AppTheme.WarningColor
        CompatibilityRating.POOR -> AppTheme.ErrorColor
    }
}

/**
 * Get the appropriate icon for a compatibility rating.
 */
fun getRatingIcon(rating: CompatibilityRating): ImageVector {
    return when (rating) {
        CompatibilityRating.EXCELLENT -> Icons.Filled.Stars
        CompatibilityRating.GOOD -> Icons.Filled.ThumbUp
        CompatibilityRating.AVERAGE -> Icons.Outlined.Balance
        CompatibilityRating.BELOW_AVERAGE -> Icons.Outlined.TrendingDown
        CompatibilityRating.POOR -> Icons.Filled.Cancel
    }
}

/**
 * Get color based on Manglik compatibility level.
 */
@Composable
fun getManglikStatusColor(level: ManglikCompatibilityLevel): Color {
    return when (level) {
        ManglikCompatibilityLevel.EXCELLENT -> AppTheme.SuccessColor
        ManglikCompatibilityLevel.GOOD -> AppTheme.SuccessColor
        ManglikCompatibilityLevel.AVERAGE -> AppTheme.WarningColor
        ManglikCompatibilityLevel.BELOW_AVERAGE -> AppTheme.WarningColor
        ManglikCompatibilityLevel.POOR -> AppTheme.ErrorColor
    }
}

/**
 * Get icon for Manglik compatibility level.
 */
@Composable
fun getManglikStatusIcon(level: ManglikCompatibilityLevel): ImageVector {
    return when (level) {
        ManglikCompatibilityLevel.EXCELLENT -> Icons.Filled.CheckCircle
        ManglikCompatibilityLevel.GOOD -> Icons.Filled.CheckCircle
        ManglikCompatibilityLevel.AVERAGE -> Icons.Outlined.Info
        ManglikCompatibilityLevel.BELOW_AVERAGE -> Icons.Outlined.Info
        ManglikCompatibilityLevel.POOR -> Icons.Filled.Dangerous
    }
}

/**
 * Get color based on Manglik Dosha severity.
 */
@Composable
fun getManglikSeverityColor(dosha: ManglikDosha): Color {
    return when (dosha) {
        ManglikDosha.NONE -> AppTheme.SuccessColor
        ManglikDosha.PARTIAL -> AppTheme.WarningColor
        ManglikDosha.FULL -> AppTheme.ErrorColor
        ManglikDosha.DOUBLE -> AppTheme.ErrorColor // Dark red for severe
    }
}

// ============================================
// PROFILE SELECTION COMPONENTS
// ============================================

/**
 * Connection indicator showing heart icon between profiles.
 */
@Composable
fun ConnectionIndicator(
    isConnected: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isConnected) 1.2f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isConnected) {
            Icon(
                Icons.Filled.Favorite,
                contentDescription = stringResource(StringKeyMatch.MATCH_CONNECTED),
                tint = AppTheme.LifeAreaLove,
                modifier = Modifier
                    .size(28.dp)
                    .scale(scale)
            )
        } else {
            Icon(
                Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(StringKeyMatch.MATCH_NOT_CONNECTED),
                tint = AppTheme.TextSubtle,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ============================================
// SCORE DISPLAY COMPONENTS
// ============================================

/**
 * Quick insight chip showing a label and value.
 */
@Composable
fun QuickInsightChip(
    label: String,
    value: String,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.8f),
                fontFamily = SpaceGroteskFamily
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = color,
                fontFamily = SpaceGroteskFamily
            )
        }
    }
}

// ============================================
// COMPARISON COMPONENTS
// ============================================

/**
 * Row showing comparison between bride and groom values.
 *
 * The label used to sit in a non-wrapping chip between the two values, which
 * meant a long Nepali label ate the middle of the row and both values got
 * squeezed against the edges. The label is now an overline across the full
 * width and the two values split the row beneath it.
 */
@Composable
fun ComparisonRow(
    label: String,
    brideValue: String,
    groomValue: String
) {
    ComparisonValues(
        label = label,
        brideValue = brideValue,
        groomValue = groomValue,
        valueSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
        valueLineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
        verticalPadding = 8.dp
    )
}

/**
 * Nakshatra comparison row - same structure, heavier type.
 */
@Composable
fun NakshatraComparisonRow(
    label: String,
    brideValue: String,
    groomValue: String
) {
    ComparisonValues(
        label = label,
        brideValue = brideValue,
        groomValue = groomValue,
        valueSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16,
        valueLineHeight = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S22,
        verticalPadding = 10.dp
    )
}

@Composable
private fun ComparisonValues(
    label: String,
    brideValue: String,
    groomValue: String,
    valueSize: androidx.compose.ui.unit.TextUnit,
    valueLineHeight: androidx.compose.ui.unit.TextUnit,
    verticalPadding: androidx.compose.ui.unit.Dp
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = verticalPadding),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
    ) {
        KitFieldLabel(label)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                brideValue,
                modifier = Modifier.weight(1f),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = valueSize,
                lineHeight = valueLineHeight,
                color = AppTheme.LifeAreaLove,
                textAlign = TextAlign.Start
            )
            Text(
                groomValue,
                modifier = Modifier.weight(1f),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = valueSize,
                lineHeight = valueLineHeight,
                color = AppTheme.AccentTeal,
                textAlign = TextAlign.End
            )
        }
    }
}

// ============================================
// STATE COMPONENTS
// ============================================

/**
 * Calculating/loading state with animated icon.
 */
@Composable
fun CalculatingState() {
    val infiniteTransition = rememberInfiniteTransition(label = "calculating")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing)
        ),
        label = "rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(64.dp),
                    color = AppTheme.AccentPrimary.copy(alpha = 0.3f),
                    strokeWidth = 4.dp
                )
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier
                        .size(28.dp)
                        .rotate(rotation)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                stringResource(StringKeyMatch.MATCH_ANALYZING_COMPATIBILITY),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stringResource(StringKeyMatch.MATCH_CALCULATING_DOSHAS),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextMuted
            )
        }
    }
}

/**
 * Error card with retry button.
 *
 * The retry button used to sit unweighted at the end of the same row as the
 * message, so a two-line error squeezed into a narrow column beside it. The
 * button now sits under the text where it has room for a full label.
 */
@Composable
fun ErrorCard(
    error: String,
    onRetry: () -> Unit
) {
    KitCard(
        modifier = Modifier.padding(horizontal = ScreenSpacing.ScreenHorizontal),
        background = AppTheme.ErrorColor.copy(alpha = 0.07f),
        border = AppTheme.ErrorColor.copy(alpha = 0.28f)
    ) {
        KitCardHeader(
            title = stringResource(StringKeyMatch.MATCH_CALCULATION_ERROR),
            badge = { KitIconBadge(icon = Icons.Filled.ErrorOutline, color = AppTheme.ErrorColor, size = 40.dp) }
        )
        KitBody(error, color = AppTheme.ErrorColor.copy(alpha = 0.85f))
        TextButton(
            onClick = onRetry,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
        ) {
            Text(
                stringResource(StringKey.BTN_RETRY),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = AppTheme.ErrorColor
            )
        }
    }
}

// ============================================
// MANGLIK ANALYSIS COMPONENTS
// ============================================

@Composable
fun ManglikFactorBlock(
    title: String,
    items: List<String>,
    tone: Color,
    marker: String = "•",
    icon: ImageVector? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tone.copy(alpha = 0.07f),
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.NeoVedicTokens.ElementCornerRadius)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)
        ) {
            KitFieldLabel(title, color = tone)
            items.forEach { item ->
                KitBullet(
                    text = item,
                    marker = marker,
                    markerColor = tone,
                    textColor = AppTheme.TextSecondary,
                    icon = icon
                )
            }
        }
    }
}

// ============================================
// REMEDY COMPONENTS
// ============================================

/**
 * Individual remedy item with numbered indicator.
 */
@Composable
fun RemedyItem(number: Int, remedy: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            AppTheme.AccentPrimary.copy(alpha = 0.2f),
                            AppTheme.AccentSecondary.copy(alpha = 0.2f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AppTheme.AccentPrimary,
                fontFamily = SpaceGroteskFamily
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            remedy,
            style = MaterialTheme.typography.bodyMedium,
            color = AppTheme.TextSecondary,
            lineHeight = 22.sp,
            modifier = Modifier.weight(1f),
            fontFamily = PoppinsFontFamily
        )
    }
}


