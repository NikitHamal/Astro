package com.jyotish.sakha.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAshtamangala
import com.jyotish.sakha.core.common.StringKeyDashboard
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.components.common.JyotishButton
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.theme.JyotishMotion
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.ui.screen.ArgalaScreen
import com.jyotish.sakha.ui.screen.ashtakavarga.AshtakavargaScreenRedesigned
import com.jyotish.sakha.ui.screen.BhriguBinduScreen
import com.jyotish.sakha.ui.screen.BirthChartScreen
import com.jyotish.sakha.ui.screen.CharaDashaScreen
import com.jyotish.sakha.ui.screen.ChartAnalysisScreen
import com.jyotish.sakha.ui.screen.ChartInputScreen
import com.jyotish.sakha.ui.screen.VimsottariDashaScreen
import com.jyotish.sakha.ui.screen.matchmaking.MatchmakingScreen
import com.jyotish.sakha.ui.screen.MuhurtaScreen
import com.jyotish.sakha.ui.screen.NakshatraScreen
import com.jyotish.sakha.ui.screen.panchanga.PanchangaScreenRedesigned
import com.jyotish.sakha.ui.screen.PlanetsScreen
import com.jyotish.sakha.ui.screen.NadiAmshaScreen
import com.jyotish.sakha.ui.screen.PrashnaScreen
import com.jyotish.sakha.ui.screen.PredictionsScreen
import com.jyotish.sakha.ui.screen.RemediesScreen
import com.jyotish.sakha.ui.screen.ShadbalaScreen
import com.jyotish.sakha.ui.screen.ShodashvargaScreen
import com.jyotish.sakha.ui.screen.SynastryScreen
import com.jyotish.sakha.ui.screen.transits.TransitsScreenRedesigned
import com.jyotish.sakha.ui.screen.VarshaphalaScreen
import com.jyotish.sakha.ui.screen.yogas.YogasScreenRedesigned
import com.jyotish.sakha.ui.screen.YoginiDashaScreen
import com.jyotish.sakha.ui.screen.AshtottariDashaScreen
import com.jyotish.sakha.ui.screen.SudarshanaChakraScreen
import com.jyotish.sakha.ui.screen.MrityuBhagaScreen
import com.jyotish.sakha.ui.screen.LalKitabRemediesScreen
import com.jyotish.sakha.ui.screen.DivisionalChartsScreen
import com.jyotish.sakha.ui.screen.UpachayaTransitScreen
import com.jyotish.sakha.ui.screen.KalachakraDashaScreen
import com.jyotish.sakha.ui.screen.NarayanaDashaScreen
import com.jyotish.sakha.ui.screen.tarabala.TarabalaScreen
import com.jyotish.sakha.ui.screen.ArudhaPadaScreen
import com.jyotish.sakha.ui.screen.GrahaYuddhaScreen
import com.jyotish.sakha.ui.screen.DashaSandhiScreen
import com.jyotish.sakha.ui.screen.GocharaVedhaScreen
import com.jyotish.sakha.ui.screen.KemadrumaYogaScreen
import com.jyotish.sakha.ui.screen.PanchMahapurushaScreen
import com.jyotish.sakha.ui.screen.NityaYogaScreen
import com.jyotish.sakha.ui.screen.AvasthaScreen
import com.jyotish.sakha.ui.screen.MarakaScreen
import com.jyotish.sakha.ui.screen.BadhakaScreen
import com.jyotish.sakha.ui.screen.VipareetaRajaYogaScreen
import com.jyotish.sakha.ui.screen.IshtaKashtaPhalaScreen
import com.jyotish.sakha.ui.screen.ShoolaDashaScreen
import com.jyotish.sakha.ui.screen.AshtavargaTransitScreen
import com.jyotish.sakha.ui.screen.KakshaTransitScreen
import com.jyotish.sakha.ui.screen.SarvatobhadraChakraScreen
import com.jyotish.sakha.ui.screen.DrigBalaScreen
import com.jyotish.sakha.ui.screen.SthanaBalaScreen
import com.jyotish.sakha.ui.screen.KalaBalaScreen
import com.jyotish.sakha.ui.screen.SahamScreen
import com.jyotish.sakha.ui.screen.NativeAnalysisScreen
import com.jyotish.sakha.ui.screen.JaiminiKarakaScreen
import com.jyotish.sakha.ui.screen.DrigDashaScreen
import com.jyotish.sakha.ui.screen.SaptamsaScreen
import com.jyotish.sakha.ui.screen.main.ExportFormat
import com.jyotish.sakha.ui.screen.main.InsightFeature
import com.jyotish.sakha.ui.screen.main.MainScreen
import com.jyotish.sakha.ui.screen.ai.AiChatScreen
import com.jyotish.sakha.ui.screen.ai.ConversationsScreen
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.viewmodel.ChartViewModel
import com.jyotish.sakha.ui.viewmodel.ChatViewModel
import com.jyotish.sakha.data.ai.provider.AiProvider
import com.jyotish.sakha.data.repository.ChatMessage
import com.jyotish.sakha.data.ai.provider.ToolCall
import com.jyotish.sakha.data.preferences.ThemeManager
import com.jyotish.sakha.ephemeris.GocharaVedhaCalculator
import com.jyotish.sakha.ephemeris.TarabalaCalculator
import com.jyotish.sakha.ephemeris.TransitAnalyzer

