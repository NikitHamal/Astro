package com.jyotish.sakha.ui.screen.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.data.ai.provider.ProviderInfo
import com.jyotish.sakha.data.ai.provider.ProviderModel
import com.jyotish.sakha.data.repository.ChatMessage
import com.jyotish.sakha.ui.components.common.JyotishIconAction
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.illustration.SakhaMascot
import com.jyotish.sakha.ui.illustration.SakhaPose
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import kotlinx.coroutines.delay

private const val DEEP_TAIL = "Consider all minor and major details, factors, aspects, doshas, yogas and the chhaya graha related things as well. " +
    "Deeply investigate and analyze. Tell what experiences the native is currently going through, and in upcoming times, 5 predictions. " +
    "Do full and deep analysis. Tell 15+ facts about the native's life events to verify first. " +
    "Also tell any 5 warnings or advice I should know but am not aware of, accurately if there are. Show your full power."

private val STARTERS = listOf(
    "Love and marriage" to "Tell me deeply about this native's love, relationship, and marital life very very deeply. $DEEP_TAIL",
    "Career and money" to "Tell me deeply about this native's career, status and wealth. $DEEP_TAIL",
    "Dasha and next 5 years" to "Tell me deeply about this native's running dashas across every system and what the next 5 years hold. $DEEP_TAIL",
    "Full life reading" to "Give me a full, deep reading of this native's whole life: personality, family, health, career, love and spiritual path. $DEEP_TAIL"
)

