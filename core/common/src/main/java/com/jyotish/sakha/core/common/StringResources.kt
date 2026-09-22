package com.jyotish.sakha.core.common

/**
 * Centralized String Resources for JyotishSakha
 *
 * This object contains all translatable strings organized by category.
 * Each string has an English and Nepali translation.
 *
 * Usage:
 * ```kotlin
 * val text = StringResources.get(StringKey.HOME_TAB, language)
 * ```
 *
 * For Compose:
 * ```kotlin
 * Text(text = stringResource(StringKey.HOME_TAB))
 * ```
 */
object StringResources {

    /**
     * Positional placeholder form ({0}, {1}, ...). Compiled once: this used to be
     * built inline on every formatted lookup, and formatted lookups happen per
     * recomposition across the whole UI.
     */
    private val POSITIONAL_PLACEHOLDER = Regex("\\{\\d+\\}")

    /**
     * Get localized string for a given key
     */
    fun get(key: StringKeyInterface, language: Language): String {
        return when (language) {
            Language.ENGLISH -> key.en
            Language.NEPALI -> key.ne
        }
    }

    /**
     * Get localized string with format arguments
     */
    fun get(key: StringKeyInterface, language: Language, vararg args: Any): String {
        val template = get(key, language)

        // If template contains {0}, {1}, etc, use direct replacement
        // This avoids String.format messing up literal % characters in args.
        // The cheap indexOf guard skips the regex entirely for the common case
        // of a template with no placeholders at all.
        if (template.indexOf('{') >= 0 && POSITIONAL_PLACEHOLDER.containsMatchIn(template)) {
            var result = template
            args.forEachIndexed { index, arg ->
                result = result.replace("{$index}", arg.toString())
            }
            return result
        }

        return try {
            String.format(template, *args)
        } catch (e: Exception) {
            template
        }
    }
}
