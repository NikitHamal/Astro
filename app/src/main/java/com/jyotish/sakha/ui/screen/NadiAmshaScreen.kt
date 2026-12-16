package com.jyotish.sakha.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.jyotish.sakha.data.localization.LocalLanguage
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyAdvanced
import com.jyotish.sakha.core.common.getLocalizedName
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.NadiAmshaCalculator
import com.jyotish.sakha.ephemeris.NadiAmshaCalculator.NadiAmshaResult
import com.jyotish.sakha.ui.components.common.JyotishTabRow
import com.jyotish.sakha.ui.components.common.TabItem
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.viewmodel.NadiAmshaUiState
import com.jyotish.sakha.ui.viewmodel.NadiAmshaViewModel
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.components.common.KitCard

private val nadiTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NadiAmshaScreen(
    chart: VedicChart?,
    onBack: () -> Unit,
    onChartRectified: (VedicChart) -> Unit = {},
    viewModel: NadiAmshaViewModel = hiltViewModel()
) {
    if (chart == null) {
        EmptyChartScreen(
            title = stringResource(StringKeyAdvanced.NADI_TITLE),
            message = stringResource(StringKey.NO_PROFILE_MESSAGE),
            onBack = onBack
        )
        return
    }

    val uiState by viewModel.uiState.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val appliedChart by viewModel.appliedChart.collectAsState()
    val language = LocalLanguage.current
    var showInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(chart) {
        viewModel.calculateNadiAmsha(chart)
    }

    LaunchedEffect(appliedChart) {
        appliedChart?.let(onChartRectified)
    }

    Scaffold(
        topBar = {
            JyotishPageHeader(
                title = stringResource(StringKeyAdvanced.NADI_TITLE),
                subtitle = stringResource(StringKeyAdvanced.NADI_SUBTITLE),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showInfoDialog = true }) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = stringResource(StringKey.BTN_DETAILS),
                            tint = AppTheme.TextSecondary
                        )
                    }
                }
            )
        },
        containerColor = AppTheme.ScreenBackground
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            when (val state = uiState) {
                is NadiAmshaUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppTheme.AccentPrimary)
                    }
                }
                is NadiAmshaUiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        JyotishEmptyState(
                            title = stringResource(StringKeyAdvanced.NADI_TITLE),
                            subtitle = state.message,
                            icon = Icons.Filled.ErrorOutline
                        )
                    }
                }
                is NadiAmshaUiState.Success -> {
                    NadiAmshaContent(
                        result = state.result,
                        selectedTab = selectedTab,
                        onTabSelected = { viewModel.setSelectedTab(it) },
                        onSelectCandidate = { viewModel.selectRectificationCandidate(it) }
                    )
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = {
                Text(
                    stringResource(StringKeyAdvanced.NADI_INFO_TITLE),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = { 
                Text(
                    stringResource(StringKeyAdvanced.NADI_INFO_DESC),
                    style = JyotishTypeScale.BodyLarge,
                    color = AppTheme.TextSecondary
                ) 
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text(
                        stringResource(StringKey.BTN_CLOSE),
                        style = JyotishTypeScale.DataValue,
                        color = AppTheme.AccentPrimary
                    )
                }
            },
            containerColor = AppTheme.CardBackground,
            shape = RoundedCornerShape(JyotishTokens.CardCornerRadius)
        )
    }
}

