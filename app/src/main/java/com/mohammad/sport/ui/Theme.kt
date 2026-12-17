package com.mohammad.sport.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF1B6B4A),
    secondary = Color(0xFF3F7D5A),
    tertiary = Color(0xFFC97B2C)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6FD3A2),
    secondary = Color(0xFF9ED8B6),
    tertiary = Color(0xFFE8B071)
)

@Composable
fun SportTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        content = content
    )
}
