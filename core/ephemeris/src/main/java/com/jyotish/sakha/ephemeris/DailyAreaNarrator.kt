package com.jyotish.sakha.ephemeris

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.ephemeris.inference.NarrativeVoice

/**
 * Why the daily horoscope used to be worthless, and what this replaces.
 *
 * The six life-area cards were produced by looking up `PRED_<AREA>_<rating>` --
 * thirty fixed sentences, five per area, chosen by a 1..5 score. So a day on
 * which Saturn was crossing the tenth from the Moon with two bindus behind it
 * and a day on which Jupiter was sitting in the eleventh both printed *"Good
 * energy for career activities. Focus on important projects and networking."*
 * as long as the arithmetic landed on 4. The advice line was worse: one fixed
 * string per area, `AREA_REC_CAREER` and friends, identical every day of every
 * year for every chart. Nothing a reader saw was derived from their sky.
 *
 * This writes the card from the evidence that produced the score: which planet
 * is standing where relative to the reader's Moon, what dignity it has there,
 * how many bindus their own ashtakavarga gives that sign, whether it is
 * retrograde, and how the running dasha leans on that area. The advice follows
 * from the same driver, so it changes when the sky changes.
 *
 * Repetition across the six cards is handled the way the natal engine handles
 * it -- [NarrativeVoice.fresh] spends each planet once, so the second area whose
 * strongest driver is Saturn falls to its next real driver, and
 * [NarrativeVoice.frame] varies the sentence order per card.
 */
internal enum class TransitDignity { EXALTED, OWN, DEBILITATED, PLAIN }

/** One transiting planet's bearing on one life area, on one day. */
internal data class TransitDriver(
    val planet: Planet,
    val sign: ZodiacSign,
    val houseFromMoon: Int,
    val isRetrograde: Boolean,
    val bindus: Int?,
    val dignity: TransitDignity,
    val favorable: Boolean,
    /** Signed contribution to the area score; sign says help or hindrance. */
    val pull: Double
)

/** Everything known about one area today, in the order it should be spoken. */
internal data class AreaEvidence(
    val area: HoroscopeCalculator.LifeArea,
    val rating: Int,
    val drivers: List<TransitDriver>,
    val mahadasha: Planet?,
    val antardasha: Planet?,
    val dashaFavoursArea: Boolean
)

internal object DailyAreaNarrator {

    /** Returns the card's prediction paragraph and its advice line. */
    fun write(evidence: AreaEvidence, voice: NarrativeVoice, language: Language): Pair<String, String> {
        val nepali = language == Language.NEPALI
        val salt = "day/${evidence.area.name}"

        // Lead on a planet no other card has led on yet. When every driver is
        // already spent -- a quiet sky, two or three planets touching six areas
        // -- fresh() falls back to the strongest, which is the honest answer.
        val driver = voice.fresh(evidence.drivers.sortedByDescending { kotlin.math.abs(it.pull) }) {
            "today:${it.planet.name}"
        }
        val counter = evidence.drivers
            .filter { d -> driver == null || d.planet != driver.planet }
            .filter { d -> driver == null || (d.pull < 0) != (driver.pull < 0) }
            .maxByOrNull { kotlin.math.abs(it.pull) }

        val prediction = if (nepali) {
            writeNepali(evidence, driver, counter, voice, salt, language)
        } else {
            writeEnglish(evidence, driver, counter, voice, salt, language)
        }
        val advice = if (nepali) adviceNepali(evidence, driver) else adviceEnglish(evidence, driver)
        return prediction to advice
    }

    // ---------------------------------------------------------------- English

    private fun writeEnglish(
        ev: AreaEvidence,
        driver: TransitDriver?,
        counter: TransitDriver?,
        voice: NarrativeVoice,
        salt: String,
        language: Language
    ): String {
        val field = fieldEn(ev.area)
        if (driver == null) {
            // No transiting planet touches this area's houses today. That is a
            // real reading, not a gap, and saying so is more use than inventing
            // a fifth grade of "balanced energy".
            val lord = ev.mahadasha?.getLocalizedName(language)
            return if (lord != null) {
                "Nothing in today's sky reaches $field, so the day takes its colour from the period you are in rather than from the date. Your $lord period is what is actually moving here; a single day will neither add to it nor take from it."
            } else {
                "Nothing in today's sky reaches $field. Treat it as a quiet day there and put the attention somewhere it is wanted."
            }
        }

        val name = driver.planet.getLocalizedName(language)
        // The gloss on a station is worth reading once. Six cards each repeating
        // "the tenth from your Moon, the house of work and standing" is the exact
        // tic this rewrite exists to remove, so the second card to land on a
        // station just names it.
        val station = if (voice.claim("station:${driver.houseFromMoon}")) {
            stationEn(driver.houseFromMoon)
        } else {
            stationShortEn(driver.houseFromMoon)
        }
        val verb = planetVerbEn(driver.planet, driver.favorable)

        val opening = when (voice.frame(3, salt)) {
            0 -> "$name is crossing $station, where it $verb."
            1 -> "${station.replaceFirstChar { it.uppercase() }} is where $name stands today, and from there it $verb."
            else -> "What is moving $field today is $name, now in $station: it $verb."
        }

        val quality = qualityEn(driver)
        // The running dasha is the same fact for all six areas, so it is worth
        // stating twice at most -- once where it supports the area and once where
        // it does not. Printing it on every card is how the old engine turned one
        // fact into six paragraphs.
        val dasha = ev.mahadasha
            ?.takeIf { voice.claim(if (ev.dashaFavoursArea) "dasha:with" else "dasha:against") }
            ?.let { lord ->
                val lordName = lord.getLocalizedName(language)
                if (ev.dashaFavoursArea) {
                    "You are in a $lordName period, which already leans this way, so today adds to a theme that was running before it and will run after it."
                } else {
                    "Your $lordName period is pointed elsewhere, so read this as a swing in the day rather than a turn in the year."
                }
            }
        val against = counter?.let { c ->
            val cName = c.planet.getLocalizedName(language)
            "Pulling the other way, $cName in ${stationShortEn(c.houseFromMoon)} ${planetVerbEn(c.planet, c.favorable)} -- which is why the day is mixed rather than clean."
        }

        val parts = listOfNotNull(opening, quality, against, dasha)
        return parts.joinToString(" ")
    }

    private fun qualityEn(d: TransitDriver): String? {
        val bindus = d.bindus
        return when {
            d.dignity == TransitDignity.EXALTED ->
                "It is at its strongest in ${d.sign.getLocalizedName(Language.ENGLISH)}, so what starts here has real weight behind it."
            d.dignity == TransitDignity.DEBILITATED ->
                "It is weak in ${d.sign.getLocalizedName(Language.ENGLISH)} though, so it promises more than it can deliver on the day."
            d.dignity == TransitDignity.OWN ->
                "It is on its own ground in ${d.sign.getLocalizedName(Language.ENGLISH)}, so it acts without much friction."
            bindus != null && bindus >= 6 ->
                "Your own ashtakavarga gives that sign $bindus of eight bindus, which is as supported as a crossing gets."
            bindus != null && bindus <= 1 ->
                "Your ashtakavarga gives that sign only $bindus of eight bindus, the thinnest kind of backing, so expect less than the placement suggests."
            d.isRetrograde ->
                "It is retrograde, so this reopens something rather than starting it."
            bindus != null && bindus <= 3 ->
                "With $bindus of eight bindus there, the support is middling; it will move, but not far in a day."
            else -> null
        }
    }

