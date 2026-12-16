package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator
import com.jyotish.sakha.ephemeris.shoola.DashaDirection
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaCalculator
import com.jyotish.sakha.ephemeris.shoola.ShoolaTriMurtiAnalyzer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

class BphsJaiminiDashaConformanceTest {

    private val goldenRoot: JsonObject by lazy {
        val stream = javaClass.classLoader!!.getResourceAsStream("fixtures/dasha_golden_fixtures.json")
            ?: error("Missing fixtures/dasha_golden_fixtures.json on test classpath")
        Json.parseToJsonElement(stream.bufferedReader().use { it.readText() }).jsonObject
    }

    private fun buildChart(
        ascendant: Double,
        planetLongitudes: Map<Planet, Double>,
        birthDateTime: LocalDateTime = LocalDateTime.ofInstant(
            Instant.parse(goldenRoot["birthDateIso"]!!.jsonPrimitive.content),
            ZoneOffset.UTC
        )
    ): VedicChart {
        val ascSign = ZodiacSign.fromLongitude(ascendant)
        val defaults = mutableMapOf(
            Planet.SUN to 10.0,
            Planet.MOON to 95.0,
            Planet.MARS to 165.0,
            Planet.MERCURY to 170.0,
            Planet.JUPITER to 250.0,
            Planet.VENUS to 35.0,
            Planet.SATURN to 280.0,
            Planet.RAHU to 300.0,
            Planet.KETU to 120.0
        )
        defaults.putAll(planetLongitudes)

        val positions = defaults.map { (planet, rawLon) ->
            val lon = ((rawLon % 360.0) + 360.0) % 360.0
            val sign = ZodiacSign.fromLongitude(lon)
            val degInSign = lon % 30.0
            val deg = degInSign.toInt().toDouble()
            val min = ((degInSign - deg) * 60.0).toInt().toDouble()
            val sec = (((degInSign - deg) * 60.0 - min) * 60.0)
            val (nak, pada) = Nakshatra.fromLongitude(lon)
            val house = ((sign.ordinal - ascSign.ordinal + 12) % 12) + 1
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = if (planet == Planet.RAHU || planet == Planet.KETU) -0.05 else 1.0,
                sign = sign,
                degree = deg,
                minutes = min,
                seconds = sec,
                isRetrograde = planet == Planet.RAHU || planet == Planet.KETU,
                nakshatra = nak,
                nakshatraPada = pada,
                house = house
            )
        }

