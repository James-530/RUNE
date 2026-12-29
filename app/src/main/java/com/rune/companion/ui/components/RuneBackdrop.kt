package com.rune.companion.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.rune.companion.ui.theme.RuneAbyss
import com.rune.companion.ui.theme.RuneCyan
import com.rune.companion.ui.theme.RuneMidnight
import com.rune.companion.ui.theme.RuneViolet

@Composable
fun RuneBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val backgroundBrush = remember {
        Brush.verticalGradient(listOf(RuneMidnight, RuneAbyss))
    }
    Box(
        modifier = modifier
            .background(backgroundBrush)
            .drawWithCache {
                val topRightGlow = Brush.radialGradient(
                    colors = listOf(RuneViolet.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.10f),
                    radius = size.minDimension * 0.95f,
                )
                val bottomLeftGlow = Brush.radialGradient(
                    colors = listOf(RuneCyan.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.10f, size.height * 0.92f),
                    radius = size.minDimension * 0.85f,
                )
                onDrawBehind {
                    drawRect(brush = topRightGlow)
                    drawRect(brush = bottomLeftGlow)
                }
            },
    ) {
        content()
    }
}
