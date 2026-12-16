package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.Planet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadbalaCalculatorTest {

    companion object {
        private val SEVEN_PLANETS = listOf(
            Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
            Planet.JUPITER, Planet.VENUS, Planet.SATURN
        )

        private val EXPECTED_NAISARGIKA_BALA = mapOf(
            Planet.SUN to 60.0,
            Planet.MOON to 51.43,
            Planet.VENUS to 42.86,
            Planet.JUPITER to 34.29,
            Planet.MERCURY to 25.71,
            Planet.MARS to 17.14,
            Planet.SATURN to 8.57
        )
    }

    @Test
    fun pureJvmShadbalaComputesAllSevenPlanetsAndInvariants() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        val epheDir = EphemerisTestFixtures.ephemerisDir()

        val analysis = ShadbalaCalculator.calculateShadbala(epheDir, chart)
        val cached = ShadbalaCalculator.calculateShadbala(epheDir, chart)
        assertSame("ShadbalaAnalysis should be cached per chart", analysis, cached)

        assertEquals(7, analysis.planetaryStrengths.size)
        for (planet in SEVEN_PLANETS) {
            val bala = requireNotNull(analysis.planetaryStrengths[planet]) {
                "Missing Shadbala for $planet"
            }

            // Naisargika Bala must match BPHS constants
            assertEquals(
                "Naisargika Bala mismatch for $planet",
                EXPECTED_NAISARGIKA_BALA.getValue(planet),
                bala.naisargikaBala,
                1e-6
            )

            // Non-negative core components
            assertTrue("Sthana Bala must be >= 0 for $planet", bala.sthanaBala.total >= 0.0)
            assertTrue("Dig Bala must be in [0, 60] for $planet", bala.digBala in 0.0..60.0)
            assertTrue("Chesta Bala must be in [0, 60] for $planet", bala.chestaBala in 0.0..60.0)

            // Total Virupas == sum of 6 strengths; Total Rupas == Total Virupas / 60
            val expectedVirupas = bala.sthanaBala.total + bala.digBala + bala.kalaBala.total +
                bala.chestaBala + bala.naisargikaBala + bala.drikBala
            assertEquals(expectedVirupas, bala.totalVirupas, 1e-6)
            assertEquals(expectedVirupas / 60.0, bala.totalRupas, 1e-6)
            assertEquals((bala.totalRupas / bala.requiredRupas) * 100.0, bala.percentageOfRequired, 1e-6)
        }

        val ordered = analysis.getPlanetsByStrength()
        assertEquals(ordered.first().planet, analysis.strongestPlanet)
        assertEquals(ordered.last().planet, analysis.weakestPlanet)
        assertTrue(ordered.first().totalRupas >= ordered.last().totalRupas)
        assertTrue(analysis.overallStrengthScore > 0.0)
    }

    @Test
    fun singlePlanetShadbalaMatchesFullAnalysis() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        val epheDir = EphemerisTestFixtures.ephemerisDir()

        val full = ShadbalaCalculator.calculateShadbala(epheDir, chart)
        val sunPos = chart.planetPositions.first { it.planet == Planet.SUN }
        val singleSun = ShadbalaCalculator.calculatePlanetShadbala(epheDir, sunPos, chart)

        val fromFull = full.planetaryStrengths.getValue(Planet.SUN)
        assertEquals(fromFull.totalVirupas, singleSun.totalVirupas, 1e-6)
        assertEquals(fromFull.totalRupas, singleSun.totalRupas, 1e-6)
    }
}
