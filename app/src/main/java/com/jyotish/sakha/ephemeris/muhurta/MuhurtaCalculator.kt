package com.jyotish.sakha.ephemeris.muhurta

import android.content.Context
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.calculateJulianDay
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.calculateSunriseSunsetJD
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.getPlanetLongitude
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.getPlanetLongitudeAndSpeed
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.jdToLocalDateTime
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.jdToLocalTime
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaAstronomicalCalculator.normalizeDegrees
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaConstants.AYANAMSA_LAHIRI
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaEvaluator.calculateSpecialYogas
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaEvaluator.evaluateForActivity
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaEvaluator.evaluateMuhurta
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaPanchangaEvaluator.calculateKarana
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaPanchangaEvaluator.calculateNakshatra
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaPanchangaEvaluator.calculateTithi
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaPanchangaEvaluator.calculateYoga
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator.calculateAbhijitMuhurta
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator.calculateAllDayChoghadiya
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator.calculateAllHoras
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator.calculateAllNightChoghadiya
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator.calculateChoghadiya
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator.calculateHora
import com.jyotish.sakha.ephemeris.muhurta.MuhurtaTimeSegmentCalculator.calculateInauspiciousPeriods
import swisseph.SweConst
import swisseph.SwissEph
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.floor

class MuhurtaCalculator internal constructor(private val ephemerisPath: String) {

    constructor(context: Context) : this(context.filesDir.absolutePath + "/ephe")

    private val swissEph = SwissEph()

    init {
        swissEph.swe_set_ephe_path(ephemerisPath)
        swissEph.swe_set_sid_mode(AYANAMSA_LAHIRI, 0.0, 0.0)
    }

