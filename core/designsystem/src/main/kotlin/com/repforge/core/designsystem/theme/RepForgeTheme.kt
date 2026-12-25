package com.repforge.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.repforge.core.model.Look
import com.repforge.core.model.TypeWidth

private val RepForgeMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val LocalTypeWidth = staticCompositionLocalOf { TypeWidth.Normal }

@Composable
fun RepForgeTheme(darkTheme: Boolean = isSystemInDarkTheme(), look: Look = Look(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val palette = remember(look.colors, darkTheme, context) { paletteFor(look.colors, darkTheme, context) }
    CompositionLocalProvider(
        LocalRepForgeColors provides remember(palette, darkTheme) { blockColors(palette, darkTheme) },
        LocalTypeWidth provides look.typeWidth,
    ) {
        MaterialExpressiveTheme(
            colorScheme = remember(palette, darkTheme) { schemeFor(palette, darkTheme) },
            motionScheme = MotionScheme.expressive(),
            typography = remember(look.typeWidth) { typographyFor(look.typeWidth) },
            shapes = RepForgeMaterialShapes,
            content = content,
        )
    }
}

object RepForgeTheme {
    val colors: RepForgeColors
        @Composable get() = LocalRepForgeColors.current

    /** For the watch, whose own Material theme is built from these two. */
    val scheme: ColorScheme
        @Composable get() = MaterialTheme.colorScheme

    val typography: Typography
        @Composable get() = MaterialTheme.typography

    val typeWidth: TypeWidth
        @Composable get() = LocalTypeWidth.current
}
