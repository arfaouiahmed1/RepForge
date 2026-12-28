package com.repforge.feature.settings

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
import com.repforge.core.designsystem.component.Stepper
import com.repforge.core.designsystem.component.SwitchRow
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.equipment.trainingGoalName
import com.repforge.core.equipment.trainingGoalSummary
import com.repforge.core.equipment.unitName
import com.repforge.core.model.Goal
import com.repforge.core.model.Settings
import com.repforge.core.model.format

private const val LIFTING_ROWS = 5
private const val MIN_DAYS_PER_WEEK = 1
private const val MAX_DAYS_PER_WEEK = 7

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState?,
    viewModel: SettingsViewModel,
    appVersion: String,
    onBack: () -> Unit,
    onOpenGym: () -> Unit,
    onOpenLook: () -> Unit,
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
            SectionTitle(stringResource(R.string.settings_rest))
            Rest(state.settings, viewModel)
            SectionTitle(stringResource(R.string.settings_look))
            SegmentedColumn {
                SegmentedRow(
                    index = 0,
                    count = 1,
                    title = stringResource(R.string.settings_look_open),
                    supporting = state.settings.look.colors.label(),
                    onClick = onOpenLook,
                    trailing = { Icon(RepForgeIcons.Next, contentDescription = null) },
                )
            }
            SectionTitle(stringResource(R.string.settings_training))
            Training(state.settings, viewModel)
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
    }
}

@Composable
private fun Training(settings: Settings, viewModel: SettingsViewModel) {
    SegmentedColumn {
        SegmentedRow(
            index = 0,
            count = 2,
            title = stringResource(R.string.settings_goal),
            supporting = trainingGoalSummary(settings.goal),
            below = {
                ChoiceRow(
                    options = Goal.entries,
                    selected = settings.goal,
                    onSelect = { goal -> viewModel.update { it.copy(goal = goal) } },
                    label = { trainingGoalName(it) },
                )
            },
        )
        SegmentedRow(
            index = 1,
            count = 2,
            title = stringResource(R.string.settings_days_per_week),
            supporting = stringResource(R.string.settings_days_per_week_hint),
            trailing = {
                Stepper(
                    value = settings.daysPerWeek.toString(),
                    lessLabel = stringResource(R.string.settings_fewer_days),
                    moreLabel = stringResource(R.string.settings_more_days),
                    onLess = {
                        viewModel.update {
                            it.copy(daysPerWeek = (it.daysPerWeek - 1).coerceAtLeast(MIN_DAYS_PER_WEEK))
                        }
                    },
                    onMore = {
                        viewModel.update {
                            it.copy(daysPerWeek = (it.daysPerWeek + 1).coerceAtMost(MAX_DAYS_PER_WEEK))
                        }
                    },
                    canLess = settings.daysPerWeek > MIN_DAYS_PER_WEEK,
                    canMore = settings.daysPerWeek < MAX_DAYS_PER_WEEK,
                )
            },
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

@Composable
private fun SettingsMessage.text(): String = when (this) {
    SettingsMessage.Saved -> stringResource(R.string.settings_saved)

    SettingsMessage.SaveFailed -> stringResource(R.string.settings_save_failed)

    is SettingsMessage.Restored -> pluralStringResource(R.plurals.settings_restored, workouts, workouts)

    SettingsMessage.NotABackup -> stringResource(R.string.settings_not_a_backup)

    SettingsMessage.BackupTooNew -> stringResource(R.string.settings_backup_too_new)

    is SettingsMessage.CsvImported -> if (skippedRows == 0) {
        pluralStringResource(R.plurals.settings_csv_imported, workouts, workouts)
    } else {
        pluralStringResource(R.plurals.settings_csv_imported_skipped, workouts, workouts, skippedRows)
    }

    SettingsMessage.NotACsv -> stringResource(R.string.settings_not_a_csv)
}
