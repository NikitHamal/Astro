package com.astro.vajra.ephemeris

import com.astro.vajra.core.common.Language
import com.astro.vajra.core.model.BirthData
import com.astro.vajra.core.model.Planet
import com.astro.vajra.core.model.PlanetPosition
import com.astro.vajra.core.model.VedicChart
import com.astro.vajra.core.model.ZodiacSign
import org.junit.Test
import java.time.LocalDateTime
import kotlin.system.measureNanoTime

class KakshaTransitCalculatorPerfTest {

    private fun createDummyChart(): VedicChart {
        val birthData = BirthData(
            name = "Test",
            datetime = LocalDateTime.of(2000, 1, 1, 12, 0),
            latitude = 0.0,
            longitude = 0.0,
            timezone = "UTC"
        )
        val planetPositions = Planet.entries.map {
            PlanetPosition(
                planet = it,
                longitude = 15.0,
                latitude = 0.0,
                speed = 1.0,
                distance = 1.0,
                sign = ZodiacSign.ARIES
            )
        }
        return VedicChart(
            id = "test_chart",
            birthData = birthData,
            ayanamsa = 0.0,
            lagnaLongitude = 15.0,
            lagnaSign = ZodiacSign.ARIES,
            planetPositions = planetPositions
        )
    }

    private fun createTransitPositions(count: Int): List<PlanetPosition> {
        val positions = mutableListOf<PlanetPosition>()
        for (i in 0 until count) {
            val planet = Planet.entries[i % Planet.entries.size]
            positions.add(
                PlanetPosition(
                    planet = planet,
                    longitude = (i * 1.5) % 360.0,
                    latitude = 0.0,
                    speed = 1.0,
                    distance = 1.0,
                    sign = ZodiacSign.ARIES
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
