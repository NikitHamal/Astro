package com.astro.vajra.ephemeris

import com.astro.vajra.core.common.Language
import com.astro.vajra.core.common.getLocalizedName
import com.astro.vajra.core.model.Planet
import com.astro.vajra.core.model.VedicChart
import com.astro.vajra.core.model.ZodiacSign
import java.time.LocalDateTime
import kotlin.math.abs

/**
 * Nadi Amsha (D-150) Calculator
 *
 * The 150th division of a sign (30°) is 12 arc-minutes (0°12').
 * This is the finest division used for precise birth time rectification and prediction.
 *
 * Rules:
 * - Odd Signs (1, 3, 5...): Count from the start (0° to 30°)
 * - Even Signs (2, 4, 6...): Count from the end (30° to 0°) - standard Apasavya
 *
 * @author AstroVajra
 */
object NadiAmshaCalculator {

    private const val NADI_PART_DEGREES = 30.0 / 150.0 // 0.2 degrees or 12 minutes

    data class NadiAmshaResult(
        val chart: VedicChart,
        val ascendantNadi: NadiPosition,
        val planetNadis: List<NadiPosition>,
        val rectificationCandidates: List<RectificationCandidate>
    )

    data class NadiPosition(
        val planet: Planet?, // Null for Ascendant
        val startSign: ZodiacSign,
        val longitude: Double,
        val nadiNumber: Int, // 1-150
        val nadiSign: ZodiacSign,
        val nadiLord: Planet, // Ruler of the Nadi sign
        val description: String,
        val descriptionNe: String,
        val energyType: NadiEnergyType
    )

    data class RectificationCandidate(
        val timeAdjustmentMinutes: Int,
        val adjustedTime: LocalDateTime,
        val nadiNumber: Int,
        val description: String,
        val confidence: Int // 0-100
    )

    enum class NadiEnergyType(val displayName: String, val displayNameNe: String) {
        MALE("Male Energy", "पुरुष ऊर्जा"),
        FEMALE("Female Energy", "स्त्री ऊर्जा")
    }

    /**
     * Calculate comprehensive Nadi Amsha analysis
     */
    fun calculateNadiAmsha(
        chart: VedicChart,
        ascendantResolver: ((LocalDateTime) -> Double)? = null
    ): NadiAmshaResult {
        // 1. Calculate Ascendant Nadi
        val ascendantNadi = calculateNadiPosition(null, chart.ascendant)

        // 2. Calculate Planet Nadis
        val planetNadis = chart.planetPositions.map { position ->
            calculateNadiPosition(position.planet, position.longitude)
        }

        // 3. Generate rectification candidates
        val rectificationCandidates = generateRectificationCandidates(chart, ascendantResolver)

        return NadiAmshaResult(
            chart = chart,
            ascendantNadi = ascendantNadi,
            planetNadis = planetNadis,
            rectificationCandidates = rectificationCandidates
        )
    }

    /**
     * Calculate Nadi position for a given longitude
     */
    private fun calculateNadiPosition(
        planet: Planet?,
        longitude: Double
    ): NadiPosition {
        val normalizedLong = ((longitude % 360.0) + 360.0) % 360.0
        val signIndex = (normalizedLong / 30.0).toInt()
        val degreeInSign = normalizedLong % 30.0
        val sign = ZodiacSign.entries[signIndex]

        val isOddSign = (sign.number % 2 != 0)

        // Calculate Nadi number (1-150)
        // Odd signs: 1 at 0°, 150 at 30°
        // Even signs: 150 at 0°, 1 at 30° (Reverse)
        val rawSegment = (degreeInSign / NADI_PART_DEGREES).toInt() + 1
        val nadiNumber = if (isOddSign) {
            rawSegment.coerceIn(1, 150)
        } else {
            (151 - rawSegment).coerceIn(1, 150)
        }

        // D-150 sign mapping used by this engine:
        // cycle through signs from the source sign using the computed Nadi number.
        val nadiSignIndex = (signIndex + nadiNumber - 1) % 12
        val nadiSign = ZodiacSign.entries[nadiSignIndex]
        val nadiLord = nadiSign.ruler

        // Determine energy type (Alternating)
        // Often Chara (Movable) are mobile/male, Sthira (Fixed) are fixed/female?
        // Let's use simple odd/even nadi number mapping for variety
        val energyType = if (nadiNumber % 2 != 0) NadiAmshaCalculator.NadiEnergyType.MALE else NadiAmshaCalculator.NadiEnergyType.FEMALE

        return NadiPosition(
            planet = planet,
            startSign = sign,
            longitude = longitude,
            nadiNumber = nadiNumber,
            nadiSign = nadiSign,
            nadiLord = nadiLord,
            description = "Nadi #$nadiNumber (${nadiSign.displayName}, ${nadiLord.displayName})",
            descriptionNe = "नाडी #$nadiNumber (${nadiSign.getLocalizedName(Language.NEPALI)}, ${nadiLord.getLocalizedName(Language.NEPALI)})",
            energyType = energyType
        )
    }

