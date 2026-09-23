package com.jyotish.sakha.ui.screen.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.DateFormat
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.LocalLocalizationManager
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.data.localization.formatLocalized
import com.jyotish.sakha.data.localization.getLocalizedDescription
import com.jyotish.sakha.data.localization.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.data.preferences.AshtamangalaMode
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.DashaYearBasis
import com.jyotish.sakha.data.preferences.NodeCalculationMode
import com.jyotish.sakha.data.preferences.OuterPlanetMode
import com.jyotish.sakha.data.preferences.ThemeManager
import com.jyotish.sakha.data.preferences.ThemeMode
import com.jyotish.sakha.data.repository.SavedChart
import com.jyotish.sakha.ui.components.common.ChipFlowRow
import com.jyotish.sakha.ui.components.common.KitBadge
import com.jyotish.sakha.ui.components.common.KitBody
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.components.common.KitCardHeader
import com.jyotish.sakha.ui.components.common.KitDataRow
import com.jyotish.sakha.ui.components.common.KitExpandable
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.theme.NeoVedicFontSizes
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily

/**
 * Settings — profile, export, preferences, about.
 *
 * Redesigned by hand. The screen it replaces carried eight near-identical
 * hundred-line expander blocks that differed only in their icon, their title
 * and the enum they wrote to; every one of them clamped its title to a single
 * line and typeset the currently selected value in a colour with no room to
 * wrap. All eight now go through one `SettingsChoiceCard`, so a long option
 * name in Nepali simply takes a second line instead of being cut.
 *
 * Two things were also plainly broken and are fixed here:
 *
 *  * the delete-profile dialog was fully written but nothing on screen ever
 *    raised it, so `savedCharts` and `onDeleteProfile` were dead parameters
 *    and a profile could not be deleted from Settings at all;
 *  * the "Calculation Engine" row was a tap target with an empty body. It is
 *    now an ordinary informational card that says what the engine is and that
 *    nothing leaves the device.
 *
 * Every setting also gained a one-line description. The old rows showed a
 * title and the current value with no hint of what the value changes, which
 * is the part a reader actually needs for `Ayanamsa` or `Dasha year basis`.
 */
