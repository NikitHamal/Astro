package com.jyotish.sakha.ui.screen.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.delay
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.data.ai.provider.ProviderModel
import com.jyotish.sakha.data.ai.provider.ProviderRegistry
import com.jyotish.sakha.data.ai.provider.ProviderInfo
import com.jyotish.sakha.data.ai.provider.AiProvider
import com.jyotish.sakha.data.repository.ChatMessage
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.CormorantGaramondFamily
import com.jyotish.sakha.ui.illustration.SakhaPose
import com.jyotish.sakha.ui.illustration.SakhaMascot
import com.jyotish.sakha.ui.theme.NeoVedicTokens
import com.jyotish.sakha.ui.theme.SpaceGroteskFamily
import com.jyotish.sakha.ui.theme.PoppinsFontFamily
import com.jyotish.sakha.ui.components.ThemedMarkdownText

@OptIn(ExperimentalMaterial3Api::class)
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
    qwenCloudToken: String = "",
    onQwenCloudTokenChange: (String) -> Unit = {}
) {
    val colors = AppTheme.current
    var inputText by remember { mutableStateOf(TextFieldValue("")) }
    var showModelSelector by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(index = maxOf(0, messages.size - 1))
        }
    }

    LaunchedEffect(isProcessing) {
        if (!isProcessing && messages.isNotEmpty()) {
            listState.animateScrollToItem(index = maxOf(0, messages.size - 1))
        }
    }

    LaunchedEffect(error) {
        if (error != null) {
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
                            fontSize = 13.sp,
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
                                if (isProcessing) "Processing..." else "Ask the astrologer...",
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
                                if (text.isNotEmpty() && !isProcessing) {
                                    onSendMessage(text)
                                    inputText = TextFieldValue("")
                                }
                            }
                        ),
                        maxLines = 4,
                        enabled = !isProcessing
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = {
                            val text = inputText.text.trim()
                            if (text.isNotEmpty() && !isProcessing) {
                                onSendMessage(text)
                                inputText = TextFieldValue("")
                            }
                        },
                        enabled = inputText.text.isNotBlank() && !isProcessing,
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
            if (messages.isEmpty() && !isProcessing) {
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
                        MessageBubble(message = message)
                    }

                    if (isProcessing) {
                        item {
                            ProcessingCard(
                                step = processingStep,
                                toolName = processingToolName,
                                statusText = processingStatus,
                                onCancel = onCancelProcessing
                            )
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
            onDismiss = { showModelSelector = false },
            qwenCloudToken = qwenCloudToken,
            onQwenCloudTokenChange = onQwenCloudTokenChange
        )
    }
}

