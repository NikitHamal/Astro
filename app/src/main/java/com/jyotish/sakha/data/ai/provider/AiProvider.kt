package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.flow.Flow

interface AiProvider {
    val protocol: ProviderProtocol

    suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>>

    fun chatStream(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig,
        settings: AiGenerationSettings = AiGenerationSettings(),
        tools: List<ToolDefinition>? = null
    ): Flow<StreamEvent>

    companion object {
        const val OPENAI = "openai"
        const val ANTHROPIC = "anthropic"
        const val GEMINI = "gemini"
        const val OPENROUTER = "openrouter"
        const val DEEPSEEK = "deepseek"
        const val XAI = "xai"
        const val GROQ = "groq"
        const val MISTRAL = "mistral"
        const val OLLAMA = "ollama"
    }
}