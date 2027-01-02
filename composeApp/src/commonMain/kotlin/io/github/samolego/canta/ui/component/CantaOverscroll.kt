// Copyright 2025, compose-miuix-ui contributors (Apache-2.0)
// Adapted for CantaNeo zero-jitter draw-phase vertical rubber-band overscroll.

package io.github.samolego.canta.ui.component

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScrollModifierNode
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign

/** Cubic rubber-band damping and exact closed-form inverse shared by overscroll and pull-to-refresh. */
internal object CantaSpringMath {
    const val MAX_FRAME_DELTA_SECONDS = 0.016f
    const val MIN_FRAME_DELTA_SECONDS = 0.001f
    const val HIGH_VELOCITY_THRESHOLD = 5000.0
    const val CRITICAL_DAMPING_RATIO = 1.0f
    const val STANDARD_SPRING_PERIOD = 0.4f
    const val SLOWER_SPRING_PERIOD_FOR_HIGH_VELOCITY = 0.55f

    /** Damping formula: `x - x^2 + x^3 / 3`. */
    fun obtainDampingDistance(normalizedInput: Float, range: Float): Float {
        if (range <= 0f) return 0f
        val x = max(0.0f, min(normalizedInput, 1.0f)).toDouble()
        val dampedFactor = x - x.pow(2.0) + (x.pow(3.0) / 3.0)
        return (dampedFactor * range).toFloat()
    }

    /** Exact inverse: `range - range^(2/3) * sign(range - 3|y|) * |range - 3|y||^(1/3)`. */
    fun obtainTouchDistance(currentPixelOffset: Float, range: Float): Float {
        if (range <= 0f) return 0f
        var absPixelOffset = abs(currentPixelOffset)
        val absMaxOffset = abs(obtainDampingDistance(1.0f, range))
        if (absPixelOffset <= 0f) return 0f
        if (absPixelOffset >= absMaxOffset) {
            absPixelOffset = absMaxOffset
        }
        val base = range - (3.0 * absPixelOffset)
        val part2 = range.toDouble().pow(2.0 / 3.0) * sign(base) * abs(base).pow(1.0 / 3.0)
        return (range - part2).toFloat()
    }
}

private class CantaSpringOperator(dampingRatio: Float, naturalPeriod: Float) {
    private val dampingCoefficient: Double
    private val stiffnessOverMass: Double

    init {
        val angularFrequency = (2.0 * PI) / naturalPeriod
        stiffnessOverMass = angularFrequency * angularFrequency
        dampingCoefficient = 2.0 * dampingRatio * angularFrequency
    }

    fun updateVelocity(
        currentVelocity: Double,
        deltaTime: Float,
        currentPosition: Double,
        targetPosition: Double,
    ): Double {
        val velocityDecayFactor = 1.0 - dampingCoefficient * deltaTime
        val velocityIncreaseFromSpring = stiffnessOverMass * (targetPosition - currentPosition) * deltaTime
        return currentVelocity * velocityDecayFactor + velocityIncreaseFromSpring
    }
}

/** Critically damped Euler spring engine matching MiuiX `SpringEngine`. */
internal class CantaSpringEngine {
    private var springOperator: CantaSpringOperator? = null
    var velocity: Double = 0.0
    var currentPos: Double = 0.0
    private var targetPos: Double = 0.0
    private var initialPos: Double = 0.0
    private var initialVelocity: Double = 0.0

    private fun isAtEquilibrium(): Boolean {
        if (initialPos < targetPos && currentPos > targetPos) return true
        if (initialPos <= targetPos || currentPos >= targetPos) {
            return (initialPos == targetPos && sign(initialVelocity) != sign(currentPos)) ||
                abs(currentPos - targetPos) < 1.0
        }
        return true
    }

    fun start(startValue: Float, targetValue: Float, initialVel: Float) {
        currentPos = startValue.toDouble()
        initialPos = startValue.toDouble()
        targetPos = targetValue.toDouble()
        velocity = initialVel.toDouble()
        initialVelocity = initialVel.toDouble()
        springOperator = CantaSpringOperator(
            CantaSpringMath.CRITICAL_DAMPING_RATIO,
            if (abs(initialVel) > CantaSpringMath.HIGH_VELOCITY_THRESHOLD) {
                CantaSpringMath.SLOWER_SPRING_PERIOD_FOR_HIGH_VELOCITY
            } else {
                CantaSpringMath.STANDARD_SPRING_PERIOD
            },
        )
    }

