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

    internal var resolveProvider: (String, String) -> Pair<AiProvider, ProviderConfig>? =
        { id, modelId -> providerStore.resolveExecutor(id, modelId) }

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
        val resolved = resolveProvider(providerId, model)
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
        var activeContext = requestContext
        var stepCount = 0

        while (stepCount < effectiveMaxSteps) {
            stepCount++
            emit(StreamEvent(type = "step", step = stepCount))

            val streamedContent = StringBuilder()
            val streamCleaner = IncrementalToolStreamCleaner()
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
                            val chunk = event.text ?: ""
                            streamedContent.append(chunk)
                            val cleanStreaming = streamCleaner.append(chunk)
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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emit(StreamEvent(type = "error", error = "Provider error: ${e.message}"))
                return@flow
            }

            if (hadError) return@flow

            val cleanContent = streamCleaner.currentCleanContent()
            val parsedContent: String
            val parsedToolCalls: List<ToolCall>
            if (!streamCleaner.sawToolMarker) {
                parsedContent = cleanContent
                parsedToolCalls = emptyList()
            } else {
                val (parsed, calls) = parseToolCallsFromText(streamedContent.toString())
                parsedContent = parsed
                parsedToolCalls = calls
            }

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

            val semaphore = Semaphore(dossierParallelism.coerceAtLeast(1))
            for (segment in partitionToolCalls(finalToolCalls)) {
                when (segment) {
                    is ToolExecutionSegment.ReadOnlyBatch -> {
                        val batchContext = activeContext
                        coroutineScope {
                            val deferredResults = segment.toolCalls.map { toolCall ->
                                async(dossierDispatcher) {
                                    semaphore.withPermit {
                                        executeToolCallSafely(toolCall, batchContext)
                                    }
                                }
                            }

                            for ((i, toolCall) in segment.toolCalls.withIndex()) {
                                emit(StreamEvent(
                                    type = "tool_executing",
                                    toolName = toolCall.name
                                ))
                                val result = deferredResults[i].await()
                                recordAndEmitToolResult(conversation, toolCall, result, config)
                            }
                        }
                    }
                    is ToolExecutionSegment.MutatingBarrier -> {
                        val toolCall = segment.toolCall
                        emit(StreamEvent(
                            type = "tool_executing",
                            toolName = toolCall.name
                        ))

                        val result = executeToolCallSafely(toolCall, activeContext)
                        if (toolCall.name == AstroToolExecutor.TOOL_SET_CURRENT_PROFILE && result["ok"] == true) {
                            val newProfileId = (result["profileId"] as? Number)?.toLong()
                            if (newProfileId != null) {
                                activeContext = try {
                                    toolExecutor.createExecutionContext(newProfileId)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    null
                                }
                            }
                        }

                        recordAndEmitToolResult(conversation, toolCall, result, config)
                    }
                }
            }
        }

        emit(StreamEvent(type = "done", text = "I reached the tool-calling step limit. Please ask a narrower question."))
    }.flowOn(Dispatchers.IO)

    private sealed class ToolExecutionSegment {
        data class ReadOnlyBatch(val toolCalls: List<ToolCall>) : ToolExecutionSegment()
        data class MutatingBarrier(val toolCall: ToolCall) : ToolExecutionSegment()
    }

    private fun partitionToolCalls(toolCalls: List<ToolCall>): List<ToolExecutionSegment> {
        val segments = mutableListOf<ToolExecutionSegment>()
        val currentBatch = mutableListOf<ToolCall>()

        for (toolCall in toolCalls) {
            if (AstroToolExecutor.isMutatingTool(toolCall.name)) {
                if (currentBatch.isNotEmpty()) {
                    segments.add(ToolExecutionSegment.ReadOnlyBatch(currentBatch.toList()))
                    currentBatch.clear()
                }
                segments.add(ToolExecutionSegment.MutatingBarrier(toolCall))
            } else {
                currentBatch.add(toolCall)
            }
        }

        if (currentBatch.isNotEmpty()) {
            segments.add(ToolExecutionSegment.ReadOnlyBatch(currentBatch.toList()))
        }

        return segments
    }

    private suspend fun executeToolCallSafely(
        toolCall: ToolCall,
        context: AstroToolExecutor.ExecutionContext?
    ): Map<String, Any?> {
        return try {
            toolExecutor.execute(toolCall, context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mapOf("ok" to false, "error" to "Tool execution failed: ${e.message}")
        }
    }

    private suspend fun FlowCollector<StreamEvent>.recordAndEmitToolResult(
        conversation: MutableList<AiMessage>,
        toolCall: ToolCall,
        result: Map<String, Any?>,
        config: AgentConfig
    ) {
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
    

        private const val TOOL_CODE_OPEN = "<tool_code>"
        private const val TOOL_CODE_CLOSE = "</tool_code>"
        private const val TOOL_CALL_OPEN = "««TOOL_CALL»»"
        private const val TOOL_CALL_CLOSE = "««/TOOL_CALL»»"
        private val TOOL_MARKERS = arrayOf(
            TOOL_CODE_OPEN,
            TOOL_CODE_CLOSE,
            TOOL_CALL_OPEN,
            TOOL_CALL_CLOSE
        )
        private const val MAX_MARKER_PREFIX_LEN = TOOL_CALL_CLOSE.length - 1

        private val TOOL_CODE_BLOCK_REGEX = Regex("<tool_code>[\\s\\S]*?</tool_code>")
        private val TOOL_CODE_UNCLOSED_REGEX = Regex("<tool_code>[\\s\\S]*$")
        private val TOOL_CALL_JSON_BLOCK_REGEX = Regex("""««TOOL_CALL»»\s*\{[\s\S]*?\}\s*««/TOOL_CALL»»""")
        private val TOOL_CALL_BLOCK_REGEX = Regex("""««TOOL_CALL»»[\s\S]*?««/TOOL_CALL»»""")
        private val TOOL_CALL_UNCLOSED_REGEX = Regex("""««TOOL_CALL»»\s*\{[\s\S]+$""")

        private val PARSE_TOOL_CALL_REGEX = Regex("""««TOOL_CALL»»\s*(\{[\s\S]+?\})\s*««/TOOL_CALL»»""", RegexOption.DOT_MATCHES_ALL)
        private val PARSE_TOOL_CALL_OPEN_REGEX = Regex("""««TOOL_CALL»»\s*(\{[\s\S]+?\})\s*$""", RegexOption.MULTILINE)
        private val PARSE_ALT_TOOL_CALL_REGEX = Regex("""<tool_code>\s*(\{[\s\S]+?\})\s*</tool_code>""", RegexOption.DOT_MATCHES_ALL)

        private fun hasToolStripMarker(content: String): Boolean {
            if (content.indexOf('<') < 0 && content.indexOf('«') < 0) return false
            return content.contains(TOOL_CODE_OPEN) ||
                content.contains(TOOL_CODE_CLOSE) ||
                content.contains(TOOL_CALL_OPEN) ||
                content.contains(TOOL_CALL_CLOSE)
        }

        private fun stripToolCodeUntrimmed(content: String): String {
            if (!hasToolStripMarker(content)) return content
            var cleaned = content
            if (cleaned.contains(TOOL_CODE_OPEN)) {
                cleaned = TOOL_CODE_BLOCK_REGEX.replace(cleaned, "")
                if (cleaned.contains(TOOL_CODE_OPEN)) {
                    cleaned = TOOL_CODE_UNCLOSED_REGEX.replace(cleaned, "")
                }
            }
            if (cleaned.contains(TOOL_CODE_CLOSE)) {
                cleaned = cleaned.replace(TOOL_CODE_CLOSE, "")
            }
            if (cleaned.contains(TOOL_CALL_OPEN)) {
                cleaned = TOOL_CALL_JSON_BLOCK_REGEX.replace(cleaned, "")
                if (cleaned.contains(TOOL_CALL_OPEN)) {
                    cleaned = TOOL_CALL_BLOCK_REGEX.replace(cleaned, "")
                }
                if (cleaned.contains(TOOL_CALL_OPEN)) {
                    cleaned = TOOL_CALL_UNCLOSED_REGEX.replace(cleaned, "")
                }
            }
            if (cleaned.contains(TOOL_CALL_CLOSE)) {
                cleaned = cleaned.replace(TOOL_CALL_CLOSE, "")
            }
            return cleaned
        }

        internal fun stripToolCode(content: String): String {
            return stripToolCodeUntrimmed(content).trim()
        }

        internal fun parseToolCallsFromText(text: String): Pair<String, List<ToolCall>> {
            if (!text.contains(TOOL_CODE_OPEN) && !text.contains(TOOL_CALL_OPEN)) {
                return text.trim() to emptyList()
            }

            val toolCalls = mutableListOf<ToolCall>()
            var clean = text

            if (clean.contains(TOOL_CALL_OPEN)) {
                clean = PARSE_TOOL_CALL_REGEX.replace(clean) { match ->
                    extractToolCall(match.groupValues[1])?.let(toolCalls::add)
                    ""
                }
                if (clean.contains(TOOL_CALL_OPEN)) {
                    clean = PARSE_TOOL_CALL_OPEN_REGEX.replace(clean) { match ->
                        extractToolCall(match.groupValues[1])?.let(toolCalls::add)
                        ""
                    }
                }
            }

            if (clean.contains(TOOL_CODE_OPEN)) {
                clean = PARSE_ALT_TOOL_CALL_REGEX.replace(clean) { match ->
                    extractToolCall(match.groupValues[1])?.let(toolCalls::add)
                    ""
                }
            }

            return clean.trim() to toolCalls
        }

        private fun extractToolCall(rawJson: String): ToolCall? {
            val jsonStr = rawJson.trim()
                .removePrefix("```json").removePrefix("```")
                .removeSuffix("```").trim()
            return try {
                val payload = org.json.JSONObject(jsonStr)
                val name = payload.optString("name", payload.optString("tool_name", ""))
                val argsObj = payload.optJSONObject("arguments")
                    ?: payload.optJSONObject("parameters")
                    ?: payload.optJSONObject("args")
                val args = argsObj?.toString() ?: "{}"
                if (name.isNotEmpty()) {
                    ToolCall(
                        id = "call_${java.util.UUID.randomUUID().toString().take(8)}",
                        name = name,
                        arguments = args
                    )
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }

        private fun findTrailingMarkerPrefixStart(text: String): Int {
            val start = maxOf(0, text.length - MAX_MARKER_PREFIX_LEN)
            for (i in start until text.length) {
                val ch = text[i]
                if (ch != '<' && ch != '«') continue
                val suffixLen = text.length - i
                for (marker in TOOL_MARKERS) {
                    if (suffixLen < marker.length && marker.regionMatches(0, text, i, suffixLen)) {
                        return i
                    }
                }
            }
            return -1
        }

        private fun trimmedString(committed: StringBuilder, extra: String = ""): String {
            val committedLen = committed.length
            val totalLen = committedLen + extra.length
            if (totalLen == 0) return ""

            var start = 0
            while (start < totalLen) {
                val ch = if (start < committedLen) committed[start] else extra[start - committedLen]
                if (!ch.isWhitespace()) break
                start++
            }
            if (start == totalLen) return ""

            var end = totalLen
            while (end > start) {
                val idx = end - 1
                val ch = if (idx < committedLen) committed[idx] else extra[idx - committedLen]
                if (!ch.isWhitespace()) break
                end--
            }

            if (extra.isEmpty() || end <= committedLen) {
                return committed.substring(start, end)
            }
            if (start >= committedLen) {
                return extra.substring(start - committedLen, end - committedLen)
            }
            val result = StringBuilder(end - start)
            result.append(committed, start, committedLen)
            result.append(extra, 0, end - committedLen)
            return result.toString()
        }
    }

    internal class IncrementalToolStreamCleaner {
        private val committed = StringBuilder()
        private val pending = StringBuilder()

        var sawToolMarker: Boolean = false
            private set

        fun append(chunk: String): String {
            if (chunk.isEmpty()) return currentCleanContent()

            if (pending.isEmpty() && chunk.indexOf('<') < 0 && chunk.indexOf('«') < 0) {
                committed.append(chunk)
                return trimmedString(committed)
            }

            pending.append(chunk)
            compactPending()
            return currentCleanContent()
        }

        fun currentCleanContent(): String {
            if (pending.isEmpty()) return trimmedString(committed)
            val cleanedPending = stripToolCodeUntrimmed(pending.toString())
            return if (cleanedPending.isEmpty()) {
                trimmedString(committed)
            } else {
                trimmedString(committed, cleanedPending)
            }
        }

        private fun compactPending() {
            var p = pending.toString()

            if (p.contains(TOOL_CODE_OPEN) && p.contains(TOOL_CODE_CLOSE)) {
                val stripped = TOOL_CODE_BLOCK_REGEX.replace(p, "")
                if (stripped.length != p.length) {
                    sawToolMarker = true
                    p = stripped
                }
            }

            if (!p.contains(TOOL_CODE_OPEN)) {
                if (p.contains(TOOL_CODE_CLOSE)) {
                    sawToolMarker = true
                    p = p.replace(TOOL_CODE_CLOSE, "")
                }
                if (p.contains(TOOL_CALL_OPEN) && p.contains(TOOL_CALL_CLOSE)) {
                    val afterJson = TOOL_CALL_JSON_BLOCK_REGEX.replace(p, "")
                    val afterBlock = if (afterJson.contains(TOOL_CALL_OPEN)) {
                        TOOL_CALL_BLOCK_REGEX.replace(afterJson, "")
                    } else {
                        afterJson
                    }
                    if (afterBlock.length != p.length) {
                        sawToolMarker = true
                        p = afterBlock
                    }
                }
                if (!p.contains(TOOL_CALL_OPEN) && p.contains(TOOL_CALL_CLOSE)) {
                    sawToolMarker = true
                    p = p.replace(TOOL_CALL_CLOSE, "")
                }
            }

            var holdIndex = p.length
            val openCodeIdx = p.indexOf(TOOL_CODE_OPEN)
            if (openCodeIdx >= 0) {
                sawToolMarker = true
                holdIndex = minOf(holdIndex, openCodeIdx)
            }
            val openCallIdx = p.indexOf(TOOL_CALL_OPEN)
            if (openCallIdx >= 0) {
                sawToolMarker = true
                holdIndex = minOf(holdIndex, openCallIdx)
            }
            if (holdIndex == p.length) {
                val partialIdx = findTrailingMarkerPrefixStart(p)
                if (partialIdx >= 0) {
                    holdIndex = partialIdx
                }
            }

            if (holdIndex > 0) {
                var flushable = p.substring(0, holdIndex)
                if (flushable.contains(TOOL_CODE_CLOSE)) {
                    sawToolMarker = true
                    flushable = flushable.replace(TOOL_CODE_CLOSE, "")
                }
                if (flushable.contains(TOOL_CALL_CLOSE)) {
                    sawToolMarker = true
                    flushable = flushable.replace(TOOL_CALL_CLOSE, "")
                }
                committed.append(flushable)
            }

            pending.setLength(0)
            if (holdIndex < p.length) {
                pending.append(p, holdIndex, p.length)
            }
        }
    }
}