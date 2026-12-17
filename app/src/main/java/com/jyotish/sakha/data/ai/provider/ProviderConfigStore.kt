package com.jyotish.sakha.data.ai.provider

import android.content.Context
import android.content.SharedPreferences
import com.jyotish.sakha.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
class ProviderConfigStore internal constructor(
    private val prefs: SharedPreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ) : this(
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        ioDispatcher = ioDispatcher
    )

    private val persistenceScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val writeLock = Any()
    private val prefsWriteLock = Any()

    private var providersWriteJob: Job? = null
    private var fetchedModelsWriteJob: Job? = null
    private var settingsWriteJob: Job? = null

    private var pendingProvidersSnapshot: List<ProviderConfig>? = null
    private var pendingFetchedModelsSnapshot: List<ProviderConfig>? = null
    private var pendingSettingsSnapshot: AiGenerationSettings? = null

    private var providersVersion = 0L
    private var lastPersistedProvidersVersion = 0L
    private var fetchedModelsVersion = 0L
    private var lastPersistedFetchedModelsVersion = 0L
    private var settingsVersion = 0L
    private var lastPersistedSettingsVersion = 0L

    private val openAiProvider = OpenAiCompatibleProvider()
    private val openAiResponsesProvider = OpenAiResponsesProvider()
    private val anthropicProvider = AnthropicProvider()
    private val geminiProvider = GeminiProvider()
    private val ollamaNativeProvider = OllamaNativeProvider()

    internal var executorOverride: ((ProviderProtocol) -> AiProvider)? = null

    private var needsLegacyFetchedModelsMigration = false

    private val _providers = MutableStateFlow<List<ProviderConfig>>(loadProviders())
    val providers: StateFlow<List<ProviderConfig>> = _providers.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AiGenerationSettings> = _settings.asStateFlow()

    init {
        if (needsLegacyFetchedModelsMigration) {
            scheduleFetchedModelsWrite(_providers.value)
        }
    }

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

    fun executorFor(protocol: ProviderProtocol): AiProvider {
        executorOverride?.let { return it(protocol) }
        return when (protocol) {
            ProviderProtocol.OPENAI_COMPATIBLE -> openAiProvider
            ProviderProtocol.OPENAI_RESPONSES -> openAiResponsesProvider
            ProviderProtocol.ANTHROPIC -> anthropicProvider
            ProviderProtocol.GEMINI -> geminiProvider
            ProviderProtocol.OLLAMA_NATIVE -> ollamaNativeProvider
        }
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
        _providers.value = list
        scheduleProvidersWrite(list)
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
        val list = _providers.value + created
        _providers.value = list
        scheduleProvidersWrite(list)
        return created
    }

    fun deleteCustomProvider(providerId: String) {
        val target = getProviderConfig(providerId) ?: return
        if (target.isBuiltIn) return
        val remaining = _providers.value.filterNot { it.id == providerId }
        _providers.value = remaining
        scheduleProvidersWrite(remaining)
        if (target.models.any { !it.isCustom } || prefs.contains(KEY_FETCHED_MODELS)) {
            scheduleFetchedModelsWrite(remaining)
        }
    }

    suspend fun fetchModelsForProvider(providerId: String): Result<List<ProviderModel>> {
        val cfg = getProviderConfig(providerId)
            ?: return Result.failure(IllegalArgumentException("Provider not found"))
        val result = executorFor(cfg.protocol).fetchModels(cfg)
        result.onSuccess { fetched ->
            if (fetched.isNotEmpty()) {
                val latestCfg = getProviderConfig(providerId) ?: cfg
                val customKept = latestCfg.models.filter { it.isCustom }
                val merged = (customKept + fetched).distinctBy { it.id }
                val list = _providers.value.map {
                    if (it.id == providerId) latestCfg.copy(models = merged) else it
                }
                _providers.value = list
                scheduleFetchedModelsWrite(list)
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
        val removed = cfg.models.firstOrNull { it.id == modelId } ?: return
        val updated = cfg.models.filterNot { it.id == modelId }
        val list = _providers.value.map { if (it.id == providerId) cfg.copy(models = updated) else it }
        _providers.value = list
        if (removed.isCustom) {
            scheduleProvidersWrite(list)
        } else {
            scheduleFetchedModelsWrite(list)
        }
    }

    fun updateSettings(newSettings: AiGenerationSettings) {
        _settings.value = newSettings
        scheduleSettingsWrite(newSettings)
    }

    fun resetSettings() {
        updateSettings(AiGenerationSettings())
    }

    /**
     * Cancels any pending debounce timers and immediately persists the latest
     * snapshots on [ioDispatcher]. Call from lifecycle/ViewModel teardown so
     * edits made within the debounce window are never lost.
     */
    fun flushPendingWrites(): Job {
        val providersToFlush: Pair<List<ProviderConfig>, Long>?
        val fetchedToFlush: Pair<List<ProviderConfig>, Long>?
        val settingsToFlush: Pair<AiGenerationSettings, Long>?

        synchronized(writeLock) {
            providersWriteJob?.cancel()
            providersWriteJob = null
            providersToFlush = pendingProvidersSnapshot?.let { it to providersVersion }
            pendingProvidersSnapshot = null

            fetchedModelsWriteJob?.cancel()
            fetchedModelsWriteJob = null
            fetchedToFlush = pendingFetchedModelsSnapshot?.let { it to fetchedModelsVersion }
            pendingFetchedModelsSnapshot = null

            settingsWriteJob?.cancel()
            settingsWriteJob = null
            settingsToFlush = pendingSettingsSnapshot?.let { it to settingsVersion }
            pendingSettingsSnapshot = null
        }

        if (providersToFlush == null && fetchedToFlush == null && settingsToFlush == null) {
            return Job().apply { complete() }
        }

        return persistenceScope.launch {
            providersToFlush?.let { (list, ver) -> persistProvidersIfLatest(list, ver) }
            fetchedToFlush?.let { (list, ver) -> persistFetchedModelsIfLatest(list, ver) }
            settingsToFlush?.let { (settings, ver) -> persistSettingsIfLatest(settings, ver) }
        }
    }

    private fun scheduleProvidersWrite(list: List<ProviderConfig>) {
        synchronized(writeLock) {
            pendingProvidersSnapshot = list
            providersVersion++
            providersWriteJob?.cancel()
            providersWriteJob = persistenceScope.launch {
                delay(debounceMs)
                val pair = synchronized(writeLock) {
                    val snapshot = pendingProvidersSnapshot ?: return@synchronized null
                    pendingProvidersSnapshot = null
                    snapshot to providersVersion
                } ?: return@launch
                persistProvidersIfLatest(pair.first, pair.second)
            }
        }
    }

    private fun scheduleFetchedModelsWrite(list: List<ProviderConfig>) {
        synchronized(writeLock) {
            pendingFetchedModelsSnapshot = list
            fetchedModelsVersion++
            fetchedModelsWriteJob?.cancel()
            fetchedModelsWriteJob = persistenceScope.launch {
                delay(debounceMs)
                val pair = synchronized(writeLock) {
                    val snapshot = pendingFetchedModelsSnapshot ?: return@synchronized null
                    pendingFetchedModelsSnapshot = null
                    snapshot to fetchedModelsVersion
                } ?: return@launch
                persistFetchedModelsIfLatest(pair.first, pair.second)
            }
        }
    }

    private fun scheduleSettingsWrite(newSettings: AiGenerationSettings) {
        synchronized(writeLock) {
            pendingSettingsSnapshot = newSettings
            settingsVersion++
            settingsWriteJob?.cancel()
            settingsWriteJob = persistenceScope.launch {
                delay(debounceMs)
                val pair = synchronized(writeLock) {
                    val snapshot = pendingSettingsSnapshot ?: return@synchronized null
                    pendingSettingsSnapshot = null
                    snapshot to settingsVersion
                } ?: return@launch
                persistSettingsIfLatest(pair.first, pair.second)
            }
        }
    }

    private fun persistProvidersIfLatest(list: List<ProviderConfig>, version: Long) {
        val serialized = serializeProviders(list)
        synchronized(prefsWriteLock) {
            if (version < lastPersistedProvidersVersion) return
            prefs.edit().putString(KEY_PROVIDERS, serialized).apply()
            lastPersistedProvidersVersion = version
        }
    }

    private fun persistFetchedModelsIfLatest(list: List<ProviderConfig>, version: Long) {
        val serialized = serializeFetchedModels(list)
        synchronized(prefsWriteLock) {
            if (version < lastPersistedFetchedModelsVersion) return
            prefs.edit().putString(KEY_FETCHED_MODELS, serialized).apply()
            lastPersistedFetchedModelsVersion = version
        }
    }

    private fun persistSettingsIfLatest(newSettings: AiGenerationSettings, version: Long) {
        val serialized = serializeSettings(newSettings)
        synchronized(prefsWriteLock) {
            if (version < lastPersistedSettingsVersion) return
            prefs.edit().putString(KEY_SETTINGS, serialized).apply()
            lastPersistedSettingsVersion = version
        }
    }

    private fun serializeModel(m: ProviderModel): JSONObject =
        JSONObject()
            .put("id", m.id)
            .put("label", m.label)
            .put("thinking", m.thinking)
            .put("nativeTools", m.nativeTools)
            .put("context", m.context)
            .put("isCustom", m.isCustom)
            .put("protocolOverride", m.protocolOverride?.id ?: "")

    private fun serializeProviders(list: List<ProviderConfig>): String {
        val arr = JSONArray()
        for (p in list) {
            val modelsArr = JSONArray()
            for (m in p.models) {
                if (m.isCustom) {
                    modelsArr.put(serializeModel(m))
                }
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
        return arr.toString()
    }

    private fun serializeFetchedModels(list: List<ProviderConfig>): String {
        val root = JSONObject()
        for (p in list) {
            val fetchedArr = JSONArray()
            for (m in p.models) {
                if (!m.isCustom) {
                    fetchedArr.put(serializeModel(m))
                }
            }
            root.put(p.id, fetchedArr)
        }
        return root.toString()
    }

    private fun serializeSettings(newSettings: AiGenerationSettings): String =
        JSONObject()
            .put("temperature", newSettings.temperature.toDouble())
            .put("topP", newSettings.topP.toDouble())
            .put("maxTokens", newSettings.maxTokens)
            .put("reasoningEffort", newSettings.reasoningEffort)
            .put("customSystemPrompt", newSettings.customSystemPrompt)
            .put("attachChartDossier", newSettings.attachChartDossier)
            .put("enableTools", newSettings.enableTools)
            .put("maxAgentSteps", newSettings.maxAgentSteps)
            .toString()

    private fun parseModelsArray(modelsArr: JSONArray?, providerId: String): List<ProviderModel> {
        if (modelsArr == null) return emptyList()
        val models = mutableListOf<ProviderModel>()
        for (j in 0 until modelsArr.length()) {
            val mObj = modelsArr.optJSONObject(j) ?: continue
            val mId = mObj.optString("id", "").trim()
            if (mId.isBlank()) continue
            models.add(
                ProviderModel(
                    id = mId,
                    label = mObj.optString("label", mId),
                    providerId = providerId,
                    thinking = mObj.optBoolean("thinking", false),
                    nativeTools = mObj.optBoolean("nativeTools", true),
                    context = mObj.optString("context", ""),
                    isCustom = mObj.optBoolean("isCustom", false),
                    protocolOverride = ProviderProtocol.fromIdOrNull(mObj.optString("protocolOverride", ""))
                )
            )
        }
        return models
    }

    private fun loadFetchedModelsByProvider(): Map<String, List<ProviderModel>>? {
        val raw = prefs.getString(KEY_FETCHED_MODELS, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, List<ProviderModel>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val providerId = keys.next()
                result[providerId] = parseModelsArray(root.optJSONArray(providerId), providerId)
            }
            result
        }.getOrNull()
    }

    private fun loadProviders(): List<ProviderConfig> {
        val defaults = BuiltInProviders.defaults()
        val fetchedByProvider = loadFetchedModelsByProvider()
        val raw = prefs.getString(KEY_PROVIDERS, null)
        if (raw == null) {
            if (fetchedByProvider == null) return defaults
            return defaults.map { def ->
                val fetched = fetchedByProvider[def.id]
                if (!fetched.isNullOrEmpty()) def.copy(models = fetched) else def
            }
        }
        return runCatching {
            val arr = JSONArray(raw)
            val savedById = LinkedHashMap<String, ProviderConfig>()
            var hasLegacyInlineFetched = false
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                if (id.isBlank()) continue
                val inlineModels = parseModelsArray(obj.optJSONArray("models"), id)
                val customModels = inlineModels.filter { it.isCustom }
                val legacyInlineFetched = inlineModels.filter { !it.isCustom }
                if (legacyInlineFetched.isNotEmpty() && fetchedByProvider == null) {
                    hasLegacyInlineFetched = true
                }
                val fetchedForProvider = fetchedByProvider?.get(id)
                val nonCustomModels = when {
                    fetchedForProvider != null -> fetchedForProvider
                    legacyInlineFetched.isNotEmpty() -> legacyInlineFetched
                    else -> emptyList()
                }
                val combinedModels = (customModels + nonCustomModels).distinctBy { it.id }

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
                    models = combinedModels,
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
            if (hasLegacyInlineFetched) {
                needsLegacyFetchedModelsMigration = true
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
                    val fetched = fetchedByProvider?.get(def.id)
                    merged.add(if (!fetched.isNullOrEmpty()) def.copy(models = fetched) else def)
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
        internal const val PREFS_NAME = "ai_provider_store"
        internal const val KEY_PROVIDERS = "providers_json"
        internal const val KEY_FETCHED_MODELS = "fetched_models_json"
        internal const val KEY_SETTINGS = "settings_json"
        internal const val KEY_SELECTED_PROVIDER = "selected_provider"
        internal const val KEY_SELECTED_MODEL = "selected_model"
        internal const val DEFAULT_DEBOUNCE_MS = 300L
    }
}
