package com.jyotish.sakha.ephemeris.varshaphala

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.MUDDA_DASHA_PLANETS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.calculateWholeSignHouse
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.evaluatePlanetStrengthDescription
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.getStandardZodiacIndex
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.getZodiacSignFromLongitude
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.normalizeAngle

object SahamCalculator {

    private data class SahamSpec(
        val type: SahamType,
        val minuend: Double,
        val subtrahend: Double,
        val addend: Double,
        val sameDayNight: Boolean,
        val formulaStr: String
    )

    fun calculateSahamLongitude(
        minuend: Double,
        subtrahend: Double,
        addend: Double,
        isDayBirth: Boolean,
        sameDayNight: Boolean = false
    ): Double {
        val a = normalizeAngle(if (isDayBirth || sameDayNight) minuend else subtrahend)
        val b = normalizeAngle(if (isDayBirth || sameDayNight) subtrahend else minuend)
        val c = normalizeAngle(addend)
        var sahamLon = normalizeAngle(a - b + c)
        // Tajika Neelakanthi wrap-around rule: if the addend does not fall in the forward arc
        // from subtrahend to minuend, add one sign (30 degrees).
        val span = normalizeAngle(a - b)
        val offset = normalizeAngle(c - b)
        if (offset > span) {
            sahamLon = normalizeAngle(sahamLon + 30.0)
        }
        return sahamLon
    }

    fun calculateSahams(chart: SolarReturnChart, language: Language): List<SahamResult> {
        val sahams = mutableListOf<SahamResult>()
        val isDayBirth = chart.isDayBirth
        val sunLong = chart.planetPositions[Planet.SUN]?.longitude ?: 0.0
        val moonLong = chart.planetPositions[Planet.MOON]?.longitude ?: 0.0
        val marsLong = chart.planetPositions[Planet.MARS]?.longitude ?: 0.0
        val mercuryLong = chart.planetPositions[Planet.MERCURY]?.longitude ?: 0.0
        val jupiterLong = chart.planetPositions[Planet.JUPITER]?.longitude ?: 0.0
        val venusLong = chart.planetPositions[Planet.VENUS]?.longitude ?: 0.0
        val saturnLong = chart.planetPositions[Planet.SATURN]?.longitude ?: 0.0
        val ascLong = getStandardZodiacIndex(chart.ascendant) * 30.0 + chart.ascendantDegree

        val cusp2Long = normalizeAngle(ascLong + 30.0)
        val lord2 = getZodiacSignFromLongitude(cusp2Long).ruler
        val lord2Long = chart.planetPositions[lord2]?.longitude ?: cusp2Long

        val cusp8Long = normalizeAngle(ascLong + 210.0)
        val lagnaLord = chart.ascendant.ruler
        val lagnaLordLong = chart.planetPositions[lagnaLord]?.longitude ?: ascLong

        val sunSignLord = getZodiacSignFromLongitude(sunLong).ruler
        val sunSignLordLong = chart.planetPositions[sunSignLord]?.longitude ?: sunLong
        val moonSignLord = getZodiacSignFromLongitude(moonLong).ruler
        val moonSignLordLong = chart.planetPositions[moonSignLord]?.longitude ?: moonLong

        // Compute Punya Saham first since Yashas, Mitra, and Mahatmya depend on it.
        val punyaLong = calculateSahamLongitude(moonLong, sunLong, ascLong, isDayBirth)

        val samarthaMinuend = if (lagnaLord == Planet.MARS) jupiterLong else marsLong
        val samarthaSubtrahend = if (lagnaLord == Planet.MARS) marsLong else lagnaLordLong
        val samarthaFormula = if (lagnaLord == Planet.MARS) "Jupiter - Mars + Asc" else "Mars - LagnaLord + Asc"

        val karyaSiddhiSubtrahend = if (isDayBirth) sunLong else moonLong
        val karyaSiddhiAddend = if (isDayBirth) sunSignLordLong else moonSignLordLong
        val karyaSiddhiFormula = if (isDayBirth) "Saturn - Sun + SunSignLord" else "Saturn - Moon + MoonSignLord"

        val sahamSpecs = listOf(
            SahamSpec(SahamType.PUNYA, moonLong, sunLong, ascLong, false, "Moon - Sun + Asc"),
            SahamSpec(SahamType.VIDYA, sunLong, moonLong, ascLong, false, "Sun - Moon + Asc"),
            SahamSpec(SahamType.YASHAS, jupiterLong, punyaLong, ascLong, false, "Jupiter - Punya + Asc"),
            SahamSpec(SahamType.MITRA, jupiterLong, punyaLong, venusLong, false, "Jupiter - Punya + Venus"),
            SahamSpec(SahamType.MAHATMYA, punyaLong, marsLong, ascLong, false, "Punya - Mars + Asc"),
            SahamSpec(SahamType.DHANA, cusp2Long, lord2Long, ascLong, true, "Cusp2 - Lord2 + Asc"),
            SahamSpec(SahamType.KARMA, marsLong, mercuryLong, ascLong, false, "Mars - Mercury + Asc"),
            SahamSpec(SahamType.VIVAHA, venusLong, saturnLong, ascLong, false, "Venus - Saturn + Asc"),
            SahamSpec(SahamType.PUTRA, jupiterLong, moonLong, ascLong, false, "Jupiter - Moon + Asc"),
            SahamSpec(SahamType.PITRI, saturnLong, sunLong, ascLong, false, "Saturn - Sun + Asc"),
            SahamSpec(SahamType.MATRI, moonLong, venusLong, ascLong, false, "Moon - Venus + Asc"),
            SahamSpec(SahamType.BHRATRI, jupiterLong, saturnLong, ascLong, true, "Jupiter - Saturn + Asc"),
            SahamSpec(SahamType.SAMARTHA, samarthaMinuend, samarthaSubtrahend, ascLong, false, samarthaFormula),
            SahamSpec(SahamType.ASHA, saturnLong, marsLong, ascLong, false, "Saturn - Mars + Asc"),
            SahamSpec(SahamType.ROGA, ascLong, moonLong, ascLong, true, "Asc - Moon + Asc"),
            SahamSpec(SahamType.MRITYU, cusp8Long, moonLong, saturnLong, true, "Cusp8 - Moon + Saturn"),
            SahamSpec(SahamType.RAJA, sunLong, saturnLong, ascLong, false, "Sun - Saturn + Asc"),
            SahamSpec(SahamType.KARYASIDDHI, saturnLong, karyaSiddhiSubtrahend, karyaSiddhiAddend, true, karyaSiddhiFormula)
        )

        for (spec in sahamSpecs) {
            try {
                val longitude = if (spec.type == SahamType.PUNYA) {
                    punyaLong
                } else {
                    calculateSahamLongitude(spec.minuend, spec.subtrahend, spec.addend, isDayBirth, spec.sameDayNight)
                }
                val sign = getZodiacSignFromLongitude(longitude)
                val house = calculateWholeSignHouse(longitude, ascLong)
                val lord = sign.ruler
                val lordPosition = chart.planetPositions[lord]
                val lordHouse = lordPosition?.house ?: 1
                val lordStrength = evaluatePlanetStrengthDescription(lord, chart, language)
                val isActive = isSahamActive(lord, chart, house)
                sahams.add(SahamResult(
                    type = spec.type, name = spec.type.getDisplayName(Language.ENGLISH), sanskritName = spec.type.getSanskritName(Language.ENGLISH),
                    formula = spec.formulaStr, longitude = longitude, sign = sign, house = house, degree = longitude % 30.0,
                    lord = lord, lordHouse = lordHouse, lordStrength = lordStrength, interpretation = generateSahamInterpretation(spec.type, sign, house, lord, lordHouse, lordStrength, language),
                    isActive = isActive, activationPeriods = if (lord in MUDDA_DASHA_PLANETS) listOf("${lord.displayName} Mudda Dasha") else emptyList()
                ))
            } catch (e: Exception) {}
        }
        return sahams.sortedByDescending { it.isActive }
    }

