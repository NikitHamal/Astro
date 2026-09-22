package com.jyotish.sakha.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyUICommon
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.util.TimezoneSanitizer
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

import com.jyotish.sakha.ui.theme.LocalAppThemeColors
import com.jyotish.sakha.ui.theme.AppThemeColors
import com.jyotish.sakha.ui.components.common.NeoVedicCard
import com.jyotish.sakha.ui.theme.NeoVedicTokens

/**
 * Production-grade Searchable Timezone Selector Dialog
 *
 * Features:
 * - Fast lazy loading with virtualized list
 * - Real-time search/filter as you type
 * - Common timezones at the top for quick access
 * - Shows current time in each timezone
 * - UTC offset display
 * - Keyboard support with proper focus management
 * - Smooth animations
 * - Memory efficient with derived state
 */

/**
 * Data class representing a timezone with computed metadata
 */
private data class TimezoneInfo(
    val id: String,
    val city: String,
    val region: String,
    val utcOffset: String,
    val currentTime: String,
    val offsetMinutes: Int,
    val searchableText: String,
    val isCommon: Boolean = false
)

/**
 * Precomputed common timezone IDs for quick access
 * These are prioritized and shown at the top when no search query
 */
private val COMMON_TIMEZONES = setOf(
    "Asia/Kathmandu",    // Nepal
    "Asia/Kolkata",       // India
    "Asia/Dubai",         // UAE
    "Asia/Singapore",     // Singapore
    "Asia/Tokyo",         // Japan
    "Asia/Shanghai",      // China
    "Asia/Hong_Kong",     // Hong Kong
    "Europe/London",      // UK
    "Europe/Paris",       // France
    "Europe/Berlin",      // Germany
    "Europe/Moscow",      // Russia
    "America/New_York",   // US East
    "America/Los_Angeles", // US West
    "America/Chicago",    // US Central
    "America/Denver",     // US Mountain
    "America/Toronto",    // Canada
    "Australia/Sydney",   // Australia
    "Pacific/Auckland",   // New Zealand
    "UTC"                 // UTC
)

