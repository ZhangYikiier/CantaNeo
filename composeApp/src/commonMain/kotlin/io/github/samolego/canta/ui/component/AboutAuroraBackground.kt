// Copyright 2026, compose-miuix-ui contributors (Apache-2.0)
// Adapted for CantaNeo multiplatform About screen aurora backdrop.

package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

internal object AboutAuroraConfig {
    class Preset(
        val points: FloatArray,
        val colors1: FloatArray,
        val colors2: FloatArray,
        val colors3: FloatArray,
        val colorInterpPeriod: Float,
        val lightOffset: Float,
        val saturateOffset: Float,
        val pointOffset: Float,
    )

    private val OS3_PHONE_LIGHT = Preset(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = floatArrayOf(1.0f, 0.9f, 0.94f, 1.0f, 1.0f, 0.84f, 0.89f, 1.0f, 0.97f, 0.73f, 0.82f, 1.0f, 0.64f, 0.65f, 0.98f, 1.0f),
        colors2 = floatArrayOf(0.58f, 0.74f, 1.0f, 1.0f, 1.0f, 0.9f, 0.93f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.97f, 0.77f, 0.84f, 1.0f),
        colors3 = floatArrayOf(0.98f, 0.86f, 0.9f, 1.0f, 0.6f, 0.73f, 0.98f, 1.0f, 0.92f, 0.93f, 1.0f, 1.0f, 0.56f, 0.69f, 1.0f, 1.0f),
        colorInterpPeriod = 5.0f,
        lightOffset = 0.1f,
        saturateOffset = 0.2f,
        pointOffset = 0.2f,
    )

    private val OS3_PHONE_DARK = Preset(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = floatArrayOf(0.2f, 0.06f, 0.88f, 0.4f, 0.3f, 0.14f, 0.55f, 0.5f, 0.0f, 0.64f, 0.96f, 0.5f, 0.11f, 0.16f, 0.83f, 0.4f),
        colors2 = floatArrayOf(0.07f, 0.15f, 0.79f, 0.5f, 0.62f, 0.21f, 0.67f, 0.5f, 0.06f, 0.25f, 0.84f, 0.5f, 0.0f, 0.2f, 0.78f, 0.5f),
        colors3 = floatArrayOf(0.58f, 0.3f, 0.74f, 0.4f, 0.27f, 0.18f, 0.6f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f, 0.12f, 0.16f, 0.7f, 0.6f),
        colorInterpPeriod = 8.0f,
        lightOffset = 0.0f,
        saturateOffset = 0.17f,
        pointOffset = 0.4f,
    )

    private val OS3_PAD_LIGHT = Preset(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = floatArrayOf(0.99f, 0.77f, 0.86f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.72f, 0.74f, 1.0f, 1.0f, 0.98f, 0.76f, 0.8f, 1.0f),
        colors2 = floatArrayOf(0.66f, 0.75f, 1.0f, 1.0f, 1.0f, 0.86f, 0.91f, 1.0f, 0.74f, 0.76f, 1.0f, 1.0f, 0.97f, 0.77f, 0.84f, 1.0f),
        colors3 = floatArrayOf(0.97f, 0.79f, 0.85f, 1.0f, 0.65f, 0.68f, 0.98f, 1.0f, 0.66f, 0.77f, 1.0f, 1.0f, 0.72f, 0.73f, 0.98f, 1.0f),
        colorInterpPeriod = 7.0f,
        lightOffset = 0.1f,
        saturateOffset = 0.2f,
        pointOffset = 0.2f,
    )

    private val OS3_PAD_DARK = Preset(
        points = floatArrayOf(0.8f, 0.2f, 1.0f, 0.8f, 0.9f, 1.0f, 0.2f, 0.9f, 1.0f, 0.2f, 0.2f, 1.0f),
        colors1 = floatArrayOf(0.66f, 0.26f, 0.62f, 0.4f, 0.06f, 0.25f, 0.84f, 0.5f, 0.0f, 0.64f, 0.96f, 0.5f, 0.14f, 0.18f, 0.55f, 0.5f),
        colors2 = floatArrayOf(0.07f, 0.15f, 0.79f, 0.5f, 0.11f, 0.16f, 0.83f, 0.5f, 0.06f, 0.25f, 0.84f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f),
        colors3 = floatArrayOf(0.58f, 0.3f, 0.74f, 0.5f, 0.11f, 0.16f, 0.83f, 0.5f, 0.66f, 0.26f, 0.62f, 0.5f, 0.27f, 0.18f, 0.6f, 0.6f),
        colorInterpPeriod = 7.0f,
        lightOffset = 0.0f,
        saturateOffset = 0.0f,
        pointOffset = 0.2f,
    )

