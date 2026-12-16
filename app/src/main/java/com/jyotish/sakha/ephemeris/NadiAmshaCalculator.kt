package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import java.time.LocalDateTime
import kotlin.math.abs

/**
 * Nadi Amsha (D-150) Calculator.
 *
 * 30° / 150 = 0.2° = 12 arcminutes per division.
 * Counting style is chart-sign dependent:
 * - Movable signs: count forward from the sign itself
 * - Fixed signs: count backward from the end of the sign
 * - Dual signs: count forward from the middle sign of the trine sequence
 */
object NadiAmshaCalculator {

    private const val NADI_PART_DEGREES = 30.0 / 150.0

    data class NadiAmshaResult(
        val chart: VedicChart,
        val ascendantNadi: NadiPosition,
        val planetNadis: List<NadiPosition>,
        val rectificationCandidates: List<RectificationCandidate>
    )

    data class NadiPosition(
        val planet: Planet?,
        val startSign: ZodiacSign,
        val longitude: Double,
        val nadiNumber: Int,
        val nadiSign: ZodiacSign,
        val nadiLord: Planet,
        val description: String,
        val descriptionNe: String,
        val energyType: NadiEnergyType
    )

    data class RectificationCandidate(
        val timeAdjustmentMinutes: Int,
        val adjustedTime: LocalDateTime,
        val nadiNumber: Int,
        val description: String,
        val confidence: Int,
        val modelSource: String? = null,
        val eventBreakdowns: List<String> = emptyList()
    )

    enum class NadiEnergyType(val displayName: String, val displayNameNe: String) {
        MALE("Male Energy", "पुरुष ऊर्जा"),
        FEMALE("Female Energy", "स्त्री ऊर्जा")
    }

    fun calculateNadiAmsha(
        chart: VedicChart,
        ascendantResolver: ((LocalDateTime) -> Double)? = null,
        scoredCandidates: List<RectificationCandidate>? = null
    ): NadiAmshaResult {
        val ascendantNadi = calculateNadiPosition(null, chart.ascendant)
        val planetNadis = chart.planetPositions.map { calculateNadiPosition(it.planet, it.longitude) }
        val rectificationCandidates = when {
            scoredCandidates != null -> scoredCandidates
            ascendantResolver != null -> generateRectificationCandidates(chart, ascendantResolver)
            else -> generateApproximateRectificationCandidates(chart)
        }
        return NadiAmshaResult(chart, ascendantNadi, planetNadis, rectificationCandidates)
    }

    /**
     * Proposes fine-grain minute offsets around the chart's birth time where the
     * ascendant enters distinct Nadi Amsha divisions, for scoring by the life-event
     * neural rectifier rather than a static minute-distance formula.
     */
    fun proposeFineGrainCandidateOffsets(
        chart: VedicChart,
        chartCalculator: ((BirthData) -> VedicChart)? = null,
        maxCandidates: Int = 9
    ): List<Int> {
        val currentNadi = calculateNadiPosition(null, chart.ascendant)
        val offsets = mutableListOf(0)
        val seenNadis = linkedSetOf(currentNadi.nadiNumber)
        if (chartCalculator == null) {
            return listOf(0, -12, -8, -4, 4, 8, 12).take(maxCandidates)
        }
        for (minuteShift in -20..20) {
            if (minuteShift == 0) continue
            val adjustedTime = chart.birthData.dateTime.plusMinutes(minuteShift.toLong())
            val adjustedAsc = chartCalculator(chart.birthData.copy(dateTime = adjustedTime)).ascendant
            val adjustedNadi = calculateNadiPosition(null, adjustedAsc)
            if (seenNadis.add(adjustedNadi.nadiNumber)) {
                offsets += minuteShift
            }
        }
        return offsets.sortedBy { abs(it) }.take(maxCandidates)
    }

    private fun calculateNadiPosition(planet: Planet?, longitude: Double): NadiPosition {
        val normalizedLong = normalizeLongitude(longitude)
        val signIndex = (normalizedLong / 30.0).toInt().coerceIn(0, 11)
        val degreeInSign = normalizedLong % 30.0
        val sign = ZodiacSign.entries[signIndex]
        val rawSegment = (degreeInSign / NADI_PART_DEGREES).toInt().coerceIn(0, 149) + 1
        val nadiNumber = countedNadiNumber(sign, rawSegment)
        val nadiSign = mappedNadiSign(sign, nadiNumber)
        val nadiLord = nadiSign.ruler
        val energyType = if (nadiNumber % 2 != 0) NadiEnergyType.MALE else NadiEnergyType.FEMALE
        val countMode = when (sign) {
            ZodiacSign.ARIES, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.CAPRICORN -> "forward from the sign"
            ZodiacSign.TAURUS, ZodiacSign.LEO, ZodiacSign.SCORPIO, ZodiacSign.AQUARIUS -> "reverse from the end of the sign"
            else -> "from the middle trinal sign"
        }
        return NadiPosition(
            planet = planet,
            startSign = sign,
            longitude = longitude,
            nadiNumber = nadiNumber,
            nadiSign = nadiSign,
            nadiLord = nadiLord,
            description = "Nadi #$nadiNumber (${nadiSign.displayName}) from ${sign.displayName} using $countMode. ${energyType.displayName} with ${nadiLord.displayName} rulership.",
            descriptionNe = "${sign.displayName} बाट नाडी #$nadiNumber (${nadiSign.displayName})। ${energyType.displayNameNe}, अधिपति ${nadiLord.displayName}।",
            energyType = energyType
        )
    }

