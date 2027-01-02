package io.github.samolego.canta.ui.component.fab

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.ExpressiveMotion
import io.github.samolego.canta.ui.component.LiquidGlassFab
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.rememberUnclippedShadowElevation
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.theme.LocalAppUiStyle

/**
 * Dual-style expandable action button:
 * - **Liquid Glass**: floating glass circle that reveals a secondary circular import button.
 * - **Material 3 Expressive**: standard M3E FAB Menu expanding labeled pill actions above
 *   a morphing primary FAB that rotates and turns circular when open.
 */
@Composable
fun ExpandableFAB(
    onBottomClick: () -> Unit,
    bottomDescription: String,
    onTopClick: () -> Unit,
    topDescription: String,
    expandDescription: String,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    var isExpanded by remember { mutableStateOf(false) }
    var collapseBackProgress by remember { mutableFloatStateOf(0f) }

    PlatformPredictiveBackHandler(
        enabled = isExpanded,
        onProgress = { progress, _ -> collapseBackProgress = progress },
        onCancel = { collapseBackProgress = 0f },
        onBack = {
            collapseBackProgress = 0f
            isExpanded = false
        },
    )

    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded) (1f - collapseBackProgress).coerceIn(0f, 1f) else 0f,
        animationSpec = if (isExpressive) {
            ExpressiveMotion.SpatialSpring
        } else {
            spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium)
        },
        label = "expandFabProgress",
    )

    if (isExpressive) {
        val primaryInteraction = remember { MutableInteractionSource() }
        val primaryPressed by primaryInteraction.collectIsPressedAsState()
        val primaryCorner by animateDpAsState(
            targetValue = when {
                isExpanded || primaryPressed -> 28.dp
                else -> 16.dp
            },
            animationSpec = ExpressiveMotion.SpatialDpSpring,
            label = "expressiveFabMenuCorner",
        )
        val primaryBg by animateColorAsState(
            targetValue = if (isExpanded) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            animationSpec = tween(durationMillis = 160),
            label = "expressiveFabMenuBg",
        )
        val primaryFg by animateColorAsState(
            targetValue = if (isExpanded) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            animationSpec = tween(durationMillis = 160),
            label = "expressiveFabMenuFg",
        )
        val primaryScale by animateFloatAsState(
            targetValue = if (primaryPressed) 0.93f else 1f,
            animationSpec = ExpressiveMotion.SpatialSpring,
            label = "expressiveFabMenuScale",
        )
        val primaryShape = RoundedCornerShape(primaryCorner)
        val safeExpandAlpha = expandProgress.coerceIn(0f, 1f)

        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (safeExpandAlpha > 0.005f) {
                ExpressiveFabMenuItem(
                    icon = CantaIcons.Download,
                    label = topDescription,
                    alpha = safeExpandAlpha,
                    onClick = {
                        isExpanded = false
                        onTopClick()
                    },
                    modifier = Modifier.graphicsLayer {
                        val s = lerp(0.82f, 1f, safeExpandAlpha)
                        scaleX = s
                        scaleY = s
                        translationY = 20.dp.toPx() * (1f - safeExpandAlpha)
                    },
                )
                ExpressiveFabMenuItem(
                    icon = CantaIcons.Add,
                    label = bottomDescription,
                    alpha = safeExpandAlpha,
                    onClick = {
                        isExpanded = false
                        onBottomClick()
                    },
                    modifier = Modifier.graphicsLayer {
                        val s = lerp(0.86f, 1f, safeExpandAlpha)
                        scaleX = s
                        scaleY = s
                        translationY = 12.dp.toPx() * (1f - safeExpandAlpha)
                    },
                )
            }

            Surface(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        scaleX = primaryScale
                        scaleY = primaryScale
                    },
                shape = primaryShape,
                color = primaryBg,
                contentColor = primaryFg,
                shadowElevation = rememberUnclippedShadowElevation(5.dp, 1f),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(primaryShape)
                        .clickable(
                            interactionSource = primaryInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = { isExpanded = !isExpanded },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CantaIcons.Add,
                        contentDescription = if (isExpanded) bottomDescription else expandDescription,
                        tint = primaryFg,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { rotationZ = 45f * expandProgress },
                    )
                }
            }
        }
        return
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (expandProgress > 0.005f) {
            LiquidGlassFab(
                icon = CantaIcons.Download,
                contentDescription = topDescription,
                backdrop = backdrop,
                size = 48.dp,
                surfaceAlpha = expandProgress,
                onClick = {
                    onTopClick()
                    isExpanded = false
                },
                modifier = Modifier.graphicsLayer {
                    val s = lerp(0.75f, 1f, expandProgress)
                    scaleX = s
                    scaleY = s
                    translationY = 18.dp.toPx() * (1f - expandProgress)
                },
            )
        }

        LiquidGlassFab(
            icon = CantaIcons.Add,
            contentDescription = if (isExpanded) bottomDescription else expandDescription,
            backdrop = backdrop,
            size = 56.dp,
            iconRotation = 45f * expandProgress,
            onClick = {
                if (isExpanded) {
                    onBottomClick()
                }
                isExpanded = !isExpanded
            },
        )
    }
}

@Composable
private fun ExpressiveFabMenuItem(
    icon: ImageVector,
    label: String,
    alpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shadowElev = rememberUnclippedShadowElevation(3.dp, alpha)
    Surface(
        modifier = modifier
            .height(48.dp)
            .alpha(alpha),
        shape = CAPSULE_SHAPE,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shadowElevation = shadowElev,
    ) {
        Row(
            modifier = Modifier
                .clip(CAPSULE_SHAPE)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}
