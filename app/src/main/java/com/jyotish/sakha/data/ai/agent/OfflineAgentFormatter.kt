package com.jyotish.sakha.data.ai.agent

import com.jyotish.sakha.core.common.neural.NeuralIntentRouter
import com.jyotish.sakha.core.common.neural.NeuralIntentRouter.IntentBundle
import com.jyotish.sakha.core.common.neural.NeuralIntentRouter.RouterPrediction

/**
 * Maps neural intent router predictions to deterministic AstroToolDefinitions tool specs
 * for both offline execution and online router-guided dossier pruning, and renders
 * structured deterministic Markdown summaries for offline chat responses.
 */
object OfflineAgentFormatter {

    val COMPACT_CORE_SPECS: List<Pair<String, String>> = listOf(
        "get_chart_snapshot" to "{\"includeRaw\":false}",
        "get_vedic_factors" to "{}",
        "get_dasha_timeline" to "{\"system\":\"vimshottari\",\"includeAntardashas\":true}",
        "get_transit_snapshot" to "{}"
    )

    /**
     * Selects 2 to 4 focused deterministic tool specs for online dossier pruning or offline execution.
     * Falls back to [COMPACT_CORE_SPECS] when intent confidence is below threshold or model is unavailable.
     */
    fun selectToolSpecs(
        prediction: RouterPrediction,
        maxTools: Int = 4,
        confidenceThreshold: Float = NeuralIntentRouter.DEFAULT_CONFIDENCE_THRESHOLD
    ): List<Pair<String, String>> {
        if (!prediction.available || prediction.confidence < confidenceThreshold || prediction.topBundles.isEmpty()) {
            return COMPACT_CORE_SPECS.take(maxTools)
        }

        val specs = LinkedHashMap<String, Pair<String, String>>()
        fun add(name: String, args: String = "{}") {
            val key = "$name|$args"
            if (specs.size < maxTools && !specs.containsKey(key)) {
                specs[key] = name to args
            }
        }

        for (bundle in prediction.topBundles) {
            when (bundle) {
                IntentBundle.CHART_CORE -> {
                    add("get_chart_snapshot", "{\"includeRaw\":false}")
                    add("get_vedic_factors", "{}")
                }
                IntentBundle.DASHA_TIMING -> {
                    add("get_dasha_timeline", "{\"system\":\"vimshottari\",\"includeAntardashas\":true}")
                    add("get_predictive_insights", "{\"maxEvents\":10}")
                }
                IntentBundle.TRANSIT_GOCHAR -> {
                    add("get_transit_snapshot", "{}")
                    add("get_planet_positions", "{}")
                }
                IntentBundle.YOGAS_STRENGTH -> {
                    add("get_yoga_summary", "{\"limit\":20}")
                    add("get_shadbala_summary", "{}")
                    add("get_avastha_summary", "{}")
                }
                IntentBundle.CAREER_FINANCE -> {
                    add("get_vedic_factors", "{}")
                    add("get_divisional_chart", "{\"divisional\":\"D10\"}")
                    add("get_dasha_timeline", "{\"system\":\"vimshottari\",\"includeAntardashas\":true}")
                }
                IntentBundle.MARRIAGE_LOVE -> {
                    add("get_vedic_factors", "{}")
                    add("get_divisional_chart", "{\"divisional\":\"D9\"}")
                    add("get_dasha_timeline", "{\"system\":\"vimshottari\",\"includeAntardashas\":true}")
                }
                IntentBundle.HEALTH_MEDICAL -> {
                    add("get_house_analysis", "{\"houses\":[1,6,8,12]}")
                    add("get_vedic_factors", "{}")
                    add("get_dasha_timeline", "{\"system\":\"vimshottari\",\"includeAntardashas\":true}")
                }
                IntentBundle.REMEDIES_GUIDANCE -> {
                    add("get_shadbala_summary", "{}")
                    add("get_vedic_factors", "{}")
                    add("get_dasha_timeline", "{\"system\":\"vimshottari\",\"includeAntardashas\":true}")
                }
                IntentBundle.PANCHANG_MUHURTA -> {
                    add("get_panchang", "{}")
                    add("get_transit_snapshot", "{}")
                }
                IntentBundle.MATCHMAKING_COMPAT -> {
                    add("list_profiles", "{}")
                    add("get_vedic_factors", "{}")
                }
                IntentBundle.YEARLY_FORECAST -> {
                    add("get_predictive_insights", "{\"maxEvents\":12}")
                    add("get_dasha_timeline", "{\"system\":\"vimshottari\",\"includeAntardashas\":true}")
                    add("get_transit_snapshot", "{}")
                }
                IntentBundle.CHILDREN_EDUCATION_FAMILY -> {
                    add("get_vedic_factors", "{}")
                    add("get_divisional_chart", "{\"divisional\":\"D7\"}")
                    add("get_divisional_chart", "{\"divisional\":\"D24\"}")
                }
            }
        }

        // Add any high-confidence divisional chart hints not yet included
        for (varga in prediction.divisionalHints) {
            if (specs.size >= maxTools) break
            add("get_divisional_chart", "{\"divisional\":\"$varga\"}")
        }

        // Ensure transit snapshot is included if transit sensitivity head fired
        if (prediction.isTransitSensitive && specs.values.none { it.first == "get_transit_snapshot" }) {
            add("get_transit_snapshot", "{}")
        }

        return specs.values.toList().ifEmpty { COMPACT_CORE_SPECS.take(maxTools) }
    }

