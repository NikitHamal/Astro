package com.jyotish.sakha.data.ai.agent

import android.content.Context
import android.util.Log
import com.jyotish.sakha.data.ai.provider.ToolCall
import com.jyotish.sakha.data.repository.ChartRepository
import com.jyotish.sakha.ephemeris.*
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.ZodiacSign
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AstroToolExecutor @Inject constructor(
    private val chartRepository: ChartRepository,
    private val ephemerisEngine: SwissEphemerisEngine,
    private val transitAnalyzer: TransitAnalyzer,
    private val appContext: Context
) {
    class ExecutionContext internal constructor(
        internal val preloadedProfileId: Long?,
        internal val preloadedChart: VedicChart?,
        internal val hasPreloadedChart: Boolean
    ) {
        internal data class CachedTransit(
            val dateTime: LocalDateTime,
            val chart: VedicChart
        )

        private val dashaMutex = Mutex()
        private val dashaCache = mutableMapOf<Long, DashaCalculator.DashaTimeline>()

        private val transitMutex = Mutex()
        private val transitCache = mutableMapOf<Long, CachedTransit>()

        internal suspend fun getOrComputeDasha(
            profileId: Long,
            compute: () -> DashaCalculator.DashaTimeline
        ): DashaCalculator.DashaTimeline = dashaMutex.withLock {
            dashaCache[profileId]?.let { return it }
            val computed = compute()
            dashaCache[profileId] = computed
            computed
        }

        internal suspend fun getOrComputeTransit(
            profileId: Long,
            compute: () -> CachedTransit
        ): CachedTransit = transitMutex.withLock {
            transitCache[profileId]?.let { return it }
            val computed = compute()
            transitCache[profileId] = computed
            computed
        }
    }

    private val panchangaCalculator by lazy { PanchangaCalculator(appContext) }

    internal var dashaTimelineCalculator: (VedicChart) -> DashaCalculator.DashaTimeline =
        DashaCalculator::calculateDashaTimeline

    internal var transitChartCalculator: (BirthData) -> VedicChart =
        { birthData -> ephemerisEngine.calculateVedicChart(birthData) }

    internal var shadbalaCalculator: (VedicChart) -> ShadbalaAnalysis =
        { chart -> ShadbalaCalculator.calculateShadbala(appContext, chart) }

    internal var nowProvider: () -> LocalDateTime =
        LocalDateTime::now

    @Volatile
    private var currentProfileId: Long? = null

    fun setCurrentProfileId(id: Long?) {
        currentProfileId = id
    }

    suspend fun createExecutionContext(profileId: Long?): ExecutionContext {
        if (profileId == null) {
            return ExecutionContext(
                preloadedProfileId = null,
                preloadedChart = null,
                hasPreloadedChart = false
            )
        }
        val chart = chartRepository.getChartById(profileId)
        return ExecutionContext(
            preloadedProfileId = profileId,
            preloadedChart = chart,
            hasPreloadedChart = true
        )
    }

    suspend fun execute(toolCall: ToolCall): Map<String, Any?> = execute(toolCall, context = null)

    internal suspend fun execute(toolCall: ToolCall, context: ExecutionContext?): Map<String, Any?> {
        val args = parseToolArguments(toolCall.arguments).getOrElse { e ->
            Log.w(TAG, "execute: failed to parse JSON arguments for tool=${toolCall.name}", e)
            return mapOf(
                "ok" to false,
                "error" to "Invalid JSON arguments for tool '${toolCall.name}': ${e.message ?: "malformed JSON"}"
            )
        }

        return when (toolCall.name) {
            "list_capabilities" -> listCapabilities()
            "list_profiles" -> listProfiles()
            "get_current_profile" -> getCurrentProfile(args, context)
            "set_current_profile" -> setCurrentProfile(args)
            "get_chart_snapshot" -> getChartSnapshot(args, context)
            "get_panchang" -> getPanchang(args, context)
            "get_planet_positions" -> getPlanetPositions(args, context)
            "get_divisional_chart" -> getDivisionalChart(args, context)
            "get_dasha_timeline" -> getDashaTimeline(args, context)
            "get_yoga_summary" -> getYogaSummary(args, context)
            "get_shadbala_summary" -> getShadbalaSummary(args, context)
            "get_house_analysis" -> getHouseAnalysis(args, context)
            "get_transit_snapshot" -> getTransitSnapshot(args, context)
            "get_full_profile_analysis" -> getFullProfileAnalysis(args, context)
            "get_predictive_insights" -> getPredictiveInsights(args, context)
            "run_matchmaking" -> runMatchmaking(args)
            "get_avastha_summary" -> getAvasthaSummary(args, context)
            "get_vedic_factors" -> getChart(args, context)?.let { VedicFactors.compute(it) }
                ?: mapOf("ok" to false, "error" to "No profile selected.")
            "search_location" -> mapOf("ok" to false, "error" to "Location search requires UI interaction. Please enter the location in the chart input screen.")
            else -> mapOf("ok" to false, "error" to "Unknown tool: ${toolCall.name}")
        }
    }

    private fun listCapabilities(): Map<String, Any?> {
        val tools = AstroToolDefinitions.TOOLS.map { tool ->
            mapOf(
                "name" to tool.name,
                "description" to tool.description,
                "parameters" to tool.parameters.map { (name, param) ->
                    mapOf(
                        "name" to name,
                        "type" to param.type,
                        "required" to param.required,
                        "description" to param.description
                    )
                }
            )
        }
        return mapOf("ok" to true, "capabilities" to tools)
    }

    private suspend fun listProfiles(): Map<String, Any?> {
        val charts = chartRepository.getAllCharts().first()
        val profiles = charts.map { chart ->
            mapOf(
                "id" to chart.id,
                "name" to PromptSanitizer.sanitizeField(chart.name, PromptSanitizer.MAX_NAME_LENGTH),
                "dateTime" to chart.dateTime,
                "location" to PromptSanitizer.sanitizeField(chart.location, PromptSanitizer.MAX_LOCATION_LENGTH),
                "latitude" to chart.latitude,
                "longitude" to chart.longitude,
                "timezone" to PromptSanitizer.sanitizeField(chart.timezone, PromptSanitizer.MAX_TIMEZONE_LENGTH)
            )
        }
        val currentId = currentProfileId
        return mapOf(
            "ok" to true,
            "profiles" to profiles,
            "currentProfileId" to currentId,
            "total" to profiles.size
        )
    }

    private fun resolveProfileId(args: Map<String, Any?>, context: ExecutionContext?): Long? {
        return (args["profileId"] as? Number)?.toLong() ?: context?.preloadedProfileId ?: currentProfileId
    }

    private suspend fun loadChart(profileId: Long, context: ExecutionContext?): VedicChart? {
        if (context != null && context.hasPreloadedChart && context.preloadedProfileId == profileId) {
            return context.preloadedChart
        }
        return chartRepository.getChartById(profileId)
    }

    private suspend fun getCurrentProfile(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val profileId = resolveProfileId(args, context)
        if (profileId == null) {
            return mapOf(
                "ok" to false,
                "error" to "No current profile selected. Please select or create a profile first."
            )
        }
        val chart = loadChart(profileId, context)
            ?: return mapOf("ok" to false, "error" to "Profile not found: $profileId")

        return formatCurrentProfileResult(chart)
    }

    private suspend fun setCurrentProfile(args: Map<String, Any?>): Map<String, Any?> {
        val profileId = (args["profileId"] as? Number)?.toLong()
            ?: return mapOf("ok" to false, "error" to "profileId is required")
        val chart = chartRepository.getChartById(profileId)
            ?: return mapOf("ok" to false, "error" to "Profile not found: $profileId")
        currentProfileId = profileId
        return mapOf(
            "ok" to true,
            "profileId" to profileId,
            "name" to PromptSanitizer.sanitizeField(chart.birthData.name, PromptSanitizer.MAX_NAME_LENGTH)
        )
    }

    private suspend fun getChart(args: Map<String, Any?>, context: ExecutionContext?): VedicChart? {
        val profileId = resolveProfileId(args, context) ?: return null
        return loadChart(profileId, context)
    }

    private suspend fun getChartSnapshot(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected. Use set_current_profile or provide profileId.")
        val includeRaw = args["includeRaw"] as? Boolean ?: false

        val positions = chart.planetPositions.associate { pos ->
            pos.planet.name to mapOf(
                "sign" to pos.sign.name,
                "degree" to pos.degree,
                "nakshatra" to pos.nakshatra.name,
                "pada" to pos.nakshatraPada,
                "house" to pos.house,
                "retrograde" to pos.isRetrograde,
                "longitude" to if (includeRaw) pos.longitude else null,
                "speed" to if (includeRaw) pos.speed else null
            ).filterValues { it != null }
        }

        val houses = chart.houseCusps.mapIndexed { idx, cusp ->
            (idx + 1) to mapOf(
                "cusp" to cusp,
                "sign" to ZodiacSign.fromLongitude(cusp).name
            )
        }.toMap()

        return mapOf(
            "ok" to true,
            "profile" to mapOf(
                "id" to chart.id,
                "name" to PromptSanitizer.sanitizeField(chart.birthData.name, PromptSanitizer.MAX_NAME_LENGTH),
                "datetime" to chart.birthData.dateTime.toString(),
                "location" to PromptSanitizer.sanitizeField(chart.birthData.location, PromptSanitizer.MAX_LOCATION_LENGTH)
            ),
            "ascendant" to mapOf(
                "longitude" to chart.ascendant,
                "sign" to ZodiacSign.fromLongitude(chart.ascendant).name
            ),
            "ayanamsa" to mapOf(
                "value" to chart.ayanamsa,
                "name" to chart.ayanamsaName
            ),
            "planets" to positions,
            "houses" to houses
        )
    }

    private suspend fun getPanchang(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")
        val (date, dateError) = parseDateIsoArg(args["dateIso"])
        if (dateError != null) return dateError
        val resolvedDate = date ?: LocalDate.now()

        return try {
            val dateTime = resolvedDate.atStartOfDay()
            val panchang = panchangaCalculator.calculatePanchanga(
                dateTime = dateTime,
                latitude = chart.birthData.latitude,
                longitude = chart.birthData.longitude,
                timezone = chart.birthData.timezone
            )
            mapOf(
                "ok" to true,
                "date" to resolvedDate.toString(),
                "panchang" to mapOf(
                    "tithi" to panchang.tithi.tithi.displayName,
                    "nakshatra" to panchang.nakshatra.nakshatra.displayName,
                    "yoga" to panchang.yoga.yoga.displayName,
                    "karana" to panchang.karana.karana.displayName,
                    "weekday" to panchang.vara.displayName
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "getPanchang: calculation failed", e)
            mapOf("ok" to false, "error" to "Panchang calculation failed: ${e.message}")
        }
    }

    private suspend fun getPlanetPositions(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        val (requestedPlanets, planetsError) = parsePlanetsArg(args["planets"])
        if (planetsError != null) return planetsError
        val activePlanets = requestedPlanets ?: Planet.values().toList()

        val positions = chart.planetPositions
            .filter { it.planet in activePlanets }
            .associate { pos ->
                pos.planet.name to mapOf(
                    "sign" to pos.sign.name,
                    "degree" to pos.degree,
                    "minutes" to pos.minutes,
                    "nakshatra" to pos.nakshatra.name,
                    "pada" to pos.nakshatraPada,
                    "house" to pos.house,
                    "retrograde" to pos.isRetrograde,
                    "longitude" to pos.longitude,
                    "speed" to pos.speed
                )
            }

        return mapOf(
            "ok" to true,
            "profileId" to chart.id,
            "planets" to positions
        )
    }

    private suspend fun getDivisionalChart(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")
        val (chartType, divError) = parseDivisionalArg(args["divisional"])
        if (divError != null || chartType == null) {
            return divError ?: mapOf("ok" to false, "error" to "divisional parameter is required (e.g., D9, D10)")
        }

        return try {
            val divChart = DivisionalChartCalculator.calculateDivisionalChart(chart, chartType)
            mapOf(
                "ok" to true,
                "divisional" to chartType.shortName,
                "name" to chartType.displayName,
                "ascendant" to mapOf(
                    "longitude" to divChart.ascendantLongitude,
                    "sign" to divChart.ascendantSign.name
                ),
                "planets" to divChart.planetPositions.associate { pos ->
                    pos.planet.name to mapOf(
                        "sign" to pos.sign.name,
                        "degree" to pos.degree,
                        "house" to pos.house
                    )
                }
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Divisional chart calculation failed: ${e.message}")
        }
    }

    private suspend fun getDashaTimeline(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val profileId = resolveProfileId(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")
        val chart = loadChart(profileId, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        return try {
            val dashaTimeline = if (context != null) {
                context.getOrComputeDasha(profileId) { dashaTimelineCalculator(chart) }
            } else {
                dashaTimelineCalculator(chart)
            }
            val mahadashas = dashaTimeline.mahadashas.take(10).map { md ->
                mapOf(
                    "planet" to md.planet.name,
                    "startDate" to md.startDate.toString(),
                    "endDate" to md.endDate.toString(),
                    "durationYears" to md.durationYears,
                    "antardashas" to md.antardashas.take(9).map { ad ->
                        mapOf(
                            "planet" to ad.planet.name,
                            "startDate" to ad.startDate.toString(),
                            "endDate" to ad.endDate.toString(),
                            "durationYears" to ad.durationYears
                        )
                    }
                )
            }
            mapOf(
                "ok" to true,
                "profileId" to chart.id,
                "system" to "vimshottari",
                "mahadashas" to mahadashas,
                "currentMahadasha" to dashaTimeline.currentMahadasha?.let {
                    mapOf("planet" to it.planet.name, "startDate" to it.startDate.toString())
                }
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Dasha calculation failed: ${e.message}")
        }
    }

    private suspend fun getYogaSummary(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        return try {
            val yogaAnalysis = YogaCalculator.calculateYogas(chart)
            val limit = (args["limit"] as? Number)?.toInt() ?: 20
            val yogaList = yogaAnalysis.allYogas.take(limit).map { yoga ->
                mapOf(
                    "name" to yoga.name,
                    "category" to yoga.category.name,
                    "description" to yoga.description,
                    "strength" to yoga.strengthPercentage,
                    "isAuspicious" to yoga.isAuspicious,
                    "participatingPlanets" to yoga.planets.map { it.name }
                )
            }
            mapOf(
                "ok" to true,
                "profileId" to chart.id,
                "totalYogas" to yogaAnalysis.allYogas.size,
                "dominantCategory" to yogaAnalysis.dominantYogaCategory.name,
                "overallStrength" to yogaAnalysis.overallYogaStrength,
                "yogas" to yogaList
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Yoga detection failed: ${e.message}")
        }
    }

    private suspend fun getShadbalaSummary(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        return try {
            val shadbala = shadbalaCalculator(chart)
            mapOf(
                "ok" to true,
                "profileId" to chart.id,
                "shadbala" to shadbala.planetaryStrengths.map { (planet, balance) ->
                    planet.name to mapOf(
                        "totalRupas" to balance.totalRupas,
                        "requiredRupas" to balance.requiredRupas,
                        "percentage" to balance.percentageOfRequired,
                        "isStrong" to balance.isStrong
                    )
                }.toMap()
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Shadbala calculation failed: ${e.message}")
        }
    }

    private suspend fun getHouseAnalysis(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        val houses = (args["houses"] as? List<*>)?.mapNotNull {
            (it as? Number)?.toInt()
        } ?: (1..12).toList()

        val houseAnalysis = houses.associateWith { houseNum ->
            val cuspIndex = houseNum - 1
            val cusp = if (cuspIndex < chart.houseCusps.size) chart.houseCusps[cuspIndex] else 0.0
            val sign = if (cusp > 0) ZodiacSign.fromLongitude(cusp).name else "Unknown"
            val occupants = chart.planetPositions.filter { it.house == houseNum }.map { it.planet.name }
            mapOf(
                "cusp" to cusp,
                "sign" to sign,
                "occupants" to occupants
            )
        }

        return mapOf(
            "ok" to true,
            "profileId" to chart.id,
            "houses" to houseAnalysis
        )
    }

    private suspend fun getTransitSnapshot(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val profileId = resolveProfileId(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")
        val chart = loadChart(profileId, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        return try {
            val cachedTransit = if (context != null) {
                context.getOrComputeTransit(profileId) {
                    val transitDateTime = nowProvider()
                    val transitBirthData = chart.birthData.copy(dateTime = transitDateTime)
                    ExecutionContext.CachedTransit(
                        dateTime = transitDateTime,
                        chart = transitChartCalculator(transitBirthData)
                    )
                }
            } else {
                val transitDateTime = nowProvider()
                val transitBirthData = chart.birthData.copy(dateTime = transitDateTime)
                ExecutionContext.CachedTransit(
                    dateTime = transitDateTime,
                    chart = transitChartCalculator(transitBirthData)
                )
            }
            val transitChart = cachedTransit.chart

            val positions = transitChart.planetPositions.associate { pos ->
                pos.planet.name to mapOf(
                    "sign" to pos.sign.name,
                    "degree" to pos.degree,
                    "nakshatra" to pos.nakshatra.name,
                    "house" to pos.house,
                    "retrograde" to pos.isRetrograde,
                    "longitude" to pos.longitude
                )
            }

            mapOf(
                "ok" to true,
                "profileId" to chart.id,
                "date" to cachedTransit.dateTime.toString(),
                "summary" to mapOf(
                    "ayanamsaName" to chart.ayanamsaName,
                    "transitPlanets" to positions
                )
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Transit calculation failed: ${e.message}")
        }
    }

    private suspend fun getFullProfileAnalysis(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        val chartSnapshot = getChartSnapshot(args, context)
        val yogaSummary = getYogaSummary(args, context)
        val dashaTimeline = getDashaTimeline(args, context)

        return mapOf(
            "ok" to true,
            "profileId" to chart.id,
            "chart" to chartSnapshot,
            "yogas" to yogaSummary,
            "dashas" to dashaTimeline
        )
    }

    private suspend fun getPredictiveInsights(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        val transitSnapshot = getTransitSnapshot(args, context)
        val dashaTimeline = getDashaTimeline(args, context)

        return mapOf(
            "ok" to true,
            "profileId" to chart.id,
            "transits" to transitSnapshot,
            "currentDasha" to dashaTimeline
        )
    }

    private suspend fun runMatchmaking(args: Map<String, Any?>): Map<String, Any?> {
        val profileId1 = (args["profileId1"] as? Number)?.toLong()
            ?: return mapOf("ok" to false, "error" to "profileId1 is required")
        val profileId2 = (args["profileId2"] as? Number)?.toLong()
            ?: return mapOf("ok" to false, "error" to "profileId2 is required")

        val chart1 = chartRepository.getChartById(profileId1)
            ?: return mapOf("ok" to false, "error" to "Profile 1 not found: $profileId1")
        val chart2 = chartRepository.getChartById(profileId2)
            ?: return mapOf("ok" to false, "error" to "Profile 2 not found: $profileId2")

        return try {
            val result = MatchmakingCalculator.calculateMatchmaking(chart1, chart2)
            mapOf(
                "ok" to true,
                "profile1" to mapOf("id" to chart1.id, "name" to PromptSanitizer.sanitizeField(chart1.birthData.name, PromptSanitizer.MAX_NAME_LENGTH)),
                "profile2" to mapOf("id" to chart2.id, "name" to PromptSanitizer.sanitizeField(chart2.birthData.name, PromptSanitizer.MAX_NAME_LENGTH)),
                "totalPoints" to result.totalPoints,
                "maxPoints" to result.maxPoints,
                "percentage" to result.percentage,
                "rating" to result.rating.name,
                "summary" to result.summary
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Matchmaking calculation failed: ${e.message}")
        }
    }

    private suspend fun getAvasthaSummary(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        return try {
            val avasthas = AvasthaCalculator.analyzeAvasthas(chart, com.jyotish.sakha.core.common.Language.ENGLISH)
            mapOf(
                "ok" to true,
                "profileId" to chart.id,
                "avasthas" to avasthas.planetaryAvasthas.associate { pa ->
                    pa.planet.name to mapOf(
                        "dignity" to pa.deeptadiAvastha.name,
                        "ageState" to pa.baladiAvastha.name,
                        "activityState" to pa.jagradadiAvastha.name
                    )
                }
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Avastha calculation failed: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "AstroToolExecutor"

        internal fun parseToolArguments(rawArguments: String): Result<Map<String, Any?>> {
            val trimmed = rawArguments.trim()
            if (trimmed.isEmpty()) return Result.success(emptyMap())
            return try {
                val element = Json.parseToJsonElement(trimmed)
                if (element !is JsonObject) {
                    return Result.failure(IllegalArgumentException("Tool arguments must be a JSON object"))
                }
                val mapped = element.entries.associate { (k, v) -> k to unwrapJsonElement(v) }
                Result.success(mapped)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        private fun unwrapJsonElement(element: JsonElement): Any? = when (element) {
            is JsonNull -> null
            is JsonPrimitive -> {
                if (element.isString) {
                    element.content
                } else {
                    element.booleanOrNull ?: element.longOrNull ?: element.doubleOrNull ?: element.content
                }
            }
            is JsonArray -> element.map { unwrapJsonElement(it) }
            is JsonObject -> element.entries.associate { (k, v) -> k to unwrapJsonElement(v) }
        }

        internal fun formatCurrentProfileResult(chart: VedicChart): Map<String, Any?> {
            return mapOf(
                "ok" to true,
                "profile" to mapOf(
                    "id" to chart.id,
                    "name" to PromptSanitizer.sanitizeField(chart.birthData.name, PromptSanitizer.MAX_NAME_LENGTH),
                    "datetime" to chart.birthData.dateTime.toString(),
                    "lat" to chart.birthData.latitude,
                    "lng" to chart.birthData.longitude,
                    "timezone" to PromptSanitizer.sanitizeField(chart.birthData.timezone, PromptSanitizer.MAX_TIMEZONE_LENGTH),
                    "location" to PromptSanitizer.sanitizeField(chart.birthData.location, PromptSanitizer.MAX_LOCATION_LENGTH),
                    "gender" to (chart.birthData.gender?.name ?: "OTHER")
                )
            )
        }

        internal fun parseDateIsoArg(rawDate: Any?): Pair<LocalDate?, Map<String, Any?>?> {
            return when {
                rawDate == null -> LocalDate.now() to null
                rawDate !is String -> {
                    Log.w(TAG, "getPanchang: dateIso parameter is not a string")
                    null to mapOf(
                        "ok" to false,
                        "error" to "Invalid dateIso parameter. Expected ISO-8601 date string (YYYY-MM-DD)."
                    )
                }
                rawDate.isBlank() -> LocalDate.now() to null
                else -> try {
                    LocalDate.parse(rawDate.trim()) to null
                } catch (e: Exception) {
                    Log.w(TAG, "getPanchang: invalid dateIso parameter", e)
                    null to mapOf(
                        "ok" to false,
                        "error" to "Invalid dateIso parameter '${PromptSanitizer.sanitizeField(rawDate, 32)}'. Expected ISO-8601 date (YYYY-MM-DD)."
                    )
                }
            }
        }

        internal fun parsePlanetsArg(rawPlanets: Any?): Pair<List<Planet>?, Map<String, Any?>?> {
            return when {
                rawPlanets == null -> Planet.values().toList() to null
                rawPlanets !is List<*> -> {
                    Log.w(TAG, "getPlanetPositions: planets parameter is not a list")
                    null to mapOf(
                        "ok" to false,
                        "error" to "Invalid planets parameter. Expected a list of planet names (e.g., SUN, MOON, MARS)."
                    )
                }
                else -> {
                    val parsed = mutableListOf<Planet>()
                    val invalid = mutableListOf<String>()
                    for (entry in rawPlanets) {
                        val name = entry?.toString()?.trim().orEmpty()
                        try {
                            parsed.add(Planet.valueOf(name.uppercase()))
                        } catch (e: Exception) {
                            Log.w(TAG, "getPlanetPositions: invalid planet '$name'", e)
                            invalid.add(name.ifEmpty { "<empty>" })
                        }
                    }
                    if (invalid.isNotEmpty()) {
                        null to mapOf(
                            "ok" to false,
                            "error" to "Invalid planet parameter(s): ${invalid.joinToString(", ")}. Valid values: ${Planet.values().joinToString(", ") { it.name }}."
                        )
                    } else {
                        parsed.ifEmpty { Planet.values().toList() } to null
                    }
                }
            }
        }

        internal fun parseDivisionalArg(rawDivisional: Any?): Pair<DivisionalChartType?, Map<String, Any?>?> {
            val divisional = rawDivisional as? String
                ?: return null to mapOf("ok" to false, "error" to "divisional parameter is required (e.g., D9, D10)")
            val normalizedDiv = divisional.trim()
            val chartType = try {
                DivisionalChartType.values().find {
                    it.shortName.equals(normalizedDiv, ignoreCase = true) ||
                        it.name.equals(normalizedDiv, ignoreCase = true) ||
                        it.name.startsWith("D${normalizedDiv.removePrefix("D").removePrefix("d")}_", ignoreCase = true)
                }
            } catch (e: Exception) {
                Log.w(TAG, "getDivisionalChart: failed to resolve divisional parameter '$normalizedDiv'", e)
                null
            }
            if (chartType == null) {
                Log.w(TAG, "getDivisionalChart: unsupported divisional parameter '$normalizedDiv'")
                return null to mapOf(
                    "ok" to false,
                    "error" to "Invalid divisional parameter '${PromptSanitizer.sanitizeField(normalizedDiv, 32)}'. Supported values: ${DivisionalChartType.values().joinToString(", ") { it.shortName }}."
                )
            }
            return chartType to null
        }
    }
}
