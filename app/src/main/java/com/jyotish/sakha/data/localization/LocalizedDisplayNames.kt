package com.jyotish.sakha.core.common

import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign
import com.jyotish.sakha.data.preferences.ThemeMode
import com.jyotish.sakha.ephemeris.remedy.*
import com.jyotish.sakha.ephemeris.remedy.RemediesCalculator
import com.jyotish.sakha.core.model.Yoni
import com.jyotish.sakha.ephemeris.panchanga.Tithi
import com.jyotish.sakha.ephemeris.panchanga.TithiGroup
import com.jyotish.sakha.ephemeris.panchanga.Yoga as NityaYoga
import com.jyotish.sakha.ephemeris.panchanga.YogaNature
import com.jyotish.sakha.ephemeris.panchanga.Karana
import com.jyotish.sakha.ephemeris.panchanga.KaranaType
import com.jyotish.sakha.ephemeris.panchanga.Vara
import com.jyotish.sakha.ephemeris.panchanga.Paksha
import com.jyotish.sakha.ephemeris.StrengthRating
import com.jyotish.sakha.ephemeris.KakshaTransitCalculator
import com.jyotish.sakha.ephemeris.UpachayaLevel
import com.jyotish.sakha.ephemeris.TransitQuality as UpachayaTransitQuality
import com.jyotish.sakha.ephemeris.TransitReference
import com.jyotish.sakha.ephemeris.HouseStrength
import com.jyotish.sakha.core.common.StringKeyAdvanced
import com.jyotish.sakha.ephemeris.RetrogradeCombustionCalculator
import com.jyotish.sakha.ephemeris.yoga.YogaCategory
import com.jyotish.sakha.ephemeris.yoga.YogaStrength
import com.jyotish.sakha.ephemeris.remedy.RemedyCategory

/**
 * Extension functions for localized display names of various enums
 *
 * This provides a centralized way to get localized names for all enums
 * used throughout the app without modifying the original enum classes.
 */

/**
 * Get localized display name for Planet
 */
fun Planet.getLocalizedName(language: Language): String {
    return when (this) {
        Planet.SUN -> StringResources.get(StringKey.PLANET_SUN, language)
        Planet.MOON -> StringResources.get(StringKey.PLANET_MOON, language)
        Planet.MERCURY -> StringResources.get(StringKey.PLANET_MERCURY, language)
        Planet.VENUS -> StringResources.get(StringKey.PLANET_VENUS, language)
        Planet.MARS -> StringResources.get(StringKey.PLANET_MARS, language)
        Planet.JUPITER -> StringResources.get(StringKey.PLANET_JUPITER, language)
        Planet.SATURN -> StringResources.get(StringKey.PLANET_SATURN, language)
        Planet.RAHU -> StringResources.get(StringKey.PLANET_RAHU, language)
        Planet.KETU -> StringResources.get(StringKey.PLANET_KETU, language)
        Planet.TRUE_NODE -> StringResources.get(StringKey.PLANET_RAHU, language) // Reuse Rahu key for now or add TRa
        Planet.URANUS -> StringResources.get(StringKey.PLANET_URANUS, language)
        Planet.NEPTUNE -> StringResources.get(StringKey.PLANET_NEPTUNE, language)
        Planet.PLUTO -> StringResources.get(StringKey.PLANET_PLUTO, language)
    }
}

/**
 * Get localized display name for ZodiacSign
 */
fun ZodiacSign.getLocalizedName(language: Language): String {
    return when (this) {
        ZodiacSign.ARIES -> StringResources.get(StringKey.SIGN_ARIES, language)
        ZodiacSign.TAURUS -> StringResources.get(StringKey.SIGN_TAURUS, language)
        ZodiacSign.GEMINI -> StringResources.get(StringKey.SIGN_GEMINI, language)
        ZodiacSign.CANCER -> StringResources.get(StringKey.SIGN_CANCER, language)
        ZodiacSign.LEO -> StringResources.get(StringKey.SIGN_LEO, language)
        ZodiacSign.VIRGO -> StringResources.get(StringKey.SIGN_VIRGO, language)
        ZodiacSign.LIBRA -> StringResources.get(StringKey.SIGN_LIBRA, language)
        ZodiacSign.SCORPIO -> StringResources.get(StringKey.SIGN_SCORPIO, language)
        ZodiacSign.SAGITTARIUS -> StringResources.get(StringKey.SIGN_SAGITTARIUS, language)
        ZodiacSign.CAPRICORN -> StringResources.get(StringKey.SIGN_CAPRICORN, language)
        ZodiacSign.AQUARIUS -> StringResources.get(StringKey.SIGN_AQUARIUS, language)
        ZodiacSign.PISCES -> StringResources.get(StringKey.SIGN_PISCES, language)
    }
}