    private fun adviceEnglish(ev: AreaEvidence, driver: TransitDriver?): String {
        if (driver == null) return "Nothing here needs forcing today. ${areaMoveEn(ev.area, ev.rating >= 3)}"
        val lead = if (driver.favorable) planetMoveEn(driver.planet) else planetGuardEn(driver.planet)
        return "$lead ${areaMoveEn(ev.area, driver.favorable)}"
    }

    private fun fieldEn(area: HoroscopeCalculator.LifeArea): String = when (area) {
        HoroscopeCalculator.LifeArea.CAREER -> "work and standing"
        HoroscopeCalculator.LifeArea.LOVE -> "closeness and partnership"
        HoroscopeCalculator.LifeArea.HEALTH -> "the body and its upkeep"
        HoroscopeCalculator.LifeArea.FINANCE -> "money and what you are holding"
        HoroscopeCalculator.LifeArea.FAMILY -> "home and the people in it"
        HoroscopeCalculator.LifeArea.SPIRITUALITY -> "practice and meaning"
    }

    /**
     * Gochara stations, named so a reader who has never heard the word can use
     * them. The favourability is the classical one; the gloss is what it means.
     */
    private fun stationEn(house: Int): String = when (house) {
        1 -> "the sign your Moon itself occupies, the most personal place a transit can stand"
        2 -> "the second house from your Moon, which touches money and what you say"
        3 -> "the third from your Moon, the one station where plain effort reliably pays"
        4 -> "the fourth from your Moon, which unsettles home and peace of mind"
        5 -> "the fifth from your Moon, which leans on children, study and anything you make"
        6 -> "the sixth from your Moon, where a planet earns its keep by clearing obstacles"
        7 -> "the seventh from your Moon, the house of the person across from you"
        8 -> "the eighth from your Moon, which taxes stamina and patience"
        9 -> "the ninth from your Moon, which slows what ought to have been easy"
        10 -> "the tenth from your Moon, the house of work and standing"
        11 -> "the eleventh from your Moon, the best station in the whole cycle"
        else -> "the twelfth from your Moon, which spends more than it returns"
    }

    /** The same station without the gloss, for a second mention. */
    private fun stationShortEn(house: Int): String = when (house) {
        1 -> "the sign your Moon occupies"
        2 -> "the second from your Moon"
        3 -> "the third from your Moon"
        4 -> "the fourth from your Moon"
        5 -> "the fifth from your Moon"
        6 -> "the sixth from your Moon"
        7 -> "the seventh from your Moon"
        8 -> "the eighth from your Moon"
        9 -> "the ninth from your Moon"
        10 -> "the tenth from your Moon"
        11 -> "the eleventh from your Moon"
        else -> "the twelfth from your Moon"
    }

    private fun planetVerbEn(planet: Planet, favorable: Boolean): String = when (planet) {
        Planet.SUN -> if (favorable) "puts you in front of the people who decide things" else "makes you push when it would be smarter to be asked"
        Planet.MOON -> if (favorable) "lets you read the room accurately" else "swings your mood faster than the facts change"
        Planet.MARS -> if (favorable) "gives you the appetite to start and finish in one sitting" else "shortens your temper before it shortens the task"
        Planet.MERCURY -> if (favorable) "makes the talking, the writing and the paperwork go through cleanly" else "scatters your attention across too many half-open threads"
        Planet.JUPITER -> if (favorable) "widens what is available to you and makes people generous" else "tempts you to take on more than the day can hold"
        Planet.VENUS -> if (favorable) "smooths the human part of whatever you are doing" else "makes comfort more attractive than the work in front of you"
        Planet.SATURN -> if (favorable) "rewards the slow, unglamorous version of the job" else "adds delay and asks for proof before anything moves"
        Planet.RAHU -> if (favorable) "opens a door that is unconventional but real" else "makes something look larger and more urgent than it is"
        Planet.KETU -> if (favorable) "cuts your attachment to what you no longer need" else "drains your interest in things that still need you"
        else -> if (favorable) "helps more than it hinders" else "asks for more care than usual"
    }

    private fun planetMoveEn(planet: Planet): String = when (planet) {
        Planet.SUN -> "Ask for the thing directly, and ask the person who can actually grant it."
        Planet.MOON -> "Trust your first read of the people involved; it is unusually accurate today."
        Planet.MARS -> "Pick the task you have been circling and finish it in one pass."
        Planet.MERCURY -> "Send the message, sign the paper, make the call -- the mechanics cooperate today."
        Planet.JUPITER -> "Say yes to the larger version of what you are offered."
        Planet.VENUS -> "Do the work alongside someone; company makes it both lighter and better."
        Planet.SATURN -> "Choose the dull item you have deferred longest and close it."
        Planet.RAHU -> "Take the unfamiliar route; the conventional one is slower today."
        Planet.KETU -> "Put down one thing you are carrying only out of habit."
        else -> "Use the day for what is already in motion rather than for something new."
    }

    private fun planetGuardEn(planet: Planet): String = when (planet) {
        Planet.SUN -> "Do not force a decision out of someone senior; you will get a no you cannot undo."
        Planet.MOON -> "Do not act on a feeling in the hour you feel it."
        Planet.MARS -> "Keep your voice down in the one conversation you can already tell will be tense."
        Planet.MERCURY -> "Reread anything before you send it, and confirm times and numbers twice."
        Planet.JUPITER -> "Decline the extra commitment, however reasonable it sounds."
        Planet.VENUS -> "Spend nothing today that you had not planned to spend yesterday."
        Planet.SATURN -> "Do not read the delay as a refusal; resubmit rather than argue."
        Planet.RAHU -> "Do not act on urgency that arrived from outside you."
        Planet.KETU -> "Do not walk away from something merely because you have lost interest in it."
        else -> "Slow the pace a little and check what you are assuming."
    }

    private fun areaMoveEn(area: HoroscopeCalculator.LifeArea, favorable: Boolean): String = when (area) {
        HoroscopeCalculator.LifeArea.CAREER ->
            if (favorable) "At work that means committing to something visible rather than tidying." else "At work, hold to what is already agreed and leave the new thing for another day."
        HoroscopeCalculator.LifeArea.LOVE ->
            if (favorable) "With the person closest to you, say it rather than imply it." else "With the person closest to you, answer what was actually asked and leave the rest."
        HoroscopeCalculator.LifeArea.HEALTH ->
            if (favorable) "Physically, use the energy; it will not be here all week." else "Physically, eat on time and sleep early -- that is the whole of it."
        HoroscopeCalculator.LifeArea.FINANCE ->
            if (favorable) "On money, a good day to collect or to commit, not to browse." else "On money, no new outlay and nothing signed in a hurry."
        HoroscopeCalculator.LifeArea.FAMILY ->
            if (favorable) "At home, be the one who makes the plan." else "At home, take the smaller share of the argument."
        HoroscopeCalculator.LifeArea.SPIRITUALITY ->
            if (favorable) "For practice, sit for it today even if only briefly." else "For practice, keep it simple rather than adding to it."
    }

    // ----------------------------------------------------------------- Nepali

