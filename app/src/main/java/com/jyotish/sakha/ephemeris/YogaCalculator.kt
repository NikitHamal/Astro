package com.jyotish.sakha.ephemeris

import android.util.LruCache
import com.jyotish.sakha.util.ChartUtils

import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.ephemeris.yoga.AdvancedYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.ArishtaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.BhavaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.ChandraYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.ClassicalNabhasaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.ConjunctionYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.DhanaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.ExtendedDhanaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.ExtendedRajaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.LagnaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.MahapurushaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.NakshatraYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.NegativeYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.ParivarttanaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.PlanetaryYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.RajaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.SannyasaMokshaYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.SolarYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.SpecialYogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.Yoga
import com.jyotish.sakha.ephemeris.yoga.YogaAnalysis
import com.jyotish.sakha.ephemeris.yoga.YogaCategory
import com.jyotish.sakha.ephemeris.yoga.YogaContext
import com.jyotish.sakha.ephemeris.yoga.YogaEvaluator
import com.jyotish.sakha.ephemeris.yoga.YogaHelpers
import com.jyotish.sakha.ephemeris.yoga.YogaStrength

/**
 * Yoga Calculator - Orchestrator for Planetary Yoga Analysis
 *
 * This calculator uses the Strategy Pattern to evaluate different categories
 * of Vedic yogas. Each yoga category is handled by a specialized evaluator.
 * The system evaluates 500+ classical yogas from authoritative texts.
 *
 * Core Evaluators:
 * - RajaYogaEvaluator: Power and authority combinations
 * - DhanaYogaEvaluator: Wealth and prosperity combinations
 * - MahapurushaYogaEvaluator: Five great person yogas (Pancha Mahapurusha)
 * - NabhasaYogaEvaluator: Pattern-based planetary combinations
 * - ChandraYogaEvaluator: Moon-based combinations
 * - SolarYogaEvaluator: Sun-based combinations
 * - NegativeYogaEvaluator: Challenging combinations (Arishta)
 * - SpecialYogaEvaluator: Other significant combinations
 * - BhavaYogaEvaluator: House Lord Placements
 * - ConjunctionYogaEvaluator: Planetary Conjunctions
 * - AdvancedYogaEvaluator: Advanced specialized combinations
 *
 * Extended Evaluators (500+ yogas total):
 * - PlanetaryYogaEvaluator: Suryadi yogas, planetary dignity yogas (50+ yogas)
 * - NakshatraYogaEvaluator: Nakshatra-based combinations (40+ yogas)
 * - ArishtaYogaEvaluator: Comprehensive negative/poverty yogas (60+ yogas)
 * - LagnaYogaEvaluator: Ascendant-based yogas per sign (50+ yogas)
 * - SannyasaMokshaYogaEvaluator: Renunciation and spiritual yogas (30+ yogas)
 * - ExtendedRajaYogaEvaluator: Additional raja yoga variants (40+ yogas)
 * - ExtendedDhanaYogaEvaluator: Additional wealth yogas (40+ yogas)
 * - ParivarttanaYogaEvaluator: All 66 exchange combinations (66+ yogas)
 * - ClassicalNabhasaYogaEvaluator: Complete 32 Nabhasa yogas from Hora Sara
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS)
 * - Phaladeepika
 * - Saravali
 * - Jataka Parijata
 * - Brihat Jataka
 * - Hora Sara
 * - Uttara Kalamrita
 * - Laghu Parasari (Jataka Chandrika)
 *
 * @author JyotishSakha
 */
object YogaCalculator {

    /**
     * Registry of yoga evaluators
     *
     * Ordered by category importance for optimal evaluation:
     * 1. Core yoga evaluators (original)
     * 2. Extended evaluators for comprehensive 500+ yoga coverage
     */
    private val evaluators: List<YogaEvaluator> by lazy {
        listOf(
            // ===== Core Evaluators =====
            RajaYogaEvaluator(),
            DhanaYogaEvaluator(),
            MahapurushaYogaEvaluator(),
            ChandraYogaEvaluator(),
            SolarYogaEvaluator(),
            NegativeYogaEvaluator(),
            BhavaYogaEvaluator(),
            ConjunctionYogaEvaluator(),
            AdvancedYogaEvaluator(),
            SpecialYogaEvaluator(),

            // ===== Extended Evaluators (500+ additional yogas) =====
            // Extended Raja Yogas - Additional kingly combinations
            ExtendedRajaYogaEvaluator(),
            // Extended Dhana Yogas - Comprehensive wealth combinations
            ExtendedDhanaYogaEvaluator(),
            // Classical Nabhasa Yogas - Single authoritative 32 Nabhasa evaluator from Hora Sara
            ClassicalNabhasaYogaEvaluator(),
            // Arishta Yogas - Comprehensive negative combinations
            ArishtaYogaEvaluator(),
            // Planetary Yogas - Suryadi and dignity-based yogas
            PlanetaryYogaEvaluator(),
            // Nakshatra Yogas - Lunar mansion combinations
            NakshatraYogaEvaluator(),
            // Lagna Yogas - Ascendant-based combinations
            LagnaYogaEvaluator(),
            // Sannyasa & Moksha Yogas - Spiritual liberation combinations
            SannyasaMokshaYogaEvaluator(),
            // Parivarttana Yogas - All 66 exchange combinations
            ParivarttanaYogaEvaluator()
        )
    }

