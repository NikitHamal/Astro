package com.jyotish.sakha.ephemeris.shoola

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AstrologicalConstants
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.isDebilitated
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.isExalted
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.isOwnSign

/**
 * Classical Jaimini Sutras (2.1 & 2.4) Tri-Murti Analyzer (Brahma, Rudra, Maheshwara).
 *
 * School notes (Parashara / Jaimini Upadesa Sutras, Sanjay Rath & PVR Narasimha Rao):
 * - Sign strength (stronger of 1st/7th): Occupant count -> Rashi Drishti by Jupiter/Mercury/Lord ->
 *   Occupant dignity -> Modality (Dual > Fixed > Movable) -> Lord degree.
 * - Brahma (JS 2.1.40-47): Strongest qualifying lord of the 6th, 8th, or 12th house from the
 *   stronger of Lagna and 7th house, placed in an odd sign (preferring the visible half,
 *   houses 7-12 from the stronger anchor; excluding Rahu/Ketu).
 * - Rudra (JS 2.1.48-50): Stronger of the 8th lord from Lagna and the 8th lord from the 7th house
 *   (i.e. 2nd lord from Lagna). The other becomes the secondary Rudra.
 * - Maheshwara (JS 2.1.51-55): 8th lord from the Atmakaraka (AK) sign. Exceptions:
 *   (a) If Rahu or Ketu occupies the 1st or 8th from AK, the 6th lord from AK becomes Maheshwara.
 *   (b) If the 8th lord from AK is exalted or in its own sign, the stronger of the 8th and 12th
 *       lords from that planet's sign becomes Maheshwara.
 */
object ShoolaTriMurtiAnalyzer {

    private val SEVEN_PLANETS = listOf(
        Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
        Planet.JUPITER, Planet.VENUS, Planet.SATURN
    )

    private val NINE_GRAHAS = SEVEN_PLANETS + listOf(Planet.RAHU, Planet.KETU)

    // 0 = Movable, 1 = Fixed, 2 = Dual
    private val SIGN_MODALITY = listOf(0, 1, 2, 0, 1, 2, 0, 1, 2, 0, 1, 2)

    fun calculateTriMurti(chart: VedicChart, ascSign: ZodiacSign): TriMurtiAnalysis {
        val rudra = findRudra(chart, ascSign)
        val brahma = findBrahma(chart, ascSign)
        val maheshwara = findMaheshwara(chart, ascSign)
        val secondaryRudra = rudra.secondaryPlanet
        val secondaryRudraSign = secondaryRudra?.let { p ->
            chart.planetPositions.find { it.planet == p }?.let { ZodiacSign.fromLongitude(it.longitude) }
        }
        return TriMurtiAnalysis(
            brahma = brahma.first,
            brahmaSign = brahma.second,
            brahmaStrength = brahma.third,
            brahmaInterpretation = brahma.first?.let {
                "Brahma is ${it.displayName} (Jaimini 6th/8th/12th lord from stronger of 1st/7th)"
            } ?: "No Brahma identified",
            rudra = rudra.planet,
            rudraSign = rudra.sign,
            rudraStrength = rudra.strength,
            rudraType = rudra.type,
            rudraInterpretation = "Rudra is ${rudra.planet.displayName} in ${rudra.sign?.displayName ?: "unknown"} (stronger of 8th lord from Lagna and 7th)",
            maheshwara = maheshwara.first,
            maheshwaraSign = maheshwara.second,
            maheshwaraInterpretation = maheshwara.third,
            secondaryRudra = secondaryRudra,
            secondaryRudraSign = secondaryRudraSign
        )
    }

    private data class RudraResult(
        val planet: Planet,
        val sign: ZodiacSign?,
        val strength: Double,
        val type: RudraType,
        val secondaryPlanet: Planet?
    )

