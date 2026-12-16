package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyAnalysis
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.platform.EphemerisAssetSource
import swisseph.SweConst
import swisseph.SweDate
import swisseph.SwissEph
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs


object RetrogradeCombustionCalculator {

    private const val DEGREES_PER_SIGN = 30.0
    private const val TOTAL_SIGNS = 12
    private const val GRAHA_YUDDHA_ORB = 1.0
    private const val CAZIMI_ORB = 17.0 / 60.0

    private val COMBUSTION_DEGREES = mapOf(
        Planet.MOON to CombustionDegrees(12.0, 12.0),
        Planet.MARS to CombustionDegrees(17.0, 17.0),
        Planet.MERCURY to CombustionDegrees(14.0, 12.0),
        Planet.JUPITER to CombustionDegrees(11.0, 11.0),
        Planet.VENUS to CombustionDegrees(10.0, 8.0),
        Planet.SATURN to CombustionDegrees(15.0, 15.0)
    )

    private val STATIONARY_THRESHOLDS = mapOf(
        Planet.MERCURY to 0.08,
        Planet.VENUS to 0.06,
        Planet.MARS to 0.04,
        Planet.JUPITER to 0.015,
        Planet.SATURN to 0.008
    )

    private val AVERAGE_DAILY_MOTION = mapOf(
        Planet.SUN to 0.9856,
        Planet.MOON to 13.1764,
        Planet.MERCURY to 1.383,
        Planet.VENUS to 1.2,
        Planet.MARS to 0.524,
        Planet.JUPITER to 0.083,
        Planet.SATURN to 0.034,
        Planet.RAHU to -0.053,
        Planet.KETU to -0.053
    )

    private val PLANETARY_BRIGHTNESS_RANK = mapOf(
        Planet.VENUS to 6,
        Planet.JUPITER to 5,
        Planet.MARS to 4,
        Planet.MERCURY to 3,
        Planet.SATURN to 2
    )

    data class CombustionDegrees(
        val direct: Double,
        val retrograde: Double
    ) {
        fun getEffective(isRetrograde: Boolean): Double =
            if (isRetrograde) retrograde else direct
    }

    enum class RetrogradeStatus(val displayName: String, val symbol: String, val strengthMultiplier: Double) {
        DIRECT("Direct", "D", 1.0),
        RETROGRADE("Retrograde", "R", 1.25),
        STATIONARY_RETROGRADE("Stationary Retrograde", "SR", 1.75),
        STATIONARY_DIRECT("Stationary Direct", "SD", 1.75),
        ALWAYS_RETROGRADE("Perpetual Retrograde", "℞", 1.0);

        fun getLocalizedName(language: Language): String {
            val key = when (this) {
                DIRECT -> StringKeyAnalysis.RETRO_DIRECT
                RETROGRADE -> StringKeyAnalysis.RETRO_RETROGRADE
                STATIONARY_RETROGRADE -> StringKeyAnalysis.RETRO_STATIONARY_RETRO
                STATIONARY_DIRECT -> StringKeyAnalysis.RETRO_STATIONARY_DIRECT
                ALWAYS_RETROGRADE -> StringKeyAnalysis.RETRO_ALWAYS_RETROGRADE
            }
            return StringResources.get(key, language)
        }
    }

    enum class CombustionStatus(val displayName: String, val symbol: String, val strengthFactor: Double) {
        NOT_COMBUST("Not Combust", "", 1.0),
        APPROACHING("Approaching Combustion", "→☉", 0.7),
        COMBUST("Combust", "☉", 0.25),
        DEEP_COMBUST("Deep Combustion", "●☉", 0.1),
        CAZIMI("Cazimi", "♡", 1.5),
        SEPARATING("Separating", "☉→", 0.55);

        fun getLocalizedName(language: Language): String {
            val key = when (this) {
                NOT_COMBUST -> StringKeyAnalysis.COMBUST_NOT
                APPROACHING -> StringKeyAnalysis.COMBUST_APPROACHING
                COMBUST -> StringKeyAnalysis.COMBUST_COMBUST
                DEEP_COMBUST -> StringKeyAnalysis.COMBUST_DEEP
                CAZIMI -> StringKeyAnalysis.COMBUST_CAZIMI
                SEPARATING -> StringKeyAnalysis.COMBUST_SEPARATING
            }
            return StringResources.get(key, language)
        }
    }

    enum class SpeedStatus(val displayName: String, val strengthFactor: Double) {
        ATHI_SHEEGHRA("Very Fast", 1.25),
        SHEEGHRA("Fast", 1.1),
        SAMA("Normal", 1.0),
        MANDA("Slow", 0.85),
        ATHI_MANDA("Very Slow", 0.7),
        STHIRA("Stationary", 1.5),
        VAKRA("Retrograde Motion", 1.0);

