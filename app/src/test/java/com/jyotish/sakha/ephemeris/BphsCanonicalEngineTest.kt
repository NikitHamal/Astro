package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import kotlin.math.abs

class BphsCanonicalEngineTest {

    @Before
    fun setUp() {
        // Bypass Android LruCache in pure JVM unit tests by calling DivisionalChartCalculator directly
        ShadbalaCalculator.divisionalChartProvider = { chart, type ->
            when (type) {
                DivisionalChartType.D1_RASHI -> DivisionalChartCalculator.calculateRashi(chart)
                DivisionalChartType.D2_HORA -> DivisionalChartCalculator.calculateHora(chart)
                DivisionalChartType.D3_DREKKANA -> DivisionalChartCalculator.calculateDrekkana(chart)
                DivisionalChartType.D7_SAPTAMSA -> DivisionalChartCalculator.calculateSaptamsa(chart)
                DivisionalChartType.D9_NAVAMSA -> DivisionalChartCalculator.calculateNavamsa(chart)
                DivisionalChartType.D12_DWADASAMSA -> DivisionalChartCalculator.calculateDwadasamsa(chart)
                DivisionalChartType.D30_TRIMSAMSA -> DivisionalChartCalculator.calculateTrimsamsa(chart)
                else -> DivisionalChartCalculator.calculateRashi(chart)
            }
        }
        // Deterministic sunrise/sunset (6 AM - 6 PM on JD 2460000.0)
        ShadbalaCalculator.sunriseSunsetProvider = { _, _, _, _ ->
            Pair(2460000.25, 2460000.75)
        }
    }

    @After
    fun tearDown() {
        ShadbalaCalculator.divisionalChartProvider = DivisionalChartCalculator::calculateDivisionalChart
        ShadbalaCalculator.sunriseSunsetProvider = null
    }

    private fun makePosition(
        planet: Planet,
        longitude: Double,
        house: Int? = null,
        speed: Double = 1.0,
        isRetrograde: Boolean = false
    ): PlanetPosition {
        val norm = ((longitude % 360.0) + 360.0) % 360.0
        val sign = ZodiacSign.fromLongitude(norm)
        val degInSign = norm % 30.0
        val deg = degInSign.toInt().toDouble()
        val min = ((degInSign - deg) * 60.0).toInt().toDouble()
        val sec = ((((degInSign - deg) * 60.0) - min) * 60.0)
        val computedHouse = house ?: sign.number
        return PlanetPosition(
            planet = planet,
            longitude = norm,
            latitude = 0.0,
            distance = 1.0,
            speed = speed,
            sign = sign,
            degree = deg,
            minutes = min,
            seconds = sec,
            isRetrograde = isRetrograde,
            nakshatra = Nakshatra.ASHWINI,
            nakshatraPada = 1,
            house = computedHouse
        )
    }

