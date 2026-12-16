package com.jyotish.sakha.core.common.neural

import java.text.Normalizer
import java.util.Locale
import kotlin.math.ln1p
import kotlin.math.sqrt

/**
 * Shared Unicode codepoint 3..5-gram FNV-1a 4096-bucket sparse feature extractor.
 * Matches AstroWeb js/ai/neural/char_ngram_hasher.js bit-for-bit across English,
 * Nepali Devanagari, and Romanized Nepali.
 */
object CharNgramHasher {
    const val DEFAULT_BUCKETS = 4096

    class SparseFeatures(
        val indices: IntArray,
        val values: FloatArray
    )

    fun normalizeQuery(text: String): String {
        if (text.isBlank()) return ""
        val nfc = Normalizer.normalize(text, Normalizer.Form.NFC).lowercase(Locale.ROOT)
        val sb = StringBuilder(nfc.length + 2)
        var prevSpace = true
        var i = 0
        while (i < nfc.length) {
            val cp = nfc.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isWs = Character.isWhitespace(cp)
            if (isWs) {
                if (!prevSpace) {
                    sb.append(' ')
                    prevSpace = true
                }
            } else {
                sb.appendCodePoint(cp)
                prevSpace = false
            }
            i += charCount
        }
        val trimmed = sb.toString().trim()
        if (trimmed.isEmpty()) return ""
        return " $trimmed "
    }

    private fun fnv1aCodePoints(codePoints: IntArray, start: Int, len: Int): Int {
        var hash = 0x811c9dc5.toInt()
        for (i in start until start + len) {
            val cp = codePoints[i]
            hash = (hash xor (cp and 0xff)) * 0x01000193
            hash = (hash xor ((cp ushr 8) and 0xff)) * 0x01000193
            hash = (hash xor ((cp ushr 16) and 0xff)) * 0x01000193
            hash = (hash xor ((cp ushr 24) and 0xff)) * 0x01000193
        }
        return hash
    }

    fun extract(text: String, buckets: Int = DEFAULT_BUCKETS): SparseFeatures {
        val normalized = normalizeQuery(text)
        if (normalized.isEmpty()) {
            return SparseFeatures(IntArray(0), FloatArray(0))
        }

        val cpCount = normalized.codePointCount(0, normalized.length)
        val codePoints = IntArray(cpCount)
        var idx = 0
        var ci = 0
        while (ci < normalized.length) {
            val cp = normalized.codePointAt(ci)
            codePoints[idx++] = cp
            ci += Character.charCount(cp)
        }

        val mask = buckets - 1
        val counts = HashMap<Int, Int>(cpCount * 3)
        for (n in 3..5) {
            if (cpCount < n) continue
            for (i in 0..(cpCount - n)) {
                val bucket = fnv1aCodePoints(codePoints, i, n) and mask
                counts[bucket] = (counts[bucket] ?: 0) + 1
            }
        }

        if (counts.isEmpty()) {
            return SparseFeatures(IntArray(0), FloatArray(0))
        }

        val sortedKeys = counts.keys.toIntArray()
        sortedKeys.sort()

        val values = FloatArray(sortedKeys.size)
        var normSq = 0f
        for (i in sortedKeys.indices) {
            val v = ln1p(counts[sortedKeys[i]]!!.toDouble()).toFloat()
            values[i] = v
            normSq += v * v
        }
        val invNorm = if (normSq > 0f) (1.0 / sqrt(normSq.toDouble())).toFloat() else 1f
        for (i in values.indices) {
            values[i] = values[i] * invNorm
        }
        return SparseFeatures(sortedKeys, values)
    }
}
