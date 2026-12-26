package com.repforge.core.equipment

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ActionRow
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.StepAction
import com.repforge.core.designsystem.component.Stepper
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.model.ChangedSet
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.WorkoutSet
import com.repforge.core.model.format
import java.text.DecimalFormat

private const val MOST_REPS = 99

/** In the lifter's unit. The small one reaches every weight that plates, stacks and dumbbells make. */
private val WeightSteps = listOf(-5.0, -0.5, 0.5, 5.0)

/**
 * The sets logged for one lift. A tap opens a set to correct it or take it out. [more] goes under the list and
 * gets a function that closes the sheet.
 */
@Composable
fun SetsSheet(
    lift: WorkoutLift,
    unit: WeightUnit,
    onSave: (WorkoutSet) -> Unit,
    onRemove: (WorkoutSet) -> Unit,
    onDismiss: () -> Unit,
    more: @Composable (close: () -> Unit) -> Unit = {},
) {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    Sheet(title = lift.exercise.name, onDismiss = onDismiss) { close ->
        val open = lift.sets.find { it.id == openId }
        if (open != null) {
            SetEditor(
                set = open,
                unit = unit,
                onSave = {
                    onSave(it)
                    close()
                },
                onRemove = {
                    onRemove(open)
                    close()
                },
            )
        } else {
            if (lift.sets.isEmpty()) Text(stringResource(R.string.set_none))
            SegmentedColumn {
                lift.sets.forEachIndexed { index, set ->
                    SegmentedRow(
                        index = index,
                        count = lift.sets.size,
                        title = setText(set.weight, set.reps, unit),
                        supporting = details(set),
                        onClick = { openId = set.id },
                    )
                }
            }
            more(close)
        }
    }
}

@Composable
private fun details(set: WorkoutSet): String {
    val type = setTypeName(set.type)
    val left = set.repsLeft ?: return type
    return stringResource(
        R.string.set_details,
        type,
        pluralStringResource(R.plurals.set_had_left, left, repsLeftText(left)),
    )
}

@Composable
private fun SetEditor(set: WorkoutSet, unit: WeightUnit, onSave: (WorkoutSet) -> Unit, onRemove: () -> Unit) {
    var type by rememberSaveable(set.id) { mutableStateOf(set.type) }
    var grams by rememberSaveable(set.id) { mutableIntStateOf(set.weight.grams) }
    var reps by rememberSaveable(set.id) { mutableIntStateOf(set.reps) }
    var repsLeft by rememberSaveable(set.id) { mutableStateOf(set.repsLeft) }
    val weight = Weight(grams)
    ChoiceRow(options = SetType.entries, selected = type, onSelect = { type = it }, label = { setTypeName(it) })
    Row(verticalAlignment = Alignment.Bottom) {
        BigNumber(
            text = weight.format(unit),
            maxSize = 72.sp,
            modifier = Modifier
                .weight(1f, fill = false)
                .alignByBaseline(),
        )
        Text(
            text = unitName(unit),
            modifier = Modifier
                .padding(start = 4.dp)
                .alignByBaseline(),
            style = MaterialTheme.typography.titleMedium,
        )
    }
    ActionRow(
        WeightSteps.map { step ->
            StepAction(
                label = DecimalFormat("+0.#;−0.#").format(step),
                onClick = { grams = Weight.of(weight.value(unit) + step, unit).grams },
                enabled = weight.value(unit) + step >= 0,
            )
        },
    )
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = pluralStringResource(R.plurals.set_reps, reps, reps),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Stepper(
            value = reps.toString(),
            lessLabel = stringResource(R.string.set_fewer_reps),
            moreLabel = stringResource(R.string.set_more_reps),
            onLess = { reps -= 1 },
            onMore = { reps += 1 },
            canLess = reps > 1,
            canMore = reps < MOST_REPS,
        )
    }
    Text(text = stringResource(R.string.set_reps_left), style = MaterialTheme.typography.titleSmall)
    ChoiceRow(
        options = RepsLeftOptions,
        selected = repsLeft,
        onSelect = { repsLeft = it },
        label = { repsLeftText(it) },
    )
    ActionButton(
        text = stringResource(R.string.set_save),
        onClick = { onSave(set.copy(type = type, weight = weight, reps = reps, repsLeft = repsLeft)) },
        height = 64.dp,
    )
    TextAction(stringResource(R.string.set_remove), onRemove)
}

/** Offers to take back the last change to a logged set. */
@Composable
fun UndoSetChange(
    change: ChangedSet?,
    onUndo: () -> Unit,
    onForget: (ChangedSet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val removed = stringResource(R.string.set_removed)
    val changed = stringResource(R.string.set_changed)
    val undo = stringResource(R.string.set_undo)
    LaunchedEffect(change) {
        if (change == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(
            message = if (change.isRemoved) removed else changed,
            actionLabel = undo,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) onUndo() else onForget(change)
    }
    SnackbarHost(hostState = snackbar, modifier = modifier)
}
