package io.github.samolego.canta.ui.component

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.collapse
import io.github.samolego.canta.generated.resources.expand
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

/**
 * Dual-style icon badge:
 * - **Material 3 Expressive**: `40.dp` soft circular tonal container with accent icon.
 * - **Liquid Glass**: `32.dp` iOS-style glossy rounded square with subtle vertical sheen.
 */
@Composable
internal fun SettingIconBadge(
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE

    if (isExpressive) {
        val isDestructive = accentColor == Color(0xFFEF4444)
        val badgeBg = if (isDestructive) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
        val badgeFg = if (isDestructive) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        }
        Box(
            modifier = modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeFg,
                modifier = Modifier.size(21.dp),
            )
        }
    } else {
        val tileShape = RoundedCornerShape(9.dp)
        val sheen = remember(accentColor) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.26f),
                    Color.Transparent,
                ),
            )
        }
        Box(
            modifier = modifier
                .size(32.dp)
                .clip(tileShape)
                .background(accentColor)
                .background(sheen)
                .border(0.5.dp, Color.White.copy(alpha = 0.30f), tileShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Individual Material 3 Expressive segmented setting card whose inner shared corners
 * morph smoothly from `4.dp` to `14.dp` on press.
 */
@Composable
private fun ExpressiveSettingCard(
    position: SettingRowPosition,
    pressed: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val topCorner by animateDpAsState(
        targetValue = when {
            position == SettingRowPosition.SINGLE || position == SettingRowPosition.TOP -> 24.dp
            pressed -> 14.dp
            else -> 4.dp
        },
        animationSpec = ExpressiveMotion.SpatialDpSpring,
        label = "expressiveRowTopCorner",
    )
    val bottomCorner by animateDpAsState(
        targetValue = when {
            position == SettingRowPosition.SINGLE || position == SettingRowPosition.BOTTOM -> 24.dp
            pressed -> 14.dp
            else -> 4.dp
        },
        animationSpec = ExpressiveMotion.SpatialDpSpring,
        label = "expressiveRowBottomCorner",
    )
    val shape = RoundedCornerShape(
        topStart = topCorner,
        topEnd = topCorner,
        bottomStart = bottomCorner,
        bottomEnd = bottomCorner,
    )
    Surface(
        modifier = modifier.fillMaxWidth().clip(shape),
        shape = shape,
        color = cantaExpressiveCardColor(),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        content()
    }
}

/**
 * Optical Liquid Glass toggle switch matching `Kyant0/AndroidLiquidGlass`'s `LiquidToggle`:
 * a `64×28.dp` capsule track with a `40×24.dp` wide white pill thumb that scales up to `1.5x`
 * and morphs into a chromatic-aberration refractive glass lens on press or drag.
 *
 * Uses its own local [rememberLayerBackdrop] + [rememberCanvasBackdrop] so it never
 * self-samples a parent screen's `layerBackdrop`.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentColor = if (isDark) Color(0xFF30D158) else Color(0xFF34C759)
    val trackColor = if (isDark) {
        Color(0xFF787880).copy(alpha = 0.32f)
    } else {
        Color(0xFF787880).copy(alpha = 0.16f)
    }
    val surfaceColor = liquidGlassCardContainerColor()

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val dragWidth = with(density) { 20f.dp.toPx() }
    val tapSlopPx = with(density) { 3.dp.toPx() }
    val animationScope = rememberCoroutineScope()

    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }
    var lastDraggedOn by remember { mutableStateOf(checked) }
    var crossedDuringDrag by remember { mutableStateOf(false) }
    var interactionNonce by remember { mutableIntStateOf(0) }

    val dampedDragAnimation = remember(animationScope, isLtr, dragWidth, tapSlopPx) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = fraction,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScaleX = 1.5f,
            pressedScaleY = 1.5f,
            onDragStarted = {
                lastDraggedOn = fraction >= 0.5f
                crossedDuringDrag = false
            },
            onDrag = { _, _, dragAmount ->
                val delta = dragAmount.x / dragWidth
                fraction = if (isLtr) {
                    (fraction + delta).fastCoerceIn(0f, 1f)
                } else {
                    (fraction - delta).fastCoerceIn(0f, 1f)
                }
                val nowOn = fraction >= 0.5f
                if (nowOn != lastDraggedOn) {
                    lastDraggedOn = nowOn
                    crossedDuringDrag = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                updateValue(fraction)
            },
            onDragStopped = { totalDrag, _ ->
                val nextChecked = if (abs(totalDrag.x) > tapSlopPx) {
                    targetValue >= 0.5f
                } else {
                    !currentChecked
                }
                if (!crossedDuringDrag && nextChecked != currentChecked) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val nextFraction = if (nextChecked) 1f else 0f
                fraction = nextFraction
                animateToValue(nextFraction)
                interactionNonce++
                if (nextChecked != currentChecked) {
                    currentOnCheckedChange(nextChecked)
                }
            },
        )
    }

    LaunchedEffect(checked) {
        val target = if (checked) 1f else 0f
        if (abs(dampedDragAnimation.targetValue - target) > 0.01f) {
            fraction = target
            dampedDragAnimation.animateToValue(target, withPressPulse = true)
        } else {
            fraction = target
        }
    }

    // Reverts the thumb if a requested toggle was rejected externally (e.g. cancelled biometric / no Root).
    LaunchedEffect(interactionNonce) {
        if (interactionNonce > 0) {
            delay(180)
            val expected = if (currentChecked) 1f else 0f
            if (abs(dampedDragAnimation.targetValue - expected) > 0.01f) {
                fraction = expected
                dampedDragAnimation.animateToValue(expected)
            }
        }
    }

    val isReducedBlur = LocalReducedBlur.current
    val surfaceBackdrop = if (isReducedBlur) null else rememberCanvasBackdrop {
        drawRect(surfaceColor)
    }
    val trackBackdrop = if (isReducedBlur) null else rememberLayerBackdrop()
    val scaledTrackBackdrop = if (trackBackdrop != null) {
        rememberBackdrop(trackBackdrop) { drawBackdrop ->
            val progress = dampedDragAnimation.pressProgress
            val sx = lerp(2f / 3f, 0.75f, progress)
            val sy = lerp(0f, 0.75f, progress)
            scale(sx, sy) {
                drawBackdrop()
            }
        }
    } else {
        null
    }
    val combinedBackdrop = if (surfaceBackdrop != null && scaledTrackBackdrop != null) {
        rememberCombinedBackdrop(surfaceBackdrop, scaledTrackBackdrop)
    } else {
        null
    }
    val isThumbGlassActive = combinedBackdrop != null && dampedDragAnimation.pressProgress > 0.005f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .then(if (trackBackdrop != null) Modifier.layerBackdrop(trackBackdrop) else Modifier)
                .clip(CAPSULE_SHAPE)
                .drawBehind {
                    drawRect(lerpColor(trackColor, accentColor, dampedDragAnimation.value))
                }
                .size(64.dp, 28.dp),
        )

        Box(
            modifier = Modifier
                .graphicsLayer {
                    val value = dampedDragAnimation.value
                    val padding = 2f.dp.toPx()
                    translationX = if (isLtr) {
                        lerp(padding, padding + dragWidth, value)
                    } else {
                        lerp(-padding, -(padding + dragWidth), value)
                    }
                }
                .semantics { role = Role.Switch }
                .then(dampedDragAnimation.modifier)
                .size(40.dp, 24.dp),
        ) {
            if (isThumbGlassActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBackdrop(
                            backdrop = combinedBackdrop,
                            shape = { CAPSULE_SHAPE },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                if (progress > 0.005f) {
                                    if (progress < 0.995f) {
                                        blur(8f.dp.toPx() * (1f - progress))
                                    }
                                    lens(
                                        refractionHeight = 5f.dp.toPx() * progress,
                                        refractionAmount = 10f.dp.toPx() * progress,
                                        depthEffect = true,
                                        chromaticAberration = true,
                                    )
                                }
                            },
                            highlight = {
                                val progress = dampedDragAnimation.pressProgress
                                Highlight.Ambient.copy(
                                    width = Highlight.Ambient.width / 1.5f,
                                    blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                                    alpha = progress,
                                )
                            },
                            shadow = {
                                Shadow(
                                    radius = 4.dp,
                                    color = Color.Black.copy(alpha = if (isDark) 0.22f else 0.08f),
                                )
                            },
                            innerShadow = {
                                val progress = dampedDragAnimation.pressProgress
                                InnerShadow(
                                    radius = 4.dp * progress,
                                    alpha = progress,
                                )
                            },
                            layerBlock = {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                                val velocity = dampedDragAnimation.velocity / 50f
                                scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                                scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                            },
                            onDrawSurface = {
                                val progress = dampedDragAnimation.pressProgress
                                drawRect(Color.White.copy(alpha = (1f - progress).fastCoerceIn(0f, 1f)))
                            },
                        ),
                )
            } else {
                val thumbShadowColor = Color.Black.copy(alpha = if (isDark) 0.25f else 0.12f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = 2.dp,
                            shape = CAPSULE_SHAPE,
                            ambientColor = thumbShadowColor,
                            spotColor = thumbShadowColor,
                        )
                        .background(Color.White, CAPSULE_SHAPE),
                )
            }
        }
    }
}

/**
 * A settings-style row supporting both **Liquid Glass** and **Material 3 Expressive**
 * visual identities, with optional leading icon badge, [title], [description], and [trailing].
 */
@Composable
fun SettingsItem(
    title: String,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    position: SettingRowPosition = SettingRowPosition.SINGLE,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = if (isExpressive) null else androidx.compose.foundation.LocalIndication.current,
                            enabled = enabled,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = if (isExpressive) 14.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                SettingIconBadge(
                    icon = icon,
                    accentColor = iconTint,
                    modifier = Modifier.padding(end = if (isExpressive) 14.dp else 12.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            if (trailing != null) {
                Box(modifier = Modifier.padding(start = 10.dp)) { trailing() }
            }
        }
    }

    if (isExpressive) {
        ExpressiveSettingCard(
            position = position,
            pressed = pressed,
            modifier = modifier,
            content = rowContent,
        )
    } else {
        Box(modifier = modifier) {
            rowContent()
        }
    }
}

/** A [SettingsItem] with a style-matched switch; supports dragging the Liquid Glass toggle directly. */
@Composable
fun SwitchSettingsItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    position: SettingRowPosition = SettingRowPosition.SINGLE,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    if (isExpressive) {
        SettingsItem(
            title = title,
            description = description,
            icon = icon,
            iconTint = iconTint,
            position = position,
            modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
            trailing = {
                Switch(
                    checked = checked,
                    onCheckedChange = null,
                    thumbContent = if (checked) {
                        {
                            Icon(
                                imageVector = CantaIcons.Check,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    } else {
                        null
                    },
                )
            },
        )
    } else {
        SettingsItem(
            title = title,
            description = description,
            icon = icon,
            iconTint = iconTint,
            position = position,
            onClick = { onCheckedChange(!checked) },
            trailing = {
                LiquidGlassSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                )
            },
        )
    }
}

/** Smoothly rotating expand/collapse chevron for expandable rows. */
@Composable
fun ExpandIcon(expanded: Boolean) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "expandIconRotation",
    )
    Icon(
        imageVector = CantaIcons.ExpandMore,
        contentDescription = stringResource(if (expanded) Res.string.collapse else Res.string.expand),
        modifier = Modifier.graphicsLayer { rotationZ = rotation },
    )
}

