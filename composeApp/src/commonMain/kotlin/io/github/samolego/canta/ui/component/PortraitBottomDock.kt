package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.back
import io.github.samolego.canta.generated.resources.clear_search
import io.github.samolego.canta.generated.resources.search
import io.github.samolego.canta.generated.resources.search_apps
import io.github.samolego.canta.ui.icon.CantaIcons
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
 * Portrait bottom dock combining the navigation capsule on the left with a
 * detached `64.dp` circular Search button on the right (matching iOS 26 style).
 * Tapping Search expands smoothly into a full-width bottom search capsule that
 * lifts above the IME and supports live predictive-back dismissal.
 */
@Composable
fun PortraitBottomDock(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    appListViewModel: AppListViewModel,
    searchActive: Boolean,
    onSearchActiveChange: (Boolean) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val useGlass = !isExpressive && backdrop != null && !LocalReducedBlur.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val animationScope = rememberCoroutineScope()

    val searchBackProgress = remember { Animatable(0f) }
    var searchBackJob by remember { mutableStateOf<Job?>(null) }
    var searchBackEdge by remember { mutableIntStateOf(0) }

    PlatformPredictiveBackHandler(
        enabled = searchActive,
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
                searchBackProgress.animateTo(
                    0f,
                    if (isExpressive) ExpressiveMotion.SpatialSpring
                    else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                )
            }
        },
        onBack = {
            focusManager.clearFocus()
            keyboardController?.hide()
            appListViewModel.searchQuery = ""
            onSearchActiveChange(false)
            searchBackJob?.cancel()
            animationScope.launch { searchBackProgress.snapTo(0f) }
        },
    )

    val searchProgress by animateFloatAsState(
        targetValue = if (searchActive) 1f else 0f,
        animationSpec = if (isExpressive) {
            ExpressiveMotion.SpatialSpring
        } else {
            spring(dampingRatio = 0.86f, stiffness = 460f)
        },
        label = "portraitDockSearchProgress",
    )

    LaunchedEffect(searchActive) {
        if (searchActive) {
            searchBackJob?.cancel()
            searchBackProgress.snapTo(0f)
        }
    }
    LaunchedEffect(searchActive, searchProgress <= 0.005f) {
        if (!searchActive && searchProgress <= 0.005f) {
            searchBackJob?.cancel()
            searchBackProgress.snapTo(0f)
        }
    }

    val searchDesc = stringResource(Res.string.search)
    val bottomInsets = if (searchActive || searchProgress > 0.005f) {
        WindowInsets.navigationBars.union(WindowInsets.ime)
    } else {
        WindowInsets.navigationBars
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(bottomInsets)
            .horizontalSafeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (searchProgress < 0.995f) {
                val dockAlpha = (1f - searchProgress).fastCoerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = lerp(1f, 0.94f, searchProgress)
                            scaleX = s
                            scaleY = s
                        },
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isExpressive) {
                        ExpressiveBottomNavBar(
                            selectedIndex = selectedIndex,
                            onSelect = onSelectTab,
                            modifier = Modifier
                                .weight(1f)
                                .alpha(dockAlpha),
                        )
                    } else {
                        LiquidBottomNavBar(
                            selectedIndex = selectedIndex,
                            onSelect = onSelectTab,
                            backdrop = backdrop,
                            modifier = Modifier
                                .weight(1f)
                                .alpha(dockAlpha),
                        )
                    }

                    // Detached 64dp circular Search button aligned flush with the right 16dp edge.
                    if (isExpressive) {
                        val searchInteraction = remember { MutableInteractionSource() }
                        val pressed by searchInteraction.collectIsPressedAsState()
                        val corner by animateDpAsState(
                            targetValue = if (pressed) 20.dp else 32.dp,
                            animationSpec = ExpressiveMotion.SpatialDpSpring,
                            label = "expressiveDockSearchCorner",
                        )
                        val pressScale by animateFloatAsState(
                            targetValue = if (pressed) 0.94f else 1f,
                            animationSpec = ExpressiveMotion.SpatialSpring,
                            label = "expressiveDockSearchScale",
                        )
                        val searchShadow = rememberUnclippedShadowElevation(
                            targetElevation = if (isDark) 4.dp else 6.dp,
                            alpha = dockAlpha,
                        )
                        Surface(
                            modifier = Modifier
                                .size(64.dp)
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                    alpha = dockAlpha
                                },
                            shape = RoundedCornerShape(corner),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                0.75.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.30f),
                            ),
                            shadowElevation = searchShadow,
                            tonalElevation = 3.dp,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = searchInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSearchActiveChange(true)
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = CantaIcons.Search,
                                    contentDescription = searchDesc,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    } else {
                        val searchBtnHighlight = remember(animationScope) {
                            LiquidInteractiveHighlight(animationScope = animationScope)
                        }
                        val searchBtnTransform: GraphicsLayerScope.() -> Unit = {
                            val offset = searchBtnHighlight.offset
                            val p = searchBtnHighlight.pressProgress
                            val maxOffset = size.minDimension.coerceAtLeast(1f)
                            val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                            val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                            val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
                            val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
                            translationX = dragX
                            translationY = dragY
                            scaleX = 1f + 0.04f * p + 0.022f * normX - 0.006f * normY
                            scaleY = 1f + 0.04f * p + 0.022f * normY - 0.006f * normX
                        }
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .then(searchBtnHighlight.gestureModifier)
                                .then(if (!useGlass) Modifier.graphicsLayer(searchBtnTransform) else Modifier)
                                .liquidGlassSurface(
                                    backdrop = backdrop,
                                    shape = CircleShape,
                                    blurRadius = SaltGlassDefaults.RegularBlurRadius,
                                    refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                                    refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                                    chromaticAberration = false,
                                    surfaceAlpha = dockAlpha,
                                    shadowRadius = 18.dp,
                                    shadowOffsetY = 6.dp,
                                    layerTransform = searchBtnTransform,
                                )
                                .clip(CircleShape)
                                .then(searchBtnHighlight.modifier)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSearchActiveChange(true)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = CantaIcons.Search,
                                contentDescription = searchDesc,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(24.dp)
                                    .then(if (!useGlass) Modifier.alpha(dockAlpha) else Modifier),
                            )
                        }
                    }
                }
            }

            if (searchProgress > 0.005f) {
                LaunchedEffect(searchActive) {
                    if (searchActive) {
                        withFrameNanos { }
                        runCatching { searchFocusRequester.requestFocus() }
                        keyboardController?.show()
                    } else {
                        keyboardController?.hide()
                    }
                }
                val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                var hadImeVisible by remember { mutableStateOf(false) }
                LaunchedEffect(searchActive, isImeVisible) {
                    if (!searchActive) {
                        hadImeVisible = false
                    } else if (isImeVisible) {
                        hadImeVisible = true
                    } else if (hadImeVisible) {
                        hadImeVisible = false
                        focusManager.clearFocus()
                    }
                }

                val direction = if (searchBackEdge == 0) 1f else -1f
                val sbp = searchBackProgress.value
                val searchAlpha = (searchProgress * (1f - 0.35f * sbp)).fastCoerceIn(0f, 1f)

                val searchBarBody: @Composable (Modifier) -> Unit = { childAlphaMod ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = childAlphaMod) {
                            IconClickButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    appListViewModel.searchQuery = ""
                                    onSearchActiveChange(false)
                                },
                                icon = CantaIcons.ArrowBack,
                                contentDescription = stringResource(Res.string.back),
                            )
                        }
                        val searchFieldState = rememberSyncedTextFieldState(appListViewModel.searchQuery) {
                            appListViewModel.searchQuery = it
                        }
                        BasicTextField(
                            state = searchFieldState,
                            modifier = Modifier
                                .weight(1f)
                                .then(childAlphaMod)
                                .focusRequester(searchFocusRequester),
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
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (appListViewModel.searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(Res.string.search_apps),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                        Box(modifier = childAlphaMod) {
                            IconClickButton(
                                onClick = {
                                    if (appListViewModel.searchQuery.isNotEmpty()) {
                                        appListViewModel.searchQuery = ""
                                    } else {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onSearchActiveChange(false)
                                    }
                                },
                                icon = CantaIcons.Clear,
                                contentDescription = stringResource(Res.string.clear_search),
                            )
                        }
                    }
                }

                if (isExpressive) {
                    val searchShadow = rememberUnclippedShadowElevation(
                        targetElevation = if (isDark) 4.dp else 6.dp,
                        alpha = searchAlpha,
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .graphicsLayer {
                                val s = lerp(0.94f, 1f, searchProgress) * (1f - 0.05f * sbp)
                                scaleX = s
                                scaleY = s
                                translationX = direction * 18.dp.toPx() * sbp
                                alpha = searchAlpha
                            },
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)),
                        shadowElevation = searchShadow,
                    ) {
                        searchBarBody(Modifier)
                    }
                } else {
                    val searchHighlight = remember(animationScope) {
                        LiquidInteractiveHighlight(animationScope = animationScope)
                    }
                    val searchTransform: GraphicsLayerScope.() -> Unit = {
                        val offset = searchHighlight.offset
                        val p = searchHighlight.pressProgress
                        val maxOffset = size.minDimension.coerceAtLeast(1f)
                        val dragX = maxOffset * tanh(0.06f * offset.x / maxOffset)
                        val dragY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                        val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
                        val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
                        val currentSbp = searchBackProgress.value

                        val baseScale = lerp(0.94f, 1f, searchProgress) * (1f - 0.05f * currentSbp)
                        translationX = dragX + direction * 18.dp.toPx() * currentSbp
                        translationY = dragY
                        scaleX = baseScale * (1f + 0.025f * p + 0.020f * normX - 0.006f * normY)
                        scaleY = baseScale * (1f + 0.03f * p + 0.020f * normY - 0.006f * normX)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .then(searchHighlight.gestureModifier)
                            .then(if (!useGlass) Modifier.graphicsLayer(searchTransform) else Modifier)
                            .liquidGlassSurface(
                                backdrop = backdrop,
                                shape = CAPSULE_SHAPE,
                                blurRadius = SaltGlassDefaults.RegularBlurRadius,
                                refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                                refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                                chromaticAberration = false,
                                surfaceAlpha = searchAlpha,
                                shadowRadius = 18.dp,
                                shadowOffsetY = 6.dp,
                                layerTransform = searchTransform,
                            )
                            .clip(CAPSULE_SHAPE)
                            .then(searchHighlight.modifier),
                    ) {
                        searchBarBody(if (!useGlass) Modifier.alpha(searchAlpha) else Modifier)
                    }
                }
            }
        }
    }
}
