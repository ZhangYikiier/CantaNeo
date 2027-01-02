package io.github.samolego.canta.ui.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.material3.Surface
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.LiquidInteractiveHighlight
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.SaltGlassDefaults
import io.github.samolego.canta.ui.component.cantaVerticalOverscroll
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.component.rememberUnclippedShadowElevation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Pure MD3/M3E anchor popup transition: crisp scale (`0.88f -> 1f`) + fade (`0f -> 1f`)
 * with live predictive-back tracking and zero COUI Bezier gravity arc.
 */
@Stable
internal class ExpressivePopupTransitionState(
    private val scope: CoroutineScope,
    private val visibleProvider: () -> Boolean,
) {
    val openProgress = Animatable(0f)
    val alphaProgress = Animatable(0f)
    val backProgress = Animatable(0f)
    private var backJob: Job? = null
    var mounted by mutableStateOf(false)

    val isMounted: Boolean get() = visibleProvider() || mounted

    val passTouches: Boolean by derivedStateOf {
        !visibleProvider() || alphaProgress.value < 0.08f
    }

    val interactionEnabled: Boolean
        get() = visibleProvider() && backProgress.value == 0f

    val effectiveAlpha: Float
        get() = (alphaProgress.value * (1f - backProgress.value)).coerceIn(0f, 1f)

    val effectiveScale: Float
        get() {
            val base = lerp(0.88f, 1f, openProgress.value.coerceIn(0f, 1.05f))
            return (base * (1f - 0.14f * backProgress.value)).coerceAtLeast(0.01f)
        }

    fun onBackProgress(progress: Float) {
        backJob?.cancel()
        val clamped = progress.coerceIn(0f, 1f)
        backJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            backProgress.snapTo(clamped)
        }
    }

    fun onBackCancel() {
        backJob?.cancel()
        backJob = scope.launch {
            backProgress.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium))
        }
    }
}

@Composable
internal fun rememberExpressivePopupTransition(visible: Boolean): ExpressivePopupTransitionState {
    val scope = rememberCoroutineScope()
    val currentVisible by rememberUpdatedState(visible)
    val state = remember(scope) { ExpressivePopupTransitionState(scope) { currentVisible } }
    LaunchedEffect(visible) {
        if (visible) {
            state.mounted = true
            state.backProgress.snapTo(0f)
            launch {
                state.openProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                )
            }
            launch {
                state.alphaProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 120, easing = LinearOutSlowInEasing),
                )
            }
        } else {
            launch {
                state.openProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
                )
            }
            state.alphaProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
            )
            state.backProgress.snapTo(0f)
            state.mounted = false
        }
    }
    return state
}

internal fun Modifier.expressivePopupTransform(
    transition: ExpressivePopupTransitionState,
    transformOrigin: TransformOrigin,
): Modifier = graphicsLayer {
    val s = transition.effectiveScale
    scaleX = s
    scaleY = s
    alpha = transition.effectiveAlpha
    this.transformOrigin = transformOrigin
}

/**
 * Thrown inside the highlight fade-out coroutine once [CouiPopupMotionDefaults.ItemPressMinVisibleProgress]
 * has been reached so quick taps still flash before fading away.
 */
private class HighlightThresholdReached : CancellationException("Highlight min visible progress reached")

/**
 * Builds the combined ColorOS 17 three-wave Bezier gravity + elastic 2D drag +
 * predictive-back layer transform. Can be passed either to `Modifier.graphicsLayer`
 * (for solid M3E surfaces) or to `liquidGlassSurface(layerTransform = ...)` (so
 * `drawBackdrop`'s inverse sampling keeps the refracted background stationary).
 */
