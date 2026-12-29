package io.github.samolego.canta.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.ui.component.PlatformBackHandler
import io.github.samolego.canta.ui.component.PlatformPagePredictiveBackHandler
import io.github.samolego.canta.ui.component.rememberDeviceCornerRadius
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Predictive-back gesture curve and pixel-snapping helpers for scale navigation transitions.
 */
private val BackGestureEasing: Easing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

private const val SCALE_MIN = 0.85f
private const val COMMIT_DURATION_MS = 200
private const val PROGRAMMATIC_POP_DURATION_MS = 300
private const val PUSH_DURATION_MS = 300
private const val CANCEL_SPRING_STIFFNESS = 1500f

private fun snapScaleToPixelExtent(scale: Float, extent: Float): Float =
    if (extent > 0f) (scale * extent).roundToInt() / extent else scale

private fun snapTranslationToPixelEdge(
    translation: Float,
    scale: Float,
    extent: Float,
    pivotFraction: Float = 0.5f,
): Float {
    if (extent <= 0f) return translation
    val scaledEdgeOffset = extent * pivotFraction * (1f - scale)
    return (translation + scaledEdgeOffset).roundToInt() - scaledEdgeOffset
}

private fun gesturePivotY(touchY: Float, height: Float): Float =
    if (height > 0f) (touchY / height).coerceIn(0.1f, 0.9f) else 0.5f

internal data class StackEntry(
    val id: Int,
    val route: String,
)

/**
 * Lightweight saveable back stack controller paired with [CantaBackStackHost].
 * Supports push, programmatic pop, and gesture-following predictive scale pop
 * without relying on `navigation-compose`'s default transition pipeline.
 */
internal class CantaBackStackController(
    initialEntries: List<StackEntry>,
    initialNextId: Int,
) {
    val entries: SnapshotStateList<StackEntry> = mutableStateListOf<StackEntry>().apply {
        addAll(initialEntries)
    }
    var nextId: Int = initialNextId
        private set

    val currentRoute: String
        get() = entries.last().route

    val canPop: Boolean
        get() = entries.size > 1

    internal var onNavigateRequest: ((route: String, launchSingleTop: Boolean) -> Unit)? = null
    internal var onPopRequest: ((targetLastIndex: Int) -> Boolean)? = null

    fun navigate(route: String, launchSingleTop: Boolean = true) {
        val handler = onNavigateRequest
        if (handler != null) {
            handler(route, launchSingleTop)
            return
        }
        if (launchSingleTop && currentRoute == route) return
        entries.add(StackEntry(nextId++, route))
    }

    fun navigateUp(): Boolean {
        if (entries.size <= 1) return false
        val targetLastIdx = entries.lastIndex - 1
        return onPopRequest?.invoke(targetLastIdx) ?: run {
            entries.removeAt(entries.lastIndex)
            true
        }
    }

    fun popBackStack(route: String, inclusive: Boolean = false): Boolean {
        val idx = entries.indexOfLast { it.route == route }
        if (idx < 0) return false
        val targetLastIdx = if (inclusive) idx - 1 else idx
        if (targetLastIdx < 0 || targetLastIdx >= entries.lastIndex) return false
        return onPopRequest?.invoke(targetLastIdx) ?: run {
            while (entries.lastIndex > targetLastIdx) {
                entries.removeAt(entries.lastIndex)
            }
            true
        }
    }

    internal fun pushEntry(route: String): StackEntry {
        val entry = StackEntry(nextId++, route)
        entries.add(entry)
        return entry
    }

    internal fun popToIndex(targetLastIndex: Int): List<StackEntry> {
        val safeTarget = targetLastIndex.coerceIn(0, entries.lastIndex)
        if (entries.lastIndex <= safeTarget) return emptyList()
        val removed = mutableListOf<StackEntry>()
        while (entries.lastIndex > safeTarget) {
            removed.add(entries.removeAt(entries.lastIndex))
        }
        return removed
    }

    companion object {
        val Saver: Saver<CantaBackStackController, List<String>> = Saver(
            save = { controller ->
                buildList(controller.entries.size + 1) {
                    add(controller.nextId.toString())
                    controller.entries.forEach { entry ->
                        add("${entry.id}:${entry.route}")
                    }
                }
            },
            restore = { saved ->
                if (saved.size < 2) {
                    null
                } else {
                    val nextId = saved[0].toIntOrNull() ?: 1
                    val entries = saved.drop(1).mapNotNull { encoded ->
                        val sep = encoded.indexOf(':')
                        if (sep <= 0) return@mapNotNull null
                        val id = encoded.substring(0, sep).toIntOrNull() ?: return@mapNotNull null
                        val route = encoded.substring(sep + 1)
                        StackEntry(id, route)
                    }
                    if (entries.isEmpty()) {
                        null
                    } else {
                        val safeNextId = maxOf(nextId, (entries.maxOfOrNull { it.id } ?: 0) + 1)
                        CantaBackStackController(entries, safeNextId)
                    }
                }
            },
        )
    }
}

