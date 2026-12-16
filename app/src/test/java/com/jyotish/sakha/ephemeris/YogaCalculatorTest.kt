package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class YogaCalculatorTest {

    private fun buildPlanet(
        planet: Planet,
        sign: ZodiacSign,
        degreeInSign: Double = 15.0,
        ascendantSign: ZodiacSign = ZodiacSign.ARIES
    ): PlanetPosition {
        val longitude = (sign.number - 1) * 30.0 + degreeInSign
        val house = ((sign.number - ascendantSign.number + 12) % 12) + 1
        return PlanetPosition(
            planet = planet,
            longitude = longitude,
            latitude = 0.0,
            distance = 1.0,
            speed = 1.0,
            sign = sign,
            degree = degreeInSign,
            minutes = 0.0,
            seconds = 0.0,
            isRetrograde = false,
            nakshatra = Nakshatra.entries.first(),
            nakshatraPada = 1,
            house = house
        )
    }

    private fun buildChart(
        ascendantSign: ZodiacSign = ZodiacSign.ARIES,
        planets: List<PlanetPosition>
    ): VedicChart {
        val ascLon = (ascendantSign.number - 1) * 30.0 + 5.0
        return VedicChart(
            id = 1L,
            birthData = BirthData(
                name = "Yoga Test",
                dateTime = LocalDateTime.of(1998, 4, 20, 9, 0),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "UTC",
                location = "Kathmandu"
            ),
            julianDay = 2450923.875,
            ayanamsa = 23.83,
            ayanamsaName = "Lahiri",
            ascendant = ascLon,
            midheaven = (ascLon + 270.0) % 360.0,
            planetPositions = planets,
            houseCusps = (0 until 12).map { (ascLon + it * 30.0) % 360.0 },
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    @Test
    fun quickCheckMethods_areDeterministicAcrossRepeatedCalls() {
        // Aries ascendant:
        // - Mars in Aries (1st, own sign -> Ruchaka Mahapurusha)
        // - Jupiter in Cancer (4th, exalted -> Hamsa Mahapurusha + Gaja-Kesari with Moon in Cancer/Aries)
        // - Moon in Aries (1st) -> Kendra from Jupiter (Gaja-Kesari)
        // - Sun (5th lord) + Jupiter (9th lord) + Mars (1st lord) -> Raja & Dhana Yogas
        val chart = buildChart(
            ascendantSign = ZodiacSign.ARIES,
            planets = listOf(
                buildPlanet(Planet.SUN, ZodiacSign.ARIES, 10.0),
                buildPlanet(Planet.MOON, ZodiacSign.ARIES, 20.0),
                buildPlanet(Planet.MARS, ZodiacSign.ARIES, 12.0),
                buildPlanet(Planet.MERCURY, ZodiacSign.GEMINI, 15.0),
                buildPlanet(Planet.JUPITER, ZodiacSign.CANCER, 15.0),
                buildPlanet(Planet.VENUS, ZodiacSign.TAURUS, 15.0),
                buildPlanet(Planet.SATURN, ZodiacSign.LIBRA, 15.0),
                buildPlanet(Planet.RAHU, ZodiacSign.GEMINI, 5.0),
                buildPlanet(Planet.KETU, ZodiacSign.SAGITTARIUS, 5.0)
            )
        )

        val firstRaja = YogaCalculator.hasRajaYoga(chart)
        val firstMahapurusha = YogaCalculator.hasMahapurushaYoga(chart)
        val firstGajaKesari = YogaCalculator.hasGajaKesariYoga(chart)
        val firstKalaSarpa = YogaCalculator.hasKalaSarpaYoga(chart)
        val firstDhana = YogaCalculator.hasDhanaYoga(chart)

        assertTrue("Expected Mahapurusha Yoga for own-sign Mars in 1st / exalted Jupiter in 4th", firstMahapurusha)
        assertTrue("Expected Gaja-Kesari Yoga for Jupiter in Kendra from Moon", firstGajaKesari)

        // Repeated calls using shared evaluator instances must return identical results
        repeat(5) {
            assertEquals(firstRaja, YogaCalculator.hasRajaYoga(chart))
            assertEquals(firstMahapurusha, YogaCalculator.hasMahapurushaYoga(chart))
            assertEquals(firstGajaKesari, YogaCalculator.hasGajaKesariYoga(chart))
            assertEquals(firstKalaSarpa, YogaCalculator.hasKalaSarpaYoga(chart))
            assertEquals(firstDhana, YogaCalculator.hasDhanaYoga(chart))
        }
    }
}