        fun getLocalizedName(language: Language): String {
            val key = when (this) {
                ATHI_SHEEGHRA -> StringKeyAnalysis.SPEED_VERY_FAST
                SHEEGHRA -> StringKeyAnalysis.SPEED_FAST
                SAMA -> StringKeyAnalysis.SPEED_NORMAL
                MANDA -> StringKeyAnalysis.SPEED_SLOW
                ATHI_MANDA -> StringKeyAnalysis.SPEED_VERY_SLOW
                STHIRA -> StringKeyAnalysis.SPEED_STATIONARY
                VAKRA -> StringKeyAnalysis.SPEED_RETROGRADE_MOTION
            }
            return StringResources.get(key, language)
        }
    }

    enum class WarAdvantage(val displayName: String) {
        NORTHERN_LATITUDE("Northern Latitude"),
        BRIGHTNESS("Greater Brightness"),
        COMBINED("Both Factors"),
        INDETERMINATE("Evenly Matched");

        fun getLocalizedName(language: Language): String {
            val key = when (this) {
                NORTHERN_LATITUDE -> StringKeyAnalysis.WAR_NORTHERN_LAT
                BRIGHTNESS -> StringKeyAnalysis.WAR_BRIGHTNESS
                COMBINED -> StringKeyAnalysis.WAR_COMBINED
                INDETERMINATE -> StringKeyAnalysis.WAR_INDETERMINATE
            }
            return StringResources.get(key, language)
        }
    }

    data class PlanetCondition(
        val planet: Planet,
        val retrogradeStatus: RetrogradeStatus,
        val combustionStatus: CombustionStatus,
        val speedStatus: SpeedStatus,
        val distanceFromSun: Double?,
        val dailyMotion: Double,
        val relativeSpeed: Double,
        val isInPlanetaryWar: Boolean,
        val warData: PlanetaryWarResult?,
        val degreesInSign: Double,
        val signNumber: Int,
        val nakshatra: Int,
        val nakshatraPada: Int
    ) {
        val combinedStrengthFactor: Double
            get() {
                var factor = combustionStatus.strengthFactor
                factor *= speedStatus.strengthFactor

                when (retrogradeStatus) {
                    RetrogradeStatus.STATIONARY_RETROGRADE,
                    RetrogradeStatus.STATIONARY_DIRECT -> factor *= retrogradeStatus.strengthMultiplier
                    RetrogradeStatus.RETROGRADE -> factor *= retrogradeStatus.strengthMultiplier
                    else -> {}
                }

                if (isInPlanetaryWar) {
                    factor *= if (warData?.isWinner(planet) == true) 1.1 else 0.5
                }

                return factor.coerceIn(0.05, 2.5)
            }

        val isAfflicted: Boolean
            get() = combustionStatus in listOf(CombustionStatus.COMBUST, CombustionStatus.DEEP_COMBUST) ||
                    (isInPlanetaryWar && warData?.isLoser(planet) == true)

        val isStrong: Boolean
            get() = combustionStatus == CombustionStatus.CAZIMI ||
                    retrogradeStatus in listOf(RetrogradeStatus.STATIONARY_RETROGRADE, RetrogradeStatus.STATIONARY_DIRECT) ||
                    speedStatus == SpeedStatus.STHIRA ||
                    (isInPlanetaryWar && warData?.isWinner(planet) == true)
    }

    data class PlanetaryWarResult(
        val planet1: Planet,
        val planet2: Planet,
        val angularSeparation: Double,
        val planet1Latitude: Double?,
        val planet2Latitude: Double?,
        val winner: Planet,
        val loser: Planet,
        val winnerAdvantage: WarAdvantage,
        val intensity: Double
    ) {
        fun isWinner(planet: Planet): Boolean = planet == winner
        fun isLoser(planet: Planet): Boolean = planet == loser

        val isIntense: Boolean get() = intensity >= 0.7
    }

    data class RetrogradePeriod(
        val planet: Planet,
        val startDate: LocalDate,
        val stationRetroDate: LocalDate,
        val stationDirectDate: LocalDate,
        val endDate: LocalDate,
        val entryLongitude: Double,
        val stationRetroLongitude: Double,
        val stationDirectLongitude: Double,
        val exitLongitude: Double,
        val durationDays: Long,
        val signsCovered: List<Int>,
        val degreesTraversed: Double
    )

    data class CombustionPeriod(
        val planet: Planet,
        val enterDate: LocalDate,
        val peakDate: LocalDate,
        val exitDate: LocalDate,
        val minimumSeparation: Double,
        val peakStatus: CombustionStatus,
        val durationDays: Long,
        val wasRetrogradeDuring: Boolean,
        val entrySign: Int,
        val exitSign: Int
    )

    data class PlanetaryConditionAnalysis(
        val analysisDateTime: LocalDateTime,
        val planetConditions: Map<Planet, PlanetCondition>,
        val retrogradePlanets: List<Planet>,
        val combustPlanets: List<Planet>,
        val stationaryPlanets: List<Planet>,
        val planetaryWars: List<PlanetaryWarResult>,
        val strongestPlanet: Planet?,
        val weakestPlanet: Planet?,
        val overallMaleficPressure: Double
    ) {
        fun getCondition(planet: Planet): PlanetCondition? = planetConditions[planet]
        fun isRetrograde(planet: Planet): Boolean = retrogradePlanets.contains(planet)
        fun isCombust(planet: Planet): Boolean = combustPlanets.contains(planet)
        fun isStationary(planet: Planet): Boolean = stationaryPlanets.contains(planet)
    }

