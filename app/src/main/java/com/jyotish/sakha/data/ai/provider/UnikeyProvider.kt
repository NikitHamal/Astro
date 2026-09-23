package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONObject
import java.util.UUID

/**
 * Unikey (getunikey.ai) — anonymous trial chat, OpenAI-style SSE.
 * Every call mints a fresh random fingerprint, which renews the trial quota.
 * Ported from Neb's unikey_proxy.
 */
class UnikeyProvider : BaseProxyProvider(
    id = AiProvider.UNIKEY,
    name = "Unikey",
    isThinkingSupported = true
) {
    companion object {
        private const val CHAT_URL = "https://www.getunikey.ai/api/anonymous/chat/completions"
        const val DEFAULT_MODEL = "gpt-5.5"

        val MODELS = listOf(
            ProviderModel("gpt-5.5", "GPT 5.5 (Unikey)", AiProvider.UNIKEY),
            ProviderModel("google/gemini-3.5-flash", "Gemini 3.5 Flash (Unikey)", AiProvider.UNIKEY),
            ProviderModel("google/gemini-3.1-pro-preview", "Gemini 3.1 Pro Preview (Unikey)", AiProvider.UNIKEY),
            ProviderModel("x-ai/grok-4.3", "Grok 4.3 (Unikey)", AiProvider.UNIKEY),
            ProviderModel("deepseek/deepseek-v4-pro", "DeepSeek V4 Pro (Unikey)", AiProvider.UNIKEY),
            ProviderModel("deepseek/deepseek-v4-flash", "DeepSeek V4 Flash (Unikey)", AiProvider.UNIKEY),
            ProviderModel("z-ai/glm-5.2", "GLM 5.2 (Unikey)", AiProvider.UNIKEY),
            ProviderModel("minimax/minimax-m3", "MiniMax M3 (Unikey)", AiProvider.UNIKEY),
            ProviderModel("moonshotai/kimi-k2.7-code", "Kimi K2.7 Code (Unikey)", AiProvider.UNIKEY),
            ProviderModel("moonshotai/kimi-k3", "Kimi K3 (Unikey)", AiProvider.UNIKEY),
            ProviderModel("claude-opus-4-7", "Claude Opus 4.7 (Unikey)", AiProvider.UNIKEY),
            ProviderModel("claude-opus-4-8", "Claude Opus 4.8 (Unikey)", AiProvider.UNIKEY)
        )

        private val KNOWN_IDS = MODELS.map { it.id }.toSet()
    }

    override suspend fun getModels(): List<ProviderModel> = MODELS

    override suspend fun streamProxy(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?
    ): Flow<StreamEvent> = flow {
        val resolved = when {
            model.isBlank() -> DEFAULT_MODEL
            model !in KNOWN_IDS -> {
                emit(StreamEvent(type = "error", error = "Unikey: unknown model \"$model\""))
                return@flow
            }
            else -> model
        }
        val (system, turns) = splitMessages(messages)
        if (turns.none { it.first == "user" }) {
            emit(StreamEvent(type = "error", error = "Unikey: no user content to send"))
            return@flow
        }
        val body = JSONObject().apply {
            put("model", resolved)
            put("messages", openAiMessages(system, turns))
            put("stream", true)
        }
        val headers = mapOf(
            "Origin" to "https://www.getunikey.ai",
            "Referer" to "https://www.getunikey.ai/anonymous-chat",
            "X-Anonymous-Fingerprint" to ("rnd" + UUID.randomUUID().toString().replace("-", ""))
        )
        val connection = try {
            // Cloudflare tarpits non-Chrome TLS (HTTP 524 after ~30-60s), so
            // fail fast instead of hanging the chat on the 3-minute default.
            ProxyHttp.postJson(CHAT_URL, body, headers, connectTimeoutMs = 15000, readTimeoutMs = 90000)
        } catch (e: Exception) {
            emit(StreamEvent(type = "error", error = "Unikey network error: ${e.message}"))
            return@flow
        }
        var sawContent = false
        try {
            ProxyHttp.readLines(connection) { line ->
                val trimmed = line.trim()
                if (!trimmed.startsWith("data:")) return@readLines true
                val data = trimmed.removePrefix("data:").trim()
                if (data.isBlank() || data == "[DONE]") return@readLines true
                val payload = try { JSONObject(data) } catch (_: Exception) { return@readLines true }
                val err = payload.optJSONObject("error")?.optString("message")
                if (!err.isNullOrBlank()) {
                    emit(StreamEvent(type = "error", error = "Unikey: ${err.take(200)}"))
                    return@readLines false
                }
                val delta = ProxyHttp.openAiDelta(data) ?: return@readLines true
                sawContent = true
                emit(StreamEvent(type = "content", text = delta))
                true
            }
        } catch (e: Exception) {
            // readLines throws only when nothing was readable at all.
            if (!sawContent) {
                val msg = e.message.orEmpty()
                if ("HTTP 524" in msg) {
                    emit(StreamEvent(type = "error", error = "Unikey timed out at the edge (HTTP 524) — please retry or pick another provider."))
                } else {
                    emit(StreamEvent(type = "error", error = "Unikey: $msg"))
                }
                return@flow
            }
        }
        if (!sawContent) {
            emit(StreamEvent(type = "error", error = "Unikey returned no content"))
            return@flow
        }
        emit(StreamEvent(type = "finish", finishReason = "stop"))
    }.flowOn(Dispatchers.IO)
}
