package com.repforge.wear.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.repforge.core.equipment.unitName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import com.repforge.wear.R

/** The number for the big type; "BW" when nothing hangs on the belt. */
@Composable
internal fun weightNumber(weight: Weight, kind: EquipmentKind, unit: WeightUnit): String =
    if (isBodyWeightOnly(weight, kind)) stringResource(R.string.body_weight_short) else weight.format(unit)

/** What the number counts: "kg", "kg each", "kg added" or "body weight". */
@Composable
internal fun weightCaption(weight: Weight, kind: EquipmentKind, unit: WeightUnit): String = when {
    isBodyWeightOnly(weight, kind) -> stringResource(R.string.body_weight)
    kind == EquipmentKind.Dumbbell -> stringResource(R.string.unit_each, unitName(unit))
    kind == EquipmentKind.BodyWeight -> stringResource(R.string.unit_added, unitName(unit))
    else -> unitName(unit)
}

/** "82.5 kg × 6". */
@Composable
internal fun setText(weight: Weight, reps: Int, kind: EquipmentKind, unit: WeightUnit): String {
    val number = weightNumber(weight, kind, unit)
    val load =
        if (isBodyWeightOnly(weight, kind)) number else stringResource(R.string.load, number, unitName(unit))
    return stringResource(R.string.load_and_reps, load, reps)
}

private fun isBodyWeightOnly(weight: Weight, kind: EquipmentKind) =
    kind == EquipmentKind.BodyWeight && weight == Weight.Zero
