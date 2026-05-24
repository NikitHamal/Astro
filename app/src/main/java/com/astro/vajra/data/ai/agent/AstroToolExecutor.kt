package com.astro.vajra.data.ai.agent

import android.content.Context
import com.astro.vajra.data.ai.provider.ToolCall
import com.astro.vajra.data.repository.ChartRepository
import com.astro.vajra.ephemeris.*
import com.astro.vajra.core.model.VedicChart
import com.astro.vajra.core.model.Planet
import com.astro.vajra.core.model.BirthData
import com.astro.vajra.core.model.ZodiacSign
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AstroToolExecutor @Inject constructor(
    private val chartRepository: ChartRepository,
    private val ephemerisEngine: SwissEphemerisEngine,
    private val transitAnalyzer: TransitAnalyzer,
    private val appContext: Context
) {
    private val panchangaCalculator by lazy { PanchangaCalculator(appContext) }

    private var currentProfileId: Long? = null

    fun setCurrentProfileId(id: Long?) {
        currentProfileId = id
    }

    suspend fun execute(toolCall: ToolCall): Map<String, Any?> {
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
            "get_current_profile" -> getCurrentProfile(args)
            "set_current_profile" -> setCurrentProfile(args)
            "get_chart_snapshot" -> getChartSnapshot(args)
            "get_panchang" -> getPanchang(args)
            "get_planet_positions" -> getPlanetPositions(args)
            "get_divisional_chart" -> getDivisionalChart(args)
            "get_dasha_timeline" -> getDashaTimeline(args)
            "get_yoga_summary" -> getYogaSummary(args)
            "get_shadbala_summary" -> getShadbalaSummary(args)
            "get_house_analysis" -> getHouseAnalysis(args)
            "get_transit_snapshot" -> getTransitSnapshot(args)
            "get_full_profile_analysis" -> getFullProfileAnalysis(args)
            "get_predictive_insights" -> getPredictiveInsights(args)
            "run_matchmaking" -> runMatchmaking(args)
            "get_avastha_summary" -> getAvasthaSummary(args)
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

    private suspend fun getCurrentProfile(args: Map<String, Any?>): Map<String, Any?> {
        val profileId = (args["profileId"] as? Number)?.toLong() ?: currentProfileId
        if (profileId == null) {
            return mapOf(
                "ok" to false,
                "error" to "No current profile selected. Please select or create a profile first."
            )
        }
        val chart = chartRepository.getChartById(profileId)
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

    private suspend fun getChart(args: Map<String, Any?>): VedicChart? {
        val profileId = (args["profileId"] as? Number)?.toLong() ?: currentProfileId ?: return null
        return chartRepository.getChartById(profileId)
    }

    private suspend fun getChartSnapshot(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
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

private suspend fun getPanchang(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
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
                    "tithi" to panchang.tithi.tithi.name,
                    "nakshatra" to panchang.nakshatra.nakshatra.name,
                    "yoga" to panchang.yoga.yoga.name,
                    "karana" to panchang.karana.karana.name,
                    "weekday" to panchang.vara.displayName
                )
            )
            mapOf(
                "ok" to true,
                "date" to date.toString(),
                "panchang" to mapOf(
                    "tithi" to panchang.tithiName,
                    "nakshatra" to panchang.nakshatraName,
                    "yoga" to panchang.yogaName,
                    "karana" to panchang.karanaName,
                    "weekday" to panchang.weekdayName
                )
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Panchang calculation failed: ${e.message}")
        }
    }
    }

    private suspend fun getPlanetPositions(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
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

    private suspend fun getDivisionalChart(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")
        val divisional = args["divisional"] as? String
            ?: return mapOf("ok" to false, "error" to "divisional parameter is required (e.g., D9, D10)")

        val chartType = try {
            DivisionalChartCalculator.DivisionalChartType.values().find {
                it.shortName.equals(divisional.replace("D", "D"), ignoreCase = true) ||
                it.shortName.equals(divisional, ignoreCase = true) ||
                it.name.startsWith("D${divisional.removePrefix("D").removePrefix("d")}_", ignoreCase = true)
            } ?: DivisionalChartCalculator.DivisionalChartType.D9_NAVAMSA
        } catch (_: Exception) {
            DivisionalChartCalculator.DivisionalChartType.D9_NAVAMSA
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

private suspend fun getDashaTimeline(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        return try {
            val dashaTimeline = DashaCalculator.calculateDashaTimeline(chart)
            val mahadashas = dashaTimeline.mahadashas.take(10).map { md ->
                mapOf(
                    "planet" to md.planet.name,
                    "startDate" to md.startDate.toString(),
                    "endDate" to md.endDate.toString(),
                    "duration" to md.duration,
                    "antardashas" to md.antardashas?.take(9)?.map { ad ->
                        mapOf(
                            "planet" to ad.planet.name,
                            "startDate" to ad.startDate.toString(),
                            "endDate" to ad.endDate.toString(),
                            "duration" to ad.duration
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
                )
            }
            mapOf(
                "ok" to true,
                "profileId" to chart.id,
                "system" to "vimshottari",
                "mahadashas" to mahadashas
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Dasha calculation failed: ${e.message}")
        }
    }

    private suspend fun getYogaSummary(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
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

    private suspend fun getShadbalaSummary(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        return try {
            val shadbala = ShadbalaCalculator.calculateShadbala(appContext, chart)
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

    private suspend fun getHouseAnalysis(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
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

    private suspend fun getTransitSnapshot(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        return try {
            val transitBirthData = chart.birthData.copy(
                dateTime = java.time.LocalDateTime.now()
            )
            val transitChart = ephemerisEngine.calculateVedicChart(transitBirthData)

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
                "date" to transitBirthData.dateTime.toString(),
                "summary" to mapOf(
                    "ayanamsaName" to chart.ayanamsaName,
                    "transitPlanets" to positions
                )
            )
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Transit calculation failed: ${e.message}")
        }
    }

    private suspend fun getFullProfileAnalysis(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        val chartSnapshot = getChartSnapshot(args)
        val yogaSummary = getYogaSummary(args)
        val dashaTimeline = getDashaTimeline(args)

        return mapOf(
            "ok" to true,
            "profileId" to chart.id,
            "chart" to chartSnapshot,
            "yogas" to yogaSummary,
            "dashas" to dashaTimeline
        )
    }

    private suspend fun getPredictiveInsights(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

        val transitSnapshot = getTransitSnapshot(args)
        val dashaTimeline = getDashaTimeline(args)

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

    private suspend fun getAvasthaSummary(args: Map<String, Any?>): Map<String, Any?> {
        val chart = getChart(args)
            ?: return mapOf("ok" to false, "error" to "No profile selected.")

return try {
            val avasthas = AvasthaCalculator.analyzeAvasthas(chart, com.astro.vajra.core.common.Language.ENGLISH)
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
    }
}