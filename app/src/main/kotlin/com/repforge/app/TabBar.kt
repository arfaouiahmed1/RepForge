package com.repforge.app

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme

internal enum class Tab(val key: NavKey, @param:StringRes val label: Int, val icon: ImageVector) {
    TodayTab(Today, R.string.tab_today, RepForgeIcons.Today),
    TrainTab(Train, R.string.tab_train, RepForgeIcons.Train),
    FoodTab(FoodDiary, R.string.tab_food, RepForgeIcons.Food),
    StatsTab(Stats, R.string.tab_stats, RepForgeIcons.Stats),
}

/** From here on a window counts as medium in Material's size classes. */
private val MediumWidth = 600.dp

/** Puts the tabs under the content, or beside it when the window is wide. Hidden while [selected] is null. */
@Composable
internal fun WithTabs(selected: Tab?, onSelect: (Tab) -> Unit, content: @Composable (Modifier) -> Unit) {
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val isVisible = selected != null
    if (width < MediumWidth) {
        Column {
            val inner = Modifier.weight(1f)
            content(if (isVisible) inner.consumeWindowInsets(WindowInsets.navigationBars) else inner)
            AnimatedVisibility(isVisible, enter = expandVertically(), exit = shrinkVertically()) {
                BottomTabs(selected, onSelect)
            }
        }
    } else {
        Row {
            AnimatedVisibility(isVisible, enter = expandHorizontally(), exit = shrinkHorizontally()) {
                SideTabs(selected, onSelect)
            }
            content(Modifier.weight(1f))
        }
    }
}

@Composable
private fun BottomTabs(selected: Tab?, onSelect: (Tab) -> Unit) {
    ShortNavigationBar(containerColor = MaterialTheme.colorScheme.surfaceBright) {
        Tab.entries.forEach { tab ->
            ShortNavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
                colors = ShortNavigationBarItemDefaults.colors(
                    selectedIconColor = RepForgeTheme.colors.lime,
                    selectedIndicatorColor = RepForgeTheme.colors.forest,
                ),
            )
        }
    }
}

@Composable
private fun SideTabs(selected: Tab?, onSelect: (Tab) -> Unit) {
    WideNavigationRail {
        Tab.entries.forEach { tab ->
            WideNavigationRailItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
                railExpanded = false,
                colors = WideNavigationRailItemDefaults.colors(
                    selectedIconColor = RepForgeTheme.colors.lime,
                    selectedIndicatorColor = RepForgeTheme.colors.forest,
                ),
            )
        }
    }
}
