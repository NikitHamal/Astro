package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object AiHttpClient {
    private const val USER_AGENT = "JyotishSakha/1.0"

    fun postJson(
        url: String,
        body: JSONObject,
        headers: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int = 20_000,
        readTimeoutMs: Int = 240_000
    ): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = connectTimeoutMs
        connection.readTimeout = readTimeoutMs
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "text/event-stream, application/json")
        connection.setRequestProperty("User-Agent", USER_AGENT)
        for ((k, v) in headers) {
            if (k.isNotBlank() && v.isNotBlank()) connection.setRequestProperty(k, v)
        }
        connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body.toString()) }
        return connection
    }

    suspend fun getJson(
        url: String,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 20_000
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", USER_AGENT)
            for ((k, v) in headers) {
                if (k.isNotBlank() && v.isNotBlank()) connection.setRequestProperty(k, v)
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                val errBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()
                }.getOrNull()
                return@withContext Result.failure(
                    RuntimeException(extractHttpError(code, errBody))
                )
            }
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
            Result.success(JSONObject(text))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun readLines(
        connection: HttpURLConnection,
        onLine: suspend (String) -> Boolean
    ) = withContext(Dispatchers.IO) {
        val code = connection.responseCode
        if (code !in 200..299) {
            val errBody = runCatching {
                connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()
            }.getOrNull()
            connection.disconnect()
            throw RuntimeException(extractHttpError(code, errBody))
        }
        val reader = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8))
        try {
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                if (!onLine(line ?: continue)) break
            }
        } finally {
            runCatching { reader.close() }
            connection.disconnect()
        }
    }

    fun extractHttpError(code: Int, rawBody: String?): String {
        val trimmed = rawBody?.trim().orEmpty()
        if (trimmed.startsWith("{")) {
            val parsed = runCatching {
                val obj = JSONObject(trimmed)
                val errObj = obj.optJSONObject("error")
                errObj?.optString("message", "")?.takeIf { it.isNotBlank() }
                    ?: obj.optString("message", "").takeIf { it.isNotBlank() }
                    ?: obj.optString("error", "").takeIf { it.isNotBlank() }
            }.getOrNull()
            if (!parsed.isNullOrBlank()) return "HTTP $code: $parsed"
        }
        return if (trimmed.isNotBlank()) "HTTP $code: ${trimmed.take(240)}" else "HTTP $code"
    }

    fun formatContextWindow(tokens: Int): String {
        if (tokens <= 0) return ""
        return when {
            tokens >= 1_000_000 -> "${tokens / 1_000_000}M"
            tokens >= 1_000 -> "${tokens / 1_000}K"
            else -> "$tokens"
        }
    }
}

/**
 * Fallback text tool-calling envelope for local or custom models that do not
 * support native JSON function calling.
 */
object TextToolProtocol {
    private const val OPEN = "\u00AB\u00ABTOOL_CALL\u00BB\u00BB"
    private const val CLOSE = "\u00AB\u00AB/TOOL_CALL\u00BB\u00BB"

    fun block(call: ToolCall): String =
        "$OPEN {\"name\": \"${call.name}\", \"arguments\": ${call.arguments.ifBlank { "{}" }}} $CLOSE"

    fun instructions(tools: List<ToolDefinition>): String {
        val list = tools.joinToString("\n") { t ->
            val params = t.parameters.entries.joinToString(", ") { (n, p) ->
                "$n: ${p.type}${if (p.required) " (required)" else ""}"
            }
            "- ${t.name}($params): ${t.description}"
        }
        return buildString {
            append("You can call tools to read the native's real calculated chart. To call a tool, write exactly one block per call:\n")
            append("$OPEN {\"name\": \"TOOL_NAME\", \"arguments\": {\"param\": \"value\"}} $CLOSE\n")
            append("You may write several blocks in one reply. After the blocks stop writing and wait: the results come back in the next message as TOOL_RESULT. ")
            append("Never invent chart data; call a tool instead. Do not mention the blocks to the user. When you have enough data, answer without any block.\n")
            append("Tools:\n").append(list)
        }
    }
}
