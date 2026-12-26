package com.repforge.feature.session

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ForgeTextField
import com.repforge.core.designsystem.component.SearchField
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.equipment.GoalRows
import com.repforge.core.equipment.SetsSheet
import com.repforge.core.equipment.muscleName
import com.repforge.core.model.Exercise
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.WorkoutLift

/** Changes what to aim for, and leaves the plan alone. */
@Composable
internal fun GoalSheet(lift: WorkoutLift, onSave: (reps: IntRange, repsLeft: IntRange) -> Unit, onDismiss: () -> Unit) {
    var fewest by rememberSaveable { mutableIntStateOf(lift.reps.first) }
    var most by rememberSaveable { mutableIntStateOf(lift.reps.last) }
    var fewestLeft by rememberSaveable { mutableIntStateOf(lift.targetRepsLeft.first) }
    var mostLeft by rememberSaveable { mutableIntStateOf(lift.targetRepsLeft.last) }
    Sheet(
        title = stringResource(R.string.session_goal_title),
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(
                text = stringResource(R.string.session_goal_save),
                onClick = {
                    onSave(fewest..most, fewestLeft..mostLeft)
                    close()
                },
                height = 64.dp,
            )
        },
    ) {
        Text(stringResource(R.string.session_goal_hint))
        SegmentedColumn {
            GoalRows(
                reps = fewest..most,
                onReps = {
                    fewest = it.first
                    most = it.last
                },
                repsLeft = fewestLeft..mostLeft,
                onRepsLeft = {
                    fewestLeft = it.first
                    mostLeft = it.last
                },
            )
        }
    }
}

@Composable
internal fun NoteSheet(note: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(note) }
    Sheet(
        title = stringResource(R.string.session_note_title),
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(
                text = stringResource(R.string.session_save_note),
                onClick = {
                    onSave(text.trim())
                    close()
                },
                height = 64.dp,
            )
        },
    ) {
        ForgeTextField(text, { text = it }, label = stringResource(R.string.session_note_label), minLines = 3)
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

/** Leaves the plan: skips the rest of this lift, does more than planned, or ends the workout early. */
@Composable
internal fun MoveOnSheet(
    state: SessionUiState.Load,
    actions: SessionActions,
    onAddLift: () -> Unit,
    onDismiss: () -> Unit,
) {
    Sheet(title = stringResource(R.string.session_move_on), onDismiss = onDismiss) { close ->
        SegmentedColumn {
            val skips = if (state.nextExercise == null) 0 else 1
            val count = skips + 3
            if (state.nextExercise != null) {
                SegmentedRow(
                    index = 0,
                    count = count,
                    title = stringResource(R.string.session_skip_to, state.nextExercise),
                    supporting = stringResource(R.string.session_skip_to_detail),
                    onClick = {
                        actions.nextExercise()
                        close()
                    },
                )
            }
            SegmentedRow(
                index = skips,
                count = count,
                title = stringResource(R.string.session_add_set),
                supporting = stringResource(R.string.session_add_set_detail, state.lift.plannedSets),
                onClick = {
                    actions.addSet(state.lift.id)
                    close()
                },
            )
            SegmentedRow(
                index = skips + 1,
                count = count,
                title = stringResource(R.string.session_add_lift),
                supporting = stringResource(R.string.session_add_lift_detail),
                onClick = onAddLift,
            )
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

/** What was logged for a lift, to correct it or to do one more set. */
@Composable
internal fun LoggedSetsSheet(lift: WorkoutLift, unit: WeightUnit, actions: SessionActions, onDismiss: () -> Unit) {
    SetsSheet(
        lift = lift,
        unit = unit,
        onSave = { actions.correctSet(lift.id, it) },
        onRemove = { actions.removeSet(lift.id, it) },
        onDismiss = onDismiss,
    ) { close ->
        ActionButton(
            text = stringResource(R.string.session_add_set),
            onClick = {
                actions.addSet(lift.id)
                close()
            },
            height = 64.dp,
        )
    }
}

@Composable
internal fun AddLiftSheet(exercises: List<Exercise>, onPick: (Exercise) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = exercises.filter { it.name.contains(query.trim(), ignoreCase = true) }
    Sheet(title = stringResource(R.string.session_add_lift), onDismiss = onDismiss) { close ->
        SearchField(query, onQueryChange = { query = it }, label = stringResource(R.string.session_search_lifts))
        if (shown.isEmpty()) Text(stringResource(R.string.session_no_match))
        SegmentedColumn {
            shown.forEachIndexed { index, exercise ->
                SegmentedRow(
                    index = index,
                    count = shown.size,
                    title = exercise.name,
                    supporting = muscleName(exercise.muscle),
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
