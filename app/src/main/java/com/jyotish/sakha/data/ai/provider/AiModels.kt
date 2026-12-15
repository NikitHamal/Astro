package com.jyotish.sakha.data.ai.provider

enum class ProviderProtocol(val id: String, val displayName: String) {
    OPENAI_COMPATIBLE("openai", "OpenAI Compatible"),
    ANTHROPIC("anthropic", "Anthropic Messages"),
    GEMINI("gemini", "Google Gemini");

    companion object {
        fun fromId(id: String?): ProviderProtocol =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OPENAI_COMPATIBLE
    }
}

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
    val nativeTools: Boolean = true,
    val context: String = "",
    val isCustom: Boolean = false
)

data class ProviderConfig(
    val id: String,
    val name: String,
    val description: String,
    val protocol: ProviderProtocol,
    val baseUrl: String,
    val apiKey: String = "",
    val isBuiltIn: Boolean = true,
    val requiresApiKey: Boolean = true,
    val enabled: Boolean = true,
    val models: List<ProviderModel> = emptyList(),
    val customHeaders: Map<String, String> = emptyMap()
) {
    val isConfigured: Boolean
        get() = !requiresApiKey || apiKey.isNotBlank()
}

data class AiGenerationSettings(
    val temperature: Float = 0.7f,
    val topP: Float = 1.0f,
    val maxTokens: Int = 8192,
    val reasoningEffort: String = "medium", // "none", "low", "medium", "high"
    val customSystemPrompt: String = "",
    val attachChartDossier: Boolean = true,
    val enableTools: Boolean = true,
    val maxAgentSteps: Int = 12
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