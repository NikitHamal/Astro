package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.VedicChart

/**
 * Yoga Evaluator Interface - Strategy Pattern for Yoga Calculations
 *
 * This interface defines the contract for all yoga evaluators.
 * Each evaluator is responsible for detecting specific categories of yogas
 * based on classical Vedic texts:
 * - Brihat Parasara Hora Shastra (BPHS)
 * - Phaladeepika
 * - Saravali
 * - Jataka Parijata
 *
 * Implementations:
 * - RajaYogaEvaluator: Power and authority combinations
 * - DhanaYogaEvaluator: Wealth and prosperity combinations
 * - MahapurushaYogaEvaluator: Five great person yogas
 * - NabhasaYogaEvaluator: Pattern-based planetary combinations
 * - ChandraYogaEvaluator: Moon-based combinations
 * - SolarYogaEvaluator: Sun-based combinations
 * - NegativeYogaEvaluator: Challenging combinations
 * - SpecialYogaEvaluator: Other significant combinations
 *
 * @author JyotishSakha
 */
interface YogaEvaluator {

    /**
     * The category of yogas this evaluator handles
     */
    val category: YogaCategory

    /**
     * Evaluate the chart using the canonical Whole-Sign [YogaContext].
     *
     * @param context Precomputed Whole-Sign yoga evaluation context
     * @return List of detected yogas
     */
    fun evaluate(context: YogaContext): List<Yoga>

    /**
     * Convenience wrapper for quick-check callers that only have a [VedicChart].
     */
    fun evaluate(chart: VedicChart): List<Yoga> = evaluate(YogaContext.from(chart))
}
