package com.astro.vajra.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.astro.vajra.core.common.StringKey
import com.astro.vajra.core.model.VedicChart
import com.astro.vajra.ephemeris.DashaCalculator
import com.astro.vajra.ephemeris.DashaUtils
import com.astro.vajra.ephemeris.HoroscopeCalculator
import com.astro.vajra.util.ChartUtils
import com.astro.vajra.data.preferences.PredictionCalibrationManager
import com.astro.vajra.data.preferences.PredictionLedgerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentLinkedQueue
import javax.inject.Inject

data class InsightsData(
    val chart: VedicChart,
    val dashaTimeline: DashaCalculator.DashaTimeline?,
    val planetaryInfluences: List<HoroscopeCalculator.PlanetaryInfluence>,
    val todayHoroscope: HoroscopeCalculator.DailyHoroscope?,
    val tomorrowHoroscope: HoroscopeCalculator.DailyHoroscope?,
    val weeklyHoroscope: HoroscopeCalculator.WeeklyHoroscope?,
    val predictionLedger: List<PredictionLedgerManager.LedgerEntry> = emptyList(),
    val errors: List<InsightError> = emptyList()
)

data class InsightError(
    val type: InsightErrorType,
    val messageKey: StringKey = StringKey.ERROR_SOMETHING_WRONG
)

enum class InsightErrorType {
    TODAY_HOROSCOPE,
    TOMORROW_HOROSCOPE,
    WEEKLY_HOROSCOPE,
    DASHA,
    GENERAL
}

sealed class InsightsUiState {
    data object Loading : InsightsUiState()
    data class Success(val data: InsightsData) : InsightsUiState()
    data class Error(val messageKey: StringKey) : InsightsUiState()
    data object Idle : InsightsUiState()
}

