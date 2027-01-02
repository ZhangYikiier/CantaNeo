package io.github.samolego.canta.ui

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.samolego.canta.core.CantaAppDependencies
import io.github.samolego.canta.core.DeviceUser
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.preset.PresetAppAction
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.dhizuku_permission_denied
import io.github.samolego.canta.generated.resources.dhizuku_permission_granted
import io.github.samolego.canta.generated.resources.dhizuku_status_not_available
import io.github.samolego.canta.generated.resources.dhizuku_status_not_running
import io.github.samolego.canta.generated.resources.preset_edit_saved_summary
import io.github.samolego.canta.generated.resources.preset_save_error
import io.github.samolego.canta.generated.resources.root_permission_denied
import io.github.samolego.canta.generated.resources.root_permission_granted
import io.github.samolego.canta.generated.resources.shizuku_permission_denied
import io.github.samolego.canta.generated.resources.shizuku_permission_granted
import io.github.samolego.canta.generated.resources.shizuku_status_not_available
import io.github.samolego.canta.generated.resources.shizuku_status_not_running
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.PlatformBackHandler
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.dialog.DHIZUKU_GITHUB_URL
import io.github.samolego.canta.ui.navigation.CantaBackStackHost
import io.github.samolego.canta.ui.navigation.Screen
import io.github.samolego.canta.ui.navigation.rememberCantaBackStackController
import io.github.samolego.canta.ui.screen.AboutScreen
import io.github.samolego.canta.ui.screen.LogsScreen
import io.github.samolego.canta.ui.screen.MainScreen
import io.github.samolego.canta.ui.screen.OpenSourceLicensesScreen
import io.github.samolego.canta.ui.screen.PresetsScreen
import io.github.samolego.canta.ui.screen.SettingsAdvancedScreen
import io.github.samolego.canta.ui.screen.SettingsAppearanceScreen
import io.github.samolego.canta.ui.screen.SettingsPrivilegeScreen
import io.github.samolego.canta.ui.screen.SettingsScreen
import io.github.samolego.canta.ui.screen.SettingsSearchCapabilities
import io.github.samolego.canta.ui.screen.SponsorScreen
import io.github.samolego.canta.ui.screen.TelemetryCleanerScreen
import io.github.samolego.canta.ui.theme.CantaTheme
import io.github.samolego.canta.ui.theme.LocalPredictiveBackEnabled
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.MainViewModel
import io.github.samolego.canta.ui.viewmodel.PresetsViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString

private class ToggleableHapticFeedback(
    var delegate: HapticFeedback,
    var enabled: Boolean,
) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        if (enabled) {
            delegate.performHapticFeedback(hapticFeedbackType)
        }
    }
}

/** The app's root composable, shared by the Android, desktop and web entry points. */
@Composable
fun CantaApp(
    deps: CantaAppDependencies,
    closeApp: () -> Unit,
    onRootBack: () -> Unit = closeApp,
    onDarkThemeChanged: (Boolean) -> Unit = {},
    onHapticFeedbackChanged: (Boolean) -> Unit = {},
    appViewModelStoreOwner: ViewModelStoreOwner? = null,
) {
    val themeMode by deps.settings.themeModeFlow.collectAsStateWithLifecycle()
    val uiStyle by deps.settings.uiStyleFlow.collectAsStateWithLifecycle()
    val isPowerSaveMode by deps.platform.isPowerSaveMode.collectAsStateWithLifecycle()
    val predictiveBackEnabled by deps.settings.predictiveBackEnabledFlow.collectAsStateWithLifecycle()
    val dynamicColorEnabled by deps.settings.dynamicColorEnabledFlow.collectAsStateWithLifecycle()
    val customSeedColor by deps.settings.customSeedColorFlow.collectAsStateWithLifecycle()
    val hapticFeedbackEnabled by deps.settings.hapticFeedbackEnabledFlow.collectAsStateWithLifecycle()
    val powerSaveGuardEnabled by deps.settings.powerSaveGuardEnabledFlow.collectAsStateWithLifecycle()
    val effectivePowerSave = isPowerSaveMode && powerSaveGuardEnabled
    val effectiveHapticEnabled = hapticFeedbackEnabled && !effectivePowerSave
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    LaunchedEffect(darkTheme) {
        onDarkThemeChanged(darkTheme)
    }
    LaunchedEffect(effectiveHapticEnabled) {
        onHapticFeedbackChanged(effectiveHapticEnabled)
    }
    val platformHaptic = LocalHapticFeedback.current
    val gatedHaptic = remember {
        ToggleableHapticFeedback(delegate = platformHaptic, enabled = effectiveHapticEnabled)
    }
    gatedHaptic.delegate = platformHaptic
    gatedHaptic.enabled = effectiveHapticEnabled
    CantaTheme(
        darkTheme = darkTheme,
        uiStyle = uiStyle,
        reducedBlur = effectivePowerSave,
        predictiveBackEnabled = predictiveBackEnabled,
        dynamicColorEnabled = dynamicColorEnabled,
        customSeedColor = customSeedColor,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = io.github.samolego.canta.ui.component.cantaPageBackgroundColor(),
        ) {
            val defaultOverscroll = LocalOverscrollFactory.current
            CompositionLocalProvider(
                LocalOverscrollFactory provides if (uiStyle == AppUiStyle.MATERIAL_EXPRESSIVE) defaultOverscroll else null,
                LocalHapticFeedback provides gatedHaptic,
            ) {
                CantaNavigation(deps, closeApp, onRootBack, uiStyle, appViewModelStoreOwner)
            }
        }
    }
}

