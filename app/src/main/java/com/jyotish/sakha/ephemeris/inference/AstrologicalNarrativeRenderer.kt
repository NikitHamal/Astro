package com.jyotish.sakha.ephemeris.inference

import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import kotlin.math.abs

internal object AstrologicalNarrativeRenderer {

    fun buildOverviewNarrative(
        context: AnalysisContext,
        overview: OverviewJudgment,
        karmicPatterns: List<KarmicPatternJudgment>
    ): OverviewNarrative {
        val ascendant = ZodiacSign.fromLongitude(context.chart.ascendant)
        val moon = context.positionsByPlanet[Planet.MOON]
        val lagnaLord = VedicAstrologyUtils.getHouseLord(context.chart, 1)
        val lagnaLordPos = context.positionsByPlanet[lagnaLord]

        val lagnaHouse = lagnaLordPos?.house ?: 1

        // One fact per sentence, each fact said once. The first two sentences
        // used to name the lagna lord's mode and its house meaning and then
        // repeat both — the same nine-word house gloss twice in a row — and a
        // fourth sentence restated the first karmic pattern, which the Karmic
        // Patterns card immediately below prints in full. The ascendant
        // sentence moved here from the card's headline, which is a title now.
        val overallPath = buildString {
            append("${lagnaLord.getLocalizedName(context.language)} as lagna lord sits in ${lagnaLordPos?.sign?.getLocalizedName(context.language) ?: ascendant.getLocalizedName(context.language)} house $lagnaHouse, so the chart's direction is ${planetModeShort(lagnaLord)} worked out through ${houseMeaningShort(lagnaHouse)}. ")
            append("${ascendant.getLocalizedName(context.language)} rising channels that through ${signStyleShort(ascendant)}. ")
            moon?.let {
                append("The Moon in ${it.sign.getLocalizedName(context.language)} adds ${signStyleShort(it.sign)} to how decisions are reached. ")
            }
        }.trim()

        val keyStrengths = overview.dominantPlanets.map { planet ->
            "${planet.getLocalizedName(context.language)} contributes ${planetModeShort(planet)} when consciously aligned."
        }.distinct()

        val spiritualPath = buildString {
            val ninthLord = VedicAstrologyUtils.getHouseLord(context.chart, 9)
            val ninthPos = context.positionsByPlanet[ninthLord]
            append("Spiritual growth matures through ${planetModeShort(ninthLord)} and the lessons of ${houseMeaningShort(ninthPos?.house ?: 9)}. ")
            context.vargas[DivisionalChartType.D20_VIMSAMSA]?.let { d20 ->
                val d20NinthLord = divisionalHouseLord(d20.ascendantSign, 9)
                val d20Pos = d20.planetPositions.find { it.planet == d20NinthLord }
                if (d20Pos != null) {
                    append("D20 reinforces this through ${d20NinthLord.getLocalizedName(context.language)} in house ${d20Pos.house}, showing practice deepens through ${houseMeaningShort(d20Pos.house)}.")
                }
            }
        }

        return OverviewNarrative(
            overallPath = overallPath,
            keyStrengths = keyStrengths.take(5),
            lifeTheme = overview.lifeTheme,
            spiritualPath = spiritualPath
        )
    }

    fun buildCurrentPeriodNarrative(
        context: AnalysisContext,
        judgment: CurrentPeriodJudgment
    ): CurrentPeriodNarrative {
        val currentMahadasha = context.dashaTimeline.currentMahadasha
        val currentAntardasha = context.dashaTimeline.currentAntardasha
        val dashaInfo = buildString {
            if (currentMahadasha != null) {
                append("${currentMahadasha.planet.getLocalizedName(context.language)} Mahadasha")
                if (currentAntardasha != null) append(" / ${currentAntardasha.planet.getLocalizedName(context.language)} Antardasha")
            } else {
                append("Timing unavailable")
            }
        }
        val dashaEffect = buildString {
            if (judgment.activeLords.isNotEmpty()) {
                val strongest = judgment.activeLords.first()
                val position = context.positionsByPlanet[strongest]
                append("${strongest.getLocalizedName(context.language)} is currently carrying the period from ${position?.sign?.getLocalizedName(context.language) ?: "its natal sign"} in house ${position?.house ?: "?"}. ")
                append("This activates ${houseMeaning(position?.house ?: 1).lowercase()} and makes the period feel ${signalPhrase(judgment.overallEnergy - 5.5)} rather than dormant. ")
            }
            if (judgment.transitActivations.isNotEmpty()) {
                append(judgment.transitActivations.take(2).joinToString(" ") { it.summary })
            }
        }.trim()
        val periodLabel = currentMahadasha?.let { md ->
            "${md.getRemainingYears(context.dashaTimeline.nowInTimelineZone())} years remaining in the main period"
        } ?: ""

        return CurrentPeriodNarrative(
            dashaInfo = dashaInfo,
            dashaEffect = dashaEffect,
            periodLabel = periodLabel
        )
    }

