package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.shoola.DashaDirection
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class ShoolaDashaCalculatorTest {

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
        val ascendantLongitude = (ascendantSign.number - 1) * 30.0 + 10.0
        val houseCusps = (0 until 12).map { ((ascendantLongitude + it * 30.0) % 360.0) }
        return VedicChart(
            id = 1L,
            birthData = BirthData(
                name = "Test Native",
                dateTime = LocalDateTime.of(1995, 6, 15, 10, 30),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "UTC",
                location = "Kathmandu"
            ),
            julianDay = 2449883.9375,
            ayanamsa = 23.79,
            ayanamsaName = "Lahiri",
            ascendant = ascendantLongitude,
            midheaven = (ascendantLongitude + 270.0) % 360.0,
            planetPositions = planets,
            houseCusps = houseCusps,
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    @Test
    fun emptyPlanetPositions_returnsNull() {
        val chart = buildChart(ascendantSign = ZodiacSign.ARIES, planets = emptyList())
        assertNull(ShoolaDashaCalculator.calculateShoolaDasha(chart))
    }

    @Test
    fun firstHouseStrongerThanSeventh_startsFromFirstHouse() {
        // Ascendant = Aries (1st), Libra (7th).
        // Exalted Sun in Aries (1st) + exalted Mars (1st lord) in Capricorn -> 1st house much stronger.
        val chart = buildChart(
            ascendantSign = ZodiacSign.ARIES,
            planets = listOf(
                buildPlanet(Planet.SUN, ZodiacSign.ARIES, 10.0, ZodiacSign.ARIES),
                buildPlanet(Planet.MARS, ZodiacSign.CAPRICORN, 15.0, ZodiacSign.ARIES),
                buildPlanet(Planet.VENUS, ZodiacSign.VIRGO, 12.0, ZodiacSign.ARIES) // Debilitated 7th lord
            )
        )

        val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)
        assertNotNull(result)
        assertEquals(ZodiacSign.ARIES, result!!.startingSign)
    }

    @Test
    fun seventhHouseStrongerThanFirst_startsFromSeventhHouse() {
        // Ascendant = Aries (1st), Libra (7th).
        // Exalted Saturn + own-sign Venus in Libra (7th), debilitated Mars (1st lord) in Cancer.
        val chart = buildChart(
            ascendantSign = ZodiacSign.ARIES,
            planets = listOf(
                buildPlanet(Planet.SATURN, ZodiacSign.LIBRA, 20.0, ZodiacSign.ARIES),
                buildPlanet(Planet.VENUS, ZodiacSign.LIBRA, 15.0, ZodiacSign.ARIES),
                buildPlanet(Planet.MARS, ZodiacSign.CANCER, 10.0, ZodiacSign.ARIES),
                buildPlanet(Planet.SUN, ZodiacSign.CAPRICORN, 10.0, ZodiacSign.ARIES) // House 10 -> day birth
            )
        )

        val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)
        assertNotNull(result)
        assertEquals(ZodiacSign.LIBRA, result!!.startingSign)
        assertEquals(ZodiacSign.LIBRA, result.mahadashas.first().sign)
    }

    @Test
    fun tiedStrengthAndMissingLords_fallsBackDeterministicallyToAscendantSign() {
        // Only Mercury in Gemini (house 3) - neither 1st (Aries) nor 7th (Libra) has occupants or lords.
        val chart = buildChart(
            ascendantSign = ZodiacSign.ARIES,
            planets = listOf(
                buildPlanet(Planet.MERCURY, ZodiacSign.GEMINI, 15.0, ZodiacSign.ARIES)
            )
        )

        val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)
        assertNotNull(result)
        assertEquals(ZodiacSign.ARIES, result!!.startingSign)
    }

    @Test
    fun direction_oddStartSign_dayBirth_isDirect() {
        // Odd start sign (Aries = 1), Sun in house 10 (Capricorn) -> day birth -> DIRECT
        val chart = buildChart(
            ascendantSign = ZodiacSign.ARIES,
            planets = listOf(
                buildPlanet(Planet.MARS, ZodiacSign.ARIES, 15.0, ZodiacSign.ARIES),
                buildPlanet(Planet.SUN, ZodiacSign.CAPRICORN, 15.0, ZodiacSign.ARIES)
            )
        )

        val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)!!
        assertEquals(ZodiacSign.ARIES, result.startingSign)
        assertEquals(DashaDirection.DIRECT, result.dashaDirection)
        assertEquals(ZodiacSign.TAURUS, result.mahadashas[1].sign)
    }

    @Test
    fun direction_oddStartSign_nightBirth_isReverse() {
        // Odd start sign (Aries = 1), Sun in house 4 (Cancer) -> night birth -> REVERSE
        val chart = buildChart(
            ascendantSign = ZodiacSign.ARIES,
            planets = listOf(
                buildPlanet(Planet.MARS, ZodiacSign.ARIES, 15.0, ZodiacSign.ARIES),
                buildPlanet(Planet.SUN, ZodiacSign.CANCER, 15.0, ZodiacSign.ARIES)
            )
        )

        val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)!!
        assertEquals(ZodiacSign.ARIES, result.startingSign)
        assertEquals(DashaDirection.REVERSE, result.dashaDirection)
        assertEquals(ZodiacSign.PISCES, result.mahadashas[1].sign)
    }

    @Test
    fun direction_evenStartSign_dayBirth_isReverse() {
        // Even start sign (Taurus = 2), Sun in house 9 (Capricorn) -> day birth -> REVERSE
        val chart = buildChart(
            ascendantSign = ZodiacSign.TAURUS,
            planets = listOf(
                buildPlanet(Planet.VENUS, ZodiacSign.TAURUS, 15.0, ZodiacSign.TAURUS),
                buildPlanet(Planet.SUN, ZodiacSign.CAPRICORN, 15.0, ZodiacSign.TAURUS)
            )
        )

        val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)!!
        assertEquals(ZodiacSign.TAURUS, result.startingSign)
        assertEquals(DashaDirection.REVERSE, result.dashaDirection)
        assertEquals(ZodiacSign.ARIES, result.mahadashas[1].sign)
    }

    @Test
    fun direction_evenStartSign_nightBirth_isDirect() {
        // Even start sign (Taurus = 2), Sun in house 3 (Cancer) -> night birth -> DIRECT
        val chart = buildChart(
            ascendantSign = ZodiacSign.TAURUS,
            planets = listOf(
                buildPlanet(Planet.VENUS, ZodiacSign.TAURUS, 15.0, ZodiacSign.TAURUS),
                buildPlanet(Planet.SUN, ZodiacSign.CANCER, 15.0, ZodiacSign.TAURUS)
            )
        )

        val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)!!
        assertEquals(ZodiacSign.TAURUS, result.startingSign)
        assertEquals(DashaDirection.DIRECT, result.dashaDirection)
        assertEquals(ZodiacSign.GEMINI, result.mahadashas[1].sign)
    }
}
