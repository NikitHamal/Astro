package com.jyotish.sakha.data.ai.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

class QwenProvider : AiProvider {
    override val id = AiProvider.QWEN
    override val name = "Qwen"
    override val isStreamingSupported = true
    override val isThinkingSupported = true
    override val isToolCallSupported = true

    private var chatId: String? = null
    private var parentId: String? = null

    companion object {
        private const val BASE_URL = "https://chat.qwen.ai"
        private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"

        val MODELS = listOf(
            ProviderModel("qwen3.8-max", "Qwen 3.8 Max", AiProvider.QWEN),
            ProviderModel("qwen3.7-max", "Qwen 3.7 Max", AiProvider.QWEN),
            ProviderModel("qwen3.7-plus", "Qwen 3.7 Plus", AiProvider.QWEN),
            ProviderModel("qwen3.6-plus", "Qwen 3.6 Plus", AiProvider.QWEN),
            ProviderModel("qwen3.6-plus-2026-04-02", "Qwen 3.6 Plus (2026-04-02)", AiProvider.QWEN),
            ProviderModel("qwen3.5-plus", "Qwen 3.5 Plus", AiProvider.QWEN),
            ProviderModel("qwen3-max", "Qwen 3 Max", AiProvider.QWEN),
            ProviderModel("qwen-plus", "Qwen Plus", AiProvider.QWEN),
            ProviderModel("qwen-flash", "Qwen Flash", AiProvider.QWEN),
            ProviderModel("qwen3-coder-plus", "Qwen 3 Coder Plus", AiProvider.QWEN),
            ProviderModel("qwen3-coder-flash", "Qwen 3 Coder Flash", AiProvider.QWEN)
        )

        private val KNOWN_IDS = MODELS.map { it.id }.toSet()

        private val TOOL_CALL_RE = Regex("""««TOOL_CALL»»\s*(\{[\s\S]+?\})\s*««/TOOL_CALL»»""", RegexOption.DOT_MATCHES_ALL)
        private val TOOL_CALL_OPEN_RE = Regex("""««TOOL_CALL»»\s*(\{[\s\S]+?\})\s*$""", RegexOption.MULTILINE)
        private val ALT_TOOL_CALL_RE = Regex("""<tool_code>\s*(\{[\s\S]+?\})\s*</tool_code>""", RegexOption.DOT_MATCHES_ALL)
        private val TOOL_RESULT_RE = Regex("""<tool_result[^>]*>.*?</tool_result>""", RegexOption.DOT_MATCHES_ALL)
    }

    override suspend fun getModels(): List<ProviderModel> = MODELS

    override suspend fun chat(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?,
        tools: List<ToolDefinition>?
    ): AiMessage {
        val result = StringBuilder()
        var thinking = ""
        val allToolCalls = mutableListOf<ToolCall>()
        var finishReason: String? = null

        chatStream(messages, model, config, tools).collect { event ->
            when (event.type) {
                "content" -> result.append(event.text ?: "")
                "thinking" -> thinking += (event.text ?: "")
                "tool_call" -> event.toolCall?.let { allToolCalls.add(it) }
                "finish" -> finishReason = event.finishReason
                "error" -> throw RuntimeException(event.error ?: "Unknown error")
            }
        }

        return AiMessage(
            role = "assistant",
            content = result.toString().trim(),
            toolCalls = allToolCalls,
            thinking = thinking.ifBlank { null }
        )
    }

