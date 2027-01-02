package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.BuildInfo
import io.github.samolego.canta.data.AppThemeMode
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.about_disclaimer
import io.github.samolego.canta.generated.resources.about_disclaimer_desc
import io.github.samolego.canta.generated.resources.about_logs_desc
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
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.generated.resources.power_save_guard_description
import io.github.samolego.canta.generated.resources.power_save_guard_title
import io.github.samolego.canta.generated.resources.predictive_back_description
import io.github.samolego.canta.generated.resources.predictive_back_title
import io.github.samolego.canta.generated.resources.require_auth_setting
import io.github.samolego.canta.generated.resources.require_auth_setting_desc
import io.github.samolego.canta.generated.resources.root_mode_title
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.generated.resources.settings_category_advanced_desc
import io.github.samolego.canta.generated.resources.settings_category_advanced_title
import io.github.samolego.canta.generated.resources.settings_category_appearance_desc
import io.github.samolego.canta.generated.resources.settings_category_privilege_desc
import io.github.samolego.canta.generated.resources.settings_group_about
import io.github.samolego.canta.generated.resources.settings_group_appearance
import io.github.samolego.canta.generated.resources.settings_group_privilege
import io.github.samolego.canta.generated.resources.settings_search_empty
import io.github.samolego.canta.generated.resources.settings_search_hint
import io.github.samolego.canta.generated.resources.shizuku_mode_title
import io.github.samolego.canta.generated.resources.theme_mode_dark
import io.github.samolego.canta.generated.resources.theme_mode_light
import io.github.samolego.canta.generated.resources.theme_mode_system
import io.github.samolego.canta.generated.resources.theme_mode_title
import io.github.samolego.canta.generated.resources.ui_style_liquid_glass
import io.github.samolego.canta.generated.resources.ui_style_material_expressive
import io.github.samolego.canta.generated.resources.ui_style_title
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.SaltSectionTitle
import io.github.samolego.canta.ui.component.SearchableScreenTopBar
import io.github.samolego.canta.ui.component.SettingRowPosition
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.component.cantaPageBackgroundColor
import io.github.samolego.canta.ui.component.cantaVerticalOverscroll
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.icon.CantaIcons
import io.github.samolego.canta.ui.navigation.Screen
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import io.github.samolego.canta.util.PinyinSearchIndex
import io.github.samolego.canta.util.buildPinyinSearchIndex
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Feature flags driving which settings entries appear in the Level-1 hub and global settings search. */
@Immutable
data class SettingsSearchCapabilities(
    val hasDeviceUsers: Boolean = false,
    val supportsRoot: Boolean = false,
    val supportsShizuku: Boolean = false,
    val supportsDhizuku: Boolean = false,
) {
    val hasPrivilegeSection: Boolean
        get() = hasDeviceUsers || supportsRoot || supportsShizuku || supportsDhizuku
}

internal data class SettingsSearchEntry(
    val key: String,
    val title: String,
    val description: String,
    val category: String,
    val targetRoute: String,
    val keywords: String,
    val titlePinyin: PinyinSearchIndex,
    val categoryPinyin: PinyinSearchIndex,
    val descriptionPinyin: PinyinSearchIndex,
    val icon: ImageVector,
    val iconTint: Color,
) {
    fun matches(queryLower: String): Boolean {
        if (queryLower.isEmpty()) return true
        return title.contains(queryLower, ignoreCase = true) ||
            description.contains(queryLower, ignoreCase = true) ||
            category.contains(queryLower, ignoreCase = true) ||
            keywords.contains(queryLower, ignoreCase = true) ||
            titlePinyin.matches(queryLower) ||
            categoryPinyin.matches(queryLower) ||
            descriptionPinyin.matches(queryLower)
    }
}

