package com.jyotish.sakha.ui.screen.main

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.common.DateSystem
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalDateSystem
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.data.localization.LocalLocalizationManager
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.preferences.AshtamangalaMode
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.DashaYearBasis
import com.jyotish.sakha.data.preferences.NodeCalculationMode
import com.jyotish.sakha.data.preferences.OuterPlanetMode
import com.jyotish.sakha.data.preferences.ThemeManager
import com.jyotish.sakha.data.preferences.ThemeMode
import com.jyotish.sakha.data.repository.SavedChart
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.components.common.NeoVedicCard

/**
 * Settings Tab - App Settings & Profile Management
 *
 * Provides access to:
 * - Profile management (edit, delete)
 * - Export options
 * - App preferences
 * - About section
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
    val language = LocalLanguage.current
    val localizationManager = LocalLocalizationManager.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var chartToDelete by remember { mutableStateOf<SavedChart?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // Profile Section
        item {
            SettingsSectionHeader(titleKey = StringKey.SETTINGS_PROFILE)
        }

        item {
            currentChart?.let { chart ->
                CurrentProfileCard(chart = chart)
            } ?: run {
                EmptyProfileCard(onManageProfiles = onManageProfiles)
            }
        }

        item {
            if (currentChart != null && selectedChartId != null) {
                SettingsItem(
                    icon = Icons.Outlined.Edit,
                    titleKey = StringKey.SETTINGS_EDIT_PROFILE,
                    subtitleKey = StringKey.SETTINGS_EDIT_PROFILE_DESC,
                    onClick = { onEditProfile(selectedChartId) }
                )
            } else {
                SettingsItem(
                    icon = Icons.Outlined.People,
                    titleKey = StringKey.SETTINGS_MANAGE_PROFILES,
                    subtitleKey = StringKey.SETTINGS_NO_PROFILE,
                    onClick = onManageProfiles
                )
            }
        }

        // Export Section
        if (currentChart != null) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsSectionHeader(titleKey = StringKey.SETTINGS_EXPORT)
            }

            item {
                ExportSetting(onExportChart = onExportChart)
            }
        }

        // Preferences Section
        item {
            Spacer(modifier = Modifier.height(8.dp))
            SettingsSectionHeader(titleKey = StringKey.SETTINGS_PREFERENCES)
        }

        item {
            LanguageSetting(localizationManager = localizationManager)
        }

        item {
            ThemeSetting(themeManager = themeManager)
        }

        // Note: Date system selector removed - it now automatically follows language
        // English → AD, Nepali → BS

        item {
            HouseSystemSetting()
        }

        item {
            AyanamsaSetting()
        }

        item {
            NodeSetting()
        }

        item {
            DashaYearBasisSetting()
        }

        item {
            AshtamangalaModeSetting()
        }

        item {
            OuterPlanetModeSetting()
        }

        // About Section
        item {
            Spacer(modifier = Modifier.height(8.dp))
            SettingsSectionHeader(titleKey = StringKey.SETTINGS_ABOUT)
        }

        item {
            SettingsItem(
                icon = Icons.Outlined.Info,
                titleKey = StringKey.SETTINGS_ABOUT_APP,
                subtitleKey = StringKey.SETTINGS_VERSION,
                subtitleArgs = arrayOf("1.0.0"),
                onClick = onNavigateToAbout
            )
        }

        item {
            SettingsItem(
                icon = Icons.Outlined.Science,
                titleKey = StringKey.SETTINGS_CALC_ENGINE,
                subtitleKey = StringKey.SETTINGS_CALC_ENGINE_DESC,
                onClick = { /* Show calculation info */ }
            )
        }

        item {
            AboutCard()
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteDialog && chartToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = AppTheme.CardBackground,
            titleContentColor = AppTheme.TextPrimary,
            textContentColor = AppTheme.TextSecondary,
            title = {
                Text(
                    stringResource(StringKey.DIALOG_DELETE_PROFILE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Text(stringResource(StringKey.DIALOG_DELETE_CONFIRM, chartToDelete?.name ?: ""))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        chartToDelete?.let { onDeleteProfile(it.id) }
                        showDeleteDialog = false
                        chartToDelete = null
                    }
                ) {
                    Text(stringResource(StringKey.BTN_DELETE), color = AppTheme.ErrorColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(StringKey.BTN_CANCEL), color = AppTheme.AccentPrimary)
                }
            }
        )
    }
}

