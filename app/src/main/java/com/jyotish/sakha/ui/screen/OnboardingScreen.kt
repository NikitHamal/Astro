package com.jyotish.sakha.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.core.common.BikramSambatConverter
import com.jyotish.sakha.core.model.*
import com.jyotish.sakha.data.api.GeocodingService
import com.jyotish.sakha.data.api.OfflineLocationCatalog
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.data.preferences.OnboardingManager
import com.jyotish.sakha.data.preferences.ThemeManager
import com.jyotish.sakha.data.preferences.ThemeMode
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.ui.components.*
import com.jyotish.sakha.ui.viewmodel.ChartViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.emphasized
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.components.common.KitCard
import com.jyotish.sakha.ui.theme.JyotishTokens

/**
 * Editorial Onboarding Step Progression
 * Note: 2nd page (EMBLEM_PROMISE) removed per user instructions.
 */
enum class OnboardingStep {
    INTRO,             // Hypnotic concentric tunnel, "Meet your personal pocket astrologer"
    INTENT,            // "What brings you to the stars?" (interactive option cards)
    NAME,              // "Welcome to your universe. What should we call you?"
    BIRTH_DATE,        // "When were you born? The beginning of your story."
    BIRTH_TIME,        // "What time were you born? Your birth time reveals your rising sign."
    BIRTH_PLACE,       // Precision world map viewfinder + full-screen search sheet
    SUMMARY,           // "Your starting point. Does everything look right?"
    CALCULATING,       // Dual segment progress bar, rotating orbits, Swiss Ephemeris calculation
    REVEAL_SKY,        // "Name, meet your sky" - Rising (Lagna), Sun, Moon cards
    BENEFITS,          // "Get to know yourself" checklist
    READY              // "Your universe is ready. Start whenever you are."
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    localizationManager: LocalizationManager,
    onboardingManager: OnboardingManager,
    ephemerisEngine: SwissEphemerisEngine,
    viewModel: ChartViewModel,
    onComplete: (navigateToChartInput: Boolean) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // State management
    var currentStep by remember { mutableStateOf(OnboardingStep.INTRO) }
    var previousStepIndex by remember { mutableIntStateOf(0) }

    // User inputs
    var name by remember { mutableStateOf("") }
    val selectedIntents = remember { mutableStateListOf("Understand myself") }

    var birthDate by remember { mutableStateOf(LocalDate.of(2000, 1, 1)) }
    var birthHour by remember { mutableIntStateOf(12) } // 1..12
    var birthMinute by remember { mutableIntStateOf(0) } // 0..59
    var isAm by remember { mutableStateOf(false) } // false = PM, true = AM
    var isTimeUnknown by remember { mutableStateOf(false) }

    var locationSearchQuery by remember { mutableStateOf("") }
    var selectedCityName by remember { mutableStateOf("Kathmandu") }
    var selectedRegionName by remember { mutableStateOf("Bagmati, Nepal") }
    var latitude by remember { mutableDoubleStateOf(27.7172) }
    var longitude by remember { mutableDoubleStateOf(85.3240) }
    var timezoneId by remember { mutableStateOf("Asia/Kathmandu") }
    var showCitySearchSheet by remember { mutableStateOf(false) }

    var searchResults by remember { mutableStateOf<List<GeocodingService.GeocodingResult>>(emptyList()) }
    var isSearchingLocation by remember { mutableStateOf(false) }

    // Calculated chart state
    var calculatedChart by remember { mutableStateOf<VedicChart?>(null) }
    var calculationProgress by remember { mutableFloatStateOf(0f) }
    var calculationStatusText by remember { mutableStateOf("Aligning planetary coordinates...") }

    // Popular cities & Nepal district hubs for instant offline selection
    val popularCities = remember {
        listOf(
            Triple("Kathmandu", "Bagmati, Nepal", Pair(27.7172, 85.3240)),
            Triple("Pokhara", "Kaski, Gandaki, Nepal", Pair(28.2096, 83.9856)),
            Triple("Lalitpur", "Patan, Bagmati, Nepal", Pair(27.6667, 85.3222)),
            Triple("Bhaktapur", "Bagmati, Nepal", Pair(27.6710, 85.4298)),
            Triple("Bharatpur", "Chitwan, Bagmati, Nepal", Pair(27.6833, 84.4333)),
            Triple("Biratnagar", "Morang, Koshi, Nepal", Pair(26.4525, 87.2718)),
            Triple("Birgunj", "Parsa, Madhesh, Nepal", Pair(27.0137, 84.8773)),
            Triple("Butwal", "Rupandehi, Lumbini, Nepal", Pair(27.7000, 83.4500)),
            Triple("Dharan", "Sunsari, Koshi, Nepal", Pair(26.8124, 87.2834)),
            Triple("Hetauda", "Makwanpur, Bagmati, Nepal", Pair(27.4286, 85.0333)),
            Triple("Janakpur", "Dhanusha, Madhesh, Nepal", Pair(26.7288, 85.9244)),
            Triple("Nepalgunj", "Banke, Lumbini, Nepal", Pair(28.0500, 81.6167)),
            Triple("Dhangadhi", "Kailali, Sudurpashchim, Nepal", Pair(28.6833, 80.6000)),
            Triple("Birtamod", "Jhapa, Koshi, Nepal", Pair(26.6385, 87.9892)),
            Triple("Lumbini", "Rupandehi, Lumbini, Nepal", Pair(27.4833, 83.2750)),
            Triple("London", "England, United Kingdom", Pair(51.5074, -0.1278)),
            Triple("New Delhi", "Delhi, India", Pair(28.6139, 77.2090)),
            Triple("Tokyo", "Kanto, Japan", Pair(35.6762, 139.6503)),
            Triple("Sydney", "New South Wales, Australia", Pair(-33.8688, 151.2093)),
            Triple("Dubai", "Dubai, United Arab Emirates", Pair(25.2048, 55.2708))
        )
    }

