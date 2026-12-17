package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection

/**
 * First-class OpenAI Responses API (/responses) client.
 * Supports OpenAI o3/o4/gpt-5/codex, Azure OpenAI Responses, OpenRouter Responses, xAI Responses,
 * and any custom gateway exposing the /responses wire protocol.
 */
class OpenAiResponsesProvider : AiProvider {
    override val protocol: ProviderProtocol = ProviderProtocol.OPENAI_RESPONSES

    override fun chatStream(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig,
        settings: AiGenerationSettings,
        tools: List<ToolDefinition>?
    ): Flow<StreamEvent> = flow {
        val toolList = tools.orEmpty()
        val systemPrompt = messages.filter { it.role == "system" }
            .joinToString("\n\n") { it.content }
            .ifBlank { null }
        if (config.requiresApiKey && config.apiKey.isBlank()) {
            emit(StreamEvent(type = "error", error = "${config.name}: API key is required. Configure it in AI Providers."))
            return@flow
        }

        val url = runCatching {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = config.baseUrl,
                customPath = config.chatPath,
                defaultPath = "/responses",
                queryParams = config.queryParams
            )
        }.getOrElse {
            emit(StreamEvent(type = "error", error = "${config.name}: ${it.message ?: "Invalid endpoint URL"}"))
            return@flow
        }
        val headers = AiHttpClient.buildRequestHeaders(config)
        val useNativeTools = config.sendTools && settings.enableTools && toolList.isNotEmpty()
        val effectiveSystem = if (!useNativeTools && settings.enableTools && toolList.isNotEmpty()) {
            TextToolProtocol.injectToolsIntoSystemPrompt(systemPrompt, toolList)
        } else {
            systemPrompt
        }

        val inputArray = JSONArray()
        for (msg in messages) {
            when (msg.role) {
                "system" -> Unit
                "tool" -> {
                    if (useNativeTools && !msg.toolCallId.isNullOrBlank()) {
                        inputArray.put(JSONObject().apply {
                            put("type", "function_call_output")
                            put("call_id", msg.toolCallId)
                            put("output", msg.content)
                        })
                    } else {
                        inputArray.put(JSONObject().apply {
                            put("role", "user")
                            put("content", "[Tool Result: ${msg.name ?: "tool"}]\n${msg.content}")
                        })
                    }
                }
                "assistant" -> {
                    if (msg.content.isNotBlank()) {
                        inputArray.put(JSONObject().apply {
                            put("role", "assistant")
                            put("content", msg.content)
                        })
                    }
                    if (useNativeTools && msg.toolCalls.isNotEmpty()) {
                        for (tc in msg.toolCalls) {
                            inputArray.put(JSONObject().apply {
                                put("type", "function_call")
                                put("call_id", tc.id)
                                put("name", tc.name)
                                put("arguments", tc.arguments.ifBlank { "{}" })
                            })
                        }
                    }
                }
                else -> {
                    inputArray.put(JSONObject().apply {
                        put("role", msg.role)
                        put("content", msg.content)
                    })
                }
            }
        }

        val isReasoningModel = looksLikeReasoningModel(model)
        val body = JSONObject().apply {
            put("model", model)
            put("input", inputArray)
            put("stream", config.useStreaming)
            if (!effectiveSystem.isNullOrBlank()) {
                put("instructions", effectiveSystem)
            }
            if (settings.maxTokens > 0) {
                put("max_output_tokens", settings.maxTokens)
            }
            if (!isReasoningModel) {
                put("temperature", settings.temperature.toDouble())
                if (settings.topP < 0.999f) {
                    put("top_p", settings.topP.toDouble())
                }
            }
            if (settings.reasoningEffort != "none") {
                put("reasoning", JSONObject().apply {
                    put("effort", settings.reasoningEffort)
                    put("summary", "auto")
                })
            }
            if (useNativeTools) {
                put("tools", buildResponsesTools(toolList))
                put("tool_choice", "auto")
            }
        }
        AiHttpClient.mergeExtraBody(body, config.extraBodyJson)

        var connection: HttpURLConnection? = null
        try {
            connection = AiHttpClient.postJson(
                url = url,
                body = body,
                headers = headers,
                acceptHeader = if (config.useStreaming) "text/event-stream, application/json" else "application/json"
            )
            val code = connection.responseCode
            if (code !in 200..299) {
                val errBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()
                }.getOrNull()
                emit(StreamEvent(type = "error", error = "${config.name}: ${AiHttpClient.extractHttpError(code, errBody)}"))
                return@flow
            }

