package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyMatch
import com.jyotish.sakha.core.common.StringKeyYogaDesc
import com.jyotish.sakha.core.common.StringKeyYogaExpanded
import com.jyotish.sakha.core.common.StringResources
import com.jyotish.sakha.core.model.Planet

/**
 * Yoga Localization - Localization utilities for Yoga names and effects
 *
 * Centralizes all localization logic for yoga-related text including:
 * - Yoga names (English and Sanskrit)
 * - Yoga effects descriptions
 * - House significations
 *
 * @author JyotishSakha
 */
object YogaLocalization {

    /**
     * Get localized house significations
     */
    fun getLocalizedHouseSignifications(house: Int, language: Language): String {
        val key = when (house) {
            1 -> StringKeyMatch.HOUSE_1_SIGNIFICATION
            2 -> StringKeyMatch.HOUSE_2_SIGNIFICATION
            3 -> StringKeyMatch.HOUSE_3_SIGNIFICATION
            4 -> StringKeyMatch.HOUSE_4_SIGNIFICATION
            5 -> StringKeyMatch.HOUSE_5_SIGNIFICATION
            6 -> StringKeyMatch.HOUSE_6_SIGNIFICATION
            7 -> StringKeyMatch.HOUSE_7_SIGNIFICATION
            8 -> StringKeyMatch.HOUSE_8_SIGNIFICATION
            9 -> StringKeyMatch.HOUSE_9_SIGNIFICATION
            10 -> StringKeyMatch.HOUSE_10_SIGNIFICATION
            11 -> StringKeyMatch.HOUSE_11_SIGNIFICATION
            12 -> StringKeyMatch.HOUSE_12_SIGNIFICATION
            else -> return StringResources.get(StringKeyMatch.VARIOUS_ACTIVITIES, language)
        }
        return StringResources.get(key, language)
    }

    /**
     * Get localized yoga name from a Yoga object
     */
    fun getLocalizedYogaName(yoga: Yoga, language: Language): String {
        yoga.nameKey?.let { key ->
            if (key == StringKeyYogaExpanded.YOGA_VARGOTTAMA_SPEC && yoga.planets.isNotEmpty()) {
                return StringResources.get(key, language, yoga.planets.first().getLocalizedName(language))
            }
            if (yoga.category == YogaCategory.BHAVA_YOGA && yoga.houses.isNotEmpty()) {
                val lordName = StringResources.get(getLordKey(yoga.planets.firstOrNull()), language)
                val houseName = StringResources.get(com.jyotish.sakha.core.common.StringKeyMatch.HOUSE_LABEL, language, yoga.houses.first())
                return StringResources.get(key, language, lordName, houseName)
            }
            if (yoga.category == YogaCategory.CONJUNCTION_YOGA && yoga.planets.size >= 2) {
                val planetNames = yoga.planets.map { it.getLocalizedName(language) }
                val keyToUse = when (yoga.planets.size) {
                    2 -> StringKeyYogaExpanded.YOGA_CONJUNCTION_2_PLANETS
                    3 -> StringKeyYogaExpanded.YOGA_CONJUNCTION_3_PLANETS
                    else -> StringKeyYogaExpanded.YOGA_CONJUNCTION_4_PLANETS
                }
                return when (yoga.planets.size) {
                    2 -> StringResources.get(keyToUse, language, planetNames[0], planetNames[1])
                    3 -> StringResources.get(keyToUse, language, planetNames[0], planetNames[1], planetNames[2])
                    4 -> StringResources.get(keyToUse, language, planetNames[0], planetNames[1], planetNames[2], planetNames[3])
                    else -> yoga.name
                }
            }
            return StringResources.get(key, language)
        }
        return getLocalizedYogaName(yoga.name, language)
    }

    /**
     * Get localized yoga description
     */
    fun getLocalizedYogaDescription(yoga: Yoga, language: Language): String {
        if (usesSourceEnglish(language) && yoga.description.isNotBlank()) return yoga.description
        yoga.descriptionKey?.let { return StringResources.get(it, language) }
        // Most yogas carry no descriptionKey, so without the name table below a Nepali
        // reader would be handed the evaluator's English sentence.
        return getLocalizedYogaDescription(yoga.name, language).ifEmpty { yoga.description }
    }

    /**
     * Get localized yoga effects
     */
    fun getLocalizedYogaEffects(yoga: Yoga, language: Language): String {
        if (usesSourceEnglish(language) && yoga.effects.isNotBlank()) return yoga.effects
        yoga.effectsKey?.let { key ->
            if (yoga.category == YogaCategory.BHAVA_YOGA && yoga.houses.isNotEmpty()) {
                val lordHouse = StringResources.get(
                    StringKeyMatch.HOUSE_LABEL,
                    language,
                    getHouseFromLord(yoga.planets.firstOrNull(), yoga.name)
                )
                val houseName = StringResources.get(StringKeyMatch.HOUSE_LABEL, language, yoga.houses.first())
                return StringResources.get(key, language, lordHouse, houseName)
            }
            return StringResources.get(key, language)
        }
        return getLocalizedYogaEffects(yoga.name, language).ifEmpty { yoga.effects }
    }

    /**
     * The evaluators write the English interpretation themselves, at the point where
     * they know the chart: which planets, which houses, whether the yoga is cancelled.
     * The string keys below are a translation table, and a lossy one — they were written
     * as keyword lists and they cannot see the chart at all. So for English we read what
     * the evaluator wrote and leave the table to do the job it is actually for.
     */
    private fun usesSourceEnglish(language: Language): Boolean =
        language == Language.ENGLISH

    private fun getLordKey(planet: Planet?): com.jyotish.sakha.core.common.StringKeyInterface {
        return when (planet) {
            Planet.SUN -> StringKeyYogaExpanded.LORD_1 // Simplified mapping, ideally should be house-based
            Planet.MOON -> StringKeyYogaExpanded.LORD_4
            Planet.MARS -> StringKeyYogaExpanded.LORD_1
            Planet.MERCURY -> StringKeyYogaExpanded.LORD_3
            Planet.JUPITER -> StringKeyYogaExpanded.LORD_9
            Planet.VENUS -> StringKeyYogaExpanded.LORD_2
            Planet.SATURN -> StringKeyYogaExpanded.LORD_10
            else -> com.jyotish.sakha.core.common.StringKeyMatch.REPORT_PLANET
        }
    }
    
    /**
     * Get the house number ruled by a planet for a specific chart.
     * Since we don't have the chart here, we attempt to extract it from the yoga name
     * which was originally generated as "Lord of X in House Y"
     */
    private fun getHouseFromLord(planet: Planet?, yogaName: String): Int {
        // Extract from "Lord of X in House Y"
        return yogaName.substringAfter("Lord of ").substringBefore(" in").toIntOrNull() ?: 1
    }

