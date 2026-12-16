package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.util.TimezoneSanitizer
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
 * Chara Dasha Calculator (Jaimini System)
 *
 * Chara Dasha is a sign-based dasha system from Jaimini astrology that provides
 * an alternative timing perspective to Vimsottari Dasha. Unlike Vimsottari which
 * is planet-based, Chara Dasha operates on the principle that signs (rashis) rule
 * periods of life.
 *
 * ## Key Principles
 *
 * ### 1. Starting Sign Determination
 * - For odd signs (Aries, Gemini, Leo, Libra, Sagittarius, Aquarius) as Lagna:
 *   Dasha starts from Lagna itself, counting FORWARD
 * - For even signs (Taurus, Cancer, Virgo, Scorpio, Capricorn, Pisces) as Lagna:
 *   Dasha starts from Lagna, counting BACKWARD
 *
 * ### 2. Dasha Period Calculation
 * The period of each sign is determined by the position of its lord:
 * - If lord is in own sign: 12 years
 * - Otherwise: Count from sign to its lord (or from lord to sign for even signs)
 * - Exception: Scorpio and Aquarius have dual lordship (Mars/Ketu, Saturn/Rahu)
 *
 * ### 3. Jaimini Karakas (Significators)
 * - Atmakaraka (AK): Planet with highest longitude - Soul significator
 * - Amatyakaraka (AmK): 2nd highest - Career significator
 * - Bhratrikaraka (BK): 3rd highest - Siblings significator
 * - Matrikaraka (MK): 4th highest - Mother significator
 * - Pitrikaraka (PiK): 5th highest - Father significator
 * - Putrakaraka (PuK): 6th highest - Children significator
 * - Gnatikaraka (GK): 7th highest - Cousins/Competition significator
 * - Darakaraka (DK): Lowest longitude - Spouse significator
 *
 * ### 4. Karakamsha
 * The Navamsa sign where Atmakaraka is placed - crucial for determining soul's purpose
 *
 * ## References
 * - Jaimini Sutras (Chapters 1-2)
 * - K.N. Rao's research on Chara Dasha
 * - Sanjay Rath's "Jaimini Maharishi's Upadesa Sutras"
 * - P.S. Sastri's commentary on Jaimini Sutras
 *
 * @author JyotishSakha
 */
object CharaDashaCalculator {

    private val MATH_CONTEXT = DashaUtils.MATH_CONTEXT

    // ============================================
    // DATA CLASSES
    // ============================================

    /**
     * Complete Chara Dasha analysis result
     */
    data class CharaDashaResult(
        val lagnaSign: ZodiacSign,
        val isOddLagna: Boolean,
        val startingSign: ZodiacSign,
        val countDirection: CountDirection,
        val charaKarakas: CharaKarakas,
        val karakamsha: ZodiacSign,
        val mahadashas: List<CharaMahadasha>,
        val currentMahadasha: CharaMahadasha?,
        val currentAntardasha: CharaAntardasha?,
        val interpretation: CharaDashaInterpretation
    )

    /**
     * Chara Karaka assignments (Jaimini significators)
     */
    data class CharaKarakas(
        val atmakaraka: KarakaInfo,        // Soul - highest degree
        val amatyakaraka: KarakaInfo,      // Career - 2nd highest
        val bhratrikaraka: KarakaInfo,     // Siblings - 3rd highest
        val matrikaraka: KarakaInfo,       // Mother - 4th highest
        val pitrikaraka: KarakaInfo,       // Father - 5th highest
        val putrakaraka: KarakaInfo,       // Children - 6th highest
        val gnatikaraka: KarakaInfo,       // Competition - 7th highest
        val darakaraka: KarakaInfo         // Spouse - lowest degree
    ) {
        fun toList(): List<KarakaInfo> = listOf(
            atmakaraka, amatyakaraka, bhratrikaraka, matrikaraka,
            pitrikaraka, putrakaraka, gnatikaraka, darakaraka
        )
    }

    /**
     * Individual Karaka information
     */
    data class KarakaInfo(
        val karakaType: KarakaType,
        val planet: Planet,
        val longitude: Double,
        val degreeInSign: Double,
        val sign: ZodiacSign,
        val navamsaSign: ZodiacSign,
        val description: String
    )

