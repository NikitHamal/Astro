package com.jyotish.sakha.ephemeris.ml

import android.content.res.AssetManager
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp

/**
 * Zero-dependency pure-Kotlin quantized MLP (QMLP v1) runtime.
 *
 * Reads the exact same compact binary asset (`model.qmlp`) used by AstroWeb's
 * pure-JS runtime, executing int8-quantized dense layers with float32 per-layer
 * scales and float32 biases completely offline.
 */
class RectifierModelRuntime private constructor(
    val version: Int,
    val inputDim: Int,
    val quantType: Int,
    private val layers: List<QuantizedDenseLayer>
) {

    data class QuantizedDenseLayer(
        val inDim: Int,
        val outDim: Int,
        val activation: Int,
        val weightScale: Float,
        val weights: ByteArray,
        val biases: FloatArray
    )

    data class PredictionResult(
        val score: Float,
        val source: String
    )

    val layerCount: Int
        get() = layers.size

    fun predict(features: FloatArray): Float {
        require(features.size == inputDim) {
            "Feature length mismatch: expected $inputDim, got ${features.size}"
        }
        var current = features

        for (layer in layers) {
            val next = FloatArray(layer.outDim)
            val weights = layer.weights
            val biases = layer.biases
            val scale = layer.weightScale
            val inDim = layer.inDim
            val activation = layer.activation

            for (o in 0 until layer.outDim) {
                var acc = 0.0
                val rowOffset = o * inDim
                for (i in 0 until inDim) {
                    acc += current[i].toDouble() * weights[rowOffset + i].toInt().toDouble()
                }
                var value = ((acc.toFloat() * scale) + biases[o])
                when (activation) {
                    ACTIVATION_RELU -> if (value < 0f) value = 0f
                    ACTIVATION_SIGMOID -> {
                        val clipped = value.toDouble().coerceIn(-60.0, 60.0)
                        value = (1.0 / (1.0 + exp(-clipped))).toFloat()
                    }
                }
                next[o] = value
            }
            current = next
        }

        val raw = current.firstOrNull() ?: 0f
        return if (raw.isFinite()) raw.coerceIn(0f, 1f) else 0f
    }

    fun predictOrFallback(features: FloatArray, fallbackScore: Float): PredictionResult {
        return try {
            PredictionResult(score = predict(features), source = SOURCE_ML)
        } catch (_: Exception) {
            PredictionResult(score = fallbackScore.coerceIn(0f, 1f), source = SOURCE_RULE)
        }
    }

    companion object {
        const val DEFAULT_ASSET_PATH = "models/rectifier/model.qmlp"
        const val SOURCE_ML = "ml"
        const val SOURCE_RULE = "rule"

        private const val MAGIC_QMLP = 0x504C4D51 // 'QMLP' in little-endian
        private const val FORMAT_VERSION = 1
        private const val QUANT_INT8_SYMMETRIC = 1
        private const val ACTIVATION_LINEAR = 0
        private const val ACTIVATION_RELU = 1
        private const val ACTIVATION_SIGMOID = 2

        private fun align4(offset: Int): Int = (offset + 3) and 3.inv()

        fun fromBytes(bytes: ByteArray): RectifierModelRuntime {
            require(bytes.size >= 12) { "Invalid QMLP binary: header truncated" }
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

            val magic = buf.getInt(0)
            require(magic == MAGIC_QMLP) { "Invalid QMLP binary: bad magic" }
            val version = buf.getShort(4).toInt() and 0xFFFF
            require(version == FORMAT_VERSION) { "Unsupported QMLP version: $version" }
            val numLayers = buf.getShort(6).toInt() and 0xFFFF
            val inputDim = buf.getShort(8).toInt() and 0xFFFF
            val quantType = buf.getShort(10).toInt() and 0xFFFF
            require(numLayers >= 1 && inputDim >= 1 && quantType == QUANT_INT8_SYMMETRIC) {
                "Invalid QMLP header parameters"
            }

            var offset = 12
            var expectedIn = inputDim
            val layers = ArrayList<QuantizedDenseLayer>(numLayers)

            for (layerIdx in 0 until numLayers) {
                require(offset + 12 <= bytes.size) {
                    "Invalid QMLP binary: layer $layerIdx header truncated"
                }
                val inDim = buf.getShort(offset).toInt() and 0xFFFF
                val outDim = buf.getShort(offset + 2).toInt() and 0xFFFF
                val activation = buf.get(offset + 4).toInt() and 0xFF
                val weightScale = buf.getFloat(offset + 8)
                offset += 12

                require(inDim == expectedIn && outDim >= 1 && weightScale.isFinite()) {
                    "Invalid QMLP layer $layerIdx dimensions or scale"
                }
                require(
                    activation == ACTIVATION_LINEAR ||
                        activation == ACTIVATION_RELU ||
                        activation == ACTIVATION_SIGMOID
                ) {
                    "Unsupported activation $activation in layer $layerIdx"
                }

                val weightCount = inDim * outDim
                require(offset + weightCount <= bytes.size) {
                    "Invalid QMLP binary: layer $layerIdx weights truncated"
                }
                val weights = bytes.copyOfRange(offset, offset + weightCount)
                offset = align4(offset + weightCount)

                val biasBytes = outDim * 4
                require(offset + biasBytes <= bytes.size) {
                    "Invalid QMLP binary: layer $layerIdx biases truncated"
                }
                val biases = FloatArray(outDim) { b -> buf.getFloat(offset + b * 4) }
                offset += biasBytes

                layers += QuantizedDenseLayer(
                    inDim = inDim,
                    outDim = outDim,
                    activation = activation,
                    weightScale = weightScale,
                    weights = weights,
                    biases = biases
                )
                expectedIn = outDim
            }

            return RectifierModelRuntime(version, inputDim, quantType, layers)
        }

        fun fromAsset(
            assetManager: AssetManager,
            assetPath: String = DEFAULT_ASSET_PATH
        ): RectifierModelRuntime? {
            return try {
                val bytes = assetManager.open(assetPath).use { it.readBytes() }
                fromBytes(bytes)
            } catch (_: Exception) {
                null
            }
        }
    }
}
