package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection

/**
 * Native Ollama client using /api/chat (NDJSON streaming + non-streaming) and /api/tags model discovery.
 * Supports thinking models (message.thinking) and native tool calling.
 */
class OllamaNativeProvider : AiProvider {
    override val protocol: ProviderProtocol = ProviderProtocol.OLLAMA_NATIVE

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
        val url = AiHttpClient.resolveEndpointUrl(
            baseUrl = config.baseUrl,
            customPath = config.chatPath,
            defaultPath = "/api/chat",
            queryParams = config.queryParams
        )
        val headers = AiHttpClient.buildRequestHeaders(config)
        val useNativeTools = config.sendTools && settings.enableTools && toolList.isNotEmpty()
        val effectiveSystem = if (!useNativeTools && settings.enableTools && toolList.isNotEmpty()) {
            TextToolProtocol.injectToolsIntoSystemPrompt(systemPrompt, toolList)
        } else {
            systemPrompt
        }

        val msgArray = JSONArray()
        if (!effectiveSystem.isNullOrBlank()) {
            msgArray.put(JSONObject().apply {
                put("role", "system")
                put("content", effectiveSystem)
            })
        }
        for (msg in messages) {
            when (msg.role.lowercase()) {
                "system" -> continue
                "assistant" -> {
                    if (msg.toolCalls.isNotEmpty() && useNativeTools) {
                        val calls = JSONArray()
                        for (tc in msg.toolCalls) {
                            val argsObj = runCatching { JSONObject(tc.arguments.ifBlank { "{}" }) }
                                .getOrElse { JSONObject() }
                            calls.put(JSONObject().apply {
                                put("function", JSONObject().apply {
                                    put("name", tc.name)
                                    put("arguments", argsObj)
                                })
                            })
                        }
                        msgArray.put(JSONObject().apply {
                            put("role", "assistant")
                            put("content", msg.content)
                            put("tool_calls", calls)
                        })
                    } else if (msg.toolCalls.isNotEmpty()) {
                        val blocks = msg.toolCalls.joinToString("\n") { TextToolProtocol.block(it) }
                        msgArray.put(JSONObject().apply {
                            put("role", "assistant")
                            put("content", (msg.content + "\n" + blocks).trim())
                        })
                    } else if (msg.content.isNotBlank()) {
                        msgArray.put(JSONObject().apply {
                            put("role", "assistant")
                            put("content", msg.content)
                        })
                    }
                }
                "tool" -> {
                    if (useNativeTools) {
                        msgArray.put(JSONObject().apply {
                            put("role", "tool")
                            put("content", msg.content)
                            if (!msg.name.isNullOrBlank()) {
                                put("tool_name", msg.name)
                            }
                        })
                    } else {
                        msgArray.put(JSONObject().apply {
                            put("role", "user")
                            put("content", "TOOL_RESULT ${msg.name ?: ""}:\n${msg.content}")
                        })
                    }
                }
                else -> {
                    msgArray.put(JSONObject().apply {
                        put("role", msg.role)
                        put("content", msg.content)
                    })
                }
            }
        }

        val body = JSONObject().apply {
            put("model", model)
            put("messages", msgArray)
            put("stream", config.useStreaming)
            put("options", JSONObject().apply {
                put("temperature", settings.temperature.toDouble())
                put("top_p", settings.topP.toDouble())
                if (settings.maxTokens > 0) put("num_predict", settings.maxTokens)
            })
            if (useNativeTools) {
                val toolArr = JSONArray()
                for (tool in toolList) {
                    val props = JSONObject()
                    val req = JSONArray()
                    for ((k, p) in tool.parameters) {
                        props.put(k, JSONObject().apply {
                            put("type", p.type)
                            put("description", p.description)
                            if (!p.enum.isNullOrEmpty()) put("enum", JSONArray(p.enum))
                        })
                        if (p.required) req.put(k)
                    }
                    toolArr.put(JSONObject().apply {
                        put("type", "function")
                        put("function", JSONObject().apply {
                            put("name", tool.name)
                            put("description", tool.description)
                            put("parameters", JSONObject().apply {
                                put("type", "object")
                                put("properties", props)
                                if (req.length() > 0) put("required", req)
                            })
                        })
                    })
                }
                put("tools", toolArr)
            }
        }
        AiHttpClient.mergeExtraBody(body, config.extraBodyJson)

