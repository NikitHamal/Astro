package com.jyotish.sakha.ephemeris.jaimini

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AstrologicalConstants

/**
 * Shared Jaimini dual-lordship resolver for Scorpio (Mars/Ketu) and Aquarius (Saturn/Rahu).
 *
 * Strength hierarchy per Jaimini Sutras 1.1.29-31 and BPHS Ch. 29:
 * 1. Own-sign exclusion: if exactly one co-lord occupies the sign itself, the other lord wins.
 * 2. Planetary conjunction count: the lord conjoined with more Navagraha planets in its sign wins.
 * 3. Planetary dignity score: Exalted (5) > Moolatrikona (4) > Own Sign (3) > Friend (1) >
 *    Neutral (0) > Enemy (-1) > Debilitated (-2).
 * 4. Degree in sign: higher longitude within sign (0°–30°); classical lord wins ties.
 */
object JaiminiDualLordshipResolver {

    private val NAVAGRAHA = setOf(
        Planet.SUN,
        Planet.MOON,
        Planet.MARS,
        Planet.MERCURY,
        Planet.JUPITER,
        Planet.VENUS,
        Planet.SATURN,
        Planet.RAHU,
        Planet.KETU
    )

    /**
     * Resolve the stronger lord for a zodiac sign.
     * For signs other than Scorpio and Aquarius, returns [ZodiacSign.ruler].
     */
    fun resolveStrongerLord(sign: ZodiacSign, chart: VedicChart): Planet {
        if (sign != ZodiacSign.SCORPIO && sign != ZodiacSign.AQUARIUS) {
            return sign.ruler
        }

        val classical = if (sign == ZodiacSign.SCORPIO) Planet.MARS else Planet.SATURN
        val coLord = if (sign == ZodiacSign.SCORPIO) Planet.KETU else Planet.RAHU

        val classicalSign = chart.planetPositions.find { it.planet == classical }?.sign
        val coLordSign = chart.planetPositions.find { it.planet == coLord }?.sign

        if (classicalSign == null) return coLord
        if (coLordSign == null) return classical

        // 1. Own-sign exclusion
        if (classicalSign == sign && coLordSign != sign) return coLord
        if (coLordSign == sign && classicalSign != sign) return classical

        // 2. Planetary conjunction count
        val classicalAssoc = getAssociationCount(chart, classical)
        val coLordAssoc = getAssociationCount(chart, coLord)

        if (classicalAssoc != coLordAssoc) {
            return if (classicalAssoc > coLordAssoc) classical else coLord
        }

        // 3. Planetary dignity score
        val classicalDegree = getPlanetDegreeInSign(chart, classical)
        val coLordDegree = getPlanetDegreeInSign(chart, coLord)

        val classicalDignity = getDignityScore(classical, classicalSign, classicalDegree)
        val coLordDignity = getDignityScore(coLord, coLordSign, coLordDegree)

        if (classicalDignity != coLordDignity) {
            return if (classicalDignity > coLordDignity) classical else coLord
        }

        // 4. Degree in sign
        return if (coLordDegree > classicalDegree) coLord else classical
    }

    private fun getPlanetDegreeInSign(chart: VedicChart, planet: Planet): Double {
        val pos = chart.planetPositions.find { it.planet == planet } ?: return 0.0
        return ((pos.longitude % 30.0) + 30.0) % 30.0
    }

    private fun getAssociationCount(chart: VedicChart, planet: Planet): Int {
        val sign = chart.planetPositions.find { it.planet == planet }?.sign ?: return 0
        return chart.planetPositions.count {
            it.planet != planet &&
                it.planet in NAVAGRAHA &&
                it.sign == sign
        }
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
}
