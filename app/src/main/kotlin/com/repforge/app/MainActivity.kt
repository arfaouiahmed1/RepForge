package com.repforge.app

import android.content.Intent
import android.graphics.Color as GraphicsColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.repforge.core.designsystem.component.backdrop
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.Look
import com.repforge.core.model.ThemeChoice
import com.repforge.core.sound.AppVisibility
import com.repforge.feature.widget.TodayWidget

class MainActivity : ComponentActivity() {
    /** Set by the widget and the shortcut until the workout is open. */
    private var startsWorkout by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // After a rotation the same intent comes again, and must not start anything twice.
        if (savedInstanceState == null) readStartRequest(intent)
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
            val look = settings?.look ?: Look()
            RepForgeTheme(darkTheme = darkTheme, look = look) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .backdrop(look.background),
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    // Nothing to show until the settings say whether this is a first start.
                    settings?.let {
                        RepForgeNavigation(
                            app = app,
                            isOnboarded = it.onboarded,
                            startsWorkout = startsWorkout && it.onboarded,
                            onWorkoutStarted = { startsWorkout = false },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readStartRequest(intent)
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.isOnScreen = true
    }

    override fun onStop() {
        AppVisibility.isOnScreen = false
        super.onStop()
        // Not after a rotation, when the app is back at once.
        if (!isChangingConfigurations) (application as RepForgeApplication).applyIcon()
    }

    private fun readStartRequest(intent: Intent) {
        if (intent.action == TodayWidget.ACTION_START_WORKOUT) startsWorkout = true
    }

    /** The app paints the full height itself, so the system must not tint its bars. */
    private fun showBehindSystemBars(darkTheme: Boolean) {
        val style = SystemBarStyle.auto(GraphicsColor.TRANSPARENT, GraphicsColor.TRANSPARENT) { darkTheme }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
    }
}