    // Step navigation helper
    fun goToStep(nextStep: OnboardingStep) {
        focusManager.clearFocus()
        previousStepIndex = currentStep.ordinal
        currentStep = nextStep
    }

    fun goBack() {
        focusManager.clearFocus()
        val currentOrdinal = currentStep.ordinal
        if (currentOrdinal > 0) {
            val previousStep = OnboardingStep.entries[currentOrdinal - 1]
            previousStepIndex = currentOrdinal
            currentStep = previousStep
        }
    }

    // Calculation effect when entering CALCULATING step
    LaunchedEffect(currentStep) {
        if (currentStep == OnboardingStep.CALCULATING) {
            // Build birth data
            val hour24 = when {
                isTimeUnknown -> 12
                isAm && birthHour == 12 -> 0
                !isAm && birthHour < 12 -> birthHour + 12
                else -> birthHour
            }
            val birthDateTime = LocalDateTime.of(birthDate, LocalTime.of(hour24, birthMinute))
            val birthData = BirthData(
                name = name.trim().ifBlank { "Seeker" },
                dateTime = birthDateTime,
                latitude = latitude,
                longitude = longitude,
                timezone = timezoneId,
                location = "$selectedCityName, $selectedRegionName".trim().trim(','),
                gender = Gender.OTHER
            )

            // Calculate chart in background concurrently
            val calcJob = async(Dispatchers.Default) {
                try {
                    ephemerisEngine.calculateVedicChart(birthData, HouseSystem.PLACIDUS)
                } catch (_: Exception) {
                    try {
                        val fallbackData = birthData.copy(timezone = "UTC")
                        ephemerisEngine.calculateVedicChart(fallbackData, HouseSystem.PLACIDUS)
                    } catch (_: Exception) {
                        null
                    }
                }
            }

            // Smooth 60-step progressive animation over ~4.2 seconds
            val totalSteps = 60
            val stepDelay = 70L
            for (step in 1..totalSteps) {
                delay(stepDelay)
                val p = step.toFloat() / totalSteps
                calculationProgress = p
                when {
                    p < 0.28f -> calculationStatusText = "Tracing the celestial horizon..."
                    p < 0.62f -> calculationStatusText = "Constructing sacred Bhavas & Kendra..."
                    p < 0.85f -> {
                        calculationStatusText = "Establishing Lagna & cosmic coordinates..."
                        if (calculatedChart == null && calcJob.isCompleted) {
                            calculatedChart = calcJob.getCompleted()
                        }
                    }
                    p < 0.96f -> {
                        calculationStatusText = "Mapping sacred sign coordinates..."
                        if (calculatedChart == null && calcJob.isCompleted) {
                            calculatedChart = calcJob.getCompleted()
                        }
                    }
                    else -> calculationStatusText = "Your sacred Kundali is consecrated."
                }
            }

            val finalChart = calculatedChart ?: calcJob.await()
            if (finalChart != null) {
                calculatedChart = finalChart
            }
            calculationProgress = 1.0f
            calculationStatusText = "Your sacred Kundali is consecrated."
            delay(650) // Allow user to see the complete consecrated Kundali reveal

            // Save chart synchronously to database and activate it
            if (finalChart != null) {
                viewModel.saveChartSync(finalChart)
            }
            // Direct to home screen with user's chart ready!
            onComplete(false)
        }
    }

    // Location search debounced effect
    LaunchedEffect(locationSearchQuery) {
        val query = locationSearchQuery.trim()
        if (query.length >= 2) {
            isSearchingLocation = true
            delay(350)
            val result = viewModel.searchLocation(query)
            result.onSuccess { list ->
                searchResults = list
            }
            isSearchingLocation = false
        } else {
            searchResults = emptyList()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentStep != OnboardingStep.INTRO) {
                        IconButton(
                            onClick = { goBack() },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = AppTheme.TextPrimary
                            )
                        }
                    }

