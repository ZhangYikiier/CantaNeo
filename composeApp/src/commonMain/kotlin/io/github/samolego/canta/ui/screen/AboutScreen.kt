package io.github.samolego.canta.ui.screen

import io.github.samolego.canta.ui.icon.CantaIcons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.BuildInfo
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.about_disclaimer
import io.github.samolego.canta.generated.resources.about_disclaimer_desc
import io.github.samolego.canta.generated.resources.about_logs_desc
import io.github.samolego.canta.generated.resources.about_open_source
import io.github.samolego.canta.generated.resources.about_open_source_desc
import io.github.samolego.canta.generated.resources.about_project_url
import io.github.samolego.canta.generated.resources.about_search_hint
import io.github.samolego.canta.generated.resources.about_sponsor
import io.github.samolego.canta.generated.resources.about_sponsor_desc
import io.github.samolego.canta.generated.resources.about_title
import io.github.samolego.canta.generated.resources.about_version_badge
import io.github.samolego.canta.generated.resources.app_icon
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.ui.component.AboutAuroraBackground
import io.github.samolego.canta.ui.component.CAPSULE_SHAPE
import io.github.samolego.canta.ui.component.LocalLiquidBackdrop
import io.github.samolego.canta.ui.component.ProgressiveEdgeBlur
import io.github.samolego.canta.ui.component.SaltGroupDivider
import io.github.samolego.canta.ui.component.SaltRoundedGroup
import io.github.samolego.canta.ui.component.SaltSectionTitle
import io.github.samolego.canta.ui.component.SearchableScreenTopBar
import io.github.samolego.canta.ui.component.SettingRowPosition
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.component.cantaVerticalOverscroll
import io.github.samolego.canta.ui.component.horizontalSafeDrawingPadding
import io.github.samolego.canta.ui.dialog.AboutDisclaimerDialog
import io.github.samolego.canta.ui.navigation.Screen
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.theme.LocalReducedBlur
import io.github.samolego.canta.util.buildPinyinSearchIndex
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val CANTANEO_PROJECT_URL = "https://github.com/ZhangYikiier/CantaNeo"

