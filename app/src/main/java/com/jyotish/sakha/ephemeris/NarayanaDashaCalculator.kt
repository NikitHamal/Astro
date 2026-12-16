package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.util.TimezoneSanitizer
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
2.  * Narayana Dasha Calculator
3.  *
4.  * Narayana Dasha is a sign-based dasha system based on Jaimini principles.
5.  * It progressess through signs from a reference starting sign (the stronger of 1st and 7th house).
6.  *
7.  * @author JyotishSakha
8.  */
object NarayanaDashaCalculator {

    private const val DAYS_PER_YEAR = 365.25

    private val SIGN_LORDS = listOf(
        Planet.MARS, Planet.VENUS, Planet.MERCURY, Planet.MOON,
        Planet.SUN, Planet.MERCURY, Planet.VENUS, Planet.MARS,
        Planet.JUPITER, Planet.SATURN, Planet.SATURN, Planet.JUPITER
    )

    private val SIGN_MODALITY = listOf(
        0, 1, 2, 0, 1, 2, 0, 1, 2, 0, 1, 2 // 0: Movable, 1: Fixed, 2: Dual
    )

    data class NarayanaDashaResult(
        val lagnaSign: ZodiacSign,
        val seventhSign: ZodiacSign,
        val startingSign: ZodiacSign,
        val mahadashas: List<NarayanaMahadasha>,
        val currentMahadasha: NarayanaMahadasha?,
        val currentAntardasha: NarayanaAntardasha?,
        val interpretation: NarayanaInterpretation
    )

