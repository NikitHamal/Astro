package com.jyotish.sakha.data.ai.provider

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.floor
import kotlin.random.Random

/**
 * DeepAI (deepai.org) — anonymous try-it chat with locally minted keys.
 * Ported from Neb's deepai_proxy: tryit-{rand}-{sha256} api-key header,
 * form-encoded chat history, thinking models resolve via task polling.
 */
class DeepAIProvider : BaseProxyProvider(
    id = AiProvider.DEEPAI,
    name = "DeepAI",
    isThinkingSupported = true
) {
    companion object {
        private const val TAG = "DeepAI"
        private const val API_BASE = "https://api.deepai.org"
        private const val SITE_URL = "https://deepai.org"
        private const val CHAT_ENDPOINT = "/hacking_is_a_serious_crime"
        private const val THINKING_STATUS_ENDPOINT = "/check_chat_task_status"
        private const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/137.0.0.0 Safari/537.36"
        private const val SALT = "hackers_become_a_little_stinkier_every_time_they_hack"
        const val DEFAULT_MODEL = "standard"

        val MODELS = listOf(
            ProviderModel("standard", "DeepAI Standard", AiProvider.DEEPAI),
            ProviderModel("deepseek-v3.2", "DeepSeek V3.2", AiProvider.DEEPAI),
            ProviderModel("gemma-4", "Gemma 4", AiProvider.DEEPAI),
            ProviderModel("gpt-4.1-nano", "GPT-4.1 Nano", AiProvider.DEEPAI),
            ProviderModel("gpt-5-nano", "GPT-5 Nano", AiProvider.DEEPAI),
            ProviderModel("gpt-oss-120b", "GPT OSS 120B", AiProvider.DEEPAI),
            ProviderModel("gemini-2.5-flash-lite", "Gemini 2.5 Flash Lite", AiProvider.DEEPAI),
            ProviderModel("llama-3.3-70b-instruct", "Llama 3.3 70B", AiProvider.DEEPAI),
            ProviderModel("llama-3.1-8b-instant", "Llama 3.1 8B", AiProvider.DEEPAI),
            ProviderModel("llama-4-scout", "Llama 4 Scout", AiProvider.DEEPAI),
            ProviderModel("qwen3-30b-a3b", "Qwen3 30B", AiProvider.DEEPAI)
        )

        private val KNOWN_IDS = MODELS.map { it.id }.toSet()
        private val THINKING_IDS = setOf("gpt-oss-120b", "qwen3-30b-a3b")

        private fun sha256Hex(s: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        }

        private fun tryitKey(): String {
            val rand = floor(Random.nextDouble() * 100000000000).toLong().toString()
            fun h(s: String) = sha256Hex(s).take(64)
            val inner = h(UA + h(UA + h(UA + rand + SALT)))
            return "tryit-$rand-$inner"
        }
    }

    override suspend fun getModels(): List<ProviderModel> = MODELS

    override suspend fun streamProxy(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?
    ): Flow<StreamEvent> = flow {
        val resolved = if (model.isBlank() || model !in KNOWN_IDS) DEFAULT_MODEL else model
        val (system, turns) = splitMessages(messages)
        if (turns.none { it.first == "user" }) {
            emit(StreamEvent(type = "error", error = "DeepAI: no user content to send"))
            return@flow
        }
        val history = turns
            .filter { it.second.isNotBlank() }
            .map { (role, content) ->
                // Neb _build_chat_history: system turns are sent as user turns.
                JSONObject().put("role", if (role == "system") "user" else role).put("content", content)
            }
        val chatHistory = history.toMutableList().apply {
            if (system.isNotBlank() && none {
                    it.optString("content", "").contains(system)
                }
            ) {
                add(0, JSONObject().put("role", "user").put("content", "[System Instructions]\n$system"))
            }
        }
        val fields = mapOf(
            "chatHistory" to org.json.JSONArray(chatHistory).toString(),
            "model" to resolved,
            "session_uuid" to UUID.randomUUID().toString(),
            "chat_style" to "chat",
            "sensitivity_request_id" to UUID.randomUUID().toString(),
            "hacker_is_stinky" to "very_stinky"
        ) + (if (resolved in THINKING_IDS) mapOf("thinking_support" to "1") else emptyMap())
        val headers = mapOf(
            "api-key" to tryitKey(),
            // The try-it key is a hash of this exact UA: the request MUST send
            // the same UA or the key is rejected (401). (Neb deepai_proxy.)
            "User-Agent" to UA,
            "Origin" to SITE_URL,
            "Referer" to "$SITE_URL/chat/"
        )
        val connection = try {
            ProxyHttp.postForm("$API_BASE$CHAT_ENDPOINT", fields, headers)
        } catch (e: Exception) {
            emit(StreamEvent(type = "error", error = "DeepAI network error: ${e.message}"))
            return@flow
        }
        val code = try {
            connection.responseCode
        } catch (e: Exception) {
            emit(StreamEvent(type = "error", error = "DeepAI network error: ${e.message}"))
            return@flow
        }
        if (code == 401) {
            emit(StreamEvent(type = "error", error = "DeepAI unauthorized (401)"))
            connection.disconnect()
            return@flow
        }
        if (code == 402) {
            emit(StreamEvent(type = "error", error = "DeepAI quota exceeded (402)"))
            connection.disconnect()
            return@flow
        }
        if (code != 200) {
            val detail = try {
                connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()?.take(500)
            } catch (_: Exception) {
                null
            }
            emit(StreamEvent(type = "error", error = "DeepAI HTTP $code${detail?.let { ": $it" } ?: ""}"))
            connection.disconnect()
            return@flow
        }
        val contentType = connection.contentType.orEmpty()
        if (resolved in THINKING_IDS && "application/json" in contentType) {
            val taskId = try {
                JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).readText()).optString("task_id")
            } catch (_: Exception) {
                ""
            }.also { connection.disconnect() }
            if (taskId.isBlank()) {
                emit(StreamEvent(type = "error", error = "DeepAI thinking task returned no id"))
                return@flow
            }
            val result = try {
                pollThinking(taskId, headers["api-key"].orEmpty())
            } catch (e: ThinkingFailedException) {
                emit(StreamEvent(type = "error", error = "DeepAI thinking task failed"))
                return@flow
            }
            if (result == null) {
                emit(StreamEvent(type = "error", error = "DeepAI thinking task timed out"))
            } else {
                emit(StreamEvent(type = "content", text = result))
                emit(StreamEvent(type = "finish", finishReason = "stop"))
            }
            return@flow
        }
        var text = try {
            connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
        } catch (e: Exception) {
            emit(StreamEvent(type = "error", error = "DeepAI read failed: ${e.message}"))
            return@flow
        } finally {
            connection.disconnect()
        }
        val sep = text.indexOf('\u001C')
        if (sep != -1) text = text.substring(0, sep)
        text = text.trim()
        if (text.isEmpty()) {
            emit(StreamEvent(type = "error", error = "DeepAI returned no content"))
            return@flow
        }
        emit(StreamEvent(type = "content", text = text))
        emit(StreamEvent(type = "finish", finishReason = "stop"))
    }.flowOn(Dispatchers.IO)

    private class ThinkingFailedException : RuntimeException()

    private suspend fun pollThinking(taskId: String, apiKey: String): String? {
        repeat(90) {
            try {
                val url = "$API_BASE$THINKING_STATUS_ENDPOINT?type=thinking-task&task_id=$taskId"
                val data = ProxyHttp.getJson(
                    url,
                    mapOf("api-key" to apiKey, "User-Agent" to UA),
                    timeoutMs = 30000
                ) ?: run { delay(2000); return@repeat }
                when (data.optString("status", "")) {
                    "complete", "completed", "done" ->
                        return data.optString("result", data.optString("text", ""))
                    // Neb raises here: a failed task is not a timeout.
                    "failed", "error" -> throw ThinkingFailedException()
                }
            } catch (e: ThinkingFailedException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Thinking poll failed", e)
            }
            delay(2000)
        }
        return null
    }
}
