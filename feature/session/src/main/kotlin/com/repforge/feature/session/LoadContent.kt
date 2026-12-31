package com.repforge.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ActionRow
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.HelpButton
import com.repforge.core.designsystem.component.RepBall
import com.repforge.core.designsystem.component.RollingNumber
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.StepAction
import com.repforge.core.designsystem.component.StretchyScreen
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.equipment.Barbell
import com.repforge.core.equipment.Dumbbell
import com.repforge.core.equipment.PlateTray
import com.repforge.core.equipment.PullUpBar
import com.repforge.core.equipment.WeightStack
import com.repforge.core.equipment.goalText
import com.repforge.core.equipment.setTypeName
import com.repforge.core.equipment.unitName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.SetType
import com.repforge.core.model.format
import com.repforge.core.training.SuggestionReason
import com.repforge.core.training.setsDone

private enum class LoadSheet { Goal, Note, Swap, Form, Sets, MoveOn, AddLift }

private val EquipmentAtLeast = 180.dp

@Composable
internal fun LoadContent(state: SessionUiState.Load, actions: SessionActions, onLeave: () -> Unit) {
    var sheet by rememberSaveable { mutableStateOf<LoadSheet?>(null) }
    StretchyScreen(
        middleAtLeast = EquipmentAtLeast,
        middle = { Equipment(state, actions) },
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
        top = {
            ScreenHeader(
                title = state.exercise.name,
                backLabel = stringResource(R.string.session_leave_workout),
                onBack = onLeave,
                supporting = state.lastTime?.let { stringResource(R.string.session_last_time, it.text(state.unit)) }
                    ?: stringResource(R.string.session_first_time),
            ) {
                RoundIconButton(
                    icon = if (state.soundOn) RepForgeIcons.SoundOn else RepForgeIcons.SoundOff,
                    contentDescription = stringResource(
                        if (state.soundOn) R.string.session_sound_off else R.string.session_sound_on,
                    ),
                    onClick = actions::toggleSound,
                )
                RoundIconButton(
                    icon = RepForgeIcons.Skip,
                    contentDescription = stringResource(R.string.session_move_on),
                    onClick = { sheet = LoadSheet.MoveOn },
                )
            }
        },
        bottom = {
            ChoiceRow(
                options = SetType.entries,
                selected = state.type,
                onSelect = actions::setType,
                label = { setTypeName(it) },
            )
            WeightAndReps(state)
            if (state.type != SetType.WarmUp) {
                TextAction(
                    text = goalText(state.lift.reps, state.lift.targetRepsLeft),
                    onClick = { sheet = LoadSheet.Goal },
                )
            }
            WeightControls(state, actions)
            RepsAndTools(state, actions, onSheet = { sheet = it })
            ActionButton(
                text = if (state.type == SetType.WarmUp) {
                    stringResource(R.string.session_start_warm_up)
                } else {
                    stringResource(R.string.session_start_set, state.lift.setsDone + 1)
                },
                onClick = actions::startSet,
            )
        },
    )
    val dismiss = { sheet = null }
    when (sheet) {
        LoadSheet.Goal -> GoalSheet(state.lift, onSave = actions::setGoal, onDismiss = dismiss)
        LoadSheet.Note -> NoteSheet(state.lift.note, onSave = actions::saveNote, onDismiss = dismiss)
        LoadSheet.Swap -> SwapSheet(state.swapOptions, onPick = actions::swapExercise, onDismiss = dismiss)
        LoadSheet.Form -> FormSheet(state.exercise, onDismiss = dismiss)
        LoadSheet.Sets -> LoggedSetsSheet(state.lift, state.unit, actions, onDismiss = dismiss)
        LoadSheet.MoveOn -> MoveOnSheet(state, actions, onAddLift = { sheet = LoadSheet.AddLift }, onDismiss = dismiss)
        LoadSheet.AddLift -> AddLiftSheet(state.exercises, onPick = actions::addLift, onDismiss = dismiss)
        null -> Unit
    }
}

@Composable
private fun Equipment(state: SessionUiState.Load, actions: SessionActions) {
    val description = stringResource(
        R.string.session_weight_loaded,
        state.weight.format(state.unit),
        unitName(state.unit),
    )
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val drawing = Modifier.fillMaxSize()
        when (state.exercise.kind) {
            EquipmentKind.Barbell -> Barbell(
                perSide = state.perSide,
                unit = state.unit,
                onRemove = actions::removePlate,
                modifier = drawing
                    .padding(vertical = 8.dp)
                    .heightIn(max = 230.dp),
            )

            EquipmentKind.Dumbbell -> Dumbbell(
                weight = state.weight,
                unit = state.unit,
                contentDescription = description,
                modifier = drawing.heightIn(max = 200.dp),
            )

            EquipmentKind.Stack -> WeightStack(
                weight = state.weight,
                gym = state.gym,
                unit = state.unit,
                contentDescription = description,
                onPin = actions::movePin,
                modifier = drawing.heightIn(max = 440.dp),
            )

            EquipmentKind.BodyWeight -> PullUpBar(
                added = state.weight,
                unit = state.unit,
                contentDescription = description,
                modifier = drawing.heightIn(max = 230.dp),
            )
        }
    }
}

