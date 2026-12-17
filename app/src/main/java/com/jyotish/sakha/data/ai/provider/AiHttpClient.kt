package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder

object AiHttpClient {
    private const val USER_AGENT = "JyotishSakha/1.0"
    val REDIRECT_STATUS_CODES = setOf(301, 302, 303, 307, 308)
    private val SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")

    private val TERMINAL_ENDPOINT_SUFFIXES = listOf(
        "/chat/completions",
        "/responses",
        "/messages",
        "/api/chat",
        ":streamGenerateContent",
        ":generateContent"
    )

    fun resolveEndpointUrl(
        baseUrl: String,
        customPath: String,
        defaultPath: String,
        queryParams: Map<String, String> = emptyMap(),
        extraQuery: Map<String, String> = emptyMap(),
        allowCrossOriginOverride: Boolean = false
    ): String {
        val trimmedBase = baseUrl.trim().trimEnd('/')
        val trimmedCustom = customPath.trim()
        val path = trimmedCustom.ifBlank { defaultPath.trim() }

        val combined = when {
            path.startsWith("//") -> {
                throw IllegalArgumentException("Custom endpoint path must not be protocol-relative")
            }
            path.startsWith("http://", ignoreCase = true) || path.startsWith("https://", ignoreCase = true) -> {
                if (!allowCrossOriginOverride && !isSameOrigin(trimmedBase, path)) {
                    throw IllegalArgumentException("Custom endpoint URL cannot switch origin away from base URL")
                }
                path
            }
            SCHEME_REGEX.matches(path) -> {
                throw IllegalArgumentException("Unsupported URL scheme in custom endpoint path")
            }
            trimmedCustom.isBlank() && TERMINAL_ENDPOINT_SUFFIXES.any { trimmedBase.endsWith(it, ignoreCase = true) } -> trimmedBase
            path.isBlank() -> trimmedBase
            else -> "$trimmedBase/${path.trimStart('/')}"
        }

        val allParams = LinkedHashMap<String, String>()
        for ((k, v) in queryParams) {
            if (k.isNotBlank() && v.isNotBlank()) allParams[k.trim()] = v.trim()
        }
        for ((k, v) in extraQuery) {
            if (k.isNotBlank() && v.isNotBlank()) allParams.putIfAbsent(k.trim(), v.trim())
        }
        if (allParams.isEmpty()) return combined

        val encoded = allParams.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val sep = if (combined.contains("?")) "&" else "?"
        return "$combined$sep$encoded"
    }

    internal fun isSameOrigin(firstUrl: String, secondUrl: String): Boolean {
        val first = runCatching { URI(firstUrl.trim()) }.getOrNull() ?: return false
        val second = runCatching { URI(secondUrl.trim()) }.getOrNull() ?: return false
        val firstScheme = first.scheme?.lowercase() ?: return false
        val secondScheme = second.scheme?.lowercase() ?: return false
        if (firstScheme != "http" && firstScheme != "https") return false
        if (firstScheme != secondScheme) return false
        val firstHost = first.host?.lowercase() ?: return false
        val secondHost = second.host?.lowercase() ?: return false
        if (firstHost != secondHost) return false
        if (first.rawUserInfo != second.rawUserInfo) return false
        return effectivePort(firstScheme, first.port) == effectivePort(secondScheme, second.port)
    }

    private fun effectivePort(scheme: String, port: Int): Int = when {
        port != -1 -> port
        scheme == "https" -> 443
        scheme == "http" -> 80
        else -> -1
    }

    fun buildRequestHeaders(
        config: ProviderConfig,
        defaultAuthHeader: String = "Authorization",
        defaultAuthPrefix: String = "Bearer ",
        extraDefaults: Map<String, String> = emptyMap()
    ): Map<String, String> {
        val headers = LinkedHashMap<String, String>()
        for ((k, v) in extraDefaults) {
            if (k.isNotBlank() && v.isNotBlank()) headers[k] = v
        }
        if (config.apiKey.isNotBlank()) {
            val headerName = config.authHeaderName.trim().ifBlank { defaultAuthHeader }
            val rawPrefix = config.authHeaderPrefix
            val prefix = when {
                rawPrefix.equals("NONE", ignoreCase = true) -> ""
                rawPrefix.isNotEmpty() -> if (rawPrefix.endsWith(" ")) rawPrefix else "$rawPrefix "
                else -> defaultAuthPrefix
            }
            if (headerName.isNotBlank()) {
                headers[headerName] = "$prefix${config.apiKey.trim()}"
            }
        }
        for ((k, v) in config.customHeaders) {
            if (k.isNotBlank() && v.isNotBlank()) headers[k.trim()] = v.trim()
        }
        return headers
    }