internal fun buildLiquidMenuLayerTransform(
    highlight: LiquidInteractiveHighlight,
    transition: CouiPopupTransitionState,
    gravityPath: CouiBezierGravityPath,
    restTransformOrigin: TransformOrigin,
    dragEnabled: Boolean = true,
    animateContainerOnBack: Boolean = true,
): GraphicsLayerScope.() -> Unit = {
    val dragX: Float
    val dragY: Float
    val stretchX: Float
    val stretchY: Float
    val p: Float
    if (dragEnabled) {
        val offset = highlight.offset
        p = highlight.pressProgress
        val maxOffset = 34.dp.toPx().coerceAtLeast(1f)
        dragX = maxOffset * tanh(0.22f * offset.x / maxOffset)
        dragY = maxOffset * tanh(0.22f * offset.y / maxOffset)
        val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
        val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
        stretchX = 0.022f * normX - 0.008f * normY
        stretchY = 0.022f * normY - 0.008f * normX
    } else {
        dragX = 0f
        dragY = 0f
        stretchX = 0f
        stretchY = 0f
        p = 0f
    }

    // Clamp lower bound slightly above 0 to keep backdrop shader matrices invertible.
    val rawScale = if (animateContainerOnBack) {
        transition.effectiveScale
    } else {
        transition.scaleProgress.value.coerceAtLeast(0f)
    }
    val safeScale = rawScale.coerceAtLeast(0.001f)
    val rawPath = if (animateContainerOnBack) {
        transition.effectivePath
    } else {
        transition.pathProgress.value
    }
    val pathPoint = gravityPath.pointAt(rawPath)
    val pivotCompX = size.width * (0.5f - restTransformOrigin.pivotFractionX) * (1f - safeScale)
    val pivotCompY = size.height * (0.5f - restTransformOrigin.pivotFractionY) * (1f - safeScale)

    scaleX = safeScale * (1f + 0.018f * p + stretchX)
    scaleY = safeScale * (1f + 0.018f * p + stretchY)
    translationX = dragX + pathPoint.x + pivotCompX
    translationY = dragY + pathPoint.y + pivotCompY
    transformOrigin = if (
        rawScale < 0.999f ||
        rawPath < 0.999f ||
        (animateContainerOnBack && transition.backProgress.value > 0.001f)
    ) {
        restTransformOrigin
    } else {
        TransformOrigin.Center
    }
}

/**
 * Combines ColorOS 17's three-wave Bezier gravity open/close motion with our responsive
 * 2D elastic press-and-drag transform. Keeps [LiquidInteractiveHighlight.gestureModifier]
 * outside [graphicsLayer] so card displacement never feeds back into pointer coordinates.
 */
internal fun Modifier.liquidMenuDragTransform(
    highlight: LiquidInteractiveHighlight,
    transition: CouiPopupTransitionState,
    gravityPath: CouiBezierGravityPath,
    restTransformOrigin: TransformOrigin,
    interactionEnabled: Boolean = transition.interactionEnabled,
    dragEnabled: Boolean = true,
    animateContainerOnBack: Boolean = true,
): Modifier = this
    .then(if (interactionEnabled && dragEnabled) highlight.gestureModifier else Modifier)
    .graphicsLayer(
        buildLiquidMenuLayerTransform(
            highlight = highlight,
            transition = transition,
            gravityPath = gravityPath,
            restTransformOrigin = restTransformOrigin,
            dragEnabled = dragEnabled,
            animateContainerOnBack = animateContainerOnBack,
        ),
    )

/**
 * Entry rendered inside [GlassSlidingMenuList], supporting both instant taps and
 * ColorOS 17 shared-mask drag selection with haptic feedback.
 */
data class GlassSlidingMenuEntry(
    val key: String,
    val onActivate: () -> Unit,
    val showDividerBelow: Boolean = false,
    val content: @Composable (isHovered: Boolean) -> Unit,
)

/**
 * Reusable popup menu container porting ColorOS 17's `COUITouchRecyclerView` shared
 * highlight mask: a single scalar center-to-center spring (`stiffness = 1754.6f`) that
 * preserves velocity across retargets, flashes to at least `0.7f` on quick taps, uses
 * soft hover tints (`#14000000` / `#26FFFFFF`), and draws directly via `drawWithContent`.
 */
