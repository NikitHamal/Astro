package com.jyotish.sakha.core.common.neural

import kotlin.math.exp

/**
 * Pure-Kotlin 2-layer int8 MLP multilingual intent router (~200KB weights).
 * Classifies English, Nepali Devanagari, and Romanized Nepali queries into
 * multi-label tool bundles, transit sensitivity probability, and divisional chart hints.
 */
object NeuralIntentRouter {

    enum class IntentBundle(val id: String, val index: Int) {
        CHART_CORE("chart_core", 0),
        DASHA_TIMING("dasha_timing", 1),
        TRANSIT_GOCHAR("transit_gochar", 2),
        YOGAS_STRENGTH("yogas_strength", 3),
        CAREER_FINANCE("career_finance", 4),
        MARRIAGE_LOVE("marriage_love", 5),
        HEALTH_MEDICAL("health_medical", 6),
        REMEDIES_GUIDANCE("remedies_guidance", 7),
        PANCHANG_MUHURTA("panchang_muhurta", 8),
        MATCHMAKING_COMPAT("matchmaking_compat", 9),
        YEARLY_FORECAST("yearly_forecast", 10),
        CHILDREN_EDUCATION_FAMILY("children_education_family", 11);

        companion object {
            val ALL: List<IntentBundle> = entries.toList()
        }
    }

    const val TRANSIT_HEAD_INDEX = 12
    val VARGA_NAMES: List<String> = listOf("D2", "D4", "D7", "D9", "D10", "D12", "D24")
    const val DEFAULT_BUNDLE_THRESHOLD = 0.45f
    const val DEFAULT_CONFIDENCE_THRESHOLD = 0.55f
    const val DEFAULT_TRANSIT_THRESHOLD = 0.50f
    const val DEFAULT_VARGA_THRESHOLD = 0.45f

    data class RouterPrediction(
        val available: Boolean,
        val rawProbs: FloatArray,
        val bundleScores: Map<IntentBundle, Float>,
        val topBundles: List<IntentBundle>,
        val transitSensitivity: Float,
        val divisionalHints: List<String>,
        val confidence: Float
    ) {
        val isTransitSensitive: Boolean
            get() = transitSensitivity >= DEFAULT_TRANSIT_THRESHOLD
    }

    fun route(
        query: String,
        bundle: NeuralModelBundle? = NeuralModelBundle.loadDefault(),
        topK: Int = 3
    ): RouterPrediction {
        if (bundle == null || query.isBlank()) {
            return emptyPrediction(available = bundle != null)
        }

        val probs = inferRaw(query, bundle)
        val bundleScores = LinkedHashMap<IntentBundle, Float>(IntentBundle.ALL.size)
        for (b in IntentBundle.ALL) {
            bundleScores[b] = if (b.index < probs.size) probs[b.index] else 0f
        }

        val sorted = IntentBundle.ALL.sortedByDescending { bundleScores[it] ?: 0f }
        val topProb = bundleScores[sorted.first()] ?: 0f
        val aboveThreshold = sorted.filter { (bundleScores[it] ?: 0f) >= DEFAULT_BUNDLE_THRESHOLD }
        val selected = when {
            aboveThreshold.isNotEmpty() -> aboveThreshold.take(topK)
            topProb >= 0.25f -> sorted.take(1)
            else -> emptyList()
        }

        val transitProb = if (TRANSIT_HEAD_INDEX < probs.size) probs[TRANSIT_HEAD_INDEX] else 0f
        val vargaHints = mutableListOf<String>()
        for (i in VARGA_NAMES.indices) {
            val pIdx = 13 + i
            if (pIdx < probs.size && probs[pIdx] >= DEFAULT_VARGA_THRESHOLD) {
                vargaHints.add(VARGA_NAMES[i])
            }
        }

        return RouterPrediction(
            available = true,
            rawProbs = probs,
            bundleScores = bundleScores,
            topBundles = selected,
            transitSensitivity = transitProb,
            divisionalHints = vargaHints,
            confidence = topProb
        )
    }

    fun inferRaw(query: String, bundle: NeuralModelBundle): FloatArray {
        val feats = CharNgramHasher.extract(query, bundle.routerBuckets)
        if (feats.indices.isEmpty()) return FloatArray(bundle.routerOut)

        val w1 = bundle.routerW1
        val hidden = FloatArray(bundle.routerHidden)
        val hDim = bundle.routerHidden
        val indices = feats.indices
        val values = feats.values

        for (j in 0 until hDim) {
            var acc = 0f
            for (k in indices.indices) {
                val wq = w1.weights[indices[k] * hDim + j].toInt()
                acc += values[k] * wq
            }
            val pre = acc * w1.scales[j] + w1.biases[j]
            hidden[j] = if (pre > 0f) pre else 0f
        }

        val w2 = bundle.routerW2
        val outDim = bundle.routerOut
        val probs = FloatArray(outDim)
        for (o in 0 until outDim) {
            var acc = 0f
            for (j in 0 until hDim) {
                val hj = hidden[j]
                if (hj == 0f) continue
                val wq = w2.weights[j * outDim + o].toInt()
                acc += hj * wq
            }
            val logit = acc * w2.scales[o] + w2.biases[o]
            probs[o] = (1.0 / (1.0 + exp(-logit.toDouble()))).toFloat()
        }
        return probs
    }

    private fun emptyPrediction(available: Boolean): RouterPrediction = RouterPrediction(
        available = available,
        rawProbs = FloatArray(20),
        bundleScores = emptyMap(),
        topBundles = emptyList(),
        transitSensitivity = 0f,
        divisionalHints = emptyList(),
        confidence = 0f
    )
}
