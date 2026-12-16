package com.jyotish.sakha.ephemeris.synastry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector

val CompatibilityCategory.icon: ImageVector
    get() = when (iconType) {
        SynastryCategoryIcon.EMOTIONAL -> Icons.Filled.Favorite
        SynastryCategoryIcon.ROMANTIC -> Icons.Filled.FavoriteBorder
        SynastryCategoryIcon.COMMUNICATION -> Icons.Filled.ChatBubble
        SynastryCategoryIcon.STABILITY -> Icons.Filled.Shield
        SynastryCategoryIcon.GROWTH -> Icons.Filled.TrendingUp
    }