        val cusps = List(12) { idx -> (ascendant + idx * 30.0) % 360.0 }
        return VedicChart(
            birthData = BirthData(
                name = "Conformance Fixture",
                dateTime = birthDateTime,
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "UTC",
                location = "Kathmandu"
            ),
            julianDay = 2448028.770833,
            ayanamsa = 23.72,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = positions,
            houseCusps = cusps,
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    @Test
    fun kalachakra_all108PadasCompleteWithoutException_includingVishakhaJyeshthaMula() {
        val padaSize = 360.0 / 108.0
        for (padaIndex in 0 until 108) {
            val moonLon = padaIndex * padaSize + 0.05
            val chart = buildChart(ascendant = 10.0, planetLongitudes = mapOf(Planet.MOON to moonLon))
            val result = KalachakraDashaCalculator.calculateKalachakraDasha(chart)
            assertTrue("Expected non-empty mahadashas for pada $padaIndex", result.mahadashas.isNotEmpty())
            assertTrue("Expected antardashas for pada $padaIndex", result.mahadashas.first().antardashas.isNotEmpty())
        }
    }

    @Test
    fun kalachakra_matchesSharedGoldenFixturesAndUsesExplicitAntardashaIndex() {
        val cases = goldenRoot["kalachakra"]!!.jsonArray
        for (element in cases) {
            val tc = element.jsonObject
            val id = tc["id"]!!.jsonPrimitive.content
            val moonLon = tc["moonLon"]!!.jsonPrimitive.double
            val expectedGroup = KalachakraDashaCalculator.NakshatraGroup.valueOf(tc["expectedGroup"]!!.jsonPrimitive.content)
            val expectedStart = ZodiacSign.valueOf(tc["expectedStartingSign"]!!.jsonPrimitive.content)
            val expectedDeha = ZodiacSign.valueOf(tc["expectedDeha"]!!.jsonPrimitive.content)
            val expectedJeeva = ZodiacSign.valueOf(tc["expectedJeeva"]!!.jsonPrimitive.content)
            val expectedSeq = tc["expectedSequence"]!!.jsonArray.map { ZodiacSign.valueOf(it.jsonPrimitive.content) }
            val expectedDurations = tc["expectedDurations"]!!.jsonArray.map { it.jsonPrimitive.int }
            val expectedTotal = tc["expectedCycleTotalYears"]!!.jsonPrimitive.int

            val chart = buildChart(ascendant = 10.0, planetLongitudes = mapOf(Planet.MOON to moonLon))
            val result = KalachakraDashaCalculator.calculateKalachakraDasha(chart)

            assertEquals("$id group", expectedGroup, result.nakshatraGroup)
            assertEquals("$id starting sign", expectedStart, result.startingSign)
            assertEquals("$id deha", expectedDeha, result.dehaRashi)
            assertEquals("$id jeeva", expectedJeeva, result.jeevaRashi)

            val first9 = result.mahadashas.take(9)
            assertEquals("$id 9-sign sequence", expectedSeq, first9.map { it.sign })
            assertEquals("$id 9-sign durations", expectedDurations, first9.map { it.durationYears })
            assertEquals("$id cycle total", expectedTotal, first9.sumOf { it.durationYears })

            // Verify explicit sequence index on duplicate-sign sequence (Rohini Pada 2 has LIBRA at indices 1 and 8)
            if (id == "rohini_pada_2_apasavya_duplicate_signs") {
                val secondLibraMd = first9[8]
                assertEquals(ZodiacSign.LIBRA, secondLibraMd.sign)
                // Starting at index 8 (LIBRA) wraps around to index 0 (VIRGO), NOT index 2 (SCORPIO)
                assertEquals(ZodiacSign.LIBRA, secondLibraMd.antardashas[0].sign)
                assertEquals(ZodiacSign.VIRGO, secondLibraMd.antardashas[1].sign)
            }
        }
    }

    @Test
    fun ashtottari_matchesSharedGoldenFixturesAndExcludesHouse1() {
        // Place Lagna in Aries (lord Mars in Virgo = sign 5) and Rahu in Sagittarius (sign 8 -> 4th from Mars, Kendra!)
        val cases = goldenRoot["ashtottari"]!!.jsonArray
        for (element in cases) {
            val tc = element.jsonObject
            val id = tc["id"]!!.jsonPrimitive.content
            val moonLon = tc["moonLon"]!!.jsonPrimitive.double
            val expectedLord = Planet.valueOf(tc["expectedLord"]!!.jsonPrimitive.content)
            val expectedYears = tc["expectedPeriodYears"]!!.jsonPrimitive.int

            val chart = buildChart(
                ascendant = 10.0,
                planetLongitudes = mapOf(
                    Planet.MOON to moonLon,
                    Planet.MARS to 165.0, // Virgo
                    Planet.RAHU to 250.0  // Sagittarius (4th from Virgo -> applicable)
                )
            )
            val standalone = AshtottariDashaCalculator.calculateAshtottariDasha(chart)
            assertEquals("$id standalone lord", expectedLord, standalone.startingLord)
            assertEquals("$id standalone period years", expectedYears.toDouble(), standalone.mahadashas.first().periodYears, 0.001)
            assertEquals("$id 108y cycle", 108.0, standalone.mahadashas.take(8).sumOf { it.periodYears }, 0.001)

            val conditional = ConditionalDashaCalculator.calculateAshtottariDasha(chart)
            assertNotNull("$id conditional should be applicable", conditional)
            assertEquals("$id conditional lord matches standalone", standalone.startingLord, conditional!!.first().planet)
            assertEquals("$id conditional balance matches standalone", standalone.balanceAtBirth, conditional.first().durationYears, 1e-6)
        }

        // House 1 exclusion: Rahu conjunct Lagna lord Mars in Virgo must NOT be applicable
        val conjunctChart = buildChart(
            ascendant = 10.0,
            planetLongitudes = mapOf(
                Planet.MARS to 165.0,
                Planet.RAHU to 170.0
            )
        )
        assertFalse("House 1 (conjunct Lagna lord) must be excluded in AshtottariDashaCalculator",
            AshtottariDashaCalculator.isApplicable(conjunctChart).isApplicable)
        assertFalse("House 1 (conjunct Lagna lord) must be excluded in ConditionalDashaCalculator",
            ConditionalDashaCalculator.shouldApplyAshtottari(conjunctChart))
    }

    @Test
    fun yogini_alignsAll27NakshatrasWithClassicalMod8Table() {
        val entries = YoginiDashaCalculator.Yogini.entries
        for (nak in Nakshatra.entries) {
            val n = nak.ordinal + 1
            val rem = (n + 3) % 8
            val expected = entries[if (rem == 0) 7 else rem - 1]
            assertEquals("Nakshatra $nak (N=$n)", expected, YoginiDashaCalculator.Yogini.getStartingYogini(nak))
        }

        val cases = goldenRoot["yogini"]!!.jsonArray
        for (element in cases) {
            val tc = element.jsonObject
            val id = tc["id"]!!.jsonPrimitive.content
            val moonLon = tc["moonLon"]!!.jsonPrimitive.double
            val expectedYogini = YoginiDashaCalculator.Yogini.valueOf(tc["expectedYogini"]!!.jsonPrimitive.content)
            val expectedYears = tc["expectedYears"]!!.jsonPrimitive.int

            val chart = buildChart(ascendant = 10.0, planetLongitudes = mapOf(Planet.MOON to moonLon))
            val result = YoginiDashaCalculator.calculateYoginiDasha(chart)
            assertEquals("$id starting yogini", expectedYogini, result.startingYogini)
            assertEquals("$id duration years", expectedYears, result.mahadashas.first().durationYears)
        }
    }

    @Test
    fun narayana_matchesSharedGoldenFixturesAndModalityTiebreaker() {
        val cases = goldenRoot["narayana"]!!.jsonArray
        for (element in cases) {
            val tc = element.jsonObject
            val id = tc["id"]!!.jsonPrimitive.content
            val asc = tc["ascendant"]!!.jsonPrimitive.double
            val planets = tc["planets"]!!.jsonObject.map { (k, v) ->
                Planet.valueOf(k) to v.jsonPrimitive.double
            }.toMap()
            val expectedStart = ZodiacSign.valueOf(tc["expectedStartingSign"]!!.jsonPrimitive.content)
            val expectedOrder = tc["expectedFirstCycleOrder"]!!.jsonArray.map { ZodiacSign.valueOf(it.jsonPrimitive.content) }

            val chart = buildChart(ascendant = asc, planetLongitudes = planets)
            val result = NarayanaDashaCalculator.calculateNarayanaDasha(chart)

            assertEquals("$id starting sign", expectedStart, result.startingSign)
            val cycle1 = result.mahadashas.filter { it.cycle == 1 }
            assertEquals("$id cycle 1 order", expectedOrder, cycle1.map { it.sign })

            tc["expectedCycle1Durations"]?.jsonObject?.forEach { (signName, yearsEl) ->
                val sign = ZodiacSign.valueOf(signName)
                assertEquals("$id cycle 1 $sign", yearsEl.jsonPrimitive.int, cycle1.first { it.sign == sign }.durationYears)
            }
            tc["expectedCycle2Durations"]?.jsonObject?.forEach { (signName, yearsEl) ->
                val sign = ZodiacSign.valueOf(signName)
                val cycle2 = result.mahadashas.filter { it.cycle == 2 }
                assertEquals("$id cycle 2 $sign", yearsEl.jsonPrimitive.int, cycle2.first { it.sign == sign }.durationYears)
            }
        }
    }

    @Test
    fun chara_matchesSharedGoldenFixturesAndAlignsDirectionNarrative() {
        val cases = goldenRoot["chara"]!!.jsonArray
        for (element in cases) {
            val tc = element.jsonObject
            val id = tc["id"]!!.jsonPrimitive.content
            val asc = tc["ascendant"]!!.jsonPrimitive.double
            val planets = tc["planets"]!!.jsonObject.map { (k, v) ->
                Planet.valueOf(k) to v.jsonPrimitive.double
            }.toMap()
            val expectedDirection = tc["expectedDirection"]!!.jsonPrimitive.content
            val expectedAqLord = Planet.valueOf(tc["expectedAquariusLord"]!!.jsonPrimitive.content)
            val expectedAqDuration = tc["expectedAquariusDuration"]!!.jsonPrimitive.int

            val chart = buildChart(ascendant = asc, planetLongitudes = planets)
            val result = CharaDashaCalculator.calculateCharaDasha(chart)
            val aq = result.mahadashas.first { it.sign == ZodiacSign.AQUARIUS }

            assertEquals("$id Aquarius lord", expectedAqLord, aq.signLord)
            assertEquals("$id Aquarius duration", expectedAqDuration, aq.durationYears)
            assertTrue("$id overview matches dashaForward", result.interpretation.systemOverview.contains(expectedDirection))
        }

        // Cancer Lagna (even sign) -> 9th house is Pisces (even-footed -> BACKWARD),
        // Taurus Lagna (even sign) -> 9th house is Capricorn (even-footed -> BACKWARD),
        // Leo Lagna (odd sign) -> 9th house is Aries (odd-footed -> FORWARD),
        // Virgo Lagna (even sign) -> 9th house is Taurus (odd-footed -> FORWARD!).
        val virgoChart = buildChart(ascendant = 160.0, planetLongitudes = emptyMap())
        val virgoResult = CharaDashaCalculator.calculateCharaDasha(virgoChart)
        assertEquals(CharaDashaCalculator.CountDirection.FORWARD, virgoResult.countDirection)
        assertTrue(
            "Virgo Lagna (even sign, odd-footed 9th Taurus) narrative must say FORWARD",
            virgoResult.interpretation.systemOverview.contains("FORWARD")
        )
    }

    @Test
    fun shoola_startsFromStrongerOf1stOr7thInDirectOrderAndAppliesJaiminiTriMurti() {
        // Aries Lagna (empty) vs Libra 7th house (2 planets: Sun + Jupiter -> 7th is stronger!)
        // 8th from Lagna = Scorpio (lord Mars), 8th from 7th = Taurus (lord Venus)
        // AK = planet with highest degree in sign -> Mercury at 28° Virgo (8th from Virgo = Aries -> lord Mars)
        val chart = buildChart(
            ascendant = 10.0, // Aries
            planetLongitudes = mapOf(
                Planet.SUN to 190.0,      // Libra (7th)
                Planet.JUPITER to 195.0,  // Libra (7th)
                Planet.MARS to 250.0,     // Sagittarius (odd sign, 3rd from Libra)
                Planet.VENUS to 65.0,     // Gemini (odd sign, 9th from Libra -> visible half!)
                Planet.MERCURY to 178.0,  // Virgo 28° -> Atmakaraka!
                Planet.MOON to 95.0,      // Cancer
                Planet.SATURN to 280.0,   // Capricorn
                Planet.RAHU to 305.0,     // Aquarius
                Planet.KETU to 125.0      // Leo
            )
        )

        val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)
        assertNotNull(result)
        assertEquals(ZodiacSign.LIBRA, result!!.startingSign)
        assertEquals(DashaDirection.DIRECT, result.dashaDirection)
        assertEquals(
            listOf(ZodiacSign.LIBRA, ZodiacSign.SCORPIO, ZodiacSign.SAGITTARIUS, ZodiacSign.CAPRICORN),
            result.mahadashas.take(4).map { it.sign }
        )

        // Classical Tri-Murti checks
        val tm = ShoolaTriMurtiAnalyzer.calculateTriMurti(chart, ZodiacSign.ARIES)
        // Rudra must be either 8th lord from Lagna (Mars) or 2nd lord (Venus)
        assertTrue("Rudra must be Mars or Venus", tm.rudra == Planet.MARS || tm.rudra == Planet.VENUS)
        assertTrue("Secondary Rudra must be the other of Mars/Venus",
            tm.secondaryRudra == (if (tm.rudra == Planet.MARS) Planet.VENUS else Planet.MARS))
        // Maheshwara: AK is Mercury in Virgo -> 8th from Virgo is Aries (lord Mars, in Sagittarius - not exalted/own, no nodes in Vi/Ar)
        assertEquals(Planet.MARS, tm.maheshwara)
        // Brahma: 6th/8th/12th lords from stronger anchor Libra are Pisces(Jupiter), Taurus(Venus), Virgo(Mercury);
        // Venus in Gemini is odd sign & visible half (9th from Libra)
        assertEquals(Planet.VENUS, tm.brahma)
    }

