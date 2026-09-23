package com.jyotish.sakha.ephemeris.varga

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils

/**
 * Standardized analysis for divisional charts without a custom analyzer.
 * Uses the divisional ascendant and divisional house lords rather than falling back to D1 house rulership.
 */
object GenericVargaAnalyzer {

    fun analyzeVarga(
        chart: VedicChart,
        type: DivisionalChartType,
        language: Language
    ): GenericVargaAnalysis {
        val divisionalData = DivisionalChartCalculator.calculateDivisionalChart(chart, type)
        val planetPositions = divisionalData.planetPositions
        val ascendantSign = divisionalData.ascendantSign

        val natalSignsByPlanet = chart.planetPositions.associate { it.planet to it.sign }
        val vargottamas = planetPositions.filter { natalSignsByPlanet[it.planet] == it.sign }.map { it.planet }

        val houseSummaries = (1..12).map { houseNum ->
            val planetsInHouse = planetPositions.filter { it.house == houseNum }
            val houseSign = divisionalHouseSign(ascendantSign, houseNum)
            val houseLord = houseSign.ruler
            val houseLordPos = planetPositions.firstOrNull { it.planet == houseLord }
            val strengthScore = houseStrengthScore(planetsInHouse, houseLordPos)
            val status = when {
                planetsInHouse.isNotEmpty() && strengthScore >= 68 -> "Occupied and strongly supported in ${houseSign.displayName}."
                planetsInHouse.isNotEmpty() -> "Occupied in ${houseSign.displayName} with mixed delivery."
                strengthScore >= 65 -> "Empty but protected by a capable lord in ${houseSign.displayName}."
                else -> "Quiet house in ${houseSign.displayName}; results depend on lord activation."
            }
            HouseAnalysisSummary(
                houseNumber = houseNum,
                planetsInHouse = planetsInHouse.map { it.planet },
                status = status,
                houseLord = houseLord
            )
        }

        val dominantPlanet = planetPositions.maxByOrNull { pos -> dominantPlanetScore(pos) }?.planet
        val strengthScore = planetPositions.map { dominantPlanetScore(it) }.average().toInt().coerceIn(0, 100)
        val keySignifications = type.description.split(", ")
        val recommendations = buildRecommendations(type, vargottamas, houseSummaries, dominantPlanet, language)

        return GenericVargaAnalysis(
            vargaType = type,
            planetPositions = planetPositions,
            ascendantSign = ascendantSign,
            ascendantLongitude = divisionalData.ascendantLongitude,
            dominantPlanet = dominantPlanet,
            vargottamaPlanets = vargottamas,
            houseAnalysis = houseSummaries,
            keySignifications = keySignifications,
            overallStrengthScore = strengthScore,
            description = type.getLocalizedDescription(language),
            recommendations = recommendations
        )
    }

    private fun divisionalHouseSign(ascendantSign: ZodiacSign, houseNumber: Int): ZodiacSign {
        return ZodiacSign.entries[(ascendantSign.ordinal + houseNumber - 1) % 12]
    }

    private fun houseStrengthScore(planetsInHouse: List<PlanetPosition>, houseLordPos: PlanetPosition?): Int {
        var score = 42
        score += planetsInHouse.sumOf {
            var points = 0
            if (VedicAstrologyUtils.isExalted(it)) points += 12
            if (VedicAstrologyUtils.isInOwnSign(it)) points += 10
            if (it.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)) points += 5
            if (it.planet in listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU)) points -= 4
            points
        }
        houseLordPos?.let {
            if (VedicAstrologyUtils.isExalted(it)) score += 18
            if (VedicAstrologyUtils.isInOwnSign(it)) score += 14
            if (it.house in listOf(1, 4, 5, 7, 9, 10)) score += 8
            if (it.isRetrograde) score -= 3
        }
        return score.coerceIn(10, 95)
    }

    private fun dominantPlanetScore(pos: PlanetPosition): Int {
        var score = 40
        if (VedicAstrologyUtils.isExalted(pos)) score += 24
        if (VedicAstrologyUtils.isInOwnSign(pos)) score += 18
        if (pos.house in listOf(1, 4, 5, 7, 9, 10)) score += 10
        if (pos.house in listOf(6, 8, 12)) score -= 5
        if (pos.isRetrograde) score -= 2
        return score.coerceIn(0, 100)
    }

    private fun buildRecommendations(
        type: DivisionalChartType,
        vargottamas: List<Planet>,
        houseSummaries: List<HouseAnalysisSummary>,
        dominantPlanet: Planet?,
        language: Language
    ): List<String> {
        val recommendations = mutableListOf<String>()
        if (vargottamas.isNotEmpty()) {
            recommendations += StringResources.get(
                com.jyotish.sakha.core.common.StringKeyAnalysis.DIVISIONAL_STRENGTH_DESC,
                language,
                vargottamas.joinToString { it.getLocalizedName(language) }
            )
        }
        dominantPlanet?.let {
            recommendations += "Let ${it.getLocalizedName(language)} themes lead the expression of ${type.shortName}; they carry the clearest divisional signal."
        }
        houseSummaries.filter { it.status.contains("mixed") || it.status.contains("Quiet") }.take(2).forEach {
            recommendations += "Watch house ${it.houseNumber} more by lord activation and timing than by static occupancy."
        }
        if (recommendations.isEmpty()) {
            recommendations += "This ${type.shortName} chart is structurally even; interpret it through timing windows, lord activation, and varga corroboration."
        }
        return recommendations
    }
}