    fun analyzePlanetaryConditions(chart: VedicChart): PlanetaryConditionAnalysis {
        val conditions = mutableMapOf<Planet, PlanetCondition>()
        val sunPosition = chart.planetPositions.find { it.planet == Planet.SUN }

        for (position in chart.planetPositions) {
            val condition = analyzeIndividualPlanet(position, sunPosition)
            conditions[position.planet] = condition
        }

        val planetaryWars = detectPlanetaryWars(chart.planetPositions)

        val finalConditions = conditions.mapValues { (planet, condition) ->
            val warInvolvement = planetaryWars.find { it.planet1 == planet || it.planet2 == planet }
            if (warInvolvement != null) {
                condition.copy(isInPlanetaryWar = true, warData = warInvolvement)
            } else {
                condition
            }
        }

        val rankedPlanets = finalConditions.values
            .filter { it.planet !in listOf(Planet.RAHU, Planet.KETU) }
            .filter { AstrologicalConstants.canPlanetParticipateInClassicalRules(it.planet) }
            .sortedByDescending { it.combinedStrengthFactor }

        val maleficPressure = calculateMaleficPressure(finalConditions.values.toList())

        return PlanetaryConditionAnalysis(
            analysisDateTime = chart.birthData.dateTime,
            planetConditions = finalConditions,
            retrogradePlanets = finalConditions.values
                .filter { it.retrogradeStatus in listOf(RetrogradeStatus.RETROGRADE, RetrogradeStatus.STATIONARY_RETROGRADE) }
                .map { it.planet },
            combustPlanets = finalConditions.values
                .filter { it.combustionStatus in listOf(CombustionStatus.COMBUST, CombustionStatus.DEEP_COMBUST) }
                .map { it.planet },
            stationaryPlanets = finalConditions.values
                .filter { it.retrogradeStatus in listOf(RetrogradeStatus.STATIONARY_RETROGRADE, RetrogradeStatus.STATIONARY_DIRECT) }
                .map { it.planet },
            planetaryWars = planetaryWars,
            strongestPlanet = rankedPlanets.firstOrNull()?.planet,
            weakestPlanet = rankedPlanets.lastOrNull()?.planet,
            overallMaleficPressure = maleficPressure
        )
    }

    private fun analyzeIndividualPlanet(
        position: PlanetPosition,
        sunPosition: PlanetPosition?
    ): PlanetCondition {
        val retrogradeStatus = determineRetrogradeStatus(position)
        val speedStatus = determineSpeedStatus(position)

        val distanceFromSun = if (sunPosition != null && position.planet != Planet.SUN) {
            calculateAngularDistance(position.longitude, sunPosition.longitude)
        } else null

        val combustionStatus = if (distanceFromSun != null) {
            determineCombustionStatus(
                planet = position.planet,
                distance = distanceFromSun,
                isRetrograde = position.isRetrograde,
                planetSpeed = position.speed,
                sunSpeed = sunPosition?.speed ?: 0.9856
            )
        } else {
            CombustionStatus.NOT_COMBUST
        }

        val signNumber = getSignNumber(position.longitude)
        val degreesInSign = position.longitude % DEGREES_PER_SIGN
        val nakshatra = getNakshatraNumber(position.longitude)
        val nakshatraPada = getNakshatraPada(position.longitude)
        val relativeSpeed = calculateRelativeSpeed(position)

        return PlanetCondition(
            planet = position.planet,
            retrogradeStatus = retrogradeStatus,
            combustionStatus = combustionStatus,
            speedStatus = speedStatus,
            distanceFromSun = distanceFromSun,
            dailyMotion = position.speed,
            relativeSpeed = relativeSpeed,
            isInPlanetaryWar = false,
            warData = null,
            degreesInSign = degreesInSign,
            signNumber = signNumber,
            nakshatra = nakshatra,
            nakshatraPada = nakshatraPada
        )
    }

    private fun determineRetrogradeStatus(position: PlanetPosition): RetrogradeStatus {
        when (position.planet) {
            Planet.SUN, Planet.MOON -> return RetrogradeStatus.DIRECT
            Planet.RAHU, Planet.KETU -> return RetrogradeStatus.ALWAYS_RETROGRADE
            else -> {}
        }

        val threshold = STATIONARY_THRESHOLDS[position.planet] ?: 0.05
        val absSpeed = abs(position.speed)

        return when {
            absSpeed <= threshold && position.speed <= 0 -> RetrogradeStatus.STATIONARY_RETROGRADE
            absSpeed <= threshold && position.speed > 0 -> RetrogradeStatus.STATIONARY_DIRECT
            position.speed < 0 || position.isRetrograde -> RetrogradeStatus.RETROGRADE
            else -> RetrogradeStatus.DIRECT
        }
    }

