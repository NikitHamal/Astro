package com.jyotish.sakha.data.repository

import androidx.room.Query
import com.jyotish.sakha.data.local.ConversationDao
import com.jyotish.sakha.data.local.ConversationEntity
import com.jyotish.sakha.data.local.MessageEntity
import com.jyotish.sakha.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationPaginationTest {

    private class FakeConversationDao(
        private val messages: List<MessageEntity>
    ) : ConversationDao {
        var unboundedSyncCalls = 0

        override fun getAllConversations(): Flow<List<ConversationEntity>> = flowOf(emptyList())
        override suspend fun getConversationById(id: Long): ConversationEntity? = null
        override suspend fun insertConversation(conversation: ConversationEntity): Long = 1L
        override suspend fun updateConversation(conversation: ConversationEntity) = Unit
        override suspend fun deleteConversation(id: Long) = Unit
        override fun getMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>> = flowOf(emptyList())

        override suspend fun getMessagesForConversationSync(conversationId: Long): List<MessageEntity> {
            unboundedSyncCalls++
            return messages.filter { it.conversationId == conversationId }.sortedBy { it.createdAt }
        }

        override fun getRecentMessages(conversationId: Long, limit: Int): Flow<List<MessageEntity>> {
            val rows = messages
                .filter { it.conversationId == conversationId }
                .sortedWith(compareByDescending<MessageEntity> { it.createdAt }.thenByDescending { it.id })
                .take(limit)
            return flowOf(rows)
        }

        override suspend fun getRecentMessagesSync(conversationId: Long, limit: Int): List<MessageEntity> {
            return messages
                .filter { it.conversationId == conversationId }
                .sortedWith(compareByDescending<MessageEntity> { it.createdAt }.thenByDescending { it.id })
                .take(limit)
        }

        override suspend fun getMessagesBeforeSync(
            conversationId: Long,
            beforeCreatedAt: Long,
            limit: Int
        ): List<MessageEntity> {
            return messages
                .filter { it.conversationId == conversationId && it.createdAt < beforeCreatedAt }
                .sortedWith(compareByDescending<MessageEntity> { it.createdAt }.thenByDescending { it.id })
                .take(limit)
        }

        override suspend fun insertMessage(message: MessageEntity): Long = message.id
        override suspend fun insertMessages(messages: List<MessageEntity>) = Unit
        override suspend fun deleteMessagesForConversation(conversationId: Long) = Unit
        override suspend fun getMessageCount(conversationId: Long): Int =
            messages.count { it.conversationId == conversationId }
    }

    @Test
    fun boundedQueries_loadLatest100MessagesAndFetchOlderPagesWithoutUnboundedSelect() = runBlocking {
        val totalMessages = 250
        val entities = (1..totalMessages).map { i ->
            MessageEntity(
                id = i.toLong(),
                conversationId = 42L,
                role = if (i % 2 == 1) "user" else "assistant",
                content = "msg-$i",
                createdAt = 1_000L + i
            )
        }
        val dao = FakeConversationDao(entities)
        val repo = ConversationRepository(dao)

        val (firstPage, hasMoreAfterFirst) = ChatViewModel.fetchInitialMessagePage(repo, 42L)
        assertEquals(0, dao.unboundedSyncCalls)
        assertEquals(100, firstPage.size)
        assertTrue(hasMoreAfterFirst)
        assertEquals("msg-151", firstPage.first().content)
        assertEquals("msg-250", firstPage.last().content)

        val (secondPage, hasMoreAfterSecond) = ChatViewModel.fetchOlderMessagePage(
            conversationRepository = repo,
            conversationId = 42L,
            beforeCreatedAt = firstPage.first().createdAt
        )
        assertEquals(100, secondPage.size)
        assertTrue(hasMoreAfterSecond)
        assertEquals("msg-51", secondPage.first().content)
        assertEquals("msg-150", secondPage.last().content)

        val (thirdPage, hasMoreAfterThird) = ChatViewModel.fetchOlderMessagePage(
            conversationRepository = repo,
            conversationId = 42L,
            beforeCreatedAt = secondPage.first().createdAt
        )
        assertEquals(50, thirdPage.size)
        assertFalse(hasMoreAfterThird)
        assertEquals("msg-1", thirdPage.first().content)
        assertEquals("msg-50", thirdPage.last().content)
        assertEquals(0, dao.unboundedSyncCalls)
    }

    @Test
    fun conversationDao_hasBoundedWindowSqlQueries() {
        val daoSource = java.io.File("src/main/java/com/jyotish/sakha/data/local/ConversationDao.kt").readText()
        assertTrue(daoSource.contains("ORDER BY createdAt DESC, id DESC LIMIT :limit"))
        assertTrue(daoSource.contains("createdAt < :beforeCreatedAt ORDER BY createdAt DESC, id DESC LIMIT :limit"))
    }
}
