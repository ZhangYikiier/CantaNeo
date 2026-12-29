package io.github.samolego.canta.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp

@Composable
actual fun PlatformPredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
) {
    // Predictive back gestures are Android-only; desktop and web are no-ops.
}

@Composable
actual fun PlatformPagePredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int, touchY: Float) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
) {
    // Predictive back gestures are Android-only; desktop and web are no-ops.
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // Back gestures are Android-only; desktop and web are no-ops.
}

@Composable
actual fun rememberDeviceCornerRadius(defaultRadius: Dp): Dp = defaultRadius
