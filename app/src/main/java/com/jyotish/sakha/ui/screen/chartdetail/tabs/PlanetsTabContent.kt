package com.jyotish.sakha.ui.screen.chartdetail.tabs

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.localizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.PlanetaryShadbala
import com.jyotish.sakha.ephemeris.RetrogradeCombustionCalculator
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.screen.chartdetail.ChartDetailColors
import com.jyotish.sakha.ui.viewmodel.AsyncAnalysisState
import com.jyotish.sakha.ui.viewmodel.ChartAnalysisCacheViewModel
import com.jyotish.sakha.ui.screen.chartdetail.ChartDetailUtils
import com.jyotish.sakha.ui.screen.chartdetail.components.ConditionChip
import com.jyotish.sakha.ui.screen.chartdetail.components.StyledDivider
import java.text.DecimalFormat
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitCard

enum class DignityStatus(val stringKey: com.jyotish.sakha.core.common.StringKeyInterface) {
    EXALTED(StringKey.DIGNITY_EXALTED_STATUS),
    DEBILITATED(StringKey.DIGNITY_DEBILITATED_STATUS),
    OWN_SIGN(StringKey.DIGNITY_OWN_SIGN_STATUS),
    NEUTRAL(StringKey.DIGNITY_NEUTRAL_STATUS);

    val isSignificant: Boolean get() = this != NEUTRAL
}

/**
 * Get localized display name for dignity status
 */
@Composable
fun DignityStatus.localizedDisplayName(): String = stringResource(stringKey)

private object PlanetaryDignityCalculator {

    private val exaltationSigns: Map<Planet, ZodiacSign> = mapOf(
        Planet.SUN to ZodiacSign.ARIES,
        Planet.MOON to ZodiacSign.TAURUS,
        Planet.MARS to ZodiacSign.CAPRICORN,
        Planet.MERCURY to ZodiacSign.VIRGO,
        Planet.JUPITER to ZodiacSign.CANCER,
        Planet.VENUS to ZodiacSign.PISCES,
        Planet.SATURN to ZodiacSign.LIBRA
    )

    private val debilitationSigns: Map<Planet, ZodiacSign> = mapOf(
        Planet.SUN to ZodiacSign.LIBRA,
        Planet.MOON to ZodiacSign.SCORPIO,
        Planet.MARS to ZodiacSign.CANCER,
        Planet.MERCURY to ZodiacSign.PISCES,
        Planet.JUPITER to ZodiacSign.CAPRICORN,
        Planet.VENUS to ZodiacSign.VIRGO,
        Planet.SATURN to ZodiacSign.ARIES
    )

    fun calculate(planet: Planet, sign: ZodiacSign): DignityStatus = when {
        exaltationSigns[planet] == sign -> DignityStatus.EXALTED
        debilitationSigns[planet] == sign -> DignityStatus.DEBILITATED
        sign.ruler == planet -> DignityStatus.OWN_SIGN
        else -> DignityStatus.NEUTRAL
    }

    @Composable
    fun getColor(status: DignityStatus): Color = when (status) {
        DignityStatus.EXALTED -> ChartDetailColors.SuccessColor
        DignityStatus.DEBILITATED -> ChartDetailColors.ErrorColor
        DignityStatus.OWN_SIGN -> ChartDetailColors.AccentGold
        DignityStatus.NEUTRAL -> ChartDetailColors.TextSecondary
    }
}

private object DecimalFormatters {
    val oneDecimal: DecimalFormat by lazy { DecimalFormat("0.0") }
    val twoDecimals: DecimalFormat by lazy { DecimalFormat("0.00") }
}

@Stable
private data class PlanetCardState(
    val position: PlanetPosition,
    val shadbala: PlanetaryShadbala?,
    val conditions: RetrogradeCombustionCalculator.PlanetCondition?,
    val dignityStatus: DignityStatus
) {
    val hasConditions: Boolean
        get() = shadbala != null ||
                dignityStatus.isSignificant ||
                position.isRetrograde ||
                conditions?.combustionStatus != RetrogradeCombustionCalculator.CombustionStatus.NOT_COMBUST ||
                conditions?.isInPlanetaryWar == true
}

