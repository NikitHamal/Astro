package com.jyotish.sakha.data.ai.provider

/**
 * Built-in official AI provider presets (frontier cloud APIs + local Ollama).
 * Users bring their own API keys (stored locally on device only) or connect
 * to a local/self-hosted OpenAI-, Anthropic-, or Gemini-compatible server.
 */
object BuiltInProviders {

    private fun m(
        providerId: String,
        id: String,
        label: String,
        ctx: String = "",
        thinking: Boolean = false,
        nativeTools: Boolean = true
    ) = ProviderModel(
        id = id,
        label = label,
        providerId = providerId,
        thinking = thinking,
        nativeTools = nativeTools,
        context = ctx
    )

    fun defaults(): List<ProviderConfig> = listOf(
        ProviderConfig(
            id = AiProvider.OPENAI,
            name = "OpenAI",
            description = "GPT-5, o3, GPT-4.1 via api.openai.com",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://api.openai.com/v1",
            isBuiltIn = true,
            requiresApiKey = true,
            models = listOf(
                m(AiProvider.OPENAI, "gpt-5", "GPT-5", "400K", thinking = true),
                m(AiProvider.OPENAI, "gpt-5-mini", "GPT-5 Mini", "400K", thinking = true),
                m(AiProvider.OPENAI, "o3", "o3", "200K", thinking = true),
                m(AiProvider.OPENAI, "o4-mini", "o4-mini", "200K", thinking = true),
                m(AiProvider.OPENAI, "gpt-4.1", "GPT-4.1", "1M"),
                m(AiProvider.OPENAI, "gpt-4o", "GPT-4o", "128K")
            )
        ),
        ProviderConfig(
            id = AiProvider.ANTHROPIC,
            name = "Anthropic",
            description = "Claude Opus, Sonnet & Haiku via api.anthropic.com",
            protocol = ProviderProtocol.ANTHROPIC,
            baseUrl = "https://api.anthropic.com/v1",
            isBuiltIn = true,
            requiresApiKey = true,
            models = listOf(
                m(AiProvider.ANTHROPIC, "claude-opus-4-1-20250805", "Claude Opus 4.1", "200K", thinking = true),
                m(AiProvider.ANTHROPIC, "claude-sonnet-4-5-20250929", "Claude Sonnet 4.5", "200K", thinking = true),
                m(AiProvider.ANTHROPIC, "claude-haiku-4-5-20251001", "Claude Haiku 4.5", "200K", thinking = true)
            )
        ),
        ProviderConfig(
            id = AiProvider.GEMINI,
            name = "Google Gemini",
            description = "Gemini 2.5 Pro & Flash via Google AI Studio",
            protocol = ProviderProtocol.GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com/v1beta",
            isBuiltIn = true,
            requiresApiKey = true,
            models = listOf(
                m(AiProvider.GEMINI, "gemini-2.5-pro", "Gemini 2.5 Pro", "1M", thinking = true),
                m(AiProvider.GEMINI, "gemini-2.5-flash", "Gemini 2.5 Flash", "1M", thinking = true),
                m(AiProvider.GEMINI, "gemini-2.5-flash-lite", "Gemini 2.5 Flash-Lite", "1M")
            )
        ),
        ProviderConfig(
            id = AiProvider.OPENROUTER,
            name = "OpenRouter",
            description = "Unified access to 300+ frontier & open models",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://openrouter.ai/api/v1",
            isBuiltIn = true,
            requiresApiKey = true,
            models = listOf(
                m(AiProvider.OPENROUTER, "anthropic/claude-sonnet-4.5", "Claude Sonnet 4.5", "200K", thinking = true),
                m(AiProvider.OPENROUTER, "google/gemini-2.5-pro", "Gemini 2.5 Pro", "1M", thinking = true),
                m(AiProvider.OPENROUTER, "openai/gpt-5", "GPT-5", "400K", thinking = true),
                m(AiProvider.OPENROUTER, "deepseek/deepseek-r1", "DeepSeek R1", "128K", thinking = true)
            )
        ),
        ProviderConfig(
            id = AiProvider.DEEPSEEK,
            name = "DeepSeek",
            description = "DeepSeek-R1 & DeepSeek-V3 via api.deepseek.com",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://api.deepseek.com/v1",
            isBuiltIn = true,
            requiresApiKey = true,
            models = listOf(
                m(AiProvider.DEEPSEEK, "deepseek-reasoner", "DeepSeek R1 (Reasoner)", "128K", thinking = true),
                m(AiProvider.DEEPSEEK, "deepseek-chat", "DeepSeek V3 (Chat)", "128K")
            )
        ),
        ProviderConfig(
            id = AiProvider.XAI,
            name = "xAI (Grok)",
            description = "Grok 4 & Grok 3 via api.x.ai",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://api.x.ai/v1",
            isBuiltIn = true,
            requiresApiKey = true,
            models = listOf(
                m(AiProvider.XAI, "grok-4", "Grok 4", "256K", thinking = true),
                m(AiProvider.XAI, "grok-3", "Grok 3", "128K"),
                m(AiProvider.XAI, "grok-3-mini", "Grok 3 Mini", "128K", thinking = true)
            )
        ),
        ProviderConfig(
            id = AiProvider.GROQ,
            name = "Groq",
            description = "Ultra-fast open-weight inference via api.groq.com",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://api.groq.com/openai/v1",
            isBuiltIn = true,
            requiresApiKey = true,
            models = listOf(
                m(AiProvider.GROQ, "llama-3.3-70b-versatile", "Llama 3.3 70B", "128K"),
                m(AiProvider.GROQ, "qwen-qwq-32b", "Qwen QwQ 32B", "128K", thinking = true),
                m(AiProvider.GROQ, "deepseek-r1-distill-llama-70b", "DeepSeek R1 Distill 70B", "128K", thinking = true)
            )
        ),
        ProviderConfig(
            id = AiProvider.MISTRAL,
            name = "Mistral AI",
            description = "Mistral Large & Magistral via api.mistral.ai",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://api.mistral.ai/v1",
            isBuiltIn = true,
            requiresApiKey = true,
            models = listOf(
                m(AiProvider.MISTRAL, "mistral-large-latest", "Mistral Large", "128K"),
                m(AiProvider.MISTRAL, "magistral-medium-latest", "Magistral Medium", "128K", thinking = true)
            )
        ),
        ProviderConfig(
            id = "azure_openai",
            name = "Azure OpenAI",
            description = "Azure OpenAI / Foundry (Responses & Chat Completions)",
            protocol = ProviderProtocol.OPENAI_RESPONSES,
            baseUrl = "https://YOUR-RESOURCE.openai.azure.com/openai/v1",
            requiresApiKey = true,
            authHeaderName = "api-key",
            authHeaderPrefix = "NONE",
            queryParams = mapOf("api-version" to "2025-03-01-preview"),
            models = listOf(
                ProviderModel("gpt-5", "GPT-5", "azure_openai", thinking = true, nativeTools = true, context = "400K"),
                ProviderModel("gpt-4.1", "GPT-4.1", "azure_openai", thinking = false, nativeTools = true, context = "1M"),
                ProviderModel("o4-mini", "o4-mini", "azure_openai", thinking = true, nativeTools = true, context = "200K")
            )
        ),
        ProviderConfig(
            id = AiProvider.OLLAMA,
            name = "Ollama (Local)",
            description = "Private local models on device; LAN servers require HTTPS (no key needed)",
            protocol = ProviderProtocol.OPENAI_COMPATIBLE,
            baseUrl = "http://127.0.0.1:11434/v1",
            isBuiltIn = true,
            requiresApiKey = false,
            models = listOf(
                m(AiProvider.OLLAMA, "qwen2.5:7b", "Qwen 2.5 7B", "32K"),
                m(AiProvider.OLLAMA, "llama3.2:latest", "Llama 3.2", "128K"),
                m(AiProvider.OLLAMA, "deepseek-r1:8b", "DeepSeek R1 8B", "64K", thinking = true)
            )
        )
    )
}