    fun step(deltaTime: Float): Boolean {
        val operator = springOperator ?: return false
        val dt = deltaTime.coerceIn(
            CantaSpringMath.MIN_FRAME_DELTA_SECONDS,
            CantaSpringMath.MAX_FRAME_DELTA_SECONDS,
        )
        velocity = operator.updateVelocity(velocity, dt, currentPos, targetPos)
        currentPos += dt * velocity
        if (isAtEquilibrium()) {
            currentPos = targetPos
            velocity = 0.0
            return true
        }
        return false
    }
}

internal suspend fun CantaSpringEngine.runSettleAnimation(
    startValue: Float,
    targetValue: Float = 0f,
    initialVelocity: Float,
    onFrame: (currentPos: Float) -> Unit,
    onSettle: () -> Unit,
) {
    start(startValue = startValue, targetValue = targetValue, initialVel = initialVelocity)
    var lastFrameTimeNanos = -1L
    var isFinished = false
    try {
        while (!isFinished && currentCoroutineContext().isActive) {
            isFinished = withFrameNanos { frameTimeNanos ->
                if (lastFrameTimeNanos == -1L) {
                    lastFrameTimeNanos = frameTimeNanos
                    return@withFrameNanos false
                }
                val dt = (frameTimeNanos - lastFrameTimeNanos) / 1_000_000_000f
                lastFrameTimeNanos = frameTimeNanos
                val finished = step(dt)
                onFrame(currentPos.toFloat())
                finished
            }
        }
    } finally {
        onSettle()
    }
}

/** Shared overscroll activity flag for coordinating pull-to-refresh and overscroll. */
@Stable
internal class CantaOverScrollState {
    var isOverScrollActive by mutableStateOf(false)
        internal set
}

internal val LocalCantaOverScrollState = compositionLocalOf { CantaOverScrollState() }

/**
 * Smooth, zero-jitter vertical rubber-band overscroll matching MiuiX physics.
 * Translates pixels strictly inside the draw phase (`DrawModifierNode`) so child
 * pointer hit-testing never oscillates or shifts while dragging.
 */
@Stable
fun Modifier.cantaVerticalOverscroll(
    enabled: Boolean = true,
    allowTopOverscroll: Boolean = true,
    allowBottomOverscroll: Boolean = true,
    maxPull: Dp? = null,
    onOffsetChanged: ((Float) -> Unit)? = null,
): Modifier = this
    .clipToBounds()
    .then(
        CantaOverscrollElement(
            enabled = enabled,
            allowTopOverscroll = allowTopOverscroll,
            allowBottomOverscroll = allowBottomOverscroll,
            maxPull = maxPull,
            onOffsetChanged = onOffsetChanged,
        ),
    )

private data class CantaOverscrollElement(
    val enabled: Boolean,
    val allowTopOverscroll: Boolean,
    val allowBottomOverscroll: Boolean,
    val maxPull: Dp?,
    val onOffsetChanged: ((Float) -> Unit)?,
) : ModifierNodeElement<CantaOverscrollNode>() {
    override fun create(): CantaOverscrollNode = CantaOverscrollNode(
        enabled = enabled,
        allowTopOverscroll = allowTopOverscroll,
        allowBottomOverscroll = allowBottomOverscroll,
        maxPull = maxPull,
        onOffsetChanged = onOffsetChanged,
    )

    override fun update(node: CantaOverscrollNode) {
        node.update(
            enabled = enabled,
            allowTopOverscroll = allowTopOverscroll,
            allowBottomOverscroll = allowBottomOverscroll,
            maxPull = maxPull,
            onOffsetChanged = onOffsetChanged,
        )
    }
}

