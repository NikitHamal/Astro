package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.preferences.SunriseDefinition
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaCalculator
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaPanchangaEvaluator
import com.jyotish.sakha.ephemeris.muhurta.Vara as MuhurtaVara
import com.jyotish.sakha.ephemeris.panchanga.Vara as PanchangaVara
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import swisseph.SwissEph
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

class SolarTimeAndVaraUnificationTest {

    private data class TestCity(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val timezone: String
    )

    private val cities = listOf(
        TestCity("Kathmandu", 27.7172, 85.3240, "Asia/Kathmandu"),
        TestCity("Los Angeles", 34.0522, -118.2437, "America/Los_Angeles"),
        TestCity("Auckland", -36.8485, 174.7633, "Pacific/Auckland")
    )

    private val solsticeDate = LocalDate.of(2026, 6, 21)

    @Before
    fun setUp() {
        SolarTimeHelper.setDefaultSunriseDefinition(SunriseDefinition.VISIBLE_UPPER_LIMB)
    }

    @After
    fun tearDown() {
        SolarTimeHelper.setDefaultSunriseDefinition(SunriseDefinition.VISIBLE_UPPER_LIMB)
    }

    private fun newPanchangaCalculator(): PanchangaCalculator =
        PanchangaCalculator("", SwissEph())

    private fun newMuhurtaCalculator(): MuhurtaCalculator =
        MuhurtaCalculator("", SwissEph())

