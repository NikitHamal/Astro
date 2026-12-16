package com.jyotish.sakha.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jyotish.sakha.ui.theme.displayCaps
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.common.DateSystem
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.data.localization.LocalDateSystem
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyUIExtra
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.data.repository.SavedChart
import com.jyotish.sakha.ui.components.CitySearchSheet
import com.jyotish.sakha.ui.components.CosmicBSDatePicker
import com.jyotish.sakha.ui.components.CosmicDatePicker
import com.jyotish.sakha.ui.components.CosmicTimePicker
import com.jyotish.sakha.ui.components.TimezoneSelector
import com.jyotish.sakha.ui.viewmodel.ChartUiState
import com.jyotish.sakha.ui.viewmodel.ChartViewModel
import com.jyotish.sakha.util.TimezoneSanitizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.jyotish.sakha.ui.theme.LocalAppThemeColors
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.components.common.JyotishTextField
import com.jyotish.sakha.ui.components.common.JyotishButton
import com.jyotish.sakha.ui.components.common.SectionLabel
import com.jyotish.sakha.ui.components.common.rememberPressShape
import com.jyotish.sakha.ui.components.common.rememberSelectionShape
import com.jyotish.sakha.ui.components.common.EyebrowLabel
import com.jyotish.sakha.ui.components.common.SentenceField
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.caps
import androidx.compose.material3.ExperimentalMaterial3Api
import com.jyotish.sakha.ui.theme.emphasized

