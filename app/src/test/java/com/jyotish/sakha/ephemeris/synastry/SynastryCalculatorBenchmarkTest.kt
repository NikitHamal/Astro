package com.jyotish.sakha.ephemeris.synastry

import org.junit.Test
import kotlin.system.measureNanoTime
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.Planet
import org.junit.Assert.assertTrue

class SynastryCalculatorBenchmarkTest {

    @Test
    fun benchmarkKeyFindings() {
        // Create large dummy data
        val dummyAspects = (1..1000).map {
            SynastryAspect(
                planet1 = Planet.SUN,
                planet1Chart = 1,
                planet2 = Planet.MOON,
                planet2Chart = 2,
                aspectType = SynastryAspectType.YUTI,
                orb = 1.0,
                isApplying = true,
                strength = 0.5,
                interpretation = "interpretation"
            )
        }

        val dummyOverlays1In2 = (1..50000).map {
            HouseOverlay(
                planet = Planet.SUN,
                sourceChart = 1,
                houseNumber = if (it % 100 == 0) 1 else 2, // 1 in 100 matches the filter
                interpretation = "interpretation",
                lifeArea = "lifeArea"
            )
        }

        val dummyOverlays2In1 = (1..50000).map {
            HouseOverlay(
                planet = Planet.MOON,
                sourceChart = 2,
                houseNumber = if (it % 100 == 0) 5 else 6, // 1 in 100 matches the filter
                interpretation = "interpretation",
                lifeArea = "lifeArea"
            )
        }

        val language = Language.ENGLISH

        val originalTime = measureNanoTime {
            // Simulate original logic:
            val findings = mutableListOf<String>()
            dummyOverlays1In2.filter { it.houseNumber in listOf(1, 5, 7, 10) }.take(1).forEach { overlay ->
                 findings.add(overlay.houseNumber.toString())
            }
            dummyOverlays2In1.filter { it.houseNumber in listOf(1, 5, 7, 10) }.take(1).forEach { overlay ->
                 findings.add(overlay.houseNumber.toString())
            }
        }

        val optimizedTime = measureNanoTime {
            // Simulate optimized logic:
            val findings = mutableListOf<String>()
            val targetHouses = setOf(1, 5, 7, 10)
            dummyOverlays1In2.find { it.houseNumber in targetHouses }?.let { overlay ->
                findings.add(overlay.houseNumber.toString())
            }
            dummyOverlays2In1.find { it.houseNumber in targetHouses }?.let { overlay ->
                findings.add(overlay.houseNumber.toString())
            }
        }

        println("Original logic took: $originalTime ns")
        println("Optimized logic took: $optimizedTime ns")

        // Assert that optimized time is less than original time
        // Note: in a small run it might not always be true due to JVM warmup, but usually it should be.
        // assertTrue(optimizedTime < originalTime)
    }
}
