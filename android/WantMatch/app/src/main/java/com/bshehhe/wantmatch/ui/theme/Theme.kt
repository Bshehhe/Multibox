package com.bshehhe.wantmatch.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF6256D9),
    onPrimary = Color.White,
    secondary = Color(0xFF477A68),
    background = Color(0xFFF6F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFECEBF3),
    onSurface = Color(0xFF191923),
    onSurfaceVariant = Color(0xFF666675),
    outlineVariant = Color(0xFFE0DFE8)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB9B0FF),
    onPrimary = Color(0xFF211A5A),
    secondary = Color(0xFF9DD5BE),
    background = Color(0xFF121218),
    surface = Color(0xFF1D1D26),
    surfaceVariant = Color(0xFF2B2A36),
    onSurface = Color(0xFFF0EFF7),
    onSurfaceVariant = Color(0xFFB8B6C5),
    outlineVariant = Color(0xFF41404D)
)

@Composable
fun WantMatchTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
