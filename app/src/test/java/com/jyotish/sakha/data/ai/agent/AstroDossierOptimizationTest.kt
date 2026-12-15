package com.jyotish.sakha.data.ai.agent

import android.content.ContextWrapper
import android.content.SharedPreferences
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.data.ai.provider.AiGenerationSettings
import com.jyotish.sakha.data.ai.provider.AiMessage
import com.jyotish.sakha.data.ai.provider.AiProvider
import com.jyotish.sakha.data.ai.provider.ProviderConfig
import com.jyotish.sakha.data.ai.provider.ProviderConfigStore
import com.jyotish.sakha.data.ai.provider.ProviderModel
import com.jyotish.sakha.data.ai.provider.ProviderProtocol
import com.jyotish.sakha.data.ai.provider.StreamEvent
import com.jyotish.sakha.data.ai.provider.ToolCall
import com.jyotish.sakha.data.ai.provider.ToolDefinition
import com.jyotish.sakha.data.local.ChartDao
import com.jyotish.sakha.data.local.ChartEntity
import com.jyotish.sakha.data.local.ChartSummaryTuple
import com.jyotish.sakha.data.local.ConversationDao
import com.jyotish.sakha.data.local.ConversationEntity
import com.jyotish.sakha.data.local.MessageEntity
import com.jyotish.sakha.data.localization.LocalizationManager
import com.jyotish.sakha.data.preferences.AstrologySettingsManager
import com.jyotish.sakha.data.repository.ChartRepository
import com.jyotish.sakha.data.repository.ConversationRepository
import com.jyotish.sakha.ephemeris.AyanamsaType
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.ephemeris.TransitAnalyzer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import swisseph.SwissEph
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicInteger
import kotlin.system.measureNanoTime

class AstroDossierOptimizationTest {

    private val fixedTransitTime: LocalDateTime = LocalDateTime.of(2026, 6, 15, 10, 30, 0)

    private fun createHarness(
        profileCharts: Map<Long, ChartEntity>,
        simulatedDbDelayMs: Long = 0L
    ): TestHarness {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "astro-test-${System.nanoTime()}").apply {
            mkdirs()
        }
        val fakeContext = FakeContext(tempDir)
        val settingsManager = AstrologySettingsManager(fakeContext)
        val localizationManager = LocalizationManager(fakeContext)
        val swissEph = SwissEph()
        swissEph.swe_set_ephe_path(tempDir.absolutePath)
        swissEph.swe_set_sid_mode(AyanamsaType.LAHIRI.sweConstant, 0.0, 0.0)

        val ephemerisEngine = SwissEphemerisEngine(
            context = fakeContext,
            swissEph = swissEph,
            ephemerisPath = tempDir.absolutePath,
            ayanamsaType = AyanamsaType.LAHIRI,
            hasHighPrecisionEphemeris = false,
            hasJplEphemeris = false,
            astroSettings = settingsManager
        )
        val transitAnalyzer = TransitAnalyzer(localizationManager, ephemerisEngine)
        val countingDao = CountingChartDao(profileCharts, simulatedDbDelayMs)
        val chartRepository = ChartRepository(countingDao)
        val conversationRepository = ConversationRepository(FakeConversationDao())
        val providerStore = ProviderConfigStore(fakeContext)

        val dashaCalls = AtomicInteger(0)
        val transitCalls = AtomicInteger(0)

        val toolExecutor = AstroToolExecutor(
            chartRepository = chartRepository,
            ephemerisEngine = ephemerisEngine,
            transitAnalyzer = transitAnalyzer,
            appContext = fakeContext
        ).apply {
            nowProvider = { fixedTransitTime }
            dashaTimelineCalculator = { chart ->
                dashaCalls.incrementAndGet()
                DashaCalculator.calculateDashaTimeline(chart)
            }
            transitChartCalculator = { birthData ->
                transitCalls.incrementAndGet()
                ephemerisEngine.calculateVedicChart(birthData)
            }
        }

