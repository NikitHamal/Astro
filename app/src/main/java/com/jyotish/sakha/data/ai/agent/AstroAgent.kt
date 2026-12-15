package com.jyotish.sakha.data.ai.agent

import com.jyotish.sakha.data.ai.provider.*
import com.jyotish.sakha.data.repository.ConversationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject
import javax.inject.Singleton

data class AgentConfig(
    val maxSteps: Int = 12,
    val maxToolResultChars: Int = 24000,
    val maxToolStringChars: Int = 4000
)

@Singleton
class AstroAgent @Inject constructor(
    private val toolExecutor: AstroToolExecutor,
    private val conversationRepository: ConversationRepository,
    private val providerStore: ProviderConfigStore
) {
    private val tools = AstroToolDefinitions.TOOLS

    internal var resolveProvider: (String) -> Pair<AiProvider, ProviderConfig>? =
        { id -> providerStore.resolveExecutor(id) }

    internal var settingsProvider: () -> AiGenerationSettings =
        { providerStore.settings.value }

    internal var dossierDispatcher: CoroutineDispatcher = Dispatchers.Default

    internal var dossierParallelism: Int = DEFAULT_DOSSIER_PARALLELISM

    fun runAgentStream(
        messages: List<AiMessage>,
        providerId: String,
        model: String,
        config: AgentConfig = AgentConfig(),
        currentProfileId: Long? = null
    ): Flow<StreamEvent> = flow {
        val resolved = resolveProvider(providerId)
        if (resolved == null) {
            emit(StreamEvent(type = "error", error = "Selected AI provider is not available. Configure one in AI Providers."))
            return@flow
        }
        val (provider, providerConfig) = resolved
        val settings = settingsProvider()
        if (providerConfig.requiresApiKey && providerConfig.apiKey.isBlank()) {
            emit(StreamEvent(type = "error", error = "${providerConfig.name}: Add your API key in AI Providers to start chatting."))
            return@flow
        }

        val effectiveMaxSteps = settings.maxAgentSteps.coerceIn(1, 20)
        toolExecutor.setCurrentProfileId(currentProfileId)

        val requestContext = try {
            toolExecutor.createExecutionContext(currentProfileId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        val currentProfileResult = try {
            toolExecutor.execute(
                ToolCall(id = "0", name = "get_current_profile", arguments = "{}"),
                requestContext
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        val dossier = if (settings.attachChartDossier && currentProfileResult?.get("profile") != null) {
            buildDossier(currentProfileId, config, requestContext)
        } else {
            null
        }
        val conversation = buildConversation(messages, currentProfileResult, dossier, settings.customSystemPrompt)
        val activeTools = if (settings.enableTools) tools else null
        var stepCount = 0

        while (stepCount < effectiveMaxSteps) {
            stepCount++
            emit(StreamEvent(type = "step", step = stepCount))

            val streamedContent = StringBuilder()
            val streamedThinking = StringBuilder()
            val streamedToolCalls = mutableListOf<ToolCall>()
            var hadError = false

            try {
                provider.chatStream(
                    messages = conversation,
                    model = model,
                    config = providerConfig,
                    settings = settings,
                    tools = activeTools
                ).collect { event ->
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

            if (finalToolCalls.isEmpty() || !settings.enableTools) {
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
                    @Suppress("UNCHECKED_CAST")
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

    private val dossierCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    internal fun clearDossierCache() {
        dossierCache.clear()
    }

    /**
     * Reads the whole chart once per profile and day, the way an astrologer is handed an attached kundali.
     * Independent tools run concurrently with bounded parallelism while events and dossier sections are
     * emitted and assembled in the original order on the collector coroutine; later turns reuse cached text.
     */
    internal suspend fun FlowCollector<StreamEvent>.buildDossier(
        profileId: Long?,
        config: AgentConfig,
        requestContext: AstroToolExecutor.ExecutionContext? = null
    ): String {
        val key = "${profileId ?: 0}-${java.time.LocalDate.now()}"
        dossierCache[key]?.let { return it }
        val activeContext = requestContext ?: toolExecutor.createExecutionContext(profileId)
        val specs = DOSSIER_SPECS
        val roomPerTool = config.maxToolResultChars
        val out = StringBuilder()
        val semaphore = Semaphore(dossierParallelism.coerceAtLeast(1))

        coroutineScope {
            val deferredResults = specs.mapIndexed { i, (name, args) ->
                async(dossierDispatcher) {
                    semaphore.withPermit {
                        try {
                            toolExecutor.execute(
                                ToolCall(id = "dossier_$i", name = name, arguments = args),
                                activeContext
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            mapOf("ok" to false, "error" to (e.message ?: "failed"))
                        }
                    }
                }
            }

            for ((i, spec) in specs.withIndex()) {
                val (name, args) = spec
                emit(StreamEvent(type = "tool_executing", toolName = name))
                val result = deferredResults[i].await()
                emit(StreamEvent(type = "tool_result", toolName = name, toolResult = result))
                val text = try {
                    @Suppress("UNCHECKED_CAST")
                    org.json.JSONObject(serializeToolResult(result, config.copy(maxToolStringChars = 600)) as Map<String, Any?>).toString()
                } catch (_: Exception) {
                    result.toString()
                }
                val label = if (name == "get_divisional_chart" || name == "get_dasha_timeline") "$name $args" else name
                out.append("### ").append(label).append('\n').append(truncateString(text, roomPerTool)).append("\n\n")
            }
        }

        val built = truncateString(out.toString(), 120000)
        dossierCache[key] = built
        return built
    }

    companion object {
        private const val DEFAULT_DOSSIER_PARALLELISM = 4

        internal val DOSSIER_SPECS: List<Pair<String, String>> = listOf(
            "get_chart_snapshot" to "{\"includeRaw\":true}",
            "get_vedic_factors" to "{}",
            "get_divisional_chart" to "{\"divisional\":\"D9\"}",
            "get_divisional_chart" to "{\"divisional\":\"D7\"}",
            "get_divisional_chart" to "{\"divisional\":\"D10\"}",
            "get_dasha_timeline" to "{\"system\":\"vimshottari\",\"includeAntardashas\":true}",
            "get_dasha_timeline" to "{\"system\":\"yogini\"}",
            "get_dasha_timeline" to "{\"system\":\"chara\"}",
            "get_dasha_timeline" to "{\"system\":\"ashtottari\"}",
            "get_yoga_summary" to "{\"limit\":80}",
            "get_shadbala_summary" to "{}",
            "get_avastha_summary" to "{}",
            "get_transit_snapshot" to "{}",
            "get_predictive_insights" to "{\"maxEvents\":20}"
        )
    }

    private fun buildConversation(
        messages: List<AiMessage>,
        currentProfileResult: Map<String, Any?>?,
        dossier: String?,
        customSystemPrompt: String
    ): MutableList<AiMessage> {
        val conversation = mutableListOf<AiMessage>()
        val baseSystem = VedicPrompt.system(java.time.LocalDate.now().toString())
        val systemContent = if (customSystemPrompt.isNotBlank()) {
            "$baseSystem\n\nUSER CUSTOM INSTRUCTIONS:\n${customSystemPrompt.trim()}"
        } else {
            baseSystem
        }
        conversation.add(AiMessage(role = "system", content = systemContent))
        if (dossier != null) {
            conversation.add(AiMessage(
                role = "system",
                content = "ATTACHED CHART DOSSIER (Swiss Ephemeris, sidereal, authoritative). Read this before answering.\n\n$dossier"
            ))
        }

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