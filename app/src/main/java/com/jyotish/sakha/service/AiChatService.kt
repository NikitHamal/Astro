package com.jyotish.sakha.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.jyotish.sakha.MainActivity
import com.jyotish.sakha.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AiChatService : Service() {

    companion object {
        const val CHANNEL_ID = "ai_chat_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.jyotish.sakha.ACTION_START_AI_CHAT"
        const val ACTION_STOP = "com.jyotish.sakha.ACTION_STOP_AI_CHAT"
        const val ACTION_UPDATE = "com.jyotish.sakha.ACTION_UPDATE_AI_CHAT"
        const val EXTRA_CONVERSATION_ID = "conversation_id"
        const val EXTRA_STATUS_TEXT = "status_text"

        val isRunning = MutableStateFlow(false)
        val progressState = MutableStateFlow(ProgressState())
        internal val notificationText = MutableStateFlow<String?>(null)

        fun start(context: Context, conversationId: Long = 0) {
            val intent = Intent(context, AiChatService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_CONVERSATION_ID, conversationId)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            isRunning.value = false
            progressState.value = ProgressState()
            notificationText.value = null
            val intent = Intent(context, AiChatService::class.java)
            context.stopService(intent)
        }

        fun updateNotification(context: Context, statusText: String) {
            if (!isRunning.value) return
            notificationText.value = statusText
        }
    }

    data class ProgressState(
        val isProcessing: Boolean = false,
        val step: Int = 0,
        val maxSteps: Int = 5,
        val currentToolName: String? = null,
        val statusText: String = ""
    )

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var notificationManager: NotificationManager? = null
    internal var stopSelfAction: (() -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
        serviceScope.launch {
            notificationText.collect { text ->
                if (isRunning.value && !text.isNullOrBlank()) {
                    updateNotification(text)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelfAction?.invoke() ?: stopSelf()
            return START_NOT_STICKY
        }
        when (intent.action) {
            ACTION_STOP -> {
                stopSelfAction?.invoke() ?: stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val initialText = notificationText.value?.takeIf { it.isNotBlank() }
                    ?: "Astrologer AI is thinking..."
                val notification = buildNotification(initialText)
                startForeground(NOTIFICATION_ID, notification)
                isRunning.value = true
            }
            ACTION_UPDATE -> {
                if (isRunning.value) {
                    val statusText = intent.getStringExtra(EXTRA_STATUS_TEXT) ?: "Processing..."
                    updateNotification(statusText)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        isRunning.value = false
        progressState.value = ProgressState()
        notificationText.value = null
        super.onDestroy()
    }

    fun updateNotification(text: String) {
        val notification = buildNotification(text)
        notificationManager?.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(statusText: String): Notification {
        val stopIntent = Intent(this, AiChatService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this, 0, contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Astrologer AI")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setContentIntent(contentPendingIntent)
            .addAction(NotificationCompat.Action.Builder(
                null, "Stop", stopPendingIntent
            ).build())
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (notificationManager?.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "AI Chat",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "AI chat processing status"
            setShowBadge(false)
        }
        notificationManager?.createNotificationChannel(channel)
    }
}