@Composable
private fun NadiAmshaContent(
    result: NadiAmshaResult,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onSelectCandidate: (NadiAmshaCalculator.RectificationCandidate) -> Unit
) {
    val tabs = listOf(
        TabItem(title = stringResource(StringKeyAdvanced.NADI_TAB_OVERVIEW), accentColor = AppTheme.AccentGold),
        TabItem(title = stringResource(StringKeyAdvanced.NADI_TAB_POSITIONS), accentColor = AppTheme.AccentTeal),
        TabItem(title = stringResource(StringKeyAdvanced.NADI_TAB_RECTIFICATION), accentColor = AppTheme.AccentPrimary)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.ScreenBackground)
    ) {
        JyotishTabRow(
            tabs = tabs,
            selectedIndex = selectedTab,
            onTabSelected = onTabSelected,
            modifier = Modifier.padding(horizontal = JyotishTokens.ScreenPadding, vertical = JyotishTokens.SpaceXS)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item { NadiLagnaCard(result.ascendantNadi) }
                    item { NadiSummaryCard(result) }
                }
                1 -> {
                    items(result.planetNadis) { position ->
                        NadiPlanetItem(position)
                    }
                }
                2 -> {
                    item { RectificationHeader(result.chart) }
                    items(result.rectificationCandidates) { candidate ->
                        RectificationCandidateCard(
                            candidate = candidate,
                            onClick = { onSelectCandidate(candidate) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NadiLagnaCard(nadi: NadiAmshaCalculator.NadiPosition) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        background = AppTheme.AccentPrimary.copy(alpha = 0.1f),
        border = AppTheme.AccentPrimary.copy(alpha = 0.2f),
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.AccountBalance,
                    contentDescription = null,
                    tint = AppTheme.AccentPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        stringResource(StringKeyAdvanced.NADI_LORD),
                        style = JyotishTypeScale.Meta,
                        color = AppTheme.TextMuted
                    )
                    Text(
                        nadi.nadiLord.getLocalizedName(LocalLanguage.current),
                        style = JyotishTypeScale.SectionTitle,
                        color = AppTheme.TextPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                NadiInfoItem(stringResource(StringKeyAdvanced.NADI_NUMBER), "#${nadi.nadiNumber}")
                NadiInfoItem(stringResource(StringKeyAdvanced.KAKSHYA_SIGN), nadi.nadiSign.getLocalizedName(LocalLanguage.current))
            }
        }
    }
}

@Composable
private fun NadiInfoItem(label: String, value: String) {
    Column {
        Text(
            label,
            style = JyotishTypeScale.BodyCompact,
            color = AppTheme.TextMuted
        )
        Text(
            value,
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary
        )
    }
}

@Composable
private fun NadiSummaryCard(result: NadiAmshaResult) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(StringKeyAdvanced.NADI_TAB_OVERVIEW),
                style = JyotishTypeScale.RowTitle,
                color = AppTheme.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            // Example summary logic
            Text(
                stringResource(
                    StringKeyAdvanced.NADI_SUMMARY_FMT,
                    result.ascendantNadi.nadiLord.getLocalizedName(LocalLanguage.current),
                    result.ascendantNadi.energyType.displayName
                ),
                style = JyotishTypeScale.Body,
                color = AppTheme.TextSecondary
            )
        }
    }
}

@Composable
private fun NadiPlanetItem(position: NadiAmshaCalculator.NadiPosition) {
    KitCard(
        modifier = Modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(JyotishTokens.ElementCornerRadius))
                    .background(AppTheme.getPlanetColor(position.planet!!).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    position.planet.symbol,
                    style = JyotishTypeScale.SectionTitle,
                    color = AppTheme.getPlanetColor(position.planet)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    position.planet.getLocalizedName(LocalLanguage.current),
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
                Text(
                    stringResource(
                        StringKeyAdvanced.NADI_PLANET_FMT,
                        position.nadiNumber,
                        position.nadiSign.getLocalizedName(LocalLanguage.current)
                    ),
                    style = JyotishTypeScale.Meta,
                    color = AppTheme.TextSecondary
                )
            }
            Text(
                position.nadiLord.getLocalizedName(LocalLanguage.current),
                style = JyotishTypeScale.Meta,
                color = AppTheme.TextMuted
            )
        }
    }
}

@Composable
private fun RectificationHeader(chart: VedicChart) {
    Column {
        Text(
            stringResource(StringKeyAdvanced.NADI_RECTIFICATION_TITLE),
            style = JyotishTypeScale.RowTitle,
            color = AppTheme.TextPrimary
        )
        Text(
            "${stringResource(StringKeyAdvanced.NADI_CURRENT_TIME)}: ${chart.birthData.dateTime.format(nadiTimeFormatter)}",
            style = JyotishTypeScale.Meta,
            color = AppTheme.TextMuted
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun RectificationCandidateCard(
    candidate: NadiAmshaCalculator.RectificationCandidate,
    onClick: () -> Unit
) {
    KitCard(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        onClick = onClick,
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Schedule,
                contentDescription = null,
                tint = if (candidate.timeAdjustmentMinutes < 0) AppTheme.WarningColor else AppTheme.SuccessColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                val sign = if(candidate.timeAdjustmentMinutes > 0) "+" else ""
                Text(
                    "${sign}${candidate.timeAdjustmentMinutes} ${stringResource(StringKeyAdvanced.MIN_LABEL)}  (${candidate.adjustedTime.format(nadiTimeFormatter)})",
                    style = JyotishTypeScale.RowTitle,
                    color = AppTheme.TextPrimary
                )
                Text(
                    candidate.description,
                    style = JyotishTypeScale.BodyCompact,
                    color = AppTheme.TextSecondary
                )
            }
            Surface(
                color = AppTheme.AccentPrimary.copy(alpha = 0.1f),
                shape = RoundedCornerShape(JyotishTokens.ElementCornerRadius)
            ) {
                Text(
                    "${candidate.confidence}%",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = JyotishTypeScale.StatusLabel,
                    color = AppTheme.AccentPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}