    private fun isSahamActive(lord: Planet, chart: SolarReturnChart, house: Int): Boolean {
        val pos = chart.planetPositions[lord] ?: return false
        val strength = evaluatePlanetStrengthDescription(lord, chart, Language.ENGLISH)
        return ((strength in listOf("Exalted", "Strong", "Angular") && house in listOf(1, 2, 4, 5, 7, 9, 10, 11)) || (pos.house in listOf(1, 4, 5, 7, 9, 10, 11) && !pos.isRetrograde))
    }

    private fun generateSahamInterpretation(type: SahamType, sign: com.jyotish.sakha.core.model.ZodiacSign, house: Int, lord: Planet, lordHouse: Int, lordStrength: String, language: Language): String {
        val lordQuality = when (lordStrength) {
            StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_EXALTED, language), StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_STRONG, language) -> StringResources.get(StringKeyAnalysis.VARSHA_TONE_EXCELLENT, language)
            StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_MODERATE, language), StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_ANGULAR, language) -> StringResources.get(StringKeyAnalysis.VARSHA_TONE_FAVORABLE, language)
            StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_DEBILITATED, language) -> StringResources.get(StringKeyAnalysis.VARSHA_TONE_CHALLENGING, language)
            else -> StringResources.get(StringKeyAnalysis.VARSHA_TONE_BALANCED, language)
        }
        return StringResources.get(StringKeyAnalysis.VARSHA_SAHAM_RELATES, language, type.getDisplayName(language), sign.getLocalizedName(language), house, type.getDescription(language).lowercase()) +
                " " + StringResources.get(StringKeyAnalysis.VARSHA_SAHAM_LORD_SUPPORT, language, lord.getLocalizedName(language), lordHouse, lordQuality)
    }
}


