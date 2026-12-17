package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.data.preferences.SunriseDefinition
import swisseph.DblObj
import swisseph.SweConst
import swisseph.SweDate
import swisseph.SwissEph
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToLong

data class SolarDayTimes(
    val sunriseJD: Double,
    val sunsetJD: Double,
    val sunriseDateTime: LocalDateTime,
    val sunsetDateTime: LocalDateTime
) {
    val sunriseTime: LocalTime get() = sunriseDateTime.toLocalTime()
    val sunsetTime: LocalTime get() = sunsetDateTime.toLocalTime()
}

/**
 * Shared solar/lunar rise-set and Vedic weekday (Vara) helper.
 *
 * Anchors Swiss Ephemeris `swe_rise_trans` queries to local civil midnight
 * (`LocalDate.atStartOfDay(zoneId)` converted to UTC Julian Day), applies a
 * single consistent [SunriseDefinition], validates that sunrise precedes sunset
 * on the requested local calendar date, and resolves Vedic Vara from local sunrise.
 */
object SolarTimeHelper {

    private const val UNIX_EPOCH_JD = 2440587.5
    private const val MILLIS_PER_DAY = 86_400_000.0
    private const val STANDARD_PRESSURE_HPA = 1013.25
    private const val STANDARD_TEMPERATURE_C = 15.0

    private val defaultSunriseDefinition = AtomicReference(SunriseDefinition.VISIBLE_UPPER_LIMB)

    fun setDefaultSunriseDefinition(definition: SunriseDefinition) {
        defaultSunriseDefinition.set(definition)
    }

    fun getDefaultSunriseDefinition(): SunriseDefinition = defaultSunriseDefinition.get()

    fun zonedDateTimeToJulianDay(zonedDateTime: ZonedDateTime): Double {
        val utc = zonedDateTime.withZoneSameInstant(ZoneOffset.UTC)
        val decimalHours = utc.hour +
            (utc.minute / 60.0) +
            (utc.second / 3600.0) +
            (utc.nano / 3_600_000_000_000.0)
        return SweDate(
            utc.year,
            utc.monthValue,
            utc.dayOfMonth,
            decimalHours,
            SweDate.SE_GREG_CAL
        ).julDay
    }

    fun localDateTimeToJulianDay(dateTime: LocalDateTime, zoneId: ZoneId): Double {
        return zonedDateTimeToJulianDay(ZonedDateTime.of(dateTime, zoneId))
    }

    fun utcDateTimeToJulianDay(utcDateTime: LocalDateTime): Double {
        val decimalHours = utcDateTime.hour +
            (utcDateTime.minute / 60.0) +
            (utcDateTime.second / 3600.0) +
            (utcDateTime.nano / 3_600_000_000_000.0)
        return SweDate(
            utcDateTime.year,
            utcDateTime.monthValue,
            utcDateTime.dayOfMonth,
            decimalHours,
            SweDate.SE_GREG_CAL
        ).julDay
    }

    fun localCivilMidnightJD(localDate: LocalDate, zoneId: ZoneId): Double {
        return zonedDateTimeToJulianDay(localDate.atStartOfDay(zoneId))
    }

    fun jdToLocalDateTime(jd: Double, zoneId: ZoneId): LocalDateTime {
        val epochMillis = ((jd - UNIX_EPOCH_JD) * MILLIS_PER_DAY).roundToLong()
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDateTime()
    }

    fun jdToLocalTime(jd: Double, zoneId: ZoneId): LocalTime =
        jdToLocalDateTime(jd, zoneId).toLocalTime()

    fun calculateSunriseSunset(
        localDate: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        swissEph: SwissEph,
        sunriseDefinition: SunriseDefinition = getDefaultSunriseDefinition()
    ): SolarDayTimes {
        val jdMidnight = localCivilMidnightJD(localDate, zoneId)
        val sunriseJD = calculateRawRiseSetJD(
            jdStart = jdMidnight,
            latitude = latitude,
            longitude = longitude,
            bodyId = SweConst.SE_SUN,
            isRise = true,
            swissEph = swissEph,
            sunriseDefinition = sunriseDefinition
        ) ?: throw IllegalStateException(
            "Unable to calculate sunrise for $localDate at lat=$latitude lon=$longitude ($zoneId): " +
                "no sunrise event found (possible polar day or polar night)"
        )

        val sunsetJD = calculateRawRiseSetJD(
            jdStart = jdMidnight,
            latitude = latitude,
            longitude = longitude,
            bodyId = SweConst.SE_SUN,
            isRise = false,
            swissEph = swissEph,
            sunriseDefinition = sunriseDefinition
        ) ?: throw IllegalStateException(
            "Unable to calculate sunset for $localDate at lat=$latitude lon=$longitude ($zoneId): " +
                "no sunset event found (possible polar day or polar night)"
        )

        val sunriseDateTime = jdToLocalDateTime(sunriseJD, zoneId)
        val sunsetDateTime = jdToLocalDateTime(sunsetJD, zoneId)

        if (sunriseDateTime.toLocalDate() != localDate) {
            throw IllegalStateException(
                "Sunrise for $localDate at lat=$latitude lon=$longitude ($zoneId) fell on adjacent date " +
                    "${sunriseDateTime.toLocalDate()} ($sunriseDateTime; possible polar day or polar night)"
            )
        }
        if (sunsetDateTime.toLocalDate() != localDate) {
            throw IllegalStateException(
                "Sunset for $localDate at lat=$latitude lon=$longitude ($zoneId) fell on adjacent date " +
                    "${sunsetDateTime.toLocalDate()} ($sunsetDateTime; possible polar day or polar night)"
            )
        }
        if (sunriseJD >= sunsetJD) {
            throw IllegalStateException(
                "Invalid daylight interval for $localDate at lat=$latitude lon=$longitude ($zoneId): " +
                    "sunriseJD ($sunriseJD, $sunriseDateTime) must precede sunsetJD ($sunsetJD, $sunsetDateTime)"
            )
        }

        return SolarDayTimes(
            sunriseJD = sunriseJD,
            sunsetJD = sunsetJD,
            sunriseDateTime = sunriseDateTime,
            sunsetDateTime = sunsetDateTime
        )
    }

