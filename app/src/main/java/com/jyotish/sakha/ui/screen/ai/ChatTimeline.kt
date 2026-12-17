package com.jyotish.sakha.ui.screen.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jyotish.sakha.data.ai.provider.ToolCall
import com.jyotish.sakha.data.repository.ChatMessage
import com.jyotish.sakha.ui.components.ContentCleaner
import com.jyotish.sakha.ui.components.ThemedMarkdownText
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import kotlinx.coroutines.delay

/** One row of the working rail: a thought or a tool read, finished or still running. */
data class TimelineStep(
    val kind: String,
    val label: String,
    val done: Boolean = false
)

fun toolLabel(name: String): String = when (name) {
    "get_chart_snapshot" -> "Chart snapshot"
    "get_vedic_factors" -> "Houses, lords and karakas"
    "get_divisional_chart" -> "Divisional chart"
    "get_dasha_timeline" -> "Dasha timeline"
    "get_yoga_summary" -> "Yogas and doshas"
    "get_shadbala_summary" -> "Planet strength"
    "get_avastha_summary" -> "Planet states"
    "get_transit_snapshot" -> "Current transits"
    "get_predictive_insights" -> "Predictive signals"
    "get_house_analysis" -> "House analysis"
    "get_planet_positions" -> "Planet positions"
    "get_panchang" -> "Panchanga"
    "run_matchmaking" -> "Matchmaking"
    "get_full_profile_analysis" -> "Full profile analysis"
    else -> name.removePrefix("get_").replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Composable
private fun Marker(done: Boolean) {
    val colors = AppTheme.current
    Box(modifier = Modifier.size(14.dp), contentAlignment = Alignment.Center) {
        if (done) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(11.dp), tint = colors.TextMuted)
        } else {
            CircularProgressIndicator(modifier = Modifier.size(11.dp), strokeWidth = 1.5.dp, color = colors.TextPrimary)
        }
    }
}

/** The rail itself: a hairline down the left, a marker per step. Only the last few show while collapsed. */
@Composable
fun TimelineRail(steps: List<TimelineStep>, window: Int = 4) {
    val colors = AppTheme.current
    var all by remember { mutableStateOf(false) }
    val shown = if (all || steps.size <= window) steps else steps.takeLast(window)
    val hidden = steps.size - shown.size
    Column(modifier = Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hidden > 0) {
            Text(
                "+$hidden earlier steps",
                style = JyotishTypeScale.Meta,
                color = colors.TextMuted,
                modifier = Modifier.clickable { all = true }.padding(start = 24.dp)
            )
        }
        shown.forEach { step ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(14.dp).height(14.dp), contentAlignment = Alignment.Center) { Marker(step.done) }
                Spacer(Modifier.width(10.dp))
                Text(
                    step.label,
                    style = JyotishTypeScale.BodyCompact,
                    color = if (step.done) colors.TextMuted else colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal fun formatLiveStreamText(rawStreamText: String): String =
    ContentCleaner.cleanForStreaming(rawStreamText)

/** The turn that is still being produced: header with a running clock, the rail, then the text as it streams. */
@Composable
fun LiveTurn(steps: List<TimelineStep>, streamText: String, startedAt: Long, onCancel: () -> Unit) {
    val colors = AppTheme.current
    val seconds by produceState(initialValue = 0L, startedAt) {
        while (true) {
            value = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Working ${seconds}s", style = JyotishTypeScale.DataValue, color = colors.TextPrimary, modifier = Modifier.weight(1f))
            Text("Stop", style = JyotishTypeScale.BodyCompact, color = colors.TextMuted, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onCancel() }.padding(horizontal = 10.dp, vertical = 6.dp))
        }
        if (steps.isNotEmpty()) TimelineRail(steps)
        if (streamText.isNotBlank()) {
            val cleanedStreamText = remember(streamText) { formatLiveStreamText(streamText) }
            if (cleanedStreamText.isNotBlank()) {
                Text(
                    text = cleanedStreamText,
                    style = JyotishTypeScale.BodyLarge,
                    color = colors.TextPrimary
                )
            }
        }
    }
}

/** A finished turn: the answer, and above it one folded row that opens into what was read and thought. */
@Composable
fun FinishedTurn(message: ChatMessage) {
    val colors = AppTheme.current
    var open by remember { mutableStateOf(false) }
    val tools: List<ToolCall> = message.toolCalls.distinctBy { it.name + it.arguments }
    val steps = buildList {
        if (!message.thinking.isNullOrBlank()) add(TimelineStep("think", "Reasoning", true))
        tools.forEach { add(TimelineStep("tool", toolLabel(it.name), true)) }
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (steps.isNotEmpty()) {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { open = !open }.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.TextMuted)
                Spacer(Modifier.width(4.dp))
                Text(
                    if (tools.isEmpty()) "Reasoning" else "Read ${tools.size} ${if (tools.size == 1) "source" else "sources"}",
                    style = JyotishTypeScale.Meta,
                    color = colors.TextMuted
                )
            }
            AnimatedVisibility(visible = open) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimelineRail(steps, window = 40)
                    if (!message.thinking.isNullOrBlank()) {
                        Text(message.thinking, style = JyotishTypeScale.BodyCompact, color = colors.TextMuted)
                    }
                }
            }
        }
        if (message.content.isNotBlank()) {
            ThemedMarkdownText(markdown = message.content, textColor = colors.TextPrimary, linkColor = colors.AccentGold, textSize = 14f)
        }
    }
}

@Composable
fun UserBubble(text: String) {
    val colors = AppTheme.current
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(colors.ChipBackground)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(text, style = JyotishTypeScale.Body, color = colors.TextPrimary)
        }
    }
}
