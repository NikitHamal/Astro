package com.jyotish.sakha.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.ManglikDoshaCalculator
import com.jyotish.sakha.ephemeris.SadeSatiCalculator
import com.jyotish.sakha.ephemeris.ShadbalaCalculator
import com.jyotish.sakha.ephemeris.TransitAnalyzer
import com.jyotish.sakha.ephemeris.YogaCalculator
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.util.ChartUtils
import com.jyotish.sakha.util.TimezoneSanitizer
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * The one place the app's findings meet.
 *
 * Nothing here is a new calculation. Every figure below already had a screen —
 * or, in the case of Manglik dosha and Sade Sati, already had a calculator and
 * *no* screen, so the app was computing them for the exporter and the
 * matchmaker and showing the reader nothing. This ViewModel runs the same
 * calculators once, keeps the one or two numbers each of them leads with, and
 * throws the rest away; the detail screens are still where detail lives.
 *
 * Each block is guarded on its own. A chart that cannot produce Ashtakavarga
 * should still show its dasha, so a failure inside one calculator nulls that
 * card instead of emptying the dashboard.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val transitAnalyzer: TransitAnalyzer
) : ViewModel() {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var cachedKey: String? = null
    private var cachedSummary: DashboardSummary? = null

    fun load(chart: VedicChart?) {
        if (chart == null) {
            _uiState.value = DashboardUiState.Idle
            return
        }

        // Sade Sati moves with Saturn, so the key carries the day as well as
        // the chart: the same chart opened tomorrow is a different reading.
        val zone = TimezoneSanitizer.resolveZoneId(chart.birthData.timezone)
        val today = LocalDateTime.now(zone).toLocalDate()
        val key = ChartUtils.generateChartKey(chart) + "|" + today

        cachedSummary?.let {
            if (cachedKey == key) {
                _uiState.value = DashboardUiState.Success(it)
                return
            }
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = DashboardUiState.Loading
            try {
                val summary = withContext(Dispatchers.Default) { build(chart) }
                cachedKey = key
                cachedSummary = summary
                _uiState.value = DashboardUiState.Success(summary)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = DashboardUiState.Error(e.message.orEmpty())
            }
        }
    }

    fun retry(chart: VedicChart?) {
        cachedKey = null
        cachedSummary = null
        load(chart)
    }

    private suspend fun build(chart: VedicChart): DashboardSummary = coroutineScope {
        val zone = TimezoneSanitizer.resolveZoneId(chart.birthData.timezone)
        val now = LocalDateTime.now(zone)

        val periodDeferred = async(Dispatchers.Default) {
            runCatching {
                val timeline = DashaCalculator.calculateDashaTimeline(chart)
                val at = timeline.getDashaAtDate(now)
                val maha = at.mahadasha ?: return@runCatching null
                val span = java.time.Duration.between(maha.startDate, maha.endDate).seconds
                val done = java.time.Duration.between(maha.startDate, now).seconds
                DashboardPeriod(
                    mahadasha = maha.planet,
                    mahadashaStart = maha.startDate,
                    mahadashaEnd = maha.endDate,
                    antardasha = at.antardasha?.planet,
                    antardashaEnd = at.antardasha?.endDate,
                    pratyantardasha = at.pratyantardasha?.planet,
                    pratyantardashaEnd = at.pratyantardasha?.endDate,
                    elapsedFraction = if (span > 0L) (done.toFloat() / span.toFloat()).coerceIn(0f, 1f) else 0f
                )
            }.getOrNull()
        }

        val shadbalaDeferred = async(Dispatchers.Default) {
            runCatching { ShadbalaCalculator.calculateShadbala(appContext, chart) }.getOrNull()
        }

        val yogasDeferred = async(Dispatchers.Default) {
            runCatching {
                val shadbala = shadbalaDeferred.await()
                val analysis = YogaCalculator.calculateYogas(chart, shadbala)
                DashboardYogas(
                    total = analysis.allYogas.size,
                    supportive = analysis.allYogas.count { it.isAuspicious },
                    challenging = analysis.allYogas.count { !it.isAuspicious },
                    overallStrength = (analysis.overallYogaStrength / 100.0).toFloat().coerceIn(0f, 1f),
                    strongest = analysis.allYogas.maxByOrNull { it.strengthPercentage }
                )
            }.getOrNull()
        }

        val strengthDeferred = async(Dispatchers.Default) {
            runCatching {
                val analysis = shadbalaDeferred.await() ?: return@runCatching null
                DashboardStrength(
                    overallPercent = analysis.overallStrengthScore,
                    strongest = analysis.strongestPlanet,
                    weakest = analysis.weakestPlanet,
                    meetingRequirement = analysis.planetaryStrengths.values.count { it.isStrong },
                    planetCount = analysis.planetaryStrengths.size
                )
            }.getOrNull()
        }

        val bindusDeferred = async(Dispatchers.Default) {
            runCatching {
                val sav = AshtakavargaCalculator.calculateAshtakavarga(chart).sarvashtakavarga
                DashboardBindus(
                    total = sav.totalBindus,
                    bestSign = sav.strongestSign,
                    bestBindus = sav.getBindusForSign(sav.strongestSign),
                    weakestSign = sav.weakestSign,
                    weakestBindus = sav.getBindusForSign(sav.weakestSign)
                )
            }.getOrNull()
        }

        val manglikDeferred = async(Dispatchers.Default) {
            runCatching {
                val analysis = ManglikDoshaCalculator.calculateManglikDosha(chart)
                val present = analysis.isManglik &&
                    analysis.effectiveLevel != ManglikDoshaCalculator.ManglikLevel.NONE
                DashboardManglik(present = present, level = analysis.effectiveLevel)
            }.getOrNull()
        }

        val sadeSatiDeferred = async(Dispatchers.Default) {
            runCatching {
                val saturn = transitAnalyzer
                    .getCurrentTransitPositions(chart.birthData.timezone)
                    .firstOrNull { it.planet == Planet.SATURN }
                    ?: return@runCatching null
                val analysis = SadeSatiCalculator.calculateSadeSati(
                    natalChart = chart,
                    currentSaturnLongitude = saturn.longitude,
                    currentSaturnSpeed = saturn.speed
                )
                DashboardSadeSati(
                    active = analysis.isActive,
                    phase = analysis.currentPhase,
                    progress = analysis.progressInCurrentPhase.toFloat().coerceIn(0f, 1f)
                )
            }.getOrNull()
        }

        val kaalSarpaDeferred = async(Dispatchers.Default) {
            runCatching { YogaCalculator.hasKalaSarpaYoga(chart) }.getOrNull()
        }

        DashboardSummary(
            period = periodDeferred.await(),
            ascendant = ZodiacSign.fromLongitude(chart.ascendant),
            moonPosition = chart.planetPositions.firstOrNull { it.planet == Planet.MOON },
            sunSign = chart.planetPositions.firstOrNull { it.planet == Planet.SUN }?.sign,
            yogas = yogasDeferred.await(),
            strength = strengthDeferred.await(),
            bindus = bindusDeferred.await(),
            manglik = manglikDeferred.await(),
            sadeSati = sadeSatiDeferred.await(),
            kaalSarpa = kaalSarpaDeferred.await()
        )
    }
}

