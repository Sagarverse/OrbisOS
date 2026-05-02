package com.sagar.orbis.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class AppItem(
    val id: String,
    val name: String,
    val icon: ImageVector? = null,
    val colorHint: Color = Color.White
)