@Composable
fun PlanetsTabContent(
    chart: VedicChart,
    onPlanetClick: (PlanetPosition) -> Unit,
    onNakshatraClick: (Nakshatra, Int) -> Unit = { _, _ -> },
    onShadbalaClick: (() -> Unit)? = null,
    cacheViewModel: ChartAnalysisCacheViewModel = hiltViewModel()
) {
    val ayanamsa by cacheViewModel.ayanamsa.collectAsStateWithLifecycle()
    val planetsState by cacheViewModel.planetsState.collectAsStateWithLifecycle()
    val expectedKey = remember(chart, ayanamsa) { cacheViewModel.chartKey(chart) }

    LaunchedEffect(expectedKey) {
        cacheViewModel.loadPlanetsAnalysis(chart)
    }

    val cachedAnalysis = remember(expectedKey) { cacheViewModel.peekPlanetsAnalysis(chart) }
    val matchingSuccess = (planetsState as? AsyncAnalysisState.Success)?.takeIf { it.key == expectedKey }
    val matchingError = (planetsState as? AsyncAnalysisState.Error)?.takeIf { it.key == expectedKey }
    val analysisData = matchingSuccess?.data ?: cachedAnalysis

    if (analysisData == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (matchingError != null) {
                JyotishEmptyState(
                    title = stringResource(StringKeyAnalysis.PLANETS_CONDITIONS),
                    subtitle = matchingError.message ?: stringResource(StringKeyUICommon.NO_DATA),
                    icon = Icons.Outlined.Info
                )
            } else {
                CalculatingState(label = stringResource(StringKeyDosha.SHADBALA_CALCULATING))
            }
        }
        return
    }

    val planetConditions = analysisData.conditions
    val shadbala = analysisData.shadbala

    val planetCardStates by remember(chart, planetConditions, shadbala) {
        derivedStateOf {
            chart.planetPositions.map { position ->
                PlanetCardState(
                    position = position,
                    shadbala = shadbala.planetaryStrengths[position.planet],
                    conditions = planetConditions.getCondition(position.planet),
                    dignityStatus = PlanetaryDignityCalculator.calculate(
                        position.planet,
                        position.sign
                    )
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(com.jyotish.sakha.ui.theme.JyotishTokens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(com.jyotish.sakha.ui.theme.JyotishTokens.SpaceMD)
    ) {
        item(key = "conditions_summary") {
            PlanetaryConditionsSummary(
                conditions = planetConditions,
                onClick = onShadbalaClick
            )
        }

        items(
            items = planetCardStates,
            key = { it.position.planet.name }
        ) { cardState ->
            PlanetDetailCard(
                state = cardState,
                onClick = { onPlanetClick(cardState.position) },
                onNakshatraClick = {
                    onNakshatraClick(
                        cardState.position.nakshatra,
                        cardState.position.nakshatraPada
                    )
                }
            )
        }
    }
}

@Composable
private fun PlanetaryConditionsSummary(
    conditions: RetrogradeCombustionCalculator.PlanetaryConditionAnalysis,
    onClick: (() -> Unit)? = null
) {
    KitCard(
        onClick = onClick ?: {},
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    icon = Icons.Outlined.Info,
                    title = stringResource(StringKeyAnalysis.PLANETS_CONDITIONS),
                    iconTint = ChartDetailColors.AccentPurple
                )
                
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = ChartDetailColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ConditionStatBadge(
                    count = conditions.retrogradePlanets.size,
                    label = stringResource(StringKeyAnalysis.PLANETS_RETROGRADE),
                    color = ChartDetailColors.WarningColor
                )
                ConditionStatBadge(
                    count = conditions.combustPlanets.size,
                    label = stringResource(StringKeyAnalysis.PLANETS_COMBUST),
                    color = ChartDetailColors.ErrorColor
                )
                ConditionStatBadge(
                    count = conditions.planetaryWars.size,
                    label = stringResource(StringKeyAnalysis.PLANETS_AT_WAR),
                    color = ChartDetailColors.AccentPurple
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = JyotishTypeScale.RowTitle,
            color = ChartDetailColors.TextPrimary
        )
    }
}

@Composable
private fun ConditionStatBadge(
    count: Int,
    label: String,
    color: Color
) {
    val planetsCountA11y = stringResource(StringKeyUIExtra.PLANETS_COUNT_A11Y, count, label)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = planetsCountA11y
        }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = color.copy(alpha = 0.15f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = count.toString(),
                style = JyotishTypeScale.SectionTitle,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextMuted
        )
    }
}

