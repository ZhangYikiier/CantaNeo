package io.github.samolego.canta.ui.component

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
actual fun AboutAuroraBackground(
    isDarkTheme: Boolean,
    isWideLayout: Boolean,
    reducedMotion: Boolean,
    surfaceColor: Color,
    alpha: () -> Float,
    modifier: Modifier,
    bgModifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    FallbackAuroraCanvas(
        isDarkTheme = isDarkTheme,
        isWideLayout = isWideLayout,
        reducedMotion = reducedMotion,
        surfaceColor = surfaceColor,
        alpha = alpha,
        modifier = modifier,
        bgModifier = bgModifier,
        content = content,
    )
}