private object SettingsDesignTokens {
    val CardShape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius)
    val IconShape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
}

@Composable
private fun SettingsSectionHeader(titleKey: StringKey) {
    val language = LocalLanguage.current
    Text(
        text = if (language == com.jyotish.sakha.core.common.Language.NEPALI) {
            stringResource(titleKey)
        } else {
            stringResource(titleKey).uppercase()
        },
        style = MaterialTheme.typography.labelLarge,
        fontFamily = if (language == com.jyotish.sakha.core.common.Language.NEPALI) {
            PoppinsFontFamily
        } else {
            SpaceGroteskFamily
        },
        fontWeight = FontWeight.SemiBold,
        color = AppTheme.TextMuted,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        maxLines = 1,
        softWrap = false
    )
}

@Composable
private fun CurrentProfileCard(
    chart: VedicChart
) {
    val language = LocalLanguage.current
    val dateSystem = LocalDateSystem.current

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Profile avatar
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(AppTheme.AccentPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chart.birthData.name
                            .split(" ")
                            .take(2)
                            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                            .joinToString(""),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.AccentPrimary
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chart.birthData.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    // Display date based on selected date system
                    val dateDisplay = if (dateSystem == DateSystem.BS) {
                        com.jyotish.sakha.core.common.BikramSambatConverter.toBS(chart.birthData.dateTime.toLocalDate())
                            ?.format(language) ?: chart.birthData.dateTime.toLocalDate().toString()
                    } else {
                        chart.birthData.dateTime.toLocalDate().toString()
                    }
                    Text(
                        text = dateDisplay,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = chart.birthData.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(color = AppTheme.DividerColor)

            Spacer(modifier = Modifier.height(12.dp))

            // Chart details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ChartDetailItem(
                    labelKey = StringKey.CHART_ASCENDANT,
                    value = com.jyotish.sakha.core.model.ZodiacSign.fromLongitude(chart.ascendant).getLocalizedName(language)
                )
                ChartDetailItem(
                    labelKey = StringKey.CHART_MOON_SIGN,
                    value = chart.planetPositions.find { it.planet == com.jyotish.sakha.core.model.Planet.MOON }?.sign?.getLocalizedName(language)
                        ?: stringResource(StringKey.LABEL_DASH)
                )
                ChartDetailItem(
                    labelKey = StringKey.CHART_NAKSHATRA,
                    value = chart.planetPositions.find { it.planet == com.jyotish.sakha.core.model.Planet.MOON }?.nakshatra?.getLocalizedName(language)?.take(8)
                        ?: stringResource(StringKey.LABEL_DASH)
                )
            }
        }
    }
}

@Composable
private fun ChartDetailItem(
    labelKey: StringKey,
    value: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = AppTheme.TextPrimary
        )
        Text(
            text = stringResource(labelKey),
            style = MaterialTheme.typography.labelSmall,
            color = AppTheme.TextMuted
        )
    }
}