    private fun determineSpeedStatus(position: PlanetPosition): SpeedStatus {
        when (position.planet) {
            Planet.SUN, Planet.MOON -> return SpeedStatus.SAMA
            Planet.RAHU, Planet.KETU -> return SpeedStatus.SAMA
            else -> {}
        }

        val avgMotion = AVERAGE_DAILY_MOTION[position.planet] ?: return SpeedStatus.SAMA
        val threshold = STATIONARY_THRESHOLDS[position.planet] ?: 0.05
        val absSpeed = abs(position.speed)

        if (absSpeed <= threshold) {
            return SpeedStatus.STHIRA
        }

        if (position.speed < 0) {
            return SpeedStatus.VAKRA
        }

        val ratio = absSpeed / abs(avgMotion)

        return when {
            ratio >= 1.25 -> SpeedStatus.ATHI_SHEEGHRA
            ratio >= 1.08 -> SpeedStatus.SHEEGHRA
            ratio >= 0.92 -> SpeedStatus.SAMA
            ratio >= 0.75 -> SpeedStatus.MANDA
            else -> SpeedStatus.ATHI_MANDA
        }
    }

    private fun calculateRelativeSpeed(position: PlanetPosition): Double {
        val avgMotion = AVERAGE_DAILY_MOTION[position.planet] ?: return 1.0
        return if (avgMotion != 0.0) position.speed / avgMotion else 1.0
    }

    private fun determineCombustionStatus(
        planet: Planet,
        distance: Double,
        isRetrograde: Boolean,
        planetSpeed: Double,
        sunSpeed: Double
    ): CombustionStatus {
        if (planet in listOf(Planet.RAHU, Planet.KETU) || AstrologicalConstants.isOuterPlanet(planet)) {
            return CombustionStatus.NOT_COMBUST
        }

        val combustionDegrees = COMBUSTION_DEGREES[planet] ?: return CombustionStatus.NOT_COMBUST
        val effectiveOrb = combustionDegrees.getEffective(isRetrograde)

        if (distance <= CAZIMI_ORB) {
            return CombustionStatus.CAZIMI
        }

        val halfOrb = effectiveOrb / 2.0
        val outerOrb = effectiveOrb * 1.4

        val isApproaching = (planetSpeed - sunSpeed) > 0 && distance > CAZIMI_ORB

        return when {
            distance <= halfOrb -> CombustionStatus.DEEP_COMBUST
            distance <= effectiveOrb -> CombustionStatus.COMBUST
            distance <= outerOrb && isApproaching -> CombustionStatus.APPROACHING
            distance <= outerOrb && !isApproaching -> CombustionStatus.SEPARATING
            else -> CombustionStatus.NOT_COMBUST
        }
    }

