package com.jyotish.sakha.ui.navigation

import com.jyotish.sakha.ui.screen.ai.isNearBottom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiChatLifecycleAndScrollTest {

    @Test
    fun resolveBackStackEntryOrFallbackReturnsFallbackWhenAiChatMissing() {
        val fallbackEntry = "ai_models_entry"

        val resolved = resolveBackStackEntryOrFallback(fallbackEntry) {
            throw IllegalArgumentException("No destination with route ${Screen.AiChat.route} is on the back stack")
        }

        assertEquals(fallbackEntry, resolved)
    }

    @Test
    fun resolveBackStackEntryOrFallbackReturnsParentWhenAiChatPresent() {
        val parentEntry = "ai_chat_entry"
        val fallbackEntry = "ai_models_entry"

        val resolved = resolveBackStackEntryOrFallback(fallbackEntry) { parentEntry }

        assertEquals(parentEntry, resolved)
    }

    @Test
    fun shouldCancelChatOnDisposeDoesNotCancelWhenNavigatingToAiModels() {
        assertFalse(
            shouldCancelChatOnDispose(
                disposedEntryId = "chat-entry-1",
                currentEntryId = "models-entry-2",
                currentRoute = Screen.AiModels.route
            )
        )
    }

    @Test
    fun shouldCancelChatOnDisposeDoesNotCancelWhenStayingOnSameEntry() {
        assertFalse(
            shouldCancelChatOnDispose(
                disposedEntryId = "chat-entry-1",
                currentEntryId = "chat-entry-1",
                currentRoute = Screen.AiChat.route
            )
        )
    }

    @Test
    fun shouldCancelChatOnDisposeCancelsWhenLeavingAiChat() {
        assertTrue(
            shouldCancelChatOnDispose(
                disposedEntryId = "chat-entry-1",
                currentEntryId = "conversations-entry-0",
                currentRoute = Screen.AiConversations.route
            )
        )
        assertTrue(
            shouldCancelChatOnDispose(
                disposedEntryId = "chat-entry-1",
                currentEntryId = "chat-entry-2",
                currentRoute = Screen.AiChat.route
            )
        )
    }

    @Test
    fun isNearBottomTracksUserScrollPositionDuringStreaming() {
        // Empty list stays auto-scrollable
        assertTrue(
            isNearBottom(
                totalItemsCount = 0,
                lastVisibleIndex = null,
                lastVisibleItemEnd = null,
                viewportEndOffset = 1000
            )
        )

        // Trailing spacer visible -> at bottom
        assertTrue(
            isNearBottom(
                totalItemsCount = 10,
                lastVisibleIndex = 9,
                lastVisibleItemEnd = 1000,
                viewportEndOffset = 1000
            )
        )

        // Last live turn visible and within threshold -> near bottom
        assertTrue(
            isNearBottom(
                totalItemsCount = 10,
                lastVisibleIndex = 8,
                lastVisibleItemEnd = 1120,
                viewportEndOffset = 1000
            )
        )

        // User scrolled up within a tall streaming turn -> not near bottom
        assertFalse(
            isNearBottom(
                totalItemsCount = 10,
                lastVisibleIndex = 8,
                lastVisibleItemEnd = 1600,
                viewportEndOffset = 1000
            )
        )

        // User scrolled up to earlier messages -> not near bottom
        assertFalse(
            isNearBottom(
                totalItemsCount = 10,
                lastVisibleIndex = 4,
                lastVisibleItemEnd = 900,
                viewportEndOffset = 1000
            )
        )
    }
}
