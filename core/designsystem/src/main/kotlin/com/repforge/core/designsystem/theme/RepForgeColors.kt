package com.repforge.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Raw colours. The only file where hex values are allowed. */
internal object Palette {
    val Night = Color(0xFF06281D)
    val Forest = Color(0xFF0B4A36)
    val Lime = Color(0xFFD3F75C)
    val Coral = Color(0xFFFF835F)
    val Sky = Color(0xFFA8D5FF)

    val Mint = Color(0xFFDFEDE4)
    val MintLow = Color(0xFFEAF4ED)
    val MintHigh = Color(0xFFCBDFD2)
    val MintHighest = Color(0xFFBCD4C5)
    val MintOutline = Color(0xFF547265)

    val Pine = Color(0xFF0C1B15)
    val PineLowest = Color(0xFF07120E)
    val PineLow = Color(0xFF12241C)
    val PineCard = Color(0xFF1A2E25)
    val PineHigh = Color(0xFF284236)
    val PineHighest = Color(0xFF345245)
    val PineOutline = Color(0xFF86A394)
    val Frost = Color(0xFFE2F2E8)

    val Red = Color(0xFFA3220A)
    val RedContainer = Color(0xFFFFDAD2)
    val RedLight = Color(0xFFFFB4A3)
    val RedDark = Color(0xFF5C1000)
}

/**
 * Colours Material has no role for. Blocks look the same in light and dark; text on them is always
 * [onBlock], except on the lift and rest screens, which have their own ink.
 */
@Immutable
data class RepForgeColors(
    val lime: Color = Palette.Lime,
    val coral: Color = Palette.Coral,
    val sky: Color = Palette.Sky,
    val forest: Color = Palette.Forest,
    val onForest: Color = Color.White,
    val onBlock: Color = Palette.Night,
    val lift: Color = Color(0xFFFF5A1F),
    val liftControl: Color = Color(0xFFE04D18),
    val onLift: Color = Color(0xFF1E0700),
    val liftAccent: Color = Color(0xFFFF9B73),
    val rest: Color = Color(0xFFCFE6FF),
    val restFill: Color = Color(0xFF58ABFF),
    val restControl: Color = Color(0xFFB9DAFF),
    val onRest: Color = Color(0xFF001B3A),
    val protein: Color = Color(0xFFF0512A),
    val carbs: Color = Color(0xFF2D7DD2),
    val fat: Color = Color(0xFF5C8F00),
    val iron: Color,
    val ironHigh: Color,
    val ironLow: Color,
)

internal val LightExtras = RepForgeColors(
    iron = Color(0xFF2B3037),
    ironHigh = Color(0xFF454C55),
    ironLow = Color(0xFF1A1E23),
)

internal val DarkExtras = RepForgeColors(
    iron = Color(0xFF4C5761),
    ironHigh = Color(0xFF687580),
    ironLow = Color(0xFF37404A),
)

internal val LocalRepForgeColors = staticCompositionLocalOf { LightExtras }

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
    val DiscWhite = Color.White
    val DiscGrey = Color(0xFF9AA2AA)
}

internal fun lightScheme(): ColorScheme = lightColorScheme(
    primary = Palette.Night,
    onPrimary = Color.White,
    primaryContainer = Palette.Forest,
    onPrimaryContainer = Palette.Lime,
    inversePrimary = Palette.Lime,
    secondary = Palette.Forest,
    onSecondary = Color.White,
    secondaryContainer = Palette.MintHigh,
    onSecondaryContainer = Palette.Night,
    tertiary = Palette.Red,
    onTertiary = Color.White,
    tertiaryContainer = Palette.Coral,
    onTertiaryContainer = Palette.Night,
    error = Palette.Red,
    onError = Color.White,
    errorContainer = Palette.RedContainer,
    onErrorContainer = Palette.RedDark,
    background = Palette.Mint,
    onBackground = Palette.Night,
    surface = Palette.Mint,
    onSurface = Palette.Night,
    surfaceVariant = Palette.MintHigh,
    onSurfaceVariant = Palette.Forest,
    surfaceTint = Palette.Forest,
    surfaceBright = Color.White,
    surfaceDim = Palette.MintHigh,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Palette.MintLow,
    surfaceContainer = Palette.Mint,
    surfaceContainerHigh = Palette.MintHigh,
    surfaceContainerHighest = Palette.MintHighest,
    inverseSurface = Palette.Night,
    inverseOnSurface = Palette.Frost,
    outline = Palette.MintOutline,
    outlineVariant = Palette.MintHighest,
    scrim = Color.Black,
)

internal fun darkScheme(): ColorScheme = darkColorScheme(
    primary = Palette.Lime,
    onPrimary = Palette.Night,
    primaryContainer = Palette.Forest,
    onPrimaryContainer = Palette.Lime,
    inversePrimary = Palette.Forest,
    secondary = Palette.MintHigh,
    onSecondary = Palette.Night,
    secondaryContainer = Palette.PineHigh,
    onSecondaryContainer = Palette.Frost,
    tertiary = Palette.Coral,
    onTertiary = Palette.Night,
    tertiaryContainer = Palette.Coral,
    onTertiaryContainer = Palette.Night,
    error = Palette.RedLight,
    onError = Palette.RedDark,
    errorContainer = Palette.Red,
    onErrorContainer = Palette.RedContainer,
    background = Palette.Pine,
    onBackground = Palette.Frost,
    surface = Palette.Pine,
    onSurface = Palette.Frost,
    surfaceVariant = Palette.PineHigh,
    onSurfaceVariant = Palette.MintHigh,
    surfaceTint = Palette.Lime,
    surfaceBright = Palette.PineCard,
    surfaceDim = Palette.Pine,
    surfaceContainerLowest = Palette.PineLowest,
    surfaceContainerLow = Palette.PineLow,
    surfaceContainer = Palette.Pine,
    surfaceContainerHigh = Palette.PineHigh,
    surfaceContainerHighest = Palette.PineHighest,
    inverseSurface = Palette.Frost,
    inverseOnSurface = Palette.Night,
    outline = Palette.PineOutline,
    outlineVariant = Palette.PineHigh,
    scrim = Color.Black,
)