/** Opacity of disabled rows. */
private const val DISABLED_ALPHA = 0.4f

/**
 * Compact dual-style inline action pill shown in a settings row header (e.g. Restore URL).
 * Adapts smoothly to Material 3 Expressive, Liquid Glass (with 2D elastic press-and-drag
 * displacement and localized specular sheen), Light/Dark, Power Save, and landscape.
 */
@Composable
fun SettingInlineActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    if (isExpressive) {
        val pressScale by animateFloatAsState(
            targetValue = if (pressed) 0.95f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "settingInlineActionScale",
        )
        val expressiveCorner by animateDpAsState(
            targetValue = if (pressed) 10.dp else 16.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
            label = "settingInlineActionCorner",
        )
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            modifier = modifier.graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
            shape = RoundedCornerShape(expressiveCorner),
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            interactionSource = interactionSource,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        return
    }

    val containerColor = MaterialTheme.colorScheme.primary.copy(
        alpha = when {
            isReducedBlur && isDark -> 0.20f
            isReducedBlur -> 0.12f
            isDark -> 0.18f
            else -> 0.10f
        },
    )
    val contentColor = MaterialTheme.colorScheme.primary
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.34f else 0.22f)
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) {
        LiquidInteractiveHighlight(animationScope = animationScope)
    }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "settingInlineActionPressScale",
    )
    val buttonTransform: GraphicsLayerScope.() -> Unit = {
        val p = interactiveHighlight.pressProgress
        val offset = interactiveHighlight.offset
        val maxOffset = 10.dp.toPx().coerceAtLeast(1f)
        val dragX = maxOffset * tanh(0.10f * offset.x / maxOffset)
        val dragY = maxOffset * tanh(0.10f * offset.y / maxOffset)
        val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
        val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))

        scaleX = pressScale + 0.025f * p + 0.018f * normX - 0.006f * normY
        scaleY = pressScale + 0.025f * p + 0.018f * normY - 0.006f * normX
        translationX = dragX
        translationY = dragY
    }

    Row(
        modifier = modifier
            .then(interactiveHighlight.gestureModifier)
            .graphicsLayer(buttonTransform)
            .background(containerColor, CAPSULE_SHAPE)
            .border(0.75.dp, borderColor, CAPSULE_SHAPE)
            .clip(CAPSULE_SHAPE)
            .then(if (!isReducedBlur) interactiveHighlight.modifier else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * A settings row with a text field backed by [rememberTextFieldState] so cursor placement
 * and horizontal scroll position stay stable when the soft keyboard opens or resizes.
 * Edits are saved through [onCommit] on keyboard Done, keyboard dismissal, or focus loss.
 */
@Composable
fun SettingsTextItem(
    title: String,
    storedValue: String,
    onCommit: (String) -> Unit,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    position: SettingRowPosition = SettingRowPosition.SINGLE,
    keyboardType: KeyboardType = KeyboardType.Text,
    resetToken: Int = 0,
    imeBottomClearance: Dp = 48.dp,
    headerAction: (@Composable () -> Unit)? = null,
) {
    val textFieldState = rememberTextFieldState(initialText = storedValue, initialSelection = TextRange.Zero)
    val horizontalScrollState = rememberScrollState()
    var isFocused by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var fieldSize by remember { mutableStateOf(IntSize.Zero) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val currentStoredValue by rememberUpdatedState(storedValue)
    val currentOnCommit by rememberUpdatedState(onCommit)
    val commit: () -> Unit = {
        val trimmed = textFieldState.text.toString().trim()
        if (trimmed != currentStoredValue) {
            currentOnCommit(trimmed)
            if (trimmed.isEmpty()) {
                textFieldState.edit {
                    replace(0, length, currentStoredValue)
                    selection = TextRange.Zero
                }
            }
        }
    }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE

    LaunchedEffect(storedValue, resetToken) {
        val current = textFieldState.text.toString()
        if (current != storedValue) {
            textFieldState.edit {
                replace(0, length, storedValue)
                selection = TextRange.Zero
            }
            if (!isFocused) {
                horizontalScrollState.scrollTo(0)
            }
        } else if (resetToken > 0) {
            textFieldState.edit { selection = TextRange.Zero }
            horizontalScrollState.scrollTo(0)
        }
    }

    // Scope IME reads to the focused field only so idle settings scrolling pays zero overhead.
    if (isFocused) {
        val imeBottomPx = WindowInsets.ime.getBottom(density)
        val isImeVisible = imeBottomPx > 0
        var hadImeVisible by remember { mutableStateOf(isImeVisible) }

        LaunchedEffect(isImeVisible) {
            if (isImeVisible) {
                hadImeVisible = true
            } else if (hadImeVisible) {
                commit()
                focusManager.clearFocus()
            }
        }

        LaunchedEffect(imeBottomPx, fieldSize) {
            if (imeBottomPx > 0 && fieldSize.height > 0) {
                delay(60)
                val extraTopPx = with(density) { 16.dp.toPx() }
                val extraBottomPx = with(density) { imeBottomClearance.toPx() }
                bringIntoViewRequester.bringIntoView(
                    Rect(
                        left = 0f,
                        top = -extraTopPx,
                        right = fieldSize.width.toFloat(),
                        bottom = fieldSize.height.toFloat() + extraBottomPx,
                    ),
                )
            }
        }
    }

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (icon != null) {
                SettingIconBadge(
                    icon = icon,
                    accentColor = iconTint,
                    modifier = Modifier.padding(end = if (isExpressive) 14.dp else 12.dp, top = 2.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(bottom = if (description != null) 2.dp else 0.dp),
                        )
                        if (description != null) {
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (headerAction != null) {
                        headerAction()
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { fieldSize = it }
                        .bringIntoViewRequester(bringIntoViewRequester),
                ) {
                    OutlinedTextField(
                        state = textFieldState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                val wasFocused = isFocused
                                isFocused = focusState.isFocused
                                if (wasFocused && !focusState.isFocused) commit()
                            },
                        scrollState = horizontalScrollState,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        shape = RoundedCornerShape(if (isExpressive) 16.dp else 12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
                        onKeyboardAction = {
                            commit()
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                    )
                }
            }
        }
    }

    if (isExpressive) {
        ExpressiveSettingCard(
            position = position,
            pressed = false,
            content = rowContent,
        )
    } else {
        rowContent()
    }
}