@Composable
fun TimezonePickerDialog(
    selectedTimezone: String,
    onDismiss: () -> Unit,
    onTimezoneSelected: (String) -> Unit
) {
    val language = LocalLanguage.current
    val searchFocusRequester = remember { FocusRequester() }

    var searchQuery by remember { mutableStateOf("") }

    // Pre-compute all timezones with metadata (only once)
    val allTimezones = remember {
        val now = ZonedDateTime.now()
        val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        TimeZone.getAvailableIDs()
            .filter { id ->
                id.contains("/") &&
                        !id.startsWith("Etc/") &&
                        !id.startsWith("SystemV/") &&
                        !id.contains("GMT") &&
                        !id.startsWith("US/") &&
                        !id.startsWith("Canada/")
            }
            .mapNotNull { id ->
                try {
                    val zoneId = ZoneId.of(id)
                    val zonedTime = now.withZoneSameInstant(zoneId)
                    val offset = zonedTime.offset
                    val totalSeconds = offset.totalSeconds
                    val hours = totalSeconds / 3600
                    val minutes = kotlin.math.abs((totalSeconds % 3600) / 60)

                    val utcOffset = if (minutes == 0) {
                        "UTC${if (hours >= 0) "+" else ""}$hours"
                    } else {
                        "UTC${if (hours >= 0) "+" else ""}$hours:${minutes.toString().padStart(2, '0')}"
                    }

                    val parts = id.split("/")
                    val city = parts.lastOrNull()?.replace("_", " ") ?: id
                    val region = parts.dropLast(1).joinToString("/")

                    TimezoneInfo(
                        id = id,
                        city = city,
                        region = region,
                        utcOffset = utcOffset,
                        currentTime = zonedTime.format(timeFormatter),
                        offsetMinutes = totalSeconds / 60,
                        searchableText = "$id $city $region $utcOffset".lowercase(Locale.ROOT),
                        isCommon = id in COMMON_TIMEZONES
                    )
                } catch (e: Exception) {
                    null
                }
            }
            .sortedWith(compareBy({ !it.isCommon }, { it.offsetMinutes }, { it.city }))
    }

    // Filter timezones based on search query (computed lazily)
    val filteredTimezones by remember(searchQuery, allTimezones) {
        derivedStateOf {
            if (searchQuery.isBlank()) {
                allTimezones
            } else {
                val query = searchQuery.lowercase(Locale.ROOT).trim()
                allTimezones.filter { tz ->
                    tz.searchableText.contains(query)
                }
            }
        }
    }

    // Find selected timezone in the list for scroll position
    val selectedIndex = remember(selectedTimezone, filteredTimezones) {
        filteredTimezones.indexOfFirst { it.id == selectedTimezone }.coerceAtLeast(0)
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = selectedIndex.coerceAtMost((filteredTimezones.size - 1).coerceAtLeast(0))
    )

    val colors = LocalAppThemeColors.current

    // Auto-focus search field
    LaunchedEffect(Unit) {
        searchFocusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 600.dp)
                .imePadding(),
            shape = RoundedCornerShape(NeoVedicTokens.CardCornerRadius),
            color = colors.CardBackground,
            border = BorderStroke(NeoVedicTokens.BorderWidth, colors.BorderColor)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header
                TimezoneDialogHeader(
                    colors = colors,
                    onDismiss = onDismiss
                )

                HorizontalDivider(color = colors.BorderColor)

                // Search Field
                TimezoneSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    focusRequester = searchFocusRequester,
                    onClear = { searchQuery = "" },
                    colors = colors
                )

                HorizontalDivider(color = colors.BorderColor)

                // Results count
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = NeoVedicTokens.SectionHorizontalPadding,
                            vertical = NeoVedicTokens.SpaceXS
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        modifier = Modifier.weight(1f, fill = false),
                        text = if (language == Language.NEPALI) {
                                    stringResource(StringKeyUIExtra.TIMEZONES_COUNT_FMT, com.jyotish.sakha.core.common.BikramSambatConverter.toNepaliNumerals(filteredTimezones.size))
                        } else {
                                    stringResource(StringKeyUIExtra.TIMEZONES_COUNT_FMT, filteredTimezones.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.TextSecondary
                    )

                    if (searchQuery.isNotBlank()) {
                        TextButton(
                            onClick = { searchQuery = "" }
                        ) {
                            Text(
                                text = stringResource(StringKey.LOCATION_CLEAR),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.AccentPrimary
                            )
                        }
                    }
                }

                // Timezone List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    // Common timezones section (when no search)
                    if (searchQuery.isBlank()) {
                        item {
                            Text(
                                text = stringResource(StringKeyUICommon.COMMON_TIMEZONES),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.AccentPrimary,
                                modifier = Modifier.padding(
                                    horizontal = NeoVedicTokens.SectionHorizontalPadding,
                                    vertical = NeoVedicTokens.SpaceXS
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    itemsIndexed(
                        items = filteredTimezones,
                        key = { _, item -> item.id }
                    ) { index, timezone ->
                        TimezoneItem(
                            timezone = timezone,
                            isSelected = timezone.id == selectedTimezone,
                            colors = colors,
                            onClick = {
                                onTimezoneSelected(timezone.id)
                                onDismiss()
                            }
                        )

                        // Add section header when transitioning from common to all
                        if (searchQuery.isBlank() && timezone.isCommon) {
                            val nextTimezone = filteredTimezones.getOrNull(index + 1)
                            if (nextTimezone != null && !nextTimezone.isCommon) {
                                Text(
                                    text = stringResource(StringKeyUICommon.ALL_TIMEZONES),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.AccentPrimary,
                                    modifier = Modifier.padding(
                                        horizontal = NeoVedicTokens.SectionHorizontalPadding,
                                        vertical = NeoVedicTokens.SpaceSM
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Empty state
                    if (filteredTimezones.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = colors.TextSecondary,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(StringKeyUICommon.NO_TIMEZONES_FOUND),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimezoneDialogHeader(
    colors: AppThemeColors,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(NeoVedicTokens.ScreenPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f, fill = false), 
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                tint = colors.AccentPrimary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(StringKeyUICommon.SELECT_TIMEZONE),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.TextPrimary
            )
        }

        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(StringKey.BTN_CLOSE),
                tint = colors.TextSecondary
            )
        }
    }
}

@Composable
private fun TimezoneSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onClear: () -> Unit,
    colors: AppThemeColors
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = NeoVedicTokens.SectionHorizontalPadding,
                vertical = NeoVedicTokens.SpaceSM
            )
            .background(
                color = colors.ChipBackground,
                shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius)
            )
            .padding(
                horizontal = NeoVedicTokens.SectionHorizontalPadding,
                vertical = NeoVedicTokens.SpaceSM
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = colors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(NeoVedicTokens.SpaceSM))

        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            textStyle = TextStyle(
                color = colors.TextPrimary,
                fontSize = com.jyotish.sakha.ui.theme.NeoVedicFontSizes.S16
            ),
            singleLine = true,
            cursorBrush = SolidColor(colors.AccentPrimary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { /* Already filtering as you type */ }),
            decorationBox = { innerTextField ->
                Box {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(StringKeyUICommon.SEARCH_TIMEZONE),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.TextSecondary
                        )
                    }
                    innerTextField()
                }
            }
        )

        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(StringKeyUICommon.CLEAR_SEARCH),
                    tint = colors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TimezoneItem(
    timezone: TimezoneInfo,
    isSelected: Boolean,
    colors: AppThemeColors,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = NeoVedicTokens.SpaceXS,
                vertical = NeoVedicTokens.SpaceXXS
            ),
        color = if (isSelected) colors.ChipBackground else Color.Transparent,
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
        border = if (isSelected) {
            BorderStroke(NeoVedicTokens.ThinBorderWidth, colors.AccentPrimary.copy(alpha = 0.35f))
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = NeoVedicTokens.SectionHorizontalPadding,
                    vertical = NeoVedicTokens.SpaceSM
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timezone.city,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) colors.AccentPrimary else colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timezone.region,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (timezone.region.isNotEmpty()) {
                        Text(
                                text = stringResource(StringKeyUIExtra.BULLET_SPACE),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.TextSecondary
                        )
                    }
                    Text(
                        text = timezone.utcOffset,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.TextSecondary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Current time in this timezone
                Text(
                    text = timezone.currentTime,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.AccentPrimary
                )

                if (isSelected) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = colors.AccentPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact Timezone Selector Field (for use in forms)
 *
 * A tappable field that opens the timezone picker dialog
 */
@Composable
fun TimezoneSelector(
    selectedTimezone: String,
    onTimezoneSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var showDialog by remember { mutableStateOf(false) }

    // Get timezone display info
    val timezoneInfo = remember(selectedTimezone) {
        val now = ZonedDateTime.now()
        val zoneId = TimezoneSanitizer.resolveZoneId(selectedTimezone)
        val zonedTime = now.withZoneSameInstant(zoneId)
        val offset = zonedTime.offset
        val totalSeconds = offset.totalSeconds
        val hours = totalSeconds / 3600
        val minutes = kotlin.math.abs((totalSeconds % 3600) / 60)

        val utcOffset = if (minutes == 0) {
            "UTC${if (hours >= 0) "+" else ""}$hours"
        } else {
            "UTC${if (hours >= 0) "+" else ""}$hours:${minutes.toString().padStart(2, '0')}"
        }

        val displayId = zoneId.id
        val city = displayId.split("/").lastOrNull()?.replace("_", " ") ?: displayId
        "$city ($utcOffset)"
    }

    val colors = LocalAppThemeColors.current

    NeoVedicCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { showDialog = true },
        backgroundColor = colors.ChipBackground
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NeoVedicTokens.ScreenPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = colors.AccentPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(NeoVedicTokens.SpaceSM))
                Column {
                    Text(
                        text = stringResource(StringKey.INPUT_TIMEZONE),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.TextSecondary
                    )
                    Text(
                        text = timezoneInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (enabled) colors.TextPrimary else colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(StringKeyUICommon.CHANGE_TIMEZONE),
                tint = colors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }

    if (showDialog) {
        TimezonePickerDialog(
            selectedTimezone = selectedTimezone,
            onDismiss = { showDialog = false },
            onTimezoneSelected = { timezone ->
                onTimezoneSelected(timezone)
                showDialog = false
            }
        )
    }
}