    fun mergeExtraBody(target: JSONObject, extraBodyJson: String) {
        val raw = extraBodyJson.trim()
        if (raw.isEmpty()) return
        runCatching {
            val extra = JSONObject(raw)
            val keys = extra.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                target.put(key, extra.get(key))
            }
        }
    }

    fun postJson(
        url: String,
        body: JSONObject,
        headers: Map<String, String> = emptyMap(),
        acceptHeader: String = "text/event-stream, application/json",
        connectTimeoutMs: Int = 20_000,
        readTimeoutMs: Int = 240_000
    ): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.requestMethod = "POST"
        connection.connectTimeout = connectTimeoutMs
        connection.readTimeout = readTimeoutMs
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", acceptHeader)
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
            connection.instanceFollowRedirects = false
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
    ) {
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val errBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()
                }.getOrNull()
                throw RuntimeException(extractHttpError(code, errBody))
            }
            val contentType = connection.contentType.orEmpty().lowercase()
            if (contentType.contains("application/json") && !contentType.contains("event-stream")) {
                val full = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
                if (full.isNotEmpty()) onLine(full)
                return
            }
            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!onLine(line)) break
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    fun readFullResponseText(connection: HttpURLConnection): String {
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun readSseEvents(
        connection: HttpURLConnection,
        onEvent: (eventType: String?, data: String) -> Unit
    ) {
        BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
            var currentEvent: String? = null
            val dataLines = StringBuilder()
            while (true) {
                val line = reader.readLine() ?: break
                when {
                    line.isEmpty() -> {
                        if (dataLines.isNotEmpty()) {
                            onEvent(currentEvent, dataLines.toString())
                            dataLines.setLength(0)
                        }
                        currentEvent = null
                    }
                    line.startsWith(":") -> Unit
                    line.startsWith("event:") -> {
                        currentEvent = line.substring(6).trim()
                    }
                    line.startsWith("data:") -> {
                        val payload = line.substring(5).let { if (it.startsWith(" ")) it.substring(1) else it }
                        if (dataLines.isNotEmpty()) dataLines.append('\n')
                        dataLines.append(payload)
                    }
                }
            }
            if (dataLines.isNotEmpty()) {
                onEvent(currentEvent, dataLines.toString())
            }
        }
    }

    fun readNdjsonLines(
        connection: HttpURLConnection,
        onLine: (String) -> Unit
    ) {
        BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isNotEmpty()) onLine(trimmed)
            }
        }
    }

    fun formatContextWindow(tokens: Int): String = when {
        tokens >= 1_000_000 -> "${tokens / 1_000_000}M"
        tokens >= 1_000 -> "${tokens / 1_000}K"
        tokens > 0 -> "$tokens"
        else -> ""
    }

    fun extractHttpError(code: Int, rawBody: String?): String {
        if (code in REDIRECT_STATUS_CODES) {
            return "HTTP $code: Redirects are disabled for security"
        }
        if (rawBody.isNullOrBlank()) return "HTTP $code"
        val parsed = runCatching {
            val json = JSONObject(rawBody)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
                ?: json.optString("detail").takeIf { it.isNotBlank() }
                ?: json.optString("error").takeIf { it.isNotBlank() }
        }.getOrNull()
        val detail = parsed ?: rawBody.take(240).replace('\n', ' ').trim()
        return "HTTP $code: $detail"
    }
}

object TextToolProtocol {
    fun instructions(tools: List<ToolDefinition>): String =
        injectToolsIntoSystemPrompt("", tools).trim()

    fun block(tc: ToolCall): String {
        val args = tc.arguments.ifBlank { "{}" }
        val escapedName = org.json.JSONObject.quote(tc.name)
        return "««TOOL_CALL»»{\"name\":$escapedName,\"arguments\":$args}««/TOOL_CALL»»"
    }

    fun injectToolsIntoSystemPrompt(systemPrompt: String?, tools: List<ToolDefinition>): String {
        val base = systemPrompt.orEmpty()
        if (tools.isEmpty()) return base
        val sb = StringBuilder(base)
        sb.append("\n\n=== AVAILABLE TOOLS ===\n")
        sb.append("When you need to call a tool, output ONLY this exact tag format:\n")
        sb.append("««TOOL_CALL»»{\"name\":\"tool_name\",\"arguments\":{...}}««/TOOL_CALL»»\n\n")
        for (tool in tools) {
            sb.append("- ").append(tool.name).append(": ").append(tool.description).append('\n')
            if (tool.parameters.isNotEmpty()) {
                val params = tool.parameters.entries.joinToString(", ") { (k, p) ->
                    "$k (${p.type}${if (p.required) ", required" else ""})"
                }
                sb.append("  Parameters: ").append(params).append('\n')
            }
        }
        return sb.toString()
    }
}
