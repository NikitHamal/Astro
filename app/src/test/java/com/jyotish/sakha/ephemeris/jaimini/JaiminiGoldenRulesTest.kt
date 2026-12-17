package com.jyotish.sakha.ephemeris.jaimini

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.ArudhaPadaCalculator
import com.jyotish.sakha.ephemeris.CharaDashaCalculator
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class JaiminiGoldenRulesTest {

    @Serializable
    private data class GoldenFixture(
        val schemaVersion: Int,
        val description: String,
        val charaKarakas: List<CharaKarakaCase>,
        val dualLordshipArudhaPadas: List<DualLordshipArudhaCase>
    )

    @Serializable
    private data class CharaKarakaCase(
        val id: String,
        val planets: Map<String, Double>,
        val expected7: Map<String, String>,
        val expected8: Map<String, String>
    )

    @Serializable
    private data class DualLordshipArudhaCase(
        val id: String,
        val lagnaSignIdx: Int,
        val houseNumber: Int,
        val houseSignIdx: Int,
        val planets: Map<String, Double>,
        val expectedLord: String,
        val expectedArudhaSignIdx: Int
    )

    private val json = Json { ignoreUnknownKeys = true }

    private fun loadFixture(): GoldenFixture {
        val stream = javaClass.classLoader?.getResourceAsStream("fixtures/jaimini_special_lagnas_golden.json")
            ?: error("Missing fixtures/jaimini_special_lagnas_golden.json on test classpath")
        val content = stream.bufferedReader().use { it.readText() }
        return json.decodeFromString<GoldenFixture>(content)
    }

    private fun planetFromName(name: String): Planet = when (name) {
        "Sun" -> Planet.SUN
        "Moon" -> Planet.MOON
        "Mars" -> Planet.MARS
        "Mercury" -> Planet.MERCURY
        "Jupiter" -> Planet.JUPITER
        "Venus" -> Planet.VENUS
        "Saturn" -> Planet.SATURN
        "Rahu" -> Planet.RAHU
        "Ketu" -> Planet.KETU
        else -> error("Unsupported planet name in fixture: $name")
    }

    private fun karakaTypeFromKey(key: String): JaiminiKarakaCalculator.KarakaType = when (key) {
        "AK" -> JaiminiKarakaCalculator.KarakaType.ATMAKARAKA
        "AmK" -> JaiminiKarakaCalculator.KarakaType.AMATYAKARAKA
        "BK" -> JaiminiKarakaCalculator.KarakaType.BHRATRIKARAKA
        "MK" -> JaiminiKarakaCalculator.KarakaType.MATRIKARAKA
        "PiK" -> JaiminiKarakaCalculator.KarakaType.PITRIKARAKA
        "PuK" -> JaiminiKarakaCalculator.KarakaType.PUTRAKARAKA
        "GK" -> JaiminiKarakaCalculator.KarakaType.GNATIKARAKA
        "DK" -> JaiminiKarakaCalculator.KarakaType.DARAKARAKA
        else -> error("Unsupported karaka key in fixture: $key")
    }

    private fun buildChart(lagnaSignIdx: Int, planetLongitudes: Map<String, Double>): VedicChart {
        val ascendantLon = lagnaSignIdx * 30.0 + 15.0
        val positions = planetLongitudes.map { (name, rawLon) ->
            val planet = planetFromName(name)
            val lon = ((rawLon % 360.0) + 360.0) % 360.0
            val sign = ZodiacSign.fromLongitude(lon)
            val degreeInSign = lon % 30.0
            val house = ((sign.ordinal - lagnaSignIdx + 12) % 12) + 1
            val (nakshatra, pada) = Nakshatra.fromLongitude(lon)
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = if (planet == Planet.RAHU || planet == Planet.KETU) -0.05 else 1.0,
                sign = sign,
                degree = degreeInSign,
                minutes = (degreeInSign % 1.0) * 60.0,
                seconds = 0.0,
                isRetrograde = planet == Planet.RAHU || planet == Planet.KETU,
                nakshatra = nakshatra,
                nakshatraPada = pada,
                house = house
            )
        }
        val cusps = (0 until 12).map { ((ascendantLon + it * 30.0) % 360.0) }
        return VedicChart(
            birthData = BirthData(
                name = "Golden Fixture Chart",
                dateTime = LocalDateTime.of(2024, 3, 20, 6, 15),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                location = "Kathmandu"
            ),
            julianDay = 2460389.520833,
            ayanamsa = 24.194149,
            ayanamsaName = "Lahiri",
            ascendant = ascendantLon,
            midheaven = (ascendantLon + 270.0) % 360.0,
            planetPositions = positions,
            houseCusps = cusps,
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    @Test
    fun charaKarakasSevenAndEightSystemsMatchGoldenFixtures() {
        val fixture = loadFixture()

        for (tc in fixture.charaKarakas) {
            val chart = buildChart(lagnaSignIdx = 0, planetLongitudes = tc.planets)

            // 7-Karaka system: [AK, AmK, BK, MK, PK, GK, DK], no PiK
            val analysis7 = JaiminiKarakaCalculator.calculateKarakas(
                chart = chart,
                system = JaiminiKarakaCalculator.KarakaSystem.SEVEN_KARAKA
            )
            assertEquals("${tc.id}: 7-karaka count", 7, analysis7.karakaList.size)
            assertNull("${tc.id}: 7-karaka omits PITRIKARAKA", analysis7.karakas[JaiminiKarakaCalculator.KarakaType.PITRIKARAKA])
            assertEquals(
                "${tc.id}: 7-karaka order",
                JaiminiKarakaCalculator.KarakaType.SEVEN_KARAKA_ORDER,
                analysis7.karakaList.map { it.karakaType }
            )
            assertEquals(
                "${tc.id}: 7-karaka rank 7 is DARAKARAKA",
                JaiminiKarakaCalculator.KarakaType.DARAKARAKA,
                analysis7.karakaList[6].karakaType
            )
            for ((key, expectedPlanetName) in tc.expected7) {
                val expectedPlanet = planetFromName(expectedPlanetName)
                val karakaType = karakaTypeFromKey(key)
                assertEquals(
                    "${tc.id}: 7-karaka $key",
                    expectedPlanet,
                    analysis7.karakas[karakaType]?.planet
                )
            }

            // 8-Karaka system: [AK, AmK, BK, MK, PiK, PK, GK, DK]
            val analysis8 = JaiminiKarakaCalculator.calculateKarakas(
                chart = chart,
                system = JaiminiKarakaCalculator.KarakaSystem.EIGHT_KARAKA
            )
            assertEquals("${tc.id}: 8-karaka count", 8, analysis8.karakaList.size)
            assertEquals(
                "${tc.id}: 8-karaka order",
                JaiminiKarakaCalculator.KarakaType.EIGHT_KARAKA_ORDER,
                analysis8.karakaList.map { it.karakaType }
            )
            assertEquals(
                "${tc.id}: 8-karaka rank 5 is PITRIKARAKA",
                JaiminiKarakaCalculator.KarakaType.PITRIKARAKA,
                analysis8.karakaList[4].karakaType
            )
            assertEquals(
                "${tc.id}: 8-karaka rank 8 is DARAKARAKA",
                JaiminiKarakaCalculator.KarakaType.DARAKARAKA,
                analysis8.karakaList[7].karakaType
            )
            for ((key, expectedPlanetName) in tc.expected8) {
                val expectedPlanet = planetFromName(expectedPlanetName)
                val karakaType = karakaTypeFromKey(key)
                assertEquals(
                    "${tc.id}: 8-karaka $key",
                    expectedPlanet,
                    analysis8.karakas[karakaType]?.planet
                )
            }

            // Parity check against CharaDashaCalculator.calculateCharaKarakas
            val charaDashaKarakas = CharaDashaCalculator.calculateCharaKarakas(chart)
            assertEquals(analysis8.karakas[JaiminiKarakaCalculator.KarakaType.ATMAKARAKA]?.planet, charaDashaKarakas.atmakaraka.planet)
            assertEquals(analysis8.karakas[JaiminiKarakaCalculator.KarakaType.PITRIKARAKA]?.planet, charaDashaKarakas.pitrikaraka.planet)
            assertEquals(analysis8.karakas[JaiminiKarakaCalculator.KarakaType.PUTRAKARAKA]?.planet, charaDashaKarakas.putrakaraka.planet)
            assertEquals(analysis8.karakas[JaiminiKarakaCalculator.KarakaType.DARAKARAKA]?.planet, charaDashaKarakas.darakaraka.planet)
        }
    }

    @Test
    fun dualLordshipAndArudhaPadasMatchGoldenFixturesAndCharaDasha() {
        val fixture = loadFixture()

        for (tc in fixture.dualLordshipArudhaPadas) {
            val chart = buildChart(lagnaSignIdx = tc.lagnaSignIdx, planetLongitudes = tc.planets)
            val houseSign = ZodiacSign.entries[tc.houseSignIdx]
            val expectedLord = planetFromName(tc.expectedLord)
            val expectedArudhaSign = ZodiacSign.entries[tc.expectedArudhaSignIdx]

            // Shared resolver
            val resolvedLord = JaiminiDualLordshipResolver.resolveStrongerLord(houseSign, chart)
            assertEquals("${tc.id}: shared resolver lord", expectedLord, resolvedLord)

            // ArudhaPadaCalculator
            val ascSign = ZodiacSign.entries[tc.lagnaSignIdx]
            val arudhaPada = ArudhaPadaCalculator.calculateArudhaPada(chart, tc.houseNumber, ascSign)
            assertEquals("${tc.id}: ArudhaPadaCalculator houseLord", expectedLord, arudhaPada.houseLord)
            assertEquals("${tc.id}: ArudhaPadaCalculator sign", expectedArudhaSign, arudhaPada.sign)

            // CharaDashaCalculator parity
            val charaDasha = CharaDashaCalculator.calculateCharaDasha(chart, numberOfCycles = 1)
            val matchingMahadasha = charaDasha.mahadashas.find { it.sign == houseSign }
            assertNotNull("${tc.id}: matching CharaDasha mahadasha for $houseSign", matchingMahadasha)
            assertEquals("${tc.id}: CharaDasha signLord matches ArudhaPadaCalculator", expectedLord, matchingMahadasha?.signLord)
        }
    }

    @Test
    fun karakaTypeEnumHasNoSthiraKarakaAndHasEightCanonicalEntries() {
        val names = JaiminiKarakaCalculator.KarakaType.entries.map { it.name }
        assertFalse("STHIRA_KARAKA must not be in Chara KarakaType", "STHIRA_KARAKA" in names)
        assertEquals(8, names.size)
        assertEquals("PITRIKARAKA", JaiminiKarakaCalculator.KarakaType.fromRank(5)?.name)
        assertEquals("DARAKARAKA", JaiminiKarakaCalculator.KarakaType.fromRank(8)?.name)
    }
}
