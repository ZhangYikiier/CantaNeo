package io.github.samolego.canta.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.BuildInfo
import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.about_disclaimer
import io.github.samolego.canta.generated.resources.about_disclaimer_desc
import io.github.samolego.canta.generated.resources.about_open_source
import io.github.samolego.canta.generated.resources.about_open_source_desc
import io.github.samolego.canta.generated.resources.about_sponsor
import io.github.samolego.canta.generated.resources.about_sponsor_desc
import io.github.samolego.canta.generated.resources.about_subtitle
import io.github.samolego.canta.generated.resources.about_title
import io.github.samolego.canta.generated.resources.allow_unsafe_selections
import io.github.samolego.canta.generated.resources.allow_unsafe_uninstalls_description
import io.github.samolego.canta.generated.resources.auto_update_bloat_list
import io.github.samolego.canta.generated.resources.auto_update_bloat_list_description
import io.github.samolego.canta.generated.resources.bloat_list_url
import io.github.samolego.canta.generated.resources.bloat_list_url_description
import io.github.samolego.canta.generated.resources.clear_search
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.commits_url
import io.github.samolego.canta.generated.resources.commits_url_description
import io.github.samolego.canta.generated.resources.custom_theme_color_description
import io.github.samolego.canta.generated.resources.custom_theme_color_title
import io.github.samolego.canta.generated.resources.device_user
import io.github.samolego.canta.generated.resources.device_user_description
import io.github.samolego.canta.generated.resources.dhizuku_setting_title
import io.github.samolego.canta.generated.resources.dynamic_color_description
import io.github.samolego.canta.generated.resources.dynamic_color_title
import io.github.samolego.canta.generated.resources.haptic_feedback_description
import io.github.samolego.canta.generated.resources.haptic_feedback_title
import io.github.samolego.canta.generated.resources.predictive_back_description
import io.github.samolego.canta.generated.resources.predictive_back_title
import io.github.samolego.canta.generated.resources.require_auth_setting
import io.github.samolego.canta.generated.resources.require_auth_setting_desc
import io.github.samolego.canta.generated.resources.root_mode_title
import io.github.samolego.canta.generated.resources.search
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.generated.resources.settings_category_advanced_desc
import io.github.samolego.canta.generated.resources.settings_category_advanced_title
import io.github.samolego.canta.generated.resources.settings_category_appearance_desc
import io.github.samolego.canta.generated.resources.settings_category_privilege_desc
import io.github.samolego.canta.generated.resources.settings_group_about
import io.github.samolego.canta.generated.resources.settings_group_appearance
import io.github.samolego.canta.generated.resources.settings_group_privilege
import io.github.samolego.canta.generated.resources.settings_group_telemetry
import io.github.samolego.canta.generated.resources.settings_search_empty
import io.github.samolego.canta.generated.resources.settings_search_hint
import io.github.samolego.canta.generated.resources.shizuku_mode_title
import io.github.samolego.canta.generated.resources.telemetry_cleaner_desc
import io.github.samolego.canta.generated.resources.telemetry_cleaner_title
import io.github.samolego.canta.generated.resources.theme_mode_dark
import io.github.samolego.canta.generated.resources.theme_mode_light
import io.github.samolego.canta.generated.resources.theme_mode_system
import io.github.samolego.canta.generated.resources.theme_mode_title
import io.github.samolego.canta.generated.resources.ui_style_liquid_glass
import io.github.samolego.canta.generated.resources.ui_style_material_expressive
import io.github.samolego.canta.generated.resources.ui_style_title
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.ExpressiveMotion
import io.github.samolego.canta.ui.component.LiquidInteractiveHighlight
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.PlatformPredictiveBackHandler
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.SaltSectionTitle
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.ScreenTopBarIconButton
import io.github.samolego.canta.ui.component.SettingRowPosition
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.component.cantaVerticalOverscroll
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.component.liquidGlassSurface
import io.github.samolego.canta.ui.component.rememberSyncedTextFieldState
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.tanh

