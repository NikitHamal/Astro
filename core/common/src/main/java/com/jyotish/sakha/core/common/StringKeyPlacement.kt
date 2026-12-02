package com.jyotish.sakha.core.common

/**
 * The vocabulary for saying what a placement means, in both languages.
 *
 * A planet in a house is the most common thing this app is asked to explain,
 * and the answer it gave was `"Saturn House 1"` — the question restated as a
 * sentence. Writing 108 bespoke paragraphs in two languages is not a thing
 * anyone finishes, so the meaning is composed from three small tables instead:
 * what a planet brings, how that same quality fails, and what part of a life a
 * house actually is.
 *
 * The sentence templates carry the grammar. English puts the quality first
 * ("You bring X to Y"); Nepali puts the area first. Because both orderings
 * come from the same `{0}`/`{1}` pair, adding a language is a matter of
 * writing the template, not of rewriting every fragment.
 *
 * The house fragments include their Nepali postposition, since that is part of
 * the noun phrase rather than of the template around it.
 */
enum class StringKeyPlacement(
    override val en: String,
    override val ne: String
) : StringKeyInterface {

    // The sentences the fragments slot into. {0} is the planet's quality or
    // shadow, {1} is the area of life.
    PLACEMENT_BRINGS("You bring {0} to {1}.", "{1} तपाईंले {0} ल्याउनुहुन्छ।"),
    PLACEMENT_COSTS("What it costs you there is {0}.", "त्यहाँ यसको मूल्य हो — {0}।"),

    // What a planet brings. A capacity, not a keyword list.
    PLACEMENT_QUALITY_SUN("the will to take charge and be answerable for it", "नेतृत्व लिने र त्यसको जवाफदेही बन्ने इच्छाशक्ति"),
    PLACEMENT_QUALITY_MOON("an instinct for what people need before they say it", "मानिसहरूले नभन्दै उनीहरूलाई के चाहिन्छ भन्ने सहज बोध"),
    PLACEMENT_QUALITY_MARS("the nerve to start, and the energy to keep going", "सुरु गर्ने आँट र निरन्तर लाग्ने ऊर्जा"),
    PLACEMENT_QUALITY_MERCURY("a mind that takes things apart until they make sense", "बुझ्नका लागि कुरालाई केलाउने दिमाग"),
    PLACEMENT_QUALITY_JUPITER("judgement other people end up trusting", "अरूले भरोसा गर्ने विवेक"),
    PLACEMENT_QUALITY_VENUS("an eye for what makes something worth having", "कुनै कुरालाई बहुमूल्य बनाउने कुरा चिन्ने दृष्टि"),
    PLACEMENT_QUALITY_SATURN("patience, structure, and the willingness to wait", "धैर्य, संरचना र पर्खने तत्परता"),
    PLACEMENT_QUALITY_RAHU("appetite, and a tolerance for unfamiliar ground", "भोक, र अपरिचित भूमिमा टिक्न सक्ने क्षमता"),
    PLACEMENT_QUALITY_KETU("the ability to let go of what no longer holds", "नटिक्ने कुरा छाड्न सक्ने क्षमता"),
    PLACEMENT_QUALITY_GENERAL("a way of working that is your own", "आफ्नै किसिमको काम गर्ने शैली"),

    // The same quality, failing.
    PLACEMENT_SHADOW_SUN("needing to be right more than you need the result", "नतिजाभन्दा बढी सही ठहरिनुपर्ने बानी"),
    PLACEMENT_SHADOW_MOON("taking a mood for a fact", "मनको अवस्थालाई नै सत्य ठान्ने बानी"),
    PLACEMENT_SHADOW_MARS("moving before you have checked, then defending the move", "जाँच नगरी अघि बढ्ने, अनि त्यही निर्णय जोगाउने बानी"),
    PLACEMENT_SHADOW_MERCURY("thinking about it instead of doing it", "गर्नुको साटो सोचिरहने बानी"),
    PLACEMENT_SHADOW_JUPITER("saying yes to more than fits", "अटाउनेभन्दा धेरैलाई हुन्छ भन्ने बानी"),
    PLACEMENT_SHADOW_VENUS("keeping the peace past the point where it helps", "काम नलाग्ने भइसकेपछि पनि मेलमिलाप जोगाइरहने बानी"),
    PLACEMENT_SHADOW_SATURN("waiting for conditions that never arrive", "कहिल्यै नआउने अवस्था पर्खिरहने बानी"),
    PLACEMENT_SHADOW_RAHU("wanting the next thing before finishing this one", "यो नसकिँदै अर्कोको चाहना गर्ने बानी"),
    PLACEMENT_SHADOW_KETU("leaving before you find out whether it would have worked", "सफल हुन्थ्यो कि भन्ने थाहा नपाउँदै छाडिदिने बानी"),
    PLACEMENT_SHADOW_GENERAL("your usual way of getting in your own way", "आफैंलाई अल्झाउने तपाईंको बानी"),

    // What a house is to the person living in it.
    PLACEMENT_AREA_1("who you are and how you carry yourself", "तपाईं को हुनुहुन्छ र आफूलाई कसरी प्रस्तुत गर्नुहुन्छ भन्ने कुरामा"),
    PLACEMENT_AREA_2("what you earn, what you keep, and the family you came from", "तपाईंको कमाइ, बचत र आफू आएको परिवारको कुरामा"),
    PLACEMENT_AREA_3("the work you repeat until you are good at it", "सिपालु नहुन्जेल दोहोर्‍याइरहने कामको कुरामा"),
    PLACEMENT_AREA_4("home, and whether you feel settled in it", "घर, र त्यहाँ तपाईं कति स्थिर महसुस गर्नुहुन्छ भन्ने कुरामा"),
    PLACEMENT_AREA_5("what you make, and the people you make it for", "तपाईंले सिर्जना गर्ने कुरा र जसका लागि गर्नुहुन्छ त्यसको कुरामा"),
    PLACEMENT_AREA_6("the problems you take on and the ones you fix", "तपाईंले उठाउने र समाधान गर्ने समस्याहरूको कुरामा"),
    PLACEMENT_AREA_7("the people you deal with one to one", "आमनेसामने व्यवहार गर्ने मानिसहरूको कुरामा"),
    PLACEMENT_AREA_8("the things that change you without asking permission", "अनुमति नमागी तपाईंलाई बदल्ने कुराहरूमा"),
    PLACEMENT_AREA_9("what you believe and who taught you", "तपाईं के विश्वास गर्नुहुन्छ र कसले सिकायो भन्ने कुरामा"),
    PLACEMENT_AREA_10("what you do in the world and what it is worth", "संसारमा तपाईं के गर्नुहुन्छ र त्यसको मूल्य के छ भन्ने कुरामा"),
    PLACEMENT_AREA_11("the people around you and what comes back from them", "वरिपरिका मानिसहरू र तिनीहरूबाट फर्केर आउने कुराहरूमा"),
    PLACEMENT_AREA_12("what you let go of, and what you do alone", "तपाईंले छाड्ने कुरा र एक्लै गर्ने कामको कुरामा"),
    PLACEMENT_AREA_GENERAL("the ordinary shape of your days", "तपाईंका दिनहरूको सामान्य लयमा"),
}
