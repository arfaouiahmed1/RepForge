package com.repforge.feature.train

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.Stepper
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import java.time.DayOfWeek
import java.time.format.TextStyle

private const val MAX_NAME = 24
private const val MAX_SETS = 12
private const val MAX_REPS = 50
private const val MAX_REPS_LEFT = 4
private const val REST_STEP = 15
private const val MAX_REST = 600

/** Names a day and picks its weekday. A null [day] is a new one. */
@Composable
internal fun DaySheet(day: PlanDay?, viewModel: TrainViewModel, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(day?.name.orEmpty()) }
    var weekday by rememberSaveable { mutableStateOf(day?.weekday) }
    val locale = LocalLocale.current.platformLocale
    val title = stringResource(if (day == null) R.string.train_new_day else R.string.train_change_day)
    Sheet(title = title, onDismiss = onDismiss) { close ->
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(MAX_NAME) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.train_day_name)) },
            singleLine = true,
        )
        ChoiceRow(
            options = DayOfWeek.entries,
            selected = weekday,
            onSelect = { weekday = if (weekday == it) null else it },
            label = { it.getDisplayName(TextStyle.SHORT, locale) },
        )
        Text(stringResource(R.string.train_weekday_hint))
        ActionButton(
            text = stringResource(R.string.train_save),
            onClick = {
                val newName = name.trim()
                if (day == null) viewModel.addDay(newName, weekday) else viewModel.updateDay(day.id, newName, weekday)
                close()
            },
            height = 64.dp,
            enabled = name.isNotBlank(),
        )
        if (day != null) {
            RemoveDay(onRemove = {
                viewModel.removeDay(day.id)
                close()
            })
        }
    }
}

/** Asks once more in place, since a day takes its lifts with it. */
@Composable
private fun RemoveDay(onRemove: () -> Unit) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { if (isAsking) onRemove() else isAsking = true }) {
        Text(stringResource(if (isAsking) R.string.train_delete_day_confirm else R.string.train_delete_day))
    }
}

@Composable
internal fun LiftSheet(
    lift: PlannedExercise,
    onSave: (PlannedExercise) -> Unit,
    onOpenExercise: () -> Unit,
    onDismiss: () -> Unit,
) {
    var sets by rememberSaveable { mutableIntStateOf(lift.sets) }
    var least by rememberSaveable { mutableIntStateOf(lift.reps.first) }
    var most by rememberSaveable { mutableIntStateOf(lift.reps.last) }
    var repsLeft by rememberSaveable { mutableIntStateOf(lift.targetRepsLeft) }
    var rest by rememberSaveable { mutableIntStateOf(lift.restSeconds) }
    Sheet(title = lift.exercise.name, onDismiss = onDismiss) { close ->
        SegmentedColumn {
            NumberRow(0, stringResource(R.string.train_sets), sets, 1..MAX_SETS, onChange = { sets = it })
            NumberRow(1, stringResource(R.string.train_fewest_reps), least, 1..MAX_REPS, onChange = {
                least = it
                most = maxOf(most, it)
            })
            NumberRow(2, stringResource(R.string.train_most_reps), most, 1..MAX_REPS, onChange = {
                most = it
                least = minOf(least, it)
            })
            NumberRow(
                index = 3,
                title = stringResource(R.string.train_reps_left),
                value = repsLeft,
                range = 0..MAX_REPS_LEFT,
                onChange = { repsLeft = it },
                supporting = stringResource(R.string.train_reps_left_hint),
            )
            NumberRow(
                index = 4,
                title = stringResource(R.string.train_rest),
                value = rest,
                range = REST_STEP..MAX_REST,
                onChange = { rest = it },
                step = REST_STEP,
            )
        }
        ActionButton(
            text = stringResource(R.string.train_save),
            onClick = {
                onSave(lift.copy(sets = sets, reps = least..most, targetRepsLeft = repsLeft, restSeconds = rest))
                close()
            },
            height = 64.dp,
        )
        TextButton(onClick = onOpenExercise) { Text(stringResource(R.string.train_about_lift)) }
    }
}

private const val LIFT_ROWS = 5

@Composable
private fun NumberRow(
    index: Int,
    title: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
    step: Int = 1,
    supporting: String? = null,
) {
    SegmentedRow(
        index = index,
        count = LIFT_ROWS,
        title = title,
        supporting = supporting,
        trailing = {
            Stepper(
                value = value.toString(),
                lessLabel = stringResource(R.string.train_less, title),
                moreLabel = stringResource(R.string.train_more, title),
                onLess = { onChange((value - step).coerceIn(range)) },
                onMore = { onChange((value + step).coerceIn(range)) },
                canLess = value > range.first,
                canMore = value < range.last,
            )
        },
    )
}
