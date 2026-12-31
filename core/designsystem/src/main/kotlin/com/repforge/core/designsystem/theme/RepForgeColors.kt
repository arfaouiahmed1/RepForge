package com.repforge.core.designsystem.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.repforge.core.model.ColorChoice

/**
 * Colours Material has no role for. [accent], [second], [third] and [hero] come from the palette. Lift and
 * rest are the same in every palette, because there the colour itself says what to do.
 */
@Immutable
data class RepForgeColors(
    val accent: Color,
    val second: Color,
    val third: Color,
    val onBlock: Color,
    val hero: Color,
    val iron: Color,
    val ironHigh: Color,
    val ironLow: Color,
    val onHero: Color = Color.White,
    val lift: Color = Color(0xFFFF5A1F),
    val liftControl: Color = Color(0xFFE04D18),
    val onLift: Color = Color(0xFF1E0700),
    val liftAccent: Color = Color(0xFFFF9B73),
    val rest: Color = Color(0xFFCFE6FF),
    val restFill: Color = Color(0xFF58ABFF),
    val restControl: Color = Color(0xFFB9DAFF),
    val restSurface: Color = Color.White,
    val onRest: Color = Color(0xFF001B3A),
    val protein: Color = Color(0xFFF0512A),
    val carbs: Color = Color(0xFF2D7DD2),
    val fat: Color = Color(0xFF5C8F00),
)

/** The colours of a look where no Compose theme is around, as in widgets. */
fun colorsFor(choice: ColorChoice, dark: Boolean, context: Context): RepForgeColors =
    blockColors(paletteFor(choice, dark, context), dark)

internal fun blockColors(palette: Palette, dark: Boolean) = RepForgeColors(
    accent = palette.accent,
    second = palette.second,
    third = palette.third,
    onBlock = palette.onBlock,
    hero = palette.hero,
    iron = if (dark) Color(0xFF4C5761) else Color(0xFF2B3037),
    ironHigh = if (dark) Color(0xFF687580) else Color(0xFF454C55),
    ironLow = if (dark) Color(0xFF37404A) else Color(0xFF1A1E23),
)

internal val LocalRepForgeColors = staticCompositionLocalOf {
    blockColors(presetPalette(ColorChoice.Forge, dark = false), dark = false)
}

/** The metal of bars, handles and guide rods, and the disc colours used in competition. */
object SteelColors {
    val Dark = Color(0xFF5E6A72)
    val Shaft = Color(0xFF7F8B93)
    val Sleeve = Color(0xFFA9B4BB)
    val Shine = Color(0xFFDCE3E7)

    val DiscRed = Color(0xFFD7262B)
    val DiscBlue = Color(0xFF1557B0)
    val DiscYellow = Color(0xFFF5B800)
    val DiscGreen = Color(0xFF1B8143)
    val DiscWhite = Color(0xFFF2F2EE)
    val DiscBlack = Color(0xFF33383E)
    val DiscGrey = Color(0xFF9AA2AA)

    /** Numbers cast on a dark disc and on a light one. */
    val OnDarkDisc = Color.White
    val OnLightDisc = Color(0xFF14181B)
}

private val Red = Color(0xFFA3220A)
private val RedContainer = Color(0xFFFFDAD2)
private val RedLight = Color(0xFFFFB4A3)
private val RedDark = Color(0xFF5C1000)

/** Quieter text and lines are the ink, thinned with this much of the page. */
private const val MUTED = 0.2f
private const val LINE = 0.45f
private const val RAISED = 0.08f

internal fun schemeFor(palette: Palette, dark: Boolean): ColorScheme =
    if (dark) darkScheme(palette) else lightScheme(palette)

private fun lightScheme(palette: Palette) = lightColorScheme(
    primary = palette.ink,
    onPrimary = Color.White,
    primaryContainer = palette.hero,
    onPrimaryContainer = palette.accent,
    inversePrimary = palette.accent,
    secondary = palette.hero,
    onSecondary = Color.White,
    secondaryContainer = palette.high,
    onSecondaryContainer = palette.ink,
    tertiary = Red,
    onTertiary = Color.White,
    tertiaryContainer = palette.second,
    onTertiaryContainer = palette.onBlock,
    error = Red,
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = RedDark,
    background = palette.surface,
    onBackground = palette.ink,
    surface = palette.surface,
    onSurface = palette.ink,
    surfaceVariant = palette.high,
    onSurfaceVariant = lerp(palette.ink, palette.surface, MUTED),
    surfaceTint = palette.hero,
    surfaceBright = palette.card,
    surfaceDim = palette.high,
    surfaceContainerLowest = palette.card,
    surfaceContainerLow = lerp(palette.surface, palette.card, 0.4f),
    surfaceContainer = palette.surface,
    surfaceContainerHigh = palette.high,
    surfaceContainerHighest = lerp(palette.high, palette.ink, RAISED),
    inverseSurface = palette.ink,
    inverseOnSurface = palette.surface,
    outline = lerp(palette.ink, palette.surface, LINE),
    outlineVariant = lerp(palette.high, palette.ink, RAISED),
    scrim = Color.Black,
)

private fun darkScheme(palette: Palette) = darkColorScheme(
    primary = palette.accent,
    onPrimary = palette.onBlock,
    primaryContainer = palette.hero,
    onPrimaryContainer = palette.accent,
    inversePrimary = palette.hero,
    secondary = lerp(palette.ink, palette.surface, MUTED),
    onSecondary = palette.surface,
    secondaryContainer = palette.high,
    onSecondaryContainer = palette.ink,
    tertiary = palette.second,
    onTertiary = palette.onBlock,
    tertiaryContainer = palette.second,
    onTertiaryContainer = palette.onBlock,
    error = RedLight,
    onError = RedDark,
    errorContainer = Red,
    onErrorContainer = RedContainer,
    background = palette.surface,
    onBackground = palette.ink,
    surface = palette.surface,
    onSurface = palette.ink,
    surfaceVariant = palette.high,
    onSurfaceVariant = lerp(palette.ink, palette.surface, MUTED),
    surfaceTint = palette.accent,
    surfaceBright = palette.card,
    surfaceDim = palette.surface,
    surfaceContainerLowest = lerp(palette.surface, Color.Black, 0.4f),
    surfaceContainerLow = lerp(palette.surface, palette.card, 0.5f),
    surfaceContainer = palette.surface,
    surfaceContainerHigh = palette.high,
    surfaceContainerHighest = lerp(palette.high, palette.ink, RAISED),
    inverseSurface = palette.ink,
    inverseOnSurface = palette.surface,
    outline = lerp(palette.ink, palette.surface, LINE),
    outlineVariant = palette.high,
    scrim = Color.Black,
)
