package com.jyotish.sakha.ui.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jyotish.sakha.data.ai.agent.AstroAgent
import com.jyotish.sakha.data.ai.agent.AstroToolExecutor
import com.jyotish.sakha.data.ai.provider.*
import com.jyotish.sakha.data.repository.ChatMessage
import com.jyotish.sakha.data.repository.Conversation
import com.jyotish.sakha.data.repository.ConversationRepository
import com.jyotish.sakha.service.AiChatService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isProcessing: Boolean = false,
    val processingStep: Int = 0,
    val processingToolName: String? = null,
    val processingStatus: String = "",
    val error: String? = null,
    val conversationId: Long? = null,
    val conversationTitle: String = "",
    val providerId: String = AiProvider.OPENAI,
    val modelId: String = "gpt-5",
    val steps: List<com.jyotish.sakha.ui.screen.ai.TimelineStep> = emptyList(),
    val streamText: String = "",
    val startedAt: Long = 0L
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val agent: AstroAgent,
    private val conversationRepository: ConversationRepository,
    private val providerStore: ProviderConfigStore,
    private val toolExecutor: AstroToolExecutor,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    val providerConfigs: StateFlow<List<ProviderConfig>> = providerStore.providers
    val generationSettings: StateFlow<AiGenerationSettings> = providerStore.settings

    private val _fetchingProviderId = MutableStateFlow<String?>(null)
    val fetchingProviderId: StateFlow<String?> = _fetchingProviderId.asStateFlow()

    private val _providerStatusMessage = MutableStateFlow<String?>(null)
    val providerStatusMessage: StateFlow<String?> = _providerStatusMessage.asStateFlow()

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val sendMutex = Mutex()
    private var activeJob: Job? = null

    private var currentConversationId: Long?
        get() = savedStateHandle.get<Long>(KEY_CONVERSATION_ID)?.takeIf { it > 0L }
        set(value) {
            if (value != null && value > 0L) {
                savedStateHandle[KEY_CONVERSATION_ID] = value
            } else {
                savedStateHandle.remove<Long>(KEY_CONVERSATION_ID)
            }
        }

    private var persistedProfileId: Long?
        get() = savedStateHandle.get<Long>(KEY_PROFILE_ID)?.takeIf { it > 0L }
        set(value) {
            if (value != null && value > 0L) {
                savedStateHandle[KEY_PROFILE_ID] = value
            } else {
                savedStateHandle.remove<Long>(KEY_PROFILE_ID)
            }
        }

    internal var serviceStarter: (Context, Long) -> Unit = AiChatService::start
    internal var serviceUpdater: (Context, String) -> Unit = AiChatService::updateNotification
    internal var serviceStopper: (Context) -> Unit = AiChatService::stop

    internal fun getCurrentProfileId(): Long? = persistedProfileId

    init {
        val selectedProvider = providerStore.getSelectedProviderId()
        val selectedModel = providerStore.getSelectedModelId(selectedProvider)
        _uiState.update { it.copy(providerId = selectedProvider, modelId = selectedModel) }
        persistedProfileId?.let { profileId ->
            toolExecutor.setCurrentProfileId(profileId)
        }
        currentConversationId?.let { savedId ->
            loadConversation(savedId)
        }
        viewModelScope.launch {
            conversationRepository.getAllConversations().collect { convos ->
                _conversations.value = convos
            }
        }
    }

    fun selectProvider(providerId: String) {
        val cfg = providerStore.getProviderConfig(providerId) ?: return
        val nextModel = if (cfg.models.any { it.id == _uiState.value.modelId }) {
            _uiState.value.modelId
        } else {
            cfg.models.firstOrNull()?.id ?: _uiState.value.modelId
        }
        _uiState.update { it.copy(providerId = providerId, modelId = nextModel) }
        providerStore.setSelected(providerId, nextModel)
    }

    fun selectModel(modelId: String) {
        _uiState.update { it.copy(modelId = modelId) }
        providerStore.setSelected(_uiState.value.providerId, modelId)
    }

    fun selectProviderAndModel(providerId: String, modelId: String) {
        _uiState.update { it.copy(providerId = providerId, modelId = modelId) }
        providerStore.setSelected(providerId, modelId)
    }

    fun updateProvider(config: ProviderConfig) {
        providerStore.updateProvider(config)
    }

    fun addCustomProvider(
        name: String,
        baseUrl: String,
        apiKey: String,
        protocol: ProviderProtocol,
        initialModelId: String
    ) {
        val created = providerStore.addCustomProvider(
            name = name,
            baseUrl = baseUrl,
            apiKey = apiKey,
            protocol = protocol,
            initialModelId = initialModelId,
            requiresApiKey = apiKey.isNotBlank()
        )
        if (created.models.isNotEmpty()) {
            selectProviderAndModel(created.id, created.models.first().id)
        }
        _providerStatusMessage.value = "Added ${created.name}"
    }

    fun deleteCustomProvider(providerId: String) {
        providerStore.deleteCustomProvider(providerId)
        if (_uiState.value.providerId == providerId) {
            val fallbackProvider = providerStore.getSelectedProviderId()
            val fallbackModel = providerStore.getSelectedModelId(fallbackProvider)
            selectProviderAndModel(fallbackProvider, fallbackModel)
        }
    }

    fun fetchModels(providerId: String) {
        if (_fetchingProviderId.value != null) return
        _fetchingProviderId.value = providerId
        _providerStatusMessage.value = null
        viewModelScope.launch {
            val result = providerStore.fetchModelsForProvider(providerId)
            _fetchingProviderId.value = null
            result.onSuccess { list ->
                _providerStatusMessage.value = if (list.isEmpty()) {
                    "No chat models returned by endpoint"
                } else {
                    "Fetched ${list.size} models"
                }
            }.onFailure { err ->
                _providerStatusMessage.value = "Fetch failed: ${err.message ?: "Unknown error"}"
            }
        }
    }

    fun addCustomModel(
        providerId: String,
        modelId: String,
        label: String = "",
        thinking: Boolean = false,
        nativeTools: Boolean = true,
        context: String = "",
        protocolOverride: ProviderProtocol? = null
    ) {
        providerStore.addCustomModel(providerId, modelId, label, thinking, nativeTools, context, protocolOverride)
        selectProviderAndModel(providerId, modelId.trim())
        _providerStatusMessage.value = "Added model ${modelId.trim()}"
    }

    fun removeModel(providerId: String, modelId: String) {
        providerStore.removeModel(providerId, modelId)
    }

    fun updateSettings(settings: AiGenerationSettings) {
        providerStore.updateSettings(settings)
    }

    fun resetSettings() {
        providerStore.resetSettings()
        _providerStatusMessage.value = "Settings reset to defaults"
    }

    fun clearProviderStatusMessage() {
        _providerStatusMessage.value = null
    }

    fun setCurrentProfileId(profileId: Long?) {
        persistedProfileId = profileId
        toolExecutor.setCurrentProfileId(profileId)
    }

    fun loadConversation(conversationId: Long) {
        viewModelScope.launch {
            val conversation = conversationRepository.getConversationById(conversationId) ?: return@launch
            currentConversationId = conversationId
            val messages = conversationRepository.getMessagesSync(conversationId)

            val validProvider = providerStore.getProviderConfig(conversation.providerId)
            val resolvedProviderId = validProvider?.id ?: _uiState.value.providerId
            val resolvedModelId = if (validProvider != null) conversation.model else _uiState.value.modelId

            _uiState.update {
                it.copy(
                    conversationId = conversationId,
                    conversationTitle = conversation.title,
                    messages = messages,
                    providerId = resolvedProviderId,
                    modelId = resolvedModelId,
                    error = null,
                    isProcessing = false
                )
            }
        }
    }

    fun createNewConversation(title: String = "New Chat"): Long {
        activeJob?.cancel()
        activeJob = null
        currentConversationId = null

        _uiState.update {
            it.copy(
                conversationId = null,
                conversationTitle = title,
                messages = emptyList(),
                isProcessing = false,
                processingStep = 0,
                processingToolName = null,
                processingStatus = "",
                steps = emptyList(),
                streamText = "",
                error = null
            )
        }
        serviceStopper(appContext)
        return 0L
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            conversationRepository.deleteConversation(conversationId)
            if (currentConversationId == conversationId) {
                currentConversationId = null
                _uiState.update {
                    it.copy(
                        conversationId = null,
                        conversationTitle = "",
                        messages = emptyList(),
                        error = null
                    )
                }
            }
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            sendMutex.withLock {
                if (_uiState.value.isProcessing) return@withLock

                _uiState.update {
                    it.copy(
                        isProcessing = true,
                        processingStep = 0,
                        processingToolName = null,
                        processingStatus = "Thinking...",
                        error = null,
                        steps = emptyList(),
                        streamText = "",
                        startedAt = System.currentTimeMillis()
                    )
                }

                val conversationId = try {
                    ensureConversationId(text)
                } catch (e: CancellationException) {
                    _uiState.update { it.copy(isProcessing = false, processingStatus = "") }
                    throw e
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(isProcessing = false, processingStatus = "", error = "Error: ${e.message}")
                    }
                    return@withLock
                }

                val userMessage = ChatMessage(
                    id = 0,
                    conversationId = conversationId,
                    role = "user",
                    content = text,
                    thinking = null,
                    toolCalls = emptyList(),
                    toolCallId = null,
                    toolName = null,
                    createdAt = System.currentTimeMillis()
                )

                val savedUserMessage = try {
                    val savedId = conversationRepository.addMessage(userMessage)
                    userMessage.copy(id = savedId)
                } catch (e: CancellationException) {
                    _uiState.update { it.copy(isProcessing = false, processingStatus = "") }
                    throw e
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(isProcessing = false, processingStatus = "", error = "Error: ${e.message}")
                    }
                    return@withLock
                }

                val updatedState = _uiState.updateAndGet { state ->
                    state.copy(
                        conversationId = conversationId,
                        messages = state.messages + savedUserMessage
                    )
                }

                serviceStarter(appContext, conversationId)

                val aiMessages = updatedState.messages.map { msg ->
                    AiMessage(
                        role = msg.role,
                        content = msg.content,
                        toolCalls = msg.toolCalls,
                        toolCallId = msg.toolCallId,
                        name = msg.toolName,
                        thinking = msg.thinking
                    )
                }

                activeJob = viewModelScope.launch {
                    runAgentForConversation(conversationId, aiMessages)
                }
            }
        }
    }

    private suspend fun ensureConversationId(initialText: String): Long {
        currentConversationId?.let { existingId ->
            return existingId
        }
        val title = if (initialText.length > 40) initialText.take(40) + "..." else initialText
        val createdId = conversationRepository.createConversation(
            title = title,
            providerId = _uiState.value.providerId,
            model = _uiState.value.modelId,
            qwenChatId = null,
            qwenParentId = null
        )
        currentConversationId = createdId
        _uiState.update { it.copy(conversationId = createdId, conversationTitle = title) }
        return createdId
    }

    private suspend fun runAgentForConversation(
        conversationId: Long,
        aiMessages: List<AiMessage>
    ) {
        try {
            var finalContent = ""
            var finalThinking: String? = null
            val finalToolCalls = mutableListOf<ToolCall>()

            agent.runAgentStream(
                messages = aiMessages,
                providerId = _uiState.value.providerId,
                model = _uiState.value.modelId,
                currentProfileId = persistedProfileId
            ).collect { event ->
                when (event.type) {
                    "step" -> {
                        val step = event.step ?: 0
                        _uiState.update {
                            it.copy(
                                processingStep = step,
                                processingStatus = "Step $step: Thinking...",
                                streamText = "",
                                steps = it.steps.map { st -> if (st.kind == "think") st.copy(done = true) else st } +
                                    com.jyotish.sakha.ui.screen.ai.TimelineStep("think", "Thinking", false)
                            )
                        }
                        AiChatService.progressState.value = AiChatService.ProgressState(
                            isProcessing = true, step = step, statusText = "Step $step: Thinking..."
                        )
                        serviceUpdater(appContext, "Step $step: Thinking...")
                    }
                    "content" -> {
                        finalContent = event.fullContent ?: (finalContent + (event.text ?: ""))
                        _uiState.update { it.copy(streamText = finalContent) }
                    }
                    "thinking" -> {
                        finalThinking = event.fullThinking ?: ((finalThinking ?: "") + (event.text ?: ""))
                    }
                    "tool_call" -> Unit
                    "tool_calls" -> {
                        event.toolCalls?.forEach { tc -> if (finalToolCalls.none { it.id == tc.id }) finalToolCalls.add(tc) }
                    }
                    "tool_executing" -> {
                        val toolName = event.toolName ?: "tool"
                        _uiState.update {
                            it.copy(
                                processingToolName = toolName,
                                processingStatus = "Using: $toolName",
                                steps = it.steps.map { st -> if (st.kind == "think") st.copy(done = true) else st } +
                                    com.jyotish.sakha.ui.screen.ai.TimelineStep("tool", com.jyotish.sakha.ui.screen.ai.toolLabel(toolName), false)
                            )
                        }
                        AiChatService.progressState.value = AiChatService.ProgressState(
                            isProcessing = true, step = _uiState.value.processingStep,
                            currentToolName = toolName, statusText = "Using: $toolName"
                        )
                        serviceUpdater(appContext, "Using: $toolName")
                    }
                    "tool_result" -> {
                        val label = com.jyotish.sakha.ui.screen.ai.toolLabel(event.toolName ?: "")
                        _uiState.update {
                            val at = it.steps.indexOfLast { st -> st.kind == "tool" && st.label == label && !st.done }
                            it.copy(
                                processingToolName = null,
                                processingStatus = "Processing result...",
                                steps = if (at >= 0) it.steps.toMutableList().also { l -> l[at] = l[at].copy(done = true) } else it.steps
                            )
                        }
                    }
                    "finish" -> {
                        _uiState.update { it.copy(processingStatus = "Finishing...") }
                    }
                    "error" -> {
                        _uiState.update {
                            it.copy(isProcessing = false, error = event.error)
                        }
                        serviceStopper(appContext)
                    }
                    "done" -> {
                        val content = event.text?.takeIf { it.isNotBlank() }
                            ?: finalContent.takeIf { it.isNotBlank() }
                            ?: ""
                        val thinking = event.thinking?.takeIf { it.isNotBlank() }
                            ?: finalThinking?.takeIf { it.isNotBlank() }

                        val assistantMessage = ChatMessage(
                            id = 0,
                            conversationId = conversationId,
                            role = "assistant",
                            content = content,
                            thinking = thinking,
                            toolCalls = finalToolCalls.toList(),
                            toolCallId = null,
                            toolName = null,
                            createdAt = System.currentTimeMillis()
                        )
                        val savedAssistantId = conversationRepository.addMessage(assistantMessage)
                        val persistedMessages = mutableListOf(assistantMessage.copy(id = savedAssistantId))

                        for (tc in finalToolCalls) {
                            val toolMessage = ChatMessage(
                                id = 0,
                                conversationId = conversationId,
                                role = "tool",
                                content = "Tool ${tc.name} executed",
                                thinking = null,
                                toolCalls = emptyList(),
                                toolCallId = tc.id,
                                toolName = tc.name,
                                createdAt = System.currentTimeMillis()
                            )
                            val savedToolId = conversationRepository.addMessage(toolMessage)
                            persistedMessages.add(toolMessage.copy(id = savedToolId))
                        }

                        val newMessagesSnapshot = _uiState.value.messages + persistedMessages
                        val title = if (newMessagesSnapshot.firstOrNull()?.role == "user") {
                            val firstUserMsg = newMessagesSnapshot.first { it.role == "user" }.content
                            if (firstUserMsg.length > 40) firstUserMsg.take(40) + "..." else firstUserMsg
                        } else {
                            _uiState.value.conversationTitle.ifBlank { "New Chat" }
                        }

                        conversationRepository.updateConversationMetadata(
                            id = conversationId,
                            title = title,
                            providerId = _uiState.value.providerId,
                            model = _uiState.value.modelId,
                            updatedAt = System.currentTimeMillis()
                        )

                        _uiState.update {
                            it.copy(
                                messages = it.messages + persistedMessages,
                                isProcessing = false,
                                processingStep = 0,
                                processingToolName = null,
                                processingStatus = "",
                                error = null,
                                conversationTitle = title,
                                steps = emptyList(),
                                streamText = ""
                            )
                        }
                        serviceStopper(appContext)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(isProcessing = false, error = "Error: ${e.message}")
            }
            serviceStopper(appContext)
        }
    }

    fun cancelProcessing() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            it.copy(
                steps = emptyList(),
                streamText = "",
                isProcessing = false,
                processingStep = 0,
                processingToolName = null,
                processingStatus = ""
            )
        }
        serviceStopper(appContext)
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun getAvailableProviders(): List<ProviderInfo> =
        providerConfigs.value.map { ProviderInfo.fromConfig(it) }

    fun getAvailableModels(providerId: String): List<ProviderModel> =
        providerConfigs.value.firstOrNull { it.id == providerId }?.models ?: emptyList()

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
        serviceStopper(appContext)
    }

    companion object {
        internal const val KEY_CONVERSATION_ID = "current_conversation_id"
        internal const val KEY_PROFILE_ID = "current_profile_id"
    }
}