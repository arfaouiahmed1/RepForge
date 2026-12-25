package com.repforge.core.designsystem.component

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat

private const val MIDDLE_LUMINANCE = 0.5f

/**
 * Keeps the system bar icons readable on a screen whose colours ignore the theme. Null follows the
 * theme. Call it once per navigation entry, outside any animation between contents.
 */
@Composable
fun SystemBarIcons(darkStatus: Boolean? = null, darkNavigation: Boolean? = darkStatus) {
    val window = LocalActivity.current?.window ?: return
    val themed = MaterialTheme.colorScheme.background.luminance() > MIDDLE_LUMINANCE
    DisposableEffect(window, themed, darkStatus, darkNavigation) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = darkStatus ?: themed
        controller.isAppearanceLightNavigationBars = darkNavigation ?: themed
        onDispose {
            controller.isAppearanceLightStatusBars = themed
            controller.isAppearanceLightNavigationBars = themed
        }
    }
}
