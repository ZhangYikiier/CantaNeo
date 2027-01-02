package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.DeviceUser
import io.github.samolego.canta.core.PrivilegeStatus
import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.data.bloat.DEFAULT_BLOAT_COMMITS_URL
import io.github.samolego.canta.data.bloat.DEFAULT_BLOAT_URL
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.allow_unsafe_selections
import io.github.samolego.canta.generated.resources.allow_unsafe_uninstalls_description
import io.github.samolego.canta.generated.resources.auth_required
import io.github.samolego.canta.generated.resources.auth_required_description
import io.github.samolego.canta.generated.resources.auto_update_bloat_list
import io.github.samolego.canta.generated.resources.auto_update_bloat_list_description
import io.github.samolego.canta.generated.resources.bloat_list_url
import io.github.samolego.canta.generated.resources.bloat_list_url_description
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.commits_url
import io.github.samolego.canta.generated.resources.commits_url_description
import io.github.samolego.canta.generated.resources.confirm
import io.github.samolego.canta.generated.resources.custom_theme_color_description
import io.github.samolego.canta.generated.resources.custom_theme_color_dialog_title
import io.github.samolego.canta.generated.resources.custom_theme_color_hex_button
import io.github.samolego.canta.generated.resources.custom_theme_color_hex_hint
import io.github.samolego.canta.generated.resources.custom_theme_color_invalid
import io.github.samolego.canta.generated.resources.custom_theme_color_title
import io.github.samolego.canta.generated.resources.device_user
import io.github.samolego.canta.generated.resources.device_user_description
import io.github.samolego.canta.generated.resources.dhizuku_setting_title
import io.github.samolego.canta.generated.resources.dhizuku_status_active
import io.github.samolego.canta.generated.resources.dhizuku_status_disabled
import io.github.samolego.canta.generated.resources.dhizuku_status_not_authorized
import io.github.samolego.canta.generated.resources.dhizuku_status_not_available
import io.github.samolego.canta.generated.resources.dhizuku_status_not_running
import io.github.samolego.canta.generated.resources.dynamic_color_android12_required
import io.github.samolego.canta.generated.resources.dynamic_color_description
import io.github.samolego.canta.generated.resources.dynamic_color_m3e_only
import io.github.samolego.canta.generated.resources.dynamic_color_title
import io.github.samolego.canta.generated.resources.haptic_feedback_description
import io.github.samolego.canta.generated.resources.haptic_feedback_title
import io.github.samolego.canta.generated.resources.power_save_guard_description
import io.github.samolego.canta.generated.resources.power_save_guard_title
import io.github.samolego.canta.generated.resources.predictive_back_description
import io.github.samolego.canta.generated.resources.predictive_back_title
import io.github.samolego.canta.generated.resources.require_auth_setting
import io.github.samolego.canta.generated.resources.require_auth_setting_desc
import io.github.samolego.canta.generated.resources.reset_to_default
import io.github.samolego.canta.generated.resources.reset_url_confirm_message
import io.github.samolego.canta.generated.resources.reset_url_confirm_title
import io.github.samolego.canta.generated.resources.root_mode_title
import io.github.samolego.canta.generated.resources.root_status_active
import io.github.samolego.canta.generated.resources.root_status_available
import io.github.samolego.canta.generated.resources.root_status_not_available
import io.github.samolego.canta.generated.resources.settings_category_advanced_title
import io.github.samolego.canta.generated.resources.settings_group_advanced
import io.github.samolego.canta.generated.resources.settings_group_appearance
import io.github.samolego.canta.generated.resources.settings_group_interaction
import io.github.samolego.canta.generated.resources.settings_group_privilege
import io.github.samolego.canta.generated.resources.settings_group_security
import io.github.samolego.canta.generated.resources.settings_group_theme
import io.github.samolego.canta.generated.resources.settings_search_hint
import io.github.samolego.canta.generated.resources.shizuku_mode_title
import io.github.samolego.canta.generated.resources.shizuku_status_active
import io.github.samolego.canta.generated.resources.shizuku_status_disabled
import io.github.samolego.canta.generated.resources.shizuku_status_not_authorized
import io.github.samolego.canta.generated.resources.shizuku_status_not_available
import io.github.samolego.canta.generated.resources.shizuku_status_not_running
import io.github.samolego.canta.generated.resources.theme_mode_dark
import io.github.samolego.canta.generated.resources.theme_mode_light
import io.github.samolego.canta.generated.resources.theme_mode_system
import io.github.samolego.canta.generated.resources.theme_mode_title
import io.github.samolego.canta.generated.resources.ui_style_liquid_glass
import io.github.samolego.canta.generated.resources.ui_style_material_expressive
import io.github.samolego.canta.generated.resources.ui_style_title
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.ClearFocusOnImeDismissEffect
import io.github.samolego.canta.ui.component.LiquidButtonTone
import io.github.samolego.canta.ui.component.LiquidDialogButton
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.SaltSectionTitle
import io.github.samolego.canta.ui.component.SearchableScreenTopBar
import io.github.samolego.canta.ui.component.SettingIconBadge
import io.github.samolego.canta.ui.component.SettingInlineActionButton
import io.github.samolego.canta.ui.component.SettingRowPosition
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.component.SettingsTextItem
import io.github.samolego.canta.ui.component.SwitchSettingsItem
import io.github.samolego.canta.ui.component.cantaDialogCardColor
import io.github.samolego.canta.ui.component.cantaExpressiveCardColor
import io.github.samolego.canta.ui.component.cantaPageBackgroundColor
import io.github.samolego.canta.ui.component.cantaVerticalOverscroll
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.menu.GlassMenuActionRow
import io.github.samolego.canta.ui.menu.GlassSlidingMenuEntry
import io.github.samolego.canta.ui.menu.LiquidGlassAnchoredMenu
import io.github.samolego.canta.ui.navigation.Screen
import io.github.samolego.canta.ui.theme.DEFAULT_EXPRESSIVE_SEED_ARGB
import io.github.samolego.canta.ui.theme.EXPRESSIVE_SEED_PRESETS
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.theme.formatHexSeedColor
import io.github.samolego.canta.ui.theme.parseHexSeedColor
import io.github.samolego.canta.ui.theme.seedColorScheme
import io.github.samolego.canta.ui.theme.supportsDynamicColor
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Level-2 settings page for privilege channels (Root / Shizuku / Dhizuku) and device users. */
@Composable
fun SettingsPrivilegeScreen(
    onNavigateBack: () -> Unit,
    settingsViewModel: SettingsViewModel,
    searchCapabilities: SettingsSearchCapabilities,
    onNavigateToRoute: (String, String?) -> Unit,
    initialFocusKey: String? = null,
    onConsumeInitialFocusKey: () -> Unit = {},
    deviceUsers: List<DeviceUser>,
    selectedUserId: Int?,
    onUserSelected: (Int) -> Unit,
    supportsRoot: Boolean,
    rootStatus: PrivilegeStatus,
    onRootModeToggle: (Boolean) -> Unit,
    supportsShizuku: Boolean,
    shizukuStatus: PrivilegeStatus,
    onShizukuModeToggle: (Boolean) -> Unit,
    supportsDhizuku: Boolean,
    dhizukuStatus: PrivilegeStatus,
    onDhizukuModeToggle: (Boolean) -> Unit,
) {
    val rootModeEnabled by settingsViewModel.rootModeEnabled.collectAsStateWithLifecycle()
    val shizukuModeEnabled by settingsViewModel.shizukuModeEnabled.collectAsStateWithLifecycle()
    val dhizukuModeEnabled by settingsViewModel.dhizukuModeEnabled.collectAsStateWithLifecycle()
    var showUserMenu by remember { mutableStateOf(false) }
    var userMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE

    val privKeys = buildList {
        if (deviceUsers.size > 1) add("user")
        if (supportsRoot) add("root")
        if (supportsShizuku) add("shizuku")
        if (supportsDhizuku) add("dhizuku")
    }
    fun privPos(key: String): SettingRowPosition {
        if (privKeys.size <= 1) return SettingRowPosition.SINGLE
        return when (privKeys.indexOf(key)) {
            0 -> SettingRowPosition.TOP
            privKeys.lastIndex -> SettingRowPosition.BOTTOM
            else -> SettingRowPosition.MIDDLE
        }
    }

    SettingsSubPageScaffold(
        title = stringResource(Res.string.settings_group_privilege),
        onNavigateBack = onNavigateBack,
        currentRoute = Screen.SettingsPrivilege.route,
        settingsViewModel = settingsViewModel,
        searchCapabilities = searchCapabilities,
        onNavigateToRoute = onNavigateToRoute,
        initialFocusKey = initialFocusKey,
        onConsumeInitialFocusKey = onConsumeInitialFocusKey,
        maxContentWidth = 720.dp,
        hasModalOverlay = showUserMenu,
        overlays = { activeBackdrop ->
            if (deviceUsers.size > 1) {
                LiquidGlassAnchoredMenu(
                    visible = showUserMenu,
                    anchorBottomEnd = userMenuAnchor,
                    onDismiss = { showUserMenu = false },
                    backdrop = activeBackdrop,
                    width = 184.dp,
                    entries = deviceUsers.mapIndexed { index, user ->
                        val isSelected = user.id == selectedUserId
                        GlassSlidingMenuEntry(
                            key = "user_${user.id}",
                            showDividerBelow = index < deviceUsers.lastIndex && !isExpressive,
                            onActivate = {
                                showUserMenu = false
                                if (!isSelected) onUserSelected(user.id)
                            },
                        ) { isHovered ->
                            GlassMenuActionRow(
                                icon = CantaIcons.AccountCircle,
                                label = user.label(),
                                isHovered = isHovered,
                                trailingIcon = if (isSelected) CantaIcons.Check else null,
                            )
                        }
                    },
                )
            }
        },
    ) { _, registerSearchAnchor ->
        val groupHPad = 16.dp
        val titleHPad = 24.dp
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
            SaltSectionTitle(stringResource(Res.string.settings_group_privilege), horizontalPadding = titleHPad)
            SaltRoundedGroup(horizontalPadding = groupHPad) {
                if (deviceUsers.size > 1) {
                    var menuAnchor by remember { mutableStateOf(Offset.Zero) }
                    SettingsItem(
                        title = stringResource(Res.string.device_user),
                        description = stringResource(Res.string.device_user_description),
                        icon = CantaIcons.AccountCircle,
                        iconTint = Color(0xFF0EA5E9),
                        position = privPos("user"),
                        modifier = registerSearchAnchor("user"),
                        onClick = {
                            userMenuAnchor = menuAnchor
                            showUserMenu = true
                        },
                        trailing = {
                            SettingValueTrailing(
                                text = deviceUsers.firstOrNull { it.id == selectedUserId }?.label().orEmpty(),
                                modifier = Modifier.onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    menuAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                                },
                            )
                        },
                    )
                    if (supportsRoot || supportsShizuku || supportsDhizuku) {
                        SaltGroupDivider()
                    }
                }
                if (supportsRoot) {
                    val rootDescription = stringResource(
                        when (rootStatus) {
                            PrivilegeStatus.ACTIVE -> Res.string.root_status_active
                            PrivilegeStatus.NOT_AVAILABLE -> Res.string.root_status_not_available
                            else -> Res.string.root_status_available
                        },
                    )
                    SwitchSettingsItem(
                        title = stringResource(Res.string.root_mode_title),
                        description = rootDescription,
                        icon = CantaIcons.Terminal,
                        iconTint = Color(0xFF10B981),
                        position = privPos("root"),
                        modifier = registerSearchAnchor("root"),
                        checked = rootModeEnabled && rootStatus == PrivilegeStatus.ACTIVE,
                        onCheckedChange = onRootModeToggle,
                    )
                    if (supportsShizuku || supportsDhizuku) {
                        SaltGroupDivider()
                    }
                }
                if (supportsShizuku) {
                    val shizukuDescription = stringResource(
                        if (!shizukuModeEnabled && shizukuStatus == PrivilegeStatus.ACTIVE) {
                            Res.string.shizuku_status_disabled
                        } else {
                            when (shizukuStatus) {
                                PrivilegeStatus.ACTIVE -> Res.string.shizuku_status_active
                                PrivilegeStatus.NOT_AUTHORIZED -> Res.string.shizuku_status_not_authorized
                                PrivilegeStatus.NOT_RUNNING -> Res.string.shizuku_status_not_running
                                PrivilegeStatus.NOT_AVAILABLE -> Res.string.shizuku_status_not_available
                            }
                        },
                    )
                    SwitchSettingsItem(
                        title = stringResource(Res.string.shizuku_mode_title),
                        description = shizukuDescription,
                        icon = CantaIcons.Bolt,
                        iconTint = Color(0xFF3B82F6),
                        position = privPos("shizuku"),
                        modifier = registerSearchAnchor("shizuku"),
                        checked = shizukuModeEnabled && shizukuStatus == PrivilegeStatus.ACTIVE,
                        onCheckedChange = onShizukuModeToggle,
                    )
                    if (supportsDhizuku) {
                        SaltGroupDivider()
                    }
                }
                if (supportsDhizuku) {
                    val dhizukuDescription = stringResource(
                        if (!dhizukuModeEnabled && dhizukuStatus == PrivilegeStatus.ACTIVE) {
                            Res.string.dhizuku_status_disabled
                        } else {
                            when (dhizukuStatus) {
                                PrivilegeStatus.ACTIVE -> Res.string.dhizuku_status_active
                                PrivilegeStatus.NOT_AUTHORIZED -> Res.string.dhizuku_status_not_authorized
                                PrivilegeStatus.NOT_RUNNING -> Res.string.dhizuku_status_not_running
                                PrivilegeStatus.NOT_AVAILABLE -> Res.string.dhizuku_status_not_available
                            }
                        },
                    )
                    SwitchSettingsItem(
                        title = stringResource(Res.string.dhizuku_setting_title),
                        description = dhizukuDescription,
                        icon = CantaIcons.Verified,
                        iconTint = Color(0xFF6366F1),
                        position = privPos("dhizuku"),
                        modifier = registerSearchAnchor("dhizuku"),
                        checked = dhizukuModeEnabled && dhizukuStatus == PrivilegeStatus.ACTIVE,
                        onCheckedChange = onDhizukuModeToggle,
                    )
                }
            }
        }
    }
}

