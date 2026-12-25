package com.repforge.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.token.RepForgeShapes
import com.repforge.core.designsystem.token.RepForgeTypeRoles
import java.util.Locale

/** Session header: workout name, position such as "03 / 07", and wavy progress through it. */
@Composable
fun WorkoutToolbar(title: String, current: Int, total: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clip(RepForgeShapes.MetricSmall)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = String.format(Locale.ROOT, "%02d / %02d", current, total),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearWavyProgressIndicator(
            progress = { if (total > 0) current.toFloat() / total else 0f },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** One logged or planned set: index, load, reps and reps in reserve. */
@Composable
fun SetRow(index: Int, load: String, reps: String, rir: String, isCompleted: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val textColor = if (isCompleted) colors.onSecondaryContainer else colors.onSurface
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clip(RepForgeShapes.MetricSmall)
            .background(if (isCompleted) colors.secondaryContainer else colors.surfaceContainer)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (isCompleted) "✓ $index" else "$index",
            style = RepForgeTypeRoles.LabelExpressive,
            color = textColor,
        )
        Text(text = load, style = RepForgeTypeRoles.BodySupport, color = textColor)
        Text(text = reps, style = RepForgeTypeRoles.BodySupport, color = textColor)
        Text(text = rir, style = RepForgeTypeRoles.BodySupport, color = textColor)
    }
}
