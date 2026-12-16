package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.KalaBala
import com.jyotish.sakha.ephemeris.KemadrumaYogaCalculator
import com.jyotish.sakha.ephemeris.PlanetaryShadbala
import com.jyotish.sakha.ephemeris.ShadbalaAnalysis
import com.jyotish.sakha.ephemeris.SthanaBala
import com.jyotish.sakha.ephemeris.StrengthRating
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ephemeris.YogaCalculator
import com.jyotish.sakha.ephemeris.jaimini.JaiminiYogaEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class YogaContextAndRulesTest {

    private fun makePlanetPosition(
        planet: Planet,
        longitude: Double,
        ascendant: Double = 10.0,
        overrideHouse: Int? = null,
        isRetrograde: Boolean = false
    ): PlanetPosition {
        val normLon = ((longitude % 360.0) + 360.0) % 360.0
        val sign = ZodiacSign.fromLongitude(normLon)
        val ascSign = ZodiacSign.fromLongitude(ascendant)
        val wholeSignHouse = VedicAstrologyUtils.getHouseFromSigns(sign, ascSign)
        val degInSign = normLon % 30.0
        val deg = degInSign.toInt().toDouble()
        val min = ((degInSign - deg) * 60.0).toInt().toDouble()
        val sec = ((((degInSign - deg) * 60.0) - min) * 60.0)
        val nakshatraIndex = ((normLon / (360.0 / 27.0)).toInt()).coerceIn(0, 26)
        val nakshatra = Nakshatra.entries[nakshatraIndex]
        val pada = (((normLon % (360.0 / 27.0)) / (360.0 / 108.0)).toInt() + 1).coerceIn(1, 4)

        return PlanetPosition(
            planet = planet,
            longitude = normLon,
            latitude = 0.0,
            distance = 1.0,
            speed = if (isRetrograde) -0.5 else 1.0,
            sign = sign,
            degree = deg,
            minutes = min,
            seconds = sec,
            isRetrograde = isRetrograde,
            nakshatra = nakshatra,
            nakshatraPada = pada,
            house = overrideHouse ?: wholeSignHouse
        )
    }

    private fun makeChart(
        id: Long = 1L,
        ascendant: Double = 10.0, // Aries
        houseSystem: HouseSystem = HouseSystem.WHOLE_SIGN,
        longitudes: Map<Planet, Double>,
        houseOverrides: Map<Planet, Int> = emptyMap()
    ): VedicChart {
        val defaults = mapOf(
            Planet.SUN to 15.0,       // Aries (1)
            Planet.MOON to 45.0,      // Taurus (2)
            Planet.MARS to 285.0,     // Capricorn (10)
            Planet.MERCURY to 25.0,   // Aries (1)
            Planet.JUPITER to 105.0,  // Cancer (4)
            Planet.VENUS to 345.0,    // Pisces (12)
            Planet.SATURN to 195.0,   // Libra (7)
            Planet.RAHU to 75.0,      // Gemini (3)
            Planet.KETU to 255.0      // Sagittarius (9)
        )
        val merged = defaults + longitudes
        val positions = merged.map { (planet, lon) ->
            makePlanetPosition(
                planet = planet,
                longitude = lon,
                ascendant = ascendant,
                overrideHouse = houseOverrides[planet]
            )
        }
        val cusps = (0 until 12).map { idx -> (ascendant + idx * 30.0) % 360.0 }
        return VedicChart(
            id = id,
            birthData = BirthData(
                name = "Test Chart $id",
                dateTime = LocalDateTime.of(1995, 6, 15, 10, 30),
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                location = "Kathmandu"
            ),
            julianDay = 2449883.7,
            ayanamsa = 23.8,
            ayanamsaName = "Lahiri",
            ascendant = ascendant,
            midheaven = (ascendant + 270.0) % 360.0,
            planetPositions = positions,
            houseCusps = cusps,
            houseSystem = houseSystem
        )
    }

    private fun makeShadbala(percentage: Double): ShadbalaAnalysis {
        val sthana = SthanaBala(30.0, 30.0, 15.0, 30.0, 15.0)
        val kala = KalaBala(30.0, 30.0, 30.0, 15.0, 15.0, 0.0)
        val strengths = listOf(
            Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
            Planet.JUPITER, Planet.VENUS, Planet.SATURN
        ).associateWith { planet ->
            val required = 6.0
            val totalRupas = required * (percentage / 100.0)
            PlanetaryShadbala(
                planet = planet,
                sthanaBala = sthana,
                digBala = 30.0,
                kalaBala = kala,
                chestaBala = 30.0,
                naisargikaBala = 30.0,
                drikBala = 10.0,
                totalVirupas = totalRupas * 60.0,
                totalRupas = totalRupas,
                requiredRupas = required,
                percentageOfRequired = percentage,
                strengthRating = StrengthRating.fromPercentage(percentage)
            )
        }
        return ShadbalaAnalysis(
            chartId = "test",
            planetaryStrengths = strengths,
            strongestPlanet = Planet.JUPITER,
            weakestPlanet = Planet.SATURN,
            overallStrengthScore = percentage
        )
    }

    @Test
    fun testYogaRegistryDeduplicationAndCategoryBucketing() {
        val chart = makeChart(id = 101L, longitudes = emptyMap())
        val analysis = YogaCalculator.calculateYogas(chart)

        assertTrue("Expected yogas to be detected", analysis.allYogas.isNotEmpty())

        // Verify zero duplicate (normalizedName, sortedPlanets) keys
        val seenKeys = mutableSetOf<String>()
        analysis.allYogas.forEach { yoga ->
            val normalizedName = yoga.name.lowercase().replace(Regex("[^a-z0-9]"), "")
            val planetKey = yoga.planets.map { it.name }.sorted().joinToString(",")
            val key = "$normalizedName|$planetKey"
            assertTrue("Duplicate yoga detected: ${yoga.name} (${yoga.planets})", seenKeys.add(key))
        }

        // Verify zero contradictory isAuspicious pairs for the same normalized yoga name
        val polarityByName = analysis.allYogas.groupBy {
            it.name.lowercase().replace(Regex("[^a-z0-9]"), "")
        }
        polarityByName.forEach { (name, items) ->
            val polarities = items.map { it.isAuspicious }.toSet()
            assertEquals("Contradictory isAuspicious polarity for $name", 1, polarities.size)
        }

        // Verify every yoga appears in the category list matching yoga.category
        analysis.allYogas.forEach { yoga ->
            val bucket = when (yoga.category) {
                YogaCategory.RAJA_YOGA -> analysis.rajaYogas
                YogaCategory.DHANA_YOGA -> analysis.dhanaYogas
                YogaCategory.MAHAPURUSHA_YOGA -> analysis.mahapurushaYogas
                YogaCategory.NABHASA_YOGA -> analysis.nabhasaYogas
                YogaCategory.CHANDRA_YOGA -> analysis.chandraYogas
                YogaCategory.SOLAR_YOGA -> analysis.solarYogas
                YogaCategory.NEGATIVE_YOGA -> analysis.negativeYogas
                YogaCategory.SPECIAL_YOGA -> analysis.specialYogas
                YogaCategory.BHAVA_YOGA -> analysis.bhavaYogas
                YogaCategory.CONJUNCTION_YOGA -> analysis.conjunctionYogas
            }
            assertTrue(
                "Yoga ${yoga.name} (${yoga.category}) missing from matching category bucket",
                bucket.contains(yoga)
            )
        }
    }

    @Test
    fun testWholeSignHouseInvarianceUnderUnequalHouseSystems() {
        val baseLongitudes = mapOf(
            Planet.SUN to 10.0,       // Aries (1)
            Planet.MOON to 100.0,     // Cancer (4)
            Planet.MARS to 285.0,     // Capricorn (10)
            Planet.MERCURY to 25.0,   // Aries (1)
            Planet.JUPITER to 105.0,  // Cancer (4)
            Planet.VENUS to 195.0,    // Libra (7)
            Planet.SATURN to 198.0,   // Libra (7)
            Planet.RAHU to 75.0,      // Gemini (3)
            Planet.KETU to 255.0      // Sagittarius (9)
        )
        val wholeSignChart = makeChart(
            id = 201L,
            ascendant = 15.0,
            houseSystem = HouseSystem.WHOLE_SIGN,
            longitudes = baseLongitudes
        )

        // Shift every planet's raw house by +1 to simulate unequal Placidus cusps
        val shiftedHouses = wholeSignChart.planetPositions.associate { pos ->
            pos.planet to ((pos.house % 12) + 1)
        }
        val placidusChart = makeChart(
            id = 202L,
            ascendant = 15.0,
            houseSystem = HouseSystem.PLACIDUS,
            longitudes = baseLongitudes,
            houseOverrides = shiftedHouses
        )

        val wsAnalysis = YogaCalculator.calculateYogas(wholeSignChart)
        val plAnalysis = YogaCalculator.calculateYogas(placidusChart)

        val wsSignature = wsAnalysis.allYogas.map { Triple(it.name, it.planets.toSet(), it.houses) }.sortedBy { it.first }
        val plSignature = plAnalysis.allYogas.map { Triple(it.name, it.planets.toSet(), it.houses) }.sortedBy { it.first }

        assertEquals(
            "Yoga detection must be invariant under unequal house systems via Whole-Sign YogaContext",
            wsSignature,
            plSignature
        )
    }

    @Test
    fun testAreConjunctUsesSameSignRule() {
        val sunAries5 = makePlanetPosition(Planet.SUN, 5.0)
        val mercuryAries20 = makePlanetPosition(Planet.MERCURY, 20.0)
        assertTrue(
            "Same-sign planets 15° apart should be conjunct",
            YogaHelpers.areConjunct(sunAries5, mercuryAries20)
        )
        assertFalse(
            "Custom orb 10° should reject 15° separation even in same sign",
            YogaHelpers.areConjunct(sunAries5, mercuryAries20, customOrb = 10.0)
        )

        val sunAries28 = makePlanetPosition(Planet.SUN, 28.0)
        val mercuryTaurus2 = makePlanetPosition(Planet.MERCURY, 32.0)
        assertFalse(
            "Cross-sign planets 4° apart must not be conjunct",
            YogaHelpers.areConjunct(sunAries28, mercuryTaurus2)
        )
    }

    @Test
    fun testHasNeechaBhangaClassicalRules() {
        // 1. Lone debilitated Mars in Cancer (house 4 Kendra) with NO valid classical cancellation:
        //    - Mars at Cancer 5° (95.0) -> Navamsa is Leo (NOT Capricorn exaltation)
        //    - Dispositor Moon in Pisces (house 12, not Kendra from Lagna or Moon; Moon in 12th from Lagna)
        //      Wait: Moon is always in 1st from itself! Let's check: Mars's dispositor is Moon,
        //      so let's test debilitated Jupiter in Capricorn (house 10 Kendra) instead, where dispositor is Saturn!
        //    - Jupiter at Capricorn 15° (285.0) -> Navamsa is Taurus (NOT Cancer)
        //    - Dispositor Saturn in Pisces (house 12 from Aries Lagna, 11th from Taurus Moon -> not Kendra)
        //    - Exaltation lord of Capricorn is Mars; place Mars in Virgo (house 6 from Lagna, 5th from Moon -> not Kendra)
        val noBhangaChart = makeChart(
            id = 301L,
            ascendant = 10.0, // Aries
            longitudes = mapOf(
                Planet.JUPITER to 285.0, // Capricorn 15° (Debilitated, house 10 Kendra)
                Planet.MOON to 45.0,     // Taurus (house 2)
                Planet.SATURN to 345.0,  // Pisces (house 12 from Lagna, 11 from Moon)
                Planet.MARS to 165.0,    // Virgo (house 6 from Lagna, 5 from Moon)
                Planet.SUN to 75.0,      // Gemini
                Planet.MERCURY to 78.0,  // Gemini
                Planet.VENUS to 135.0    // Leo
            )
        )
        val noBhangaCtx = YogaContext.from(noBhangaChart)
        val jupiterPos = noBhangaCtx.positionOf(Planet.JUPITER)!!
        assertFalse(
            "Debilitated planet merely sitting in a Kendra must NOT get Neecha Bhanga",
            YogaHelpers.hasNeechaBhanga(jupiterPos, noBhangaCtx)
        )

        // 2. Navamsa exaltation: Mars debilitated in Cancer at 28° (118.0 -> 9th pada of Cancer = Pisces?
        //    Wait: Cancer starts Navamsa at Cancer (water sign -> starts at Cancer).
        //    Pada 1 (0-3.33)=Can, 2=Leo, 3=Vir, 4=Lib, 5=Sco, 6=Sag, 7=Cap (20°-23.33°)!
        //    So Cancer 21° (111.0) has Capricorn Navamsa -> Mars exalted in D-9!
        val navamsaExaltedChart = makeChart(
            id = 302L,
            ascendant = 10.0,
            longitudes = mapOf(
                Planet.MARS to 111.0,    // Cancer 21° -> Capricorn Navamsa (exalted in D-9)
                Planet.MOON to 345.0,    // Pisces (12th)
                Planet.SATURN to 345.0,  // Pisces (12th)
                Planet.JUPITER to 165.0, // Virgo (6th)
                Planet.SUN to 75.0,
                Planet.MERCURY to 78.0,
                Planet.VENUS to 135.0
            )
        )
        val navamsaCtx = YogaContext.from(navamsaExaltedChart)
        val marsD9Pos = navamsaCtx.positionOf(Planet.MARS)!!
        assertEquals(ZodiacSign.CAPRICORN, navamsaCtx.navamsaSignOf(Planet.MARS))
        assertTrue(
            "Debilitated planet exalted in D-9 Navamsa must receive Neecha Bhanga",
            YogaHelpers.hasNeechaBhanga(marsD9Pos, navamsaCtx)
        )

        // 3. Dispositor aspect: Jupiter debilitated in Capricorn (285.0), dispositor Saturn in Cancer (105.0, 7th aspect onto Capricorn)
        val aspectChart = makeChart(
            id = 303L,
            ascendant = 45.0, // Taurus Lagna -> Cancer is 3rd (not Kendra), Capricorn is 9th
            longitudes = mapOf(
                Planet.JUPITER to 285.0, // Capricorn (9th)
                Planet.SATURN to 105.0,  // Cancer (3rd from Lagna, 12th from Leo Moon, aspects Capricorn 7th)
                Planet.MOON to 135.0,    // Leo (4th)
                Planet.MARS to 165.0,    // Virgo (5th)
                Planet.SUN to 75.0,
                Planet.MERCURY to 78.0,
                Planet.VENUS to 195.0
            )
        )
        val aspectCtx = YogaContext.from(aspectChart)
        assertTrue(
            "Debilitated planet aspected by its dispositor must receive Neecha Bhanga",
            YogaHelpers.hasNeechaBhanga(aspectCtx.positionOf(Planet.JUPITER)!!, aspectCtx)
        )

        // 4. Parivartana: Jupiter in Capricorn (Saturn's sign) and Saturn in Sagittarius (Jupiter's sign)
        val parivartanaChart = makeChart(
            id = 304L,
            ascendant = 45.0, // Taurus Lagna -> Cap=9th, Sag=8th (neither Kendra)
            longitudes = mapOf(
                Planet.JUPITER to 285.0, // Capricorn
                Planet.SATURN to 255.0,  // Sagittarius (8th from Lagna, 5th from Leo Moon)
                Planet.MOON to 135.0,    // Leo
                Planet.MARS to 165.0,    // Virgo
                Planet.SUN to 75.0,
                Planet.MERCURY to 78.0,
                Planet.VENUS to 195.0
            )
        )
        val parivartanaCtx = YogaContext.from(parivartanaChart)
        assertTrue(
            "Debilitated planet in Parivartana with its dispositor must receive Neecha Bhanga",
            YogaHelpers.hasNeechaBhanga(parivartanaCtx.positionOf(Planet.JUPITER)!!, parivartanaCtx)
        )
    }

    @Test
    fun testKemadrumaKrishnaPakshaMoonBrightness() {
        val dim26Chart = makeChart(
            id = 401L,
            longitudes = mapOf(Planet.SUN to 0.0, Planet.MOON to 310.0) // Tithi 26
        )
        val dim26 = KemadrumaYogaCalculator.analyzeKemadruma(dim26Chart)
        assertNotNull(dim26)
        assertEquals(KemadrumaYogaCalculator.MoonBrightness.DIM, dim26!!.moonAnalysis.moonBrightness)

        val dim29Chart = makeChart(
            id = 402L,
            longitudes = mapOf(Planet.SUN to 0.0, Planet.MOON to 345.0) // Tithi 29
        )
        val dim29 = KemadrumaYogaCalculator.analyzeKemadruma(dim29Chart)
        assertNotNull(dim29)
        assertEquals(KemadrumaYogaCalculator.MoonBrightness.DIM, dim29!!.moonAnalysis.moonBrightness)

        val new30Chart = makeChart(
            id = 403L,
            longitudes = mapOf(Planet.SUN to 0.0, Planet.MOON to 355.0) // Tithi 30 (Amavasya)
        )
        val new30 = KemadrumaYogaCalculator.analyzeKemadruma(new30Chart)
        assertNotNull(new30)
        assertEquals(KemadrumaYogaCalculator.MoonBrightness.NEW, new30!!.moonAnalysis.moonBrightness)

        val fullChart = makeChart(
            id = 404L,
            longitudes = mapOf(Planet.SUN to 0.0, Planet.MOON to 180.0) // Tithi 16 (Purnima boundary)
        )
        val full = KemadrumaYogaCalculator.analyzeKemadruma(fullChart)
        assertNotNull(full)
        assertEquals(KemadrumaYogaCalculator.MoonBrightness.FULL, full!!.moonAnalysis.moonBrightness)
    }

    @Test
    fun testNegativeYogaEvaluatorSakataBhangaKeys() {
        // Moon in Aries (house 1 Kendra from Lagna), Jupiter in Virgo (house 6 from Moon -> Sakata formed & cancelled!)
        val chart = makeChart(
            id = 501L,
            ascendant = 10.0,
            longitudes = mapOf(
                Planet.MOON to 15.0,     // Aries (house 1 Kendra)
                Planet.JUPITER to 165.0  // Virgo (6th from Moon)
            )
        )
        val yogas = NegativeYogaEvaluator().evaluate(YogaContext.from(chart))
        val sakataBhanga = yogas.find { it.name == "Sakata Bhanga" }
        assertNotNull("Expected Sakata Bhanga when Moon is in Kendra from Lagna", sakataBhanga)
        assertTrue(sakataBhanga!!.isAuspicious)
        assertEquals(StringKeyMatch.YOGA_SAKATA_BHANGA, sakataBhanga.nameKey)
        assertEquals(StringKeyMatch.YOGA_EFFECT_SAKATA_BHANGA, sakataBhanga.effectsKey)
    }

    @Test
    fun testJaiminiYogaEvaluatorDoesNotEmitRajju() {
        // Place multiple planets in movable signs (Aries, Cancer, Libra, Capricorn)
        val chart = makeChart(
            id = 601L,
            ascendant = 10.0,
            longitudes = mapOf(
                Planet.SUN to 15.0,
                Planet.MOON to 105.0,
                Planet.MARS to 195.0,
                Planet.MERCURY to 285.0,
                Planet.JUPITER to 12.0,
                Planet.VENUS to 108.0,
                Planet.SATURN to 198.0
            )
        )
        val yogas = JaiminiYogaEvaluator().evaluateYogas(chart)
        assertTrue(
            "JaiminiYogaEvaluator must not emit fabricated Jaimini Rajju Yoga",
            yogas.none { it.name.contains("Rajju", ignoreCase = true) }
        )
    }

    @Test
    fun testShadbalaWeightsYogaStrength() {
        val chart = makeChart(id = 701L, longitudes = emptyMap())
        val highShadbala = makeShadbala(150.0)
        val lowShadbala = makeShadbala(50.0)

        val highAnalysis = YogaCalculator.calculateYogas(chart, highShadbala)
        val lowAnalysis = YogaCalculator.calculateYogas(chart, lowShadbala)

        assertTrue(
            "Overall yoga strength with high Shadbala (${highAnalysis.overallYogaStrength}) must exceed low Shadbala (${lowAnalysis.overallYogaStrength})",
            highAnalysis.overallYogaStrength > lowAnalysis.overallYogaStrength
        )
    }
}
