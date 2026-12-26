package com.repforge.app

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.repforge.core.designsystem.component.LocalTabSpace
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme

internal enum class Tab(val key: NavKey, @param:StringRes val label: Int, val icon: ImageVector) {
    TodayTab(Today, R.string.tab_today, RepForgeIcons.Today),
    TrainTab(Train, R.string.tab_train, RepForgeIcons.Train),
    FoodTab(FoodDiary, R.string.tab_food, RepForgeIcons.Food),
    StatsTab(Stats, R.string.tab_stats, RepForgeIcons.Stats),
    YouTab(You, R.string.tab_you, RepForgeIcons.You),
}

/** From here on a window counts as medium in Material's size classes. */
private val MediumWidth = 600.dp

private val BarHeight = 64.dp
private val BarMargin = 12.dp

/** How far above the bar the page starts to fade. */
private val FadeAbove = 24.dp

/** Floats the tabs over the content, or puts them beside it in a wide window. Hidden while [selected] is null. */
@Composable
internal fun WithTabs(selected: Tab?, onSelect: (Tab) -> Unit, content: @Composable (Modifier) -> Unit) {
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val isVisible = selected != null
    if (width < MediumWidth) {
        Box {
            CompositionLocalProvider(LocalTabSpace provides BarHeight + BarMargin * 2) {
                content(Modifier.fillMaxSize())
            }
            AnimatedVisibility(
                visible = isVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(),
                exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeOut(),
            ) {
                // Cards that scroll under the bar would otherwise be cut by it and by the system's buttons.
                val page = MaterialTheme.colorScheme.surface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(0f to page.copy(alpha = 0f), 0.6f to page))
                        .padding(top = FadeAbove)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    FloatingTabs(selected, onSelect, Modifier.padding(BarMargin))
                }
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
private fun FloatingTabs(selected: Tab?, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    // The shadow says that the bar lies on top and the page goes on underneath.
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.hero,
        contentColor = colors.onHero,
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .height(BarHeight)
                .padding(horizontal = 8.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Tab.entries.forEach { tab ->
                val isSelected = tab == selected
                // Only the wide item may shrink; the others are already as small as a finger allows.
                FloatingTab(
                    tab = tab,
                    isSelected = isSelected,
                    onClick = { onSelect(tab) },
                    modifier = if (isSelected) Modifier.weight(1f, fill = false) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun FloatingTab(tab: Tab, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    val motion = MaterialTheme.motionScheme
    val label = stringResource(tab.label)
    val container by animateColorAsState(
        targetValue = if (isSelected) colors.accent else Color.Transparent,
        animationSpec = motion.defaultEffectsSpec(),
        label = "container",
    )
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(container)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val ink = if (isSelected) colors.onBlock else colors.onHero
        Icon(tab.icon, contentDescription = null, tint = ink)
        AnimatedVisibility(
            visible = isSelected,
            enter = expandHorizontally(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkHorizontally(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            Text(
                text = label,
                modifier = Modifier
                    .padding(start = 7.dp)
                    .clearAndSetSemantics {},
                color = ink,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                    selectedIconColor = RepForgeTheme.colors.onBlock,
                    selectedIndicatorColor = RepForgeTheme.colors.accent,
                ),
            )
        }
    }
}
