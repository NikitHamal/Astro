package com.jyotish.sakha.ephemeris

import android.content.Context
import android.content.ContextWrapper
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import swisseph.DblObj
import swisseph.SweConst
import swisseph.SweDate
import swisseph.SwissEph
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.system.measureNanoTime

class ShadbalaCalculatorTest {

    private class TestAssetsContext : ContextWrapper(null) {
        private val assetsDir: File = resolveAssetsDir()

        override fun getFilesDir(): File = assetsDir

        companion object {
            fun create(): Context {
                val unsafeField = sun.misc.Unsafe::class.java.getDeclaredField("theUnsafe")
                unsafeField.isAccessible = true
                val unsafe = unsafeField.get(null) as sun.misc.Unsafe
                val instance = unsafe.allocateInstance(TestAssetsContext::class.java) as TestAssetsContext
                val dirField = TestAssetsContext::class.java.getDeclaredField("assetsDir")
                dirField.isAccessible = true
                dirField.set(instance, resolveAssetsDir())
                return instance
            }

            private fun resolveAssetsDir(): File {
                val candidates = listOf(
                    File("src/main/assets"),
                    File("app/src/main/assets")
                )
                return candidates.firstOrNull { File(it, "ephe/sepl_18.se1").exists() }
                    ?: error("Could not locate app/src/main/assets/ephe from ${File(".").absolutePath}")
            }
        }
    }

    private class CountingSwissEph : SwissEph() {
        var riseTransCalls: Int = 0
        var lunarRiseTransCalls: Int = 0
        var calcUtCalls: Int = 0
        var ayanamsaCalls: Int = 0
        var closeCalls: Int = 0

        override fun swe_rise_trans(
            tjdUt: Double,
            ipl: Int,
            starname: StringBuffer?,
            epheflag: Int,
            rsmi: Int,
            geopos: DoubleArray?,
            atpress: Double,
            attemp: Double,
            tret: DblObj?,
            serr: StringBuffer?
        ): Int {
            riseTransCalls++
            if (ipl == SweConst.SE_MOON) {
                lunarRiseTransCalls++
            }
            return super.swe_rise_trans(tjdUt, ipl, starname, epheflag, rsmi, geopos, atpress, attemp, tret, serr)
        }

        override fun swe_calc_ut(
            tjdUt: Double,
            ipl: Int,
            iflag: Int,
            xx: DoubleArray?,
            serr: StringBuffer?
        ): Int {
            calcUtCalls++
            return super.swe_calc_ut(tjdUt, ipl, iflag, xx, serr)
        }

        override fun swe_get_ayanamsa_ut(tjdUt: Double): Double {
            ayanamsaCalls++
            return super.swe_get_ayanamsa_ut(tjdUt)
        }

        override fun swe_close() {
            closeCalls++
            super.swe_close()
        }
    }

    private data class ExpectedPlanetMetrics(
        val sthanaTotal: Double,
        val saptavargajaBala: Double,
        val kalaTotal: Double,
        val tribhagaBala: Double,
        val totalVirupas: Double,
        val totalRupas: Double,
        val rating: StrengthRating
    )

