package com.repforge.feature.train

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.ForgeTextField
import com.repforge.core.designsystem.component.RangeStepper
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.Stepper
import com.repforge.core.equipment.GoalRows
import com.repforge.core.model.PlanDay
import com.repforge.core.model.PlannedExercise
import java.time.DayOfWeek
import java.time.format.TextStyle

private const val MAX_NAME = 24
private const val MAX_SETS = 12
private const val REST_STEP = 15
private const val MAX_REST = 600

/** Names a day and picks its weekday. A null [day] is a new one. */
@Composable
internal fun DaySheet(day: PlanDay?, viewModel: TrainViewModel, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(day?.name.orEmpty()) }
    var weekday by rememberSaveable { mutableStateOf(day?.weekday) }
    val locale = LocalLocale.current.platformLocale
    val title = stringResource(if (day == null) R.string.train_new_day else R.string.train_change_day)
    Sheet(
        title = title,
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(
                text = stringResource(R.string.train_save),
                onClick = {
                    val newName = name.trim()
                    if (day == null) {
                        viewModel.addDay(newName, weekday)
                    } else {
                        viewModel.updateDay(day.id, newName, weekday)
                    }
                    close()
                },
                height = 64.dp,
                enabled = name.isNotBlank(),
            )
        },
    ) { close ->
        ForgeTextField(name, { name = it.take(MAX_NAME) }, label = stringResource(R.string.train_day_name))
        ChoiceRow(
            options = DayOfWeek.entries,
            selected = weekday,
            onSelect = { weekday = if (weekday == it) null else it },
            label = { it.getDisplayName(TextStyle.SHORT, locale) },
        )
        Text(stringResource(R.string.train_weekday_hint))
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
    var fewest by rememberSaveable { mutableIntStateOf(lift.reps.first) }
    var most by rememberSaveable { mutableIntStateOf(lift.reps.last) }
    var fewestLeft by rememberSaveable { mutableIntStateOf(lift.targetRepsLeft.first) }
    var mostLeft by rememberSaveable { mutableIntStateOf(lift.targetRepsLeft.last) }
    var shortest by rememberSaveable { mutableIntStateOf(lift.minRestSeconds ?: lift.restSeconds) }
    var usual by rememberSaveable { mutableIntStateOf(lift.restSeconds) }
    Sheet(
        title = lift.exercise.name,
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(
                text = stringResource(R.string.train_save),
                onClick = {
                    onSave(
                        lift.copy(
                            sets = sets,
                            reps = fewest..most,
                            targetRepsLeft = fewestLeft..mostLeft,
                            restSeconds = usual,
                            minRestSeconds = shortest.takeIf { it < usual },
                        ),
                    )
                    close()
                },
                height = 64.dp,
            )
        },
    ) {
        SegmentedColumn {
            SegmentedRow(
                index = 0,
                count = LIFT_ROWS,
                title = stringResource(R.string.train_sets),
                trailing = {
                    Stepper(
                        value = sets.toString(),
                        lessLabel = stringResource(R.string.train_fewer_sets),
                        moreLabel = stringResource(R.string.train_more_sets),
                        onLess = { sets-- },
                        onMore = { sets++ },
                        canLess = sets > 1,
                        canMore = sets < MAX_SETS,
                    )
                },
            )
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
                index = 1,
                count = LIFT_ROWS,
            )
            RestRow(
                rest = shortest..usual,
                onChange = {
                    shortest = it.first
                    usual = it.last
                },
            )
        }
        TextButton(onClick = onOpenExercise) { Text(stringResource(R.string.train_about_lift)) }
    }
}

private const val LIFT_ROWS = 4

/** The least rest and the usual one. The common lengths set both, and the buttons fine-tune either. */
@Composable
private fun RestRow(rest: IntRange, onChange: (IntRange) -> Unit) {
    SegmentedRow(
        index = LIFT_ROWS - 1,
        count = LIFT_ROWS,
        title = stringResource(R.string.train_rest),
        supporting = stringResource(R.string.train_rest_hint),
        below = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceRow(
                    options = RestPresets,
                    selected = rest.first.takeIf { it == rest.last },
                    onSelect = { onChange(it..it) },
                    label = { clockText(it) },
                )
                RangeStepper(
                    value = rest,
                    onChange = onChange,
                    bounds = REST_STEP..MAX_REST,
                    lowLabel = stringResource(R.string.train_shortest_rest),
                    highLabel = stringResource(R.string.train_usual_rest),
                    step = REST_STEP,
                    text = ::clockText,
                )
            }
        },
    )
}

private val RestPresets = listOf(60, 90, 120, 180, 300)

/** 150 seconds as "2:30". */
internal fun clockText(seconds: Int): String = "${seconds / 60}:${"${seconds % 60}".padStart(2, '0')}"
