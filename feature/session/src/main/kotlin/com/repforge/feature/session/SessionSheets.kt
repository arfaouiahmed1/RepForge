package com.repforge.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.model.Exercise
import kotlinx.coroutines.launch

/** [content] gets a close function that slides the sheet away before removing it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            content(close)
        }
    }
}

@Composable
internal fun NoteSheet(note: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(note) }
    Sheet(title = stringResource(R.string.note_title), onDismiss = onDismiss) { close ->
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.note_label)) },
            minLines = 3,
        )
        ActionButton(
            text = stringResource(R.string.save_note),
            onClick = {
                onSave(text.trim())
                close()
            },
            height = 64.dp,
        )
    }
}

@Composable
internal fun SwapSheet(options: List<Exercise>, onPick: (Exercise) -> Unit, onDismiss: () -> Unit) {
    Sheet(title = stringResource(R.string.swap_title), onDismiss = onDismiss) { close ->
        SegmentedColumn {
            options.forEachIndexed { index, exercise ->
                SegmentedRow(
                    index = index,
                    count = options.size,
                    title = exercise.name,
                    onClick = {
                        onPick(exercise)
                        close()
                    },
                )
            }
        }
    }
}

@Composable
internal fun FormSheet(exercise: Exercise, onDismiss: () -> Unit) {
    Sheet(title = exercise.name, onDismiss = onDismiss) {
        SegmentedColumn {
            exercise.cues.forEachIndexed { index, cue ->
                SegmentedRow(index = index, count = exercise.cues.size, title = cue)
            }
        }
    }
}
