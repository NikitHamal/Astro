package com.jyotish.sakha.core.model

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.util.ChartUtils
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDateTime

@DisplayName(":core:model pure-JVM unit tests")
class CoreModelTest {

    @Nested
    @DisplayName("ZodiacSign & Nakshatra mathematical properties")
    inner class ZodiacAndNakshatraTests {

        @ParameterizedTest
        @CsvSource(
            "0.0, ARIES",
            "29.999, ARIES",
            "30.0, TAURUS",
            "120.5, LEO",
            "359.999, PISCES",
            "360.0, ARIES",
            "-0.1, PISCES",
            "-30.0, PISCES",
            "725.0, ARIES"
        )
        fun `ZodiacSign fromLongitude maps and wraps degrees accurately`(
            longitude: Double,
            expected: ZodiacSign
        ) {
            assertEquals(expected, ZodiacSign.fromLongitude(longitude))
        }

        @Test
        fun `property check - ZodiacSign covers 0 to 360 degrees continuously without gaps`() {
            assertEquals(12, ZodiacSign.entries.size)
            ZodiacSign.entries.forEachIndexed { index, sign ->
                assertEquals(index + 1, sign.number)
                assertEquals(index * 30.0, sign.startDegree, 1e-9)
                assertEquals((index + 1) * 30.0, sign.endDegree, 1e-9)
                assertEquals(sign, ZodiacSign.fromLongitude(sign.startDegree + 15.0))
                assertTrue(sign.getLocalizedName(Language.ENGLISH).isNotBlank())
                assertTrue(sign.getLocalizedName(Language.NEPALI).isNotBlank())
            }
        }

        @Test
        fun `property check - Nakshatra fromLongitude covers all 27 nakshatras and 108 padas`() {
            assertEquals(27, Nakshatra.entries.size)
            val padaSpan = 360.0 / 108.0
            for (index in 0 until 108) {
                val midpoint = (index + 0.5) * padaSpan
                val (nakshatra, pada) = Nakshatra.fromLongitude(midpoint)
                assertEquals(index / 4 + 1, nakshatra.number)
                assertEquals(index % 4 + 1, pada)
                assertTrue(nakshatra.getLocalizedName(Language.ENGLISH).isNotBlank())
                assertTrue(nakshatra.getLocalizedName(Language.NEPALI).isNotBlank())
            }
            // Wrapping boundaries
            val (wrapNeg, padaNeg) = Nakshatra.fromLongitude(-0.01)
            assertEquals(Nakshatra.REVATI, wrapNeg)
            assertEquals(4, padaNeg)

            val (wrapPos, padaPos) = Nakshatra.fromLongitude(360.01)
            assertEquals(Nakshatra.ASHWINI, wrapPos)
            assertEquals(1, padaPos)
        }
    }

