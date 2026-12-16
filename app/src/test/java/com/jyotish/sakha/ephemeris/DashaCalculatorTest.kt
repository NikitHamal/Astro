package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.Planet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DashaCalculatorTest {

    @Test
    fun vimshottariDashaYearsSumTo120() {
        val total = Planet.MAIN_PLANETS.sumOf { DashaCalculator.getDashaYears(it) }
        assertEquals(120.0, total, 1e-9)
    }

    @Test
    fun timelineStartsWithBirthNakshatraLordAndHasContiguousPeriods() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        val timeline = DashaCalculator.calculateDashaTimeline(chart)

        assertTrue("Expected at least 9 Mahadashas", timeline.mahadashas.size >= 9)
        assertEquals(
            "First Mahadasha planet must match birth Nakshatra lord",
            timeline.birthNakshatraLord,
            timeline.mahadashas.first().planet
        )
        assertTrue(
            "Nakshatra progress must be in [0, 1]",
            timeline.nakshatraProgress in 0.0..1.0
        )

        val fullFirstYears = DashaCalculator.getDashaYears(timeline.birthNakshatraLord)
        val expectedBalance = fullFirstYears * (1.0 - timeline.nakshatraProgress)
        assertEquals(expectedBalance, timeline.balanceOfFirstDasha, 1e-4)

        // First Mahadasha starts at birth
        assertEquals(chart.birthData.dateTime, timeline.mahadashas.first().startDate)

        // Consecutive Mahadashas must be contiguous and strictly ordered
        for (i in 0 until timeline.mahadashas.size - 1) {
            val current = timeline.mahadashas[i]
            val next = timeline.mahadashas[i + 1]
            assertTrue("Mahadasha $i end must be after start", current.endDate.isAfter(current.startDate))
            assertEquals("Mahadasha $i and ${i + 1} must be contiguous", current.endDate, next.startDate)
        }

        // First 9 full-cycle Mahadashas follow the Vimshottari sequence without duplicates
        val firstNine = timeline.mahadashas.take(9).map { it.planet }
        assertEquals(9, firstNine.toSet().size)

        // Antardashas of each full Mahadasha (from index 1 onwards) have 9 contiguous sub-periods
        val secondMd = timeline.mahadashas[1]
        assertEquals(9, secondMd.antardashas.size)
        assertEquals(secondMd.planet, secondMd.antardashas.first().planet)
        assertEquals(secondMd.startDate, secondMd.antardashas.first().startDate)
        assertEquals(secondMd.endDate, secondMd.antardashas.last().endDate)
        for (i in 0 until secondMd.antardashas.size - 1) {
            assertEquals(secondMd.antardashas[i].endDate, secondMd.antardashas[i + 1].startDate)
        }

        // Pratyantardashas for an antardasha are also 9 contiguous sub-periods
        val pratyantars = DashaCalculator.calculatePratyantardashasForAntardasha(secondMd.antardashas.first())
        assertEquals(9, pratyantars.size)
        assertEquals(secondMd.antardashas.first().startDate, pratyantars.first().startDate)
        assertEquals(secondMd.antardashas.first().endDate, pratyantars.last().endDate)
    }

    @Test
    fun timelineIsCachedPerChart() {
        val chart = EphemerisTestFixtures.createReferenceChart()
        val first = DashaCalculator.calculateDashaTimeline(chart)
        val second = DashaCalculator.calculateDashaTimeline(chart)
        assertSame(first, second)
        assertNotNull(first.birthNakshatra)
    }
}
