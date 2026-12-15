package com.jyotish.sakha.data.ai.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureNanoTime

class AstroAgentStreamCleaningTest {

    /**
     * Exact pre-optimization implementation for parity and benchmark comparison.
     */
    private fun legacyStripToolCode(content: String): String {
        var cleaned = content
        cleaned = cleaned.replace(Regex("<tool_code>[\\s\\S]*?</tool_code>"), "")
        cleaned = cleaned.replace(Regex("<tool_code>[\\s\\S]*$"), "")
        cleaned = cleaned.replace("</tool_code>", "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»\s*\{[\s\S]*?\}\s*««/TOOL_CALL»»"""), "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»[\s\S]*?««/TOOL_CALL»»"""), "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»\s*\{[\s\S]+$"""), "")
        cleaned = cleaned.replace("««/TOOL_CALL»»", "")
        return cleaned.trim()
    }

    private fun assertStreamingParity(chunks: List<String>, expectMarker: Boolean) {
        val cleaner = AstroAgent.IncrementalToolStreamCleaner()
        val raw = StringBuilder()
        for ((index, chunk) in chunks.withIndex()) {
            raw.append(chunk)
            val expected = legacyStripToolCode(raw.toString())
            val actual = cleaner.append(chunk)
            assertEquals("Mismatch at chunk $index (chunk='$chunk')", expected, actual)
        }
        assertEquals(legacyStripToolCode(raw.toString()), cleaner.currentCleanContent())
        assertEquals(expectMarker, cleaner.sawToolMarker)
    }

    @Test
    fun plainTextAndNonMarkerAngleBracketsPreserveTrimming() {
        val chunks = listOf(
            "  ",
            "Jupiter in 9th house ",
            "means 2 < 3 and «auspicious» ",
            "growth in dharma.  \n"
        )
        assertStreamingParity(chunks, expectMarker = false)
        assertEquals(
            "Jupiter in 9th house means 2 < 3 and «auspicious» growth in dharma.",
            AstroAgent.stripToolCode(chunks.joinToString(""))
        )
    }

    @Test
    fun completeToolCodeAndToolCallBlocksAreStripped() {
        val chunks = listOf(
            "Checking your chart. ",
            "<tool_code>{\"name\":\"get_chart_snapshot\",\"arguments\":{}}</tool_code>",
            " Also checking dasha: ",
            "««TOOL_CALL»» {\"name\":\"get_dasha_timeline\",\"arguments\":{\"system\":\"vimshottari\"}} ««/TOOL_CALL»»",
            " Done."
        )
        assertStreamingParity(chunks, expectMarker = true)
        assertEquals(
            "Checking your chart.  Also checking dasha:  Done.",
            AstroAgent.stripToolCode(chunks.joinToString(""))
        )
    }

    @Test
    fun unclosedToolBlocksAtStreamEndAreStripped() {
        val unclosedToolCode = listOf(
            "Intro text ",
            "<tool_code>{\"name\":\"get_yoga_summary\""
        )
        assertStreamingParity(unclosedToolCode, expectMarker = true)

        val unclosedToolCall = listOf(
            "Intro text ",
            "««TOOL_CALL»» ",
            "{\"name\":\"get_yoga_summary\",\"arguments\":{}"
        )
        assertStreamingParity(unclosedToolCall, expectMarker = true)
    }

    @Test
    fun strayClosingTagsAndMixedMarkersMatchLegacy() {
        val strayClose = listOf(
            "Before </tool",
            "_code> middle ««/TOOL_",
            "CALL»» after"
        )
        assertStreamingParity(strayClose, expectMarker = true)

        val strayBeforeOpen = listOf(
            "Hello </tool_code> ",
            "<tool_code>{\"name\":\"x\"}"
        )
        assertStreamingParity(strayBeforeOpen, expectMarker = true)

        val doubleAnglePrefix = listOf(
            "Value <<tool",
            "_code>{\"name\":\"x\"}</tool_code> ok"
        )
        assertStreamingParity(doubleAnglePrefix, expectMarker = true)
    }

    @Test
    fun markersSplitAcrossEveryChunkSizeMatchLegacyStepByStep() {
        val payload = "  Start <tool_code>{\"name\":\"a\"}</tool_code> mid " +
            "««TOOL_CALL»» {\"name\":\"b\",\"arguments\":{\"k\":1}} ««/TOOL_CALL»» " +
            "stray </tool_code> and ««/TOOL_CALL»» tail <tool_code>unclosed"

        for (chunkSize in listOf(1, 2, 3, 5, 7, 13)) {
            val chunks = payload.chunked(chunkSize)
            assertStreamingParity(chunks, expectMarker = true)
        }
    }

    @Test
    fun parseToolCallsFastPathSkipsRegexWhenNoMarkers() {
        val text = "  Your Moon is in Rohini nakshatra.  "
        val (clean, calls) = AstroAgent.parseToolCallsFromText(text)
        assertEquals("Your Moon is in Rohini nakshatra.", clean)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun parseToolCallsStripsBlocksAndHandlesMalformedJson() {
        val text = "Reading: <tool_code>{\"name\":\"get_chart\",\"arguments\":{\"id\":1}}</tool_code> " +
            "and ««TOOL_CALL»» {\"name\":\"get_dasha\",\"args\":{\"sys\":\"yogini\"}} ««/TOOL_CALL»» " +
            "and ««TOOL_CALL»» {not valid json} ««/TOOL_CALL»» " +
            "and ««TOOL_CALL»» {\"name\":\"tail_tool\",\"parameters\":{}}"

        val (clean, calls) = AstroAgent.parseToolCallsFromText(text)
        assertEquals("Reading:  and  and  and", clean)

        // Note: on Android JVM unit tests without a real org.json implementation, JSONObject
        // may throw or return default values, which parseToolCallsFromText safely catches.
        // If org.json is available on the test classpath, verify parsed tool calls as well.
        val hasRealOrgJson = try {
            org.json.JSONObject("{\"a\":1}").optString("a", "") == "1"
        } catch (_: Throwable) {
            false
        }
        if (hasRealOrgJson) {
            assertEquals(3, calls.size)
            assertEquals("get_dasha", calls[0].name)
            assertEquals("tail_tool", calls[1].name)
            assertEquals("get_chart", calls[2].name)
        }

        // Fenced <tool_code> blocks are still stripped by stripToolCode
        val fenced = "Before <tool_code>```json\n{\"name\":\"get_chart\"}\n```</tool_code> after"
        assertEquals("Before  after", AstroAgent.stripToolCode(fenced))
    }

    @Test
    fun benchmark200ChunkStreamLinearScaling() {
        val chunks = List(200) { i ->
            when (i) {
                60 -> "<tool_code>{\"name\":\"get_chart_snapshot\",\"arguments\":{}}</tool_code>"
                120 -> "««TOOL_CALL»» {\"name\":\"get_dasha_timeline\"} ««/TOOL_CALL»»"
                else -> "Chunk $i: Jupiter aspects the lagna bringing steady wisdom and clarity. "
            }
        }

        fun runLegacy(): String {
            val sb = StringBuilder()
            var last = ""
            for (chunk in chunks) {
                sb.append(chunk)
                last = legacyStripToolCode(sb.toString())
            }
            return last
        }

        fun runIncremental(): String {
            val cleaner = AstroAgent.IncrementalToolStreamCleaner()
            var last = ""
            for (chunk in chunks) {
                last = cleaner.append(chunk)
            }
            return last
        }

        // Verify identical output
        val legacyResult = runLegacy()
        val incrementalResult = runIncremental()
        assertEquals(legacyResult, incrementalResult)
        assertFalse(incrementalResult.contains("<tool_code>"))
        assertFalse(incrementalResult.contains("««TOOL_CALL»»"))

        // Warmup
        repeat(3) {
            runLegacy()
            runIncremental()
        }

        val iterations = 10
        var legacyTotalNs = 0L
        var incrementalTotalNs = 0L
        repeat(iterations) {
            legacyTotalNs += measureNanoTime { runLegacy() }
            incrementalTotalNs += measureNanoTime { runIncremental() }
        }

        val legacyAvgMs = (legacyTotalNs / iterations) / 1_000_000.0
        val incrementalAvgMs = (incrementalTotalNs / iterations) / 1_000_000.0
        val speedup = legacyAvgMs / incrementalAvgMs.coerceAtLeast(0.0001)
        println(
            "200-chunk stream cleaning benchmark: " +
                "legacy=${"%.2f".format(legacyAvgMs)} ms, " +
                "incremental=${"%.2f".format(incrementalAvgMs)} ms, " +
                "speedup=${"%.2f".format(speedup)}x"
        )
        assertTrue(
            "Expected incremental cleaner (${incrementalAvgMs}ms) to be faster than legacy (${legacyAvgMs}ms)",
            incrementalTotalNs < legacyTotalNs
        )
    }
}
