package com.repforge.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.SwitchRow
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.health.healthPermissionRequest
import java.time.LocalDate

private const val BACKUP_TYPE = "application/json"
private const val CSV_TYPE = "text/csv"

/** File managers disagree about the type of a .json file, so the content decides instead. */
private val AnyType = arrayOf("*/*")

@Composable
internal fun YourData(state: SettingsUiState, viewModel: SettingsViewModel, onDeleted: () -> Unit) {
    val resolver = LocalContext.current.applicationContext.contentResolver
    var chosenBackup by rememberSaveable { mutableStateOf<Uri?>(null) }
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    val saveBackup = rememberLauncherForActivityResult(CreateDocument(BACKUP_TYPE)) { uri ->
        if (uri != null) viewModel.export { resolver.openOutputStream(uri, "wt") }
    }
    val saveCsv = rememberLauncherForActivityResult(CreateDocument(CSV_TYPE)) { uri ->
        if (uri != null) viewModel.exportCsv { resolver.openOutputStream(uri, "wt") }
    }
    val openBackup = rememberLauncherForActivityResult(OpenDocument()) { uri -> chosenBackup = uri }
    val openCsv = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) viewModel.importCsv { resolver.openInputStream(uri) }
    }
    val backUp = { saveBackup.launch("repforge-${LocalDate.now()}.json") }
    val healthPermissions = viewModel.healthPermissions
    val askHealth = rememberLauncherForActivityResult(remember { healthPermissionRequest() }) {
        viewModel.healthAnswered(it)
    }
    val rows = if (healthPermissions == null) 5 else 6
    SegmentedColumn {
        if (healthPermissions != null) {
            SwitchRow(
                index = 0,
                count = rows,
                title = stringResource(R.string.settings_health),
                supporting = stringResource(R.string.settings_health_hint),
                checked = state.settings.healthConnect,
                onCheckedChange = { isOn ->
                    viewModel.shareWithHealth(isOn, onAsk = { askHealth.launch(healthPermissions) })
                },
            )
        }
        SegmentedRow(
            index = rows - 5,
            count = rows,
            title = stringResource(R.string.settings_back_up),
            supporting = stringResource(R.string.settings_back_up_hint),
            onClick = backUp,
        )
        SegmentedRow(
            index = rows - 4,
            count = rows,
            title = stringResource(R.string.settings_restore),
            supporting = stringResource(R.string.settings_restore_hint),
            onClick = { openBackup.launch(AnyType) },
        )
        SegmentedRow(
            index = rows - 3,
            count = rows,
            title = stringResource(R.string.settings_csv),
            supporting = stringResource(R.string.settings_csv_hint),
            onClick = { saveCsv.launch("repforge-sets-${LocalDate.now()}.csv") },
        )
        SegmentedRow(
            index = rows - 2,
            count = rows,
            title = stringResource(R.string.settings_import_csv),
            supporting = stringResource(R.string.settings_import_csv_hint),
            onClick = { openCsv.launch(AnyType) },
        )
        SegmentedRow(
            index = rows - 1,
            count = rows,
            title = stringResource(R.string.settings_delete),
            onClick = { isDeleting = true },
            trailing = {
                Icon(RepForgeIcons.Trash, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
        )
    }
    chosenBackup?.let { uri ->
        RestoreDialog(
            onRestore = { viewModel.restore { resolver.openInputStream(uri) } },
            onDismiss = { chosenBackup = null },
        )
    }
    if (isDeleting) {
        DeleteSheet(
            state = state,
            onBackUp = backUp,
            onDelete = { viewModel.deleteEverything(onDeleted) },
            onDismiss = { isDeleting = false },
        )
    }
}

@Composable
private fun RestoreDialog(onRestore: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onRestore()
                    onDismiss()
                },
            ) { Text(stringResource(R.string.settings_restore_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) } },
        title = { Text(stringResource(R.string.settings_restore_title)) },
        text = { Text(stringResource(R.string.settings_restore_text)) },
    )
}

@Composable
private fun DeleteSheet(state: SettingsUiState, onBackUp: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    Sheet(title = stringResource(R.string.settings_delete_title), onDismiss = onDismiss) { close ->
        Text(
            pluralStringResource(R.plurals.settings_delete_text, state.finishedWorkouts, state.finishedWorkouts),
        )
        ActionButton(text = stringResource(R.string.settings_back_up_first), onClick = onBackUp, height = 64.dp)
        ActionButton(
            text = stringResource(R.string.settings_delete),
            onClick = onDelete,
            height = 64.dp,
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
            enabled = !state.isBusy,
        )
        ActionButton(
            text = stringResource(R.string.settings_keep),
            onClick = close,
            height = 64.dp,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
internal fun AboutSheet(onDismiss: () -> Unit) {
    Sheet(title = stringResource(R.string.settings_about), onDismiss = onDismiss) {
        Text(stringResource(R.string.settings_about_code))
        Text(stringResource(R.string.settings_about_libraries))
        Text(stringResource(R.string.settings_about_font))
        Text(stringResource(R.string.settings_about_usda))
        Text(stringResource(R.string.settings_about_off))
    }
}