@Composable
fun GlassSlidingMenuList(
    entries: List<GlassSlidingMenuEntry>,
    modifier: Modifier = Modifier,
    verticalSpacing: Dp = 0.dp,
    dividerColor: Color = Color.Unspecified,
    interactionEnabled: Boolean = true,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val resolvedDividerColor = if (dividerColor != Color.Unspecified) {
        dividerColor
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
    }
    if (isExpressive) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            entries.forEach { entry ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = interactionEnabled, onClick = entry.onActivate),
                ) {
                    entry.content(false)
                }
                if (entry.showDividerBelow) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        thickness = 0.5.dp,
                        color = resolvedDividerColor,
                    )
                }
            }
        }
        return
    }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val currentEntries by rememberUpdatedState(entries)

    val itemBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var hoveredIndex by remember { mutableStateOf<Int?>(null) }

    // Shared mask geometry driven by a single scalar spring over center-to-center distance.
    var startTop by remember { mutableFloatStateOf(0f) }
    var startBottom by remember { mutableFloatStateOf(0f) }
    var endTop by remember { mutableFloatStateOf(0f) }
    var endBottom by remember { mutableFloatStateOf(0f) }
    var travelDistance by remember { mutableFloatStateOf(0f) }
    var travelled by remember { mutableFloatStateOf(0f) }
    val travelVelocityRef = remember { FloatArray(1) }
    var geometryJob by remember { mutableStateOf<Job?>(null) }

    val highlightAlpha = remember { Animatable(0f) }
    var alphaJob by remember { mutableStateOf<Job?>(null) }
    var exiting by remember { mutableStateOf(false) }

    fun currentTop(): Float {
        val frac = if (travelDistance > 0f) (travelled / travelDistance).coerceIn(0f, 1f) else 1f
        return lerp(startTop, endTop, frac)
    }

    fun currentBottom(): Float {
        val frac = if (travelDistance > 0f) (travelled / travelDistance).coerceIn(0f, 1f) else 1f
        return lerp(startBottom, endBottom, frac)
    }

    fun fadeIn() {
        exiting = false
        alphaJob?.cancel()
        alphaJob = coroutineScope.launch {
            highlightAlpha.animateTo(1f, CouiPopupMotionDefaults.ItemPressSpring)
        }
    }

    fun placeHighlight(top: Float, bottom: Float) {
        geometryJob?.cancel()
        startTop = top
        startBottom = bottom
        endTop = top
        endBottom = bottom
        travelDistance = 0f
        travelled = 0f
        travelVelocityRef[0] = 0f
        fadeIn()
    }

    fun moveHighlight(top: Float, bottom: Float) {
        if (exiting || highlightAlpha.value <= 0f) {
            placeHighlight(top, bottom)
            return
        }
        geometryJob?.cancel()
        val fromTop = currentTop()
        val fromBottom = currentBottom()
        val distance = abs((top + bottom) * 0.5f - (fromTop + fromBottom) * 0.5f)
        val velocity = travelVelocityRef[0]
        startTop = fromTop
        startBottom = fromBottom
        endTop = top
        endBottom = bottom
        travelDistance = distance
        travelled = 0f
        if (distance > 0f) {
            geometryJob = coroutineScope.launch {
                animate(0f, distance, velocity, CouiPopupMotionDefaults.ItemMoveSpring) { value, v ->
                    travelled = value
                    travelVelocityRef[0] = v
                }
                travelVelocityRef[0] = 0f
            }
        } else {
            travelVelocityRef[0] = 0f
        }
        fadeIn()
    }

    fun fadeHighlight() {
        exiting = true
        alphaJob?.cancel()
        alphaJob = coroutineScope.launch {
            if (highlightAlpha.value > 0f && highlightAlpha.value < CouiPopupMotionDefaults.ItemPressMinVisibleProgress) {
                try {
                    highlightAlpha.animateTo(1f, CouiPopupMotionDefaults.ItemPressSpring) {
                        if (value >= CouiPopupMotionDefaults.ItemPressMinVisibleProgress) {
                            throw HighlightThresholdReached()
                        }
                    }
                } catch (_: HighlightThresholdReached) {
                    // Minimum visible flash reached; continue fading out.
                }
            }
            highlightAlpha.animateTo(0f, CouiPopupMotionDefaults.ItemPressSpring)
        }
    }

    LaunchedEffect(entries.size) {
        val staleKeys = itemBounds.keys.filter { it >= entries.size }
        staleKeys.forEach { itemBounds.remove(it) }
        if (hoveredIndex != null && (hoveredIndex ?: 0) >= entries.size) {
            hoveredIndex = null
            fadeHighlight()
        }
    }

    val hoverColor = if (isDark) CouiPopupMotionDefaults.ItemPressDark else CouiPopupMotionDefaults.ItemPressLight
    val singleLineThresholdPx = with(density) { 56.dp.toPx() }
    val tallCornerRadiusPx = with(density) { 20.dp.toPx() }

    val enterMarginPx = with(density) { 6.dp.toPx() }
    val exitMarginPx = with(density) { 14.dp.toPx() }

    fun hitTest(pos: Offset, boxSize: IntSize, count: Int, isCurrentlyInside: Boolean): Int? {
        if (count <= 0 || itemBounds.isEmpty()) return null
        val margin = if (isCurrentlyInside) exitMarginPx else enterMarginPx
        if (
            pos.x < -margin ||
            pos.x > boxSize.width + margin ||
            pos.y < -margin ||
            pos.y > boxSize.height + margin
        ) {
            return null
        }
        var nearestIdx: Int? = null
        var nearestDist = Float.MAX_VALUE
        for (i in 0 until count) {
            val bounds = itemBounds[i] ?: continue
            val top = bounds.first
            val bottom = top + bounds.second
            if (pos.y in top..bottom) return i
            val center = top + bounds.second * 0.5f
            val dist = abs(pos.y - center)
            if (dist < nearestDist) {
                nearestDist = dist
                nearestIdx = i
            }
        }
        return nearestIdx
    }

    Box(
        modifier = modifier
            .then(
                if (!interactionEnabled) {
                    Modifier
                } else {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val startIdx = hitTest(down.position, size, currentEntries.size, isCurrentlyInside = false)
                            hoveredIndex = startIdx

                            if (startIdx != null) {
                                itemBounds[startIdx]?.let { (top, height) ->
                                    placeHighlight(top, top + height)
                                }
                            } else {
                                fadeHighlight()
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (change.changedToUpIgnoreConsumed()) {
                                        val finalIdx = hoveredIndex
                                        hoveredIndex = null
                                        fadeHighlight()
                                        change.consume()
                                        if (finalIdx != null && finalIdx in currentEntries.indices) {
                                            currentEntries[finalIdx].onActivate()
                                        }
                                        return@awaitEachGesture
                                    }

                                    val prevIdx = hoveredIndex
                                    val nextIdx = hitTest(
                                        change.position,
                                        size,
                                        currentEntries.size,
                                        isCurrentlyInside = prevIdx != null,
                                    )

                                    if (nextIdx != prevIdx) {
                                        hoveredIndex = nextIdx
                                        if (nextIdx != null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            itemBounds[nextIdx]?.let { (top, height) ->
                                                moveHighlight(top, top + height)
                                            }
                                        } else {
                                            fadeHighlight()
                                        }
                                    }

                                    change.consume()
                                }
                                hoveredIndex = null
                                fadeHighlight()
                            } catch (_: Exception) {
                                hoveredIndex = null
                                fadeHighlight()
                            }
                        }
                    }
                },
            )
            .drawWithContent {
                val maskAlpha = highlightAlpha.value
                if (maskAlpha > 0.001f) {
                    val top = currentTop()
                    val height = currentBottom() - top
                    if (height > 0f && size.width > 0f) {
                        val radius = if (height <= singleLineThresholdPx) {
                            height * 0.5f
                        } else {
                            min(tallCornerRadiusPx, height * 0.5f)
                        }
                        drawRoundRect(
                            color = hoverColor,
                            topLeft = Offset(0f, top),
                            size = Size(size.width, height),
                            cornerRadius = CornerRadius(radius, radius),
                            alpha = maskAlpha.coerceIn(0f, 1f),
                        )
                    }
                }
                drawContent()
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            entries.forEachIndexed { index, entry ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            itemBounds[index] = coords.positionInParent().y to coords.size.height.toFloat()
                        },
                ) {
                    entry.content(hoveredIndex == index)
                }
                if (entry.showDividerBelow) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        thickness = 0.5.dp,
                        color = resolvedDividerColor,
                    )
                }
            }
        }
    }
}