/**
 * Get localized display name for Nakshatra
 */
fun Nakshatra.getLocalizedName(language: Language): String {
    return when (this) {
        Nakshatra.ASHWINI -> StringResources.get(StringKey.NAKSHATRA_ASHWINI, language)
        Nakshatra.BHARANI -> StringResources.get(StringKey.NAKSHATRA_BHARANI, language)
        Nakshatra.KRITTIKA -> StringResources.get(StringKey.NAKSHATRA_KRITTIKA, language)
        Nakshatra.ROHINI -> StringResources.get(StringKey.NAKSHATRA_ROHINI, language)
        Nakshatra.MRIGASHIRA -> StringResources.get(StringKey.NAKSHATRA_MRIGASHIRA, language)
        Nakshatra.ARDRA -> StringResources.get(StringKey.NAKSHATRA_ARDRA, language)
        Nakshatra.PUNARVASU -> StringResources.get(StringKey.NAKSHATRA_PUNARVASU, language)
        Nakshatra.PUSHYA -> StringResources.get(StringKey.NAKSHATRA_PUSHYA, language)
        Nakshatra.ASHLESHA -> StringResources.get(StringKey.NAKSHATRA_ASHLESHA, language)
        Nakshatra.MAGHA -> StringResources.get(StringKey.NAKSHATRA_MAGHA, language)
        Nakshatra.PURVA_PHALGUNI -> StringResources.get(StringKey.NAKSHATRA_PURVA_PHALGUNI, language)
        Nakshatra.UTTARA_PHALGUNI -> StringResources.get(StringKey.NAKSHATRA_UTTARA_PHALGUNI, language)
        Nakshatra.HASTA -> StringResources.get(StringKey.NAKSHATRA_HASTA, language)
        Nakshatra.CHITRA -> StringResources.get(StringKey.NAKSHATRA_CHITRA, language)
        Nakshatra.SWATI -> StringResources.get(StringKey.NAKSHATRA_SWATI, language)
        Nakshatra.VISHAKHA -> StringResources.get(StringKey.NAKSHATRA_VISHAKHA, language)
        Nakshatra.ANURADHA -> StringResources.get(StringKey.NAKSHATRA_ANURADHA, language)
        Nakshatra.JYESHTHA -> StringResources.get(StringKey.NAKSHATRA_JYESHTHA, language)
        Nakshatra.MULA -> StringResources.get(StringKey.NAKSHATRA_MULA, language)
        Nakshatra.PURVA_ASHADHA -> StringResources.get(StringKey.NAKSHATRA_PURVA_ASHADHA, language)
        Nakshatra.UTTARA_ASHADHA -> StringResources.get(StringKey.NAKSHATRA_UTTARA_ASHADHA, language)
        Nakshatra.SHRAVANA -> StringResources.get(StringKey.NAKSHATRA_SHRAVANA, language)
        Nakshatra.DHANISHTHA -> StringResources.get(StringKey.NAKSHATRA_DHANISHTHA, language)
        Nakshatra.SHATABHISHA -> StringResources.get(StringKey.NAKSHATRA_SHATABHISHA, language)
        Nakshatra.PURVA_BHADRAPADA -> StringResources.get(StringKey.NAKSHATRA_PURVA_BHADRAPADA, language)
        Nakshatra.UTTARA_BHADRAPADA -> StringResources.get(StringKey.NAKSHATRA_UTTARA_BHADRAPADA, language)
        Nakshatra.REVATI -> StringResources.get(StringKey.NAKSHATRA_REVATI, language)
    }
}

// ============================================
// PANCHANGA EXTENSIONS
// ============================================

/**
 * Get localized display name for Tithi
 */
fun Tithi.getLocalizedName(language: Language): String {
    return when (language) {
        Language.ENGLISH -> this.displayName
        Language.NEPALI -> this.sanskrit
    }
}

/**
 * Get localized display name for TithiGroup
 */
fun TithiGroup.getLocalizedName(language: Language): String {
    return when (language) {
        Language.ENGLISH -> this.displayName
        Language.NEPALI -> when (this) {
            TithiGroup.NANDA -> "नन्दा"
            TithiGroup.BHADRA -> "भद्रा"
            TithiGroup.JAYA -> "जया"
            TithiGroup.RIKTA -> "रिक्ता"
            TithiGroup.PURNA -> "पूर्णा"
        }
    }
}

/**
 * Get localized nature description for TithiGroup
 */
fun TithiGroup.getLocalizedNature(language: Language): String {
    return when (language) {
        Language.ENGLISH -> this.nature
        Language.NEPALI -> when (this) {
            TithiGroup.NANDA -> "आनन्दमय"
            TithiGroup.BHADRA -> "शुभ"
            TithiGroup.JAYA -> "विजयी"
            TithiGroup.RIKTA -> "रिक्त"
            TithiGroup.PURNA -> "पूर्ण"
        }
    }
}

