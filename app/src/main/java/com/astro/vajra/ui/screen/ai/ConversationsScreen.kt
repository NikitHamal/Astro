package com.astro.vajra.ui.screen.ai

import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astro.vajra.data.repository.Conversation
import com.astro.vajra.ui.theme.AppTheme
import com.astro.vajra.ui.theme.NeoVedicTokens
import com.astro.vajra.ui.theme.SpaceGroteskFamily
import com.astro.vajra.ui.theme.PoppinsFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(
    conversations: List<Conversation>,
    onConversationClick: (Long) -> Unit,
    onNewConversation: () -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onBack: () -> Unit
) {
    val colors = AppTheme.current
    var showDeleteDialog by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        containerColor = colors.ScreenBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Astrologer AI",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        color = colors.TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.TextSecondary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNewConversation) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "New Chat",
                            tint = colors.AccentGold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.ScreenBackground
                )
            )
        }
    ) { paddingValues ->
        if (conversations.isEmpty()) {
            EmptyState(onNewConversation = onNewConversation)
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = NeoVedicTokens.ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceSM)
            ) {
                item {
                    Spacer(modifier = Modifier.height(NeoVedicTokens.SpaceXS))
                    Text(
                        "Recent Conversations",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = colors.TextMuted,
                        modifier = Modifier.padding(start = NeoVedicTokens.SpaceXS)
                    )
                    Spacer(modifier = Modifier.height(NeoVedicTokens.SpaceXS))
                }

                items(conversations, key = { it.id }) { conversation ->
                    ConversationCard(
                        conversation = conversation,
                        onClick = { onConversationClick(conversation.id) },
                        onDelete = { showDeleteDialog = conversation.id }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(NeoVedicTokens.SpaceXL))
                }
            }
        }
    }

    showDeleteDialog?.let { conversationId ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = {
                Text(
                    "Delete Conversation",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    "Are you sure you want to delete this conversation? This cannot be undone.",
                    fontFamily = PoppinsFontFamily
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteConversation(conversationId)
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.ErrorColor)
                ) {
                    Text("Delete", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancel", fontFamily = SpaceGroteskFamily)
                }
            },
            containerColor = colors.CardBackground,
            titleContentColor = colors.TextPrimary,
            textContentColor = colors.TextSecondary
        )
    }
}

@Composable
private fun EmptyState(onNewConversation: () -> Unit) {
    val colors = AppTheme.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceMD)
        ) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = colors.AccentGold
            )
            Text(
                "Ask the Stars",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = colors.TextPrimary
            )
            Text(
                "Your personal Vedic astrologer AI.\nGet insights about your birth chart,\ndashas, transits, yogas, and more.",
                fontFamily = PoppinsFontFamily,
                fontSize = 14.sp,
                color = colors.TextMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 22.sp
            )
            Spacer(modifier = Modifier.height(NeoVedicTokens.SpaceSM))
            Button(
                onClick = onNewConversation,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.AccentGold,
                    contentColor = colors.ButtonText
                ),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Start New Chat",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ConversationCard(
    conversation: Conversation,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AppTheme.current
    val colors = AppTheme.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = colors.CardBackground),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(NeoVedicTokens.SpaceMD),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = colors.AccentGold
            )
            Spacer(modifier = Modifier.width(NeoVedicTokens.SpaceMD))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    conversation.title.ifBlank { "Untitled Chat" },
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    formatTimestamp(conversation.updatedAt),
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.sp,
                    color = colors.TextMuted
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Delete",
                    modifier = Modifier.size(18.dp),
                    tint = colors.TextMuted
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

private val NeoVedicTokens.Companion.SpaceXS: androidx.compose.ui.unit.Dp
    get() = com.astro.vajra.ui.theme.NeoVedicTokens.SpaceXS