/** Level-2 settings page for UI style, theme mode, Material You dynamic color, custom seed palette, predictive back, and haptics. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAppearanceScreen(
    onNavigateBack: () -> Unit,
    settingsViewModel: SettingsViewModel,
    searchCapabilities: SettingsSearchCapabilities,
    onNavigateToRoute: (String, String?) -> Unit,
    initialFocusKey: String? = null,
    onConsumeInitialFocusKey: () -> Unit = {},
) {
    val uiStyle by settingsViewModel.uiStyle.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColorEnabled by settingsViewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
    val customSeedColor by settingsViewModel.customSeedColor.collectAsStateWithLifecycle()
    val predictiveBackEnabled by settingsViewModel.predictiveBackEnabled.collectAsStateWithLifecycle()
    val hapticFeedbackEnabled by settingsViewModel.hapticFeedbackEnabled.collectAsStateWithLifecycle()
    val powerSaveGuardEnabled by settingsViewModel.powerSaveGuardEnabled.collectAsStateWithLifecycle()

    var showUiStyleMenu by remember { mutableStateOf(false) }
    var uiStyleMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var themeMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var showHexDialog by rememberSaveable { mutableStateOf(false) }

    val deviceSupportsDynamic = remember { supportsDynamicColor() }
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val effectiveSeed = if (customSeedColor != 0) customSeedColor else DEFAULT_EXPRESSIVE_SEED_ARGB
    val haptic = LocalHapticFeedback.current

    SettingsSubPageScaffold(
        title = stringResource(Res.string.settings_group_appearance),
        onNavigateBack = onNavigateBack,
        currentRoute = Screen.SettingsAppearance.route,
        settingsViewModel = settingsViewModel,
        searchCapabilities = searchCapabilities,
        onNavigateToRoute = onNavigateToRoute,
        initialFocusKey = initialFocusKey,
        onConsumeInitialFocusKey = onConsumeInitialFocusKey,
        hasModalOverlay = showUiStyleMenu || showThemeMenu || showHexDialog,
        overlays = { activeBackdrop ->
            val uiStyleGlassLabel = stringResource(Res.string.ui_style_liquid_glass)
            val uiStyleExpressiveLabel = stringResource(Res.string.ui_style_material_expressive)
            LiquidGlassAnchoredMenu(
                visible = showUiStyleMenu,
                anchorBottomEnd = uiStyleMenuAnchor,
                onDismiss = { showUiStyleMenu = false },
                backdrop = activeBackdrop,
                width = 212.dp,
                entries = listOf(
                    AppUiStyle.LIQUID_GLASS to (CantaIcons.AutoAwesome to uiStyleGlassLabel),
                    AppUiStyle.MATERIAL_EXPRESSIVE to (CantaIcons.Layers to uiStyleExpressiveLabel),
                ).mapIndexed { index, (style, iconAndLabel) ->
                    val isSelected = style == uiStyle
                    GlassSlidingMenuEntry(
                        key = "ui_style_${style.name}",
                        showDividerBelow = index == 0 && !isExpressive,
                        onActivate = {
                            showUiStyleMenu = false
                            if (!isSelected) settingsViewModel.saveUiStyle(style)
                        },
                    ) { isHovered ->
                        GlassMenuActionRow(
                            icon = iconAndLabel.first,
                            label = iconAndLabel.second,
                            isHovered = isHovered,
                            trailingIcon = if (isSelected) CantaIcons.Check else null,
                        )
                    }
                },
            )
            val themeSystemLabel = stringResource(Res.string.theme_mode_system)
            val themeLightLabel = stringResource(Res.string.theme_mode_light)
            val themeDarkLabel = stringResource(Res.string.theme_mode_dark)
            LiquidGlassAnchoredMenu(
                visible = showThemeMenu,
                anchorBottomEnd = themeMenuAnchor,
                onDismiss = { showThemeMenu = false },
                backdrop = activeBackdrop,
                width = 164.dp,
                entries = listOf(
                    AppThemeMode.SYSTEM to (CantaIcons.BrightnessAuto to themeSystemLabel),
                    AppThemeMode.LIGHT to (CantaIcons.LightMode to themeLightLabel),
                    AppThemeMode.DARK to (CantaIcons.DarkMode to themeDarkLabel),
                ).mapIndexed { index, (mode, iconAndLabel) ->
                    val isSelected = mode == themeMode
                    GlassSlidingMenuEntry(
                        key = "theme_${mode.name}",
                        showDividerBelow = index < 2 && !isExpressive,
                        onActivate = {
                            showThemeMenu = false
                            if (!isSelected) settingsViewModel.saveThemeMode(mode)
                        },
                    ) { isHovered ->
                        GlassMenuActionRow(
                            icon = iconAndLabel.first,
                            label = iconAndLabel.second,
                            isHovered = isHovered,
                            trailingIcon = if (isSelected) CantaIcons.Check else null,
                        )
                    }
                },
            )
            if (showHexDialog) {
                CustomSeedColorDialog(
                    initialArgb = effectiveSeed,
                    onDismiss = { showHexDialog = false },
                    onConfirm = { newArgb ->
                        settingsViewModel.saveCustomSeedColor(newArgb)
                        settingsViewModel.saveDynamicColorEnabled(false)
                        showHexDialog = false
                    },
                )
            }
        },
    ) { isTwoColumn, registerSearchAnchor ->
        val groupHPad = if (isTwoColumn) 0.dp else 16.dp
        val titleHPad = if (isTwoColumn) 8.dp else 24.dp

        val themeSection: @Composable () -> Unit = {
            SaltSectionTitle(stringResource(Res.string.settings_group_theme), horizontalPadding = titleHPad)
            SaltRoundedGroup(horizontalPadding = groupHPad) {
                var styleAnchor by remember { mutableStateOf(Offset.Zero) }
                SettingsItem(
                    title = stringResource(Res.string.ui_style_title),
                    icon = if (uiStyle == AppUiStyle.LIQUID_GLASS) CantaIcons.AutoAwesome else CantaIcons.Layers,
                    iconTint = Color(0xFF8B5CF6),
                    position = SettingRowPosition.TOP,
                    modifier = registerSearchAnchor("ui_style"),
                    onClick = {
                        showThemeMenu = false
                        uiStyleMenuAnchor = styleAnchor
                        showUiStyleMenu = true
                    },
                    trailing = {
                        SettingValueTrailing(
                            text = uiStyle.displayLabel(),
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                styleAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                            },
                        )
                    },
                )
                SaltGroupDivider()
                var themeAnchor by remember { mutableStateOf(Offset.Zero) }
                SettingsItem(
                    title = stringResource(Res.string.theme_mode_title),
                    icon = when (themeMode) {
                        AppThemeMode.SYSTEM -> CantaIcons.BrightnessAuto
                        AppThemeMode.LIGHT -> CantaIcons.LightMode
                        AppThemeMode.DARK -> CantaIcons.DarkMode
                    },
                    iconTint = Color(0xFFF59E0B),
                    position = SettingRowPosition.MIDDLE,
                    modifier = registerSearchAnchor("theme"),
                    onClick = {
                        showUiStyleMenu = false
                        themeMenuAnchor = themeAnchor
                        showThemeMenu = true
                    },
                    trailing = {
                        SettingValueTrailing(
                            text = themeMode.displayLabel(),
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                themeAnchor = Offset(pos.x + coords.size.width, pos.y + coords.size.height)
                            },
                        )
                    },
                )
                SaltGroupDivider()
                val dynamicDesc = when {
                    !deviceSupportsDynamic -> stringResource(Res.string.dynamic_color_android12_required)
                    !isExpressive -> stringResource(Res.string.dynamic_color_m3e_only)
                    else -> stringResource(Res.string.dynamic_color_description)
                }
                Box(modifier = registerSearchAnchor("dynamic_color").alpha(if (deviceSupportsDynamic) 1f else 0.55f)) {
                    SwitchSettingsItem(
                        title = stringResource(Res.string.dynamic_color_title),
                        description = dynamicDesc,
                        icon = CantaIcons.Wallpaper,
                        iconTint = Color(0xFF6366F1),
                        position = SettingRowPosition.MIDDLE,
                        checked = dynamicColorEnabled && deviceSupportsDynamic,
                        onCheckedChange = { enabled ->
                            if (deviceSupportsDynamic) {
                                settingsViewModel.saveDynamicColorEnabled(enabled)
                            }
                        },
                    )
                }
                SaltGroupDivider()
                val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Surface(
                    modifier = registerSearchAnchor("custom_color").fillMaxWidth(),
                    shape = if (isExpressive) {
                        RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 4.dp,
                            bottomStart = 24.dp,
                            bottomEnd = 24.dp,
                        )
                    } else {
                        RoundedCornerShape(0.dp)
                    },
                    color = if (isExpressive) cantaExpressiveCardColor() else Color.Transparent,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SettingIconBadge(
                                icon = CantaIcons.Colorize,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = if (isExpressive) 14.dp else 12.dp),
                            )
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = stringResource(Res.string.custom_theme_color_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isExpressive) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (!isExpressive) {
                                        stringResource(Res.string.dynamic_color_m3e_only)
                                    } else {
                                        stringResource(Res.string.custom_theme_color_description)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            SettingInlineActionButton(
                                label = stringResource(Res.string.custom_theme_color_hex_button),
                                icon = CantaIcons.Tag,
                                compact = isTwoColumn,
                                onClick = { showHexDialog = true },
                            )
                        }
                        // Tidy 4×2 grid of Pixel Wallpaper & Style 3-tone M3E palette swatches.
                        EXPRESSIVE_SEED_PRESETS.chunked(4).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowPresets.forEach { preset ->
                                    val isSelected = !dynamicColorEnabled && effectiveSeed == preset.argb
                                    SeedColorSwatchTile(
                                        name = preset.name,
                                        seedArgb = preset.argb,
                                        isDark = isDark,
                                        selected = isSelected,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            settingsViewModel.saveCustomSeedColor(preset.argb)
                                            settingsViewModel.saveDynamicColorEnabled(false)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val interactionSection: @Composable () -> Unit = {
            SaltSectionTitle(stringResource(Res.string.settings_group_interaction), horizontalPadding = titleHPad)
            SaltRoundedGroup(horizontalPadding = groupHPad) {
                SwitchSettingsItem(
                    title = stringResource(Res.string.predictive_back_title),
                    description = stringResource(Res.string.predictive_back_description),
                    icon = CantaIcons.Undo,
                    iconTint = Color(0xFF14B8A6),
                    position = SettingRowPosition.TOP,
                    modifier = registerSearchAnchor("predictive_back"),
                    checked = predictiveBackEnabled,
                    onCheckedChange = settingsViewModel::savePredictiveBackEnabled,
                )
                SaltGroupDivider()
                SwitchSettingsItem(
                    title = stringResource(Res.string.haptic_feedback_title),
                    description = stringResource(Res.string.haptic_feedback_description),
                    icon = CantaIcons.Vibration,
                    iconTint = Color(0xFFEC4899),
                    position = SettingRowPosition.MIDDLE,
                    modifier = registerSearchAnchor("haptic"),
                    checked = hapticFeedbackEnabled,
                    onCheckedChange = settingsViewModel::saveHapticFeedbackEnabled,
                )
                SaltGroupDivider()
                SwitchSettingsItem(
                    title = stringResource(Res.string.power_save_guard_title),
                    description = stringResource(Res.string.power_save_guard_description),
                    icon = CantaIcons.BatterySaver,
                    iconTint = Color(0xFF10B981),
                    position = SettingRowPosition.BOTTOM,
                    modifier = registerSearchAnchor("power_save_guard"),
                    checked = powerSaveGuardEnabled,
                    onCheckedChange = settingsViewModel::savePowerSaveGuardEnabled,
                )
            }
        }

        if (isTwoColumn) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 960.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) { themeSection() }
                Column(modifier = Modifier.weight(1f)) { interactionSection() }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                themeSection()
                interactionSection()
            }
        }
    }
}

/** Level-2 settings page for security, auto-update, unsafe selections, and custom UAD URLs. */
@Composable
fun SettingsAdvancedScreen(
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
    settingsViewModel: SettingsViewModel,
    searchCapabilities: SettingsSearchCapabilities,
    onNavigateToRoute: (String, String?) -> Unit,
    initialFocusKey: String? = null,
    onConsumeInitialFocusKey: () -> Unit = {},
) {
    val authEnabled by settingsViewModel.authEnabled.collectAsStateWithLifecycle()
    val autoUpdateBloatList by settingsViewModel.autoUpdateBloatList.collectAsStateWithLifecycle()
    val allowUnsafe by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()
    val bloatListUrl by settingsViewModel.bloatListUrl.collectAsStateWithLifecycle()
    val commitsUrl by settingsViewModel.commitsUrl.collectAsStateWithLifecycle()

    var pendingResetUrlTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var bloatUrlResetToken by remember { mutableIntStateOf(0) }
    var commitsUrlResetToken by remember { mutableIntStateOf(0) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val authRequiredTitle = stringResource(Res.string.auth_required)
    val authRequiredSubtitle = stringResource(Res.string.auth_required_description)

    SettingsSubPageScaffold(
        title = stringResource(Res.string.settings_category_advanced_title),
        onNavigateBack = onNavigateBack,
        currentRoute = Screen.SettingsAdvanced.route,
        settingsViewModel = settingsViewModel,
        searchCapabilities = searchCapabilities,
        onNavigateToRoute = onNavigateToRoute,
        initialFocusKey = initialFocusKey,
        onConsumeInitialFocusKey = onConsumeInitialFocusKey,
        hasModalOverlay = pendingResetUrlTarget != null,
        overlays = {
            pendingResetUrlTarget?.let { target ->
                val isBloatList = target == "bloat"
                val targetTitle = stringResource(if (isBloatList) Res.string.bloat_list_url else Res.string.commits_url)
                val defaultUrl = if (isBloatList) DEFAULT_BLOAT_URL else DEFAULT_BLOAT_COMMITS_URL
                CantaDialog(
                    onDismissRequest = { pendingResetUrlTarget = null },
                    title = stringResource(Res.string.reset_url_confirm_title),
                    buttons = {
                        LiquidDialogButton(
                            text = stringResource(Res.string.cancel),
                            tone = LiquidButtonTone.Neutral,
                            onClick = { pendingResetUrlTarget = null },
                        )
                        LiquidDialogButton(
                            text = stringResource(Res.string.confirm),
                            tone = LiquidButtonTone.Primary,
                            onClick = {
                                if (isBloatList) {
                                    settingsViewModel.saveBloatListUrl("")
                                    bloatUrlResetToken++
                                } else {
                                    settingsViewModel.saveCommitsUrl("")
                                    commitsUrlResetToken++
                                }
                                pendingResetUrlTarget = null
                            },
                        )
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.reset_url_confirm_message, targetTitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cantaDialogCardColor(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = defaultUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        },
    ) { isTwoColumn, registerSearchAnchor ->
        val groupHPad = if (isTwoColumn) 0.dp else 16.dp
        val titleHPad = if (isTwoColumn) 8.dp else 24.dp

        val securitySection: @Composable () -> Unit = {
            SaltSectionTitle(stringResource(Res.string.settings_group_security), horizontalPadding = titleHPad)
            SaltRoundedGroup(horizontalPadding = groupHPad) {
                SwitchSettingsItem(
                    title = stringResource(Res.string.require_auth_setting),
                    description = stringResource(Res.string.require_auth_setting_desc),
                    icon = CantaIcons.Lock,
                    iconTint = Color(0xFFEF4444),
                    position = SettingRowPosition.TOP,
                    modifier = registerSearchAnchor("auth"),
                    checked = authEnabled,
                    onCheckedChange = { enabled ->
                        platform.requireBiometric(title = authRequiredTitle, subtitle = authRequiredSubtitle) {
                            settingsViewModel.saveAuthEnabled(enabled)
                        }
                    },
                )
                SaltGroupDivider()
                SwitchSettingsItem(
                    title = stringResource(Res.string.auto_update_bloat_list),
                    description = stringResource(Res.string.auto_update_bloat_list_description),
                    icon = CantaIcons.Update,
                    iconTint = Color(0xFF3B82F6),
                    position = SettingRowPosition.BOTTOM,
                    modifier = registerSearchAnchor("auto_update"),
                    checked = autoUpdateBloatList,
                    onCheckedChange = settingsViewModel::saveAutoUpdateBloatList,
                )
            }
        }

        val advancedSection: @Composable () -> Unit = {
            SaltSectionTitle(stringResource(Res.string.settings_group_advanced), horizontalPadding = titleHPad)
            SaltRoundedGroup(horizontalPadding = groupHPad) {
                SwitchSettingsItem(
                    title = stringResource(Res.string.allow_unsafe_selections),
                    description = stringResource(Res.string.allow_unsafe_uninstalls_description),
                    icon = CantaIcons.Dangerous,
                    iconTint = Color(0xFFEF4444),
                    position = SettingRowPosition.TOP,
                    modifier = registerSearchAnchor("unsafe"),
                    checked = allowUnsafe,
                    onCheckedChange = settingsViewModel::saveAllowUnsafeUninstalls,
                )
                SaltGroupDivider()
                SettingsTextItem(
                    title = stringResource(Res.string.bloat_list_url),
                    description = stringResource(Res.string.bloat_list_url_description),
                    icon = CantaIcons.Link,
                    iconTint = MaterialTheme.colorScheme.primary,
                    position = SettingRowPosition.MIDDLE,
                    modifier = registerSearchAnchor("bloat_url"),
                    keyboardType = KeyboardType.Uri,
                    storedValue = bloatListUrl,
                    resetToken = bloatUrlResetToken,
                    imeBottomClearance = if (isTwoColumn) 28.dp else 48.dp,
                    headerAction = {
                        SettingInlineActionButton(
                            label = stringResource(Res.string.reset_to_default),
                            icon = CantaIcons.RestartAlt,
                            compact = isTwoColumn,
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                pendingResetUrlTarget = "bloat"
                            },
                        )
                    },
                    onCommit = settingsViewModel::saveBloatListUrl,
                )
                SaltGroupDivider()
                SettingsTextItem(
                    title = stringResource(Res.string.commits_url),
                    description = stringResource(Res.string.commits_url_description),
                    icon = CantaIcons.Commit,
                    iconTint = MaterialTheme.colorScheme.primary,
                    position = SettingRowPosition.BOTTOM,
                    modifier = registerSearchAnchor("commits_url"),
                    keyboardType = KeyboardType.Uri,
                    storedValue = commitsUrl,
                    resetToken = commitsUrlResetToken,
                    imeBottomClearance = if (isTwoColumn) 28.dp else 48.dp,
                    headerAction = {
                        SettingInlineActionButton(
                            label = stringResource(Res.string.reset_to_default),
                            icon = CantaIcons.RestartAlt,
                            compact = isTwoColumn,
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                pendingResetUrlTarget = "commits"
                            },
                        )
                    },
                    onCommit = settingsViewModel::saveCommitsUrl,
                )
            }
        }

        if (isTwoColumn) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 960.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) { securitySection() }
                Column(modifier = Modifier.weight(1f)) { advancedSection() }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                securitySection()
                advancedSection()
            }
        }
    }
}

