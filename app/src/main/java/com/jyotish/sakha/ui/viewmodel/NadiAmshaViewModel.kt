package com.jyotish.sakha.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.repository.ChartRepository
import com.jyotish.sakha.ephemeris.NadiAmshaCalculator
import com.jyotish.sakha.ephemeris.NadiAmshaCalculator.NadiAmshaResult
import com.jyotish.sakha.ephemeris.NadiAmshaCalculator.RectificationCandidate
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.ephemeris.ml.BirthTimeRectifier
import com.jyotish.sakha.ephemeris.ml.RectifierFeatureEngine
import com.jyotish.sakha.ephemeris.ml.RectifierModelRuntime
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * ViewModel for Nadi Amsha (D-150) Analysis & Offline Life-Event Birth-Time Rectification.
 */
@HiltViewModel
class NadiAmshaViewModel internal constructor(
    private val chartCalculator: (BirthData) -> VedicChart,
    private val chartUpdater: suspend (Long, VedicChart) -> Unit,
    private val modelRuntimeProvider: () -> RectifierModelRuntime?,
    private val rectifierFactory: (RectifierModelRuntime?) -> BirthTimeRectifier,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scopeOverride: CoroutineScope? = null
) : ViewModel() {

    private val workScope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    @Inject
    constructor(
        ephemerisEngine: SwissEphemerisEngine,
        chartRepository: ChartRepository,
        @ApplicationContext appContext: Context
    ) : this(
        chartCalculator = { birthData -> ephemerisEngine.calculateVedicChart(birthData) },
        chartUpdater = { id, chart -> chartRepository.updateChart(id, chart) },
        modelRuntimeProvider = { RectifierModelRuntime.fromAsset(appContext.assets) },
        rectifierFactory = { runtime -> BirthTimeRectifier(ephemerisEngine, runtime) }
    )

    private val _uiState = MutableStateFlow<NadiAmshaUiState>(NadiAmshaUiState.Loading)
    val uiState: StateFlow<NadiAmshaUiState> = _uiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _lifeEvents = MutableStateFlow<List<RectifierFeatureEngine.LifeEventInput>>(emptyList())
    val lifeEvents: StateFlow<List<RectifierFeatureEngine.LifeEventInput>> = _lifeEvents.asStateFlow()

    private val _rectificationResult = MutableStateFlow<BirthTimeRectifier.RectificationResult?>(null)
    val rectificationResult: StateFlow<BirthTimeRectifier.RectificationResult?> = _rectificationResult.asStateFlow()

    private val _selectedCandidate = MutableStateFlow<RectificationCandidate?>(null)
    val selectedCandidate: StateFlow<RectificationCandidate?> = _selectedCandidate.asStateFlow()

    private val _appliedChart = MutableStateFlow<VedicChart?>(null)
    val appliedChart: StateFlow<VedicChart?> = _appliedChart.asStateFlow()

    private var activeChart: VedicChart? = null
    private var cachedRuntime: RectifierModelRuntime? = null
    private var runtimeLoaded: Boolean = false

    fun setSelectedTab(index: Int) {
        _selectedTab.value = index
    }

    fun setLifeEvents(events: List<RectifierFeatureEngine.LifeEventInput>) {
        _lifeEvents.value = events
    }

    private fun getOrLoadRuntime(): RectifierModelRuntime? {
        if (!runtimeLoaded) {
            cachedRuntime = modelRuntimeProvider()
            runtimeLoaded = true
        }
        return cachedRuntime
    }

    fun calculateNadiAmsha(
        chart: VedicChart,
        events: List<RectifierFeatureEngine.LifeEventInput> = _lifeEvents.value
    ) {
        activeChart = chart
        _lifeEvents.value = events
        workScope.launch {
            _uiState.value = NadiAmshaUiState.Loading
            try {
                val (nadiResult, rectResult) = withContext(computeDispatcher) {
                    computeNadiAndRectification(chart, events)
                }
                _rectificationResult.value = rectResult
                _uiState.value = NadiAmshaUiState.Success(
                    result = nadiResult,
                    rectificationResult = rectResult,
                    selectedCandidate = _selectedCandidate.value
                )
            } catch (e: Exception) {
                _uiState.value = NadiAmshaUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun runLifeEventRectification(
        chart: VedicChart? = activeChart,
        events: List<RectifierFeatureEngine.LifeEventInput>
    ) {
        val targetChart = chart ?: return
        calculateNadiAmsha(targetChart, events)
    }

    /**
     * Applies the chosen rectification candidate: recalculates the full chart with the
     * adjusted birth time, updates the active chart session/repository, recalculates
     * Nadi Amsha, and exposes the selected candidate's event-alignment breakdown.
     */
    fun selectRectificationCandidate(candidate: RectificationCandidate) {
        val currentChart = activeChart ?: return
        workScope.launch {
            _uiState.value = NadiAmshaUiState.Loading
            try {
                val adjustedBirthData = currentChart.birthData.copy(dateTime = candidate.adjustedTime)
                val adjustedChart = withContext(computeDispatcher) {
                    chartCalculator(adjustedBirthData).copy(id = currentChart.id)
                }
                if (currentChart.id > 0L) {
                    withContext(ioDispatcher) {
                        chartUpdater(currentChart.id, adjustedChart)
                    }
                }
                activeChart = adjustedChart
                _selectedCandidate.value = candidate
                _appliedChart.value = adjustedChart

                val (recalculatedNadi, recalculatedRect) = withContext(computeDispatcher) {
                    computeNadiAndRectification(adjustedChart, _lifeEvents.value)
                }
                _rectificationResult.value = recalculatedRect
                _uiState.value = NadiAmshaUiState.Success(
                    result = recalculatedNadi,
                    rectificationResult = recalculatedRect,
                    selectedCandidate = candidate
                )
            } catch (e: Exception) {
                _uiState.value = NadiAmshaUiState.Error(e.message ?: "Failed to apply rectification candidate")
            }
        }
    }

    private fun computeNadiAndRectification(
        chart: VedicChart,
        events: List<RectifierFeatureEngine.LifeEventInput>
    ): Pair<NadiAmshaResult, BirthTimeRectifier.RectificationResult?> {
        val rectifier = rectifierFactory(getOrLoadRuntime())
        val rectResult = rectifier.rectify(chart, events)
        val scoredCandidates = if (rectResult.status != BirthTimeRectifier.RectificationStatus.NEEDS_EVENTS) {
            rectResult.candidates.map { scored ->
                RectificationCandidate(
                    timeAdjustmentMinutes = scored.timeAdjustmentMinutes,
                    adjustedTime = scored.adjustedTime,
                    nadiNumber = scored.nadiNumber,
                    description = scored.explanation,
                    confidence = scored.confidencePercent,
                    modelSource = scored.modelSource,
                    eventBreakdowns = scored.eventBreakdowns.flatMap { it.alignment.details }
                )
            }
        } else {
            null
        }

        val nadiResult = NadiAmshaCalculator.calculateNadiAmsha(
            chart = chart,
            ascendantResolver = { adjustedTime ->
                val adjustedBirthData = chart.birthData.copy(dateTime = adjustedTime)
                chartCalculator(adjustedBirthData).ascendant
            },
            scoredCandidates = scoredCandidates
        )
        return nadiResult to rectResult
    }
}

sealed class NadiAmshaUiState {
    data object Loading : NadiAmshaUiState()
    data class Success(
        val result: NadiAmshaResult,
        val rectificationResult: BirthTimeRectifier.RectificationResult? = null,
        val selectedCandidate: RectificationCandidate? = null
    ) : NadiAmshaUiState()
    data class Error(val message: String) : NadiAmshaUiState()
}
