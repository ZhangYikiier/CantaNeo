package io.github.samolego.canta.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Multiplatform predictive back gesture hook.
 * On Android it forwards live [BackEventCompat] progress and swipe edge so
 * floating cards/bars can track the gesture smoothly before committing.
 */
@Composable
expect fun PlatformPredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
)

/**
 * Multiplatform predictive back gesture hook for full-page navigation transitions.
 * Forwards live [BackEventCompat] progress, swipe edge, and touch Y coordinate so
 * the page scales and pivots directly from the user's finger.
 */
@Composable
expect fun PlatformPagePredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int, touchY: Float) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
)

/** Standard non-predictive back handler used when predictive back animations are disabled. */
@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)

/** Returns the device's physical display corner radius, falling back to [defaultRadius]. */
@Composable
expect fun rememberDeviceCornerRadius(defaultRadius: Dp = 32.dp): Dp
