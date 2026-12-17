package com.jyotish.sakha.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DashaUtils
import com.jyotish.sakha.ephemeris.HoroscopeCalculator
import com.jyotish.sakha.util.ChartUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
class InsightsViewModel internal constructor(
    application: Application,
    private val horoscopeCalculator: HoroscopeCalculator,
    private val languageProvider: () -> com.jyotish.sakha.core.common.Language,
    private val dashaTimelineProvider: (VedicChart) -> DashaCalculator.DashaTimeline = { chart ->
        DashaCalculator.calculateDashaTimeline(chart)
    },
    private val todayProvider: (ZoneId) -> LocalDate = { zoneId -> LocalDate.now(zoneId) },
    private val weeklyHoroscopeBuilder: (
        VedicChart,
        LocalDate,
        com.jyotish.sakha.core.common.Language,
        List<HoroscopeCalculator.DailyHoroscope>
    ) -> HoroscopeCalculator.WeeklyHoroscope = { chart, startDate, language, dailyHoroscopes ->
        horoscopeCalculator.calculateWeeklyHoroscopeFromDaily(chart, startDate, language, dailyHoroscopes)
    },
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val scopeOverride: CoroutineScope? = null
) : AndroidViewModel(application) {

    @Inject
    constructor(
        application: Application,
        horoscopeCalculator: HoroscopeCalculator,
        localizationManager: com.jyotish.sakha.data.localization.LocalizationManager
    ) : this(
        application = application,
        horoscopeCalculator = horoscopeCalculator,
        languageProvider = { localizationManager.currentLanguage },
        dashaTimelineProvider = { chart -> DashaCalculator.calculateDashaTimeline(chart) },
        todayProvider = { zoneId -> LocalDate.now(zoneId) },
        weeklyHoroscopeBuilder = { chart, startDate, language, dailyHoroscopes ->
            horoscopeCalculator.calculateWeeklyHoroscopeFromDaily(chart, startDate, language, dailyHoroscopes)
        },
        dispatcher = Dispatchers.Default,
        scopeOverride = null
    )

    private val workScope: CoroutineScope
        get() = scopeOverride ?: viewModelScope

    private val _uiState = MutableStateFlow<InsightsUiState>(InsightsUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private var currentLoadJob: Job? = null
    private var cachedData: InsightsData? = null
    private var cachedChartId: String? = null
    private var cachedDate: LocalDate? = null
    private var cachedLanguage: com.jyotish.sakha.core.common.Language? = null

    /**
     * Uses shared ChartUtils for consistent cache key generation across ViewModels.
     */
    private fun getChartId(chart: VedicChart): String = ChartUtils.generateChartKey(chart)
        .plus("|basis|")
        .plus(DashaUtils.getDefaultYearBasis().name)

    private fun isCacheValid(chartId: String, today: LocalDate, language: com.jyotish.sakha.core.common.Language): Boolean {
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

        val today = todayProvider(resolveZoneId(chart.birthData.timezone))
        val chartId = getChartId(chart)
        val language = languageProvider()

        if (isCacheValid(chartId, today, language)) {
            cachedData?.let {
                _uiState.value = InsightsUiState.Success(it)
                return
            }
        }

        currentLoadJob?.cancel()

        currentLoadJob = workScope.launch {
            _uiState.value = InsightsUiState.Loading

            try {
                val errors = ConcurrentLinkedQueue<InsightError>()

                val loadedData = loadInsightsData(chart, today, language, errors)

                ensureActive()

                if (loadedData.todayHoroscope == null && loadedData.dashaTimeline == null) {
                    _uiState.value = InsightsUiState.Error(StringKey.ERROR_EPHEMERIS_DATA)
                    return@launch
                }

                val finalData = InsightsData(
                    chart = chart,
                    dashaTimeline = loadedData.dashaTimeline,
                    planetaryInfluences = loadedData.todayHoroscope?.planetaryInfluences ?: emptyList(),
                    todayHoroscope = loadedData.todayHoroscope,
                    tomorrowHoroscope = loadedData.tomorrowHoroscope,
                    weeklyHoroscope = loadedData.weeklyHoroscope,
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
        language: com.jyotish.sakha.core.common.Language,
        errors: ConcurrentLinkedQueue<InsightError>
    ): LoadedInsights {
        return withContext(dispatcher) {
            ensureActive()

            // Stage 1: Precompute shared natal prerequisites (dasha timeline & ashtakavarga) once.
            val dashaTimeline = try {
                dashaTimelineProvider(chart)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dasha calculation failed", e)
                errors.add(InsightError(InsightErrorType.DASHA, StringKey.DASHA_ERROR))
                errors.add(InsightError(InsightErrorType.TODAY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                errors.add(InsightError(InsightErrorType.TOMORROW_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                errors.add(InsightError(InsightErrorType.WEEKLY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                return@withContext LoadedInsights(
                    dashaTimeline = null,
                    todayHoroscope = null,
                    tomorrowHoroscope = null,
                    weeklyHoroscope = null
                )
            }

            ensureActive()

            try {
                horoscopeCalculator.precomputeNatalData(chart, dashaTimeline)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Natal data precomputation failed", e)
                errors.add(InsightError(InsightErrorType.TODAY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                errors.add(InsightError(InsightErrorType.TOMORROW_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                errors.add(InsightError(InsightErrorType.WEEKLY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                return@withContext LoadedInsights(
                    dashaTimeline = dashaTimeline,
                    todayHoroscope = null,
                    tomorrowHoroscope = null,
                    weeklyHoroscope = null
                )
            }

            // Stage 2: Compute the 7 unique dates (today .. today + 6) once each.
            val dailyByOffset = arrayOfNulls<HoroscopeCalculator.DailyHoroscope>(WEEK_DAY_COUNT)
            for (dayOffset in 0 until WEEK_DAY_COUNT) {
                ensureActive()
                val date = today.plusDays(dayOffset.toLong())
                dailyByOffset[dayOffset] = try {
                    horoscopeCalculator.calculateDailyHoroscope(chart, date, language)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    when (dayOffset) {
                        0 -> {
                            Log.e(TAG, "Today's horoscope calculation failed", e)
                            errors.add(InsightError(InsightErrorType.TODAY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                        }
                        1 -> {
                            Log.e(TAG, "Tomorrow's horoscope calculation failed", e)
                            errors.add(InsightError(InsightErrorType.TOMORROW_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                        }
                        else -> {
                            Log.w(TAG, "Failed to calculate horoscope for $date", e)
                        }
                    }
                    null
                }
            }

            // Stage 3: Derive today, tomorrow, and weekly horoscope from the 7 computed days.
            val todayHoroscope = dailyByOffset[0]
            val tomorrowHoroscope = dailyByOffset[1]
            val successfulDailyHoroscopes = dailyByOffset.filterNotNull()

            ensureActive()

            val weeklyHoroscope = try {
                weeklyHoroscopeBuilder(chart, today, language, successfulDailyHoroscopes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Weekly horoscope calculation failed", e)
                errors.add(InsightError(InsightErrorType.WEEKLY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED))
                null
            }

            LoadedInsights(
                dashaTimeline = dashaTimeline,
                todayHoroscope = todayHoroscope,
                tomorrowHoroscope = tomorrowHoroscope,
                weeklyHoroscope = weeklyHoroscope
            )
        }
    }

    fun refreshInsights(chart: VedicChart?) {
        clearCache()
        loadInsights(chart)
    }

    private fun resolveZoneId(timezone: String): ZoneId {
        return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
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
        private const val WEEK_DAY_COUNT = 7
    }
}
