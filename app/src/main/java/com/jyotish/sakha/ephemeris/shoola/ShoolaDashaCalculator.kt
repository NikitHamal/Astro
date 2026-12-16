package com.jyotish.sakha.ephemeris.shoola

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaEvaluator.assessHealthSeverity
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaEvaluator.assessPeriodNature
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaEvaluator.calculateLongevityAssessment
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.aspectsPoint
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.countBeneficAspects
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.countMaleficAspects
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.isDebilitated
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.isExalted
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.isOwnSign
import com.jyotish.sakha.ephemeris.shoola.ShoolaTriMurtiAnalyzer.calculateTriMurti
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

object ShoolaDashaCalculator {

    private const val SIGN_DASHA_YEARS = 9.0

    fun calculateShoolaDasha(chart: VedicChart): ShoolaDashaResult? {
        if (chart.planetPositions.isEmpty()) return null

        val now = LocalDateTime.now(resolveZoneId(chart.birthData.timezone))
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val birthDateTime = chart.birthData.dateTime
        val triMurti = calculateTriMurti(chart, ascendantSign)
        val (startSign, direction) = determineStart(chart, ascendantSign, triMurti)

        val mahadashas = calculateMahadashas(chart, startSign, direction, birthDateTime, triMurti, now)
        val currentMahadasha = mahadashas.find { it.isCurrent }
        val antardashas = currentMahadasha?.let { calculateAntardashas(chart, it, triMurti, now) } ?: emptyList()

        val vulnerabilities = identifyHealthVulnerabilities(chart, mahadashas, triMurti)
        val longevity = calculateLongevityAssessment(chart, triMurti, ascendantSign)
        val applicability = calculateApplicability(chart, triMurti)

        return ShoolaDashaResult(
            triMurti = triMurti,
            startingSign = startSign,
            dashaDirection = direction,
            mahadashas = mahadashas,
            currentMahadasha = currentMahadasha,
            currentAntardasha = antardashas.find { it.isCurrent },
            antardashas = antardashas,
            healthVulnerabilities = vulnerabilities,
            upcomingCriticalPeriods = vulnerabilities.filter { it.startDate.isAfter(now) }.take(5),
            longevityAssessment = longevity,
            remedies = generateRemedies(triMurti, currentMahadasha),
            overallAssessment = StringResources.get(StringKeyDosha.SHOOLA_SUMMARY_EN, Language.ENGLISH),
            overallAssessmentNe = StringResources.get(StringKeyDosha.SHOOLA_SUMMARY_NE, Language.NEPALI),
            systemApplicability = applicability
        )
    }

    private fun determineStart(
        chart: VedicChart,
        ascendantSign: ZodiacSign,
        triMurti: TriMurtiAnalysis
    ): Pair<ZodiacSign, DashaDirection> {
        val firstHouseSign = ascendantSign
        val seventhHouseSign = ZodiacSign.entries[(ascendantSign.number - 1 + 6) % 12]

        val startSign = selectStrongerSign(chart, firstHouseSign, seventhHouseSign)
        val isDayBirth = isDayBirth(chart, ascendantSign)
        val isOddSign = startSign.number % 2 == 1
        val direction = if (isOddSign == isDayBirth) DashaDirection.DIRECT else DashaDirection.REVERSE
        return startSign to direction
    }

    private fun selectStrongerSign(
        chart: VedicChart,
        firstHouseSign: ZodiacSign,
        seventhHouseSign: ZodiacSign
    ): ZodiacSign {
        if (chart.planetPositions.isEmpty()) return firstHouseSign

        val firstStrength = evaluateSignStrength(chart, firstHouseSign)
        val seventhStrength = evaluateSignStrength(chart, seventhHouseSign)

        return when {
            firstStrength > seventhStrength -> firstHouseSign
            seventhStrength > firstStrength -> seventhHouseSign
            else -> breakStrengthTie(chart, firstHouseSign, seventhHouseSign)
        }
    }