private data class SettingsSearchEntry(
    val key: String,
    val title: String,
    val description: String,
    val category: String,
    val keywords: String,
    val icon: ImageVector,
    val iconTint: Color,
    val onClick: () -> Unit,
)

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPrivilege: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToAdvanced: () -> Unit,
    onNavigateToTelemetryCleaner: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToLicenses: () -> Unit,
    onNavigateToSponsor: () -> Unit,
    settingsViewModel: SettingsViewModel,
    hasPrivilegeSection: Boolean,
    hasDeviceUsers: Boolean,
    supportsRoot: Boolean,
    supportsShizuku: Boolean,
    supportsDhizuku: Boolean,
) {
    val uiStyle by settingsViewModel.uiStyle.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBg = if (isExpressive) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val activeBackdrop = if (isExpressive || isReducedBlur) {
        null
    } else {
        rememberLayerBackdrop {
            drawRect(pageBg)
            drawContent()
        }
    }

    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchBackProgress = remember { Animatable(0f) }
    var searchBackJob by remember { mutableStateOf<Job?>(null) }
    var searchBackEdge by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    val isImeVisible = if (searchActive) WindowInsets.ime.getBottom(LocalDensity.current) > 0 else false
    var hadImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(searchActive, isImeVisible) {
        if (!searchActive) {
            hadImeVisible = false
        } else if (isImeVisible) {
            hadImeVisible = true
        } else if (hadImeVisible) {
            hadImeVisible = false
            focusManager.clearFocus()
        }
    }

    val closeSearch: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        searchActive = false
        searchQuery = ""
    }

    PlatformPredictiveBackHandler(
        enabled = searchActive,
        onProgress = { progress, edge ->
            searchBackJob?.cancel()
            val clamped = progress.coerceIn(0f, 1f)
            searchBackJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                searchBackProgress.snapTo(clamped)
            }
            searchBackEdge = edge
        },
        onCancel = {
            searchBackJob?.cancel()
            searchBackJob = scope.launch {
                searchBackProgress.animateTo(
                    0f,
                    if (isExpressive) ExpressiveMotion.SpatialSpring
                    else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                )
            }
        },
        onBack = closeSearch,
    )

    val searchProgress by animateFloatAsState(
        targetValue = if (searchActive) 1f else 0f,
        animationSpec = if (isExpressive) {
            ExpressiveMotion.SpatialSpring
        } else {
            spring(dampingRatio = 0.86f, stiffness = 460f)
        },
        label = "settingsSearchProgress",
    )

    LaunchedEffect(searchActive) {
        if (searchActive) {
            searchBackJob?.cancel()
            searchBackProgress.snapTo(0f)
        }
    }
    LaunchedEffect(searchActive, searchProgress <= 0.005f) {
        if (!searchActive && searchProgress <= 0.005f) {
            searchBackJob?.cancel()
            searchBackProgress.snapTo(0f)
        }
    }

    val privilegeCategory = stringResource(Res.string.settings_group_privilege)
    val appearanceCategory = stringResource(Res.string.settings_group_appearance)
    val advancedCategory = stringResource(Res.string.settings_category_advanced_title)
    val telemetryCategory = stringResource(Res.string.settings_group_telemetry)
    val aboutCategory = stringResource(Res.string.settings_group_about)

    val uiStyleSummary = when (uiStyle) {
        AppUiStyle.LIQUID_GLASS -> stringResource(Res.string.ui_style_liquid_glass)
        AppUiStyle.MATERIAL_EXPRESSIVE -> stringResource(Res.string.ui_style_material_expressive)
    }
    val themeModeSummary = when (themeMode) {
        AppThemeMode.SYSTEM -> stringResource(Res.string.theme_mode_system)
        AppThemeMode.LIGHT -> stringResource(Res.string.theme_mode_light)
        AppThemeMode.DARK -> stringResource(Res.string.theme_mode_dark)
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val openPrivilege: () -> Unit = { closeSearch(); onNavigateToPrivilege() }
    val openAppearance: () -> Unit = { closeSearch(); onNavigateToAppearance() }
    val openAdvanced: () -> Unit = { closeSearch(); onNavigateToAdvanced() }
    val openTelemetry: () -> Unit = { closeSearch(); onNavigateToTelemetryCleaner() }
    val openAbout: () -> Unit = { closeSearch(); onNavigateToAbout() }
    val openLicenses: () -> Unit = { closeSearch(); onNavigateToLicenses() }
    val openSponsor: () -> Unit = { closeSearch(); onNavigateToSponsor() }

    val deviceUserTitle = stringResource(Res.string.device_user)
    val deviceUserDesc = stringResource(Res.string.device_user_description)
    val rootTitle = stringResource(Res.string.root_mode_title)
    val shizukuTitle = stringResource(Res.string.shizuku_mode_title)
    val dhizukuTitle = stringResource(Res.string.dhizuku_setting_title)
    val uiStyleTitle = stringResource(Res.string.ui_style_title)
    val themeTitle = stringResource(Res.string.theme_mode_title)
    val dynamicColorTitle = stringResource(Res.string.dynamic_color_title)
    val dynamicColorDesc = stringResource(Res.string.dynamic_color_description)
    val customColorTitle = stringResource(Res.string.custom_theme_color_title)
    val customColorDesc = stringResource(Res.string.custom_theme_color_description)
    val predictiveBackTitle = stringResource(Res.string.predictive_back_title)
    val predictiveBackDesc = stringResource(Res.string.predictive_back_description)
    val hapticTitle = stringResource(Res.string.haptic_feedback_title)
    val hapticDesc = stringResource(Res.string.haptic_feedback_description)
    val authTitle = stringResource(Res.string.require_auth_setting)
    val authDesc = stringResource(Res.string.require_auth_setting_desc)
    val autoUpdateTitle = stringResource(Res.string.auto_update_bloat_list)
    val autoUpdateDesc = stringResource(Res.string.auto_update_bloat_list_description)
    val allowUnsafeTitle = stringResource(Res.string.allow_unsafe_selections)
    val allowUnsafeDesc = stringResource(Res.string.allow_unsafe_uninstalls_description)
    val bloatUrlTitle = stringResource(Res.string.bloat_list_url)
    val bloatUrlDesc = stringResource(Res.string.bloat_list_url_description)
    val commitsUrlTitle = stringResource(Res.string.commits_url)
    val commitsUrlDesc = stringResource(Res.string.commits_url_description)
    val telemetryTitle = stringResource(Res.string.telemetry_cleaner_title)
    val telemetryDesc = stringResource(Res.string.telemetry_cleaner_desc)
    val aboutTitle = stringResource(Res.string.about_title)
    val aboutDesc = stringResource(Res.string.about_subtitle, BuildInfo.VERSION_NAME)
    val disclaimerTitle = stringResource(Res.string.about_disclaimer)
    val disclaimerDesc = stringResource(Res.string.about_disclaimer_desc)
    val openSourceTitle = stringResource(Res.string.about_open_source)
    val openSourceDesc = stringResource(Res.string.about_open_source_desc)
    val sponsorTitle = stringResource(Res.string.about_sponsor)
    val sponsorDesc = stringResource(Res.string.about_sponsor_desc)

    val searchIndex = remember(
        hasDeviceUsers, supportsRoot, supportsShizuku, supportsDhizuku, primaryColor,
        privilegeCategory, appearanceCategory, advancedCategory, telemetryCategory, aboutCategory,
        deviceUserTitle, rootTitle, shizukuTitle, dhizukuTitle,
        uiStyleTitle, themeTitle, dynamicColorTitle, customColorTitle, predictiveBackTitle, hapticTitle,
        authTitle, autoUpdateTitle, allowUnsafeTitle, bloatUrlTitle, commitsUrlTitle,
        telemetryTitle, aboutTitle, disclaimerTitle, openSourceTitle, sponsorTitle,
    ) {
        buildList {
            if (hasDeviceUsers) {
                add(SettingsSearchEntry("user", deviceUserTitle, deviceUserDesc, privilegeCategory, "user multi space 多用户", CantaIcons.AccountCircle, Color(0xFF0EA5E9), openPrivilege))
            }
            if (supportsRoot) {
                add(SettingsSearchEntry("root", rootTitle, "Magisk / KernelSU / APatch", privilegeCategory, "root su magisk ksu apatch", CantaIcons.Terminal, Color(0xFF10B981), openPrivilege))
            }
            if (supportsShizuku) {
                add(SettingsSearchEntry("shizuku", shizukuTitle, "ADB / Shell / Stellar", privilegeCategory, "shizuku adb shell stellar", CantaIcons.Bolt, Color(0xFF3B82F6), openPrivilege))
            }
            if (supportsDhizuku) {
                add(SettingsSearchEntry("dhizuku", dhizukuTitle, "Device Owner", privilegeCategory, "dhizuku device owner", CantaIcons.Security, Color(0xFF6366F1), openPrivilege))
            }
            add(SettingsSearchEntry("ui_style", uiStyleTitle, uiStyleSummary, appearanceCategory, "style liquid glass m3e expressive 液态玻璃", CantaIcons.Palette, Color(0xFF8B5CF6), openAppearance))
            add(SettingsSearchEntry("theme", themeTitle, themeModeSummary, appearanceCategory, "theme dark light system 暗色 亮色 跟随系统", CantaIcons.BrightnessAuto, Color(0xFFF59E0B), openAppearance))
            add(SettingsSearchEntry("dynamic_color", dynamicColorTitle, dynamicColorDesc, appearanceCategory, "material you dynamic wallpaper 动态取色 壁纸", CantaIcons.Wallpaper, Color(0xFF6366F1), openAppearance))
            add(SettingsSearchEntry("custom_color", customColorTitle, customColorDesc, appearanceCategory, "seed color hex palette 自定义 颜色 色板 主题色", CantaIcons.AutoAwesome, primaryColor, openAppearance))
            add(SettingsSearchEntry("predictive_back", predictiveBackTitle, predictiveBackDesc, appearanceCategory, "back gesture animation 预测性 返回 动画 手势", CantaIcons.Undo, Color(0xFF14B8A6), openAppearance))
            add(SettingsSearchEntry("haptic", hapticTitle, hapticDesc, appearanceCategory, "haptic vibration 震动 振动 触觉", CantaIcons.Vibration, Color(0xFFEC4899), openAppearance))
            add(SettingsSearchEntry("auth", authTitle, authDesc, advancedCategory, "biometric fingerprint lock 身份 认证 指纹 人脸", CantaIcons.Lock, Color(0xFFEF4444), openAdvanced))
            add(SettingsSearchEntry("auto_update", autoUpdateTitle, autoUpdateDesc, advancedCategory, "uad update list 自动 更新 标注", CantaIcons.Update, Color(0xFF3B82F6), openAdvanced))
            add(SettingsSearchEntry("unsafe", allowUnsafeTitle, allowUnsafeDesc, advancedCategory, "unsafe danger 危险 勿删", CantaIcons.Dangerous, Color(0xFFEF4444), openAdvanced))
            add(SettingsSearchEntry("bloat_url", bloatUrlTitle, bloatUrlDesc, advancedCategory, "url json link 标注 链接 源 还原", CantaIcons.Link, primaryColor, openAdvanced))
            add(SettingsSearchEntry("commits_url", commitsUrlTitle, commitsUrlDesc, advancedCategory, "commit url github 提交 链接 还原", CantaIcons.Commit, primaryColor, openAdvanced))
            add(SettingsSearchEntry("telemetry", telemetryTitle, telemetryDesc, telemetryCategory, "telemetry regservice 遥测 运营商 注册 隐藏包", CantaIcons.CleaningServices, Color(0xFF0EA5E9), openTelemetry))
            add(SettingsSearchEntry("about", aboutTitle, aboutDesc, aboutCategory, "about version github 关于 版本", CantaIcons.Info, primaryColor, openAbout))
            add(SettingsSearchEntry("disclaimer", disclaimerTitle, disclaimerDesc, aboutCategory, "disclaimer risk 免责 声明 风险", CantaIcons.PrivacyTip, Color(0xFFF59E0B), openAbout))
            add(SettingsSearchEntry("licenses", openSourceTitle, openSourceDesc, aboutCategory, "license oss 开源 声明 许可", CantaIcons.Gavel, Color(0xFF3B82F6), openLicenses))
            add(SettingsSearchEntry("sponsor", sponsorTitle, sponsorDesc, aboutCategory, "sponsor donate wechat alipay 支持 赞助 微信 支付宝", CantaIcons.Favorite, Color(0xFFEC4899), openSponsor))
        }
    }

    val trimmedQuery = searchQuery.trim()
    val filteredResults = remember(searchIndex, trimmedQuery) {
        if (trimmedQuery.isEmpty()) searchIndex
        else searchIndex.filter { entry ->
            entry.title.contains(trimmedQuery, ignoreCase = true) ||
                entry.description.contains(trimmedQuery, ignoreCase = true) ||
                entry.category.contains(trimmedQuery, ignoreCase = true) ||
                entry.keywords.contains(trimmedQuery, ignoreCase = true)
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()
    var overscrollY by remember { mutableFloatStateOf(0f) }
    val canScrollContent by remember(scrollState) {
        derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE }
    }
    val canScrollTop by remember(scrollState) { derivedStateOf { scrollState.canScrollBackward } }
    val showTopBlur = canScrollTop || overscrollY < -1f

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(pageBg)) {
            val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp
            val groupHPad = if (isTwoColumn) 0.dp else 16.dp
            val titleHPad = if (isTwoColumn) 8.dp else 24.dp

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
                            enabled = canScrollContent,
                            onOffsetChanged = { overscrollY = it },
                        )
                        .verticalScroll(scrollState)
                        .horizontalSafeDrawingPadding()
                        .padding(
                            top = statusBarTop + if (isTwoColumn) 68.dp else 72.dp,
                            bottom = navBottom + if (isTwoColumn) 40.dp else 56.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (searchActive) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = if (isTwoColumn) 720.dp else Dp.Unspecified),
                        ) {
                            if (filteredResults.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 72.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.settings_search_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            } else {
                                SaltRoundedGroup(horizontalPadding = if (isTwoColumn) 16.dp else 16.dp) {
                                    filteredResults.forEachIndexed { index, entry ->
                                        val position = when {
                                            filteredResults.size == 1 -> SettingRowPosition.SINGLE
                                            index == 0 -> SettingRowPosition.TOP
                                            index == filteredResults.lastIndex -> SettingRowPosition.BOTTOM
                                            else -> SettingRowPosition.MIDDLE
                                        }
                                        SettingsItem(
                                            title = entry.title,
                                            description = "${entry.category} · ${entry.description}",
                                            icon = entry.icon,
                                            iconTint = entry.iconTint,
                                            position = position,
                                            onClick = entry.onClick,
                                            trailing = {
                                                Icon(
                                                    imageVector = CantaIcons.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            },
                                        )
                                        if (index < filteredResults.lastIndex) {
                                            SaltGroupDivider()
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val coreCategorySection: @Composable () -> Unit = {
                            if (hasPrivilegeSection) {
                                SaltSectionTitle(privilegeCategory, horizontalPadding = titleHPad)
                                SaltRoundedGroup(horizontalPadding = groupHPad) {
                                    SettingsItem(
                                        title = privilegeCategory,
                                        description = stringResource(Res.string.settings_category_privilege_desc),
                                        icon = CantaIcons.Security,
                                        iconTint = Color(0xFF10B981),
                                        position = SettingRowPosition.SINGLE,
                                        onClick = onNavigateToPrivilege,
                                        trailing = { NavChevron() },
                                    )
                                }
                            }
                            SaltSectionTitle(appearanceCategory, horizontalPadding = titleHPad)
                            SaltRoundedGroup(horizontalPadding = groupHPad) {
                                SettingsItem(
                                    title = appearanceCategory,
                                    description = "$uiStyleSummary · $themeModeSummary · ${stringResource(Res.string.settings_category_appearance_desc)}",
                                    icon = CantaIcons.Palette,
                                    iconTint = Color(0xFF8B5CF6),
                                    position = SettingRowPosition.TOP,
                                    onClick = onNavigateToAppearance,
                                    trailing = { NavChevron() },
                                )
                                SaltGroupDivider()
                                SettingsItem(
                                    title = advancedCategory,
                                    description = stringResource(Res.string.settings_category_advanced_desc),
                                    icon = CantaIcons.Build,
                                    iconTint = Color(0xFF64748B),
                                    position = SettingRowPosition.BOTTOM,
                                    onClick = onNavigateToAdvanced,
                                    trailing = { NavChevron() },
                                )
                            }
                        }
                        val toolsCategorySection: @Composable () -> Unit = {
                            SaltSectionTitle(telemetryCategory, horizontalPadding = titleHPad)
                            SaltRoundedGroup(horizontalPadding = groupHPad) {
                                SettingsItem(
                                    title = telemetryTitle,
                                    description = telemetryDesc,
                                    icon = CantaIcons.CleaningServices,
                                    iconTint = Color(0xFF0EA5E9),
                                    position = SettingRowPosition.SINGLE,
                                    onClick = onNavigateToTelemetryCleaner,
                                    trailing = { NavChevron() },
                                )
                            }
                            SaltSectionTitle(aboutCategory, horizontalPadding = titleHPad)
                            SaltRoundedGroup(horizontalPadding = groupHPad) {
                                SettingsItem(
                                    title = aboutTitle,
                                    description = aboutDesc,
                                    icon = CantaIcons.Info,
                                    iconTint = primaryColor,
                                    position = SettingRowPosition.SINGLE,
                                    onClick = onNavigateToAbout,
                                    trailing = { NavChevron() },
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
                                Column(modifier = Modifier.weight(1f)) {
                                    coreCategorySection()
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    toolsCategorySection()
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                coreCategorySection()
                                toolsCategorySection()
                            }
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
                        .height(statusBarTop + 78.dp),
                )
            }

            if (searchProgress < 0.995f) {
                val barAlpha = (1f - searchProgress).fastCoerceIn(0f, 1f)
                ScreenTopBar(
                    onNavigateBack = onNavigateBack,
                    title = { Text(stringResource(Res.string.settings)) },
                    backdrop = activeBackdrop,
                    containerColor = pageBg,
                    maxContentWidth = if (isTwoColumn) 960.dp else Dp.Unspecified,
                    canScrollToTop = canScrollTop,
                    onScrollToTop = { scope.launch { scrollState.animateScrollTo(0) } },
                    actions = {
                        ScreenTopBarIconButton(
                            icon = CantaIcons.Search,
                            contentDescription = stringResource(Res.string.search),
                            backdrop = activeBackdrop,
                            onClick = { searchActive = true },
                        )
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .alpha(barAlpha),
                )
            }

            if (searchProgress > 0.005f) {
                LaunchedEffect(searchActive) {
                    if (searchActive) {
                        withFrameNanos { }
                        runCatching { focusRequester.requestFocus() }
                        keyboardController?.show()
                    } else {
                        keyboardController?.hide()
                    }
                }
                val direction = if (searchBackEdge == 0) 1f else -1f
                val sbp = searchBackProgress.value
                val searchAlpha = (searchProgress * (1f - 0.35f * sbp)).fastCoerceIn(0f, 1f)
                val useSearchGlass = !isExpressive && activeBackdrop != null && !isReducedBlur
                val searchHighlight = remember(scope) {
                    LiquidInteractiveHighlight(animationScope = scope)
                }
                val searchTransform: GraphicsLayerScope.() -> Unit = {
                    val currentSbp = searchBackProgress.value
                    val baseScale = lerp(0.95f, 1f, searchProgress) * (1f - 0.06f * currentSbp)
                    if (isExpressive) {
                        translationX = direction * 18.dp.toPx() * currentSbp
                        scaleX = baseScale
                        scaleY = baseScale
                    } else {
                        val offset = searchHighlight.offset
                        val p = searchHighlight.pressProgress
                        val maxOffset = size.minDimension.coerceAtLeast(1f)
                        translationX = maxOffset * tanh(0.06f * offset.x / maxOffset) + direction * 18.dp.toPx() * currentSbp
                        translationY = maxOffset * tanh(0.06f * offset.y / maxOffset)
                        val normX = tanh(abs(offset.x) / (size.width.coerceAtLeast(1f) * 1.4f))
                        val normY = tanh(abs(offset.y) / (size.height.coerceAtLeast(1f) * 1.4f))
                        scaleX = baseScale * (1f + 0.025f * p + 0.020f * normX - 0.006f * normY)
                        scaleY = baseScale * (1f + 0.03f * p + 0.020f * normY - 0.006f * normX)
                    }
                }
                val searchChildAlpha = if (!useSearchGlass) Modifier.alpha(searchAlpha) else Modifier
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .then(if (isExpressive || isReducedBlur) Modifier.background(pageBg) else Modifier)
                        .statusBarsPadding()
                        .horizontalSafeDrawingPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .then(if (isTwoColumn) Modifier.widthIn(max = 720.dp) else Modifier)
                            .fillMaxWidth()
                            .height(48.dp)
                            .then(if (isExpressive) Modifier else searchHighlight.gestureModifier)
                            .then(if (!useSearchGlass) Modifier.graphicsLayer(searchTransform) else Modifier)
                            .then(
                                if (isExpressive) {
                                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, CAPSULE_SHAPE)
                                } else {
                                    Modifier.liquidGlassSurface(
                                        backdrop = activeBackdrop,
                                        shape = CAPSULE_SHAPE,
                                        blurRadius = 24.dp,
                                        refractionHeight = 14.dp,
                                        refractionAmount = 22.dp,
                                        chromaticAberration = false,
                                        surfaceAlpha = searchAlpha,
                                        shadowAlphaScale = (1f - sbp).fastCoerceIn(0f, 1f),
                                        layerTransform = searchTransform,
                                    )
                                },
                            )
                            .clip(CAPSULE_SHAPE)
                            .then(if (isExpressive) Modifier else searchHighlight.modifier)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = closeSearch,
                            modifier = Modifier.size(38.dp).then(searchChildAlpha),
                        ) {
                            Icon(
                                imageVector = CantaIcons.ArrowBack,
                                contentDescription = stringResource(Res.string.close),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box(
                            modifier = Modifier.weight(1f).then(searchChildAlpha),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.settings_search_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val searchFieldState = rememberSyncedTextFieldState(searchQuery) { searchQuery = it }
                            BasicTextField(
                                state = searchFieldState,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                onKeyboardAction = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(38.dp).then(searchChildAlpha),
                            ) {
                                Icon(
                                    imageVector = CantaIcons.Clear,
                                    contentDescription = stringResource(Res.string.clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavChevron() {
    Icon(
        imageVector = CantaIcons.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.size(20.dp),
    )
}
