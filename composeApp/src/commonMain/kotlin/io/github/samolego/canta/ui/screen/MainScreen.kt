package io.github.samolego.canta.ui.screen

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.fab_action_count
import io.github.samolego.canta.generated.resources.fab_reinstall_count
import io.github.samolego.canta.generated.resources.fab_unfreeze_count
import io.github.samolego.canta.generated.resources.loading_badges
import io.github.samolego.canta.generated.resources.operating_apps
import io.github.samolego.canta.generated.resources.preset_edit_added
import io.github.samolego.canta.generated.resources.preset_edit_removed
import io.github.samolego.canta.generated.resources.preset_edit_total
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.component.AlphabetFastScroller
import io.github.samolego.canta.ui.component.AppList
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.CantaPullToRefresh
import io.github.samolego.canta.ui.component.CantaRefreshState
import io.github.samolego.canta.ui.component.CantaTopBar
import io.github.samolego.canta.ui.component.ExpressiveBottomNavBar
import io.github.samolego.canta.ui.component.ExpressiveVerticalNavRail
import io.github.samolego.canta.ui.component.LiquidActionPill
import io.github.samolego.canta.ui.component.LiquidVerticalNavRail
import io.github.samolego.canta.ui.component.rememberCantaPullToRefreshState
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPagePredictiveBackHandler
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.PortraitBottomDock
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGlassDefaults
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.component.fab.PresetEditFAB
import io.github.samolego.canta.ui.dialog.AppActionDialog
import io.github.samolego.canta.ui.dialog.AppInfoDialog
import io.github.samolego.canta.ui.dialog.AppInspectorPane
import io.github.samolego.canta.ui.dialog.DeviceChooserDialog
import io.github.samolego.canta.ui.dialog.ExplainBadgesDialog
import io.github.samolego.canta.ui.dialog.NoWarrantyDialog
import io.github.samolego.canta.ui.dialog.OperationIncompleteDialog
import io.github.samolego.canta.ui.dialog.ReinstallAppsDialog
import io.github.samolego.canta.ui.dialog.ShizukuRequirementDialog
import io.github.samolego.canta.ui.dialog.SuccessDialog
import io.github.samolego.canta.ui.dialog.UninstallAppsDialog
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.menu.FiltersMenu
import io.github.samolego.canta.ui.menu.MoreOptionsMenu
import io.github.samolego.canta.ui.navigation.Screen
import io.github.samolego.canta.ui.theme.GreenOk
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.MainDialog
import io.github.samolego.canta.ui.viewmodel.MainViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

private val FLOATING_TOP_BAR_HEIGHT = 64.dp
private val FLOATING_BOTTOM_NAV_CLEARANCE = 96.dp

/**
 * Full-bleed edge-to-edge main screen with scrolling app cards passing behind
 * clear refractive Liquid Glass chrome, draggable top/bottom droplet bars,
 * in-window glass menus, and glass modal dialogs.
 */
