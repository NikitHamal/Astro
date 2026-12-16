package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

class DivisionalChartCalculatorTest {

    @Before
    fun setUp() {
        DivisionalChartCalculator.clearCache()
    }

    private fun buildChart(
        julianDay: Double = 2451545.0,
        ayanamsa: Double = 23.85,
        ascendant: Double = 15.0,
        houseSystem: HouseSystem = HouseSystem.WHOLE_SIGN,
        calculationTime: Long = 1000L
    ): VedicChart {
        val planets = listOf(
            Planet.SUN to 45.0,
            Planet.MOON to 120.0,
            Planet.MARS to 200.0,
            Planet.MERCURY to 60.0,
            Planet.JUPITER to 95.0,
            Planet.VENUS to 310.0,
            Planet.SATURN to 280.0
        ).mapIndexed { index, (planet, lon) ->
            val sign = ZodiacSign.fromLongitude(lon)
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = 1.0,
                sign = sign,
                degree = lon % 30.0,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.entries.first(),
                nakshatraPada = 1,
                house = (index % 12) + 1
            )
        }
        return VedicChart(
            id = 1L,
            birthData = BirthData(
                name = "Cache Test",
                dateTime = LocalDateTime.of(2000, 1, 1, 12, 0),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "UTC",
                location = "Kathmandu"
            ),
            julianDay = julianDay,
            ayanamsa = ayanamsa,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = planets,
            houseCusps = (0 until 12).map { (ascendant + it * 30.0) % 360.0 },
            houseSystem = houseSystem,
            calculationTime = calculationTime
        )
    }

    @Test
    fun cacheKey_ignoresCalculationTime() {
        val chart1 = buildChart(calculationTime = 1_000L)
        val chart2 = buildChart(calculationTime = 9_999_999L)

        val d9First = DivisionalChartCalculator.calculateDivisionalChart(chart1, DivisionalChartType.D9_NAVAMSA)
        val d9Second = DivisionalChartCalculator.calculateDivisionalChart(chart2, DivisionalChartType.D9_NAVAMSA)

        assertSame(d9First, d9Second)
        assertEquals(1, DivisionalChartCalculator.cacheSize())
    }

    @Test
    fun cacheKey_differentiatesChartParameters() {
        val base = buildChart()
        val diffJd = buildChart(julianDay = 2451546.0)
        val diffAyanamsa = buildChart(ayanamsa = 24.0)
        val diffAsc = buildChart(ascendant = 45.0)
        val diffHouse = buildChart(houseSystem = HouseSystem.PLACIDUS)

        val rBase = DivisionalChartCalculator.calculateDivisionalChart(base, DivisionalChartType.D9_NAVAMSA)
        val rJd = DivisionalChartCalculator.calculateDivisionalChart(diffJd, DivisionalChartType.D9_NAVAMSA)
        val rAy = DivisionalChartCalculator.calculateDivisionalChart(diffAyanamsa, DivisionalChartType.D9_NAVAMSA)
        val rAsc = DivisionalChartCalculator.calculateDivisionalChart(diffAsc, DivisionalChartType.D9_NAVAMSA)
        val rHouse = DivisionalChartCalculator.calculateDivisionalChart(diffHouse, DivisionalChartType.D9_NAVAMSA)

        assertNotSame(rBase, rJd)
        assertNotSame(rBase, rAy)
        assertNotSame(rBase, rAsc)
        assertNotSame(rBase, rHouse)
        assertEquals(5, DivisionalChartCalculator.cacheSize())
    }

    @Test
    fun lruCache_isBoundedAndEvictsLeastRecentlyUsed() {
        val firstChart = buildChart(julianDay = 2450000.0)
        val firstResult = DivisionalChartCalculator.calculateDivisionalChart(firstChart, DivisionalChartType.D9_NAVAMSA)

        // Insert 64 more distinct entries to exceed the 64-entry bound and evict the oldest entry
        for (i in 1..64) {
            val chart = buildChart(julianDay = 2450000.0 + i)
            DivisionalChartCalculator.calculateDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)
        }

        assertTrue("Cache size should never exceed 64", DivisionalChartCalculator.cacheSize() <= 64)
        assertEquals(64, DivisionalChartCalculator.cacheSize())

        // Recomputing the evicted first chart should produce a new instance
        val recomputedFirst = DivisionalChartCalculator.calculateDivisionalChart(firstChart, DivisionalChartType.D9_NAVAMSA)
        assertNotSame(firstResult, recomputedFirst)
    }

    @Test
    fun batchMethods_routeThroughAndReuseCache() {
        val chart = buildChart()

        val all = DivisionalChartCalculator.calculateAllDivisionalCharts(chart)
        assertEquals(23, all.size)
        assertEquals(23, DivisionalChartCalculator.cacheSize())

        val shodasha = DivisionalChartCalculator.calculateShodashaVarga(chart)
        assertEquals(16, shodasha.size)
        val sapta = DivisionalChartCalculator.calculateSaptaVarga(chart)
        assertEquals(7, sapta.size)
        val dasha = DivisionalChartCalculator.calculateDashaVarga(chart)
        assertEquals(10, dasha.size)
        val common = DivisionalChartCalculator.calculateCommonDivisionalCharts(chart)
        assertEquals(2, common.size)

        // Cache size should remain 23 because all subset batch calls reused cached entries
        assertEquals(23, DivisionalChartCalculator.cacheSize())

        val cachedD9 = DivisionalChartCalculator.calculateDivisionalChart(chart, DivisionalChartType.D9_NAVAMSA)
        val cachedD10 = DivisionalChartCalculator.calculateDivisionalChart(chart, DivisionalChartType.D10_DASAMSA)
        assertSame(cachedD9, common[0])
        assertSame(cachedD10, common[1])
        assertSame(cachedD9, all.first { it.chartType == DivisionalChartType.D9_NAVAMSA })
        assertSame(cachedD9, shodasha.first { it.chartType == DivisionalChartType.D9_NAVAMSA })
        assertSame(cachedD9, sapta.first { it.chartType == DivisionalChartType.D9_NAVAMSA })
        assertSame(cachedD9, dasha.first { it.chartType == DivisionalChartType.D9_NAVAMSA })
    }
}
