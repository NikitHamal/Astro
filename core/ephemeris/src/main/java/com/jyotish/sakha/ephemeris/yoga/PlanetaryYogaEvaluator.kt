package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Planetary Yoga Evaluator - Individual Planet Position and Dignity Yogas
 *
 * This evaluator handles yogas formed by individual planets in specific signs,
 * houses, and states of dignity. These yogas are based on the intrinsic nature
 * of planets and their positions.
 *
 * Categories covered:
 * 1. Suryadi Yogas - Sun-based planetary yogas
 * 2. Chandradi Yogas - Moon-based planetary yogas
 * 3. Mangaladi Yogas - Mars-based planetary yogas
 * 4. Budhadi Yogas - Mercury-based planetary yogas
 * 5. Gurvadi Yogas - Jupiter-based planetary yogas
 * 6. Shukradi Yogas - Venus-based planetary yogas
 * 7. Shaniadi Yogas - Saturn-based planetary yogas
 * 8. Node-based Yogas - Rahu/Ketu position yogas
 * 9. Dignity Yogas - Exaltation, debilitation patterns
 * 10. House Position Yogas - Planets in specific houses
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS), Chapters 25-27
 * - Phaladeepika, Chapters 2-4
 * - Saravali, Chapters 30-37
 * - Hora Ratna
 *
 * @author JyotishSakha
 */
class PlanetaryYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.SPECIAL_YOGA

    override fun evaluate(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val houseLords = YogaHelpers.getHouseLords(ascendantSign)

        // 1. Sun-based Yogas
        yogas.addAll(evaluateSunYogas(chart, houseLords))

        // 2. Moon-based Yogas
        yogas.addAll(evaluateMoonYogas(chart, houseLords))

        // 3. Mars-based Yogas
        yogas.addAll(evaluateMarsYogas(chart, houseLords))

        // 4. Mercury-based Yogas
        yogas.addAll(evaluateMercuryYogas(chart, houseLords))

        // 5. Jupiter-based Yogas
        yogas.addAll(evaluateJupiterYogas(chart, houseLords))

        // 6. Venus-based Yogas
        yogas.addAll(evaluateVenusYogas(chart, houseLords))

        // 7. Saturn-based Yogas
        yogas.addAll(evaluateSaturnYogas(chart, houseLords))

        // 8. Rahu-Ketu Yogas
        yogas.addAll(evaluateRahuKetuYogas(chart, houseLords))

        // 9. Dignity Pattern Yogas
        yogas.addAll(evaluateDignityYogas(chart))

        // 10. Special House Position Yogas
        yogas.addAll(evaluateHousePositionYogas(chart, houseLords))

        return yogas
    }

    // ==================== SUN-BASED YOGAS ====================

    private fun evaluateSunYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN } ?: return yogas

        // 1. Uttamadi Yoga - Sun in exaltation (Aries)
        if (YogaHelpers.isExalted(sunPos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(sunPos)) * 1.2
            yogas.add(Yoga(
                name = "Uttamadi Yoga",
                sanskritName = "उत्तमादि योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.SUN),
                houses = listOf(sunPos.house),
                description = "Your Sun is exalted — authority comes to you early, and people assume you " +
                    "are in charge.",
                effects = "Vitality runs high, senior people and institutions read you as someone to " +
                    "put in front, and your father's standing is usually part of the story. An " +
                    "exalted Sun does not do modesty: you take disagreement personally, and rooms " +
                    "learn to route around you rather than argue. Pointed at something worth it, " +
                    "this is the best thing in the chart.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SUN, "recognition arrives, and the responsibility with it"),
                cancellationFactors = if (sunPos.house in listOf(6, 8, 12))
                    listOf("From house ${sunPos.house} the strength is real but less visible — you do the work and someone else gets introduced first.")
                else emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_UTTAMADI
            ))
        }

        // 2. Neechabhilashi Yoga - Sun debilitated but aspected by its dispositor (Venus)
        if (YogaHelpers.isDebilitated(sunPos)) {
            val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
            if (venusPos != null && YogaHelpers.isAspecting(venusPos, sunPos)) {
                val strength = 65.0
                yogas.add(Yoga(
                    name = "Neechabhilashi Yoga (Sun)",
                    sanskritName = "नीचाभिलाषी योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.SUN, Planet.VENUS),
                    houses = listOf(sunPos.house),
                    description = "A weak start that Venus repairs: standing comes later, through work " +
                        "people find beautiful.",
                    effects = "Early life gave you less confidence than you had a right to, and the " +
                        "correction comes through taste rather than force — design, art, " +
                        "diplomacy, anything where being liked is part of being effective. Venus " +
                        "watching your Sun means you arrive by craft and charm. What stays behind " +
                        "is a habit of waiting to be asked.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SUN, Planet.VENUS, "the early deficit starts getting repaid"),
                    cancellationFactors = emptyList(),
                    nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_NEECHABHILASHI
                ))
            }
        }

        // 3. Pravrajya Yoga (Sun variant) - Sun in 10th with Saturn aspect
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
        if (sunPos.house == 10 && saturnPos != null && YogaHelpers.isAspecting(saturnPos, sunPos)) {
            val strength = 55.0
            yogas.add(Yoga(
                name = "Tapasvi Yoga",
                sanskritName = "तपस्वी योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.SUN, Planet.SATURN),
                houses = listOf(10),
                description = "You get your standing the slow way, and nobody can take it off you.",
                effects = "Saturn on a career Sun means recognition is delayed, earned and durable: you " +
                    "are respected for integrity rather than flair, and you get handed the things " +
                    "that must not fail. Expect the reward about a decade after the work. The " +
                    "temptation is to make a virtue of the difficulty and refuse the help that " +
                    "would shorten it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SUN, Planet.SATURN, "the long-deferred recognition finally lands"),
                cancellationFactors = listOf(
                    "Sun with Saturn always pulls between what you want to be seen as and what you are willing to do — that tension is the yoga, not a fault in it."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_TAPASVI
            ))
        }

        // 4. Surya Yoga - Sun in its own sign (Leo) in Kendra
        if (sunPos.sign == ZodiacSign.LEO && sunPos.house in listOf(1, 4, 7, 10)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(sunPos))
            yogas.add(Yoga(
                name = "Surya Yoga",
                sanskritName = "सूर्य योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.SUN),
                houses = listOf(sunPos.house),
                description = "Your Sun stands in its own sign on one of the chart's four pillars: you lead " +
                    "by default.",
                effects = "You are comfortable being the visible one, and administration, politics and " +
                    "anything with a chain of command suit you. Recognition arrives without being " +
                    "chased. The cost is a low tolerance for being managed — you work badly under " +
                    "people you do not respect, and that narrows the jobs you can hold.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SUN, "the position that actually fits you becomes available"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_SURYA
            ))
        }

        // 5. Prabhakar Yoga - Sun in 1st or 10th, exalted or own sign, with Jupiter aspect
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        if ((sunPos.house == 1 || sunPos.house == 10) &&
            (YogaHelpers.isExalted(sunPos) || YogaHelpers.isInOwnSign(sunPos)) &&
            jupiterPos != null && YogaHelpers.isAspecting(jupiterPos, sunPos)) {
            val strength = 85.0
            yogas.add(Yoga(
                name = "Prabhakar Yoga",
                sanskritName = "प्रभाकर योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.SUN, Planet.JUPITER),
                houses = listOf(sunPos.house),
                description = "Authority with a conscience attached — you are trusted as well as respected.",
                effects = "Jupiter on a strong Sun turns standing into something other people benefit " +
                    "from: you end up giving away time, money or advice, and the reputation that " +
                    "builds outlasts the job that earned it. Teaching and public service fit. The " +
                    "failure mode is believing your own press, and taking on more causes than you " +
                    "can fund.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SUN, Planet.JUPITER, "the reputation turns into real influence"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_PRABHAKAR
            ))
        }

        // 6. Khala Yoga - Sun combust with Mars
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
        if (marsPos != null && YogaHelpers.areConjunct(sunPos, marsPos, 5.0)) {
            val combustionFactor = YogaHelpers.getCombustionFactor(marsPos, chart)
            if (combustionFactor < 0.7) {
                val strength = 45.0
                yogas.add(Yoga(
                    name = "Khala Yoga (Sun-Mars)",
                    sanskritName = "खल योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.SUN, Planet.MARS),
                    houses = listOf(sunPos.house),
                    description = "Your drive burns too close to your ego, so force arrives before " +
                        "judgement does.",
                    effects = "Mars sitting inside the Sun's glare means the energy is there and " +
                        "unmeasured: you act fast, defend the action, and collide with anyone " +
                        "above you. The heat shows physically as well — inflammation, blood " +
                        "pressure, broken sleep. The fix is not calming down, it is giving the " +
                        "drive somewhere to be spent before it picks a target for you.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = YogaVoice.window(Planet.SUN, Planet.MARS, "the temper and the ambition both run hot"),
                    cancellationFactors = listOf(
                        "Jupiter's aspect supplies the pause this needs.",
                        "In a fire sign Mars keeps more of itself, so the combustion costs less."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== MOON-BASED YOGAS ====================

    private fun evaluateMoonYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return yogas
        val moonStrength = YogaHelpers.getMoonPhaseStrength(moonPos, chart)

        // 1. Pushkara Navamsha Yoga - Moon in Pushkara Navamsha degrees
        val pushkaraDegrees = listOf(
            // Pushkara Navamsha positions by sign (approximate)
            ZodiacSign.ARIES to listOf(21.0..23.33),
            ZodiacSign.TAURUS to listOf(7.0..10.0, 21.0..23.33),
            ZodiacSign.GEMINI to listOf(3.33..6.66, 17.0..20.0),
            ZodiacSign.CANCER to listOf(14.0..16.66, 27.0..30.0),
            ZodiacSign.LEO to listOf(10.0..13.33, 24.0..26.66),
            ZodiacSign.VIRGO to listOf(7.0..10.0, 20.0..23.33),
            ZodiacSign.LIBRA to listOf(3.33..6.66, 17.0..20.0),
            ZodiacSign.SCORPIO to listOf(14.0..16.66, 27.0..30.0),
            ZodiacSign.SAGITTARIUS to listOf(10.0..13.33, 24.0..26.66),
            ZodiacSign.CAPRICORN to listOf(7.0..10.0, 21.0..23.33),
            ZodiacSign.AQUARIUS to listOf(3.33..6.66, 17.0..20.0),
            ZodiacSign.PISCES to listOf(14.0..16.66, 27.0..30.0)
        ).toMap()

        val moonDegreeInSign = moonPos.longitude % 30
        val pushkaraRanges = pushkaraDegrees[moonPos.sign] ?: emptyList()
        val inPushkara = pushkaraRanges.any { moonDegreeInSign in it }

        if (inPushkara) {
            val strength = 70.0 * (if (moonStrength > 0.5) 1.2 else 0.9)
            yogas.add(Yoga(
                name = "Pushkara Navamsha Yoga",
                sanskritName = "पुष्कर नवांश योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon sits in a nourished degree, so your instincts are looked after.",
                effects = "The classical reading is a blessed Moon: emotional recovery is quicker than " +
                    "it should be, help turns up when you are low, and inner and material life " +
                    "tend to be supported at the same time. It is quiet protection rather than " +
                    "luck you can point at — you mostly notice it in hindsight.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, "the support becomes visible"),
                cancellationFactors = if (moonStrength < 0.3) listOf("A waning Moon thins this: the protection is still there, the felt reassurance is not.")
                else emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_PUSHKARA_NAVAMSA
            ))
        }

        // 2. Chandra Mangala Yoga (covered in Dhana) - Skip here to avoid duplicate

        // 3. Sharada Yoga - Moon in own or exalted sign with Mercury aspect
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }
        if ((moonPos.sign == ZodiacSign.CANCER || moonPos.sign == ZodiacSign.TAURUS) &&
            mercuryPos != null && YogaHelpers.isAspecting(mercuryPos, moonPos)) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Sharada Yoga",
                sanskritName = "शारदा योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON, Planet.MERCURY),
                houses = listOf(moonPos.house),
                description = "You say difficult things in a way people can actually hear.",
                effects = "A comfortable Moon with Mercury watching gives memory, a good ear, and the " +
                    "ability to put feeling into words without overstating it — poetry, " +
                    "counselling, teaching, anything that needs tact. The risk is talking about a " +
                    "feeling as a substitute for dealing with it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, Planet.MERCURY, "your voice finds its subject"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_SHARADA
            ))
        }

        // 4. Lakshmi Yoga (Moon variant) - Moon in own sign in Kendra with Venus aspect
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
        if (moonPos.sign == ZodiacSign.CANCER && moonPos.house in listOf(1, 4, 7, 10) &&
            venusPos != null && YogaHelpers.isAspecting(venusPos, moonPos)) {
            val strength = 80.0
            yogas.add(Yoga(
                name = "Chandra Lakshmi Yoga",
                sanskritName = "चंद्र लक्ष्मी योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON, Planet.VENUS),
                houses = listOf(moonPos.house),
                description = "Comfort is not a luxury for you, it is how you function — and it arrives.",
                effects = "Property, a home worth being in, and a good relationship with your mother " +
                    "are the usual forms this takes, and Venus on a strong Moon means you have " +
                    "the taste as well as the means. Land recurs. The watch-out is comfort " +
                    "becoming the goal rather than the base, with the ambition quietly furnished " +
                    "away.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, Planet.VENUS, "the home and the money for it arrive together"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_CHANDRA_LAKSHMI
            ))
        }

        // 5. Purnima Yoga - Full Moon (within 12° of opposition to Sun)
        if (moonStrength > 0.9) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Purnima Yoga",
                sanskritName = "पूर्णिमा योग",
                category = YogaCategory.CHANDRA_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "You were born under a full Moon: people find you easy to read, and they like " +
                    "what they read.",
                effects = "A bright Moon gives emotional steadiness and public warmth — you are trusted " +
                    "on sight and you are good in a crowd. Your mother, or whoever raised you, is " +
                    "usually a positive influence. The exposure is that everything you feel is " +
                    "visible, so you cannot hide a bad week from anybody.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MOON, "the likeable, public side of you does the work"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_PURNIMA
            ))
        }

        // 6. Amavasya Yoga - New Moon (within 12° of conjunction with Sun)
        if (moonStrength < 0.1) {
            val strength = 40.0
            yogas.add(Yoga(
                name = "Amavasya Yoga",
                sanskritName = "अमावस्या योग",
                category = YogaCategory.CHANDRA_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "You were born under a dark Moon: your inner life runs deeper and lonelier " +
                    "than you let on.",
                effects = "A new Moon turns the attention inward — you are reflective, private, and " +
                    "drawn to the kind of practice that needs solitude. It also means less " +
                    "emotional reserve than most people carry, so low periods go lower and last " +
                    "longer. Your mother's health or availability is often part of the early " +
                    "story. Sleep, routine and one person you can be honest with are not optional " +
                    "here.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(Planet.MOON, "the inward pull is strongest and wants managing rather than indulging"),
                cancellationFactors = listOf(
                    "Jupiter's aspect on the Moon changes this considerably.",
                    "A Moon on one of the four pillars still functions well in public."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_AMAVASYA
            ))
        }

        // 7. Chandradhi Yoga - Benefics in 6th, 7th, 8th from Moon
        val benefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY)
        val house6FromMoon = chart.planetPositions.filter {
            it.planet in benefics && YogaHelpers.getHouseFrom(it.sign, moonPos.sign) == 6
        }
        val house7FromMoon = chart.planetPositions.filter {
            it.planet in benefics && YogaHelpers.getHouseFrom(it.sign, moonPos.sign) == 7
        }
        val house8FromMoon = chart.planetPositions.filter {
            it.planet in benefics && YogaHelpers.getHouseFrom(it.sign, moonPos.sign) == 8
        }

        if (house6FromMoon.isNotEmpty() && house7FromMoon.isNotEmpty() && house8FromMoon.isNotEmpty()) {
            val allBenefics = house6FromMoon + house7FromMoon + house8FromMoon
            val strength = YogaHelpers.calculateYogaStrength(chart, allBenefics)
            yogas.add(Yoga(
                name = "Chandradhi Yoga",
                sanskritName = "चंद्राधि योग",
                category = YogaCategory.CHANDRA_YOGA,
                planets = allBenefics.map { it.planet },
                houses = allBenefics.map { it.house }.distinct(),
                description = "Benefics stand around your Moon, so your peace of mind is defended.",
                effects = "You are hard to unsettle and easy to trust, and opposition tends to dissolve " +
                    "rather than have to be beaten. Comfort, health and a long life are the " +
                    "classical returns. The caution is complacency: protection this steady means " +
                    "you rarely find out what you can take.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = "The periods of the benefics standing around your Moon are when this is most " +
                    "obvious.",
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_CHANDRADHI
            ))
        }

        return yogas
    }

    // ==================== MARS-BASED YOGAS ====================

    private fun evaluateMarsYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS } ?: return yogas

        // 1. Ruchaka Yoga is handled in MahapurushaYogaEvaluator - skip

        // 2. Kuja Dosha / Mangal Dosha (for reference - handled specially)
        val mangalDoshaHouses = listOf(1, 2, 4, 7, 8, 12)
        if (marsPos.house in mangalDoshaHouses) {
            // Check for cancellation conditions
            val cancellations = mutableListOf<String>()

            // Cancellation 1: Mars in own sign (Aries, Scorpio)
            if (YogaHelpers.isInOwnSign(marsPos)) {
                cancellations.add("Mars in own sign cancels Mangal Dosha")
            }

            // Cancellation 2: Mars in exaltation (Capricorn)
            if (YogaHelpers.isExalted(marsPos)) {
                cancellations.add("Mars exalted cancels Mangal Dosha")
            }

            // Cancellation 3: Jupiter aspect on Mars
            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            if (jupiterPos != null && YogaHelpers.isAspecting(jupiterPos, marsPos)) {
                cancellations.add("Jupiter aspect on Mars reduces Mangal Dosha")
            }

            // Cancellation 4: Mars in movable sign
            val movableSigns = listOf(ZodiacSign.ARIES, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.CAPRICORN)
            if (marsPos.sign in movableSigns) {
                cancellations.add("Mars in movable sign reduces intensity")
            }

            val isCancelled = cancellations.size >= 2
            val strength = if (isCancelled) 30.0 else 55.0

            yogas.add(Yoga(
                name = "Kuja Dosha",
                sanskritName = "कुज दोष",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.MARS),
                houses = listOf(marsPos.house),
                description = if (isCancelled)
                    "Mars sits in a marriage-sensitive house, but the chart already answers most of it."
                else
                    "Mars sits in one of the houses that makes early marriage harder than it needs to be.",
                effects = if (isCancelled)
                    "The dosha is present and largely cancelled elsewhere, so expect friction rather " +
                        "than damage: a slow start, arguments that run hotter than the subject deserves, " +
                        "and a partner who needs to be able to hold their ground."
                else
                    "Marriage tends to start late, start twice, or start badly — Mars here makes you " +
                        "quick to fight with whoever is closest and slow to notice it. The classical " +
                        "handling is a partner carrying the same placement, or marrying after " +
                        "twenty-eight, by which point most people have learned to argue without " +
                        "scorching anything.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "Mars periods, and the transits of Mars across your seventh house, are when " +
                    "this is live.",
                cancellationFactors = cancellations.ifEmpty { listOf("Nothing else in this chart currently offsets it.") }
            ))
        }

        // 3. Vijaya Yoga - Mars in 10th house exalted or own sign
        if (marsPos.house == 10 && (YogaHelpers.isExalted(marsPos) || YogaHelpers.isInOwnSign(marsPos))) {
            val strength = 80.0
            yogas.add(Yoga(
                name = "Vijaya Yoga (Mars)",
                sanskritName = "विजय योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MARS),
                houses = listOf(10),
                description = "You win things — competition is where you are most yourself.",
                effects = "A strong Mars at the top of the chart builds a career out of getting there " +
                    "first: sport, uniformed services, surgery, selling, anything with a " +
                    "scoreboard. You command respect rather than asking for it. The cost is " +
                    "needing an opponent to perform, and inventing one when work stops providing " +
                    "them.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MARS, "the competitive push pays off"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_VIJAYA
            ))
        }

        // 4. Parakrama Yoga - Mars in 3rd house strong
        if (marsPos.house == 3 && (YogaHelpers.isExalted(marsPos) || YogaHelpers.isInOwnSign(marsPos) || YogaHelpers.isInFriendSign(marsPos))) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(marsPos))
            yogas.add(Yoga(
                name = "Parakrama Yoga",
                sanskritName = "पराक्रम योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MARS),
                houses = listOf(3),
                description = "Courage is your working method rather than an occasional act.",
                effects = "Strong Mars in the house of effort means you do the thing rather than " +
                    "discuss it, and skill comes from repetition — writing, driving, negotiating, " +
                    "making. Siblings and close peers back you. The risk is picking fights that " +
                    "were not worth the energy, just to stay sharp.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MARS, "effort turns into visible skill"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_PARAKRAMA
            ))
        }

        // 5. Bhratri Karaka Yoga - Mars as significator of siblings in good condition
        if (marsPos.house in listOf(3, 11) && !YogaHelpers.isDebilitated(marsPos)) {
            val lord3 = houseLords[3]
            val lord3Pos = chart.planetPositions.find { it.planet == lord3 }
            if (lord3Pos != null && (YogaHelpers.isExalted(lord3Pos) || YogaHelpers.isInOwnSign(lord3Pos))) {
                val strength = 70.0
                yogas.add(Yoga(
                    name = "Bhratri Karaka Yoga",
                    sanskritName = "भ्रातृ कारक योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.MARS, lord3!!),
                    houses = listOf(marsPos.house, lord3Pos.house),
                    description = "You are better with a team behind you, and you usually have one.",
                    effects = "Mars and the third house both in order shows up as brothers, near-peers " +
                        "and colleagues who actually turn up — and as your own willingness to do " +
                        "the same for them. Initiative comes easily in company and less easily " +
                        "alone. Watch the assumption that everyone shares your appetite for going " +
                        "first.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = "Mars periods, and the periods of your third lord, are when the people " +
                        "around you count most.",
                    cancellationFactors = emptyList()
                ))
            }
        }

        return yogas
    }

    // ==================== MERCURY-BASED YOGAS ====================

    private fun evaluateMercuryYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY } ?: return yogas

        // 1. Bhadra Yoga is handled in MahapurushaYogaEvaluator - skip

        // 2. Vidya Yoga - Mercury in 4th or 5th house with Jupiter aspect
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        if (mercuryPos.house in listOf(4, 5) && jupiterPos != null &&
            (YogaHelpers.isAspecting(jupiterPos, mercuryPos) || YogaHelpers.areConjunct(jupiterPos, mercuryPos))) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(mercuryPos, jupiterPos))
            yogas.add(Yoga(
                name = "Vidya Yoga",
                sanskritName = "विद्या योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MERCURY, Planet.JUPITER),
                houses = listOf(mercuryPos.house),
                description = "Education is the lever in your chart: the qualification changes more than " +
                    "the job does.",
                effects = "Mercury with Jupiter's influence in the houses of learning gives exams you " +
                    "pass, subjects you pick up quickly, and several of them at once. Teaching " +
                    "suits you because you remember not understanding. The failure mode is " +
                    "collecting the learning and never converting it into anything.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MERCURY, Planet.JUPITER, "study, exams and teaching all open up"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_VIDYA
            ))
        }

        // 3. Nipuna Yoga - Mercury exalted or own sign in Kendra
        if ((YogaHelpers.isExalted(mercuryPos) || YogaHelpers.isInOwnSign(mercuryPos)) &&
            mercuryPos.house in listOf(1, 4, 7, 10)) {
            val strength = 80.0
            yogas.add(Yoga(
                name = "Nipuna Yoga",
                sanskritName = "निपुण योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MERCURY),
                houses = listOf(mercuryPos.house),
                description = "You pick things up fast enough that people assume you already knew them.",
                effects = "A strong Mercury on one of the chart's pillars gives range: commerce, " +
                    "writing, negotiating and any craft that rewards precision. You are good at " +
                    "the part where a complicated thing becomes a simple one. The risk is range " +
                    "without depth — several skills at a level that impresses and does not pay.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MERCURY, "the skill turns into standing"),
                cancellationFactors = if (YogaHelpers.getCombustionFactor(mercuryPos, chart) < 0.7)
                    listOf("Mercury sits too close to the Sun, so the skill is real but you are rarely the one credited for it.")
                else emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_NIPUNA
            ))
        }

        // 4. Vanijya Yoga - Mercury in 2nd, 10th, or 11th house strong
        if (mercuryPos.house in listOf(2, 10, 11) && !YogaHelpers.isDebilitated(mercuryPos)) {
            val combustionFactor = YogaHelpers.getCombustionFactor(mercuryPos, chart)
            if (combustionFactor > 0.6) {
                val strength = YogaHelpers.calculateYogaStrength(chart, listOf(mercuryPos))
                yogas.add(Yoga(
                    name = "Vanijya Yoga",
                    sanskritName = "वणिज्य योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(Planet.MERCURY),
                    houses = listOf(mercuryPos.house),
                    description = "You have a head for trade, and money follows information here.",
                    effects = "Mercury in the money and career houses reads as commerce: buying and " +
                        "selling, brokerage, accounts, anything where the margin is knowing " +
                        "something first. You are good with numbers that represent something " +
                        "real. The watch-out is treating every relationship as a transaction, " +
                        "which works until it very publicly does not.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.MERCURY, "the trading, negotiating and earning all pick up"),
                    cancellationFactors = emptyList()
                ))
            }
        }

        // 5. Matimanta Yoga - Mercury with Moon in good houses
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if (moonPos != null && YogaHelpers.areConjunct(mercuryPos, moonPos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(mercuryPos, moonPos))
            yogas.add(Yoga(
                name = "Matimanta Yoga",
                sanskritName = "मतिमंत योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MERCURY, Planet.MOON),
                houses = listOf(mercuryPos.house),
                description = "You think and feel in the same breath, which makes you unusually good at " +
                    "reading people.",
                effects = "Mercury with the Moon gives memory, imagination and language for things most " +
                    "people cannot name — counselling, fiction, teaching children, anything " +
                    "psychological. Decisions get made by feel and then argued for cleverly, " +
                    "which is a strength until you are wrong. Watch overthinking a mood into a " +
                    "crisis.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.MERCURY, Planet.MOON, "the writing, the reading of people and the worrying all intensify"),
                cancellationFactors = emptyList()
            ))
        }

        return yogas
    }

    // ==================== JUPITER-BASED YOGAS ====================

    private fun evaluateJupiterYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return yogas

        // 1. Hamsa Yoga is handled in MahapurushaYogaEvaluator - skip

        // 2. Guru Chandala Yoga is handled in NegativeYogaEvaluator - skip

        // 3. Guru Mangala Yoga - Jupiter conjunct Mars
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
        if (marsPos != null && YogaHelpers.areConjunct(jupiterPos, marsPos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(jupiterPos, marsPos))
            yogas.add(Yoga(
                name = "Guru Mangala Yoga",
                sanskritName = "गुरु मंगल योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER, Planet.MARS),
                houses = listOf(jupiterPos.house),
                description = "Force with a principle behind it — you fight, but not for nothing.",
                effects = "Jupiter with Mars gives courage that has been thought about: law, " +
                    "enforcement, ethical business, property, anything that needs a decisive act " +
                    "you can defend afterwards. Working for yourself suits you. The combination " +
                    "runs hot, though — conviction outpaces evidence, and you read opposition as " +
                    "a moral failing in the other person.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, Planet.MARS, "the decisive move gets made"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_GURU_MANGALA
            ))
        }

        // 4. Dharma Yoga - Jupiter in 1st, 5th, or 9th house
        if (jupiterPos.house in listOf(1, 5, 9)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(jupiterPos)) * 1.1
            yogas.add(Yoga(
                name = "Dharma Yoga",
                sanskritName = "धर्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(jupiterPos.house),
                description = "Doing the right thing pays you, which is not true for everybody.",
                effects = "Jupiter in one of the chart's fortune houses makes conscience a practical " +
                    "asset: teachers back you, opportunities arrive through people you treated " +
                    "well, and money made cleanly outlasts money made fast. The failure mode is " +
                    "moralising, and mistaking being ethical for being useful.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the fortune and the teachers both show up"),
                cancellationFactors = if (YogaHelpers.isDebilitated(jupiterPos))
                    listOf("Jupiter is debilitated, so the conviction is there and the confidence in it is not.")
                else emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_DHARMA
            ))
        }

        // 5. Brahma Yoga - Jupiter in Kendra from Atmakaraka
        // Simplified: Jupiter in Kendra with strong dignity
        if (jupiterPos.house in listOf(1, 4, 7, 10) &&
            (YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos))) {
            val strength = 85.0
            yogas.add(Yoga(
                name = "Brahma Yoga",
                sanskritName = "ब्रह्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(jupiterPos.house),
                description = "People come to you for the answer, and you are usually the right person to " +
                    "ask.",
                effects = "A strong Jupiter on one of the four pillars gives standing that comes from " +
                    "knowing things rather than from holding a post: teaching, advising, ritual, " +
                    "scholarship. Older people and institutions treat you as one of their own " +
                    "early. The cost is a duty of accuracy you never asked for, and a habit of " +
                    "speaking in conclusions.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the authority that comes from knowing things arrives"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_BRAHMA
            ))
        }

        // 6. Ganapati Yoga - Jupiter ruling 5th in good dignity
        val lord5 = houseLords[5]
        if (lord5 == Planet.JUPITER) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(jupiterPos))
            if (jupiterPos.house in listOf(1, 4, 5, 7, 9, 10, 11)) {
                yogas.add(Yoga(
                    name = "Ganapati Yoga",
                    sanskritName = "गणपति योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.JUPITER),
                    houses = listOf(jupiterPos.house),
                    description = "Obstacles clear for you more often than they should, usually just before " +
                        "you give up.",
                    effects = "Jupiter looking after the house of intelligence and children gives good " +
                        "judgement about what to back, children who do well, and a run of " +
                        "last-minute reprieves. Money put behind a considered hunch tends to " +
                        "work. The risk is relying on the reprieve and skipping the preparation " +
                        "that earns it.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.JUPITER, "the obstacle clears and the news you were waiting for arrives"),
                    cancellationFactors = emptyList(),
                    nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_GANAPATI
                ))
            }
        }

        return yogas
    }

    // ==================== VENUS-BASED YOGAS ====================

    private fun evaluateVenusYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS } ?: return yogas

        // 1. Malavya Yoga is handled in MahapurushaYogaEvaluator - skip

        // 2. Bharathi Yoga - Venus exalted with Mercury aspect
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }
        if (YogaHelpers.isExalted(venusPos) && mercuryPos != null &&
            YogaHelpers.isAspecting(mercuryPos, venusPos)) {
            val strength = 80.0
            yogas.add(Yoga(
                name = "Bharathi Yoga",
                sanskritName = "भारती योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.VENUS, Planet.MERCURY),
                houses = listOf(venusPos.house),
                description = "You make things people remember, and you can talk about them too.",
                effects = "An exalted Venus with Mercury watching is the maker who can also present: " +
                    "performance, design, music, writing, anything where craft and articulacy " +
                    "both count. Recognition in a creative field is the classical promise. The " +
                    "exposure is needing the audience, so the work quietly starts being shaped by " +
                    "what gets applauded.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.VENUS, Planet.MERCURY, "the creative work finds its audience"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_BHARATHI_EXP
            ))
        }

        // 3. Kamini Yoga - Venus in own sign with Moon aspect
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if ((venusPos.sign == ZodiacSign.TAURUS || venusPos.sign == ZodiacSign.LIBRA) &&
            moonPos != null && (YogaHelpers.isAspecting(moonPos, venusPos) || YogaHelpers.areConjunct(moonPos, venusPos))) {
            val strength = 70.0
            yogas.add(Yoga(
                name = "Kamini Yoga",
                sanskritName = "कामिनी योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.VENUS, Planet.MOON),
                houses = listOf(venusPos.house),
                description = "You are easy to want, and you know it.",
                effects = "Venus in its own sign with the Moon involved gives charm that works without " +
                    "effort, a strong sense of how things should look, and a marriage that is " +
                    "usually a happy one. Beauty, fashion and hospitality all pay. The watch-out " +
                    "is coasting on being liked, and choosing the relationship that flatters over " +
                    "the one that fits.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.VENUS, Planet.MOON, "relationships and anything made to be looked at both come forward"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_KAMINI
            ))
        }

        // 4. Kalatra Yoga - Venus as 7th lord well-placed
        val lord7 = houseLords[7]
        if (lord7 == Planet.VENUS && venusPos.house in listOf(1, 4, 5, 7, 9, 10)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(venusPos))
            yogas.add(Yoga(
                name = "Kalatra Yoga",
                sanskritName = "कलत्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.VENUS),
                houses = listOf(venusPos.house),
                description = "Your marriage is likely to be one of the better things in your life.",
                effects = "Venus running your seventh house from a good position means a partner who is " +
                    "genuinely on your side, and who usually brings something concrete — money, " +
                    "contacts, stability. Business partnerships work on the same principle. The " +
                    "caution is outsourcing so much to the relationship that there is no separate " +
                    "life to return to.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.VENUS, "marriage and partnership matters come to the front"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_KALATRA
            ))
        }

        // 5. Mridanga Yoga - Venus in 7th with Jupiter aspect
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        if (venusPos.house == 7 && jupiterPos != null && YogaHelpers.isAspecting(jupiterPos, venusPos)) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Mridanga Yoga",
                sanskritName = "मृदंग योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.VENUS, Planet.JUPITER),
                houses = listOf(7),
                description = "You get known through the people you are seen with.",
                effects = "Venus in the house of others with Jupiter's blessing gives social " +
                    "prominence, a partner with substance, and often a musical or performing " +
                    "gift. Recognition here arrives through relationships rather than solo " +
                    "effort. The risk is a public life that depends on continuing to be included.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.VENUS, Planet.JUPITER, "the social and creative standing both rise"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_MRIDANGA
            ))
        }

        // 6. Shukra Yoga - Venus in 2nd or 11th strong
        if (venusPos.house in listOf(2, 11) && !YogaHelpers.isDebilitated(venusPos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(venusPos))
            yogas.add(Yoga(
                name = "Shukra Yoga",
                sanskritName = "शुक्र योग",
                category = YogaCategory.DHANA_YOGA,
                planets = listOf(Planet.VENUS),
                houses = listOf(venusPos.house),
                description = "Beauty is a business for you, not a hobby.",
                effects = "Venus in the money houses turns taste into income: art, luxury, hospitality, " +
                    "anything where how it looks and sounds is the product. Speech is part of the " +
                    "earning. The lifestyle tends to run at the level of the income rather than " +
                    "below it, and that last part is the risk.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.VENUS, "the earning through taste is at its best"),
                cancellationFactors = if (YogaHelpers.getCombustionFactor(venusPos, chart) < 0.7)
                    listOf("Venus sits too close to the Sun, so the taste is intact and the returns on it are thinner.")
                else emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_SHUKRA_DIGNITY
            ))
        }

        return yogas
    }

    // ==================== SATURN-BASED YOGAS ====================

    private fun evaluateSaturnYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN } ?: return yogas

        // 1. Sasa Yoga is handled in MahapurushaYogaEvaluator - skip

        // 2. Shrapit Yoga is handled in NegativeYogaEvaluator - skip

        // 3. Pravrajya Yoga (Saturn variant) - Saturn strong in 12th with spiritual combinations
        if (saturnPos.house == 12 && (YogaHelpers.isExalted(saturnPos) || YogaHelpers.isInOwnSign(saturnPos))) {
            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            if (jupiterPos != null && (jupiterPos.house in listOf(1, 5, 9) ||
                YogaHelpers.isAspecting(jupiterPos, saturnPos))) {
                val strength = 70.0
                yogas.add(Yoga(
                    name = "Pravrajya Yoga (Saturn)",
                    sanskritName = "प्रव्रज्या योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.SATURN, Planet.JUPITER),
                    houses = listOf(12),
                    description = "Part of your life is meant to be lived apart from everyone else.",
                    effects = "A strong Saturn in the house of withdrawal with Jupiter involved is the " +
                        "classical renunciation signature; in a modern life it usually reads as " +
                        "long stretches abroad, long stretches alone, and a practice you keep up " +
                        "without an audience. Discipline is how you get to whatever you mean by " +
                        "peace. The failure mode is calling avoidance a spiritual choice.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SATURN, Planet.JUPITER, "the pull towards withdrawal is strongest"),
                    cancellationFactors = listOf(
                        "For most people this arrives as a serious inner life rather than as actual renunciation."
                    )
                ))
            }
        }

        // 4. Shani Yoga - Saturn in 3rd, 6th, or 11th (Upachaya) strong
        if (saturnPos.house in listOf(3, 6, 11) && !YogaHelpers.isDebilitated(saturnPos)) {
            val strength = YogaHelpers.calculateYogaStrength(chart, listOf(saturnPos))
            yogas.add(Yoga(
                name = "Shani Yoga",
                sanskritName = "शनि योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.SATURN),
                houses = listOf(saturnPos.house),
                description = "Saturn is in one of the three houses where it does its best work: you win by " +
                    "not stopping.",
                effects = "Competition, service and long games all suit you — you outlast rather than " +
                    "outrun, and opponents lose interest before you do. Returns build with age " +
                    "instead of arriving in one piece. The cost is carrying more than you should " +
                    "and calling it responsibility.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SATURN, "the persistence starts paying, mostly after your mid-thirties"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_SHANI
            ))
        }

        // 5. Dur Yoga - Saturn in 8th house afflicted
        if (saturnPos.house == 8 && YogaHelpers.isDebilitated(saturnPos)) {
            val strength = 50.0
            yogas.add(Yoga(
                name = "Dur Yoga",
                sanskritName = "दुर् योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(Planet.SATURN),
                houses = listOf(8),
                description = "A weak Saturn in the eighth house: the body and the paperwork both need " +
                    "watching.",
                effects = "This is the placement behind long-running rather than dramatic problems — a " +
                    "chronic complaint, a slow dispute over an inheritance, a debt that will not " +
                    "close. It is managed rather than cured: regular medical care, clean " +
                    "paperwork, and no borrowing whose end you cannot see. Do that, and what it " +
                    "builds is a tolerance for difficulty that pays later.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(Planet.SATURN, "the maintenance matters most — book the appointment, read the contract"),
                cancellationFactors = listOf(
                    "Jupiter's aspect takes a great deal of this off.",
                    "Anything practised regularly — treatment, exercise, ritual — measurably reduces it."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_DUR
            ))
        }

        // 6. Ayush Yoga - Saturn in 1st, 5th, 9th, or 10th strong
        if (saturnPos.house in listOf(1, 5, 9, 10) &&
            (YogaHelpers.isExalted(saturnPos) || YogaHelpers.isInOwnSign(saturnPos))) {
            val strength = 75.0
            yogas.add(Yoga(
                name = "Ayush Yoga (Saturn)",
                sanskritName = "आयुष योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.SATURN),
                houses = listOf(saturnPos.house),
                description = "You are built for the long version: the second half of your life is the " +
                    "better half.",
                effects = "A strong, well-placed Saturn gives endurance, a long life, and authority " +
                    "that arrives with age rather than being granted early. You are the one still " +
                    "there when the faster starters have gone. The trade is a youth that felt " +
                    "slower than everybody else's.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SATURN, "the standing that comes with age arrives, mostly after thirty-six"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_AYUSH
            ))
        }

        return yogas
    }

    // ==================== RAHU-KETU YOGAS ====================

    private fun evaluateRahuKetuYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU }
        val ketuPos = chart.planetPositions.find { it.planet == Planet.KETU }

        // 1. Kala Sarpa Yoga is handled in NegativeYogaEvaluator - skip

        // 2. Rahu in good houses
        if (rahuPos != null) {
            // Rahu in 3rd, 6th, 10th, 11th - generally favorable
            if (rahuPos.house in listOf(3, 6, 10, 11)) {
                val strength = 65.0
                val effects = when (rahuPos.house) {
                    3 -> "You get where you are going by a route nobody recommended, and media, self-promotion and plain nerve are the vehicle. The cost is a habit of overstating, which works right up until someone checks."
                    6 -> "Opposition is where you are strongest: competition, litigation and health work all suit you, because you will go further than the other side is willing to. The cost is needing an enemy in order to feel useful."
                    10 -> "Your career rises suddenly, and rarely through the normal door — technology, foreign firms, anything new enough not to have gatekeepers yet. What arrives this fast can leave the same way, so bank it."
                    11 -> "Gains come at scale, through large networks, foreign money and audiences rather than clients. The cost is that the appetite grows with the income and never quite catches up."
                    else -> ""
                }
                yogas.add(Yoga(
                    name = "Rahu Upachaya Yoga",
                    sanskritName = "राहु उपचय योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.RAHU),
                    houses = listOf(rahuPos.house),
                    description = "Rahu sits in one of the houses where ambition is an asset rather than a " +
                        "liability.",
                    effects = effects,
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.RAHU, "the unconventional route opens"),
                    cancellationFactors = emptyList(),
                    nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_RAHU_UPACHAYA
                ))
            }

            // 3. Rahu with Jupiter - Modified Guru Chandala (already in NegativeYoga)
            // But if both are strong, can give unconventional spiritual path
            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            if (jupiterPos != null && YogaHelpers.areConjunct(rahuPos, jupiterPos) &&
                (YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos))) {
                val strength = 60.0
                yogas.add(Yoga(
                    name = "Vijnaana Yoga",
                    sanskritName = "विज्ञान योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.RAHU, Planet.JUPITER),
                    houses = listOf(rahuPos.house),
                    description = "You think in systems, and ideas other people find strange do not trouble " +
                        "you.",
                    effects = "Rahu with a strong Jupiter gives research ability and an appetite for " +
                        "the unorthodox — technology, innovation, foreign philosophies, anything " +
                        "where the established answer looks suspect. You are more often early " +
                        "than wrong. The risk is certainty without verification, because the " +
                        "unconventional idea feels true precisely because it is yours.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.RAHU, Planet.JUPITER, "the unorthodox line of work pays"),
                    cancellationFactors = listOf(
                        "Jupiter's judgement comes filtered through Rahu here, so the wisdom arrives in an unconventional shape — check it before acting on it."
                    ),
                    nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_VIJNAANA
                ))
            }
        }

        // 4. Ketu Yogas
        if (ketuPos != null) {
            // Ketu in 12th - Excellent for moksha
            if (ketuPos.house == 12) {
                val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
                val jupiterInfluence = jupiterPos != null &&
                    (YogaHelpers.isAspecting(jupiterPos, ketuPos) || jupiterPos.house in listOf(1, 5, 9))
                val strength = if (jupiterInfluence) 80.0 else 65.0
                yogas.add(Yoga(
                    name = "Moksha Yoga (Ketu)",
                    sanskritName = "मोक्ष योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.KETU),
                    houses = listOf(12),
                    description = "You are already half-detached from things other people are still " +
                        "chasing.",
                    effects = "Ketu in the house of letting go gives a genuine indifference to much of " +
                        "what motivates the people around you, and a real capacity for solitude " +
                        "or meditation. An interest in what came before this life is common. The " +
                        "failure mode is using detachment to dodge ordinary commitments and " +
                        "calling the dodge progress.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.KETU, "the pull away from the material is strongest"),
                    cancellationFactors = if (!jupiterInfluence)
                        listOf("Without Jupiter involved this reads more as withdrawal than as anything spiritual.")
                    else emptyList(),
                    nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_MOKSHA
                ))
            }

            // Ketu in 9th - Tapasvi nature
            if (ketuPos.house == 9) {
                val strength = 70.0
                yogas.add(Yoga(
                    name = "Tapasvi Yoga (Ketu)",
                    sanskritName = "तपस्वी योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.KETU),
                    houses = listOf(9),
                    description = "You have no patience for religion as an institution, and a real appetite " +
                        "for what is behind it.",
                    effects = "Ketu in the house of belief means you distrust doctrine and trust " +
                        "experience: practices, journeys and teachers you found yourself rather " +
                        "than were handed. Something here feels like remembering rather than " +
                        "learning. The cost is dismissing structure that would have saved you " +
                        "years.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.KETU, "the search stops being theoretical"),
                    cancellationFactors = emptyList(),
                    nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_TAPASVI
                ))
            }
        }

        return yogas
    }

    // ==================== DIGNITY PATTERN YOGAS ====================

    private fun evaluateDignityYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. Multiple Exaltations - 3+ planets exalted
        val exaltedPlanets = chart.planetPositions.filter { YogaHelpers.isExalted(it) }
        if (exaltedPlanets.size >= 3) {
            val strength = 85.0 + (exaltedPlanets.size - 3) * 5.0
            yogas.add(Yoga(
                name = "Uttama Grahas Yoga",
                sanskritName = "उत्तम ग्रह योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = exaltedPlanets.map { it.planet },
                houses = exaltedPlanets.map { it.house },
                description = "${exaltedPlanets.size} of your planets are exalted, so several parts of your " +
                    "life run at full strength.",
                effects = "Exaltation lets a planet be the best version of itself, so " +
                    "${YogaVoice.names(exaltedPlanets.map { it.planet })} deliver more than their " +
                    "house position alone would suggest. It usually shows as a life with several " +
                    "distinct areas of real competence. The trap is that it came easily enough " +
                    "that the first genuine obstacle is the one you handle worst.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(exaltedPlanets.map { it.planet }, "each of them delivers its best"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_UTTAMA_GRAHAS
            ))
        }

        // 2. Multiple Own Signs - 3+ planets in own sign
        val ownSignPlanets = chart.planetPositions.filter { YogaHelpers.isInOwnSign(it) }
        if (ownSignPlanets.size >= 3) {
            val strength = 80.0 + (ownSignPlanets.size - 3) * 4.0
            yogas.add(Yoga(
                name = "Swagraha Yoga",
                sanskritName = "स्वग्रह योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = ownSignPlanets.map { it.planet },
                houses = ownSignPlanets.map { it.house },
                description = "${ownSignPlanets.size} of your planets are at home in their own signs — you " +
                    "work with what you actually have.",
                effects = "A planet in its own sign is comfortable rather than brilliant, so " +
                    "${YogaVoice.names(ownSignPlanets.map { it.planet })} give steady returns and " +
                    "very few surprises. This is the signature of self-made rather than gifted: " +
                    "nothing arrives unasked, and nothing collapses either.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = true,
                activationPeriod = YogaVoice.window(ownSignPlanets.map { it.planet }, "their steadiness is most useful"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_SWAGRAHA
            ))
        }

        // 3. Multiple Debilitations - 3+ planets debilitated
        val debilitatedPlanets = chart.planetPositions.filter {
            YogaHelpers.isDebilitated(it) && !YogaHelpers.hasNeechaBhanga(it, chart)
        }
        if (debilitatedPlanets.size >= 3) {
            val strength = 55.0 + (debilitatedPlanets.size - 3) * 5.0
            yogas.add(Yoga(
                name = "Neecha Grahas Yoga",
                sanskritName = "नीच ग्रह योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = debilitatedPlanets.map { it.planet },
                houses = debilitatedPlanets.map { it.house },
                description = "${debilitatedPlanets.size} of your planets are debilitated, so several parts " +
                    "of your life run uphill.",
                effects = "A debilitated planet still delivers, it just charges more, so " +
                    "${YogaVoice.names(debilitatedPlanets.map { it.planet })} ask more of you " +
                    "than they do in other people's charts. What that builds is competence you " +
                    "can trust, because none of it was free. The risk is reading the difficulty " +
                    "as a verdict on you rather than as a price.",
                strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                strengthPercentage = strength.coerceIn(10.0, 100.0),
                isAuspicious = false,
                activationPeriod = YogaVoice.window(debilitatedPlanets.map { it.planet }, "the extra effort is required rather than optional"),
                cancellationFactors = listOf(
                    "A strong Jupiter aspecting any of them takes much of the weight off.",
                    "Neecha Bhanga — a strong lord of that sign — can cancel this outright, so check each planet before accepting the reading."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_NEECHA_GRAHAS
            ))
        }

        // 4. Vargottama - Planet in same sign in D1 and D9
        // This requires navamsha calculation
        chart.planetPositions.forEach { pos ->
            val d1Sign = pos.sign
            val d9Sign = YogaHelpers.getNavamshaSign(pos.longitude)

            if (d1Sign == d9Sign) {
                val baseStrength = YogaHelpers.calculateYogaStrength(chart, listOf(pos))
                val strength = baseStrength * 1.15
                yogas.add(Yoga(
                    name = "Vargottama ${pos.planet.displayName}",
                    sanskritName = "वर्गोत्तम ${pos.planet.displayName}",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(pos.planet),
                    houses = listOf(pos.house),
                    description = "${pos.planet.displayName} holds the same sign in both charts, so what it " +
                        "promises, it delivers.",
                    effects = "A vargottama planet behaves as though exalted: the parts of your life " +
                        "${pos.planet.displayName} governs are consistent, durable and unusually " +
                        "true to the description. Read anything this planet signifies with more " +
                        "confidence than the rest of the chart — including the parts you would " +
                        "rather were diluted.",
                    strength = YogaHelpers.strengthFromPercentage(strength.coerceIn(10.0, 100.0)),
                    strengthPercentage = strength.coerceIn(10.0, 100.0),
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(pos.planet, "it delivers at full strength"),
                    cancellationFactors = emptyList(),
                    nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_VARGOTTAMA_SPEC
                ))
            }
        }

        return yogas
    }

    // ==================== HOUSE POSITION YOGAS ====================

    private fun evaluateHousePositionYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // 1. Subhapati Yoga - All Kendras occupied by benefics only
        val benefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
        val kendras = listOf(1, 4, 7, 10)

        val planetsInKendras = chart.planetPositions.filter { it.house in kendras }
        val allKendrasBenefic = planetsInKendras.all { it.planet in benefics }

        if (planetsInKendras.size >= 3 && allKendrasBenefic) {
            val strength = YogaHelpers.calculateYogaStrength(chart, planetsInKendras)
            yogas.add(Yoga(
                name = "Subhapati Yoga",
                sanskritName = "शुभपति योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = planetsInKendras.map { it.planet },
                houses = planetsInKendras.map { it.house },
                description = "Only benefics stand on the four pillars of your chart: the structure of your " +
                    "life is kind.",
                effects = "Health, peace of mind and an environment that supports rather than obstructs " +
                    "are the classical returns, and serious trouble tends to be diverted before " +
                    "it reaches you. It is protection rather than propulsion — it keeps a floor " +
                    "under you. The cost is a low tolerance for difficulty, from having had less " +
                    "practice at it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("the four pillars hold the whole way through, and benefic periods make it obvious"),
                cancellationFactors = emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_SUBHAPATI
            ))
        }

        // 2. Papa Kartari on specific houses
        val malefics = listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU, Planet.SUN)

        // Check Papa Kartari on 2nd house (wealth and speech)
        val planetsInH1 = chart.planetPositions.filter { it.house == 1 }
        val planetsInH3 = chart.planetPositions.filter { it.house == 3 }
        val maleficsIn1 = planetsInH1.any { it.planet in malefics }
        val maleficsIn3 = planetsInH3.any { it.planet in malefics }

        if (maleficsIn1 && maleficsIn3) {
            val strength = 55.0
            yogas.add(Yoga(
                name = "Dhana Papa Kartari",
                sanskritName = "धन पाप कर्तरी",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = (planetsInH1.filter { it.planet in malefics } +
                          planetsInH3.filter { it.planet in malefics }).map { it.planet },
                houses = listOf(1, 2, 3),
                description = "Your money house is squeezed from both sides, so what you earn is harder to " +
                    "keep.",
                effects = "Malefics either side of the second house press on savings, family and " +
                    "speech: income leaves faster than it should, family money comes with " +
                    "conditions, and what you say under pressure comes out sharper than you meant " +
                    "it. The answer is structural — save automatically, and do not negotiate " +
                    "while angry.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = "The periods of the malefics doing the squeezing are when the pressure on " +
                    "money and speech is worst.",
                cancellationFactors = listOf(
                    "Jupiter's aspect on the second house relieves most of this.",
                    "A strong second lord earns through it: the pressure stays, the shortfall does not."
                ),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_DHANA_PAPA_KARTARI
            ))
        }

        // 3. Trigraha Yoga - Three planets in one house
        val houseCounts = chart.planetPositions
            .filter { it.planet in listOf(Planet.SUN, Planet.MOON, Planet.MARS, Planet.MERCURY,
                                          Planet.JUPITER, Planet.VENUS, Planet.SATURN) }
            .groupBy { it.house }

        houseCounts.filter { it.value.size >= 3 }.forEach { (house, positions) ->
            val planets = positions.map { it.planet }
            val strength = YogaHelpers.calculateYogaStrength(chart, positions)
            val isAuspicious = house in listOf(1, 4, 5, 7, 9, 10, 11)

            yogas.add(Yoga(
                name = "Trigraha Yoga",
                sanskritName = "त्रिग्रह योग",
                category = if (isAuspicious) YogaCategory.SPECIAL_YOGA else YogaCategory.NEGATIVE_YOGA,
                planets = planets,
                houses = listOf(house),
                description = "${positions.size} planets stand together in one house, so one area of your " +
                    "life carries most of the weight.",
                effects = if (isAuspicious)
                    "Three drives pointed at the same part of life gives unusual focus, and the " +
                        "achievements that come with it — ${YogaVoice.names(planets)} all working the " +
                        "same ground. What it costs is breadth: this area gets your attention whether " +
                        "or not it currently deserves it."
                else
                    "This is concentration without agreement: ${YogaVoice.names(planets)} all pull on " +
                        "the same part of your life and they do not want the same thing, so the early " +
                        "decades can go on arguing. There is real power here once you decide which of " +
                        "them is in charge.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = isAuspicious,
                activationPeriod = YogaVoice.window(planets, "that one area of life takes over"),
                cancellationFactors = if (!isAuspicious)
                    listOf("A benefic aspect on the group settles the argument between them.")
                else emptyList(),
                nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_TRIGRAHA
            ))
        }

        // 4. Grahayuddha - Planetary War (planets within 1° of each other)
        val mainPlanets = chart.planetPositions.filter {
            it.planet in listOf(Planet.MARS, Planet.MERCURY, Planet.JUPITER, Planet.VENUS, Planet.SATURN)
        }

        for (i in mainPlanets.indices) {
            for (j in i + 1 until mainPlanets.size) {
                val distance = kotlin.math.abs(mainPlanets[i].longitude - mainPlanets[j].longitude)
                val normalizedDistance = if (distance > 180) 360 - distance else distance

                if (mainPlanets[i].sign == mainPlanets[j].sign && normalizedDistance <= 1.0) {
                    val brightnessRank = mapOf(
                        Planet.VENUS to 5,
                        Planet.JUPITER to 4,
                        Planet.MARS to 3,
                        Planet.MERCURY to 2,
                        Planet.SATURN to 1
                    )
                    val winner = when {
                        kotlin.math.abs(mainPlanets[i].latitude - mainPlanets[j].latitude) >= 0.01 -> if (mainPlanets[i].latitude > mainPlanets[j].latitude) mainPlanets[i] else mainPlanets[j]
                        (brightnessRank[mainPlanets[i].planet] ?: 0) > (brightnessRank[mainPlanets[j].planet] ?: 0) -> mainPlanets[i]
                        (brightnessRank[mainPlanets[j].planet] ?: 0) > (brightnessRank[mainPlanets[i].planet] ?: 0) -> mainPlanets[j]
                        kotlin.math.abs(mainPlanets[i].speed) < kotlin.math.abs(mainPlanets[j].speed) -> mainPlanets[i]
                        else -> mainPlanets[j]
                    }
                    val loser = if (winner == mainPlanets[i]) mainPlanets[j] else mainPlanets[i]

                    val strength = 45.0
                    yogas.add(Yoga(
                        name = "Grahayuddha",
                        sanskritName = "ग्रहयुद्ध",
                        category = YogaCategory.NEGATIVE_YOGA,
                        planets = listOf(mainPlanets[i].planet, mainPlanets[j].planet),
                        houses = listOf(mainPlanets[i].house),
                        description = "${mainPlanets[i].planet.displayName} and " +
                            "${mainPlanets[j].planet.displayName} are close enough to be " +
                            "fighting, and one of them loses.",
                        effects = "${winner.planet.displayName} takes the strength and " +
                            "${loser.planet.displayName} gives up most of what it would otherwise " +
                            "deliver, so read anything ${loser.planet.displayName} governs in " +
                            "your chart at a discount, and expect friction wherever the two " +
                            "overlap. This is a weakened planet rather than a permanent verdict — " +
                            "it can be supported.",
                        strength = YogaHelpers.strengthFromPercentage(strength),
                        strengthPercentage = strength,
                        isAuspicious = false,
                        activationPeriod = YogaVoice.window(winner.planet, loser.planet, "the argument between them is most audible"),
                        cancellationFactors = listOf(
                            "${winner.planet.displayName} is unaffected — it won.",
                            "${loser.planet.displayName} is the one to support: strengthen it deliberately rather than expecting it to hold."
                        ),
                        nameKey = com.jyotish.sakha.core.common.StringKeyYogaExpanded.YOGA_GRAHAYUDDHA
                    ))
                }
            }
        }

        return yogas
    }
}
