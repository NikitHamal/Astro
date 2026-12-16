package com.jyotish.sakha.ephemeris.varshaphala

import com.jyotish.sakha.core.model.CalculationSettings
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.SEFLG_SIDEREAL
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.SEFLG_SPEED
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaConstants.SIDEREAL_YEAR_DAYS
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.calculateJulianDay
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.calculateWholeSignHouse
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.getZodiacSignFromLongitude
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.isDayChart
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.jdToLocalDateTime
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.normalizeAngle
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.resolveZoneId
import swisseph.SweConst
import swisseph.SwissEph
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

object SolarReturnCalculator {

    private val SIDEREAL_SPEED_FLAGS = SweConst.SEFLG_SWIEPH or SEFLG_SIDEREAL or SEFLG_SPEED
    private val TROPICAL_SPEED_FLAGS = SweConst.SEFLG_SWIEPH or SEFLG_SPEED

    fun calculateSolarReturnTime(
        birthDateTime: LocalDateTime,
        targetYear: Int,
        latitude: Double,
        longitude: Double,
        timezone: String,
        swissEph: SwissEph,
        settings: CalculationSettings = CalculationSettings()
    ): LocalDateTime {
        val isSidereal = settings.ayanamsa.swissEphId != -1
        if (isSidereal) {
            swissEph.swe_set_sid_mode(settings.ayanamsa.swissEphId, 0.0, 0.0)
        }
        val calcFlags = if (isSidereal) SIDEREAL_SPEED_FLAGS else TROPICAL_SPEED_FLAGS

        val zoneId = resolveZoneId(timezone)
        val birthZoned = ZonedDateTime.of(birthDateTime, zoneId)
        val birthUtc = birthZoned.withZoneSameInstant(ZoneId.of("UTC"))
        val birthJd = calculateJulianDay(birthUtc.toLocalDateTime())
        val xx = DoubleArray(6)
        val serr = StringBuffer()
        val (natalSunLong, _) = getSunLongitudeAndSpeed(birthJd, swissEph, calcFlags, xx, serr)
        val yearsElapsed = targetYear - birthDateTime.year
        val approximateJd = birthJd + (yearsElapsed * SIDEREAL_YEAR_DAYS)
        var currentJd = approximateJd

        repeat(50) {
            val (currentSunLong, sunSpeed) = getSunLongitudeAndSpeed(currentJd, swissEph, calcFlags, xx, serr)
            var diff = natalSunLong - currentSunLong
            while (diff > 180.0) diff -= 360.0
            while (diff < -180.0) diff += 360.0
            if (abs(diff) < 0.0000001) return jdToLocalDateTime(currentJd, timezone)
            val correction = diff / sunSpeed
            currentJd += correction
            if (abs(correction) < 0.00001) return jdToLocalDateTime(currentJd, timezone)
        }
        return jdToLocalDateTime(currentJd, timezone)
    }

    private fun getSunLongitudeAndSpeed(
        julianDay: Double,
        swissEph: SwissEph,
        calcFlags: Int,
        xx: DoubleArray,
        serr: StringBuffer
    ): Pair<Double, Double> {
        serr.setLength(0)
        val rc = swissEph.swe_calc_ut(julianDay, SweConst.SE_SUN, calcFlags, xx, serr)
        if (rc < 0) {
            throw IllegalStateException("Swiss Ephemeris swe_calc_ut failed for Sun, jd=$julianDay: $serr")
        }
        val speed = if (xx[3] != 0.0) xx[3] else 0.9856
        return normalizeAngle(xx[0]) to speed
    }

