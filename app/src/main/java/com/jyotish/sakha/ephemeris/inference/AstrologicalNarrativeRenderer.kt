package com.jyotish.sakha.ephemeris.inference

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.DivisionalChartType
import com.jyotish.sakha.ephemeris.VedicAstrologyUtils
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Turns the judgment layer's numbers into something a person would recognise
 * as being about them.
 *
 * What this file produced before was accurate and unreadable: *"Saturn as
 * lagna lord sits in Aquarius house 1, so the chart's direction is discipline
 * and structure worked out through identity and self-direction."* Every clause
 * in that sentence is a technical term. A reader who knows what a lagna lord
 * is did not need telling; one who does not has been handed nothing at all.
 * The same held for *"this activates intelligence, creativity, authorship, and
 * children"* — a glossary entry wearing a verb.
 *
 * Three rules govern everything below.
 *
 * 1. **Second person, about the reader.** Not "the chart's direction" but
 *    "what you keep coming back to". The subject of the sentence is a person,
 *    not a diagram.
 * 2. **Meaning first, mechanism last and short.** A placement gets one
 *    subordinate clause at the end of a thought — "…that's Saturn, which rules
 *    your rising sign, sitting in your first house" — and never a sentence of
 *    its own.
 * 3. **No lists pretending to be prose.** A house is two things a life
 *    actually contains, not five nouns separated by commas.
 *
 * The phrase tables are the whole design. [houseArena] says what a house *is*
 * to someone living it; [houseWork] says what it asks of them. [planetDrive]
 * is a motive, [planetGift] a capacity, [planetShadow] the failure mode of
 * that same capacity. Each is written to slot into one known position in a
 * sentence, so they compose without the seams showing.
 *
 * The strings here are English. The engine composes sentences rather than
 * looking up keys, so the Nepali side could not be a key table either: it is
 * [NepaliNarrativeRenderer], a parallel set of phrase tables written for the
 * Nepali sentence. Each entry point below hands off to it when the reader has
 * chosen Nepali, so no caller has to know which voice it is getting.
 */
internal object AstrologicalNarrativeRenderer {

    fun buildOverviewNarrative(
        context: AnalysisContext,
        overview: OverviewJudgment,
        karmicPatterns: List<KarmicPatternJudgment>
    ): OverviewNarrative {
        if (context.language == Language.NEPALI) {
            return NepaliNarrativeRenderer.buildOverviewNarrative(context, overview, karmicPatterns)
        }
        val ascendant = ZodiacSign.fromLongitude(context.chart.ascendant)
        val moon = context.positionsByPlanet[Planet.MOON]
        val lagnaLord = VedicAstrologyUtils.getHouseLord(context.chart, 1)
        val lagnaLordPos = context.positionsByPlanet[lagnaLord]
        val lagnaHouse = lagnaLordPos?.house ?: 1

        // Three sentences: how you meet the world, what drives you underneath
        // it, how you decide. The placements ride at the end of the second one
        // and nowhere else.
        val overallPath = buildString {
            append("${signManner(ascendant)} ")
            append("Underneath that, ${planetDrive(lagnaLord)}, and it keeps coming back to ${houseArena(lagnaHouse)} — that is ${lagnaLord.getLocalizedName(context.language)}, ruler of your rising sign, sitting in your ${ordinal(lagnaHouse)} house. ")
            moon?.let { append(moonDecision(it.sign)) }
        }.trim()

        val keyStrengths = overview.dominantPlanets
            .map { planet -> planetGift(planet) }
            .distinct()

        val spiritualPath = buildString {
            val ninthLord = VedicAstrologyUtils.getHouseLord(context.chart, 9)
            val ninthPos = context.positionsByPlanet[ninthLord]
            append("What you believe is something you arrive at rather than inherit. ")
            append("${planetBeliefMode(ninthLord)}, and the lessons that actually change your mind tend to reach you through ${houseArena(ninthPos?.house ?: 9)}. ")
            context.vargas[DivisionalChartType.D20_VIMSAMSA]?.let { d20 ->
                val d20NinthLord = divisionalHouseLord(d20.ascendantSign, 9)
                val d20Pos = d20.planetPositions.find { it.planet == d20NinthLord }
                if (d20Pos != null) {
                    append("Any practice you keep will deepen the same way — through ${houseArena(d20Pos.house)}, not through anything more dramatic.")
                }
            }
        }.trim()

        return OverviewNarrative(
            overallPath = overallPath,
            keyStrengths = keyStrengths.take(5),
            lifeTheme = overview.lifeTheme,
            spiritualPath = spiritualPath
        )
    }

