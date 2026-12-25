package com.repforge.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.repforge.core.designsystem.token.FitnessVisualTokens
import com.repforge.core.designsystem.token.RepForgeTypography

/**
 * Wires [FitnessVisualTokens] into MaterialExpressiveTheme: every md.sys color role for light and
 * dark, the type scale and the corner scale. Material components move with the expressive motion
 * scheme, and RepForge's own animations read their specs from that scheme too.
 *
 * Dynamic color (Android 12+) is off by default: RepForge leads with its ember, forge and paper
 * palette.
 */
@Composable
fun RepForgeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> FitnessVisualTokens.fitnessDarkColorScheme()

        else -> FitnessVisualTokens.fitnessLightColorScheme()
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = RepForgeTypography,
        shapes = FitnessVisualTokens.materialShapes,
        content = content,
    )
}
