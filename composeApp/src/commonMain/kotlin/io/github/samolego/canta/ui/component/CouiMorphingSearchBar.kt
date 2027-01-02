package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.back
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.clear_search
import io.github.samolego.canta.generated.resources.search
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Shared COUI-style asymmetric spring motion controller coordinating a circular search button
 * morphing into a pill search bar + detached cancel capsule while the resting toolbar fades away.
 */
@Stable
class CouiMorphSearchController internal constructor(
    initialActive: Boolean,
    private val scope: CoroutineScope,
) {
    internal val searchProgress = Animatable(if (initialActive) 1f else 0f)
    internal val toolbarAlpha = Animatable(if (initialActive) 0f else 1f)
    internal val backProgress = Animatable(0f)

    private var activeFlag by mutableStateOf(initialActive)
    private var motionJob: Job? = null
    private var backJob: Job? = null

    /** Combined expand fraction in `0f..1f` accounting for active predictive-back pull. */
    val visualProgress: Float
        get() {
            val bp = backProgress.value
            return (searchProgress.value * (1f - 0.42f * bp)).fastCoerceIn(0f, 1f)
        }

    /** Resting toolbar alpha in `0f..1f` accounting for active predictive-back pull. */
    val toolbarVisualAlpha: Float
        get() {
            val bp = backProgress.value
            val ta = toolbarAlpha.value
            return (ta + (1f - ta) * (0.42f * bp)).fastCoerceIn(0f, 1f)
        }

    /** Resting toolbar subtle scale synchronized with COUI collapse/expand rhythm. */
    val toolbarScale: Float
        get() {
            val floor = if (activeFlag) 0.88f else 0.85f
            return lerp(floor, 1f, toolbarVisualAlpha)
        }

    /** True while search is active or still animating back to its resting circle. */
    val isExpandedOrAnimating: Boolean
        get() = activeFlag || searchProgress.value > 0.003f

    internal fun updateTarget(active: Boolean, isExpressive: Boolean) {
        if (activeFlag == active) return
        activeFlag = active
        motionJob?.cancel()
        backJob?.cancel()
        motionJob = scope.launch {
            launch {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f, visibilityThreshold = 0.002f),
                )
            }
            launch {
                searchProgress.animateTo(
                    targetValue = if (active) 1f else 0f,
                    animationSpec = if (active) {
                        spring(
                            dampingRatio = if (isExpressive) 0.78f else 0.80f,
                            stiffness = if (isExpressive) 240f else 210f,
                            visibilityThreshold = 0.001f,
                        )
                    } else {
                        spring(
                            dampingRatio = 0.84f,
                            stiffness = 290f,
                            visibilityThreshold = 0.001f,
                        )
                    },
                )
            }
            launch {
                toolbarAlpha.animateTo(
                    targetValue = if (active) 0f else 1f,
                    animationSpec = if (active) {
                        spring(
                            dampingRatio = 0.90f,
                            stiffness = 420f,
                            visibilityThreshold = 0.002f,
                        )
                    } else {
                        spring(
                            dampingRatio = 0.84f,
                            stiffness = 240f,
                            visibilityThreshold = 0.002f,
                        )
                    },
                )
            }
        }
    }

    internal fun onPredictiveBackProgress(progress: Float) {
        backJob?.cancel()
        val clamped = progress.coerceIn(0f, 1f)
        backJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            backProgress.snapTo(clamped)
        }
    }

    internal fun onPredictiveBackCancel(isExpressive: Boolean) {
        backJob?.cancel()
        backJob = scope.launch {
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (isExpressive) {
                    ExpressiveMotion.SpatialSpring
                } else {
                    spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
                },
            )
        }
    }

    /** Atomically commits the pulled visual frame before collapsing so zero jump frame occurs. */
    internal fun preparePredictiveBackCommit() {
        val committedProgress = visualProgress
        val committedToolbarAlpha = toolbarVisualAlpha
        motionJob?.cancel()
        backJob?.cancel()
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            searchProgress.snapTo(committedProgress)
            toolbarAlpha.snapTo(committedToolbarAlpha)
            backProgress.snapTo(0f)
        }
    }
}

