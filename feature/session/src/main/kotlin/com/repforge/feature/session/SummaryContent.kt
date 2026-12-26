package com.repforge.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.unitName
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.format
import com.repforge.core.training.setsDone

@Composable
internal fun SummaryContent(state: SessionUiState.Summary, actions: SessionActions) {
    var note by rememberSaveable { mutableStateOf("") }
    var condition by rememberSaveable { mutableStateOf<WorkoutCondition?>(null) }
    var asksToDiscard by rememberSaveable { mutableStateOf(false) }
    var isAddingLift by rememberSaveable { mutableStateOf(false) }
    var openLiftId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Totals(state)
            Column(modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 14.dp)) {
                SegmentedColumn {
                    state.lifts.forEachIndexed { index, lift ->
                        SegmentedRow(
                            index = index,
                            count = state.lifts.size,
                            title = lift.exercise.name,
                            supporting = lift.sets
                                .map { PastSet(it.weight, it.reps) }
                                .distinct()
                                .map { it.text(state.unit) }
                                .joinToString(),
                            onClick = { openLiftId = lift.id },
                            trailing = {
                                val done = lift.setsDone
                                Text(
                                    text = pluralStringResource(R.plurals.session_sets, done, done),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            },
                        )
                    }
                }
                TextAction(stringResource(R.string.session_add_lift), onClick = { isAddingLift = true })
                SectionTitle(
                    text = stringResource(R.string.session_how_did_it_go),
                    help = stringResource(R.string.session_condition_help),
                )
                ChoiceRow(
                    options = listOf(null) + WorkoutCondition.entries,
                    selected = condition,
                    onSelect = { condition = it },
                    label = { conditionName(it) },
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.session_workout_note)) },
                    minLines = 2,
                )
                if (state.canContinue) {
                    TextButton(
                        onClick = actions::continueWorkout,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) { Text(stringResource(R.string.session_back_to_workout)) }
                }
                TextButton(
                    onClick = { asksToDiscard = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text(stringResource(R.string.session_discard_workout)) }
            }
        }
        ActionButton(
            text = stringResource(R.string.session_save_workout),
            onClick = { actions.saveWorkout(note.trim(), condition) },
            modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp),
            enabled = state.setCount > 0,
        )
    }
    if (asksToDiscard) {
        DiscardDialog(
            setCount = state.lifts.sumOf { it.sets.size },
            onDiscard = actions::discardWorkout,
            onDismiss = { asksToDiscard = false },
        )
    }
    if (isAddingLift) AddLiftSheet(state.exercises, actions::addLift, onDismiss = { isAddingLift = false })
    state.lifts.find { it.id == openLiftId }?.let { lift ->
        LoggedSetsSheet(lift, state.unit, actions, onDismiss = { openLiftId = null })
    }
}

@Composable
private fun conditionName(condition: WorkoutCondition?): String = stringResource(
    when (condition) {
        null -> R.string.session_condition_normal
        WorkoutCondition.Deload -> R.string.session_condition_deload
        WorkoutCondition.Illness -> R.string.session_condition_illness
    },
)

@Composable
private fun Totals(state: SessionUiState.Summary) {
    val colors = RepForgeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.second, RoundedCornerShape(bottomStart = 52.dp, bottomEnd = 52.dp))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 22.dp, top = 20.dp, end = 22.dp, bottom = 26.dp),
    ) {
        val minutes = state.duration.toMinutes().toInt()
        Text(
            text = stringResource(
                R.string.session_workout_in_minutes,
                state.workoutName,
                pluralStringResource(R.plurals.session_minutes, minutes, minutes),
            ),
            color = colors.onBlock,
            style = MaterialTheme.typography.titleLarge,
        )
        BigNumber(
            text = state.tonnage.format(state.unit),
            maxSize = 96.sp,
            modifier = Modifier.padding(top = 10.dp),
            color = colors.onBlock,
        )
        Text(
            text = pluralStringResource(
                R.plurals.session_lifted_in_sets,
                state.setCount,
                unitName(state.unit),
                state.setCount,
            ),
            color = colors.onBlock,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun DiscardDialog(setCount: Int, onDiscard: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDiscard) { Text(stringResource(R.string.session_discard_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.session_keep_workout)) } },
        title = { Text(stringResource(R.string.session_discard_title)) },
        text = { Text(pluralStringResource(R.plurals.session_discard_body, setCount, setCount)) },
    )
}
