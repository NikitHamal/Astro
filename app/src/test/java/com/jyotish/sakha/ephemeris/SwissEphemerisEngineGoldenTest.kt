package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.Ayanamsa
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.preferences.NodeCalculationMode
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import kotlin.math.abs

class SwissEphemerisEngineGoldenTest {

    @Serializable
    private data class PlanetRef(val lon: Double, val speed: Double)

    @Serializable
    private data class ReferenceCase(
        val utc: List<Double>,
        val jd: Double,
        val ayanamsa: Map<String, Double>,
        val sidereal: Map<String, PlanetRef>,
        val tropical: Map<String, PlanetRef>
    )

    @Serializable
    private data class ReferenceFixture(
        val generator: String,
        val ephemeris: String,
        val cases: List<ReferenceCase>
    )

    @Serializable
    private data class HouseSystemRef(
        val cusps: List<Double>,
        val asc: Double,
        val mc: Double
    )

    @Serializable
    private data class HousesCase(
        val utc: List<Double>,
        val jd: Double,
        val lat: Double,
        val lng: Double,
        val systems: Map<String, Map<String, HouseSystemRef>>
    )

    @Serializable
    private data class HousesFixture(
        val generator: String,
        val cases: List<HousesCase>
    )

    companion object {
        // Tight angular tolerances (degrees) accounting for swisseph-2.00.00 (.se1, 2014 DeltaT)
        // vs pyswisseph 2.10.03 (Moshier, 2021 DeltaT).
        // Historical/current epochs (<= 2026) match within 0.001 deg for Sun..Saturn and MeanRahu;
        // far-future epochs (up to 2099) reflect ~130s DeltaT table divergence (~0.02 deg for Moon).
        private const val AYANAMSA_TOLERANCE_DEG = 0.002
        private const val PLANET_LON_TOLERANCE_DEG = 0.001
        private const val FUTURE_PLANET_LON_TOLERANCE_DEG = 0.003
        private const val MOON_LON_TOLERANCE_DEG = 0.002
        private const val FUTURE_MOON_LON_TOLERANCE_DEG = 0.025
        private const val TRUE_NODE_TOLERANCE_DEG = 0.015
        private const val PLANET_SPEED_TOLERANCE_DEG_PER_DAY = 0.01
        private const val HOUSE_CUSP_TOLERANCE_DEG = 0.005

        private fun planetLonTolerance(planet: Planet, year: Int): Double = when {
            planet == Planet.MOON && year > 2026 -> FUTURE_MOON_LON_TOLERANCE_DEG
            planet == Planet.MOON -> MOON_LON_TOLERANCE_DEG
            year > 2026 -> FUTURE_PLANET_LON_TOLERANCE_DEG
            else -> PLANET_LON_TOLERANCE_DEG
        }

        private val AYANAMSA_MAP = mapOf(
            "Lahiri" to Ayanamsa.LAHIRI,
            "Raman" to Ayanamsa.RAMAN,
            "Krishnamurti" to Ayanamsa.KRISHNAMURTI,
            "FaganBradley" to Ayanamsa.FAGAN_BRADLEY,
            "Yukteshwar" to Ayanamsa.YUKTESHWAR
        )

        private val HOUSE_SYSTEM_MAP = mapOf(
            "P" to HouseSystem.PLACIDUS,
            "O" to HouseSystem.PORPHYRIUS,
            "E" to HouseSystem.EQUAL,
            "W" to HouseSystem.WHOLE_SIGN,
            "K" to HouseSystem.KOCH,
            "R" to HouseSystem.REGIOMONTANUS,
            "C" to HouseSystem.CAMPANUS,
            "B" to HouseSystem.ALCABITUS
        )

        private val CLASSICAL_PLANET_MAP = mapOf(
            "Sun" to Planet.SUN,
            "Moon" to Planet.MOON,
            "Mercury" to Planet.MERCURY,
            "Venus" to Planet.VENUS,
            "Mars" to Planet.MARS,
            "Jupiter" to Planet.JUPITER,
            "Saturn" to Planet.SATURN
        )
    }