    /**
     * Chara Mahadasha period
     */
    data class CharaMahadasha(
        val sign: ZodiacSign,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val durationYears: Int,
        val signLord: Planet,
        val antardashas: List<CharaAntardasha>,
        val specialSignificance: String,
        val interpretation: MahadashaInterpretation
    ) {
        val durationDays: Long
            get() = ChronoUnit.DAYS.between(startDate, endDate).plus(1)

        fun isActiveOn(date: LocalDate): Boolean {
            return !date.isBefore(startDate) && !date.isAfter(endDate)
        }

        val isActive: Boolean
            get() = isActiveOn(LocalDate.now(ZoneOffset.UTC))

        fun getAntardashaOn(date: LocalDate): CharaAntardasha? {
            return antardashas.find { it.isActiveOn(date) }
        }

        fun getProgressPercent(asOf: LocalDate = LocalDate.now(ZoneOffset.UTC)): Double {
            if (durationDays <= 0) return 0.0
            if (asOf.isBefore(startDate)) return 0.0
            if (!asOf.isBefore(endDate)) return 100.0
            val total = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(1L)
            val elapsed = ChronoUnit.DAYS.between(startDate, asOf)
            return ((elapsed.toDouble() / total.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        }

        fun getRemainingDays(asOf: LocalDate = LocalDate.now(ZoneOffset.UTC)): Long {
            if (asOf.isAfter(endDate)) return 0
            if (asOf.isBefore(startDate)) return durationDays
            return ChronoUnit.DAYS.between(asOf, endDate).plus(1).coerceAtLeast(0)
        }
    }

    /**
     * Chara Antardasha (sub-period)
     */
    data class CharaAntardasha(
        val sign: ZodiacSign,
        val mahadashaSign: ZodiacSign,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val durationDays: Long,
        val signLord: Planet,
        val interpretation: String
    ) {
        val durationMonths: Double
            get() = durationDays / 30.4375

        fun isActiveOn(date: LocalDate): Boolean {
            return !date.isBefore(startDate) && !date.isAfter(endDate)
        }

        val isActive: Boolean
            get() = isActiveOn(LocalDate.now(ZoneOffset.UTC))

        fun getProgressPercent(asOf: LocalDate = LocalDate.now(ZoneOffset.UTC)): Double {
            if (durationDays <= 0) return 0.0
            if (asOf.isBefore(startDate)) return 0.0
            if (!asOf.isBefore(endDate)) return 100.0
            val total = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(1L)
            val elapsed = ChronoUnit.DAYS.between(startDate, asOf)
            return ((elapsed.toDouble() / total.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        }
    }

    /**
     * Mahadasha interpretation
     */
    data class MahadashaInterpretation(
        val generalEffects: String,
        val signLordEffects: String,
        val karakaActivation: List<String>,
        val favorableAreas: List<String>,
        val challengingAreas: List<String>,
        val recommendations: List<String>
    )

    /**
     * Overall Chara Dasha interpretation
     */
    data class CharaDashaInterpretation(
        val systemOverview: String,
        val karakamshaAnalysis: String,
        val currentPhaseAnalysis: String,
        val futureOutlook: String,
        val generalGuidance: List<String>
    )

    // ============================================
    // ENUMS
    // ============================================

    enum class CountDirection {
        FORWARD,    // For odd Lagnas
        BACKWARD    // For even Lagnas
    }

    enum class KarakaType(val displayName: String, val sankritName: String, val signification: String) {
        ATMAKARAKA("Atmakaraka", "आत्मकारक", "Soul, Self, King of the chart"),
        AMATYAKARAKA("Amatyakaraka", "अमात्यकारक", "Career, Minister, Profession"),
        BHRATRIKARAKA("Bhratrikaraka", "भ्रातृकारक", "Siblings, Courage, Efforts"),
        MATRIKARAKA("Matrikaraka", "मातृकारक", "Mother, Nurturing, Emotions"),
        PITRIKARAKA("Pitrikaraka", "पितृकारक", "Father, Authority, Guidance"),
        PUTRAKARAKA("Putrakaraka", "पुत्रकारक", "Children, Creativity, Intelligence"),
        GNATIKARAKA("Gnatikaraka", "ज्ञातिकारक", "Cousins, Competition, Conflicts"),
        DARAKARAKA("Darakaraka", "दारकारक", "Spouse, Partnership, Marriage")
    }

    // ============================================
    // MAIN CALCULATION METHODS
    // ============================================

    /**
     * Calculate complete Chara Dasha from a Vedic chart
     *
     * @param chart The VedicChart to analyze
     * @param numberOfCycles Number of complete 12-sign cycles to calculate
     * @return Complete CharaDashaResult
     */
    fun calculateCharaDasha(
        chart: VedicChart,
        numberOfCycles: Int = 2
    ): CharaDashaResult {
        val birthDate = chart.birthData.dateTime.toLocalDate()

        // Determine Lagna characteristics
        val lagnaSign = ZodiacSign.fromLongitude(chart.ascendant)
        
        // Count direction is determined by whether the 9th sign from Lagna is odd-footed
        val ninthFromLagnaIndex = (lagnaSign.ordinal + 8) % 12
        val ninthFromLagna = ZodiacSign.entries[ninthFromLagnaIndex]
        val dashaForward = isOddFootedSign(ninthFromLagna)
        val countDirection = if (dashaForward) CountDirection.FORWARD else CountDirection.BACKWARD

        // Calculate Chara Karakas
        val charaKarakas = calculateCharaKarakas(chart)

        // Calculate Karakamsha (Navamsa sign of Atmakaraka)
        val karakamsha = calculateKarakamsha(charaKarakas.atmakaraka, chart)

        // Calculate all Mahadashas
        val mahadashas = calculateMahadashas(
            lagnaSign, dashaForward, countDirection, birthDate, numberOfCycles, chart
        )

        // Find current periods
        val today = LocalDate.now(resolveZoneId(chart.birthData.timezone))
        val currentMahadasha = mahadashas.find { it.isActiveOn(today) }
        val currentAntardasha = currentMahadasha?.getAntardashaOn(today)

        // Generate interpretation
        val interpretation = generateCharaDashaInterpretation(
            lagnaSign, dashaForward, charaKarakas, karakamsha, currentMahadasha, chart
        )

        return CharaDashaResult(
            lagnaSign = lagnaSign,
            isOddLagna = isOddSign(lagnaSign),
            startingSign = lagnaSign,
            countDirection = countDirection,
            charaKarakas = charaKarakas,
            karakamsha = karakamsha,
            mahadashas = mahadashas,
            currentMahadasha = currentMahadasha,
            currentAntardasha = currentAntardasha,
            interpretation = interpretation
        )
    }

    private fun resolveZoneId(timezone: String): ZoneId {
        return TimezoneSanitizer.resolveZoneIdOrNull(timezone) ?: ZoneId.systemDefault()
    }

    private fun isOddFootedSign(sign: ZodiacSign): Boolean {
        return sign.ordinal in listOf(0, 1, 2, 6, 7, 8)
    }

    /**
     * Calculate Chara Karakas (Jaimini significators)
     *
     * The Karakas are determined by the degree of planets within their signs.
     * The planet with the highest degree (0-30) becomes Atmakaraka,
     * and so on in descending order.
     */
    fun calculateCharaKarakas(chart: VedicChart): CharaKarakas {
        // Get only the 7 classical planets + Rahu
        val karakaPlanets = chart.planetPositions
            .filter { it.planet in listOf(
                Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
                Planet.JUPITER, Planet.VENUS, Planet.SATURN, Planet.RAHU
            )}
            .map { pos ->
                // In Jaimini, Rahu's degree is often calculated as 30 - degree because it's retrograde
                val rawDegree = pos.longitude % 30.0
                val degreeInSign = if (pos.planet == Planet.RAHU) 30.0 - rawDegree else rawDegree
                Triple(pos.planet, degreeInSign, pos)
            }
            .sortedByDescending { it.second }

        // Assign Karakas based on descending degree
        val karakaTypes = KarakaType.entries

        val karakaInfoList = karakaPlanets.mapIndexed { index, (planet, degree, pos) ->
            if (index < karakaTypes.size) {
                val karakaType = karakaTypes[index]
                val navamsaSign = calculateNavamsaSign(pos.longitude)
                KarakaInfo(
                    karakaType = karakaType,
                    planet = planet,
                    longitude = pos.longitude,
                    degreeInSign = degree,
                    sign = pos.sign,
                    navamsaSign = navamsaSign,
                    description = "${karakaType.displayName}: ${planet.displayName} at ${String.format("%.2f", degree)}° in ${pos.sign.displayName}"
                )
            } else null
        }.filterNotNull()

        require(karakaInfoList.size >= 8) {
            "Insufficient planetary data for Chara Karakas: expected 8, found ${karakaInfoList.size}"
        }

        return CharaKarakas(
            atmakaraka = karakaInfoList[0],
            amatyakaraka = karakaInfoList[1],
            bhratrikaraka = karakaInfoList[2],
            matrikaraka = karakaInfoList[3],
            pitrikaraka = karakaInfoList[4],
            putrakaraka = karakaInfoList[5],
            gnatikaraka = karakaInfoList[6],
            darakaraka = karakaInfoList[7]
        )
    }

    /**
     * Calculate Karakamsha - the Navamsa sign of Atmakaraka
     */
    private fun calculateKarakamsha(atmakaraka: KarakaInfo, chart: VedicChart): ZodiacSign {
        return atmakaraka.navamsaSign
    }

    /**
     * Calculate Navamsa sign from longitude
     */
    private fun calculateNavamsaSign(longitude: Double): ZodiacSign {
        val normalizedLong = ((longitude % 360.0) + 360.0) % 360.0
        val navamsaIndex = ((normalizedLong / 3.333333333333333) % 12).toInt()
        return ZodiacSign.entries[navamsaIndex]
    }

    /**
     * Calculate all Mahadashas
     */
    private fun calculateMahadashas(
        lagnaSign: ZodiacSign,
        dashaForward: Boolean,
        countDirection: CountDirection,
        birthDate: LocalDate,
        numberOfCycles: Int,
        chart: VedicChart
    ): List<CharaMahadasha> {
        val mahadashas = mutableListOf<CharaMahadasha>()
        var currentDate = birthDate

        // Generate sign sequence based on count direction
        val signSequence = generateSignSequence(lagnaSign, countDirection, numberOfCycles * 12)

        for (sign in signSequence) {
            val durationYears = calculateSignDashaPeriod(sign, chart)
            val durationDays = yearsToRoundedDays(durationYears.toDouble())
            val endDate = currentDate.plusDays((durationDays - 1).coerceAtLeast(0))

            val antardashas = calculateAntardashas(
                sign, currentDate, endDate, chart
            )

            val signLord = getStrongerLord(sign, chart)
            val specialSignificance = getSpecialSignificance(sign, chart)
            val interpretation = generateMahadashaInterpretation(sign, signLord, chart)

            mahadashas.add(
                CharaMahadasha(
                    sign = sign,
                    startDate = currentDate,
                    endDate = endDate,
                    durationYears = durationYears,
                    signLord = signLord,
                    antardashas = antardashas,
                    specialSignificance = specialSignificance,
                    interpretation = interpretation
                )
            )

            currentDate = endDate.plusDays(1)
        }

        return mahadashas
    }

    /**
     * Get the stronger lord for signs with dual lordship (Scorpio and Aquarius)
     * Upgraded to use full Jaimini strength comparison vectors.
     */
    private fun getStrongerLord(sign: ZodiacSign, chart: VedicChart): Planet {
        if (sign != ZodiacSign.SCORPIO && sign != ZodiacSign.AQUARIUS) {
            return sign.ruler
        }

        val classical = if (sign == ZodiacSign.SCORPIO) Planet.MARS else Planet.SATURN
        val coLord = if (sign == ZodiacSign.SCORPIO) Planet.KETU else Planet.RAHU

        val classicalSign = chart.planetPositions.find { it.planet == classical }?.sign
        val coLordSign = chart.planetPositions.find { it.planet == coLord }?.sign

        if (classicalSign == null) return coLord
        if (coLordSign == null) return classical

        if (classicalSign == sign && coLordSign != sign) return coLord
        if (coLordSign == sign && classicalSign != sign) return classical

        val classicalAssoc = getAssociationCount(chart, classical)
        val coLordAssoc = getAssociationCount(chart, coLord)

        if (classicalAssoc != coLordAssoc) {
            return if (classicalAssoc > coLordAssoc) classical else coLord
        }

        val classicalDignity = getDignityScore(classical, classicalSign, getPlanetDegreeInSign(chart, classical))
        val coLordDignity = getDignityScore(coLord, coLordSign, getPlanetDegreeInSign(chart, coLord))

        if (classicalDignity != coLordDignity) {
            return if (classicalDignity > coLordDignity) classical else coLord
        }

        val coLordDeg = getJaiminiDegreeInSign(chart, coLord)
        val classicalDeg = getJaiminiDegreeInSign(chart, classical)
        return if (coLordDeg > classicalDeg) coLord else classical
    }

    private fun getPlanetDegreeInSign(chart: VedicChart, planet: Planet): Double {
        val pos = chart.planetPositions.find { it.planet == planet } ?: return 0.0
        return pos.longitude % 30.0
    }

    /**
     * Jaimini degree within sign: Rahu and Ketu move retrograde, so their effective degree
     * is measured from the end of the sign (30.0 - degree).
     */
    private fun getJaiminiDegreeInSign(chart: VedicChart, planet: Planet): Double {
        val raw = getPlanetDegreeInSign(chart, planet)
        return if (planet == Planet.RAHU || planet == Planet.KETU) 30.0 - raw else raw
    }

    private fun getAssociationCount(chart: VedicChart, planet: Planet): Int {
        val sign = chart.planetPositions.find { it.planet == planet }?.sign ?: return 0
        return chart.planetPositions.filter { 
            it.planet != planet && 
            it.planet in listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN, Planet.RAHU, Planet.KETU) &&
            it.sign == sign
        }.size
    }

    private fun getDignityScore(planet: Planet, sign: ZodiacSign, degree: Double): Int {
        return when {
            AstrologicalConstants.isExalted(planet, sign) -> 5
            AstrologicalConstants.isInMoolatrikona(planet, sign, degree) -> 4
            AstrologicalConstants.isInOwnSign(planet, sign) -> 3
            AstrologicalConstants.isDebilitated(planet, sign) -> -2
            else -> {
                val signLord = sign.ruler
                val friends = AstrologicalConstants.NATURAL_FRIENDS[planet] ?: emptySet()
                val enemies = AstrologicalConstants.NATURAL_ENEMIES[planet] ?: emptySet()
                when {
                    signLord in friends -> 1
                    signLord in enemies -> -1
                    else -> 0
                }
            }
        }
    }

    /**
     * Generate sign sequence based on Lagna type and direction
     */
    private fun generateSignSequence(
        startSign: ZodiacSign,
        direction: CountDirection,
        count: Int
    ): List<ZodiacSign> {
        val sequence = mutableListOf<ZodiacSign>()
        var currentIndex = startSign.ordinal

        repeat(count) {
            sequence.add(ZodiacSign.entries[currentIndex])
            currentIndex = when (direction) {
                CountDirection.FORWARD -> (currentIndex + 1) % 12
                CountDirection.BACKWARD -> (currentIndex - 1 + 12) % 12
            }
        }

        return sequence
    }

    /**
     * Calculate Dasha period for a sign
     * Upgraded to use odd-footed counting directions and exaltation/debilitation additions.
     */
    private fun calculateSignDashaPeriod(sign: ZodiacSign, chart: VedicChart): Int {
        val signLord = getStrongerLord(sign, chart)
        val lordPosition = chart.planetPositions.find { it.planet == signLord }
            ?: throw IllegalArgumentException("Sign lord $signLord not found while calculating Chara Dasha for $sign")

        val lordSign = lordPosition.sign

        // If lord is in its own sign
        if (lordSign == sign) {
            return 12
        }

        // Count from sign to lord sign
        val signIndex = sign.ordinal
        val lordSignIndex = lordSign.ordinal

        val countForward = isOddFootedSign(sign)

        var period = if (countForward) {
            // Forward count
            ((lordSignIndex - signIndex + 12) % 12)
        } else {
            // Backward count
            ((signIndex - lordSignIndex + 12) % 12)
        }

        if (period == 0) period = 12

        // Exaltation / Debilitation adjustments
        if (AstrologicalConstants.isExalted(signLord, lordSign)) {
            period += 1
        } else if (AstrologicalConstants.isDebilitated(signLord, lordSign)) {
            period -= 1
        }

        // Period should be at least 1 year and at most 12
        return period.coerceIn(1, 12)
    }

    /**
     * Calculate Antardashas within a Mahadasha
     * Upgraded to start from the Mahadasha sign and progress forward/backward depending
     * on whether the 9th sign from the Mahadasha sign is odd-footed.
     */
    private fun calculateAntardashas(
        mahadashaSign: ZodiacSign,
        mahaStart: LocalDate,
        mahaEnd: LocalDate,
        chart: VedicChart
    ): List<CharaAntardasha> {
        val antardashas = mutableListOf<CharaAntardasha>()
        val mahaDurationDays = ChronoUnit.DAYS.between(mahaStart, mahaEnd).plus(1)

        if (mahaDurationDays <= 0) return antardashas

        // Jaimini Chara Antardasha sequence
        val ninthFromMdIndex = (mahadashaSign.ordinal + 8) % 12
        val ninthFromMd = ZodiacSign.entries[ninthFromMdIndex]
        val startForward = isOddFootedSign(ninthFromMd)
        
        val firstAdSign = if (startForward) {
            ZodiacSign.entries[(mahadashaSign.ordinal + 1) % 12]
        } else {
            ZodiacSign.entries[(mahadashaSign.ordinal - 1 + 12) % 12]
        }
        
        val antarSignSequence = generateSignSequence(
            firstAdSign, 
            if (startForward) CountDirection.FORWARD else CountDirection.BACKWARD, 
            12
        )

        val adDurationDays = mahaDurationDays / 12.0
        var currentDate = mahaStart

        for (i in 0 until 12) {
            val antarSign = antarSignSequence[i]
            val durationDays = if (i == 11) {
                ChronoUnit.DAYS.between(currentDate, mahaEnd).plus(1)
            } else {
                adDurationDays.toLong()
            }
            
            val endDate = currentDate.plusDays(durationDays - 1)

            val interpretation = generateAntardashaInterpretation(
                mahadashaSign, antarSign, chart
            )

            antardashas.add(
                CharaAntardasha(
                    sign = antarSign,
                    mahadashaSign = mahadashaSign,
                    startDate = currentDate,
                    endDate = endDate,
                    durationDays = ChronoUnit.DAYS.between(currentDate, endDate).plus(1).coerceAtLeast(1L),
                    signLord = getStrongerLord(antarSign, chart),
                    interpretation = interpretation
                )
            )

            currentDate = endDate.plusDays(1)
        }

        return antardashas
    }

    // ============================================
    // INTERPRETATION METHODS
    // ============================================

    private fun generateMahadashaInterpretation(
        sign: ZodiacSign,
        signLord: Planet,
        chart: VedicChart
    ): MahadashaInterpretation {
        val generalEffects = getSignGeneralEffects(sign)
        val signLordEffects = getSignLordEffects(signLord, sign, chart)
        val karakaActivation = getKarakaActivation(sign, chart)
        val favorableAreas = getFavorableAreas(sign)
        val challengingAreas = getChallengingAreas(sign)
        val recommendations = getRecommendations(sign, signLord)

        return MahadashaInterpretation(
            generalEffects = generalEffects,
            signLordEffects = signLordEffects,
            karakaActivation = karakaActivation,
            favorableAreas = favorableAreas,
            challengingAreas = challengingAreas,
            recommendations = recommendations
        )
    }

    private fun generateAntardashaInterpretation(
        mahaSign: ZodiacSign,
        antarSign: ZodiacSign,
        chart: VedicChart
    ): String {
        val houseFrom = getHouseFromSign(antarSign, mahaSign)
        val antarLord = getStrongerLord(antarSign, chart)

        return buildString {
            append("${mahaSign.displayName}-${antarSign.displayName}: ")
            append("Antardasha of ${antarSign.displayName} ($houseFrom house from Mahadasha). ")
            append("Lord ${antarLord.displayName} activates ${antarSign.displayName} themes. ")
            when (houseFrom) {
                1 -> append("Self-focused period, personal initiatives.")
                2 -> append("Focus on wealth, family, speech.")
                3 -> append("Courage, siblings, communication active.")
                4 -> append("Home, mother, property matters.")
                5 -> append("Children, creativity, romance highlighted.")
                6 -> append("Health, competition, service matters.")
                7 -> append("Partnerships, marriage, public dealings.")
                8 -> append("Transformation, inheritance, research.")
                9 -> append("Fortune, higher learning, spirituality.")
                10 -> append("Career, status, public recognition.")
                11 -> append("Gains, friendships, aspirations fulfilled.")
                12 -> append("Expenses, spirituality, foreign connections.")
            }
        }
    }

    private fun generateCharaDashaInterpretation(
        lagnaSign: ZodiacSign,
        dashaForward: Boolean,
        karakas: CharaKarakas,
        karakamsha: ZodiacSign,
        currentMaha: CharaMahadasha?,
        chart: VedicChart
    ): CharaDashaInterpretation {
        val systemOverview = buildString {
            append("Chara Dasha for ${lagnaSign.displayName} Lagna operates in ")
            append(if (dashaForward) "FORWARD" else "BACKWARD")
            append(" direction. Your Atmakaraka is ${karakas.atmakaraka.planet.displayName}, ")
            append("indicating your soul's primary lesson involves ${karakas.atmakaraka.karakaType.signification}.")
        }

        val karakamshaAnalysis = buildString {
            append("Karakamsha in ${karakamsha.displayName}: ")
            append(getKarakamshaInterpretation(karakamsha))
        }

        val currentPhaseAnalysis = if (currentMaha != null) {
            buildString {
                append("Currently in ${currentMaha.sign.displayName} Mahadasha ")
                append("(${currentMaha.durationYears} years, ")
                append("${String.format("%.1f", currentMaha.getProgressPercent())}% complete). ")
                append(currentMaha.interpretation.generalEffects)
            }
        } else {
            "Dasha calculation extends beyond current date."
        }

        val futureOutlook = "Monitor transits of sign lords for timing events within each dasha period."

        val generalGuidance = listOf(
            "Strengthen your Atmakaraka (${karakas.atmakaraka.planet.displayName}) through appropriate remedies",
            "Pay attention when Mahadasha sign is activated by major transits",
            "Use Chara Dasha alongside Vimsottari for comprehensive timing analysis",
            "Karakamsha house from Moon and Lagna provides additional insights"
        )

        return CharaDashaInterpretation(
            systemOverview = systemOverview,
            karakamshaAnalysis = karakamshaAnalysis,
            currentPhaseAnalysis = currentPhaseAnalysis,
            futureOutlook = futureOutlook,
            generalGuidance = generalGuidance
        )
    }

    // ============================================
    // HELPER METHODS
    // ============================================

    /**
     * Check if a sign is odd (masculine)
     */
    private fun isOddSign(sign: ZodiacSign): Boolean {
        return sign in listOf(
            ZodiacSign.ARIES, ZodiacSign.GEMINI, ZodiacSign.LEO,
            ZodiacSign.LIBRA, ZodiacSign.SAGITTARIUS, ZodiacSign.AQUARIUS
        )
    }

    /**
     * Convert years to days
     */
    private fun yearsToRoundedDays(years: Double): Long = DashaUtils.yearsToRoundedDays(years)

    /**
     * Get house position from base sign
     */
    private fun getHouseFromSign(targetSign: ZodiacSign, baseSign: ZodiacSign): Int {
        val diff = targetSign.number - baseSign.number
        return if (diff >= 0) diff + 1 else diff + 13
    }

    /**
     * Get general effects for a sign dasha
     */
    private fun getSignGeneralEffects(sign: ZodiacSign): String {
        return when (sign) {
            ZodiacSign.ARIES -> "Period of initiative, leadership, and new beginnings. Mars-ruled energy brings action and courage."
            ZodiacSign.TAURUS -> "Focus on wealth, stability, and material comforts. Venus brings beauty and relationships."
            ZodiacSign.GEMINI -> "Communication, learning, and intellectual pursuits highlighted. Mercury brings versatility."
            ZodiacSign.CANCER -> "Emotional growth, home, and mother-related matters. Moon brings nurturing energy."
            ZodiacSign.LEO -> "Recognition, authority, and creative expression. Sun brings confidence and leadership."
            ZodiacSign.VIRGO -> "Analysis, health, and service matters. Mercury brings discrimination and healing."
            ZodiacSign.LIBRA -> "Partnerships, balance, and justice. Venus brings harmony and relationships."
            ZodiacSign.SCORPIO -> "Transformation, research, and hidden matters. Mars/Ketu bring intensity."
            ZodiacSign.SAGITTARIUS -> "Higher learning, philosophy, and expansion. Jupiter brings wisdom."
            ZodiacSign.CAPRICORN -> "Career, discipline, and long-term goals. Saturn brings structure."
            ZodiacSign.AQUARIUS -> "Innovation, groups, and humanitarian concerns. Saturn/Rahu bring change."
            ZodiacSign.PISCES -> "Spirituality, imagination, and liberation. Jupiter brings transcendence."
        }
    }

    /**
     * Get sign lord effects
     */
    private fun getSignLordEffects(lord: Planet, sign: ZodiacSign, chart: VedicChart): String {
        val lordPosition = chart.planetPositions.find { it.planet == lord }
        return if (lordPosition != null) {
            "Sign lord ${lord.displayName} is in ${lordPosition.sign.displayName} (House ${lordPosition.house}), " +
            "influencing this dasha through those house themes."
        } else {
            "Sign lord ${lord.displayName} governs this period's outcomes."
        }
    }

    /**
     * Get Karaka activation for a sign
     */
    private fun getKarakaActivation(sign: ZodiacSign, chart: VedicChart): List<String> {
        val activations = mutableListOf<String>()
        val karakas = calculateCharaKarakas(chart)

        karakas.toList().forEach { karaka ->
            if (karaka.sign == sign) {
                activations.add("${karaka.karakaType.displayName} (${karaka.planet.displayName}) is activated - ${karaka.karakaType.signification}")
            }
        }

        return activations.ifEmpty { listOf("No major Karaka directly in this sign") }
    }

    /**
     * Get favorable areas for a sign dasha
     */
    private fun getFavorableAreas(sign: ZodiacSign): List<String> {
        return when (sign.element) {
            "Fire" -> listOf("Leadership", "Initiative", "Sports", "Entrepreneurship")
            "Earth" -> listOf("Finance", "Property", "Career", "Practical matters")
            "Air" -> listOf("Communication", "Learning", "Social activities", "Travel")
            "Water" -> listOf("Emotions", "Creativity", "Spirituality", "Intuition")
            else -> listOf("General growth")
        }
    }

    /**
     * Get challenging areas for a sign dasha
     */
    private fun getChallengingAreas(sign: ZodiacSign): List<String> {
        return when (sign) {
            ZodiacSign.ARIES -> listOf("Patience", "Diplomacy", "Details")
            ZodiacSign.TAURUS -> listOf("Flexibility", "Change", "Risk-taking")
            ZodiacSign.GEMINI -> listOf("Focus", "Commitment", "Depth")
            ZodiacSign.CANCER -> listOf("Objectivity", "Independence", "Tough decisions")
            ZodiacSign.LEO -> listOf("Humility", "Teamwork", "Accepting criticism")
            ZodiacSign.VIRGO -> listOf("Perfectionism", "Over-analysis", "Relaxation")
            ZodiacSign.LIBRA -> listOf("Decision-making", "Independence", "Confrontation")
            ZodiacSign.SCORPIO -> listOf("Trust", "Letting go", "Forgiveness")
            ZodiacSign.SAGITTARIUS -> listOf("Details", "Patience", "Routine")
            ZodiacSign.CAPRICORN -> listOf("Emotions", "Spontaneity", "Fun")
            ZodiacSign.AQUARIUS -> listOf("Tradition", "One-on-one connection", "Practicality")
            ZodiacSign.PISCES -> listOf("Boundaries", "Practicality", "Discipline")
        }
    }

    /**
     * Get recommendations for a sign dasha
     */
    private fun getRecommendations(sign: ZodiacSign, lord: Planet): List<String> {
        val recommendations = mutableListOf<String>()

        recommendations.add("Strengthen ${lord.displayName} through appropriate mantras and gemstones")
        recommendations.add("Honor the deity associated with ${sign.displayName}")

        when (sign.element) {
            "Fire" -> recommendations.add("Channel energy through physical activity and creative expression")
            "Earth" -> recommendations.add("Focus on building stable foundations and practical achievements")
            "Air" -> recommendations.add("Engage in learning, communication, and social connections")
            "Water" -> recommendations.add("Honor emotions through meditation and artistic expression")
        }

        return recommendations
    }

    /**
     * Get special significance of a sign in the chart
     */
    private fun getSpecialSignificance(sign: ZodiacSign, chart: VedicChart): String {
        val planetsInSign = chart.planetPositions.filter { it.sign == sign }
        return if (planetsInSign.isNotEmpty()) {
            "Contains: ${planetsInSign.joinToString(", ") { it.planet.displayName }}"
        } else {
            "No planets in natal chart"
        }
    }

    /**
     * Get Karakamsha interpretation
     */
    private fun getKarakamshaInterpretation(karakamsha: ZodiacSign): String {
        return when (karakamsha) {
            ZodiacSign.ARIES -> "Soul's purpose involves leadership, initiative, and pioneering activities."
            ZodiacSign.TAURUS -> "Soul seeks stability, beauty, and material security."
            ZodiacSign.GEMINI -> "Soul's evolution through communication, learning, and versatility."
            ZodiacSign.CANCER -> "Soul's path involves nurturing, emotions, and homeland."
            ZodiacSign.LEO -> "Soul seeks recognition, authority, and creative expression."
            ZodiacSign.VIRGO -> "Soul evolves through service, analysis, and healing."
            ZodiacSign.LIBRA -> "Soul's purpose in balance, relationships, and justice."
            ZodiacSign.SCORPIO -> "Deep transformation and uncovering hidden truths is the soul's journey."
            ZodiacSign.SAGITTARIUS -> "Soul seeks higher knowledge, philosophy, and spiritual expansion."
            ZodiacSign.CAPRICORN -> "Soul's path through discipline, achievement, and social responsibility."
            ZodiacSign.AQUARIUS -> "Soul evolves through innovation, humanitarian work, and group consciousness."
            ZodiacSign.PISCES -> "Soul seeks liberation, spirituality, and divine connection."
        }
    }

    // ============================================
    // UTILITY METHODS
    // ============================================

    /**
     * Get current period summary
     */
    fun getCurrentPeriodSummary(result: CharaDashaResult): String {
        val maha = result.currentMahadasha ?: return "No active Chara Dasha period"
        val antar = result.currentAntardasha

        return buildString {
            appendLine("=== CHARA DASHA - CURRENT PERIOD ===")
            appendLine()
            appendLine("Mahadasha: ${maha.sign.displayName} (${maha.durationYears} years)")
            appendLine("Lord: ${maha.signLord.displayName}")
            appendLine("Progress: ${String.format("%.1f", maha.getProgressPercent())}%")
            appendLine("Remaining: ${maha.getRemainingDays()} days")
            appendLine()
            if (antar != null) {
                appendLine("Antardasha: ${antar.sign.displayName}")
                appendLine("Progress: ${String.format("%.1f", antar.getProgressPercent())}%")
            }
            appendLine()
            appendLine("Atmakaraka: ${result.charaKarakas.atmakaraka.planet.displayName}")
            appendLine("Karakamsha: ${result.karakamsha.displayName}")
        }
    }

    /**
     * Get Karaka summary
     */
    fun getKarakaSummary(result: CharaDashaResult): String {
        return buildString {
            appendLine("=== CHARA KARAKAS (Jaimini Significators) ===")
            appendLine()
            result.charaKarakas.toList().forEach { karaka ->
                appendLine("${karaka.karakaType.displayName.padEnd(15)}: ${karaka.planet.displayName.padEnd(10)} (${String.format("%.2f", karaka.degreeInSign)}° in ${karaka.sign.displayName})")
            }
        }
    }
}

