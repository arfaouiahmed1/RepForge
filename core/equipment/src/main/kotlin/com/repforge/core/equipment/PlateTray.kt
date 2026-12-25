package com.repforge.core.equipment

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format

/** The plates in the gym, as discs. Tapping one adds it to both sides of the bar. */
@Composable
fun PlateTray(plates: List<Weight>, unit: WeightUnit, onAdd: (Weight) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceBright,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            plates.forEach { plate ->
                PlateDisc(
                    plate = plate,
                    unit = unit,
                    onClick = { onAdd(plate) },
                    onClickLabel = stringResource(R.string.add_plate, plate.format(unit), unitName(unit)),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PlateDisc(
    plate: Weight,
    unit: WeightUnit,
    onClick: () -> Unit,
    onClickLabel: String,
    modifier: Modifier = Modifier,
) {
    val disc = discFor(plate, RepForgeTheme.colors)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(disc.color, CircleShape)
                .then(if (disc.color == Color.White) Modifier.border(2.dp, disc.ink, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = plate.format(unit),
                modifier = Modifier.describedAs(onClickLabel),
                color = disc.ink,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}
