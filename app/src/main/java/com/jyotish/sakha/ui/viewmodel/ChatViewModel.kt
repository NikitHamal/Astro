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
    val providerId: String = AiProvider.ANTIGRAVITY,
    val modelId: String = "gemini-4-hydrogen-xhigh",
    val steps: List<com.jyotish.sakha.ui.screen.ai.TimelineStep> = emptyList(),
    val streamText: String = "",
    val startedAt: Long = 0L
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val agent: AstroAgent,
    private val conversationRepository: ConversationRepository,
    private val qwenProvider: QwenProvider,
    private val qwenCloudProvider: QwenCloudProvider,
    private val toolExecutor: AstroToolExecutor
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val currentMessages = mutableListOf<ChatMessage>()
    private var currentConversationId: Long? = null
    private var currentProfileId: Long? = null
    private var activeJob: Job? = null

    private val prefs = appContext.getSharedPreferences("ai_prefs", Context.MODE_PRIVATE)

    init {
        val savedProvider = prefs.getString("provider", null)
        val savedModel = prefs.getString("model", null)
        if (savedProvider != null && savedModel != null && ProviderRegistry.get(savedProvider) != null) {
            _uiState.update { it.copy(providerId = savedProvider, modelId = savedModel) }
        }
        viewModelScope.launch {
            conversationRepository.getAllConversations().collect { convos ->
                _conversations.value = convos
            }
        }
    }

    fun selectProvider(providerId: String) {
        _uiState.update { it.copy(providerId = providerId) }
        prefs.edit().putString("provider", providerId).apply()
    }

    fun selectModel(modelId: String) {
        _uiState.update { it.copy(modelId = modelId) }
        prefs.edit().putString("model", modelId).apply()
    }

    fun setCurrentProfileId(profileId: Long?) {
        currentProfileId = profileId
    }

    fun loadConversation(conversationId: Long) {
        viewModelScope.launch {
            val conversation = conversationRepository.getConversationById(conversationId) ?: return@launch
            currentConversationId = conversationId
            val messages = conversationRepository.getMessagesSync(conversationId)
            currentMessages.clear()
            currentMessages.addAll(messages)

            _uiState.update {
                it.copy(
                    conversationId = conversationId,
                    conversationTitle = conversation.title,
                    messages = messages,
                    providerId = conversation.providerId,
                    modelId = conversation.model,
                    error = null,
                    isProcessing = false
                )
            }

            if (conversation.providerId == AiProvider.QWEN) {
                qwenProvider.setSessionInfo(conversation.qwenChatId, conversation.qwenParentId)
            }
        }
    }

    fun createNewConversation(title: String = "New Chat"): Long {
        activeJob?.cancel()
        currentConversationId = null
        currentMessages.clear()
        qwenProvider.resetSession()

        _uiState.update {
            it.copy(
                conversationId = null,
                conversationTitle = title,
                messages = emptyList(),
                isProcessing = false,
                error = null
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
                        error = null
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

            val qwenChatId = if (_uiState.value.providerId == AiProvider.QWEN) {
                qwenProvider.getSessionInfo().first
            } else null
            val qwenParentId = if (_uiState.value.providerId == AiProvider.QWEN) {
                qwenProvider.getSessionInfo().second
            } else null

            try {
                var finalContent = ""
                var finalThinking: String? = null
                val finalToolCalls = mutableListOf<ToolCall>()

                agent.runAgentStream(
                    messages = aiMessages,
                    providerId = _uiState.value.providerId,
                    model = _uiState.value.modelId,
                    existingQwenChatId = qwenChatId,
                    existingQwenParentId = qwenParentId,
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
                            finalThinking = event.fullThinking ?: (finalThinking ?: "" + (event.text ?: ""))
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
                            _uiState.update {
                                it.copy(processingStatus = "Finishing...")
                            }
                        }
                        "error" -> {
                            _uiState.update {
                                it.copy(
                                    isProcessing = false,
                                    error = event.error
                                )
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
                                        qwenChatId = qwenProvider.getSessionInfo().first,
                                        qwenParentId = qwenProvider.getSessionInfo().second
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
                    it.copy(
                        isProcessing = false,
                        error = "Error: ${e.message}"
                    )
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
                    qwenChatId = qwenProvider.getSessionInfo().first,
                    qwenParentId = qwenProvider.getSessionInfo().second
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

    fun getAvailableProviders(): List<ProviderInfo> {
        return ProviderRegistry.getAllProviders().map { (provider, info) -> info }
    }

    fun getAvailableModels(providerId: String): List<ProviderModel> {
        return ProviderRegistry.getInfo(providerId)?.models ?: emptyList()
    }

    private val _qwenCloudToken = MutableStateFlow("")
    val qwenCloudToken: StateFlow<String> = _qwenCloudToken.asStateFlow()

    fun loadQwenCloudToken() {
        _qwenCloudToken.value = qwenCloudProvider.getRiskToken()
    }

    fun setQwenCloudToken(token: String) {
        qwenCloudProvider.setRiskToken(token)
        _qwenCloudToken.value = token.trim()
    }

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
        AiChatService.stop(appContext)
    }
}