package com.jyotish.sakha.data.cache

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DashaUtils
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.KalaBala
import com.jyotish.sakha.ephemeris.PlanetaryShadbala
import com.jyotish.sakha.ephemeris.RetrogradeCombustionCalculator
import com.jyotish.sakha.ephemeris.ShadbalaAnalysis
import com.jyotish.sakha.ephemeris.SthanaBala
import com.jyotish.sakha.ephemeris.StrengthRating
import com.jyotish.sakha.ephemeris.YogaCalculator
import com.jyotish.sakha.ui.viewmodel.AsyncAnalysisState
import com.jyotish.sakha.ui.viewmodel.ChartAnalysisCacheViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.system.measureNanoTime

class ChartCalculationCacheTest {

    private lateinit var workerExecutor: java.util.concurrent.ExecutorService
    private lateinit var workerDispatcher: CoroutineDispatcher
    private lateinit var originalYearBasis: DashaUtils.DashaYearBasis

    @Before
    fun setUp() {
        originalYearBasis = DashaUtils.getDefaultYearBasis()
        val counter = AtomicInteger(0)
        workerExecutor = Executors.newFixedThreadPool(4) { runnable ->
            Thread(runnable, "test-bg-worker-${counter.incrementAndGet()}").apply {
                isDaemon = true
            }
        }
        workerDispatcher = workerExecutor.asCoroutineDispatcher()
    }

    @After
    fun tearDown() {
        DashaUtils.setDefaultYearBasis(originalYearBasis)
        workerExecutor.shutdownNow()
    }

    @Test
    fun allSixCalculationsRunOnInjectedBackgroundDispatcherAndReturnIdenticalResults() = runBlocking {
        val chart = createSampleChart(id = 1L, name = "Aarav", year = 1995)
        val mainThreadName = Thread.currentThread().name
        val threadsUsed = mutableMapOf<String, String>()
        val dummyShadbala = createDummyShadbalaAnalysis(chart)

        val cache = ChartCalculationCache.createForTesting(
            defaultDispatcher = workerDispatcher,
            calculateDasha = {
                threadsUsed["dasha"] = Thread.currentThread().name
                DashaCalculator.calculateDashaTimeline(it)
            },
            calculatePlanetaryConditions = {
                threadsUsed["conditions"] = Thread.currentThread().name
                RetrogradeCombustionCalculator.analyzePlanetaryConditions(it)
            },
            calculateShadbala = {
                threadsUsed["shadbala"] = Thread.currentThread().name
                dummyShadbala
            },
            calculateYogas = {
                threadsUsed["yogas"] = Thread.currentThread().name
                YogaCalculator.calculateYogas(it)
            },
            calculateAshtakavarga = {
                threadsUsed["ashtakavarga"] = Thread.currentThread().name
                AshtakavargaCalculator.calculateAshtakavarga(it)
            },
            calculateDivisionalChart = { c, type ->
                threadsUsed["varga"] = Thread.currentThread().name
                DivisionalChartCalculator.calculateDivisionalChart(c, type)
            }
        )

        val expectedDasha = DashaCalculator.calculateDashaTimeline(chart)
        val expectedConditions = RetrogradeCombustionCalculator.analyzePlanetaryConditions(chart)
        val expectedYogas = YogaCalculator.calculateYogas(chart)
        val expectedAshtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
        val expectedNavamsa = DivisionalChartCalculator.calculateDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)

