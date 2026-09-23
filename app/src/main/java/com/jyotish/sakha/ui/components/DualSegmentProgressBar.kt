package com.jyotish.sakha.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Dual Segment Capsule Progress Bar (Reference Image 6)
 * Two horizontal capsules side-by-side:
 * [ ======= ]  [ ======= ]
 * Segment 1 fills from 0% to 50% of total progress,
 * Segment 2 fills from 50% to 100% of total progress.
 */
@Composable
fun DualSegmentProgressBar(
    progress: Float, // 0.0 to 1.0
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f)
) {
    val seg1 = (progress / 0.5f).coerceIn(0f, 1f)
    val seg2 = ((progress - 0.5f) / 0.5f).coerceIn(0f, 1f)

    Row(
        modifier = modifier
            .width(220.dp)
            .height(5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Segment 1
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(seg1)
                    .background(activeColor)
            )
        }

        // Segment 2
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(seg2)
                    .background(activeColor)
            )
        }
    }
}
