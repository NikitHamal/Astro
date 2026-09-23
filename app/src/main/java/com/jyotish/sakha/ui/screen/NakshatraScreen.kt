package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyNakshatra
import com.jyotish.sakha.core.common.StringKeyNative
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.localized
import com.jyotish.sakha.data.localization.localizedAbbr
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBadge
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
import com.jyotish.sakha.ui.components.common.ModernPillTabRow
import com.jyotish.sakha.ui.components.common.NeoVedicEmptyState
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily

/**
 * Nakshatra analysis — hand-redesigned.
 *
 * The previous screen computed nineteen attributes per nakshatra and showed
 * eight of them. `caste`, `direction`, `bodyPart`, `gender`, `dosha`,
 * `strengths`, `weaknesses`, `careerAptitudes` and the pada sign never reached
 * the UI at all, and neither did the twenty-seven Tarabala readings — the
 * compatibility tab reduced the whole calculation to two numbers. Every one of
 * those is on screen now, across five tabs instead of four.
 *
 * Layout defects fixed along the way:
 *  - the planet rows drew `planet.symbol`, an astronomy glyph with no coverage
 *    in any bundled font, so each one rendered as fallback junk. They now use
 *    the localized planet abbreviation.
 *  - three `SpaceEvenly` columns of centred label-over-value ("Ruling Planet",
 *    "Gana", "Element") wrapped their values at random. They are data rows now.
 *  - `NakshatraDetailRow` gave the label `weight(1f, fill = false)` and the
 *    value no weight at all, so a long Nepali value pushed the label off the
 *    row. `KitDataRow` shares the width properly.
 *  - the Rajju card labelled the knot with `NAKSHATRA_BODY_PART_HEAD` whatever
 *    the actual rajju was, printing "Head: Feet".
 *  - "(Pada 2)" and "Avoid pairing with:" were hardcoded English inside a
 *    bilingual screen.
 *  - `luckyColors.take(2)` dropped the third colour; all of them show now.
 *  - each tab was a single `item { }`, so the whole tab composed at once.
 *  - a chart without a Moon threw out of `calculateNakshatraAnalysis` and took
 *    the navigation graph down with it; it now resolves to an error state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NakshatraScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.NAKSHATRA_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val language = currentLanguage()
    var showInfo by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var expandedPlanet by remember { mutableStateOf<Planet?>(null) }

    val analysis = remember(chart, language) {
        runCatching { calculateNakshatraAnalysis(chart, language) }.getOrNull()
    }

    if (showInfo) {
        NakshatraInfoDialog(onDismiss = { showInfo = false })
    }

    val tabs = listOf(
        TabItem(title = stringResource(StringKeyDosha.NAKSHATRA_OVERVIEW)),
        TabItem(title = stringResource(StringKeyDosha.NAKSHATRA_DETAILS)),
        TabItem(title = stringResource(StringKeyUIExtra.NAK_TAB_PLANETS)),
        TabItem(title = stringResource(StringKeyUIExtra.NAK_TAB_TARABALA)),
        TabItem(title = stringResource(StringKeyDosha.NAKSHATRA_REMEDIES))
    )

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.NAKSHATRA_TITLE),
                subtitle = chart.birthData.name,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfo = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(StringKey.MISC_INFO),
                            tint = AppTheme.TextMuted
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(AppTheme.ScreenBackground)
        ) {
            if (analysis == null) {
                NeoVedicEmptyState(
                    title = stringResource(StringKey.ERROR_SOMETHING_WRONG),
                    subtitle = stringResource(StringKeyUIExtra.NAK_MOON_MISSING),
                    icon = Icons.Outlined.Warning
                )
                return@Column
            }

            ModernPillTabRow(
                tabs = tabs,
                selectedIndex = selectedTab,
                onTabSelected = { selectedTab = it },
                modifier = Modifier.padding(top = ScreenSpacing.TightGap)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = screenContentPadding(),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
            ) {
                when (selectedTab) {
                    0 -> nakOverviewTab(analysis.birthNakshatra, language)
                    1 -> nakDetailsTab(analysis.birthNakshatra, language)
                    2 -> nakPlanetsTab(
                        planetary = analysis.planetaryNakshatras,
                        expandedPlanet = expandedPlanet,
                        onToggle = { planet ->
                            expandedPlanet = if (expandedPlanet == planet) null else planet
                        },
                        language = language
                    )
                    3 -> nakTarabalaTab(analysis.compatibility, language)
                    else -> nakRemediesTab(analysis.remedy, analysis.birthNakshatra, language)
                }
            }
        }
    }
}

@Composable
private fun NakshatraInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.CardBackground,
        title = {
            // Clamped to one line before, which cut the Nepali heading short.
            Text(
                text = stringResource(StringKeyDosha.NAKSHATRA_INFO_TITLE),
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S28,
                color = AppTheme.TextPrimary
            )
        },
        text = { KitBody(text = stringResource(StringKeyDosha.NAKSHATRA_INFO_DESC)) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(StringKeyDosha.BTN_GOT_IT),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S14,
                    color = AppTheme.AccentPrimary
                )
            }
        }
    )
}

// ============================================
// Shared pieces
// ============================================

/** How far the body has travelled through its 13°20' nakshatra. */
private fun NakshatraDetails.spanFraction(): Float =
    (degreeInNakshatra / (360.0 / 27.0)).toFloat().coerceIn(0f, 1f)

/** The rashi the occupied pada falls in — model data the old screen ignored. */
private fun NakshatraDetails.padaSign(): ZodiacSign = when (pada) {
    1 -> nakshatra.pada1Sign
    2 -> nakshatra.pada2Sign
    3 -> nakshatra.pada3Sign
    else -> nakshatra.pada4Sign
}

/**
 * Label and value on one line, bar underneath. The value never has to fit
 * inside the bar, so it can be as long as the language needs.
 */
@Composable
private fun NakMeterRow(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S18,
                color = AppTheme.TextMuted,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S20,
                color = color,
                textAlign = TextAlign.End
            )
        }
        Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
        KitMeter(fraction = fraction, color = color)
    }
}

