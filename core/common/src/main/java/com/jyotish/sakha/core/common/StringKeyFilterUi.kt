package com.jyotish.sakha.core.common

/**
 * Strings for the shared filter control.
 *
 * One file, one subject: every screen that narrows a list now speaks through
 * [com.jyotish.sakha.ui.components.common.JyotishFilterSheet], so the words it
 * says belong in one place rather than being re-translated per screen.
 */
enum class StringKeyFilterUi(
    override val en: String,
    override val ne: String
) : StringKeyInterface {

    FILTER_TITLE("Filter", "फिल्टर"),
    FILTER_OPEN("Open filters", "फिल्टर खोल्नुहोस्"),
    FILTER_ALL("All", "सबै"),
    FILTER_CLEAR("Clear", "हटाउनुहोस्"),
    FILTER_SHOWING("Showing %s", "%s देखाइँदै"),
    FILTER_NONE_MATCH("Nothing matches this filter.", "यो फिल्टरसँग केही मिल्दैन।"),
    FILTER_NONE_MATCH_HINT("Clear it to see everything again.", "सबै हेर्न फिल्टर हटाउनुहोस्।"),
}