    private fun detectPlanetaryWars(positions: List<PlanetPosition>): List<PlanetaryWarResult> {
        val wars = mutableListOf<PlanetaryWarResult>()

        val warCapable = positions.filter {
            it.planet in listOf(Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        }

        for (i in warCapable.indices) {
            for (j in i + 1 until warCapable.size) {
                val p1 = warCapable[i]
                val p2 = warCapable[j]

                val separation = calculateAngularDistance(p1.longitude, p2.longitude)

                if (separation <= GRAHA_YUDDHA_ORB) {
                    val warResult = resolveWarOutcome(p1, p2, separation)
                    wars.add(warResult)
                }
            }
        }

        return wars
    }

    private fun resolveWarOutcome(
        pos1: PlanetPosition,
        pos2: PlanetPosition,
        separation: Double
    ): PlanetaryWarResult {
        val lat1 = pos1.latitude ?: 0.0
        val lat2 = pos2.latitude ?: 0.0

        val hasValidLatitudes = pos1.latitude != null && pos2.latitude != null
        val latitudeDifference = abs(lat1 - lat2)

        val brightness1 = PLANETARY_BRIGHTNESS_RANK[pos1.planet] ?: 0
        val brightness2 = PLANETARY_BRIGHTNESS_RANK[pos2.planet] ?: 0

        val winner: Planet
        val advantage: WarAdvantage

        when {
            hasValidLatitudes && latitudeDifference > 0.05 -> {
                val northernPlanet = if (lat1 > lat2) pos1.planet else pos2.planet
                val brighterWins = (lat1 > lat2) == (brightness1 > brightness2)

                winner = northernPlanet
                advantage = if (brighterWins && brightness1 != brightness2) {
                    WarAdvantage.COMBINED
                } else {
                    WarAdvantage.NORTHERN_LATITUDE
                }
            }
            brightness1 != brightness2 -> {
                winner = if (brightness1 > brightness2) pos1.planet else pos2.planet
                advantage = WarAdvantage.BRIGHTNESS
            }
            else -> {
                winner = if (pos1.longitude > pos2.longitude) pos1.planet else pos2.planet
                advantage = WarAdvantage.INDETERMINATE
            }
        }

        val loser = if (winner == pos1.planet) pos2.planet else pos1.planet
        val intensity = (1.0 - separation / GRAHA_YUDDHA_ORB).coerceIn(0.0, 1.0)

        return PlanetaryWarResult(
            planet1 = pos1.planet,
            planet2 = pos2.planet,
            angularSeparation = separation,
            planet1Latitude = pos1.latitude,
            planet2Latitude = pos2.latitude,
            winner = winner,
            loser = loser,
            winnerAdvantage = advantage,
            intensity = intensity
        )
    }

    private fun calculateMaleficPressure(conditions: List<PlanetCondition>): Double {
        var pressure = 0.0

        for (condition in conditions) {
            when (condition.combustionStatus) {
                CombustionStatus.DEEP_COMBUST -> pressure += 0.25
                CombustionStatus.COMBUST -> pressure += 0.15
                else -> {}
            }

            if (condition.isInPlanetaryWar && condition.warData?.isLoser(condition.planet) == true) {
                pressure += 0.2
            }

            if (condition.speedStatus in listOf(SpeedStatus.MANDA, SpeedStatus.ATHI_MANDA)) {
                pressure += 0.05
            }
        }

        return pressure.coerceIn(0.0, 1.0)
    }

    /**
     * Calculate angular distance using centralized utility.
     */
    private fun calculateAngularDistance(long1: Double, long2: Double): Double =
        VedicAstrologyUtils.angularDistance(long1, long2)

    /**
     * Normalize angle using centralized utility.
     */
    private fun normalizeAngle(angle: Double): Double = VedicAstrologyUtils.normalizeAngle(angle)

    private fun getSignNumber(longitude: Double): Int {
        return ((normalizeAngle(longitude) / DEGREES_PER_SIGN).toInt() % TOTAL_SIGNS) + 1
    }

    private fun getNakshatraNumber(longitude: Double): Int {
        return ((normalizeAngle(longitude) / (360.0 / 27.0)).toInt() % 27) + 1
    }

    private fun getNakshatraPada(longitude: Double): Int {
        val nakshatraSpan = 360.0 / 27.0
        val positionInNakshatra = normalizeAngle(longitude) % nakshatraSpan
        return ((positionInNakshatra / (nakshatraSpan / 4.0)).toInt() % 4) + 1
    }

    fun getRetrogradeInterpretation(planet: Planet, status: RetrogradeStatus): String {
        if (status == RetrogradeStatus.DIRECT) {
            return "${planet.displayName} is moving forward, so what it governs shows up plainly and on the outside."
        }

        if (status == RetrogradeStatus.ALWAYS_RETROGRADE) {
            return "${planet.displayName} is always retrograde. It never works outwardly in the way the visible planets do."
        }

        val interpretation = when (planet) {
            Planet.MERCURY -> "Your thinking and your dealings turn inward. This is a period for going back over things rather than starting them: read the contract again, finish the half-written thing, expect travel to need a second plan."
            Planet.VENUS -> "You end up re-examining what you actually value and who you actually want. Old attachments resurface, often with something unfinished attached. A poor time to commit or to buy something expensive to feel better."
            Planet.MARS -> "The drive turns inward, which is uncomfortable. Old conflicts come back wanting an answer, and pushing straight at anything meets resistance. Patience does more here than force."
            Planet.JUPITER -> "Outward growth pauses and inward growth speeds up. You revisit what you believe, and some of it does not survive the review. That is the point."
            Planet.SATURN -> "What you left unfinished comes back. Responsibilities you set down ask to be picked up, and nobody imposes the structure for you this time."
            else -> "Retrograde turns this inward and makes it stronger, not weaker."
        }

        val stationaryAddition = when (status) {
            RetrogradeStatus.STATIONARY_RETROGRADE -> " It is standing still before turning back, which concentrates everything it means onto one degree."
            RetrogradeStatus.STATIONARY_DIRECT -> " It is standing still before moving forward again. This is the turn, and decisions made here tend to hold."
            else -> ""
        }

        return interpretation + stationaryAddition
    }

    fun getCombustionInterpretation(planet: Planet, status: CombustionStatus): String {
        return when (status) {
            CombustionStatus.CAZIMI -> {
                "${planet.displayName} sits exactly in the heart of the Sun. This is the rare case where closeness strengthens rather than burns: what this planet governs is unusually favoured in your chart."
            }
            CombustionStatus.DEEP_COMBUST -> {
                val meaning = getBaseCombustionMeaning(planet)
                "$meaning It is deeply burnt, so this part of your life delivers far less than the chart otherwise promises. It needs deliberate attention rather than hope."
            }
            CombustionStatus.COMBUST -> {
                val meaning = getBaseCombustionMeaning(planet)
                "$meaning The Sun overpowers it, so it works, but quietly and at reduced strength."
            }
            CombustionStatus.APPROACHING -> {
                "${planet.displayName} is moving into the Sun. What it governs starts to dim, and those matters move inward for a while."
            }
            CombustionStatus.SEPARATING -> {
                "${planet.displayName} is pulling away from the Sun. Strength comes back gradually, and what it governs becomes visible again."
            }
            CombustionStatus.NOT_COMBUST -> {
                "${planet.displayName} is clear of the Sun and free to work at full strength."
            }
        }
    }

    private fun getBaseCombustionMeaning(planet: Planet): String {
        return when (planet) {
            Planet.MOON -> "Your emotional footing is unsteady and peace of mind is harder to come by. Things with your mother can be difficult. Clarity arrives from the inside, not from anyone reassuring you."
            Planet.MARS -> "Nerve and physical energy are suppressed, and anger tends to smoulder rather than clear. The force is there; it has nowhere obvious to go."
            Planet.MERCURY -> "Clear thinking and clear speech are harder than usual, and deals suffer for it. Choose words carefully — the analysis is happening inside and is not reaching anyone."
            Planet.JUPITER -> "Luck and guidance thin out. Teachers feel distant or unhelpful, and whatever faith you end up with, you will have worked out yourself."
            Planet.VENUS -> "Relationships, creative work and comfort all get tested. Self-worth is being reassessed from the inside, which is uncomfortable and usually necessary."
            Planet.SATURN -> "Structure and discipline are harder to hold, and the lesson gets heavier at exactly the moment your tools feel weakest. Patience is the whole strategy."
            else -> "What this planet governs is temporarily hidden by the Sun."
        }
    }

    fun getPlanetaryWarInterpretation(war: PlanetaryWarResult): String {
        val winner = war.winner.displayName
        val loser = war.loser.displayName

        val intensityDesc = when {
            war.intensity >= 0.8 -> "extremely close and intense"
            war.intensity >= 0.5 -> "significant"
            else -> "notable but moderate"
        }

        val advantageDesc = when (war.winnerAdvantage) {
            WarAdvantage.NORTHERN_LATITUDE -> "by virtue of higher northern celestial latitude"
            WarAdvantage.BRIGHTNESS -> "through greater natural luminosity"
            WarAdvantage.COMBINED -> "with advantages in both celestial position and brightness"
            WarAdvantage.INDETERMINATE -> "though the contest remains finely balanced"
        }

        return buildString {
            append("Graha Yuddha (Planetary War): $winner versus $loser.\n")
            append("Separation: ${String.format("%.3f", war.angularSeparation)}° - $intensityDesc combat.\n")
            append("$winner prevails $advantageDesc.\n\n")
            append("$loser's significations face obstruction and may manifest with difficulty, delay, or distortion. ")
            append("$winner gains dominance but absorbs martial qualities during this period, ")
            append("potentially expressing its significations more aggressively or forcefully.")
        }
    }

    fun getSpeedInterpretation(planet: Planet, status: SpeedStatus): String {
        return when (status) {
            SpeedStatus.ATHI_SHEEGHRA -> "${planet.displayName} is moving very fast. What it brings arrives quickly and leaves quickly."
            SpeedStatus.SHEEGHRA -> "${planet.displayName} is moving fast. Its results come readily and carry momentum."
            SpeedStatus.SAMA -> "${planet.displayName} is at normal speed. What it governs unfolds in the time you would expect."
            SpeedStatus.MANDA -> "${planet.displayName} is moving slowly. Its results take longer and tend to last longer."
            SpeedStatus.ATHI_MANDA -> "${planet.displayName} is barely moving. Expect real delay in whatever it governs."
            SpeedStatus.STHIRA -> "${planet.displayName} is standing still. Everything it means is concentrated on one degree, and what happens there tends to stay."
            SpeedStatus.VAKRA -> "${planet.displayName} is retrograde. Whatever it governs turns inward, and gets reviewed rather than advanced."
        }
    }
}

class RetrogradeEphemerisCalculator(assetSource: EphemerisAssetSource) : AutoCloseable {