/** Flow-laid chip. Wraps onto the next line instead of being clipped. */
@Composable
private fun NakChip(
    text: String,
    tone: Color,
    emphasised: Boolean = false
) {
    Surface(
        color = if (emphasised) tone.copy(alpha = 0.12f) else AppTheme.ChipBackground,
        border = BorderStroke(
            NeoVedicTokens.HairlineWidth,
            if (emphasised) tone.copy(alpha = 0.45f) else AppTheme.BorderColor
        ),
        shape = RoundedCornerShape(NeoVedicTokens.ChipCornerRadius)
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontWeight = if (emphasised) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            color = if (emphasised) tone else AppTheme.TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/** Expand affordance with a word next to it, not a bare rotating chevron. */
@Composable
private fun NakExpandHint(expanded: Boolean) {
    val key: StringKeyInterface =
        if (expanded) StringKey.BTN_CLOSE else StringKeyDosha.NAKSHATRA_DETAILS
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(key),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S12,
            lineHeight = NeoVedicFontSizes.S16,
            letterSpacing = 0.8.sp,
            color = AppTheme.TextMuted
        )
        Spacer(modifier = Modifier.width(ScreenSpacing.HairGap))
        Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = AppTheme.TextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ============================================
// Data Classes for Nakshatra Analysis
// ============================================

data class NakshatraDetails(
    val nakshatra: Nakshatra,
    val pada: Int,
    val degreeInNakshatra: Double,
    val deity: String,
    val symbol: String,
    val nature: NakshatraNature,
    val gana: NakshatraGana,
    val animal: String,
    val element: NakshatraElement,
    val caste: NakshatraCaste,
    val direction: String,
    val bodyPart: String,
    val gender: NakshatraGender,
    val dosha: NakshatraDosha,
    val qualities: List<String>,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val careerAptitudes: List<String>,
    val mantra: String
)

enum class NakshatraNature(val key: StringKeyDosha) {
    FIXED(StringKeyDosha.NAKSHATRA_NATURE_FIXED),
    MOVEABLE(StringKeyDosha.NAKSHATRA_NATURE_MOVEABLE),
    SHARP(StringKeyDosha.NAKSHATRA_NATURE_SHARP),
    SOFT(StringKeyDosha.NAKSHATRA_NATURE_SOFT),
    MIXED(StringKeyDosha.NAKSHATRA_NATURE_MIXED),
    LIGHT(StringKeyDosha.NAKSHATRA_NATURE_LIGHT),
    FIERCE(StringKeyDosha.NAKSHATRA_NATURE_FIERCE);

    fun getLocalizedName(language: Language): String = StringResources.get(key, language)
}

enum class NakshatraGana(val key: StringKeyDosha) {
    DEVA(StringKeyDosha.NAKSHATRA_GANA_DEVA),
    MANUSHYA(StringKeyDosha.NAKSHATRA_GANA_MANUSHYA),
    RAKSHASA(StringKeyDosha.NAKSHATRA_GANA_RAKSHASA);

    fun getLocalizedName(language: Language): String = StringResources.get(key, language)
}

enum class NakshatraElement(val key: StringKeyDosha) {
    FIRE(StringKeyDosha.NAKSHATRA_ELEMENT_FIRE),
    EARTH(StringKeyDosha.NAKSHATRA_ELEMENT_EARTH),
    AIR(StringKeyDosha.NAKSHATRA_ELEMENT_AIR),
    WATER(StringKeyDosha.NAKSHATRA_ELEMENT_WATER),
    ETHER(StringKeyDosha.NAKSHATRA_ELEMENT_ETHER);

    fun getLocalizedName(language: Language): String = StringResources.get(key, language)
}

enum class NakshatraCaste(val key: StringKeyDosha) {
    BRAHMIN(StringKeyDosha.NAKSHATRA_CASTE_BRAHMIN),
    KSHATRIYA(StringKeyDosha.NAKSHATRA_CASTE_KSHATRIYA),
    VAISHYA(StringKeyDosha.NAKSHATRA_CASTE_VAISHYA),
    SHUDRA(StringKeyDosha.NAKSHATRA_CASTE_SHUDRA);

    fun getLocalizedName(language: Language): String = StringResources.get(key, language)
}

enum class NakshatraGender(val key: StringKeyDosha) {
    MALE(StringKeyDosha.NAKSHATRA_GENDER_MALE),
    FEMALE(StringKeyDosha.NAKSHATRA_GENDER_FEMALE),
    NEUTRAL(StringKeyDosha.NAKSHATRA_GENDER_NEUTRAL);

    fun getLocalizedName(language: Language): String = StringResources.get(key, language)
}

enum class NakshatraDosha(val key: StringKeyDosha) {
    VATA(StringKeyDosha.NAKSHATRA_DOSHA_VATA),
    PITTA(StringKeyDosha.NAKSHATRA_DOSHA_PITTA),
    KAPHA(StringKeyDosha.NAKSHATRA_DOSHA_KAPHA);

    fun getLocalizedName(language: Language): String = StringResources.get(key, language)
}

data class PlanetaryNakshatra(
    val planet: Planet,
    val position: PlanetPosition,
    val details: NakshatraDetails
)

data class TarabalaResult(
    val nakshatraName: String,
    val taraNumber: Int,
    val taraName: String,
    val isFavorable: Boolean,
    val description: String
)

data class NakshatraCompatibility(
    val vedhaPartners: List<Nakshatra>,
    val rajjuType: RajjuType,
    val favorableNakshatras: List<Nakshatra>,
    val unfavorableNakshatras: List<Nakshatra>,
    val tarabalaResults: List<TarabalaResult>
)

enum class RajjuType(val key: StringKeyDosha, val bodyPartKey: StringKeyDosha) {
    PAADA(StringKeyDosha.NAKSHATRA_RAJJU_PAADA, StringKeyDosha.NAKSHATRA_BODY_PART_FEET),
    KATI(StringKeyDosha.NAKSHATRA_RAJJU_KATI, StringKeyDosha.NAKSHATRA_BODY_PART_WAIST),
    NABHI(StringKeyDosha.NAKSHATRA_RAJJU_NABHI, StringKeyDosha.NAKSHATRA_BODY_PART_NAVEL),
    KANTHA(StringKeyDosha.NAKSHATRA_RAJJU_KANTHA, StringKeyDosha.NAKSHATRA_BODY_PART_NECK),
    SHIRO(StringKeyDosha.NAKSHATRA_RAJJU_SHIRO, StringKeyDosha.NAKSHATRA_BODY_PART_HEAD);

    fun getLocalizedName(language: Language): String = StringResources.get(key, language)
    fun getLocalizedBodyPart(language: Language): String = StringResources.get(bodyPartKey, language)
}

data class NakshatraRemedy(
    val title: String,
    val description: String,
    val mantra: String,
    val timing: String,
    val gemstone: String?,
    val deity: String,
    val favorableDays: List<String>,
    val luckyNumbers: List<Int>,
    val luckyColors: List<String>
)

data class NakshatraAnalysis(
    val birthNakshatra: NakshatraDetails,
    val moonNakshatra: NakshatraDetails,
    val planetaryNakshatras: List<PlanetaryNakshatra>,
    val compatibility: NakshatraCompatibility,
    val remedy: NakshatraRemedy
)

// ============================================
// Nakshatra Calculation Engine
// ============================================

private fun calculateNakshatraAnalysis(chart: VedicChart, language: Language): NakshatraAnalysis {
    val moonPosition = chart.planetPositions.find { it.planet == Planet.MOON }
        ?: throw IllegalStateException("Moon position not found in chart")

    val birthNakshatra = calculateNakshatraDetails(moonPosition.nakshatra, moonPosition.nakshatraPada, moonPosition.longitude, language)
    val moonNakshatra = birthNakshatra // Same as birth nakshatra for moon

    val planetaryNakshatras = chart.planetPositions.map { pos ->
        PlanetaryNakshatra(
            planet = pos.planet,
            position = pos,
            details = calculateNakshatraDetails(pos.nakshatra, pos.nakshatraPada, pos.longitude, language)
        )
    }

    val compatibility = calculateNakshatraCompatibility(birthNakshatra.nakshatra, language)
    val remedy = calculateNakshatraRemedy(birthNakshatra, language)

    return NakshatraAnalysis(
        birthNakshatra = birthNakshatra,
        moonNakshatra = moonNakshatra,
        planetaryNakshatras = planetaryNakshatras,
        compatibility = compatibility,
        remedy = remedy
    )
}

private fun calculateNakshatraDetails(nakshatra: Nakshatra, pada: Int, longitude: Double, language: Language): NakshatraDetails {
    val nakshatraSpan = 360.0 / 27.0
    val normalizedLong = ((longitude % 360.0) + 360.0) % 360.0
    val degreeInNakshatra = (normalizedLong % nakshatraSpan)

    return NakshatraDetails(
        nakshatra = nakshatra,
        pada = pada,
        degreeInNakshatra = degreeInNakshatra,
        deity = getNakshatraDeity(nakshatra, language),
        symbol = getNakshatraSymbol(nakshatra, language),
        nature = getNakshatraNature(nakshatra),
        gana = getNakshatraGana(nakshatra),
        animal = getNakshatraAnimal(nakshatra, language),
        element = getNakshatraElement(nakshatra),
        caste = getNakshatraCaste(nakshatra),
        direction = getNakshatraDirection(nakshatra, language),
        bodyPart = getNakshatraBodyPart(nakshatra, language),
        gender = getNakshatraGender(nakshatra),
        dosha = getNakshatraDosha(nakshatra),
        qualities = getNakshatraQualities(nakshatra, language),
        strengths = getNakshatraStrengths(nakshatra, language),
        weaknesses = getNakshatraWeaknesses(nakshatra, language),
        careerAptitudes = getNakshatraCareerAptitudes(nakshatra, language),
        mantra = getNakshatraMantra(nakshatra, language)
    )
}

private fun getNakshatraDeity(nakshatra: Nakshatra, language: Language): String = when (nakshatra) {
    Nakshatra.ASHWINI -> StringResources.get(StringKeyNakshatra.DEITY_ASHWINI, language)
    Nakshatra.BHARANI -> StringResources.get(StringKeyNakshatra.DEITY_BHARANI, language)
    Nakshatra.KRITTIKA -> StringResources.get(StringKeyNakshatra.DEITY_KRITTIKA, language)
    Nakshatra.ROHINI -> StringResources.get(StringKeyNakshatra.DEITY_ROHINI, language)
    Nakshatra.MRIGASHIRA -> StringResources.get(StringKeyNakshatra.DEITY_MRIGASHIRA, language)
    Nakshatra.ARDRA -> StringResources.get(StringKeyNakshatra.DEITY_ARDRA, language)
    Nakshatra.PUNARVASU -> StringResources.get(StringKeyNakshatra.DEITY_PUNARVASU, language)
    Nakshatra.PUSHYA -> StringResources.get(StringKeyNakshatra.DEITY_PUSHYA, language)
    Nakshatra.ASHLESHA -> StringResources.get(StringKeyNakshatra.DEITY_ASHLESHA, language)
    Nakshatra.MAGHA -> StringResources.get(StringKeyNakshatra.DEITY_MAGHA, language)
    Nakshatra.PURVA_PHALGUNI -> StringResources.get(StringKeyNakshatra.DEITY_PURVA_PHALGUNI, language)
    Nakshatra.UTTARA_PHALGUNI -> StringResources.get(StringKeyNakshatra.DEITY_UTTARA_PHALGUNI, language)
    Nakshatra.HASTA -> StringResources.get(StringKeyNakshatra.DEITY_HASTA, language)
    Nakshatra.CHITRA -> StringResources.get(StringKeyNakshatra.DEITY_CHITRA, language)
    Nakshatra.SWATI -> StringResources.get(StringKeyNakshatra.DEITY_SWATI, language)
    Nakshatra.VISHAKHA -> StringResources.get(StringKeyNakshatra.DEITY_VISHAKHA, language)
    Nakshatra.ANURADHA -> StringResources.get(StringKeyNakshatra.DEITY_ANURADHA, language)
    Nakshatra.JYESHTHA -> StringResources.get(StringKeyNakshatra.DEITY_JYESHTHA, language)
    Nakshatra.MULA -> StringResources.get(StringKeyNakshatra.DEITY_MULA, language)
    Nakshatra.PURVA_ASHADHA -> StringResources.get(StringKeyNakshatra.DEITY_PURVA_ASHADHA, language)
    Nakshatra.UTTARA_ASHADHA -> StringResources.get(StringKeyNakshatra.DEITY_UTTARA_ASHADHA, language)
    Nakshatra.SHRAVANA -> StringResources.get(StringKeyNakshatra.DEITY_SHRAVANA, language)
    Nakshatra.DHANISHTHA -> StringResources.get(StringKeyNakshatra.DEITY_DHANISHTHA, language)
    Nakshatra.SHATABHISHA -> StringResources.get(StringKeyNakshatra.DEITY_SHATABHISHA, language)
    Nakshatra.PURVA_BHADRAPADA -> StringResources.get(StringKeyNakshatra.DEITY_PURVA_BHADRAPADA, language)
    Nakshatra.UTTARA_BHADRAPADA -> StringResources.get(StringKeyNakshatra.DEITY_UTTARA_BHADRAPADA, language)
    Nakshatra.REVATI -> StringResources.get(StringKeyNakshatra.DEITY_REVATI, language)
}

private fun getNakshatraSymbol(nakshatra: Nakshatra, language: Language): String = when (nakshatra) {
    Nakshatra.ASHWINI -> StringResources.get(StringKeyNakshatra.SYMBOL_ASHWINI, language)
    Nakshatra.BHARANI -> StringResources.get(StringKeyNakshatra.SYMBOL_BHARANI, language)
    Nakshatra.KRITTIKA -> StringResources.get(StringKeyNakshatra.SYMBOL_KRITTIKA, language)
    Nakshatra.ROHINI -> StringResources.get(StringKeyNakshatra.SYMBOL_ROHINI, language)
    Nakshatra.MRIGASHIRA -> StringResources.get(StringKeyNakshatra.SYMBOL_MRIGASHIRA, language)
    Nakshatra.ARDRA -> StringResources.get(StringKeyNakshatra.SYMBOL_ARDRA, language)
    Nakshatra.PUNARVASU -> StringResources.get(StringKeyNakshatra.SYMBOL_PUNARVASU, language)
    Nakshatra.PUSHYA -> StringResources.get(StringKeyNakshatra.SYMBOL_PUSHYA, language)
    Nakshatra.ASHLESHA -> StringResources.get(StringKeyNakshatra.SYMBOL_ASHLESHA, language)
    Nakshatra.MAGHA -> StringResources.get(StringKeyNakshatra.SYMBOL_MAGHA, language)
    Nakshatra.PURVA_PHALGUNI -> StringResources.get(StringKeyNakshatra.SYMBOL_PURVA_PHALGUNI, language)
    Nakshatra.UTTARA_PHALGUNI -> StringResources.get(StringKeyNakshatra.SYMBOL_UTTARA_PHALGUNI, language)
    Nakshatra.HASTA -> StringResources.get(StringKeyNakshatra.SYMBOL_HASTA, language)
    Nakshatra.CHITRA -> StringResources.get(StringKeyNakshatra.SYMBOL_CHITRA, language)
    Nakshatra.SWATI -> StringResources.get(StringKeyNakshatra.SYMBOL_SWATI, language)
    Nakshatra.VISHAKHA -> StringResources.get(StringKeyNakshatra.SYMBOL_VISHAKHA, language)
    Nakshatra.ANURADHA -> StringResources.get(StringKeyNakshatra.SYMBOL_ANURADHA, language)
    Nakshatra.JYESHTHA -> StringResources.get(StringKeyNakshatra.SYMBOL_JYESHTHA, language)
    Nakshatra.MULA -> StringResources.get(StringKeyNakshatra.SYMBOL_MULA, language)
    Nakshatra.PURVA_ASHADHA -> StringResources.get(StringKeyNakshatra.SYMBOL_PURVA_ASHADHA, language)
    Nakshatra.UTTARA_ASHADHA -> StringResources.get(StringKeyNakshatra.SYMBOL_UTTARA_ASHADHA, language)
    Nakshatra.SHRAVANA -> StringResources.get(StringKeyNakshatra.SYMBOL_SHRAVANA, language)
    Nakshatra.DHANISHTHA -> StringResources.get(StringKeyNakshatra.SYMBOL_DHANISHTHA, language)
    Nakshatra.SHATABHISHA -> StringResources.get(StringKeyNakshatra.SYMBOL_SHATABHISHA, language)
    Nakshatra.PURVA_BHADRAPADA -> StringResources.get(StringKeyNakshatra.SYMBOL_PURVA_BHADRAPADA, language)
    Nakshatra.UTTARA_BHADRAPADA -> StringResources.get(StringKeyNakshatra.SYMBOL_UTTARA_BHADRAPADA, language)
    Nakshatra.REVATI -> StringResources.get(StringKeyNakshatra.SYMBOL_REVATI, language)
}

private fun getNakshatraNature(nakshatra: Nakshatra): NakshatraNature = when (nakshatra) {
    Nakshatra.ROHINI, Nakshatra.UTTARA_PHALGUNI, Nakshatra.UTTARA_ASHADHA, Nakshatra.UTTARA_BHADRAPADA -> NakshatraNature.FIXED
    Nakshatra.PUNARVASU, Nakshatra.SWATI, Nakshatra.SHRAVANA, Nakshatra.DHANISHTHA, Nakshatra.SHATABHISHA -> NakshatraNature.MOVEABLE
    Nakshatra.ARDRA, Nakshatra.ASHLESHA, Nakshatra.JYESHTHA, Nakshatra.MULA -> NakshatraNature.SHARP
    Nakshatra.MRIGASHIRA, Nakshatra.CHITRA, Nakshatra.ANURADHA, Nakshatra.REVATI -> NakshatraNature.SOFT
    Nakshatra.KRITTIKA, Nakshatra.VISHAKHA -> NakshatraNature.MIXED
    Nakshatra.ASHWINI, Nakshatra.PUSHYA, Nakshatra.HASTA -> NakshatraNature.LIGHT
    Nakshatra.BHARANI, Nakshatra.MAGHA, Nakshatra.PURVA_PHALGUNI, Nakshatra.PURVA_ASHADHA, Nakshatra.PURVA_BHADRAPADA -> NakshatraNature.FIERCE
}

private fun getNakshatraGana(nakshatra: Nakshatra): NakshatraGana = when (nakshatra) {
    Nakshatra.ASHWINI, Nakshatra.MRIGASHIRA, Nakshatra.PUNARVASU, Nakshatra.PUSHYA,
    Nakshatra.HASTA, Nakshatra.SWATI, Nakshatra.ANURADHA, Nakshatra.SHRAVANA, Nakshatra.REVATI -> NakshatraGana.DEVA
    Nakshatra.BHARANI, Nakshatra.ROHINI, Nakshatra.ARDRA, Nakshatra.PURVA_PHALGUNI,
    Nakshatra.UTTARA_PHALGUNI, Nakshatra.PURVA_ASHADHA, Nakshatra.UTTARA_ASHADHA,
    Nakshatra.PURVA_BHADRAPADA, Nakshatra.UTTARA_BHADRAPADA -> NakshatraGana.MANUSHYA
    Nakshatra.KRITTIKA, Nakshatra.ASHLESHA, Nakshatra.MAGHA, Nakshatra.CHITRA,
    Nakshatra.VISHAKHA, Nakshatra.JYESHTHA, Nakshatra.MULA, Nakshatra.DHANISHTHA, Nakshatra.SHATABHISHA -> NakshatraGana.RAKSHASA
}

private fun getNakshatraAnimal(nakshatra: Nakshatra, language: Language): String = when (nakshatra) {
    Nakshatra.ASHWINI, Nakshatra.SHATABHISHA -> StringResources.get(StringKeyNakshatra.ANIMAL_HORSE, language)
    Nakshatra.BHARANI, Nakshatra.REVATI -> StringResources.get(StringKeyNakshatra.ANIMAL_ELEPHANT, language)
    Nakshatra.KRITTIKA, Nakshatra.PUSHYA -> StringResources.get(StringKeyNakshatra.ANIMAL_SHEEP, language)
    Nakshatra.ROHINI, Nakshatra.MRIGASHIRA -> StringResources.get(StringKeyNakshatra.ANIMAL_SERPENT, language)
    Nakshatra.ARDRA, Nakshatra.MULA -> StringResources.get(StringKeyNakshatra.ANIMAL_DOG, language)
    Nakshatra.PUNARVASU, Nakshatra.ASHLESHA -> StringResources.get(StringKeyNakshatra.ANIMAL_CAT, language)
    Nakshatra.MAGHA, Nakshatra.PURVA_PHALGUNI -> StringResources.get(StringKeyNakshatra.ANIMAL_RAT, language)
    Nakshatra.UTTARA_PHALGUNI, Nakshatra.UTTARA_BHADRAPADA -> StringResources.get(StringKeyNakshatra.ANIMAL_COW, language)
    Nakshatra.HASTA, Nakshatra.SWATI -> StringResources.get(StringKeyNakshatra.ANIMAL_BUFFALO, language)
    Nakshatra.CHITRA, Nakshatra.VISHAKHA -> StringResources.get(StringKeyNakshatra.ANIMAL_TIGER, language)
    Nakshatra.ANURADHA, Nakshatra.JYESHTHA -> StringResources.get(StringKeyNakshatra.ANIMAL_DEER, language)
    Nakshatra.PURVA_ASHADHA, Nakshatra.SHRAVANA -> StringResources.get(StringKeyNakshatra.ANIMAL_MONKEY, language)
    Nakshatra.UTTARA_ASHADHA, Nakshatra.PURVA_BHADRAPADA -> StringResources.get(StringKeyNakshatra.ANIMAL_MONGOOSE, language)
    Nakshatra.DHANISHTHA -> StringResources.get(StringKeyNakshatra.ANIMAL_LION, language)
}

private fun getNakshatraElement(nakshatra: Nakshatra): NakshatraElement = when (nakshatra) {
    Nakshatra.KRITTIKA, Nakshatra.ASHWINI, Nakshatra.BHARANI -> NakshatraElement.FIRE
    Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.HASTA, Nakshatra.UTTARA_PHALGUNI, Nakshatra.UTTARA_ASHADHA, Nakshatra.UTTARA_BHADRAPADA -> NakshatraElement.EARTH
    Nakshatra.ARDRA, Nakshatra.SWATI, Nakshatra.PUNARVASU, Nakshatra.DHANISHTHA, Nakshatra.SHATABHISHA -> NakshatraElement.AIR
    Nakshatra.PUSHYA, Nakshatra.ASHLESHA, Nakshatra.ANURADHA, Nakshatra.JYESHTHA, Nakshatra.PURVA_ASHADHA, Nakshatra.REVATI -> NakshatraElement.WATER
    else -> NakshatraElement.ETHER
}

private fun getNakshatraCaste(nakshatra: Nakshatra): NakshatraCaste = when (nakshatra) {
    Nakshatra.KRITTIKA, Nakshatra.PUSHYA, Nakshatra.UTTARA_PHALGUNI, Nakshatra.VISHAKHA, Nakshatra.UTTARA_ASHADHA, Nakshatra.SHRAVANA, Nakshatra.UTTARA_BHADRAPADA -> NakshatraCaste.BRAHMIN
    Nakshatra.ASHWINI, Nakshatra.PURVA_PHALGUNI, Nakshatra.MULA, Nakshatra.PURVA_ASHADHA, Nakshatra.DHANISHTHA -> NakshatraCaste.KSHATRIYA
    Nakshatra.BHARANI, Nakshatra.ROHINI, Nakshatra.CHITRA, Nakshatra.SWATI, Nakshatra.PURVA_BHADRAPADA -> NakshatraCaste.VAISHYA
    else -> NakshatraCaste.SHUDRA
}

private fun getNakshatraDirection(nakshatra: Nakshatra, language: Language): String = when (nakshatra.number % 4) {
    1 -> StringResources.get(StringKeyAnalysis.PRASHNA_DIR_EAST, language)
    2 -> StringResources.get(StringKeyAnalysis.PRASHNA_DIR_SOUTH, language)
    3 -> StringResources.get(StringKeyAnalysis.PRASHNA_DIR_WEST, language)
    0 -> StringResources.get(StringKeyAnalysis.PRASHNA_DIR_NORTH, language)
    else -> StringResources.get(StringKeyAnalysis.PRASHNA_DIR_NORTH, language)
}

private fun getNakshatraBodyPart(nakshatra: Nakshatra, language: Language): String = when (nakshatra) {
    Nakshatra.ASHWINI, Nakshatra.BHARANI, Nakshatra.KRITTIKA -> StringResources.get(StringKeyNakshatra.BODY_PART_HEAD, language)
    Nakshatra.ROHINI, Nakshatra.MRIGASHIRA, Nakshatra.ARDRA -> StringResources.get(StringKeyNakshatra.BODY_PART_FACE_EYES, language)
    Nakshatra.PUNARVASU, Nakshatra.PUSHYA, Nakshatra.ASHLESHA -> StringResources.get(StringKeyNakshatra.BODY_PART_NECK_SHOULDERS, language)
    Nakshatra.MAGHA, Nakshatra.PURVA_PHALGUNI, Nakshatra.UTTARA_PHALGUNI -> StringResources.get(StringKeyNakshatra.BODY_PART_HEART_BACK, language)
    Nakshatra.HASTA, Nakshatra.CHITRA, Nakshatra.SWATI -> StringResources.get(StringKeyNakshatra.BODY_PART_HANDS_STOMACH, language)
    Nakshatra.VISHAKHA, Nakshatra.ANURADHA, Nakshatra.JYESHTHA -> StringResources.get(StringKeyNakshatra.BODY_PART_LOWER_ABDOMEN, language)
    Nakshatra.MULA, Nakshatra.PURVA_ASHADHA, Nakshatra.UTTARA_ASHADHA -> StringResources.get(StringKeyNakshatra.BODY_PART_THIGHS, language)
    Nakshatra.SHRAVANA, Nakshatra.DHANISHTHA, Nakshatra.SHATABHISHA -> StringResources.get(StringKeyNakshatra.BODY_PART_KNEES_LEGS, language)
    Nakshatra.PURVA_BHADRAPADA, Nakshatra.UTTARA_BHADRAPADA, Nakshatra.REVATI -> StringResources.get(StringKeyNakshatra.BODY_PART_FEET_ANKLES, language)
}

private fun getNakshatraGender(nakshatra: Nakshatra): NakshatraGender = when (nakshatra.number % 2) {
    1 -> NakshatraGender.MALE
    else -> NakshatraGender.FEMALE
}

private fun getNakshatraDosha(nakshatra: Nakshatra): NakshatraDosha = when (nakshatra) {
    Nakshatra.ASHWINI, Nakshatra.BHARANI, Nakshatra.MRIGASHIRA, Nakshatra.ARDRA,
    Nakshatra.PUNARVASU, Nakshatra.SWATI, Nakshatra.SHRAVANA, Nakshatra.DHANISHTHA, Nakshatra.SHATABHISHA -> NakshatraDosha.VATA
    Nakshatra.KRITTIKA, Nakshatra.ROHINI, Nakshatra.MAGHA, Nakshatra.PURVA_PHALGUNI,
    Nakshatra.CHITRA, Nakshatra.MULA, Nakshatra.PURVA_ASHADHA, Nakshatra.PURVA_BHADRAPADA -> NakshatraDosha.PITTA
    else -> NakshatraDosha.KAPHA
}

private fun getNakshatraQualities(nakshatra: Nakshatra, language: Language): List<String> = when (nakshatra) {
    Nakshatra.ASHWINI -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_QUICK_THINKING, language), StringResources.get(StringKeyNakshatra.TRAIT_HEALING_ABILITIES, language), StringResources.get(StringKeyNakshatra.TRAIT_PIONEERING_SPIRIT, language), StringResources.get(StringKeyNakshatra.TRAIT_YOUTHFUL_ENERGY, language))
    Nakshatra.BHARANI -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_TRANSFORMATIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_CREATIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_STRONG_WILLPOWER, language), StringResources.get(StringKeyNakshatra.TRAIT_BEARING_RESPONSIBILITY, language))
    Nakshatra.KRITTIKA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_FIERY_DETERMINATION, language), StringResources.get(StringKeyNakshatra.TRAIT_SHARP_INTELLECT, language), StringResources.get(StringKeyNakshatra.TRAIT_PURIFYING_NATURE, language), StringResources.get(StringKeyNakshatra.TRAIT_LEADERSHIP, language))
    Nakshatra.ROHINI -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_CREATIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_ARTISTIC, language), StringResources.get(StringKeyNakshatra.TRAIT_MAGNETIC_PERSONALITY, language), StringResources.get(StringKeyNakshatra.TRAIT_MATERIAL_ABUNDANCE, language))
    Nakshatra.MRIGASHIRA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_CURIOUS_MIND, language), StringResources.get(StringKeyNakshatra.TRAIT_SEARCHING_NATURE, language), StringResources.get(StringKeyNakshatra.TRAIT_GENTLE_DEMEANOR, language), StringResources.get(StringKeyNakshatra.TRAIT_ADAPTABLE, language))
    Nakshatra.ARDRA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_TRANSFORMATIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_INTENSE_EMOTIONS, language), StringResources.get(StringKeyNakshatra.TRAIT_DESTRUCTIVE_CREATIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_RESEARCH_ORIENTED, language))
    Nakshatra.PUNARVASU -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_RENEWAL, language), StringResources.get(StringKeyNakshatra.TRAIT_PROSPERITY, language), StringResources.get(StringKeyNakshatra.TRAIT_SPIRITUAL_WISDOM, language), StringResources.get(StringKeyNakshatra.TRAIT_RETURN_TO_ROOTS, language))
    Nakshatra.PUSHYA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_NOURISHING, language), StringResources.get(StringKeyNakshatra.TRAIT_PROTECTIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_SPIRITUAL_GROWTH, language), StringResources.get(StringKeyNakshatra.TRAIT_TEACHING_ABILITY, language))
    Nakshatra.ASHLESHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_MYSTICAL_WISDOM, language), StringResources.get(StringKeyNakshatra.TRAIT_PSYCHIC_ABILITIES, language), StringResources.get(StringKeyNakshatra.TRAIT_SECRETIVE_NATURE, language), StringResources.get(StringKeyNakshatra.TRAIT_HYPNOTIC_CHARM, language))
    Nakshatra.MAGHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_ROYAL_BEARING, language), StringResources.get(StringKeyNakshatra.TRAIT_ANCESTRAL_PRIDE, language), StringResources.get(StringKeyNakshatra.TRAIT_LEADERSHIP, language), StringResources.get(StringKeyNakshatra.TRAIT_TRADITIONALIST, language))
    Nakshatra.PURVA_PHALGUNI -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_CREATIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_PLEASURE_SEEKING, language), StringResources.get(StringKeyNakshatra.TRAIT_AFFECTIONATE, language), StringResources.get(StringKeyNakshatra.TRAIT_ARTISTIC_TALENT, language))
    Nakshatra.UTTARA_PHALGUNI -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_SERVICE_ORIENTED, language), StringResources.get(StringKeyNakshatra.TRAIT_HELPFUL_NATURE, language), StringResources.get(StringKeyNakshatra.TRAIT_GOOD_ORGANIZER, language), StringResources.get(StringKeyNakshatra.TRAIT_CONTRACT_KEEPER, language))
    Nakshatra.HASTA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_SKILLED_HANDS, language), StringResources.get(StringKeyNakshatra.TRAIT_CLEVER, language), StringResources.get(StringKeyNakshatra.TRAIT_RESOURCEFUL, language), StringResources.get(StringKeyNakshatra.TRAIT_HEALING_TOUCH, language))
    Nakshatra.CHITRA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_BRILLIANT, language), StringResources.get(StringKeyNakshatra.TRAIT_CREATIVE_GENIUS, language), StringResources.get(StringKeyNakshatra.TRAIT_MAGNETIC, language), StringResources.get(StringKeyNakshatra.TRAIT_ARTISTIC_MASTERY, language))
    Nakshatra.SWATI -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_INDEPENDENT, language), StringResources.get(StringKeyNakshatra.TRAIT_ADAPTABLE, language), StringResources.get(StringKeyNakshatra.TRAIT_BUSINESS_ACUMEN, language), StringResources.get(StringKeyNakshatra.TRAIT_DIPLOMATIC, language))
    Nakshatra.VISHAKHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_GOAL_ORIENTED, language), StringResources.get(StringKeyNakshatra.TRAIT_DETERMINED, language), StringResources.get(StringKeyNakshatra.TRAIT_AMBITIOUS, language), StringResources.get(StringKeyNakshatra.TRAIT_SINGLE_MINDED_FOCUS, language))
    Nakshatra.ANURADHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_DEVOTED, language), StringResources.get(StringKeyNakshatra.TRAIT_FRIENDLY, language), StringResources.get(StringKeyNakshatra.TRAIT_ORGANIZATIONAL_ABILITY, language), StringResources.get(StringKeyNakshatra.TRAIT_TRAVEL_LOVING, language))
    Nakshatra.JYESHTHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_PROTECTIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_ELDER_BROTHER_ENERGY, language), StringResources.get(StringKeyNakshatra.TRAIT_LEADERSHIP, language), StringResources.get(StringKeyNakshatra.TRAIT_RESPONSIBILITY, language))
    Nakshatra.MULA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_INVESTIGATIVE, language), StringResources.get(StringKeyNakshatra.TRAIT_ROOT_SEEKING, language), StringResources.get(StringKeyNakshatra.TRAIT_SPIRITUAL_DEPTH, language), StringResources.get(StringKeyNakshatra.TRAIT_TRANSFORMATION, language))
    Nakshatra.PURVA_ASHADHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_INVINCIBLE_SPIRIT, language), StringResources.get(StringKeyNakshatra.TRAIT_PHILOSOPHICAL, language), StringResources.get(StringKeyNakshatra.TRAIT_OPTIMISTIC, language), StringResources.get(StringKeyNakshatra.TRAIT_PURIFYING, language))
    Nakshatra.UTTARA_ASHADHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_FINAL_VICTORY, language), StringResources.get(StringKeyNakshatra.TRAIT_LEADERSHIP, language), StringResources.get(StringKeyNakshatra.TRAIT_INTEGRITY, language), StringResources.get(StringKeyNakshatra.TRAIT_UNIVERSAL_VALUES, language))
    Nakshatra.SHRAVANA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_GOOD_LISTENER, language), StringResources.get(StringKeyNakshatra.TRAIT_LEARNING_ABILITY, language), StringResources.get(StringKeyNakshatra.TRAIT_CONNECTION_TO_TRUTH, language), StringResources.get(StringKeyNakshatra.TRAIT_PRESERVATION, language))
    Nakshatra.DHANISHTHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_MUSICAL_TALENT, language), StringResources.get(StringKeyNakshatra.TRAIT_WEALTH_GIVING, language), StringResources.get(StringKeyNakshatra.TRAIT_MARCHING_FORWARD, language), StringResources.get(StringKeyNakshatra.TRAIT_GROUP_ACTIVITIES, language))
    Nakshatra.SHATABHISHA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_HEALING_POWERS, language), StringResources.get(StringKeyNakshatra.TRAIT_SECRETIVE_WISDOM, language), StringResources.get(StringKeyNakshatra.TRAIT_RESEARCH_ORIENTED, language), StringResources.get(StringKeyNakshatra.TRAIT_SELF_SUFFICIENT, language))
    Nakshatra.PURVA_BHADRAPADA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_FIERY_PASSION, language), StringResources.get(StringKeyNakshatra.TRAIT_SPIRITUAL_WARRIOR, language), StringResources.get(StringKeyNakshatra.TRAIT_TRANSFORMATION, language), StringResources.get(StringKeyNakshatra.TRAIT_ASCETICISM, language))
    Nakshatra.UTTARA_BHADRAPADA -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_DEEP_MEDITATION, language), StringResources.get(StringKeyNakshatra.TRAIT_KUNDALINI_ENERGY, language), StringResources.get(StringKeyNakshatra.TRAIT_WISDOM, language), StringResources.get(StringKeyNakshatra.TRAIT_CONTROL_OVER_DESIRES, language))
    Nakshatra.REVATI -> listOf(StringResources.get(StringKeyNakshatra.TRAIT_NOURISHING, language), StringResources.get(StringKeyNakshatra.TRAIT_PROTECTIVE_OF_OTHERS, language), StringResources.get(StringKeyNakshatra.TRAIT_JOURNEY_COMPLETION, language), StringResources.get(StringKeyNakshatra.TRAIT_WEALTH_GIVING, language))
}

