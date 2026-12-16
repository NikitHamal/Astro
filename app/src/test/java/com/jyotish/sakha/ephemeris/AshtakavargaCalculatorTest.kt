package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AshtakavargaCalculatorTest {

    companion object {
        // Classical BPHS Bhinnashtakavarga bindu totals (invariant for every chart)
        private val BPHS_BAV_TOTALS = mapOf(
            Planet.SUN to 48,
            Planet.MOON to 49,
            Planet.MARS to 39,
            Planet.MERCURY to 54,
            Planet.JUPITER to 56,
            Planet.VENUS to 52,
            Planet.SATURN to 39
        )
        private const val BPHS_SAV_TOTAL = 337
    }

    @Test
    fun bhinnashtakavargaAndSarvashtakavargaMatchBphsBinduTotals() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        val analysis = AshtakavargaCalculator.calculateAshtakavarga(chart)
        val cached = AshtakavargaCalculator.calculateAshtakavarga(chart)
        assertSame("AshtakavargaAnalysis should be cached per chart", analysis, cached)

        assertEquals(7, analysis.bhinnashtakavarga.size)

        // Verify every planet's Bhinnashtakavarga totals match BPHS constants
        for ((planet, expectedTotal) in BPHS_BAV_TOTALS) {
            val bav = requireNotNull(analysis.bhinnashtakavarga[planet]) {
                "Missing Bhinnashtakavarga for $planet"
            }
            assertEquals("BAV total bindus mismatch for $planet", expectedTotal, bav.totalBindus)
            assertEquals(12, bav.binduMatrix.size)
            assertEquals(expectedTotal, bav.binduMatrix.values.sum())

            // Each sign can receive at most 8 bindus (7 planets + Ascendant)
            for (sign in ZodiacSign.entries) {
                val bindus = bav.getBindusForSign(sign)
                assertTrue("$planet in $sign bindus=$bindus out of 0..8", bindus in 0..8)
                assertEquals(bindus, bav.getContributorsForSign(sign).size)
            }
        }

        // Verify Sarvashtakavarga total == 337 and per-sign equals sum of all 7 BAVs
        val sav = analysis.sarvashtakavarga
        assertEquals(BPHS_SAV_TOTAL, sav.totalBindus)
        assertEquals(BPHS_SAV_TOTAL, sav.binduMatrix.values.sum())

        for (sign in ZodiacSign.entries) {
            val sumAcrossPlanets = BPHS_BAV_TOTALS.keys.sumOf { planet ->
                analysis.bhinnashtakavarga.getValue(planet).getBindusForSign(sign)
            }
            assertEquals("SAV sign total mismatch for $sign", sumAcrossPlanets, sav.getBindusForSign(sign))
        }

        val maxBindus = sav.binduMatrix.values.max()
        val minBindus = sav.binduMatrix.values.min()
        assertEquals(maxBindus, sav.getBindusForSign(sav.strongestSign))
        assertEquals(minBindus, sav.getBindusForSign(sav.weakestSign))
    }

    @Test
    fun kakshaPositionSplitsSignIntoEightEqualParts() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        // 0° Aries -> 1st Kaksha (Saturn); 28° Aries -> 8th Kaksha (Ascendant)
        val first = AshtakavargaCalculator.calculateKakshaPosition(0.5, chart)
        assertEquals(1, first.kakshaNumber)
        assertEquals(ZodiacSign.ARIES, first.sign)

        val eighth = AshtakavargaCalculator.calculateKakshaPosition(28.0, chart)
        assertEquals(8, eighth.kakshaNumber)
        assertEquals(ZodiacSign.ARIES, eighth.sign)
    }
}
