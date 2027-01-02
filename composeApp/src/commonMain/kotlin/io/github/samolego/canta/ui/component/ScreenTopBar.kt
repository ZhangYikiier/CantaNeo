package io.github.samolego.canta.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.back
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Dual-style top app bar shared by all secondary screens:
 * - **Liquid Glass**: floating circular back button on the left, centered title,
 *   optional trailing actions on the right (solid opaque backdrop on scroll in power-save mode
 *   unless [showSolidBackgroundInReducedBlur] is false).
 * - **Material 3 Expressive**: borderless tonal top app bar that lifts smoothly to
 *   `surfaceContainerHigh` on scroll, with morphing tonal icon buttons and bold `headlineSmall` title.
 */
@Composable
fun ScreenTopBar(
    onNavigateBack: () -> Unit,
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    containerColor: Color = Color.Unspecified,
    showSolidBackgroundInReducedBlur: Boolean = true,
    maxContentWidth: Dp = Dp.Unspecified,
    canScrollToTop: Boolean = false,
    onScrollToTop: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)
    val currentOnScrollToTop by rememberUpdatedState(onScrollToTop)
    val enableDoubleTapScroll = onScrollToTop != null && canScrollToTop
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    if (isExpressive) {
        val restBg = if (containerColor.isSpecified) containerColor else cantaPageBackgroundColor()
        val scrolledBg = if (restBg == Color.Transparent && !showSolidBackgroundInReducedBlur) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val animatedBg by animateColorAsState(
            targetValue = if (canScrollToTop) scrolledBg else restBg,
            animationSpec = tween(durationMillis = 180),
            label = "expressiveScreenTopBarBg",
        )
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(animatedBg)
                .doubleTapToScrollTop(
                    enabled = enableDoubleTapScroll,
                    consumeSingleTap = true,
                    onScrollToTop = { currentOnScrollToTop?.invoke() },
                )
                .statusBarsPadding()
                .horizontalSafeDrawingPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .then(if (maxContentWidth != Dp.Unspecified) Modifier.widthIn(max = maxContentWidth) else Modifier)
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExpressiveTopBarIconButton(
                        icon = CantaIcons.ArrowBack,
                        contentDescription = stringResource(Res.string.back),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        onClick = { currentOnNavigateBack() },
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .doubleTapToScrollTop(
                                enabled = enableDoubleTapScroll,
                                consumeSingleTap = true,
                                onScrollToTop = { currentOnScrollToTop?.invoke() },
                            ),
                    ) {
                        ProvideTextStyle(
                            MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            title()
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = actions,
                )
            }
        }
        return
    }

    val solidBg = if (containerColor.isSpecified) containerColor else MaterialTheme.colorScheme.surfaceContainerLow
    val useSolidBg = isReducedBlur && showSolidBackgroundInReducedBlur && canScrollToTop
    val animatedGlassBarBg by animateColorAsState(
        targetValue = if (useSolidBg) solidBg else Color.Transparent,
        animationSpec = tween(durationMillis = 160),
        label = "liquidScreenTopBarBg",
    )
    val windowSize = LocalWindowInfo.current.containerSize
    val isLandscape = windowSize.width > windowSize.height

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isReducedBlur && showSolidBackgroundInReducedBlur) Modifier.background(animatedGlassBarBg) else Modifier)
            .doubleTapToScrollTop(
                enabled = enableDoubleTapScroll,
                consumeSingleTap = true,
                onScrollToTop = { currentOnScrollToTop?.invoke() },
            )
            .statusBarsPadding()
            .horizontalSafeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .then(if (maxContentWidth != Dp.Unspecified) Modifier.widthIn(max = maxContentWidth) else Modifier)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ScreenTopBarIconButton(
                        icon = CantaIcons.ArrowBack,
                        contentDescription = stringResource(Res.string.back),
                        backdrop = backdrop,
                        onClick = { currentOnNavigateBack() },
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                            .doubleTapToScrollTop(
                                enabled = enableDoubleTapScroll,
                                consumeSingleTap = true,
                                onScrollToTop = { currentOnScrollToTop?.invoke() },
                            ),
                    ) {
                        ProvideTextStyle(
                            MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) {
                            title()
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = actions,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .then(if (maxContentWidth != Dp.Unspecified) Modifier.widthIn(max = maxContentWidth) else Modifier)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(48.dp),
            ) {
                ScreenTopBarIconButton(
                    icon = CantaIcons.ArrowBack,
                    contentDescription = stringResource(Res.string.back),
                    backdrop = backdrop,
                    onClick = { currentOnNavigateBack() },
                    modifier = Modifier.align(Alignment.CenterStart),
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 60.dp)
                        .doubleTapToScrollTop(
                            enabled = enableDoubleTapScroll,
                            consumeSingleTap = true,
                            onScrollToTop = { currentOnScrollToTop?.invoke() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    ProvideTextStyle(
                        MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        title()
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = actions,
                )
            }
        }
        if (useSolidBg) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.38f),
            )
        }
    }
}

/**
 * Circular dual-style icon button matching [ScreenTopBar]:
 * - **Liquid Glass**: `48.dp` frosted circular glass button with 2D elastic press-and-drag.
 * - **Material 3 Expressive**: `44.dp` borderless morphing tonal icon button.
 */
@Composable
fun ScreenTopBarIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    if (isExpressive) {
        ExpressiveTopBarIconButton(
            icon = icon,
            contentDescription = contentDescription,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = tint,
            onClick = onClick,
            modifier = modifier,
        )
        return
    }
    val animationScope = rememberCoroutineScope()
    val useGlass = backdrop != null && !LocalReducedBlur.current
    val highlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val btnTransform: GraphicsLayerScope.() -> Unit = {
        val offset = highlight.offset
        val p = highlight.pressProgress
        val maxOffset = 14.dp.toPx().coerceAtLeast(1f)
        val dragX = maxOffset * tanh(0.12f * offset.x / maxOffset)
        val dragY = maxOffset * tanh(0.12f * offset.y / maxOffset)
        val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
        val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))

        translationX = dragX
        translationY = dragY
        scaleX = 1f + 0.04f * p + 0.022f * normX - 0.006f * normY
        scaleY = 1f + 0.04f * p + 0.022f * normY - 0.006f * normX
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .then(highlight.gestureModifier)
            .then(if (!useGlass) Modifier.graphicsLayer(btnTransform) else Modifier)
            .liquidGlassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                blurRadius = SaltGlassDefaults.RegularBlurRadius,
                refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                chromaticAberration = false,
                layerTransform = btnTransform,
            )
            .clip(CircleShape)
            .then(highlight.modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun ExpressiveTopBarIconButton(
    icon: ImageVector,
    contentDescription: String?,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 14.dp else 22.dp,
        animationSpec = ExpressiveMotion.SpatialDpSpring,
        label = "expressiveTopBarBtnCorner",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = ExpressiveMotion.SpatialSpring,
        label = "expressiveTopBarBtnScale",
    )
    Surface(
        modifier = modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(corner),
        color = containerColor,
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
