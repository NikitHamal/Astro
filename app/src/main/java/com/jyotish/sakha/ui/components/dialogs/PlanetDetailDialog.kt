package com.jyotish.sakha.ui.components.dialogs

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import com.jyotish.sakha.ui.theme.CinzelDecorativeFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jyotish.sakha.core.common.StringKeyAnalysis as StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.PlanetaryShadbala
import com.jyotish.sakha.ephemeris.RetrogradeCombustionCalculator
import com.jyotish.sakha.ephemeris.ShadbalaCalculator
import com.jyotish.sakha.data.localization.LocalLanguage

/**
 * Comprehensive planet detail dialog showing position, strength, and interpretations.
 */
@Composable
fun PlanetDetailDialog(
    planetPosition: PlanetPosition,
    chart: VedicChart,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val shadbala = remember(chart) {
        ShadbalaCalculator.calculatePlanetShadbala(context, planetPosition, chart)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            color = DialogColors.DialogBackground,
            border = BorderStroke(NeoVedicTokens.BorderWidth, DialogColors.DividerColor.copy(alpha = 0.6f))
        ) {
            Column {
                PlanetDialogHeader(planetPosition, onDismiss)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(NeoVedicTokens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(NeoVedicTokens.ScreenPadding)
                ) {
                    item { PlanetPositionCard(planetPosition) }
                    item { ShadbalaCard(shadbala) }
                    item { SignificationsCard(planetPosition.planet) }
                    item { HousePlacementCard(planetPosition) }
                    item { PlanetStatusCard(planetPosition, chart) }
                    item { PredictionsCard(planetPosition, shadbala) }
                }
            }
        }
    }
}

@Composable
private fun PlanetDialogHeader(
    planetPosition: PlanetPosition,
    onDismiss: () -> Unit
) {
    val planetColor = DialogColors.getPlanetColor(planetPosition.planet)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = DialogColors.DialogSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NeoVedicTokens.ScreenPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(planetColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = planetPosition.planet.localizedAbbr(),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S20,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFamily = CinzelDecorativeFamily
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = planetPosition.planet.getLocalizedName(LocalLanguage.current),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S22,
                        fontWeight = FontWeight.Bold,
                        color = DialogColors.TextPrimary,
                        fontFamily = CinzelDecorativeFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${planetPosition.sign.getLocalizedName(LocalLanguage.current)} • ${stringResource(StringKeyAnalysis.HOUSE)} ${planetPosition.house}",
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        color = DialogColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = stringResource(StringKeyAnalysis.DIALOG_CLOSE), tint = DialogColors.TextPrimary)
            }
        }
    }
}

@Composable
private fun PlanetPositionCard(position: PlanetPosition) {
    DialogCard(title = stringResource(StringKeyAnalysis.DIALOG_POSITION_DETAILS), icon = Icons.Outlined.LocationOn) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DetailRow(stringResource(StringKeyAnalysis.DIALOG_ZODIAC_SIGN), position.sign.getLocalizedName(LocalLanguage.current), DialogColors.AccentTeal)
            DetailRow(stringResource(StringKeyAnalysis.DIALOG_DEGREE), formatDegree(position.longitude), DialogColors.TextPrimary)
            DetailRow(stringResource(StringKeyAnalysis.DIALOG_HOUSE), "${stringResource(StringKeyAnalysis.HOUSE)} ${position.house.localized()}", DialogColors.AccentGold)
            DetailRow(stringResource(StringKeyAnalysis.DIALOG_NAKSHATRA), "${position.nakshatra.getLocalizedName(LocalLanguage.current)} (${stringResource(StringKeyAnalysis.PANCHANGA_PADA)} ${position.nakshatraPada.localized()})", DialogColors.AccentPurple)
            DetailRow(stringResource(StringKeyAnalysis.DIALOG_NAKSHATRA_LORD), position.nakshatra.ruler.getLocalizedName(LocalLanguage.current), DialogColors.TextSecondary)
            DetailRow(stringResource(StringKeyAnalysis.DIALOG_NAKSHATRA_DEITY), position.nakshatra.deity, DialogColors.TextSecondary)
            if (position.isRetrograde) {
                DetailRow(stringResource(StringKeyAnalysis.DIALOG_MOTION), stringResource(StringKeyAnalysis.DIALOG_RETROGRADE), DialogColors.AccentOrange)
            }
        }
    }
}