    /**
     * Get localized yoga name from the yoga's English name
     */
    fun getLocalizedYogaName(englishName: String, language: Language): String {
        val key = when {
            englishName.contains("Kendra-Trikona Raja") -> StringKeyMatch.YOGA_KENDRA_TRIKONA
            englishName.contains("Parivartana Raja") -> StringKeyMatch.YOGA_PARIVARTANA
            englishName.contains("Viparita Raja") -> StringKeyMatch.YOGA_VIPARITA
            englishName.contains("Neecha Bhanga Raja") -> StringKeyMatch.YOGA_NEECHA_BHANGA
            englishName.contains("Maha Raja") -> StringKeyMatch.YOGA_MAHA_RAJA
            englishName.contains("Lakshmi") -> StringKeyMatch.YOGA_LAKSHMI
            englishName.contains("Kubera") -> StringKeyMatch.YOGA_KUBERA
            englishName.contains("Chandra-Mangala") -> StringKeyMatch.YOGA_CHANDRA_MANGALA
            englishName.contains("Labha") -> StringKeyMatch.YOGA_LABHA
            englishName.contains("Ruchaka") -> StringKeyMatch.YOGA_RUCHAKA
            englishName.contains("Bhadra") -> StringKeyMatch.YOGA_BHADRA
            englishName.contains("Hamsa") -> StringKeyMatch.YOGA_HAMSA
            englishName.contains("Malavya") -> StringKeyMatch.YOGA_MALAVYA
            englishName.contains("Sasa") -> StringKeyMatch.YOGA_SASA
            englishName.contains("Yava") -> StringKeyMatch.YOGA_YAVA
            englishName.contains("Shringataka") -> StringKeyMatch.YOGA_SHRINGATAKA
            englishName.contains("Gada") -> StringKeyMatch.YOGA_GADA
            englishName.contains("Shakata") -> StringKeyMatch.YOGA_SHAKATA
            englishName.contains("Rajju") -> StringKeyMatch.YOGA_RAJJU
            englishName.contains("Musala") -> StringKeyMatch.YOGA_MUSALA
            englishName.contains("Nala") -> StringKeyMatch.YOGA_NALA
            englishName.contains("Kedara") -> StringKeyMatch.YOGA_KEDARA
            englishName.contains("Shoola") -> StringKeyMatch.YOGA_SHOOLA
            englishName.contains("Yuga") -> StringKeyMatch.YOGA_YUGA
            englishName.contains("Gola") -> StringKeyMatch.YOGA_GOLA
            englishName.contains("Veena") -> StringKeyMatch.YOGA_VEENA
            englishName.contains("Sunafa") -> StringKeyMatch.YOGA_SUNAFA
            englishName.contains("Anafa") -> StringKeyMatch.YOGA_ANAFA
            englishName.contains("Durudhara") -> StringKeyMatch.YOGA_DURUDHARA
            englishName.contains("Gaja-Kesari") -> StringKeyMatch.YOGA_GAJA_KESARI
            englishName.contains("Adhi") -> StringKeyMatch.YOGA_ADHI
            englishName.contains("Vesi") -> StringKeyMatch.YOGA_VESI
            englishName.contains("Vosi") -> StringKeyMatch.YOGA_VOSI
            englishName.contains("Ubhayachari") -> StringKeyMatch.YOGA_UBHAYACHARI
            englishName.contains("Kemadruma") -> StringKeyMatch.YOGA_KEMADRUMA
            englishName.contains("Daridra") -> StringKeyMatch.YOGA_DARIDRA
            englishName.contains("Guru-Chandal") -> StringKeyMatch.YOGA_GURU_CHANDAL
            englishName.contains("Dasa-Mula") -> StringKeyMatch.YOGA_DASA_MULA
            englishName.contains("Vargottama") -> StringKeyMatch.YOGA_VARGOTTAMA_STRENGTH
            englishName.contains("Budha-Aditya") -> StringKeyMatch.YOGA_BUDHA_ADITYA
            englishName.contains("Amala") -> StringKeyMatch.YOGA_AMALA
            englishName.contains("Saraswati") -> StringKeyMatch.YOGA_SARASWATI
            englishName.contains("Parvata") -> StringKeyMatch.YOGA_PARVATA
            englishName.contains("Kahala") -> StringKeyMatch.YOGA_KAHALA
            englishName.contains("Dhana") -> StringKeyMatch.YOGA_CAT_DHANA
            // Grahan and Nodal yogas
            englishName.contains("Surya Grahan") && !englishName.contains("Ketu") -> StringKeyMatch.YOGA_SURYA_GRAHAN
            englishName.contains("Surya-Ketu Grahan") -> StringKeyMatch.YOGA_SURYA_KETU_GRAHAN
            englishName.contains("Chandra Grahan") -> StringKeyMatch.YOGA_CHANDRA_GRAHAN
            englishName.contains("Chandra-Ketu") -> StringKeyMatch.YOGA_CHANDRA_KETU
            englishName.contains("Angarak") -> StringKeyMatch.YOGA_ANGARAK
            englishName.contains("Shrapit") -> StringKeyMatch.YOGA_SHRAPIT
            englishName.contains("Kala Sarpa") -> StringKeyMatch.YOGA_KALA_SARPA
            englishName.contains("Papakartari") -> StringKeyMatch.YOGA_PAPAKARTARI
            englishName.contains("Shubhakartari") -> StringKeyMatch.YOGA_SHUBHAKARTARI
            englishName.contains("Sanyasa") -> StringKeyMatch.YOGA_SANYASA
            englishName.contains("Chamara") -> StringKeyMatch.YOGA_CHAMARA
            englishName.contains("Dharma-Karmadhipati") -> StringKeyMatch.YOGA_DHARMA_KARMADHIPATI
            englishName.contains("Maha Bhagya") -> StringKeyMatch.YOGA_MAHA_BHAGYA
            englishName.contains("Pushkala") -> StringKeyMatch.YOGA_PUSHAKALA
            englishName.contains("Akhanda Samrajya") -> StringKeyMatch.YOGA_AKHANDA_SAMRAJYA
            englishName.contains("Vasumathi") -> StringKeyMatch.YOGA_VASUMATHI
            englishName.contains("Mahalaxmi") -> StringKeyMatch.YOGA_MAHALAXMI
            englishName.contains("Gouri") -> StringKeyYogaExpanded.YOGA_GOURI
            englishName.contains("Bharathi") -> StringKeyYogaExpanded.YOGA_BHARATHI
            englishName.contains("Parijata") -> StringKeyMatch.YOGA_PARIJATA
            englishName.contains("Kusuma") -> StringKeyMatch.YOGA_KUSUMA
            englishName.contains("Indu Lagna") -> StringKeyMatch.YOGA_INDU_LAGNA
            englishName.contains("Sakata Bhanga") -> StringKeyMatch.YOGA_SAKATA_BHANGA
            englishName.contains("Sakata") -> StringKeyMatch.YOGA_SAKATA
            englishName.contains("Kemadruma Bhanga") -> StringKeyMatch.YOGA_KEMADRUMA_BHANGA
            englishName.contains("Vallaki") -> StringKeyMatch.YOGA_SANKHYA_VALLAKI
            englishName.contains("Damini") -> StringKeyMatch.YOGA_SANKHYA_DAMINI
            englishName.contains("Pasa") -> StringKeyMatch.YOGA_SANKHYA_PASA
            englishName.contains("Kedara") -> StringKeyMatch.YOGA_SANKHYA_KEDARA
            englishName.contains("Shoola") && englishName.contains("Sankhya") -> StringKeyMatch.YOGA_SANKHYA_SHOOLA
            englishName.contains("Yuga") && englishName.contains("Sankhya") -> StringKeyMatch.YOGA_SANKHYA_YUGA
            englishName.contains("Gola") && englishName.contains("Sankhya") -> StringKeyMatch.YOGA_SANKHYA_GOLA
            // Expanded Yogas
            englishName.contains("Bheri") -> StringKeyYogaExpanded.YOGA_BHERI
            englishName.contains("Sreenatha") -> StringKeyYogaExpanded.YOGA_SREENATHA
            englishName.contains("Khadga") -> StringKeyYogaExpanded.YOGA_KHADGA
            englishName.contains("Kalanidhi") -> StringKeyYogaExpanded.YOGA_KALANIDHI

            // Extended Raja Yogas
            englishName.contains("Simhasana") -> StringKeyYogaExpanded.YOGA_SIMHASANA
            englishName.contains("Chatussagara") -> StringKeyYogaExpanded.YOGA_CHATUSSAGARA
            englishName.contains("Digbala Raja") -> StringKeyYogaExpanded.YOGA_DIGBALA_RAJA

            // Extended Dhana Yogas
            englishName.contains("Mahalakshmi") -> StringKeyYogaExpanded.YOGA_MAHALAKSHMI
            englishName.contains("Dhana Karaka") -> StringKeyYogaExpanded.YOGA_DHANA_KARAKA
            englishName.contains("Business") -> StringKeyYogaExpanded.YOGA_BUSINESS
            englishName.contains("Property") -> StringKeyYogaExpanded.YOGA_PROPERTY
            englishName.contains("Inheritance") -> StringKeyYogaExpanded.YOGA_INHERITANCE

            // Arishta Yogas
            englishName.contains("Balarishta") -> StringKeyYogaExpanded.YOGA_BALARISHTA
            englishName.contains("Rogaishta") -> StringKeyYogaExpanded.YOGA_ROGAISHTA
            englishName.contains("Bandhana") -> StringKeyYogaExpanded.YOGA_BANDHANA
            englishName.contains("Duryoga") -> StringKeyYogaExpanded.YOGA_DURYOGA
            englishName.contains("Combustion") -> StringKeyYogaExpanded.YOGA_COMBUSTION

            // Sannyasa & Moksha Yogas
            englishName.contains("Sannyasa") -> StringKeyYogaExpanded.YOGA_SANNYASA
            englishName.contains("Moksha Trikona") -> StringKeyYogaExpanded.YOGA_MOKSHA_TRIKONA
            englishName.contains("Moksha") -> StringKeyYogaExpanded.YOGA_MOKSHA
            englishName.contains("Pravrajya") -> StringKeyYogaExpanded.YOGA_PRAVRAJYA
            englishName.contains("Ketu Moksha") -> StringKeyYogaExpanded.YOGA_KETU_MOKSHA

            // Lagna Yogas
            englishName.contains("Lagnesh Strength") -> StringKeyYogaExpanded.YOGA_LAGNESH_STRENGTH
            englishName.contains("Lagna Adhi") -> StringKeyYogaExpanded.YOGA_LAGNA_ADHI
            englishName.contains("Subhakartari Lagna") -> StringKeyYogaExpanded.YOGA_SUBHAKARTARI_LAGNA
            englishName.contains("Papakartari Lagna") -> StringKeyYogaExpanded.YOGA_PAPAKARTARI_LAGNA
            englishName.contains("Vargottama Lagna") -> StringKeyYogaExpanded.YOGA_VARGOTTAMA_LAGNA

            // Parivarttana Yogas
            englishName.contains("Maha Parivarttana") -> StringKeyYogaExpanded.YOGA_MAHA_PARIVARTTANA
            englishName.contains("Khala Parivarttana") -> StringKeyYogaExpanded.YOGA_KHALA_PARIVARTTANA
            englishName.contains("Dainya Parivarttana") -> StringKeyYogaExpanded.YOGA_DAINYA_PARIVARTTANA

            // Nakshatra Yogas
            englishName.contains("Pushya Nakshatra") -> StringKeyYogaExpanded.YOGA_PUSHYA_NAKSHATRA
            englishName.contains("Gandanta") -> StringKeyYogaExpanded.YOGA_GANDANTA
            englishName.contains("Deva Nakshatra") -> StringKeyYogaExpanded.YOGA_NAKSHATRA_DEVA
            englishName.contains("Manushya Nakshatra") -> StringKeyYogaExpanded.YOGA_NAKSHATRA_MANUSHYA
            englishName.contains("Rakshasa Nakshatra") -> StringKeyYogaExpanded.YOGA_NAKSHATRA_RAKSHASA

            // Classical Nabhasa Yogas
            englishName.contains("Kamala") -> StringKeyYogaExpanded.YOGA_KAMALA
            englishName.contains("Vapi") -> StringKeyYogaExpanded.YOGA_VAPI
            englishName.contains("Yupa") -> StringKeyYogaExpanded.YOGA_YUPA
            englishName.contains("Shara") -> StringKeyYogaExpanded.YOGA_SHARA
            englishName.contains("Shakti") -> StringKeyYogaExpanded.YOGA_SHAKTI
            englishName.contains("Danda") -> StringKeyYogaExpanded.YOGA_DANDA
            englishName.contains("Nauka") -> StringKeyYogaExpanded.YOGA_NAUKA
            englishName.contains("Kuta") -> StringKeyYogaExpanded.YOGA_KUTA
            englishName.contains("Vajra") -> StringKeyYogaExpanded.YOGA_VAJRA

            // Generic handling for Bhava and Conjunction
            englishName.contains("Lord of") -> return englishName
            englishName.contains("Conjunction of") -> return englishName
            else -> return englishName // Fallback to English name
        }
        return StringResources.get(key, language)
    }

