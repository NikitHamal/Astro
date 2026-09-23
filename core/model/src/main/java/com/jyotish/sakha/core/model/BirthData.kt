package com.jyotish.sakha.core.model

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKey
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringResources
import java.time.LocalDateTime

/**
 * Gender options for astrological chart analysis.
 * Used for gender-specific interpretations in certain astrological traditions.
 */
enum class Gender(val stringKey: StringKeyInterface) {
    MALE(StringKey.GENDER_MALE),
    FEMALE(StringKey.GENDER_FEMALE),
    OTHER(StringKey.GENDER_OTHER);

    val displayName: String get() = stringKey.en

    fun getLocalizedName(language: Language): String {
        return StringResources.get(stringKey, language)
    }

    companion object {
        fun fromString(value: String?): Gender {
            return entries.find { it.name.equals(value, ignoreCase = true) }
                ?: entries.find { it.displayName.equals(value, ignoreCase = true) }
                ?: OTHER
        }
    }
}

/**
 * Birth data for chart calculation
 */
data class BirthData(
    val name: String,
    val dateTime: LocalDateTime,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val location: String,
    val gender: Gender = Gender.OTHER
) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be between -90 and 90 degrees" }
        require(longitude in -180.0..180.0) { "Longitude must be between -180 and 180 degrees" }
    }
}