/**
 * Vertically scrollable menu list used in landscape FiltersMenu so tall popovers
 * stay fully reachable without clipping against the viewport edge.
 * Adds generous iOS-style rubber-band overscroll padding top & bottom (no text
 * stretching) and applies padding *after* [verticalScroll] for edge-to-edge motion.
 */
@Composable
fun GlassScrollableMenuList(
    entries: List<GlassSlidingMenuEntry>,
    modifier: Modifier = Modifier,
    dividerColor: Color = Color.Unspecified,
    verticalSpacing: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val resolvedDividerColor = if (dividerColor != Color.Unspecified) {
        dividerColor
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
    }

    val scrollState = rememberScrollState()
    val canScrollMenu by remember(scrollState) {
        derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE }
    }
    if (isExpressive) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            entries.forEach { entry ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = entry.onActivate),
                ) {
                    entry.content(false)
                }
                if (entry.showDividerBelow) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        thickness = 0.5.dp,
                        color = resolvedDividerColor,
                    )
                }
            }
        }
        return
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .cantaVerticalOverscroll(enabled = canScrollMenu, maxPull = 160.dp)
            .verticalScroll(scrollState)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        entries.forEach { entry ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CAPSULE_SHAPE)
                    .clickable(onClick = entry.onActivate),
            ) {
                entry.content(false)
            }
            if (entry.showDividerBelow) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    thickness = 0.5.dp,
                    color = resolvedDividerColor,
                )
            }
        }
    }
}

