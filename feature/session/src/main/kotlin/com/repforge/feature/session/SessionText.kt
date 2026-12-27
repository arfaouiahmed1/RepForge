package com.repforge.feature.session

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.repforge.core.equipment.setText
import com.repforge.core.equipment.unitName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.WeightUnit

/** "80 kg × 8" */
@Composable
internal fun PastSet.text(unit: WeightUnit): String = setText(weight, reps, unit)

/** "kg", "kg each" for a pair of dumbbells, or "kg added" on a belt. */
@Composable
internal fun weightUnitText(kind: EquipmentKind, unit: WeightUnit, isOneDumbbell: Boolean): String {
    val name = unitName(unit)
    return when (kind) {
        EquipmentKind.Barbell, EquipmentKind.Stack -> name

        EquipmentKind.Dumbbell ->
            if (isOneDumbbell) name else stringResource(R.string.session_unit_each, name)

        EquipmentKind.BodyWeight -> stringResource(R.string.session_unit_added, name)
    }
}

/** What a screen reader says for the rep ball. */
@Composable
internal fun ballText(reps: Int, setsDone: Int, sets: Int): String =
    stringResource(R.string.session_ball, pluralStringResource(R.plurals.session_reps, reps, reps), setsDone, sets)