/**
 * Get localized display name for YogaNature
 */
fun YogaNature.getLocalizedName(language: Language): String {
    return when (language) {
        Language.ENGLISH -> this.displayName
        Language.NEPALI -> when (this) {
            YogaNature.AUSPICIOUS -> "शुभ"
            YogaNature.INAUSPICIOUS -> "अशुभ"
            YogaNature.MIXED -> "मिश्रित"
        }
    }
}

/**
 * Get localized display name for Karana
 */
fun Karana.getLocalizedName(language: Language): String {
    return when (language) {
        Language.ENGLISH -> this.displayName
        Language.NEPALI -> this.sanskrit
    }
}

/**
 * Get localized display name for KaranaType
 */
fun KaranaType.getLocalizedName(language: Language): String {
    return when (language) {
        Language.ENGLISH -> this.displayName
        Language.NEPALI -> when (this) {
            KaranaType.FIXED -> "स्थिर"
            KaranaType.MOVABLE -> "चर"
        }
    }
}

/**
 * Get localized display name for Vara
 */
fun Vara.getLocalizedName(language: Language): String {
    return when (language) {
        Language.ENGLISH -> this.displayName
        Language.NEPALI -> this.sanskrit
    }
}

/**
 * Get localized display name for Paksha
 */
fun Paksha.getLocalizedName(language: Language): String {
    return when (language) {
        Language.ENGLISH -> this.displayName
        Language.NEPALI -> this.sanskrit
    }
}

/**
 * Get localized display name for Gender
 */
fun Gender.getLocalizedName(language: Language): String {
    return when (this) {
        Gender.MALE -> StringResources.get(StringKey.GENDER_MALE, language)
        Gender.FEMALE -> StringResources.get(StringKey.GENDER_FEMALE, language)
        Gender.OTHER -> StringResources.get(StringKey.GENDER_OTHER, language)
    }
}

/**
 * Get localized display name for HouseSystem
 */
fun HouseSystem.getLocalizedName(language: Language): String {
    return when (this) {
        HouseSystem.PLACIDUS -> StringResources.get(StringKey.HOUSE_PLACIDUS, language)
        HouseSystem.KOCH -> StringResources.get(StringKey.HOUSE_KOCH, language)
        HouseSystem.PORPHYRIUS -> StringResources.get(StringKey.HOUSE_PORPHYRIUS, language)
        HouseSystem.REGIOMONTANUS -> StringResources.get(StringKey.HOUSE_REGIOMONTANUS, language)
        HouseSystem.CAMPANUS -> StringResources.get(StringKey.HOUSE_CAMPANUS, language)
        HouseSystem.EQUAL -> StringResources.get(StringKey.HOUSE_EQUAL, language)
        HouseSystem.WHOLE_SIGN -> StringResources.get(StringKey.HOUSE_WHOLE_SIGN, language)
        HouseSystem.VEHLOW -> StringResources.get(StringKey.HOUSE_VEHLOW, language)
        HouseSystem.MERIDIAN -> StringResources.get(StringKey.HOUSE_MERIDIAN, language)
        HouseSystem.MORINUS -> StringResources.get(StringKey.HOUSE_MORINUS, language)
        HouseSystem.ALCABITUS -> StringResources.get(StringKey.HOUSE_ALCABITUS, language)
    }
}

/**
 * Get localized display name for ThemeMode
 */
fun ThemeMode.getLocalizedName(language: Language): String {
    return when (this) {
        ThemeMode.LIGHT -> StringResources.get(StringKey.THEME_LIGHT, language)
        ThemeMode.DARK -> StringResources.get(StringKey.THEME_DARK, language)
        ThemeMode.SYSTEM -> StringResources.get(StringKey.THEME_SYSTEM, language)
    }
}

/**
 * Get localized description for ThemeMode
 */
fun ThemeMode.getLocalizedDescription(language: Language): String {
    return when (this) {
        ThemeMode.LIGHT -> StringResources.get(StringKey.THEME_LIGHT_DESC, language)
        ThemeMode.DARK -> StringResources.get(StringKey.THEME_DARK_DESC, language)
        ThemeMode.SYSTEM -> StringResources.get(StringKey.THEME_SYSTEM_DESC, language)
    }
}

/**
 * Get localized day name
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

/**
 * Get energy description based on level
 */