/** Remembers and drives a [CouiMorphSearchController] synchronized with [active]. */
@Composable
fun rememberCouiMorphSearchController(
    active: Boolean,
    isExpressive: Boolean = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE,
): CouiMorphSearchController {
    val scope = rememberCoroutineScope()
    val controller = remember(scope) { CouiMorphSearchController(initialActive = active, scope = scope) }
    LaunchedEffect(active, isExpressive) {
        controller.updateTarget(active = active, isExpressive = isExpressive)
    }
    return controller
}

/**
 * COUI-style morphing search pair:
 * - At rest, renders as a circular search button flush with the end edge (zero pointer blocking on the left).
 * - When expanded, the circle stretches smoothly leftward into a full pill input while a detached
 *   cancel capsule emerges on the right, using a stable 2-child [Layout] so focus & IME stay unbroken.
 */
@Composable
fun CouiMorphingSearchPair(
    query: String,
    onQueryChange: (String) -> Unit,
    active: Boolean,
    onActiveChange: (Boolean) -> Unit,
    controller: CouiMorphSearchController,
    placeholder: String,
    backdrop: Backdrop?,
    collapsedWidth: Dp,
    collapsedHeight: Dp,
    expandedHeight: Dp,
    modifier: Modifier = Modifier,
    gap: Dp = 10.dp,
    collapsedIconSize: Dp = 22.dp,
    expandedIconSize: Dp = 19.dp,
    shadowRadius: Dp = 18.dp,
    shadowOffsetY: Dp = 5.dp,
    predictiveBackEnabled: Boolean = true,
    onDismissComplete: () -> Unit = {},
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val useGlass = !isExpressive && backdrop != null && !isReducedBlur
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val animationScope = rememberCoroutineScope()

    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    val currentOnActiveChange by rememberUpdatedState(onActiveChange)
    val currentOnDismissComplete by rememberUpdatedState(onDismissComplete)

    var inputFocused by remember { mutableStateOf(false) }

    val collapseSearch: (Boolean) -> Unit = { fromPredictiveBack ->
        if (fromPredictiveBack) {
            controller.preparePredictiveBackCommit()
        }
        focusManager.clearFocus()
        keyboardController?.hide()
        currentOnQueryChange("")
        currentOnActiveChange(false)
        currentOnDismissComplete()
    }

    PlatformPredictiveBackHandler(
        enabled = active && predictiveBackEnabled,
        onProgress = { progress, _ -> controller.onPredictiveBackProgress(progress) },
        onCancel = { controller.onPredictiveBackCancel(isExpressive) },
        onBack = { collapseSearch(true) },
    )

    LaunchedEffect(active) {
        if (active) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    ClearFocusOnImeDismissEffect(isFocused = active && inputFocused)

    val searchLabel = stringResource(Res.string.search)
    val backLabel = stringResource(Res.string.back)
    val cancelLabel = stringResource(Res.string.cancel)
    val clearLabel = stringResource(Res.string.clear_search)

    val collapsedWidthPx = with(density) { collapsedWidth.toPx() }
    val collapsedHeightPx = with(density) { collapsedHeight.toPx() }
    val expandedHeightPx = with(density) { expandedHeight.toPx() }
    val gapPx = with(density) { gap.toPx() }
    val maxActionWidthPx = with(density) { 132.dp.toPx() }

    val inputInteraction = remember { MutableInteractionSource() }
    val inputPressed by inputInteraction.collectIsPressedAsState()
    val cancelInteraction = remember { MutableInteractionSource() }
    val inputHighlight = if (!isExpressive) {
        remember(animationScope) {
            LiquidInteractiveHighlight(animationScope = animationScope)
        }
    } else {
        null
    }
    val cancelHighlight = if (!isExpressive) {
        remember(animationScope) {
            LiquidInteractiveHighlight(animationScope = animationScope)
        }
    } else {
        null
    }

    val inputRestPressScale by animateFloatAsState(
        targetValue = if (!active && inputPressed) 0.92f else 1f,
        animationSpec = ExpressiveMotion.SpatialSpring,
        label = "couiInputRestScale",
    )

    val searchFieldState = rememberSyncedTextFieldState(query) { currentOnQueryChange(it) }

    // Stable ref updated in measure pass to avoid mutating Compose state during measure.
    val finalInputWidthPxRef = remember { intArrayOf(0) }

    val fNow = controller.visualProgress
    val actionAlphaNow = ((fNow - 0.08f) / 0.32f).fastCoerceIn(0f, 1f)
    val actionTextAlphaNow = ((fNow - 0.18f) / 0.55f).fastCoerceIn(0f, 1f)
    val inputContentAlphaNow = ((fNow - 0.18f) / 0.60f).fastCoerceIn(0f, 1f)

    Layout(
        modifier = modifier,
        content = {
            // Child 0: Detached Cancel capsule pill (Liquid Glass only; MD3/M3E uses leading back arrow).
            if (isExpressive) {
                Box(modifier = Modifier)
            } else {
                val cancelHighlightRef = checkNotNull(cancelHighlight)
                val cancelTransform: GraphicsLayerScope.() -> Unit = {
                    val f = controller.visualProgress
                    val s = lerp(0.55f, 1f, f)
                    val offset = cancelHighlightRef.offset
                    val p = cancelHighlightRef.pressProgress
                    val maxOffset = 14.dp.toPx().coerceAtLeast(1f)
                    translationX = maxOffset * tanh(0.08f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.08f * offset.y / maxOffset)
                    val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
                    val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
                    scaleX = s * (1f + 0.035f * p + 0.018f * normX - 0.005f * normY)
                    scaleY = s * (1f + 0.035f * p + 0.018f * normY - 0.005f * normX)
                }
                Box(
                    modifier = Modifier
                        .height(expandedHeight)
                        .widthIn(min = expandedHeight)
                        .then(if (active) cancelHighlightRef.gestureModifier else Modifier)
                        .then(if (!useGlass) Modifier.graphicsLayer(cancelTransform) else Modifier)
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            shape = CAPSULE_SHAPE,
                            blurRadius = SaltGlassDefaults.RegularBlurRadius,
                            refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                            refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                            chromaticAberration = false,
                            surfaceAlpha = actionAlphaNow,
                            shadowRadius = shadowRadius,
                            shadowOffsetY = shadowOffsetY,
                            layerTransform = cancelTransform,
                        )
                        .clip(CAPSULE_SHAPE)
                        .then(cancelHighlightRef.modifier)
                        .then(if (!active) Modifier.clearAndSetSemantics {} else Modifier)
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = null,
                            enabled = active,
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                collapseSearch(false)
                            },
                        )
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = cancelLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alpha(if (useGlass) actionTextAlphaNow else actionTextAlphaNow * actionAlphaNow),
                    )
                }
            }

            // Child 1: Morphing Input capsule (starts as resting circle, expands leftward).
            val inputTransform: GraphicsLayerScope.() -> Unit = {
                if (isExpressive) {
                    scaleX = inputRestPressScale
                    scaleY = inputRestPressScale
                } else {
                    val inputHighlightRef = checkNotNull(inputHighlight)
                    val offset = inputHighlightRef.offset
                    val p = inputHighlightRef.pressProgress
                    val maxOffset = 14.dp.toPx().coerceAtLeast(1f)
                    val dragFactor = if (active) 0.05f else 0.12f
                    translationX = maxOffset * tanh(dragFactor * offset.x / maxOffset)
                    translationY = maxOffset * tanh(dragFactor * offset.y / maxOffset)
                    val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
                    val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
                    val pressBoost = if (active) 0.02f else 0.04f
                    scaleX = 1f + pressBoost * p + 0.018f * normX - 0.005f * normY
                    scaleY = 1f + pressBoost * p + 0.018f * normY - 0.005f * normX
                }
            }
            val inputContent: @Composable () -> Unit = {
                // Inner Layout measures Row at final expanded width so text/placeholder never wrap during spring bounce.
                Layout(
                    content = {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val clampedF = fNow.fastCoerceIn(0f, 1f)
                            val iconSizeDp = lerpDp(collapsedIconSize, expandedIconSize, clampedF)
                            if (isExpressive) {
                                val leadingBoxSize = 36.dp
                                val restingIconOffset = ((collapsedWidth - leadingBoxSize) / 2f).coerceAtLeast(0.dp)
                                val iconStartDp = lerpDp(restingIconOffset, 6.dp, clampedF).coerceAtLeast(0.dp)
                                val backIconAlpha = ((clampedF - 0.35f) / 0.45f).fastCoerceIn(0f, 1f)
                                val searchIconAlpha = (1f - clampedF / 0.55f).fastCoerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .padding(start = iconStartDp)
                                        .size(leadingBoxSize)
                                        .clip(CircleShape)
                                        .then(
                                            if (active) {
                                                Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = LocalIndication.current,
                                                    role = Role.Button,
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        collapseSearch(false)
                                                    },
                                                )
                                            } else {
                                                Modifier
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (searchIconAlpha > 0.01f) {
                                        Icon(
                                            imageVector = CantaIcons.Search,
                                            contentDescription = if (active) null else searchLabel,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer {
                                                    alpha = searchIconAlpha
                                                    val s = lerp(0.7f, 1f, searchIconAlpha)
                                                    scaleX = s
                                                    scaleY = s
                                                },
                                        )
                                    }
                                    if (backIconAlpha > 0.01f) {
                                        Icon(
                                            imageVector = CantaIcons.ArrowBack,
                                            contentDescription = if (active) backLabel else null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer {
                                                    alpha = backIconAlpha
                                                    val s = lerp(0.7f, 1f, backIconAlpha)
                                                    scaleX = s
                                                    scaleY = s
                                                },
                                        )
                                    }
                                }
                            } else {
                                val restingIconOffset = ((collapsedWidth - collapsedIconSize) / 2f).coerceAtLeast(0.dp)
                                val iconStartDp = lerpDp(restingIconOffset, 14.dp, clampedF).coerceAtLeast(0.dp)
                                Box(
                                    modifier = Modifier
                                        .padding(start = iconStartDp)
                                        .size(iconSizeDp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = CantaIcons.Search,
                                        contentDescription = if (active) null else searchLabel,
                                        tint = if (active) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.size(iconSizeDp),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(
                                        start = if (isExpressive) 6.dp else 8.dp,
                                        end = if (query.isNotEmpty()) 4.dp else 14.dp,
                                    )
                                    .alpha(inputContentAlphaNow)
                                    .then(if (!active) Modifier.clearAndSetSemantics {} else Modifier),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = placeholder,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    state = searchFieldState,
                                    enabled = active,
                                    lineLimits = TextFieldLineLimits.SingleLine,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    onKeyboardAction = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .onFocusChanged { inputFocused = it.isFocused }
                                        .semantics { contentDescription = placeholder },
                                )
                            }

                            if (active && query.isNotEmpty()) {
                                SearchClearIconButton(
                                    contentDescription = clearLabel,
                                    isExpressive = isExpressive,
                                    isDark = isDark,
                                    onClick = { currentOnQueryChange("") },
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .alpha(inputContentAlphaNow),
                                )
                            }
                        }
                    },
                ) { measurables, constraints ->
                    val targetW = finalInputWidthPxRef[0].coerceAtLeast(constraints.maxWidth)
                    val child = measurables.single().measure(Constraints.fixed(targetW, constraints.maxHeight))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        val x = if (rtl) constraints.maxWidth - child.width else 0
                        child.place(x, 0)
                    }
                }
            }

            if (isExpressive) {
                val md3Shape = if (active) CAPSULE_SHAPE else CircleShape
                val md3ContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    .copy(alpha = fNow.fastCoerceIn(0f, 1f))
                Surface(
                    modifier = Modifier
                        .graphicsLayer(inputTransform)
                        .clip(md3Shape)
                        .then(
                            if (!active) {
                                Modifier.clickable(
                                    interactionSource = inputInteraction,
                                    indication = LocalIndication.current,
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnActiveChange(true)
                                    },
                                )
                            } else {
                                Modifier
                            },
                        ),
                    shape = md3Shape,
                    color = md3ContainerColor,
                    shadowElevation = 0.dp,
                ) {
                    inputContent()
                }
            } else {
                val inputHighlightRef = checkNotNull(inputHighlight)
                Box(
                    modifier = Modifier
                        .then(inputHighlightRef.gestureModifier)
                        .then(if (!useGlass) Modifier.graphicsLayer(inputTransform) else Modifier)
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            shape = CAPSULE_SHAPE,
                            blurRadius = SaltGlassDefaults.RegularBlurRadius,
                            refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                            refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                            chromaticAberration = false,
                            surfaceAlpha = 1f,
                            shadowRadius = shadowRadius,
                            shadowOffsetY = shadowOffsetY,
                            layerTransform = inputTransform,
                        )
                        .clip(CAPSULE_SHAPE)
                        .then(inputHighlightRef.modifier)
                        .then(
                            if (!active) {
                                Modifier.clickable(
                                    interactionSource = inputInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnActiveChange(true)
                                    },
                                )
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    inputContent()
                }
            }
        },
    ) { measurables, constraints ->
        val maxWidthPx = constraints.maxWidth.coerceAtLeast(1)
        val layoutHeightPx = maxOf(
            constraints.minHeight,
            collapsedHeightPx.roundToInt(),
            expandedHeightPx.roundToInt(),
        )
        val f = controller.visualProgress.coerceIn(0f, 1f)
        val currentHeightPx = lerp(collapsedHeightPx, expandedHeightPx, f).roundToInt().coerceAtLeast(1)

        val cancelPlaceable = if (isExpressive) {
            measurables[0].measure(Constraints.fixed(0, 0))
        } else {
            val actionWidthLimit = min(
                maxActionWidthPx.roundToInt(),
                (maxWidthPx * 0.34f).roundToInt(),
            ).coerceAtLeast(expandedHeightPx.roundToInt())
            measurables[0].measure(
                Constraints(
                    minWidth = expandedHeightPx.roundToInt().coerceAtMost(actionWidthLimit),
                    maxWidth = actionWidthLimit,
                    minHeight = expandedHeightPx.roundToInt(),
                    maxHeight = expandedHeightPx.roundToInt(),
                ),
            )
        }
        val finalInputWidthPx = if (isExpressive) {
            maxWidthPx
        } else {
            val effectiveGap = min(gapPx, (maxWidthPx - cancelPlaceable.width - collapsedWidthPx).coerceAtLeast(0f))
            (maxWidthPx - cancelPlaceable.width - effectiveGap).roundToInt()
                .coerceAtLeast(collapsedWidthPx.roundToInt())
                .coerceAtMost(maxWidthPx)
        }
        finalInputWidthPxRef[0] = finalInputWidthPx

        val inputLeftLtr = lerp(maxWidthPx - collapsedWidthPx, 0f, f)
        val inputRightLtr = lerp(maxWidthPx.toFloat(), finalInputWidthPx.toFloat(), f)
        val inputWidthPx = (inputRightLtr - inputLeftLtr).roundToInt()
            .coerceIn(collapsedWidthPx.roundToInt().coerceAtMost(maxWidthPx), maxWidthPx)

        val actionCenterLtr = lerp(
            maxWidthPx - collapsedWidthPx * 0.5f,
            maxWidthPx - cancelPlaceable.width * 0.5f,
            f,
        )
        val actionLeftLtr = actionCenterLtr - cancelPlaceable.width * 0.5f

        val inputX = if (rtl) (maxWidthPx - inputLeftLtr - inputWidthPx).roundToInt() else inputLeftLtr.roundToInt()
        val actionX = if (rtl) (maxWidthPx - actionLeftLtr - cancelPlaceable.width).roundToInt() else actionLeftLtr.roundToInt()

        val inputPlaceable = measurables[1].measure(Constraints.fixed(inputWidthPx, currentHeightPx))
        val inputY = (layoutHeightPx - inputPlaceable.height) / 2
        val cancelY = (layoutHeightPx - cancelPlaceable.height) / 2

        val showCancel = !isExpressive && ((f - 0.08f) / 0.32f) > 0.01f
        layout(maxWidthPx, layoutHeightPx) {
            if (showCancel) {
                cancelPlaceable.place(actionX, cancelY, zIndex = if (active) 1f else 0f)
            }
            inputPlaceable.place(inputX, inputY, zIndex = if (active) 2f else 1f)
        }
    }
}

