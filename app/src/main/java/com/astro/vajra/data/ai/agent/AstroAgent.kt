package com.astro.vajra.data.ai.agent

import com.astro.vajra.data.ai.provider.*
import com.astro.vajra.data.repository.ConversationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

data class AgentConfig(
    val maxSteps: Int = 5,
    val maxToolResultChars: Int = 24000,
    val maxToolStringChars: Int = 2000
)

@Singleton
class AstroAgent @Inject constructor(
    private val toolExecutor: AstroToolExecutor,
    private val conversationRepository: ConversationRepository,
    private val qwenProvider: QwenProvider
) {
    private val tools = AstroToolDefinitions.TOOLS

    fun runAgentStream(
        messages: List<AiMessage>,
        providerId: String,
        model: String,
        config: AgentConfig = AgentConfig(),
        existingQwenChatId: String? = null,
        existingQwenParentId: String? = null
    ): Flow<StreamEvent> = flow {
        if (providerId == AiProvider.QWEN) {
            qwenProvider.setSessionInfo(existingQwenChatId, existingQwenParentId)
        }

        val currentProfileResult = try {
            toolExecutor.execute(ToolCall(id = "0", name = "get_current_profile", arguments = "{}"))
        } catch (_: Exception) { null }

        val conversation = buildConversation(messages, currentProfileResult)
        var stepCount = 0

        while (stepCount < config.maxSteps) {
            stepCount++
            emit(StreamEvent(type = "step", step = stepCount))

            val provider = getProvider(providerId)

            var streamedContent = StringBuilder()
            var streamedThinking = StringBuilder()
            val streamedToolCalls = mutableListOf<ToolCall>()
            var hadError = false

            try {
                provider.chatStream(conversation, model, null, tools).collect { event ->
                    when (event.type) {
                        "content" -> {
                            streamedContent.append(event.text ?: "")
                            val cleanStreaming = stripToolCode(streamedContent.toString())
                            emit(StreamEvent(
                                type = "content",
                                text = event.text,
                                fullContent = cleanStreaming
                            ))
                        }
                        "thinking" -> {
                            streamedThinking.append(event.text ?: "")
                            emit(StreamEvent(
                                type = "thinking",
                                text = event.text,
                                fullThinking = streamedThinking.toString()
                            ))
                        }
                        "tool_call" -> {
                            event.toolCall?.let { streamedToolCalls.add(it) }
                            emit(event)
                        }
                        "finish" -> {
                            emit(event)
                        }
                        "error" -> {
                            hadError = true
                            emit(event)
                        }
                    }
                }
            } catch (e: Exception) {
                emit(StreamEvent(type = "error", error = "Provider error: ${e.message}"))
                return@flow
            }

            if (hadError) return@flow

            val rawContent = streamedContent.toString()
            val (parsedContent, parsedToolCalls) = parseToolCallsFromText(rawContent)
            val cleanContent = stripToolCode(rawContent).trim()

            val finalToolCalls = if (parsedToolCalls.isNotEmpty()) parsedToolCalls else streamedToolCalls

            if (finalToolCalls.isEmpty()) {
                val finalText = cleanContent.ifBlank { parsedContent.ifBlank { streamedThinking.toString().ifBlank { "" } } }
                emit(StreamEvent(
                    type = "done",
                    text = finalText,
                    thinking = streamedThinking.toString().ifBlank { null }
                ))
                return@flow
            }

            val assistantMessage = AiMessage(
                role = "assistant",
                content = parsedContent.ifBlank { cleanContent },
                toolCalls = finalToolCalls,
                thinking = streamedThinking.toString().ifBlank { null }
            )
            conversation.add(assistantMessage)

            emit(StreamEvent(type = "tool_calls", toolCalls = finalToolCalls))

            for (toolCall in finalToolCalls) {
                emit(StreamEvent(
                    type = "tool_executing",
                    toolName = toolCall.name
                ))

                val result = try {
                    toolExecutor.execute(toolCall)
                } catch (e: Exception) {
                    mapOf("ok" to false, "error" to "Tool execution failed: ${e.message}")
                }

                val serialized = serializeToolResult(result, config)
                val toolResultContent = if (serialized is Map<*, *>) {
                    try { org.json.JSONObject(serialized as Map<String, Any?>).toString(2) } catch (_: Exception) { serialized.toString() }
                } else {
                    serialized.toString()
                }

                conversation.add(AiMessage(
                    role = "tool",
                    content = truncateString(toolResultContent, config.maxToolResultChars),
                    toolCallId = toolCall.id,
                    name = toolCall.name
                ))

                emit(StreamEvent(
                    type = "tool_result",
                    toolName = toolCall.name,
                    toolResult = result
                ))
            }
        }

        emit(StreamEvent(type = "done", text = "I reached the tool-calling step limit. Please ask a narrower question."))
    }.flowOn(Dispatchers.IO)

    private fun getProvider(providerId: String): AiProvider {
        return when (providerId) {
            AiProvider.QWEN -> qwenProvider
            else -> qwenProvider
        }
    }

    private fun buildConversation(
        messages: List<AiMessage>,
        currentProfileResult: Map<String, Any?>?
    ): MutableList<AiMessage> {
        val conversation = mutableListOf<AiMessage>()

        val systemPrompt = buildSystemPrompt()
        conversation.add(AiMessage(role = "system", content = systemPrompt))

        currentProfileResult?.let { profileContext ->
            val profileInfo = profileContext["profile"]
            if (profileInfo != null) {
                conversation.add(AiMessage(
                    role = "system",
                    content = "App context (authoritative): a current profile is selected. Profile data: ${formatMap(profileInfo)}. When user says \"my profile\" or \"current profile\", assume this selected profile."
                ))
            } else {
                conversation.add(AiMessage(
                    role = "system",
                    content = "App context: no current profile is selected. If user requests personal prediction, ask to select/create profile or provide birth details."
                ))
            }
        }

        conversation.addAll(messages)
        return conversation
    }

    private fun buildSystemPrompt(): String {
        val dateLabel = java.text.SimpleDateFormat("MMMM dd, yyyy", java.util.Locale.US).format(java.util.Date())
        val parts = mutableListOf(
            "You are AstroVajra Rishi, a professional, expert vedic astrologer with deep knowledge of classical Jyotish. Today is $dateLabel.",
            "",
            "When you need to use a tool, you MUST respond with ONLY a single line in this exact format:",
            "",
            "\u00AB\u00ABTOOL_CALL\u00BB\u00BB {\"name\": \"TOOL_NAME\", \"arguments\": {\"PARAM_NAME\": \"PARAM_VALUE\"}} \u00AB\u00AB/TOOL_CALL\u00BB\u00BB",
            "",
            "CRITICAL RULES:",
            "- Do NOT write any text before or after the tool call line.",
            "- Do NOT say \"Tool does not exist\" or \"I cannot access tools\". All listed tools ARE available.",
            "- The JSON must have \"name\" (exact tool name from the list) and \"arguments\" (object with parameter values).",
            "- NEVER generate tool results yourself. The system will provide them after you call a tool.",
            "- Do NOT simulate or hallucinate tool results. Actually call the tool.",
            "- After receiving a tool result, call another tool or give your final answer as plain text.",
            "- When you receive chart data from tools, use it as absolute truth. Never contradict tool results.",
            "",
            "Available tools:"
        )

        for (t in tools) {
            val paramParts = t.parameters.entries.map { (pname, pinfo) ->
                val req = if (pinfo.required) "required" else "optional"
                "$pname (${pinfo.type}, $req) \u2014 ${pinfo.description}"
            }
            val paramBlock = if (paramParts.isNotEmpty()) ". Parameters: ${paramParts.joinToString("; ")}" else ""
            parts.add("- ${t.name}: ${t.description}$paramBlock")
        }

        parts.add("")
        parts.add("If unsure what tool to use, call list_capabilities first.")
        parts.add("")
        parts.add("OTHER RULES:")
        parts.add("- NEVER output raw JSON to the user. Synthesize tool results into natural language.")
        parts.add("- Always call tools BEFORE making any astrological claim about a chart.")
        parts.add("- For time-sensitive claims (today/current transit), call tools first.")
        parts.add("- If profile or birth data is missing, ask concise clarifying questions.")
        parts.add("- Keep answers structured, practical, and faithful to classical Vedic astrology.")
        parts.add("- Do NOT use italic formatting. Use bold (**text**) for emphasis if needed.")

        return parts.joinToString("\n")
    }

    private fun formatMap(obj: Any?): String {
        return when (obj) {
            is Map<*, *> -> obj.entries.joinToString(", ") { (k, v) -> "$k=$v" }
            else -> obj?.toString() ?: ""
        }
    }

    private fun serializeToolResult(result: Any?, config: AgentConfig): Any {
        if (result == null) return ""
        if (result is String) return truncateString(result, config.maxToolStringChars)
        if (result is Number || result is Boolean) return result
        if (result is Map<*, *>) {
            val limited = result.entries.take(40).associate { (k, v) ->
                k?.toString() to serializeToolResult(v, config)
            }
            if (result.size > 40) {
                return limited + ("_truncatedKeys" to (result.size - 40))
            }
            return limited
        }
        if (result is List<*>) {
            val limited = result.take(24).map { serializeToolResult(it, config) }
            if (result.size > 24) {
                return limited + mapOf("_truncatedItems" to (result.size - 24))
            }
            return limited
        }
        return result.toString()
    }

    private fun truncateString(value: String, maxChars: Int): String {
        if (value.length <= maxChars) return value
        return "${value.take(maxChars)}... [truncated ${value.length - maxChars} chars]"
    }

    private fun stripToolCode(content: String): String {
        var cleaned = content
        cleaned = cleaned.replace(Regex("<tool_code>[\\s\\S]*?</tool_code>"), "")
        cleaned = cleaned.replace(Regex("<tool_code>[\\s\\S]*$"), "")
        cleaned = cleaned.replace("</tool_code>", "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»\s*\{[\s\S]*?\}\s*««/TOOL_CALL»»"""), "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»[\s\S]*?««/TOOL_CALL»»"""), "")
        cleaned = cleaned.replace(Regex("""««TOOL_CALL»»\s*\{[\s\S]+$"""), "")
        cleaned = cleaned.replace("««/TOOL_CALL»»", "")
        return cleaned.trim()
    }

    private fun parseToolCallsFromText(text: String): Pair<String, List<ToolCall>> {
        val toolCalls = mutableListOf<ToolCall>()
        var clean = text

        val toolCallRe = Regex("""««TOOL_CALL»»\s*(\{[\s\S]+?\})\s*««/TOOL_CALL»»""", RegexOption.DOT_MATCHES_ALL)
        val toolCallOpenRe = Regex("""««TOOL_CALL»»\s*(\{[\s\S]+?\})\s*$""", RegexOption.MULTILINE)
        val altToolCallRe = Regex("""<tool_code>\s*(\{[\s\S]+?\})\s*</tool_code>""", RegexOption.DOT_MATCHES_ALL)

        for (regex in listOf(toolCallRe, toolCallOpenRe, altToolCallRe)) {
            clean = regex.replace(clean, "")
        }

        for (regex in listOf(toolCallRe, toolCallOpenRe, altToolCallRe)) {
            regex.findAll(text).forEach { match ->
                val jsonStr = match.groupValues[1].trim()
                    .removePrefix("```json").removePrefix("```")
                    .removeSuffix("```").trim()
                try {
                    val payload = org.json.JSONObject(jsonStr)
                    val name = payload.optString("name", payload.optString("tool_name", ""))
                    val argsObj = payload.optJSONObject("arguments")
                        ?: payload.optJSONObject("parameters")
                        ?: payload.optJSONObject("args")
                    val args = argsObj?.toString() ?: "{}"
                    if (name.isNotEmpty()) {
                        toolCalls.add(ToolCall(
                            id = "call_${java.util.UUID.randomUUID().toString().take(8)}",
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