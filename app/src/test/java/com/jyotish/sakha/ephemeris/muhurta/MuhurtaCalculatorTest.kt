package com.jyotish.sakha.ephemeris.muhurta

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.calculateJulianDay
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.calculateSunriseSunsetJD
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.jdToLocalTime
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaConstants.AYANAMSA_LAHIRI
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaEvaluator.evaluateForActivity
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaEvaluator.evaluateMuhurta
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator.calculateInauspiciousPeriods
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import swisseph.SwissEph
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.system.measureNanoTime

class MuhurtaCalculatorTest {

    private lateinit var calculator: MuhurtaCalculator
    private lateinit var ephePath: String

    @Before
    fun setUp() {
        ephePath = resolveEphemerisPath()
        calculator = MuhurtaCalculator(ephePath)
    }

    @After
    fun tearDown() {
        calculator.close()
    }

    private fun resolveEphemerisPath(): String {
        val candidates = listOf(
            File("src/main/assets/ephe"),
            File("app/src/main/assets/ephe")
        )
        return candidates.firstOrNull { it.isDirectory }?.absolutePath
            ?: error("Could not locate ephemeris assets directory from ${File(".").absolutePath}")
    }

    /**
     * Baseline (unoptimized) implementation of findAuspiciousMuhurtas that calls
     * calculateMuhurta on every 30-minute slot.
     */
    private fun baselineFindAuspiciousMuhurtas(
        activity: ActivityType,
        startDate: LocalDate,
        endDate: LocalDate,
        latitude: Double,
        longitude: Double,
        timezone: String,
        minScore: Int = 60
    ): List<MuhurtaSearchResult> {
        val zoneId = ZoneId.of(timezone)
        val swissEph = SwissEph().apply {
            swe_set_ephe_path(ephePath)
            swe_set_sid_mode(AYANAMSA_LAHIRI, 0.0, 0.0)
        }
        try {
            val results = mutableListOf<MuhurtaSearchResult>()
            var current = startDate
            while (!current.isAfter(endDate)) {
                val jd = calculateJulianDay(
                    ZonedDateTime.of(current, LocalTime.of(6, 0), zoneId)
                        .withZoneSameInstant(ZoneId.of("UTC"))
                        .toLocalDateTime()
                )
                val (srJd, ssJd) = calculateSunriseSunsetJD(jd, latitude, longitude, swissEph)
                val sr = jdToLocalTime(srJd, zoneId)
                val ss = jdToLocalTime(ssJd, zoneId)
                var time = sr
                while (time.isBefore(ss)) {
                    val slotDateTime = LocalDateTime.of(current, time)
                    val m = calculator.calculateMuhurta(slotDateTime, latitude, longitude, timezone)
                    val (s, r, w) = evaluateForActivity(m, activity, Language.ENGLISH)
                    if (s >= minScore) {
                        results.add(
                            MuhurtaSearchResult(
                                slotDateTime, s, m.vara, m.nakshatra.nakshatra, m.tithi.name,
                                m.choghadiya.choghadiya, r, w, m.specialYogas
                            )
                        )
                    }
                    time = time.plusMinutes(30)
                }
                current = current.plusDays(1)
            }
            return results.sortedByDescending { it.score }.take(20)
        } finally {
            swissEph.swe_close()
        }
    }

    @Test
    fun findAuspiciousMuhurtasMatchesBaselineAcrossMultiDayRange() {
        val startDate = LocalDate.of(2026, 3, 1)
        val endDate = LocalDate.of(2026, 3, 10)
        val latitude = 28.6139
        val longitude = 77.2090
        val timezone = "Asia/Kolkata"

        for (activity in listOf(ActivityType.MARRIAGE, ActivityType.BUSINESS, ActivityType.TRAVEL, ActivityType.SPIRITUAL)) {
            val expected = baselineFindAuspiciousMuhurtas(activity, startDate, endDate, latitude, longitude, timezone)
            val actual = calculator.findAuspiciousMuhurtas(activity, startDate, endDate, latitude, longitude, timezone)
            assertEquals("Mismatch for activity=$activity", expected, actual)
            assertTrue("Expected at least one result for $activity", actual.isNotEmpty())
        }
    }

    @Test
    fun findAuspiciousMuhurtasHandlesDstTransition() {
        // Europe/London springs forward on 2026-03-29
        val startDate = LocalDate.of(2026, 3, 27)
        val endDate = LocalDate.of(2026, 3, 31)
        val latitude = 51.5074
        val longitude = -0.1278
        val timezone = "Europe/London"

        val expected = baselineFindAuspiciousMuhurtas(ActivityType.GENERAL, startDate, endDate, latitude, longitude, timezone)
        val actual = calculator.findAuspiciousMuhurtas(ActivityType.GENERAL, startDate, endDate, latitude, longitude, timezone)
        assertEquals(expected, actual)
    }

