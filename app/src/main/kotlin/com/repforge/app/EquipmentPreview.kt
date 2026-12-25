package com.repforge.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.equipment.Barbell
import com.repforge.core.equipment.Dumbbell
import com.repforge.core.equipment.PlateTray
import com.repforge.core.equipment.PullUpBar
import com.repforge.core.equipment.WeightStack
import com.repforge.core.model.Gym
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

private val PlateSizes = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25).map(Weight::kg)
private val StackGym = Gym(
    bar = Weight.kg(20.0),
    plates = emptyList(),
    dumbbells = emptyList(),
    stackStep = Weight.kg(5.0),
    stackMax = Weight.kg(100.0),
    stackAddOn = Weight.kg(2.5),
)

/** Stands in for the app until the session screens replace it. */
@Composable
internal fun EquipmentPreview() {
    val unit = WeightUnit.Kilograms
    var perSide by remember { mutableStateOf(listOf(25.0, 5.0, 1.25).map(Weight::kg)) }
    var stack by remember { mutableStateOf(Weight.kg(27.5)) }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        val drawing = Modifier
            .fillMaxWidth()
            .height(220.dp)
        BigNumber(text = (Weight(perSide.sumOf { it.grams }) * 2 + StackGym.bar).format(unit), maxSize = 86.sp)
        Barbell(
            perSide = perSide,
            unit = unit,
            onRemove = { index -> perSide = perSide.filterIndexed { i, _ -> i != index } },
            modifier = drawing,
        )
        PlateTray(plates = PlateSizes, unit = unit, onAdd = { perSide = (perSide + it).sortedDescending() })
        WeightStack(
            weight = stack,
            gym = StackGym,
            unit = unit,
            contentDescription = stack.format(unit),
            onPin = { stack = it },
            modifier = drawing.height(320.dp),
        )
        Dumbbell(weight = Weight.kg(30.0), unit = unit, contentDescription = "30", modifier = drawing)
        PullUpBar(added = Weight.kg(10.0), unit = unit, contentDescription = "10", modifier = drawing)
    }
}
