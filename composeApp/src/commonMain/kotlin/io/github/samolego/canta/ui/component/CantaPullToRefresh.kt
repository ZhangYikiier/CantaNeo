// Copyright 2025, compose-miuix-ui contributors (Apache-2.0)
// Adapted for CantaNeo dual-style stretching-capsule pull-to-refresh matching MiuiX.

package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.constrain
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastAny
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.pull_refresh_complete
import io.github.samolego.canta.generated.resources.pull_refresh_pulling
import io.github.samolego.canta.generated.resources.pull_refresh_refreshing
import io.github.samolego.canta.generated.resources.pull_refresh_release
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin

private const val MAX_DRAW_RATIO = 1f / 6f
private const val THRESHOLD_RATIO = 1f / 4f
private val CIRCLE_SIZE: Dp = 20.dp
private val HEADER_BASE_HEIGHT: Dp = CIRCLE_SIZE + 36.dp

internal sealed interface CantaRefreshState {
    data object Idle : CantaRefreshState
    data object Pulling : CantaRefreshState
    data object ThresholdReached : CantaRefreshState
    data object Refreshing : CantaRefreshState
    data object RefreshComplete : CantaRefreshState
}

internal val LocalCantaPullToRefreshState = staticCompositionLocalOf<CantaPullToRefreshState?> { null }

private fun computeHeaderHeightPx(
    state: CantaPullToRefreshState,
    headerBaseHeightPx: Float,
): Float {
    if (state.refreshState == CantaRefreshState.Idle && state.dragOffset <= 0.5f) {
        return 0f
    }
    val stretchExtraPx = state.dragOffset - state.refreshThresholdOffset
    return if (stretchExtraPx <= 0f) {
        headerBaseHeightPx * state.visualProgress
    } else {
        headerBaseHeightPx + stretchExtraPx
    }
}

