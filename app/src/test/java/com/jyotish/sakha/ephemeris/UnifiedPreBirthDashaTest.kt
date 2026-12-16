package com.jyotish.sakha.ephemeris

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.preferences.DashaYearBasis
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaCalculator
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Proxy
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

class UnifiedPreBirthDashaTest {

    private lateinit var originalBasis: DashaUtils.DashaYearBasis

    @Before
    fun setUp() {
        originalBasis = DashaUtils.getDefaultYearBasis()
        DashaUtils.setDefaultYearBasis(DashaUtils.DashaYearBasis.JULIAN_365_25)
    }

    @After
    fun tearDown() {
        DashaUtils.setDefaultYearBasis(originalBasis)
    }

    private fun buildChart(
        birthDateTime: LocalDateTime,
        moonLongitude: Double,
        ascendant: Double = 15.0,
        timezone: String = "UTC"
    ): VedicChart {
        val longitudes = mapOf(
            Planet.SUN to 60.0,
            Planet.MOON to moonLongitude,
            Planet.MARS to 120.0,
            Planet.MERCURY to 75.0,
            Planet.JUPITER to 210.0,
            Planet.VENUS to 45.0,
            Planet.SATURN to 300.0,
            Planet.RAHU to 150.0,
            Planet.KETU to 330.0
        )
        val positions = longitudes.map { (planet, lon) ->
            val sign = ZodiacSign.fromLongitude(lon)
            val (nakshatra, pada) = Nakshatra.fromLongitude(lon)
            val degInSign = lon % 30.0
            val house = ((sign.ordinal - ZodiacSign.fromLongitude(ascendant).ordinal + 12) % 12) + 1
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = 1.0,
                sign = sign,
                degree = degInSign,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = nakshatra,
                nakshatraPada = pada,
                house = house
            )
        }
        val houseCusps = (0 until 12).map { (ascendant + it * 30.0) % 360.0 }
        return VedicChart(
            birthData = BirthData(
                name = "Test Native",
                dateTime = birthDateTime,
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = timezone,
                location = "Kathmandu"
            ),
            julianDay = 2449883.9375,
            ayanamsa = 23.79,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = positions,
            houseCusps = houseCusps,
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }

    // ------------------------------------------------------------------
    // AC1: 50%-elapsed opening Mahadasha shows active mid-cycle Antardasha
    // ------------------------------------------------------------------

    @Test
    fun vimshottari_50PercentElapsed_firstVisibleAntardashaIsMidCycleLord() {
        // Bharani spans 13.3333..26.6667 -> 20.0 deg is exact 50% elapsed of Venus (20y)
        // Elapsed = 10.0y. Venus Antardashas: Venus(3.333) + Sun(1.0) + Moon(1.667) + Mars(1.167) = 7.167y;
        // Rahu spans 7.167..10.167y -> Rahu is active at birth!
        val birth = LocalDateTime.of(1995, 6, 15, 10, 30, 0)
        val chart = buildChart(birth, moonLongitude = 20.0)

        val timeline = DashaCalculator.calculateDashaTimeline(chart)
        val firstMd = timeline.mahadashas.first()

        assertEquals(Planet.VENUS, firstMd.planet)
        assertEquals(birth, firstMd.startDate)
        assertTrue(firstMd.antardashas.isNotEmpty())
        assertEquals(Planet.RAHU, firstMd.antardashas.first().planet)
        assertNotEquals(firstMd.planet, firstMd.antardashas.first().planet)
        assertEquals(birth, firstMd.antardashas.first().startDate)
        assertEquals(firstMd.endDate, firstMd.antardashas.last().endDate)

        // All visible antardashas must end strictly after birth and be contiguous
        firstMd.antardashas.forEach { ad ->
            assertTrue(ad.endDate.isAfter(birth))
        }
        for (i in 0 until firstMd.antardashas.lastIndex) {
            assertEquals(firstMd.antardashas[i].endDate, firstMd.antardashas[i + 1].startDate)
        }
    }

