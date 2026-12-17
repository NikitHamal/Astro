package com.jyotish.sakha.ephemeris

import android.util.Log
import com.jyotish.sakha.core.common.*
import com.jyotish.sakha.core.model.*
import com.jyotish.sakha.ephemeris.inference.NarrativeVoice
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Singleton
class HoroscopeCalculator private constructor(
    private val ephemerisEngine: SwissEphemerisEngine?,
    private val transitChartProvider: (BirthData) -> VedicChart,
    private val dashaCalculator: (VedicChart) -> DashaCalculator.DashaTimeline,
    private val ashtakavargaCalculator: (VedicChart) -> AshtakavargaCalculator.AshtakavargaAnalysis
) : AutoCloseable {

    @Inject
    constructor(
        ephemerisEngine: SwissEphemerisEngine
    ) : this(
        ephemerisEngine = ephemerisEngine,
        transitChartProvider = { birthData -> ephemerisEngine.calculateVedicChart(birthData) },
        dashaCalculator = { chart -> DashaCalculator.calculateDashaTimeline(chart) },
        ashtakavargaCalculator = { chart -> AshtakavargaCalculator.calculateAshtakavarga(chart) }
    )

    internal constructor(
        transitChartProvider: (BirthData) -> VedicChart,
        dashaCalculator: (VedicChart) -> DashaCalculator.DashaTimeline = { chart -> DashaCalculator.calculateDashaTimeline(chart) },
        ashtakavargaCalculator: (VedicChart) -> AshtakavargaCalculator.AshtakavargaAnalysis = { chart -> AshtakavargaCalculator.calculateAshtakavarga(chart) }
    ) : this(
        ephemerisEngine = null,
        transitChartProvider = transitChartProvider,
        dashaCalculator = dashaCalculator,
        ashtakavargaCalculator = ashtakavargaCalculator
    )

    private val transitCache = LRUCache<TransitCacheKey, VedicChart>(MAX_TRANSIT_CACHE_SIZE)
    private val dailyHoroscopeCache = LRUCache<DailyHoroscopeCacheKey, DailyHoroscope>(MAX_HOROSCOPE_CACHE_SIZE)
    private val weeklyHoroscopeCache = LRUCache<WeeklyHoroscopeCacheKey, WeeklyHoroscope>(MAX_HOROSCOPE_CACHE_SIZE / 2)
    private val natalDataCache = LRUCache<String, NatalChartCachedData>(MAX_NATAL_CACHE_SIZE)

    private val isClosed = AtomicBoolean(false)

    private data class TransitCacheKey(
        val date: LocalDate,
        val latitudeInt: Int,
        val longitudeInt: Int,
        val timezone: String
    ) {
        companion object {
            fun from(date: LocalDate, latitude: Double, longitude: Double, timezone: String): TransitCacheKey {
                return TransitCacheKey(
                    date = date,
                    latitudeInt = (latitude * 1000).toInt(),
                    longitudeInt = (longitude * 1000).toInt(),
                    timezone = timezone
                )
            }
        }
    }

    private data class DailyHoroscopeCacheKey(
        val chartId: String,
        val date: LocalDate,
        val language: Language
    )

    private data class WeeklyHoroscopeCacheKey(
        val chartId: String,
        val startDate: LocalDate,
        val language: Language
    )

    private data class NatalChartCachedData(
        val planetMap: Map<Planet, PlanetPosition>,
        val moonSign: ZodiacSign,
        val moonHouse: Int,
        val ascendantSign: ZodiacSign,
        val ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis?,
        val dashaTimeline: DashaCalculator.DashaTimeline
    )

    data class DailyHoroscope(
        val date: LocalDate,
        val themeKey: StringKey,
        /** Written per day from the chart, not looked up. */
        val themeDescription: String,
        val overallEnergy: Int,
        val moonSign: ZodiacSign,
        val moonNakshatra: Nakshatra,
        val activeDasha: String,
        val lifeAreas: List<LifeAreaPrediction>,
        val luckyElements: LuckyElements,
        val planetaryInfluences: List<PlanetaryInfluence>,
        val recommendations: List<String>,
        val cautions: List<String>,
        /** A first-person line for the day, written from the six areas. */
        val affirmation: String
    )

    data class LifeAreaPrediction(
        val area: LifeArea,
        val rating: Int,
        val prediction: String, // These are generated, difficult to use keys without major changes
        val advice: String      // These too
    )

    enum class LifeArea(val displayName: String, val displayNameKey: StringKey, val houses: List<Int>) {
        CAREER("Career", StringKey.LIFE_AREA_CAREER, listOf(10, 6, 2)),
        LOVE("Love & Relationships", StringKey.LIFE_AREA_LOVE, listOf(7, 5, 11)),
        HEALTH("Health & Vitality", StringKey.LIFE_AREA_HEALTH, listOf(1, 6, 8)),
        FINANCE("Finance & Wealth", StringKey.LIFE_AREA_FINANCE, listOf(2, 11, 5)),
        FAMILY("Family & Home", StringKey.LIFE_AREA_FAMILY, listOf(4, 2, 12)),
        SPIRITUALITY("Spiritual Growth", StringKey.LIFE_AREA_SPIRITUALITY, listOf(9, 12, 5))
    }

    data class LuckyElements(
        val number: Int,
        val color: String,
        val direction: String,
        val time: String,
        val gemstone: String
    )

    data class PlanetaryInfluence(
        val planet: Planet,
        val influence: String, // Dynamic, keep as String for now
        val strength: Int,
        val isPositive: Boolean
    )

    data class WeeklyHoroscope(
        val startDate: LocalDate,
        val endDate: LocalDate,
        val weeklyThemeKey: StringKey,
        val weeklyOverview: String,
        val keyDates: List<KeyDate>,
        val weeklyPredictions: Map<LifeArea, String>,
        val dailyHighlights: List<DailyHighlight>,
        val weeklyAdvice: String
    )

    data class KeyDate(
        val date: LocalDate,
        val event: String,
        val significance: String,
        val isPositive: Boolean
    )

    data class DailyHighlight(
        val date: LocalDate,
        val dayOfWeek: java.time.DayOfWeek,
        val energy: Int
    )

    sealed class HoroscopeResult<out T> {
        data class Success<T>(val data: T) : HoroscopeResult<T>()
        data class Error(val message: String, val cause: Throwable? = null) : HoroscopeResult<Nothing>()
    }

    private data class VedhaInfo(
        val hasVedha: Boolean,
        val obstructingPlanet: Planet? = null,
        val obstructingHouse: Int? = null
    )

    private fun ensureNotClosed() {
        if (isClosed.get()) {
            throw IllegalStateException("HoroscopeCalculator has been closed")
        }
    }

    private fun getChartId(chart: VedicChart): String {
        val birthData = chart.birthData
        return "${birthData.name}_${birthData.dateTime}_${birthData.latitude}_${birthData.longitude}"
    }

    fun precomputeNatalData(
        chart: VedicChart,
        precomputedDashaTimeline: DashaCalculator.DashaTimeline? = null
    ): DashaCalculator.DashaTimeline {
        ensureNotClosed()
        return getOrComputeNatalData(chart, precomputedDashaTimeline).dashaTimeline
    }

    private fun getOrComputeNatalData(
        chart: VedicChart,
        precomputedDashaTimeline: DashaCalculator.DashaTimeline? = null
    ): NatalChartCachedData {
        val chartId = getChartId(chart)

        natalDataCache[chartId]?.let { cached ->
            if (precomputedDashaTimeline == null || cached.dashaTimeline === precomputedDashaTimeline) {
                return cached
            }
            return cached.copy(dashaTimeline = precomputedDashaTimeline).also {
                natalDataCache[chartId] = it
            }
        }

        val planetMap = chart.planetPositions.associateBy { it.planet }
        val moonPosition = planetMap[Planet.MOON]
        val moonSign = moonPosition?.sign ?: ZodiacSign.ARIES
        val moonHouse = moonPosition?.house ?: 1
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)

        val ashtakavarga = try {
            ashtakavargaCalculator(chart)
        } catch (e: Exception) {
            Log.w(TAG, "Ashtakavarga calculation failed", e)
            null
        }

        val dashaTimeline = precomputedDashaTimeline ?: dashaCalculator(chart)

        return NatalChartCachedData(
            planetMap = planetMap,
            moonSign = moonSign,
            moonHouse = moonHouse,
            ascendantSign = ascendantSign,
            ashtakavarga = ashtakavarga,
            dashaTimeline = dashaTimeline
        ).also { natalDataCache[chartId] = it }
    }

    fun calculateDailyHoroscope(chart: VedicChart, date: LocalDate? = null, language: Language = Language.ENGLISH): DailyHoroscope {
        ensureNotClosed()
        val effectiveDate = date ?: LocalDate.now(resolveZoneId(chart.birthData.timezone))

        val chartId = getChartId(chart)
        val cacheKey = DailyHoroscopeCacheKey(chartId, effectiveDate, language)
        dailyHoroscopeCache[cacheKey]?.let { return it }

        val natalData = getOrComputeNatalData(chart)
        val dashaAtDate = natalData.dashaTimeline.getDashaAtDate(effectiveDate.atTime(LocalTime.NOON))
        val transitChart = getOrCalculateTransitChart(chart.birthData, effectiveDate)
        val transitPlanetMap = transitChart.planetPositions.associateBy { it.planet }

        val transitMoon = transitPlanetMap[Planet.MOON]
        val moonSign = transitMoon?.sign ?: natalData.moonSign
        val moonNakshatra = transitMoon?.nakshatra ?: Nakshatra.ASHWINI
        val activeDasha = formatActiveDasha(dashaAtDate, language)

        val planetaryInfluences = analyzePlanetaryInfluences(
            natalData = natalData,
            transitPlanetMap = transitPlanetMap,
            language = language
        )

        val areaWork = calculateLifeAreaPredictions(
            natalData = natalData,
            transitPlanetMap = transitPlanetMap,
            dashaAtDate = dashaAtDate,
            date = effectiveDate,
            language = language
        )
        val lifeAreaPredictions = areaWork.predictions

        val themeKey = calculateDailyTheme(transitPlanetMap, dashaAtDate.mahadasha?.planet)
        val luckyElements = calculateLuckyElements(natalData, transitPlanetMap, effectiveDate, language)
        val (recommendations, cautions) = generateGuidance(
            natalData = natalData,
            transitPlanetMap = transitPlanetMap,
            date = effectiveDate,
            evidence = areaWork.evidence,
            language = language
        )
        val affirmation = DailyAreaNarrator.writeAffirmation(areaWork.evidence, language)
        val overallEnergy = calculateOverallEnergy(planetaryInfluences, lifeAreaPredictions, dashaAtDate.mahadasha?.planet)

        val horoscope = DailyHoroscope(
            date = effectiveDate,
            themeKey = themeKey,
            themeDescription = DailyAreaNarrator.writeDayOpening(
                moonSign = moonSign,
                moonNakshatra = moonNakshatra,
                mahadasha = dashaAtDate.mahadasha?.planet,
                antardasha = dashaAtDate.antardasha?.planet,
                areas = areaWork.evidence,
                language = language
            ),
            overallEnergy = overallEnergy,
            moonSign = moonSign,
            moonNakshatra = moonNakshatra,
            activeDasha = activeDasha,
            lifeAreas = lifeAreaPredictions,
            luckyElements = luckyElements,
            planetaryInfluences = planetaryInfluences,
            recommendations = recommendations,
            cautions = cautions,
            affirmation = affirmation
        )

        return horoscope.also { dailyHoroscopeCache[cacheKey] = it }
    }

    fun calculateDailyHoroscopeSafe(chart: VedicChart, date: LocalDate? = null, language: Language = Language.ENGLISH): HoroscopeResult<DailyHoroscope> {
        val effectiveDate = date ?: LocalDate.now(resolveZoneId(chart.birthData.timezone))
        return try {
            HoroscopeResult.Success(calculateDailyHoroscope(chart, effectiveDate, language))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to calculate daily horoscope for $effectiveDate", e)
            HoroscopeResult.Error("Unable to calculate horoscope for $effectiveDate: ${e.message}", e)
        }
    }

    fun calculateWeeklyHoroscope(chart: VedicChart, startDate: LocalDate? = null, language: Language = Language.ENGLISH): WeeklyHoroscope {
        ensureNotClosed()
        val effectiveStartDate = startDate ?: LocalDate.now(resolveZoneId(chart.birthData.timezone))
        val chartId = getChartId(chart)
        val cacheKey = WeeklyHoroscopeCacheKey(chartId, effectiveStartDate, language)
        weeklyHoroscopeCache[cacheKey]?.let { return it }

        val natalData = getOrComputeNatalData(chart)
        val dailyHoroscopes = (0 until 7).mapNotNull { dayOffset ->
            val date = effectiveStartDate.plusDays(dayOffset.toLong())
            runCatching { calculateDailyHoroscope(chart, date, language) }
                .onFailure { Log.w(TAG, "Failed to calculate horoscope for $date", it) }
                .getOrNull()
        }

        return buildAndCacheWeeklyHoroscope(
            cacheKey = cacheKey,
            effectiveStartDate = effectiveStartDate,
            language = language,
            dailyHoroscopes = dailyHoroscopes,
            natalData = natalData
        )
    }

    fun calculateWeeklyHoroscopeFromDaily(
        chart: VedicChart,
        startDate: LocalDate,
        language: Language = Language.ENGLISH,
        dailyHoroscopes: List<DailyHoroscope>
    ): WeeklyHoroscope {
        ensureNotClosed()
        val chartId = getChartId(chart)
        val cacheKey = WeeklyHoroscopeCacheKey(chartId, startDate, language)
        weeklyHoroscopeCache[cacheKey]?.let { cached ->
            if (dailyHoroscopes.isEmpty() || cached.dailyHighlights.size == dailyHoroscopes.size) {
                return cached
            }
        }

        val natalData = getOrComputeNatalData(chart)
        return buildAndCacheWeeklyHoroscope(
            cacheKey = cacheKey,
            effectiveStartDate = startDate,
            language = language,
            dailyHoroscopes = dailyHoroscopes,
            natalData = natalData
        )
    }

    private fun buildAndCacheWeeklyHoroscope(
        cacheKey: WeeklyHoroscopeCacheKey,
        effectiveStartDate: LocalDate,
        language: Language,
        dailyHoroscopes: List<DailyHoroscope>,
        natalData: NatalChartCachedData
    ): WeeklyHoroscope {
        val endDate = effectiveStartDate.plusDays(6)
        val hasDashaShift = natalData.dashaTimeline.upcomingSandhis.any { sandhi ->
            val sandhiDate = sandhi.transitionDate.toLocalDate()
            !sandhiDate.isBefore(effectiveStartDate) && !sandhiDate.isAfter(endDate)
        }

        val dailyHighlights = if (dailyHoroscopes.isNotEmpty()) {
            dailyHoroscopes.map { horoscope ->
                DailyHighlight(
                    date = horoscope.date,
                    dayOfWeek = horoscope.date.dayOfWeek,
                    energy = horoscope.overallEnergy
                )
            }
        } else {
            (0 until 7).map { dayOffset ->
                val date = effectiveStartDate.plusDays(dayOffset.toLong())
                DailyHighlight(
                    date = date,
                    dayOfWeek = date.dayOfWeek,
                    energy = 5
                )
            }
        }

        val keyDates = calculateKeyDates(effectiveStartDate, endDate, language)
        val weeklyPredictions = calculateWeeklyPredictions(dailyHoroscopes, effectiveStartDate, language)
        val (weeklyThemeKey, weeklyOverview) = calculateWeeklyTheme(natalData.dashaTimeline, dailyHighlights, hasDashaShift, language)
        val weeklyAdvice = generateWeeklyAdvice(dailyHoroscopes, dailyHighlights, hasDashaShift, language)

        val result = WeeklyHoroscope(
            startDate = effectiveStartDate,
            endDate = endDate,
            weeklyThemeKey = weeklyThemeKey,
            weeklyOverview = weeklyOverview,
            keyDates = keyDates,
            weeklyPredictions = weeklyPredictions,
            dailyHighlights = dailyHighlights,
            weeklyAdvice = weeklyAdvice
        )

        return result.also { weeklyHoroscopeCache[cacheKey] = it }
    }

    fun calculateWeeklyHoroscopeSafe(chart: VedicChart, startDate: LocalDate? = null, language: Language = Language.ENGLISH): HoroscopeResult<WeeklyHoroscope> {
        val effectiveStartDate = startDate ?: LocalDate.now(resolveZoneId(chart.birthData.timezone))
        return try {
            HoroscopeResult.Success(calculateWeeklyHoroscope(chart, effectiveStartDate, language))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to calculate weekly horoscope starting $effectiveStartDate", e)
            HoroscopeResult.Error("Unable to calculate weekly horoscope: ${e.message}", e)
        }
    }

    private fun resolveZoneId(timezone: String?): ZoneId {
        return com.jyotish.sakha.util.TimezoneSanitizer.resolveZoneIdOrNull(timezone)
            ?: ZoneOffset.UTC
    }

    private fun getOrCalculateTransitChart(birthData: BirthData, date: LocalDate): VedicChart {
        val cacheKey = TransitCacheKey.from(date, birthData.latitude, birthData.longitude, birthData.timezone)

        transitCache[cacheKey]?.let { return it }

        val transitDateTime = LocalDateTime.of(date, LocalTime.of(6, 0))
        val transitBirthData = BirthData(
            name = "Transit",
            dateTime = transitDateTime,
            latitude = birthData.latitude,
            longitude = birthData.longitude,
            timezone = birthData.timezone,
            location = birthData.location
        )

        return try {
            transitChartProvider(transitBirthData).also {
                transitCache[cacheKey] = it
            }
        } catch (e: Exception) {
            Log.e(TAG, "Transit calculation failed for $date", e)
            throw HoroscopeCalculationException(
                "Unable to calculate planetary positions for $date. This may be due to ephemeris data limitations.",
                e
            )
        }
    }

    private fun formatActiveDasha(periodInfo: DashaCalculator.DashaPeriodInfo, language: Language): String {
        val md = periodInfo.mahadasha ?: return StringResources.get(StringKey.DASHA_CALCULATING, language)
        val ad = periodInfo.antardasha
        return if (ad != null) {
            "${md.planet.getLocalizedName(language)}-${ad.planet.getLocalizedName(language)}"
        } else {
            md.planet.getLocalizedName(language)
        }
    }

    private fun analyzePlanetaryInfluences(
        natalData: NatalChartCachedData,
        transitPlanetMap: Map<Planet, PlanetPosition>,
        language: Language
    ): List<PlanetaryInfluence> {
        return Planet.MAIN_PLANETS.mapNotNull { planet ->
            val transitPos = transitPlanetMap[planet] ?: return@mapNotNull null
            val natalPos = natalData.planetMap[planet]
            val houseFromMoon = calculateHouseFromMoon(transitPos.sign, natalData.moonSign)

            val vedhaInfo = checkGocharaVedha(planet, houseFromMoon, transitPlanetMap, natalData.moonSign)
            val ashtakavargaScore = getAshtakavargaTransitScore(planet, transitPos.sign, natalData.ashtakavarga)

            val (influence, strength, isPositive) = analyzeGocharaEffect(
                planet = planet,
                houseFromMoon = houseFromMoon,
                isRetrograde = transitPos.isRetrograde,
                natalPosition = natalPos,
                vedhaInfo = vedhaInfo,
                ashtakavargaScore = ashtakavargaScore,
                transitSign = transitPos.sign,
                language = language
            )

            PlanetaryInfluence(
                planet = planet,
                influence = influence,
                strength = strength,
                isPositive = isPositive
            )
        }.sortedByDescending { it.strength }
    }

    private fun checkGocharaVedha(
        planet: Planet,
        houseFromMoon: Int,
        transitPlanetMap: Map<Planet, PlanetPosition>,
        natalMoonSign: ZodiacSign
    ): VedhaInfo {
        val vedhaPairs = GOCHARA_VEDHA_PAIRS[planet] ?: return VedhaInfo(false)
        val vedhaHouse = vedhaPairs[houseFromMoon] ?: return VedhaInfo(false)

        for ((otherPlanet, otherPos) in transitPlanetMap) {
            if (otherPlanet == planet || otherPlanet !in Planet.MAIN_PLANETS) continue
            
            val otherHouseFromMoon = calculateHouseFromMoon(otherPos.sign, natalMoonSign)
            if (otherHouseFromMoon == vedhaHouse) {
                return VedhaInfo(
                    hasVedha = true,
                    obstructingPlanet = otherPlanet,
                    obstructingHouse = vedhaHouse
                )
            }
        }

        return VedhaInfo(false)
    }

    private fun getAshtakavargaTransitScore(
        planet: Planet,
        transitSign: ZodiacSign,
        ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis?
    ): Int? {
        if (ashtakavarga == null) return null
        val bav = ashtakavarga.bhinnashtakavarga[planet] ?: return null
        return bav.getBindusForSign(transitSign)
    }

    private fun calculateHouseFromMoon(transitSign: ZodiacSign, natalMoonSign: ZodiacSign): Int {
        return ((transitSign.ordinal - natalMoonSign.ordinal + 12) % 12) + 1
    }

    private fun analyzeGocharaEffect(
        planet: Planet,
        houseFromMoon: Int,
        isRetrograde: Boolean,
        natalPosition: PlanetPosition?,
        vedhaInfo: VedhaInfo,
        ashtakavargaScore: Int?,
        transitSign: ZodiacSign,
        language: Language
    ): Triple<String, Int, Boolean> {
        val favorableHouses = GOCHARA_FAVORABLE_HOUSES[planet] ?: emptyList()
        var isFavorable = houseFromMoon in favorableHouses

        val influenceBuilder = StringBuilder()
        var (baseInfluenceKey, baseStrength) = getGocharaInfluenceKey(planet, houseFromMoon, isFavorable)
        
        val localizedBaseInfluence = if (baseInfluenceKey == StringKey.HOROSCOPE_FAVORABLE_TRANSIT || 
            baseInfluenceKey == StringKey.HOROSCOPE_UNFAVORABLE_TRANSIT) {
            StringResources.get(baseInfluenceKey, language, planet.getLocalizedName(language), houseFromMoon)
        } else {
            StringResources.get(baseInfluenceKey, language)
        }
        influenceBuilder.append(localizedBaseInfluence)

        if (vedhaInfo.hasVedha && isFavorable) {
            val vedhaText = StringResources.get(StringKey.HOROSCOPE_VEDHA_OBSTRUCTION, language, vedhaInfo.obstructingPlanet?.getLocalizedName(language) ?: "")
            influenceBuilder.append(vedhaText)
            baseStrength = (baseStrength * 0.5).toInt().coerceAtLeast(2)
            if (baseStrength <= 3) isFavorable = false
        }

        ashtakavargaScore?.let { score ->
            when {
                score >= 5 -> {
                    influenceBuilder.append(StringResources.get(StringKey.HOROSCOPE_ASHTAKAVARGA_STRONG, language, score))
                    baseStrength = (baseStrength * 1.3).toInt()
                }
                score in 2..3 -> {
                    influenceBuilder.append(StringResources.get(StringKey.HOROSCOPE_ASHTAKAVARGA_MODERATE, language, score))
                    baseStrength = (baseStrength * 0.85).toInt()
                }
                score < 2 -> {
                    influenceBuilder.append(StringResources.get(StringKey.HOROSCOPE_ASHTAKAVARGA_WEAK, language, score))
                    if (isFavorable) isFavorable = false
                    baseStrength = (baseStrength * 0.6).toInt()
                }
            }
        }

        val retrogradeAdjustment = when {
            isRetrograde && isFavorable -> {
                influenceBuilder.append(StringResources.get(StringKey.HOROSCOPE_RETROGRADE_DELAY, language, planet.getLocalizedName(language)))
                -1
            }
            isRetrograde && !isFavorable -> {
                influenceBuilder.append(StringResources.get(StringKey.HOROSCOPE_RETROGRADE_RELIEF, language, planet.getLocalizedName(language)))
                1
            }
            else -> 0
        }

        val dignityModifier = when {
            isInOwnSign(planet, transitSign) -> {
                influenceBuilder.append(StringResources.get(StringKey.HOROSCOPE_OWN_SIGN, language))
                if (isFavorable) 2 else 0
            }
            isExalted(planet, transitSign) -> {
                influenceBuilder.append(StringResources.get(StringKey.HOROSCOPE_EXALTED, language))
                if (isFavorable) 3 else 1
            }
            isDebilitated(planet, transitSign) -> {
                influenceBuilder.append(StringResources.get(StringKey.HOROSCOPE_DEBILITATED, language))
                if (isFavorable) -2 else -1
            }
            else -> 0
        }

        val adjustedStrength = (baseStrength + retrogradeAdjustment + dignityModifier).coerceIn(1, 10)

        return Triple(influenceBuilder.toString(), adjustedStrength, isFavorable)
    }

    private fun getGocharaInfluenceKey(planet: Planet, house: Int, isFavorable: Boolean): Pair<com.jyotish.sakha.core.common.StringKeyInterface, Int> {
        // Special mapping to keys in StringKeyHoroscope
        val keyName = "GOCHARA_${planet.name}_$house"
        val key = try {
            com.jyotish.sakha.core.common.StringKeyHoroscope.valueOf(keyName)
        } catch (e: Exception) {
            if (isFavorable) StringKey.HOROSCOPE_FAVORABLE_TRANSIT else StringKey.HOROSCOPE_UNFAVORABLE_TRANSIT
        }
        
        val strength = if (isFavorable) 7 else 4
        return key to strength
    }

    private fun isInOwnSign(planet: Planet, sign: ZodiacSign): Boolean {
        return PLANET_OWN_SIGNS[planet]?.contains(sign) == true
    }

    private fun isExalted(planet: Planet, sign: ZodiacSign): Boolean {
        return PLANET_EXALTATION[planet] == sign
    }

    private fun isDebilitated(planet: Planet, sign: ZodiacSign): Boolean {
        return PLANET_DEBILITATION[planet] == sign
    }

    /**
     * The six life-area cards.
     *
     * This used to end in a table lookup: `PRED_<AREA>_<rating>` picked one of
     * five canned sentences, and `AREA_REC_<AREA>` supplied an advice line that
     * was the same every day for every chart. The score was computed from real
     * gochara, real ashtakavarga bindus and the running dasha -- and then all of
     * that evidence was thrown away and replaced by a horoscope-column cliche.
     *
     * Now the evidence is carried through to [DailyAreaNarrator], which writes
     * the sentence from it. A [NarrativeVoice] shared across the six areas stops
     * two cards leading on the same transiting planet and varies the sentence
     * shape, so six cards on one screen read as six readings.
     */
    private fun calculateLifeAreaPredictions(
        natalData: NatalChartCachedData,
        transitPlanetMap: Map<Planet, PlanetPosition>,
        dashaAtDate: DashaCalculator.DashaPeriodInfo,
        date: LocalDate,
        language: Language
    ): DailyAreaWork {
        // Seeded from the chart and the day, so the wording is stable for a
        // given chart on a given date and shifts as the sky does.
        val voice = NarrativeVoice(
            natalData.ascendantSign.ordinal * 373 +
                natalData.moonSign.ordinal * 31 +
                date.toEpochDay().toInt()
        )

        // Areas whose sky is loudest speak first, so they get first claim on
        // their strongest driver and the quieter areas fall to their own.
        val readings = LifeArea.entries.associateWith { area ->
            readAreaTransits(
                natalMoonSign = natalData.moonSign,
                natalAscendantSign = natalData.ascendantSign,
                ashtakavarga = natalData.ashtakavarga,
                transitPlanetMap = transitPlanetMap,
                area = area
            )
        }

        val ordered = LifeArea.entries.sortedByDescending { area ->
            readings.getValue(area).drivers.maxOfOrNull { kotlin.math.abs(it.pull) } ?: 0.0
        }

        val written = HashMap<LifeArea, AreaWritten>(LifeArea.entries.size)
        for (area in ordered) {
            val reading = readings.getValue(area)
            val dashaInfluence = calculateDashaInfluenceOnArea(
                dashaAtDate = dashaAtDate,
                area = area,
                planetMap = natalData.planetMap,
                ascendantSign = natalData.ascendantSign,
                moonSign = natalData.moonSign
            )
            val dailyRhythmBoost = calculateDailyRhythmBoost(date, area)
            val rating = (dashaInfluence * 0.55 + reading.score * 0.45 + dailyRhythmBoost)
                .roundToInt()
                .coerceIn(1, 5)

            val karakas = getAreaKarakas(area)
            val evidence = AreaEvidence(
                area = area,
                rating = rating,
                drivers = reading.drivers,
                mahadasha = dashaAtDate.mahadasha?.planet,
                antardasha = dashaAtDate.antardasha?.planet,
                dashaFavoursArea = dashaAtDate.mahadasha?.planet in karakas || dashaInfluence >= 3.4
            )
            val (prediction, advice) = DailyAreaNarrator.write(evidence, voice, language)
            written[area] = AreaWritten(
                prediction = LifeAreaPrediction(area = area, rating = rating, prediction = prediction, advice = advice),
                evidence = evidence
            )
        }

        // Back to the declared order; the reader expects a fixed list of areas.
        return DailyAreaWork(
            predictions = LifeArea.entries.map { written.getValue(it).prediction },
            evidence = LifeArea.entries.map { written.getValue(it).evidence }
        )
    }

    /** One area, written up, with the evidence kept for the day-level card. */
    private data class AreaWritten(
        val prediction: LifeAreaPrediction,
        val evidence: AreaEvidence
    )

    private data class DailyAreaWork(
        val predictions: List<LifeAreaPrediction>,
        val evidence: List<AreaEvidence>
    )

    private fun calculateDashaInfluenceOnArea(
        dashaAtDate: DashaCalculator.DashaPeriodInfo,
        area: LifeArea,
        planetMap: Map<Planet, PlanetPosition>,
        ascendantSign: ZodiacSign,
        moonSign: ZodiacSign
    ): Double {
        val currentMahadasha = dashaAtDate.mahadasha ?: return 3.0
        val currentAntardasha = dashaAtDate.antardasha

        val mahaScore = scoreDashaPlanetForArea(
            planet = currentMahadasha.planet,
            position = planetMap[currentMahadasha.planet],
            area = area,
            ascendantSign = ascendantSign,
            moonSign = moonSign
        )

        val antarScore = currentAntardasha?.planet?.let { antarPlanet ->
            scoreDashaPlanetForArea(
                planet = antarPlanet,
                position = planetMap[antarPlanet],
                area = area,
                ascendantSign = ascendantSign,
                moonSign = moonSign
            )
        } ?: mahaScore

        var score = (mahaScore * 0.65) + (antarScore * 0.35)

        if (currentMahadasha.planet in getAreaKarakas(area)) score += 0.25
        if (currentAntardasha?.planet in getAreaKarakas(area)) score += 0.15

        return score.coerceIn(1.0, 5.0)
    }

    private fun scoreDashaPlanetForArea(
        planet: Planet,
        position: PlanetPosition?,
        area: LifeArea,
        ascendantSign: ZodiacSign,
        moonSign: ZodiacSign
    ): Double {
        if (position == null) return 3.0

        val houseFromAsc = position.house
        val houseFromMoon = calculateHouseFromMoon(position.sign, moonSign)
        val areaHouses = area.houses.toSet()

        var score = 3.0
        if (houseFromAsc in areaHouses) score += 1.1
        if (houseFromMoon in areaHouses) score += 0.6

        score += when {
            planet in NATURAL_BENEFICS -> 0.45
            planet in NATURAL_MALEFICS -> -0.35
            else -> 0.0
        }

        score += when {
            isExalted(planet, position.sign) -> 0.9
            isInOwnSign(planet, position.sign) -> 0.6
            isDebilitated(planet, position.sign) -> -0.9
            else -> 0.0
        }

        if (houseFromAsc in setOf(6, 8, 12) && houseFromAsc !in areaHouses) score -= 0.35
        if (position.isRetrograde && planet in NATURAL_BENEFICS) score -= 0.2
        if (position.isRetrograde && planet in NATURAL_MALEFICS) score += 0.1

        // Ascendant compatibility provides a small stabilizing nudge for the active dasha planet.
        val planetFromAsc = ((position.sign.ordinal - ascendantSign.ordinal + 12) % 12) + 1
        if (planetFromAsc in setOf(1, 5, 9, 10, 11)) score += 0.2

        return score.coerceIn(1.0, 5.0)
    }

    /** An area's transit score together with the planets that produced it. */
    private data class AreaTransitReading(
        val score: Double,
        val drivers: List<TransitDriver>
    )

    /**
     * Scores today's transits against one life area and keeps the working.
     *
     * The arithmetic is unchanged -- it was never the problem. What is new is
     * that every planet that contributed is returned with its station, dignity,
     * bindus and signed contribution, so the card can say *why* it scored what
     * it scored instead of translating the number into a platitude.
     */
    private fun readAreaTransits(
        natalMoonSign: ZodiacSign,
        natalAscendantSign: ZodiacSign,
        ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis?,
        transitPlanetMap: Map<Planet, PlanetPosition>,
        area: LifeArea
    ): AreaTransitReading {
        var weightedScore = 0.0
        var totalWeight = 0.0
        val drivers = ArrayList<TransitDriver>(Planet.MAIN_PLANETS.size)

        for ((planet, position) in transitPlanetMap) {
            if (planet !in Planet.MAIN_PLANETS) continue

            val planetWeight = TRANSIT_PLANET_WEIGHTS[planet] ?: 1.0
            val houseFromMoon = calculateHouseFromMoon(position.sign, natalMoonSign)
            val houseFromAsc = ((position.sign.ordinal - natalAscendantSign.ordinal + 12) % 12) + 1
            val areaRelevant = houseFromMoon in area.houses || houseFromAsc in area.houses || planet in getAreaKarakas(area)

            if (!areaRelevant) continue

            val favorableMoonTransit = houseFromMoon in (GOCHARA_FAVORABLE_HOUSES[planet] ?: emptyList())

            var contribution = when {
                favorableMoonTransit -> 0.75
                else -> -0.55
            }

            if (houseFromMoon in area.houses) contribution += 0.25
            if (houseFromAsc in area.houses) {
                contribution += if (planet in NATURAL_BENEFICS) 0.25 else -0.2
            }

            contribution += when {
                isExalted(planet, position.sign) -> 0.35
                isInOwnSign(planet, position.sign) -> 0.2
                isDebilitated(planet, position.sign) -> -0.35
                else -> 0.0
            }

            val ashtakavargaScore = getAshtakavargaTransitScore(planet, position.sign, ashtakavarga)
            contribution += when {
                ashtakavargaScore == null -> 0.0
                ashtakavargaScore >= 5 -> 0.2
                ashtakavargaScore == 4 -> 0.1
                ashtakavargaScore in 2..3 -> -0.1
                else -> -0.25
            }

            if (position.isRetrograde) {
                contribution *= if (planet in NATURAL_BENEFICS) 0.85 else 0.95
            }

            weightedScore += contribution * planetWeight
            totalWeight += planetWeight

            drivers.add(
                TransitDriver(
                    planet = planet,
                    sign = position.sign,
                    houseFromMoon = houseFromMoon,
                    isRetrograde = position.isRetrograde,
                    bindus = ashtakavargaScore,
                    dignity = when {
                        isExalted(planet, position.sign) -> TransitDignity.EXALTED
                        isInOwnSign(planet, position.sign) -> TransitDignity.OWN
                        isDebilitated(planet, position.sign) -> TransitDignity.DEBILITATED
                        else -> TransitDignity.PLAIN
                    },
                    favorable = contribution >= 0.0,
                    pull = contribution * planetWeight
                )
            )
        }

        val score = if (totalWeight <= 0.0) {
            3.0
        } else {
            (3.0 + (weightedScore / totalWeight) * 1.8).coerceIn(1.0, 5.0)
        }
        return AreaTransitReading(score, drivers.sortedByDescending { kotlin.math.abs(it.pull) })
    }

    private fun calculateOverallEnergy(
        influences: List<PlanetaryInfluence>,
        lifeAreas: List<LifeAreaPrediction>,
        mahadashaPlanet: Planet?
    ): Int {
        val planetaryAvg = if (influences.isNotEmpty()) {
            influences.sumOf { it.strength }.toDouble() / influences.size
        } else 5.0

        val lifeAreaAvg = if (lifeAreas.isNotEmpty()) {
            lifeAreas.sumOf { it.rating * 2 }.toDouble() / lifeAreas.size
        } else 5.0

        val dashaBonus = DASHA_ENERGY_MODIFIERS[mahadashaPlanet] ?: 0.0
        val rawEnergy = (planetaryAvg * 0.4) + (lifeAreaAvg * 0.4) + (5.0 + dashaBonus) * 0.2

        return rawEnergy.roundToInt().coerceIn(1, 10)
    }

    /** The short label above the paragraph. The paragraph itself is written. */
    private fun calculateDailyTheme(
        transitPlanetMap: Map<Planet, PlanetPosition>,
        mahadashaPlanet: Planet?
    ): StringKey = determineTheme(transitPlanetMap[Planet.MOON]?.sign ?: ZodiacSign.ARIES, mahadashaPlanet)

    private fun determineTheme(moonSign: ZodiacSign, dashaLord: Planet?): StringKey {
        val moonElement = moonSign.element

        if (dashaLord == null) {
            return when (moonElement) {
                "Fire" -> StringKey.THEME_DYNAMIC_ACTION
                "Earth" -> StringKey.THEME_PRACTICAL_PROGRESS
                "Air" -> StringKey.THEME_SOCIAL_CONNECTIONS
                "Water" -> StringKey.THEME_EMOTIONAL_INSIGHT
                else -> StringKey.THEME_BALANCE_EQUILIBRIUM
            }
        }

        return when {
            moonElement == "Fire" && dashaLord in FIRE_PLANETS -> StringKey.THEME_DYNAMIC_ACTION
            moonElement == "Earth" && dashaLord in EARTH_PLANETS -> StringKey.THEME_PRACTICAL_PROGRESS
            moonElement == "Air" && dashaLord in AIR_PLANETS -> StringKey.THEME_SOCIAL_CONNECTIONS
            moonElement == "Water" && dashaLord in WATER_PLANETS -> StringKey.THEME_EMOTIONAL_INSIGHT
            else -> DASHA_LORD_THEMES_KEYS[dashaLord] ?: StringKey.THEME_BALANCE_EQUILIBRIUM
        }
    }

    private fun calculateLuckyElements(
        natalData: NatalChartCachedData,
        transitPlanetMap: Map<Planet, PlanetPosition>,
        date: LocalDate,
        language: Language
    ): LuckyElements {
        val moonSign = transitPlanetMap[Planet.MOON]?.sign ?: ZodiacSign.ARIES
        val dayOfWeek = date.dayOfWeek.value
        val ascRuler = natalData.ascendantSign.ruler

        val luckyNumber = ((dayOfWeek + moonSign.ordinal) % 9) + 1
        
        val luckyColorKey = try {
            com.jyotish.sakha.core.common.StringKeyHoroscope.valueOf("LUCKY_COLOR_${moonSign.element.uppercase()}")
        } catch (e: Exception) {
            StringKey.LUCKY_COLOR_FIRE
        }
        val luckyColor = StringResources.get(luckyColorKey, language)
        
        val luckyDirectionKey = try {
            com.jyotish.sakha.core.common.StringKeyHoroscope.valueOf("LUCKY_DIR_${PLANET_DIRECTIONS_MAP[ascRuler] ?: "EAST"}")
        } catch (e: Exception) {
            StringKey.LUCKY_DIRECTION_EAST
        }
        val luckyDirection = StringResources.get(luckyDirectionKey, language)
        
        val luckyTimeKey = when (dayOfWeek) {
            1 -> StringKeyHoroscope.HORA_SUN
            2 -> StringKeyHoroscope.HORA_MOON
            3 -> StringKeyHoroscope.HORA_MARS
            4 -> StringKeyHoroscope.HORA_MERCURY
            5 -> StringKeyHoroscope.HORA_JUPITER
            6 -> StringKeyHoroscope.HORA_VENUS
            else -> StringKeyHoroscope.HORA_SATURN
        }
        val luckyTime = StringResources.get(luckyTimeKey, language)
        
        val luckyGemstoneKey = try {
            StringKey.valueOf("GEMSTONE_${PLANET_GEMSTONES_MAP[ascRuler] ?: "RUBY"}")
        } catch (e: Exception) {
            StringKey.GEMSTONE_RUBY
        }
        val gemstone = StringResources.get(luckyGemstoneKey, language)

        return LuckyElements(
            number = luckyNumber,
            color = luckyColor,
            direction = luckyDirection,
            time = luckyTime,
            gemstone = gemstone
        )
    }

    /**
     * The day-level "do this / watch that" pair.
     *
     * Was three table lookups -- one keyed on the dasha lord, which meant it did
     * not change for years; one keyed on the best life area, which reprinted
     * whatever that area's own card had just said; one keyed on the Moon's
     * element. All three are gone. [DailyAreaNarrator.writeGuidance] writes
     * these from the Moon's distance from its natal place, the weekday and its
     * lord, the best-placed crossing on the board and the day's weakest area.
     */
    private fun generateGuidance(
        natalData: NatalChartCachedData,
        transitPlanetMap: Map<Planet, PlanetPosition>,
        date: LocalDate,
        evidence: List<AreaEvidence>,
        language: Language
    ): Pair<List<String>, List<String>> {
        val transitMoonSign = transitPlanetMap[Planet.MOON]?.sign ?: natalData.moonSign
        val dayLord = when (date.dayOfWeek.value) {
            1 -> Planet.MOON
            2 -> Planet.MARS
            3 -> Planet.MERCURY
            4 -> Planet.JUPITER
            5 -> Planet.VENUS
            6 -> Planet.SATURN
            else -> Planet.SUN
        }
        return DailyAreaNarrator.writeGuidance(
            moonStationFromNatalMoon = calculateHouseFromMoon(transitMoonSign, natalData.moonSign),
            dayLord = dayLord,
            weekdayName = getLocalizedWeekdayName(date.dayOfWeek, language),
            areas = evidence,
            retrogrades = Planet.MAIN_PLANETS.filter { transitPlanetMap[it]?.isRetrograde == true },
            language = language
        )
    }

    private fun calculateKeyDates(startDate: LocalDate, endDate: LocalDate, language: Language): List<KeyDate> {
        val keyDates = ArrayList<KeyDate>(6)

        LUNAR_PHASES_KEYS.forEach { (dayOffset, eventKey, significanceKey) ->
            val date = startDate.plusDays(dayOffset.toLong())
            if (!date.isBefore(startDate) && !date.isAfter(endDate)) {
                keyDates.add(KeyDate(
                    date = date, 
                    event = StringResources.get(eventKey, language), 
                    significance = StringResources.get(significanceKey, language), 
                    isPositive = true
                ))
            }
        }

        for (offset in 0 until 7) {
            val date = startDate.plusDays(offset.toLong())
            FAVORABLE_DAYS_KEYS[date.dayOfWeek]?.let { descKey ->
                keyDates.add(KeyDate(
                    date = date,
                    event = getLocalizedWeekdayName(date.dayOfWeek, language),
                    significance = StringResources.get(descKey, language),
                    isPositive = true
                ))
            }
        }

        return keyDates.distinctBy { it.date }.take(4)
    }

    private fun calculateWeeklyPredictions(
        dailyHoroscopes: List<DailyHoroscope>,
        startDate: LocalDate,
        language: Language
    ): Map<LifeArea, String> {
        val voice = NarrativeVoice(startDate.toEpochDay().toInt() * 17 + dailyHoroscopes.size)
        return LifeArea.entries.associateWith { area ->
            val ratings = dailyHoroscopes.mapNotNull { horoscope ->
                horoscope.lifeAreas.find { it.area == area }?.let { horoscope.date.dayOfWeek to it.rating }
            }
            DailyAreaNarrator.writeWeeklyArea(
                area = area,
                ratingsByDay = ratings,
                dayName = { getLocalizedWeekdayName(it, language) },
                voice = voice,
                language = language
            )
        }
    }

    private fun calculateWeeklyTheme(
        dashaTimeline: DashaCalculator.DashaTimeline,
        dailyHighlights: List<DailyHighlight>,
        hasDashaShift: Boolean,
        language: Language
    ): Pair<StringKey, String> {
        val avgEnergy = if (dailyHighlights.isNotEmpty()) {
            dailyHighlights.sumOf { it.energy }.toDouble() / dailyHighlights.size
        } else 5.0
        val energyTrend = if (dailyHighlights.size >= 2) {
            dailyHighlights.last().energy - dailyHighlights.first().energy
        } else 0
        val energyVolatility = calculateVolatility(dailyHighlights.map { it.energy })

        val currentDashaLord = dashaTimeline.currentMahadasha?.planet

        val themeKey = when {
            hasDashaShift && avgEnergy < 7.2 -> StringKey.THEME_WEEK_MINDFUL_NAVIGATION
            avgEnergy >= 6.8 && energyTrend >= 0 -> StringKey.THEME_WEEK_OPPORTUNITIES
            avgEnergy >= 5.0 && energyVolatility <= 2.2 -> StringKey.THEME_WEEK_STEADY_PROGRESS
            avgEnergy <= 4.8 || energyVolatility > 2.2 -> StringKey.THEME_WEEK_MINDFUL_NAVIGATION
            else -> StringKey.THEME_WEEK_STEADY_PROGRESS
        }

        val overview = buildWeeklyOverview(currentDashaLord, avgEnergy, dailyHighlights, language)
        return Pair(themeKey, overview)
    }

    private fun calculateDailyRhythmBoost(date: LocalDate, area: LifeArea): Double {
        val dayLord = when (date.dayOfWeek.value) {
            1 -> Planet.MOON
            2 -> Planet.MARS
            3 -> Planet.MERCURY
            4 -> Planet.JUPITER
            5 -> Planet.VENUS
            6 -> Planet.SATURN
            else -> Planet.SUN
        }

        return when {
            area in DAY_LORD_AREA_FAVORABILITY[dayLord].orEmpty() -> 0.35
            area in DAY_LORD_AREA_CHALLENGES[dayLord].orEmpty() -> -0.2
            else -> 0.0
        }
    }

    private fun getAreaKarakas(area: LifeArea): Set<Planet> = when (area) {
        LifeArea.CAREER -> setOf(Planet.SUN, Planet.SATURN, Planet.MERCURY, Planet.JUPITER)
        LifeArea.LOVE -> setOf(Planet.VENUS, Planet.MOON, Planet.JUPITER)
        LifeArea.HEALTH -> setOf(Planet.SUN, Planet.MARS, Planet.SATURN)
        LifeArea.FINANCE -> setOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY)
        LifeArea.FAMILY -> setOf(Planet.MOON, Planet.VENUS, Planet.JUPITER)
        LifeArea.SPIRITUALITY -> setOf(Planet.JUPITER, Planet.KETU, Planet.SATURN, Planet.MOON)
    }

    private fun calculateVolatility(values: List<Int>): Double {
        if (values.size <= 1) return 0.0
        val mean = values.average()
        val variance = values.map { (it - mean) * (it - mean) }.average()
        return sqrt(variance)
    }

    private fun buildWeeklyOverview(
        dashaLord: Planet?,
        avgEnergy: Double,
        dailyHighlights: List<DailyHighlight>,
        language: Language
    ): String {
        val builder = StringBuilder()

        val dashaLabel = dashaLord?.getLocalizedName(language)
            ?: StringResources.get(StringKey.DASHA_PERIOD, language)
        builder.append(StringResources.get(StringKeyHoroscope.WEEKLY_OVERVIEW_PREFIX, language, dashaLabel))

        when {
            avgEnergy >= 7 -> builder.append(StringResources.get(StringKeyHoroscope.WEEKLY_OVERVIEW_HIGH, language))
            avgEnergy >= 5 -> builder.append(StringResources.get(StringKeyHoroscope.WEEKLY_OVERVIEW_MED, language))
            else -> builder.append(StringResources.get(StringKeyHoroscope.WEEKLY_OVERVIEW_LOW, language))
        }

        dailyHighlights.maxByOrNull { it.energy }?.let {
            val dayName = getLocalizedWeekdayName(it.dayOfWeek, language)
            builder.append(StringResources.get(StringKeyHoroscope.WEEKLY_OVERVIEW_FAVORABLE, language, dayName))
        }

        builder.append(StringResources.get(StringKeyHoroscope.WEEKLY_OVERVIEW_SUFFIX, language))

        return builder.toString()
    }

    private fun generateWeeklyAdvice(
        dailyHoroscopes: List<DailyHoroscope>,
        dailyHighlights: List<DailyHighlight>,
        hasDashaShift: Boolean,
        language: Language
    ): String {
        val averages = LifeArea.entries.associateWith { area ->
            dailyHoroscopes.mapNotNull { day -> day.lifeAreas.find { it.area == area }?.rating }
                .let { if (it.isEmpty()) 3.0 else it.average() }
        }
        return DailyAreaNarrator.writeWeeklyAdvice(
            energyByDay = dailyHighlights.map { it.dayOfWeek to it.energy },
            hasDashaShift = hasDashaShift,
            strongestArea = averages.maxByOrNull { it.value }?.key,
            weakestArea = averages.minByOrNull { it.value }?.key,
            dayName = { getLocalizedWeekdayName(it, language) },
            language = language
        )
    }

    private fun getLocalizedWeekdayName(dayOfWeek: java.time.DayOfWeek, language: Language): String {
        return getDayName(dayOfWeek.value, language)
    }

    fun clearCache() {
        transitCache.clear()
        dailyHoroscopeCache.clear()
        weeklyHoroscopeCache.clear()
        natalDataCache.clear()
    }

    override fun close() {
        if (isClosed.compareAndSet(false, true)) {
            try {
                clearCache()
                ephemerisEngine?.close()
            } catch (e: Exception) {
                Log.w(TAG, "Error closing ephemeris engine", e)
            }
        }
    }

    class HoroscopeCalculationException(message: String, cause: Throwable? = null) : Exception(message, cause)

    private class LRUCache<K, V>(private val maxSize: Int) {
        private val cache = object : LinkedHashMap<K, V>(maxSize, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean {
                return size > maxSize
            }
        }

        @Synchronized
        operator fun get(key: K): V? = cache[key]

        @Synchronized
        operator fun set(key: K, value: V) {
            cache[key] = value
        }

        @Synchronized
        fun clear() = cache.clear()
    }

    companion object {
        private const val TAG = "HoroscopeCalculator"
        private const val MAX_TRANSIT_CACHE_SIZE = 30
        private const val MAX_HOROSCOPE_CACHE_SIZE = 50
        private const val MAX_NATAL_CACHE_SIZE = 10

        private val NATURAL_BENEFICS = setOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
        private val NATURAL_MALEFICS = setOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU)

        private val FIRE_PLANETS = setOf(Planet.SUN, Planet.MARS, Planet.JUPITER)
        private val EARTH_PLANETS = setOf(Planet.VENUS, Planet.MERCURY, Planet.SATURN)
        private val AIR_PLANETS = setOf(Planet.MERCURY, Planet.VENUS, Planet.SATURN)
        private val WATER_PLANETS = setOf(Planet.MOON, Planet.MARS, Planet.JUPITER)

        private val PLANET_OWN_SIGNS = mapOf(
            Planet.SUN to setOf(ZodiacSign.LEO),
            Planet.MOON to setOf(ZodiacSign.CANCER),
            Planet.MARS to setOf(ZodiacSign.ARIES, ZodiacSign.SCORPIO),
            Planet.MERCURY to setOf(ZodiacSign.GEMINI, ZodiacSign.VIRGO),
            Planet.JUPITER to setOf(ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES),
            Planet.VENUS to setOf(ZodiacSign.TAURUS, ZodiacSign.LIBRA),
            Planet.SATURN to setOf(ZodiacSign.CAPRICORN, ZodiacSign.AQUARIUS)
        )

        private val PLANET_EXALTATION = mapOf(
            Planet.SUN to ZodiacSign.ARIES,
            Planet.MOON to ZodiacSign.TAURUS,
            Planet.MARS to ZodiacSign.CAPRICORN,
            Planet.MERCURY to ZodiacSign.VIRGO,
            Planet.JUPITER to ZodiacSign.CANCER,
            Planet.VENUS to ZodiacSign.PISCES,
            Planet.SATURN to ZodiacSign.LIBRA
        )

        private val PLANET_DEBILITATION = mapOf(
            Planet.SUN to ZodiacSign.LIBRA,
            Planet.MOON to ZodiacSign.SCORPIO,
            Planet.MARS to ZodiacSign.CANCER,
            Planet.MERCURY to ZodiacSign.PISCES,
            Planet.JUPITER to ZodiacSign.CAPRICORN,
            Planet.VENUS to ZodiacSign.VIRGO,
            Planet.SATURN to ZodiacSign.ARIES
        )

        private val GOCHARA_FAVORABLE_HOUSES = mapOf(
            Planet.SUN to listOf(3, 6, 10, 11),
            Planet.MOON to listOf(1, 3, 6, 7, 10, 11),
            Planet.MARS to listOf(3, 6, 11),
            Planet.MERCURY to listOf(2, 4, 6, 8, 10, 11),
            Planet.JUPITER to listOf(2, 5, 7, 9, 11),
            Planet.VENUS to listOf(1, 2, 3, 4, 5, 8, 9, 11, 12),
            Planet.SATURN to listOf(3, 6, 11),
            Planet.RAHU to listOf(3, 6, 10, 11),
            Planet.KETU to listOf(3, 6, 9, 11)
        )

        private val GOCHARA_VEDHA_PAIRS = mapOf(
            Planet.SUN to mapOf(3 to 9, 6 to 12, 10 to 4, 11 to 5),
            Planet.MOON to mapOf(1 to 5, 3 to 9, 6 to 12, 7 to 2, 10 to 4, 11 to 8),
            Planet.MARS to mapOf(3 to 12, 6 to 9, 11 to 5),
            Planet.MERCURY to mapOf(2 to 5, 4 to 3, 6 to 9, 8 to 1, 10 to 8, 11 to 12),
            Planet.JUPITER to mapOf(2 to 12, 5 to 4, 7 to 3, 9 to 10, 11 to 8),
            Planet.VENUS to mapOf(1 to 8, 2 to 7, 3 to 1, 4 to 10, 5 to 9, 8 to 5, 9 to 11, 11 to 6, 12 to 3),
            Planet.SATURN to mapOf(3 to 12, 6 to 9, 11 to 5),
            Planet.RAHU to mapOf(3 to 12, 6 to 9, 10 to 4, 11 to 5),
            Planet.KETU to mapOf(3 to 12, 6 to 9, 9 to 10, 11 to 5)
        )

        private val TRANSIT_PLANET_WEIGHTS = mapOf(
            Planet.SUN to 1.1,
            Planet.MOON to 1.4,
            Planet.MARS to 1.0,
            Planet.MERCURY to 1.0,
            Planet.JUPITER to 1.3,
            Planet.VENUS to 1.1,
            Planet.SATURN to 1.2,
            Planet.RAHU to 0.9,
            Planet.KETU to 0.9
        )

        private val DAY_LORD_AREA_FAVORABILITY = mapOf(
            Planet.SUN to setOf(LifeArea.CAREER, LifeArea.HEALTH),
            Planet.MOON to setOf(LifeArea.FAMILY, LifeArea.LOVE),
            Planet.MARS to setOf(LifeArea.HEALTH, LifeArea.CAREER),
            Planet.MERCURY to setOf(LifeArea.CAREER, LifeArea.FINANCE),
            Planet.JUPITER to setOf(LifeArea.SPIRITUALITY, LifeArea.FINANCE, LifeArea.FAMILY),
            Planet.VENUS to setOf(LifeArea.LOVE, LifeArea.FINANCE),
            Planet.SATURN to setOf(LifeArea.CAREER, LifeArea.SPIRITUALITY)
        )

        private val DAY_LORD_AREA_CHALLENGES = mapOf(
            Planet.SUN to setOf(LifeArea.LOVE),
            Planet.MOON to setOf(LifeArea.CAREER),
            Planet.MARS to setOf(LifeArea.LOVE, LifeArea.FAMILY),
            Planet.MERCURY to setOf(LifeArea.HEALTH),
            Planet.JUPITER to setOf(LifeArea.HEALTH),
            Planet.VENUS to setOf(LifeArea.HEALTH),
            Planet.SATURN to setOf(LifeArea.LOVE, LifeArea.FAMILY)
        )

        private val DASHA_ENERGY_MODIFIERS = mapOf(
            Planet.JUPITER to 1.5,
            Planet.VENUS to 1.5,
            Planet.MERCURY to 1.0,
            Planet.MOON to 1.0,
            Planet.SUN to 0.5,
            Planet.SATURN to -0.5,
            Planet.MARS to -0.5,
            Planet.RAHU to -1.0,
            Planet.KETU to -1.0
        )

        private val DASHA_LORD_THEMES_KEYS = mapOf(
            Planet.JUPITER to StringKey.THEME_EXPANSION_WISDOM,
            Planet.VENUS to StringKey.THEME_HARMONY_BEAUTY,
            Planet.SATURN to StringKey.THEME_DISCIPLINE_GROWTH,
            Planet.MERCURY to StringKey.THEME_COMMUNICATION_LEARNING,
            Planet.MARS to StringKey.THEME_ENERGY_INITIATIVE,
            Planet.SUN to StringKey.THEME_SELF_EXPRESSION,
            Planet.MOON to StringKey.THEME_INTUITION_NURTURING,
            Planet.RAHU to StringKey.THEME_TRANSFORMATION,
            Planet.KETU to StringKey.THEME_SPIRITUAL_LIBERATION
        )

        private val LUNAR_PHASES_KEYS: List<Triple<Int, StringKeyInterface, StringKeyInterface>> = listOf(
            Triple(0, StringKey.PERIOD_TODAY, StringKey.MSG_MAY_TAKE_MOMENT),
            Triple(7, StringKeyHoroscope.LUNAR_FIRST_QUARTER, StringKeyHoroscope.LUNAR_ACTION),
            Triple(14, StringKeyHoroscope.LUNAR_FULL_MOON, StringKeyHoroscope.LUNAR_COMPLETION)
        )

        private val FAVORABLE_DAYS_KEYS = mapOf(
            java.time.DayOfWeek.THURSDAY to StringKeyHoroscope.DAY_JUPITER,
            java.time.DayOfWeek.FRIDAY to StringKeyHoroscope.DAY_VENUS
        )

        private val PLANET_DIRECTIONS_MAP = mapOf(
            Planet.SUN to "EAST",
            Planet.MARS to "EAST",
            Planet.MOON to "NORTHWEST",
            Planet.VENUS to "SOUTHEAST",
            Planet.MERCURY to "NORTH",
            Planet.JUPITER to "NORTHEAST",
            Planet.SATURN to "WEST",
            Planet.RAHU to "SOUTHWEST",
            Planet.KETU to "NORTHWEST"
        )

        private val PLANET_GEMSTONES_MAP = mapOf(
            Planet.SUN to "RUBY",
            Planet.MOON to "PEARL",
            Planet.MARS to "RED_CORAL",
            Planet.MERCURY to "EMERALD",
            Planet.JUPITER to "YELLOW_SAPPHIRE",
            Planet.VENUS to "DIAMOND",
            Planet.SATURN to "BLUE_SAPPHIRE",
            Planet.RAHU to "HESSONITE",
            Planet.KETU to "CATS_EYE"
        )
    }
}
