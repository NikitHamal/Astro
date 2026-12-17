package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Test
import java.time.LocalDateTime
import kotlin.system.measureNanoTime

class KakshaTransitCalculatorPerfTest {

    private fun createDummyChart(): VedicChart {
        val birthData = BirthData(
            name = "Test",
            dateTime = LocalDateTime.of(2000, 1, 1, 12, 0),
            latitude = 0.0,
            longitude = 0.0,
            timezone = "UTC",
            location = "Test Location"
        )
        val planetPositions = Planet.entries.map {
            PlanetPosition(
                planet = it,
                longitude = 15.0,
                latitude = 0.0,
                speed = 1.0,
                distance = 1.0,
                sign = ZodiacSign.ARIES,
                degree = 15.0,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.BHARANI,
                nakshatraPada = 1,
                house = 1
            )
        }
        return VedicChart(
            id = 1L,
            birthData = birthData,
            julianDay = 2451545.0,
            ayanamsa = 23.85,
            ayanamsaName = "Lahiri",
            ascendant = 15.0,
            midheaven = 285.0,
            planetPositions = planetPositions,
            houseCusps = List(12) { (15.0 + it * 30.0) % 360.0 },
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    private fun createTransitPositions(count: Int): List<PlanetPosition> {
        val positions = mutableListOf<PlanetPosition>()
        for (i in 0 until count) {
            val planet = Planet.entries[i % Planet.entries.size]
            val lon = (i * 1.5) % 360.0
            positions.add(
                PlanetPosition(
                    planet = planet,
                    longitude = lon,
                    latitude = 0.0,
                    speed = 1.0,
                    distance = 1.0,
                    sign = ZodiacSign.fromLongitude(lon),
                    degree = lon % 30.0,
                    minutes = 0.0,
                    seconds = 0.0,
                    isRetrograde = false,
                    nakshatra = Nakshatra.fromLongitude(lon).first,
                    nakshatraPada = Nakshatra.fromLongitude(lon).second,
                    house = 1
                )
            )
        }
        return positions
    }

    @Test
    fun testCalculateKakshaTransitsPerformance() {
        val chart = createDummyChart()
        // Generate a large number of positions to amplify the difference
        val transitPositions = createTransitPositions(1000)

        // Warmup
        for (i in 0 until 5) {
            KakshaTransitCalculator.calculateKakshaTransits(
                chart = chart,
                transitPositions = transitPositions,
                analysisTime = LocalDateTime.now(),
                language = Language.ENGLISH
            )
        }

        val iterations = 50
        var totalTime = 0L

        for (i in 0 until iterations) {
            val time = measureNanoTime {
                KakshaTransitCalculator.calculateKakshaTransits(
                    chart = chart,
                    transitPositions = transitPositions,
                    analysisTime = LocalDateTime.now(),
                    language = Language.ENGLISH
                )
            }
            totalTime += time
        }

        val averageTimeMs = (totalTime / iterations) / 1_000_000.0
        println("Average execution time: $averageTimeMs ms")
    }
}