    private fun writeNepali(
        ev: AreaEvidence,
        driver: TransitDriver?,
        counter: TransitDriver?,
        voice: NarrativeVoice,
        salt: String,
        language: Language
    ): String {
        val field = fieldNe(ev.area)
        if (driver == null) {
            val lord = ev.mahadasha?.getLocalizedName(language)
            return if (lord != null) {
                "आजको आकाशमा ${field}लाई छुने कुनै ग्रह छैन, त्यसैले आजको रङ मितिले नभई तपाईं चलिरहेको अवधिले दिन्छ। यहाँ साँच्चै सरिरहेको तपाईंको $lord महादशा हो; एक दिनले यसमा नथप्छ, नघटाउँछ।"
            } else {
                "आजको आकाशमा ${field}लाई छुने कुनै ग्रह छैन। यसलाई त्यहाँको शान्त दिन मानी ध्यान अन्त कतै लगाउनुहोस्।"
            }
        }

        val name = driver.planet.getLocalizedName(language)
        val station = stationNe(driver.houseFromMoon)
        // The gloss on a station is said once per report; a later card that lands
        // on the same station names it and moves on.
        val sense = if (voice.claim("station:${driver.houseFromMoon}")) stationSenseNe(driver.houseFromMoon) else null
        val verb = planetVerbNe(driver.planet, driver.favorable)

        val opening = when (voice.frame(3, salt)) {
            0 -> listOfNotNull("$name अहिले ${station}मा छ, जहाँ यसले $verb।", sense).joinToString(" ")
            1 -> if (sense != null) {
                "$station — $sense आज त्यहीँ $name उभिएको छ, र त्यहाँबाट यसले $verb।"
            } else {
                "आज $station मा $name उभिएको छ, र त्यहाँबाट यसले $verb।"
            }
            else -> listOfNotNull("आज ${field}लाई चलाउने $name हो, जो ${station}मा छ: यसले $verb।", sense).joinToString(" ")
        }

        val quality = qualityNe(driver, language)
        val dasha = ev.mahadasha
            ?.takeIf { voice.claim(if (ev.dashaFavoursArea) "dasha:with" else "dasha:against") }
            ?.let { lord ->
                val lordName = lord.getLocalizedName(language)
                if (ev.dashaFavoursArea) {
                    "तपाईं ${lordName}को महादशामा छ, जो पहिल्यै यही दिशातिर ढल्किएको छ, त्यसैले आजको दिनले चलिरहेको कुरालाई थप्छ — नयाँ सुरु गर्दैन।"
                } else {
                    "तपाईंको $lordName महादशा अर्कै तिर फर्किएको छ, त्यसैले यसलाई वर्षको मोड नभई दिनको उतारचढाव मान्नुहोस्।"
                }
            }
        val against = counter?.let { c ->
            "उल्टो तान्ने पनि छ — ${c.planet.getLocalizedName(language)} ${stationNe(c.houseFromMoon)}मा छ र यसले ${planetVerbNe(c.planet, c.favorable)}, त्यसैले दिन सफा नभई मिसिएको छ।"
        }

        return listOfNotNull(opening, quality, against, dasha).joinToString(" ")
    }

    private fun qualityNe(d: TransitDriver, language: Language): String? {
        val bindus = d.bindus
        val sign = d.sign.getLocalizedName(language)
        return when {
            d.dignity == TransitDignity.EXALTED ->
                "${sign}मा यो सबैभन्दा बलियो छ, त्यसैले यहाँ सुरु गरेको कुरामा साँच्चै तौल हुन्छ।"
            d.dignity == TransitDignity.DEBILITATED ->
                "तर ${sign}मा यो कमजोर छ, त्यसैले देखाउने जति एक दिनमा गर्न सक्दैन।"
            d.dignity == TransitDignity.OWN ->
                "$sign यसको आफ्नै घर हो, त्यसैले धेरै अड्किनु बिना काम गर्छ।"
            bindus != null && bindus >= 6 ->
                "तपाईंको अष्टकवर्गले त्यो राशिलाई आठमा ${nepaliDigits(bindus)} बिन्दु दिन्छ — गोचरलाई मिल्ने सबैभन्दा राम्रो साथ यही हो।"
            bindus != null && bindus <= 1 ->
                "तपाईंको अष्टकवर्गले त्यो राशिलाई आठमा ${nepaliDigits(bindus)} बिन्दु मात्र दिन्छ, त्यसैले ग्रहको ठाउँले देखाउनेभन्दा कम आस गर्नुहोस्।"
            d.isRetrograde ->
                "यो वक्री छ, त्यसैले यसले नयाँ सुरु गर्नुभन्दा पुरानो कुरा फेरि उघार्छ।"
            bindus != null && bindus <= 3 ->
                "त्यहाँ आठमा ${nepaliDigits(bindus)} बिन्दु छ, अर्थात् साथ मध्यम छ — काम सर्छ, तर एक दिनमा धेरै पर जाँदैन।"
            else -> null
        }
    }

    private fun adviceNepali(ev: AreaEvidence, driver: TransitDriver?): String {
        if (driver == null) return "यहाँ आज कुनै कुरा जोर गर्नुपर्ने छैन। ${areaMoveNe(ev.area, ev.rating >= 3)}"
        val lead = if (driver.favorable) planetMoveNe(driver.planet) else planetGuardNe(driver.planet)
        return "$lead ${areaMoveNe(ev.area, driver.favorable)}"
    }

    private fun nepaliDigits(value: Int): String =
        value.toString().map { if (it in '0'..'9') ('०' + (it - '0')) else it }.joinToString("")

    private fun fieldNe(area: HoroscopeCalculator.LifeArea): String = when (area) {
        HoroscopeCalculator.LifeArea.CAREER -> "काम र प्रतिष्ठा"
        HoroscopeCalculator.LifeArea.LOVE -> "नजिकको सम्बन्ध"
        HoroscopeCalculator.LifeArea.HEALTH -> "शरीर र त्यसको रेखदेख"
        HoroscopeCalculator.LifeArea.FINANCE -> "पैसा र सम्पत्ति"
        HoroscopeCalculator.LifeArea.FAMILY -> "घर र घरका मानिस"
        HoroscopeCalculator.LifeArea.SPIRITUALITY -> "साधना र अर्थ"
    }

    private fun stationNe(house: Int): String = when (house) {
        1 -> "तपाईंको चन्द्रमा आफै रहेको राशि"
        2 -> "चन्द्रमाबाट दोस्रो भाव"
        3 -> "चन्द्रमाबाट तेस्रो भाव"
        4 -> "चन्द्रमाबाट चौथो भाव"
        5 -> "चन्द्रमाबाट पाँचौं भाव"
        6 -> "चन्द्रमाबाट छैटौं भाव"
        7 -> "चन्द्रमाबाट सातौं भाव"
        8 -> "चन्द्रमाबाट आठौं भाव"
        9 -> "चन्द्रमाबाट नवौं भाव"
        10 -> "चन्द्रमाबाट दसौं भाव"
        11 -> "चन्द्रमाबाट एघारौं भाव"
        else -> "चन्द्रमाबाट बारहौं भाव"
    }

    private fun stationSenseNe(house: Int): String = when (house) {
        1 -> "यो सबैभन्दा व्यक्तिगत ठाउँ हो — यहाँको ग्रह सिधै तपाईंको मनमा लाग्छ।"
        2 -> "यो भाव पैसा र बोलीसँग जोडिएको छ।"
        3 -> "गोचरमा यही एक ठाउँ हो जहाँ सादा परिश्रमको फल पक्का मिल्छ।"
        4 -> "यो भाव घर र मनको शान्तिलाई हल्लाउँछ।"
        5 -> "यो भाव सन्तान, पढाइ र तपाईंले बनाउने कुरालाई तान्छ।"
        6 -> "यहाँ ग्रह बाधा हटाएर काम लाग्छ।"
        7 -> "यो भाव तपाईंको सामु उभिने मान्छेको हो।"
        8 -> "यो भाव धैर्य र शरीरको बल खान्छ।"
        9 -> "यो भाव सजिलो हुनुपर्ने कामलाई पनि ढिला बनाउँछ।"
        10 -> "यो भाव काम र प्रतिष्ठाको हो।"
        11 -> "गोचरका सबै भावमध्ये यो सबैभन्दा राम्रो ठाउँ हो।"
        else -> "यो भाव दिनेभन्दा खर्च गर्ने बढी गर्छ।"
    }