@Stable
class CantaPullToRefreshState internal constructor(
    internal val coroutineScope: CoroutineScope,
) {
    internal var maxDragDistancePx: Float = 0f
    internal var fullDragRangePx: Float = 0f
    internal var refreshThresholdOffset: Float = 0f
    internal var triggerProgressOffset: Float = 0f

    internal var isTouching by mutableStateOf(false)
    internal var isGestureActive by mutableStateOf(false)
    internal var isRefreshing by mutableStateOf(false)
    internal var isRebounding by mutableStateOf(false)
    private var isProcessingRelease by mutableStateOf(false)

    internal var currentTouch by mutableFloatStateOf(0f)
    internal var dragOffset by mutableFloatStateOf(0f)
    internal var refreshCompleteAnimProgress by mutableFloatStateOf(0f)
    internal var internalRefreshState by mutableStateOf<CantaRefreshState>(CantaRefreshState.Idle)
    internal var animationJob: Job? = null

    private val springEngine = CantaSpringEngine()

    internal val refreshState: CantaRefreshState
        get() = internalRefreshState

    val visualProgress: Float
        get() {
            val scaleEndOffset = min(refreshThresholdOffset, triggerProgressOffset)
            return when {
                scaleEndOffset > 0f -> (dragOffset / scaleEndOffset).coerceIn(0f, 1f)
                dragOffset > 0f -> 1f
                else -> 0f
            }
        }

    internal fun canPullDown(availableY: Float, source: NestedScrollSource): Boolean =
        availableY > 0f &&
            source == NestedScrollSource.UserInput &&
            isGestureActive &&
            internalRefreshState != CantaRefreshState.Refreshing &&
            internalRefreshState != CantaRefreshState.RefreshComplete

    internal fun applyDrag(availableY: Float) {
        if (maxDragDistancePx <= 0f || availableY == 0f) return
        val nextTouch = (currentTouch + availableY).coerceIn(0f, maxDragDistancePx)
        currentTouch = nextTouch
        val normalized = (nextTouch / maxDragDistancePx).coerceIn(0f, 1f)
        dragOffset = CantaSpringMath.obtainDampingDistance(normalized, maxDragDistancePx)
        internalRefreshState = when {
            dragOffset <= 0.5f -> CantaRefreshState.Idle
            dragOffset >= triggerProgressOffset -> CantaRefreshState.ThresholdReached
            else -> CantaRefreshState.Pulling
        }
    }

    internal fun unwindDrag(availableY: Float): Float {
        if ((dragOffset <= 0f && currentTouch <= 0f) || maxDragDistancePx <= 0f || availableY >= 0f) return 0f
        val consumed = if (currentTouch <= -availableY) -currentTouch else availableY
        currentTouch = (currentTouch + consumed).coerceAtLeast(0f)
        if (currentTouch <= 0.5f) {
            resetToIdle()
            return consumed
        }
        val normalized = (currentTouch / maxDragDistancePx).coerceIn(0f, 1f)
        dragOffset = CantaSpringMath.obtainDampingDistance(normalized, maxDragDistancePx)
        internalRefreshState = when {
            dragOffset <= 0.5f -> CantaRefreshState.Idle
            dragOffset >= triggerProgressOffset -> CantaRefreshState.ThresholdReached
            else -> CantaRefreshState.Pulling
        }
        return consumed
    }

    internal fun resetToIdle() {
        dragOffset = 0f
        currentTouch = 0f
        refreshCompleteAnimProgress = 0f
        internalRefreshState = CantaRefreshState.Idle
    }

    /**
     * Drives `dragOffset` using MiuiX `SpringEngine` directly inside the caller's
     * coroutine context so cancelling `animationJob` halts the spring immediately.
     */
    internal suspend fun animateToSpring(targetValue: Float, initialVelocity: Float = 0f) {
        animationJob?.cancel()
        springEngine.start(
            startValue = dragOffset,
            targetValue = targetValue,
            initialVel = initialVelocity,
        )
        val currentJob = currentCoroutineContext()[Job]
        animationJob = currentJob

        var lastFrameTimeNanos = -1L
        var isFinished = false

        try {
            while (currentCoroutineContext().isActive) {
                isFinished = withFrameNanos { frameTimeNanos ->
                    if (lastFrameTimeNanos == -1L) {
                        lastFrameTimeNanos = frameTimeNanos
                        return@withFrameNanos false
                    }
                    val dt = (frameTimeNanos - lastFrameTimeNanos) / 1_000_000_000f
                    lastFrameTimeNanos = frameTimeNanos

                    val finished = springEngine.step(dt)
                    val newOffset = springEngine.currentPos.toFloat().coerceAtLeast(0f)
                    dragOffset = newOffset
                    currentTouch = CantaSpringMath.obtainTouchDistance(newOffset, maxDragDistancePx)
                    finished
                }
                if (isFinished) break
            }
        } finally {
            if (animationJob === currentJob) animationJob = null
            if (isFinished) {
                dragOffset = targetValue
                currentTouch = CantaSpringMath.obtainTouchDistance(targetValue, maxDragDistancePx)
            }
        }
    }

    private suspend fun startManualRefreshCompleteAnimation() {
        val initialProgress = if (refreshThresholdOffset > 0f) {
            1f - (dragOffset / refreshThresholdOffset).coerceIn(0f, 1f)
        } else {
            1f
        }
        refreshCompleteAnimProgress = initialProgress
        val animatedValue = Animatable(initialProgress)
        animatedValue.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 200, easing = CubicBezierEasing(0f, 0f, 0f, 0.37f)),
        ) {
            refreshCompleteAnimProgress = value
            dragOffset = refreshThresholdOffset * (1f - value)
            currentTouch = CantaSpringMath.obtainTouchDistance(dragOffset, maxDragDistancePx)
        }
        resetToIdle()
    }

    internal suspend fun startRefreshing(onRefresh: () -> Unit, isRefreshingNow: () -> Boolean) {
        if (isRefreshing) return
        isRefreshing = true
        try {
            // Spring back to the resting ring first; users can still touch and drag up to cancel.
            animateToSpring(refreshThresholdOffset)
        } finally {
            if (!isTouching) {
                internalRefreshState = CantaRefreshState.Refreshing
                if (!isRefreshingNow()) onRefresh()
            } else {
                isRefreshing = false
            }
        }
    }

    internal suspend fun showRefreshing(isRefreshingNow: () -> Boolean) {
        if (isRefreshing || internalRefreshState != CantaRefreshState.Idle || !isRefreshingNow()) return
        isRefreshing = true
        internalRefreshState = CantaRefreshState.Refreshing
        animateToSpring(refreshThresholdOffset)
        while (internalRefreshState == CantaRefreshState.Refreshing && dragOffset != refreshThresholdOffset) {
            animateToSpring(refreshThresholdOffset)
        }
    }

    internal suspend fun finishRefreshing(isRefreshingNow: () -> Boolean) {
        if (!isRefreshing || isRefreshingNow()) return
        animationJob?.cancel()
        isRefreshing = false
        internalRefreshState = CantaRefreshState.RefreshComplete
        startManualRefreshCompleteAnimation()
    }

    internal suspend fun handlePointerRelease(onRefresh: () -> Unit, isRefreshingNow: () -> Boolean) {
        if (isProcessingRelease || isRefreshing || isRebounding) return
        isTouching = false
        isProcessingRelease = true
        try {
            if (dragOffset > 0f && dragOffset >= triggerProgressOffset) {
                startRefreshing(onRefresh, isRefreshingNow)
            } else {
                try {
                    isRebounding = true
                    animateToSpring(0f)
                } finally {
                    isRebounding = false
                    if (!isTouching) resetToIdle()
                }
            }
        } finally {
            isProcessingRelease = false
        }
    }
}

