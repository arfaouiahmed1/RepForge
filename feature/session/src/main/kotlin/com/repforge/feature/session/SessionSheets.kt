package com.repforge.feature.session

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.model.Exercise

@Composable
internal fun NoteSheet(note: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(note) }
    Sheet(title = stringResource(R.string.session_note_title), onDismiss = onDismiss) { close ->
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.session_note_label)) },
            minLines = 3,
        )
        ActionButton(
            text = stringResource(R.string.session_save_note),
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
    Sheet(title = stringResource(R.string.session_swap_title), onDismiss = onDismiss) { close ->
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

/** Skips the rest of this lift, or ends the workout before the plan does. */
@Composable
internal fun MoveOnSheet(nextExercise: String?, actions: SessionActions, onDismiss: () -> Unit) {
    Sheet(title = stringResource(R.string.session_move_on), onDismiss = onDismiss) { close ->
        SegmentedColumn {
            val count = if (nextExercise == null) 1 else 2
            if (nextExercise != null) {
                SegmentedRow(
                    index = 0,
                    count = count,
                    title = stringResource(R.string.session_skip_to, nextExercise),
                    supporting = stringResource(R.string.session_skip_to_detail),
                    onClick = {
                        actions.nextExercise()
                        close()
                    },
                )
            }
            SegmentedRow(
                index = count - 1,
                count = count,
                title = stringResource(R.string.session_finish_workout),
                supporting = stringResource(R.string.session_finish_workout_detail),
                onClick = {
                    onDismiss()
                    actions.reviewWorkout()
                },
            )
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