    fun buildAreaNarrative(judgment: AreaJudgment, context: AnalysisContext): AreaNarrative {
        val strongestAgenda = judgment.houseLordAgendas.maxByOrNull { it.supportScore - it.resistanceScore }
        val hardestAgenda = judgment.houseLordAgendas.maxByOrNull { it.resistanceScore }
        val activeLord = context.dashaTimeline.getActiveDashaLords(context.dashaTimeline.nowInTimelineZone())
            .map { it.second }
            .firstOrNull { planet -> judgment.houseLordAgendas.any { it.lord == planet } }
        val bestVarga = judgment.vargaAssessments.maxByOrNull { abs(it.score) }
        val headline = buildString {
            strongestAgenda?.let { agenda ->
                append("${judgment.area.getLocalizedName(context.language)} is being shaped by ${agenda.lord.getLocalizedName(context.language)} carrying house ${agenda.house} into house ${agenda.occupiedHouse}. ")
            }
            bestVarga?.let {
                append("${it.chartType.shortName} ${if (it.corroborates) "confirms" else "complicates"} the natal promise.")
            }
        }.trim()

        val shortTerm = buildString {
            if (activeLord != null) {
                val pos = context.positionsByPlanet[activeLord]
                append("Short term, ${activeLord.getLocalizedName(context.language)} is active, so ${judgment.area.getLocalizedName(context.language).lowercase()} moves through ${houseMeaning(pos?.house ?: 1).lowercase()}. ")
            }
            val transit = context.transitPositions.entries
                .filter { (planet, _) -> planet in areaNarrativeDrivers(judgment) || planet in listOf(Planet.JUPITER, Planet.SATURN, Planet.RAHU, Planet.KETU) }
                .maxByOrNull { (_, pos) -> abs(transitHouseWeight(pos.planet, relativeHouse(ZodiacSign.fromLongitude(context.chart.ascendant), pos.sign))) }
            if (transit != null) {
                val houseFromAsc = relativeHouse(ZodiacSign.fromLongitude(context.chart.ascendant), transit.value.sign)
                append("Live transit pressure is coming from ${transit.key.getLocalizedName(context.language)} through house $houseFromAsc, making current results ${if (transitHouseWeight(transit.key, houseFromAsc) >= 0) "more visible and actionable" else "more demanding and corrective"}. ")
            }
            append(shortTermTone(judgment))
        }.trim()

        val mediumTerm = buildString {
            strongestAgenda?.let { agenda ->
                append("Medium term, the main agenda is ${agenda.lord.getLocalizedName(context.language)} delivering ${houseMeaning(agenda.house).lowercase()} through ${houseMeaning(agenda.occupiedHouse).lowercase()}. ")
            }
            bestVarga?.let {
                append("${it.chartType.shortName} ${if (it.corroborates) "supports" else "qualifies"} this with ${it.keyPlanetFindings.firstOrNull()?.lowercase() ?: "additional context"}. ")
            }
            hardestAgenda?.takeIf { it.resistanceScore > 0.75 }?.let {
                append("The main drag is ${it.lord.getLocalizedName(context.language)} carrying friction from house ${it.occupiedHouse}, so progress improves when pacing and structure catch up with desire.")
            }
        }.trim()

        val longTerm = buildString {
            append("Long term, ${judgment.area.getLocalizedName(context.language).lowercase()} is a ${levelNarrative(judgment.promiseLevel)} promise with ${levelNarrative(judgment.resistanceLevel).lowercase()} resistance. ")
            val corroborating = judgment.vargaAssessments.count { it.corroborates }
            if (corroborating >= 2) {
                append("Because the signal repeats across ${corroborating} supporting vargas, this area should become more coherent with maturity rather than less. ")
            } else {
                append("Because corroboration is partial, outcomes depend more heavily on timing, choices, and how consciously the chart is lived. ")
            }
            append("The net pattern is ${netOutcomeNarrative(judgment.netScore)}.")
        }.trim()

        val advice = buildString {
            strongestAgenda?.let {
                append("Lean into ${planetModePhrase(it.lord).lowercase()} and the disciplined expression of ${houseMeaning(it.occupiedHouse).lowercase()}. ")
            }
            hardestAgenda?.takeIf { it.resistanceScore > 0.75 }?.let {
                append("Do not let ${planetShadowPhrase(it.lord).lowercase()} distort ${judgment.area.getLocalizedName(context.language).lowercase()}; reduce haste, confusion, or avoidance where that planet is vulnerable. ")
            }
            if (judgment.area == LifeArea.SPIRITUAL && context.remedies.generalRecommendations.isNotEmpty()) {
                append("Consistency matters more than intensity.")
            }
        }.trim()

        // Six bullets, of which four restated the paragraphs directly above
        // them: the strongest and hardest lord agendas are what short-term and
        // medium-term narrate, and the remaining agendas are the same sentence
        // pattern again. The divisional-chart readings are the one piece of
        // evidence the prose does not carry, so they are what stays.
        val keyFactors = judgment.vargaAssessments
            .sortedByDescending { abs(it.score) }
            .take(3)
            .map { it.summary }
            .distinct()

        return AreaNarrative(
            area = judgment.area,
            headline = headline,
            shortTerm = shortTerm,
            mediumTerm = mediumTerm,
            longTerm = longTerm,
            advice = advice,
            keyFactors = keyFactors
        )
    }

