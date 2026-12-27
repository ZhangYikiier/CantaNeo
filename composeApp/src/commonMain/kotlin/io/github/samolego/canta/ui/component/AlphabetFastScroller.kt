package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.util.ALPHABET_INDEX_SECTIONS
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val COMPACT_RAIL_LABELS = listOf("0", "·", "A", "·", "I", "·", "R", "·", "Z", "·", "#")
private val ULTRA_COMPACT_RAIL_LABELS = listOf("0", "·", "A", "·", "N", "·", "Z", "·", "#")
private val RAIL_WIDTH = 20.dp
private val ACTIVE_BADGE_SIZE = 15.dp
private val BUBBLE_SIZE = 54.dp

/** Resolves the exact grid item index for [section], or the nearest populated section. */
private fun resolveTargetIndex(section: Char, sectionToIndex: Map<Char, Int>): Int? {
    sectionToIndex[section]?.let { return it }
    val startIdx = ALPHABET_INDEX_SECTIONS.indexOf(section)
    if (startIdx < 0) return null
    for (i in (startIdx + 1)..ALPHABET_INDEX_SECTIONS.lastIndex) {
        sectionToIndex[ALPHABET_INDEX_SECTIONS[i]]?.let { return it }
    }
    for (i in (startIdx - 1) downTo 0) {
        sectionToIndex[ALPHABET_INDEX_SECTIONS[i]]?.let { return it }
    }
    return null
}

/**
 * Right-edge floating capsule alphabet index rail (`0`, `A`–`Z`, `#`) for the main app lists.
 * Vertically centered with a compact height cap, circular active-letter badge, and a
 * finger-tracking preview bubble adapted to Liquid Glass, Material 3 Expressive, and Battery Saver.
 */
