package com.repforge.core.equipment

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Gym
import com.repforge.core.model.Weight

/** A small, silent drawing for list rows. The row's text already says the weight. */
@Composable
fun EquipmentThumbnail(
    kind: EquipmentKind,
    weight: Weight,
    perSide: List<Weight>,
    gym: Gym,
    modifier: Modifier = Modifier,
) {
    val colors = RepForgeTheme.colors
    Canvas(
        modifier
            .size(width = 96.dp, height = 48.dp)
            .clearAndSetSemantics {},
    ) {
        when (kind) {
            EquipmentKind.Barbell -> drawSmallBarbell(perSide, colors)
            EquipmentKind.Dumbbell -> drawSmallDumbbell(weight, colors)
            EquipmentKind.Stack -> drawSmallStack(weight, gym, colors)
            EquipmentKind.BodyWeight -> drawSmallPullUpBar(weight, colors)
        }
    }
}