    fun buildCurrentPeriodNarrative(
        context: AnalysisContext,
        judgment: CurrentPeriodJudgment
    ): CurrentPeriodNarrative {
        if (context.language == Language.NEPALI) {
            return NepaliNarrativeRenderer.buildCurrentPeriodNarrative(context, judgment)
        }
        val currentMahadasha = context.dashaTimeline.currentMahadasha
        val currentAntardasha = context.dashaTimeline.currentAntardasha

        val dashaInfo = buildString {
            if (currentMahadasha != null) {
                append("${currentMahadasha.planet.getLocalizedName(context.language)} Mahadasha")
                if (currentAntardasha != null) append(" / ${currentAntardasha.planet.getLocalizedName(context.language)} Antardasha")
            } else {
                append("Timing unavailable")
            }
        }

        val dashaEffect = buildString {
            if (judgment.activeLords.isNotEmpty()) {
                val strongest = judgment.activeLords.first()
                val house = context.positionsByPlanet[strongest]?.house
                append("${periodTone(judgment.overallEnergy)} ")
                if (house != null) {
                    append("Your attention keeps getting pulled toward ${houseArena(house)}, and that is also where effort converts fastest right now — ${strongest.getLocalizedName(context.language)} is running this period from your ${ordinal(house)} house. ")
                } else {
                    append("${strongest.getLocalizedName(context.language)} is running this period. ")
                }
                append("${planetPeriodAsk(strongest)} ")
            }
            if (judgment.transitActivations.isNotEmpty()) {
                append(judgment.transitActivations.take(2).joinToString(" ") { it.summary })
            }
        }.trim()

        // This used to print the raw Double: "15.510898308899177 years
        // remaining in the main period". Nobody needs the picoseconds.
        val periodLabel = currentMahadasha
            ?.let { remainingLabel(it.getRemainingYears(context.dashaTimeline.nowInTimelineZone())) }
            ?: ""

        return CurrentPeriodNarrative(
            dashaInfo = dashaInfo,
            dashaEffect = dashaEffect,
            periodLabel = periodLabel
        )
    }