/**
 * Navigation routes
 */
sealed class Screen(val route: String) {
    object Main : Screen("main")
    object ChartInput : Screen("chart_input")
    object ChartAnalysis : Screen("chart_analysis/{chartId}/{feature}") {
        fun createRoute(chartId: Long, feature: InsightFeature = InsightFeature.FULL_CHART) =
            "chart_analysis/$chartId/${feature.name}"
    }

    // New feature screens
    object Matchmaking : Screen("matchmaking")
    object Muhurta : Screen("muhurta")
    object Remedies : Screen("remedies/{chartId}") {
        fun createRoute(chartId: Long) = "remedies/$chartId"
    }
    object Varshaphala : Screen("varshaphala/{chartId}") {
        fun createRoute(chartId: Long) = "varshaphala/$chartId"
    }
    object Prashna : Screen("prashna")

    // New advanced feature screens
    object Synastry : Screen("synastry")
    object Nakshatra : Screen("nakshatra/{chartId}") {
        fun createRoute(chartId: Long) = "nakshatra/$chartId"
    }
    object Shadbala : Screen("shadbala/{chartId}") {
        fun createRoute(chartId: Long) = "shadbala/$chartId"
    }
    
    // New Shadbala & Chakra Screens
    object SarvatobhadraChakra : Screen("sarvatobhadra_chakra/{chartId}") {
        fun createRoute(chartId: Long) = "sarvatobhadra_chakra/$chartId"
    }
    object DrigBala : Screen("drig_bala/{chartId}") {
        fun createRoute(chartId: Long) = "drig_bala/$chartId"
    }
    object SthanaBala : Screen("sthana_bala/{chartId}") {
        fun createRoute(chartId: Long) = "sthana_bala/$chartId"
    }
    object KalaBala : Screen("kala_bala/{chartId}") {
        fun createRoute(chartId: Long) = "kala_bala/$chartId"
    }
    object Saham : Screen("saham/{chartId}") {
        fun createRoute(chartId: Long) = "saham/$chartId"
    }
    object NativeAnalysis : Screen("native_analysis/{chartId}") {
        fun createRoute(chartId: Long) = "native_analysis/$chartId"
    }

    // Individual chart analysis screens
    object BirthChart : Screen("birth_chart/{chartId}") {
        fun createRoute(chartId: Long) = "birth_chart/$chartId"
    }
    object Planets : Screen("planets/{chartId}") {
        fun createRoute(chartId: Long) = "planets/$chartId"
    }
    object Yogas : Screen("yogas/{chartId}") {
        fun createRoute(chartId: Long) = "yogas/$chartId"
    }
    object Dashas : Screen("dashas/{chartId}") {
        fun createRoute(chartId: Long) = "dashas/$chartId"
    }
    object Transits : Screen("transits/{chartId}") {
        fun createRoute(chartId: Long) = "transits/$chartId"
    }
    object Ashtakavarga : Screen("ashtakavarga/{chartId}") {
        fun createRoute(chartId: Long) = "ashtakavarga/$chartId"
    }
    object Panchanga : Screen("panchanga/{chartId}") {
        fun createRoute(chartId: Long) = "panchanga/$chartId"
    }
    object ProfileEdit : Screen("profile_edit/{chartId}") {
        fun createRoute(chartId: Long) = "profile_edit/$chartId"
    }

    // Advanced Calculator Screens
    object Shodashvarga : Screen("shodashvarga/{chartId}") {
        fun createRoute(chartId: Long) = "shodashvarga/$chartId"
    }
    object YoginiDasha : Screen("yogini_dasha/{chartId}") {
        fun createRoute(chartId: Long) = "yogini_dasha/$chartId"
    }
    object Argala : Screen("argala/{chartId}") {
        fun createRoute(chartId: Long) = "argala/$chartId"
    }
    object CharaDasha : Screen("chara_dasha/{chartId}") {
        fun createRoute(chartId: Long) = "chara_dasha/$chartId"
    }
    object BhriguBindu : Screen("bhrigu_bindu/{chartId}") {
        fun createRoute(chartId: Long) = "bhrigu_bindu/$chartId"
    }
    object Predictions : Screen("predictions/{chartId}") {
        fun createRoute(chartId: Long) = "predictions/$chartId"
    }

    // New Advanced Feature Screens
    object AshtottariDasha : Screen("ashtottari_dasha/{chartId}") {
        fun createRoute(chartId: Long) = "ashtottari_dasha/$chartId"
    }
    object SudarshanaChakra : Screen("sudarshana_chakra/{chartId}") {
        fun createRoute(chartId: Long) = "sudarshana_chakra/$chartId"
    }
    object MrityuBhaga : Screen("mrityu_bhaga/{chartId}") {
        fun createRoute(chartId: Long) = "mrityu_bhaga/$chartId"
    }
    object LalKitabRemedies : Screen("lal_kitab/{chartId}") {
        fun createRoute(chartId: Long) = "lal_kitab/$chartId"
    }
    object DivisionalCharts : Screen("divisional_charts/{chartId}") {
        fun createRoute(chartId: Long) = "divisional_charts/$chartId"
    }
    object UpachayaTransit : Screen("upachaya_transit/{chartId}") {
        fun createRoute(chartId: Long) = "upachaya_transit/$chartId"
    }
    object KalachakraDasha : Screen("kalachakra_dasha/{chartId}") {
        fun createRoute(chartId: Long) = "kalachakra_dasha/$chartId"
    }
    object NarayanaDasha : Screen("narayana_dasha/{chartId}") {
        fun createRoute(chartId: Long) = "narayana_dasha/$chartId"
    }
    object Tarabala : Screen("tarabala/{chartId}") {
        fun createRoute(chartId: Long) = "tarabala/$chartId"
    }

