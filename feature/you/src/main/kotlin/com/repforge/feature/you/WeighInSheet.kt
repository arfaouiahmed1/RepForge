package com.repforge.feature.you

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.equipment.unitName
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit

private const val MAX_BODY_WEIGHT = 1000.0

@Composable
internal fun WeighInSheet(unit: WeightUnit, onSave: (Weight) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val value = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it < MAX_BODY_WEIGHT }
    Sheet(title = stringResource(R.string.you_log_weight), onDismiss = onDismiss) { close ->
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.you_body_weight)) },
            suffix = { Text(unitName(unit)) },
            isError = text.isNotBlank() && value == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )
        ActionButton(
            text = stringResource(R.string.you_save),
            onClick = {
                if (value != null) onSave(Weight.of(value, unit))
                close()
            },
            height = 64.dp,
            enabled = value != null,
        )
    }
}