    private val swissEph: SwissEph
    private val ephePath: String

    init {
        ephePath = assetSource.getEphemerisDirectory().absolutePath
        swissEph = SwissEph()
        swissEph.swe_set_ephe_path(ephePath)
        swissEph.swe_set_sid_mode(SweConst.SE_SIDM_LAHIRI, 0.0, 0.0)
    }

    fun findNextRetrogradePeriod(
        planet: Planet,
        fromDate: LocalDate,
        maxSearchDays: Int = 800
    ): RetrogradeCombustionCalculator.RetrogradePeriod? {
        if (planet in listOf(Planet.SUN, Planet.MOON, Planet.RAHU, Planet.KETU)) {
            return null
        }

        val xx = DoubleArray(6)
        val serr = StringBuffer()
        val endLimit = fromDate.plusDays(maxSearchDays.toLong())
        val coarseStep = when (planet) {
            Planet.MERCURY -> 4L
            Planet.VENUS -> 6L
            else -> 10L
        }

        var currentDate = fromDate
        var (_, previousSpeed) = getLongitudeAndSpeed(planet, toJulianDay(currentDate), xx, serr)
        var retroStart: LocalDate? = null
        var retroStartLong: Double? = null
        var stationRetro: LocalDate? = null
        var stationRetroLong: Double? = null
        val signsCovered = mutableSetOf<Int>()

        while (currentDate.isBefore(endLimit)) {
            val (longitude, speed) = getLongitudeAndSpeed(planet, toJulianDay(currentDate), xx, serr)

            if (previousSpeed >= 0 && speed < 0) {
                // If we jumped over the exact start day with coarse stepping, rewind to find exact day
                if (currentDate.isAfter(fromDate) && retroStart == null) {
                    val prevDay = currentDate.minusDays(1)
                    val (_, prevDaySpeed) = getLongitudeAndSpeed(planet, toJulianDay(prevDay), xx, serr)
                    if (prevDaySpeed < 0) {
                        var exactDay = prevDay
                        while (exactDay.isAfter(fromDate)) {
                            val earlier = exactDay.minusDays(1)
                            val (_, earlierSpeed) = getLongitudeAndSpeed(planet, toJulianDay(earlier), xx, serr)
                            if (earlierSpeed >= 0) break
                            exactDay = earlier
                        }
                        val (exactLon, exactSpd) = getLongitudeAndSpeed(planet, toJulianDay(exactDay), xx, serr)
                        currentDate = exactDay
                        stationRetro = refineStationDate(planet, exactDay.minusDays(3), exactDay.plusDays(2), xx, serr)
                        stationRetroLong = getLongitudeAndSpeed(planet, toJulianDay(stationRetro ?: exactDay), xx, serr).first
                        retroStart = exactDay
                        retroStartLong = exactLon
                        signsCovered.clear()
                        signsCovered.add(getSign(exactLon))
                        previousSpeed = exactSpd
                        currentDate = currentDate.plusDays(1)
                        continue
                    }
                }
                stationRetro = refineStationDate(planet, currentDate.minusDays(3), currentDate.plusDays(2), xx, serr)
                stationRetroLong = getLongitudeAndSpeed(planet, toJulianDay(stationRetro ?: currentDate), xx, serr).first
                retroStart = currentDate
                retroStartLong = longitude
                signsCovered.clear()
                signsCovered.add(getSign(longitude))
            }

            if (retroStart != null) {
                signsCovered.add(getSign(longitude))
            }

            if (previousSpeed < 0 && speed >= 0 && retroStart != null) {
                // Rewind if coarse stepping jumped past exact direct station day
                var exactEnd = currentDate
                var exactEndLon = longitude
                while (exactEnd.isAfter(retroStart)) {
                    val earlier = exactEnd.minusDays(1)
                    val (earlierLon, earlierSpeed) = getLongitudeAndSpeed(planet, toJulianDay(earlier), xx, serr)
                    if (earlierSpeed < 0) break
                    exactEnd = earlier
                    exactEndLon = earlierLon
                }
                val stationDirect = refineStationDate(planet, exactEnd.minusDays(3), exactEnd.plusDays(2), xx, serr)
                val stationDirectLong = getLongitudeAndSpeed(planet, toJulianDay(stationDirect ?: exactEnd), xx, serr).first

                val startLong = stationRetroLong ?: retroStartLong!!
                val endLong = stationDirectLong
                val traversed = if (startLong > endLong) startLong - endLong else 360.0 - endLong + startLong

                return RetrogradeCombustionCalculator.RetrogradePeriod(
                    planet = planet,
                    startDate = retroStart!!,
                    stationRetroDate = stationRetro ?: retroStart!!,
                    stationDirectDate = stationDirect ?: exactEnd,
                    endDate = exactEnd,
                    entryLongitude = retroStartLong!!,
                    stationRetroLongitude = stationRetroLong ?: retroStartLong!!,
                    stationDirectLongitude = stationDirectLong,
                    exitLongitude = exactEndLon,
                    durationDays = ChronoUnit.DAYS.between(retroStart, exactEnd),
                    signsCovered = signsCovered.sorted(),
                    degreesTraversed = traversed
                )
            }

            previousSpeed = speed
            val step = if (retroStart == null && speed > 0.15) coarseStep
            else if (retroStart != null && speed < -0.15) coarseStep
            else 1L
            currentDate = currentDate.plusDays(step)
        }

        return null
    }