    private fun buildChartFor(
        city: TestCity,
        dateTime: LocalDateTime
    ): VedicChart {
        val zoneId = ZoneId.of(city.timezone)
        val jd = SolarTimeHelper.localDateTimeToJulianDay(dateTime, zoneId)
        val longitudes = mapOf(
            Planet.SUN to 66.0,
            Planet.MOON to 135.0,
            Planet.MARS to 20.0,
            Planet.MERCURY to 80.0,
            Planet.JUPITER to 100.0,
            Planet.VENUS to 110.0,
            Planet.SATURN to 350.0
        )
        val positions = longitudes.entries.mapIndexed { idx, (planet, lon) ->
            val sign = ZodiacSign.fromLongitude(lon)
            val (nak, pada) = Nakshatra.fromLongitude(lon)
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = 1.0,
                sign = sign,
                degree = lon % 30.0,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = nak,
                nakshatraPada = pada,
                house = (idx % 12) + 1
            )
        }
        val cusps = List(12) { i -> i * 30.0 }
        return VedicChart(
            birthData = BirthData(
                name = "Test ${city.name}",
                dateTime = dateTime,
                latitude = city.latitude,
                longitude = city.longitude,
                timezone = city.timezone,
                location = city.name
            ),
            julianDay = jd,
            ayanamsa = 24.22,
            ayanamsaName = "Lahiri",
            ascendant = 0.0,
            midheaven = 270.0,
            planetPositions = positions,
            houseCusps = cusps,
            houseSystem = HouseSystem.DEFAULT
        )
    }

    @Test
    fun goldenSunriseSunsetOrderedOnRequestedLocalDateAcrossTimeZones() {
        val swissEph = SwissEph()
        try {
            newPanchangaCalculator().use { panchangaCalc ->
                val muhurtaCalc = newMuhurtaCalculator()
                try {
                    for (city in cities) {
                        val zoneId = ZoneId.of(city.timezone)
                        val noon = LocalDateTime.of(solsticeDate, LocalTime.NOON)

                        val (panchangaSrJd, panchangaSsJd) = panchangaCalc.calculateSunriseSunsetJD(
                            noon,
                            city.latitude,
                            city.longitude,
                            city.timezone
                        )
                        val (muhurtaSrJd, muhurtaSsJd) = MuhurtaAstronomicalCalculator.calculateSunriseSunsetJD(
                            solsticeDate,
                            city.latitude,
                            city.longitude,
                            zoneId,
                            swissEph
                        )

                        assertTrue(
                            "${city.name}: sunriseJD ($panchangaSrJd) must precede sunsetJD ($panchangaSsJd)",
                            panchangaSrJd < panchangaSsJd
                        )
                        assertEquals(
                            "${city.name}: Panchanga and Muhurta sunriseJD must match",
                            panchangaSrJd,
                            muhurtaSrJd,
                            1e-9
                        )
                        assertEquals(
                            "${city.name}: Panchanga and Muhurta sunsetJD must match",
                            panchangaSsJd,
                            muhurtaSsJd,
                            1e-9
                        )

                        val srLocal = SolarTimeHelper.jdToLocalDateTime(panchangaSrJd, zoneId)
                        val ssLocal = SolarTimeHelper.jdToLocalDateTime(panchangaSsJd, zoneId)
                        assertEquals("${city.name}: sunrise local date", solsticeDate, srLocal.toLocalDate())
                        assertEquals("${city.name}: sunset local date", solsticeDate, ssLocal.toLocalDate())

                        val panchanga = panchangaCalc.calculatePanchanga(
                            noon,
                            city.latitude,
                            city.longitude,
                            city.timezone
                        )
                        val muhurta = muhurtaCalc.calculateMuhurta(
                            noon,
                            city.latitude,
                            city.longitude,
                            city.timezone
                        )
                        assertEquals("${city.name}: sunrise LocalTime parity", panchanga.sunriseTime, muhurta.sunrise)
                        assertEquals("${city.name}: sunset LocalTime parity", panchanga.sunsetTime, muhurta.sunset)
                        assertEquals("${city.name}: Vara parity", panchanga.vara.number, muhurta.vara.dayNumber)
                    }
                } finally {
                    muhurtaCalc.close()
                }
            }
        } finally {
            swissEph.swe_close()
        }
    }

    @Test
    fun shadbalaAndKalaBalaEvaluateIsDayTrueAtLocalNoonAndSunriseBasedDayLord() {
        for (city in cities) {
            val noonChart = buildChartFor(city, LocalDateTime.of(solsticeDate, LocalTime.NOON))
            val kalaBalaNoon = KalaBalaCalculator.analyzeKalaBala(noonChart) { newPanchangaCalculator() }
            assertTrue("${city.name}: KalaBala isDay at local noon", kalaBalaNoon.birthContext.isDay)
            assertTrue(
                "${city.name}: KalaBala sunriseJD < sunsetJD",
                kalaBalaNoon.birthContext.sunriseJD < kalaBalaNoon.birthContext.sunsetJD
            )
            assertEquals(
                "${city.name}: KalaBala dayLord on Sunday noon",
                Planet.SUN,
                kalaBalaNoon.birthContext.dayLord
            )

            assertTrue(
                "${city.name}: Shadbala isDay at local noon",
                ShadbalaCalculator.isDayBirth(noonChart) { newPanchangaCalculator() }
            )
            assertEquals(
                "${city.name}: Shadbala dayLord on Sunday noon",
                Planet.SUN,
                ShadbalaCalculator.resolveDayLord(noonChart) { newPanchangaCalculator() }
            )

            // Monday 02:00 local time (before sunrise) -> Vedic weekday is still Sunday (Planet.SUN).
            val preSunriseMonday = LocalDateTime.of(solsticeDate.plusDays(1), LocalTime.of(2, 0))
            val preSunriseChart = buildChartFor(city, preSunriseMonday)
            val kalaBalaPreSunrise = KalaBalaCalculator.analyzeKalaBala(preSunriseChart) { newPanchangaCalculator() }
            assertFalse("${city.name}: KalaBala isDay before sunrise", kalaBalaPreSunrise.birthContext.isDay)
            assertEquals(
                "${city.name}: KalaBala dayLord before Monday sunrise must be Sunday (SUN)",
                Planet.SUN,
                kalaBalaPreSunrise.birthContext.dayLord
            )
            assertFalse(
                "${city.name}: Shadbala isDay before sunrise",
                ShadbalaCalculator.isDayBirth(preSunriseChart) { newPanchangaCalculator() }
            )
            assertEquals(
                "${city.name}: Shadbala dayLord before Monday sunrise must be Sunday (SUN)",
                Planet.SUN,
                ShadbalaCalculator.resolveDayLord(preSunriseChart) { newPanchangaCalculator() }
            )
        }
    }

    @Test
    fun preSunriseTimestampReturnsPreviousDayVaraInPanchangaAndMuhurta() {
        val mondayDate = solsticeDate.plusDays(1) // 2026-06-22 is Monday
        val preSunrise = LocalDateTime.of(mondayDate, LocalTime.of(2, 30))
        val postSunrise = LocalDateTime.of(mondayDate, LocalTime.of(10, 0))

        newPanchangaCalculator().use { panchangaCalc ->
            val muhurtaCalc = newMuhurtaCalculator()
            try {
                for (city in cities) {
                    val pBefore = panchangaCalc.calculatePanchanga(
                        preSunrise, city.latitude, city.longitude, city.timezone
                    )
                    val mBefore = muhurtaCalc.calculateMuhurta(
                        preSunrise, city.latitude, city.longitude, city.timezone
                    )
                    assertEquals("${city.name}: Panchanga pre-sunrise Vara", PanchangaVara.SUNDAY, pBefore.vara)
                    assertEquals("${city.name}: Muhurta pre-sunrise Vara", MuhurtaVara.SUNDAY, mBefore.vara)

                    val pAfter = panchangaCalc.calculatePanchanga(
                        postSunrise, city.latitude, city.longitude, city.timezone
                    )
                    val mAfter = muhurtaCalc.calculateMuhurta(
                        postSunrise, city.latitude, city.longitude, city.timezone
                    )
                    assertEquals("${city.name}: Panchanga post-sunrise Vara", PanchangaVara.MONDAY, pAfter.vara)
                    assertEquals("${city.name}: Muhurta post-sunrise Vara", MuhurtaVara.MONDAY, mAfter.vara)
                }
            } finally {
                muhurtaCalc.close()
            }
        }
    }

    @Test
    fun switchingSunriseDefinitionUpdatesBothCalculatorsConsistently() {
        val city = cities.first() // Kathmandu
        val zoneId = ZoneId.of(city.timezone)
        val noon = LocalDateTime.of(solsticeDate, LocalTime.NOON)
        val swissEph = SwissEph()
        try {
            newPanchangaCalculator().use { panchangaCalc ->
                SolarTimeHelper.setDefaultSunriseDefinition(SunriseDefinition.VISIBLE_UPPER_LIMB)
                val (pLimbSr, pLimbSs) = panchangaCalc.calculateSunriseSunsetJD(
                    noon, city.latitude, city.longitude, city.timezone
                )
                val (mLimbSr, mLimbSs) = MuhurtaAstronomicalCalculator.calculateSunriseSunsetJD(
                    solsticeDate, city.latitude, city.longitude, zoneId, swissEph
                )
                assertEquals(pLimbSr, mLimbSr, 1e-9)
                assertEquals(pLimbSs, mLimbSs, 1e-9)

                SolarTimeHelper.setDefaultSunriseDefinition(SunriseDefinition.GEOMETRIC_DISC_CENTER)
                val (pCenterSr, pCenterSs) = panchangaCalc.calculateSunriseSunsetJD(
                    noon, city.latitude, city.longitude, city.timezone
                )
                val (mCenterSr, mCenterSs) = MuhurtaAstronomicalCalculator.calculateSunriseSunsetJD(
                    solsticeDate, city.latitude, city.longitude, zoneId, swissEph
                )
                assertEquals(pCenterSr, mCenterSr, 1e-9)
                assertEquals(pCenterSs, mCenterSs, 1e-9)

                // Visible upper limb with refraction rises earlier and sets later than geometric disc center.
                assertNotEquals(pLimbSr, pCenterSr, 1e-6)
                assertTrue("Visible upper limb sunrise precedes disc center", pLimbSr < pCenterSr)
                assertTrue("Visible upper limb sunset follows disc center", pLimbSs > pCenterSs)
                val diffMinutes = abs(pCenterSr - pLimbSr) * 24.0 * 60.0
                assertTrue("Expected 2-6 min sunrise difference, got $diffMinutes min", diffMinutes in 2.0..6.0)
            }
        } finally {
            swissEph.swe_close()
        }
    }

    @Test
    fun polarMidnightSunAndPolarNightFailCleanlyWithDescriptiveException() {
        val lat = 78.2232 // Longyearbyen, Svalbard
        val lon = 15.6267
        val tz = "Arctic/Longyearbyen"
        val zoneId = ZoneId.of(tz)
        val midnightSunDate = LocalDate.of(2026, 6, 21)
        val polarNightDate = LocalDate.of(2026, 12, 21)
        val swissEph = SwissEph()
        try {
            newPanchangaCalculator().use { panchangaCalc ->
                for (polarDate in listOf(midnightSunDate, polarNightDate)) {
                    try {
                        panchangaCalc.calculateSunriseSunsetJD(
                            LocalDateTime.of(polarDate, LocalTime.NOON),
                            lat,
                            lon,
                            tz
                        )
                        fail("Expected IllegalStateException for polar date $polarDate in PanchangaCalculator")
                    } catch (e: IllegalStateException) {
                        assertTrue(
                            "Exception message should describe polar/solar failure: ${e.message}",
                            e.message?.contains("polar", ignoreCase = true) == true ||
                                e.message?.contains("sunrise", ignoreCase = true) == true ||
                                e.message?.contains("sunset", ignoreCase = true) == true
                        )
                    }

                    try {
                        MuhurtaAstronomicalCalculator.calculateSunriseSunsetJD(
                            polarDate, lat, lon, zoneId, swissEph
                        )
                        fail("Expected IllegalStateException for polar date $polarDate in MuhurtaAstronomicalCalculator")
                    } catch (e: IllegalStateException) {
                        assertTrue(
                            "Exception message should describe polar/solar failure: ${e.message}",
                            e.message?.contains("polar", ignoreCase = true) == true ||
                                e.message?.contains("sunrise", ignoreCase = true) == true ||
                                e.message?.contains("sunset", ignoreCase = true) == true
                        )
                    }
                }
            }
        } finally {
            swissEph.swe_close()
        }
    }

    @Test
    fun muhurtaAndPanchangaTithiLordsMatchForAll30TithisAndNeverReturnKetu() {
        newPanchangaCalculator().use { panchangaCalc ->
            for (tithiNum in 1..30) {
                // Place Moon at the midpoint of each 12-degree Tithi bucket relative to Sun at 0°.
                val sunLong = 0.0
                val moonLong = (tithiNum - 1) * 12.0 + 6.0
                val muhurtaTithi = MuhurtaPanchangaEvaluator.calculateTithi(sunLong, moonLong)
                val panchangaLord = panchangaCalc.getTithiLord(tithiNum)

                assertEquals("Tithi number mismatch for $tithiNum", tithiNum, muhurtaTithi.number)
                assertEquals("Tithi lord mismatch for Tithi $tithiNum", panchangaLord, muhurtaTithi.lord)
                assertNotEquals("Tithi $tithiNum must never have KETU as lord", Planet.KETU, muhurtaTithi.lord)
            }
        }
    }

    @Test
    fun dstTransitionDatesProduceOrderedLocalSunriseAndSunset() {
        val la = cities[1] // America/Los_Angeles
        val zoneId = ZoneId.of(la.timezone)
        val dstDates = listOf(
            LocalDate.of(2026, 3, 8),  // Spring forward
            LocalDate.of(2026, 11, 1)  // Fall back
        )
        newPanchangaCalculator().use { panchangaCalc ->
            for (date in dstDates) {
                val (srJd, ssJd) = panchangaCalc.calculateSunriseSunsetJD(
                    LocalDateTime.of(date, LocalTime.NOON),
                    la.latitude,
                    la.longitude,
                    la.timezone
                )
                assertTrue("DST date $date: sunriseJD < sunsetJD", srJd < ssJd)
                assertEquals("DST date $date: sunrise date", date, SolarTimeHelper.jdToLocalDateTime(srJd, zoneId).toLocalDate())
                assertEquals("DST date $date: sunset date", date, SolarTimeHelper.jdToLocalDateTime(ssJd, zoneId).toLocalDate())
            }
        }
    }
}