    private fun planetVerbNe(planet: Planet, favorable: Boolean): String = when (planet) {
        Planet.SUN -> if (favorable) "निर्णय गर्ने मान्छेको सामु तपाईंलाई उभ्याउँछ" else "सोध्न पर्खनुपर्ने ठाउँमा पनि तपाईंलाई जोर गर्न लगाउँछ"
        Planet.MOON -> if (favorable) "वरिपरिको माहोल ठीकसँग पढ्न दिन्छ" else "तथ्य बदलिनुभन्दा छिटो तपाईंको मन बदल्छ"
        Planet.MARS -> if (favorable) "एकै बसाइमा सुरु गरेर सक्ने जाँगर दिन्छ" else "काम छोटो हुनुभन्दा पहिले तपाईंको रिस छोटो बनाउँछ"
        Planet.MERCURY -> if (favorable) "कुराकानी, लेखपढ र कागजी काम सफासँग चलाउँछ" else "आधाआधा छाडेका काममा तपाईंको ध्यान छरिदिन्छ"
        Planet.JUPITER -> if (favorable) "तपाईंलाई उपलब्ध बाटो फराकिलो बनाउँछ र मान्छेलाई उदार बनाउँछ" else "दिनले धान्नेभन्दा बढी जिम्मेवारी बोक्न लोभ्याउँछ"
        Planet.VENUS -> if (favorable) "काममा मान्छेसँगको पक्ष सहज बनाइदिन्छ" else "अगाडिको काम भन्दा आराम बढी मीठो बनाइदिन्छ"
        Planet.SATURN -> if (favorable) "बिस्तारै, देखावटीबिना गरिने कामको फल दिन्छ" else "ढिलाइ थप्छ र कुनै पनि काम अघि बढ्न प्रमाण खोज्छ"
        Planet.RAHU -> if (favorable) "सामान्य नभएको तर साँचो ढोका खोल्छ" else "कुनै कुरालाई भएभन्दा ठूलो र हतारको देखाउँछ"
        Planet.KETU -> if (favorable) "अब चाहिँदै नभएको कुराबाट तपाईंको मोह काट्छ" else "अझै तपाईं चाहिने कामबाटै रुचि हटाउँछ"
        else -> if (favorable) "अड्चनभन्दा सहयोग बढी गर्छ" else "सामान्यभन्दा बढी होसियारी खोज्छ"
    }

    private fun planetMoveNe(planet: Planet): String = when (planet) {
        Planet.SUN -> "चाहिएको कुरा सिधै माग्नुहोस्, र दिन सक्ने मान्छेसँगै माग्नुहोस्।"
        Planet.MOON -> "मान्छेबारे तपाईंको पहिलो अनुमानलाई पत्याउनुहोस् — आज त्यो असामान्य रूपमा ठीक छ।"
        Planet.MARS -> "धेरै दिन घुमाइरहेको कामलाई आज एकै पटकमा सक्नुहोस्।"
        Planet.MERCURY -> "सन्देश पठाउनुहोस्, कागज सही गर्नुहोस्, फोन गर्नुहोस् — आज यस्ता काम मिल्छन्।"
        Planet.JUPITER -> "प्रस्ताव आएको कुराको ठूलो रूपलाई हुन्छ भन्नुहोस्।"
        Planet.VENUS -> "काम कसैसँग मिलेर गर्नुहोस्; सँगत भएपछि भार घट्छ र काम राम्रो हुन्छ।"
        Planet.SATURN -> "सबैभन्दा लामो समय पन्छाएको निरस काम आज सक्नुहोस्।"
        Planet.RAHU -> "नयाँ बाटो लिनुहोस्; आज पुरानो बाटो ढिलो छ।"
        Planet.KETU -> "बानीले मात्र बोकिरहेको एउटा कुरा आज बिसाउनुहोस्।"
        else -> "नयाँ सुरु गर्नुभन्दा चलिरहेको काममा दिन लगाउनुहोस्।"
    }

    private fun planetGuardNe(planet: Planet): String = when (planet) {
        Planet.SUN -> "ठूलो ओहोदाको मान्छेबाट आज जबरजस्ती निर्णय निकाल्न नखोज्नुहोस् — फिर्ता गर्न नसकिने नाइँ आउन सक्छ।"
        Planet.MOON -> "मन जे भन्छ त्यही घडीमा त्यसअनुसार नगर्नुहोस्; केही घण्टा पर्खनुहोस्।"
        Planet.MARS -> "तनाव हुनेछ भन्ने थाहा भएको एउटा कुराकानीमा आज स्वर नउठाउनुहोस्।"
        Planet.MERCURY -> "पठाउनुअघि फेरि पढ्नुहोस्, र समय तथा अंक दुई पटक मिलाउनुहोस्।"
        Planet.JUPITER -> "जति मनासिब सुनिए पनि थप जिम्मेवारी आज नलिनुहोस्।"
        Planet.VENUS -> "हिजो योजना नगरेको खर्च आज नगर्नुहोस्।"
        Planet.SATURN -> "ढिलाइलाई अस्वीकार नमान्नुहोस् — झगडा गर्नुभन्दा फेरि पेस गर्नुहोस्।"
        Planet.RAHU -> "बाहिरबाट आएको हतारमा आज नलाग्नुहोस्।"
        Planet.KETU -> "रुचि हराएकै कारणले कुनै कुरा आज नछोड्नुहोस्।"
        else -> "गति अलि सुस्त बनाउनुहोस् र तपाईंले के मानेर हिँड्दै छ, त्यो जाँच्नुहोस्।"
    }

    private fun areaMoveNe(area: HoroscopeCalculator.LifeArea, favorable: Boolean): String = when (area) {
        HoroscopeCalculator.LifeArea.CAREER ->
            if (favorable) "काममा यसको अर्थ हो — मिलाइबसाइ नभई देखिने कुनै काममा हात हाल्नु।" else "काममा पहिल्यै तय भएकोमै टिक्नुहोस्, नयाँ कुरा अर्को दिनलाई छोड्नुहोस्।"
        HoroscopeCalculator.LifeArea.LOVE ->
            if (favorable) "सबैभन्दा नजिकको मान्छेसँग इसारा नगरी सिधै भन्नुहोस्।" else "सबैभन्दा नजिकको मान्छेसँग सोधिएको कुराको मात्र जवाफ दिनुहोस्, बाँकी छोड्नुहोस्।"
        HoroscopeCalculator.LifeArea.HEALTH ->
            if (favorable) "शरीरको हिसाबमा यो जाँगर चलाउनुहोस्; यो सारा हप्ता रहँदैन।" else "शरीरको हिसाबमा समयमा खानु र चाँडो सुत्नु — कुरा यत्ति हो।"
        HoroscopeCalculator.LifeArea.FINANCE ->
            if (favorable) "पैसाको हिसाबमा आज उठाउने वा वचन दिने दिन हो, हेरेर मात्र हिँड्ने होइन।" else "पैसाको हिसाबमा आज नयाँ खर्च छैन, र हतारमा कुनै कागज सही हुँदैन।"
        HoroscopeCalculator.LifeArea.FAMILY ->
            if (favorable) "घरमा योजना बनाउने मान्छे आज तपाईं बन्नुहोस्।" else "घरमा विवादको सानो भाग आफूले लिनुहोस्।"
        HoroscopeCalculator.LifeArea.SPIRITUALITY ->
            if (favorable) "साधनाका लागि छोटो भए पनि आज बस्नुहोस्।" else "साधनालाई थप्नुभन्दा सरल राख्नुहोस्।"
    }

