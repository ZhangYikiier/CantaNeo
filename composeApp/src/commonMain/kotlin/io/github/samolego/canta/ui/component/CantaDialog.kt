package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.tanh

/** Width of dialogs with rich content (lists, requirement steps), as a fraction of the window. */
const val WIDE_DIALOG_WIDTH = 0.9f

/**
 * Shared container color for inner cards inside [CantaDialog]:
 * - Material 3 Expressive: solid tonal container.
 * - Power-save / reduced blur: 100% opaque neutral card (`#2C2C2E` / `#F5F5F7`).
 * - Normal Liquid Glass: translucent frosted card in both Light and Dark modes.
 */
@Composable
fun cantaDialogCardColor(available: Boolean = true): Color {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when {
        isExpressive -> {
            val base = if (isDark) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
            if (available) base else base.copy(alpha = 0.55f)
        }
        isReducedBlur -> if (isDark) Color(0xFF2C2C2E) else Color(0xFFF5F5F7)
        isDark -> Color(0xFF2C2C2E).copy(alpha = if (available) 0.72f else 0.42f)
        else -> Color(0xFFF2F2F7).copy(alpha = if (available) 0.36f else 0.24f)
    }
}

/**
 * Modern dialog scaffold shared across Canta.
 * When a screen provides [LocalLiquidBackdrop], renders as an in-window refractive
 * Liquid Glass card with crisp prism rim highlights, spring enter pop, and live
 * predictive-back dismissal. Otherwise falls back to a clean translucent modal dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CantaDialog(
    onDismissRequest: () -> Unit,
    title: String? = null,
    widthFraction: Float? = null,
    dismissible: Boolean = true,
    contentPadding: Dp = 24.dp,
    scrollable: Boolean = contentPadding > 0.dp,
    progressiveEdgeBlur: Boolean = scrollable,
    scrollState: ScrollState = rememberScrollState(),
    canScrollToTop: Boolean = false,
    onScrollToTop: (() -> Unit)? = null,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scale = remember { Animatable(0.88f) }
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(16f) }
    val backProgress = remember { Animatable(0f) }
    val backOffsetY = remember { Animatable(0f) }
    val backScope = rememberCoroutineScope()
    var backJob by remember { mutableStateOf<Job?>(null) }
    var backEdge by remember { mutableIntStateOf(0) }
    var backStartTouchY by remember { mutableFloatStateOf(Float.NaN) }
    var backTouchY by remember { mutableFloatStateOf(0f) }
    var hostHeightPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
            )
        }
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            )
        }
        launch {
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    PlatformPagePredictiveBackHandler(
        enabled = dismissible,
        onProgress = { progress, edge, touchY ->
            backJob?.cancel()
            val clamped = progress.coerceIn(0f, 1f)
            if (backStartTouchY.isNaN()) backStartTouchY = touchY
            backEdge = edge
            backTouchY = touchY
            val deltaY = touchY - backStartTouchY
            val maxShiftCap = with(density) { 56.dp.toPx() }
            val maxShiftYPx = if (hostHeightPx > 0f) minOf(maxShiftCap, hostHeightPx * 0.14f) else maxShiftCap
            val dampDenomPx = with(density) { 150.dp.toPx() }.coerceAtLeast(1f)
            val targetOffsetY = maxShiftYPx * tanh(deltaY / dampDenomPx) * (0.4f + 0.6f * clamped)
            backJob = backScope.launch(start = CoroutineStart.UNDISPATCHED) {
                launch { backProgress.snapTo(clamped) }
                launch { backOffsetY.snapTo(targetOffsetY) }
            }
        },
        onCancel = {
            backJob?.cancel()
            backStartTouchY = Float.NaN
            val resetSpec = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
            backJob = backScope.launch {
                launch { backProgress.animateTo(0f, resetSpec) }
                launch { backOffsetY.animateTo(0f, resetSpec) }
            }
        },
        onBack = {
            backStartTouchY = Float.NaN
            onDismissRequest()
        },
    )

    val backdrop = LocalLiquidBackdrop.current
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(28.dp)
    val direction = if (backEdge == 0) 1f else -1f

    val haptic = LocalHapticFeedback.current
    val currentOnScrollToTop by rememberUpdatedState(onScrollToTop)
    val canScroll by remember(scrollState) { derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE } }
    val canScrollBackward by remember(scrollState) { derivedStateOf { scrollable && scrollState.canScrollBackward } }
    val effectiveCanScrollToTop = canScrollBackward || (onScrollToTop != null && canScrollToTop)
    val scrollDialogToTop: () -> Unit = {
        val custom = currentOnScrollToTop
        if (custom != null) {
            custom()
        } else {
            backScope.launch { scrollState.animateScrollTo(0) }
        }
    }
    val cardTapModifier = Modifier.pointerInput(effectiveCanScrollToTop) {
        detectTapGestures(
            onTap = {},
            onDoubleTap = if (effectiveCanScrollToTop) {
                {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scrollDialogToTop()
                }
            } else {
                null
            },
        )
    }
    val headerDoubleTapModifier = Modifier.doubleTapToScrollTop(
        enabled = effectiveCanScrollToTop,
        consumeSingleTap = true,
        onScrollToTop = scrollDialogToTop,
    )

    val cardBody: @Composable ColumnScope.() -> Unit = {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().then(headerDoubleTapModifier),
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
        if (scrollable) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .cantaVerticalOverscroll(enabled = canScroll, maxPull = 96.dp)
                    .verticalScroll(scrollState),
                content = content,
            )
        } else {
            content()
        }
        if (buttons != null) {
            Spacer(modifier = Modifier.height(18.dp))
            CompositionLocalProvider(LocalIsDialogActionBar provides true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    content = buttons,
                )
            }
        }
    }

    val bp = backProgress.value
    val cardAlpha = (alpha.value * (1f - 0.48f * bp)).coerceIn(0f, 1f)
    val baseMotionModifier = Modifier.graphicsLayer {
        val currentBp = backProgress.value
        val backScale = 1f - 0.12f * currentBp
        scaleX = scale.value * backScale
        scaleY = scale.value * backScale
        translationX = direction * 24.dp.toPx() * currentBp
        translationY = offsetY.value.dp.toPx() + backOffsetY.value
        transformOrigin = if (currentBp > 0.001f) {
            TransformOrigin(
                pivotFractionX = if (backEdge == 0) 0.72f else 0.28f,
                pivotFractionY = if (hostHeightPx > 0f) (backTouchY / hostHeightPx).coerceIn(0.18f, 0.82f) else 0.5f,
            )
        } else {
            TransformOrigin.Center
        }
    }
    val motionModifier = baseMotionModifier.graphicsLayer {
        this.alpha = cardAlpha
    }

    if (backdrop != null || isExpressive || isReducedBlur) {
        val glassTint = if (isDark) {
            SaltGlassDefaults.DialogDarkTint
        } else {
            SaltGlassDefaults.DialogLightTint
        }
        val scrimAlpha = alpha.value * (1f - 0.55f * bp) * if (isDark) 0.44f else 0.24f

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { hostHeightPx = it.height.toFloat() }
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (dismissible) onDismissRequest() },
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .horizontalSafeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            val isLandscape = maxWidth > maxHeight
            val verticalMargin = if (isLandscape) 14.dp else 24.dp
            val maxCardHeight = (maxHeight - verticalMargin * 2).coerceAtLeast(180.dp).coerceAtMost(680.dp)
            val cardSizeModifier = if (isLandscape) {
                Modifier
                    .padding(horizontal = if (widthFraction != null) 18.dp else 28.dp, vertical = verticalMargin)
                    .then(
                        if (widthFraction != null) {
                            Modifier.widthIn(max = 660.dp).fillMaxWidth()
                        } else {
                            Modifier.widthIn(min = 280.dp, max = 420.dp).fillMaxWidth()
                        },
                    )
                    .heightIn(max = maxCardHeight)
            } else {
                Modifier
                    .padding(horizontal = 16.dp, vertical = verticalMargin)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
            }
            val cardInner: @Composable (Modifier) -> Unit = { innerModifier ->
                val innerHPadding = if (isLandscape && contentPadding >= 20.dp) 20.dp else contentPadding
                val innerVPadding = if (isLandscape && contentPadding >= 20.dp) 18.dp else contentPadding
                if (scrollable && progressiveEdgeBlur && !isReducedBlur) {
                    val density = LocalDensity.current
                    var titleHeightPx by remember { mutableIntStateOf(0) }
                    var buttonsHeightPx by remember { mutableIntStateOf(0) }
                    val topContentPad = if (title == null) {
                        innerVPadding
                    } else if (titleHeightPx > 0) {
                        with(density) { titleHeightPx.toDp() }
                    } else {
                        innerVPadding + 46.dp
                    }
                    val bottomContentPad = if (buttons == null) {
                        innerVPadding
                    } else if (buttonsHeightPx > 0) {
                        with(density) { buttonsHeightPx.toDp() }
                    } else {
                        innerVPadding + 56.dp
                    }

                    val edgeTint = if (isExpressive) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else if (isDark) {
                        Color(0xFF262628)
                    } else {
                        Color(0xFFFFFFFF)
                    }
                    val innerDialogBackdrop = if (isExpressive) {
                        null
                    } else {
                        rememberLayerBackdrop {
                            drawContent()
                        }
                    }
                    var dialogOverscrollY by remember { mutableFloatStateOf(0f) }
                    val canScrollDialogBack by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }
                    val canScrollDialogForward by remember(scrollState) { derivedStateOf { scrollState.canScrollForward } }
                    val showTopBlur = canScrollDialogBack || dialogOverscrollY < -1f
                    val showBottomBlur = canScrollDialogForward || dialogOverscrollY > 1f
                    val topEdgeAlpha by animateFloatAsState(
                        targetValue = if (showTopBlur) 1f else 0f,
                        animationSpec = tween(durationMillis = 180),
                        label = "dialogTopEdgeAlpha",
                    )
                    val bottomEdgeAlpha by animateFloatAsState(
                        targetValue = if (showBottomBlur) 1f else 0f,
                        animationSpec = tween(durationMillis = 180),
                        label = "dialogBottomEdgeAlpha",
                    )

                    val topFadeHeight = if (title != null) topContentPad + 8.dp else 40.dp
                    val bottomFadeHeight = if (buttons != null) bottomContentPad + 8.dp else 40.dp
                    val topBlurHeight = if (title != null) topContentPad + 14.dp else 44.dp
                    val bottomBlurHeight = if (buttons != null) bottomContentPad + 14.dp else 44.dp

                    val scrollFadeModifier = if (!isExpressive && !isReducedBlur) {
                        Modifier.progressiveScrollEdgeFade(
                            topEdgeAlpha = topEdgeAlpha,
                            bottomEdgeAlpha = bottomEdgeAlpha,
                            topFadeHeight = topFadeHeight,
                            bottomFadeHeight = bottomFadeHeight,
                        )
                    } else {
                        Modifier
                    }

                    Box(modifier = innerModifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().then(scrollFadeModifier)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (innerDialogBackdrop != null) Modifier.layerBackdrop(innerDialogBackdrop) else Modifier),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .cantaVerticalOverscroll(
                                            enabled = canScroll,
                                            maxPull = 96.dp,
                                            onOffsetChanged = { dialogOverscrollY = it },
                                        )
                                        .verticalScroll(scrollState)
                                        .padding(
                                            start = innerHPadding,
                                            end = innerHPadding,
                                            top = topContentPad,
                                            bottom = bottomContentPad,
                                        ),
                                    content = content,
                                )
                            }
                        }

                        if (!isExpressive) {
                            ProgressiveEdgeBlur(
                                backdrop = innerDialogBackdrop,
                                isTop = true,
                                tintColor = edgeTint,
                                visible = showTopBlur,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(topBlurHeight),
                            )
                            ProgressiveEdgeBlur(
                                backdrop = innerDialogBackdrop,
                                isTop = false,
                                tintColor = edgeTint,
                                visible = showBottomBlur,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(bottomBlurHeight),
                            )
                        }

                        if (title != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .fillMaxWidth()
                                    .onSizeChanged { titleHeightPx = it.height }
                                    .then(if (isExpressive) Modifier.background(edgeTint) else Modifier)
                                    .then(headerDoubleTapModifier),
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = innerHPadding,
                                            end = innerHPadding,
                                            top = innerVPadding,
                                            bottom = 14.dp,
                                        ),
                                )
                                if (isExpressive && showTopBlur) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                        modifier = Modifier.align(Alignment.BottomCenter),
                                    )
                                }
                            }
                        } else if (showTopBlur) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(if (isExpressive) 20.dp else topBlurHeight)
                                    .then(headerDoubleTapModifier),
                            )
                        }
                        if (buttons != null) {
                            CompositionLocalProvider(
                                LocalLiquidBackdrop provides if (isExpressive) null else if (canScroll || dialogOverscrollY > 1f) innerDialogBackdrop else backdrop,
                                LocalIsDialogActionBar provides true,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .fillMaxWidth()
                                        .onSizeChanged { buttonsHeightPx = it.height }
                                        .then(if (isExpressive) Modifier.background(edgeTint) else Modifier),
                                ) {
                                    if (isExpressive && showBottomBlur) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                            modifier = Modifier.align(Alignment.TopCenter),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = innerHPadding,
                                                end = innerHPadding,
                                                top = 14.dp,
                                                bottom = innerVPadding,
                                            ),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                        content = buttons,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = innerModifier
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.86f,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                            )
                            .then(
                                if (isLandscape && contentPadding >= 20.dp) {
                                    Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                                } else {
                                    Modifier.padding(contentPadding)
                                }
                            ),
                        content = cardBody,
                    )
                }
            }
            if (isExpressive || isReducedBlur) {
                val m3eShadow = rememberUnclippedShadowElevation(
                    targetElevation = if (isExpressive) 3.dp else 8.dp,
                    alpha = cardAlpha,
                )
                Surface(
                    modifier = cardSizeModifier
                        .then(motionModifier)
                        .then(cardTapModifier),
                    shape = shape,
                    color = if (isExpressive) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else if (isDark) {
                        Color(0xFF262628)
                    } else {
                        Color(0xFFFFFFFF)
                    },
                    border = if (isExpressive) {
                        null
                    } else {
                        BorderStroke(
                            0.75.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.30f),
                        )
                    },
                    shadowElevation = m3eShadow,
                ) {
                    cardInner(Modifier)
                }
            } else {
                val glassLayerTransform: GraphicsLayerScope.() -> Unit = {
                    val currentBp = backProgress.value
                    val backScale = 1f - 0.12f * currentBp
                    scaleX = scale.value * backScale
                    scaleY = scale.value * backScale
                    translationX = direction * 24.dp.toPx() * currentBp
                    translationY = offsetY.value.dp.toPx() + backOffsetY.value
                    transformOrigin = if (currentBp > 0.001f) {
                        TransformOrigin(
                            pivotFractionX = if (backEdge == 0) 0.72f else 0.28f,
                            pivotFractionY = if (hostHeightPx > 0f) (backTouchY / hostHeightPx).coerceIn(0.18f, 0.82f) else 0.5f,
                        )
                    } else {
                        TransformOrigin.Center
                    }
                }
                Box(
                    modifier = cardSizeModifier
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            shape = shape,
                            blurRadius = SaltGlassDefaults.DialogBlurRadius,
                            refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                            refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                            tint = glassTint,
                            chromaticAberration = false,
                            surfaceAlpha = cardAlpha,
                            shadowAlphaScale = (1f - bp).coerceIn(0f, 1f),
                            layerTransform = glassLayerTransform,
                        )
                        .clip(shape)
                        .then(cardTapModifier),
                ) {
                    cardInner(Modifier)
                }
            }
        }
    } else {
        val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.45f)
        val fallbackShadow = rememberUnclippedShadowElevation(
            targetElevation = if (isDark) 12.dp else 8.dp,
            alpha = cardAlpha,
        )
        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = Modifier
                .onSizeChanged { hostHeightPx = it.height.toFloat() }
                .then(if (widthFraction != null) Modifier.fillMaxWidth().padding(horizontal = 16.dp) else Modifier),
            properties = DialogProperties(
                dismissOnBackPress = dismissible,
                dismissOnClickOutside = dismissible,
                usePlatformDefaultWidth = widthFraction == null,
            ),
        ) {
            Surface(
                modifier = motionModifier.then(cardTapModifier),
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.75.dp, borderColor),
                tonalElevation = 0.dp,
                shadowElevation = fallbackShadow,
            ) {
                Column(
                    modifier = Modifier
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                        )
                        .padding(contentPadding),
                    content = cardBody,
                )
            }
        }
    }
}