@Composable
fun SettingsTab(
    currentChart: VedicChart?,
    savedCharts: List<SavedChart>,
    selectedChartId: Long?,
    themeManager: ThemeManager,
    onEditProfile: (Long) -> Unit,
    onDeleteProfile: (Long) -> Unit,
    onExportChart: (ExportFormat) -> Unit,
    onManageProfiles: () -> Unit,
    onNavigateToAbout: () -> Unit
) {
    val localizationManager = LocalLocalizationManager.current
    val selectedSaved = remember(savedCharts, selectedChartId) {
        savedCharts.firstOrNull { it.id == selectedChartId }
    }
    var pendingDelete by remember { mutableStateOf<SavedChart?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground),
        contentPadding = PaddingValues(
            start = ScreenSpacing.ScreenHorizontal,
            end = ScreenSpacing.ScreenHorizontal,
            top = ScreenSpacing.ScreenTop,
            bottom = SettingsTokens.BottomInset
        ),
        verticalArrangement = Arrangement.spacedBy(ScreenSpacing.CardGap)
    ) {
        item(key = "label-profile") {
            SectionLabel(title = stringResource(StringKey.SETTINGS_PROFILE))
        }

        item(key = "profile") {
            if (currentChart != null) {
                CurrentProfileCard(chart = currentChart)
            } else {
                EmptyProfileCard(onManageProfiles = onManageProfiles)
            }
        }

        item(key = "profile-action") {
            if (currentChart != null && selectedChartId != null) {
                SettingsRow(
                    icon = Icons.Outlined.Edit,
                    title = stringResource(StringKey.SETTINGS_EDIT_PROFILE),
                    subtitle = stringResource(StringKey.SETTINGS_EDIT_PROFILE_DESC),
                    onClick = { onEditProfile(selectedChartId) }
                )
            } else {
                SettingsRow(
                    icon = Icons.Outlined.People,
                    title = stringResource(StringKey.SETTINGS_MANAGE_PROFILES),
                    subtitle = stringResource(StringKey.SETTINGS_NO_PROFILE),
                    onClick = onManageProfiles
                )
            }
        }

        if (selectedSaved != null) {
            item(key = "profile-switch") {
                SettingsRow(
                    icon = Icons.Outlined.People,
                    title = stringResource(StringKey.SETTINGS_MANAGE_PROFILES),
                    subtitle = stringResource(StringKey.SETTINGS_TAP_TO_SELECT),
                    onClick = onManageProfiles
                )
            }

            // Previously unreachable: the confirmation dialog existed but had
            // no way to be raised.
            item(key = "profile-delete") {
                SettingsRow(
                    icon = Icons.Outlined.Delete,
                    title = stringResource(StringKeyUIExtra.SET_DELETE_PROFILE),
                    subtitle = stringResource(StringKeyUIExtra.SET_DELETE_PROFILE_DESC),
                    tint = AppTheme.ErrorColor,
                    onClick = { pendingDelete = selectedSaved }
                )
            }
        }

        if (currentChart != null) {
            item(key = "label-export") {
                SectionLabel(title = stringResource(StringKey.SETTINGS_EXPORT))
            }
            item(key = "export") {
                ExportSetting(onExportChart = onExportChart)
            }
        }

        item(key = "label-preferences") {
            SectionLabel(title = stringResource(StringKey.SETTINGS_PREFERENCES))
        }
        item(key = "pref-language") { LanguageSetting(localizationManager = localizationManager) }
        item(key = "pref-theme") { ThemeSetting(themeManager = themeManager) }
        item(key = "pref-house") { HouseSystemSetting() }
        item(key = "pref-ayanamsa") { AyanamsaSetting() }
        item(key = "pref-node") { NodeSetting() }
        item(key = "pref-dasha-year") { DashaYearBasisSetting() }
        item(key = "pref-ashtamangala") { AshtamangalaModeSetting() }
        item(key = "pref-outer") { OuterPlanetModeSetting() }

        item(key = "label-about") {
            SectionLabel(title = stringResource(StringKey.SETTINGS_ABOUT))
        }
        item(key = "about-app") {
            SettingsRow(
                icon = Icons.Outlined.Info,
                title = stringResource(StringKey.SETTINGS_ABOUT_APP),
                subtitle = stringResource(StringKey.SETTINGS_VERSION, SettingsTokens.VersionName),
                onClick = onNavigateToAbout
            )
        }
        item(key = "about-engine") { CalculationEngineCard() }
        item(key = "about-card") { AboutCard() }
    }

    val doomed = pendingDelete
    if (doomed != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = AppTheme.CardBackground,
            titleContentColor = AppTheme.TextPrimary,
            textContentColor = AppTheme.TextSecondary,
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            title = {
                Text(
                    text = stringResource(StringKey.DIALOG_DELETE_PROFILE),
                    fontFamily = CormorantGaramondFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = NeoVedicFontSizes.S22,
                    lineHeight = NeoVedicFontSizes.S28,
                    color = AppTheme.TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(StringKey.DIALOG_DELETE_CONFIRM, doomed.name),
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S14,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = AppTheme.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProfile(doomed.id)
                        pendingDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(StringKey.BTN_DELETE),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = NeoVedicFontSizes.S14,
                        color = AppTheme.ErrorColor
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(
                        text = stringResource(StringKey.BTN_CANCEL),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = NeoVedicFontSizes.S14,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        )
    }
}

private object SettingsTokens {
    val IconSize = 40.dp
    val IconGlyph = 20.dp
    val IconGap = 14.dp
    val RowPadding = 14.dp
    val Chevron = 22.dp
    val BottomInset = 100.dp
    const val VersionName = "1.0.0"
}

/**
 * The square tinted glyph that opens every row. It is the one fixed-size box
 * on the screen; everything to the right of it grows with its text.
 */
@Composable
private fun SettingsGlyph(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(SettingsTokens.IconSize)
            .clip(RoundedCornerShape(NeoVedicTokens.ElementCornerRadius))
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(SettingsTokens.IconGlyph)
        )
    }
}

