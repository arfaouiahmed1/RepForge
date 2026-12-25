package com.repforge.core.equipment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.pressScale
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

/** More plates than this go on two rows. */
private const val ONE_ROW = 4

private val FaceSize = 70.dp

/** The plates in the gym, lying in a tray. Tapping one adds it to both sides of the bar. */
@Composable
fun PlateTray(plates: List<Weight>, unit: WeightUnit, onAdd: (Weight) -> Unit, modifier: Modifier = Modifier) {
    val rows = if (plates.size > ONE_ROW) plates.chunked((plates.size + 1) / 2) else listOf(plates)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    row.forEach { plate -> TrayPlate(plate, unit, { onAdd(plate) }, Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun TrayPlate(plate: Weight, unit: WeightUnit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.add_plate, plate.format(unit), unitName(unit))
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    // Rows of small plates are lower, but never lower than a finger needs.
    val height = (FaceSize * (0.5f + 0.5f * discFor(plate).height)).coerceAtLeast(52.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactions,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        PlateFace(plate, unit, FaceSize, Modifier.scale(pressScale(isPressed)))
    }
}
