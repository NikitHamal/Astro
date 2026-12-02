package com.jyotish.sakha.data.ai.provider

import com.jyotish.sakha.data.ai.provider.ProviderConfig

interface AiProvider {
    val id: String
    val name: String
    val isStreamingSupported: Boolean
    val isThinkingSupported: Boolean
    val isToolCallSupported: Boolean

    suspend fun getModels(): List<ProviderModel>

    suspend fun chat(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig? = null,
        tools: List<ToolDefinition>? = null
    ): AiMessage

    suspend fun chatStream(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig? = null,
        tools: List<ToolDefinition>? = null
): kotlinx.coroutines.flow.Flow<StreamEvent>

    companion object {
        const val QWEN = "qwen"
        const val QWENCLOUD = "qwencloud"
        const val UNIKEY = "unikey"
        const val ANTIGRAVITY = "antigravity"
        const val GEMINI4 = "gemini4"
        const val HFROUTER = "hfrouter"
        const val TOGETHER = "together"
        const val FREELLM = "freellm"
        const val BRIDGE = "aibridge"
        const val NIM = "nim"
        const val BLOCKRUN = "blockrun"
        const val ZEN = "opencodezen"
        const val BYOK = "byok"
        const val GEMINI = "gemini"
        const val OPENAI_COMPATIBLE = "openai_compatible"
    }
}