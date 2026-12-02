package com.jyotish.sakha.data.ai.provider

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
    @Volatile private var qwenCloudRegistered = false
    private val ORDER = listOf(AiProvider.ANTIGRAVITY, AiProvider.GEMINI4, AiProvider.HFROUTER, AiProvider.TOGETHER, AiProvider.FREELLM, AiProvider.BRIDGE, AiProvider.NIM, AiProvider.BLOCKRUN, AiProvider.ZEN, AiProvider.QWEN, AiProvider.QWENCLOUD, AiProvider.UNIKEY)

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
        val unikeyProvider = UnikeyProvider()
        register(
            provider = unikeyProvider,
            info = ProviderInfo(
                id = AiProvider.UNIKEY,
                name = "Unikey (Free trial)",
                description = "GPT, Grok, DeepSeek, Claude via Unikey anonymous trial",
                isOfficial = false,
                isFree = true,
                requiresApiKey = false,
                models = UnikeyProvider.MODELS,
                supportsStreaming = true,
                supportsThinking = true,
                supportsToolCalls = false
            )
        )
        for ((provider, info) in GatewayCatalog.all()) register(provider, info)
    }

    fun register(provider: AiProvider, info: ProviderInfo) {
        providers[provider.id] = provider
        infoMap[provider.id] = info
    }

    /**
     * QwenCloud needs an Android Context (risk-token prefs), so it cannot be
     * built in [init]. The Application calls this once at startup; the Hilt
     * path in AppModule re-registers the same id idempotently.
     */
    fun ensureQwenCloud(context: android.content.Context) {
        if (qwenCloudRegistered) return
        synchronized(this) {
            if (qwenCloudRegistered) return
            qwenCloudRegistered = true
            val provider = QwenCloudProvider(context.applicationContext)
            register(
                provider = provider,
                info = ProviderInfo(
                    id = AiProvider.QWENCLOUD,
                    name = "QwenCloud (Free)",
                    description = "Alibaba QwenCloud playground - needs a browser risk token, see model sheet",
                    isOfficial = false,
                    isFree = true,
                    requiresApiKey = false,
                    models = QwenCloudProvider.MODELS,
                    supportsStreaming = true,
                    supportsThinking = true,
                    supportsToolCalls = false
                )
            )
        }
    }

    fun get(id: String): AiProvider? = providers[id]

    fun getInfo(id: String): ProviderInfo? = infoMap[id]

    fun getAllProviders(): List<Pair<AiProvider, ProviderInfo>> {
        return providers.keys.sortedBy { ORDER.indexOf(it).let { i -> if (i < 0) 99 else i } }.mapNotNull { id ->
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