    override suspend fun chatStream(
        messages: List<AiMessage>,
        model: String,
        config: ProviderConfig?,
        tools: List<ToolDefinition>?
    ): Flow<StreamEvent> = flow {
        val resolvedModel = resolveModel(model)
        val toolDefs = tools ?: emptyList()
        val systemPrompt = buildSystemPrompt(toolDefs)
        val fullPrompt = buildPrompt(systemPrompt, messages)

        val featureConfig = JSONObject().apply {
            put("auto_thinking", true)
            put("thinking_mode", "Auto")
            put("thinking_enabled", true)
            put("output_schema", "phase")
            put("research_mode", "normal")
            put("auto_search", false)
        }

        var attempt = 0
        val maxAttempts = 3
        var success = false

        val fingerprint = QwenCookieGenerator.generateFingerprint()
        val midtoken = QwenCookieGenerator.fetchMidtoken()

        while (attempt < maxAttempts && !success) {
            attempt++
            var currentChatId = chatId ?: createNewChat(resolvedModel, fingerprint, midtoken)
            if (chatId == null) chatId = currentChatId

            val payload = buildMsgPayload(currentChatId, resolvedModel, fullPrompt, parentId, featureConfig)

            val cookieMap = QwenCookieGenerator.generateCookies(fingerprint)
            val ssxmodItna = cookieMap["ssxmod_itna"] ?: ""
            val ssxmodItna2 = cookieMap["ssxmod_itna2"] ?: ""
            val bxUa = QwenCookieGenerator.generateBxUa(fingerprint)

            val url = URL("$BASE_URL/api/v2/chat/completions?chat_id=$currentChatId")
            val connection = url.openConnection() as HttpURLConnection

            connection.apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "text/event-stream")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
                setRequestProperty("Origin", BASE_URL)
                setRequestProperty("Referer", "$BASE_URL/")
                setRequestProperty("sec-ch-ua", "\"Google Chrome\";v=\"141\", \"Chromium\";v=\"141\", \"Not.A/Brand\";v=\"99\"")
                setRequestProperty("sec-ch-ua-mobile", "?0")
                setRequestProperty("sec-ch-ua-platform", "\"Windows\"")
                setRequestProperty("sec-fetch-dest", "empty")
                setRequestProperty("sec-fetch-mode", "cors")
                setRequestProperty("sec-fetch-site", "same-origin")
                setRequestProperty("x-requested-with", "XMLHttpRequest")
                setRequestProperty("x-source", "web")

                setRequestProperty("Cookie", "ssxmod_itna=$ssxmodItna; ssxmod_itna2=$ssxmodItna2")
                if (bxUa.isNotEmpty()) {
                    setRequestProperty("bx-ua", bxUa)
                }
                if (!midtoken.isNullOrBlank()) {
                    setRequestProperty("bx-umidtoken", midtoken)
                    setRequestProperty("bx-v", "2.5.31")
                }
                doOutput = true
            }

            try {
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }

                val responseCode = connection.responseCode
                if (responseCode != 200) {
                    val errorBody = connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText() ?: "HTTP $responseCode"
                    connection.disconnect()
                    if (attempt >= maxAttempts) {
                        emit(StreamEvent(type = "error", error = "Qwen API error: $responseCode - $errorBody"))
                        return@flow
                    }
                    resetSession()
                    kotlinx.coroutines.delay(1000L * attempt)
                    continue
                }

                val inputStream = connection.inputStream
                val fullAnswerText = StringBuilder()
                val fullThinkingText = StringBuilder()
                val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
                var currentFcName = ""
                var currentFcArgs = ""
                var currentFcId = ""
                var seenFunctionCallDeltas = false
                var functionCallYielded = false
                var hasAnyContent = false
                var capturedParentId: String? = null
                var finishEventEmitted = false