    // -------------------------------------------------- The day as a whole

    /**
     * The "do this / watch that" card, which used to be three table lookups:
     * one advice line per dasha lord (so it did not change for years at a
     * stretch), one per life area (so it repeated whatever the best area's own
     * card had already said), and one per Moon element. Now it speaks at the one
     * altitude the area cards never do -- the whole day: the Moon's distance
     * from where it sat at birth, the weekday and its lord, and the single
     * best-placed crossing on the board.
     */
    fun writeGuidance(
        moonStationFromNatalMoon: Int,
        dayLord: Planet,
        weekdayName: String,
        areas: List<AreaEvidence>,
        retrogrades: List<Planet>,
        language: Language
    ): Pair<List<String>, List<String>> {
        val nepali = language == Language.NEPALI
        val best = areas.maxByOrNull { it.rating }
        val worst = areas.minByOrNull { it.rating }
        val bestCrossing = areas.flatMap { it.drivers }
            .filter { it.favorable }
            .distinctBy { it.planet }
            .maxByOrNull { it.pull }
        val worstDriver = worst?.drivers?.minByOrNull { it.pull }?.takeIf { it.pull < 0.0 }

        val recommendations = ArrayList<String>(3)
        val cautions = ArrayList<String>(2)

        if (nepali) {
            recommendations.add(moonMoodNe(moonStationFromNatalMoon))
            best?.let { b ->
                val areaName = StringResources.get(b.area.displayNameKey, language)
                val lordName = dayLord.getLocalizedName(language)
                recommendations.add(
                    if (dayLord in areaKarakasFor(b.area)) {
                        "आज $weekdayName, ${lordName}को दिन, र ${lordName}ले ${areaName}लाई पनि हेर्छ। दिनको मुख्य जोर यहीँ लगाउनुहोस्।"
                    } else {
                        "आज $weekdayName, ${lordName}को दिन हो, र तपाईंको सबैभन्दा बलियो ठाउँ $areaName देखिन्छ। एउटै काम सक्ने भए त्यही सक्नुहोस्।"
                    }
                )
            }
            bestCrossing?.let { c ->
                recommendations.add(
                    "आजको सबैभन्दा राम्रो गोचर ${c.planet.getLocalizedName(language)} हो, ${stationNe(c.houseFromMoon)}मा। ${planetPurposeNe(c.planet)}का लागि यही समय चलाउनुहोस्।"
                )
            }
            if (worst != null && worstDriver != null && worst.area != best?.area) {
                cautions.add(
                    "${StringResources.get(worst.area.displayNameKey, language)} आजको पातलो भाग हो, मुख्यतः ${stationNe(worstDriver.houseFromMoon)}मा रहेको ${worstDriver.planet.getLocalizedName(language)}का कारण। यहाँ आज कुनै निर्णय गर्नु पर्दैन।"
                )
            }
            if (retrogrades.isNotEmpty()) {
                val names = retrogrades.take(2).joinToString(" र ") { it.getLocalizedName(language) }
                cautions.add("$names वक्री छ। यसअघि यिनका विषयमा जे तय भएको थियो, नयाँ सुरु गर्नुभन्दा त्यही फेरि जाँच्नुहोस्।")
            }
        } else {
            recommendations.add(moonMoodEn(moonStationFromNatalMoon))
            best?.let { b ->
                val areaName = StringResources.get(b.area.displayNameKey, language)
                val lordName = dayLord.getLocalizedName(language)
                recommendations.add(
                    if (dayLord in areaKarakasFor(b.area)) {
                        "It is $weekdayName, $lordName's day, and $lordName also governs $areaName. Put the day's main weight there."
                    } else {
                        "It is $weekdayName, $lordName's day, and your strongest ground today is $areaName. If you only finish one thing, finish that."
                    }
                )
            }
            bestCrossing?.let { c ->
                recommendations.add(
                    "The best-placed transit you have today is ${c.planet.getLocalizedName(language)}, in ${stationShortEn(c.houseFromMoon)}. Use it for ${planetPurposeEn(c.planet)}."
                )
            }
            if (worst != null && worstDriver != null && worst.area != best?.area) {
                cautions.add(
                    "${StringResources.get(worst.area.displayNameKey, language)} is the thin part of the day, mostly because of ${worstDriver.planet.getLocalizedName(language)} in ${stationShortEn(worstDriver.houseFromMoon)}. Nothing there needs deciding today."
                )
            }
            if (retrogrades.isNotEmpty()) {
                val names = retrogrades.take(2).joinToString(" and ") { it.getLocalizedName(language) }
                val verb = if (retrogrades.size == 1) "is" else "are"
                cautions.add("$names $verb retrograde. Re-check what was agreed on those subjects earlier rather than opening something new.")
            }
        }

        return recommendations.take(3) to cautions.take(2)
    }

    private fun areaKarakasFor(area: HoroscopeCalculator.LifeArea): Set<Planet> = when (area) {
        HoroscopeCalculator.LifeArea.CAREER -> setOf(Planet.SUN, Planet.SATURN, Planet.MERCURY, Planet.JUPITER)
        HoroscopeCalculator.LifeArea.LOVE -> setOf(Planet.VENUS, Planet.MOON, Planet.JUPITER)
        HoroscopeCalculator.LifeArea.HEALTH -> setOf(Planet.SUN, Planet.MARS, Planet.SATURN)
        HoroscopeCalculator.LifeArea.FINANCE -> setOf(Planet.JUPITER, Planet.VENUS, Planet.MERCURY)
        HoroscopeCalculator.LifeArea.FAMILY -> setOf(Planet.MOON, Planet.VENUS, Planet.JUPITER)
        HoroscopeCalculator.LifeArea.SPIRITUALITY -> setOf(Planet.JUPITER, Planet.KETU, Planet.SATURN, Planet.MOON)
    }

    /** What the day feels like, from the Moon's distance from its natal place. */
    private fun moonMoodEn(house: Int): String = when (house) {
        1 -> "The Moon is back on the sign it occupied at your birth, so today sits closest to your own baseline. Trust your own read over anyone else's."
        2 -> "The Moon is in the second from its natal place: money and the exact words you use are in the foreground. Say the number out loud rather than hinting at it."
        3 -> "The Moon is in the third from its natal place, which makes you restless in a useful way. Clear the errands and short trips you keep deferring."
        4 -> "The Moon is in the fourth from its natal place, so home sits heavy and you are easily unsettled. Do less in public and more in your own rooms."
        5 -> "The Moon is in the fifth from its natal place, which makes the day expressive and a little dramatic. Spend that on something you make, not on an argument."
        6 -> "The Moon is in the sixth from its natal place -- tense, but genuinely good against obstacles. Attack the problem and not the person."
        7 -> "The Moon is in the seventh from its natal place, so the day is shaped by other people. Let the conversation set the agenda instead of arriving with one."
        8 -> "The Moon is in the eighth from its natal place, which runs low and searching. Do not schedule anything today that needs stamina."
        9 -> "The Moon is in the ninth from its natal place, which makes everything slower than you want it. Let the delay be a delay rather than pushing a decision through it."
        10 -> "The Moon is in the tenth from its natal place, so the day is outward and duty-first. Front-load the work; it will not get easier by five."
        11 -> "The Moon is in the eleventh from its natal place, the easiest station it has. This is the day to ask someone for something."
        else -> "The Moon is in the twelfth from its natal place, which thins you out and turns you inward. Sleep early and keep the day small."
    }

