package com.repforge.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.repforge.core.model.AppIcon
import com.repforge.core.model.BackgroundChoice
import com.repforge.core.model.ColorChoice
import com.repforge.core.model.ThemeChoice
import com.repforge.core.model.TypeWidth

@Composable
internal fun ThemeChoice.label(): String = stringResource(
    when (this) {
        ThemeChoice.System -> R.string.settings_theme_system
        ThemeChoice.Light -> R.string.settings_theme_light
        ThemeChoice.Dark -> R.string.settings_theme_dark
    },
)

@Composable
internal fun ColorChoice.label(): String = stringResource(
    when (this) {
        ColorChoice.Forge -> R.string.settings_colors_forge
        ColorChoice.Ember -> R.string.settings_colors_ember
        ColorChoice.Cobalt -> R.string.settings_colors_cobalt
        ColorChoice.Plum -> R.string.settings_colors_plum
        ColorChoice.Iron -> R.string.settings_colors_iron
        ColorChoice.Wallpaper -> R.string.settings_colors_wallpaper
    },
)

@Composable
internal fun BackgroundChoice.label(): String = stringResource(
    when (this) {
        BackgroundChoice.Plain -> R.string.settings_background_plain
        BackgroundChoice.Dots -> R.string.settings_background_dots
        BackgroundChoice.Lines -> R.string.settings_background_lines
        BackgroundChoice.Knurl -> R.string.settings_background_knurl
        BackgroundChoice.Plates -> R.string.settings_background_plates
    },
)

@Composable
internal fun TypeWidth.label(): String = stringResource(
    when (this) {
        TypeWidth.Narrow -> R.string.settings_type_narrow
        TypeWidth.Normal -> R.string.settings_type_normal
        TypeWidth.Wide -> R.string.settings_type_wide
    },
)

@Composable
internal fun AppIcon.label(): String = stringResource(
    when (this) {
        AppIcon.Forest -> R.string.settings_icon_forest
        AppIcon.Lime -> R.string.settings_icon_lime
        AppIcon.Orange -> R.string.settings_icon_orange
        AppIcon.Black -> R.string.settings_icon_black
    },
)