/**
 * A plain navigational row.
 *
 * The version it replaces clamped the title to one line and the subtitle to
 * two, both ellipsised. "Manage profiles" is two words in English and five in
 * Nepali, and the descriptions are full sentences — so both are left to wrap.
 */
@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.AccentPrimary,
    onClick: (() -> Unit)? = null
) {
    KitCard(
        modifier = modifier,
        onClick = onClick,
        padding = SettingsTokens.RowPadding
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            SettingsGlyph(icon = icon, tint = tint)
            Spacer(modifier = Modifier.width(SettingsTokens.IconGap))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
            ) {
                Text(
                    text = title,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = NeoVedicFontSizes.S16,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = subtitle,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S19,
                    color = AppTheme.TextMuted
                )
            }
            if (onClick != null) {
                Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = AppTheme.TextSubtle,
                    modifier = Modifier
                        .padding(top = ScreenSpacing.HairGap)
                        .size(SettingsTokens.Chevron)
                )
            }
        }
    }
}

/**
 * The shared shell for everything that opens: the export list and all eight
 * preference pickers.
 */
@Composable
private fun SettingsExpandableCard(
    icon: ImageVector,
    title: String,
    description: String,
    valueLabel: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    KitCard(padding = SettingsTokens.RowPadding) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle),
            verticalAlignment = Alignment.Top
        ) {
            SettingsGlyph(icon = icon, tint = AppTheme.AccentPrimary)
            Spacer(modifier = Modifier.width(SettingsTokens.IconGap))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
            ) {
                Text(
                    text = title,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = NeoVedicFontSizes.S16,
                    lineHeight = NeoVedicFontSizes.S22,
                    color = AppTheme.TextPrimary
                )
                Text(
                    text = description,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S19,
                    color = AppTheme.TextMuted
                )
                if (valueLabel != null) {
                    // The selected value gets its own line. Squeezed onto the
                    // title row it was the first thing to wrap badly.
                    Text(
                        text = valueLabel,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = NeoVedicFontSizes.S14,
                        lineHeight = NeoVedicFontSizes.S20,
                        color = AppTheme.AccentPrimary,
                        modifier = Modifier.padding(top = ScreenSpacing.HairGap)
                    )
                }
            }
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier
                    .padding(top = ScreenSpacing.HairGap)
                    .size(SettingsTokens.Chevron)
            )
        }
        KitExpandable(expanded = expanded) {
            KitInnerDivider()
            content()
        }
    }
}

/** One selectable option inside a [SettingsChoiceCard]. */
private data class SettingsOption<T>(
    val value: T,
    val label: String,
    val detail: String? = null,
    val icon: ImageVector? = null
)

@Composable
private fun SettingsOptionRow(
    label: String,
    detail: String?,
    selected: Boolean,
    icon: ImageVector?,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = AppTheme.AccentPrimary,
                unselectedColor = AppTheme.TextSubtle
            )
        )
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) AppTheme.AccentPrimary else AppTheme.TextMuted,
                modifier = Modifier.size(SettingsTokens.IconGlyph)
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = NeoVedicFontSizes.S15,
                lineHeight = NeoVedicFontSizes.S21,
                color = if (selected) AppTheme.TextPrimary else AppTheme.TextSecondary
            )
            if (detail != null) {
                Text(
                    text = detail,
                    fontFamily = SpaceGroteskFamily,
                    fontSize = NeoVedicFontSizes.S13,
                    lineHeight = NeoVedicFontSizes.S19,
                    color = AppTheme.TextMuted
                )
            }
        }
    }
}

/**
 * One card, eight uses. Everything that used to be copied per preference —
 * the header, the expander state, the divider, the radio list — lives here.
 */
