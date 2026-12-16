package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AstrologicalConstants
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartData
import com.jyotish.sakha.ephemeris.ShadbalaAnalysis

/**
 * Immutable evaluation context built once per [com.jyotish.sakha.ephemeris.YogaCalculator.calculateYogas] call.
 *
 * Precomputes canonical Whole-Sign Rashi houses, sign-based house distances,
 * Parivartana (mutual sign) exchanges, D-9 Navamsa signs via [DivisionalChartCalculator.calculateNavamsa],
 * and carries an optional [ShadbalaAnalysis] without coupling yoga evaluation to Android Context.
 */
data class YogaContext(
    val chart: VedicChart,
    val ascendantSign: ZodiacSign,
    val wholeSignHouses: Map<Planet, Int>,
    val wholeSignPositions: List<PlanetPosition>,
    val wholeSignChart: VedicChart,
    val positionByPlanet: Map<Planet, PlanetPosition>,
    val planetsByHouse: Map<Int, List<PlanetPosition>>,
    val houseLords: Map<Int, Planet>,
    val signHouseDistances: Map<Pair<ZodiacSign, ZodiacSign>, Int>,
    val parivartanaPairs: Set<Pair<Planet, Planet>>,
    val navamsaChart: DivisionalChartData,
    val navamsaSigns: Map<Planet, ZodiacSign>,
    val shadbalaAnalysis: ShadbalaAnalysis? = null
) {
    /** Whole-Sign house (1..12) of [planet] from Lagna sign. */
    fun houseOf(planet: Planet): Int? = wholeSignHouses[planet]

    /** Whole-Sign house (1..12) of [pos] from Lagna sign. */
    fun houseOf(pos: PlanetPosition): Int =
        wholeSignHouses[pos.planet] ?: houseDistance(pos.sign, ascendantSign)

    /** Whole-Sign normalized [PlanetPosition] for [planet]. */
    fun positionOf(planet: Planet): PlanetPosition? = positionByPlanet[planet]

    /** All planets occupying Whole-Sign [house] (1..12). */
    fun planetsInHouse(house: Int): List<PlanetPosition> = planetsByHouse[house].orEmpty()

    /** Sign-based house distance (1..12) from [referenceSign] to [targetSign]. */
    fun houseDistance(targetSign: ZodiacSign, referenceSign: ZodiacSign): Int =
        signHouseDistances[targetSign to referenceSign]
            ?: YogaHelpers.getHouseFrom(targetSign, referenceSign)

    /** Whether [p1] and [p2] are in mutual sign exchange (Parivartana). */
    fun areInExchange(p1: Planet, p2: Planet): Boolean =
        (p1 to p2) in parivartanaPairs || (p2 to p1) in parivartanaPairs

    /** D-9 Navamsa sign of [planet]. */
    fun navamsaSignOf(planet: Planet): ZodiacSign? = navamsaSigns[planet]

    /** Whether [planet] is exalted in D-9 Navamsa. */
    fun isExaltedInNavamsa(planet: Planet): Boolean {
        val d9Sign = navamsaSigns[planet] ?: return false
        return AstrologicalConstants.EXALTATION_SIGNS[planet] == d9Sign
    }

    companion object {
        private val ALL_SIGN_DISTANCES: Map<Pair<ZodiacSign, ZodiacSign>, Int> by lazy {
            buildMap(144) {
                for (ref in ZodiacSign.entries) {
                    for (target in ZodiacSign.entries) {
                        put(target to ref, YogaHelpers.getHouseFrom(target, ref))
                    }
                }
            }
        }

        fun from(chart: VedicChart, shadbalaAnalysis: ShadbalaAnalysis? = null): YogaContext {
            val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
            val houseLords = YogaHelpers.getHouseLords(ascendantSign)

            val wholeSignPositions = chart.planetPositions.map { pos ->
                val wholeSignHouse = ALL_SIGN_DISTANCES[pos.sign to ascendantSign]
                    ?: YogaHelpers.getHouseFrom(pos.sign, ascendantSign)
                if (pos.house == wholeSignHouse) pos else pos.copy(house = wholeSignHouse)
            }
            val wholeSignHouses = wholeSignPositions.associate { it.planet to it.house }
            val positionByPlanet = wholeSignPositions.associateBy { it.planet }
            val planetsByHouse = wholeSignPositions.groupBy { it.house }
            val wholeSignChart = chart.copy(planetPositions = wholeSignPositions)

            // Precompute Parivartana (mutual sign exchange) pairs
            val parivartanaPairs = buildSet {
                for (i in wholeSignPositions.indices) {
                    val p1 = wholeSignPositions[i]
                    for (j in i + 1 until wholeSignPositions.size) {
                        val p2 = wholeSignPositions[j]
                        if (p1.planet != p2.planet &&
                            p1.sign.ruler == p2.planet &&
                            p2.sign.ruler == p1.planet
                        ) {
                            add(p1.planet to p2.planet)
                        }
                    }
                }
            }

            // Precompute D-9 Navamsa signs via DivisionalChartCalculator
            val navamsaChart = DivisionalChartCalculator.calculateNavamsa(chart)
            val navamsaSigns = navamsaChart.planetPositions.associate { it.planet to it.sign }

            return YogaContext(
                chart = chart,
                ascendantSign = ascendantSign,
                wholeSignHouses = wholeSignHouses,
                wholeSignPositions = wholeSignPositions,
                wholeSignChart = wholeSignChart,
                positionByPlanet = positionByPlanet,
                planetsByHouse = planetsByHouse,
                houseLords = houseLords,
                signHouseDistances = ALL_SIGN_DISTANCES,
                parivartanaPairs = parivartanaPairs,
                navamsaChart = navamsaChart,
                navamsaSigns = navamsaSigns,
                shadbalaAnalysis = shadbalaAnalysis
            )
        }
    }
}