    fun calculateMuhurta(dateTime: LocalDateTime, latitude: Double, longitude: Double, timezone: String): MuhurtaDetails {
        val zoneId = resolveZoneId(timezone)
        val utc = ZonedDateTime.of(dateTime, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime()
        val jd = calculateJulianDay(utc)
        val (srJd, ssJd) = calculateSunriseSunsetJD(jd, latitude, longitude, swissEph)
        val sr = jdToLocalTime(srJd, zoneId)
        val ss = jdToLocalTime(ssJd, zoneId)
        val vara = calculateVara(dateTime.toLocalDate())
        val inauspiciousPeriods = calculateInauspiciousPeriods(vara, sr, ss)
        return calculateMuhurtaForSlot(
            dateTime = dateTime,
            zoneId = zoneId,
            vara = vara,
            sunrise = sr,
            sunset = ss,
            inauspiciousPeriods = inauspiciousPeriods,
            includeGeneralEvaluation = true,
            julianDay = jd
        )
    }

    private fun calculateMuhurtaForSlot(
        dateTime: LocalDateTime,
        zoneId: ZoneId,
        vara: Vara,
        sunrise: LocalTime,
        sunset: LocalTime,
        inauspiciousPeriods: InauspiciousPeriods,
        includeGeneralEvaluation: Boolean,
        julianDay: Double? = null
    ): MuhurtaDetails {
        val jd = julianDay ?: calculateJulianDay(
            ZonedDateTime.of(dateTime, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime()
        )
        val sunLong = getPlanetLongitude(SweConst.SE_SUN, jd, swissEph)
        val moonLong = getPlanetLongitude(SweConst.SE_MOON, jd, swissEph)
        val time = dateTime.toLocalTime()
        val t = calculateTithi(sunLong, moonLong)
        val n = calculateNakshatra(moonLong)
        val y = calculateYoga(sunLong, moonLong)
        val k = calculateKarana(sunLong, moonLong)
        val c = calculateChoghadiya(time, vara, sunrise, sunset)
        val h = calculateHora(time, vara, sunrise, sunset)
        val am = calculateAbhijitMuhurta(sunrise, sunset, time)
        val sy = calculateSpecialYogas(vara, t, n)
        val (score, suit, avoid, rec) = if (includeGeneralEvaluation) {
            evaluateMuhurta(vara, t, n, y, k, c, h, time, inauspiciousPeriods, am, sy, Language.ENGLISH)
        } else {
            MuhurtaEvaluator.Quadruple(0, emptyList(), emptyList(), emptyList())
        }
        return MuhurtaDetails(
            dateTime, vara, t, n, y, k, c, h, inauspiciousPeriods, am, sunrise, sunset,
            score, suit, avoid, rec, sy
        )
    }

    private fun calculateVara(date: LocalDate): Vara = Vara.entries.find { it.dayNumber == date.dayOfWeek.value % 7 } ?: Vara.SUNDAY

    fun findAuspiciousMuhurtas(activity: ActivityType, startDate: LocalDate, endDate: LocalDate, latitude: Double, longitude: Double, timezone: String, minScore: Int = 60): List<MuhurtaSearchResult> {
        require(!endDate.isBefore(startDate)) { "endDate ($endDate) must be on or after startDate ($startDate)" }
        val zoneId = resolveZoneId(timezone)
        val results = mutableListOf<MuhurtaSearchResult>()
        var current = startDate
        while (!current.isAfter(endDate)) {
            val jd = calculateJulianDay(ZonedDateTime.of(current, LocalTime.of(6, 0), zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime())
            val (srJd, ssJd) = calculateSunriseSunsetJD(jd, latitude, longitude, swissEph)
            val sr = jdToLocalTime(srJd, zoneId)
            val ss = jdToLocalTime(ssJd, zoneId)
            if (!ss.isAfter(sr)) {
                throw IllegalStateException("Invalid daylight interval for $current at lat=$latitude lon=$longitude (sunrise=$sr sunset=$ss)")
            }
            val vara = calculateVara(current)
            val inauspiciousPeriods = calculateInauspiciousPeriods(vara, sr, ss)
            var time = sr
            while (time.isBefore(ss)) {
                val slotDateTime = LocalDateTime.of(current, time)
                val m = calculateMuhurtaForSlot(
                    dateTime = slotDateTime,
                    zoneId = zoneId,
                    vara = vara,
                    sunrise = sr,
                    sunset = ss,
                    inauspiciousPeriods = inauspiciousPeriods,
                    includeGeneralEvaluation = false
                )
                val (s, r, w) = evaluateForActivity(m, activity, Language.ENGLISH)
                if (s >= minScore) {
                    results.add(
                        MuhurtaSearchResult(
                            slotDateTime, s, m.vara, m.nakshatra.nakshatra, m.tithi.name,
                            m.choghadiya.choghadiya, r, w, m.specialYogas
                        )
                    )
                }
                time = time.plusMinutes(30)
            }
            current = current.plusDays(1)
        }
        return results.sortedByDescending { it.score }.take(20)
    }

    fun getDailyChoghadiya(date: LocalDate, latitude: Double, longitude: Double, timezone: String): Pair<List<ChoghadiyaInfo>, List<ChoghadiyaInfo>> {
        val zoneId = resolveZoneId(timezone)
        val jd = calculateJulianDay(ZonedDateTime.of(date, LocalTime.NOON, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime())
        val (srJd, ssJd) = calculateSunriseSunsetJD(jd, latitude, longitude, swissEph)
        val sr = jdToLocalTime(srJd, zoneId)
        val ss = jdToLocalTime(ssJd, zoneId)

        val nextDayJd = calculateJulianDay(ZonedDateTime.of(date.plusDays(1), LocalTime.NOON, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime())
        val (nextSrJd, _) = calculateSunriseSunsetJD(nextDayJd, latitude, longitude, swissEph)
        val nextSr = jdToLocalTime(nextSrJd, zoneId)

        return calculateAllDayChoghadiya(calculateVara(date), sr, ss) to calculateAllNightChoghadiya(calculateVara(date), ss, nextSr)
    }

    fun getDailyHoras(date: LocalDate, latitude: Double, longitude: Double, timezone: String): List<Hora> {
        val zoneId = resolveZoneId(timezone)
        val jd = calculateJulianDay(ZonedDateTime.of(date, LocalTime.NOON, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime())
        val (srJd, ssJd) = calculateSunriseSunsetJD(jd, latitude, longitude, swissEph)
        val nextDayJd = calculateJulianDay(ZonedDateTime.of(date.plusDays(1), LocalTime.NOON, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime())
        val (nextSrJd, _) = calculateSunriseSunsetJD(nextDayJd, latitude, longitude, swissEph)
        return calculateAllHoras(
            calculateVara(date),
            jdToLocalTime(srJd, zoneId),
            jdToLocalTime(ssJd, zoneId),
            jdToLocalTime(nextSrJd, zoneId)
        )
    }

    fun getTithiEndTime(dateTime: LocalDateTime, latitude: Double, longitude: Double, timezone: String): LocalDateTime =
        findAngularBoundaryEndTime(dateTime, timezone, spanDegrees = 12.0, kind = PanchangaAngleKind.ELONGATION)

    fun getNakshatraEndTime(dateTime: LocalDateTime, latitude: Double, longitude: Double, timezone: String): LocalDateTime =
        findAngularBoundaryEndTime(dateTime, timezone, spanDegrees = 360.0 / 27.0, kind = PanchangaAngleKind.MOON_LONGITUDE)

    fun getYogaEndTime(dateTime: LocalDateTime, latitude: Double, longitude: Double, timezone: String): LocalDateTime =
        findAngularBoundaryEndTime(dateTime, timezone, spanDegrees = 360.0 / 27.0, kind = PanchangaAngleKind.YOGA_SUM)

    fun getKaranaEndTime(dateTime: LocalDateTime, latitude: Double, longitude: Double, timezone: String): LocalDateTime =
        findAngularBoundaryEndTime(dateTime, timezone, spanDegrees = 6.0, kind = PanchangaAngleKind.ELONGATION)

    private enum class PanchangaAngleKind { ELONGATION, MOON_LONGITUDE, YOGA_SUM }

    /**
     * Newton-Raphson root finder for Tithi, Nakshatra, Yoga, and Karana end times.
     * Converges to < 1 second in 3-5 ephemeris evaluations without any sunrise/sunset recalculation
     * (replacing the previous 5-minute brute-force scan that ran ~800 full calculateMuhurta calls per day).
     */
    private fun findAngularBoundaryEndTime(
        start: LocalDateTime,
        tz: String,
        spanDegrees: Double,
        kind: PanchangaAngleKind
    ): LocalDateTime {
        val zoneId = resolveZoneId(tz)
        val startUtc = ZonedDateTime.of(start, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime()
        val startJd = calculateJulianDay(startUtc)
        val xx = DoubleArray(6)
        val serr = StringBuffer()

        fun sampleAngleAndRate(jd: Double): Pair<Double, Double> {
            return when (kind) {
                PanchangaAngleKind.MOON_LONGITUDE -> {
                    getPlanetLongitudeAndSpeed(SweConst.SE_MOON, jd, swissEph, xx, serr)
                }
                PanchangaAngleKind.ELONGATION -> {
                    val (sunLon, sunSpd) = getPlanetLongitudeAndSpeed(SweConst.SE_SUN, jd, swissEph, xx, serr)
                    val (moonLon, moonSpd) = getPlanetLongitudeAndSpeed(SweConst.SE_MOON, jd, swissEph, xx, serr)
                    normalizeDegrees(moonLon - sunLon) to (moonSpd - sunSpd)
                }
                PanchangaAngleKind.YOGA_SUM -> {
                    val (sunLon, sunSpd) = getPlanetLongitudeAndSpeed(SweConst.SE_SUN, jd, swissEph, xx, serr)
                    val (moonLon, moonSpd) = getPlanetLongitudeAndSpeed(SweConst.SE_MOON, jd, swissEph, xx, serr)
                    normalizeDegrees(moonLon + sunLon) to (moonSpd + sunSpd)
                }
            }
        }

        val (startAngle, startRate) = sampleAngleAndRate(startJd)
        val currentBucket = floor(startAngle / spanDegrees).toInt()
        val targetAngle = normalizeDegrees((currentBucket + 1) * spanDegrees)

        var remaining = normalizeDegrees(targetAngle - startAngle)
        if (remaining < 1e-6) remaining = spanDegrees

        val safeStartRate = if (startRate > 1.0) startRate else 12.0
        var jd = startJd + (remaining / safeStartRate)
        val maxJd = startJd + 3.0 // 72 hours ceiling

        repeat(12) {
            val (angle, rate) = sampleAngleAndRate(jd)
            var diff = targetAngle - angle
            while (diff > 180.0) diff -= 360.0
            while (diff < -180.0) diff += 360.0
            if (abs(diff) < 1e-5) {
                return jdToLocalDateTime(jd, zoneId)
            }
            val safeRate = if (rate > 1.0) rate else 12.0
            val step = (diff / safeRate).coerceIn(-0.5, 0.5)
            jd = (jd + step).coerceIn(startJd, maxJd)
            if (abs(step) < 1e-5) {
                return jdToLocalDateTime(jd, zoneId)
            }
        }
        return jdToLocalDateTime(jd, zoneId)
    }

    fun getPanchangaForDate(date: LocalDate, lat: Double, lon: Double, tz: String): PanchangaData {
        val zoneId = resolveZoneId(tz)
        val jdNoon = calculateJulianDay(ZonedDateTime.of(date, LocalTime.NOON, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime())
        val (srJd, ssJd) = calculateSunriseSunsetJD(jdNoon, lat, lon, swissEph)
        val srTime = jdToLocalTime(srJd, zoneId)
        val ssTime = jdToLocalTime(ssJd, zoneId)
        val srDateTime = LocalDateTime.of(date, srTime)
        val srUtc = ZonedDateTime.of(srDateTime, zoneId).withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime()
        val vara = calculateVara(date)
        val inauspiciousPeriods = calculateInauspiciousPeriods(vara, srTime, ssTime)
        val m = calculateMuhurtaForSlot(
            dateTime = srDateTime,
            zoneId = zoneId,
            vara = vara,
            sunrise = srTime,
            sunset = ssTime,
            inauspiciousPeriods = inauspiciousPeriods,
            includeGeneralEvaluation = false,
            julianDay = calculateJulianDay(srUtc)
        )
        return PanchangaData(
            date,
            m.vara,
            m.tithi,
            getTithiEndTime(srDateTime, lat, lon, tz),
            m.nakshatra,
            getNakshatraEndTime(srDateTime, lat, lon, tz),
            m.yoga,
            getYogaEndTime(srDateTime, lat, lon, tz),
            m.karana,
            getKaranaEndTime(srDateTime, lat, lon, tz),
            m.sunrise,
            m.sunset,
            m.inauspiciousPeriods.rahukala,
            m.inauspiciousPeriods.yamaghanta,
            m.inauspiciousPeriods.gulikaKala,
            m.abhijitMuhurta,
            m.specialYogas
        )
    }

    fun close() { swissEph.swe_close() }

    private fun resolveZoneId(timezone: String): ZoneId {
        return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
            ?: throw IllegalArgumentException("Invalid timezone: $timezone")
    }
}