@Composable
fun MainScreen(
    handler: CantaHandler,
    platform: CantaPlatform,
    pagerState: PagerState,
    gridStates: List<LazyGridState>,
    mainViewModel: MainViewModel,
    appListViewModel: AppListViewModel,
    settingsViewModel: SettingsViewModel,
    presetEditBaseline: Set<String>? = null,
    onPresetEditFinish: () -> Unit,
    onPresetEditCancel: () -> Unit = {},
    navigateToPage: (route: String) -> Unit,
    closeApp: () -> Unit,
) {
    val presetEditMode = presetEditBaseline != null
    val selectedAppsType = AppsType.entries[pagerState.currentPage]
    val coroutineScope = rememberCoroutineScope()
    var pageScrollJob by remember { mutableStateOf<Job?>(null) }

    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val pageBg = io.github.samolego.canta.ui.component.cantaPageBackgroundColor()
    val activeBackdrop = if (isExpressive || isReducedBlur) {
        null
    } else {
        rememberLayerBackdrop {
            drawRect(pageBg)
            drawContent()
        }
    }
    val scrollerBackdrop = if (isExpressive || isReducedBlur) null else rememberLayerBackdrop()
    val inspectorBackdrop = if (isExpressive || isReducedBlur) null else rememberLayerBackdrop()
    val actionPillBackdrop = if (isExpressive || isReducedBlur) null else rememberLayerBackdrop()
    val actionPillCombinedBackdrop = if (activeBackdrop != null && actionPillBackdrop != null) {
        rememberCombinedBackdrop(activeBackdrop, actionPillBackdrop)
    } else {
        activeBackdrop
    }
    val inspectorOverlayBackdrop = if (activeBackdrop != null && inspectorBackdrop != null) {
        rememberCombinedBackdrop(activeBackdrop, inspectorBackdrop)
    } else {
        activeBackdrop
    }

    var showFiltersMenu by remember { mutableStateOf(false) }
    var showMoreOptionsMenu by remember { mutableStateOf(false) }
    var selectedAppPackageName by rememberSaveable { mutableStateOf<String?>(null) }
    var lastInspectedApp by remember { mutableStateOf<AppInfo?>(null) }

    val inspectedApp by remember(appListViewModel) {
        derivedStateOf {
            selectedAppPackageName?.let { pkg ->
                appListViewModel.apps.firstOrNull { it.packageName == pkg }
            }
        }
    }
    LaunchedEffect(inspectedApp) {
        if (inspectedApp != null) {
            lastInspectedApp = inspectedApp
        }
    }

    var savedSearchQuery by rememberSaveable { mutableStateOf(appListViewModel.searchQuery) }
    var savedOnlySystem by rememberSaveable { mutableStateOf(appListViewModel.onlySystem) }
    var savedFilterName by rememberSaveable { mutableStateOf(appListViewModel.selectedFilter.name) }
    var savedSelectedPackages by rememberSaveable {
        mutableStateOf(appListViewModel.selectedApps.joinToString("\n"))
    }
    // Restore synchronously on first composition so process-death recovery never flashes unfiltered apps.
    remember(appListViewModel) {
        if (!appListViewModel.hasLiveUiState) {
            if (savedSearchQuery.isNotEmpty()) {
                appListViewModel.searchQuery = savedSearchQuery
            }
            if (savedOnlySystem != appListViewModel.onlySystem) {
                appListViewModel.onlySystem = savedOnlySystem
            }
            Filter.availableFilters.firstOrNull { it.name == savedFilterName }?.let {
                appListViewModel.selectedFilter = it
            }
            if (savedSelectedPackages.isNotEmpty()) {
                appListViewModel.selectedApps.addAll(
                    savedSelectedPackages.split('\n').filter(String::isNotEmpty),
                )
            }
            appListViewModel.hasLiveUiState = true
        }
        true
    }
    LaunchedEffect(appListViewModel.searchQuery) {
        if (appListViewModel.hasLiveUiState) {
            savedSearchQuery = appListViewModel.searchQuery
        }
    }
    LaunchedEffect(appListViewModel.onlySystem) {
        if (appListViewModel.hasLiveUiState) {
            savedOnlySystem = appListViewModel.onlySystem
        }
    }
    LaunchedEffect(appListViewModel.selectedFilter) {
        if (appListViewModel.hasLiveUiState) {
            savedFilterName = appListViewModel.selectedFilter.name
        }
    }
    LaunchedEffect(appListViewModel) {
        snapshotFlow { appListViewModel.selectedApps.joinToString("\n") }.collect { joined ->
            if (appListViewModel.hasLiveUiState) {
                savedSelectedPackages = joined
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val allowUnsafeUninstalls by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()

    var selectionBackProgress by remember { mutableFloatStateOf(0f) }
    var selectionBackEdge by remember { mutableIntStateOf(0) }
    var tabBackProgress by remember { mutableFloatStateOf(0f) }
    var tabBackEdge by remember { mutableIntStateOf(0) }
    var presetEditBackProgress by remember { mutableFloatStateOf(0f) }
    var presetEditBackEdge by remember { mutableIntStateOf(0) }
    var inspectorBackProgress by remember { mutableFloatStateOf(0f) }
    var inspectorBackEdge by remember { mutableIntStateOf(0) }
    var inspectorBackStartTouchY by remember { mutableFloatStateOf(Float.NaN) }
    var inspectorBackOffsetY by remember { mutableFloatStateOf(0f) }
    val mainDensity = LocalDensity.current

    val currentPresetEditMode by rememberUpdatedState(presetEditMode)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect {
            appListViewModel.selectedFilter = Filter.any
            selectedAppPackageName = null
            if (!currentPresetEditMode) {
                appListViewModel.selectedApps.clear()
            }
        }
    }

    val switchToTab: (Int) -> Unit = { index ->
        pageScrollJob?.cancel()
        pageScrollJob = coroutineScope.launch {
            val currentGrid = gridStates[pagerState.currentPage]
            if (currentGrid.isScrollInProgress) {
                currentGrid.scrollToItem(
                    currentGrid.firstVisibleItemIndex,
                    currentGrid.firstVisibleItemScrollOffset,
                )
            }
            if (abs(pagerState.currentPage - index) > 1) {
                pagerState.scrollToPage(index)
            } else {
                pagerState.animateScrollToPage(index)
            }
        }
    }

    CompositionLocalProvider(
        LocalLiquidBackdrop provides activeBackdrop,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(pageBg)) {
            val isLandscapeLayout = maxWidth > maxHeight && maxWidth >= 600.dp
            val useSplitInspector = isLandscapeLayout && maxWidth >= 720.dp
            val inspectorWidth = (maxWidth * 0.38f).coerceIn(296.dp, 368.dp)
            val railStartClearance = if (isLandscapeLayout) (if (isExpressive) 80.dp else 98.dp) else 0.dp
            val animatedInspectorClearance by animateDpAsState(
                targetValue = if (useSplitInspector && inspectedApp != null) inspectorWidth + 16.dp else 0.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "inspectorClearance",
            )
            val inspectorClearance = animatedInspectorClearance.coerceAtLeast(0.dp)
            val mainLayoutDirection = LocalLayoutDirection.current
            val mainSafeHorizontal = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
            val mainSafeStart = mainSafeHorizontal.calculateStartPadding(mainLayoutDirection)
            val mainSafeEnd = mainSafeHorizontal.calculateEndPadding(mainLayoutDirection)
            val gridIndicatorStart = mainSafeStart + railStartClearance + 16.dp
            val gridIndicatorEnd = mainSafeEnd + inspectorClearance + 26.dp
            val currentCount = appListViewModel.selectedApps.size
            val actionPillVisible = presetEditMode || currentCount > 0 || appListViewModel.isOperating
            var homeSearchActive by rememberSaveable {
                mutableStateOf(appListViewModel.searchQuery.isNotEmpty())
            }
            var homeSearchFocused by remember { mutableStateOf(false) }
            LaunchedEffect(appListViewModel.searchQuery) {
                if (appListViewModel.searchQuery.isNotEmpty()) {
                    homeSearchActive = true
                }
            }
            val portraitImeAware = !isLandscapeLayout && (homeSearchActive || homeSearchFocused)
            val topClearance = statusBarTop + when {
                isLandscapeLayout && isExpressive -> 64.dp
                isLandscapeLayout -> 56.dp
                isExpressive -> 74.dp
                else -> FLOATING_TOP_BAR_HEIGHT
            }
            val bottomClearance = if (isLandscapeLayout) {
                navBarBottom + if (actionPillVisible) 66.dp else 14.dp
            } else if (isExpressive) {
                navBarBottom + 86.dp + if (actionPillVisible) 74.dp else 0.dp
            } else {
                navBarBottom + FLOATING_BOTTOM_NAV_CLEARANCE + if (actionPillVisible) 64.dp else 0.dp
            }
            val anyOverlayOpen = showFiltersMenu ||
                showMoreOptionsMenu ||
                inspectedApp != null ||
                mainViewModel.dialog != null
            val showRiskDialog by settingsViewModel.showRiskDialog.collectAsStateWithLifecycle()
            val hasMainOverlay = showFiltersMenu ||
                showMoreOptionsMenu ||
                (!useSplitInspector && inspectedApp != null) ||
                mainViewModel.dialog != null ||
                showRiskDialog
            var keepScrollerBackdrop by remember { mutableStateOf(hasMainOverlay) }
            LaunchedEffect(hasMainOverlay) {
                if (hasMainOverlay) {
                    keepScrollerBackdrop = true
                } else {
                    delay(360L)
                    keepScrollerBackdrop = false
                }
            }
            val recordScrollerBackdrop = hasMainOverlay || keepScrollerBackdrop

            // Predictive back dismisses the split inspector pane smoothly on wide landscape screens.
            PlatformPagePredictiveBackHandler(
                enabled = useSplitInspector &&
                    inspectedApp != null &&
                    !showFiltersMenu &&
                    !showMoreOptionsMenu &&
                    mainViewModel.dialog == null,
                onProgress = { progress, edge, touchY ->
                    if (inspectorBackStartTouchY.isNaN()) inspectorBackStartTouchY = touchY
                    val clamped = progress.coerceIn(0f, 1f)
                    inspectorBackProgress = clamped
                    inspectorBackEdge = edge
                    val maxShiftYPx = with(mainDensity) { 44.dp.toPx() }
                    val dampDenomPx = with(mainDensity) { 150.dp.toPx() }.coerceAtLeast(1f)
                    inspectorBackOffsetY = maxShiftYPx * tanh((touchY - inspectorBackStartTouchY) / dampDenomPx) * (0.4f + 0.6f * clamped)
                },
                onCancel = {
                    inspectorBackProgress = 0f
                    inspectorBackStartTouchY = Float.NaN
                    inspectorBackOffsetY = 0f
                },
                onBack = {
                    inspectorBackStartTouchY = Float.NaN
                    selectedAppPackageName = null
                },
            )

            // Predictive back clears multi-selection cleanly without blocking system back when idle.
            PlatformPredictiveBackHandler(
                enabled = appListViewModel.selectedApps.isNotEmpty() &&
                    !appListViewModel.isOperating &&
                    !presetEditMode &&
                    !homeSearchActive &&
                    !anyOverlayOpen,
                onProgress = { progress, edge ->
                    selectionBackProgress = progress
                    selectionBackEdge = edge
                },
                onCancel = { selectionBackProgress = 0f },
                onBack = {
                    appListViewModel.selectedApps.clear()
                },
            )

            // On secondary tabs with no active selection/overlay, predictive back returns to the first tab.
            PlatformPredictiveBackHandler(
                enabled = pagerState.currentPage > 0 &&
                    appListViewModel.selectedApps.isEmpty() &&
                    !appListViewModel.isOperating &&
                    !presetEditMode &&
                    !homeSearchActive &&
                    !anyOverlayOpen,
                onProgress = { progress, edge ->
                    tabBackProgress = progress
                    tabBackEdge = edge
                },
                onCancel = { tabBackProgress = 0f },
                onBack = {
                    tabBackProgress = 0f
                    switchToTab(0)
                },
            )

            // Pressing back during preset-add cancels edit mode and returns to Presets with live preview.
            PlatformPredictiveBackHandler(
                enabled = presetEditMode && !homeSearchActive && !anyOverlayOpen,
                onProgress = { progress, edge ->
                    presetEditBackProgress = progress
                    presetEditBackEdge = edge
                },
                onCancel = { presetEditBackProgress = 0f },
                onBack = {
                    presetEditBackProgress = 0f
                    onPresetEditCancel()
                },
            )

            val installedRefreshState = rememberCantaPullToRefreshState()
            val restrictedRefreshState = rememberCantaPullToRefreshState()
            val uninstalledRefreshState = rememberCantaPullToRefreshState()
            val refreshStates = remember(installedRefreshState, restrictedRefreshState, uninstalledRefreshState) {
                listOf(installedRefreshState, restrictedRefreshState, uninstalledRefreshState)
            }
            var installedOverscrollY by remember { mutableFloatStateOf(0f) }
            var restrictedOverscrollY by remember { mutableFloatStateOf(0f) }
            var uninstalledOverscrollY by remember { mutableFloatStateOf(0f) }
            var installedPullOffset by remember { mutableFloatStateOf(0f) }
            var restrictedPullOffset by remember { mutableFloatStateOf(0f) }
            var uninstalledPullOffset by remember { mutableFloatStateOf(0f) }

            var isPullRefreshing by remember { mutableStateOf(false) }
            LaunchedEffect(appListViewModel.isLoading) {
                if (!appListViewModel.isLoading) {
                    isPullRefreshing = false
                }
            }
            val showPullRefreshSpinner = appListViewModel.isLoading && (appListViewModel.apps.isNotEmpty() || isPullRefreshing)

            // Underlying scrollable content recorded into the Liquid Glass backdrop layer.
            val pageBackProgress = maxOf(tabBackProgress, presetEditBackProgress)
            val pageBackEdge = if (presetEditBackProgress >= tabBackProgress) presetEditBackEdge else tabBackEdge
            val pageBackDirection = if (pageBackEdge == 0) 1f else -1f
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - 0.04f * pageBackProgress
                        scaleX = scale
                        scaleY = scale
                        translationX = pageBackDirection * 22.dp.toPx() * pageBackProgress
                    }
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) { page ->
                val refreshState = refreshStates[page]
                CantaPullToRefresh(
                    isRefreshing = showPullRefreshSpinner,
                    onRefresh = {
                        isPullRefreshing = true
                        appListViewModel.loadApps()
                    },
                    state = refreshState,
                    indicatorTopPadding = topClearance + 4.dp,
                    indicatorStartPadding = gridIndicatorStart,
                    indicatorEndPadding = gridIndicatorEnd,
                    onDragOffsetChanged = { offset ->
                        when (page) {
                            0 -> installedPullOffset = offset
                            1 -> restrictedPullOffset = offset
                            else -> uninstalledPullOffset = offset
                        }
                    },
                ) {
                    AppList(
                        appType = AppsType.entries[page],
                        appListModel = appListViewModel,
                        settingsViewModel = settingsViewModel,
                        platform = platform,
                        handler = handler,
                        topContentPadding = topClearance,
                        bottomContentPadding = bottomClearance,
                        extraStartPadding = railStartClearance,
                        extraEndPadding = inspectorClearance,
                        inspectedPackageName = if (useSplitInspector) inspectedApp?.packageName else null,
                        gridState = gridStates[page],
                        isPullRefreshing = isPullRefreshing,
                        includeImeBottomPadding = portraitImeAware,
                        onVerticalOverscrollChanged = { offset ->
                            when (page) {
                                0 -> installedOverscrollY = offset
                                1 -> restrictedOverscrollY = offset
                                else -> uninstalledOverscrollY = offset
                            }
                        },
                        onAppClick = { info ->
                            selectedAppPackageName = if (useSplitInspector && selectedAppPackageName == info.packageName) {
                                null
                            } else {
                                info.packageName
                            }
                        },
                    )
                }
            }

            // Progressive edge blur at the top (and bottom in portrait only).
            val currentPage = pagerState.currentPage
            val activeGridState = gridStates[currentPage]
            val activeOverscrollY = when (currentPage) {
                0 -> installedOverscrollY
                1 -> restrictedOverscrollY
                else -> uninstalledOverscrollY
            }
            val activePullOffset = when (currentPage) {
                0 -> installedPullOffset
                1 -> restrictedPullOffset
                else -> uninstalledPullOffset
            }
            val canScrollActiveTop by remember(activeGridState) {
                derivedStateOf { activeGridState.canScrollBackward }
            }
            val canScrollActiveBottom by remember(activeGridState) {
                derivedStateOf { activeGridState.canScrollForward }
            }
            val showTopBlur = canScrollActiveTop || activeOverscrollY < -1f
            val showBottomBlur = canScrollActiveBottom || activeOverscrollY > 1f || activePullOffset > 1f
            if (!isExpressive) {
                ProgressiveEdgeBlur(
                    backdrop = activeBackdrop,
                    isTop = true,
                    tintColor = pageBg,
                    visible = showTopBlur,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusBarTop + if (isLandscapeLayout) 62.dp else 76.dp),
                )
                if (!isLandscapeLayout) {
                    PortraitBottomEdgeBlur(
                        activeBackdrop = activeBackdrop,
                        pageBg = pageBg,
                        showBottomBlur = showBottomBlur,
                        portraitSearchActive = portraitImeAware,
                        navBarBottom = navBarBottom,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            // Floating Liquid Glass action pill (above bottom bar in portrait, bottom-right of grid in landscape).
            var lastActionCount by remember { mutableIntStateOf(currentCount) }
            if (currentCount > 0) {
                lastActionCount = currentCount
            }
            val actionPillProgress by animateFloatAsState(
                targetValue = if (actionPillVisible) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                label = "actionPillProgress",
            )
            LaunchedEffect(actionPillVisible) {
                if (actionPillVisible) {
                    selectionBackProgress = 0f
                }
            }
            LaunchedEffect(actionPillVisible, actionPillProgress <= 0.005f) {
                if (!actionPillVisible && actionPillProgress <= 0.005f) {
                    selectionBackProgress = 0f
                }
            }
            if (actionPillProgress > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (actionPillBackdrop != null) Modifier.layerBackdrop(actionPillBackdrop) else Modifier),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .windowInsetsPadding(
                                if (portraitImeAware) {
                                    WindowInsets.navigationBars.union(WindowInsets.ime)
                                } else {
                                    WindowInsets.navigationBars
                                },
                            )
                            .horizontalSafeDrawingPadding()
                            .padding(
                                end = 26.dp + inspectorClearance,
                                bottom = if (isLandscapeLayout) 14.dp else if (isExpressive) 96.dp else 86.dp,
                            )
                            .graphicsLayer {
                                val s = lerp(0.86f, 1f, actionPillProgress)
                                scaleX = s
                                scaleY = s
                                translationY = 20.dp.toPx() * (1f - actionPillProgress)
                            },
                    ) {
                        if (presetEditMode) {
                            PresetEditFAB(
                                onPresetEditFinish = onPresetEditFinish,
                                backdrop = activeBackdrop,
                                predictiveBackProgress = presetEditBackProgress,
                                swipeEdge = presetEditBackEdge,
                                surfaceAlpha = actionPillProgress,
                            )
                        } else {
                            val displayCount = if (currentCount > 0) currentCount else lastActionCount
                            val (label, icon, tint, contentColor) = when (selectedAppsType) {
                                AppsType.INSTALLED -> PillStyle(
                                    label = stringResource(Res.string.fab_action_count, displayCount),
                                    icon = if (handler.supportsAppControlModes) CantaIcons.Tune else CantaIcons.Delete,
                                    tint = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                AppsType.RESTRICTED -> PillStyle(
                                    label = stringResource(Res.string.fab_unfreeze_count, displayCount),
                                    icon = CantaIcons.Restore,
                                    tint = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                AppsType.UNINSTALLED -> PillStyle(
                                    label = stringResource(Res.string.fab_reinstall_count, displayCount),
                                    icon = CantaIcons.InstallMobile,
                                    tint = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                            LiquidActionPill(
                                label = label,
                                icon = icon,
                                isOperating = appListViewModel.isOperating,
                                tint = tint,
                                contentColor = contentColor,
                                backdrop = activeBackdrop,
                                predictiveBackProgress = selectionBackProgress,
                                swipeEdge = selectionBackEdge,
                                surfaceAlpha = actionPillProgress,
                                onClick = { mainViewModel.onFabClicked(selectedAppsType) },
                            )
                        }
                    }
                }
            }

            // Navigation chrome: vertical rail on landscape, bottom bar on portrait.
            val reselectExpressiveTab: (Int) -> Unit = { tabIndex ->
                val targetGrid = gridStates[tabIndex]
                coroutineScope.launch {
                    if (targetGrid.firstVisibleItemIndex > 12) {
                        targetGrid.scrollToItem(12)
                    }
                    targetGrid.animateScrollToItem(0)
                }
                if (!appListViewModel.isLoading) {
                    isPullRefreshing = true
                    appListViewModel.loadApps()
                }
            }
            if (isLandscapeLayout) {
                if (isExpressive) {
                    ExpressiveVerticalNavRail(
                        selectedIndex = pagerState.targetPage,
                        onSelect = switchToTab,
                        onReselect = reselectExpressiveTab,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                } else {
                    LiquidVerticalNavRail(
                        selectedIndex = pagerState.targetPage,
                        onSelect = switchToTab,
                        backdrop = activeBackdrop,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .horizontalSafeDrawingPadding()
                            .padding(
                                start = 16.dp,
                                top = statusBarTop + 58.dp,
                                bottom = navBarBottom + 8.dp,
                            ),
                    )
                }
            } else if (isExpressive) {
                ExpressiveBottomNavBar(
                    selectedIndex = pagerState.targetPage,
                    onSelect = switchToTab,
                    onReselect = reselectExpressiveTab,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            } else {
                PortraitBottomDock(
                    selectedIndex = pagerState.targetPage,
                    onSelectTab = switchToTab,
                    appListViewModel = appListViewModel,
                    searchActive = homeSearchActive,
                    onSearchActiveChange = { homeSearchActive = it },
                    backdrop = activeBackdrop,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            // Right-edge alphabet fast-scroll rail placed above the action pill and nav chrome so the floating bubble is never occluded.
            val currentAppType = AppsType.entries[pagerState.currentPage]
            val currentTabApps = appListViewModel.appsFor(currentAppType)
            val isScrollerVisible = currentTabApps.isNotEmpty() && !appListViewModel.isLoading
            MainAlphabetFastScroller(
                currentAppType = currentAppType,
                currentTabApps = currentTabApps,
                appListViewModel = appListViewModel,
                gridState = gridStates[pagerState.currentPage],
                activeBackdrop = if (actionPillProgress > 0.005f) actionPillCombinedBackdrop else activeBackdrop,
                scrollerBackdrop = if (recordScrollerBackdrop) scrollerBackdrop else null,
                isLandscapeLayout = isLandscapeLayout,
                isExpressive = isExpressive,
                portraitSearchActive = portraitImeAware,
                maxHeight = maxHeight,
                topClearance = topClearance,
                navBarBottom = navBarBottom,
                inspectorClearance = inspectorClearance,
            )

            // Wide landscape Master-Detail Liquid Glass side inspector pane.
            val inspectorOpenProgress by animateFloatAsState(
                targetValue = if (useSplitInspector && inspectedApp != null) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                label = "inspectorOpenProgress",
            )
            val isInspectorVisible = useSplitInspector && inspectorOpenProgress > 0.005f && lastInspectedApp != null
            LaunchedEffect(isInspectorVisible) {
                if (!isInspectorVisible) {
                    inspectorBackProgress = 0f
                    inspectorBackStartTouchY = Float.NaN
                    inspectorBackOffsetY = 0f
                }
            }
            LaunchedEffect(inspectedApp?.packageName) {
                if (inspectedApp != null) {
                    inspectorBackProgress = 0f
                    inspectorBackStartTouchY = Float.NaN
                    inspectorBackOffsetY = 0f
                }
            }
            if (isInspectorVisible) {
                val displayApp = inspectedApp ?: lastInspectedApp!!
                val inspectorBackDir = if (inspectorBackEdge == 0) 1f else -1f
                val inspectorAlpha = (inspectorOpenProgress * (1f - 0.45f * inspectorBackProgress)).fastCoerceIn(0f, 1f)
                val isReducedBlur = LocalReducedBlur.current
                val selectionEnabled = displayApp.badgeInfo != AppBadgeInfo.UNSAFE || allowUnsafeUninstalls
                val inspectorLayerTransform: GraphicsLayerScope.() -> Unit = {
                    val slidePx = (inspectorWidth.toPx() + 32.dp.toPx()) * (1f - inspectorOpenProgress)
                    translationX = slidePx + inspectorBackDir * 24.dp.toPx() * inspectorBackProgress
                    translationY = inspectorBackOffsetY
                    val backScale = 1f - 0.06f * inspectorBackProgress
                    scaleX = backScale
                    scaleY = backScale
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (inspectorBackdrop != null) Modifier.layerBackdrop(inspectorBackdrop) else Modifier),
                ) {
                    AppInspectorPane(
                        appInfo = displayApp,
                        icon = appListViewModel.iconFor(displayApp),
                        isSelected = displayApp.packageName in appListViewModel.selectedApps,
                        selectionEnabled = selectionEnabled,
                        onToggleSelect = { checked ->
                            if (checked) {
                                appListViewModel.selectedApps.add(displayApp.packageName)
                            } else {
                                appListViewModel.selectedApps.remove(displayApp.packageName)
                            }
                        },
                        platform = platform,
                        handler = handler,
                        backdrop = activeBackdrop,
                        surfaceAlpha = if (isExpressive || isReducedBlur) inspectorAlpha else inspectorOpenProgress.fastCoerceIn(0f, 1f),
                        shadowAlphaScale = (1f - inspectorBackProgress).fastCoerceIn(0f, 1f),
                        layerTransform = inspectorLayerTransform,
                        onClose = { selectedAppPackageName = null },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .horizontalSafeDrawingPadding()
                            .padding(top = if (isExpressive) 64.dp else 56.dp, bottom = 14.dp, end = 16.dp)
                            .width(inspectorWidth)
                            .fillMaxHeight(),
                    )
                }
            }

            // Floating draggable Liquid Glass top bar placed above AppInspectorPane so dragged
            // landscape search/action capsules render on top of and refract the detail card.
            val topBarBackdrop = if (isInspectorVisible) inspectorOverlayBackdrop else activeBackdrop
            val anyTopMenuOpen = showFiltersMenu || showMoreOptionsMenu
            val operatingProgress by animateFloatAsState(
                targetValue = if (appListViewModel.isOperating) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                label = "operatingProgress",
            )
            val activeRefreshIdle = !isPullRefreshing &&
                activePullOffset <= 1f &&
                refreshStates[currentPage].refreshState == CantaRefreshState.Idle
            val badgeLoadingProgress by animateFloatAsState(
                targetValue = if (appListViewModel.isLoadingBadges && !anyTopMenuOpen && !appListViewModel.isOperating && activeRefreshIdle) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                label = "badgeLoadingProgress",
            )
            Column(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CantaTopBar(
                    appListViewModel = appListViewModel,
                    onFilterClick = {
                        showMoreOptionsMenu = false
                        showFiltersMenu = !showFiltersMenu
                    },
                    onMoreClick = {
                        showFiltersMenu = false
                        showMoreOptionsMenu = !showMoreOptionsMenu
                    },
                    activeMenuIndex = when {
                        showFiltersMenu -> 1
                        showMoreOptionsMenu -> 2
                        else -> null
                    },
                    backdrop = topBarBackdrop,
                    isLandscape = isLandscapeLayout,
                    canScrollToTop = canScrollActiveTop,
                    searchActive = homeSearchActive,
                    onSearchActiveChange = { homeSearchActive = it },
                    onSearchFocusedChange = { homeSearchFocused = it },
                    onTitleDoubleTap = {
                        val targetGrid = gridStates[pagerState.currentPage]
                        coroutineScope.launch {
                            if (targetGrid.firstVisibleItemIndex > 12) {
                                targetGrid.scrollToItem(12)
                            }
                            targetGrid.animateScrollToItem(0)
                        }
                    },
                )
                if (operatingProgress > 0.005f) {
                    val pillShape = CAPSULE_SHAPE
                    val opTransform: GraphicsLayerScope.() -> Unit = {
                        val s = lerp(0.92f, 1f, operatingProgress)
                        scaleX = s
                        scaleY = s
                        translationY = -10.dp.toPx() * (1f - operatingProgress)
                    }
                    Row(
                        modifier = Modifier
                            .padding(
                                top = if (isLandscapeLayout) 10.dp else 6.dp,
                                start = gridIndicatorStart,
                                end = gridIndicatorEnd,
                            )
                            .then(if (isExpressive || topBarBackdrop == null) Modifier.graphicsLayer(opTransform) else Modifier)
                            .then(
                                if (isExpressive) {
                                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer, pillShape)
                                } else {
                                    Modifier.liquidGlassSurface(
                                        backdrop = topBarBackdrop,
                                        shape = pillShape,
                                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                                        chromaticAberration = false,
                                        surfaceAlpha = operatingProgress,
                                        layerTransform = opTransform,
                                    )
                                },
                            )
                            .clip(pillShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .then(if (isExpressive || topBarBackdrop == null) Modifier.alpha(operatingProgress) else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = if (isExpressive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(Res.string.operating_apps),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isExpressive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                if (badgeLoadingProgress > 0.005f) {
                    val pillShape = CAPSULE_SHAPE
                    val badgeTransform: GraphicsLayerScope.() -> Unit = {
                        val s = lerp(0.92f, 1f, badgeLoadingProgress)
                        scaleX = s
                        scaleY = s
                        translationY = -10.dp.toPx() * (1f - badgeLoadingProgress)
                    }
                    Row(
                        modifier = Modifier
                            .padding(
                                top = if (isLandscapeLayout) 10.dp else 6.dp,
                                start = gridIndicatorStart,
                                end = gridIndicatorEnd,
                            )
                            .then(if (isExpressive || topBarBackdrop == null) Modifier.graphicsLayer(badgeTransform) else Modifier)
                            .then(
                                if (isExpressive) {
                                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer, pillShape)
                                } else {
                                    Modifier.liquidGlassSurface(
                                        backdrop = topBarBackdrop,
                                        shape = pillShape,
                                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                                        chromaticAberration = false,
                                        surfaceAlpha = badgeLoadingProgress,
                                        layerTransform = badgeTransform,
                                    )
                                },
                            )
                            .clip(pillShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .then(if (isExpressive || topBarBackdrop == null) Modifier.alpha(badgeLoadingProgress) else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = if (isExpressive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(Res.string.loading_badges),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isExpressive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                val editBannerProgress by animateFloatAsState(
                    targetValue = if (presetEditMode && !anyTopMenuOpen && !appListViewModel.isOperating) 1f else 0f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                    label = "presetEditBannerProgress",
                )
                if (editBannerProgress > 0.005f) {
                    val pillShape = CAPSULE_SHAPE
                    val totalSelected = appListViewModel.selectedApps.size
                    val baseline = presetEditBaseline.orEmpty()
                    val addedCount by remember(baseline, appListViewModel) {
                        derivedStateOf { appListViewModel.selectedApps.count { it !in baseline } }
                    }
                    val removedCount by remember(baseline, appListViewModel) {
                        derivedStateOf { baseline.count { it !in appListViewModel.selectedApps } }
                    }
                    val editBackDir = if (presetEditBackEdge == 0) 1f else -1f
                    val bannerAlpha = (editBannerProgress * (1f - 0.40f * presetEditBackProgress)).fastCoerceIn(0f, 1f)
                    val bannerTransform: GraphicsLayerScope.() -> Unit = {
                        val s = lerp(0.92f, 1f, editBannerProgress) * (1f - 0.06f * presetEditBackProgress)
                        scaleX = s
                        scaleY = s
                        translationX = editBackDir * 18.dp.toPx() * presetEditBackProgress
                        translationY = -10.dp.toPx() * (1f - editBannerProgress)
                    }
                    Row(
                        modifier = Modifier
                            .padding(
                                top = if (isLandscapeLayout) 10.dp else 6.dp,
                                start = gridIndicatorStart,
                                end = gridIndicatorEnd,
                            )
                            .then(if (isExpressive || topBarBackdrop == null) Modifier.graphicsLayer(bannerTransform) else Modifier)
                            .then(
                                if (isExpressive) {
                                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer, pillShape)
                                } else {
                                    Modifier.liquidGlassSurface(
                                        backdrop = topBarBackdrop,
                                        shape = pillShape,
                                        blurRadius = SaltGlassDefaults.RegularBlurRadius,
                                        refractionHeight = SaltGlassDefaults.RegularRefractionHeight,
                                        refractionAmount = SaltGlassDefaults.RegularRefractionAmount,
                                        chromaticAberration = false,
                                        surfaceAlpha = bannerAlpha,
                                        layerTransform = bannerTransform,
                                    )
                                },
                            )
                            .clip(pillShape)
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .then(if (isExpressive || topBarBackdrop == null) Modifier.alpha(bannerAlpha) else Modifier),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val bannerBaseFg = if (isExpressive) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        val bannerMutedFg = if (isExpressive) {
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = stringResource(Res.string.preset_edit_total, totalSelected),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = bannerBaseFg,
                            maxLines = 1,
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelLarge,
                            color = bannerMutedFg,
                        )
                        Text(
                            text = stringResource(Res.string.preset_edit_added, addedCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (addedCount > 0) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (addedCount > 0) GreenOk else bannerMutedFg,
                            maxLines = 1,
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelLarge,
                            color = bannerMutedFg,
                        )
                        Text(
                            text = stringResource(Res.string.preset_edit_removed, removedCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (removedCount > 0) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (removedCount > 0) MaterialTheme.colorScheme.error else bannerMutedFg,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Include the floating action pill, index rail, and split inspector pane in the backdrop sampled by overlays above them.
            val hasActionPill = actionPillProgress > 0.005f
            val overlayBackdrop = if (activeBackdrop == null) {
                null
            } else {
                val layers = buildList<Backdrop>(4) {
                    add(activeBackdrop)
                    if (actionPillBackdrop != null && hasActionPill) add(actionPillBackdrop)
                    if (scrollerBackdrop != null && recordScrollerBackdrop && isScrollerVisible) add(scrollerBackdrop)
                    if (inspectorBackdrop != null && isInspectorVisible) add(inspectorBackdrop)
                }
                if (layers.size == 1) activeBackdrop
                else rememberCombinedBackdrop(*layers.toTypedArray())
            }

            // In-window Liquid Glass popover menus (outside layerBackdrop to prevent recursive capture).
            FiltersMenu(
                showMenu = showFiltersMenu,
                onDismiss = { showFiltersMenu = false },
                appListViewModel = appListViewModel,
                backdrop = overlayBackdrop,
            )

            MoreOptionsMenu(
                showMenu = showMoreOptionsMenu,
                showBadgeInfoDialog = mainViewModel::showBadgesExplanation,
                navigateToPage = navigateToPage,
                onDismiss = { showMoreOptionsMenu = false },
                backdrop = overlayBackdrop,
            )

            CompositionLocalProvider(LocalLiquidBackdrop provides overlayBackdrop) {
                // On portrait or narrower landscape screens, show AppInfoDialog modally.
                val modalApp = inspectedApp
                if (!useSplitInspector && modalApp != null) {
                    val modalSelectionEnabled = modalApp.badgeInfo != AppBadgeInfo.UNSAFE || allowUnsafeUninstalls
                    AppInfoDialog(
                        appInfo = modalApp,
                        platform = platform,
                        handler = handler,
                        onDismiss = { selectedAppPackageName = null },
                        icon = appListViewModel.iconFor(modalApp),
                        isSelected = modalApp.packageName in appListViewModel.selectedApps,
                        selectionEnabled = modalSelectionEnabled,
                        onToggleSelect = { checked ->
                            if (checked) {
                                appListViewModel.selectedApps.add(modalApp.packageName)
                            } else {
                                appListViewModel.selectedApps.remove(modalApp.packageName)
                            }
                        },
                    )
                }

                MainDialogs(
                    handler = handler,
                    platform = platform,
                    mainViewModel = mainViewModel,
                    showRiskDialog = showRiskDialog,
                    settingsViewModel = settingsViewModel,
                    closeApp = closeApp,
                    onNavigateToLogs = { navigateToPage(Screen.Logs.route) },
                    onNavigateToSettings = { navigateToPage(Screen.Settings.route) },
                )
            }
        }
    }
}

private data class PillStyle(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val contentColor: Color,
)

/** Isolated composable reading `WindowInsets.ime` only while portrait search is active. */
@Composable
private fun PortraitBottomEdgeBlur(
    activeBackdrop: Backdrop?,
    pageBg: Color,
    showBottomBlur: Boolean,
    portraitSearchActive: Boolean,
    navBarBottom: Dp,
    modifier: Modifier = Modifier,
) {
    val portraitImeLift = if (portraitSearchActive) {
        WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
    val liftBlurForIme = portraitImeLift > 0.dp
    ProgressiveEdgeBlur(
        backdrop = activeBackdrop,
        isTop = false,
        tintColor = pageBg,
        visible = showBottomBlur || liftBlurForIme,
        modifier = modifier
            .padding(bottom = portraitImeLift)
            .fillMaxWidth()
            .height((navBarBottom - portraitImeLift).coerceAtLeast(0.dp) + 88.dp),
    )
}

/**
 * Isolated wrapper for [AlphabetFastScroller] that reads `WindowInsets.ime` only while
 * portrait search is active and enables [scrollerBackdrop] capture only while overlays need it.
 */
@Composable
private fun MainAlphabetFastScroller(
    currentAppType: AppsType,
    currentTabApps: List<AppInfo>,
    appListViewModel: AppListViewModel,
    gridState: LazyGridState,
    activeBackdrop: Backdrop?,
    scrollerBackdrop: com.kyant.backdrop.backdrops.LayerBackdrop?,
    isLandscapeLayout: Boolean,
    isExpressive: Boolean,
    portraitSearchActive: Boolean,
    maxHeight: Dp,
    topClearance: Dp,
    navBarBottom: Dp,
    inspectorClearance: Dp,
) {
    if (currentTabApps.isEmpty() || appListViewModel.isLoading) return
    val currentHeaderCount by remember(currentAppType, appListViewModel) {
        derivedStateOf {
            val showSelectAll = currentAppType == AppsType.RESTRICTED ||
                currentAppType == AppsType.UNINSTALLED
            val hasSelected = appListViewModel.selectedApps.isNotEmpty() &&
                appListViewModel.selectedAppsSorted.any(currentAppType::matches)
            (if (showSelectAll) 1 else 0) + (if (hasSelected) 1 else 0)
        }
    }
    val scrollerBottomPadding = if (isLandscapeLayout) {
        navBarBottom + 14.dp
    } else if (isExpressive) {
        val imeBottom = if (portraitSearchActive) {
            WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        } else {
            0.dp
        }
        if (imeBottom > 0.dp) imeBottom + 12.dp else navBarBottom + 86.dp
    } else {
        val imeBottom = if (portraitSearchActive) {
            WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        } else {
            0.dp
        }
        maxOf(navBarBottom, imeBottom) + FLOATING_BOTTOM_NAV_CLEARANCE
    }
    if (maxHeight - topClearance - scrollerBottomPadding < 110.dp) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (scrollerBackdrop != null) Modifier.layerBackdrop(scrollerBackdrop) else Modifier),
    ) {
        AlphabetFastScroller(
            apps = currentTabApps,
            headerItemCount = currentHeaderCount,
            gridState = gridState,
            backdrop = activeBackdrop,
            topPadding = topClearance,
            bottomPadding = scrollerBottomPadding,
            endPadding = inspectorClearance,
            visible = true,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/** Renders [MainViewModel.dialog] (once, outside the pager) and the startup disclaimer. */
@Composable
private fun MainDialogs(
    handler: CantaHandler,
    platform: CantaPlatform,
    mainViewModel: MainViewModel,
    showRiskDialog: Boolean,
    settingsViewModel: SettingsViewModel,
    closeApp: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    if (showRiskDialog) {
        NoWarrantyDialog(onProceed = settingsViewModel::acceptRiskDialog, onCancel = closeApp)
    }

    when (val dialog = mainViewModel.dialog) {
        null -> {}
        is MainDialog.ChooseAction -> {
            val privilegeSnapshot by handler.privilegeSnapshot.collectAsStateWithLifecycle()
            LaunchedEffect(dialog) {
                handler.refreshPrivilegeSnapshot()
            }
            AppActionDialog(
                appsType = dialog.appsType,
                appCount = dialog.appCount,
                shizukuAuthorized = privilegeSnapshot.isShizukuActive,
                dhizukuAuthorized = privilegeSnapshot.isDhizukuActive,
                rootAuthorized = privilegeSnapshot.isRootActive,
                onSelect = mainViewModel::onActionSelected,
                onDismiss = mainViewModel::dismissDialog,
            )
        }
        is MainDialog.ConfirmUninstall -> UninstallAppsDialog(
            appCount = dialog.appCount,
            canResetToFactory = dialog.canResetToFactory,
            onDismiss = mainViewModel::dismissDialog,
            onAgree = mainViewModel::onUninstallConfirmed,
        )
        is MainDialog.ConfirmReinstall -> ReinstallAppsDialog(
            appCount = dialog.appCount,
            onDismiss = mainViewModel::dismissDialog,
            onAgree = mainViewModel::onReinstallConfirmed,
        )
        is MainDialog.Success -> SuccessDialog(
            count = dialog.count,
            action = dialog.action,
            customMessage = dialog.customMessage,
            onDismissRequest = mainViewModel::dismissDialog,
        )
        is MainDialog.OperationIncomplete -> OperationIncompleteDialog(
            succeeded = dialog.succeeded,
            unconfirmedPackages = dialog.unconfirmedPackages,
            action = dialog.action,
            failureReasons = dialog.failureReasons,
            customTitle = dialog.customTitle,
            customSuccessMessage = dialog.customSuccessMessage,
            onViewLogs = {
                mainViewModel.dismissDialog()
                onNavigateToLogs()
            },
            onDismissRequest = mainViewModel::dismissDialog,
        )
        MainDialog.ShizukuSetup -> ShizukuRequirementDialog(
            onClose = mainViewModel::onShizukuSetupClosed,
            handler = handler,
            platform = platform,
            onOpenSettings = {
                mainViewModel.dismissDialog()
                onNavigateToSettings()
            },
            onEnableShizukuMode = {
                settingsViewModel.saveShizukuModeEnabled(true)
                handler.setShizukuModeEnabled(true)
            },
            onEnableDhizukuMode = {
                settingsViewModel.saveDhizukuModeEnabled(true)
                handler.setDhizukuModeEnabled(true)
            },
            onRootModeGranted = {
                settingsViewModel.saveRootModeEnabled(true)
                handler.setRootModeEnabled(true)
            },
        )
        MainDialog.ExplainBadges -> ExplainBadgesDialog(onDismissRequest = mainViewModel::dismissDialog)
        is MainDialog.DeviceChooser -> DeviceChooserDialog(
            devices = dialog.devices,
            isLoading = dialog.isLoading,
            discovery = handler.deviceDiscovery,
            connectionSupported = handler.connectionSupported,
            onRefresh = mainViewModel::refreshDevices,
            onSystemPick = mainViewModel::pickSystemDevice,
            onSelect = mainViewModel::selectDevice,
            onDismiss = mainViewModel::dismissDialog,
        )
    }
}
