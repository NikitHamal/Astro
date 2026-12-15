package com.jyotish.sakha.ui.screen.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.data.ai.provider.ProviderInfo
import com.jyotish.sakha.data.ai.provider.ProviderModel
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTypeScale

private val Outer = 20.dp
private val Inner = 6.dp

private fun joined(i: Int, n: Int) = RoundedCornerShape(
    topStart = if (i == 0) Outer else Inner,
    topEnd = if (i == 0) Outer else Inner,
    bottomStart = if (i == n - 1) Outer else Inner,
    bottomEnd = if (i == n - 1) Outer else Inner
)

fun isSelected(m: ProviderModel, providerId: String, currentId: String): Boolean {
    return m.providerId == providerId && m.id == currentId
}

fun currentLabel(providers: List<ProviderInfo>, providerId: String, modelId: String): String {
    val m = providers.firstOrNull { it.id == providerId }?.models?.firstOrNull { isSelected(it, providerId, modelId) }
    return m?.label ?: modelId.ifBlank { "Select model" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectorSheet(
    providers: List<ProviderInfo>,
    currentProviderId: String,
    currentModelId: String,
    onSelect: (providerId: String, modelId: String) -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val colors = AppTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.64f).dp

    val sortedProviders = remember(providers) {
        providers.sortedByDescending { it.isConfigured }
    }
    val groups = remember(sortedProviders, query) {
        val q = query.trim()
        sortedProviders.map { p ->
            p to p.models.filter {
                q.isEmpty() || "${it.label} ${it.id} ${p.name}".contains(q, ignoreCase = true)
            }
        }.filter { it.second.isNotEmpty() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.SheetSurface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Model",
                    style = JyotishTypeScale.CardTitle,
                    color = colors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.SheetItem)
                        .clickable {
                            onDismiss()
                            onOpenSettings()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.TextPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Providers & Keys", style = JyotishTypeScale.Meta, color = colors.TextPrimary)
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                placeholder = { Text("Search models or providers", style = JyotishTypeScale.Body, color = colors.TextMuted) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.TextMuted, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.TextPrimary,
                    unfocusedBorderColor = colors.SheetItem,
                    focusedContainerColor = colors.SheetItem,
                    unfocusedContainerColor = colors.SheetItem,
                    cursorColor = colors.TextPrimary,
                    focusedTextColor = colors.TextPrimary,
                    unfocusedTextColor = colors.TextPrimary
                )
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(modifier = Modifier.height(maxHeight), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(groups, key = { it.first.id }) { (p, models) ->
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                p.name,
                                style = JyotishTypeScale.DataValue,
                                color = colors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (!p.isConfigured) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.SheetItem)
                                        .clickable {
                                            onDismiss()
                                            onOpenSettings()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(11.dp), tint = colors.TextMuted)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add key", style = JyotishTypeScale.Meta, color = colors.TextMuted)
                                }
                            } else if (!p.requiresApiKey) {
                                Text("Local", style = JyotishTypeScale.Meta, color = colors.TextMuted)
                            }
                        }
                        if (p.description.isNotBlank()) {
                            Text(
                                p.description,
                                style = JyotishTypeScale.Meta,
                                color = colors.TextMuted,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            models.forEachIndexed { i, m ->
                                val on = isSelected(m, currentProviderId, currentModelId)
                                val fg = if (on) colors.ScreenBackground else colors.TextPrimary
                                val sub = if (on) colors.ScreenBackground.copy(alpha = 0.7f) else colors.TextMuted
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth().clip(joined(i, models.size))
                                        .background(if (on) colors.TextPrimary else colors.SheetItem)
                                        .clickable {
                                            onSelect(p.id, m.id)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.label, style = JyotishTypeScale.RowTitle, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (m.thinking) {
                                                Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(12.dp), tint = sub)
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            if (m.nativeTools) {
                                                Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(12.dp), tint = sub)
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            if (m.context.isNotBlank()) Text(m.context, style = JyotishTypeScale.Meta, color = sub)
                                        }
                                    }
                                    if (on) Icon(Icons.Filled.Check, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
