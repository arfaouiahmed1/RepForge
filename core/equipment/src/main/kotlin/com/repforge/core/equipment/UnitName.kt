package com.repforge.core.equipment

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.repforge.core.model.WeightUnit

/** "kg" or "lb". */
@Composable
fun unitName(unit: WeightUnit): String = stringResource(
    when (unit) {
        WeightUnit.Kilograms -> R.string.unit_kg
        WeightUnit.Pounds -> R.string.unit_lb
    },
)
