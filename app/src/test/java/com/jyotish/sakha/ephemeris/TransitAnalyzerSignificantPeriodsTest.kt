package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyTransit
import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.NodeCalculationMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import swisseph.SweConst
import swisseph.SwissEph
import java.io.File
import java.time.LocalDateTime
import java.util.concurrent.atomic.AtomicInteger
import kotlin.system.measureNanoTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TransitAnalyzerSignificantPeriodsTest {

    private class CountingSwissEph : SwissEph() {
        val sweCalcUtCalls = AtomicInteger(0)
        val sweHousesCalls = AtomicInteger(0)

        fun resetCounts() {
            sweCalcUtCalls.set(0)
            sweHousesCalls.set(0)
        }

        override fun swe_calc_ut(
            tjd_ut: Double,
            ipl: Int,
            iflag: Int,
            xx: DoubleArray?,
            serr: StringBuffer?
        ): Int {
            sweCalcUtCalls.incrementAndGet()
            return super.swe_calc_ut(tjd_ut, ipl, iflag, xx, serr)
        }

        override fun swe_houses(
            tjd_ut: Double,
            iflag: Int,
            geolat: Double,
            geolon: Double,
            hsys: Int,
            cusps: DoubleArray?,
            ascmc: DoubleArray?
        ): Int {
            sweHousesCalls.incrementAndGet()
            return super.swe_houses(tjd_ut, iflag, geolat, geolon, hsys, cusps, ascmc)
        }
    }

    private lateinit var astroSettings: AstrologySettingsManager
    private lateinit var localizationManager: LocalizationManager
    private lateinit var countingEph: CountingSwissEph
    private lateinit var engine: SwissEphemerisEngine
    private lateinit var analyzer: TransitAnalyzer

    private lateinit var refCountingEph: CountingSwissEph
    private lateinit var refEngine: SwissEphemerisEngine
    private lateinit var refAnalyzer: TransitAnalyzer

    private fun resolveEpheDir(): File {
        val candidates = listOf(
            File("src/main/assets/ephe"),
            File("app/src/main/assets/ephe")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: File(System.getProperty("java.io.tmpdir"), "ephe_empty").apply { mkdirs() }
    }

    private fun createEngine(counting: CountingSwissEph): SwissEphemerisEngine {
        val context = RuntimeEnvironment.getApplication()
        val epheDir = resolveEpheDir()
        val hasSwissEphe = epheDir.listFiles()?.any { it.name.endsWith(".se1") } == true
        counting.swe_set_ephe_path(epheDir.absolutePath)
        counting.swe_set_sid_mode(SweConst.SE_SIDM_LAHIRI, 0.0, 0.0)
        return SwissEphemerisEngine(
            context = context,
            swissEph = counting,
            ephemerisPath = epheDir.absolutePath,
            ayanamsaType = AyanamsaType.LAHIRI,
            hasHighPrecisionEphemeris = hasSwissEphe,
            hasJplEphemeris = false,
            astroSettings = astroSettings
        )
    }

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        astroSettings = AstrologySettingsManager(context)
        astroSettings.setAyanamsa(Ayanamsa.LAHIRI)
        astroSettings.setNodeMode(NodeCalculationMode.MEAN)
        localizationManager = LocalizationManager(context)

        countingEph = CountingSwissEph()
        engine = createEngine(countingEph)
        analyzer = TransitAnalyzer(localizationManager, engine)

        refCountingEph = CountingSwissEph()
        refEngine = createEngine(refCountingEph)
        refAnalyzer = TransitAnalyzer(localizationManager, refEngine)
    }

    @After
    fun tearDown() {
        engine.close()
        refEngine.close()
    }

    private fun createNatalChart(
        birthDateTime: LocalDateTime = LocalDateTime.of(1992, 6, 15, 10, 30),
        timezone: String = "UTC",
        moonSignOverride: ZodiacSign? = null
    ): VedicChart {
        val birthData = BirthData(
            name = "Test Native",
            dateTime = birthDateTime,
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = timezone,
            location = "Kathmandu"
        )
        val baseChart = refEngine.calculateVedicChart(birthData)
        if (moonSignOverride == null) return baseChart
        val adjustedPositions = baseChart.planetPositions.map { pos ->
            if (pos.planet == Planet.MOON) {
                pos.copy(
                    sign = moonSignOverride,
                    longitude = moonSignOverride.startDegree + 15.0
                )
            } else {
                pos
            }
        }
        return baseChart.copy(planetPositions = adjustedPositions)
    }

    /**
     * Exact reference implementation of the original 31-day full-chart scan for equivalence tests.
     */
    private fun referenceFindSignificantPeriods(
        natalChart: VedicChart,
        startDate: LocalDateTime,
        language: Language = Language.ENGLISH
    ): List<TransitAnalyzer.SignificantPeriod> {
        val periods = mutableListOf<TransitAnalyzer.SignificantPeriod>()
        val horizonDays = 30L
        val significantPlanets = listOf(Planet.SATURN, Planet.JUPITER, Planet.RAHU, Planet.KETU)
        val natalMoon = natalChart.planetPositions.find { it.planet == Planet.MOON } ?: return periods
        val dailySamples = (0L..horizonDays).map { dayOffset ->
            val sampleDate = startDate.plusDays(dayOffset)
            sampleDate to refAnalyzer.getTransitPositionsForDateTime(sampleDate, natalChart.birthData.timezone)
        }

        significantPlanets.forEach { planet ->
            var activeStart: LocalDateTime? = null
            var activeHouse: Int? = null

            fun closeActivePeriod(endDateExclusive: LocalDateTime) {
                val start = activeStart ?: return
                val house = activeHouse ?: return
                periods.add(
                    TransitAnalyzer.SignificantPeriod(
                        startDate = start,
                        endDate = endDateExclusive,
                        description = referenceGeneratePeriodDescription(planet, house, language),
                        planets = listOf(planet),
                        intensity = referenceIntensity(planet, house)
                    )
                )
                activeStart = null
                activeHouse = null
            }

            for ((checkDate, transitPositions) in dailySamples) {
                val transitPos = transitPositions.find { it.planet == planet }
                if (transitPos == null) {
                    closeActivePeriod(checkDate)
                    continue
                }
                val houseFromMoon = VedicAstrologyUtils.getHouseFromSigns(transitPos.sign, natalMoon.sign)
                val isSignificant = when (planet) {
                    Planet.SATURN -> houseFromMoon in listOf(1, 4, 7, 8, 10, 12)
                    Planet.JUPITER -> houseFromMoon in listOf(1, 5, 9)
                    Planet.RAHU, Planet.KETU -> houseFromMoon in listOf(1, 7)
                    else -> false
                }
                if (!isSignificant) {
                    closeActivePeriod(checkDate)
                    continue
                }
                when {
                    activeStart == null -> {
                        activeStart = checkDate
                        activeHouse = houseFromMoon
                    }
                    activeHouse != houseFromMoon -> {
                        closeActivePeriod(checkDate)
                        activeStart = checkDate
                        activeHouse = houseFromMoon
                    }
                }
            }
            closeActivePeriod(startDate.plusDays(horizonDays + 1))
        }

        return periods.sortedWith(
            compareByDescending<TransitAnalyzer.SignificantPeriod> { it.intensity }
                .thenBy { it.startDate }
        )
    }

    private fun referenceIntensity(planet: Planet, houseFromMoon: Int): Int {
        return when {
            planet == Planet.SATURN && houseFromMoon == 8 -> 5
            planet == Planet.SATURN && houseFromMoon in listOf(1, 12) -> 4
            planet == Planet.JUPITER && houseFromMoon in listOf(1, 5, 9) -> 4
            else -> 3
        }
    }

    private fun referenceGeneratePeriodDescription(
        planet: Planet,
        houseFromMoon: Int,
        language: Language
    ): String {
        return when (planet) {
            Planet.SATURN -> when (houseFromMoon) {
                12 -> localizationManager.getString(StringKeyTransit.PERIOD_SADE_SATI_BEGIN)
                1 -> localizationManager.getString(StringKeyTransit.PERIOD_SADE_SATI_PEAK)
                2 -> localizationManager.getString(StringKeyTransit.PERIOD_SADE_SATI_END)
                8 -> localizationManager.getString(StringKeyTransit.PERIOD_ASHTAMA_SHANI)
                4 -> localizationManager.getString(StringKeyTransit.PERIOD_KANTAK_SHANI)
                7 -> localizationManager.getString(StringKeyTransit.PERIOD_SATURN_7)
                10 -> localizationManager.getString(StringKeyTransit.PERIOD_SATURN_10)
                else -> localizationManager.getString(StringKeyTransit.PERIOD_SATURN_GENERIC, houseFromMoon)
            }
            Planet.JUPITER -> when (houseFromMoon) {
                1 -> localizationManager.getString(StringKeyTransit.PERIOD_JUPITER_1)
                5 -> localizationManager.getString(StringKeyTransit.PERIOD_JUPITER_5)
                9 -> localizationManager.getString(StringKeyTransit.PERIOD_JUPITER_9)
                else -> localizationManager.getString(StringKeyTransit.PERIOD_JUPITER_GENERIC, houseFromMoon)
            }
            Planet.RAHU -> localizationManager.getString(StringKeyTransit.PERIOD_RAHU_GENERIC, houseFromMoon)
            Planet.KETU -> localizationManager.getString(StringKeyTransit.PERIOD_KETU_GENERIC, houseFromMoon)
            else -> localizationManager.getString(
                StringKeyTransit.PERIOD_GENERIC,
                planet.getLocalizedName(language),
                houseFromMoon
            )
        }
    }

    @Test
    fun equivalence_normalInteriorDate_zeroExtraCalls() {
        // Dates with no retrograde station in the 30-day window (including 2021-06-20 where all 4 slow planets are in 8..22°)
        val testDates = listOf(
            LocalDateTime.of(2021, 6, 20, 12, 0),
            LocalDateTime.of(2023, 6, 1, 12, 0),
            LocalDateTime.of(2024, 1, 15, 12, 0),
            LocalDateTime.of(2024, 4, 15, 12, 0),
            LocalDateTime.of(2025, 1, 15, 12, 0),
            LocalDateTime.of(2026, 2, 15, 12, 0)
        )

        var sawZeroCallInterior = false
        for (date in testDates) {
            for (moonSign in listOf(ZodiacSign.ARIES, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.CAPRICORN)) {
                val natalChart = createNatalChart(moonSignOverride = moonSign)
                val day0Positions = analyzer.getTransitPositionsForDateTime(date, natalChart.birthData.timezone)

                countingEph.resetCounts()
                val actual = analyzer.findSignificantPeriods(natalChart, date, day0Positions, Language.ENGLISH)
                val calcCalls = countingEph.sweCalcUtCalls.get()
                val houseCalls = countingEph.sweHousesCalls.get()

                val expected = referenceFindSignificantPeriods(natalChart, date, Language.ENGLISH)
                assertEquals("Mismatch on $date with natal Moon $moonSign", expected, actual)
                assertEquals("findSignificantPeriods must never call swe_houses", 0, houseCalls)
                assertTrue("Expected <= 6 swe_calc_ut calls on typical non-station date $date, got $calcCalls", calcCalls <= 6)
                if (calcCalls == 0) {
                    sawZeroCallInterior = true
                }
            }
        }
        assertTrue("Expected at least one interior date with 0 swe_calc_ut calls", sawZeroCallInterior)
    }

    @Test
    fun equivalence_signIngresses_saturnJupiterAndMeanNodes() {
        // Dates right before real Lahiri sign ingresses in 2025:
        // - Saturn enters Pisces around 2025-03-29
        // - Jupiter enters Gemini around 2025-05-14
        // - Mean Rahu/Ketu enter Aquarius/Leo around 2025-05-18
        val ingressDates = listOf(
            LocalDateTime.of(2025, 3, 15, 12, 0),
            LocalDateTime.of(2025, 5, 1, 12, 0),
            LocalDateTime.of(2025, 5, 5, 18, 30)
        )

        for (date in ingressDates) {
            for (moonSign in ZodiacSign.entries) {
                val natalChart = createNatalChart(moonSignOverride = moonSign)
                val day0Positions = analyzer.getTransitPositionsForDateTime(date, natalChart.birthData.timezone)

                countingEph.resetCounts()
                val actual = analyzer.findSignificantPeriods(natalChart, date, day0Positions, Language.ENGLISH)
                val houseCalls = countingEph.sweHousesCalls.get()

                val expected = referenceFindSignificantPeriods(natalChart, date, Language.ENGLISH)
                assertEquals("Ingress mismatch on $date with Moon $moonSign", expected, actual)
                assertEquals("findSignificantPeriods must never call swe_houses", 0, houseCalls)
            }
        }
    }

    @Test
    fun equivalence_retrogradeStationsNearSignBoundary() {
        // Test across Saturn & Jupiter retrograde/direct stations near sign boundaries:
        // - Saturn stations direct in late Pisces / early Aquarius-Pisces windows and retrograde stations
        // - Jupiter retrograde/direct stations in 2025-2026 (e.g. Nov 2025 retrograde in Cancer -> Gemini)
        val stationDates = listOf(
            LocalDateTime.of(2025, 7, 1, 12, 0),   // Saturn retrograde station in Pisces (~7° Pisces -> moves back toward 0°)
            LocalDateTime.of(2025, 11, 1, 12, 0),  // Jupiter stations retrograde in early Cancer (enters Gemini again!)
            LocalDateTime.of(2025, 11, 15, 12, 0), // Saturn direct station in Pisces + Jupiter retrograde crossing Cancer->Gemini
            LocalDateTime.of(2026, 3, 1, 12, 0)    // Jupiter direct station in Gemini
        )

        for (date in stationDates) {
            for (moonSign in listOf(ZodiacSign.ARIES, ZodiacSign.GEMINI, ZodiacSign.CANCER, ZodiacSign.PISCES, ZodiacSign.LEO)) {
                val natalChart = createNatalChart(moonSignOverride = moonSign)
                val day0Positions = analyzer.getTransitPositionsForDateTime(date, natalChart.birthData.timezone)

                countingEph.resetCounts()
                val actual = analyzer.findSignificantPeriods(natalChart, date, day0Positions, Language.ENGLISH)
                val houseCalls = countingEph.sweHousesCalls.get()

                val expected = referenceFindSignificantPeriods(natalChart, date, Language.ENGLISH)
                assertEquals("Station mismatch on $date with Moon $moonSign", expected, actual)
                assertEquals("findSignificantPeriods must never call swe_houses", 0, houseCalls)
            }
        }
    }

    @Test
    fun equivalence_trueNodeOscillations() {
        astroSettings.setNodeMode(NodeCalculationMode.TRUE)

        // True Rahu/Ketu oscillate across 0° Pisces / 30° Aquarius in May-June 2025
        val trueNodeDates = listOf(
            LocalDateTime.of(2025, 5, 10, 12, 0),
            LocalDateTime.of(2025, 5, 20, 12, 0),
            LocalDateTime.of(2025, 5, 28, 12, 0),
            LocalDateTime.of(2025, 6, 5, 12, 0)
        )

        for (date in trueNodeDates) {
            for (moonSign in listOf(ZodiacSign.AQUARIUS, ZodiacSign.PISCES, ZodiacSign.LEO, ZodiacSign.VIRGO)) {
                val natalChart = createNatalChart(moonSignOverride = moonSign)
                val day0Positions = analyzer.getTransitPositionsForDateTime(date, natalChart.birthData.timezone)

                countingEph.resetCounts()
                val actual = analyzer.findSignificantPeriods(natalChart, date, day0Positions, Language.ENGLISH)
                val houseCalls = countingEph.sweHousesCalls.get()

                val expected = referenceFindSignificantPeriods(natalChart, date, Language.ENGLISH)
                assertEquals("True Node mismatch on $date with Moon $moonSign", expected, actual)
                assertEquals("findSignificantPeriods must never call swe_houses", 0, houseCalls)
            }
        }
    }

    @Test
    fun equivalence_dstTransitionsAndMultipleTimezonesAndAyanamsas() {
        // Spring-forward (2025-03-09 in America/New_York, 2025-03-30 in Europe/London)
        // and Fall-back overlap (2025-11-02 01:30 in America/New_York, 2025-10-26 01:30 in Europe/London)
        val cases = listOf(
            Triple(LocalDateTime.of(2025, 3, 5, 12, 0), "America/New_York", Ayanamsa.LAHIRI),
            Triple(LocalDateTime.of(2025, 10, 25, 1, 30), "America/New_York", Ayanamsa.LAHIRI),
            Triple(LocalDateTime.of(2025, 3, 20, 12, 0), "Europe/London", Ayanamsa.RAMAN),
            Triple(LocalDateTime.of(2025, 10, 20, 1, 30), "Europe/London", Ayanamsa.RAMAN),
            Triple(LocalDateTime.of(2025, 5, 5, 23, 45), "Asia/Kathmandu", Ayanamsa.SAYANA)
        )

        for ((date, tz, ayanamsa) in cases) {
            astroSettings.setAyanamsa(ayanamsa)
            val natalChart = createNatalChart(timezone = tz, moonSignOverride = ZodiacSign.PISCES)
            val actual = analyzer.analyzeTransits(natalChart, date, Language.ENGLISH).significantPeriods
            val expected = referenceFindSignificantPeriods(natalChart, date, Language.ENGLISH)
            assertEquals("DST/Timezone/Ayanamsa mismatch for $date $tz $ayanamsa", expected, actual)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun dstGap_calculatePlanetSigns_preservesConvertToUtcException() {
        // 2025-03-30T01:30 does not exist in Europe/London (clocks spring forward 01:00 -> 02:00)
        engine.calculatePlanetSigns(
            dateTime = LocalDateTime.of(2025, 3, 30, 1, 30),
            timezone = "Europe/London",
            planets = listOf(Planet.SATURN, Planet.JUPITER)
        )
    }

    @Test
    fun cacheIsolation_findSignificantPeriodsAddsZeroEntriesAndNeverEvictsNatalCharts() {
        // Pre-populate 40 natal charts into the 48-entry calculationCache
        val natalCharts = (0 until 40).map { idx ->
            val bd = BirthData(
                name = "Native $idx",
                dateTime = LocalDateTime.of(1990, 1, 1, 6, 0).plusDays(idx.toLong()),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "UTC",
                location = "Kathmandu"
            )
            engine.calculateVedicChart(bd)
        }
        val keysBefore = engine.cacheSnapshotKeys().toSet()
        assertEquals(40, keysBefore.size)

        // Compute Day 0 positions using refEngine so engine's cache stays strictly at the 40 natal charts
        val testDates = listOf(
            LocalDateTime.of(2025, 1, 15, 12, 0),  // interior
            LocalDateTime.of(2025, 3, 15, 12, 0),  // Saturn ingress (binary search)
            LocalDateTime.of(2025, 11, 15, 12, 0)  // retrograde station (batched fallback)
        )
        for (date in testDates) {
            val day0Positions = refAnalyzer.getTransitPositionsForDateTime(date, "UTC")
            analyzer.findSignificantPeriods(natalCharts.first(), date, day0Positions, Language.ENGLISH)
        }

        // True Node mode batched fallback must also add zero cache entries
        astroSettings.setNodeMode(NodeCalculationMode.TRUE)
        val trueNodeDate = LocalDateTime.of(2025, 5, 20, 12, 0)
        val trueNodeDay0 = refAnalyzer.getTransitPositionsForDateTime(trueNodeDate, "UTC")
        analyzer.findSignificantPeriods(natalCharts.first(), trueNodeDate, trueNodeDay0, Language.ENGLISH)

        val keysAfter = engine.cacheSnapshotKeys().toSet()
        assertEquals(
            "findSignificantPeriods must add zero entries to calculationCache and evict zero natal charts",
            keysBefore,
            keysAfter
        )

        // Also verify full analyzeTransits adds at most 1 entry (Day 0 transit) and evicts zero of the 40 natal charts
        astroSettings.setNodeMode(NodeCalculationMode.MEAN)
        analyzer.analyzeTransits(natalCharts.first(), LocalDateTime.of(2025, 3, 15, 12, 0), Language.ENGLISH)
        val keysAfterAnalyze = engine.cacheSnapshotKeys().toSet()
        assertEquals(41, keysAfterAnalyze.size)
        assertTrue(
            "analyzeTransits must not evict any of the 40 cached natal charts",
            keysAfterAnalyze.containsAll(keysBefore)
        )
    }

    @Test
    fun benchmark_analyzeTransits_beforeVsAfter() {
        val natalChart = createNatalChart(moonSignOverride = ZodiacSign.PISCES)
        val dataset = listOf(
            LocalDateTime.of(2024, 1, 15, 12, 0),
            LocalDateTime.of(2024, 4, 15, 12, 0),
            LocalDateTime.of(2025, 1, 15, 12, 0),
            LocalDateTime.of(2025, 3, 15, 12, 0),
            LocalDateTime.of(2025, 5, 1, 12, 0)
        )

        // Warmup
        for (date in dataset) {
            analyzer.analyzeTransits(natalChart, date, Language.ENGLISH)
            referenceFindSignificantPeriods(natalChart, date, Language.ENGLISH)
        }

        // Measure "before" (31-day full-chart scan with fresh uncached timestamps, as happens on every 60s refresh)
        refCountingEph.resetCounts()
        val beforeIterations = 5
        val beforeNanos = measureNanoTime {
            for (iter in 0 until beforeIterations) {
                for (date in dataset) {
                    // Offset by seconds so each refresh is a realistic cache miss like LocalDateTime.now()
                    val dt = date.plusSeconds((iter * 60 + 1).toLong())
                    refAnalyzer.getTransitPositionsForDateTime(dt, natalChart.birthData.timezone)
                    referenceFindSignificantPeriods(natalChart, dt, Language.ENGLISH)
                }
            }
        }
        val beforeCalcCalls = refCountingEph.sweCalcUtCalls.get()
        val beforeHouseCalls = refCountingEph.sweHousesCalls.get()

        // Measure "after" (optimized TransitAnalyzer.analyzeTransits)
        countingEph.resetCounts()
        val afterNanos = measureNanoTime {
            for (iter in 0 until beforeIterations) {
                for (date in dataset) {
                    val dt = date.plusSeconds((iter * 60 + 1).toLong())
                    analyzer.analyzeTransits(natalChart, dt, Language.ENGLISH)
                }
            }
        }
        val afterCalcCalls = countingEph.sweCalcUtCalls.get()
        val afterHouseCalls = countingEph.sweHousesCalls.get()

        val totalCalls = beforeIterations * dataset.size
        val beforeAvgMs = (beforeNanos / totalCalls.toDouble()) / 1_000_000.0
        val afterAvgMs = (afterNanos / totalCalls.toDouble()) / 1_000_000.0
        val speedup = beforeAvgMs / afterAvgMs

        println(
            "TransitAnalyzer benchmark ($totalCalls calls): " +
                "before=${"%.3f".format(beforeAvgMs)} ms/call (swe_calc_ut=${beforeCalcCalls / totalCalls}/call, swe_houses=${beforeHouseCalls / totalCalls}/call) | " +
                "after=${"%.3f".format(afterAvgMs)} ms/call (swe_calc_ut=${"%.2f".format(afterCalcCalls.toDouble() / totalCalls)}/call, swe_houses=${afterHouseCalls / totalCalls}/call) | " +
                "speedup=${"%.2f".format(speedup)}x"
        )

        assertTrue("Expected drastic reduction in swe_calc_ut calls ($afterCalcCalls vs $beforeCalcCalls)", afterCalcCalls < beforeCalcCalls / 5)
        assertTrue("Expected drastic reduction in swe_houses calls ($afterHouseCalls vs $beforeHouseCalls)", afterHouseCalls < beforeHouseCalls / 10)
        assertTrue("Expected measurable drop in average runtime ($afterAvgMs ms vs $beforeAvgMs ms)", afterAvgMs < beforeAvgMs)
    }
}
