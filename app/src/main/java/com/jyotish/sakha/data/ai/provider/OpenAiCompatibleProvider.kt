package com.jyotish.sakha.data.ai.provider

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject

/**
 * Official OpenAI Chat Completions & /models provider.
 * Works with OpenAI, OpenRouter, DeepSeek, xAI, Groq, Mistral, Ollama, vLLM,
 * LM Studio, LiteLLM, and any custom OpenAI-compatible server.
 */
class OpenAiCompatibleProvider : AiProvider {
    override val protocol = ProviderProtocol.OPENAI_COMPATIBLE

    override suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>> {
        val base = config.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) return Result.failure(IllegalArgumentException("Base URL is required"))
        val headers = buildHeaders(config)
        val url = AiHttpClient.resolveEndpointUrl(base, config.modelsPath, "/models", config.queryParams)
        return AiHttpClient.getJson(url, headers).map { json ->
            val data = json.optJSONArray("data") ?: json.optJSONArray("models") ?: JSONArray()
            val out = mutableListOf<ProviderModel>()
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val id = item.optString("id", "").ifBlank { item.optString("name", "") }.trim()
                if (id.isBlank()) continue
                val lower = id.lowercase()
                // Skip non-chat utility models (embeddings, moderation, tts, whisper, image-only)
                if (lower.contains("embedding") || lower.contains("moderation") ||
                    lower.startsWith("tts-") || lower.startsWith("whisper") ||
                    lower.startsWith("dall-e") || lower.startsWith("text-embedding")
                ) continue
                val label = item.optString("name", "").ifBlank { id }
                val ctxTokens = item.optInt("context_length", item.optInt("context_window", 0))
                val thinking = lower.contains("reasoner") || lower.contains("r1") ||
                    lower.contains("qwq") || lower.contains("thinking") ||
                    lower.startsWith("o1") || lower.startsWith("o3") || lower.startsWith("o4") ||
                    lower.contains("gpt-5") || lower.contains("claude-sonnet-4") ||
                    lower.contains("claude-opus-4") || lower.contains("gemini-2.5") ||
                    lower.contains("grok-4") || lower.contains("magistral")
                out.add(
                    ProviderModel(
                        id = id,
                        label = label,
                        providerId = config.id,
                        thinking = thinking,
                        nativeTools = true,
                        context = AiHttpClient.formatContextWindow(ctxTokens)
                    )
                )
            }
            out.distinctBy { it.id }.sortedBy { it.label.lowercase() }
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

        val endpoint = AiHttpClient.resolveEndpointUrl(base, config.chatPath, "/chat/completions", config.queryParams)
        val useTools = settings.enableTools && !tools.isNullOrEmpty()
        val modes = if (useTools) listOf(true, false) else listOf(false)
        var lastError = "No response received"
        var delivered = false

        for (nativeTools in modes) {
            val body = buildBody(
                model = model,
                messages = messages,
                tools = if (useTools) tools else null,
                nativeTools = nativeTools,
                settings = settings,
                useStreaming = config.useStreaming
            )
            val calls = linkedMapOf<Int, ToolAcc>()
            var sawOutput = false
            var failure: String? = null

            try {
                AiHttpClient.mergeExtraBody(body, config.extraBodyJson)
                val connection = AiHttpClient.postJson(
                    url = endpoint,
                    body = body,
                    headers = buildHeaders(config),
                    acceptHeader = if (config.useStreaming) "text/event-stream, application/json" else "application/json"
                )
                AiHttpClient.readLines(connection) { line ->
                    val trimmed = line.trim()
                    val data = when {
                        trimmed.startsWith("data:") -> trimmed.removePrefix("data:").trim()
                        trimmed.startsWith("{") -> trimmed
                        else -> return@readLines true
                    }
                    if (data.isEmpty()) return@readLines true
                    if (data == "[DONE]") return@readLines false

                    val obj = try {
                        JSONObject(data)
                    } catch (e: Exception) {
                        Log.w(
                            TAG,
                            "OpenAiCompatibleProvider(${config.name}): failed to parse SSE JSON: ${e.message}; snippet=${AiHttpClient.safeLogSnippet(data)}"
                        )
                        return@readLines true
                    }
                    val err = obj.optJSONObject("error")
                    if (err != null) {
                        failure = err.optString("message", "Provider returned an error")
                        return@readLines false
                    }
                    val choice = obj.optJSONArray("choices")?.optJSONObject(0) ?: return@readLines true
                    val delta = choice.optJSONObject("delta") ?: choice.optJSONObject("message")
                    if (delta != null) {
                        val reasoning = firstText(delta, "reasoning_content", "reasoning", "thinking")
                        if (reasoning.isNotEmpty()) {
                            sawOutput = true
                            emit(StreamEvent(type = "thinking", text = reasoning))
                        }
                        val content = firstText(delta, "content")
                        if (content.isNotEmpty()) {
                            sawOutput = true
                            emit(StreamEvent(type = "content", text = content))
                        }
                        val tc = delta.optJSONArray("tool_calls")
                        if (tc != null) {
                            for (i in 0 until tc.length()) {
                                val item = tc.optJSONObject(i) ?: continue
                                val idx = item.optInt("index", i)
                                val acc = calls.getOrPut(idx) { ToolAcc() }
                                item.optString("id", "").takeIf { it.isNotEmpty() && it != "null" }?.let { acc.id = it }
                                val fn = item.optJSONObject("function")
                                if (fn != null) {
                                    fn.optString("name", "").takeIf { it.isNotEmpty() && it != "null" }?.let { acc.name = it }
                                    val args = fn.optString("arguments", "")
                                    if (args.isNotEmpty() && args != "null") acc.args.append(args)
                                }
                                sawOutput = true
                            }
                        }
                    }
                    true
                }
            } catch (e: Exception) {
                failure = e.message ?: "Network error"
            }

            if (sawOutput && failure == null) {
                for ((_, acc) in calls) {
                    if (acc.name.isBlank()) continue
                    val args = acc.args.toString().ifBlank { "{}" }
                    val id = acc.id.ifBlank { "call_${java.util.UUID.randomUUID().toString().take(8)}" }
                    emit(StreamEvent(type = "tool_call", toolCall = ToolCall(id, acc.name, args)))
                }
                emit(StreamEvent(type = "finish", finishReason = if (calls.isEmpty()) "stop" else "tool_calls"))
                delivered = true
                break
            }
            if (sawOutput) {
                emit(StreamEvent(type = "finish", finishReason = "stop"))
                delivered = true
                break
            }
            lastError = failure ?: "Empty response"
            // Only fall back from native tools to text protocol if tools were likely rejected (HTTP 400/422)
            if (!nativeTools || (!lastError.contains("400") && !lastError.contains("422") && !lastError.contains("tool", ignoreCase = true))) {
                break
            }
        }

