package com.jyotish.sakha.data.ai.agent

import com.jyotish.sakha.data.ai.provider.ToolDefinition
import com.jyotish.sakha.data.ai.provider.ToolDefinition.ToolParameter

object AstroToolDefinitions {

    val TOOLS: List<ToolDefinition> = listOf(
        ToolDefinition(
            name = "list_capabilities",
            description = "List all available AI astrologer tools and their descriptions. Use this when unsure which tool to use.",
            parameters = emptyMap()
        ),
        ToolDefinition(
            name = "list_profiles",
            description = "List all saved birth chart profiles with their IDs, names, and birth details. Use this to find available profiles.",
            parameters = emptyMap()
        ),
        ToolDefinition(
            name = "get_current_profile",
            description = "Get the currently selected birth chart profile with full details including name, birth date/time, location, and coordinates.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Optional profile ID. If not provided, returns the currently selected profile.", required = false)
            )
        ),
        ToolDefinition(
            name = "set_current_profile",
            description = "Set a specific profile as the currently active profile by its ID.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "The profile ID to set as current.", required = true)
            )
        ),
        ToolDefinition(
            name = "get_chart_snapshot",
            description = "Get a complete birth chart snapshot including all planetary positions, houses, signs, nakshatras, and dignity. This is the primary tool for chart analysis.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID to analyze. Uses current profile if not provided.", required = false),
                "includeRaw" to ToolParameter("boolean", "Whether to include raw numerical data alongside human-readable text.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_panchang",
            description = "Calculate Panchang (five limbs of time) for a given date and location: Tithi, Nakshatra, Yoga, Karana, and weekday.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID for location reference. Uses current profile if not provided.", required = false),
                "dateIso" to ToolParameter("string", "ISO date string (YYYY-MM-DD) for the Panchang calculation. Defaults to today.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_planet_positions",
            description = "Get detailed position data for specific planets including sign, degree, nakshatra, pada, dignity, retrograde status, and house placement.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false),
                "dateIso" to ToolParameter("string", "ISO date string for transit positions. Uses birth date if not provided.", required = false),
                "planets" to ToolParameter("array", "List of planet names to query: Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn, Rahu, Ketu.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_divisional_chart",
            description = "Calculate a specific divisional (Varga) chart from D2 (Hora) through D60 (Shashtyamsha). Each provides insight into specific life domains.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false),
                "divisional" to ToolParameter("string", "Divisional chart to calculate (e.g., D2, D3, D9, D10, D12, D16, D20, D24, D27, D30, D40, D45, D60).", required = true),
                "includeRaw" to ToolParameter("boolean", "Whether to include raw numerical data.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_dasha_timeline",
            description = "Get multi-system Dasha timelines (Vimshottari, Yogini, Ashtottari, Chara, Drig, Kalachakra, Shoola, or Sudarshana Chakra) showing major periods (Mahadasha), optional sub-periods (Antardasha), and active period details for a birth chart.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false),
                "system" to ToolParameter("string", "Dasha system: vimshottari, yogini, ashtottari, chara, drig, kalachakra, shoola, sudarshana.", required = false),
                "windowYears" to ToolParameter("number", "How many years of dasha to show (default 120).", required = false),
                "includeAntardashas" to ToolParameter("boolean", "Whether to include sub-periods (Antardasha). Default true.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_yoga_summary",
            description = "Get a summary of detected yogas (special planetary combinations) in the birth chart including Panch Mahapurusha, Kemadruma, Vipareeta Raja Yoga, and others.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false),
                "limit" to ToolParameter("number", "Maximum number of yogas to return (default 20, max 80).", required = false),
                "includeTransit" to ToolParameter("boolean", "Whether to include transit-based yoga detection.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_shadbala_summary",
            description = "Get Shadbala (six-fold strength) breakdown for each planet showing positional, temporal, directional, motional, and natural strength.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false),
                "planets" to ToolParameter("array", "Specific planets to query. All planets if not provided.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_house_analysis",
            description = "Get detailed analysis of specific houses including sign on cusp, planets occupying, aspects received, and house lord placement.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false),
                "houses" to ToolParameter("array", "House numbers (1-12) to analyze. All houses if not provided.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_transit_snapshot",
            description = "Get current planetary transit positions relative to the birth chart. Essential for answering questions about current or upcoming influences.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID for birth chart reference. Uses current profile if not provided.", required = false),
                "dateIso" to ToolParameter("string", "ISO date for transit calculation. Defaults to now.", required = false),
                "includeRaw" to ToolParameter("boolean", "Whether to include raw numerical data.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_full_profile_analysis",
            description = "Get comprehensive multi-section analysis of a birth chart including personality, career, relationships, health, and spirituality based on classical Jyotish principles.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_vedic_factors",
            description = "Get the factor sheet for a chart: every house with its sign, lord, where the lord sits and its dignity, occupants and aspects received; planet dignity, navamsa sign and vargottama; combustion; Jaimini karakas; upapada lagna; manglik, kalasarpa and gandanta checks; and the marriage block (7th house, 7th lord, Venus, Jupiter, darakaraka, navamsa 7th). Use it for love, marriage, career, wealth and any house question.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_predictive_insights",
            description = "Get predictive insights based on current dasha periods, transits, and planetary combinations covering career, health, relationships, and general life trends.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false),
                "eventTypes" to ToolParameter("array", "Types of events to predict: career, health, relationship, finance, spiritual.", required = false),
                "maxEvents" to ToolParameter("number", "Maximum number of predictive events to return (default 10).", required = false)
            )
        ),
        ToolDefinition(
            name = "run_matchmaking",
            description = "Run compatibility analysis (Koota Milan/Guna Milan) between two birth charts with detailed scoring across 8 categories and overall compatibility assessment.",
            parameters = mapOf(
                "profileId1" to ToolParameter("number", "First profile ID (typically the person).", required = true),
                "profileId2" to ToolParameter("number", "Second profile ID (typically the partner).", required = true),
                "precisionMode" to ToolParameter("string", "Calculation precision: practical or strict. Default practical.", required = false)
            )
        ),
        ToolDefinition(
            name = "get_avastha_summary",
            description = "Get planetary Avastha (state/condition) analysis showing each planet's dignity, age state, and activity state for deeper psychological insight.",
            parameters = mapOf(
                "profileId" to ToolParameter("number", "Profile ID. Uses current profile if not provided.", required = false)
            )
        ),
        ToolDefinition(
            name = "search_location",
            description = "Search for a geographic location by name to get latitude, longitude, and timezone for birth chart creation.",
            parameters = mapOf(
                "query" to ToolParameter("string", "Location search query (city name, country, etc.).", required = true)
            )
        )
    )

    fun getToolDescriptions(): String {
        return TOOLS.joinToString("\n") { tool ->
            val params = if (tool.parameters.isEmpty()) {
                ""
            } else {
                " Parameters: " + tool.parameters.entries.joinToString("; ") { (name, param) ->
                    "$name (${param.type}, ${if (param.required) "required" else "optional"}) \u2014 ${param.description}"
                }
            }
            "- ${tool.name}: ${tool.description}$params"
        }
    }
}