    fun calculateMoonRiseSetJD(
        localDate: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        isRise: Boolean,
        swissEph: SwissEph,
        sunriseDefinition: SunriseDefinition = getDefaultSunriseDefinition()
    ): Double? {
        val jdMidnight = localCivilMidnightJD(localDate, zoneId)
        val eventJD = calculateRawRiseSetJD(
            jdStart = jdMidnight,
            latitude = latitude,
            longitude = longitude,
            bodyId = SweConst.SE_MOON,
            isRise = isRise,
            swissEph = swissEph,
            sunriseDefinition = sunriseDefinition
        ) ?: return null

        val eventDateTime = jdToLocalDateTime(eventJD, zoneId)
        return if (eventDateTime.toLocalDate() == localDate) eventJD else null
    }

    fun resolveVedicDate(dateTime: LocalDateTime, sunriseTime: LocalTime): LocalDate {
        val localDate = dateTime.toLocalDate()
        return if (dateTime.toLocalTime().isBefore(sunriseTime)) {
            localDate.minusDays(1)
        } else {
            localDate
        }
    }

    fun resolveVedicDate(eventJD: Double, localDate: LocalDate, sunriseJD: Double): LocalDate {
        return if (eventJD < sunriseJD) localDate.minusDays(1) else localDate
    }

    fun resolveVedicDayOfWeek(dateTime: LocalDateTime, sunriseTime: LocalTime): DayOfWeek {
        return resolveVedicDate(dateTime, sunriseTime).dayOfWeek
    }

    fun resolveVedicDayOfWeek(eventJD: Double, localDate: LocalDate, sunriseJD: Double): DayOfWeek {
        return resolveVedicDate(eventJD, localDate, sunriseJD).dayOfWeek
    }

    fun getVaraLord(dayOfWeek: DayOfWeek): Planet = when (dayOfWeek) {
        DayOfWeek.SUNDAY -> Planet.SUN
        DayOfWeek.MONDAY -> Planet.MOON
        DayOfWeek.TUESDAY -> Planet.MARS
        DayOfWeek.WEDNESDAY -> Planet.MERCURY
        DayOfWeek.THURSDAY -> Planet.JUPITER
        DayOfWeek.FRIDAY -> Planet.VENUS
        DayOfWeek.SATURDAY -> Planet.SATURN
    }

    fun resolveVedicDayLord(dateTime: LocalDateTime, sunriseTime: LocalTime): Planet {
        return getVaraLord(resolveVedicDayOfWeek(dateTime, sunriseTime))
    }

    fun resolveVedicDayLord(eventJD: Double, localDate: LocalDate, sunriseJD: Double): Planet {
        return getVaraLord(resolveVedicDayOfWeek(eventJD, localDate, sunriseJD))
    }

    private fun calculateRawRiseSetJD(
        jdStart: Double,
        latitude: Double,
        longitude: Double,
        bodyId: Int,
        isRise: Boolean,
        swissEph: SwissEph,
        sunriseDefinition: SunriseDefinition
    ): Double? {
        val geopos = doubleArrayOf(longitude, latitude, 0.0)
        val tret = DblObj()
        val serr = StringBuffer()
        val baseFlag = if (isRise) SweConst.SE_CALC_RISE else SweConst.SE_CALC_SET
        val eventFlag: Int
        val atpress: Double
        val attemp: Double
        when (sunriseDefinition) {
            SunriseDefinition.VISIBLE_UPPER_LIMB -> {
                eventFlag = baseFlag
                atpress = STANDARD_PRESSURE_HPA
                attemp = STANDARD_TEMPERATURE_C
            }
            SunriseDefinition.GEOMETRIC_DISC_CENTER -> {
                eventFlag = baseFlag or SweConst.SE_BIT_DISC_CENTER or SweConst.SE_BIT_NO_REFRACTION
                atpress = 0.0
                attemp = 0.0
            }
        }
        val rc = swissEph.swe_rise_trans(
            jdStart,
            bodyId,
            null,
            SweConst.SEFLG_SWIEPH,
            eventFlag,
            geopos,
            atpress,
            attemp,
            tret,
            serr
        )
        return if (rc >= 0) tret.`val` else null
    }
}
