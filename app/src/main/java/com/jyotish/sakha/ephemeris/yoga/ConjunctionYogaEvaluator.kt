package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.common.StringKeyYogaExpanded
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils

/**
 * Conjunction Yoga Evaluator - Planetary Unions (Yuti)
 *
 * Evaluates conjunctions of 2 or more planets.
 * - Identifies specific named conjunctions (e.g., Budhaditya).
 * - identifying generic 2, 3, 4+ planet combinations.
 *
 * @author JyotishSakha
 */
class ConjunctionYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.CONJUNCTION_YOGA

    override fun evaluate(context: YogaContext): List<Yoga> {
        val chart = context.wholeSignChart
        val yogas = mutableListOf<Yoga>()
        
        // Group planets by Whole-Sign house (Sign conjunction)
        // We consider Rahu/Ketu for conjunctions as well
        val planetsByHouse = context.planetsByHouse
        
        planetsByHouse.forEach { (house, positions) ->
            if (positions.size >= 2) {
                // 1. Evaluate pairs (2-planet combinations)
                for (i in positions.indices) {
                    for (j in i + 1 until positions.size) {
                        val p1 = positions[i]
                        val p2 = positions[j]
                        
                        // Check if they are conjunct by degree (closer orb) for stronger effect?
                        // Classically sign conjunction is enough for Yuti, but degree is stronger.
                        // We will use sign conjunction as base.
                        
                        val pairYoga = createPairYoga(chart, p1, p2, house)
                        if (pairYoga != null) {
                            yogas.add(pairYoga)
                        }
                    }
                }
                
                // 2. Evaluate larger groups (3+ planets)
                if (positions.size >= 3) {
                    yogas.add(createGroupYoga(chart, positions, house))
                }
            }
        }
        
        return YogaHelpers.applyShadbalaToYogas(yogas, context)
    }

    private fun createPairYoga(
        chart: VedicChart,
        p1: com.jyotish.sakha.core.model.PlanetPosition,
        p2: com.jyotish.sakha.core.model.PlanetPosition,
        house: Int
    ): Yoga? {
        val planets = listOf(p1.planet, p2.planet).sortedBy { it.ordinal }
        val planet1 = planets[0]
        val planet2 = planets[1]
        
        // Determine specific effect key
        val effectKey = getPairEffectKey(planet1, planet2)
        
        val name = "Conjunction of ${planet1.displayName} and ${planet2.displayName}"
        val sanskrit = if (effectKey?.en?.contains(":") == true) {
            effectKey.en.substringBefore(":") // Extract "Budhaditya Yoga" from "Budhaditya Yoga: ..."
        } else {
            "${planet1.displayName}-${planet2.displayName} Yoga"
        }
        
        val effects = pairProse(planet1, planet2)
            ?: ("${YogaVoice.names(listOf(planet1, planet2))} are locked together here, so " +
                "neither acts on its own terms — read them as one mixed influence rather than two.")
        
        val strength = YogaHelpers.calculateYogaStrength(chart, listOf(p1, p2))
        val isAuspicious = evaluateConjunctionAuspiciousness(listOf(planet1, planet2), chart)
        
        return Yoga(
            name = name,
            sanskritName = sanskrit,
            category = YogaCategory.CONJUNCTION_YOGA,
            planets = listOf(planet1, planet2),
            houses = listOf(house),
            description = "${YogaVoice.names(listOf(planet1, planet2))} share a sign, so they act as one rather than " +
                "taking turns.",
            effects = effects,
            strength = YogaHelpers.strengthFromPercentage(strength),
            strengthPercentage = strength,
            isAuspicious = isAuspicious,
            activationPeriod = YogaVoice.window(planet1, planet2, "the blend of the two is running the show"),
            cancellationFactors = emptyList(),
            
            // Add high-precision keys
            nameKey = StringKeyYogaExpanded.YOGA_CONJUNCTION_2_PLANETS,
            effectsKey = effectKey
        )
    }

    private fun createGroupYoga(
        chart: VedicChart,
        positions: List<com.jyotish.sakha.core.model.PlanetPosition>,
        house: Int
    ): Yoga {
        val planets = positions.map { it.planet }.sortedBy { it.ordinal }
        val planetNames = planets.joinToString(", ") { it.displayName }
        
        val count = planets.size
        val name = "$count-Planet Conjunction in House $house"
        
        val strength = YogaHelpers.calculateYogaStrength(chart, positions)
        val isAuspicious = evaluateConjunctionAuspiciousness(planets, chart)
        
        val nameKey = when (count) {
            3 -> StringKeyYogaExpanded.YOGA_CONJUNCTION_3_PLANETS
            4 -> StringKeyYogaExpanded.YOGA_CONJUNCTION_4_PLANETS
            else -> StringKeyYogaExpanded.YOGA_CONJUNCTION_TITLE // Fallback
        }

        return Yoga(
            name = name,
            sanskritName = "Graha Malika Yoga (Partial)", // Generic name
            category = YogaCategory.CONJUNCTION_YOGA,
            planets = planets,
            houses = listOf(house),
            description = "$count of your planets are stacked in one sign, which weights that part of life " +
                "heavily.",
            effects = "$planetNames are all working in the same place, so their natures blend instead " +
                "of alternating: the strongest of them sets the tone and the rest colour it, and " +
                "whatever that house governs takes a disproportionate share of your life. The " +
                "cost is imbalance, because this much weight in one sign leaves other areas of " +
                "the chart without anyone in charge.",
            strength = YogaHelpers.strengthFromPercentage(strength),
            strengthPercentage = strength,
            isAuspicious = isAuspicious,
            activationPeriod = "The periods of the strongest planet in the group are when the whole stack is " +
                "most active.",
            cancellationFactors = emptyList(),
            
            // Add high-precision keys
            nameKey = nameKey
        )
    }


    /**
     * What the pair actually means, in English, written here rather than in the
     * key table because the key table gave every conjunction the same shape —
     * four adjectives and a "maybe". Nepali still reads the keys; [effectsKey]
     * is passed through untouched.
     */
    private fun pairProse(p1: Planet, p2: Planet): String? = when {
        pair(p1, p2, Planet.SUN, Planet.MOON) ->
            "Your conscious will and your instincts occupy the same ground. That makes you " +
                "decisive and self-reliant, but it leaves no inner counterweight — no part of you " +
                "standing back to check the other. Confidence and mood rise and fall together, so " +
                "a good week reads as proof and a bad one reads as collapse."
        pair(p1, p2, Planet.SUN, Planet.MARS) ->
            "Drive and authority fused. You act first and consider afterwards, and you are " +
                "genuinely effective in situations that would frighten most people. The heat is " +
                "real, though: it shows up as inflammation, accidents taken at speed, and a " +
                "temper that costs you allies you needed."
        pair(p1, p2, Planet.SUN, Planet.MERCURY) ->
            "Intelligence sits directly on top of identity, so thinking well is not something you " +
                "do, it is who you are. Quick comprehension, clear speech, and a reputation for " +
                "being the one who understood it first. The catch is closeness — too near the Sun " +
                "and the mind runs hot and talks itself out of acting."
        pair(p1, p2, Planet.SUN, Planet.JUPITER) ->
            "Authority married to principle. You are taken seriously by people older than you, " +
                "advice comes naturally, and there is usually a teacher or a father somewhere in " +
                "the story. The cost is certainty: the same pairing that makes you trustworthy " +
                "makes you slow to believe you are wrong."
        pair(p1, p2, Planet.SUN, Planet.VENUS) ->
            "Your sense of self runs through taste, pleasure and being liked, which gives real " +
                "charm and a genuine eye. Venus this close to the Sun is also perpetually a " +
                "little scorched — it shows as vanity that costs you, or as relationships where " +
                "you play the part rather than turn up."
        pair(p1, p2, Planet.SUN, Planet.SATURN) ->
            "Authority and restriction are the same thing in your chart. You are disciplined, " +
                "hard-working, and never quite convinced you have permission. Recognition comes " +
                "late and comes earned; the cost is years spent proving something to someone who " +
                "may not be watching."
        pair(p1, p2, Planet.MOON, Planet.MARS) ->
            "Emotion with a motor on it. This is the classical money pairing — feeling converts " +
                "straight into action, so you earn rather than wait — and it makes you " +
                "enterprising in a way that cannot be taught. The cost is that anger is your " +
                "first response rather than your last, and your peace of mind takes the impact."
        pair(p1, p2, Planet.MOON, Planet.MERCURY) ->
            "Your mind and your feelings speak with one voice. You read a room fast, you phrase " +
                "things well, and you are unusually articulate about the inner life. The cost is " +
                "that thinking and worrying are the same process for you — the intelligence has " +
                "no off switch."
        pair(p1, p2, Planet.MOON, Planet.JUPITER) ->
            "The elephant and the lion: instinct backed by judgement. You are widely liked, you " +
                "carry weight in a room without raising your voice, and things tend to resolve " +
                "through goodwill rather than force. The cost is expansion without edges — " +
                "comfort, complacency, and generosity nobody asked for."
        pair(p1, p2, Planet.MOON, Planet.VENUS) ->
            "Softness as a strategy, and it works. Charm, taste and an easy emotional register " +
                "make you pleasant to be near, and comfort arrives without much struggle. The " +
                "cost is a low tolerance for ugliness of any kind, including the useful kind: " +
                "you will avoid a necessary conflict to keep the room pleasant."
        pair(p1, p2, Planet.MOON, Planet.SATURN) ->
            "A cold hand on the heart. You matured early, you do not expect to be looked after, " +
                "and you are steadier in a crisis than people who had easier lives. The cost is " +
                "that your default emotional setting is low — this placement produces real " +
                "competence and real loneliness at once."
        pair(p1, p2, Planet.MARS, Planet.MERCURY) ->
            "Sharp and fast: technical ability, quick argument, hands and mind working together. " +
                "Engineering, surgery, code, debate. The cost is the tongue — it fires before " +
                "judgement arrives, and you win exchanges you would have been better off losing."
        pair(p1, p2, Planet.MARS, Planet.JUPITER) ->
            "Conviction with force behind it. You act on what you believe, which makes you a " +
                "natural leader and a difficult follower, and you rarely lack courage. The cost " +
                "is righteousness: the certainty is Jupiter's and the aggression is Mars's, and " +
                "together they can justify things that should not be justified."
        pair(p1, p2, Planet.MARS, Planet.VENUS) ->
            "Desire and drive in the same place. You are magnetic, and relationships are the " +
                "engine of your life rather than a side matter. There is real creative heat here " +
                "too. The cost is the pattern repeating — you pursue, you win, you lose interest, " +
                "and the intensity you take for love is mostly your own momentum."
        pair(p1, p2, Planet.MARS, Planet.SATURN) ->
            "Accelerator and brake in one house — the hardest of the ordinary pairings. It gives " +
                "an enormous capacity for sustained difficult work and genuine technical skill. " +
                "The cost is friction as a way of life: effort that does not convert, injuries, " +
                "and a slow anger that builds because it is never let out at the time."
        pair(p1, p2, Planet.MERCURY, Planet.JUPITER) ->
            "Detail and overview in the same mind. You hold the principle and the paperwork at " +
                "once, which is why teaching, writing and advising come easily. The cost is that " +
                "the two argue — Jupiter wants the big statement, Mercury wants the caveat — and " +
                "you can talk around a decision for years."
        pair(p1, p2, Planet.MERCURY, Planet.VENUS) ->
            "A commercial and artistic mind: you can price beauty, which is rarer than it sounds. " +
                "Speech is pleasant, taste is good, and money comes through dealing with people " +
                "rather than through labour. The cost is charm standing in for substance, and a " +
                "reluctance to say the unpleasant true thing."
        pair(p1, p2, Planet.MERCURY, Planet.SATURN) ->
            "Slow, exact and deep. You think things through to the bottom, you remember " +
                "structure, and what you conclude tends to hold. The cost is speed and " +
                "confidence: you distrust your own quick answers, and you will delay a decision " +
                "past the point where the delay was the decision."
        pair(p1, p2, Planet.JUPITER, Planet.VENUS) ->
            "Both benefics together, which sounds better than it is. Learning, comfort, pleasure " +
                "and generosity are all easily available and life is materially kind. The cost is " +
                "that they want opposite things — Jupiter wants meaning, Venus wants enjoyment — " +
                "so you stay philosophically committed to something you keep undermining, " +
                "tastefully."
        pair(p1, p2, Planet.JUPITER, Planet.SATURN) ->
            "Faith and doubt in one house. You build slowly and what you build lasts; " +
                "responsibility arrives early and you carry it well. The cost is the internal " +
                "argument — every expansion meets a reason not to, so the growth is real but " +
                "always later than it needed to be."
        pair(p1, p2, Planet.VENUS, Planet.SATURN) ->
            "Love held under discipline. Loyalty is genuine, taste runs to the spare and the " +
                "well-made, and wealth accumulates rather than arrives. The cost is delay and " +
                "coolness in the same area: commitment late, affection expressed as duty, and a " +
                "long habit of withholding what would have been easy to give."
        else -> null
    }

    private fun pair(p1: Planet, p2: Planet, a: Planet, b: Planet): Boolean =
        (p1 == a && p2 == b) || (p1 == b && p2 == a)

    private fun getPairEffectKey(p1: Planet, p2: Planet): com.jyotish.sakha.core.common.StringKeyInterface? {
        // Map sorted pairs to keys
        return when (p1) {
            Planet.SUN -> when (p2) {
                Planet.MOON -> StringKeyYogaExpanded.EFFECT_SUN_MOON
                Planet.MARS -> StringKeyYogaExpanded.EFFECT_SUN_MARS
                Planet.MERCURY -> StringKeyYogaExpanded.EFFECT_SUN_MERCURY
                Planet.JUPITER -> StringKeyYogaExpanded.EFFECT_SUN_JUPITER
                Planet.VENUS -> StringKeyYogaExpanded.EFFECT_SUN_VENUS
                Planet.SATURN -> StringKeyYogaExpanded.EFFECT_SUN_SATURN
                else -> null
            }
            Planet.MOON -> when (p2) {
                Planet.MARS -> StringKeyYogaExpanded.EFFECT_MOON_MARS
                Planet.MERCURY -> StringKeyYogaExpanded.EFFECT_MOON_MERCURY
                Planet.JUPITER -> StringKeyYogaExpanded.EFFECT_MOON_JUPITER
                Planet.VENUS -> StringKeyYogaExpanded.EFFECT_MOON_VENUS
                Planet.SATURN -> StringKeyYogaExpanded.EFFECT_MOON_SATURN
                else -> null
            }
            Planet.MARS -> when (p2) {
                Planet.MERCURY -> StringKeyYogaExpanded.EFFECT_MARS_MERCURY
                Planet.JUPITER -> StringKeyYogaExpanded.EFFECT_MARS_JUPITER
                Planet.VENUS -> StringKeyYogaExpanded.EFFECT_MARS_VENUS
                Planet.SATURN -> StringKeyYogaExpanded.EFFECT_MARS_SATURN
                else -> null
            }
            Planet.MERCURY -> when (p2) {
                Planet.JUPITER -> StringKeyYogaExpanded.EFFECT_MERCURY_JUPITER
                Planet.VENUS -> StringKeyYogaExpanded.EFFECT_MERCURY_VENUS
                Planet.SATURN -> StringKeyYogaExpanded.EFFECT_MERCURY_SATURN
                else -> null
            }
            Planet.JUPITER -> when (p2) {
                Planet.VENUS -> StringKeyYogaExpanded.EFFECT_JUPITER_VENUS
                Planet.SATURN -> StringKeyYogaExpanded.EFFECT_JUPITER_SATURN
                else -> null
            }
            Planet.VENUS -> when (p2) {
                Planet.SATURN -> StringKeyYogaExpanded.EFFECT_VENUS_SATURN
                else -> null
            }
            else -> null
        }
    }

    private fun evaluateConjunctionAuspiciousness(planets: List<Planet>, chart: VedicChart): Boolean {
        var score = 0

        planets.forEach { planet ->
            if (VedicAstrologyUtils.isNaturalBenefic(planet)) score += 1
            if (VedicAstrologyUtils.isNaturalMalefic(planet)) score -= 1

            if (VedicAstrologyUtils.isFunctionalBenefic(planet, chart)) score += 1
            if (VedicAstrologyUtils.isFunctionalMalefic(planet, chart)) score -= 1
        }

        val hardMalefics = listOf(Planet.SATURN, Planet.MARS, Planet.RAHU, Planet.KETU)
        val beneficAnchors = listOf(Planet.JUPITER, Planet.VENUS)

        score -= planets.count { it in hardMalefics }
        if (planets.any { it in beneficAnchors }) score += 1

        return score >= 0
    }
}
