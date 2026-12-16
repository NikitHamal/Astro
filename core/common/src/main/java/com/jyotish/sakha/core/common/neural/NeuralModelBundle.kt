package com.jyotish.sakha.core.common.neural

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

/**
 * Pure-Kotlin loader and validator for the shared int8 NRSR v1 model bundle.
 * Zero native ML runtime dependencies; validates magic, version, length, and CRC32.
 */
class NeuralModelBundle private constructor(
    val version: Int,
    val checksum: Long,
    val routerBuckets: Int,
    val routerHidden: Int,
    val routerOut: Int,
    val rankerIn: Int,
    val rankerH1: Int,
    val rankerH2: Int,
    val rankerOut: Int,
    val routerW1: QuantizedLayer,
    val routerW2: QuantizedLayer,
    val rankerW1: QuantizedLayer,
    val rankerW2: QuantizedLayer,
    val rankerW3: QuantizedLayer
) {
    class QuantizedLayer(
        val weights: ByteArray,
        val scales: FloatArray,
        val biases: FloatArray,
        val inDim: Int,
        val outDim: Int
    )

    companion object {
        const val RESOURCE_PATH = "neural/neural_models_v1.bin"
        private const val HEADER_SIZE = 32
        private const val EXPECTED_VERSION = 1

        @Volatile
        private var cachedDefault: NeuralModelBundle? = null

        @Volatile
        private var loadAttempted: Boolean = false

        fun loadDefault(): NeuralModelBundle? {
            if (loadAttempted) return cachedDefault
            synchronized(this) {
                if (loadAttempted) return cachedDefault
                loadAttempted = true
                cachedDefault = runCatching {
                    val stream = NeuralModelBundle::class.java.classLoader
                        ?.getResourceAsStream(RESOURCE_PATH)
                        ?: return@runCatching null
                    stream.use { parse(it.readBytes()) }
                }.getOrNull()
                return cachedDefault
            }
        }

        fun parse(bytes: ByteArray): NeuralModelBundle? {
            if (bytes.size < HEADER_SIZE) return null
            if (bytes[0] != 0x4E.toByte() || bytes[1] != 0x52.toByte() ||
                bytes[2] != 0x53.toByte() || bytes[3] != 0x52.toByte()
            ) {
                return null
            }

            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val version = buf.getInt(4)
            if (version != EXPECTED_VERSION) return null

            val payloadSize = buf.getInt(8)
            val expectedCrc = buf.getInt(12).toLong() and 0xFFFFFFFFL
            if (payloadSize <= 0 || HEADER_SIZE + payloadSize != bytes.size) return null

            val crc = CRC32()
            crc.update(bytes, HEADER_SIZE, payloadSize)
            if (crc.value != expectedCrc) return null

            val routerBuckets = buf.getShort(16).toInt() and 0xFFFF
            val routerHidden = buf.getShort(18).toInt() and 0xFFFF
            val routerOut = buf.getShort(20).toInt() and 0xFFFF
            val rankerIn = buf.getShort(24).toInt() and 0xFFFF
            val rankerH1 = buf.getShort(26).toInt() and 0xFFFF
            val rankerH2 = buf.getShort(28).toInt() and 0xFFFF
            val rankerOut = buf.getShort(30).toInt() and 0xFFFF

            if (routerBuckets <= 0 || routerHidden <= 0 || routerOut <= 0 ||
                rankerIn <= 0 || rankerH1 <= 0 || rankerH2 <= 0 || rankerOut <= 0
            ) {
                return null
            }

            var offset = HEADER_SIZE

            fun readLayer(inDim: Int, outDim: Int): QuantizedLayer? {
                val wBytes = inDim * outDim
                val sBytes = outDim * 4
                val bBytes = outDim * 4
                if (offset + wBytes + sBytes + bBytes > bytes.size) return null

                val weights = bytes.copyOfRange(offset, offset + wBytes)
                offset += wBytes

                val scales = FloatArray(outDim)
                for (i in 0 until outDim) {
                    scales[i] = buf.getFloat(offset)
                    offset += 4
                }

                val biases = FloatArray(outDim)
                for (i in 0 until outDim) {
                    biases[i] = buf.getFloat(offset)
                    offset += 4
                }

                return QuantizedLayer(weights, scales, biases, inDim, outDim)
            }

            val rW1 = readLayer(routerBuckets, routerHidden) ?: return null
            val rW2 = readLayer(routerHidden, routerOut) ?: return null
            val sW1 = readLayer(rankerIn, rankerH1) ?: return null
            val sW2 = readLayer(rankerH1, rankerH2) ?: return null
            val sW3 = readLayer(rankerH2, rankerOut) ?: return null

            if (offset != bytes.size) return null

            return NeuralModelBundle(
                version = version,
                checksum = expectedCrc,
                routerBuckets = routerBuckets,
                routerHidden = routerHidden,
                routerOut = routerOut,
                rankerIn = rankerIn,
                rankerH1 = rankerH1,
                rankerH2 = rankerH2,
                rankerOut = rankerOut,
                routerW1 = rW1,
                routerW2 = rW2,
                rankerW1 = sW1,
                rankerW2 = sW2,
                rankerW3 = sW3
            )
        }
    }
}