@Composable
private fun ShadbalaCard(shadbala: PlanetaryShadbala) {
    DialogCard(title = stringResource(StringKeyAnalysis.DIALOG_STRENGTH_ANALYSIS), icon = Icons.Outlined.TrendingUp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val strengthPercentage = (shadbala.percentageOfRequired / 150.0).coerceIn(0.0, 1.0).toFloat()
            val color = DialogColors.getStrengthColor(shadbala.percentageOfRequired)

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        modifier = Modifier.weight(1f, fill = false),
                        text = stringResource(StringKeyAnalysis.DIALOG_OVERALL, String.format("%.2f", shadbala.totalRupas), String.format("%.2f", shadbala.requiredRupas)),
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                        fontWeight = FontWeight.SemiBold,
                        color = DialogColors.TextPrimary
                    )
                    Text(
                        text = shadbala.strengthRating.displayName,
                        fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { strengthPercentage },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)),
                    color = color,
                    trackColor = DialogColors.DividerColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(StringKeyAnalysis.DIALOG_PERCENT_OF_REQUIRED, String.format("%.1f", shadbala.percentageOfRequired)),
                    fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S12,
                    color = DialogColors.TextMuted
                )
            }

            HorizontalDivider(color = DialogColors.DividerColor)

            Text(stringResource(StringKeyAnalysis.DIALOG_STRENGTH_BREAKDOWN), fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14, fontWeight = FontWeight.SemiBold, color = DialogColors.TextSecondary)

            StrengthRow(stringResource(StringKeyAnalysis.DIALOG_STHANA_BALA), shadbala.sthanaBala.total, 180.0)
            StrengthRow(stringResource(StringKeyAnalysis.DIALOG_DIG_BALA), shadbala.digBala, 60.0)
            StrengthRow(stringResource(StringKeyAnalysis.DIALOG_KALA_BALA), shadbala.kalaBala.total, 180.0)
            StrengthRow(stringResource(StringKeyAnalysis.DIALOG_CHESTA_BALA), shadbala.chestaBala, 60.0)
            StrengthRow(stringResource(StringKeyAnalysis.DIALOG_NAISARGIKA_BALA), shadbala.naisargikaBala, 60.0)
            StrengthRow(stringResource(StringKeyAnalysis.DIALOG_DRIK_BALA), shadbala.drikBala, 60.0)
        }
    }
}

@Composable
private fun SignificationsCard(planet: Planet) {
    val significations = getPlanetSignifications(planet)

    DialogCard(title = stringResource(StringKeyAnalysis.DIALOG_SIGNIFICATIONS), icon = Icons.Outlined.Info) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val natureColor = when (significations.natureKey) {
                StringKeyAnalysis.PLANET_SUN_NATURE,
                StringKeyAnalysis.PLANET_MARS_NATURE,
                StringKeyAnalysis.PLANET_SATURN_NATURE,
                StringKeyAnalysis.PLANET_RAHU_NATURE,
                StringKeyAnalysis.PLANET_KETU_NATURE -> DialogColors.AccentRose
                StringKeyAnalysis.PLANET_MOON_NATURE,
                StringKeyAnalysis.PLANET_JUPITER_NATURE,
                StringKeyAnalysis.PLANET_VENUS_NATURE -> DialogColors.AccentGreen
                StringKeyAnalysis.PLANET_MERCURY_NATURE -> DialogColors.AccentOrange
                else -> DialogColors.AccentOrange
            }
            DetailRow(stringResource(StringKeyAnalysis.DIALOG_NATURE), significations.nature, natureColor)
            DetailRow(stringResource(StringKeyAnalysis.DIALOG_ELEMENT), significations.element, DialogColors.TextSecondary)

            Text(stringResource(StringKeyAnalysis.DIALOG_REPRESENTS), fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13, fontWeight = FontWeight.SemiBold, color = DialogColors.TextSecondary)
            significations.represents.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(DialogColors.AccentGold, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = item, fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13, color = DialogColors.TextPrimary)
                }
            }

            Text(stringResource(StringKeyAnalysis.DIALOG_BODY_PARTS), fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13, fontWeight = FontWeight.SemiBold, color = DialogColors.TextSecondary)
            Text(text = significations.bodyParts, fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13, color = DialogColors.TextPrimary)

            Text(stringResource(StringKeyAnalysis.DIALOG_PROFESSIONS), fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13, fontWeight = FontWeight.SemiBold, color = DialogColors.TextSecondary)
            Text(text = significations.professions, fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13, color = DialogColors.TextPrimary)
        }
    }
}

