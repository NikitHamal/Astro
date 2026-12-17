package com.jyotish.sakha.ephemeris.varshaphala

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import swisseph.SweConst
import swisseph.SwissEph
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class VarshaphalaTajikaRulesTest {

    private fun pos(
        lon: Double,
        ascLon: Double = 0.0,
        speed: Double = 1.0
    ): SolarReturnPlanetPosition {
        val normLon = VarshaphalaHelpers.normalizeAngle(lon)
        val sign = VarshaphalaHelpers.getZodiacSignFromLongitude(normLon)
        val house = VarshaphalaHelpers.calculateWholeSignHouse(normLon, ascLon)
        val (nak, pada) = Nakshatra.fromLongitude(normLon)
        return SolarReturnPlanetPosition(
            longitude = normLon,
            sign = sign,
            house = house,
            degree = normLon % 30.0,
            nakshatra = nak.displayName,
            nakshatraPada = pada,
            isRetrograde = speed < 0,
            speed = speed
        )
    }

    private fun buildChart(
        ascLon: Double,
        planets: Map<Planet, SolarReturnPlanetPosition>,
        isDayBirth: Boolean = true,
        srTime: LocalDateTime = LocalDateTime.of(2025, 5, 15, 12, 0)
    ): SolarReturnChart {
        val normAsc = VarshaphalaHelpers.normalizeAngle(ascLon)
        val ascSign = VarshaphalaHelpers.getZodiacSignFromLongitude(normAsc)
        val moonLon = planets[Planet.MOON]?.longitude ?: 0.0
        val moonSign = VarshaphalaHelpers.getZodiacSignFromLongitude(moonLon)
        val (moonNak, _) = Nakshatra.fromLongitude(moonLon)
        return SolarReturnChart(
            year = srTime.year,
            solarReturnTime = srTime,
            solarReturnTimeUtc = srTime,
            julianDay = 2460811.0,
            planetPositions = planets,
            ascendant = ascSign,
            ascendantDegree = normAsc % 30.0,
            midheaven = VarshaphalaHelpers.normalizeAngle(normAsc + 270.0),
            houseCusps = (0..11).map { VarshaphalaHelpers.normalizeAngle(ascSign.ordinal * 30.0 + it * 30.0) },
            ayanamsa = 24.2,
            isDayBirth = isDayBirth,
            moonSign = moonSign,
            moonNakshatra = moonNak.displayName
        )
    }

    private fun buildNatalChart(natalAscLon: Double): VedicChart {
        return VedicChart(
            birthData = BirthData(
                name = "Test Native",
                dateTime = LocalDateTime.of(1990, 5, 15, 12, 0),
                latitude = 27.7172,
                longitude = 85.324,
                timezone = "Asia/Kathmandu",
                location = "Kathmandu"
            ),
            julianDay = 2448027.0,
            ayanamsa = 23.7,
            ayanamsaName = "Lahiri",
            ascendant = natalAscLon,
            midheaven = VarshaphalaHelpers.normalizeAngle(natalAscLon + 270.0),
            planetPositions = emptyList(),
            houseCusps = emptyList(),
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    @Test
    fun solarReturnChart_preservesExactAscendantDegreeFromAscmc0AndEvaluatesTrueHorizon() {
        val swissEph = SwissEph()
        swissEph.swe_set_sid_mode(VarshaphalaConstants.AYANAMSA_LAHIRI, 0.0, 0.0)
        try {
            val srTime = LocalDateTime.of(2025, 12, 21, 9, 17, 30)
            val lat = 27.7172
            val lon = 85.324
            val tz = "Asia/Kathmandu"

            val chart = SolarReturnCalculator.calculateSolarReturnChart(srTime, lat, lon, tz, 2025, swissEph)

            // Verify against direct Swiss Ephemeris ascmc[0]
            val cusps = DoubleArray(14)
            val ascmc = DoubleArray(10)
            swissEph.swe_houses(chart.julianDay, SweConst.SEFLG_SIDEREAL, lat, lon, 'W'.code, cusps, ascmc)
            val expectedAscLon = VarshaphalaHelpers.normalizeAngle(ascmc[0])
            val expectedDegInSign = expectedAscLon % 30.0

            assertTrue("Expected non-zero ascendantDegree for non-boundary rising degree", chart.ascendantDegree > 0.01)
            assertEquals(expectedDegInSign, chart.ascendantDegree, 1e-6)
            assertEquals(VarshaphalaHelpers.getZodiacSignFromLongitude(expectedAscLon), chart.ascendant)

            // True horizon check: Sun at 5° Aries with Asc at 20° Aries is above eastern horizon (day),
            // while Sun at 25° Aries with Asc at 20° Aries is below eastern horizon (night).
            assertTrue(VarshaphalaHelpers.isDayChart(5.0, 20.0))
            assertFalse(VarshaphalaHelpers.isDayChart(25.0, 20.0))
        } finally {
            swissEph.swe_close()
        }
    }

    @Test
    fun sahamCalculator_passesSanjayRathNightPunyaWrapAroundAndDistinct18Formulas() {
        // Sanjay Rath worked night example: Sun=3s 21d 04m, Moon=10s 19d 57m, Asc=11s 13d 39m -> Punya = 4s 14d 46m
        val sunLon = 3 * 30.0 + 21.0 + 4.0 / 60.0
        val moonLon = 10 * 30.0 + 19.0 + 57.0 / 60.0
        val ascLon = 11 * 30.0 + 13.0 + 39.0 / 60.0
        val expectedPunya = 4 * 30.0 + 14.0 + 46.0 / 60.0

        val nightChart = buildChart(
            ascLon = ascLon,
            isDayBirth = false,
            planets = mapOf(
                Planet.SUN to pos(sunLon, ascLon),
                Planet.MOON to pos(moonLon, ascLon),
                Planet.MARS to pos(20.0, ascLon),
                Planet.MERCURY to pos(90.0, ascLon),
                Planet.JUPITER to pos(50.0, ascLon),
                Planet.VENUS to pos(130.0, ascLon),
                Planet.SATURN to pos(300.0, ascLon)
            )
        )
        val nightSahams = SahamCalculator.calculateSahams(nightChart, Language.ENGLISH).associateBy { it.type }
        assertEquals(expectedPunya, nightSahams.getValue(SahamType.PUNYA).longitude, 0.05)

        // Wrap-around +30° correction when Asc lies outside forward arc Sun -> Moon (day chart)
        val outsideArc = SahamCalculator.calculateSahamLongitude(60.0, 10.0, 200.0, isDayBirth = true)
        assertEquals(280.0, outsideArc, 1e-6)
        // Inside forward arc Sun -> Moon: no +30° correction
        val insideArc = SahamCalculator.calculateSahamLongitude(60.0, 10.0, 30.0, isDayBirth = true)
        assertEquals(80.0, insideArc, 1e-6)

        // Day/night invariance for Bhratri, Roga, Mrityu
        val dayChart = buildChart(
            ascLon = 15.0,
            isDayBirth = true,
            planets = mapOf(
                Planet.SUN to pos(100.0, 15.0),
                Planet.MOON to pos(200.0, 15.0),
                Planet.MARS to pos(20.0, 15.0),
                Planet.MERCURY to pos(90.0, 15.0),
                Planet.JUPITER to pos(50.0, 15.0),
                Planet.VENUS to pos(130.0, 15.0),
                Planet.SATURN to pos(300.0, 15.0)
            )
        )
        val daySahams = SahamCalculator.calculateSahams(dayChart, Language.ENGLISH).associateBy { it.type }
        val sameNightSahams = SahamCalculator.calculateSahams(dayChart.copy(isDayBirth = false), Language.ENGLISH).associateBy { it.type }
        assertEquals(daySahams.getValue(SahamType.BHRATRI).longitude, sameNightSahams.getValue(SahamType.BHRATRI).longitude, 1e-6)
        assertEquals(daySahams.getValue(SahamType.ROGA).longitude, sameNightSahams.getValue(SahamType.ROGA).longitude, 1e-6)
        assertEquals(daySahams.getValue(SahamType.MRITYU).longitude, sameNightSahams.getValue(SahamType.MRITYU).longitude, 1e-6)

        // All 18 Sahams must be present with distinct formulas
        assertEquals(18, daySahams.size)
        val uniqueFormulas = daySahams.values.map { it.formula }.toSet()
        assertEquals(18, uniqueFormulas.size)
    }

    @Test
    fun panchaVargiyaBala_computesClassicalWeightsScaledTo20() {
        val ascLon = 0.0
        val chart = buildChart(
            ascLon = ascLon,
            planets = mapOf(
                Planet.SUN to pos(10.0, ascLon),      // Exact exaltation (Aries 10°): Uchcha = 20.0
                Planet.MOON to pos(33.0, ascLon),     // Exact exaltation (Taurus 3°): Uchcha = 20.0
                Planet.MARS to pos(298.0, ascLon),    // Exact exaltation (Capricorn 28°): Uchcha = 20.0
                Planet.MERCURY to pos(165.0, ascLon), // Virgo 15°: Own sign (Kshetra = 30.0) & Exalted (Uchcha = 20.0)
                Planet.JUPITER to pos(95.0, ascLon),  // Cancer 5°: Uchcha = 20.0
                Planet.VENUS to pos(357.0, ascLon),   // Pisces 27°: Uchcha = 20.0
                Planet.SATURN to pos(200.0, ascLon)   // Libra 20°: Uchcha = 20.0
            )
        )

        val allBalas = PanchaVargiyaBalaCalculator.calculateAllPanchaVargiyaBalas(chart, Language.ENGLISH)
        assertEquals(7, allBalas.size)

        val merc = allBalas.first { it.planet == Planet.MERCURY }
        assertEquals(30.0, merc.kshetra, 1e-6)
        assertEquals(20.0, merc.uchcha, 1e-6)
        assertEquals((merc.kshetra + merc.uchcha + merc.hadda + merc.dreshkana + merc.navamsha) / 4.0, merc.total, 1e-6)

        allBalas.forEach { bala ->
            assertTrue("${bala.planet} kshetra in 0..30", bala.kshetra in 0.0..30.0)
            assertTrue("${bala.planet} uchcha in 0..20", bala.uchcha in 0.0..20.0)
            assertTrue("${bala.planet} hadda in 0..15", bala.hadda in 0.0..15.0)
            assertTrue("${bala.planet} dreshkana in 0..10", bala.dreshkana in 0.0..10.0)
            assertTrue("${bala.planet} navamsha in 0..5", bala.navamsha in 0.0..5.0)
            assertTrue("${bala.planet} total in 0..20", bala.total in 0.0..20.0)
        }
    }

    @Test
    fun triRashiAndVarshesha_follow5PanchadhikariAndLagnaAspectEligibility() {
        // Verify all 12 signs for Tri-Rashi Pati (day and night)
        val expectedTriRashi = listOf(
            ZodiacSign.ARIES to (Planet.SUN to Planet.JUPITER),
            ZodiacSign.TAURUS to (Planet.VENUS to Planet.MOON),
            ZodiacSign.GEMINI to (Planet.SATURN to Planet.MERCURY),
            ZodiacSign.CANCER to (Planet.VENUS to Planet.MARS),
            ZodiacSign.LEO to (Planet.JUPITER to Planet.SUN),
            ZodiacSign.VIRGO to (Planet.MOON to Planet.VENUS),
            ZodiacSign.LIBRA to (Planet.MERCURY to Planet.SATURN),
            ZodiacSign.SCORPIO to (Planet.MARS to Planet.VENUS),
            ZodiacSign.SAGITTARIUS to (Planet.SATURN to Planet.SATURN),
            ZodiacSign.CAPRICORN to (Planet.MARS to Planet.MARS),
            ZodiacSign.AQUARIUS to (Planet.JUPITER to Planet.JUPITER),
            ZodiacSign.PISCES to (Planet.MOON to Planet.MOON)
        )
        for ((sign, pair) in expectedTriRashi) {
            assertEquals(pair.first, VarshaphalaHelpers.getTriRashiLord(sign, true))
            assertEquals(pair.second, VarshaphalaHelpers.getTriRashiLord(sign, false))
        }

        // Varshesha selection: only Lagna-aspecting candidates among the 5 Panchadhikaris are eligible
        val varshaAscLon = 190.0 // Libra: Varsha Lagnesha = Venus, Tri-Rashi (Day) = Mercury
        val natalChart = buildNatalChart(10.0) // Aries: Janma Lagnesha = Mars
        val srChart = buildChart(
            ascLon = varshaAscLon,
            isDayBirth = true,
            planets = mapOf(
                Planet.SUN to pos(10.0, varshaAscLon),     // Aries -> Din-Ratri Pati (Day) = Mars
                Planet.MOON to pos(33.0, varshaAscLon),    // Taurus (8th from Libra -> no aspect)
                Planet.MARS to pos(165.0, varshaAscLon),   // Virgo (12th from Libra -> no aspect)
                Planet.MERCURY to pos(165.0, varshaAscLon),// Virgo (12th from Libra -> no aspect)
                Planet.JUPITER to pos(95.0, varshaAscLon), // Cancer (10th from Libra -> aspects Lagna!)
                Planet.VENUS to pos(177.0, varshaAscLon),  // Virgo (12th from Libra -> no aspect)
                Planet.SATURN to pos(200.0, varshaAscLon)  // Libra (1st -> not a candidate)
            )
        )
        val muntha = MunthaResult(
            longitude = 250.0, sign = ZodiacSign.SAGITTARIUS, house = 3, degree = 10.0,
            lord = Planet.JUPITER, lordHouse = 10, lordStrength = "Exalted",
            interpretation = "", themes = emptyList()
        )
        val candidates = VarshaphalaEvaluator.getPanchadhikari(srChart, muntha, natalChart)
        assertEquals(setOf(Planet.MARS, Planet.VENUS, Planet.JUPITER, Planet.MERCURY), candidates.toSet())

        val balas = PanchaVargiyaBalaCalculator.calculateAllPanchaVargiyaBalas(srChart, Language.ENGLISH)
        val yearLord = VarshaphalaEvaluator.determineYearLord(srChart, muntha, natalChart, balas)
        assertEquals(Planet.JUPITER, yearLord)
    }

    @Test
    fun tajikaAspectAnalyzer_usesDeeptamshaOrbsAndAngleAwareApplication() {
        val ascLon = 0.0

        // 1. Exact 0-degree conjunction -> orb 0.00
        val exactConjChart = buildChart(
            ascLon = ascLon,
            planets = mapOf(
                Planet.SUN to pos(45.0, ascLon, speed = 1.0),
                Planet.JUPITER to pos(45.0, ascLon, speed = 0.1)
            )
        )
        val conjAspects = TajikaAspectAnalyzer.calculateTajikaAspects(exactConjChart, Language.ENGLISH)
        val sunJup = conjAspects.find { it.planet1 == Planet.SUN && it.planet2 == Planet.JUPITER && it.aspectAngle == 0 }
        assertNotNull(sunJup)
        assertEquals(0.0, sunJup!!.orb, 1e-6)

        // 2. Applying 90-degree square -> ITHASALA
        val sqChart = buildChart(
            ascLon = ascLon,
            planets = mapOf(
                Planet.MOON to pos(95.0, ascLon, speed = 13.0),
                Planet.SATURN to pos(10.0, ascLon, speed = 0.05)
            )
        )
        val sqAspect = TajikaAspectAnalyzer.calculateTajikaAspects(sqChart, Language.ENGLISH)
            .find { it.planet1 == Planet.MOON && it.planet2 == Planet.SATURN && it.aspectAngle == 90 }
        assertNotNull(sqAspect)
        assertEquals(5.0, sqAspect!!.orb, 1e-6)
        assertTrue(sqAspect.isApplying)
        assertEquals(TajikaAspectType.ITHASALA, sqAspect.type)

        // 3. Separating 180-degree opposition -> EASARAPHA
        val oppChart = buildChart(
            ascLon = ascLon,
            planets = mapOf(
                Planet.MOON to pos(195.0, ascLon, speed = 13.0),
                Planet.SATURN to pos(10.0, ascLon, speed = 0.05)
            )
        )
        val oppAspect = TajikaAspectAnalyzer.calculateTajikaAspects(oppChart, Language.ENGLISH)
            .find { it.planet1 == Planet.MOON && it.planet2 == Planet.SATURN && it.aspectAngle == 180 }
        assertNotNull(oppAspect)
        assertEquals(5.0, oppAspect!!.orb, 1e-6)
        assertFalse(oppAspect.isApplying)
        assertEquals(TajikaAspectType.EASARAPHA, oppAspect.type)

        // 4. Deeptamsha mean orb check: Mercury (7) & Venus (7) -> maxOrb = 7.0°, so 8.0° apart must NOT aspect
        val outOfOrbChart = buildChart(
            ascLon = ascLon,
            planets = mapOf(
                Planet.MERCURY to pos(10.0, ascLon, speed = 1.4),
                Planet.VENUS to pos(18.0, ascLon, speed = 1.1)
            )
        )
        val mercVen = TajikaAspectAnalyzer.calculateTajikaAspects(outOfOrbChart, Language.ENGLISH)
            .find { it.planet1 == Planet.MERCURY && it.planet2 == Planet.VENUS }
        assertNull(mercVen)

        // 5. Direct angle-aware application checks across 0, 60, 90, 120, 180
        assertTrue(TajikaAspectAnalyzer.determineTajikaApplication(5.0, 10.0, 12.0, 0.1, 0))
        assertFalse(TajikaAspectAnalyzer.determineTajikaApplication(15.0, 10.0, 12.0, 0.1, 0))
        assertTrue(TajikaAspectAnalyzer.determineTajikaApplication(65.0, 10.0, 12.0, 0.1, 60))
        assertFalse(TajikaAspectAnalyzer.determineTajikaApplication(75.0, 10.0, 12.0, 0.1, 60))
        assertTrue(TajikaAspectAnalyzer.determineTajikaApplication(95.0, 10.0, 12.0, 0.1, 90))
        assertFalse(TajikaAspectAnalyzer.determineTajikaApplication(105.0, 10.0, 12.0, 0.1, 90))
        assertTrue(TajikaAspectAnalyzer.determineTajikaApplication(125.0, 10.0, 12.0, 0.1, 120))
        assertFalse(TajikaAspectAnalyzer.determineTajikaApplication(135.0, 10.0, 12.0, 0.1, 120))
        assertTrue(TajikaAspectAnalyzer.determineTajikaApplication(185.0, 10.0, 12.0, 0.1, 180))
        assertFalse(TajikaAspectAnalyzer.determineTajikaApplication(195.0, 10.0, 12.0, 0.1, 180))
    }

    @Test
    fun muddaDashaCalculator_appliesNakshatraBalanceAndProportionalVimshottariDurations() {
        val startDate = LocalDate.of(2025, 5, 15)
        // Moon halfway through Bharani (Venus nakshatra: 13.3333°..26.6667°, midpoint = 20.0°)
        val moonHalfwayBharani = 20.0
        val chart = buildChart(
            ascLon = 0.0,
            planets = mapOf(Planet.MOON to pos(moonHalfwayBharani, 0.0))
        )

        val periods = MuddaDashaCalculator.calculateMuddaDasha(
            chart = chart,
            startDate = startDate,
            language = Language.ENGLISH,
            asOf = startDate
        )

        // Starting lord is Venus with 50% balance (~30.4 days), plus 8 full planets, plus 50% Venus remainder
        assertEquals(10, periods.size)
        assertEquals(Planet.VENUS, periods.first().planet)
        assertEquals(Planet.VENUS, periods.last().planet)
        assertEquals(startDate, periods.first().startDate)

        // Total days spans exact solar return year (365 days for SIDEREAL_YEAR_DAYS = 365.256363)
        val totalDays = periods.sumOf { it.days }
        assertEquals(365, totalDays)
        assertEquals(365L, ChronoUnit.DAYS.between(periods.first().startDate, periods.last().endDate) + 1)

        // First Venus balance period should be ~half of Venus's full ~60.88 days (~30 days)
        assertTrue("Expected ~30 days balance for halfway Bharani Moon, got ${periods.first().days}", periods.first().days in 29..32)

        // Check proportionality of antardashas in a full long Mahadasha (Saturn = ~57.8 days)
        val saturnPeriod = periods.first { it.planet == Planet.SATURN }
        assertEquals(9, saturnPeriod.subPeriods.size)
        val venusAd = saturnPeriod.subPeriods.first { it.planet == Planet.VENUS }
        val sunAd = saturnPeriod.subPeriods.first { it.planet == Planet.SUN }
        // Venus (20/120) must be ~3.33x Sun (6/120), NOT equal 9-way split!
        assertTrue("Venus AD (${venusAd.days}d) should be significantly longer than Sun AD (${sunAd.days}d)", venusAd.days >= sunAd.days * 2)
        assertEquals(saturnPeriod.days, saturnPeriod.subPeriods.sumOf { it.days })
    }
}
