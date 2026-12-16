package com.jyotish.sakha.core.common.neural

/**
 * Pure-Kotlin pairwise int8 MLP salience ranker.
 * Re-orders deterministic Vedic items (yogas, planetary influences, life areas, remedies)
 * by active Dasha, transit, Ashtakavarga, dignity, and house salience without mutating
 * any underlying astrological calculations.
 */
object SalienceRanker {

    const val FEATURE_DIM = 16

    data class SalienceFeatures(
        val staticStrength: Float = 0f,
        val mahadashaMatch: Float = 0f,
        val antardashaMatch: Float = 0f,
        val pratyantardashaMatch: Float = 0f,
        val transitAspectHit: Float = 0f,
        val transitBeneficHit: Float = 0f,
        val transitMaleficHit: Float = 0f,
        val ashtakavargaBindu: Float = 0.5f,
        val dignityScore: Float = 0f,
        val houseWeight: Float = 0f,
        val isAuspicious: Float = 1f,
        val isAfflictedOrCritical: Float = 0f,
        val isRetrogradeOrCombust: Float = 0f,
        val cancellationPenalty: Float = 0f,
        val itemTypeRemedy: Float = 0f,
        val itemTypeTransitOrArea: Float = 0f
    ) {
        fun toFloatArray(): FloatArray = floatArrayOf(
            staticStrength.coerceIn(0f, 1f),
            mahadashaMatch.coerceIn(0f, 1f),
            antardashaMatch.coerceIn(0f, 1f),
            pratyantardashaMatch.coerceIn(0f, 1f),
            transitAspectHit.coerceIn(0f, 1f),
            transitBeneficHit.coerceIn(0f, 1f),
            transitMaleficHit.coerceIn(0f, 1f),
            ashtakavargaBindu.coerceIn(0f, 1f),
            dignityScore.coerceIn(-1f, 1f),
            houseWeight.coerceIn(-1f, 1f),
            isAuspicious.coerceIn(0f, 1f),
            isAfflictedOrCritical.coerceIn(0f, 1f),
            isRetrogradeOrCombust.coerceIn(0f, 1f),
            cancellationPenalty.coerceIn(0f, 1f),
            itemTypeRemedy.coerceIn(0f, 1f),
            itemTypeTransitOrArea.coerceIn(0f, 1f)
        )
    }

    fun score(
        features: FloatArray,
        bundle: NeuralModelBundle? = NeuralModelBundle.loadDefault()
    ): Float? {
        if (bundle == null || features.size < bundle.rankerIn) return null
        return scoreWithBuffers(
            features = features,
            bundle = bundle,
            h1 = FloatArray(bundle.rankerH1),
            h2 = FloatArray(bundle.rankerH2)
        )
    }

    private fun scoreWithBuffers(
        features: FloatArray,
        bundle: NeuralModelBundle,
        h1: FloatArray,
        h2: FloatArray
    ): Float {
        val w1 = bundle.rankerW1
        val w2 = bundle.rankerW2
        val w3 = bundle.rankerW3
        val inDim = bundle.rankerIn
        val h1Dim = bundle.rankerH1
        val h2Dim = bundle.rankerH2
        val w1Weights = w1.weights
        val w2Weights = w2.weights
        val w3Weights = w3.weights

        h1.fill(0f)
        for (i in 0 until inDim) {
            val xi = features[i]
            if (xi == 0f) continue
            val off = i * h1Dim
            for (j in 0 until h1Dim) {
                h1[j] += xi * w1Weights[off + j].toInt()
            }
        }
        val w1Scales = w1.scales
        val w1Biases = w1.biases
        for (j in 0 until h1Dim) {
            val pre = h1[j] * w1Scales[j] + w1Biases[j]
            h1[j] = if (pre > 0f) pre else 0f
        }

        h2.fill(0f)
        for (j in 0 until h1Dim) {
            val hj = h1[j]
            if (hj == 0f) continue
            val off = j * h2Dim
            for (k in 0 until h2Dim) {
                h2[k] += hj * w2Weights[off + k].toInt()
            }
        }
        val w2Scales = w2.scales
        val w2Biases = w2.biases
        var acc = 0f
        for (k in 0 until h2Dim) {
            val pre = h2[k] * w2Scales[k] + w2Biases[k]
            if (pre > 0f) {
                acc += pre * w3Weights[k].toInt()
            }
        }
        return acc * w3.scales[0] + w3.biases[0]
    }

    fun score(
        features: SalienceFeatures,
        bundle: NeuralModelBundle? = NeuralModelBundle.loadDefault()
    ): Float? = score(features.toFloatArray(), bundle)

    /**
     * Re-orders [items] by descending neural salience score.
     * Falls back safely to [fallbackOrder] (or input order) if model weights are unavailable.
     */
    fun <T> rank(
        items: List<T>,
        bundle: NeuralModelBundle? = NeuralModelBundle.loadDefault(),
        fallbackOrder: ((List<T>) -> List<T>)? = null,
        featureExtractor: (T) -> SalienceFeatures
    ): List<T> {
        if (items.size <= 1) return items
        if (bundle == null) return fallbackOrder?.invoke(items) ?: items

        val h1 = FloatArray(bundle.rankerH1)
        val h2 = FloatArray(bundle.rankerH2)
        val scores = FloatArray(items.size)
        for (i in items.indices) {
            val feats = featureExtractor(items[i]).toFloatArray()
            scores[i] = scoreWithBuffers(feats, bundle, h1, h2)
        }
        val order = items.indices.sortedWith(
            compareByDescending<Int> { scores[it] }.thenBy { it }
        )
        return order.map { items[it] }
    }
}
