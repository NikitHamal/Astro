package com.jyotish.sakha.ephemeris.platform

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.common.StringKeyInterface
import com.jyotish.sakha.core.common.StringResources

/**
 * Pure-JVM string lookup contract for ephemeris calculators that format localized text.
 */
interface EphemerisStringProvider {
    fun getString(key: StringKeyInterface): String
    fun getString(key: StringKeyInterface, vararg args: Any): String
}

/**
 * Pure-JVM [EphemerisStringProvider] backed directly by [StringResources].
 */
class DefaultEphemerisStringProvider(
    private val languageProvider: () -> Language = { Language.ENGLISH }
) : EphemerisStringProvider {

    constructor(language: Language) : this({ language })

    override fun getString(key: StringKeyInterface): String {
        return StringResources.get(key, languageProvider())
    }

    override fun getString(key: StringKeyInterface, vararg args: Any): String {
        return StringResources.get(key, languageProvider(), *args)
    }
}
