package com.astro.vajra.ui.screen.ai

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astro.vajra.data.ai.provider.ProviderModel
import com.astro.vajra.data.ai.provider.ProviderInfo
import com.astro.vajra.data.ai.provider.AiProvider
import com.astro.vajra.data.ai.provider.QwenProvider
import com.astro.vajra.data.repository.ChatMessage
import com.astro.vajra.data.ai.provider.ToolCall
import com.astro.vajra.ui.theme.AppTheme
import com.astro.vajra.ui.theme.NeoVedicTokens
import com.astro.vajra.ui.theme.SpaceGroteskFamily
import com.astro.vajra.ui.theme.PoppinsFontFamily
import com.astro.vajra.ui.components.ThemedMarkdownText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    messages: List<ChatMessage>,
    isLoading: Boolean,
    isStreaming: Boolean,
    streamingText: String,
    streamingThinking: String?,
    currentToolCalls: List<ToolCall>,
    currentToolName: String?,
    currentToolResult: Any?,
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
    onDismissError: () -> Unit
) {
    val colors = AppTheme.current
    var inputText by remember { mutableStateOf(TextFieldValue("")) }
    var showModelSelector by remember { mutableStateOf(false) }
    var showThinking by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isStreaming, streamingText) {
        if (messages.isNotEmpty() || isStreaming) {
            listState.animateScrollToItem(
                index = maxOf(0, (messages.size + if (isStreaming) 1 else 0) - 1)
            )
        }
    }

    LaunchedEffect(error) {
        if (error != null) {
            showThinking = false
            delay(8000L)
            onDismissError()
        }
    }

    Scaffold(
        containerColor = colors.ScreenBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            conversationTitle.ifBlank { "Astrologer AI" },
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = colors.TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            formatModelName(modelId),
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            color = colors.TextMuted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = colors.TextSecondary)
                    }
                },
                actions = {
                    IconButton(onClick = { showModelSelector = true }) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Model", tint = colors.AccentGold)
                    }
                    IconButton(onClick = onNewConversation) {
                        Icon(Icons.Outlined.Add, contentDescription = "New Chat", tint = colors.TextSecondary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.ScreenBackground)
            )
        },
        bottomBar = {
            Column(modifier = Modifier.background(colors.ScreenBackground).imePadding()) {
                if (isLoading && !isStreaming) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = NeoVedicTokens.ScreenPadding),
                        color = colors.AccentGold,
                        trackColor = colors.CardBackground
                    )
                }

                if (currentToolName != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.CardBackground)
                            .padding(horizontal = NeoVedicTokens.ScreenPadding, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = colors.AccentTeal
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Using: $currentToolName",
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.sp,
                            color = colors.AccentTeal
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NeoVedicTokens.ScreenPadding, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp, max = 120.dp),
                        placeholder = {
                            Text(
                                "Ask the astrologer...",
                                fontFamily = PoppinsFontFamily,
                                color = colors.TextMuted
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.AccentGold,
                            unfocusedBorderColor = colors.BorderColor,
                            focusedContainerColor = colors.CardBackground,
                            unfocusedContainerColor = colors.CardBackground,
                            cursorColor = colors.AccentGold,
                            focusedTextColor = colors.TextPrimary,
                            unfocusedTextColor = colors.TextPrimary
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                val text = inputText.text.trim()
                                if (text.isNotEmpty() && !isLoading) {
                                    onSendMessage(text)
                                    inputText = TextFieldValue("")
                                }
                            }
                        ),
                        maxLines = 4
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = {
                            val text = inputText.text.trim()
                            if (text.isNotEmpty() && !isLoading) {
                                onSendMessage(text)
                                inputText = TextFieldValue("")
                            }
                        },
                        enabled = inputText.text.isNotBlank() && !isLoading,
                        modifier = Modifier.size(44.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = colors.AccentGold,
                            contentColor = colors.ButtonText,
                            disabledContainerColor = colors.BorderColor,
                            disabledContentColor = colors.TextMuted
                        )
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = "Send", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            if (messages.isEmpty() && !isStreaming) {
                ChatEmptyState(onSuggestionClick = { suggestion ->
                    inputText = TextFieldValue(suggestion)
                })
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = NeoVedicTokens.ScreenPadding),
                    verticalArrangement = Arrangement.spacedBy(NeoVedicTokens.SpaceMD)
                ) {
                    items(messages, key = { "${it.id}_${it.role}_${it.createdAt}" }) { message ->
                        MessageBubble(
                            message = message
                        )
                    }

                    if (isStreaming && streamingText.isNotEmpty()) {
                        item {
                            StreamingBubble(
                                text = streamingText,
                                thinking = streamingThinking,
                                toolCalls = currentToolCalls,
                                showThinking = showThinking,
                                onToggleThinking = { showThinking = !showThinking }
                            )
                        }
                    }

                    if (isLoading && !isStreaming) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = colors.AccentGold
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    "Thinking...",
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 14.sp,
                                    color = colors.TextMuted
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }

            error?.let { errorMsg ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .clickable { onDismissError() },
                    containerColor = colors.ErrorColor,
                    contentColor = colors.ButtonText
                ) {
                    Text(errorMsg, fontFamily = PoppinsFontFamily, fontSize = 13.sp)
                }
            }
        }
    }

    if (showModelSelector) {
        ModelSelectorSheet(
            providers = availableProviders,
            currentProviderId = providerId,
            currentModelId = modelId,
            models = availableModels,
            onSelectProvider = {
                onSelectProvider(it)
                showModelSelector = false
            },
            onSelectModel = {
                onSelectModel(it)
                showModelSelector = false
            },
            onDismiss = { showModelSelector = false }
        )
    }
}

