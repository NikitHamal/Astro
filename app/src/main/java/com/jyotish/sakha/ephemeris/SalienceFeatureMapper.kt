package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.neural.SalienceRanker.SalienceFeatures
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.remedy.PlanetaryAnalysis
import com.jyotish.sakha.ephemeris.remedy.Remedy
import com.jyotish.sakha.ephemeris.remedy.RemedyPriority
import com.jyotish.sakha.ephemeris.yoga.Yoga
import kotlin.math.abs

/**
 * Pure read-only feature extraction mapping deterministic Vedic structures
 * (Yoga, PlanetaryInfluence, LifeArea, Remedy) to 16-dim [SalienceFeatures].
 * Never mutates any underlying astrological calculations.
 */
object SalienceFeatureMapper {

    private val NATURAL_BENEFICS = setOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
    private val NATURAL_MALEFICS = setOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU, Planet.SUN)

    fun dignityToScore(dignity: VedicAstrologyUtils.PlanetaryDignity?): Float = when (dignity) {
        VedicAstrologyUtils.PlanetaryDignity.EXALTED -> 1.0f
        VedicAstrologyUtils.PlanetaryDignity.MOOLATRIKONA -> 0.75f
        VedicAstrologyUtils.PlanetaryDignity.OWN_SIGN -> 0.6f
        VedicAstrologyUtils.PlanetaryDignity.FRIEND_SIGN -> 0.3f
        VedicAstrologyUtils.PlanetaryDignity.NEUTRAL_SIGN -> 0.0f
        VedicAstrologyUtils.PlanetaryDignity.ENEMY_SIGN -> -0.4f
        VedicAstrologyUtils.PlanetaryDignity.DEBILITATED -> -0.9f
        null -> 0.0f
    }

    fun houseToWeight(house: Int?): Float = when (house) {
        1, 5, 9, 10 -> 0.9f
        4, 7 -> 0.65f
        2, 11 -> 0.45f
        3 -> 0.15f
        6 -> -0.35f
        12 -> -0.65f
        8 -> -0.85f
        else -> 0.0f
    }

    private fun angularDistance(lonA: Double, lonB: Double): Double {
        var diff = abs(lonA - lonB) % 360.0
        if (diff > 180.0) diff = 360.0 - diff
        return diff
    }

    /**
     * Computes transit activation hits against a set of natal planets/houses.
     * Returns Triple(overallHit, beneficHit, maleficHit) in [0, 1].
     */
    private fun computeTransitHits(
        involvedPlanets: Collection<Planet>,
        natalPositions: Map<Planet, PlanetPosition>,
        transitPositions: Map<Planet, PlanetPosition>
    ): Triple<Float, Float, Float> {
        if (transitPositions.isEmpty() || involvedPlanets.isEmpty()) return Triple(0f, 0f, 0f)
        var maxHit = 0f
        var maxBen = 0f
        var maxMal = 0f

        for (targetPlanet in involvedPlanets) {
            val natalPos = natalPositions[targetPlanet] ?: continue
            for ((transitPlanet, transitPos) in transitPositions) {
                if (transitPlanet !in Planet.MAIN_PLANETS) continue
                val dist = angularDistance(transitPos.longitude, natalPos.longitude)
                val sameSign = transitPos.sign == natalPos.sign
                val opp = abs(dist - 180.0) <= 10.0
                val hit = when {
                    dist <= 8.0 -> 1.0f
                    sameSign -> 0.75f
                    opp -> 0.6f
                    else -> 0f
                }
                if (hit > 0f) {
                    if (hit > maxHit) maxHit = hit
                    if (transitPlanet in NATURAL_BENEFICS && hit > maxBen) maxBen = hit
                    if (transitPlanet in NATURAL_MALEFICS && hit > maxMal) maxMal = hit
                }
            }
        }
        return Triple(maxHit, maxBen, maxMal)
    }

    fun forYoga(
        yoga: Yoga,
        chart: VedicChart,
        dashaPeriod: DashaCalculator.DashaPeriodInfo?,
        transitPositions: Map<Planet, PlanetPosition> = emptyMap(),
        ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis? = null
    ): SalienceFeatures {
        val natalMap = chart.planetPositions.associateBy { it.planet }
        val mdPlanet = dashaPeriod?.mahadasha?.planet
        val adPlanet = dashaPeriod?.antardasha?.planet
        val pdPlanet = dashaPeriod?.pratyantardasha?.planet

        val mdMatch = if (mdPlanet != null && mdPlanet in yoga.planets) 1f else 0f
        val adMatch = if (adPlanet != null && adPlanet in yoga.planets) 1f else 0f
        val pdMatch = if (pdPlanet != null && pdPlanet in yoga.planets) 1f else 0f

        val (transitHit, transitBen, transitMal) = computeTransitHits(yoga.planets, natalMap, transitPositions)

        var dignitySum = 0f
        var dignityCount = 0
        var binduSum = 0f
        var binduCount = 0
        var retroComb = 0f
        for (p in yoga.planets) {
            val pos = natalMap[p] ?: continue
            val dig = runCatching { VedicAstrologyUtils.getDignity(pos) }.getOrNull()
            dignitySum += dignityToScore(dig)
            dignityCount++
            if (pos.isRetrograde) retroComb = maxOf(retroComb, 0.5f)
            val bav = ashtakavarga?.bhinnashtakavarga?.get(p)
            if (bav != null) {
                binduSum += (bav.getBindusForSign(pos.sign) / 8f).coerceIn(0f, 1f)
                binduCount++
            }
        }
        val avgDignity = if (dignityCount > 0) dignitySum / dignityCount else 0f
        val avgBindu = if (binduCount > 0) binduSum / binduCount else 0.5f
        val houseW = yoga.houses.map { houseToWeight(it) }.maxOrNull() ?: 0f

        return SalienceFeatures(
            staticStrength = (yoga.strengthPercentage / 100.0).toFloat().coerceIn(0f, 1f),
            mahadashaMatch = mdMatch,
            antardashaMatch = adMatch,
            pratyantardashaMatch = pdMatch,
            transitAspectHit = transitHit,
            transitBeneficHit = transitBen,
            transitMaleficHit = transitMal,
            ashtakavargaBindu = avgBindu,
            dignityScore = avgDignity,
            houseWeight = houseW,
            isAuspicious = if (yoga.isAuspicious) 1f else 0f,
            isAfflictedOrCritical = if (!yoga.isAuspicious && yoga.strengthPercentage >= 60.0) 0.7f else 0f,
            isRetrogradeOrCombust = retroComb,
            cancellationPenalty = if (yoga.cancellationFactors.isNotEmpty()) 1f else 0f,
            itemTypeRemedy = 0f,
            itemTypeTransitOrArea = 0f
        )
    }

    fun forPlanetaryInfluence(
        planet: Planet,
        strength: Int,
        isPositive: Boolean,
        houseFromMoon: Int,
        isRetrograde: Boolean,
        hasVedha: Boolean,
        ashtakavargaBindus: Int?,
        dashaPeriod: DashaCalculator.DashaPeriodInfo?
    ): SalienceFeatures {
        val mdMatch = if (dashaPeriod?.mahadasha?.planet == planet) 1f else 0f
        val adMatch = if (dashaPeriod?.antardasha?.planet == planet) 1f else 0f
        val pdMatch = if (dashaPeriod?.pratyantardasha?.planet == planet) 1f else 0f
        val staticNorm = (strength / 10.0f).coerceIn(0f, 1f)
        val binduNorm = ((ashtakavargaBindus ?: 4) / 8.0f).coerceIn(0f, 1f)

        return SalienceFeatures(
            staticStrength = staticNorm,
            mahadashaMatch = mdMatch,
            antardashaMatch = adMatch,
            pratyantardashaMatch = pdMatch,
            transitAspectHit = staticNorm,
            transitBeneficHit = if (isPositive) staticNorm else 0f,
            transitMaleficHit = if (!isPositive) staticNorm else 0f,
            ashtakavargaBindu = binduNorm,
            dignityScore = if (isPositive) 0.4f else -0.4f,
            houseWeight = houseToWeight(houseFromMoon),
            isAuspicious = if (isPositive) 1f else 0f,
            isAfflictedOrCritical = if (!isPositive && strength >= 7) 0.8f else 0f,
            isRetrogradeOrCombust = if (isRetrograde) 0.6f else 0f,
            cancellationPenalty = if (hasVedha) 0.75f else 0f,
            itemTypeRemedy = 0f,
            itemTypeTransitOrArea = 1f
        )
    }

    fun forLifeArea(
        maxPull: Double,
        areaScore: Double,
        karakas: Collection<Planet>,
        dashaPeriod: DashaCalculator.DashaPeriodInfo?
    ): SalienceFeatures {
        val mdMatch = if (dashaPeriod?.mahadasha?.planet in karakas) 1f else 0f
        val adMatch = if (dashaPeriod?.antardasha?.planet in karakas) 1f else 0f
        val pdMatch = if (dashaPeriod?.pratyantardasha?.planet in karakas) 1f else 0f
        val pullNorm = (abs(maxPull) / 2.5).toFloat().coerceIn(0f, 1f)
        val scoreNorm = ((areaScore - 1.0) / 4.0).toFloat().coerceIn(0f, 1f)

        return SalienceFeatures(
            staticStrength = scoreNorm,
            mahadashaMatch = mdMatch,
            antardashaMatch = adMatch,
            pratyantardashaMatch = pdMatch,
            transitAspectHit = pullNorm,
            transitBeneficHit = if (areaScore >= 3.2) pullNorm else 0f,
            transitMaleficHit = if (areaScore <= 2.4) pullNorm else 0f,
            ashtakavargaBindu = 0.5f,
            dignityScore = ((areaScore - 3.0) / 2.0).toFloat().coerceIn(-1f, 1f),
            houseWeight = 0.4f,
            isAuspicious = if (areaScore >= 3.0) 1f else 0f,
            isAfflictedOrCritical = if (areaScore <= 2.2) 0.75f else 0f,
            isRetrogradeOrCombust = 0f,
            cancellationPenalty = 0f,
            itemTypeRemedy = 0f,
            itemTypeTransitOrArea = 1f
        )
    }

    fun forRemedy(
        remedy: Remedy,
        analysis: PlanetaryAnalysis?,
        dashaPeriod: DashaCalculator.DashaPeriodInfo?,
        transitPositions: Map<Planet, PlanetPosition> = emptyMap(),
        natalPositions: Map<Planet, PlanetPosition> = emptyMap()
    ): SalienceFeatures {
        val planet = remedy.planet
        val mdMatch = if (planet != null && dashaPeriod?.mahadasha?.planet == planet) 1f else 0f
        val adMatch = if (planet != null && dashaPeriod?.antardasha?.planet == planet) 1f else 0f
        val pdMatch = if (planet != null && dashaPeriod?.pratyantardasha?.planet == planet) 1f else 0f

        val priorityNorm = when (remedy.priority) {
            RemedyPriority.ESSENTIAL -> 1.0f
            RemedyPriority.HIGHLY_RECOMMENDED -> 0.75f
            RemedyPriority.RECOMMENDED -> 0.5f
            RemedyPriority.OPTIONAL -> 0.25f
        }
        val severityNorm = ((analysis?.strength?.severity ?: 0) / 5.0f).coerceIn(0f, 1f)
        val staticNorm = (0.55f * priorityNorm + 0.45f * severityNorm).coerceIn(0f, 1f)

        val (transitHit, transitBen, transitMal) = if (planet != null) {
            computeTransitHits(listOf(planet), natalPositions, transitPositions)
        } else {
            Triple(0f, 0f, 0f)
        }

        val dignityScore = when {
            analysis == null -> 0f
            analysis.isExalted -> 1.0f
            analysis.isMooltrikona -> 0.75f
            analysis.isOwnSign -> 0.6f
            analysis.isFriendlySign -> 0.3f
            analysis.isEnemySign -> -0.4f
            analysis.isDebilitated -> -0.9f
            else -> 0f
        }
        val retroComb = when {
            analysis == null -> 0f
            analysis.isInGandanta || analysis.isCombust -> 0.9f
            analysis.isRetrograde -> 0.5f
            else -> 0f
        }

        return SalienceFeatures(
            staticStrength = staticNorm,
            mahadashaMatch = mdMatch,
            antardashaMatch = adMatch,
            pratyantardashaMatch = pdMatch,
            transitAspectHit = transitHit,
            transitBeneficHit = transitBen,
            transitMaleficHit = transitMal,
            ashtakavargaBindu = 0.5f,
            dignityScore = dignityScore,
            houseWeight = houseToWeight(analysis?.housePosition),
            isAuspicious = 0f,
            isAfflictedOrCritical = if (remedy.priority == RemedyPriority.ESSENTIAL || severityNorm >= 0.8f) 1.0f else severityNorm * 0.6f,
            isRetrogradeOrCombust = retroComb,
            cancellationPenalty = if (analysis?.hasNeechaBhangaRajaYoga == true) 0.4f else 0f,
            itemTypeRemedy = 1f,
            itemTypeTransitOrArea = 0f
        )
    }
}
