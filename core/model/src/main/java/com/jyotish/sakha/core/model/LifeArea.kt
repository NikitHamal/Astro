package com.jyotish.sakha.core.model

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringKeyRemedy
import com.jyotish.sakha.core.common.StringResources

/**
 * Common Life Areas for Astrological Analysis
 */
enum class LifeArea(val stringKey: StringKeyInterface) {
    GENERAL(StringKeyRemedy.LIFE_AREA_GENERAL),
    CAREER(StringKeyRemedy.LIFE_AREA_CAREER),
    RELATIONSHIPS(StringKeyRemedy.LIFE_AREA_RELATIONSHIPS),
    HEALTH(StringKeyRemedy.LIFE_AREA_HEALTH),
    FINANCE(StringKeyRemedy.LIFE_AREA_WEALTH),
    EDUCATION(StringKeyRemedy.LIFE_AREA_EDUCATION),
    SPIRITUAL(StringKeyRemedy.LIFE_AREA_SPIRITUAL),
    FAMILY(StringKeyRemedy.LIFE_AREA_FAMILY),
    PROPERTY(StringKeyRemedy.LIFE_AREA_PROPERTY),
    FOREIGN(StringKeyRemedy.LIFE_AREA_FOREIGN);

    fun getLocalizedName(language: Language): String = StringResources.get(stringKey, language)
}