    /**
     * Generate potential birth time rectifications based on Ascendant Nadi changes
     */
    private fun generateRectificationCandidates(
        chart: VedicChart,
        ascendantResolver: ((LocalDateTime) -> Double)? = null
    ): List<RectificationCandidate> {
        return if (ascendantResolver != null) {
            generateEphemerisRectificationCandidates(chart, ascendantResolver)
        } else {
            generateApproximateRectificationCandidates(chart)
        }
    }

    private fun generateEphemerisRectificationCandidates(
        chart: VedicChart,
        ascendantResolver: (LocalDateTime) -> Double
    ): List<RectificationCandidate> {
        val candidates = mutableListOf<RectificationCandidate>()
        val currentNadi = calculateNadiPosition(planet = null, longitude = chart.ascendant)
        val seenNadis = mutableSetOf<Int>()

        for (minuteShift in -20..20) {
            if (minuteShift == 0) continue
            val adjustedTime = chart.birthData.dateTime.plusMinutes(minuteShift.toLong())
            val adjustedAscendant = ascendantResolver(adjustedTime)
            val adjustedNadi = calculateNadiPosition(planet = null, longitude = adjustedAscendant)

            if (adjustedNadi.nadiNumber == currentNadi.nadiNumber && adjustedNadi.nadiSign == currentNadi.nadiSign) continue
            if (!seenNadis.add(adjustedNadi.nadiNumber * 100 + adjustedNadi.nadiSign.ordinal)) continue

            val signShiftBonus = if (adjustedNadi.startSign != currentNadi.startSign) -10 else 0
            val confidence = (100 - abs(minuteShift) * 3 + signShiftBonus).coerceIn(30, 98)
            val shiftPrefix = if (minuteShift > 0) "+" else ""

            candidates.add(
                RectificationCandidate(
                    timeAdjustmentMinutes = minuteShift,
                    adjustedTime = adjustedTime,
                    nadiNumber = adjustedNadi.nadiNumber,
                    description = "Shift to Nadi #${adjustedNadi.nadiNumber} (${adjustedNadi.nadiSign.displayName}) in ${adjustedNadi.startSign.displayName} [$shiftPrefix$minuteShift min]",
                    confidence = confidence
                )
            )
        }

        return candidates.sortedWith(compareBy<RectificationCandidate> { abs(it.timeAdjustmentMinutes) }.thenByDescending { it.confidence }).take(9)
    }

    private fun generateApproximateRectificationCandidates(chart: VedicChart): List<RectificationCandidate> {
        val candidates = mutableListOf<RectificationCandidate>()
        val avgAscendantSpeedPerMin = 0.25
        val seenNadis = mutableSetOf<Int>()

        for (minuteShift in -12..12) {
            if (minuteShift == 0) continue
            val adjustedTime = chart.birthData.dateTime.plusMinutes(minuteShift.toLong())
            val adjustedLongitude = ((chart.ascendant + minuteShift * avgAscendantSpeedPerMin) % 360.0 + 360.0) % 360.0
            val adjustedNadi = calculateNadiPosition(null, adjustedLongitude)
            val key = adjustedNadi.nadiNumber * 100 + adjustedNadi.nadiSign.ordinal
            if (!seenNadis.add(key)) continue

            candidates.add(
                RectificationCandidate(
                    timeAdjustmentMinutes = minuteShift,
                    adjustedTime = adjustedTime,
                    nadiNumber = adjustedNadi.nadiNumber,
                    description = "Approximate shift to Nadi #${adjustedNadi.nadiNumber} (${adjustedNadi.nadiSign.displayName}) after boundary-aware longitude drift",
                    confidence = (92 - abs(minuteShift) * 4).coerceIn(28, 92)
                )
            )
        }

        return candidates.sortedWith(compareBy<RectificationCandidate> { abs(it.timeAdjustmentMinutes) }.thenByDescending { it.confidence }).take(9)
    }
}