private val chartInputDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
private val chartInputTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartInputScreen(
    viewModel: ChartViewModel,
    editChartId: Long? = null,
    onNavigateBack: () -> Unit,
    onChartCalculated: () -> Unit
) {
    // Determine if we're in edit mode
    val isEditMode = editChartId != null

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedCharts: List<SavedChart> = if (isEditMode) {
        viewModel.savedCharts.collectAsStateWithLifecycle().value
    } else {
        emptyList()
    }
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val language = LocalLanguage.current
    val dateSystem = LocalDateSystem.current
    val colors = LocalAppThemeColors.current

    // Find the chart to edit (if in edit mode)
    val chartToEdit = remember(editChartId, savedCharts) {
        editChartId?.let { id -> savedCharts.find { it.id == id } }
    }

    var name by rememberSaveable { mutableStateOf("") }
    var selectedGender by rememberSaveable { mutableStateOf(Gender.OTHER) }
    var locationLabel by rememberSaveable { mutableStateOf("") }
    var selectedDateMillis by rememberSaveable {
        mutableStateOf(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
    }
    var selectedHour by rememberSaveable { mutableStateOf(10) }
    var selectedMinute by rememberSaveable { mutableStateOf(0) }
    var latitude by rememberSaveable { mutableStateOf("") }
    var longitude by rememberSaveable { mutableStateOf("") }
    var selectedTimezone by rememberSaveable { mutableStateOf(ZoneId.systemDefault().id) }
    var pendingTimezoneJob by remember { mutableStateOf<Job?>(null) }
    var isSubmittingChart by remember { mutableStateOf(false) }
    var lastAutoResolvedCoordKey by rememberSaveable { mutableStateOf<String?>(null) }

    // Track if we've initialized from edit data (to prevent re-initialization)
    var hasInitializedFromEdit by rememberSaveable { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showBSDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showCitySearchSheet by remember { mutableStateOf(false) }
    // Allow users to select which date picker to use (independent of global setting)
    var useBSPicker by remember { mutableStateOf(dateSystem == DateSystem.BS) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var errorKey by remember { mutableStateOf<StringKey?>(null) }
    var chartCalculationInitiated by remember { mutableStateOf(false) }
    // Guard to prevent duplicate saves - set to true after saveChart is called
    var chartSaveRequested by remember { mutableStateOf(false) }

    val selectedDate = remember(selectedDateMillis) {
        java.time.Instant.ofEpochMilli(selectedDateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }
    val selectedTime = remember(selectedHour, selectedMinute) {
        LocalTime.of(selectedHour, selectedMinute)
    }

    val latitudeFocusRequester = remember { FocusRequester() }
    val longitudeFocusRequester = remember { FocusRequester() }

    // Pre-populate fields when editing an existing chart
    LaunchedEffect(chartToEdit) {
        if (chartToEdit != null && !hasInitializedFromEdit) {
            name = chartToEdit.name
            selectedGender = chartToEdit.gender
            locationLabel = chartToEdit.location
            selectedDateMillis = chartToEdit.dateTime.toLocalDate()
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            selectedHour = chartToEdit.dateTime.hour
            selectedMinute = chartToEdit.dateTime.minute
            latitude = String.format(java.util.Locale.US, "%.6f", chartToEdit.latitude)
            longitude = String.format(java.util.Locale.US, "%.6f", chartToEdit.longitude)
            selectedTimezone = chartToEdit.timezone
            lastAutoResolvedCoordKey = String.format(
                java.util.Locale.US,
                "%.4f|%.4f",
                chartToEdit.latitude,
                chartToEdit.longitude
            )
            hasInitializedFromEdit = true
        }
    }

    // Automatically resolve IANA timezone locally when valid coordinates are entered or pasted
    LaunchedEffect(latitude, longitude) {
        val parsedLat = parseCoordinate(latitude)
        val parsedLon = parseCoordinate(longitude)
        if (parsedLat != null && parsedLon != null &&
            parsedLat in -90.0..90.0 && parsedLon in -180.0..180.0
        ) {
            val coordKey = String.format(java.util.Locale.US, "%.4f|%.4f", parsedLat, parsedLon)
            if (coordKey != lastAutoResolvedCoordKey) {
                pendingTimezoneJob?.cancel()
                pendingTimezoneJob = scope.launch {
                    delay(150)
                    val resolved = viewModel.resolveTimezone(parsedLat, parsedLon)
                    selectedTimezone = normalizeTimezoneForStorage(resolved.timezoneId)
                    lastAutoResolvedCoordKey = coordKey
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!isEditMode) {
            viewModel.resetState()
        }
    }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is ChartUiState.Success -> {
                // Only save if calculation was initiated from this screen and save hasn't been requested yet
                if (chartCalculationInitiated && !chartSaveRequested) {
                    if (isEditMode) {
                        // In edit mode, calculation and update are handled in a single step in ViewModel
                        // to avoid duplicate entries and ensure atomic updates.
                        chartCalculationInitiated = false
                        onChartCalculated()
                    } else {
                        // For new charts, we must save the calculation result to database
                        chartSaveRequested = true
                        viewModel.saveChart(state.chart)
                    }
                }
            }
            is ChartUiState.Saved -> {
                if (chartCalculationInitiated) {
                    chartCalculationInitiated = false
                    chartSaveRequested = false
                    onChartCalculated()
                }
            }
            is ChartUiState.Error -> {
                errorMessage = state.message
                showErrorDialog = true
                chartCalculationInitiated = false
                chartSaveRequested = false
            }
            else -> {}
        }
    }

    val scrollState = rememberScrollState()
    val isCalculating = uiState is ChartUiState.Calculating

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.ScreenBackground)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            // The header carries its own margins and its own hairline, so the
            // form is padded inside it rather than around it — otherwise the
            // back button sits 40dp from the edge and the rule stops short.
            JyotishPageHeader(
                title = if (isEditMode) stringResource(StringKey.INPUT_EDIT_CHART) else stringResource(StringKey.INPUT_NEW_CHART),
                onBack = onNavigateBack
            )

            Column(
                modifier = Modifier.padding(
                    start = JyotishTokens.ScreenPadding,
                    end = JyotishTokens.ScreenPadding,
                    top = JyotishTokens.SpaceXL,
                    bottom = 40.dp
                )
            ) {
                IdentitySection(
                    name = name,
                    onNameChange = { name = it },
                    selectedGender = selectedGender,
                    onGenderChange = { selectedGender = it },
                    onFocusNext = { focusManager.clearFocus() }
                )

                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXL))

                BirthplaceField(
                    value = locationLabel,
                    onClick = {
                        focusManager.clearFocus()
                        showCitySearchSheet = true
                    }
                )

                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXL))

                DateTimeSection(
                    selectedDate = selectedDate,
                    selectedTime = selectedTime,
                    selectedTimezone = selectedTimezone,
                    useBSPicker = useBSPicker,
                    language = language,
                    onShowDatePicker = {
                        if (useBSPicker) {
                            showBSDatePicker = true
                        } else {
                            showDatePicker = true
                        }
                    },
                    onShowTimePicker = { showTimePicker = true },
                    onTimezoneSelected = { picked ->
                        pendingTimezoneJob?.cancel()
                        pendingTimezoneJob = null
                        selectedTimezone = picked
                    },
                    onToggleDateSystem = { useBSPicker = !useBSPicker }
                )

                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXL))

                CoordinatesSection(
                    latitude = latitude,
                    longitude = longitude,
                    onLatitudeChange = { latitude = it },
                    onLongitudeChange = { longitude = it },
                    latitudeFocusRequester = latitudeFocusRequester,
                    longitudeFocusRequester = longitudeFocusRequester,
                    onDone = { focusManager.clearFocus() }
                )

                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXL))

                // Extract localized string outside the lambda (stringResource is @Composable)
                val unknownText = stringResource(StringKeyMatch.MISC_UNKNOWN)

                JyotishButton(
                    text = if (isEditMode) stringResource(StringKey.BTN_UPDATE_SAVE) else stringResource(StringKey.BTN_GENERATE_SAVE),
                    isLoading = isCalculating || isSubmittingChart,
                    enabled = !isCalculating && !isSubmittingChart,
                    icon = Icons.Outlined.PlayArrow,
                    onClick = {
                        scope.launch {
                            isSubmittingChart = true
                            try {
                                pendingTimezoneJob?.join()
                                val normalizedTimezone = normalizeTimezoneForStorage(selectedTimezone)

                                if (isEditMode && chartToEdit != null) {
                                    val currentLat = parseCoordinate(latitude)
                                    val currentLon = parseCoordinate(longitude)
                                    val candidateBirthData = BirthData(
                                        name = name.ifBlank { unknownText },
                                        dateTime = LocalDateTime.of(selectedDate, selectedTime),
                                        latitude = currentLat ?: chartToEdit.latitude,
                                        longitude = currentLon ?: chartToEdit.longitude,
                                        timezone = normalizedTimezone,
                                        location = locationLabel.ifBlank { unknownText },
                                        gender = selectedGender
                                    )

                                    if (isSameAsExistingChartInput(candidateBirthData, chartToEdit)) {
                                        chartCalculationInitiated = false
                                        chartSaveRequested = false
                                        onChartCalculated()
                                        return@launch
                                    }
                                }

                                // Use comprehensive validation for all birth data fields
                                val validationKey = validateBirthDataInput(
                                    name = name,
                                    latitude = latitude,
                                    longitude = longitude,
                                    selectedDate = selectedDate,
                                    locationLabel = locationLabel,
                                    timezone = normalizedTimezone
                                )
                                if (validationKey != null) {
                                    errorKey = validationKey
                                    showErrorDialog = true
                                    return@launch
                                }

                                // Use parseCoordinate to handle degree symbols and other formats
                                val lat = parseCoordinate(latitude) ?: return@launch
                                val lon = parseCoordinate(longitude) ?: return@launch
                                val dateTime = LocalDateTime.of(selectedDate, selectedTime)

                                val birthData = BirthData(
                                    name = name.ifBlank { unknownText },
                                    dateTime = dateTime,
                                    latitude = lat,
                                    longitude = lon,
                                    timezone = normalizedTimezone,
                                    location = locationLabel.ifBlank { unknownText },
                                    gender = selectedGender
                                )

                                chartCalculationInitiated = true
                                if (isEditMode && editChartId != null) {
                                    // Update existing chart
                                    viewModel.calculateChartForUpdate(birthData, editChartId)
                                } else {
                                    // Create new chart
                                    viewModel.calculateChart(birthData)
                                }
                            } finally {
                                isSubmittingChart = false
                            }
                        }
                    }
                )
            }
        }
    }

    // The three pickers below are the ones onboarding uses. A person entering
    // a birth date is nearly always reaching years back, and the Material grid
    // pages a month at a time — the wheel spins a year in one flick, and it is
    // the only one of the two that can show a Bikram Sambat calendar at all.
    if (showDatePicker) {
        ChartPickerSheet(
            title = stringResource(StringKey.INPUT_SELECT_DATE),
            onDismiss = { showDatePicker = false }
        ) {
            CosmicDatePicker(
                date = selectedDate,
                onDateChange = { picked ->
                    selectedDateMillis = picked
                        .atStartOfDay(ZoneId.systemDefault())
                        .toInstant()
                        .toEpochMilli()
                }
            )
        }
    }

    if (showBSDatePicker) {
        val currentBSDate = remember(selectedDate) {
            BikramSambatConverter.toBS(selectedDate) ?: BikramSambatConverter.today()
        }
        ChartPickerSheet(
            title = stringResource(StringKey.INPUT_SELECT_DATE),
            onDismiss = { showBSDatePicker = false }
        ) {
            CosmicBSDatePicker(
                date = currentBSDate,
                onDateChange = { bsDate ->
                    BikramSambatConverter.toAD(bsDate)?.let { adDate ->
                        selectedDateMillis = adDate
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()
                    }
                }
            )
        }
    }

    if (showTimePicker) {
        ChartPickerSheet(
            title = stringResource(StringKey.INPUT_SELECT_TIME),
            onDismiss = { showTimePicker = false }
        ) {
            CosmicTimePicker(
                hour = if (selectedHour % 12 == 0) 12 else selectedHour % 12,
                minute = selectedMinute,
                isAm = selectedHour < 12,
                onTimeChange = { hour, minute, isAm ->
                    val onTheClock = hour % 12
                    selectedHour = if (isAm) onTheClock else onTheClock + 12
                    selectedMinute = minute
                }
            )
        }
    }

    if (showCitySearchSheet) {
        CitySearchSheet(
            onDismiss = { showCitySearchSheet = false },
            onSearch = { viewModel.searchLocation(it) },
            onSelectCity = { city, region, lat, lon, tzId ->
                locationLabel = if (region.isBlank()) city else "$city, $region"
                latitude = String.format(java.util.Locale.US, "%.6f", lat)
                longitude = String.format(java.util.Locale.US, "%.6f", lon)
                lastAutoResolvedCoordKey = String.format(java.util.Locale.US, "%.4f|%.4f", lat, lon)
                pendingTimezoneJob?.cancel()
                val sanitizedKnown = TimezoneSanitizer.resolveZoneIdOrNull(tzId)?.id
                if (sanitizedKnown != null) {
                    selectedTimezone = normalizeTimezoneForStorage(sanitizedKnown)
                    pendingTimezoneJob = null
                } else {
                    // Resolved for them, still editable below; awaited before calculation.
                    pendingTimezoneJob = scope.launch {
                        val resolved = viewModel.resolveTimezone(lat, lon)
                        selectedTimezone = normalizeTimezoneForStorage(resolved.timezoneId)
                    }
                }
                showCitySearchSheet = false
            }
        )
    }

    if (showErrorDialog) {
        AlertDialog(
            onDismissRequest = {
                val shouldReset = errorKey == null
                showErrorDialog = false
                errorKey = null
                if (shouldReset) {
                    viewModel.resetState()
                }
            },
            title = {
                Text(
                    stringResource(StringKey.ERROR_INPUT),
                    color = colors.TextPrimary,
                    style = JyotishTypeScale.RowTitle
                )
            },
            text = {
                Text(
                    errorKey?.let { stringResource(it) } ?: errorMessage,
                    color = colors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val shouldReset = errorKey == null
                    showErrorDialog = false
                    errorKey = null
                    if (shouldReset) {
                        viewModel.resetState()
                    }
                }) {
                    Text(
                        text = stringResource(StringKey.BTN_OK),
                        color = colors.AccentPrimary,
                        style = JyotishTypeScale.RowTitle
                    )
                }
            },
            containerColor = colors.CardBackground,
            shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius)
        )
    }
}