@Composable
private fun HousePlacementCard(position: PlanetPosition) {
    val interpretation = getHousePlacementInterpretation(position.planet, position.house)

    DialogCard(title = stringResource(StringKeyAnalysis.DIALOG_HOUSE_PLACEMENT, position.house), icon = Icons.Outlined.Home) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = interpretation.houseName,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S15,
                fontWeight = FontWeight.SemiBold,
                color = DialogColors.AccentGold
            )
            Text(
                text = interpretation.houseSignification,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                color = DialogColors.TextSecondary
            )
            HorizontalDivider(color = DialogColors.DividerColor)
            Text(
                text = interpretation.interpretation,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                color = DialogColors.TextPrimary,
                lineHeight = 22.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanetStatusCard(position: PlanetPosition, chart: VedicChart) {
    val conditions = remember(chart) {
        RetrogradeCombustionCalculator.analyzePlanetaryConditions(chart)
    }
    val planetCondition = conditions.getCondition(position.planet)

    DialogCard(title = stringResource(StringKeyAnalysis.DIALOG_STATUS_CONDITIONS), icon = Icons.Outlined.FactCheck) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val dignity = getDignity(position.planet, position.sign)
            StatusChip(label = stringResource(StringKeyAnalysis.DIALOG_DIGNITY), value = stringResource(dignity.statusKey), color = dignity.color)

            if (position.isRetrograde) {
                StatusChip(label = stringResource(StringKeyAnalysis.DIALOG_MOTION), value = stringResource(StringKeyAnalysis.DIALOG_RETROGRADE), color = DialogColors.AccentOrange)
            }

            planetCondition?.let { cond ->
                if (cond.combustionStatus != RetrogradeCombustionCalculator.CombustionStatus.NOT_COMBUST) {
                    StatusChip(
                        label = stringResource(StringKeyAnalysis.DIALOG_COMBUSTION),
                        value = cond.combustionStatus.displayName,
                        color = DialogColors.AccentRose
                    )
                }

                if (cond.isInPlanetaryWar) {
                    StatusChip(
                        label = stringResource(StringKeyAnalysis.DIALOG_PLANETARY_WAR),
                        value = stringResource(StringKeyAnalysis.DIALOG_AT_WAR_WITH, cond.warData?.loser?.getLocalizedName(LocalLanguage.current) ?: ""),
                        color = DialogColors.AccentPurple
                    )
                }
            }
        }
    }
}

@Composable
private fun PredictionsCard(
    position: PlanetPosition,
    shadbala: PlanetaryShadbala
) {
    val predictions = getPlanetPredictions(position, shadbala)

    DialogCard(title = stringResource(StringKeyAnalysis.DIALOG_INSIGHTS_PREDICTIONS), icon = Icons.Outlined.AutoAwesome) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            predictions.forEach { prediction ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        when (prediction.type) {
                            PredictionType.POSITIVE -> Icons.Default.CheckCircle
                            PredictionType.NEGATIVE -> Icons.Default.Warning
                            PredictionType.NEUTRAL -> Icons.Default.Info
                        },
                        contentDescription = null,
                        tint = when (prediction.type) {
                            PredictionType.POSITIVE -> DialogColors.AccentGreen
                            PredictionType.NEGATIVE -> DialogColors.AccentOrange
                            PredictionType.NEUTRAL -> DialogColors.AccentBlue
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = prediction.title,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S14,
                            fontWeight = FontWeight.SemiBold,
                            color = DialogColors.TextPrimary,
                            fontFamily = SpaceGroteskFamily
                        )
                        Text(
                            text = prediction.description,
                            fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S13,
                            color = DialogColors.TextSecondary,
                            lineHeight = 20.sp,
                            fontFamily = PoppinsFontFamily
                        )
                    }
                }
            }
        }
    }
}

// Helper data classes and functions

