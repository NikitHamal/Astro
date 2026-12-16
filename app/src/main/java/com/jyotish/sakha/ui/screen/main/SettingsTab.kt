package com.jyotish.sakha.ui.screen.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyBackup
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.getLocalizedDescription
import com.jyotish.sakha.core.common.getLocalizedName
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
import com.jyotish.sakha.ui.components.common.KitGroup
import com.jyotish.sakha.ui.components.common.KitIconBadge
import com.jyotish.sakha.ui.components.common.KitInnerDivider
import com.jyotish.sakha.ui.components.common.KitNote
import com.jyotish.sakha.ui.components.common.ScreenSpacing
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.pressableCard
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale

/**
 * Settings — profile, export, preferences, about.
 *
 * Redesigned by hand. The screen it replaces carried eight near-identical
 * hundred-line expander blocks that differed only in their icon, their title
 * and the enum they wrote to. All eight now go through one
 * `SettingsChoiceRow`, and all eight sit in a single grouped list: one border
 * instead of eight, one line per preference instead of four, and the noun and
 * its current value on the same baseline where they can be read together.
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
 * Every setting also has a one-line description — the part a reader actually
 * needs for `Ayanamsa` or `Dasha year basis`. It is inside the disclosure
 * rather than on the closed row: it is only wanted at the moment of choosing,
 * and on the closed row it was eight sentences of prose stacked between the
 * reader and the setting they came for.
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
    onNavigateToAbout: () -> Unit,
    onBackupRestored: () -> Unit = {}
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

        // Everything that acts on the selected profile, including export,
        // sits in this one group. Export had a section heading and a card of
        // its own for a single row — a title, a rule and a container to say
        // one word — and it is a profile action like the rest of them.
        item(key = "profile-actions") {
            KitGroup {
                val hasChart = currentChart != null && selectedChartId != null
                if (hasChart) {
                    SettingsNavRow(
                        first = true,
                        icon = Icons.Outlined.Edit,
                        title = stringResource(StringKey.SETTINGS_EDIT_PROFILE),
                        onClick = { onEditProfile(selectedChartId!!) }
                    )
                }
                SettingsNavRow(
                    first = !hasChart,
                    icon = Icons.Outlined.People,
                    title = stringResource(StringKey.SETTINGS_MANAGE_PROFILES),
                    onClick = onManageProfiles
                )
                if (currentChart != null) {
                    ExportSetting(onExportChart = onExportChart)
                }
                if (selectedSaved != null) {
                    // Previously unreachable: the confirmation dialog existed
                    // but had no way to be raised. Last in the group, because
                    // the one row you cannot undo should not sit above the
                    // ones you reach for daily.
                    SettingsNavRow(
                        icon = Icons.Outlined.Delete,
                        title = stringResource(StringKeyUIExtra.SET_DELETE_PROFILE),
                        tint = AppTheme.ErrorColor,
                        onClick = { pendingDelete = selectedSaved }
                    )
                }
            }
        }

        item(key = "label-backup") {
            SectionLabel(title = stringResource(StringKeyBackup.BACKUP_SECTION_TITLE))
        }

        item(key = "backup-restore") {
            BackupRestoreSection(onBackupRestored = onBackupRestored)
        }

        item(key = "label-preferences") {
            SectionLabel(title = stringResource(StringKey.SETTINGS_PREFERENCES))
        }

        // All eight preferences in one list. They were eight separate bordered
        // cards, each three lines tall, which is eight card edges and about six
        // screens of scrolling to change one setting.
        item(key = "preferences") {
            KitGroup {
                LanguageSetting(localizationManager = localizationManager, first = true)
                ThemeSetting(themeManager = themeManager)
                HouseSystemSetting()
                AyanamsaSetting()
                NodeSetting()
                DashaYearBasisSetting()
                AshtamangalaModeSetting()
                OuterPlanetModeSetting()
            }
        }

        item(key = "label-about") {
            SectionLabel(title = stringResource(StringKey.SETTINGS_ABOUT))
        }
        item(key = "about-app") {
            KitGroup {
                SettingsNavRow(
                    first = true,
                    icon = Icons.Outlined.Info,
                    title = stringResource(StringKey.SETTINGS_ABOUT_APP),
                    value = SettingsTokens.VersionName,
                    onClick = onNavigateToAbout
                )
            }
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
            shape = RoundedCornerShape(JyotishTokens.CardCornerRadius),
            title = {
                Text(
                    text = stringResource(StringKey.DIALOG_DELETE_PROFILE),
                    style = JyotishTypeScale.SectionTitle,
                    color = AppTheme.TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(StringKey.DIALOG_DELETE_CONFIRM, doomed.name),
                    style = JyotishTypeScale.DataValue,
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
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.ErrorColor
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(
                        text = stringResource(StringKey.BTN_CANCEL),
                        style = JyotishTypeScale.RowTitle,
                        color = AppTheme.TextSecondary
                    )
                }
            }
        )
    }
}

private object SettingsTokens {
    val IconGlyph = JyotishTokens.IconRow
    val IconGap = JyotishTokens.SpaceMD
    val RowPadding = JyotishTokens.SpaceLG
    val RowPaddingVertical = JyotishTokens.SpaceSM + 2.dp
    val OptionPaddingVertical = JyotishTokens.SpaceXS + 1.dp
    val Chevron = JyotishTokens.IconRow
    val Check = JyotishTokens.IconCard
    /** The most a current value may take before the title starts to suffer. */
    val ValueMaxWidth = 150.dp
    val BottomInset = 100.dp
    const val VersionName = "1.0.0"
}

