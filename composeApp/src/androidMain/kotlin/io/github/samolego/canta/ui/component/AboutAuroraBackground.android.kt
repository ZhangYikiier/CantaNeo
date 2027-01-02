// Copyright 2026, compose-miuix-ui contributors (Apache-2.0)
// Adapted for CantaNeo Android AGSL RuntimeShader aurora backdrop.

package io.github.samolego.canta.ui.component

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val OS3_BG_FRAG = """
    uniform vec2 uResolution;
    uniform float uAnimTime;
    uniform vec4 uBound;
    uniform float uTranslateY;
    uniform vec3 uPoints[4];
    uniform vec2 uPointsAnim[4];
    uniform vec4 uColors[4];
    uniform float uAlphaMulti;
    uniform float uNoiseScale;
    uniform float uPointRadiusMulti;
    uniform float uSaturateOffset;
    uniform float uLightOffset;

    vec3 rgb2hsv(vec3 c) {
        vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
        vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
        vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));
        float d = q.x - min(q.w, q.y);
        float e = 1.0e-10;
        return vec3(abs(q.z + (q.w - q.y) / (6.0 * d + e)), d / (q.x + e), q.x);
    }

    vec3 hsv2rgb(vec3 c) {
        vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
        vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
        return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
    }

    float hash(vec2 p) {
        vec3 p3 = fract(vec3(p.xyx) * 0.13);
        p3 += dot(p3, p3.yzx + 3.333);
        return fract((p3.x + p3.y) * p3.z);
    }

    float perlin(vec2 x) {
        vec2 i = floor(x); vec2 f = fract(x);
        float a = hash(i); float b = hash(i + vec2(1.0, 0.0));
        float c = hash(i + vec2(0.0, 1.0)); float d = hash(i + vec2(1.0, 1.0));
        vec2 u = f * f * (3.0 - 2.0 * f);
        return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
    }

    float gradientNoise(in vec2 uv) {
        return fract(52.9829189 * fract(dot(uv, vec2(0.06711056, 0.00583715))));
    }

    vec4 main(vec2 fragCoord) {
        vec2 vUv = fragCoord / uResolution;
        vUv.y = 1.0 - vUv.y;
        vec2 uv = vUv;
        uv -= vec2(0.0, uTranslateY);
        uv.xy -= uBound.xy;
        uv.xy /= uBound.zw;

        vec4 color = vec4(0.0);
        float noiseValue = perlin(vUv * uNoiseScale + vec2(-uAnimTime, -uAnimTime));

        for (int i = 0; i < 4; i++) {
            vec4 pointColor = uColors[i];
            pointColor.rgb *= pointColor.a;
            vec2 point = uPointsAnim[i];
            float rad = uPoints[i].z * uPointRadiusMulti;
            float d = distance(uv, point);
            float pct = smoothstep(rad, 0.0, d);
            color.rgb = mix(color.rgb, pointColor.rgb, pct);
            color.a = mix(color.a, pointColor.a, pct);
        }

        float oppositeNoise = smoothstep(0.0, 1.0, noiseValue);
        if (color.a > 0.0001) {
            color.rgb /= color.a;
        }
        vec3 hsv = rgb2hsv(color.rgb);
        hsv.y = mix(hsv.y, 0.0, oppositeNoise * uSaturateOffset);
        color.rgb = hsv2rgb(hsv);
        color.rgb += oppositeNoise * uLightOffset;

        color.a = clamp(color.a, 0.0, 1.0);
        color.a *= uAlphaMulti;

        color += (10.0 / 255.0) * gradientNoise(fragCoord.xy) - (5.0 / 255.0);
        return vec4(color.rgb * color.a, color.a);
    }
"""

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
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || reducedMotion) {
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
        return
    }
    ShaderAboutAuroraBackground(
        isDarkTheme = isDarkTheme,
        isWideLayout = isWideLayout,
        surfaceColor = surfaceColor,
        alpha = alpha,
        modifier = modifier,
        bgModifier = bgModifier,
        content = content,
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun ShaderAboutAuroraBackground(
    isDarkTheme: Boolean,
    isWideLayout: Boolean,
    surfaceColor: Color,
    alpha: () -> Float,
    modifier: Modifier,
    bgModifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val painter = remember { AuroraShaderPainter() }
    val preset = remember(isWideLayout, isDarkTheme) {
        AboutAuroraConfig.get(isWideLayout, isDarkTheme)
    }
    val colorStage = remember { Animatable(0f) }
    var isResumed by remember { mutableStateOf(true) }

    LifecycleResumeEffect(Unit) {
        isResumed = true
        onPauseOrDispose { isResumed = false }
    }

    LaunchedEffect(preset, isResumed) {
        if (!isResumed) return@LaunchedEffect
        snapshotFlow { alpha() > 0f }
            .distinctUntilChanged()
            .collectLatest { visible ->
                if (!visible) return@collectLatest
                var targetStage = floor(colorStage.value) + 1f
                while (isActive) {
                    delay((preset.colorInterpPeriod * 500).toLong())
                    colorStage.animateTo(
                        targetValue = targetStage,
                        animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                    )
                    targetStage += 1f
                }
            }
    }

    Box(modifier = modifier) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .then(bgModifier)
                .then(
                    AuroraShaderElement(
                        painter = painter,
                        preset = preset,
                        isWideLayout = isWideLayout,
                        isDarkTheme = isDarkTheme,
                        surfaceColor = surfaceColor,
                        isActiveAnimation = isResumed,
                        colorStage = { colorStage.value },
                        alpha = alpha,
                    ),
                ),
        )
        content()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AuroraShaderPainter {
    private val runtimeShader = RuntimeShader(OS3_BG_FRAG).also { shader ->
        shader.setFloatUniform("uTranslateY", 0f)
        shader.setFloatUniform("uNoiseScale", 1.5f)
        shader.setFloatUniform("uPointRadiusMulti", 1f)
        shader.setFloatUniform("uAlphaMulti", 1f)
    }
    val brush: Brush = ShaderBrush(runtimeShader)

    private val resolution = FloatArray(2)
    private val bound = FloatArray(4)
    private val colorsBuffer = FloatArray(16)
    private val pointsAnimBuffer = FloatArray(8)

    private var animTime = Float.NaN
    private var isDarkCached: Boolean? = null
    private var isWideCached: Boolean? = null
    private var cachedDrawHeight = Float.NaN
    private var cachedTotalHeight = Float.NaN
    private var cachedTotalWidth = Float.NaN
    private var cachedColorStage = Float.NaN
    private var cachedColorsPreset: AboutAuroraConfig.Preset? = null
    private var cachedPointsAnimTime = Float.NaN
    private var cachedPointsAnimPreset: AboutAuroraConfig.Preset? = null

    fun updateResolution(width: Float, height: Float) {
        if (resolution[0] == width && resolution[1] == height) return
        resolution[0] = width
        resolution[1] = height
        runtimeShader.setFloatUniform("uResolution", resolution)
    }

    fun updateBoundIfNeeded(drawHeight: Float, totalHeight: Float, totalWidth: Float) {
        if (cachedDrawHeight == drawHeight && cachedTotalHeight == totalHeight && cachedTotalWidth == totalWidth) {
            return
        }
        val heightRatio = if (totalHeight > 0f) drawHeight / totalHeight else 0.5f
        if (totalWidth <= totalHeight) {
            bound[0] = 0f
            bound[1] = 1f - heightRatio
            bound[2] = 1f
            bound[3] = heightRatio
        } else {
            val aspectRatio = if (totalHeight > 0f) totalWidth / totalHeight else 1f
            val contentCenterY = 1f - heightRatio / 2f
            bound[0] = 0f
            bound[1] = contentCenterY - aspectRatio / 2f
            bound[2] = 1f
            bound[3] = aspectRatio
        }
        runtimeShader.setFloatUniform("uBound", bound)
        cachedDrawHeight = drawHeight
        cachedTotalHeight = totalHeight
        cachedTotalWidth = totalWidth
    }

    fun updatePresetIfNeeded(isWideLayout: Boolean, isDark: Boolean, preset: AboutAuroraConfig.Preset) {
        if (isDarkCached == isDark && isWideCached == isWideLayout) return
        runtimeShader.setFloatUniform("uPoints", preset.points)
        runtimeShader.setFloatUniform("uLightOffset", preset.lightOffset)
        runtimeShader.setFloatUniform("uSaturateOffset", preset.saturateOffset)
        isDarkCached = isDark
        isWideCached = isWideLayout
    }

    fun updateColors(preset: AboutAuroraConfig.Preset, stage: Float) {
        if (cachedColorsPreset === preset && cachedColorStage == stage) return
        val base = stage.toInt()
        val fraction = stage - base
        val start = AboutAuroraConfig.colorsForCycleIndex(preset, base)
        val end = AboutAuroraConfig.colorsForCycleIndex(preset, base + 1)
        for (i in 0 until 16) {
            colorsBuffer[i] = start[i] + (end[i] - start[i]) * fraction
        }
        runtimeShader.setFloatUniform("uColors", colorsBuffer)
        cachedColorsPreset = preset
        cachedColorStage = stage
    }

    fun updateAnimTime(time: Float) {
        if (animTime == time) return
        animTime = time
        runtimeShader.setFloatUniform("uAnimTime", animTime)
    }

    fun updatePointsAnim(time: Float, preset: AboutAuroraConfig.Preset) {
        if (cachedPointsAnimTime == time && cachedPointsAnimPreset === preset) return
        val offset = preset.pointOffset
        var i = 0
        while (i < 4) {
            val srcX = preset.points[i * 3]
            val srcY = preset.points[i * 3 + 1]
            val animX = srcX + sin(time + srcY) * offset
            val animY = srcY + cos(time + animX) * offset
            pointsAnimBuffer[i * 2] = animX
            pointsAnimBuffer[i * 2 + 1] = animY
            i++
        }
        runtimeShader.setFloatUniform("uPointsAnim", pointsAnimBuffer)
        cachedPointsAnimTime = time
        cachedPointsAnimPreset = preset
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private data class AuroraShaderElement(
    val painter: AuroraShaderPainter,
    val preset: AboutAuroraConfig.Preset,
    val isWideLayout: Boolean,
    val isDarkTheme: Boolean,
    val surfaceColor: Color,
    val isActiveAnimation: Boolean,
    val colorStage: () -> Float,
    val alpha: () -> Float,
) : ModifierNodeElement<AuroraShaderNode>() {
    override fun create(): AuroraShaderNode = AuroraShaderNode(
        painter = painter,
        preset = preset,
        isWideLayout = isWideLayout,
        isDarkTheme = isDarkTheme,
        surfaceColor = surfaceColor,
        isActiveAnimation = isActiveAnimation,
        colorStage = colorStage,
        alpha = alpha,
    )

    override fun update(node: AuroraShaderNode) {
        node.update(
            painter = painter,
            preset = preset,
            isWideLayout = isWideLayout,
            isDarkTheme = isDarkTheme,
            surfaceColor = surfaceColor,
            isActiveAnimation = isActiveAnimation,
            colorStage = colorStage,
            alpha = alpha,
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AuroraShaderNode(
    private var painter: AuroraShaderPainter,
    private var preset: AboutAuroraConfig.Preset,
    private var isWideLayout: Boolean,
    private var isDarkTheme: Boolean,
    private var surfaceColor: Color,
    private var isActiveAnimation: Boolean,
    private var colorStage: () -> Float,
    private var alpha: () -> Float,
) : Modifier.Node(), DrawModifierNode {
    private var animationJob: Job? = null
    private var animTime: Float = 0f
    private var startOffset: Float = 0f

    override fun onAttach() {
        if (isActiveAnimation && alpha() > 0f) {
            startAnimation()
        }
    }

    override fun onDetach() {
        animationJob?.cancel()
        animationJob = null
    }

    fun update(
        painter: AuroraShaderPainter,
        preset: AboutAuroraConfig.Preset,
        isWideLayout: Boolean,
        isDarkTheme: Boolean,
        surfaceColor: Color,
        isActiveAnimation: Boolean,
        colorStage: () -> Float,
        alpha: () -> Float,
    ) {
        this.painter = painter
        this.preset = preset
        this.isWideLayout = isWideLayout
        this.isDarkTheme = isDarkTheme
        this.surfaceColor = surfaceColor
        this.isActiveAnimation = isActiveAnimation
        this.colorStage = colorStage
        this.alpha = alpha
        if (!isActiveAnimation || alpha() <= 0f) {
            animationJob?.cancel()
            animationJob = null
        } else if (animationJob == null && isAttached) {
            startAnimation()
        }
        invalidateDraw()
    }

    private fun startAnimation() {
        animationJob?.cancel()
        startOffset = animTime
        animationJob = coroutineScope.launch {
            val minDeltaNanos = 1_000_000_000L / 30L
            val origin = withFrameNanos { it }
            var lastEmit = origin
            while (isActive) {
                val now = withFrameNanos { it }
                if (now - lastEmit < minDeltaNanos) continue
                lastEmit = now
                animTime = startOffset + (now - origin) / 1_000_000_000f
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawRect(surfaceColor)
        val alphaValue = alpha().coerceIn(0f, 1f)
        if (!isActiveAnimation || alphaValue <= 0f) {
            animationJob?.cancel()
            animationJob = null
        } else if (animationJob == null && isAttached) {
            startAnimation()
        }
        if (alphaValue > 0f && size.width > 0f && size.height > 0f) {
            val drawHeight = if (isWideLayout) size.height * 0.85f else size.height * 0.56f
            painter.updateResolution(size.width, size.height)
            painter.updateBoundIfNeeded(drawHeight, size.height, size.width)
            painter.updatePresetIfNeeded(isWideLayout, isDarkTheme, preset)
            painter.updateColors(preset, colorStage())
            painter.updateAnimTime(animTime)
            painter.updatePointsAnim(animTime, preset)
            drawRect(painter.brush, alpha = alphaValue)
        }
        drawContent()
    }
}