    /**
     * Get a localized yoga description by name.
     *
     * Mirrors the effects matcher family for family: same names, same order, same
     * precedence, so a yoga that resolves an effect here also resolves a description.
     */
    fun getLocalizedYogaDescription(yogaName: String, language: Language): String {
        val key = when {
            yogaName.contains("Ruchaka") -> StringKeyYogaDesc.DESC_RUCHAKA
            yogaName.contains("Bhadra") -> StringKeyYogaDesc.DESC_BHADRA
            yogaName.contains("Hamsa") -> StringKeyYogaDesc.DESC_HAMSA
            yogaName.contains("Malavya") -> StringKeyYogaDesc.DESC_MALAVYA
            yogaName.contains("Sasa") -> StringKeyYogaDesc.DESC_SASA
            yogaName.contains("Gaja-Kesari") -> StringKeyYogaDesc.DESC_GAJA_KESARI
            yogaName.contains("Sunafa") -> StringKeyYogaDesc.DESC_SUNAFA
            yogaName.contains("Anafa") -> StringKeyYogaDesc.DESC_ANAFA
            yogaName.contains("Durudhara") -> StringKeyYogaDesc.DESC_DURUDHARA
            yogaName.contains("Adhi") -> StringKeyYogaDesc.DESC_ADHI
            yogaName.contains("Budha-Aditya") -> StringKeyYogaDesc.DESC_BUDHA_ADITYA
            yogaName.contains("Saraswati") -> StringKeyYogaDesc.DESC_SARASWATI
            yogaName.contains("Parvata") -> StringKeyYogaDesc.DESC_PARVATA
            yogaName.contains("Lakshmi") -> StringKeyYogaDesc.DESC_LAKSHMI
            yogaName.contains("Maha Raja") -> StringKeyYogaDesc.DESC_MAHA_RAJA
            yogaName.contains("Kendra-Trikona") -> StringKeyYogaDesc.DESC_KENDRA_TRIKONA
            yogaName.contains("Parivartana") -> StringKeyYogaDesc.DESC_PARIVARTANA
            yogaName.contains("Viparita") -> StringKeyYogaDesc.DESC_VIPARITA
            yogaName.contains("Neecha Bhanga") -> StringKeyYogaDesc.DESC_NEECHA_BHANGA
            yogaName.contains("Kemadruma") -> StringKeyYogaDesc.DESC_KEMADRUMA
            yogaName.contains("Daridra") -> StringKeyYogaDesc.DESC_DARIDRA
            yogaName.contains("Shakata") -> StringKeyYogaDesc.DESC_SHAKATA
            yogaName.contains("Guru-Chandal") -> StringKeyYogaDesc.DESC_GURU_CHANDAL
            yogaName.contains("Vesi") -> StringKeyYogaDesc.DESC_VESI
            yogaName.contains("Vosi") -> StringKeyYogaDesc.DESC_VOSI
            yogaName.contains("Ubhayachari") -> StringKeyYogaDesc.DESC_UBHAYACHARI
            yogaName.contains("Labha") -> StringKeyYogaDesc.DESC_LABHA
            yogaName.contains("Kubera") -> StringKeyYogaDesc.DESC_KUBERA
            yogaName.contains("Chandra-Mangala") -> StringKeyYogaDesc.DESC_CHANDRA_MANGALA
            yogaName.contains("Dasa-Mula") -> StringKeyYogaDesc.DESC_DASA_MULA
            yogaName.contains("Kahala") -> StringKeyYogaDesc.DESC_KAHALA
            yogaName.contains("Yava") -> StringKeyYogaDesc.DESC_YAVA
            yogaName.contains("Shringataka") -> StringKeyYogaDesc.DESC_SHRINGATAKA
            yogaName.contains("Gada") -> StringKeyYogaDesc.DESC_GADA
            yogaName.contains("Rajju") -> StringKeyYogaDesc.DESC_RAJJU
            yogaName.contains("Musala") -> StringKeyYogaDesc.DESC_MUSALA
            yogaName.contains("Nala") -> StringKeyYogaDesc.DESC_NALA
            yogaName.contains("Kedara") -> StringKeyYogaDesc.DESC_KEDARA
            yogaName.contains("Shoola") -> StringKeyYogaDesc.DESC_SHOOLA
            yogaName.contains("Yuga") -> StringKeyYogaDesc.DESC_YUGA
            yogaName.contains("Gola") -> StringKeyYogaDesc.DESC_GOLA
            yogaName.contains("Veena") -> StringKeyYogaDesc.DESC_VEENA
            // Grahan and Nodal yogas
            yogaName.contains("Surya Grahan") && !yogaName.contains("Ketu") -> StringKeyYogaDesc.DESC_SURYA_GRAHAN
            yogaName.contains("Surya-Ketu Grahan") -> StringKeyYogaDesc.DESC_SURYA_KETU_GRAHAN
            yogaName.contains("Chandra Grahan") -> StringKeyYogaDesc.DESC_CHANDRA_GRAHAN
            yogaName.contains("Chandra-Ketu") -> StringKeyYogaDesc.DESC_CHANDRA_KETU
            yogaName.contains("Angarak") -> StringKeyYogaDesc.DESC_ANGARAK
            yogaName.contains("Shrapit") -> StringKeyYogaDesc.DESC_SHRAPIT
            yogaName.contains("Kala Sarpa") -> StringKeyYogaDesc.DESC_KALA_SARPA
            yogaName.contains("Papakartari") -> StringKeyYogaDesc.DESC_PAPAKARTARI
            yogaName.contains("Shubhakartari") -> StringKeyYogaDesc.DESC_SHUBHAKARTARI
            yogaName.contains("Sanyasa") -> StringKeyYogaDesc.DESC_SANYASA
            yogaName.contains("Chamara") -> StringKeyYogaDesc.DESC_CHAMARA
            yogaName.contains("Dharma-Karmadhipati") -> StringKeyYogaDesc.DESC_DHARMA_KARMADHIPATI
            yogaName.contains("Maha Bhagya") -> StringKeyYogaDesc.DESC_MAHA_BHAGYA
            yogaName.contains("Pushkala") -> StringKeyYogaDesc.DESC_PUSHAKALA
            yogaName.contains("Akhanda Samrajya") -> StringKeyYogaDesc.DESC_AKHANDA_SAMRAJYA
            yogaName.contains("Vasumathi") -> StringKeyYogaDesc.DESC_VASUMATHI
            yogaName.contains("Mahalaxmi") -> StringKeyYogaDesc.DESC_MAHALAXMI
            yogaName.contains("Parijata") -> StringKeyYogaDesc.DESC_PARIJATA
            yogaName.contains("Kusuma") -> StringKeyYogaDesc.DESC_KUSUMA
            yogaName.contains("Indu Lagna") -> StringKeyYogaDesc.DESC_INDU_LAGNA
            yogaName.contains("Sakata") -> StringKeyYogaDesc.DESC_SAKATA
            yogaName.contains("Kemadruma Bhanga") -> StringKeyYogaDesc.DESC_KEMADRUMA_BHANGA
            yogaName.contains("Vallaki") -> StringKeyYogaDesc.DESC_SANKHYA_VALLAKI
            yogaName.contains("Damini") -> StringKeyYogaDesc.DESC_SANKHYA_DAMINI
            yogaName.contains("Pasa") -> StringKeyYogaDesc.DESC_SANKHYA_PASA
            yogaName.contains("Kedara") -> StringKeyYogaDesc.DESC_SANKHYA_KEDARA
            yogaName.contains("Shoola") && yogaName.contains("Sankhya") -> StringKeyYogaDesc.DESC_SANKHYA_SHOOLA
            yogaName.contains("Yuga") && yogaName.contains("Sankhya") -> StringKeyYogaDesc.DESC_SANKHYA_YUGA
            yogaName.contains("Gola") && yogaName.contains("Sankhya") -> StringKeyYogaDesc.DESC_SANKHYA_GOLA
            // Expanded families
            yogaName.contains("Bheri") -> StringKeyYogaDesc.DESC_BHERI
            yogaName.contains("Sreenatha") -> StringKeyYogaDesc.DESC_SREENATHA
            yogaName.contains("Khadga") -> StringKeyYogaDesc.DESC_KHADGA
            yogaName.contains("Kalanidhi") -> StringKeyYogaDesc.DESC_KALANIDHI

            // Extended Raja Yogas
            yogaName.contains("Simhasana") -> StringKeyYogaDesc.DESC_SIMHASANA
            yogaName.contains("Chatussagara") -> StringKeyYogaDesc.DESC_CHATUSSAGARA
            yogaName.contains("Digbala Raja") -> StringKeyYogaDesc.DESC_DIGBALA_RAJA

            // Extended Dhana Yogas
            yogaName.contains("Mahalakshmi") -> StringKeyYogaDesc.DESC_MAHALAKSHMI
            yogaName.contains("Dhana Karaka") -> StringKeyYogaDesc.DESC_DHANA_KARAKA
            yogaName.contains("Business") -> StringKeyYogaDesc.DESC_BUSINESS
            yogaName.contains("Property") -> StringKeyYogaDesc.DESC_PROPERTY
            yogaName.contains("Inheritance") -> StringKeyYogaDesc.DESC_INHERITANCE

            // Arishta Yogas
            yogaName.contains("Balarishta") -> StringKeyYogaDesc.DESC_BALARISHTA
            yogaName.contains("Rogaishta") -> StringKeyYogaDesc.DESC_ROGAISHTA
            yogaName.contains("Bandhana") -> StringKeyYogaDesc.DESC_BANDHANA
            yogaName.contains("Duryoga") -> StringKeyYogaDesc.DESC_DURYOGA
            yogaName.contains("Combustion") -> StringKeyYogaDesc.DESC_COMBUSTION

            // Sannyasa & Moksha Yogas
            yogaName.contains("Sannyasa") -> StringKeyYogaDesc.DESC_SANNYASA
            yogaName.contains("Moksha Trikona") -> StringKeyYogaDesc.DESC_MOKSHA_TRIKONA
            yogaName.contains("Moksha") -> StringKeyYogaDesc.DESC_MOKSHA
            yogaName.contains("Pravrajya") -> StringKeyYogaDesc.DESC_PRAVRAJYA
            yogaName.contains("Ketu Moksha") -> StringKeyYogaDesc.DESC_KETU_MOKSHA

            // Lagna Yogas
            yogaName.contains("Lagnesh Strength") -> StringKeyYogaDesc.DESC_LAGNESH_STRENGTH
            yogaName.contains("Lagna Adhi") -> StringKeyYogaDesc.DESC_LAGNA_ADHI
            yogaName.contains("Subhakartari Lagna") -> StringKeyYogaDesc.DESC_SUBHAKARTARI_LAGNA
            yogaName.contains("Papakartari Lagna") -> StringKeyYogaDesc.DESC_PAPAKARTARI_LAGNA
            yogaName.contains("Vargottama Lagna") -> StringKeyYogaDesc.DESC_VARGOTTAMA_LAGNA

            // Parivarttana Yogas
            yogaName.contains("Maha Parivarttana") -> StringKeyYogaDesc.DESC_MAHA_PARIVARTTANA
            yogaName.contains("Khala Parivarttana") -> StringKeyYogaDesc.DESC_KHALA_PARIVARTTANA
            yogaName.contains("Dainya Parivarttana") -> StringKeyYogaDesc.DESC_DAINYA_PARIVARTTANA

            // Nakshatra Yogas
            yogaName.contains("Pushya Nakshatra") -> StringKeyYogaDesc.DESC_PUSHYA_NAKSHATRA
            yogaName.contains("Gandanta") -> StringKeyYogaDesc.DESC_GANDANTA
            yogaName.contains("Deva Nakshatra") -> StringKeyYogaDesc.DESC_NAKSHATRA_DEVA
            yogaName.contains("Manushya Nakshatra") -> StringKeyYogaDesc.DESC_NAKSHATRA_MANUSHYA
            yogaName.contains("Rakshasa Nakshatra") -> StringKeyYogaDesc.DESC_NAKSHATRA_RAKSHASA

            // Classical Nabhasa Yogas
            yogaName.contains("Kamala") -> StringKeyYogaDesc.DESC_KAMALA
            yogaName.contains("Vapi") -> StringKeyYogaDesc.DESC_VAPI
            yogaName.contains("Yupa") -> StringKeyYogaDesc.DESC_YUPA
            yogaName.contains("Shara") -> StringKeyYogaDesc.DESC_SHARA
            yogaName.contains("Shakti") -> StringKeyYogaDesc.DESC_SHAKTI
            yogaName.contains("Danda") -> StringKeyYogaDesc.DESC_DANDA
            yogaName.contains("Nauka") -> StringKeyYogaDesc.DESC_NAUKA
            yogaName.contains("Kuta") -> StringKeyYogaDesc.DESC_KUTA
            yogaName.contains("Vajra") -> StringKeyYogaDesc.DESC_VAJRA

            else -> return "" // Unknown yoga: the caller keeps the evaluator's own line
        }
        return StringResources.get(key, language)
    }