    private fun makeChart(
        positions: List<PlanetPosition>,
        ascendant: Double = 15.0,
        ayanamsa: Double = 24.0,
        julianDay: Double = 2460000.5,
        dateTime: LocalDateTime = LocalDateTime.of(2025, 1, 15, 12, 0)
    ): VedicChart {
        val birthData = BirthData(
            name = "BPHS Test",
            dateTime = dateTime,
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "UTC",
            location = "Kathmandu"
        )
        return VedicChart(
            id = 1L,
            birthData = birthData,
            julianDay = julianDay,
            ayanamsa = ayanamsa,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = positions,
            houseCusps = (0 until 12).map { (ascendant + it * 30.0) % 360.0 },
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    // =========================================================================
    // 1. DIVISIONAL CHARTS & SHODASHVARGA PARITY (Requirements 1 & 2)
    // =========================================================================

    @Test
    fun vargaD30Odd25To30MapsToLibraAndEvenSignBoundariesMatchBphs() {
        // Odd sign (Aries = 0..30): 0-5 Aries, 5-10 Aquarius, 10-18 Sagittarius, 18-25 Gemini, 25-30 Libra
        assertEquals(ZodiacSign.ARIES, DivisionalChartCalculator.calculateVargaSign(2.0, DivisionalChartType.D30_TRIMSAMSA))
        assertEquals(ZodiacSign.AQUARIUS, DivisionalChartCalculator.calculateVargaSign(7.5, DivisionalChartType.D30_TRIMSAMSA))
        assertEquals(ZodiacSign.SAGITTARIUS, DivisionalChartCalculator.calculateVargaSign(14.0, DivisionalChartType.D30_TRIMSAMSA))
        assertEquals(ZodiacSign.GEMINI, DivisionalChartCalculator.calculateVargaSign(21.0, DivisionalChartType.D30_TRIMSAMSA))
        assertEquals(ZodiacSign.LIBRA, DivisionalChartCalculator.calculateVargaSign(27.5, DivisionalChartType.D30_TRIMSAMSA))

        // Even sign (Taurus = 30..60): 0-5 Taurus, 5-12 Virgo, 12-20 Pisces, 20-25 Capricorn, 25-30 Scorpio
        assertEquals(ZodiacSign.TAURUS, DivisionalChartCalculator.calculateVargaSign(32.0, DivisionalChartType.D30_TRIMSAMSA))
        assertEquals(ZodiacSign.VIRGO, DivisionalChartCalculator.calculateVargaSign(38.0, DivisionalChartType.D30_TRIMSAMSA))
        assertEquals(ZodiacSign.PISCES, DivisionalChartCalculator.calculateVargaSign(45.0, DivisionalChartType.D30_TRIMSAMSA))
        assertEquals(ZodiacSign.CAPRICORN, DivisionalChartCalculator.calculateVargaSign(52.0, DivisionalChartType.D30_TRIMSAMSA))
        assertEquals(ZodiacSign.SCORPIO, DivisionalChartCalculator.calculateVargaSign(57.5, DivisionalChartType.D30_TRIMSAMSA))
    }

    @Test
    fun vargaD60StartsFromNatalSignForBothOddAndEvenSigns() {
        // Aries (odd, idx 0) at 0.25° -> part 0 -> Aries
        assertEquals(ZodiacSign.ARIES, DivisionalChartCalculator.calculateVargaSign(0.25, DivisionalChartType.D60_SHASHTIAMSA))
        // Taurus (even, idx 1) at 0.25° (lon 30.25°) -> part 0 -> Taurus (NOT Scorpio!)
        assertEquals(ZodiacSign.TAURUS, DivisionalChartCalculator.calculateVargaSign(30.25, DivisionalChartType.D60_SHASHTIAMSA))
        // Cancer (even, idx 3) at 1.25° (lon 91.25°) -> part 2 -> (3 + 2) % 12 = Virgo (idx 5)
        assertEquals(ZodiacSign.VIRGO, DivisionalChartCalculator.calculateVargaSign(91.25, DivisionalChartType.D60_SHASHTIAMSA))
    }

    @Test
    fun vargaD5D8D81D108D144MatchAstroWebVargaPrecision() {
        // D-5 odd (Aries): [Aries, Aquarius, Sagittarius, Gemini, Libra]
        val expectedD5Odd = listOf(ZodiacSign.ARIES, ZodiacSign.AQUARIUS, ZodiacSign.SAGITTARIUS, ZodiacSign.GEMINI, ZodiacSign.LIBRA)
        expectedD5Odd.forEachIndexed { part, expected ->
            val lon = part * 6.0 + 3.0
            assertEquals("D5 odd part $part", expected, DivisionalChartCalculator.calculateVargaSign(lon, DivisionalChartType.D5_PANCHAMSA))
        }
        // D-5 even (Taurus): [Taurus, Virgo, Pisces, Capricorn, Scorpio]
        val expectedD5Even = listOf(ZodiacSign.TAURUS, ZodiacSign.VIRGO, ZodiacSign.PISCES, ZodiacSign.CAPRICORN, ZodiacSign.SCORPIO)
        expectedD5Even.forEachIndexed { part, expected ->
            val lon = 30.0 + part * 6.0 + 3.0
            assertEquals("D5 even part $part", expected, DivisionalChartCalculator.calculateVargaSign(lon, DivisionalChartType.D5_PANCHAMSA))
        }

        // D-8 modality starts: Movable -> Aries(0), Fixed -> Sagittarius(8), Dual -> Leo(4)
        assertEquals(ZodiacSign.ARIES, DivisionalChartCalculator.calculateVargaSign(1.0, DivisionalChartType.D8_ASHTAMSA))
        assertEquals(ZodiacSign.SAGITTARIUS, DivisionalChartCalculator.calculateVargaSign(31.0, DivisionalChartType.D8_ASHTAMSA))
        assertEquals(ZodiacSign.LEO, DivisionalChartCalculator.calculateVargaSign(61.0, DivisionalChartType.D8_ASHTAMSA))
        assertEquals(ZodiacSign.ARIES, DivisionalChartCalculator.calculateVargaSign(91.0, DivisionalChartType.D8_ASHTAMSA)) // Cancer is Movable

        // D-81 = D9(D9), D-108 = D9(D12), D-144 = D12(D12)
        val sampleLongitudes = listOf(5.2, 47.8, 123.45, 215.7, 342.9)
        for (lon in sampleLongitudes) {
            val d9 = DivisionalChartCalculator.calculateVargaLongitude(lon, DivisionalChartType.D9_NAVAMSA)
            val d12 = DivisionalChartCalculator.calculateVargaLongitude(lon, DivisionalChartType.D12_DWADASAMSA)

            assertEquals(
                DivisionalChartCalculator.calculateVargaSign(d9, DivisionalChartType.D9_NAVAMSA),
                DivisionalChartCalculator.calculateVargaSign(lon, DivisionalChartType.D81_NAVNAVAMSA)
            )
            assertEquals(
                DivisionalChartCalculator.calculateVargaSign(d12, DivisionalChartType.D9_NAVAMSA),
                DivisionalChartCalculator.calculateVargaSign(lon, DivisionalChartType.D108_ASHTOTTARSHAMSA)
            )
            assertEquals(
                DivisionalChartCalculator.calculateVargaSign(d12, DivisionalChartType.D12_DWADASAMSA),
                DivisionalChartCalculator.calculateVargaSign(lon, DivisionalChartType.D144_DWADASH_DWADASHAMSA)
            )
        }
    }

    @Test
    fun shodashvargaCalculatorMatchesDivisionalChartCalculatorForAll16Vargas() {
        val chart = makeChart(
            positions = listOf(
                makePosition(Planet.SUN, 27.5),     // Aries 27.5° (D30 odd 25-30 -> Libra)
                makePosition(Planet.MOON, 33.2),    // Taurus 3.2° (even sign)
                makePosition(Planet.MARS, 118.4),   // Cancer 28.4° (water/even)
                makePosition(Planet.MERCURY, 167.0),// Virgo 17°
                makePosition(Planet.JUPITER, 215.6),// Scorpio 5.6°
                makePosition(Planet.VENUS, 289.1),  // Capricorn 19.1°
                makePosition(Planet.SATURN, 355.9)  // Pisces 25.9°
            ),
            ascendant = 57.5
        )

        val shodashvarga = ShodashvargaCalculator.analyzeShodashvarga(chart)
        val mapping = mapOf(
            ShodashvargaCalculator.VargaType.D1_RASHI to DivisionalChartType.D1_RASHI,
            ShodashvargaCalculator.VargaType.D2_HORA to DivisionalChartType.D2_HORA,
            ShodashvargaCalculator.VargaType.D3_DREKKANA to DivisionalChartType.D3_DREKKANA,
            ShodashvargaCalculator.VargaType.D4_CHATURTHAMSHA to DivisionalChartType.D4_CHATURTHAMSA,
            ShodashvargaCalculator.VargaType.D7_SAPTAMSHA to DivisionalChartType.D7_SAPTAMSA,
            ShodashvargaCalculator.VargaType.D9_NAVAMSA to DivisionalChartType.D9_NAVAMSA,
            ShodashvargaCalculator.VargaType.D10_DASHAMSHA to DivisionalChartType.D10_DASAMSA,
            ShodashvargaCalculator.VargaType.D12_DWADASHAMSHA to DivisionalChartType.D12_DWADASAMSA,
            ShodashvargaCalculator.VargaType.D16_SHODASHAMSHA to DivisionalChartType.D16_SHODASAMSA,
            ShodashvargaCalculator.VargaType.D20_VIMSHAMSHA to DivisionalChartType.D20_VIMSAMSA,
            ShodashvargaCalculator.VargaType.D24_CHATURVIMSHAMSHA to DivisionalChartType.D24_CHATURVIMSAMSA,
            ShodashvargaCalculator.VargaType.D27_SAPTAVIMSHAMSHA to DivisionalChartType.D27_SAPTAVIMSAMSA,
            ShodashvargaCalculator.VargaType.D30_TRIMSHAMSHA to DivisionalChartType.D30_TRIMSAMSA,
            ShodashvargaCalculator.VargaType.D40_KHAVEDAMSHA to DivisionalChartType.D40_KHAVEDAMSA,
            ShodashvargaCalculator.VargaType.D45_AKSHAVEDAMSHA to DivisionalChartType.D45_AKSHAVEDAMSA,
            ShodashvargaCalculator.VargaType.D60_SHASHTIAMSHA to DivisionalChartType.D60_SHASHTIAMSA
        )

        for ((vargaType, divType) in mapping) {
            val vargaChart = shodashvarga.vargaCharts[vargaType]!!
            assertEquals(
                "Ascendant mismatch for $vargaType",
                DivisionalChartCalculator.calculateVargaSign(chart.ascendant, divType),
                vargaChart.ascendantSign
            )
            for (pos in chart.planetPositions) {
                assertEquals(
                    "Planet ${pos.planet} mismatch for $vargaType",
                    DivisionalChartCalculator.calculateVargaSign(pos.longitude, divType),
                    vargaChart.planetPositions[pos.planet]
                )
            }
        }
    }

    // =========================================================================
    // 2. SHADBALA, STHANA BALA, DRIG BALA & FRIENDSHIP (Requirements 3 & 4)
    // =========================================================================

    @Test
    fun inclusiveHouseDistanceReturns7ForHouse1ToHouse7InShadbalaAndDrigBala() {
        assertEquals(1, ShadbalaCalculator.calculateHouseDifference(1, 1))
        assertEquals(7, ShadbalaCalculator.calculateHouseDifference(1, 7))
        assertEquals(7, ShadbalaCalculator.calculateHouseDifference(7, 1))
        assertEquals(4, ShadbalaCalculator.calculateHouseDifference(10, 1))
        assertEquals(7, DrigBalaCalculator.calculateHouseDistance(1, 7))
        assertEquals(1, DrigBalaCalculator.calculateHouseDistance(5, 5))
    }

    @Test
    fun pakshaBalaIsContinuousAcross180DegreesAndSunMoonChestaMatchAyanaPaksha() {
        // Shukla Paksha just before Full Moon (elongation = 179°)
        val shuklaChart = makeChart(
            positions = listOf(
                makePosition(Planet.SUN, 0.0, house = 1),
                makePosition(Planet.MOON, 179.0, house = 7),
                makePosition(Planet.MARS, 60.0, house = 3),
                makePosition(Planet.MERCURY, 90.0, house = 4),
                makePosition(Planet.JUPITER, 120.0, house = 5),
                makePosition(Planet.VENUS, 150.0, house = 6),
                makePosition(Planet.SATURN, 240.0, house = 9)
            ),
            ayanamsa = 0.0
        )
        // Krishna Paksha just after Full Moon (elongation = 181°)
        val krishnaChart = makeChart(
            positions = listOf(
                makePosition(Planet.SUN, 0.0, house = 1),
                makePosition(Planet.MOON, 181.0, house = 7),
                makePosition(Planet.MARS, 60.0, house = 3),
                makePosition(Planet.MERCURY, 90.0, house = 4),
                makePosition(Planet.JUPITER, 120.0, house = 5),
                makePosition(Planet.VENUS, 150.0, house = 6),
                makePosition(Planet.SATURN, 240.0, house = 9)
            ),
            ayanamsa = 0.0
        )

        val shukla = ShadbalaCalculator.calculateShadbalaUncached(null, shuklaChart)
        val krishna = ShadbalaCalculator.calculateShadbalaUncached(null, krishnaChart)

        // Benefic (Jupiter) near 60 virupas on BOTH sides of 180 deg (no 60-virupa jump!)
        val jupShukla = shukla.planetaryStrengths[Planet.JUPITER]!!.kalaBala.pakshaBala
        val jupKrishna = krishna.planetaryStrengths[Planet.JUPITER]!!.kalaBala.pakshaBala
        assertEquals(179.0 / 180.0 * 60.0, jupShukla, 1e-6)
        assertEquals(179.0 / 180.0 * 60.0, jupKrishna, 1e-6)
        assertTrue(abs(jupShukla - jupKrishna) < 1e-6)

        // Malefic (Saturn) near 0 virupas on BOTH sides of 180 deg
        val satShukla = shukla.planetaryStrengths[Planet.SATURN]!!.kalaBala.pakshaBala
        val satKrishna = krishna.planetaryStrengths[Planet.SATURN]!!.kalaBala.pakshaBala
        assertEquals(60.0 - 179.0 / 180.0 * 60.0, satShukla, 1e-6)
        assertEquals(satShukla, satKrishna, 1e-6)

        // Sun Chesta Bala == Sun Ayana Bala; Moon Chesta Bala == Moon Paksha Bala
        val sunShadbala = shukla.planetaryStrengths[Planet.SUN]!!
        val moonShadbala = shukla.planetaryStrengths[Planet.MOON]!!
        assertEquals(sunShadbala.kalaBala.ayanaBala, sunShadbala.chestaBala, 1e-9)
        assertEquals(moonShadbala.kalaBala.pakshaBala, moonShadbala.chestaBala, 1e-9)
        assertTrue(sunShadbala.chestaBala > 0.0)
        assertTrue(moonShadbala.chestaBala > 59.0)
    }

    @Test
    fun ayanaBalaPlacesVenusNorthUsesAbsDeclinationForMercuryAndDoublesSun() {
        // Place Sun at 0° tropical (dec = 0° -> base 30 -> doubled = 60)
        // Place Venus at 90° tropical (dec = +23.44° -> Northern -> 60)
        // Place Mercury at 270° tropical (dec = -23.44° -> |dec| -> 60)
        // Place Saturn at 270° tropical (dec = -23.44° -> Southern -> 60)
        val chart = makeChart(
            positions = listOf(
                makePosition(Planet.SUN, 0.0, house = 1),
                makePosition(Planet.MOON, 90.0, house = 4),     // dec +23.44 -> Southern -> 0
                makePosition(Planet.MARS, 90.0, house = 4),     // dec +23.44 -> Northern -> 60
                makePosition(Planet.MERCURY, 270.0, house = 10),// dec -23.44 -> |dec| -> 60
                makePosition(Planet.JUPITER, 90.0, house = 4),  // dec +23.44 -> Northern -> 60
                makePosition(Planet.VENUS, 90.0, house = 4),    // dec +23.44 -> Northern -> 60
                makePosition(Planet.SATURN, 270.0, house = 10)  // dec -23.44 -> Southern -> 60
            ),
            ayanamsa = 0.0
        )

        val result = ShadbalaCalculator.calculateShadbalaUncached(null, chart)
        assertEquals(60.0, result.planetaryStrengths[Planet.SUN]!!.kalaBala.ayanaBala, 1e-6)
        assertEquals(0.0, result.planetaryStrengths[Planet.MOON]!!.kalaBala.ayanaBala, 1e-6)
        assertEquals(60.0, result.planetaryStrengths[Planet.VENUS]!!.kalaBala.ayanaBala, 1e-6)
        assertEquals(60.0, result.planetaryStrengths[Planet.MERCURY]!!.kalaBala.ayanaBala, 1e-6)
        assertEquals(60.0, result.planetaryStrengths[Planet.SATURN]!!.kalaBala.ayanaBala, 1e-6)
    }

    @Test
    fun saptavargaUsesD7NotD60House1IsTempEnemyAndSthanaDrigMatchShadbala() {
        assertTrue(DivisionalChartType.D7_SAPTAMSA in ShadbalaCalculator.SAPTAVARGA_CHART_TYPES)
        assertFalse(DivisionalChartType.D60_SHASHTIAMSA in ShadbalaCalculator.SAPTAVARGA_CHART_TYPES)

        // Sun & Moon conjunct in House 1 (Aries): Natural Friend + Temporary Enemy (house dist 1) = NEUTRAL
        val chart = makeChart(
            positions = listOf(
                makePosition(Planet.SUN, 15.0, house = 1),
                makePosition(Planet.MOON, 18.0, house = 1),
                makePosition(Planet.MARS, 195.0, house = 7), // 7th aspect onto House 1!
                makePosition(Planet.MERCURY, 75.0, house = 3),
                makePosition(Planet.JUPITER, 195.0, house = 7), // 7th aspect onto House 1!
                makePosition(Planet.VENUS, 105.0, house = 4),
                makePosition(Planet.SATURN, 285.0, house = 10) // 10th aspect (10->7 = 10) & 4th? 10->1 = 4 (no), 10->12 = 3 (yes)
            )
        )

        assertEquals(
            VedicAstrologyUtils.PlanetaryRelationship.NEUTRAL,
            VedicAstrologyUtils.getComprehensiveRelationship(Planet.SUN, Planet.MOON, chart)
        )

        val shadbala = ShadbalaCalculator.calculateShadbalaUncached(null, chart)
        val sthanaAnalysis = SthanaBalaCalculator.analyzeSthanaBala(chart)
        val kalaAnalysis = KalaBalaCalculator.analyzeKalaBalaInternal(null, chart)
        val drigAnalysis = DrigBalaCalculator.analyzeDrigBala(chart)

        for (planet in listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN)) {
            val s = shadbala.planetaryStrengths[planet]!!
            val st = sthanaAnalysis.planetarySthanaBala[planet]!!
            val ka = kalaAnalysis.planetaryKalaBala[planet]!!
            val dr = drigAnalysis.planetaryDrigBala[planet]!!

            assertEquals("Sthana total mismatch for $planet", s.sthanaBala.total, st.totalVirupas, 1e-9)
            assertEquals("Saptavargaja mismatch for $planet", s.sthanaBala.saptavargajaBala, st.saptavargajaBala.totalVirupas, 1e-9)
            assertEquals("Uccha mismatch for $planet", s.sthanaBala.ucchaBala, st.ucchaBala.virupas, 1e-9)
            assertEquals("Kala total mismatch for $planet", s.kalaBala.total, ka.totalVirupas, 1e-9)
            assertEquals("Kala Paksha mismatch for $planet", s.kalaBala.pakshaBala, ka.pakshaBala.virupas, 1e-9)
            assertEquals("Kala Ayana mismatch for $planet", s.kalaBala.ayanaBala, ka.ayanaBala.virupas, 1e-9)
            assertEquals("Drig net mismatch for $planet", s.drikBala, dr.netDrigBala, 1e-9)
        }

        // Jupiter in house 7 aspects Sun in house 1 at inclusive house distance 7
        val jupOnSun = drigAnalysis.planetaryDrigBala[Planet.SUN]!!.aspectsReceived.find { it.aspectingPlanet == Planet.JUPITER }
        assertTrue("Jupiter 7th aspect on Sun should be recorded", jupOnSun != null)
        assertEquals(7, jupOnSun!!.houseDistance)
    }

    // =========================================================================
    // 3. ASHTAKAVARGA SHODHANA & KAKSHA (Requirement 5)
    // =========================================================================

    @Test
    fun ashtakavargaRawSavIs337AndShodhanaRunsPerPlanetWithOccupancyAwareEkadhipatya() {
        val chart = makeChart(
            positions = listOf(
                makePosition(Planet.SUN, 15.0, house = 1),       // Aries (occupied)
                makePosition(Planet.MOON, 45.0, house = 2),      // Taurus (occupied)
                makePosition(Planet.MARS, 135.0, house = 5),     // Leo (occupied)
                makePosition(Planet.MERCURY, 165.0, house = 6),  // Virgo (occupied)
                makePosition(Planet.JUPITER, 255.0, house = 9),  // Sagittarius (occupied)
                makePosition(Planet.VENUS, 345.0, house = 12),   // Pisces (occupied)
                makePosition(Planet.SATURN, 15.0, house = 1)     // Aries (occupied)
            ),
            ascendant = 15.0 // Aries
        )
        // Note:
        // Mars pair (Aries=occ, Scorpio=unocc) -> one occupied
        // Venus pair (Taurus=occ, Libra=unocc) -> one occupied
        // Mercury pair (Gemini=unocc, Virgo=occ) -> one occupied
        // Jupiter pair (Sagittarius=occ, Pisces=occ) -> BOTH occupied (no reduction!)
        // Saturn pair (Capricorn=unocc, Aquarius=unocc) -> BOTH unoccupied!

        val analysis = AshtakavargaCalculator.calculateAshtakavarga(chart)
        assertEquals(337, analysis.sarvashtakavarga.totalBindus)

        val perPlanet = AshtakavargaCalculator.calculatePerPlanetShodhana(analysis)
        val shodhana = AshtakavargaCalculator.calculateShodhana(analysis)

        // Verify Jupiter's pair (Sagittarius & Pisces, both occupied) had ZERO Ekadhipatya reduction for every planet
        for (planet in listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN)) {
            assertEquals(
                perPlanet.afterTrikona[planet]!![ZodiacSign.SAGITTARIUS],
                perPlanet.afterEkadhipatya[planet]!![ZodiacSign.SAGITTARIUS]
            )
            assertEquals(
                perPlanet.afterTrikona[planet]!![ZodiacSign.PISCES],
                perPlanet.afterEkadhipatya[planet]!![ZodiacSign.PISCES]
            )
        }

        // Verify SAV Shodhana equals sum of per-planet reduced BAVs
        for (sign in ZodiacSign.entries) {
            val expectedTrikona = perPlanet.afterTrikona.values.sumOf { it[sign] ?: 0 }
            val expectedEka = perPlanet.afterEkadhipatya.values.sumOf { it[sign] ?: 0 }
            assertEquals(expectedTrikona, shodhana.reductions[sign]!!.afterTrikona)
            assertEquals(expectedEka, shodhana.reductions[sign]!!.afterEkadhipatya)
            assertEquals(expectedEka, shodhana.reductions[sign]!!.finalPinda)
        }

        // Verify Kaksha beneficence checks Prastara bindu for the transiting planet in that sign
        for (signIdx in 0 until 12) {
            val sign = ZodiacSign.entries[signIdx]
            var beneficKakshas = 0
            for (k in 0 until 8) {
                val lon = signIdx * 30.0 + k * 3.75 + 1.0
                val kaksha = AshtakavargaCalculator.calculateKakshaPosition(
                    longitude = lon,
                    chart = chart,
                    preCalculatedAnalysis = analysis,
                    transitingPlanet = Planet.SUN
                )
                val expected = analysis.prastarashtakavarga[Planet.SUN]!!.doesContributorGiveBindu(sign, kaksha.kakshaLord)
                assertEquals("Sun Kaksha $k in $sign", expected, kaksha.isBeneficial)
                if (kaksha.isBeneficial) beneficKakshas++
            }
            // Number of beneficial Kakshas in a sign must equal the planet's BAV bindus for that sign!
            assertEquals(analysis.bhinnashtakavarga[Planet.SUN]!!.getBindusForSign(sign), beneficKakshas)
        }
    }