fun getEnergyDescription(energy: Int, language: Language): String {
    return when {
        energy >= 9 -> StringResources.get(StringKey.ENERGY_EXCEPTIONAL, language)
        energy >= 8 -> StringResources.get(StringKey.ENERGY_EXCELLENT, language)
        energy >= 7 -> StringResources.get(StringKey.ENERGY_STRONG, language)
        energy >= 6 -> StringResources.get(StringKey.ENERGY_FAVORABLE, language)
        energy >= 5 -> StringResources.get(StringKey.ENERGY_BALANCED, language)
        energy >= 4 -> StringResources.get(StringKey.ENERGY_MODERATE, language)
        energy >= 3 -> StringResources.get(StringKey.ENERGY_LOWER, language)
        energy >= 2 -> StringResources.get(StringKey.ENERGY_CHALLENGING, language)
        else -> StringResources.get(StringKey.ENERGY_REST, language)
    }
}

/**
 * Get Ayanamsa localized name
 */
fun getAyanamsaLocalizedName(ayanamsa: String, language: Language): String {
    return when (ayanamsa.lowercase()) {
        "lahiri" -> StringResources.get(StringKey.AYANAMSA_LAHIRI, language)
        "raman" -> StringResources.get(StringKey.AYANAMSA_RAMAN, language)
        "krishnamurti" -> StringResources.get(StringKey.AYANAMSA_KRISHNAMURTI, language)
        "true chitrapaksha" -> StringResources.get(StringKey.AYANAMSA_TRUE_CHITRAPAKSHA, language)
        else -> ayanamsa
    }
}

/**
 * Format duration with localization
 */
fun formatLocalizedDuration(days: Long, language: Language): String {
    if (days <= 0) return "0d"

    return when {
        days < 7 -> StringResources.get(StringKeyMatch.TIME_DAYS, language, days)
        days < 30 -> {
            val weeks = days / 7
            StringResources.get(StringKeyMatch.TIME_WEEKS, language, weeks)
        }
        days < 365 -> {
            val months = days / 30
            StringResources.get(StringKeyMatch.TIME_MONTHS, language, months)
        }
        else -> {
            val years = days / 365
            StringResources.get(StringKeyMatch.TIME_YEARS, language, years)
        }
    }
}

// ============================================
// YOGA CALCULATOR EXTENSIONS
// ============================================

// YogaCategory and YogaStrength localized names are now handled as member functions 
// in YogaModels.kt. Do not define them here as extensions to avoid ambiguity.

// ============================================
// REMEDIES CALCULATOR EXTENSIONS
// ============================================

/**
 * Get localized display name for PlanetaryStrength
 */
fun PlanetaryStrength.getLocalizedName(language: Language): String {
    return when (this) {
        PlanetaryStrength.VERY_STRONG -> StringResources.get(StringKeyMatch.PLANETARY_STRENGTH_VERY_STRONG, language)
        PlanetaryStrength.STRONG -> StringResources.get(StringKeyMatch.PLANETARY_STRENGTH_STRONG, language)
        PlanetaryStrength.MODERATE -> StringResources.get(StringKeyMatch.PLANETARY_STRENGTH_MODERATE, language)
        PlanetaryStrength.WEAK -> StringResources.get(StringKeyMatch.PLANETARY_STRENGTH_WEAK, language)
        PlanetaryStrength.VERY_WEAK -> StringResources.get(StringKeyMatch.PLANETARY_STRENGTH_VERY_WEAK, language)
        PlanetaryStrength.AFFLICTED -> StringResources.get(StringKeyMatch.PLANETARY_STRENGTH_AFFLICTED, language)
    }
}

/**
 * Get localized display name for Shadbala StrengthRating
 */
fun StrengthRating.getLocalizedName(language: Language): String {
    return when (this) {
        StrengthRating.EXTREMELY_WEAK -> StringResources.get(StringKeyMatch.SHADBALA_EXTREMELY_WEAK, language)
        StrengthRating.WEAK -> StringResources.get(StringKeyMatch.SHADBALA_WEAK, language)
        StrengthRating.BELOW_AVERAGE -> StringResources.get(StringKeyMatch.SHADBALA_BELOW_AVERAGE, language)
        StrengthRating.AVERAGE -> StringResources.get(StringKeyMatch.SHADBALA_AVERAGE, language)
        StrengthRating.ABOVE_AVERAGE -> StringResources.get(StringKeyMatch.SHADBALA_ABOVE_AVERAGE, language)
        StrengthRating.STRONG -> StringResources.get(StringKeyMatch.SHADBALA_STRONG, language)
        StrengthRating.VERY_STRONG -> StringResources.get(StringKeyMatch.SHADBALA_VERY_STRONG, language)
        StrengthRating.EXTREMELY_STRONG -> StringResources.get(StringKeyMatch.SHADBALA_EXTREMELY_STRONG, language)
    }
}

/**
 * Get localized display name for CombustionStatus
 */
