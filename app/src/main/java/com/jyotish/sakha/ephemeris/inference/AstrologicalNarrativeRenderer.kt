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
            // The transit summaries used to be appended here as well. The
            // Current Period card prints them as rows directly underneath, so
            // the same two sentences appeared twice on one card.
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

    /**
     * One life area, said in a shape that is this area's own.
     *
     * The previous version of this function was a fixed skeleton: five fields,
     * each a fixed sentence with one phrase-table slot swapped. Ten areas went
     * through it and produced ten cards that a reader could not tell apart —
     * *"Over the next few years, this grows by X rather than by waiting for an
     * opening. The deeper layers of the chart agree…"*, ten times.
     *
     * Two things changed. The driving placement is now taken from [voice], so
     * an area whose strongest lord has already been spoken for in this report
     * drops to its next real driver instead of repeating the clause. And each
     * field picks a sentence shape from the chart rather than always using the
     * same one, so the cards differ in order and connective, not only in nouns.
     */
    fun buildAreaNarrative(
        judgment: AreaJudgment,
        context: AnalysisContext,
        voice: NarrativeVoice
    ): AreaNarrative {
        if (context.language == Language.NEPALI) {
            return NepaliNarrativeRenderer.buildAreaNarrative(judgment, context, voice)
        }
        val salt = judgment.area.name
        val driver = voice.fresh(
            judgment.houseLordAgendas.sortedByDescending { it.supportScore - it.resistanceScore }
        ) { "drive:${it.lord.name}:${it.occupiedHouse}" }
        val strain = judgment.houseLordAgendas.filter { it !== driver }.maxByOrNull { it.resistanceScore }
            ?: judgment.houseLordAgendas.maxByOrNull { it.resistanceScore }
        val activeLord = context.dashaTimeline.getActiveDashaLords(context.dashaTimeline.nowInTimelineZone())
            .map { it.second }
            .firstOrNull { planet -> judgment.houseLordAgendas.any { it.lord == planet } }
        val bestVarga = judgment.vargaAssessments.maxByOrNull { abs(it.score) }
        val corroborations = judgment.vargaAssessments.count { it.corroborates }
        val verdict = areaOpening(judgment.area, judgment.netScore, voice.frame(2, "$salt/verdict"))

        val headline = if (driver == null) verdict else {
            val arena = houseArena(driver.occupiedHouse)
            val lord = driver.lord.getLocalizedName(context.language)
            when (voice.frame(3, "$salt/headline")) {
                0 -> "$verdict The way it actually develops for you is through $arena, because that is where $lord takes it."
                1 -> "For you this is never a general question — it comes down to $arena, which is where $lord carries it. $verdict"
                else -> "$verdict Whatever happens here reaches you through $arena, and not much reaches you any other way: $lord rules this part of your chart and that is where it has landed."
            }
        }

        val nowArena = activeLord?.let { context.positionsByPlanet[it]?.house }?.let { houseArena(it) }
        val transit = context.transitPositions.entries
            .filter { (planet, _) -> planet in areaNarrativeDrivers(judgment) || planet in listOf(Planet.JUPITER, Planet.SATURN, Planet.RAHU, Planet.KETU) }
            .maxByOrNull { (_, pos) -> abs(transitHouseWeight(pos.planet, relativeHouse(ZodiacSign.fromLongitude(context.chart.ascendant), pos.sign))) }
        val transitHelps = transit?.let {
            transitHouseWeight(it.key, relativeHouse(ZodiacSign.fromLongitude(context.chart.ascendant), it.value.sign)) >= 0
        }
        val tone = shortTermTone(judgment)
        val shortTerm = when (voice.frame(3, "$salt/short")) {
            0 -> buildString {
                nowArena?.let { append("Right now this moves through $it, so that is where to put your weight. ") }
                transitHelps?.let {
                    append(
                        if (it) "Something outside you is helping at the moment, which means results are running a little ahead of the effort behind them. "
                        else "There is friction on this from outside at the moment, so expect to be asked for corrections before you are allowed progress. "
                    )
                }
                append(tone)
            }
            1 -> buildString {
                append("$tone ")
                nowArena?.let { append("The near-term work sits in $it — that is the part of your life this is currently running through. ") }
                transitHelps?.let {
                    append(
                        if (it) "The weather is with you for now, and it is worth using while it lasts."
                        else "The weather is not, so the sensible move is to fix rather than push."
                    )
                }
            }
            else -> buildString {
                transitHelps?.let {
                    append(
                        if (it) "Conditions are unusually forgiving here at the moment. "
                        else "Conditions are working against you here at the moment. "
                    )
                }
                nowArena?.let { append("What is live is $it, and that is where the next few months will actually be decided. ") }
                append(tone)
            }
        }.trim()

        val mediumTerm = buildString {
            driver?.let { agenda ->
                val work = houseWork(agenda.occupiedHouse)
                append(
                    when (voice.frame(3, "$salt/medium")) {
                        0 -> "Over the next few years, this grows by $work rather than by waiting for an opening. "
                        1 -> "The next few years reward exactly one thing here: $work. Nothing else moves it as reliably. "
                        else -> "Give this three or four years of $work and it changes shape. Give it attention only when it flares up and it will not. "
                    }
                )
            }
            bestVarga?.let {
                append(
                    if (it.corroborates) "The deeper layers of the chart agree, which usually means this holds up rather than flatters you. "
                    else "The deeper layers of the chart qualify it, so the outcome is more conditional than the surface suggests. "
                )
            }
        }.trim()

        val longTerm = buildString {
            append("${longRangeOutlook(judgment.promiseLevel, judgment.resistanceLevel)} ")
            append(
                if (corroborations >= 2)
                    "This is a real theme rather than a passing configuration, so it should get clearer with age, not murkier. "
                else
                    "The signal is partial, which means how it ends up depends more on your choices and timing than on the chart. "
            )
            append(netOutcomeNarrative(judgment.netScore))
        }.trim()

        val advice = buildString {
            driver?.let {
                append(
                    when (voice.frame(2, "$salt/advice")) {
                        0 -> "Lean on what you are actually good at here — ${planetStrengthClause(it.lord)} — and point it at ${houseArena(it.occupiedHouse)}. "
                        else -> "The usable advantage you have here is ${planetStrengthClause(it.lord)}. Aim it at ${houseArena(it.occupiedHouse)} and stop spreading it thin. "
                    }
                )
            }
            if (judgment.area == LifeArea.SPIRITUAL && context.remedies.generalRecommendations.isNotEmpty()) {
                append("Consistency matters more than intensity.")
            }
        }.trim()

        // The Challenges and Opportunities cards are on a different tab and
        // must not be the paragraphs above with new headings. They are built
        // from the *other* end of the same judgment: the strained agenda for
        // one, the corroborated promise for the other.
        val riskNote = buildString {
            strain?.let { append("${planetCost(it.lord)} ") }
            append(resistanceNote(judgment.resistanceLevel, judgment.area))
        }.trim()
        val riskFix = strain?.let { planetCorrection(it.lord) }
            ?: "Deal with the part of this you have been putting off; it is not going to get cheaper."
        val openingNote = buildString {
            driver?.let { append("${planetOpening(it.lord)} ") }
            append(
                if (corroborations >= 2) "More than one layer of the chart says the same thing here, which is as close to a reliable signal as this gets."
                else "Only part of the chart backs this, so it rewards a deliberate push rather than an assumption that it will keep."
            )
        }.trim()
        val openingMove = driver?.let { planetMove(it.lord) }
            ?: "Pick the one concrete thing you could start this month and start it."

        // The divisional readings are the one piece of evidence the prose does
        // not carry. They are also the most technical thing on the card, so the
        // screen no longer prints them; the field stays because the report
        // model is shared with the export path.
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
            keyFactors = keyFactors,
            riskNote = riskNote,
            riskFix = riskFix,
            openingNote = openingNote,
            openingMove = openingMove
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

    /**
     * The verdict sentence an area card opens on.
     *
     * Two phrasings per band rather than one. With ten areas on a screen, a
     * single phrasing per band meant three or four cards opening on the same
     * words, which is the first thing a reader notices and the first thing that
     * makes the rest look generated.
     */
    private fun areaOpening(area: LifeArea, netScore: Double, variant: Int): String {
        val subject = areaSubject(area)
        return when {
            netScore >= 1.25 ->
                if (variant == 0) "$subject is one of the things this chart supports."
                else "$subject has the chart behind it, which is not true of everything here."
            netScore > -0.8 ->
                if (variant == 0) "$subject is something you have to steer rather than something that steers itself."
                else "$subject goes the way you point it; left alone it drifts."
            else ->
                if (variant == 0) "$subject is where the chart makes you work."
                else "$subject is the part you were not given for free."
        }
    }

    // -----------------------------------------------------------------------
    // The other end of the judgment: cost, correction, opening, move
    //
    // The Challenges and Opportunities cards used to borrow their bodies from
    // the Life Areas paragraphs, so a reader met the same two paragraphs on two
    // tabs. These four tables exist so those cards are written rather than
    // recycled. [planetShadow] names a failure mode; [planetCost] says what it
    // costs, which is the part that belongs on a card headed "challenge".
    // -----------------------------------------------------------------------

    /** What this planet's failure mode actually costs you. A full sentence. */
    private fun planetCost(planet: Planet): String = when (planet) {
        Planet.SUN -> "The expensive version of you needs to be right in the room more than it needs the thing to work, and people stop bringing you the bad news."
        Planet.MOON -> "You take a bad week for a verdict, and decisions made in that week are the ones you have to undo later."
        Planet.MARS -> "You commit before you have checked, and then defending the commitment costs more than the mistake did."
        Planet.MERCURY -> "You research instead of deciding, and the window closes while the analysis is still improving."
        Planet.JUPITER -> "You say yes to more than fits, and then everything you agreed to gets done at eighty per cent."
        Planet.VENUS -> "You keep the peace well past the point where it is helping, and the unsaid thing gets bigger."
        Planet.SATURN -> "You wait for conditions that are not coming, and call the waiting prudence."
        Planet.RAHU -> "You are already onto the next thing before this one is finished, so you accumulate starts instead of results."
        Planet.KETU -> "You leave before you find out, and you never get to know whether it would have worked."
        else -> "The way you get in your own way here is familiar to you by now."
    }

    /** The counter-move, as something to actually do. Imperative. */
    private fun planetCorrection(planet: Planet): String = when (planet) {
        Planet.SUN -> "Ask one person who is allowed to tell you no, and make it easy for them to do it."
        Planet.MOON -> "Put a day between how you feel about this and what you do about it."
        Planet.MARS -> "Slow down by exactly one step: check the thing you always skip, then move at your usual speed."
        Planet.MERCURY -> "Set a date by which you decide with whatever you know then, and keep it."
        Planet.JUPITER -> "Say no to one thing you would normally take, and do not replace it."
        Planet.VENUS -> "Say the awkward thing early, while it is still small enough to be a conversation."
        Planet.SATURN -> "Start before you are ready, at a scale small enough that not being ready does not matter."
        Planet.RAHU -> "Finish one thing you have already started before you begin anything new."
        Planet.KETU -> "Stay in this one past the point where you would normally walk, and see what is on the other side."
        else -> "Deal with the part of this you have been putting off; it does not get cheaper."
    }

    /** What is genuinely available here when this planet is supported. */
    private fun planetOpening(planet: Planet): String = when (planet) {
        Planet.SUN -> "What is available here is standing: being the person whose name is on it."
        Planet.MOON -> "What is available here is trust, which you get given faster than most people do."
        Planet.MARS -> "What is available here is a head start, because you will move while others are deciding."
        Planet.MERCURY -> "What is available here is leverage through knowing more than the people around you."
        Planet.JUPITER -> "What is available here is scale: this goes further than you are currently planning for."
        Planet.VENUS -> "What is available here is that people want to be part of what you make."
        Planet.SATURN -> "What is available here is durability, which is the thing almost nobody else is building for."
        Planet.RAHU -> "What is available here is an unusual route in, which is often the only route open to you."
        Planet.KETU -> "What is available here is clarity, because you are not attached to how it was supposed to look."
        else -> "There is real room here."
    }

    /** The concrete move that takes it. Imperative. */
    private fun planetMove(planet: Planet): String = when (planet) {
        Planet.SUN -> "Put your name to one thing publicly instead of running it from behind."
        Planet.MOON -> "Use the relationship you already have rather than building a new one from cold."
        Planet.MARS -> "Pick the version you can begin this week and begin it."
        Planet.MERCURY -> "Write the thing down and send it to the person who can act on it."
        Planet.JUPITER -> "Take the larger version of the plan; the smaller one costs nearly the same."
        Planet.VENUS -> "Make it good enough that it recommends itself, then let people see it."
        Planet.SATURN -> "Commit to a schedule you can still keep on a bad month, and do not change it."
        Planet.RAHU -> "Go where you have no standing yet and start there anyway."
        Planet.KETU -> "Drop the two commitments that are only there out of habit, and use the room."
        else -> "Pick the one concrete thing you could start this month and start it."
    }

    /** What the resistance level means for this area, in the reader's terms. */
    private fun resistanceNote(level: JudgmentLevel, area: LifeArea): String {
        val subject = areaSubject(area).replaceFirstChar { it.lowercase() }
        return when (level) {
            JudgmentLevel.VERY_STRONG, JudgmentLevel.STRONG ->
                "On top of that, $subject carries real structural resistance for you, so plan for things taking longer than they should rather than treating each delay as bad luck."
            JudgmentLevel.MODERATE, JudgmentLevel.MIXED ->
                "The resistance here is ordinary rather than structural: it yields to attention, but only to sustained attention."
            else ->
                "Little else stands in the way, which means this one is mostly self-inflicted and therefore fixable."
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