private fun getNakshatraStrengths(nakshatra: Nakshatra, language: Language): List<String> = when (nakshatra) {
    Nakshatra.ASHWINI -> listOf(StringResources.get(StringKeyNakshatra.STRENGTH_QUICK_HEALER, language), StringResources.get(StringKeyNakshatra.STRENGTH_INITIATIVE, language), StringResources.get(StringKeyNakshatra.STRENGTH_COURAGE, language), StringResources.get(StringKeyNakshatra.STRENGTH_REJUVENATION, language))
    Nakshatra.BHARANI -> listOf(StringResources.get(StringKeyNakshatra.STRENGTH_STRONG_WILL, language), StringResources.get(StringKeyNakshatra.TRAIT_CREATIVE, language), StringResources.get(StringKeyNakshatra.STRENGTH_SELF_DISCIPLINE, language), StringResources.get(StringKeyNakshatra.STRENGTH_ENDURANCE, language))
    Nakshatra.KRITTIKA -> listOf(StringResources.get(StringKeyNakshatra.STRENGTH_SHARP_MIND, language), StringResources.get(StringKeyNakshatra.STRENGTH_PURIFYING_INFLUENCE, language), StringResources.get(StringKeyNakshatra.STRENGTH_COURAGE, language), StringResources.get(StringKeyNakshatra.STRENGTH_FAME_POTENTIAL, language))
    else -> listOf(StringResources.get(StringKeyNakshatra.STRENGTH_DETERMINATION, language), StringResources.get(StringKeyNakshatra.STRENGTH_INTUITION, language), StringResources.get(StringKeyNakshatra.TRAIT_ADAPTABLE, language), StringResources.get(StringKeyNakshatra.STRENGTH_INNER_STRENGTH, language))
}