fun RetrogradeCombustionCalculator.CombustionStatus.getLocalizedName(language: Language): String {
    return when (this) {
        RetrogradeCombustionCalculator.CombustionStatus.NOT_COMBUST -> StringResources.get(StringKeyAnalysis.COMBUSTION_NOT_COMBUST, language)
        RetrogradeCombustionCalculator.CombustionStatus.APPROACHING -> StringResources.get(StringKeyAnalysis.COMBUSTION_APPROACHING, language)
        RetrogradeCombustionCalculator.CombustionStatus.COMBUST -> StringResources.get(StringKeyAnalysis.COMBUSTION_COMBUST, language)
        RetrogradeCombustionCalculator.CombustionStatus.DEEP_COMBUST -> StringResources.get(StringKeyAnalysis.COMBUSTION_DEEP_COMBUST, language)
        RetrogradeCombustionCalculator.CombustionStatus.CAZIMI -> StringResources.get(StringKeyAnalysis.COMBUSTION_CAZIMI, language)
        RetrogradeCombustionCalculator.CombustionStatus.SEPARATING -> StringResources.get(StringKeyAnalysis.COMBUSTION_SEPARATING, language)
    }
}

/**
 * Get localized display name for RemedyCategory
 */
fun RemedyCategory.getLocalizedName(language: Language): String {
    return when (this) {
        RemedyCategory.GEMSTONE -> StringResources.get(StringKeyMatch.REMEDY_CAT_GEMSTONE, language)
        RemedyCategory.MANTRA -> StringResources.get(StringKeyMatch.REMEDY_CAT_MANTRA, language)
        RemedyCategory.YANTRA -> StringResources.get(StringKeyMatch.REMEDY_CAT_YANTRA, language)
        RemedyCategory.CHARITY -> StringResources.get(StringKeyMatch.REMEDY_CAT_CHARITY, language)
        RemedyCategory.FASTING -> StringResources.get(StringKeyMatch.REMEDY_CAT_FASTING, language)
        RemedyCategory.COLOR -> StringResources.get(StringKeyMatch.REMEDY_CAT_COLOR, language)
        RemedyCategory.METAL -> StringResources.get(StringKeyMatch.REMEDY_CAT_METAL, language)
        RemedyCategory.RUDRAKSHA -> StringResources.get(StringKeyMatch.REMEDY_CAT_RUDRAKSHA, language)
        RemedyCategory.DEITY -> StringResources.get(StringKeyMatch.REMEDY_CAT_DEITY, language)
        RemedyCategory.LIFESTYLE -> StringResources.get(StringKeyMatch.REMEDY_CAT_LIFESTYLE, language)
    }
}

/**
 * Get localized display name for RemedyPriority
 */
fun RemedyPriority.getLocalizedName(language: Language): String {
    return when (this) {
        RemedyPriority.ESSENTIAL -> StringResources.get(StringKeyMatch.REMEDY_PRIORITY_ESSENTIAL, language)
        RemedyPriority.HIGHLY_RECOMMENDED -> StringResources.get(StringKeyMatch.REMEDY_PRIORITY_HIGHLY_RECOMMENDED, language)
        RemedyPriority.RECOMMENDED -> StringResources.get(StringKeyMatch.REMEDY_PRIORITY_RECOMMENDED, language)
        RemedyPriority.OPTIONAL -> StringResources.get(StringKeyMatch.REMEDY_PRIORITY_OPTIONAL, language)
    }
}

/**
 * Get localized display name for PanchMahapurusha recommendation category
 */
fun com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator.RecommendationType.getLocalizedName(language: Language): String {
    return when (this) {
        com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator.RecommendationType.STRENGTHENING -> if (language == Language.NEPALI) "सुदृढीकरण अभ्यास" else "Strengthening Practice"
        com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator.RecommendationType.CAREER -> if (language == Language.NEPALI) "क्यारियर संरेखण" else "Career Alignment"
        com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator.RecommendationType.GEMSTONE -> if (language == Language.NEPALI) "रत्न सिफारिस" else "Gemstone Recommendation"
        com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator.RecommendationType.MANTRA -> if (language == Language.NEPALI) "मन्त्र जप" else "Mantra Recitation"
        com.jyotish.sakha.ephemeris.PanchMahapurushaYogaCalculator.RecommendationType.CHARITY -> if (language == Language.NEPALI) "परोपकारी कार्य" else "Charitable Practice"
    }
}

// ============================================
// MATCHMAKING CALCULATOR EXTENSIONS
// ============================================

// NOTE: Varna, Vashya, Gana, Yoni, Nadi, Rajju, ManglikDosha, and CompatibilityRating
// already have getLocalizedName() and getLocalizedDescription() methods defined
// as member functions in MatchmakingModels.kt. Do not duplicate them here to avoid
// overload resolution ambiguity errors.

/**
 * Get localized display name for Yoni animal
 * This is a utility function since Yoni doesn't have a member function for localized animal names.
 */
