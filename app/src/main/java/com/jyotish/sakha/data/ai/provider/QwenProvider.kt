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
        // Mirror Neb's primary browser profile (Mac + Chrome 136): the UA,
        // client hints and fingerprint must tell the same story or the
        // Aliyun WAF challenges the call.
        private const val USER_AGENT = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36"
        private const val SEC_CH_UA = "\"Chromium\";v=\"136\", \"Google Chrome\";v=\"136\", \"Not.A/Brand\";v=\"99\""
        private const val SEC_CH_UA_PLATFORM = "\"macOS\""
        private const val WEB_CLIENT_VERSION = "0.2.89"
        private const val BX_V = "2.5.36"

        // Live catalog at https://chat.qwen.ai/api/v2/models/ (verified 2026-09-23).
        val MODELS = listOf(
            ProviderModel("qwen3.8-max", "Qwen 3.8 Max", AiProvider.QWEN),
            ProviderModel("qwen3.7-plus", "Qwen 3.7 Plus", AiProvider.QWEN),
            ProviderModel("qwen3.8-omni-flash", "Qwen 3.8 Omni Flash", AiProvider.QWEN)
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

        val featureConfig = buildFeatureConfig()

        var attempt = 0
        val maxAttempts = 3
        var success = false

        val fingerprint = QwenCookieGenerator.generateFingerprint()
        var midtoken = QwenCookieGenerator.fetchMidtoken()

        while (attempt < maxAttempts && !success) {
            attempt++
            val cookieMap = QwenCookieGenerator.generateCookies(fingerprint)
            val ssxmodItna = cookieMap["ssxmod_itna"] ?: ""
            val ssxmodItna2 = cookieMap["ssxmod_itna2"] ?: ""
            val bxUa = QwenCookieGenerator.generateBxUa(fingerprint)
            val requestId = UUID.randomUUID().toString()

            if (!warmup(ssxmodItna, ssxmodItna2, bxUa, midtoken, requestId)) {
                QwenCookieGenerator.invalidateMidtoken()
                midtoken = QwenCookieGenerator.fetchMidtoken(forceRefresh = true)
                resetSession()
                kotlinx.coroutines.delay(1500L * attempt)
                continue
            }

            var currentChatId = chatId
            try {
                if (currentChatId == null) {
                    currentChatId = createNewChat(resolvedModel, ssxmodItna, ssxmodItna2, bxUa, midtoken, requestId)
                    chatId = currentChatId
                }
            } catch (e: QwenBusyException) {
                if (attempt >= maxAttempts) {
                    emit(StreamEvent(type = "error", error = e.message))
                    return@flow
                }
                resetSession()
                kotlinx.coroutines.delay(2000L * attempt)
                continue
            } catch (e: QwenWafException) {
                QwenCookieGenerator.invalidateMidtoken()
                midtoken = QwenCookieGenerator.fetchMidtoken(forceRefresh = true)
                if (attempt >= maxAttempts) {
                    emit(StreamEvent(type = "error", error = e.message))
                    return@flow
                }
                resetSession()
                kotlinx.coroutines.delay(1500L * attempt)
                continue
            } catch (e: Exception) {
                if (attempt >= maxAttempts) {
                    emit(StreamEvent(type = "error", error = "Qwen chat setup failed: ${e.message}"))
                    return@flow
                }
                resetSession()
                kotlinx.coroutines.delay(1000L * attempt)
                continue
            }

            val payload = buildMsgPayload(currentChatId, resolvedModel, fullPrompt, parentId, featureConfig)

            val url = URL("$BASE_URL/api/v2/chat/completions?chat_id=$currentChatId")
            val connection = url.openConnection() as HttpURLConnection

            connection.apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 240000
                applyQwenHeaders(ssxmodItna, ssxmodItna2, bxUa, midtoken, requestId)
                setRequestProperty("Accept", "text/event-stream")
                doOutput = true
            }

            try {
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }

                val responseCode = connection.responseCode
                if (responseCode != 200) {
                    val errorBody = try {
                        connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()?.take(500)
                    } catch (_: Exception) {
                        null
                    } ?: "HTTP $responseCode"
                    connection.disconnect()
                    if (isPunishBody(errorBody)) throw QwenBusyException(busyMessage())
                    if (responseCode == 403 || isWafHtml(connection.contentType, errorBody)) {
                        throw QwenWafException("Qwen blocked the request (bot check HTTP $responseCode). Retrying with a fresh identity…")
                    }
                    if (attempt >= maxAttempts) {
                        emit(StreamEvent(type = "error", error = "Qwen API error: $responseCode - $errorBody"))
                        return@flow
                    }
                    resetSession()
                    kotlinx.coroutines.delay(1000L * attempt)
                    continue
                }

                val contentType = connection.contentType.orEmpty()
                if ("text/event-stream" !in contentType) {
                    // High-demand windows return HTTP 200 with a JSON/HTML error
                    // body instead of SSE (mirrors Neb's punish handling).
                    val body = try {
                        connection.inputStream.bufferedReader(Charsets.UTF_8).readText().take(500)
                    } catch (_: Exception) {
                        ""
                    }
                    connection.disconnect()
                    if (isPunishBody(body)) throw QwenBusyException(busyMessage())
                    if (isWafHtml(contentType, body)) {
                        throw QwenWafException("Qwen blocked the request (bot check). Retrying with a fresh identity…")
                    }
                    throw RuntimeException("Qwen rejected the request: ${body.ifBlank { "empty response" }}")
                }

                val inputStream = connection.inputStream
                val fullAnswerText = StringBuilder()
                val fullThinkingText = StringBuilder()
                val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
                var currentFcName = ""
                var currentFcArgs = ""
                var currentFcId = ""
                var functionCallYielded = false
                var hasAnyContent = false
                var hadQuotaError = false
                var capturedParentId: String? = null
                var finishEventEmitted = false

                try {
                    var line: String? = null
                    while (reader.readLine()?.also { line = it } != null) {
                        val lineStr = (line ?: continue).trim()
                        if (lineStr.isEmpty() || lineStr.startsWith(":")) continue
                        if (!lineStr.startsWith("data:")) continue
                        val data = lineStr.removePrefix("data:").trim()
                        if (data == "[DONE]") break

                        val chunk = try { JSONObject(data) } catch (_: Exception) { continue }

                        if (chunk.has("error")) {
                            val errText = chunk.opt("error")?.toString().orEmpty()
                            if ("quota" in errText.lowercase()) hadQuotaError = true
                            continue
                        }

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
                        val delta = choice.optJSONObject("delta")
                        val phase = delta?.optString("phase", "").orEmpty()
                        val content = delta?.optString("content", "").orEmpty()
                        val reasoningContent = delta?.optString("reasoning_content", "")
                            .orEmpty()
                            .ifEmpty { delta?.optString("reasoning", "").orEmpty() }
                        val messageContent = choice.optJSONObject("message")?.optString("content", "").orEmpty()
                        val finishReasonStr = choice.optString("finish_reason", "")

                        val fcObj = delta?.optJSONObject("function_call")
                        val fcNameDelta = delta?.optString("name", "").orEmpty()
                        val fcIdDelta = delta?.optString("function_id", "").orEmpty()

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

                        if (content.isEmpty() && messageContent.isNotEmpty()) {
                            fullAnswerText.append(messageContent)
                            hasAnyContent = true
                            val cleanFull = stripToolCode(fullAnswerText.toString())
                            emit(StreamEvent(type = "content", text = messageContent, fullContent = cleanFull))
                        }

                        if (fcObj != null) {
                            val fcName = fcObj.optString("name", "")
                            val fcArgs = fcObj.optString("arguments", "")
                            if (fcName.isNotEmpty()) currentFcName = fcName
                            if (fcArgs.isNotEmpty()) currentFcArgs += fcArgs
                            if (fcIdDelta.isNotEmpty()) currentFcId = fcIdDelta
                        }

                        if (fcNameDelta.isNotEmpty() && fcIdDelta.isNotEmpty() && delta?.has("extra") == true) {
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

                if (hasAnyContent && !hadQuotaError) {
                    success = true
                } else {
                    if (hadQuotaError) QwenCookieGenerator.invalidateMidtoken()
                    resetSession()
                    kotlinx.coroutines.delay(1000L * attempt)
                }

            } catch (e: QwenBusyException) {
                try { connection.disconnect() } catch (_: Exception) { }
                if (attempt >= maxAttempts) {
                    emit(StreamEvent(type = "error", error = e.message))
                    return@flow
                }
                resetSession()
                kotlinx.coroutines.delay(2000L * attempt)
            } catch (e: QwenWafException) {
                try { connection.disconnect() } catch (_: Exception) { }
                QwenCookieGenerator.invalidateMidtoken()
                midtoken = QwenCookieGenerator.fetchMidtoken(forceRefresh = true)
                if (attempt >= maxAttempts) {
                    emit(StreamEvent(type = "error", error = e.message))
                    return@flow
                }
                resetSession()
                kotlinx.coroutines.delay(1500L * attempt)
            } catch (e: Exception) {
                try { connection.disconnect() } catch (_: Exception) { }
                if (attempt >= maxAttempts) {
                    emit(StreamEvent(type = "error", error = "Connection error: ${e.message}"))
                    return@flow
                }
                resetSession()
                kotlinx.coroutines.delay(1000L * attempt)
            }
        }

        if (!success) {
            emit(StreamEvent(type = "error", error = "Qwen did not respond after $maxAttempts attempts. It may be busy (high demand) — wait about a minute and try again."))
        }
    }.flowOn(Dispatchers.IO)

    private class QwenBusyException(message: String) : RuntimeException(message)
    private class QwenWafException(message: String) : RuntimeException(message)

    private fun busyMessage(): String =
        "Qwen is busy right now (high demand). Please wait about a minute and try again."

    private fun isPunishBody(body: String): Boolean =
        "RGV587_ERROR" in body || "_____tmd_____" in body || "x5secdata" in body

    private fun isWafHtml(contentType: String?, bodyStart: String): Boolean {
        if (contentType?.contains("text/html") != true) return false
        return listOf("aliyun_waf_aa", "acw_sc__v2", "x5secdata", "RGV587_ERROR", "_____tmd_____")
            .any { it in bodyStart }
    }

    private fun HttpURLConnection.applyQwenHeaders(
        ssxmodItna: String,
        ssxmodItna2: String,
        bxUa: String,
        midtoken: String?,
        requestId: String
    ) {
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("User-Agent", USER_AGENT)
        setRequestProperty("Accept", "*/*")
        setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
        setRequestProperty("Origin", BASE_URL)
        setRequestProperty("Referer", "$BASE_URL/")
        setRequestProperty("sec-ch-ua", SEC_CH_UA)
        setRequestProperty("sec-ch-ua-mobile", "?0")
        setRequestProperty("sec-ch-ua-platform", SEC_CH_UA_PLATFORM)
        setRequestProperty("sec-fetch-dest", "empty")
        setRequestProperty("sec-fetch-mode", "cors")
        setRequestProperty("sec-fetch-site", "same-origin")
        setRequestProperty("x-requested-with", "XMLHttpRequest")
        setRequestProperty("source", "web")
        setRequestProperty("version", WEB_CLIENT_VERSION)
        setRequestProperty("X-Accel-Buffering", "no")
        setRequestProperty("x-request-id", requestId)
        setRequestProperty("Cookie", "ssxmod_itna=$ssxmodItna; ssxmod_itna2=$ssxmodItna2")
        if (bxUa.isNotEmpty()) {
            setRequestProperty("bx-ua", bxUa)
        }
        if (!midtoken.isNullOrBlank()) {
            setRequestProperty("bx-umidtoken", midtoken)
            setRequestProperty("bx-v", BX_V)
        }
    }

    /** Session warmup: GET the SPA shell with browser headers (mirrors Neb). */
    private fun warmup(
        ssxmodItna: String,
        ssxmodItna2: String,
        bxUa: String,
        midtoken: String?,
        requestId: String
    ): Boolean {
        var connection: HttpURLConnection? = null
        return try {
            connection = URL("$BASE_URL/").openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 20000
            connection.readTimeout = 20000
            connection.instanceFollowRedirects = true
            connection.applyQwenHeaders(ssxmodItna, ssxmodItna2, bxUa, midtoken, requestId)
            val code = connection.responseCode
            if (code == 403 || code in 520..524 || code == 503) return false
            if (code != 200) return false
            val head = try {
                connection.inputStream.bufferedReader(Charsets.UTF_8).readText().take(4000)
            } catch (_: Exception) {
                ""
            }
            !isWafHtml(connection.contentType, head)
        } catch (_: Exception) {
            false
        } finally {
            try { connection?.disconnect() } catch (_: Exception) { }
        }
    }

    /** Neb-faithful auto-thinking feature config (qwen3.8-class models must think). */
    private fun buildFeatureConfig(): JSONObject = JSONObject().apply {
        put("thinking_enabled", true)
        put("thinking_mode", "Auto")
        put("auto_thinking", true)
        put("output_schema", "phase")
        put("research_mode", "normal")
        put("auto_search", false)
    }

    private suspend fun createNewChat(
        model: String,
        ssxmodItna: String,
        ssxmodItna2: String,
        bxUa: String,
        midtoken: String?,
        requestId: String
    ): String = withContext(Dispatchers.IO) {
        val url = URL("$BASE_URL/api/v2/chats/new")
        val connection = url.openConnection() as HttpURLConnection
        connection.apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 30000
            applyQwenHeaders(ssxmodItna, ssxmodItna2, bxUa, midtoken, requestId)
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
            val body = try {
                connection.errorStream?.bufferedReader(Charsets.UTF_8)?.readText()?.take(500)
            } catch (_: Exception) {
                null
            }.orEmpty()
            connection.disconnect()
            if (isPunishBody(body)) throw QwenBusyException(busyMessage())
            if (responseCode == 403 || isWafHtml(connection.contentType, body)) {
                throw QwenWafException("Qwen blocked the request (bot check HTTP $responseCode). Retrying with a fresh identity…")
            }
            throw RuntimeException("Failed to create Qwen chat: $responseCode")
        }

        val response = connection.inputStream.bufferedReader(Charsets.UTF_8).readText()
        connection.disconnect()
        val json = try {
            JSONObject(response)
        } catch (_: Exception) {
            if (isWafHtml("text/html", response.take(4000))) {
                throw QwenWafException("Qwen blocked the request (bot check). Retrying with a fresh identity…")
            }
            throw RuntimeException("Qwen returned a non-JSON chat response")
        }
        if (!json.optBoolean("success", false)) {
            val body = response.take(300)
            if (isPunishBody(body)) throw QwenBusyException(busyMessage())
            throw RuntimeException("Qwen refused to create the chat: $body")
        }
        json.optJSONObject("data")?.optString("id")?.ifBlank { null }
            ?: throw RuntimeException("No chat ID in Qwen response")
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
        val m = model.lowercase().trim()
        if (m.isEmpty()) return "qwen3.8-max"
        if (m in KNOWN_IDS) return model.trim()
        return when {
            m.contains("omni") -> "qwen3.8-omni-flash"
            m.contains("3.8") -> "qwen3.8-max"
            m.contains("3.7") -> "qwen3.7-plus"
            m.contains("flash") -> "qwen3.8-omni-flash"
            m.contains("max") -> "qwen3.8-max"
            m.contains("plus") -> "qwen3.7-plus"
            else -> "qwen3.8-max"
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