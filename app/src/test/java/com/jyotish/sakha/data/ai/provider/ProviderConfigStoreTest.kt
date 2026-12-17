package com.jyotish.sakha.data.ai.provider

import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderConfigStoreTest {

    @Test
    fun rapidProviderUpdates_areImmediateInMemoryAndDebouncedToSingleWrite() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySharedPreferences()
        val store = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)

        val baseOpenAi = store.getProviderConfig(AiProvider.OPENAI)!!
        val typedKey = "sk-proj-1234567890abcdef"
        for (i in 1..typedKey.length) {
            val partial = typedKey.substring(0, i)
            store.updateProvider(baseOpenAi.copy(apiKey = partial))
            // In-memory state updates immediately on every keystroke.
            assertEquals(partial, store.getProviderConfig(AiProvider.OPENAI)?.apiKey)
            advanceTimeBy(25L)
        }

        // Still within debounce window after the last keystroke -> no prefs write yet.
        advanceTimeBy(200L)
        runCurrent()
        assertEquals(0, prefs.writeCountFor(ProviderConfigStore.KEY_PROVIDERS))
        assertEquals(0, prefs.writeCountFor(ProviderConfigStore.KEY_FETCHED_MODELS))

        // After 300ms quiet period -> exactly one conflated write.
        advanceTimeBy(150L)
        runCurrent()
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_PROVIDERS))
        assertEquals(0, prefs.writeCountFor(ProviderConfigStore.KEY_FETCHED_MODELS))

        // Reloading from prefs restores the final API key.
        val reloaded = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)
        assertEquals(typedKey, reloaded.getProviderConfig(AiProvider.OPENAI)?.apiKey)
    }

    @Test
    fun rapidSettingsUpdates_areImmediateInMemoryAndDebouncedToSingleWrite() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySharedPreferences()
        val store = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)

        val prompt = "Reply concisely in Nepali"
        for (i in 1..prompt.length) {
            val partial = prompt.substring(0, i)
            store.updateSettings(store.settings.value.copy(customSystemPrompt = partial, temperature = 0.4f))
            assertEquals(partial, store.settings.value.customSystemPrompt)
            advanceTimeBy(20L)
        }

        advanceTimeBy(250L)
        runCurrent()
        assertEquals(0, prefs.writeCountFor(ProviderConfigStore.KEY_SETTINGS))

        advanceTimeBy(100L)
        runCurrent()
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_SETTINGS))

        val reloaded = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)
        assertEquals(prompt, reloaded.settings.value.customSystemPrompt)
        assertEquals(0.4f, reloaded.settings.value.temperature, 0.001f)
    }

    @Test
    fun flushPendingWrites_persistsImmediatelyAndCancelsDuplicateDebouncedWrite() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySharedPreferences()
        val store = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)

        val openAi = store.getProviderConfig(AiProvider.OPENAI)!!
        store.updateProvider(openAi.copy(apiKey = "sk-flush-test"))
        store.updateSettings(store.settings.value.copy(temperature = 1.25f, maxAgentSteps = 16))

        // Nothing persisted yet before debounce or flush.
        runCurrent()
        assertEquals(0, prefs.writeCountFor(ProviderConfigStore.KEY_PROVIDERS))
        assertEquals(0, prefs.writeCountFor(ProviderConfigStore.KEY_SETTINGS))

        // Flush cancels pending timers and writes immediately.
        store.flushPendingWrites()
        runCurrent()
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_PROVIDERS))
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_SETTINGS))

        // Advancing past the original debounce window must NOT trigger a duplicate write.
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_PROVIDERS))
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_SETTINGS))

        val reloaded = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)
        assertEquals("sk-flush-test", reloaded.getProviderConfig(AiProvider.OPENAI)?.apiKey)
        assertEquals(1.25f, reloaded.settings.value.temperature, 0.001f)
        assertEquals(16, reloaded.settings.value.maxAgentSteps)
    }

    @Test
    fun fetchedModelsStoredSeparately_andSkippedOnCredentialEdits() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySharedPreferences()
        val store = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)

        val fetchedCatalog = buildFetchedModels(AiProvider.OPENROUTER, count = 400)
        store.executorOverride = { FakeAiProvider(fetchedCatalog) }

        val fetchResult = store.fetchModelsForProvider(AiProvider.OPENROUTER)
        assertTrue(fetchResult.isSuccess)
        assertEquals(400, store.getProviderConfig(AiProvider.OPENROUTER)?.models?.size)

        store.flushPendingWrites()
        runCurrent()

        // Fetched models written to KEY_FETCHED_MODELS; KEY_PROVIDERS untouched by fetch.
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_FETCHED_MODELS))
        assertEquals(0, prefs.writeCountFor(ProviderConfigStore.KEY_PROVIDERS))

        // Add a custom model and edit API key -> only KEY_PROVIDERS is written, NOT KEY_FETCHED_MODELS.
        store.addCustomModel(AiProvider.OPENROUTER, "my-custom-model", "My Custom Model")
        val updated = store.getProviderConfig(AiProvider.OPENROUTER)!!.copy(apiKey = "sk-or-test")
        store.updateProvider(updated)
        store.flushPendingWrites()
        runCurrent()

        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_PROVIDERS))
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_FETCHED_MODELS))

        // Verify KEY_PROVIDERS only contains custom models (no non-custom fetched models).
        val providersJson = JSONArray(prefs.getString(ProviderConfigStore.KEY_PROVIDERS, "[]"))
        var openRouterInlineModels = -1
        for (i in 0 until providersJson.length()) {
            val obj = providersJson.getJSONObject(i)
            if (obj.getString("id") == AiProvider.OPENROUTER) {
                openRouterInlineModels = obj.getJSONArray("models").length()
            }
        }
        assertEquals(1, openRouterInlineModels)

        // Removing a fetched model updates KEY_FETCHED_MODELS without rewriting KEY_PROVIDERS.
        store.removeModel(AiProvider.OPENROUTER, "openrouter/model-000")
        store.flushPendingWrites()
        runCurrent()
        assertEquals(1, prefs.writeCountFor(ProviderConfigStore.KEY_PROVIDERS))
        assertEquals(2, prefs.writeCountFor(ProviderConfigStore.KEY_FETCHED_MODELS))

        // Reloading restores API key, custom model, and 399 remaining fetched models.
        val reloaded = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)
        val reloadedOr = reloaded.getProviderConfig(AiProvider.OPENROUTER)!!
        assertEquals("sk-or-test", reloadedOr.apiKey)
        assertEquals(400, reloadedOr.models.size) // 1 custom + 399 fetched
        assertTrue(reloadedOr.models.any { it.id == "my-custom-model" && it.isCustom })
        assertFalse(reloadedOr.models.any { it.id == "openrouter/model-000" })
    }

    @Test
    fun legacyKeyProvidersMigration_preservesInlineFetchedModelsCustomModelsAndApiKeys() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySharedPreferences()

        // Seed legacy format: fetched models + custom model stored inline in KEY_PROVIDERS,
        // with KEY_FETCHED_MODELS absent.
        val legacyModels = JSONArray()
        legacyModels.put(
            JSONObject()
                .put("id", "custom-jyotish-v1")
                .put("label", "Custom Jyotish")
                .put("thinking", true)
                .put("nativeTools", true)
                .put("context", "128K")
                .put("isCustom", true)
                .put("protocolOverride", "")
        )
        for (i in 0 until 25) {
            legacyModels.put(
                JSONObject()
                    .put("id", "legacy/model-$i")
                    .put("label", "Legacy Model $i")
                    .put("thinking", false)
                    .put("nativeTools", true)
                    .put("context", "64K")
                    .put("isCustom", false)
                    .put("protocolOverride", "")
            )
        }
        val legacyProviders = JSONArray().put(
            JSONObject()
                .put("id", AiProvider.OPENROUTER)
                .put("name", "OpenRouter")
                .put("description", "Legacy OpenRouter")
                .put("protocol", ProviderProtocol.OPENAI_COMPATIBLE.id)
                .put("baseUrl", "https://openrouter.ai/api/v1")
                .put("apiKey", "sk-legacy-key")
                .put("isBuiltIn", true)
                .put("requiresApiKey", true)
                .put("enabled", true)
                .put("models", legacyModels)
        )
        prefs.seedRaw(ProviderConfigStore.KEY_PROVIDERS, legacyProviders.toString())
        assertNull(prefs.getString(ProviderConfigStore.KEY_FETCHED_MODELS, null))

        // First load after upgrade must read all legacy inline models and schedule migration.
        val store = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)
        val openRouter = store.getProviderConfig(AiProvider.OPENROUTER)!!
        assertEquals("sk-legacy-key", openRouter.apiKey)
        assertEquals(26, openRouter.models.size)
        assertTrue(openRouter.models.any { it.id == "custom-jyotish-v1" && it.isCustom })
        assertTrue(openRouter.models.any { it.id == "legacy/model-24" && !it.isCustom })

        // User edits an unrelated provider's API key and flushes -> legacy fetched models must NOT be lost.
        val openAi = store.getProviderConfig(AiProvider.OPENAI)!!
        store.updateProvider(openAi.copy(apiKey = "sk-new-openai"))
        store.flushPendingWrites()
        runCurrent()

        assertNotNull(prefs.getString(ProviderConfigStore.KEY_FETCHED_MODELS, null))

        // Reloading on next app launch retains OpenRouter's API key, custom model, and all 25 fetched models.
        val reloaded = ProviderConfigStore(prefs = prefs, ioDispatcher = dispatcher, debounceMs = 300L)
        val reloadedOr = reloaded.getProviderConfig(AiProvider.OPENROUTER)!!
        assertEquals("sk-legacy-key", reloadedOr.apiKey)
        assertEquals(26, reloadedOr.models.size)
        assertTrue(reloadedOr.models.any { it.id == "custom-jyotish-v1" && it.isCustom })
        assertTrue(reloadedOr.models.any { it.id == "legacy/model-24" && !it.isCustom })
        assertEquals("sk-new-openai", reloaded.getProviderConfig(AiProvider.OPENAI)?.apiKey)
    }

    @Test
    fun benchmark_updateProviderWith400FetchedModels_isSubMillisecondOnCallerThread() {
        val fetchedCatalog = buildFetchedModels(AiProvider.OPENROUTER, count = 400)
        val seededProviders = BuiltInProviders.defaults().map {
            if (it.id == AiProvider.OPENROUTER) it.copy(models = fetchedCatalog) else it
        }

        // Baseline: synchronous full JSON serialization + SharedPreferences.apply() on caller thread.
        val baselinePrefs = InMemorySharedPreferences()
        // Warmup JVM JIT
        repeat(10) { i ->
            val updated = seededProviders.map {
                if (it.id == AiProvider.OPENROUTER) it.copy(apiKey = "sk-warm-$i") else it
            }
            serializeAllProvidersLegacy(updated, baselinePrefs)
        }
        val iterations = 50
        val baselineDurationsNs = LongArray(iterations)
        var baselinePayloadBytes = 0
        for (i in 0 until iterations) {
            val updated = seededProviders.map {
                if (it.id == AiProvider.OPENROUTER) it.copy(apiKey = "sk-baseline-key-$i") else it
            }
            val start = System.nanoTime()
            baselinePayloadBytes = serializeAllProvidersLegacy(updated, baselinePrefs)
            baselineDurationsNs[i] = System.nanoTime() - start
        }

        // Optimized: ProviderConfigStore with debounced Dispatchers.IO persistence & separated fetched models.
        val optimizedPrefs = InMemorySharedPreferences()
        val store = ProviderConfigStore(
            prefs = optimizedPrefs,
            ioDispatcher = Dispatchers.IO,
            debounceMs = 300L
        )
        // Seed 400 fetched models into store via fake provider
        store.executorOverride = { FakeAiProvider(fetchedCatalog) }
        kotlinx.coroutines.runBlocking {
            store.fetchModelsForProvider(AiProvider.OPENROUTER)
            store.flushPendingWrites().join()
        }

        val openRouterBase = store.getProviderConfig(AiProvider.OPENROUTER)!!
        // Warmup
        repeat(10) { i ->
            store.updateProvider(openRouterBase.copy(apiKey = "sk-warm-$i"))
        }
        val optimizedDurationsNs = LongArray(iterations)
        for (i in 0 until iterations) {
            val next = openRouterBase.copy(apiKey = "sk-optimized-key-$i")
            val start = System.nanoTime()
            store.updateProvider(next)
            optimizedDurationsNs[i] = System.nanoTime() - start
        }
        kotlinx.coroutines.runBlocking {
            store.flushPendingWrites().join()
        }
        val optimizedPayloadBytes = optimizedPrefs.getString(ProviderConfigStore.KEY_PROVIDERS, "")?.length ?: 0

        val baselineMeanMs = baselineDurationsNs.average() / 1_000_000.0
        val optimizedMeanMs = optimizedDurationsNs.average() / 1_000_000.0
        val sortedOpt = optimizedDurationsNs.sortedArray()
        val optimizedP95Ms = sortedOpt[(iterations * 0.95).toInt().coerceAtMost(iterations - 1)] / 1_000_000.0

        println(
            "ProviderConfigStore benchmark (400 fetched models, $iterations calls):\n" +
                "  Baseline synchronous mean: ${"%.3f".format(baselineMeanMs)} ms/call, KEY_PROVIDERS size=$baselinePayloadBytes bytes\n" +
                "  Optimized debounced IO mean: ${"%.4f".format(optimizedMeanMs)} ms/call (p95=${"%.4f".format(optimizedP95Ms)} ms), KEY_PROVIDERS size=$optimizedPayloadBytes bytes"
        )

        assertTrue(
            "Expected optimized caller-thread updateProvider mean < 1.0 ms, was ${"%.4f".format(optimizedMeanMs)} ms",
            optimizedMeanMs < 1.0
        )
        assertTrue(
            "Expected KEY_PROVIDERS payload ($optimizedPayloadBytes B) to be much smaller than legacy ($baselinePayloadBytes B)",
            optimizedPayloadBytes * 10 < baselinePayloadBytes
        )
    }

    private fun buildFetchedModels(providerId: String, count: Int): List<ProviderModel> =
        (0 until count).map { idx ->
            ProviderModel(
                id = "$providerId/model-${"%03d".format(idx)}",
                label = "Frontier Chat Model #$idx (Extended Context)",
                providerId = providerId,
                thinking = idx % 3 == 0,
                nativeTools = true,
                context = if (idx % 2 == 0) "200K" else "128K",
                isCustom = false
            )
        }

    private fun serializeAllProvidersLegacy(
        list: List<ProviderConfig>,
        prefs: SharedPreferences
    ): Int {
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
        val payload = arr.toString()
        prefs.edit().putString(ProviderConfigStore.KEY_PROVIDERS, payload).apply()
        return payload.length
    }

    private class FakeAiProvider(
        private val modelsToReturn: List<ProviderModel>
    ) : AiProvider {
        override val protocol: ProviderProtocol = ProviderProtocol.OPENAI_COMPATIBLE
        override suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>> =
            Result.success(modelsToReturn)

        override fun chatStream(
            messages: List<AiMessage>,
            model: String,
            config: ProviderConfig,
            settings: AiGenerationSettings,
            tools: List<ToolDefinition>?
        ): Flow<StreamEvent> = emptyFlow()
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val store = ConcurrentHashMap<String, Any>()
        private val writesPerKey = ConcurrentHashMap<String, AtomicInteger>()

        fun seedRaw(key: String, value: String) {
            store[key] = value
        }

        fun writeCountFor(key: String): Int = writesPerKey[key]?.get() ?: 0

        override fun getAll(): MutableMap<String, *> = HashMap(store)
        override fun getString(key: String?, defValue: String?): String? =
            (store[key] as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (store[key] as? Set<String>)?.toMutableSet() ?: defValues

        override fun getInt(key: String?, defValue: Int): Int = (store[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (store[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (store[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (store[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = key != null && store.containsKey(key)
        override fun edit(): SharedPreferences.Editor = InMemoryEditor()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        private inner class InMemoryEditor : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }

            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
                if (key != null) pending[key] = values?.toSet()
                return this
            }

            override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }

            override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }

            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }

            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }

            override fun remove(key: String?): SharedPreferences.Editor {
                if (key != null) pending[key] = null
                return this
            }

            override fun clear(): SharedPreferences.Editor {
                clearAll = true
                return this
            }

            override fun commit(): Boolean {
                apply()
                return true
            }

            override fun apply() {
                if (clearAll) store.clear()
                for ((k, v) in pending) {
                    if (v == null) {
                        store.remove(k)
                    } else {
                        store[k] = v
                    }
                    writesPerKey.computeIfAbsent(k) { AtomicInteger(0) }.incrementAndGet()
                }
            }
        }
    }
}
