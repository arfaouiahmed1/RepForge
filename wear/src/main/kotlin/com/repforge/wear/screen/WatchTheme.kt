package com.repforge.wear.screen

import androidx.compose.material3.ColorScheme as PhoneColorScheme
import androidx.compose.material3.MaterialTheme as PhoneTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme
import androidx.wear.compose.material3.Typography
import com.repforge.core.designsystem.theme.RepForgeTheme

/** The phone's dark palette and type in the watch's own Material theme, on black for the OLED screen. */
@Composable
internal fun WatchTheme(content: @Composable () -> Unit) {
    RepForgeTheme(darkTheme = true) {
        val phoneColors = PhoneTheme.colorScheme
        val font = PhoneTheme.typography.bodyLarge.fontFamily
        MaterialTheme(
            colorScheme = remember(phoneColors) { phoneColors.forWatch() },
            typography = remember(font) { if (font == null) Typography() else Typography(defaultFontFamily = font) },
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

private fun PhoneColorScheme.forWatch() = ColorScheme(
    primary = primary,
    primaryDim = primary,
    primaryContainer = primaryContainer,
    onPrimary = onPrimary,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    secondaryDim = secondary,
    secondaryContainer = secondaryContainer,
    onSecondary = onSecondary,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    tertiaryDim = tertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiary = onTertiary,
    onTertiaryContainer = onTertiaryContainer,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainer = surfaceBright,
    surfaceContainerHigh = surfaceContainerHigh,
    onSurface = onSurface,
    onSurfaceVariant = onSurfaceVariant,
    outline = outline,
    outlineVariant = outlineVariant,
    background = Color.Black,
    onBackground = onBackground,
    error = error,
    errorDim = error,
    errorContainer = errorContainer,
    onError = onError,
    onErrorContainer = onErrorContainer,
)
