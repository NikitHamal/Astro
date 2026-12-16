package com.jyotish.sakha.ephemeris.ml

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

/**
 * Canonical 142-feature astrological feature extractor and rule-based fallback,
 * ported identically from AstroWeb's `js/astro/ml/feature_engine.js`.
 */
object RectifierFeatureEngine {

    const val FEATURE_COUNT = 142
    private const val NAVAMSHA_SPAN = 30.0 / 9.0
    private const val SIX_MONTHS_MS = 183L * 24L * 60L * 60L * 1000L

    val PLANETS: List<String> = listOf(
        "Ketu", "Venus", "Sun", "Moon", "Mars", "Rahu", "Jupiter", "Saturn", "Mercury"
    )

    val DIGNITY_STATES: List<String> = listOf(
        "exalted", "moola", "own", "friend", "neutral", "enemy", "debilitated"
    )

    val LIFE_EVENT_TYPES: List<String> = listOf(
        "marriage",
        "career_change",
        "foreign_travel",
        "childbirth",
        "health_crisis",
        "education_success",
        "wealth_gain",
        "spiritual_awakening",
        "parent_death",
        "legal_property",
        "other_significant"
    )

    private val VIMSHOTTARI_YEARS: Map<String, Int> = mapOf(
        "Ketu" to 7,
        "Venus" to 20,
        "Sun" to 6,
        "Moon" to 10,
        "Mars" to 7,
        "Rahu" to 18,
        "Jupiter" to 16,
        "Saturn" to 19,
        "Mercury" to 17
    )

    private val SIGN_LORDS: List<String> = listOf(
        "Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury",
        "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"
    )

    private val EXALTATION_SIGN: Map<String, Int> = mapOf(
        "Sun" to 0, "Moon" to 1, "Mars" to 9, "Mercury" to 5,
        "Jupiter" to 3, "Venus" to 11, "Saturn" to 6, "Rahu" to 1, "Ketu" to 7
    )

    private val DEBILITATION_SIGN: Map<String, Int> = mapOf(
        "Sun" to 6, "Moon" to 7, "Mars" to 3, "Mercury" to 11,
        "Jupiter" to 9, "Venus" to 5, "Saturn" to 0, "Rahu" to 7, "Ketu" to 1
    )

    private val OWN_SIGNS: Map<String, Set<Int>> = mapOf(
        "Sun" to setOf(4),
        "Moon" to setOf(3),
        "Mars" to setOf(0, 7),
        "Mercury" to setOf(2, 5),
        "Jupiter" to setOf(8, 11),
        "Venus" to setOf(1, 6),
        "Saturn" to setOf(9, 10),
        "Rahu" to setOf(10),
        "Ketu" to setOf(7)
    )

    private data class MoolaRange(val sign: Int, val start: Double, val end: Double)

    private val MOOLATRIKONA: Map<String, MoolaRange> = mapOf(
        "Sun" to MoolaRange(4, 0.0, 20.0),
        "Moon" to MoolaRange(1, 3.0, 30.0),
        "Mars" to MoolaRange(0, 0.0, 12.0),
        "Mercury" to MoolaRange(5, 15.0, 20.0),
        "Jupiter" to MoolaRange(8, 0.0, 10.0),
        "Venus" to MoolaRange(6, 0.0, 15.0),
        "Saturn" to MoolaRange(10, 0.0, 20.0)
    )

    private val NATURAL_FRIENDS: Map<String, Set<String>> = mapOf(
        "Sun" to setOf("Moon", "Mars", "Jupiter"),
        "Moon" to setOf("Sun", "Mercury"),
        "Mars" to setOf("Sun", "Moon", "Jupiter"),
        "Mercury" to setOf("Sun", "Venus"),
        "Jupiter" to setOf("Sun", "Moon", "Mars"),
        "Venus" to setOf("Mercury", "Saturn"),
        "Saturn" to setOf("Mercury", "Venus"),
        "Rahu" to setOf("Saturn", "Venus", "Mercury"),
        "Ketu" to setOf("Mars", "Jupiter")
    )