private fun getNakshatraWeaknesses(nakshatra: Nakshatra, language: Language): List<String> = when (nakshatra) {
    Nakshatra.ASHWINI -> listOf(StringResources.get(StringKeyNakshatra.WEAKNESS_IMPATIENCE, language), StringResources.get(StringKeyNakshatra.WEAKNESS_RECKLESSNESS, language), StringResources.get(StringKeyNakshatra.WEAKNESS_OVERCONFIDENCE, language), StringResources.get(StringKeyNakshatra.WEAKNESS_RESTLESSNESS, language))
    Nakshatra.BHARANI -> listOf(StringResources.get(StringKeyNakshatra.WEAKNESS_STUBBORNNESS, language), StringResources.get(StringKeyNakshatra.WEAKNESS_POSSESSIVENESS, language), StringResources.get(StringKeyNakshatra.WEAKNESS_JEALOUSY, language), StringResources.get(StringKeyNakshatra.WEAKNESS_EXTREMISM, language))
    Nakshatra.KRITTIKA -> listOf(StringResources.get(StringKeyNakshatra.WEAKNESS_HARSH_SPEECH, language), StringResources.get(StringKeyNakshatra.WEAKNESS_ANGER_ISSUES, language), StringResources.get(StringKeyNakshatra.WEAKNESS_CRITICAL_NATURE, language), StringResources.get(StringKeyNakshatra.WEAKNESS_DOMINATING, language))
    else -> listOf(StringResources.get(StringKeyNakshatra.WEAKNESS_OVERTHINKING, language), StringResources.get(StringKeyNakshatra.WEAKNESS_ANXIETY, language), StringResources.get(StringKeyNakshatra.WEAKNESS_SENSITIVITY, language), StringResources.get(StringKeyNakshatra.WEAKNESS_PERFECTIONISM, language))
}

