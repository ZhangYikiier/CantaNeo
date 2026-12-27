package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.search
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Portrait bottom dock combining the navigation capsule on the left with a
 * detached `64.dp` circular Search button on the right (matching iOS 26 style).
 * Tapping Search expands the top search bar inside [CantaTopBar] beneath the
 * status bar and top progressive edge blur, keeping the keyboard cleanly resized.
 */
@Composable
fun PortraitBottomDock(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    searchActive: Boolean,
    onSearchClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val useGlass = !isExpressive && backdrop != null && !LocalReducedBlur.current
    val haptic = LocalHapticFeedback.current
    val animationScope = rememberCoroutineScope()
    val searchDesc = stringResource(Res.string.search)
    val iconTint = if (searchActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .horizontalSafeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isExpressive) {
                ExpressiveBottomNavBar(
                    selectedIndex = selectedIndex,
                    onSelect = onSelectTab,
                    modifier = Modifier.weight(1f),
                )
            } else {
                LiquidBottomNavBar(
                    selectedIndex = selectedIndex,
                    onSelect = onSelectTab,
                    backdrop = backdrop,
                    modifier = Modifier.weight(1f),
                )
            }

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
                Surface(
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        },
                    shape = RoundedCornerShape(corner),
                    color = if (searchActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = BorderStroke(
                        0.75.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.30f),
                    ),
                    shadowElevation = if (isDark) 4.dp else 6.dp,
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
                                    onSearchClick()
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CantaIcons.Search,
                            contentDescription = searchDesc,
                            tint = if (searchActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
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
                                onSearchClick()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CantaIcons.Search,
                        contentDescription = searchDesc,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
