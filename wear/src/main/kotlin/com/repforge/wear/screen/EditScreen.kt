package com.repforge.wear.screen

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Stepper
import androidx.wear.compose.material3.Text
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.wear.R
import com.repforge.wear.Training
import kotlin.math.abs

internal enum class EditedValue { Weight, Reps, LastReps }

/** Every tap or turn of the crown counts at once; swiping back is all it takes to be done. */
@Composable
internal fun EditScreen(
    value: EditedValue,
    training: Training?,
    unit: WeightUnit,
    onWeight: (Weight) -> Unit,
    onReps: (Int) -> Unit,
    onLastReps: (Int) -> Unit,
) {
    when (value) {
        EditedValue.Weight -> {
            val next = training?.next ?: return
            val kind = next.lift.exercise.kind
            ValueStepper(
                title = stringResource(R.string.weight),
                number = weightNumber(next.weight, kind, unit),
                caption = weightCaption(next.weight, kind, unit),
                lessLabel = stringResource(R.string.lighter),
                moreLabel = stringResource(R.string.heavier),
                onLess = next.lighter?.let { { onWeight(it) } },
                onMore = next.heavier?.let { { onWeight(it) } },
            )
        }

        EditedValue.Reps -> {
            val next = training?.next ?: return
            RepsStepper(stringResource(R.string.reps), next.reps, onReps)
        }

        EditedValue.LastReps -> {
            val (_, set) = training?.last ?: return
            RepsStepper(stringResource(R.string.reps_done), set.reps, onLastReps)
        }
    }
}

@Composable
private fun RepsStepper(title: String, reps: Int, onChange: (Int) -> Unit) = ValueStepper(
    title = title,
    number = reps.toString(),
    caption = pluralStringResource(R.plurals.reps_unit, reps),
    lessLabel = stringResource(R.string.fewer_reps),
    moreLabel = stringResource(R.string.more_reps),
    onLess = { onChange(reps - 1) }.takeIf { reps > 1 },
    onMore = { onChange(reps + 1) },
)

/** Loads are not evenly spaced, so the stepper only says up or down. A null action is the end of the range. */
@Composable
private fun ValueStepper(
    title: String,
    number: String,
    caption: String,
    lessLabel: String,
    moreLabel: String,
    onLess: (() -> Unit)?,
    onMore: (() -> Unit)?,
) {
    val step: (Int) -> Unit = { direction -> if (direction > 0) onMore?.invoke() else onLess?.invoke() }
    // The clock would lie across the upper button.
    ScreenScaffold(timeText = {}) {
        Stepper(
            value = 0,
            onValueChange = step,
            valueProgression = (if (onLess == null) 0 else -1)..(if (onMore == null) 0 else 1),
            decreaseIcon = { Icon(RepForgeIcons.Minus, contentDescription = lessLabel) },
            increaseIcon = { Icon(RepForgeIcons.Plus, contentDescription = moreLabel) },
            modifier = Modifier.stepsWithCrown(step),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.labelMedium)
                FittedNumber(
                    text = number,
                    modifier = Modifier
                        .height(56.dp)
                        .fillMaxWidth(),
                )
                Text(caption, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** One step for every [CrownStep] of turning, with a tick in the wrist for each. */
@Composable
private fun Modifier.stepsWithCrown(onStep: (Int) -> Unit): Modifier {
    val focus = remember { FocusRequester() }
    val haptics = LocalHapticFeedback.current
    val threshold = with(LocalDensity.current) { CrownStep.toPx() }
    val step by rememberUpdatedState(onStep)
    var turned by remember { mutableFloatStateOf(0f) }
    return onRotaryScrollEvent { event ->
        turned += event.verticalScrollPixels
        if (abs(turned) >= threshold) {
            step(if (turned > 0) 1 else -1)
            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            turned = 0f
        }
        true
    }
        .requestFocusOnHierarchyActive()
        .focusRequester(focus)
        .focusable()
}

private val CrownStep = 32.dp
