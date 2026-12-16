package com.jyotish.sakha.ephemeris

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Shared utility functions for Dasha calculations.
 *
 * This object provides common constants and functions used across
 * different Dasha calculation systems (Vimshottari, Ashtottari, Yogini,
 * Kalachakra, Shoola, and Chara).
 */
object DashaUtils {

    enum class DashaYearBasis {
        SAVANA_360,
        JULIAN_365_25,
        TROPICAL_365_24219
    }

    /**
     * Standard math context for high-precision Dasha calculations.
     * Uses 20 decimal places with HALF_EVEN rounding (banker's rounding).
     */
    val MATH_CONTEXT = MathContext(20, RoundingMode.HALF_EVEN)

    /**
     * Savana year (360 days) often used in classical Dasha calculations.
     */
    val DAYS_PER_SAVANA_YEAR = BigDecimal("360")

    /**
     * Julian year (365.25 days), default across Astro and AstroWeb.
     */
    val DAYS_PER_JULIAN_YEAR = BigDecimal("365.25")

    /**
     * Tropical year used by many modern timing implementations.
     */
    val DAYS_PER_TROPICAL_YEAR = BigDecimal("365.24219")

    private val SECONDS_PER_DAY = BigDecimal("86400")

    private val defaultYearBasis = AtomicReference(DashaYearBasis.JULIAN_365_25)

    /**
     * Dynamically resolved days-per-year used by default in Dasha calculations.
     */
    val DAYS_PER_YEAR: BigDecimal
        get() = when (defaultYearBasis.get()) {
            DashaYearBasis.SAVANA_360 -> DAYS_PER_SAVANA_YEAR
            DashaYearBasis.JULIAN_365_25 -> DAYS_PER_JULIAN_YEAR
            DashaYearBasis.TROPICAL_365_24219 -> DAYS_PER_TROPICAL_YEAR
        }

    /**
     * Span of one Nakshatra in degrees (360 / 27 = 13.333...).
     */
    val NAKSHATRA_SPAN = BigDecimal("13.333333333333333333")

    fun setDefaultYearBasis(basis: DashaYearBasis) {
        defaultYearBasis.set(basis)
    }

    fun getDefaultYearBasis(): DashaYearBasis = defaultYearBasis.get()

    /**
     * Definition of a single period in a cyclic Dasha sequence.
     */
    data class DashaPeriodSpec<T>(
        val lord: T,
        val years: BigDecimal
    )

    /**
     * A concrete Dasha period with both its unclipped pre-birth start timestamp
     * ([fullStart], used to calculate proportionate sub-periods without birth compression)
     * and its visible birth-clipped range ([start]..[end]).
     */
    data class TimedPeriod<T>(
        val lord: T,
        val periodIndex: Int,
        val fullStart: LocalDateTime,
        val start: LocalDateTime,
        val end: LocalDateTime,
        val fullYears: BigDecimal,
        val visibleYears: BigDecimal
    )

    /**
     * Convert years (BigDecimal) to seconds for higher precision sub-day timing.
     */
    fun yearsToSeconds(years: BigDecimal, daysPerYear: BigDecimal = DAYS_PER_YEAR): Long {
        return years
            .multiply(daysPerYear, MATH_CONTEXT)
            .multiply(SECONDS_PER_DAY, MATH_CONTEXT)
            .setScale(0, RoundingMode.HALF_EVEN)
            .toLong()
    }

