package com.repforge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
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
            RepForgeTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // Nothing to show until the settings say whether this is a first start.
                    settings?.let { RepForgeNavigation(app.repositories, app.feedback, isOnboarded = it.onboarded) }
                }
            }
        }
    }
}
