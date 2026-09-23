package com.jyotish.sakha.data.ai.provider

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Shared HTTP + SSE plumbing for anonymous reverse-proxy providers
 * (TryingOpen, Unikey, DeepAI, QwenCloud).
 *
 * Every provider degrades to a clear error event when its upstream changes,
 * so a dead proxy never hangs the chat.
 */
object ProxyHttp {
    private const val TAG = "ProxyHttp"

    const val UA_CHROME = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"

    fun postJson(
        url: String,
        body: JSONObject,
        headers: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int = 20000,
        readTimeoutMs: Int = 180000
    ): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = connectTimeoutMs
        connection.readTimeout = readTimeoutMs
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "text/event-stream, application/json, text/plain, */*")
        connection.setRequestProperty("User-Agent", UA_CHROME)
        for ((k, v) in headers) connection.setRequestProperty(k, v)
        connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body.toString()) }
        return connection
    }

    fun postForm(
        url: String,
        fields: Map<String, String>,
        headers: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int = 20000,
        readTimeoutMs: Int = 180000
    ): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = connectTimeoutMs
        connection.readTimeout = readTimeoutMs
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        connection.setRequestProperty("User-Agent", UA_CHROME)
        for ((k, v) in headers) connection.setRequestProperty(k, v)
        val encoded = fields.entries.joinToString("&") { (k, v) ->
            "${java.net.URLEncoder.encode(k, "UTF-8")}=${java.net.URLEncoder.encode(v, "UTF-8")}"
        }
        connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(encoded) }
        return connection
    }

    fun getJson(url: String, headers: Map<String, String> = emptyMap(), timeoutMs: Int = 30000): JSONObject? {
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.setRequestProperty("User-Agent", UA_CHROME)
            for ((k, v) in headers) connection.setRequestProperty(k, v)
            if (connection.responseCode != 200) return null
            JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).readText())
        } catch (e: Exception) {
            Log.w(TAG, "GET failed: $url", e)
            null
        } finally {
            connection?.disconnect()
        }
    }

    /** Extract incremental content from one OpenAI-style SSE `data:` payload. */
    fun openAiDelta(data: String): String? {
        if (data.isBlank() || data == "[DONE]") return null
        return try {
            val payload = JSONObject(data)
            val choices = payload.optJSONArray("choices") ?: return null
            if (choices.length() == 0) return null
            val choice = choices.optJSONObject(0) ?: return null
            val delta = choice.optJSONObject("delta")
            val text = delta?.optString("content", "").orEmpty()
                .ifEmpty { choice.optJSONObject("message")?.optString("content", "").orEmpty() }
            text.ifEmpty { null }
        } catch (_: Exception) {
            null
        }
    }

    /** Vercel AI SDK v5 SSE line -> (kind, text). Kinds: "text", "thinking", "error", "finish". */
    fun vercelDelta(data: String): Pair<String, String>? {
        if (data.isBlank() || data == "[DONE]") return null
        return try {
            val payload = JSONObject(data)
            when (payload.optString("type", "")) {
                "text-delta" -> "text" to payload.optString("delta", "")
                "reasoning-delta", "reasoning" -> "thinking" to
                    payload.optString("delta", payload.optString("content", ""))
                "finish" -> "finish" to payload.optString("finishReason", "stop").ifBlank { "stop" }
                "error" -> "error" to unwrapVercelError(
                    payload.optString("errorText", payload.optString("error", ""))
                )
                else -> null
            }?.takeIf { it.second.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    /** errorText is often itself a JSON string like {"error":"..."} — unwrap it. */
    fun unwrapVercelError(raw: String): String {
        val text = raw.trim()
        if (text.isEmpty()) return ""
        if (!text.startsWith("{")) return text
        return try {
            val inner = JSONObject(text)
            inner.optString("error", text).ifBlank { text }
        } catch (_: Exception) {
            text
        }
    }

    /** Read lines until a condition is met; used by non-streaming collectors. */
    suspend fun readLines(connection: HttpURLConnection, onLine: suspend (String) -> Boolean) =
        withContext(Dispatchers.IO) {
            val code = connection.responseCode
            if (code != 200) {
                val body = try {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()?.take(300)
                } catch (_: Exception) {
                    null
                }
                throw RuntimeException("HTTP $code${body?.let { ": $it" } ?: ""}")
            }
            val reader = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8))
            try {
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    if (!onLine(line ?: continue)) break
                }
            } finally {
                try { reader.close() } catch (_: Exception) { }
                connection.disconnect()
            }
        }
}