data class PlanetSignifications(
    val nature: String,
    val natureKey: com.jyotish.sakha.core.common.StringKeyInterface,
    val element: String,
    val represents: List<String>,
    val bodyParts: String,
    val professions: String
)

data class HousePlacementInterpretation(
    val houseName: String,
    val houseSignification: String,
    val interpretation: String
)

data class Dignity(val statusKey: com.jyotish.sakha.core.common.StringKeyInterface, val color: Color)

data class Prediction(
    val type: PredictionType,
    val title: String,
    val description: String
)

enum class PredictionType { POSITIVE, NEGATIVE, NEUTRAL }

@Composable
private fun formatDegree(degree: Double): String {
    val normalizedDegree = (degree % 360.0 + 360.0) % 360.0
    val deg = normalizedDegree.toInt()
    val min = ((normalizedDegree - deg) * 60).toInt()
    val sec = ((((normalizedDegree - deg) * 60) - min) * 60).toInt()

    val degSym = stringResource(StringKeyUIExtra.DEGREE)
    val minSym = stringResource(StringKeyUIExtra.ARC_MINUTE)
    val secSym = stringResource(StringKeyUIExtra.ARC_SECOND)

    return "$deg$degSym $min$minSym $sec$secSym"
}

@Composable
private fun getPlanetSignifications(planet: Planet): PlanetSignifications {
    return when (planet) {
        Planet.SUN -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_SUN_NATURE),
            natureKey = StringKeyAnalysis.PLANET_SUN_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_SUN_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_SUN_REPRESENTS_1),
                stringResource(StringKey.PLANET_SUN_REPRESENTS_2),
                stringResource(StringKey.PLANET_SUN_REPRESENTS_3),
                stringResource(StringKey.PLANET_SUN_REPRESENTS_4),
                stringResource(StringKey.PLANET_SUN_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_SUN_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_SUN_PROFESSIONS)
        )
        Planet.MOON -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_MOON_NATURE),
            natureKey = StringKeyAnalysis.PLANET_MOON_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_MOON_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_MOON_REPRESENTS_1),
                stringResource(StringKey.PLANET_MOON_REPRESENTS_2),
                stringResource(StringKey.PLANET_MOON_REPRESENTS_3),
                stringResource(StringKey.PLANET_MOON_REPRESENTS_4),
                stringResource(StringKey.PLANET_MOON_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_MOON_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_MOON_PROFESSIONS)
        )
        Planet.MARS -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_MARS_NATURE),
            natureKey = StringKeyAnalysis.PLANET_MARS_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_MARS_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_MARS_REPRESENTS_1),
                stringResource(StringKey.PLANET_MARS_REPRESENTS_2),
                stringResource(StringKey.PLANET_MARS_REPRESENTS_3),
                stringResource(StringKey.PLANET_MARS_REPRESENTS_4),
                stringResource(StringKey.PLANET_MARS_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_MARS_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_MARS_PROFESSIONS)
        )
        Planet.MERCURY -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_MERCURY_NATURE),
            natureKey = StringKeyAnalysis.PLANET_MERCURY_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_MERCURY_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_MERCURY_REPRESENTS_1),
                stringResource(StringKey.PLANET_MERCURY_REPRESENTS_2),
                stringResource(StringKey.PLANET_MERCURY_REPRESENTS_3),
                stringResource(StringKey.PLANET_MERCURY_REPRESENTS_4),
                stringResource(StringKey.PLANET_MERCURY_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_MERCURY_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_MERCURY_PROFESSIONS)
        )
        Planet.JUPITER -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_JUPITER_NATURE),
            natureKey = StringKeyAnalysis.PLANET_JUPITER_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_JUPITER_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_JUPITER_REPRESENTS_1),
                stringResource(StringKey.PLANET_JUPITER_REPRESENTS_2),
                stringResource(StringKey.PLANET_JUPITER_REPRESENTS_3),
                stringResource(StringKey.PLANET_JUPITER_REPRESENTS_4),
                stringResource(StringKey.PLANET_JUPITER_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_JUPITER_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_JUPITER_PROFESSIONS)
        )
        Planet.VENUS -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_VENUS_NATURE),
            natureKey = StringKeyAnalysis.PLANET_VENUS_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_VENUS_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_VENUS_REPRESENTS_1),
                stringResource(StringKey.PLANET_VENUS_REPRESENTS_2),
                stringResource(StringKey.PLANET_VENUS_REPRESENTS_3),
                stringResource(StringKey.PLANET_VENUS_REPRESENTS_4),
                stringResource(StringKey.PLANET_VENUS_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_VENUS_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_VENUS_PROFESSIONS)
        )
        Planet.SATURN -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_SATURN_NATURE),
            natureKey = StringKeyAnalysis.PLANET_SATURN_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_SATURN_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_SATURN_REPRESENTS_1),
                stringResource(StringKey.PLANET_SATURN_REPRESENTS_2),
                stringResource(StringKey.PLANET_SATURN_REPRESENTS_3),
                stringResource(StringKey.PLANET_SATURN_REPRESENTS_4),
                stringResource(StringKey.PLANET_SATURN_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_SATURN_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_SATURN_PROFESSIONS)
        )
        Planet.RAHU -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_RAHU_NATURE),
            natureKey = StringKeyAnalysis.PLANET_RAHU_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_RAHU_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_RAHU_REPRESENTS_1),
                stringResource(StringKey.PLANET_RAHU_REPRESENTS_2),
                stringResource(StringKey.PLANET_RAHU_REPRESENTS_3),
                stringResource(StringKey.PLANET_RAHU_REPRESENTS_4),
                stringResource(StringKey.PLANET_RAHU_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_RAHU_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_RAHU_PROFESSIONS)
        )
        Planet.KETU -> PlanetSignifications(
            nature = stringResource(StringKeyAnalysis.PLANET_KETU_NATURE),
            natureKey = StringKeyAnalysis.PLANET_KETU_NATURE,
            element = stringResource(StringKeyAnalysis.PLANET_KETU_ELEMENT),
            represents = listOf(
                stringResource(StringKey.PLANET_KETU_REPRESENTS_1),
                stringResource(StringKey.PLANET_KETU_REPRESENTS_2),
                stringResource(StringKey.PLANET_KETU_REPRESENTS_3),
                stringResource(StringKey.PLANET_KETU_REPRESENTS_4),
                stringResource(StringKey.PLANET_KETU_REPRESENTS_5)
            ),
            bodyParts = stringResource(StringKeyAnalysis.PLANET_KETU_BODY_PARTS),
            professions = stringResource(StringKeyAnalysis.PLANET_KETU_PROFESSIONS)
        )
        else -> PlanetSignifications("", com.jyotish.sakha.core.common.StringKeyAnalysis.UI_NONE, "", emptyList(), "", "")
    }
}

