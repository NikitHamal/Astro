package com.jyotish.sakha.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.IllegalFormatException

/**
 * Verifies format-specifier parity between English and Nepali templates across
 * every [StringKeyInterface] enum in `core:common`, ensuring [StringResources.get]
 * never silently falls back to raw unformatted templates due to [IllegalFormatException].
 */
class StringResourcesFormatParityTest {

    private enum class ArgCategory {
        INT,
        FLOAT,
        STRING,
        BOOLEAN,
        CHAR,
        OTHER
    }

    companion object {
        private val BRACE_PLACEHOLDER = Regex("\\{(\\d+)\\}")

        // Matches Java Formatter specifiers: %[arg_index$][flags][width][.precision]conversion
        // Intentionally excludes the space flag so plain text like "% of required" is not misclassified.
        private val PRINTF_SPECIFIER =
            Regex("%(?:(\\d+)\\$)?([-+#0,(<]*)?(\\d+)?(?:\\.(\\d+))?([bBhHsScCdoxXeEfgGaAtT%n])")

        private val ALL_STRING_KEY_ENUMS: List<Class<out Enum<*>>> = listOf(
            StringKey::class.java,
            StringKeyAdvanced::class.java,
            StringKeyAnalysis::class.java,
            StringKeyAshtamangala::class.java,
            StringKeyAshtavarga::class.java,
            StringKeyCareer::class.java,
            StringKeyDashaInterpretations::class.java,
            StringKeyDashaViz::class.java,
            StringKeyDashboard::class.java,
            StringKeyDeepHealth::class.java,
            StringKeyDivisional::class.java,
            StringKeyDosha::class.java,
            StringKeyEphemerisUi::class.java,
            StringKeyExport::class.java,
            StringKeyFilterUi::class.java,
            StringKeyFinder::class.java,
            StringKeyHoroscope::class.java,
            StringKeyJaimini::class.java,
            StringKeyLalKitab::class.java,
            StringKeyMatch::class.java,
            StringKeyMuhurta::class.java,
            StringKeyNakshatra::class.java,
            StringKeyNative::class.java,
            StringKeyPanchanga::class.java,
            StringKeyPlacement::class.java,
            StringKeyPrediction::class.java,
            StringKeyPredictionsInterp::class.java,
            StringKeyRemedy::class.java,
            StringKeySaham::class.java,
            StringKeySaptamsa::class.java,
            StringKeyShadbala::class.java,
            StringKeyTarabala::class.java,
            StringKeyTransit::class.java,
            StringKeyUICommon::class.java,
            StringKeyUIExtra::class.java,
            StringKeyWisdom::class.java,
            StringKeyYogaDesc::class.java,
            StringKeyYogaExpanded::class.java,
            StringKeyYogasUi::class.java
        )
    }

    @Test
    fun allStringKeyEnumsOnClasspathAreRegistered() {
        val codeSource = StringKeyInterface::class.java.protectionDomain?.codeSource?.location
        if (codeSource != null) {
            val classesDir = File(codeSource.toURI())
            if (classesDir.isDirectory) {
                val pkgDir = File(classesDir, "com/jyotish/sakha/core/common")
                if (pkgDir.isDirectory) {
                    val discovered = pkgDir.listFiles()
                        .orEmpty()
                        .filter { it.isFile && it.name.endsWith(".class") && !it.name.contains('$') }
                        .mapNotNull { file ->
                            val className = "com.jyotish.sakha.core.common.${file.name.removeSuffix(".class")}"
                            val clazz = Class.forName(className)
                            if (clazz.isEnum && StringKeyInterface::class.java.isAssignableFrom(clazz)) {
                                clazz
                            } else {
                                null
                            }
                        }
                        .toSet()

                    val registered = ALL_STRING_KEY_ENUMS.toSet()
                    val missing = discovered - registered
                    assertTrue(
                        "Unregistered StringKeyInterface enum(s) found: ${missing.map { it.simpleName }}",
                        missing.isEmpty()
                    )
                }
            }
        }
    }

