package com.repforge.core.designsystem.component

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.R
import com.repforge.core.designsystem.token.RepForgeTypeRoles
import kotlin.math.abs

/**
 * A value with a row of step buttons in an expressive button group (a press widens one), used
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
        ButtonGroup(overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(it) }) {
            listOf(-largeStep, -smallStep, smallStep, largeStep).forEach { step ->
                val label = (if (step < 0) "−" else "+") + formatStep(abs(step))
                val apply = { if (step < 0) onDecrement(-step) else onIncrement(step) }
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = apply,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.animateWidth(interactionSource),
                            interactionSource = interactionSource,
                        ) { Text(label) }
                    },
                    menuContent = { menu ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                apply()
                                menu.dismiss()
                            },
                        )
                    },
                )
            }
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
    val fewer = stringResource(R.string.fewer_reps)
    val more = stringResource(R.string.more_reps)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilledTonalIconButton(
            onClick = { onRepsChange(reps - 1) },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.semantics { contentDescription = fewer },
            enabled = reps > 1,
        ) { Text("−", style = MaterialTheme.typography.titleLargeEmphasized) }
        Text(
            text = pluralStringResource(R.plurals.reps_count, reps, reps),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        FilledTonalIconButton(
            onClick = { onRepsChange(reps + 1) },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.semantics { contentDescription = more },
        ) { Text("+", style = MaterialTheme.typography.titleLargeEmphasized) }
    }
}

internal fun formatStep(step: Float): String = if (step % 1f == 0f) step.toInt().toString() else step.toString()
