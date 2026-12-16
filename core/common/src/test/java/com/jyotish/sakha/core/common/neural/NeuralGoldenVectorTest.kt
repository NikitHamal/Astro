package com.jyotish.sakha.core.common.neural

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class NeuralGoldenVectorTest {

    @Test
    fun bundleLoadsPassesChecksumAndStaysUnderSizeBudget() {
        val stream = NeuralModelBundle::class.java.classLoader
            ?.getResourceAsStream(NeuralModelBundle.RESOURCE_PATH)
        assertNotNull("Model resource missing from classpath", stream)
        val bytes = stream!!.use { it.readBytes() }
        assertTrue(
            "Model binary must stay under 350KB, actual=${bytes.size}",
            bytes.size < 350 * 1024
        )

        val bundle = NeuralModelBundle.loadDefault()
        assertNotNull("Default NeuralModelBundle failed to load or failed CRC32", bundle)
        assertEquals(1, bundle!!.version)
        assertEquals(4096, bundle.routerBuckets)
        assertEquals(48, bundle.routerHidden)
        assertEquals(20, bundle.routerOut)
        assertEquals(16, bundle.rankerIn)
    }

    @Test
    fun corruptedBundleReturnsNullAndRankerFallsBackSafely() {
        val bytes = NeuralModelBundle::class.java.classLoader!!
            .getResourceAsStream(NeuralModelBundle.RESOURCE_PATH)!!.use { it.readBytes() }
        val corrupted = bytes.copyOf()
        corrupted[corrupted.size - 1] = (corrupted[corrupted.size - 1].toInt() xor 0xFF).toByte()

        assertNull("Corrupted bundle must fail CRC32", NeuralModelBundle.parse(corrupted))
        assertNull("Truncated bundle must fail parsing", NeuralModelBundle.parse(byteArrayOf(1, 2, 3)))

        val items = listOf("first", "second", "third")
        val fallback = SalienceRanker.rank(items, bundle = null) { SalienceRanker.SalienceFeatures() }
        assertEquals(items, fallback)
    }

    @Test
    fun goldenVectorsMatchWithin1e4Tolerance() {
        val bundle = NeuralModelBundle.loadDefault()!!
        val jsonText = NeuralGoldenVectorTest::class.java.classLoader!!
            .getResourceAsStream("neural/golden_vectors_v1.json")!!
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val parsed = MiniJson.parse(jsonText) as Map<*, *>
        val expectedChecksum = parsed["checksumHex"] as String
        assertEquals(expectedChecksum, "%08x".format(bundle.checksum))

        // Verify Router golden vectors
        val routerVectors = parsed["router"] as List<*>
        assertTrue("Expected at least 10 router golden vectors", routerVectors.size >= 10)
        for (entryAny in routerVectors) {
            val entry = entryAny as Map<*, *>
            val query = entry["query"] as String
            val expectedProbs = (entry["probs"] as List<*>).map { (it as Number).toFloat() }
            val expectedTop = (entry["topBundles"] as List<*>).map { it as String }
            val expectedTransit = (entry["transitSensitivity"] as Number).toFloat()

            val pred = NeuralIntentRouter.route(query, bundle, topK = 3)
            assertTrue("Router should be available for query='$query'", pred.available)
            assertEquals(expectedProbs.size, pred.rawProbs.size)
            for (i in expectedProbs.indices) {
                val diff = abs(pred.rawProbs[i] - expectedProbs[i])
                assertTrue(
                    "Router prob[$i] mismatch for '$query': expected=${expectedProbs[i]} actual=${pred.rawProbs[i]} diff=$diff",
                    diff <= 1e-4f
                )
            }
            val actualTop3 = NeuralIntentRouter.IntentBundle.ALL
                .sortedByDescending { pred.bundleScores[it] ?: 0f }
                .take(3)
                .map { it.id }
            assertEquals("Top-3 bundle order mismatch for '$query'", expectedTop, actualTop3)
            assertTrue(
                "Transit sensitivity mismatch for '$query'",
                abs(pred.transitSensitivity - expectedTransit) <= 1e-4f
            )
        }

        // Verify Salience Ranker golden vectors
        val rankerObj = parsed["ranker"] as Map<*, *>
        val rankerItems = rankerObj["items"] as List<*>
        val expectedOrder = (rankerObj["expectedOrder"] as List<*>).map { it as String }

        val scoredIds = mutableListOf<Pair<String, Float>>()
        for (itemAny in rankerItems) {
            val item = itemAny as Map<*, *>
            val id = item["id"] as String
            val feats = (item["features"] as List<*>).map { (it as Number).toFloat() }.toFloatArray()
            val expectedScore = (item["score"] as Number).toFloat()

            val actualScore = SalienceRanker.score(feats, bundle)!!
            val diff = abs(actualScore - expectedScore)
            assertTrue(
                "Ranker score mismatch for '$id': expected=$expectedScore actual=$actualScore diff=$diff",
                diff <= 1e-4f
            )
            scoredIds.add(id to actualScore)
        }
        val actualOrder = scoredIds.sortedByDescending { it.second }.map { it.first }
        assertEquals("Salience ranker ordering mismatch", expectedOrder, actualOrder)
        assertTrue(
            "Active Mahadasha+transit yoga must rank ahead of dormant high-static yoga",
            actualOrder.indexOf("mahadasha_transit_active_yoga") < actualOrder.indexOf("dormant_high_static_yoga")
        )
    }

    @Test
    fun inferenceLatencyStaysUnder10msBudget() {
        val bundle = NeuralModelBundle.loadDefault()!!
        val candidates = List(100) { idx ->
            SalienceRanker.SalienceFeatures(
                staticStrength = (idx % 100) / 100f,
                mahadashaMatch = if (idx % 7 == 0) 1f else 0f,
                antardashaMatch = if (idx % 5 == 0) 1f else 0f,
                transitAspectHit = if (idx % 3 == 0) 0.8f else 0f,
                ashtakavargaBindu = 0.6f,
                dignityScore = 0.3f,
                houseWeight = 0.5f
            )
        }

        // Warm up JIT for both router and batch ranker
        repeat(50) {
            NeuralIntentRouter.route("aaja mero gochar kasto chha", bundle)
            SalienceRanker.rank(candidates, bundle) { it }
        }

        val samplesMs = DoubleArray(10) {
            val t0 = System.nanoTime()
            val routePred = NeuralIntentRouter.route("आज मेरो गोचर कस्तो छ", bundle)
            val ranked = SalienceRanker.rank(candidates, bundle) { it }
            assertTrue(routePred.available)
            assertEquals(100, ranked.size)
            (System.nanoTime() - t0) / 1_000_000.0
        }.sorted()
        val medianMs = samplesMs[samplesMs.size / 2]

        assertTrue("Combined routing + 100-item ranking median=${medianMs}ms (limit 10ms)", medianMs < 10.0)
    }

    /** Minimal zero-dependency JSON parser for JVM golden-vector fixture verification. */
    private object MiniJson {
        fun parse(src: String): Any? {
            val p = Parser(src)
            return p.parseValue()
        }

        private class Parser(private val s: String) {
            private var i = 0
            private fun skipWs() { while (i < s.length && s[i].isWhitespace()) i++ }

            fun parseValue(): Any? {
                skipWs()
                return when (s[i]) {
                    '{' -> parseObject()
                    '[' -> parseArray()
                    '"' -> parseString()
                    't', 'f' -> parseBool()
                    'n' -> { i += 4; null }
                    else -> parseNumber()
                }
            }

            private fun parseObject(): Map<String, Any?> {
                i++ // '{'
                val map = LinkedHashMap<String, Any?>()
                skipWs()
                if (s[i] == '}') { i++; return map }
                while (true) {
                    skipWs()
                    val k = parseString()
                    skipWs()
                    i++ // ':'
                    map[k] = parseValue()
                    skipWs()
                    if (s[i] == '}') { i++; break }
                    i++ // ','
                }
                return map
            }

            private fun parseArray(): List<Any?> {
                i++ // '['
                val list = ArrayList<Any?>()
                skipWs()
                if (s[i] == ']') { i++; return list }
                while (true) {
                    list.add(parseValue())
                    skipWs()
                    if (s[i] == ']') { i++; break }
                    i++ // ','
                }
                return list
            }

            private fun parseString(): String {
                i++ // '"'
                val sb = StringBuilder()
                while (i < s.length && s[i] != '"') {
                    if (s[i] == '\\') {
                        i++
                        when (val c = s[i++]) {
                            '"', '\\', '/' -> sb.append(c)
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = s.substring(i, i + 4)
                                sb.append(hex.toInt(16).toChar())
                                i += 4
                            }
                            else -> sb.append(c)
                        }
                    } else {
                        sb.append(s[i++])
                    }
                }
                i++ // '"'
                return sb.toString()
            }

            private fun parseBool(): Boolean {
                return if (s.startsWith("true", i)) { i += 4; true } else { i += 5; false }
            }

            private fun parseNumber(): Double {
                val start = i
                if (s[i] == '-') i++
                while (i < s.length && (s[i].isDigit() || s[i] in ".eE+-")) i++
                return s.substring(start, i).toDouble()
            }
        }
    }
}
