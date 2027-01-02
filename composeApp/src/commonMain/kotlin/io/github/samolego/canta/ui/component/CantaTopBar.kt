package io.github.samolego.canta.ui.component

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.clear_search
import io.github.samolego.canta.generated.resources.filter
import io.github.samolego.canta.generated.resources.more_options
import io.github.samolego.canta.generated.resources.search_apps
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Floating clear Liquid Glass top bar.
 * - Left `Canta` capsule supports elastic press-and-drag distortion with specular highlight.
 * - Right 3-icon capsule (Search / Filter / More) supports tap AND press-and-drag droplet lens selection.
 * - Search bar expands smoothly and collapses with live predictive-back tracking.
 */
@Composable
fun CantaTopBar(
    appListViewModel: AppListViewModel,
    onFilterClick: () -> Unit,
    onMoreClick: () -> Unit,
    activeMenuIndex: Int? = null,
    backdrop: Backdrop? = null,
    isLandscape: Boolean = false,
    canScrollToTop: Boolean = false,
    onTitleDoubleTap: () -> Unit = {},
) {
    val currentOnTitleDoubleTap by rememberUpdatedState(onTitleDoubleTap)
    var inlineSearchFocused by remember { mutableStateOf(false) }
    val searchBackProgress = remember { Animatable(0f) }
    var searchBackJob by remember { mutableStateOf<Job?>(null) }
    var searchBackEdge by remember { mutableIntStateOf(0) }
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val capsuleShape = CAPSULE_SHAPE
    val animationScope = rememberCoroutineScope()

    val filterLabel = stringResource(Res.string.filter)
    val moreLabel = stringResource(Res.string.more_options)
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val useGlass = backdrop != null && !LocalReducedBlur.current
    val isImeVisible = if (isLandscape || isExpressive) WindowInsets.ime.getBottom(LocalDensity.current) > 0 else false
    var hadImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isLandscape, isExpressive, inlineSearchFocused, isImeVisible) {
        if ((!isLandscape && !isExpressive) || !inlineSearchFocused) {
            hadImeVisible = false
        } else if (isImeVisible) {
            hadImeVisible = true
        } else if (hadImeVisible) {
            hadImeVisible = false
            focusManager.clearFocus()
        }
    }

    if (isExpressive) {
        ExpressiveTopBarContent(
            appListViewModel = appListViewModel,
            isLandscape = isLandscape,
            inlineSearchFocused = inlineSearchFocused,
            onInlineSearchFocusedChange = { inlineSearchFocused = it },
            activeMenuIndex = activeMenuIndex,
            filterLabel = filterLabel,
            moreLabel = moreLabel,
            onFilterClick = onFilterClick,
            onMoreClick = onMoreClick,
            canScrollToTop = canScrollToTop,
            onTitleDoubleTap = onTitleDoubleTap,
        )
        return
    }

    if (isLandscape) {
        PlatformPredictiveBackHandler(
            enabled = appListViewModel.searchQuery.isNotEmpty(),
            onProgress = { progress, edge ->
                searchBackJob?.cancel()
                val clamped = progress.coerceIn(0f, 1f)
                searchBackJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    searchBackProgress.snapTo(clamped)
                }
                searchBackEdge = edge
            },
            onCancel = {
                searchBackJob?.cancel()
                searchBackJob = animationScope.launch {
                    searchBackProgress.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium))
                }
            },
            onBack = {
                focusManager.clearFocus()
                keyboardController?.hide()
                appListViewModel.searchQuery = ""
                searchBackJob?.cancel()
                searchBackJob = animationScope.launch {
                    searchBackProgress.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium))
                }
            },
        )

        LaunchedEffect(appListViewModel.searchQuery) {
            if (appListViewModel.searchQuery.isEmpty() && searchBackProgress.value > 0f) {
                searchBackJob?.cancel()
                searchBackJob = animationScope.launch {
                    searchBackProgress.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium))
                }
            }
        }

        val titleHighlight = remember(animationScope) {
            LiquidInteractiveHighlight(animationScope = animationScope)
        }
        val searchHighlight = remember(animationScope) {
            LiquidInteractiveHighlight(animationScope = animationScope)
        }
        val landscapeItems = listOf(
            CantaIcons.FilterAlt to filterLabel,
            CantaIcons.MoreVert to moreLabel,
        )
        val landscapeActiveIndex = when (activeMenuIndex) {
            1 -> 0
            2 -> 1
            else -> null
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .doubleTapToScrollTop(
                    enabled = canScrollToTop,
                    consumeSingleTap = true,
                    onScrollToTop = { currentOnTitleDoubleTap() },
                )
                .statusBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val titleTransform: GraphicsLayerScope.() -> Unit = {
                val offset = titleHighlight.offset
                val p = titleHighlight.pressProgress
                val maxOffset = size.minDimension.coerceAtLeast(1f)
                val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
                val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))

                translationX = dragX
                translationY = dragY
                scaleX = 1f + 0.03f * p + 0.020f * normX - 0.006f * normY
                scaleY = 1f + 0.03f * p + 0.020f * normY - 0.006f * normX
            }
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .then(titleHighlight.gestureModifier)
                    .then(if (!useGlass) Modifier.graphicsLayer(titleTransform) else Modifier)
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        shape = capsuleShape,
                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                        chromaticAberration = false,
                        layerTransform = titleTransform,
                    )
                    .clip(capsuleShape)
                    .then(titleHighlight.modifier)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {},
                            onDoubleTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnTitleDoubleTap()
                            },
                        )
                    }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = APP_NAME,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val direction = if (searchBackEdge == 0) 1f else -1f
                val sbp = searchBackProgress.value
                val landscapeSearchTransform: GraphicsLayerScope.() -> Unit = {
                    val offset = searchHighlight.offset
                    val p = searchHighlight.pressProgress
                    val maxOffset = size.minDimension.coerceAtLeast(1f)
                    val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                    val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                    val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
                    val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
                    val currentSbp = searchBackProgress.value
                    val baseScale = 1f - 0.05f * currentSbp

                    translationX = dragX + direction * 14.dp.toPx() * currentSbp
                    translationY = dragY
                    scaleX = baseScale * (1f + 0.02f * p + 0.016f * normX - 0.005f * normY)
                    scaleY = baseScale * (1f + 0.025f * p + 0.016f * normY - 0.005f * normX)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                        .height(44.dp)
                        .then(searchHighlight.gestureModifier)
                        .then(if (!useGlass) Modifier.graphicsLayer(landscapeSearchTransform) else Modifier)
                        .liquidGlassSurface(
                            backdrop = backdrop,
                            shape = capsuleShape,
                            blurRadius = SaltGlassDefaults.RegularBlurRadius,
                            refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                            refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                            chromaticAberration = false,
                            surfaceAlpha = 1f,
                            shadowAlphaScale = (1f - sbp).fastCoerceIn(0f, 1f),
                            layerTransform = landscapeSearchTransform,
                        )
                        .clip(capsuleShape)
                        .then(searchHighlight.modifier)
                        .padding(start = 14.dp, end = if (appListViewModel.searchQuery.isNotEmpty()) 4.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = CantaIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val searchFieldState = rememberSyncedTextFieldState(appListViewModel.searchQuery) {
                        appListViewModel.searchQuery = it
                    }
                    BasicTextField(
                        state = searchFieldState,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(searchFocusRequester)
                            .onFocusChanged { inlineSearchFocused = it.isFocused },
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
                        decorator = { innerTextField ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (appListViewModel.searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(Res.string.search_apps),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                    if (appListViewModel.searchQuery.isNotEmpty()) {
                        IconClickButton(
                            onClick = { appListViewModel.searchQuery = "" },
                            icon = CantaIcons.Clear,
                            contentDescription = stringResource(Res.string.clear_search),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            TopBarDraggableActionsPill(
                items = landscapeItems,
                backdrop = backdrop,
                activeMenuIndex = landscapeActiveIndex,
                pillHeight = 44.dp,
                slotWidth = 46.dp,
                pressedScaleX = 70f / 46f,
                pressedScaleY = 52f / 36f,
                onActionSelected = { index ->
                    when (index) {
                        0 -> onFilterClick()
                        1 -> onMoreClick()
                    }
                },
            )
        }
        return
    }

    // Portrait: floating title capsule + streamlined 2-icon (Filter / More) capsule;
    // Search lives in the detached bottom-right circular button inside PortraitBottomDock.
    val portraitActiveIndex = when (activeMenuIndex) {
        1 -> 0
        2 -> 1
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .doubleTapToScrollTop(
                enabled = canScrollToTop,
                consumeSingleTap = true,
                onScrollToTop = { currentOnTitleDoubleTap() },
            )
            .statusBarsPadding()
            .horizontalSafeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val titleHighlight = remember(animationScope) {
            LiquidInteractiveHighlight(animationScope = animationScope)
        }
        val portraitTitleTransform: GraphicsLayerScope.() -> Unit = {
            val offset = titleHighlight.offset
            val p = titleHighlight.pressProgress
            val maxOffset = size.minDimension.coerceAtLeast(1f)
            val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
            val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
            val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
            val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))

            translationX = dragX
            translationY = dragY
            scaleX = 1f + 0.03f * p + 0.020f * normX - 0.006f * normY
            scaleY = 1f + 0.03f * p + 0.020f * normY - 0.006f * normX
        }
        Box(
            modifier = Modifier
                .height(48.dp)
                .then(titleHighlight.gestureModifier)
                .then(if (!useGlass) Modifier.graphicsLayer(portraitTitleTransform) else Modifier)
                .liquidGlassSurface(
                    backdrop = backdrop,
                    shape = capsuleShape,
                    blurRadius = SaltGlassDefaults.RegularBlurRadius,
                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                    chromaticAberration = false,
                    layerTransform = portraitTitleTransform,
                )
                .clip(capsuleShape)
                .then(titleHighlight.modifier)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {},
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnTitleDoubleTap()
                        },
                    )
                }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = APP_NAME,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        TopBarDraggableActionsPill(
            items = listOf(
                CantaIcons.FilterAlt to filterLabel,
                CantaIcons.MoreVert to moreLabel,
            ),
            backdrop = backdrop,
            activeMenuIndex = portraitActiveIndex,
            pillHeight = 48.dp,
            slotWidth = 48.dp,
            pressedScaleX = 72f / 48f,
            pressedScaleY = 56f / 40f,
            onActionSelected = { index ->
                when (index) {
                    0 -> onFilterClick()
                    1 -> onMoreClick()
                }
            },
        )
    }
}

