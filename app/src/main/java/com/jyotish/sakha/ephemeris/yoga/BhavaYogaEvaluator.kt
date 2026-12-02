package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.common.StringKeyYogaExpanded
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.core.model.Planet

/**
 * Bhava Yoga Evaluator - House Lord Placements
 *
 * Evaluates the 144 Bhava Yogas (12 House Lords x 12 Houses).
 * These yogas describe the results of a house lord being placed in a specific house.
 *
 * Logic covers:
 * - Lord of House X in House Y
 * - Dignity of the lord (Exalted, Own, Friend, Enemy, Debilitated)
 * - Nature of the connection (Kendra, Trikona, Dusthana)
 *
 * @author JyotishSakha
 */
class BhavaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.BHAVA_YOGA

    override fun evaluate(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val houseLords = YogaHelpers.getHouseLords(ascendantSign)

        // Iterate through all 12 lords
        for (lordHouse in 1..12) {
            val lordPlanet = houseLords[lordHouse] ?: continue
            val lordPos = chart.planetPositions.find { it.planet == lordPlanet } ?: continue
            
            val placementHouse = lordPos.house
            
            // Create the yoga
            val yoga = createBhavaYoga(chart, lordHouse, placementHouse, lordPos, lordPlanet)
            yogas.add(yoga)
        }

        return yogas
    }

    private fun createBhavaYoga(
        chart: VedicChart,
        lordHouse: Int,
        placementHouse: Int,
        lordPos: com.jyotish.sakha.core.model.PlanetPosition,
        lordPlanet: Planet
    ): Yoga {
        // Determine Auspiciousness
        val isDusthanaPlacement = placementHouse in listOf(6, 8, 12)
        val isDusthanaLord = lordHouse in listOf(6, 8, 12)
        
        // Viparita Raja Yoga logic is handled elsewhere, but for general Bhava results:
        // Dusthana lord in Dusthana is generally good (Viparita)
        // Kendra/Trikona lord in Dusthana is weak
        // Any lord in Kendra/Trikona is generally strong
        
        var isAuspicious = true
        var strengthVal = 50.0 // Base
        
        // Modify strength based on dignity
        if (YogaHelpers.isExalted(lordPos)) strengthVal += 30.0
        else if (YogaHelpers.isInOwnSign(lordPos)) strengthVal += 20.0
        else if (YogaHelpers.isInFriendSign(lordPos)) strengthVal += 10.0
        else if (YogaHelpers.isInEnemySign(lordPos)) {
            strengthVal -= 10.0
            isAuspicious = false // Tend towards negative
        }
        else if (YogaHelpers.isDebilitated(lordPos)) {
            strengthVal -= 20.0
            isAuspicious = false
        }
        
        // Modify based on house placement
        if (placementHouse in listOf(1, 4, 7, 10, 5, 9)) {
            strengthVal += 10.0
        } else if (placementHouse in listOf(6, 8, 12)) {
            if (!isDusthanaLord) {
                strengthVal -= 15.0
                isAuspicious = false
            } else {
                // Dusthana lord in Dusthana -> Viparita -> Positive/Strong
                strengthVal += 10.0 
                isAuspicious = true 
            }
        }
        
        // Determine String Keys
        // Title: "Lord of X in Y"
        // We use the generic key and formatting in the UI/Text generation phase, 
        // but here we just assign the yoga name.
        // Since we need localized Name, we can't easily put "Lord of 1 in 1" as pure string.
        // The Yoga data class takes a string name. 
        // We will store the internal code and let localization handle it, 
        // OR construct a localized-ready string if the system supports it.
        // The system seems to use `Yoga.name` as a key or display text.
        // Looking at `YogaAnalysis.toPlainText`, it tries `YogaLocalization.getLocalizedYogaName`.
        // So we should give a standard English name like "Lord of 1 in 1".
        
        val yogaName = "Lord of $lordHouse in House $placementHouse"

        // Nepali still reads the key table below. The English is written here, at
        // the one point in the code that knows which two houses are involved — the
        // keys are placeholders like "positive results related to {0} and {1}",
        // which is exactly the kind of sentence this rewrite exists to remove.
        val effectsKey = if (lordHouse == 1) {
            when (placementHouse) {
                1 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_1
                2 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_2
                3 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_3
                4 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_4
                5 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_5
                6 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_6
                7 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_7
                8 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_8
                9 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_9
                10 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_10
                11 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_11
                12 -> StringKeyYogaExpanded.EFFECT_LORD_1_IN_12
                else -> StringKeyYogaExpanded.EFFECT_GENERIC_MIXED
            }
        } else {
            if (isAuspicious) StringKeyYogaExpanded.EFFECT_GENERIC_GOOD
            else StringKeyYogaExpanded.EFFECT_GENERIC_BAD
        }

        return Yoga(
            name = yogaName,
            sanskritName = "Bhava Yoga $lordHouse-$placementHouse",
            category = YogaCategory.BHAVA_YOGA,
            planets = listOf(lordPlanet),
            houses = listOf(placementHouse),
            description = summaryFor(lordHouse, placementHouse),
            effects = effectsFor(lordHouse, placementHouse),
            strength = YogaHelpers.strengthFromPercentage(strengthVal.coerceIn(0.0, 100.0)),
            strengthPercentage = strengthVal.coerceIn(0.0, 100.0),
            isAuspicious = isAuspicious,
            activationPeriod = YogaVoice.window(lordPlanet, "this placement does most of its work"),
            cancellationFactors = emptyList(),

            // Add high-precision keys
            nameKey = StringKeyYogaExpanded.YOGA_BHAVA_LORD_PLACEMENT,
            effectsKey = effectsKey
        )
    }

    /**
     * One sentence, for the collapsed card. It says what this placement means and
     * nothing about how it was derived — the name above it already carries that.
     */
    private fun summaryFor(lordHouse: Int, placementHouse: Int): String {
        val matter = shortMatter[lordHouse - 1]
        if (lordHouse == placementHouse) {
            return "Your $matter sit in their own house, which is the strongest place for them."
        }
        val arena = arenas[placementHouse - 1]
        return when (relativeHouse(lordHouse, placementHouse) % 3) {
            0 -> "Your $matter run through $arena."
            1 -> "Your $matter are worked out through $arena."
            else -> "Your $matter reach you through $arena."
        }
    }

    /**
     * Three sentences, each varying on a different axis, so that two lords sitting
     * in the same house do not produce the same paragraph: what the lord carries,
     * what the house it landed in does to whatever it is given, and what it costs —
     * the last read from the placement counted from the lord's own house, which is
     * the measure the classical texts actually use for this.
     */
    private fun effectsFor(lordHouse: Int, placementHouse: Int): String {
        val opening = "What moves here is ${matters[lordHouse - 1]}."
        val houseEffect = if (lordHouse % 2 == 1) {
            houseDoesOdd[placementHouse - 1]
        } else {
            houseDoesEven[placementHouse - 1]
        }
        val tail = if (lordHouse == 1) {
            ascendantTail[placementHouse - 1]
        } else {
            costs[relativeHouse(lordHouse, placementHouse) - 1]
        }
        return "$opening $houseEffect $tail"
    }

    /** The placement counted from the lord's own house, 1 for its own house. */
    private fun relativeHouse(lordHouse: Int, placementHouse: Int): Int =
        ((placementHouse - lordHouse + 12) % 12) + 1

    private val matters = listOf(
        "your body, your health and the way you come across",
        "your money, your voice and what your family hands you",
        "your nerve, your siblings and the short effortful moves you make",
        "your home, your mother and your sense of having somewhere to stand",
        "your intelligence, your children and whatever you make for its own sake",
        "your debts, your working routine and everything you have to fight",
        "your marriage, your partners and every one-to-one deal you make",
        "your crises, other people's money and everything you inherit",
        "your luck, your beliefs and your teachers",
        "your career, your standing and what you are known for",
        "your gains, your networks and the things you want",
        "your expenses, your solitude and everything you let go of"
    )

    private val shortMatter = listOf(
        "health and sense of self",
        "money and speech",
        "nerve and siblings",
        "home and mother",
        "mind and children",
        "work and conflict",
        "marriage and partners",
        "crises and inheritance",
        "luck and belief",
        "career and standing",
        "gains and networks",
        "expenses and solitude"
    )

    private val arenas = listOf(
        "your own body and name",
        "money, speech and family",
        "effort, courage and the people beside you",
        "home, land and the inner life",
        "creation, children and the mind",
        "work, conflict and the daily grind",
        "partnership and the people opposite you",
        "crisis, secrecy and other people's resources",
        "fortune, belief and the long view",
        "career and public life",
        "income, networks and desire",
        "loss, distance and withdrawal"
    )

    private val houseDoesOdd = listOf(
        "The first house makes it personal: you stop having the thing and start being it, and people read it off you before you speak.",
        "The second house turns whatever it holds into something countable — it gets funded, it gets talked about, and the family has an opinion about it.",
        "The third house makes it depend on your own effort; nothing here arrives, it is taken, in short pushes rather than one long campaign.",
        "The fourth house pulls it inward: it affects where you live and how settled you feel far more than anything visible from outside.",
        "The fifth house makes it creative and slightly reckless — it comes out as something you made, and attracts attention you did not plan for.",
        "The sixth house turns it into work and friction: it improves, but only through routine, dispute and the slow grinding down of an obstacle.",
        "The seventh house puts it in someone else's hands — it happens through a partner, a client or an opponent, rarely alone.",
        "The eighth house makes it sudden and hidden: long quiet stretches, then a change that arrives all at once and cannot be undone.",
        "The ninth house widens it into principle and distance — it ends up tied to travel, teachers, belief or a father figure.",
        "The tenth house makes it public and makes it your job: it shows in your reputation, and it gets judged.",
        "The eleventh house converts it into gain and into company: it multiplies, and it arrives through people rather than effort.",
        "The twelfth house drains it out of view — it costs, it happens abroad or in private, and what returns is not what was spent."
    )

    private val houseDoesEven = listOf(
        "Placed in the first house it becomes part of your constitution rather than part of your circumstances; it is the first thing about you anyone notices.",
        "In the second house it becomes a matter of resources and of speech: it is funded, it is discussed, and it is held onto.",
        "In the third house it stays close and stays manual — siblings, neighbours, short trips, repeated effort, no shortcut.",
        "In the fourth house it settles: quiet, domestic, tied to property and to whoever raised you, and felt rather than displayed.",
        "In the fifth house it becomes something you author — children, work you enjoy, speculation — and it carries the risk that comes with authorship.",
        "In the sixth house it survives by fighting: it is the area where you accumulate both competence and wear, and where debt and illness collect.",
        "In the seventh house it is negotiated rather than decided: contracts, marriage, and the plain fact that the other party has a vote.",
        "In the eighth house it goes underground — dormant for years, then transformed by an event you did not schedule.",
        "In the ninth house it acquires a philosophy: it stops being a practical matter and becomes something you believe about the world.",
        "In the tenth house it becomes your public record, which means it rewards you in status and punishes you in scrutiny.",
        "In the eleventh house it becomes profitable and social: the returns are real, and they depend on the network holding.",
        "In the twelfth house it withdraws — foreign places, institutions, sleep, solitude — and its results are mostly invisible to the people around you."
    )

    private val costs = listOf(
        "The lord is in its own house, the strongest form of this placement. The risk is not weakness but self-containment: this area runs on its own and stops asking anything of the rest of your life.",
        "From its own house it has moved one step, into resources — the matter pays for itself, but it turns conservative, and you end up protecting it rather than extending it.",
        "It has landed in the third from its own house, so nothing here matures by itself: it stays dependent on you pushing, and stalls the moment you stop.",
        "It sits four houses from home, which turns the matter inward — stable, but the satisfaction is private and hard to show anyone.",
        "Five houses from its own, so this area is fertile and gets you noticed. The matching risk is that you gamble with it once it is finally going well.",
        "It has fallen into the sixth from its own house, and that is the weak link here: the matter erodes quietly through debt, argument or plain wear, and rarely announces it.",
        "Seven houses from home leaves this part of life permanently opposite you — nothing in it gets settled without someone else's agreement.",
        "It has dropped into the eighth from its own house, the fault line in this chart: expect one disruption large enough to reset the area, arriving by timing rather than by degrees.",
        "Nine houses from its own, which is genuinely fortunate. The cost is complacency — it works well enough that you stop maintaining it.",
        "It stands in the tenth from its own house, so this part of life becomes visible and becomes performance: it succeeds publicly and gets less honest in private.",
        "Eleven houses on from home, so the area pays. The risk is that the gain becomes the point and the thing itself gets neglected.",
        "It has slipped into the twelfth from its own house, so there is steady leakage: the area costs more than it returns, and what comes back arrives somewhere other than where you spent."
    )

    private val ascendantTail = listOf(
        "Because this is your ascendant lord, you are both the subject and the instrument: strong constitution, strong will, and a habit of making everything a test of yourself.",
        "Because this is your ascendant lord, your vitality is invested in earning and speaking — you fund yourself, and your family reads your success as theirs.",
        "Because this is your ascendant lord, you are self-propelled: what you have, you took, and you are more comfortable in motion than settled.",
        "Because this is your ascendant lord, you are anchored to a place and a person — usually the house, usually the mother — and you do not do well uprooted.",
        "Because this is your ascendant lord, you are recognised for what you make and what you know, and you take risks steadier people would decline.",
        "Because this is your ascendant lord, your energy goes into service, dispute and repair; you are competent under pressure and pay for it in health if you never stop.",
        "Because this is your ascendant lord, you become yourself through other people — marriage and partnership change you more than any job will.",
        "Because this is your ascendant lord, your life is periodically rebuilt rather than extended, and you have an unusual tolerance for what frightens other people.",
        "Because this is your ascendant lord, fortune follows you and belief matters to you — you need something to be true, not merely useful.",
        "Because this is your ascendant lord, you are close to identical with your work, which is why the working years feel complete and the idle ones feel like nothing.",
        "Because this is your ascendant lord, you gain steadily and you gain through people; what to watch is wanting becoming a permanent condition.",
        "Because this is your ascendant lord, part of you is always elsewhere — abroad, asleep or inward — and you spend on things that do not show."
    )
}