    @Test
    fun allStringKeysHaveMatchingEnglishAndNepaliFormatSpecifiersAndFormatCleanly() {
        val failures = mutableListOf<String>()
        var checkedKeys = 0

        for (enumClass in ALL_STRING_KEY_ENUMS) {
            val constants = enumClass.enumConstants.orEmpty()
            for (constant in constants) {
                val key = constant as StringKeyInterface
                val keyName = "${enumClass.simpleName}.${constant.name}"
                checkedKeys++

                val enBraceIndices = extractBracePlaceholders(key.en)
                val neBraceIndices = extractBracePlaceholders(key.ne)

                if (enBraceIndices.isNotEmpty() || neBraceIndices.isNotEmpty()) {
                    if (enBraceIndices != neBraceIndices) {
                        failures += "$keyName: brace placeholder mismatch en=$enBraceIndices ne=$neBraceIndices"
                        continue
                    }
                    val maxIndex = enBraceIndices.maxOrNull() ?: continue
                    val args = Array<Any>(maxIndex + 1) { i -> "Val$i" }
                    for (lang in Language.entries) {
                        val formatted = StringResources.get(key, lang, *args)
                        if (BRACE_PLACEHOLDER.containsMatchIn(formatted)) {
                            failures += "$keyName ($lang): unreplaced brace placeholder in '$formatted'"
                        }
                    }
                    continue
                }

                val enSpecifiers = extractPrintfSpecifiers(key.en)
                val neSpecifiers = extractPrintfSpecifiers(key.ne)

                if (enSpecifiers != neSpecifiers) {
                    failures += "$keyName: printf specifier mismatch en=$enSpecifiers ne=$neSpecifiers " +
                        "(en='${key.en}', ne='${key.ne}')"
                    continue
                }

                if (enSpecifiers.isNotEmpty()) {
                    val maxIndex = enSpecifiers.keys.maxOrNull() ?: continue
                    val args = Array<Any>(maxIndex) { zeroIdx ->
                        val category = enSpecifiers[zeroIdx + 1]?.firstOrNull() ?: ArgCategory.STRING
                        sampleArgFor(category, zeroIdx + 1)
                    }

                    for (lang in Language.entries) {
                        val template = StringResources.get(key, lang)
                        val directFormatted = try {
                            String.format(template, *args)
                        } catch (e: IllegalFormatException) {
                            failures += "$keyName ($lang): String.format threw ${e.javaClass.simpleName}: ${e.message} " +
                                "(template='$template')"
                            continue
                        }

                        val viaResources = StringResources.get(key, lang, *args)
                        if (viaResources != directFormatted) {
                            failures += "$keyName ($lang): StringResources.get differed from String.format " +
                                "(got='$viaResources', expected='$directFormatted')"
                        }
                    }
                }
            }
        }

        assertTrue("Expected to verify StringKey entries", checkedKeys > 0)
        assertTrue(
            "Format specifier parity failures (${failures.size}):\n${failures.joinToString("\n")}",
            failures.isEmpty()
        )
    }

    @Test
    fun fixedNepaliTemplatesFormatWithEnglishArgumentOrder() {
        assertEquals(
            "भाव 5 मा अनुकूल गुरु गोचर।",
            StringResources.get(StringKey.HOROSCOPE_FAVORABLE_TRANSIT, Language.NEPALI, "गुरु", 5)
        )
        assertEquals(
            "भाव 8 मा चुनौतीपूर्ण शनि गोचर।",
            StringResources.get(StringKey.HOROSCOPE_UNFAVORABLE_TRANSIT, Language.NEPALI, "शनि", 8)
        )
        assertEquals(
            "भाव 9 (त्रिकोण) मा सूर्य भाग्य र धर्मको लागि शुभ छ।",
            StringResources.get(StringKeyAnalysis.PREDICTION_TRIKONA_DESC, Language.NEPALI, "सूर्य", 9)
        )
        assertEquals(
            "भाव 6 मा मंगल ले बाधाहरू सामना गर्न सक्छ तर रूपान्तरणकारी अनुभवहरू पनि दिन सक्छ।",
            StringResources.get(StringKeyAnalysis.PREDICTION_DUSTHANA_DESC, Language.NEPALI, "मंगल", 6)
        )
        assertEquals(
            "भाव 10 (केन्द्र) मा बुध ले बल र दृश्यता प्राप्त गर्दछ।",
            StringResources.get(StringKeyAnalysis.PREDICTION_KENDRA_DESC, Language.NEPALI, "बुध", 10)
        )
        assertEquals(
            "धर्म त्रिकोणमा 2 ग्रह(हरू)ले भाग्य मा जोड दिन्छ।",
            StringResources.get(StringKeyAnalysis.TRIPATAKI_PLANETS_IN_TRIKONA, Language.NEPALI, 2, "धर्म", "भाग्य")
        )
        assertEquals(
            "सीता को भाव 7 मा शुक्र",
            StringResources.get(StringKeyDosha.SYNASTRY_PLANET_IN_HOUSE, Language.NEPALI, "शुक्र", "सीता", 7)
        )
        assertEquals(
            "११औं भावमा 3 ग्रह(हरू) गोचर गर्दै",
            StringResources.get(StringKeyDosha.UPACHAYA_HOUSE_PLANETS_COUNT, Language.NEPALI, 3, "११औं")
        )
        assertEquals(
            "4औं भावमा रहेको चन्द्र ले सुख का क्षेत्रहरूलाई प्रभाव पार्छ। परिणामहरू राशि स्थिति, दृष्टि, र समग्र कुण्डलीको बलमा निर्भर हुन्छन्।",
            StringResources.get(StringKeyPrediction.PLACEMENT_INTERP_DEFAULT, Language.NEPALI, "चन्द्र", 4, "सुख")
        )
        assertEquals(
            "सूर्य ऊर्जा सन्तुलन गर्न 1 मुखी रुद्राक्ष लगाउनुहोस्। देवता: शिव।",
            StringResources.get(StringKeyRemedy.RUDRAKSHA_DESC, Language.NEPALI, 1, "सूर्य", "शिव")
        )
    }