        val cachedDasha = cache.getDashaTimeline(chart)
        val cachedConditions = cache.getPlanetaryConditions(chart)
        val cachedShadbala = cache.getShadbala(chart)
        val cachedYogas = cache.getYogas(chart)
        val cachedAshtakavarga = cache.getAshtakavarga(chart)
        val cachedNavamsa = cache.getDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)

        // Every calculator must have run on the injected background dispatcher thread
        assertEquals(6, threadsUsed.size)
        threadsUsed.forEach { (calcName, threadName) ->
            assertTrue(
                "Expected $calcName to run on background worker, got $threadName (caller: $mainThreadName)",
                threadName.startsWith("test-bg-worker-") && threadName != mainThreadName
            )
        }

        // Results must match direct synchronous calculator outputs
        assertEquals(expectedDasha.birthDate, cachedDasha.birthDate)
        assertEquals(expectedDasha.mahadashas.size, cachedDasha.mahadashas.size)
        assertEquals(expectedDasha.mahadashas.map { it.planet }, cachedDasha.mahadashas.map { it.planet })

        assertEquals(expectedConditions.planetConditions.size, cachedConditions.planetConditions.size)
        assertEquals(expectedConditions.planetConditions.keys, cachedConditions.planetConditions.keys)

        assertSame(dummyShadbala, cachedShadbala)

        assertEquals(expectedYogas.allYogas.size, cachedYogas.allYogas.size)
        assertEquals(expectedYogas.allYogas.map { it.name }, cachedYogas.allYogas.map { it.name })

        assertEquals(expectedAshtakavarga.sarvashtakavarga.totalBindus, cachedAshtakavarga.sarvashtakavarga.totalBindus)
        assertEquals(expectedAshtakavarga.sarvashtakavarga.strongestSign, cachedAshtakavarga.sarvashtakavarga.strongestSign)

        assertEquals(expectedNavamsa.chartType, cachedNavamsa.chartType)
        assertEquals(expectedNavamsa.ascendantLongitude, cachedNavamsa.ascendantLongitude, 1e-6)
        assertEquals(expectedNavamsa.planetPositions.size, cachedNavamsa.planetPositions.size)
    }

    @Test
    fun concurrentRequestsForSameKeyDeduplicateToSingleComputation() = runBlocking {
        val chart = createSampleChart(id = 2L, name = "Sita", year = 1998)
        val invocationCount = AtomicInteger(0)
        val enteredGate = CountDownLatch(1)
        val releaseGate = CountDownLatch(1)

        val cache = ChartCalculationCache.createForTesting(
            defaultDispatcher = workerDispatcher,
            calculateYogas = {
                invocationCount.incrementAndGet()
                enteredGate.countDown()
                releaseGate.await(5, TimeUnit.SECONDS)
                YogaCalculator.calculateYogas(it)
            }
        )

        val callers = (1..6).map {
            async(Dispatchers.Default) {
                cache.getYogas(chart)
            }
        }

        assertTrue("Calculator should start executing", enteredGate.await(5, TimeUnit.SECONDS))
        delay(30)
        releaseGate.countDown()

        val results = callers.awaitAll()
        assertEquals("Concurrent requests must execute calculator only once", 1, invocationCount.get())
        results.forEach { result ->
            assertSame("All parallel callers should receive the same computed instance", results.first(), result)
        }
    }

    @Test
    fun repeatTabSwitchesReturnCachedResultsWithoutRecomputing() = runBlocking {
        val chart = createSampleChart(id = 3L, name = "Maya", year = 1992)
        val dashaCalls = AtomicInteger(0)
        val conditionsCalls = AtomicInteger(0)
        val shadbalaCalls = AtomicInteger(0)
        val yogaCalls = AtomicInteger(0)
        val ashtakavargaCalls = AtomicInteger(0)
        val vargaCalls = AtomicInteger(0)
        val dummyShadbala = createDummyShadbalaAnalysis(chart)

        val cache = ChartCalculationCache.createForTesting(
            defaultDispatcher = workerDispatcher,
            calculateDasha = { dashaCalls.incrementAndGet(); DashaCalculator.calculateDashaTimeline(it) },
            calculatePlanetaryConditions = {
                conditionsCalls.incrementAndGet()
                RetrogradeCombustionCalculator.analyzePlanetaryConditions(it)
            },
            calculateShadbala = { shadbalaCalls.incrementAndGet(); dummyShadbala },
            calculateYogas = { yogaCalls.incrementAndGet(); YogaCalculator.calculateYogas(it) },
            calculateAshtakavarga = {
                ashtakavargaCalls.incrementAndGet()
                AshtakavargaCalculator.calculateAshtakavarga(it)
            },
            calculateDivisionalChart = { c, t ->
                vargaCalls.incrementAndGet()
                DivisionalChartCalculator.calculateDivisionalChart(c, t)
            }
        )

        // Simulate 5 repeat tab switches across Home, Planets, Yogas, Dashas, Ashtakavarga, and Divisional dialog
        repeat(5) {
            cache.getDashaTimeline(chart)
            cache.getPlanetaryConditions(chart)
            cache.getShadbala(chart)
            cache.getYogas(chart)
            cache.getAshtakavarga(chart)
            cache.getDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)
        }

        assertEquals(1, dashaCalls.get())
        assertEquals(1, conditionsCalls.get())
        assertEquals(1, shadbalaCalls.get())
        assertEquals(1, yogaCalls.get())
        assertEquals(1, ashtakavargaCalls.get())
        assertEquals(1, vargaCalls.get())

        // Synchronous cache peeks must return cached values immediately
        assertNotNull(cache.getCachedDashaTimeline(chart))
        assertNotNull(cache.getCachedPlanetaryConditions(chart))
        assertNotNull(cache.getCachedShadbala(chart))
        assertNotNull(cache.getCachedYogas(chart))
        assertNotNull(cache.getCachedAshtakavarga(chart))
        assertNotNull(cache.getCachedDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA))
    }

    @Test
    fun dashaKeyIncludesYearBasisAndDivisionalKeyIncludesChartType() = runBlocking {
        val chart = createSampleChart(id = 4L, name = "Kiran", year = 1990)
        val dashaCalls = AtomicInteger(0)
        val vargaCalls = AtomicInteger(0)
        val currentBasis = AtomicReference(DashaUtils.DashaYearBasis.SAVANA_360)

        val cache = ChartCalculationCache.createForTesting(
            defaultDispatcher = workerDispatcher,
            calculateDasha = { dashaCalls.incrementAndGet(); DashaCalculator.calculateDashaTimeline(it) },
            calculateDivisionalChart = { c, t ->
                vargaCalls.incrementAndGet()
                DivisionalChartCalculator.calculateDivisionalChart(c, t)
            },
            dashaYearBasisProvider = { currentBasis.get() }
        )

        cache.getDashaTimeline(chart)
        cache.getDashaTimeline(chart)
        assertEquals(1, dashaCalls.get())

        currentBasis.set(DashaUtils.DashaYearBasis.TROPICAL_365_24219)
        cache.getDashaTimeline(chart)
        assertEquals("Changing DashaYearBasis must produce a distinct cache entry", 2, dashaCalls.get())

        val d9 = cache.getDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)
        val d10 = cache.getDivisionalChart(chart, DivisionalChartType.D10_DASAMSA)
        val d9Again = cache.getDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)
        assertEquals(2, vargaCalls.get())
        assertEquals(DivisionalChartType.D9_NAVAMSA, d9.chartType)
        assertEquals(DivisionalChartType.D10_DASAMSA, d10.chartType)
        assertSame(d9, d9Again)
    }

    @Test
    fun lruEvictionBoundsCacheToMaxCharts() = runBlocking {
        val chart1 = createSampleChart(id = 11L, name = "One", year = 1985)
        val chart2 = createSampleChart(id = 12L, name = "Two", year = 1990)
        val chart3 = createSampleChart(id = 13L, name = "Three", year = 1995)

        val cache = ChartCalculationCache.createForTesting(
            defaultDispatcher = workerDispatcher,
            maxCharts = 2
        )

        cache.getAshtakavarga(chart1)
        cache.getAshtakavarga(chart2)
        assertEquals(2, cache.cachedChartCount())
        assertNotNull(cache.getCachedAshtakavarga(chart1))
        assertNotNull(cache.getCachedAshtakavarga(chart2))

        // Touch chart1 so chart2 becomes least-recently-used
        cache.getAshtakavarga(chart1)
        cache.getAshtakavarga(chart3)

        assertEquals(2, cache.cachedChartCount())
        assertNotNull(cache.getCachedAshtakavarga(chart1))
        assertNull("Least-recently-used chart2 should have been evicted", cache.getCachedAshtakavarga(chart2))
        assertNotNull(cache.getCachedAshtakavarga(chart3))
    }

    @Test
    fun settingsInvalidationClearsStaleEntries() = runBlocking {
        val chart = createSampleChart(id = 20L, name = "Invalidation", year = 1994)
        val invalidationFlow = MutableSharedFlow<Any>(extraBufferCapacity = 4)
        val yogaCalls = AtomicInteger(0)

        val cache = ChartCalculationCache.createForTesting(
            defaultDispatcher = workerDispatcher,
            calculateYogas = {
                yogaCalls.incrementAndGet()
                YogaCalculator.calculateYogas(it)
            },
            invalidationTrigger = invalidationFlow
        )

        cache.getYogas(chart)
        assertEquals(1, yogaCalls.get())
        assertNotNull(cache.getCachedYogas(chart))

        invalidationFlow.tryEmit("AYANAMSA_CHANGED")
        delay(50)

        assertNull("Cache must be cleared on settings invalidation", cache.getCachedYogas(chart))
        cache.getYogas(chart)
        assertEquals("Recalculation should run after settings invalidation", 2, yogaCalls.get())
    }

    @Test
    fun viewModelCancelsObsoleteWorkAndServesRepeatHitsImmediately() = runBlocking {
        val chartA = createSampleChart(id = 30L, name = "ChartA", year = 1988)
        val chartB = createSampleChart(id = 31L, name = "ChartB", year = 2001)
        val chartAStarted = CompletableDeferred<Unit>()
        val releaseChartA = CountDownLatch(1)
        val yogaCalls = AtomicInteger(0)

        val cache = ChartCalculationCache.createForTesting(
            defaultDispatcher = workerDispatcher,
            calculateYogas = { chart ->
                yogaCalls.incrementAndGet()
                if (chart.birthData.name == "ChartA") {
                    chartAStarted.complete(Unit)
                    releaseChartA.await(5, TimeUnit.SECONDS)
                }
                YogaCalculator.calculateYogas(chart)
            }
        )

        val testScope = kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + workerDispatcher
        )
        val vm = ChartAnalysisCacheViewModel.createForTesting(cache, scope = testScope)
        vm.loadYogas(chartA)
        chartAStarted.await()

        // Switch to chartB while chartA is still computing
        vm.loadYogas(chartB)
        releaseChartA.countDown()

        // Wait for chartB to finish
        val expectedKeyB = vm.chartKey(chartB)
        var attempts = 0
        while (vm.yogasState.value !is AsyncAnalysisState.Success && attempts < 100) {
            delay(10)
            attempts++
        }

        val stateB = vm.yogasState.value
        assertTrue("Expected Success for chartB, got $stateB", stateB is AsyncAnalysisState.Success)
        assertEquals(expectedKeyB, (stateB as AsyncAnalysisState.Success).key)

        // Repeat tab switch for chartB is served synchronously from cache
        val callsBeforeRepeat = yogaCalls.get()
        assertNotNull(vm.peekYogas(chartB))
        vm.loadYogas(chartB)
        assertEquals(callsBeforeRepeat, yogaCalls.get())
    }

    @Test
    fun benchmarkBeforeAndAfterMainThreadCompositionTime() = runBlocking {
        val chart = createSampleChart(id = 99L, name = "Benchmark", year = 1993)
        val dummyShadbala = createDummyShadbalaAnalysis(chart)
        val cache = ChartCalculationCache.createForTesting(
            defaultDispatcher = workerDispatcher,
            calculateShadbala = { dummyShadbala }
        )

        // Warmup JVM JIT
        DashaCalculator.calculateDashaTimeline(chart)
        RetrogradeCombustionCalculator.analyzePlanetaryConditions(chart)
        YogaCalculator.calculateYogas(chart)
        AshtakavargaCalculator.calculateAshtakavarga(chart)
        DivisionalChartCalculator.calculateDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)

        val tabSwitchIterations = 10

        // BEFORE: synchronous composition work repeated on every tab switch (Home -> Planets -> Yogas -> Dashas -> Ashtakavarga -> Divisional dialog)
        val syncMainThreadNs = measureNanoTime {
            repeat(tabSwitchIterations) {
                DashaCalculator.calculateDashaTimeline(chart)
                RetrogradeCombustionCalculator.analyzePlanetaryConditions(chart)
                YogaCalculator.calculateYogas(chart)
                AshtakavargaCalculator.calculateAshtakavarga(chart)
                DivisionalChartCalculator.calculateDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)
            }
        }

        // Prime shared cache once on background worker
        cache.getDashaTimeline(chart)
        cache.getPlanetaryConditions(chart)
        cache.getShadbala(chart)
        cache.getYogas(chart)
        cache.getAshtakavarga(chart)
        cache.getDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)

        // AFTER: main-thread cache-hit peeks on repeat tab switches
        val cachedMainThreadNs = measureNanoTime {
            repeat(tabSwitchIterations) {
                assertNotNull(cache.getCachedDashaTimeline(chart))
                assertNotNull(cache.getCachedPlanetaryConditions(chart))
                assertNotNull(cache.getCachedShadbala(chart))
                assertNotNull(cache.getCachedYogas(chart))
                assertNotNull(cache.getCachedAshtakavarga(chart))
                assertNotNull(cache.getCachedDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA))
            }
        }

        val syncMs = syncMainThreadNs / 1_000_000.0
        val cachedMs = cachedMainThreadNs / 1_000_000.0
        val speedup = syncMainThreadNs.toDouble() / cachedMainThreadNs.coerceAtLeast(1L)
        println(
            "Main-thread composition benchmark ($tabSwitchIterations tab cycles): " +
                "BEFORE (sync)=${"%.3f".format(syncMs)} ms, " +
                "AFTER (cached)=${"%.3f".format(cachedMs)} ms, " +
                "speedup=${"%.1f".format(speedup)}x"
        )

        assertTrue(
            "Cached main-thread reads ($cachedMs ms) must be faster than synchronous calculations ($syncMs ms)",
            cachedMainThreadNs < syncMainThreadNs
        )
    }

    private fun createSampleChart(id: Long, name: String, year: Int): VedicChart {
        val birthData = BirthData(
            name = name,
            dateTime = LocalDateTime.of(year, 5, 14, 9, 30, 0),
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "Asia/Kathmandu",
            location = "Kathmandu, Nepal"
        )
        val longitudes = mapOf(
            Planet.SUN to 29.5,
            Planet.MOON to 112.4,
            Planet.MARS to 241.2,
            Planet.MERCURY to 18.7,
            Planet.JUPITER to 215.3,
            Planet.VENUS to 64.8,
            Planet.SATURN to 326.1,
            Planet.RAHU to 192.6,
            Planet.KETU to 12.6
        )
        val ascendant = 78.4
        val ascSignIndex = (ascendant / 30.0).toInt() % 12
        val positions = longitudes.map { (planet, lon) ->
            val sign = ZodiacSign.fromLongitude(lon)
            val degInSign = lon % 30.0
            val deg = degInSign.toInt().toDouble()
            val minFull = (degInSign - deg) * 60.0
            val min = minFull.toInt().toDouble()
            val sec = (minFull - min) * 60.0
            val (nakshatra, pada) = Nakshatra.fromLongitude(lon)
            val house = ((sign.ordinal - ascSignIndex + 12) % 12) + 1
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = if (planet == Planet.SATURN || planet == Planet.RAHU || planet == Planet.KETU) -0.05 else 0.95,
                sign = sign,
                degree = deg,
                minutes = min,
                seconds = sec,
                isRetrograde = planet == Planet.SATURN || planet == Planet.RAHU || planet == Planet.KETU,
                nakshatra = nakshatra,
                nakshatraPada = pada,
                house = house
            )
        }
        val houseCusps = (0 until 12).map { (ascendant + it * 30.0) % 360.0 }
        return VedicChart(
            id = id,
            birthData = birthData,
            julianDay = 2449851.66,
            ayanamsa = 23.78,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = positions,
            houseCusps = houseCusps,
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    private fun createDummyShadbalaAnalysis(chart: VedicChart): ShadbalaAnalysis {
        val entry = PlanetaryShadbala(
            planet = Planet.SUN,
            sthanaBala = SthanaBala(
                ucchaBala = 40.0,
                saptavargajaBala = 80.0,
                ojhayugmarasyamsaBala = 15.0,
                kendradiBala = 30.0,
                drekkanaBala = 15.0
            ),
            digBala = 45.0,
            kalaBala = KalaBala(
                nathonnathaBala = 40.0,
                pakshaBala = 30.0,
                tribhagaBala = 20.0,
                horaAdiBala = 20.0,
                ayanaBala = 10.0,
                yuddhaBala = 0.0
            ),
            chestaBala = 35.0,
            naisargikaBala = 60.0,
            drikBala = 10.0,
            totalVirupas = 450.0,
            totalRupas = 7.5,
            requiredRupas = 6.5,
            percentageOfRequired = 115.4,
            strengthRating = StrengthRating.STRONG
        )
        return ShadbalaAnalysis(
            chartId = chart.id.toString(),
            planetaryStrengths = mapOf(Planet.SUN to entry),
            strongestPlanet = Planet.SUN,
            weakestPlanet = Planet.SUN,
            overallStrengthScore = 75.0
        )
    }
}
