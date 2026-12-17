package com.jyotish.sakha.ephemeris.muhurta

import com.jyotish.sakha.data.preferences.SunriseDefinition
import com.jyotish.sakha.ephemeris.SolarTimeHelper
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaConstants.SEFLG_SIDEREAL
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaConstants.SEFLG_SPEED
import swisseph.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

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

    fun calculateSunriseSunsetJD(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        swissEph: SwissEph,
        sunriseDefinition: SunriseDefinition = SolarTimeHelper.getDefaultSunriseDefinition()
    ): Pair<Double, Double> {
        val solarTimes = SolarTimeHelper.calculateSunriseSunset(
            localDate = date,
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId,
            swissEph = swissEph,
            sunriseDefinition = sunriseDefinition
        )
        return solarTimes.sunriseJD to solarTimes.sunsetJD
    }

    fun calculateSunriseSunsetJD(julianDay: Double, latitude: Double, longitude: Double, swissEph: SwissEph): Pair<Double, Double> {
        val utcDate = SolarTimeHelper.jdToLocalDateTime(julianDay, ZoneOffset.UTC).toLocalDate()
        return calculateSunriseSunsetJD(utcDate, latitude, longitude, ZoneOffset.UTC, swissEph)
    }

    fun jdToLocalDateTime(jd: Double, zoneId: ZoneId): LocalDateTime =
        SolarTimeHelper.jdToLocalDateTime(jd, zoneId)

    fun jdToLocalTime(jd: Double, zoneId: ZoneId): LocalTime =
        SolarTimeHelper.jdToLocalTime(jd, zoneId)

    fun calculateJulianDay(dateTime: LocalDateTime): Double =
        SolarTimeHelper.utcDateTimeToJulianDay(dateTime)

    fun normalizeDegrees(degrees: Double): Double = VedicAstrologyUtils.normalizeDegree(degrees)
}
