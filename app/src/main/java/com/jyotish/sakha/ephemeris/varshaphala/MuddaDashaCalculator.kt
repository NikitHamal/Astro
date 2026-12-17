package com.jyotish.sakha.ephemeris.varshaphala

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.MUDDA_DASHA_PLANETS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.NAKSHATRA_SPAN_DEGREES
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.SIDEREAL_YEAR_DAYS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.STANDARD_ZODIAC_SIGNS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.VIMSHOTTARI_TOTAL_YEARS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.VIMSHOTTARI_YEARS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.getMuddaDashaDays
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.evaluatePlanetStrengthDescription
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.getHouseSignificance
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.getStandardZodiacIndex
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.normalizeAngle
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

object MuddaDashaCalculator {

    fun calculateMuddaDasha(
        chart: SolarReturnChart,
        startDate: LocalDate,
        language: Language,
        asOf: LocalDate? = null,
        timezone: String? = null,
        yearLengthDays: Double = SIDEREAL_YEAR_DAYS
    ): List<MuddaDashaPeriod> {
        val effectiveAsOf = asOf ?: LocalDate.now(resolveZoneId(timezone))
        val moonLong = normalizeAngle(chart.planetPositions[Planet.MOON]?.longitude ?: 0.0)
        val (nakshatra, _) = Nakshatra.fromLongitude(moonLong)
        val startingLord = nakshatra.ruler
        val startIndex = MUDDA_DASHA_PLANETS.indexOf(startingLord).let { if (it >= 0) it else 0 }

        // Starting nakshatra balance from Solar Return Moon position
        val nakIdx = (moonLong / NAKSHATRA_SPAN_DEGREES).toInt().coerceIn(0, 26)
        val traversedInNak = moonLong - (nakIdx * NAKSHATRA_SPAN_DEGREES)
        val remainingFraction = ((NAKSHATRA_SPAN_DEGREES - traversedInNak) / NAKSHATRA_SPAN_DEGREES).coerceIn(0.0, 1.0)

        // Build proportional sequence summing to exact yearLengthDays
        val schedule = mutableListOf<Pair<Planet, Double>>()
        val firstFullDays = getMuddaDashaDays(startingLord, yearLengthDays)
        val firstBalanceDays = firstFullDays * remainingFraction
        if (firstBalanceDays > 0.0) {
            schedule.add(startingLord to firstBalanceDays)
        }
        for (i in 1 until MUDDA_DASHA_PLANETS.size) {
            val planet = MUDDA_DASHA_PLANETS[(startIndex + i) % MUDDA_DASHA_PLANETS.size]
            schedule.add(planet to getMuddaDashaDays(planet, yearLengthDays))
        }
        val remainderDays = firstFullDays * (1.0 - remainingFraction)
        if (remainderDays > 1e-6) {
            schedule.add(startingLord to remainderDays)
        }

        val periods = mutableListOf<MuddaDashaPeriod>()
        var elapsedDays = 0.0
        var currentDate = startDate
        val finalEndDate = startDate.plusDays(yearLengthDays.roundToLong() - 1)

        for ((idx, entry) in schedule.withIndex()) {
            val (planet, durationDays) = entry
            elapsedDays += durationDays
            val isLast = idx == schedule.lastIndex
            val targetEndDate = if (isLast) {
                finalEndDate
            } else {
                startDate.plusDays(elapsedDays.roundToLong() - 1)
            }
            if (targetEndDate.isBefore(currentDate)) continue
            val endDate = if (targetEndDate.isAfter(finalEndDate)) finalEndDate else targetEndDate
            val days = (ChronoUnit.DAYS.between(currentDate, endDate).toInt() + 1).coerceAtLeast(1)
            val isCurrent = !effectiveAsOf.isBefore(currentDate) && !effectiveAsOf.isAfter(endDate)
            val strength = evaluatePlanetStrengthDescription(planet, chart, language)
            periods.add(MuddaDashaPeriod(
                planet = planet, startDate = currentDate, endDate = endDate, days = days,
                subPeriods = calculateMuddaAntardasha(planet, currentDate, endDate, language),
                planetStrength = strength, houseRuled = getHousesRuledBy(planet, chart),
                prediction = generateDashaPrediction(planet, chart, strength, language),
                keywords = getDashaKeywords(planet, chart, language), isCurrent = isCurrent,
                progressPercent = if (isCurrent) (ChronoUnit.DAYS.between(currentDate, effectiveAsOf).toFloat() / days).coerceIn(0f, 1f) else if (effectiveAsOf.isAfter(endDate)) 1f else 0f
            ))
            currentDate = endDate.plusDays(1)
            if (currentDate.isAfter(finalEndDate)) break
        }
        return periods
    }

    private fun resolveZoneId(timezone: String?): ZoneId {
        return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
            ?: ZoneOffset.UTC
    }

