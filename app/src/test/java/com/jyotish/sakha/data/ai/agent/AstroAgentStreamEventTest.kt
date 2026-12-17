package com.jyotish.sakha.data.ai.agent

import com.jyotish.sakha.data.ai.provider.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AstroAgentStreamEventTest {

    private fun testConfig() = ProviderConfig(
        id = "fake",
        name = "Fake Provider",
        description = "Test provider",
        protocol = ProviderProtocol.OPENAI_RESPONSES,
        baseUrl = "http://127.0.0.1:1",
        apiKey = "test-key",
        requiresApiKey = false
    )

    private fun testSettings() = AiGenerationSettings(
        attachChartDossier = false,
        enableTools = true,
        maxAgentSteps = 4
    )

    @Test
    fun runAgentStream_readsThinkingFromBothTextAndThinkingFields() = runBlocking {
        val provider = object : AiProvider {
            override val protocol = ProviderProtocol.OPENAI_RESPONSES
            override suspend fun fetchModels(config: ProviderConfig) = Result.success(emptyList<ProviderModel>())
            override fun chatStream(
                messages: List<AiMessage>,
                model: String,
                config: ProviderConfig,
                settings: AiGenerationSettings,
                tools: List<ToolDefinition>?
            ): Flow<StreamEvent> = flow {
                emit(StreamEvent(type = "thinking", text = "Part 1. "))
                emit(StreamEvent(type = "thinking", text = null, thinking = "Part 2."))
                emit(StreamEvent(type = "content", text = "Final answer"))
                emit(StreamEvent(type = "finish", finishReason = "stop"))
            }
        }

        val agent = AstroAgent().apply {
            resolveProvider = { _, _ -> provider to testConfig() }
            settingsProvider = { testSettings() }
            executeTool = { _, _ -> mapOf("ok" to true) }
        }

        val events = agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Hello")),
            providerId = "fake",
            model = "test-model"
        ).toList()

        val thinkingEvents = events.filter { it.type == "thinking" }
        assertEquals(2, thinkingEvents.size)
        assertEquals("Part 1. ", thinkingEvents[0].text)
        assertEquals("Part 1. ", thinkingEvents[0].fullThinking)
        assertEquals("Part 2.", thinkingEvents[1].text)
        assertEquals("Part 1. Part 2.", thinkingEvents[1].fullThinking)

        val doneEvent = events.last { it.type == "done" }
        assertEquals("Final answer", doneEvent.text)
        assertEquals("Part 1. Part 2.", doneEvent.thinking)
    }

    @Test
    fun runAgentStream_collectsDoneToolCallsAndDeduplicatesWithToolCallEvents() = runBlocking {
        var turn = 0
        val executedCalls = mutableListOf<ToolCall>()

        val provider = object : AiProvider {
            override val protocol = ProviderProtocol.OPENAI_RESPONSES
            override suspend fun fetchModels(config: ProviderConfig) = Result.success(emptyList<ProviderModel>())
            override fun chatStream(
                messages: List<AiMessage>,
                model: String,
                config: ProviderConfig,
                settings: AiGenerationSettings,
                tools: List<ToolDefinition>?
            ): Flow<StreamEvent> = flow {
                turn++
                if (turn == 1) {
                    val call1 = ToolCall(id = "call_1", name = "get_vedic_factors", arguments = "{}")
                    val call2 = ToolCall(id = "call_2", name = "get_transit_snapshot", arguments = "{}")
                    // Emit call1 via tool_call, and both call1 (duplicate) and call2 via done
                    emit(StreamEvent(type = "tool_call", toolCall = call1))
                    emit(StreamEvent(type = "done", toolCalls = listOf(call1, call2)))
                } else {
                    emit(StreamEvent(type = "content", text = "All done after tools"))
                    emit(StreamEvent(type = "finish", finishReason = "stop"))
                }
            }
        }

        val agent = AstroAgent().apply {
            resolveProvider = { _, _ -> provider to testConfig() }
            settingsProvider = { testSettings() }
            executeTool = { call, _ ->
                if (call.name != "get_current_profile") {
                    executedCalls.add(call)
                }
                mapOf("ok" to true, "tool" to call.name)
            }
        }

        val events = agent.runAgentStream(
            messages = listOf(AiMessage(role = "user", content = "Analyze my chart")),
            providerId = "fake",
            model = "test-model"
        ).toList()

        assertEquals(2, turn)
        assertEquals(listOf("call_1", "call_2"), executedCalls.map { it.id })

        val toolCallsEvent = events.first { it.type == "tool_calls" }
        assertEquals(listOf("call_1", "call_2"), toolCallsEvent.toolCalls?.map { it.id })

        // Only one final "done" event emitted by AstroAgent after step 2
        val doneEvents = events.filter { it.type == "done" }
        assertEquals(1, doneEvents.size)
        assertEquals("All done after tools", doneEvents.single().text)
        assertTrue(events.any { it.type == "finish" })
    }
}
