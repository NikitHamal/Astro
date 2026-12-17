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
        val url = runCatching {
            AiHttpClient.resolveEndpointUrl(
                baseUrl = config.baseUrl,
                customPath = config.chatPath,
                defaultPath = "/api/chat",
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

        val msgArray = JSONArray()
        if (!effectiveSystem.isNullOrBlank()) {
            msgArray.put(JSONObject().apply {
                put("role", "system")
                put("content", effectiveSystem)
            })
        }
        for (msg in messages) {
            if (msg.role == "system") continue
            msgArray.put(JSONObject().apply {
                put("role", msg.role)
                put("content", msg.content)
            })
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

            val fullContent = StringBuilder()
            val fullThinking = StringBuilder()
            val toolCalls = mutableListOf<ToolCall>()
            val pendingEvents = mutableListOf<StreamEvent>()
            var usage: TokenUsage? = null

            fun handleChunk(json: JSONObject) {
                val msgObj = json.optJSONObject("message")
                if (msgObj != null) {
                    val thinking = msgObj.optString("thinking", "")
                    if (thinking.isNotEmpty()) {
                        fullThinking.append(thinking)
                        pendingEvents.add(StreamEvent(type = "thinking", thinking = thinking, fullThinking = fullThinking.toString()))
                    }
                    val content = msgObj.optString("content", "")
                    if (content.isNotEmpty()) {
                        fullContent.append(content)
                        pendingEvents.add(StreamEvent(type = "content", text = content, fullContent = fullContent.toString()))
                    }
                    val tcs = msgObj.optJSONArray("tool_calls")
                    if (tcs != null) {
                        for (i in 0 until tcs.length()) {
                            val fn = tcs.optJSONObject(i)?.optJSONObject("function") ?: continue
                            val name = fn.optString("name", "")
                            val args = fn.opt("arguments")?.toString() ?: "{}"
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
            }

            if (config.useStreaming) {
                AiHttpClient.readNdjsonLines(connection) { line ->
                    runCatching { JSONObject(line) }.getOrNull()?.let(::handleChunk)
                }
            } else {
                val raw = AiHttpClient.readFullResponseText(connection)
                handleChunk(JSONObject(raw))
            }

            for (ev in pendingEvents) emit(ev)
            emit(StreamEvent(
                type = "done",
                fullContent = fullContent.toString(),
                fullThinking = fullThinking.toString().ifBlank { null },
                toolCalls = toolCalls.ifEmpty { null },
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
                defaultPath = "/api/tags",
                queryParams = config.queryParams
            )
        }.getOrElse { return Result.failure(it) }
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
