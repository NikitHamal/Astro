package com.astro.vajra.data.ai.provider

data class ProviderInfo(
    val id: String,
    val name: String,
    val description: String,
    val isOfficial: Boolean,
    val isFree: Boolean,
    val requiresApiKey: Boolean,
    val models: List<ProviderModel>,
    val supportsStreaming: Boolean,
    val supportsThinking: Boolean,
    val supportsToolCalls: Boolean
)

object ProviderRegistry {
    private val providers = mutableMapOf<String, AiProvider>()
    private val infoMap = mutableMapOf<String, ProviderInfo>()

    init {
        val qwenProvider = QwenProvider()
        register(
            provider = qwenProvider,
            info = ProviderInfo(
                id = AiProvider.QWEN,
                name = "Qwen (Free)",
                description = "Qwen AI - Free, no authentication required",
                isOfficial = true,
                isFree = true,
                requiresApiKey = false,
                models = QwenProvider.MODELS,
                supportsStreaming = true,
                supportsThinking = true,
                supportsToolCalls = true
            )
        )
    }

    fun register(provider: AiProvider, info: ProviderInfo) {
        providers[provider.id] = provider
        infoMap[provider.id] = info
    }

    fun get(id: String): AiProvider? = providers[id]

    fun getInfo(id: String): ProviderInfo? = infoMap[id]

    fun getAllProviders(): List<Pair<AiProvider, ProviderInfo>> {
        return providers.keys.mapNotNull { id ->
            val provider = providers[id] ?: return@mapNotNull null
            val info = infoMap[id] ?: return@mapNotNull null
            provider to info
        }
    }

    fun getAllModels(): List<ProviderModel> {
        return infoMap.values.flatMap { it.models }
    }

    fun unregister(id: String) {
        providers.remove(id)
        infoMap.remove(id)
    }
}