    // =========================================================================
    // 4. ASPECT CALCULATOR & ARGALA (Requirement 6)
    // =========================================================================

    @Test
    fun aspectCalculatorIncludes7thAspectsAndConjunctionsAndPopulates5thHouseSecondaryArgala() {
        val chart = makeChart(
            positions = listOf(
                makePosition(Planet.SUN, 15.0, house = 1),       // Aries (1)
                makePosition(Planet.VENUS, 195.0, house = 7),    // Libra (7) -> 7th benefic aspect on Sun
                makePosition(Planet.MOON, 17.0, house = 1),      // Aries (1) -> conjunction benefic on Sun
                makePosition(Planet.SATURN, 196.0, house = 7),   // Libra (7) -> 7th malefic aspect on Sun
                makePosition(Planet.JUPITER, 135.0, house = 5)   // Leo (5) -> 5th house secondary Argala on Sun!
            )
        )

        val strength = AspectCalculator.calculatePlanetaryStrength(Planet.SUN, chart)
        assertTrue(
            "Venus 7th-house opposition must be in beneficAspects",
            strength.beneficAspects.any { it.aspectingPlanet == Planet.VENUS && it.aspectType == AspectCalculator.AspectType.SEVENTH_HOUSE }
        )
        assertTrue(
            "Moon conjunction must be in beneficAspects",
            strength.beneficAspects.any { it.aspectingPlanet == Planet.MOON && it.aspectType == AspectCalculator.AspectType.CONJUNCTION }
        )
        assertTrue(
            "Saturn 7th-house opposition must be in maleficAspects",
            strength.maleficAspects.any { it.aspectingPlanet == Planet.SATURN && it.aspectType == AspectCalculator.AspectType.SEVENTH_HOUSE }
        )

        val argala = AspectCalculator.calculateArgala(Planet.SUN, chart)
        assertTrue(
            "Jupiter in 5th from Sun must populate secondaryArgalas",
            argala.secondaryArgalas.any { it.planet == Planet.JUPITER && it.houseFrom == 5 }
        )
    }
}