@Composable
fun AlphabetFastScroller(
    apps: List<AppInfo>,
    headerItemCount: Int,
    gridState: LazyGridState,
    backdrop: Backdrop?,
    topPadding: Dp,
    bottomPadding: Dp,
    endPadding: Dp,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (!visible || apps.isEmpty()) return

    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    val sectionToFirstGridIndex = remember(apps, headerItemCount) {
        buildMap {
            apps.forEachIndexed { index, app ->
                val sec = app.sortKey.section
                if (sec !in this) {
                    put(sec, headerItemCount + index)
                }
            }
        }
    }

    val visibleSection by remember(apps, headerItemCount, gridState) {
        derivedStateOf {
            if (apps.isEmpty()) return@derivedStateOf null
            val idx = (gridState.firstVisibleItemIndex - headerItemCount).coerceIn(0, apps.lastIndex)
            apps[idx].sortKey.section
        }
    }

    var isDragging by remember { mutableStateOf(false) }
    var draggedSection by remember { mutableStateOf<Char?>(null) }
    var dragCenterY by remember { mutableFloatStateOf(0f) }
    var barHeightPx by remember { mutableFloatStateOf(1f) }

    val latestSectionMap by rememberUpdatedState(sectionToFirstGridIndex)
    val latestBarHeightPx by rememberUpdatedState(barHeightPx)
    val latestGridState by rememberUpdatedState(gridState)

    val activeSection = if (isDragging) draggedSection else visibleSection
    val bubbleProgress by animateFloatAsState(
        targetValue = if (isDragging && draggedSection != null) 1f else 0f,
        animationSpec = if (isExpressive) {
            ExpressiveMotion.SpatialSpring
        } else {
            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
        },
        label = "alphabetBubbleProgress",
    )
    val railScale by animateFloatAsState(
        targetValue = if (isDragging) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "alphabetRailScale",
    )
    val smoothedDragY by animateFloatAsState(
        targetValue = dragCenterY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 750f),
        label = "alphabetBubbleY",
    )
    val accentColor = when {
        isExpressive -> MaterialTheme.colorScheme.primary
        isDark -> Color(0xFF0A84FF)
        else -> Color(0xFF007AFF)
    }
    val populatedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
    val unpopulatedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
    val useGlassDrag = !isExpressive && isDragging && backdrop != null && !isReducedBlur

    val displaySection = draggedSection ?: visibleSection ?: 'A'

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .horizontalSafeDrawingPadding()
            .padding(
                top = topPadding + 16.dp,
                bottom = bottomPadding + 16.dp,
                end = endPadding + 5.dp,
            ),
        contentAlignment = Alignment.CenterEnd,
    ) {
        val displayedLabels = remember(maxHeight) {
            when {
                maxHeight >= 376.dp -> ALPHABET_INDEX_SECTIONS.map { it.toString() }
                maxHeight >= 170.dp -> COMPACT_RAIL_LABELS
                else -> ULTRA_COMPACT_RAIL_LABELS
            }
        }
        val showFullRail = displayedLabels.size == ALPHABET_INDEX_SECTIONS.size
        val railMaxHeight = when {
            showFullRail -> 420.dp
            displayedLabels === COMPACT_RAIL_LABELS -> 204.dp
            else -> 156.dp
        }
        val fontSize = if (showFullRail) 9.sp else 9.5.sp
        val bubbleSizePx = with(density) { BUBBLE_SIZE.toPx() }
        val railGapPx = with(density) { (RAIL_WIDTH + 14.dp).toPx() }

        Box(
            modifier = Modifier
                .heightIn(max = railMaxHeight)
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterEnd,
        ) {
            val railSurfaceModifier = when {
                isExpressive -> {
                    val fill = if (isDragging) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f)
                    }
                    val borderColor = if (isDragging) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.32f)
                    }
                    Modifier
                        .background(fill, CAPSULE_SHAPE)
                        .border(0.5.dp, borderColor, CAPSULE_SHAPE)
                }
                useGlassDrag -> {
                    Modifier.liquidGlassSurface(
                        backdrop = backdrop,
                        shape = CAPSULE_SHAPE,
                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                        refractionHeight = 10.dp,
                        refractionAmount = 14.dp,
                        chromaticAberration = false,
                        shadowRadius = 12.dp,
                        shadowOffsetY = 3.dp,
                        layerScale = railScale,
                    )
                }
                else -> {
                    val fill = if (isDark) {
                        Color(0xFF2C2C2E).copy(alpha = if (isDragging) 0.78f else 0.58f)
                    } else {
                        Color.White.copy(alpha = if (isDragging) 0.86f else 0.68f)
                    }
                    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = if (isDragging) 0.40f else 0.28f,
                    )
                    Modifier
                        .background(fill, CAPSULE_SHAPE)
                        .border(0.5.dp, borderColor, CAPSULE_SHAPE)
                }
            }

            // Right-edge vertically centered floating capsule rail.
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(RAIL_WIDTH)
                    .then(
                        if (!useGlassDrag && railScale != 1f) {
                            Modifier.graphicsLayer {
                                scaleX = railScale
                                scaleY = railScale
                            }
                        } else {
                            Modifier
                        },
                    )
                    .then(railSurfaceModifier)
                    .padding(vertical = 6.dp)
                    .onSizeChanged { barHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                    .clearAndSetSemantics { }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            isDragging = true
                            var gestureSection: Char? = null

                            fun handleY(y: Float) {
                                val h = latestBarHeightPx.coerceAtLeast(1f)
                                val fraction = (y / h).coerceIn(0f, 1f)
                                val sectionIdx = (fraction * ALPHABET_INDEX_SECTIONS.lastIndex)
                                    .roundToInt()
                                    .coerceIn(0, ALPHABET_INDEX_SECTIONS.lastIndex)
                                val sec = ALPHABET_INDEX_SECTIONS[sectionIdx]
                                dragCenterY = y.coerceIn(0f, h)
                                if (sec != gestureSection) {
                                    gestureSection = sec
                                    draggedSection = sec
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    resolveTargetIndex(sec, latestSectionMap)?.let { target ->
                                        coroutineScope.launch {
                                            latestGridState.scrollToItem(target)
                                        }
                                    }
                                }
                            }

                            handleY(down.position.y)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                handleY(change.position.y)
                            }
                            isDragging = false
                        }
                    },
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                displayedLabels.forEach { label ->
                    val isDot = label == "·"
                    val isHighlighted = !isDot && activeSection != null && label[0] == activeSection
                    val isPopulated = isDot || label[0] in sectionToFirstGridIndex
                    val badgeBg = when {
                        !isHighlighted -> Color.Transparent
                        isExpressive && isDragging -> MaterialTheme.colorScheme.primary
                        isExpressive -> MaterialTheme.colorScheme.primaryContainer
                        isDragging -> accentColor
                        else -> accentColor.copy(alpha = 0.16f)
                    }
                    val textColor = when {
                        isHighlighted && isExpressive && isDragging -> MaterialTheme.colorScheme.onPrimary
                        isHighlighted && isExpressive -> MaterialTheme.colorScheme.onPrimaryContainer
                        isHighlighted && isDragging -> Color.White
                        isHighlighted -> accentColor
                        !isPopulated -> unpopulatedColor
                        else -> populatedColor
                    }
                    Box(
                        modifier = Modifier
                            .size(ACTIVE_BADGE_SIZE)
                            .then(if (isHighlighted) Modifier.background(badgeBg, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontSize = fontSize,
                            lineHeight = fontSize,
                            fontWeight = if (isHighlighted) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = textColor,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Finger-tracking floating letter preview bubble clamped inside the capsule bounds.
            if (bubbleProgress > 0.005f) {
                val maxOffsetY = (barHeightPx - bubbleSizePx).coerceAtLeast(0f)
                val offsetY = (smoothedDragY - bubbleSizePx / 2f).coerceIn(0f, maxOffsetY).roundToInt()
                val bubbleTransform: GraphicsLayerScope.() -> Unit = {
                    val s = lerp(0.72f, 1f, bubbleProgress)
                    scaleX = s
                    scaleY = s
                }
                val useGlassBubble = !isExpressive && backdrop != null && !isReducedBlur
                val bubbleShape = if (isExpressive) {
                    RoundedCornerShape(topStart = 27.dp, bottomStart = 27.dp, topEnd = 27.dp, bottomEnd = 7.dp)
                } else {
                    CircleShape
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(x = -railGapPx.roundToInt(), y = offsetY) }
                        .size(BUBBLE_SIZE)
                        .then(
                            if (useGlassBubble) {
                                Modifier.liquidGlassSurface(
                                    backdrop = backdrop,
                                    shape = CircleShape,
                                    blurRadius = 10.dp,
                                    refractionHeight = 14.dp,
                                    refractionAmount = 22.dp,
                                    chromaticAberration = true,
                                    surfaceAlpha = bubbleProgress,
                                    shadowRadius = 16.dp,
                                    shadowOffsetY = 4.dp,
                                    layerTransform = bubbleTransform,
                                )
                            } else {
                                Modifier.graphicsLayer {
                                    bubbleTransform()
                                    alpha = bubbleProgress.fastCoerceIn(0f, 1f)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (useGlassBubble) {
                        Text(
                            text = displaySection.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                        )
                    } else {
                        val containerColor = when {
                            isExpressive -> MaterialTheme.colorScheme.primary
                            isDark -> Color(0xEB262628).copy(alpha = 0.94f)
                            else -> Color(0xF5FFFFFF)
                        }
                        val contentColor = if (isExpressive) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            accentColor
                        }
                        val border = if (isExpressive) {
                            null
                        } else {
                            BorderStroke(
                                0.75.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.30f else 0.42f),
                            )
                        }
                        Surface(
                            modifier = Modifier.size(BUBBLE_SIZE),
                            shape = bubbleShape,
                            color = containerColor,
                            contentColor = contentColor,
                            border = border,
                            shadowElevation = 6.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displaySection.toString(),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
