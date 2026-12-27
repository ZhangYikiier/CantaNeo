package io.github.samolego.canta.ui.component

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Recomposition-safe double-tap detector for scroll-to-top interactions.
 * Keeps [pointerInput] keys strictly primitive booleans via [rememberUpdatedState]
 * so press animations or parent recompositions between tap 1 and tap 2 never cancel
 * an in-flight double-tap gesture.
 */
@Composable
fun Modifier.doubleTapToScrollTop(
    enabled: Boolean = true,
    consumeSingleTap: Boolean = false,
    onSingleTap: (() -> Unit)? = null,
    onScrollToTop: () -> Unit,
): Modifier {
    if (!enabled) return this
    val haptic = LocalHapticFeedback.current
    val currentOnScrollToTop by rememberUpdatedState(onScrollToTop)
    val currentOnSingleTap by rememberUpdatedState(onSingleTap)
    val hasSingleTap = onSingleTap != null
    return this.pointerInput(consumeSingleTap, hasSingleTap) {
        detectTapGestures(
            onTap = when {
                hasSingleTap -> { _ -> currentOnSingleTap?.invoke() }
                consumeSingleTap -> { _ -> }
                else -> null
            },
            onDoubleTap = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnScrollToTop()
            },
        )
    }
}