fun getYoniLocalizedAnimalName(yoni: Yoni, language: Language): String {
    return yoni.getLocalizedAnimal(language)
}

/**
 * Get localized house signification
 */
fun getHouseSignification(house: Int, language: Language): String {
    return when (house) {
        1 -> StringResources.get(StringKeyMatch.HOUSE_1_SIGNIFICATION, language)
        2 -> StringResources.get(StringKeyMatch.HOUSE_2_SIGNIFICATION, language)
        3 -> StringResources.get(StringKeyMatch.HOUSE_3_SIGNIFICATION, language)
        4 -> StringResources.get(StringKeyMatch.HOUSE_4_SIGNIFICATION, language)
        5 -> StringResources.get(StringKeyMatch.HOUSE_5_SIGNIFICATION, language)
        6 -> StringResources.get(StringKeyMatch.HOUSE_6_SIGNIFICATION, language)
        7 -> StringResources.get(StringKeyMatch.HOUSE_7_SIGNIFICATION, language)
        8 -> StringResources.get(StringKeyMatch.HOUSE_8_SIGNIFICATION, language)
        9 -> StringResources.get(StringKeyMatch.HOUSE_9_SIGNIFICATION, language)
        10 -> StringResources.get(StringKeyMatch.HOUSE_10_SIGNIFICATION, language)
        11 -> StringResources.get(StringKeyMatch.HOUSE_11_SIGNIFICATION, language)
        12 -> StringResources.get(StringKeyMatch.HOUSE_12_SIGNIFICATION, language)
        else -> ""
    }
}

/**
 * Get localized Choghadiya name
 */
fun getChoghadiyaName(choghadiya: String, language: Language): String {
    return when (choghadiya.lowercase()) {
        "amrit" -> StringResources.get(StringKeyMatch.CHOGHADIYA_AMRIT, language)
        "shubh" -> StringResources.get(StringKeyMatch.CHOGHADIYA_SHUBH, language)
        "labh" -> StringResources.get(StringKeyMatch.CHOGHADIYA_LABH, language)
        "char" -> StringResources.get(StringKeyMatch.CHOGHADIYA_CHAR, language)
        "rog" -> StringResources.get(StringKeyMatch.CHOGHADIYA_ROG, language)
        "kaal" -> StringResources.get(StringKeyMatch.CHOGHADIYA_KAAL, language)
        "udveg" -> StringResources.get(StringKeyMatch.CHOGHADIYA_UDVEG, language)
        else -> choghadiya
    }
}

// ============================================
// HOROSCOPE CALCULATOR EXTENSIONS
// ============================================

/**
 * Get localized display name for HoroscopeCalculator.LifeArea
 */