private class CantaOverscrollNode(
    private var enabled: Boolean,
    private var allowTopOverscroll: Boolean,
    private var allowBottomOverscroll: Boolean,
    private var maxPull: Dp?,
    private var onOffsetChanged: ((Float) -> Unit)?,
) : DelegatingNode(),
    CompositionLocalConsumerModifierNode,
    DrawModifierNode,
    NestedScrollConnection {

    private val overScrollState: CantaOverScrollState
        get() = currentValueOf(LocalCantaOverScrollState)

    private val pullToRefreshState: CantaPullToRefreshState?
        get() = currentValueOf(LocalCantaPullToRefreshState)

    private val isExpressive: Boolean
        get() = isAttached && currentValueOf(LocalAppUiStyle) == AppUiStyle.MATERIAL_EXPRESSIVE

    private val springEngine = CantaSpringEngine()
    private var animationJob: Job? = null
    private val offsetThreshold = 1f
    private var gestureActive = false

    private var lastDrawnOffset = 0f
    private var lastNotifiedOffset = 0f
    private var lastNotifiedRoundedOffset = 0f
    private var rawTouchAccumulation = 0f
    private var scrollRange = 0f
    private var drawHeightPx = 0f
    private var boundaryHapticDirection = 0

    private fun triggerBoundaryHaptic(direction: Int) {
        if (!isAttached || direction == 0 || boundaryHapticDirection == direction) return
        boundaryHapticDirection = direction
        currentValueOf(LocalHapticFeedback).performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    private var offset = 0f
        set(value) {
            if (field == value) return
            field = value
            val rounded = round(value)
            if (rounded != lastNotifiedRoundedOffset) {
                lastNotifiedRoundedOffset = rounded
                lastNotifiedOffset = value
                onOffsetChanged?.invoke(value)
            }
            if (rounded != lastDrawnOffset) {
                lastDrawnOffset = rounded
                if (isAttached) invalidateDraw()
            }
        }

    init {
        delegate(nestedScrollModifierNode(this, null))
        delegate(
            SuspendingPointerInputModifierNode {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val active = when (event.type) {
                            PointerEventType.PanStart, PointerEventType.PanMove -> true
                            PointerEventType.PanEnd -> false
                            PointerEventType.Scroll -> gestureActive
                            else -> event.changes.fastAny { it.pressed }
                        }
                        if (gestureActive && !active && animationJob?.isActive != true) {
                            if (isExpressive) {
                                rawTouchAccumulation = 0f
                                boundaryHapticDirection = 0
                            } else if (abs(offset) > offsetThreshold) {
                                startSpringAnimation()
                            } else {
                                boundaryHapticDirection = 0
                            }
                        }
                        gestureActive = active
                    }
                }
            },
        )
    }

    override fun onAttach() {
        super.onAttach()
        updateScrollRange()
    }

    override fun onDetach() {
        super.onDetach()
        gestureActive = false
        animationJob?.cancel()
        animationJob = null
        resetState()
    }

    fun update(
        enabled: Boolean,
        allowTopOverscroll: Boolean,
        allowBottomOverscroll: Boolean,
        maxPull: Dp?,
        onOffsetChanged: ((Float) -> Unit)?,
    ) {
        val wasEnabled = this.enabled
        this.enabled = enabled
        this.allowTopOverscroll = allowTopOverscroll
        this.allowBottomOverscroll = allowBottomOverscroll
        this.maxPull = maxPull
        if (this.onOffsetChanged !== onOffsetChanged) {
            if (lastNotifiedOffset != 0f) this.onOffsetChanged?.invoke(0f)
            this.onOffsetChanged = onOffsetChanged
            onOffsetChanged?.invoke(lastNotifiedOffset)
        }
        if (wasEnabled && !enabled) {
            animationJob?.cancel()
            animationJob = null
            resetState()
        }
        if (isAttached) updateScrollRange()
    }

    private fun updateScrollRange() {
        if (!isAttached) return
        val windowHeight = currentValueOf(LocalWindowInfo).containerSize.height.toFloat()
        val baseHeight = if (windowHeight > 0f) windowHeight else drawHeightPx
        val cap = maxPull?.let { dp ->
            with(currentValueOf(LocalDensity)) { dp.toPx() * 3f }
        }
        scrollRange = when {
            baseHeight > 0f && cap != null && cap > 0f -> min(baseHeight, cap)
            baseHeight > 0f -> baseHeight
            cap != null && cap > 0f -> cap
            else -> 0f
        }
    }

    private fun notifyResetOffset() {
        if (lastNotifiedOffset != 0f) {
            lastNotifiedRoundedOffset = 0f
            lastNotifiedOffset = 0f
            onOffsetChanged?.invoke(0f)
        }
    }

    private fun resetState() {
        offset = 0f
        notifyResetOffset()
        rawTouchAccumulation = 0f
        boundaryHapticDirection = 0
        if (isAttached) {
            overScrollState.isOverScrollActive = false
        }
    }

    private fun shouldBypassForPullToRefresh(): Boolean {
        val ptr = pullToRefreshState ?: return false
        return ptr.refreshState != CantaRefreshState.Idle
    }

    private fun isDirectionAllowed(deltaY: Float): Boolean =
        (deltaY > 0f && allowTopOverscroll) || (deltaY < 0f && allowBottomOverscroll)

    private fun syncRawAccumulationFromOffset() {
        updateScrollRange()
        if (scrollRange <= 0f) return
        rawTouchAccumulation = sign(offset) * CantaSpringMath.obtainTouchDistance(offset, scrollRange)
    }

    private fun applyDrag(deltaY: Float) {
        updateScrollRange()
        if (deltaY == 0f || scrollRange <= 0f) return
        rawTouchAccumulation = (rawTouchAccumulation + deltaY).coerceIn(-scrollRange, scrollRange)
        val normalized = min(abs(rawTouchAccumulation) / scrollRange, 1.0f)
        val dampedDist = CantaSpringMath.obtainDampingDistance(normalized, scrollRange)
        offset = sign(rawTouchAccumulation) * dampedDist
    }

    private fun unwindStaleOffset(consumedY: Float) {
        if (abs(offset) <= offsetThreshold || consumedY == 0f) return
        if (rawTouchAccumulation == 0f) syncRawAccumulationFromOffset()
        if (sign(consumedY) != sign(rawTouchAccumulation)) return
        if (abs(rawTouchAccumulation) <= abs(consumedY)) {
            resetState()
        } else {
            applyDrag(-consumedY)
        }
    }

    private fun startSpringAnimation(initialVelocity: Float = 0f) {
        if (abs(offset) <= offsetThreshold && initialVelocity == 0f) {
            resetState()
            return
        }
        animationJob?.cancel()
        animationJob = coroutineScope.launch {
            springEngine.runSettleAnimation(
                startValue = offset,
                targetValue = 0f,
                initialVelocity = initialVelocity,
                onFrame = { currentPos ->
                    offset = currentPos
                },
                onSettle = {
                    if (abs(offset) <= offsetThreshold) resetState()
                },
            )
        }
    }

    override fun ContentDrawScope.draw() {
        drawHeightPx = size.height
        if (isExpressive) {
            drawContent()
            return
        }
        val dy = round(offset)
        if (dy == 0f) {
            drawContent()
        } else {
            translate(top = dy) {
                this@draw.drawContent()
            }
        }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (!isAttached || !enabled) return Offset.Zero
        if (isExpressive) {
            if (offset != 0f) resetState()
            return Offset.Zero
        }
        val active = abs(offset) > offsetThreshold
        if (overScrollState.isOverScrollActive != active) {
            overScrollState.isOverScrollActive = active
        }
        if (shouldBypassForPullToRefresh() || source != NestedScrollSource.UserInput || !gestureActive) {
            return Offset.Zero
        }
        val delta = available.y
        if (delta == 0f) return Offset.Zero

        if (animationJob?.isActive == true) {
            syncRawAccumulationFromOffset()
            animationJob?.cancel()
        }
        if (abs(offset) <= offsetThreshold || sign(delta) == sign(rawTouchAccumulation)) {
            return Offset.Zero
        }
        val actualConsumed = if (abs(rawTouchAccumulation) <= abs(delta)) -rawTouchAccumulation else delta
        if (abs(rawTouchAccumulation) <= abs(delta)) {
            resetState()
        } else {
            applyDrag(actualConsumed)
        }
        return Offset(0f, actualConsumed)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (!isAttached || !enabled) return Offset.Zero
        if (isExpressive) {
            val delta = available.y
            val consumedDelta = consumed.y
            if (consumedDelta != 0f && delta == 0f) {
                rawTouchAccumulation = 0f
                val consumedDir = sign(consumedDelta).toInt()
                if (consumedDir != boundaryHapticDirection) {
                    boundaryHapticDirection = 0
                }
            }
            if (source == NestedScrollSource.UserInput && gestureActive && delta != 0f && isDirectionAllowed(delta)) {
                val handOff = pullToRefreshState?.canPullDown(delta, source) == true
                if (handOff) {
                    if (consumedDelta != 0f && delta > 0f) {
                        triggerBoundaryHaptic(1)
                    }
                } else if (!shouldBypassForPullToRefresh()) {
                    val dir = sign(delta).toInt()
                    if (rawTouchAccumulation != 0f && sign(rawTouchAccumulation) != sign(delta)) {
                        rawTouchAccumulation = 0f
                    }
                    rawTouchAccumulation += delta
                    val hapticThresholdPx = with(currentValueOf(LocalDensity)) { 6.dp.toPx() }
                    if (dir != 0 && ((consumedDelta != 0f && sign(consumedDelta) == sign(delta)) || abs(rawTouchAccumulation) >= hapticThresholdPx)) {
                        triggerBoundaryHaptic(dir)
                    }
                }
            }
            return Offset.Zero
        }
        val active = abs(offset) > offsetThreshold
        if (overScrollState.isOverScrollActive != active) {
            overScrollState.isOverScrollActive = active
        }
        val delta = available.y
        val consumedDelta = consumed.y
        if (delta == 0f && !active) {
            if (consumedDelta != 0f) {
                val consumedDir = sign(consumedDelta).toInt()
                if (consumedDir != boundaryHapticDirection) {
                    boundaryHapticDirection = 0
                }
            }
            return Offset.Zero
        }
        if (consumedDelta != 0f && delta == 0f) {
            val consumedDir = sign(consumedDelta).toInt()
            if (consumedDir != boundaryHapticDirection) {
                boundaryHapticDirection = 0
            }
        }

        val handOff = delta != 0f && pullToRefreshState?.canPullDown(delta, source) == true
        if (handOff) {
            if (source == NestedScrollSource.UserInput && gestureActive && consumedDelta != 0f && delta > 0f) {
                triggerBoundaryHaptic(1)
            }
            if (animationJob?.isActive != true) {
                unwindStaleOffset(consumedDelta)
            }
            return Offset.Zero
        }
        if (shouldBypassForPullToRefresh() || source != NestedScrollSource.UserInput || !gestureActive) {
            if (animationJob?.isActive != true) {
                unwindStaleOffset(consumedDelta)
            }
            return Offset.Zero
        }
        if (delta == 0f && consumedDelta == 0f) return Offset.Zero
        if (animationJob?.isActive == true) {
            syncRawAccumulationFromOffset()
            animationJob?.cancel()
        }
        unwindStaleOffset(consumedDelta)
        if (delta != 0f && (isDirectionAllowed(delta) || abs(offset) > offsetThreshold)) {
            val prevOffset = offset
            applyDrag(delta)
            val hapticThresholdPx = with(currentValueOf(LocalDensity)) { 6.dp.toPx() }
            val dir = sign(delta).toInt()
            if (dir != 0 && ((consumedDelta != 0f && sign(consumedDelta) == sign(delta)) || (abs(prevOffset) < hapticThresholdPx && abs(offset) >= hapticThresholdPx))) {
                triggerBoundaryHaptic(dir)
            }
            return Offset(0f, delta)
        }
        return Offset.Zero
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!isAttached || !enabled) return Velocity.Zero
        if (isExpressive) return Velocity.Zero
        val active = abs(offset) > offsetThreshold
        if (overScrollState.isOverScrollActive != active) {
            overScrollState.isOverScrollActive = active
        }
        if (shouldBypassForPullToRefresh() && !overScrollState.isOverScrollActive) {
            return Velocity.Zero
        }
        animationJob?.cancel()
        val velocity = available.y
        if (abs(offset) > offsetThreshold) {
            if (sign(velocity) != sign(offset)) {
                startSpringAnimation(velocity)
                return Velocity(0f, velocity / 2.13333f)
            } else {
                startSpringAnimation(velocity)
                return Velocity(0f, velocity)
            }
        }
        return Velocity.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (!isAttached || !enabled) return Velocity.Zero
        if (isExpressive) {
            if (!shouldBypassForPullToRefresh() && abs(available.y) > 180f && isDirectionAllowed(available.y)) {
                triggerBoundaryHaptic(sign(available.y).toInt())
            }
            return Velocity.Zero
        }
        val active = abs(offset) > offsetThreshold
        if (overScrollState.isOverScrollActive != active) {
            overScrollState.isOverScrollActive = active
        }
        if (shouldBypassForPullToRefresh() && !overScrollState.isOverScrollActive) {
            return Velocity.Zero
        }
        val velocity = available.y / 1.53333f
        if (abs(velocity) > 1f && (isDirectionAllowed(velocity) || abs(offset) > offsetThreshold)) {
            if (abs(velocity) > 120f) {
                triggerBoundaryHaptic(sign(velocity).toInt())
            }
            animationJob?.cancel()
            startSpringAnimation(velocity)
            return Velocity(0f, velocity)
        }
        return Velocity.Zero
    }
}
