package com.jyotish.sakha.ui.components.dasha

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTypeScale

private val CardWidth = 84.dp
private val CardHeight = 104.dp

/**
 * The whole life as a row of period cards that scrolls sideways. Every card has the same room for its
 * planet, name and length, whatever the length of the period, and the chosen card is brought into view.
 * Days are epoch days; [todayDay] marks the running period.
 */
@Composable
fun DashaLifeStrip(
    periods: List<DashaSeg>,
    selected: Int,
    todayDay: Long,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (periods.isEmpty()) return
    val ink = vizInk()
    val paper = vizPaper()
    val listState = rememberLazyListState()
    LaunchedEffect(selected) {
        listState.animateScrollToItem((selected - 1).coerceIn(0, periods.lastIndex))
    }
    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        itemsIndexed(periods, key = { i, p -> "${p.key}_$i" }) { i, p ->
            val on = i == selected
            val running = todayDay >= p.startDay && todayDay < p.endDay
            val corner by animateDpAsState(if (on) 24.dp else 16.dp, tween(260), label = "life-corner")
            val fg = if (on) paper else ink
            val muted = if (on) paper.copy(alpha = 0.7f) else AppTheme.TextMuted
            Column(
                modifier = Modifier
                    .width(CardWidth)
                    .height(CardHeight)
                    .clip(RoundedCornerShape(corner))
                    .background(if (on) ink else AppTheme.ChipBackground)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) }
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (p.planet != null) PixelPlanet(planet = p.planet, size = 30.dp, color = fg)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = p.label,
                    style = JyotishTypeScale.Meta.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = p.length,
                    style = JyotishTypeScale.Meta.copy(fontSize = 10.5.sp),
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(width = 20.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(if (running) fg else fg.copy(alpha = 0f))
                )
            }
        }
    }
}
