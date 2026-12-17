package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Official Google Gemini Generative Language API provider.
 * Supports /v1beta/models fetching, streamGenerateContent?alt=sse, native function
 * declarations/calls, and thinking parts.
 */
class GeminiProvider : AiProvider {
    override val protocol = ProviderProtocol.GEMINI

    override suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>> {
        val base = config.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) return Result.failure(IllegalArgumentException("Base URL is required"))
        if (config.apiKey.isBlank()) return Result.failure(IllegalArgumentException("API key is required"))
        val encodedKey = URLEncoder.encode(config.apiKey.trim(), "UTF-8")
        val url = AiHttpClient.resolveEndpointUrl(base, config.modelsPath, "/models", config.queryParams, mapOf("key" to config.apiKey.trim()))
        return AiHttpClient.getJson(url, config.customHeaders).map { json ->
            val models = json.optJSONArray("models") ?: JSONArray()
            val out = mutableListOf<ProviderModel>()
            for (i in 0 until models.length()) {
                val item = models.optJSONObject(i) ?: continue
                val methods = item.optJSONArray("supportedGenerationMethods")
                var supportsGenerate = false
                if (methods != null) {
                    for (j in 0 until methods.length()) {
                        if (methods.optString(j) == "generateContent") {
                            supportsGenerate = true
                            break
                        }
                    }
                }
                if (!supportsGenerate) continue
                val rawName = item.optString("name", "").trim()
                val id = rawName.removePrefix("models/")
                if (id.isBlank()) continue
                val label = item.optString("displayName", "").ifBlank { id }
                val inputLimit = item.optInt("inputTokenLimit", 0)
                val thinking = id.contains("2.5") || id.contains("thinking") || id.contains("gemini-3")
                out.add(
                    ProviderModel(
                        id = id,
                        label = label,
                        providerId = config.id,
                        thinking = thinking,
                        nativeTools = true,
                        context = AiHttpClient.formatContextWindow(inputLimit)
                    )
                )
            }
            out.distinctBy { it.id }
        }
    }

    override fun chatStream(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig,
        settings: AiGenerationSettings,
        tools: List<ToolDefinition>?
    ): Flow<StreamEvent> = flow {
        val base = config.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) {
            emit(StreamEvent(type = "error", error = "${config.name}: Base URL is empty."))
            return@flow
        }
        if (config.requiresApiKey && config.apiKey.isBlank()) {
            emit(StreamEvent(type = "error", error = "${config.name}: API key is required. Add your key in AI Providers."))
            return@flow
        }

        val cleanModel = model.removePrefix("models/")
        val action = if (config.useStreaming) "streamGenerateContent" else "generateContent"
        val extraQuery = linkedMapOf<String, String>()
        if (config.useStreaming) {
            extraQuery["alt"] = "sse"
        }
        if (config.apiKey.isNotBlank()) {
            extraQuery["key"] = config.apiKey.trim()
        }
        val endpoint = AiHttpClient.resolveEndpointUrl(
            baseUrl = base,
            customPath = config.chatPath,
            defaultPath = "/models/$cleanModel:$action",
            queryParams = config.queryParams,
            extraQuery = extraQuery
        )
        val toolList = tools.orEmpty()
        val useTools = settings.enableTools && toolList.isNotEmpty()
        val useNativeTools = useTools && config.sendTools
        val body = buildBody(
            model = cleanModel,
            messages = messages,
            tools = if (useTools) toolList else null,
            nativeTools = useNativeTools,
            settings = settings
        )
        val emittedCalls = mutableListOf<ToolCall>()
        var sawOutput = false
        var emittedError = false

        suspend fun handleGeminiObject(obj: JSONObject): Boolean {
            val err = obj.optJSONObject("error")
            if (err != null) {
                emittedError = true
                emit(StreamEvent(type = "error", error = "${config.name}: ${err.optString("message", "Gemini error")}"))
                return false
            }
            val candidates = obj.optJSONArray("candidates") ?: return true
            val candidate = candidates.optJSONObject(0) ?: return true
            val parts = candidate.optJSONObject("content")?.optJSONArray("parts") ?: return true
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val isThought = part.optBoolean("thought", false)
                val text = part.optString("text", "")
                if (text.isNotEmpty()) {
                    sawOutput = true
                    emit(StreamEvent(type = if (isThought) "thinking" else "content", text = text))
                }
                val fnCall = part.optJSONObject("functionCall")
                if (fnCall != null) {
                    val name = fnCall.optString("name", "")
                    val args = fnCall.optJSONObject("args")?.toString() ?: "{}"
                    if (name.isNotBlank()) {
                        sawOutput = true
                        val call = ToolCall(
                            id = "call_${java.util.UUID.randomUUID().toString().take(8)}",
                            name = name,
                            arguments = args
                        )
                        emittedCalls.add(call)
                        emit(StreamEvent(type = "tool_call", toolCall = call))
                    }
                }
            }
            return true
        }

        try {
            AiHttpClient.mergeExtraBody(body, config.extraBodyJson)
            val gemHeaders = AiHttpClient.buildRequestHeaders(config, defaultAuthHeader = "", defaultAuthPrefix = "")
            val connection = AiHttpClient.postJson(
                url = endpoint,
                body = body,
                headers = gemHeaders,
                acceptHeader = if (config.useStreaming) "text/event-stream, application/json" else "application/json"
            )
            if (!config.useStreaming) {
                try {
                    val code = connection.responseCode
                    if (code !in 200..299) {
                        val errBody = runCatching {
                            connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()
                        }.getOrNull()
                        throw RuntimeException(AiHttpClient.extractHttpError(code, errBody))
                    }
                    val raw = AiHttpClient.readFullResponseText(connection).trim()
                    if (raw.startsWith("[")) {
                        val arr = JSONArray(raw)
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            if (!handleGeminiObject(item)) break
                        }
                    } else if (raw.isNotEmpty()) {
                        handleGeminiObject(JSONObject(raw))
                    }
                } finally {
                    connection.disconnect()
                }
            } else {
                AiHttpClient.readLines(connection) { line ->
                    val trimmed = line.trim()
                    val data = when {
                        trimmed.startsWith("data:") -> trimmed.removePrefix("data:").trim()
                        trimmed.startsWith("{") -> trimmed
                        else -> return@readLines true
                    }
                    if (data.isEmpty() || data == "[DONE]") return@readLines true

                    val obj = try { JSONObject(data) } catch (_: Exception) { return@readLines true }
                    handleGeminiObject(obj)
                }
            }
        } catch (e: Exception) {
            if (!sawOutput && !emittedError) {
                emit(StreamEvent(type = "error", error = "${config.name}: ${e.message ?: "Network error"}"))
                return@flow
            }
        }

        if (emittedError) return@flow
        if (!sawOutput) {
            emit(StreamEvent(type = "error", error = "${config.name}: Empty response"))
            return@flow
        }
        emit(StreamEvent(type = "finish", finishReason = if (emittedCalls.isEmpty()) "stop" else "tool_calls"))
    }.flowOn(Dispatchers.IO)

    private fun buildBody(
        model: String,
        messages: List<AiMessage>,
        tools: List<ToolDefinition>?,
        nativeTools: Boolean,
        settings: AiGenerationSettings
    ): JSONObject {
        val rawSystemText = messages.filter { it.role.equals("system", ignoreCase = true) }
            .map { it.content.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
        val systemText = if (!nativeTools && !tools.isNullOrEmpty()) {
            TextToolProtocol.injectToolsIntoSystemPrompt(rawSystemText, tools).trim()
        } else {
            rawSystemText
        }

        val contents = JSONArray()
        for (m in messages) {
            when (m.role.lowercase()) {
                "system" -> Unit
                "assistant" -> {
                    val parts = JSONArray()
                    if (nativeTools) {
                        if (m.content.isNotBlank()) parts.put(JSONObject().put("text", m.content))
                        for (tc in m.toolCalls) {
                            val argsObj = runCatching { JSONObject(tc.arguments.ifBlank { "{}" }) }
                                .getOrElse { JSONObject() }
                            parts.put(
                                JSONObject().put(
                                    "functionCall",
                                    JSONObject().put("name", tc.name).put("args", argsObj)
                                )
                            )
                        }
                    } else if (m.toolCalls.isNotEmpty()) {
                        val blocks = m.toolCalls.joinToString("\n") { TextToolProtocol.block(it) }
                        val combined = (m.content + "\n" + blocks).trim()
                        if (combined.isNotBlank()) parts.put(JSONObject().put("text", combined))
                    } else if (m.content.isNotBlank()) {
                        parts.put(JSONObject().put("text", m.content))
                    }
                    if (parts.length() > 0) {
                        contents.put(JSONObject().put("role", "model").put("parts", parts))
                    }
                }
                "tool" -> {
                    if (nativeTools) {
                        val responseObj = runCatching { JSONObject(m.content) }
                            .getOrElse { JSONObject().put("result", m.content) }
                        val part = JSONObject().put(
                            "functionResponse",
                            JSONObject().put("name", m.name ?: "tool").put("response", responseObj)
                        )
                        contents.put(JSONObject().put("role", "user").put("parts", JSONArray().put(part)))
                    } else {
                        contents.put(
                            JSONObject().put("role", "user")
                                .put("parts", JSONArray().put(JSONObject().put("text", "TOOL_RESULT ${m.name ?: ""}:\n${m.content}")))
                        )
                    }
                }
                else -> {
                    contents.put(
                        JSONObject().put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", m.content)))
                    )
                }
            }
        }

        val genConfig = JSONObject()
            .put("temperature", settings.temperature.toDouble())
            .put("topP", settings.topP.toDouble())
            .put("maxOutputTokens", settings.maxTokens)

        if (model.contains("2.5") || model.contains("gemini-3")) {
            val budget = when (settings.reasoningEffort) {
                "none" -> 0
                "low" -> 2048
                "medium" -> 8192
                "high" -> 16384
                else -> 8192
            }
            if (budget > 0 || !model.contains("pro")) {
                genConfig.put(
                    "thinkingConfig",
                    JSONObject().put("thinkingBudget", budget).put("includeThoughts", budget > 0)
                )
            }
        }

        val body = JSONObject()
            .put("contents", contents)
            .put("generationConfig", genConfig)

        if (systemText.isNotBlank()) {
            body.put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText)))
            )
        }

        if (nativeTools && !tools.isNullOrEmpty()) {
            val decls = JSONArray()
            for (t in tools) {
                val props = JSONObject()
                val required = JSONArray()
                for ((pName, p) in t.parameters) {
                    val propType = when (p.type.lowercase()) {
                        "number", "float", "double" -> "NUMBER"
                        "integer", "int" -> "INTEGER"
                        "boolean" -> "BOOLEAN"
                        "array" -> "ARRAY"
                        "object" -> "OBJECT"
                        else -> "STRING"
                    }
                    val prop = JSONObject().put("type", propType).put("description", p.description)
                    if (propType == "ARRAY") prop.put("items", JSONObject().put("type", "STRING"))
                    if (p.enum != null) prop.put("enum", JSONArray(p.enum))
                    props.put(pName, prop)
                    if (p.required) required.put(pName)
                }
                val params = JSONObject()
                    .put("type", "OBJECT")
                    .put("properties", props)
                    .put("required", required)
                decls.put(
                    JSONObject()
                        .put("name", t.name)
                        .put("description", t.description)
                        .put("parameters", params)
                )
            }
            body.put("tools", JSONArray().put(JSONObject().put("functionDeclarations", decls)))
        }

        return body
    }
}
