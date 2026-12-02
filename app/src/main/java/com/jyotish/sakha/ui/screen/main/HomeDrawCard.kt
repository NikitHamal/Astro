package com.jyotish.sakha.ui.screen.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jyotish.sakha.core.common.StringKeyWisdom
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.data.localization.stringResource
import com.jyotish.sakha.ui.components.PixelPlanet
import com.jyotish.sakha.ui.components.wisdom.WisdomQuotes
import com.jyotish.sakha.ui.components.wisdom.WisdomStore
import com.jyotish.sakha.ui.theme.AppTheme
import com.jyotish.sakha.ui.theme.JyotishTypeScale
import com.jyotish.sakha.ui.theme.displayCaps

/**
 * One compact row under the timeline card. Until a card is drawn today it is a single invitation to
 * draw; afterwards it carries the line the card gave. Either way it opens the draw screen.
 */
@Composable
fun HomeDrawCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val drawn = remember { WisdomStore.read(context) }
    val ink = AppTheme.TextPrimary
    val paper = AppTheme.ScreenBackground
    val shape = RoundedCornerShape(HomeDesignTokens.CardCornerRadius)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AppTheme.CardBackground)
            .border(HomeDesignTokens.BorderWidth, AppTheme.BorderColor, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ink),
            contentAlignment = Alignment.Center
        ) {
            if (drawn == null) {
                Box(
                    modifier = Modifier
                        .size(width = 17.dp, height = 24.dp)
                        .border(1.5.dp, paper, RoundedCornerShape(4.dp))
                )
            } else {
                PixelPlanet(planet = Nakshatra.entries[drawn.nakshatra].ruler, size = 28.dp, color = paper)
            }
        }
        Spacer(Modifier.width(12.dp))
        if (drawn == null) {
            Text(
                text = stringResource(StringKeyWisdom.DRAW),
                modifier = Modifier.weight(1f),
                style = JyotishTypeScale.Meta.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = AppTheme.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        } else {
            val line = WisdomQuotes.all[drawn.quote]
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayCaps(line.tag),
                    style = JyotishTypeScale.Meta.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp),
                    color = AppTheme.TextMuted,
                    maxLines = 1
                )
                Text(
                    text = line.text,
                    modifier = Modifier.padding(top = 2.dp),
                    style = JyotishTypeScale.Voice.copy(fontSize = 16.sp, lineHeight = 21.sp),
                    color = ink,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