@Composable
private fun WeightAndReps(state: SessionUiState.Load) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            RollingNumber(
                text = state.weight.format(state.unit),
                value = state.weight.grams.toLong(),
                maxSize = 104.sp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .alignByBaseline(),
            )
            Text(
                text = weightUnitText(state.exercise.kind, state.unit, state.exercise.isOneDumbbell),
                modifier = Modifier
                    .padding(start = 4.dp)
                    .alignByBaseline(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
            HelpButton(topic = stringResource(R.string.session_change_weight), text = hint(state))
        }
        RepBall(
            reps = state.reps,
            sets = state.lift.plannedSets,
            setsDone = state.lift.setsDone,
            description = ballText(state.reps, state.lift.setsDone, state.lift.plannedSets),
            numberSize = 48.sp,
            modifier = Modifier.size(112.dp),
        )
    }
}

@Composable
private fun WeightControls(state: SessionUiState.Load, actions: SessionActions) {
    val steps = (state.lighter + state.heavier).map { weight ->
        StepAction(label = weight.format(state.unit), onClick = { actions.setWeight(weight) })
    }
    when (state.exercise.kind) {
        EquipmentKind.Barbell -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlateTray(
                plates = state.gym.plates.map { it.weight },
                unit = state.unit,
                onAdd = actions::addPlate,
            )
            state.perSide.lastOrNull()?.let { outer ->
                val text = stringResource(
                    R.string.session_remove_last_plate,
                    outer.format(state.unit),
                    unitName(state.unit),
                )
                ActionRow(listOf(StepAction(text, onClick = { actions.removePlate(state.perSide.lastIndex) })))
            }
        }

        EquipmentKind.Stack -> {
            val addOn = state.gym.stackAddOn
            if (addOn != null) {
                val isOn = state.weight.grams % state.gym.stackStep.grams != 0
                val label = if (isOn) R.string.session_add_on_off else R.string.session_add_on
                val text = stringResource(label, addOn.format(state.unit), unitName(state.unit))
                ActionRow(listOf(StepAction(text, actions::toggleAddOn)))
            }
        }

        EquipmentKind.Dumbbell, EquipmentKind.BodyWeight -> ActionRow(steps)
    }
}

@Composable
private fun RepsAndTools(state: SessionUiState.Load, actions: SessionActions, onSheet: (LoadSheet) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ActionRow(
            actions = listOf(
                StepAction(
                    label = stringResource(R.string.session_one_rep_less),
                    onClick = { actions.setReps(state.reps - 1) },
                    enabled = state.reps > 1,
                ),
                StepAction(
                    label = stringResource(R.string.session_one_rep_more),
                    onClick = { actions.setReps(state.reps + 1) },
                ),
            ),
            modifier = Modifier.weight(1f),
        )
        RoundIconButton(
            RepForgeIcons.Note,
            stringResource(R.string.session_add_note),
            onClick = { onSheet(LoadSheet.Note) },
        )
        RoundIconButton(
            RepForgeIcons.Form,
            stringResource(R.string.session_how_to),
            onClick = { onSheet(LoadSheet.Form) },
        )
        if (state.lift.sets.isNotEmpty()) {
            RoundIconButton(
                RepForgeIcons.Check,
                stringResource(R.string.session_logged_sets),
                onClick = { onSheet(LoadSheet.Sets) },
            )
        }
        if (state.swapOptions.isNotEmpty()) {
            RoundIconButton(
                RepForgeIcons.Swap,
                stringResource(R.string.session_swap),
                onClick = { onSheet(LoadSheet.Swap) },
            )
        }
    }
}

/** Why this weight, and how to change it. */
@Composable
private fun hint(state: SessionUiState.Load): String {
    val why = when (state.reason) {
        SuggestionReason.ReachedTop -> R.string.session_why_reached_top
        SuggestionReason.TooEasy -> R.string.session_why_too_easy
        SuggestionReason.InsideRange -> R.string.session_why_inside_range
        SuggestionReason.EffortUnknown -> R.string.session_why_effort_unknown
        SuggestionReason.MissedOnce -> R.string.session_why_missed_once
        SuggestionReason.MissedTwice -> R.string.session_why_missed_twice
        SuggestionReason.AtEquipmentLimit -> R.string.session_why_limit
        SuggestionReason.NoHistory, null -> R.string.session_why_first_time
    }
    val how = when (state.exercise.kind) {
        EquipmentKind.Barbell -> R.string.session_hint_barbell
        EquipmentKind.Dumbbell -> R.string.session_hint_dumbbell
        EquipmentKind.Stack -> R.string.session_hint_stack
        EquipmentKind.BodyWeight -> R.string.session_hint_belt
    }
    return stringResource(R.string.session_why_and_how, stringResource(why), stringResource(how))
}
