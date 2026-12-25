package com.repforge.feature.settings

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.brand.R as BrandR
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.backdrop
import com.repforge.core.designsystem.theme.hasWallpaperColors
import com.repforge.core.designsystem.theme.numberStyle
import com.repforge.core.designsystem.theme.paletteFor
import com.repforge.core.model.AppIcon
import com.repforge.core.model.BackgroundChoice
import com.repforge.core.model.ColorChoice
import com.repforge.core.model.Settings
import com.repforge.core.model.ThemeChoice
import com.repforge.core.model.TypeWidth

/** Every choice applies at once, so the screen itself is the preview. */
@Composable
fun LookScreen(settings: Settings?, viewModel: LookViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    if (settings == null) return
    val look = settings.look
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
    ) {
        ScreenHeader(
            title = stringResource(R.string.settings_look),
            backLabel = stringResource(R.string.settings_back),
            onBack = onBack,
        )
        SectionTitle(stringResource(R.string.settings_mode))
        ChoiceRow(
            options = ThemeChoice.entries,
            selected = settings.theme,
            onSelect = viewModel::setTheme,
            label = { it.label() },
        )
        SectionTitle(stringResource(R.string.settings_colors), help = stringResource(R.string.settings_colors_help))
        Choices(
            options = ColorChoice.entries.filter { it != ColorChoice.Wallpaper || hasWallpaperColors },
            selected = look.colors,
            columns = 3,
            name = { it.label() },
            onSelect = { colors -> viewModel.change { it.copy(colors = colors) } },
        ) { Swatches(it) }
        SectionTitle(stringResource(R.string.settings_background))
        Choices(
            options = BackgroundChoice.entries,
            selected = look.background,
            columns = 3,
            name = { it.label() },
            onSelect = { background -> viewModel.change { it.copy(background = background) } },
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .backdrop(it),
            )
        }
        SectionTitle(stringResource(R.string.settings_type))
        Choices(
            options = TypeWidth.entries,
            selected = look.typeWidth,
            columns = 3,
            name = { it.label() },
            onSelect = { width -> viewModel.change { it.copy(typeWidth = width) } },
        ) {
            Text(
                text = stringResource(R.string.settings_type_sample),
                modifier = Modifier.align(Alignment.Center),
                style = numberStyle(34.sp, it),
                maxLines = 1,
                softWrap = false,
            )
        }
        SectionTitle(stringResource(R.string.settings_icon), help = stringResource(R.string.settings_icon_help))
        Choices(
            options = AppIcon.entries,
            selected = look.icon,
            columns = 4,
            name = { it.label() },
            onSelect = { icon -> viewModel.change { it.copy(icon = icon) } },
        ) { IconPreview(it) }
        Spacer(Modifier.height(24.dp))
    }
}

/** Tiles in rows of [columns] of which one is chosen; the chosen one has a ring and tighter corners. */
@Composable
private fun <T> Choices(
    options: List<T>,
    selected: T,
    columns: Int,
    name: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    preview: @Composable BoxScope.(T) -> Unit,
) {
    Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    ChoiceTile(
                        name = name(option),
                        isSelected = option == selected,
                        onSelect = { onSelect(option) },
                        modifier = Modifier.weight(1f),
                    ) { preview(option) }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ChoiceTile(
    name: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onSelect,
        modifier = modifier.semantics { role = Role.RadioButton },
        shape = RoundedCornerShape(if (isSelected) 16.dp else 26.dp),
        color = scheme.surfaceBright,
        contentColor = scheme.onSurface,
        border = if (isSelected) BorderStroke(3.dp, scheme.primary) else null,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                content = preview,
            )
            Text(
                text = name,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp, end = 6.dp, bottom = 10.dp),
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 9.sp,
                    maxFontSize = MaterialTheme.typography.labelMedium.fontSize,
                    stepSize = 1.sp,
                ),
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun BoxScope.Swatches(choice: ColorChoice) {
    val context = LocalContext.current
    val isDark = LocalContentColor.current.luminance() > MIDDLE_LUMINANCE
    val palette = remember(choice, isDark, context) { paletteFor(choice, isDark, context) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surface),
    )
    Row(modifier = Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
        listOf(palette.hero, palette.accent, palette.second).forEach { Swatch(it) }
    }
}

private const val MIDDLE_LUMINANCE = 0.5f

@Composable
private fun Swatch(color: Color) {
    Box(
        Modifier
            .size(34.dp)
            .background(color, CircleShape),
    )
}

@Composable
private fun BoxScope.IconPreview(icon: AppIcon) {
    val (ground, mark) = icon.resources()
    // The launcher shows the middle two thirds of these drawings, and so does this.
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colorResource(ground)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(mark),
            contentDescription = null,
            modifier = Modifier.requiredSize(72.dp),
        )
    }
}

private data class IconResources(@param:ColorRes val ground: Int, @param:DrawableRes val mark: Int)

private fun AppIcon.resources() = when (this) {
    AppIcon.Forest -> IconResources(BrandR.color.repforge_forest, BrandR.drawable.ic_repforge_mark)
    AppIcon.Lime -> IconResources(BrandR.color.repforge_icon_lime, BrandR.drawable.ic_repforge_mark_lime)
    AppIcon.Orange -> IconResources(BrandR.color.repforge_icon_orange, BrandR.drawable.ic_repforge_mark_orange)
    AppIcon.Black -> IconResources(BrandR.color.repforge_icon_black, BrandR.drawable.ic_repforge_mark_black)
}
