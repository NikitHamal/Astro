package com.jyotish.sakha.ui.viewmodel

import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.lifecycle.SavedStateHandle
import com.jyotish.sakha.data.ai.agent.AstroAgent
import com.jyotish.sakha.data.ai.agent.AstroToolExecutor
import com.jyotish.sakha.data.ai.provider.AiGenerationSettings
import com.jyotish.sakha.data.ai.provider.AiMessage
import com.jyotish.sakha.data.ai.provider.AiProvider
import com.jyotish.sakha.data.ai.provider.ProviderConfig
import com.jyotish.sakha.data.ai.provider.ProviderConfigStore
import com.jyotish.sakha.data.ai.provider.ProviderModel
import com.jyotish.sakha.data.ai.provider.ProviderProtocol
import com.jyotish.sakha.data.ai.provider.StreamEvent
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
import com.jyotish.sakha.ephemeris.SwissEphemerisEngine
import com.jyotish.sakha.ephemeris.TransitAnalyzer
import swisseph.SwissEph
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelHardeningTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun completingTurnPreservesCreatedAtPinnedAndQwenIds() = runTest(testDispatcher) {
        val dao = FakeConversationDao()
        val originalCreatedAt = 1_700_000_000_000L
        val conversationId = dao.insertConversation(
            ConversationEntity(
                title = "Pinned Chart Reading",
                providerId = AiProvider.OPENAI,
                model = "gpt-5",
                createdAt = originalCreatedAt,
                updatedAt = originalCreatedAt,
                pinned = true,
                qwenChatId = "qwen-chat-123",
                qwenParentId = "qwen-parent-456"
            )
        )

        val viewModel = createViewModel(
            dao = dao,
            providerFlow = {
                flow {
                    emit(StreamEvent(type = "content", text = "Mars is strong in the 10th house."))
                    emit(StreamEvent(type = "done", text = "Mars is strong in the 10th house."))
                }
            }
        )

        viewModel.loadConversation(conversationId)
        advanceUntilIdle()

        viewModel.sendMessage("Tell me about my career")
        awaitIdleAfterProcessing(viewModel)

        val updated = dao.getConversationById(conversationId)!!
        assertEquals(originalCreatedAt, updated.createdAt)
        assertTrue(updated.pinned)
        assertEquals("qwen-chat-123", updated.qwenChatId)
        assertEquals("qwen-parent-456", updated.qwenParentId)
        assertTrue(updated.updatedAt >= originalCreatedAt)
        assertFalse(viewModel.uiState.value.isProcessing)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun parallelSendMessageCallsSerializeThroughMutexAndNeverUseZeroConversationId() = runTest(testDispatcher) {
        val dao = FakeConversationDao(insertConversationDelayMs = 50L)
        val streamGate = CompletableDeferred<Unit>()
        val viewModel = createViewModel(
            dao = dao,
            providerFlow = {
                flow {
                    streamGate.await()
                    emit(StreamEvent(type = "content", text = "Serialized reply"))
                    emit(StreamEvent(type = "done", text = "Serialized reply"))
                }
            }
        )

        val jobs = (1..5).map { index ->
            async {
                viewModel.sendMessage("Rapid message $index")
            }
        }
        jobs.awaitAll()
        testScheduler.advanceTimeBy(100L)
        streamGate.complete(Unit)
        awaitIdleAfterProcessing(viewModel)

        assertEquals(1, dao.conversationCount())
        assertTrue(dao.insertedMessageConversationIds.isNotEmpty())
        assertTrue(
            "Expected all inserted messages to have conversationId > 0, got ${dao.insertedMessageConversationIds}",
            dao.insertedMessageConversationIds.all { it > 0L }
        )
        assertEquals(2, dao.getMessagesForConversationSync(dao.firstConversationId()).size)
    }

    @Test
    fun restoringWithPopulatedSavedStateHandleReloadsConversationAndProfile() = runTest(testDispatcher) {
        val dao = FakeConversationDao()
        val conversationId = dao.insertConversation(
            ConversationEntity(
                title = "Saved Reading",
                providerId = AiProvider.OPENAI,
                model = "gpt-5",
                createdAt = 1_700_000_000_000L,
                updatedAt = 1_700_000_000_000L,
                pinned = false
            )
        )
        dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = "user",
                content = "How is Jupiter placed?",
                createdAt = 1_700_000_001_000L
            )
        )
        dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = "assistant",
                content = "Jupiter is exalted in Cancer.",
                createdAt = 1_700_000_002_000L
            )
        )

        val savedStateHandle = SavedStateHandle(
            mapOf(
                ChatViewModel.KEY_CONVERSATION_ID to conversationId,
                ChatViewModel.KEY_PROFILE_ID to 77L
            )
        )
        val viewModel = createViewModel(dao = dao, savedStateHandle = savedStateHandle)
        advanceUntilIdle()

        assertEquals(conversationId, viewModel.uiState.value.conversationId)
        assertEquals("Saved Reading", viewModel.uiState.value.conversationTitle)
        assertEquals(2, viewModel.uiState.value.messages.size)
        assertEquals(77L, viewModel.getCurrentProfileId())
    }

    @Test
    fun cancellingProcessingDoesNotTreatCancellationAsError() = runTest(testDispatcher) {
        val dao = FakeConversationDao()
        val started = CompletableDeferred<Unit>()
        val neverEnding = CompletableDeferred<Unit>()

        val viewModel = createViewModel(
            dao = dao,
            providerFlow = {
                flow {
                    started.complete(Unit)
                    neverEnding.await()
                }
            }
        )

        viewModel.sendMessage("Analyze my dasha")
        testScheduler.runCurrent()
        started.await()

        viewModel.cancelProcessing()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isProcessing)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun createNewConversationDoesNotInsertOrphanRow() = runTest(testDispatcher) {
        val dao = FakeConversationDao()
        val viewModel = createViewModel(dao = dao)
        advanceUntilIdle()

        viewModel.createNewConversation()
        advanceUntilIdle()

        assertEquals(0, dao.conversationCount())
        assertNull(viewModel.uiState.value.conversationId)
        assertTrue(viewModel.uiState.value.messages.isEmpty())
    }

    private suspend fun kotlinx.coroutines.test.TestScope.awaitIdleAfterProcessing(
        viewModel: ChatViewModel
    ) {
        testScheduler.runCurrent()
        withContext(Dispatchers.Default) {
            withTimeout(5_000L) {
                while (viewModel.uiState.value.isProcessing) {
                    testScheduler.advanceUntilIdle()
                    delay(10L)
                }
            }
        }
        testScheduler.advanceUntilIdle()
    }

    private fun createViewModel(
        dao: FakeConversationDao,
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
        providerFlow: () -> Flow<StreamEvent> = {
            flow { emit(StreamEvent(type = "done", text = "ok")) }
        }
    ): ChatViewModel {
        val context = FakeContext()
        val conversationRepository = ConversationRepository(dao)
        val providerStore = ProviderConfigStore(context)
        val ephemerisEngine = SwissEphemerisEngine(
            context = context,
            swissEph = SwissEph(),
            ephemerisPath = "",
            ayanamsaType = AyanamsaType.LAHIRI,
            hasHighPrecisionEphemeris = false,
            hasJplEphemeris = false,
            astroSettings = AstrologySettingsManager(context)
        )
        val toolExecutor = AstroToolExecutor(
            chartRepository = ChartRepository(FakeChartDao()),
            ephemerisEngine = ephemerisEngine,
            transitAnalyzer = TransitAnalyzer(LocalizationManager(context), ephemerisEngine),
            appContext = context
        )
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
            ): Flow<StreamEvent> = providerFlow()
        }
        val fakeConfig = ProviderConfig(
            id = AiProvider.OPENAI,
            name = "Test OpenAI",
            description = "Test",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://example.test",
            apiKey = "test-key",
            isBuiltIn = true,
            requiresApiKey = false,
            enabled = true,
            models = listOf(
                ProviderModel(
                    id = "gpt-5",
                    label = "GPT-5",
                    providerId = AiProvider.OPENAI
                )
            )
        )
        val agent = AstroAgent(
            toolExecutor = toolExecutor,
            conversationRepository = conversationRepository,
            providerStore = providerStore
        ).apply {
            resolveProvider = { _, _ -> fakeProvider to fakeConfig }
            settingsProvider = {
                AiGenerationSettings(
                    attachChartDossier = false,
                    enableTools = false,
                    maxAgentSteps = 2
                )
            }
        }

        return ChatViewModel(
            appContext = context,
            agent = agent,
            conversationRepository = conversationRepository,
            providerStore = providerStore,
            toolExecutor = toolExecutor,
            savedStateHandle = savedStateHandle
        ).apply {
            serviceStarter = { _, _ -> }
            serviceUpdater = { _, _ -> }
            serviceStopper = { _ -> }
        }
    }

    private class FakeConversationDao(
        private val insertConversationDelayMs: Long = 0L
    ) : ConversationDao {
        private val lock = Any()
        private var nextConvId = 1L
        private var nextMsgId = 1L
        private val conversations = linkedMapOf<Long, ConversationEntity>()
        private val messages = mutableListOf<MessageEntity>()
        private val conversationsFlow = MutableStateFlow<List<ConversationEntity>>(emptyList())

        val insertedMessageConversationIds = mutableListOf<Long>()

        fun conversationCount(): Int = synchronized(lock) { conversations.size }
        fun firstConversationId(): Long = synchronized(lock) { conversations.keys.first() }

        override fun getAllConversations(): Flow<List<ConversationEntity>> = conversationsFlow

        override suspend fun getConversationById(id: Long): ConversationEntity? =
            synchronized(lock) { conversations[id] }

        override suspend fun insertConversation(conversation: ConversationEntity): Long {
            if (insertConversationDelayMs > 0L) {
                delay(insertConversationDelayMs)
            }
            return synchronized(lock) {
                val assignedId = if (conversation.id > 0L) conversation.id else nextConvId++
                conversations[assignedId] = conversation.copy(id = assignedId)
                conversationsFlow.value = conversations.values.sortedByDescending { it.updatedAt }
                assignedId
            }
        }

        override suspend fun updateConversation(conversation: ConversationEntity) {
            synchronized(lock) {
                conversations[conversation.id] = conversation
                conversationsFlow.value = conversations.values.sortedByDescending { it.updatedAt }
            }
        }

        override suspend fun updateConversationMetadata(
            id: Long,
            title: String,
            providerId: String,
            model: String,
            updatedAt: Long
        ) {
            synchronized(lock) {
                val existing = conversations[id] ?: return
                conversations[id] = existing.copy(
                    title = title,
                    providerId = providerId,
                    model = model,
                    updatedAt = updatedAt
                )
                conversationsFlow.value = conversations.values.sortedByDescending { it.updatedAt }
            }
        }

        override suspend fun deleteConversation(id: Long) {
            synchronized(lock) {
                conversations.remove(id)
                messages.removeAll { it.conversationId == id }
                conversationsFlow.value = conversations.values.sortedByDescending { it.updatedAt }
            }
        }

        override fun getMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>> =
            conversationsFlow.map { getMessagesForConversationSync(conversationId) }

        override suspend fun getMessagesForConversationSync(conversationId: Long): List<MessageEntity> =
            synchronized(lock) {
                messages.filter { it.conversationId == conversationId }.sortedBy { it.createdAt }
            }

        override suspend fun insertMessage(message: MessageEntity): Long = synchronized(lock) {
            insertedMessageConversationIds.add(message.conversationId)
            if (message.conversationId <= 0L || !conversations.containsKey(message.conversationId)) {
                throw IllegalStateException("FOREIGN KEY constraint failed: conversationId=${message.conversationId}")
            }
            val assignedId = if (message.id > 0L) message.id else nextMsgId++
            messages.add(message.copy(id = assignedId))
            assignedId
        }

        override suspend fun insertMessages(messages: List<MessageEntity>) {
            messages.forEach { insertMessage(it) }
        }

        override suspend fun deleteMessagesForConversation(conversationId: Long) {
            synchronized(lock) {
                messages.removeAll { it.conversationId == conversationId }
            }
        }

        override suspend fun getMessageCount(conversationId: Long): Int = synchronized(lock) {
            messages.count { it.conversationId == conversationId }
        }
    }

    private class FakeChartDao : ChartDao {
        override fun getAllCharts(): Flow<List<ChartSummaryTuple>> = MutableStateFlow(emptyList())
        override suspend fun getChartById(id: Long): ChartEntity? = null
        override suspend fun insertChart(chart: ChartEntity): Long = 1L
        override suspend fun updateChart(chart: ChartEntity) = Unit
        override suspend fun deleteChartById(id: Long) = Unit
        override suspend fun getChartCount(): Int = 0
        override fun searchCharts(query: String): Flow<List<ChartSummaryTuple>> = MutableStateFlow(emptyList())
    }

    private class FakeContext : ContextWrapper(null) {
        private val prefs = FakeSharedPreferences()
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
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
            private val pending = mutableMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) values.clear()
                pending.forEach { (k, v) -> if (v == null) values.remove(k) else values[k] = v }
            }
        }
    }
}
