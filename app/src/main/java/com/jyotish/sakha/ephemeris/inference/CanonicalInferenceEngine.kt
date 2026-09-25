package com.jyotish.sakha.ephemeris.inference

import android.content.Context
import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.AshtakavargaCalculator
import com.jyotish.sakha.ephemeris.AvasthaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.DashaCalculator.Antardasha
import com.jyotish.sakha.ephemeris.DashaCalculator.DashaLevel
import com.jyotish.sakha.ephemeris.DivisionalChartCalculator
import com.jyotish.sakha.ephemeris.DivisionalChartData
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.ephemeris.AspectCalculator
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import com.jyotish.sakha.ephemeris.remedy.RemediesCalculator
import com.jyotish.sakha.ephemeris.remedy.RemediesResult
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.ephemeris.YogaCalculator
import com.jyotish.sakha.ephemeris.yoga.YogaAnalysis
import com.jyotish.sakha.util.TimezoneSanitizer
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

enum class EvidencePolarity { SUPPORT, OBSTRUCT, NEUTRAL }
enum class EvidenceKind { HOUSE_LORD, KARAKA, YOGA, AVASTHA, DASHA, TRANSIT, ASHTAKAVARGA, VARGA, PATTERN, SUMMARY }
enum class JudgmentLevel { VERY_STRONG, STRONG, MODERATE, MIXED, STRAINED, OBSTRUCTED }
enum class ConfidenceBand { HIGH, MEDIUM, LOW }

data class EvidenceNode(
    val id: String,
    val title: String,
    val kind: EvidenceKind,
    val polarity: EvidencePolarity,
    val score: Double,
    val summary: String,
    val planets: List<Planet> = emptyList(),
    val houses: List<Int> = emptyList(),
    val chartTags: List<String> = emptyList()
)

data class EvidenceEdge(
    val fromId: String,
    val toId: String,
    val relation: String
)

data class EvidenceGraph(
    val nodes: List<EvidenceNode>,
    val edges: List<EvidenceEdge>
)

data class HouseLordAgenda(
    val house: Int,
    val lord: Planet,
    val ownedHouseSign: ZodiacSign,
    val occupiedHouse: Int,
    val occupiedSign: ZodiacSign,
    val dignity: VedicAstrologyUtils.PlanetaryDignity,
    val supportScore: Double,
    val resistanceScore: Double,
    val delivery: JudgmentLevel,
    val summary: String,
    val evidenceIds: List<String>
)

data class VargaAssessment(
    val chartType: DivisionalChartType,
    val score: Double,
    val corroborates: Boolean,
    val summary: String,
    val keyPlanetFindings: List<String>,
    val evidenceIds: List<String>
)

data class TransitActivation(
    val planet: Planet,
    val transitSign: ZodiacSign,
    val houseFromAscendant: Int,
    val ashtakavargaQuality: AshtakavargaCalculator.TransitQuality,
    val score: Double,
    val summary: String,
    val evidenceIds: List<String>
)

data class AreaJudgment(
    val area: LifeArea,
    val promiseScore: Double,
    val activationScore: Double,
    val resistanceScore: Double,
    val netScore: Double,
    val promiseLevel: JudgmentLevel,
    val activationLevel: JudgmentLevel,
    val resistanceLevel: JudgmentLevel,
    val confidence: ConfidenceBand,
    val houseLordAgendas: List<HouseLordAgenda>,
    val vargaAssessments: List<VargaAssessment>,
    val supportingEvidenceIds: List<String>,
    val opposingEvidenceIds: List<String>
)

data class AreaNarrative(
    val area: LifeArea,
    val headline: String,
    val shortTerm: String,
    val mediumTerm: String,
    val longTerm: String,
    val advice: String,
    val keyFactors: List<String>
)

data class KarmicPatternJudgment(
    val name: String,
    val intensity: Double,
    val polarity: EvidencePolarity,
    val summary: String,
    val evidenceIds: List<String>
)

data class OverviewJudgment(
    val lifeTheme: String,
    val overallPathScore: Double,
    val dominantPlanets: List<Planet>,
    val supportingEvidenceIds: List<String>,
    val opposingEvidenceIds: List<String>
)

data class OverviewNarrative(
    val overallPath: String,
    val keyStrengths: List<String>,
    val lifeTheme: String,
    val spiritualPath: String
)

data class CurrentPeriodJudgment(
    val dashaSummary: String,
    val overallEnergy: Double,
    val activeLords: List<Planet>,
    val transitActivations: List<TransitActivation>,
    val supportingEvidenceIds: List<String>,
    val opposingEvidenceIds: List<String>,
    val summary: String
)

data class CurrentPeriodNarrative(
    val dashaInfo: String,
    val dashaEffect: String,
    val periodLabel: String
)

data class TimingWindow(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val lord: Planet,
    val score: Double,
    val focusAreas: List<LifeArea>,
    val summary: String,
    val isSupportive: Boolean,
    val evidenceIds: List<String>
)

data class TimingKeyDate(
    val date: LocalDate,
    val event: String,
    val significance: String,
    val isPositive: Boolean,
    val evidenceIds: List<String>
)

data class TimingJudgment(
    val favorableWindows: List<TimingWindow>,
    val challengingWindows: List<TimingWindow>,
    val keyDates: List<TimingKeyDate>
)

data class CanonicalJudgments(
    val overview: OverviewJudgment,
    val currentPeriod: CurrentPeriodJudgment,
    val areas: List<AreaJudgment>,
    val karmicPatterns: List<KarmicPatternJudgment>,
    val timing: TimingJudgment
)

data class CanonicalNarratives(
    val overview: OverviewNarrative,
    val currentPeriod: CurrentPeriodNarrative,
    val areas: List<AreaNarrative>
)

data class CanonicalInferenceReport(
    val evidenceGraph: EvidenceGraph,
    val judgments: CanonicalJudgments,
    val narratives: CanonicalNarratives,
    val dashaTimeline: DashaCalculator.DashaTimeline,
    val activeYogas: List<Yoga>,
    val remedies: RemediesResult
)

private data class AreaConfig(
    val area: LifeArea,
    val primaryHouses: List<Int>,
    val supportHouses: List<Int>,
    val karakas: List<Planet>,
    val relevantVargas: List<DivisionalChartType>
)

internal data class AnalysisContext(
    val chart: VedicChart,
    val language: Language,
    val asOfDate: LocalDate,
    val positionsByPlanet: Map<Planet, PlanetPosition>,
    val dashaTimeline: DashaCalculator.DashaTimeline,
    val yogaAnalysis: YogaAnalysis,
    val avasthaAnalysis: AvasthaCalculator.AvasthaAnalysis,
    val avasthaByPlanet: Map<Planet, AvasthaCalculator.PlanetaryAvastha>,
    val aspectMatrix: AspectCalculator.AspectMatrix,
    val ashtakavarga: AshtakavargaCalculator.AshtakavargaAnalysis,
    val vargas: Map<DivisionalChartType, DivisionalChartData>,
    val transitChart: VedicChart?,
    val transitPositions: Map<Planet, PlanetPosition>,
    val remedies: RemediesResult
)

private class EvidenceGraphBuilder {
    private val nodes = mutableListOf<EvidenceNode>()
    private val edges = mutableListOf<EvidenceEdge>()

    fun addNode(
        title: String,
        kind: EvidenceKind,
        polarity: EvidencePolarity,
        score: Double,
        summary: String,
        planets: List<Planet> = emptyList(),
        houses: List<Int> = emptyList(),
        chartTags: List<String> = emptyList()
    ): String {
        val id = "E${nodes.size + 1}"
        nodes += EvidenceNode(
            id = id,
            title = title,
            kind = kind,
            polarity = polarity,
            score = score,
            summary = summary,
            planets = planets,
            houses = houses,
            chartTags = chartTags
        )
        return id
    }

    fun addEdge(fromId: String, toId: String, relation: String) {
        edges += EvidenceEdge(fromId = fromId, toId = toId, relation = relation)
    }

    fun build(): EvidenceGraph = EvidenceGraph(nodes = nodes.toList(), edges = edges.toList())
}

object CanonicalInferenceEngine {

