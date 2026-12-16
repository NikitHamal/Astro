package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.ephemeris.panchanga.Paksha
import com.jyotish.sakha.ephemeris.panchanga.Vara
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class PanchangaCalculatorGoldenTest {

    @Serializable
    private data class ElementRef(
        val index: Int,
        val end: Double
    )

    @Serializable
    private data class PanchangCase(
        val jd: Double,
        val tithi: ElementRef,
        val karana: ElementRef,
        val nakshatra: ElementRef,
        val yoga: ElementRef
    )

    @Test
    fun goldenAll40PanchangCasesMatchReferenceIndices() {
        val cases = EphemerisTestFixtures.json.decodeFromString<List<PanchangCase>>(
            EphemerisTestFixtures.loadFixtureText("swisseph_panchang_reference.json")
        )
        assertEquals("Expected 40 panchang reference cases", 40, cases.size)

        PanchangaCalculator(EphemerisTestFixtures.ephemerisDir()).use { calculator ->
            for ((idx, refCase) in cases.withIndex()) {
                val utcDateTime = EphemerisTestFixtures.jdToUtcLocalDateTime(refCase.jd)
                val result = calculator.calculatePanchanga(
                    dateTime = utcDateTime,
                    latitude = 0.0,
                    longitude = 0.0,
                    timezone = "UTC"
                )

                assertEquals(
                    "Case $idx (jd=${refCase.jd}) Tithi index mismatch",
                    refCase.tithi.index,
                    result.tithi.number - 1
                )
                assertEquals(
                    "Case $idx (jd=${refCase.jd}) Karana index mismatch",
                    refCase.karana.index,
                    result.karana.number - 1
                )
                assertEquals(
                    "Case $idx (jd=${refCase.jd}) Nakshatra index mismatch",
                    refCase.nakshatra.index,
                    result.nakshatra.number - 1
                )
                assertEquals(
                    "Case $idx (jd=${refCase.jd}) Yoga index mismatch",
                    refCase.yoga.index,
                    result.yoga.number - 1
                )
                assertEquals(
                    if (result.tithi.number <= 15) Paksha.SHUKLA else Paksha.KRISHNA,
                    result.paksha
                )
                assertTrue(
                    "Case $idx sunrise (${result.sunriseTime}) must precede sunset (${result.sunsetTime})",
                    result.sunsetTime.isAfter(result.sunriseTime)
                )
                assertTrue(
                    "Case $idx moonPhase out of [0, 100]: ${result.moonPhase}",
                    result.moonPhase in 0.0..100.0
                )
            }
        }
    }

    @Test
    fun unitVaraAndSunriseSunsetForKathmandu() {
        PanchangaCalculator(EphemerisTestFixtures.ephemerisDir()).use { calculator ->
            // 2024-03-20 was a Wednesday (vernal equinox)
            val dt = LocalDateTime.of(2024, 3, 20, 12, 0, 0)
            val data = calculator.calculatePanchanga(dt, 27.7172, 85.3240, "Asia/Kathmandu")
            assertEquals(Vara.WEDNESDAY, data.vara)
            assertTrue("Sunrise should be around 6 AM local time, got ${data.sunriseTime}", data.sunriseTime.hour in 5..7)
            assertTrue("Sunset should be around 6 PM local time, got ${data.sunsetTime}", data.sunsetTime.hour in 17..19)
            assertTrue(data.sunriseJD < data.sunsetJD)
        }
    }

    @Test(expected = IllegalStateException::class)
    fun unitClosedCalculatorThrows() {
        val calculator = PanchangaCalculator(EphemerisTestFixtures.ephemerisDir())
        calculator.close()
        calculator.calculatePanchanga(
            LocalDateTime.of(2024, 1, 1, 12, 0),
            27.7172,
            85.3240,
            "UTC"
        )
    }
}
