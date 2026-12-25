package com.repforge.wear.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.Workout
import com.repforge.wear.NextSet
import com.repforge.wear.R
import com.repforge.wear.Training

/** The set on the bar right now. Either number opens to be changed; Done logs it. */
@Composable
internal fun SetScreen(next: NextSet, unit: WeightUnit, onEdit: (EditedValue) -> Unit, onDone: () -> Unit) {
    val colors = RepForgeTheme.colors
    val kind = next.lift.exercise.kind
    BlockScreen(
        ground = colors.lift,
        ink = colors.onLift,
        action = stringResource(R.string.done),
        onAction = onDone,
    ) {
        BlockLine(next.lift.exercise.name)
        BlockLine(stringResource(R.string.set_of, next.number, next.lift.plannedSets))
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(WIDE),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BigValue(
                number = weightNumber(next.weight, kind, unit),
                caption = weightCaption(next.weight, kind, unit),
                changeLabel = stringResource(R.string.change_weight),
                onChange = { onEdit(EditedValue.Weight) }.takeIf { next.lighter != null || next.heavier != null },
                modifier = Modifier.weight(WEIGHT_SHARE),
            )
            Text(stringResource(R.string.times), style = MaterialTheme.typography.titleLarge)
            BigValue(
                number = next.reps.toString(),
                caption = pluralStringResource(R.plurals.reps_unit, next.reps),
                changeLabel = stringResource(R.string.change_reps),
                onChange = { onEdit(EditedValue.Reps) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Three digits and a decimal need more room than two digits of reps. */
private const val WEIGHT_SHARE = 1.7f
private const val WIDE = 0.92f

@Composable
private fun BigValue(
    number: String,
    caption: String,
    changeLabel: String,
    onChange: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(MaterialTheme.shapes.large)
            .clickable(
                enabled = onChange != null,
                onClickLabel = changeLabel,
                role = Role.Button,
                onClick = { onChange?.invoke() },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            FittedNumber(number, modifier = Modifier.fillMaxWidth())
        }
        Text(caption, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
internal fun AllDoneScreen(training: Training, onFinish: () -> Unit) {
    val colors = RepForgeTheme.colors
    val sets = training.workout.setCount
    BlockScreen(
        ground = colors.accent,
        ink = colors.onBlock,
        action = stringResource(R.string.finish),
        onAction = onFinish,
    ) {
        BlockLine(stringResource(R.string.all_done), maxLines = 2)
        Box(modifier = Modifier.weight(1f).fillMaxWidth(WIDE), contentAlignment = Alignment.Center) {
            FittedNumber(pluralStringResource(R.plurals.sets, sets, sets), modifier = Modifier.fillMaxWidth())
        }
    }
}

internal val Workout.setCount: Int get() = lifts.sumOf { it.sets.size }