    private val areaConfigs = listOf(
        AreaConfig(LifeArea.GENERAL, listOf(1), listOf(5, 9), listOf(Planet.SUN, Planet.MOON, Planet.JUPITER), listOf(DivisionalChartType.D9_NAVAMSA, DivisionalChartType.D20_VIMSAMSA)),
        AreaConfig(LifeArea.CAREER, listOf(10), listOf(6, 2, 11), listOf(Planet.SATURN, Planet.SUN, Planet.MERCURY, Planet.JUPITER), listOf(DivisionalChartType.D10_DASAMSA, DivisionalChartType.D9_NAVAMSA, DivisionalChartType.D24_CHATURVIMSAMSA)),
        AreaConfig(LifeArea.RELATIONSHIPS, listOf(7), listOf(5, 2, 11), listOf(Planet.VENUS, Planet.JUPITER, Planet.MOON), listOf(DivisionalChartType.D9_NAVAMSA, DivisionalChartType.D12_DWADASAMSA)),
        AreaConfig(LifeArea.HEALTH, listOf(1, 6), listOf(8, 3), listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.SATURN), listOf(DivisionalChartType.D16_SHODASAMSA, DivisionalChartType.D12_DWADASAMSA)),
        AreaConfig(LifeArea.FINANCE, listOf(2, 11), listOf(5, 9), listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY), listOf(DivisionalChartType.D10_DASAMSA, DivisionalChartType.D16_SHODASAMSA, DivisionalChartType.D9_NAVAMSA)),
        AreaConfig(LifeArea.EDUCATION, listOf(4, 5, 9), listOf(2, 3), listOf(Planet.MERCURY, Planet.JUPITER), listOf(DivisionalChartType.D24_CHATURVIMSAMSA, DivisionalChartType.D9_NAVAMSA)),
        AreaConfig(LifeArea.SPIRITUAL, listOf(9, 12), listOf(5, 8), listOf(Planet.JUPITER, Planet.KETU, Planet.SUN, Planet.SATURN), listOf(DivisionalChartType.D20_VIMSAMSA, DivisionalChartType.D9_NAVAMSA, DivisionalChartType.D12_DWADASAMSA)),
        AreaConfig(LifeArea.FAMILY, listOf(2, 4), listOf(11, 5), listOf(Planet.MOON, Planet.VENUS, Planet.JUPITER), listOf(DivisionalChartType.D12_DWADASAMSA, DivisionalChartType.D9_NAVAMSA)),
        AreaConfig(LifeArea.PROPERTY, listOf(4), listOf(2, 11), listOf(Planet.MARS, Planet.MOON, Planet.VENUS), listOf(DivisionalChartType.D16_SHODASAMSA, DivisionalChartType.D12_DWADASAMSA)),
        AreaConfig(LifeArea.FOREIGN, listOf(9, 12), listOf(7, 3), listOf(Planet.RAHU, Planet.SATURN, Planet.MOON), listOf(DivisionalChartType.D9_NAVAMSA, DivisionalChartType.D12_DWADASAMSA, DivisionalChartType.D20_VIMSAMSA))
    )

    fun analyze(context: Context, chart: VedicChart, language: Language): CanonicalInferenceReport {
        val asOfDate = LocalDate.now(resolveZoneId(chart.birthData.timezone))
        return analyze(context, chart, language, asOfDate)
    }

    fun analyze(context: Context, chart: VedicChart, language: Language, asOfDate: LocalDate): CanonicalInferenceReport {
        val dashaTimeline = DashaCalculator.calculateDashaTimeline(chart)
        val yogaAnalysis = YogaCalculator.calculateYogas(chart)
        val avasthaAnalysis = AvasthaCalculator.analyzeAvasthas(chart, language)
        val aspectMatrix = AspectCalculator.calculateAspectMatrix(chart)
        val ashtakavarga = AshtakavargaCalculator.calculateAshtakavarga(chart)
        val vargas = buildRelevantVargas(chart)
        val transitChart = calculateTransitChart(context, chart, asOfDate)
        val remedies = RemediesCalculator.calculateRemedies(chart, language)

        val analysisContext = AnalysisContext(
            chart = chart,
            language = language,
            asOfDate = asOfDate,
            positionsByPlanet = chart.planetPositions.associateBy { it.planet },
            dashaTimeline = dashaTimeline,
            yogaAnalysis = yogaAnalysis,
            avasthaAnalysis = avasthaAnalysis,
            avasthaByPlanet = avasthaAnalysis.planetaryAvasthas.associateBy { it.planet },
            aspectMatrix = aspectMatrix,
            ashtakavarga = ashtakavarga,
            vargas = vargas,
            transitChart = transitChart,
            transitPositions = transitChart?.planetPositions?.associateBy { it.planet } ?: emptyMap(),
            remedies = remedies
        )

        val graph = EvidenceGraphBuilder()
        val overviewAnchor = graph.addNode(
            title = "Life Theme",
            kind = EvidenceKind.SUMMARY,
            polarity = EvidencePolarity.NEUTRAL,
            score = 0.0,
            summary = "Central synthesis of natal promise, divisional reinforcement, timing, and karmic repetition.",
            chartTags = listOf("D1")
        )
        val timingAnchor = graph.addNode(
            title = "Current Timing",
            kind = EvidenceKind.SUMMARY,
            polarity = EvidencePolarity.NEUTRAL,
            score = 0.0,
            summary = "Current dasha activation and live transit pressures.",
            chartTags = listOf("Dasha", "Transit")
        )

        val areaJudgments = areaConfigs.map { evaluateArea(it, analysisContext, graph, overviewAnchor, timingAnchor) }
        val karmicPatterns = extractKarmicPatterns(analysisContext, areaJudgments, graph, overviewAnchor)
        val overviewJudgment = buildOverviewJudgment(analysisContext, areaJudgments, karmicPatterns, graph, overviewAnchor)
        val currentPeriodJudgment = buildCurrentPeriodJudgment(analysisContext, areaJudgments, graph, timingAnchor)
        val timingJudgment = buildTimingJudgment(analysisContext, areaJudgments, graph, timingAnchor)
        val areaNarratives = areaJudgments.map { AstrologicalNarrativeRenderer.buildAreaNarrative(it, analysisContext) }
        val overviewNarrative = AstrologicalNarrativeRenderer.buildOverviewNarrative(analysisContext, overviewJudgment, karmicPatterns)
        val currentPeriodNarrative = AstrologicalNarrativeRenderer.buildCurrentPeriodNarrative(analysisContext, currentPeriodJudgment)

        return CanonicalInferenceReport(
            evidenceGraph = graph.build(),
            judgments = CanonicalJudgments(
                overview = overviewJudgment,
                currentPeriod = currentPeriodJudgment,
                areas = areaJudgments,
                karmicPatterns = karmicPatterns,
                timing = timingJudgment
            ),
            narratives = CanonicalNarratives(
                overview = overviewNarrative,
                currentPeriod = currentPeriodNarrative,
                areas = areaNarratives
            ),
            dashaTimeline = dashaTimeline,
            activeYogas = analysisContext.yogaAnalysis.allYogas.sortedByDescending { it.strengthPercentage }.take(6),
            remedies = remedies
        )
    }

    private fun buildRelevantVargas(chart: VedicChart): Map<DivisionalChartType, DivisionalChartData> {
        val types = setOf(
            DivisionalChartType.D1_RASHI,
            DivisionalChartType.D7_SAPTAMSA,
            DivisionalChartType.D9_NAVAMSA,
            DivisionalChartType.D10_DASAMSA,
            DivisionalChartType.D12_DWADASAMSA,
            DivisionalChartType.D16_SHODASAMSA,
            DivisionalChartType.D20_VIMSAMSA,
            DivisionalChartType.D24_CHATURVIMSAMSA
        )
        return types.associateWith { DivisionalChartCalculator.calculateDivisionalChart(chart, it) }
    }

    private fun calculateTransitChart(context: Context, chart: VedicChart, date: LocalDate): VedicChart? {
        return runCatching {
            val engine = SwissEphemerisEngine.getInstance(context)
            val transitBirthData = BirthData(
                name = "${chart.birthData.name} Transit",
                dateTime = LocalDateTime.of(date, LocalTime.of(6, 0)),
                latitude = chart.birthData.latitude,
                longitude = chart.birthData.longitude,
                timezone = chart.birthData.timezone,
                location = chart.birthData.location,
                gender = chart.birthData.gender
            )
            engine.calculateVedicChart(transitBirthData, chart.houseSystem)
        }.getOrNull()
    }

    private fun evaluateArea(
        config: AreaConfig,
        context: AnalysisContext,
        graph: EvidenceGraphBuilder,
        overviewAnchor: String,
        timingAnchor: String
    ): AreaJudgment {
        val areaAnchor = graph.addNode(
            title = config.area.name,
            kind = EvidenceKind.SUMMARY,
            polarity = EvidencePolarity.NEUTRAL,
            score = 0.0,
            summary = "${config.area.name} synthesis across natal promise, house lords, vargas, dasha, transit, and ashtakavarga.",
            houses = config.primaryHouses + config.supportHouses,
            chartTags = listOf("D1")
        )
        graph.addEdge(areaAnchor, overviewAnchor, "participates_in")

        val agendas = (config.primaryHouses + config.supportHouses)
            .distinct()
            .map { evaluateHouseLordAgenda(context.chart, it, context, graph, areaAnchor) }
            .sortedByDescending { it.supportScore - it.resistanceScore }

        val karakaEvidence = mutableListOf<String>()
        val karakaScores = config.karakas.mapNotNull { karaka ->
            val position = context.positionsByPlanet[karaka] ?: return@mapNotNull null
            val score = planetSignalScore(position, context)
            val summary = "${karaka.getLocalizedName(context.language)} as ${areaKarakasMeaning(config.area, karaka)} is in ${position.sign.getLocalizedName(context.language)} in house ${position.house}, contributing ${signalPhrase(score)} for ${config.area.getLocalizedName(context.language)}."
            val nodeId = graph.addNode(
                title = "${config.area.name} karaka ${karaka.name}",
                kind = EvidenceKind.KARAKA,
                polarity = polarityFromScore(score),
                score = score,
                summary = summary,
                planets = listOf(karaka),
                houses = listOf(position.house),
                chartTags = listOf("D1")
            )
            graph.addEdge(nodeId, areaAnchor, "karaka_signal")
            karakaEvidence += nodeId
            score
        }

        val relevantYogas = context.yogaAnalysis.allYogas.filter { yoga ->
            yoga.planets.any { it in config.karakas } ||
                yoga.houses.any { it in config.primaryHouses || it in config.supportHouses }
        }

        val yogaSupport = relevantYogas.sumOf { yoga ->
            val signed = if (yoga.isAuspicious) 1 else -1
            signed * (yoga.strengthPercentage / 100.0)
        }.coerceIn(-3.0, 3.0)

        val yogaEvidenceIds = relevantYogas.take(5).map { yoga ->
            val score = (if (yoga.isAuspicious) 1 else -1) * (yoga.strengthPercentage / 35.0)
            val nodeId = graph.addNode(
                title = yoga.name,
                kind = EvidenceKind.YOGA,
                polarity = if (yoga.isAuspicious) EvidencePolarity.SUPPORT else EvidencePolarity.OBSTRUCT,
                score = score,
                summary = "${yoga.name} touches ${config.area.getLocalizedName(context.language)} through houses ${yoga.houses.joinToString()} and planets ${yoga.planets.joinToString { it.getLocalizedName(context.language) }}.",
                planets = yoga.planets,
                houses = yoga.houses,
                chartTags = listOf("D1")
            )
            graph.addEdge(nodeId, areaAnchor, "yoga_signal")
            nodeId
        }

        val vargaAssessments = config.relevantVargas.mapNotNull { type ->
            context.vargas[type]?.let { evaluateVargaSupport(config, it, context, graph, areaAnchor) }
        }

        val natalPromise = agendas.sumOf { it.supportScore - it.resistanceScore } + karakaScores.sum() + yogaSupport + vargaAssessments.sumOf { it.score }
        val activationScore = computeAreaActivation(config, context, graph, areaAnchor, timingAnchor)
        val resistanceScore = agendas.sumOf { it.resistanceScore } + relevantYogas.filter { !it.isAuspicious }.sumOf { it.strengthPercentage / 100.0 } + areaTransitStress(config, context)
        val promiseScore = natalPromise.coerceIn(-8.0, 8.0)
        val netScore = (promiseScore + (activationScore * 0.75) - resistanceScore).coerceIn(-10.0, 10.0)

        val supportingEvidence = (agendas.filter { it.supportScore > it.resistanceScore }.flatMap { it.evidenceIds } +
            karakaEvidence +
            yogaEvidenceIds +
            vargaAssessments.filter { it.corroborates }.flatMap { it.evidenceIds }).distinct()
        val opposingEvidence = (agendas.filter { it.resistanceScore >= it.supportScore }.flatMap { it.evidenceIds } +
            relevantYogas.filter { !it.isAuspicious }.take(4).map { yoga -> yogaEvidenceIds.getOrNull(relevantYogas.indexOf(yoga)) } +
            vargaAssessments.filterNot { it.corroborates }.flatMap { it.evidenceIds }).filterNotNull().distinct()

        return AreaJudgment(
            area = config.area,
            promiseScore = promiseScore,
            activationScore = activationScore,
            resistanceScore = resistanceScore,
            netScore = netScore,
            promiseLevel = levelFromScore(promiseScore),
            activationLevel = levelFromScore(activationScore),
            resistanceLevel = resistanceLevelFromScore(resistanceScore),
            confidence = confidenceBand(agendas, vargaAssessments, relevantYogas),
            houseLordAgendas = agendas,
            vargaAssessments = vargaAssessments,
            supportingEvidenceIds = supportingEvidence,
            opposingEvidenceIds = opposingEvidence
        )
    }

    private fun evaluateHouseLordAgenda(
        chart: VedicChart,
        house: Int,
        context: AnalysisContext,
        graph: EvidenceGraphBuilder,
        areaAnchor: String
    ): HouseLordAgenda {
        val lord = VedicAstrologyUtils.getHouseLord(chart, house)
        val position = context.positionsByPlanet.getValue(lord)
        val dignity = VedicAstrologyUtils.getDignity(position)
        val receivedAspects = context.aspectMatrix.getAspectsReceivedBy(lord)
        val beneficSupport = receivedAspects.filter { VedicAstrologyUtils.isNaturalBenefic(it.aspectingPlanet) }.sumOf { it.drishtiBala * 0.65 }
        val maleficPressure = receivedAspects.filter { VedicAstrologyUtils.isNaturalMalefic(it.aspectingPlanet) }.sumOf { it.drishtiBala * 0.75 }
        val avasthaScore = context.avasthaByPlanet[lord]?.let { ((it.effectiveStrength - 50) / 20.0) } ?: 0.0
        val rawSignal = dignityWeight(dignity) + occupiedHouseWeight(position.house) + beneficSupport - maleficPressure + avasthaScore + conjunctionNodePressure(position, context.chart)
        val supportScore = rawSignal.coerceAtLeast(0.0)
        val resistanceScore = (-rawSignal).coerceAtLeast(0.0) + maleficPressure.coerceAtLeast(0.0)
        val delivery = levelFromScore(rawSignal)
        val ownedHouseSign = VedicAstrologyUtils.getHouseSign(chart, house)
        val summary = buildHouseLordAgendaSummary(house, lord, ownedHouseSign, position, dignity, beneficSupport, maleficPressure, delivery, context.language)
        val evidenceId = graph.addNode(
            title = "House $house lord ${lord.name}",
            kind = EvidenceKind.HOUSE_LORD,
            polarity = polarityFromScore(rawSignal),
            score = rawSignal,
            summary = summary,
            planets = listOf(lord),
            houses = listOf(house, position.house),
            chartTags = listOf("D1")
        )
        graph.addEdge(evidenceId, areaAnchor, "house_lord_agenda")
        return HouseLordAgenda(
            house = house,
            lord = lord,
            ownedHouseSign = ownedHouseSign,
            occupiedHouse = position.house,
            occupiedSign = position.sign,
            dignity = dignity,
            supportScore = supportScore,
            resistanceScore = resistanceScore,
            delivery = delivery,
            summary = summary,
            evidenceIds = listOf(evidenceId)
        )
    }

    private fun evaluateVargaSupport(
        config: AreaConfig,
        varga: DivisionalChartData,
        context: AnalysisContext,
        graph: EvidenceGraphBuilder,
        areaAnchor: String
    ): VargaAssessment {
        val d1RelevantLords = (config.primaryHouses + config.supportHouses).distinct().map { VedicAstrologyUtils.getHouseLord(context.chart, it) }.distinct()
        val planetFindings = mutableListOf<String>()
        var totalScore = 0.0

        for (planet in (config.karakas + d1RelevantLords).distinct()) {
            val position = varga.planetPositions.find { it.planet == planet } ?: continue
            val score = divisionalPlanetSignal(position)
            totalScore += score
            if (abs(score) >= 0.35) {
                planetFindings += "${planet.getLocalizedName(context.language)} in ${varga.chartType.shortName} sits in ${position.sign.getLocalizedName(context.language)} house ${position.house} with ${signalPhrase(score)} tone."
            }
        }

        val relevantHouseScores = config.primaryHouses.sumOf { house ->
            val lord = divisionalHouseLord(varga, house)
            val position = varga.planetPositions.find { it.planet == lord }
            if (position != null) divisionalPlanetSignal(position) else 0.0
        }
        totalScore += relevantHouseScores
        val normalized = (totalScore / ((config.karakas + d1RelevantLords).distinct().size + config.primaryHouses.size).coerceAtLeast(1)).coerceIn(-2.5, 2.5)
        val corroborates = normalized >= 0.15
        val summary = buildVargaSummary(config, varga, normalized, planetFindings)
        val evidenceId = graph.addNode(
            title = "${config.area.name} ${varga.chartType.shortName}",
            kind = EvidenceKind.VARGA,
            polarity = polarityFromScore(normalized),
            score = normalized,
            summary = summary,
            planets = (config.karakas + d1RelevantLords).distinct(),
            houses = config.primaryHouses,
            chartTags = listOf(varga.chartType.shortName)
        )
        graph.addEdge(evidenceId, areaAnchor, "varga_confirmation")

        return VargaAssessment(
            chartType = varga.chartType,
            score = normalized,
            corroborates = corroborates,
            summary = summary,
            keyPlanetFindings = planetFindings.take(4),
            evidenceIds = listOf(evidenceId)
        )
    }

    private fun buildOverviewJudgment(
        context: AnalysisContext,
        areaJudgments: List<AreaJudgment>,
        karmicPatterns: List<KarmicPatternJudgment>,
        graph: EvidenceGraphBuilder,
        overviewAnchor: String
    ): OverviewJudgment {
        val dominantPlanets = context.chart.planetPositions
            .filter { it.planet in Planet.MAIN_PLANETS }
            .sortedByDescending { planetSignalScore(it, context) }
            .take(3)
            .map { it.planet }

        val supportiveIds = areaJudgments.flatMap { it.supportingEvidenceIds }.distinct().take(10)
        val opposingIds = areaJudgments.flatMap { it.opposingEvidenceIds }.distinct().take(10)
        val overallScore = areaJudgments.map { it.netScore }.average().coerceIn(-6.0, 6.0)

        val ascendantSign = ZodiacSign.fromLongitude(context.chart.ascendant)

        // A title, not a paragraph. This used to be three or four sentences
        // built from the long gloss phrases, and the screen renders it as the
        // overview card's headline: the card opened with a wall of display
        // type that began mid-thought ("responsiveness, care, and pattern
        // sensitivity is central.") and then repeated the karmic summaries
        // that the Karmic Patterns card prints a few hundred pixels below.
        // The sentences it carried now live in the narrative body, which is
        // where prose belongs; the evidence node keeps the long form.
        val lifeTheme = if (context.language == Language.NEPALI) {
            dominantPlanets.firstOrNull()
                ?.let { "${signThemeTitleNe(ascendantSign)}बाट ${planetThemeTitleNe(it)}" }
                ?: "${signThemeTitleNe(ascendantSign)}बाट आफ्नो परिचय"
        } else {
            dominantPlanets.firstOrNull()
                ?.let { "${planetThemeTitle(it)} through ${signThemeTitle(ascendantSign)}" }
                ?: "Self-definition through ${signThemeTitle(ascendantSign)}"
        }

        val themeSummary = buildString {
            append("${dominantPlanets.firstOrNull()?.let { planetModePhrase(it) } ?: "Self-definition"} is central. ")
            append("${ascendantSign.getLocalizedName(context.language)} rising channels life through ${signStylePhrase(ascendantSign)}. ")
            karmicPatterns.take(2).forEach { append("${it.summary} ") }
        }.trim()

        val nodeId = graph.addNode(
            title = "Overview synthesis",
            kind = EvidenceKind.SUMMARY,
            polarity = polarityFromScore(overallScore),
            score = overallScore,
            summary = themeSummary,
            planets = dominantPlanets,
            chartTags = listOf("D1", "Dasha", "Varga")
        )
        graph.addEdge(nodeId, overviewAnchor, "synthesis")

        return OverviewJudgment(
            lifeTheme = lifeTheme,
            overallPathScore = overallScore,
            dominantPlanets = dominantPlanets,
            supportingEvidenceIds = supportiveIds + nodeId,
            opposingEvidenceIds = opposingIds
        )
    }

    private fun buildOverviewNarrative(
        context: AnalysisContext,
        overview: OverviewJudgment,
        karmicPatterns: List<KarmicPatternJudgment>
    ): OverviewNarrative {
        val ascendant = ZodiacSign.fromLongitude(context.chart.ascendant)
        val moon = context.positionsByPlanet[Planet.MOON]
        val lagnaLord = VedicAstrologyUtils.getHouseLord(context.chart, 1)
        val lagnaLordPos = context.positionsByPlanet[lagnaLord]

        val overallPath = buildString {
            append("The chart is not pointing toward a generic life path; it is pointing toward ${planetModePhrase(lagnaLord)} expressed through ${houseMeaning(lagnaLordPos?.house ?: 1)}. ")
            append("${lagnaLord.getLocalizedName(context.language)} as lagna lord sits in ${lagnaLordPos?.sign?.getLocalizedName(context.language) ?: ascendant.getLocalizedName(context.language)} house ${lagnaLordPos?.house ?: 1}, so self-development happens through ${houseMeaning(lagnaLordPos?.house ?: 1)} rather than through abstract talent alone. ")
            moon?.let {
                append("The Moon in ${it.sign.getLocalizedName(context.language)} adds ${signStylePhrase(it.sign)} to decision-making and emotional patterning. ")
            }
            if (karmicPatterns.isNotEmpty()) {
                append("Repeated chart signatures show ${karmicPatterns.first().summary.lowercase()}. ")
            }
        }.trim()

        val keyStrengths = overview.dominantPlanets.map { planet ->
            "${planet.getLocalizedName(context.language)} contributes ${planetModePhrase(planet).lowercase()} when consciously directed."
        }.distinct()

        val spiritualPath = buildString {
            val ninthLord = VedicAstrologyUtils.getHouseLord(context.chart, 9)
            val ninthPos = context.positionsByPlanet[ninthLord]
            append("Spiritual growth comes through ${planetModePhrase(ninthLord).lowercase()} and through lessons of ${houseMeaning(ninthPos?.house ?: 9).lowercase()}. ")
            if (context.vargas[DivisionalChartType.D20_VIMSAMSA] != null) {
                val d20 = context.vargas.getValue(DivisionalChartType.D20_VIMSAMSA)
                val d20NinthLord = divisionalHouseLord(d20, 9)
                val d20Pos = d20.planetPositions.find { it.planet == d20NinthLord }
                if (d20Pos != null) {
                    append("D20 reinforces this through ${d20NinthLord.getLocalizedName(context.language)} in house ${d20Pos.house}, showing that practice deepens through ${houseMeaning(d20Pos.house).lowercase()}.")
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

    private fun buildCurrentPeriodJudgment(
        context: AnalysisContext,
        areaJudgments: List<AreaJudgment>,
        graph: EvidenceGraphBuilder,
        timingAnchor: String
    ): CurrentPeriodJudgment {
        val asOf = LocalDateTime.now(resolveZoneId(context.chart.birthData.timezone))
        val activeLords = context.dashaTimeline.getActiveDashaLords(asOf)
        val activePlanets = activeLords.map { it.second }.distinct()
        val dashaSignal = activeLords.sumOf { (level, planet) -> levelWeight(level) * (context.positionsByPlanet[planet]?.let { planetSignalScore(it, context) } ?: 0.0) }
        val transitActivations = buildTransitActivations(context, activePlanets, graph, timingAnchor)
        val transitSignal = transitActivations.sumOf { it.score }
        val overallEnergy = (5.5 + dashaSignal + (transitSignal * 0.5)).coerceIn(1.0, 10.0)
        val supportive = activePlanets.flatMap { planet ->
            areaJudgments.filter { area ->
                area.houseLordAgendas.any { it.lord == planet } || areaNarrativeDrivers(area, context).contains(planet)
            }.flatMap { it.supportingEvidenceIds }
        }.distinct()
        val opposing = activePlanets.flatMap { planet ->
            areaJudgments.filter { area -> area.houseLordAgendas.any { it.lord == planet && it.resistanceScore > it.supportScore } }
                .flatMap { it.opposingEvidenceIds }
        }.distinct()

        val summary = buildString {
            if (activePlanets.isNotEmpty()) {
                append("Current timing is led by ${activePlanets.joinToString { it.getLocalizedName(context.language) }}. ")
            }
            append("Their natal condition is ${signalPhrase(dashaSignal)}, while live transits are ${signalPhrase(transitSignal)}. ")
            if (transitActivations.isNotEmpty()) {
                append("Most immediate pressure comes from ${transitActivations.first().planet.getLocalizedName(context.language)} moving through house ${transitActivations.first().houseFromAscendant}. ")
            }
        }.trim()

        return CurrentPeriodJudgment(
            dashaSummary = context.dashaTimeline.getLocalizedFullPeriodDescription(context.language),
            overallEnergy = overallEnergy,
            activeLords = activePlanets,
            transitActivations = transitActivations,
            supportingEvidenceIds = supportive,
            opposingEvidenceIds = opposing,
            summary = summary
        )
    }

    private fun buildCurrentPeriodNarrative(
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
                append("This activates ${houseMeaning(position?.house ?: 1).lowercase()} and makes the period feel ${signalPhrase(judgment.overallEnergy - 5.5)} rather than passive. ")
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

    private fun buildTimingJudgment(
        context: AnalysisContext,
        areaJudgments: List<AreaJudgment>,
        graph: EvidenceGraphBuilder,
        timingAnchor: String
    ): TimingJudgment {
        val asOf = context.dashaTimeline.nowInTimelineZone()
        val windows = upcomingAntardashas(context.dashaTimeline, asOf)
            .take(8)
            .map { antardasha -> evaluateTimingWindow(antardasha, context, areaJudgments, graph, timingAnchor) }

        val favorable = windows.filter { it.isSupportive }.sortedByDescending { it.score }.take(4)
        val challenging = windows.filterNot { it.isSupportive }.sortedBy { it.score }.take(4)
        val keyDates = context.dashaTimeline.getUpcomingSandhisWithin(365, asOf).take(8).map { sandhi ->
            val toScore = context.positionsByPlanet[sandhi.toPlanet]?.let { planetSignalScore(it, context) } ?: 0.0
            val evidenceId = graph.addNode(
                title = "${sandhi.fromPlanet.name} → ${sandhi.toPlanet.name}",
                kind = EvidenceKind.DASHA,
                polarity = polarityFromScore(toScore),
                score = toScore,
                summary = "${sandhi.fromPlanet.getLocalizedName(context.language)} hands timing to ${sandhi.toPlanet.getLocalizedName(context.language)} at ${sandhi.level.name.lowercase()} level.",
                planets = listOf(sandhi.fromPlanet, sandhi.toPlanet),
                chartTags = listOf("Dasha")
            )
            graph.addEdge(evidenceId, timingAnchor, "sandhi")
            TimingKeyDate(
                date = sandhi.transitionDate.toLocalDate(),
                event = "${sandhi.fromPlanet.getLocalizedName(context.language)} → ${sandhi.toPlanet.getLocalizedName(context.language)} ${sandhi.level.name.lowercase()}",
                significance = if (context.language == Language.NEPALI)
                    "आउने स्वामीले जोड ${planetModePhraseNe(sandhi.toPlanet)}तिर र आफूले स्वामित्व लिएका तथा बसेका भावहरूतिर सार्छ।"
                else
                    "The incoming lord changes emphasis toward ${planetModePhrase(sandhi.toPlanet).lowercase()} and the houses it owns/occupies.",
                isPositive = toScore >= 0,
                evidenceIds = listOf(evidenceId)
            )
        }

        return TimingJudgment(
            favorableWindows = favorable,
            challengingWindows = challenging,
            keyDates = keyDates
        )
    }

    private fun evaluateTimingWindow(
        antardasha: Antardasha,
        context: AnalysisContext,
        areaJudgments: List<AreaJudgment>,
        graph: EvidenceGraphBuilder,
        timingAnchor: String
    ): TimingWindow {
        val lord = antardasha.planet
        val lordSignal = context.positionsByPlanet[lord]?.let { planetSignalScore(it, context) } ?: 0.0
        val focusAreas = areaJudgments
            .map { it.area to areaLordRelevance(it, lord) }
            .sortedByDescending { it.second }
            .take(3)
            .filter { it.second > 0.0 }
            .map { it.first }
        val score = (lordSignal + focusAreas.size * 0.35).coerceIn(-4.0, 4.0)
        val summary = if (context.language == Language.NEPALI) buildString {
            append("${lord.getLocalizedName(context.language)} अन्तर्दशाले ${planetModePhraseNe(lord)} अगाडि ल्याउँछ। ")
            if (focusAreas.isNotEmpty()) {
                append("सबैभन्दा देखिने असर ${focusAreas.joinToString { it.getLocalizedName(context.language) }}मा आउनुपर्छ। ")
            }
            append("जन्मकुण्डलीमा यो स्वामी ${signalPhraseNe(lordSignal)}, त्यसैले यो अवधि ${if (score >= 0) "सचेत भएर चलाउँदा निर्माणकारी" else "माग गर्ने र सच्याउने खालको"} लाग्नुपर्छ।")
        } else buildString {
            append("${lord.getLocalizedName(context.language)} antardasha will foreground ${planetModePhrase(lord).lowercase()}. ")
            if (focusAreas.isNotEmpty()) {
                append("Most visible effects should show in ${focusAreas.joinToString { it.getLocalizedName(context.language) }}. ")
            }
            append("Natally this lord is ${signalPhrase(lordSignal)}, so the period should feel ${if (score >= 0) "constructive when handled consciously" else "demanding and corrective"}.")
        }
        val evidenceId = graph.addNode(
            title = "${lord.name} Antardasha",
            kind = EvidenceKind.DASHA,
            polarity = polarityFromScore(score),
            score = score,
            summary = summary,
            planets = listOf(lord),
            chartTags = listOf("Dasha")
        )
        graph.addEdge(evidenceId, timingAnchor, "window")
        return TimingWindow(
            startDate = antardasha.startDate.toLocalDate(),
            endDate = antardasha.endDate.toLocalDate(),
            lord = lord,
            score = score,
            focusAreas = focusAreas,
            summary = summary,
            isSupportive = score >= 0,
            evidenceIds = listOf(evidenceId)
        )
    }

    private fun buildTransitActivations(
        context: AnalysisContext,
        activePlanets: List<Planet>,
        graph: EvidenceGraphBuilder,
        timingAnchor: String
    ): List<TransitActivation> {
        val ascSign = ZodiacSign.fromLongitude(context.chart.ascendant)
        val transitingPlanets = (activePlanets + listOf(Planet.JUPITER, Planet.SATURN, Planet.RAHU, Planet.KETU, Planet.MARS)).distinct()
        return transitingPlanets.mapNotNull { planet ->
            val transitPos = context.transitPositions[planet] ?: return@mapNotNull null
            val houseFromAsc = relativeHouse(ascSign, transitPos.sign)
            val quality = transitQuality(context, planet, transitPos.sign)
            val houseScore = transitHouseWeight(planet, houseFromAsc)
            val qualityScore = quality.score / 2.0
            val totalScore = (houseScore + qualityScore + if (planet in activePlanets) 0.35 else 0.0).coerceIn(-3.0, 3.0)
            // The old line was three facts and no meaning: "Jupiter is
            // transiting Gemini (house 7 from lagna). Ashtakavarga grades it as
            // average, so its live effect is mixed." What a reader needs is
            // which part of their life it is currently sitting in, and whether
            // it is helping.
            val arena = AstrologicalNarrativeRenderer.houseArena(houseFromAsc, context.language)
            val planetName = planet.getLocalizedName(context.language)
            val nepali = context.language == Language.NEPALI
            val summary = when {
                totalScore >= 1.0 ->
                    if (nepali) "$planetName अहिले ${arena}बाट गुज्रिरहेको छ, र त्यहाँ कुरा खुलिरहेको छ।"
                    else "$planetName is moving through $arena right now, and it is opening things up there."
                totalScore > -0.75 ->
                    if (nepali) "$planetName अहिले ${arena}बाट गुज्रिरहेको छ, र त्यसबाट के निस्कन्छ भन्ने कुरा तपाईंले त्यसलाई कसरी चलाउनुहुन्छ भन्नेमा भर पर्छ।"
                    else "$planetName is moving through $arena right now, and what comes of it depends on what you do with it."
                else ->
                    if (nepali) "$planetName अहिले ${arena}बाट गुज्रिरहेको छ, र त्यहाँ यसले दिनेभन्दा बढी माग्दै छ।"
                    else "$planetName is moving through $arena right now, and it is asking more of you there than it gives back."
            }
            val evidenceId = graph.addNode(
                title = "Transit ${planet.name}",
                kind = EvidenceKind.TRANSIT,
                polarity = polarityFromScore(totalScore),
                score = totalScore,
                summary = summary,
                planets = listOf(planet),
                houses = listOf(houseFromAsc),
                chartTags = listOf("Transit")
            )
            graph.addEdge(evidenceId, timingAnchor, "transit")
            TransitActivation(
                planet = planet,
                transitSign = transitPos.sign,
                houseFromAscendant = houseFromAsc,
                ashtakavargaQuality = quality,
                score = totalScore,
                summary = summary,
                evidenceIds = listOf(evidenceId)
            )
        }.sortedByDescending { abs(it.score) }
    }

    private fun computeAreaActivation(
        config: AreaConfig,
        context: AnalysisContext,
        graph: EvidenceGraphBuilder,
        areaAnchor: String,
        timingAnchor: String
    ): Double {
        val activeLords = context.dashaTimeline.getActiveDashaLords(context.dashaTimeline.nowInTimelineZone())
        var score = 0.0
        val relevantPlanets = config.karakas + config.primaryHouses.map { VedicAstrologyUtils.getHouseLord(context.chart, it) } + config.supportHouses.map { VedicAstrologyUtils.getHouseLord(context.chart, it) }
        activeLords.forEach { (level, planet) ->
            if (planet !in relevantPlanets) return@forEach
            val natalScore = context.positionsByPlanet[planet]?.let { planetSignalScore(it, context) } ?: 0.0
            val weighted = natalScore * levelWeight(level)
            score += weighted
            val evidenceId = graph.addNode(
                title = "${planet.name} ${level.name}",
                kind = EvidenceKind.DASHA,
                polarity = polarityFromScore(weighted),
                score = weighted,
                summary = "${planet.getLocalizedName(context.language)} is active at ${level.name.lowercase()} level and directly governs ${config.area.getLocalizedName(context.language)} through natal lordship/karakatva.",
                planets = listOf(planet),
                chartTags = listOf("Dasha")
            )
            graph.addEdge(evidenceId, areaAnchor, "dasha_activation")
            graph.addEdge(evidenceId, timingAnchor, "dasha_activation")
        }
        val transitSignal = areaTransitSupport(config, context)
        return (score + transitSignal).coerceIn(-5.0, 5.0)
    }

    private fun areaTransitSupport(config: AreaConfig, context: AnalysisContext): Double {
        val ascSign = ZodiacSign.fromLongitude(context.chart.ascendant)
        return context.transitPositions.filter { (planet, _) -> planet in config.karakas || planet in config.primaryHouses.map { VedicAstrologyUtils.getHouseLord(context.chart, it) } }
            .values.sumOf { transitPos ->
                val houseFromAsc = relativeHouse(ascSign, transitPos.sign)
                val quality = transitQuality(context, transitPos.planet, transitPos.sign)
                transitHouseWeight(transitPos.planet, houseFromAsc) + (quality.score / 3.0)
            }.coerceIn(-2.0, 2.0)
    }

    private fun transitQuality(context: AnalysisContext, planet: Planet, sign: ZodiacSign): AshtakavargaCalculator.TransitQuality {
        return when (planet) {
            Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN ->
                AshtakavargaCalculator.getTransitPrediction(planet, sign, context.chart).quality
            else -> AshtakavargaCalculator.TransitQuality.UNKNOWN
        }
    }

    private fun areaTransitStress(config: AreaConfig, context: AnalysisContext): Double {
        val ascSign = ZodiacSign.fromLongitude(context.chart.ascendant)
        return context.transitPositions.filter { (planet, _) -> planet in listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU) && planet in config.karakas + config.primaryHouses.map { VedicAstrologyUtils.getHouseLord(context.chart, it) } }
            .values.sumOf { transitPos ->
                val houseFromAsc = relativeHouse(ascSign, transitPos.sign)
                val quality = transitQuality(context, transitPos.planet, transitPos.sign)
                if (transitHouseWeight(transitPos.planet, houseFromAsc) < 0 || quality.score <= 2) 0.45 else 0.0
            }
    }

    private fun extractKarmicPatterns(
        context: AnalysisContext,
        areaJudgments: List<AreaJudgment>,
        graph: EvidenceGraphBuilder,
        overviewAnchor: String
    ): List<KarmicPatternJudgment> {
        val patterns = mutableListOf<KarmicPatternJudgment>()
        val dusthanaPlanets = context.chart.planetPositions.filter { it.house in listOf(6, 8, 12) && it.planet in Planet.MAIN_PLANETS }
        if (dusthanaPlanets.size >= 3) {
            val summary = if (context.language == Language.NEPALI)
                "तपाईंले पाउने धेरैजसो कुरा केही खेपेपछि मात्र आउँछ। तपाईंको प्रगति प्रायः कुनै मर्मत, कुनै क्षति, वा कसैले नदेख्ने मेहनतको खण्डपछि आउँछ — अरूलाई भन्दा ढिलो, तर आइसकेपछि बढी टिक्ने।"
                else "Most of what you get, you get by going through something first. Progress for you tends to follow a repair, a loss, or a stretch of work nobody else sees — which is slower than it is for other people, and holds better once it arrives."
            val evidenceId = graph.addNode(
                title = "Dusthana activation",
                kind = EvidenceKind.PATTERN,
                polarity = EvidencePolarity.OBSTRUCT,
                score = dusthanaPlanets.size.toDouble(),
                summary = summary,
                planets = dusthanaPlanets.map { it.planet },
                houses = dusthanaPlanets.map { it.house },
                chartTags = listOf("D1")
            )
            graph.addEdge(evidenceId, overviewAnchor, "pattern")
            patterns += KarmicPatternJudgment(if (context.language == Language.NEPALI) "कुरा गाह्रो बाटो भएर आउँछ" else "Things arrive the hard way", dusthanaPlanets.size.toDouble(), EvidencePolarity.OBSTRUCT, summary, listOf(evidenceId))
        }

        val lagnaLord = VedicAstrologyUtils.getHouseLord(context.chart, 1)
        val nodeConjunctions = context.chart.planetPositions.filter { pos ->
            pos.planet in listOf(Planet.RAHU, Planet.KETU)
        }.flatMap { node ->
            context.chart.planetPositions.filter { other ->
                other.planet != node.planet && abs(normalizeDegrees(other.longitude - node.longitude)) <= 8.0 && other.planet in listOf(Planet.SUN, Planet.MOON, lagnaLord)
            }.map { other -> node.planet to other.planet }
        }
        if (nodeConjunctions.isNotEmpty()) {
            val summary = if (context.language == Language.NEPALI)
                "तपाईंको जीवन सिधा रेखामा चल्दैन, र मोडहरू बिस्तारै होइन, तीखो गरी आउँछन्। चालीसको तपाईं बीसको तपाईंको सफा निरन्तरता हुने सम्भावना कम छ, र तपाईंलाई बदल्ने कुराहरू प्रायः योजनाबाहिरबाट आइपुग्छन्।"
                else "Your life does not run in a straight line, and the turns tend to be sharp rather than gradual. Who you are at forty is unlikely to be a tidy extension of who you were at twenty, and the things that change you usually arrive from outside the plan."
            val evidenceId = graph.addNode(
                title = "Nodal imprint",
                kind = EvidenceKind.PATTERN,
                polarity = EvidencePolarity.NEUTRAL,
                score = nodeConjunctions.size.toDouble(),
                summary = summary,
                planets = nodeConjunctions.flatMap { listOf(it.first, it.second) }.distinct(),
                chartTags = listOf("D1")
            )
            graph.addEdge(evidenceId, overviewAnchor, "pattern")
            patterns += KarmicPatternJudgment(if (context.language == Language.NEPALI) "तपाईंको जीवन मोडिइरहन्छ" else "Your life keeps turning", nodeConjunctions.size.toDouble(), EvidencePolarity.NEUTRAL, summary, listOf(evidenceId))
        }

        val afflictedLords = (1..12).map { house -> evaluateHouseLordAgenda(context.chart, house, context, graph, overviewAnchor) }
            .filter { it.resistanceScore > it.supportScore && it.delivery in listOf(JudgmentLevel.STRAINED, JudgmentLevel.OBSTRUCTED, JudgmentLevel.MIXED) }
        if (afflictedLords.size >= 3) {
            val summary = if (context.language == Language.NEPALI)
                "तपाईंलाई अधिकारभन्दा पहिले जिम्मेवारी थमाइन्छ, र अरूलाई सित्तैमा दिइने कुरा तपाईंले प्रमाणित गर्नुपर्छ। यो बाँच्ने ढिलो तरिका हो, र टिकाउ पनि: यसरी बनाएको कुरा सजिलै भत्किँदैन।"
                else "You get handed the responsibility before the authority, and you are asked to prove things other people are simply given. It is a slow way to live and a durable one: what you build this way does not come apart easily."
            val evidenceId = graph.addNode(
                title = "Afflicted lords",
                kind = EvidenceKind.PATTERN,
                polarity = EvidencePolarity.OBSTRUCT,
                score = afflictedLords.size.toDouble(),
                summary = summary,
                planets = afflictedLords.map { it.lord },
                houses = afflictedLords.map { it.house },
                chartTags = listOf("D1")
            )
            graph.addEdge(evidenceId, overviewAnchor, "pattern")
            patterns += KarmicPatternJudgment(if (context.language == Language.NEPALI) "पाउनुअघि कमाउनुपर्छ" else "You earn it before you get it", afflictedLords.size.toDouble(), EvidencePolarity.OBSTRUCT, summary, listOf(evidenceId))
        }

        val repeatedSupportAreas = areaJudgments.filter { judgment ->
            judgment.vargaAssessments.count { it.corroborates } >= 2 && judgment.promiseLevel in listOf(JudgmentLevel.STRONG, JudgmentLevel.VERY_STRONG)
        }
        repeatedSupportAreas.take(2).forEach { area ->
            val summary = if (context.language == Language.NEPALI)
                "कुण्डली जहाँबाट पढे पनि ${area.area.getLocalizedName(context.language)} फेरि फेरि देखिन्छ, जसले यसलाई क्षणिक रुचि होइन, तपाईंको साँच्चैको जीवन-विषय बनाउँछ। यसलाई किनारामा अटाउनुभन्दा यसकै वरिपरि बनाउनु उचित हुन्छ।"
                else "${area.area.getLocalizedName(context.language)} keeps reappearing wherever the chart is read from, which makes it one of your actual life themes rather than a passing interest. It is worth building around rather than fitting in at the edges."
            val evidenceId = graph.addNode(
                title = "${area.area.name} repeats across vargas",
                kind = EvidenceKind.PATTERN,
                polarity = EvidencePolarity.SUPPORT,
                score = area.vargaAssessments.count { it.corroborates }.toDouble(),
                summary = summary,
                chartTags = area.vargaAssessments.map { it.chartType.shortName }
            )
            graph.addEdge(evidenceId, overviewAnchor, "pattern")
            patterns += KarmicPatternJudgment(if (context.language == Language.NEPALI) "${area.area.getLocalizedName(context.language)} फर्केर आइरहन्छ" else "${area.area.getLocalizedName(context.language)} keeps coming back", area.vargaAssessments.count { it.corroborates }.toDouble(), EvidencePolarity.SUPPORT, summary, listOf(evidenceId))
        }

        return patterns.sortedByDescending { it.intensity }.take(5)
    }

    private fun buildAreaNarrative(judgment: AreaJudgment, context: AnalysisContext): AreaNarrative {
        val strongestAgenda = judgment.houseLordAgendas.maxByOrNull { it.supportScore - it.resistanceScore }
        val hardestAgenda = judgment.houseLordAgendas.maxByOrNull { it.resistanceScore }
        val activeLord = context.dashaTimeline.getActiveDashaLords(context.dashaTimeline.nowInTimelineZone())
            .map { it.second }
            .firstOrNull { planet -> judgment.houseLordAgendas.any { it.lord == planet } || planet in areaNarrativeDrivers(judgment, context) }
        val bestVarga = judgment.vargaAssessments.maxByOrNull { abs(it.score) }
        val headline = buildString {
            strongestAgenda?.let { agenda ->
                append("${judgment.area.getLocalizedName(context.language)} is being shaped by ${agenda.lord.getLocalizedName(context.language)} carrying house ${agenda.house} into house ${agenda.occupiedHouse}. ")
            }
            if (bestVarga != null) {
                append("${bestVarga.chartType.shortName} ${if (bestVarga.corroborates) "confirms" else "complicates"} the natal promise.")
            }
        }.trim()

        val shortTerm = buildString {
            if (activeLord != null) {
                val pos = context.positionsByPlanet[activeLord]
                append("Short term, ${activeLord.getLocalizedName(context.language)} is active, so ${judgment.area.getLocalizedName(context.language).lowercase()} moves through ${houseMeaning(pos?.house ?: 1).lowercase()}. ")
            }
            val transit = context.transitPositions.entries
                .filter { (planet, _) -> planet in areaNarrativeDrivers(judgment, context) || planet in listOf(Planet.JUPITER, Planet.SATURN, Planet.RAHU, Planet.KETU) }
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
                append("Because corroboration is partial, results depend more heavily on timing, choices, and how consciously the chart is lived. ")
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

        val keyFactors = buildList {
            strongestAgenda?.let { add(it.summary) }
            hardestAgenda?.takeIf { it.resistanceScore > 0.5 }?.let { add(it.summary) }
            judgment.vargaAssessments.sortedByDescending { abs(it.score) }.take(3).forEach { add(it.summary) }
            addAll(judgment.houseLordAgendas.sortedByDescending { abs(it.supportScore - it.resistanceScore) }.take(3).map { it.summary })
        }.distinct().take(6)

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

    private fun planetSignalScore(position: PlanetPosition, context: AnalysisContext): Double {
        val dignity = dignityWeight(VedicAstrologyUtils.getDignity(position))
        val house = occupiedHouseWeight(position.house)
        val avastha = context.avasthaByPlanet[position.planet]?.let { ((it.effectiveStrength - 50) / 22.0) } ?: 0.0
        val aspects = context.aspectMatrix.getAspectsReceivedBy(position.planet)
        val beneficAspect = aspects.filter { VedicAstrologyUtils.isNaturalBenefic(it.aspectingPlanet) }.sumOf { it.drishtiBala * 0.55 }
        val maleficAspect = aspects.filter { VedicAstrologyUtils.isNaturalMalefic(it.aspectingPlanet) }.sumOf { it.drishtiBala * 0.65 }
        val yogaEffect = context.yogaAnalysis.allYogas.filter { position.planet in it.planets }
            .sumOf { (if (it.isAuspicious) 1 else -1) * (it.strengthPercentage / 150.0) }
            .coerceIn(-1.5, 1.5)
        val nodal = conjunctionNodePressure(position, context.chart)
        val retro = if (position.isRetrograde && position.planet !in listOf(Planet.JUPITER, Planet.SATURN, Planet.MERCURY, Planet.VENUS, Planet.MARS)) 0.0 else if (position.isRetrograde) 0.1 else 0.0
        return (dignity + house + avastha + beneficAspect - maleficAspect + yogaEffect + nodal + retro).coerceIn(-4.0, 4.0)
    }

    private fun divisionalPlanetSignal(position: PlanetPosition): Double {
        val dignity = dignityWeight(VedicAstrologyUtils.getDignity(position))
        val house = occupiedHouseWeight(position.house)
        val nodal = if (position.planet in listOf(Planet.RAHU, Planet.KETU)) -0.15 else 0.0
        return (dignity + house + nodal).coerceIn(-3.0, 3.0)
    }

    private fun upcomingAntardashas(timeline: DashaCalculator.DashaTimeline, asOf: LocalDateTime): List<Antardasha> {
        val currentMd = timeline.currentMahadasha
        val currentList = currentMd?.antardashas?.filter { !it.endDate.isBefore(asOf) }.orEmpty()
        val nextMdList = timeline.mahadashas
            .dropWhile { !it.endDate.isAfter(asOf) }
            .drop(1)
            .take(1)
            .flatMap { it.antardashas }
        return currentList + nextMdList
    }

    private fun confidenceBand(
        agendas: List<HouseLordAgenda>,
        vargas: List<VargaAssessment>,
        yogas: List<Yoga>
    ): ConfidenceBand {
        val strongAgendas = agendas.count { abs(it.supportScore - it.resistanceScore) >= 0.75 }
        val corroboration = vargas.count { it.corroborates }
        return when {
            strongAgendas >= 3 && corroboration >= 2 -> ConfidenceBand.HIGH
            strongAgendas >= 2 || corroboration >= 1 || yogas.isNotEmpty() -> ConfidenceBand.MEDIUM
            else -> ConfidenceBand.LOW
        }
    }

    private fun polarityFromScore(score: Double): EvidencePolarity = when {
        score > 0.12 -> EvidencePolarity.SUPPORT
        score < -0.12 -> EvidencePolarity.OBSTRUCT
        else -> EvidencePolarity.NEUTRAL
    }

    private fun levelFromScore(score: Double): JudgmentLevel = when {
        score >= 3.0 -> JudgmentLevel.VERY_STRONG
        score >= 1.75 -> JudgmentLevel.STRONG
        score >= 0.6 -> JudgmentLevel.MODERATE
        score > -0.6 -> JudgmentLevel.MIXED
        score > -2.0 -> JudgmentLevel.STRAINED
        else -> JudgmentLevel.OBSTRUCTED
    }

    private fun resistanceLevelFromScore(score: Double): JudgmentLevel = when {
        score <= 0.65 -> JudgmentLevel.MODERATE
        score <= 1.5 -> JudgmentLevel.MIXED
        score <= 2.5 -> JudgmentLevel.STRAINED
        else -> JudgmentLevel.OBSTRUCTED
    }

    private fun levelWeight(level: DashaLevel): Double = when (level) {
        DashaLevel.MAHADASHA -> 1.0
        DashaLevel.ANTARDASHA -> 0.7
        DashaLevel.PRATYANTARDASHA -> 0.45
        DashaLevel.SOOKSHMADASHA -> 0.25
        DashaLevel.PRANADASHA -> 0.15
        DashaLevel.DEHADASHA -> 0.1
    }

    private fun dignityWeight(dignity: VedicAstrologyUtils.PlanetaryDignity): Double = when (dignity) {
        VedicAstrologyUtils.PlanetaryDignity.EXALTED -> 1.8
        VedicAstrologyUtils.PlanetaryDignity.MOOLATRIKONA -> 1.35
        VedicAstrologyUtils.PlanetaryDignity.OWN_SIGN -> 1.05
        VedicAstrologyUtils.PlanetaryDignity.FRIEND_SIGN -> 0.55
        VedicAstrologyUtils.PlanetaryDignity.NEUTRAL_SIGN -> 0.05
        VedicAstrologyUtils.PlanetaryDignity.ENEMY_SIGN -> -0.55
        VedicAstrologyUtils.PlanetaryDignity.DEBILITATED -> -1.6
    }

    private fun occupiedHouseWeight(house: Int): Double = when (house) {
        1, 5, 9, 10 -> 1.05
        4, 7 -> 0.7
        2, 11 -> 0.55
        3 -> 0.15
        6 -> -0.2
        8 -> -0.95
        12 -> -0.7
        else -> 0.0
    }

    private fun transitHouseWeight(planet: Planet, houseFromAsc: Int): Double = when (houseFromAsc) {
        1, 2, 3, 5, 9, 10, 11 -> if (planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)) 0.8 else 0.35
        4, 7 -> if (planet in listOf(Planet.SATURN, Planet.RAHU, Planet.KETU, Planet.MARS)) -0.45 else 0.2
        6 -> if (planet in listOf(Planet.MARS, Planet.SATURN)) -0.3 else 0.05
        8, 12 -> -0.8
        else -> -0.15
    }

    private fun conjunctionNodePressure(position: PlanetPosition, chart: VedicChart): Double {
        val nodes = chart.planetPositions.filter { it.planet in listOf(Planet.RAHU, Planet.KETU) }
        val hasNode = nodes.any { node -> node.planet != position.planet && abs(normalizeDegrees(node.longitude - position.longitude)) <= 8.0 }
        return if (hasNode && position.planet !in listOf(Planet.RAHU, Planet.KETU)) -0.55 else 0.0
    }

    private fun buildHouseLordAgendaSummary(
        house: Int,
        lord: Planet,
        ownedHouseSign: ZodiacSign,
        position: PlanetPosition,
        dignity: VedicAstrologyUtils.PlanetaryDignity,
        beneficSupport: Double,
        maleficPressure: Double,
        delivery: JudgmentLevel,
        language: Language
    ): String {
        val supportLine = when {
            beneficSupport > maleficPressure -> "benefic influence helps delivery"
            maleficPressure > beneficSupport -> "malefic pressure distorts or delays delivery"
            else -> "influence is mixed"
        }
        return "${lord.getLocalizedName(language)} rules house $house (${houseMeaning(house)}) through ${ownedHouseSign.getLocalizedName(language)} and sits in house ${position.house} in ${position.sign.getLocalizedName(language)}. This carries ${houseMeaning(house).lowercase()} into ${houseMeaning(position.house).lowercase()}, with ${dignity.name.lowercase().replace('_', ' ')} dignity; overall the lord delivers in a ${delivery.name.lowercase()} way because $supportLine."
    }

    private fun buildVargaSummary(config: AreaConfig, varga: DivisionalChartData, score: Double, findings: List<String>): String {
        val tone = if (score >= 0) "supports" else "complicates"
        val core = when (varga.chartType) {
            DivisionalChartType.D7_SAPTAMSA -> "children, continuity, and creative legacy"
            DivisionalChartType.D9_NAVAMSA -> "dharma, marriage, and inner maturity"
            DivisionalChartType.D10_DASAMSA -> "profession, status, and karma in action"
            DivisionalChartType.D12_DWADASAMSA -> "family ancestry and inherited patterns"
            DivisionalChartType.D16_SHODASAMSA -> "comfort, vehicles, and ease versus strain"
            DivisionalChartType.D20_VIMSAMSA -> "sadhana, faith, and spiritual discipline"
            DivisionalChartType.D24_CHATURVIMSAMSA -> "learning, study, and transmission of knowledge"
            else -> varga.chartType.description.lowercase()
        }
        val firstFinding = findings.firstOrNull() ?: "its core indicators remain mixed"
        return "${varga.chartType.shortName} $tone ${config.area.name.lowercase()} through $core; $firstFinding"
    }

    private fun relativeHouse(fromSign: ZodiacSign, toSign: ZodiacSign): Int {
        return ((toSign.number - fromSign.number + 12) % 12) + 1
    }

    private fun divisionalHouseLord(chart: DivisionalChartData, house: Int): Planet {
        val signNumber = ((chart.ascendantSign.number + house - 2) % 12) + 1
        return ZodiacSign.entries.first { it.number == signNumber }.ruler
    }

    private fun resolveZoneId(timezone: String): ZoneId {
        return TimezoneSanitizer.resolveZoneIdOrNull(timezone) ?: ZoneId.systemDefault()
    }

    private fun normalizeDegrees(value: Double): Double {
        val normalized = (value % 360.0 + 360.0) % 360.0
        return if (normalized > 180.0) normalized - 360.0 else normalized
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

    private fun areaKarakasMeaning(area: LifeArea, planet: Planet): String = when (area) {
        LifeArea.CAREER -> when (planet) {
            Planet.SATURN -> "labor, systems, and durable achievement"
            Planet.SUN -> "authority and recognition"
            Planet.MERCURY -> "craft, communication, and commerce"
            Planet.JUPITER -> "guidance, ethics, and strategic elevation"
            else -> area.getLocalizedName(Language.ENGLISH)
        }
        LifeArea.RELATIONSHIPS -> when (planet) {
            Planet.VENUS -> "bonding and attraction"
            Planet.JUPITER -> "commitment and wisdom in union"
            Planet.MOON -> "emotional receptivity"
            else -> area.getLocalizedName(Language.ENGLISH)
        }
        LifeArea.HEALTH -> when (planet) {
            Planet.SUN -> "vital force"
            Planet.MOON -> "regulation and bodily rhythm"
            Planet.MARS -> "immunity and drive"
            Planet.SATURN -> "chronic load and endurance"
            else -> area.getLocalizedName(Language.ENGLISH)
        }
        else -> planetModePhrase(planet)
    }

    /** [planetModePhrase] in Nepali. Reads as the object of "अगाडि ल्याउँछ". */
    private fun planetModePhraseNe(planet: Planet): String = when (planet) {
        Planet.SUN -> "अधिकार, दृश्यता र स्पष्ट उद्देश्य"
        Planet.MOON -> "संवेदनशीलता, हेरचाह र बनोट छुट्याउने क्षमता"
        Planet.MARS -> "निर्णायक कदम, प्राविधिक दक्षता र जोर"
        Planet.MERCURY -> "विश्लेषण, सञ्चार र परिस्थिति अनुसार चल्ने बुद्धि"
        Planet.JUPITER -> "अर्थ, मार्गदर्शन, भरोसा र विस्तार"
        Planet.VENUS -> "सामञ्जस्य, आकर्षण, सजावट र मूल्यको जतन"
        Planet.SATURN -> "अनुशासन, संरचना, धैर्य र संस्था निर्माण"
        Planet.RAHU -> "विस्तार, परदेश, नवीनता र भोक"
        Planet.KETU -> "विरक्ति, सङ्कुचन, अन्तर्मुखता र विच्छेद"
        else -> planet.getLocalizedName(Language.NEPALI)
    }

    /** [signalPhrase] in Nepali. Reads after "यो स्वामी जन्मकुण्डलीमा …". */
    private fun signalPhraseNe(score: Double): String = when {
        score >= 2.5 -> "निकै बलियो छ"
        score >= 1.0 -> "साथ दिने खालको छ"
        score > -0.75 -> "मिश्रित छ"
        score > -2.0 -> "दबाबमा छ"
        else -> "निकै अवरुद्ध छ"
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
     * The headline form of [planetModePhrase]. The long form is a glossary
     * entry — four nouns, lowercase, made to sit inside a sentence — and it
     * was being used as a card title, where it read as a fragment.
     */
    private fun planetThemeTitle(planet: Planet): String = when (planet) {
        Planet.SUN -> "Authority and purpose"
        Planet.MOON -> "Care and responsiveness"
        Planet.MARS -> "Decisive action"
        Planet.MERCURY -> "Analysis and communication"
        Planet.JUPITER -> "Meaning and guidance"
        Planet.VENUS -> "Harmony and value"
        Planet.SATURN -> "Discipline and structure"
        Planet.RAHU -> "Amplification and appetite"
        Planet.KETU -> "Detachment and release"
        else -> "Self-definition"
    }

    /** [planetThemeTitle] in Nepali. Reads after "…बाट". */
    private fun planetThemeTitleNe(planet: Planet): String = when (planet) {
        Planet.SUN -> "अधिकार र उद्देश्य"
        Planet.MOON -> "हेरचाह र संवेदनशीलता"
        Planet.MARS -> "निर्णायक कदम"
        Planet.MERCURY -> "विश्लेषण र सञ्चार"
        Planet.JUPITER -> "अर्थ र मार्गदर्शन"
        Planet.VENUS -> "सामञ्जस्य र मूल्य"
        Planet.SATURN -> "अनुशासन र संरचना"
        Planet.RAHU -> "विस्तार र भोक"
        Planet.KETU -> "विरक्ति र त्याग"
        else -> "आफ्नो परिचय"
    }

    /** [signThemeTitle] in Nepali. One word, and it takes "बाट". */
    private fun signThemeTitleNe(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "अग्रसरता"
        ZodiacSign.TAURUS -> "स्थिरता"
        ZodiacSign.GEMINI -> "जिज्ञासा"
        ZodiacSign.CANCER -> "संरक्षण"
        ZodiacSign.LEO -> "आत्म-अभिव्यक्ति"
        ZodiacSign.VIRGO -> "परिष्कार"
        ZodiacSign.SCORPIO -> "गहिराइ"
        ZodiacSign.LIBRA -> "मिलापत्र"
        ZodiacSign.SAGITTARIUS -> "अर्थको खोज"
        ZodiacSign.CAPRICORN -> "रणनीति"
        ZodiacSign.AQUARIUS -> "प्रणालीगत सोच"
        ZodiacSign.PISCES -> "संवेदनशीलता"
    }

    /** The headline form of [signStylePhrase]. One word, not a clause. */
    private fun signThemeTitle(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "initiative"
        ZodiacSign.TAURUS -> "steadiness"
        ZodiacSign.GEMINI -> "curiosity"
        ZodiacSign.CANCER -> "protection"
        ZodiacSign.LEO -> "self-expression"
        ZodiacSign.VIRGO -> "refinement"
        ZodiacSign.SCORPIO -> "depth"
        ZodiacSign.LIBRA -> "negotiation"
        ZodiacSign.SAGITTARIUS -> "meaning-seeking"
        ZodiacSign.CAPRICORN -> "strategy"
        ZodiacSign.AQUARIUS -> "systems-thinking"
        ZodiacSign.PISCES -> "sensitivity"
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

    private fun areaNarrativeDrivers(judgment: AreaJudgment, context: AnalysisContext): List<Planet> {
        val config = areaConfigs.first { it.area == judgment.area }
        return (config.karakas + config.primaryHouses.map { VedicAstrologyUtils.getHouseLord(context.chart, it) } + config.supportHouses.map { VedicAstrologyUtils.getHouseLord(context.chart, it) }).distinct()
    }

    private fun areaLordRelevance(judgment: AreaJudgment, planet: Planet): Double {
        return judgment.houseLordAgendas.filter { it.lord == planet }.sumOf { it.supportScore - it.resistanceScore }
    }
}
