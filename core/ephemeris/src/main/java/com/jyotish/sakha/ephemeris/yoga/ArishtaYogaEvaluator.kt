package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Arishta Yoga Evaluator - Comprehensive Negative and Challenging Combinations
 *
 * This evaluator handles the full spectrum of Arishta (challenging) yogas from classical texts.
 * These yogas indicate obstacles, difficulties, and areas requiring attention and remedies.
 *
 * Categories covered:
 * 1. Daridra Yogas - Poverty and financial difficulties
 * 2. Balarishta Yogas - Early life dangers
 * 3. Madhyayu/Alpayu Yogas - Longevity concerns
 * 4. Rogaishta Yogas - Health-related challenges
 * 5. Bandhana Yogas - Imprisonment/Confinement
 * 6. Duryogas - General misfortune patterns
 * 7. Planetary Affliction Yogas
 * 8. House-based Arishta Yogas
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS), Chapters 44-47
 * - Phaladeepika, Chapters 13-14
 * - Jataka Parijata, Chapters 8-9
 * - Saravali, Chapters 44-46
 *
 * Note: These yogas are presented for educational purposes. Many have cancellation
 * conditions and should be evaluated in the context of the full chart.
 *
 * @author JyotishSakha
 */
class ArishtaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.NEGATIVE_YOGA

    override fun evaluate(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val houseLords = YogaHelpers.getHouseLords(ascendantSign)

        // 1. Daridra Yogas - Poverty combinations
        yogas.addAll(evaluateDaridraYogas(chart, houseLords))

        // 2. Balarishta Yogas - Early life dangers
        yogas.addAll(evaluateBalaarishtaYogas(chart, houseLords))

        // 3. Health-related Yogas
        yogas.addAll(evaluateRogaYogas(chart, houseLords))

        // 4. Bandhana Yogas - Confinement
        yogas.addAll(evaluateBandhanaYogas(chart, houseLords))

        // 5. General Duryogas
        yogas.addAll(evaluateDuryogas(chart, houseLords))

        // 6. Planetary Combustion Yogas
        yogas.addAll(evaluateCombustionYogas(chart))

        // 7. House-based Arishtas
        yogas.addAll(evaluateHouseArishtaYogas(chart, houseLords))

        // 8. Relationship Arishtas
        yogas.addAll(evaluateRelationshipArishtas(chart, houseLords))

        return yogas
    }

    // ==================== DARIDRA (POVERTY) YOGAS ====================

    private fun evaluateDaridraYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. Daridra Yoga Type 1 - 11th lord in 6th, 8th, or 12th
        val lord11 = houseLords[11]
        val lord11Pos = if (lord11 != null) chart.planetPositions.find { it.planet == lord11 } else null

        if (lord11Pos != null && lord11Pos.house in listOf(6, 8, 12)) {
            val cancellations = mutableListOf<String>()

            // Check for mitigating factors
            if (YogaHelpers.isExalted(lord11Pos) || YogaHelpers.isInOwnSign(lord11Pos)) {
                cancellations.add("${lord11!!.displayName} is strong where it sits, so the money is late rather than absent.")
            }

            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            if (jupiterPos != null && YogaHelpers.isAspecting(jupiterPos, lord11Pos)) {
                cancellations.add("Jupiter watches your eleventh lord, which is usually what keeps the shortfall from becoming a crisis.")
            }

            val isMitigated = cancellations.isNotEmpty()
            val strength = if (isMitigated) 40.0 else 60.0

            yogas.add(Yoga(
                name = "Daridra Yoga (11th Lord)",
                sanskritName = "दारिद्र्य योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lord11!!),
                houses = listOf(lord11Pos.house),
                description = "Your eleventh lord sits in a difficult house, so income comes harder than it " +
                    "should.",
                effects = if (isMitigated)
                    "Money is late rather than missing. Early income is irregular and improves once you " +
                        "stop expecting other people's networks to carry you — the gains here are the ones " +
                        "you built a second time after the first attempt failed."
                else
                    "Saving is the problem, not earning: the money arrives and then finds a reason to " +
                        "leave, and the friends you counted on to open doors mostly do not. The way out is " +
                        "unglamorous — one income you control, and a habit of putting part of it somewhere " +
                        "you cannot reach.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(lord11, "the money question is at its loudest and most fixable"),
                cancellationFactors = cancellations.ifEmpty { listOf("Nothing else in this chart currently offsets it, so the discipline has to come from you.") }
            ))
        }

        // 2. Daridra Yoga Type 2 - 5th lord in 6th or 12th
        val lord5 = houseLords[5]
        val lord5Pos = if (lord5 != null) chart.planetPositions.find { it.planet == lord5 } else null

        if (lord5Pos != null && lord5Pos.house in listOf(6, 12)) {
            val strength = 50.0
            yogas.add(Yoga(
                name = "Daridra Yoga (5th Lord)",
                sanskritName = "दारिद्र्य योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lord5!!),
                houses = listOf(lord5Pos.house),
                description = "Your fifth lord is badly placed, so instinct is a poor guide to money for " +
                    "you.",
                effects = "Speculation, punts and clever positions lose you more than they make, " +
                    "because the confident feeling arrives before the information does. Children " +
                    "and creative work can both drain money rather than return it. The correction " +
                    "is narrow and effective: never invest on a hunch, and make the creative work " +
                    "earn separately from where your heart is in it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(lord5, "the urge to gamble is strongest and worth ignoring"),
                cancellationFactors = listOf(
                    "Jupiter's influence on your fifth house or its lord turns most of this into ordinary caution.",
                    "Keep speculative decisions out of ${lord5.displayName} periods entirely."
                )
            ))
        }

        // 3. Daridra Yoga Type 3 - Malefics in 2nd without benefic aspect
        val maleficsIn2nd = chart.planetPositions.filter {
            it.house == 2 && it.planet in listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU, Planet.SUN)
        }
        val beneficAspectOn2nd = chart.planetPositions.any { pos ->
            pos.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY) &&
            YogaHelpers.isAspecting(pos, chart.planetPositions.firstOrNull { it.house == 2 } ?: return@any false)
        }

        if (maleficsIn2nd.isNotEmpty() && !beneficAspectOn2nd) {
            val strength = 45.0 + (maleficsIn2nd.size - 1) * 10.0
            yogas.add(Yoga(
                name = "Dhana Nashaka Yoga",
                sanskritName = "धन नाशक योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = maleficsIn2nd.map { it.planet },
                houses = listOf(2),
                description = "Malefics sit in your money house with nothing to soften them: what you earn " +
                    "is hard to hold.",
                effects = "Savings do not accumulate on their own here, and the way you speak under " +
                    "pressure costs you income more often than you notice — a sharp sentence in " +
                    "the wrong room is a real expense. Family money tends to dissipate rather " +
                    "than transfer. This is one of the placements where structure genuinely fixes " +
                    "it: automatic saving, and not negotiating while irritated.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = false,
                activationPeriod = "The periods of the malefics in your second house are when both the money and " +
                    "the temper need watching.",
                cancellationFactors = listOf(
                    "A benefic aspect on the second house removes most of the sharpness.",
                    "Money moved out of reach the day it arrives never gets spent — that alone answers much of this."
                )
            ))
        }

        // 4. Kshaya Yoga - Wasting of wealth
        val lord2 = houseLords[2]
        val lord12 = houseLords[12]
        val lord2Pos = if (lord2 != null) chart.planetPositions.find { it.planet == lord2 } else null
        val lord12Pos = if (lord12 != null) chart.planetPositions.find { it.planet == lord12 } else null

        if (lord2Pos != null && lord12Pos != null && YogaHelpers.areConjunct(lord2Pos, lord12Pos)) {
            val strength = 55.0
            yogas.add(Yoga(
                name = "Kshaya Yoga",
                sanskritName = "क्षय योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lord2!!, lord12!!),
                houses = listOf(lord2Pos.house),
                description = "Your money lord and your loss lord travel together, so income and outflow " +
                    "are the same event.",
                effects = "Whatever comes in has a destination before it arrives — expenses, medical " +
                    "costs, travel, obligations abroad. It is not carelessness; the two are " +
                    "structurally linked in your chart. What works is a fixed percentage skimmed " +
                    "off the top before the money enters your daily accounts, because anything " +
                    "left visible gets spent.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "The stretches where your second and twelfth lords both run are when the leak " +
                    "is widest.",
                cancellationFactors = listOf(
                    "A strong Jupiter pays for the outflow rather than stopping it, which is most of the way there.",
                    "A budget you do not have to think about beats willpower here."
                )
            ))
        }

        return yogas
    }

    // ==================== BALARISHTA (EARLY LIFE) YOGAS ====================

    private fun evaluateBalaarishtaYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return yogas

        // 1. Balarishta - Moon afflicted in early degrees
        val moonDegree = moonPos.longitude % 30
        val moonStrength = YogaHelpers.getMoonPhaseStrength(moonPos, chart)

        // Check for severe affliction to weak Moon
        if (moonStrength < 0.25) { // Very weak Moon (new moon phase)
            val maleficAspects = listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU).count { malefic ->
                val maleficPos = chart.planetPositions.find { it.planet == malefic }
                maleficPos != null && YogaHelpers.isAspecting(maleficPos, moonPos)
            }

            if (maleficAspects >= 2 && moonPos.house in listOf(6, 8, 12)) {
                // Check for cancellation
                val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
                val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }

                val jupiterProtection = jupiterPos != null &&
                    (YogaHelpers.isAspecting(jupiterPos, moonPos) || jupiterPos.house in listOf(1, 4, 7, 10))
                val venusProtection = venusPos != null && YogaHelpers.isAspecting(venusPos, moonPos)

                val cancellations = mutableListOf<String>()
                if (jupiterProtection) cancellations.add("Jupiter is placed where it shields the Moon, and classically that is enough on its own.")
                if (venusProtection) cancellations.add("Venus aspects the Moon, which softens most of this.")

                val isCancelled = cancellations.size >= 1
                if (!isCancelled) {
                    val strength = 55.0
                    yogas.add(Yoga(
                        name = "Balarishta Yoga",
                        sanskritName = "बालारिष्ट योग",
                        category = YogaCategory.NEGATIVE_YOGA,
                        planets = listOf(Planet.MOON),
                        houses = listOf(moonPos.house),
                        description = "A weak, afflicted Moon at birth: your early years needed more care " +
                            "than they were easy to get.",
                        effects = "Classically this is a warning about childhood health, and in a " +
                            "modern life it usually reads backwards — as a childhood that left " +
                            "you thinner-skinned than your peers, and a mother whose own health " +
                            "or availability was part of it. The sensitivity does not go away; it " +
                            "becomes the thing you are good at once you stop apologising for it.",
                        strength = YogaHelpers.strengthFromPercentage(strength),
                        strengthPercentage = strength,
                        isAuspicious = false,
                        activationPeriod = "The first eight years, and Moon periods after that, are when this " +
                            "matters most.",
                        cancellationFactors = cancellations + listOf(
                            "Modern medicine has removed most of what the classical texts were warning about.",
                            "A benefic aspect on the Moon cancels this outright."
                        )
                    ))
                }
            }
        }

        // 2. Lagna lord in 8th afflicted
        val lord1 = houseLords[1]
        val lord1Pos = if (lord1 != null) chart.planetPositions.find { it.planet == lord1 } else null

        if (lord1Pos != null && lord1Pos.house == 8 && YogaHelpers.isDebilitated(lord1Pos)) {
            val strength = 50.0
            yogas.add(Yoga(
                name = "Lagnesh Ashtama Arishta",
                sanskritName = "लग्नेश अष्टम अरिष्ट",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lord1!!),
                houses = listOf(8),
                description = "Your ascendant lord is weak and in the eighth house: your own body is one of " +
                    "your life's subjects.",
                effects = "You are rebuilt by things that happen to you rather than by things you plan, " +
                    "and the body keeps score — anything neglected here becomes chronic rather " +
                    "than acute. Handled with ordinary attention, it produces unusual depth and a " +
                    "high tolerance for crisis. Ignored, it produces a long list of small " +
                    "complaints that never resolve.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(lord1, "the health and the rebuilding both come due"),
                cancellationFactors = listOf(
                    "If Neecha Bhanga applies, this cancels completely — check the sign lord before accepting it.",
                    "Jupiter's aspect takes a great deal of it off.",
                    "Regular checkups are the whole remedy: this placement punishes what goes unlooked-at."
                )
            ))
        }

        return yogas
    }

    // ==================== ROGA (HEALTH) YOGAS ====================

    private fun evaluateRogaYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. Rogaishta Yoga - 6th lord in Lagna
        val lord6 = houseLords[6]
        val lord6Pos = if (lord6 != null) chart.planetPositions.find { it.planet == lord6 } else null

        if (lord6Pos != null && lord6Pos.house == 1) {
            val strength = 55.0
            yogas.add(Yoga(
                name = "Rogaishta Yoga",
                sanskritName = "रोगैष्ट योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lord6!!),
                houses = listOf(1),
                description = "Your sixth lord sits in the house of the self, so your problems are personal " +
                    "rather than external.",
                effects = "Illness, opposition and debt all arrive close to home here, and you are the " +
                    "one who deals with them. The same placement makes you genuinely good at that " +
                    "work — medicine, service, anything where somebody else's crisis is the job. " +
                    "Watch the habit of finding an enemy in order to have something to beat.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(lord6, "the fights and the health both need attention"),
                cancellationFactors = listOf(
                    "In healing and service work this stops being a problem and becomes the qualification.",
                    "A fixed health routine is worth more here than any single remedy.",
                    "If ${lord6.displayName} is a natural benefic, you tend to win these fights rather than merely survive them."
                )
            ))
        }

        // 2. Saturn + Mars in 6th - Chronic health issues
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }

        if (saturnPos != null && marsPos != null && saturnPos.house == 6 && marsPos.house == 6) {
            val strength = 60.0
            yogas.add(Yoga(
                name = "Shatru Roga Yoga",
                sanskritName = "शत्रु रोग योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.SATURN, Planet.MARS),
                houses = listOf(6),
                description = "Saturn and Mars together in the house of conflict: you get through things " +
                    "the hard way.",
                effects = "This is the classical accident-and-surgery placement, and it is also the " +
                    "reason you can work in situations other people leave. Anger runs close to " +
                    "the surface and comes out as injury or stress more often than as argument. " +
                    "You do win against opposition — after a fight, not instead of one.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "The stretches where Saturn and Mars run together, in either order, are when " +
                    "the heat and the risk both rise.",
                cancellationFactors = listOf(
                    "Surgery, the forces and any high-stakes physical trade turn this into an asset.",
                    "Hard exercise on a schedule spends the aggression before it picks a target.",
                    "Most of the risk here is behavioural — slow down and it mostly stops happening."
                )
            ))
        }

        // 3. Ketu in 6th afflicted - Mysterious ailments
        val ketuPos = chart.planetPositions.find { it.planet == Planet.KETU }
        if (ketuPos != null && ketuPos.house == 6) {
            // Check if afflicted by other malefics
            val marsAspect = marsPos != null && YogaHelpers.isAspecting(marsPos, ketuPos)
            val saturnAspect = saturnPos != null && YogaHelpers.isAspecting(saturnPos, ketuPos)

            if (marsAspect || saturnAspect) {
                val strength = 50.0
                yogas.add(Yoga(
                    name = "Guhya Roga Yoga",
                    sanskritName = "गुह्य रोग योग",
                    category = YogaCategory.NEGATIVE_YOGA,
                    planets = listOf(Planet.KETU),
                    houses = listOf(6),
                    description = "An afflicted Ketu in the house of illness: what troubles you is hard to " +
                        "name.",
                    effects = "Symptoms here tend to be real and undiagnosable — the tests come back " +
                        "clean and you do not feel well. Mind and body are hard to separate in " +
                        "this placement, which is why the answers that work are usually the " +
                        "whole-person ones. It also makes you unusually sensitive to what is " +
                        "actually wrong with other people.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = YogaVoice.window(Planet.KETU, "the vague, hard-to-pin complaints surface"),
                    cancellationFactors = listOf(
                        "Ayurveda and other whole-system approaches do better with this than tests do.",
                        "A regular practice — breath, meditation, anything daily — measurably reduces it.",
                        "Jupiter's aspect protects here."
                    )
                ))
            }
        }

        // 4. Sun afflicted - Eye/Heart concerns
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
        if (sunPos != null && sunPos.house == 6) {
            val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU }
            if (rahuPos != null && YogaHelpers.areConjunct(sunPos, rahuPos)) {
                val strength = 55.0
                yogas.add(Yoga(
                    name = "Netra/Hridaya Roga Yoga",
                    sanskritName = "नेत्र/हृदय रोग योग",
                    category = YogaCategory.NEGATIVE_YOGA,
                    planets = listOf(Planet.SUN, Planet.RAHU),
                    houses = listOf(6),
                    description = "Sun and Rahu together in the house of illness: eyes, heart and authority " +
                        "all want watching.",
                    effects = "The classical warning is the eyes and the heart, and it is worth taking " +
                        "literally — book the checks. Alongside that, this placement puts you at " +
                        "odds with authority, officialdom and often your father, in a way that " +
                        "feels like principle and usually costs more than it gains. Your standing " +
                        "improves the moment you stop needing to be right in public.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = "The stretches where Sun and Rahu run together are when both the health " +
                        "and the friction with authority peak.",
                    cancellationFactors = listOf(
                        "Eye checks and cardiac screening are the remedy here, not a substitute for it.",
                        "Sunlight, early hours and cardiovascular exercise all directly address this."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== BANDHANA (CONFINEMENT) YOGAS ====================

    private fun evaluateBandhanaYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. Classic Bandhana Yoga - Rahu in Lagna, Mars in 7th, Saturn in 4th
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU }
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }

        if (rahuPos?.house == 1 && marsPos?.house == 7 && saturnPos?.house == 4) {
            val strength = 55.0
            yogas.add(Yoga(
                name = "Bandhana Yoga (Classic)",
                sanskritName = "बंधन योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.RAHU, Planet.MARS, Planet.SATURN),
                houses = listOf(1, 4, 7),
                description = "Rahu, Mars and Saturn hold three of the four corners: your freedom of " +
                    "movement is the theme.",
                effects = "This is the classical confinement combination, and in ordinary lives it " +
                    "arrives as the milder versions — a long hospital stay, a legal matter that " +
                    "takes years, a job or marriage you cannot leave when you want to. It rewards " +
                    "clean conduct more than most placements, because what it punishes is the " +
                    "shortcut. Where it appears literally, it is almost always through something " +
                    "that was avoidable.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "The stretches where Rahu, Mars and Saturn run into each other are when this " +
                    "is live.",
                cancellationFactors = listOf(
                    "Jupiter's aspect on the ascendant cancels this.",
                    "For most people it shows up as feeling trapped rather than as anything literal.",
                    "Nothing here operates without your consent — the shortcut is the mechanism."
                )
            ))
        }

        // 2. 12th lord in Lagna with malefics
        val lord12 = houseLords[12]
        val lord12Pos = if (lord12 != null) chart.planetPositions.find { it.planet == lord12 } else null

        if (lord12Pos != null && lord12Pos.house == 1) {
            val maleficsWithLord12 = chart.planetPositions.filter {
                it.house == 1 && it.planet in listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU)
            }
            if (maleficsWithLord12.isNotEmpty()) {
                val strength = 50.0
                yogas.add(Yoga(
                    name = "Bandhana Yoga (12th Lord)",
                    sanskritName = "बंधन योग",
                    category = YogaCategory.NEGATIVE_YOGA,
                    planets = listOf(lord12!!) + maleficsWithLord12.map { it.planet },
                    houses = listOf(1),
                    description = "Your twelfth lord sits in the house of the self with malefics: you spend " +
                        "yourself.",
                    effects = "Expenses, isolation and distance all run through you personally rather " +
                        "than happening to you — you are the one who pays, leaves or withdraws. " +
                        "It can read as a hospital, a foreign country or a room with the door " +
                        "shut, and which of those depends largely on what you choose. Turned " +
                        "outward as service it stops feeling like confinement.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = "Your twelfth lord's periods are when the pull to withdraw is strongest.",
                    cancellationFactors = listOf(
                        "Chosen deliberately, this is a retreat rather than a confinement — the difference is whether you picked it.",
                        "Work in hospitals, shelters or anywhere people are at their worst converts this entirely.",
                        "Jupiter's aspect protects here."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== GENERAL DURYOGAS ====================

    private fun evaluateDuryogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. Dur Yoga - Waning Moon in dusthana with malefics
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if (moonPos != null) {
            val moonStrength = YogaHelpers.getMoonPhaseStrength(moonPos, chart)
            if (moonStrength < 0.3 && moonPos.house in listOf(6, 8, 12)) {
                val maleficsAspecting = listOf(Planet.SATURN, Planet.MARS).count { malefic ->
                    val pos = chart.planetPositions.find { it.planet == malefic }
                    pos != null && YogaHelpers.isAspecting(pos, moonPos)
                }
                if (maleficsAspecting > 0) {
                    val strength = 55.0
                    yogas.add(Yoga(
                        name = "Dur Yoga (Moon)",
                        sanskritName = "दुर् योग",
                        category = YogaCategory.NEGATIVE_YOGA,
                        planets = listOf(Planet.MOON),
                        houses = listOf(moonPos.house),
                        description = "A weak Moon in a difficult house under malefic aspect: your inner " +
                            "weather is genuinely harder work.",
                        effects = "Low periods go lower and stay longer than other people's, and the " +
                            "reason is structural rather than a failure of attitude — there is " +
                            "less emotional reserve in the account. Your mother's health or state " +
                            "is often part of the pattern. What helps is what looks unremarkable: " +
                            "sleep, routine, and someone you can say the true thing to.",
                        strength = YogaHelpers.strengthFromPercentage(strength),
                        strengthPercentage = strength,
                        isAuspicious = false,
                        activationPeriod = YogaVoice.window(Planet.MOON, "the inner weather is heaviest and most worth treating seriously"),
                        cancellationFactors = listOf(
                            "Jupiter's aspect on the Moon changes this considerably.",
                            "This is one of the placements where therapy does more than remedies do.",
                            "A daily practice you keep up whether or not you feel like it is the load-bearing part."
                        )
                    ))
                }
            }
        }

        // 2. Pitr Rina Yoga - Father-related karma
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
        val lord9 = houseLords[9]
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null

        if (sunPos != null && saturnPos != null && YogaHelpers.areConjunct(sunPos, saturnPos, 10.0)) {
            val strength = 50.0
            yogas.add(Yoga(
                name = "Pitr Dosha Yoga",
                sanskritName = "पितृ दोष योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.SUN, Planet.SATURN),
                houses = listOf(sunPos.house),
                description = "Sun and Saturn sit close together: you were measured against your father " +
                    "before you could compete.",
                effects = "Authority is complicated for you — you want the approval of the people you " +
                    "least want to obey, and that tension shows up with your father first and " +
                    "with every boss after him. Recognition is late here, and when it comes it is " +
                    "durable. What resolves it is not winning the argument but outlasting the " +
                    "need to have it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "The stretches where Sun and Saturn run together are when the argument with " +
                    "authority is loudest.",
                cancellationFactors = listOf(
                    "Pitru tarpan is the classical handling, and doing something for your elders in practice works the same way.",
                    "The delay here is real and so is the eventual standing — it is late, not denied."
                )
            ))
        }

        // 3. Matr Rina Yoga - Mother-related karma
        if (moonPos != null && saturnPos != null && YogaHelpers.areConjunct(moonPos, saturnPos, 10.0)) {
            val strength = 50.0
            yogas.add(Yoga(
                name = "Matr Dosha Yoga",
                sanskritName = "मातृ दोष योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MOON, Planet.SATURN),
                houses = listOf(moonPos.house),
                description = "Moon and Saturn sit close together: you learned early to keep feelings to " +
                    "yourself.",
                effects = "Your instincts got disciplined before they got expressed, so you are steady " +
                    "in a crisis and hard to reach on an ordinary day. Your mother was either " +
                    "strict, unwell, or unavailable in a way that shaped how much you ask for. " +
                    "Low moods run long here. The emotional maturity this builds is genuine — it " +
                    "just arrives about fifteen years after you needed it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "The stretches where Moon and Saturn run together are when the old " +
                    "restriction resurfaces.",
                cancellationFactors = listOf(
                    "Practical care for your mother or an elder shifts this more than ritual does.",
                    "The emotional maturity here arrives late and then holds — most people never catch up to it.",
                    "Counselling works unusually well on this placement."
                )
            ))
        }

        // 4. Bhratri Karaka Dosha - Sibling difficulties
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
        val lord3 = houseLords[3]
        val lord3Pos = if (lord3 != null) chart.planetPositions.find { it.planet == lord3 } else null

        if (marsPos != null && marsPos.house in listOf(6, 8, 12) && YogaHelpers.isDebilitated(marsPos)) {
            val strength = 45.0
            yogas.add(Yoga(
                name = "Bhratri Dosha Yoga",
                sanskritName = "भ्रातृ दोष योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MARS),
                houses = listOf(marsPos.house),
                description = "A weak Mars in a difficult house: your nerve arrives after the moment has " +
                    "passed.",
                effects = "You hesitate where you meant to act, then push too hard to make up for it — " +
                    "and both halves cost you. Brothers and close peers are where it shows, " +
                    "either as their troubles or as distance from them. Courage here is built " +
                    "rather than felt: a physical discipline does more for it than any amount of " +
                    "deciding to be braver.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(Planet.MARS, "the nerve is most needed and least available"),
                cancellationFactors = listOf(
                    "Hanuman worship is the classical remedy and hard training is the same thing by another route.",
                    "Backing your siblings before they ask reverses much of this."
                )
            ))
        }

        return yogas
    }

    // ==================== COMBUSTION YOGAS ====================

    private fun evaluateCombustionYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN } ?: return yogas

        // Check each planet for combustion
        val combustiblePlanets = listOf(
            Planet.MOON to 12.0,
            Planet.MARS to 17.0,
            Planet.MERCURY to 14.0,
            Planet.JUPITER to 11.0,
            Planet.VENUS to 10.0,
            Planet.SATURN to 15.0
        )

        combustiblePlanets.forEach { (planet, orb) ->
            val planetPos = chart.planetPositions.find { it.planet == planet } ?: return@forEach

            val distance = kotlin.math.abs(planetPos.longitude - sunPos.longitude)
            val normalizedDistance = if (distance > 180) 360 - distance else distance

            if (normalizedDistance <= orb) {
                val isDeepCombustion = normalizedDistance <= 3.0
                val severity = when {
                    isDeepCombustion -> "Deep combustion (Maudhya)"
                    normalizedDistance <= orb / 2 -> "Strong combustion"
                    else -> "Mild combustion"
                }

                // Get planet-specific effects
                val effects = when (planet) {
                    Planet.MOON -> "Your instincts get overruled by what you think you should feel, so peace of mind is harder to hold and public warmth is harder to project. Your mother's health is often part of the same story."
                    Planet.MARS -> "The nerve is there and the timing is off: you act late, then overcorrect. Property matters and brothers are where it shows first."
                    Planet.MERCURY -> "You are clearer in your head than you are out loud, so you get read as less capable than you are. Study, paperwork and negotiation all take longer than they should."
                    Planet.JUPITER -> "Your judgement is sound and quiet — you do not trust it enough to act on it. Teachers disappoint, and belief has to be rebuilt from your own experience rather than inherited."
                    Planet.VENUS -> "Wanting things is complicated for you: you either overlook what you actually like or choose it too late. Relationships and creative work both need more deliberate attention than they do for most people."
                    Planet.SATURN -> "Structure works against you rather than for you, so career steps arrive behind schedule and the body registers the waiting. Persistence is not optional here, it is the whole mechanism."
                    else -> "Whatever this planet governs in your chart runs at a discount."
                }

                val baseStrength = if (isDeepCombustion) 65.0 else 50.0

                // Check for mitigating factors
                val cancellations = mutableListOf<String>()
                if (planetPos.isRetrograde) {
                    cancellations.add("${planet.displayName} is retrograde, which holds back some of what the Sun would otherwise burn off.")
                }
                if (YogaHelpers.isExalted(planetPos)) {
                    cancellations.add("${planet.displayName} is exalted, so it keeps more of itself than the closeness suggests.")
                }
                val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
                if (jupiterPos != null && YogaHelpers.isAspecting(jupiterPos, planetPos)) {
                    cancellations.add("Jupiter aspects it, which recovers part of the loss.")
                }

                yogas.add(Yoga(
                    name = "Asta Yoga (${planet.displayName})",
                    sanskritName = "अस्त योग",
                    category = YogaCategory.NEGATIVE_YOGA,
                    planets = listOf(planet, Planet.SUN),
                    houses = listOf(sunPos.house),
                    description = "${planet.displayName} is swallowed by the Sun's glare, so what it " +
                        "governs gets overshadowed by who you are trying to be.",
                    effects = effects,
                    strength = YogaHelpers.strengthFromPercentage(baseStrength),
                    strengthPercentage = baseStrength,
                    isAuspicious = false,
                    activationPeriod = YogaVoice.window(planet, Planet.SUN, "the overshadowing is most obvious"),
                    cancellationFactors = cancellations.ifEmpty { listOf("Nothing offsets this, so expect ${planet.displayName} to under-deliver during its own periods.") }
                ))
            }
        }

        return yogas
    }

    // ==================== HOUSE-BASED ARISHTA YOGAS ====================

    private fun evaluateHouseArishtaYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. 8th house heavily afflicted
        val planetsIn8th = chart.planetPositions.filter { it.house == 8 }
        val maleficsIn8th = planetsIn8th.filter {
            it.planet in listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU)
        }

        if (maleficsIn8th.size >= 2) {
            val strength = 55.0 + (maleficsIn8th.size - 2) * 5.0
            yogas.add(Yoga(
                name = "Ashtama Peeditha Yoga",
                sanskritName = "अष्टम पीडित योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = maleficsIn8th.map { it.planet },
                houses = listOf(8),
                description = "${maleficsIn8th.size} malefics sit in your eighth house, so change arrives " +
                    "without notice.",
                effects = "Things end abruptly here rather than winding down — jobs, relationships, " +
                    "health, money that was supposed to be inherited. The same house gives you an " +
                    "unusual capacity to work in the aftermath, which is why research, crisis " +
                    "work and anything hidden suit you. Practically: carry the insurance, and " +
                    "keep the paperwork clean before you need it.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = false,
                activationPeriod = "The periods of the malefics in your eighth house are when the sudden turns " +
                    "cluster.",
                cancellationFactors = listOf(
                    "Insurance and clean paperwork answer most of the material side of this.",
                    "The same placement is where research and occult ability come from — it is not only a cost."
                )
            ))
        }

        // 2. Lagna lord in 6th, 8th, or 12th
        val lord1 = houseLords[1]
        val lord1Pos = if (lord1 != null) chart.planetPositions.find { it.planet == lord1 } else null

        if (lord1Pos != null && lord1Pos.house in listOf(6, 8, 12)) {
            val effectsByHouse = when (lord1Pos.house) {
                6 -> "You spend a lot of yourself on problems — your health, your opposition, other people's emergencies — and you are unusually good at all three."
                8 -> "Your life gets rebuilt more than once, and each time it is from the foundations rather than the surface. Research, crisis work and anything hidden suit you."
                12 -> "Much of your life happens away from where you started — abroad, alone, or inward. Money leaves easily and solitude does not frighten you."
                else -> ""
            }

            // Check if cancelled
            val cancellations = mutableListOf<String>()
            if (YogaHelpers.isExalted(lord1Pos) || YogaHelpers.isInOwnSign(lord1Pos)) {
                cancellations.add("${lord1!!.displayName} is strong where it sits, so this reads as a demanding life rather than a damaged one.")
            }
            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            if (jupiterPos != null && YogaHelpers.isAspecting(jupiterPos, lord1Pos)) {
                cancellations.add("Jupiter watches your ascendant lord, and that is the single biggest relief here.")
            }

            val isMitigated = cancellations.isNotEmpty()
            val strength = if (isMitigated) 40.0 else 55.0

            yogas.add(Yoga(
                name = "Lagnesh Dusthana Yoga",
                sanskritName = "लग्नेश दुस्थान योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lord1!!),
                houses = listOf(lord1Pos.house),
                description = "Your ascendant lord sits in one of the demanding houses, so your life asks " +
                    "more of you than most.",
                effects = effectsByHouse,
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(lord1, "the demand and the depth both intensify"),
                cancellationFactors = cancellations.ifEmpty { listOf("Nothing offsets this directly — the way through is to use the house rather than resist it.") }
            ))
        }

        // 3. Kendras empty while dusthanas occupied
        val kendraHouses = listOf(1, 4, 7, 10)
        val dusthanaHouses = listOf(6, 8, 12)

        val planetsInKendras = chart.planetPositions.filter { it.house in kendraHouses }
        val planetsInDusthanas = chart.planetPositions.filter { it.house in dusthanaHouses }

        if (planetsInKendras.isEmpty() && planetsInDusthanas.size >= 3) {
            val strength = 50.0
            yogas.add(Yoga(
                name = "Kendra Shunya Yoga",
                sanskritName = "केंद्र शून्य योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = planetsInDusthanas.map { it.planet },
                houses = dusthanaHouses,
                description = "Your four corner houses are empty while ${planetsInDusthanas.size} planets " +
                    "sit in the difficult ones.",
                effects = "Nothing was handed to you structurally — the parts of the chart that usually " +
                    "provide a floor are unoccupied, so stability is something you build rather " +
                    "than stand on. Early life feels unsupported for exactly this reason. What it " +
                    "produces, given time, is someone whose foundations are entirely their own " +
                    "work.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.alwaysOn("this is the shape of the chart rather than a phase, and the early decades feel it most"),
                cancellationFactors = listOf(
                    "Well-placed corner lords still hold the structure up from a distance — check them before reading this as bleak.",
                    "Support here has to be built deliberately: this is the chart where chosen family does the work."
                )
            ))
        }

        return yogas
    }

    // ==================== RELATIONSHIP ARISHTA YOGAS ====================

    private fun evaluateRelationshipArishtas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. Vivaha Bandhana Yoga - Marriage difficulties
        val lord7 = houseLords[7]
        val lord7Pos = if (lord7 != null) chart.planetPositions.find { it.planet == lord7 } else null
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }

        // 7th lord in 6th, 8th, or 12th
        if (lord7Pos != null && lord7Pos.house in listOf(6, 8, 12)) {
            val houseEffects = when (lord7Pos.house) {
                6 -> "arguments become the medium of the relationship, and your partner's health takes up room in it"
                8 -> "the marriage changes you rather than accompanies you, and money arrives through your partner's side"
                12 -> "the relationship costs money, and it is often with someone from far away"
                else -> ""
            }

            val strength = 50.0
            yogas.add(Yoga(
                name = "Vivaha Kashta Yoga",
                sanskritName = "विवाह कष्ट योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lord7!!),
                houses = listOf(lord7Pos.house),
                description = "Your seventh lord is awkwardly placed, so partnership takes deliberate work.",
                effects = "Marriage does not run itself here — $houseEffects. Finding the right person " +
                    "takes longer than you want it to, and the ones who arrive early are usually " +
                    "the wrong fit rather than the right one badly timed. What works is choosing " +
                    "late and choosing on evidence.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "Your seventh lord's periods are the marriage windows, for better and worse.",
                cancellationFactors = listOf(
                    "A strong Venus offsets much of this.",
                    "Jupiter's aspect on the seventh house protects the marriage itself.",
                    "Marrying after twenty-eight materially changes the outcome here."
                )
            ))
        }

        // 2. Venus afflicted - General relationship difficulties
        if (venusPos != null) {
            val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
            val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }

            // Venus with Saturn - delays and restrictions in love
            if (saturnPos != null && YogaHelpers.areConjunct(venusPos, saturnPos)) {
                val strength = 50.0
                yogas.add(Yoga(
                    name = "Shukra-Shani Yoga",
                    sanskritName = "शुक्र-शनि योग",
                    category = YogaCategory.NEGATIVE_YOGA,
                    planets = listOf(Planet.VENUS, Planet.SATURN),
                    houses = listOf(venusPos.house),
                    description = "Venus sits with Saturn, so love arrives late and then stays.",
                    effects = "Affection is hard for you to show and harder to ask for, which reads as " +
                        "coolness to people who do not know you. Partners tend to be older, more " +
                        "serious, or simply more durable than the ones your friends chose. The " +
                        "compensation is real: what you commit to here does not come apart.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = "The stretches where Venus and Saturn run together are when the " +
                        "relationship questions come due.",
                    cancellationFactors = listOf(
                        "Nothing about this responds to hurrying — the delay is the mechanism, not the fault.",
                        "A more mature partner is not a compromise here, it is the design.",
                        "Jupiter's aspect warms it considerably."
                    )
                ))
            }

            // Venus with Mars - passion but conflicts
            if (marsPos != null && YogaHelpers.areConjunct(venusPos, marsPos)) {
                val strength = 45.0
                yogas.add(Yoga(
                    name = "Shukra-Mangala Yoga",
                    sanskritName = "शुक्र-मंगल योग",
                    category = YogaCategory.NEGATIVE_YOGA,
                    planets = listOf(Planet.VENUS, Planet.MARS),
                    houses = listOf(venusPos.house),
                    description = "Venus sits with Mars: you want things intensely and you say so.",
                    effects = "Relationships here run hot in both directions — the attraction is " +
                        "immediate and so is the argument, usually about the same intensity that " +
                        "drew you in. Appetite in general is strong and not self-limiting. " +
                        "Pointed at work rather than at people, this is one of the better " +
                        "combinations for performance and art.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = "The stretches where Venus and Mars run together are when both the " +
                        "appetite and the friction peak.",
                    cancellationFactors = listOf(
                        "In creative and performing work this stops being a problem entirely.",
                        "In good houses the same heat reads as productivity rather than volatility."
                    )
                ))
            }

            // Venus combust - relationship blindness
            val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
            if (sunPos != null) {
                val distance = kotlin.math.abs(venusPos.longitude - sunPos.longitude)
                val normalizedDistance = if (distance > 180) 360 - distance else distance

                if (normalizedDistance <= 10.0) {
                    val strength = 50.0
                    yogas.add(Yoga(
                        name = "Shukra Asta Vivaha Yoga",
                        sanskritName = "शुक्र अस्त विवाह योग",
                        category = YogaCategory.NEGATIVE_YOGA,
                        planets = listOf(Planet.VENUS, Planet.SUN),
                        houses = listOf(sunPos.house),
                        description = "Venus is lost in the Sun's glare, so you see partners as you need " +
                            "them to be.",
                        effects = "The pattern here is misreading people early and finding out late — " +
                            "you are drawn to what is unavailable, and your own ego gets tangled " +
                            "in the attraction. It is correctable, but not by trying harder to " +
                            "trust your instincts, which is the part that is compromised. Time " +
                            "and outside opinion are the fix.",
                        strength = YogaHelpers.strengthFromPercentage(strength),
                        strengthPercentage = strength,
                        isAuspicious = false,
                        activationPeriod = "Venus and Sun periods are when relationship decisions most need a " +
                            "second opinion.",
                        cancellationFactors = listOf(
                            "Waiting a year before committing removes most of this.",
                            "Someone older whose judgement you trust is worth more here than your own read."
                        )
                    ))
                }
            }
        }

        // 3. Putra Dosha - Children difficulties
        val lord5 = houseLords[5]
        val lord5Pos = if (lord5 != null) chart.planetPositions.find { it.planet == lord5 } else null
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }

        if (lord5Pos != null && lord5Pos.house in listOf(6, 8, 12) &&
            (jupiterPos == null || jupiterPos.house in listOf(6, 8, 12))) {
            val strength = 50.0
            yogas.add(Yoga(
                name = "Putra Dosha Yoga",
                sanskritName = "पुत्र दोष योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOfNotNull(lord5, Planet.JUPITER),
                houses = listOf(lord5Pos.house),
                description = "Your fifth lord is badly placed and Jupiter is under pressure: children come " +
                    "with difficulty.",
                effects = "Delay is the usual form — the timing does not cooperate, or medical help is " +
                    "needed, or the children end up living far from you. Adoption appears in this " +
                    "pattern often enough to be worth naming. None of it is a verdict: it is a " +
                    "placement that asks for medicine and patience rather than acceptance.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "The periods of your fifth lord and of Jupiter are when this matters most.",
                cancellationFactors = listOf(
                    "Modern fertility medicine has overtaken most of what this classically predicted.",
                    "Jupiter's aspect on the fifth house protects it.",
                    "Santana Gopala mantra is the traditional handling."
                )
            ))
        }

        return yogas
    }
}
