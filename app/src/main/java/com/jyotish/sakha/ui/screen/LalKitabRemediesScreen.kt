package com.jyotish.sakha.ui.screen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Elderly
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.localization.currentLanguage
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ephemeris.AfflictionSeverity
import com.jyotish.sakha.ephemeris.AfflictionType
import com.jyotish.sakha.ephemeris.AnnualRemedyEntry
import com.jyotish.sakha.ephemeris.ColorRemedy
import com.jyotish.sakha.ephemeris.DebtType
import com.jyotish.sakha.ephemeris.DirectionRemedy
import com.jyotish.sakha.ephemeris.KarmicDebt
import com.jyotish.sakha.ephemeris.LalKitabAnalysis
import com.jyotish.sakha.ephemeris.LalKitabRemediesCalculator
import com.jyotish.sakha.ephemeris.LalKitabRemedy
import com.jyotish.sakha.ephemeris.PlanetaryAffliction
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
import com.jyotish.sakha.ui.components.common.NeoVedicPageHeader
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.StatusLine
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.screenContentPadding
import com.jyotish.sakha.ui.illustration.CalculatingState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
/**
 * Lal Kitab Remedies.
 *
 * Redesigned around the screen kit. The old layout put a title and a severity
 * badge in the same row, which is why "Moderate" used to break across two
 * lines on the Saturn card; severity now sits on its own baseline under the
 * planet name where nothing can squeeze it. The two half-width colour lists in
 * the therapy tab were also clipping their chips — they wrap now.
 *
 * Based on: original Lal Kitab texts, Pandit Roop Chand Joshi's interpretations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LalKitabRemediesScreen(
    chart: VedicChart?,
    onBack: () -> Unit
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyDosha.LAL_KITAB_SCREEN_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }
    val language = currentLanguage()
    var showInfoDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var isCalculating by remember { mutableStateOf(true) }
    var analysisResult by remember { mutableStateOf<LalKitabAnalysis?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val tabs = listOf(
        TabItem(stringResource(StringKeyDosha.SCREEN_OVERVIEW)),
        TabItem(stringResource(StringKeyDosha.LAL_KITAB_SCREEN_KARMIC_DEBTS)),
        TabItem(stringResource(StringKeyDosha.LAL_KITAB_WEEKLY_SCHEDULE)),
        TabItem(stringResource(StringKeyDosha.LAL_KITAB_COLOR_THERAPY))
    )
    LaunchedEffect(chart, language) {
        isCalculating = true
        errorMessage = null
        try {
            analysisResult = withContext(Dispatchers.Default) {
                LalKitabRemediesCalculator.analyzeLalKitab(chart, language)
            }
        } catch (e: Exception) {
            errorMessage = e.message
        } finally {
            isCalculating = false
        }
    }
    Scaffold(
        topBar = {
            NeoVedicPageHeader(
                title = stringResource(StringKeyDosha.LAL_KITAB_SCREEN_TITLE),
                subtitle = stringResource(StringKeyDosha.LAL_KITAB_SCREEN_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = stringResource(StringKeyDosha.LAL_KITAB_SCREEN_ABOUT),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        val analysis = analysisResult
        when {
            isCalculating -> LalKitabLoading(paddingValues)
            analysis == null -> LalKitabError(
                paddingValues = paddingValues,
                message = errorMessage ?: stringResource(StringKeyDosha.SCREEN_ERROR_CALCULATION)
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                ModernPillTabRow(
                    tabs = tabs,
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it }
                )
                when (selectedTab) {
                    0 -> LalKitabOverview(analysis, language)
                    1 -> LalKitabKarmicDebts(analysis, language)
                    2 -> LalKitabSchedule(analysis, language)
                    else -> LalKitabColorAndDirection(analysis, language)
                }
            }
        }
    }
    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = AppTheme.CardBackground,
            title = {
                Text(
                    text = stringResource(StringKeyDosha.LAL_KITAB_SCREEN_ABOUT),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S18,
                    lineHeight = NeoVedicFontSizes.S24,
                    color = AppTheme.TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)) {
                    KitBody(stringResource(StringKeyDosha.LAL_KITAB_SCREEN_ABOUT_DESC))
                    KitNote(
                        text = stringResource(StringKeyDosha.LAL_KITAB_NOTE_DISTINCT),
                        icon = Icons.Outlined.Info,
                        tone = AppTheme.InfoColor
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text(
                        text = stringResource(StringKey.BTN_CLOSE),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.AccentPrimary
                    )
                }
            }
        )
    }
}
/* ----------------------------------------------------------------------- */
/* States                                                                  */
/* ----------------------------------------------------------------------- */
@Composable
private fun LalKitabLoading(paddingValues: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentAlignment = Alignment.Center
    ) {
        CalculatingState(label = stringResource(StringKeyDosha.SCREEN_CALCULATING))
    }
}
@Composable
private fun LalKitabError(paddingValues: PaddingValues, message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.RowGap)
        ) {
            Icon(
                Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = AppTheme.ErrorColor,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = message,
                fontFamily = SpaceGroteskFamily,
                fontSize = NeoVedicFontSizes.S14,
                lineHeight = NeoVedicFontSizes.S22,
                color = AppTheme.TextMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
/* ----------------------------------------------------------------------- */
/* Overview                                                                */
/* ----------------------------------------------------------------------- */
@Composable
private fun LalKitabOverview(analysis: LalKitabAnalysis, language: Language) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "system_note") {
            KitNote(
                text = analysis.systemNote,
                icon = Icons.Outlined.MenuBook,
                tone = AppTheme.InfoColor
            )
        }
        val afflictions = analysis.planetaryAfflictions.take(5)
        if (afflictions.isNotEmpty()) {
            item(key = "afflictions_label") {
                SectionLabel(
                    title = stringResource(StringKeyDosha.LAL_KITAB_SCREEN_PLANETARY_AFFLICTIONS),
                    count = analysis.planetaryAfflictions.size,
                    accent = AppTheme.WarningColor
                )
            }
            items(afflictions, key = { "affliction_${it.planet.name}_${it.house}" }) { affliction ->
                AfflictionCard(affliction, language)
            }
        }
        val remedies = analysis.remedies.take(5)
        if (remedies.isNotEmpty()) {
            item(key = "remedies_label") {
                SectionLabel(
                    title = stringResource(StringKeyDosha.LAL_KITAB_RECOMMENDED_REMEDIES),
                    count = analysis.remedies.size,
                    accent = AppTheme.SuccessColor
                )
            }
            items(remedies) { remedy ->
                RemedyCard(remedy)
            }
        }
        item(key = "general_label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.LAL_KITAB_GENERAL_PRINCIPLES),
                accent = AppTheme.AccentGold
            )
        }
        item(key = "general_body") {
            KitCard {
                analysis.generalRecommendations.forEach { line ->
                    KitBullet(text = line, markerColor = AppTheme.AccentGold)
                }
            }
        }
    }
}
@Composable
private fun AfflictionCard(affliction: PlanetaryAffliction, language: Language) {
    var expanded by remember { mutableStateOf(false) }
    val severityColor = when (affliction.severity) {
        AfflictionSeverity.SEVERE -> AppTheme.ErrorColor
        AfflictionSeverity.MODERATE -> AppTheme.WarningColor
        AfflictionSeverity.MILD -> AppTheme.AccentGold
        AfflictionSeverity.MINIMAL -> AppTheme.TextMuted
    }
    // Localized, sentence-case severity. The old card printed the raw enum
    // name, so English readers saw "MODERATE" and Nepali readers saw it too.
    val severityLabel = stringResource(
        when (affliction.severity) {
            AfflictionSeverity.SEVERE -> StringKeyDosha.LAL_KITAB_SEVERITY_SEVERE
            AfflictionSeverity.MODERATE -> StringKeyDosha.LAL_KITAB_SEVERITY_MODERATE
            AfflictionSeverity.MILD -> StringKeyDosha.LAL_KITAB_SEVERITY_MILD
            AfflictionSeverity.MINIMAL -> StringKeyDosha.LAL_KITAB_SEVERITY_MINIMAL
        }
    )
    val severityFraction = when (affliction.severity) {
        AfflictionSeverity.SEVERE -> 1f
        AfflictionSeverity.MODERATE -> 0.68f
        AfflictionSeverity.MILD -> 0.4f
        AfflictionSeverity.MINIMAL -> 0.18f
    }
    val afflictionTypeName = when (affliction.afflictionType) {
        AfflictionType.PITRU_DOSH -> stringResource(StringKeyDosha.LAL_KITAB_DEBT_PITRU)
        AfflictionType.MATRU_RIN -> stringResource(StringKeyDosha.LAL_KITAB_DEBT_MATRU)
        AfflictionType.STRI_RIN -> stringResource(StringKeyDosha.LAL_KITAB_DEBT_STRI)
        AfflictionType.KANYA_RIN -> stringResource(StringKeyDosha.LAL_KITAB_AFFLICTION_KANYA)
        AfflictionType.GRAHAN_DOSH -> stringResource(StringKeyDosha.LAL_KITAB_AFFLICTION_GRAHAN)
        AfflictionType.SHANI_PEEDA -> stringResource(StringKeyDosha.LAL_KITAB_AFFLICTION_SHANI)
        AfflictionType.NONE -> stringResource(StringKeyDosha.LAL_KITAB_AFFLICTION_GENERAL)
    }
    val houseLabel = stringResource(StringKeyDosha.HOUSE_LABEL)
    val planetColor = AppTheme.getPlanetColor(affliction.planet)
    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = affliction.planet.getLocalizedName(language),
            meta = "$houseLabel ${affliction.house} · $afflictionTypeName",
            badge = {
                KitBadge(
                    text = affliction.planet.getLocalizedName(language).take(2),
                    color = planetColor
                )
            },
            status = { StatusLine(label = severityLabel, color = severityColor) },
            trailing = {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        )
        KitMeter(fraction = severityFraction, color = severityColor)
        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            if (affliction.effects.isNotEmpty()) {
                KitFieldLabel(
                    text = stringResource(StringKeyDosha.EFFECTS_LABEL),
                    color = AppTheme.WarningColor
                )
                affliction.effects.forEach { effect ->
                    KitBullet(text = effect, markerColor = AppTheme.WarningColor)
                }
            }
            if (affliction.remedies.isNotEmpty()) {
                KitFieldLabel(
                    text = stringResource(StringKeyDosha.LAL_KITAB_SECTION_REMEDIES),
                    color = AppTheme.SuccessColor
                )
                affliction.remedies.forEach { remedy ->
                    KitBullet(
                        text = remedy,
                        icon = Icons.Filled.Check,
                        markerColor = AppTheme.SuccessColor
                    )
                }
            }
        }
    }
}
@Composable
private fun RemedyCard(remedy: LalKitabRemedy) {
    KitCard(
        background = AppTheme.SuccessColor.copy(alpha = 0.04f),
        border = AppTheme.SuccessColor.copy(alpha = 0.20f)
    ) {
        // The remedy sentence is the title here, so it gets the full card width
        // as a wrapping headline rather than sitting beside an icon.
        Text(
            text = remedy.remedy,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = NeoVedicFontSizes.S16,
            lineHeight = NeoVedicFontSizes.S24,
            color = AppTheme.TextPrimary
        )
        if (remedy.method.isNotBlank()) {
            KitBody(remedy.method)
        }
        if (remedy.frequency.isNotBlank() || remedy.effectiveness.isNotBlank() || remedy.duration.isNotBlank()) {
            KitInnerDivider()
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                if (remedy.frequency.isNotBlank()) {
                    KitDataRow(
                        label = stringResource(StringKeyDosha.LAL_KITAB_REMEDY_FREQUENCY),
                        value = remedy.frequency
                    )
                }
                if (remedy.duration.isNotBlank()) {
                    KitDataRow(
                        label = stringResource(StringKeyDosha.LAL_KITAB_REMEDY_DURATION),
                        value = remedy.duration
                    )
                }
                if (remedy.effectiveness.isNotBlank()) {
                    KitDataRow(
                        label = stringResource(StringKeyDosha.LAL_KITAB_REMEDY_EFFECTIVENESS),
                        value = remedy.effectiveness,
                        valueColor = AppTheme.SuccessColor
                    )
                }
            }
        }
    }
}
/* ----------------------------------------------------------------------- */
/* Karmic debts                                                            */
/* ----------------------------------------------------------------------- */
@Composable
private fun LalKitabKarmicDebts(analysis: LalKitabAnalysis, language: Language) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "rin_intro") {
            KitCard(
                background = AppTheme.AccentPrimary.copy(alpha = 0.06f),
                border = AppTheme.AccentPrimary.copy(alpha = 0.20f)
            ) {
                Text(
                    text = stringResource(StringKeyDosha.LAL_KITAB_RIN_TITLE),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = NeoVedicFontSizes.S17,
                    lineHeight = NeoVedicFontSizes.S24,
                    color = AppTheme.TextPrimary
                )
                KitBody(stringResource(StringKeyDosha.LAL_KITAB_RIN_DESC))
            }
        }
        if (analysis.karmicDebts.isNotEmpty()) {
            item(key = "debts_label") {
                SectionLabel(
                    title = stringResource(StringKeyDosha.LAL_KITAB_SCREEN_KARMIC_DEBTS),
                    count = analysis.karmicDebts.size,
                    accent = AppTheme.AccentGold
                )
            }
            items(analysis.karmicDebts, key = { "debt_${it.type.name}" }) { debt ->
                KarmicDebtCard(debt)
            }
        } else {
            item(key = "debts_none") {
                KitCard(
                    background = AppTheme.SuccessColor.copy(alpha = 0.06f),
                    border = AppTheme.SuccessColor.copy(alpha = 0.20f)
                ) {
                    KitCardHeader(
                        title = stringResource(StringKeyDosha.LAL_KITAB_RIN_NONE_TITLE),
                        meta = stringResource(StringKeyDosha.LAL_KITAB_RIN_NONE_DESC),
                        badge = {
                            KitIconBadge(
                                icon = Icons.Outlined.CheckCircle,
                                color = AppTheme.SuccessColor
                            )
                        }
                    )
                }
            }
        }
        item(key = "debt_types_label") {
            SectionLabel(title = stringResource(StringKeyDosha.LAL_KITAB_TYPES_TITLE))
        }
        item(key = "debt_types") {
            DebtTypesReference()
        }
    }
}
@Composable
private fun KarmicDebtCard(debt: KarmicDebt) {
    var expanded by remember { mutableStateOf(false) }
    val icon: ImageVector
    val color: Color
    val title: String
    when (debt.type) {
        DebtType.PITRU_RIN -> {
            icon = Icons.Filled.Elderly
            color = AppTheme.AccentGold
            title = stringResource(StringKeyDosha.LAL_KITAB_DEBT_PITRU)
        }
        DebtType.MATRU_RIN -> {
            icon = Icons.Filled.Face
            color = AppTheme.AccentTeal
            title = stringResource(StringKeyDosha.LAL_KITAB_DEBT_MATRU)
        }
        DebtType.STRI_RIN -> {
            icon = Icons.Filled.Favorite
            color = AppTheme.ErrorColor
            title = stringResource(StringKeyDosha.LAL_KITAB_DEBT_STRI)
        }
        DebtType.KANYA_RIN -> {
            icon = Icons.Filled.ChildCare
            color = AppTheme.AccentPrimary
            title = stringResource(StringKeyDosha.LAL_KITAB_DEBT_KANYA)
        }
    }
    KitCard(onClick = { expanded = !expanded }) {
        KitCardHeader(
            title = title,
            // The description used to be clamped to two lines beside a chevron.
            // It is the card's whole point, so it wraps freely now.
            meta = debt.description,
            badge = { KitIconBadge(icon = icon, color = color) },
            trailing = {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = AppTheme.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        )
        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            if (debt.indicators.isNotEmpty()) {
                KitFieldLabel(text = stringResource(StringKeyDosha.LAL_KITAB_INDICATORS))
                debt.indicators.forEach { indicator ->
                    KitBullet(
                        text = indicator,
                        icon = Icons.Outlined.Info,
                        markerColor = AppTheme.InfoColor
                    )
                }
            }
            if (debt.effects.isNotEmpty()) {
                KitFieldLabel(
                    text = stringResource(StringKeyDosha.EFFECTS_LABEL),
                    color = AppTheme.WarningColor
                )
                debt.effects.forEach { effect ->
                    KitBullet(text = effect, markerColor = AppTheme.WarningColor)
                }
            }
            if (debt.remedies.isNotEmpty()) {
                KitFieldLabel(
                    text = stringResource(StringKeyDosha.LAL_KITAB_REMEDIES_LABEL),
                    color = AppTheme.SuccessColor
                )
                debt.remedies.forEach { remedy ->
                    KitBullet(
                        text = remedy,
                        icon = Icons.Filled.Check,
                        markerColor = AppTheme.SuccessColor
                    )
                }
            }
        }
    }
}
@Composable
private fun DebtTypesReference() {
    val debtTypes = listOf(
        Triple(
            stringResource(StringKeyDosha.LAL_KITAB_DEBT_PITRU),
            stringResource(StringKeyDosha.LAL_KITAB_DESC_PITRU),
            AppTheme.AccentGold
        ),
        Triple(
            stringResource(StringKeyDosha.LAL_KITAB_DEBT_MATRU),
            stringResource(StringKeyDosha.LAL_KITAB_DESC_MATRU),
            AppTheme.AccentTeal
        ),
        Triple(
            stringResource(StringKeyDosha.LAL_KITAB_DEBT_STRI),
            stringResource(StringKeyDosha.LAL_KITAB_DESC_STRI),
            AppTheme.ErrorColor
        ),
        Triple(
            stringResource(StringKeyDosha.LAL_KITAB_DEBT_SELF),
            stringResource(StringKeyDosha.LAL_KITAB_DESC_SELF),
            AppTheme.AccentPrimary
        )
    )
    KitCard {
        debtTypes.forEachIndexed { index, (name, description, color) ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(modifier = Modifier.width(12.dp))
                // Previously this Column had no weight, so a long description
                // overran the card edge instead of wrapping inside it.
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = NeoVedicFontSizes.S14,
                        lineHeight = NeoVedicFontSizes.S20,
                        color = AppTheme.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        lineHeight = NeoVedicFontSizes.S19,
                        color = AppTheme.TextMuted
                    )
                }
            }
            if (index != debtTypes.lastIndex) {
                KitInnerDivider()
            }
        }
    }
}
/* ----------------------------------------------------------------------- */
/* Weekly schedule                                                         */
/* ----------------------------------------------------------------------- */
@Composable
private fun LalKitabSchedule(analysis: LalKitabAnalysis, language: Language) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "schedule_intro") {
            KitNote(text = stringResource(StringKeyDosha.LAL_KITAB_DAILY_REMEDIES_DESC))
        }
        item(key = "schedule_label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.LAL_KITAB_WEEKLY_SCHEDULE),
                count = analysis.annualCalendar.size
            )
        }
        items(analysis.annualCalendar, key = { "day_${it.day}" }) { entry ->
            DailyRemedyCard(entry, language)
        }
    }
}
@Composable
private fun DailyRemedyCard(entry: AnnualRemedyEntry, language: Language) {
    val planetColor = AppTheme.getPlanetColor(entry.planet)
    KitCard {
        // Day and ruling planet were a title plus a right-hand chip; the chip
        // had to be forced to one line to survive. The planet is the day's
        // subtitle now, which is also what it actually means.
        KitCardHeader(
            title = entry.day,
            meta = entry.planet.getLocalizedName(language),
            badge = {
                KitBadge(
                    text = entry.day.take(3),
                    color = planetColor,
                    size = 46.dp
                )
            }
        )
        if (entry.remedies.isNotEmpty()) {
            KitInnerDivider()
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                entry.remedies.forEach { remedy ->
                    KitBullet(text = remedy, markerColor = planetColor)
                }
            }
        }
    }
}
/* ----------------------------------------------------------------------- */
/* Colour and direction                                                    */
/* ----------------------------------------------------------------------- */
@Composable
private fun LalKitabColorAndDirection(analysis: LalKitabAnalysis, language: Language) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = screenContentPadding(),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "color_label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.LAL_KITAB_COLOR_THERAPY),
                count = analysis.colorRemedies.size,
                accent = AppTheme.AccentPrimary
            )
        }
        items(analysis.colorRemedies, key = { "color_${it.planet.name}" }) { remedy ->
            ColorRemedyCard(remedy, language)
        }
        item(key = "direction_label") {
            SectionLabel(
                title = stringResource(StringKeyDosha.LAL_KITAB_DIRECTION_GUIDANCE),
                count = analysis.directionRemedies.size,
                accent = AppTheme.AccentTeal
            )
        }
        items(analysis.directionRemedies, key = { "dir_${it.planet.name}" }) { remedy ->
            DirectionRemedyCard(remedy, language)
        }
    }
}
@Composable
private fun ColorRemedyCard(remedy: ColorRemedy, language: Language) {
    val planetColor = AppTheme.getPlanetColor(remedy.planet)
    KitCard {
        KitCardHeader(
            title = remedy.planet.getLocalizedName(language),
            badge = { KitIconBadge(icon = Icons.Outlined.Palette, color = planetColor, size = 40.dp) }
        )
        // The two colour lists used to be side-by-side LazyRows, each confined
        // to half the card, so any name past the first was clipped off-screen.
        // Stacked and wrapping, every swatch is reachable.
        if (remedy.favorableColors.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                KitFieldLabel(
                    text = stringResource(StringKeyDosha.LAL_KITAB_FAVORABLE),
                    color = AppTheme.SuccessColor
                )
                ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    remedy.favorableColors.forEach { name ->
                        SwatchChip(name, AppTheme.SuccessColor)
                    }
                }
            }
        }
        if (remedy.avoidColors.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
                KitFieldLabel(
                    text = stringResource(StringKeyDosha.LAL_KITAB_AVOID),
                    color = AppTheme.ErrorColor
                )
                ChipFlowRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                    remedy.avoidColors.forEach { name ->
                        SwatchChip(name, AppTheme.ErrorColor)
                    }
                }
            }
        }
        if (remedy.application.isNotBlank()) {
            KitInnerDivider()
            Text(
                text = remedy.application,
                fontFamily = SpaceGroteskFamily,
                fontStyle = FontStyle.Italic,
                fontSize = NeoVedicFontSizes.S13,
                lineHeight = NeoVedicFontSizes.S20,
                color = AppTheme.TextMuted
            )
        }
    }
}
@Composable
private fun SwatchChip(label: String, tone: Color) {
    Surface(
        color = tone.copy(alpha = 0.10f),
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
        border = androidx.compose.foundation.BorderStroke(
            NeoVedicTokens.HairlineWidth,
            tone.copy(alpha = 0.28f)
        )
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S13,
            lineHeight = NeoVedicFontSizes.S18,
            letterSpacing = 0.sp,
            color = AppTheme.TextPrimary,
            maxLines = 1
        )
    }
}
@Composable
private fun DirectionRemedyCard(remedy: DirectionRemedy, language: Language) {
    KitCard {
        KitCardHeader(
            title = remedy.planet.getLocalizedName(language),
            badge = {
                KitIconBadge(
                    icon = Icons.Outlined.Explore,
                    color = AppTheme.AccentTeal,
                    size = 40.dp
                )
            }
        )
        // Stacked, not a SpaceBetween pair: "North-East" and "South-West" both
        // fit on their own line at any width.
        Column(verticalArrangement = Arrangement.spacedBy(ScreenSpacing.TightGap)) {
            StatusLine(
                label = remedy.favorableDirection,
                color = AppTheme.SuccessColor,
                detail = stringResource(StringKeyDosha.LAL_KITAB_FAVORABLE)
            )
            StatusLine(
                label = remedy.avoidDirection,
                color = AppTheme.ErrorColor,
                detail = stringResource(StringKeyDosha.LAL_KITAB_AVOID)
            )
        }
        if (remedy.application.isNotBlank()) {
            KitInnerDivider()
            KitBody(remedy.application, color = AppTheme.TextMuted)
        }
    }
}