@Composable
fun rememberCantaPullToRefreshState(
    refreshThreshold: Float = 0.25f,
): CantaPullToRefreshState {
    val scope = rememberCoroutineScope()
    val state = remember { CantaPullToRefreshState(scope) }
    val density = LocalDensity.current
    val windowHeightPx = LocalWindowInfo.current.containerSize.height.toFloat()
    val minHeaderPx = with(density) { 28.dp.toPx() }

    state.maxDragDistancePx = windowHeightPx.coerceAtLeast(minHeaderPx * 8f)
    state.fullDragRangePx = CantaSpringMath.obtainDampingDistance(1f, state.maxDragDistancePx)
    state.refreshThresholdOffset = max(state.maxDragDistancePx * MAX_DRAW_RATIO * THRESHOLD_RATIO, minHeaderPx)
    state.triggerProgressOffset = max(
        state.fullDragRangePx * refreshThreshold.coerceIn(0f, 1f),
        state.refreshThresholdOffset * 1.85f,
    )

    SideEffect {
        val target = state.refreshThresholdOffset
        if (state.refreshState == CantaRefreshState.Refreshing &&
            state.animationJob == null &&
            state.dragOffset != target
        ) {
            state.dragOffset = target
            state.currentTouch = CantaSpringMath.obtainTouchDistance(target, state.maxDragDistancePx)
        }
    }
    return state
}

/**
 * Dual-style stretching-capsule pull-to-refresh matching MiuiX.
 * Uses draw-phase content translation tightly locked to the header height so there is
 * zero gap between the refresh label and the first card, allows dragging back up to cancel
 * before/during the spring settle, and pauses its rotation animation when idle.
 */