    /**
     * Get localized yoga effects from the yoga's English name
     */
    fun getLocalizedYogaEffects(yogaName: String, language: Language): String {
        val key = when {
            yogaName.contains("Ruchaka") -> StringKeyMatch.YOGA_EFFECT_RUCHAKA
            yogaName.contains("Bhadra") -> StringKeyMatch.YOGA_EFFECT_BHADRA
            yogaName.contains("Hamsa") -> StringKeyMatch.YOGA_EFFECT_HAMSA
            yogaName.contains("Malavya") -> StringKeyMatch.YOGA_EFFECT_MALAVYA
            yogaName.contains("Sasa") -> StringKeyMatch.YOGA_EFFECT_SASA
            yogaName.contains("Gaja-Kesari") -> StringKeyMatch.YOGA_EFFECT_GAJA_KESARI
            yogaName.contains("Sunafa") -> StringKeyMatch.YOGA_EFFECT_SUNAFA
            yogaName.contains("Anafa") -> StringKeyMatch.YOGA_EFFECT_ANAFA
            yogaName.contains("Durudhara") -> StringKeyMatch.YOGA_EFFECT_DURUDHARA
            yogaName.contains("Adhi") -> StringKeyMatch.YOGA_EFFECT_ADHI
            yogaName.contains("Budha-Aditya") -> StringKeyMatch.YOGA_EFFECT_BUDHA_ADITYA
            yogaName.contains("Saraswati") -> StringKeyMatch.YOGA_EFFECT_SARASWATI
            yogaName.contains("Parvata") -> StringKeyMatch.YOGA_EFFECT_PARVATA
            yogaName.contains("Lakshmi") -> StringKeyMatch.YOGA_EFFECT_LAKSHMI
            yogaName.contains("Maha Raja") -> StringKeyMatch.YOGA_EFFECT_MAHA_RAJA
            yogaName.contains("Kendra-Trikona") -> StringKeyMatch.YOGA_EFFECT_KENDRA_TRIKONA
            yogaName.contains("Parivartana") -> StringKeyMatch.YOGA_EFFECT_PARIVARTANA
            yogaName.contains("Viparita") -> StringKeyMatch.YOGA_EFFECT_VIPARITA
            yogaName.contains("Neecha Bhanga") -> StringKeyMatch.YOGA_EFFECT_NEECHA_BHANGA
            yogaName.contains("Kemadruma") -> StringKeyMatch.YOGA_EFFECT_KEMADRUMA
            yogaName.contains("Daridra") -> StringKeyMatch.YOGA_EFFECT_DARIDRA
            yogaName.contains("Shakata") -> StringKeyMatch.YOGA_EFFECT_SHAKATA
            yogaName.contains("Guru-Chandal") -> StringKeyMatch.YOGA_EFFECT_GURU_CHANDAL
            yogaName.contains("Vesi") -> StringKeyMatch.YOGA_EFFECT_VESI
            yogaName.contains("Vosi") -> StringKeyMatch.YOGA_EFFECT_VOSI
            yogaName.contains("Ubhayachari") -> StringKeyMatch.YOGA_EFFECT_UBHAYACHARI
            yogaName.contains("Labha") -> StringKeyMatch.YOGA_EFFECT_LABHA
            yogaName.contains("Kubera") -> StringKeyMatch.YOGA_EFFECT_KUBERA
            yogaName.contains("Chandra-Mangala") -> StringKeyMatch.YOGA_EFFECT_CHANDRA_MANGALA
            yogaName.contains("Dasa-Mula") -> StringKeyMatch.YOGA_EFFECT_DASA_MULA
            yogaName.contains("Kahala") -> StringKeyMatch.YOGA_EFFECT_KAHALA
            yogaName.contains("Yava") -> StringKeyMatch.YOGA_EFFECT_YAVA
            yogaName.contains("Shringataka") -> StringKeyMatch.YOGA_EFFECT_SHRINGATAKA
            yogaName.contains("Gada") -> StringKeyMatch.YOGA_EFFECT_GADA
            yogaName.contains("Rajju") -> StringKeyMatch.YOGA_EFFECT_RAJJU
            yogaName.contains("Musala") -> StringKeyMatch.YOGA_EFFECT_MUSALA
            yogaName.contains("Nala") -> StringKeyMatch.YOGA_EFFECT_NALA
            yogaName.contains("Kedara") -> StringKeyMatch.YOGA_EFFECT_KEDARA
            yogaName.contains("Shoola") -> StringKeyMatch.YOGA_EFFECT_SHOOLA
            yogaName.contains("Yuga") -> StringKeyMatch.YOGA_EFFECT_YUGA
            yogaName.contains("Gola") -> StringKeyMatch.YOGA_EFFECT_GOLA
            yogaName.contains("Veena") -> StringKeyMatch.YOGA_EFFECT_VEENA
            // Grahan and Nodal yogas
            yogaName.contains("Surya Grahan") && !yogaName.contains("Ketu") -> StringKeyMatch.YOGA_EFFECT_SURYA_GRAHAN
            yogaName.contains("Surya-Ketu Grahan") -> StringKeyMatch.YOGA_EFFECT_SURYA_KETU_GRAHAN
            yogaName.contains("Chandra Grahan") -> StringKeyMatch.YOGA_EFFECT_CHANDRA_GRAHAN
            yogaName.contains("Chandra-Ketu") -> StringKeyMatch.YOGA_EFFECT_CHANDRA_KETU
            yogaName.contains("Angarak") -> StringKeyMatch.YOGA_EFFECT_ANGARAK
            yogaName.contains("Shrapit") -> StringKeyMatch.YOGA_EFFECT_SHRAPIT
            yogaName.contains("Kala Sarpa") -> StringKeyMatch.YOGA_EFFECT_KALA_SARPA
            yogaName.contains("Papakartari") -> StringKeyMatch.YOGA_EFFECT_PAPAKARTARI
            yogaName.contains("Shubhakartari") -> StringKeyMatch.YOGA_EFFECT_SHUBHAKARTARI
            yogaName.contains("Sanyasa") -> StringKeyMatch.YOGA_EFFECT_SANYASA
            yogaName.contains("Chamara") -> StringKeyMatch.YOGA_EFFECT_CHAMARA
            yogaName.contains("Dharma-Karmadhipati") -> StringKeyMatch.YOGA_EFFECT_DHARMA_KARMADHIPATI
            yogaName.contains("Maha Bhagya") -> StringKeyMatch.YOGA_EFFECT_MAHA_BHAGYA
            yogaName.contains("Pushkala") -> StringKeyMatch.YOGA_EFFECT_PUSHAKALA
            yogaName.contains("Akhanda Samrajya") -> StringKeyMatch.YOGA_EFFECT_AKHANDA_SAMRAJYA
            yogaName.contains("Vasumathi") -> StringKeyMatch.YOGA_EFFECT_VASUMATHI
            yogaName.contains("Mahalaxmi") -> StringKeyMatch.YOGA_EFFECT_MAHALAXMI
            yogaName.contains("Parijata") -> StringKeyMatch.YOGA_EFFECT_PARIJATA
            yogaName.contains("Kusuma") -> StringKeyMatch.YOGA_EFFECT_KUSUMA
            yogaName.contains("Indu Lagna") -> StringKeyMatch.YOGA_EFFECT_INDU_LAGNA
            yogaName.contains("Sakata") -> StringKeyMatch.YOGA_EFFECT_SAKATA
            yogaName.contains("Kemadruma Bhanga") -> StringKeyMatch.YOGA_EFFECT_KEMADRUMA_BHANGA
            yogaName.contains("Vallaki") -> StringKeyMatch.YOGA_EFFECT_SANKHYA_VALLAKI
            yogaName.contains("Damini") -> StringKeyMatch.YOGA_EFFECT_SANKHYA_DAMINI
            yogaName.contains("Pasa") -> StringKeyMatch.YOGA_EFFECT_SANKHYA_PASA
            yogaName.contains("Kedara") -> StringKeyMatch.YOGA_EFFECT_SANKHYA_KEDARA
            yogaName.contains("Shoola") && yogaName.contains("Sankhya") -> StringKeyMatch.YOGA_EFFECT_SANKHYA_SHOOLA
            yogaName.contains("Yuga") && yogaName.contains("Sankhya") -> StringKeyMatch.YOGA_EFFECT_SANKHYA_YUGA
            yogaName.contains("Gola") && yogaName.contains("Sankhya") -> StringKeyMatch.YOGA_EFFECT_SANKHYA_GOLA
            // Expanded Effects
            yogaName.contains("Bheri") -> StringKeyYogaExpanded.EFFECT_BHERI
            yogaName.contains("Sreenatha") -> StringKeyYogaExpanded.EFFECT_SREENATHA
            yogaName.contains("Khadga") -> StringKeyYogaExpanded.EFFECT_KHADGA
            yogaName.contains("Kalanidhi") -> StringKeyYogaExpanded.EFFECT_KALANIDHI

            // Extended Raja Yoga Effects
            yogaName.contains("Simhasana") -> StringKeyYogaExpanded.EFFECT_SIMHASANA
            yogaName.contains("Chatussagara") -> StringKeyYogaExpanded.EFFECT_CHATUSSAGARA
            yogaName.contains("Digbala Raja") -> StringKeyYogaExpanded.EFFECT_DIGBALA_RAJA

            // Extended Dhana Yoga Effects
            yogaName.contains("Mahalakshmi") -> StringKeyYogaExpanded.EFFECT_MAHALAKSHMI
            yogaName.contains("Dhana Karaka") -> StringKeyYogaExpanded.EFFECT_DHANA_KARAKA
            yogaName.contains("Business") -> StringKeyYogaExpanded.EFFECT_BUSINESS
            yogaName.contains("Property") -> StringKeyYogaExpanded.EFFECT_PROPERTY
            yogaName.contains("Inheritance") -> StringKeyYogaExpanded.EFFECT_INHERITANCE

            // Arishta Yoga Effects
            yogaName.contains("Balarishta") -> StringKeyYogaExpanded.EFFECT_BALARISHTA
            yogaName.contains("Rogaishta") -> StringKeyYogaExpanded.EFFECT_ROGAISHTA
            yogaName.contains("Bandhana") -> StringKeyYogaExpanded.EFFECT_BANDHANA
            yogaName.contains("Duryoga") -> StringKeyYogaExpanded.EFFECT_DURYOGA
            yogaName.contains("Combustion") -> StringKeyYogaExpanded.EFFECT_COMBUSTION

            // Sannyasa & Moksha Yoga Effects
            yogaName.contains("Sannyasa") -> StringKeyYogaExpanded.EFFECT_SANNYASA
            yogaName.contains("Moksha Trikona") -> StringKeyYogaExpanded.EFFECT_MOKSHA_TRIKONA
            yogaName.contains("Moksha") -> StringKeyYogaExpanded.EFFECT_MOKSHA
            yogaName.contains("Pravrajya") -> StringKeyYogaExpanded.EFFECT_PRAVRAJYA
            yogaName.contains("Ketu Moksha") -> StringKeyYogaExpanded.EFFECT_KETU_MOKSHA

            // Lagna Yoga Effects
            yogaName.contains("Lagnesh Strength") -> StringKeyYogaExpanded.EFFECT_LAGNESH_STRENGTH
            yogaName.contains("Lagna Adhi") -> StringKeyYogaExpanded.EFFECT_LAGNA_ADHI
            yogaName.contains("Subhakartari Lagna") -> StringKeyYogaExpanded.EFFECT_SUBHAKARTARI_LAGNA
            yogaName.contains("Papakartari Lagna") -> StringKeyYogaExpanded.EFFECT_PAPAKARTARI_LAGNA
            yogaName.contains("Vargottama Lagna") -> StringKeyYogaExpanded.EFFECT_VARGOTTAMA_LAGNA

            // Parivarttana Yoga Effects
            yogaName.contains("Maha Parivarttana") -> StringKeyYogaExpanded.EFFECT_MAHA_PARIVARTTANA
            yogaName.contains("Khala Parivarttana") -> StringKeyYogaExpanded.EFFECT_KHALA_PARIVARTTANA
            yogaName.contains("Dainya Parivarttana") -> StringKeyYogaExpanded.EFFECT_DAINYA_PARIVARTTANA

            // Nakshatra Yoga Effects
            yogaName.contains("Pushya Nakshatra") -> StringKeyYogaExpanded.EFFECT_PUSHYA_NAKSHATRA
            yogaName.contains("Gandanta") -> StringKeyYogaExpanded.EFFECT_GANDANTA
            yogaName.contains("Deva Nakshatra") -> StringKeyYogaExpanded.EFFECT_NAKSHATRA_DEVA
            yogaName.contains("Manushya Nakshatra") -> StringKeyYogaExpanded.EFFECT_NAKSHATRA_MANUSHYA
            yogaName.contains("Rakshasa Nakshatra") -> StringKeyYogaExpanded.EFFECT_NAKSHATRA_RAKSHASA

            // Classical Nabhasa Yoga Effects
            yogaName.contains("Kamala") -> StringKeyYogaExpanded.EFFECT_KAMALA
            yogaName.contains("Vapi") -> StringKeyYogaExpanded.EFFECT_VAPI
            yogaName.contains("Yupa") -> StringKeyYogaExpanded.EFFECT_YUPA
            yogaName.contains("Shara") -> StringKeyYogaExpanded.EFFECT_SHARA
            yogaName.contains("Shakti") -> StringKeyYogaExpanded.EFFECT_SHAKTI
            yogaName.contains("Danda") -> StringKeyYogaExpanded.EFFECT_DANDA
            yogaName.contains("Nauka") -> StringKeyYogaExpanded.EFFECT_NAUKA
            yogaName.contains("Kuta") -> StringKeyYogaExpanded.EFFECT_KUTA
            yogaName.contains("Vajra") -> StringKeyYogaExpanded.EFFECT_VAJRA

            else -> return "" // Return empty for unknown yogas, caller should use original
        }
        return StringResources.get(key, language)
    }