    private fun buildChart(
        name: String,
        dateTime: LocalDateTime,
        latitude: Double = 27.7172,
        longitude: Double = 0.0,
        timezone: String = "UTC"
    ): VedicChart {
        val zoneId = ZoneId.of(timezone)
        val utc = ZonedDateTime.of(dateTime, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime()
        val jd = SweDate(
            utc.year,
            utc.monthValue,
            utc.dayOfMonth,
            utc.hour + utc.minute / 60.0 + utc.second / 3600.0,
            SweDate.SE_GREG_CAL
        ).julDay

        val ascendant = 42.5
        val ascSignNum = ZodiacSign.fromLongitude(ascendant).number

        fun pos(
            planet: Planet,
            lon: Double,
            lat: Double,
            speed: Double,
            retro: Boolean = false
        ): PlanetPosition {
            val sign = ZodiacSign.fromLongitude(lon)
            val degInSign = lon % 30.0
            val deg = degInSign.toInt().toDouble()
            val min = ((degInSign - deg) * 60.0).toInt().toDouble()
            val sec = ((((degInSign - deg) * 60.0) - min) * 60.0).toInt().toDouble()
            val nakIdx = ((lon / (360.0 / 27.0)).toInt()).coerceIn(0, Nakshatra.entries.size - 1)
            val pada = (((lon % (360.0 / 27.0)) / (360.0 / 108.0)).toInt() % 4) + 1
            val house = ((sign.number - ascSignNum + 12) % 12) + 1
            return PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = lat,
                distance = 1.0,
                speed = speed,
                sign = sign,
                degree = deg,
                minutes = min,
                seconds = sec,
                isRetrograde = retro,
                nakshatra = Nakshatra.entries[nakIdx],
                nakshatraPada = pada,
                house = house
            )
        }

        val positions = listOf(
            pos(Planet.SUN, 128.4, 0.0, 0.985),
            pos(Planet.MOON, 45.2, 3.1, 13.2),
            pos(Planet.MARS, 12.7, 0.8, 0.62),
            pos(Planet.MERCURY, 167.3, 1.4, 1.35),
            pos(Planet.JUPITER, 245.8, -0.5, -0.08, retro = true),
            pos(Planet.VENUS, 192.6, 2.2, 1.12),
            pos(Planet.SATURN, 310.9, -1.1, 0.04)
        )

        return VedicChart(
            id = 1L,
            birthData = BirthData(
                name = name,
                dateTime = dateTime,
                latitude = latitude,
                longitude = longitude,
                timezone = timezone,
                location = "Test Location"
            ),
            julianDay = jd,
            ayanamsa = 24.18,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = 312.5,
            planetPositions = positions,
            houseCusps = List(12) { (ascendant + it * 30.0) % 360.0 },
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    private fun assertMatchesExpected(
        actual: ShadbalaAnalysis,
        expectedStrongest: Planet,
        expectedWeakest: Planet,
        expectedOverall: Double,
        expectedPlanets: Map<Planet, ExpectedPlanetMetrics>
    ) {
        val eps = 1e-12
        assertEquals(expectedStrongest, actual.strongestPlanet)
        assertEquals(expectedWeakest, actual.weakestPlanet)
        assertEquals(expectedOverall, actual.overallStrengthScore, eps)

        for ((planet, expected) in expectedPlanets) {
            val p = actual.planetaryStrengths.getValue(planet)
            assertEquals("$planet sthanaBala.total", expected.sthanaTotal, p.sthanaBala.total, eps)
            assertEquals("$planet saptavargajaBala", expected.saptavargajaBala, p.sthanaBala.saptavargajaBala, eps)
            assertEquals("$planet kalaBala.total", expected.kalaTotal, p.kalaBala.total, eps)
            assertEquals("$planet tribhagaBala", expected.tribhagaBala, p.kalaBala.tribhagaBala, eps)
            assertEquals("$planet totalVirupas", expected.totalVirupas, p.totalVirupas, eps)
            assertEquals("$planet totalRupas", expected.totalRupas, p.totalRupas, eps)
            assertEquals("$planet strengthRating", expected.rating, p.strengthRating)
        }
    }

    @Test
    fun exactEquivalence_daytimePreSunriseAndPostSunsetCharts() {
        val context = TestAssetsContext.create()

        // Recorded pre-optimization baseline outputs for the exact same three charts.
        val dayChart = buildChart("DayBirth", LocalDateTime.of(2024, 5, 15, 11, 30, 0))
        val dayResult = ShadbalaCalculator.calculateShadbala(context, dayChart)
        assertMatchesExpected(
            actual = dayResult,
            expectedStrongest = Planet.MOON,
            expectedWeakest = Planet.VENUS,
            expectedOverall = 123.77501638598959,
            expectedPlanets = mapOf(
                Planet.SUN to ExpectedPlanetMetrics(298.0333333333333, 187.5, 151.24275135254825, 60.0, 501.77608468588153, 8.362934744764692, StrengthRating.STRONG),
                Planet.MOON to ExpectedPlanetMetrics(325.93333333333334, 195.0, 94.29162361326497, 0.0, 524.1549569465983, 8.735915949109971, StrengthRating.VERY_STRONG),
                Planet.MARS to ExpectedPlanetMetrics(190.725, 125.625, 135.41023116522072, 0.0, 421.2752311652207, 7.021253852753678, StrengthRating.VERY_STRONG),
                Planet.MERCURY to ExpectedPlanetMetrics(250.48333333333332, 146.25, 137.26666666666668, 0.0, 448.46, 7.474333333333333, StrengthRating.ABOVE_AVERAGE),
                Planet.JUPITER to ExpectedPlanetMetrics(195.35833333333332, 125.625, 62.26666860365937, 30.0, 356.9150019369927, 5.948583365616545, StrengthRating.AVERAGE),
                Planet.VENUS to ExpectedPlanetMetrics(136.45, 116.25, 89.90160365922276, 0.0, 329.21160365922276, 5.486860060987046, StrengthRating.AVERAGE),
                Planet.SATURN to ExpectedPlanetMetrics(242.40833333333333, 129.375, 130.08252957479993, 0.0, 461.06086290813323, 7.684347715135554, StrengthRating.EXTREMELY_STRONG)
            )
        )

        val preSunriseChart = buildChart("PreSunriseNight", LocalDateTime.of(2024, 5, 15, 3, 15, 0))
        val preSunriseResult = ShadbalaCalculator.calculateShadbala(context, preSunriseChart)
        assertMatchesExpected(
            actual = preSunriseResult,
            expectedStrongest = Planet.MOON,
            expectedWeakest = Planet.VENUS,
            expectedOverall = 124.39511057751236,
            expectedPlanets = mapOf(
                Planet.SUN to ExpectedPlanetMetrics(298.0333333333333, 187.5, 76.24275135254825, 0.0, 426.77608468588153, 7.112934744764692, StrengthRating.ABOVE_AVERAGE),
                Planet.MOON to ExpectedPlanetMetrics(325.93333333333334, 195.0, 94.29162361326497, 0.0, 524.1549569465983, 8.735915949109971, StrengthRating.VERY_STRONG),
                Planet.MARS to ExpectedPlanetMetrics(190.725, 125.625, 195.41023116522072, 60.0, 481.2752311652207, 8.021253852753679, StrengthRating.EXTREMELY_STRONG),
                Planet.MERCURY to ExpectedPlanetMetrics(250.48333333333332, 146.25, 152.26666666666668, 0.0, 463.46, 7.724333333333333, StrengthRating.ABOVE_AVERAGE),
                Planet.JUPITER to ExpectedPlanetMetrics(195.35833333333332, 125.625, 62.26666860365937, 30.0, 356.9150019369927, 5.948583365616545, StrengthRating.AVERAGE),
                Planet.VENUS to ExpectedPlanetMetrics(136.45, 116.25, 89.90160365922276, 0.0, 329.21160365922276, 5.486860060987046, StrengthRating.AVERAGE),
                Planet.SATURN to ExpectedPlanetMetrics(242.40833333333333, 129.375, 130.08252957479993, 0.0, 461.06086290813323, 7.684347715135554, StrengthRating.EXTREMELY_STRONG)
            )
        )

        val postSunsetChart = buildChart("PostSunsetNight", LocalDateTime.of(2024, 5, 15, 22, 30, 0))
        val postSunsetResult = ShadbalaCalculator.calculateShadbala(context, postSunsetChart)
        assertMatchesExpected(
            actual = postSunsetResult,
            expectedStrongest = Planet.MOON,
            expectedWeakest = Planet.JUPITER,
            expectedOverall = 124.33945195042516,
            expectedPlanets = mapOf(
                Planet.SUN to ExpectedPlanetMetrics(298.0333333333333, 187.5, 76.24275135254825, 0.0, 426.77608468588153, 7.112934744764692, StrengthRating.ABOVE_AVERAGE),
                Planet.MOON to ExpectedPlanetMetrics(325.93333333333334, 195.0, 94.29162361326497, 0.0, 524.1549569465983, 8.735915949109971, StrengthRating.VERY_STRONG),
                Planet.MARS to ExpectedPlanetMetrics(190.725, 125.625, 135.41023116522072, 0.0, 421.2752311652207, 7.021253852753678, StrengthRating.VERY_STRONG),
                Planet.MERCURY to ExpectedPlanetMetrics(250.48333333333332, 146.25, 137.26666666666668, 0.0, 448.46, 7.474333333333333, StrengthRating.ABOVE_AVERAGE),
                Planet.JUPITER to ExpectedPlanetMetrics(195.35833333333332, 125.625, 62.26666860365937, 30.0, 356.9150019369927, 5.948583365616545, StrengthRating.AVERAGE),
                Planet.VENUS to ExpectedPlanetMetrics(136.45, 116.25, 149.90160365922276, 60.0, 389.21160365922276, 6.486860060987046, StrengthRating.STRONG),
                Planet.SATURN to ExpectedPlanetMetrics(242.40833333333333, 129.375, 145.08252957479993, 0.0, 476.06086290813323, 7.934347715135554, StrengthRating.EXTREMELY_STRONG)
            )
        )
    }

    @Test
    fun panchangaCalculateSunriseSunsetJD_matchesFullPanchangaWithoutExtraEphemerisCalls() {
        val context = TestAssetsContext.create()
        val dt = LocalDateTime.of(2024, 5, 15, 11, 30, 0)
        val lat = 27.7172
        val lon = 0.0
        val tz = "UTC"

        val fullData = PanchangaCalculator(context).use { it.calculatePanchanga(dt, lat, lon, tz) }

        val spyEph = CountingSwissEph()
        val calculator = PanchangaCalculator(context, spyEph)
        spyEph.closeCalls = 0
        val (srJd, ssJd) = calculator.use {
            it.calculateSunriseSunsetJD(dt, lat, lon, tz)
        }

        assertEquals(fullData.sunriseJD, srJd, 0.0)
        assertEquals(fullData.sunsetJD, ssJd, 0.0)
        assertEquals(2, spyEph.riseTransCalls)
        assertEquals(0, spyEph.lunarRiseTransCalls)
        assertEquals(0, spyEph.calcUtCalls)
        assertEquals(0, spyEph.ayanamsaCalls)
        assertEquals(1, spyEph.closeCalls)
    }

    @Test
    fun regression_requestsOnlySixSaptavargaChartsAndSinglePanchangaSession() {
        val context = TestAssetsContext.create()
        val expectedVargas = setOf(
            DivisionalChartType.D2_HORA,
            DivisionalChartType.D3_DREKKANA,
            DivisionalChartType.D9_NAVAMSA,
            DivisionalChartType.D12_DWADASAMSA,
            DivisionalChartType.D30_TRIMSAMSA,
            DivisionalChartType.D60_SHASHTIAMSA
        )

        val cases = listOf(
            Triple("DayBirth", LocalDateTime.of(2024, 5, 15, 11, 30, 0), 2),
            Triple("PreSunriseNight", LocalDateTime.of(2024, 5, 15, 3, 15, 0), 4),
            Triple("PostSunsetNight", LocalDateTime.of(2024, 5, 15, 22, 30, 0), 4)
        )

        val origDivisionalProvider = ShadbalaCalculator.divisionalChartProvider
        val origPanchangaFactory = ShadbalaCalculator.panchangaCalculatorFactory

        try {
            for ((label, dateTime, expectedRiseTransCalls) in cases) {
                val requestedCharts = mutableListOf<DivisionalChartType>()
                val openedEphemerides = mutableListOf<CountingSwissEph>()

                ShadbalaCalculator.divisionalChartProvider = { chart, type ->
                    requestedCharts.add(type)
                    DivisionalChartCalculator.calculateDivisionalChart(chart, type)
                }
                ShadbalaCalculator.panchangaCalculatorFactory = { ctx ->
                    val spy = CountingSwissEph()
                    val calculator = PanchangaCalculator(ctx, spy)
                    spy.closeCalls = 0
                    openedEphemerides.add(spy)
                    calculator
                }

                val chart = buildChart(label, dateTime)
                ShadbalaCalculator.calculateShadbala(context, chart)

                assertEquals("$label should request exactly 6 Saptavarga charts", 6, requestedCharts.size)
                assertEquals("$label should request only Saptavarga chart types", expectedVargas, requestedCharts.toSet())
                assertEquals("$label should open exactly 1 PanchangaCalculator", 1, openedEphemerides.size)

                val spy = openedEphemerides.single()
                assertEquals("$label swe_rise_trans call count", expectedRiseTransCalls, spy.riseTransCalls)
                assertEquals("$label should make 0 lunar rise/set calls", 0, spy.lunarRiseTransCalls)
                assertEquals("$label should make 0 swe_calc_ut calls", 0, spy.calcUtCalls)
                assertEquals("$label should make 0 swe_get_ayanamsa_ut calls", 0, spy.ayanamsaCalls)
                assertEquals("$label should close SwissEph exactly once", 1, spy.closeCalls)
            }
        } finally {
            ShadbalaCalculator.divisionalChartProvider = origDivisionalProvider
            ShadbalaCalculator.panchangaCalculatorFactory = origPanchangaFactory
        }
    }

    @Test
    fun regression_panchangaCalculatorClosedOnException() {
        val context = TestAssetsContext.create()
        val openedEphemerides = mutableListOf<CountingSwissEph>()
        val origPanchangaFactory = ShadbalaCalculator.panchangaCalculatorFactory

        try {
            ShadbalaCalculator.panchangaCalculatorFactory = { ctx ->
                val spy = CountingSwissEph()
                val calculator = PanchangaCalculator(ctx, spy)
                spy.closeCalls = 0
                openedEphemerides.add(spy)
                calculator
            }

            val invalidChart = buildChart("DayBirth", LocalDateTime.of(2024, 5, 15, 11, 30, 0)).let { chart ->
                chart.copy(birthData = chart.birthData.copy(timezone = "Invalid/Timezone_XYZ"))
            }

            try {
                ShadbalaCalculator.calculateShadbala(context, invalidChart)
                fail("Expected IllegalArgumentException for invalid timezone")
            } catch (_: IllegalArgumentException) {
                // Expected
            }

            assertEquals(1, openedEphemerides.size)
            assertEquals("SwissEph must be closed even when an exception occurs", 1, openedEphemerides.single().closeCalls)
        } finally {
            ShadbalaCalculator.panchangaCalculatorFactory = origPanchangaFactory
        }
    }

    @Test
    fun benchmark_optimizedFasterThanBaselineForDayAndNightCharts() {
        val context = TestAssetsContext.create()
        val dayChart = buildChart("BenchDay", LocalDateTime.of(2024, 5, 15, 11, 30, 0))
        val nightChart = buildChart("BenchNight", LocalDateTime.of(2024, 5, 15, 22, 30, 0))

        // Faithful reproduction of the previous per-run overhead:
        // 23 divisional charts (uncached) + 1 full calculatePanchanga (day) or 7 full calculatePanchanga (night).
        fun runLegacyOverhead(chart: VedicChart, isNight: Boolean) {
            DivisionalChartCalculator.calculateAllDivisionalCharts(chart)
            PanchangaCalculator(context).use {
                it.calculatePanchanga(
                    chart.birthData.dateTime,
                    chart.birthData.latitude,
                    chart.birthData.longitude,
                    chart.birthData.timezone
                )
            }
            if (isNight) {
                repeat(6) {
                    PanchangaCalculator(context).use {
                        it.calculatePanchanga(
                            chart.birthData.dateTime.plusDays(1),
                            chart.birthData.latitude,
                            chart.birthData.longitude,
                            chart.birthData.timezone
                        )
                    }
                }
            }
        }

        // Warmup
        repeat(3) {
            runLegacyOverhead(dayChart, isNight = false)
            ShadbalaCalculator.calculateShadbala(context, dayChart)
            runLegacyOverhead(nightChart, isNight = true)
            ShadbalaCalculator.calculateShadbala(context, nightChart)
        }

        val iterations = 15
        val legacyDayTimes = LongArray(iterations) {
            measureNanoTime { runLegacyOverhead(dayChart, isNight = false) }
        }.sorted()
        val optimizedDayTimes = LongArray(iterations) {
            measureNanoTime { ShadbalaCalculator.calculateShadbala(context, dayChart) }
        }.sorted()

        val legacyNightTimes = LongArray(iterations) {
            measureNanoTime { runLegacyOverhead(nightChart, isNight = true) }
        }.sorted()
        val optimizedNightTimes = LongArray(iterations) {
            measureNanoTime { ShadbalaCalculator.calculateShadbala(context, nightChart) }
        }.sorted()

        val legacyDayMedianMs = legacyDayTimes[iterations / 2] / 1_000_000.0
        val optimizedDayMedianMs = optimizedDayTimes[iterations / 2] / 1_000_000.0
        val legacyNightMedianMs = legacyNightTimes[iterations / 2] / 1_000_000.0
        val optimizedNightMedianMs = optimizedNightTimes[iterations / 2] / 1_000_000.0

        println("BENCHMARK|day_legacy_median_ms=$legacyDayMedianMs|day_optimized_median_ms=$optimizedDayMedianMs|speedup=${"%.2f".format(legacyDayMedianMs / optimizedDayMedianMs)}x")
        println("BENCHMARK|night_legacy_median_ms=$legacyNightMedianMs|night_optimized_median_ms=$optimizedNightMedianMs|speedup=${"%.2f".format(legacyNightMedianMs / optimizedNightMedianMs)}x")

        assertTrue(
            "Optimized day chart ($optimizedDayMedianMs ms) should be faster than legacy ($legacyDayMedianMs ms)",
            optimizedDayMedianMs < legacyDayMedianMs
        )
        assertTrue(
            "Optimized night chart ($optimizedNightMedianMs ms) should be faster than legacy ($legacyNightMedianMs ms)",
            optimizedNightMedianMs < legacyNightMedianMs
        )
    }
}