    private fun moonMoodNe(house: Int): String = when (house) {
        1 -> "चन्द्रमा जन्मकुण्डलीमा रहेको राशिमै फर्केको छ, त्यसैले आजको दिन तपाईंको आफ्नै स्वभावको सबैभन्दा नजिक छ। अर्काको भन्दा आफ्नै अनुमानलाई पत्याउनुहोस्।"
        2 -> "चन्द्रमा जन्मस्थानबाट दोस्रो भावमा छ — पैसा र तपाईंले चलाउने ठ्याक्कै शब्द अगाडि आउँछन्। इसारा नगरी अंक खुलेर भन्नुहोस्।"
        3 -> "चन्द्रमा जन्मस्थानबाट तेस्रो भावमा छ, जसले तपाईंलाई काम लाग्ने किसिमले चञ्चल बनाउँछ। पन्छाइरहेका सानातिना काम र छोटो यात्रा आज सक्नुहोस्।"
        4 -> "चन्द्रमा जन्मस्थानबाट चौथो भावमा छ, त्यसैले घर गह्रौं लाग्छ र मन सजिलै हल्लिन्छ। बाहिर कम, आफ्नै घरभित्र बढी काम गर्नुहोस्।"
        5 -> "चन्द्रमा जन्मस्थानबाट पाँचौं भावमा छ, जसले दिनलाई अभिव्यक्त र अलि नाटकीय बनाउँछ। त्यो जोस झगडामा नभई तपाईंले बनाउने कुरामा लगाउनुहोस्।"
        6 -> "चन्द्रमा जन्मस्थानबाट छैटौं भावमा छ — तनाव छ, तर बाधा फुकाउन साँच्चै राम्रो छ। मान्छेमाथि नभई समस्यामाथि जाइलाग्नुहोस्।"
        7 -> "चन्द्रमा जन्मस्थानबाट सातौं भावमा छ, त्यसैले आजको दिन अर्काले बनाउँछ। आफ्नो सूची बोकी जानुभन्दा कुराकानीलाई बाटो देखाउन दिनुहोस्।"
        8 -> "चन्द्रमा जन्मस्थानबाट आठौं भावमा छ, जसले दिनलाई सुस्त र खोजी बनाउँछ। धेरै बल चाहिने काम आज नराख्नुहोस्।"
        9 -> "चन्द्रमा जन्मस्थानबाट नवौं भावमा छ, जसले सबै कुरा तपाईंले चाहेभन्दा ढिला बनाउँछ। ढिलाइलाई ढिलाइ मानी छोड्नुहोस्, त्यसमाथि निर्णय ठेल्नुहोस् भन्ने छैन।"
        10 -> "चन्द्रमा जन्मस्थानबाट दसौं भावमा छ, त्यसैले दिन बाहिरी र कर्तव्यमुखी छ। कामको भार बिहानै अगाडि सार्नुहोस्; साँझसम्म यो सजिलो हुँदैन।"
        11 -> "चन्द्रमा जन्मस्थानबाट एघारौं भावमा छ, यसको सबैभन्दा सहज ठाउँ। कसैसँग कुनै कुरा माग्ने दिन यही हो।"
        else -> "चन्द्रमा जन्मस्थानबाट बारहौं भावमा छ, जसले बल घटाउँछ र मनलाई भित्र फर्काउँछ। चाँडो सुत्नुहोस् र दिनलाई सानो राख्नुहोस्।"
    }

    private fun planetPurposeEn(planet: Planet): String = when (planet) {
        Planet.SUN -> "anything that needs a decision from someone above you"
        Planet.MOON -> "anything that turns on reading people correctly"
        Planet.MARS -> "finishing rather than starting"
        Planet.MERCURY -> "paperwork, messages and negotiation"
        Planet.JUPITER -> "asking for more than you would normally ask for"
        Planet.VENUS -> "the people side and the money side at once"
        Planet.SATURN -> "the long, unglamorous piece of work"
        Planet.RAHU -> "the unconventional move you have been weighing"
        Planet.KETU -> "cutting something loose"
        else -> "whatever is already in motion"
    }

    private fun planetPurposeNe(planet: Planet): String = when (planet) {
        Planet.SUN -> "माथिको कुनै मान्छेबाट निर्णय चाहिने काम"
        Planet.MOON -> "मान्छे ठीक पढ्नुपर्ने काम"
        Planet.MARS -> "सुरु गर्नुभन्दा सक्नुपर्ने काम"
        Planet.MERCURY -> "कागजी काम, सन्देश र मोलमोलाइ"
        Planet.JUPITER -> "सामान्यतया माग्नेभन्दा बढी माग्ने काम"
        Planet.VENUS -> "मान्छे र पैसा दुवै पक्ष एकैसाथ मिलाउने काम"
        Planet.SATURN -> "लामो र निरस काम"
        Planet.RAHU -> "धेरै दिन सोचिरहेको फरक बाटो"
        Planet.KETU -> "कुनै कुरा छोड्ने काम"
        else -> "पहिल्यै चलिरहेको काम"
    }

    // ------------------------------------------------ The paragraph up top