@Composable
private fun ChatEmptyState(onSuggestionClick: (String) -> Unit) {
    val colors = AppTheme.current
    val suggestions = listOf(
        "Analyze my birth chart",
        "What are my current transits?",
        "Tell me about my yogas",
        "When is my next dasha period?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = NeoVedicTokens.ScreenPadding, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = colors.AccentGold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "How can I help you?",
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = colors.TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Ask me anything about your Vedic birth chart, transits, dashas, yogas, or compatibility.",
            fontFamily = PoppinsFontFamily,
            fontSize = 14.sp,
            color = colors.TextMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            lineHeight = 22.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        suggestions.forEach { suggestion ->
            OutlinedButton(
                onClick = { onSuggestionClick(suggestion) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colors.TextSecondary,
                    containerColor = colors.CardBackground.copy(alpha = 0.5f)
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.BorderColor)
            ) {
                Text(
                    suggestion,
                    fontFamily = PoppinsFontFamily,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage
) {
    val colors = AppTheme.current
    val isUser = message.role == "user"
    val isTool = message.role == "tool"
    var showThinking by remember { mutableStateOf(false) }

    if (isTool) {
        ToolResultBubble(message = message)
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) colors.AccentGold.copy(alpha = 0.15f) else colors.CardBackground
            ),
            shape = RoundedCornerShape(
                topStart = if (isUser) 16.dp else 4.dp,
                topEnd = if (isUser) 4.dp else 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!isUser && message.thinking != null) {
                    Row(
                        modifier = Modifier
                            .clickable { showThinking = !showThinking }
                            .padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Psychology,
                            contentDescription = "Thinking",
                            modifier = Modifier.size(14.dp),
                            tint = colors.AccentTeal
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (showThinking) "Hide reasoning" else "Reasoning",
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            color = colors.AccentTeal,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                AnimatedVisibility(visible = showThinking) {
                    message.thinking?.let { thinkingText ->
                        Text(
                            thinkingText,
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.sp,
                            color = colors.TextMuted,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                if (message.toolCalls.isNotEmpty()) {
                    message.toolCalls.forEach { tc ->
                        Row(
                            modifier = Modifier.padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Build,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = colors.AccentTeal
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                tc.name,
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.AccentTeal
                            )
                        }
                    }
                }

                if (message.content.isNotBlank()) {
                    if (isUser) {
                        Text(
                            message.content,
                            fontFamily = PoppinsFontFamily,
                            fontSize = 14.sp,
                            color = colors.TextPrimary,
                            lineHeight = 20.sp
                        )
                    } else {
                        ThemedMarkdownText(
                            markdown = message.content,
                            textColor = colors.TextPrimary,
                            linkColor = colors.AccentGold,
                            textSize = 14f
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingBubble(
    text: String,
    thinking: String?,
    toolCalls: List<ToolCall>,
    showThinking: Boolean,
    onToggleThinking: () -> Unit
) {
    val colors = AppTheme.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.CardBackground),
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (thinking != null) {
                    Row(
                        modifier = Modifier
                            .clickable(onClick = onToggleThinking)
                            .padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Psychology,
                            contentDescription = "Thinking",
                            modifier = Modifier.size(14.dp),
                            tint = colors.AccentTeal
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (showThinking) "Hide reasoning" else "Reasoning...",
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            color = colors.AccentTeal,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    AnimatedVisibility(visible = showThinking) {
                        Text(
                            thinking,
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.sp,
                            color = colors.TextMuted,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }

                if (toolCalls.isNotEmpty()) {
                    toolCalls.forEach { tc ->
                        Row(
                            modifier = Modifier.padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 2.dp,
                                color = colors.AccentTeal
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                tc.name,
                                fontFamily = SpaceGroteskFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.AccentTeal
                            )
                        }
                    }
                }

                if (text.isNotBlank()) {
                    ThemedMarkdownText(
                        markdown = text,
                        textColor = colors.TextPrimary,
                        linkColor = colors.AccentGold,
                        textSize = 14f
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolResultBubble(message: ChatMessage) {
    val colors = AppTheme.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = colors.SuccessColor
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            "Used: ${message.toolName ?: message.toolCallId ?: "tool"}",
            fontFamily = PoppinsFontFamily,
            fontSize = 12.sp,
            color = colors.SuccessColor,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelSelectorSheet(
    providers: List<ProviderInfo>,
    currentProviderId: String,
    currentModelId: String,
    models: List<ProviderModel>,
    onSelectProvider: (String) -> Unit,
    onSelectModel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NeoVedicTokens.ScreenPadding)
                .padding(bottom = 32.dp)
        ) {
            Text(
                "Select Model",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = colors.TextPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Provider",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = colors.TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))

            providers.forEach { provider ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectProvider(provider.id) }
                        .padding(vertical = 8.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = provider.id == currentProviderId,
                        onClick = { onSelectProvider(provider.id) },
                        colors = RadioButtonDefaults.colors(selectedColor = colors.AccentGold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            provider.name,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = colors.TextPrimary
                        )
                        if (provider.isFree) {
                            Text(
                                "Free",
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.sp,
                                color = colors.SuccessColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Model",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = colors.TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))

            models.forEach { model ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectModel(model.id) }
                        .padding(vertical = 6.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = model.id == currentModelId,
                        onClick = { onSelectModel(model.id) },
                        colors = RadioButtonDefaults.colors(selectedColor = colors.AccentGold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        model.label,
                        fontFamily = PoppinsFontFamily,
                        fontSize = 14.sp,
                        color = if (model.id == currentModelId) colors.AccentGold else colors.TextPrimary
                    )
                }
            }
        }
    }
}

private fun formatModelName(modelId: String): String {
    return QwenProvider.MODELS.find { it.id == modelId }?.label ?: modelId
}