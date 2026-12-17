package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject

/**
 * Official Anthropic Messages API provider (/v1/messages & /v1/models).
 * Supports native SSE streaming, extended thinking blocks, and native tool_use.
 */
class AnthropicProvider : AiProvider {
    override val protocol = ProviderProtocol.ANTHROPIC

    companion object {
        private const val ANTHROPIC_VERSION = "2023-06-01"
    }

    override suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>> {
        val base = config.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) return Result.failure(IllegalArgumentException("Base URL is required"))
        val url = AiHttpClient.resolveEndpointUrl(base, config.modelsPath, "/models", config.queryParams)
        return AiHttpClient.getJson(url, buildHeaders(config)).map { json ->
            val data = json.optJSONArray("data") ?: JSONArray()
            val out = mutableListOf<ProviderModel>()
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id", "").trim()
                if (id.isBlank()) continue
                val label = item.optString("display_name", "").ifBlank { id }
                val thinking = id.contains("claude-3-7") || id.contains("claude-4") ||
                    id.contains("claude-sonnet-4") || id.contains("claude-opus-4") ||
                    id.contains("claude-haiku-4")
                out.add(
                    ProviderModel(
                        id = id,
                        label = label,
                        providerId = config.id,
                        thinking = thinking,
                        nativeTools = true,
                        context = "200K"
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

        val endpoint = AiHttpClient.resolveEndpointUrl(base, config.chatPath, "/messages", config.queryParams)
        val body = buildBody(model, messages, if (settings.enableTools && config.sendTools) tools else null, settings, config.useStreaming)
        val toolCalls = linkedMapOf<Int, ToolAcc>()
        var sawOutput = false
        var emittedError = false

        suspend fun handleRawMessage(obj: JSONObject): Boolean {
            if (obj.optString("type", "") == "error") {
                val msg = obj.optJSONObject("error")?.optString("message", "Anthropic error")
                    ?: "Anthropic error"
                emittedError = true
                emit(StreamEvent(type = "error", error = "${config.name}: $msg"))
                return false
            }
            val contentArr = obj.optJSONArray("content") ?: return false
            for (i in 0 until contentArr.length()) {
                val block = contentArr.optJSONObject(i) ?: continue
                when (block.optString("type", "")) {
                    "thinking" -> {
                        val t = block.optString("thinking", "")
                        if (t.isNotEmpty()) {
                            sawOutput = true
                            emit(StreamEvent(type = "thinking", text = t))
                        }
                    }
                    "text" -> {
                        val t = block.optString("text", "")
                        if (t.isNotEmpty()) {
                            sawOutput = true
                            emit(StreamEvent(type = "content", text = t))
                        }
                    }
                    "tool_use" -> {
                        val name = block.optString("name", "")
                        if (name.isNotBlank()) {
                            val acc = toolCalls.getOrPut(i) { ToolAcc() }
                            acc.id = block.optString("id", "")
                            acc.name = name
                            acc.args.setLength(0)
                            acc.args.append(block.optJSONObject("input")?.toString() ?: "{}")
                            sawOutput = true
                        }
                    }
                }
            }
            return false
        }

        try {
            AiHttpClient.mergeExtraBody(body, config.extraBodyJson)
            val connection = AiHttpClient.postJson(
                url = endpoint,
                body = body,
                headers = buildHeaders(config),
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
                    if (raw.isNotEmpty()) {
                        handleRawMessage(JSONObject(raw))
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
                    when (obj.optString("type", "")) {
                        "message" -> return@readLines handleRawMessage(obj)
                        "content_block_start" -> {
                            val idx = obj.optInt("index", 0)
                            val block = obj.optJSONObject("content_block")
                            if (block?.optString("type") == "tool_use") {
                                val acc = toolCalls.getOrPut(idx) { ToolAcc() }
                                acc.id = block.optString("id", "")
                                acc.name = block.optString("name", "")
                                sawOutput = true
                            }
                        }
                        "content_block_delta" -> {
                            val idx = obj.optInt("index", 0)
                            val delta = obj.optJSONObject("delta") ?: return@readLines true
                            when (delta.optString("type", "")) {
                                "text_delta" -> {
                                    val t = delta.optString("text", "")
                                    if (t.isNotEmpty()) {
                                        sawOutput = true
                                        emit(StreamEvent(type = "content", text = t))
                                    }
                                }
                                "thinking_delta" -> {
                                    val t = delta.optString("thinking", "")
                                    if (t.isNotEmpty()) {
                                        sawOutput = true
                                        emit(StreamEvent(type = "thinking", text = t))
                                    }
                                }
                                "input_json_delta" -> {
                                    val partial = delta.optString("partial_json", "")
                                    if (partial.isNotEmpty()) {
                                        toolCalls.getOrPut(idx) { ToolAcc() }.args.append(partial)
                                        sawOutput = true
                                    }
                                }
                            }
                        }
                        "error" -> {
                            val msg = obj.optJSONObject("error")?.optString("message", "Anthropic error")
                                ?: "Anthropic error"
                            emittedError = true
                            emit(StreamEvent(type = "error", error = "${config.name}: $msg"))
                            return@readLines false
                        }
                        "message_stop" -> return@readLines false
                    }
                    true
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

        for ((_, acc) in toolCalls) {
            if (acc.name.isBlank()) continue
            val id = acc.id.ifBlank { "toolu_${java.util.UUID.randomUUID().toString().take(8)}" }
            val args = acc.args.toString().ifBlank { "{}" }
            emit(StreamEvent(type = "tool_call", toolCall = ToolCall(id, acc.name, args)))
        }
        emit(StreamEvent(type = "finish", finishReason = if (toolCalls.isEmpty()) "stop" else "tool_calls"))
    }.flowOn(Dispatchers.IO)

    private fun buildHeaders(config: ProviderConfig): Map<String, String> =
        AiHttpClient.buildRequestHeaders(
            config = config,
            defaultAuthHeader = "x-api-key",
            defaultAuthPrefix = "",
            extraDefaults = mapOf("anthropic-version" to ANTHROPIC_VERSION)
        )

    private fun buildBody(
        model: String,
        messages: List<AiMessage>,
        tools: List<ToolDefinition>?,
        settings: AiGenerationSettings,
        useStreaming: Boolean = true
    ): JSONObject {
        val systemText = messages.filter { it.role.equals("system", ignoreCase = true) }
            .map { it.content.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n\n")

        val msgArray = JSONArray()
        for (m in messages) {
            when (m.role.lowercase()) {
                "system" -> Unit
                "assistant" -> {
                    val contentArr = JSONArray()
                    if (m.content.isNotBlank()) {
                        contentArr.put(JSONObject().put("type", "text").put("text", m.content))
                    }
                    for (tc in m.toolCalls) {
                        val inputObj = runCatching { JSONObject(tc.arguments.ifBlank { "{}" }) }
                            .getOrElse { JSONObject() }
                        contentArr.put(
                            JSONObject()
                                .put("type", "tool_use")
                                .put("id", tc.id)
                                .put("name", tc.name)
                                .put("input", inputObj)
                        )
                    }
                    if (contentArr.length() > 0) {
                        msgArray.put(JSONObject().put("role", "assistant").put("content", contentArr))
                    }
                }
                "tool" -> {
                    val resultBlock = JSONObject()
                        .put("type", "tool_result")
                        .put("tool_use_id", m.toolCallId ?: "")
                        .put("content", m.content)
                    // Merge adjacent tool results into one user turn (Anthropic requires alternating roles)
                    val last = if (msgArray.length() > 0) msgArray.optJSONObject(msgArray.length() - 1) else null
                    val lastContent = last?.optJSONArray("content")
                    if (last != null && last.optString("role") == "user" && lastContent != null) {
                        lastContent.put(resultBlock)
                    } else {
                        msgArray.put(JSONObject().put("role", "user").put("content", JSONArray().put(resultBlock)))
                    }
                }
                else -> {
                    msgArray.put(JSONObject().put("role", "user").put("content", m.content))
                }
            }
        }

        val thinkingBudget = when (settings.reasoningEffort) {
            "low" -> 2048
            "medium" -> 6144
            "high" -> 12288
            else -> 0
        }
        val supportsThinking = model.contains("claude-3-7") || model.contains("claude-4") ||
            model.contains("claude-sonnet-4") || model.contains("claude-opus-4") ||
            model.contains("claude-haiku-4")
        val enableThinking = supportsThinking && thinkingBudget > 0
        val effectiveMaxTokens = if (enableThinking) {
            maxOf(settings.maxTokens, thinkingBudget + 2048)
        } else {
            settings.maxTokens
        }

        val body = JSONObject()
            .put("model", model)
            .put("messages", msgArray)
            .put("max_tokens", effectiveMaxTokens)
            .put("stream", useStreaming)

        if (systemText.isNotBlank()) {
            body.put("system", systemText)
        }

        if (enableThinking) {
            body.put("thinking", JSONObject().put("type", "enabled").put("budget_tokens", thinkingBudget))
        } else {
            body.put("temperature", settings.temperature.coerceIn(0f, 1f).toDouble())
            if (settings.topP < 0.999f) body.put("top_p", settings.topP.toDouble())
        }

        if (!tools.isNullOrEmpty()) {
            val specs = JSONArray()
            for (t in tools) {
                val props = JSONObject()
                val required = JSONArray()
                for ((pName, p) in t.parameters) {
                    val prop = JSONObject()
                        .put("type", if (p.type == "number") "number" else p.type)
                        .put("description", p.description)
                    if (p.type == "array") prop.put("items", JSONObject().put("type", "string"))
                    if (p.enum != null) prop.put("enum", JSONArray(p.enum))
                    props.put(pName, prop)
                    if (p.required) required.put(pName)
                }
                val schema = JSONObject()
                    .put("type", "object")
                    .put("properties", props)
                    .put("required", required)
                specs.put(
                    JSONObject()
                        .put("name", t.name)
                        .put("description", t.description)
                        .put("input_schema", schema)
                )
            }
            body.put("tools", specs)
        }

        return body
    }

    private class ToolAcc {
        var id: String = ""
        var name: String = ""
        val args = StringBuilder()
    }
}