sealed class DashboardUiState {
    data object Idle : DashboardUiState()
    data object Loading : DashboardUiState()
    data class Success(val summary: DashboardSummary) : DashboardUiState()
    data class Error(val message: String) : DashboardUiState()
}

data class DashboardSummary(
    val period: DashboardPeriod?,
    val ascendant: ZodiacSign,
    val moonPosition: com.jyotish.sakha.core.model.PlanetPosition?,
    val sunSign: ZodiacSign?,
    val yogas: DashboardYogas?,
    val strength: DashboardStrength?,
    val bindus: DashboardBindus?,
    val manglik: DashboardManglik?,
    val sadeSati: DashboardSadeSati?,
    val kaalSarpa: Boolean?
) {
    /** True when nothing is flagged — used to replace three "Not present" rows with one line. */
    val cautionsClear: Boolean
        get() = manglik?.present != true && sadeSati?.active != true && kaalSarpa != true
}

data class DashboardPeriod(
    val mahadasha: Planet,
    val mahadashaStart: LocalDateTime,
    val mahadashaEnd: LocalDateTime,
    val antardasha: Planet?,
    val antardashaEnd: LocalDateTime?,
    val pratyantardasha: Planet?,
    val pratyantardashaEnd: LocalDateTime?,
    val elapsedFraction: Float
)

data class DashboardYogas(
    val total: Int,
    val supportive: Int,
    val challenging: Int,
    val overallStrength: Float,
    val strongest: Yoga?
)

data class DashboardStrength(
    val overallPercent: Double,
    val strongest: Planet,
    val weakest: Planet,
    val meetingRequirement: Int,
    val planetCount: Int
)

data class DashboardBindus(
    val total: Int,
    val bestSign: ZodiacSign,
    val bestBindus: Int,
    val weakestSign: ZodiacSign,
    val weakestBindus: Int
)

data class DashboardManglik(
    val present: Boolean,
    val level: ManglikDoshaCalculator.ManglikLevel
)

data class DashboardSadeSati(
    val active: Boolean,
    val phase: SadeSatiCalculator.SadeSatiPhase?,
    val progress: Float
)
