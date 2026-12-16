package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.ephemeris.muhurta.MuhurtaCalculator
import com.jyotish.sakha.ephemeris.prashna.PrashnaCalculator
import com.jyotish.sakha.ephemeris.prashna.PrashnaCategory
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class EphemerisDecouplingTest {

    @Test
    fun jvmLruCacheEvictsLeastRecentlyUsedEntries() {
        val cache = JvmLruCache<String, Int>(2)
        cache.put("a", 1)
        cache.put("b", 2)
        assertEquals(1, cache.get("a")) // "a" becomes most recently used
        cache.put("c", 3)               // "b" should be evicted
        assertNull(cache.get("b"))
        assertEquals(1, cache.get("a"))
        assertEquals(3, cache.get("c"))
        assertEquals(2, cache.size())
        cache.evictAll()
        assertEquals(0, cache.size())
    }

    @Test
    fun contextFreeEphemerisPathConstructorsWorkOnPureJvm() {
        val epheDir = EphemerisTestFixtures.ephemerisDir()
        val chart = EphemerisTestFixtures.createReferenceChart()

        val muhurta = MuhurtaCalculator(epheDir).calculateMuhurta(
            dateTime = LocalDateTime.of(2024, 3, 20, 10, 0),
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "Asia/Kathmandu"
        )
        assertNotNull(muhurta.tithi)
        assertTrue(muhurta.sunset.isAfter(muhurta.sunrise))

        val prashna = PrashnaCalculator(epheDir).analyzePrashna(
            question = "Will the release succeed?",
            category = PrashnaCategory.CAREER,
            questionTime = LocalDateTime.of(2024, 3, 20, 10, 0),
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "Asia/Kathmandu"
        )
        assertNotNull(prashna.chart)
        assertEquals(12, prashna.chart.houseCusps.size)

        val varshaphala = VarshaphalaCalculator(epheDir).calculateVarshaphala(
            natalChart = chart,
            year = 2024
        )
        assertEquals(2024, varshaphala.year)
        assertNotNull(varshaphala.yearLord)

        RetrogradeEphemerisCalculator(epheDir).use { retroCalc ->
            val period = retroCalc.findNextRetrogradePeriod(
                planet = com.jyotish.sakha.core.model.Planet.MERCURY,
                fromDate = LocalDate.of(2024, 1, 1)
            )
            assertNotNull("Expected Mercury retrograde period in 2024", period)
        }
    }
}