    @Test
    fun goldenAll56Epochs_ayanamsasSiderealNodesAndTropical() {
        val fixture = EphemerisTestFixtures.json.decodeFromString<ReferenceFixture>(
            EphemerisTestFixtures.loadFixtureText("swisseph_reference.json")
        )
        assertEquals("Expected 56 reference epochs", 56, fixture.cases.size)

        val settings = InMemoryCalculationSettingsProvider()
        SwissEphemerisEngine.createForJvm(EphemerisTestFixtures.ephemerisDir(), settings).use { engine ->
            assertTrue("Engine should detect bundled .se1 files", engine.isUsingHighPrecisionEphemeris)

            for ((caseIndex, refCase) in fixture.cases.withIndex()) {
                val dateTime = EphemerisTestFixtures.utcTupleToLocalDateTime(refCase.utc)
                val birthData = BirthData(
                    name = "Epoch $caseIndex",
                    dateTime = dateTime,
                    latitude = 27.7172,
                    longitude = 85.3240,
                    timezone = "UTC",
                    location = "Kathmandu"
                )

                // 1. Verify all 5 ayanamsas
                for ((ayanamsaKey, expectedAyanamsa) in refCase.ayanamsa) {
                    val ayanamsa = requireNotNull(AYANAMSA_MAP[ayanamsaKey]) {
                        "Unknown ayanamsa key: $ayanamsaKey"
                    }
                    settings.currentAyanamsa = ayanamsa
                    val actualAyanamsa = engine.getAyanamsa(refCase.jd)
                    assertEquals(
                        "Case $caseIndex ayanamsa $ayanamsaKey mismatch",
                        expectedAyanamsa,
                        actualAyanamsa,
                        AYANAMSA_TOLERANCE_DEG
                    )
                }

                // 2. Verify Lahiri sidereal classical planets + Mean Rahu/Ketu
                settings.currentAyanamsa = Ayanamsa.LAHIRI
                settings.currentNodeMode = NodeCalculationMode.MEAN
                settings.currentHouseSystem = HouseSystem.WHOLE_SIGN
                val meanChart = engine.calculateVedicChart(birthData, HouseSystem.WHOLE_SIGN)
                assertEquals("Case $caseIndex JD mismatch", refCase.jd, meanChart.julianDay, 1e-6)

                val meanByPlanet = meanChart.planetPositions.associateBy { it.planet }
                for ((planetKey, planet) in CLASSICAL_PLANET_MAP) {
                    val expected = requireNotNull(refCase.sidereal[planetKey])
                    val actual = requireNotNull(meanByPlanet[planet])
                    val lonTol = planetLonTolerance(planet, dateTime.year)
                    val lonDiff = EphemerisTestFixtures.angularDiffDegrees(expected.lon, actual.longitude)
                    assertTrue(
                        "Case $caseIndex $planetKey sidereal lon diff=$lonDiff (expected=${expected.lon}, actual=${actual.longitude})",
                        lonDiff <= lonTol
                    )
                    assertEquals(
                        "Case $caseIndex $planetKey sidereal speed mismatch",
                        expected.speed,
                        actual.speed,
                        PLANET_SPEED_TOLERANCE_DEG_PER_DAY
                    )
                }

                val expectedMeanRahu = requireNotNull(refCase.sidereal["MeanRahu"])
                val actualMeanRahu = requireNotNull(meanByPlanet[Planet.RAHU])
                val actualMeanKetu = requireNotNull(meanByPlanet[Planet.KETU])
                val meanRahuTol = planetLonTolerance(Planet.RAHU, dateTime.year)
                val meanRahuDiff = EphemerisTestFixtures.angularDiffDegrees(expectedMeanRahu.lon, actualMeanRahu.longitude)
                assertTrue(
                    "Case $caseIndex MeanRahu lon diff=$meanRahuDiff",
                    meanRahuDiff <= meanRahuTol
                )
                assertEquals(
                    "Case $caseIndex MeanRahu speed mismatch",
                    expectedMeanRahu.speed,
                    actualMeanRahu.speed,
                    PLANET_SPEED_TOLERANCE_DEG_PER_DAY
                )
                val meanKetuExpectedLon = (expectedMeanRahu.lon + 180.0) % 360.0
                val meanKetuDiff = EphemerisTestFixtures.angularDiffDegrees(meanKetuExpectedLon, actualMeanKetu.longitude)
                assertTrue(
                    "Case $caseIndex MeanKetu lon diff=$meanKetuDiff",
                    meanKetuDiff <= meanRahuTol
                )
                assertEquals(actualMeanRahu.speed, actualMeanKetu.speed, 1e-9)

                // 3. Verify True Node mode (TrueRahu + Ketu)
                settings.currentNodeMode = NodeCalculationMode.TRUE
                val trueChart = engine.calculateVedicChart(birthData, HouseSystem.WHOLE_SIGN)
                val trueByPlanet = trueChart.planetPositions.associateBy { it.planet }
                val expectedTrueRahu = requireNotNull(refCase.sidereal["TrueRahu"])
                val actualTrueRahu = requireNotNull(trueByPlanet[Planet.RAHU])
                val actualTrueKetu = requireNotNull(trueByPlanet[Planet.KETU])
                val trueRahuDiff = EphemerisTestFixtures.angularDiffDegrees(expectedTrueRahu.lon, actualTrueRahu.longitude)
                assertTrue(
                    "Case $caseIndex TrueRahu lon diff=$trueRahuDiff",
                    trueRahuDiff <= TRUE_NODE_TOLERANCE_DEG
                )
                val trueKetuExpectedLon = (expectedTrueRahu.lon + 180.0) % 360.0
                val trueKetuDiff = EphemerisTestFixtures.angularDiffDegrees(trueKetuExpectedLon, actualTrueKetu.longitude)
                assertTrue(
                    "Case $caseIndex TrueKetu lon diff=$trueKetuDiff",
                    trueKetuDiff <= TRUE_NODE_TOLERANCE_DEG
                )
                assertEquals(actualTrueRahu.speed, actualTrueKetu.speed, 1e-9)

                // 4. Verify Tropical (Sayana) longitudes & speeds
                settings.currentAyanamsa = Ayanamsa.SAYANA
                val tropicalChart = engine.calculateVedicChart(birthData, HouseSystem.WHOLE_SIGN)
                assertEquals(0.0, tropicalChart.ayanamsa, 1e-9)
                val tropByPlanet = tropicalChart.planetPositions.associateBy { it.planet }
                for ((planetKey, planet) in CLASSICAL_PLANET_MAP) {
                    val expected = requireNotNull(refCase.tropical[planetKey])
                    val actual = requireNotNull(tropByPlanet[planet])
                    val lonTol = planetLonTolerance(planet, dateTime.year)
                    val lonDiff = EphemerisTestFixtures.angularDiffDegrees(expected.lon, actual.longitude)
                    assertTrue(
                        "Case $caseIndex $planetKey tropical lon diff=$lonDiff",
                        lonDiff <= lonTol
                    )
                    assertEquals(
                        "Case $caseIndex $planetKey tropical speed mismatch",
                        expected.speed,
                        actual.speed,
                        PLANET_SPEED_TOLERANCE_DEG_PER_DAY
                    )
                }
            }
        }
    }