    @Test
    fun ashtottari_50PercentElapsed_firstVisibleAntardashaIsMidCycleLord() {
        // Ardra (idx 5) starts Sun (4 naks: idx 5,6,7,8). Midpoint of Sun's 4-nak span is exact start of idx 7 (Pushya = 93.3333 deg).
        // Sun full = 6y; 50% elapsed = 3.0y.
        // Ashtottari Antardashas of Sun (108y cycle):
        // Sun(6/108*6=0.333), Moon(15/108*6=0.833 -> 1.167), Mars(8/108*6=0.444 -> 1.611),
        // Mercury(17/108*6=0.944 -> 2.556), Saturn(10/108*6=0.556 -> 3.111) -> Saturn is active at birth!
        val birth = LocalDateTime.of(1995, 6, 15, 10, 30, 0)
        val chart = buildChart(birth, moonLongitude = 7.0 * (360.0 / 27.0))

        val result = AshtottariDashaCalculator.calculateAshtottariDasha(chart)
        val firstMd = result.mahadashas.first()
        val antardashas = AshtottariDashaCalculator.calculateAntardashas(firstMd, birth)

        assertEquals(Planet.SUN, firstMd.planet)
        assertEquals(birth, firstMd.startDate)
        assertTrue(antardashas.isNotEmpty())
        assertEquals(Planet.SATURN, antardashas.first().antardashaLord)
        assertNotEquals(firstMd.planet, antardashas.first().antardashaLord)
        assertEquals(birth, antardashas.first().startDate)
        assertEquals(firstMd.endDate, antardashas.last().endDate)
    }

    @Test
    fun yogini_50PercentElapsed_firstVisibleAntardashaIsMidCycleLord() {
        // Bharani (ordinal 1 -> 1-based 2): getStartingYogini -> index (2 + 3) % 8 = 5 -> ULKA (6y).
        // 20.0 deg is exact 50% elapsed of Bharani -> 3.0y elapsed of 6y.
        // Ulka ADs (36y cycle): Ulka(6/36*6=1.0), Siddha(7/36*6=1.167 -> 2.167),
        // Sankata(8/36*6=1.333 -> 3.500) -> Sankata is active at birth!
        val birth = LocalDateTime.of(1995, 6, 15, 10, 30, 0)
        val chart = buildChart(birth, moonLongitude = 20.0)

        val result = YoginiDashaCalculator.calculateYoginiDasha(chart)
        val firstMd = result.mahadashas.first()

        assertEquals(YoginiDashaCalculator.Yogini.ULKA, firstMd.yogini)
        assertEquals(birth.toLocalDate(), firstMd.startDate)
        assertTrue(firstMd.antardashas.isNotEmpty())
        assertNotEquals(firstMd.yogini, firstMd.antardashas.first().yogini)
        assertEquals(YoginiDashaCalculator.Yogini.SANKATA, firstMd.antardashas.first().yogini)
        assertEquals(birth.toLocalDate(), firstMd.antardashas.first().startDate)
        assertEquals(firstMd.endDate, firstMd.antardashas.last().endDate)
    }

    @Test
    fun kalachakra_midSignElapsed_firstVisibleAntardashaIsMidCycleSign() {
        // Ashwini Pada 1 (0..3.3333 deg), sequence 0: Aries(7), Taurus(16), Gemini(9), Cancer(21)... total 100y.
        // At progressInPada = 0.035 -> elapsedYearsInSequence = 3.5y -> 50% of Aries (7y).
        val padaSize = 360.0 / 108.0
        val moonLon = padaSize * 0.035
        val birth = LocalDateTime.of(1995, 6, 15, 10, 30, 0)
        val chart = buildChart(birth, moonLongitude = moonLon)

        val result = KalachakraDashaCalculator.calculateKalachakraDasha(chart)
        val firstMd = result.mahadashas.first()

        assertEquals(ZodiacSign.ARIES, firstMd.sign)
        assertEquals(birth.toLocalDate(), firstMd.startDate)
        assertTrue(firstMd.antardashas.isNotEmpty())
        assertNotEquals(firstMd.sign, firstMd.antardashas.first().sign)
        assertEquals(birth.toLocalDate(), firstMd.antardashas.first().startDate)
        assertEquals(firstMd.endDate, firstMd.antardashas.last().endDate)
    }

    // ------------------------------------------------------------------
    // AC2: Every Ashtottari Pratyantardasha sequence ends on exact antardasha.endDate
    // ------------------------------------------------------------------

