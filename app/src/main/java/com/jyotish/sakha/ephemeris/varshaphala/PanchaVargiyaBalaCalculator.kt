package com.jyotish.sakha.ephemeris.varshaphala

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.EXALTATION_DEGREES
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.HADDA_LORDS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.STANDARD_ZODIAC_SIGNS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.areFriends
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.areNeutral
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.getStandardZodiacIndex
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.normalizeAngle
import kotlin.math.abs

object PanchaVargiyaBalaCalculator {

    fun calculateAllPanchaVargiyaBalas(chart: SolarReturnChart, language: Language): List<PanchaVargiyaBala> {
        return Planet.MAIN_PLANETS.filter { it != Planet.RAHU && it != Planet.KETU }
            .map { calculatePanchaVargiyaBala(it, chart, language) }
    }

    fun calculatePanchaVargiyaBala(planet: Planet, chart: SolarReturnChart, language: Language): PanchaVargiyaBala {
        val pos = chart.planetPositions[planet] ?: return PanchaVargiyaBala(
            planet, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0,
            StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_UNKNOWN, language)
        )
        val long = normalizeAngle(pos.longitude)
        val planetSignIdx = getStandardZodiacIndex(pos.sign)
        val kshetra = calculateKshetraBala(planet, pos.sign, planetSignIdx, chart)
        val uchcha = calculateUchchaBala(planet, long)
        val hadda = calculateHaddaBala(planet, pos.sign, pos.degree, planetSignIdx, chart)
        val drekkana = calculateDrekkanaBala(planet, pos.sign, pos.degree, planetSignIdx, chart)
        val navamsha = calculateNavamshaBala(planet, long, planetSignIdx, chart)
        val total = (kshetra + uchcha + hadda + drekkana + navamsha) / 4.0
        val cat = when {
            total >= 15.0 -> StringResources.get(StringKeyAnalysis.PANCHA_EXCELLENT, language)
            total >= 12.0 -> StringResources.get(StringKeyAnalysis.PANCHA_GOOD, language)
            total >= 8.0 -> StringResources.get(StringKeyAnalysis.PANCHA_AVERAGE, language)
            total >= 5.0 -> StringResources.get(StringKeyAnalysis.PANCHA_BELOW_AVERAGE, language)
            else -> StringResources.get(StringKeyAnalysis.PANCHA_WEAK, language)
        }
        return PanchaVargiyaBala(planet, kshetra, uchcha, hadda, drekkana, navamsha, total, cat)
    }

    private fun calculateKshetraBala(planet: Planet, sign: ZodiacSign, planetSignIdx: Int, chart: SolarReturnChart): Double {
        return vargaFriendshipScore(planet, sign.ruler, 30.0, planetSignIdx, chart)
    }

    private fun calculateUchchaBala(planet: Planet, longitude: Double): Double {
        val exalt = EXALTATION_DEGREES[planet] ?: return 0.0
        val diff = abs(normalizeAngle(normalizeAngle(longitude) - exalt))
        val shortest = if (diff > 180.0) 360.0 - diff else diff
        return (((180.0 - shortest) / 180.0) * 20.0).coerceIn(0.0, 20.0)
    }

    private fun calculateHaddaBala(planet: Planet, sign: ZodiacSign, degree: Double, planetSignIdx: Int, chart: SolarReturnChart): Double {
        val lord = (HADDA_LORDS[sign] ?: emptyList())
            .firstOrNull { (s, e, _) -> degree >= s && degree < e }?.third
            ?: HADDA_LORDS[sign]?.lastOrNull()?.third
            ?: return 5.0
        return vargaFriendshipScore(planet, lord, 15.0, planetSignIdx, chart)
    }

    private fun calculateDrekkanaBala(planet: Planet, sign: ZodiacSign, degree: Double, planetSignIdx: Int, chart: SolarReturnChart): Double {
        val part = when {
            degree < 10.0 -> 0
            degree < 20.0 -> 1
            else -> 2
        }
        val lord = STANDARD_ZODIAC_SIGNS[(getStandardZodiacIndex(sign) + part * 4) % 12].ruler
        return vargaFriendshipScore(planet, lord, 10.0, planetSignIdx, chart)
    }

    private fun calculateNavamshaBala(planet: Planet, longitude: Double, planetSignIdx: Int, chart: SolarReturnChart): Double {
        val signIdx = (longitude / 30.0).toInt().coerceIn(0, 11)
        val navIdx = ((longitude % 30.0) / (30.0 / 9.0)).toInt().coerceIn(0, 8)
        val start = when (signIdx % 4) { 0 -> 0; 1 -> 9; 2 -> 6; else -> 3 }
        val lord = STANDARD_ZODIAC_SIGNS[(start + navIdx) % 12].ruler
        return vargaFriendshipScore(planet, lord, 5.0, planetSignIdx, chart)
    }

    /**
     * Compound Panchadha Maitri dignity score for a Varga lord (Tajika Neelakanthi).
     * Falls back to natural friendship if lord's chart position is unavailable.
     */
    private fun vargaFriendshipScore(
        planet: Planet,
        lord: Planet,
        maxPoints: Double,
        planetSignIdx: Int,
        chart: SolarReturnChart
    ): Double {
        if (lord == planet) return maxPoints
        val natural = when {
            areFriends(planet, lord) -> 1
            areNeutral(planet, lord) -> 0
            else -> -1
        }
        val lordPos = chart.planetPositions[lord]
        if (lordPos == null) {
            return when {
                natural > 0 -> maxPoints * 0.5
                natural == 0 -> maxPoints / 3.0
                else -> maxPoints * 0.25
            }
        }
        val lordSignIdx = getStandardZodiacIndex(lordPos.sign)
        val houseFromPlanet = ((lordSignIdx - planetSignIdx + 12) % 12) + 1
        val tatkalika = if (houseFromPlanet in listOf(2, 3, 4, 10, 11, 12)) 1 else -1
        return when (natural + tatkalika) {
            2 -> maxPoints * 0.75      // Adhi Mitra (Great Friend)
            1 -> maxPoints * 0.50      // Mitra (Friend)
            0 -> maxPoints / 3.0       // Sama (Neutral)
            -1 -> maxPoints * 0.25     // Shatru (Enemy)
            else -> maxPoints * 0.125  // Adhi Shatru (Great Enemy)
        }
    }
}