@Composable
private fun ProcessingCard(
    step: Int,
    toolName: String?,
    statusText: String,
    onCancel: () -> Unit
) {
    val colors = AppTheme.current
    val infiniteTransition = rememberInfiniteTransition()
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        )
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = colors.CardBackground
        ),
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.AccentGold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        statusText.ifBlank { "Thinking..." },
                        fontFamily = PoppinsFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.TextPrimary.copy(alpha = pulseAlpha)
                    )
                }

                if (toolName != null) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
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
                            toolName,
                            fontFamily = SpaceGroteskFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.AccentTeal
                        )
                    }
                }

                if (step > 0) {
                    LinearProgressIndicator(
                        progress = { (step.toFloat() / 5f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        color = colors.AccentGold,
                        trackColor = colors.BorderColor,
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            TextButton(onClick = onCancel) {
                Text(
                    "Cancel",
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.sp,
                    color = colors.TextMuted
                )
            }
        }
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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NeoVedicTokens.ScreenPadding, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SakhaMascot(pose = SakhaPose.Consulting, sizeDp = 132.dp)
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            "How can I help you?",
            fontFamily = CormorantGaramondFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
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
            // Left-aligned and free to wrap: these read as things you might
            // say, not as centred button captions.
            Surface(
                onClick = { onSuggestionClick(suggestion) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = colors.CardBackground,
                border = androidx.compose.foundation.BorderStroke(
                    com.jyotish.sakha.ui.theme.NeoVedicTokens.HairlineWidth,
                    colors.BorderColor
                )
            ) {
                Text(
                    suggestion,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    fontFamily = PoppinsFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.TextPrimary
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
            // A bubble that runs the full width of the screen stops reading as
            // a bubble; the side it sits on is the only cue to who said it.
            modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 0.94f),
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
                            fontSize = 13.sp,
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
    onDismiss: () -> Unit,
    qwenCloudToken: String = "",
    onQwenCloudTokenChange: (String) -> Unit = {}
) {
    val colors = AppTheme.current
    // skipPartiallyExpanded: the sheet lists every provider and every model, so
    // it should open at full height rather than half-covered.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // The list itself scrolls. It used to be a plain Column inside the sheet,
    // which does not scroll, so any model past the fold was unreachable.
    val maxListHeight = (LocalConfiguration.current.screenHeightDp * 0.72f).dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NeoVedicTokens.ScreenPadding)
        ) {
            Text(
                "Select model",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${providers.size} providers \u00b7 ${models.size} models",
                fontFamily = PoppinsFontFamily,
                fontSize = 13.sp,
                color = colors.TextSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item(key = "provider_header") {
                    SelectorSectionLabel("Provider")
                }

                items(providers, key = { "p_" + it.id }) { provider ->
                    SelectorRow(
                        selected = provider.id == currentProviderId,
                        title = provider.name,
                        subtitle = if (provider.isFree) "Free" else null,
                        subtitleColor = colors.SuccessColor,
                        onClick = { onSelectProvider(provider.id) }
                    )
                }

                item(key = "model_header") {
                    Spacer(modifier = Modifier.height(20.dp))
                    SelectorSectionLabel("Model")
                }

                if (models.isEmpty()) {
                    item(key = "no_models") {
                        Text(
                            "This provider exposes no models.",
                            fontFamily = PoppinsFontFamily,
                            fontSize = 14.sp,
                            color = colors.TextSecondary,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                        )
                    }
                } else {
                    items(models, key = { "m_" + it.id }) { model ->
                        SelectorRow(
                            selected = model.id == currentModelId,
                            title = model.label,
                            onClick = { onSelectModel(model.id) }
                        )
                    }
                }

                if (currentProviderId == AiProvider.QWENCLOUD) {
                    item(key = "qwen_token") {
                        Spacer(modifier = Modifier.height(20.dp))
                        SelectorSectionLabel("QwenCloud risk token")
                        Spacer(modifier = Modifier.height(8.dp))
                        var tokenDraft by remember(qwenCloudToken) { mutableStateOf(qwenCloudToken) }
                        OutlinedTextField(
                            value = tokenDraft,
                            onValueChange = { tokenDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    "Paste bx-umidtoken\u2026",
                                    fontFamily = PoppinsFontFamily,
                                    color = colors.TextSecondary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.AccentGold,
                                unfocusedBorderColor = colors.BorderColor,
                                cursorColor = colors.AccentGold,
                                focusedTextColor = colors.TextPrimary,
                                unfocusedTextColor = colors.TextPrimary
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onQwenCloudTokenChange(tokenDraft) })
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Saved on this device. Refresh it from a desktop browser when chats fail.",
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.sp,
                            color = colors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 1.4.sp,
        color = AppTheme.current.TextSecondary,
        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
        maxLines = 1,
        softWrap = false
    )
}

/** One selectable row. The whole row is the target, not just the radio button. */
@Composable
private fun SelectorRow(
    selected: Boolean,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    subtitleColor: Color = AppTheme.current.TextSecondary
) {
    val colors = AppTheme.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        color = if (selected) colors.ChipBackground else Color.Transparent,
        shape = RoundedCornerShape(NeoVedicTokens.ElementCornerRadius),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = colors.AccentGold)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    title,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 15.sp,
                    color = colors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        fontFamily = PoppinsFontFamily,
                        fontSize = 12.sp,
                        color = subtitleColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun formatModelName(modelId: String): String {
    return ProviderRegistry.getAllModels().find { it.id == modelId }?.label ?: modelId
}