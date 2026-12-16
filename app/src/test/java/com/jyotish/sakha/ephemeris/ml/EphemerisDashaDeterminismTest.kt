package com.jyotish.sakha.ephemeris.ml

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

/**
 * Verifies that deterministic ephemeris planetary longitudes and Vimshottari
 * dasha dates remain bit-for-bit unchanged before and after running rectifier
 * feature extraction and inference.
 */
class EphemerisDashaDeterminismTest {

    private fun sampleChart(): VedicChart {
        val asc = 124.56789
        val lagnaSign = ZodiacSign.fromLongitude(asc)
        val moonLon = 48.123456
        val positions = listOf(
            Planet.SUN to 130.25,
            Planet.MOON to moonLon,
            Planet.MARS to 15.75,
            Planet.MERCURY to 135.5,
            Planet.JUPITER to 95.125,
            Planet.VENUS to 185.875,
            Planet.SATURN to 311.625,
            Planet.RAHU to 214.375,
            Planet.KETU to 34.375
        ).map { (planet, lon) ->
            val sign = ZodiacSign.fromLongitude(lon)
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = 0.5,
                sign = sign,
                degree = lon % 30.0,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.ROHINI,
                nakshatraPada = 3,
                house = ((sign.ordinal - lagnaSign.ordinal + 12) % 12) + 1
            )
        }
        return VedicChart(
            id = 1L,
            birthData = BirthData(
                name = "Determinism Baseline",
                dateTime = LocalDateTime.of(1985, 8, 20, 14, 15, 0),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                location = "Kathmandu"
            ),
            julianDay = 2446297.868056,
            ayanamsa = 23.65,
            ayanamsaName = "Lahiri",
            ascendant = asc,
            midheaven = 34.56789,
            planetPositions = positions,
            houseCusps = List(12) { ((lagnaSign.ordinal + it) % 12) * 30.0 },
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    @Test
    fun planetaryLongitudesAndDashaDatesRemainBitForBitUnchanged() {
        val chart = sampleChart()
        val beforeLongitudes = chart.planetPositions.map { it.planet to it.longitude.toBits() }
        val beforeD9 = DivisionalChartCalculator.calculateNavamsa(chart).planetPositions.map { it.planet to it.longitude.toBits() }
        val beforeDashas = DashaCalculator.calculateDashaTimeline(chart)

        val modelBytes = javaClass.classLoader!!
            .getResourceAsStream("models/rectifier/model.qmlp")!!
            .use { it.readBytes() }
        val runtime = RectifierModelRuntime.fromBytes(modelBytes)
        val features = RectifierFeatureEngine.extractFeatures(
            chart = RectifierFeatureEngine.fromVedicChart(chart),
            mahadashas = RectifierFeatureEngine.fromDashaTimeline(beforeDashas),
            lifeEvent = RectifierFeatureEngine.LifeEventInput(type = "marriage", dateIso = "2012-05-10", significance = 5.0)
        )
        runtime.predict(features)

        val afterLongitudes = chart.planetPositions.map { it.planet to it.longitude.toBits() }
        val afterD9 = DivisionalChartCalculator.calculateNavamsa(chart).planetPositions.map { it.planet to it.longitude.toBits() }
        val afterDashas = DashaCalculator.calculateDashaTimeline(chart)

        assertEquals(beforeLongitudes, afterLongitudes)
        assertEquals(beforeD9, afterD9)
        assertEquals(beforeDashas.mahadashas.size, afterDashas.mahadashas.size)
        for (i in beforeDashas.mahadashas.indices) {
            assertEquals(beforeDashas.mahadashas[i].planet, afterDashas.mahadashas[i].planet)
            assertEquals(beforeDashas.mahadashas[i].startDate, afterDashas.mahadashas[i].startDate)
            assertEquals(beforeDashas.mahadashas[i].endDate, afterDashas.mahadashas[i].endDate)
            assertEquals(beforeDashas.mahadashas[i].antardashas.size, afterDashas.mahadashas[i].antardashas.size)
            for (j in beforeDashas.mahadashas[i].antardashas.indices) {
                assertEquals(
                    beforeDashas.mahadashas[i].antardashas[j].startDate,
                    afterDashas.mahadashas[i].antardashas[j].startDate
                )
                assertEquals(
                    beforeDashas.mahadashas[i].antardashas[j].endDate,
                    afterDashas.mahadashas[i].antardashas[j].endDate
                )
            }
        }
    }
}
