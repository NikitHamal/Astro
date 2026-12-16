package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Negative Yoga Evaluator - Challenging Planetary Combinations
 *
 * Negative (Arishta) Yogas indicate challenges, obstacles, or difficulties.
 * Understanding these helps prepare remedial measures.
 *
 * Types evaluated:
 * 1. Daridra Yoga - 11th lord in 6th/8th/12th
 * 2. Guru-Chandal Yoga - Jupiter conjunct Rahu
 * 3. Grahan Yogas - Sun/Moon with Rahu/Ketu (eclipse combinations)
 * 4. Angarak Yoga - Mars conjunct Rahu
 * 5. Shrapit Yoga - Saturn conjunct Rahu
 * 6. Kala Sarpa Yoga - All planets hemmed between Rahu-Ketu axis
 * 7. Papakartari Yoga - Ascendant/Moon hemmed between malefics
 *
 * Based on:
 * - Brihat Parasara Hora Shastra (BPHS), Chapter 44
 * - Phaladeepika, Chapter 14
 *
 * @author JyotishSakha
 */
class NegativeYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.NEGATIVE_YOGA

    override fun evaluate(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val houseLords = YogaHelpers.getHouseLords(ascendantSign)

        // 1. Daridra Yoga
        evaluateDaridraYoga(chart, houseLords)?.let { yogas.add(it) }

        // 2. Guru-Chandal Yoga
        evaluateGuruChandalYoga(chart)?.let { yogas.add(it) }

        // 3. Grahan Yogas (Eclipse combinations)
        yogas.addAll(evaluateGrahanYogas(chart))

        // 4. Angarak Yoga
        evaluateAngarakYoga(chart)?.let { yogas.add(it) }

        // 5. Shrapit Yoga
        evaluateShrapitYoga(chart)?.let { yogas.add(it) }

        // 6. Kala Sarpa Yoga
        evaluateKalaSarpaYoga(chart)?.let { yogas.add(it) }

        // 7. Papakartari Yoga
        yogas.addAll(evaluatePapakartariYogas(chart))

        // 8. Sakata Yoga
        evaluateSakataYoga(chart)?.let { yogas.add(it) }

        return yogas
    }

    /**
     * Sakata Yoga - Moon in 6, 8, 12 from Jupiter
     * Sakata Bhanga occurs if Moon is in a Kendra from Lagna.
     */
    private fun evaluateSakataYoga(chart: VedicChart): Yoga? {
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return null
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return null
        
        val houseFromJupiter = YogaHelpers.getHouseFrom(moonPos.sign, jupiterPos.sign)
        
        if (houseFromJupiter in listOf(6, 8, 12)) {
            // Check for Sakata Bhanga (Cancellation)
            // If Moon is in Kendra from Lagna, Sakata is cancelled
            val isCancelled = moonPos.house in listOf(1, 4, 7, 10)
            
            if (isCancelled) {
                val strength = 55.0
                return Yoga(
                    name = "Kemadruma Bhanga (Sakata Cancellation)",
                    sanskritName = "Sakata Bhanga",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.MOON, Planet.JUPITER),
                    houses = listOf(moonPos.house, jupiterPos.house),
                    description = "The hard version of this pattern does not apply to you: the chart " +
                        "cancels it.",
                    effects = "Sakata Yoga would have made your fortunes swing badly, but the Moon sits " +
                        "in an angle from your ascendant and takes most of that away. What is " +
                        "left is the useful part: you have been through enough instability to " +
                        "have built a working tolerance for it, and you recover from setbacks " +
                        "faster than people who were never tested. The residue is a habit of " +
                        "bracing for a fall that is no longer coming.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = "Moon and Jupiter periods are when the protection is most obvious, " +
                        "usually because something that should have hurt does not.",
                    cancellationFactors = emptyList(),
                    nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_KEMADRUMA_BHANGA,
                    effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_KEMADRUMA_BHANGA
                )
            }
            
            val severity = 60.0
            return Yoga(
                name = "Sakata Yoga",
                sanskritName = "Sakata Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MOON, Planet.JUPITER),
                houses = listOf(moonPos.house, jupiterPos.house),
                description = "Your fortunes rise and fall in cycles rather than climbing steadily.",
                effects = "The Moon sits away from Jupiter in a way the classical texts read as a cart " +
                    "wheel: what you build tends to come apart and then get rebuilt, more than " +
                    "once, and money and standing are the usual casualties. It is not a poverty " +
                    "sentence, it is a rhythm — the recoveries are as real as the falls. The cost " +
                    "is that planning is genuinely harder for you, and you learn to distrust a " +
                    "good stretch while you are in it.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Moon and Jupiter periods are when the wheel turns, in one direction or the " +
                    "other.",
                cancellationFactors = listOf(
                    "If the Moon is in an angle from your ascendant this is cancelled outright, " +
                        "and the swings flatten into ordinary variation."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SAKATA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SAKATA
            )
        }
        
        return null
    }

    /**
     * Daridra Yoga - 11th lord in Dusthana (6, 8, 12)
     */
    private fun evaluateDaridraYoga(chart: VedicChart, houseLords: Map<Int, Planet>): Yoga? {
        val lord11 = houseLords[11] ?: return null
        val lord11Pos = chart.planetPositions.find { it.planet == lord11 } ?: return null

        if (lord11Pos.house in listOf(6, 8, 12)) {
            val severity = when (lord11Pos.house) {
                8 -> 70.0
                12 -> 60.0
                6 -> 50.0
                else -> 55.0
            }

            // Check for mitigation
            val cancellationReasons = mutableListOf<String>()
            if (YogaHelpers.isExalted(lord11Pos) || YogaHelpers.isInOwnSign(lord11Pos)) {
                cancellationReasons.add("${lord11.displayName} in dignity - effects reduced")
            }

            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            if (jupiterPos != null && YogaHelpers.isAspecting(jupiterPos, lord11Pos)) {
                cancellationReasons.add("Jupiter aspect provides protection")
            }

            return Yoga(
                name = "Daridra Yoga",
                sanskritName = "Daridra Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lord11),
                houses = listOf(lord11Pos.house),
                description = "Your eleventh lord has fallen into a difficult house, so gains arrive late " +
                    "and cost more than they should.",
                effects = "The planet that governs what comes in is badly placed, which shows up as " +
                    "income that does not match the effort, plans that stall at the point of " +
                    "payment, and wants that stay unmet long enough to shape your character. It " +
                    "is a drag rather than a verdict — people with this earn, they just earn " +
                    "against friction. The cost is a scarcity habit that outlives the scarcity: " +
                    "you keep deciding from fear after the money has arrived.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "${lord11.displayName} periods are when the shortfall is sharpest and when " +
                    "the correction has to be made.",
                cancellationFactors = cancellationReasons.ifEmpty { listOf("Remedial measures recommended") },
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_DARIDRA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_DARIDRA
            )
        }

        return null
    }

    /**
     * Guru-Chandal Yoga - Jupiter conjunct Rahu
     */
    private fun evaluateGuruChandalYoga(chart: VedicChart): Yoga? {
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return null
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU } ?: return null

        if (YogaHelpers.areConjunct(jupiterPos, rahuPos, 10.0)) {
            var severity = 65.0
            val cancellationReasons = mutableListOf<String>()

            // Jupiter in dignity reduces negative effects
            if (YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos)) {
                severity -= 20.0
                cancellationReasons.add("Jupiter in dignity - negative effects greatly reduced")
            }

            // In good houses, transformation is possible
            if (jupiterPos.house in listOf(1, 5, 9, 11)) {
                severity -= 10.0
                cancellationReasons.add("Good house placement allows positive transformation")
            }

            return Yoga(
                name = "Guru-Chandal Yoga",
                sanskritName = "Guru-Chandal Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.JUPITER, Planet.RAHU),
                houses = listOf(jupiterPos.house),
                description = "Your teacher and your appetite are sitting in the same place, and they " +
                    "argue.",
                effects = "Jupiter with Rahu gives you an unorthodox mind that sees through received " +
                    "wisdom faster than most, which is genuinely valuable and genuinely " +
                    "dangerous. You are drawn to teachers and then to the exits, and you can " +
                    "rationalise almost anything by the time you have finished thinking about it. " +
                    "The cost is judgement: this combination attracts the kind of guidance that " +
                    "flatters, and it makes you slow to notice being used.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Jupiter-Rahu and Rahu-Jupiter periods, in either order, are when belief gets " +
                    "rearranged.",
                cancellationFactors = cancellationReasons.ifEmpty { listOf("Proper spiritual guidance recommended") },
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_GURU_CHANDAL,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_GURU_CHANDAL
            )
        }

        return null
    }

    /**
     * Grahan (Eclipse) Yogas - Sun/Moon with Rahu/Ketu
     */
    private fun evaluateGrahanYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU }
        val ketuPos = chart.planetPositions.find { it.planet == Planet.KETU }

        // Surya Grahan Yoga - Sun with Rahu
        if (sunPos != null && rahuPos != null && YogaHelpers.areConjunct(sunPos, rahuPos, 12.0)) {
            val severity = calculateGrahanSeverity(sunPos, rahuPos)
            yogas.add(Yoga(
                name = "Surya Grahan Yoga",
                sanskritName = "Surya Grahan Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.SUN, Planet.RAHU),
                houses = listOf(sunPos.house),
                description = "Your Sun is eclipsed, so authority — your father's and your own — is " +
                    "complicated from the start.",
                effects = "Rahu on the Sun obscures the part of you that is supposed to be visible and " +
                    "certain, so confidence arrives in flashes rather than steadily, and your " +
                    "relationship with your father, or with whoever stood for authority, is the " +
                    "template. Recognition comes late and usually after a reinvention. The cost " +
                    "is showing up as ambition without a centre: you can chase status hard and " +
                    "still not feel entitled to it.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Sun-Rahu and Rahu-Sun periods are when the question of authority gets " +
                    "forced.",
                cancellationFactors = listOf(
                    "The Sun in Leo holds its own ground and much of this falls away.",
                    "A Jupiter aspect restores the centre: the ambition gets something to serve."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SURYA_GRAHAN,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SURYA_GRAHAN
            ))
        }

        // Surya-Ketu Grahan Yoga
        if (sunPos != null && ketuPos != null && YogaHelpers.areConjunct(sunPos, ketuPos, 12.0)) {
            val severity = calculateGrahanSeverity(sunPos, ketuPos)
            yogas.add(Yoga(
                name = "Surya-Ketu Grahan Yoga",
                sanskritName = "Surya-Ketu Grahan Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.SUN, Planet.KETU),
                houses = listOf(sunPos.house),
                description = "Your Sun sits with Ketu, so worldly success never quite convinces you.",
                effects = "Ketu strips the Sun of its appetite for recognition, which is why you can do " +
                    "the work well and feel nothing much when it is praised. There is real " +
                    "spiritual capacity in that, and real difficulty: identity stays unsettled, " +
                    "your father is distant in fact or in feeling, and you tend to walk away from " +
                    "positions other people would have fought for. The cost is mistaking " +
                    "detachment for direction.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Sun-Ketu and Ketu-Sun periods are when you let something go that you were " +
                    "supposed to want.",
                cancellationFactors = listOf(
                    "Well aspected, this stops being loss of ambition and becomes freedom from needing the applause."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SURYA_KETU_GRAHAN,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SURYA_KETU_GRAHAN
            ))
        }

        // Chandra Grahan Yoga - Moon with Rahu
        if (moonPos != null && rahuPos != null && YogaHelpers.areConjunct(moonPos, rahuPos, 12.0)) {
            val severity = calculateGrahanSeverity(moonPos, rahuPos)
            yogas.add(Yoga(
                name = "Chandra Grahan Yoga",
                sanskritName = "Chandra Grahan Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MOON, Planet.RAHU),
                houses = listOf(moonPos.house),
                description = "Your Moon is eclipsed, so your mind runs faster than it settles.",
                effects = "Rahu on the Moon amplifies everything the mind does: intuition, appetite, " +
                    "imagination and anxiety all arrive at higher volume, and the same " +
                    "sensitivity that makes you perceptive keeps you awake. Your mother, or the " +
                    "early home, is usually part of the picture. The cost is that the " +
                    "restlessness feels like insight while it is happening, so you act on moods " +
                    "and reconstruct the reasons afterwards.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Moon-Rahu and Rahu-Moon periods are when the mind is loudest and the " +
                    "decisions are worst.",
                cancellationFactors = listOf(
                    "A Jupiter aspect slows the mind down enough to use it.",
                    "A strong Moon in Cancer holds its own and most of the turbulence stays manageable."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_CHANDRA_GRAHAN,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_CHANDRA_GRAHAN
            ))
        }

        // Chandra-Ketu Yoga
        if (moonPos != null && ketuPos != null && YogaHelpers.areConjunct(moonPos, ketuPos, 12.0)) {
            val severity = calculateGrahanSeverity(moonPos, ketuPos)
            yogas.add(Yoga(
                name = "Chandra-Ketu Yoga",
                sanskritName = "Chandra-Ketu Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MOON, Planet.KETU),
                houses = listOf(moonPos.house),
                description = "Your Moon sits with Ketu, so you feel things at a slight distance.",
                effects = "Ketu empties the Moon, which gives unusual perceptiveness — you read " +
                    "situations and people accurately because you are not inside the feeling — " +
                    "and a matching difficulty in being reached. Old griefs and inherited ones " +
                    "surface without warning. The cost is withdrawal presented as calm: you leave " +
                    "relationships in your head long before you leave them in fact.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Moon-Ketu and Ketu-Moon periods are when the detachment deepens, usefully or " +
                    "otherwise.",
                cancellationFactors = listOf(
                    "For contemplative work this is an asset rather than a defect.",
                    "A Jupiter aspect gives the detachment something to rest on instead of drifting."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_CHANDRA_KETU,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_CHANDRA_KETU
            ))
        }

        return yogas
    }

    private fun calculateGrahanSeverity(luminaryPos: PlanetPosition, nodePos: PlanetPosition): Double {
        val distance = kotlin.math.abs(luminaryPos.longitude - nodePos.longitude)
        val normalizedDistance = if (distance > 180) 360 - distance else distance

        // Closer conjunction = more severe
        return when {
            normalizedDistance <= 3 -> 75.0
            normalizedDistance <= 6 -> 65.0
            normalizedDistance <= 9 -> 55.0
            else -> 45.0
        }
    }

    /**
     * Angarak Yoga - Mars conjunct Rahu
     */
    private fun evaluateAngarakYoga(chart: VedicChart): Yoga? {
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS } ?: return null
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU } ?: return null

        if (YogaHelpers.areConjunct(marsPos, rahuPos, 10.0)) {
            var severity = 70.0
            val cancellationReasons = mutableListOf<String>()

            if (YogaHelpers.isExalted(marsPos) || YogaHelpers.isInOwnSign(marsPos)) {
                severity -= 15.0
                cancellationReasons.add("Mars in dignity - energy channeled constructively")
            }

            // In 3rd, 6th, 10th, 11th can be beneficial for competition
            if (marsPos.house in listOf(3, 6, 10, 11)) {
                severity -= 10.0
                cancellationReasons.add("Upachaya house placement - competitive success possible")
            }

            return Yoga(
                name = "Angarak Yoga",
                sanskritName = "Angarak Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MARS, Planet.RAHU),
                houses = listOf(marsPos.house),
                description = "Mars and Rahu together: your temper has an accelerator and no brake.",
                effects = "This combination gives real drive and a genuinely fast reaction time, which " +
                    "is why it turns up in surgeons, soldiers and people who do well in " +
                    "emergencies. Off duty it shows as accidents, arguments that escalate past " +
                    "the point of sense, and decisions made in the first three seconds. The cost " +
                    "is that the damage tends to be to your own position: you win the exchange " +
                    "and lose the relationship or the job.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Mars-Rahu and Rahu-Mars periods, in either order, are when this is live and " +
                    "least patient.",
                cancellationFactors = cancellationReasons.ifEmpty { listOf("Channel energy through physical activity") },
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_ANGARAK,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_ANGARAK
            )
        }

        return null
    }

    /**
     * Shrapit Yoga - Saturn conjunct Rahu
     */
    private fun evaluateShrapitYoga(chart: VedicChart): Yoga? {
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN } ?: return null
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU } ?: return null

        if (YogaHelpers.areConjunct(saturnPos, rahuPos, 10.0)) {
            var severity = 65.0
            val cancellationReasons = mutableListOf<String>()

            if (YogaHelpers.isExalted(saturnPos) || YogaHelpers.isInOwnSign(saturnPos)) {
                severity -= 20.0
                cancellationReasons.add("Saturn in dignity - karmic debts can be cleared")
            }

            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            if (jupiterPos != null && YogaHelpers.isAspecting(jupiterPos, saturnPos)) {
                severity -= 15.0
                cancellationReasons.add("Jupiter aspect - divine grace available")
            }

            return Yoga(
                name = "Shrapit Yoga",
                sanskritName = "Shrapit Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.SATURN, Planet.RAHU),
                houses = listOf(saturnPos.house),
                description = "Saturn with Rahu: things take longer for you than they do for other people, " +
                    "and always have.",
                effects = "The classical texts call this cursed, which overstates it. What it reliably " +
                    "gives is delay — approvals, recognition, relationships and money all arrive " +
                    "later than earned, usually through an obstruction you did not create. It " +
                    "also gives endurance, because you have had to develop it. The cost is the " +
                    "belief that forms underneath: that effort does not pay, which is the one " +
                    "thing here that could actually be true if you let it be.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Saturn-Rahu and Rahu-Saturn periods are when the delays cluster and the " +
                    "patience is tested properly.",
                cancellationFactors = cancellationReasons.ifEmpty { listOf("Remedial measures and patience required") },
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_SHRAPIT,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_SHRAPIT
            )
        }

        return null
    }

    /**
     * Kala Sarpa Yoga - All planets between Rahu-Ketu axis.
     * Refined logic to distinguish between full and partial, and identify specific types.
     */
    private fun evaluateKalaSarpaYoga(chart: VedicChart): Yoga? {
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU } ?: return null
        val ketuPos = chart.planetPositions.find { it.planet == Planet.KETU } ?: return null

        val mainPlanets = chart.planetPositions.filter {
            it.planet in listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
                Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        }

        val rahuLong = rahuPos.longitude
        val ketuLong = ketuPos.longitude

        // Check if all planets are on one side of the Rahu-Ketu axis
        // We check both directions because the axis divides the 360 into two 180 arcs
        val side1Count = mainPlanets.count { isInArc(it.longitude, rahuLong, ketuLong) }
        val side2Count = mainPlanets.count { isInArc(it.longitude, ketuLong, rahuLong) }

        val isFullKalaSarpa = side1Count == mainPlanets.size || side2Count == mainPlanets.size
        val isPartialKalaSarpa = (side1Count == mainPlanets.size - 1 || side2Count == mainPlanets.size - 1) && mainPlanets.size > 1

        if (isFullKalaSarpa || isPartialKalaSarpa) {
            // Determine type based on Rahu position
            val yogaNamePrefix = when (rahuPos.house) {
                1 -> "Ananta"
                2 -> "Kulik"
                3 -> "Vasuki"
                4 -> "Shankhpal"
                5 -> "Padma"
                6 -> "Maha Padma"
                7 -> "Takshak"
                8 -> "Karkotak"
                9 -> "Shankhachur"
                10 -> "Ghatak"
                11 -> "Vishdhar"
                12 -> "Sheshnag"
                else -> ""
            }

            val prefix = if (isPartialKalaSarpa) "Partial " else ""
            val yogaType = "$prefix$yogaNamePrefix Kala Sarpa"

            val severity = if (isFullKalaSarpa) 75.0 else 45.0

            val cancellationReasons = mutableListOf<String>()
            cancellationReasons.add("Effects typically reduce after age 33-36")

            // Jupiter aspect provides major relief
            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            if (jupiterPos != null && (YogaHelpers.isAspecting(jupiterPos, rahuPos) || YogaHelpers.isAspecting(jupiterPos, ketuPos))) {
                cancellationReasons.add("Jupiter aspect on Rahu/Ketu axis provides divine protection")
            }

            // Check if any planet is outside the axis (for partial)
            if (isPartialKalaSarpa) {
                val outsidePlanet = mainPlanets.find {
                    if (side1Count == mainPlanets.size - 1) !isInArc(it.longitude, rahuLong, ketuLong)
                    else !isInArc(it.longitude, ketuLong, rahuLong)
                }
                outsidePlanet?.let {
                    cancellationReasons.add("Broken by ${it.planet.displayName} being outside the Rahu-Ketu axis")
                }
            }

            return Yoga(
                name = "$yogaType Yoga",
                sanskritName = "Kala Sarpa Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.RAHU, Planet.KETU),
                houses = listOf(rahuPos.house, ketuPos.house),
                description = "Every planet you have is caught on one side of the Rahu-Ketu axis, so your " +
                    "life runs on rails.",
                effects = "With the whole chart hemmed between the nodes, life tends to feel scripted: " +
                    "long stretches where nothing you do moves the outcome, then a sudden turn " +
                    "that changes everything at once. Early struggle is common and so is a late, " +
                    "substantial rise — this pattern shows up in a lot of self-made lives. The " +
                    "cost is the sense of not being in charge, which can harden into fatalism " +
                    "long before the turn arrives.",
                strength = YogaHelpers.strengthFromPercentage(severity),
                strengthPercentage = severity,
                isAuspicious = false,
                activationPeriod = "Rahu and Ketu periods are when the script advances; the rest of the time it " +
                    "holds.",
                cancellationFactors = cancellationReasons,
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_KALA_SARPA,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_KALA_SARPA
            )
        }

        return null
    }

    private fun isInArc(longitude: Double, start: Double, end: Double): Boolean {
        return if (start <= end) {
            longitude in start..end
        } else {
            longitude >= start || longitude <= end
        }
    }

    /**
     * Papakartari Yoga - Hemmed between malefics
     */
    private fun evaluatePapakartariYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val ascendantHouse = 1

        // Check Papakartari on Ascendant
        val ascendantPos = chart.planetPositions.firstOrNull()
        if (ascendantPos != null) {
            // Create a pseudo-position for ascendant check
            val malefics = listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU, Planet.SUN)
            val prevHouse = 12
            val nextHouse = 2

            val hasMaleficBefore = chart.planetPositions.any {
                it.planet in malefics && it.house == prevHouse
            }
            val hasMaleficAfter = chart.planetPositions.any {
                it.planet in malefics && it.house == nextHouse
            }

            if (hasMaleficBefore && hasMaleficAfter) {
                yogas.add(Yoga(
                    name = "Papakartari Yoga (Lagna)",
                    sanskritName = "Papakartari Yoga",
                    category = YogaCategory.NEGATIVE_YOGA,
                    planets = emptyList(),
                    houses = listOf(1, 2, 12),
                    description = "Malefics sit on both sides of your ascendant, so you have been hemmed in " +
                        "since the start.",
                    effects = "With difficult planets flanking the house that stands for you, your own " +
                        "initiative meets resistance before anyone else's does: physical stamina " +
                        "is lower than it should be, self-expression gets squeezed, and early " +
                        "life had less room in it than most. What it builds is a realistic person " +
                        "who does not expect the door to be open. The cost is a small assumed " +
                        "range — you stop testing the walls.",
                    strength = YogaStrength.MODERATE,
                    strengthPercentage = 55.0,
                    isAuspicious = false,
                    activationPeriod = "Not a window you wait for: the constraint is structural, and the periods " +
                        "of the two enclosing planets are when it tightens.",
                    cancellationFactors = listOf(
                        "A Jupiter aspect on the ascendant opens the enclosure: the same life with room to move in it."
                    ),
                    nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_PAPAKARTARI,
                    effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_PAPAKARTARI
                ))
            }
        }

        // Check Papakartari on Moon
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if (moonPos != null && YogaHelpers.isPapakartari(moonPos, chart)) {
            yogas.add(Yoga(
                name = "Papakartari Yoga (Chandra)",
                sanskritName = "Papakartari Yoga",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Malefics sit on both sides of your Moon, so your mind has less room than " +
                    "your life does.",
                effects = "The Moon hemmed between difficult planets makes the inner weather harder " +
                    "than the outer facts justify: worry arrives without an occasion, rest is " +
                    "hard to reach, and the early relationship with your mother carried more " +
                    "pressure than it should have. People rarely see it, which is part of the " +
                    "problem. The cost is that you manage the symptoms privately and never say " +
                    "the thing out loud.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 60.0,
                isAuspicious = false,
                activationPeriod = "Moon periods, and Moon transits over the enclosing planets, are when the " +
                    "pressure is hardest to ignore.",
                cancellationFactors = listOf(
                    "A Jupiter aspect on the Moon settles the mind and most of this becomes ordinary sensitivity."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_PAPAKARTARI,
                effectsKey = com.jyotish.sakha.core.common.StringKeyMatch.YOGA_EFFECT_PAPAKARTARI
            ))
        }

        return yogas
    }
}
