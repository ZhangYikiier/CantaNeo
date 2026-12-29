package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Unified vertical rubber-band overscroll bounce matching iOS / MiuiX fluid scroll tolerance.
 * Translates content smoothly along Y without stretching text or intercepting [PullToRefreshBox]
 * when [allowTopOverscroll] is set to `false`.
 *
 * Place *inside* any `layerBackdrop` capture container so floating Liquid Glass chrome stays
 * stationary and refracts the moving content cleanly.
 */
@Composable
fun Modifier.cantaVerticalOverscroll(
    enabled: Boolean = true,
    allowTopOverscroll: Boolean = true,
    allowBottomOverscroll: Boolean = true,
    maxPull: Dp = 180.dp,
    onOffsetChanged: ((Float) -> Unit)? = null,
): Modifier {
    if (!enabled) return this
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val maxPullPx = with(density) { maxPull.toPx() }.coerceAtLeast(1f)
    val overscrollOffset = remember { Animatable(0f) }
    var rawPullPx by remember { mutableFloatStateOf(0f) }
    var bounceJob by remember { mutableStateOf<Job?>(null) }

    val currentAllowTop by rememberUpdatedState(allowTopOverscroll)
    val currentAllowBottom by rememberUpdatedState(allowBottomOverscroll)
    val currentOnOffsetChanged by rememberUpdatedState(onOffsetChanged)

    val bounceSpec = remember {
        spring<Float>(dampingRatio = 0.86f, stiffness = 320f)
    }

    val connection = remember(scope, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) {
                    return Offset.Zero
                }
                if (rawPullPx == 0f) {
                    if (overscrollOffset.value != 0f) {
                        bounceJob?.cancel()
                        bounceJob = null
                        rawPullPx = overscrollOffset.value
                    } else {
                        return Offset.Zero
                    }
                }
                bounceJob?.cancel()
                bounceJob = null
                val sameDirection = (rawPullPx > 0f && available.y > 0f) || (rawPullPx < 0f && available.y < 0f)
                return if (sameDirection) {
                    val allowed = if (available.y > 0f) currentAllowTop else currentAllowBottom
                    if (!allowed) return Offset.Zero
                    rawPullPx += available.y * 0.72f
                    val mapped = maxPullPx * tanh(rawPullPx / maxPullPx)
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        overscrollOffset.snapTo(mapped)
                    }
                    currentOnOffsetChanged?.invoke(mapped)
                    Offset(0f, available.y)
                } else {
                    val consumedY = if (abs(available.y) >= abs(rawPullPx)) {
                        val back = -rawPullPx
                        rawPullPx = 0f
                        back
                    } else {
                        rawPullPx += available.y
                        available.y
                    }
                    val mapped = if (rawPullPx == 0f) 0f else maxPullPx * tanh(rawPullPx / maxPullPx)
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        overscrollOffset.snapTo(mapped)
                    }
                    currentOnOffsetChanged?.invoke(mapped)
                    Offset(0f, consumedY)
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) {
                    return Offset.Zero
                }
                val allowed = if (available.y > 0f) currentAllowTop else currentAllowBottom
                if (!allowed) return Offset.Zero
                bounceJob?.cancel()
                bounceJob = null
                rawPullPx += available.y * 0.72f
                val mapped = maxPullPx * tanh(rawPullPx / maxPullPx)
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    overscrollOffset.snapTo(mapped)
                }
                currentOnOffsetChanged?.invoke(mapped)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawPullPx != 0f || overscrollOffset.value != 0f) {
                    rawPullPx = 0f
                    bounceJob?.cancel()
                    bounceJob = scope.launch {
                        overscrollOffset.animateTo(
                            targetValue = 0f,
                            animationSpec = bounceSpec,
                        ) {
                            currentOnOffsetChanged?.invoke(value)
                        }
                        currentOnOffsetChanged?.invoke(0f)
                    }
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (abs(available.y) > 220f && rawPullPx == 0f && overscrollOffset.value == 0f) {
                    val allowed = (available.y > 0f && currentAllowTop) || (available.y < 0f && currentAllowBottom)
                    if (allowed) {
                        val impulse = (available.y * 0.045f).coerceIn(-maxPullPx * 0.42f, maxPullPx * 0.42f)
                        bounceJob?.cancel()
                        bounceJob = scope.launch {
                            overscrollOffset.animateTo(
                                targetValue = impulse,
                                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium),
                            ) {
                                currentOnOffsetChanged?.invoke(value)
                            }
                            overscrollOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = bounceSpec,
                            ) {
                                currentOnOffsetChanged?.invoke(value)
                            }
                            currentOnOffsetChanged?.invoke(0f)
                        }
                    }
                }
                return Velocity.Zero
            }
        }
    }

    return this
        .nestedScroll(connection)
        .graphicsLayer {
            translationY = overscrollOffset.value
        }
}
