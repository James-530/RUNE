package com.rune.companion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RuneDarkColorScheme = darkColorScheme(
    primary = RuneCyan,
    onPrimary = RuneAbyss,
    secondary = RuneViolet,
    onSecondary = Color.White,
    background = RuneAbyss,
    onBackground = RuneSilver,
    surface = RuneSurface,
    onSurface = RuneSilver,
    surfaceVariant = RuneMidnight,
    onSurfaceVariant = RuneSilver,
)

@Composable
fun RuneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RuneDarkColorScheme,
        typography = RuneTypography,
        content = content,
    )
}
