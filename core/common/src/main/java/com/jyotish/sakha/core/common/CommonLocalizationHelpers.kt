package com.jyotish.sakha.core.common

/**
 * Get localized day name (ISO 8601: 1 = Monday .. 7 = Sunday).
 */
fun getDayName(dayOfWeek: Int, language: Language): String {
    return when (dayOfWeek) {
        1 -> StringResources.get(StringKeyMatch.DAY_MONDAY, language)
        2 -> StringResources.get(StringKeyMatch.DAY_TUESDAY, language)
        3 -> StringResources.get(StringKeyMatch.DAY_WEDNESDAY, language)
        4 -> StringResources.get(StringKeyMatch.DAY_THURSDAY, language)
        5 -> StringResources.get(StringKeyMatch.DAY_FRIDAY, language)
        6 -> StringResources.get(StringKeyMatch.DAY_SATURDAY, language)
        7 -> StringResources.get(StringKeyMatch.DAY_SUNDAY, language)
        else -> StringResources.get(StringKeyMatch.MISC_UNKNOWN, language)
    }
}
