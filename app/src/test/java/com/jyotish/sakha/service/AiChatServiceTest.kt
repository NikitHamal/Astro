package com.jyotish.sakha.service

import android.app.Service
import android.content.ComponentName
import android.content.ContextWrapper
import android.content.Intent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AiChatServiceTest {

    @Before
    fun setUp() {
        resetServiceState()
    }

    @After
    fun tearDown() {
        resetServiceState()
    }

    @Test
    fun stopCallsStopServiceAndNeverCallsStartService() {
        val context = RecordingContext()
        AiChatService.isRunning.value = true
        AiChatService.notificationText.value = "Step 1: Thinking..."

        AiChatService.stop(context)

        assertEquals(0, context.startServiceCalls)
        assertEquals(1, context.stopServiceCalls)
        assertFalse(AiChatService.isRunning.value)
        assertNull(AiChatService.notificationText.value)
    }

    @Test
    fun updateNotificationNeverCallsStartServiceAndRespectsIsRunning() {
        val context = RecordingContext()

        AiChatService.isRunning.value = false
        AiChatService.updateNotification(context, "Ignored while stopped")
        assertEquals(0, context.startServiceCalls)
        assertNull(AiChatService.notificationText.value)

        AiChatService.isRunning.value = true
        AiChatService.updateNotification(context, "Using: transit_analyzer")
        assertEquals(0, context.startServiceCalls)
        assertEquals("Using: transit_analyzer", AiChatService.notificationText.value)
    }

    @Test
    fun onStartCommandWithNullIntentStopsSelfAndReturnsStartNotSticky() {
        val service = AiChatService()
        var stopSelfCalled = false
        service.stopSelfAction = { stopSelfCalled = true }

        val result = service.onStartCommand(null, 0, 1)

        assertTrue(stopSelfCalled)
        assertEquals(Service.START_NOT_STICKY, result)
    }

    private fun resetServiceState() {
        AiChatService.isRunning.value = false
        AiChatService.progressState.value = AiChatService.ProgressState()
        AiChatService.notificationText.value = null
    }

    private class RecordingContext : ContextWrapper(null) {
        var startServiceCalls = 0
        var stopServiceCalls = 0

        override fun startService(service: Intent?): ComponentName? {
            startServiceCalls++
            return null
        }

        override fun stopService(name: Intent?): Boolean {
            stopServiceCalls++
            return true
        }
    }
}
