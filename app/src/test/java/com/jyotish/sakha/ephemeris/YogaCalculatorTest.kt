package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class YogaCalculatorTest {

    @Test
    fun referenceChartDetectsYogasSortedByStrengthAndCached() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        val analysis = YogaCalculator.calculateYogas(chart)
        val cached = YogaCalculator.calculateYogas(chart)

        assertSame("YogaAnalysis should be cached per chart", analysis, cached)
        assertTrue("Expected at least one detected yoga in reference chart", analysis.allYogas.isNotEmpty())
        assertTrue("Overall yoga strength must be in [0, 100]", analysis.overallYogaStrength in 0.0..100.0)

        // Verify descending strength order
        for (i in 0 until analysis.allYogas.size - 1) {
            assertTrue(
                "allYogas must be sorted descending by strengthPercentage",
                analysis.allYogas[i].strengthPercentage >= analysis.allYogas[i + 1].strengthPercentage
            )
        }

        // Verify category slices are subsets of allYogas
        assertTrue(analysis.allYogas.containsAll(analysis.rajaYogas))
        assertTrue(analysis.allYogas.containsAll(analysis.dhanaYogas))
        assertTrue(analysis.allYogas.containsAll(analysis.mahapurushaYogas))
    }

    @Test
    fun syntheticChartDetectsGajaKesariAndHamsaMahapurushaYoga() {
        // Aries Lagna (asc=15°):
        // Jupiter in Cancer (exalted, house 4 — Kendra from Lagna AND Kendra from Moon in Aries house 1)
        // -> triggers both Hamsa Mahapurusha Yoga and Gaja Kesari Yoga!
        val chart = buildSyntheticChart(
            ascendant = 15.0,
            longitudes = mapOf(
                Planet.SUN to 10.0,       // Aries H1 (exalted)
                Planet.MOON to 20.0,      // Aries H1
                Planet.MARS to 290.0,     // Capricorn H10 (exalted, Kendra -> Ruchaka Yoga)
                Planet.MERCURY to 15.0,   // Aries H1 (conjunct Sun -> Budhaditya Yoga)
                Planet.JUPITER to 95.0,   // Cancer H4 (exalted, Kendra -> Hamsa + Gaja Kesari)
                Planet.VENUS to 350.0,    // Pisces H12
                Planet.SATURN to 200.0,   // Libra H7 (exalted, Kendra -> Sasa Yoga)
                Planet.RAHU to 150.0,     // Virgo H6
                Planet.KETU to 330.0      // Pisces H12
            )
        )

        val analysis = YogaCalculator.calculateYogas(chart)
        val yogaNames = analysis.allYogas.map { it.name.lowercase() }

        assertTrue(
            "Expected Mahapurusha yogas (Hamsa/Ruchaka/Sasa), found: ${analysis.mahapurushaYogas.map { it.name }}",
            analysis.mahapurushaYogas.isNotEmpty()
        )
        assertTrue(
            "Expected Gaja Kesari Yoga in detected yogas, found: $yogaNames",
            yogaNames.any { it.contains("gaja") && it.contains("kesari") }
        )
        assertTrue(
            "Expected Budhaditya Yoga when Sun and Mercury are conjunct, found: $yogaNames",
            yogaNames.any { it.contains("budhaditya") || it.contains("budha") }
        )
    }

    private fun buildSyntheticChart(
        ascendant: Double,
        longitudes: Map<Planet, Double>
    ): VedicChart {
        val ascSign = ZodiacSign.fromLongitude(ascendant)
        val positions = longitudes.map { (planet, lon) ->
            val sign = ZodiacSign.fromLongitude(lon)
            val degInSign = lon % 30.0
            val (nakshatra, pada) = Nakshatra.fromLongitude(lon)
            val house = ((sign.number - ascSign.number + 12) % 12) + 1
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = 1.0,
                sign = sign,
                degree = degInSign.toInt().toDouble(),
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = nakshatra,
                nakshatraPada = pada,
                house = house
            )
        }
        val cusps = List(12) { idx -> ((ascSign.number - 1 + idx) % 12) * 30.0 }
        return VedicChart(
            birthData = BirthData(
                name = "Synthetic Yoga Chart",
                dateTime = LocalDateTime.of(2000, 4, 20, 6, 0, 0),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "UTC",
                location = "Kathmandu"
            ),
            julianDay = 2451654.75,
            ayanamsa = 23.85,
            ayanamsaName = "LAHIRI",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = positions,
            houseCusps = cusps,
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }
}