    @Test
    fun drig_startsFrom9thHouseProgressesByRashiDrishtiWithIntegerSignToLordDurations() {
        // Aries Lagna -> 9th house = Sagittarius (Dual, odd-footed -> forward Rashi Drishti: Pi, Ge, Vi)
        val chart = buildChart(
            ascendant = 10.0,
            planetLongitudes = mapOf(
                Planet.JUPITER to 10.0,   // Aries (Sagittarius -> Aries forward = 4 years)
                Planet.SATURN to 280.0,   // Capricorn (own sign -> 12 years)
                Planet.MARS to 165.0,
                Planet.VENUS to 35.0,
                Planet.MERCURY to 170.0,
                Planet.SUN to 15.0,
                Planet.MOON to 95.0,
                Planet.RAHU to 300.0,
                Planet.KETU to 120.0
            )
        )
        val analysis = DrigDashaCalculator.calculateDrigDasha(chart)
        val seq = analysis.drigDashaSequence

        assertEquals(12, seq.size)
        assertEquals("All 12 distinct signs must appear", 12, seq.map { it.sign }.toSet().size)
        assertEquals(
            listOf(ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES, ZodiacSign.GEMINI, ZodiacSign.VIRGO),
            seq.take(4).map { it.sign }
        )
        // Sagittarius (odd-footed) to Jupiter in Aries = 4 years (exact integer, not 9.0 + 0.5*planets)
        assertEquals(4.0, seq[0].durationYears, 0.0001)
        // Every duration must be an integer in 1..12
        for (p in seq) {
            assertEquals("Duration must be integer years", p.durationYears.toInt().toDouble(), p.durationYears, 0.0001)
            assertTrue("Duration must be in 1..12", p.durationYears in 1.0..12.0)
        }

        // Also verify all 12 Lagnas produce 12 distinct signs starting from the 9th house
        for (lagna in ZodiacSign.entries) {
            val c = buildChart(ascendant = lagna.ordinal * 30.0 + 5.0, planetLongitudes = emptyMap())
            val s = DrigDashaCalculator.calculateDrigDasha(c).drigDashaSequence.map { it.sign }
            assertEquals("Lagna $lagna must start at 9th house", ZodiacSign.entries[(lagna.ordinal + 8) % 12], s.first())
            assertEquals("Lagna $lagna must cover all 12 signs", 12, s.toSet().size)
        }
    }

