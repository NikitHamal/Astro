package com.jyotish.sakha.ephemeris.varshaphala

import android.content.Context
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.CalculationSettings
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.ephemeris.varshaphala.SolarReturnCalculator.calculateSolarReturnChart
import com.jyotish.sakha.ephemeris.varshaphala.SolarReturnCalculator.calculateSolarReturnTime
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaEvaluator.calculateMuntha
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaEvaluator.calculateTriPatakiChakra
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaEvaluator.determineYearLord
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.evaluatePlanetStrengthDescription
import swisseph.SwissEph
import java.time.LocalDate
import java.time.LocalDateTime
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.ephemeris.varshaphala.TajikaYogaCalculator
import com.jyotish.sakha.ephemeris.varshaphala.VarshaphalaHelpers.resolveZoneId

class VarshaphalaCalculator internal constructor(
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

    fun calculateVarshaphala(natalChart: VedicChart, year: Int, language: Language = Language.ENGLISH): VarshaphalaResult {
        val birthDateTime = natalChart.birthData.dateTime
        val age = year - birthDateTime.year
        require(age >= 0) { "Year must be after birth year" }

        val settings = astroSettings.currentCalculationSettings()
        if (settings.ayanamsa.swissEphId != -1) {
            swissEph.swe_set_sid_mode(settings.ayanamsa.swissEphId, 0.0, 0.0)
        }

        val solarReturnTime = calculateSolarReturnTime(
            birthDateTime,
            year,
            natalChart.birthData.latitude,
            natalChart.birthData.longitude,
            natalChart.birthData.timezone,
            swissEph,
            settings
        )
        val solarReturnChart = calculateSolarReturnChart(
            solarReturnTime,
            natalChart.birthData.latitude,
            natalChart.birthData.longitude,
            natalChart.birthData.timezone,
            year,
            swissEph,
            settings
        )

        val panchaVargiyaBala = PanchaVargiyaBalaCalculator.calculateAllPanchaVargiyaBalas(solarReturnChart, language)
        val muntha = calculateMuntha(natalChart, age, solarReturnChart, language)
        val yearLord = determineYearLord(solarReturnChart, muntha, natalChart, panchaVargiyaBala)
        val yearLordHouse = solarReturnChart.planetPositions[yearLord]?.house ?: 1
        val yearLordStrength = evaluatePlanetStrengthDescription(yearLord, solarReturnChart, language)
        val yearLordDignity = getYearLordDignityDescription(yearLord, solarReturnChart, language)
        val triPatakiChakra = calculateTriPatakiChakra(solarReturnChart, language)
        val sahams = SahamCalculator.calculateSahams(solarReturnChart, language)
        val tajikaAspects = TajikaAspectAnalyzer.calculateTajikaAspects(solarReturnChart, language)
        val solarReturnVedicChart = createVedicChartFromSolarReturn(solarReturnChart, natalChart, settings)
        val tajikaYogas = TajikaYogaCalculator.calculateTajikaYogas(solarReturnVedicChart, natalChart)
        val todayInChartZone = LocalDate.now(resolveZoneId(natalChart.birthData.timezone))
        val muddaDasha = MuddaDashaCalculator.calculateMuddaDasha(
            chart = solarReturnChart,
            startDate = solarReturnTime.toLocalDate(),
            language = language,
            asOf = todayInChartZone,
            timezone = natalChart.birthData.timezone
        )
        val housePredictions = VarshaphalaInterpretationGenerator.generateHousePredictions(solarReturnChart, muntha, yearLord, language)
        val majorThemes = VarshaphalaInterpretationGenerator.identifyMajorThemes(solarReturnChart, muntha, yearLord, housePredictions, triPatakiChakra, tajikaAspects, language)
        val (favorableMonths, challengingMonths) = calculateMonthlyInfluences(solarReturnChart, solarReturnTime)
        val keyDates = calculateKeyDates(solarReturnChart, solarReturnTime, muddaDasha, language)
        val overallPrediction = VarshaphalaInterpretationGenerator.generateOverallPrediction(solarReturnChart, yearLord, muntha, tajikaAspects, housePredictions, language)
        val yearRating = VarshaphalaInterpretationGenerator.calculateYearRating(solarReturnChart, yearLord, muntha, tajikaAspects, housePredictions, language)

        return VarshaphalaResult(
            natalChart, year, age, solarReturnChart, yearLord, yearLordStrength, yearLordHouse, yearLordDignity,
            muntha, panchaVargiyaBala, triPatakiChakra, sahams, tajikaAspects, tajikaYogas, muddaDasha, housePredictions,
            majorThemes, favorableMonths, challengingMonths, overallPrediction, yearRating, keyDates
        )
    }

    private fun getYearLordDignityDescription(planet: com.jyotish.sakha.core.model.Planet, chart: SolarReturnChart, language: Language): String {
        val pos = chart.planetPositions[planet] ?: return ""
        return StringResources.get(StringKeyAnalysis.VARSHA_YEARLORD_DIGNITY_FORMAT, language, planet.getLocalizedName(language), pos.sign.getLocalizedName(language), pos.house)
    }

    private fun calculateMonthlyInfluences(chart: SolarReturnChart, solarReturnTime: LocalDateTime): Pair<List<Int>, List<Int>> {
        val fav = mutableListOf<Int>(); val chal = mutableListOf<Int>()
        val ylHouse = chart.planetPositions[chart.ascendant.ruler]?.house ?: 1
        for (i in 0..11) {
            val m = ((solarReturnTime.monthValue - 1 + i) % 12) + 1
            val h = (ylHouse + i - 1) % 12 + 1
            if (h in listOf(1, 2, 4, 5, 7, 9, 10, 11)) { if (fav.size < 4) fav.add(m) }
            else { if (chal.size < 3) chal.add(m) }
        }
        return Pair(fav, chal)
    }

    private fun calculateKeyDates(chart: SolarReturnChart, solarReturnTime: LocalDateTime, muddaDasha: List<MuddaDashaPeriod>, language: Language): List<KeyDate> {
        val dates = mutableListOf(KeyDate(solarReturnTime.toLocalDate(), StringResources.get(StringKeyAnalysis.VARSHA_EVENT_SOLAR_RETURN, language), KeyDateType.IMPORTANT, StringResources.get(StringKeyAnalysis.VARSHA_EVENT_SOLAR_RETURN_DESC, language)))
        muddaDasha.forEach { dates.add(KeyDate(it.startDate, StringResources.get(StringKeyAnalysis.VARSHA_EVENT_DASHA_BEGINS, language, it.planet.getLocalizedName(language)), if (it.planetStrength in listOf(StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_EXALTED, language), StringResources.get(StringKeyAnalysis.VARSHA_STRENGTH_STRONG, language))) KeyDateType.FAVORABLE else KeyDateType.IMPORTANT, StringResources.get(StringKeyAnalysis.VARSHA_EVENT_DASHA_BEGINS_DESC, language, it.planet.getLocalizedName(language), it.days))) }
        return dates.sortedBy { it.date }.take(15)
    }

    fun close() { swissEph.swe_close() }

    internal fun createVedicChartFromSolarReturn(
        srChart: SolarReturnChart,
        natalChart: VedicChart,
        settings: CalculationSettings = astroSettings.currentCalculationSettings()
    ): VedicChart {
        val mappedPositions = srChart.planetPositions.map { (planet, pos) ->
            val (nakshatra, _) = Nakshatra.fromLongitude(pos.longitude)
            val degreeInSign = pos.longitude % 30.0
            val d = degreeInSign.toInt().toDouble()
            val m = ((degreeInSign - d) * 60).toInt().toDouble()
            val s = ((((degreeInSign - d) * 60) - m) * 60).toInt().toDouble()

            PlanetPosition(
                planet = planet,
                longitude = pos.longitude,
                latitude = 0.0,
                distance = 0.0,
                speed = pos.speed,
                sign = pos.sign,
                degree = d,
                minutes = m,
                seconds = s,
                isRetrograde = pos.isRetrograde,
                nakshatra = nakshatra,
                nakshatraPada = pos.nakshatraPada,
                house = pos.house,
                isOnHouseCusp = false
            )
        }
        
        return VedicChart(
            id = 0,
            birthData = natalChart.birthData.copy(dateTime = srChart.solarReturnTime),
            julianDay = srChart.julianDay,
            ayanamsa = srChart.ayanamsa,
            ayanamsaName = settings.ayanamsa.name,
            ascendant = srChart.ascendantDegree + (srChart.ascendant.ordinal * 30.0),
            midheaven = srChart.midheaven,
            planetPositions = mappedPositions,
            houseCusps = srChart.houseCusps,
            houseSystem = HouseSystem.WHOLE_SIGN
        )
    }
}