    fun buildAreaNarrative(judgment: AreaJudgment, context: AnalysisContext): AreaNarrative {
        if (context.language == Language.NEPALI) {
            return NepaliNarrativeRenderer.buildAreaNarrative(judgment, context)
        }
        val strongestAgenda = judgment.houseLordAgendas.maxByOrNull { it.supportScore - it.resistanceScore }
        val hardestAgenda = judgment.houseLordAgendas.maxByOrNull { it.resistanceScore }
        val activeLord = context.dashaTimeline.getActiveDashaLords(context.dashaTimeline.nowInTimelineZone())
            .map { it.second }
            .firstOrNull { planet -> judgment.houseLordAgendas.any { it.lord == planet } }
        val bestVarga = judgment.vargaAssessments.maxByOrNull { abs(it.score) }

        val headline = buildString {
            append("${areaOpening(judgment.area, judgment.netScore)} ")
            strongestAgenda?.let { agenda ->
                append("The way it actually develops for you is through ${houseArena(agenda.occupiedHouse)}, because that is where ${agenda.lord.getLocalizedName(context.language)} takes it.")
            }
        }.trim()

        val shortTerm = buildString {
            if (activeLord != null) {
                val house = context.positionsByPlanet[activeLord]?.house ?: 1
                append("Right now this moves through ${houseArena(house)}, so that is where to put your weight. ")
            }
            val transit = context.transitPositions.entries
                .filter { (planet, _) -> planet in areaNarrativeDrivers(judgment) || planet in listOf(Planet.JUPITER, Planet.SATURN, Planet.RAHU, Planet.KETU) }
                .maxByOrNull { (_, pos) -> abs(transitHouseWeight(pos.planet, relativeHouse(ZodiacSign.fromLongitude(context.chart.ascendant), pos.sign))) }
            if (transit != null) {
                val houseFromAsc = relativeHouse(ZodiacSign.fromLongitude(context.chart.ascendant), transit.value.sign)
                append(
                    if (transitHouseWeight(transit.key, houseFromAsc) >= 0)
                        "Something outside you is helping at the moment: results are arriving faster than the effort behind them warrants, and that does not stay true indefinitely. "
                    else
                        "There is friction on this from outside at the moment, so expect to be asked for corrections before you are allowed progress. "
                )
            }
            append(shortTermTone(judgment))
        }.trim()

        val mediumTerm = buildString {
            strongestAgenda?.let { agenda ->
                append("Over the next few years, this grows by ${houseWork(agenda.occupiedHouse)} rather than by waiting for an opening. ")
            }
            bestVarga?.let {
                append(
                    if (it.corroborates) "The deeper layers of the chart agree, which usually means this holds up rather than flatters you. "
                    else "The deeper layers of the chart qualify it, so the outcome is more conditional than the surface suggests. "
                )
            }
            hardestAgenda?.takeIf { it.resistanceScore > 0.75 }?.let {
                append("What slows you down is ${planetShadow(it.lord)}; things move again once your pacing catches up with what you want.")
            }
        }.trim()

        val longTerm = buildString {
            append("${longRangeOutlook(judgment.promiseLevel, judgment.resistanceLevel)} ")
            append(
                if (judgment.vargaAssessments.count { it.corroborates } >= 2)
                    "This is a real theme rather than a passing configuration, so it should get clearer with age, not murkier. "
                else
                    "The signal is partial, which means how it ends up depends more on your choices and timing than on the chart. "
            )
            append(netOutcomeNarrative(judgment.netScore))
        }.trim()

        val advice = buildString {
            strongestAgenda?.let {
                append("Lean on what you are actually good at here — ${planetStrengthClause(it.lord)} — and point it at ${houseArena(it.occupiedHouse)}. ")
            }
            hardestAgenda?.takeIf { it.resistanceScore > 0.75 }?.let {
                append("Watch for ${planetShadow(it.lord)}; that is the thing most likely to cost you ground here. ")
            }
            if (judgment.area == LifeArea.SPIRITUAL && context.remedies.generalRecommendations.isNotEmpty()) {
                append("Consistency matters more than intensity.")
            }
        }.trim()

        // The divisional-chart readings are the one piece of evidence the prose
        // does not carry. They are also the most technical thing on the card,
        // so the screen no longer prints them; the field stays because the
        // report model is shared with the export path.
        val keyFactors = judgment.vargaAssessments
            .sortedByDescending { abs(it.score) }
            .take(3)
            .map { it.summary }
            .distinct()

        return AreaNarrative(
            area = judgment.area,
            headline = headline,
            shortTerm = shortTerm,
            mediumTerm = mediumTerm,
            longTerm = longTerm,
            advice = advice,
            keyFactors = keyFactors
        )
    }

    private fun divisionalHouseLord(ascendantSign: ZodiacSign, house: Int): Planet {
        val signNumber = ((ascendantSign.number + house - 2) % 12) + 1
        return ZodiacSign.entries.first { it.number == signNumber }.ruler
    }

    // -----------------------------------------------------------------------
    // Numbers, said the way a person says them
    // -----------------------------------------------------------------------

    private fun remainingLabel(years: Double): String {
        if (years <= 0.0) return "ending now"
        val totalMonths = (years * 12).roundToInt()
        val wholeYears = totalMonths / 12
        val months = totalMonths % 12
        return when {
            wholeYears == 0 -> "$months ${plural(months, "month")} left in this period"
            months == 0 -> "$wholeYears ${plural(wholeYears, "year")} left in this period"
            else -> "$wholeYears ${plural(wholeYears, "year")} and $months ${plural(months, "month")} left in this period"
        }
    }

    private fun plural(count: Int, noun: String): String = if (count == 1) noun else "${noun}s"

