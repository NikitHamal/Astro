package com.jyotish.sakha.ui.screen.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.data.ai.provider.AiGenerationSettings
import com.jyotish.sakha.data.ai.provider.ProviderConfig
import com.jyotish.sakha.data.ai.provider.ProviderProtocol
import com.jyotish.sakha.ui.components.common.JyotishIconAction
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Full AI provider & generation settings screen:
 * - Built-in frontier & local providers (OpenAI, Anthropic, Gemini, OpenRouter, DeepSeek, xAI, Groq, Mistral, Ollama)
 * - Unlimited custom providers (OpenAI-compatible, Anthropic Messages, Google Gemini)
 * - Local-only API keys, editable Base URLs, live /models fetching, custom model IDs
 * - Advanced generation & agent settings (temperature, top-p, max tokens, reasoning effort, custom prompt, tools/dossier)
 */
@Composable
fun AiModelsScreen(
    providers: List<ProviderConfig>,
    currentProviderId: String,
    currentModelId: String,
    settings: AiGenerationSettings,
    fetchingProviderId: String?,
    statusMessage: String?,
    onSelect: (providerId: String, modelId: String) -> Unit,
    onUpdateProvider: (ProviderConfig) -> Unit,
    onAddCustomProvider: (name: String, baseUrl: String, apiKey: String, protocol: ProviderProtocol, initialModelId: String) -> Unit,
    onDeleteCustomProvider: (providerId: String) -> Unit,
    onFetchModels: (providerId: String) -> Unit,
    onAddCustomModel: (providerId: String, modelId: String, label: String, thinking: Boolean, nativeTools: Boolean, protocolOverride: ProviderProtocol?) -> Unit,
    onRemoveModel: (providerId: String, modelId: String) -> Unit,
    onUpdateSettings: (AiGenerationSettings) -> Unit,
    onResetSettings: () -> Unit,
    onDismissStatus: () -> Unit,
    onBack: () -> Unit,
    onFlushPendingWrites: () -> Unit = {}
) {
    val colors = AppTheme.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Providers, 1 = Settings
    var openProviderId by remember { mutableStateOf(currentProviderId) }
    var showAddProviderDialog by remember { mutableStateOf(false) }
    var addModelTargetProviderId by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val latestFlush by rememberUpdatedState(onFlushPendingWrites)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                latestFlush()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            latestFlush()
        }
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(4000L)
            onDismissStatus()
        }
    }

    Scaffold(
        containerColor = colors.ScreenBackground,
        topBar = {
            JyotishPageHeader(
                title = "AI Providers",
                onBack = onBack,
                actions = {
                    if (activeTab == 0) {
                        JyotishIconAction(
                            icon = Icons.Outlined.Add,
                            onClick = { showAddProviderDialog = true },
                            contentDescription = "Add custom provider"
                        )
                    } else {
                        JyotishIconAction(
                            icon = Icons.Outlined.RestartAlt,
                            onClick = onResetSettings,
                            contentDescription = "Reset defaults"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = JyotishTokens.ScreenPadding)
            ) {
                // Segmented switcher: Providers | Advanced Settings
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf("Providers", "Advanced").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        val shape = if (selected) RoundedCornerShape(18.dp) else RoundedCornerShape(
                            topStart = if (idx == 0) 18.dp else 6.dp,
                            bottomStart = if (idx == 0) 18.dp else 6.dp,
                            topEnd = if (idx == 1) 18.dp else 6.dp,
                            bottomEnd = if (idx == 1) 18.dp else 6.dp
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(shape)
                                .background(if (selected) colors.TextPrimary else colors.CardBackground)
                                .border(JyotishTokens.HairlineWidth, colors.BorderColor, shape)
                                .clickable { activeTab = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = JyotishTypeScale.DataValue,
                                color = if (selected) colors.ScreenBackground else colors.TextPrimary
                            )
                        }
                    }
                }

                if (activeTab == 0) {
                    ProvidersTabContent(
                        providers = providers,
                        openProviderId = openProviderId,
                        currentProviderId = currentProviderId,
                        currentModelId = currentModelId,
                        fetchingProviderId = fetchingProviderId,
                        onToggleOpen = { id -> openProviderId = if (openProviderId == id) "" else id },
                        onSelect = onSelect,
                        onUpdateProvider = onUpdateProvider,
                        onDeleteCustomProvider = onDeleteCustomProvider,
                        onFetchModels = onFetchModels,
                        onOpenAddModel = { addModelTargetProviderId = it },
                        onRemoveModel = onRemoveModel,
                        onOpenAddProvider = { showAddProviderDialog = true }
                    )
                } else {
                    AdvancedSettingsTabContent(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                        onResetSettings = onResetSettings
                    )
                }
            }

            statusMessage?.let { msg ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .clickable { onDismissStatus() },
                    containerColor = colors.TextPrimary,
                    contentColor = colors.ScreenBackground
                ) {
                    Text(msg, style = JyotishTypeScale.BodyCompact)
                }
            }
        }
    }

    if (showAddProviderDialog) {
        AddCustomProviderDialog(
            onDismiss = { showAddProviderDialog = false },
            onAdd = { name, baseUrl, apiKey, protocol, initialModel ->
                onAddCustomProvider(name, baseUrl, apiKey, protocol, initialModel)
                showAddProviderDialog = false
            }
        )
    }

    addModelTargetProviderId?.let { targetId ->
        AddCustomModelDialog(
            onDismiss = { addModelTargetProviderId = null },
            onAdd = { modelId, label, thinking, nativeTools, protocolOverride ->
                onAddCustomModel(targetId, modelId, label, thinking, nativeTools, protocolOverride)
                addModelTargetProviderId = null
            }
        )
    }
}