/**
 * Settings rows, all three of them, share one line.
 *
 * The version these replace gave every setting a card of its own: a 40dp
 * tinted glyph box, a 17sp title, a sentence of description and the selected
 * value on a fourth line, inside its own border. Eight preferences built that
 * way is eight borders and roughly a hundred points of vertical space each to
 * say "Language — English".
 *
 * A settings screen is a list of nouns and their current values, and a list is
 * the shape it should be: one group, one hairline between rows, the noun on
 * the left and its value on the right. The description is the one thing worth
 * keeping and the one thing nobody reads until they are already deciding — so
 * it moves inside the disclosure, where it sits above the options it explains.
 */
@Composable
private fun SettingsRowFrame(
    first: Boolean,
    onClick: (() -> Unit)?,
    content: @Composable RowScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!first) {
            KitInnerDivider()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.pressableCard(indication = null, onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .padding(
                    horizontal = SettingsTokens.RowPadding,
                    vertical = SettingsTokens.RowPaddingVertical
                ),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * The leading icon, bare.
 *
 * It used to sit in a 40dp tinted rounded square, which on a list of eight
 * rows drew eight coloured chips down the left margin and made the icon the
 * loudest thing in a row whose subject is its title. The tint survives where
 * it carries meaning — the delete row is still red.
 */
@Composable
private fun SettingsGlyph(
    icon: ImageVector,
    tint: Color
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(SettingsTokens.IconGlyph)
    )
}

/** A row that goes somewhere. */
@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    first: Boolean = false,
    value: String? = null,
    tint: Color = AppTheme.TextSecondary
) {
    SettingsRowFrame(first = first, onClick = onClick) {
        SettingsGlyph(icon = icon, tint = tint)
        Spacer(modifier = Modifier.width(SettingsTokens.IconGap))
        Text(
            modifier = modifier.weight(1f),
            text = title,
            style = JyotishTypeScale.RowTitle,
            color = if (tint == AppTheme.ErrorColor) tint else AppTheme.TextPrimary
        )
        if (value != null) {
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Text(
                text = value,
                style = JyotishTypeScale.Meta,
                color = AppTheme.TextMuted
            )
        }
        Spacer(modifier = Modifier.width(ScreenSpacing.HairGap))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = AppTheme.TextSubtle,
            modifier = Modifier.size(SettingsTokens.Chevron)
        )
    }
}

/**
 * A row that opens. The shared shell for the export list and all eight pickers.
 *
 * The current value is the second half of the row, not a line of its own: on a
 * settings list the value is what the reader came to check, and it belongs on
 * the same baseline as the thing it is the value of. It takes at most half the
 * width, so a long ayanamsa name shortens rather than shoving the title.
 */
