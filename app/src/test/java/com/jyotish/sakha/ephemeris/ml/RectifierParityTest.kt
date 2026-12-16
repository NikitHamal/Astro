package com.jyotish.sakha.ephemeris.ml

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RectifierParityTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun goldenCasesMatchJavaScriptFeaturesAndScoresWithin1e4() {
        val modelBytes = javaClass.classLoader!!
            .getResourceAsStream("models/rectifier/model.qmlp")!!
            .use { it.readBytes() }
        assertTrue("Quantized model must be <= 25 KB, was ${modelBytes.size}", modelBytes.size <= 25 * 1024)

        val runtime = RectifierModelRuntime.fromBytes(modelBytes)
        assertEquals(RectifierFeatureEngine.FEATURE_COUNT, runtime.inputDim)

        val goldenText = javaClass.classLoader!!
            .getResourceAsStream("rectifier_golden_parity.json")!!
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val root = json.parseToJsonElement(goldenText).jsonObject
        val cases = root["cases"]!!.jsonArray
        assertTrue("Expected at least 20 golden parity cases", cases.size >= 20)

        val coveredEventTypes = mutableSetOf<String>()
        data class ParsedCase(
            val id: String,
            val chart: RectifierFeatureEngine.ChartInput,
            val dashas: List<RectifierFeatureEngine.DashaPeriodInput>,
            val event: RectifierFeatureEngine.LifeEventInput,
            val transit: RectifierFeatureEngine.TransitInput?,
            val expectedFeatures: List<Float>,
            val expectedRuleScore: Double,
            val expectedMlScore: Double
        )

        val parsedCases = cases.map { caseEl ->
            val obj = caseEl.jsonObject
            val id = obj["id"]!!.jsonPrimitive.content
            val chart = parseChart(obj["chart"]!!.jsonObject)
            val dashas = parseDashas(obj["dasha"]!!.jsonObject)
            val eventObj = obj["event"]!!.jsonObject
            val event = RectifierFeatureEngine.LifeEventInput(
                type = eventObj["type"]!!.jsonPrimitive.content,
                dateIso = eventObj["date"]!!.jsonPrimitive.content,
                significance = eventObj["significance"]?.jsonPrimitive?.doubleOrNull ?: 3.0
            )
            coveredEventTypes += RectifierFeatureEngine.normalizeLifeEventType(event.type)
            val transitEl = obj["transit"]
            val transit = if (transitEl != null && transitEl !is JsonNull) {
                parseTransit(transitEl.jsonObject)
            } else {
                null
            }
            val expected = obj["expected"]!!.jsonObject
            ParsedCase(
                id = id,
                chart = chart,
                dashas = dashas,
                event = event,
                transit = transit,
                expectedFeatures = expected["features"]!!.jsonArray.map { it.jsonPrimitive.double.toFloat() },
                expectedRuleScore = expected["ruleScore"]!!.jsonPrimitive.double,
                expectedMlScore = expected["mlScore"]!!.jsonPrimitive.double
            )
        }

        // Warm up JIT with a single pass before timing 24-case offline feature extraction + inference
        val warmupFeatures = RectifierFeatureEngine.extractFeatures(
            parsedCases[0].chart, parsedCases[0].dashas, parsedCases[0].event, parsedCases[0].transit
        )
        runtime.predict(warmupFeatures)

        val startNs = System.nanoTime()
        for (tc in parsedCases) {
            val features = RectifierFeatureEngine.extractFeatures(tc.chart, tc.dashas, tc.event, tc.transit)
            assertEquals("Feature length mismatch on ${tc.id}", 142, features.size)
            for (i in features.indices) {
                val diff = abs(features[i] - tc.expectedFeatures[i])
                assertTrue(
                    "Feature[$i] mismatch on ${tc.id}: kotlin=${features[i]} js=${tc.expectedFeatures[i]} diff=$diff",
                    diff <= 1e-4f
                )
            }

            val rule = RectifierFeatureEngine.evaluateRuleBasedAlignment(tc.chart, tc.dashas, tc.event, tc.transit)
            val ruleDiff = abs(rule.score - tc.expectedRuleScore)
            assertTrue("Rule score mismatch on ${tc.id}: kotlin=${rule.score} js=${tc.expectedRuleScore}", ruleDiff <= 1e-4)

            val mlScore = runtime.predict(features).toDouble()
            val mlDiff = abs(mlScore - tc.expectedMlScore)
            assertTrue("ML score mismatch on ${tc.id}: kotlin=$mlScore js=${tc.expectedMlScore} diff=$mlDiff", mlDiff <= 1e-4)
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        assertTrue("24-case offline inference should run in < 100 ms, took ${elapsedMs}ms", elapsedMs < 100.0)

        for (eventType in RectifierFeatureEngine.LIFE_EVENT_TYPES) {
            assertTrue("Missing golden coverage for event type $eventType", eventType in coveredEventTypes)
        }
    }

    @Test
    fun corruptBinaryRejectedAndPredictOrFallbackUsesRuleScore() {
        var threw = false
        try {
            RectifierModelRuntime.fromBytes(byteArrayOf(0, 1, 2, 3, 4))
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected corrupt binary to throw", threw)

        val modelBytes = javaClass.classLoader!!
            .getResourceAsStream("models/rectifier/model.qmlp")!!
            .use { it.readBytes() }
        val runtime = RectifierModelRuntime.fromBytes(modelBytes)
        val fallback = runtime.predictOrFallback(FloatArray(10), 0.58f)
        assertEquals(RectifierModelRuntime.SOURCE_RULE, fallback.source)
        assertEquals(0.58f, fallback.score, 1e-5f)
        assertNotNull(runtime)
    }

    private fun parsePos(obj: JsonObject): RectifierFeatureEngine.PlanetPosInput {
        val rasi = obj["rasi"]?.jsonObject
        return RectifierFeatureEngine.PlanetPosInput(
            longitude = obj["lon"]?.jsonPrimitive?.doubleOrNull,
            signIndex = rasi?.get("index")?.jsonPrimitive?.intOrNull,
            degreeInSign = rasi?.get("degrees")?.jsonPrimitive?.doubleOrNull,
            house = obj["house"]?.jsonPrimitive?.intOrNull
        )
    }

    private fun parseChart(obj: JsonObject): RectifierFeatureEngine.ChartInput {
        val lagna = parsePos(obj["lagna"]!!.jsonObject)
        val planets = obj["planets"]!!.jsonObject.mapValues { (_, v) -> parsePos(v.jsonObject) }
        val d9Planets = obj["divisionals"]?.jsonObject
            ?.get("D9")?.jsonObject
            ?.get("planets")?.jsonObject
            ?.mapValues { (_, v) -> parsePos(v.jsonObject) }
            ?: emptyMap()
        return RectifierFeatureEngine.ChartInput(
            lagna = lagna,
            planets = planets,
            d9Planets = d9Planets
        )
    }

    private fun parsePeriod(obj: JsonObject): RectifierFeatureEngine.DashaPeriodInput {
        val subArray: JsonArray? = (obj["pratyantardashas"] ?: obj["antardashas"])?.jsonArray
        return RectifierFeatureEngine.DashaPeriodInput(
            planet = obj["planet"]!!.jsonPrimitive.content,
            startEpochMs = RectifierFeatureEngine.parseDateEpochMs(obj["start"]!!.jsonPrimitive.content)!!,
            endEpochMs = RectifierFeatureEngine.parseDateEpochMs(obj["end"]!!.jsonPrimitive.content)!!,
            subPeriods = subArray?.map { parsePeriod(it.jsonObject) } ?: emptyList()
        )
    }

    private fun parseDashas(obj: JsonObject): List<RectifierFeatureEngine.DashaPeriodInput> {
        return obj["vimshottari"]!!.jsonArray.map { parsePeriod(it.jsonObject) }
    }

    private fun parseTransit(obj: JsonObject): RectifierFeatureEngine.TransitInput {
        val planets = obj["planets"]!!.jsonObject.mapValues { (_, v) -> parsePos(v.jsonObject) }
        return RectifierFeatureEngine.TransitInput(planets = planets)
    }
}
