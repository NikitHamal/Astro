package com.jyotish.sakha.ephemeris.ml

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.NadiAmshaCalculator
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.roundToInt

/**
 * Offline life-event birth-time rectification coordinator for Android.
 *
 * Uses deterministic read-only inputs from [SwissEphemerisEngine] and [DashaCalculator],
 * extracts the canonical 142-feature contract via [RectifierFeatureEngine], populates
 * Jupiter/Saturn transit activation by default, and scores candidates locally using
 * [RectifierModelRuntime] with zero network requests.
 */
class BirthTimeRectifier(
    private val chartCalculator: (BirthData) -> VedicChart,
    private val dashaCalculator: (VedicChart) -> List<RectifierFeatureEngine.DashaPeriodInput> = { chart ->
        RectifierFeatureEngine.fromDashaTimeline(DashaCalculator.calculateDashaTimeline(chart))
    },
    private val transitCalculator: ((LocalDate, BirthData) -> RectifierFeatureEngine.TransitInput?)? = { date, birthData ->
        val transitBirthData = birthData.copy(
            dateTime = LocalDateTime.of(date, LocalTime.NOON),
            timezone = "UTC"
        )
        RectifierFeatureEngine.transitFromVedicChart(chartCalculator(transitBirthData))
    },
    private val modelRuntime: RectifierModelRuntime? = null
) {

    constructor(
        ephemerisEngine: SwissEphemerisEngine,
        modelRuntime: RectifierModelRuntime? = null
    ) : this(
        chartCalculator = { birthData -> ephemerisEngine.calculateVedicChart(birthData) },
        modelRuntime = modelRuntime
    )

    enum class RectificationStatus {
        ESTIMATED,
        AMBIGUOUS,
        NEEDS_EVENTS
    }

    data class EventAlignmentBreakdown(
        val alignment: RectifierFeatureEngine.AlignmentResult,
        val score: Float,
        val modelSource: String,
        val featureCount: Int
    )

    data class ScoredCandidate(
        val timeAdjustmentMinutes: Int,
        val adjustedTime: LocalDateTime,
        val adjustedChart: VedicChart,
        val nadiNumber: Int,
        val score: Float,
        val confidencePercent: Int,
        val modelSource: String,
        val cuspSensitivity: RectifierFeatureEngine.CuspSensitivity,
        val eventBreakdowns: List<EventAlignmentBreakdown>,
        val explanation: String
    )

    data class RectificationResult(
        val status: RectificationStatus,
        val modelSource: String,
        val promptMessage: String?,
        val bestCandidate: ScoredCandidate?,
        val candidates: List<ScoredCandidate>
    )

    fun rectify(
        baseChart: VedicChart,
        lifeEvents: List<RectifierFeatureEngine.LifeEventInput>,
        candidateOffsetsMinutes: List<Int> = NadiAmshaCalculator.proposeFineGrainCandidateOffsets(baseChart, chartCalculator)
    ): RectificationResult {
        val validEvents = lifeEvents.filter {
            RectifierFeatureEngine.parseDateEpochMs(it.dateIso) != null
        }
        if (validEvents.isEmpty()) {
            return RectificationResult(
                status = RectificationStatus.NEEDS_EVENTS,
                modelSource = if (modelRuntime != null) RectifierModelRuntime.SOURCE_ML else RectifierModelRuntime.SOURCE_RULE,
                promptMessage = "Add at least one dated life event to run life-event birth-time rectification.",
                bestCandidate = null,
                candidates = emptyList()
            )
        }

        val transitCache = mutableMapOf<String, RectifierFeatureEngine.TransitInput?>()
        val offsets = (candidateOffsetsMinutes + 0).distinct()
        val scored = mutableListOf<ScoredCandidate>()

        for (offsetMin in offsets) {
            val adjustedTime = baseChart.birthData.dateTime.plusMinutes(offsetMin.toLong())
            val adjustedChart = if (offsetMin == 0) {
                baseChart
            } else {
                chartCalculator(baseChart.birthData.copy(dateTime = adjustedTime))
            }
            val chartInput = RectifierFeatureEngine.fromVedicChart(adjustedChart)
            val dashas = dashaCalculator(adjustedChart)
            val breakdowns = mutableListOf<EventAlignmentBreakdown>()

            for (event in validEvents) {
                val transit = transitCache.getOrPut(event.dateIso) {
                    val date = try {
                        LocalDate.parse(event.dateIso.take(10))
                    } catch (_: Exception) {
                        null
                    }
                    if (date != null && transitCalculator != null) {
                        try {
                            transitCalculator.invoke(date, baseChart.birthData)
                        } catch (_: Exception) {
                            null
                        }
                    } else {
                        null
                    }
                }
                val fallback = RectifierFeatureEngine.evaluateRuleBasedAlignment(chartInput, dashas, event, transit)
                val features = RectifierFeatureEngine.extractFeatures(chartInput, dashas, event, transit)
                val prediction = if (modelRuntime != null) {
                    modelRuntime.predictOrFallback(features, fallback.score.toFloat())
                } else {
                    RectifierModelRuntime.PredictionResult(
                        score = fallback.score.toFloat().coerceIn(0f, 1f),
                        source = RectifierModelRuntime.SOURCE_RULE
                    )
                }
                breakdowns += EventAlignmentBreakdown(
                    alignment = fallback,
                    score = prediction.score,
                    modelSource = prediction.source,
                    featureCount = features.size
                )
            }

            val weightedScore = breakdowns
                .map { it.score * (0.75f + it.alignment.significance.toFloat() * 0.25f) }
                .average()
                .toFloat()
                .coerceIn(0f, 1f)

            val cusps = RectifierFeatureEngine.getCuspDistances(chartInput)
            val nadiPos = NadiAmshaCalculator.calculateNadiAmsha(adjustedChart).ascendantNadi
            val source = if (breakdowns.any { it.modelSource == RectifierModelRuntime.SOURCE_ML }) {
                RectifierModelRuntime.SOURCE_ML
            } else {
                RectifierModelRuntime.SOURCE_RULE
            }

            val explanation = buildString {
                append("Nadi #${nadiPos.nadiNumber} (${nadiPos.nadiSign.displayName})")
                val topDetail = breakdowns.maxByOrNull { it.score }?.alignment?.details?.firstOrNull()
                if (!topDetail.isNullOrBlank()) {
                    append(" • ")
                    append(topDetail)
                }
                if (cusps.nearLagnaCusp) {
                    append(" • Near Lagna sign boundary (cusp sensitivity)")
                } else if (cusps.nearNavamshaCusp) {
                    append(" • Near Navamsha (D9) sign boundary (cusp sensitivity)")
                }
            }

            scored += ScoredCandidate(
                timeAdjustmentMinutes = offsetMin,
                adjustedTime = adjustedTime,
                adjustedChart = adjustedChart,
                nadiNumber = nadiPos.nadiNumber,
                score = weightedScore,
                confidencePercent = (weightedScore * 100f).roundToInt().coerceIn(1, 99),
                modelSource = source,
                cuspSensitivity = cusps,
                eventBreakdowns = breakdowns,
                explanation = explanation
            )
        }

        val ranked = scored.sortedWith(
            compareByDescending<ScoredCandidate> { it.score }
                .thenBy { kotlin.math.abs(it.timeAdjustmentMinutes) }
        )
        val best = ranked.firstOrNull()
        val overallSource = best?.modelSource ?: RectifierModelRuntime.SOURCE_RULE
        val status = if (best != null && best.score >= 0.42f) {
            RectificationStatus.ESTIMATED
        } else {
            RectificationStatus.AMBIGUOUS
        }

        return RectificationResult(
            status = status,
            modelSource = overallSource,
            promptMessage = null,
            bestCandidate = best,
            candidates = ranked
        )
    }
}