@Composable
internal fun rememberSettingsSearchEntries(
    settingsViewModel: SettingsViewModel,
    capabilities: SettingsSearchCapabilities,
): List<SettingsSearchEntry> {
    val uiStyle by settingsViewModel.uiStyle.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()

    val privilegeCategory = stringResource(Res.string.settings_group_privilege)
    val appearanceCategory = stringResource(Res.string.settings_group_appearance)
    val advancedCategory = stringResource(Res.string.settings_category_advanced_title)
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
    val powerSaveGuardTitle = stringResource(Res.string.power_save_guard_title)
    val powerSaveGuardDesc = stringResource(Res.string.power_save_guard_description)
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
    val aboutTitle = stringResource(Res.string.about_title)
    val aboutDesc = stringResource(Res.string.about_subtitle, BuildInfo.VERSION_NAME)
    val logsTitle = stringResource(Res.string.logs)
    val logsDesc = stringResource(Res.string.about_logs_desc)
    val disclaimerTitle = stringResource(Res.string.about_disclaimer)
    val disclaimerDesc = stringResource(Res.string.about_disclaimer_desc)
    val openSourceTitle = stringResource(Res.string.about_open_source)
    val openSourceDesc = stringResource(Res.string.about_open_source_desc)
    val sponsorTitle = stringResource(Res.string.about_sponsor)
    val sponsorDesc = stringResource(Res.string.about_sponsor_desc)

    return remember(
        capabilities, primaryColor, uiStyleSummary, themeModeSummary,
        privilegeCategory, appearanceCategory, advancedCategory, aboutCategory,
        deviceUserTitle, rootTitle, shizukuTitle, dhizukuTitle,
        uiStyleTitle, themeTitle, dynamicColorTitle, customColorTitle, predictiveBackTitle, hapticTitle, powerSaveGuardTitle, powerSaveGuardDesc,
        authTitle, autoUpdateTitle, allowUnsafeTitle, bloatUrlTitle, commitsUrlTitle,
        aboutTitle, logsTitle, disclaimerTitle, openSourceTitle, sponsorTitle,
    ) {
        fun entry(
            key: String,
            title: String,
            description: String,
            category: String,
            targetRoute: String,
            keywords: String,
            icon: ImageVector,
            iconTint: Color,
        ): SettingsSearchEntry = SettingsSearchEntry(
            key = key,
            title = title,
            description = description,
            category = category,
            targetRoute = targetRoute,
            keywords = keywords,
            titlePinyin = buildPinyinSearchIndex(title),
            categoryPinyin = buildPinyinSearchIndex(category),
            descriptionPinyin = buildPinyinSearchIndex(description),
            icon = icon,
            iconTint = iconTint,
        )

        buildList {
            if (capabilities.hasDeviceUsers) {
                add(entry("user", deviceUserTitle, deviceUserDesc, privilegeCategory, Screen.SettingsPrivilege.route, "user multi space 多用户", CantaIcons.AccountCircle, Color(0xFF0EA5E9)))
            }
            if (capabilities.supportsRoot) {
                add(entry("root", rootTitle, "Magisk / KernelSU / APatch", privilegeCategory, Screen.SettingsPrivilege.route, "root su magisk ksu apatch", CantaIcons.Terminal, Color(0xFF10B981)))
            }
            if (capabilities.supportsShizuku) {
                add(entry("shizuku", shizukuTitle, "ADB / Shell / Stellar", privilegeCategory, Screen.SettingsPrivilege.route, "shizuku adb shell stellar", CantaIcons.Bolt, Color(0xFF3B82F6)))
            }
            if (capabilities.supportsDhizuku) {
                add(entry("dhizuku", dhizukuTitle, "Device Owner", privilegeCategory, Screen.SettingsPrivilege.route, "dhizuku device owner", CantaIcons.Security, Color(0xFF6366F1)))
            }
            add(entry("ui_style", uiStyleTitle, uiStyleSummary, appearanceCategory, Screen.SettingsAppearance.route, "style liquid glass material design m3e expressive 液态玻璃", CantaIcons.Palette, Color(0xFF8B5CF6)))
            add(entry("theme", themeTitle, themeModeSummary, appearanceCategory, Screen.SettingsAppearance.route, "theme dark light system 暗色 亮色 跟随系统", CantaIcons.BrightnessAuto, Color(0xFFF59E0B)))
            add(entry("dynamic_color", dynamicColorTitle, dynamicColorDesc, appearanceCategory, Screen.SettingsAppearance.route, "material you dynamic wallpaper 动态取色 壁纸", CantaIcons.Wallpaper, Color(0xFF6366F1)))
            add(entry("custom_color", customColorTitle, customColorDesc, appearanceCategory, Screen.SettingsAppearance.route, "seed color hex palette 自定义 颜色 色板 主题色", CantaIcons.AutoAwesome, primaryColor))
            add(entry("predictive_back", predictiveBackTitle, predictiveBackDesc, appearanceCategory, Screen.SettingsAppearance.route, "back gesture animation 预测性 返回 动画 手势", CantaIcons.Undo, Color(0xFF14B8A6)))
            add(entry("haptic", hapticTitle, hapticDesc, appearanceCategory, Screen.SettingsAppearance.route, "haptic vibration 震动 振动 触觉", CantaIcons.Vibration, Color(0xFFEC4899)))
            add(entry("power_save_guard", powerSaveGuardTitle, powerSaveGuardDesc, appearanceCategory, Screen.SettingsAppearance.route, "battery power save guard 省电 守护 模糊 特效 震动", CantaIcons.BatterySaver, Color(0xFF10B981)))
            add(entry("auth", authTitle, authDesc, advancedCategory, Screen.SettingsAdvanced.route, "biometric fingerprint lock 身份 认证 指纹 人脸", CantaIcons.Lock, Color(0xFFEF4444)))
            add(entry("auto_update", autoUpdateTitle, autoUpdateDesc, advancedCategory, Screen.SettingsAdvanced.route, "uad update list 自动 更新 标注", CantaIcons.Update, Color(0xFF3B82F6)))
            add(entry("unsafe", allowUnsafeTitle, allowUnsafeDesc, advancedCategory, Screen.SettingsAdvanced.route, "unsafe danger 危险 勿删", CantaIcons.Dangerous, Color(0xFFEF4444)))
            add(entry("bloat_url", bloatUrlTitle, bloatUrlDesc, advancedCategory, Screen.SettingsAdvanced.route, "url json link 标注 链接 源 还原", CantaIcons.Link, primaryColor))
            add(entry("commits_url", commitsUrlTitle, commitsUrlDesc, advancedCategory, Screen.SettingsAdvanced.route, "commit url github 提交 链接 还原", CantaIcons.Commit, primaryColor))
            add(entry("about", aboutTitle, aboutDesc, aboutCategory, Screen.About.route, "about version github 关于 版本", CantaIcons.Info, primaryColor))
            add(entry("logs", logsTitle, logsDesc, aboutCategory, Screen.Logs.route, "logs log 日志 日志记录 诊断", CantaIcons.Description, Color(0xFF10B981)))
            add(entry("disclaimer", disclaimerTitle, disclaimerDesc, aboutCategory, Screen.About.route, "disclaimer risk 免责 声明 风险", CantaIcons.PrivacyTip, Color(0xFFF59E0B)))
            add(entry("licenses", openSourceTitle, openSourceDesc, aboutCategory, Screen.OpenSourceLicenses.route, "license oss 开源 声明 许可", CantaIcons.Gavel, Color(0xFF3B82F6)))
            add(entry("sponsor", sponsorTitle, sponsorDesc, aboutCategory, Screen.Sponsor.route, "sponsor donate wechat alipay 支持 赞助 微信 支付宝", CantaIcons.Favorite, Color(0xFFEC4899)))
        }
    }
}