@Composable
private fun CantaNavigation(
    deps: CantaAppDependencies,
    closeApp: () -> Unit,
    onRootBack: () -> Unit,
    uiStyle: AppUiStyle,
    appViewModelStoreOwner: ViewModelStoreOwner? = null,
) {
    val handler = deps.handler
    val platform = deps.platform

    val backStack = rememberCantaBackStackController(Screen.Main.route)
    val coroutineScope = rememberCoroutineScope()
    val vmOwner = appViewModelStoreOwner ?: checkNotNull(LocalViewModelStoreOwner.current)

    val appListViewModel: AppListViewModel = viewModel(viewModelStoreOwner = vmOwner) {
        AppListViewModel(handler, deps.bloatRepository)
    }
    val settingsViewModel: SettingsViewModel = viewModel(viewModelStoreOwner = vmOwner) {
        SettingsViewModel(deps.settings)
    }
    val presetViewModel: PresetsViewModel = viewModel(viewModelStoreOwner = vmOwner) {
        PresetsViewModel(deps.presetStore, handler, platform)
    }
    var savedEditingPresetUuid by rememberSaveable { mutableStateOf(presetViewModel.editingPreset?.uuid) }
    remember(savedEditingPresetUuid) {
        if (presetViewModel.editingPreset == null && savedEditingPresetUuid != null) {
            presetViewModel.restoreEditingPreset(savedEditingPresetUuid)
        }
        true
    }
    LaunchedEffect(presetViewModel.editingPreset) {
        savedEditingPresetUuid = presetViewModel.editingPreset?.uuid
    }
    val mainViewModel: MainViewModel = viewModel(viewModelStoreOwner = vmOwner) {
        MainViewModel(handler, platform, deps.settings, appListViewModel)
    }
    val privilegeSnapshot by handler.privilegeSnapshot.collectAsStateWithLifecycle()
    LifecycleResumeEffect(handler) {
        handler.refreshPrivilegeSnapshot()
        onPauseOrDispose {}
    }
    LaunchedEffect(platform, appListViewModel) {
        platform.memoryTrimEvents.collect { keepMax ->
            appListViewModel.trimIconCache(keepMax = keepMax)
        }
    }
    LaunchedEffect(platform, appListViewModel) {
        platform.appListRefreshEvents.collect {
            appListViewModel.loadApps()
        }
    }

    // Hoisted so preset-applying reads the current tab on demand without recomposing NavHost on swipe,
    // and each tab preserves its scroll position across tab switches and secondary page navigation.
    val pagerState = rememberPagerState(pageCount = { AppsType.entries.size })
    val installedGridState = rememberLazyGridState()
    val restrictedGridState = rememberLazyGridState()
    val uninstalledGridState = rememberLazyGridState()
    val gridStates = remember(installedGridState, restrictedGridState, uninstalledGridState) {
        listOf(installedGridState, restrictedGridState, uninstalledGridState)
    }
    val isMainRoute = backStack.currentRoute == Screen.Main.route
    var savedUserId by rememberSaveable { mutableStateOf(handler.selectedUserId) }
    var hasDeviceUsers by remember { mutableStateOf(false) }
    LaunchedEffect(
        privilegeSnapshot.isRootActive,
        privilegeSnapshot.isShizukuActive,
        privilegeSnapshot.isDhizukuActive,
    ) {
        if (handler.isAuthorized) {
            val users = handler.availableUsers()
            hasDeviceUsers = users.size > 1
            val targetId = savedUserId
            if (targetId != null && targetId != handler.selectedUserId && users.any { it.id == targetId }) {
                handler.selectUser(targetId)
                appListViewModel.clearIconsForUserSwitch()
                appListViewModel.loadApps()
            }
        } else {
            hasDeviceUsers = false
        }
    }
    val settingsSearchCapabilities = remember(
        hasDeviceUsers,
        handler.supportsRoot,
        handler.supportsShizuku,
        handler.supportsDhizuku,
    ) {
        SettingsSearchCapabilities(
            hasDeviceUsers = hasDeviceUsers,
            supportsRoot = handler.supportsRoot,
            supportsShizuku = handler.supportsShizuku,
            supportsDhizuku = handler.supportsDhizuku,
        )
    }
    var pendingSettingsFocus by remember { mutableStateOf<Pair<String, String>?>(null) }
    val navigateSettingsTarget: (String, String?) -> Unit = { targetRoute, focusKey ->
        pendingSettingsFocus = focusKey?.let { targetRoute to it }
        backStack.navigate(targetRoute, launchSingleTop = true)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(platform) {
        platform.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscapeLayout = maxWidth > maxHeight && maxWidth >= 600.dp
        CantaBackStackHost(
            controller = backStack,
            modifier = Modifier.fillMaxSize(),
        ) { route ->
            when (route) {
                Screen.Main.route -> {
                    PlatformBackHandler(
                        enabled = !LocalPredictiveBackEnabled.current,
                        onBack = onRootBack,
                    )
                    MainScreen(
                        handler = handler,
                        platform = platform,
                        pagerState = pagerState,
                        gridStates = gridStates,
                        mainViewModel = mainViewModel,
                        appListViewModel = appListViewModel,
                        settingsViewModel = settingsViewModel,
                        presetEditBaseline = presetViewModel.editingPreset?.apps,
                        onPresetEditFinish = {
                            val preset = presetViewModel.editingPreset ?: return@MainScreen
                            val newApps = appListViewModel.selectedApps.toSet()
                            val byPackage = appListViewModel.apps.associateBy { it.packageName }
                            val mergedActions = newApps.associateWith { pkg ->
                                if (pkg in preset.apps) {
                                    preset.actionFor(pkg)
                                } else {
                                    byPackage[pkg]?.currentControlState ?: PresetAppAction.UNINSTALL
                                }
                            }
                            val addedCount = newApps.count { it !in preset.apps }
                            val removedCount = preset.apps.count { it !in newApps }
                            presetViewModel.setPresetApps(
                                preset = preset,
                                newApps = newApps,
                                newAppActions = mergedActions,
                                onSuccess = {
                                    appListViewModel.selectedApps.clear()
                                    presetViewModel.editingPreset = null
                                    savedEditingPresetUuid = null
                                    coroutineScope.launch {
                                        platform.showMessage(
                                            getString(Res.string.preset_edit_saved_summary, newApps.size, addedCount, removedCount)
                                        )
                                    }
                                    backStack.navigate(Screen.Presets.route, launchSingleTop = true)
                                },
                                onError = {
                                    coroutineScope.launch { platform.showMessage(getString(Res.string.preset_save_error)) }
                                },
                            )
                        },
                        onPresetEditCancel = {
                            appListViewModel.selectedApps.clear()
                            presetViewModel.editingPreset = null
                            savedEditingPresetUuid = null
                            backStack.navigate(Screen.Presets.route, launchSingleTop = true)
                        },
                        navigateToPage = { targetRoute -> backStack.navigate(targetRoute, launchSingleTop = true) },
                        closeApp = closeApp,
                    )
                }
                Screen.Logs.route -> {
                    LogsScreen(
                        platform = platform,
                        onNavigateBack = { backStack.navigateUp() },
                    )
                }
                Screen.Settings.route -> {
                    SettingsScreen(
                        onNavigateBack = { backStack.navigateUp() },
                        onNavigateToPrivilege = {
                            pendingSettingsFocus = null
                            backStack.navigate(Screen.SettingsPrivilege.route, launchSingleTop = true)
                        },
                        onNavigateToAppearance = {
                            pendingSettingsFocus = null
                            backStack.navigate(Screen.SettingsAppearance.route, launchSingleTop = true)
                        },
                        onNavigateToAdvanced = {
                            pendingSettingsFocus = null
                            backStack.navigate(Screen.SettingsAdvanced.route, launchSingleTop = true)
                        },
                        onNavigateToAbout = {
                            pendingSettingsFocus = null
                            backStack.navigate(Screen.About.route, launchSingleTop = true)
                        },
                        onNavigateToRoute = navigateSettingsTarget,
                        settingsViewModel = settingsViewModel,
                        searchCapabilities = settingsSearchCapabilities,
                    )
                }
                Screen.SettingsPrivilege.route -> {
                    var deviceUsers by remember { mutableStateOf(emptyList<DeviceUser>()) }
                    var selectedUserId by rememberSaveable { mutableStateOf(handler.selectedUserId) }
                    LaunchedEffect(
                        privilegeSnapshot.isRootActive,
                        privilegeSnapshot.isShizukuActive,
                        privilegeSnapshot.isDhizukuActive,
                    ) {
                        if (handler.isAuthorized) {
                            deviceUsers = handler.availableUsers()
                            selectedUserId = handler.selectedUserId
                        } else {
                            deviceUsers = emptyList()
                        }
                    }
                    SettingsPrivilegeScreen(
                        onNavigateBack = { backStack.navigateUp() },
                        settingsViewModel = settingsViewModel,
                        searchCapabilities = settingsSearchCapabilities,
                        onNavigateToRoute = navigateSettingsTarget,
                        initialFocusKey = pendingSettingsFocus?.takeIf { it.first == Screen.SettingsPrivilege.route }?.second,
                        onConsumeInitialFocusKey = {
                            if (pendingSettingsFocus?.first == Screen.SettingsPrivilege.route) {
                                pendingSettingsFocus = null
                            }
                        },
                        deviceUsers = deviceUsers,
                        selectedUserId = selectedUserId,
                        supportsRoot = handler.supportsRoot,
                        rootStatus = privilegeSnapshot.rootStatus,
                        onRootModeToggle = { enabled ->
                            coroutineScope.launch {
                                if (enabled) {
                                    val granted = handler.requestRootAuthorization()
                                    settingsViewModel.saveRootModeEnabled(granted)
                                    handler.setRootModeEnabled(granted)
                                    handler.refreshPrivilegeSnapshot(force = true)
                                    if (granted) {
                                        appListViewModel.loadApps()
                                    }
                                    platform.showMessage(
                                        getString(
                                            if (granted) Res.string.root_permission_granted
                                            else Res.string.root_permission_denied
                                        )
                                    )
                                } else {
                                    settingsViewModel.saveRootModeEnabled(false)
                                    handler.setRootModeEnabled(false)
                                    handler.refreshPrivilegeSnapshot(force = true)
                                    appListViewModel.loadApps()
                                }
                            }
                        },
                        supportsShizuku = handler.supportsShizuku,
                        shizukuStatus = privilegeSnapshot.shizukuStatus,
                        onShizukuModeToggle = { enabled ->
                            coroutineScope.launch {
                                if (enabled) {
                                    val current = withContext(Dispatchers.IO) { handler.privilegeStatus }
                                    handler.refreshPrivilegeSnapshot(force = true)
                                    when (current) {
                                        PrivilegeStatus.ACTIVE -> {
                                            settingsViewModel.saveShizukuModeEnabled(true)
                                            handler.setShizukuModeEnabled(true)
                                            appListViewModel.loadApps()
                                            platform.showMessage(getString(Res.string.shizuku_permission_granted))
                                        }
                                        PrivilegeStatus.NOT_AUTHORIZED -> {
                                            val granted = handler.requestShizukuAuthorization()
                                            if (granted) {
                                                settingsViewModel.saveShizukuModeEnabled(true)
                                                handler.setShizukuModeEnabled(true)
                                                appListViewModel.loadApps()
                                            }
                                            handler.refreshPrivilegeSnapshot(force = true)
                                            platform.showMessage(
                                                getString(
                                                    if (granted) Res.string.shizuku_permission_granted
                                                    else Res.string.shizuku_permission_denied
                                                )
                                            )
                                        }
                                        PrivilegeStatus.NOT_RUNNING -> {
                                            platform.showMessage(getString(Res.string.shizuku_status_not_running))
                                            if (!platform.openShizukuApp()) {
                                                platform.openUrl("https://github.com/RikkaApps/Shizuku")
                                            }
                                        }
                                        PrivilegeStatus.NOT_AVAILABLE -> {
                                            platform.showMessage(getString(Res.string.shizuku_status_not_available))
                                        }
                                    }
                                } else {
                                    settingsViewModel.saveShizukuModeEnabled(false)
                                    handler.setShizukuModeEnabled(false)
                                    handler.refreshPrivilegeSnapshot(force = true)
                                    appListViewModel.loadApps()
                                }
                            }
                        },
                        supportsDhizuku = handler.supportsDhizuku,
                        dhizukuStatus = privilegeSnapshot.dhizukuStatus,
                        onDhizukuModeToggle = { enabled ->
                            coroutineScope.launch {
                                if (enabled) {
                                    val current = withContext(Dispatchers.IO) { handler.dhizukuStatus }
                                    handler.refreshPrivilegeSnapshot(force = true)
                                    when (current) {
                                        PrivilegeStatus.ACTIVE -> {
                                            settingsViewModel.saveDhizukuModeEnabled(true)
                                            handler.setDhizukuModeEnabled(true)
                                            appListViewModel.loadApps()
                                            platform.showMessage(getString(Res.string.dhizuku_permission_granted))
                                        }
                                        PrivilegeStatus.NOT_AUTHORIZED -> {
                                            val granted = handler.requestDhizukuAuthorization()
                                            if (granted) {
                                                settingsViewModel.saveDhizukuModeEnabled(true)
                                                handler.setDhizukuModeEnabled(true)
                                                appListViewModel.loadApps()
                                            }
                                            handler.refreshPrivilegeSnapshot(force = true)
                                            platform.showMessage(
                                                getString(
                                                    if (granted) Res.string.dhizuku_permission_granted
                                                    else Res.string.dhizuku_permission_denied
                                                )
                                            )
                                        }
                                        PrivilegeStatus.NOT_RUNNING -> {
                                            platform.showMessage(getString(Res.string.dhizuku_status_not_running))
                                            if (!platform.openDhizukuApp()) {
                                                platform.openUrl(DHIZUKU_GITHUB_URL)
                                            }
                                        }
                                        PrivilegeStatus.NOT_AVAILABLE -> {
                                            platform.showMessage(getString(Res.string.dhizuku_status_not_available))
                                            if (!platform.openDhizukuApp()) {
                                                platform.openUrl(DHIZUKU_GITHUB_URL)
                                            }
                                        }
                                    }
                                } else {
                                    settingsViewModel.saveDhizukuModeEnabled(false)
                                    handler.setDhizukuModeEnabled(false)
                                    handler.refreshPrivilegeSnapshot(force = true)
                                    appListViewModel.loadApps()
                                }
                            }
                        },
                        onUserSelected = { id ->
                            coroutineScope.launch {
                                handler.selectUser(id)
                                selectedUserId = handler.selectedUserId
                                savedUserId = handler.selectedUserId
                                appListViewModel.selectedApps.clear()
                                appListViewModel.clearIconsForUserSwitch()
                                appListViewModel.loadApps()
                            }
                        },
                    )
                }
                Screen.SettingsAppearance.route -> {
                    SettingsAppearanceScreen(
                        onNavigateBack = { backStack.navigateUp() },
                        settingsViewModel = settingsViewModel,
                        searchCapabilities = settingsSearchCapabilities,
                        onNavigateToRoute = navigateSettingsTarget,
                        initialFocusKey = pendingSettingsFocus?.takeIf { it.first == Screen.SettingsAppearance.route }?.second,
                        onConsumeInitialFocusKey = {
                            if (pendingSettingsFocus?.first == Screen.SettingsAppearance.route) {
                                pendingSettingsFocus = null
                            }
                        },
                    )
                }
                Screen.SettingsAdvanced.route -> {
                    SettingsAdvancedScreen(
                        platform = platform,
                        onNavigateBack = { backStack.navigateUp() },
                        settingsViewModel = settingsViewModel,
                        searchCapabilities = settingsSearchCapabilities,
                        onNavigateToRoute = navigateSettingsTarget,
                        initialFocusKey = pendingSettingsFocus?.takeIf { it.first == Screen.SettingsAdvanced.route }?.second,
                        onConsumeInitialFocusKey = {
                            if (pendingSettingsFocus?.first == Screen.SettingsAdvanced.route) {
                                pendingSettingsFocus = null
                            }
                        },
                    )
                }
                Screen.About.route -> {
                    AboutScreen(
                        platform = platform,
                        onNavigateBack = { backStack.navigateUp() },
                        openDisclaimerOnLaunch = pendingSettingsFocus == (Screen.About.route to "disclaimer"),
                        onConsumeOpenDisclaimer = {
                            if (pendingSettingsFocus?.first == Screen.About.route) {
                                pendingSettingsFocus = null
                            }
                        },
                        onNavigateToLogs = {
                            backStack.navigate(Screen.Logs.route, launchSingleTop = true)
                        },
                        onNavigateToLicenses = {
                            backStack.navigate(Screen.OpenSourceLicenses.route, launchSingleTop = true)
                        },
                        onNavigateToSponsor = {
                            backStack.navigate(Screen.Sponsor.route, launchSingleTop = true)
                        },
                    )
                }
                Screen.OpenSourceLicenses.route -> {
                    OpenSourceLicensesScreen(
                        platform = platform,
                        onNavigateBack = { backStack.navigateUp() },
                    )
                }
                Screen.Sponsor.route -> {
                    SponsorScreen(
                        platform = platform,
                        onNavigateBack = { backStack.navigateUp() },
                    )
                }
                Screen.TelemetryCleaner.route -> {
                    TelemetryCleanerScreen(
                        platform = platform,
                        handler = handler,
                        appListViewModel = appListViewModel,
                        settingsViewModel = settingsViewModel,
                        shizukuAuthorized = privilegeSnapshot.isShizukuActive,
                        dhizukuAuthorized = privilegeSnapshot.isDhizukuActive,
                        rootAuthorized = privilegeSnapshot.isRootActive,
                        onNavigateBack = { backStack.navigateUp() },
                        onOpenSettings = {
                            backStack.navigate(Screen.Settings.route, launchSingleTop = true)
                        },
                        onNavigateToLogs = {
                            backStack.navigate(Screen.Logs.route, launchSingleTop = true)
                        },
                    )
                }
                Screen.Presets.route -> {
                    PresetsScreen(
                        platform = platform,
                        handler = handler,
                        presetViewModel = presetViewModel,
                        shizukuAuthorized = privilegeSnapshot.isShizukuActive,
                        dhizukuAuthorized = privilegeSnapshot.isDhizukuActive,
                        rootAuthorized = privilegeSnapshot.isRootActive,
                        onApplyPresetDiffs = { diffs ->
                            backStack.navigateUp()
                            mainViewModel.applyPresetDiffs(diffs)
                        },
                        onNavigateBack = { appliedPreset ->
                            val editing = presetViewModel.editingPreset
                            if (editing != null) {
                                appListViewModel.selectedApps.clear()
                                appListViewModel.selectedApps.addAll(editing.apps)
                            } else {
                                appliedPreset?.let { preset ->
                                    val currentAppsType = AppsType.entries[pagerState.currentPage]
                                    appListViewModel.selectedApps.clear()
                                    for (app in appListViewModel.apps) {
                                        if (app.packageName in preset.apps && currentAppsType.matches(app)) {
                                            appListViewModel.selectedApps.add(app.packageName)
                                        }
                                    }
                                }
                            }
                            backStack.navigateUp()
                        },
                        appListViewModel = appListViewModel,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .horizontalSafeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = if (isMainRoute && !isLandscapeLayout) 88.dp else 16.dp),
        ) { data ->
            val isExpressive = uiStyle == AppUiStyle.MATERIAL_EXPRESSIVE
            Surface(
                shape = if (isExpressive) RoundedCornerShape(12.dp) else CAPSULE_SHAPE,
                color = if (isExpressive) {
                    MaterialTheme.colorScheme.inverseSurface
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                },
                border = if (isExpressive) {
                    null
                } else {
                    BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                },
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(
                        start = 18.dp,
                        end = if (data.visuals.actionLabel != null) 8.dp else 18.dp,
                        top = 10.dp,
                        bottom = 10.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isExpressive) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    val actionLabel = data.visuals.actionLabel
                    if (actionLabel != null) {
                        TextButton(onClick = { data.performAction() }) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isExpressive) MaterialTheme.colorScheme.inversePrimary else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