private fun getNakshatraCareerAptitudes(nakshatra: Nakshatra, language: Language): List<String> = when (nakshatra) {
    Nakshatra.ASHWINI -> listOf(StringResources.get(StringKeyNakshatra.CAREER_MEDICINE, language), StringResources.get(StringKeyNakshatra.CAREER_SPORTS, language), StringResources.get(StringKeyNakshatra.CAREER_EMERGENCY_SERVICES, language), StringResources.get(StringKeyNakshatra.CAREER_TRANSPORT, language))
    Nakshatra.BHARANI -> listOf(StringResources.get(StringKeyNakshatra.CAREER_ARTS, language), StringResources.get(StringKeyNakshatra.CAREER_ENTERTAINMENT, language), StringResources.get(StringKeyNakshatra.CAREER_LEGAL_PROFESSION, language), StringResources.get(StringKeyNakshatra.CAREER_PUBLISHING, language))
    Nakshatra.KRITTIKA -> listOf(StringResources.get(StringKeyNakshatra.CAREER_MILITARY, language), StringResources.get(StringKeyNakshatra.CAREER_COOKING, language), StringResources.get(StringKeyNakshatra.CAREER_ENGINEERING, language), StringResources.get(StringKeyNakshatra.CAREER_SURGERY, language))
    Nakshatra.ROHINI -> listOf(StringResources.get(StringKeyNakshatra.CAREER_AGRICULTURE, language), StringResources.get(StringKeyNakshatra.CAREER_FASHION, language), StringResources.get(StringKeyNakshatra.CAREER_BEAUTY_INDUSTRY, language), StringResources.get(StringKeyNakshatra.CAREER_REAL_ESTATE, language))
    Nakshatra.PUSHYA -> listOf(StringResources.get(StringKeyNakshatra.CAREER_TEACHING, language), StringResources.get(StringKeyNakshatra.CAREER_COUNSELING, language), StringResources.get(StringKeyNakshatra.CAREER_CLERGY, language), StringResources.get(StringKeyNakshatra.CAREER_FOOD_INDUSTRY, language))
    else -> listOf(StringResources.get(StringKeyNakshatra.CAREER_MANAGEMENT, language), StringResources.get(StringKeyNakshatra.CAREER_CONSULTING, language), StringResources.get(StringKeyNakshatra.CAREER_TECHNOLOGY, language), StringResources.get(StringKeyNakshatra.CAREER_RESEARCH, language))
}

private fun getNakshatraMantra(nakshatra: Nakshatra, language: Language): String = when (nakshatra) {
    Nakshatra.ASHWINI -> StringResources.get(StringKeyNakshatra.MANTRA_ASHWINI, language)
    Nakshatra.BHARANI -> StringResources.get(StringKeyNakshatra.MANTRA_BHARANI, language)
    Nakshatra.KRITTIKA -> StringResources.get(StringKeyNakshatra.MANTRA_KRITTIKA, language)
    Nakshatra.ROHINI -> StringResources.get(StringKeyNakshatra.MANTRA_ROHINI, language)
    Nakshatra.MRIGASHIRA -> StringResources.get(StringKeyNakshatra.MANTRA_MRIGASHIRA, language)
    Nakshatra.ARDRA -> StringResources.get(StringKeyNakshatra.MANTRA_ARDRA, language)
    Nakshatra.PUNARVASU -> StringResources.get(StringKeyNakshatra.MANTRA_PUNARVASU, language)
    Nakshatra.PUSHYA -> StringResources.get(StringKeyNakshatra.MANTRA_PUSHYA, language)
    Nakshatra.ASHLESHA -> StringResources.get(StringKeyNakshatra.MANTRA_ASHLESHA, language)
    Nakshatra.MAGHA -> StringResources.get(StringKeyNakshatra.MANTRA_MAGHA, language)
    Nakshatra.PURVA_PHALGUNI -> StringResources.get(StringKeyNakshatra.MANTRA_PURVA_PHALGUNI, language)
    Nakshatra.UTTARA_PHALGUNI -> StringResources.get(StringKeyNakshatra.MANTRA_UTTARA_PHALGUNI, language)
    Nakshatra.HASTA -> StringResources.get(StringKeyNakshatra.MANTRA_HASTA, language)
    Nakshatra.CHITRA -> StringResources.get(StringKeyNakshatra.MANTRA_CHITRA, language)
    Nakshatra.SWATI -> StringResources.get(StringKeyNakshatra.MANTRA_SWATI, language)
    Nakshatra.VISHAKHA -> StringResources.get(StringKeyNakshatra.MANTRA_VISHAKHA, language)
    Nakshatra.ANURADHA -> StringResources.get(StringKeyNakshatra.MANTRA_ANURADHA, language)
    Nakshatra.JYESHTHA -> StringResources.get(StringKeyNakshatra.MANTRA_JYESHTHA, language)
    Nakshatra.MULA -> StringResources.get(StringKeyNakshatra.MANTRA_MULA, language)
    Nakshatra.PURVA_ASHADHA -> StringResources.get(StringKeyNakshatra.MANTRA_PURVA_ASHADHA, language)
    Nakshatra.UTTARA_ASHADHA -> StringResources.get(StringKeyNakshatra.MANTRA_UTTARA_ASHADHA, language)
    Nakshatra.SHRAVANA -> StringResources.get(StringKeyNakshatra.MANTRA_SHRAVANA, language)
    Nakshatra.DHANISHTHA -> StringResources.get(StringKeyNakshatra.MANTRA_DHANISHTHA, language)
    Nakshatra.SHATABHISHA -> StringResources.get(StringKeyNakshatra.MANTRA_SHATABHISHA, language)
    Nakshatra.PURVA_BHADRAPADA -> StringResources.get(StringKeyNakshatra.MANTRA_PURVA_BHADRAPADA, language)
    Nakshatra.UTTARA_BHADRAPADA -> StringResources.get(StringKeyNakshatra.MANTRA_UTTARA_BHADRAPADA, language)
    Nakshatra.REVATI -> StringResources.get(StringKeyNakshatra.MANTRA_REVATI, language)
}