    /**
     * Classical Jaimini sign strength comparison (used for 1st vs 7th house).
     */
    internal fun getStrongerSign(chart: VedicChart, signA: ZodiacSign, signB: ZodiacSign): ZodiacSign {
        val vecA = signStrengthVector(chart, signA)
        val vecB = signStrengthVector(chart, signB)
        for (i in vecA.indices) {
            if (vecA[i] != vecB[i]) {
                return if (vecA[i] > vecB[i]) signA else signB
            }
        }
        return signA
    }

    private fun signStrengthVector(chart: VedicChart, sign: ZodiacSign): List<Double> {
        val occupants = chart.planetPositions.filter {
            it.planet in NINE_GRAHAS && ZodiacSign.fromLongitude(it.longitude) == sign
        }
        val occupantCount = occupants.size.toDouble()
        val lord = sign.ruler
        val aspectScore = listOf(Planet.MERCURY, Planet.JUPITER, lord).sumOf { p ->
            if (occupiesOrRashiAspects(chart, p, sign)) 1.0 else 0.0
        }
        val dignityScores = occupants.map {
            planetDignityScore(it.planet, sign, it.longitude % 30.0)
        }.sortedDescending()
        val maxDignity = dignityScores.firstOrNull()?.toDouble() ?: -99.0
        val sumDignity = dignityScores.sum().toDouble()
        val modalityRank = when (SIGN_MODALITY[sign.ordinal]) {
            2 -> 3.0 // Dual highest
            1 -> 2.0 // Fixed second
            else -> 1.0 // Movable lowest
        }
        val lordDegree = chart.planetPositions.find { it.planet == lord }?.let { it.longitude % 30.0 } ?: -1.0
        return listOf(occupantCount, aspectScore, maxDignity, sumDignity, modalityRank, lordDegree)
    }

    private fun occupiesOrRashiAspects(chart: VedicChart, planet: Planet, targetSign: ZodiacSign): Boolean {
        val pos = chart.planetPositions.find { it.planet == planet } ?: return false
        val pSign = ZodiacSign.fromLongitude(pos.longitude)
        if (pSign == targetSign) return true
        val pMod = SIGN_MODALITY[pSign.ordinal]
        val tMod = SIGN_MODALITY[targetSign.ordinal]
        return when {
            pMod == 2 && tMod == 2 -> pSign != targetSign
            pMod == 0 && tMod == 1 -> {
                val dist = (targetSign.ordinal - pSign.ordinal + 12) % 12
                dist != 1 && dist != 11
            }
            pMod == 1 && tMod == 0 -> {
                val dist = (pSign.ordinal - targetSign.ordinal + 12) % 12
                dist != 1 && dist != 11
            }
            else -> false
        }
    }

