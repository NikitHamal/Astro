package com.astro.vajra.ephemeris.varga

import com.astro.vajra.core.common.Language
import com.astro.vajra.core.common.StringResources
import com.astro.vajra.core.model.*
import com.astro.vajra.ephemeris.DivisionalChartCalculator
import com.astro.vajra.ephemeris.DivisionalChartType
import com.astro.vajra.ephemeris.VedicAstrologyUtils

/**
 * GenericVargaAnalyzer - Provides a standardized analysis for any divisional chart
 * that doesn't have a specialized analyzer yet.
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

        // 1. Identify Vargottama planets
        val vargottamas = planetPositions.filter { pos ->
            val natalPos = chart.planetPositions.find { it.planet == pos.planet }
            natalPos != null && natalPos.sign == pos.sign
        }.map { it.planet }

        // 2. House analysis based on divisional ascendant itself rather than D1 fallback house lords.
        val houseSummaries = (1..12).map { houseNum ->
            val planetsInHouse = planetPositions.filter { it.house == houseNum }.map { it.planet }
            val houseSign = ZodiacSign.entries[(ascendantSign.ordinal + houseNum - 1) % 12]
            val houseLord = houseSign.ruler

            HouseAnalysisSummary(
                houseNumber = houseNum,
                planetsInHouse = planetsInHouse,
                status = if (planetsInHouse.isNotEmpty())
                    StringResources.get(com.astro.vajra.core.common.StringKeyAnalysis.DIVISIONAL_HOUSE_OCCUPIED, language)
                else
                    StringResources.get(com.astro.vajra.core.common.StringKeyAnalysis.DIVISIONAL_HOUSE_EMPTY, language),
                houseLord = houseLord
            )
        }

        // 3. Find dominant planet (in Kendra/Trikona and strong)
        val dominantPlanet = planetPositions
            .filter { it.house in listOf(1, 4, 7, 10, 5, 9) }
            .maxByOrNull { pos ->
                var score = 0
                if (VedicAstrologyUtils.isExalted(pos)) score += 50
                if (VedicAstrologyUtils.isInOwnSign(pos)) score += 30
                if (pos.house in listOf(1, 5, 9)) score += 15
                if (pos.house in listOf(4, 7, 10)) score += 10
                score += when (VedicAstrologyUtils.getDignity(pos)) {
                    VedicAstrologyUtils.PlanetaryDignity.FRIEND_SIGN -> 12
                    VedicAstrologyUtils.PlanetaryDignity.NEUTRAL_SIGN -> 5
                    VedicAstrologyUtils.PlanetaryDignity.ENEMY_SIGN -> -6
                    VedicAstrologyUtils.PlanetaryDignity.DEBILITATED -> -15
                    else -> 0
                }
                score
            }?.planet

        // 4. Calculate overall strength score (0-100)
        val totalPoints = planetPositions.sumOf { pos ->
            var points = 0
            if (VedicAstrologyUtils.isExalted(pos)) points += 12
            if (VedicAstrologyUtils.isInOwnSign(pos)) points += 8
            if (pos.house in listOf(1, 4, 7, 10, 5, 9)) points += 5
            points += when (VedicAstrologyUtils.getDignity(pos)) {
                VedicAstrologyUtils.PlanetaryDignity.FRIEND_SIGN -> 4
                VedicAstrologyUtils.PlanetaryDignity.NEUTRAL_SIGN -> 2
                VedicAstrologyUtils.PlanetaryDignity.ENEMY_SIGN -> -3
                VedicAstrologyUtils.PlanetaryDignity.DEBILITATED -> -6
                else -> 0
            }
            points
        }
        val vargottamaBonus = vargottamas.size * 3
        val strengthScore = ((totalPoints + vargottamaBonus) * 1.35).toInt().coerceIn(0, 100)

        // 5. Descriptions and recommendations
        val keySignifications = type.description.split(", ")
        val recommendations = mutableListOf<String>()
        if (strengthScore < 40) {
            recommendations.add(StringResources.get(com.astro.vajra.core.common.StringKeyAnalysis.DIVISIONAL_REMEDIES_DESC, language, type.shortName))
        }
        if (vargottamas.isNotEmpty()) {
            recommendations.add(StringResources.get(com.astro.vajra.core.common.StringKeyAnalysis.DIVISIONAL_STRENGTH_DESC, language, vargottamas.joinToString { it.getLocalizedName(language) }))
        }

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
}