private fun calculateNakshatraCompatibility(nakshatra: Nakshatra, language: Language): NakshatraCompatibility {
    // Vedha pairs - nakshatras that create obstruction when used together
    val vedhaPairs = getVedhaPairs(nakshatra)

    // Rajju classification
    val rajjuType = getRajjuType(nakshatra)

    // Calculate Tarabala for all 27 nakshatras. Pairing each result with the
    // nakshatra it came from removes the old string round-trip, which matched
    // an English `displayName` back to an enum and fell back to ASHWINI on any
    // miss -- which is exactly what happened once the names were localized.
    val scored = Nakshatra.entries.map { targetNakshatra ->
        targetNakshatra to calculateTarabala(nakshatra, targetNakshatra, language)
    }
    val tarabalaResults = scored.map { it.second }
    val favorable = scored.filter { it.second.isFavorable }.map { it.first }
    val unfavorable = scored.filterNot { it.second.isFavorable }.map { it.first }

    return NakshatraCompatibility(
        vedhaPartners = vedhaPairs,
        rajjuType = rajjuType,
        favorableNakshatras = favorable,
        unfavorableNakshatras = unfavorable,
        tarabalaResults = tarabalaResults
    )
}

private fun getVedhaPairs(nakshatra: Nakshatra): List<Nakshatra> = when (nakshatra) {
    Nakshatra.ASHWINI -> listOf(Nakshatra.JYESHTHA)
    Nakshatra.BHARANI -> listOf(Nakshatra.ANURADHA)
    Nakshatra.KRITTIKA -> listOf(Nakshatra.VISHAKHA)
    Nakshatra.ROHINI -> listOf(Nakshatra.SWATI)
    Nakshatra.ARDRA -> listOf(Nakshatra.SHRAVANA)
    Nakshatra.PUNARVASU -> listOf(Nakshatra.UTTARA_ASHADHA)
    Nakshatra.PUSHYA -> listOf(Nakshatra.PURVA_ASHADHA)
    Nakshatra.ASHLESHA -> listOf(Nakshatra.MULA)
    Nakshatra.MAGHA -> listOf(Nakshatra.REVATI)
    Nakshatra.PURVA_PHALGUNI -> listOf(Nakshatra.UTTARA_BHADRAPADA)
    Nakshatra.UTTARA_PHALGUNI -> listOf(Nakshatra.PURVA_BHADRAPADA)
    Nakshatra.HASTA -> listOf(Nakshatra.SHATABHISHA)
    Nakshatra.CHITRA -> listOf(Nakshatra.DHANISHTHA)
    Nakshatra.SWATI -> listOf(Nakshatra.ROHINI)
    Nakshatra.VISHAKHA -> listOf(Nakshatra.KRITTIKA)
    Nakshatra.ANURADHA -> listOf(Nakshatra.BHARANI)
    Nakshatra.JYESHTHA -> listOf(Nakshatra.ASHWINI)
    Nakshatra.MULA -> listOf(Nakshatra.ASHLESHA)
    Nakshatra.PURVA_ASHADHA -> listOf(Nakshatra.PUSHYA)
    Nakshatra.UTTARA_ASHADHA -> listOf(Nakshatra.PUNARVASU)
    Nakshatra.SHRAVANA -> listOf(Nakshatra.ARDRA)
    Nakshatra.DHANISHTHA -> listOf(Nakshatra.CHITRA)
    Nakshatra.SHATABHISHA -> listOf(Nakshatra.HASTA)
    Nakshatra.PURVA_BHADRAPADA -> listOf(Nakshatra.UTTARA_PHALGUNI)
    Nakshatra.UTTARA_BHADRAPADA -> listOf(Nakshatra.PURVA_PHALGUNI)
    Nakshatra.REVATI -> listOf(Nakshatra.MAGHA)
    Nakshatra.MRIGASHIRA -> emptyList()
}

private fun getRajjuType(nakshatra: Nakshatra): RajjuType = when (nakshatra) {
    Nakshatra.ASHWINI, Nakshatra.ASHLESHA, Nakshatra.MAGHA, Nakshatra.JYESHTHA, Nakshatra.MULA, Nakshatra.REVATI -> RajjuType.PAADA
    Nakshatra.BHARANI, Nakshatra.PUSHYA, Nakshatra.PURVA_PHALGUNI, Nakshatra.ANURADHA, Nakshatra.PURVA_ASHADHA, Nakshatra.UTTARA_BHADRAPADA -> RajjuType.KATI
    Nakshatra.KRITTIKA, Nakshatra.PUNARVASU, Nakshatra.UTTARA_PHALGUNI, Nakshatra.VISHAKHA, Nakshatra.UTTARA_ASHADHA, Nakshatra.PURVA_BHADRAPADA -> RajjuType.NABHI
    Nakshatra.ROHINI, Nakshatra.ARDRA, Nakshatra.HASTA, Nakshatra.SWATI, Nakshatra.SHRAVANA, Nakshatra.SHATABHISHA -> RajjuType.KANTHA
    Nakshatra.MRIGASHIRA, Nakshatra.CHITRA, Nakshatra.DHANISHTHA -> RajjuType.SHIRO
}

private fun calculateTarabala(birthNakshatra: Nakshatra, targetNakshatra: Nakshatra, language: Language): TarabalaResult {
    val birthNum = birthNakshatra.number
    val targetNum = targetNakshatra.number

    // Calculate tara number (1-9 cycle)
    var diff = targetNum - birthNum
    if (diff < 0) diff += 27
    val taraNumber = (diff % 9) + 1

    val (taraName, isFavorable, description) = when (taraNumber) {
        1 -> Triple(StringResources.get(StringKeyDosha.TARABALA_JANMA, language), false, StringResources.get(StringKeyDosha.TARABALA_DESC_JANMA, language))
        2 -> Triple(StringResources.get(StringKeyDosha.TARABALA_SAMPAT, language), true, StringResources.get(StringKeyDosha.TARABALA_DESC_SAMPAT, language))
        3 -> Triple(StringResources.get(StringKeyDosha.TARABALA_VIPAT, language), false, StringResources.get(StringKeyDosha.TARABALA_DESC_VIPAT, language))
        4 -> Triple(StringResources.get(StringKeyDosha.TARABALA_KSHEMA, language), true, StringResources.get(StringKeyDosha.TARABALA_DESC_KSHEMA, language))
        5 -> Triple(StringResources.get(StringKeyDosha.TARABALA_PRATYARI, language), false, StringResources.get(StringKeyDosha.TARABALA_DESC_PRATYARI, language))
        6 -> Triple(StringResources.get(StringKeyDosha.TARABALA_SADHAKA, language), true, StringResources.get(StringKeyDosha.TARABALA_DESC_SADHAKA, language))
        7 -> Triple(StringResources.get(StringKeyDosha.TARABALA_VADHA, language), false, StringResources.get(StringKeyDosha.TARABALA_DESC_VADHA, language))
        8 -> Triple(StringResources.get(StringKeyDosha.TARABALA_MITRA, language), true, StringResources.get(StringKeyDosha.TARABALA_DESC_MITRA, language))
        9 -> Triple(StringResources.get(StringKeyDosha.TARABALA_PARAMA_MITRA, language), true, StringResources.get(StringKeyDosha.TARABALA_DESC_PARAMA_MITRA, language))
        else -> Triple("Unknown", false, "")
    }

    return TarabalaResult(
        nakshatraName = targetNakshatra.getLocalizedName(language),
        taraNumber = taraNumber,
        taraName = taraName,
        isFavorable = isFavorable,
        description = description
    )
}

private fun calculateNakshatraRemedy(details: NakshatraDetails, language: Language): NakshatraRemedy {
    val nakshatra = details.nakshatra

    val gemstone = when (nakshatra.ruler) {
        Planet.SUN -> StringResources.get(StringKeyDosha.GEM_RUBY, language)
        Planet.MOON -> StringResources.get(StringKeyDosha.GEM_PEARL, language)
        Planet.MARS -> StringResources.get(StringKeyDosha.GEM_RED_CORAL, language)
        Planet.MERCURY -> StringResources.get(StringKeyDosha.GEM_EMERALD, language)
        Planet.JUPITER -> StringResources.get(StringKeyDosha.GEM_YELLOW_SAPPHIRE, language)
        Planet.VENUS -> StringResources.get(StringKeyDosha.GEM_DIAMOND, language)
        Planet.SATURN -> StringResources.get(StringKeyDosha.GEM_BLUE_SAPPHIRE, language)
        Planet.RAHU -> StringResources.get(StringKeyDosha.GEM_HESSONITE, language)
        Planet.KETU -> StringResources.get(StringKeyDosha.GEM_CATS_EYE, language)
        else -> null
    }

    val favorableDays = when (nakshatra.ruler) {
        Planet.SUN -> listOf(StringResources.get(StringKeyDosha.DAY_SUNDAY, language))
        Planet.MOON -> listOf(StringResources.get(StringKeyDosha.DAY_MONDAY, language))
        Planet.MARS -> listOf(StringResources.get(StringKeyDosha.DAY_TUESDAY, language))
        Planet.MERCURY -> listOf(StringResources.get(StringKeyDosha.DAY_WEDNESDAY, language))
        Planet.JUPITER -> listOf(StringResources.get(StringKeyDosha.DAY_THURSDAY, language))
        Planet.VENUS -> listOf(StringResources.get(StringKeyDosha.DAY_FRIDAY, language))
        Planet.SATURN -> listOf(StringResources.get(StringKeyDosha.DAY_SATURDAY, language))
        Planet.RAHU -> listOf(StringResources.get(StringKeyDosha.DAY_SATURDAY, language))
        Planet.KETU -> listOf(StringResources.get(StringKeyDosha.DAY_TUESDAY, language))
        else -> listOf(StringResources.get(StringKeyDosha.DAY_ANY, language))
    }

    // Format title and description with localized values
    val title = String.format(StringResources.get(StringKeyDosha.NAKSHATRA_REMEDY_TITLE, language), nakshatra.getLocalizedName(language))
    val description = StringResources.get(StringKeyDosha.NAKSHATRA_REMEDY_DESC, language)
    val timing = String.format(
        StringResources.get(StringKeyDosha.NAKSHATRA_REMEDY_TIMING, language),
        nakshatra.ruler.getLocalizedName(language),
        favorableDays.first()
    )

    return NakshatraRemedy(
        title = title,
        description = description,
        mantra = details.mantra,
        timing = timing,
        gemstone = gemstone,
        deity = details.deity,
        favorableDays = favorableDays,
        luckyNumbers = getLuckyNumbers(nakshatra),
        luckyColors = getLuckyColors(nakshatra, language)
    )
}

