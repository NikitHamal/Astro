package com.jyotish.sakha.ephemeris.muhurta

import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaConstants.SEFLG_SIDEREAL
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaConstants.SEFLG_SPEED
import swisseph.*
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.floor

object MuhurtaAstronomicalCalculator {

    private val SIDEREAL_SPEED_FLAGS = SweConst.SEFLG_SWIEPH or SEFLG_SIDEREAL or SEFLG_SPEED

    fun getPlanetLongitude(planetId: Int, julianDay: Double, swissEph: SwissEph): Double {
        val xx = DoubleArray(6)
        val serr = StringBuffer()
        val rc = swissEph.swe_calc_ut(julianDay, planetId, SIDEREAL_SPEED_FLAGS, xx, serr)
        if (rc < 0) {
            throw IllegalStateException("Swiss Ephemeris swe_calc_ut failed for planetId=$planetId, jd=$julianDay: $serr")
        }
        return normalizeDegrees(xx[0])
    }

    fun getPlanetLongitudeAndSpeed(
        planetId: Int,
        julianDay: Double,
        swissEph: SwissEph,
        xx: DoubleArray = DoubleArray(6),
        serr: StringBuffer = StringBuffer()
    ): Pair<Double, Double> {
        serr.setLength(0)
        val rc = swissEph.swe_calc_ut(julianDay, planetId, SIDEREAL_SPEED_FLAGS, xx, serr)
        if (rc < 0) {
            throw IllegalStateException("Swiss Ephemeris swe_calc_ut failed for planetId=$planetId, jd=$julianDay: $serr")
        }
        return normalizeDegrees(xx[0]) to xx[3]
    }

    fun getPlanetSpeed(planetId: Int, julianDay: Double, swissEph: SwissEph): Double {
        val xx = DoubleArray(6)
        val serr = StringBuffer()
        val rc = swissEph.swe_calc_ut(julianDay, planetId, SIDEREAL_SPEED_FLAGS, xx, serr)
        if (rc < 0) {
            throw IllegalStateException("Swiss Ephemeris swe_calc_ut failed for speed, planetId=$planetId, jd=$julianDay: $serr")
        }
        return xx[3]
    }

    fun calculateSunriseSunsetJD(julianDay: Double, latitude: Double, longitude: Double, swissEph: SwissEph): Pair<Double, Double> {
        val geopos = doubleArrayOf(longitude, latitude, 0.0)
        val tret = DblObj()
        val serr = StringBuffer()
        val jdMidnight = floor(julianDay - 0.5) + 0.5
        val riseRc = swissEph.swe_rise_trans(
            jdMidnight, SweConst.SE_SUN, null, SweConst.SEFLG_SWIEPH,
            SweConst.SE_CALC_RISE or SweConst.SE_BIT_DISC_CENTER, geopos, 0.0, 0.0, tret, serr
        )
        if (riseRc < 0) {
            throw IllegalStateException("Swiss Ephemeris sunrise calculation failed at lat=$latitude lon=$longitude jd=$jdMidnight: $serr")
        }
        val sunriseJD = tret.`val`
        val setRc = swissEph.swe_rise_trans(
            jdMidnight, SweConst.SE_SUN, null, SweConst.SEFLG_SWIEPH,
            SweConst.SE_CALC_SET or SweConst.SE_BIT_DISC_CENTER, geopos, 0.0, 0.0, tret, serr
        )
        if (setRc < 0) {
            throw IllegalStateException("Swiss Ephemeris sunset calculation failed at lat=$latitude lon=$longitude jd=$jdMidnight: $serr")
        }
        val sunsetJD = tret.`val`
        return Pair(sunriseJD, sunsetJD)
    }

    fun jdToLocalDateTime(jd: Double, zoneId: ZoneId): LocalDateTime {
        val sweDate = SweDate(jd)
        val utcHour = sweDate.hour
        val h = utcHour.toInt()
        val m = ((utcHour - h) * 60).toInt()
        val s = (((utcHour - h) * 60 - m) * 60).toInt().coerceIn(0, 59)
        val utcDateTime = LocalDateTime.of(sweDate.year, sweDate.month, sweDate.day, h.coerceIn(0, 23), m.coerceIn(0, 59), s)
        return ZonedDateTime.of(utcDateTime, ZoneId.of("UTC")).withZoneSameInstant(zoneId).toLocalDateTime()
    }

    fun jdToLocalTime(jd: Double, zoneId: ZoneId): LocalTime = jdToLocalDateTime(jd, zoneId).toLocalTime()

    fun calculateJulianDay(dateTime: LocalDateTime): Double {
        val decimalHours = dateTime.hour + (dateTime.minute / 60.0) + (dateTime.second / 3600.0) + (dateTime.nano / 3600000000000.0)
        return SweDate(dateTime.year, dateTime.monthValue, dateTime.dayOfMonth, decimalHours, SweDate.SE_GREG_CAL).julDay
    }

    fun normalizeDegrees(degrees: Double): Double = VedicAstrologyUtils.normalizeDegree(degrees)
}
