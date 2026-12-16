package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Sannyasa & Moksha Yoga Evaluator - Renunciation and Spiritual Liberation Combinations
 *
 * This evaluator handles yogas related to spiritual advancement, renunciation,
 * detachment, and ultimate liberation (moksha). These yogas indicate souls
 * inclined toward the spiritual path and higher consciousness.
 *
 * Categories covered:
 * 1. Classical Sannyasa Yogas - Formal renunciation combinations (BPHS Chapter 79)
 * 2. Moksha Yogas - Liberation-oriented combinations
 * 3. Pravrajya Yogas - Ascetic/monastic combinations
 * 4. Spiritual Ketu Yogas - Ketu-based detachment patterns
 * 5. 12th House Yogas - Transcendence and liberation
 * 6. Saturn-Moon Yogas - Detachment and renunciation
 * 7. Multiple Planet Conjunctions for Sannyasa
 * 8. Nakshatra-based Spiritual Yogas
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS), Chapters 79-80
 * - Phaladeepika, Chapter 27
 * - Jataka Parijata, Chapter 15
 * - Saravali, Chapter 51
 * - Brihat Jataka, Chapter 15
 *
 * Note: These yogas indicate spiritual inclination. They must be evaluated
 * alongside the overall chart for accurate interpretation.
 *
 * @author JyotishSakha
 */
class SannyasaMokshaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.SPECIAL_YOGA

    override fun evaluate(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val houseLords = YogaHelpers.getHouseLords(ascendantSign)

        // 1. Classical Sannyasa Yogas
        yogas.addAll(evaluateClassicalSannyasaYogas(chart, houseLords))

        // 2. Moksha Yogas - Liberation combinations
        yogas.addAll(evaluateMokshaYogas(chart, houseLords))

        // 3. Pravrajya Yogas - Ascetic patterns
        yogas.addAll(evaluatePravrajyaYogas(chart, houseLords))

        // 4. Ketu-based Spiritual Yogas
        yogas.addAll(evaluateKetuSpiritualYogas(chart, houseLords))

        // 5. 12th House Spiritual Yogas
        yogas.addAll(evaluate12thHouseYogas(chart, houseLords))

        // 6. Saturn-Moon Detachment Yogas
        yogas.addAll(evaluateSaturnMoonYogas(chart, houseLords))

        // 7. Jupiter Spiritual Yogas
        yogas.addAll(evaluateJupiterSpiritualYogas(chart, houseLords))

        // 8. Neptune-like Transcendence Patterns
        yogas.addAll(evaluateTranscendenceYogas(chart, houseLords))

        return yogas
    }

    // ==================== CLASSICAL SANNYASA YOGAS ====================

    private fun evaluateClassicalSannyasaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Classical Sannyasa Yoga - 4+ planets in one house including 10th lord
        val planetsByHouse = chart.planetPositions.groupBy { it.house }
        val lord10 = houseLords[10]

        for ((house, planets) in planetsByHouse) {
            if (planets.size >= 4) {
                val includes10thLord = planets.any { it.planet == lord10 }
                val planetNames = planets.map { it.planet }

                // Determine the type of sannyasa based on strongest planet
                val sannyasaType = determineSannyasaType(planets)

                if (includes10thLord) {
                    yogas.add(Yoga(
                        name = "Sannyasa Yoga (Classical)",
                        sanskritName = "संन्यास योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = planetNames,
                        houses = listOf(house),
                        description = "${planets.size} planets including your career lord sit in one house: " +
                            "your work is a calling or nothing.",
                        effects = "The classical reading of this is formal renunciation, and in most " +
                            "modern lives it arrives as something adjacent — work you cannot " +
                            "treat as a job, a real indifference to what things pay, and a " +
                            "philosophical turn that your family did not see coming. Worldly " +
                            "pursuits do not so much fail here as stop mattering. The risk is " +
                            "using detachment to avoid an ordinary obligation and calling it a " +
                            "vocation.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = "Rahu and Saturn periods are when the pull away from ordinary life is " +
                            "strongest.",
                        cancellationFactors = listOf(
                            "Strong second and seventh lords hold you in the world — this is usually what delays it.",
                            "Benefic aspects keep you in ordinary life with the inner orientation intact, which is the common outcome."
                        )
                    ))
                }

                // General stellium with spiritual implications
                if (planets.size >= 4 && !includes10thLord) {
                    yogas.add(Yoga(
                        name = "$sannyasaType Pravrajya Yoga",
                        sanskritName = "${sannyasaType}प्रव्रज्या योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = planetNames,
                        houses = listOf(house),
                        description = "${planets.size} planets sit together in one house: your life has one " +
                            "subject.",
                        effects = "Concentration this narrow gives unusual focus and very little " +
                            "breadth — ${getHouseSignifications(house)} takes almost everything " +
                            "you have, and the spiritual turn in this pattern, when it comes, " +
                            "comes through that same door rather than away from it. What it costs " +
                            "is the rest of the chart: areas with nothing in them get borrowed " +
                            "attention at best.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 75.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(planetNames, "that one subject takes over completely"),
                        cancellationFactors = listOf(
                            "Material planets in the group redirect this toward worldly achievement rather than withdrawal.",
                            "Benefics among them soften how the concentration is experienced."
                        )
                    ))
                }
            }
        }

        // Specific Sannyasa Yoga - Moon alone in Navamsha conjunct Saturn, aspected by Mars
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }

        if (moonPos != null && saturnPos != null && marsPos != null) {
            val moonSaturnConjunct = YogaHelpers.areConjunct(moonPos, saturnPos)
            val marsAspectsMoon = YogaHelpers.isAspecting(marsPos, moonPos)

            if (moonSaturnConjunct && marsAspectsMoon) {
                yogas.add(Yoga(
                    name = "Parivraja Yoga",
                    sanskritName = "परिव्रज योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.MOON, Planet.SATURN, Planet.MARS),
                    houses = listOf(moonPos.house, marsPos.house),
                    description = "Moon with Saturn under Mars's aspect — the classical wandering-ascetic " +
                        "combination.",
                    effects = "What this describes is someone who cannot be held by a place: home does " +
                        "not hold, family ties loosen, and simplicity is a preference rather than " +
                        "a sacrifice. Journeys in this pattern are the point rather than the " +
                        "interruption. The honest caution is that leaving is easier for you than " +
                        "staying, and not every departure is a spiritual one.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 75.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SATURN, Planet.MOON, "the pull to leave is strongest"),
                    cancellationFactors = listOf(
                        "Jupiter's aspect turns this into teaching rather than departure.",
                        "A strong Venus keeps enough attachment to hold you in ordinary life."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== MOKSHA YOGAS ====================

    private fun evaluateMokshaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val lord1 = houseLords[1]
        val lord4 = houseLords[4]
        val lord5 = houseLords[5]
        val lord9 = houseLords[9]
        val lord10 = houseLords[10]
        val lord12 = houseLords[12]

        // Moksha Trikona Lords connection (4, 8, 12)
        val lord8 = houseLords[8]
        val lord4Pos = if (lord4 != null) chart.planetPositions.find { it.planet == lord4 } else null
        val lord8Pos = if (lord8 != null) chart.planetPositions.find { it.planet == lord8 } else null
        val lord12Pos = if (lord12 != null) chart.planetPositions.find { it.planet == lord12 } else null

        // Check for Moksha Trikona lord connections
        if (lord4Pos != null && lord8Pos != null && lord12Pos != null) {
            val connected = (YogaHelpers.areConjunct(lord4Pos, lord8Pos) ||
                    YogaHelpers.areConjunct(lord4Pos, lord12Pos) ||
                    YogaHelpers.areConjunct(lord8Pos, lord12Pos))

            if (connected) {
                yogas.add(Yoga(
                    name = "Moksha Trikona Yoga",
                    sanskritName = "मोक्ष त्रिकोण योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOfNotNull(lord4, lord8, lord12).distinct(),
                    houses = listOf(4, 8, 12),
                    description = "The lords of your three liberation houses are linked: the question of " +
                        "what it is all for is not optional for you.",
                    effects = "Home, transformation and dissolution all connected gives real capacity " +
                        "for the inward work — you go deeper in meditation than most people " +
                        "reach, and the arc from life through loss to release is something you " +
                        "understand rather than fear. The warning attached to it is specific: " +
                        "without an actual practice, the same wiring produces anxiety instead of " +
                        "depth.",
                    strength = YogaStrength.VERY_STRONG,
                    strengthPercentage = 85.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord12!!, "the inward work comes to a head"),
                    cancellationFactors = listOf(
                        "This pattern requires a practice — that is not advice here, it is the condition.",
                        "Without one it turns inward as anxiety rather than depth."
                    )
                ))
            }
        }

        // Ketu in 12th - Natural Moksha indicator
        val ketuPos = chart.planetPositions.find { it.planet == Planet.KETU }
        if (ketuPos?.house == 12) {
            val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
            val jupiterAspect = jupiterPos?.let { YogaHelpers.isAspecting(it, ketuPos) } == true

            val strength = if (jupiterAspect) 90.0 else 80.0

            yogas.add(Yoga(
                name = "Ketu Moksha Yoga",
                sanskritName = "केतु मोक्ष योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOfNotNull(Planet.KETU, if (jupiterAspect) Planet.JUPITER else null),
                houses = listOf(12),
                description = "Ketu sits in your house of release${if (jupiterAspect) " with Jupiter watching it" else ""}: " +
                    "you are already halfway out.",
                effects = "This is one of the most genuinely spiritual placements in the chart — " +
                    "meditation comes without being taught, intuition arrives without reasoning, " +
                    "and the material world holds noticeably less grip on you than on the people " +
                    "around you. Something here feels remembered rather than learned. The " +
                    "exposure is meaninglessness: ordinary life goes flat in this placement " +
                    "unless it is pointed at something.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.KETU, "the seeking intensifies"),
                cancellationFactors = listOf(
                    "One of the most spiritual placements there is — little offsets it.",
                    "Ordinary life feels thin here without something to aim the detachment at."
                )
            ))
        }

        // Moksha Yoga - Jupiter in 9th, 10th lord in 5th or trikona
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null

        if (jupiterPos?.house == 9 && lord10Pos != null && lord10Pos.house in listOf(1, 5, 9)) {
            yogas.add(Yoga(
                name = "Dharma Moksha Yoga",
                sanskritName = "धर्म मोक्ष योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER, lord10!!),
                houses = listOf(9, lord10Pos.house),
                description = "Jupiter sits in your fortune house with your career lord well placed: the " +
                    "work is the practice.",
                effects = "Liberation here comes through action rather than withdrawal — what you do " +
                    "for a living carries the whole thing, and the career and the conscience are " +
                    "the same project. A teacher matters in this pattern, usually one who arrives " +
                    "rather than one you sought. What it will not survive is work you cannot " +
                    "defend; the mechanism is conditional on that.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 80.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the work and the meaning line up"),
                cancellationFactors = listOf(
                    "This is conditional on the work being defensible — that is the whole mechanism.",
                    "Work you have to justify blocks it rather than delaying it."
                )
            ))
        }

        // 9th and 12th lord exchange or conjunction
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null

        if (lord9Pos != null && lord12Pos != null) {
            val exchange = lord9Pos.house == 12 && lord12Pos.house == 9
            val conjunct = YogaHelpers.areConjunct(lord9Pos, lord12Pos)

            if (exchange || conjunct) {
                yogas.add(Yoga(
                    name = "Bhagya Moksha Yoga",
                    sanskritName = "भाग्य मोक्ष योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOfNotNull(lord9, lord12).distinct(),
                    houses = listOf(lord9Pos.house, lord12Pos.house).distinct(),
                    description = "Your fortune lord and your release lord are joined: luck runs through " +
                        "letting go.",
                    effects = "Fortune here does not arrive by holding on — it comes through journeys, " +
                        "through retreat, through spending on things that return nothing " +
                        "measurable. Ashram life and long travel suit you literally. Meditation " +
                        "is favoured in a way that is unusual to see in a chart. The limit is " +
                        "worldly: this pattern does not much reward accumulation.",
                    strength = YogaStrength.STRONG,
                    strengthPercentage = 80.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord9!!, lord12!!, "the fortune and the withdrawal arrive together"),
                    cancellationFactors = listOf(
                        "Among the most favourable patterns for an inner life.",
                        "It requires actual practice to deliver — the placement alone does nothing."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== PRAVRAJYA YOGAS ====================

    private fun evaluatePravrajyaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Pravrajya Yoga Type 1 - Moon in last drekkana of sign, Saturn aspecting
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }

        if (moonPos != null && saturnPos != null) {
            val moonDegreeInSign = moonPos.longitude % 30
            val isLastDrekkana = moonDegreeInSign >= 20.0
            val saturnAspects = YogaHelpers.isAspecting(saturnPos, moonPos)

            if (isLastDrekkana && saturnAspects) {
                yogas.add(Yoga(
                    name = "Chandra Pravrajya Yoga",
                    sanskritName = "चन्द्र प्रव्रज्या योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.MOON, Planet.SATURN),
                    houses = listOf(moonPos.house, saturnPos.house),
                    description = "Your Moon sits in the last third of its sign with Saturn watching: " +
                        "detachment arrives by disappointment.",
                    effects = "The emotional withdrawal in this pattern is earned rather than chosen — " +
                        "something does not work out, and what is left afterwards is a steadiness " +
                        "you would not have built voluntarily. It tends to arrive late rather " +
                        "than early. The reading worth keeping is that the suffering is the " +
                        "mechanism here, not the punishment.",
                    strength = YogaStrength.MODERATE,
                    strengthPercentage = 65.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SATURN, Planet.MOON, "the detachment sets in"),
                    cancellationFactors = listOf(
                        "Jupiter's aspect turns this into teaching rather than withdrawal.",
                        "A strong Venus keeps the worldly ties intact."
                    )
                ))
            }
        }

        // Pravrajya Yoga Type 2 - Lord of sign Moon is in, conjunct Saturn and aspected by Mars
        if (moonPos != null && saturnPos != null) {
            val moonSignLord = YogaHelpers.getSignLord(ZodiacSign.fromLongitude(moonPos.longitude))
            val moonSignLordPos = chart.planetPositions.find { it.planet == moonSignLord }
            val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }

            if (moonSignLordPos != null && marsPos != null) {
                val signLordSaturnConjunct = YogaHelpers.areConjunct(moonSignLordPos, saturnPos)
                val marsAspects = YogaHelpers.isAspecting(marsPos, moonSignLordPos)

                if (signLordSaturnConjunct && marsAspects) {
                    yogas.add(Yoga(
                        name = "Rashi Pravrajya Yoga",
                        sanskritName = "राशि प्रव्रज्या योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(moonSignLord, Planet.SATURN, Planet.MARS),
                        houses = listOf(moonSignLordPos.house),
                        description = "The lord of your Moon's sign sits with Saturn under Mars's aspect: " +
                            "your mind was disciplined by force.",
                        effects = "What governs your emotional life is under pressure here, so the " +
                            "detachment is not a choice you made — it was installed by " +
                            "circumstance, usually a hard one. What comes out of it is genuine " +
                            "austerity and a wisdom that is hard to argue with. The order " +
                            "matters: this is difficult first and useful afterwards, and the gap " +
                            "between the two can be years.",
                        strength = YogaStrength.MODERATE,
                        strengthPercentage = 60.0,
                        isAuspicious = true,
                        activationPeriod = "The periods of your Moon's sign lord are when this is most active.",
                        cancellationFactors = listOf(
                            "This is difficult before it is liberating — the sequence is the mechanism.",
                            "Jupiter's influence makes the processing survivable."
                        )
                    ))
                }
            }
        }

        // Ascetic Yoga - Sun, Moon, Saturn, and Mars all in one sign
        val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
        val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }

        if (sunPos != null && moonPos != null && saturnPos != null && marsPos != null) {
            val sameHouse = sunPos.house == moonPos.house &&
                    moonPos.house == saturnPos.house &&
                    saturnPos.house == marsPos.house

            if (sameHouse) {
                yogas.add(Yoga(
                    name = "Tapasvi Yoga",
                    sanskritName = "तपस्वी योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.SUN, Planet.MOON, Planet.SATURN, Planet.MARS),
                    houses = listOf(sunPos.house),
                    description = "Sun, Moon, Saturn and Mars all in one house: everything in you is " +
                        "pointed at the same fire.",
                    effects = "Four planets including both malefics in one place gives a genuine " +
                        "capacity for austerity — you can put yourself through things other " +
                        "people cannot, and the discipline burns off more than it costs. " +
                        "Meditation here is powerful rather than pleasant. The warning is " +
                        "unambiguous: this much concentrated heat with nowhere to go turns " +
                        "destructive, usually inward.",
                    strength = YogaStrength.VERY_STRONG,
                    strengthPercentage = 85.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.SATURN, Planet.MARS, "the capacity for hard practice is at its highest"),
                    cancellationFactors = listOf(
                        "This needs a demanding practice to run through — it does not idle.",
                        "Without discipline the same energy turns destructive."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== KETU SPIRITUAL YOGAS ====================

    private fun evaluateKetuSpiritualYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val ketuPos = chart.planetPositions.find { it.planet == Planet.KETU } ?: return yogas
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }

        // Ketu-Jupiter conjunction - Guru-Chandala/Ganesha Yoga depending on sign
        if (jupiterPos != null && YogaHelpers.areConjunct(ketuPos, jupiterPos)) {
            val isJupiterStrong = YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos)

            if (isJupiterStrong) {
                yogas.add(Yoga(
                    name = "Ganesha Yoga",
                    sanskritName = "गणेश योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.KETU, Planet.JUPITER),
                    houses = listOf(ketuPos.house),
                    description = "Ketu sits with a dignified Jupiter: you understand things you were never " +
                        "taught.",
                    effects = "Obstacles clear ahead of you in this combination, often just before you " +
                        "were going to give up, and the understanding of texts and traditions " +
                        "arrives faster than the study accounts for. Teaching tends to find you. " +
                        "It is a genuinely powerful spiritual combination, and the only thing " +
                        "that spoils it is using the insight for something small.",
                    strength = YogaStrength.VERY_STRONG,
                    strengthPercentage = 85.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.JUPITER, Planet.KETU, "the understanding breaks open"),
                    cancellationFactors = listOf(
                        "A strong combination on its own terms — check Jupiter's dignity to read the strength.",
                        "It is conditional on what the insight gets used for."
                    )
                ))
            } else {
                yogas.add(Yoga(
                    name = "Guru Chandala Yoga (Spiritual)",
                    sanskritName = "गुरु चण्डाल योग (आध्यात्मिक)",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(Planet.KETU, Planet.JUPITER),
                    houses = listOf(ketuPos.house),
                    description = "Ketu sits with Jupiter: you do not accept a teaching because it is the " +
                        "teaching.",
                    effects = "This is the combination behind genuine religious dissent — you question " +
                        "the orthodox version, follow teachers your community would not choose, " +
                        "and sometimes end up reforming the thing you were raised in. The " +
                        "scepticism is honest rather than lazy. The cost is dismissing structure " +
                        "that would have saved you a decade of working it out yourself.",
                    strength = YogaStrength.MODERATE,
                    strengthPercentage = 65.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.JUPITER, Planet.KETU, "the questioning does its work"),
                    cancellationFactors = listOf(
                        "Which house and sign this falls in changes it considerably — read those before judging it.",
                        "The questioning is what liberates here, provided it does not stop at questioning."
                    )
                ))
            }
        }

        // Ketu in 9th house - Spiritual Ketu
        if (ketuPos.house == 9) {
            yogas.add(Yoga(
                name = "Dharma Ketu Yoga",
                sanskritName = "धर्म केतु योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.KETU),
                houses = listOf(9),
                description = "Ketu sits in your house of belief: you had to find your own answers.",
                effects = "The religion you were raised in does not hold you here, and the one you " +
                    "arrive at is reconstructed from your own experience — pilgrimage and travel " +
                    "do more for you than doctrine. A teacher usually appears unannounced. Your " +
                    "father is often distant in this pattern, or present in a way that is hard to " +
                    "use.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.KETU, "the search stops being theoretical"),
                cancellationFactors = listOf(
                    "Unconventional religious views are the norm here rather than a deviation.",
                    "The distance from your father is part of the same pattern."
                )
            ))
        }

        // Ketu in 4th - Detachment from home/heart
        if (ketuPos.house == 4) {
            yogas.add(Yoga(
                name = "Griha Vairagya Yoga",
                sanskritName = "गृह वैराग्य योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.KETU),
                houses = listOf(4),
                description = "Ketu sits in your house of home: where you are from does not hold you.",
                effects = "Domestic life is oddly weightless here — you can be comfortable anywhere and " +
                    "attached to nowhere, and living away from where you started is common. The " +
                    "advantage is real: your peace of mind does not depend on your circumstances. " +
                    "The failure mode is rootlessness, and the only thing that distinguishes the " +
                    "two is whether you have a practice.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 65.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.KETU, "the distance from home opens up, physically or otherwise"),
                cancellationFactors = listOf(
                    "Without a practice this reads as rootlessness rather than freedom.",
                    "Jupiter's aspect supplies the contentment this needs."
                )
            ))
        }

        // Ketu-Moon conjunction - Psychic/Spiritual sensitivity
        if (moonPos != null && YogaHelpers.areConjunct(ketuPos, moonPos)) {
            yogas.add(Yoga(
                name = "Chandra Ketu Moksha Yoga",
                sanskritName = "चन्द्र केतु मोक्ष योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.KETU, Planet.MOON),
                houses = listOf(ketuPos.house),
                description = "Ketu sits with your Moon: your emotional patterns keep dissolving before " +
                    "they set.",
                effects = "Sensitivity here goes well past the ordinary — you pick up what is in a " +
                    "room, you dream vividly, and some of what surfaces feels older than this " +
                    "life. Attachment does not stick. That openness is a real gift and it is also " +
                    "why a practice is not optional: without one, the same wiring leaves you " +
                    "ungrounded rather than perceptive.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.KETU, Planet.MOON, "the sensitivity is at its highest and most in need of grounding"),
                cancellationFactors = listOf(
                    "This requires grounding — a daily practice is the load-bearing part.",
                    "Jupiter's aspect steadies it considerably."
                )
            ))
        }

        return yogas
    }

    // ==================== 12TH HOUSE SPIRITUAL YOGAS ====================

    private fun evaluate12thHouseYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val planetsIn12 = chart.planetPositions.filter { it.house == 12 }
        val lord12 = houseLords[12]
        val lord12Pos = if (lord12 != null) chart.planetPositions.find { it.planet == lord12 } else null

        // Jupiter in 12th - Classical spiritual placement
        val jupiterIn12 = planetsIn12.find { it.planet == Planet.JUPITER }
        if (jupiterIn12 != null) {
            val isStrong = YogaHelpers.isExalted(jupiterIn12) || YogaHelpers.isInOwnSign(jupiterIn12)
            val strength = if (isStrong) 90.0 else 80.0

            yogas.add(Yoga(
                name = "Guru Vyaya Yoga",
                sanskritName = "गुरु व्यय योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(12),
                description = "Jupiter sits in your house of release${if (isStrong) " and does it in dignity" else ""}: " +
                    "solitude is where you are looked after.",
                effects = "This is the best thing that can happen to the twelfth house — what leaves " +
                    "goes somewhere worth going, the money you spend on retreat and charity comes " +
                    "back as something other than money, and you are protected specifically when " +
                    "alone. Foreign and spiritual connections run together. It removes most of " +
                    "what the twelfth house otherwise costs.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the solitude becomes productive rather than empty"),
                cancellationFactors = listOf(
                    "One of the best twelfth-house placements there is.",
                    "It protects against the ordinary twelfth-house losses rather than merely balancing them."
                )
            ))
        }

        // Venus in 12th - Bed pleasures and spiritual love
        val venusIn12 = planetsIn12.find { it.planet == Planet.VENUS }
        if (venusIn12 != null) {
            yogas.add(Yoga(
                name = "Shukra Vyaya Yoga",
                sanskritName = "शुक्र व्यय योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.VENUS),
                houses = listOf(12),
                description = "Venus sits in your house of retreat: you love things you cannot hold.",
                effects = "Devotion is the natural mode here — feeling directed at something that does " +
                    "not answer back, which is what bhakti means and also what a great deal of " +
                    "art comes out of. Pleasure taken in private suits you better than pleasure " +
                    "taken publicly. Relationships across distance recur. The cost is spending on " +
                    "comfort as a substitute for the thing itself.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.VENUS, "the devotional and romantic life both come forward"),
                cancellationFactors = listOf(
                    "Strong for devotional practice specifically.",
                    "Unaimed, the same appetite exhausts itself on comfort."
                )
            ))
        }

        // Multiple planets in 12th
        if (planetsIn12.size >= 3) {
            yogas.add(Yoga(
                name = "Vyaya Sthana Yoga",
                sanskritName = "व्यय स्थान योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = planetsIn12.map { it.planet },
                houses = listOf(12),
                description = "${planetsIn12.size} planets sit in your house of release: much of your life " +
                    "happens out of sight.",
                effects = "The twelfth house takes things away and gives back in a currency that is " +
                    "hard to count — foreign places, hospitals and ashrams, solitude, and karma " +
                    "that predates you. This much weight there means a life genuinely oriented " +
                    "away from accumulation. Aimed, it is depth; unaimed, it is loss and " +
                    "confusion, and the chart does not choose which.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = "The periods of the planets in your twelfth house bring the major turnings of " +
                    "the inner life.",
                cancellationFactors = listOf(
                    "Aimed at something, this is depth; unaimed, it is straightforward loss.",
                    "What you choose to do with the solitude decides which."
                )
            ))
        }

        // 12th lord in 9th - Bhagya through spirituality
        if (lord12Pos != null && lord12Pos.house == 9) {
            yogas.add(Yoga(
                name = "Vyayesh Bhagya Yoga",
                sanskritName = "व्ययेश भाग्य योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lord12!!),
                houses = listOf(9),
                description = "Your release lord sits in your fortune house: giving things up is what " +
                    "brings you luck.",
                effects = "The fortune in this pattern runs through spending rather than saving — " +
                    "charity, pilgrimage, the money put behind something with no return. Teachers " +
                    "arrive. Living abroad or in a community suits you. It is genuinely " +
                    "favourable and it will not produce a balance sheet you can show anybody.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord12, "the fortune arrives through what you let go of"),
                cancellationFactors = listOf(
                    "Strong for an inner life and indifferent to accumulation.",
                    "The spending here is the mechanism rather than the leak."
                )
            ))
        }

        return yogas
    }

    // ==================== SATURN-MOON DETACHMENT YOGAS ====================

    private fun evaluateSaturnMoonYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON } ?: return yogas
        val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN } ?: return yogas

        // Saturn-Moon conjunction - Vairagya Yoga
        if (YogaHelpers.areConjunct(moonPos, saturnPos)) {
            val jupiterAspect = chart.planetPositions.find { it.planet == Planet.JUPITER }
                ?.let { YogaHelpers.isAspecting(it, moonPos) } == true

            yogas.add(Yoga(
                name = "Vairagya Yoga",
                sanskritName = "वैराग्य योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON, Planet.SATURN),
                houses = listOf(moonPos.house),
                description = "Moon with Saturn — the classical detachment pairing.",
                effects = "Feeling is disciplined here before it is expressed, so you are serious, " +
                    "reliable, and hard to reach on an ordinary day. Low moods run long and turn " +
                    "into understanding rather than damage, which is the whole point of this " +
                    "combination. Your mother was often distant, unwell or lost early. The " +
                    "philosophical calm at the end of it is real and it is expensive.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SATURN, Planet.MOON, "the detachment is at its most active"),
                cancellationFactors = listOf(
                    if (jupiterAspect) "Jupiter aspects this, which supplies both the perspective and the protection."
                    else "Jupiter's aspect is what this is missing — without it the processing takes much longer.",
                    "A practice is what turns the suffering into something usable."
                )
            ))
        }

        // Saturn aspects Moon - lesser but still significant
        if (!YogaHelpers.areConjunct(moonPos, saturnPos) && YogaHelpers.isAspecting(saturnPos, moonPos)) {
            yogas.add(Yoga(
                name = "Shani Drishti Chandra Yoga",
                sanskritName = "शनि दृष्टि चन्द्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.SATURN, Planet.MOON),
                houses = listOf(moonPos.house, saturnPos.house),
                description = "Saturn watches your Moon from a distance: feeling is managed rather than " +
                    "expressed.",
                effects = "There is real discipline in your emotional life here — you take feelings " +
                    "seriously, you do not act on them quickly, and satisfaction arrives late " +
                    "rather than not at all. Responsibility sits heavily. That same structure is " +
                    "exactly what makes long meditation practicable for you, which is the upside " +
                    "of the same wiring.",
                strength = YogaStrength.MODERATE,
                strengthPercentage = 60.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.SATURN, "the emotional discipline is most tested and most useful"),
                cancellationFactors = listOf(
                    "An aspect is milder than a conjunction, so read this at lower intensity.",
                    "The discipline it gives is directly useful for practice."
                )
            ))
        }

        // Moon in Saturn's signs (Capricorn/Aquarius) - Moksha potential
        val moonSign = ZodiacSign.fromLongitude(moonPos.longitude)
        if (moonSign == ZodiacSign.CAPRICORN || moonSign == ZodiacSign.AQUARIUS) {
            val isDebilitated = moonSign == ZodiacSign.CAPRICORN && moonPos.longitude % 30 <= 3 // Near exact debilitation

            yogas.add(Yoga(
                name = "Shani Rashi Chandra Yoga",
                sanskritName = "शनि राशि चन्द्र योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.MOON),
                houses = listOf(moonPos.house),
                description = "Your Moon sits in one of Saturn's signs${if (isDebilitated) ", and debilitated there" else ""}: " +
                    "you feel practically.",
                effects = "Emotion here comes out as duty rather than as expression — you carry other " +
                    "people's feelings competently and rarely announce your own. Detachment " +
                    "develops on its own, without needing a philosophy behind it. Public service " +
                    "suits you. The cost is that nobody asks how you are, because you have never " +
                    "given them a reason to.",
                strength = if (isDebilitated) YogaStrength.WEAK else YogaStrength.MODERATE,
                strengthPercentage = if (isDebilitated) 40.0 else 60.0,
                isAuspicious = !isDebilitated,
                activationPeriod = YogaVoice.window(Planet.MOON, "the practical, unsentimental side of you does the work"),
                cancellationFactors = listOf(
                    "If the Moon is debilitated here, check Neecha Bhanga before reading it as weak.",
                    "Where Saturn itself sits modifies this considerably."
                )
            ))
        }

        return yogas
    }

    // ==================== JUPITER SPIRITUAL YOGAS ====================

    private fun evaluateJupiterSpiritualYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER } ?: return yogas

        // Jupiter in 5th - Purva Punya (past merit)
        if (jupiterPos.house == 5) {
            val isStrong = YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos)
            val strength = if (isStrong) 90.0 else 80.0

            yogas.add(Yoga(
                name = "Purva Punya Yoga",
                sanskritName = "पूर्व पुण्य योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(5),
                description = "Jupiter sits in your house of merit${if (isStrong) " in dignity" else ""}: " +
                    "some of this was paid for in advance.",
                effects = "Understanding arrives here faster than the study accounts for, mantra and " +
                    "practice actually take, and the intelligence has judgement built into it " +
                    "rather than bolted on. Children in this pattern are often the spiritual " +
                    "ones. The risk is assuming the grace is permanent — it responds to being " +
                    "used and thins when it is not.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the past merit comes forward"),
                cancellationFactors = listOf(
                    "A strong placement for practice and for children alike.",
                    "It responds to being used and thins when it is not."
                )
            ))
        }

        // Jupiter in 9th - Guru Bhagya Yoga
        if (jupiterPos.house == 9) {
            val isStrong = YogaHelpers.isExalted(jupiterPos) || YogaHelpers.isInOwnSign(jupiterPos)
            val strength = if (isStrong) 95.0 else 85.0

            yogas.add(Yoga(
                name = "Guru Bhagya Yoga",
                sanskritName = "गुरु भाग्य योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(9),
                description = "Jupiter sits in its own house of belief${if (isStrong) " in dignity" else ""}: " +
                    "teachers find you.",
                effects = "This is Jupiter at home — fortune through doing the right thing, real " +
                    "religious understanding rather than inherited opinion, and pilgrimages that " +
                    "actually change something. Higher study goes well and teaching comes " +
                    "naturally. The failure mode is moralising, which this placement is unusually " +
                    "prone to and unusually bad at noticing.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "the teachers and the fortune both arrive"),
                cancellationFactors = listOf(
                    "Jupiter in its own house of dharma is the most favourable ninth-house placement there is.",
                    "What it does not supply is doubt."
                )
            ))
        }

        // Jupiter aspecting 5th, 9th, or 12th houses
        val spiritualHouses = listOf(5, 9, 12)
        val jupiterAspects = spiritualHouses.filter { house ->
            val targetPos = chart.planetPositions.find { it.house == house }
            targetPos != null && YogaHelpers.isAspecting(jupiterPos, targetPos)
        }

        if (jupiterAspects.size >= 2) {
            yogas.add(Yoga(
                name = "Guru Drishti Adhyatma Yoga",
                sanskritName = "गुरु दृष्टि अध्यात्म योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.JUPITER),
                houses = listOf(jupiterPos.house) + jupiterAspects,
                description = "Jupiter watches several of your spiritual houses at once: the inner life is " +
                    "protected from more than one side.",
                effects = "Jupiter reaching multiple houses spreads its protection rather than " +
                    "concentrating it — practice, belief and release all get some, which is why " +
                    "the inner work in this pattern rarely goes badly wrong. Grace here is " +
                    "diffuse and reliable. It will not produce a breakthrough on its own; it " +
                    "keeps the road open.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(Planet.JUPITER, "all of this is supported at once"),
                cancellationFactors = listOf(
                    "Jupiter's aspects are favourable wherever they land — check its dignity to read the strength.",
                    "It keeps the road open rather than moving you along it."
                )
            ))
        }

        return yogas
    }

    // ==================== TRANSCENDENCE YOGAS ====================

    private fun evaluateTranscendenceYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Rahu in 12th - Transcendence through the unconventional
        val rahuPos = chart.planetPositions.find { it.planet == Planet.RAHU }
        if (rahuPos?.house == 12) {
            val jupiterAspect = chart.planetPositions.find { it.planet == Planet.JUPITER }
                ?.let { YogaHelpers.isAspecting(it, rahuPos) } == true

            yogas.add(Yoga(
                name = "Rahu Vyaya Yoga",
                sanskritName = "राहु व्यय योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(Planet.RAHU),
                houses = listOf(12),
                description = "Rahu sits in your house of release: you go looking, and not where you were " +
                    "told to.",
                effects = "The search here is genuine and unorthodox — tantra, the occult, foreign " +
                    "practices, anything that promises to break the conditioning rather than " +
                    "reinforce it. Intensity is the route, and living abroad for the purpose is " +
                    "common. The danger is real and specific: this appetite without guidance " +
                    "finds teachers who should not have students.",
                strength = if (jupiterAspect) YogaStrength.STRONG else YogaStrength.MODERATE,
                strengthPercentage = if (jupiterAspect) 75.0 else 60.0,
                isAuspicious = jupiterAspect,
                activationPeriod = YogaVoice.window(Planet.RAHU, "the seeking is at its most intense"),
                cancellationFactors = listOf(
                    if (jupiterAspect) "Jupiter aspects this, which is what keeps the search from going wrong."
                    else "Jupiter's aspect is what this is missing — without proper guidance it goes astray.",
                    "Who you learn from matters more here than what you practise."
                )
            ))
        }

        // All moksha trikona (4, 8, 12) lords in kendras/trikonas
        val lord4 = houseLords[4]
        val lord8 = houseLords[8]
        val lord12 = houseLords[12]

        val lord4Pos = if (lord4 != null) chart.planetPositions.find { it.planet == lord4 } else null
        val lord8Pos = if (lord8 != null) chart.planetPositions.find { it.planet == lord8 } else null
        val lord12Pos = if (lord12 != null) chart.planetPositions.find { it.planet == lord12 } else null

        val goodHouses = listOf(1, 4, 5, 7, 9, 10)
        val allMokshaLordsWellPlaced = lord4Pos?.house in goodHouses &&
                lord8Pos?.house in goodHouses &&
                lord12Pos?.house in goodHouses

        if (allMokshaLordsWellPlaced && lord4Pos != null && lord8Pos != null && lord12Pos != null) {
            yogas.add(Yoga(
                name = "Parama Moksha Yoga",
                sanskritName = "परम मोक्ष योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOfNotNull(lord4, lord8, lord12).distinct(),
                houses = listOf(lord4Pos.house, lord8Pos.house, lord12Pos.house).distinct(),
                description = "All three of your liberation-house lords are strongly placed — a rare " +
                    "configuration.",
                effects = "Home, transformation and release all working means the inward arc is " +
                    "supported at every stage: peace of mind, wisdom that comes out of upheaval, " +
                    "and a practice that bears something. The classics also say the death is " +
                    "peaceful, which is the kind of claim worth reporting rather than dressing " +
                    "up. None of it operates without practice.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 85.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lord12!!, "the final stretch of this comes into view"),
                cancellationFactors = listOf(
                    "Rare and powerful — verify each lord's placement before reading it at full strength.",
                    "It requires practice to deliver; the configuration alone does nothing."
                )
            ))
        }

        // Atmakaraka in 12th - Soul seeking liberation
        val atmakaraka = YogaHelpers.findAtmakaraka(chart)
        if (atmakaraka != null) {
            val atmakarakaPos = chart.planetPositions.find { it.planet == atmakaraka }
            if (atmakarakaPos?.house == 12) {
                yogas.add(Yoga(
                    name = "Atmakaraka Moksha Yoga",
                    sanskritName = "आत्मकारक मोक्ष योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(atmakaraka),
                    houses = listOf(12),
                    description = "Your Atmakaraka sits in the house of release: what you most want is to " +
                        "be done.",
                    effects = "The Atmakaraka shows the direction the soul is pulling, and in the " +
                        "twelfth house it is pulling out — which is why worldly success in this " +
                        "pattern tends to feel beside the point even when it arrives. " +
                        "Renunciation is natural rather than heroic. Foreign countries and " +
                        "communities recur. The trap is treating ordinary obligations as beneath " +
                        "the project.",
                    strength = YogaStrength.VERY_STRONG,
                    strengthPercentage = 85.0,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(atmakaraka, "the pull is strongest"),
                    cancellationFactors = listOf(
                        "The Atmakaraka shows direction rather than outcome — read it as a pull, not a promise.",
                        "Ordinary obligations are not exempted by it."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== HELPER FUNCTIONS ====================

    private fun determineSannyasaType(planets: List<PlanetPosition>): String {
        val planetCounts = planets.groupBy { it.planet }

        // Find the strongest planet (by dignity or by being the karaka)
        return when {
            planets.any { it.planet == Planet.SUN && (YogaHelpers.isExalted(it) || YogaHelpers.isInOwnSign(it)) } -> "Surya"
            planets.any { it.planet == Planet.MOON && (YogaHelpers.isExalted(it) || YogaHelpers.isInOwnSign(it)) } -> "Chandra"
            planets.any { it.planet == Planet.MARS && (YogaHelpers.isExalted(it) || YogaHelpers.isInOwnSign(it)) } -> "Kuja"
            planets.any { it.planet == Planet.MERCURY && (YogaHelpers.isExalted(it) || YogaHelpers.isInOwnSign(it)) } -> "Budha"
            planets.any { it.planet == Planet.JUPITER && (YogaHelpers.isExalted(it) || YogaHelpers.isInOwnSign(it)) } -> "Guru"
            planets.any { it.planet == Planet.VENUS && (YogaHelpers.isExalted(it) || YogaHelpers.isInOwnSign(it)) } -> "Shukra"
            planets.any { it.planet == Planet.SATURN && (YogaHelpers.isExalted(it) || YogaHelpers.isInOwnSign(it)) } -> "Shani"
            planets.any { it.planet == Planet.JUPITER } -> "Guru"  // Default to Jupiter if present
            planets.any { it.planet == Planet.SATURN } -> "Shani"  // Or Saturn
            else -> "Graha"
        }
    }

    private fun getHouseSignifications(house: Int): String {
        return when (house) {
            1 -> "self and personality"
            2 -> "wealth and speech"
            3 -> "courage and siblings"
            4 -> "home and mother"
            5 -> "children and creativity"
            6 -> "enemies and service"
            7 -> "partnerships and spouse"
            8 -> "transformation and occult"
            9 -> "dharma and fortune"
            10 -> "career and status"
            11 -> "gains and aspirations"
            12 -> "liberation and losses"
            else -> "various life areas"
        }
    }
}