@Composable
private fun getHousePlacementInterpretation(planet: Planet, house: Int): HousePlacementInterpretation {
    val houseNameKeys = listOf(
        null, StringKey.HOUSE_1_NAME, StringKey.HOUSE_2_NAME, StringKey.HOUSE_3_NAME,
        StringKey.HOUSE_4_NAME, StringKey.HOUSE_5_NAME, StringKey.HOUSE_6_NAME,
        StringKey.HOUSE_7_NAME, StringKey.HOUSE_8_NAME, StringKey.HOUSE_9_NAME,
        StringKey.HOUSE_10_NAME, StringKey.HOUSE_11_NAME, StringKey.HOUSE_12_NAME
    )

    val houseSigKeys = listOf(
        null, StringKey.HOUSE_1_SIG, StringKey.HOUSE_2_SIG, StringKey.HOUSE_3_SIG,
        StringKey.HOUSE_4_SIG, StringKey.HOUSE_5_SIG, StringKey.HOUSE_6_SIG,
        StringKey.HOUSE_7_SIG, StringKey.HOUSE_8_SIG, StringKey.HOUSE_9_SIG,
        StringKey.HOUSE_10_SIG, StringKey.HOUSE_11_SIG, StringKey.HOUSE_12_SIG
    )

    val houseName = houseNameKeys.getOrNull(house)?.let { stringResource(it) } ?: "${stringResource(StringKeyAnalysis.HOUSE)} $house"
    val houseSignification = houseSigKeys.getOrNull(house)?.let { stringResource(it) } ?: ""
    val interpretation = "${planet.getLocalizedName(LocalLanguage.current)} ${stringResource(StringKeyAnalysis.DIALOG_HOUSE)} $house"

    return HousePlacementInterpretation(
        houseName = houseName,
        houseSignification = houseSignification,
        interpretation = interpretation
    )
}

