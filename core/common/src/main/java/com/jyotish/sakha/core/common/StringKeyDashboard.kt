package com.jyotish.sakha.core.common

/**
 * Strings for the Dashboard tab and for the feature finder on Home.
 *
 * Kept in its own file rather than appended to [StringKey] so the whole
 * de-cluttering change is one file to read and one file to drop.
 */
enum class StringKeyDashboard(
    override val en: String,
    override val ne: String
) : StringKeyInterface {

    // ============================================
    // TAB + PAGE FRAME
    // ============================================
    TAB_DASHBOARD("Dashboard", "ड्यासबोर्ड"),
    DASH_EYEBROW("Everything this chart says", "यो कुण्डलीले भन्ने सबै"),
    DASH_INTRO(
        "One card per finding, each one tappable for the full screen behind it.",
        "प्रत्येक निष्कर्षको एउटा कार्ड, प्रत्येकलाई थिचेर पछाडिको पूरा स्क्रिन खोल्न सकिन्छ।"
    ),
    DASH_EMPTY_TITLE("No chart selected", "कुनै कुण्डली छानिएको छैन"),
    DASH_EMPTY_DESC(
        "Create a birth chart and every finding in the app collects here.",
        "जन्म कुण्डली बनाउनुहोस्, एपका सबै निष्कर्षहरू यहीँ जम्मा हुन्छन्।"
    ),
    DASH_ERROR_TITLE("Could not read this chart", "यो कुण्डली पढ्न सकिएन"),
    DASH_RETRY("Try again", "फेरि प्रयास गर्नुहोस्"),

    // ============================================
    // CARD 1 — CURRENT PERIOD
    // ============================================
    DASH_NOW_TITLE("Running period", "चलिरहेको अवधि"),
    DASH_NOW_MAHA("Mahadasha", "महादशा"),
    DASH_NOW_ANTAR("Antardasha", "अन्तर्दशा"),
    DASH_NOW_PRATYANTAR("Pratyantardasha", "प्रत्यन्तर्दशा"),
    DASH_NOW_ELAPSED("Mahadasha elapsed", "महादशा बितेको"),
    DASH_NOW_NONE("No period is running for this date.", "यो मितिका लागि कुनै अवधि चलिरहेको छैन।"),

    // ============================================
    // CARD 2 — CHART SIGNATURE
    // ============================================
    DASH_SIGNATURE_TITLE("Chart signature", "कुण्डलीको हस्ताक्षर"),
    DASH_SIG_LAGNA("Ascendant", "लग्न"),
    DASH_SIG_MOON("Moon nakshatra", "चन्द्र नक्षत्र"),
    DASH_SIG_SUN("Sun sign", "सूर्य राशि"),
    DASH_SIG_PADA("pada %d", "पाद %d"),

    // ============================================
    // CARD 3 — YOGAS
    // ============================================
    DASH_YOGA_TITLE("Yogas in this chart", "यस कुण्डलीका योगहरू"),
    DASH_YOGA_TOTAL("Combinations found", "फेला परेका संयोजन"),
    DASH_YOGA_SUPPORTIVE("Supportive", "सहयोगी"),
    DASH_YOGA_CHALLENGING("Challenging", "चुनौतीपूर्ण"),
    DASH_YOGA_STRONGEST("Strongest", "सबैभन्दा बलियो"),
    DASH_YOGA_NONE("No yogas were formed in this chart.", "यस कुण्डलीमा कुनै योग बनेको छैन।"),

    // ============================================
    // CARD 4 — PLANETARY STRENGTH
    // ============================================
    DASH_BALA_TITLE("Planetary strength", "ग्रह बल"),
    DASH_BALA_OVERALL("Overall Shadbala", "समग्र षड्बल"),
    DASH_BALA_STRONGEST("Strongest planet", "सबैभन्दा बलियो ग्रह"),
    DASH_BALA_WEAKEST("Weakest planet", "सबैभन्दा कमजोर ग्रह"),
    DASH_BALA_COUNTS("{0} of {1} planets meet their required strength", "{1} मध्ये {0} ग्रहले आवश्यक बल पुर्‍याएका छन्"),

    // ============================================
    // CARD 5 — ASHTAKAVARGA
    // ============================================
    DASH_AV_TITLE("Ashtakavarga bindus", "अष्टकवर्ग बिन्दु"),
    DASH_AV_TOTAL("Total bindus", "जम्मा बिन्दु"),
    DASH_AV_BEST("Best sign", "उत्तम राशि"),
    DASH_AV_WEAKEST("Weakest sign", "कमजोर राशि"),
    DASH_AV_BINDUS("%d bindus", "%d बिन्दु"),

    // ============================================
    // CARD 6 — CAUTIONS
    // ============================================
    DASH_CAUTION_TITLE("Standing cautions", "ध्यान दिनुपर्ने कुरा"),
    DASH_CAUTION_MANGLIK("Manglik dosha", "मंगल दोष"),
    DASH_CAUTION_SADE_SATI("Sade Sati", "साढेसाती"),
    DASH_CAUTION_KAAL_SARPA("Kaal Sarpa yoga", "कालसर्प योग"),
    DASH_CAUTION_PRESENT("Present", "छ"),
    DASH_CAUTION_ABSENT("Not present", "छैन"),
    DASH_CAUTION_ACTIVE("Running", "चलिरहेको"),
    DASH_CAUTION_CLEAR("Nothing is flagged against this chart.", "यस कुण्डलीमा केही पनि चिन्ह लगाइएको छैन।"),
    DASH_CAUTION_REMEDY_HINT("Remedies for all three are on the Remedies screen.", "तीनवटैका उपायहरू उपाय स्क्रिनमा छन्।"),

    // ============================================
    // FEATURE FINDER (HOME)
    // ============================================
    FINDER_HINT("Search %d tools", "%d उपकरण खोज्नुहोस्"),
    FINDER_CLEAR("Clear search", "खोज खाली गर्नुहोस्"),
    FINDER_RESULTS("Matches", "मिल्ने"),
    FINDER_EMPTY("Nothing matches \"%s\".", "\"%s\" सँग केही मिलेन।"),
    FINDER_EMPTY_HINT(
        "Try a planet, a house, or a word from what you are looking for.",
        "ग्रह, भाव, वा खोजिरहनुभएको कुराको कुनै शब्द प्रयास गर्नुहोस्।"
    ),

    // ============================================
    // HOME TIMELINE CARD
    // ============================================
    DASHA_MAHA("Maha Dasha", "महा दशा"),
    DASHA_LEFT("%1\$s%%, %2\$s left", "%1\$s%%, %2\$s बाँकी"),
    DASHA_ENDING("%1\$s%%, ending", "%1\$s%%, सकिँदै"),
    UNIT_YEAR_SHORT("y", "व"),
    UNIT_MONTH_SHORT("m", "म"),
    UNIT_DAY_SHORT("d", "दि");
}
