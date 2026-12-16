package com.jyotish.sakha.data.ai.provider

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SseLogSnippetTest {

    @Test
    fun safeLogSnippet_truncatesAndRedactsSecrets() {
        val longMalformed = "data: {\"error\":\"bad\"\n\t\"token\":\"Bearer secret_token_12345\",\"key\":\"sk-live-abcdef123456\"} " + "x".repeat(200)
        val snippet = AiHttpClient.safeLogSnippet(longMalformed, maxChars = 120)

        assertTrue(snippet.length <= 123)
        assertTrue(snippet.endsWith("..."))
        assertFalse(snippet.contains("\n"))
        assertFalse(snippet.contains("secret_token_12345"))
        assertFalse(snippet.contains("sk-live-abcdef123456"))
        assertTrue(snippet.contains("[REDACTED]"))
    }
}
