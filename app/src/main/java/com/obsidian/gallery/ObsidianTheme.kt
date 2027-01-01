package com.obsidian.gallery

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ObsidianDark = darkColorScheme(
    primary = Color(0xFFB6A6FF),
    onPrimary = Color(0xFF171323),
    secondary = Color(0xFF9BA6B8),
    background = Color(0xFF0D0E11),
    surface = Color(0xFF15171C),
    surfaceVariant = Color(0xFF20232A),
    onBackground = Color(0xFFF3F2F7),
    onSurface = Color(0xFFF3F2F7)
)
private val ObsidianLight = lightColorScheme(
    primary = Color(0xFF51428A),
    onPrimary = Color.White,
    secondary = Color(0xFF596273),
    background = Color(0xFFF6F6F8),
    surface = Color.White,
    surfaceVariant = Color(0xFFE9EAF0),
    onBackground = Color(0xFF171820),
    onSurface = Color(0xFF171820)
)

@Composable
fun ObsidianTheme(themeMode: Int, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) ObsidianDark else ObsidianLight, content = content)
}
