package com.repforge.wear.screen

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.repforge.core.equipment.unitName
import com.repforge.core.model.PlanDay
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.core.model.WorkoutLift
import com.repforge.core.model.format
import com.repforge.core.training.tonnage
import com.repforge.wear.R
import com.repforge.wear.Training
import com.repforge.wear.WatchUiState
import java.time.Duration

/** The next day first and large, then every other one. */
@Composable
internal fun DaysScreen(state: WatchUiState, onStart: (PlanDay) -> Unit) {
    WatchList { spec ->
        val day = state.nextDay
        if (day == null) {
            item { Header(stringResource(R.string.no_plan_title), spec) }
            item {
                Paragraph(stringResource(if (state.hasPlan) R.string.empty_plan_body else R.string.no_plan_body))
            }
        } else {
            item { Header(stringResource(R.string.next_up), spec) }
            item {
                DayButton(day, spec, ButtonDefaults.buttonColors(), isLarge = true, onClick = { onStart(day) })
            }
        }
        if (state.otherDays.isNotEmpty()) {
            item { Header(stringResource(R.string.other_days), spec) }
            items(state.otherDays, key = { it.id }) { other ->
                DayButton(other, spec, ButtonDefaults.filledTonalButtonColors(), onClick = { onStart(other) })
            }
        }
        if (state.waiting.isNotEmpty()) {
            item {
                Paragraph(stringResource(R.string.waiting) + "\n" + state.waiting.joinToString { it.name })
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.DayButton(
    day: PlanDay,
    spec: TransformationSpec,
    colors: ButtonColors,
    onClick: () -> Unit,
    isLarge: Boolean = false,
) {
    val lifts = day.exercises.size
    ListButton(
        label = day.name,
        detail = pluralStringResource(R.plurals.lifts, lifts, lifts),
        spec = spec,
        colors = colors,
        isLarge = isLarge,
        onClick = onClick,
    )
}

/** Where the workout stands. Any lift can be done next; the last set can be corrected. */
@Composable
internal fun LiftsScreen(
    training: Training,
    unit: WeightUnit,
    onPick: (WorkoutLift) -> Unit,
    onEditLast: () -> Unit,
    onUndoLast: () -> Unit,
    onFinish: () -> Unit,
) {
    var isAsking by remember { mutableStateOf(false) }
    val finish = { if (training.next == null) onFinish() else isAsking = true }
    WatchList(
        edgeButton = { EdgeButton(onClick = finish) { Text(stringResource(R.string.finish)) } },
    ) { spec ->
        item { Header(training.workout.name, spec) }
        items(training.workout.lifts, key = { it.id }) { lift ->
            val isNext = lift.id == training.next?.lift?.id
            ListButton(
                label = lift.exercise.name,
                detail = stringResource(R.string.sets_of, lift.sets.size, lift.plannedSets),
                spec = spec,
                colors = if (isNext) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors(),
                onClick = { onPick(lift) },
            )
        }
        training.last?.let { (lift, set) ->
            item {
                ListButton(
                    label = stringResource(R.string.last_set),
                    detail = setText(set.weight, set.reps, lift.exercise.kind, unit),
                    spec = spec,
                    colors = ButtonDefaults.outlinedButtonColors(),
                    onClick = onEditLast,
                )
            }
            item {
                ListButton(
                    label = stringResource(R.string.undo_set),
                    detail = null,
                    spec = spec,
                    colors = ButtonDefaults.outlinedButtonColors(),
                    onClick = onUndoLast,
                )
            }
        }
    }
    AlertDialog(
        visible = isAsking,
        onDismissRequest = { isAsking = false },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = {
                    isAsking = false
                    onFinish()
                },
            )
        },
        title = {
            Text(stringResource(if (training.last == null) R.string.discard_title else R.string.finish_early))
        },
    )
}

@Composable
internal fun SummaryScreen(workout: Workout, unit: WeightUnit, isWaiting: Boolean, onClose: () -> Unit) {
    val minutes = workout.duration?.plus(HalfAMinute)?.toMinutes()?.toInt() ?: 0
    val lifted = workout.tonnage()
    val weight = stringResource(R.string.load, lifted.format(unit), unitName(unit))
    val sets = pluralStringResource(R.plurals.sets, workout.setCount, workout.setCount)
    WatchList(
        edgeButton = { EdgeButton(onClick = onClose) { Text(stringResource(R.string.done)) } },
    ) { spec ->
        item { Header(workout.name, spec) }
        item {
            FittedNumber(
                text = weight,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
            )
        }
        item {
            Paragraph(sets + ", " + pluralStringResource(R.plurals.minutes, minutes, minutes))
        }
        item { Paragraph(stringResource(if (isWaiting) R.string.kept_here else R.string.to_phone)) }
    }
}

private val HalfAMinute = Duration.ofSeconds(30)

@Composable
private fun WatchList(
    edgeButton: (@Composable () -> Unit)? = null,
    content: TransformingLazyColumnScope.(TransformationSpec) -> Unit,
) {
    val state = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    if (edgeButton == null) {
        ScreenScaffold(state) { padding ->
            TransformingLazyColumn(state = state, contentPadding = padding) { content(spec) }
        }
    } else {
        ScreenScaffold(state, edgeButton = { edgeButton() }) { padding ->
            TransformingLazyColumn(state = state, contentPadding = padding) { content(spec) }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.Header(text: String, spec: TransformationSpec) {
    ListHeader(
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec),
    ) {
        Text(text, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Paragraph(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun TransformingLazyColumnItemScope.ListButton(
    label: String,
    detail: String?,
    spec: TransformationSpec,
    colors: ButtonColors,
    onClick: () -> Unit,
    isLarge: Boolean = false,
) {
    val secondary: (@Composable RowScope.() -> Unit)? = detail?.let { { Text(it) } }
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec),
        secondaryLabel = secondary,
        colors = colors,
        transformation = SurfaceTransformation(spec),
    ) {
        Text(
            text = label,
            style = if (isLarge) MaterialTheme.typography.displayMedium else LocalTextStyle.current,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
