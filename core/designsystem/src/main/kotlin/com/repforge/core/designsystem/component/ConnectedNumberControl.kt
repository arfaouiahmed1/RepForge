package com.repforge.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.R
import com.repforge.core.designsystem.token.RepForgeShapes
import com.repforge.core.designsystem.token.RepForgeTypeRoles

private const val DISABLED_ALPHA = 0.38f

/**
 * A value with grouped step buttons on either side (M3 Expressive connected button group), used
 * for load. Pass [onLongPress] to let people type a value; the hint only shows when it is set.
 */
@Composable
fun ConnectedNumberControl(
    value: String,
    unit: String,
    onDecrement: (step: Float) -> Unit,
    onIncrement: (step: Float) -> Unit,
    modifier: Modifier = Modifier,
    smallStep: Float = 2.5f,
    largeStep: Float = 5f,
    onLongPress: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val longPressHint = stringResource(R.string.number_control_long_press_hint)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            modifier = if (onLongPress != null) {
                Modifier
                    .pointerInput(onLongPress) { detectTapGestures(onLongPress = { onLongPress() }) }
                    .semantics(mergeDescendants = true) {
                        onLongClick(label = longPressHint) {
                            onLongPress()
                            true
                        }
                    }
            } else {
                Modifier
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = value, style = RepForgeTypeRoles.MetricLarge, color = colors.onBackground)
            Text(text = unit.uppercase(), style = RepForgeTypeRoles.LabelExpressive, color = colors.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            ControlChip(label = "−${formatStep(largeStep)}", onClick = { onDecrement(largeStep) })
            ControlChip(label = "−${formatStep(smallStep)}", onClick = { onDecrement(smallStep) })
            Spacer(modifier = Modifier.width(6.dp))
            ControlChip(label = "+${formatStep(smallStep)}", onClick = { onIncrement(smallStep) }, emphasized = true)
            ControlChip(label = "+${formatStep(largeStep)}", onClick = { onIncrement(largeStep) }, emphasized = true)
        }
        if (onLongPress != null) {
            Text(
                text = stringResource(R.string.number_control_long_press_hint),
                style = RepForgeTypeRoles.LabelSmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** Reps stepper; never goes below one rep. */
@Composable
fun RepsControl(reps: Int, onRepsChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ControlChip(
            label = "−",
            onClick = { onRepsChange(reps - 1) },
            description = stringResource(R.string.fewer_reps),
            enabled = reps > 1,
        )
        Text(
            text = pluralStringResource(R.plurals.reps_count, reps, reps),
            style = RepForgeTypeRoles.MetricMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        ControlChip(
            label = "+",
            onClick = { onRepsChange(reps + 1) },
            description = stringResource(R.string.more_reps),
        )
    }
}

@Composable
private fun ControlChip(
    label: String,
    onClick: () -> Unit,
    emphasized: Boolean = false,
    description: String? = null,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(RepForgeShapes.Pill)
            .background(if (emphasized) colors.primaryContainer else colors.surfaceContainerHigh)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { description?.let { contentDescription = it } }
            .padding(horizontal = 17.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RepForgeTypeRoles.LabelExpressive,
            color = if (emphasized) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}

internal fun formatStep(step: Float): String = if (step % 1f == 0f) step.toInt().toString() else step.toString()