@Composable
fun AboutScreen(
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
    openDisclaimerOnLaunch: Boolean = false,
    onConsumeOpenDisclaimer: () -> Unit = {},
    onNavigateToLogs: () -> Unit,
    onNavigateToLicenses: () -> Unit,
    onNavigateToSponsor: () -> Unit,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val isReducedBlur = LocalReducedBlur.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBg = io.github.samolego.canta.ui.component.cantaPageBackgroundColor()
    val activeBackdrop = if (isExpressive || isReducedBlur) {
        null
    } else {
        rememberLayerBackdrop {
            drawRect(pageBg)
            drawContent()
        }
    }
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val aboutScope = rememberCoroutineScope()
    var showDisclaimerDialog by rememberSaveable { mutableStateOf(false) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val showingSearchResults = searchActive && searchQuery.isNotBlank()
    val searchScrollState = rememberScrollState()
    var searchOverscrollY by remember { mutableFloatStateOf(0f) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val aboutCategory = stringResource(Res.string.about_title)
    val projectUrlTitle = stringResource(Res.string.about_project_url)
    val logsTitle = stringResource(Res.string.logs)
    val logsDesc = stringResource(Res.string.about_logs_desc)
    val disclaimerTitle = stringResource(Res.string.about_disclaimer)
    val disclaimerDesc = stringResource(Res.string.about_disclaimer_desc)
    val openSourceTitle = stringResource(Res.string.about_open_source)
    val openSourceDesc = stringResource(Res.string.about_open_source_desc)
    val sponsorTitle = stringResource(Res.string.about_sponsor)
    val sponsorDesc = stringResource(Res.string.about_sponsor_desc)

    val aboutSearchEntries = if (searchActive) {
        remember(
            primaryColor,
            aboutCategory,
            projectUrlTitle,
            logsTitle,
            logsDesc,
            disclaimerTitle,
            disclaimerDesc,
            openSourceTitle,
            openSourceDesc,
            sponsorTitle,
            sponsorDesc,
        ) {
            fun entry(
                key: String,
                title: String,
                description: String,
                targetRoute: String,
                keywords: String,
                icon: androidx.compose.ui.graphics.vector.ImageVector,
                iconTint: Color,
            ): SettingsSearchEntry = SettingsSearchEntry(
                key = key,
                title = title,
                description = description,
                category = aboutCategory,
                targetRoute = targetRoute,
                keywords = keywords,
                titlePinyin = buildPinyinSearchIndex(title),
                categoryPinyin = buildPinyinSearchIndex(aboutCategory),
                descriptionPinyin = buildPinyinSearchIndex(description),
                icon = icon,
                iconTint = iconTint,
            )
            listOf(
                entry(
                    key = "project_url",
                    title = projectUrlTitle,
                    description = CANTANEO_PROJECT_URL,
                    targetRoute = Screen.About.route,
                    keywords = "github repo source url project 项目 地址 源码 仓库",
                    icon = CantaIcons.Code,
                    iconTint = primaryColor,
                ),
                entry(
                    key = "logs",
                    title = logsTitle,
                    description = logsDesc,
                    targetRoute = Screen.Logs.route,
                    keywords = "logs log 日志 日志记录 运行 诊断",
                    icon = CantaIcons.Description,
                    iconTint = Color(0xFF10B981),
                ),
                entry(
                    key = "disclaimer",
                    title = disclaimerTitle,
                    description = disclaimerDesc,
                    targetRoute = Screen.About.route,
                    keywords = "disclaimer risk 免责 声明 风险 责任",
                    icon = CantaIcons.PrivacyTip,
                    iconTint = Color(0xFFF59E0B),
                ),
                entry(
                    key = "licenses",
                    title = openSourceTitle,
                    description = openSourceDesc,
                    targetRoute = Screen.OpenSourceLicenses.route,
                    keywords = "license oss open source 开源 声明 许可 致谢",
                    icon = CantaIcons.Gavel,
                    iconTint = Color(0xFF0284C7),
                ),
                entry(
                    key = "sponsor",
                    title = sponsorTitle,
                    description = sponsorDesc,
                    targetRoute = Screen.Sponsor.route,
                    keywords = "sponsor donate wechat alipay 支持 赞助 微信 支付宝",
                    icon = CantaIcons.Favorite,
                    iconTint = Color(0xFFF43F5E),
                ),
            )
        }
    } else {
        emptyList()
    }
    val trimmedQueryLower = searchQuery.trim().lowercase()
    val filteredAboutResults = remember(aboutSearchEntries, trimmedQueryLower) {
        if (trimmedQueryLower.isEmpty()) emptyList()
        else aboutSearchEntries.filter { it.matches(trimmedQueryLower) }
    }
    val onAboutSearchEntryClick: (SettingsSearchEntry) -> Unit = { entry ->
        searchActive = false
        searchQuery = ""
        when (entry.key) {
            "project_url" -> platform.openUrl(CANTANEO_PROJECT_URL)
            "logs" -> onNavigateToLogs()
            "disclaimer" -> showDisclaimerDialog = true
            "licenses" -> onNavigateToLicenses()
            "sponsor" -> onNavigateToSponsor()
        }
    }

    LaunchedEffect(openDisclaimerOnLaunch) {
        if (openDisclaimerOnLaunch) {
            showDisclaimerDialog = true
            onConsumeOpenDisclaimer()
        }
    }

    val heroTitleBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFE0D7FF),
                    Color(0xFFB3D9FF),
                ),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF4F3E8E),
                    Color(0xFF7B3D79),
                    Color(0xFF2D4F9E),
                ),
            )
        }
    }

    val chevron: @Composable () -> Unit = {
        Icon(
            imageVector = CantaIcons.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp),
        )
    }

    val menuGroup: @Composable (Dp) -> Unit = { groupHPad ->
        SaltRoundedGroup(horizontalPadding = groupHPad) {
            SettingsItem(
                title = stringResource(Res.string.about_project_url),
                description = CANTANEO_PROJECT_URL,
                icon = CantaIcons.Code,
                iconTint = MaterialTheme.colorScheme.primary,
                position = SettingRowPosition.TOP,
                onClick = { platform.openUrl(CANTANEO_PROJECT_URL) },
                trailing = chevron,
            )
            SaltGroupDivider()
            SettingsItem(
                title = stringResource(Res.string.logs),
                description = stringResource(Res.string.about_logs_desc),
                icon = CantaIcons.Description,
                iconTint = Color(0xFF10B981),
                position = SettingRowPosition.MIDDLE,
                onClick = onNavigateToLogs,
                trailing = chevron,
            )
            SaltGroupDivider()
            SettingsItem(
                title = stringResource(Res.string.about_disclaimer),
                description = stringResource(Res.string.about_disclaimer_desc),
                icon = CantaIcons.PrivacyTip,
                iconTint = Color(0xFFF59E0B),
                position = SettingRowPosition.MIDDLE,
                onClick = { showDisclaimerDialog = true },
                trailing = chevron,
            )
            SaltGroupDivider()
            SettingsItem(
                title = stringResource(Res.string.about_open_source),
                description = stringResource(Res.string.about_open_source_desc),
                icon = CantaIcons.Gavel,
                iconTint = Color(0xFF0284C7),
                position = SettingRowPosition.MIDDLE,
                onClick = onNavigateToLicenses,
                trailing = chevron,
            )
            SaltGroupDivider()
            SettingsItem(
                title = stringResource(Res.string.about_sponsor),
                description = stringResource(Res.string.about_sponsor_desc),
                icon = CantaIcons.Favorite,
                iconTint = Color(0xFFF43F5E),
                position = SettingRowPosition.BOTTOM,
                onClick = onNavigateToSponsor,
                trailing = chevron,
            )
        }
    }

    val heroContent: @Composable (Boolean, @Composable BoxScope.() -> Unit) -> Unit = { isWide, inner ->
        if (isExpressive) {
            val washColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.28f else 0.40f)
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWide) 320.dp else 400.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(washColor, Color.Transparent),
                            ),
                        ),
                )
                inner()
            }
        } else {
            AboutAuroraBackground(
                isDarkTheme = isDark,
                isWideLayout = isWide,
                reducedMotion = isReducedBlur,
                surfaceColor = pageBg,
                alpha = { 1f },
                modifier = Modifier.fillMaxSize(),
                content = inner,
            )
        }
    }

    CompositionLocalProvider(LocalLiquidBackdrop provides activeBackdrop) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(pageBg)) {
            val isTwoColumn = maxWidth > maxHeight && maxWidth >= 640.dp
            if (isTwoColumn) {
                val scrollState = rememberScrollState()
                var rightOverscrollY by remember { mutableFloatStateOf(0f) }
                val canScrollRightContent by remember(scrollState) { derivedStateOf { scrollState.maxValue in 1 until Int.MAX_VALUE } }
                val canScrollRight by remember(scrollState, searchScrollState, showingSearchResults) {
                    derivedStateOf {
                        if (showingSearchResults) searchScrollState.canScrollBackward
                        else scrollState.canScrollBackward
                    }
                }
                val showTopBlur = canScrollRight || (if (showingSearchResults) searchOverscrollY < -1f else rightOverscrollY < -1f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
                ) {
                    heroContent(true) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 920.dp)
                                .align(Alignment.Center)
                                .horizontalSafeDrawingPadding()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.88f)
                                    .fillMaxHeight()
                                    .padding(top = statusBarTop + 68.dp, bottom = navBottom + 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                val iconShape = RoundedCornerShape(if (isExpressive) 26.dp else 22.dp)
                                Image(
                                    painter = painterResource(Res.drawable.app_icon),
                                    contentDescription = APP_NAME,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(iconShape)
                                        .then(
                                            if (isExpressive) {
                                                Modifier
                                            } else {
                                                Modifier.border(
                                                    width = 1.dp,
                                                    color = Color.White.copy(alpha = if (isDark) 0.20f else 0.65f),
                                                    shape = iconShape,
                                                )
                                            },
                                        ),
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = APP_NAME,
                                    style = if (isExpressive) {
                                        TextStyle(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.4).sp,
                                        )
                                    } else {
                                        TextStyle(
                                            brush = heroTitleBrush,
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.4).sp,
                                        )
                                    },
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = CAPSULE_SHAPE,
                                    color = if (isExpressive) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        Color(0xFF787880).copy(alpha = if (isDark) 0.26f else 0.14f)
                                    },
                                ) {
                                    Text(
                                        text = stringResource(
                                            Res.string.about_version_badge,
                                            BuildInfo.VERSION_NAME,
                                            BuildInfo.VERSION_CODE,
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isExpressive) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f)
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.12f)
                                    .fillMaxHeight()
                                    .cantaVerticalOverscroll(
                                        enabled = canScrollRightContent && !showingSearchResults,
                                        onOffsetChanged = { rightOverscrollY = it },
                                    )
                                    .verticalScroll(scrollState, enabled = canScrollRightContent)
                                    .padding(top = statusBarTop + 68.dp, bottom = navBottom + 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                menuGroup(0.dp)
                            }
                        }
                    }

                    if (showingSearchResults) {
                        SettingsSearchResultsOverlay(
                            results = filteredAboutResults,
                            scrollState = searchScrollState,
                            pageBg = pageBg,
                            isTwoColumn = true,
                            topPadding = statusBarTop + 68.dp,
                            bottomPadding = navBottom + 40.dp,
                            onOverscrollChanged = { searchOverscrollY = it },
                            maxContentWidth = 920.dp,
                            showCategoryPrefix = false,
                            onEntryClick = onAboutSearchEntryClick,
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
                            .height(statusBarTop + 76.dp),
                    )
                }
                SearchableScreenTopBar(
                    onNavigateBack = onNavigateBack,
                    title = {
                        Text(
                            text = stringResource(Res.string.about_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    searchActive = searchActive,
                    onSearchActiveChange = { searchActive = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    searchPlaceholder = stringResource(Res.string.about_search_hint),
                    backdrop = activeBackdrop,
                    containerColor = if (showingSearchResults) pageBg else Color.Transparent,
                    showSolidBackgroundInReducedBlur = showingSearchResults,
                    maxContentWidth = 920.dp,
                    canScrollToTop = canScrollRight,
                    onScrollToTop = {
                        aboutScope.launch {
                            if (showingSearchResults) searchScrollState.animateScrollTo(0)
                            else scrollState.animateScrollTo(0)
                        }
                    },
                    predictiveBackEnabled = !showDisclaimerDialog,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            } else {
                val lazyListState = rememberLazyListState()
                val density = LocalDensity.current
                var heroContentHeightPx by remember { mutableIntStateOf(0) }
                var heroSpacerHeightPx by remember { mutableIntStateOf(0) }
                var heroOverscrollY by remember { mutableFloatStateOf(0f) }

                val heroContentHeightDp = if (heroContentHeightPx > 0) {
                    with(density) { heroContentHeightPx.toDp() }
                } else {
                    184.dp
                }
                val scrollProgress by remember {
                    derivedStateOf {
                        if (lazyListState.firstVisibleItemIndex > 0) {
                            1f
                        } else {
                            val denom = if (heroSpacerHeightPx > 0) {
                                heroSpacerHeightPx.toFloat()
                            } else {
                                with(density) { (heroContentHeightDp + 76.dp).toPx() }.coerceAtLeast(1f)
                            }
                            (lazyListState.firstVisibleItemScrollOffset.toFloat() / denom).coerceIn(0f, 1f)
                        }
                    }
                }
                val canScrollPortrait by remember(lazyListState) {
                    derivedStateOf { lazyListState.canScrollForward || lazyListState.canScrollBackward }
                }
                val canScrollPortraitTop by remember(lazyListState, searchScrollState, showingSearchResults) {
                    derivedStateOf {
                        if (showingSearchResults) searchScrollState.canScrollBackward
                        else lazyListState.canScrollBackward
                    }
                }
                val showTopBlur = canScrollPortraitTop || (if (showingSearchResults) searchOverscrollY < -1f else heroOverscrollY < -1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (activeBackdrop != null) Modifier.layerBackdrop(activeBackdrop) else Modifier),
                ) {
                    val portraitHeroContent: @Composable BoxScope.() -> Unit = {
                        // Sticky collapsing hero pinned behind the scrolling card group (matches Video 2).
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = statusBarTop + 88.dp)
                                .graphicsLayer {
                                    translationY = heroOverscrollY.coerceAtLeast(0f) * 0.45f
                                }
                                .onSizeChanged { size ->
                                    if (size.height > 0) heroContentHeightPx = size.height
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val iconShape = RoundedCornerShape(if (isExpressive) 26.dp else 22.dp)
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .graphicsLayer {
                                        val p = ((scrollProgress - 0.35f) / 0.15f).coerceIn(0f, 1f)
                                        alpha = 1f - p
                                        val s = 1f - 0.06f * p
                                        scaleX = s
                                        scaleY = s
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(Res.drawable.app_icon),
                                    contentDescription = APP_NAME,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(iconShape)
                                        .then(
                                            if (isExpressive) {
                                                Modifier
                                            } else {
                                                Modifier.border(
                                                    width = 1.dp,
                                                    color = Color.White.copy(alpha = if (isDark) 0.22f else 0.72f),
                                                    shape = iconShape,
                                                )
                                            },
                                        ),
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = APP_NAME,
                                style = if (isExpressive) {
                                    TextStyle(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp,
                                    )
                                } else {
                                    TextStyle(
                                        brush = heroTitleBrush,
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp,
                                    )
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.graphicsLayer {
                                    val p = ((scrollProgress - 0.20f) / 0.15f).coerceIn(0f, 1f)
                                    alpha = 1f - p
                                    val s = 1f - 0.05f * p
                                    scaleX = s
                                    scaleY = s
                                },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (isExpressive) {
                                Surface(
                                    shape = CAPSULE_SHAPE,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.graphicsLayer {
                                        val p = ((scrollProgress - 0.05f) / 0.15f).coerceIn(0f, 1f)
                                        alpha = 1f - p
                                        val s = 1f - 0.05f * p
                                        scaleX = s
                                        scaleY = s
                                    },
                                ) {
                                    Text(
                                        text = stringResource(
                                            Res.string.about_version_badge,
                                            BuildInfo.VERSION_NAME,
                                            BuildInfo.VERSION_CODE,
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(
                                        Res.string.about_version_badge,
                                        BuildInfo.VERSION_NAME,
                                        BuildInfo.VERSION_CODE,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.graphicsLayer {
                                        val p = ((scrollProgress - 0.05f) / 0.15f).coerceIn(0f, 1f)
                                        alpha = 1f - p
                                        val s = 1f - 0.05f * p
                                        scaleX = s
                                        scaleY = s
                                    },
                                )
                            }
                        }

                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .cantaVerticalOverscroll(
                                    enabled = canScrollPortrait && !showingSearchResults,
                                    onOffsetChanged = { heroOverscrollY = it },
                                ),
                            contentPadding = PaddingValues(
                                top = statusBarTop + 56.dp,
                                bottom = navBottom + 48.dp,
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            item(key = "hero_spacer") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(heroContentHeightDp + 76.dp)
                                        .onSizeChanged { heroSpacerHeightPx = it.height },
                                )
                            }
                            item(key = "about_content") {
                                Column(
                                    modifier = Modifier
                                        .fillParentMaxHeight()
                                        .widthIn(max = 560.dp)
                                        .fillMaxWidth(),
                                ) {
                                    SaltSectionTitle(
                                        text = stringResource(Res.string.about_title),
                                        horizontalPadding = 24.dp,
                                    )
                                    menuGroup(16.dp)
                                }
                            }
                        }
                    }
                    if (isExpressive) {
                        val washColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.28f else 0.40f)
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(400.dp)
                                    .graphicsLayer { alpha = (1f - scrollProgress).coerceIn(0f, 1f) }
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(washColor, Color.Transparent),
                                        ),
                                    ),
                            )
                            portraitHeroContent()
                        }
                    } else {
                        AboutAuroraBackground(
                            isDarkTheme = isDark,
                            isWideLayout = false,
                            reducedMotion = isReducedBlur,
                            surfaceColor = pageBg,
                            alpha = { (1f - scrollProgress).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxSize(),
                            content = portraitHeroContent,
                        )
                    }

                    if (showingSearchResults) {
                        SettingsSearchResultsOverlay(
                            results = filteredAboutResults,
                            scrollState = searchScrollState,
                            pageBg = pageBg,
                            isTwoColumn = false,
                            topPadding = statusBarTop + 72.dp,
                            bottomPadding = navBottom + 56.dp,
                            onOverscrollChanged = { searchOverscrollY = it },
                            maxContentWidth = 560.dp,
                            showCategoryPrefix = false,
                            onEntryClick = onAboutSearchEntryClick,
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
                            .height(statusBarTop + 76.dp),
                    )
                }

                SearchableScreenTopBar(
                    onNavigateBack = onNavigateBack,
                    title = {
                        Text(
                            text = stringResource(Res.string.about_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    searchActive = searchActive,
                    onSearchActiveChange = { searchActive = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    searchPlaceholder = stringResource(Res.string.about_search_hint),
                    backdrop = activeBackdrop,
                    containerColor = if (showingSearchResults) pageBg else Color.Transparent,
                    showSolidBackgroundInReducedBlur = showingSearchResults,
                    maxContentWidth = 560.dp,
                    canScrollToTop = canScrollPortraitTop,
                    onScrollToTop = {
                        aboutScope.launch {
                            if (showingSearchResults) searchScrollState.animateScrollTo(0)
                            else lazyListState.animateScrollToItem(0)
                        }
                    },
                    predictiveBackEnabled = !showDisclaimerDialog,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }

            if (showDisclaimerDialog) {
                AboutDisclaimerDialog(onDismiss = { showDisclaimerDialog = false })
            }
        }
    }
}