        val capturedConversations = mutableListOf<List<AiMessage>>()
        val fakeProvider = object : AiProvider {
            override val protocol: ProviderProtocol = ProviderProtocol.OPENAI_COMPATIBLE

            override suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>> =
                Result.success(emptyList())

            override fun chatStream(
                messages: List<AiMessage>,
                model: String,
                config: ProviderConfig,
                settings: AiGenerationSettings,
                tools: List<ToolDefinition>?
            ): Flow<StreamEvent> = flow {
                capturedConversations.add(messages.toList())
                emit(StreamEvent(type = "content", text = "Reading ready."))
                emit(StreamEvent(type = "finish"))
            }
        }
        val fakeProviderConfig = ProviderConfig(
            id = "test",
            name = "Test Provider",
            description = "Test",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "http://localhost",
            apiKey = "test-key",
            isBuiltIn = false,
            requiresApiKey = false,
            enabled = true,
            models = emptyList()
        )

        val agent = AstroAgent(
            toolExecutor = toolExecutor,
            conversationRepository = conversationRepository,
            providerStore = providerStore
        ).apply {
            resolveProvider = { fakeProvider to fakeProviderConfig }
            settingsProvider = {
                AiGenerationSettings(
                    attachChartDossier = true,
                    enableTools = true,
                    maxAgentSteps = 4
                )
            }
        }