    /**
     * Renders deterministic structured Markdown summary from locally executed tool outputs.
     * Does not generate free-form conversational prose.
     */
    fun formatOfflineResponse(
        query: String,
        prediction: RouterPrediction,
        toolOutputs: List<Pair<String, Map<String, Any?>>>
    ): String = buildString {
        val isDevanagari = query.any { it in '\u0900'..'\u097F' }
        val header = if (isDevanagari) {
            "### अफलाइन ज्योतिष सारांश (स्थानीय गणना)"
        } else {
            "### Offline Deterministic Chart Summary"
        }
        appendLine(header)

        if (prediction.topBundles.isNotEmpty()) {
            val intentLabels = prediction.topBundles.joinToString(", ") { it.id.replace('_', ' ') }
            val confPct = (prediction.confidence * 100f).toInt()
            appendLine("**Routed Focus:** $intentLabels ($confPct% confidence)")
        }
        if (prediction.divisionalHints.isNotEmpty()) {
            appendLine("**Divisional Charts:** ${prediction.divisionalHints.joinToString(", ")}")
        }
        appendLine()

        if (toolOutputs.isEmpty()) {
            appendLine("No active birth chart profile was found. Select or create a profile to run local deterministic calculations.")
            return@buildString
        }

        for ((toolName, result) in toolOutputs) {
            appendLine("#### ${formatToolTitle(toolName)}")
            val ok = result["ok"] as? Boolean ?: true
            if (!ok) {
                appendLine("- ${result["error"] ?: "Tool unavailable for current profile."}")
                appendLine()
                continue
            }
            val lines = summarizeMap(result, maxLines = 12)
            if (lines.isEmpty()) {
                appendLine("- Calculated successfully.")
            } else {
                for (line in lines) appendLine("- $line")
            }
            appendLine()
        }
    }.trim()

    private fun formatToolTitle(name: String): String =
        name.removePrefix("get_").split('_').joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }

    private fun summarizeMap(map: Map<String, Any?>, maxLines: Int): List<String> {
        val out = mutableListOf<String>()
        for ((k, v) in map) {
            if (out.size >= maxLines) break
            if (k == "ok" || k == "raw" || v == null) continue
            when (v) {
                is String -> if (v.isNotBlank()) out.add("**$k**: ${v.take(240)}")
                is Number, is Boolean -> out.add("**$k**: $v")
                is List<*> -> {
                    if (v.isNotEmpty()) {
                        val preview = v.take(5).joinToString("; ") { compactValue(it) }
                        val suffix = if (v.size > 5) " (+${v.size - 5} more)" else ""
                        out.add("**$k**: $preview$suffix")
                    }
                }
                is Map<*, *> -> {
                    if (v.isNotEmpty()) {
                        val preview = v.entries.take(5).joinToString(", ") { (ek, ev) ->
                            "$ek=${compactValue(ev)}"
                        }
                        out.add("**$k**: $preview")
                    }
                }
            }
        }
        return out
    }

    private fun compactValue(value: Any?): String = when (value) {
        null -> ""
        is String -> value.take(90)
        is Number, is Boolean -> value.toString()
        is Map<*, *> -> {
            val name = value["name"] ?: value["planet"] ?: value["title"] ?: value["sign"]
            val detail = value["sign"] ?: value["house"] ?: value["strength"] ?: value["period"] ?: value["summary"]
            when {
                name != null && detail != null && name != detail -> "$name ($detail)"
                name != null -> name.toString()
                else -> value.entries.take(3).joinToString(", ") { "${it.key}=${it.value}" }
            }
        }
        is List<*> -> value.take(3).joinToString(", ") { compactValue(it) }
        else -> value.toString().take(90)
    }
}