    /**
     * Analyze a Vedic chart for all yogas
     *
     * @param chart The Vedic chart to analyze
     * @param shadbalaAnalysis Optional Shadbala analysis for Shadbala-weighted yoga strength
     * @return Complete yoga analysis result
     */
    private val yogaCache = LruCache<String, YogaAnalysis>(16)

    private fun cacheKey(chart: VedicChart, hasShadbala: Boolean = false): String =
        ChartUtils.generateChartKey(chart) + "|" + chart.houseSystem.name + "|sb=" + hasShadbala

    fun getCachedYogas(chart: VedicChart, hasShadbala: Boolean = false): YogaAnalysis? =
        if (hasShadbala) yogaCache.get(cacheKey(chart, true))
        else yogaCache.get(cacheKey(chart, true)) ?: yogaCache.get(cacheKey(chart, false))

    fun calculateYogas(
        chart: VedicChart,
        shadbalaAnalysis: ShadbalaAnalysis? = null
    ): YogaAnalysis {
        val key = cacheKey(chart, shadbalaAnalysis != null)
        yogaCache.get(key)?.let { return it }

        // Build immutable Whole-Sign evaluation context once per call
        val context = YogaContext.from(chart, shadbalaAnalysis)

        // Collect and deduplicate yogas from all evaluators by canonical yoga identity key
        val deduplicated = LinkedHashMap<String, Yoga>()

        // Execute each evaluator
        evaluators.forEach { evaluator ->
            try {
                val yogas = evaluator.evaluate(context)
                yogas.forEach { yoga ->
                    val identityKey = canonicalYogaIdentityKey(yoga)
                    val existing = deduplicated[identityKey]
                    if (existing == null || shouldReplaceYoga(existing, yoga)) {
                        deduplicated[identityKey] = yoga
                    }
                }
            } catch (e: Exception) {
                // Log error safely (guard for pure JVM unit test environments without Android Log)
                runCatching {
                    android.util.Log.e("YogaCalculator", "Error in ${evaluator.category}: ${e.message}")
                }
            }
        }

        val allYogas = deduplicated.values.sortedByDescending { it.strengthPercentage }

        // Bucket yogas by each yoga's own category (not evaluator.category)
        val yogasByCategory = mutableMapOf<YogaCategory, MutableList<Yoga>>()
        YogaCategory.entries.forEach { category ->
            yogasByCategory[category] = mutableListOf()
        }
        allYogas.forEach { yoga ->
            yogasByCategory[yoga.category]?.add(yoga)
        }

        // Calculate overall strength
        val overallStrength = calculateOverallStrength(allYogas)

        // Determine dominant category
        val dominantCategory = determineDominantCategory(yogasByCategory)

        return YogaAnalysis(
            chart = chart,
            allYogas = allYogas,
            rajaYogas = yogasByCategory[YogaCategory.RAJA_YOGA] ?: emptyList(),
            dhanaYogas = yogasByCategory[YogaCategory.DHANA_YOGA] ?: emptyList(),
            mahapurushaYogas = yogasByCategory[YogaCategory.MAHAPURUSHA_YOGA] ?: emptyList(),
            nabhasaYogas = yogasByCategory[YogaCategory.NABHASA_YOGA] ?: emptyList(),
            chandraYogas = yogasByCategory[YogaCategory.CHANDRA_YOGA] ?: emptyList(),
            solarYogas = yogasByCategory[YogaCategory.SOLAR_YOGA] ?: emptyList(),
            negativeYogas = yogasByCategory[YogaCategory.NEGATIVE_YOGA] ?: emptyList(),
            specialYogas = yogasByCategory[YogaCategory.SPECIAL_YOGA] ?: emptyList(),
            bhavaYogas = yogasByCategory[YogaCategory.BHAVA_YOGA] ?: emptyList(),
            conjunctionYogas = yogasByCategory[YogaCategory.CONJUNCTION_YOGA] ?: emptyList(),
            dominantYogaCategory = dominantCategory,
            overallYogaStrength = overallStrength
        ).also { yogaCache.put(key, it) }
    }

    /**
     * Build a canonical identity key for deduplicating overlapping yogas across evaluators.
     */
    internal fun canonicalYogaIdentityKey(yoga: Yoga): String {
        val raw = yoga.name
            .lowercase()
            .replace(Regex("\\s*\\([^)]*\\)"), "")
            .replace("sankhya yoga", "")
            .replace("yoga", "")
            .replace("shakata", "sakata")
            .replace("vallaki", "veena")
            .replace("mahalaxmi", "mahalakshmi")
            .replace("parivarttana", "parivartana")
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')

        // For generic multi-instance yoga names, include canonical sorted planet set
        val isGenericName = raw in setOf(
            "raja", "dhana", "parivartana", "parivartana_raja", "kendra_trikona_raja",
            "conjunction", "bhava", "neecha_bhanga_raja", "neecha_bhanga"
        )
        return if (isGenericName && yoga.planets.isNotEmpty()) {
            val planetKey = yoga.planets.distinct().sortedBy { it.ordinal }.joinToString(",") { it.name }
            "$raw|$planetKey"
        } else {
            raw
        }
    }