@Composable
private fun <T> SettingsChoiceCard(
    icon: ImageVector,
    title: String,
    description: String,
    options: List<SettingsOption<T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SettingsExpandableCard(
        icon = icon,
        title = title,
        description = description,
        valueLabel = options.firstOrNull { it.value == selected }?.label,
        expanded = expanded,
        onToggle = { expanded = !expanded }
    ) {
        options.forEach { option ->
            SettingsOptionRow(
                label = option.label,
                detail = option.detail,
                selected = option.value == selected,
                icon = option.icon,
                onSelect = {
                    onSelect(option.value)
                    expanded = false
                }
            )
        }
    }
}

/**
 * Up to two initials for the avatar.
 *
 * The old version split on a single space and took the first character of the
 * first two fragments, so a double space produced a blank disc. It also
 * upper-cased, which does nothing in Devanagari; that is kept only because it
 * is harmless, and an empty result now falls back to a person glyph instead
 * of an empty circle.
 */
private fun settingsInitials(name: String): String =
    name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull() }
        .joinToString("")
        .uppercase()

/**
 * The active profile.
 *
 * The card this replaces put the name, the birth date and the location each
 * on one ellipsised line, then set ascendant, moon sign and nakshatra as
 * three `SpaceEvenly` columns — which is exactly the shape that breaks: the
 * nakshatra was `.take(8)`-ed to stop it colliding with its neighbours, so
 * "Uttara Bhadrapada" reached the user as "Uttara B". Nothing is truncated
 * now; the six facts are stacked label-left, value-right and each is free to
 * take a second line.
 */
@Composable
private fun CurrentProfileCard(chart: VedicChart) {
    val language = LocalLanguage.current
    val name = chart.birthData.name.trim()
    val initials = settingsInitials(name)
    val dash = stringResource(StringKey.LABEL_DASH)
    val moon = chart.planetPositions.find { it.planet == Planet.MOON }

    KitCard {
        KitCardHeader(
            title = if (name.isEmpty()) stringResource(StringKey.SETTINGS_NO_PROFILE) else name,
            meta = stringResource(StringKeyUIExtra.SET_PROFILE_HEADING),
            badge = {
                if (initials.isEmpty()) {
                    KitIconBadge(icon = Icons.Outlined.Person, color = AppTheme.AccentPrimary)
                } else {
                    KitBadge(text = initials, color = AppTheme.AccentPrimary)
                }
            }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKeyUIExtra.SET_BORN),
            value = chart.birthData.dateTime.formatLocalized(DateFormat.FULL, includeTime = true)
        )
        KitDataRow(
            label = stringResource(StringKeyUIExtra.SET_PLACE),
            value = chart.birthData.location.ifBlank { dash }
        )
        KitInnerDivider()
        KitDataRow(
            label = stringResource(StringKey.CHART_ASCENDANT),
            value = ZodiacSign.fromLongitude(chart.ascendant).getLocalizedName(language)
        )
        KitDataRow(
            label = stringResource(StringKey.CHART_MOON_SIGN),
            value = moon?.sign?.getLocalizedName(language) ?: dash
        )
        KitDataRow(
            label = stringResource(StringKey.CHART_NAKSHATRA),
            value = moon?.nakshatra?.getLocalizedName(language) ?: dash
        )
    }
}

@Composable
private fun EmptyProfileCard(onManageProfiles: () -> Unit) {
    KitCard(onClick = onManageProfiles) {
        KitCardHeader(
            title = stringResource(StringKey.SETTINGS_NO_PROFILE),
            meta = stringResource(StringKey.SETTINGS_TAP_TO_SELECT),
            badge = {
                KitIconBadge(icon = Icons.Outlined.PersonAdd, color = AppTheme.TextMuted)
            }
        )
    }
}