@Composable
private fun PlanetDetailCard(
    state: PlanetCardState,
    onClick: () -> Unit,
    onNakshatraClick: () -> Unit
) {
    val position = state.position
    val planetColor = ChartDetailColors.getPlanetColor(position.planet)
    val dignityDisplayName = state.dignityStatus.localizedDisplayName()

    // Hoist all localized strings for accessibility (outside non-Composable lambda)
    val planetName = position.planet.localizedName()
    val signName = position.sign.localizedName()
    val nakshatraName = position.nakshatra.localizedName()
    val houseNum = position.house.localized()
    val padaNum = position.nakshatraPada.localized()
    val planetInSignStr = stringResource(StringKey.PLANET_IN_SIGN_ACCESSIBILITY, planetName, signName)
    val houseStr = stringResource(StringKey.CHART_HOUSE)
    val nakshatraPadaStr = stringResource(StringKey.NAKSHATRA_PADA_ACCESSIBILITY, nakshatraName, padaNum)
    val retrogradeStr = stringResource(StringKey.PLANET_RETROGRADE)

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                role = Role.Button
                contentDescription = buildString {
                    append(planetInSignStr)
                    append(", $houseStr $houseNum")
                    append(", $nakshatraPadaStr")
                    if (position.isRetrograde) append(", $retrogradeStr")
                    if (state.dignityStatus.isSignificant) append(", $dignityDisplayName")
                }
            },
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius),
        color = ChartDetailColors.CardBackground,
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.JyotishTokens.BorderWidth, com.jyotish.sakha.ui.theme.AppTheme.BorderColor)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
        ) {
            PlanetCardHeader(
                position = position,
                planetColor = planetColor,
                onNakshatraClick = onNakshatraClick
            )

            AnimatedVisibility(
                visible = state.hasConditions,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
            ) {
                Column {
                    StyledDivider(verticalPadding = 12.dp)

                    state.shadbala?.let { shadbala ->
                        ShadbalaProgressSection(shadbala = shadbala)
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    ConditionChipsSection(
                        dignityStatus = state.dignityStatus,
                        isRetrograde = position.isRetrograde,
                        conditions = state.conditions
                    )
                }
            }

            TapForDetailsHint()
        }
    }
}

@Composable
private fun PlanetCardHeader(
    position: PlanetPosition,
    planetColor: Color,
    onNakshatraClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f, fill = false), verticalAlignment = Alignment.CenterVertically) {
            KitBadge(
                text = position.planet.localizedAbbr(),
                color = planetColor,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = position.planet.localizedName(),
                    style = JyotishTypeScale.RowTitle,
                    color = ChartDetailColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${position.sign.localizedName()} \u2022 ${stringResource(StringKey.CHART_HOUSE)} ${position.house.localized()}",
                    style = JyotishTypeScale.Meta,
                    color = ChartDetailColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = ChartDetailUtils.formatDegreeInSign(position.longitude),
                style = JyotishTypeScale.DataValue,
                color = ChartDetailColors.AccentTeal
            )
            NakshatraChip(
                nakshatra = position.nakshatra,
                pada = position.nakshatraPada,
                onClick = onNakshatraClick
            )
        }
    }
}

