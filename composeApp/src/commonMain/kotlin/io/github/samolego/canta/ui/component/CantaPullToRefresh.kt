// Copyright 2025, compose-miuix-ui contributors (Apache-2.0)
// Adapted for CantaNeo dual-style stretching-capsule pull-to-refresh matching c001apk / MiuiX.

package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sin

internal sealed interface CantaRefreshState {
    data object Idle : CantaRefreshState
    data object Pulling : CantaRefreshState
    data object ThresholdReached : CantaRefreshState
    data object Refreshing : CantaRefreshState
    data object RefreshComplete : CantaRefreshState
}

internal val LocalCantaPullToRefreshState = staticCompositionLocalOf<CantaPullToRefreshState?> { null }

@Stable
class CantaPullToRefreshState internal constructor(
    internal val coroutineScope: CoroutineScope,
) {
    internal var maxDragDistancePx: Float = 0f
    internal var fullDragRangePx: Float = 0f
    internal var refreshThresholdOffset: Float = 0f
    internal var triggerProgressOffset: Float = 0f

    internal val effectiveThresholdOffset: Float
        get() = max(refreshThresholdOffset, triggerProgressOffset)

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
        get() = if (refreshThresholdOffset > 0f) {
            (dragOffset / refreshThresholdOffset).coerceIn(0f, 1f)
        } else {
            0f
        }

    internal fun canPullDown(availableY: Float, source: NestedScrollSource): Boolean =
        availableY > 0f &&
            source == NestedScrollSource.UserInput &&
            isGestureActive &&
            internalRefreshState != CantaRefreshState.Refreshing &&
            internalRefreshState != CantaRefreshState.RefreshComplete

    internal fun applyDrag(availableY: Float) {
        if (maxDragDistancePx <= 0f) return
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
        if (dragOffset <= 0f || maxDragDistancePx <= 0f || availableY >= 0f) return 0f
        val consumed = if (currentTouch <= -availableY) -currentTouch else availableY
        currentTouch = (currentTouch + consumed).coerceAtLeast(0f)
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

    internal suspend fun animateToSpring(targetValue: Float, initialVelocity: Float = 0f) {
        animationJob?.cancel()
        val job = coroutineScope.launch {
            springEngine.runSettleAnimation(
                startValue = dragOffset,
                targetValue = targetValue,
                initialVelocity = initialVelocity,
                onFrame = { pos ->
                    dragOffset = pos.coerceAtLeast(0f)
                    currentTouch = CantaSpringMath.obtainTouchDistance(dragOffset, maxDragDistancePx)
                },
                onSettle = {
                    dragOffset = targetValue
                    currentTouch = CantaSpringMath.obtainTouchDistance(targetValue, maxDragDistancePx)
                },
            )
        }
        animationJob = job
        try {
            job.join()
        } finally {
            if (animationJob === job) animationJob = null
        }
    }

    private suspend fun startManualRefreshCompleteAnimation() {
        val anim = Animatable(0f)
        anim.animateTo(1f, tween(durationMillis = 180, easing = LinearEasing)) {
            refreshCompleteAnimProgress = value
        }
        delay(80L)
        animateToSpring(0f)
        refreshCompleteAnimProgress = 0f
        if (!isTouching) resetToIdle()
    }

    internal suspend fun startRefreshing(onRefresh: () -> Unit, isRefreshingNow: () -> Boolean) {
        if (isRefreshing) return
        isRefreshing = true
        try {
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
    val minHeaderPx = with(density) { 54.dp.toPx() }
    val minTriggerPx = with(density) { 74.dp.toPx() }

    state.maxDragDistancePx = windowHeightPx.coerceAtLeast(minHeaderPx * 4f)
    state.fullDragRangePx = CantaSpringMath.obtainDampingDistance(1f, state.maxDragDistancePx)
    state.refreshThresholdOffset = max(state.maxDragDistancePx * (1f / 6f) * (1f / 4f), minHeaderPx)
    state.triggerProgressOffset = max(minTriggerPx, max(state.refreshThresholdOffset, state.fullDragRangePx * refreshThreshold.coerceIn(0f, 1f) * 0.45f))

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
 * Dual-style stretching-capsule pull-to-refresh matching `c001apk` / MiuiX (Video 1).
 * Uses draw-phase content translation so child pointer hit-testing remains rock-steady
 * while pulling, and pauses its rotation loop completely when idle.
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
    val overScrollState = LocalCantaOverScrollState.current
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val currentIsRefreshing by rememberUpdatedState(isRefreshing)
    val currentOnDragOffsetChanged by rememberUpdatedState(onDragOffsetChanged)
    val isRefreshingNow: () -> Boolean = remember { { currentIsRefreshing } }

    LaunchedEffect(state) {
        snapshotFlow { state.dragOffset }.collect { offset ->
            currentOnDragOffsetChanged?.invoke(offset)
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
                if (state.refreshState == CantaRefreshState.Refreshing ||
                    state.refreshState == CantaRefreshState.RefreshComplete
                ) {
                    return available
                }
                if (source == NestedScrollSource.UserInput && state.dragOffset > 0f && available.y < 0f) {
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
                if (overScrollState.isOverScrollActive) return Offset.Zero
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
                        if (!active && (
                                state.refreshState == CantaRefreshState.Pulling ||
                                    state.refreshState == CantaRefreshState.ThresholdReached
                                )
                        ) {
                            scope.launch {
                                state.handlePointerRelease(currentOnRefresh, isRefreshingNow)
                            }
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalCantaPullToRefreshState provides state) {
        Box(
            modifier = modifier
                .nestedScroll(nestedScrollConnection)
                .then(pointerModifier),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val dy = round(state.dragOffset)
                        if (dy > 0.5f) {
                            translate(top = dy) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            drawContent()
                        }
                    },
            ) {
                content()
            }

            if (state.refreshState != CantaRefreshState.Idle || state.dragOffset > 0.5f) {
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
                CantaRefreshState.Pulling -> if (state.visualProgress > 0.48f) pullingText else ""
                CantaRefreshState.ThresholdReached -> releaseText
                CantaRefreshState.Refreshing -> refreshingText
                CantaRefreshState.RefreshComplete -> completeText
            }
        }
    }
    val textAlpha by remember(state) {
        derivedStateOf {
            when (state.refreshState) {
                CantaRefreshState.Idle -> 0f
                CantaRefreshState.Pulling -> ((state.visualProgress - 0.48f) * 2f).coerceIn(0f, 1f)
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
    val indicatorColor = when (state.refreshState) {
        CantaRefreshState.ThresholdReached,
        CantaRefreshState.Refreshing,
        CantaRefreshState.RefreshComplete,
        -> accentColor
        else -> neutralColor
    }
    val showM3ePill = isExpressive && (
        state.refreshState == CantaRefreshState.ThresholdReached ||
            state.refreshState == CantaRefreshState.Refreshing ||
            state.refreshState == CantaRefreshState.RefreshComplete
        )
    val labelColor = if (showM3ePill) MaterialTheme.colorScheme.onSecondaryContainer else indicatorColor

    val circleSize = 20.dp
    val extraStretchDp = with(LocalDensity.current) {
        (state.dragOffset - state.refreshThresholdOffset).coerceAtLeast(0f).toDp()
    }
    val rotationState: State<Float>? = if (state.refreshState == CantaRefreshState.Refreshing) {
        rememberRefreshRotation()
    } else {
        null
    }

    Box(
        modifier = modifier
            .padding(top = 8.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (showM3ePill) {
                        Modifier
                            .background(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.80f * textAlpha.coerceAtLeast(0.6f)),
                                shape = RoundedCornerShape(22.dp),
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    } else {
                        Modifier
                    },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Box(
                modifier = Modifier
                    .height(circleSize + extraStretchDp.coerceAtMost(92.dp))
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Canvas(
                    modifier = Modifier
                        .size(width = circleSize, height = circleSize + extraStretchDp.coerceAtMost(92.dp)),
                ) {
                    val strokePx = circleSize.toPx() / 10f
                    val radiusPx = max(circleSize.toPx() / 2f - strokePx, circleSize.toPx() / 3.4f)
                    val topCenter = Offset(size.width / 2f, radiusPx + strokePx)

                    when (state.refreshState) {
                        CantaRefreshState.Idle -> return@Canvas
                        CantaRefreshState.Pulling -> {
                            if (state.dragOffset > state.refreshThresholdOffset) {
                                drawThresholdCapsule(
                                    topCenter = topCenter,
                                    radius = radiusPx,
                                    strokeWidth = strokePx,
                                    color = indicatorColor,
                                    stretchPx = (state.dragOffset - state.refreshThresholdOffset).coerceIn(0f, size.height - radiusPx * 2f - strokePx * 2f),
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
                                stretchPx = (state.dragOffset - state.refreshThresholdOffset).coerceIn(0f, size.height - radiusPx * 2f - strokePx * 2f),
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
            if (refreshText.isNotEmpty()) {
                Text(
                    text = refreshText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .graphicsLayer { alpha = textAlpha },
                )
            }
        }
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
