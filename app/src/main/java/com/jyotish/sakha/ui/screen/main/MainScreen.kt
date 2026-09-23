package com.jyotish.sakha.ui.screen.main

import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.R
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.repository.SavedChart
import com.jyotish.sakha.data.preferences.ThemeManager
import androidx.compose.foundation.shape.RoundedCornerShape
import com.jyotish.sakha.ui.components.common.pressableCard
import com.jyotish.sakha.ui.components.ProfileHeaderRow
import com.jyotish.sakha.ui.components.ProfileSwitcherBottomSheet
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishMotion
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.viewmodel.ChartUiState
import com.jyotish.sakha.ui.viewmodel.ChartViewModel
import kotlinx.coroutines.launch

/**
 * Main Screen with Bottom Navigation
 *
 * Neo-Vedic "Ethereal Vedic Grid" design:
 * - Flat parchment top bar with JyotishSakha logo + logotype
 * - Minimal bottom navigation with hairline top border
 * - Space Grotesk labels, Vedic Gold active indicator
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ChartViewModel,
    themeManager: ThemeManager,
    savedCharts: List<SavedChart>,
    currentChart: VedicChart?,
    selectedChartId: Long?,
    onChartSelected: (Long) -> Unit,
    onAddNewChart: () -> Unit,
    onNavigateToChartAnalysis: (InsightFeature) -> Unit,
    onNavigateToMatchmaking: () -> Unit = {},
    onNavigateToMuhurta: () -> Unit = {},
    onNavigateToRemedies: () -> Unit = {},
    onNavigateToVarshaphala: () -> Unit = {},
    onNavigateToPrashna: (Long) -> Unit = {},
    onNavigateToBirthChart: () -> Unit = {},
    onNavigateToPlanets: () -> Unit = {},
    onNavigateToYogas: () -> Unit = {},
    onNavigateToDashas: () -> Unit = {},
    onNavigateToTransits: () -> Unit = {},
    onNavigateToAshtakavarga: () -> Unit = {},
    onNavigateToPanchanga: () -> Unit = {},
    onNavigateToProfileEdit: (Long) -> Unit = {},
    onNavigateToSynastry: () -> Unit = {},
    onNavigateToNakshatra: () -> Unit = {},
    onNavigateToShadbala: () -> Unit = {},
    onNavigateToShodashvarga: () -> Unit = {},
    onNavigateToYoginiDasha: () -> Unit = {},
    onNavigateToArgala: () -> Unit = {},
    onNavigateToCharaDasha: () -> Unit = {},
    onNavigateToBhriguBindu: () -> Unit = {},
    onNavigateToPredictions: () -> Unit = {},
    onNavigateToAshtottariDasha: () -> Unit = {},
    onNavigateToSudarshanaChakra: () -> Unit = {},
    onNavigateToMrityuBhaga: () -> Unit = {},
    onNavigateToLalKitab: () -> Unit = {},
    onNavigateToDivisionalCharts: () -> Unit = {},
    onNavigateToUpachayaTransit: () -> Unit = {},
    onNavigateToKalachakraDasha: () -> Unit = {},
    onNavigateToTarabala: () -> Unit = {},
    onNavigateToArudhaPada: () -> Unit = {},
    onNavigateToGrahaYuddha: () -> Unit = {},
    onNavigateToDashaSandhi: () -> Unit = {},
    onNavigateToGocharaVedha: () -> Unit = {},
    onNavigateToKemadrumaYoga: () -> Unit = {},
    onNavigateToPanchMahapurusha: () -> Unit = {},
    onNavigateToNityaYoga: () -> Unit = {},
    onNavigateToAvastha: () -> Unit = {},
    onNavigateToMaraka: () -> Unit = {},
    onNavigateToBadhaka: () -> Unit = {},
    onNavigateToVipareetaRajaYoga: () -> Unit = {},
    onNavigateToIshtaKashtaPhala: () -> Unit = {},
    onNavigateToShoolaDasha: () -> Unit = {},
    onNavigateToNarayanaDasha: () -> Unit = {},
    onNavigateToAshtavargaTransit: () -> Unit = {},
    onNavigateToSarvatobhadraChakra: () -> Unit = {},
    onNavigateToDrigBala: () -> Unit = {},
    onNavigateToSthanaBala: () -> Unit = {},
    onNavigateToKalaBala: () -> Unit = {},
    onNavigateToSaham: () -> Unit = {},
    onNavigateToNativeAnalysis: () -> Unit = {},
    onNavigateToKakshaTransit: (Long) -> Unit = {},
    onNavigateToNadiAmsha: (Long) -> Unit = {},
    onNavigateToJaiminiKaraka: () -> Unit = {},
    onNavigateToDrigDasha: () -> Unit = {},
    onNavigateToSaptamsa: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onNavigateToAiChat: () -> Unit = {},
    onExportChart: (ExportFormat) -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showProfileSwitcher by remember { mutableStateOf(false) }
    val profileSheetState = rememberModalBottomSheetState()
    val language = LocalLanguage.current
    val colors = AppTheme.current

    // Observe UI state for export feedback
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Track the last export state for proper snackbar styling
    var lastExportState by remember { mutableStateOf<ChartUiState?>(null) }

    // Show snackbar for export states
    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is ChartUiState.Exporting -> {
                lastExportState = state
                snackbarHostState.showSnackbar(
                    message = state.message,
                    duration = SnackbarDuration.Indefinite
                )
            }
            is ChartUiState.Exported -> {
                lastExportState = state
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = state.message,
                    duration = SnackbarDuration.Short
                )
                kotlinx.coroutines.delay(100)
                viewModel.resetState()
            }
            is ChartUiState.Error -> {
                lastExportState = state
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = state.message,
                    duration = SnackbarDuration.Long
                )
                viewModel.resetState()
            }
            else -> {
                snackbarHostState.currentSnackbarData?.dismiss()
                if (uiState is ChartUiState.Success || uiState is ChartUiState.Initial) {
                    lastExportState = null
                }
            }
        }
    }

    // Find the current SavedChart for display
    val currentSavedChart = savedCharts.find { it.id == selectedChartId }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                val effectiveState = lastExportState ?: uiState
                Snackbar(
                    snackbarData = data,
                    containerColor = when (effectiveState) {
                        is ChartUiState.Error -> colors.ErrorColor
                        is ChartUiState.Exported -> colors.SuccessColor
                        else -> colors.CardBackground
                    },
                    contentColor = when (effectiveState) {
                        is ChartUiState.Error, is ChartUiState.Exported -> colors.TextPrimary
                        else -> colors.TextSecondary
                    },
                    actionColor = colors.AccentGold
                )
            }
        },
        containerColor = colors.ScreenBackground,
        topBar = {
            JyotishTopBar(
                currentChart = currentSavedChart,
                onProfileClick = { showProfileSwitcher = true },
                onAiClick = onNavigateToAiChat
            )
        },
        bottomBar = {
            JyotishBottomNavigation(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Tabs swap in place, so they fade through rather than slide:
            // nothing moved, only the content changed.
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { JyotishMotion.fadeThrough() },
                label = "main-tab"
            ) { tab ->
                when (tab) {
                    MainTab.HOME -> {
                        HomeTab(
                            chart = currentChart,
                            onAddNewChart = onAddNewChart,
                            onFeatureClick = { feature ->
                                if (feature.isImplemented) {
                                    when (feature) {
                                        InsightFeature.MATCHMAKING -> onNavigateToMatchmaking()
                                        InsightFeature.MUHURTA -> onNavigateToMuhurta()
                                        InsightFeature.PRASHNA -> selectedChartId?.let { onNavigateToPrashna(it) } ?: onNavigateToPrashna(0L)
                                        InsightFeature.CHART_COMPARISON -> onNavigateToSynastry()
                                        InsightFeature.KAKSHYA_TRANSIT -> selectedChartId?.let { onNavigateToKakshaTransit(it) }
                                        InsightFeature.NADI_AMSHA -> selectedChartId?.let { onNavigateToNadiAmsha(it) }
                                        InsightFeature.FULL_CHART -> if (currentChart != null) onNavigateToBirthChart()
                                        InsightFeature.PLANETS -> if (currentChart != null) onNavigateToPlanets()
                                        InsightFeature.YOGAS -> if (currentChart != null) onNavigateToYogas()
                                        InsightFeature.DASHAS -> if (currentChart != null) onNavigateToDashas()
                                        InsightFeature.TRANSITS -> if (currentChart != null) onNavigateToTransits()
                                        InsightFeature.ASHTAKAVARGA -> if (currentChart != null) onNavigateToAshtakavarga()
                                        InsightFeature.PANCHANGA -> if (currentChart != null) onNavigateToPanchanga()
                                        InsightFeature.REMEDIES -> if (currentChart != null) onNavigateToRemedies()
                                        InsightFeature.VARSHAPHALA -> if (currentChart != null) onNavigateToVarshaphala()
                                        InsightFeature.NAKSHATRA_ANALYSIS -> if (currentChart != null) onNavigateToNakshatra()
                                        InsightFeature.SHADBALA -> if (currentChart != null) onNavigateToShadbala()
                                        InsightFeature.SHODASHVARGA -> if (currentChart != null) onNavigateToShodashvarga()
                                        InsightFeature.YOGINI_DASHA -> if (currentChart != null) onNavigateToYoginiDasha()
                                        InsightFeature.ARGALA -> if (currentChart != null) onNavigateToArgala()
                                        InsightFeature.CHARA_DASHA -> if (currentChart != null) onNavigateToCharaDasha()
                                        InsightFeature.BHRIGU_BINDU -> if (currentChart != null) onNavigateToBhriguBindu()
                                        InsightFeature.PREDICTIONS -> if (currentChart != null) onNavigateToPredictions()
                                        InsightFeature.ASHTOTTARI_DASHA -> if (currentChart != null) onNavigateToAshtottariDasha()
                                        InsightFeature.SUDARSHANA_CHAKRA -> if (currentChart != null) onNavigateToSudarshanaChakra()
                                        InsightFeature.MRITYU_BHAGA -> if (currentChart != null) onNavigateToMrityuBhaga()
                                        InsightFeature.LAL_KITAB -> if (currentChart != null) onNavigateToLalKitab()
                                        InsightFeature.DIVISIONAL_CHARTS -> if (currentChart != null) onNavigateToDivisionalCharts()
                                        InsightFeature.UPACHAYA_TRANSIT -> if (currentChart != null) onNavigateToUpachayaTransit()
                                        InsightFeature.KALACHAKRA_DASHA -> if (currentChart != null) onNavigateToKalachakraDasha()
                                        InsightFeature.NARAYANA_DASHA -> if (currentChart != null) onNavigateToNarayanaDasha()
                                        InsightFeature.TARABALA -> if (currentChart != null) onNavigateToTarabala()
                                        InsightFeature.ARUDHA_PADA -> if (currentChart != null) onNavigateToArudhaPada()
                                        InsightFeature.GRAHA_YUDDHA -> if (currentChart != null) onNavigateToGrahaYuddha()
                                        InsightFeature.DASHA_SANDHI -> if (currentChart != null) onNavigateToDashaSandhi()
                                        InsightFeature.GOCHARA_VEDHA -> if (currentChart != null) onNavigateToGocharaVedha()
                                        InsightFeature.KEMADRUMA_YOGA -> if (currentChart != null) onNavigateToKemadrumaYoga()
                                        InsightFeature.PANCH_MAHAPURUSHA -> if (currentChart != null) onNavigateToPanchMahapurusha()
                                        InsightFeature.NITYA_YOGA -> if (currentChart != null) onNavigateToNityaYoga()
                                        InsightFeature.AVASTHA -> if (currentChart != null) onNavigateToAvastha()
                                        InsightFeature.MARAKA -> if (currentChart != null) onNavigateToMaraka()
                                        InsightFeature.BADHAKA -> if (currentChart != null) onNavigateToBadhaka()
                                        InsightFeature.VIPAREETA_RAJA_YOGA -> if (currentChart != null) onNavigateToVipareetaRajaYoga()
                                        InsightFeature.ISHTA_KASHTA_PHALA -> if (currentChart != null) onNavigateToIshtaKashtaPhala()
                                        InsightFeature.SHOOLA_DASHA -> if (currentChart != null) onNavigateToShoolaDasha()
                                        InsightFeature.ASHTAVARGA_TRANSIT -> if (currentChart != null) onNavigateToAshtavargaTransit()
                                        InsightFeature.SARVATOBHADRA_CHAKRA -> if (currentChart != null) onNavigateToSarvatobhadraChakra()
                                        InsightFeature.DRIG_BALA -> if (currentChart != null) onNavigateToDrigBala()
                                        InsightFeature.STHANA_BALA -> if (currentChart != null) onNavigateToSthanaBala()
                                        InsightFeature.KALA_BALA -> if (currentChart != null) onNavigateToKalaBala()
                                        InsightFeature.SAHAM -> if (currentChart != null) onNavigateToSaham()
                                        InsightFeature.NATIVE_ANALYSIS -> if (currentChart != null) onNavigateToNativeAnalysis()
                                        InsightFeature.JAIMINI_KARAKA -> if (currentChart != null) onNavigateToJaiminiKaraka()
                                        InsightFeature.DRIG_DASHA -> if (currentChart != null) onNavigateToDrigDasha()
                                        InsightFeature.SAPTAMSA -> if (currentChart != null) onNavigateToSaptamsa()
                                        InsightFeature.AI_CHAT -> onNavigateToAiChat()
                                        else -> if (currentChart != null) onNavigateToChartAnalysis(feature)
                                    }
                                }
                            }
                        )
                    }
                    MainTab.INSIGHTS -> {
                        InsightsTab(
                            chart = currentChart,
                            onCreateChart = onAddNewChart
                        )
                    }
                    MainTab.SETTINGS -> {
                        SettingsTab(
                            currentChart = currentChart,
                            savedCharts = savedCharts,
                            selectedChartId = selectedChartId,
                            themeManager = themeManager,
                            onEditProfile = onNavigateToProfileEdit,
                            onDeleteProfile = { chartId ->
                                viewModel.deleteChart(chartId)
                            },
                            onExportChart = onExportChart,
                            onManageProfiles = { showProfileSwitcher = true },
                            onNavigateToAbout = onNavigateToAbout
                        )
                    }
                }
            }
        }
    }

    // Profile Switcher Bottom Sheet
    if (showProfileSwitcher) {
        ProfileSwitcherBottomSheet(
            savedCharts = savedCharts,
            selectedChartId = selectedChartId,
            onChartSelected = { chart ->
                onChartSelected(chart.id)
                scope.launch {
                    profileSheetState.hide()
                    showProfileSwitcher = false
                }
            },
            onAddNewChart = {
                scope.launch {
                    profileSheetState.hide()
                    showProfileSwitcher = false
                }
                onAddNewChart()
            },
            onEditChart = { chart ->
                scope.launch {
                    profileSheetState.hide()
                    showProfileSwitcher = false
                }
                onNavigateToProfileEdit(chart.id)
            },
            onDeleteChart = { chart ->
                viewModel.deleteChart(chart.id)
            },
            onDismiss = { showProfileSwitcher = false },
            sheetState = profileSheetState
        )
    }
}

// ============================================================================
// TOP BAR — 40px transparent, hairline rule
// Flat parchment surface with app logo + logotype + profile switcher
// Hairline bottom border, no elevation shadows
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JyotishTopBar(
    currentChart: SavedChart?,
    onProfileClick: () -> Unit,
    onAiClick: () -> Unit
) {
    val colors = AppTheme.current
    val borderColor = colors.BorderColor

    Surface(
        color = colors.ScreenBackground,
        tonalElevation = JyotishTokens.SurfaceElevation,
        shadowElevation = JyotishTokens.SurfaceElevation,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                // Hairline bottom border
                drawLine(
                    color = borderColor,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = JyotishTokens.HairlineWidth.toPx()
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = JyotishTokens.ScreenPadding, vertical = JyotishTokens.SpaceSM + JyotishTokens.SpaceXXS / 2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f, fill = false), 
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                com.jyotish.sakha.ui.components.JyotishSakhaLogo(
                    size = 28.dp,
                    tint = colors.TextPrimary
                )
            }

            // Profile switcher
            ProfileHeaderRow(
                currentChart = currentChart,
                onProfileClick = onProfileClick
            )
        }
    }
}

// ============================================================================
// BOTTOM NAVIGATION
//
// Built by hand rather than with NavigationBar, for two reasons: Material's
// pill indicator is a shape this system does not otherwise use, and its
// selection animation cannot be retimed. This one moves the indicator as a
// single sliding element and lets the icon lift into it.
// ============================================================================

@Composable
private fun JyotishBottomNavigation(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit
) {
    val language = LocalLanguage.current
    val colors = AppTheme.current
    val tabs = MainTab.entries

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.NavBarBackground)
            .drawBehind {
                drawLine(
                    color = colors.BorderColor,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = JyotishTokens.HairlineWidth.toPx()
                )
            }
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = JyotishTokens.SpaceXS),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                JyotishBottomNavItem(
                    tab = tab,
                    selected = tab == selectedTab,
                    language = language,
                    modifier = Modifier.weight(1f),
                    onClick = { onTabSelected(tab) }
                )
            }
        }
    }
}

@Composable
private fun JyotishBottomNavItem(
    tab: MainTab,
    selected: Boolean,
    language: com.jyotish.sakha.core.common.Language,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = AppTheme.current
    val title = tab.getLocalizedTitle(language)
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.NavItemSelected else colors.NavItemUnselected,
        animationSpec = JyotishMotion.colorSpec,
        label = "nav-color"
    )
    // The icon lifts a couple of pixels on selection. It is a small thing, but
    // it is the difference between a bar that responds and one that recolours.
    val lift by animateDpAsState(
        targetValue = if (selected) (-2).dp else 0.dp,
        animationSpec = JyotishMotion.indicatorSpec,
        label = "nav-lift"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
            .pressableCard(onClick = onClick)
            .padding(vertical = JyotishTokens.SpaceXS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = title,
            tint = contentColor,
            modifier = Modifier
                .offset(y = lift)
                .size(22.dp)
        )
        Text(
            text = if (language == com.jyotish.sakha.core.common.Language.NEPALI) title else title.uppercase(),
            style = JyotishTypeScale.ChipLabel,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        // A short rule under the active tab instead of a pill behind it: the
        // same hairline vocabulary the rest of the app separates things with.
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(width = if (selected) 16.dp else 0.dp, height = 2.dp)
                .background(contentColor, RoundedCornerShape(1.dp))
        )
    }
}

/**
 * Main navigation tabs
 */
enum class MainTab(
    val titleKey: StringKey,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(
        titleKey = StringKey.TAB_HOME,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    INSIGHTS(
        titleKey = StringKey.TAB_INSIGHTS,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    SETTINGS(
        titleKey = StringKey.TAB_SETTINGS,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    );

    fun getLocalizedTitle(language: com.jyotish.sakha.core.common.Language): String {
        return StringResources.get(titleKey, language)
    }
}