/**
 * Full-page settings search results overlay mounted ONLY when the query is non-blank,
 * keeping the underlying settings page completely untouched while the search bar is empty.
 */
@Composable
internal fun SettingsSearchResultsOverlay(
    results: List<SettingsSearchEntry>,
    scrollState: ScrollState,
    pageBg: Color,
    isTwoColumn: Boolean,
    topPadding: Dp,
    bottomPadding: Dp,
    onOverscrollChanged: (Float) -> Unit,
    onEntryClick: (SettingsSearchEntry) -> Unit,
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 960.dp,
    showCategoryPrefix: Boolean = true,
) {
    val canScrollResults by remember(scrollState) {
        derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .imePadding()
            .cantaVerticalOverscroll(
                enabled = canScrollResults,
                onOffsetChanged = onOverscrollChanged,
            )
            .verticalScroll(scrollState, enabled = canScrollResults)
            .horizontalSafeDrawingPadding()
            .padding(top = topPadding, bottom = bottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isTwoColumn) maxContentWidth else Dp.Unspecified),
        ) {
            if (results.isEmpty()) {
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
                SaltRoundedGroup(horizontalPadding = 16.dp) {
                    results.forEachIndexed { index, entry ->
                        val position = when {
                            results.size == 1 -> SettingRowPosition.SINGLE
                            index == 0 -> SettingRowPosition.TOP
                            index == results.lastIndex -> SettingRowPosition.BOTTOM
                            else -> SettingRowPosition.MIDDLE
                        }
                        SettingsItem(
                            title = entry.title,
                            description = if (showCategoryPrefix) {
                                "${entry.category} · ${entry.description}"
                            } else {
                                entry.description
                            },
                            icon = entry.icon,
                            iconTint = entry.iconTint,
                            position = position,
                            onClick = { onEntryClick(entry) },
                            trailing = {
                                Icon(
                                    imageVector = CantaIcons.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                        )
                        if (index < results.lastIndex) {
                            SaltGroupDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPrivilege: () -> Unit,
    onNavigateToAppearance: () -> Unit,
    onNavigateToAdvanced: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    settingsViewModel: SettingsViewModel,
    searchCapabilities: SettingsSearchCapabilities,
) {
    val uiStyle by settingsViewModel.uiStyle.collectAsStateWithLifecycle()
    val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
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
    val searchIndex = if (searchActive) {
        rememberSettingsSearchEntries(settingsViewModel, searchCapabilities)
    } else {
        emptyList()
    }
    val trimmedQueryLower = searchQuery.trim().lowercase()
    val filteredResults = remember(searchIndex, trimmedQueryLower) {
        if (trimmedQueryLower.isEmpty()) emptyList()
        else searchIndex.filter { it.matches(trimmedQueryLower) }
    }

    val privilegeCategory = stringResource(Res.string.settings_group_privilege)
    val appearanceCategory = stringResource(Res.string.settings_group_appearance)
    val advancedCategory = stringResource(Res.string.settings_category_advanced_title)
    val aboutCategory = stringResource(Res.string.settings_group_about)
    val aboutTitle = stringResource(Res.string.about_title)
    val aboutDesc = stringResource(Res.string.about_subtitle, BuildInfo.VERSION_NAME)
    val primaryColor = MaterialTheme.colorScheme.primary

    val uiStyleSummary = when (uiStyle) {
        AppUiStyle.LIQUID_GLASS -> stringResource(Res.string.ui_style_liquid_glass)
        AppUiStyle.MATERIAL_EXPRESSIVE -> stringResource(Res.string.ui_style_material_expressive)
    }
    val themeModeSummary = when (themeMode) {
        AppThemeMode.SYSTEM -> stringResource(Res.string.theme_mode_system)
        AppThemeMode.LIGHT -> stringResource(Res.string.theme_mode_light)
        AppThemeMode.DARK -> stringResource(Res.string.theme_mode_dark)
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()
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
            val groupHPad = if (isTwoColumn) 0.dp else 16.dp
            val titleHPad = if (isTwoColumn) 8.dp else 24.dp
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
                        .cantaVerticalOverscroll(
                            enabled = canScrollContent && !showingSearchResults,
                            onOffsetChanged = { overscrollY = it },
                        )
                        .verticalScroll(scrollState, enabled = canScrollContent)
                        .horizontalSafeDrawingPadding()
                        .padding(top = topPadding, bottom = bottomPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val privilegeCategorySection: @Composable () -> Unit = {
                        if (searchCapabilities.hasPrivilegeSection) {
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
                    }
                    val appearanceCategorySection: @Composable () -> Unit = {
                        SaltSectionTitle(appearanceCategory, horizontalPadding = titleHPad)
                        SaltRoundedGroup(horizontalPadding = groupHPad) {
                            SettingsItem(
                                title = appearanceCategory,
                                description = "$uiStyleSummary · $themeModeSummary · ${stringResource(Res.string.settings_category_appearance_desc)}",
                                icon = CantaIcons.Palette,
                                iconTint = Color(0xFF8B5CF6),
                                position = SettingRowPosition.SINGLE,
                                onClick = onNavigateToAppearance,
                                trailing = { NavChevron() },
                            )
                        }
                    }
                    val advancedCategorySection: @Composable () -> Unit = {
                        SaltSectionTitle(advancedCategory, horizontalPadding = titleHPad)
                        SaltRoundedGroup(horizontalPadding = groupHPad) {
                            SettingsItem(
                                title = advancedCategory,
                                description = stringResource(Res.string.settings_category_advanced_desc),
                                icon = CantaIcons.Build,
                                iconTint = Color(0xFF64748B),
                                position = SettingRowPosition.SINGLE,
                                onClick = onNavigateToAdvanced,
                                trailing = { NavChevron() },
                            )
                        }
                    }
                    val aboutCategorySection: @Composable () -> Unit = {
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
                                if (searchCapabilities.hasPrivilegeSection) {
                                    privilegeCategorySection()
                                    appearanceCategorySection()
                                } else {
                                    appearanceCategorySection()
                                    advancedCategorySection()
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                if (searchCapabilities.hasPrivilegeSection) {
                                    advancedCategorySection()
                                    aboutCategorySection()
                                } else {
                                    aboutCategorySection()
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            privilegeCategorySection()
                            appearanceCategorySection()
                            advancedCategorySection()
                            aboutCategorySection()
                        }
                    }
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
                        maxContentWidth = 960.dp,
                        onEntryClick = { entry ->
                            searchActive = false
                            searchQuery = ""
                            onNavigateToRoute(entry.targetRoute)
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
                title = { Text(stringResource(Res.string.settings)) },
                searchActive = searchActive,
                onSearchActiveChange = { searchActive = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                searchPlaceholder = stringResource(Res.string.settings_search_hint),
                backdrop = activeBackdrop,
                containerColor = pageBg,
                maxContentWidth = if (isTwoColumn) 960.dp else Dp.Unspecified,
                canScrollToTop = canScrollTop,
                onScrollToTop = {
                    scope.launch {
                        if (showingSearchResults) searchScrollState.animateScrollTo(0)
                        else scrollState.animateScrollTo(0)
                    }
                },
                modifier = Modifier.align(Alignment.TopCenter),
            )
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
