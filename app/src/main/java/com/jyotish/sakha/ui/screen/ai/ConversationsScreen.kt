package com.jyotish.sakha.ui.screen.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.data.repository.Conversation
import com.jyotish.sakha.ui.components.common.JyotishCard
import com.jyotish.sakha.ui.components.common.JyotishEmptyState
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.displayCaps

@Composable
fun ConversationsScreen(
    conversations: List<Conversation>,
    onConversationClick: (Long) -> Unit,
    onNewConversation: () -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onBack: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = AppTheme.ScreenBackground,
        topBar = {
            JyotishPageHeader(
                title = "Astrologer AI",
                subtitle = "Conversations",
                onBack = onBack,
                actionIcon = Icons.Filled.Add,
                onAction = onNewConversation
            )
        }
    ) { paddingValues ->
        if (conversations.isEmpty()) {
            JyotishEmptyState(
                modifier = Modifier.padding(paddingValues),
                title = "Ask the Stars",
                subtitle = "Your personal Vedic astrologer. Ask about your birth " +
                    "chart, dashas, transits, yogas and more.",
                icon = Icons.Outlined.AutoAwesome,
                action = {
                    TextButton(
                        onClick = onNewConversation,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = AppTheme.TextPrimary
                        )
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(JyotishTokens.SpaceXS))
                        Text(
                            text = displayCaps("Start new chat"),
                            style = JyotishTypeScale.Action
                        )
                    }
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = JyotishTokens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(JyotishTokens.SpaceSM)
            ) {
                item {
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                    Text(
                        text = displayCaps("Recent"),
                        style = JyotishTypeScale.Eyebrow,
                        color = AppTheme.TextMuted,
                        modifier = Modifier.padding(start = JyotishTokens.SpaceXXS)
                    )
                    Spacer(modifier = Modifier.height(JyotishTokens.SpaceXS))
                }

                items(conversations, key = { it.id }) { conversation ->
                    ConversationCard(
                        conversation = conversation,
                        onClick = { onConversationClick(conversation.id) },
                        onDelete = { showDeleteDialog = conversation.id }
                    )
                }

                item { Spacer(modifier = Modifier.height(JyotishTokens.ScreenBottomInset)) }
            }
        }
    }

    val pendingDelete = showDeleteDialog
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = {
                Text(
                    text = "Delete conversation",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = "This removes the conversation and everything in it. " +
                        "It cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteConversation(pendingDelete)
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = AppTheme.ErrorColor)
                ) {
                    Text(text = displayCaps("Delete"), style = JyotishTypeScale.Action)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = AppTheme.TextMuted)
                ) {
                    Text(text = displayCaps("Cancel"), style = JyotishTypeScale.Action)
                }
            },
            shape = MaterialTheme.shapes.large,
            containerColor = AppTheme.DialogBackground,
            titleContentColor = AppTheme.TextPrimary,
            textContentColor = AppTheme.TextSecondary
        )
    }
}

@Composable
private fun ConversationCard(
    conversation: Conversation,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    JyotishCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = AppTheme.TextMuted
            )
            Spacer(modifier = Modifier.width(JyotishTokens.SpaceSM))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = conversation.title.ifBlank { "Untitled chat" },
                    style = JyotishTypeScale.CardTitle,
                    color = AppTheme.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(JyotishTokens.SpaceXXS))
                Text(
                    text = formatTimestamp(conversation.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.TextMuted
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Delete",
                    modifier = Modifier.size(18.dp),
                    tint = AppTheme.TextMuted
                )
            }
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60_000 -> "Just now"
        diff < 3_600_000 -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3_600_000}h ago"
        diff < 604_800_000 -> "${diff / 86_400_000}d ago"
        else -> {
            val sdf = java.text.SimpleDateFormat("MMM dd", java.util.Locale.getDefault())
            sdf.format(java.util.Date(timestamp))
        }
    }
}