@HiltViewModel
class InsightsViewModel @Inject constructor(
    application: Application,
    private val horoscopeCalculator: HoroscopeCalculator,
    private val localizationManager: com.astro.vajra.data.localization.LocalizationManager
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<InsightsUiState>(InsightsUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private var currentLoadJob: Job? = null
    private var cachedData: InsightsData? = null
    private var cachedChartId: String? = null
    private var cachedDate: LocalDate? = null
    private var cachedLanguage: com.astro.vajra.core.common.Language? = null

    /**
     * Uses shared ChartUtils for consistent cache key generation across ViewModels.
     */
    private fun getChartId(chart: VedicChart): String = ChartUtils.generateChartKey(chart)
        .plus("|basis|")
        .plus(DashaUtils.getDefaultYearBasis().name)

    private fun isCacheValid(chartId: String, today: LocalDate, language: com.astro.vajra.core.common.Language): Boolean {
        return cachedData?.let {
            cachedChartId == chartId &&
            cachedDate == today &&
            cachedLanguage == language &&
            it.todayHoroscope != null &&
            it.weeklyHoroscope != null
        } ?: false
    }

    fun loadInsights(chart: VedicChart?) {
        if (chart == null) {
            _uiState.value = InsightsUiState.Idle
            return
        }

        val today = LocalDate.now(resolveZoneId(chart.birthData.timezone))
        val chartId = getChartId(chart)
        val language = localizationManager.currentLanguage

        if (isCacheValid(chartId, today, language)) {
            cachedData?.let {
                _uiState.value = InsightsUiState.Success(it)
                return
            }
        }

        currentLoadJob?.cancel()

        currentLoadJob = viewModelScope.launch {
            _uiState.value = InsightsUiState.Loading

            try {
                val errors = ConcurrentLinkedQueue<InsightError>()

                val loadedData = loadInsightsData(chart, today, language, errors)

                ensureActive()

                if (loadedData.todayHoroscope == null && loadedData.dashaTimeline == null) {
                    _uiState.value = InsightsUiState.Error(StringKey.ERROR_EPHEMERIS_DATA)
                    return@launch
                }

                val ledger = PredictionLedgerManager.getInstance(getApplication()).getEntries(chartId, limit = 18)

                val finalData = InsightsData(
                    chart = chart,
                    dashaTimeline = loadedData.dashaTimeline,
                    planetaryInfluences = loadedData.todayHoroscope?.planetaryInfluences ?: emptyList(),
                    todayHoroscope = loadedData.todayHoroscope,
                    tomorrowHoroscope = loadedData.tomorrowHoroscope,
                    weeklyHoroscope = loadedData.weeklyHoroscope,
                    predictionLedger = ledger,
                    errors = errors.toList()
                )

                cachedData = finalData
                cachedChartId = chartId
                cachedDate = today
                cachedLanguage = language

                _uiState.value = InsightsUiState.Success(finalData)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error loading insights", e)
                _uiState.value = InsightsUiState.Error(StringKey.ERROR_SOMETHING_WRONG)
            }
        }
    }

    private data class LoadedInsights(
        val dashaTimeline: DashaCalculator.DashaTimeline?,
        val todayHoroscope: HoroscopeCalculator.DailyHoroscope?,
        val tomorrowHoroscope: HoroscopeCalculator.DailyHoroscope?,
        val weeklyHoroscope: HoroscopeCalculator.WeeklyHoroscope?
    )

    private suspend fun loadInsightsData(
        chart: VedicChart,
        today: LocalDate,
        language: com.astro.vajra.core.common.Language,
        errors: ConcurrentLinkedQueue<InsightError>
    ): LoadedInsights {
        return withContext(Dispatchers.Default) {
            coroutineScope {
                val dashaDeferred = async {
                    try {
                        DashaCalculator.calculateDashaTimeline(chart)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "Dasha calculation failed", e)
                        errors.add(InsightError(InsightErrorType.DASHA, StringKey.DASHA_ERROR))
                        null
                    }
                }

                val todayDeferred = async {
                    try {
                        horoscopeCalculator.calculateDailyHoroscope(chart, today, language)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "Today's horoscope calculation failed", e)
                        errors.add(InsightError(InsightErrorType.TODAY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                        null
                    }
                }

                val tomorrowDeferred = async {
                    try {
                        horoscopeCalculator.calculateDailyHoroscope(chart, today.plusDays(1), language)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "Tomorrow's horoscope calculation failed", e)
                        errors.add(InsightError(InsightErrorType.TOMORROW_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                        null
                    }
                }

                val weeklyDeferred = async {
                    try {
                        horoscopeCalculator.calculateWeeklyHoroscope(chart, today, language)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "Weekly horoscope calculation failed", e)
                        errors.add(InsightError(InsightErrorType.WEEKLY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                        null
                    }
                }

                LoadedInsights(
                    dashaTimeline = dashaDeferred.await(),
                    todayHoroscope = todayDeferred.await(),
                    tomorrowHoroscope = tomorrowDeferred.await(),
                    weeklyHoroscope = weeklyDeferred.await()
                )
            }
        }
    }

    fun refreshInsights(chart: VedicChart?) {
        clearCache()
        loadInsights(chart)
    }

    fun updatePredictionOutcome(chart: VedicChart, entryId: String, status: String) {
        val chartId = getChartId(chart)
        val ledgerManager = PredictionLedgerManager.getInstance(getApplication())
        val calibrationManager = PredictionCalibrationManager.getInstance(getApplication())

        ledgerManager.markOutcome(chartId, entryId, status)

        val feedback = when (status) {
            PredictionLedgerManager.STATUS_FULFILLED -> PredictionCalibrationManager.Feedback.FULFILLED
            PredictionLedgerManager.STATUS_INVALIDATED -> PredictionCalibrationManager.Feedback.INVALIDATED
            else -> PredictionCalibrationManager.Feedback.MIXED
        }

        val entry = ledgerManager.getEntries(chartId, limit = 200).firstOrNull { it.id == entryId }
        when (entry?.horizon) {
            "daily" -> {
                calibrationManager.recordFeedback("daily_trigger", feedback)
                calibrationManager.recordFeedback("daily_trigger_deep", feedback)
            }
            "weekly" -> {
                calibrationManager.recordFeedback("weekly_cluster", feedback)
                calibrationManager.recordFeedback("weekly_cluster_deep", feedback)
            }
        }

        val current = cachedData ?: return
        val refreshedLedger = ledgerManager.getEntries(chartId, limit = 18)
        val updated = current.copy(predictionLedger = refreshedLedger)
        cachedData = updated
        _uiState.value = InsightsUiState.Success(updated)
    }

    private fun resolveZoneId(timezone: String): ZoneId {
        return com.astro.vajra.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
            ?: ZoneId.systemDefault()
    }

    fun clearCache() {
        cachedData = null
        cachedChartId = null
        cachedDate = null
        // horoscopeCalculator is injected singleton, caching is handled internally or should be managed differently if needed per-VM
    }

    override fun onCleared() {
        super.onCleared()
        currentLoadJob?.cancel()
        // Don't close injected singleton
    }

    companion object {
        private const val TAG = "InsightsViewModel"
    }
}