    private fun divisionalHouseLord(ascendantSign: ZodiacSign, house: Int): Planet {
        val signNumber = ((ascendantSign.number + house - 2) % 12) + 1
        return ZodiacSign.entries.first { it.number == signNumber }.ruler
    }

    private fun signalPhrase(score: Double): String = when {
        score >= 2.5 -> "strongly supportive"
        score >= 1.0 -> "supportive"
        score > -0.75 -> "mixed"
        score > -2.0 -> "strained"
        else -> "heavily obstructed"
    }

    private fun shortTermTone(judgment: AreaJudgment): String = when {
        judgment.activationScore >= 1.4 && judgment.resistanceScore < 1.2 -> "This is a period to move decisively, because the chart is not only promising the area but actively releasing it."
        judgment.activationScore >= 0.4 -> "Movement is available, but it works best through pacing, sequencing, and intelligent follow-through."
        judgment.resistanceScore >= 2.0 -> "Results come slowly right now; the period is asking for repair, discipline, and correction before expansion."
        else -> "The period is transitional rather than dramatic, so consistent choices matter more than dramatic pushes."
    }

    private fun levelNarrative(level: JudgmentLevel): String = when (level) {
        JudgmentLevel.VERY_STRONG -> "high-conviction"
        JudgmentLevel.STRONG -> "strong"
        JudgmentLevel.MODERATE -> "real but not effortless"
        JudgmentLevel.MIXED -> "mixed"
        JudgmentLevel.STRAINED -> "strained"
        JudgmentLevel.OBSTRUCTED -> "obstructed"
    }

    private fun netOutcomeNarrative(score: Double): String = when {
        score >= 3.0 -> "one of the chart's more reliable channels of manifestation"
        score >= 1.25 -> "likely to reward sustained effort with visible results"
        score > -0.8 -> "inherently mixed and timing-sensitive"
        score > -2.5 -> "a growth area that matures through friction and correction"
        else -> "a karmic pressure point that needs conscious restructuring"
    }

    private fun houseMeaning(house: Int): String = when (house) {
        1 -> "identity, vitality, and self-direction"
        2 -> "resources, speech, family continuity, and stored value"
        3 -> "effort, courage, skill repetition, and initiative"
        4 -> "home, foundations, emotional security, and inner settlement"
        5 -> "intelligence, creativity, authorship, and children"
        6 -> "service, competition, repair work, health burdens, and conflict handling"
        7 -> "partnership, contracts, visibility through others, and exchange"
        8 -> "vulnerability, hidden processes, rupture, inheritance, and transformation"
        9 -> "dharma, wisdom, mentors, grace, and long-range meaning"
        10 -> "action in the world, profession, status, duty, and public karma"
        11 -> "gains, networks, fulfilment of aims, and ecosystem support"
        12 -> "loss, release, retreat, foreignness, and transcendence"
        else -> "life themes"
    }

    private fun planetModePhrase(planet: Planet): String = when (planet) {
        Planet.SUN -> "authority, visibility, and coherent purpose"
        Planet.MOON -> "responsiveness, care, and pattern sensitivity"
        Planet.MARS -> "decisive action, technical execution, and force"
        Planet.MERCURY -> "analysis, communication, and adaptive intelligence"
        Planet.JUPITER -> "meaning, guidance, trust, and expansion"
        Planet.VENUS -> "harmony, attraction, design, and value cultivation"
        Planet.SATURN -> "discipline, structure, endurance, and institution-building"
        Planet.RAHU -> "amplification, foreignness, innovation, and appetite"
        Planet.KETU -> "detachment, compression, interiorization, and severance"
        else -> planet.name.lowercase()
    }