        var connection: HttpURLConnection? = null
        try {
            connection = AiHttpClient.postJson(
                url = url,
                body = body,
                headers = headers,
                acceptHeader = "application/x-ndjson, application/json"
            )
            val code = connection.responseCode
            if (code !in 200..299) {
                val errBody = runCatching {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()
                }.getOrNull()
                emit(StreamEvent(type = "error", error = "${config.name}: ${AiHttpClient.extractHttpError(code, errBody)}"))
                return@flow
            }

            val toolCalls = mutableListOf<ToolCall>()
            var usage: TokenUsage? = null
            var streamError: String? = null

            suspend fun handleChunk(json: JSONObject): Boolean {
                val err = json.optString("error", "")
                if (err.isNotBlank()) {
                    streamError = err
                    return false
                }
                val msgObj = json.optJSONObject("message")
                if (msgObj != null) {
                    val thinking = msgObj.optString("thinking", "")
                    if (thinking.isNotEmpty()) {
                        emit(StreamEvent(type = "thinking", text = thinking, thinking = thinking))
                    }
                    val content = msgObj.optString("content", "")
                    if (content.isNotEmpty()) {
                        emit(StreamEvent(type = "content", text = content))
                    }
                    val tcs = msgObj.optJSONArray("tool_calls")
                    if (tcs != null) {
                        for (i in 0 until tcs.length()) {
                            val fn = tcs.optJSONObject(i)?.optJSONObject("function") ?: continue
                            val name = fn.optString("name", "")
                            val args = fn.opt("arguments")?.toString()?.ifBlank { "{}" } ?: "{}"
                            if (name.isNotBlank()) {
                                toolCalls.add(ToolCall(id = "ollama_${toolCalls.size}", name = name, arguments = args))
                            }
                        }
                    }
                }
                if (json.optBoolean("done", false)) {
                    val prompt = json.optInt("prompt_eval_count", 0)
                    val eval = json.optInt("eval_count", 0)
                    if (prompt > 0 || eval > 0) {
                        usage = TokenUsage(promptTokens = prompt, completionTokens = eval, totalTokens = prompt + eval)
                    }
                }
                return true
            }

            if (config.useStreaming) {
                AiHttpClient.readNdjsonLines(connection) { line ->
                    val json = runCatching { JSONObject(line) }.getOrNull() ?: return@readNdjsonLines true
                    handleChunk(json)
                }
            } else {
                val raw = AiHttpClient.readFullResponseText(connection)
                handleChunk(JSONObject(raw))
            }

            if (streamError != null) {
                emit(StreamEvent(type = "error", error = "${config.name}: $streamError"))
                return@flow
            }
            for (tc in toolCalls) {
                emit(StreamEvent(type = "tool_call", toolCall = tc))
            }
            emit(StreamEvent(
                type = "finish",
                finishReason = if (toolCalls.isEmpty()) "stop" else "tool_calls",
                usage = usage
            ))
        } catch (e: Exception) {
            emit(StreamEvent(type = "error", error = "${config.name}: ${e.message ?: "Request failed"}"))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun fetchModels(config: ProviderConfig): Result<List<ProviderModel>> {
        val url = AiHttpClient.resolveEndpointUrl(
            baseUrl = config.baseUrl,
            customPath = config.modelsPath,
            defaultPath = "/api/tags",
            queryParams = config.queryParams
        )
        val headers = AiHttpClient.buildRequestHeaders(config)
        return AiHttpClient.getJson(url, headers).map { json ->
            val models = json.optJSONArray("models") ?: JSONArray()
            val out = mutableListOf<ProviderModel>()
            for (i in 0 until models.length()) {
                val obj = models.optJSONObject(i) ?: continue
                val id = obj.optString("name", "").ifBlank { obj.optString("model", "") }
                if (id.isBlank()) continue
                out.add(ProviderModel(
                    id = id,
                    label = id,
                    providerId = config.id,
                    thinking = id.contains("r1", ignoreCase = true) || id.contains("qwq", ignoreCase = true) || id.contains("thinking", ignoreCase = true),
                    nativeTools = true
                ))
            }
            out.sortedBy { it.label.lowercase() }
        }
    }
}