    private val NATURAL_ENEMIES: Map<String, Set<String>> = mapOf(
        "Sun" to setOf("Saturn", "Venus"),
        "Moon" to emptySet(),
        "Mars" to setOf("Mercury"),
        "Mercury" to setOf("Moon"),
        "Jupiter" to setOf("Mercury", "Venus"),
        "Venus" to setOf("Sun", "Moon"),
        "Saturn" to setOf("Sun", "Moon", "Mars"),
        "Rahu" to setOf("Sun", "Moon", "Mars"),
        "Ketu" to setOf("Saturn", "Venus", "Mercury")
    )

    private val PLANETARY_ASPECTS: Map<String, List<Int>> = mapOf(
        "Sun" to listOf(7),
        "Moon" to listOf(7),
        "Mars" to listOf(4, 7, 8),
        "Mercury" to listOf(7),
        "Jupiter" to listOf(5, 7, 9),
        "Venus" to listOf(7),
        "Saturn" to listOf(3, 7, 10),
        "Rahu" to listOf(5, 7, 9),
        "Ketu" to listOf(5, 7, 9)
    )

    private val EVENT_TYPE_ALIASES: Map<String, String> = mapOf(
        "relationship" to "marriage",
        "relationships" to "marriage",
        "partnership" to "marriage",
        "marriage_relationship" to "marriage",
        "career" to "career_change",
        "job" to "career_change",
        "promotion" to "career_change",
        "relocation" to "foreign_travel",
        "migration" to "foreign_travel",
        "foreign" to "foreign_travel",
        "travel" to "foreign_travel",
        "child_birth" to "childbirth",
        "children" to "childbirth",
        "health" to "health_crisis",
        "illness" to "health_crisis",
        "education" to "education_success",
        "financial" to "wealth_gain",
        "finance" to "wealth_gain",
        "wealth" to "wealth_gain",
        "spiritual" to "spiritual_awakening",
        "parent_death" to "parent_death",
        "parents_death" to "parent_death",
        "legal" to "legal_property",
        "property" to "legal_property",
        "legal_property" to "legal_property",
        "other" to "other_significant",
        "significant" to "other_significant"
    )

    data class EventDefinition(
        val label: String,
        val primaryHouses: List<Int>,
        val secondaryHouses: List<Int>,
        val supportingHouses: List<Int>
    ) {
        val allHouses: List<Int>
            get() = (primaryHouses + secondaryHouses + supportingHouses)
                .filter { it in 1..12 }
                .distinct()
    }

    private val EVENT_DEFINITIONS: Map<String, EventDefinition> = mapOf(
        "marriage" to EventDefinition("Marriage / Partnership", listOf(7), listOf(2, 11), listOf(1, 5)),
        "career_change" to EventDefinition("Career Change / Promotion", listOf(10), listOf(6, 2, 11), listOf(9)),
        "childbirth" to EventDefinition("Childbirth / Progeny", listOf(5), listOf(2, 11), listOf(9)),
        "health_crisis" to EventDefinition("Health Crisis / Illness", listOf(6, 8), listOf(12, 1), emptyList()),
        "foreign_travel" to EventDefinition("Foreign Travel / Settlement Abroad", listOf(9, 12), listOf(3, 7), emptyList()),
        "wealth_gain" to EventDefinition("Wealth Gain / Financial Growth", listOf(2, 11), listOf(5, 9), listOf(1)),
        "education_success" to EventDefinition("Education / Academic Achievement", listOf(4, 5), listOf(9, 2), listOf(11)),
        "spiritual_awakening" to EventDefinition("Spiritual Progress / Transformation", listOf(9, 12), listOf(5, 8), emptyList()),
        "parent_death" to EventDefinition("Parent's Death / Loss", listOf(4, 9), listOf(8, 12), listOf(2)),
        "legal_property" to EventDefinition("Legal / Property Matter", listOf(4, 6), listOf(7, 11, 12), listOf(2)),
        "other_significant" to EventDefinition("Other Significant Event", listOf(1, 5, 9, 10), listOf(4, 7, 11), listOf(2, 3, 12))
    )

    data class PlanetPosInput(
        val longitude: Double? = null,
        val signIndex: Int? = null,
        val degreeInSign: Double? = null,
        val house: Int? = null
    )

    data class ChartInput(
        val lagna: PlanetPosInput,
        val planets: Map<String, PlanetPosInput>,
        val d9Planets: Map<String, PlanetPosInput> = emptyMap(),
        val d9Lagna: PlanetPosInput? = null
    )

