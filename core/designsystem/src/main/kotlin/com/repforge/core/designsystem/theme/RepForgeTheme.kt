package com.repforge.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val RepForgeMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun RepForgeTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalRepForgeColors provides if (darkTheme) DarkExtras else LightExtras) {
        MaterialExpressiveTheme(
            colorScheme = if (darkTheme) darkScheme() else lightScheme(),
            motionScheme = MotionScheme.expressive(),
            typography = RepForgeTypography,
            shapes = RepForgeMaterialShapes,
            content = content,
        )
    }
}

object RepForgeTheme {
    val colors: RepForgeColors
        @Composable get() = LocalRepForgeColors.current
}