@Composable
private fun ProvidersTabContent(
    providers: List<ProviderConfig>,
    openProviderId: String,
    currentProviderId: String,
    currentModelId: String,
    fetchingProviderId: String?,
    onToggleOpen: (String) -> Unit,
    onSelect: (String, String) -> Unit,
    onUpdateProvider: (ProviderConfig) -> Unit,
    onDeleteCustomProvider: (String) -> Unit,
    onFetchModels: (String) -> Unit,
    onOpenAddModel: (String) -> Unit,
    onRemoveModel: (String, String) -> Unit,
    onOpenAddProvider: () -> Unit
) {
    val colors = AppTheme.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        item(key = "privacy_note") {
            Text(
                "Keys stay strictly on this device and talk directly to your chosen provider.",
                style = JyotishTypeScale.Meta,
                color = colors.TextMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(4.dp))
        }

        items(providers, key = { it.id }) { p ->
            val i = providers.indexOf(p)
            val isOpen = openProviderId == p.id
            val isFetching = fetchingProviderId == p.id
            val shape = RoundedCornerShape(
                topStart = if (i == 0) 22.dp else 8.dp,
                topEnd = if (i == 0) 22.dp else 8.dp,
                bottomStart = if (i == providers.lastIndex) 22.dp else 8.dp,
                bottomEnd = if (i == providers.lastIndex) 22.dp else 8.dp
            )

            var keyDraft by remember(p.id, p.apiKey) { mutableStateOf(p.apiKey) }
            var urlDraft by remember(p.id, p.baseUrl) { mutableStateOf(p.baseUrl) }
            var showKey by remember(p.id) { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.CardBackground)
                    .border(JyotishTokens.HairlineWidth, colors.BorderColor, shape)
                    .animateContentSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleOpen(p.id) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (p.isConfigured) colors.TextPrimary else colors.ChipBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            p.name.take(2).uppercase(),
                            style = JyotishTypeScale.BadgeLabel,
                            color = if (p.isConfigured) colors.ScreenBackground else colors.TextMuted
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                p.name,
                                style = JyotishTypeScale.RowTitle,
                                color = colors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(6.dp))
                            val statusText = when {
                                !p.requiresApiKey -> "Local"
                                p.isConfigured -> "Ready"
                                else -> "Key needed"
                            }
                            Text(
                                statusText,
                                style = JyotishTypeScale.Meta,
                                color = if (p.isConfigured) colors.TextPrimary else colors.TextMuted
                            )
                        }
                        Text(
                            "${p.protocol.displayName} · ${p.models.size} models",
                            style = JyotishTypeScale.Meta,
                            color = colors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = colors.TextMuted,
                        modifier = Modifier.size(18.dp).rotate(if (isOpen) 180f else 0f)
                    )
                }

                AnimatedVisibility(visible = isOpen) {
                    Column(
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = keyDraft,
                            onValueChange = {
                                keyDraft = it
                                onUpdateProvider(p.copy(apiKey = it.trim()))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(
                                    if (p.requiresApiKey) "API Key" else "API Key (optional)",
                                    style = JyotishTypeScale.Meta
                                )
                            },
                            placeholder = { Text("Paste your key", style = JyotishTypeScale.Body, color = colors.TextMuted) },
                            singleLine = true,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showKey) "Hide key" else "Show key",
                                        tint = colors.TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = providerFieldColors()
                        )

                        OutlinedTextField(
                            value = urlDraft,
                            onValueChange = {
                                urlDraft = it
                                onUpdateProvider(p.copy(baseUrl = it.trim()))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Base URL", style = JyotishTypeScale.Meta) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = providerFieldColors()
                        )

                        // Wire protocol selector (Chat Completions, Responses API, Anthropic, Gemini, Ollama Native)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("API Wire Protocol", style = JyotishTypeScale.Meta, color = colors.TextMuted)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ProviderProtocol.entries.forEach { proto ->
                                    val selected = p.protocol == proto
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) colors.TextPrimary else colors.ChipBackground)
                                            .clickable { onUpdateProvider(p.copy(protocol = proto)) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            proto.shortLabel,
                                            style = JyotishTypeScale.Meta,
                                            color = if (selected) colors.ScreenBackground else colors.TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Quick behavior toggles (Streaming, Native Tools, Requires Key)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                Triple("Stream SSE", p.useStreaming) { next: Boolean -> onUpdateProvider(p.copy(useStreaming = next)) },
                                Triple("Native Tools", p.sendTools) { next: Boolean -> onUpdateProvider(p.copy(sendTools = next)) },
                                Triple("Needs Key", p.requiresApiKey) { next: Boolean -> onUpdateProvider(p.copy(requiresApiKey = next)) }
                            ).forEach { (chipLabel, active, onToggle) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) colors.TextPrimary.copy(alpha = 0.14f) else colors.ChipBackground)
                                        .clickable { onToggle(!active) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        "${if (active) "✓ " else "✕ "}$chipLabel",
                                        style = JyotishTypeScale.Meta,
                                        color = if (active) colors.TextPrimary else colors.TextMuted
                                    )
                                }
                            }
                        }

                        // Collapsible Advanced Endpoint, Auth, Headers & Extra Body config
                        var showAdvancedEndpoint by remember(p.id) { mutableStateOf(false) }
                        var chatPathDraft by remember(p.id, p.chatPath) { mutableStateOf(p.chatPath) }
                        var modelsPathDraft by remember(p.id, p.modelsPath) { mutableStateOf(p.modelsPath) }
                        var authHeaderDraft by remember(p.id, p.authHeaderName) { mutableStateOf(p.authHeaderName) }
                        var authPrefixDraft by remember(p.id, p.authHeaderPrefix) { mutableStateOf(p.authHeaderPrefix) }
                        var queryDraft by remember(p.id, p.queryParams) {
                            mutableStateOf(p.queryParams.entries.joinToString("\n") { "${it.key}=${it.value}" })
                        }
                        var headersDraft by remember(p.id, p.customHeaders) {
                            mutableStateOf(p.customHeaders.entries.joinToString("\n") { "${it.key}: ${it.value}" })
                        }
                        var extraBodyDraft by remember(p.id, p.extraBodyJson) { mutableStateOf(p.extraBodyJson) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.ChipBackground.copy(alpha = 0.6f))
                                .clickable { showAdvancedEndpoint = !showAdvancedEndpoint }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Endpoint paths, auth headers & JSON overrides",
                                style = JyotishTypeScale.Meta,
                                color = colors.TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = colors.TextMuted,
                                modifier = Modifier.size(16.dp).rotate(if (showAdvancedEndpoint) 180f else 0f)
                            )
                        }

                        AnimatedVisibility(visible = showAdvancedEndpoint) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = chatPathDraft,
                                        onValueChange = {
                                            chatPathDraft = it
                                            onUpdateProvider(p.copy(chatPath = it.trim()))
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = { Text("Chat path", style = JyotishTypeScale.Meta) },
                                        placeholder = { Text("/responses or /chat/completions", style = JyotishTypeScale.Meta, color = colors.TextMuted) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = providerFieldColors()
                                    )
                                    OutlinedTextField(
                                        value = modelsPathDraft,
                                        onValueChange = {
                                            modelsPathDraft = it
                                            onUpdateProvider(p.copy(modelsPath = it.trim()))
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = { Text("Models path", style = JyotishTypeScale.Meta) },
                                        placeholder = { Text("/models", style = JyotishTypeScale.Meta, color = colors.TextMuted) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = providerFieldColors()
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = authHeaderDraft,
                                        onValueChange = {
                                            authHeaderDraft = it
                                            onUpdateProvider(p.copy(authHeaderName = it.trim()))
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = { Text("Auth header", style = JyotishTypeScale.Meta) },
                                        placeholder = { Text("Authorization / api-key", style = JyotishTypeScale.Meta, color = colors.TextMuted) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = providerFieldColors()
                                    )
                                    OutlinedTextField(
                                        value = authPrefixDraft,
                                        onValueChange = {
                                            authPrefixDraft = it
                                            onUpdateProvider(p.copy(authHeaderPrefix = it.trim()))
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = { Text("Auth prefix", style = JyotishTypeScale.Meta) },
                                        placeholder = { Text("Bearer or NONE", style = JyotishTypeScale.Meta, color = colors.TextMuted) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = providerFieldColors()
                                    )
                                }
                                OutlinedTextField(
                                    value = queryDraft,
                                    onValueChange = {
                                        queryDraft = it
                                        onUpdateProvider(p.copy(queryParams = parseKeyValueLines(it, '=')))
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Query params (key=value per line)", style = JyotishTypeScale.Meta) },
                                    placeholder = { Text("api-version=2025-03-01-preview", style = JyotishTypeScale.Meta, color = colors.TextMuted) },
                                    minLines = 1,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = providerFieldColors()
                                )
                                OutlinedTextField(
                                    value = headersDraft,
                                    onValueChange = {
                                        headersDraft = it
                                        onUpdateProvider(p.copy(customHeaders = parseKeyValueLines(it, ':')))
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Custom headers (Key: Value per line)", style = JyotishTypeScale.Meta) },
                                    placeholder = { Text("HTTP-Referer: https://astro.app", style = JyotishTypeScale.Meta, color = colors.TextMuted) },
                                    minLines = 1,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = providerFieldColors()
                                )
                                OutlinedTextField(
                                    value = extraBodyDraft,
                                    onValueChange = {
                                        extraBodyDraft = it
                                        onUpdateProvider(p.copy(extraBodyJson = it))
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Extra request JSON (merged into body)", style = JyotishTypeScale.Meta) },
                                    placeholder = { Text("{\"store\": false}", style = JyotishTypeScale.Meta, color = colors.TextMuted) },
                                    minLines = 1,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = providerFieldColors()
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.ChipBackground)
                                    .clickable(enabled = !isFetching) { onFetchModels(p.id) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isFetching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.TextPrimary
                                    )
                                } else {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.TextPrimary)
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isFetching) "Fetching..." else "Fetch models",
                                    style = JyotishTypeScale.Meta,
                                    color = colors.TextPrimary
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.ChipBackground)
                                    .clickable { onOpenAddModel(p.id) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.TextPrimary)
                                Spacer(Modifier.width(4.dp))
                                Text("Add model", style = JyotishTypeScale.Meta, color = colors.TextPrimary)
                            }

                            Spacer(Modifier.weight(1f))

                            if (!p.isBuiltIn) {
                                IconButton(onClick = { onDeleteCustomProvider(p.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete provider",
                                        tint = colors.ErrorColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (p.models.isEmpty()) {
                            Text(
                                "No models yet. Tap Fetch models or Add model.",
                                style = JyotishTypeScale.Meta,
                                color = colors.TextMuted,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                p.models.forEachIndexed { j, m ->
                                    val sel = isSelected(m, currentProviderId, currentModelId)
                                    val mShape = RoundedCornerShape(
                                        topStart = if (j == 0) 14.dp else 6.dp,
                                        topEnd = if (j == 0) 14.dp else 6.dp,
                                        bottomStart = if (j == p.models.lastIndex) 14.dp else 6.dp,
                                        bottomEnd = if (j == p.models.lastIndex) 14.dp else 6.dp
                                    )
                                    val fg = if (sel) colors.ScreenBackground else colors.TextPrimary
                                    val sub = if (sel) colors.ScreenBackground.copy(alpha = 0.7f) else colors.TextMuted
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(mShape)
                                            .background(if (sel) colors.TextPrimary else colors.ChipBackground)
                                            .clickable { onSelect(p.id, m.id) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.label, style = JyotishTypeScale.Body, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (m.label != m.id) {
                                                Text(m.id, style = JyotishTypeScale.Meta, color = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        if (m.thinking) Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(14.dp), tint = sub)
                                        if (m.nativeTools) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(14.dp), tint = sub)
                                        }
                                        if (m.context.isNotBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(m.context, style = JyotishTypeScale.Meta, color = sub)
                                        }
                                        if (m.isCustom) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove model",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { onRemoveModel(p.id, m.id) },
                                                tint = sub
                                            )
                                        }
                                        if (sel) {
                                            Spacer(Modifier.width(8.dp))
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = fg)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "add_custom_footer") {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.TextPrimary)
                    .clickable { onOpenAddProvider() }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.ScreenBackground, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add custom provider", style = JyotishTypeScale.DataValue, color = colors.ScreenBackground)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AdvancedSettingsTabContent(
    settings: AiGenerationSettings,
    onUpdateSettings: (AiGenerationSettings) -> Unit,
    onResetSettings: () -> Unit
) {
    val colors = AppTheme.current
    var tempDraft by remember(settings.temperature) { mutableFloatStateOf(settings.temperature) }
    var topPDraft by remember(settings.topP) { mutableFloatStateOf(settings.topP) }
    var maxStepsDraft by remember(settings.maxAgentSteps) { mutableFloatStateOf(settings.maxAgentSteps.toFloat()) }
    var promptDraft by remember(settings.customSystemPrompt) { mutableStateOf(settings.customSystemPrompt) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "sampling") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.CardBackground)
                    .border(JyotishTokens.HairlineWidth, colors.BorderColor, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Temperature", style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                    Text(String.format(Locale.US, "%.2f", tempDraft), style = JyotishTypeScale.DataValue, color = colors.TextPrimary)
                }
                Slider(
                    value = tempDraft,
                    onValueChange = { tempDraft = (it * 20).toInt() / 20f },
                    onValueChangeFinished = {
                        if (tempDraft != settings.temperature) {
                            onUpdateSettings(settings.copy(temperature = tempDraft))
                        }
                    },
                    valueRange = 0f..2f,
                    colors = SliderDefaults.colors(thumbColor = colors.TextPrimary, activeTrackColor = colors.TextPrimary)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Top-P", style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                    Text(String.format(Locale.US, "%.2f", topPDraft), style = JyotishTypeScale.DataValue, color = colors.TextPrimary)
                }
                Slider(
                    value = topPDraft,
                    onValueChange = { topPDraft = (it * 20).toInt() / 20f },
                    onValueChangeFinished = {
                        if (topPDraft != settings.topP) {
                            onUpdateSettings(settings.copy(topP = topPDraft))
                        }
                    },
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(thumbColor = colors.TextPrimary, activeTrackColor = colors.TextPrimary)
                )

                Text("Max output tokens", style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(2048 to "2K", 4096 to "4K", 8192 to "8K", 16384 to "16K", 32768 to "32K").forEach { (value, label) ->
                        val on = settings.maxTokens == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) colors.TextPrimary else colors.ChipBackground)
                                .clickable { onUpdateSettings(settings.copy(maxTokens = value)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = JyotishTypeScale.Meta, color = if (on) colors.ScreenBackground else colors.TextPrimary)
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("Reasoning / thinking effort", style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("none" to "Off", "low" to "Low", "medium" to "Medium", "high" to "High").forEach { (value, label) ->
                        val on = settings.reasoningEffort == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) colors.TextPrimary else colors.ChipBackground)
                                .clickable { onUpdateSettings(settings.copy(reasoningEffort = value)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = JyotishTypeScale.Meta, color = if (on) colors.ScreenBackground else colors.TextPrimary)
                        }
                    }
                }
            }
        }

        item(key = "agent_controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.CardBackground)
                    .border(JyotishTokens.HairlineWidth, colors.BorderColor, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Attach Swiss Ephemeris dossier", style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                        Text("Sends calculated D1/D9/D10, dashas, yogas & shadbala", style = JyotishTypeScale.Meta, color = colors.TextMuted)
                    }
                    Switch(
                        checked = settings.attachChartDossier,
                        onCheckedChange = { onUpdateSettings(settings.copy(attachChartDossier = it)) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Vedic tool calling", style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                        Text("Let the model query live transits, panchang & dashas", style = JyotishTypeScale.Meta, color = colors.TextMuted)
                    }
                    Switch(
                        checked = settings.enableTools,
                        onCheckedChange = { onUpdateSettings(settings.copy(enableTools = it)) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Max agent steps", style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                    Text("${maxStepsDraft.toInt().coerceIn(1, 20)}", style = JyotishTypeScale.DataValue, color = colors.TextPrimary)
                }
                Slider(
                    value = maxStepsDraft,
                    onValueChange = { maxStepsDraft = it.toInt().coerceIn(1, 20).toFloat() },
                    onValueChangeFinished = {
                        val steps = maxStepsDraft.toInt().coerceIn(1, 20)
                        if (steps != settings.maxAgentSteps) {
                            onUpdateSettings(settings.copy(maxAgentSteps = steps))
                        }
                    },
                    valueRange = 1f..20f,
                    steps = 18,
                    colors = SliderDefaults.colors(thumbColor = colors.TextPrimary, activeTrackColor = colors.TextPrimary)
                )
            }
        }

        item(key = "custom_prompt") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.CardBackground)
                    .border(JyotishTokens.HairlineWidth, colors.BorderColor, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Custom astrologer instructions", style = JyotishTypeScale.RowTitle, color = colors.TextPrimary)
                Text(
                    "Appended to the Vedic system prompt (e.g. reply in Nepali, emphasize Jaimini or KP, keep answers concise).",
                    style = JyotishTypeScale.Meta,
                    color = colors.TextMuted
                )
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = {
                        promptDraft = it
                        onUpdateSettings(settings.copy(customSystemPrompt = it))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Optional custom instructions...", style = JyotishTypeScale.Body, color = colors.TextMuted) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    colors = providerFieldColors()
                )
            }
        }

        item(key = "reset_footer") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.CardBackground)
                    .border(JyotishTokens.HairlineWidth, colors.BorderColor, RoundedCornerShape(16.dp))
                    .clickable { onResetSettings() }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Reset settings to defaults", style = JyotishTypeScale.DataValue, color = colors.TextPrimary)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AddCustomProviderDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, baseUrl: String, apiKey: String, protocol: ProviderProtocol, initialModel: String) -> Unit
) {
    val colors = AppTheme.current
    var name by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("https://") }
    var apiKey by remember { mutableStateOf("") }
    var initialModel by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf(ProviderProtocol.OPENAI_COMPATIBLE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.CardBackground,
        title = { Text("Add custom provider", style = JyotishTypeScale.CardTitle, color = colors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    ProviderProtocol.entries.forEach { p ->
                        val on = protocol == p
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (on) colors.TextPrimary else colors.ChipBackground)
                                .clickable { protocol = p }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                p.shortLabel,
                                style = JyotishTypeScale.Meta,
                                color = if (on) colors.ScreenBackground else colors.TextPrimary
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Provider name", style = JyotishTypeScale.Meta) },
                    placeholder = { Text("e.g. LM Studio, Together, My Proxy") },
                    singleLine = true,
                    colors = providerFieldColors()
                )
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL", style = JyotishTypeScale.Meta) },
                    placeholder = { Text("https://api.example.com/v1") },
                    singleLine = true,
                    colors = providerFieldColors()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (optional for local)", style = JyotishTypeScale.Meta) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = providerFieldColors()
                )
                OutlinedTextField(
                    value = initialModel,
                    onValueChange = { initialModel = it },
                    label = { Text("Initial Model ID (optional)", style = JyotishTypeScale.Meta) },
                    placeholder = { Text("You can also fetch models later") },
                    singleLine = true,
                    colors = providerFieldColors()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && baseUrl.trim().startsWith("http"),
                onClick = { onAdd(name, baseUrl, apiKey, protocol, initialModel) }
            ) {
                Text("Add", color = colors.TextPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.TextMuted)
            }
        }
    )
}