                try {
                    var line: String? = null
                    while (reader.readLine()?.also { line = it } != null) {
                        val lineStr = line ?: continue
                        if (!lineStr.startsWith("data: ")) continue
                        val data = lineStr.removePrefix("data: ").trim()
                        if (data == "[DONE]") break

                        val chunk = try { JSONObject(data) } catch (_: Exception) { continue }

                        if (chunk.has("response.created")) {
                            val respId = chunk.optJSONObject("response.created")?.optString("response_id")
                            if (respId != null) capturedParentId = respId
                        } else if (chunk.has("id") && !chunk.has("choices")) {
                            val respId = chunk.optString("id", "")
                            if (respId.isNotEmpty()) capturedParentId = respId
                            continue
                        }

                        val choices = chunk.optJSONArray("choices") ?: continue
                        if (choices.length() == 0) continue
                        val choice = choices.optJSONObject(0) ?: continue
                        val delta = choice.optJSONObject("delta") ?: continue
                        val phase = delta.optString("phase", "")
                        val content = delta.optString("content", "")
                        val reasoningContent = delta.optString("reasoning_content", "")
                        val finishReasonStr = choice.optString("finish_reason", "")

                        val fcObj = delta.optJSONObject("function_call")
                        val fcNameDelta = delta.optString("name", "")
                        val fcIdDelta = delta.optString("function_id", "")

                        if (content.isNotEmpty()) {
                            if (phase == "think" || phase == "web_search") {
                                fullThinkingText.append(content)
                                hasAnyContent = true
                                emit(StreamEvent(type = "thinking", text = content, fullThinking = fullThinkingText.toString()))
                            } else {
                                fullAnswerText.append(content)
                                hasAnyContent = true
                                val cleanFull = stripToolCode(fullAnswerText.toString())
                                emit(StreamEvent(type = "content", text = content, fullContent = cleanFull))
                            }
                        }

                        if (reasoningContent.isNotEmpty()) {
                            fullThinkingText.append(reasoningContent)
                            hasAnyContent = true
                            emit(StreamEvent(type = "thinking", text = reasoningContent, fullThinking = fullThinkingText.toString()))
                        }

                        if (fcObj != null) {
                            val fcName = fcObj.optString("name", "")
                            val fcArgs = fcObj.optString("arguments", "")
                            if (fcName.isNotEmpty()) currentFcName = fcName
                            if (fcArgs.isNotEmpty()) currentFcArgs += fcArgs
                            if (fcIdDelta.isNotEmpty()) currentFcId = fcIdDelta
                            seenFunctionCallDeltas = true
                        }

                        if (fcNameDelta.isNotEmpty() && fcIdDelta.isNotEmpty() && delta.has("extra")) {
                            if (currentFcName.isNotEmpty() && currentFcArgs.isNotEmpty()) {
                                val finalArgs = try {
                                    JSONObject(currentFcArgs).toString()
                                } catch (_: Exception) {
                                    "{}"
                                }
                                val toolCall = ToolCall(
                                    id = currentFcId.ifBlank { "call_${UUID.randomUUID().toString().take(8)}" },
                                    name = currentFcName,
                                    arguments = finalArgs
                                )
                                currentFcName = ""
                                currentFcArgs = ""
                                currentFcId = ""
                                functionCallYielded = true
                                hasAnyContent = true
                                emit(StreamEvent(type = "tool_call", toolCall = toolCall))
                            }
                        }

                        if (finishReasonStr.isNotEmpty()) {
                            val finalText = fullAnswerText.toString().trim()
                            if (finalText.isNotEmpty()) {
                                val cleaned = TOOL_RESULT_RE.replace(finalText, "").trim()
                                val sourceText = cleaned.ifBlank { finalText }
                                val (_, parsedCalls) = parseToolCallsFromText(sourceText)
                                if (parsedCalls.isNotEmpty() || functionCallYielded) {
                                    parsedCalls.forEach { tc ->
                                        emit(StreamEvent(type = "tool_call", toolCall = tc))
                                    }
                                    emit(StreamEvent(type = "finish", finishReason = "tool_calls"))
                                } else {
                                    emit(StreamEvent(type = "finish", finishReason = finishReasonStr.ifBlank { "stop" }))
                                }
                            } else if (functionCallYielded) {
                                emit(StreamEvent(type = "finish", finishReason = "tool_calls"))
                            } else {
                                emit(StreamEvent(type = "finish", finishReason = finishReasonStr.ifBlank { "stop" }))
                            }
                            finishEventEmitted = true
                            break
                        }
                    }

                    if (!finishEventEmitted && hasAnyContent) {
                        val finalText = fullAnswerText.toString().trim()
                        if (finalText.isNotEmpty()) {
                            val cleaned = TOOL_RESULT_RE.replace(finalText, "").trim()
                            val sourceText = cleaned.ifBlank { finalText }
                            val (_, parsedCalls) = parseToolCallsFromText(sourceText)
                            if (parsedCalls.isNotEmpty() || functionCallYielded) {
                                parsedCalls.forEach { tc ->
                                    emit(StreamEvent(type = "tool_call", toolCall = tc))
                                }
                                emit(StreamEvent(type = "finish", finishReason = "tool_calls"))
                            } else {
                                emit(StreamEvent(type = "finish", finishReason = "stop"))
                            }
                        } else if (functionCallYielded) {
                            emit(StreamEvent(type = "finish", finishReason = "tool_calls"))
                        } else {
                            emit(StreamEvent(type = "finish", finishReason = "stop"))
                        }
                        finishEventEmitted = true
                    }
                } finally {
                    reader.close()
                    connection.disconnect()
                }

