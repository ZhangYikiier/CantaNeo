package io.github.samolego.canta.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import io.github.samolego.canta.data.AppUiStyle
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.search_apps
import io.github.samolego.canta.ui.theme.LocalAppUiStyle
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import org.jetbrains.compose.resources.stringResource

/**
 * Portrait bottom dock combining the navigation capsule on the left with a
 * detached `64.dp` COUI morphing Search button on the right.
 * Tapping Search stretches the circle leftward into `[ 🔍 搜索应用 × ] [ 取消 ]`
 * above the IME while the navigation capsule fades smoothly back, with live predictive back.
 */
@Composable
fun PortraitBottomDock(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    appListViewModel: AppListViewModel,
    searchActive: Boolean,
    onSearchActiveChange: (Boolean) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    val isExpressive = LocalAppUiStyle.current == AppUiStyle.MATERIAL_EXPRESSIVE
    val controller = rememberCouiMorphSearchController(active = searchActive, isExpressive = isExpressive)

    val bottomInsets = if (searchActive || controller.isExpandedOrAnimating) {
        WindowInsets.navigationBars.union(WindowInsets.ime)
    } else {
        WindowInsets.navigationBars
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(bottomInsets)
            .horizontalSafeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            val dockAlpha = controller.toolbarVisualAlpha
            if (dockAlpha > 0.005f) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (dockAlpha < 0.05f) Modifier.clearAndSetSemantics {} else Modifier)
                        .graphicsLayer {
                            val s = controller.toolbarScale
                            scaleX = s
                            scaleY = s
                        },
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isExpressive) {
                        ExpressiveBottomNavBar(
                            selectedIndex = selectedIndex,
                            onSelect = onSelectTab,
                            surfaceAlpha = dockAlpha,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        LiquidBottomNavBar(
                            selectedIndex = selectedIndex,
                            onSelect = onSelectTab,
                            backdrop = backdrop,
                            surfaceAlpha = dockAlpha,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Reserve exact 64dp slot occupied by the resting CouiMorphingSearchPair circle.
                    Spacer(modifier = Modifier.width(64.dp))
                }
            }

            CouiMorphingSearchPair(
                query = appListViewModel.searchQuery,
                onQueryChange = { appListViewModel.searchQuery = it },
                active = searchActive,
                onActiveChange = onSearchActiveChange,
                controller = controller,
                placeholder = stringResource(Res.string.search_apps),
                backdrop = backdrop,
                collapsedWidth = 64.dp,
                collapsedHeight = 64.dp,
                expandedHeight = 56.dp,
                gap = 10.dp,
                collapsedIconSize = 24.dp,
                expandedIconSize = 20.dp,
                shadowRadius = 18.dp,
                shadowOffsetY = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
