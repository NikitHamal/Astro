package com.jyotish.sakha.ui.screen.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.data.ai.provider.ProviderInfo
import com.jyotish.sakha.ui.components.common.JyotishPageHeader
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTokens
import com.jyotish.sakha.ui.theme.JyotishTypeScale

/**
 * Every provider as a connected card, round at the ends of the list and tight where cards meet.
 * Open one to read its models; picking a model makes it the default for the next chat.
 */
@Composable
fun AiModelsScreen(
    providers: List<ProviderInfo>,
    currentProviderId: String,
    currentModelId: String,
    onSelect: (providerId: String, modelId: String) -> Unit,
    onBack: () -> Unit
) {
    val colors = AppTheme.current
    var open by remember { mutableStateOf(currentProviderId) }
    Scaffold(
        containerColor = colors.ScreenBackground,
        topBar = { JyotishPageHeader(title = "AI models", onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding().padding(horizontal = JyotishTokens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(providers, key = { it.id }) { p ->
                val i = providers.indexOf(p)
                val on = open == p.id
                val shape = RoundedCornerShape(
                    topStart = if (i == 0) 22.dp else 8.dp, topEnd = if (i == 0) 22.dp else 8.dp,
                    bottomStart = if (i == providers.lastIndex) 22.dp else 8.dp, bottomEnd = if (i == providers.lastIndex) 22.dp else 8.dp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth().clip(shape)
                        .background(colors.CardBackground)
                        .border(JyotishTokens.HairlineWidth, colors.BorderColor, shape)
                        .animateContentSize()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { open = if (on) "" else p.id }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(14.dp)).background(colors.TextPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p.name.take(2), style = JyotishTypeScale.BadgeLabel, color = colors.ScreenBackground)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = JyotishTypeScale.RowTitle, color = colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (p.description.isNotBlank()) {
                                Text(p.description, style = JyotishTypeScale.Meta, color = colors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Text("${p.models.size}", style = JyotishTypeScale.DataValue, color = colors.TextMuted)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = colors.TextMuted, modifier = Modifier.size(18.dp).rotate(if (on) 180f else 0f))
                    }
                    AnimatedVisibility(visible = on) {
                        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            p.models.forEachIndexed { j, m ->
                                val sel = isSelected(m, currentProviderId, currentModelId)
                                val mShape = RoundedCornerShape(
                                    topStart = if (j == 0) 16.dp else 6.dp, topEnd = if (j == 0) 16.dp else 6.dp,
                                    bottomStart = if (j == p.models.lastIndex) 16.dp else 6.dp, bottomEnd = if (j == p.models.lastIndex) 16.dp else 6.dp
                                )
                                val fg = if (sel) colors.ScreenBackground else colors.TextPrimary
                                val sub = if (sel) colors.ScreenBackground.copy(alpha = 0.7f) else colors.TextMuted
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth().clip(mShape)
                                        .background(if (sel) colors.TextPrimary else colors.ChipBackground)
                                        .clickable { onSelect(p.id, m.id) }
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(m.label, style = JyotishTypeScale.Body, color = fg, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (m.thinking) Icon(Icons.Outlined.Psychology, contentDescription = null, modifier = Modifier.size(14.dp), tint = sub)
                                    if (m.nativeTools) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(14.dp), tint = sub)
                                    }
                                    if (m.context.isNotBlank()) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(m.context, style = JyotishTypeScale.Meta, color = sub)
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
}