@Composable
internal fun rememberCantaBackStackController(startDestination: String): CantaBackStackController {
    return rememberSaveable(startDestination, saver = CantaBackStackController.Saver) {
        CantaBackStackController(
            initialEntries = listOf(StackEntry(id = 0, route = startDestination)),
            initialNextId = 1,
        )
    }
}

/**
 * Full-screen navigation host with gesture-following scale predictive-back transitions.
 *
 * Keeps the foreground page completely opaque (`alpha = 1f`), pivots around the swipe's
 * opposite horizontal edge and live `touchY`, clips all four corners to the device's
 * physical corner radius, and dims the stationary page underneath with a draw-phase scrim.
 */
@Composable
internal fun CantaBackStackHost(
    controller: CantaBackStackController,
    modifier: Modifier = Modifier,
    content: @Composable (route: String) -> Unit,
) {
    val scope: CoroutineScope = rememberCoroutineScope()
    val saveableStateHolder = rememberSaveableStateHolder()
    val deviceCornerRadius = rememberDeviceCornerRadius(defaultRadius = 32.dp)
    val cornerRadius = if (deviceCornerRadius > 0.dp) deviceCornerRadius else 32.dp
    val cornerShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    var widthPx by remember { mutableFloatStateOf(0f) }
    var heightPx by remember { mutableFloatStateOf(0f) }

    val dragProgress = remember { Animatable(0f) }
    val commitPost = remember { Animatable(0f) }
    val exitSlideProgress = remember { Animatable(0f) }
    val pushProgress = remember { Animatable(1f) }

    var isGestureActive by remember { mutableStateOf(false) }
    var isAnimatingCommit by remember { mutableStateOf(false) }
    var isAnimatingProgrammaticPop by remember { mutableStateOf(false) }
    var isAnimatingPush by remember { mutableStateOf(false) }

    var gestureSwipeEdge by remember { mutableIntStateOf(0) }
    var gestureTouchY by remember { mutableFloatStateOf(0f) }
    var commitReleaseScale by remember { mutableFloatStateOf(1f) }
    var popTargetIndex by remember { mutableIntStateOf(0) }

    var transitionJob by remember { mutableStateOf<Job?>(null) }

    fun finalizePendingPop() {
        val removed = controller.popToIndex(popTargetIndex)
        removed.forEach { saveableStateHolder.removeState(it.id) }
        isGestureActive = false
        isAnimatingCommit = false
        isAnimatingProgrammaticPop = false
    }

    controller.onNavigateRequest = { route, launchSingleTop ->
        val alreadyOnTop = launchSingleTop && controller.currentRoute == route
        if (!alreadyOnTop) {
            if (isAnimatingCommit || isAnimatingProgrammaticPop) {
                transitionJob?.cancel()
                finalizePendingPop()
            } else {
                // During a cancelled-back rebound (`isGestureActive`), keep the current page on stack.
                transitionJob?.cancel()
                isGestureActive = false
            }
            controller.pushEntry(route)
            isAnimatingPush = true
            transitionJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                dragProgress.snapTo(0f)
                commitPost.snapTo(0f)
                exitSlideProgress.snapTo(0f)
                pushProgress.snapTo(0f)
                // Let the newly mounted destination complete its first frame before advancing time.
                withFrameNanos { }
                pushProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = PUSH_DURATION_MS, easing = FastOutSlowInEasing),
                )
                isAnimatingPush = false
            }
        }
    }

    controller.onPopRequest = { targetLastIdx ->
        if (controller.entries.size <= 1 || targetLastIdx >= controller.entries.lastIndex) {
            false
        } else if (isAnimatingCommit || isAnimatingProgrammaticPop) {
            true
        } else {
            transitionJob?.cancel()
            isGestureActive = false
            isAnimatingPush = false
            popTargetIndex = targetLastIdx.coerceIn(0, controller.entries.lastIndex - 1)
            isAnimatingProgrammaticPop = true
            transitionJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                dragProgress.snapTo(0f)
                commitPost.snapTo(0f)
                exitSlideProgress.snapTo(0f)
                // Let the underlying page complete its first frame before advancing time.
                withFrameNanos { }
                exitSlideProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = PROGRAMMATIC_POP_DURATION_MS,
                        easing = FastOutSlowInEasing,
                    ),
                )
                val removed = controller.popToIndex(popTargetIndex)
                removed.forEach { saveableStateHolder.removeState(it.id) }
                isAnimatingProgrammaticPop = false
                exitSlideProgress.snapTo(0f)
            }
            true
        }
    }

    val isTransitioning = isGestureActive || isAnimatingCommit || isAnimatingProgrammaticPop || isAnimatingPush

    // Registered BEFORE page content so in-page dialogs, menus, and expandable sections
    // continue to intercept back presses first via LIFO dispatcher ordering.
    PlatformPagePredictiveBackHandler(
        enabled = controller.canPop && !isAnimatingCommit && !isAnimatingProgrammaticPop && !isAnimatingPush,
        onProgress = { progress, swipeEdge, touchY ->
            if (!isGestureActive) {
                transitionJob?.cancel()
                isGestureActive = true
                popTargetIndex = controller.entries.lastIndex - 1
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    commitPost.snapTo(0f)
                }
            } else {
                transitionJob?.cancel()
            }
            gestureSwipeEdge = swipeEdge
            gestureTouchY = touchY
            val clamped = progress.coerceIn(0f, 1f)
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                dragProgress.snapTo(clamped)
            }
        },
        onCancel = {
            if (!isGestureActive) return@PlatformPagePredictiveBackHandler
            transitionJob?.cancel()
            transitionJob = scope.launch {
                dragProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = CANCEL_SPRING_STIFFNESS),
                )
                isGestureActive = false
            }
        },
        onBack = {
            if (!isGestureActive) {
                controller.navigateUp()
            } else {
                transitionJob?.cancel()
                val releaseEased = BackGestureEasing.transform(dragProgress.value.coerceIn(0f, 1f))
                commitReleaseScale = 1f - (1f - SCALE_MIN) * releaseEased
                isAnimatingCommit = true
                transitionJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    commitPost.snapTo(0f)
                    commitPost.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = COMMIT_DURATION_MS,
                            easing = FastOutSlowInEasing,
                        ),
                    )
                    val removed = controller.popToIndex(popTargetIndex)
                    removed.forEach { saveableStateHolder.removeState(it.id) }
                    isGestureActive = false
                    isAnimatingCommit = false
                    dragProgress.snapTo(0f)
                    commitPost.snapTo(0f)
                }
            }
        },
    )

    // Absorb stray back presses during active 200-300ms transitions so they never leak to root.
    PlatformBackHandler(
        enabled = isAnimatingCommit || isAnimatingProgrammaticPop || isAnimatingPush,
        onBack = {},
    )

    val entries = controller.entries
    val visibleEntries = when {
        entries.isEmpty() -> emptyList()
        !isTransitioning || entries.size <= 1 -> listOf(entries.last())
        isAnimatingPush -> listOf(entries[entries.lastIndex - 1], entries.last())
        else -> listOf(
            entries[popTargetIndex.coerceIn(0, entries.lastIndex - 1)],
            entries.last(),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                widthPx = size.width.toFloat()
                heightPx = size.height.toFloat()
            },
    ) {
        visibleEntries.forEach { entry ->
            val isUnderneath = visibleEntries.size == 2 && entry.id == visibleEntries.first().id
            key(entry.id) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val w = widthPx
                            val h = heightPx
                            when {
                                isUnderneath -> {
                                    val s = when {
                                        isAnimatingProgrammaticPop -> 0.92f + 0.08f * exitSlideProgress.value
                                        isAnimatingPush -> 1f - 0.06f * pushProgress.value
                                        else -> 1f
                                    }
                                    scaleX = s
                                    scaleY = s
                                    transformOrigin = TransformOrigin.Center
                                    translationX = 0f
                                    translationY = 0f
                                    clip = false
                                    alpha = 1f
                                }
                                isGestureActive || isAnimatingCommit -> {
                                    val pivotX = if (gestureSwipeEdge == 0) 0.8f else 0.2f
                                    val pivotY = gesturePivotY(gestureTouchY, h)
                                    val pageScale = if (isAnimatingCommit) {
                                        commitReleaseScale + (SCALE_MIN - commitReleaseScale) * commitPost.value
                                    } else {
                                        1f - (1f - SCALE_MIN) * BackGestureEasing.transform(
                                            dragProgress.value.coerceIn(0f, 1f),
                                        )
                                    }
                                    val snappedScale = snapScaleToPixelExtent(pageScale, w)
                                    scaleX = snappedScale
                                    scaleY = snappedScale
                                    transformOrigin = TransformOrigin(
                                        pivotFractionX = pivotX,
                                        pivotFractionY = pivotY,
                                    )
                                    val sign = if (gestureSwipeEdge == 0) 1f else -1f
                                    val rawTx = if (isAnimatingCommit) sign * commitPost.value * w else 0f
                                    translationX = snapTranslationToPixelEdge(rawTx, snappedScale, w, pivotX)
                                    translationY = snapTranslationToPixelEdge(0f, snappedScale, h, pivotY)
                                    shape = cornerShape
                                    clip = isAnimatingCommit || dragProgress.value > 0.001f
                                    alpha = 1f
                                }
                                isAnimatingProgrammaticPop -> {
                                    val p = exitSlideProgress.value
                                    val s = 1f - 0.14f * p
                                    scaleX = s
                                    scaleY = s
                                    transformOrigin = TransformOrigin.Center
                                    translationX = w * 0.16f * p
                                    translationY = 0f
                                    clip = false
                                    alpha = (1f - (p / 0.74f).coerceIn(0f, 1f))
                                }
                                isAnimatingPush -> {
                                    val p = pushProgress.value
                                    scaleX = 1f
                                    scaleY = 1f
                                    transformOrigin = TransformOrigin.Center
                                    translationX = w * 0.16f * (1f - p)
                                    translationY = 0f
                                    clip = false
                                    alpha = (p / 0.78f).coerceIn(0f, 1f)
                                }
                                else -> {
                                    scaleX = 1f
                                    scaleY = 1f
                                    transformOrigin = TransformOrigin.Center
                                    translationX = 0f
                                    translationY = 0f
                                    clip = false
                                    alpha = 1f
                                }
                            }
                        }
                        .drawWithContent {
                            drawContent()
                            if (isUnderneath) {
                                val scrimAlpha = when {
                                    isAnimatingCommit -> 0.5f * (1f - commitPost.value)
                                    isGestureActive ->
                                        0.5f * (BackGestureEasing.transform(dragProgress.value.coerceIn(0f, 1f)) * 4f)
                                            .coerceIn(0f, 1f)
                                    else -> 0f
                                }.coerceIn(0f, 0.5f)
                                if (scrimAlpha > 0.001f) {
                                    drawRect(Color.Black.copy(alpha = scrimAlpha))
                                }
                            }
                        },
                ) {
                    saveableStateHolder.SaveableStateProvider(entry.id) {
                        content(entry.route)
                    }
                }
            }
        }

        if (isAnimatingCommit || isAnimatingProgrammaticPop || isAnimatingPush) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    },
            )
        }
    }
}
