package com.jyotish.sakha.ephemeris.shoola

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyDosha
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.DashaUtils
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaEvaluator.assessHealthSeverity
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaEvaluator.assessPeriodNature
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaEvaluator.calculateLongevityAssessment
import com.jyotish.sakha.ephemeris.shoola.ShoolaHelpers.aspectsPoint
import com.jyotish.sakha.ephemeris.shoola.ShoolaTriMurtiAnalyzer.calculateTriMurti
import java.math.BigDecimal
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
        val startSign = chart.planetPositions.find { it.planet == triMurti.rudra }
            ?.let { ZodiacSign.fromLongitude(it.longitude) } ?: ascendantSign

        val direction = if (startSign.number % 2 == 1) DashaDirection.DIRECT else DashaDirection.REVERSE
        return startSign to direction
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
        val signDashaYearsBd = BigDecimal(SIGN_DASHA_YEARS.toString())

        for ((index, sign) in signSequence.withIndex()) {
            val cumulativeYears = signDashaYearsBd.multiply(BigDecimal(index + 1), DashaUtils.MATH_CONTEXT)
            val endDate = birthDateTime.plusSeconds(DashaUtils.yearsToSeconds(cumulativeYears))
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
        val signSequence = getProgression(mahadasha.sign, DashaDirection.DIRECT)
        val periodSpecs = signSequence.map { sign ->
            DashaUtils.DashaPeriodSpec(sign, BigDecimal.ONE)
        }

        // Each antardasha in a 9-year dasha lasts 1/12th of the Mahadasha (9 months),
        // computed in second precision and clamped so the final antardasha ends on exact mahadasha.endDate.
        val timedAntardashas = DashaUtils.buildSubPeriods(
            parentFullStart = mahadasha.startDate,
            parentEnd = mahadasha.endDate,
            parentFullYears = BigDecimal(mahadasha.durationYears.toString()),
            periods = periodSpecs,
            startIndex = 0,
            totalCycleYears = BigDecimal(signSequence.size)
        )

        return timedAntardashas.map { ad ->
            val sign = ad.lord
            val isCurrent = !asOf.isBefore(ad.start) && asOf.isBefore(ad.end)

            ShoolaAntardasha(
                sign = sign,
                signLord = sign.ruler,
                startDate = ad.start,
                endDate = ad.end,
                durationMonths = SIGN_DASHA_YEARS,
                nature = assessPeriodNature(chart, sign, triMurti),
                healthSeverity = assessHealthSeverity(chart, sign, triMurti),
                isCurrent = isCurrent,
                interpretation = "Sub-period",
                interpretationNe = "उप-अवधि"
            )
        }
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
