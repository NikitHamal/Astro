package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.ZodiacSign
import kotlin.math.abs

/**
 * Shared Bhava / House boundary resolver used by [SwissEphemerisEngine] and Prashna calculators.
 *
 * - [HouseSystem.WHOLE_SIGN]: sign-based house lookup from the Ascendant sign.
 * - [HouseSystem.PORPHYRIUS] (Sripati) and [HouseSystem.EQUAL]: cusps represent Bhava Madhya
 *   (house midpoints), and Bhava Sandhi boundaries are computed as the midpoint between adjacent
 *   cusps, matching `js/astro/house_engine.js#calculateSripatiBhavas`.
 * - Start-cusp systems ([HouseSystem.PLACIDUS], [HouseSystem.KOCH], [HouseSystem.REGIOMONTANUS],
 *   [HouseSystem.CAMPANUS], etc.): cusps represent house start boundaries `[cuspStart, cuspEnd)`.
 */
object BhavaHouseResolver {

    private const val HOUSE_COUNT = 12
    private const val DEGREES_PER_CIRCLE = 360.0
    private const val DEGREES_PER_SIGN = 30.0

    /** Precision threshold for house boundary detection (approx 1 arc second). */
    const val CUSP_EPSILON = 1.0 / 3600.0

    /** Default cusp proximity threshold (+/- 0.01 deg). */
    const val CUSP_PROXIMITY_THRESHOLD = 0.01

    fun isMidpointSystem(houseSystem: HouseSystem): Boolean {
        return houseSystem == HouseSystem.PORPHYRIUS || houseSystem == HouseSystem.EQUAL
    }

    /**
     * Computes the 12 house-start boundaries for the given [houseCusps] and [houseSystem].
     *
     * For midpoint systems ([HouseSystem.PORPHYRIUS], [HouseSystem.EQUAL]), boundary `i` is the
     * Bhava Sandhi between house `i-1` and house `i` (`cur - normalizeDegree(cur - prev) / 2`).
     * For start-cusp systems, boundary `i` is `normalizeDegree(houseCusps[i])`.
     */
    fun computeHouseBoundaries(
        houseCusps: DoubleArray,
        houseSystem: HouseSystem
    ): DoubleArray {
        require(houseCusps.size >= HOUSE_COUNT) {
            "Expected at least $HOUSE_COUNT house cusps, got ${houseCusps.size}"
        }
        val boundaries = DoubleArray(HOUSE_COUNT)
        if (isMidpointSystem(houseSystem)) {
            for (i in 0 until HOUSE_COUNT) {
                val prev = normalizeDegree(houseCusps[(i + HOUSE_COUNT - 1) % HOUSE_COUNT])
                val cur = normalizeDegree(houseCusps[i])
                val back = normalizeDegree(cur - prev) / 2.0
                boundaries[i] = normalizeDegree(cur - back)
            }
        } else {
            for (i in 0 until HOUSE_COUNT) {
                boundaries[i] = normalizeDegree(houseCusps[i])
            }
        }
        return boundaries
    }

    fun determineWholeSignHouse(sign: ZodiacSign, ascendant: Double): Int {
        val ascendantSign = ZodiacSign.fromLongitude(normalizeDegree(ascendant))
        return ((sign.number - ascendantSign.number + HOUSE_COUNT) % HOUSE_COUNT) + 1
    }

    fun determineWholeSignHouse(longitude: Double, ascendant: Double): Int {
        val sign = ZodiacSign.fromLongitude(normalizeDegree(longitude))
        return determineWholeSignHouse(sign, ascendant)
    }

    fun determineHouse(
        longitude: Double,
        houseCusps: DoubleArray,
        houseSystem: HouseSystem,
        ascendant: Double = houseCusps.firstOrNull() ?: 0.0
    ): Int {
        val normalizedLong = normalizeDegree(longitude)
        if (houseSystem == HouseSystem.WHOLE_SIGN) {
            return determineWholeSignHouse(normalizedLong, ascendant)
        }
        if (houseCusps.size < HOUSE_COUNT) {
            return determineWholeSignHouse(normalizedLong, ascendant)
        }

        val boundaries = computeHouseBoundaries(houseCusps, houseSystem)
        for (houseNum in 1..HOUSE_COUNT) {
            val start = boundaries[houseNum - 1]
            val end = boundaries[houseNum % HOUSE_COUNT]
            val relativeLong = normalizeDegree(normalizedLong - start)
            val rawWidth = normalizeDegree(end - start)
            val houseWidth = if (rawWidth < CUSP_EPSILON) DEGREES_PER_SIGN else rawWidth

            if (relativeLong < (houseWidth - CUSP_EPSILON)) {
                return houseNum
            }
        }

        return findClosestHouse(normalizedLong, houseCusps)
    }

    fun determineHouse(
        longitude: Double,
        houseCusps: List<Double>,
        houseSystem: HouseSystem,
        ascendant: Double = houseCusps.firstOrNull() ?: 0.0
    ): Int {
        return determineHouse(
            longitude = longitude,
            houseCusps = houseCusps.toDoubleArray(),
            houseSystem = houseSystem,
            ascendant = ascendant
        )
    }

    fun isNearHouseBoundary(
        longitude: Double,
        houseCusps: DoubleArray,
        houseSystem: HouseSystem,
        threshold: Double = CUSP_PROXIMITY_THRESHOLD
    ): Boolean {
        if (houseSystem == HouseSystem.WHOLE_SIGN || houseCusps.size < HOUSE_COUNT) {
            return false
        }
        val normalizedLong = normalizeDegree(longitude)
        val boundaries = computeHouseBoundaries(houseCusps, houseSystem)
        for (boundary in boundaries) {
            if (angularDistance(normalizedLong, boundary) <= threshold) {
                return true
            }
        }
        return false
    }

    fun findClosestHouse(longitude: Double, houseCusps: DoubleArray): Int {
        val normalizedLong = normalizeDegree(longitude)
        var closestHouse = 1
        var minDistance = DEGREES_PER_CIRCLE

        for (houseNum in 1..HOUSE_COUNT) {
            val cusp = normalizeDegree(houseCusps[houseNum - 1])
            val distance = angularDistance(normalizedLong, cusp)
            if (distance < minDistance) {
                minDistance = distance
                closestHouse = houseNum
            }
        }
        return closestHouse
    }

    private fun normalizeDegree(degree: Double): Double {
        var result = degree % DEGREES_PER_CIRCLE
        if (result < 0.0) result += DEGREES_PER_CIRCLE
        return result
    }

    private fun angularDistance(deg1: Double, deg2: Double): Double {
        val diff = abs(normalizeDegree(deg1) - normalizeDegree(deg2))
        return if (diff > 180.0) DEGREES_PER_CIRCLE - diff else diff
    }
}
