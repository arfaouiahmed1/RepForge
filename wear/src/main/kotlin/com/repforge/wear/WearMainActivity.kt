package com.repforge.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import com.repforge.core.sound.AppVisibility
import com.repforge.wear.screen.WatchApp
import com.repforge.wear.screen.WatchTheme

class WearMainActivity : ComponentActivity() {
    private val app get() = application as WatchApplication
    private val viewModel: WatchViewModel by viewModels { WatchViewModel.factory(app.workouts, app.clock) }

    private val notifyPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) showOngoing(this, viewModel.state.value?.training?.workout)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalAmbientModeManager provides rememberAmbientModeManager()) {
                WatchTheme {
                    WatchApp(viewModel, onWorkoutStarted = ::askToNotify)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.isOnScreen = true
        viewModel.sendWaiting()
    }

    override fun onStop() {
        AppVisibility.isOnScreen = false
        super.onStop()
    }

    /** Android shows the question at most twice, so asking at every start does not nag. */
    private fun askToNotify() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) notifyPermission.launch(permission)
    }
}