/**
 * Base class for stateless reverse-proxy providers. Tools are not supported
 * (the agent loop still works: it just never receives tool calls from these).
 */
abstract class BaseProxyProvider(
    override val id: String,
    override val name: String,
    override val isThinkingSupported: Boolean = false
) : AiProvider {
    override val isStreamingSupported = true
    override val isToolCallSupported = false

    protected abstract suspend fun streamProxy(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?
    ): Flow<StreamEvent>

    override suspend fun chat(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?,
        tools: List<ToolDefinition>?
    ): AiMessage {
        val result = StringBuilder()
        var thinking = ""
        var finishReason: String? = null
        streamProxy(messages, model, config).collect { event ->
            when (event.type) {
                "content" -> result.append(event.text ?: "")
                "thinking" -> thinking += (event.text ?: "")
                "finish" -> finishReason = event.finishReason
                "error" -> throw RuntimeException(event.error ?: "Unknown error")
            }
        }
        return AiMessage(
            role = "assistant",
            content = result.toString().trim(),
            thinking = thinking.ifBlank { null }
        )
    }

    override suspend fun chatStream(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?,
        tools: List<ToolDefinition>?
    ): Flow<StreamEvent> = streamProxy(messages, model, config)

    /**
     * Flatten conversation; ALL system messages are joined (TryingOpen/Unikey
     * reject `system` roles, so callers merge this into the first user turn).
     * Roles are lowercased, contents stripped, blanks dropped (mirrors Neb).
     */
    protected fun splitMessages(messages: List<AiMessage>): Pair<String, List<Pair<String, String>>> {
        val system = messages.filter { it.role.lowercase() == "system" }
            .map { it.content.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
        val turns = messages
            .map { it.role.lowercase() to it.content.trim() }
            .filter { (role, content) -> content.isNotBlank() && role != "system" }
            .map { (role, content) -> (if (role == "assistant") "assistant" else "user") to content }
        return system to turns
    }

    protected fun flattenTranscript(turns: List<Pair<String, String>>): String {
        val lines = mutableListOf<String>()
        turns.forEachIndexed { index, (role, content) ->
            if (role == "assistant") {
                lines.add("Assistant: $content")
            } else if (index == 0 && lines.isEmpty()) {
                lines.add(content)
            } else {
                lines.add("User: $content")
            }
        }
        return lines.joinToString("\n\n")
    }

    protected fun openAiMessages(
        system: String,
        turns: List<Pair<String, String>>,
        mergeSystemIntoUser: Boolean = false
    ): org.json.JSONArray {
        val arr = org.json.JSONArray()
        if (system.isNotBlank() && !mergeSystemIntoUser) {
            arr.put(JSONObject().put("role", "system").put("content", system))
        }
        var firstUser = true
        for ((role, content) in turns) {
            if (role == "user" && firstUser && mergeSystemIntoUser && system.isNotBlank()) {
                arr.put(JSONObject().put("role", "user").put("content", "$system\n\n$content"))
                firstUser = false
            } else {
                arr.put(JSONObject().put("role", role).put("content", content))
            }
        }
        return arr
    }

    protected fun sseFlow(
        url: String,
        body: JSONObject,
        headers: Map<String, String> = emptyMap(),
        parse: (String) -> Pair<String, String>?
    ): Flow<StreamEvent> = flow {
        val connection = try {
            ProxyHttp.postJson(url, body, headers)
        } catch (e: Exception) {
            emit(StreamEvent(type = "error", error = "Network error: ${e.message}"))
            return@flow
        }
        var sawContent = false
        try {
            ProxyHttp.readLines(connection) { line ->
                val trimmed = line.trim()
                if (!trimmed.startsWith("data:")) return@readLines true
                val parsed = parse(trimmed.removePrefix("data:").trim()) ?: return@readLines true
                sawContent = true
                val (kind, text) = parsed
                if (kind == "thinking") {
                    emit(StreamEvent(type = "thinking", text = text))
                } else {
                    emit(StreamEvent(type = "content", text = text))
                }
                true
            }
        } catch (e: Exception) {
            if (!sawContent) {
                emit(StreamEvent(type = "error", error = e.message ?: "Stream failed"))
                return@flow
            }
        }
        if (!sawContent) {
            emit(StreamEvent(type = "error", error = "Upstream returned no content"))
            return@flow
        }
        emit(StreamEvent(type = "finish", finishReason = "stop"))
    }.flowOn(Dispatchers.IO)
}
