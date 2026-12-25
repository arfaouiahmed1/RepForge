package com.repforge.app

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.ThemeChoice

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as RepForgeApplication
        setContent {
            val settings by remember { app.repositories.settings.settings }.collectAsStateWithLifecycle(null)
            val darkTheme = when (settings?.theme) {
                ThemeChoice.Light -> false
                ThemeChoice.Dark -> true
                ThemeChoice.System, null -> isSystemInDarkTheme()
            }
            DisposableEffect(darkTheme) {
                showBehindSystemBars(darkTheme)
                onDispose {}
            }
            RepForgeTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // Nothing to show until the settings say whether this is a first start.
                    settings?.let { RepForgeNavigation(app.repositories, app.feedback, isOnboarded = it.onboarded) }
                }
            }
        }
    }

    /** The app paints the full height itself, so the system must not tint its bars. */
    private fun showBehindSystemBars(darkTheme: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
    }
}
