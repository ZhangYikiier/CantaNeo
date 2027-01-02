package io.github.samolego.canta.ui.screen

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateSet
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.preset.CantaPresetData
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.data.preset.PresetDiffItem
import io.github.samolego.canta.data.preset.PresetDiffReport
import io.github.samolego.canta.data.preset.computePresetDiff
import io.github.samolego.canta.data.preset.formatPresetDate
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.add_apps
import io.github.samolego.canta.generated.resources.apply_preset
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.create_preset
import io.github.samolego.canta.generated.resources.delete
import io.github.samolego.canta.generated.resources.delete_preset_confirm
import io.github.samolego.canta.generated.resources.delete_preset_title
import io.github.samolego.canta.generated.resources.edit
import io.github.samolego.canta.generated.resources.import_failed
import io.github.samolego.canta.generated.resources.import_preset
import io.github.samolego.canta.generated.resources.more_options
import io.github.samolego.canta.generated.resources.no_presets
import io.github.samolego.canta.generated.resources.num_selected_apps
import io.github.samolego.canta.generated.resources.preset_apply_diff_summary
import io.github.samolego.canta.generated.resources.preset_apply_diff_title
import io.github.samolego.canta.generated.resources.preset_apply_missing_note
import io.github.samolego.canta.generated.resources.preset_apply_need_dhizuku
import io.github.samolego.canta.generated.resources.preset_apply_need_shizuku
import io.github.samolego.canta.generated.resources.preset_apply_no_diff
import io.github.samolego.canta.generated.resources.preset_apply_now_count
import io.github.samolego.canta.generated.resources.preset_copied
import io.github.samolego.canta.generated.resources.preset_delete_error
import io.github.samolego.canta.generated.resources.preset_deleted
import io.github.samolego.canta.generated.resources.preset_mode_disable
import io.github.samolego.canta.generated.resources.preset_mode_hide
import io.github.samolego.canta.generated.resources.preset_mode_suspend
import io.github.samolego.canta.generated.resources.preset_mode_uninstall
import io.github.samolego.canta.generated.resources.preset_overview
import io.github.samolego.canta.generated.resources.preset_overview_app_not_installed
import io.github.samolego.canta.generated.resources.preset_overview_empty
import io.github.samolego.canta.generated.resources.preset_overview_no_matches
import io.github.samolego.canta.generated.resources.preset_overview_search_hint
import io.github.samolego.canta.generated.resources.preset_overview_title
import io.github.samolego.canta.generated.resources.preset_remove_apps_confirm
import io.github.samolego.canta.generated.resources.preset_remove_apps_title
import io.github.samolego.canta.generated.resources.preset_remove_count
import io.github.samolego.canta.generated.resources.preset_save_error
import io.github.samolego.canta.generated.resources.preset_state_disabled
import io.github.samolego.canta.generated.resources.preset_state_hidden
import io.github.samolego.canta.generated.resources.preset_state_normal
import io.github.samolego.canta.generated.resources.preset_state_suspended
import io.github.samolego.canta.generated.resources.preset_state_uninstalled
import io.github.samolego.canta.generated.resources.preset_tap_mode_hint
import io.github.samolego.canta.generated.resources.presets
import io.github.samolego.canta.generated.resources.presets_description
import io.github.samolego.canta.generated.resources.presets_search_empty
import io.github.samolego.canta.generated.resources.presets_search_hint
import io.github.samolego.canta.generated.resources.selected_apps
import io.github.samolego.canta.generated.resources.share
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.CouiMorphingSearchPair
import io.github.samolego.canta.ui.component.LiquidActionPill
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.LiquidGlassFab
import io.github.samolego.canta.ui.component.LocalIsDialogActionBar
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SearchableScreenTopBar
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.component.cantaDialogCardColor
import io.github.samolego.canta.ui.component.cantaExpressiveCardColor
import io.github.samolego.canta.ui.component.cantaVerticalOverscroll
import io.github.samolego.canta.ui.component.doubleTapToScrollTop
import io.github.samolego.canta.ui.component.fab.ExpandableFAB
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassCardContainerColor
import io.github.samolego.canta.ui.component.progressiveScrollEdgeFade
import io.github.samolego.canta.ui.component.rememberCouiMorphSearchController
import io.github.samolego.canta.ui.dialog.AppInfoDialog
import io.github.samolego.canta.ui.dialog.preset.ImportPresetDialog
import io.github.samolego.canta.ui.dialog.preset.PresetCreateDialog
import io.github.samolego.canta.ui.dialog.preset.PresetEditDialog
import io.github.samolego.canta.ui.menu.GlassMenuActionRow
import io.github.samolego.canta.ui.menu.GlassSlidingMenuEntry
import io.github.samolego.canta.ui.menu.LiquidGlassAnchoredMenu
import io.github.samolego.canta.ui.theme.GreenOk
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.theme.modeStyle
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.PresetsViewModel
import io.github.samolego.canta.util.buildPinyinSearchIndex
import io.github.samolego.canta.util.buildPinyinSortKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun PresetAppAction.label(): String = stringResource(
    when (this) {
        PresetAppAction.UNINSTALL -> Res.string.preset_mode_uninstall
        PresetAppAction.HIDE -> Res.string.preset_mode_hide
        PresetAppAction.DISABLE -> Res.string.preset_mode_disable
        PresetAppAction.SUSPEND -> Res.string.preset_mode_suspend
    },
)

@Composable
private fun PresetAppAction?.stateLabel(): String = stringResource(
    when (this) {
        null -> Res.string.preset_state_normal
        PresetAppAction.UNINSTALL -> Res.string.preset_state_uninstalled
        PresetAppAction.HIDE -> Res.string.preset_state_hidden
        PresetAppAction.DISABLE -> Res.string.preset_state_disabled
        PresetAppAction.SUSPEND -> Res.string.preset_state_suspended
    },
)