@Composable
fun AiChatScreen(
    messages: List<ChatMessage>,
    isProcessing: Boolean,
    processingStep: Int,
    processingToolName: String?,
    processingStatus: String,
    error: String?,
    conversationTitle: String,
    providerId: String,
    modelId: String,
    availableProviders: List<ProviderInfo>,
    availableModels: List<ProviderModel>,
    onSendMessage: (String) -> Unit,
    onSelectProvider: (String) -> Unit,
    onSelectModel: (String) -> Unit,
    onBack: () -> Unit,
    onNewConversation: () -> Unit,
    onDismissError: () -> Unit,
    onCancelProcessing: () -> Unit = {},
    steps: List<TimelineStep> = emptyList(),
    streamText: String = "",
    startedAt: Long = 0L,
    onOpenModels: () -> Unit = {},
    hasMoreMessages: Boolean = false,
    isLoadingOlderMessages: Boolean = false,
    onLoadOlderMessages: () -> Unit = {}
) {
    val colors = AppTheme.current
    var inputText by remember { mutableStateOf(TextFieldValue("")) }
    var showModelSelector by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val visible = messages.filter { it.role != "tool" }
    val rows = visible.size + (if (hasMoreMessages) 1 else 0) + if (isProcessing) 1 else 0
    val latestVisibleKey = visible.lastOrNull()?.let { "${it.id}_${it.role}_${it.createdAt}" }

    LaunchedEffect(latestVisibleKey, isProcessing, steps.size) {
        if (rows > 0) listState.animateScrollToItem(index = rows - 1)
    }
    LaunchedEffect(streamText.length / 400) {
        if (isProcessing && rows > 0) listState.animateScrollToItem(index = rows - 1)
    }
    LaunchedEffect(error) {
        if (error != null) {
            delay(8000L)
            onDismissError()
        }
    }

    fun send() {
        val text = inputText.text.trim()
        if (text.isNotEmpty() && !isProcessing) {
            onSendMessage(text)
            inputText = TextFieldValue("")
        }
    }

    Scaffold(
        containerColor = colors.ScreenBackground,
        topBar = {
            JyotishPageHeader(
                title = conversationTitle.ifBlank { "Astrologer" },
                onBack = onBack,
                actions = {
                    JyotishIconAction(icon = Icons.Outlined.Tune, onClick = onOpenModels, contentDescription = "AI models")
                    JyotishIconAction(icon = Icons.Outlined.Add, onClick = onNewConversation, contentDescription = "New chat")
                }
            )
        },
        bottomBar = {
            Column(modifier = Modifier.background(colors.ScreenBackground).imePadding().padding(horizontal = JyotishTokens.ScreenPadding, vertical = 8.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(colors.CardBackground)
                        .border(JyotishTokens.HairlineWidth, colors.BorderColor, RoundedCornerShape(26.dp))
                        .padding(start = 6.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp, max = 140.dp),
                        placeholder = { Text("Ask about this chart", style = JyotishTypeScale.Body, color = colors.TextMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.CardBackground,
                            unfocusedBorderColor = colors.CardBackground,
                            focusedContainerColor = colors.CardBackground,
                            unfocusedContainerColor = colors.CardBackground,
                            cursorColor = colors.TextPrimary,
                            focusedTextColor = colors.TextPrimary,
                            unfocusedTextColor = colors.TextPrimary
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                        maxLines = 6
                    )
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.ChipBackground)
                                .clickable { showModelSelector = true }
                                .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                currentLabel(availableProviders, providerId, modelId),
                                style = JyotishTypeScale.Meta,
                                color = colors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.TextMuted)
                        }
                        Spacer(Modifier.weight(1f))
                        val canSend = inputText.text.isNotBlank() && !isProcessing
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(if (isProcessing || canSend) RoundedCornerShape(20.dp) else CircleShape)
                                .background(if (isProcessing || canSend) colors.TextPrimary else colors.ChipBackground)
                                .clickable(enabled = isProcessing || canSend) { if (isProcessing) onCancelProcessing() else send() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isProcessing) Icons.Filled.Stop else Icons.Filled.ArrowUpward,
                                contentDescription = if (isProcessing) "Stop" else "Send",
                                modifier = Modifier.size(18.dp),
                                tint = if (isProcessing || canSend) colors.ScreenBackground else colors.TextMuted
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (visible.isEmpty() && !isProcessing) {
                ChatEmptyState(onPick = { inputText = TextFieldValue(it) })
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = JyotishTokens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    if (hasMoreMessages) {
                        item(key = "load_older") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isLoadingOlderMessages) "Loading earlier messages..." else "Load earlier messages",
                                    style = JyotishTypeScale.Meta,
                                    color = colors.TextMuted,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.ChipBackground)
                                        .clickable(enabled = !isLoadingOlderMessages) { onLoadOlderMessages() }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    items(visible, key = { "${it.id}_${it.role}_${it.createdAt}" }) { message ->
                        if (message.role == "user") UserBubble(message.content) else FinishedTurn(message)
                    }
                    if (isProcessing) {
                        item(key = "live") { LiveTurn(steps, streamText, startedAt, onCancelProcessing) }
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }

            error?.let { errorMsg ->
                Snackbar(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).clickable { onDismissError() },
                    containerColor = colors.ErrorColor,
                    contentColor = colors.ButtonText
                ) {
                    Text(errorMsg, style = JyotishTypeScale.BodyCompact)
                }
            }
        }
    }

    if (showModelSelector) {
        ModelSelectorSheet(
            providers = availableProviders,
            currentProviderId = providerId,
            currentModelId = modelId,
            onSelect = { p, m ->
                if (p != providerId) onSelectProvider(p)
                onSelectModel(m)
            },
            onDismiss = { showModelSelector = false },
            onOpenSettings = onOpenModels
        )
    }
}

@Composable
private fun ChatEmptyState(onPick: (String) -> Unit) {
    val colors = AppTheme.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = JyotishTokens.ScreenPadding, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SakhaMascot(pose = SakhaPose.Consulting, sizeDp = 104.dp)
        Spacer(Modifier.height(14.dp))
        Text("Ask your astrologer", style = JyotishTypeScale.DisplayTitle, color = colors.TextPrimary)
        Spacer(Modifier.height(18.dp))
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            STARTERS.forEachIndexed { i, (label, prompt) ->
                val shape = RoundedCornerShape(
                    topStart = if (i == 0) 22.dp else 8.dp, topEnd = if (i == 0) 22.dp else 8.dp,
                    bottomStart = if (i == STARTERS.lastIndex) 22.dp else 8.dp, bottomEnd = if (i == STARTERS.lastIndex) 22.dp else 8.dp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth().clip(shape)
                        .background(colors.CardBackground)
                        .border(JyotishTokens.HairlineWidth, colors.BorderColor, shape)
                        .clickable { onPick(prompt) }
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                ) {
                    Text(label, style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                }
            }
        }
    }
}