    @Nested
    @DisplayName("Planet, BirthData, CalculationSettings, and HouseSystem")
    inner class ModelValueTests {

        @ParameterizedTest
        @EnumSource(Planet::class)
        fun `every planet has localized name and abbreviation`(planet: Planet) {
            assertTrue(planet.getLocalizedName(Language.ENGLISH).isNotBlank())
            assertTrue(planet.getLocalizedName(Language.NEPALI).isNotBlank())
            assertTrue(planet.getLocalizedAbbr(Language.ENGLISH).isNotBlank())
            assertTrue(planet.getLocalizedAbbr(Language.NEPALI).isNotBlank())
        }

        @Test
        fun `planet groupings and shadow planet flags are accurate`() {
            assertEquals(9, Planet.MAIN_PLANETS.size)
            assertEquals(12, Planet.ALL_PLANETS.size)
            assertEquals(3, Planet.OUTER_PLANETS.size)
            assertTrue(Planet.RAHU.isShadowPlanet)
            assertTrue(Planet.KETU.isShadowPlanet)
            assertTrue(Planet.TRUE_NODE.isShadowPlanet)
            assertFalse(Planet.SUN.isShadowPlanet)
            assertFalse(Planet.JUPITER.isShadowPlanet)
        }

        @ParameterizedTest
        @ValueSource(doubles = [-90.1, 90.1, 180.0])
        fun `BirthData rejects out-of-range latitudes`(invalidLat: Double) {
            assertThrows(IllegalArgumentException::class.java) {
                BirthData(
                    name = "Test",
                    dateTime = LocalDateTime.of(2000, 1, 1, 12, 0),
                    latitude = invalidLat,
                    longitude = 85.324,
                    timezone = "Asia/Kathmandu",
                    location = "Kathmandu"
                )
            }
        }

        @ParameterizedTest
        @ValueSource(doubles = [-180.1, 180.1, 360.0])
        fun `BirthData rejects out-of-range longitudes`(invalidLon: Double) {
            assertThrows(IllegalArgumentException::class.java) {
                BirthData(
                    name = "Test",
                    dateTime = LocalDateTime.of(2000, 1, 1, 12, 0),
                    latitude = 27.7172,
                    longitude = invalidLon,
                    timezone = "Asia/Kathmandu",
                    location = "Kathmandu"
                )
            }
        }

        @Test
        fun `Gender, HouseSystem, Ayanamsa, and CalculationSettings behave as expected`() {
            assertEquals(Gender.MALE, Gender.fromString("male"))
            assertEquals(Gender.FEMALE, Gender.fromString("FEMALE"))
            assertEquals(Gender.OTHER, Gender.fromString(null))
            assertEquals(Gender.OTHER, Gender.fromString("unknown"))
            Gender.entries.forEach {
                assertTrue(it.getLocalizedName(Language.ENGLISH).isNotBlank())
                assertTrue(it.getLocalizedName(Language.NEPALI).isNotBlank())
            }

            HouseSystem.entries.forEach {
                assertTrue(it.displayName.isNotBlank())
                assertTrue(it.getLocalizedName(Language.ENGLISH).isNotBlank())
                assertTrue(it.getLocalizedName(Language.NEPALI).isNotBlank())
            }

            Ayanamsa.entries.forEach { ayanamsa ->
                assertEquals(ayanamsa, Ayanamsa.fromSwissEphId(ayanamsa.swissEphId))
            }
            assertEquals(Ayanamsa.LAHIRI, Ayanamsa.fromSwissEphId(99999))

            val defaults = CalculationSettings()
            assertEquals(NodeType.MEAN, defaults.nodeType)
            assertEquals(Ayanamsa.LAHIRI, defaults.ayanamsa)
            assertEquals(HouseSystem.WHOLE_SIGN, defaults.houseSystem)
        }
    }

