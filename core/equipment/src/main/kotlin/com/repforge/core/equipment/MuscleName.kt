package com.repforge.core.equipment

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Muscle

@Composable
fun muscleName(muscle: Muscle): String = stringResource(
    when (muscle) {
        Muscle.Chest -> R.string.muscle_chest
        Muscle.UpperChest -> R.string.muscle_upper_chest
        Muscle.Shoulders -> R.string.muscle_shoulders
        Muscle.SideDelts -> R.string.muscle_side_delts
        Muscle.Triceps -> R.string.muscle_triceps
        Muscle.Biceps -> R.string.muscle_biceps
        Muscle.Forearms -> R.string.muscle_forearms
        Muscle.Back -> R.string.muscle_back
        Muscle.UpperBack -> R.string.muscle_upper_back
        Muscle.Lats -> R.string.muscle_lats
        Muscle.LowerBack -> R.string.muscle_lower_back
        Muscle.Glutes -> R.string.muscle_glutes
        Muscle.Quads -> R.string.muscle_quads
        Muscle.Hamstrings -> R.string.muscle_hamstrings
        Muscle.Calves -> R.string.muscle_calves
    },
)

@Composable
fun kindName(kind: EquipmentKind): String = stringResource(
    when (kind) {
        EquipmentKind.Barbell -> R.string.kind_barbell
        EquipmentKind.Dumbbell -> R.string.kind_dumbbell
        EquipmentKind.Stack -> R.string.kind_stack
        EquipmentKind.BodyWeight -> R.string.kind_body_weight
    },
)