    /**
     * The drop-cap paragraph under the date.
     *
     * Was `THEME_DESC_<something>`, chosen from the Moon's element and the dasha
     * lord: *"Grounded earth energy supports methodical progress today. Focus on
     * practical tasks, financial planning, and building stable foundations."*
     * Four elements times a handful of lords meant a reader saw the same
     * paragraph every third day, and not one clause of it came from their chart.
     *
     * This one names where the Moon actually is, which dasha pair is running,
     * how the six areas came out today, and the single loudest thing on the
     * board. It has no overlap with the guidance card, which works from the
     * Moon's distance from its natal place and from the weekday instead.
     */
    fun writeDayOpening(
        moonSign: ZodiacSign,
        moonNakshatra: com.jyotish.sakha.core.model.Nakshatra,
        mahadasha: Planet?,
        antardasha: Planet?,
        areas: List<AreaEvidence>,
        language: Language
    ): String {
        val nepali = language == Language.NEPALI
        val sign = moonSign.getLocalizedName(language)
        val nakshatra = moonNakshatra.getLocalizedName(language)
        val supported = areas.count { it.rating >= 4 }
        val strained = areas.count { it.rating <= 2 }
        val total = areas.size
        val loudest = areas.flatMap { it.drivers }
            .maxByOrNull { kotlin.math.abs(it.pull) }
            ?.takeIf { kotlin.math.abs(it.pull) >= 0.6 }

        if (nepali) {
            val where = if (mahadasha != null) {
                val pair = listOfNotNull(mahadasha, antardasha).joinToString("–") { it.getLocalizedName(language) }
                "आज चन्द्रमा $sign राशिको $nakshatra नक्षत्रमा छ, र तपाईं $pair अवधिमा चल्नुभएको छ।"
            } else {
                "आज चन्द्रमा $sign राशिको $nakshatra नक्षत्रमा छ।"
            }
            val balance = when {
                supported >= 3 && strained == 0 ->
                    "$total मध्ये ${nepaliDigits(supported)} क्षेत्र साथमा छन् र कुनै पनि बिरुद्ध छैन, त्यसैले दिनमा ठाउँ छ; खतरा यत्ति हो — सबैमा छरिएर एउटै पनि नचल्ने।"
                strained >= 3 ->
                    "$total मध्ये ${nepaliDigits(strained)} क्षेत्र अड्किएका छन्, त्यसैले आजको दिन नयाँ खोल्ने नभई आफ्नो ठाउँ जोगाउने हो।"
                supported > 0 && strained > 0 ->
                    "${nepaliDigits(supported)} क्षेत्र साथमा र ${nepaliDigits(strained)} अड्किएका छन्, अर्थात् दिनको दिशा छ — साथ भएका तिर लाग्नुहोस्, बाँकीलाई पर्खाउनुहोस्।"
                else ->
                    "आज कुनै पनि क्षेत्र तीव्र रूपमा पक्ष वा विपक्षमा छैन; धेरैजसो बीचमै छन्। यस्ता दिन आकाशले नभई तपाईंको छनोटले टुङ्गिन्छ।"
            }
            val loud = loudest?.let {
                "आकाशमा सबैभन्दा ठूलो स्वर ${it.planet.getLocalizedName(language)}को हो, ${stationNe(it.houseFromMoon)}मा — आजका अरू सबै कुरा यसभन्दा सानो छ।"
            }
            return listOfNotNull(where, balance, loud).joinToString(" ")
        }

        val where = if (mahadasha != null) {
            val pair = listOfNotNull(mahadasha, antardasha).joinToString("-") { it.getLocalizedName(language) }
            "The Moon is in $sign today, in $nakshatra, and you are running $pair."
        } else {
            "The Moon is in $sign today, in $nakshatra."
        }
        val balance = when {
            supported >= 3 && strained == 0 ->
                "$supported of your $total areas come out supported and none strained, so there is room in the day; the only risk is spreading yourself across all of them instead of using one."
            strained >= 3 ->
                "$strained of your $total areas come out strained, which makes this a day for holding position rather than opening anything."
            supported > 0 && strained > 0 ->
                "$supported areas come out supported and $strained strained, so the day has a direction: follow the supported ones and let the rest wait."
            else ->
                "Nothing is sharply for or against you today -- most areas sit in the middle. Days like this are settled by what you choose rather than by the sky."
        }
        val loud = loudest?.let {
            "The loudest single influence on the board is ${it.planet.getLocalizedName(language)} in ${stationShortEn(it.houseFromMoon)}; everything else today is smaller than that."
        }
        return listOfNotNull(where, balance, loud).joinToString(" ")
    }

    // ------------------------------------------------------- The week ahead

    /**
     * One life area across seven days.
     *
     * Was `WEEKLY_<AREA>_<EXCELLENT|STEADY|CHALLENGING>` -- eighteen fixed
     * sentences, so six areas produced six paragraphs from the same three
     * moulds, and the week's actual shape (which day is good, which is thin,
     * whether it builds or fades) was computed and then discarded.
     *
     * The day-by-day ratings already exist; this says what they show.
     */
    fun writeWeeklyArea(
        area: HoroscopeCalculator.LifeArea,
        ratingsByDay: List<Pair<java.time.DayOfWeek, Int>>,
        dayName: (java.time.DayOfWeek) -> String,
        voice: NarrativeVoice,
        language: Language
    ): String {
        val nepali = language == Language.NEPALI
        val field = if (nepali) fieldNe(area) else fieldEn(area)
        if (ratingsByDay.isEmpty()) {
            return if (nepali) {
                "यो हप्ता ${field}का लागि गणना गर्न सकिएन।"
            } else {
                "The week could not be read for $field."
            }
        }

        val best = ratingsByDay.maxByOrNull { it.second }!!
        val worst = ratingsByDay.minByOrNull { it.second }!!
        val spread = best.second - worst.second
        val trend = ratingsByDay.last().second - ratingsByDay.first().second
        val salt = "week/${area.name}"

        if (nepali) {
            val opening = if (spread == 0) {
                "यो हप्ता ${field}को स्तर सात दिनै एकनास छ — आकाशले यसलाई छुट्टै उठाएको छैन।"
            } else if (voice.frame(2, salt) == 0) {
                "यो हप्ता $field ${dayName(best.first)}मा सबैभन्दा बलियो र ${dayName(worst.first)}मा सबैभन्दा पातलो छ।"
            } else {
                "हप्ताभरिमा ${field}का लागि ${dayName(best.first)} उत्तम दिन हो र ${dayName(worst.first)} सबैभन्दा कमजोर।"
            }
            val shape = when {
                spread == 0 -> "यो हप्ता यहाँ जे सर्छ, त्यो तपाईंले सारेको हुनेछ।"
                trend > 0 -> "स्तर हप्ता बित्दै जाँदा बढ्छ, त्यसैले पर्खाउन मिल्ने काम पछिल्लो आधा हप्तालाई छोड्नुहोस्।"
                trend < 0 -> "स्तर हप्ता बित्दै जाँदा घट्छ; यसका लागि सुरुका दिन चलाउनुहोस्।"
                else -> "यो एकै दिशामा नभई उकालो–ओरालो गर्छ, त्यसैले लगातार नभई दिन छानेर काम गर्नुहोस्।"
            }
            val level = when {
                best.second >= 4 -> "${dayName(best.first)} साँच्चै राम्रो छ — कमजोरहरूमध्येको ठीक मात्र होइन।"
                best.second <= 2 -> "उत्तम दिन पनि पातलै छ, त्यसैले यहाँ आशा नाप्दै राख्नुहोस्।"
                else -> null
            }
            return listOfNotNull(opening, shape, level).joinToString(" ")
        }

        val opening = if (spread == 0) {
            "$field holds the same level all seven days -- nothing in the sky singles it out."
        } else if (voice.frame(2, salt) == 0) {
            "$field runs strongest on ${dayName(best.first)} and thinnest on ${dayName(worst.first)}."
        } else {
            "Across the week, ${dayName(best.first)} is the best day for $field and ${dayName(worst.first)} the weakest."
        }
        val shape = when {
            spread == 0 -> "Whatever moves here this week will be something you moved."
            trend > 0 -> "The level builds as the week goes on, so anything that can wait should wait for the back half."
            trend < 0 -> "It thins out as the week goes on; take the first half for it."
            else -> "It moves up and down rather than in one direction, so pick your day instead of working straight through."
        }
        val level = when {
            best.second >= 4 -> "${dayName(best.first)} is genuinely good there, not merely the best of a poor set."
            best.second <= 2 -> "Even the best day is thin, so keep what you expect here modest."
            else -> null
        }
        return listOfNotNull(opening, shape, level).joinToString(" ")
    }

