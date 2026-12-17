package com.jyotish.sakha.ephemeris.varshaphala

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.DEEPTAMSHA
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.normalizeAngle
import kotlin.math.abs
import kotlin.math.min

object TajikaAspectAnalyzer {

    fun calculateTajikaAspects(chart: SolarReturnChart, language: Language): List<TajikaAspectResult> {
        val aspects = mutableListOf<TajikaAspectResult>()
        val planets = listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        val angles = listOf(0, 60, 90, 120, 180)

        for (i in planets.indices) {
            for (j in (i + 1) until planets.size) {
                val p1 = planets[i]; val p2 = planets[j]
                val pos1 = chart.planetPositions[p1] ?: continue; val pos2 = chart.planetPositions[p2] ?: continue
                val shortestDiff = shortestAngularDistance(pos1.longitude, pos2.longitude)
                val maxOrb = ((DEEPTAMSHA[p1] ?: 8.0) + (DEEPTAMSHA[p2] ?: 8.0)) / 2.0
                for (angle in angles) {
                    val effectiveOrb = abs(shortestDiff - angle)
                    if (effectiveOrb <= maxOrb) {
                        val isApplying = determineTajikaApplication(pos1.longitude, pos2.longitude, pos1.speed, pos2.speed, angle)
                        val type = determineTajikaAspectType(isApplying)
                        val strength = calculateAspectStrength(effectiveOrb, maxOrb, angle, isApplying)
                        val relatedHouses = listOf(pos1.house, pos2.house).distinct()
                        aspects.add(TajikaAspectResult(
                            type = type, planet1 = p1, planet2 = p2, planet1Longitude = pos1.longitude, planet2Longitude = pos2.longitude,
                            aspectAngle = angle, orb = effectiveOrb, isApplying = isApplying, strength = strength, relatedHouses = relatedHouses,
                            effectDescription = getAspectEffectDescription(type, p1, p2, language),
                            prediction = generateAspectPrediction(type, p1, p2, relatedHouses, language)
                        ))
                    }
                }
            }
        }
        return aspects.sortedByDescending { it.strength.weight }
    }

    private fun shortestAngularDistance(long1: Double, long2: Double): Double {
        val diff = abs(normalizeAngle(long1) - normalizeAngle(long2))
        return min(diff, 360.0 - diff)
    }

    fun determineTajikaApplication(
        long1: Double,
        long2: Double,
        speed1: Double,
        speed2: Double,
        aspectAngle: Int
    ): Boolean {
        if (speed1 == speed2) return false
        val dt = 0.001 // small forward time step in days
        val currentDist = abs(shortestAngularDistance(long1, long2) - aspectAngle)
        val nextLong1 = normalizeAngle(long1 + speed1 * dt)
        val nextLong2 = normalizeAngle(long2 + speed2 * dt)
        val nextDist = abs(shortestAngularDistance(nextLong1, nextLong2) - aspectAngle)
        return nextDist < currentDist
    }

    private fun determineTajikaAspectType(isApplying: Boolean): TajikaAspectType {
        return if (isApplying) TajikaAspectType.ITHASALA else TajikaAspectType.EASARAPHA
    }

    private fun calculateAspectStrength(orb: Double, maxOrb: Double, angle: Int, isApplying: Boolean): AspectStrength {
        val orbRatio = orb / maxOrb
        val bonus = (if (angle == 0 || angle == 120) 0.2 else if (angle == 60) 0.1 else if (angle == 90 || angle == 180) -0.1 else 0.0) + (if (isApplying) 0.1 else 0.0)
        val s = 1.0 - orbRatio + bonus
        return when { s >= 0.9 -> AspectStrength.VERY_STRONG; s >= 0.7 -> AspectStrength.STRONG; s >= 0.5 -> AspectStrength.MODERATE; s >= 0.3 -> AspectStrength.WEAK; else -> AspectStrength.VERY_WEAK }
    }

    private fun getAspectEffectDescription(type: TajikaAspectType, p1: Planet, p2: Planet, language: Language): String {
        return when (type) {
            TajikaAspectType.ITHASALA -> StringResources.get(StringKeyAnalysis.TAJIKA_ITHASALA_EFFECT, language, p1.getLocalizedName(language), p2.getLocalizedName(language))
            TajikaAspectType.EASARAPHA -> StringResources.get(StringKeyAnalysis.TAJIKA_EASARAPHA_EFFECT, language)
            TajikaAspectType.KAMBOOLA -> StringResources.get(StringKeyAnalysis.TAJIKA_KAMBOOLA_EFFECT, language)
            TajikaAspectType.RADDA -> StringResources.get(StringKeyAnalysis.TAJIKA_RADDA_EFFECT, language)
            TajikaAspectType.DURAPHA -> StringResources.get(StringKeyAnalysis.TAJIKA_DURAPHA_EFFECT, language)
            else -> StringResources.get(StringKeyAnalysis.TAJIKA_INFLUENCE_ENERGY, language, type.getDisplayName(language), if (type.isPositive) StringResources.get(StringKeyAnalysis.VARSHA_TONE_SUPPORTIVE, language) else StringResources.get(StringKeyAnalysis.VARSHA_TONE_CHALLENGING, language))
        }
    }

    private fun generateAspectPrediction(type: TajikaAspectType, p1: Planet, p2: Planet, houses: List<Int>, language: Language): String {
        val houseStr = houses.joinToString(if (language == Language.NEPALI) " र " else " and ") { if (language == Language.NEPALI) "${it}औं भाव" else "House $it" }
        return StringResources.get(StringKeyAnalysis.TAJIKA_PREDICTION_X_FOR_Y, language, type.getDisplayName(language), p1.getLocalizedName(language), p2.getLocalizedName(language), if (type.isPositive) StringResources.get(StringKeyAnalysis.VARSHA_TONE_FAVORABLE, language) else StringResources.get(StringKeyAnalysis.VARSHA_TONE_CHALLENGING, language), houseStr)
    }
}