                    if (currentStep == OnboardingStep.CALCULATING) {
                        Text(
                            text = "JYOTISHSAKHA",
                            style = JyotishTypeScale.Eyebrow.copy(
                                color = AppTheme.TextPrimary.copy(alpha = 0.85f)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        JyotishSakhaLogo(
                            size = if (currentStep == OnboardingStep.INTRO) 24.dp else 20.dp,
                            tint = AppTheme.TextPrimary.copy(alpha = if (currentStep == OnboardingStep.INTRO) 1f else 0.7f)
                        )
                    }
                }
            },
            bottomBar = {
                if (currentStep != OnboardingStep.CALCULATING) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        when (currentStep) {
                            OnboardingStep.INTRO -> {
                                OnboardingPillButton(
                                    text = "Continue",
                                    onClick = { goToStep(OnboardingStep.INTENT) }
                                )
                            }
                            OnboardingStep.INTENT -> {
                                OnboardingPillButton(
                                    text = "Continue",
                                    onClick = { goToStep(OnboardingStep.NAME) }
                                )
                            }
                            OnboardingStep.NAME -> {
                                OnboardingPillButton(
                                    text = "Continue",
                                    enabled = name.isNotBlank(),
                                    onClick = {
                                        if (name.isNotBlank()) {
                                            goToStep(OnboardingStep.BIRTH_DATE)
                                        }
                                    }
                                )
                            }
                            OnboardingStep.BIRTH_DATE -> {
                                OnboardingPillButton(
                                    text = "Continue",
                                    onClick = { goToStep(OnboardingStep.BIRTH_TIME) }
                                )
                            }
                            OnboardingStep.BIRTH_TIME -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    OnboardingPillButton(
                                        text = "Continue",
                                        onClick = { goToStep(OnboardingStep.BIRTH_PLACE) }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (isTimeUnknown) "✓ Using solar noon (12:00 PM)" else "I don't know my birth time",
                                        style = JyotishTypeScale.BodyCompact.copy(
                                            color = AppTheme.TextPrimary.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .clickable {
                                                isTimeUnknown = !isTimeUnknown
                                                if (isTimeUnknown) {
                                                    birthHour = 12
                                                    birthMinute = 0
                                                    isAm = false
                                                }
                                            }
                                            .padding(vertical = 4.dp)
                                    )
                                }
                            }
                            OnboardingStep.BIRTH_PLACE -> {
                                OnboardingPillButton(
                                    text = "Continue",
                                    onClick = { goToStep(OnboardingStep.SUMMARY) }
                                )
                            }
                            OnboardingStep.SUMMARY -> {
                                OnboardingPillButton(
                                    text = "Reveal my chart",
                                    onClick = { goToStep(OnboardingStep.CALCULATING) }
                                )
                            }
                            OnboardingStep.REVEAL_SKY -> {
                                OnboardingPillButton(
                                    text = "Continue",
                                    onClick = { goToStep(OnboardingStep.BENEFITS) }
                                )
                            }
                            OnboardingStep.BENEFITS -> {
                                OnboardingPillButton(
                                    text = "I'm ready",
                                    onClick = { goToStep(OnboardingStep.READY) }
                                )
                            }
                            OnboardingStep.READY -> {
                                OnboardingPillButton(
                                    text = "Let's go",
                                    onClick = {
                                        calculatedChart?.let { chart ->
                                            viewModel.saveChart(chart)
                                        }
                                        onboardingManager.completeOnboarding()
                                        onComplete(false)
                                    }
                                )
                            }
                            else -> {}
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        if (forward) {
                            (slideInHorizontally(
                                animationSpec = JyotishMotion.enter(),
                                initialOffsetX = { fullWidth -> (fullWidth * 0.30f).toInt() }
                            ) + fadeIn(animationSpec = JyotishMotion.effects()))
                                .togetherWith(
                                    slideOutHorizontally(
                                        animationSpec = JyotishMotion.exit(),
                                        targetOffsetX = { fullWidth -> -(fullWidth * 0.30f).toInt() }
                                    ) + fadeOut(animationSpec = JyotishMotion.fastEffects())
                                )
                        } else {
                            (slideInHorizontally(
                                animationSpec = JyotishMotion.enter(),
                                initialOffsetX = { fullWidth -> -(fullWidth * 0.30f).toInt() }
                            ) + fadeIn(animationSpec = JyotishMotion.effects()))
                                .togetherWith(
                                    slideOutHorizontally(
                                        animationSpec = JyotishMotion.exit(),
                                        targetOffsetX = { fullWidth -> (fullWidth * 0.30f).toInt() }
                                    ) + fadeOut(animationSpec = JyotishMotion.fastEffects())
                                )
                        }
                    },
                    label = "onboarding_step_transition"
                ) { step ->
                    when (step) {
                        OnboardingStep.INTRO -> IntroStepContent(
                        )
                        OnboardingStep.INTENT -> IntentStepContent(
                            selectedIntents = selectedIntents,
                            onToggleIntent = { intent ->
                                if (selectedIntents.contains(intent)) {
                                    if (selectedIntents.size > 1) selectedIntents.remove(intent)
                                } else {
                                    selectedIntents.add(intent)
                                }
                            }
                        )
                        OnboardingStep.NAME -> NameStepContent(
                            name = name,
                            onNameChange = { name = it }
                        )
                        OnboardingStep.BIRTH_DATE -> BirthDateStepContent(
                            birthDate = birthDate,
                            onDateChange = { birthDate = it }
                        )
                        OnboardingStep.BIRTH_TIME -> BirthTimeStepContent(
                            hour = birthHour,
                            minute = birthMinute,
                            isAm = isAm,
                            isUnknown = isTimeUnknown,
                            onTimeChange = { h, m, am ->
                                birthHour = h
                                birthMinute = m
                                isAm = am
                            },
                            onToggleUnknown = { isTimeUnknown = !isTimeUnknown }
                        )
                        OnboardingStep.BIRTH_PLACE -> BirthPlaceStepContent(
                            selectedCity = selectedCityName,
                            selectedRegion = selectedRegionName,
                            latitude = latitude,
                            longitude = longitude,
                            onOpenSearchSheet = { showCitySearchSheet = true },
                            onCoordinatesChange = { newLat, newLon ->
                                latitude = newLat
                                longitude = newLon
                            }
                        )
                        OnboardingStep.SUMMARY -> SummaryStepContent(
                            name = name.ifBlank { "Seeker" },
                            birthDate = birthDate,
                            birthHour = birthHour,
                            birthMinute = birthMinute,
                            isAm = isAm,
                            isTimeUnknown = isTimeUnknown,
                            city = selectedCityName,
                            region = selectedRegionName,
                            timezone = timezoneId,
                            onEditDate = { goToStep(OnboardingStep.BIRTH_DATE) },
                            onEditTime = { goToStep(OnboardingStep.BIRTH_TIME) },
                            onEditPlace = { goToStep(OnboardingStep.BIRTH_PLACE) }
                        )
                        OnboardingStep.CALCULATING -> CalculatingStepContent(
                            progress = calculationProgress,
                            statusText = calculationStatusText,
                            chart = calculatedChart,
                        )
                        OnboardingStep.REVEAL_SKY -> RevealSkyStepContent(
                            name = name.ifBlank { "Seeker" },
                            chart = calculatedChart,
                        )
                        OnboardingStep.BENEFITS -> BenefitsStepContent(
                        )
                        OnboardingStep.READY -> ReadyStepContent(
                        )
                    }
                }
            }
        }

        // Full Screen Bottom Sheet for Location Search (Reference Image 4)
        if (showCitySearchSheet) {
            CitySearchBottomSheet(
                query = locationSearchQuery,
                onQueryChange = { locationSearchQuery = it },
                popularCities = popularCities,
                searchResults = searchResults,
                isSearching = isSearchingLocation,
                onDismiss = { showCitySearchSheet = false },
                onSelectCity = { city, region, lat, lon ->
                    selectedCityName = city
                    selectedRegionName = region
                    latitude = lat
                    longitude = lon
                    locationSearchQuery = ""
                    coroutineScope.launch {
                        val tz = viewModel.resolveTimezone(lat, lon)
                        timezoneId = tz
                    }
                    showCitySearchSheet = false
                }
            )
        }
    }
}

