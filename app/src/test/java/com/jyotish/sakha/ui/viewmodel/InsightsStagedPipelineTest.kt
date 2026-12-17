package com.jyotish.sakha.ui.viewmodel

import android.app.Application
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.HoroscopeCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.write
import kotlin.system.measureNanoTime

class InsightsStagedPipelineTest {

    private val fixedToday: LocalDate = LocalDate.of(2026, 6, 15)

    private fun createChart(
        id: Long = 1L,
        name: String = "Test Native",
        birthDateTime: LocalDateTime = LocalDateTime.of(1995, 4, 18, 9, 30),
        baseLongitudeOffset: Double = 0.0
    ): VedicChart {
        val ascendant = (42.5 + baseLongitudeOffset) % 360.0
        val ascSignIndex = (ascendant / 30.0).toInt()
        val longitudes = mapOf(
            Planet.SUN to 4.2,
            Planet.MOON to 218.7,
            Planet.MARS to 105.4,
            Planet.MERCURY to 15.8,
            Planet.JUPITER to 231.1,
            Planet.VENUS to 332.6,
            Planet.SATURN to 326.9,
            Planet.RAHU to 192.3,
            Planet.KETU to 12.3
        )
        val planetPositions = Planet.MAIN_PLANETS.map { planet ->
            val lon = ((longitudes[planet] ?: 0.0) + baseLongitudeOffset) % 360.0
            val sign = ZodiacSign.fromLongitude(lon)
            val degInSign = lon % 30.0
            val deg = degInSign.toInt().toDouble()
            val minTotal = (degInSign - deg) * 60.0
            val min = minTotal.toInt().toDouble()
            val sec = (minTotal - min) * 60.0
            val (nakshatra, pada) = Nakshatra.fromLongitude(lon)
            val house = ((sign.ordinal - ascSignIndex + 12) % 12) + 1
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = if (planet == Planet.SATURN) -0.05 else 0.9,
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
        return VedicChart(
            id = id,
            birthData = BirthData(
                name = name,
                dateTime = birthDateTime,
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "UTC",
                location = "Kathmandu"
            ),
            julianDay = 2449825.8958,
            ayanamsa = 23.79,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = planetPositions,
            houseCusps = List(12) { (ascendant + it * 30.0) % 360.0 },
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    private fun createDeterministicTransitChart(birthData: BirthData): VedicChart {
        val daySeed = birthData.dateTime.toLocalDate().toEpochDay()
        val offset = ((daySeed % 360) * 13.17) % 360.0
        return createChart(
            id = daySeed,
            name = birthData.name,
            birthDateTime = birthData.dateTime,
            baseLongitudeOffset = offset
        )
    }

    private suspend fun awaitTerminalState(viewModel: InsightsViewModel): InsightsUiState {
        return withTimeout(15_000) {
            viewModel.uiState.first { it is InsightsUiState.Success || it is InsightsUiState.Error }
        }
    }

    @Test
    fun coldLoadExecutesSharedNatalOnceAndSevenUniqueDays() = runBlocking {
        val chart = createChart()
        val dashaCalls = AtomicInteger(0)
        val ashtakavargaCalls = AtomicInteger(0)
        val transitDates = Collections.synchronizedList(mutableListOf<LocalDate>())

        val calculator = HoroscopeCalculator(
            transitChartProvider = { birthData ->
                transitDates.add(birthData.dateTime.toLocalDate())
                createDeterministicTransitChart(birthData)
            },
            dashaCalculator = { c ->
                dashaCalls.incrementAndGet()
                DashaCalculator.calculateDashaTimeline(c)
            },
            ashtakavargaCalculator = { c ->
                ashtakavargaCalls.incrementAndGet()
                AshtakavargaCalculator.calculateAshtakavarga(c)
            }
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                dashaTimelineProvider = { c ->
                    dashaCalls.incrementAndGet()
                    DashaCalculator.calculateDashaTimeline(c)
                },
                todayProvider = { fixedToday },
                scopeOverride = scope
            )

            viewModel.loadInsights(chart)
            val state = awaitTerminalState(viewModel)
            assertTrue("Expected Success state, got $state", state is InsightsUiState.Success)
            val data = (state as InsightsUiState.Success).data

            assertEquals("DashaCalculator should be invoked exactly once", 1, dashaCalls.get())
            assertEquals("AshtakavargaCalculator should be invoked exactly once", 1, ashtakavargaCalls.get())
            assertEquals("Transit chart should be computed for 7 unique dates", 7, transitDates.size)
            assertEquals(
                (0L until 7L).map { fixedToday.plusDays(it) },
                transitDates.toList()
            )
            assertNotNull(data.dashaTimeline)
            assertNotNull(data.todayHoroscope)
            assertNotNull(data.tomorrowHoroscope)
            assertNotNull(data.weeklyHoroscope)
            assertEquals(data.todayHoroscope?.planetaryInfluences, data.planetaryInfluences)
            assertTrue("Expected no errors, got ${data.errors}", data.errors.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun coldLoadPopulatesAllCachesForSubsequentDirectCalls() = runBlocking {
        val chart = createChart()
        val dashaCalls = AtomicInteger(0)
        val ashtakavargaCalls = AtomicInteger(0)
        val transitCalls = AtomicInteger(0)

        val calculator = HoroscopeCalculator(
            transitChartProvider = { birthData ->
                transitCalls.incrementAndGet()
                createDeterministicTransitChart(birthData)
            },
            dashaCalculator = { c ->
                dashaCalls.incrementAndGet()
                DashaCalculator.calculateDashaTimeline(c)
            },
            ashtakavargaCalculator = { c ->
                ashtakavargaCalls.incrementAndGet()
                AshtakavargaCalculator.calculateAshtakavarga(c)
            }
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                dashaTimelineProvider = { c ->
                    dashaCalls.incrementAndGet()
                    DashaCalculator.calculateDashaTimeline(c)
                },
                todayProvider = { fixedToday },
                scopeOverride = scope
            )

            viewModel.loadInsights(chart)
            val state = awaitTerminalState(viewModel) as InsightsUiState.Success

            // Direct calls after staged load must hit warm caches with zero new calculations
            for (dayOffset in 0L until 7L) {
                val daily = calculator.calculateDailyHoroscope(chart, fixedToday.plusDays(dayOffset), Language.ENGLISH)
                if (dayOffset == 0L) assertEquals(state.data.todayHoroscope, daily)
                if (dayOffset == 1L) assertEquals(state.data.tomorrowHoroscope, daily)
            }
            val weekly = calculator.calculateWeeklyHoroscope(chart, fixedToday, Language.ENGLISH)
            assertEquals(state.data.weeklyHoroscope, weekly)

            assertEquals(1, dashaCalls.get())
            assertEquals(1, ashtakavargaCalls.get())
            assertEquals(7, transitCalls.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun stagedPipelineMatchesBaselineOutputFieldForField() = runBlocking {
        val chart = createChart()
        for (language in listOf(Language.ENGLISH, Language.NEPALI)) {
            val baselineCalculator = HoroscopeCalculator(
                transitChartProvider = ::createDeterministicTransitChart
            )
            val baselineToday = baselineCalculator.calculateDailyHoroscope(chart, fixedToday, language)
            val baselineTomorrow = baselineCalculator.calculateDailyHoroscope(chart, fixedToday.plusDays(1), language)
            val baselineWeekly = baselineCalculator.calculateWeeklyHoroscope(chart, fixedToday, language)

            val stagedCalculator = HoroscopeCalculator(
                transitChartProvider = ::createDeterministicTransitChart
            )
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val viewModel = InsightsViewModel(
                    application = Application(),
                    horoscopeCalculator = stagedCalculator,
                    languageProvider = { language },
                    todayProvider = { fixedToday },
                    scopeOverride = scope
                )
                viewModel.loadInsights(chart)
                val state = awaitTerminalState(viewModel) as InsightsUiState.Success
                val data = state.data

                assertEquals("Chart mismatch ($language)", chart, data.chart)
                assertNotNull("DashaTimeline should not be null ($language)", data.dashaTimeline)
                assertEquals("Today horoscope mismatch ($language)", baselineToday, data.todayHoroscope)
                assertEquals("Tomorrow horoscope mismatch ($language)", baselineTomorrow, data.tomorrowHoroscope)
                assertEquals("Weekly horoscope mismatch ($language)", baselineWeekly, data.weeklyHoroscope)
                assertEquals(
                    "Planetary influences mismatch ($language)",
                    baselineToday.planetaryInfluences,
                    data.planetaryInfluences
                )
                assertTrue("Expected empty errors ($language)", data.errors.isEmpty())
            } finally {
                scope.cancel()
            }
        }
    }

    @Test
    fun partialFailure_dashaFails_emitsErrorStateAndInvokesDashaOnce() = runBlocking {
        val chart = createChart()
        val dashaCalls = AtomicInteger(0)
        val ashtakavargaCalls = AtomicInteger(0)
        val transitCalls = AtomicInteger(0)

        val calculator = HoroscopeCalculator(
            transitChartProvider = {
                transitCalls.incrementAndGet()
                createDeterministicTransitChart(it)
            },
            dashaCalculator = {
                dashaCalls.incrementAndGet()
                throw IllegalStateException("Dasha failed")
            },
            ashtakavargaCalculator = {
                ashtakavargaCalls.incrementAndGet()
                AshtakavargaCalculator.calculateAshtakavarga(it)
            }
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                dashaTimelineProvider = {
                    dashaCalls.incrementAndGet()
                    throw IllegalStateException("Dasha failed")
                },
                todayProvider = { fixedToday },
                scopeOverride = scope
            )

            viewModel.loadInsights(chart)
            val state = awaitTerminalState(viewModel)

            assertEquals(InsightsUiState.Error(StringKey.ERROR_EPHEMERIS_DATA), state)
            assertEquals("Dasha should only be attempted once on failure", 1, dashaCalls.get())
            assertEquals("Ashtakavarga should not run after dasha failure", 0, ashtakavargaCalls.get())
            assertEquals("Transit should not run after dasha failure", 0, transitCalls.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun partialFailure_day0Fails_emitsTodayErrorAndPreservesTomorrowAndWeekly() = runBlocking {
        val chart = createChart()
        val calculator = HoroscopeCalculator(
            transitChartProvider = { birthData ->
                if (birthData.dateTime.toLocalDate() == fixedToday) {
                    throw RuntimeException("Day 0 transit failure")
                }
                createDeterministicTransitChart(birthData)
            }
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                todayProvider = { fixedToday },
                scopeOverride = scope
            )

            viewModel.loadInsights(chart)
            val state = awaitTerminalState(viewModel) as InsightsUiState.Success
            val data = state.data

            assertNotNull(data.dashaTimeline)
            assertNull(data.todayHoroscope)
            assertTrue(data.planetaryInfluences.isEmpty())
            assertNotNull(data.tomorrowHoroscope)
            assertNotNull(data.weeklyHoroscope)
            assertEquals(6, data.weeklyHoroscope!!.dailyHighlights.size)
            assertEquals(
                listOf(InsightError(InsightErrorType.TODAY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED)),
                data.errors
            )
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun partialFailure_day1Fails_emitsTomorrowErrorAndPreservesTodayAndWeekly() = runBlocking {
        val chart = createChart()
        val calculator = HoroscopeCalculator(
            transitChartProvider = { birthData ->
                if (birthData.dateTime.toLocalDate() == fixedToday.plusDays(1)) {
                    throw RuntimeException("Day 1 transit failure")
                }
                createDeterministicTransitChart(birthData)
            }
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                todayProvider = { fixedToday },
                scopeOverride = scope
            )

            viewModel.loadInsights(chart)
            val state = awaitTerminalState(viewModel) as InsightsUiState.Success
            val data = state.data

            assertNotNull(data.dashaTimeline)
            assertNotNull(data.todayHoroscope)
            assertEquals(data.todayHoroscope!!.planetaryInfluences, data.planetaryInfluences)
            assertNull(data.tomorrowHoroscope)
            assertNotNull(data.weeklyHoroscope)
            assertEquals(6, data.weeklyHoroscope!!.dailyHighlights.size)
            assertEquals(
                listOf(InsightError(InsightErrorType.TOMORROW_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED)),
                data.errors
            )
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun partialFailure_midWeekDayFails_preservesTodayTomorrowAndWeeklyWithoutErrors() = runBlocking {
        val chart = createChart()
        val calculator = HoroscopeCalculator(
            transitChartProvider = { birthData ->
                if (birthData.dateTime.toLocalDate() == fixedToday.plusDays(3)) {
                    throw RuntimeException("Day 3 transit failure")
                }
                createDeterministicTransitChart(birthData)
            }
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                todayProvider = { fixedToday },
                scopeOverride = scope
            )

            viewModel.loadInsights(chart)
            val state = awaitTerminalState(viewModel) as InsightsUiState.Success
            val data = state.data

            assertNotNull(data.todayHoroscope)
            assertNotNull(data.tomorrowHoroscope)
            assertNotNull(data.weeklyHoroscope)
            assertEquals(6, data.weeklyHoroscope!!.dailyHighlights.size)
            assertTrue("Mid-week day failure should not emit InsightError", data.errors.isEmpty())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun partialFailure_weeklyAggregationFails_emitsWeeklyErrorAndPreservesDaily() = runBlocking {
        val chart = createChart()
        val calculator = HoroscopeCalculator(
            transitChartProvider = ::createDeterministicTransitChart
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                todayProvider = { fixedToday },
                weeklyHoroscopeBuilder = { _, _, _, _ ->
                    throw IllegalStateException("Weekly aggregation failed")
                },
                scopeOverride = scope
            )

            viewModel.loadInsights(chart)
            val state = awaitTerminalState(viewModel) as InsightsUiState.Success
            val data = state.data

            assertNotNull(data.dashaTimeline)
            assertNotNull(data.todayHoroscope)
            assertNotNull(data.tomorrowHoroscope)
            assertNull(data.weeklyHoroscope)
            assertEquals(
                listOf(InsightError(InsightErrorType.WEEKLY_HOROSCOPE, StringKey.ERROR_ANALYSIS_FAILED)),
                data.errors
            )
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun regression_noOverlappingConcurrentDayOrNatalCalculations() = runBlocking {
        val chart = createChart()
        val activeOperations = AtomicInteger(0)
        val overlapDetected = AtomicBoolean(false)
        val duplicateDateDetected = AtomicBoolean(false)
        val seenDates = Collections.synchronizedSet(mutableSetOf<LocalDate>())

        val calculator = HoroscopeCalculator(
            transitChartProvider = { birthData ->
                if (activeOperations.incrementAndGet() > 1) {
                    overlapDetected.set(true)
                }
                try {
                    val date = birthData.dateTime.toLocalDate()
                    if (!seenDates.add(date)) {
                        duplicateDateDetected.set(true)
                    }
                    Thread.sleep(2)
                    createDeterministicTransitChart(birthData)
                } finally {
                    activeOperations.decrementAndGet()
                }
            }
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                todayProvider = { fixedToday },
                scopeOverride = scope
            )

            viewModel.loadInsights(chart)
            val state = awaitTerminalState(viewModel)
            assertTrue(state is InsightsUiState.Success)
            assertTrue("Detected overlapping concurrent calculations!", !overlapDetected.get())
            assertTrue("Detected duplicate daily calculation for the same date!", !duplicateDateDetected.get())
            assertEquals(7, seenDates.size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun cancellation_chartSwitchMidLoadCancelsPreviousJobCleanly() = runBlocking {
        val chartA = createChart(id = 1L, name = "Chart A", baseLongitudeOffset = 0.0)
        val chartB = createChart(id = 2L, name = "Chart B", baseLongitudeOffset = 45.0)

        val chartAStarted = CountDownLatch(1)
        val releaseChartA = CountDownLatch(1)
        val chartATransits = AtomicInteger(0)

        val calculator = HoroscopeCalculator(
            transitChartProvider = { birthData ->
                if (birthData.dateTime.toLocalDate() == fixedToday.plusDays(1) && chartATransits.incrementAndGet() == 1) {
                    chartAStarted.countDown()
                    releaseChartA.await(5, TimeUnit.SECONDS)
                }
                createDeterministicTransitChart(birthData)
            }
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val viewModel = InsightsViewModel(
                application = Application(),
                horoscopeCalculator = calculator,
                languageProvider = { Language.ENGLISH },
                todayProvider = { fixedToday },
                scopeOverride = scope
            )

            viewModel.loadInsights(chartA)
            assertTrue("Chart A should have started day 1 calculation", chartAStarted.await(5, TimeUnit.SECONDS))

            // Switch charts mid-load; previous job should be cancelled and Chart B should win
            viewModel.refreshInsights(chartB)
            releaseChartA.countDown()

            val finalState = withTimeout(15_000) {
                viewModel.uiState.first {
                    it is InsightsUiState.Success && it.data.chart.id == chartB.id
                }
            } as InsightsUiState.Success

            assertEquals(chartB.id, finalState.data.chart.id)
            assertNotNull(finalState.data.todayHoroscope)
            assertNotNull(finalState.data.weeklyHoroscope)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun benchmark_coldLoadLegacyVsStaged() = runBlocking {
        val chart = createChart()
        val iterations = 5
        val simulatedEphemerisMs = 4L

        var legacyTotalNs = 0L
        var stagedTotalNs = 0L
        var legacyDashaTotal = 0
        var legacyAshtakavargaTotal = 0
        var legacyTransitTotal = 0
        var stagedDashaTotal = 0
        var stagedAshtakavargaTotal = 0
        var stagedTransitTotal = 0

        for (iter in 0 until iterations) {
            // --- Legacy 4-way overlapping async pattern ---
            val legacyLock = ReentrantReadWriteLock()
            val legacyDashaCalls = AtomicInteger(0)
            val legacyAshtakavargaCalls = AtomicInteger(0)
            val legacyTransitCalls = AtomicInteger(0)
            val legacyCalculator = HoroscopeCalculator(
                transitChartProvider = { birthData ->
                    legacyLock.write {
                        legacyTransitCalls.incrementAndGet()
                        Thread.sleep(simulatedEphemerisMs)
                        createDeterministicTransitChart(birthData)
                    }
                },
                dashaCalculator = { c ->
                    legacyDashaCalls.incrementAndGet()
                    DashaCalculator.calculateDashaTimeline(c)
                },
                ashtakavargaCalculator = { c ->
                    legacyAshtakavargaCalls.incrementAndGet()
                    AshtakavargaCalculator.calculateAshtakavarga(c)
                }
            )
            val legacyNs = measureNanoTime {
                coroutineScope {
                    val d = async(Dispatchers.Default) {
                        legacyDashaCalls.incrementAndGet()
                        DashaCalculator.calculateDashaTimeline(chart)
                    }
                    val t = async(Dispatchers.Default) {
                        legacyCalculator.calculateDailyHoroscope(chart, fixedToday, Language.ENGLISH)
                    }
                    val tm = async(Dispatchers.Default) {
                        legacyCalculator.calculateDailyHoroscope(chart, fixedToday.plusDays(1), Language.ENGLISH)
                    }
                    val w = async(Dispatchers.Default) {
                        legacyCalculator.calculateWeeklyHoroscope(chart, fixedToday, Language.ENGLISH)
                    }
                    d.await()
                    t.await()
                    tm.await()
                    w.await()
                }
            }
            legacyTotalNs += legacyNs
            legacyDashaTotal += legacyDashaCalls.get()
            legacyAshtakavargaTotal += legacyAshtakavargaCalls.get()
            legacyTransitTotal += legacyTransitCalls.get()

            // --- New staged pipeline via InsightsViewModel ---
            val stagedLock = ReentrantReadWriteLock()
            val stagedDashaCalls = AtomicInteger(0)
            val stagedAshtakavargaCalls = AtomicInteger(0)
            val stagedTransitCalls = AtomicInteger(0)
            val stagedCalculator = HoroscopeCalculator(
                transitChartProvider = { birthData ->
                    stagedLock.write {
                        stagedTransitCalls.incrementAndGet()
                        Thread.sleep(simulatedEphemerisMs)
                        createDeterministicTransitChart(birthData)
                    }
                },
                dashaCalculator = { c ->
                    stagedDashaCalls.incrementAndGet()
                    DashaCalculator.calculateDashaTimeline(c)
                },
                ashtakavargaCalculator = { c ->
                    stagedAshtakavargaCalls.incrementAndGet()
                    AshtakavargaCalculator.calculateAshtakavarga(c)
                }
            )
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val viewModel = InsightsViewModel(
                    application = Application(),
                    horoscopeCalculator = stagedCalculator,
                    languageProvider = { Language.ENGLISH },
                    dashaTimelineProvider = { c ->
                        stagedDashaCalls.incrementAndGet()
                        DashaCalculator.calculateDashaTimeline(c)
                    },
                    todayProvider = { fixedToday },
                    scopeOverride = scope
                )
                val stagedNs = measureNanoTime {
                    viewModel.loadInsights(chart)
                    val state = awaitTerminalState(viewModel)
                    assertTrue(state is InsightsUiState.Success)
                }
                stagedTotalNs += stagedNs
                stagedDashaTotal += stagedDashaCalls.get()
                stagedAshtakavargaTotal += stagedAshtakavargaCalls.get()
                stagedTransitTotal += stagedTransitCalls.get()
            } finally {
                scope.cancel()
            }
        }

        val legacyAvgMs = (legacyTotalNs / iterations) / 1_000_000.0
        val stagedAvgMs = (stagedTotalNs / iterations) / 1_000_000.0
        val speedup = legacyAvgMs / stagedAvgMs

        println(
            "Cold-load benchmark ($iterations runs, ${simulatedEphemerisMs}ms simulated ephemeris lock):\n" +
                "  Legacy avg: ${"%.2f".format(legacyAvgMs)} ms " +
                "(avg calls: dasha=${"%.1f".format(legacyDashaTotal.toDouble() / iterations)}, " +
                "ashtakavarga=${"%.1f".format(legacyAshtakavargaTotal.toDouble() / iterations)}, " +
                "transits=${"%.1f".format(legacyTransitTotal.toDouble() / iterations)})\n" +
                "  Staged avg: ${"%.2f".format(stagedAvgMs)} ms " +
                "(avg calls: dasha=${"%.1f".format(stagedDashaTotal.toDouble() / iterations)}, " +
                "ashtakavarga=${"%.1f".format(stagedAshtakavargaTotal.toDouble() / iterations)}, " +
                "transits=${"%.1f".format(stagedTransitTotal.toDouble() / iterations)})\n" +
                "  Speedup: ${"%.2f".format(speedup)}x"
        )

        assertEquals(iterations, stagedDashaTotal)
        assertEquals(iterations, stagedAshtakavargaTotal)
        assertEquals(iterations * 7, stagedTransitTotal)
        assertTrue(
            "Expected staged cold load (${"%.2f".format(stagedAvgMs)} ms) to be faster than legacy (${"%.2f".format(legacyAvgMs)} ms)",
            stagedAvgMs < legacyAvgMs
        )
    }
}
