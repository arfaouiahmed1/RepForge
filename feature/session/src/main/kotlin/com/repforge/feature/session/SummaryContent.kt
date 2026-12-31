package com.repforge.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Surface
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
import com.repforge.core.designsystem.component.CardTile
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.ForgeTextField
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.MuscleMap
import com.repforge.core.equipment.muscleName
import com.repforge.core.equipment.unitName
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.model.format
import com.repforge.core.training.setsDone

@Composable
internal fun SummaryContent(state: SessionUiState.Summary, actions: SessionActions) {
    var asksToDiscard by rememberSaveable { mutableStateOf(false) }
    var isAddingLift by rememberSaveable { mutableStateOf(false) }
    var openLiftId by rememberSaveable { mutableStateOf<String?>(null) }
    // The state comes back a step late, which would move the cursor while typing.
    var note by rememberSaveable { mutableStateOf(state.note) }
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
                if (state.lifts.isNotEmpty()) MusclesWorked(state)
                SectionTitle(
                    text = stringResource(R.string.session_how_did_it_go),
                    help = stringResource(R.string.session_condition_help),
                )
                ChoiceRow(
                    options = listOf(null) + WorkoutCondition.entries,
                    selected = state.condition,
                    onSelect = actions::setSummaryCondition,
                    label = { conditionName(it) },
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                ForgeTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        actions.setSummaryNote(it)
                    },
                    label = stringResource(R.string.session_workout_note),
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
        if (state.hasOnlyWarmUps) {
            Text(
                text = stringResource(R.string.session_warm_ups_only),
                modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ActionButton(
            text = stringResource(R.string.session_save_workout),
            onClick = { actions.saveWorkout(note.trim(), state.condition) },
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryStat(
                value = pluralStringResource(R.plurals.session_minutes, minutes, minutes),
                label = stringResource(R.string.session_stat_duration),
                modifier = Modifier.weight(1f),
            )
            SummaryStat(
                value = state.setCount.toString(),
                label = stringResource(R.string.session_stat_sets),
                modifier = Modifier.weight(1f),
            )
            SummaryStat(
                value = state.lifts.size.toString(),
                label = stringResource(R.string.session_stat_lifts),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryStat(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.onBlock,
        contentColor = colors.second,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(text = value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun MusclesWorked(state: SessionUiState.Summary) {
    val primary = state.lifts.map { it.exercise.muscle }.toSet()
    val helpers = state.lifts.flatMap { it.exercise.helpers }.toSet() - primary
    val description = (primary + helpers).map { muscleName(it) }.joinToString()
    SectionTitle(stringResource(R.string.session_muscles_worked))
    CardTile {
        MuscleMap(
            primary = primary,
            helpers = helpers,
            description = description,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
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