    @Test
    fun timezonesCountFormatSupportsIntInEnglishAndNepaliNumeralsInNepali() {
        assertEquals(
            "42 timezones",
            StringResources.get(StringKeyUIExtra.TIMEZONES_COUNT_FMT, Language.ENGLISH, 42)
        )
        assertEquals(
            "४२ समयक्षेत्रहरू",
            StringResources.get(
                StringKeyUIExtra.TIMEZONES_COUNT_FMT,
                Language.NEPALI,
                BikramSambatConverter.toNepaliNumerals(42)
            )
        )
    }

    @Test
    fun parserIgnoresLiteralPercentEscapesAndHandlesBracePlaceholders() {
        assertEquals(
            mapOf(1 to setOf(ArgCategory.INT)),
            extractPrintfSpecifiers("Score: %d%% complete")
        )
        assertTrue(extractPrintfSpecifiers("100%% pure").isEmpty())
        assertTrue(extractPrintfSpecifiers("% of required").isEmpty())
        assertEquals(setOf(0, 1), extractBracePlaceholders("{1} of {0}"))
        assertFalse(extractBracePlaceholders("No placeholders").isNotEmpty())
    }

    private fun extractBracePlaceholders(template: String): Set<Int> {
        if (template.indexOf('{') < 0) return emptySet()
        return BRACE_PLACEHOLDER.findAll(template)
            .map { it.groupValues[1].toInt() }
            .toSet()
    }

    private fun extractPrintfSpecifiers(template: String): Map<Int, Set<ArgCategory>> {
        if (template.indexOf('%') < 0) return emptyMap()

        val result = mutableMapOf<Int, MutableSet<ArgCategory>>()
        var implicitIndex = 0
        var lastIndex = 0

        for (match in PRINTF_SPECIFIER.findAll(template)) {
            val conversion = match.groupValues[5]
            if (conversion == "%" || conversion == "n") {
                continue
            }

            val explicitIndex = match.groupValues[1]
            val flags = match.groupValues[2]
            val argIndex = when {
                explicitIndex.isNotEmpty() -> explicitIndex.toInt()
                flags.contains('<') -> lastIndex
                else -> {
                    implicitIndex++
                    implicitIndex
                }
            }
            lastIndex = argIndex

            val category = when (conversion[0].lowercaseChar()) {
                'd', 'o', 'x' -> ArgCategory.INT
                'f', 'e', 'g', 'a' -> ArgCategory.FLOAT
                's' -> ArgCategory.STRING
                'b' -> ArgCategory.BOOLEAN
                'c' -> ArgCategory.CHAR
                else -> ArgCategory.OTHER
            }
            result.getOrPut(argIndex) { mutableSetOf() }.add(category)
        }
        return result
    }

    private fun sampleArgFor(category: ArgCategory, index: Int): Any = when (category) {
        ArgCategory.INT -> index
        ArgCategory.FLOAT -> index + 0.5
        ArgCategory.STRING -> "Sample$index"
        ArgCategory.BOOLEAN -> true
        ArgCategory.CHAR -> 'A'
        ArgCategory.OTHER -> "Sample$index"
    }
}