    data class NarayanaMahadasha(
        val sign: ZodiacSign,
        val lord: Planet,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val durationYears: Int,
        val durationSource: String,
        val cycle: Int,
        val antardashas: List<NarayanaAntardasha>
    ) {
        val durationDays: Long
            get() = ChronoUnit.DAYS.between(startDate, endDate).plus(1)

        fun isActiveOn(date: LocalDate): Boolean {
            return !date.isBefore(startDate) && !date.isAfter(endDate)
        }

        fun getAntardashaOn(date: LocalDate): NarayanaAntardasha? {
            return antardashas.find { it.isActiveOn(date) }
        }

        fun getProgressPercent(asOf: LocalDate = LocalDate.now(ZoneOffset.UTC)): Double {
            if (durationDays <= 0) return 0.0
            if (asOf.isBefore(startDate)) return 0.0
            if (!asOf.isBefore(endDate)) return 100.0
            val total = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(1L)
            val elapsed = ChronoUnit.DAYS.between(startDate, asOf)
            return ((elapsed.toDouble() / total.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        }

        fun getRemainingDays(asOf: LocalDate = LocalDate.now(ZoneOffset.UTC)): Long {
            if (asOf.isAfter(endDate)) return 0
            if (asOf.isBefore(startDate)) return durationDays
            return ChronoUnit.DAYS.between(asOf, endDate).plus(1).coerceAtLeast(0)
        }
    }

    data class NarayanaAntardasha(
        val sign: ZodiacSign,
        val mahadashaSign: ZodiacSign,
        val startDate: LocalDate,
        val endDate: LocalDate,
        val durationDays: Long,
        val signLord: Planet,
        val interpretation: String,
        val firstHouseReference: ZodiacSign
    ) {
        val durationMonths: Double
            get() = durationDays / 30.4375

        fun isActiveOn(date: LocalDate): Boolean {
            return !date.isBefore(startDate) && !date.isAfter(endDate)
        }

        fun getProgressPercent(asOf: LocalDate = LocalDate.now(ZoneOffset.UTC)): Double {
            if (durationDays <= 0) return 0.0
            if (asOf.isBefore(startDate)) return 0.0
            if (!asOf.isBefore(endDate)) return 100.0
            val total = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(1L)
            val elapsed = ChronoUnit.DAYS.between(startDate, asOf)
            return ((elapsed.toDouble() / total.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        }
    }

    data class NarayanaInterpretation(
        val systemOverview: String,
        val currentPhaseAnalysis: String,
        val guidance: List<String>
    )

    private fun resolveZoneId(timezone: String): ZoneId {
        return TimezoneSanitizer.resolveZoneIdOrNull(timezone) ?: ZoneId.systemDefault()
    }

    private fun getPlanetSign(chart: VedicChart, planet: Planet): ZodiacSign? {
        return chart.planetPositions.find { it.planet == planet }?.sign
    }

    private fun getPlanetDegreeInSign(chart: VedicChart, planet: Planet): Double {
        val pos = chart.planetPositions.find { it.planet == planet } ?: return 0.0
        return pos.longitude % 30.0
    }

    private fun getAssociationCount(chart: VedicChart, planet: Planet): Int {
        val sign = getPlanetSign(chart, planet) ?: return 0
        return chart.planetPositions.filter { 
            it.planet != planet && 
            it.planet in listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN, Planet.RAHU, Planet.KETU) &&
            it.sign == sign
        }.size
    }

    private fun getDignityScore(planet: Planet, sign: ZodiacSign, degree: Double): Int {
        return when {
            AstrologicalConstants.isExalted(planet, sign) -> 5
            AstrologicalConstants.isInMoolatrikona(planet, sign, degree) -> 4
            AstrologicalConstants.isInOwnSign(planet, sign) -> 3
            AstrologicalConstants.isDebilitated(planet, sign) -> -2
            else -> {
                val signLord = sign.ruler
                val friends = AstrologicalConstants.NATURAL_FRIENDS[planet] ?: emptySet()
                val enemies = AstrologicalConstants.NATURAL_ENEMIES[planet] ?: emptySet()
                when {
                    signLord in friends -> 1
                    signLord in enemies -> -1
                    else -> 0
                }
            }
        }
    }

    private fun planetOccupiesOrAspectsSign(chart: VedicChart, planet: Planet, sign: ZodiacSign): Boolean {
        val planetSign = getPlanetSign(chart, planet) ?: return false
        if (planetSign == sign) return true
        
        // Jaimini aspects: movable aspects fixed except adjacent, dual aspects other duals
        val pMod = SIGN_MODALITY[planetSign.ordinal]
        val sMod = SIGN_MODALITY[sign.ordinal]
        return if (pMod == 2 && sMod == 2) {
            planetSign != sign
        } else if (pMod == 0 && sMod == 1) {
            val dist = ((sign.ordinal - planetSign.ordinal + 12) % 12)
            dist != 1 && dist != 11
        } else if (pMod == 1 && sMod == 0) {
            val dist = ((planetSign.ordinal - sign.ordinal + 12) % 12)
            dist != 1 && dist != 11
        } else {
            false
        }
    }

    private fun resolveNarayanaLord(sign: ZodiacSign, chart: VedicChart): Planet {
        val lordName = SIGN_LORDS[sign.ordinal]
        if (sign != ZodiacSign.SCORPIO && sign != ZodiacSign.AQUARIUS) {
            return lordName
        }

        val classical = if (sign == ZodiacSign.SCORPIO) Planet.MARS else Planet.SATURN
        val coLord = if (sign == ZodiacSign.SCORPIO) Planet.KETU else Planet.RAHU

        val classicalSign = getPlanetSign(chart, classical)
        val coLordSign = getPlanetSign(chart, coLord)

        if (classicalSign == null) return coLord
        if (coLordSign == null) return classical

        if (classicalSign == sign && coLordSign != sign) return coLord
        if (coLordSign == sign && classicalSign != sign) return classical

        val classicalAssoc = getAssociationCount(chart, classical)
        val coLordAssoc = getAssociationCount(chart, coLord)

        if (classicalAssoc != coLordAssoc) {
            return if (classicalAssoc > coLordAssoc) classical else coLord
        }

        val classicalDignity = getDignityScore(classical, classicalSign, getPlanetDegreeInSign(chart, classical))
        val coLordDignity = getDignityScore(coLord, coLordSign, getPlanetDegreeInSign(chart, coLord))

        if (classicalDignity != coLordDignity) {
            return if (classicalDignity > coLordDignity) classical else coLord
        }

        val coLordDeg = getJaiminiDegreeInSign(chart, coLord)
        val classicalDeg = getJaiminiDegreeInSign(chart, classical)
        return if (coLordDeg > classicalDeg) coLord else classical
    }

    private fun getJaiminiDegreeInSign(chart: VedicChart, planet: Planet): Double {
        val raw = getPlanetDegreeInSign(chart, planet)
        return if (planet == Planet.RAHU || planet == Planet.KETU) 30.0 - raw else raw
    }

    private fun isOddFootedSign(sign: ZodiacSign): Boolean {
        return sign.ordinal in setOf(0, 1, 2, 6, 7, 8)
    }

    private fun getNarayanaStrengthVector(sign: ZodiacSign, chart: VedicChart): List<Double> {
        val occupants = chart.planetPositions.filter { it.sign == sign }
        val occupantCount = occupants.size.toDouble()

        val lord = SIGN_LORDS[sign.ordinal]
        val aspectScore = listOf(
            if (planetOccupiesOrAspectsSign(chart, Planet.MERCURY, sign)) 1.0 else 0.0,
            if (planetOccupiesOrAspectsSign(chart, Planet.JUPITER, sign)) 1.0 else 0.0,
            if (planetOccupiesOrAspectsSign(chart, lord, sign)) 1.0 else 0.0
        ).sum()

        val dignityScores = occupants.map { getDignityScore(it.planet, sign, it.longitude % 30.0) }.sortedDescending()
        val maxDignity = dignityScores.firstOrNull()?.toDouble() ?: -99.0
        val sumDignity = dignityScores.sum().toDouble()

        val modalityRank = when (SIGN_MODALITY[sign.ordinal]) {
            2 -> 3.0 // Dual highest
            1 -> 2.0 // Fixed second
            else -> 1.0 // Movable lowest
        }

        val lordDegree = getPlanetDegreeInSign(chart, lord)
        return listOf(occupantCount, aspectScore, maxDignity, sumDignity, modalityRank, lordDegree)
    }

    private fun getStrongerNarayanaSign(signA: ZodiacSign, signB: ZodiacSign, chart: VedicChart): ZodiacSign {
        val vectorA = getNarayanaStrengthVector(signA, chart)
        val vectorB = getNarayanaStrengthVector(signB, chart)

        for (i in vectorA.indices) {
            if (vectorA[i] != vectorB[i]) {
                return if (vectorA[i] > vectorB[i]) signA else signB
            }
        }
        return signA
    }

    private fun buildRegularSignOrder(startSign: ZodiacSign, forward: Boolean): List<ZodiacSign> {
        return List(12) { index ->
            val offset = if (forward) index else -index
            val ord = ((startSign.ordinal + offset) % 12 + 12) % 12
            ZodiacSign.entries[ord]
        }
    }

    private fun buildDualNarayanaOrder(startSign: ZodiacSign, treatAsOdd: Boolean): List<ZodiacSign> {
        val groupStep = if (treatAsOdd) 3 else -3
        val innerStep = if (treatAsOdd) 4 else -4
        val sequence = mutableListOf<ZodiacSign>()

        for (group in 0 until 4) {
            val base = ((startSign.ordinal + group * groupStep) % 12 + 12) % 12
            for (offset in 0 until 3) {
                val ord = ((base + offset * innerStep) % 12 + 12) % 12
                sequence.add(ZodiacSign.entries[ord])
            }
        }
        return sequence
    }

    private fun getNarayanaOrder(startSign: ZodiacSign, chart: VedicChart): List<ZodiacSign> {
        val saturnInStart = getPlanetSign(chart, Planet.SATURN) == startSign
        val ketuInStart = getPlanetSign(chart, Planet.KETU) == startSign
        val isOddSign = ((startSign.ordinal + 1) % 2) == 1

        if (saturnInStart) {
            // Classical Jaimini exception: Saturn in starting sign forces regular forward zodiacal order
            return buildRegularSignOrder(startSign, true)
        }

        val treatAsOdd = if (ketuInStart) !isOddSign else isOddSign
        return when (SIGN_MODALITY[startSign.ordinal]) {
            0 -> buildRegularSignOrder(startSign, treatAsOdd)
            1 -> {
                val step = if (treatAsOdd) 5 else 7
                List(12) { index ->
                    val ord = (startSign.ordinal + index * step) % 12
                    ZodiacSign.entries[ord]
                }
            }
            else -> buildDualNarayanaOrder(startSign, treatAsOdd)
        }
    }

    private fun getNarayanaMahadashaDuration(sign: ZodiacSign, chart: VedicChart): Int {
        val lordName = resolveNarayanaLord(sign, chart)
        val lordSign = getPlanetSign(chart, lordName)

        if (lordSign == null) {
            return 12
        }

        // Vimshapada (odd-footed vs even-footed) counting: Ar,Ta,Ge,Li,Sc,Sg forward; Cn,Le,Vi,Cp,Aq,Pi backward
        val isOddFooted = isOddFootedSign(sign)
        var duration = if (isOddFooted) {
            (lordSign.ordinal - sign.ordinal + 12) % 12
        } else {
            (sign.ordinal - lordSign.ordinal + 12) % 12
        }

        if (duration == 0) duration = 12
        
        if (AstrologicalConstants.isExalted(lordName, lordSign)) duration += 1
        else if (AstrologicalConstants.isDebilitated(lordName, lordSign)) duration -= 1

        return duration.coerceIn(1, 12)
    }

    private fun buildNarayanaAntardashas(
        mdSign: ZodiacSign,
        mdStart: LocalDate,
        mdDuration: Int,
        chart: VedicChart
    ): List<NarayanaAntardasha> {
        val oppositeSign = ZodiacSign.entries[(mdSign.ordinal + 6) % 12]
        val strongerSign = getStrongerNarayanaSign(mdSign, oppositeSign, chart)
        val strongerLord = resolveNarayanaLord(strongerSign, chart)
        
        val firstAdSign = getPlanetSign(chart, strongerLord) ?: strongerSign
        val saturnInDashaSign = getPlanetSign(chart, Planet.SATURN) == mdSign
        val ketuInDashaSign = getPlanetSign(chart, Planet.KETU) == mdSign
        val isOddDashaSign = ((mdSign.ordinal + 1) % 2) == 1
        
        val adForward = if (saturnInDashaSign) isOddDashaSign else if (ketuInDashaSign) !isOddDashaSign else isOddDashaSign
        val adOrder = buildRegularSignOrder(firstAdSign, adForward)

        val antardashas = mutableListOf<NarayanaAntardasha>()
        val totalDays = (mdDuration * DAYS_PER_YEAR).toLong()
        var currentDate = mdStart

        for (i in 0 until 12) {
            val adSign = adOrder[i]
            val adDurationDays = if (i == 11) {
                mdStart.plusDays(totalDays - 1).let { ChronoUnit.DAYS.between(currentDate, it).plus(1) }
            } else {
                (totalDays / 12.0).toLong()
            }
            
            val adEndDate = currentDate.plusDays(adDurationDays - 1)

            antardashas.add(
                NarayanaAntardasha(
                    sign = adSign,
                    mahadashaSign = mdSign,
                    startDate = currentDate,
                    endDate = adEndDate,
                    durationDays = ChronoUnit.DAYS.between(currentDate, adEndDate).plus(1).coerceAtLeast(1L),
                    signLord = resolveNarayanaLord(adSign, chart),
                    interpretation = "Sub-period of ${adSign.displayName} in ${mdSign.displayName} Mahadasha.",
                    firstHouseReference = strongerSign
                )
            )
            currentDate = adEndDate.plusDays(1)
        }

        return antardashas
    }

    fun calculateNarayanaDasha(chart: VedicChart): NarayanaDashaResult {
        val birthDate = chart.birthData.dateTime.toLocalDate()
        val lagnaSign = ZodiacSign.fromLongitude(chart.ascendant)
        val seventhSign = ZodiacSign.entries[(lagnaSign.ordinal + 6) % 12]

        val startSign = getStrongerNarayanaSign(lagnaSign, seventhSign, chart)
        val firstCycleOrder = getNarayanaOrder(startSign, chart)
        val firstCycleDurations = mutableMapOf<ZodiacSign, Int>()

        val dashas = mutableListOf<NarayanaMahadasha>()
        var currentDate = birthDate

        // Cycle 1
        firstCycleOrder.forEach { currentSign ->
            val duration = getNarayanaMahadashaDuration(currentSign, chart)
            firstCycleDurations[currentSign] = duration

            val durationDays = (duration * DAYS_PER_YEAR).toLong()
            val endDate = currentDate.plusDays(durationDays - 1)

            dashas.add(
                NarayanaMahadasha(
                    sign = currentSign,
                    lord = resolveNarayanaLord(currentSign, chart),
                    startDate = currentDate,
                    endDate = endDate,
                    durationYears = duration,
                    durationSource = "Computed classical Narayana dasha",
                    cycle = 1,
                    antardashas = buildNarayanaAntardashas(currentSign, currentDate, duration, chart)
                )
            )
            currentDate = endDate.plusDays(1)
        }

        // Cycle 2 (if less than 100 years covered)
        val secondCycleStart = ZodiacSign.entries[(startSign.ordinal + 6) % 12]
        val secondCycleOrder = getNarayanaOrder(secondCycleStart, chart)
        val totalDaysCovered = ChronoUnit.DAYS.between(birthDate, currentDate)
        
        if (totalDaysCovered < (100 * DAYS_PER_YEAR).toLong()) {
            secondCycleOrder.forEach { currentSign ->
                val firstCycleDur = firstCycleDurations[currentSign] ?: 12
                val duration = (12 - firstCycleDur).coerceAtLeast(0)

                val durationDays = (duration * DAYS_PER_YEAR).toLong()
                val endDate = if (durationDays > 0) currentDate.plusDays(durationDays - 1) else currentDate

                dashas.add(
                    NarayanaMahadasha(
                        sign = currentSign,
                        lord = resolveNarayanaLord(currentSign, chart),
                        startDate = currentDate,
                        endDate = endDate,
                        durationYears = duration,
                        durationSource = "Second cycle complement (12 - first cycle)",
                        cycle = 2,
                        antardashas = if (duration > 0) {
                            buildNarayanaAntardashas(currentSign, currentDate, duration, chart)
                        } else {
                            emptyList()
                        }
                    )
                )
                if (durationDays > 0) {
                    currentDate = endDate.plusDays(1)
                }
            }
        }

        val today = LocalDate.now(resolveZoneId(chart.birthData.timezone))
        val currentMahadasha = dashas.find { it.isActiveOn(today) }
        val currentAntardasha = currentMahadasha?.getAntardashaOn(today)

        val interpretation = NarayanaInterpretation(
            systemOverview = "Narayana Dasha starts from ${startSign.displayName} (stronger of 1st and 7th house).",
            currentPhaseAnalysis = currentMahadasha?.let { "Currently in ${it.sign.displayName} Mahadasha (${it.durationYears} years, cycle ${it.cycle})." } ?: "No active period.",
            guidance = listOf("Strengthen the lord of ${currentMahadasha?.sign?.displayName ?: "current sign"} for blessings.")
        )

        return NarayanaDashaResult(
            lagnaSign = lagnaSign,
            seventhSign = seventhSign,
            startingSign = startSign,
            mahadashas = dashas,
            currentMahadasha = currentMahadasha,
            currentAntardasha = currentAntardasha,
            interpretation = interpretation
        )
    }
}