    /**
     * Get localized yoga Sanskrit name
     */
    fun getLocalizedYogaSanskritName(englishName: String, language: Language): String {
        // Sanskrit names remain the same in both languages, but we provide
        // the Devanagari script version for Nepali
        if (language == Language.ENGLISH) return englishName

        return when {
            englishName.contains("Kendra-Trikona") -> "केन्द्र-त्रिकोण राज योग"
            englishName.contains("Parivartana") -> "परिवर्तन राज योग"
            englishName.contains("Viparita") -> "विपरीत राज योग"
            englishName.contains("Neecha Bhanga") -> "नीच भंग राज योग"
            englishName.contains("Maha Raja") -> "महा राज योग"
            englishName.contains("Lakshmi") -> "लक्ष्मी योग"
            englishName.contains("Kubera") -> "कुबेर योग"
            englishName.contains("Chandra-Mangala") -> "चन्द्र-मंगल योग"
            englishName.contains("Labha") -> "लाभ योग"
            englishName.contains("Ruchaka") -> "रुचक महापुरुष योग"
            englishName.contains("Bhadra") -> "भद्र महापुरुष योग"
            englishName.contains("Hamsa") -> "हंस महापुरुष योग"
            englishName.contains("Malavya") -> "मालव्य महापुरुष योग"
            englishName.contains("Sasa") -> "शश महापुरुष योग"
            englishName.contains("Yava") -> "यव योग"
            englishName.contains("Shringataka") -> "शृंगाटक योग"
            englishName.contains("Gada") -> "गदा योग"
            englishName.contains("Shakata") -> "शकट योग"
            englishName.contains("Rajju") -> "रज्जु योग"
            englishName.contains("Musala") -> "मुसल योग"
            englishName.contains("Nala") -> "नल योग"
            englishName.contains("Kedara") -> "केदार योग"
            englishName.contains("Shoola") -> "शूल योग"
            englishName.contains("Yuga") -> "युग योग"
            englishName.contains("Gola") -> "गोल योग"
            englishName.contains("Veena") -> "वीणा योग"
            englishName.contains("Sunafa") -> "सुनफा योग"
            englishName.contains("Anafa") -> "अनफा योग"
            englishName.contains("Durudhara") -> "दुरुधरा योग"
            englishName.contains("Gaja-Kesari") -> "गज-केसरी योग"
            englishName.contains("Adhi") -> "अधि योग"
            englishName.contains("Vesi") -> "वेशी योग"
            englishName.contains("Vosi") -> "वोशी योग"
            englishName.contains("Ubhayachari") -> "उभयचारी योग"
            englishName.contains("Kemadruma") -> "केमद्रुम योग"
            englishName.contains("Daridra") -> "दरिद्र योग"
            englishName.contains("Guru-Chandal") -> "गुरु-चांडाल योग"
            englishName.contains("Dasa-Mula") -> "दश-मूल योग"
            englishName.contains("Vargottama") -> "वर्गोत्तम बल"
            englishName.contains("Budha-Aditya") -> "बुध-आदित्य योग"
            englishName.contains("Amala") -> "अमला योग"
            englishName.contains("Saraswati") -> "सरस्वती योग"
            englishName.contains("Parvata") -> "पर्वत योग"
            englishName.contains("Kahala") -> "कहल योग"
            englishName.contains("Dhana") -> "धन योग"
            englishName.contains("Surya Grahan") -> "सूर्य ग्रहण योग"
            englishName.contains("Chandra Grahan") -> "चन्द्र ग्रहण योग"
            englishName.contains("Angarak") -> "अंगारक योग"
            englishName.contains("Shrapit") -> "श्रापित योग"
            englishName.contains("Kala Sarpa") -> "कालसर्प योग"
            englishName.contains("Papakartari") -> "पापकर्तरी योग"
            englishName.contains("Shubhakartari") -> "शुभकर्तरी योग"
            englishName.contains("Sanyasa") -> "सन्यास योग"
            englishName.contains("Chamara") -> "चामर योग"
            englishName.contains("Dharma-Karmadhipati") -> "धर्म-कर्माधिपति योग"
            englishName.contains("Maha Bhagya") -> "महा भाग्य योग"
            englishName.contains("Pushkala") -> "पुष्कल योग"
            englishName.contains("Akhanda Samrajya") -> "अखण्ड साम्राज्य योग"
            englishName.contains("Vasumathi") -> "वसुमथि योग"
            englishName.contains("Mahalaxmi") -> "महालक्ष्मी योग"
            englishName.contains("Parijata") -> "पारिजात योग"
            englishName.contains("Kusuma") -> "कुसुम योग"
            englishName.contains("Indu Lagna") -> "इन्दु लग्न धन योग"
            englishName.contains("Sakata") -> "शकट योग"
            englishName.contains("Kemadruma Bhanga") -> "केमद्रुम भंग"
            englishName.contains("Vallaki") -> "वल्लकी साङ्ख्य योग"
            englishName.contains("Damini") -> "दामिनी साङ्ख्य योग"
            englishName.contains("Pasa") -> "पास साङ्ख्य योग"
            englishName.contains("Kedara") -> "केदार साङ्ख्य योग"
            englishName.contains("Shoola") && englishName.contains("Sankhya") -> "शूल साङ्ख्य योग"
            englishName.contains("Yuga") && englishName.contains("Sankhya") -> "युग साङ्ख्य योग"
            englishName.contains("Gola") && englishName.contains("Sankhya") -> "गोल साङ्ख्य योग"
            // Expanded Sanskrit
            englishName.contains("Bheri") -> "भेरी योग"
            englishName.contains("Sreenatha") -> "श्रीनाथ योग"
            englishName.contains("Khadga") -> "खड्ग योग"
            englishName.contains("Kalanidhi") -> "कलानिधि योग"

            // Extended Raja Yogas
            englishName.contains("Simhasana") -> "सिंहासन योग"
            englishName.contains("Chatussagara") -> "चतुःसागर योग"
            englishName.contains("Digbala Raja") -> "दिक्बल राज योग"

            // Extended Dhana Yogas
            englishName.contains("Mahalakshmi") -> "महालक्ष्मी योग"
            englishName.contains("Kubera") -> "कुबेर योग"
            englishName.contains("Dhana Karaka") -> "धन कारक योग"
            englishName.contains("Business") -> "व्यापार योग"
            englishName.contains("Property") -> "सम्पत्ति योग"
            englishName.contains("Inheritance") -> "उत्तराधिकार योग"

            // Arishta Yogas
            englishName.contains("Balarishta") -> "बालारिष्ट योग"
            englishName.contains("Rogaishta") -> "रोगेष्ट योग"
            englishName.contains("Bandhana") -> "बन्धन योग"
            englishName.contains("Duryoga") -> "दुर्योग"
            englishName.contains("Combustion") -> "अस्त योग"

            // Sannyasa & Moksha Yogas
            englishName.contains("Sannyasa") -> "सन्यास योग"
            englishName.contains("Moksha Trikona") -> "मोक्ष त्रिकोण योग"
            englishName.contains("Moksha") -> "मोक्ष योग"
            englishName.contains("Pravrajya") -> "प्रव्रज्या योग"
            englishName.contains("Ketu Moksha") -> "केतु मोक्ष योग"

            // Lagna Yogas
            englishName.contains("Lagnesh Strength") -> "लग्नेश बल योग"
            englishName.contains("Lagna Adhi") -> "लग्न अधि योग"
            englishName.contains("Subhakartari Lagna") -> "शुभकर्तरी लग्न योग"
            englishName.contains("Papakartari Lagna") -> "पापकर्तरी लग्न योग"
            englishName.contains("Vargottama Lagna") -> "वर्गोत्तम लग्न योग"

            // Parivarttana Yogas
            englishName.contains("Maha Parivarttana") -> "महा परिवर्तन योग"
            englishName.contains("Khala Parivarttana") -> "खल परिवर्तन योग"
            englishName.contains("Dainya Parivarttana") -> "दैन्य परिवर्तन योग"

            // Nakshatra Yogas
            englishName.contains("Pushya Nakshatra") -> "पुष्य नक्षत्र योग"
            englishName.contains("Gandanta") -> "गण्डान्त योग"
            englishName.contains("Deva Nakshatra") -> "देव नक्षत्र योग"
            englishName.contains("Manushya Nakshatra") -> "मनुष्य नक्षत्र योग"
            englishName.contains("Rakshasa Nakshatra") -> "राक्षस नक्षत्र योग"

            // Classical Nabhasa Yogas
            englishName.contains("Kamala") -> "कमल योग"
            englishName.contains("Vapi") -> "वापी योग"
            englishName.contains("Yupa") -> "यूप योग"
            englishName.contains("Shara") -> "शर योग"
            englishName.contains("Shakti") -> "शक्ति योग"
            englishName.contains("Danda") -> "दण्ड योग"
            englishName.contains("Nauka") -> "नौका योग"
            englishName.contains("Kuta") -> "कूट योग"
            englishName.contains("Vajra") -> "वज्र योग"

            else -> englishName
        }
    }
}