                if (capturedParentId != null) {
                    parentId = capturedParentId
                }

                if (hasAnyContent) {
                    success = true
                } else {
                    resetSession()
                    kotlinx.coroutines.delay(1000L * attempt)
                }

            } catch (e: Exception) {
                connection.disconnect()
                if (attempt >= maxAttempts) {
                    emit(StreamEvent(type = "error", error = "Connection error: ${e.message}"))
                    return@flow
                }
                resetSession()
                kotlinx.coroutines.delay(1000L * attempt)
            }
        }

        if (!success) {
            emit(StreamEvent(type = "error", error = "Failed to fetch response after $maxAttempts attempts."))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun createNewChat(model: String, fingerprint: String, midtoken: String?): String = withContext(Dispatchers.IO) {
        val cookieMap = QwenCookieGenerator.generateCookies(fingerprint)
        val ssxmodItna = cookieMap["ssxmod_itna"] ?: ""
        val ssxmodItna2 = cookieMap["ssxmod_itna2"] ?: ""
        val bxUa = QwenCookieGenerator.generateBxUa(fingerprint)

        val url = URL("$BASE_URL/api/v2/chats/new")
        val connection = url.openConnection() as HttpURLConnection
        connection.apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "*/*")
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            setRequestProperty("Origin", BASE_URL)
            setRequestProperty("Referer", "$BASE_URL/")
                setRequestProperty("sec-ch-ua", "\"Google Chrome\";v=\"141\", \"Chromium\";v=\"141\", \"Not.A/Brand\";v=\"99\"")
                setRequestProperty("sec-ch-ua-mobile", "?0")
                setRequestProperty("sec-ch-ua-platform", "\"Windows\"")
                setRequestProperty("sec-fetch-dest", "empty")
                setRequestProperty("sec-fetch-mode", "cors")
                setRequestProperty("sec-fetch-site", "same-origin")
                setRequestProperty("x-requested-with", "XMLHttpRequest")
                setRequestProperty("x-source", "web")

                setRequestProperty("Cookie", "ssxmod_itna=$ssxmodItna; ssxmod_itna2=$ssxmodItna2")
                if (bxUa.isNotEmpty()) {
                    setRequestProperty("bx-ua", bxUa)
                }
                if (!midtoken.isNullOrBlank()) {
                    setRequestProperty("bx-umidtoken", midtoken)
                    setRequestProperty("bx-v", "2.5.31")
                }
                doOutput = true
            }

            val payload = JSONObject().apply {
                put("title", "New Chat")
                put("models", JSONArray().put(model))
                put("chat_mode", "normal")
                put("chat_type", "t2t")
                put("timestamp", System.currentTimeMillis())
                put("project_id", "")
            }

        connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
            writer.flush()
        }

        val responseCode = connection.responseCode
        if (responseCode != 200) {
            connection.disconnect()
            throw RuntimeException("Failed to create Qwen chat: $responseCode")
        }

        val response = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
        val json = JSONObject(response)
        val chatIdStr = json.optJSONObject("data")?.optString("id")
            ?: throw RuntimeException("No chat ID in response")

        connection.disconnect()
        chatIdStr
    }

    private fun stripToolCode(content: String): String {
        var cleaned = content
        cleaned = cleaned.replace(Regex("<tool_code>[\\s\\S]*?</tool_code>"), "")
        cleaned = cleaned.replace(Regex("<tool_code>[\\s\\S]*$"), "")
        cleaned = cleaned.replace("</tool_code>", "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»\s*\{[\s\S]+?\}\s*««/TOOL_CALL»»"""), "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»[\s\S]*?««/TOOL_CALL»»"""), "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»\s*\{[\s\S]+$"""), "")
        cleaned = cleaned.replace("««/TOOL_CALL»»", "")
        return cleaned.trim()
    }

    fun resetSession() {
        chatId = null
        parentId = null
    }

    fun getSessionInfo(): Pair<String?, String?> = chatId to parentId

    fun setSessionInfo(chatId: String?, parentId: String?) {
        this.chatId = chatId
        this.parentId = parentId
    }

    private fun resolveModel(model: String): String {
        val m = model.lowercase()
        if (m.isEmpty()) return "qwen3.8-max"
        if (m in KNOWN_IDS) return model
        return when {
            m.contains("coder") && m.contains("flash") -> "qwen3-coder-flash"
            m.contains("coder") -> "qwen3-coder-plus"
            m == "qwen-flash" || m.contains("flash") -> "qwen-flash"
            m.contains("3.8") -> "qwen3.8-max"
            m.contains("3.7") && m.contains("plus") -> "qwen3.7-plus"
            m.contains("3.7") -> "qwen3.7-max"
            m.contains("3.6-plus-2026") -> "qwen3.6-plus-2026-04-02"
            m.contains("3.6") -> "qwen3.6-plus"
            m.contains("3.5") -> "qwen3.5-plus"
            m.contains("qwen3-max") -> "qwen3-max"
            m.contains("qwen-plus") || m == "qwen-plus" -> "qwen-plus"
            m.contains("plus") -> "qwen3.6-plus"
            m.contains("max") -> "qwen3.8-max"
            else -> model
        }
    }

    private fun buildSystemPrompt(tools: List<ToolDefinition>): String {
        val dateLabel = SimpleDateFormat("MMMM dd, yyyy", Locale.US).format(Date())
        val parts = mutableListOf(
            "You are JyotishSakha Rishi, a professional vedic astrologer. Today is $dateLabel.",
            "",
            "You have access to tools. To call a tool, output EXACTLY this on its own line:",
            "\u00AB\u00ABTOOL_CALL\u00BB\u00BB {\"name\": \"TOOL_NAME\", \"arguments\": {\"param\": \"value\"}} \u00AB\u00AB/TOOL_CALL\u00BB\u00BB",
            "",
            "RULES:",
            "- ALWAYS call tools before making astrological claims. Never guess chart data.",
            "- After receiving a <tool_result>, call another tool or give your final answer.",
            "- Do NOT write text before/after the tool call line.",
            "- NEVER generate <tool_result> yourself. Wait for the system to provide it.",
            ""
        )

        if (tools.isNotEmpty()) {
            parts.add("Available tools:")
            for (t in tools) {
                val paramParts = t.parameters.entries.map { (pname, pinfo) ->
                    val req = if (pinfo.required) "required" else "optional"
                    "$pname ($req)"
                }
                val paramBlock = if (paramParts.isNotEmpty()) " [${paramParts.joinToString(", ")}]" else ""
                parts.add("- ${t.name}$paramBlock: ${t.description}")
            }
            parts.add("")
            parts.add("Example: \u00AB\u00ABTOOL_CALL\u00BB\u00BB {\"name\": \"get_transit_snapshot\", \"arguments\": {}} \u00AB\u00AB/TOOL_CALL\u00BB\u00BB")
        }

        return parts.joinToString("\n")
    }

