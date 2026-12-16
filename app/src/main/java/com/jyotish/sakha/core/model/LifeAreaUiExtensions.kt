package com.jyotish.sakha.core.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

val LifeArea.icon: ImageVector
    get() = when (this) {
        LifeArea.GENERAL -> Icons.Outlined.Public
        LifeArea.CAREER -> Icons.Outlined.Work
        LifeArea.RELATIONSHIPS -> Icons.Outlined.Favorite
        LifeArea.HEALTH -> Icons.Outlined.Healing
        LifeArea.FINANCE -> Icons.Outlined.AccountBalance
        LifeArea.EDUCATION -> Icons.Outlined.School
        LifeArea.SPIRITUAL -> Icons.Outlined.SelfImprovement
        LifeArea.FAMILY -> Icons.Outlined.FamilyRestroom
        LifeArea.PROPERTY -> Icons.Outlined.Home
        LifeArea.FOREIGN -> Icons.Outlined.Public
    }

val LifeArea.color: Color
    get() = when (this) {
        LifeArea.GENERAL -> Color(0xFF9E9E9E)
        LifeArea.CAREER -> Color(0xFF2196F3)
        LifeArea.RELATIONSHIPS -> Color(0xFFE91E63)
        LifeArea.HEALTH -> Color(0xFF4CAF50)
        LifeArea.FINANCE -> Color(0xFFFF9800)
        LifeArea.SPIRITUAL -> Color(0xFF9C27B0)
        LifeArea.EDUCATION -> Color(0xFF00BCD4)
        LifeArea.FAMILY -> Color(0xFF795548)
        LifeArea.PROPERTY -> Color(0xFF8BC34A)
        LifeArea.FOREIGN -> Color(0xFF607D8B)
    }