    private fun planetDignityScore(planet: Planet, sign: ZodiacSign, degree: Double): Int {
        return when {
            isExalted(planet, sign) -> 5
            AstrologicalConstants.isInMoolatrikona(planet, sign, degree) -> 4
            isOwnSign(planet, sign) -> 3
            isDebilitated(planet, sign) -> -2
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

    private fun planetStrengthVector(chart: VedicChart, planet: Planet): List<Double> {
        val pos = chart.planetPositions.find { it.planet == planet }
            ?: return listOf(-1.0, -99.0, -1.0)
        val sign = ZodiacSign.fromLongitude(pos.longitude)
        val assocCount = chart.planetPositions.count {
            it.planet != planet && it.planet in NINE_GRAHAS && ZodiacSign.fromLongitude(it.longitude) == sign
        }.toDouble()
        val dignity = planetDignityScore(planet, sign, pos.longitude % 30.0).toDouble()
        val rawDeg = pos.longitude % 30.0
        val effectiveDeg = if (planet == Planet.RAHU || planet == Planet.KETU) 30.0 - rawDeg else rawDeg
        return listOf(assocCount, dignity, effectiveDeg)
    }

    private fun getStrongerPlanet(chart: VedicChart, a: Planet, b: Planet): Planet {
        val vecA = planetStrengthVector(chart, a)
        val vecB = planetStrengthVector(chart, b)
        for (i in vecA.indices) {
            if (vecA[i] != vecB[i]) {
                return if (vecA[i] > vecB[i]) a else b
            }
        }
        return a
    }

    private fun normalizedPlanetStrength(chart: VedicChart, planet: Planet): Double {
        val pos = chart.planetPositions.find { it.planet == planet } ?: return 0.5
        val sign = ZodiacSign.fromLongitude(pos.longitude)
        val dignity = planetDignityScore(planet, sign, pos.longitude % 30.0)
        val assoc = chart.planetPositions.count {
            it.planet != planet && it.planet in NINE_GRAHAS && ZodiacSign.fromLongitude(it.longitude) == sign
        }
        val raw = 50.0 + (dignity * 6.0) + (assoc * 8.0)
        return (raw / 100.0).coerceIn(0.1, 1.0)
    }

    /**
     * Classical Jaimini Sutra 2.1.48-50:
     * Rudra is the stronger of the 8th lord from Lagna and the 8th lord from the 7th house (2nd lord).
     */
    private fun findRudra(chart: VedicChart, ascSign: ZodiacSign): RudraResult {
        val eighthFromLagna = ZodiacSign.entries[(ascSign.ordinal + 7) % 12]
        val eighthFromSeventh = ZodiacSign.entries[(ascSign.ordinal + 1) % 12] // 2nd house

        val lordA = eighthFromLagna.ruler
        val lordB = eighthFromSeventh.ruler

        val primary = if (lordA == lordB) lordA else getStrongerPlanet(chart, lordA, lordB)
        val secondary = when {
            lordA == lordB -> null
            primary == lordA -> lordB
            else -> lordA
        }

        val primarySign = chart.planetPositions.find { it.planet == primary }
            ?.let { ZodiacSign.fromLongitude(it.longitude) }

        return RudraResult(
            planet = primary,
            sign = primarySign,
            strength = normalizedPlanetStrength(chart, primary),
            type = RudraType.PRIMARY,
            secondaryPlanet = secondary
        )
    }

    /**
     * Classical Jaimini Sutra 2.1.40-47:
     * Brahma is chosen from the lords of the 6th, 8th, and 12th houses from the stronger of Lagna
     * and the 7th house. Candidates must be among the 7 classical planets (excluding Rahu/Ketu)
     * and placed in an odd sign, preferring the visible half (houses 7-12 from the stronger anchor).
     */
    private fun findBrahma(chart: VedicChart, ascSign: ZodiacSign): Triple<Planet?, ZodiacSign?, Double> {
        val seventhSign = ZodiacSign.entries[(ascSign.ordinal + 6) % 12]
        val strongerAnchor = getStrongerSign(chart, ascSign, seventhSign)

        val candidateLords = listOf(5, 7, 11) // 6th, 8th, 12th houses from strongerAnchor
            .map { offset -> ZodiacSign.entries[(strongerAnchor.ordinal + offset) % 12].ruler }
            .filter { it in SEVEN_PLANETS }
            .distinct()

        fun isInOddSign(planet: Planet): Boolean {
            val pos = chart.planetPositions.find { it.planet == planet } ?: return false
            val sign = ZodiacSign.fromLongitude(pos.longitude)
            return (sign.ordinal + 1) % 2 == 1
        }

        fun isInVisibleHalf(planet: Planet): Boolean {
            val pos = chart.planetPositions.find { it.planet == planet } ?: return false
            val sign = ZodiacSign.fromLongitude(pos.longitude)
            val houseFromAnchor = ((sign.ordinal - strongerAnchor.ordinal + 12) % 12) + 1
            return houseFromAnchor in 7..12
        }

        val oddVisible = candidateLords.filter { isInOddSign(it) && isInVisibleHalf(it) }
        val oddAny = candidateLords.filter { isInOddSign(it) }
        val pool = when {
            oddVisible.isNotEmpty() -> oddVisible
            oddAny.isNotEmpty() -> oddAny
            else -> candidateLords
        }

        val brahma = pool.reduceOrNull { acc, next -> getStrongerPlanet(chart, acc, next) }
        val brahmaSign = brahma?.let { p ->
            chart.planetPositions.find { it.planet == p }?.let { ZodiacSign.fromLongitude(it.longitude) }
        }
        val strength = brahma?.let { normalizedPlanetStrength(chart, it) } ?: 0.0
        return Triple(brahma, brahmaSign, strength)
    }

    /**
     * Classical Jaimini Sutra 2.1.51-55:
     * Maheshwara is the 8th lord from the Atmakaraka (AK) sign.
     * - If Rahu or Ketu occupies the 1st or 8th house from AK, the 6th lord from AK becomes Maheshwara.
     * - If the 8th lord from AK is exalted or in its own sign, the stronger of the 8th and 12th lords
     *   from that planet's sign becomes Maheshwara.
     */
    private fun findMaheshwara(chart: VedicChart, ascSign: ZodiacSign): Triple<Planet?, ZodiacSign?, String> {
        val akPos = chart.planetPositions
            .filter { it.planet in SEVEN_PLANETS }
            .maxByOrNull { it.longitude % 30.0 }

        val akSign = akPos?.let { ZodiacSign.fromLongitude(it.longitude) } ?: ascSign
        val eighthFromAk = ZodiacSign.entries[(akSign.ordinal + 7) % 12]

        val rahuSign = chart.planetPositions.find { it.planet == Planet.RAHU }
            ?.let { ZodiacSign.fromLongitude(it.longitude) }
        val ketuSign = chart.planetPositions.find { it.planet == Planet.KETU }
            ?.let { ZodiacSign.fromLongitude(it.longitude) }

        val nodeInAkOrEighth = rahuSign == akSign || rahuSign == eighthFromAk ||
            ketuSign == akSign || ketuSign == eighthFromAk

        val maheshwara: Planet
        val reason: String

        if (nodeInAkOrEighth) {
            val sixthFromAk = ZodiacSign.entries[(akSign.ordinal + 5) % 12]
            maheshwara = sixthFromAk.ruler
            reason = "Maheshwara is ${maheshwara.displayName} (6th lord from AK ${akPos?.planet?.displayName ?: "Lagna"}, Rahu/Ketu in 1st/8th from AK)"
        } else {
            val eighthLord = eighthFromAk.ruler
            val eighthLordPos = chart.planetPositions.find { it.planet == eighthLord }
            val eighthLordSign = eighthLordPos?.let { ZodiacSign.fromLongitude(it.longitude) }

            if (eighthLordSign != null && (isExalted(eighthLord, eighthLordSign) || isOwnSign(eighthLord, eighthLordSign))) {
                val alt8th = ZodiacSign.entries[(eighthLordSign.ordinal + 7) % 12].ruler
                val alt12th = ZodiacSign.entries[(eighthLordSign.ordinal + 11) % 12].ruler
                maheshwara = if (alt8th == alt12th) alt8th else getStrongerPlanet(chart, alt8th, alt12th)
                reason = "Maheshwara is ${maheshwara.displayName} (stronger of 8th/12th lord from exalted/own-sign 8th lord ${eighthLord.displayName} from AK)"
            } else {
                maheshwara = eighthLord
                reason = "Maheshwara is ${maheshwara.displayName} (8th lord from AK ${akPos?.planet?.displayName ?: "Lagna"} in ${akSign.displayName})"
            }
        }

        val mPos = chart.planetPositions.find { it.planet == maheshwara }
        val mSign = mPos?.let { ZodiacSign.fromLongitude(it.longitude) }
        return Triple(maheshwara, mSign, reason)
    }
}