    fun findAllRetrogradePeriods(
        planet: Planet,
        fromDate: LocalDate,
        toDate: LocalDate
    ): List<RetrogradeCombustionCalculator.RetrogradePeriod> {
        val periods = mutableListOf<RetrogradeCombustionCalculator.RetrogradePeriod>()
        var searchFrom = fromDate

        while (searchFrom.isBefore(toDate)) {
            val period = findNextRetrogradePeriod(planet, searchFrom, ChronoUnit.DAYS.between(searchFrom, toDate).toInt())
            if (period != null && period.endDate.isBefore(toDate)) {
                periods.add(period)
                searchFrom = period.endDate.plusDays(1)
            } else {
                break
            }
        }

        return periods
    }

    fun findNextCombustionPeriod(
        planet: Planet,
        fromDate: LocalDate,
        maxSearchDays: Int = 450
    ): RetrogradeCombustionCalculator.CombustionPeriod? {
        if (planet == Planet.SUN || planet in listOf(Planet.RAHU, Planet.KETU) || AstrologicalConstants.isOuterPlanet(planet)) {
            return null
        }

        val xx = DoubleArray(6)
        val serr = StringBuffer()
        val combustOrb = getCombustOrb(planet)
        val searchOrb = combustOrb * 1.5
        val endLimit = fromDate.plusDays(maxSearchDays.toLong())

        var currentDate = fromDate
        var enterDate: LocalDate? = null
        var enterSign: Int? = null
        var peakDate: LocalDate? = null
        var minDistance = Double.MAX_VALUE
        var wasRetro = false

        while (currentDate.isBefore(endLimit)) {
            val jd = toJulianDay(currentDate)
            val (planetLong, planetSpeed) = getLongitudeAndSpeed(planet, jd, xx, serr)
            val (sunLong, _) = getLongitudeAndSpeed(Planet.SUN, jd, xx, serr)
            val distance = angularDistance(planetLong, sunLong)
            val isRetro = planetSpeed < 0

            // Coarse-step safely when well outside the combustion orb (max relative motion < 2.3 deg/day)
            if (enterDate == null && distance > searchOrb + 15.0) {
                val safeDays = ((distance - searchOrb - 5.0) / 2.5).toLong().coerceIn(2L, 12L)
                currentDate = currentDate.plusDays(safeDays)
                continue
            }

            if (enterDate == null && distance <= searchOrb) {
                enterDate = currentDate
                enterSign = getSign(planetLong)
            }

            if (enterDate != null) {
                wasRetro = wasRetro || isRetro
                if (distance < minDistance) {
                    minDistance = distance
                    peakDate = currentDate
                }
            }

            if (enterDate != null && distance > searchOrb && peakDate != null) {
                val exitSign = getSign(planetLong)

                val peakStatus = when {
                    minDistance <= 17.0 / 60.0 -> RetrogradeCombustionCalculator.CombustionStatus.CAZIMI
                    minDistance <= combustOrb / 2.0 -> RetrogradeCombustionCalculator.CombustionStatus.DEEP_COMBUST
                    minDistance <= combustOrb -> RetrogradeCombustionCalculator.CombustionStatus.COMBUST
                    else -> RetrogradeCombustionCalculator.CombustionStatus.APPROACHING
                }

                return RetrogradeCombustionCalculator.CombustionPeriod(
                    planet = planet,
                    enterDate = enterDate!!,
                    peakDate = peakDate!!,
                    exitDate = currentDate,
                    minimumSeparation = minDistance,
                    peakStatus = peakStatus,
                    durationDays = ChronoUnit.DAYS.between(enterDate, currentDate),
                    wasRetrogradeDuring = wasRetro,
                    entrySign = enterSign!!,
                    exitSign = exitSign
                )
            }

            currentDate = currentDate.plusDays(1)
        }

        return null
    }