fun com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.getLocalizedName(language: Language): String {
    return when (this) {
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.CAREER -> StringResources.get(StringKey.LIFE_AREA_CAREER, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.LOVE -> StringResources.get(StringKey.LIFE_AREA_LOVE, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.HEALTH -> StringResources.get(StringKey.LIFE_AREA_HEALTH, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.FINANCE -> StringResources.get(StringKey.LIFE_AREA_FINANCE, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.FAMILY -> StringResources.get(StringKey.LIFE_AREA_FAMILY, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.SPIRITUALITY -> StringResources.get(StringKey.LIFE_AREA_SPIRITUALITY, language)
    }
}

/**
 * Get localized full display name (with description) for HoroscopeCalculator.LifeArea
 */
fun com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.getLocalizedFullName(language: Language): String {
    return when (this) {
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.CAREER -> StringResources.get(StringKey.LIFE_AREA_CAREER_FULL, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.LOVE -> StringResources.get(StringKey.LIFE_AREA_LOVE_FULL, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.HEALTH -> StringResources.get(StringKey.LIFE_AREA_HEALTH_FULL, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.FINANCE -> StringResources.get(StringKey.LIFE_AREA_FINANCE_FULL, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.FAMILY -> StringResources.get(StringKey.LIFE_AREA_FAMILY_FULL, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.SPIRITUALITY -> StringResources.get(StringKey.LIFE_AREA_SPIRITUALITY_FULL, language)
    }
}

/**
 * Get localized gemstone name for a planet
 */
fun Planet.getLocalizedGemstoneName(language: Language): String {
    return when (this) {
        Planet.SUN -> StringResources.get(StringKey.GEMSTONE_RUBY, language)
        Planet.MOON -> StringResources.get(StringKey.GEMSTONE_PEARL, language)
        Planet.MARS -> StringResources.get(StringKey.GEMSTONE_RED_CORAL, language)
        Planet.MERCURY -> StringResources.get(StringKey.GEMSTONE_EMERALD, language)
        Planet.JUPITER -> StringResources.get(StringKey.GEMSTONE_YELLOW_SAPPHIRE, language)
        Planet.VENUS -> StringResources.get(StringKey.GEMSTONE_DIAMOND, language)
        Planet.SATURN -> StringResources.get(StringKey.GEMSTONE_BLUE_SAPPHIRE, language)
        Planet.RAHU -> StringResources.get(StringKey.GEMSTONE_HESSONITE, language)
        Planet.KETU -> StringResources.get(StringKey.GEMSTONE_CATS_EYE, language)
        else -> this.displayName
    }
}

/**
 * Get localized direction for a planet
 */
fun Planet.getLocalizedDirection(language: Language): String {
    return when (this) {
        Planet.SUN, Planet.MARS -> StringResources.get(StringKey.LUCKY_DIRECTION_EAST, language)
        Planet.MOON, Planet.KETU -> StringResources.get(StringKey.LUCKY_DIRECTION_NORTHWEST, language)
        Planet.VENUS -> StringResources.get(StringKey.LUCKY_DIRECTION_SOUTHEAST, language)
        Planet.MERCURY -> StringResources.get(StringKey.LUCKY_DIRECTION_NORTH, language)
        Planet.JUPITER -> StringResources.get(StringKey.LUCKY_DIRECTION_NORTHEAST, language)
        Planet.SATURN -> StringResources.get(StringKey.LUCKY_DIRECTION_WEST, language)
        Planet.RAHU -> StringResources.get(StringKey.LUCKY_DIRECTION_SOUTHWEST, language)
        else -> StringResources.get(StringKey.LUCKY_DIRECTION_EAST, language)
    }
}

/**
 * Get localized dasha recommendation for a planet
 */
fun Planet.getLocalizedDashaRecommendation(language: Language): String {
    return when (this) {
        Planet.SUN -> StringResources.get(StringKey.DASHA_REC_SUN, language)
        Planet.MOON -> StringResources.get(StringKey.DASHA_REC_MOON, language)
        Planet.MARS -> StringResources.get(StringKey.DASHA_REC_MARS, language)
        Planet.MERCURY -> StringResources.get(StringKey.DASHA_REC_MERCURY, language)
        Planet.JUPITER -> StringResources.get(StringKey.DASHA_REC_JUPITER, language)
        Planet.VENUS -> StringResources.get(StringKey.DASHA_REC_VENUS, language)
        Planet.SATURN -> StringResources.get(StringKey.DASHA_REC_SATURN, language)
        Planet.RAHU -> StringResources.get(StringKey.DASHA_REC_RAHU, language)
        Planet.KETU -> StringResources.get(StringKey.DASHA_REC_KETU, language)
        else -> ""
    }
}

/**
 * Get localized dasha affirmation for a planet
 */
fun Planet.getLocalizedDashaAffirmation(language: Language): String {
    return when (this) {
        Planet.SUN -> StringResources.get(StringKey.DASHA_AFF_SUN, language)
        Planet.MOON -> StringResources.get(StringKey.DASHA_AFF_MOON, language)
        Planet.MARS -> StringResources.get(StringKey.DASHA_AFF_MARS, language)
        Planet.MERCURY -> StringResources.get(StringKey.DASHA_AFF_MERCURY, language)
        Planet.JUPITER -> StringResources.get(StringKey.DASHA_AFF_JUPITER, language)
        Planet.VENUS -> StringResources.get(StringKey.DASHA_AFF_VENUS, language)
        Planet.SATURN -> StringResources.get(StringKey.DASHA_AFF_SATURN, language)
        Planet.RAHU -> StringResources.get(StringKey.DASHA_AFF_RAHU, language)
        Planet.KETU -> StringResources.get(StringKey.DASHA_AFF_KETU, language)
        else -> ""
    }
}

/**
 * Get localized caution for a planet (if applicable)
 */
fun Planet.getLocalizedCaution(language: Language): String? {
    return when (this) {
        Planet.SATURN -> StringResources.get(StringKey.CAUTION_SATURN, language)
        Planet.MARS -> StringResources.get(StringKey.CAUTION_MARS, language)
        Planet.RAHU -> StringResources.get(StringKey.CAUTION_RAHU, language)
        Planet.KETU -> StringResources.get(StringKey.CAUTION_KETU, language)
        else -> null
    }
}

/**
 * Get localized lucky color by element
 */
fun getLocalizedElementColor(element: String, language: Language): String {
    return when (element.lowercase()) {
        "fire" -> StringResources.get(StringKey.LUCKY_COLOR_FIRE, language)
        "earth" -> StringResources.get(StringKey.LUCKY_COLOR_EARTH, language)
        "air" -> StringResources.get(StringKey.LUCKY_COLOR_AIR, language)
        "water" -> StringResources.get(StringKey.LUCKY_COLOR_WATER, language)
        else -> StringResources.get(StringKey.LUCKY_COLOR_EARTH, language)
    }
}

/**
 * Get localized element recommendation
 */
fun getLocalizedElementRecommendation(element: String, language: Language): String {
    return when (element.lowercase()) {
        "fire" -> StringResources.get(StringKey.ELEMENT_REC_FIRE, language)
        "earth" -> StringResources.get(StringKey.ELEMENT_REC_EARTH, language)
        "air" -> StringResources.get(StringKey.ELEMENT_REC_AIR, language)
        "water" -> StringResources.get(StringKey.ELEMENT_REC_WATER, language)
        else -> StringResources.get(StringKey.ELEMENT_REC_EARTH, language)
    }
}

/**
 * Get localized life area recommendation
 */
fun com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.getLocalizedRecommendation(language: Language): String {
    return when (this) {
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.CAREER -> StringResources.get(StringKey.AREA_REC_CAREER, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.LOVE -> StringResources.get(StringKey.AREA_REC_LOVE, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.HEALTH -> StringResources.get(StringKey.AREA_REC_HEALTH, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.FINANCE -> StringResources.get(StringKey.AREA_REC_FINANCE, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.FAMILY -> StringResources.get(StringKey.AREA_REC_FAMILY, language)
        com.jyotish.sakha.ephemeris.HoroscopeCalculator.LifeArea.SPIRITUALITY -> StringResources.get(StringKey.AREA_REC_SPIRITUALITY, language)
    }
}

/**
 * Get localized name for Kaksha Transit quality
 */
fun KakshaTransitCalculator.KakshaQuality.getLocalizedName(language: Language): String {
    return when (this) {
        KakshaTransitCalculator.KakshaQuality.EXCELLENT -> StringResources.get(StringKeyAdvanced.KAKSHYA_QUALITY_EXCELLENT, language)
        KakshaTransitCalculator.KakshaQuality.GOOD -> StringResources.get(StringKeyAdvanced.KAKSHYA_QUALITY_GOOD, language)
        KakshaTransitCalculator.KakshaQuality.MODERATE -> StringResources.get(StringKeyAdvanced.KAKSHYA_QUALITY_MODERATE, language)
        KakshaTransitCalculator.KakshaQuality.POOR -> StringResources.get(StringKeyAdvanced.KAKSHYA_QUALITY_POOR, language)
    }
}

/**
 * Get localized name for Upachaya Transit level
 */
fun UpachayaLevel.getLocalizedName(language: Language): String {
    return when (this) {
        UpachayaLevel.EXCEPTIONAL -> StringResources.get(StringKeyAnalysis.STRENGTH_EXCELLENT, language)
        UpachayaLevel.HIGH -> StringResources.get(StringKeyAnalysis.STRENGTH_STRONG, language)
        UpachayaLevel.MODERATE -> StringResources.get(StringKeyAnalysis.STRENGTH_AVERAGE, language)
        UpachayaLevel.LOW -> StringResources.get(StringKeyAnalysis.STRENGTH_WEAK, language)
    }
}

/**
 * Get localized name for Upachaya Transit quality
 */
fun UpachayaTransitQuality.getLocalizedName(language: Language): String {
    return when (this) {
        UpachayaTransitQuality.EXCELLENT -> StringResources.get(StringKeyAnalysis.QUALITY_EXCELLENT, language)
        UpachayaTransitQuality.GOOD -> StringResources.get(StringKeyAnalysis.QUALITY_GOOD, language)
        UpachayaTransitQuality.FAVORABLE -> StringResources.get(StringKeyAnalysis.UI_FAVORABLE_PERIOD, language)
        UpachayaTransitQuality.NEUTRAL -> StringResources.get(StringKeyAnalysis.QUALITY_NEUTRAL, language)
    }
}

/**
 * Get localized name for Transit Reference
 */
fun TransitReference.getLocalizedName(language: Language): String {
    return when (this) {
        TransitReference.MOON -> StringResources.get(StringKeyAnalysis.UI_FROM_MOON, language)
        TransitReference.LAGNA -> StringResources.get(StringKeyAnalysis.UI_FROM_LAGNA, language)
    }
}

/**
 * Get localized name for House Strength
 */
fun HouseStrength.getLocalizedName(language: Language): String {
    return when (this) {
        HouseStrength.VERY_STRONG -> StringResources.get(StringKeyAnalysis.STRENGTH_VERY_STRONG, language)
        HouseStrength.STRONG -> StringResources.get(StringKeyAnalysis.STRENGTH_STRONG, language)
        HouseStrength.MODERATE -> StringResources.get(StringKeyAnalysis.STRENGTH_AVERAGE, language)
        HouseStrength.MILD -> StringResources.get(StringKeyAnalysis.STRENGTH_BELOW_AVERAGE, language)
        HouseStrength.INACTIVE -> StringResources.get(StringKeyAnalysis.UI_NONE, language)
    }
}


