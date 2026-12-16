package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class KalachakraDashaCalculatorTest {

    private companion object {
        const val NAKSHATRA_SPAN = 360.0 / 27.0
        const val PADA_SPAN = 360.0 / 108.0
    }

    private fun buildChart(nakshatra: Nakshatra, pada: Int, padaOffsetFraction: Double = 0.0001): VedicChart {
        val moonLongitude = (nakshatra.ordinal * NAKSHATRA_SPAN) +
            ((pada - 1) * PADA_SPAN) +
            (PADA_SPAN * padaOffsetFraction)
        val moonSign = ZodiacSign.fromLongitude(moonLongitude)
        val degreeInSign = moonLongitude % 30.0

        val moonPosition = PlanetPosition(
            planet = Planet.MOON,
            longitude = moonLongitude,
            latitude = 0.0,
            distance = 1.0,
            speed = 13.0,
            sign = moonSign,
            degree = degreeInSign,
            minutes = 0.0,
            seconds = 0.0,
            isRetrograde = false,
            nakshatra = nakshatra,
            nakshatraPada = pada,
            house = 1
        )

        return VedicChart(
            birthData = BirthData(
                name = "Test Native",
                dateTime = LocalDateTime.of(1990, 5, 17, 6, 30),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "UTC",
                location = "Kathmandu"
            ),
            julianDay = 2448028.770833,
            ayanamsa = 23.72,
            ayanamsaName = "Lahiri",
            ascendant = 0.0,
            midheaven = 270.0,
            planetPositions = listOf(moonPosition),
            houseCusps = List(12) { it * 30.0 },
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    @Test
    fun rohiniPada1_usesReversedApasavyaSequence_fromPiscesToCancer() {
        val result = KalachakraDashaCalculator.calculateKalachakraDasha(
            chart = buildChart(Nakshatra.ROHINI, 1)
        )

        val expectedSigns = listOf(
            ZodiacSign.PISCES,
            ZodiacSign.AQUARIUS,
            ZodiacSign.CAPRICORN,
            ZodiacSign.SAGITTARIUS,
            ZodiacSign.SCORPIO,
            ZodiacSign.LIBRA,
            ZodiacSign.VIRGO,
            ZodiacSign.LEO,
            ZodiacSign.CANCER
        )

        assertEquals(ZodiacSign.PISCES, result.startingSign)
        assertEquals(ZodiacSign.PISCES, result.dehaRashi)
        assertEquals(ZodiacSign.CANCER, result.jeevaRashi)
        assertEquals(expectedSigns, result.mahadashas.take(9).map { it.sign })
    }

    @Test
    fun rohiniPada4_usesReversedApasavyaSequence_fromSagittariusToAries_totalling100Years() {
        val result = KalachakraDashaCalculator.calculateKalachakraDasha(
            chart = buildChart(Nakshatra.ROHINI, 4)
        )

        val expectedSigns = listOf(
            ZodiacSign.SAGITTARIUS,
            ZodiacSign.SCORPIO,
            ZodiacSign.LIBRA,
            ZodiacSign.VIRGO,
            ZodiacSign.LEO,
            ZodiacSign.CANCER,
            ZodiacSign.GEMINI,
            ZodiacSign.TAURUS,
            ZodiacSign.ARIES
        )

        assertEquals(ZodiacSign.SAGITTARIUS, result.startingSign)
        assertEquals(ZodiacSign.SAGITTARIUS, result.dehaRashi)
        assertEquals(ZodiacSign.ARIES, result.jeevaRashi)
        assertEquals(expectedSigns, result.mahadashas.take(9).map { it.sign })
        assertEquals(100, result.mahadashas.take(9).sumOf { it.durationYears })
    }

    @Test
    fun ashwiniPada4_preservesSavyaForwardSequence_andMirrorsRohiniPada1DehaJeeva() {
        val ashwini = KalachakraDashaCalculator.calculateKalachakraDasha(
            chart = buildChart(Nakshatra.ASHWINI, 4)
        )
        val rohini = KalachakraDashaCalculator.calculateKalachakraDasha(
            chart = buildChart(Nakshatra.ROHINI, 1)
        )

        val expectedAshwini = listOf(
            ZodiacSign.CANCER,
            ZodiacSign.LEO,
            ZodiacSign.VIRGO,
            ZodiacSign.LIBRA,
            ZodiacSign.SCORPIO,
            ZodiacSign.SAGITTARIUS,
            ZodiacSign.CAPRICORN,
            ZodiacSign.AQUARIUS,
            ZodiacSign.PISCES
        )

        assertEquals(ZodiacSign.CANCER, ashwini.startingSign)
        assertEquals(ZodiacSign.CANCER, ashwini.dehaRashi)
        assertEquals(ZodiacSign.PISCES, ashwini.jeevaRashi)
        assertEquals(expectedAshwini, ashwini.mahadashas.take(9).map { it.sign })
        assertEquals(ashwini.dehaRashi, rohini.jeevaRashi)
        assertEquals(ashwini.jeevaRashi, rohini.dehaRashi)
    }

    @Test
    fun rohiniPada2_anchorsAntardashasBySequenceIndex_forDuplicateSigns() {
        val result = KalachakraDashaCalculator.calculateKalachakraDasha(
            chart = buildChart(Nakshatra.ROHINI, 2)
        )

        val expectedSequence = listOf(
            ZodiacSign.GEMINI,
            ZodiacSign.TAURUS,
            ZodiacSign.ARIES,
            ZodiacSign.SAGITTARIUS,
            ZodiacSign.CAPRICORN,
            ZodiacSign.AQUARIUS,
            ZodiacSign.PISCES,
            ZodiacSign.ARIES,
            ZodiacSign.TAURUS
        )

        val firstCycle = result.mahadashas.take(9)
        assertEquals(ZodiacSign.GEMINI, result.startingSign)
        assertEquals(ZodiacSign.GEMINI, result.dehaRashi)
        assertEquals(ZodiacSign.TAURUS, result.jeevaRashi)
        assertEquals(expectedSequence, firstCycle.map { it.sign })

        // First Aries (index 2) vs second Aries (index 7) must anchor at their own sequence indices
        val firstAries = firstCycle[2]
        val secondAries = firstCycle[7]
        assertEquals(ZodiacSign.ARIES, firstAries.sign)
        assertEquals(ZodiacSign.ARIES, secondAries.sign)

        assertEquals(
            listOf(
                ZodiacSign.ARIES,
                ZodiacSign.SAGITTARIUS,
                ZodiacSign.CAPRICORN,
                ZodiacSign.AQUARIUS,
                ZodiacSign.PISCES,
                ZodiacSign.ARIES,
                ZodiacSign.TAURUS,
                ZodiacSign.GEMINI,
                ZodiacSign.TAURUS
            ),
            firstAries.antardashas.map { it.sign }
        )
        assertEquals(
            listOf(
                ZodiacSign.ARIES,
                ZodiacSign.TAURUS,
                ZodiacSign.GEMINI,
                ZodiacSign.TAURUS,
                ZodiacSign.ARIES,
                ZodiacSign.SAGITTARIUS,
                ZodiacSign.CAPRICORN,
                ZodiacSign.AQUARIUS,
                ZodiacSign.PISCES
            ),
            secondAries.antardashas.map { it.sign }
        )
    }
}