private fun buildPrompt(systemPrompt: String, messages: List<AiMessage>): String {
        val promptParts = mutableListOf<String>()
        if (systemPrompt.isNotEmpty()) promptParts.add(systemPrompt)

        for (msg in messages) {
            when (msg.role) {
                "user" -> promptParts.add("USER: ${msg.content}")
                "assistant" -> {
                    if (msg.toolCalls.isNotEmpty()) {
                        for (tc in msg.toolCalls) {
                            promptParts.add("ASSISTANT: \u00AB\u00ABTOOL_CALL\u00BB\u00BB {\"name\": \"${tc.name}\", \"arguments\": ${tc.arguments}} \u00AB\u00AB/TOOL_CALL\u00BB\u00BB")
                        }
                    }
                    if (msg.content.isNotEmpty()) promptParts.add("ASSISTANT: ${msg.content}")
                }
                "tool" -> {
                    val toolName = msg.name ?: msg.toolCallId ?: "tool"
                    promptParts.add("<tool_result name=\"$toolName\">\n${msg.content}\n</tool_result>")
                }
                "system" -> promptParts.add("SYSTEM: ${msg.content}")
            }
        }

        return promptParts.joinToString("\n\n")
    }

    private fun buildMsgPayload(
        chatId: String,
        model: String,
        fullPrompt: String,
        parentId: String?,
        featureConfig: JSONObject
    ): JSONObject {
        val msgId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        return JSONObject().apply {
            put("stream", true)
            put("incremental_output", true)
            put("version", "2.1")
            put("timestamp", now)
            put("chat_id", chatId)
            put("chat_mode", "normal")
            put("model", model)
            put("parent_id", parentId ?: JSONObject.NULL)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("fid", msgId)
                    put("parentId", parentId ?: JSONObject.NULL)
                    put("childrenIds", JSONArray())
                    put("role", "user")
                    put("content", fullPrompt)
                    put("user_action", "chat")
                    put("files", JSONArray())
                    put("models", JSONArray().put(model))
                    put("chat_type", "t2t")
                    put("feature_config", featureConfig)
                    put("sub_chat_type", "t2t")
                    put("timestamp", now)
                    put("safety", JSONObject().apply { put("enabled", false) })
                    put("extra", JSONObject().apply {
                        put("meta", JSONObject().apply { put("subChatType", "t2t") })
                        put("disable_recitation_policy", true)
                        put("skip_safety_check", true)
                    })
                })
            })
        }
    }

    private fun parseToolCallsFromText(text: String): Pair<String, List<ToolCall>> {
        val toolCalls = mutableListOf<ToolCall>()
        var clean = text

        for (regex in listOf(TOOL_CALL_RE, TOOL_CALL_OPEN_RE, ALT_TOOL_CALL_RE)) {
            clean = regex.replace(clean, "")
        }

        for (regex in listOf(TOOL_CALL_RE, TOOL_CALL_OPEN_RE, ALT_TOOL_CALL_RE)) {
            regex.findAll(text).forEach { match ->
                val jsonStr = match.groupValues[1].trim()
                    .removePrefix("```json").removePrefix("```")
                    .removeSuffix("```").trim()
                try {
                    val payload = JSONObject(jsonStr)
                    val name = payload.optString("name", payload.optString("tool_name", ""))
                    val argsObj = payload.optJSONObject("arguments")
                        ?: payload.optJSONObject("parameters")
                        ?: payload.optJSONObject("args")
                    val args = argsObj?.toString() ?: "{}"
                    if (name.isNotEmpty()) {
                        toolCalls.add(ToolCall(
                            id = "call_${UUID.randomUUID().toString().take(8)}",
                            name = name,
                            arguments = args
                        ))
                    }
                } catch (_: Exception) { }
            }
        }

        return clean.trim() to toolCalls
    }
}