        return TestHarness(
            agent = agent,
            toolExecutor = toolExecutor,
            ephemerisEngine = ephemerisEngine,
            countingDao = countingDao,
            dashaCalls = dashaCalls,
            transitCalls = transitCalls,
            capturedConversations = capturedConversations
        )
    }

    private fun buildFixtureChartEntity(
        engine: SwissEphemerisEngine,
        id: Long,
        name: String,
        dateTime: LocalDateTime,
        lat: Double,
        lon: Double,
        timezone: String,
        location: String
    ): ChartEntity {
        val chart = engine.calculateVedicChart(
            BirthData(
                name = name,
                dateTime = dateTime,
                latitude = lat,
                longitude = lon,
                timezone = timezone,
                location = location,
                gender = Gender.FEMALE
            )
        )
        return ChartEntity(
            id = id,
            name = chart.birthData.name,
            dateTime = chart.birthData.dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            latitude = chart.birthData.latitude,
            longitude = chart.birthData.longitude,
            timezone = chart.birthData.timezone,
            location = chart.birthData.location,
            julianDay = chart.julianDay,
            ayanamsa = chart.ayanamsa,
            ayanamsaName = chart.ayanamsaName,
            ascendant = chart.ascendant,
            midheaven = chart.midheaven,
            planetPositions = chart.planetPositions,
            houseCusps = chart.houseCusps,
            houseSystem = chart.houseSystem.name,
            gender = chart.birthData.gender.name
        )
    }

    private fun createFixtureEntities(): Map<Long, ChartEntity> {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "astro-fixture-${System.nanoTime()}").apply {
            mkdirs()
        }
        val fakeContext = FakeContext(tempDir)
        val settingsManager = AstrologySettingsManager(fakeContext)
        val swissEph = SwissEph()
        swissEph.swe_set_ephe_path(tempDir.absolutePath)
        swissEph.swe_set_sid_mode(AyanamsaType.LAHIRI.sweConstant, 0.0, 0.0)
        val engine = SwissEphemerisEngine(
            context = fakeContext,
            swissEph = swissEph,
            ephemerisPath = tempDir.absolutePath,
            ayanamsaType = AyanamsaType.LAHIRI,
            hasHighPrecisionEphemeris = false,
            hasJplEphemeris = false,
            astroSettings = settingsManager
        )
        return mapOf(
            1L to buildFixtureChartEntity(
                engine = engine,
                id = 1L,
                name = "Asha",
                dateTime = LocalDateTime.of(1994, 4, 14, 9, 15, 0),
                lat = 27.7172,
                lon = 85.3240,
                timezone = "Asia/Kathmandu",
                location = "Kathmandu, Nepal"
            ),
            2L to buildFixtureChartEntity(
                engine = engine,
                id = 2L,
                name = "Bikram",
                dateTime = LocalDateTime.of(1990, 11, 22, 18, 45, 0),
                lat = 28.6139,
                lon = 77.2090,
                timezone = "Asia/Kolkata",
                location = "New Delhi, India"
            )
        )
    }

    @Test
    fun coldRunAgentStream_queriesRoomOnceAndDeduplicatesDashaAndTransit() = runBlocking {
        val fixtures = createFixtureEntities()
        val harness = createHarness(fixtures)

        val events = harness.agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "How is my career this year?")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()

        // Acceptance Criterion 1: 1 Room lookup instead of 17
        assertEquals("Expected exactly 1 Room getChartById lookup on cold runAgentStream", 1, harness.countingDao.getChartByIdCount.get())
        // Acceptance Criterion 2: 1 dasha calculation (not 5) and 1 transit calculation (not 2)
        assertEquals("Expected exactly 1 Vimshottari dasha calculation", 1, harness.dashaCalls.get())
        assertEquals("Expected exactly 1 transit ephemeris calculation", 1, harness.transitCalls.get())

        // Verify tool_executing / tool_result event ordering matches DOSSIER_SPECS exactly
        val toolEvents = events.filter { it.type == "tool_executing" || it.type == "tool_result" }
        assertEquals(AstroAgent.DOSSIER_SPECS.size * 2, toolEvents.size)
        AstroAgent.DOSSIER_SPECS.forEachIndexed { index, (expectedName, _) ->
            val execEvent = toolEvents[index * 2]
            val resultEvent = toolEvents[index * 2 + 1]
            assertEquals("tool_executing", execEvent.type)
            assertEquals(expectedName, execEvent.toolName)
            assertEquals("tool_result", resultEvent.type)
            assertEquals(expectedName, resultEvent.toolName)
            val resultMap = resultEvent.toolResult as? Map<*, *>
            assertNotNull(resultMap)
            assertEquals(true, resultMap?.get("ok"))
        }

        // Verify stream finished cleanly
        assertEquals("done", events.last().type)
        assertTrue(harness.capturedConversations.single().any { it.content.contains("ATTACHED CHART DOSSIER") })
    }

    @Test
    fun followUpTurnReusesCachedDossier_andProfileSwitchBuildsFreshDossier() = runBlocking {
        val fixtures = createFixtureEntities()
        val harness = createHarness(fixtures)

        // Turn 1: Profile 1 (cold)
        harness.agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Turn 1")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()

        assertEquals(1, harness.countingDao.getChartByIdCount.get())
        assertEquals(1, harness.dashaCalls.get())
        assertEquals(1, harness.transitCalls.get())

        // Turn 2: Profile 1 follow-up (dossier cached, only 1 fresh profile lookup for current turn)
        val turn2Events = harness.agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Turn 2")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()

        assertEquals(2, harness.countingDao.getChartByIdCount.get())
        assertEquals(1, harness.dashaCalls.get())
        assertEquals(1, harness.transitCalls.get())
        assertTrue("Cached dossier should not re-emit dossier tool events", turn2Events.none { it.type == "tool_executing" })

        // Turn 3: Switch to Profile 2 (fresh dossier built with 1 DB lookup, 1 dasha, 1 transit)
        val turn3Events = harness.agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Turn 3")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 2L
        ).toList()

        assertEquals(3, harness.countingDao.getChartByIdCount.get())
        assertEquals(2, harness.dashaCalls.get())
        assertEquals(2, harness.transitCalls.get())
        assertEquals(AstroAgent.DOSSIER_SPECS.size, turn3Events.count { it.type == "tool_executing" })
        val profile2DossierMsg = harness.capturedConversations.last().first { it.content.contains("ATTACHED CHART DOSSIER") }
        assertTrue(profile2DossierMsg.content.contains("Bikram"))
    }

    @Test
    fun nullOrMissingProfile_skipsDossierWithFallbackPromptContextAndNoCrash() = runBlocking {
        val fixtures = createFixtureEntities()
        val harness = createHarness(fixtures)

        // Case 1: No profile selected (null)
        val nullEvents = harness.agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Read my chart")),
            providerId = "test",
            model = "test-model",
            currentProfileId = null
        ).toList()

        assertEquals(0, harness.countingDao.getChartByIdCount.get())
        assertEquals(0, harness.dashaCalls.get())
        assertEquals(0, harness.transitCalls.get())
        assertEquals("done", nullEvents.last().type)
        val nullConv = harness.capturedConversations.last()
        assertFalse(nullConv.any { it.content.contains("ATTACHED CHART DOSSIER") })
        assertTrue(nullConv.any { it.content.contains("no current profile is selected") })

        // Case 2: Missing profile ID (not in DB)
        val missingEvents = harness.agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Read my chart")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 999L
        ).toList()

        assertEquals(1, harness.countingDao.getChartByIdCount.get())
        assertEquals(0, harness.dashaCalls.get())
        assertEquals(0, harness.transitCalls.get())
        assertEquals("done", missingEvents.last().type)
        val missingConv = harness.capturedConversations.last()
        assertFalse(missingConv.any { it.content.contains("ATTACHED CHART DOSSIER") })
        assertTrue(missingConv.any { it.content.contains("no current profile is selected") })
    }

    @Test
    fun regression_coldBuildDossierNeverExceedsSingleLookupDashaOrTransit() = runBlocking {
        val fixtures = createFixtureEntities()
        val harness = createHarness(fixtures)
        harness.toolExecutor.setCurrentProfileId(1L)

        val events = mutableListOf<StreamEvent>()
        val collector = kotlinx.coroutines.flow.FlowCollector<StreamEvent> { events.add(it) }
        val dossier = with(harness.agent) {
            collector.buildDossier(profileId = 1L, config = AgentConfig())
        }

        assertTrue(dossier.isNotBlank())
        assertTrue(
            "Regression: buildDossier exceeded 1 chart lookup (got ${harness.countingDao.getChartByIdCount.get()})",
            harness.countingDao.getChartByIdCount.get() <= 1
        )
        assertEquals(1, harness.countingDao.getChartByIdCount.get())
        assertTrue(
            "Regression: buildDossier recomputed dasha timeline (got ${harness.dashaCalls.get()})",
            harness.dashaCalls.get() <= 1
        )
        assertEquals(1, harness.dashaCalls.get())
        assertTrue(
            "Regression: buildDossier recomputed transit ephemeris (got ${harness.transitCalls.get()})",
            harness.transitCalls.get() <= 1
        )
        assertEquals(1, harness.transitCalls.get())
    }

    @Test
    fun parity_optimizedDossierAndPredictiveInsightsMatchSequentialBaselineExactly() = runBlocking {
        val fixtures = createFixtureEntities()
        val config = AgentConfig()

        // 1. Baseline: sequential uncached execution (context = null for every step)
        val baselineHarness = createHarness(fixtures)
        baselineHarness.toolExecutor.setCurrentProfileId(1L)
        val baselinePredictive = baselineHarness.toolExecutor.execute(
            ToolCall(id = "p0", name = "get_predictive_insights", arguments = "{\"maxEvents\":20}")
        )
        val baselineDossier = buildSequentialBaselineDossier(baselineHarness.toolExecutor, config)

        // Verify baseline query/calc counts match the problem statement (16 in buildDossier + 1 in get_current_profile = 17)
        // Here we ran 1 standalone get_predictive_insights (3 queries, 1 dasha, 1 transit) + 14 dossier steps (16 queries, 5 dasha, 2 transit)
        assertEquals(19, baselineHarness.countingDao.getChartByIdCount.get())
        assertEquals(6, baselineHarness.dashaCalls.get())
        assertEquals(3, baselineHarness.transitCalls.get())

        // 2. Optimized: request-scoped parallel buildDossier
        val optimizedHarness = createHarness(fixtures)
        optimizedHarness.toolExecutor.setCurrentProfileId(1L)
        val optimizedEvents = mutableListOf<StreamEvent>()
        val collector = kotlinx.coroutines.flow.FlowCollector<StreamEvent> { optimizedEvents.add(it) }
        val optimizedDossier = with(optimizedHarness.agent) {
            collector.buildDossier(profileId = 1L, config = config)
        }
        val optimizedPredictive = optimizedEvents
            .last { it.type == "tool_result" && it.toolName == "get_predictive_insights" }
            .toolResult as? Map<*, *>

        assertEquals(1, optimizedHarness.countingDao.getChartByIdCount.get())
        assertEquals(1, optimizedHarness.dashaCalls.get())
        assertEquals(1, optimizedHarness.transitCalls.get())

        // Exact string parity for the assembled dossier
        assertEquals("Assembled dossier must match sequential baseline exactly", baselineDossier, optimizedDossier)

        // Exact payload parity for get_predictive_insights
        assertNotNull(optimizedPredictive)
        assertEquals(baselinePredictive, optimizedPredictive)
        assertEquals(true, optimizedPredictive?.get("ok"))
        assertNotNull(optimizedPredictive?.get("transits"))
        assertNotNull(optimizedPredictive?.get("currentDasha"))
    }

    @Test
    fun publicExecuteContract_unchangedForDirectModelLoopCalls() = runBlocking {
        val fixtures = createFixtureEntities()
        val harness = createHarness(fixtures)
        harness.toolExecutor.setCurrentProfileId(1L)

        val snapshot = harness.toolExecutor.execute(
            ToolCall(id = "m1", name = "get_chart_snapshot", arguments = "{\"includeRaw\":true}")
        )
        assertEquals(true, snapshot["ok"])
        assertNotNull(snapshot["planets"])
        assertNotNull(snapshot["houses"])

        val unknown = harness.toolExecutor.execute(
            ToolCall(id = "m2", name = "non_existent_tool", arguments = "{}")
        )
        assertEquals(false, unknown["ok"])
        assertEquals("Unknown tool: non_existent_tool", unknown["error"])

        harness.toolExecutor.setCurrentProfileId(null)
        val noProfile = harness.toolExecutor.execute(
            ToolCall(id = "m3", name = "get_current_profile", arguments = "{}")
        )
        assertEquals(false, noProfile["ok"])
        assertNull(noProfile["profile"])
    }

    @Test
    fun benchmark_requestScopedParallelDossierOutperformsSequentialBaseline() = runBlocking {
        val fixtures = createFixtureEntities()
        val config = AgentConfig()
        val simulatedDbDelayMs = 2L
        val iterations = 5

        // Warmup both paths
        run {
            val h = createHarness(fixtures, simulatedDbDelayMs = 0L)
            h.toolExecutor.setCurrentProfileId(1L)
            buildSequentialBaselineDossier(h.toolExecutor, config)
            val collector = kotlinx.coroutines.flow.FlowCollector<StreamEvent> {}
            with(h.agent) { collector.buildDossier(1L, config) }
        }

        // Measure sequential uncached baseline (matching pre-fix behavior: 1 get_current_profile + 14 dossier specs)
        var baselineTotalNs = 0L
        var baselineQueriesPerRun = 0
        var baselineDashaPerRun = 0
        var baselineTransitPerRun = 0
        repeat(iterations) {
            val h = createHarness(fixtures, simulatedDbDelayMs = simulatedDbDelayMs)
            h.toolExecutor.setCurrentProfileId(1L)
            baselineTotalNs += measureNanoTime {
                h.toolExecutor.execute(ToolCall(id = "0", name = "get_current_profile", arguments = "{}"))
                buildSequentialBaselineDossier(h.toolExecutor, config)
            }
            baselineQueriesPerRun = h.countingDao.getChartByIdCount.get()
            baselineDashaPerRun = h.dashaCalls.get()
            baselineTransitPerRun = h.transitCalls.get()
        }

        // Measure optimized request-scoped parallel path
        var optimizedTotalNs = 0L
        var optimizedQueriesPerRun = 0
        var optimizedDashaPerRun = 0
        var optimizedTransitPerRun = 0
        repeat(iterations) {
            val h = createHarness(fixtures, simulatedDbDelayMs = simulatedDbDelayMs)
            h.toolExecutor.setCurrentProfileId(1L)
            optimizedTotalNs += measureNanoTime {
                val ctx = h.toolExecutor.createExecutionContext(1L)
                h.toolExecutor.execute(ToolCall(id = "0", name = "get_current_profile", arguments = "{}"), ctx)
                val collector = kotlinx.coroutines.flow.FlowCollector<StreamEvent> {}
                with(h.agent) { collector.buildDossier(1L, config, ctx) }
            }
            optimizedQueriesPerRun = h.countingDao.getChartByIdCount.get()
            optimizedDashaPerRun = h.dashaCalls.get()
            optimizedTransitPerRun = h.transitCalls.get()
        }

        val baselineAvgMs = (baselineTotalNs / iterations) / 1_000_000.0
        val optimizedAvgMs = (optimizedTotalNs / iterations) / 1_000_000.0
        val speedup = baselineAvgMs / optimizedAvgMs

        println(
            "Dossier Benchmark ($iterations runs, ${simulatedDbDelayMs}ms simulated DB latency):\n" +
                "  Baseline : %.2f ms | Room queries=%d | Dasha=%d | Transit=%d\n".format(
                    baselineAvgMs, baselineQueriesPerRun, baselineDashaPerRun, baselineTransitPerRun
                ) +
                "  Optimized: %.2f ms | Room queries=%d | Dasha=%d | Transit=%d\n".format(
                    optimizedAvgMs, optimizedQueriesPerRun, optimizedDashaPerRun, optimizedTransitPerRun
                ) +
                "  Speedup  : %.2fx".format(speedup)
        )

        assertEquals(17, baselineQueriesPerRun)
        assertEquals(5, baselineDashaPerRun)
        assertEquals(2, baselineTransitPerRun)

        assertEquals(1, optimizedQueriesPerRun)
        assertEquals(1, optimizedDashaPerRun)
        assertEquals(1, optimizedTransitPerRun)

        assertTrue(
            "Expected optimized build (${"%.2f".format(optimizedAvgMs)}ms) to be faster than baseline (${"%.2f".format(baselineAvgMs)}ms)",
            optimizedAvgMs < baselineAvgMs
        )
    }

    private suspend fun buildSequentialBaselineDossier(
        toolExecutor: AstroToolExecutor,
        config: AgentConfig
    ): String {
        val roomPerTool = config.maxToolResultChars
        val out = StringBuilder()
        for ((i, spec) in AstroAgent.DOSSIER_SPECS.withIndex()) {
            val (name, args) = spec
            val result = try {
                toolExecutor.execute(ToolCall(id = "dossier_$i", name = name, arguments = args))
            } catch (e: Exception) {
                mapOf("ok" to false, "error" to (e.message ?: "failed"))
            }
            val text = try {
                @Suppress("UNCHECKED_CAST")
                JSONObject(serializeForBaseline(result, config.copy(maxToolStringChars = 600)) as Map<String, Any?>).toString()
            } catch (_: Exception) {
                result.toString()
            }
            val label = if (name == "get_divisional_chart" || name == "get_dasha_timeline") "$name $args" else name
            out.append("### ").append(label).append('\n').append(truncateForBaseline(text, roomPerTool)).append("\n\n")
        }
        return truncateForBaseline(out.toString(), 120000)
    }

    private fun serializeForBaseline(result: Any?, config: AgentConfig): Any {
        if (result == null) return ""
        if (result is String) return truncateForBaseline(result, config.maxToolStringChars)
        if (result is Number || result is Boolean) return result
        if (result is Map<*, *>) {
            val limited = result.entries.take(40).associate { (k, v) ->
                k?.toString() to serializeForBaseline(v, config)
            }
            if (result.size > 40) {
                return limited + ("_truncatedKeys" to (result.size - 40))
            }
            return limited
        }
        if (result is List<*>) {
            val limited = result.take(24).map { serializeForBaseline(it, config) }
            if (result.size > 24) {
                return limited + mapOf("_truncatedItems" to (result.size - 24))
            }
            return limited
        }
        return result.toString()
    }

    private fun truncateForBaseline(value: String, maxChars: Int): String {
        if (value.length <= maxChars) return value
        return "${value.take(maxChars)}... [truncated ${value.length - maxChars} chars]"
    }

    private data class TestHarness(
        val agent: AstroAgent,
        val toolExecutor: AstroToolExecutor,
        val ephemerisEngine: SwissEphemerisEngine,
        val countingDao: CountingChartDao,
        val dashaCalls: AtomicInteger,
        val transitCalls: AtomicInteger,
        val capturedConversations: MutableList<List<AiMessage>>
    )

    private class CountingChartDao(
        private val charts: Map<Long, ChartEntity>,
        private val simulatedDelayMs: Long = 0L
    ) : ChartDao {
        val getChartByIdCount = AtomicInteger(0)

        override fun getAllCharts(): Flow<List<ChartSummaryTuple>> = flowOf(
            charts.values.map {
                ChartSummaryTuple(
                    id = it.id,
                    name = it.name,
                    dateTime = it.dateTime,
                    location = it.location,
                    createdAt = it.createdAt,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    timezone = it.timezone,
                    gender = it.gender
                )
            }
        )

        override suspend fun getChartById(id: Long): ChartEntity? {
            getChartByIdCount.incrementAndGet()
            if (simulatedDelayMs > 0L) {
                kotlinx.coroutines.delay(simulatedDelayMs)
            }
            return charts[id]
        }

        override suspend fun insertChart(chart: ChartEntity): Long = chart.id
        override suspend fun updateChart(chart: ChartEntity) = Unit
        override suspend fun deleteChartById(id: Long) = Unit
        override suspend fun getChartCount(): Int = charts.size
        override fun searchCharts(query: String): Flow<List<ChartSummaryTuple>> = flowOf(emptyList())
    }

    private class FakeConversationDao : ConversationDao {
        override fun getAllConversations(): Flow<List<ConversationEntity>> = flowOf(emptyList())
        override suspend fun getConversationById(id: Long): ConversationEntity? = null
        override suspend fun insertConversation(conversation: ConversationEntity): Long = 1L
        override suspend fun updateConversation(conversation: ConversationEntity) = Unit
        override suspend fun deleteConversation(id: Long) = Unit
        override fun getMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>> = flowOf(emptyList())
        override suspend fun getMessagesForConversationSync(conversationId: Long): List<MessageEntity> = emptyList()
        override suspend fun insertMessage(message: MessageEntity): Long = 1L
        override suspend fun insertMessages(messages: List<MessageEntity>) = Unit
        override suspend fun deleteMessagesForConversation(conversationId: Long) = Unit
        override suspend fun getMessageCount(conversationId: Long): Int = 0
    }

    private class FakeContext(private val filesDirOverride: File) : ContextWrapper(null) {
        private val prefsByName = mutableMapOf<String, SharedPreferences>()

        override fun getFilesDir(): File = filesDirOverride

        override fun getApplicationContext() = this

        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences {
            return prefsByName.getOrPut(name ?: "default") { FakeSharedPreferences() }
        }
    }

    private class FakeSharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = values.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = values[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            values[key] as? MutableSet<String> ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = values[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = values[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = values[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = values[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = values.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            override fun putString(key: String?, value: String?) = apply { if (key != null) values[key] = value }
            override fun putStringSet(key: String?, valuesSet: MutableSet<String>?) = apply { if (key != null) values[key] = valuesSet }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) values[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) values[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) values[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) values[key] = value }
            override fun remove(key: String?) = apply { values.remove(key) }
            override fun clear() = apply { values.clear() }
            override fun commit(): Boolean = true
            override fun apply() = Unit
        }
    }
}
