package com.repforge.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.SwitchRow
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.equipment.unitName
import com.repforge.core.model.Settings
import com.repforge.core.model.ThemeChoice
import com.repforge.core.model.format

private const val LIFTING_ROWS = 6

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState?,
    viewModel: SettingsViewModel,
    appVersion: String,
    onBack: () -> Unit,
    onOpenGym: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    val snackbar = remember { SnackbarHostState() }
    val message = state.message?.text()
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            viewModel.messageShown()
        }
    }
    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 8.dp),
        ) {
            ScreenHeader(
                title = stringResource(R.string.settings_title),
                backLabel = stringResource(R.string.settings_back),
                onBack = onBack,
            )
            SectionTitle(stringResource(R.string.settings_lifting))
            Lifting(state, viewModel, onOpenGym)
            SectionTitle(stringResource(R.string.settings_look))
            ChoiceRow(
                options = ThemeChoice.entries,
                selected = state.settings.theme,
                onSelect = { theme -> viewModel.update { it.copy(theme = theme) } },
                label = { stringResource(it.label) },
            )
            SectionTitle(stringResource(R.string.settings_data))
            YourData(state, viewModel, onDeleted)
            SectionTitle(stringResource(R.string.settings_about))
            About(appVersion)
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding(),
        )
    }
}

@Composable
private fun Lifting(state: SettingsUiState, viewModel: SettingsViewModel, onOpenGym: () -> Unit) {
    val settings = state.settings
    val change: ((Settings) -> Settings) -> Unit = viewModel::update
    SegmentedColumn {
        SegmentedRow(
            index = 0,
            count = LIFTING_ROWS,
            title = stringResource(R.string.settings_gym),
            supporting = stringResource(
                R.string.settings_gym_summary,
                state.gym.bar.format(settings.unit),
                unitName(settings.unit),
                state.gym.plates.size,
            ),
            onClick = onOpenGym,
            trailing = { Icon(RepForgeIcons.Next, contentDescription = null) },
        )
        SwitchRow(
            index = 1,
            count = LIFTING_ROWS,
            title = stringResource(R.string.settings_sounds),
            supporting = stringResource(R.string.settings_sounds_hint),
            checked = settings.metalSounds,
            onCheckedChange = { isOn -> change { it.copy(metalSounds = isOn) } },
        )
        SwitchRow(
            index = 2,
            count = LIFTING_ROWS,
            title = stringResource(R.string.settings_vibration),
            checked = settings.vibration,
            onCheckedChange = { isOn -> change { it.copy(vibration = isOn) } },
        )
        SwitchRow(
            index = 3,
            count = LIFTING_ROWS,
            title = stringResource(R.string.settings_suggest),
            supporting = stringResource(R.string.settings_suggest_hint),
            checked = settings.suggestWeights,
            onCheckedChange = { isOn -> change { it.copy(suggestWeights = isOn) } },
        )
        SwitchRow(
            index = 4,
            count = LIFTING_ROWS,
            title = stringResource(R.string.settings_screen_on),
            checked = settings.keepScreenOn,
            onCheckedChange = { isOn -> change { it.copy(keepScreenOn = isOn) } },
        )
        SegmentedRow(
            index = 5,
            count = LIFTING_ROWS,
            title = stringResource(R.string.settings_hear_rest),
            onClick = viewModel::playRestOver,
            trailing = { Icon(RepForgeIcons.SoundOn, contentDescription = null) },
        )
    }
}

@Composable
private fun About(appVersion: String) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    SegmentedColumn {
        SegmentedRow(
            index = 0,
            count = 1,
            title = stringResource(R.string.settings_version, appVersion),
            supporting = stringResource(R.string.settings_about_hint),
            onClick = { isOpen = true },
            trailing = { Icon(RepForgeIcons.Next, contentDescription = null) },
        )
    }
    if (isOpen) AboutSheet(onDismiss = { isOpen = false })
}

private val ThemeChoice.label: Int
    get() = when (this) {
        ThemeChoice.System -> R.string.settings_theme_system
        ThemeChoice.Light -> R.string.settings_theme_light
        ThemeChoice.Dark -> R.string.settings_theme_dark
    }

@Composable
private fun SettingsMessage.text(): String = when (this) {
    SettingsMessage.Saved -> stringResource(R.string.settings_saved)
    SettingsMessage.SaveFailed -> stringResource(R.string.settings_save_failed)
    is SettingsMessage.Restored -> pluralStringResource(R.plurals.settings_restored, workouts, workouts)
    SettingsMessage.NotABackup -> stringResource(R.string.settings_not_a_backup)
    SettingsMessage.BackupTooNew -> stringResource(R.string.settings_backup_too_new)
}