// ============================================================================
// STEP CONTENT IMPLEMENTATIONS
// ============================================================================

@Composable
private fun IntroStepContent(
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Spinning Zodiac Signs Visual on the very first page of onboarding
        ZodiacWheelVisual(
            size = 250.dp,
            contentColor = AppTheme.TextPrimary
        )

        Spacer(modifier = Modifier.height(36.dp))

        // Editorial Poetic Subtitle - Original to Vajra
        Text(
            text = "Every star has a story.\nYours began the moment you arrived.\n\nAwaken to your sacred celestial blueprint.",
            style = JyotishTypeScale.Voice.copy(
                textAlign = TextAlign.Center,
                color = AppTheme.TextPrimary.copy(alpha = 0.92f)
            )
        )
    }
}

@Composable
private fun IntentStepContent(
    selectedIntents: List<String>,
    onToggleIntent: (String) -> Unit
) {
    val options = listOf(
        Pair("Understand myself", IntentSymbolType.SUN),
        Pair("Navigate a new chapter", IntentSymbolType.MOON),
        Pair("Feel more connected", IntentSymbolType.STAR)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Reusable starfall animation confined to upper limited height only
        CosmicStarFall(
            modifier = Modifier.fillMaxWidth(),
            height = 145.dp,
            starColor = if (AppTheme.isDark) Color.White.copy(alpha = 0.5f) else AppTheme.TextPrimary.copy(alpha = 0.32f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "What brings you\nto the stars?",
            style = JyotishTypeScale.PageTitle.copy(
                textAlign = TextAlign.Center,
                color = AppTheme.TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(26.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            options.forEach { (title, symbolType) ->
                val isSelected = selectedIntents.contains(title)

                KitCard(
                    onClick = { onToggleIntent(title) },
                    modifier = Modifier.padding(vertical = JyotishTokens.SpaceXS),
                    border = if (isSelected) AppTheme.TextPrimary else AppTheme.BorderColor
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CosmicIntentSymbol(
                            type = symbolType,
                            size = 22.dp,
                            tint = AppTheme.TextPrimary
                        )

                        Spacer(modifier = Modifier.width(18.dp))

                        Text(
                            text = title,
                            style = JyotishTypeScale.CardTitle.copy(
                                color = AppTheme.TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = AppTheme.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NameStepContent(
    name: String,
    onNameChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Welcome to your universe.",
            style = JyotishTypeScale.PageTitle.copy(
                color = AppTheme.TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "What should we call you?",
            style = JyotishTypeScale.Body.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.6f)
            )
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "YOUR NAME",
            style = JyotishTypeScale.MonoStandfirst.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.5f)
            ),
            maxLines = 1,
            softWrap = false
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Clean underline input with Cormorant Garamond serif normal style and matching placeholder
        BasicTextField(
            value = name,
            onValueChange = onNameChange,
            textStyle = JyotishTypeScale.SerifBody.copy(
                color = AppTheme.TextPrimary
            ),
            singleLine = true,
            cursorBrush = SolidColor(AppTheme.TextPrimary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    if (name.isEmpty()) {
                        Text(
                            text = "e.g. Nikit Hamal",
                            style = JyotishTypeScale.SerifBody.copy(
                                color = AppTheme.TextPrimary.copy(alpha = 0.35f)
                            )
                        )
                    }
                    innerTextField()
                }
            }
        )

        // Underline border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AppTheme.DividerColor)
        )

        Spacer(modifier = Modifier.height(36.dp))

        // Celestial Eye Animation centered below the input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            CelestialEyeArtwork(
                size = 145.dp,
                tint = AppTheme.TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Private to this device. Calculated with Swiss Ephemeris.",
            style = JyotishTypeScale.Meta.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.45f),
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun BirthDateStepContent(
    birthDate: LocalDate,
    onDateChange: (LocalDate) -> Unit
) {
    var useBS by rememberSaveable { mutableStateOf(false) }
    var currentBSDate by remember(birthDate) {
        mutableStateOf(
            BikramSambatConverter.toBS(birthDate)
                ?: BikramSambatConverter.BSDate(2055, 1, 1)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "When were you born?",
                style = JyotishTypeScale.PageTitle.copy(
                    color = AppTheme.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "The beginning of your story.",
                style = JyotishTypeScale.Body.copy(
                    color = AppTheme.TextPrimary.copy(alpha = 0.6f)
                )
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // AD / BS Calendar System Selector Toggle
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
                .background(AppTheme.TextPrimary.copy(alpha = 0.08f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
                    .background(if (!useBS) AppTheme.TextPrimary else Color.Transparent)
                    .clickable {
                        if (useBS) {
                            useBS = false
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "AD",
                    style = if (!useBS) JyotishTypeScale.Meta.emphasized() else JyotishTypeScale.Meta,
                    color = if (!useBS) (if (AppTheme.isDark) Color.Black else Color.White) else AppTheme.TextPrimary.copy(alpha = 0.6f)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(JyotishTokens.PillCornerRadius))
                    .background(if (useBS) AppTheme.TextPrimary else Color.Transparent)
                    .clickable {
                        if (!useBS) {
                            useBS = true
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "BS",
                    style = if (useBS) JyotishTypeScale.Meta.emphasized() else JyotishTypeScale.Meta,
                    color = if (useBS) (if (AppTheme.isDark) Color.Black else Color.White) else AppTheme.TextPrimary.copy(alpha = 0.6f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Formatted active date badge
        val dateBadgeText = if (useBS) {
            currentBSDate.format(com.jyotish.sakha.core.common.Language.ENGLISH)
        } else {
            birthDate.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", java.util.Locale.US))
        }

        Text(
            text = dateBadgeText,
            style = JyotishTypeScale.StatusLabel.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.75f)
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Cosmic Date Wheel Picker with Stepper & Slider (AD or BS)
        if (useBS) {
            CosmicBSDatePicker(
                date = currentBSDate,
                onDateChange = { newBS ->
                    currentBSDate = newBS
                    val ad = BikramSambatConverter.toAD(newBS)
                    if (ad != null) {
                        onDateChange(ad)
                    }
                }
            )
        } else {
            CosmicDatePicker(
                date = birthDate,
                onDateChange = { newAD ->
                    onDateChange(newAD)
                    val bs = BikramSambatConverter.toBS(newAD)
                    if (bs != null) {
                        currentBSDate = bs
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Private to this device. Calculated with Swiss Ephemeris.",
            style = JyotishTypeScale.Meta.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.45f),
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun BirthTimeStepContent(
    hour: Int,
    minute: Int,
    isAm: Boolean,
    isUnknown: Boolean,
    onTimeChange: (hour: Int, minute: Int, isAm: Boolean) -> Unit,
    onToggleUnknown: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "What time were you born?",
                style = JyotishTypeScale.PageTitle.copy(
                    color = AppTheme.TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Your birth time reveals your rising sign (Lagna).",
                style = JyotishTypeScale.Body.copy(
                    color = AppTheme.TextPrimary.copy(alpha = 0.6f)
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Formatted active time preview badge
        val formattedTime = String.format(
            java.util.Locale.US,
            "%02d:%02d %s",
            if (hour == 0) 12 else if (hour > 12) hour - 12 else hour,
            minute,
            if (isAm) "AM" else "PM"
        )
        Text(
            text = if (isUnknown) "Solar Noon (12:00 PM Approximate)" else formattedTime,
            style = JyotishTypeScale.StatusLabel.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.75f)
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Cosmic Time Wheel Picker with 1-min precision slider & stepper
        CosmicTimePicker(
            hour = hour,
            minute = minute,
            isAm = isAm,
            onTimeChange = onTimeChange
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Private to this device. Calculated with Swiss Ephemeris.",
            style = JyotishTypeScale.Meta.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.45f),
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
    }
}

/**
 * Precision Birthplace Step (Reference Image 5)
 * Shows corner-bracket viewfinder world map with animated pin, coordinates,
 * and a clickable search card that opens the full-screen city search bottom sheet.
 */
@Composable
private fun BirthPlaceStepContent(
    selectedCity: String,
    selectedRegion: String,
    latitude: Double,
    longitude: Double,
    onOpenSearchSheet: () -> Unit,
    onCoordinatesChange: ((Double, Double) -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Where were you born?",
            style = JyotishTypeScale.PageTitle.copy(
                color = AppTheme.TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Find the sky above your first home.",
            style = JyotishTypeScale.Body.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.6f)
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 1. Precision Equirectangular Dotted World Map with 4 Corner Brackets (Image 5)
        WorldMapPrecisionViewfinder(
            latitude = latitude,
            longitude = longitude,
            contentColor = AppTheme.TextPrimary,
            onCoordinatesChange = onCoordinatesChange
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Formatted Coordinates
        val latStr = String.format(Locale.US, "%.2f° %s", kotlin.math.abs(latitude), if (latitude >= 0) "N" else "S")
        val lonStr = String.format(Locale.US, "%.2f° %s", kotlin.math.abs(longitude), if (longitude >= 0) "E" else "W")
        Text(
            text = "$latStr   $lonStr",
            style = JyotishTypeScale.Eyebrow.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.fillMaxWidth(),
            maxLines = 1,
            softWrap = false
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 3. Search City Card (Clickable to open full-screen search sheet)
        Text(
            text = "BIRTHPLACE",
            style = JyotishTypeScale.MonoStandfirst.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.5f)
            ),
            maxLines = 1,
            softWrap = false
        )

        Spacer(modifier = Modifier.height(8.dp))

        KitCard(onClick = { onOpenSearchSheet() }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = AppTheme.TextPrimary.copy(alpha = 0.5f),
                    modifier = Modifier.size(22.dp)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedCity,
                        style = JyotishTypeScale.RowTitle.copy(
                            color = AppTheme.TextPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = selectedRegion,
                        style = JyotishTypeScale.BodyCompact.copy(
                            color = AppTheme.TextPrimary.copy(alpha = 0.55f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Confirmed",
                    tint = AppTheme.TextPrimary.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Full-Screen Bottom Sheet for City Search (Reference Image 4)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CitySearchBottomSheet(
    query: String,
    onQueryChange: (String) -> Unit,
    popularCities: List<Triple<String, String, Pair<Double, Double>>>,
    searchResults: List<GeocodingService.GeocodingResult>,
    isSearching: Boolean,
    onDismiss: () -> Unit,
    onSelectCity: (String, String, Double, Double) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AppTheme.BottomSheetBackground,
        dragHandle = null,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Header Row: "Birthplace" on left, 'X' close button on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = "Birthplace",
                    style = JyotishTypeScale.DisplayTitle.copy(
                        color = AppTheme.TextPrimary
                    )
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = AppTheme.TextPrimary.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search input field with search icon & clear button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                    .background(AppTheme.InputBackground)
                    .border(1.dp, AppTheme.BorderColor, RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = AppTheme.TextPrimary.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        textStyle = JyotishTypeScale.BodyLarge.copy(
                            color = AppTheme.TextPrimary
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(AppTheme.TextPrimary),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search city or town",
                                    style = JyotishTypeScale.BodyLarge.copy(
                                        color = AppTheme.TextPrimary.copy(alpha = 0.4f)
                                    )
                                )
                            }
                            innerTextField()
                        }
                    )
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = AppTheme.TextPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // POPULAR CITIES Header
            Text(
                text = if (query.isBlank()) "POPULAR CITIES & DISTRICTS" else "SEARCH RESULTS",
                style = JyotishTypeScale.MonoStandfirst.copy(
                    color = AppTheme.TextPrimary.copy(alpha = 0.5f)
                ),
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.height(12.dp))

            val offlineMatches: List<OfflineLocationCatalog.OfflineLocation> = remember(query) {
                if (query.isNotBlank()) {
                    OfflineLocationCatalog.search(query.trim(), 40)
                } else {
                    emptyList()
                }
            }

            // City list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (query.isBlank()) {
                    items(popularCities) { cityItem ->
                        CitySearchItemRow(
                            cityName = cityItem.first,
                            regionName = cityItem.second,
                            onClick = {
                                onSelectCity(cityItem.first, cityItem.second, cityItem.third.first, cityItem.third.second)
                            }
                        )
                    }
                } else {
                    val displayList = if (searchResults.isNotEmpty()) {
                        searchResults
                    } else {
                        offlineMatches.map { it.toGeocodingResult() }
                    }

                    if (displayList.isEmpty()) {
                        if (isSearching) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = AppTheme.TextPrimary,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        } else {
                            item {
                                Text(
                                    text = "No matching cities or districts found",
                                    style = JyotishTypeScale.Body.copy(
                                        color = AppTheme.TextPrimary.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(displayList) { result ->
                            val city = result.city ?: result.displayName.split(",").firstOrNull()?.trim() ?: "Location"
                            val region = result.state?.let { "$it, ${result.country ?: ""}" } ?: (result.country ?: "")
                            CitySearchItemRow(
                                cityName = city,
                                regionName = region,
                                onClick = {
                                    onSelectCity(
                                        city,
                                        region,
                                        result.latitude,
                                        result.longitude
                                    )
                                }
                            )
                        }

                        if (isSearching) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = AppTheme.TextPrimary.copy(alpha = 0.5f),
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 1.6.dp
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
private fun CitySearchItemRow(
    cityName: String,
    regionName: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(JyotishTokens.NestedCornerRadius))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cityName,
                style = JyotishTypeScale.CardTitle.copy(
                    color = AppTheme.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = regionName,
                style = JyotishTypeScale.BodyCompact.copy(
                    color = AppTheme.TextPrimary.copy(alpha = 0.55f)
                )
            )
        }

        // Diagonal arrow icon ↗ as shown in Image 4
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = null,
            tint = AppTheme.TextPrimary.copy(alpha = 0.4f),
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = -45f }
        )
    }
}

@Composable
private fun SummaryStepContent(
    name: String,
    birthDate: LocalDate,
    birthHour: Int,
    birthMinute: Int,
    isAm: Boolean,
    isTimeUnknown: Boolean,
    city: String,
    region: String,
    timezone: String,
    onEditDate: () -> Unit = {},
    onEditTime: () -> Unit = {},
    onEditPlace: () -> Unit = {}
) {
    val formattedDate = remember(birthDate) {
        val monthStr = birthDate.month.name.lowercase().replaceFirstChar { it.uppercase() }
        "${birthDate.dayOfMonth} $monthStr ${birthDate.year}"
    }
    val formattedTime = remember(birthHour, birthMinute, isAm, isTimeUnknown) {
        if (isTimeUnknown) "12:00 PM (Solar noon)"
        else {
            val displayHour = if (birthHour == 0) 12 else if (birthHour > 12) birthHour - 12 else birthHour
            String.format(Locale.US, "%d:%02d %s", displayHour, birthMinute, if (isAm) "AM" else "PM")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Your starting point.",
            style = JyotishTypeScale.PageTitle.copy(
                color = AppTheme.TextPrimary,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Does everything look right?",
            style = JyotishTypeScale.Body.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Celestial Emblem matching the reference design
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp, bottom = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            StartingPointCelestialEmblem(
                size = 86.dp,
                tint = AppTheme.TextPrimary
            )
        }

        // 1. Birth Date Card
        SummaryCardItem(
            icon = Icons.Outlined.WbSunny,
            title = formattedDate,
            subtitle = "Birth date",
            onClick = onEditDate
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Birth Time Card
        SummaryCardItem(
            icon = Icons.Outlined.AccessTime,
            title = formattedTime,
            subtitle = "Birth time",
            onClick = onEditTime
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 3. Birthplace Card
        SummaryCardItem(
            icon = Icons.Outlined.Public,
            title = city.ifBlank { "Unknown City" },
            subtitle = region.ifBlank { "Unknown Region" },
            onClick = onEditPlace
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Subtitle indicator below cards
        Text(
            text = "${city.ifBlank { "Local" }} local time",
            style = JyotishTypeScale.BodyCompact.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.50f),
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )
    }
}

/**
 * Celestial emblem with compass ring, cardinal ticks, 4-pointed curved star, and nucleus dot.
 */
@Composable
private fun StartingPointCelestialEmblem(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 86.dp,
    tint: Color
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val ringR = this.size.width * 0.35f
        val starR = this.size.width * 0.48f
        val innerR = this.size.width * 0.10f
        val strokeW = 1.6f.dp.toPx()

        // 1. Circular compass ring
        drawCircle(
            color = tint.copy(alpha = 0.80f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = strokeW)
        )

        // 2. Cardinal tick marks extending slightly outward from the ring
        val tickLen = 6.dp.toPx()
        drawLine(tint.copy(alpha = 0.85f), Offset(cx, cy - ringR), Offset(cx, cy - ringR - tickLen), strokeW)
        drawLine(tint.copy(alpha = 0.85f), Offset(cx, cy + ringR), Offset(cx, cy + ringR + tickLen), strokeW)
        drawLine(tint.copy(alpha = 0.85f), Offset(cx - ringR, cy), Offset(cx - ringR - tickLen, cy), strokeW)
        drawLine(tint.copy(alpha = 0.85f), Offset(cx + ringR, cy), Offset(cx + ringR + tickLen, cy), strokeW)

        // 3. Four-pointed curved star outline
        val starPath = Path().apply {
            moveTo(cx, cy - starR)
            quadraticTo(cx + innerR, cy - innerR, cx + starR, cy)
            quadraticTo(cx + innerR, cy + innerR, cx, cy + starR)
            quadraticTo(cx - innerR, cy + innerR, cx - starR, cy)
            quadraticTo(cx - innerR, cy - innerR, cx, cy - starR)
            close()
        }

        drawPath(
            path = starPath,
            color = tint,
            style = Stroke(width = strokeW)
        )

        // 4. Center solid celestial nucleus dot
        drawCircle(
            color = tint,
            radius = 3.6f.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun SummaryCardItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit = {}
) {
    KitCard(onClick = { onClick() }) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AppTheme.TextPrimary.copy(alpha = 0.85f),
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(18.dp))

            Column {
                Text(
                    text = title,
                    style = JyotishTypeScale.RowTitle.copy(
                        color = AppTheme.TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = JyotishTypeScale.BodyCompact.copy(
                        color = AppTheme.TextPrimary.copy(alpha = 0.55f)
                    )
                )
            }
        }
    }
}

/**
 * Calculating Step (Reference Image 6)
 * Features:
 * - Concentric cosmic planetary orbits
 * - "Finding your place among the stars" headline
 * - "Sun. Moon. A moment that is only yours." subtitle
 * - Dual segment capsule progress bar [ ====== ]  [ ====== ]
 * - Live status readout
 */
@Composable
private fun CalculatingStepContent(
    progress: Float,
    statusText: String,
    chart: VedicChart?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Sacred Kundali Reveal Animation
        KundaliRevealVisual(
            progress = progress,
            size = 260.dp,
            contentColor = AppTheme.TextPrimary,
            chart = chart
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Unveiling your sacred Kundali.",
            style = JyotishTypeScale.SectionTitle.copy(
                textAlign = TextAlign.Center,
                color = AppTheme.TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Ancient Vedic geometry, mapped to your exact moment.",
            style = JyotishTypeScale.BodyCompact.copy(
                textAlign = TextAlign.Center,
                color = AppTheme.TextPrimary.copy(alpha = 0.65f)
            )
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Material 3 Expressive Snake Wavy Progress Bar
        SnakeWavyProgressBar(
            progress = progress,
            activeColor = AppTheme.TextPrimary,
            trackColor = AppTheme.TextPrimary.copy(alpha = 0.16f)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = statusText,
            style = JyotishTypeScale.Meta.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.60f),
                textAlign = TextAlign.Center
            )
        )
    }
}

@Composable
private fun RevealSkyStepContent(
    name: String,
    chart: VedicChart?,
) {
    val risingSign = remember(chart) {
        chart?.ascendant?.let { ZodiacSign.fromLongitude(it) } ?: ZodiacSign.ARIES
    }
    val risingDeg = remember(chart) {
        chart?.ascendant?.let { (it % 30.0).toInt() } ?: 15
    }

    val sunPos = remember(chart) {
        chart?.planetPositions?.find { it.planet == Planet.SUN }
    }
    val sunSign = remember(sunPos) {
        sunPos?.let { ZodiacSign.fromLongitude(it.longitude) } ?: ZodiacSign.CAPRICORN
    }
    val sunDeg = remember(sunPos) {
        sunPos?.let { (it.longitude % 30.0).toInt() } ?: 10
    }

    val moonPos = remember(chart) {
        chart?.planetPositions?.find { it.planet == Planet.MOON }
    }
    val moonSign = remember(moonPos) {
        moonPos?.let { ZodiacSign.fromLongitude(it.longitude) } ?: ZodiacSign.SCORPIO
    }
    val moonDeg = remember(moonPos) {
        moonPos?.let { (it.longitude % 30.0).toInt() } ?: 18
    }

    fun getSignVedicPoetic(sign: ZodiacSign, type: String): String {
        return when (type) {
            "RISING" -> when (sign) {
                ZodiacSign.ARIES -> "A spark of courage. Ready to begin."
                ZodiacSign.TAURUS -> "Grounded grace. Steadfast creator of beauty."
                ZodiacSign.GEMINI -> "Curious breeze. Weaver of vibrant ideas."
                ZodiacSign.CANCER -> "Nurturing intuition. Deep emotional protector."
                ZodiacSign.LEO -> "Radiant warmth. Generous creative sovereign."
                ZodiacSign.VIRGO -> "Refined clarity. Dedicated healer of details."
                ZodiacSign.LIBRA -> "Harmonious poise. Seeker of truth and balance."
                ZodiacSign.SCORPIO -> "Magnetic intensity. Penetrating depth and rebirth."
                ZodiacSign.SAGITTARIUS -> "Expansive visionary. Explorer of horizon and wisdom."
                ZodiacSign.CAPRICORN -> "Patient ambition. Quiet, enduring foundation."
                ZodiacSign.AQUARIUS -> "Electric wanderer. Independent mind of tomorrow."
                ZodiacSign.PISCES -> "Boundless ocean. Compassionate mystic dreamer."
            }
            "SUN" -> when (sign) {
                ZodiacSign.ARIES -> "Dynamic will. Unstoppable forward momentum."
                ZodiacSign.TAURUS -> "Patient builder. Sensual integrity of the earth."
                ZodiacSign.GEMINI -> "Lively intellect. Facets of boundless curiosity."
                ZodiacSign.CANCER -> "Protective heart. Guiding emotional sanctuary."
                ZodiacSign.LEO -> "Golden core. Natural radiance and dignity."
                ZodiacSign.VIRGO -> "Precise craft. Humble devotion to excellence."
                ZodiacSign.LIBRA -> "Refined aesthetics. Peace woven from justice."
                ZodiacSign.SCORPIO -> "Unwavering resolve. Transformation from ashes to sky."
                ZodiacSign.SAGITTARIUS -> "Philosophical fire. Optimistic arrow of purpose."
                ZodiacSign.CAPRICORN -> "Architect of fate. Mastering timeless mastery."
                ZodiacSign.AQUARIUS -> "Original thinker. Illuminating the collective path."
                ZodiacSign.PISCES -> "Universal empathy. Transcendent soul wisdom."
            }
            else -> when (sign) {
                ZodiacSign.ARIES -> "Passionate instincts. Fast, honest emotional response."
                ZodiacSign.TAURUS -> "Calm sanctuary. Loyal and deeply devoted."
                ZodiacSign.GEMINI -> "Restless curiosity. Needs words to soothe the heart."
                ZodiacSign.CANCER -> "Tidal sensitivity. Ancient memory of home."
                ZodiacSign.LEO -> "Warmth of devotion. Generous and proud love."
                ZodiacSign.VIRGO -> "Caring through service. Quiet, practical care."
                ZodiacSign.LIBRA -> "Yearning for grace. Seeks stillness in connection."
                ZodiacSign.SCORPIO -> "Acute feelings. A deep, sacred love of truth."
                ZodiacSign.SAGITTARIUS -> "Free-spirited optimism. Restless seeker of wonder."
                ZodiacSign.CAPRICORN -> "Contained reservoir. Enduring loyalty under pressure."
                ZodiacSign.AQUARIUS -> "Detached compassion. Deep observer of humanity."
                ZodiacSign.PISCES -> "Mystic tides. Infinite empathy for all beings."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$name, meet your sky.",
                    style = JyotishTypeScale.PageTitle.copy(
                        color = AppTheme.TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "The cosmic alignment at your first breath.",
                    style = JyotishTypeScale.BodyCompact.copy(
                        color = AppTheme.TextPrimary.copy(alpha = 0.65f)
                    )
                )
            }

            CelestialEyeArtwork(
                size = 50.dp,
                tint = AppTheme.TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Big Three Cards
        SkyBigThreeCard(
            eyebrow = "RISING · LAGNA",
            signName = risingSign.displayName,
            degree = "$risingDeg°",
            symbol = risingSign.symbol,
            poeticLine = getSignVedicPoetic(risingSign, "RISING"),
        )

        Spacer(modifier = Modifier.height(12.dp))

        SkyBigThreeCard(
            eyebrow = "SUN · SURYA",
            signName = sunSign.displayName,
            degree = "$sunDeg°",
            symbol = sunSign.symbol,
            poeticLine = getSignVedicPoetic(sunSign, "SUN"),
        )

        Spacer(modifier = Modifier.height(12.dp))

        SkyBigThreeCard(
            eyebrow = "MOON · CHANDRA",
            signName = moonSign.displayName,
            degree = "$moonDeg°",
            symbol = moonSign.symbol,
            poeticLine = getSignVedicPoetic(moonSign, "MOON"),
        )
    }
}

@Composable
private fun SkyBigThreeCard(
    eyebrow: String,
    signName: String,
    degree: String,
    symbol: String,
    poeticLine: String,
) {
    KitCard {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = eyebrow,
                    style = JyotishTypeScale.MonoStandfirst.copy(
                        color = AppTheme.TextPrimary.copy(alpha = 0.55f)
                    ),
                    maxLines = 1,
                    softWrap = false
                )

                Text(
                    text = degree,
                    style = JyotishTypeScale.Meta.copy(
                        color = AppTheme.TextPrimary.copy(alpha = 0.7f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = symbol,
                    style = JyotishTypeScale.BodyLarge,
                    color = AppTheme.TextPrimary,
                    modifier = Modifier.padding(end = 8.dp)
                )

                Text(
                    text = signName,
                    style = JyotishTypeScale.SectionTitle.copy(
                        color = AppTheme.TextPrimary
                    )
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = poeticLine,
                style = JyotishTypeScale.BodyCompact.copy(
                    color = AppTheme.TextPrimary.copy(alpha = 0.75f)
                )
            )
        }
    }
}

@Composable
private fun BenefitsStepContent(
) {
    val items = listOf(
        "Your complete Vedic Janam Kundali & chart",
        "Your Lagna, Sun, Moon & planetary grahas",
        "Vimsottari Dasha cycles & real-time Gochara",
        "A sacred, private space to understand yourself"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Get to know yourself.",
            style = JyotishTypeScale.PageTitle.copy(
                color = AppTheme.TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Your personal sky, decoded.",
            style = JyotishTypeScale.Eyebrow.copy(
                color = AppTheme.TextPrimary.copy(alpha = 0.6f)
            ),
            maxLines = 1,
            softWrap = false
        )

        Spacer(modifier = Modifier.height(32.dp))

        items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(AppTheme.TextPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.background,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = item,
                    style = JyotishTypeScale.BodyLarge.copy(
                        color = AppTheme.TextPrimary.copy(alpha = 0.9f)
                    )
                )
            }
        }
    }
}

@Composable
private fun ReadyStepContent(
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        JyotishSakhaLogoCard(
            cardSize = 110.dp,
            logoSize = 64.dp
        )

        Spacer(modifier = Modifier.height(36.dp))

        Text(
            text = "Your universe is ready.",
            style = JyotishTypeScale.PageTitle.copy(
                textAlign = TextAlign.Center,
                color = AppTheme.TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Start whenever you are.",
            style = JyotishTypeScale.Body.copy(
                textAlign = TextAlign.Center,
                color = AppTheme.TextPrimary.copy(alpha = 0.65f)
            )
        )
    }
}

/**
 * Editorial Pill Action Button (Dynamic Light & Dark theme)
 * In light mode: clean black pill with white text.
 * In dark mode: clean white pill with black text.
 */
@Composable
private fun OnboardingPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(JyotishTokens.PrimaryButtonHeight)
            .clip(CircleShape)
            .background(if (enabled) onBg else onBg.copy(alpha = 0.25f))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = JyotishTypeScale.RowTitle.copy(
                color = if (enabled) bg else onBg.copy(alpha = 0.5f)
            )
        )
    }
}
