package com.repforge.feature.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.SwitchRow
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.model.Settings
import com.repforge.core.sound.DeviceRestAlert

@Composable
internal fun Rest(settings: Settings, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(RequestPermission()) {}
    // Changes in the system settings, so it is read again on the way back.
    var isExact by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        isExact = DeviceRestAlert.canBeExact(context)
        onPauseOrDispose {}
    }
    val asksForExact = settings.restNotification && !isExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val count = if (asksForExact) 3 else 2
    SegmentedColumn {
        SegmentedRow(
            index = 0,
            count = count,
            title = stringResource(R.string.settings_hear_rest),
            onClick = viewModel::playRestOver,
            trailing = { Icon(RepForgeIcons.SoundOn, contentDescription = null) },
        )
        SwitchRow(
            index = 1,
            count = count,
            title = stringResource(R.string.settings_countdown),
            supporting = stringResource(R.string.settings_countdown_hint),
            checked = settings.restNotification,
            onCheckedChange = { isOn ->
                viewModel.update { it.copy(restNotification = isOn) }
                if (isOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )
        if (asksForExact) {
            SegmentedRow(
                index = 2,
                count = count,
                title = stringResource(R.string.settings_exact),
                supporting = stringResource(R.string.settings_exact_hint),
                onClick = {
                    val app = "package:${context.packageName}".toUri()
                    context.startActivity(Intent(ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app))
                },
                trailing = { Icon(RepForgeIcons.Next, contentDescription = null) },
            )
        }
    }
}