    data class DashaPeriodInput(
        val planet: String,
        val startEpochMs: Long,
        val endEpochMs: Long,
        val subPeriods: List<DashaPeriodInput> = emptyList()
    )

    data class DashaMatch(
        val mahadasha: DashaPeriodInput? = null,
        val antardasha: DashaPeriodInput? = null,
        val pratyantardasha: DashaPeriodInput? = null
    )

    data class LifeEventInput(
        val type: String,
        val dateIso: String,
        val significance: Double = 3.0,
        val label: String? = null
    )

    data class TransitInput(
        val planets: Map<String, PlanetPosInput>
    )

    data class CuspSensitivity(
        val lagnaCuspDistance: Double,
        val navamshaCuspDistance: Double,
        val nearLagnaCusp: Boolean,
        val nearNavamshaCusp: Boolean
    )

    data class TransitActivation(
        val jupiter: Int,
        val saturn: Int,
        val details: List<String>
    )

    data class AlignmentResult(
        val score: Double,
        val eventType: String,
        val eventLabel: String,
        val eventDate: String?,
        val mahadasha: String?,
        val antardasha: String?,
        val pratyantardasha: String?,
        val mdRelevantHouses: List<Int>,
        val adRelevantHouses: List<Int>,
        val pdRelevantHouses: List<Int>,
        val transitTriggers: TransitActivation,
        val cuspSensitivity: CuspSensitivity,
        val significance: Double,
        val details: List<String>
    )

    fun normalizeLifeEventType(value: String?): String {
        val normalized = (value ?: "")
            .trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        if (normalized in LIFE_EVENT_TYPES) return normalized
        if (EVENT_DEFINITIONS.containsKey(normalized)) return normalized
        return EVENT_TYPE_ALIASES[normalized] ?: "other_significant"
    }

    fun getEventDefinition(type: String?): EventDefinition {
        val key = normalizeLifeEventType(type)
        return EVENT_DEFINITIONS[key] ?: EVENT_DEFINITIONS.getValue("other_significant")
    }