    fun get(isWideLayout: Boolean, isDark: Boolean): Preset = when {
        isWideLayout && isDark -> OS3_PAD_DARK
        isWideLayout -> OS3_PAD_LIGHT
        isDark -> OS3_PHONE_DARK
        else -> OS3_PHONE_LIGHT
    }

    fun colorsForCycleIndex(preset: Preset, index: Int): FloatArray = when (index.mod(4)) {
        1 -> preset.colors1
        3 -> preset.colors3
        else -> preset.colors2
    }
}

/**
 * Full-bleed HyperOS 3 inspired aurora backdrop used behind `AboutScreen`.
 * Uses AGSL `RuntimeShader` on Android 13+ when motion is enabled, and falls back
 * cleanly to a multi-radial gradient canvas on older Android, desktop, web, or power-save mode.
 */
@Composable
expect fun AboutAuroraBackground(
    isDarkTheme: Boolean,
    isWideLayout: Boolean,
    reducedMotion: Boolean,
    surfaceColor: Color,
    alpha: () -> Float,
    modifier: Modifier = Modifier,
    bgModifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
)

@Composable
internal fun FallbackAuroraCanvas(
    isDarkTheme: Boolean,
    isWideLayout: Boolean,
    reducedMotion: Boolean,
    surfaceColor: Color,
    alpha: () -> Float,
    modifier: Modifier = Modifier,
    bgModifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val preset = remember(isWideLayout, isDarkTheme) { AboutAuroraConfig.get(isWideLayout, isDarkTheme) }
    val colorStage = remember { Animatable(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var isResumed by remember { mutableStateOf(true) }
    val isVisible by remember(alpha) { derivedStateOf { alpha() > 0f } }

    LifecycleResumeEffect(Unit) {
        isResumed = true
        onPauseOrDispose { isResumed = false }
    }

    LaunchedEffect(reducedMotion, isResumed, isVisible, preset) {
        if (reducedMotion || !isResumed || !isVisible) return@LaunchedEffect
        var targetStage = floor(colorStage.value) + 1f
        while (isActive) {
            delay((preset.colorInterpPeriod * 500).toLong())
            if (alpha() > 0f) {
                colorStage.animateTo(
                    targetValue = targetStage,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                )
                targetStage += 1f
            }
        }
    }

    LaunchedEffect(reducedMotion, isResumed, isVisible) {
        if (reducedMotion || !isResumed || !isVisible) return@LaunchedEffect
        val minDeltaNanos = 1_000_000_000L / 30L
        val startOffset = animTime
        val origin = withFrameNanos { it }
        var lastEmit = origin
        while (isActive) {
            val now = withFrameNanos { it }
            if (now - lastEmit < minDeltaNanos) continue
            lastEmit = now
            animTime = startOffset + (now - origin) / 1_000_000_000f
        }
    }

    Box(modifier = modifier) {
        Spacer(modifier = Modifier.fillMaxSize())
        Canvas(modifier = Modifier.fillMaxSize().then(bgModifier)) {
            drawRect(surfaceColor)
            val a = alpha().coerceIn(0f, 1f)
            if (a <= 0f) return@Canvas
            val stage = colorStage.value
            val base = stage.toInt()
            val frac = stage - base
            val cStart = AboutAuroraConfig.colorsForCycleIndex(preset, base)
            val cEnd = AboutAuroraConfig.colorsForCycleIndex(preset, base + 1)
            val heightSpan = if (isWideLayout) size.height else size.height * 0.62f
            val baseRadius = maxOf(size.width, heightSpan) * 0.78f

            for (i in 0 until 4) {
                val srcX = preset.points[i * 3]
                val srcY = preset.points[i * 3 + 1]
                val animX = if (reducedMotion) srcX else srcX + sin(animTime + srcY) * preset.pointOffset
                val animY = if (reducedMotion) srcY else srcY + cos(animTime + animX) * preset.pointOffset
                val r = cStart[i * 4] + (cEnd[i * 4] - cStart[i * 4]) * frac
                val g = cStart[i * 4 + 1] + (cEnd[i * 4 + 1] - cStart[i * 4 + 1]) * frac
                val b = cStart[i * 4 + 2] + (cEnd[i * 4 + 2] - cStart[i * 4 + 2]) * frac
                val ca = (cStart[i * 4 + 3] + (cEnd[i * 4 + 3] - cStart[i * 4 + 3]) * frac) * a *
                    if (isDarkTheme) 0.85f else 0.72f
                val center = Offset(animX * size.width, animY * heightSpan)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(r, g, b, ca.coerceIn(0f, 1f)), Color.Transparent),
                        center = center,
                        radius = baseRadius * preset.points[i * 3 + 2],
                    ),
                    radius = baseRadius * preset.points[i * 3 + 2],
                    center = center,
                )
            }
        }
        content()
    }
}