/**
 * Shared spring motion controller for [CouiInlineSearchBar] so predictive-back
 * commits atomically snap `cancelAnim` to the pulled visual frame before clearing
 * `backProgress`, eliminating any 1-frame rebound.
 */
@Stable
class CouiInlineSearchController internal constructor(
    initialActive: Boolean,
    private val scope: CoroutineScope,
) {
    internal val cancelAnim = Animatable(if (initialActive) 1f else 0f)
    internal val backProgress = Animatable(0f)

    private var activeFlag by mutableStateOf(initialActive)
    private var motionJob: Job? = null
    private var backJob: Job? = null

    val effectiveCancel: Float
        get() = (cancelAnim.value * (1f - 0.55f * backProgress.value.fastCoerceIn(0f, 1f))).fastCoerceIn(0f, 1f)

    internal fun updateTarget(active: Boolean, isExpressive: Boolean) {
        if (activeFlag == active) return
        activeFlag = active
        motionJob?.cancel()
        backJob?.cancel()
        motionJob = scope.launch {
            launch {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f, visibilityThreshold = 0.002f),
                )
            }
            launch {
                cancelAnim.animateTo(
                    targetValue = if (active) 1f else 0f,
                    animationSpec = if (active) {
                        spring(
                            dampingRatio = if (isExpressive) 0.78f else 0.80f,
                            stiffness = if (isExpressive) 260f else 240f,
                            visibilityThreshold = 0.001f,
                        )
                    } else {
                        spring(
                            dampingRatio = 0.84f,
                            stiffness = 300f,
                            visibilityThreshold = 0.001f,
                        )
                    },
                )
            }
        }
    }

    internal fun onPredictiveBackProgress(progress: Float) {
        backJob?.cancel()
        val clamped = progress.coerceIn(0f, 1f)
        backJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            backProgress.snapTo(clamped)
        }
    }

    internal fun onPredictiveBackCancel() {
        backJob?.cancel()
        backJob = scope.launch {
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    /** Atomically commits the pulled visual frame so collapsing never rebounds. */
    internal fun preparePredictiveBackCommit() {
        val committed = effectiveCancel
        motionJob?.cancel()
        backJob?.cancel()
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            cancelAnim.snapTo(committed)
            backProgress.snapTo(0f)
        }
    }
}