@Composable
private fun NakshatraChip(
    nakshatra: Nakshatra,
    pada: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius),
        color = ChartDetailColors.CardBackgroundElevated,
        border = androidx.compose.foundation.BorderStroke(com.jyotish.sakha.ui.theme.JyotishTokens.ThinBorderWidth, com.jyotish.sakha.ui.theme.AppTheme.BorderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${nakshatra.localizedName()} ${pada.localized()}",
                style = JyotishTypeScale.Meta,
                color = ChartDetailColors.AccentPurple
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(StringKey.ACC_VIEW_DETAILS),
                tint = ChartDetailColors.AccentPurple,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun ShadbalaProgressSection(shadbala: PlanetaryShadbala) {
    val progress = remember(shadbala.percentageOfRequired) {
        (shadbala.percentageOfRequired / 150.0).coerceIn(0.0, 1.0).toFloat()
    }
    val strengthColor = ChartDetailColors.getStrengthColor(shadbala.percentageOfRequired)

    val formattedTotal = remember(shadbala.totalRupas) {
        DecimalFormatters.twoDecimals.format(shadbala.totalRupas)
    }
    val formattedRequired = remember(shadbala.requiredRupas) {
        DecimalFormatters.twoDecimals.format(shadbala.requiredRupas)
    }
    val formattedPercentage = remember(shadbala.percentageOfRequired) {
        DecimalFormatters.oneDecimal.format(shadbala.percentageOfRequired)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                modifier = Modifier.weight(1f, fill = false),
                text = stringResource(StringKeyAnalysis.PLANETS_SHADBALA),
                style = JyotishTypeScale.Meta,
                color = ChartDetailColors.TextSecondary
            )
            Text(
                text = shadbala.strengthRating.localizedName(),
                style = JyotishTypeScale.StatusLabel,
                color = strengthColor
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(com.jyotish.sakha.ui.theme.JyotishTokens.ElementCornerRadius)),
            color = strengthColor,
            trackColor = ChartDetailColors.DividerColor
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = stringResource(
                StringKeyAnalysis.PLANETS_RUPAS,
                formattedTotal,
                formattedRequired,
                formattedPercentage
            ),
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextMuted
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionChipsSection(
    dignityStatus: DignityStatus,
    isRetrograde: Boolean,
    conditions: RetrogradeCombustionCalculator.PlanetCondition?
) {
    val language = LocalLanguage.current
    val showDignity = dignityStatus.isSignificant
    val showRetrograde = isRetrograde
    val showCombust = conditions?.combustionStatus != null &&
            conditions.combustionStatus != RetrogradeCombustionCalculator.CombustionStatus.NOT_COMBUST
    val showWar = conditions?.isInPlanetaryWar == true

    val hasAnyChip = showDignity || showRetrograde || showCombust || showWar

    if (!hasAnyChip) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showDignity) {
            ConditionChip(
                label = dignityStatus.localizedDisplayName(),
                color = PlanetaryDignityCalculator.getColor(dignityStatus)
            )
        }

        if (showRetrograde) {
            ConditionChip(
                label = stringResource(StringKeyAnalysis.PLANETS_RETROGRADE),
                color = ChartDetailColors.WarningColor
            )
        }

        if (showCombust && conditions != null) {
            ConditionChip(
                label = conditions.combustionStatus.getLocalizedName(language),
                color = ChartDetailColors.ErrorColor
            )
        }

        if (showWar) {
            ConditionChip(
                label = stringResource(StringKeyAnalysis.PLANETS_PLANETARY_WAR),
                color = ChartDetailColors.AccentPurple
            )
        }
    }
}

@Composable
private fun TapForDetailsHint() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(StringKey.ACC_VIEW_DETAILS),
            style = JyotishTypeScale.Meta,
            color = ChartDetailColors.TextMuted
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = ChartDetailColors.TextMuted,
            modifier = Modifier.size(14.dp)
        )
    }
}




