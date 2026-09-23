package com.jyotish.sakha.ephemeris

import org.junit.Test
import kotlin.math.sqrt
import kotlin.system.measureNanoTime

class HoroscopeCalculatorPerformanceTest {

    fun calculateVolatilityOld(values: List<Int>): Double {
        if (values.size <= 1) return 0.0
        val mean = values.average()
        val variance = values.map { (it - mean) * (it - mean) }.average()
        return sqrt(variance)
    }

    fun calculateVolatilityNew(values: List<Int>): Double {
        val size = values.size
        if (size <= 1) return 0.0
        val mean = values.average()
        val sumSquaredDiffs = values.sumOf {
            val diff = it - mean
            diff * diff
        }
        val variance = sumSquaredDiffs / size
        return sqrt(variance)
    }

    @Test
    fun testPerformance() {
        val lists = (1..100).map { i ->
            (1..7).map { (it * i) % 10 }
        }

        // warmup
        for (i in 1..10) {
            lists.forEach { calculateVolatilityOld(it) }
            lists.forEach { calculateVolatilityNew(it) }
        }

        val timeOld = measureNanoTime {
            for (i in 1..100) {
                lists.forEach { calculateVolatilityOld(it) }
            }
        }

        val timeNew = measureNanoTime {
            for (i in 1..100) {
                lists.forEach { calculateVolatilityNew(it) }
            }
        }

        println("Old time: ${timeOld / 1_000_000.0} ms")
        println("New time: ${timeNew / 1_000_000.0} ms")
        val speedup = timeOld.toDouble() / timeNew
        println("Speedup: ${"%.2f".format(speedup)}x")
    }
}