    // Arudha Pada (Jaimini) screen
    object ArudhaPada : Screen("arudha_pada/{chartId}") {
        fun createRoute(chartId: Long) = "arudha_pada/$chartId"
    }

    // Graha Yuddha (Planetary War) screen
    object GrahaYuddha : Screen("graha_yuddha/{chartId}") {
        fun createRoute(chartId: Long) = "graha_yuddha/$chartId"
    }

    // Dasha Sandhi (Period Transitions) screen
    object DashaSandhi : Screen("dasha_sandhi/{chartId}") {
        fun createRoute(chartId: Long) = "dasha_sandhi/$chartId"
    }

    // Gochara Vedha (Transit Obstructions) screen
    object GocharaVedha : Screen("gochara_vedha/{chartId}") {
        fun createRoute(chartId: Long) = "gochara_vedha/$chartId"
    }

    // Kemadruma Yoga (Moon Isolation) screen
    object KemadrumaYoga : Screen("kemadruma_yoga/{chartId}") {
        fun createRoute(chartId: Long) = "kemadruma_yoga/$chartId"
    }

    // Panch Mahapurusha Yoga (Five Great Person Yogas) screen
    object PanchMahapurusha : Screen("panch_mahapurusha/{chartId}") {
        fun createRoute(chartId: Long) = "panch_mahapurusha/$chartId"
    }

    // Nitya Yoga (27 Daily Yogas) screen
    object NityaYoga : Screen("nitya_yoga/{chartId}") {
        fun createRoute(chartId: Long) = "nitya_yoga/$chartId"
    }

    // Avastha (Planetary States) screen
    object Avastha : Screen("avastha/{chartId}") {
        fun createRoute(chartId: Long) = "avastha/$chartId"
    }

    // Maraka (Death-Inflicting Planets) screen
    object Maraka : Screen("maraka/{chartId}") {
        fun createRoute(chartId: Long) = "maraka/$chartId"
    }

    // Badhaka (Obstructing Planets) screen
    object Badhaka : Screen("badhaka/{chartId}") {
        fun createRoute(chartId: Long) = "badhaka/$chartId"
    }

    // Vipareeta Raja Yoga (Reverse Raja Yogas) screen
    object VipareetaRajaYoga : Screen("vipareeta_raja_yoga/{chartId}") {
        fun createRoute(chartId: Long) = "vipareeta_raja_yoga/$chartId"
    }

    // Ishta Kashta Phala (Benefic/Malefic Results) screen
    object IshtaKashtaPhala : Screen("ishta_kashta_phala/{chartId}") {
        fun createRoute(chartId: Long) = "ishta_kashta_phala/$chartId"
    }

    // Shoola Dasha (Jaimini Health/Accident Timing) screen
    object ShoolaDasha : Screen("shoola_dasha/{chartId}") {
        fun createRoute(chartId: Long) = "shoola_dasha/$chartId"
    }

    // Ashtavarga Transit Predictions screen
    object AshtavargaTransit : Screen("ashtavarga_transit/{chartId}") {
        fun createRoute(chartId: Long) = "ashtavarga_transit/$chartId"
    }

    object NadiAmsha : Screen("nadi_amsha/{chartId}") {
        fun createRoute(chartId: Long) = "nadi_amsha/$chartId"
    }

    // Kakshya Transit (8-fold division) screen
    object KakshaTransit : Screen("kaksha_transit/{chartId}") {
        fun createRoute(chartId: Long) = "kaksha_transit/$chartId"
    }

    // Jaimini Karaka (Chara Karaka Analysis) screen
    object JaiminiKaraka : Screen("jaimini_karaka/{chartId}") {
        fun createRoute(chartId: Long) = "jaimini_karaka/$chartId"
    }

    // Drig Dasha (Jaimini Longevity system) screen
    object DrigDasha : Screen("drig_dasha/{chartId}") {
        fun createRoute(chartId: Long) = "drig_dasha/$chartId"
    }

    // Saptamsa (D7 Children/Progeny Analysis) screen
    object Saptamsa : Screen("saptamsa/{chartId}") {
        fun createRoute(chartId: Long) = "saptamsa/$chartId"
    }

    object About : Screen("about")
    object DrawCard : Screen("draw_card")

    // AI Astrologer screens
    object AiConversations : Screen("ai_conversations")
    object AiModels : Screen("ai_models")
    object AiChat : Screen("ai_chat/{conversationId}") {
        fun createRoute(conversationId: Long = 0) = "ai_chat/$conversationId"
        fun createNewRoute() = "ai_chat/0"
    }
}

/**
 * Main navigation graph - Redesigned
 *
 * The new navigation structure:
 * - Main: Primary screen with Home, Insights, Settings tabs
 * - ChartInput: Birth data input (unchanged)
 * - ChartAnalysis: Detailed chart analysis with horizontal tabs
 */
