package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DivisionalChartCalculatorTest {

    @Test
    fun d1RashiPreservesLongitudesAndComputesWholeSignHouses() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        val d1 = DivisionalChartCalculator.calculateRashi(chart)

        assertEquals(DivisionalChartType.D1_RASHI, d1.chartType)
        assertEquals(chart.ascendant, d1.ascendantLongitude, 1e-9)
        assertEquals(chart.planetPositions.size, d1.planetPositions.size)

        val ascSignNum = ZodiacSign.fromLongitude(chart.ascendant).number
        for ((orig, d1Pos) in chart.planetPositions.zip(d1.planetPositions)) {
            assertEquals(orig.planet, d1Pos.planet)
            assertEquals(orig.longitude, d1Pos.longitude, 1e-9)
            val expectedHouse = ((orig.sign.number - ascSignNum + 12) % 12) + 1
            assertEquals(expectedHouse, d1Pos.house)
        }
    }

    @Test
    fun d2HoraMapsAllPlanetsToCancerOrLeoOnly() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        val d2 = DivisionalChartCalculator.calculateHora(chart)

        assertEquals(DivisionalChartType.D2_HORA, d2.chartType)
        val validHoraSigns = setOf(ZodiacSign.CANCER, ZodiacSign.LEO)
        assertTrue(
            "Hora ascendant sign must be Cancer or Leo, got ${ZodiacSign.fromLongitude(d2.ascendantLongitude)}",
            ZodiacSign.fromLongitude(d2.ascendantLongitude) in validHoraSigns
        )
        for (pos in d2.planetPositions) {
            assertTrue(
                "Hora sign for ${pos.planet} must be Cancer or Leo, got ${pos.sign}",
                pos.sign in validHoraSigns
            )
            assertTrue("Longitude must be in [0, 360)", pos.longitude >= 0.0 && pos.longitude < 360.0)
        }
    }

    @Test
    fun d9NavamsaLongitudeMatchesStandardNineFoldScaling() {
        // 0° Aries -> 0° Aries; 5° Aries (middle of 2nd navamsa) -> 15° Taurus (45°); 15° Taurus (45° * 9 = 405° -> 45° Taurus, Vargottama)
        assertEquals(0.0, DivisionalChartCalculator.calculateNavamsaLongitude(0.0), 1e-6)
        assertEquals(45.0, DivisionalChartCalculator.calculateNavamsaLongitude(5.0), 1e-6)
        assertEquals(45.0, DivisionalChartCalculator.calculateNavamsaLongitude(45.0), 1e-6)

        val chart = EphemerisTestFixtures.createReferenceChart()
        val d9 = DivisionalChartCalculator.calculateNavamsa(chart)
        assertEquals(DivisionalChartType.D9_NAVAMSA, d9.chartType)
        assertEquals(chart.planetPositions.size, d9.planetPositions.size)
        for ((orig, navPos) in chart.planetPositions.zip(d9.planetPositions)) {
            val expectedLon = DivisionalChartCalculator.calculateNavamsaLongitude(orig.longitude)
            assertEquals(
                "Navamsa longitude mismatch for ${orig.planet}",
                expectedLon,
                navPos.longitude,
                1e-6
            )
            assertTrue("House must be in 1..12", navPos.house in 1..12)
        }
    }

    @Test
    fun allDivisionalChartTypesComputeValidLongitudesAndCacheResults() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        for (type in DivisionalChartType.entries) {
            val first = DivisionalChartCalculator.calculateDivisionalChart(chart, type)
            val second = DivisionalChartCalculator.calculateDivisionalChart(chart, type)
            assertSame("Divisional chart $type should be cached", first, second)
            assertEquals(type, first.chartType)
            assertTrue(
                "$type ascendant must be in [0, 360): ${first.ascendantLongitude}",
                first.ascendantLongitude >= 0.0 && first.ascendantLongitude < 360.0
            )
            assertEquals(chart.planetPositions.size, first.planetPositions.size)
            for (pos in first.planetPositions) {
                assertTrue(
                    "$type ${pos.planet} lon out of range: ${pos.longitude}",
                    pos.longitude >= 0.0 && pos.longitude < 360.0
                )
                assertTrue("$type ${pos.planet} house out of range: ${pos.house}", pos.house in 1..12)
            }
        }
    }
}