@Composable
fun PresetsScreen(
    platform: CantaPlatform,
    handler: CantaHandler,
    presetViewModel: PresetsViewModel,
    onNavigateBack: (appliedPreset: CantaPresetData?) -> Unit,
    appListViewModel: AppListViewModel,
    shizukuAuthorized: Boolean = false,
    dhizukuAuthorized: Boolean = false,
    rootAuthorized: Boolean = false,
    onApplyPresetDiffs: (List<PresetDiffItem>) -> Unit = {},
) {
    var dialogKey by rememberSaveable { mutableStateOf<String?>(null) }
    var activeMenuPreset by remember { mutableStateOf<CantaPresetData?>(null) }
    var activeMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var lastMenuPreset by remember { mutableStateOf<CantaPresetData?>(null) }
    var overviewPresetUuid by rememberSaveable { mutableStateOf<String?>(null) }
    var diffPresetUuid by rememberSaveable { mutableStateOf<String?>(null) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val presets by presetViewModel.presets.collectAsStateWithLifecycle()
    val appsByPackage = remember(appListViewModel.apps) {
        appListViewModel.apps.associateBy { it.packageName }
    }
    val trimmedQuery = if (searchActive) searchQuery.trim() else ""
    val presetSearchIndexes = remember(presets, searchActive) {
        if (!searchActive) {
            emptyMap()
        } else {
            presets.associate { preset ->
                preset.uuid to (
                    buildPinyinSearchIndex(preset.name) to buildPinyinSearchIndex(preset.description)
                )
            }
        }
    }
    val displayedPresets = remember(presets, appsByPackage, presetSearchIndexes, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            presets
        } else {
            val queryLower = trimmedQuery.lowercase()
            presets.filter { preset ->
                val indexes = presetSearchIndexes[preset.uuid]
                preset.name.contains(trimmedQuery, ignoreCase = true) ||
                    preset.description.contains(trimmedQuery, ignoreCase = true) ||
                    indexes?.first?.matches(queryLower) == true ||
                    indexes?.second?.matches(queryLower) == true ||
                    preset.apps.any { pkg ->
                        pkg.contains(trimmedQuery, ignoreCase = true) ||
                            appsByPackage[pkg]?.let { app ->
                                app.nameLower.contains(queryLower) || app.pinyinSearch.matches(queryLower)
                            } == true
                    }
            }
        }
    }
    val activeDiffReport = remember(diffPresetUuid, presets, appListViewModel.apps) {
        diffPresetUuid?.let { uuid ->
            presets.firstOrNull { it.uuid == uuid }?.let { preset ->
                computePresetDiff(preset, appListViewModel.apps)
            }
        }
    }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val pageBg = io.github.samolego.canta.ui.component.cantaPageBackgroundColor()
    val activeBackdrop = if (isExpressive || LocalReducedBlur.current) {
        null
    } else {
        rememberLayerBackdrop {
            drawRect(pageBg)
            drawContent()
        }
    }
    val fabBackdrop = if (isExpressive || LocalReducedBlur.current) null else rememberLayerBackdrop()
    val fabCombinedBackdrop = if (activeBackdrop != null && fabBackdrop != null) {
        rememberCombinedBackdrop(activeBackdrop, fabBackdrop)
    } else {
        activeBackdrop
    }

    val closeDialog: () -> Unit = { dialogKey = null }

    val layoutDirection = LocalLayoutDirection.current
    val safeHorizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val safeStart = safeHorizontal.calculateStartPadding(layoutDirection)
    val safeEnd = safeHorizontal.calculateEndPadding(layoutDirection)
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val presetDeletedText = stringResource(Res.string.preset_deleted)
    val presetDeleteErrorText = stringResource(Res.string.preset_delete_error)
    val presetCopiedText = stringResource(Res.string.preset_copied)
    val presetSaveErrorText = stringResource(Res.string.preset_save_error)

    val overviewLabel = stringResource(Res.string.preset_overview)
    val editLabel = stringResource(Res.string.edit)
    val addAppsLabel = stringResource(Res.string.add_apps)
    val shareLabel = stringResource(Res.string.share)
    val deleteLabel = stringResource(Res.string.delete)
    val presetsListState = rememberLazyGridState()
    val presetsScope = rememberCoroutineScope()
    var presetsOverscrollY by remember { mutableFloatStateOf(0f) }
    val canScrollPresets by remember(presetsListState) {
        derivedStateOf { presetsListState.canScrollForward || presetsListState.canScrollBackward }
    }
    val canScrollPresetsTop by remember(presetsListState) { derivedStateOf { presetsListState.canScrollBackward } }
    val showTopBlur = canScrollPresetsTop || presetsOverscrollY < -1f

    CompositionLocalProvider(
        LocalLiquidBackdrop provides activeBackdrop,
    ) {
        Box(modifier = Modifier.fillMaxSize().background(pageBg)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) {
                if (displayedPresets.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .horizontalSafeDrawingPadding()
                            .padding(top = statusBarTop + 68.dp, bottom = navBottom + 44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (trimmedQuery.isNotEmpty()) {
                            Text(
                                text = stringResource(Res.string.presets_search_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            EmptyPresetsState(
                                onCreateClick = { dialogKey = "create" },
                                onImportClick = { dialogKey = "import" }
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        state = presetsListState,
                        columns = GridCells.Adaptive(minSize = 320.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .cantaVerticalOverscroll(
                                enabled = canScrollPresets,
                                onOffsetChanged = { presetsOverscrollY = it },
                            ),
                        contentPadding = PaddingValues(
                            start = 16.dp + safeStart,
                            end = 16.dp + safeEnd,
                            top = statusBarTop + 72.dp,
                            bottom = navBottom + 88.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(displayedPresets, key = { it.uuid }) { preset ->
                            PresetCard(
                                preset = preset,
                                formatDate = ::formatPresetDate,
                                onApply = {
                                    diffPresetUuid = preset.uuid
                                },
                                onMenuClick = { anchor ->
                                    activeMenuAnchor = anchor
                                    activeMenuPreset = preset
                                    lastMenuPreset = preset
                                },
                            )
                        }
                    }
                }
            }

            if (!isExpressive) {
                ProgressiveEdgeBlur(
                    backdrop = activeBackdrop,
                    isTop = true,
                    tintColor = pageBg,
                    visible = showTopBlur,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusBarTop + 76.dp),
                )
            }
            SearchableScreenTopBar(
                onNavigateBack = { onNavigateBack(null) },
                title = { Text(stringResource(Res.string.presets)) },
                searchActive = searchActive,
                onSearchActiveChange = { searchActive = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                searchPlaceholder = stringResource(Res.string.presets_search_hint),
                backdrop = activeBackdrop,
                canScrollToTop = displayedPresets.isNotEmpty() && canScrollPresetsTop,
                predictiveBackEnabled = dialogKey == null &&
                    activeMenuPreset == null &&
                    overviewPresetUuid == null &&
                    diffPresetUuid == null,
                onScrollToTop = if (displayedPresets.isNotEmpty()) {
                    {
                        presetsScope.launch {
                            if (presetsListState.firstVisibleItemIndex > 12) {
                                presetsListState.scrollToItem(12)
                            }
                            presetsListState.animateScrollToItem(0)
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )
            val hasPresetOverlay = activeMenuPreset != null ||
                overviewPresetUuid != null ||
                diffPresetUuid != null ||
                dialogKey != null
            var keepFabBackdrop by remember { mutableStateOf(hasPresetOverlay) }
            LaunchedEffect(hasPresetOverlay) {
                if (hasPresetOverlay) {
                    keepFabBackdrop = true
                } else {
                    delay(360L)
                    keepFabBackdrop = false
                }
            }
            val recordFabBackdrop = hasPresetOverlay || keepFabBackdrop
            if (presets.isNotEmpty() && trimmedQuery.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (fabBackdrop != null && recordFabBackdrop) Modifier.layerBackdrop(fabBackdrop) else Modifier),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .horizontalSafeDrawingPadding()
                            .padding(16.dp),
                    ) {
                        ExpandableFAB(
                            onBottomClick = { dialogKey = "create" },
                            bottomDescription = stringResource(Res.string.create_preset),
                            topDescription = stringResource(Res.string.import_preset),
                            expandDescription = stringResource(Res.string.more_options),
                            onTopClick = { dialogKey = "import" }
                        )
                    }
                }
            }

            val presetOverlayBackdrop = if (presets.isNotEmpty() && trimmedQuery.isEmpty() && recordFabBackdrop) fabCombinedBackdrop else activeBackdrop
            val menuTarget = activeMenuPreset ?: lastMenuPreset
            if (menuTarget != null) {
                LiquidGlassAnchoredMenu(
                    visible = activeMenuPreset != null,
                    anchorBottomEnd = activeMenuAnchor,
                    onDismiss = { activeMenuPreset = null },
                    backdrop = presetOverlayBackdrop,
                    width = 156.dp,
                    entries = listOf(
                        GlassSlidingMenuEntry(
                            key = "overview",
                            showDividerBelow = !isExpressive,
                            onActivate = {
                                activeMenuPreset = null
                                overviewPresetUuid = menuTarget.uuid
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = CantaIcons.ListAlt,
                                label = overviewLabel,
                                isHovered = isHovered,
                            )
                        },
                        GlassSlidingMenuEntry(
                            key = "edit",
                            showDividerBelow = !isExpressive,
                            onActivate = {
                                activeMenuPreset = null
                                dialogKey = "edit:${menuTarget.uuid}"
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = CantaIcons.Edit,
                                label = editLabel,
                                isHovered = isHovered,
                            )
                        },
                        GlassSlidingMenuEntry(
                            key = "add_apps",
                            showDividerBelow = !isExpressive,
                            onActivate = {
                                activeMenuPreset = null
                                presetViewModel.editingPreset = menuTarget
                                onNavigateBack(menuTarget)
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = CantaIcons.PlaylistAdd,
                                label = addAppsLabel,
                                isHovered = isHovered,
                            )
                        },
                        GlassSlidingMenuEntry(
                            key = "share",
                            showDividerBelow = true,
                            onActivate = {
                                activeMenuPreset = null
                                presetViewModel.exportToClipboard(menuTarget)
                                platform.showMessage(presetCopiedText)
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = CantaIcons.Share,
                                label = shareLabel,
                                isHovered = isHovered,
                            )
                        },
                        GlassSlidingMenuEntry(
                            key = "delete",
                            showDividerBelow = false,
                            onActivate = {
                                activeMenuPreset = null
                                dialogKey = "delete:${menuTarget.uuid}"
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = CantaIcons.DeleteSweep,
                                label = deleteLabel,
                                isHovered = isHovered,
                                isDestructive = true,
                            )
                        },
                    ),
                )
            }

            CompositionLocalProvider(LocalLiquidBackdrop provides presetOverlayBackdrop) {
            overviewPresetUuid?.let { uuid ->
                presets.firstOrNull { it.uuid == uuid }?.let { livePreset ->
                    PresetOverviewDialog(
                        preset = livePreset,
                        platform = platform,
                        handler = handler,
                        allApps = appListViewModel.apps,
                        iconFor = appListViewModel::iconForPackage,
                        onDismiss = { overviewPresetUuid = null },
                        onChangeAppAction = { pkg, nextAction ->
                            presetViewModel.setPresetAppAction(
                                preset = livePreset,
                                packageName = pkg,
                                action = nextAction,
                                onError = { platform.showMessage(presetSaveErrorText) },
                            )
                        },
                        onRemoveApps = { removedSet ->
                            presetViewModel.setPresetApps(
                                preset = livePreset,
                                newApps = livePreset.apps - removedSet,
                                onSuccess = {},
                                onError = { platform.showMessage(presetSaveErrorText) },
                            )
                        },
                    )
                }
            }

            activeDiffReport?.let { report ->
                ApplyPresetDiffDialog(
                    report = report,
                    allApps = appListViewModel.apps,
                    iconFor = appListViewModel::iconForPackage,
                    shizukuAuthorized = shizukuAuthorized,
                    dhizukuAuthorized = dhizukuAuthorized,
                    rootAuthorized = rootAuthorized,
                    onDismiss = { diffPresetUuid = null },
                    onApply = { selectedDiffs ->
                        diffPresetUuid = null
                        onApplyPresetDiffs(selectedDiffs)
                    },
                )
            }

            when (val key = dialogKey) {
                "create" -> PresetCreateDialog(
                    platform = platform,
                    appListViewModel = appListViewModel,
                    presetViewModel = presetViewModel,
                    closeDialog = closeDialog,
                )
                "import" -> ImportDialog(
                    platform = platform,
                    appListViewModel = appListViewModel,
                    presetViewModel = presetViewModel,
                    hideDialog = closeDialog,
                )
                else -> if (key != null) {
                    when {
                        key.startsWith("edit:") -> {
                            val target = presets.firstOrNull { it.uuid == key.removePrefix("edit:") }
                            if (target != null) {
                                PresetEditDialog(
                                    platform = platform,
                                    preset = target,
                                    presetViewModel = presetViewModel,
                                    closeDialog = closeDialog,
                                )
                            } else {
                                dialogKey = null
                            }
                        }
                        key.startsWith("delete:") -> {
                            val target = presets.firstOrNull { it.uuid == key.removePrefix("delete:") }
                            if (target != null) {
                                DeletePresetConfirmDialog(
                                    preset = target,
                                    onDismiss = closeDialog,
                                    onConfirm = {
                                        closeDialog()
                                        presetViewModel.deletePreset(
                                            preset = target,
                                            onSuccess = { platform.showMessage(presetDeletedText) },
                                            onError = { platform.showMessage(presetDeleteErrorText) },
                                        )
                                    },
                                )
                            } else {
                                dialogKey = null
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ImportDialog(
    platform: CantaPlatform,
    appListViewModel: AppListViewModel,
    hideDialog: () -> Unit,
    presetViewModel: PresetsViewModel,
) {
    val importFailedText = stringResource(Res.string.import_failed)
    val showError = { platform.showMessage(importFailedText) }
    val knownPackages = remember(appListViewModel.apps) {
        appListViewModel.apps.mapTo(HashSet(appListViewModel.apps.size)) { it.packageName }
    }
    ImportPresetDialog(
        onDismiss = hideDialog,
        onImportFromClipboard = {
            presetViewModel.importFromClipboard(
                knownPackages = knownPackages,
                onSuccess = hideDialog,
                onError = showError,
            )
        },
        onImportFromText = { json ->
            presetViewModel.importFromJson(
                jsonString = json,
                knownPackages = knownPackages,
                onSuccess = hideDialog,
                onError = showError,
            )
        },
    )
}

@Composable
private fun DeletePresetConfirmDialog(
    preset: CantaPresetData,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.delete_preset_title),
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onDismiss,
            )
            LiquidDialogButton(
                text = stringResource(Res.string.delete),
                tone = LiquidButtonTone.Destructive,
                onClick = onConfirm,
            )
        },
    ) {
        Text(
            text = stringResource(Res.string.delete_preset_confirm, preset.name),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ApplyPresetDiffDialog(
    report: PresetDiffReport,
    allApps: List<AppInfo>,
    iconFor: (String) -> ImageBitmap?,
    shizukuAuthorized: Boolean,
    dhizukuAuthorized: Boolean,
    rootAuthorized: Boolean = false,
    onDismiss: () -> Unit,
    onApply: (List<PresetDiffItem>) -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val appsByPackage = remember(allApps) { allApps.associateBy { it.packageName } }
    val diffListState = rememberLazyGridState()
    val diffScope = rememberCoroutineScope()
    var diffOverscrollY by remember { mutableFloatStateOf(0f) }
    val canScrollDiffList by remember(diffListState) {
        derivedStateOf { diffListState.canScrollForward || diffListState.canScrollBackward }
    }
    val canScrollDiffTop by remember(diffListState) { derivedStateOf { diffListState.canScrollBackward } }
    val canScrollDiffBottom by remember(diffListState) { derivedStateOf { diffListState.canScrollForward } }
    val showDiffTopBlur = canScrollDiffTop || diffOverscrollY < -1f
    val showDiffBottomBlur = canScrollDiffBottom || diffOverscrollY > 1f
    val scrollDiffToTop: () -> Unit = {
        diffScope.launch {
            if (diffListState.firstVisibleItemIndex > 12) {
                diffListState.scrollToItem(12)
            }
            diffListState.animateScrollToItem(0)
        }
    }
    val selectedPackages = rememberSaveable(
        report.preset.uuid,
        saver = listSaver<SnapshotStateSet<String>, String>(
            save = { it.toList() },
            restore = { mutableStateSetOf<String>().apply { addAll(it) } },
        ),
    ) {
        mutableStateSetOf<String>().apply { addAll(report.diffs.map { it.packageName }) }
    }
    LaunchedEffect(report.diffs) {
        selectedPackages.retainAll(report.diffs.mapTo(HashSet(report.diffs.size)) { it.packageName })
    }

    if (report.diffs.isEmpty()) {
        CantaDialog(
            onDismissRequest = onDismiss,
            title = stringResource(Res.string.preset_apply_diff_title),
            buttons = {
                LiquidDialogButton(
                    text = stringResource(Res.string.close),
                    icon = CantaIcons.Close,
                    tone = LiquidButtonTone.Neutral,
                    height = 44.dp,
                    onClick = onDismiss,
                )
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = CantaIcons.CheckCircle,
                        contentDescription = null,
                        tint = GreenOk,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(
                            Res.string.preset_apply_no_diff,
                            report.preset.name,
                            report.alreadyMatchedCount,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (report.missingOnDeviceCount > 0) {
                    Text(
                        text = stringResource(Res.string.preset_apply_missing_note, report.missingOnDeviceCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    val checkedDiffs = report.diffs.filter { it.packageName in selectedPackages }
    val needsDhizuku = checkedDiffs.any { it.targetAction == PresetAppAction.HIDE } && !dhizukuAuthorized && !rootAuthorized
    val needsShizuku = checkedDiffs.any { it.targetAction == PresetAppAction.DISABLE } && !shizukuAuthorized && !rootAuthorized
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val edgeTint = if (isExpressive) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else if (isDark) {
        Color(0xFF262628)
    } else {
        Color(0xFFFFFFFF)
    }
    val activeDiffBackdrop = if (isReducedBlur) {
        null
    } else if (isExpressive) {
        rememberLayerBackdrop {
            drawRect(edgeTint)
            drawContent()
        }
    } else {
        rememberLayerBackdrop {
            drawContent()
        }
    }
    val canScrollDiff = showDiffTopBlur || showDiffBottomBlur
    val diffButtonBackdrop = if (isExpressive || isReducedBlur) null else if (canScrollDiff) activeDiffBackdrop else LocalLiquidBackdrop.current
    val diffTopEdgeAlpha by animateFloatAsState(
        targetValue = if (showDiffTopBlur) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "diffTopEdgeAlpha",
    )
    val diffBottomEdgeAlpha by animateFloatAsState(
        targetValue = if (showDiffBottomBlur) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "diffBottomEdgeAlpha",
    )

    CantaDialog(
        onDismissRequest = onDismiss,
        widthFraction = WIDE_DIALOG_WIDTH,
        contentPadding = 0.dp,
        canScrollToTop = showDiffTopBlur,
        onScrollToTop = scrollDiffToTop,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = maxWidth >= 500.dp
            val topHeaderHeight = if (useTwoColumns) {
                if (needsDhizuku || needsShizuku || report.missingOnDeviceCount > 0) 94.dp else 80.dp
            } else {
                if (needsDhizuku || needsShizuku || report.missingOnDeviceCount > 0) 114.dp else 94.dp
            }
            val estimatedRows = if (useTwoColumns) (report.diffs.size + 1) / 2 else report.diffs.size
            val dialogBodyHeight = (topHeaderHeight + (estimatedRows * 86 + 24).dp + 86.dp)
                .coerceIn(240.dp, if (useTwoColumns) 420.dp else 540.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dialogBodyHeight),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dialogBodyHeight)
                        .then(
                            if (!isExpressive && !isReducedBlur) {
                                Modifier.progressiveScrollEdgeFade(
                                    topEdgeAlpha = diffTopEdgeAlpha,
                                    bottomEdgeAlpha = diffBottomEdgeAlpha,
                                    topFadeHeight = topHeaderHeight,
                                    bottomFadeHeight = 82.dp,
                                )
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (activeDiffBackdrop != null) Modifier.layerBackdrop(activeDiffBackdrop) else Modifier),
                    ) {
                        LazyVerticalGrid(
                            state = diffListState,
                            columns = if (useTwoColumns) GridCells.Adaptive(minSize = 250.dp) else GridCells.Fixed(1),
                            modifier = Modifier
                                .fillMaxSize()
                                .cantaVerticalOverscroll(
                                    enabled = canScrollDiffList,
                                    maxPull = 120.dp,
                                    onOffsetChanged = { diffOverscrollY = it },
                                ),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = topHeaderHeight + 8.dp,
                                bottom = 82.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(report.diffs, key = { it.packageName }) { diff ->
                        val info = appsByPackage[diff.packageName]
                        val isChecked = diff.packageName in selectedPackages
                        val targetStyle = diff.targetAction.modeStyle(isDark)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(if (isExpressive) 20.dp else 16.dp))
                                .clickable {
                                    if (isChecked) selectedPackages.remove(diff.packageName)
                                    else selectedPackages.add(diff.packageName)
                                },
                            shape = RoundedCornerShape(if (isExpressive) 20.dp else 16.dp),
                            color = when {
                                isChecked && isExpressive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.72f)
                                isChecked -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.10f)
                                else -> cantaDialogCardColor()
                            },
                            border = if (isExpressive) null else BorderStroke(
                                width = if (isChecked) 1.dp else 0.75.dp,
                                color = if (isChecked) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = if (isDark) 0.26f else 0.40f,
                                    )
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val iconBitmap = info?.icon ?: iconFor(diff.packageName)
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = diff.appName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(9.dp)),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = CantaIcons.Android,
                                            contentDescription = diff.packageName,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.size(32.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = diff.appName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = diff.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(percent = 50),
                                        color = targetStyle.bg,
                                    ) {
                                        Text(
                                            text = "${diff.currentState.stateLabel()} → ${diff.targetAction.label()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = targetStyle.fg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedPackages.add(diff.packageName)
                                        else selectedPackages.remove(diff.packageName)
                                    },
                                )
                            }
                        }
                    }
                }
                }
            }

            ProgressiveEdgeBlur(
                backdrop = activeDiffBackdrop,
                isTop = true,
                tintColor = edgeTint,
                visible = showDiffTopBlur,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topHeaderHeight - 2.dp),
            )
            ProgressiveEdgeBlur(
                backdrop = activeDiffBackdrop,
                isTop = false,
                tintColor = edgeTint,
                visible = showDiffBottomBlur,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(82.dp),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(if (isReducedBlur) Modifier.background(edgeTint) else Modifier)
                    .doubleTapToScrollTop(
                        enabled = showDiffTopBlur,
                        consumeSingleTap = true,
                        onScrollToTop = scrollDiffToTop,
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.preset_apply_diff_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        Res.string.preset_apply_diff_summary,
                        report.diffs.size,
                        report.alreadyMatchedCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when {
                    needsDhizuku -> Text(
                        text = stringResource(Res.string.preset_apply_need_dhizuku),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    needsShizuku -> Text(
                        text = stringResource(Res.string.preset_apply_need_shizuku),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    report.missingOnDeviceCount > 0 -> Text(
                        text = stringResource(Res.string.preset_apply_missing_note, report.missingOnDeviceCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(if (isReducedBlur) Modifier.background(edgeTint) else Modifier)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                LiquidActionPill(
                    label = stringResource(Res.string.cancel),
                    icon = CantaIcons.Close,
                    isOperating = false,
                    tint = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    backdrop = diffButtonBackdrop,
                    height = 44.dp,
                    horizontalPadding = 16.dp,
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterStart),
                )

                LiquidActionPill(
                    label = stringResource(Res.string.preset_apply_now_count, checkedDiffs.size),
                    icon = CantaIcons.Check,
                    isOperating = checkedDiffs.isEmpty(),
                    tint = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    backdrop = diffButtonBackdrop,
                    surfaceAlpha = if (checkedDiffs.isNotEmpty()) 1f else 0.45f,
                    height = 44.dp,
                    horizontalPadding = 16.dp,
                    onClick = { if (checkedDiffs.isNotEmpty()) onApply(checkedDiffs) },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
        }
    }
}

@Composable
private fun PresetOverviewDialog(
    preset: CantaPresetData,
    platform: CantaPlatform,
    handler: CantaHandler,
    allApps: List<AppInfo>,
    iconFor: (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onChangeAppAction: (String, PresetAppAction) -> Unit,
    onRemoveApps: (Set<String>) -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val overviewListState = rememberLazyGridState()
    val appsByPackage = remember(allApps) { allApps.associateBy { it.packageName } }
    val sortedPackages = remember(preset.apps, appsByPackage) {
        preset.apps.sortedWith(
            compareBy(
                { buildPinyinSortKey(appsByPackage[it]?.name ?: it) },
                { (appsByPackage[it]?.name ?: it).lowercase() },
            ),
        )
    }

    var searchActive by rememberSaveable(preset.uuid) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(preset.uuid) { mutableStateOf("") }
    val selectedForRemoval = rememberSaveable(
        preset.uuid,
        saver = listSaver<SnapshotStateSet<String>, String>(
            save = { it.toList() },
            restore = { mutableStateSetOf<String>().apply { addAll(it) } },
        ),
    ) { mutableStateSetOf() }
    var lastRemoveCount by remember { mutableIntStateOf(0) }
    var showRemoveConfirm by rememberSaveable(preset.uuid) { mutableStateOf(false) }
    var inspectedPackageName by rememberSaveable(preset.uuid) { mutableStateOf<String?>(null) }
    val inspectedApp = inspectedPackageName?.let { appsByPackage[it] }
    var removalBackProgress by remember { mutableFloatStateOf(0f) }
    var removalBackEdge by remember { mutableIntStateOf(0) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val animationScope = rememberCoroutineScope()
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val searchController = rememberCouiMorphSearchController(active = searchActive, isExpressive = isExpressive)

    val modeUninstallLabel = stringResource(Res.string.preset_mode_uninstall)
    val modeHideLabel = stringResource(Res.string.preset_mode_hide)
    val modeDisableLabel = stringResource(Res.string.preset_mode_disable)
    val modeSuspendLabel = stringResource(Res.string.preset_mode_suspend)
    val appNotInstalledText = stringResource(Res.string.preset_overview_app_not_installed)
    val modeLabels = remember(modeUninstallLabel, modeHideLabel, modeDisableLabel, modeSuspendLabel) {
        mapOf(
            PresetAppAction.UNINSTALL to modeUninstallLabel,
            PresetAppAction.HIDE to modeHideLabel,
            PresetAppAction.DISABLE to modeDisableLabel,
            PresetAppAction.SUSPEND to modeSuspendLabel,
        )
    }

    LaunchedEffect(preset.apps) {
        selectedForRemoval.retainAll(preset.apps)
        if (inspectedPackageName != null && inspectedPackageName !in preset.apps) {
            inspectedPackageName = null
        }
    }
    if (selectedForRemoval.isNotEmpty()) {
        lastRemoveCount = selectedForRemoval.size
    }

    PlatformPredictiveBackHandler(
        enabled = selectedForRemoval.isNotEmpty() && !searchActive && !showRemoveConfirm && inspectedApp == null,
        onProgress = { progress, edge ->
            removalBackProgress = progress
            removalBackEdge = edge
        },
        onCancel = { removalBackProgress = 0f },
        onBack = {
            selectedForRemoval.clear()
        },
    )

    val trimmedQuery = if (searchActive) searchQuery.trim() else ""
    val filteredPackages = remember(sortedPackages, appsByPackage, preset.appActions, modeLabels, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            sortedPackages
        } else {
            val queryLower = trimmedQuery.lowercase()
            sortedPackages.filter { pkg ->
                val modeText = modeLabels[preset.actionFor(pkg)].orEmpty()
                val app = appsByPackage[pkg]
                pkg.contains(trimmedQuery, ignoreCase = true) ||
                    app?.name?.contains(trimmedQuery, ignoreCase = true) == true ||
                    app?.pinyinSearch?.matches(queryLower) == true ||
                    modeText.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val isReducedBlur = LocalReducedBlur.current
    val density = LocalDensity.current
    val isOverviewImeVisible = if (searchActive) {
        WindowInsets.ime.getBottom(density) > 0
    } else {
        false
    }
    val bottomActionsVisible = !isOverviewImeVisible
    val bottomBarAlpha by animateFloatAsState(
        targetValue = if (bottomActionsVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (bottomActionsVisible) 180 else 100),
        label = "overviewBottomBarAlpha",
    )
    val edgeTint = if (isExpressive) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else if (isDark) {
        Color(0xFF262628)
    } else {
        Color(0xFFFFFFFF)
    }
    val activeOverviewBackdrop = if (isExpressive || isReducedBlur) {
        null
    } else {
        rememberLayerBackdrop {
            drawContent()
        }
    }
    var overviewOverscrollY by remember { mutableFloatStateOf(0f) }
    val canScrollOverviewList by remember(overviewListState) {
        derivedStateOf { overviewListState.canScrollForward || overviewListState.canScrollBackward }
    }
    val canScrollOverviewTop by remember(overviewListState) { derivedStateOf { overviewListState.canScrollBackward } }
    val canScrollOverviewBottom by remember(overviewListState) { derivedStateOf { overviewListState.canScrollForward } }
    val showOverviewTopBlur = canScrollOverviewTop || overviewOverscrollY < -1f
    val showOverviewBottomBlur = canScrollOverviewBottom || overviewOverscrollY > 1f
    val canScrollOverview = showOverviewTopBlur || showOverviewBottomBlur
    val overviewOverlayBackdrop = if (isExpressive || isReducedBlur) null else if (canScrollOverview) activeOverviewBackdrop else LocalLiquidBackdrop.current
    val overviewTopEdgeAlpha by animateFloatAsState(
        targetValue = if (filteredPackages.isNotEmpty() && showOverviewTopBlur) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "overviewTopEdgeAlpha",
    )
    val overviewBottomEdgeAlpha by animateFloatAsState(
        targetValue = if (filteredPackages.isNotEmpty() && showOverviewBottomBlur) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "overviewBottomEdgeAlpha",
    )

    val itemCountForHeight = if (searchActive) sortedPackages.size.coerceAtLeast(3) else filteredPackages.size.coerceAtLeast(1)
    val scrollOverviewToTop: () -> Unit = {
        animationScope.launch {
            if (overviewListState.firstVisibleItemIndex > 12) {
                overviewListState.scrollToItem(12)
            }
            overviewListState.animateScrollToItem(0)
        }
    }

    val parentBackdrop = LocalLiquidBackdrop.current
    val hasNestedOverlay = showRemoveConfirm || inspectedApp != null
    val overviewDialogBackdrop = if (!isExpressive && !isReducedBlur && parentBackdrop != null) {
        rememberLayerBackdrop()
    } else {
        null
    }
    val nestedDialogBackdrop = if (parentBackdrop != null && overviewDialogBackdrop != null) {
        rememberCombinedBackdrop(parentBackdrop, overviewDialogBackdrop)
    } else {
        parentBackdrop
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (hasNestedOverlay && overviewDialogBackdrop != null) {
                    Modifier.layerBackdrop(overviewDialogBackdrop)
                } else {
                    Modifier
                },
            ),
    ) {
    CantaDialog(
        onDismissRequest = onDismiss,
        widthFraction = WIDE_DIALOG_WIDTH,
        dismissible = !searchActive && !showRemoveConfirm && selectedForRemoval.isEmpty() && inspectedApp == null,
        contentPadding = 0.dp,
        canScrollToTop = showOverviewTopBlur,
        onScrollToTop = scrollOverviewToTop,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = maxWidth >= 500.dp
            val topHeaderHeight = if (useTwoColumns) 80.dp else 114.dp
            val estimatedRows = if (useTwoColumns) (itemCountForHeight + 1) / 2 else itemCountForHeight
            val dialogBodyHeight = if (preset.apps.isEmpty()) {
                if (useTwoColumns) 220.dp else 260.dp
            } else {
                (topHeaderHeight + (estimatedRows * 72 + 24).dp + 86.dp)
                    .coerceIn(240.dp, if (useTwoColumns) 420.dp else 540.dp)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dialogBodyHeight),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dialogBodyHeight)
                        .then(
                            if (!isExpressive && !isReducedBlur) {
                                Modifier.progressiveScrollEdgeFade(
                                    topEdgeAlpha = overviewTopEdgeAlpha,
                                    bottomEdgeAlpha = overviewBottomEdgeAlpha,
                                    topFadeHeight = topHeaderHeight,
                                    bottomFadeHeight = 82.dp,
                                )
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (activeOverviewBackdrop != null) Modifier.layerBackdrop(activeOverviewBackdrop) else Modifier),
                    ) {
                        if (filteredPackages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    top = topHeaderHeight,
                                    bottom = if (isOverviewImeVisible) 16.dp else 80.dp,
                                    start = 24.dp,
                                    end = 24.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(
                                    if (preset.apps.isEmpty()) Res.string.preset_overview_empty
                                    else Res.string.preset_overview_no_matches
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            state = overviewListState,
                            columns = if (useTwoColumns) GridCells.Adaptive(minSize = 250.dp) else GridCells.Fixed(1),
                            modifier = Modifier
                                .fillMaxSize()
                                .cantaVerticalOverscroll(
                                    enabled = canScrollOverviewList,
                                    maxPull = 120.dp,
                                    onOffsetChanged = { overviewOverscrollY = it },
                                ),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = topHeaderHeight,
                                bottom = if (isOverviewImeVisible) 12.dp else 82.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(filteredPackages, key = { it }) { pkg ->
                            val info = appsByPackage[pkg]
                            val isSelected = pkg in selectedForRemoval
                            val targetAction = preset.actionFor(pkg)
                            val modeStyle = targetAction.modeStyle(isDark)
                            val rowShape = RoundedCornerShape(if (isExpressive) 20.dp else 16.dp)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = rowShape,
                                color = when {
                                    isSelected && isExpressive -> MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.55f else 0.72f)
                                    isSelected -> MaterialTheme.colorScheme.error.copy(alpha = if (isDark) 0.22f else 0.10f)
                                    else -> cantaDialogCardColor()
                                },
                                border = if (isExpressive) null else BorderStroke(
                                    width = if (isSelected) 1.dp else 0.75.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(
                                            alpha = if (isDark) 0.26f else 0.40f,
                                        )
                                    },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = if (isExpressive) LocalIndication.current else null,
                                        ) {
                                            if (info != null) {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                                inspectedPackageName = pkg
                                            } else {
                                                platform.showMessage(appNotInstalledText)
                                            }
                                        }
                                        .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val iconBitmap = info?.icon ?: iconFor(pkg)
                                        if (iconBitmap != null) {
                                            Image(
                                                bitmap = iconBitmap,
                                                contentDescription = info?.name ?: pkg,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(9.dp)),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = CantaIcons.Android,
                                                contentDescription = pkg,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                                modifier = Modifier.size(32.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = info?.name ?: pkg,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = pkg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(percent = 50),
                                        color = modeStyle.bg,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(percent = 50))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onChangeAppAction(pkg, targetAction.next())
                                            },
                                    ) {
                                        Text(
                                            text = targetAction.label(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = modeStyle.fg,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        )
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedForRemoval.add(pkg)
                                            else selectedForRemoval.remove(pkg)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            if (!isExpressive) {
                ProgressiveEdgeBlur(
                    backdrop = activeOverviewBackdrop,
                    isTop = true,
                    tintColor = edgeTint,
                    visible = filteredPackages.isNotEmpty() && showOverviewTopBlur,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(topHeaderHeight - 8.dp),
                )
                if (!isOverviewImeVisible) {
                    ProgressiveEdgeBlur(
                        backdrop = activeOverviewBackdrop,
                        isTop = false,
                        tintColor = edgeTint,
                        visible = filteredPackages.isNotEmpty() && showOverviewBottomBlur,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(82.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(if (isExpressive || isReducedBlur) Modifier.background(edgeTint) else Modifier)
                    .doubleTapToScrollTop(
                        enabled = showOverviewTopBlur && !searchActive,
                        consumeSingleTap = true,
                        onScrollToTop = scrollOverviewToTop,
                    )
                    .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
            ) {
                val headerAlpha = searchController.toolbarVisualAlpha
                if (headerAlpha > 0.005f) {
                    Column(
                        modifier = Modifier.graphicsLayer {
                            val s = searchController.toolbarScale
                            scaleX = s
                            scaleY = s
                            alpha = headerAlpha
                        },
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 54.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.preset_overview_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${preset.name} · ${pluralStringResource(Res.plurals.num_selected_apps, preset.apps.size, preset.apps.size)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = stringResource(Res.string.preset_tap_mode_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                CouiMorphingSearchPair(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    active = searchActive,
                    onActiveChange = { searchActive = it },
                    controller = searchController,
                    placeholder = stringResource(Res.string.preset_overview_search_hint),
                    backdrop = overviewOverlayBackdrop,
                    collapsedWidth = 44.dp,
                    collapsedHeight = 44.dp,
                    expandedHeight = 44.dp,
                    gap = 8.dp,
                    collapsedIconSize = 20.dp,
                    expandedIconSize = 18.dp,
                    predictiveBackEnabled = !showRemoveConfirm && inspectedApp == null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .fillMaxWidth(),
                )
            }

            val deleteProgress by animateFloatAsState(
                targetValue = if (selectedForRemoval.isNotEmpty()) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                label = "overviewDeleteProgress",
            )
            LaunchedEffect(selectedForRemoval.isNotEmpty()) {
                if (selectedForRemoval.isNotEmpty()) {
                    removalBackProgress = 0f
                }
            }
            LaunchedEffect(selectedForRemoval.isEmpty(), deleteProgress <= 0.005f) {
                if (selectedForRemoval.isEmpty() && deleteProgress <= 0.005f) {
                    removalBackProgress = 0f
                }
            }
            if (isExpressive && filteredPackages.isNotEmpty() && showOverviewTopBlur) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = (topHeaderHeight - 10.dp).coerceAtLeast(0.dp)),
                )
            }

            if (bottomBarAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .then(if (isExpressive || isReducedBlur) Modifier.background(edgeTint.copy(alpha = bottomBarAlpha)) else Modifier),
                ) {
                    if (isExpressive && filteredPackages.isNotEmpty() && showOverviewBottomBlur) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f * bottomBarAlpha),
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        if (deleteProgress > 0.005f) {
                            val displayCount = if (selectedForRemoval.isNotEmpty()) selectedForRemoval.size else lastRemoveCount
                            if (isExpressive) {
                                val backDir = if (removalBackEdge == 0) 1f else -1f
                                LiquidDialogButton(
                                    text = stringResource(Res.string.preset_remove_count, displayCount),
                                    icon = CantaIcons.RemoveCircle,
                                    tone = LiquidButtonTone.Destructive,
                                    height = 42.dp,
                                    horizontalPadding = 16.dp,
                                    backdrop = null,
                                    onClick = { if (bottomActionsVisible) showRemoveConfirm = true },
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .graphicsLayer {
                                            val s = lerp(0.86f, 1f, deleteProgress) * (1f - 0.10f * removalBackProgress)
                                            scaleX = s
                                            scaleY = s
                                            alpha = (deleteProgress * bottomBarAlpha * (1f - 0.45f * removalBackProgress)).coerceIn(0f, 1f)
                                            translationX = backDir * 12.dp.toPx() * removalBackProgress
                                            translationY = 12.dp.toPx() * (1f - deleteProgress)
                                        },
                                )
                            } else {
                                LiquidActionPill(
                                    label = stringResource(Res.string.preset_remove_count, displayCount),
                                    icon = CantaIcons.RemoveCircle,
                                    isOperating = false,
                                    tint = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    backdrop = overviewOverlayBackdrop,
                                    predictiveBackProgress = removalBackProgress,
                                    swipeEdge = removalBackEdge,
                                    surfaceAlpha = deleteProgress * bottomBarAlpha,
                                    height = 44.dp,
                                    horizontalPadding = 16.dp,
                                    maxDragOffset = 10.dp,
                                    onClick = { if (bottomActionsVisible) showRemoveConfirm = true },
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .graphicsLayer {
                                            val s = lerp(0.86f, 1f, deleteProgress)
                                            scaleX = s
                                            scaleY = s
                                            translationY = 12.dp.toPx() * (1f - deleteProgress)
                                        },
                                )
                            }
                        }

                        if (isExpressive) {
                            CompositionLocalProvider(LocalIsDialogActionBar provides true) {
                                LiquidDialogButton(
                                    text = stringResource(Res.string.close),
                                    icon = CantaIcons.Close,
                                    tone = LiquidButtonTone.Neutral,
                                    height = 42.dp,
                                    backdrop = null,
                                    onClick = { if (bottomActionsVisible) onDismiss() },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .graphicsLayer { alpha = bottomBarAlpha },
                                )
                            }
                        } else {
                            LiquidActionPill(
                                label = stringResource(Res.string.close),
                                icon = CantaIcons.Close,
                                isOperating = false,
                                tint = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                backdrop = overviewOverlayBackdrop,
                                surfaceAlpha = bottomBarAlpha,
                                height = 44.dp,
                                horizontalPadding = 16.dp,
                                maxDragOffset = 10.dp,
                                onClick = { if (bottomActionsVisible) onDismiss() },
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
                        }
                    }
                }
            }
        }
        }
    }
    }

    CompositionLocalProvider(LocalLiquidBackdrop provides nestedDialogBackdrop) {
        if (showRemoveConfirm) {
            val confirmCount = selectedForRemoval.size
            CantaDialog(
                onDismissRequest = { showRemoveConfirm = false },
                title = stringResource(Res.string.preset_remove_apps_title),
                buttons = {
                    LiquidDialogButton(
                        text = stringResource(Res.string.cancel),
                        tone = LiquidButtonTone.Neutral,
                        onClick = { showRemoveConfirm = false },
                    )
                    LiquidDialogButton(
                        text = stringResource(Res.string.delete),
                        tone = LiquidButtonTone.Destructive,
                        onClick = {
                            val toRemove = selectedForRemoval.toSet()
                            showRemoveConfirm = false
                            selectedForRemoval.clear()
                            onRemoveApps(toRemove)
                        },
                    )
                },
            ) {
                Text(
                    text = stringResource(Res.string.preset_remove_apps_confirm, preset.name, confirmCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (!showRemoveConfirm) {
            inspectedApp?.let { info ->
                AppInfoDialog(
                    appInfo = info,
                    platform = platform,
                    handler = handler,
                    onDismiss = { inspectedPackageName = null },
                    icon = info.icon ?: iconFor(info.packageName),
                    isSelected = info.packageName in selectedForRemoval,
                    selectionEnabled = true,
                    onToggleSelect = { checked ->
                        if (checked) selectedForRemoval.add(info.packageName)
                        else selectedForRemoval.remove(info.packageName)
                    },
                )
            }
        }
    }
}

@Composable
private fun EmptyPresetsState(onCreateClick: () -> Unit, onImportClick: () -> Unit) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val iconContainerShape = RoundedCornerShape(if (isExpressive) 26.dp else 22.dp)
    val iconContainerColor = if (isExpressive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        liquidGlassCardContainerColor()
    }
    val iconContainerBorder = if (isExpressive) {
        null
    } else {
        BorderStroke(
            0.75.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f),
        )
    }
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isTwoColumn = maxWidth > maxHeight && maxWidth >= 560.dp
        if (isTwoColumn) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        modifier = Modifier.size(72.dp),
                        shape = iconContainerShape,
                        color = iconContainerColor,
                        border = iconContainerBorder,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = CantaIcons.FactCheck,
                                contentDescription = stringResource(Res.string.presets),
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(Res.string.no_presets),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(Res.string.presets_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }
                Column(
                    modifier = Modifier.width(220.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiquidDialogButton(
                        text = stringResource(Res.string.create_preset),
                        icon = CantaIcons.Add,
                        tone = LiquidButtonTone.Primary,
                        height = 46.dp,
                        backdrop = null,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onCreateClick,
                    )
                    LiquidDialogButton(
                        text = stringResource(Res.string.import_preset),
                        icon = CantaIcons.Download,
                        tone = LiquidButtonTone.Neutral,
                        height = 46.dp,
                        backdrop = null,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onImportClick,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = iconContainerShape,
                    color = iconContainerColor,
                    border = iconContainerBorder,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = CantaIcons.FactCheck,
                            contentDescription = stringResource(Res.string.presets),
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(Res.string.no_presets),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = stringResource(Res.string.presets_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LiquidDialogButton(
                        text = stringResource(Res.string.create_preset),
                        icon = CantaIcons.Add,
                        tone = LiquidButtonTone.Primary,
                        height = 46.dp,
                        backdrop = null,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onCreateClick,
                    )

                    LiquidDialogButton(
                        text = stringResource(Res.string.import_preset),
                        icon = CantaIcons.Download,
                        tone = LiquidButtonTone.Neutral,
                        height = 46.dp,
                        backdrop = null,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onImportClick,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetCard(
    preset: CantaPresetData,
    onApply: () -> Unit,
    onMenuClick: (anchorBottomEnd: Offset) -> Unit,
    formatDate: (Long) -> String
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
    val modeCounts = remember(preset.apps, preset.appActions) {
        val counts = preset.resolvedActions().values.groupingBy { it }.eachCount()
        PresetAppAction.entries.mapNotNull { action ->
            counts[action]?.takeIf { it > 0 }?.let { action to it }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isExpressive) 26.dp else 20.dp),
        color = if (isExpressive) {
            cantaExpressiveCardColor()
        } else {
            liquidGlassCardContainerColor()
        },
        border = if (isExpressive) null else BorderStroke(
            0.75.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f),
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (preset.description.isNotEmpty()) {
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            CantaIcons.Apps,
                            contentDescription = stringResource(Res.string.selected_apps),
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = pluralStringResource(Res.plurals.num_selected_apps, preset.apps.size, preset.apps.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            CantaIcons.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatDate(preset.createdDate),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (modeCounts.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            modeCounts.forEach { (action, count) ->
                                val style = action.modeStyle(isDark)
                                Surface(
                                    shape = RoundedCornerShape(percent = 50),
                                    color = style.bg,
                                ) {
                                    Text(
                                        text = "${action.label()} $count",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = style.fg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (isExpressive) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                menuAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = LocalIndication.current,
                                role = Role.Button,
                                onClick = { onMenuClick(menuAnchor) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CantaIcons.MoreVert,
                            contentDescription = stringResource(Res.string.more_options),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    LiquidGlassFab(
                        icon = CantaIcons.MoreVert,
                        contentDescription = stringResource(Res.string.more_options),
                        backdrop = null,
                        size = 40.dp,
                        iconSize = 20.dp,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxDragOffset = 8.dp,
                        onClick = { onMenuClick(menuAnchor) },
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            menuAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LiquidDialogButton(
                text = stringResource(Res.string.apply_preset),
                icon = CantaIcons.PlayArrow,
                tone = LiquidButtonTone.Primary,
                height = 46.dp,
                backdrop = null,
                modifier = Modifier.fillMaxWidth(),
                onClick = onApply,
            )
        }
    }
}
