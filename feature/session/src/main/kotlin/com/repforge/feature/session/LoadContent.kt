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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ActionRow
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SetBadge
import com.repforge.core.designsystem.component.SetState
import com.repforge.core.designsystem.component.StepAction
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.equipment.Barbell
import com.repforge.core.equipment.Dumbbell
import com.repforge.core.equipment.PlateTray
import com.repforge.core.equipment.PullUpBar
import com.repforge.core.equipment.WeightStack
import com.repforge.core.equipment.unitName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Weight
import com.repforge.core.model.format
import com.repforge.core.training.SuggestionReason

private enum class LoadSheet { Note, Swap, Form, MoveOn }

@Composable
internal fun LoadContent(state: SessionUiState.Load, actions: SessionActions, onLeave: () -> Unit) {
    var sheet by rememberSaveable { mutableStateOf<LoadSheet?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
    ) {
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
        Equipment(
            state = state,
            actions = actions,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        WeightAndReps(state, actions)
        Text(
            text = hint(state),
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 8.dp),
            style = MaterialTheme.typography.bodySmall,
        )
        WeightControls(state, actions)
        SetsAndTools(state, onSheet = { sheet = it })
        ActionButton(
            text = stringResource(R.string.session_start_set, state.setsDone + 1),
            onClick = actions::startSet,
        )
    }
    when (sheet) {
        LoadSheet.Note -> NoteSheet(state.note, onSave = actions::saveNote, onDismiss = { sheet = null })
        LoadSheet.Swap -> SwapSheet(state.swapOptions, onPick = actions::swapExercise, onDismiss = { sheet = null })
        LoadSheet.Form -> FormSheet(state.exercise, onDismiss = { sheet = null })
        LoadSheet.MoveOn -> MoveOnSheet(state.nextExercise, actions, onDismiss = { sheet = null })
        null -> Unit
    }
}

@Composable
private fun Equipment(state: SessionUiState.Load, actions: SessionActions, modifier: Modifier) {
    val description = stringResource(
        R.string.session_weight_loaded,
        state.weight.format(state.unit),
        unitName(state.unit),
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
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
private fun WeightAndReps(state: SessionUiState.Load, actions: SessionActions) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            BigNumber(
                text = state.weight.format(state.unit),
                maxSize = 86.sp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .alignByBaseline(),
            )
            Text(
                text = weightUnitText(state.exercise.kind, state.unit),
                modifier = Modifier
                    .padding(start = 4.dp)
                    .alignByBaseline(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
        }
        RoundIconButton(
            icon = RepForgeIcons.Minus,
            contentDescription = stringResource(R.string.session_fewer_reps),
            onClick = { actions.setReps(state.reps - 1) },
            enabled = state.reps > 1,
        )
        Column(
            modifier = Modifier.widthIn(min = 54.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BigNumber(text = state.reps.toString(), maxSize = 42.sp, textAlign = TextAlign.Center)
            Text(
                text = pluralStringResource(R.plurals.session_reps_unit, state.reps),
                style = MaterialTheme.typography.labelSmall,
            )
        }
        RoundIconButton(
            icon = RepForgeIcons.Plus,
            contentDescription = stringResource(R.string.session_more_reps),
            onClick = { actions.setReps(state.reps + 1) },
        )
    }
}

@Composable
private fun WeightControls(state: SessionUiState.Load, actions: SessionActions) {
    val steps = (state.lighter + state.heavier).map { weight ->
        StepAction(label = weight.format(state.unit), onClick = { actions.setWeight(weight) })
    }
    when (state.exercise.kind) {
        EquipmentKind.Barbell -> PlateTray(
            plates = state.gym.plates.map { it.weight },
            unit = state.unit,
            onAdd = actions::addPlate,
        )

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
private fun SetsAndTools(state: SessionUiState.Load, onSheet: (LoadSheet) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (number in 1..state.setsPlanned) {
                val setState = when {
                    number <= state.setsDone -> SetState.Done
                    number == state.setsDone + 1 -> SetState.Current
                    else -> SetState.Ahead
                }
                val description = when (setState) {
                    SetState.Done -> R.string.session_set_done
                    SetState.Current -> R.string.session_set_current
                    SetState.Ahead -> R.string.session_set_ahead
                }
                SetBadge(number = number, state = setState, contentDescription = stringResource(description, number))
            }
        }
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
        if (state.swapOptions.isNotEmpty()) {
            RoundIconButton(
                RepForgeIcons.Swap,
                stringResource(R.string.session_swap),
                onClick = { onSheet(LoadSheet.Swap) },
            )
        }
    }
}

@Composable
private fun hint(state: SessionUiState.Load): String {
    val why = when (state.reason) {
        SuggestionReason.ReachedTop -> R.string.session_why_reached_top
        SuggestionReason.InsideRange -> R.string.session_why_inside_range
        SuggestionReason.MissedOnce -> R.string.session_why_missed_once
        SuggestionReason.MissedTwice -> R.string.session_why_missed_twice
        SuggestionReason.AtEquipmentLimit -> R.string.session_why_limit
        SuggestionReason.NoHistory, null -> null
    }
    if (why != null) return stringResource(why)
    return when (state.exercise.kind) {
        EquipmentKind.Barbell -> if (state.perSide.isEmpty()) {
            stringResource(R.string.session_hint_empty_bar)
        } else {
            val plates = state.perSide.joinToString(" + ") { it.format(state.unit) }
            stringResource(R.string.session_hint_per_side, plates, unitName(state.unit))
        }

        EquipmentKind.Dumbbell -> stringResource(R.string.session_hint_dumbbell)

        EquipmentKind.Stack -> stringResource(R.string.session_hint_stack)

        EquipmentKind.BodyWeight -> stringResource(
            if (state.weight == Weight.Zero) R.string.session_hint_body_weight_only else R.string.session_hint_belt,
        )
    }
}