private fun normalizeTimezoneForStorage(timezone: String): String {
    return TimezoneSanitizer.normalizeTimezoneId(timezone)
}

private fun isSameAsExistingChartInput(
    candidate: BirthData,
    existing: SavedChart
): Boolean {
    val sameName = candidate.name.trim() == existing.name.trim()
    val sameDateTime = candidate.dateTime == existing.dateTime
    val sameLocation = candidate.location.trim() == existing.location.trim()
    val sameTimezone = normalizeTimezoneForStorage(candidate.timezone) ==
            normalizeTimezoneForStorage(existing.timezone)
    val sameGender = candidate.gender == existing.gender
    val sameLatitude = kotlin.math.abs(candidate.latitude - existing.latitude) < 1e-6
    val sameLongitude = kotlin.math.abs(candidate.longitude - existing.longitude) < 1e-6

    return sameName &&
            sameDateTime &&
            sameLocation &&
            sameTimezone &&
            sameGender &&
            sameLatitude &&
            sameLongitude
}

private fun parseCoordinate(value: String): Double? {
    val cleaned = value.trim()
        .replace("\u00B0", "")
        .replace("'", "")
        .replace("\"", "")
        .replace("\u2032", "")
        .replace("\u2033", "")
        .replace(",", ".")
        .trim()

    return cleaned.toDoubleOrNull()
}