    fun parseDateEpochMs(dateIso: String?): Long? {
        if (dateIso.isNullOrBlank()) return null
        val trimmed = dateIso.trim()
        return try {
            if (trimmed.length == 10 && trimmed[4] == '-' && trimmed[7] == '-') {
                LocalDate.parse(trimmed).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            } else {
                Instant.parse(trimmed).toEpochMilli()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun getDashaAtDate(mahadashas: List<DashaPeriodInput>, eventDateMs: Long?): DashaMatch {
        if (eventDateMs == null) return DashaMatch()
        for (md in mahadashas) {
            if (eventDateMs in md.startEpochMs..md.endEpochMs) {
                val ad = md.subPeriods.firstOrNull { eventDateMs in it.startEpochMs..it.endEpochMs }
                val pd = resolvePratyantardasha(ad, eventDateMs)
                return DashaMatch(mahadasha = md, antardasha = ad, pratyantardasha = pd)
            }
        }
        return DashaMatch()
    }

    private fun resolvePratyantardasha(ad: DashaPeriodInput?, targetMs: Long): DashaPeriodInput? {
        if (ad == null) return null
        if (ad.subPeriods.isNotEmpty()) {
            return ad.subPeriods.firstOrNull { targetMs in it.startEpochMs..it.endEpochMs }
        }
        val startIdx = PLANETS.indexOf(ad.planet)
        if (startIdx < 0 || ad.endEpochMs <= ad.startEpochMs) return null
        if (targetMs < ad.startEpochMs || targetMs > ad.endEpochMs) return null

        val totalMs = (ad.endEpochMs - ad.startEpochMs).toDouble()
        var cursor = ad.startEpochMs.toDouble()
        for (i in PLANETS.indices) {
            val planet = PLANETS[(startIdx + i) % PLANETS.size]
            val years = VIMSHOTTARI_YEARS[planet] ?: 0
            val spanMs = totalMs * (years.toDouble() / 120.0)
            val nextCursor = if (i == PLANETS.lastIndex) ad.endEpochMs.toDouble() else cursor + spanMs
            if (targetMs.toDouble() >= cursor && targetMs.toDouble() <= nextCursor) {
                return DashaPeriodInput(
                    planet = planet,
                    startEpochMs = cursor.toLong(),
                    endEpochMs = nextCursor.toLong()
                )
            }
            cursor = nextCursor
        }
        return null
    }

    fun getCuspDistances(chart: ChartInput): CuspSensitivity {
        val lagnaDeg = getDegreeInSign(chart.lagna)
        val lagnaCuspDistance = if (lagnaDeg != null) {
            (min(lagnaDeg, 30.0 - lagnaDeg) / 15.0).coerceIn(0.0, 1.0)
        } else {
            0.5
        }

        val navamshaCuspDistance = if (lagnaDeg != null) {
            val posInNav = ((lagnaDeg % NAVAMSHA_SPAN) + NAVAMSHA_SPAN) % NAVAMSHA_SPAN
            (min(posInNav, NAVAMSHA_SPAN - posInNav) / (NAVAMSHA_SPAN / 2.0)).coerceIn(0.0, 1.0)
        } else {
            val d9Deg = chart.d9Lagna?.let(::getDegreeInSign)
            if (d9Deg != null) {
                (min(d9Deg, 30.0 - d9Deg) / 15.0).coerceIn(0.0, 1.0)
            } else {
                0.5
            }
        }

        return CuspSensitivity(
            lagnaCuspDistance = lagnaCuspDistance,
            navamshaCuspDistance = navamshaCuspDistance,
            nearLagnaCusp = lagnaCuspDistance < 0.15,
            nearNavamshaCusp = navamshaCuspDistance < 0.15
        )
    }

    fun getDignityState(planet: String?, signIndex: Int?, degree: Double?): String {
        if (planet == null || signIndex == null) return "neutral"
        val mt = MOOLATRIKONA[planet]
        if (mt != null && mt.sign == signIndex && degree != null && degree.isFinite() && degree >= mt.start && degree < mt.end) {
            return "moola"
        }
        if (EXALTATION_SIGN[planet] == signIndex) return "exalted"
        if (DEBILITATION_SIGN[planet] == signIndex) return "debilitated"
        if (OWN_SIGNS[planet]?.contains(signIndex) == true) return "own"
        if (mt != null && mt.sign == signIndex && (degree == null || !degree.isFinite())) return "moola"
        val signLord = SIGN_LORDS.getOrNull(((signIndex % 12) + 12) % 12) ?: return "neutral"
        if (NATURAL_FRIENDS[planet]?.contains(signLord) == true) return "friend"
        if (NATURAL_ENEMIES[planet]?.contains(signLord) == true) return "enemy"
        return "neutral"
    }

    fun extractFeatures(
        chart: ChartInput,
        mahadashas: List<DashaPeriodInput>,
        lifeEvent: LifeEventInput,
        transit: TransitInput? = null
    ): FloatArray {
        val eventType = normalizeLifeEventType(lifeEvent.type)
        val eventDef = getEventDefinition(eventType)
        val eventDateMs = parseDateEpochMs(lifeEvent.dateIso)
        val dasha = getDashaAtDate(mahadashas, eventDateMs)
        val mdLord = dasha.mahadasha?.planet
        val adLord = dasha.antardasha?.planet
        val pdLord = dasha.pratyantardasha?.planet

        val mdRuled = getHousesRuledByPlanet(mdLord, chart)
        val adRuled = getHousesRuledByPlanet(adLord, chart)
        val pdRuled = getHousesRuledByPlanet(pdLord, chart)
        val mdOccupied = getOccupiedHouse(mdLord, chart)
        val adOccupied = getOccupiedHouse(adLord, chart)
        val pdOccupied = getOccupiedHouse(pdLord, chart)
        val transitAct = if (transit != null) getTransitActivation(chart, transit, eventDef) else TransitActivation(0, 0, emptyList())
        val cusps = getCuspDistances(chart)
        val significance = (lifeEvent.significance / 5.0).coerceIn(0.0, 1.0)
        val proximity = proximityScore(eventDateMs, dasha.antardasha ?: dasha.mahadasha)

        val out = FloatArray(FEATURE_COUNT)
        var idx = 0

        fun writeOneHot(value: String?, domain: List<String>) {
            val match = if (value != null) domain.indexOf(value) else -1
            if (match >= 0) out[idx + match] = 1f
            idx += domain.size
        }

        fun writeHouses(houses: List<Int>) {
            for (h in houses) {
                if (h in 1..12) out[idx + (h - 1)] = 1f
            }
            idx += 12
        }

        writeOneHot(eventType, LIFE_EVENT_TYPES)
        writeOneHot(mdLord, PLANETS)
        writeOneHot(adLord, PLANETS)
        writeOneHot(getPlanetDignity(mdLord, chart), DIGNITY_STATES)
        writeOneHot(getPlanetDignity(adLord, chart), DIGNITY_STATES)
        writeHouses(mdRuled)
        writeHouses(adRuled)
        writeHouses(eventDef.allHouses)
        out[idx++] = transitAct.jupiter.toFloat()
        out[idx++] = transitAct.saturn.toFloat()
        out[idx++] = proximity.toFloat()
        out[idx++] = significance.toFloat()
        writeHouses(if (mdOccupied != null) listOf(mdOccupied) else emptyList())
        writeHouses(if (adOccupied != null) listOf(adOccupied) else emptyList())
        writeOneHot(pdLord, PLANETS)
        writeHouses(pdRuled)
        writeHouses(if (pdOccupied != null) listOf(pdOccupied) else emptyList())
        out[idx++] = cusps.lagnaCuspDistance.toFloat()
        out[idx++] = cusps.navamshaCuspDistance.toFloat()

        return out
    }

    fun evaluateRuleBasedAlignment(
        chart: ChartInput,
        mahadashas: List<DashaPeriodInput>,
        lifeEvent: LifeEventInput,
        transit: TransitInput? = null
    ): AlignmentResult {
        val eventType = normalizeLifeEventType(lifeEvent.type)
        val eventDef = getEventDefinition(eventType)
        val eventDateMs = parseDateEpochMs(lifeEvent.dateIso)
        val eventHouses = eventDef.allHouses
        val primaryHouses = eventDef.primaryHouses
        val dasha = getDashaAtDate(mahadashas, eventDateMs)
        val mdLord = dasha.mahadasha?.planet
        val adLord = dasha.antardasha?.planet
        val pdLord = dasha.pratyantardasha?.planet

        val mdRuled = getHousesRuledByPlanet(mdLord, chart)
        val adRuled = getHousesRuledByPlanet(adLord, chart)
        val pdRuled = getHousesRuledByPlanet(pdLord, chart)
        val mdOccupied = getOccupiedHouse(mdLord, chart)
        val adOccupied = getOccupiedHouse(adLord, chart)
        val pdOccupied = getOccupiedHouse(pdLord, chart)

        val mdRelevant = eventHouses.filter { it in mdRuled || mdOccupied == it }
        val adRelevant = eventHouses.filter { it in adRuled || adOccupied == it }
        val pdRelevant = eventHouses.filter { it in pdRuled || pdOccupied == it }
        val mdPrimary = primaryHouses.filter { it in mdRuled || mdOccupied == it }
        val adPrimary = primaryHouses.filter { it in adRuled || adOccupied == it }
        val transitAct = if (transit != null) getTransitActivation(chart, transit, eventDef) else TransitActivation(0, 0, emptyList())
        val cusps = getCuspDistances(chart)
        val significance = (lifeEvent.significance / 5.0).coerceIn(0.2, 1.0)

        var score = 0.0
        score += min(0.28, mdRelevant.size * 0.1 + mdPrimary.size * 0.08)
        score += min(0.28, adRelevant.size * 0.11 + adPrimary.size * 0.09)
        score += min(0.12, pdRelevant.size * 0.06)
        score += (if (transitAct.jupiter != 0) 0.11 else 0.0) + (if (transitAct.saturn != 0) 0.11 else 0.0)
        score += proximityScore(eventDateMs, dasha.antardasha ?: dasha.mahadasha) * 0.1
        score = (score * (0.75 + significance * 0.25)).coerceIn(0.0, 1.0)

        val details = mutableListOf<String>()
        if (mdLord != null) {
            details += "$mdLord Mahadasha${if (mdRelevant.isNotEmpty()) " activates houses ${mdRelevant.joinToString(", ")}" else " has limited house linkage"}"
        }
        if (adLord != null) {
            details += "$adLord Antardasha${if (adRelevant.isNotEmpty()) " activates houses ${adRelevant.joinToString(", ")}" else " has limited house linkage"}"
        }
        if (pdLord != null && pdRelevant.isNotEmpty()) {
            details += "$pdLord Pratyantardasha activates houses ${pdRelevant.joinToString(", ")}"
        }
        details += transitAct.details
        if (cusps.nearLagnaCusp) {
            details += "Near Lagna sign boundary (cusp sensitivity)"
        } else if (cusps.nearNavamshaCusp) {
            details += "Near Navamsha (D9) sign boundary (cusp sensitivity)"
        }

        val normalizedDate = eventDateMs?.let {
            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
        }

        return AlignmentResult(
            score = score,
            eventType = eventType,
            eventLabel = eventDef.label,
            eventDate = normalizedDate,
            mahadasha = mdLord,
            antardasha = adLord,
            pratyantardasha = pdLord,
            mdRelevantHouses = mdRelevant,
            adRelevantHouses = adRelevant,
            pdRelevantHouses = pdRelevant,
            transitTriggers = transitAct,
            cuspSensitivity = cusps,
            significance = significance,
            details = details
        )
    }

    fun fromVedicChart(chart: VedicChart): ChartInput {
        val d9 = DivisionalChartCalculator.calculateNavamsa(chart)
        val planetsMap = chart.planetPositions.associate { pos ->
            canonicalPlanetName(pos.planet) to PlanetPosInput(
                longitude = pos.longitude,
                signIndex = pos.sign.ordinal,
                degreeInSign = ((pos.longitude % 30.0) + 30.0) % 30.0,
                house = pos.house
            )
        }
        val d9Map = d9.planetPositions.associate { pos ->
            canonicalPlanetName(pos.planet) to PlanetPosInput(
                longitude = pos.longitude,
                signIndex = pos.sign.ordinal,
                degreeInSign = ((pos.longitude % 30.0) + 30.0) % 30.0,
                house = pos.house
            )
        }
        val lagnaLon = ((chart.ascendant % 360.0) + 360.0) % 360.0
        val d9LagnaLon = ((d9.ascendantLongitude % 360.0) + 360.0) % 360.0
        return ChartInput(
            lagna = PlanetPosInput(
                longitude = lagnaLon,
                signIndex = floor(lagnaLon / 30.0).toInt().coerceIn(0, 11),
                degreeInSign = lagnaLon % 30.0
            ),
            planets = planetsMap,
            d9Planets = d9Map,
            d9Lagna = PlanetPosInput(
                longitude = d9LagnaLon,
                signIndex = floor(d9LagnaLon / 30.0).toInt().coerceIn(0, 11),
                degreeInSign = d9LagnaLon % 30.0
            )
        )
    }

    fun fromDashaTimeline(timeline: DashaCalculator.DashaTimeline): List<DashaPeriodInput> {
        return timeline.mahadashas.map { md ->
            DashaPeriodInput(
                planet = canonicalPlanetName(md.planet),
                startEpochMs = md.startDate.toInstant(ZoneOffset.UTC).toEpochMilli(),
                endEpochMs = md.endDate.toInstant(ZoneOffset.UTC).toEpochMilli(),
                subPeriods = md.antardashas.map { ad ->
                    DashaPeriodInput(
                        planet = canonicalPlanetName(ad.planet),
                        startEpochMs = ad.startDate.toInstant(ZoneOffset.UTC).toEpochMilli(),
                        endEpochMs = ad.endDate.toInstant(ZoneOffset.UTC).toEpochMilli(),
                        subPeriods = ad.pratyantardashas.map { pd ->
                            DashaPeriodInput(
                                planet = canonicalPlanetName(pd.planet),
                                startEpochMs = pd.startDate.toInstant(ZoneOffset.UTC).toEpochMilli(),
                                endEpochMs = pd.endDate.toInstant(ZoneOffset.UTC).toEpochMilli()
                            )
                        }
                    )
                }
            )
        }
    }

    fun transitFromVedicChart(transitChart: VedicChart): TransitInput {
        val map = transitChart.planetPositions.associate { pos ->
            canonicalPlanetName(pos.planet) to PlanetPosInput(
                longitude = pos.longitude,
                signIndex = pos.sign.ordinal,
                degreeInSign = ((pos.longitude % 30.0) + 30.0) % 30.0,
                house = pos.house
            )
        }
        return TransitInput(planets = map)
    }

    fun canonicalPlanetName(planet: Planet): String = when (planet) {
        Planet.SUN -> "Sun"
        Planet.MOON -> "Moon"
        Planet.MARS -> "Mars"
        Planet.MERCURY -> "Mercury"
        Planet.JUPITER -> "Jupiter"
        Planet.VENUS -> "Venus"
        Planet.SATURN -> "Saturn"
        Planet.RAHU, Planet.TRUE_NODE -> "Rahu"
        Planet.KETU -> "Ketu"
        else -> planet.name.lowercase().replaceFirstChar { it.uppercase() }
    }

    private fun getSignIndex(pos: PlanetPosInput?): Int? {
        if (pos == null) return null
        val raw = pos.signIndex ?: pos.longitude?.takeIf { it.isFinite() }?.let { floor(it / 30.0).toInt() }
        return raw?.let { ((it % 12) + 12) % 12 }
    }

    private fun getDegreeInSign(pos: PlanetPosInput?): Double? {
        if (pos == null) return null
        val deg = pos.degreeInSign ?: pos.longitude
        return deg?.takeIf { it.isFinite() }?.let { ((it % 30.0) + 30.0) % 30.0 }
    }

    private fun getHouseFromSigns(targetSign: Int, referenceSign: Int): Int {
        return ((targetSign - referenceSign + 12) % 12) + 1
    }

    private fun getSignFromHouse(house: Int, referenceSign: Int): Int {
        return (referenceSign + house - 1 + 120) % 12
    }

    private fun getHousesRuledByPlanet(planet: String?, chart: ChartInput): List<Int> {
        if (planet == null) return emptyList()
        val lagnaSign = getSignIndex(chart.lagna) ?: return emptyList()
        val houses = mutableListOf<Int>()
        for (sign in 0 until 12) {
            if (SIGN_LORDS[sign] == planet) {
                houses += getHouseFromSigns(sign, lagnaSign)
            }
        }
        return houses
    }

    private fun getOccupiedHouse(planet: String?, chart: ChartInput): Int? {
        if (planet == null) return null
        val p = chart.planets[planet] ?: return null
        if (p.house != null && p.house in 1..12) return p.house
        val lagnaSign = getSignIndex(chart.lagna) ?: return null
        val pSign = getSignIndex(p) ?: return null
        return getHouseFromSigns(pSign, lagnaSign)
    }

    private fun getPlanetDignity(planet: String?, chart: ChartInput): String {
        if (planet == null) return "neutral"
        val pos = chart.d9Planets[planet] ?: chart.planets[planet] ?: return "neutral"
        val signIdx = getSignIndex(pos) ?: return "neutral"
        val deg = getDegreeInSign(pos)
        return getDignityState(planet, signIdx, deg)
    }

    private fun getTransitActivation(
        chart: ChartInput,
        transit: TransitInput,
        eventDef: EventDefinition
    ): TransitActivation {
        val lagnaSign = getSignIndex(chart.lagna) ?: return TransitActivation(0, 0, emptyList())
        var jupiter = 0
        var saturn = 0
        val details = mutableListOf<String>()

        for (planet in listOf("Jupiter", "Saturn")) {
            val transitSign = getSignIndex(transit.planets[planet]) ?: continue
            val aspects = PLANETARY_ASPECTS[planet] ?: listOf(7)
            val aspectedSigns = aspects.map { (transitSign + it - 1) % 12 }
            val activated = eventDef.primaryHouses.any { house ->
                val houseSign = getSignFromHouse(house, lagnaSign)
                transitSign == houseSign || houseSign in aspectedSigns
            }
            if (activated) {
                if (planet == "Jupiter") jupiter = 1 else saturn = 1
                details += "$planet activates event houses"
            }
        }
        return TransitActivation(jupiter = jupiter, saturn = saturn, details = details)
    }

    private fun proximityScore(eventDateMs: Long?, period: DashaPeriodInput?): Double {
        if (eventDateMs == null || period == null) return 0.0
        if (eventDateMs in period.startEpochMs..period.endEpochMs) return 1.0
        val distance = min(abs(eventDateMs - period.startEpochMs), abs(eventDateMs - period.endEpochMs))
        return if (distance <= SIX_MONTHS_MS) 1.0 - (distance.toDouble() / SIX_MONTHS_MS.toDouble()) else 0.0
    }
}