private fun getLuckyNumbers(nakshatra: Nakshatra): List<Int> = when (nakshatra.ruler) {
    Planet.SUN -> listOf(1, 4, 10)
    Planet.MOON -> listOf(2, 7, 11)
    Planet.MARS -> listOf(3, 9, 18)
    Planet.MERCURY -> listOf(5, 14, 23)
    Planet.JUPITER -> listOf(3, 12, 21)
    Planet.VENUS -> listOf(6, 15, 24)
    Planet.SATURN -> listOf(8, 17, 26)
    Planet.RAHU -> listOf(4, 13, 22)
    Planet.KETU -> listOf(7, 16, 25)
    else -> listOf(1, 5, 9)
}

private fun getLuckyColors(nakshatra: Nakshatra, language: Language): List<String> = when (nakshatra.ruler) {
    Planet.SUN -> listOf(StringResources.get(StringKeyDosha.COLOR_ORANGE, language), StringResources.get(StringKeyDosha.COLOR_GOLD, language), StringResources.get(StringKeyDosha.COLOR_RED, language))
    Planet.MOON -> listOf(StringResources.get(StringKeyDosha.COLOR_WHITE, language), StringResources.get(StringKeyDosha.COLOR_SILVER, language), StringResources.get(StringKeyDosha.COLOR_PEARL, language)) // Note: Pearl used as color too
    Planet.MARS -> listOf(StringResources.get(StringKeyDosha.COLOR_RED, language), StringResources.get(StringKeyDosha.COLOR_CORAL, language), StringResources.get(StringKeyDosha.COLOR_SCARLET, language))
    Planet.MERCURY -> listOf(StringResources.get(StringKeyDosha.COLOR_GREEN, language), StringResources.get(StringKeyDosha.COLOR_EMERALD, language), StringResources.get(StringKeyDosha.COLOR_TURQUOISE, language))
    Planet.JUPITER -> listOf(StringResources.get(StringKeyDosha.COLOR_YELLOW, language), StringResources.get(StringKeyDosha.COLOR_GOLD, language), StringResources.get(StringKeyDosha.COLOR_ORANGE, language))
    Planet.VENUS -> listOf(StringResources.get(StringKeyDosha.COLOR_WHITE, language), StringResources.get(StringKeyDosha.COLOR_PINK, language), StringResources.get(StringKeyDosha.COLOR_PASTEL, language))
    Planet.SATURN -> listOf(StringResources.get(StringKeyDosha.COLOR_BLUE, language), StringResources.get(StringKeyDosha.COLOR_BLACK, language), StringResources.get(StringKeyDosha.COLOR_DARK, language))
    Planet.RAHU -> listOf(StringResources.get(StringKeyDosha.COLOR_SMOKY, language), StringResources.get(StringKeyDosha.COLOR_GREY, language), StringResources.get(StringKeyDosha.COLOR_MIXED, language))
    Planet.KETU -> listOf(StringResources.get(StringKeyDosha.COLOR_GREY, language), StringResources.get(StringKeyDosha.COLOR_BROWN, language), StringResources.get(StringKeyDosha.COLOR_MULTI, language))
    else -> listOf(StringResources.get(StringKeyDosha.COLOR_WHITE, language), StringResources.get(StringKeyDosha.COLOR_YELLOW, language), StringResources.get(StringKeyDosha.COLOR_BLUE, language))
}

// ============================================
// Tab 1 — Overview
// ============================================

private fun LazyListScope.nakOverviewTab(details: NakshatraDetails, language: Language) {
    item(key = "nak-hero") {
        val tone = AppTheme.getPlanetColor(details.nakshatra.ruler)
        KitCard {
            KitCardHeader(
                title = details.nakshatra.getLocalizedName(language),
                meta = stringResource(StringKeyNative.NAKSHATRA_BIRTH_STAR),
                badge = { KitIconBadge(icon = Icons.Outlined.Star, color = tone) },
                status = {
                    StatusLine(
                        label = stringResource(
                            StringKeyUIExtra.NAK_PADA_OF,
                            details.pada.localized()
                        ),
                        color = tone,
                        detail = details.padaSign().getLocalizedName(language)
                    )
                }
            )
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_RULER),
                value = details.nakshatra.ruler.getLocalizedName(language),
                valueColor = tone
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.NAK_PADA_SIGN),
                value = details.padaSign().getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyAnalysis.NAKSHATRA_GANA),
                value = details.gana.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_ELEMENT),
                value = details.element.getLocalizedName(language)
            )
            KitInnerDivider()
            NakMeterRow(
                label = stringResource(StringKeyUIExtra.NAK_TRAVELLED),
                value = stringResource(
                    StringKeyUIExtra.NAK_DEGREE_FMT,
                    details.degreeInNakshatra.localized(2)
                ),
                fraction = details.spanFraction(),
                color = tone
            )
        }
    }

    if (details.qualities.isNotEmpty()) {
        item(key = "nak-qual-label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.NAKSHATRA_CHARACTERISTICS),
                count = details.qualities.size
            )
        }
        item(key = "nak-qual") {
            KitCard {
                details.qualities.forEach { quality ->
                    KitBullet(text = quality)
                }
            }
        }
    }

    if (details.strengths.isNotEmpty()) {
        item(key = "nak-str-label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.NAKSHATRA_STRENGTHS),
                count = details.strengths.size,
                accent = AppTheme.SuccessColor
            )
        }
        item(key = "nak-str") {
            KitCard {
                details.strengths.forEach { strength ->
                    KitBullet(
                        text = strength,
                        icon = Icons.Outlined.TrendingUp,
                        markerColor = AppTheme.SuccessColor
                    )
                }
            }
        }
    }

    if (details.weaknesses.isNotEmpty()) {
        item(key = "nak-weak-label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.NAKSHATRA_WEAKNESSES),
                count = details.weaknesses.size,
                accent = AppTheme.WarningColor
            )
        }
        item(key = "nak-weak") {
            KitCard {
                details.weaknesses.forEach { weakness ->
                    KitBullet(
                        text = weakness,
                        icon = Icons.Outlined.TrendingDown,
                        markerColor = AppTheme.WarningColor
                    )
                }
            }
        }
    }
}

// ============================================
// Tab 2 — Details
// ============================================

private fun LazyListScope.nakDetailsTab(details: NakshatraDetails, language: Language) {
    item(key = "nak-attr-label") {
        SectionLabel(title = stringResource(StringKeyUIExtra.NAK_ATTRIBUTES))
    }
    item(key = "nak-attr") {
        KitCard {
            KitDataRow(
                label = stringResource(StringKeyAnalysis.NAKSHATRA_DEITY),
                value = details.deity
            )
            KitDataRow(
                label = stringResource(StringKeyAnalysis.NAKSHATRA_SYMBOL),
                value = details.symbol
            )
            KitDataRow(
                label = stringResource(StringKeyAnalysis.NAKSHATRA_NATURE),
                value = details.nature.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyAnalysis.NAKSHATRA_ANIMAL),
                value = details.animal
            )
            // Everything below this line was computed and then thrown away.
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_CASTE),
                value = details.caste.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyAnalysis.NAKSHATRA_GENDER),
                value = details.gender.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_DOSHA),
                value = details.dosha.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_DIRECTION),
                value = details.direction
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_BODY_PART),
                value = details.bodyPart
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_DEGREE_IN),
                value = details.degreeInNakshatra.localized(2) + "°"
            )
        }
    }

    item(key = "nak-padas-label") {
        SectionLabel(title = stringResource(StringKeyUIExtra.NAK_PADA_SIGNS), count = 4)
    }
    item(key = "nak-padas") {
        val signs = listOf(
            details.nakshatra.pada1Sign,
            details.nakshatra.pada2Sign,
            details.nakshatra.pada3Sign,
            details.nakshatra.pada4Sign
        )
        KitCard {
            signs.forEachIndexed { index, sign ->
                val occupied = index + 1 == details.pada
                KitDataRow(
                    label = stringResource(
                        StringKeyUIExtra.NAK_PADA_OF,
                        (index + 1).localized()
                    ),
                    value = sign.getLocalizedName(language),
                    valueColor = if (occupied) AppTheme.AccentTeal else AppTheme.TextSecondary
                )
            }
        }
    }

    if (details.careerAptitudes.isNotEmpty()) {
        item(key = "nak-career-label") {
            SectionLabel(
                title = stringResource(StringKeyAnalysis.NAKSHATRA_CAREERS),
                count = details.careerAptitudes.size
            )
        }
        item(key = "nak-career") {
            KitCard {
                details.careerAptitudes.forEach { career ->
                    KitBullet(
                        text = career,
                        icon = Icons.Outlined.Work,
                        markerColor = AppTheme.AccentTeal
                    )
                }
            }
        }
    }
}

// ============================================
// Tab 3 — Planetary nakshatras
// ============================================

private fun LazyListScope.nakPlanetsTab(
    planetary: List<PlanetaryNakshatra>,
    expandedPlanet: Planet?,
    onToggle: (Planet) -> Unit,
    language: Language
) {
    item(key = "nak-pl-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.NAKSHATRA_ALL_PLANETS),
            count = planetary.size
        )
    }
    items(
        count = planetary.size,
        key = { index -> "nak-pl-" + planetary[index].planet.name }
    ) { index ->
        val entry = planetary[index]
        NakPlanetCard(
            entry = entry,
            expanded = expandedPlanet == entry.planet,
            onToggle = { onToggle(entry.planet) },
            language = language
        )
    }
}