    private fun evaluateSignStrength(chart: VedicChart, sign: ZodiacSign): Double {
        var strength = 0.0
        val occupants = chart.planetPositions.filter { ZodiacSign.fromLongitude(it.longitude) == sign }

        // Evaluate occupying planets and their dignities/aspects
        for (pos in occupants) {
            strength += 20.0
            if (isExalted(pos.planet, sign)) strength += 15.0
            if (isOwnSign(pos.planet, sign)) strength += 10.0
            if (isDebilitated(pos.planet, sign)) strength -= 10.0
            strength += countBeneficAspects(chart.planetPositions, pos) * 3.0
            strength -= countMaleficAspects(chart.planetPositions, pos) * 2.0
        }

        // Evaluate sign lord dignity, placement, and aspects
        val lord = sign.ruler
        val lordPos = chart.planetPositions.find { it.planet == lord }
        if (lordPos != null) {
            val lordSign = ZodiacSign.fromLongitude(lordPos.longitude)
            if (isExalted(lord, lordSign)) strength += 20.0
            if (isOwnSign(lord, lordSign)) strength += 15.0
            if (isDebilitated(lord, lordSign)) strength -= 15.0

            strength += when (lordPos.house) {
                1, 4, 7, 10 -> 10.0
                5, 9 -> 8.0
                2, 11 -> 5.0
                3 -> 2.0
                6, 8, 12 -> -5.0
                else -> 0.0
            }

            strength += countBeneficAspects(chart.planetPositions, lordPos) * 4.0
            strength -= countMaleficAspects(chart.planetPositions, lordPos) * 2.0
        }

        // Evaluate benefic aspects cast onto the sign itself
        val signMidpoint = (sign.number - 1) * 30.0 + 15.0
        val beneficAspectsOnSign = chart.planetPositions.count { pos ->
            pos.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY) &&
                ZodiacSign.fromLongitude(pos.longitude) != sign &&
                aspectsPoint(pos.planet, pos.longitude, signMidpoint)
        }
        strength += beneficAspectsOnSign * 5.0