@Composable
private fun SettingsDisclosureRow(
    icon: ImageVector,
    title: String,
    description: String,
    valueLabel: String?,
    expanded: Boolean,
    onToggle: () -> Unit,
    first: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsRowFrame(first = first, onClick = onToggle) {
            SettingsGlyph(icon = icon, tint = AppTheme.TextSecondary)
            Spacer(modifier = Modifier.width(SettingsTokens.IconGap))
            Text(
                modifier = Modifier.weight(1f),
                text = title,
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (valueLabel != null) {
                Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
                // No weight. A weighted value splits the row down the middle
                // and both halves then lose: the title wraps to two lines *and*
                // the value still ellipsizes. Unweighted, the value asks for
                // exactly what it needs and the title keeps the rest.
                Text(
                    modifier = Modifier.widthIn(max = SettingsTokens.ValueMaxWidth),
                    text = valueLabel,
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.AccentPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }
            Spacer(modifier = Modifier.width(ScreenSpacing.HairGap))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = AppTheme.TextSubtle,
                modifier = Modifier.size(SettingsTokens.Chevron)
            )
        }
        KitExpandable(expanded = expanded) {
            Column(
                modifier = Modifier.padding(
                    start = SettingsTokens.RowPadding,
                    end = SettingsTokens.RowPadding,
                    bottom = SettingsTokens.RowPaddingVertical
                )
            ) {
                Text(
                    text = description,
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
                Spacer(modifier = Modifier.height(ScreenSpacing.TightGap))
                content()
            }
        }
    }
}

/** One selectable option inside a [SettingsChoiceRow]. */
private data class SettingsOption<T>(
    val value: T,
    val label: String,
    val detail: String? = null,
    val icon: ImageVector? = null,
    /**
     * What the collapsed row shows. An option list can afford "Classical only
     * (default)" because it has the full width of the card; the row cannot,
     * and it was ellipsizing to "Classical only (de…" while pushing "Outer
     * Planet Policy" onto two lines. Where a short form exists the row uses
     * it and the list keeps the descriptive one.
     */
    val shortLabel: String? = null
)

/**
 * One option.
 *
 * A Material radio button reserves a 48dp touch target of its own, so a list of
 * four options was taller than the card that contained it. The row is the touch
 * target instead, and the selection is a tick — the same mark this app uses
 * everywhere else for "this one".
 */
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
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect
            )
            .padding(vertical = SettingsTokens.OptionPaddingVertical),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) AppTheme.AccentPrimary else AppTheme.TextMuted,
                modifier = Modifier.size(SettingsTokens.Check)
            )
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = JyotishTypeScale.DataValue,
                color = if (selected) AppTheme.TextPrimary else AppTheme.TextSecondary
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextMuted
                )
            }
        }
        if (selected) {
            Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = AppTheme.AccentPrimary,
                modifier = Modifier.size(SettingsTokens.Check)
            )
        }
    }
}

/**
 * One row, eight uses. Everything that used to be copied per preference — the
 * header, the expander state, the divider, the option list — lives here.
 */