    @Test
    fun calculateMuhurtaPreservesFullGeneralEvaluationParity() {
        val dateTime = LocalDateTime.of(2026, 4, 15, 10, 30)
        val latitude = 28.6139
        val longitude = 77.2090
        val timezone = "Asia/Kolkata"

        val details = calculator.calculateMuhurta(dateTime, latitude, longitude, timezone)

        assertEquals(dateTime, details.dateTime)
        assertEquals(Vara.WEDNESDAY, details.vara)
        assertTrue("Sunset must be after sunrise", details.sunset.isAfter(details.sunrise))
        assertEquals(
            calculateInauspiciousPeriods(details.vara, details.sunrise, details.sunset),
            details.inauspiciousPeriods
        )

        val (expectedScore, expectedSuitable, expectedAvoid, expectedRecs) = evaluateMuhurta(
            details.vara,
            details.tithi,
            details.nakshatra,
            details.yoga,
            details.karana,
            details.choghadiya,
            details.hora,
            dateTime.toLocalTime(),
            details.inauspiciousPeriods,
            details.abhijitMuhurta,
            details.specialYogas,
            Language.ENGLISH
        )
        assertEquals(expectedScore, details.overallScore)
        assertEquals(expectedSuitable, details.suitableActivities)
        assertEquals(expectedAvoid, details.avoidActivities)
        assertEquals(expectedRecs, details.recommendations)
        assertTrue(details.overallScore in 0..100)
    }

    @Test
    fun findAuspiciousMuhurtasValidatesDateRange() {
        try {
            calculator.findAuspiciousMuhurtas(
                activity = ActivityType.BUSINESS,
                startDate = LocalDate.of(2026, 5, 10),
                endDate = LocalDate.of(2026, 5, 9),
                latitude = 28.6139,
                longitude = 77.2090,
                timezone = "Asia/Kolkata"
            )
            fail("Expected IllegalArgumentException when endDate < startDate")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("must be on or after"))
        }
    }

    @Test
    fun findAuspiciousMuhurtasPreservesHighLatitudeGuard() {
        try {
            // Svalbard (78.2232° N) in late June experiences midnight sun (no sunrise/sunset)
            calculator.findAuspiciousMuhurtas(
                activity = ActivityType.GENERAL,
                startDate = LocalDate.of(2026, 6, 21),
                endDate = LocalDate.of(2026, 6, 21),
                latitude = 78.2232,
                longitude = 15.6267,
                timezone = "Arctic/Longyearbyen"
            )
            fail("Expected IllegalStateException at high latitude with invalid daylight interval")
        } catch (expected: IllegalStateException) {
            // Either SwissEph sunrise/sunset failure or invalid daylight interval guard
            assertTrue(expected.message.orEmpty().isNotBlank())
        }
    }

    @Test
    fun benchmark31DaySearchBeforeAndAfter() {
        val startDate = LocalDate.of(2026, 3, 1)
        val endDate = startDate.plusDays(30) // 31-day window matching MuhurtaScreen default
        val latitude = 28.6139
        val longitude = 77.2090
        val timezone = "Asia/Kolkata"

        // Warmup
        val warmupBaseline = baselineFindAuspiciousMuhurtas(ActivityType.MARRIAGE, startDate, endDate, latitude, longitude, timezone)
        val warmupOptimized = calculator.findAuspiciousMuhurtas(ActivityType.MARRIAGE, startDate, endDate, latitude, longitude, timezone)
        assertEquals(warmupBaseline, warmupOptimized)

        val iterations = 5
        var baselineTotalNs = 0L
        var optimizedTotalNs = 0L

        for (i in 0 until iterations) {
            baselineTotalNs += measureNanoTime {
                baselineFindAuspiciousMuhurtas(ActivityType.MARRIAGE, startDate, endDate, latitude, longitude, timezone)
            }
            optimizedTotalNs += measureNanoTime {
                calculator.findAuspiciousMuhurtas(ActivityType.MARRIAGE, startDate, endDate, latitude, longitude, timezone)
            }
        }

        val baselineAvgMs = (baselineTotalNs / iterations) / 1_000_000.0
        val optimizedAvgMs = (optimizedTotalNs / iterations) / 1_000_000.0
        val speedup = baselineAvgMs / optimizedAvgMs

        println(
            "31-day muhurta search benchmark (avg over $iterations runs): " +
                "before=${"%.2f".format(baselineAvgMs)} ms, " +
                "after=${"%.2f".format(optimizedAvgMs)} ms, " +
                "speedup=${"%.2f".format(speedup)}x"
        )

        assertTrue(
            "Expected hoisted implementation (${"%.2f".format(optimizedAvgMs)} ms) to be faster than baseline (${"%.2f".format(baselineAvgMs)} ms)",
            optimizedTotalNs < baselineTotalNs
        )
    }
}