    private fun refineStationDate(
        planet: Planet,
        start: LocalDate,
        end: LocalDate,
        xx: DoubleArray,
        serr: StringBuffer
    ): LocalDate {
        // Binary search on speed sign change (3 calls instead of 21 daily + discarded hourly calls)
        val totalDays = ChronoUnit.DAYS.between(start, end).toInt().coerceAtLeast(0)
        if (totalDays == 0) return start
        val startSign = getLongitudeAndSpeed(planet, toJulianDay(start), xx, serr).second >= 0
        var lo = 0
        var hi = totalDays
        while (lo + 1 < hi) {
            val mid = (lo + hi) / 2
            val midSign = getLongitudeAndSpeed(planet, toJulianDay(start.plusDays(mid.toLong())), xx, serr).second >= 0
            if (midSign == startSign) lo = mid else hi = mid
        }
        val loSpd = abs(getLongitudeAndSpeed(planet, toJulianDay(start.plusDays(lo.toLong())), xx, serr).second)
        val hiSpd = abs(getLongitudeAndSpeed(planet, toJulianDay(start.plusDays(hi.toLong())), xx, serr).second)
        return if (loSpd <= hiSpd) start.plusDays(lo.toLong()) else start.plusDays(hi.toLong())
    }

    private fun getLongitudeAndSpeed(
        planet: Planet,
        jd: Double,
        xx: DoubleArray,
        serr: StringBuffer
    ): Pair<Double, Double> {
        serr.setLength(0)
        val rc = swissEph.swe_calc_ut(
            jd,
            planet.swissEphId,
            SweConst.SEFLG_SWIEPH or SweConst.SEFLG_SIDEREAL or SweConst.SEFLG_SPEED,
            xx,
            serr
        )
        if (rc < 0) {
            throw IllegalStateException("Swiss Ephemeris swe_calc_ut failed for ${planet.name} jd=$jd: $serr")
        }
        val lon = ((xx[0] % 360.0) + 360.0) % 360.0
        return lon to xx[3]
    }

    private fun getSign(longitude: Double): Int {
        return ((longitude / 30.0).toInt() % 12) + 1
    }

    private fun getCombustOrb(planet: Planet): Double {
        return when (planet) {
            Planet.MOON -> 12.0
            Planet.MARS -> 17.0
            Planet.MERCURY -> 14.0
            Planet.JUPITER -> 11.0
            Planet.VENUS -> 10.0
            Planet.SATURN -> 15.0
            else -> 12.0
        }
    }

    private fun angularDistance(l1: Double, l2: Double): Double {
        val diff = abs(l1 - l2)
        return if (diff > 180.0) 360.0 - diff else diff
    }

    private fun toJulianDay(date: LocalDate): Double {
        return SweDate(date.year, date.monthValue, date.dayOfMonth, 12.0, SweDate.SE_GREG_CAL).julDay
    }

    override fun close() {
        swissEph.swe_close()
    }
}


