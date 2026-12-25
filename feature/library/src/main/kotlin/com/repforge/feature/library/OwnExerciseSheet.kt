package com.repforge.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.equipment.kindName
import com.repforge.core.equipment.muscleName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.Exercise
import com.repforge.core.model.Muscle
import java.util.UUID

private const val MAX_NAME = 40
private const val DEFAULT_REST_SECONDS = 90

/** Makes an own exercise, or changes [exercise]. */
@Composable
internal fun OwnExerciseSheet(exercise: Exercise?, onSave: (Exercise) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(exercise?.name.orEmpty()) }
    var kind by rememberSaveable { mutableStateOf(exercise?.kind ?: EquipmentKind.Barbell) }
    var muscle by rememberSaveable { mutableStateOf(exercise?.muscle) }
    var helpers by rememberSaveable { mutableStateOf(exercise?.helpers.orEmpty().toList()) }
    var steps by rememberSaveable { mutableStateOf(exercise?.cues.orEmpty().joinToString("\n")) }
    val title = stringResource(if (exercise == null) R.string.library_new else R.string.library_change)
    Sheet(title = title, onDismiss = onDismiss) { close ->
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(MAX_NAME) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.library_name)) },
            singleLine = true,
        )
        ChoiceRow(EquipmentKind.entries, selected = kind, onSelect = { kind = it }, label = { kindName(it) })
        Text(stringResource(R.string.library_main_muscle), style = MaterialTheme.typography.titleMedium)
        MuscleChips(selected = listOfNotNull(muscle)) {
            muscle = it
            helpers = helpers - it
        }
        Text(stringResource(R.string.library_also_works), style = MaterialTheme.typography.titleMedium)
        MuscleChips(selected = helpers) {
            if (it != muscle) helpers = if (it in helpers) helpers - it else helpers + it
        }
        OutlinedTextField(
            value = steps,
            onValueChange = { steps = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.library_steps)) },
            minLines = 3,
        )
        val chosen = muscle
        ActionButton(
            text = stringResource(R.string.library_save),
            onClick = {
                if (chosen != null) {
                    onSave(
                        Exercise(
                            id = exercise?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            kind = kind,
                            muscle = chosen,
                            helpers = helpers.toSet(),
                            restSeconds = exercise?.restSeconds ?: DEFAULT_REST_SECONDS,
                            cues = steps.lines().map { it.trim() }.filter { it.isNotEmpty() },
                            isOwn = true,
                        ),
                    )
                }
                close()
            },
            height = 64.dp,
            enabled = name.isNotBlank() && chosen != null,
        )
    }
}

@Composable
private fun MuscleChips(selected: List<Muscle>, onClick: (Muscle) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Muscle.entries.forEach { muscle ->
            FilterChip(
                selected = muscle in selected,
                onClick = { onClick(muscle) },
                label = { Text(muscleName(muscle)) },
            )
        }
    }
}
