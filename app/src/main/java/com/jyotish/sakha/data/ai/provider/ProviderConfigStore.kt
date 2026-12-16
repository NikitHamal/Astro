package com.jyotish.sakha.data.ai.provider

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local-first store for all AI provider configurations (API keys, custom base URLs,
 * custom headers, live-fetched & custom models, user-created custom providers) and
 * advanced generation settings. Everything stays strictly on-device in private app storage.
 */
@Singleton
class ProviderConfigStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val openAiProvider = OpenAiCompatibleProvider()
    private val openAiResponsesProvider = OpenAiResponsesProvider()
    private val anthropicProvider = AnthropicProvider()
    private val geminiProvider = GeminiProvider()
    private val ollamaNativeProvider = OllamaNativeProvider()

    private val _providers = MutableStateFlow<List<ProviderConfig>>(loadProviders())
    val providers: StateFlow<List<ProviderConfig>> = _providers.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AiGenerationSettings> = _settings.asStateFlow()

    fun getSelectedProviderId(): String {
        val saved = prefs.getString(KEY_SELECTED_PROVIDER, null)
        val list = _providers.value
        if (saved != null && list.any { it.id == saved }) return saved
        return list.firstOrNull { it.isConfigured }?.id ?: AiProvider.OPENAI
    }

    fun getSelectedModelId(providerId: String = getSelectedProviderId()): String {
        val saved = prefs.getString(KEY_SELECTED_MODEL, null)
        val provider = _providers.value.firstOrNull { it.id == providerId }
        if (saved != null && provider != null && provider.models.any { it.id == saved }) return saved
        return provider?.models?.firstOrNull()?.id ?: "gpt-5"
    }

    fun setSelected(providerId: String, modelId: String) {
        prefs.edit()
            .putString(KEY_SELECTED_PROVIDER, providerId)
            .putString(KEY_SELECTED_MODEL, modelId)
            .apply()
    }

    fun getProviderConfig(id: String): ProviderConfig? =
        _providers.value.firstOrNull { it.id == id }

    fun executorFor(protocol: ProviderProtocol): AiProvider = when (protocol) {
        ProviderProtocol.OPENAI_COMPATIBLE -> openAiProvider
        ProviderProtocol.OPENAI_RESPONSES -> openAiResponsesProvider
        ProviderProtocol.ANTHROPIC -> anthropicProvider
        ProviderProtocol.GEMINI -> geminiProvider
        ProviderProtocol.OLLAMA_NATIVE -> ollamaNativeProvider
    }

    fun resolveExecutor(providerId: String, modelId: String? = null): Pair<AiProvider, ProviderConfig>? {
        val cfg = getProviderConfig(providerId) ?: return null
        val overrideProtocol = if (!modelId.isNullOrBlank()) {
            cfg.models.firstOrNull { it.id == modelId }?.protocolOverride
        } else null
        return executorFor(overrideProtocol ?: cfg.protocol) to cfg
    }

    fun updateProvider(updated: ProviderConfig) {
        val list = _providers.value.map { if (it.id == updated.id) updated else it }
        saveProviders(list)
    }

    fun addCustomProvider(
        name: String,
        baseUrl: String,
        apiKey: String,
        protocol: ProviderProtocol,
        initialModelId: String = "",
        requiresApiKey: Boolean = apiKey.isNotBlank()
    ): ProviderConfig {
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        val models = if (initialModelId.isNotBlank()) {
            listOf(
                ProviderModel(
                    id = initialModelId.trim(),
                    label = initialModelId.trim(),
                    providerId = id,
                    thinking = false,
                    nativeTools = true,
                    isCustom = true
                )
            )
        } else {
            emptyList()
        }
        val created = ProviderConfig(
            id = id,
            name = name.trim().ifBlank { "Custom Provider" },
            description = "${protocol.displayName} · ${baseUrl.trim()}",
            protocol = protocol,
            baseUrl = baseUrl.trim(),
            apiKey = apiKey.trim(),
            isBuiltIn = false,
            requiresApiKey = requiresApiKey,
            enabled = true,
            models = models
        )
        saveProviders(_providers.value + created)
        return created
    }

    fun deleteCustomProvider(providerId: String) {
        val target = getProviderConfig(providerId) ?: return
        if (target.isBuiltIn) return
        val remaining = _providers.value.filterNot { it.id == providerId }
        saveProviders(remaining)
    }

    suspend fun fetchModelsForProvider(providerId: String): Result<List<ProviderModel>> {
        val cfg = getProviderConfig(providerId)
            ?: return Result.failure(IllegalArgumentException("Provider not found"))
        val result = executorFor(cfg.protocol).fetchModels(cfg)
        result.onSuccess { fetched ->
            if (fetched.isNotEmpty()) {
                val customKept = cfg.models.filter { it.isCustom }
                val merged = (customKept + fetched).distinctBy { it.id }
                updateProvider(cfg.copy(models = merged))
            }
        }
        return result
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
        val cleanId = modelId.trim()
        if (cleanId.isBlank()) return
        val cfg = getProviderConfig(providerId) ?: return
        val model = ProviderModel(
            id = cleanId,
            label = label.trim().ifBlank { cleanId },
            providerId = providerId,
            thinking = thinking,
            nativeTools = nativeTools,
            context = context.trim(),
            isCustom = true,
            protocolOverride = protocolOverride
        )
        val merged = (listOf(model) + cfg.models.filterNot { it.id == cleanId })
        updateProvider(cfg.copy(models = merged))
    }

    fun removeModel(providerId: String, modelId: String) {
        val cfg = getProviderConfig(providerId) ?: return
        val updated = cfg.models.filterNot { it.id == modelId }
        updateProvider(cfg.copy(models = updated))
    }

    fun updateSettings(newSettings: AiGenerationSettings) {
        _settings.value = newSettings
        val obj = JSONObject()
            .put("temperature", newSettings.temperature.toDouble())
            .put("topP", newSettings.topP.toDouble())
            .put("maxTokens", newSettings.maxTokens)
            .put("reasoningEffort", newSettings.reasoningEffort)
            .put("customSystemPrompt", newSettings.customSystemPrompt)
            .put("attachChartDossier", newSettings.attachChartDossier)
            .put("enableTools", newSettings.enableTools)
            .put("maxAgentSteps", newSettings.maxAgentSteps)
        prefs.edit().putString(KEY_SETTINGS, obj.toString()).apply()
    }

    fun resetSettings() {
        updateSettings(AiGenerationSettings())
    }

    /**
     * Reloads providers and generation settings from SharedPreferences into StateFlows.
     */
    fun reloadFromPreferences() {
        _providers.value = loadProviders()
        _settings.value = loadSettings()
    }

    /**
     * Applies non-secret provider configurations and generation settings restored from a backup.
     * In merge mode, preserves any locally configured API keys and custom headers on existing providers.
     */
    fun applyRestoredConfig(
        restoredProviders: List<ProviderConfig>,
        restoredSettings: AiGenerationSettings?,
        selectedProviderId: String?,
        selectedModelId: String?,
        replace: Boolean
    ) {
        if (restoredProviders.isNotEmpty() || replace) {
            val existingById = _providers.value.associateBy { it.id }
            val restoredById = restoredProviders.associateBy { it.id }
            val defaults = BuiltInProviders.defaults()
            val merged = mutableListOf<ProviderConfig>()

            for (def in defaults) {
                val incoming = restoredById[def.id]
                val local = existingById[def.id]
                when {
                    incoming != null -> {
                        val preservedApiKey = if (!replace && local != null) local.apiKey else ""
                        val preservedHeaders = if (!replace && local != null) {
                            LinkedHashMap<String, String>(local.customHeaders).apply {
                                putAll(incoming.customHeaders)
                            }
                        } else {
                            incoming.customHeaders
                        }
                        merged.add(
                            def.copy(
                                protocol = incoming.protocol,
                                baseUrl = incoming.baseUrl.ifBlank { def.baseUrl },
                                apiKey = preservedApiKey,
                                requiresApiKey = incoming.requiresApiKey,
                                enabled = incoming.enabled,
                                models = incoming.models.ifEmpty { def.models },
                                chatPath = incoming.chatPath,
                                modelsPath = incoming.modelsPath,
                                authHeaderName = incoming.authHeaderName.ifBlank { def.authHeaderName },
                                authHeaderPrefix = incoming.authHeaderPrefix.ifBlank { def.authHeaderPrefix },
                                queryParams = incoming.queryParams.ifEmpty { def.queryParams },
                                extraBodyJson = incoming.extraBodyJson,
                                useStreaming = incoming.useStreaming,
                                sendTools = incoming.sendTools,
                                customHeaders = preservedHeaders
                            )
                        )
                    }
                    !replace && local != null -> merged.add(local)
                    else -> merged.add(def)
                }
            }

            // Custom providers
            val customProviders = LinkedHashMap<String, ProviderConfig>()
            if (!replace) {
                _providers.value.filter { !it.isBuiltIn }.forEach { customProviders[it.id] = it }
            }
            restoredProviders.filter { !it.isBuiltIn }.forEach { incoming ->
                val local = existingById[incoming.id]
                val preservedApiKey = if (!replace && local != null) local.apiKey else ""
                val preservedHeaders = if (!replace && local != null) {
                    LinkedHashMap<String, String>(local.customHeaders).apply {
                        putAll(incoming.customHeaders)
                    }
                } else {
                    incoming.customHeaders
                }
                customProviders[incoming.id] = incoming.copy(
                    apiKey = preservedApiKey,
                    customHeaders = preservedHeaders
                )
            }
            merged.addAll(customProviders.values)
            saveProviders(merged)
        }

        if (restoredSettings != null) {
            updateSettings(restoredSettings)
        } else if (replace) {
            updateSettings(AiGenerationSettings())
        }

        if (!selectedProviderId.isNullOrBlank()) {
            val providerExists = _providers.value.any { it.id == selectedProviderId }
            if (providerExists) {
                val modelId = selectedModelId?.takeIf { it.isNotBlank() }
                    ?: getSelectedModelId(selectedProviderId)
                setSelected(selectedProviderId, modelId)
            }
        } else if (replace) {
            prefs.edit()
                .remove(KEY_SELECTED_PROVIDER)
                .remove(KEY_SELECTED_MODEL)
                .apply()
        }

        reloadFromPreferences()
    }

    private fun saveProviders(list: List<ProviderConfig>) {
        _providers.value = list
        val arr = JSONArray()
        for (p in list) {
            val modelsArr = JSONArray()
            for (m in p.models) {
                modelsArr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("label", m.label)
                        .put("thinking", m.thinking)
                        .put("nativeTools", m.nativeTools)
                        .put("context", m.context)
                        .put("isCustom", m.isCustom)
                        .put("protocolOverride", m.protocolOverride?.id ?: "")
                )
            }
            val headersObj = JSONObject()
            for ((k, v) in p.customHeaders) headersObj.put(k, v)
            val queryObj = JSONObject()
            for ((k, v) in p.queryParams) queryObj.put(k, v)
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("description", p.description)
                    .put("protocol", p.protocol.id)
                    .put("baseUrl", p.baseUrl)
                    .put("apiKey", p.apiKey)
                    .put("isBuiltIn", p.isBuiltIn)
                    .put("requiresApiKey", p.requiresApiKey)
                    .put("enabled", p.enabled)
                    .put("models", modelsArr)
                    .put("customHeaders", headersObj)
                    .put("chatPath", p.chatPath)
                    .put("modelsPath", p.modelsPath)
                    .put("authHeaderName", p.authHeaderName)
                    .put("authHeaderPrefix", p.authHeaderPrefix)
                    .put("queryParams", queryObj)
                    .put("extraBodyJson", p.extraBodyJson)
                    .put("useStreaming", p.useStreaming)
                    .put("sendTools", p.sendTools)
            )
        }
        prefs.edit().putString(KEY_PROVIDERS, arr.toString()).apply()
    }

    private fun loadProviders(): List<ProviderConfig> {
        val defaults = BuiltInProviders.defaults()
        val raw = prefs.getString(KEY_PROVIDERS, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            val savedById = LinkedHashMap<String, ProviderConfig>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                if (id.isBlank()) continue
                val modelsArr = obj.optJSONArray("models") ?: JSONArray()
                val models = mutableListOf<ProviderModel>()
                for (j in 0 until modelsArr.length()) {
                    val mObj = modelsArr.optJSONObject(j) ?: continue
                    val mId = mObj.optString("id", "").trim()
                    if (mId.isBlank()) continue
                    models.add(
                        ProviderModel(
                            id = mId,
                            label = mObj.optString("label", mId),
                            providerId = id,
                            thinking = mObj.optBoolean("thinking", false),
                            nativeTools = mObj.optBoolean("nativeTools", true),
                            context = mObj.optString("context", ""),
                            isCustom = mObj.optBoolean("isCustom", false),
                            protocolOverride = ProviderProtocol.fromIdOrNull(mObj.optString("protocolOverride", ""))
                        )
                    )
                }
                val headersObj = obj.optJSONObject("customHeaders")
                val headers = LinkedHashMap<String, String>()
                if (headersObj != null) {
                    val keys = headersObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        headers[k] = headersObj.optString(k, "")
                    }
                }
                val queryObj = obj.optJSONObject("queryParams")
                val queryParams = LinkedHashMap<String, String>()
                if (queryObj != null) {
                    val qKeys = queryObj.keys()
                    while (qKeys.hasNext()) {
                        val k = qKeys.next()
                        queryParams[k] = queryObj.optString(k, "")
                    }
                }
                savedById[id] = ProviderConfig(
                    id = id,
                    name = obj.optString("name", id),
                    description = obj.optString("description", ""),
                    protocol = ProviderProtocol.fromId(obj.optString("protocol")),
                    baseUrl = obj.optString("baseUrl", ""),
                    apiKey = obj.optString("apiKey", ""),
                    isBuiltIn = obj.optBoolean("isBuiltIn", false),
                    requiresApiKey = obj.optBoolean("requiresApiKey", true),
                    enabled = obj.optBoolean("enabled", true),
                    models = models,
                    customHeaders = headers,
                    chatPath = obj.optString("chatPath", ""),
                    modelsPath = obj.optString("modelsPath", ""),
                    authHeaderName = obj.optString("authHeaderName", ""),
                    authHeaderPrefix = obj.optString("authHeaderPrefix", ""),
                    queryParams = queryParams,
                    extraBodyJson = obj.optString("extraBodyJson", ""),
                    useStreaming = obj.optBoolean("useStreaming", true),
                    sendTools = obj.optBoolean("sendTools", true)
                )
            }
            // Merge defaults (preserving saved keys/URLs/models) + any custom providers
            val merged = mutableListOf<ProviderConfig>()
            for (def in defaults) {
                val saved = savedById.remove(def.id)
                if (saved != null) {
                    merged.add(
                        def.copy(
                            protocol = saved.protocol,
                            baseUrl = saved.baseUrl.ifBlank { def.baseUrl },
                            apiKey = saved.apiKey,
                            requiresApiKey = saved.requiresApiKey,
                            enabled = saved.enabled,
                            models = saved.models.ifEmpty { def.models },
                            chatPath = saved.chatPath,
                            modelsPath = saved.modelsPath,
                            authHeaderName = saved.authHeaderName.ifBlank { def.authHeaderName },
                            authHeaderPrefix = saved.authHeaderPrefix.ifBlank { def.authHeaderPrefix },
                            queryParams = saved.queryParams.ifEmpty { def.queryParams },
                            extraBodyJson = saved.extraBodyJson,
                            useStreaming = saved.useStreaming,
                            sendTools = saved.sendTools,
                            customHeaders = saved.customHeaders
                        )
                    )
                } else {
                    merged.add(def)
                }
            }
            merged.addAll(savedById.values.filter { !it.isBuiltIn })
            merged
        }.getOrElse { defaults }
    }

    private fun loadSettings(): AiGenerationSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AiGenerationSettings()
        return runCatching {
            val obj = JSONObject(raw)
            AiGenerationSettings(
                temperature = obj.optDouble("temperature", 0.7).toFloat().coerceIn(0f, 2f),
                topP = obj.optDouble("topP", 1.0).toFloat().coerceIn(0.05f, 1f),
                maxTokens = obj.optInt("maxTokens", 8192).coerceIn(512, 65536),
                reasoningEffort = obj.optString("reasoningEffort", "medium"),
                customSystemPrompt = obj.optString("customSystemPrompt", ""),
                attachChartDossier = obj.optBoolean("attachChartDossier", true),
                enableTools = obj.optBoolean("enableTools", true),
                maxAgentSteps = obj.optInt("maxAgentSteps", 12).coerceIn(1, 20)
            )
        }.getOrElse { AiGenerationSettings() }
    }

    companion object {
        private const val PREFS_NAME = "ai_provider_store"
        private const val KEY_PROVIDERS = "providers_json"
        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_SELECTED_PROVIDER = "selected_provider"
        private const val KEY_SELECTED_MODEL = "selected_model"
    }
}