@Composable
private fun NakPlanetCard(
    entry: PlanetaryNakshatra,
    expanded: Boolean,
    onToggle: () -> Unit,
    language: Language
) {
    val tone = AppTheme.getPlanetColor(entry.planet)
    KitCard(onClick = onToggle) {
        KitCardHeader(
            title = entry.planet.getLocalizedName(language),
            meta = entry.details.nakshatra.getLocalizedName(language),
            // `planet.symbol` used to go here — an astronomy glyph none of the
            // bundled fonts carry, so the row filled with fallback boxes.
            badge = { KitBadge(text = entry.planet.localizedAbbr(), color = tone) },
            status = {
                StatusLine(
                    label = stringResource(
                        StringKeyUIExtra.NAK_PADA_OF,
                        entry.details.pada.localized()
                    ),
                    color = tone,
                    detail = entry.details.padaSign().getLocalizedName(language)
                )
            }
        )
        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_DASHA_LORD),
                value = entry.details.nakshatra.ruler.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyAnalysis.NAKSHATRA_DEITY),
                value = entry.details.deity
            )
            KitDataRow(
                label = stringResource(StringKey.CHART_HOUSE),
                value = entry.position.house.localized()
            )
            KitDataRow(
                label = stringResource(StringKeyUIExtra.NAK_PADA_SIGN),
                value = entry.details.padaSign().getLocalizedName(language)
            )
            NakMeterRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_DEGREE_IN),
                value = stringResource(
                    StringKeyUIExtra.NAK_DEGREE_FMT,
                    entry.details.degreeInNakshatra.localized(2)
                ),
                fraction = entry.details.spanFraction(),
                color = tone
            )
            if (entry.details.qualities.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyDosha.NAKSHATRA_CHARACTERISTICS))
                ChipFlowRow {
                    entry.details.qualities.forEach { quality ->
                        NakChip(text = quality, tone = tone)
                    }
                }
            }
        }
        NakExpandHint(expanded = expanded)
    }
}

// ============================================
// Tab 4 — Tarabala
// ============================================

private fun LazyListScope.nakTarabalaTab(
    compat: NakshatraCompatibility,
    language: Language
) {
    val total = compat.tarabalaResults.size.coerceAtLeast(1)

    item(key = "nak-tb-summary") {
        KitCard {
            KitCardHeader(
                title = stringResource(StringKeyDosha.NAKSHATRA_TARABALA),
                meta = stringResource(StringKeyUIExtra.NAK_ALL_TARAS_HINT),
                badge = {
                    KitIconBadge(icon = Icons.Outlined.AutoAwesome, color = AppTheme.AccentTeal)
                }
            )
            KitInnerDivider()
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_COMPATIBLE_WITH),
                value = compat.favorableNakshatras.size.localized(),
                valueColor = AppTheme.SuccessColor
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_INCOMPATIBLE_WITH),
                value = compat.unfavorableNakshatras.size.localized(),
                valueColor = AppTheme.WarningColor
            )
            NakMeterRow(
                label = stringResource(StringKeyDosha.TARABALA_FAVORABLE),
                value = stringResource(
                    StringKeyUIExtra.NAK_COUNT_OF,
                    compat.favorableNakshatras.size.localized(),
                    total.localized()
                ),
                fraction = compat.favorableNakshatras.size / total.toFloat(),
                color = AppTheme.SuccessColor
            )
        }
    }

    item(key = "nak-rajju-label") {
        SectionLabel(title = stringResource(StringKeyDosha.NAKSHATRA_RAJJU_TYPE))
    }
    item(key = "nak-rajju") {
        KitCard {
            KitCardHeader(
                title = compat.rajjuType.getLocalizedName(language),
                meta = stringResource(StringKeyDosha.NAKSHATRA_RAJJU_TYPE),
                badge = { KitIconBadge(icon = Icons.Outlined.Person, color = AppTheme.AccentTeal) }
            )
            KitInnerDivider()
            // The old card labelled this row "Head" no matter which rajju the
            // star actually belonged to, so a Paada rajju read "Head: Feet".
            KitDataRow(
                label = stringResource(StringKeyUIExtra.NAK_KNOT_AT),
                value = compat.rajjuType.getLocalizedBodyPart(language)
            )
        }
    }

    item(key = "nak-vedha-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.NAKSHATRA_VEDHA_PAIRS),
            count = compat.vedhaPartners.size,
            accent = AppTheme.WarningColor
        )
    }
    item(key = "nak-vedha") {
        if (compat.vedhaPartners.isEmpty()) {
            KitNote(
                text = stringResource(StringKeyUIExtra.NAK_NO_VEDHA),
                icon = Icons.Outlined.CheckCircle,
                tone = AppTheme.SuccessColor
            )
        } else {
            KitCard {
                // Was a hardcoded English sentence built with joinToString.
                KitFieldLabel(
                    text = stringResource(StringKeyUIExtra.NAK_AVOID_MATCH),
                    color = AppTheme.WarningColor
                )
                ChipFlowRow {
                    compat.vedhaPartners.forEach { partner ->
                        NakChip(
                            text = partner.getLocalizedName(language),
                            tone = AppTheme.WarningColor,
                            emphasised = true
                        )
                    }
                }
            }
        }
    }

    // The twenty-seven Tarabala readings, grouped into the nine taras. The old
    // screen computed all of them and displayed two counts.
    val groups = compat.tarabalaResults
        .groupBy { result -> result.taraNumber }
        .toList()
        .sortedBy { pair -> pair.first }

    item(key = "nak-tara-label") {
        SectionLabel(
            title = stringResource(StringKeyDosha.TARABALA_ALL_TARAS),
            count = compat.tarabalaResults.size
        )
    }
    items(
        count = groups.size,
        key = { index -> "nak-tara-" + groups[index].first }
    ) { index ->
        NakTaraCard(taraNumber = groups[index].first, entries = groups[index].second)
    }
}

@Composable
private fun NakTaraCard(taraNumber: Int, entries: List<TarabalaResult>) {
    val first = entries.firstOrNull() ?: return
    val tone = if (first.isFavorable) AppTheme.SuccessColor else AppTheme.WarningColor
    KitCard {
        KitCardHeader(
            title = first.taraName,
            meta = stringResource(StringKeyUIExtra.NAK_TARA_NUMBER, taraNumber.localized()),
            badge = { KitBadge(text = taraNumber.localized(), color = tone) },
            status = {
                val verdict = if (first.isFavorable) {
                    StringKeyDosha.TARABALA_FAVORABLE
                } else {
                    StringKeyDosha.TARABALA_UNFAVORABLE
                }
                StatusLine(label = stringResource(verdict), color = tone)
            }
        )
        if (first.description.isNotBlank()) {
            // Never rendered before.
            KitBody(text = first.description)
        }
        KitInnerDivider()
        ChipFlowRow {
            entries.forEach { entry ->
                NakChip(
                    text = entry.nakshatraName,
                    tone = tone,
                    emphasised = first.isFavorable
                )
            }
        }
    }
}

// ============================================
// Tab 5 — Remedies
// ============================================

private fun LazyListScope.nakRemediesTab(
    remedy: NakshatraRemedy,
    details: NakshatraDetails,
    language: Language
) {
    item(key = "nak-rem-head") {
        KitCard {
            KitCardHeader(
                title = remedy.title,
                badge = {
                    KitIconBadge(
                        icon = Icons.Outlined.SelfImprovement,
                        color = AppTheme.AccentGold
                    )
                }
            )
            KitBody(text = remedy.description)
        }
    }

    item(key = "nak-mantra-label") {
        SectionLabel(title = stringResource(StringKeyDosha.NAKSHATRA_MANTRA))
    }
    item(key = "nak-mantra") {
        KitCard(background = AppTheme.CardBackgroundElevated) {
            // Centred before, which left a long Devanagari mantra ragged on
            // both edges. Ranged left it reads as a line of verse.
            Text(
                text = remedy.mantra,
                fontFamily = CormorantGaramondFamily,
                fontWeight = FontWeight.Bold,
                fontSize = NeoVedicFontSizes.S22,
                lineHeight = NeoVedicFontSizes.S32,
                color = AppTheme.AccentGold,
                modifier = Modifier.fillMaxWidth()
            )
            KitNote(
                text = remedy.timing,
                icon = Icons.Outlined.Schedule,
                tone = AppTheme.TextMuted
            )
        }
    }

    val gemstone = remedy.gemstone
    if (gemstone != null) {
        item(key = "nak-gem") {
            KitCard {
                KitCardHeader(
                    title = gemstone,
                    meta = stringResource(StringKeyDosha.NAKSHATRA_LUCKY_STONES),
                    badge = {
                        KitIconBadge(icon = Icons.Outlined.Diamond, color = AppTheme.AccentPrimary)
                    }
                )
            }
        }
    }

    item(key = "nak-rem-why-label") {
        SectionLabel(title = stringResource(StringKeyUIExtra.NAK_WHY_THESE))
    }
    item(key = "nak-rem-why") {
        KitCard {
            KitDataRow(
                label = stringResource(StringKeyAnalysis.NAKSHATRA_DEITY),
                value = remedy.deity
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_RULER),
                value = details.nakshatra.ruler.getLocalizedName(language)
            )
            KitDataRow(
                label = stringResource(StringKeyDosha.NAKSHATRA_FAVORABLE_DAYS),
                value = remedy.favorableDays.joinToString(", ")
            )
        }
    }

    item(key = "nak-lucky") {
        KitCard {
            KitFieldLabel(text = stringResource(StringKeyDosha.NAKSHATRA_LUCKY_NUMBERS))
            ChipFlowRow {
                remedy.luckyNumbers.forEach { number ->
                    NakChip(
                        text = number.localized(),
                        tone = AppTheme.AccentTeal,
                        emphasised = true
                    )
                }
            }
            KitInnerDivider()
            KitFieldLabel(text = stringResource(StringKeyDosha.NAKSHATRA_LUCKY_COLORS))
            // `.take(2)` silently dropped the third colour.
            ChipFlowRow {
                remedy.luckyColors.forEach { colorName ->
                    NakChip(
                        text = colorName,
                        tone = AppTheme.AccentGold,
                        emphasised = true
                    )
                }
            }
        }
    }
}