@Composable
private fun <T> SettingsChoiceRow(
    icon: ImageVector,
    title: String,
    description: String,
    options: List<SettingsOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    first: Boolean = false
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SettingsDisclosureRow(
        icon = icon,
        title = title,
        description = description,
        valueLabel = options.firstOrNull { it.value == selected }?.let { it.shortLabel ?: it.label },
        expanded = expanded,
        onToggle = { expanded = !expanded },
        first = first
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
            value = chart.birthData.location.ifBlank { dash },
            // A place name is a sentence, not a figure. Ranged right it sets
            // ragged-left over three lines and reads as a mistake.
            valueAlign = TextAlign.Start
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

    SettingsDisclosureRow(
        icon = Icons.Outlined.Share,
        title = stringResource(StringKey.SETTINGS_EXPORT),
        description = stringResource(StringKeyUIExtra.SET_EXPORT_DESC),
        valueLabel = null,
        expanded = expanded,
        onToggle = { expanded = !expanded },
        first = true
    ) {
        ExportFormat.entries.forEach { format ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onExportChart(format)
                        expanded = false
                    }
                    .padding(vertical = SettingsTokens.OptionPaddingVertical),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = format.icon,
                    contentDescription = null,
                    tint = AppTheme.TextSecondary,
                    modifier = Modifier.size(SettingsTokens.Check)
                )
                Spacer(modifier = Modifier.width(ScreenSpacing.TightGap))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(format.titleKey),
                        style = JyotishTypeScale.DataValue,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(format.descriptionKey),
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageSetting(localizationManager: LocalizationManager?, first: Boolean = false) {
    val currentLanguage by localizationManager?.language?.collectAsState()
        ?: remember { mutableStateOf(Language.DEFAULT) }

    SettingsChoiceRow(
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
        onSelect = { localizationManager?.setLanguage(it) },
        first = first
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
    SettingsChoiceRow(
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

    SettingsChoiceRow(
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

    SettingsChoiceRow(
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

    SettingsChoiceRow(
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
        Triple(DashaYearBasis.SAVANA_360, StringKey.SETTINGS_DASHA_YEAR_SAVANA, StringKey.SETTINGS_SHORT_SAVANA),
        Triple(DashaYearBasis.TROPICAL_365_24219, StringKey.SETTINGS_DASHA_YEAR_TROPICAL, StringKey.SETTINGS_SHORT_TROPICAL)
    )

    SettingsChoiceRow(
        icon = Icons.Outlined.Schedule,
        title = stringResource(StringKey.SETTINGS_DASHA_YEAR_BASIS),
        description = stringResource(StringKeyUIExtra.SET_DASHA_YEAR_DESC),
        options = offered.map { (basis, key, short) ->
            SettingsOption(
                value = basis,
                label = stringResource(key),
                shortLabel = stringResource(short)
            )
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
        Triple(AshtamangalaMode.DETERMINISTIC_DAILY, StringKey.SETTINGS_ASHTAMANGALA_DETERMINISTIC, StringKey.SETTINGS_SHORT_DETERMINISTIC),
        Triple(AshtamangalaMode.CLASSIC_RANDOM, StringKey.SETTINGS_ASHTAMANGALA_CLASSIC_RANDOM, StringKey.SETTINGS_SHORT_CLASSIC_RANDOM)
    )

    SettingsChoiceRow(
        icon = Icons.Outlined.Animation,
        title = stringResource(StringKey.SETTINGS_ASHTAMANGALA_MODE),
        description = stringResource(StringKeyUIExtra.SET_ASHTAMANGALA_DESC),
        options = offered.map { (mode, key, short) ->
            SettingsOption(
                value = mode,
                label = stringResource(key),
                shortLabel = stringResource(short)
            )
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
        Triple(OuterPlanetMode.CLASSICAL_ONLY, StringKey.SETTINGS_OUTER_PLANET_CLASSICAL, StringKey.SETTINGS_SHORT_CLASSICAL_ONLY),
        Triple(OuterPlanetMode.INCLUDE_IN_EXTENDED, StringKey.SETTINGS_OUTER_PLANET_EXTENDED, StringKey.SETTINGS_SHORT_EXTENDED)
    )

    SettingsChoiceRow(
        icon = Icons.Outlined.Public,
        title = stringResource(StringKey.SETTINGS_OUTER_PLANET_MODE),
        description = stringResource(StringKeyUIExtra.SET_OUTER_PLANET_DESC),
        options = offered.map { (mode, key, short) ->
            SettingsOption(
                value = mode,
                label = stringResource(key),
                shortLabel = stringResource(short)
            )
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
            style = JyotishTypeScale.SectionTitleEmphasized,
            color = AppTheme.TextPrimary
        )
        Text(
            text = stringResource(StringKey.SETTINGS_APP_TAGLINE),
            style = JyotishTypeScale.DataValue,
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
            .clip(RoundedCornerShape(JyotishTokens.ChipCornerRadius))
            .background(AppTheme.ChipBackground)
            .padding(
                horizontal = JyotishTokens.PillHorizontalPadding,
                vertical = ScreenSpacing.HairGap
            )
    ) {
        Text(
            text = text,
            style = JyotishTypeScale.Meta,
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