@Composable
private fun SettingsSubPageScaffold(
    title: String,
    onNavigateBack: () -> Unit,
    currentRoute: String,
    settingsViewModel: SettingsViewModel,
    searchCapabilities: SettingsSearchCapabilities,
    onNavigateToRoute: (String, String?) -> Unit,
    initialFocusKey: String? = null,
    onConsumeInitialFocusKey: () -> Unit = {},
    allowedSearchRoutes: Set<String> = setOf(currentRoute),
    maxContentWidth: Dp = 960.dp,
    hasModalOverlay: Boolean = false,
    overlays: @Composable (activeBackdrop: com.kyant.backdrop.backdrops.LayerBackdrop?) -> Unit = {},
    content: @Composable (isTwoColumn: Boolean, registerSearchAnchor: (String) -> Modifier) -> Unit,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val pageBg = cantaPageBackgroundColor()
    val activeBackdrop = if (isExpressive || LocalReducedBlur.current) {
        null
    } else {
        rememberLayerBackdrop {
            drawRect(pageBg)
            drawContent()
        }
    }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val showingSearchResults = searchActive && searchQuery.isNotBlank()
    val fullSearchIndex = if (searchActive) {
        rememberSettingsSearchEntries(settingsViewModel, searchCapabilities)
    } else {
        emptyList()
    }
    val scopedSearchIndex = remember(fullSearchIndex, allowedSearchRoutes) {
        fullSearchIndex.filter { it.targetRoute in allowedSearchRoutes }
    }
    val trimmedQueryLower = searchQuery.trim().lowercase()
    val filteredResults = remember(scopedSearchIndex, trimmedQueryLower) {
        if (trimmedQueryLower.isEmpty()) emptyList()
        else scopedSearchIndex.filter { it.matches(trimmedQueryLower) }
    }
    val itemRequesters = remember { mutableMapOf<String, BringIntoViewRequester>() }
    val registerSearchAnchor: (String) -> Modifier = { key ->
        Modifier.bringIntoViewRequester(itemRequesters.getOrPut(key) { BringIntoViewRequester() })
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()
    LaunchedEffect(initialFocusKey) {
        val key = initialFocusKey ?: return@LaunchedEffect
        snapshotFlow { scrollState.maxValue != Int.MAX_VALUE }.first { it }
        withFrameNanos { }
        itemRequesters[key]?.bringIntoView()
        onConsumeInitialFocusKey()
    }
    val searchScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var overscrollY by remember { mutableFloatStateOf(0f) }
    var searchOverscrollY by remember { mutableFloatStateOf(0f) }
    val canScrollContent by remember(scrollState) {
        derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE }
    }
    val canScrollTop by remember(scrollState, searchScrollState, showingSearchResults) {
        derivedStateOf {
            if (showingSearchResults) searchScrollState.canScrollBackward
            else scrollState.canScrollBackward
        }
    }
    val showTopBlur = canScrollTop || (if (showingSearchResults) searchOverscrollY < -1f else overscrollY < -1f)

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(pageBg)) {
            val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp
            val topPadding = statusBarTop + if (isTwoColumn) 68.dp else 72.dp
            val bottomPadding = navBottom + if (isTwoColumn) 40.dp else 56.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .cantaVerticalOverscroll(
                            enabled = canScrollContent && !showingSearchResults,
                            onOffsetChanged = { overscrollY = it },
                        )
                        .verticalScroll(scrollState, enabled = canScrollContent)
                        .horizontalSafeDrawingPadding()
                        .padding(top = topPadding, bottom = bottomPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    content(isTwoColumn, registerSearchAnchor)
                }

                if (showingSearchResults) {
                    SettingsSearchResultsOverlay(
                        results = filteredResults,
                        scrollState = searchScrollState,
                        pageBg = pageBg,
                        isTwoColumn = isTwoColumn,
                        topPadding = topPadding,
                        bottomPadding = bottomPadding,
                        onOverscrollChanged = { searchOverscrollY = it },
                        maxContentWidth = maxContentWidth,
                        showCategoryPrefix = allowedSearchRoutes.size > 1,
                        onEntryClick = { entry ->
                            searchActive = false
                            searchQuery = ""
                            if (entry.targetRoute != currentRoute) {
                                onNavigateToRoute(entry.targetRoute, entry.key)
                            } else {
                                scope.launch {
                                    withFrameNanos { }
                                    withFrameNanos { }
                                    itemRequesters[entry.key]?.bringIntoView()
                                }
                            }
                        },
                    )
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
                        .height(statusBarTop + 78.dp),
                )
            }
            SearchableScreenTopBar(
                onNavigateBack = onNavigateBack,
                title = { Text(title) },
                searchActive = searchActive,
                onSearchActiveChange = { searchActive = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                searchPlaceholder = stringResource(Res.string.settings_search_hint),
                backdrop = activeBackdrop,
                containerColor = pageBg,
                maxContentWidth = if (isTwoColumn) maxContentWidth else Dp.Unspecified,
                canScrollToTop = canScrollTop,
                onScrollToTop = {
                    scope.launch {
                        if (showingSearchResults) searchScrollState.animateScrollTo(0)
                        else scrollState.animateScrollTo(0)
                    }
                },
                predictiveBackEnabled = !hasModalOverlay,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            overlays(activeBackdrop)
        }
    }
}