@Composable
fun CantaPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    state: CantaPullToRefreshState = rememberCantaPullToRefreshState(),
    indicatorTopPadding: Dp = 0.dp,
    indicatorStartPadding: Dp = 0.dp,
    indicatorEndPadding: Dp = 0.dp,
    onDragOffsetChanged: ((Float) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val overScrollState = remember { CantaOverScrollState() }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val density = LocalDensity.current
    val headerBaseHeightPx = with(density) { HEADER_BASE_HEIGHT.toPx() }
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val currentIsRefreshing by rememberUpdatedState(isRefreshing)
    val currentOnDragOffsetChanged by rememberUpdatedState(onDragOffsetChanged)
    val isRefreshingNow: () -> Boolean = remember { { currentIsRefreshing } }

    LaunchedEffect(state, headerBaseHeightPx, isExpressive) {
        if (isExpressive) {
            currentOnDragOffsetChanged?.invoke(0f)
        } else {
            snapshotFlow { computeHeaderHeightPx(state, headerBaseHeightPx) }.collect { heightPx ->
                currentOnDragOffsetChanged?.invoke(heightPx)
            }
        }
    }

    LaunchedEffect(isRefreshing, state.refreshState) {
        if (!isRefreshing && state.refreshState == CantaRefreshState.Refreshing) {
            scope.launch { state.finishRefreshing(isRefreshingNow) }
        } else if (isRefreshing && state.refreshState == CantaRefreshState.Idle) {
            scope.launch { state.showRefreshing(isRefreshingNow) }
        }
    }

    val nestedScrollConnection = remember(state, overScrollState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (overScrollState.isOverScrollActive && state.refreshState == CantaRefreshState.Idle) {
                    return Offset.Zero
                }
                if (state.refreshState == CantaRefreshState.Refreshing ||
                    state.refreshState == CantaRefreshState.RefreshComplete
                ) {
                    return available
                }
                if (source == NestedScrollSource.UserInput &&
                    state.isGestureActive &&
                    available.y < 0f &&
                    (state.dragOffset > 0f || state.currentTouch > 0f)
                ) {
                    // Mark touching BEFORE cancelling the spring so startRefreshing's finally block
                    // recognizes the catch and does not fire onRefresh().
                    state.isTouching = true
                    state.animationJob?.cancel()
                    val consumedY = state.unwindDrag(available.y)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (state.refreshState == CantaRefreshState.Refreshing ||
                    state.refreshState == CantaRefreshState.RefreshComplete
                ) {
                    return available
                }
                if (overScrollState.isOverScrollActive && state.refreshState == CantaRefreshState.Idle) {
                    return Offset.Zero
                }
                if (state.canPullDown(available.y, source)) {
                    state.isTouching = true
                    state.animationJob?.cancel()
                    state.applyDrag(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                return if (state.refreshState != CantaRefreshState.Idle) available else Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (state.refreshState != CantaRefreshState.Idle) {
                    if (state.refreshState != CantaRefreshState.Refreshing &&
                        state.refreshState != CantaRefreshState.RefreshComplete &&
                        !state.isRefreshing &&
                        !state.isRebounding &&
                        state.dragOffset > 0f &&
                        state.dragOffset < state.triggerProgressOffset
                    ) {
                        try {
                            state.isRebounding = true
                            state.animateToSpring(0f)
                        } finally {
                            state.isRebounding = false
                            if (!state.isTouching) state.resetToIdle()
                        }
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val pointerModifier = remember(state) {
        state.isGestureActive = false
        Modifier.pointerInput(state) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val active = when (event.type) {
                        PointerEventType.PanStart, PointerEventType.PanMove -> true
                        PointerEventType.PanEnd -> false
                        PointerEventType.Scroll -> state.isGestureActive
                        else -> event.changes.fastAny { it.pressed && it.type != PointerType.Mouse }
                    }
                    if (state.isGestureActive != active) {
                        state.isGestureActive = active
                        if (!active) {
                            if (state.refreshState == CantaRefreshState.Pulling ||
                                state.refreshState == CantaRefreshState.ThresholdReached
                            ) {
                                scope.launch {
                                    state.handlePointerRelease(currentOnRefresh, isRefreshingNow)
                                }
                            } else {
                                // Clear stale touch flag after a fast upward cancel straight into list scrolling.
                                state.isTouching = false
                            }
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalCantaOverScrollState provides overScrollState,
        LocalCantaPullToRefreshState provides state,
    ) {
        Box(
            modifier = modifier
                .nestedScroll(nestedScrollConnection)
                .then(pointerModifier),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isExpressive) {
                            Modifier
                        } else {
                            Modifier.drawWithContent {
                                val dy = round(computeHeaderHeightPx(state, headerBaseHeightPx))
                                if (dy > 0.5f) {
                                    translate(top = dy) {
                                        this@drawWithContent.drawContent()
                                    }
                                } else {
                                    drawContent()
                                }
                            }
                        },
                    ),
            ) {
                content()
            }

            if (state.refreshState != CantaRefreshState.Idle) {
                if (isExpressive) {
                    ExpressivePullToRefreshIndicator(
                        state = state,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                top = indicatorTopPadding,
                                start = indicatorStartPadding,
                                end = indicatorEndPadding,
                            ),
                    )
                } else {
                    CantaRefreshHeader(
                        state = state,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(
                                top = indicatorTopPadding,
                                start = indicatorStartPadding,
                                end = indicatorEndPadding,
                            ),
                    )
                }
            }
        }
    }
}

private const val M3E_SHAPE_COUNT = 7
private const val M3E_POLYGON_SAMPLES = 96
private val ExpressiveMorphEasing = CubicBezierEasing(0.38f, 1.18f, 0.22f, 1.0f)

/** Normalized polar radius for the 7 Material 3 Expressive morphing loading-indicator shapes. */
private fun sampleM3eShapeRadius(shapeIndex: Int, theta: Double): Float = when (shapeIndex % M3E_SHAPE_COUNT) {
    0 -> (0.86 + 0.14 * cos(10.0 * theta)).toFloat()          // SoftBurst (10-lobed)
    1 -> (0.89 + 0.11 * cos(8.0 * theta)).toFloat()           // Cookie8
    2 -> (0.88 + 0.10 * cos(5.0 * theta)).toFloat()           // SoftPentagon
    3 -> (0.82 + 0.16 * cos(2.0 * theta)).toFloat()           // SoftOval / Pill
    4 -> (0.88 + 0.12 * cos(12.0 * theta)).toFloat()          // Sunny (12-lobed)
    5 -> (0.86 + 0.13 * cos(4.0 * theta)).toFloat()           // Cookie4
    else -> (0.91 + 0.08 * cos(4.0 * (theta + PI / 4.0))).toFloat() // SoftSquircle
}

/**
 * Material 3 Expressive contained morphing-polygon pull-to-refresh indicator
 * (`primaryContainer` floating circle + `onPrimaryContainer` morphing 7-shape polygon).
 */
@Composable
private fun ExpressivePullToRefreshIndicator(
    state: CantaPullToRefreshState,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val indicatorTint = MaterialTheme.colorScheme.onPrimaryContainer
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val density = LocalDensity.current
    val maxDropPx = with(density) { 64.dp.toPx() }
    val restDropPx = with(density) { 14.dp.toPx() }

    LaunchedEffect(state.refreshState) {
        if (state.refreshState == CantaRefreshState.ThresholdReached) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val pullFraction = if (state.triggerProgressOffset > 0f) {
        (state.dragOffset / state.triggerProgressOffset).coerceIn(0f, 1.35f)
    } else {
        0f
    }
    val indicatorScale = when (state.refreshState) {
        CantaRefreshState.Idle -> 0f
        CantaRefreshState.Pulling -> state.visualProgress.coerceIn(0.30f, 1f)
        CantaRefreshState.ThresholdReached -> 1f
        CantaRefreshState.Refreshing -> state.visualProgress.coerceIn(0.35f, 1f)
        CantaRefreshState.RefreshComplete -> (1f - state.refreshCompleteAnimProgress).coerceIn(0f, 1f)
    }
    val indicatorAlpha = when (state.refreshState) {
        CantaRefreshState.Idle -> 0f
        CantaRefreshState.Pulling -> ((state.visualProgress - 0.10f) / 0.90f).coerceIn(0f, 1f)
        CantaRefreshState.ThresholdReached -> 1f
        CantaRefreshState.Refreshing -> ((state.visualProgress - 0.08f) / 0.92f).coerceIn(0f, 1f)
        CantaRefreshState.RefreshComplete -> (1f - state.refreshCompleteAnimProgress).coerceIn(0f, 1f)
    }
    val dropY = when (state.refreshState) {
        CantaRefreshState.Idle -> 0f
        CantaRefreshState.Refreshing -> (state.dragOffset * 0.45f).coerceIn(restDropPx * state.visualProgress, maxDropPx)
        CantaRefreshState.RefreshComplete -> restDropPx * (1f - state.refreshCompleteAnimProgress)
        else -> (state.dragOffset * 0.65f).coerceIn(0f, maxDropPx)
    }

    val morphPhaseState: State<Float>? = if (state.refreshState == CantaRefreshState.Refreshing) {
        val infiniteTransition = rememberInfiniteTransition(label = "m3ePullRefreshMorph")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = M3E_SHAPE_COUNT.toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4550, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "m3ePullRefreshPhase",
        )
    } else {
        null
    }

    val polygonPath = remember { Path() }
    Surface(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                translationY = dropY
                scaleX = indicatorScale
                scaleY = indicatorScale
                alpha = indicatorAlpha
            },
        shape = CircleShape,
        color = containerColor,
        shadowElevation = rememberUnclippedShadowElevation(3.dp, indicatorAlpha),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(32.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxRadius = (size.minDimension / 2f) * 0.90f
                val step = (2.0 * PI) / M3E_POLYGON_SAMPLES
                val isRefreshingNow = state.refreshState == CantaRefreshState.Refreshing && morphPhaseState != null

                val rotationDeg: Float
                polygonPath.reset()
                if (isRefreshingNow) {
                    val phase = morphPhaseState.value
                    val idx = floor(phase).toInt().coerceAtLeast(0) % M3E_SHAPE_COUNT
                    val nextIdx = (idx + 1) % M3E_SHAPE_COUNT
                    val rawFrac = (phase - floor(phase)).coerceIn(0f, 1f)
                    val t = ExpressiveMorphEasing.transform(rawFrac)
                    rotationDeg = phase * (360f / M3E_SHAPE_COUNT) + t * 42f
                    for (i in 0 until M3E_POLYGON_SAMPLES) {
                        val theta = i * step
                        val r0 = sampleM3eShapeRadius(idx, theta)
                        val r1 = sampleM3eShapeRadius(nextIdx, theta)
                        val r = maxRadius * (r0 + (r1 - r0) * t)
                        val x = cx + (r * cos(theta)).toFloat()
                        val y = cy + (r * sin(theta)).toFloat()
                        if (i == 0) polygonPath.moveTo(x, y) else polygonPath.lineTo(x, y)
                    }
                } else {
                    val p = pullFraction.coerceIn(0f, 1f)
                    val amp = if (state.refreshState == CantaRefreshState.RefreshComplete) {
                        0.15f
                    } else {
                        0.04f + 0.11f * p
                    }
                    val base = 1f - amp
                    rotationDeg = pullFraction * 110f
                    for (i in 0 until M3E_POLYGON_SAMPLES) {
                        val theta = i * step
                        val r = maxRadius * (base + amp * cos(10.0 * theta).toFloat())
                        val x = cx + (r * cos(theta)).toFloat()
                        val y = cy + (r * sin(theta)).toFloat()
                        if (i == 0) polygonPath.moveTo(x, y) else polygonPath.lineTo(x, y)
                    }
                }
                polygonPath.close()

                rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
                    drawPath(path = polygonPath, color = indicatorTint)
                }
            }
        }
    }
}

@Composable
private fun CantaRefreshHeader(
    state: CantaPullToRefreshState,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val pullingText = stringResource(Res.string.pull_refresh_pulling)
    val releaseText = stringResource(Res.string.pull_refresh_release)
    val refreshingText = stringResource(Res.string.pull_refresh_refreshing)
    val completeText = stringResource(Res.string.pull_refresh_complete)

    LaunchedEffect(state.refreshState) {
        if (state.refreshState == CantaRefreshState.ThresholdReached) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val refreshText by remember(state, pullingText, releaseText, refreshingText, completeText) {
        derivedStateOf {
            when (state.refreshState) {
                CantaRefreshState.Idle -> ""
                CantaRefreshState.Pulling -> if (state.visualProgress > 0.5f) pullingText else ""
                CantaRefreshState.ThresholdReached -> releaseText
                CantaRefreshState.Refreshing -> refreshingText
                CantaRefreshState.RefreshComplete -> completeText
            }
        }
    }
    val textAlphaState = remember(state) {
        derivedStateOf {
            when (state.refreshState) {
                CantaRefreshState.Idle -> 0f
                CantaRefreshState.Pulling -> {
                    val progress = state.visualProgress
                    if (progress > 0.5f) ((progress - 0.5f) * 2f).coerceIn(0f, 1f) else 0f
                }
                CantaRefreshState.ThresholdReached -> 1f
                CantaRefreshState.Refreshing -> ((state.visualProgress - 0.5f) * 2f).coerceIn(0f, 1f)
                CantaRefreshState.RefreshComplete -> (1f - state.refreshCompleteAnimProgress).coerceIn(0f, 1f)
            }
        }
    }

    val accentColor = when {
        isExpressive -> MaterialTheme.colorScheme.primary
        isDark -> Color(0xFF0A84FF)
        else -> Color(0xFF007AFF)
    }
    val neutralColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.78f else 0.72f)
    val targetIndicatorColor = when (state.refreshState) {
        CantaRefreshState.ThresholdReached,
        CantaRefreshState.Refreshing,
        CantaRefreshState.RefreshComplete,
        -> accentColor
        else -> neutralColor
    }
    val indicatorColor by animateColorAsState(
        targetValue = targetIndicatorColor,
        animationSpec = tween(durationMillis = 160),
        label = "cantaPullRefreshColor",
    )

    val rotationState: State<Float>? = if (state.refreshState == CantaRefreshState.Refreshing) {
        rememberRefreshRotation()
    } else {
        null
    }

    Column(
        modifier = modifier
            .then(CantaRefreshHeaderHeightModifier(state, HEADER_BASE_HEIGHT))
            .clipToBounds()
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            modifier = Modifier
                .then(CantaRefreshIndicatorHeightModifier(state, CIRCLE_SIZE))
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Canvas(
                modifier = Modifier
                    .width(CIRCLE_SIZE)
                    .fillMaxHeight(),
            ) {
                val strokePx = CIRCLE_SIZE.toPx() / 10.5f
                val radiusPx = max(CIRCLE_SIZE.toPx() / 2f - strokePx, CIRCLE_SIZE.toPx() / 3.4f)
                val topCenter = Offset(size.width / 2f, radiusPx + strokePx)
                val extraStretchPx = (state.dragOffset - state.refreshThresholdOffset).coerceAtLeast(0f)
                val maxStretchPx = (size.height - radiusPx * 2f - strokePx * 2f).coerceAtLeast(0f)

                when (state.refreshState) {
                    CantaRefreshState.Idle -> return@Canvas
                    CantaRefreshState.Pulling -> {
                        if (state.dragOffset > state.refreshThresholdOffset) {
                            drawThresholdCapsule(
                                topCenter = topCenter,
                                radius = radiusPx,
                                strokeWidth = strokePx,
                                color = indicatorColor,
                                stretchPx = extraStretchPx.coerceIn(0f, maxStretchPx),
                            )
                        } else {
                            val alpha = ((state.visualProgress - 0.18f) / 0.82f).coerceIn(0f, 1f)
                            drawCircle(
                                color = indicatorColor.copy(alpha = indicatorColor.alpha * alpha),
                                radius = radiusPx,
                                center = topCenter,
                                style = Stroke(strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }
                    CantaRefreshState.ThresholdReached -> {
                        drawThresholdCapsule(
                            topCenter = topCenter,
                            radius = radiusPx,
                            strokeWidth = strokePx,
                            color = indicatorColor,
                            stretchPx = extraStretchPx.coerceIn(0f, maxStretchPx),
                        )
                    }
                    CantaRefreshState.Refreshing -> {
                        val alpha = ((state.visualProgress - 0.2f) / 0.8f).coerceIn(0f, 1f)
                        drawRefreshingOrbit(
                            center = topCenter,
                            radius = radiusPx,
                            strokeWidth = strokePx,
                            color = indicatorColor.copy(alpha = indicatorColor.alpha * alpha),
                            rotation = rotationState?.value ?: 0f,
                        )
                    }
                    CantaRefreshState.RefreshComplete -> {
                        val p = state.refreshCompleteAnimProgress
                        val r = radiusPx * (1f - p * 0.12f)
                        val a = (1f - p - 0.25f).coerceIn(0f, 1f)
                        drawCircle(
                            color = indicatorColor.copy(alpha = indicatorColor.alpha * a),
                            radius = r,
                            center = topCenter,
                            style = Stroke(strokePx, cap = StrokeCap.Round),
                        )
                    }
                }
            }
        }
        Text(
            text = refreshText,
            fontSize = 13.sp,
            fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.SemiBold,
            color = indicatorColor,
            modifier = Modifier
                .padding(top = 6.dp)
                .graphicsLayer { alpha = textAlphaState.value },
        )
    }
}

private data class CantaRefreshHeaderHeightModifier(
    val state: CantaPullToRefreshState,
    val baseHeight: Dp,
) : LayoutModifier {
    private fun targetConstraints(baseHeightPx: Float): Constraints {
        val heightPx = computeHeaderHeightPx(state, baseHeightPx).let(::round).toInt().coerceAtLeast(0)
        return Constraints(minHeight = heightPx, maxHeight = heightPx)
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints.constrain(targetConstraints(baseHeight.toPx())))
        return layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int {
        val tc = targetConstraints(baseHeight.toPx())
        return if (tc.hasFixedHeight) tc.maxHeight else tc.constrainHeight(measurable.minIntrinsicHeight(width))
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int {
        val tc = targetConstraints(baseHeight.toPx())
        return if (tc.hasFixedHeight) tc.maxHeight else tc.constrainHeight(measurable.maxIntrinsicHeight(width))
    }
}

private data class CantaRefreshIndicatorHeightModifier(
    val state: CantaPullToRefreshState,
    val circleSize: Dp,
) : LayoutModifier {
    private fun targetConstraints(circleSizePx: Float): Constraints {
        val heightPx = if (state.refreshState == CantaRefreshState.Idle) {
            0
        } else {
            val stretchExtraPx = state.dragOffset - state.refreshThresholdOffset
            val raw = if (stretchExtraPx <= 0f) {
                circleSizePx * state.visualProgress
            } else {
                circleSizePx + stretchExtraPx
            }
            round(raw).toInt().coerceAtLeast(0)
        }
        return Constraints(minHeight = heightPx, maxHeight = heightPx)
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints.constrain(targetConstraints(circleSize.toPx())))
        return layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int {
        val tc = targetConstraints(circleSize.toPx())
        return if (tc.hasFixedHeight) tc.maxHeight else tc.constrainHeight(measurable.minIntrinsicHeight(width))
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int {
        val tc = targetConstraints(circleSize.toPx())
        return if (tc.hasFixedHeight) tc.maxHeight else tc.constrainHeight(measurable.maxIntrinsicHeight(width))
    }
}

@Composable
private fun rememberRefreshRotation(): State<Float> {
    val infiniteTransition = rememberInfiniteTransition(label = "cantaPullRefreshOrbit")
    return infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "cantaPullRefreshAngle",
    )
}

private fun DrawScope.drawThresholdCapsule(
    topCenter: Offset,
    radius: Float,
    strokeWidth: Float,
    color: Color,
    stretchPx: Float,
) {
    val topY = topCenter.y
    val bottomY = topY + stretchPx.coerceAtLeast(0f)
    drawArc(
        color = color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(topCenter.x - radius, topY - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
    drawArc(
        color = color,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(topCenter.x - radius, bottomY - radius),
        size = Size(radius * 2f, radius * 2f),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
    )
    if (stretchPx > 0.5f) {
        drawLine(
            color = color,
            start = Offset(topCenter.x - radius, topY),
            end = Offset(topCenter.x - radius, bottomY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(topCenter.x + radius, topY),
            end = Offset(topCenter.x + radius, bottomY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawRefreshingOrbit(
    center: Offset,
    radius: Float,
    strokeWidth: Float,
    color: Color,
    rotation: Float,
) {
    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = Stroke(strokeWidth, cap = StrokeCap.Round),
    )
    val orbitRadius = (radius - 2.1f * strokeWidth).coerceAtLeast(strokeWidth)
    val angle = rotation * PI / 180.0
    val dotCenter = center + Offset(
        x = (orbitRadius * cos(angle)).toFloat(),
        y = (orbitRadius * sin(angle)).toFloat(),
    )
    drawCircle(color = color, radius = strokeWidth * 1.05f, center = dotCenter)
}