    /**
     * Two or three words where [planetModePhrase] gives four nouns. A sentence
     * that already names the planet, its sign and its house cannot also carry
     * a glossary entry without turning into a list.
     */
    private fun planetModeShort(planet: Planet): String = when (planet) {
        Planet.SUN -> "authority and purpose"
        Planet.MOON -> "care and responsiveness"
        Planet.MARS -> "decisive action"
        Planet.MERCURY -> "analysis and communication"
        Planet.JUPITER -> "meaning and guidance"
        Planet.VENUS -> "harmony and value"
        Planet.SATURN -> "discipline and structure"
        Planet.RAHU -> "amplification and appetite"
        Planet.KETU -> "detachment and release"
        else -> planet.name.lowercase()
    }

    /** The in-sentence form of [houseMeaning]: the two significations that matter. */
    private fun houseMeaningShort(house: Int): String = when (house) {
        1 -> "identity and self-direction"
        2 -> "resources and family continuity"
        3 -> "effort and repeated skill"
        4 -> "home and inner settlement"
        5 -> "intelligence and creativity"
        6 -> "service and repair work"
        7 -> "partnership and exchange"
        8 -> "hidden process and transformation"
        9 -> "dharma, mentors, and long-range meaning"
        10 -> "profession and public karma"
        11 -> "gains and networks"
        12 -> "release and retreat"
        else -> "life themes"
    }

    /** The in-sentence form of [signStylePhrase]. */
    private fun signStyleShort(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "initiative and directness"
        ZodiacSign.TAURUS -> "stability and consolidation"
        ZodiacSign.GEMINI -> "curiosity and agile pattern linking"
        ZodiacSign.CANCER -> "protection and memory"
        ZodiacSign.LEO -> "self-expression and dignity"
        ZodiacSign.VIRGO -> "refinement and discernment"
        ZodiacSign.LIBRA -> "negotiation and calibration"
        ZodiacSign.SCORPIO -> "depth and endurance"
        ZodiacSign.SAGITTARIUS -> "meaning-seeking and movement"
        ZodiacSign.CAPRICORN -> "strategy and long-range construction"
        ZodiacSign.AQUARIUS -> "systems-thinking and collectives"
        ZodiacSign.PISCES -> "sensitivity and surrender"
    }

    private fun planetShadowPhrase(planet: Planet): String = when (planet) {
        Planet.SUN -> "ego rigidity or pride"
        Planet.MOON -> "emotional reactivity"
        Planet.MARS -> "haste and conflict"
        Planet.MERCURY -> "overthinking or scattered judgment"
        Planet.JUPITER -> "overextension or misplaced certainty"
        Planet.VENUS -> "indulgence or relational compromise"
        Planet.SATURN -> "fear, delay, or hardening"
        Planet.RAHU -> "obsession and overreach"
        Planet.KETU -> "withdrawal and disconnection"
        else -> planet.name.lowercase()
    }

    private fun signStylePhrase(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "initiative, directness, and a need to move before certainty arrives"
        ZodiacSign.TAURUS -> "stability, accumulation, and slow dependable consolidation"
        ZodiacSign.GEMINI -> "curiosity, multiplicity, and agile pattern linking"
        ZodiacSign.CANCER -> "protection, memory, and emotional anchoring"
        ZodiacSign.LEO -> "self-expression, dignity, and the need to radiate from a centered core"
        ZodiacSign.VIRGO -> "refinement, discernment, and problem-solving through detail"
        ZodiacSign.LIBRA -> "negotiation, aesthetic intelligence, and relational calibration"
        ZodiacSign.SCORPIO -> "depth, secrecy, endurance, and transformative intensity"
        ZodiacSign.SAGITTARIUS -> "meaning-seeking, movement, and directional faith"
        ZodiacSign.CAPRICORN -> "strategy, burden-bearing, and concrete long-range construction"
        ZodiacSign.AQUARIUS -> "systems-thinking, collectives, and unconventional structural intelligence"
        ZodiacSign.PISCES -> "sensitivity, surrender, and pattern perception beyond the obvious"
    }

    private fun areaNarrativeDrivers(judgment: AreaJudgment): List<Planet> {
        return judgment.houseLordAgendas.map { it.lord }.distinct()
    }

    private fun transitHouseWeight(planet: Planet, houseFromAsc: Int): Double = when (houseFromAsc) {
        1, 2, 3, 5, 9, 10, 11 -> if (planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)) 0.8 else 0.35
        4, 7 -> if (planet in listOf(Planet.SATURN, Planet.RAHU, Planet.KETU, Planet.MARS)) -0.45 else 0.2
        6 -> if (planet in listOf(Planet.MARS, Planet.SATURN)) -0.3 else 0.05
        8, 12 -> -0.8
        else -> -0.15
    }

    private fun relativeHouse(fromSign: ZodiacSign, toSign: ZodiacSign): Int {
        return ((toSign.number - fromSign.number + 12) % 12) + 1
    }
}