@Composable
private fun EmptyProfileCard(onManageProfiles: () -> Unit) {
    NeoVedicCard(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { onManageProfiles() }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.PersonAdd,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(StringKey.SETTINGS_NO_PROFILE),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(StringKey.SETTINGS_TAP_TO_SELECT),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    titleKey: StringKey,
    subtitleKey: StringKey,
    onClick: () -> Unit,
    subtitleArgs: Array<Any>? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val title = stringResource(titleKey)
    val subtitle = if (subtitleArgs != null) {
        stringResource(subtitleKey, *subtitleArgs)
    } else {
        stringResource(subtitleKey)
    }

    NeoVedicCard(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(SettingsDesignTokens.IconShape)
                    .background(AppTheme.ChipBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            trailing?.invoke() ?: Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun ExportSetting(onExportChart: (ExportFormat) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_EXPORT),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                ExportFormat.entries.forEach { format ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onExportChart(format)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = format.icon,
                            contentDescription = null,
                            tint = AppTheme.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(format.titleKey),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppTheme.TextPrimary
                            )
                            Text(
                                text = stringResource(format.descriptionKey),
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HouseSystemSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val language = LocalLanguage.current
    val selectedSystem by astroSettings.houseSystem.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GridView,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_HOUSE_SYSTEM),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = selectedSystem.getLocalizedName(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.AccentPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                HouseSystem.entries.forEach { system ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                astroSettings.setHouseSystem(system)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = system == selectedSystem,
                            onClick = {
                                astroSettings.setHouseSystem(system)
                                expanded = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppTheme.AccentPrimary,
                                unselectedColor = AppTheme.TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = system.getLocalizedName(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (system == selectedSystem) AppTheme.TextPrimary else AppTheme.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Language Selection Setting
 */
@Composable
private fun LanguageSetting(localizationManager: LocalizationManager?) {
    val currentLanguage by localizationManager?.language?.collectAsState() ?: remember { mutableStateOf(Language.DEFAULT) }
    var expanded by remember { mutableStateOf(false) }

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Language,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_LANGUAGE),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = currentLanguage.nativeName,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.AccentPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                Language.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                localizationManager?.setLanguage(language)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = language == currentLanguage,
                            onClick = {
                                localizationManager?.setLanguage(language)
                                expanded = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppTheme.AccentPrimary,
                                unselectedColor = AppTheme.TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = language.nativeName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (language == currentLanguage) AppTheme.TextPrimary else AppTheme.TextSecondary
                            )
                            Text(
                                text = language.englishName,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Theme Selection Setting
 */
@Composable
private fun ThemeSetting(themeManager: ThemeManager) {
    val currentTheme by themeManager.themeMode.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    val themeModes = listOf(
        ThemeMode.LIGHT to Triple(Icons.Outlined.LightMode, StringKey.THEME_LIGHT, StringKey.THEME_LIGHT_DESC),
        ThemeMode.DARK to Triple(Icons.Outlined.DarkMode, StringKey.THEME_DARK, StringKey.THEME_DARK_DESC),
        ThemeMode.SYSTEM to Triple(Icons.Outlined.Brightness6, StringKey.THEME_SYSTEM, StringKey.THEME_SYSTEM_DESC)
    )

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    val icon = when (currentTheme) {
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                        ThemeMode.SYSTEM -> Icons.Outlined.Brightness6
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_THEME),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = currentTheme.displayName, // This should eventually be localized too if ThemeMode doesn't support it yet
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.AccentPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                themeModes.forEach { (mode, info) ->
                    val (icon, nameKey, descKey) = info
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                themeManager.setThemeMode(mode)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentTheme,
                            onClick = {
                                themeManager.setThemeMode(mode)
                                expanded = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppTheme.AccentPrimary,
                                unselectedColor = AppTheme.TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (mode == currentTheme) AppTheme.AccentPrimary else AppTheme.TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(nameKey),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (mode == currentTheme) AppTheme.TextPrimary else AppTheme.TextSecondary
                            )
                            Text(
                                text = stringResource(descKey),
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AyanamsaSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val ayanamsaOptions = listOf(
        Ayanamsa.LAHIRI,
        Ayanamsa.RAMAN,
        Ayanamsa.KRISHNAMURTI,
        Ayanamsa.TRUE_CHITRAPAKSHA
    )
    val selectedAyanamsa by astroSettings.ayanamsa.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_AYANAMSA),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(selectedAyanamsa.toStringKey()),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.AccentPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                ayanamsaOptions.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                astroSettings.setAyanamsa(option)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selectedAyanamsa,
                            onClick = {
                                astroSettings.setAyanamsa(option)
                                expanded = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppTheme.AccentPrimary,
                                unselectedColor = AppTheme.TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(option.toStringKey()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (option == selectedAyanamsa) AppTheme.TextPrimary else AppTheme.TextSecondary
                        )
                    }
                }
            }
        }
    }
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
    var expanded by remember { mutableStateOf(false) }

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Animation,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_NODE_CALCULATION),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = if (currentNodeMode == NodeCalculationMode.TRUE) 
                            stringResource(StringKey.SETTINGS_NODE_TRUE) 
                        else stringResource(StringKey.SETTINGS_NODE_MEAN),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.AccentPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                NodeCalculationMode.entries.forEach { mode ->
                    val nameKey = if (mode == NodeCalculationMode.TRUE) 
                        StringKey.SETTINGS_NODE_TRUE else StringKey.SETTINGS_NODE_MEAN
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                astroSettings.setNodeMode(mode)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentNodeMode,
                            onClick = {
                                astroSettings.setNodeMode(mode)
                                expanded = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppTheme.AccentPrimary,
                                unselectedColor = AppTheme.TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(nameKey),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (mode == currentNodeMode) AppTheme.TextPrimary else AppTheme.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashaYearBasisSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val currentBasis by astroSettings.dashaYearBasis.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    val options = listOf(
        DashaYearBasis.SAVANA_360 to StringKey.SETTINGS_DASHA_YEAR_SAVANA,
        DashaYearBasis.TROPICAL_365_24219 to StringKey.SETTINGS_DASHA_YEAR_TROPICAL
    )

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_DASHA_YEAR_BASIS),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(
                            if (currentBasis == DashaYearBasis.TROPICAL_365_24219) {
                                StringKey.SETTINGS_DASHA_YEAR_TROPICAL
                            } else {
                                StringKey.SETTINGS_DASHA_YEAR_SAVANA
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.AccentPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                options.forEach { (basis, nameKey) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                astroSettings.setDashaYearBasis(basis)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = basis == currentBasis,
                            onClick = {
                                astroSettings.setDashaYearBasis(basis)
                                expanded = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppTheme.AccentPrimary,
                                unselectedColor = AppTheme.TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(nameKey),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (basis == currentBasis) AppTheme.TextPrimary else AppTheme.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AshtamangalaModeSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val currentMode by astroSettings.ashtamangalaMode.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    val options = listOf(
        AshtamangalaMode.DETERMINISTIC_DAILY to StringKey.SETTINGS_ASHTAMANGALA_DETERMINISTIC,
        AshtamangalaMode.CLASSIC_RANDOM to StringKey.SETTINGS_ASHTAMANGALA_CLASSIC_RANDOM
    )

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Animation,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_ASHTAMANGALA_MODE),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(
                            if (currentMode == AshtamangalaMode.CLASSIC_RANDOM) {
                                StringKey.SETTINGS_ASHTAMANGALA_CLASSIC_RANDOM
                            } else {
                                StringKey.SETTINGS_ASHTAMANGALA_DETERMINISTIC
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.AccentPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                options.forEach { (mode, nameKey) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                astroSettings.setAshtamangalaMode(mode)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentMode,
                            onClick = {
                                astroSettings.setAshtamangalaMode(mode)
                                expanded = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppTheme.AccentPrimary,
                                unselectedColor = AppTheme.TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(nameKey),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (mode == currentMode) AppTheme.TextPrimary else AppTheme.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OuterPlanetModeSetting() {
    val context = LocalContext.current
    val astroSettings = remember { AstrologySettingsManager.getInstance(context) }
    val currentMode by astroSettings.outerPlanetMode.collectAsState()
    var expanded by remember { mutableStateOf(false) }

    val options = listOf(
        OuterPlanetMode.CLASSICAL_ONLY to StringKey.SETTINGS_OUTER_PLANET_CLASSICAL,
        OuterPlanetMode.INCLUDE_IN_EXTENDED to StringKey.SETTINGS_OUTER_PLANET_EXTENDED
    )

    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(SettingsDesignTokens.IconShape)
                        .background(AppTheme.ChipBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        tint = AppTheme.AccentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringKey.SETTINGS_OUTER_PLANET_MODE),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = AppTheme.TextPrimary
                    )
                    Text(
                        text = stringResource(
                            if (currentMode == OuterPlanetMode.INCLUDE_IN_EXTENDED) {
                                StringKey.SETTINGS_OUTER_PLANET_EXTENDED
                            } else {
                                StringKey.SETTINGS_OUTER_PLANET_CLASSICAL
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.AccentPrimary
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppTheme.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = AppTheme.DividerColor)

                options.forEach { (mode, nameKey) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                astroSettings.setOuterPlanetMode(mode)
                                expanded = false
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentMode,
                            onClick = {
                                astroSettings.setOuterPlanetMode(mode)
                                expanded = false
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppTheme.AccentPrimary,
                                unselectedColor = AppTheme.TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(nameKey),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (mode == currentMode) AppTheme.TextPrimary else AppTheme.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutCard() {
    NeoVedicCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "JyotishSakha",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = AppTheme.AccentPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(StringKey.SETTINGS_APP_TAGLINE),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.TextSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(StringKey.SETTINGS_APP_DESC),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.TextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FeatureBadge(textKey = StringKey.SETTINGS_LAHIRI)
                FeatureBadge(textKey = StringKey.SETTINGS_PLACIDUS)
            }
        }
    }
}

@Composable
private fun FeatureBadge(textKey: StringKey) {
    Box(
        modifier = Modifier
            .clip(SettingsDesignTokens.IconShape)
            .background(AppTheme.ChipBackground)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(textKey),
            style = MaterialTheme.typography.labelSmall,
            color = AppTheme.TextMuted
        )
    }
}


/**
 * Export formats supported by JyotishSakha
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




