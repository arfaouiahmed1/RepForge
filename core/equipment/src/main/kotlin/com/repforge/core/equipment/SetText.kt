package com.repforge.core.equipment

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

private const val MOST_REPS_LEFT = 4

/** What a lifter can say about the reps left in the tank; the last one stands for itself and more. */
val RepsLeftOptions: List<Int> = (0..MOST_REPS_LEFT).toList()

@Composable
fun repsLeftText(repsLeft: Int): String =
    if (repsLeft == MOST_REPS_LEFT) stringResource(R.string.set_reps_left_more, repsLeft) else repsLeft.toString()

@Composable
fun setTypeName(type: SetType): String = stringResource(
    when (type) {
        SetType.WarmUp -> R.string.set_type_warm_up
        SetType.Working -> R.string.set_type_working
        SetType.Drop -> R.string.set_type_drop
        SetType.Failure -> R.string.set_type_failure
    },
)

/** "80 kg × 8" */
@Composable
fun setText(weight: Weight, reps: Int, unit: WeightUnit): String =
    stringResource(R.string.set_weight_by_reps, weight.format(unit), unitName(unit), reps)