    /**
     * The week's closing advice.
     *
     * Was `WEEKLY_ADVICE_<dasha lord>` plus a date -- one sentence per lord, so
     * it did not change for years at a time, which is a strange thing for a card
     * headed "this week". Written from the week's own shape instead.
     */
    fun writeWeeklyAdvice(
        energyByDay: List<Pair<java.time.DayOfWeek, Int>>,
        hasDashaShift: Boolean,
        strongestArea: HoroscopeCalculator.LifeArea?,
        weakestArea: HoroscopeCalculator.LifeArea?,
        dayName: (java.time.DayOfWeek) -> String,
        language: Language
    ): String {
        val nepali = language == Language.NEPALI
        val peak = energyByDay.maxByOrNull { it.second }
        val low = energyByDay.minByOrNull { it.second }
        val flat = peak != null && low != null && peak.second - low.second <= 1

        if (nepali) {
            val rhythm = when {
                peak == null || low == null -> null
                flat -> "यो हप्ता ऊर्जा सबै दिन झन्डै बराबर छ, त्यसैले कुन दिन गर्ने भन्नेभन्दा के गर्ने भन्ने कुरा महत्त्वपूर्ण छ।"
                else -> "ऊर्जा ${dayName(peak.first)}मा सबैभन्दा उच्च र ${dayName(low.first)}मा सबैभन्दा तल छ। हप्ताको एउटा गाह्रो कुराकानी ${dayName(peak.first)}मा राख्नुहोस् र ${dayName(low.first)} हल्का राख्नुहोस्।"
            }
            val shift = if (hasDashaShift) {
                "यही हप्ताभित्र दशा फेरिन्छ, त्यसैले पछिल्लो आधा पहिलो आधा जस्तो हुँदैन — आफू जुन आधामा छ, त्यसैले पूरै हप्ता नाप्नुहोस् भन्ने छैन।"
            } else null
            val spend = if (strongestArea != null && weakestArea != null && strongestArea != weakestArea) {
                "हप्ता ${fieldNe(strongestArea)}तिर उदार छ, ${fieldNe(weakestArea)}तिर होइन। परिश्रम त्यसै हिसाबले बाँड्नुहोस्।"
            } else null
            return listOfNotNull(rhythm, shift, spend).joinToString(" ")
        }

        val rhythm = when {
            peak == null || low == null -> null
            flat -> "Energy sits at much the same level all week, so what you do matters more than which day you do it."
            else -> "Energy peaks on ${dayName(peak.first)} and bottoms out on ${dayName(low.first)}. Put the week's one difficult conversation on ${dayName(peak.first)} and keep ${dayName(low.first)} light."
        }
        val shift = if (hasDashaShift) {
            "A dasha changes inside this week, so the second half will not read like the first -- do not judge the whole week by whichever half you are standing in."
        } else null
        val spend = if (strongestArea != null && weakestArea != null && strongestArea != weakestArea) {
            "The week is generous towards ${fieldEn(strongestArea)} and not towards ${fieldEn(weakestArea)}. Spend the effort accordingly."
        } else null
        return listOfNotNull(rhythm, shift, spend).joinToString(" ")
    }

    /**
     * The line in the gold card at the foot of the day.
     *
     * It was labelled "Today's Affirmation" and printed a two-word category --
     * *Self-Expression*, *Expansion & Wisdom* -- inside quotation marks, chosen
     * by the dasha lord, so it was neither an affirmation nor about today. This
     * is a first-person sentence built from how the day actually came out.
     */
    fun writeAffirmation(areas: List<AreaEvidence>, language: Language): String {
        val nepali = language == Language.NEPALI
        val supported = areas.count { it.rating >= 4 }
        val strained = areas.count { it.rating <= 2 }
        val lean = supported >= strained
        val area = if (lean) areas.maxByOrNull { it.rating } else areas.minByOrNull { it.rating }
        if (area == null) {
            return if (nepali) "आज जे मेरो हातमा छ, त्यही गर्छु।" else "Today I do the part that is mine to do."
        }
        return if (nepali) {
            if (lean) "आज जे चलिरहेको छ, त्यही चलाउँछु: ${affirmCommitNe(area.area)}।"
            else "आज जे सर्दैन, त्यसलाई जोर गर्दिनँ: ${affirmHoldNe(area.area)}।"
        } else {
            if (lean) "Today I use what is working: ${affirmCommitEn(area.area)}."
            else "Today I do not force what is not moving: ${affirmHoldEn(area.area)}."
        }
    }

    private fun affirmCommitEn(area: HoroscopeCalculator.LifeArea): String = when (area) {
        HoroscopeCalculator.LifeArea.CAREER -> "I finish one visible piece of work rather than tidying around it"
        HoroscopeCalculator.LifeArea.LOVE -> "I say the thing plainly, to the person it belongs to"
        HoroscopeCalculator.LifeArea.HEALTH -> "I treat my body as the thing everything else runs on"
        HoroscopeCalculator.LifeArea.FINANCE -> "I am specific about money instead of hopeful about it"
        HoroscopeCalculator.LifeArea.FAMILY -> "I make the plan at home instead of waiting for someone else to"
        HoroscopeCalculator.LifeArea.SPIRITUALITY -> "I sit for my practice before the day takes the time"
    }

    private fun affirmHoldEn(area: HoroscopeCalculator.LifeArea): String = when (area) {
        HoroscopeCalculator.LifeArea.CAREER -> "I hold my position at work and let the delay be a delay"
        HoroscopeCalculator.LifeArea.LOVE -> "I answer what was asked and leave the rest for a better day"
        HoroscopeCalculator.LifeArea.HEALTH -> "I rest before I am made to"
        HoroscopeCalculator.LifeArea.FINANCE -> "I spend nothing I had not already decided to spend"
        HoroscopeCalculator.LifeArea.FAMILY -> "I take the smaller share of the argument at home"
        HoroscopeCalculator.LifeArea.SPIRITUALITY -> "I keep my practice small rather than dropping it"
    }

    private fun affirmCommitNe(area: HoroscopeCalculator.LifeArea): String = when (area) {
        HoroscopeCalculator.LifeArea.CAREER -> "देखिने एउटा काम सिध्याउँछु, वरिपरि मिलाउँदै बस्दिनँ"
        HoroscopeCalculator.LifeArea.LOVE -> "जसलाई भन्नुपर्ने हो, उसैलाई सिधै भन्छु"
        HoroscopeCalculator.LifeArea.HEALTH -> "बाँकी सबै चल्ने आधार शरीर हो भन्ने मानी हेरचाह गर्छु"
        HoroscopeCalculator.LifeArea.FINANCE -> "पैसाबारे आशा नगरी ठ्याक्कै हिसाब गर्छु"
        HoroscopeCalculator.LifeArea.FAMILY -> "घरमा अर्काको पर्खाइ नगरी योजना आफै बनाउँछु"
        HoroscopeCalculator.LifeArea.SPIRITUALITY -> "दिनले समय खाइसक्नुअघि साधनामा बस्छु"
    }

    private fun affirmHoldNe(area: HoroscopeCalculator.LifeArea): String = when (area) {
        HoroscopeCalculator.LifeArea.CAREER -> "काममा आफ्नो ठाउँ जोगाउँछु, ढिलाइलाई ढिलाइ मान्छु"
        HoroscopeCalculator.LifeArea.LOVE -> "सोधिएको कुराको जवाफ दिन्छु, बाँकी राम्रो दिनलाई छोड्छु"
        HoroscopeCalculator.LifeArea.HEALTH -> "बाध्य हुनुअघि आराम गर्छु"
        HoroscopeCalculator.LifeArea.FINANCE -> "पहिल्यै तय नगरेको एक पैसा पनि खर्च गर्दिनँ"
        HoroscopeCalculator.LifeArea.FAMILY -> "घरको विवादमा सानो भाग आफै लिन्छु"
        HoroscopeCalculator.LifeArea.SPIRITUALITY -> "साधना छोड्नुभन्दा सानो बनाउँछु"
    }
}
