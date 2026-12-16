package com.jyotish.sakha.data.ai.provider

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.UnknownServiceException

class AiHttpClientCleartextTest {

    @Test
    fun isLoopbackUrl_matchesOnly127001AndLocalhost() {
        assertTrue(AiHttpClient.isLoopbackUrl("http://127.0.0.1:11434/v1"))
        assertTrue(AiHttpClient.isLoopbackUrl("http://127.0.0.1/v1"))
        assertTrue(AiHttpClient.isLoopbackUrl("http://localhost:11434/v1"))
        assertTrue(AiHttpClient.isLoopbackUrl("http://LOCALHOST:11434/v1"))
        assertTrue(AiHttpClient.isLoopbackUrl("https://127.0.0.1:11434/v1"))
        assertTrue(AiHttpClient.isLoopbackUrl("  http://localhost/api/tags  "))

        assertFalse(AiHttpClient.isLoopbackUrl("http://192.168.1.20:11434/v1"))
        assertFalse(AiHttpClient.isLoopbackUrl("http://10.0.2.2:11434/v1"))
        assertFalse(AiHttpClient.isLoopbackUrl("http://ollama.local:11434/v1"))
        assertFalse(AiHttpClient.isLoopbackUrl("http://localhost.evil.com:11434/v1"))
        assertFalse(AiHttpClient.isLoopbackUrl("https://api.openai.com/v1"))
        assertFalse(AiHttpClient.isLoopbackUrl("http://"))
        assertFalse(AiHttpClient.isLoopbackUrl(""))
    }

    @Test
    fun isNonLoopbackCleartextUrl_flagsOnlyNonLoopbackHttp() {
        assertFalse(AiHttpClient.isNonLoopbackCleartextUrl("http://127.0.0.1:11434/v1"))
        assertFalse(AiHttpClient.isNonLoopbackCleartextUrl("http://localhost:11434/v1"))
        assertFalse(AiHttpClient.isNonLoopbackCleartextUrl("http://LOCALHOST:11434/v1"))
        assertFalse(AiHttpClient.isNonLoopbackCleartextUrl("https://192.168.1.20:11434/v1"))
        assertFalse(AiHttpClient.isNonLoopbackCleartextUrl("https://api.openai.com/v1"))
        assertFalse(AiHttpClient.isNonLoopbackCleartextUrl("http://"))
        assertFalse(AiHttpClient.isNonLoopbackCleartextUrl(""))

        assertTrue(AiHttpClient.isNonLoopbackCleartextUrl("http://192.168.1.20:11434/v1"))
        assertTrue(AiHttpClient.isNonLoopbackCleartextUrl("HTTP://10.0.2.2:11434/v1"))
        assertTrue(AiHttpClient.isNonLoopbackCleartextUrl("http://ollama.local:11434/v1"))
        assertTrue(AiHttpClient.isNonLoopbackCleartextUrl("http://localhost.evil.com/v1"))
    }

    @Test
    fun wrapCleartextException_formatsAndroidCleartextPolicyError() {
        val raw = IOException("CLEARTEXT communication to 192.168.1.20 not permitted by network security policy")
        val wrapped = AiHttpClient.wrapCleartextException(raw, "http://192.168.1.20:11434/v1/chat/completions")

        assertTrue(AiHttpClient.isCleartextPolicyError(raw))
        assertSame(raw, wrapped.cause)
        val msg = wrapped.message.orEmpty()
        assertTrue(msg.contains("192.168.1.20"))
        assertTrue(msg.contains("https://"))
        assertTrue(msg.contains("http://127.0.0.1:11434/v1"))
    }

    @Test
    fun wrapCleartextException_handlesUnknownServiceExceptionAndNestedCause() {
        val unknownService = UnknownServiceException("CLEARTEXT communication to ollama.local not permitted by network security policy")
        val wrappedDirect = AiHttpClient.wrapCleartextException(unknownService, "http://ollama.local:11434/v1/models")
        assertSame(unknownService, wrappedDirect.cause)
        assertTrue(wrappedDirect.message.orEmpty().contains("https://"))

        val nested = IOException("Failed to connect", IOException("Cleartext HTTP traffic to 10.0.2.2 not permitted"))
        val wrappedNested = AiHttpClient.wrapCleartextException(nested, "http://10.0.2.2:11434/v1/models")
        assertSame(nested, wrappedNested.cause)
        assertTrue(wrappedNested.message.orEmpty().contains("10.0.2.2"))
    }

    @Test
    fun wrapCleartextException_leavesOtherIoExceptionsUnchanged() {
        val other = IOException("Connection refused")
        val result = AiHttpClient.wrapCleartextException(other, "http://127.0.0.1:11434/v1/models")

        assertFalse(AiHttpClient.isCleartextPolicyError(other))
        assertSame(other, result)
        assertEquals("Connection refused", result.message)
    }
}
