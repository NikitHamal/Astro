package com.jyotish.sakha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.cache.ChartCalculationCache
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.DashaYearBasis
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartData
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.RetrogradeCombustionCalculator
import com.jyotish.sakha.ephemeris.ShadbalaAnalysis
import com.jyotish.sakha.ephemeris.yoga.YogaAnalysis
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AsyncAnalysisState<out T> {
    data object Idle : AsyncAnalysisState<Nothing>
    data object Loading : AsyncAnalysisState<Nothing>
    data class Success<T>(val key: String, val data: T) : AsyncAnalysisState<T>
    data class Error(
        val key: String,
        val message: String?,
        val throwable: Throwable? = null
    ) : AsyncAnalysisState<Nothing>
}

data class PlanetsAnalysisData(
    val conditions: RetrogradeCombustionCalculator.PlanetaryConditionAnalysis,
    val shadbala: ShadbalaAnalysis
)

/**
 * Hilt ViewModel exposing async [StateFlow]s backed by the shared [ChartCalculationCache].
 *
 * Cancels obsolete collection jobs when a different chart or divisional type is selected,
 * and serves cache hits synchronously on repeat tab switches without flashing a loading state.
 */
@HiltViewModel
class ChartAnalysisCacheViewModel private constructor(
    private val cache: ChartCalculationCache,
    val ayanamsa: StateFlow<Ayanamsa>,
    val dashaYearBasis: StateFlow<DashaYearBasis>,
    private val scopeOverride: CoroutineScope?
) : ViewModel() {

    private val workScope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    @Inject
    constructor(
        cache: ChartCalculationCache,
        astrologySettingsManager: AstrologySettingsManager
    ) : this(
        cache = cache,
        ayanamsa = astrologySettingsManager.ayanamsa,
        dashaYearBasis = astrologySettingsManager.dashaYearBasis,
        scopeOverride = null
    )

    private val _dashaState =
        MutableStateFlow<AsyncAnalysisState<DashaCalculator.DashaTimeline>>(AsyncAnalysisState.Idle)
    val dashaState: StateFlow<AsyncAnalysisState<DashaCalculator.DashaTimeline>> =
        _dashaState.asStateFlow()

    private val _planetsState =
        MutableStateFlow<AsyncAnalysisState<PlanetsAnalysisData>>(AsyncAnalysisState.Idle)
    val planetsState: StateFlow<AsyncAnalysisState<PlanetsAnalysisData>> =
        _planetsState.asStateFlow()

    private val _yogasState =
        MutableStateFlow<AsyncAnalysisState<YogaAnalysis>>(AsyncAnalysisState.Idle)
    val yogasState: StateFlow<AsyncAnalysisState<YogaAnalysis>> =
        _yogasState.asStateFlow()

    private val _ashtakavargaState =
        MutableStateFlow<AsyncAnalysisState<AshtakavargaCalculator.AshtakavargaAnalysis>>(AsyncAnalysisState.Idle)
    val ashtakavargaState: StateFlow<AsyncAnalysisState<AshtakavargaCalculator.AshtakavargaAnalysis>> =
        _ashtakavargaState.asStateFlow()

    private val _divisionalChartState =
        MutableStateFlow<AsyncAnalysisState<DivisionalChartData>>(AsyncAnalysisState.Idle)
    val divisionalChartState: StateFlow<AsyncAnalysisState<DivisionalChartData>> =
        _divisionalChartState.asStateFlow()

    private var dashaJob: Job? = null
    private var dashaInFlightKey: String? = null

    private var planetsJob: Job? = null
    private var planetsInFlightKey: String? = null

    private var yogasJob: Job? = null
    private var yogasInFlightKey: String? = null

    private var ashtakavargaJob: Job? = null
    private var ashtakavargaInFlightKey: String? = null

    private var divisionalJob: Job? = null
    private var divisionalInFlightKey: String? = null

    fun chartKey(chart: VedicChart): String = cache.chartKey(chart)

    fun dashaKey(chart: VedicChart): String = cache.dashaKey(chart)

    fun divisionalChartKey(chart: VedicChart, chartType: DivisionalChartType): String =
        cache.divisionalChartKey(chart, chartType)

    fun peekDasha(chart: VedicChart): DashaCalculator.DashaTimeline? =
        cache.getCachedDashaTimeline(chart)

    fun peekPlanetsAnalysis(chart: VedicChart): PlanetsAnalysisData? {
        val conditions = cache.getCachedPlanetaryConditions(chart) ?: return null
        val shadbala = cache.getCachedShadbala(chart) ?: return null
        return PlanetsAnalysisData(conditions = conditions, shadbala = shadbala)
    }

    fun peekYogas(chart: VedicChart): YogaAnalysis? = cache.getCachedYogas(chart)

    fun peekAshtakavarga(chart: VedicChart): AshtakavargaCalculator.AshtakavargaAnalysis? =
        cache.getCachedAshtakavarga(chart)

    fun peekDivisionalChart(
        chart: VedicChart,
        chartType: DivisionalChartType
    ): DivisionalChartData? = cache.getCachedDivisionalChart(chart, chartType)

    fun loadDasha(chart: VedicChart?) {
        if (chart == null) {
            dashaJob?.cancel()
            dashaInFlightKey = null
            _dashaState.value = AsyncAnalysisState.Idle
            return
        }

        val key = cache.dashaKey(chart)
        cache.getCachedDashaTimeline(chart)?.let { cached ->
            dashaJob?.cancel()
            dashaInFlightKey = null
            _dashaState.value = AsyncAnalysisState.Success(key, cached)
            return
        }

        if (dashaInFlightKey == key && dashaJob?.isActive == true) {
            return
        }

        dashaJob?.cancel()
        dashaInFlightKey = key
        _dashaState.value = AsyncAnalysisState.Loading

        dashaJob = workScope.launch {
            try {
                val timeline = cache.getDashaTimeline(chart)
                _dashaState.value = AsyncAnalysisState.Success(key, timeline)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dashaState.value = AsyncAnalysisState.Error(key, e.message, e)
            } finally {
                if (dashaInFlightKey == key) {
                    dashaInFlightKey = null
                }
            }
        }
    }

    fun loadPlanetsAnalysis(chart: VedicChart?) {
        if (chart == null) {
            planetsJob?.cancel()
            planetsInFlightKey = null
            _planetsState.value = AsyncAnalysisState.Idle
            return
        }

        val key = cache.chartKey(chart)
        peekPlanetsAnalysis(chart)?.let { cached ->
            planetsJob?.cancel()
            planetsInFlightKey = null
            _planetsState.value = AsyncAnalysisState.Success(key, cached)
            return
        }

        if (planetsInFlightKey == key && planetsJob?.isActive == true) {
            return
        }

        planetsJob?.cancel()
        planetsInFlightKey = key
        _planetsState.value = AsyncAnalysisState.Loading

        planetsJob = workScope.launch {
            try {
                val result = coroutineScope {
                    val conditionsDeferred = async { cache.getPlanetaryConditions(chart) }
                    val shadbalaDeferred = async { cache.getShadbala(chart) }
                    PlanetsAnalysisData(
                        conditions = conditionsDeferred.await(),
                        shadbala = shadbalaDeferred.await()
                    )
                }
                _planetsState.value = AsyncAnalysisState.Success(key, result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _planetsState.value = AsyncAnalysisState.Error(key, e.message, e)
            } finally {
                if (planetsInFlightKey == key) {
                    planetsInFlightKey = null
                }
            }
        }
    }

    fun loadYogas(chart: VedicChart?) {
        if (chart == null) {
            yogasJob?.cancel()
            yogasInFlightKey = null
            _yogasState.value = AsyncAnalysisState.Idle
            return
        }

        val key = cache.chartKey(chart)
        cache.getCachedYogas(chart)?.let { cached ->
            yogasJob?.cancel()
            yogasInFlightKey = null
            _yogasState.value = AsyncAnalysisState.Success(key, cached)
            return
        }

        if (yogasInFlightKey == key && yogasJob?.isActive == true) {
            return
        }

        yogasJob?.cancel()
        yogasInFlightKey = key
        _yogasState.value = AsyncAnalysisState.Loading

        yogasJob = workScope.launch {
            try {
                val analysis = cache.getYogas(chart)
                _yogasState.value = AsyncAnalysisState.Success(key, analysis)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _yogasState.value = AsyncAnalysisState.Error(key, e.message, e)
            } finally {
                if (yogasInFlightKey == key) {
                    yogasInFlightKey = null
                }
            }
        }
    }

    fun loadAshtakavarga(chart: VedicChart?) {
        if (chart == null) {
            ashtakavargaJob?.cancel()
            ashtakavargaInFlightKey = null
            _ashtakavargaState.value = AsyncAnalysisState.Idle
            return
        }

        val key = cache.chartKey(chart)
        cache.getCachedAshtakavarga(chart)?.let { cached ->
            ashtakavargaJob?.cancel()
            ashtakavargaInFlightKey = null
            _ashtakavargaState.value = AsyncAnalysisState.Success(key, cached)
            return
        }

        if (ashtakavargaInFlightKey == key && ashtakavargaJob?.isActive == true) {
            return
        }

        ashtakavargaJob?.cancel()
        ashtakavargaInFlightKey = key
        _ashtakavargaState.value = AsyncAnalysisState.Loading

        ashtakavargaJob = workScope.launch {
            try {
                val analysis = cache.getAshtakavarga(chart)
                _ashtakavargaState.value = AsyncAnalysisState.Success(key, analysis)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ashtakavargaState.value = AsyncAnalysisState.Error(key, e.message, e)
            } finally {
                if (ashtakavargaInFlightKey == key) {
                    ashtakavargaInFlightKey = null
                }
            }
        }
    }

    fun loadDivisionalChart(chart: VedicChart?, chartType: DivisionalChartType) {
        if (chart == null) {
            divisionalJob?.cancel()
            divisionalInFlightKey = null
            _divisionalChartState.value = AsyncAnalysisState.Idle
            return
        }

        val key = cache.divisionalChartKey(chart, chartType)
        cache.getCachedDivisionalChart(chart, chartType)?.let { cached ->
            divisionalJob?.cancel()
            divisionalInFlightKey = null
            _divisionalChartState.value = AsyncAnalysisState.Success(key, cached)
            return
        }

        if (divisionalInFlightKey == key && divisionalJob?.isActive == true) {
            return
        }

        divisionalJob?.cancel()
        divisionalInFlightKey = key
        _divisionalChartState.value = AsyncAnalysisState.Loading

        divisionalJob = workScope.launch {
            try {
                val data = cache.getDivisionalChart(chart, chartType)
                _divisionalChartState.value = AsyncAnalysisState.Success(key, data)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _divisionalChartState.value = AsyncAnalysisState.Error(key, e.message, e)
            } finally {
                if (divisionalInFlightKey == key) {
                    divisionalInFlightKey = null
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        dashaJob?.cancel()
        planetsJob?.cancel()
        yogasJob?.cancel()
        ashtakavargaJob?.cancel()
        divisionalJob?.cancel()
    }

    companion object {
        internal fun createForTesting(
            cache: ChartCalculationCache,
            ayanamsa: StateFlow<Ayanamsa> = MutableStateFlow(Ayanamsa.LAHIRI),
            dashaYearBasis: StateFlow<DashaYearBasis> = MutableStateFlow(DashaYearBasis.SAVANA_360),
            scope: CoroutineScope? = null
        ): ChartAnalysisCacheViewModel = ChartAnalysisCacheViewModel(
            cache = cache,
            ayanamsa = ayanamsa,
            dashaYearBasis = dashaYearBasis,
            scopeOverride = scope
        )
    }
}