    private fun shouldReplaceYoga(existing: Yoga, candidate: Yoga): Boolean {
        if (candidate.detailedResult != null && existing.detailedResult == null) return true
        if (existing.detailedResult != null && candidate.detailedResult == null) return false
        return candidate.strengthPercentage > existing.strengthPercentage
    }

    /**
     * Calculate overall yoga strength for the chart
     */
    private fun calculateOverallStrength(yogas: List<Yoga>): Double {
        if (yogas.isEmpty()) return 0.0

        // Weight auspicious yogas positively, negative yogas reduce score
        var totalPositive = 0.0
        var totalNegative = 0.0
        var positiveCount = 0
        var negativeCount = 0

        yogas.forEach { yoga ->
            if (yoga.isAuspicious) {
                totalPositive += yoga.strengthPercentage
                positiveCount++
            } else {
                totalNegative += yoga.strengthPercentage
                negativeCount++
            }
        }

        val positiveAvg = if (positiveCount > 0) totalPositive / positiveCount else 0.0
        val negativeAvg = if (negativeCount > 0) totalNegative / negativeCount else 0.0

        // Overall formula: positive average with negative reduction
        val overall = positiveAvg - (negativeAvg * 0.3)
        return overall.coerceIn(0.0, 100.0)
    }

    /**
     * Determine the dominant yoga category based on count and strength
     */
    private fun determineDominantCategory(
        yogasByCategory: Map<YogaCategory, List<Yoga>>
    ): YogaCategory {
        // Score each category based on count and strength
        val categoryScores = yogasByCategory.mapValues { (_, yogas) ->
            if (yogas.isEmpty()) 0.0
            else yogas.size * (yogas.sumOf { it.strengthPercentage } / yogas.size)
        }

        // Return highest scoring category (prefer non-negative)
        val nonNegativeScores = categoryScores.filter { it.key != YogaCategory.NEGATIVE_YOGA }
        return if (nonNegativeScores.isEmpty() || nonNegativeScores.values.all { it == 0.0 }) {
            YogaCategory.SPECIAL_YOGA
        } else {
            nonNegativeScores.maxByOrNull { it.value }?.key ?: YogaCategory.SPECIAL_YOGA
        }
    }

    // ==================== QUICK CHECK METHODS ====================

    /**
     * Quick check for Raja Yoga presence
     */
    fun hasRajaYoga(chart: VedicChart): Boolean {
        return RajaYogaEvaluator().evaluate(chart).isNotEmpty()
    }

    /**
     * Quick check for Mahapurusha Yoga presence
     */
    fun hasMahapurushaYoga(chart: VedicChart): Boolean {
        return MahapurushaYogaEvaluator().evaluate(chart).isNotEmpty()
    }

    /**
     * Quick check for Gaja-Kesari Yoga presence
     */
    fun hasGajaKesariYoga(chart: VedicChart): Boolean {
        return ChandraYogaEvaluator().evaluate(chart).any {
            it.name.contains("Gaja-Kesari")
        }
    }

    /**
     * Quick check for Kala Sarpa Yoga presence
     */
    fun hasKalaSarpaYoga(chart: VedicChart): Boolean {
        return NegativeYogaEvaluator().evaluate(chart).any {
            it.name.contains("Kala Sarpa")
        }
    }

    /**
     * Quick check for Dhana Yoga presence
     */
    fun hasDhanaYoga(chart: VedicChart): Boolean {
        return DhanaYogaEvaluator().evaluate(chart).isNotEmpty()
    }

    /**
     * Get count of auspicious vs negative yogas (for summary display)
     */
    fun getYogaSummary(chart: VedicChart): Pair<Int, Int> {
        val analysis = calculateYogas(chart)
        val auspicious = analysis.allYogas.count { it.isAuspicious }
        val negative = analysis.allYogas.count { !it.isAuspicious }
        return Pair(auspicious, negative)
    }

    /**
     * Get the strongest yoga in the chart
     */
    fun getStrongestYoga(chart: VedicChart): Yoga? {
        val analysis = calculateYogas(chart)
        return analysis.allYogas.filter { it.isAuspicious }.maxByOrNull { it.strengthPercentage }
    }

    /**
     * Get the most challenging yoga in the chart
     */
    fun getMostChallengingYoga(chart: VedicChart): Yoga? {
        val analysis = calculateYogas(chart)
        return analysis.allYogas.filter { !it.isAuspicious }.maxByOrNull { it.strengthPercentage }
    }
}
