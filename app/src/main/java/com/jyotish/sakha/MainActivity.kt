package com.jyotish.sakha

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.data.localization.LocalizationProvider
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.OnboardingManager
import com.jyotish.sakha.data.preferences.ThemeManager
import com.jyotish.sakha.data.preferences.ThemeMode
import com.jyotish.sakha.ephemeris.GocharaVedhaCalculator
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.ephemeris.TarabalaCalculator
import com.jyotish.sakha.ephemeris.TransitAnalyzer
import com.jyotish.sakha.ui.navigation.JyotishSakhaNavigation
import com.jyotish.sakha.ui.screen.AnimatedSplashScreen
import com.jyotish.sakha.ui.screen.OnboardingScreen
import com.jyotish.sakha.ui.theme.JyotishSakhaTheme
import com.jyotish.sakha.ui.theme.LocalAppThemeColors
import com.jyotish.sakha.ui.viewmodel.ChartViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var themeManager: ThemeManager

    @Inject
    lateinit var onboardingManager: OnboardingManager

    @Inject
    lateinit var localizationManager: LocalizationManager

    @Inject
    lateinit var transitAnalyzer: TransitAnalyzer

    @Inject
    lateinit var vedhaCalculator: GocharaVedhaCalculator

    @Inject
    lateinit var tarabalaCalculator: TarabalaCalculator

    @Inject
    lateinit var astrologySettingsManager: AstrologySettingsManager

    @Inject
    lateinit var ephemerisEngine: SwissEphemerisEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Observe theme mode
            val themeMode by themeManager.themeMode.collectAsState()
            val isSystemInDarkTheme = isSystemInDarkTheme()

            // Determine if dark theme should be used
            val useDarkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme
            }

            var showSplash by remember { mutableStateOf(true) }
            val hasCompletedOnboarding by onboardingManager.hasCompletedOnboarding.collectAsState()
            var showOnboarding by remember { mutableStateOf(false) }

            LaunchedEffect(hasCompletedOnboarding) {
                showOnboarding = !hasCompletedOnboarding
            }

            var navigateToChartInputAfterOnboarding by remember { mutableStateOf(false) }

            LocalizationProvider {
                JyotishSakhaTheme(darkTheme = useDarkTheme) {
                    val colors = LocalAppThemeColors.current
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = colors.ScreenBackground
                    ) {
                        val viewModel: ChartViewModel = hiltViewModel()

                        if (showSplash) {
                            AnimatedSplashScreen(
                                onSplashComplete = {
                                    showSplash = false
                                }
                            )
                        } else if (showOnboarding) {
                            OnboardingScreen(
                                themeManager = themeManager,
                                localizationManager = localizationManager,
                                onboardingManager = onboardingManager,
                                ephemerisEngine = ephemerisEngine,
                                viewModel = viewModel,
                                onComplete = { shouldNavigateToChartInput ->
                                    onboardingManager.completeOnboarding()
                                    navigateToChartInputAfterOnboarding = shouldNavigateToChartInput
                                    showOnboarding = false
                                }
                            )
                        } else {
                            val navController = rememberNavController()

                            // Navigate to chart input if coming from onboarding
                            LaunchedEffect(navigateToChartInputAfterOnboarding) {
                                if (navigateToChartInputAfterOnboarding) {
                                    navController.navigate("chart_input") {
                                        launchSingleTop = true
                                    }
                                    navigateToChartInputAfterOnboarding = false
                                }
                            }

                            JyotishSakhaNavigation(
                                navController = navController,
                                themeManager = themeManager,
                                transitAnalyzer = transitAnalyzer,
                                vedhaCalculator = vedhaCalculator,
                                tarabalaCalculator = tarabalaCalculator,
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }
}