            if (!config.useStreaming) {
                val rawText = AiHttpClient.readFullResponseText(connection)
                val parsed = JSONObject(rawText)
                val fullContent = StringBuilder()
                val fullThinking = StringBuilder()
                val toolCalls = mutableListOf<ToolCall>()

                val outputText = parsed.optString("output_text", "")
                if (outputText.isNotEmpty()) fullContent.append(outputText)

                val output = parsed.optJSONArray("output")
                if (output != null) {
                    for (i in 0 until output.length()) {
                        val item = output.optJSONObject(i) ?: continue
                        when (item.optString("type")) {
                            "message" -> {
                                if (outputText.isEmpty()) {
                                    val parts = item.optJSONArray("content")
                                    if (parts != null) {
                                        for (j in 0 until parts.length()) {
                                            val part = parts.optJSONObject(j) ?: continue
                                            val text = part.optString("text", "")
                                            if (text.isNotEmpty()) fullContent.append(text)
                                        }
                                    }
                                }
                            }
                            "reasoning" -> {
                                val summaries = item.optJSONArray("summary")
                                if (summaries != null) {
                                    for (j in 0 until summaries.length()) {
                                        val s = summaries.optJSONObject(j)?.optString("text", "").orEmpty()
                                        if (s.isNotEmpty()) {
                                            if (fullThinking.isNotEmpty()) fullThinking.append("\n")
                                            fullThinking.append(s)
                                        }
                                    }
                                }
                            }
                            "function_call" -> {
                                val callId = item.optString("call_id", item.optString("id", "call_${toolCalls.size}"))
                                val name = item.optString("name", "")
                                val args = item.optString("arguments", "{}")
                                if (name.isNotBlank()) {
                                    toolCalls.add(ToolCall(id = callId, name = name, arguments = args))
                                }
                            }
                        }
                    }
                }
                if (fullThinking.isNotEmpty()) {
                    emit(StreamEvent(type = "thinking", thinking = fullThinking.toString(), fullThinking = fullThinking.toString()))
                }
                if (fullContent.isNotEmpty()) {
                    emit(StreamEvent(type = "content", text = fullContent.toString(), fullContent = fullContent.toString()))
                }
                val usage = parseResponsesUsage(parsed.optJSONObject("usage"))
                emit(StreamEvent(
                    type = "done",
                    fullContent = fullContent.toString(),
                    fullThinking = fullThinking.toString().ifBlank { null },
                    toolCalls = toolCalls.ifEmpty { null },
                    usage = usage
                ))
                return@flow
            }

            // Streaming SSE path
            val fullContent = StringBuilder()
            val fullThinking = StringBuilder()
            val pendingCallsByItemId = LinkedHashMap<String, MutableToolCall>()
            val pendingEvents = mutableListOf<StreamEvent>()
            var usage: TokenUsage? = null
            var streamError: String? = null

            AiHttpClient.readSseEvents(connection) { eventType, data ->
                if (data == "[DONE]") return@readSseEvents
                val json = runCatching { JSONObject(data) }.getOrNull() ?: return@readSseEvents
                val type = json.optString("type").ifBlank { eventType.orEmpty() }

                when (type) {
                    "response.output_text.delta" -> {
                        val delta = json.optString("delta", "")
                        if (delta.isNotEmpty()) {
                            fullContent.append(delta)
                            pendingEvents.add(StreamEvent(type = "content", text = delta, fullContent = fullContent.toString()))
                        }
                    }
                    "response.reasoning_summary_text.delta", "response.reasoning_text.delta" -> {
                        val delta = json.optString("delta", "")
                        if (delta.isNotEmpty()) {
                            fullThinking.append(delta)
                            pendingEvents.add(StreamEvent(type = "thinking", thinking = delta, fullThinking = fullThinking.toString()))
                        }
                    }
                    "response.output_item.added" -> {
                        val item = json.optJSONObject("item") ?: return@readSseEvents
                        if (item.optString("type") == "function_call") {
                            val itemId = item.optString("id", "item_${pendingCallsByItemId.size}")
                            val callId = item.optString("call_id", itemId)
                            val name = item.optString("name", "")
                            val args = item.optString("arguments", "")
                            val entry = pendingCallsByItemId.getOrPut(itemId) { MutableToolCall(id = callId, name = name) }
                            if (callId.isNotBlank()) entry.id = callId
                            if (name.isNotBlank()) entry.name = name
                            if (args.isNotEmpty()) entry.arguments.append(args)
                        }
                    }
                    "response.function_call_arguments.delta" -> {
                        val itemId = json.optString("item_id", "")
                        val delta = json.optString("delta", "")
                        if (delta.isNotEmpty()) {
                            val entry = pendingCallsByItemId.getOrPut(itemId) { MutableToolCall(id = itemId) }
                            entry.arguments.append(delta)
                        }
                    }
                    "response.function_call_arguments.done" -> {
                        val itemId = json.optString("item_id", "")
                        val fullArgs = json.optString("arguments", "")
                        val name = json.optString("name", "")
                        val entry = pendingCallsByItemId.getOrPut(itemId) { MutableToolCall(id = itemId) }
                        if (name.isNotBlank()) entry.name = name
                        if (fullArgs.isNotEmpty()) {
                            entry.arguments.setLength(0)
                            entry.arguments.append(fullArgs)
                        }
                    }
                    "response.output_item.done" -> {
                        val item = json.optJSONObject("item") ?: return@readSseEvents
                        if (item.optString("type") == "function_call") {
                            val itemId = item.optString("id", "")
                            val callId = item.optString("call_id", itemId)
                            val name = item.optString("name", "")
                            val args = item.optString("arguments", "")
                            val entry = pendingCallsByItemId.getOrPut(itemId) { MutableToolCall(id = callId, name = name) }
                            if (callId.isNotBlank()) entry.id = callId
                            if (name.isNotBlank()) entry.name = name
                            if (args.isNotEmpty()) {
                                entry.arguments.setLength(0)
                                entry.arguments.append(args)
                            }
                        }
                    }
                    "response.completed" -> {
                        val respObj = json.optJSONObject("response")
                        usage = parseResponsesUsage(respObj?.optJSONObject("usage"))
                    }
                    "response.failed", "error" -> {
                        val errObj = json.optJSONObject("error")
                            ?: json.optJSONObject("response")?.optJSONObject("error")
                        streamError = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                            ?: json.optString("message", "Responses API stream error")
                    }
                }
            }