        return strength
    }

    private fun breakStrengthTie(
        chart: VedicChart,
        firstHouseSign: ZodiacSign,
        seventhHouseSign: ZodiacSign
    ): ZodiacSign {
        val firstOccupants = chart.planetPositions.count { ZodiacSign.fromLongitude(it.longitude) == firstHouseSign }
        val seventhOccupants = chart.planetPositions.count { ZodiacSign.fromLongitude(it.longitude) == seventhHouseSign }
        if (firstOccupants != seventhOccupants) {
            return if (firstOccupants > seventhOccupants) firstHouseSign else seventhHouseSign
        }

        val firstLordDegree = chart.planetPositions.find { it.planet == firstHouseSign.ruler }
            ?.let { ((it.longitude % 30.0) + 30.0) % 30.0 }
        val seventhLordDegree = chart.planetPositions.find { it.planet == seventhHouseSign.ruler }
            ?.let { ((it.longitude % 30.0) + 30.0) % 30.0 }

        if (firstLordDegree != null && seventhLordDegree != null && firstLordDegree != seventhLordDegree) {
            return if (firstLordDegree > seventhLordDegree) firstHouseSign else seventhHouseSign
        }

        return firstHouseSign
    }

    private fun isDayBirth(chart: VedicChart, ascendantSign: ZodiacSign): Boolean {
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN } ?: return true
        val sunHouse = if (sunPos.house in 1..12) {
            sunPos.house
        } else {
            ((ZodiacSign.fromLongitude(sunPos.longitude).number - ascendantSign.number + 12) % 12) + 1
        }
        return sunHouse in 7..12
    }

    private fun calculateMahadashas(
        chart: VedicChart,
        startSign: ZodiacSign,
        direction: DashaDirection,
        birthDateTime: LocalDateTime,
        triMurti: TriMurtiAnalysis,
        asOf: LocalDateTime
    ): List<ShoolaDashaPeriod> {
        val mahadashas = mutableListOf<ShoolaDashaPeriod>()
        var currentStartDate = birthDateTime
        val signSequence = getProgression(startSign, direction)

        for (sign in signSequence) {
            val endDate = currentStartDate.plusYears(SIGN_DASHA_YEARS.toLong())
            val isCurrent = !asOf.isBefore(currentStartDate) && asOf.isBefore(endDate)

            val nature = assessPeriodNature(chart, sign, triMurti)
            val healthSeverity = assessHealthSeverity(chart, sign, triMurti)

            val progress = when {
                isCurrent -> ChronoUnit.DAYS.between(currentStartDate, asOf).toDouble() /
                        ChronoUnit.DAYS.between(currentStartDate, endDate).toDouble()
                !asOf.isBefore(endDate) -> 1.0
                else -> 0.0
            }

            mahadashas.add(
                ShoolaDashaPeriod(
                    sign = sign,
                    signLord = sign.ruler,
                    startDate = currentStartDate,
                    endDate = endDate,
                    durationYears = SIGN_DASHA_YEARS,
                    nature = nature,
                        healthSeverity = healthSeverity,
                        isCurrent = isCurrent,
                        progress = progress,
                    significantPlanets = findPlanets(chart, sign),
                    healthConcerns = emptyList(),
                    healthConcernsNe = emptyList(),
                    precautions = emptyList(),
                    precautionsNe = emptyList(),
                    interpretation = "${sign.displayName} period",
                    interpretationNe = "${sign.displayName} अवधि"
                )
            )
            currentStartDate = endDate
        }
        return mahadashas
    }

    private fun getProgression(startSign: ZodiacSign, direction: DashaDirection): List<ZodiacSign> {
        val progression = mutableListOf<ZodiacSign>()
        for (i in 0 until 12) {
            val index = if (direction == DashaDirection.DIRECT) {
                (startSign.number - 1 + i) % 12
            } else {
                (startSign.number - 1 - i + 12) % 12
            }
            progression.add(ZodiacSign.entries[index])
        }
        return progression
    }

    private fun calculateAntardashas(
        chart: VedicChart,
        mahadasha: ShoolaDashaPeriod,
        triMurti: TriMurtiAnalysis,
        asOf: LocalDateTime
    ): List<ShoolaAntardasha> {
        val antardashas = mutableListOf<ShoolaAntardasha>()
        var currentStartDate = mahadasha.startDate
        val signSequence = getProgression(mahadasha.sign, DashaDirection.DIRECT)

        // Each antardasha in a 9-year dasha lasts 9 months.
        // Standardizing to use DashaUtils.DAYS_PER_YEAR for consistency.
        val daysPerAntardasha = (com.jyotish.sakha.ephemeris.DashaUtils.DAYS_PER_YEAR.toDouble() * SIGN_DASHA_YEARS) / 12.0

        for (sign in signSequence) {
            val endDate = currentStartDate.plusDays(daysPerAntardasha.toLong())
            val isCurrent = !asOf.isBefore(currentStartDate) && asOf.isBefore(endDate)

            antardashas.add(
                ShoolaAntardasha(
                    sign = sign,
                    signLord = sign.ruler,
                    startDate = currentStartDate,
                    endDate = endDate,
                    durationMonths = SIGN_DASHA_YEARS,
                    // If SIGN_DASHA_YEARS is 9.0 (total dasha duration in years),
                    // then each sign's antardasha (1/12th of total cycle) is 9 months.
                    nature = assessPeriodNature(chart, sign, triMurti),
                    healthSeverity = assessHealthSeverity(chart, sign, triMurti),
                    isCurrent = isCurrent,
                    interpretation = "Sub-period",
                    interpretationNe = "उप-अवधि"
                )
            )
            currentStartDate = endDate
        }
        return antardashas
    }

    private fun resolveZoneId(timezone: String): ZoneId {
        return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
            ?: throw IllegalArgumentException("Invalid timezone: $timezone")
    }

    private fun findPlanets(chart: VedicChart, sign: ZodiacSign): List<Planet> = chart.planetPositions.filter { ZodiacSign.fromLongitude(it.longitude) == sign || aspectsPoint(it.planet, it.longitude, (sign.number - 1) * 30.0 + 15.0) }.map { it.planet }.distinct()

    private fun identifyHealthVulnerabilities(chart: VedicChart, m: List<ShoolaDashaPeriod>, tm: TriMurtiAnalysis): List<HealthVulnerabilityPeriod> {
        return m.filter { it.healthSeverity.level >= 3 }.map { HealthVulnerabilityPeriod(it.startDate, it.endDate, it.healthSeverity, it.sign, null, it.healthConcerns, it.healthConcernsNe, emptyList(), emptyList(), emptyList(), emptyList()) }
    }

    private fun generateRemedies(tm: TriMurtiAnalysis, curr: ShoolaDashaPeriod?): List<ShoolaRemedy> = listOf(ShoolaRemedy(tm.rudra, tm.rudraSign, RemedyType.MANTRA, "Pacify Rudra", "रुद्र शान्ति", "Om Namah Shivaya", "Lord Shiva", "भगवान शिव", "Monday", "सोमबार", 90))

    private fun calculateApplicability(chart: VedicChart, tm: TriMurtiAnalysis): Double = (60.0 + tm.rudraStrength * 20.0).coerceIn(0.0, 100.0) / 100.0
}