@Composable
private fun AddCustomModelDialog(
    onDismiss: () -> Unit,
    onAdd: (modelId: String, label: String, thinking: Boolean, nativeTools: Boolean, protocolOverride: ProviderProtocol?) -> Unit
) {
    val colors = AppTheme.current
    var modelId by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    var nativeTools by remember { mutableStateOf(true) }
    var protocolOverride by remember { mutableStateOf<ProviderProtocol?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.CardBackground,
        title = { Text("Add model", style = JyotishTypeScale.CardTitle, color = colors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    label = { Text("Model ID", style = JyotishTypeScale.Meta) },
                    placeholder = { Text("e.g. gpt-5-codex, o3-pro, qwen2.5:14b") },
                    singleLine = true,
                    colors = providerFieldColors()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Display name (optional)", style = JyotishTypeScale.Meta) },
                    singleLine = true,
                    colors = providerFieldColors()
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Protocol override (optional)", style = JyotishTypeScale.Meta, color = colors.TextMuted)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        val options: List<ProviderProtocol?> = listOf(null) + ProviderProtocol.entries
                        options.forEach { opt ->
                            val on = protocolOverride == opt
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (on) colors.TextPrimary else colors.ChipBackground)
                                    .clickable { protocolOverride = opt }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    opt?.shortLabel ?: "Inherit",
                                    style = JyotishTypeScale.Meta,
                                    color = if (on) colors.ScreenBackground else colors.TextPrimary
                                )
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Supports reasoning / thinking", style = JyotishTypeScale.Body, color = colors.TextPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = thinking, onCheckedChange = { thinking = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Supports native tool calling", style = JyotishTypeScale.Body, color = colors.TextPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = nativeTools, onCheckedChange = { nativeTools = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = modelId.isNotBlank(),
                onClick = { onAdd(modelId, label, thinking, nativeTools, protocolOverride) }
            ) {
                Text("Save", color = colors.TextPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.TextMuted)
            }
        }
    )
}

private fun parseKeyValueLines(raw: String, separator: Char): Map<String, String> {
    val map = LinkedHashMap<String, String>()
    for (line in raw.lineSequence()) {
        val idx = line.indexOf(separator)
        if (idx <= 0) continue
        val key = line.substring(0, idx).trim()
        val value = line.substring(idx + 1).trim()
        if (key.isNotEmpty() && value.isNotEmpty()) {
            map[key] = value
        }
    }
    return map
}

@Composable
private fun providerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AppTheme.current.TextPrimary,
    unfocusedBorderColor = AppTheme.current.BorderColor,
    focusedContainerColor = AppTheme.current.ScreenBackground,
    unfocusedContainerColor = AppTheme.current.ScreenBackground,
    cursorColor = AppTheme.current.TextPrimary,
    focusedTextColor = AppTheme.current.TextPrimary,
    unfocusedTextColor = AppTheme.current.TextPrimary,
    focusedLabelColor = AppTheme.current.TextPrimary,
    unfocusedLabelColor = AppTheme.current.TextMuted
)
