package io.github.samolego.canta.ui.menu

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.material3.Surface
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.only_system
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.ExpandIcon
import io.github.samolego.canta.ui.component.LiquidInteractiveHighlight
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.SaltGlassDefaults
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.component.rememberUnclippedShadowElevation
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import org.jetbrains.compose.resources.stringResource

/**
 * In-window Liquid Glass filter popover anchored below the top-right action pill.
 */
@Composable
fun FiltersMenu(
    showMenu: Boolean,
    onDismiss: () -> Unit,
    appListViewModel: AppListViewModel,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
) {
    var filtersExpanded by remember { mutableStateOf(false) }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val onlySystemLabel = stringResource(Res.string.only_system)
    val toggleSystem = { enabled: Boolean ->
        appListViewModel.onlySystem = enabled
        if (enabled && appListViewModel.selectedFilter == Filter.user) {
            appListViewModel.selectedFilter = Filter.any
        }
    }

    val buildEntries: () -> List<GlassSlidingMenuEntry> = {
        buildList {
            add(
                GlassSlidingMenuEntry(
                    key = "only_system",
                    showDividerBelow = false,
                    onActivate = { toggleSystem(!appListViewModel.onlySystem) },
                ) { isHovered ->
                    GlassFilterChipContent(
                        text = onlySystemLabel,
                        isSelected = appListViewModel.onlySystem,
                        isHovered = isHovered,
                        trailingContent = {
                            Checkbox(
                                checked = appListViewModel.onlySystem,
                                onCheckedChange = null,
                            )
                        },
                    )
                },
            )
            add(
                GlassSlidingMenuEntry(
                    key = "filter_header",
                    showDividerBelow = filtersExpanded,
                    onActivate = { filtersExpanded = !filtersExpanded },
                ) { isHovered ->
                    GlassFilterChipContent(
                        text = appListViewModel.selectedFilter.name,
                        isSelected = filtersExpanded,
                        isHovered = isHovered,
                        trailingContent = { ExpandIcon(filtersExpanded) },
                    )
                },
            )
            if (filtersExpanded) {
                Filter.availableFilters.forEach { filter ->
                    val isSelected = appListViewModel.selectedFilter == filter
                    add(
                        GlassSlidingMenuEntry(
                            key = "filter_${filter.name}",
                            showDividerBelow = false,
                            onActivate = {
                                appListViewModel.selectedFilter = filter
                                if (filter == Filter.user && appListViewModel.onlySystem) {
                                    appListViewModel.onlySystem = false
                                }
                                filtersExpanded = false
                            },
                        ) { isHovered ->
                            GlassFilterChipContent(
                                text = filter.name,
                                isSelected = isSelected,
                                isHovered = isHovered,
                                trailingContent = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = CantaIcons.Check,
                                            contentDescription = null,
                                            tint = if (isExpressive) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        },
                    )
                }
            }
        }
    }

    if (isExpressive) {
        val transition = rememberExpressivePopupTransition(visible = showMenu)
        PlatformPredictiveBackHandler(
            enabled = showMenu,
            onProgress = { progress, _ -> transition.onBackProgress(progress) },
            onCancel = { transition.onBackCancel() },
            onBack = onDismiss,
        )
        if (!transition.isMounted) return

        val entries = buildEntries()
        if (!transition.passTouches) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        val shadowElev = rememberUnclippedShadowElevation(3.dp, transition.effectiveAlpha)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 600.dp
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val maxMenuHeight = (maxHeight - statusBarTop - navBottom - if (isLandscape) 68.dp else 80.dp).coerceAtLeast(140.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .horizontalSafeDrawingPadding()
                    .padding(
                        top = if (isLandscape) 64.dp else 74.dp,
                        end = 16.dp,
                    ),
                contentAlignment = Alignment.TopEnd,
            ) {
                Surface(
                    modifier = Modifier
                        .width(180.dp)
                        .then(if (isLandscape) Modifier.heightIn(max = maxMenuHeight) else Modifier)
                        .expressivePopupTransform(
                            transition = transition,
                            transformOrigin = TransformOrigin(0.80f, 0f),
                        ),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = shadowElev,
                ) {
                    Box(
                        modifier = Modifier
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.84f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                            .then(if (!isLandscape) Modifier.padding(8.dp) else Modifier),
                    ) {
                        if (isLandscape) {
                            GlassScrollableMenuList(
                                entries = entries,
                                verticalSpacing = 3.dp,
                                contentPadding = PaddingValues(8.dp),
                            )
                        } else {
                            GlassSlidingMenuList(
                                entries = entries,
                                verticalSpacing = 3.dp,
                                interactionEnabled = transition.interactionEnabled,
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val transition = rememberCouiPopupTransition(visible = showMenu)
    val density = LocalDensity.current

    PlatformPredictiveBackHandler(
        enabled = showMenu,
        onProgress = { progress, _ ->
            transition.onBackProgress(progress)
        },
        onCancel = { transition.onBackCancel() },
        onBack = onDismiss,
    )

    if (!transition.isMounted) return

    val effectiveAlpha = transition.effectiveAlpha
    val gapPx = with(density) { 8.dp.toPx() }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    val gravityPath = remember(menuSize, gapPx) {
        if (menuSize.height <= 0) {
            CouiBezierGravityPath.Zero
        } else {
            val anchorOffsetFromCenter = Offset(
                x = menuSize.width * (0.80f - 0.5f),
                y = -menuSize.height * 0.5f - gapPx,
            )
            buildCouiGravityPath(anchorOffsetFromCenter)
        }
    }

    if (!transition.passTouches) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 600.dp
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val maxMenuHeight = (maxHeight - statusBarTop - navBottom - if (isLandscape) 68.dp else 80.dp).coerceAtLeast(140.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(
                    top = if (isLandscape) 56.dp else 64.dp,
                    end = 16.dp,
                ),
            contentAlignment = Alignment.TopEnd,
        ) {
        run {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val shape = RoundedCornerShape(22.dp)
            val entries = buildEntries()

            val animationScope = rememberCoroutineScope()
            val useGlass = backdrop != null && !LocalReducedBlur.current
            val menuHighlight = remember(animationScope, isDark) {
                LiquidInteractiveHighlight(
                    animationScope = animationScope,
                    ambientAlpha = 0f,
                    maxHighlightAlpha = if (isDark) 0.10f else 0.04f,
                )
            }

            val menuSizeModifier = Modifier
                .width(180.dp)
                .then(if (isLandscape) Modifier.heightIn(max = maxMenuHeight) else Modifier)
                .onSizeChanged { menuSize = it }
            val menuBody: @Composable () -> Unit = {
                if (isLandscape) {
                    GlassScrollableMenuList(
                        entries = entries,
                        verticalSpacing = 3.dp,
                        contentPadding = PaddingValues(8.dp),
                    )
                } else {
                    GlassSlidingMenuList(
                        entries = entries,
                        verticalSpacing = 3.dp,
                        interactionEnabled = transition.interactionEnabled,
                    )
                }
            }
            val menuLayerTransform = buildLiquidMenuLayerTransform(
                highlight = menuHighlight,
                transition = transition,
                gravityPath = gravityPath,
                restTransformOrigin = TransformOrigin(0.80f, 0f),
                dragEnabled = true,
                animateContainerOnBack = true,
            )
            Box(
                modifier = menuSizeModifier
                    .then(if (transition.interactionEnabled) menuHighlight.gestureModifier else Modifier)
                    .then(if (!useGlass) Modifier.graphicsLayer(menuLayerTransform) else Modifier)
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        shape = shape,
                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                        chromaticAberration = false,
                        surfaceAlpha = effectiveAlpha,
                        layerTransform = menuLayerTransform,
                    )
                    .clip(shape)
                    .then(menuHighlight.modifier)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                    .then(if (!isLandscape) Modifier.padding(8.dp) else Modifier),
            ) {
                Box(modifier = if (!useGlass) Modifier.alpha(effectiveAlpha) else Modifier) {
                    menuBody()
                }
            }
        }
        }
    }
}

@Composable
private fun GlassFilterChipContent(
    text: String,
    isSelected: Boolean,
    isHovered: Boolean,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val chipColor = when {
        isExpressive && isSelected -> MaterialTheme.colorScheme.secondaryContainer
        isExpressive -> Color.Transparent
        isHovered -> Color.Transparent
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f)
        else -> Color.Transparent
    }
    val textColor = when {
        isExpressive && isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(if (isExpressive) RoundedCornerShape(12.dp) else CAPSULE_SHAPE)
            .background(chipColor)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected || isHovered) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            modifier = Modifier.weight(1f),
        )
        trailingContent?.invoke()
    }
}