        if (!delivered) {
            emit(StreamEvent(type = "error", error = "${config.name}: $lastError"))
        }
    }.flowOn(Dispatchers.IO)

    private fun buildHeaders(config: ProviderConfig): Map<String, String> =
        AiHttpClient.buildRequestHeaders(config)

    private fun buildBody(
        model: String,
        messages: List<AiMessage>,
        tools: List<ToolDefinition>?,
        nativeTools: Boolean,
        settings: AiGenerationSettings,
        useStreaming: Boolean = true
    ): JSONObject {
        val arr = JSONArray()
        val textTools = tools != null && !nativeTools
        var systemDone = false

        for (m in messages) {
            when (m.role.lowercase()) {
                "system" -> {
                    val extra = if (textTools && !systemDone) "\n\n" + TextToolProtocol.instructions(tools!!) else ""
                    systemDone = true
                    arr.put(JSONObject().put("role", "system").put("content", m.content + extra))
                }
                "assistant" -> {
                    if (m.toolCalls.isNotEmpty() && nativeTools) {
                        val calls = JSONArray()
                        for (c in m.toolCalls) {
                            calls.put(
                                JSONObject().put("id", c.id).put("type", "function")
                                    .put("function", JSONObject().put("name", c.name).put("arguments", c.arguments))
                            )
                        }
                        arr.put(JSONObject().put("role", "assistant").put("content", m.content).put("tool_calls", calls))
                    } else if (m.toolCalls.isNotEmpty()) {
                        val blocks = m.toolCalls.joinToString("\n") { TextToolProtocol.block(it) }
                        arr.put(JSONObject().put("role", "assistant").put("content", (m.content + "\n" + blocks).trim()))
                    } else if (m.content.isNotBlank()) {
                        arr.put(JSONObject().put("role", "assistant").put("content", m.content))
                    }
                }
                "tool" -> {
                    if (nativeTools) {
                        arr.put(
                            JSONObject().put("role", "tool")
                                .put("tool_call_id", m.toolCallId ?: "")
                                .put("content", m.content)
                        )
                    } else {
                        arr.put(JSONObject().put("role", "user").put("content", "TOOL_RESULT ${m.name ?: ""}:\n${m.content}"))
                    }
                }
                else -> arr.put(JSONObject().put("role", "user").put("content", m.content))
            }
        }

        val finalMessages = if (textTools && !systemDone) {
            JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", TextToolProtocol.instructions(tools!!)))
                for (i in 0 until arr.length()) put(arr.get(i))
            }
        } else {
            arr
        }

        val lowerModel = model.lowercase()
        val isOpenAiReasoning = lowerModel.startsWith("o1") || lowerModel.startsWith("o3") ||
            lowerModel.startsWith("o4") || lowerModel.startsWith("gpt-5")

        val body = JSONObject()
            .put("model", model)
            .put("messages", finalMessages)
            .put("stream", useStreaming)

        if (isOpenAiReasoning) {
            body.put("max_completion_tokens", settings.maxTokens)
            if (settings.reasoningEffort in listOf("low", "medium", "high")) {
                body.put("reasoning_effort", settings.reasoningEffort)
            }
        } else {
            body.put("max_tokens", settings.maxTokens)
            body.put("temperature", settings.temperature.toDouble())
            if (settings.topP < 0.999f) {
                body.put("top_p", settings.topP.toDouble())
            }
        }

        if (nativeTools && !tools.isNullOrEmpty()) {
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
                val params = JSONObject()
                    .put("type", "object")
                    .put("properties", props)
                    .put("required", required)
                specs.put(
                    JSONObject().put("type", "function").put(
                        "function",
                        JSONObject().put("name", t.name).put("description", t.description).put("parameters", params)
                    )
                )
            }
            body.put("tools", specs).put("tool_choice", "auto")
        }

        return body
    }

    private fun firstText(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val v = obj.optString(k, "")
                if (v.isNotEmpty()) return v
            }
        }
        return ""
    }

    private class ToolAcc {
        var id: String = ""
        var name: String = ""
        val args = StringBuilder()
    }

    companion object {
        private const val TAG = "OpenAiCompatProvider"
    }
}