@Composable
private fun ExportSetting(onExportChart: (ExportFormat) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    SettingsExpandableCard(
        icon = Icons.Outlined.Share,
        title = stringResource(StringKey.SETTINGS_EXPORT),
        description = stringResource(StringKeyUIExtra.SET_EXPORT_DESC),
        valueLabel = null,
        expanded = expanded,
        onToggle = { expanded = !expanded }
    ) {
        ExportFormat.entries.forEach { format ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onExportChart(format)
                        expanded = false
                    },
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = format.icon,
                    contentDescription = null,
                    tint = AppTheme.TextSecondary,
                    modifier = Modifier
                        .padding(top = ScreenSpacing.HairGap)
                        .size(SettingsTokens.IconGlyph)
                )
                Spacer(modifier = Modifier.width(ScreenSpacing.RowGap))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(ScreenSpacing.HairGap)
                ) {
                    Text(
                        text = stringResource(format.titleKey),
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = NeoVedicFontSizes.S15,
                        lineHeight = NeoVedicFontSizes.S21,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(format.descriptionKey),
                        fontFamily = SpaceGroteskFamily,
                        fontSize = NeoVedicFontSizes.S13,
                        lineHeight = NeoVedicFontSizes.S19,
                        color = AppTheme.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageSetting(localizationManager: LocalizationManager?) {
    val currentLanguage by localizationManager?.language?.collectAsState()
        ?: remember { mutableStateOf(Language.DEFAULT) }

    SettingsChoiceCard(
        icon = Icons.Outlined.Language,
        title = stringResource(StringKey.SETTINGS_LANGUAGE),
        description = stringResource(StringKeyUIExtra.SET_LANGUAGE_DESC),
        options = Language.entries.map { entry ->
            SettingsOption(
                value = entry,
                label = entry.nativeName,
                detail = entry.englishName
            )
        },
        selected = currentLanguage,
        onSelect = { localizationManager?.setLanguage(it) }
    )
}

private fun themeIcon(mode: ThemeMode): ImageVector = when (mode) {
    ThemeMode.LIGHT -> Icons.Outlined.LightMode
    ThemeMode.DARK -> Icons.Outlined.DarkMode
    ThemeMode.SYSTEM -> Icons.Outlined.Brightness6
}

@Composable
private fun ThemeSetting(themeManager: ThemeManager) {
    val language = LocalLanguage.current
    val currentTheme by themeManager.themeMode.collectAsState()

    // The old subtitle read `currentTheme.displayName` — the raw English enum
    // label, shown unchanged in the Nepali build.
    SettingsChoiceCard(
        icon = themeIcon(currentTheme),
        title = stringResource(StringKey.SETTINGS_THEME),
        description = stringResource(StringKeyUIExtra.SET_THEME_DESC),
        options = ThemeMode.entries.map { mode ->
            SettingsOption(
                value = mode,
                label = mode.getLocalizedName(language),
                detail = mode.getLocalizedDescription(language),
                icon = themeIcon(mode)
            )
        },
        selected = currentTheme,
        onSelect = { themeManager.setThemeMode(it) }
    )
}

@Composable
private fun HouseSystemSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val language = LocalLanguage.current
    val selectedSystem by astroSettings.houseSystem.collectAsState()

    SettingsChoiceCard(
        icon = Icons.Outlined.GridView,
        title = stringResource(StringKey.SETTINGS_HOUSE_SYSTEM),
        description = stringResource(StringKeyUIExtra.SET_HOUSE_SYSTEM_DESC),
        options = HouseSystem.entries.map { system ->
            SettingsOption(value = system, label = system.getLocalizedName(language))
        },
        selected = selectedSystem,
        onSelect = { astroSettings.setHouseSystem(it) }
    )
}

@Composable
private fun AyanamsaSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val selectedAyanamsa by astroSettings.ayanamsa.collectAsState()
    val offered = listOf(
        Ayanamsa.LAHIRI,
        Ayanamsa.RAMAN,
        Ayanamsa.KRISHNAMURTI,
        Ayanamsa.TRUE_CHITRAPAKSHA
    )

    SettingsChoiceCard(
        icon = Icons.Outlined.Tune,
        title = stringResource(StringKey.SETTINGS_AYANAMSA),
        description = stringResource(StringKeyUIExtra.SET_AYANAMSA_DESC),
        options = offered.map { option ->
            SettingsOption(value = option, label = stringResource(option.toStringKey()))
        },
        selected = selectedAyanamsa,
        onSelect = { astroSettings.setAyanamsa(it) }
    )
}