@Composable
private fun SeedColorSwatchTile(
    name: String,
    seedArgb: Int,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = remember(seedArgb, isDark) { seedColorScheme(seedArgb, isDark) }
    val tileBg = if (selected) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.Transparent
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tileBg)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .then(
                    if (selected) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape).padding(3.dp)
                    } else {
                        Modifier
                    },
                )
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val arcSize = Size(size.width, size.height)
                drawArc(
                    color = scheme.primary,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    size = arcSize,
                )
                drawArc(
                    color = scheme.primaryContainer,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = true,
                    size = arcSize,
                )
                drawArc(
                    color = scheme.tertiaryContainer,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = true,
                    size = arcSize,
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CantaIcons.Check,
                        contentDescription = name,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun CustomSeedColorDialog(
    initialArgb: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val textFieldState = rememberTextFieldState(initialText = formatHexSeedColor(initialArgb))
    val parsedColor = parseHexSeedColor(textFieldState.text.toString())
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    ClearFocusOnImeDismissEffect(isFocused = isFocused)
    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.custom_theme_color_dialog_title),
        buttons = {
            LiquidDialogButton(
                text = stringResource(Res.string.cancel),
                tone = LiquidButtonTone.Neutral,
                onClick = onDismiss,
            )
            LiquidDialogButton(
                text = stringResource(Res.string.confirm),
                tone = LiquidButtonTone.Primary,
                enabled = parsedColor != null,
                onClick = { parsedColor?.let(onConfirm) },
            )
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = parsedColor?.let { Color(it) } ?: MaterialTheme.colorScheme.surfaceContainerHighest,
                border = if (isExpressive) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            ) {}
            OutlinedTextField(
                state = textFieldState,
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = RoundedCornerShape(if (isExpressive) 16.dp else 12.dp),
                isError = parsedColor == null,
                placeholder = { Text(stringResource(Res.string.custom_theme_color_hex_hint)) },
                supportingText = if (parsedColor == null) {
                    { Text(stringResource(Res.string.custom_theme_color_invalid)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = {
                    if (parsedColor != null) {
                        onConfirm(parsedColor)
                    } else {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { isFocused = it.isFocused },
            )
        }
    }
}

@Composable
private fun AppUiStyle.displayLabel(): String = stringResource(
    when (this) {
        AppUiStyle.LIQUID_GLASS -> Res.string.ui_style_liquid_glass
        AppUiStyle.MATERIAL_EXPRESSIVE -> Res.string.ui_style_material_expressive
    },
)

@Composable
private fun AppThemeMode.displayLabel(): String = stringResource(
    when (this) {
        AppThemeMode.SYSTEM -> Res.string.theme_mode_system
        AppThemeMode.LIGHT -> Res.string.theme_mode_light
        AppThemeMode.DARK -> Res.string.theme_mode_dark
    },
)

@Composable
private fun SettingValueTrailing(
    text: String,
    modifier: Modifier = Modifier,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    if (isExpressive) {
        Surface(
            modifier = modifier,
            shape = CAPSULE_SHAPE,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                imageVector = CantaIcons.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun DeviceUser.label() = if (name.isBlank()) "$id" else "$name ($id)"