    @Test
    fun goldenAll60HouseCases_twoAyanamsasAndEightHouseSystems() {
        val fixture = EphemerisTestFixtures.json.decodeFromString<HousesFixture>(
            EphemerisTestFixtures.loadFixtureText("swisseph_houses_reference.json")
        )
        assertEquals("Expected 60 house reference cases", 60, fixture.cases.size)

        val settings = InMemoryCalculationSettingsProvider()
        SwissEphemerisEngine.createForJvm(EphemerisTestFixtures.ephemerisDir(), settings).use { engine ->
            for ((caseIndex, houseCase) in fixture.cases.withIndex()) {
                val dateTime = EphemerisTestFixtures.utcTupleToLocalDateTime(houseCase.utc)
                val birthData = BirthData(
                    name = "House Case $caseIndex",
                    dateTime = dateTime,
                    latitude = houseCase.lat,
                    longitude = houseCase.lng,
                    timezone = "UTC",
                    location = "Lat=${houseCase.lat},Lng=${houseCase.lng}"
                )

                for ((ayanamsaKey, systemsMap) in houseCase.systems) {
                    val ayanamsa = requireNotNull(AYANAMSA_MAP[ayanamsaKey]) {
                        "Unknown ayanamsa key: $ayanamsaKey"
                    }
                    settings.currentAyanamsa = ayanamsa

                    for ((sysCode, expected) in systemsMap) {
                        val houseSystem = requireNotNull(HOUSE_SYSTEM_MAP[sysCode]) {
                            "Unknown house system code: $sysCode"
                        }
                        val chart = engine.calculateVedicChart(birthData, houseSystem)

                        val ascDiff = EphemerisTestFixtures.angularDiffDegrees(expected.asc, chart.ascendant)
                        assertTrue(
                            "Case $caseIndex $ayanamsaKey/$sysCode asc diff=$ascDiff (expected=${expected.asc}, actual=${chart.ascendant})",
                            ascDiff <= HOUSE_CUSP_TOLERANCE_DEG
                        )

                        val mcDiff = EphemerisTestFixtures.angularDiffDegrees(expected.mc, chart.midheaven)
                        assertTrue(
                            "Case $caseIndex $ayanamsaKey/$sysCode mc diff=$mcDiff (expected=${expected.mc}, actual=${chart.midheaven})",
                            mcDiff <= HOUSE_CUSP_TOLERANCE_DEG
                        )

                        assertEquals(12, chart.houseCusps.size)
                        for (i in 0 until 12) {
                            val cuspDiff = EphemerisTestFixtures.angularDiffDegrees(expected.cusps[i], chart.houseCusps[i])
                            assertTrue(
                                "Case $caseIndex $ayanamsaKey/$sysCode cusp[${i + 1}] diff=$cuspDiff (expected=${expected.cusps[i]}, actual=${chart.houseCusps[i]})",
                                cuspDiff <= HOUSE_CUSP_TOLERANCE_DEG
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun unitCacheHitAndSettingsInvalidation() {
        val settings = InMemoryCalculationSettingsProvider(
            currentAyanamsa = Ayanamsa.LAHIRI,
            currentHouseSystem = HouseSystem.WHOLE_SIGN,
            currentNodeMode = NodeCalculationMode.MEAN
        )
        val birthData = BirthData(
            name = "Cache Test",
            dateTime = LocalDateTime.of(2000, 1, 1, 12, 0),
            latitude = 28.6139,
            longitude = 77.2090,
            timezone = "UTC",
            location = "Delhi"
        )

        SwissEphemerisEngine.createForJvm(EphemerisTestFixtures.ephemerisDir(), settings).use { engine ->
            val first = engine.calculateVedicChart(birthData)
            val second = engine.calculateVedicChart(birthData)
            assertSame("Identical inputs and settings should return cached VedicChart", first, second)

            settings.currentAyanamsa = Ayanamsa.RAMAN
            val ramanChart = engine.calculateVedicChart(birthData)
            assertTrue("Switching ayanamsa must bypass Lahiri cache entry", abs(first.ayanamsa - ramanChart.ayanamsa) > 1.0)

            val signs = engine.calculatePlanetSigns(
                listOf(Planet.SUN, Planet.MOON, Planet.RAHU, Planet.KETU),
                birthData.dateTime,
                birthData.timezone
            )
            assertEquals(4, signs.size)
            assertEquals(
                ZodiacSign.fromLongitude(ramanChart.planetPositions.first { it.planet == Planet.SUN }.longitude),
                signs[Planet.SUN]
            )
        }
    }

    @Test(expected = IllegalStateException::class)
    fun unitClosedEngineThrowsOnCalculation() {
        val engine = SwissEphemerisEngine.createForJvm(EphemerisTestFixtures.ephemerisDir())
        engine.close()
        engine.getAyanamsa(2451545.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unitBlankTimezoneRejected() {
        val birthData = BirthData(
            name = "Bad TZ",
            dateTime = LocalDateTime.of(2000, 1, 1, 12, 0),
            latitude = 27.7,
            longitude = 85.3,
            timezone = "   ",
            location = "Nowhere"
        )
        SwissEphemerisEngine.createForJvm(EphemerisTestFixtures.ephemerisDir()).use { engine ->
            engine.calculateVedicChart(birthData)
        }
    }
}
