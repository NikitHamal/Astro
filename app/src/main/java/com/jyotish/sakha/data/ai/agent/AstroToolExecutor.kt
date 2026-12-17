package com.jyotish.sakha.data.ai.agent

import android.content.Context
import com.jyotish.sakha.data.ai.provider.ToolCall
import com.jyotish.sakha.data.repository.ChartRepository
import com.jyotish.sakha.ephemeris.*
import com.jyotish.sakha.ephemeris.jaimini.DrigDashaCalculator
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaCalculator
import com.jyotish.sakha.ephemeris.shoola.ShoolaDashaResult
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.ZodiacSign
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AstroToolExecutor {
    private val chartRepository: ChartRepository
    private val ephemerisEngine: SwissEphemerisEngine?
    private val transitAnalyzer: TransitAnalyzer?
    private val appContext: Context?

    @Inject
    constructor(
        chartRepository: ChartRepository,
        ephemerisEngine: SwissEphemerisEngine,
        transitAnalyzer: TransitAnalyzer,
        appContext: Context
    ) {
        this.chartRepository = chartRepository
        this.ephemerisEngine = ephemerisEngine
        this.transitAnalyzer = transitAnalyzer
        this.appContext = appContext
    }

    internal constructor(chartRepository: ChartRepository) {
        this.chartRepository = chartRepository
        this.ephemerisEngine = null
        this.transitAnalyzer = null
        this.appContext = null
    }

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
        private val dashaCache = mutableMapOf<Pair<Long, String>, Any?>()

        private val transitMutex = Mutex()
        private val transitCache = mutableMapOf<Long, CachedTransit>()

        internal suspend fun <T> getOrComputeDasha(
            profileId: Long,
            system: String,
            compute: () -> T
        ): T = dashaMutex.withLock {
            val key = profileId to system
            if (dashaCache.containsKey(key)) {
                @Suppress("UNCHECKED_CAST")
                return dashaCache[key] as T
            }
            val computed = compute()
            dashaCache[key] = computed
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

    private val panchangaCalculator by lazy {
        PanchangaCalculator(requireNotNull(appContext) { "Context is required for PanchangaCalculator" })
    }

    internal var dashaTimelineCalculator: (VedicChart) -> DashaCalculator.DashaTimeline =
        DashaCalculator::calculateDashaTimeline

    internal var yoginiDashaCalculator: (VedicChart, Int) -> YoginiDashaCalculator.YoginiDashaResult =
        { chart, cycles -> YoginiDashaCalculator.calculateYoginiDasha(chart, numberOfCycles = cycles) }

    internal var charaDashaCalculator: (VedicChart, Int) -> CharaDashaCalculator.CharaDashaResult =
        { chart, cycles -> CharaDashaCalculator.calculateCharaDasha(chart, numberOfCycles = cycles) }

    internal var ashtottariDashaCalculator: (VedicChart) -> AshtottariDashaResult =
        AshtottariDashaCalculator::calculateAshtottariDasha

    internal var ashtottariAntardashaCalculator: (AshtottariMahadasha) -> List<AshtottariAntardasha> =
        { mahadasha -> AshtottariDashaCalculator.calculateAntardashas(mahadasha, nowProvider()) }

    internal var kalachakraDashaCalculator: (VedicChart, Int) -> KalachakraDashaCalculator.KalachakraDashaResult =
        { chart, cycles -> KalachakraDashaCalculator.calculateKalachakraDasha(chart, numberOfCycles = cycles) }

    internal var drigDashaCalculator: (VedicChart, LocalDateTime) -> DrigDashaCalculator.DrigDashaAnalysis =
        { chart, now -> DrigDashaCalculator.calculateDrigDasha(chart, now) }

    internal var shoolaDashaCalculator: (VedicChart) -> ShoolaDashaResult? =
        ShoolaDashaCalculator::calculateShoolaDasha

    internal var sudarshanaDashaCalculator: (VedicChart) -> SudarshanaChakraResult =
        { chart -> SudarshanaChakraDashaCalculator.calculateSudarshana(chart) }

    internal var transitChartCalculator: (BirthData) -> VedicChart =
        { birthData ->
            requireNotNull(ephemerisEngine) { "SwissEphemerisEngine is required for transit calculations" }
                .calculateVedicChart(birthData)
        }

    internal var shadbalaCalculator: (VedicChart) -> ShadbalaAnalysis =
        { chart ->
            ShadbalaCalculator.calculateShadbala(
                requireNotNull(appContext) { "Context is required for ShadbalaCalculator" },
                chart
            )
        }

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
        val args = try {
            val jsonObj = JSONObject(toolCall.arguments)
            jsonObj.keys().asSequence().associateWith { key ->
                val value = jsonObj.get(key)
                when (value) {
                    is org.json.JSONArray -> (0 until value.length()).map { value.get(it) }
                    else -> value
                }
            }
        } catch (_: Exception) {
            emptyMap<String, Any?>()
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
                "name" to chart.name,
                "dateTime" to chart.dateTime,
                "location" to chart.location,
                "latitude" to chart.latitude,
                "longitude" to chart.longitude,
                "timezone" to chart.timezone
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

        return mapOf(
            "ok" to true,
            "profile" to mapOf(
                "id" to chart.id,
                "name" to chart.birthData.name,
                "datetime" to chart.birthData.dateTime.toString(),
                "lat" to chart.birthData.latitude,
                "lng" to chart.birthData.longitude,
                "timezone" to chart.birthData.timezone,
                "location" to chart.birthData.location,
                "gender" to (chart.birthData.gender?.name ?: "OTHER")
            )
        )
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
            "name" to chart.birthData.name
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
                "name" to chart.birthData.name,
                "datetime" to chart.birthData.dateTime.toString(),
                "location" to chart.birthData.location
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
        val dateStr = args["dateIso"] as? String
        val date = try {
            dateStr?.let { LocalDate.parse(it) } ?: LocalDate.now()
        } catch (_: Exception) { LocalDate.now() }

        return try {
            val dateTime = date.atStartOfDay()
            val panchang = panchangaCalculator.calculatePanchanga(
                dateTime = dateTime,
                latitude = chart.birthData.latitude,
                longitude = chart.birthData.longitude,
                timezone = chart.birthData.timezone
            )
            mapOf(
                "ok" to true,
                "date" to date.toString(),
                "panchang" to mapOf(
                    "tithi" to panchang.tithi.tithi.displayName,
                    "nakshatra" to panchang.nakshatra.nakshatra.displayName,
                    "yoga" to panchang.yoga.yoga.displayName,
                    "karana" to panchang.karana.karana.displayName,
                    "weekday" to panchang.vara.displayName
                )
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Panchang calculation failed: ${e.message}")
        }
    }

    private suspend fun getPlanetPositions(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val chart = getChart(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        val requestedPlanets = (args["planets"] as? List<*>)?.mapNotNull {
            try { Planet.valueOf(it.toString().uppercase()) } catch (_: Exception) { null }
        } ?: Planet.values().toList()

        val positions = chart.planetPositions
            .filter { it.planet in requestedPlanets }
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
        val divisional = args["divisional"] as? String
            ?: return mapOf("ok" to false, "error" to "divisional parameter is required (e.g., D9, D10)")

        val chartType = try {
            DivisionalChartType.values().find {
                it.shortName.equals(divisional.replace("D", "D"), ignoreCase = true) ||
                it.shortName.equals(divisional, ignoreCase = true) ||
                it.name.startsWith("D${divisional.removePrefix("D").removePrefix("d")}_", ignoreCase = true)
            } ?: DivisionalChartType.D9_NAVAMSA
        } catch (_: Exception) {
            DivisionalChartType.D9_NAVAMSA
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

    internal suspend fun getDashaTimeline(
        args: Map<String, Any?>,
        context: ExecutionContext?
    ): Map<String, Any?> {
        val profileId = resolveProfileId(args, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")
        val chart = loadChart(profileId, context)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        val rawSystem = when (val value = args["system"]) {
            null -> null
            is String -> value.trim()
            else -> if (value == JSONObject.NULL) null else value.toString().trim()
        }
        val system = if (rawSystem.isNullOrEmpty()) DEFAULT_DASHA_SYSTEM else rawSystem.lowercase()
        if (system !in SUPPORTED_DASHA_SYSTEMS) {
            return mapOf(
                "ok" to false,
                "error" to "Unsupported dasha system '$rawSystem'. Valid systems: ${SUPPORTED_DASHA_SYSTEMS.joinToString(", ")}"
            )
        }

        val windowYears = ((args["windowYears"] as? Number)?.toInt()
            ?: (args["windowYears"] as? String)?.trim()?.toIntOrNull()
            ?: DEFAULT_DASHA_WINDOW_YEARS).coerceIn(MIN_DASHA_WINDOW_YEARS, MAX_DASHA_WINDOW_YEARS)
        val includeAntardashas = (args["includeAntardashas"] as? Boolean)
            ?: (args["includeAntardashas"] as? String)?.trim()?.lowercase()?.toBooleanStrictOrNull()
            ?: true

        val birthDateTime = chart.birthData.dateTime
        val windowEndDateTime = birthDateTime.plusYears(windowYears.toLong())
        val birthDate = birthDateTime.toLocalDate()
        val windowEndDate = birthDate.plusYears(windowYears.toLong())

        return try {
            when (system) {
                "vimshottari" -> {
                    val timeline = getOrComputeSystemDasha(context, profileId, system) {
                        dashaTimelineCalculator(chart)
                    }
                    serializeVimshottariDasha(
                        chart = chart,
                        timeline = timeline,
                        windowYears = windowYears,
                        includeAntardashas = includeAntardashas,
                        birthDateTime = birthDateTime,
                        windowEndDateTime = windowEndDateTime
                    )
                }
                "yogini" -> {
                    val result = getOrComputeSystemDasha(context, profileId, system) {
                        yoginiDashaCalculator(chart, YOGINI_CYCLES)
                    }
                    serializeYoginiDasha(
                        chart = chart,
                        result = result,
                        windowYears = windowYears,
                        includeAntardashas = includeAntardashas,
                        birthDate = birthDate,
                        windowEndDate = windowEndDate
                    )
                }
                "chara" -> {
                    val result = getOrComputeSystemDasha(context, profileId, system) {
                        charaDashaCalculator(chart, CHARA_CYCLES)
                    }
                    serializeCharaDasha(
                        chart = chart,
                        result = result,
                        windowYears = windowYears,
                        includeAntardashas = includeAntardashas,
                        birthDate = birthDate,
                        windowEndDate = windowEndDate
                    )
                }
                "ashtottari" -> {
                    val result = getOrComputeSystemDasha(context, profileId, system) {
                        ashtottariDashaCalculator(chart)
                    }
                    serializeAshtottariDasha(
                        chart = chart,
                        result = result,
                        windowYears = windowYears,
                        includeAntardashas = includeAntardashas,
                        birthDateTime = birthDateTime,
                        windowEndDateTime = windowEndDateTime
                    )
                }
                "kalachakra" -> {
                    val result = getOrComputeSystemDasha(context, profileId, system) {
                        kalachakraDashaCalculator(chart, KALACHAKRA_CYCLES)
                    }
                    serializeKalachakraDasha(
                        chart = chart,
                        result = result,
                        windowYears = windowYears,
                        includeAntardashas = includeAntardashas,
                        birthDate = birthDate,
                        windowEndDate = windowEndDate
                    )
                }
                "drig" -> {
                    val result = getOrComputeSystemDasha(context, profileId, system) {
                        drigDashaCalculator(chart, nowProvider())
                    }
                    serializeDrigDasha(
                        chart = chart,
                        result = result,
                        windowYears = windowYears,
                        includeAntardashas = includeAntardashas,
                        birthDateTime = birthDateTime,
                        windowEndDateTime = windowEndDateTime
                    )
                }
                "shoola" -> {
                    val result = getOrComputeSystemDasha(context, profileId, system) {
                        shoolaDashaCalculator(chart)
                    } ?: return mapOf(
                        "ok" to false,
                        "error" to "Shoola Dasha calculation unavailable for this chart (missing planetary positions)."
                    )
                    serializeShoolaDasha(
                        chart = chart,
                        result = result,
                        windowYears = windowYears,
                        includeAntardashas = includeAntardashas,
                        birthDateTime = birthDateTime,
                        windowEndDateTime = windowEndDateTime
                    )
                }
                "sudarshana" -> {
                    val result = getOrComputeSystemDasha(context, profileId, system) {
                        sudarshanaDashaCalculator(chart)
                    }
                    serializeSudarshanaDasha(
                        chart = chart,
                        result = result,
                        windowYears = windowYears,
                        birthDate = birthDate
                    )
                }
                else -> mapOf(
                    "ok" to false,
                    "error" to "Unsupported dasha system '$rawSystem'. Valid systems: ${SUPPORTED_DASHA_SYSTEMS.joinToString(", ")}"
                )
            }
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Dasha calculation failed: ${e.message}")
        }
    }

    private suspend fun <T> getOrComputeSystemDasha(
        context: ExecutionContext?,
        profileId: Long,
        system: String,
        compute: () -> T
    ): T {
        return if (context != null) {
            context.getOrComputeDasha(profileId, system, compute)
        } else {
            compute()
        }
    }

    private fun overlapsWindow(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        windowStart: LocalDateTime,
        windowEnd: LocalDateTime
    ): Boolean = !endDate.isBefore(windowStart) && startDate.isBefore(windowEnd)

    private fun overlapsWindow(
        startDate: LocalDate,
        endDate: LocalDate,
        windowStart: LocalDate,
        windowEnd: LocalDate
    ): Boolean = !endDate.isBefore(windowStart) && startDate.isBefore(windowEnd)

    private fun serializeVimshottariDasha(
        chart: VedicChart,
        timeline: DashaCalculator.DashaTimeline,
        windowYears: Int,
        includeAntardashas: Boolean,
        birthDateTime: LocalDateTime,
        windowEndDateTime: LocalDateTime
    ): Map<String, Any?> {
        val mahadashas = timeline.mahadashas
            .filter { overlapsWindow(it.startDate, it.endDate, birthDateTime, windowEndDateTime) }
            .map { md ->
                buildMap<String, Any?> {
                    put("planet", md.planet.name)
                    put("startDate", md.startDate.toString())
                    put("endDate", md.endDate.toString())
                    put("durationYears", md.durationYears)
                    if (includeAntardashas) {
                        put("antardashas", md.antardashas.take(9).map { ad ->
                            mapOf(
                                "planet" to ad.planet.name,
                                "startDate" to ad.startDate.toString(),
                                "endDate" to ad.endDate.toString(),
                                "durationYears" to ad.durationYears
                            )
                        })
                    }
                }
            }
        return buildMap {
            put("ok", true)
            put("profileId", chart.id)
            put("system", "vimshottari")
            put("windowYears", windowYears)
            put("mahadashas", mahadashas)
            put("currentMahadasha", timeline.currentMahadasha?.let {
                mapOf(
                    "planet" to it.planet.name,
                    "startDate" to it.startDate.toString(),
                    "endDate" to it.endDate.toString()
                )
            })
            if (includeAntardashas) {
                put("currentAntardasha", timeline.currentAntardasha?.let {
                    mapOf(
                        "planet" to it.planet.name,
                        "startDate" to it.startDate.toString(),
                        "endDate" to it.endDate.toString()
                    )
                })
            }
        }
    }

    private fun serializeYoginiDasha(
        chart: VedicChart,
        result: YoginiDashaCalculator.YoginiDashaResult,
        windowYears: Int,
        includeAntardashas: Boolean,
        birthDate: LocalDate,
        windowEndDate: LocalDate
    ): Map<String, Any?> {
        val mahadashas = result.mahadashas
            .filter { overlapsWindow(it.startDate, it.endDate, birthDate, windowEndDate) }
            .map { md ->
                buildMap<String, Any?> {
                    put("yogini", md.yogini.displayName)
                    put("planet", md.yogini.planet.name)
                    put("nature", md.yogini.nature.name)
                    put("startDate", md.startDate.toString())
                    put("endDate", md.endDate.toString())
                    put("durationYears", md.durationYears)
                    if (includeAntardashas) {
                        put("antardashas", md.antardashas.map { ad ->
                            mapOf(
                                "yogini" to ad.yogini.displayName,
                                "planet" to ad.yogini.planet.name,
                                "startDate" to ad.startDate.toString(),
                                "endDate" to ad.endDate.toString(),
                                "durationDays" to ad.durationDays
                            )
                        })
                    }
                }
            }
        return buildMap {
            put("ok", true)
            put("profileId", chart.id)
            put("system", "yogini")
            put("windowYears", windowYears)
            put("startingYogini", result.startingYogini.displayName)
            put("applicability", mapOf(
                "isRecommended" to result.applicability.isRecommended,
                "score" to result.applicability.applicabilityScore,
                "reasons" to result.applicability.reasons
            ))
            put("mahadashas", mahadashas)
            put("currentMahadasha", result.currentMahadasha?.let {
                mapOf(
                    "yogini" to it.yogini.displayName,
                    "planet" to it.yogini.planet.name,
                    "startDate" to it.startDate.toString(),
                    "endDate" to it.endDate.toString()
                )
            })
            if (includeAntardashas) {
                put("currentAntardasha", result.currentAntardasha?.let {
                    mapOf(
                        "yogini" to it.yogini.displayName,
                        "planet" to it.yogini.planet.name,
                        "startDate" to it.startDate.toString(),
                        "endDate" to it.endDate.toString()
                    )
                })
            }
        }
    }

    private fun serializeCharaDasha(
        chart: VedicChart,
        result: CharaDashaCalculator.CharaDashaResult,
        windowYears: Int,
        includeAntardashas: Boolean,
        birthDate: LocalDate,
        windowEndDate: LocalDate
    ): Map<String, Any?> {
        val mahadashas = result.mahadashas
            .filter { overlapsWindow(it.startDate, it.endDate, birthDate, windowEndDate) }
            .map { md ->
                buildMap<String, Any?> {
                    put("sign", md.sign.name)
                    put("signLord", md.signLord.name)
                    put("startDate", md.startDate.toString())
                    put("endDate", md.endDate.toString())
                    put("durationYears", md.durationYears)
                    if (includeAntardashas) {
                        put("antardashas", md.antardashas.map { ad ->
                            mapOf(
                                "sign" to ad.sign.name,
                                "signLord" to ad.signLord.name,
                                "startDate" to ad.startDate.toString(),
                                "endDate" to ad.endDate.toString(),
                                "durationDays" to ad.durationDays
                            )
                        })
                    }
                }
            }
        return buildMap {
            put("ok", true)
            put("profileId", chart.id)
            put("system", "chara")
            put("windowYears", windowYears)
            put("lagnaSign", result.lagnaSign.name)
            put("startingSign", result.startingSign.name)
            put("countDirection", result.countDirection.name)
            put("karakamsha", result.karakamsha.name)
            put("mahadashas", mahadashas)
            put("currentMahadasha", result.currentMahadasha?.let {
                mapOf(
                    "sign" to it.sign.name,
                    "signLord" to it.signLord.name,
                    "startDate" to it.startDate.toString(),
                    "endDate" to it.endDate.toString()
                )
            })
            if (includeAntardashas) {
                put("currentAntardasha", result.currentAntardasha?.let {
                    mapOf(
                        "sign" to it.sign.name,
                        "signLord" to it.signLord.name,
                        "startDate" to it.startDate.toString(),
                        "endDate" to it.endDate.toString()
                    )
                })
            }
        }
    }

    private fun serializeAshtottariDasha(
        chart: VedicChart,
        result: AshtottariDashaResult,
        windowYears: Int,
        includeAntardashas: Boolean,
        birthDateTime: LocalDateTime,
        windowEndDateTime: LocalDateTime
    ): Map<String, Any?> {
        val mahadashas = result.mahadashas
            .filter { overlapsWindow(it.startDate, it.endDate, birthDateTime, windowEndDateTime) }
            .map { md ->
                buildMap<String, Any?> {
                    put("planet", md.planet.name)
                    put("startDate", md.startDate.toString())
                    put("endDate", md.endDate.toString())
                    put("durationYears", md.actualYears)
                    put("fullPeriodYears", md.periodYears)
                    if (includeAntardashas) {
                        val antardashas = md.antardashas.ifEmpty { ashtottariAntardashaCalculator(md) }
                        put("antardashas", antardashas.map { ad ->
                            mapOf(
                                "planet" to ad.antardashaLord.name,
                                "startDate" to ad.startDate.toString(),
                                "endDate" to ad.endDate.toString(),
                                "durationYears" to ad.periodYears,
                                "relationship" to ad.relationship.name
                            )
                        })
                    }
                }
            }
        return buildMap {
            put("ok", true)
            put("profileId", chart.id)
            put("system", "ashtottari")
            put("windowYears", windowYears)
            put("applicability", mapOf(
                "isApplicable" to result.applicability.isApplicable,
                "reason" to result.applicability.reason,
                "rahuFromLagnaLord" to result.applicability.rahuFromLagnaLord
            ))
            put("mahadashas", mahadashas)
            put("currentMahadasha", result.currentMahadasha?.let {
                mapOf(
                    "planet" to it.planet.name,
                    "startDate" to it.startDate.toString(),
                    "endDate" to it.endDate.toString()
                )
            })
            if (includeAntardashas) {
                put("currentAntardasha", result.currentAntardasha?.let {
                    mapOf(
                        "planet" to it.antardashaLord.name,
                        "startDate" to it.startDate.toString(),
                        "endDate" to it.endDate.toString()
                    )
                })
            }
        }
    }

    private fun serializeKalachakraDasha(
        chart: VedicChart,
        result: KalachakraDashaCalculator.KalachakraDashaResult,
        windowYears: Int,
        includeAntardashas: Boolean,
        birthDate: LocalDate,
        windowEndDate: LocalDate
    ): Map<String, Any?> {
        val mahadashas = result.mahadashas
            .filter { overlapsWindow(it.startDate, it.endDate, birthDate, windowEndDate) }
            .map { md ->
                buildMap<String, Any?> {
                    put("sign", md.sign.name)
                    put("signLord", md.signLord.name)
                    put("startDate", md.startDate.toString())
                    put("endDate", md.endDate.toString())
                    put("durationYears", md.durationYears)
                    put("healthIndicator", md.healthIndicator.name)
                    if (includeAntardashas) {
                        put("antardashas", md.antardashas.map { ad ->
                            mapOf(
                                "sign" to ad.sign.name,
                                "signLord" to ad.signLord.name,
                                "startDate" to ad.startDate.toString(),
                                "endDate" to ad.endDate.toString(),
                                "durationDays" to ad.durationDays,
                                "isDehaSign" to ad.isDehaSign,
                                "isJeevaSign" to ad.isJeevaSign
                            )
                        })
                    }
                }
            }
        return buildMap {
            put("ok", true)
            put("profileId", chart.id)
            put("system", "kalachakra")
            put("windowYears", windowYears)
            put("nakshatraGroup", result.nakshatraGroup.name)
            put("startingSign", result.startingSign.name)
            put("dehaRashi", result.dehaRashi.name)
            put("jeevaRashi", result.jeevaRashi.name)
            put("applicabilityScore", result.applicabilityScore)
            put("mahadashas", mahadashas)
            put("currentMahadasha", result.currentMahadasha?.let {
                mapOf(
                    "sign" to it.sign.name,
                    "signLord" to it.signLord.name,
                    "startDate" to it.startDate.toString(),
                    "endDate" to it.endDate.toString()
                )
            })
            if (includeAntardashas) {
                put("currentAntardasha", result.currentAntardasha?.let {
                    mapOf(
                        "sign" to it.sign.name,
                        "signLord" to it.signLord.name,
                        "startDate" to it.startDate.toString(),
                        "endDate" to it.endDate.toString()
                    )
                })
            }
        }
    }

    private fun serializeDrigDasha(
        chart: VedicChart,
        result: DrigDashaCalculator.DrigDashaAnalysis,
        windowYears: Int,
        includeAntardashas: Boolean,
        birthDateTime: LocalDateTime,
        windowEndDateTime: LocalDateTime
    ): Map<String, Any?> {
        val mahadashas = result.drigDashaSequence
            .filter { overlapsWindow(it.startDate, it.endDate, birthDateTime, windowEndDateTime) }
            .map { md ->
                buildMap<String, Any?> {
                    put("sign", md.sign.name)
                    put("signLord", md.signLord.name)
                    put("startDate", md.startDate.toString())
                    put("endDate", md.endDate.toString())
                    put("durationYears", md.durationYears)
                    put("isMarakaPeriod", md.isMarakaPeriod)
                    if (includeAntardashas) {
                        put("antardashas", md.criticalSubPeriods.map { ad ->
                            mapOf(
                                "sign" to ad.sign.name,
                                "startDate" to ad.startDate.toString(),
                                "endDate" to ad.endDate.toString(),
                                "durationMonths" to ad.durationMonths,
                                "isCritical" to ad.isCritical
                            )
                        })
                    }
                }
            }
        return mapOf(
            "ok" to true,
            "profileId" to chart.id,
            "system" to "drig",
            "windowYears" to windowYears,
            "longevitySpan" to result.longevitySpan.name,
            "estimatedLongevity" to result.estimatedLongevity,
            "brahmaSign" to result.brahmaSign.name,
            "rudraSign" to result.rudraSign.name,
            "maheshwaraSign" to result.maheshwaraSign.name,
            "mahadashas" to mahadashas,
            "currentMahadasha" to result.currentDasha?.let {
                mapOf(
                    "sign" to it.sign.name,
                    "signLord" to it.signLord.name,
                    "startDate" to it.startDate.toString(),
                    "endDate" to it.endDate.toString()
                )
            }
        )
    }

    private fun serializeShoolaDasha(
        chart: VedicChart,
        result: ShoolaDashaResult,
        windowYears: Int,
        includeAntardashas: Boolean,
        birthDateTime: LocalDateTime,
        windowEndDateTime: LocalDateTime
    ): Map<String, Any?> {
        val serializedCurrentAntardashas = if (includeAntardashas) {
            result.antardashas.map { ad ->
                mapOf(
                    "sign" to ad.sign.name,
                    "signLord" to ad.signLord.name,
                    "startDate" to ad.startDate.toString(),
                    "endDate" to ad.endDate.toString(),
                    "durationMonths" to ad.durationMonths,
                    "nature" to ad.nature.name,
                    "healthSeverity" to ad.healthSeverity.name
                )
            }
        } else {
            emptyList()
        }

        val mahadashas = result.mahadashas
            .filter { overlapsWindow(it.startDate, it.endDate, birthDateTime, windowEndDateTime) }
            .map { md ->
                buildMap<String, Any?> {
                    put("sign", md.sign.name)
                    put("signLord", md.signLord.name)
                    put("startDate", md.startDate.toString())
                    put("endDate", md.endDate.toString())
                    put("durationYears", md.durationYears)
                    put("nature", md.nature.name)
                    put("healthSeverity", md.healthSeverity.name)
                    if (includeAntardashas) {
                        val isCurrentPeriod = md == result.currentMahadasha || md.isCurrent
                        put("antardashas", if (isCurrentPeriod) serializedCurrentAntardashas else emptyList())
                    }
                }
            }
        return buildMap {
            put("ok", true)
            put("profileId", chart.id)
            put("system", "shoola")
            put("windowYears", windowYears)
            put("startingSign", result.startingSign.name)
            put("dashaDirection", result.dashaDirection.name)
            put("systemApplicability", result.systemApplicability)
            put("longevityCategory", result.longevityAssessment.category.name)
            put("rudra", result.triMurti.rudra.name)
            put("mahadashas", mahadashas)
            put("currentMahadasha", result.currentMahadasha?.let {
                mapOf(
                    "sign" to it.sign.name,
                    "signLord" to it.signLord.name,
                    "startDate" to it.startDate.toString(),
                    "endDate" to it.endDate.toString()
                )
            })
            if (includeAntardashas) {
                put("currentAntardasha", result.currentAntardasha?.let {
                    mapOf(
                        "sign" to it.sign.name,
                        "signLord" to it.signLord.name,
                        "startDate" to it.startDate.toString(),
                        "endDate" to it.endDate.toString()
                    )
                })
            }
        }
    }

    private fun serializeSudarshanaDasha(
        chart: VedicChart,
        result: SudarshanaChakraResult,
        windowYears: Int,
        birthDate: LocalDate
    ): Map<String, Any?> {
        fun serializeChakra(chakra: ChakraAnalysis): Map<String, Any?> = mapOf(
            "reference" to chakra.reference.name,
            "cycleNumber" to chakra.cycleNumber,
            "activeHouse" to chakra.activeHouse,
            "activeSign" to chakra.activeSign.name,
            "signLord" to chakra.signLord.name,
            "strengthScore" to chakra.strength.score,
            "strengthLevel" to chakra.strength.level.name,
            "planetsInSign" to chakra.planetsInSign.map { it.planet.name }
        )

        val annualPeriods = (1..windowYears).map { age ->
            val houseInCycle = ((age - 1) % SudarshanaChakraDashaCalculator.FULL_CYCLE_YEARS) + 1
            val lagnaSign = ZodiacSign.entries[(result.lagnaReference.ordinal + houseInCycle - 1) % 12]
            val chandraSign = ZodiacSign.entries[(result.moonReference.ordinal + houseInCycle - 1) % 12]
            val suryaSign = ZodiacSign.entries[(result.sunReference.ordinal + houseInCycle - 1) % 12]
            val startDate = birthDate.plusYears((age - 1).toLong())
            val endDate = birthDate.plusYears(age.toLong())
            mapOf(
                "age" to age,
                "activeHouse" to houseInCycle,
                "lagnaSign" to lagnaSign.name,
                "chandraSign" to chandraSign.name,
                "suryaSign" to suryaSign.name,
                "startDate" to startDate.toString(),
                "endDate" to endDate.toString()
            )
        }

        return mapOf(
            "ok" to true,
            "profileId" to chart.id,
            "system" to "sudarshana",
            "windowYears" to windowYears,
            "currentAge" to result.currentAge,
            "currentMahadasha" to mapOf(
                "age" to result.currentAge,
                "lagnaSign" to result.lagnaChakra.activeSign.name,
                "chandraSign" to result.chandraChakra.activeSign.name,
                "suryaSign" to result.suryaChakra.activeSign.name
            ),
            "lagnaChakra" to serializeChakra(result.lagnaChakra),
            "chandraChakra" to serializeChakra(result.chandraChakra),
            "suryaChakra" to serializeChakra(result.suryaChakra),
            "synthesis" to mapOf(
                "combinedStrengthScore" to result.synthesis.combinedStrengthScore,
                "overallAssessment" to result.synthesis.overallAssessment,
                "primaryFocus" to result.synthesis.primaryFocus,
                "secondaryFocus" to result.synthesis.secondaryFocus,
                "commonThemes" to result.synthesis.commonThemes,
                "conflictingThemes" to result.synthesis.conflictingThemes
            ),
            "yearlyProgression" to mapOf(
                "previousYearSummary" to result.yearlyProgression.previousYearSummary,
                "currentYearSummary" to result.yearlyProgression.currentYearSummary,
                "nextYearSummary" to result.yearlyProgression.nextYearSummary,
                "trend" to result.yearlyProgression.trend
            ),
            "mahadashas" to annualPeriods
        )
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
                "profile1" to mapOf("id" to chart1.id, "name" to chart1.birthData.name),
                "profile2" to mapOf("id" to chart2.id, "name" to chart2.birthData.name),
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
        private const val DEFAULT_DASHA_SYSTEM = "vimshottari"
        private const val DEFAULT_DASHA_WINDOW_YEARS = 120
        private const val MIN_DASHA_WINDOW_YEARS = 1
        private const val MAX_DASHA_WINDOW_YEARS = 120
        private const val YOGINI_CYCLES = 4
        private const val CHARA_CYCLES = 2
        private const val KALACHAKRA_CYCLES = 2
        internal val SUPPORTED_DASHA_SYSTEMS = listOf(
            "vimshottari",
            "yogini",
            "ashtottari",
            "chara",
            "drig",
            "kalachakra",
            "shoola",
            "sudarshana"
        )
    }
}
