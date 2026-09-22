package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * TryingOpen (tryingopen.com) — free OpenRouter-backed chat, no login.
 * Ported from Neb's tryingopen_proxy: POST /api/open with Vercel AI SDK
 * message envelopes, streaming text/reasoning deltas back.
 */
class TryingOpenProvider : BaseProxyProvider(
    id = AiProvider.TRYINGOPEN,
    name = "TryingOpen",
    isThinkingSupported = true
) {
    companion object {
        private const val API_URL = "https://www.tryingopen.com/api/open"
        const val DEFAULT_MODEL = "qwen/qwen3.8-27b"

        val MODELS = listOf(
            ProviderModel("qwen/qwen3.8-27b", "Qwen3.8 27B", AiProvider.TRYINGOPEN),
            ProviderModel("qwen/qwen3.6-27b", "Qwen3.6 27B", AiProvider.TRYINGOPEN),
            ProviderModel("qwen/qwen3.8-2.4t-a95b", "Qwen3.8 2.4T", AiProvider.TRYINGOPEN),
            ProviderModel("nvidia/nemotron-3.5-lightning", "Nemotron 3.5 Lightning", AiProvider.TRYINGOPEN),
            ProviderModel("z-ai/glm-5.3", "GLM 5.3", AiProvider.TRYINGOPEN),
            ProviderModel("z-ai/glm-5.2", "GLM 5.2", AiProvider.TRYINGOPEN),
            ProviderModel("moonshotai/kimi-k3", "Kimi K3", AiProvider.TRYINGOPEN),
            ProviderModel("minimax/minimax-m3", "MiniMax M3", AiProvider.TRYINGOPEN),
            ProviderModel("deepseek/deepseek-v4-flash-0731", "DeepSeek V4 Flash", AiProvider.TRYINGOPEN),
            ProviderModel("deepseek/deepseek-v4-pro-0813", "DeepSeek V4 Pro", AiProvider.TRYINGOPEN),
            ProviderModel("google/gemma-4-31b-it", "Gemma 4 31B", AiProvider.TRYINGOPEN),
            ProviderModel("google/gemma-4-26b-a4b-it", "Gemma 4 26B", AiProvider.TRYINGOPEN),
            ProviderModel("mistralai/mistral-small-2603", "Mistral Small 4", AiProvider.TRYINGOPEN),
            ProviderModel("meta/muse-glimmer-30b", "Muse Glimmer 30B", AiProvider.TRYINGOPEN),
            ProviderModel("thinkingmachines/inkling-small", "Inkling Small", AiProvider.TRYINGOPEN),
            ProviderModel("thinkingmachines/inkling", "Inkling", AiProvider.TRYINGOPEN)
        )

        private val KNOWN_IDS = MODELS.map { it.id }.toSet()
    }

    override suspend fun getModels(): List<ProviderModel> = MODELS

    private fun resolveModel(model: String): String {
        val m = model.trim()
        if (m.isEmpty() || m !in KNOWN_IDS) {
            val lower = m.lowercase()
            KNOWN_IDS.firstOrNull { lower in it.lowercase() || it.lowercase().endsWith(lower) }
                ?.let { return it }
            return DEFAULT_MODEL
        }
        return m
    }

    override suspend fun streamProxy(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?
    ): Flow<StreamEvent> = flow {
        val resolved = resolveModel(model)
        val (system, turns) = splitMessages(messages)
        if (turns.none { it.first == "user" }) {
            emit(StreamEvent(type = "error", error = "TryingOpen: no user content to send"))
            return@flow
        }
        val apiMessages = JSONArray()
        var firstUser = true
        for ((role, content) in turns) {
            val text = if (role == "user" && firstUser && system.isNotBlank()) {
                "$system\n\n$content"
            } else content
            firstUser = firstUser && role != "user"
            apiMessages.put(JSONObject().apply {
                put("id", UUID.randomUUID().toString().take(8))
                put("role", role)
                put("parts", JSONArray().put(JSONObject().put("type", "text").put("text", text)))
            })
        }
        val body = JSONObject().apply {
            put("id", UUID.randomUUID().toString().replace("-", "").take(16))
            put("trigger", "submit-message")
            put("model", resolved)
            put("effort", "balanced")
            put("messages", apiMessages)
        }
        val headers = mapOf(
            "Origin" to "https://www.tryingopen.com",
            "Referer" to "https://www.tryingopen.com/"
        )
        var attempt = 0
        var sawContent = false
        while (attempt < 2 && !sawContent) {
            attempt++
            try {
                val connection = ProxyHttp.postJson(API_URL, body, headers)
                try {
                    ProxyHttp.readLines(connection) { line ->
                        val trimmed = line.trim()
                        if (!trimmed.startsWith("data:")) return@readLines true
                        val parsed = ProxyHttp.vercelDelta(trimmed.removePrefix("data:").trim())
                            ?: return@readLines true
                        sawContent = true
                        val (kind, text) = parsed
                        emit(if (kind == "thinking") StreamEvent(type = "thinking", text = text)
                        else StreamEvent(type = "content", text = text))
                        true
                    }
                } catch (e: Exception) {
                    if (!sawContent && attempt >= 2) {
                        emit(StreamEvent(type = "error", error = "TryingOpen: ${e.message}"))
                        return@flow
                    }
                }
            } catch (e: Exception) {
                if (attempt >= 2) {
                    emit(StreamEvent(type = "error", error = "TryingOpen network error: ${e.message}"))
                    return@flow
                }
                kotlinx.coroutines.delay(1500L * attempt)
            }
        }
        if (!sawContent) {
            emit(StreamEvent(type = "error", error = "TryingOpen returned no content"))
            return@flow
        }
        emit(StreamEvent(type = "finish", finishReason = "stop"))
    }.flowOn(Dispatchers.IO)
}