    /**
     * Convert seconds back to fractional years under the specified year basis.
     */
    fun secondsToYears(seconds: Long, daysPerYear: BigDecimal = DAYS_PER_YEAR): BigDecimal {
        val secondsPerYear = daysPerYear.multiply(SECONDS_PER_DAY, MATH_CONTEXT)
        if (secondsPerYear.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        return BigDecimal(seconds).divide(secondsPerYear, MATH_CONTEXT)
    }

    /**
     * Clamp a sub-period end timestamp so the final period ends on [parentEnd]
     * and intermediate periods never exceed [parentEnd].
     */
    fun clampSubPeriodEnd(
        index: Int,
        totalPeriods: Int,
        start: LocalDateTime,
        parentEnd: LocalDateTime,
        suggestedSeconds: Long
    ): LocalDateTime {
        if (index == totalPeriods - 1) return parentEnd
        val tentativeEnd = start.plusSeconds(suggestedSeconds.coerceAtLeast(0L))
        return if (tentativeEnd.isAfter(parentEnd)) parentEnd else tentativeEnd
    }

    /**
     * Build a sequence of Mahadasha periods starting from the full pre-birth start of the
     * opening lord (`birthDateTime - elapsedYears`), mirroring AstroWeb's
     * `_buildDashaSequenceFromElapsed`, while clamping visible starts at [birthDateTime]
     * and filtering out any period that ends on or before birth.
     */
    fun <T> buildPreBirthMahadashas(
        birthDateTime: LocalDateTime,
        periods: List<DashaPeriodSpec<T>>,
        startIndex: Int,
        elapsedYears: BigDecimal,
        maxCount: Int,
        endHorizon: LocalDateTime? = null,
        daysPerYear: BigDecimal = DAYS_PER_YEAR
    ): List<TimedPeriod<T>> {
        if (periods.isEmpty() || maxCount <= 0) return emptyList()

        val normalizedStartIndex = ((startIndex % periods.size) + periods.size) % periods.size
        val openingSpec = periods[normalizedStartIndex]
        val clampedElapsed = elapsedYears.coerceIn(BigDecimal.ZERO, openingSpec.years)
        val elapsedSeconds = yearsToSeconds(clampedElapsed, daysPerYear)
        val preBirthOrigin = birthDateTime.minusSeconds(elapsedSeconds)

        val result = mutableListOf<TimedPeriod<T>>()
        var runningStart = preBirthOrigin
        var cumulativeYears = BigDecimal.ZERO
        var step = 0
        val guardLimit = maxCount + periods.size

        while (result.size < maxCount && step < guardLimit) {
            val periodIndex = (normalizedStartIndex + step) % periods.size
            val spec = periods[periodIndex]
            cumulativeYears = cumulativeYears.add(spec.years, MATH_CONTEXT)
            val periodEnd = preBirthOrigin.plusSeconds(yearsToSeconds(cumulativeYears, daysPerYear))

            if (periodEnd.isAfter(birthDateTime)) {
                val visibleStart = if (runningStart.isBefore(birthDateTime)) birthDateTime else runningStart
                val visibleSeconds = ChronoUnit.SECONDS.between(visibleStart, periodEnd).coerceAtLeast(0L)
                result.add(
                    TimedPeriod(
                        lord = spec.lord,
                        periodIndex = periodIndex,
                        fullStart = runningStart,
                        start = visibleStart,
                        end = periodEnd,
                        fullYears = spec.years,
                        visibleYears = secondsToYears(visibleSeconds, daysPerYear)
                    )
                )
            }

            runningStart = periodEnd
            step++

            if (endHorizon != null && result.isNotEmpty() && runningStart.isAfter(endHorizon)) {
                break
            }
        }

        return result
    }

    /**
     * Build proportionate sub-periods (Antardasha, Pratyantardasha, etc.) over a parent's
     * full unclipped span ([parentFullStart]..[parentEnd], [parentFullYears]).
     *
     * When [clipStart] is non-null (typically `birthDateTime` for a birth-clipped parent),
     * sub-periods ending on or before [clipStart] are omitted and the first visible
     * sub-period's [TimedPeriod.start] is clamped to [clipStart].
     *
     * The final sub-period always ends on exact [parentEnd] with zero gap.
     */
    fun <T> buildSubPeriods(
        parentFullStart: LocalDateTime,
        parentEnd: LocalDateTime,
        parentFullYears: BigDecimal,
        periods: List<DashaPeriodSpec<T>>,
        startIndex: Int,
        totalCycleYears: BigDecimal = periods.fold(BigDecimal.ZERO) { acc, spec -> acc.add(spec.years, MATH_CONTEXT) },
        clipStart: LocalDateTime? = null,
        daysPerYear: BigDecimal = DAYS_PER_YEAR
    ): List<TimedPeriod<T>> {
        if (periods.isEmpty() ||
            parentFullYears <= BigDecimal.ZERO ||
            totalCycleYears <= BigDecimal.ZERO ||
            !parentEnd.isAfter(parentFullStart)
        ) {
            return emptyList()
        }

        val normalizedStartIndex = ((startIndex % periods.size) + periods.size) % periods.size
        val result = mutableListOf<TimedPeriod<T>>()
        var runningStart = parentFullStart
        var cumulativeProportionalYears = BigDecimal.ZERO

        for (i in periods.indices) {
            val periodIndex = (normalizedStartIndex + i) % periods.size
            val spec = periods[periodIndex]
            val proportionalYears = spec.years
                .divide(totalCycleYears, MATH_CONTEXT)
                .multiply(parentFullYears, MATH_CONTEXT)
            cumulativeProportionalYears = cumulativeProportionalYears.add(proportionalYears, MATH_CONTEXT)

            val subEnd = if (i == periods.lastIndex) {
                parentEnd
            } else {
                val targetEnd = parentFullStart.plusSeconds(
                    yearsToSeconds(cumulativeProportionalYears, daysPerYear)
                )
                when {
                    targetEnd.isAfter(parentEnd) -> parentEnd
                    targetEnd.isBefore(runningStart) -> runningStart
                    else -> targetEnd
                }
            }

            if (clipStart == null || subEnd.isAfter(clipStart)) {
                val visibleStart = if (clipStart != null && runningStart.isBefore(clipStart)) {
                    clipStart
                } else {
                    runningStart
                }
                val visibleSeconds = ChronoUnit.SECONDS.between(visibleStart, subEnd).coerceAtLeast(0L)
                result.add(
                    TimedPeriod(
                        lord = spec.lord,
                        periodIndex = periodIndex,
                        fullStart = runningStart,
                        start = visibleStart,
                        end = subEnd,
                        fullYears = proportionalYears,
                        visibleYears = secondsToYears(visibleSeconds, daysPerYear)
                    )
                )
            }

            runningStart = subEnd
        }

        return result
    }

    /**
     * Convert years (Double) to days with proper rounding.
     * Uses BigDecimal for precision, then rounds to nearest whole day.
     *
     * @param years Duration in years
     * @return Duration in days (minimum 1 day)
     */
    fun yearsToRoundedDays(years: Double): Long {
        return BigDecimal(years.toString())
            .multiply(DAYS_PER_YEAR, MATH_CONTEXT)
            .setScale(0, RoundingMode.HALF_EVEN)
            .toLong()
            .coerceAtLeast(1L)
    }

    /**
     * Convert years (BigDecimal) to days with proper rounding.
     * Maintains full precision throughout calculation.
     *
     * @param years Duration in years as BigDecimal
     * @return Duration in days (minimum 1 day)
     */
    fun yearsToRoundedDays(years: BigDecimal): Long {
        return years
            .multiply(DAYS_PER_YEAR, MATH_CONTEXT)
            .setScale(0, RoundingMode.HALF_EVEN)
            .toLong()
            .coerceAtLeast(1L)
    }

    /**
     * Extension function to coerce a BigDecimal within a range.
     * Useful for ensuring nakshatra progress is within [0, 1].
     *
     * @param min Minimum value
     * @param max Maximum value
     * @return Value coerced to be within [min, max]
     */
    fun BigDecimal.coerceIn(min: BigDecimal, max: BigDecimal): BigDecimal {
        return when {
            this < min -> min
            this > max -> max
            else -> this
        }
    }
}
