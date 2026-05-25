package com.astro.vajra.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astro.vajra.data.ai.agent.AgentConfig
import com.astro.vajra.data.ai.agent.AstroAgent
import com.astro.vajra.data.ai.agent.AstroToolExecutor
import com.astro.vajra.data.ai.provider.*
import com.astro.vajra.data.repository.ChatMessage
import com.astro.vajra.data.repository.Conversation
import com.astro.vajra.data.repository.ConversationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val streamingThinking: String = "",
    val currentToolCalls: List<ToolCall> = emptyList(),
    val currentToolName: String? = null,
    val currentToolResult: Any? = null,
    val error: String? = null,
    val conversationId: Long? = null,
    val conversationTitle: String = "",
    val providerId: String = AiProvider.QWEN,
    val modelId: String = "qwen3.6-plus"
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val agent: AstroAgent,
    private val conversationRepository: ConversationRepository,
    private val qwenProvider: QwenProvider,
    private val toolExecutor: AstroToolExecutor
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val currentMessages = mutableListOf<ChatMessage>()
    private var currentConversationId: Long? = null
    private var currentProfileId: Long? = null

    init {
        viewModelScope.launch {
            conversationRepository.getAllConversations().collect { convos ->
                _conversations.value = convos
            }
        }
    }

    fun selectProvider(providerId: String) {
        _uiState.update { it.copy(providerId = providerId) }
    }

    fun selectModel(modelId: String) {
        _uiState.update { it.copy(modelId = modelId) }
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
                    error = null
                )
            }

            if (conversation.providerId == AiProvider.QWEN) {
                qwenProvider.setSessionInfo(conversation.qwenChatId, conversation.qwenParentId)
            }
        }
    }

    fun createNewConversation(title: String = "New Chat"): Long {
        currentConversationId = null
        currentMessages.clear()
        qwenProvider.resetSession()

        viewModelScope.launch {
            val id = conversationRepository.createConversation(
                title = title,
                providerId = _uiState.value.providerId,
                model = _uiState.value.modelId
            )
            currentConversationId = id
            _uiState.update {
                it.copy(
                    conversationId = id,
                    conversationTitle = title,
                    messages = emptyList(),
                    error = null
                )
            }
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
                isLoading = true,
                isStreaming = false,
                streamingText = "",
                streamingThinking = "",
                currentToolCalls = emptyList(),
                currentToolName = null,
                currentToolResult = null,
                error = null
            )
        }

        saveMessage(userMessage)

        viewModelScope.launch {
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
                agent.runAgentStream(
                    messages = aiMessages,
                    providerId = _uiState.value.providerId,
                    model = _uiState.value.modelId,
                    existingQwenChatId = qwenChatId,
                    existingQwenParentId = qwenParentId,
                    currentProfileId = currentProfileId
                ).collect { event ->
                    handleStreamEvent(event)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isStreaming = false,
                        error = "Error: ${e.message}"
                    )
                }
            }
        }
    }

    private fun handleStreamEvent(event: StreamEvent) {
        when (event.type) {
            "content" -> {
                _uiState.update {
                    it.copy(
                        isStreaming = true,
                        streamingText = event.fullContent ?: (it.streamingText + (event.text ?: "")),
                        isLoading = false
                    )
                }
            }
            "thinking" -> {
                _uiState.update {
                    it.copy(
                        streamingThinking = event.fullThinking ?: (it.streamingThinking + (event.text ?: ""))
                    )
                }
            }
            "tool_call" -> {
                event.toolCall?.let { tc ->
                    _uiState.update {
                        it.copy(currentToolCalls = it.currentToolCalls + tc)
                    }
                }
            }
            "tool_calls" -> {
                _uiState.update { it.copy(currentToolCalls = event.toolCalls ?: it.currentToolCalls) }
            }
            "tool_executing" -> {
                _uiState.update { it.copy(currentToolName = event.toolName) }
            }
            "tool_result" -> {
                _uiState.update {
                    it.copy(
                        currentToolResult = event.toolResult,
                        currentToolName = null
                    )
                }
            }
            "step" -> {
                _uiState.update { it.copy(isLoading = true) }
            }
            "finish" -> {
                _uiState.update { it.copy(isStreaming = false) }
            }
            "error" -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isStreaming = false,
                        error = event.error
                    )
                }
            }
"done" -> {
                val finalContent = event.text?.takeIf { it.isNotBlank() }
                    ?: _uiState.value.streamingText.takeIf { it.isNotBlank() }
                    ?: ""
                val finalThinking = event.thinking?.takeIf { it.isNotBlank() } ?: _uiState.value.streamingThinking.ifBlank { null }

                val assistantMessage = ChatMessage(
                    id = 0,
                    conversationId = currentConversationId ?: 0,
                    role = "assistant",
                    content = finalContent,
                    thinking = finalThinking,
                    toolCalls = _uiState.value.currentToolCalls,
                    toolCallId = null,
                    toolName = null,
                    createdAt = System.currentTimeMillis()
                )
                currentMessages.add(assistantMessage)
                saveMessage(assistantMessage)

                for (tc in _uiState.value.currentToolCalls) {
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
                    viewModelScope.launch {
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
                }

                _uiState.update {
                    it.copy(
                        messages = currentMessages.toList(),
                        isLoading = false,
                        isStreaming = false,
                        streamingText = "",
                        streamingThinking = "",
                        currentToolCalls = emptyList(),
                        currentToolName = null,
                        currentToolResult = null,
                        error = null,
                        conversationTitle = title
                    )
                }
            }
        }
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
}