    @Nested
    @DisplayName("PlanetPosition, VedicChart, and ChartUtils")
    inner class ChartModelTests {

        private fun sampleChart(
            name: String = "Kathmandu Native",
            ayanamsaName: String = "Lahiri"
        ): VedicChart {
            val birthData = BirthData(
                name = name,
                dateTime = LocalDateTime.of(1995, 6, 15, 10, 30),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                location = "Kathmandu, Nepal",
                gender = Gender.MALE
            )
            val sun = PlanetPosition(
                planet = Planet.SUN,
                longitude = 60.5,
                latitude = 0.0,
                distance = 1.015,
                speed = 0.95,
                sign = ZodiacSign.GEMINI,
                degree = 0.0,
                minutes = 30.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.MRIGASHIRA,
                nakshatraPada = 3,
                house = 11
            )
            val saturn = PlanetPosition(
                planet = Planet.SATURN,
                longitude = 330.25,
                latitude = -1.5,
                distance = 9.5,
                speed = -0.04,
                sign = ZodiacSign.PISCES,
                degree = 0.0,
                minutes = 15.0,
                seconds = 0.0,
                isRetrograde = true,
                nakshatra = Nakshatra.PURVA_BHADRAPADA,
                nakshatraPada = 4,
                house = 8
            )
            return VedicChart(
                birthData = birthData,
                julianDay = 2449883.70,
                ayanamsa = 23.79,
                ayanamsaName = ayanamsaName,
                ascendant = 125.0,
                midheaven = 35.0,
                planetPositions = listOf(sun, saturn),
                houseCusps = List(12) { (120.0 + it * 30.0) % 360.0 },
                houseSystem = HouseSystem.WHOLE_SIGN
            )
        }

        @Test
        fun `PlanetPosition formats degrees in English and Nepali with retrograde indicator`() {
            val chart = sampleChart()
            val sun = chart.planetPositions[0]
            val saturn = chart.planetPositions[1]

            assertEquals("0° 30' 0\"", sun.formattedDegree)
            assertEquals(11, sun.houseTransit)
            assertTrue(sun.toFormattedString(Language.ENGLISH).contains("Ge"))
            assertTrue(saturn.toFormattedString(Language.ENGLISH).contains("Pi"))
            assertTrue(saturn.toFormattedString(Language.NEPALI).isNotBlank())
            assertTrue(sun.toLLMString(Language.ENGLISH).contains("Gemini"))
            assertTrue(saturn.toLLMString(Language.ENGLISH).contains("Pisces"))
            assertTrue(saturn.toLLMString(Language.NEPALI).isNotBlank())
        }

        @Test
        fun `VedicChart groups planets by house and exports plain text in both languages`() {
            val chart = sampleChart()
            assertEquals(1, chart.planetsByHouse[11]?.size)
            assertEquals(1, chart.planetsByHouse[8]?.size)

            val enText = chart.toPlainText(Language.ENGLISH)
            val neText = chart.toPlainText(Language.NEPALI)
            assertTrue(enText.contains("Kathmandu Native"))
            assertTrue(enText.contains("Lahiri"))
            assertTrue(neText.contains("Kathmandu Native"))
        }

        @Test
        fun `ChartUtils generates deterministic keys, short IDs, and matches charts`() {
            val chart1 = sampleChart()
            val chart2 = sampleChart()
            val chart3 = sampleChart(ayanamsaName = "Raman")

            assertEquals(ChartUtils.generateChartKey(chart1), ChartUtils.generateChartKey(chart2))
            assertNotEquals(ChartUtils.generateChartKey(chart1), ChartUtils.generateChartKey(chart3))
            assertTrue(ChartUtils.chartsMatch(chart1, chart2))
            assertFalse(ChartUtils.chartsMatch(chart1, chart3))
            assertTrue(ChartUtils.chartsMatch(null, null))
            assertFalse(ChartUtils.chartsMatch(chart1, null))
            assertEquals("Kathmand_1995-06-15", ChartUtils.generateShortId(chart1))
        }
    }

    @Nested
    @DisplayName("LifeArea and MatchmakingModels classifications")
    inner class MatchmakingAndLifeAreaTests {

        @Test
        fun `LifeArea provides localized names in English and Nepali`() {
            LifeArea.entries.forEach { area ->
                assertTrue(area.getLocalizedName(Language.ENGLISH).isNotBlank())
                assertTrue(area.getLocalizedName(Language.NEPALI).isNotBlank())
            }
        }

        @Test
        fun `Varna and Vashya map every ZodiacSign cleanly`() {
            ZodiacSign.entries.forEach { sign ->
                val varna = Varna.fromZodiacSign(sign)
                assertTrue(varna.displayName.isNotBlank())
                assertTrue(varna.getLocalizedName(Language.ENGLISH).isNotBlank())
                assertTrue(varna.getLocalizedName(Language.NEPALI).isNotBlank())

                val vashya = Vashya.fromZodiacSign(sign)
                assertTrue(vashya.displayName.isNotBlank())
                assertTrue(vashya.getLocalizedName(Language.ENGLISH).isNotBlank())
                assertTrue(vashya.getLocalizedName(Language.NEPALI).isNotBlank())
            }
            assertTrue(Vashya.controlPairs.isNotEmpty())
            assertTrue(Vashya.enemyPairs.isNotEmpty())
        }

        @Test
        fun `Gana, Yoni, and Nadi map every Nakshatra cleanly`() {
            Nakshatra.entries.forEach { nakshatra ->
                val gana = Gana.fromNakshatra(nakshatra)
                assertTrue(gana.getLocalizedName(Language.ENGLISH).isNotBlank())
                val yoni = Yoni.fromNakshatra(nakshatra)
                assertTrue(yoni.animalKey.en.isNotBlank())
                val nadi = Nadi.fromNakshatra(nakshatra)
                assertTrue(nadi.getLocalizedName(Language.ENGLISH).isNotBlank())
            }
        }
    }
}