/** Remembers and drives a [CouiInlineSearchController] synchronized with [active]. */
@Composable
fun rememberCouiInlineSearchController(
    active: Boolean,
    isExpressive: Boolean = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE,
): CouiInlineSearchController {
    val scope = rememberCoroutineScope()
    val controller = remember(scope) { CouiInlineSearchController(initialActive = active, scope = scope) }
    LaunchedEffect(active, isExpressive) {
        controller.updateTarget(active = active, isExpressive = isExpressive)
    }
    return controller
}

/**
 * Always-visible inline search bar with COUI-style detaching cancel capsule pill.
 * Used by the home top bar (landscape Liquid Glass & portrait/landscape Material 3 Expressive).
 */
@Composable
fun CouiInlineSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    focused: Boolean,
    onFocusedChange: (Boolean) -> Unit,
    onCancel: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    gap: Dp = 10.dp,
    showCancel: Boolean = focused || query.isNotEmpty(),
    predictiveBackProgress: Float = 0f,
    predictiveBackEdge: Int = 0,
    controller: CouiInlineSearchController? = null,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val useGlass = !isExpressive && backdrop != null && !isReducedBlur
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val animationScope = rememberCoroutineScope()

    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    val currentOnCancel by rememberUpdatedState(onCancel)

    val fallbackCancelAnim = remember { Animatable(if (showCancel) 1f else 0f) }
    val fallbackLastCancelRef = remember { floatArrayOf(if (showCancel) 1f else 0f) }
    if (controller == null) {
        LaunchedEffect(showCancel, isExpressive) {
            if (showCancel) {
                fallbackCancelAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = if (isExpressive) 0.78f else 0.80f,
                        stiffness = if (isExpressive) 260f else 240f,
                        visibilityThreshold = 0.001f,
                    ),
                )
            } else {
                val committed = minOf(fallbackCancelAnim.value, fallbackLastCancelRef[0])
                if (committed != fallbackCancelAnim.value) {
                    fallbackCancelAnim.snapTo(committed)
                }
                fallbackCancelAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = 300f,
                        visibilityThreshold = 0.001f,
                    ),
                )
            }
        }
    }
    val cancelExpandProgress = if (controller != null) {
        controller.effectiveCancel
    } else {
        val v = (fallbackCancelAnim.value * (1f - 0.55f * predictiveBackProgress.fastCoerceIn(0f, 1f)))
            .fastCoerceIn(0f, 1f)
        fallbackLastCancelRef[0] = v
        v
    }

    val backLabel = stringResource(Res.string.back)
    val cancelLabel = stringResource(Res.string.cancel)
    val clearLabel = stringResource(Res.string.clear_search)
    val heightPx = with(density) { height.toPx() }
    val gapPx = with(density) { gap.toPx() }
    val maxActionWidthPx = with(density) { 120.dp.toPx() }

    val inputHighlight = if (!isExpressive) {
        remember(animationScope) {
            LiquidInteractiveHighlight(animationScope = animationScope)
        }
    } else {
        null
    }
    val cancelHighlight = if (!isExpressive) {
        remember(animationScope) {
            LiquidInteractiveHighlight(animationScope = animationScope)
        }
    } else {
        null
    }
    val cancelInteraction = remember { MutableInteractionSource() }
    val searchBg by animateColorAsState(
        targetValue = if (isExpressive && (focused || showCancel)) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else if (isExpressive) {
            cantaExpressiveCardColor()
        } else {
            Color.Unspecified
        },
        animationSpec = tween(durationMillis = 160),
        label = "couiInlineSearchBg",
    )

    val searchFieldState = rememberSyncedTextFieldState(query) { currentOnQueryChange(it) }
    val backDirection = if (predictiveBackEdge == 0) 1f else -1f
    val actionAlphaNow = ((cancelExpandProgress - 0.08f) / 0.35f).fastCoerceIn(0f, 1f)
    val actionTextAlphaNow = ((cancelExpandProgress - 0.16f) / 0.55f).fastCoerceIn(0f, 1f)

    Layout(
        modifier = modifier.height(height),
        content = {
            // Child 0: Detaching Cancel pill (Liquid Glass only; MD3/M3E uses leading back arrow).
            if (isExpressive) {
                Box(modifier = Modifier)
            } else {
                val cancelHighlightRef = checkNotNull(cancelHighlight)
                val cancelTransform: GraphicsLayerScope.() -> Unit = {
                    val f = cancelExpandProgress.fastCoerceIn(0f, 1f)
                    val s = lerp(0.55f, 1f, f)
                    val offset = cancelHighlightRef.offset
                    val p = cancelHighlightRef.pressProgress
                    val maxOffset = 14.dp.toPx().coerceAtLeast(1f)
                    translationX = maxOffset * tanh(0.08f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.08f * offset.y / maxOffset)
                    scaleX = s * (1f + 0.03f * p)
                    scaleY = s * (1f + 0.03f * p)
                }
                Box(
                    modifier = Modifier
                        .height(height)
                        .then(if (showCancel) cancelHighlightRef.gestureModifier else Modifier)
                        .then(if (!useGlass) Modifier.graphicsLayer(cancelTransform) else Modifier)
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            shape = CAPSULE_SHAPE,
                            blurRadius = SaltGlassDefaults.RegularBlurRadius,
                            refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                            refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                            chromaticAberration = false,
                            surfaceAlpha = actionAlphaNow,
                            layerTransform = cancelTransform,
                        )
                        .clip(CAPSULE_SHAPE)
                        .then(cancelHighlightRef.modifier)
                        .then(if (!showCancel) Modifier.clearAndSetSemantics {} else Modifier)
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = null,
                            enabled = showCancel,
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnCancel()
                            },
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = cancelLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alpha(if (useGlass) actionTextAlphaNow else actionTextAlphaNow * actionAlphaNow),
                    )
                }
            }

            // Child 1: Search input pill.
            val inputTransform: GraphicsLayerScope.() -> Unit = {
                val bp = predictiveBackProgress.fastCoerceIn(0f, 1f)
                if (isExpressive) {
                    val baseScale = 1f - 0.04f * bp
                    scaleX = baseScale
                    scaleY = baseScale
                    translationX = backDirection * 12.dp.toPx() * bp
                } else {
                    val inputHighlightRef = checkNotNull(inputHighlight)
                    val offset = inputHighlightRef.offset
                    val p = inputHighlightRef.pressProgress
                    val maxOffset = 14.dp.toPx().coerceAtLeast(1f)
                    translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)
                    val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
                    val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
                    scaleX = 1f + 0.02f * p + 0.014f * normX - 0.004f * normY
                    scaleY = 1f + 0.022f * p + 0.014f * normY - 0.004f * normX
                }
            }
            val rowBody: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = if (isExpressive) 8.dp else 14.dp,
                            end = if (query.isNotEmpty()) 6.dp else 14.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isExpressive) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .then(
                                    if (showCancel) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = LocalIndication.current,
                                            role = Role.Button,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                currentOnCancel()
                                            },
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (showCancel) CantaIcons.ArrowBack else CantaIcons.Search,
                                contentDescription = if (showCancel) backLabel else null,
                                tint = when {
                                    showCancel -> MaterialTheme.colorScheme.onSurface
                                    focused -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = CantaIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = if (isExpressive) 6.dp else 8.dp, end = 4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            state = searchFieldState,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            onKeyboardAction = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { onFocusedChange(it.isFocused) },
                        )
                    }
                    if (query.isNotEmpty()) {
                        SearchClearIconButton(
                            contentDescription = clearLabel,
                            isExpressive = isExpressive,
                            isDark = isDark,
                            onClick = { currentOnQueryChange("") },
                        )
                    }
                }
            }
            if (isExpressive) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                        .graphicsLayer(inputTransform),
                    shape = CAPSULE_SHAPE,
                    color = searchBg,
                    shadowElevation = 0.dp,
                ) {
                    rowBody()
                }
            } else {
                val inputHighlightRef = checkNotNull(inputHighlight)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                        .then(inputHighlightRef.gestureModifier)
                        .then(if (!useGlass) Modifier.graphicsLayer(inputTransform) else Modifier)
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            shape = CAPSULE_SHAPE,
                            blurRadius = SaltGlassDefaults.RegularBlurRadius,
                            refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                            refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                            chromaticAberration = false,
                            surfaceAlpha = 1f,
                            shadowAlphaScale = 1f,
                            layerTransform = inputTransform,
                        )
                        .clip(CAPSULE_SHAPE)
                        .then(inputHighlightRef.modifier),
                ) {
                    rowBody()
                }
            }
        },
    ) { measurables, constraints ->
        val maxWidthPx = constraints.maxWidth.coerceAtLeast(1)
        val layoutHeightPx = heightPx.roundToInt().coerceAtLeast(1)
        val f = cancelExpandProgress.coerceIn(0f, 1f)

        if (isExpressive) {
            measurables[0].measure(Constraints.fixed(0, 0))
            val inputPlaceable = measurables[1].measure(Constraints.fixed(maxWidthPx, layoutHeightPx))
            layout(maxWidthPx, layoutHeightPx) {
                inputPlaceable.place(0, 0, zIndex = 2f)
            }
        } else {
            val actionWidthLimit = min(
                maxActionWidthPx.roundToInt(),
                (maxWidthPx * 0.36f).roundToInt(),
            ).coerceAtLeast(layoutHeightPx)
            val cancelPlaceable = measurables[0].measure(
                Constraints(
                    minWidth = 0,
                    maxWidth = actionWidthLimit,
                    minHeight = layoutHeightPx,
                    maxHeight = layoutHeightPx,
                ),
            )
            val effectiveGap = min(gapPx, (maxWidthPx - cancelPlaceable.width - layoutHeightPx).coerceAtLeast(0).toFloat())
            val inputWidthPx = (maxWidthPx - (cancelPlaceable.width + effectiveGap) * f).roundToInt()
                .coerceIn(layoutHeightPx.coerceAtMost(maxWidthPx), maxWidthPx)
            val inputPlaceable = measurables[1].measure(Constraints.fixed(inputWidthPx, layoutHeightPx))

            val actionCenterLtr = lerp(
                maxWidthPx - layoutHeightPx * 0.5f,
                maxWidthPx - cancelPlaceable.width * 0.5f,
                f,
            )
            val actionLeftLtr = actionCenterLtr - cancelPlaceable.width * 0.5f
            val inputX = if (rtl) maxWidthPx - inputWidthPx else 0
            val actionX = if (rtl) (maxWidthPx - actionLeftLtr - cancelPlaceable.width).roundToInt() else actionLeftLtr.roundToInt()

            layout(maxWidthPx, layoutHeightPx) {
                if (((f - 0.08f) / 0.35f) > 0.01f) {
                    cancelPlaceable.place(actionX, 0, zIndex = if (showCancel) 1f else 0f)
                }
                inputPlaceable.place(inputX, 0, zIndex = 2f)
            }
        }
    }
}

/** Crisp dual-style search clear button avoiding nested circle-inside-circle clutter. */
@Composable
private fun SearchClearIconButton(
    contentDescription: String,
    isExpressive: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = if (isExpressive) LocalIndication.current else null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isExpressive) {
            Icon(
                imageVector = CantaIcons.Close,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF8E8E93).copy(alpha = if (isDark) 0.42f else 0.30f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CantaIcons.Close,
                    contentDescription = contentDescription,
                    tint = if (isDark) Color(0xFFE5E5EA) else Color.White,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}
