package com.jyotish.sakha.ephemeris.prashna

import android.content.Context
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.CalculationSettings
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.ephemeris.prashna.PrashnaConstants.DEGREES_PER_SIGN
import com.jyotish.sakha.ephemeris.prashna.PrashnaConstants.PRASHNA_HOUSE_SIGNIFICATIONS
import com.jyotish.sakha.ephemeris.prashna.PrashnaConstants.SEFLG_SIDEREAL
import com.jyotish.sakha.ephemeris.prashna.PrashnaConstants.SEFLG_SPEED
import com.jyotish.sakha.ephemeris.prashna.PrashnaHelpers.calculateJulianDay
import com.jyotish.sakha.ephemeris.prashna.PrashnaHelpers.determineHouse
import com.jyotish.sakha.ephemeris.prashna.PrashnaHelpers.normalizeDegrees
import swisseph.SwissEph
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * PrashnaCalculator - Refactored Production-grade Vedic Horary Astrology Engine
 */
class PrashnaCalculator internal constructor(
    context: Context,
    private val swissEph: SwissEph,
    private val astroSettings: AstrologySettingsManager
) {

    constructor(context: Context) : this(context, SwissEph(), AstrologySettingsManager.getInstance(context))

    constructor(
        context: Context,
        astroSettings: AstrologySettingsManager
    ) : this(context, SwissEph(), astroSettings)

    private val ephemerisPath: String = context.filesDir.absolutePath + "/ephe"

    init {
        swissEph.swe_set_ephe_path(ephemerisPath)
        val initialAyanamsa = astroSettings.ayanamsa.value
        if (initialAyanamsa.swissEphId != -1) {
            swissEph.swe_set_sid_mode(initialAyanamsa.swissEphId, 0.0, 0.0)
        }
    }

    /**
     * Generate instant Prashna chart for current moment
     */
    fun generatePrashnaChart(
        question: String,
        category: PrashnaCategory,
        latitude: Double,
        longitude: Double,
        timezone: String,
        language: Language = Language.ENGLISH,
        houseSystem: HouseSystem? = null
    ): PrashnaResult {
        val questionTime = LocalDateTime.now(resolveZoneId(timezone))
        return analyzePrashna(question, category, questionTime, latitude, longitude, timezone, language, houseSystem)
    }

    /**
     * Analyze Prashna for a specific time
     */
    fun analyzePrashna(
        question: String,
        category: PrashnaCategory,
        questionTime: LocalDateTime,
        latitude: Double,
        longitude: Double,
        timezone: String,
        language: Language = Language.ENGLISH,
        houseSystem: HouseSystem? = null
    ): PrashnaResult {
        val prashnaData = BirthData(
            name = StringResources.get(StringKeyAnalysis.PRASHNA_CHART_LABEL, language),
            dateTime = questionTime,
            latitude = latitude,
            longitude = longitude,
            timezone = timezone,
            location = StringResources.get(StringKeyAnalysis.PRASHNA_QUESTION_LOCATION, language)
        )

        val settings = astroSettings.currentCalculationSettings()
        val chart = calculatePrashnaChart(prashnaData, houseSystem ?: settings.houseSystem, settings)

        val moonAnalysis = PrashnaMoonAnalyzer.analyzeMoon(chart, questionTime, language)
        val lagnaAnalysis = PrashnaLagnaAnalyzer.analyzeLagna(chart, language)
        val houseAnalysis = PrashnaHouseAnalyzer.analyzeHouses(chart, category, language)
        val specialYogas = PrashnaYogaEvaluator.detectPrashnaYogas(chart, moonAnalysis, lagnaAnalysis, language)
        val omens = PrashnaOmenEvaluator.detectOmens(chart, questionTime, moonAnalysis, language)

        val judgment = PrashnaJudgmentEvaluator.calculateJudgment(
            chart, category, moonAnalysis, lagnaAnalysis, houseAnalysis, specialYogas, omens, language
        )

        val timingPrediction = PrashnaTimingCalculator.calculateTiming(
            chart, category, moonAnalysis, lagnaAnalysis, houseAnalysis, language
        )

        val recommendations = PrashnaInterpretationGenerator.generateRecommendations(
            judgment, moonAnalysis, lagnaAnalysis, houseAnalysis, specialYogas, language
        )

        val interpretation = PrashnaInterpretationGenerator.generateDetailedInterpretation(
            question, category, judgment, moonAnalysis, lagnaAnalysis,
            houseAnalysis, timingPrediction, specialYogas, language
        )

        val confidence = PrashnaJudgmentEvaluator.calculateConfidence(
            judgment, moonAnalysis, lagnaAnalysis, specialYogas
        )

        return PrashnaResult(
            questionTime = questionTime,
            question = question,
            category = category,
            chart = chart,
            judgment = judgment,
            moonAnalysis = moonAnalysis,
            lagnaAnalysis = lagnaAnalysis,
            houseAnalysis = houseAnalysis,
            timingPrediction = timingPrediction,
            specialYogas = specialYogas,
            omens = omens,
            recommendations = recommendations,
            detailedInterpretation = interpretation,
            confidence = confidence
        )
    }

    private fun calculatePrashnaChart(
        birthData: BirthData,
        requestedHouseSystem: HouseSystem,
        settings: CalculationSettings
    ): VedicChart {
        val zoneId = resolveZoneId(birthData.timezone)
        val zonedDateTime = ZonedDateTime.of(birthData.dateTime, zoneId)
        val utcDateTime = zonedDateTime.withZoneSameInstant(ZoneId.of("UTC")).toLocalDateTime()
        val julianDay = calculateJulianDay(utcDateTime)
        val isSidereal = settings.ayanamsa.swissEphId != -1
        if (isSidereal) {
            swissEph.swe_set_sid_mode(settings.ayanamsa.swissEphId, 0.0, 0.0)
        }
        val ayanamsa = if (isSidereal) swissEph.swe_get_ayanamsa_ut(julianDay) else 0.0
        val houseFlags = if (isSidereal) SEFLG_SIDEREAL else 0
        val planetFlags = if (isSidereal) SEFLG_SIDEREAL or SEFLG_SPEED else SEFLG_SPEED

        // Sized to include defensive index 13 access in some runtime wrappers.
        val houseCuspsArr = DoubleArray(14)
        val ascMcArr = DoubleArray(10)

        var effectiveHouseSystem = requestedHouseSystem
        val houseRc = swissEph.swe_houses(
            julianDay,
            houseFlags,
            birthData.latitude,
            birthData.longitude,
            requestedHouseSystem.code.code,
            houseCuspsArr,
            ascMcArr
        )
        if (houseRc < 0 && (requestedHouseSystem == HouseSystem.PLACIDUS || requestedHouseSystem == HouseSystem.KOCH)) {
            houseCuspsArr.fill(0.0)
            ascMcArr.fill(0.0)
            val fallbackRc = swissEph.swe_houses(
                julianDay,
                houseFlags,
                birthData.latitude,
                birthData.longitude,
                HouseSystem.PORPHYRIUS.code.code,
                houseCuspsArr,
                ascMcArr
            )
            if (fallbackRc < 0) {
                throw IllegalStateException("Swiss Ephemeris swe_houses fallback failed (code=$fallbackRc)")
            }
            effectiveHouseSystem = HouseSystem.PORPHYRIUS
        } else if (houseRc < 0) {
            throw IllegalStateException("Swiss Ephemeris swe_houses failed (code=$houseRc)")
        }

        val ascendant = ascMcArr[0]
        val houseCuspsList = (1..12).map { houseCuspsArr[it] }
        val nodeSweId = settings.nodeType.swissEphId

        val planetPositions = Planet.ALL_PLANETS.map { planet ->
            calculatePlanetPosition(
                planet = planet,
                julianDay = julianDay,
                houseCusps = houseCuspsList,
                houseSystem = effectiveHouseSystem,
                ascendant = ascendant,
                nodeSweId = nodeSweId,
                planetFlags = planetFlags
            )
        }

        return VedicChart(
            birthData = birthData,
            julianDay = julianDay,
            ayanamsa = ayanamsa,
            ayanamsaName = settings.ayanamsa.name,
            ascendant = ascendant,
            midheaven = ascMcArr[1],
            planetPositions = planetPositions,
            houseCusps = houseCuspsList,
            houseSystem = effectiveHouseSystem
        )
    }

    private fun calculatePlanetPosition(
        planet: Planet,
        julianDay: Double,
        houseCusps: List<Double>,
        houseSystem: HouseSystem,
        ascendant: Double,
        nodeSweId: Int,
        planetFlags: Int
    ): PlanetPosition {
        val xx = DoubleArray(6)
        val serr = StringBuffer()
        val sweId = if (planet == Planet.KETU || planet == Planet.RAHU) nodeSweId else planet.swissEphId

        val rc = swissEph.swe_calc_ut(julianDay, sweId, planetFlags, xx, serr)
        if (rc < 0) {
            throw IllegalStateException("Swiss Ephemeris swe_calc_ut failed for ${planet.displayName} at jd=$julianDay: $serr")
        }

        var longitude = xx[0]
        val speed = xx[3]

        if (planet == Planet.KETU) {
            longitude = normalizeDegrees(longitude + 180.0)
        }

        longitude = normalizeDegrees(longitude)
        val sign = ZodiacSign.fromLongitude(longitude)
        val degreeInSign = longitude % DEGREES_PER_SIGN
        val wholeDegrees = degreeInSign.toInt()
        val fractionalDegrees = degreeInSign - wholeDegrees
        val totalMinutes = fractionalDegrees * 60
        val wholeMinutes = totalMinutes.toInt()
        val seconds = (totalMinutes - wholeMinutes) * 60

        val (nakshatra, pada) = com.jyotish.sakha.core.model.Nakshatra.fromLongitude(longitude)
        val house = determineHouse(longitude, houseCusps, houseSystem, ascendant)

        return PlanetPosition(
            planet = planet,
            longitude = longitude,
            latitude = xx[1],
            distance = xx[2],
            speed = speed,
            sign = sign,
            degree = wholeDegrees.toDouble(),
            minutes = wholeMinutes.toDouble(),
            seconds = seconds,
            isRetrograde = speed < 0,
            nakshatra = nakshatra,
            nakshatraPada = pada,
            house = house
        )
    }

    fun getHouseSignification(house: Int): PrashnaHouseSignification? {
        return PRASHNA_HOUSE_SIGNIFICATIONS[house]
    }

    fun getQuestionCategories(): List<PrashnaCategory> {
        return PrashnaCategory.entries
    }

    fun close() {
        swissEph.swe_close()
    }

    private fun resolveZoneId(timezone: String): ZoneId {
        return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
            ?: throw IllegalArgumentException("Invalid timezone: $timezone")
    }
}

