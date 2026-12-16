package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Lagna (Ascendant) Yoga Evaluator - Ascendant-Based Combinations
 *
 * This evaluator handles yogas that are specifically formed based on the ascendant sign
 * and the condition of the ascendant lord. These yogas modify the overall life direction
 * and personality expression.
 *
 * Categories covered:
 * 1. Lagnesh (Ascendant Lord) Position Yogas - strength by house placement
 * 2. Ascendant Sign Specific Yogas - unique formations per sign
 * 3. Lagna Adhi Yogas - benefics around ascendant
 * 4. Subhakartari/Papakartari Lagna - enclosure yogas
 * 5. Hora Lagna Yogas - wealth/fortune combinations
 * 6. Ghatika Lagna Yogas - power/authority combinations
 * 7. Bhava Lagna Yogas - house lord relationships
 * 8. Rising Sign Planetary Yogas - specific planet combinations per ascendant
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS), Chapters 24-28
 * - Phaladeepika, Chapters 6-8
 * - Jataka Parijata, Chapters 4-5
 * - Saravali, Chapters 30-35
 * - Laghu Parasari (Jataka Chandrika)
 *
 * @author JyotishSakha
 */
class LagnaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.SPECIAL_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = context.ascendantSign
        val houseLords = context.houseLords

        // 1. Lagnesh Position Yogas
        yogas.addAll(evaluateLagneshPositionYogas(chart, houseLords, ascendantSign))

        // 2. Lagna Adhi Yogas - benefics supporting ascendant
        yogas.addAll(evaluateLagnaAdhiYogas(chart, houseLords))

        // 3. Lagna Kartari Yogas - hemming effects
        yogas.addAll(evaluateLagnaKartariYogas(chart))

        // 4. Ascendant Sign Specific Yogas
        yogas.addAll(evaluateAscendantSpecificYogas(chart, houseLords, ascendantSign))

        // 5. Lagna Strength Yogas
        yogas.addAll(evaluateLagnaStrengthYogas(chart, houseLords, ascendantSign))

        // 6. Bhava Lagna Relationship Yogas
        yogas.addAll(evaluateBhavaLagnaYogas(chart, houseLords))

        // 7. Special Lagna Combinations
        yogas.addAll(evaluateSpecialLagnaCombinations(chart, houseLords, ascendantSign))

        // 8. Navamsha Lagna Yogas
        yogas.addAll(evaluateNavamshaLagnaYogas(chart, houseLords, ascendantSign))

        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    // ==================== LAGNESH POSITION YOGAS ====================

    private fun evaluateLagneshPositionYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>,
        ascendantSign: ZodiacSign
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val lagnesh = houseLords[1] ?: return yogas
        val lagneshPos = chart.planetPositions.find { it.planet == lagnesh } ?: return yogas

        // Lagnesh in different houses - classical results
        when (lagneshPos.house) {
            1 -> {
                // Lagnesh in 1st - Strong personality
                val isExalted = YogaHelpers.isExalted(lagneshPos)
                val isOwnSign = YogaHelpers.isInOwnSign(lagneshPos)
                val strength = when {
                    isExalted -> 90.0
                    isOwnSign -> 80.0
                    else -> 70.0
                }

                yogas.add(Yoga(
                    name = "Lagnesh Lagna Sthiti Yoga",
                    sanskritName = "लग्नेश लग्न स्थिति योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(1),
                    description = "You are your own project — what you become is mostly down to you rather " +
                        "than to circumstances.",
                    effects = "You recover from setbacks faster than people expect, and in a room with " +
                        "no obvious leader you end up being it. ${lagnesh.displayName} ruling you " +
                        "from the house of the self${if (isExalted) ", exalted" else if (isOwnSign) ", in its own sign" else ""} " +
                        "means nothing important in your life gets delegated. That is the cost as " +
                        "well: you carry more than you need to, and you read offered help as " +
                        "interference.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "this stops being a trait and starts being a reputation"),
                    cancellationFactors = listOf(
                        YogaVoice.weak(lagnesh, "the self-reliance thins into stubbornness and your health takes the strain"),
                        "Where ${lagnesh.displayName} sits matters less here than how strong it is."
                    )
                ))
            }
            4 -> {
                // Lagnesh in 4th - Happiness and property
                val strength = if (YogaHelpers.isExalted(lagneshPos) || YogaHelpers.isInOwnSign(lagneshPos)) 80.0 else 70.0

                yogas.add(Yoga(
                    name = "Lagnesh Sukha Sthana Yoga",
                    sanskritName = "लग्नेश सुख स्थान योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(4),
                    description = "Home is where your life gets decided, and an unsettled base unsettles " +
                        "everything else.",
                    effects = "You do your best work from a settled base and you will spend real money " +
                        "building one — a house, a room that is yours, a car that works. Your " +
                        "mother, or whoever raised you, stays a live influence long past " +
                        "childhood. Property and vehicles come more easily than average. The " +
                        "dependency is the thing to watch: when home is in trouble, so is the " +
                        "rest of your life.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "moving house, property and family matters all come up together"),
                    cancellationFactors = listOf(
                        "A strong fourth lord turns this into property you own; a weak one leaves it as a wish.",
                        "Malefics on the fourth make home somewhere you leave rather than somewhere you return to."
                    )
                ))
            }
            5 -> {
                // Lagnesh in 5th - Intelligence and children
                val strength = if (YogaHelpers.isExalted(lagneshPos) || YogaHelpers.isInOwnSign(lagneshPos)) 85.0 else 75.0

                yogas.add(Yoga(
                    name = "Lagnesh Putra Bhava Yoga",
                    sanskritName = "लग्नेश पुत्र भाव योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(5),
                    description = "You are known for what you make — creative work and children sit at the " +
                        "centre of your life.",
                    effects = "Ideas arrive easily and you would rather be judged on the work than on " +
                        "your history. Children, your own or the ones you teach, redirect your " +
                        "life more than any job does. Risk appetite runs high: the speculative " +
                        "wins are real, and so are the losses on the days you mistake a hunch for " +
                        "a plan.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "creative work, teaching or children begin to define you"),
                    cancellationFactors = listOf(
                        "Jupiter's aspect on the fifth is what turns the talent into recognition.",
                        YogaVoice.weak(lagnesh, "this reads instead as restlessness and a queue of half-finished projects")
                    )
                ))
            }
            7 -> {
                // Lagnesh in 7th - Partnership focused
                val strength = 70.0

                yogas.add(Yoga(
                    name = "Lagnesh Kalatra Yoga",
                    sanskritName = "लग्नेश कलत्र योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(7),
                    description = "Your life gets decided in partnership, so who you tie yourself to " +
                        "matters more here than usual.",
                    effects = "You think out loud with other people and do your best work beside a " +
                        "counterpart rather than alone; a spouse or business partner ends up " +
                        "shaping your public life. Travel, and living far from where you started, " +
                        "are common. The exposure is that you take your sense of self from " +
                        "whoever you are standing next to, so a bad partnership costs you more " +
                        "than it would cost most people.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "marriage, partnership and contracts come to a head"),
                    cancellationFactors = listOf(
                        "The seventh is also a maraka house, so ${lagnesh.displayName} periods ask for care about health as well as partners.",
                        "Benefics aspecting the seventh decide whether the partnership lifts you or leans on you."
                    )
                ))
            }
            9 -> {
                // Lagnesh in 9th - Dharma Karmadhipati
                val strength = if (YogaHelpers.isExalted(lagneshPos) || YogaHelpers.isInOwnSign(lagneshPos)) 90.0 else 80.0

                yogas.add(Yoga(
                    name = "Lagnesh Bhagya Sthana Yoga",
                    sanskritName = "लग्नेश भाग्य स्थान योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(9),
                    description = "Luck is part of the design — belief, teachers and distance keep opening " +
                        "doors you did not knock on.",
                    effects = "Things work out late rather than never, and usually through a person: a " +
                        "teacher, your father, someone senior who decided to vouch for you. You " +
                        "take principles seriously enough to turn down money over them, and that " +
                        "is exactly why you get backed. A long move or foreign work often marks " +
                        "the turn. The failure mode is preaching, and mistaking having been lucky " +
                        "for having been right.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "fortune, teachers and long journeys line up"),
                    cancellationFactors = listOf(
                        YogaVoice.strong(lagnesh, "this becomes a full Lakshmi Yoga and should be read much larger"),
                        "Afflicted, the conviction hardens into dogma and the luck stops being noticed."
                    )
                ))
            }
            10 -> {
                // Lagnesh in 10th - Career success
                val strength = if (YogaHelpers.isExalted(lagneshPos) || YogaHelpers.isInOwnSign(lagneshPos)) 90.0 else 80.0

                yogas.add(Yoga(
                    name = "Lagnesh Karma Sthana Yoga",
                    sanskritName = "लग्नेश कर्म स्थान योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(10),
                    description = "Your work is your identity, and it is hard for you to be casual about " +
                        "either.",
                    effects = "You end up visible, accountable and usually in charge of something, and " +
                        "you would rather be respected for the work than liked around it. " +
                        "Institutions and senior people open up for you more than they do for " +
                        "others. The cost is that a bad patch at work reads to you as a bad patch " +
                        "in yourself, and you have never learned how to stop.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "the career you are known for actually gets built"),
                    cancellationFactors = listOf(
                        "A strong tenth lord raises the ceiling; a weak one leaves you competent and unnoticed.",
                        "Saturn pressing on the tenth delays this rather than cancels it, usually into your thirties."
                    )
                ))
            }
            11 -> {
                // Lagnesh in 11th - Gains and fulfillment
                val strength = 80.0

                yogas.add(Yoga(
                    name = "Lagnesh Labha Sthana Yoga",
                    sanskritName = "लग्नेश लाभ स्थान योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(11),
                    description = "You get what you go after, through people, and the list of wants never " +
                        "quite empties.",
                    effects = "Money arrives from more than one direction, and most of it arrives " +
                        "through people — elder siblings, friends, whoever you helped first. " +
                        "Wants actually get met here, which is rarer than it sounds. Watch the " +
                        "treadmill: this house hands you a new want the moment the last one " +
                        "lands, and it is easy to spend a decade on that.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "income and the circle around you both widen"),
                    cancellationFactors = listOf(
                        "This is a growth house, so results build rather than arrive — read it early and you understate it.",
                        "A weak eleventh lord makes the network noisy instead of useful."
                    )
                ))
            }
            6 -> {
                // Lagnesh in 6th - Conflict and service
                val cancellations = mutableListOf<String>()
                if (YogaHelpers.isExalted(lagneshPos) || YogaHelpers.isInOwnSign(lagneshPos)) {
                    cancellations.add(YogaVoice.strong(lagnesh, "you win against the opposition rather than joining it"))
                }

                val jupiterAspect = chart.planetPositions.find { it.planet == Planet.JUPITER }
                    ?.let { YogaHelpers.isAspecting(it, lagneshPos) } == true
                if (jupiterAspect) cancellations.add("Jupiter's aspect covers the health side of this.")

                val strength = if (cancellations.isNotEmpty()) 50.0 else 40.0

                yogas.add(Yoga(
                    name = "Lagnesh Ripu Bhava Yoga",
                    sanskritName = "लग्नेश रिपु भाव योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(6),
                    description = "You are built for the fight — problems, competition and service are your " +
                        "actual territory.",
                    effects = "You beat opposition by outlasting it, and you are drawn to work where " +
                        "something is broken: medicine, law, repair, service, anything with a " +
                        "backlog. Routine rather than inspiration is what keeps you well. The " +
                        "bill arrives as your own body and your own paperwork, because the house " +
                        "that hands you opponents also hands you the wear.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = YogaVoice.window(lagnesh, "health, litigation and hard competition come up, and get settled"),
                    cancellationFactors = cancellations.ifEmpty {
                        listOf(
                            YogaVoice.strong(lagnesh, "you win against the opposition rather than becoming part of it"),
                            YogaVoice.weak(lagnesh, "the sixth house collects instead, as illness, debt and the wrong enemies"),
                            "Mars or Saturn aspecting gives stamina for the fight, at the price of never quite relaxing."
                        )
                    }
                ))
            }
            8 -> {
                // Lagnesh in 8th - Transformation
                val cancellations = mutableListOf<String>()
                if (YogaHelpers.isExalted(lagneshPos) || YogaHelpers.isInOwnSign(lagneshPos)) {
                    cancellations.add(YogaVoice.strong(lagnesh, "the eighth house pays out as research, depth and a long life"))
                }
                if (lagnesh == Planet.SATURN || lagnesh == Planet.MARS) {
                    cancellations.add("${lagnesh.displayName} is at home with eighth-house material, so it handles this better than most rulers would.")
                }

                val strength = if (cancellations.isNotEmpty()) 55.0 else 35.0

                yogas.add(Yoga(
                    name = "Lagnesh Randhra Yoga",
                    sanskritName = "लग्नेश रन्ध्र योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(8),
                    description = "Your life comes in chapters with clean breaks rather than smooth growth.",
                    effects = "You are comfortable where other people are not — grief, secrets, " +
                        "research, other people's money — which makes you useful in a crisis and " +
                        "hard to shock. Something arrives unearned: an inheritance, a windfall, a " +
                        "piece of knowledge. In return there is usually a long-running physical " +
                        "or psychological matter you manage rather than cure, and endings you do " +
                        "not get to schedule.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = false,
                    activationPeriod = YogaVoice.window(lagnesh, "one chapter closes and the next begins, mostly not at your convenience"),
                    cancellationFactors = cancellations.ifEmpty {
                        listOf(
                            "Jupiter's aspect is the difference between being transformed and being damaged.",
                            "Where the eighth lord sits decides whether the sudden events arrive as gifts or as bills.",
                            "Research, healing and anything to do with the hidden turns this from a liability into a career."
                        )
                    }
                ))
            }
            12 -> {
                // Lagnesh in 12th - Spirituality and losses
                val cancellations = mutableListOf<String>()
                if (YogaHelpers.isExalted(lagneshPos) || YogaHelpers.isInOwnSign(lagneshPos)) {
                    cancellations.add(YogaVoice.strong(lagnesh, "the twelfth gives up its inward side instead of its losses"))
                }

                val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
                val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
                if (jupiterPos?.house == 12 || venusPos?.house == 12) {
                    cancellations.add("A benefic sitting in the twelfth with it turns the expenditure into something you chose.")
                }

                val strength = if (cancellations.isNotEmpty()) 55.0 else 40.0

                yogas.add(Yoga(
                    name = "Lagnesh Vyaya Yoga",
                    sanskritName = "लग्नेश व्यय योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(12),
                    description = "You need more privacy than most; your real life happens away from the " +
                        "crowd.",
                    effects = "Rooms that energise other people drain you, and you do your actual " +
                        "thinking alone or abroad — a foreign country often suits you better than " +
                        "the one you started in. Money leaves easily, and some of it should: on " +
                        "rest, on causes, on other people. Badly handled this is escapism and " +
                        "self-neglect; well handled it is the one placement where a contemplative " +
                        "life genuinely works.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = cancellations.isNotEmpty(),
                    activationPeriod = YogaVoice.window(lagnesh, "you leave something — a country, a job, an identity — and are better for it"),
                    cancellationFactors = cancellations.ifEmpty {
                        listOf(
                            YogaVoice.strong(lagnesh, "the twelfth gives up its inward side rather than its losses"),
                            "Foreign residence is the practical form this usually takes.",
                            "Hospitals, ashrams and institutions keep appearing; a strong ruler means you work in them rather than end up in them."
                        )
                    }
                ))
            }
            2 -> {
                // Lagnesh in 2nd - Wealth focus
                val strength = if (YogaHelpers.isExalted(lagneshPos) || YogaHelpers.isInOwnSign(lagneshPos)) 80.0 else 70.0

                yogas.add(Yoga(
                    name = "Lagnesh Dhana Bhava Yoga",
                    sanskritName = "लग्नेश धन भाव योग",
                    category = YogaCategory.DHANA_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(2),
                    description = "You earn it yourself and you keep it, and your voice is part of how.",
                    effects = "Wealth here is accumulated rather than inherited, and you are good at " +
                        "the keeping, which is the rarer half. People believe you when you speak, " +
                        "so a career that runs on that suits you. Food, collections and well-made " +
                        "objects matter to you more than you admit. The exposure is the second " +
                        "house's other face: what you say in a bad mood is remembered far longer " +
                        "than you expect.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "savings, family matters and anything that runs on your voice all move"),
                    cancellationFactors = listOf(
                        "The second is also a maraka house, so measured speech and steady health both matter in ${lagnesh.displayName} periods.",
                        "Benefics on the second make the voice an asset; malefics make it a habit you regret."
                    )
                ))
            }
            3 -> {
                // Lagnesh in 3rd - Courage and siblings
                val strength = 65.0

                yogas.add(Yoga(
                    name = "Lagnesh Sahaja Bhava Yoga",
                    sanskritName = "लग्नेश सहज भाव योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = listOf(lagnesh),
                    houses = listOf(3),
                    description = "You get there by repetition and nerve rather than by luck or permission.",
                    effects = "You are braver than you look, and you improve by doing a thing badly " +
                        "until it is good — writing, media, selling, anything hands-on. Siblings " +
                        "and near-peers run through the story, as support or as rivalry. Nothing " +
                        "here is handed over. The risk is scattering the effort across so many " +
                        "small projects that none of them becomes the one you are known for.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lagnesh, "you start something that needs nerve rather than approval"),
                    cancellationFactors = listOf(
                        "A growth house: this improves with age and effort, so an early reading understates it.",
                        YogaVoice.weak(lagnesh, "the courage stays restlessness and the skills stay hobbies")
                    )
                ))
            }
        }

        // Check for Lagnesh dignity yogas
        if (YogaHelpers.isExalted(lagneshPos)) {
            yogas.add(Yoga(
                name = "Uccha Lagnesh Yoga",
                sanskritName = "उच्च लग्नेश योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lagnesh),
                houses = listOf(lagneshPos.house),
                description = "Your chart's ruler is at full strength, so you get the best version of " +
                    "yourself rather than a compromised one.",
                effects = "Health, nerve and standing all run above the room's average, and people hand " +
                    "you responsibility on first impression. What would be a flaw in another " +
                    "chart tends to be correctable in yours. The only real trap is that it came " +
                    "easily enough that you never learned to ask for help, so the first hard " +
                    "failure lands harder than it should.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 90.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lagnesh, "the promise gets cashed rather than deferred"),
                cancellationFactors = listOf(
                    "Exaltation is strength, not direction — the house ${lagnesh.displayName} occupies decides what the strength gets spent on.",
                    "A malefic aspect does not stop this; it makes it noisy."
                )
            ))
        }

        if (YogaHelpers.isDebilitated(lagneshPos) && !YogaHelpers.hasNeechaBhanga(lagneshPos, chart)) {
            yogas.add(Yoga(
                name = "Neecha Lagnesh Yoga",
                sanskritName = "नीच लग्नेश योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = listOf(lagnesh),
                houses = listOf(lagneshPos.house),
                description = "You start from behind and close the gap; standing here is built, not given.",
                effects = "Recognition arrives later and after more work than your peers put in, and " +
                    "early life probably taught you to doubt yourself in rooms where you were the " +
                    "most capable person present. Health wants maintenance rather than heroics. " +
                    "The compensation is real: nothing you have is borrowed, and the people who " +
                    "came up easily are the first to fold.",
                strength = YogaStrength.WEAK,
                strengthPercentage = 35.0,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(lagnesh, "the ground has to be retaken — slow, and worth doing carefully"),
                cancellationFactors = listOf(
                    "Look for Neecha Bhanga: the lord of that sign strong, or in an angle, cancels most of this.",
                    "An aspect from Jupiter or Venus takes the edge off it.",
                    "Jupiter transiting your first or ninth house is when the confidence comes back."
                )
            ))
        }

        // Vargottama Lagnesh
        if (YogaHelpers.isVargottama(lagneshPos, chart)) {
            yogas.add(Yoga(
                name = "Vargottama Lagnesh Yoga",
                sanskritName = "वर्गोत्तम लग्नेश योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(lagnesh),
                houses = listOf(lagneshPos.house),
                description = "What you seem to be is what you are, with no gap between the public and the " +
                    "private version.",
                effects = "${lagnesh.displayName} holds the same sign in your birth chart and your " +
                    "navamsha, so the promises it carries survive contact with your life. You are " +
                    "consistent across rooms and hard to manipulate, and people trust that " +
                    "quickly. The other side: what is weak in you is undiluted too, and visible " +
                    "from across the room.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 80.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(lagnesh, "the chart delivers instead of hinting"),
                cancellationFactors = listOf(
                    "Vargottama strengthens whatever is there, including the difficulties.",
                    "Read this with ${lagnesh.displayName}'s dignity rather than on its own."
                )
            ))
        }

        return yogas
    }

    // ==================== LAGNA ADHI YOGAS ====================

    private fun evaluateLagnaAdhiYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Check benefics in kendras from Lagna
        val naturalBenefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
        val kendraHouses = listOf(1, 4, 7, 10)

        val beneficsInKendras = chart.planetPositions.filter { pos ->
            pos.planet in naturalBenefics && pos.house in kendraHouses
        }

        if (beneficsInKendras.size >= 3) {
            val strength = 75.0 + (beneficsInKendras.size - 3) * 5

            yogas.add(Yoga(
                name = "Lagna Adhi Yoga",
                sanskritName = "लग्न आधि योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = beneficsInKendras.map { it.planet },
                houses = beneficsInKendras.map { it.house }.distinct(),
                description = "You are protected by circumstance: things tend to break in your favour " +
                    "without your arranging it.",
                effects = "${beneficsInKendras.size} benefics hold the four pillars of your chart, so " +
                    "help arrives from people with no obvious reason to give it, and situations " +
                    "that should have gone badly resolve. You have a conscience other people rely " +
                    "on, and it is a practical asset rather than a decoration. Because the " +
                    "protection is quiet, it is easy to credit yourself and take risks it then " +
                    "has to cover.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(beneficsInKendras.map { it.planet }, "the protection becomes visible rather than assumed"),
                cancellationFactors = listOf(
                    "This is a floor, not a ceiling — it keeps things from collapsing rather than making them great.",
                    "Malefic aspects dent it; they do not remove it."
                )
            ))
        }

        // Subha Yoga - Benefics in 6th, 7th, 8th from Moon
        val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
        if (moonPos != null) {
            val relativeHouses = listOf(6, 7, 8)
            val beneficsFromMoon = chart.planetPositions.filter { pos ->
                pos.planet in naturalBenefics && pos.planet != Planet.MOON &&
                YogaHelpers.getHouseFromMoon(pos.house, moonPos.house) in relativeHouses
            }

            if (beneficsFromMoon.size >= 2) {
                val strength = 70.0 + (beneficsFromMoon.size - 2) * 5

                yogas.add(Yoga(
                    name = "Chandra Adhi Yoga",
                    sanskritName = "चन्द्र आधि योग",
                    category = YogaCategory.SPECIAL_YOGA,
                    planets = beneficsFromMoon.map { it.planet } + Planet.MOON,
                    houses = beneficsFromMoon.map { it.house }.distinct(),
                    description = "The classical mark of someone who ends up in charge by being believed " +
                        "rather than by pushing.",
                    effects = "Benefics stand sixth, seventh and eighth from your Moon, and what that " +
                        "gives is authority of the calm kind: opposition loses interest rather " +
                        "than losing a fight. It usually comes with comfort — vehicles, a long " +
                        "life, a name that travels further than you do. The caution is that being " +
                        "trusted is addictive, and you may hold the role long after it has " +
                        "stopped teaching you anything.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(Planet.MOON, "the position you have been trusted with actually arrives"),
                    cancellationFactors = listOf(
                        "More benefics in the pattern means a larger version of the same thing.",
                        YogaVoice.weak(Planet.MOON, "the authority turns intermittent: respected in one room, invisible in the next")
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== LAGNA KARTARI YOGAS ====================

    private fun evaluateLagnaKartariYogas(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        val naturalMalefics = listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU)
        val naturalBenefics = listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)

        val planetsIn12 = chart.planetPositions.filter { it.house == 12 }.map { it.planet }
        val planetsIn2 = chart.planetPositions.filter { it.house == 2 }.map { it.planet }

        // Subhakartari Yoga - benefics hemming the lagna
        val beneficsIn12 = planetsIn12.filter { it in naturalBenefics }
        val beneficsIn2 = planetsIn2.filter { it in naturalBenefics }

        if (beneficsIn12.isNotEmpty() && beneficsIn2.isNotEmpty()) {
            val strength = 75.0

            yogas.add(Yoga(
                name = "Subhakartari Lagna Yoga",
                sanskritName = "शुभकर्तरी लग्न योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = beneficsIn12 + beneficsIn2,
                houses = listOf(12, 2),
                description = "Your first house sits between two benefics, so you are shielded on both " +
                    "sides of every start.",
                effects = "${YogaVoice.names(beneficsIn12)} behind you and " +
                    "${YogaVoice.names(beneficsIn2)} ahead means people are inclined to like you " +
                    "before you have done anything to earn it, and beginnings go unusually " +
                    "smoothly. Reputation repairs itself after damage. The danger is softness: " +
                    "you may never have had to fight for anything, so you avoid it on the " +
                    "occasions when fighting is the correct move.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(beneficsIn12 + beneficsIn2, "the shielding is most obvious"),
                cancellationFactors = listOf(
                    "Malefics in the same two houses cut this down to a partial shield.",
                    "Your first lord's strength decides how much of the protection you can actually use."
                )
            ))
        }

        // Papakartari Yoga - malefics hemming the lagna
        val maleficsIn12 = planetsIn12.filter { it in naturalMalefics }
        val maleficsIn2 = planetsIn2.filter { it in naturalMalefics }

        if (maleficsIn12.isNotEmpty() && maleficsIn2.isNotEmpty() && beneficsIn12.isEmpty() && beneficsIn2.isEmpty()) {
            val cancellations = mutableListOf<String>()
            val lagnaPlanets = chart.planetPositions.filter { it.house == 1 }
            if (lagnaPlanets.any { it.planet == Planet.JUPITER }) {
                cancellations.add("Jupiter in your first house is the single biggest relief from this.")
            }

            val strength = if (cancellations.isNotEmpty()) 45.0 else 35.0

            yogas.add(Yoga(
                name = "Papakartari Lagna Yoga",
                sanskritName = "पापकर्तरी लग्न योग",
                category = YogaCategory.NEGATIVE_YOGA,
                planets = maleficsIn12 + maleficsIn2,
                houses = listOf(12, 2),
                description = "Starting anything has always cost you more than it costs other people.",
                effects = "${YogaVoice.names(maleficsIn12)} behind you and " +
                    "${YogaVoice.names(maleficsIn2)} ahead put limits around your early life that " +
                    "were not of your making, and self-expression had to be argued for. What it " +
                    "builds is a tolerance for pressure that easier charts never develop. " +
                    "Practically: expect friction at the start of things and budget for it, " +
                    "rather than reading it as a sign to stop.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = false,
                activationPeriod = YogaVoice.window(maleficsIn12 + maleficsIn2, "the squeeze is felt again — though early life is where most of it happened"),
                cancellationFactors = cancellations.ifEmpty {
                    listOf(
                        "Jupiter's aspect on the first house loosens this noticeably.",
                        "A strong first lord works through it: the pressure stays, the damage does not.",
                        "Any regular practice converts the constraint into discipline."
                    )
                }
            ))
        }

        return yogas
    }

    // ==================== ASCENDANT SIGN SPECIFIC YOGAS ====================

    private fun evaluateAscendantSpecificYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>,
        ascendantSign: ZodiacSign
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Sign-specific yogakarakas and special combinations
        when (ascendantSign) {
            ZodiacSign.ARIES -> {
                // Mars-Jupiter combination for Aries
                val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
                val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }

                if (marsPos != null && jupiterPos != null && YogaHelpers.areConjunct(marsPos, jupiterPos)) {
                    yogas.add(Yoga(
                        name = "Mesha Dharma Yoga",
                        sanskritName = "मेष धर्म योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.MARS, Planet.JUPITER),
                        houses = listOf(marsPos.house),
                        description = "Action and principle are the same instinct for you, not competing " +
                            "ones.",
                        effects = "Mars ruling you meets Jupiter ruling your fortune, so you fight for " +
                            "things you believe in and you are believable doing it — which is " +
                            "what makes this a leading and teaching combination rather than " +
                            "merely an energetic one. Physical courage and good judgement rarely " +
                            "sit in one person; here they do. The risk is certainty: you can be " +
                            "wrong at speed, with conviction, and people follow anyway.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 80.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MARS, Planet.JUPITER, "the belief turns into something you actually lead"),
                        cancellationFactors = listOf(
                            "Strongest from an angle or a trine; from the sixth, eighth or twelfth it reads as restlessness with a cause.",
                            "Mars also rules your eighth house, so this carries sudden turns along with the fortune."
                        )
                    ))
                }

                // Sun exalted for Aries - 5th lord exalted
                val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
                if (sunPos != null && YogaHelpers.isExalted(sunPos)) {
                    yogas.add(Yoga(
                        name = "Mesha Putra Yoga",
                        sanskritName = "मेष पुत्र योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(Planet.SUN),
                        houses = listOf(sunPos.house),
                        description = "You are recognised for what you make, and institutions notice sooner " +
                            "than they should.",
                        effects = "Your Sun is exalted while ruling creativity, so recognition from " +
                            "large bodies — a government, a university, a serious employer — " +
                            "comes easier than it does for most. Children or students carry your " +
                            "name further than you do. What to watch is the ego attached to the " +
                            "output: criticism of the work reads as criticism of you, and that " +
                            "costs you collaborators.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.SUN, "creative work, children and public standing all move at once"),
                        cancellationFactors = listOf(
                            "An exalted trine lord is hard to spoil; planets combust beside it are the narrowing factor.",
                            "Good for politics and speculation, poor for any role that needs you to be invisible."
                        )
                    ))
                }
            }

            ZodiacSign.TAURUS -> {
                // Saturn-Venus combination for Taurus - yogakaraka
                val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
                val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }

                if (saturnPos != null && saturnPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Vrishabha Yogakaraka Yoga",
                        sanskritName = "वृषभ योगकारक योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.SATURN),
                        houses = listOf(saturnPos.house),
                        description = "Saturn is the planet that makes your life work — slowly, and it " +
                            "holds.",
                        effects = "It rules both your fortune and your career, so success here is the " +
                            "kind built on one job, one property, one reputation held for twenty " +
                            "years, and it keeps its value. Institutions and older people back " +
                            "you. The trade is timing: most of it lands after thirty-six, and the " +
                            "years before can feel like nothing is happening when the foundation " +
                            "is what is being laid.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.SATURN, "the long build finally shows above ground"),
                        cancellationFactors = listOf(
                            "For Taurus, Saturn's dignity is worth more than any benefic's — check it before reading the rest of the chart.",
                            "Trying to rush this is the one reliable way to waste it."
                        )
                    ))
                }

                // Moon in 2nd - 3rd lord in 2nd
                val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
                if (moonPos != null && moonPos.house == 2 && (YogaHelpers.isExalted(moonPos) || YogaHelpers.isInOwnSign(moonPos))) {
                    yogas.add(Yoga(
                        name = "Vrishabha Dhana Yoga",
                        sanskritName = "वृषभ धन योग",
                        category = YogaCategory.DHANA_YOGA,
                        planets = listOf(Planet.MOON),
                        houses = listOf(2),
                        description = "What you say, and how you say it, is what pays.",
                        effects = "Your Moon holds the money house in strength, so income comes through " +
                            "voice, art, food or anything where taste is the product, and family " +
                            "money is usually part of the picture. You feel your finances rather " +
                            "than calculate them, which works better than it sounds until a mood " +
                            "makes the decision. Keep the emotional and the financial in separate " +
                            "rooms and this earns steadily.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 75.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MOON, "earnings and family matters move together"),
                        cancellationFactors = listOf(
                            "A third lord in the second is mixed by nature; the Moon's dignity is what tips it positive.",
                            YogaVoice.weak(Planet.MOON, "the same placement spends as fluently as it earns")
                        )
                    ))
                }
            }

            ZodiacSign.GEMINI -> {
                // Venus-Saturn combination for Gemini
                val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
                val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }

                if (venusPos != null && saturnPos != null && YogaHelpers.areConjunct(venusPos, saturnPos)) {
                    yogas.add(Yoga(
                        name = "Mithuna Raja Yoga",
                        sanskritName = "मिथुन राज योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.VENUS, Planet.SATURN),
                        houses = listOf(venusPos.house),
                        description = "Talent that only pays because you kept at it after it stopped being " +
                            "enjoyable.",
                        effects = "Venus and Saturn together put your returns in creative work, " +
                            "research and anything needing long unglamorous attention, and the " +
                            "break usually comes through a foreign connection or a long-held " +
                            "investment rather than locally. You are drawn to hidden subjects. " +
                            "The pattern produces nothing quickly; quitting at the two-year mark " +
                            "is how people waste it.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 75.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.VENUS, Planet.SATURN, "the long piece of work starts to pay"),
                        cancellationFactors = listOf(
                            "In a benefic house this builds; from the sixth, eighth or twelfth it delays first and delivers late.",
                            "Venus also rules your twelfth, so some of what this earns goes out again on things you chose."
                        )
                    ))
                }

                // Mercury strong for Gemini - lagnesh dignity
                val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }
                if (mercuryPos != null && (YogaHelpers.isExalted(mercuryPos) || YogaHelpers.isInOwnSign(mercuryPos))) {
                    yogas.add(Yoga(
                        name = "Mithuna Budha Yoga",
                        sanskritName = "मिथुन बुध योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(Planet.MERCURY),
                        houses = listOf(mercuryPos.house),
                        description = "Your intellect is the asset the rest of your life is built on.",
                        effects = "Mercury runs both you and your home from strength, so you explain " +
                            "things for a living whether or not that is your job title, and " +
                            "writing, teaching and trading all come naturally. Property and " +
                            "education tend to arrive through the same channel: something you " +
                            "knew, or someone you taught. The risk is breadth — several real " +
                            "talents, none taken far enough to be the one you are known for.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MERCURY, "the thinking turns into both an income and a place to live"),
                        cancellationFactors = listOf(
                            "Strongest where Mercury can be seen: the first, fourth, seventh or tenth house.",
                            "Mercury combust, or with Rahu, makes the cleverness fast and unreliable."
                        )
                    ))
                }
            }

            ZodiacSign.CANCER -> {
                // Mars-Jupiter for Cancer - Yogakaraka Mars
                val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
                if (marsPos != null && marsPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Karka Yogakaraka Yoga",
                        sanskritName = "कर्क योगकारक योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.MARS),
                        houses = listOf(marsPos.house),
                        description = "Mars is the planet that makes your life work: you get results by " +
                            "doing, not deliberating.",
                        effects = "It rules your creativity and your career at once, so technical, " +
                            "physical and engineering work suits you better than the caring " +
                            "professions a Cancer chart usually gets sold. Land and property are " +
                            "a recurring form of the gain, and what you make pushes the career " +
                            "along. The cost is a temper in settings that expect gentleness from " +
                            "you.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MARS, "you build something and it earns"),
                        cancellationFactors = listOf(
                            "For Cancer, Mars's strength matters more than its reputation as a malefic.",
                            YogaVoice.weak(Planet.MARS, "the drive turns into friction at work instead of progress in it")
                        )
                    ))
                }

                // Jupiter in 9th for Cancer - 6th, 9th lord
                val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
                if (jupiterPos != null && jupiterPos.house == 9) {
                    yogas.add(Yoga(
                        name = "Karka Bhagya Yoga",
                        sanskritName = "कर्क भाग्य योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(Planet.JUPITER),
                        houses = listOf(9),
                        description = "Belief, teachers and the long view are where your luck lives.",
                        effects = "Jupiter sits in its own ninth house, and that strength quietly " +
                            "cancels most of the trouble its sixth lordship would otherwise " +
                            "cause: you win arguments by being right and patient rather than " +
                            "loud. Guidance roles fit — teaching, advising, mediating — and " +
                            "foreign places tend to be lucky. A teacher or your father marks a " +
                            "turning point. The failure mode is certainty dressed as tolerance.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 80.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.JUPITER, "a teacher, a belief or a journey changes your direction"),
                        cancellationFactors = listOf(
                            "It is the ninth-house placement that overrides the sixth lordship; from elsewhere this reads very differently.",
                            "Malefics on the ninth make the guidance rigid."
                        )
                    ))
                }
            }

            ZodiacSign.LEO -> {
                // Mars-Jupiter combination for Leo
                val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
                val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }

                if (marsPos != null && jupiterPos != null && YogaHelpers.areConjunct(marsPos, jupiterPos)) {
                    yogas.add(Yoga(
                        name = "Simha Dharma Karma Yoga",
                        sanskritName = "सिंह धर्म कर्म योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.MARS, Planet.JUPITER),
                        houses = listOf(marsPos.house),
                        description = "Fortune arrives through what you do, not through what you wait for.",
                        effects = "Mars and Jupiter together tie property, belief and intelligence to " +
                            "action, so authority comes early and is usually deserved — the " +
                            "useful kind, where people bring you decisions. Land and inheritance " +
                            "figure in the story, often from an older generation, and Jupiter " +
                            "takes the edge off Mars. What to watch: this combination likes being " +
                            "obeyed, and reads disagreement as disloyalty.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MARS, Planet.JUPITER, "the authority and the property both arrive"),
                        cancellationFactors = listOf(
                            "Both are trine lords for you, so their dignity matters more than their natural character.",
                            "Jupiter also rules your eighth, so sudden change comes packaged with the fortune."
                        )
                    ))
                }

                // Sun strong for Leo
                val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
                if (sunPos != null && (YogaHelpers.isExalted(sunPos) || YogaHelpers.isInOwnSign(sunPos))) {
                    yogas.add(Yoga(
                        name = "Simha Surya Yoga",
                        sanskritName = "सिंह सूर्य योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(Planet.SUN),
                        houses = listOf(sunPos.house),
                        description = "You are the authority in the room whether or not you hold the title.",
                        effects = "Your Sun rules you from strength, so constitution, nerve and " +
                            "presence all run high, and senior people and institutions respond to " +
                            "you on sight. Your father, or whoever stood in for one, is a live " +
                            "influence. The cost is that you cannot operate small: you take " +
                            "slights seriously, you need the credit, and the relationships that " +
                            "last are the ones where someone can tell you no.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 90.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.SUN, "recognition arrives, and the responsibility that comes with it"),
                        cancellationFactors = listOf(
                            "This is the strongest form a Leo chart's ruler takes — read the rest of the chart against it, not over it.",
                            "Planets sitting close to your Sun get overshadowed; that is the price of the placement."
                        )
                    ))
                }
            }

            ZodiacSign.VIRGO -> {
                // Venus for Virgo - 2nd, 9th lord
                val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
                if (venusPos != null && venusPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Kanya Lakshmi Yoga",
                        sanskritName = "कन्या लक्ष्मी योग",
                        category = YogaCategory.DHANA_YOGA,
                        planets = listOf(Planet.VENUS),
                        houses = listOf(venusPos.house),
                        description = "What you find beautiful is also what pays.",
                        effects = "Venus holds your money and your fortune at once and is well placed, " +
                            "so income comes through taste — design, hospitality, luxury, " +
                            "anything where refinement is the product — and it usually arrives " +
                            "alongside a partner who is genuinely lucky for you. Speech is part " +
                            "of the earning. The risk is spending at the rate the luck arrives, " +
                            "on the assumption that it keeps arriving.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.VENUS, "money and good fortune show up through the same person or project"),
                        cancellationFactors = listOf(
                            "Venus rules both your second and your ninth, so its affliction costs you income and luck together.",
                            "From the sixth, eighth or twelfth the wealth still comes, but through expenditure and foreign channels."
                        )
                    ))
                }

                // Mercury dignity for Virgo - lagnesh exalted
                val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }
                if (mercuryPos != null && YogaHelpers.isExalted(mercuryPos)) {
                    yogas.add(Yoga(
                        name = "Kanya Uccha Lagnesh Yoga",
                        sanskritName = "कन्या उच्च लग्नेश योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(Planet.MERCURY),
                        houses = listOf(mercuryPos.house),
                        description = "The way your mind works is the thing your whole life is built on.",
                        effects = "Mercury is exalted in your first house while ruling your career, " +
                            "which is as strong as a Virgo chart gets: audit, medicine, " +
                            "engineering, editing and advisory work all pay for what you notice " +
                            "and others miss. Career and identity are the same thing here, which " +
                            "is efficient and also the problem — perfectionism becomes the brake, " +
                            "and your health tracks the state of your standards.",
                        strength = YogaStrength.EXTREMELY_STRONG,
                        strengthPercentage = 95.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MERCURY, "the career that matches who you are finally appears"),
                        cancellationFactors = listOf(
                            "Exalted in the first and ruling the tenth is hard to spoil; do not read the rest of the chart pessimistically over it.",
                            "Mercury with Rahu or Saturn adds anxiety to the precision."
                        )
                    ))
                }
            }

            ZodiacSign.LIBRA -> {
                // Saturn for Libra - Yogakaraka 4th, 5th lord
                val saturnPos = chart.planetPositions.find { it.planet == Planet.SATURN }
                if (saturnPos != null && saturnPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Tula Yogakaraka Yoga",
                        sanskritName = "तुला योगकारक योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.SATURN),
                        houses = listOf(saturnPos.house),
                        description = "Saturn is the planet that makes your life work, and what you build " +
                            "with it lasts.",
                        effects = "It rules your home and your intelligence, so property comes through " +
                            "patience, children and creative work come after effort rather than " +
                            "easily, and a technical education pays you better than a general " +
                            "one. The discipline reads as calm from outside. The trade is the " +
                            "waiting, and the habit of treating enjoyment as something that has " +
                            "to be earned first.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.SATURN, "the house, the qualification or the child arrives after the wait"),
                        cancellationFactors = listOf(
                            "For Libra, a strong Saturn is the best thing in the chart, whatever its general reputation.",
                            "Delay is part of the design here; reading it as denial is the usual mistake."
                        )
                    ))
                }

                // Moon for Libra - 10th lord
                val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
                if (moonPos != null && moonPos.house == 10 && !YogaHelpers.isDebilitated(moonPos)) {
                    yogas.add(Yoga(
                        name = "Tula Karma Yoga",
                        sanskritName = "तुला कर्म योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.MOON),
                        houses = listOf(10),
                        description = "You work with the public, and they respond to you.",
                        effects = "Your Moon rules your career from its own sign in the career house, " +
                            "so work that involves feeding, hosting, caring for or speaking to a " +
                            "lot of people is where this goes, and popularity is a working asset " +
                            "rather than vanity. The career rises and dips in a rhythm worth " +
                            "planning around. The vulnerability is that your mood and your " +
                            "reputation are wired together.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 80.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MOON, "the public side of your work comes forward"),
                        cancellationFactors = listOf(
                            "The Moon in its own sign in the tenth is strong; a weak Moon makes the same placement a career of restarts.",
                            "Malefics on the tenth make the public exposure expensive."
                        )
                    ))
                }
            }

            ZodiacSign.SCORPIO -> {
                // Jupiter-Moon for Scorpio
                val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
                val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }

                if (jupiterPos != null && jupiterPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Vrishchika Dhana Yoga",
                        sanskritName = "वृश्चिक धन योग",
                        category = YogaCategory.DHANA_YOGA,
                        planets = listOf(Planet.JUPITER),
                        houses = listOf(jupiterPos.house),
                        description = "You earn from what you know, and usually from more than one source " +
                            "of it.",
                        effects = "Jupiter holds your money and your intelligence together and is well " +
                            "placed, so income comes from advising, teaching or judgement calls, " +
                            "and children and creative work are part of the financial story " +
                            "rather than separate from it. Optimism about money is mostly " +
                            "justified here. The watch-out is Jupiter's habit of promising the " +
                            "larger version and then having to fund it.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.JUPITER, "money and children or creative work arrive in the same stretch"),
                        cancellationFactors = listOf(
                            "Jupiter rules your second and your fifth, so its affliction hits income and progeny at the same time.",
                            "From a trine this builds steadily; from the twelfth it earns and spends at the same rate."
                        )
                    ))
                }

                // Moon for Scorpio - 9th lord
                if (moonPos != null && moonPos.house == 9 && !YogaHelpers.isDebilitated(moonPos)) {
                    yogas.add(Yoga(
                        name = "Vrishchika Bhagya Yoga",
                        sanskritName = "वृश्चिक भाग्य योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(Planet.MOON),
                        houses = listOf(9),
                        description = "What you feel to be true is usually what turns out to be lucky.",
                        effects = "Your Moon rules fortune from its own sign in the ninth, so belief " +
                            "here is intuitive rather than argued — and it has a good record, " +
                            "because you know things before you can justify them. Your mother or " +
                            "a woman teacher does the work a guru does in other charts. Travel " +
                            "over water and pilgrimage settle you. The caution is following a " +
                            "mood further than the evidence goes.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 80.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MOON, "a journey or a teacher shifts what you believe"),
                        cancellationFactors = listOf(
                            "The ninth lord in its own ninth house is stable fortune; a waning or afflicted Moon makes it intermittent.",
                            "Saturn on the ninth adds a doubt that is worth listening to here."
                        )
                    ))
                }
            }

            ZodiacSign.SAGITTARIUS -> {
                // Sun-Mercury for Sagittarius
                val sunPos = chart.planetPositions.find { it.planet == Planet.SUN }
                val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }

                if (sunPos != null && sunPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Dhanu Bhagya Yoga",
                        sanskritName = "धनु भाग्य योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.SUN),
                        houses = listOf(sunPos.house),
                        description = "Authority comes to you through what you believe, not around it.",
                        effects = "Your Sun rules fortune and is well placed, so institutions with a " +
                            "doctrine — universities, religious bodies, government, the law — are " +
                            "where you rise, and your father or a father figure opens the first " +
                            "door. Foreign work is lucky. Your reputation rests on being seen to " +
                            "be principled, which is an asset right up until it becomes a " +
                            "performance you cannot put down.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 80.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.SUN, "the position and the principle line up"),
                        cancellationFactors = listOf(
                            "The Sun is your fortune lord, so its dignity matters more than its natural harshness.",
                            YogaVoice.weak(Planet.SUN, "the authority arrives late and has to be argued for")
                        )
                    ))
                }

                // Mercury for Sagittarius - 7th, 10th lord
                if (mercuryPos != null && mercuryPos.house == 10) {
                    yogas.add(Yoga(
                        name = "Dhanu Karma Yoga",
                        sanskritName = "धनु कर्म योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.MERCURY),
                        houses = listOf(10),
                        description = "You get ahead through deals and the people in them.",
                        effects = "Mercury is exalted in your career house while ruling your " +
                            "partnerships, so business, writing, teaching and trading all work — " +
                            "and the strongest version involves a partner: a co-founder, an " +
                            "agent, a spouse in the business. Detail work you would not expect " +
                            "from a Sagittarius chart becomes your edge. The risk is talking a " +
                            "deal into existence before the operations can carry it.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MERCURY, "a partnership turns into the career"),
                        cancellationFactors = listOf(
                            "Exalted in the tenth and ruling the seventh is a strong commercial signature; affliction takes the reliability first.",
                            "Without a real partner in the picture this reads smaller than it is."
                        )
                    ))
                }
            }

            ZodiacSign.CAPRICORN -> {
                // Venus for Capricorn - 5th, 10th lord
                val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
                if (venusPos != null && venusPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Makara Raja Yoga",
                        sanskritName = "मकर राज योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.VENUS),
                        houses = listOf(venusPos.house),
                        description = "You get on by making things people want.",
                        effects = "Venus holds your creativity and your career together and is well " +
                            "placed, so arts, entertainment, luxury, design and diplomacy are the " +
                            "fields, and charm is a working tool rather than decoration. Children " +
                            "and creative projects push the career along. What to watch is the " +
                            "Capricorn version of Venus's fault: keeping a client or a " +
                            "relationship happy long past the point where it pays.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.VENUS, "the creative work and the career become the same thing"),
                        cancellationFactors = listOf(
                            "Venus rules a trine and an angle for you, so its dignity is worth checking before anything else.",
                            YogaVoice.weak(Planet.VENUS, "the same placement chases approval instead of building on it")
                        )
                    ))
                }

                // Mars for Capricorn - 4th, 11th lord
                val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
                if (marsPos != null && marsPos.house == 1 && YogaHelpers.isExalted(marsPos)) {
                    yogas.add(Yoga(
                        name = "Makara Ruchaka-Lagna Yoga",
                        sanskritName = "मकर रुचक लग्न योग",
                        category = YogaCategory.MAHAPURUSHA_YOGA,
                        planets = listOf(Planet.MARS),
                        houses = listOf(1),
                        description = "You are built to go first, and here the nerve buys real things.",
                        effects = "Exalted Mars in your first house is the Ruchaka pattern — stamina " +
                            "and a total absence of flinch — and it rules your home and your " +
                            "income, so the courage converts into land, a house, a network that " +
                            "earns. Uniformed, technical and competitive work suits you. The cost " +
                            "is a low tolerance for people who are slower, which reads as " +
                            "contempt whether or not you mean it.",
                        strength = YogaStrength.EXTREMELY_STRONG,
                        strengthPercentage = 95.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MARS, "property and gains arrive through something you started"),
                        cancellationFactors = listOf(
                            "Exalted Mars in the first is the strongest form; from elsewhere it is courage without the same reward.",
                            "Saturn's aspect slows this down and makes it last longer."
                        )
                    ))
                }
            }

            ZodiacSign.AQUARIUS -> {
                // Venus for Aquarius - 4th, 9th lord
                val venusPos = chart.planetPositions.find { it.planet == Planet.VENUS }
                if (venusPos != null && venusPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Kumbha Lakshmi Yoga",
                        sanskritName = "कुम्भ लक्ष्मी योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.VENUS),
                        houses = listOf(venusPos.house),
                        description = "Luck arrives as somewhere good to live.",
                        effects = "Venus holds your home and your fortune at once and is well placed, " +
                            "so property, vehicles and a comfortable, well-made house come more " +
                            "easily than they should, often with help from your mother or from " +
                            "education. Artistic training pays. You are at your most generous " +
                            "when settled. The failure mode is a life arranged entirely around " +
                            "comfort, with the harder work left undone.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.VENUS, "the home and the good fortune arrive together"),
                        cancellationFactors = listOf(
                            "Venus rules an angle and a trine for you, which is why its dignity carries the chart.",
                            "From the sixth, eighth or twelfth the comfort comes abroad rather than at home."
                        )
                    ))
                }

                // Mars for Aquarius - 3rd, 10th lord
                val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
                if (marsPos != null && marsPos.house == 10) {
                    yogas.add(Yoga(
                        name = "Kumbha Karma Yoga",
                        sanskritName = "कुम्भ कर्म योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.MARS),
                        houses = listOf(10),
                        description = "You are known for work that takes nerve.",
                        effects = "Mars rules your career from its own sign in the career house, so " +
                            "engineering, research, security and surgery all fit, and siblings or " +
                            "close peers turn up in the working story. You go at problems rather " +
                            "than around them, which gets results and makes enemies. Watch the " +
                            "pace: the same placement that builds the career burns the body if " +
                            "you never stop.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 80.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MARS, "the career takes a decisive step through work others would not take on"),
                        cancellationFactors = listOf(
                            "Mars in its own sign in the tenth is strong; afflicted, it becomes conflict at work instead of progress.",
                            "Saturn's involvement makes the same career slower and more durable."
                        )
                    ))
                }
            }

            ZodiacSign.PISCES -> {
                // Mars for Pisces - 2nd, 9th lord
                val marsPos = chart.planetPositions.find { it.planet == Planet.MARS }
                if (marsPos != null && marsPos.house in listOf(1, 4, 5, 7, 9, 10)) {
                    yogas.add(Yoga(
                        name = "Meena Dhana Bhagya Yoga",
                        sanskritName = "मीन धन भाग्य योग",
                        category = YogaCategory.RAJA_YOGA,
                        planets = listOf(Planet.MARS),
                        houses = listOf(marsPos.house),
                        description = "Luck follows the moments you were direct — which is not your native " +
                            "language.",
                        effects = "Mars holds your money and your fortune together and is well placed, " +
                            "which for a Pisces chart is the useful contradiction: this is where " +
                            "the backbone comes from. Income follows initiative and plain speech, " +
                            "your father is part of the fortune, and property features. The " +
                            "calibration is the work — directness arrives as bluntness at the " +
                            "wrong moment until you get it right.",
                        strength = YogaStrength.VERY_STRONG,
                        strengthPercentage = 85.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MARS, "money and fortune both move, usually after you push"),
                        cancellationFactors = listOf(
                            "Mars rules your second and your ninth, so its dignity is worth more to you than its malefic reputation.",
                            YogaVoice.weak(Planet.MARS, "the same placement produces arguments about money with family")
                        )
                    ))
                }

                // Moon for Pisces - 5th lord
                val moonPos = chart.planetPositions.find { it.planet == Planet.MOON }
                if (moonPos != null && moonPos.house == 5 && !YogaHelpers.isDebilitated(moonPos)) {
                    yogas.add(Yoga(
                        name = "Meena Putra Yoga",
                        sanskritName = "मीन पुत्र योग",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(Planet.MOON),
                        houses = listOf(5),
                        description = "Children, intuition and what you create all come from the same well.",
                        effects = "Your Moon rules the fifth from its own sign there, so you teach, " +
                            "parent and create by feel and it works — students and children " +
                            "respond to you in a way that has little to do with technique. " +
                            "Imagination is productive here rather than idle, and romance runs " +
                            "warm. The caution is that feeling is also your decision-making " +
                            "method, and money matters need a second opinion.",
                        strength = YogaStrength.STRONG,
                        strengthPercentage = 80.0,
                        isAuspicious = true,
                        activationPeriod = YogaVoice.window(Planet.MOON, "a child, a creative run or a romance changes the shape of your life"),
                        cancellationFactors = listOf(
                            "The fifth lord in its own fifth house is strong; a waning or afflicted Moon makes the creativity moody rather than productive.",
                            "Jupiter's aspect on the fifth is what turns this into recognised work."
                        )
                    ))
                }
            }
        }

        return yogas
    }

    // ==================== LAGNA STRENGTH YOGAS ====================

    private fun evaluateLagnaStrengthYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>,
        ascendantSign: ZodiacSign
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Count planets in lagna
        val planetsInLagna = chart.planetPositions.filter { it.house == 1 }
        if (planetsInLagna.size >= 3) {
            val beneficCount = planetsInLagna.count { it.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON) }
            val isPositive = beneficCount >= 2

            val strength = if (isPositive) 70.0 + beneficCount * 5 else 50.0

            yogas.add(Yoga(
                name = if (isPositive) "Graha Sammelan Lagna Yoga" else "Graha Sanghata Lagna Yoga",
                sanskritName = if (isPositive) "ग्रह सम्मेलन लग्न योग" else "ग्रह संघात लग्न योग",
                category = if (isPositive) YogaCategory.SPECIAL_YOGA else YogaCategory.CONJUNCTION_YOGA,
                planets = planetsInLagna.map { it.planet },
                houses = listOf(1),
                description = "${planetsInLagna.size} planets stand in your first house — you are a lot of " +
                    "person in one place.",
                effects = if (isPositive)
                    "Most of them are benefics, so the crowd works in your favour: several real talents, a " +
                        "presence people remember, and enough self-belief to use both. Your life stays " +
                        "centred on you in a way that is productive rather than vain. The cost is that " +
                        "everything here is first-person, and you find it hard to imagine the room not " +
                        "being about you."
                else
                    "They do not all want the same thing, so the drives compete and the first few decades " +
                        "can go on arguing with themselves. There is more power here than most charts " +
                        "carry; it just has to be pointed somewhere. Choose one thing and this becomes " +
                        "formidable — keep all of them and it stays noise.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = isPositive,
                activationPeriod = YogaVoice.window(planetsInLagna.map { it.planet }, "whichever of them is running sets the tone for everything else"),
                cancellationFactors = listOf(
                    "The balance of benefics to malefics in the group decides which way this reads.",
                    "Your first lord's condition decides whether the crowd is organised or just loud."
                )
            ))
        }

        // Digbala in Lagna - Jupiter or Mercury
        val jupiterPos = chart.planetPositions.find { it.planet == Planet.JUPITER }
        val mercuryPos = chart.planetPositions.find { it.planet == Planet.MERCURY }

        if (jupiterPos?.house == 1 || mercuryPos?.house == 1) {
            val digbalaplanet = if (jupiterPos?.house == 1) Planet.JUPITER else Planet.MERCURY
            val pos = if (jupiterPos?.house == 1) jupiterPos else mercuryPos!!

            yogas.add(Yoga(
                name = "Lagna Digbala Yoga",
                sanskritName = "लग्न दिग्बल योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = listOf(digbalaplanet),
                houses = listOf(1),
                description = "${digbalaplanet.displayName} is in the one house where it is strongest, and " +
                    "that house is you.",
                effects = if (digbalaplanet == Planet.JUPITER)
                    "People treat you as the adult in the room, often before you feel like one: your " +
                        "advice gets taken, your judgement gets trusted, and older people back you. " +
                        "Optimism is a working asset here. The failure mode is saying yes to more than " +
                        "fits, and preferring the principle to the particular person in front of you."
                else
                    "You are quick, adaptable and easy to underestimate, and you keep looking younger " +
                        "than the room expects. Conversation and commerce both come naturally, and you " +
                        "can hold several things at once. The failure mode is thinking about it instead " +
                        "of doing it, and mistaking having explained a thing for having finished it.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 80.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(digbalaplanet, "this runs at full volume rather than in the background"),
                cancellationFactors = listOf(
                    "Directional strength is positional, so it holds even when the sign is unremarkable.",
                    YogaVoice.weak(digbalaplanet, "the placement still helps, but it stops being the best thing in the chart")
                )
            ))
        }

        return yogas
    }

    // ==================== BHAVA LAGNA RELATIONSHIP YOGAS ====================

    private fun evaluateBhavaLagnaYogas(chart: VedicChart, houseLords: Map<Int, Planet>): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Check 1-5-9 trikona lord connections (dharma triangle)
        val lord1 = houseLords[1]
        val lord5 = houseLords[5]
        val lord9 = houseLords[9]

        val lord1Pos = if (lord1 != null) chart.planetPositions.find { it.planet == lord1 } else null
        val lord5Pos = if (lord5 != null) chart.planetPositions.find { it.planet == lord5 } else null
        val lord9Pos = if (lord9 != null) chart.planetPositions.find { it.planet == lord9 } else null

        // 1st and 5th lord connection
        if (lord1Pos != null && lord5Pos != null) {
            val connected = YogaHelpers.areConjunct(lord1Pos, lord5Pos) ||
                    YogaHelpers.isAspecting(lord1Pos, lord5Pos) ||
                    YogaHelpers.isAspecting(lord5Pos, lord1Pos)

            if (connected) {
                val isConjunct = YogaHelpers.areConjunct(lord1Pos, lord5Pos)
                val strength = if (isConjunct) 80.0 else 70.0

                yogas.add(Yoga(
                    name = "Lagnesh-Panchamesh Yoga",
                    sanskritName = "लग्नेश पंचमेश योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOfNotNull(lord1, lord5).distinct(),
                    houses = listOf(lord1Pos.house, lord5Pos.house).distinct(),
                    description = "Who you are and what you make are the same statement.",
                    effects = "Your first and fifth lords back each other, ${lord1!!.displayName} ${if (isConjunct) "sitting with" else "looking at"} " +
                        "${lord5!!.displayName}, so you are recognised for output rather than " +
                        "position and your intelligence is the applied kind — it shows up as " +
                        "things that exist. Children tend to resemble you in temperament. The " +
                        "practical reading: make something and show it, rather than waiting to be " +
                        "handed the role.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord1, lord5, "what you make starts to be what you are known for"),
                    cancellationFactors = listOf(
                        "Both are trine lords, so their dignity sets the scale rather than deciding whether it works.",
                        "From the sixth, eighth or twelfth it still produces, later and more privately."
                    )
                ))
            }
        }

        // 1st and 9th lord connection
        if (lord1Pos != null && lord9Pos != null) {
            val connected = YogaHelpers.areConjunct(lord1Pos, lord9Pos) ||
                    YogaHelpers.isAspecting(lord1Pos, lord9Pos) ||
                    YogaHelpers.isAspecting(lord9Pos, lord1Pos)

            if (connected) {
                val isConjunct = YogaHelpers.areConjunct(lord1Pos, lord9Pos)
                val strength = if (isConjunct) 85.0 else 75.0

                yogas.add(Yoga(
                    name = "Lagnesh-Bhagyesh Yoga",
                    sanskritName = "लग्नेश भाग्येश योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOfNotNull(lord1, lord9).distinct(),
                    houses = listOf(lord1Pos.house, lord9Pos.house).distinct(),
                    description = "The classical signature of a lucky life: opportunity keeps arriving " +
                        "through people who vouch for you.",
                    effects = "Your first and ninth lords work together, ${lord1!!.displayName} ${if (isConjunct) "sitting with" else "looking at"} " +
                        "${lord9!!.displayName}, and the luck is nearly always carried by a " +
                        "person — a teacher, your father, someone senior who decided you were " +
                        "worth backing. You are principled in a way others can predict, which is " +
                        "why they back you. Long journeys pay. The one caution is passivity: luck " +
                        "this reliable can stop you building the muscle for when it thins.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord1, lord9, "fortune arrives through a person rather than a plan"),
                    cancellationFactors = listOf(
                        "If either lord is exalted or in its own sign, this is a full Lakshmi Yoga and should be read much larger.",
                        "Afflicted lords delay the fortune rather than cancel it; it tends to start after thirty."
                    )
                ))
            }
        }

        // Check 1-10 lord connection (karma yoga)
        val lord10 = houseLords[10]
        val lord10Pos = if (lord10 != null) chart.planetPositions.find { it.planet == lord10 } else null

        if (lord1Pos != null && lord10Pos != null) {
            val connected = YogaHelpers.areConjunct(lord1Pos, lord10Pos) ||
                    YogaHelpers.isAspecting(lord1Pos, lord10Pos) ||
                    YogaHelpers.isAspecting(lord10Pos, lord1Pos) ||
                    (lord1Pos.house == 10 || lord10Pos.house == 1)

            if (connected) {
                val strength = 80.0

                yogas.add(Yoga(
                    name = "Lagnesh-Karmesh Yoga",
                    sanskritName = "लग्नेश कर्मेश योग",
                    category = YogaCategory.RAJA_YOGA,
                    planets = listOfNotNull(lord1, lord10).distinct(),
                    houses = listOf(lord1Pos.house, lord10Pos.house).distinct(),
                    description = "Your work and your identity point the same way.",
                    effects = "${lord1!!.displayName} and ${lord10!!.displayName} are connected, so you " +
                        "are known for what you do and the work looks like you rather than like a " +
                        "role you were handed: self-made, recognisable, hard to delegate. " +
                        "Authority follows competence here rather than seniority. The cost is " +
                        "having no separate self to retreat into when work goes badly, and you " +
                        "will keep going when you should stop.",
                    strength = YogaHelpers.strengthFromPercentage(strength),
                    strengthPercentage = strength,
                    isAuspicious = true,
                    activationPeriod = YogaVoice.window(lord1, lord10, "the career and the name you make take their real shape"),
                    cancellationFactors = listOf(
                        "An angle-to-first connection is durable — dignity changes the scale, not the direction.",
                        "If either lord is weak, the recognition lags the competence by years."
                    )
                ))
            }
        }

        return yogas
    }

    // ==================== SPECIAL LAGNA COMBINATIONS ====================

    private fun evaluateSpecialLagnaCombinations(
        chart: VedicChart,
        houseLords: Map<Int, Planet>,
        ascendantSign: ZodiacSign
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Shubha Lagna - Benefic in Lagna
        val beneficsInLagna = chart.planetPositions.filter {
            it.house == 1 && it.planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)
        }

        if (beneficsInLagna.isNotEmpty()) {
            val jupiterPresent = beneficsInLagna.any { it.planet == Planet.JUPITER }
            val strength = if (jupiterPresent) 85.0 else 70.0

            yogas.add(Yoga(
                name = "Shubha Lagna Yoga",
                sanskritName = "शुभ लग्न योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = beneficsInLagna.map { it.planet },
                houses = listOf(1),
                description = "People find you easy to be around before you have said anything.",
                effects = "${YogaVoice.names(beneficsInLagna.map { it.planet })} in your first house " +
                    "means appearance, manner and reputation all run ahead of your actual track " +
                    "record, which opens doors — and you have the temperament to keep them open. " +
                    "Beginnings go well. The thing to watch is that likeability is a soft skill " +
                    "standing in for a hard one: charm gets you the meeting, and it is not what " +
                    "wins it.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(beneficsInLagna.map { it.planet }, "the ease shows most clearly"),
                cancellationFactors = listOf(
                    "Jupiter here is the strongest form; Venus and Mercury are lighter versions of the same thing.",
                    "A malefic in the same house splits the impression people have of you."
                )
            ))
        }

        // Malefics in 3, 6, 11 - Upachaya positions favorable for malefics
        val maleficsInUpachaya = chart.planetPositions.filter {
            it.planet in listOf(Planet.SUN, Planet.MARS, Planet.SATURN, Planet.RAHU, Planet.KETU) &&
                    it.house in listOf(3, 6, 11)
        }

        if (maleficsInUpachaya.size >= 2) {
            val strength = 70.0 + (maleficsInUpachaya.size - 2) * 5

            yogas.add(Yoga(
                name = "Papa Upachaya Yoga",
                sanskritName = "पाप उपचय योग",
                category = YogaCategory.SPECIAL_YOGA,
                planets = maleficsInUpachaya.map { it.planet },
                houses = maleficsInUpachaya.map { it.house }.distinct(),
                description = "The hard planets sit in the three houses where hardness actually pays.",
                effects = "${maleficsInUpachaya.size} malefics in the third, sixth and eleventh is the " +
                    "classical exception to malefics being a problem: you get sharper under " +
                    "pressure, you outlast opposition rather than beating it in one move, and " +
                    "gains come from effort and then compound. Strategy is a real strength here. " +
                    "The cost is looking for a fight on the days there is not one.",
                strength = YogaHelpers.strengthFromPercentage(strength),
                strengthPercentage = strength,
                isAuspicious = true,
                activationPeriod = YogaVoice.window(maleficsInUpachaya.map { it.planet }, "struggle turns into gain instead of damage"),
                cancellationFactors = listOf(
                    "This holds only from the third, sixth and eleventh — the same planets elsewhere read very differently.",
                    "Strong malefics give you the fight and the win; weak ones give you only the fight."
                )
            ))
        }

        // Kendradhipati Dosha check for benefics owning kendras
        val kendraLords = listOf(1, 4, 7, 10).mapNotNull { houseLords[it] }.distinct()
        val beneficKendraLords = kendraLords.filter { it in listOf(Planet.JUPITER, Planet.VENUS) }

        if (beneficKendraLords.isNotEmpty()) {
            // Check if any benefic kendra lord is afflicted or in dusthana
            for (planet in beneficKendraLords) {
                val pos = chart.planetPositions.find { it.planet == planet }
                if (pos != null && pos.house in listOf(6, 8, 12)) {
                    yogas.add(Yoga(
                        name = "Kendradhipati Dosha",
                        sanskritName = "केन्द्राधिपति दोष",
                        category = YogaCategory.SPECIAL_YOGA,
                        planets = listOf(planet),
                        houses = listOf(pos.house),
                        description = "A benefic with an administrative job: good intentions, partial " +
                            "delivery.",
                        effects = "${planet.displayName} is a natural benefic whose lordship of an " +
                            "angle costs it most of its goodwill, and from house ${pos.house} it " +
                            "struggles to deliver what it promises. Nothing here is malicious — " +
                            "plans in its areas start well and need help to finish. Treat its " +
                            "promises in your chart as things to support deliberately rather than " +
                            "things to count on.",
                        strength = YogaStrength.MODERATE,
                        strengthPercentage = 50.0,
                        isAuspicious = false,
                        activationPeriod = YogaVoice.window(planet, "its areas ask for support rather than supply it"),
                        cancellationFactors = listOf(
                            "Conjunction with a trine lord cancels this outright.",
                            YogaVoice.strong(planet, "the promise is restored and the dosha stops mattering"),
                            "Jupiter's aspect gives back most of what the lordship took."
                        )
                    ))
                }
            }
        }

        return yogas
    }

    // ==================== NAVAMSHA LAGNA YOGAS ====================

    private fun evaluateNavamshaLagnaYogas(
        chart: VedicChart,
        houseLords: Map<Int, Planet>,
        ascendantSign: ZodiacSign
    ): List<Yoga> {
        val yogas = mutableListOf<Yoga>()

        // Check for Pushkara Navamsha rising
        val ascDegree = chart.ascendant % 30
        val pushkaraNavamshas = mapOf(
            ZodiacSign.ARIES to listOf(7, 9),      // 21-23.20, 26.40-30
            ZodiacSign.TAURUS to listOf(3, 5),     // 6.40-10, 13.20-16.40
            ZodiacSign.GEMINI to listOf(1, 6),     // 0-3.20, 16.40-20
            ZodiacSign.CANCER to listOf(1, 3),     // 0-3.20, 6.40-10
            ZodiacSign.LEO to listOf(5, 7),        // 13.20-16.40, 20-23.20
            ZodiacSign.VIRGO to listOf(6, 8),      // 16.40-20, 23.20-26.40
            ZodiacSign.LIBRA to listOf(7, 9),      // 20-23.20, 26.40-30
            ZodiacSign.SCORPIO to listOf(3, 5),    // 6.40-10, 13.20-16.40
            ZodiacSign.SAGITTARIUS to listOf(1, 6), // 0-3.20, 16.40-20
            ZodiacSign.CAPRICORN to listOf(1, 3),  // 0-3.20, 6.40-10
            ZodiacSign.AQUARIUS to listOf(5, 7),   // 13.20-16.40, 20-23.20
            ZodiacSign.PISCES to listOf(6, 8)      // 16.40-20, 23.20-26.40
        )

        val navamshaNumber = ((ascDegree / 3.333333).toInt() % 9) + 1
        val isPushkaraNavamsha = pushkaraNavamshas[ascendantSign]?.contains(navamshaNumber) == true

        if (isPushkaraNavamsha) {
            yogas.add(Yoga(
                name = "Pushkara Navamsha Lagna",
                sanskritName = "पुष्कर नवांश लग्न",
                category = YogaCategory.SPECIAL_YOGA,
                planets = emptyList(),
                houses = listOf(1),
                description = "Your beginnings tend to be looked after, usually from a direction you did " +
                    "not expect.",
                effects = "The ascendant falls in a Pushkara navamsha, a narrow band that classically " +
                    "reads as nourished rather than merely well placed: things you start find the " +
                    "support they need, and you end up looking after someone. It is a quiet " +
                    "placement — it protects rather than propels, and it will not make a hard " +
                    "chart easy, only survivable.",
                strength = YogaStrength.STRONG,
                strengthPercentage = 75.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("it has been running since birth, and shows in how your beginnings go"),
                cancellationFactors = listOf(
                    "This strengthens the first house, so read it alongside your first lord rather than instead of it.",
                    "Malefics on the ascendant reduce it without removing it."
                )
            ))
        }

        // Check if Rashi and Navamsha lagna are same (Vargottama Lagna)
        val navamshaSign = YogaHelpers.getNavamshaSign(chart.ascendant)
        if (ascendantSign == navamshaSign) {
            yogas.add(Yoga(
                name = "Vargottama Lagna",
                sanskritName = "वर्गोत्तम लग्न",
                category = YogaCategory.SPECIAL_YOGA,
                planets = emptyList(),
                houses = listOf(1),
                description = "What the chart promises about you tends to actually happen.",
                effects = "Your ascendant holds the same sign in the birth chart and in the navamsha, " +
                    "so there is one version of you, consistent across rooms, and people come to " +
                    "rely on it quickly. Everything else the chart says about your character is " +
                    "amplified rather than diluted, good and bad alike. In practice it means " +
                    "readings taken from your ascendant land more reliably than they do for most " +
                    "charts.",
                strength = YogaStrength.VERY_STRONG,
                strengthPercentage = 85.0,
                isAuspicious = true,
                activationPeriod = YogaVoice.alwaysOn("it is a fixed feature of the chart rather than something you wait for"),
                cancellationFactors = listOf(
                    "Vargottama strengthens; it does not soften. Difficulties in the first house are consistent too.",
                    "Read this with your first lord's dignity — together they set how much of the promise you get."
                )
            ))
        }

        return yogas
    }
}
