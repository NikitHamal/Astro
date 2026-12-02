package com.jyotish.sakha.data.ai.provider

data class AiMessage(
    val role: String,
    val content: String,
    val toolCalls: List<ToolCall> = emptyList(),
    val toolCallId: String? = null,
    val name: String? = null,
    val thinking: String? = null
)

data class ToolCall(
    val id: String,
    val name: String,
    val arguments: String
)

data class ToolDefinition(
    val name: String,
    val description: String,
    val parameters: Map<String, ToolParameter>
) {
    data class ToolParameter(
        val type: String,
        val description: String,
        val required: Boolean,
        val enum: List<String>? = null
    )
}

data class ProviderModel(
    val id: String,
    val label: String,
    val providerId: String,
    val thinking: Boolean = false,
    val nativeTools: Boolean = false,
    val context: String = "",
    /** Reasoning levels that map to an id suffix, lowest first. Empty when the model has one setting. */
    val efforts: List<String> = emptyList(),
    /** Id without the effort suffix; equals [id] when [efforts] is empty. */
    val baseId: String = id
)

data class StreamEvent(
    val type: String,
    val text: String? = null,
    val fullContent: String? = null,
    val thinking: String? = null,
    val fullThinking: String? = null,
    val toolCalls: List<ToolCall>? = null,
    val toolCall: ToolCall? = null,
    val finishReason: String? = null,
    val error: String? = null,
    val usage: TokenUsage? = null,
    val step: Int? = null,
    val toolName: String? = null,
    val toolResult: Any? = null
)

data class TokenUsage(
    val promptTokens: Int = 0,
    val completionTokens: Int = 0,
    val totalTokens: Int = 0
)

data class AgentResult(
    val message: AiMessage,
    val providerId: String,
    val qwenChatId: String? = null,
    val qwenParentId: String? = null
)

sealed class ProviderConfig {
    data class QwenConfig(
        val token: String? = null
    ) : ProviderConfig()

    data class QwenCloudConfig(
        val token: String? = null
    ) : ProviderConfig()

    data class ByokConfig(
        val apiKey: String,
        val baseUrl: String = "https://api.paxsenix.org/v1"
    ) : ProviderConfig()

    data class GeminiConfig(
        val apiKey: String,
        val baseUrl: String = "https://generativelanguage.googleapis.com/v1beta/openai"
    ) : ProviderConfig()

    data class OpenAiCompatibleConfig(
        val apiKey: String,
        val baseUrl: String,
        val name: String
    ) : ProviderConfig()
}