@Composable
private fun getDignity(planet: Planet, sign: ZodiacSign): Dignity {
    val exalted = mapOf(
        Planet.SUN to ZodiacSign.ARIES,
        Planet.MOON to ZodiacSign.TAURUS,
        Planet.MARS to ZodiacSign.CAPRICORN,
        Planet.MERCURY to ZodiacSign.VIRGO,
        Planet.JUPITER to ZodiacSign.CANCER,
        Planet.VENUS to ZodiacSign.PISCES,
        Planet.SATURN to ZodiacSign.LIBRA
    )
    if (exalted[planet] == sign) return Dignity(StringKeyMatch.PLANETARY_STATUS_EXALTED, DialogColors.AccentGreen)

    val debilitated = mapOf(
        Planet.SUN to ZodiacSign.LIBRA,
        Planet.MOON to ZodiacSign.SCORPIO,
        Planet.MARS to ZodiacSign.CANCER,
        Planet.MERCURY to ZodiacSign.PISCES,
        Planet.JUPITER to ZodiacSign.CAPRICORN,
        Planet.VENUS to ZodiacSign.VIRGO,
        Planet.SATURN to ZodiacSign.ARIES
    )
    if (debilitated[planet] == sign) return Dignity(StringKeyMatch.PLANETARY_STATUS_DEBILITATED, DialogColors.AccentRose)

    if (sign.ruler == planet) return Dignity(StringKeyMatch.PLANETARY_STATUS_OWN_SIGN, DialogColors.AccentGold)

    return Dignity(StringKeyMatch.RELATION_NEUTRAL, DialogColors.TextSecondary)
}

@Composable
private fun getPlanetPredictions(
    position: PlanetPosition,
    shadbala: PlanetaryShadbala
): List<Prediction> {
    val predictions = mutableListOf<Prediction>()
    val planet = position.planet

    if (shadbala.isStrong) {
        predictions.add(Prediction(
            PredictionType.POSITIVE,
            stringResource(StringKeyAnalysis.PREDICTION_STRONG_PLANET, planet.getLocalizedName(LocalLanguage.current)),
            stringResource(StringKeyAnalysis.PREDICTION_STRONG_DESC)
        ))
    } else {
        predictions.add(Prediction(
            PredictionType.NEGATIVE,
            stringResource(StringKeyAnalysis.PREDICTION_WEAK_PLANET, planet.getLocalizedName(LocalLanguage.current)),
            stringResource(StringKeyAnalysis.PREDICTION_WEAK_DESC)
        ))
    }

    val dignity = getDignity(planet, position.sign)

    when (dignity.statusKey) {
        StringKeyMatch.PLANETARY_STATUS_EXALTED -> predictions.add(Prediction(
            PredictionType.POSITIVE,
            stringResource(StringKeyAnalysis.PREDICTION_EXALTED),
            stringResource(StringKeyAnalysis.PREDICTION_EXALTED_DESC, planet.getLocalizedName(LocalLanguage.current))
        ))
        StringKeyMatch.PLANETARY_STATUS_DEBILITATED -> predictions.add(Prediction(
            PredictionType.NEGATIVE,
            stringResource(StringKeyAnalysis.PREDICTION_DEBILITATED),
            stringResource(StringKeyAnalysis.PREDICTION_DEBILITATED_DESC, planet.getLocalizedName(LocalLanguage.current))
        ))
        StringKeyMatch.PLANETARY_STATUS_OWN_SIGN -> predictions.add(Prediction(
            PredictionType.POSITIVE,
            stringResource(StringKeyAnalysis.PREDICTION_OWN_SIGN),
            stringResource(StringKeyAnalysis.PREDICTION_OWN_SIGN_DESC, planet.getLocalizedName(LocalLanguage.current))
        ))
    }

    if (position.isRetrograde) {
        predictions.add(Prediction(
            PredictionType.NEUTRAL,
            stringResource(StringKeyAnalysis.PREDICTION_RETROGRADE),
            stringResource(StringKeyAnalysis.PREDICTION_RETROGRADE_DESC)
        ))
    }

    return predictions
}