    private fun calculateMuddaAntardasha(mainPlanet: Planet, startDate: LocalDate, endDate: LocalDate, language: Language): List<MuddaAntardasha> {
        val totalDays = (ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1).coerceAtLeast(1)
        val subPeriods = mutableListOf<MuddaAntardasha>()
        val startIndex = MUDDA_DASHA_PLANETS.indexOf(mainPlanet).let { if (it >= 0) it else 0 }
        var currentDate = startDate
        var elapsedSubDays = 0.0

        for (i in MUDDA_DASHA_PLANETS.indices) {
            val planet = MUDDA_DASHA_PLANETS[(startIndex + i) % MUDDA_DASHA_PLANETS.size]
            val proportion = (VIMSHOTTARI_YEARS[planet] ?: 0) / VIMSHOTTARI_TOTAL_YEARS
            elapsedSubDays += totalDays * proportion
            val isLast = i == MUDDA_DASHA_PLANETS.lastIndex
            val targetEndDate = if (isLast) {
                endDate
            } else {
                startDate.plusDays(elapsedSubDays.roundToLong() - 1)
            }
            if (targetEndDate.isBefore(currentDate)) continue
            val subEndDate = if (targetEndDate.isAfter(endDate)) endDate else targetEndDate
            val actualSubDays = (ChronoUnit.DAYS.between(currentDate, subEndDate).toInt() + 1).coerceAtLeast(1)
            subPeriods.add(MuddaAntardasha(planet, currentDate, subEndDate, actualSubDays, StringResources.get(StringKeyAnalysis.VARSHA_DASHA_PERIOD_FORMAT, language, mainPlanet.getLocalizedName(language), planet.getLocalizedName(language))))
            currentDate = subEndDate.plusDays(1)
            if (currentDate.isAfter(endDate)) break
        }
        return subPeriods
    }

    private fun getHousesRuledBy(planet: Planet, chart: SolarReturnChart): List<Int> {
        val houses = mutableListOf<Int>()
        val ascIndex = getStandardZodiacIndex(chart.ascendant)
        for (i in 0..11) if (STANDARD_ZODIAC_SIGNS[(ascIndex + i) % 12].ruler == planet) houses.add(i + 1)
        return houses
    }

    private fun generateDashaPrediction(planet: Planet, chart: SolarReturnChart, strength: String, language: Language): String {
        val nature = when (planet) {
            Planet.SUN -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_SUN, language); Planet.MOON -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_MOON, language)
            Planet.MARS -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_MARS, language); Planet.MERCURY -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_MERCURY, language)
            Planet.JUPITER -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_JUPITER, language); Planet.VENUS -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_VENUS, language)
            Planet.SATURN -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_SATURN, language); Planet.RAHU -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_RAHU, language)
            Planet.KETU -> StringResources.get(StringKeyAnalysis.PLANET_NATURE_KETU, language); else -> StringResources.get(StringKeyAnalysis.VARSHA_TONE_BALANCED, language)
        }
        val quality = when (strength) {
            StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_EXALTED, language) -> StringResources.get(StringKeyAnalysis.VARSHA_DASHA_EXCEPTIONAL, language)
            StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_STRONG, language) -> StringResources.get(StringKeyAnalysis.VARSHA_DASHA_SUPPORTED, language)
            StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_DEBILITATED, language) -> StringResources.get(StringKeyAnalysis.VARSHA_DASHA_CHALLENGING, language)
            else -> StringResources.get(StringKeyAnalysis.VARSHA_DASHA_MIXED, language)
        }
        return StringResources.get(StringKeyAnalysis.VARSHA_DASHA_PREDICTION_FORMAT, language, planet.getLocalizedName(language), nature, getHouseSignificance(chart.planetPositions[planet]?.house ?: 1, language), quality)
    }

    private fun getDashaKeywords(planet: Planet, chart: SolarReturnChart, language: Language): List<String> {
        val keys = when (planet) {
            Planet.SUN -> listOf(StringKeyAnalysis.KEYWORD_LEADERSHIP, StringKeyAnalysis.KEYWORD_VITALITY, StringKeyAnalysis.KEYWORD_FATHER)
            Planet.MOON -> listOf(StringKeyAnalysis.KEYWORD_EMOTIONS, StringKeyAnalysis.KEYWORD_MOTHER, StringKeyAnalysis.KEYWORD_PUBLIC)
            Planet.MARS -> listOf(StringKeyAnalysis.KEYWORD_ACTION, StringKeyAnalysis.KEYWORD_ENERGY, StringKeyAnalysis.KEYWORD_COURAGE)
            Planet.MERCURY -> listOf(StringKeyAnalysis.KEYWORD_COMMUNICATION, StringKeyAnalysis.KEYWORD_LEARNING, StringKeyAnalysis.KEYWORD_BUSINESS)
            Planet.JUPITER -> listOf(StringKeyAnalysis.KEYWORD_WISDOM, StringKeyAnalysis.KEYWORD_GROWTH, StringKeyAnalysis.KEYWORD_FORTUNE)
            Planet.VENUS -> listOf(StringKeyAnalysis.KEYWORD_LOVE, StringKeyAnalysis.KEYWORD_ART, StringKeyAnalysis.KEYWORD_COMFORT)
            Planet.SATURN -> listOf(StringKeyAnalysis.KEYWORD_DISCIPLINE, StringKeyAnalysis.KEYWORD_KARMA, StringKeyAnalysis.KEYWORD_DELAYS)
            Planet.RAHU -> listOf(StringKeyAnalysis.KEYWORD_AMBITION, StringKeyAnalysis.KEYWORD_INNOVATION, StringKeyAnalysis.KEYWORD_FOREIGN)
            Planet.KETU -> listOf(StringKeyAnalysis.KEYWORD_SPIRITUALITY, StringKeyAnalysis.KEYWORD_DETACHMENT, StringKeyAnalysis.KEYWORD_PAST)
            else -> listOf(StringKeyAnalysis.KEYWORD_GENERAL)
        }
        return (keys.map { StringResources.get(it, language) }).take(5)
    }
}


