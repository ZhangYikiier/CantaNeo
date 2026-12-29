package io.github.samolego.canta.ui.component

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import io.github.samolego.canta.ui.theme.LocalPredictiveBackEnabled
import kotlinx.coroutines.CancellationException

@Composable
actual fun PlatformPredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
) {
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnCancel by rememberUpdatedState(onCancel)
    val currentOnBack by rememberUpdatedState(onBack)
    val predictiveEnabled = LocalPredictiveBackEnabled.current

    if (predictiveEnabled) {
        PredictiveBackHandler(enabled = enabled) { progressFlow ->
            try {
                progressFlow.collect { backEvent ->
                    currentOnProgress(backEvent.progress, backEvent.swipeEdge)
                }
                currentOnBack()
            } catch (_: CancellationException) {
                currentOnCancel()
            }
        }
    } else {
        BackHandler(enabled = enabled) {
            currentOnBack()
        }
    }
}

@Composable
actual fun PlatformPagePredictiveBackHandler(
    enabled: Boolean,
    onProgress: (progress: Float, swipeEdge: Int, touchY: Float) -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit,
) {
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnCancel by rememberUpdatedState(onCancel)
    val currentOnBack by rememberUpdatedState(onBack)
    val predictiveEnabled = LocalPredictiveBackEnabled.current

    if (predictiveEnabled) {
        PredictiveBackHandler(enabled = enabled) { progressFlow ->
            try {
                progressFlow.collect { backEvent ->
                    currentOnProgress(backEvent.progress, backEvent.swipeEdge, backEvent.touchY)
                }
                currentOnBack()
            } catch (_: CancellationException) {
                currentOnCancel()
            }
        }
    } else {
        BackHandler(enabled = enabled) {
            currentOnBack()
        }
    }
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberDeviceCornerRadius(defaultRadius: Dp): Dp {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current

    var radius by remember(context, view, density, defaultRadius) {
        val radiusPx = getDeviceCornerRadiusPx(context, view)
        mutableStateOf(
            if (radiusPx > 0) with(density) { radiusPx.toDp() } else defaultRadius,
        )
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        DisposableEffect(context, view, density, defaultRadius) {
            if (view.rootWindowInsets != null) {
                val px = getDeviceCornerRadiusPx(context, view)
                if (px > 0) {
                    radius = with(density) { px.toDp() }
                }
                return@DisposableEffect onDispose {}
            }
            lateinit var listener: View.OnLayoutChangeListener
            listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                if (view.rootWindowInsets != null) {
                    val px = getDeviceCornerRadiusPx(context, view)
                    if (px > 0) {
                        radius = with(density) { px.toDp() }
                    }
                    view.removeOnLayoutChangeListener(listener)
                }
            }
            view.addOnLayoutChangeListener(listener)
            onDispose { view.removeOnLayoutChangeListener(listener) }
        }
    }

    return radius
}

private fun getDeviceCornerRadiusPx(context: Context, view: View): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val publicRadius = getRoundedCornerRadiusPx(view)
        if (publicRadius > 0) return publicRadius
    }
    return getCornerRadiusBottom(context)
}

private fun getRoundedCornerRadiusPx(view: View): Int {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0
    val insets = view.rootWindowInsets ?: return 0
    val corner = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)
        ?: insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)
        ?: insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)
        ?: insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)
    return corner?.radius ?: 0
}

@SuppressLint("DiscouragedApi")
private fun getCornerRadiusBottom(context: Context): Int {
    val resources = context.resources
    val bottomId = resources.getIdentifier("rounded_corner_radius_bottom", "dimen", "android")
    if (bottomId > 0) return resources.getDimensionPixelSize(bottomId)
    val generalId = resources.getIdentifier("rounded_corner_radius", "dimen", "android")
    return if (generalId > 0) resources.getDimensionPixelSize(generalId) else 0
}