    @Test
    fun ashtottari_pratyantardashas_haveZeroGapAcrossAllAntardashas() {
        val birth = LocalDateTime.of(1995, 6, 15, 10, 30, 0)
        val chart = buildChart(birth, moonLongitude = 100.0)

        for (basis in DashaUtils.DashaYearBasis.entries) {
            DashaUtils.setDefaultYearBasis(basis)
            val result = AshtottariDashaCalculator.calculateAshtottariDasha(chart)
            for (md in result.mahadashas.take(8)) {
                val antardashas = AshtottariDashaCalculator.calculateAntardashas(md, birth)
                assertEquals(md.endDate, antardashas.last().endDate)
                for (ad in antardashas) {
                    val pds = AshtottariDashaCalculator.calculatePratyantardashas(ad)
                    assertEquals("Expected 8 PDs for ${ad.antardashaLord} under $basis", 8, pds.size)
                    assertEquals(ad.startDate, pds.first().startDate)
                    assertEquals(
                        "PD sequence must end on exact antardasha.endDate under $basis",
                        ad.endDate,
                        pds.last().endDate
                    )
                    for (i in 0 until pds.lastIndex) {
                        assertEquals(pds[i].endDate, pds[i + 1].startDate)
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // AC3: Shoola Antardasha sequence ends on exact mahadasha.endDate under all bases
    // ------------------------------------------------------------------

    @Test
    fun shoola_antardashas_haveZeroGapUnderAllYearBases() {
        // Choose a birth date 20 years ago so a current Mahadasha is guaranteed to exist
        val birth = LocalDateTime.now().minusYears(20).withNano(0)
        val chart = buildChart(birth, moonLongitude = 45.0)

        for (basis in DashaUtils.DashaYearBasis.entries) {
            DashaUtils.setDefaultYearBasis(basis)
            val result = ShoolaDashaCalculator.calculateShoolaDasha(chart)
            assertNotNull("Shoola result should not be null under $basis", result)
            val currentMd = result!!.currentMahadasha
            assertNotNull("Current Shoola Mahadasha should exist under $basis", currentMd)
            assertEquals(12, result.antardashas.size)
            assertEquals(currentMd!!.startDate, result.antardashas.first().startDate)
            assertEquals(
                "Shoola antardashas must end on exact mahadasha.endDate under $basis",
                currentMd.endDate,
                result.antardashas.last().endDate
            )
            for (i in 0 until result.antardashas.lastIndex) {
                assertEquals(result.antardashas[i].endDate, result.antardashas[i + 1].startDate)
            }
        }
    }

    // ------------------------------------------------------------------
    // AC4: Kalachakra birth Mahadashas never produce endDate < birthDate
    // ------------------------------------------------------------------

    @Test
    fun kalachakra_birthMahadasha_neverEndsBeforeBirthDateUnderAnyYearBasis() {
        // Ashwini Pada 1, Cancer is 21y (indices: Aries 7, Taurus 16, Gemini 9, Cancer 21 -> 32..53 of 100y).
        // Test 52.95/100 (99.76% through the 21-year Cancer sign) which previously triggered endDate < birthDate under SAVANA_360!
        val padaSize = 360.0 / 108.0
        val moonLon = padaSize * 0.5295
        val birth = LocalDateTime.of(1995, 6, 15, 10, 30, 0)
        val chart = buildChart(birth, moonLongitude = moonLon)

        for (basis in DashaUtils.DashaYearBasis.entries) {
            DashaUtils.setDefaultYearBasis(basis)
            val result = KalachakraDashaCalculator.calculateKalachakraDasha(chart)
            assertTrue(result.mahadashas.isNotEmpty())
            val firstMd = result.mahadashas.first()
            assertFalse(
                "Kalachakra birth Mahadasha endDate (${firstMd.endDate}) must not be before birthDate (${birth.toLocalDate()}) under $basis",
                firstMd.endDate.isBefore(birth.toLocalDate())
            )
            assertFalse(firstMd.startDate.isBefore(birth.toLocalDate()))
        }
    }

    // ------------------------------------------------------------------
    // AC5: Fresh install defaults to JULIAN_365_25 & matches AstroWeb at age 30 within 1s
    // ------------------------------------------------------------------

    @Test
    fun vimshottari_defaultJulian36525_matchesAstroWebAtAge30WithinOneSecond() {
        // Reference values computed by AstroWeb/js/astro/dasha_engine.js for:
        // birth = 1995-06-15T10:30:00Z, moonLon = 20.0 (Bharani 50% elapsed)
        // MD 0 Venus: end = 2005-06-14T22:30:00Z
        // MD 3 Mars (active at age 30 = 2025-06-15T10:30:00Z):
        //   start = 2021-06-14T22:30:00Z, end = 2028-06-14T16:30:00Z
        //   Active AD Mercury: start = 2024-12-14T07:30:00Z, end = 2025-12-11T12:27:00Z (JS: 12:26:59.999Z)
        val birth = LocalDateTime.of(1995, 6, 15, 10, 30, 0)
        val age30 = LocalDateTime.of(2025, 6, 15, 10, 30, 0)
        val chart = buildChart(birth, moonLongitude = 20.0)

        assertEquals(DashaUtils.DashaYearBasis.JULIAN_365_25, DashaUtils.getDefaultYearBasis())

        val timeline = DashaCalculator.calculateDashaTimeline(chart)
        val periodAt30 = timeline.getDashaAtDate(age30)

        val expectedMdStart = LocalDateTime.of(2021, 6, 14, 22, 30, 0)
        val expectedMdEnd = LocalDateTime.of(2028, 6, 14, 16, 30, 0)
        val expectedAdStart = LocalDateTime.of(2024, 12, 14, 7, 30, 0)
        val expectedAdEnd = LocalDateTime.of(2025, 12, 11, 12, 27, 0)

        assertEquals(Planet.MARS, periodAt30.mahadasha?.planet)
        assertEquals(Planet.MERCURY, periodAt30.antardasha?.planet)
        assertTrue(abs(ChronoUnit.SECONDS.between(expectedMdStart, periodAt30.mahadasha!!.startDate)) <= 1L)
        assertTrue(abs(ChronoUnit.SECONDS.between(expectedMdEnd, periodAt30.mahadasha!!.endDate)) <= 1L)
        assertTrue(abs(ChronoUnit.SECONDS.between(expectedAdStart, periodAt30.antardasha!!.startDate)) <= 1L)
        assertTrue(abs(ChronoUnit.SECONDS.between(expectedAdEnd, periodAt30.antardasha!!.endDate)) <= 1L)
    }

    // ------------------------------------------------------------------
    // AC5 & AC6: Settings default to JULIAN_365_25 on fresh install,
    //            preserve persisted SAVANA_360 on upgrade
    // ------------------------------------------------------------------

    @Test
    fun astrologySettingsManager_freshInstallDefaultsToJulian_andPreservesSavedSavana() {
        val freshPrefs = InMemorySharedPreferences()
        val freshContext = fakeContext(mapOf("jyotishsakha_astrology_settings" to freshPrefs))
        val freshManager = AstrologySettingsManager(freshContext)

        assertEquals(DashaYearBasis.JULIAN_365_25, freshManager.dashaYearBasis.value)
        assertEquals(DashaUtils.DashaYearBasis.JULIAN_365_25, DashaUtils.getDefaultYearBasis())

        val upgradedPrefs = InMemorySharedPreferences(
            mutableMapOf("dasha_year_basis" to DashaYearBasis.SAVANA_360.name)
        )
        val upgradedContext = fakeContext(mapOf("jyotishsakha_astrology_settings" to upgradedPrefs))
        val upgradedManager = AstrologySettingsManager(upgradedContext)

        assertEquals(DashaYearBasis.SAVANA_360, upgradedManager.dashaYearBasis.value)
        assertEquals(DashaUtils.DashaYearBasis.SAVANA_360, DashaUtils.getDefaultYearBasis())
    }

    private fun fakeContext(prefsByName: Map<String, SharedPreferences>): Context {
        return object : ContextWrapper(null) {
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences {
                return prefsByName[name] ?: InMemorySharedPreferences()
            }
        }
    }

    private class InMemorySharedPreferences(
        private val data: MutableMap<String, Any?> = mutableMapOf()
    ) : SharedPreferences {
        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        override fun edit(): SharedPreferences.Editor {
            val pending = mutableMapOf<String, Any?>()
            return Proxy.newProxyInstance(
                SharedPreferences.Editor::class.java.classLoader,
                arrayOf(SharedPreferences.Editor::class.java)
            ) { proxy, method, args ->
                when (method.name) {
                    "putString" -> {
                        pending[args[0] as String] = args[1]
                        proxy
                    }
                    "apply" -> {
                        data.putAll(pending)
                        null
                    }
                    "commit" -> {
                        data.putAll(pending)
                        true
                    }
                    else -> proxy
                }
            } as SharedPreferences.Editor
        }
    }
}
