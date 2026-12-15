package com.jyotish.sakha.data.cache

import android.content.Context
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.di.DefaultDispatcher
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DashaUtils
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartData
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.RetrogradeCombustionCalculator
import com.jyotish.sakha.ephemeris.ShadbalaAnalysis
import com.jyotish.sakha.ephemeris.ShadbalaCalculator
import com.jyotish.sakha.ephemeris.YogaCalculator
import com.jyotish.sakha.ephemeris.yoga.YogaAnalysis
import com.jyotish.sakha.util.ChartUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Shared, bounded, thread-safe in-memory cache for heavy ephemeris calculations.
 *
 * - Runs all computations on [@DefaultDispatcher] so Compose screens never block the main thread.
 * - Uses [@ApplicationContext] for [ShadbalaCalculator.calculateShadbala] so no Activity context is retained.
 * - Deduplicates concurrent in-flight requests for the same cache key.
 * - Bounds cached charts with LRU eviction ([DEFAULT_MAX_CHARTS]).
 * - Automatically clears stale entries when ayanamsa or dasha year basis settings change.
 */
@Singleton
class ChartCalculationCache private constructor(
    private val defaultDispatcher: CoroutineDispatcher,
    private val maxCharts: Int,
    private val calculateDasha: (VedicChart) -> DashaCalculator.DashaTimeline,
    private val calculatePlanetaryConditions: (VedicChart) -> RetrogradeCombustionCalculator.PlanetaryConditionAnalysis,
    private val calculateShadbala: (VedicChart) -> ShadbalaAnalysis,
    private val calculateYogas: (VedicChart) -> YogaAnalysis,
    private val calculateAshtakavarga: (VedicChart) -> AshtakavargaCalculator.AshtakavargaAnalysis,
    private val calculateDivisionalChart: (VedicChart, DivisionalChartType) -> DivisionalChartData,
    private val dashaYearBasisProvider: () -> DashaUtils.DashaYearBasis,
    invalidationTrigger: Flow<Any>?
) {

    @Inject
    constructor(
        @ApplicationContext appContext: Context,
        @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
        astrologySettingsManager: AstrologySettingsManager
    ) : this(
        defaultDispatcher = defaultDispatcher,
        maxCharts = DEFAULT_MAX_CHARTS,
        calculateDasha = { chart -> DashaCalculator.calculateDashaTimeline(chart) },
        calculatePlanetaryConditions = { chart ->
            RetrogradeCombustionCalculator.analyzePlanetaryConditions(chart)
        },
        calculateShadbala = { chart ->
            ShadbalaCalculator.calculateShadbala(appContext.applicationContext ?: appContext, chart)
        },
        calculateYogas = { chart -> YogaCalculator.calculateYogas(chart) },
        calculateAshtakavarga = { chart -> AshtakavargaCalculator.calculateAshtakavarga(chart) },
        calculateDivisionalChart = { chart, type ->
            DivisionalChartCalculator.calculateDivisionalChart(chart, type)
        },
        dashaYearBasisProvider = { DashaUtils.getDefaultYearBasis() },
        invalidationTrigger = merge(
            astrologySettingsManager.ayanamsa.drop(1),
            astrologySettingsManager.dashaYearBasis.drop(1)
        )
    )

    private class ChartCacheBucket {
        val dashaTimelines = mutableMapOf<String, DashaCalculator.DashaTimeline>()
        var planetaryConditions: RetrogradeCombustionCalculator.PlanetaryConditionAnalysis? = null
        var shadbala: ShadbalaAnalysis? = null
        var yogaAnalysis: YogaAnalysis? = null
        var ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis? = null
        val divisionalCharts = mutableMapOf<DivisionalChartType, DivisionalChartData>()
    }

    private val lock = Any()
    private val cacheScope = CoroutineScope(SupervisorJob() + defaultDispatcher)
    private var generation: Long = 0L

    private val buckets = object : LinkedHashMap<String, ChartCacheBucket>(maxCharts + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ChartCacheBucket>?): Boolean {
            return size > maxCharts
        }
    }

    private val inFlight = HashMap<String, Deferred<Any>>()

    init {
        if (invalidationTrigger != null) {
            cacheScope.launch {
                invalidationTrigger.collect {
                    clear()
                }
            }
        }
    }

    fun chartKey(chart: VedicChart): String = ChartUtils.generateChartKey(chart)

    fun dashaKey(chart: VedicChart): String =
        "${ChartUtils.generateChartKey(chart)}|basis|${dashaYearBasisProvider().name}"

    fun divisionalChartKey(chart: VedicChart, chartType: DivisionalChartType): String =
        "${ChartUtils.generateChartKey(chart)}|varga|${chartType.name}"

    fun getCachedDashaTimeline(chart: VedicChart): DashaCalculator.DashaTimeline? {
        val baseKey = chartKey(chart)
        val basisKey = dashaYearBasisProvider().name
        return synchronized(lock) {
            buckets[baseKey]?.dashaTimelines?.get(basisKey)
        }
    }

    fun getCachedPlanetaryConditions(chart: VedicChart): RetrogradeCombustionCalculator.PlanetaryConditionAnalysis? {
        val baseKey = chartKey(chart)
        return synchronized(lock) {
            buckets[baseKey]?.planetaryConditions
        }
    }

    fun getCachedShadbala(chart: VedicChart): ShadbalaAnalysis? {
        val baseKey = chartKey(chart)
        return synchronized(lock) {
            buckets[baseKey]?.shadbala
        }
    }

    fun getCachedYogas(chart: VedicChart): YogaAnalysis? {
        val baseKey = chartKey(chart)
        return synchronized(lock) {
            buckets[baseKey]?.yogaAnalysis
        }
    }

    fun getCachedAshtakavarga(chart: VedicChart): AshtakavargaCalculator.AshtakavargaAnalysis? {
        val baseKey = chartKey(chart)
        return synchronized(lock) {
            buckets[baseKey]?.ashtakavarga
        }
    }

    fun getCachedDivisionalChart(chart: VedicChart, chartType: DivisionalChartType): DivisionalChartData? {
        val baseKey = chartKey(chart)
        return synchronized(lock) {
            buckets[baseKey]?.divisionalCharts?.get(chartType)
        }
    }

    suspend fun getDashaTimeline(chart: VedicChart): DashaCalculator.DashaTimeline {
        val baseKey = chartKey(chart)
        val basisKey = dashaYearBasisProvider().name
        val entryKey = "dasha|$baseKey|basis|$basisKey"
        return getOrCompute(
            chartKey = baseKey,
            entryKey = entryKey,
            readCached = { it.dashaTimelines[basisKey] },
            writeCached = { bucket, value -> bucket.dashaTimelines[basisKey] = value },
            compute = { calculateDasha(chart) }
        )
    }

    suspend fun getPlanetaryConditions(
        chart: VedicChart
    ): RetrogradeCombustionCalculator.PlanetaryConditionAnalysis {
        val baseKey = chartKey(chart)
        val entryKey = "conditions|$baseKey"
        return getOrCompute(
            chartKey = baseKey,
            entryKey = entryKey,
            readCached = { it.planetaryConditions },
            writeCached = { bucket, value -> bucket.planetaryConditions = value },
            compute = { calculatePlanetaryConditions(chart) }
        )
    }

    suspend fun getShadbala(chart: VedicChart): ShadbalaAnalysis {
        val baseKey = chartKey(chart)
        val entryKey = "shadbala|$baseKey"
        return getOrCompute(
            chartKey = baseKey,
            entryKey = entryKey,
            readCached = { it.shadbala },
            writeCached = { bucket, value -> bucket.shadbala = value },
            compute = { calculateShadbala(chart) }
        )
    }

    suspend fun getYogas(chart: VedicChart): YogaAnalysis {
        val baseKey = chartKey(chart)
        val entryKey = "yogas|$baseKey"
        return getOrCompute(
            chartKey = baseKey,
            entryKey = entryKey,
            readCached = { it.yogaAnalysis },
            writeCached = { bucket, value -> bucket.yogaAnalysis = value },
            compute = { calculateYogas(chart) }
        )
    }

    suspend fun getAshtakavarga(chart: VedicChart): AshtakavargaCalculator.AshtakavargaAnalysis {
        val baseKey = chartKey(chart)
        val entryKey = "ashtakavarga|$baseKey"
        return getOrCompute(
            chartKey = baseKey,
            entryKey = entryKey,
            readCached = { it.ashtakavarga },
            writeCached = { bucket, value -> bucket.ashtakavarga = value },
            compute = { calculateAshtakavarga(chart) }
        )
    }

    suspend fun getDivisionalChart(
        chart: VedicChart,
        chartType: DivisionalChartType
    ): DivisionalChartData {
        val baseKey = chartKey(chart)
        val entryKey = "varga|$baseKey|${chartType.name}"
        return getOrCompute(
            chartKey = baseKey,
            entryKey = entryKey,
            readCached = { it.divisionalCharts[chartType] },
            writeCached = { bucket, value -> bucket.divisionalCharts[chartType] = value },
            compute = { calculateDivisionalChart(chart, chartType) }
        )
    }

    fun clear() {
        val toCancel: List<Deferred<*>>
        synchronized(lock) {
            generation++
            buckets.clear()
            toCancel = inFlight.values.toList()
            inFlight.clear()
        }
        toCancel.forEach { it.cancel() }
    }

    fun clearDashaCache() {
        val toCancel: List<Deferred<*>>
        synchronized(lock) {
            buckets.values.forEach { it.dashaTimelines.clear() }
            val dashaKeys = inFlight.keys.filter { it.startsWith("dasha|") }
            toCancel = dashaKeys.mapNotNull { inFlight.remove(it) }
        }
        toCancel.forEach { it.cancel() }
    }

    internal fun cachedChartCount(): Int = synchronized(lock) { buckets.size }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun <T : Any> getOrCompute(
        chartKey: String,
        entryKey: String,
        readCached: (ChartCacheBucket) -> T?,
        writeCached: (ChartCacheBucket, T) -> Unit,
        compute: () -> T
    ): T {
        val (cachedValue, deferred) = synchronized(lock) {
            val existing = buckets[chartKey]?.let(readCached)
            if (existing != null) {
                existing to null
            } else {
                @Suppress("UNCHECKED_CAST")
                val running = inFlight[entryKey] as? Deferred<T>
                if (running != null && running.isActive) {
                    null to running
                } else {
                    val startGeneration = generation
                    val created = cacheScope.async(defaultDispatcher, start = CoroutineStart.LAZY) {
                        compute()
                    }
                    inFlight[entryKey] = created
                    created.invokeOnCompletion { throwable ->
                        synchronized(lock) {
                            if (inFlight[entryKey] === created) {
                                inFlight.remove(entryKey)
                            }
                            if (throwable == null && generation == startGeneration) {
                                val result = created.getCompleted()
                                val bucket = buckets.getOrPut(chartKey) { ChartCacheBucket() }
                                writeCached(bucket, result)
                            }
                        }
                    }
                    null to created
                }
            }
        }

        if (cachedValue != null) {
            return cachedValue
        }
        return deferred!!.await()
    }

    companion object {
        const val DEFAULT_MAX_CHARTS = 4

        internal fun createForTesting(
            defaultDispatcher: CoroutineDispatcher,
            maxCharts: Int = DEFAULT_MAX_CHARTS,
            calculateDasha: (VedicChart) -> DashaCalculator.DashaTimeline = {
                DashaCalculator.calculateDashaTimeline(it)
            },
            calculatePlanetaryConditions: (VedicChart) -> RetrogradeCombustionCalculator.PlanetaryConditionAnalysis = {
                RetrogradeCombustionCalculator.analyzePlanetaryConditions(it)
            },
            calculateShadbala: (VedicChart) -> ShadbalaAnalysis = {
                error("Shadbala calculator requires an Android Context or test double")
            },
            calculateYogas: (VedicChart) -> YogaAnalysis = {
                YogaCalculator.calculateYogas(it)
            },
            calculateAshtakavarga: (VedicChart) -> AshtakavargaCalculator.AshtakavargaAnalysis = {
                AshtakavargaCalculator.calculateAshtakavarga(it)
            },
            calculateDivisionalChart: (VedicChart, DivisionalChartType) -> DivisionalChartData = { chart, type ->
                DivisionalChartCalculator.calculateDivisionalChart(chart, type)
            },
            dashaYearBasisProvider: () -> DashaUtils.DashaYearBasis = {
                DashaUtils.getDefaultYearBasis()
            },
            invalidationTrigger: Flow<Any>? = null
        ): ChartCalculationCache = ChartCalculationCache(
            defaultDispatcher = defaultDispatcher,
            maxCharts = maxCharts,
            calculateDasha = calculateDasha,
            calculatePlanetaryConditions = calculatePlanetaryConditions,
            calculateShadbala = calculateShadbala,
            calculateYogas = calculateYogas,
            calculateAshtakavarga = calculateAshtakavarga,
            calculateDivisionalChart = calculateDivisionalChart,
            dashaYearBasisProvider = dashaYearBasisProvider,
            invalidationTrigger = invalidationTrigger
        )
    }
}
