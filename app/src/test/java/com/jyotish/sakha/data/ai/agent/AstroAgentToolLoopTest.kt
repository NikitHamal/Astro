package com.jyotish.sakha.data.ai.agent

import android.content.ContextWrapper
import com.jyotish.sakha.core.model.BirthData
import com.jyotish.sakha.core.model.Gender
import com.jyotish.sakha.core.model.HouseSystem
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign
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
import com.jyotish.sakha.data.repository.ChartRepository
import com.jyotish.sakha.data.repository.ConversationRepository
import com.jyotish.sakha.ephemeris.DashaCalculator
import com.jyotish.sakha.ephemeris.ShadbalaAnalysis
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.ephemeris.TransitAnalyzer
import com.jyotish.sakha.ephemeris.panchanga.Karana
import com.jyotish.sakha.ephemeris.panchanga.KaranaData
import com.jyotish.sakha.ephemeris.panchanga.NakshatraData
import com.jyotish.sakha.ephemeris.panchanga.Paksha
import com.jyotish.sakha.ephemeris.panchanga.PanchangaData
import com.jyotish.sakha.ephemeris.panchanga.Tithi
import com.jyotish.sakha.ephemeris.panchanga.TithiData
import com.jyotish.sakha.ephemeris.panchanga.Vara
import com.jyotish.sakha.ephemeris.panchanga.Yoga
import com.jyotish.sakha.ephemeris.panchanga.YogaData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import sun.misc.Unsafe
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class AstroAgentToolLoopTest {

    @Test
    fun multiStepToolLoop_reusesExecutionContextAndCachesDashaAndTransit() = runBlocking {
        val chartDao = FakeChartDao(
            mapOf(1L to sampleChartEntity(id = 1L, name = "Aarav"))
        )
        val dashaCalls = AtomicInteger(0)
        val transitCalls = AtomicInteger(0)

        val executor = createToolExecutor(chartDao).apply {
            dashaTimelineCalculator = { chart ->
                dashaCalls.incrementAndGet()
                sampleDashaTimeline(chart.birthData.dateTime)
            }
            transitChartCalculator = { birthData ->
                transitCalls.incrementAndGet()
                sampleVedicChart(id = 99L, name = birthData.name, dateTime = birthData.dateTime)
            }
            nowProvider = { LocalDateTime.of(2026, 12, 17, 10, 0) }
        }

        val provider = ScriptedProvider(
            steps = listOf(
                listOf(
                    ToolCall(id = "c1", name = "get_chart_snapshot", arguments = "{}"),
                    ToolCall(id = "c2", name = "get_planet_positions", arguments = "{}"),
                    ToolCall(id = "c3", name = "get_full_profile_analysis", arguments = "{}")
                ),
                listOf(
                    ToolCall(id = "c4", name = "get_predictive_insights", arguments = "{}"),
                    ToolCall(id = "c5", name = "get_dasha_timeline", arguments = "{}"),
                    ToolCall(id = "c6", name = "get_transit_snapshot", arguments = "{}")
                ),
                emptyList()
            ),
            finalText = "Analysis complete."
        )

        val agent = createAgent(executor, provider)
        val events = agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Analyze my chart and transits")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()

        assertEquals("done", events.last().type)
        assertEquals("Analysis complete.", events.last().text)
        assertEquals(
            "Expected exactly 1 Room getChartById query for active profile across all steps and composite tools",
            1,
            chartDao.getChartByIdCount(1L)
        )
        assertEquals(
            "Expected dashaTimelineCalculator to execute once per profile per turn",
            1,
            dashaCalls.get()
        )
        assertEquals(
            "Expected transitChartCalculator to execute once per profile per turn",
            1,
            transitCalls.get()
        )
    }

    @Test
    fun readOnlyBatch_runsConcurrentlyWithinSemaphoreBoundAndPreservesEventAndMessageOrder() = runBlocking {
        val chartDao = FakeChartDao(
            mapOf(1L to sampleChartEntity(id = 1L, name = "Aarav"))
        )
        val inFlight = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)
        val delaysMs = listOf(180L, 40L, 120L, 20L)
        val callIndex = AtomicInteger(0)

        val executor = createToolExecutor(chartDao).apply {
            shadbalaCalculator = { chart ->
                val idx = callIndex.getAndIncrement()
                val current = inFlight.incrementAndGet()
                maxConcurrent.accumulateAndGet(current, ::maxOf)
                try {
                    Thread.sleep(delaysMs.getOrElse(idx) { 50L })
                    sampleShadbalaAnalysis(chart)
                } finally {
                    inFlight.decrementAndGet()
                }
            }
        }

        val step1Calls = listOf(
            ToolCall(id = "t0", name = "get_shadbala_summary", arguments = "{}"),
            ToolCall(id = "t1", name = "get_shadbala_summary", arguments = "{}"),
            ToolCall(id = "t2", name = "get_shadbala_summary", arguments = "{}"),
            ToolCall(id = "t3", name = "get_shadbala_summary", arguments = "{}")
        )
        val provider = ScriptedProvider(
            steps = listOf(step1Calls, emptyList()),
            finalText = "Parallel batch done."
        )

        val agent = createAgent(executor, provider).apply {
            dossierDispatcher = Dispatchers.IO
            dossierParallelism = 4
        }

        val startNanos = System.nanoTime()
        val events = agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Run 4 tools")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()
        val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L

        assertTrue("Expected concurrent execution (maxConcurrent=${maxConcurrent.get()})", maxConcurrent.get() >= 2)
        assertTrue("Expected maxConcurrent <= 4, got ${maxConcurrent.get()}", maxConcurrent.get() <= 4)
        assertTrue(
            "Expected wall-clock (${elapsedMs}ms) to beat serial sum (${delaysMs.sum()}ms)",
            elapsedMs < delaysMs.sum()
        )

        val toolEvents = events.filter { it.type == "tool_executing" || it.type == "tool_result" }
        assertEquals(8, toolEvents.size)
        for (i in 0 until 4) {
            assertEquals("tool_executing", toolEvents[i * 2].type)
            assertEquals("get_shadbala_summary", toolEvents[i * 2].toolName)
            assertEquals("tool_result", toolEvents[i * 2 + 1].type)
            assertEquals("get_shadbala_summary", toolEvents[i * 2 + 1].toolName)
        }

        val step2Messages = provider.recordedRequests[1]
        val toolMessages = step2Messages.filter { it.role == "tool" }
        assertEquals(listOf("t0", "t1", "t2", "t3"), toolMessages.map { it.toolCallId })
    }

    @Test
    fun readOnlyBatch_respectsLowerSemaphoreBound() = runBlocking {
        val chartDao = FakeChartDao(
            mapOf(1L to sampleChartEntity(id = 1L, name = "Aarav"))
        )
        val inFlight = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)

        val executor = createToolExecutor(chartDao).apply {
            shadbalaCalculator = { chart ->
                val current = inFlight.incrementAndGet()
                maxConcurrent.accumulateAndGet(current, ::maxOf)
                try {
                    Thread.sleep(80L)
                    sampleShadbalaAnalysis(chart)
                } finally {
                    inFlight.decrementAndGet()
                }
            }
        }

        val provider = ScriptedProvider(
            steps = listOf(
                listOf(
                    ToolCall(id = "s0", name = "get_shadbala_summary", arguments = "{}"),
                    ToolCall(id = "s1", name = "get_shadbala_summary", arguments = "{}"),
                    ToolCall(id = "s2", name = "get_shadbala_summary", arguments = "{}"),
                    ToolCall(id = "s3", name = "get_shadbala_summary", arguments = "{}")
                ),
                emptyList()
            ),
            finalText = "Bounded."
        )

        val agent = createAgent(executor, provider).apply {
            dossierDispatcher = Dispatchers.IO
            dossierParallelism = 2
        }

        agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Bound parallelism to 2")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()

        assertEquals("Expected semaphore to cap concurrency at 2", 2, maxConcurrent.get())
    }

    @Test
    fun setCurrentProfile_actsAsBarrierAndRefreshesActiveContext() = runBlocking {
        val chartDao = FakeChartDao(
            mapOf(
                1L to sampleChartEntity(id = 1L, name = "Aarav"),
                2L to sampleChartEntity(id = 2L, name = "Meera")
            )
        )
        val timeline = CopyOnWriteArrayList<String>()

        val executor = createToolExecutor(chartDao).apply {
            shadbalaCalculator = { chart ->
                timeline.add("shadbala_start:${chart.birthData.name}")
                Thread.sleep(60L)
                timeline.add("shadbala_end:${chart.birthData.name}")
                sampleShadbalaAnalysis(chart)
            }
            dashaTimelineCalculator = { chart -> sampleDashaTimeline(chart.birthData.dateTime) }
        }

        val provider = ScriptedProvider(
            steps = listOf(
                listOf(
                    ToolCall(id = "b1", name = "get_shadbala_summary", arguments = "{}"),
                    ToolCall(id = "b2", name = "get_current_profile", arguments = "{}"),
                    ToolCall(id = "b3", name = "set_current_profile", arguments = """{"profileId": 2}"""),
                    ToolCall(id = "b4", name = "get_current_profile", arguments = "{}"),
                    ToolCall(id = "b5", name = "get_shadbala_summary", arguments = "{}")
                ),
                listOf(
                    ToolCall(id = "b6", name = "get_current_profile", arguments = "{}"),
                    ToolCall(id = "b7", name = "get_full_profile_analysis", arguments = "{}")
                ),
                emptyList()
            ),
            finalText = "Switched profile."
        )

        val agent = createAgent(executor, provider).apply {
            dossierDispatcher = Dispatchers.IO
            dossierParallelism = 4
        }

        val events = agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Switch to Meera and analyze")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()

        val resultsByIndex = events.filter { it.type == "tool_result" }
        assertEquals(7, resultsByIndex.size)

        @Suppress("UNCHECKED_CAST")
        val beforeSwitchProfile = (resultsByIndex[1].toolResult as Map<String, Any?>)["profile"] as Map<String, Any?>
        assertEquals("Aarav", beforeSwitchProfile["name"])

        @Suppress("UNCHECKED_CAST")
        val switchResult = resultsByIndex[2].toolResult as Map<String, Any?>
        assertEquals(true, switchResult["ok"])
        assertEquals("Meera", switchResult["name"])

        @Suppress("UNCHECKED_CAST")
        val afterSwitchSameStep = (resultsByIndex[3].toolResult as Map<String, Any?>)["profile"] as Map<String, Any?>
        assertEquals("Meera", afterSwitchSameStep["name"])

        @Suppress("UNCHECKED_CAST")
        val afterSwitchNextStep = (resultsByIndex[5].toolResult as Map<String, Any?>)["profile"] as Map<String, Any?>
        assertEquals("Meera", afterSwitchNextStep["name"])

        // Barrier check: Aarav's shadbala finished before Meera's shadbala started.
        assertEquals(
            listOf(
                "shadbala_start:Aarav",
                "shadbala_end:Aarav",
                "shadbala_start:Meera",
                "shadbala_end:Meera"
            ),
            timeline.toList()
        )

        // Profile 1 queried once (initial context). Profile 2 queried once in setCurrentProfile + once in createExecutionContext refresh,
        // and reused across b4, b5, b6, and composite b7 (no extra lookups).
        assertEquals(1, chartDao.getChartByIdCount(1L))
        assertEquals(2, chartDao.getChartByIdCount(2L))

        assertTrue(AstroToolExecutor.isMutatingTool("set_current_profile"))
        assertFalse(AstroToolExecutor.isMutatingTool("get_chart_snapshot"))
    }

    @Test
    fun concurrentGetPanchang_serializesAccessAndPreservesOrder() = runBlocking {
        val chartDao = FakeChartDao(
            mapOf(1L to sampleChartEntity(id = 1L, name = "Aarav"))
        )
        val inFlight = AtomicInteger(0)
        val maxConcurrent = AtomicInteger(0)

        val executor = createToolExecutor(chartDao).apply {
            panchangaProvider = { dateTime, _, _, _ ->
                val current = inFlight.incrementAndGet()
                maxConcurrent.accumulateAndGet(current, ::maxOf)
                try {
                    Thread.sleep(35L)
                    samplePanchangaData(dateTime)
                } finally {
                    inFlight.decrementAndGet()
                }
            }
        }

        val dates = listOf("2026-01-01", "2026-01-02", "2026-01-03", "2026-01-04")
        val provider = ScriptedProvider(
            steps = listOf(
                dates.mapIndexed { idx, date ->
                    ToolCall(id = "p$idx", name = "get_panchang", arguments = """{"dateIso":"$date"}""")
                },
                emptyList()
            ),
            finalText = "Panchang ready."
        )

        val agent = createAgent(executor, provider).apply {
            dossierDispatcher = Dispatchers.IO
            dossierParallelism = 4
        }

        val events = agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Panchang for 4 days")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()

        assertEquals(
            "Expected panchangaMutex to serialize concurrent calculatePanchanga calls",
            1,
            maxConcurrent.get()
        )

        val resultDates = events
            .filter { it.type == "tool_result" }
            .map { event ->
                @Suppress("UNCHECKED_CAST")
                val map = event.toolResult as Map<String, Any?>
                assertEquals(true, map["ok"])
                map["date"] as String
            }
        assertEquals(dates, resultDates)
    }

    @Test
    fun cancellationException_propagatesPromptlyDuringToolExecution() = runBlocking {
        val chartDao = FakeChartDao(
            mapOf(1L to sampleChartEntity(id = 1L, name = "Aarav"))
        )
        val started = CountDownLatch(1)

        val executor = createToolExecutor(chartDao).apply {
            shadbalaCalculator = { _ ->
                started.countDown()
                throw CancellationException("Simulated cancellation")
            }
        }

        val provider = ScriptedProvider(
            steps = listOf(
                listOf(ToolCall(id = "x1", name = "get_shadbala_summary", arguments = "{}")),
                emptyList()
            ),
            finalText = "Should not reach"
        )

        val agent = createAgent(executor, provider).apply {
            dossierDispatcher = Dispatchers.IO
        }

        val collectedEvents = CopyOnWriteArrayList<StreamEvent>()
        val job = async {
            agent.runAgentStream(
                messages = listOf(AiMessage(role = "user", content = "Cancel me")),
                providerId = "test",
                model = "test-model",
                currentProfileId = 1L
            ).collect { collectedEvents.add(it) }
        }

        try {
            job.await()
            fail("Expected CancellationException to propagate")
        } catch (_: CancellationException) {
            // Expected
        }

        assertTrue(started.await(1, TimeUnit.SECONDS))
        assertTrue(
            "CancellationException must not be converted into a tool_result error map",
            collectedEvents.none { it.type == "tool_result" }
        )
    }

    @Test
    fun collectorCancellation_cancelsInFlightToolLoopPromptly() = runBlocking {
        val chartDao = FakeChartDao(
            mapOf(1L to sampleChartEntity(id = 1L, name = "Aarav"))
        )
        val toolStarted = CountDownLatch(1)

        val executor = createToolExecutor(chartDao).apply {
            panchangaProvider = { dateTime, _, _, _ ->
                toolStarted.countDown()
                Thread.sleep(500L)
                samplePanchangaData(dateTime)
            }
        }

        val provider = ScriptedProvider(
            steps = listOf(
                listOf(
                    ToolCall(id = "k1", name = "get_panchang", arguments = """{"dateIso":"2026-01-01"}"""),
                    ToolCall(id = "k2", name = "get_panchang", arguments = """{"dateIso":"2026-01-02"}""")
                ),
                emptyList()
            ),
            finalText = "Unreachable"
        )

        val agent = createAgent(executor, provider).apply {
            dossierDispatcher = Dispatchers.IO
        }

        val collectorJob = async(Dispatchers.Default) {
            agent.runAgentStream(
                messages = listOf(AiMessage(role = "user", content = "Cancel mid-flight")),
                providerId = "test",
                model = "test-model",
                currentProfileId = 1L
            ).collect { }
        }

        assertTrue("Expected tool to start", toolStarted.await(2, TimeUnit.SECONDS))
        collectorJob.cancel("User cancelled")
        try {
            collectorJob.await()
            fail("Expected CancellationException")
        } catch (_: CancellationException) {
            // Expected
        }
    }

    @Test
    fun failedSetCurrentProfile_preservesExistingActiveContext() = runBlocking {
        val chartDao = FakeChartDao(
            mapOf(1L to sampleChartEntity(id = 1L, name = "Aarav"))
        )
        val executor = createToolExecutor(chartDao)
        val provider = ScriptedProvider(
            steps = listOf(
                listOf(
                    ToolCall(id = "f1", name = "set_current_profile", arguments = """{"profileId": 999}"""),
                    ToolCall(id = "f2", name = "get_current_profile", arguments = "{}")
                ),
                emptyList()
            ),
            finalText = "Still Aarav."
        )

        val agent = createAgent(executor, provider)
        val events = agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Switch to missing profile")),
            providerId = "test",
            model = "test-model",
            currentProfileId = 1L
        ).toList()

        val toolResults = events.filter { it.type == "tool_result" }
        assertEquals(2, toolResults.size)

        @Suppress("UNCHECKED_CAST")
        val switchMap = toolResults[0].toolResult as Map<String, Any?>
        assertEquals(false, switchMap["ok"])

        @Suppress("UNCHECKED_CAST")
        val profileMap = (toolResults[1].toolResult as Map<String, Any?>)["profile"] as Map<String, Any?>
        assertEquals("Aarav", profileMap["name"])
        assertEquals(1, chartDao.getChartByIdCount(1L))
    }

    // ---- Test Helpers ----

    private fun createToolExecutor(chartDao: ChartDao): AstroToolExecutor {
        return AstroToolExecutor(
            chartRepository = ChartRepository(chartDao),
            ephemerisEngine = allocateStub(SwissEphemerisEngine::class.java),
            transitAnalyzer = allocateStub(TransitAnalyzer::class.java),
            appContext = allocateStub(ContextWrapper::class.java)
        )
    }

    private fun createAgent(executor: AstroToolExecutor, provider: AiProvider): AstroAgent {
        val config = ProviderConfig(
            id = "test",
            name = "Test Provider",
            description = "Unit test provider",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "http://localhost",
            apiKey = "test-key",
            requiresApiKey = false
        )
        return AstroAgent(
            toolExecutor = executor,
            conversationRepository = ConversationRepository(NoOpConversationDao),
            providerStore = allocateStub(ProviderConfigStore::class.java)
        ).apply {
            resolveProvider = { _, _ -> provider to config }
            settingsProvider = {
                AiGenerationSettings(
                    attachChartDossier = false,
                    enableTools = true,
                    maxAgentSteps = 10
                )
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> allocateStub(clazz: Class<T>): T {
        val field = Unsafe::class.java.getDeclaredField("theUnsafe")
        field.isAccessible = true
        val unsafe = field.get(null) as Unsafe
        return unsafe.allocateInstance(clazz) as T
    }

    private class ScriptedProvider(
        private val steps: List<List<ToolCall>>,
        private val finalText: String
    ) : AiProvider {
        override val protocol: ProviderProtocol = ProviderProtocol.OPENAI_COMPATIBLE

        val recordedRequests = CopyOnWriteArrayList<List<AiMessage>>()
        private val stepIndex = AtomicInteger(0)

        override suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>> =
            Result.success(emptyList())

        override fun chatStream(
            messages: List<AiMessage>,
            model: String,
            config: ProviderConfig,
            settings: AiGenerationSettings,
            tools: List<ToolDefinition>?
        ): Flow<StreamEvent> = flow {
            recordedRequests.add(messages.toList())
            val idx = stepIndex.getAndIncrement()
            val toolCalls = steps.getOrNull(idx).orEmpty()
            if (toolCalls.isNotEmpty()) {
                for (tc in toolCalls) {
                    emit(StreamEvent(type = "tool_call", toolCall = tc))
                }
                emit(StreamEvent(type = "finish", finishReason = "tool_calls"))
            } else {
                emit(StreamEvent(type = "content", text = finalText))
                emit(StreamEvent(type = "finish", finishReason = "stop"))
            }
        }
    }

    private class FakeChartDao(
        private val charts: Map<Long, ChartEntity>
    ) : ChartDao {
        private val counts = ConcurrentHashMap<Long, AtomicInteger>()

        fun getChartByIdCount(id: Long): Int = counts[id]?.get() ?: 0

        override fun getAllCharts(): Flow<List<ChartSummaryTuple>> = MutableStateFlow(emptyList())

        override suspend fun getChartById(id: Long): ChartEntity? {
            counts.computeIfAbsent(id) { AtomicInteger(0) }.incrementAndGet()
            return charts[id]
        }

        override suspend fun insertChart(chart: ChartEntity): Long = chart.id
        override suspend fun updateChart(chart: ChartEntity) = Unit
        override suspend fun deleteChartById(id: Long) = Unit
        override suspend fun getChartCount(): Int = charts.size
        override fun searchCharts(query: String): Flow<List<ChartSummaryTuple>> = MutableStateFlow(emptyList())
    }

    private object NoOpConversationDao : ConversationDao {
        override fun getAllConversations(): Flow<List<ConversationEntity>> = MutableStateFlow(emptyList())
        override suspend fun getConversationById(id: Long): ConversationEntity? = null
        override suspend fun insertConversation(conversation: ConversationEntity): Long = 1L
        override suspend fun updateConversation(conversation: ConversationEntity) = Unit
        override suspend fun deleteConversation(id: Long) = Unit
        override fun getMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>> = MutableStateFlow(emptyList())
        override suspend fun getMessagesForConversationSync(conversationId: Long): List<MessageEntity> = emptyList()
        override suspend fun insertMessage(message: MessageEntity): Long = 1L
        override suspend fun insertMessages(messages: List<MessageEntity>) = Unit
        override suspend fun deleteMessagesForConversation(conversationId: Long) = Unit
        override suspend fun getMessageCount(conversationId: Long): Int = 0
    }

    private fun sampleChartEntity(id: Long, name: String): ChartEntity {
        val dt = LocalDateTime.of(1995, 5, 15, 8, 30)
        return ChartEntity(
            id = id,
            name = name,
            dateTime = dt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            latitude = 27.7172,
            longitude = 85.3240,
            timezone = "Asia/Kathmandu",
            location = "Kathmandu, Nepal",
            julianDay = 2449852.618,
            ayanamsa = 23.78,
            ayanamsaName = "Lahiri",
            ascendant = 65.0,
            midheaven = 335.0,
            planetPositions = samplePlanetPositions(),
            houseCusps = List(12) { idx -> (65.0 + idx * 30.0) % 360.0 },
            houseSystem = HouseSystem.DEFAULT.name,
            gender = Gender.OTHER.name
        )
    }

    private fun sampleVedicChart(id: Long, name: String, dateTime: LocalDateTime): VedicChart {
        return VedicChart(
            id = id,
            birthData = BirthData(
                name = name,
                dateTime = dateTime,
                latitude = 27.7172,
                longitude = 85.3240,
                timezone = "Asia/Kathmandu",
                location = "Kathmandu, Nepal",
                gender = Gender.OTHER
            ),
            julianDay = 2449852.618,
            ayanamsa = 23.78,
            ayanamsaName = "Lahiri",
            ascendant = 65.0,
            midheaven = 335.0,
            planetPositions = samplePlanetPositions(),
            houseCusps = List(12) { idx -> (65.0 + idx * 30.0) % 360.0 },
            houseSystem = HouseSystem.DEFAULT
        )
    }

    private fun samplePlanetPositions(): List<PlanetPosition> {
        val longitudes = mapOf(
            Planet.SUN to 30.5,
            Planet.MOON to 125.0,
            Planet.MARS to 210.0,
            Planet.MERCURY to 45.0,
            Planet.JUPITER to 240.0,
            Planet.VENUS to 15.0,
            Planet.SATURN to 320.0,
            Planet.RAHU to 190.0,
            Planet.KETU to 10.0
        )
        return longitudes.entries.mapIndexed { idx, (planet, lon) ->
            PlanetPosition(
                planet = planet,
                longitude = lon,
                latitude = 0.0,
                distance = 1.0,
                speed = 0.5,
                sign = ZodiacSign.fromLongitude(lon),
                degree = lon % 30.0,
                minutes = 0.0,
                seconds = 0.0,
                isRetrograde = false,
                nakshatra = Nakshatra.ASHWINI,
                nakshatraPada = 1,
                house = (idx % 12) + 1
            )
        }
    }

    private fun sampleDashaTimeline(birthDate: LocalDateTime): DashaCalculator.DashaTimeline {
        return DashaCalculator.DashaTimeline(
            birthDate = birthDate,
            timezone = "Asia/Kathmandu",
            birthNakshatra = Nakshatra.ASHWINI,
            birthNakshatraPada = 1,
            birthNakshatraLord = Planet.KETU,
            nakshatraProgress = 25.0,
            balanceOfFirstDasha = 5.25,
            mahadashas = emptyList(),
            currentMahadasha = null,
            currentAntardasha = null,
            currentPratyantardasha = null,
            currentSookshmadasha = null,
            currentPranadasha = null,
            currentDehadasha = null,
            upcomingSandhis = emptyList()
        )
    }

    private fun sampleShadbalaAnalysis(chart: VedicChart): ShadbalaAnalysis {
        return ShadbalaAnalysis(
            chartId = chart.id.toString(),
            planetaryStrengths = emptyMap(),
            strongestPlanet = Planet.JUPITER,
            weakestPlanet = Planet.SATURN,
            overallStrengthScore = 75.0
        )
    }

    private fun samplePanchangaData(dateTime: LocalDateTime): PanchangaData {
        return PanchangaData(
            tithi = TithiData(
                tithi = Tithi.PRATIPADA,
                number = 1,
                progress = 50.0,
                lord = Planet.SUN,
                elongation = 6.0,
                remainingDegrees = 6.0
            ),
            nakshatra = NakshatraData(
                nakshatra = Nakshatra.ASHWINI,
                number = 1,
                pada = 1,
                progress = 50.0,
                lord = Planet.KETU,
                degreeInNakshatra = 6.6,
                remainingDegrees = 6.7
            ),
            yoga = YogaData(
                yoga = Yoga.entries.first(),
                number = 1,
                progress = 50.0,
                combinedLongitude = 6.6,
                remainingDegrees = 6.7
            ),
            karana = KaranaData(
                karana = Karana.BAVA,
                number = 2,
                progress = 50.0,
                remainingDegrees = 3.0
            ),
            vara = Vara.values()[dateTime.dayOfWeek.value % 7],
            paksha = Paksha.SHUKLA,
            sunrise = "6:30:00 AM",
            sunset = "5:45:00 PM",
            moonPhase = 10.0,
            sunLongitude = 250.0,
            moonLongitude = 256.0
        )
    }
}