    private fun ordinal(n: Int): String {
        val suffix = when {
            n % 100 in 11..13 -> "th"
            n % 10 == 1 -> "st"
            n % 10 == 2 -> "nd"
            n % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$n$suffix"
    }

    // -----------------------------------------------------------------------
    // Tone
    // -----------------------------------------------------------------------

    private fun periodTone(energy: Double): String = when {
        energy >= 7.5 -> "This is one of the open stretches."
        energy >= 6.0 -> "There is more room in this period than there has been."
        energy >= 4.5 -> "This period gives and takes in roughly equal measure."
        energy >= 3.0 -> "This is a slower, more demanding stretch."
        else -> "This is a period that asks for repair before it offers anything."
    }

    private fun shortTermTone(judgment: AreaJudgment): String = when {
        judgment.activationScore >= 1.4 && judgment.resistanceScore < 1.2 ->
            "If you have been waiting for a better moment to move, this is it, and the opening does not stay open indefinitely."
        judgment.activationScore >= 0.4 ->
            "Movement is available, but it comes from sequencing and follow-through rather than from one decisive push."
        judgment.resistanceScore >= 2.0 ->
            "Things are slow at the moment, and pushing harder mostly produces more friction. Fix what is broken first."
        else ->
            "Nothing dramatic is happening here, which means the ordinary choices are the ones doing the work."
    }

    private fun longRangeOutlook(promise: JudgmentLevel, resistance: JudgmentLevel): String {
        val base = when (promise) {
            JudgmentLevel.VERY_STRONG -> "Over a lifetime, this is one of the places you are genuinely meant to get somewhere"
            JudgmentLevel.STRONG -> "Over a lifetime, this comes good for you"
            JudgmentLevel.MODERATE -> "Over a lifetime, this is real for you but never automatic"
            JudgmentLevel.MIXED -> "Over a lifetime, this runs hot and cold"
            JudgmentLevel.STRAINED -> "Over a lifetime, this costs you more than it costs most people"
            JudgmentLevel.OBSTRUCTED -> "Over a lifetime, this is one of the harder things you were handed"
        }
        val tail = when (resistance) {
            JudgmentLevel.VERY_STRONG, JudgmentLevel.STRONG -> ", and there is real resistance in the way of it."
            JudgmentLevel.MODERATE, JudgmentLevel.MIXED -> ", with the usual amount of resistance to get through."
            else -> ", and little stands in the way once you commit."
        }
        return base + tail
    }

    private fun netOutcomeNarrative(score: Double): String = when {
        score >= 3.0 -> "On balance this is one of the parts of your life you can actually rely on."
        score >= 1.25 -> "On balance, sustained effort here shows up as visible results."
        score > -0.8 -> "On balance it is mixed, and timing decides more than intent does."
        score > -2.5 -> "On balance this matures through friction: it gets better after it gets honest."
        else -> "On balance this is a pressure point, and it needs rebuilding rather than pushing."
    }

    /** The English subject noun for an area. Sentence-initial capitalisation. */
    private fun areaSubject(area: LifeArea): String = when (area) {
        LifeArea.CAREER -> "Work"
        LifeArea.RELATIONSHIPS -> "The people you are closest to"
        LifeArea.FINANCE -> "Money"
        LifeArea.HEALTH -> "Your health"
        LifeArea.EDUCATION -> "Learning"
        LifeArea.FAMILY -> "Family"
        LifeArea.SPIRITUAL -> "The inner life"
        LifeArea.PROPERTY -> "Having somewhere of your own"
        LifeArea.FOREIGN -> "Living or working far from where you started"
        LifeArea.GENERAL -> "The shape of your life"
    }

    private fun areaOpening(area: LifeArea, netScore: Double): String {
        val subject = areaSubject(area)
        return when {
            netScore >= 1.25 -> "$subject is one of the things this chart supports."
            netScore > -0.8 -> "$subject is something you have to steer rather than something that steers itself."
            else -> "$subject is where the chart makes you work."
        }
    }

    // -----------------------------------------------------------------------
    // Houses: what they are, and what they ask
    // -----------------------------------------------------------------------

    /** The same phrase in whichever voice the reader chose. */
    internal fun houseArena(house: Int, language: Language): String =
        if (language == Language.NEPALI) NepaliNarrativeRenderer.houseArena(house) else houseArena(house)

    /** What a house *is* to the person living in it. Reads after "through …". */
    internal fun houseArena(house: Int): String = when (house) {
        1 -> "who you are and how you carry yourself"
        2 -> "what you earn, what you keep, and the family you came from"
        3 -> "the work you repeat until you are good at it"
        4 -> "home, and whether you feel settled in it"
        5 -> "what you make and the people you make it for"
        6 -> "the problems you take on and the ones you fix"
        7 -> "the people you deal with one to one"
        8 -> "the things that change you without asking permission"
        9 -> "what you believe and who taught you"
        10 -> "what you do in the world and what it is worth"
        11 -> "the people around you and what comes back from them"
        12 -> "what you let go of and what you do alone"
        else -> "the ordinary shape of your days"
    }

    /** What a house asks of you. Reads after "grows by …". */
    private fun houseWork(house: Int): String = when (house) {
        1 -> "deciding who you are and then acting like it"
        2 -> "keeping what you build instead of spending it"
        3 -> "doing the same thing until it is easy"
        4 -> "putting down roots you do not intend to pull up"
        5 -> "making something and putting your name on it"
        6 -> "fixing what is broken before it gets expensive"
        7 -> "getting good at dealing with other people"
        8 -> "surviving a change and using what it taught you"
        9 -> "finding out whether what you believe survives contact"
        10 -> "doing visible work and being accountable for it"
        11 -> "being useful to people who are useful back"
        12 -> "letting go of something you were holding too tightly"
        else -> "steady ordinary effort"
    }

    // -----------------------------------------------------------------------
    // Planets: motive, capacity, failure mode
    // -----------------------------------------------------------------------

    /** A motive. Reads after "Underneath that, …". */
    private fun planetDrive(planet: Planet): String = when (planet) {
        Planet.SUN -> "you want to be the one who decides, and you would rather be respected than liked"
        Planet.MOON -> "you read the room before you read the brief, and you look after people almost by reflex"
        Planet.MARS -> "you would rather act and correct than wait and be certain"
        Planet.MERCURY -> "you need to understand a thing before you can care about it"
        Planet.JUPITER -> "you want what you do to mean something, and you will trade money for that"
        Planet.VENUS -> "you want things to be good as well as right, and you notice when they are not"
        Planet.SATURN -> "you would rather build slowly and have it hold than move fast and patch it later"
        Planet.RAHU -> "you want more than you were given, and you will go somewhere unfamiliar for it"
        Planet.KETU -> "you keep letting go of things other people would have held on to"
        else -> "you work in a way that is your own"
    }

    /** A capacity, as a standalone sentence. Used for the strengths list. */
    private fun planetGift(planet: Planet): String = when (planet) {
        Planet.SUN -> "You can take responsibility in a room where nobody else will."
        Planet.MOON -> "You can tell what people need before they say it."
        Planet.MARS -> "You can start, which is the part most people cannot do."
        Planet.MERCURY -> "You can explain a complicated thing simply."
        Planet.JUPITER -> "People take your advice, and they are usually right to."
        Planet.VENUS -> "You can make things that people want to be around."
        Planet.SATURN -> "You finish things long after the interest has worn off."
        Planet.RAHU -> "You can operate somewhere you have no business being and make it work."
        Planet.KETU -> "You can walk away clean, which most people never learn."
        else -> "You have a way of working that is your own."
    }

    /** The same capacity as a mid-sentence clause. Reads after "you are good at here — …". */
    private fun planetStrengthClause(planet: Planet): String = when (planet) {
        Planet.SUN -> "being the one who will stand behind a decision"
        Planet.MOON -> "reading what people need before they say it"
        Planet.MARS -> "starting things"
        Planet.MERCURY -> "making the complicated thing simple"
        Planet.JUPITER -> "being someone people trust with a judgement call"
        Planet.VENUS -> "making things worth being around"
        Planet.SATURN -> "finishing after the interest wears off"
        Planet.RAHU -> "working somewhere unfamiliar without flinching"
        Planet.KETU -> "knowing when to stop"
        else -> "your own way of working"
    }

    /** The same capacity, failing. Reads after "Watch for …". */
    private fun planetShadow(planet: Planet): String = when (planet) {
        Planet.SUN -> "needing to be right more than you need the outcome"
        Planet.MOON -> "taking a mood for a fact"
        Planet.MARS -> "moving before you have checked, then defending the move"
        Planet.MERCURY -> "thinking about it instead of doing it"
        Planet.JUPITER -> "saying yes to more than fits"
        Planet.VENUS -> "keeping the peace past the point where it helps"
        Planet.SATURN -> "waiting for conditions that are never going to arrive"
        Planet.RAHU -> "wanting the next thing before you have finished this one"
        Planet.KETU -> "leaving before you find out whether it would have worked"
        else -> "your usual way of getting in your own way"
    }

    /** What the current period is asking of you, given who is running it. */
    private fun planetPeriodAsk(planet: Planet): String = when (planet) {
        Planet.SUN -> "It asks you to be visible and to stand behind what you have done."
        Planet.MOON -> "It asks you to look after yourself as well as everyone else."
        Planet.MARS -> "It wants a decision, and it will keep asking until it gets one."
        Planet.MERCURY -> "It rewards paperwork, conversations, and getting the details right."
        Planet.JUPITER -> "It rewards saying yes to the larger version of the plan."
        Planet.VENUS -> "It rewards attention to people and to how things are made."
        Planet.SATURN -> "It rewards showing up on the days you do not want to."
        Planet.RAHU -> "It pushes you somewhere unfamiliar, and going is usually the right call."
        Planet.KETU -> "It strips things back, and what survives is what mattered."
        else -> "It asks for steady ordinary work."
    }

    /** How belief forms, for the ninth lord. */
    private fun planetBeliefMode(planet: Planet): String = when (planet) {
        Planet.SUN -> "You trust what you have seen work with your own authority behind it"
        Planet.MOON -> "You believe what you have felt to be true more than what you have been told"
        Planet.MARS -> "You test a conviction by acting on it and seeing what breaks"
        Planet.MERCURY -> "You will take a belief apart before you will take it up"
        Planet.JUPITER -> "You take teaching seriously, and the right teacher changes your course"
        Planet.VENUS -> "You are persuaded by things that are beautiful as well as true"
        Planet.SATURN -> "You only believe what has survived being difficult"
        Planet.RAHU -> "What you believe tends to come from well outside where you started"
        Planet.KETU -> "You already suspect most of it, so the work is unlearning rather than learning"
        else -> "You work out what you believe in your own time"
    }

    // -----------------------------------------------------------------------
    // Signs: manner and inner weather
    // -----------------------------------------------------------------------

    /** How you meet the world. Opens the overview, so it is a full sentence. */
    private fun signManner(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "You go first and work out the details on the way."
        ZodiacSign.TAURUS -> "You move at your own pace and you do not get pushed off it."
        ZodiacSign.GEMINI -> "You are quick, curious, and rarely in one conversation at a time."
        ZodiacSign.CANCER -> "You keep a short list of people and you defend it."
        ZodiacSign.LEO -> "You take up space, and you would rather be seen clearly than blend in."
        ZodiacSign.VIRGO -> "You notice what is wrong with things, including your own."
        ZodiacSign.LIBRA -> "You read what a situation needs and adjust to it, sometimes too far."
        ZodiacSign.SCORPIO -> "You give very little away and see more than you let on."
        ZodiacSign.SAGITTARIUS -> "You need somewhere to be going, and you say what you think on the way."
        ZodiacSign.CAPRICORN -> "You are playing a longer game than the people around you."
        ZodiacSign.AQUARIUS -> "You see the system before you see the person in front of you, for better and worse."
        ZodiacSign.PISCES -> "You absorb the mood of a room whether or not you want to."
    }

    /** How decisions actually get made. A full sentence about the Moon. */
    private fun moonDecision(sign: ZodiacSign): String = when (sign) {
        ZodiacSign.ARIES -> "Your decisions get made fast and defended afterwards."
        ZodiacSign.TAURUS -> "You decide slowly, and once you have, you are very hard to move."
        ZodiacSign.GEMINI -> "You decide by talking it out, sometimes with whoever is nearest."
        ZodiacSign.CANCER -> "You decide by how something feels before you can explain why."
        ZodiacSign.LEO -> "You decide with your pride in the room, which is not always the wrong thing."
        ZodiacSign.VIRGO -> "You decide by finding the flaw, which makes you cautious and usually right."
        ZodiacSign.LIBRA -> "You decide by weighing it against what other people need, and that is the part to watch."
        ZodiacSign.SCORPIO -> "You decide privately and announce it late."
        ZodiacSign.SAGITTARIUS -> "You decide on instinct and call it principle, and it mostly holds."
        ZodiacSign.CAPRICORN -> "You decide by cost, and you are honest with yourself about it."
        ZodiacSign.AQUARIUS -> "You decide from a distance, which keeps you clear and occasionally cold."
        ZodiacSign.PISCES -> "You decide by atmosphere, and you are usually picking up something real."
    }

    private fun areaNarrativeDrivers(judgment: AreaJudgment): List<Planet> {
        return judgment.houseLordAgendas.map { it.lord }.distinct()
    }

    private fun transitHouseWeight(planet: Planet, houseFromAsc: Int): Double = when (houseFromAsc) {
        1, 2, 3, 5, 9, 10, 11 -> if (planet in listOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY, Planet.MOON)) 0.8 else 0.35
        4, 7 -> if (planet in listOf(Planet.SATURN, Planet.RAHU, Planet.KETU, Planet.MARS)) -0.45 else 0.2
        6 -> if (planet in listOf(Planet.MARS, Planet.SATURN)) -0.3 else 0.05
        8, 12 -> -0.8
        else -> -0.15
    }

    private fun relativeHouse(fromSign: ZodiacSign, toSign: ZodiacSign): Int {
        return ((toSign.number - fromSign.number + 12) % 12) + 1
    }
}