private fun Ayanamsa.toStringKey(): StringKey {
    return when (this) {
        Ayanamsa.LAHIRI -> StringKey.AYANAMSA_LAHIRI
        Ayanamsa.RAMAN -> StringKey.AYANAMSA_RAMAN
        Ayanamsa.KRISHNAMURTI -> StringKey.AYANAMSA_KRISHNAMURTI
        Ayanamsa.TRUE_CHITRAPAKSHA -> StringKey.AYANAMSA_TRUE_CHITRAPAKSHA
        Ayanamsa.FAGAN_BRADLEY,
        Ayanamsa.YUKTESHWAR,
        Ayanamsa.JN_BHASIN,
        Ayanamsa.SAYANA -> StringKey.AYANAMSA_LAHIRI
    }
}

@Composable
private fun NodeSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val currentNodeMode by astroSettings.nodeMode.collectAsState()

    SettingsChoiceCard(
        icon = Icons.Outlined.Hub,
        title = stringResource(StringKey.SETTINGS_NODE_CALCULATION),
        description = stringResource(StringKeyUIExtra.SET_NODE_DESC),
        options = NodeCalculationMode.entries.map { mode ->
            SettingsOption(
                value = mode,
                label = stringResource(
                    if (mode == NodeCalculationMode.TRUE) {
                        StringKey.SETTINGS_NODE_TRUE
                    } else {
                        StringKey.SETTINGS_NODE_MEAN
                    }
                )
            )
        },
        selected = currentNodeMode,
        onSelect = { astroSettings.setNodeMode(it) }
    )
}

@Composable
private fun DashaYearBasisSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val currentBasis by astroSettings.dashaYearBasis.collectAsState()
    val offered = listOf(
        DashaYearBasis.SAVANA_360 to StringKey.SETTINGS_DASHA_YEAR_SAVANA,
        DashaYearBasis.TROPICAL_365_24219 to StringKey.SETTINGS_DASHA_YEAR_TROPICAL
    )

    SettingsChoiceCard(
        icon = Icons.Outlined.Schedule,
        title = stringResource(StringKey.SETTINGS_DASHA_YEAR_BASIS),
        description = stringResource(StringKeyUIExtra.SET_DASHA_YEAR_DESC),
        options = offered.map { (basis, key) ->
            SettingsOption(value = basis, label = stringResource(key))
        },
        selected = currentBasis,
        onSelect = { astroSettings.setDashaYearBasis(it) }
    )
}

@Composable
private fun AshtamangalaModeSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val currentMode by astroSettings.ashtamangalaMode.collectAsState()
    val offered = listOf(
        AshtamangalaMode.DETERMINISTIC_DAILY to StringKey.SETTINGS_ASHTAMANGALA_DETERMINISTIC,
        AshtamangalaMode.CLASSIC_RANDOM to StringKey.SETTINGS_ASHTAMANGALA_CLASSIC_RANDOM
    )

    SettingsChoiceCard(
        icon = Icons.Outlined.Animation,
        title = stringResource(StringKey.SETTINGS_ASHTAMANGALA_MODE),
        description = stringResource(StringKeyUIExtra.SET_ASHTAMANGALA_DESC),
        options = offered.map { (mode, key) ->
            SettingsOption(value = mode, label = stringResource(key))
        },
        selected = currentMode,
        onSelect = { astroSettings.setAshtamangalaMode(it) }
    )
}

@Composable
private fun OuterPlanetModeSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val currentMode by astroSettings.outerPlanetMode.collectAsState()
    val offered = listOf(
        OuterPlanetMode.CLASSICAL_ONLY to StringKey.SETTINGS_OUTER_PLANET_CLASSICAL,
        OuterPlanetMode.INCLUDE_IN_EXTENDED to StringKey.SETTINGS_OUTER_PLANET_EXTENDED
    )

    SettingsChoiceCard(
        icon = Icons.Outlined.Public,
        title = stringResource(StringKey.SETTINGS_OUTER_PLANET_MODE),
        description = stringResource(StringKeyUIExtra.SET_OUTER_PLANET_DESC),
        options = offered.map { (mode, key) ->
            SettingsOption(value = mode, label = stringResource(key))
        },
        selected = currentMode,
        onSelect = { astroSettings.setOuterPlanetMode(it) }
    )
}

