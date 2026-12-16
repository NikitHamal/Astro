package com.jyotish.sakha.data.repository

import android.util.Log
import com.jyotish.sakha.data.ai.provider.AiMessage
import com.jyotish.sakha.data.ai.provider.ToolCall
import com.jyotish.sakha.data.local.ConversationDao
import com.jyotish.sakha.data.local.ConversationEntity
import com.jyotish.sakha.data.local.MessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class Conversation(
    val id: Long,
    val title: String,
    val providerId: String,
    val model: String,
    val createdAt: Long,
    val updatedAt: Long,
    val pinned: Boolean,
    val qwenChatId: String?,
    val qwenParentId: String?
)

data class ChatMessage(
    val id: Long,
    val conversationId: Long,
    val role: String,
    val content: String,
    val thinking: String?,
    val toolCalls: List<ToolCall>,
    val toolCallId: String?,
    val toolName: String?,
    val createdAt: Long
)

@Singleton
class ConversationRepository @Inject constructor(
    private val conversationDao: ConversationDao
) {
    fun getAllConversations(): Flow<List<Conversation>> {
        return conversationDao.getAllConversations().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getConversationById(id: Long): Conversation? {
        return conversationDao.getConversationById(id)?.toDomain()
    }

    suspend fun createConversation(
        title: String,
        providerId: String,
        model: String,
        qwenChatId: String? = null,
        qwenParentId: String? = null
    ): Long {
        return conversationDao.insertConversation(
            ConversationEntity(
                title = title,
                providerId = providerId,
                model = model,
                qwenChatId = qwenChatId,
                qwenParentId = qwenParentId
            )
        )
    }

    suspend fun updateConversation(conversation: Conversation) {
        conversationDao.updateConversation(conversation.toEntity())
    }

    suspend fun deleteConversation(id: Long) {
        conversationDao.deleteConversation(id)
    }

    fun getMessagesForConversation(conversationId: Long): Flow<List<ChatMessage>> {
        return conversationDao.getMessagesForConversation(conversationId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getMessagesSync(conversationId: Long): List<ChatMessage> {
        return conversationDao.getMessagesForConversationSync(conversationId).map { it.toDomain() }
    }

    fun getRecentMessages(
        conversationId: Long,
        limit: Int = DEFAULT_MESSAGE_WINDOW
    ): Flow<List<ChatMessage>> {
        return conversationDao.getRecentMessages(conversationId, limit.coerceAtLeast(1)).map { entities ->
            entities.asReversed().map { it.toDomain() }
        }
    }

    suspend fun getRecentMessagesSync(
        conversationId: Long,
        limit: Int = DEFAULT_MESSAGE_WINDOW
    ): List<ChatMessage> {
        return conversationDao.getRecentMessagesSync(conversationId, limit.coerceAtLeast(1))
            .asReversed()
            .map { it.toDomain() }
    }

    suspend fun getMessagesBeforeSync(
        conversationId: Long,
        beforeCreatedAt: Long,
        limit: Int = DEFAULT_MESSAGE_WINDOW
    ): List<ChatMessage> {
        return conversationDao.getMessagesBeforeSync(
            conversationId = conversationId,
            beforeCreatedAt = beforeCreatedAt,
            limit = limit.coerceAtLeast(1)
        ).asReversed().map { it.toDomain() }
    }

    suspend fun addMessage(message: ChatMessage): Long {
        return conversationDao.insertMessage(message.toEntity())
    }

    suspend fun addMessages(messages: List<ChatMessage>) {
        conversationDao.insertMessages(messages.map { it.toEntity() })
    }

    suspend fun deleteMessagesForConversation(conversationId: Long) {
        conversationDao.deleteMessagesForConversation(conversationId)
    }

    suspend fun getMessageCount(conversationId: Long): Int {
        return conversationDao.getMessageCount(conversationId)
    }

    private fun ConversationEntity.toDomain() = Conversation(
        id = id,
        title = title,
        providerId = providerId,
        model = model,
        createdAt = createdAt,
        updatedAt = updatedAt,
        pinned = pinned,
        qwenChatId = qwenChatId,
        qwenParentId = qwenParentId
    )

    private fun Conversation.toEntity() = ConversationEntity(
        id = id,
        title = title,
        providerId = providerId,
        model = model,
        createdAt = createdAt,
        updatedAt = updatedAt,
        pinned = pinned,
        qwenChatId = qwenChatId,
        qwenParentId = qwenParentId
    )

    private fun MessageEntity.toDomain(): ChatMessage {
        val toolCalls = try {
            val arr = JSONArray(toolCallsJson ?: "[]")
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                ToolCall(
                    id = obj.optString("id", ""),
                    name = obj.optString("name", ""),
                    arguments = obj.optString("arguments", "{}")
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "toDomain: failed to deserialize toolCallsJson for messageId=$id", e)
            emptyList()
        }

        return ChatMessage(
            id = id,
            conversationId = conversationId,
            role = role,
            content = content,
            thinking = thinking,
            toolCalls = toolCalls,
            toolCallId = toolCallId,
            toolName = toolName,
            createdAt = createdAt
        )
    }

    private fun ChatMessage.toEntity() = MessageEntity(
        id = id,
        conversationId = conversationId,
        role = role,
        content = content,
        thinking = thinking,
        toolCallsJson = try {
            JSONArray(toolCalls.map { tc ->
                JSONObject().apply {
                    put("id", tc.id)
                    put("name", tc.name)
                    put("arguments", tc.arguments)
                }
            }).toString()
        } catch (e: Exception) {
            Log.e(TAG, "toEntity: failed to serialize toolCalls for messageId=$id", e)
            "[]"
        },
        toolCallId = toolCallId,
        toolName = toolName,
        createdAt = createdAt
    )

    companion object {
        private const val TAG = "ConversationRepo"
        const val DEFAULT_MESSAGE_WINDOW = 100
    }
}