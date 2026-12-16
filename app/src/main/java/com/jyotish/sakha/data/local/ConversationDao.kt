package com.jyotish.sakha.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM ai_conversations ORDER BY updatedAt DESC")
    fun getAllConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM ai_conversations WHERE id = :id")
    suspend fun getConversationById(id: Long): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Update
    suspend fun updateConversation(conversation: ConversationEntity)

    @Query("DELETE FROM ai_conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)

    @Query("SELECT * FROM ai_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun getMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM ai_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getMessagesForConversationSync(conversationId: Long): List<MessageEntity>

    @Query(
        "SELECT * FROM ai_messages WHERE conversationId = :conversationId " +
            "ORDER BY createdAt DESC, id DESC LIMIT :limit"
    )
    fun getRecentMessages(conversationId: Long, limit: Int = 100): Flow<List<MessageEntity>>

    @Query(
        "SELECT * FROM ai_messages WHERE conversationId = :conversationId " +
            "ORDER BY createdAt DESC, id DESC LIMIT :limit"
    )
    suspend fun getRecentMessagesSync(conversationId: Long, limit: Int = 100): List<MessageEntity>

    @Query(
        "SELECT * FROM ai_messages WHERE conversationId = :conversationId " +
            "AND createdAt < :beforeCreatedAt ORDER BY createdAt DESC, id DESC LIMIT :limit"
    )
    suspend fun getMessagesBeforeSync(
        conversationId: Long,
        beforeCreatedAt: Long,
        limit: Int = 100
    ): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Query("DELETE FROM ai_messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: Long)

    @Query("SELECT COUNT(*) FROM ai_messages WHERE conversationId = :conversationId")
    suspend fun getMessageCount(conversationId: Long): Int
}