    private fun countedNadiNumber(sign: ZodiacSign, rawSegment: Int): Int {
        return when (sign) {
            ZodiacSign.ARIES, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.CAPRICORN -> rawSegment
            ZodiacSign.TAURUS, ZodiacSign.LEO, ZodiacSign.SCORPIO, ZodiacSign.AQUARIUS -> 151 - rawSegment
            ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES -> rawSegment
        }.coerceIn(1, 150)
    }

    private fun mappedNadiSign(sign: ZodiacSign, nadiNumber: Int): ZodiacSign {
        val startIndex = when (sign) {
            ZodiacSign.ARIES, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.CAPRICORN -> sign.ordinal
            ZodiacSign.TAURUS, ZodiacSign.LEO, ZodiacSign.SCORPIO, ZodiacSign.AQUARIUS -> sign.ordinal
            ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES -> ((sign.ordinal + 8) % 12)
        }
        val offset = (nadiNumber - 1) % 12
        return ZodiacSign.entries[(startIndex + offset) % 12]
    }

    private fun generateRectificationCandidates(
        chart: VedicChart,
        ascendantResolver: (LocalDateTime) -> Double
    ): List<RectificationCandidate> {
        val currentNadi = calculateNadiPosition(null, chart.ascendant)
        val candidates = mutableListOf<RectificationCandidate>()
        val seen = linkedSetOf<Int>()
        for (minuteShift in -20..20) {
            if (minuteShift == 0) continue
            val adjustedTime = chart.birthData.dateTime.plusMinutes(minuteShift.toLong())
            val adjustedAscendant = ascendantResolver(adjustedTime)
            val adjustedNadi = calculateNadiPosition(null, adjustedAscendant)
            if (adjustedNadi.nadiNumber == currentNadi.nadiNumber || !seen.add(adjustedNadi.nadiNumber)) continue
            val signChanged = ZodiacSign.fromLongitude(adjustedAscendant) != currentNadi.startSign
            val delta = abs(adjustedNadi.nadiNumber - currentNadi.nadiNumber)
            val confidence = (96 - (abs(minuteShift) * 3) - (delta * 0.4).toInt() - if (signChanged) 10 else 0).coerceIn(35, 97)
            candidates += RectificationCandidate(
                timeAdjustmentMinutes = minuteShift,
                adjustedTime = adjustedTime,
                nadiNumber = adjustedNadi.nadiNumber,
                description = buildString {
                    append("Shift ")
                    append(if (minuteShift > 0) "+" else "")
                    append(minuteShift)
                    append(" min → Nadi #")
                    append(adjustedNadi.nadiNumber)
                    append(" (")
                    append(adjustedNadi.nadiSign.displayName)
                    append(")")
                    if (signChanged) append(" with sign-boundary sensitivity")
                },
                confidence = confidence
            )
        }
        return candidates.sortedWith(compareByDescending<RectificationCandidate> { it.confidence }.thenBy { abs(it.timeAdjustmentMinutes) }).take(9)
    }

    private fun generateApproximateRectificationCandidates(chart: VedicChart): List<RectificationCandidate> {
        val current = calculateNadiPosition(null, chart.ascendant)
        val avgAscendantSpeedPerMin = 0.25
        val candidates = mutableListOf<RectificationCandidate>()
        val seen = linkedSetOf<Int>()
        for (offsetNadi in -5..5) {
            if (offsetNadi == 0) continue
            val estimatedMinutes = ((offsetNadi * NADI_PART_DEGREES) / avgAscendantSpeedPerMin).toInt().coerceAtLeast(-12).coerceAtMost(12)
            val targetNadi = (current.nadiNumber + offsetNadi).coerceIn(1, 150)
            if (!seen.add(targetNadi)) continue
            candidates += RectificationCandidate(
                timeAdjustmentMinutes = estimatedMinutes,
                adjustedTime = chart.birthData.dateTime.plusMinutes(estimatedMinutes.toLong()),
                nadiNumber = targetNadi,
                description = "Approximate shift to Nadi #$targetNadi using average ascendant motion.",
                confidence = (80 - abs(offsetNadi) * 8).coerceIn(38, 80)
            )
        }
        return candidates.sortedBy { abs(it.timeAdjustmentMinutes) }
    }

    private fun normalizeLongitude(value: Double): Double {
        val normalized = value % 360.0
        return if (normalized < 0) normalized + 360.0 else normalized
    }
}
