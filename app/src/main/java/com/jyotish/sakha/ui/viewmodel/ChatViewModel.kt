package com.jyotish.sakha.ui.viewmodel

import android.content.Context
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
    val startedAt: Long = 0L,
    val hasMoreMessages: Boolean = false,
    val isLoadingOlderMessages: Boolean = false
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val agent: AstroAgent,
    private val conversationRepository: ConversationRepository,
    private val providerStore: ProviderConfigStore,
    private val toolExecutor: AstroToolExecutor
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

    private val currentMessages = mutableListOf<ChatMessage>()
    private var currentConversationId: Long? = null
    private var currentProfileId: Long? = null
    private var activeJob: Job? = null

    init {
        val selectedProvider = providerStore.getSelectedProviderId()
        val selectedModel = providerStore.getSelectedModelId(selectedProvider)
        _uiState.update { it.copy(providerId = selectedProvider, modelId = selectedModel) }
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
        currentProfileId = profileId
    }

    fun loadConversation(conversationId: Long) {
        viewModelScope.launch {
            val conversation = conversationRepository.getConversationById(conversationId) ?: return@launch
            currentConversationId = conversationId
            val (windowMessages, hasMore) = fetchInitialMessagePage(
                conversationRepository = conversationRepository,
                conversationId = conversationId,
                pageSize = MESSAGE_PAGE_SIZE
            )
            currentMessages.clear()
            currentMessages.addAll(windowMessages)

            val validProvider = providerStore.getProviderConfig(conversation.providerId)
            val resolvedProviderId = validProvider?.id ?: _uiState.value.providerId
            val resolvedModelId = if (validProvider != null) conversation.model else _uiState.value.modelId

            _uiState.update {
                it.copy(
                    conversationId = conversationId,
                    conversationTitle = conversation.title,
                    messages = windowMessages,
                    providerId = resolvedProviderId,
                    modelId = resolvedModelId,
                    error = null,
                    isProcessing = false,
                    hasMoreMessages = hasMore,
                    isLoadingOlderMessages = false
                )
            }
        }
    }

    fun loadOlderMessages() {
        val conversationId = currentConversationId ?: return
        val state = _uiState.value
        if (state.isLoadingOlderMessages || !state.hasMoreMessages) return
        val oldestCreatedAt = currentMessages.firstOrNull()?.createdAt ?: return

        _uiState.update { it.copy(isLoadingOlderMessages = true) }
        viewModelScope.launch {
            val (olderPage, hasMore) = fetchOlderMessagePage(
                conversationRepository = conversationRepository,
                conversationId = conversationId,
                beforeCreatedAt = oldestCreatedAt,
                pageSize = MESSAGE_PAGE_SIZE
            )
            if (currentConversationId != conversationId) return@launch
            if (olderPage.isNotEmpty()) {
                val existingIds = currentMessages.mapNotNull { msg -> msg.id.takeIf { it > 0L } }.toSet()
                val uniqueOlder = olderPage.filter { msg -> msg.id <= 0L || msg.id !in existingIds }
                currentMessages.addAll(0, uniqueOlder)
            }
            _uiState.update {
                it.copy(
                    messages = currentMessages.toList(),
                    hasMoreMessages = hasMore,
                    isLoadingOlderMessages = false
                )
            }
        }
    }

    fun createNewConversation(title: String = "New Chat"): Long {
        activeJob?.cancel()
        currentConversationId = null
        currentMessages.clear()

        _uiState.update {
            it.copy(
                conversationId = null,
                conversationTitle = title,
                messages = emptyList(),
                isProcessing = false,
                error = null,
                hasMoreMessages = false,
                isLoadingOlderMessages = false
            )
        }

        viewModelScope.launch {
            val id = conversationRepository.createConversation(
                title = title,
                providerId = _uiState.value.providerId,
                model = _uiState.value.modelId
            )
            currentConversationId = id
            _uiState.update { it.copy(conversationId = id) }
        }

        return 0L
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            conversationRepository.deleteConversation(conversationId)
            if (currentConversationId == conversationId) {
                currentConversationId = null
                currentMessages.clear()
                _uiState.update {
                    it.copy(
                        conversationId = null,
                        conversationTitle = "",
                        messages = emptyList(),
                        error = null,
                        hasMoreMessages = false,
                        isLoadingOlderMessages = false
                    )
                }
            }
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        if (_uiState.value.isProcessing) return

        val userMessage = ChatMessage(
            id = 0,
            conversationId = currentConversationId ?: 0,
            role = "user",
            content = text,
            thinking = null,
            toolCalls = emptyList(),
            toolCallId = null,
            toolName = null,
            createdAt = System.currentTimeMillis()
        )
        currentMessages.add(userMessage)

        _uiState.update {
            it.copy(
                messages = currentMessages.toList(),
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

        saveMessage(userMessage)

        val startConvId = currentConversationId
        AiChatService.start(appContext, startConvId ?: 0L)

        activeJob = viewModelScope.launch {
            val aiMessages = currentMessages.map { msg ->
                AiMessage(
                    role = msg.role,
                    content = msg.content,
                    toolCalls = msg.toolCalls,
                    toolCallId = msg.toolCallId,
                    name = msg.toolName,
                    thinking = msg.thinking
                )
            }

            try {
                var finalContent = ""
                var finalThinking: String? = null
                val finalToolCalls = mutableListOf<ToolCall>()

                agent.runAgentStream(
                    messages = aiMessages,
                    providerId = _uiState.value.providerId,
                    model = _uiState.value.modelId,
                    currentProfileId = currentProfileId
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
                            AiChatService.updateNotification(appContext, "Step $step: Thinking...")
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
                            AiChatService.updateNotification(appContext, "Using: $toolName")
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
                            AiChatService.stop(appContext)
                        }
                        "done" -> {
                            val content = event.text?.takeIf { it.isNotBlank() }
                                ?: finalContent.takeIf { it.isNotBlank() }
                                ?: ""
                            val thinking = event.thinking?.takeIf { it.isNotBlank() }
                                ?: finalThinking?.takeIf { it.isNotBlank() }

                            val assistantMessage = ChatMessage(
                                id = 0,
                                conversationId = currentConversationId ?: 0,
                                role = "assistant",
                                content = content,
                                thinking = thinking,
                                toolCalls = finalToolCalls.toList(),
                                toolCallId = null,
                                toolName = null,
                                createdAt = System.currentTimeMillis()
                            )
                            currentMessages.add(assistantMessage)
                            saveMessage(assistantMessage)

                            for (tc in finalToolCalls) {
                                val toolMessage = ChatMessage(
                                    id = 0,
                                    conversationId = currentConversationId ?: 0,
                                    role = "tool",
                                    content = "Tool ${tc.name} executed",
                                    thinking = null,
                                    toolCalls = emptyList(),
                                    toolCallId = tc.id,
                                    toolName = tc.name,
                                    createdAt = System.currentTimeMillis()
                                )
                                currentMessages.add(toolMessage)
                                saveMessage(toolMessage)
                            }

                            val title = if (currentMessages.firstOrNull()?.role == "user") {
                                val firstUserMsg = currentMessages.first { it.role == "user" }.content
                                if (firstUserMsg.length > 40) firstUserMsg.take(40) + "..." else firstUserMsg
                            } else {
                                _uiState.value.conversationTitle.ifBlank { "New Chat" }
                            }

                            currentConversationId?.let { id ->
                                conversationRepository.updateConversation(
                                    Conversation(
                                        id = id,
                                        title = title,
                                        providerId = _uiState.value.providerId,
                                        model = _uiState.value.modelId,
                                        createdAt = 0,
                                        updatedAt = System.currentTimeMillis(),
                                        pinned = false,
                                        qwenChatId = null,
                                        qwenParentId = null
                                    )
                                )
                            }

                            _uiState.update {
                                it.copy(
                                    messages = currentMessages.toList(),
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
                            AiChatService.stop(appContext)
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isProcessing = false, error = "Error: ${e.message}")
                }
                AiChatService.stop(appContext)
            }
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
        AiChatService.stop(appContext)
    }

    private fun saveMessage(message: ChatMessage) {
        viewModelScope.launch {
            if (currentConversationId == null) {
                val id = conversationRepository.createConversation(
                    title = if (message.role == "user") {
                        if (message.content.length > 40) message.content.take(40) + "..." else message.content
                    } else "New Chat",
                    providerId = _uiState.value.providerId,
                    model = _uiState.value.modelId,
                    qwenChatId = null,
                    qwenParentId = null
                )
                currentConversationId = id
                _uiState.update { it.copy(conversationId = id) }
            }
            conversationRepository.addMessage(message.copy(conversationId = currentConversationId ?: 0))
        }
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
        AiChatService.stop(appContext)
    }

    companion object {
        const val MESSAGE_PAGE_SIZE = ConversationRepository.DEFAULT_MESSAGE_WINDOW

        internal suspend fun fetchInitialMessagePage(
            conversationRepository: ConversationRepository,
            conversationId: Long,
            pageSize: Int = MESSAGE_PAGE_SIZE
        ): Pair<List<ChatMessage>, Boolean> {
            val fetched = conversationRepository.getRecentMessagesSync(
                conversationId = conversationId,
                limit = pageSize + 1
            )
            val hasMore = fetched.size > pageSize
            val page = if (hasMore) fetched.drop(1) else fetched
            return page to hasMore
        }

        internal suspend fun fetchOlderMessagePage(
            conversationRepository: ConversationRepository,
            conversationId: Long,
            beforeCreatedAt: Long,
            pageSize: Int = MESSAGE_PAGE_SIZE
        ): Pair<List<ChatMessage>, Boolean> {
            val fetched = conversationRepository.getMessagesBeforeSync(
                conversationId = conversationId,
                beforeCreatedAt = beforeCreatedAt,
                limit = pageSize + 1
            )
            val hasMore = fetched.size > pageSize
            val page = if (hasMore) fetched.drop(1) else fetched
            return page to hasMore
        }
    }
}