    fun calculateSolarReturnChart(
        solarReturnTime: LocalDateTime,
        latitude: Double,
        longitude: Double,
        timezone: String,
        year: Int,
        swissEph: SwissEph,
        settings: CalculationSettings = CalculationSettings()
    ): SolarReturnChart {
        val isSidereal = settings.ayanamsa.swissEphId != -1
        if (isSidereal) {
            swissEph.swe_set_sid_mode(settings.ayanamsa.swissEphId, 0.0, 0.0)
        }
        val houseFlags = if (isSidereal) SEFLG_SIDEREAL else 0
        val planetFlags = if (isSidereal) SIDEREAL_SPEED_FLAGS else TROPICAL_SPEED_FLAGS
        val nodeSweId = settings.nodeType.swissEphId

        val zonedDateTime = ZonedDateTime.of(solarReturnTime, resolveZoneId(timezone))
        val utcDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of("UTC"))
        val julianDay = calculateJulianDay(utcDateTime.toLocalDateTime())
        val ayanamsa = if (isSidereal) swissEph.swe_get_ayanamsa_ut(julianDay) else 0.0
        val cusps = DoubleArray(14)
        val ascmc = DoubleArray(10)
        swissEph.swe_houses(julianDay, houseFlags, latitude, longitude, 'W'.code, cusps, ascmc)
        val houseCusps = (1..12).map { normalizeAngle(cusps[it]) }
        val ascendantDegree = normalizeAngle(cusps[1])
        val ascendant = getZodiacSignFromLongitude(ascendantDegree)
        val midheaven = normalizeAngle(ascmc[1])
        val planetPositions = mutableMapOf<Planet, SolarReturnPlanetPosition>()
        val xx = DoubleArray(6)
        val serr = StringBuffer()
        for (planet in Planet.MAIN_PLANETS) {
            if (planet == Planet.KETU) {
                val rahu = planetPositions[Planet.RAHU]
                if (rahu != null) {
                    val ketuLon = normalizeAngle(rahu.longitude + 180.0)
                    val ketuSign = getZodiacSignFromLongitude(ketuLon)
                    val ketuHouse = calculateWholeSignHouse(ketuLon, ascendantDegree)
                    val (ketuNak, ketuPada) = Nakshatra.fromLongitude(ketuLon)
                    val ketuSpeed = rahu.speed
                    planetPositions[Planet.KETU] = SolarReturnPlanetPosition(
                        longitude = ketuLon,
                        sign = ketuSign,
                        house = ketuHouse,
                        degree = ketuLon % 30.0,
                        nakshatra = ketuNak.displayName,
                        nakshatraPada = ketuPada,
                        isRetrograde = ketuSpeed < 0,
                        speed = ketuSpeed
                    )
                    continue
                }
            }
            planetPositions[planet] = calculateSolarReturnPlanetPosition(
                planet = planet,
                julianDay = julianDay,
                ascendantLongitude = ascendantDegree,
                swissEph = swissEph,
                nodeSweId = nodeSweId,
                planetFlags = planetFlags,
                xx = xx,
                serr = serr
            )
        }
        val sunPos = planetPositions[Planet.SUN]?.longitude ?: 0.0
        val isDayBirth = isDayChart(sunPos, ascendantDegree)
        val moonLong = planetPositions[Planet.MOON]?.longitude ?: 0.0
        val moonSign = getZodiacSignFromLongitude(moonLong)
        val (moonNakshatra, _) = Nakshatra.fromLongitude(moonLong)
        return SolarReturnChart(
            year = year, solarReturnTime = solarReturnTime, solarReturnTimeUtc = utcDateTime.toLocalDateTime(),
            julianDay = julianDay, planetPositions = planetPositions, ascendant = ascendant,
            ascendantDegree = ascendantDegree % 30.0, midheaven = midheaven, houseCusps = houseCusps,
            ayanamsa = ayanamsa, isDayBirth = isDayBirth, moonSign = moonSign, moonNakshatra = moonNakshatra.displayName
        )
    }

    private fun calculateSolarReturnPlanetPosition(
        planet: Planet,
        julianDay: Double,
        ascendantLongitude: Double,
        swissEph: SwissEph,
        nodeSweId: Int,
        planetFlags: Int,
        xx: DoubleArray,
        serr: StringBuffer
    ): SolarReturnPlanetPosition {
        serr.setLength(0)
        val sweId = if (planet == Planet.KETU || planet == Planet.RAHU) nodeSweId else planet.swissEphId
        val rc = swissEph.swe_calc_ut(julianDay, sweId, planetFlags, xx, serr)
        if (rc < 0) {
            throw IllegalStateException("Swiss Ephemeris swe_calc_ut failed for ${planet.name}, jd=$julianDay: $serr")
        }
        if (planet == Planet.KETU) {
            xx[0] = normalizeAngle(xx[0] + 180.0)
        }
        val longitude = normalizeAngle(xx[0])
        val sign = getZodiacSignFromLongitude(longitude)
        val house = calculateWholeSignHouse(longitude, ascendantLongitude)
        val (nakshatra, pada) = Nakshatra.fromLongitude(longitude)
        return SolarReturnPlanetPosition(
            longitude = longitude, sign = sign, house = house, degree = longitude % 30.0,
            nakshatra = nakshatra.displayName, nakshatraPada = pada, isRetrograde = xx[3] < 0, speed = xx[3]
        )
    }
}