/**
 * In-window Liquid Glass popover menu anchored below an arbitrary root coordinate
 * (`anchorBottomEnd`), using ColorOS 17 three-wave Bezier gravity open/close motion,
 * shared drag-highlight mask (clears selection when dragged outside), elastic 2D drag,
 * and live predictive-back dismissal.
 */
@Composable
fun LiquidGlassAnchoredMenu(
    visible: Boolean,
    anchorBottomEnd: Offset,
    onDismiss: () -> Unit,
    entries: List<GlassSlidingMenuEntry>,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    width: Dp = 196.dp,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    if (isExpressive) {
        val transition = rememberExpressivePopupTransition(visible = visible)
        PlatformPredictiveBackHandler(
            enabled = visible,
            onProgress = { progress, _ -> transition.onBackProgress(progress) },
            onCancel = { transition.onBackCancel() },
            onBack = onDismiss,
        )
        if (!transition.isMounted) return

        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val safeHorizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
        val safeStartPx = with(density) { safeHorizontal.calculateStartPadding(layoutDirection).roundToPx() }
        val safeEndPx = with(density) { safeHorizontal.calculateEndPadding(layoutDirection).roundToPx() }
        val statusBarTopPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx() }
        val navBottomPx = with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().roundToPx() }
        val marginPx = with(density) { 12.dp.roundToPx() }
        val gapPx = with(density) { 4.dp.roundToPx() }
        val defaultWidthPx = with(density) { width.roundToPx() }

        var rootSize by remember { mutableStateOf(IntSize.Zero) }
        var menuSize by remember { mutableStateOf(IntSize.Zero) }

        val menuW = if (menuSize.width > 0) menuSize.width else defaultWidthPx
        val menuH = menuSize.height
        val minX = safeStartPx + marginPx
        val maxX = (rootSize.width - menuW - safeEndPx - marginPx).coerceAtLeast(minX)
        val topMarginPx = statusBarTopPx + marginPx
        val bottomMarginPx = navBottomPx + marginPx
        val maxY = (rootSize.height - menuH - bottomMarginPx).coerceAtLeast(topMarginPx)
        val placedX = (anchorBottomEnd.x.roundToInt() - menuW).coerceIn(minX, maxX)
        val placedY = (anchorBottomEnd.y.roundToInt() + gapPx).coerceIn(topMarginPx, maxY)
        val pivotFractionX = if (menuW > 0) {
            ((anchorBottomEnd.x - placedX) / menuW.toFloat()).coerceIn(0f, 1f)
        } else {
            0.92f
        }
        val effectiveAlpha = transition.effectiveAlpha
        val shadowElev = rememberUnclippedShadowElevation(3.dp, effectiveAlpha)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rootSize = it },
        ) {
            if (!transition.passTouches) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
                )
            }
            Surface(
                modifier = Modifier
                    .offset { IntOffset(placedX, placedY) }
                    .width(width)
                    .onSizeChanged { menuSize = it }
                    .expressivePopupTransform(
                        transition = transition,
                        transformOrigin = TransformOrigin(pivotFractionX, 0f),
                    ),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = shadowElev,
            ) {
                Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                    GlassSlidingMenuList(
                        entries = entries,
                        interactionEnabled = transition.interactionEnabled,
                    )
                }
            }
        }
        return
    }

    val transition = rememberCouiPopupTransition(visible = visible)
    val density = LocalDensity.current

    PlatformPredictiveBackHandler(
        enabled = visible,
        onProgress = { progress, _ ->
            transition.onBackProgress(progress)
        },
        onCancel = { transition.onBackCancel() },
        onBack = onDismiss,
    )

    if (!transition.isMounted) return

    val layoutDirection = LocalLayoutDirection.current
    val safeHorizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val safeStartPx = with(density) { safeHorizontal.calculateStartPadding(layoutDirection).roundToPx() }
    val safeEndPx = with(density) { safeHorizontal.calculateEndPadding(layoutDirection).roundToPx() }
    val statusBarTopPx = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx() }
    val navBottomPx = with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    val gapPx = with(density) { 4.dp.roundToPx() }
    val defaultWidthPx = with(density) { width.roundToPx() }

    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    val menuW = if (menuSize.width > 0) menuSize.width else defaultWidthPx
    val menuH = menuSize.height
    val minX = safeStartPx + marginPx
    val maxX = (rootSize.width - menuW - safeEndPx - marginPx).coerceAtLeast(minX)
    val topMarginPx = statusBarTopPx + marginPx
    val bottomMarginPx = navBottomPx + marginPx
    val maxY = (rootSize.height - menuH - bottomMarginPx).coerceAtLeast(topMarginPx)
    val placedX = (anchorBottomEnd.x.roundToInt() - menuW).coerceIn(minX, maxX)
    val placedY = (anchorBottomEnd.y.roundToInt() + gapPx).coerceIn(topMarginPx, maxY)

    val pivotFractionX = if (menuW > 0) {
        ((anchorBottomEnd.x - placedX) / menuW.toFloat()).coerceIn(0f, 1f)
    } else {
        0.92f
    }
    val gravityPath = remember(anchorBottomEnd, placedX, placedY, menuW, menuH) {
        if (menuH <= 0) {
            CouiBezierGravityPath.Zero
        } else {
            val menuCenter = Offset(placedX + menuW * 0.5f, placedY + menuH * 0.5f)
            buildCouiGravityPath(anchorBottomEnd - menuCenter)
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(22.dp)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
    val effectiveAlpha = transition.effectiveAlpha

    val animationScope = rememberCoroutineScope()
    val useGlass = backdrop != null && !LocalReducedBlur.current
    val menuHighlight = remember(animationScope, isDark) {
        LiquidInteractiveHighlight(
            animationScope = animationScope,
            ambientAlpha = 0f,
            maxHighlightAlpha = if (isDark) 0.10f else 0.04f,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it },
    ) {
        if (!transition.passTouches) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }

        val menuLayerTransform = buildLiquidMenuLayerTransform(
            highlight = menuHighlight,
            transition = transition,
            gravityPath = gravityPath,
            restTransformOrigin = TransformOrigin(pivotFractionX, 0f),
            dragEnabled = true,
            animateContainerOnBack = true,
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(placedX, placedY) }
                .width(width)
                .onSizeChanged { menuSize = it }
                .then(if (transition.interactionEnabled) menuHighlight.gestureModifier else Modifier)
                .then(if (!useGlass) Modifier.graphicsLayer(menuLayerTransform) else Modifier)
                .liquidGlassSurface(
                    backdrop = backdrop,
                    shape = shape,
                    blurRadius = SaltGlassDefaults.RegularBlurRadius,
                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                    chromaticAberration = false,
                    surfaceAlpha = effectiveAlpha,
                    layerTransform = menuLayerTransform,
                )
                .clip(shape)
                .then(menuHighlight.modifier)
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            Box(modifier = if (!useGlass) Modifier.alpha(effectiveAlpha) else Modifier) {
                GlassSlidingMenuList(
                    entries = entries,
                    dividerColor = dividerColor,
                    interactionEnabled = transition.interactionEnabled,
                )
            }
        }
    }
}

/**
 * Standard menu row for [LiquidGlassAnchoredMenu] with optional destructive error
 * styling or trailing checkmark icon, designed to sit cleanly over the COUI hover mask.
 */
@Composable
fun GlassMenuActionRow(
    icon: ImageVector?,
    label: String,
    isHovered: Boolean,
    isDestructive: Boolean = false,
    trailingIcon: ImageVector? = null,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val accentColor = when {
        isDestructive -> MaterialTheme.colorScheme.error
        isExpressive -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val textColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isHovered) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