    @Test
    fun sudarshana_comparesActiveSignAndReachesStronglyChallenging() {
        // Distinct signs for Lagna (Aries), Moon (Cancer), Sun (Libra) -> activeSign differs across all 3 chakras!
        val distinctChart = buildChart(
            ascendant = 10.0, // Aries
            planetLongitudes = mapOf(
                Planet.MOON to 100.0,   // Cancer
                Planet.SUN to 190.0,    // Libra
                // Stack malefics in Aries (Sun/Mars/Saturn/Rahu/Ketu -> maleficCount > beneficCount + 1)
                Planet.MARS to 12.0,
                Planet.SATURN to 14.0,
                Planet.RAHU to 16.0,
                Planet.KETU to 196.0,
                Planet.JUPITER to 250.0,
                Planet.VENUS to 280.0,
                Planet.MERCURY to 310.0
            )
        )
        val distinctResult = SudarshanaChakraDashaCalculator.calculateSudarshanaChakra(
            distinctChart,
            targetAge = 1,
            language = Language.ENGLISH
        )
        assertEquals(
            InfluenceNature.STRONGLY_CHALLENGING,
            distinctResult.lagnaChakra.planetaryInfluences.nature
        )
        assertFalse(
            "Distinct activeSigns across Lagna/Moon/Sun must not report same-sign theme for Aries",
            distinctResult.synthesis.commonThemes.any { it.contains("Aries", ignoreCase = true) }
        )

        // Same activeSign for Lagna and Moon (both Aries) -> MUST report common theme for Aries
        val sharedSignChart = buildChart(
            ascendant = 10.0,
            planetLongitudes = mapOf(
                Planet.MOON to 15.0,  // Aries (same as Lagna!)
                Planet.SUN to 190.0   // Libra
            )
        )
        val sharedResult = SudarshanaChakraDashaCalculator.calculateSudarshanaChakra(
            sharedSignChart,
            targetAge = 1,
            language = Language.ENGLISH
        )
        assertTrue(
            "Shared activeSign (Aries) across Lagna and Moon must appear in commonThemes",
            sharedResult.synthesis.commonThemes.any { it.contains("Aries", ignoreCase = true) }
        )
    }
}