@Suppress("UNUSED_PARAMETER")
private fun validateBirthDataInput(
    name: String,
    latitude: String,
    longitude: String,
    selectedDate: LocalDate,
    locationLabel: String,
    timezone: String
): StringKey? {
    if (name.length > 100) {
        return StringKey.ERROR_NAME_TOO_LONG
    }

    if (selectedDate.isAfter(LocalDate.now())) {
        return StringKey.ERROR_DATE_IN_FUTURE
    }

    if (selectedDate.year < 1800) {
        return StringKey.ERROR_DATE_TOO_OLD
    }

    val lat = parseCoordinate(latitude)
    val lon = parseCoordinate(longitude)

    if (lat == null || lon == null) {
        return StringKey.ERROR_INVALID_COORDS
    }

    if (lat < -90 || lat > 90) {
        return StringKey.ERROR_LATITUDE_RANGE
    }

    if (lon < -180 || lon > 180) {
        return StringKey.ERROR_LONGITUDE_RANGE
    }

    if (TimezoneSanitizer.resolveZoneIdOrNull(timezone) == null) {
        return StringKey.ERROR_TIMEZONE_INVALID
    }

    return null
}

@Composable
private fun IdentitySection(
    name: String,
    onNameChange: (String) -> Unit,
    selectedGender: Gender,
    onGenderChange: (Gender) -> Unit,
    onFocusNext: () -> Unit
) {
    val colors = LocalAppThemeColors.current
    val language = LocalLanguage.current
    Column {
        SectionLabel(title = stringResource(StringKey.INPUT_IDENTITY))
        Spacer(modifier = Modifier.height(12.dp))

        EyebrowLabel(text = stringResource(StringKey.INPUT_FULL_NAME))
        Spacer(modifier = Modifier.height(4.dp))
        SentenceField(
            value = name,
            onValueChange = onNameChange,
            placeholder = stringResource(StringKey.INPUT_FULL_NAME),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onFocusNext() })
        )

        Spacer(modifier = Modifier.height(16.dp))

        EyebrowLabel(text = stringResource(StringKey.INPUT_GENDER))
        Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Gender.entries.forEach { gender ->
                GenderChip(
                    text = gender.getLocalizedName(language),
                    isSelected = selectedGender == gender,
                    onClick = { onGenderChange(gender) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DateTimeSection(
    selectedDate: LocalDate,
    selectedTime: LocalTime,
    selectedTimezone: String,
    useBSPicker: Boolean,
    language: Language,
    onShowDatePicker: () -> Unit,
    onShowTimePicker: () -> Unit,
    onTimezoneSelected: (String) -> Unit,
    onToggleDateSystem: () -> Unit
) {
    // Format date based on selected picker type
    val dateDisplayText = remember(selectedDate, useBSPicker, language) {
        if (useBSPicker) {
            BikramSambatConverter.toBS(selectedDate)?.format(language)
                ?: selectedDate.format(chartInputDateFormatter)
        } else {
            selectedDate.format(chartInputDateFormatter)
        }
    }

    val selectDateText = stringResource(StringKey.INPUT_SELECT_DATE)
    val selectTimeText = stringResource(StringKey.INPUT_SELECT_TIME)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel(title = stringResource(StringKey.INPUT_DATE_TIME), modifier = Modifier.weight(1f))

            // Date System Toggle (AD / BS)
            DateSystemToggle(
                useBSPicker = useBSPicker,
                language = language,
                onToggle = onToggleDateSystem
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DateTimeChip(
                text = dateDisplayText,
                onClick = onShowDatePicker,
                modifier = Modifier.weight(1f),
                contentDescription = selectDateText
            )
            DateTimeChip(
                text = selectedTime.format(chartInputTimeFormatter),
                onClick = onShowTimePicker,
                modifier = Modifier.weight(0.7f),
                contentDescription = selectTimeText
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Use the new searchable timezone selector
        TimezoneSelector(
            selectedTimezone = selectedTimezone,
            onTimezoneSelected = onTimezoneSelected
        )
    }
}

/**
 * AD / BS segmented switch.
 *
 * Two labels in one pill, with the selected half filled. It used to be two
 * nested 16dp rectangles inside a third, which at this size read as three
 * separate controls; a single track with one moving fill reads as one control
 * with two states, which is what it is.
 */
@Composable
private fun DateSystemToggle(
    useBSPicker: Boolean,
    language: Language,
    onToggle: () -> Unit
) {
    val colors = LocalAppThemeColors.current
    val adLabel = stringResource(StringKey.LABEL_AD)
    val bsLabel = stringResource(StringKey.LABEL_BS)

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(JyotishTokens.PillCornerRadius),
        color = colors.ChipBackground,
        border = BorderStroke(JyotishTokens.HairlineWidth, colors.BorderColor)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DateSystemOption(label = adLabel, selected = !useBSPicker)
            DateSystemOption(label = bsLabel, selected = useBSPicker)
        }
    }
}

@Composable
private fun DateSystemOption(label: String, selected: Boolean) {
    val colors = LocalAppThemeColors.current
    val background by animateColorAsState(
        targetValue = if (selected) colors.AccentPrimary else Color.Transparent,
        animationSpec = JyotishMotion.colorSpec,
        label = "datesystem-bg"
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.ButtonText else colors.TextMuted,
        animationSpec = JyotishMotion.colorSpec,
        label = "datesystem-fg"
    )
    Box(
        modifier = Modifier
            .background(background, RoundedCornerShape(JyotishTokens.PillCornerRadius))
            .padding(horizontal = JyotishTokens.SpaceSM, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = if (selected) JyotishTypeScale.Meta.emphasized() else JyotishTypeScale.Meta,
            color = content,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun CoordinatesSection(
    latitude: String,
    longitude: String,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    latitudeFocusRequester: FocusRequester,
    longitudeFocusRequester: FocusRequester,
    onDone: () -> Unit
) {
    Column {
        SectionLabel(title = stringResource(StringKey.INPUT_COORDINATES))
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            JyotishTextField(
                value = latitude,
                onValueChange = onLatitudeChange,
                label = stringResource(StringKey.INPUT_LATITUDE),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(latitudeFocusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { longitudeFocusRequester.requestFocus() }
                )
            )

            JyotishTextField(
                value = longitude,
                onValueChange = onLongitudeChange,
                label = stringResource(StringKey.INPUT_LONGITUDE),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(longitudeFocusRequester),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onDone() }
                )
            )
        }
    }
}

/**
 * The shell the three wheel pickers sit in.
 *
 * Each of them writes its value as it spins, so there is nothing to confirm —
 * the one button dismisses. The dialogs this replaces had a Cancel beside it,
 * which promised an undo the wheels cannot give.
 */
@Composable
private fun ChartPickerSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalAppThemeColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.BottomSheetBackground,
        dragHandle = null,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    horizontal = JyotishTokens.SpaceXL,
                    vertical = JyotishTokens.SpaceLG
                )
        ) {
            Text(
                text = title,
                style = JyotishTypeScale.CardTitle,
                color = colors.TextPrimary,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            content()

            Spacer(modifier = Modifier.height(JyotishTokens.SpaceLG))

            JyotishButton(
                text = stringResource(StringKey.BTN_OK),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Birthplace.
 *
 * It was a text field with a dropdown that unrolled beneath it as you typed,
 * pushing the rest of the form down the screen. Onboarding asks the same
 * question with a sheet that takes the whole screen and offers the twenty
 * places most people are going to name, so this asks it the same way — and
 * a tap on the field is now a tap, not a keyboard.
 */
@Composable
private fun BirthplaceField(
    value: String,
    onClick: () -> Unit
) {
    val colors = LocalAppThemeColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = JyotishTokens.ElementCornerRadius,
        pressed = JyotishTokens.NestedCornerRadius
    )
    val placeholder = stringResource(StringKeyUIExtra.ONB_SEARCH_CITY)

    Column {
        SectionLabel(title = stringResource(StringKey.INPUT_LOCATION))

        Spacer(modifier = Modifier.height(JyotishTokens.SpaceSM))

        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(JyotishTokens.FieldHeight),
            shape = shape,
            color = colors.ChipBackground,
            border = BorderStroke(JyotishTokens.HairlineWidth, colors.BorderColor),
            interactionSource = interactionSource
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = JyotishTokens.SpaceLG),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value.ifBlank { placeholder },
                    color = if (value.isBlank()) colors.TextSubtle else colors.TextPrimary,
                    style = JyotishTypeScale.DataValue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DateTimeChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val colors = LocalAppThemeColors.current
    val interactionSource = remember { MutableInteractionSource() }
    // A picker is a field that happens to open something, so it takes the field
    // height — and it deforms on press, which is how everything tappable in
    // this app says it noticed.
    val shape = rememberPressShape(
        interactionSource = interactionSource,
        rest = JyotishTokens.ElementCornerRadius,
        pressed = JyotishTokens.NestedCornerRadius
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(JyotishTokens.FieldHeight)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier
            ),
        shape = shape,
        color = colors.ChipBackground,
        border = BorderStroke(JyotishTokens.HairlineWidth, colors.BorderColor),
        interactionSource = interactionSource
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = text,
                color = colors.TextPrimary,
                style = JyotishTypeScale.DataValue,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GenderChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppThemeColors.current
    // Selected is a pill, unselected is a chip: the shape carries the state, so
    // the row still reads correctly with colour taken away.
    val shape = rememberSelectionShape(isSelected)
    val background by animateColorAsState(
        targetValue = if (isSelected) colors.AccentPrimary else Color.Transparent,
        animationSpec = JyotishMotion.colorSpec,
        label = "gender-bg"
    )
    val outline by animateColorAsState(
        targetValue = if (isSelected) colors.AccentPrimary else colors.BorderColor,
        animationSpec = JyotishMotion.colorSpec,
        label = "gender-outline"
    )
    Surface(
        onClick = onClick,
        modifier = modifier.height(JyotishTokens.TabHeight + JyotishTokens.SpaceXXS),
        shape = shape,
        color = background,
        border = BorderStroke(JyotishTokens.HairlineWidth, outline)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)
        ) {
            Text(
                text = displayCaps(text),
                color = if (isSelected) colors.ButtonText else colors.TextPrimary,
                style = if (isSelected) {
                    JyotishTypeScale.ChipLabel.caps().emphasized()
                } else {
                    JyotishTypeScale.ChipLabel.caps()
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}