@Composable
fun JyotishSakhaNavigation(
    navController: NavHostController,
    themeManager: ThemeManager,
    transitAnalyzer: TransitAnalyzer,
    vedhaCalculator: GocharaVedhaCalculator,
    tarabalaCalculator: TarabalaCalculator,
    viewModel: ChartViewModel = hiltViewModel()
) {
    val savedCharts by viewModel.savedCharts.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val density = LocalDensity.current
    val selectedChartId by viewModel.selectedChartId.collectAsState()

    var currentChart by remember { mutableStateOf<VedicChart?>(null) }

    // Update current chart from UI state
    LaunchedEffect(uiState) {
        if (uiState is com.jyotish.sakha.ui.viewmodel.ChartUiState.Success) {
            currentChart = (uiState as com.jyotish.sakha.ui.viewmodel.ChartUiState.Success).chart
        }
    }

    // Fallback: If currentChart is null but savedCharts exist, load the active or first chart
    LaunchedEffect(selectedChartId, savedCharts) {
        if (currentChart == null) {
            val chartId = selectedChartId ?: savedCharts.firstOrNull()?.id
            if (chartId != null) {
                viewModel.loadChart(chartId)
            }
        }
    }

    // Set once, for every destination in the graph. Individual `composable`
    // calls can still override a slot, but none need to — the whole app should
    // push and pop with the same gesture.
    NavHost(
        navController = navController,
        startDestination = Screen.Main.route,
        enterTransition = { JyotishMotion.navEnter() },
        exitTransition = { JyotishMotion.navExit() },
        popEnterTransition = { JyotishMotion.navPopEnter() },
        popExitTransition = { JyotishMotion.navPopExit() }
    ) {
        // Main screen with bottom navigation
        composable(Screen.Main.route) {
            fun navigateToFeature(route: String) {
                navController.navigate(route)
            }

            fun navigateWithId(screen: Screen, chartId: Long? = selectedChartId) {
                chartId?.let { id ->
                    navController.navigate(screen.route.replace("{chartId}", id.toString()))
                }
            }

            MainScreen(
                viewModel = viewModel,
                themeManager = themeManager,
                savedCharts = savedCharts,
                currentChart = currentChart,
                selectedChartId = selectedChartId,
                onChartSelected = viewModel::loadChart,
                onAddNewChart = { navigateToFeature(Screen.ChartInput.route) },
                onNavigateToChartAnalysis = { feature ->
                    selectedChartId?.let { chartId ->
                        navController.navigate(Screen.ChartAnalysis.createRoute(chartId, feature))
                    }
                },
                onNavigateToMatchmaking = { navigateToFeature(Screen.Matchmaking.route) },
                onNavigateToDrawCard = { navigateToFeature(Screen.DrawCard.route) },
                onNavigateToMuhurta = { navigateToFeature(Screen.Muhurta.route) },
                onNavigateToRemedies = { navigateWithId(Screen.Remedies) },
                onNavigateToVarshaphala = { navigateWithId(Screen.Varshaphala) },
                onNavigateToPrashna = { navigateToFeature(Screen.Prashna.route) },
                onNavigateToBirthChart = { navigateWithId(Screen.BirthChart) },
                onNavigateToPlanets = { navigateWithId(Screen.Planets) },
                onNavigateToYogas = { navigateWithId(Screen.Yogas) },
                onNavigateToDashas = { navigateWithId(Screen.Dashas) },
                onNavigateToTransits = { navigateWithId(Screen.Transits) },
                onNavigateToAshtakavarga = { navigateWithId(Screen.Ashtakavarga) },
                onNavigateToPanchanga = { navigateWithId(Screen.Panchanga) },
                onNavigateToProfileEdit = { chartId -> navigateWithId(Screen.ProfileEdit, chartId) },
                onNavigateToKakshaTransit = { chartId -> navigateWithId(Screen.KakshaTransit, chartId) },
                onNavigateToNadiAmsha = { chartId -> navigateWithId(Screen.NadiAmsha, chartId) },
                onNavigateToSynastry = { navigateToFeature(Screen.Synastry.route) },
                onNavigateToNakshatra = { navigateWithId(Screen.Nakshatra) },
                onNavigateToShadbala = { navigateWithId(Screen.Shadbala) },
                onNavigateToShodashvarga = { navigateWithId(Screen.Shodashvarga) },
                onNavigateToYoginiDasha = { navigateWithId(Screen.YoginiDasha) },
                onNavigateToArgala = { navigateWithId(Screen.Argala) },
                onNavigateToCharaDasha = { navigateWithId(Screen.CharaDasha) },
                onNavigateToBhriguBindu = { navigateWithId(Screen.BhriguBindu) },
                onNavigateToPredictions = { navigateWithId(Screen.Predictions) },
                onNavigateToAshtottariDasha = { navigateWithId(Screen.AshtottariDasha) },
                onNavigateToSudarshanaChakra = { navigateWithId(Screen.SudarshanaChakra) },
                onNavigateToMrityuBhaga = { navigateWithId(Screen.MrityuBhaga) },
                onNavigateToLalKitab = { navigateWithId(Screen.LalKitabRemedies) },
                onNavigateToDivisionalCharts = { navigateWithId(Screen.DivisionalCharts) },
                onNavigateToUpachayaTransit = { navigateWithId(Screen.UpachayaTransit) },
                onNavigateToKalachakraDasha = { navigateWithId(Screen.KalachakraDasha) },
                onNavigateToNarayanaDasha = { navigateWithId(Screen.NarayanaDasha) },
                onNavigateToTarabala = { navigateWithId(Screen.Tarabala) },
                onNavigateToArudhaPada = { navigateWithId(Screen.ArudhaPada) },
                onNavigateToGrahaYuddha = { navigateWithId(Screen.GrahaYuddha) },
                onNavigateToDashaSandhi = { navigateWithId(Screen.DashaSandhi) },
                onNavigateToGocharaVedha = { navigateWithId(Screen.GocharaVedha) },
                onNavigateToKemadrumaYoga = { navigateWithId(Screen.KemadrumaYoga) },
                onNavigateToPanchMahapurusha = { navigateWithId(Screen.PanchMahapurusha) },
                onNavigateToNityaYoga = { navigateWithId(Screen.NityaYoga) },
                onNavigateToAvastha = { navigateWithId(Screen.Avastha) },
                onNavigateToMaraka = { navigateWithId(Screen.Maraka) },
                onNavigateToBadhaka = { navigateWithId(Screen.Badhaka) },
                onNavigateToVipareetaRajaYoga = { navigateWithId(Screen.VipareetaRajaYoga) },
                onNavigateToIshtaKashtaPhala = { navigateWithId(Screen.IshtaKashtaPhala) },
                onNavigateToShoolaDasha = { navigateWithId(Screen.ShoolaDasha) },
                onNavigateToAshtavargaTransit = { navigateWithId(Screen.AshtavargaTransit) },
                onNavigateToSarvatobhadraChakra = { navigateWithId(Screen.SarvatobhadraChakra) },
                onNavigateToDrigBala = { navigateWithId(Screen.DrigBala) },
                onNavigateToSthanaBala = { navigateWithId(Screen.SthanaBala) },
                onNavigateToKalaBala = { navigateWithId(Screen.KalaBala) },
                onNavigateToSaham = { navigateWithId(Screen.Saham) },
                onNavigateToNativeAnalysis = { navigateWithId(Screen.NativeAnalysis) },
                onNavigateToJaiminiKaraka = { navigateWithId(Screen.JaiminiKaraka) },
                onNavigateToDrigDasha = { navigateWithId(Screen.DrigDasha) },
                onNavigateToSaptamsa = { navigateWithId(Screen.Saptamsa) },
                onNavigateToAbout = { navigateToFeature(Screen.About.route) },
                onNavigateToAiChat = { navigateToFeature(Screen.AiConversations.route) },
                onExportChart = { format ->
                    currentChart?.let { chart ->
                        when (format) {
                            ExportFormat.PDF -> viewModel.exportChartToPdf(chart, density)
                            ExportFormat.IMAGE -> viewModel.exportChartToImage(chart, density)
                            ExportFormat.JSON -> viewModel.exportChartToJson(chart)
                            ExportFormat.CSV -> viewModel.exportChartToCsv(chart)
                            ExportFormat.TEXT -> viewModel.exportChartToText(chart)
                        }
                    }
                }
            )
        }

        // Chart input screen (unchanged functionality, same screen)
        composable(Screen.ChartInput.route) {
            ChartInputScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    viewModel.resetState()
                    navController.popBackStack()
                },
                onChartCalculated = {
                    // After chart is saved, navigate back and it will auto-select
                    viewModel.resetState()
                    navController.popBackStack()
                }
            )
        }

        // Chart analysis screen with feature parameter
        chartComposable(
            route = Screen.ChartAnalysis.route,
            extraArguments = listOf(navArgument("feature") { type = NavType.StringType }),
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { chartId, backStackEntry ->
            val featureName = backStackEntry.arguments?.getString("feature") ?: InsightFeature.FULL_CHART.name
            val feature = try {
                InsightFeature.valueOf(featureName)
            } catch (e: Exception) {
                InsightFeature.FULL_CHART
            }

            currentChart?.let { chart ->
                ChartAnalysisScreen(
                    chart = chart,
                    initialFeature = feature,
                    viewModel = viewModel,
                    onBack = {
                        navController.popBackStack()
                    },
                    onNavigateToDetailedYoga = { yoga ->
                        when {
                            yoga.detailedResult is com.jyotish.sakha.ephemeris.KemadrumaYogaCalculator.KemadrumaAnalysis -> {
                                navController.navigate(Screen.KemadrumaYoga.createRoute(chartId))
                            }
                            yoga.detailedResult is com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator.MahapurushaYoga -> {
                                navController.navigate(Screen.PanchMahapurusha.createRoute(chartId))
                            }
                            yoga.detailedResult is com.jyotish.sakha.ephemeris.VipareetaRajaYogaCalculator.VipareetaYoga -> {
                                navController.navigate(Screen.VipareetaRajaYoga.createRoute(chartId))
                            }
                        }
                    }
                )
            }
        }

        // Matchmaking screen
        composable(Screen.Matchmaking.route) {
            MatchmakingScreen(
                savedCharts = savedCharts,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        // Muhurta screen
        composable(Screen.Muhurta.route) {
            MuhurtaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Draw a card
        composable(Screen.DrawCard.route) {
            com.jyotish.sakha.ui.screen.DrawCardScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // About screen
        composable(Screen.About.route) {
            com.jyotish.sakha.ui.screen.main.AboutScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // Remedies screen
        chartComposable(
            route = Screen.Remedies.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            RemediesScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Varshaphala screen
        chartComposable(
            route = Screen.Varshaphala.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            VarshaphalaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Prashna (Horary) screen
        composable(Screen.Prashna.route) {
            PrashnaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Birth Chart screen
        chartComposable(
            route = Screen.BirthChart.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            // Use theme-aware chart renderer
            val isDarkTheme = AppTheme.current.isDark
            val themeAwareChartRenderer = remember(isDarkTheme) {
                viewModel.getChartRenderer(isDarkTheme)
            }

            BirthChartScreen(
                chart = currentChart,
                chartRenderer = themeAwareChartRenderer,
                onBack = { navController.popBackStack() }
            )
        }

        // Planets screen
        chartComposable(
            route = Screen.Planets.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            PlanetsScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Yogas screen
        chartComposable(
            route = Screen.Yogas.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { chartId, _ ->
            YogasScreenRedesigned(
                chart = currentChart,
                onBack = { navController.popBackStack() },
                onNavigateToDetailedYoga = { yoga ->
                    when {
                        yoga.detailedResult is com.jyotish.sakha.ephemeris.KemadrumaYogaCalculator.KemadrumaAnalysis -> {
                            navController.navigate(Screen.KemadrumaYoga.createRoute(chartId))
                        }
                        yoga.detailedResult is com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator.MahapurushaYoga -> {
                            navController.navigate(Screen.PanchMahapurusha.createRoute(chartId))
                        }
                        yoga.detailedResult is com.jyotish.sakha.ephemeris.VipareetaRajaYogaCalculator.VipareetaYoga -> {
                            navController.navigate(Screen.VipareetaRajaYoga.createRoute(chartId))
                        }
                    }
                }
            )
        }

        // Dashas screen
        chartComposable(
            route = Screen.Dashas.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            VimsottariDashaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Transits screen
        chartComposable(
            route = Screen.Transits.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            TransitsScreenRedesigned(
                chart = currentChart,
                transitAnalyzer = transitAnalyzer,
                onBack = { navController.popBackStack() }
            )
        }

        // Ashtakavarga screen
        chartComposable(
            route = Screen.Ashtakavarga.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            AshtakavargaScreenRedesigned(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Panchanga screen
        chartComposable(
            route = Screen.Panchanga.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            PanchangaScreenRedesigned(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Profile Edit screen - uses ChartInputScreen in edit mode
        chartComposable(
            route = Screen.ProfileEdit.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { chartId, _ ->
            ChartInputScreen(
                viewModel = viewModel,
                editChartId = chartId,
                onNavigateBack = {
                    viewModel.resetState()
                    navController.popBackStack()
                },
                onChartCalculated = {
                    viewModel.resetState()
                    navController.popBackStack()
                }
            )
        }

        // Synastry (Chart Comparison) screen
        composable(Screen.Synastry.route) {
            SynastryScreen(
                savedCharts = savedCharts,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        // Nakshatra Analysis screen
        chartComposable(
            route = Screen.Nakshatra.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            NakshatraScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Shadbala Analysis screen
        chartComposable(
            route = Screen.Shadbala.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            ShadbalaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Shodashvarga (16-divisional charts) screen
        chartComposable(
            route = Screen.Shodashvarga.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            ShodashvargaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Yogini Dasha screen
        chartComposable(
            route = Screen.YoginiDasha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            YoginiDashaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Argala (Jaimini Intervention) screen
        chartComposable(
            route = Screen.Argala.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            ArgalaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Chara Dasha (Jaimini Sign-based) screen
        chartComposable(
            route = Screen.CharaDasha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            CharaDashaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Bhrigu Bindu (Karmic Destiny Point) screen
        chartComposable(
            route = Screen.BhriguBindu.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            BhriguBinduScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Predictions (Comprehensive Life Analysis) screen
        chartComposable(
            route = Screen.Predictions.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            PredictionsScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Ashtottari Dasha screen
        chartComposable(
            route = Screen.AshtottariDasha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            AshtottariDashaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Sudarshana Chakra Dasha screen
        chartComposable(
            route = Screen.SudarshanaChakra.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            SudarshanaChakraScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Mrityu Bhaga Analysis screen
        chartComposable(
            route = Screen.MrityuBhaga.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            MrityuBhagaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Lal Kitab Remedies screen
        chartComposable(
            route = Screen.LalKitabRemedies.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            LalKitabRemediesScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Divisional Charts Analysis screen
        chartComposable(
            route = Screen.DivisionalCharts.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            // Use theme-aware chart renderer
            val isDarkTheme = AppTheme.current.isDark
            val themeAwareChartRenderer = remember(isDarkTheme) {
                viewModel.getChartRenderer(isDarkTheme)
            }

            DivisionalChartsScreen(
                chart = currentChart,
                chartRenderer = themeAwareChartRenderer,
                onBack = { navController.popBackStack() }
            )
        }

        // Upachaya Transit screen
        chartComposable(
            route = Screen.UpachayaTransit.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            UpachayaTransitScreen(
                chart = currentChart,
                transitPositions = currentChart?.planetPositions ?: emptyList(),
                onBack = { navController.popBackStack() }
            )
        }

        // Kalachakra Dasha screen
        chartComposable(
            route = Screen.KalachakraDasha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            KalachakraDashaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Narayana Dasha screen
        chartComposable(
            route = Screen.NarayanaDasha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            NarayanaDashaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Tarabala & Chandrabala Analysis screen
        chartComposable(
            route = Screen.Tarabala.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            TarabalaScreen(
                chart = currentChart,
                tarabalaCalculator = tarabalaCalculator,
                onBack = { navController.popBackStack() }
            )
        }

        // Arudha Pada (Jaimini) screen
        chartComposable(
            route = Screen.ArudhaPada.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            ArudhaPadaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Graha Yuddha (Planetary War) screen
        chartComposable(
            route = Screen.GrahaYuddha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            GrahaYuddhaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Dasha Sandhi (Period Transitions) screen
        chartComposable(
            route = Screen.DashaSandhi.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            DashaSandhiScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Gochara Vedha (Transit Obstructions) screen
        chartComposable(
            route = Screen.GocharaVedha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            GocharaVedhaScreen(
                chart = currentChart,
                vedhaCalculator = vedhaCalculator,
                onBack = { navController.popBackStack() }
            )
        }

        // Kemadruma Yoga (Moon Isolation) screen
        chartComposable(
            route = Screen.KemadrumaYoga.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            KemadrumaYogaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Panch Mahapurusha Yoga (Five Great Person Yogas) screen
        chartComposable(
            route = Screen.PanchMahapurusha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            PanchMahapurushaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Nitya Yoga (27 Daily Yogas) screen
        chartComposable(
            route = Screen.NityaYoga.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            NityaYogaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Avastha (Planetary States) screen
        chartComposable(
            route = Screen.Avastha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            AvasthaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Maraka (Death-Inflicting Planets) screen
        chartComposable(
            route = Screen.Maraka.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            MarakaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Badhaka (Obstructing Planets) screen
        chartComposable(
            route = Screen.Badhaka.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            BadhakaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Vipareeta Raja Yoga (Reverse Raja Yogas) screen
        chartComposable(
            route = Screen.VipareetaRajaYoga.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            VipareetaRajaYogaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Ishta Kashta Phala (Benefic/Malefic Results) screen
        chartComposable(
            route = Screen.IshtaKashtaPhala.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            IshtaKashtaPhalaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Shoola Dasha (Jaimini Health/Accident Timing) screen
        chartComposable(
            route = Screen.ShoolaDasha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            ShoolaDashaScreen(
                chart = currentChart,
                onBack = { navController.popBackStack() }
            )
        }

        // Ashtavarga Transit Predictions screen
        chartComposable(
            route = Screen.AshtavargaTransit.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            AshtavargaTransitScreen(
                chart = currentChart,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Kakshya Transit screen
        chartComposable(
            route = Screen.KakshaTransit.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            KakshaTransitScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        chartComposable(
            route = Screen.NadiAmsha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            NadiAmshaScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // ===================================
        // NEW SHADBALA SCREENS
        // ===================================

        // Sarvatobhadra Chakra screen
        chartComposable(
            route = Screen.SarvatobhadraChakra.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            SarvatobhadraChakraScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // Drig Bala screen
        chartComposable(
            route = Screen.DrigBala.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            DrigBalaScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // Sthana Bala screen
        chartComposable(
            route = Screen.SthanaBala.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            SthanaBalaScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // Kala Bala screen
        chartComposable(
            route = Screen.KalaBala.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            KalaBalaScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // Saham (Arabic Parts) screen
        chartComposable(
            route = Screen.Saham.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            SahamScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // Native Analysis (Comprehensive Profile) screen
        chartComposable(
            route = Screen.NativeAnalysis.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            NativeAnalysisScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // Jaimini Karaka (Chara Karaka Analysis) screen
        chartComposable(
            route = Screen.JaiminiKaraka.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            JaiminiKarakaScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // Drig Dasha (Jaimini Longevity system) screen
        chartComposable(
            route = Screen.DrigDasha.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            DrigDashaScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // Saptamsa (D7 Children/Progeny Analysis) screen
        chartComposable(
            route = Screen.Saptamsa.route,
            selectedChartId = selectedChartId,
            viewModel = viewModel,
            onBack = { navController.popBackStack() }
        ) { _, _ ->
            SaptamsaScreen(chart = currentChart, onBack = { navController.popBackStack() })
        }

        // AI Conversations list screen
        composable(Screen.AiConversations.route) {
            val chatViewModel: ChatViewModel = hiltViewModel()
            val conversations by chatViewModel.conversations.collectAsState()

            ConversationsScreen(
                conversations = conversations,
                onConversationClick = { conversationId ->
                    navController.navigate(Screen.AiChat.createRoute(conversationId))
                },
                onNewConversation = {
                    navController.navigate(Screen.AiChat.createNewRoute())
                },
                onDeleteConversation = { conversationId ->
                    chatViewModel.deleteConversation(conversationId)
                },
                onBack = { navController.popBackStack() }
            )
        }

        // AI Chat screen
        composable(
            route = Screen.AiChat.route,
            arguments = listOf(navArgument("conversationId") { type = NavType.LongType })
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getLong("conversationId") ?: 0L
            val chatViewModel: ChatViewModel = hiltViewModel()
            val chatState by chatViewModel.uiState.collectAsState()
            val conversations by chatViewModel.conversations.collectAsState()

            val providerConfigs by chatViewModel.providerConfigs.collectAsState()
            val availableProviders = remember(providerConfigs) {
                providerConfigs.map { com.jyotish.sakha.data.ai.provider.ProviderInfo.fromConfig(it) }
            }
            val availableModels = remember(providerConfigs, chatState.providerId) {
                providerConfigs.firstOrNull { it.id == chatState.providerId }?.models ?: emptyList()
            }

            LaunchedEffect(conversationId) {
                if (conversationId > 0) {
                    chatViewModel.loadConversation(conversationId)
                }
                chatViewModel.setCurrentProfileId(selectedChartId)
            }

            AiChatScreen(
                messages = chatState.messages,
                isProcessing = chatState.isProcessing,
                processingStep = chatState.processingStep,
                processingToolName = chatState.processingToolName,
                processingStatus = chatState.processingStatus,
                error = chatState.error,
                conversationTitle = chatState.conversationTitle,
                providerId = chatState.providerId,
                modelId = chatState.modelId,
                availableProviders = availableProviders,
                availableModels = availableModels,
                onSendMessage = { text -> chatViewModel.sendMessage(text) },
                onSelectProvider = { providerId -> chatViewModel.selectProvider(providerId) },
                onSelectModel = { modelId -> chatViewModel.selectModel(modelId) },
                onBack = { navController.popBackStack() },
                onNewConversation = {
                    chatViewModel.createNewConversation()
                    navController.navigate(Screen.AiChat.createNewRoute())
                },
                onDismissError = { chatViewModel.clearError() },
                onCancelProcessing = { chatViewModel.cancelProcessing() },
                steps = chatState.steps,
                streamText = chatState.streamText,
                startedAt = chatState.startedAt,
                onOpenModels = { navController.navigate(Screen.AiModels.route) }
            )
        }

        composable(Screen.AiModels.route) { entry ->
            val parent = remember(entry) { navController.getBackStackEntry(Screen.AiChat.route) }
            val chatViewModel: ChatViewModel = hiltViewModel(parent)
            val chatState by chatViewModel.uiState.collectAsState()
            val providerConfigs by chatViewModel.providerConfigs.collectAsState()
            val generationSettings by chatViewModel.generationSettings.collectAsState()
            val fetchingProviderId by chatViewModel.fetchingProviderId.collectAsState()
            val providerStatusMessage by chatViewModel.providerStatusMessage.collectAsState()
            com.jyotish.sakha.ui.screen.ai.AiModelsScreen(
                providers = providerConfigs,
                currentProviderId = chatState.providerId,
                currentModelId = chatState.modelId,
                settings = generationSettings,
                fetchingProviderId = fetchingProviderId,
                statusMessage = providerStatusMessage,
                onSelect = { p, m -> chatViewModel.selectProviderAndModel(p, m) },
                onUpdateProvider = { chatViewModel.updateProvider(it) },
                onAddCustomProvider = { name, baseUrl, apiKey, protocol, initialModel ->
                    chatViewModel.addCustomProvider(name, baseUrl, apiKey, protocol, initialModel)
                },
                onDeleteCustomProvider = { chatViewModel.deleteCustomProvider(it) },
                onFetchModels = { chatViewModel.fetchModels(it) },
                onAddCustomModel = { pId, mId, label, thinking, tools, protoOverride ->
                    chatViewModel.addCustomModel(pId, mId, label, thinking, tools, protocolOverride = protoOverride)
                },
                onRemoveModel = { pId, mId -> chatViewModel.removeModel(pId, mId) },
                onUpdateSettings = { chatViewModel.updateSettings(it) },
                onResetSettings = { chatViewModel.resetSettings() },
                onDismissStatus = { chatViewModel.clearProviderStatusMessage() },
                onBack = { navController.popBackStack() }
            )
        }

    }
}

private fun NavGraphBuilder.chartComposable(
    route: String,
    extraArguments: List<NamedNavArgument> = emptyList(),
    selectedChartId: Long?,
    viewModel: ChartViewModel,
    onBack: () -> Unit,
    content: @Composable (chartId: Long, backStackEntry: NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        arguments = listOf(navArgument("chartId") { type = NavType.LongType }) + extraArguments
    ) { backStackEntry ->
        val rawChartId = backStackEntry.arguments?.let { args ->
            if (args.containsKey("chartId")) args.getLong("chartId", -1L) else null
        }
        val chartId = rawChartId?.takeIf { it > 0L }

        if (chartId == null) {
            InvalidChartFallback(onBack = onBack)
        } else {
            LaunchedEffect(chartId) {
                if (selectedChartId != chartId) {
                    viewModel.loadChart(chartId)
                }
            }
            content(chartId, backStackEntry)
        }
    }
}

@Composable
private fun InvalidChartFallback(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        JyotishPageHeader(
            title = stringResource(StringKeyDashboard.DASH_ERROR_TITLE),
            onBack = onBack
        )
        JyotishEmptyState(
            title = stringResource(StringKey.DASHA_NO_CHART_SELECTED),
            subtitle = stringResource(StringKeyAshtamangala.ERROR_NO_CHART),
            icon = Icons.Outlined.ErrorOutline,
            modifier = Modifier.weight(1f),
            action = {
                JyotishButton(
                    text = stringResource(StringKey.BTN_GO_BACK),
                    onClick = onBack,
                    modifier = Modifier.widthIn(max = 220.dp)
                )
            }
        )
    }
}
