package com.repforge.core.designsystem.theme

import android.content.Context
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.repforge.core.model.ColorChoice

/**
 * The nine colours a palette is made of; every Material role is mixed from them. [accent], [second] and
 * [third] fill blocks and carry [onBlock]; [hero] is the dark block and carries white or the accent.
 */
@Immutable
data class Palette(
    val surface: Color,
    val ink: Color,
    val card: Color,
    val high: Color,
    val hero: Color,
    val accent: Color,
    val second: Color,
    val third: Color,
    val onBlock: Color,
)

/** Whether [ColorChoice.Wallpaper] has colours to offer on this phone. */
@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
val hasWallpaperColors: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** The palette for [choice]. Without wallpaper colours that choice falls back to Forge. */
fun paletteFor(choice: ColorChoice, dark: Boolean, context: Context): Palette = when {
    choice != ColorChoice.Wallpaper -> presetPalette(choice, dark)
    hasWallpaperColors -> wallpaperPalette(dark, context)
    else -> presetPalette(ColorChoice.Forge, dark)
}

internal fun presetPalette(choice: ColorChoice, dark: Boolean): Palette = when (choice) {
    ColorChoice.Forge, ColorChoice.Wallpaper -> if (dark) ForgeDark else ForgeLight
    ColorChoice.Ember -> if (dark) EmberDark else EmberLight
    ColorChoice.Cobalt -> if (dark) CobaltDark else CobaltLight
    ColorChoice.Plum -> if (dark) PlumDark else PlumLight
    ColorChoice.Iron -> if (dark) IronDark else IronLight
}

/** The fixed roles keep the same tones in light and dark, as the blocks of the presets do. */
@RequiresApi(Build.VERSION_CODES.S)
private fun wallpaperPalette(dark: Boolean, context: Context): Palette {
    val scheme: ColorScheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    return Palette(
        surface = scheme.surfaceContainer,
        ink = scheme.onSurface,
        card = if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest,
        high = if (dark) scheme.surfaceBright else scheme.surfaceDim,
        hero = scheme.onPrimaryFixedVariant,
        accent = scheme.primaryFixedDim,
        second = scheme.tertiaryFixedDim,
        third = scheme.secondaryFixedDim,
        onBlock = scheme.onPrimaryFixed,
    )
}

private val ForgeLight = Palette(
    surface = Color(0xFFDFEDE4),
    ink = Color(0xFF06281D),
    card = Color.White,
    high = Color(0xFFCBDFD2),
    hero = Color(0xFF0B4A36),
    accent = Color(0xFFD3F75C),
    second = Color(0xFFFF835F),
    third = Color(0xFFA8D5FF),
    onBlock = Color(0xFF06281D),
)

private val ForgeDark = ForgeLight.copy(
    surface = Color(0xFF0C1B15),
    ink = Color(0xFFE2F2E8),
    card = Color(0xFF1A2E25),
    high = Color(0xFF284236),
    hero = Color(0xFF0F5640),
)

private val EmberLight = Palette(
    surface = Color(0xFFFBE6D8),
    ink = Color(0xFF331006),
    card = Color.White,
    high = Color(0xFFF2CBB4),
    hero = Color(0xFF6A1E0C),
    accent = Color(0xFFFFB627),
    second = Color(0xFFFF7A52),
    third = Color(0xFFF6B7D2),
    onBlock = Color(0xFF331006),
)

private val EmberDark = EmberLight.copy(
    surface = Color(0xFF1F0F0A),
    ink = Color(0xFFFFE9DE),
    card = Color(0xFF341B13),
    high = Color(0xFF54301F),
    hero = Color(0xFF7E2812),
)

private val CobaltLight = Palette(
    surface = Color(0xFFE1E7FA),
    ink = Color(0xFF0B1740),
    card = Color.White,
    high = Color(0xFFC4CFF3),
    hero = Color(0xFF1B34A0),
    accent = Color(0xFFFFE14D),
    second = Color(0xFFFF9270),
    third = Color(0xFF8FE3E8),
    onBlock = Color(0xFF0B1740),
)

private val CobaltDark = CobaltLight.copy(
    surface = Color(0xFF0C1226),
    ink = Color(0xFFE4E9FF),
    card = Color(0xFF19213E),
    high = Color(0xFF2C3866),
    hero = Color(0xFF2944BE),
)

private val PlumLight = Palette(
    surface = Color(0xFFF4E3EE),
    ink = Color(0xFF33092A),
    card = Color.White,
    high = Color(0xFFE5C3D9),
    hero = Color(0xFF6C1757),
    accent = Color(0xFFFF9FCB),
    second = Color(0xFFFFC15A),
    third = Color(0xFFB9C4FF),
    onBlock = Color(0xFF33092A),
)

private val PlumDark = PlumLight.copy(
    surface = Color(0xFF1D0C18),
    ink = Color(0xFFFBE6F4),
    card = Color(0xFF331A2C),
    high = Color(0xFF532E48),
    hero = Color(0xFF832069),
)

private val IronLight = Palette(
    surface = Color(0xFFE6E7E8),
    ink = Color(0xFF17191B),
    card = Color.White,
    high = Color(0xFFCDD0D3),
    hero = Color(0xFF23272A),
    accent = Color(0xFFFF6A33),
    second = Color(0xFFF5B800),
    third = Color(0xFFB8C4CE),
    onBlock = Color(0xFF1E0700),
)

private val IronDark = IronLight.copy(
    surface = Color(0xFF101214),
    ink = Color(0xFFECEEF0),
    card = Color(0xFF202427),
    high = Color(0xFF353B40),
    hero = Color(0xFF2A2F33),
)