            for (ev in pendingEvents) emit(ev)
            if (streamError != null) {
                emit(StreamEvent(type = "error", error = "${config.name}: $streamError"))
                return@flow
            }
            val finalToolCalls = pendingCallsByItemId.values
                .filter { it.name.isNotBlank() }
                .mapIndexed { idx, tc ->
                    ToolCall(
                        id = tc.id.ifBlank { "call_$idx" },
                        name = tc.name,
                        arguments = tc.arguments.toString().ifBlank { "{}" }
                    )
                }
            emit(StreamEvent(
                type = "done",
                fullContent = fullContent.toString(),
                fullThinking = fullThinking.toString().ifBlank { null },
                toolCalls = finalToolCalls.ifEmpty { null },
                usage = usage
            ))
        } catch (e: Exception) {
            emit(StreamEvent(type = "error", error = "${config.name}: ${e.message ?: "Request failed"}"))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>> {
        val url = runCatching {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = config.baseUrl,
                customPath = config.modelsPath,
                defaultPath = "/models",
                queryParams = config.queryParams
            )
        }.getOrElse { return Result.failure(it) }
        val headers = AiHttpClient.buildRequestHeaders(config)
        return AiHttpClient.getJson(url, headers).map { json ->
            val data = json.optJSONArray("data") ?: json.optJSONArray("models") ?: JSONArray()
            val out = mutableListOf<ProviderModel>()
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifBlank { obj.optString("name", "") }
                if (id.isBlank()) continue
                val label = obj.optString("name", "").ifBlank { id }
                val ctxLen = obj.optInt("context_length", obj.optInt("context_window", 0))
                val ctxStr = if (ctxLen > 0) "${ctxLen / 1000}K" else ""
                out.add(ProviderModel(
                    id = id,
                    label = label,
                    providerId = config.id,
                    thinking = looksLikeReasoningModel(id),
                    nativeTools = true,
                    context = ctxStr
                ))
            }
            out.sortedBy { it.label.lowercase() }
        }
    }

    private fun buildResponsesTools(tools: List<ToolDefinition>): JSONArray {
        val arr = JSONArray()
        for (tool in tools) {
            val props = JSONObject()
            val required = JSONArray()
            for ((paramName, param) in tool.parameters) {
                val prop = JSONObject().apply {
                    put("type", param.type)
                    put("description", param.description)
                    if (!param.enum.isNullOrEmpty()) {
                        put("enum", JSONArray(param.enum))
                    }
                }
                props.put(paramName, prop)
                if (param.required) required.put(paramName)
            }
            arr.put(JSONObject().apply {
                put("type", "function")
                put("name", tool.name)
                put("description", tool.description)
                put("parameters", JSONObject().apply {
                    put("type", "object")
                    put("properties", props)
                    if (required.length() > 0) put("required", required)
                })
            })
        }
        return arr
    }

    private fun parseResponsesUsage(obj: JSONObject?): TokenUsage? {
        if (obj == null) return null
        val input = obj.optInt("input_tokens", obj.optInt("prompt_tokens", 0))
        val output = obj.optInt("output_tokens", obj.optInt("completion_tokens", 0))
        val total = obj.optInt("total_tokens", input + output)
        return TokenUsage(promptTokens = input, completionTokens = output, totalTokens = total)
    }

    private fun looksLikeReasoningModel(model: String): Boolean {
        val m = model.lowercase()
        return m.startsWith("o1") || m.startsWith("o3") || m.startsWith("o4") ||
            m.contains("gpt-5") || m.contains("codex") || m.contains("reasoner") || m.contains("r1")
    }

    private class MutableToolCall(
        var id: String = "",
        var name: String = "",
        val arguments: StringBuilder = StringBuilder()
    )
}