@Composable
private fun ExpressiveTopBarContent(
    appListViewModel: AppListViewModel,
    isLandscape: Boolean,
    inlineSearchFocused: Boolean,
    onInlineSearchFocusedChange: (Boolean) -> Unit,
    activeMenuIndex: Int?,
    filterLabel: String,
    moreLabel: String,
    onFilterClick: () -> Unit,
    onMoreClick: () -> Unit,
    canScrollToTop: Boolean,
    onTitleDoubleTap: () -> Unit,
) {
    val currentOnTitleDoubleTap by rememberUpdatedState(onTitleDoubleTap)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val searchBackProgress = remember { Animatable(0f) }
    val animationScope = rememberCoroutineScope()
    var searchBackJob by remember { mutableStateOf<Job?>(null) }

    PlatformPredictiveBackHandler(
        enabled = appListViewModel.searchQuery.isNotEmpty() || inlineSearchFocused,
        onProgress = { progress, _ ->
            searchBackJob?.cancel()
            val clamped = progress.coerceIn(0f, 1f)
            searchBackJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                searchBackProgress.snapTo(clamped)
            }
        },
        onCancel = {
            searchBackJob?.cancel()
            searchBackJob = animationScope.launch {
                searchBackProgress.animateTo(0f, ExpressiveMotion.SpatialSpring)
            }
        },
        onBack = {
            focusManager.clearFocus()
            keyboardController?.hide()
            appListViewModel.searchQuery = ""
            searchBackJob?.cancel()
            searchBackJob = animationScope.launch {
                searchBackProgress.animateTo(0f, ExpressiveMotion.SpatialSpring)
            }
        },
    )

    val titleInteraction = remember { MutableInteractionSource() }
    val titlePressed by titleInteraction.collectIsPressedAsState()
    val titleCorner by animateDpAsState(
        targetValue = if (titlePressed) 14.dp else 24.dp,
        animationSpec = ExpressiveMotion.SpatialDpSpring,
        label = "expressiveTitleCorner",
    )
    val titleShape = RoundedCornerShape(titleCorner)
    val barHeight = if (isLandscape) 44.dp else 48.dp

    if (isLandscape) {
        val searchBorderColor = if (inlineSearchFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
        }
        val searchShape = RoundedCornerShape(22.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .doubleTapToScrollTop(
                    enabled = canScrollToTop,
                    consumeSingleTap = true,
                    onScrollToTop = { currentOnTitleDoubleTap() },
                )
                .statusBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .height(barHeight)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = { offset ->
                                val press = PressInteraction.Press(offset)
                                titleInteraction.emit(press)
                                val released = tryAwaitRelease()
                                titleInteraction.emit(
                                    if (released) PressInteraction.Release(press)
                                    else PressInteraction.Cancel(press),
                                )
                            },
                            onTap = {},
                            onDoubleTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnTitleDoubleTap()
                            },
                        )
                    },
                shape = titleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.28f)),
                shadowElevation = if (isDark) 2.dp else 3.dp,
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = APP_NAME,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                        .height(barHeight)
                        .graphicsLayer {
                            val s = 1f - 0.04f * searchBackProgress.value
                            scaleX = s
                            scaleY = s
                        },
                    shape = searchShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(if (inlineSearchFocused) 1.5.dp else 0.5.dp, searchBorderColor),
                    shadowElevation = if (isDark) 2.dp else 3.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = if (appListViewModel.searchQuery.isNotEmpty()) 4.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = CantaIcons.Search,
                            contentDescription = null,
                            tint = if (inlineSearchFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val expressiveSearchFieldState = rememberSyncedTextFieldState(appListViewModel.searchQuery) {
                            appListViewModel.searchQuery = it
                        }
                        BasicTextField(
                            state = expressiveSearchFieldState,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { onInlineSearchFocusedChange(it.isFocused) },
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
                            decorator = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                    if (appListViewModel.searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(Res.string.search_apps),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                        if (appListViewModel.searchQuery.isNotEmpty()) {
                            IconClickButton(
                                onClick = { appListViewModel.searchQuery = "" },
                                icon = CantaIcons.Clear,
                                contentDescription = stringResource(Res.string.clear_search),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            ExpressiveConnectedButtonGroup(
                height = barHeight,
                itemWidth = 46.dp,
                items = listOf(
                    ExpressiveConnectedAction(
                        icon = CantaIcons.FilterAlt,
                        contentDescription = filterLabel,
                        active = activeMenuIndex == 1,
                        onClick = onFilterClick,
                    ),
                    ExpressiveConnectedAction(
                        icon = CantaIcons.MoreVert,
                        contentDescription = moreLabel,
                        active = activeMenuIndex == 2,
                        onClick = onMoreClick,
                    ),
                ),
            )
        }
        return
    }

    // Portrait M3E: signature docked pill Search Bar integrating Search, Filter, and More (from M3E Canvas).
    val searchBorderColor = if (inlineSearchFocused) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.25f else 0.35f)
    }
    Box(
        modifier = modifierSafePortrait(canScrollToTop, currentOnTitleDoubleTap),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .graphicsLayer {
                    val s = 1f - 0.03f * searchBackProgress.value
                    scaleX = s
                    scaleY = s
                },
            shape = CAPSULE_SHAPE,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(if (inlineSearchFocused) 1.5.dp else 0.5.dp, searchBorderColor),
            tonalElevation = 2.dp,
            shadowElevation = if (isDark) 2.dp else 3.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val showBack = inlineSearchFocused || appListViewModel.searchQuery.isNotEmpty()
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CAPSULE_SHAPE)
                        .clickable {
                            if (showBack) {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                appListViewModel.searchQuery = ""
                            } else {
                                runCatching { searchFocusRequester.requestFocus() }
                                keyboardController?.show()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (showBack) CantaIcons.ArrowBack else CantaIcons.Search,
                        contentDescription = if (showBack) stringResource(Res.string.clear_search) else stringResource(Res.string.search_apps),
                        tint = if (inlineSearchFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                val expressiveSearchFieldState = rememberSyncedTextFieldState(appListViewModel.searchQuery) {
                    appListViewModel.searchQuery = it
                }
                BasicTextField(
                    state = expressiveSearchFieldState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .focusRequester(searchFocusRequester)
                        .onFocusChanged { onInlineSearchFocusedChange(it.isFocused) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                    decorator = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            if (appListViewModel.searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.search_apps),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (appListViewModel.searchQuery.isNotEmpty()) {
                    IconClickButton(
                        onClick = { appListViewModel.searchQuery = "" },
                        icon = CantaIcons.Clear,
                        contentDescription = stringResource(Res.string.clear_search),
                    )
                } else {
                    val filterActive = activeMenuIndex == 1
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CAPSULE_SHAPE)
                            .background(if (filterActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFilterClick()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CantaIcons.FilterAlt,
                            contentDescription = filterLabel,
                            tint = if (filterActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    val moreActive = activeMenuIndex == 2
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CAPSULE_SHAPE)
                            .background(if (moreActive) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMoreClick()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CantaIcons.MoreVert,
                            contentDescription = moreLabel,
                            tint = if (moreActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.modifierSafePortrait(
    canScrollToTop: Boolean,
    onTitleDoubleTap: () -> Unit,
): Modifier = this
    .fillMaxWidth()
    .doubleTapToScrollTop(
        enabled = canScrollToTop,
        consumeSingleTap = true,
        onScrollToTop = onTitleDoubleTap,
    )
    .statusBarsPadding()
    .horizontalSafeDrawingPadding()
    .padding(horizontal = 16.dp, vertical = 6.dp)

@Composable
private fun TopBarDraggableActionsPill(
    items: List<Pair<ImageVector, String>>,
    backdrop: Backdrop?,
    activeMenuIndex: Int?,
    surfaceAlpha: Float = 1f,
    pillHeight: Dp = 48.dp,
    slotWidth: Dp = 48.dp,
    pressedScaleX: Float = 1.50f,
    pressedScaleY: Float = 56f / 40f,
    onActionSelected: (Int) -> Unit,
) {
    val count = items.size
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentColor = MaterialTheme.colorScheme.primary
    val capsuleShape = CAPSULE_SHAPE
    val isReducedBlur = LocalReducedBlur.current
    val isGlassMode = backdrop != null && !isReducedBlur
    val actionsBackdrop = if (isGlassMode) rememberLayerBackdrop() else null
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val haptic = LocalHapticFeedback.current
    val animationScope = rememberCoroutineScope()

    val pad = 4.dp
    val innerHeight = pillHeight - 8.dp
    val pillWidth = slotWidth * count + pad * 2
    val defaultPillWidthPx = with(density) { pillWidth.toPx() }.coerceAtLeast(1f)
    val slotWidthPx = with(density) { slotWidth.toPx() }
    val padPx = with(density) { pad.toPx() }
    val tapSlopPx = with(density) { 10.dp.toPx() }
    var pillWidthPx by remember(defaultPillWidthPx) { mutableFloatStateOf(defaultPillWidthPx) }
    var lastHapticSlot by remember { mutableIntStateOf(activeMenuIndex ?: -1) }
    val overPullX = remember { Animatable(0f) }
    var overPullJob by remember { mutableStateOf<Job?>(null) }

    fun fingerToSlot(x: Float): Float {
        val raw = (x - padPx) / slotWidthPx - 0.5f
        val mapped = if (isLtr) raw else (count - 1) - raw
        return mapped.fastCoerceIn(0f, (count - 1).toFloat())
    }

    val drag = remember(animationScope, count) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = (activeMenuIndex ?: 0).toFloat(),
            valueRange = 0f..(count - 1).toFloat(),
            initialScale = 1f,
            pressedScaleX = pressedScaleX,
            pressedScaleY = pressedScaleY,
            onDragStarted = { pos ->
                overPullJob?.cancel()
                overPullJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    overPullX.snapTo(0f)
                }
                val target = fingerToSlot(pos.x)
                lastHapticSlot = target.fastRoundToInt()
                if (activeMenuIndex != null) {
                    animateToValue(target)
                } else {
                    snapToValue(target)
                }
            },
            onDrag = { _, pos, _ ->
                val rawOver = when {
                    pos.x < 0f -> pos.x
                    pos.x > pillWidthPx -> pos.x - pillWidthPx
                    else -> 0f
                }
                overPullJob?.cancel()
                overPullJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                    overPullX.snapTo(rawOver)
                }
                val slot = fingerToSlot(pos.x)
                val rounded = slot.fastRoundToInt()
                if (rounded != lastHapticSlot) {
                    lastHapticSlot = rounded
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                updateValue(slot)
            },
            onDragStopped = { totalDrag, tapPosition ->
                overPullJob?.cancel()
                overPullJob = animationScope.launch {
                    overPullX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 420f))
                }
                val targetIndex = if (abs(totalDrag.x) < tapSlopPx) {
                    val raw = if (isLtr) {
                        (tapPosition.x - padPx) / slotWidthPx
                    } else {
                        count - (tapPosition.x - padPx) / slotWidthPx
                    }
                    raw.toInt().fastCoerceIn(0, count - 1)
                } else {
                    targetValue.fastRoundToInt().fastCoerceIn(0, count - 1)
                }
                lastHapticSlot = targetIndex
                animateToValue(targetIndex.toFloat())
                onActionSelected(targetIndex)
            },
        )
    }
    drag.pressedScaleX = pressedScaleX
    drag.pressedScaleY = pressedScaleY

    LaunchedEffect(activeMenuIndex) {
        if (activeMenuIndex != null) {
            drag.animateToValue(activeMenuIndex.toFloat())
        }
    }

    val actionsHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val dropletProgress = drag.pressProgress
    val clampedSurfaceAlpha = surfaceAlpha.fastCoerceIn(0f, 1f)
    val containerColor = (if (isDark) {
        SaltGlassDefaults.RegularDarkTint
    } else {
        SaltGlassDefaults.RegularLightTint
    }).let { it.copy(alpha = it.alpha * clampedSurfaceAlpha) }

    Box(
        modifier = Modifier
            .width(pillWidth)
            .height(pillHeight)
            .onSizeChanged { pillWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .then(actionsHighlight.gestureModifier)
            .graphicsLayer {
                val offset = actionsHighlight.offset
                val maxOffset = size.minDimension.coerceAtLeast(1f)
                val maxLean = 4.dp.toPx()
                val normSlot = if (count > 1) (drag.value / (count - 1).toFloat()) * 2f - 1f else 0f
                val mappedSlot = if (isLtr) normSlot else -normSlot
                translationX = mappedSlot * drag.pressProgress * maxLean +
                    3.dp.toPx() * tanh(overPullX.value / 36.dp.toPx())
                translationY = maxOffset * tanh(0.06f * offset.y / maxOffset)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Layer 1: Clear Liquid Glass pill housing the 3 top bar icons.
        Row(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassSurface(
                    backdrop = backdrop,
                    shape = capsuleShape,
                    blurRadius = SaltGlassDefaults.RegularBlurRadius,
                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                    chromaticAberration = false,
                    surfaceAlpha = surfaceAlpha,
                )
                .clip(capsuleShape)
                .then(actionsHighlight.modifier)
                .then(drag.modifier)
                .padding(horizontal = pad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, (icon, desc) ->
                val activeIntensity = if (activeMenuIndex != null) {
                    1f
                } else if (!isGlassMode) {
                    dropletProgress
                } else {
                    0f
                }
                val highlightedWeight = (1f - abs(drag.value - index) / 0.65f).fastCoerceIn(0f, 1f) * activeIntensity
                val iconTint = lerpColor(MaterialTheme.colorScheme.onSurface, accentColor, highlightedWeight)
                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = desc,
                        tint = iconTint,
                        modifier = Modifier
                            .size(22.dp)
                            .alpha(surfaceAlpha),
                    )
                }
            }
        }

        val shouldRecordLayer2 = isGlassMode && actionsBackdrop != null && (drag.isInteracting || dropletProgress > 0.005f)
        var layer2Ready by remember { mutableStateOf(false) }
        LaunchedEffect(shouldRecordLayer2) {
            if (shouldRecordLayer2) {
                withFrameNanos { }
                layer2Ready = true
            } else {
                layer2Ready = false
            }
        }
        val combinedBackdrop = if (isGlassMode && actionsBackdrop != null) {
            rememberCombinedBackdrop(backdrop, actionsBackdrop)
        } else {
            null
        }
        val dropletShadowAllowed = clampedSurfaceAlpha >= 0.995f
        val isDropletActive = shouldRecordLayer2 && layer2Ready && dropletProgress > 0.005f

        // Layer 2: zhihu-plus-plus concentric 40dp inner capsule backdrop (4dp top/bottom step-in
        // with crisp Highlight.Default rim) for balanced 8dp crystal margins on all 4 sides.
        if (shouldRecordLayer2) {
            Row(
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .alpha(0f)
                    .layerBackdrop(actionsBackdrop)
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { capsuleShape },
                        effects = {
                            if (clampedSurfaceAlpha > 0.01f) {
                                vibrancy()
                                blur(SaltGlassDefaults.RegularBlurRadius.toPx() * clampedSurfaceAlpha)
                                val lensAlpha = drag.pressProgress * clampedSurfaceAlpha
                                if (lensAlpha > 0.005f) {
                                    lens(
                                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight.toPx() * lensAlpha,
                                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount.toPx() * lensAlpha,
                                        depthEffect = true,
                                        chromaticAberration = false,
                                    )
                                }
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = drag.pressProgress * clampedSurfaceAlpha) },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                    .then(actionsHighlight.modifier)
                    .fillMaxWidth()
                    .height(innerHeight)
                    .padding(horizontal = pad),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val lensIconTint = lerpColor(
                    MaterialTheme.colorScheme.onSurface,
                    accentColor,
                    if (activeMenuIndex != null) 1f else dropletProgress,
                )
                items.forEach { (icon, _) ->
                    val scale = lerp(1f, 1.16f, drag.pressProgress)
                    Box(
                        modifier = Modifier
                            .width(slotWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = lensIconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        // Layer 3: Unified zhihu-plus-plus liquid glass droplet lens.
        if (isDropletActive && combinedBackdrop != null) {
            val lensAlpha = (dropletProgress * clampedSurfaceAlpha).fastCoerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .padding(horizontal = pad)
                    .width(slotWidth)
                    .height(innerHeight)
                    .graphicsLayer {
                        translationX = if (isLtr) {
                            drag.value * slotWidthPx
                        } else {
                            (count - 1 - drag.value) * slotWidthPx
                        }
                    }
                    .drawBackdrop(
                        backdrop = combinedBackdrop,
                        shape = { capsuleShape },
                        effects = {
                            if (lensAlpha > 0.005f) {
                                lens(
                                    refractionHeight = 10f.dp.toPx() * lensAlpha,
                                    refractionAmount = 14f.dp.toPx() * lensAlpha,
                                    chromaticAberration = true,
                                )
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = lensAlpha) },
                        shadow = {
                            if (dropletShadowAllowed && lensAlpha > 0.005f) {
                                Shadow(
                                    radius = 20.dp,
                                    offset = DpOffset(0.dp, 4.dp),
                                    color = Color.Black.copy(alpha = (if (isDark) 0.24f else 0.10f) * lensAlpha),
                                )
                            } else {
                                null
                            }
                        },
                        innerShadow = {
                            InnerShadow(
                                radius = 7.dp * lensAlpha,
                                offset = DpOffset(0.dp, 1.dp),
                                color = Color.Black.copy(alpha = if (isDark) 0.20f else 0.12f),
                                alpha = lensAlpha,
                            )
                        },
                        layerBlock = {
                            if (!dropletShadowAllowed) {
                                alpha = clampedSurfaceAlpha
                            }
                            scaleX = drag.scaleX
                            scaleY = drag.scaleY
                            val velocity = drag.velocity / 10f
                            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val progress = drag.pressProgress
                            if (activeMenuIndex != null) {
                                val restColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                                drawRect(restColor, alpha = (1f - progress).fastCoerceIn(0f, 1f))
                            }
                            drawRect(
                                if (isDark) Color.White.copy(alpha = 0.03f * progress)
                                else Color.Black.copy(alpha = 0.03f * progress),
                            )
                        },
                    ),
            )
        } else if (activeMenuIndex != null) {
            val restColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            val restAlpha = (1f - dropletProgress).fastCoerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .padding(horizontal = pad)
                    .width(slotWidth)
                    .height(innerHeight)
                    .graphicsLayer {
                        translationX = if (isLtr) {
                            drag.value * slotWidthPx
                        } else {
                            (count - 1 - drag.value) * slotWidthPx
                        }
                        alpha = clampedSurfaceAlpha * restAlpha
                    }
                    .clip(capsuleShape)
                    .background(restColor),
            )
        }
    }
}