/**
 * What the old "Calculation Engine" row should always have been.
 *
 * It was a card with a chevron whose click handler held nothing but an empty
 * comment — a tap target that did nothing at all. The information it was
 * meant to lead to is short enough to simply show.
 */
@Composable
private fun CalculationEngineCard() {
    KitCard {
        KitCardHeader(
            title = stringResource(StringKey.SETTINGS_CALC_ENGINE),
            meta = stringResource(StringKey.SETTINGS_CALC_ENGINE_DESC),
            badge = {
                KitIconBadge(icon = Icons.Outlined.Science, color = AppTheme.AccentTeal)
            }
        )
        KitNote(
            text = stringResource(StringKeyUIExtra.SET_ENGINE_NOTE),
            icon = Icons.Outlined.Shield
        )
    }
}

@Composable
private fun AboutCard() {
    KitCard {
        Text(
            text = stringResource(StringKeyUIExtra.SET_APP_NAME),
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = NeoVedicFontSizes.S26,
            lineHeight = NeoVedicFontSizes.S32,
            color = AppTheme.TextPrimary
        )
        Text(
            text = stringResource(StringKey.SETTINGS_APP_TAGLINE),
            fontFamily = SpaceGroteskFamily,
            fontSize = NeoVedicFontSizes.S14,
            lineHeight = NeoVedicFontSizes.S20,
            color = AppTheme.AccentPrimary
        )
        KitInnerDivider()
        KitBody(text = stringResource(StringKey.SETTINGS_APP_DESC))
        ChipFlowRow {
            FeatureBadge(text = stringResource(StringKey.SETTINGS_LAHIRI))
            FeatureBadge(text = stringResource(StringKey.SETTINGS_PLACIDUS))
        }
    }
}

@Composable
private fun FeatureBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(NeoVedicTokens.ChipCornerRadius))
            .background(AppTheme.ChipBackground)
            .padding(
                horizontal = NeoVedicTokens.PillHorizontalPadding,
                vertical = ScreenSpacing.HairGap
            )
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Medium,
            fontSize = NeoVedicFontSizes.S12,
            lineHeight = NeoVedicFontSizes.S18,
            color = AppTheme.TextSecondary
        )
    }
}

/**
 * Export formats supported by JyotishSakha.
 *
 * Referenced by `Navigation.kt` and `MainScreen.kt`; the name, the package and
 * the five entries are part of that contract and are left exactly as they were.
 */
enum class ExportFormat(
    val titleKey: StringKey,
    val descriptionKey: StringKey,
    val icon: ImageVector
) {
    PDF(StringKey.SETTINGS_EXPORT_PDF, StringKey.SETTINGS_EXPORT_PDF_DESC, Icons.Outlined.PictureAsPdf),
    IMAGE(StringKey.SETTINGS_EXPORT_IMAGE, StringKey.SETTINGS_EXPORT_IMAGE_DESC, Icons.Outlined.Image),
    JSON(StringKey.SETTINGS_EXPORT_JSON, StringKey.SETTINGS_EXPORT_JSON_DESC, Icons.Outlined.Code),
    CSV(StringKey.SETTINGS_EXPORT_CSV, StringKey.SETTINGS_EXPORT_CSV_DESC, Icons.Outlined.TableChart),
    TEXT(StringKey.SETTINGS_EXPORT_TEXT, StringKey.SETTINGS_EXPORT_TEXT_DESC, Icons.Outlined.Description);

    fun getLocalizedTitle(language: Language): String = StringResources.get(titleKey, language)
    fun getLocalizedDescription(language: Language): String = StringResources.get(descriptionKey, language)
}
