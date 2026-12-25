package com.repforge.feature.food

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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Nutrients
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

private const val MAX_NAME = 80

@Composable
internal fun TargetSheet(
    target: FoodTarget?,
    onSave: (kcal: Int, protein: Int, carbs: Int, fat: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var kcal by rememberSaveable { mutableStateOf(target?.kcal?.toString().orEmpty()) }
    var protein by rememberSaveable { mutableStateOf(target?.protein?.toString().orEmpty()) }
    var carbs by rememberSaveable { mutableStateOf(target?.carbs?.toString().orEmpty()) }
    var fat by rememberSaveable { mutableStateOf(target?.fat?.toString().orEmpty()) }
    val numbers = listOf(kcal, protein, carbs, fat).map { parseAmount(it)?.roundToInt() }
    Sheet(title = stringResource(R.string.food_target), onDismiss = onDismiss) { close ->
        Text(stringResource(R.string.food_target_hint))
        AmountField(kcal, { kcal = it }, stringResource(R.string.food_calories), R.string.food_kcal_unit)
        AmountField(protein, { protein = it }, stringResource(R.string.food_protein))
        AmountField(carbs, { carbs = it }, stringResource(R.string.food_carbs))
        AmountField(fat, { fat = it }, stringResource(R.string.food_fat), isLast = true)
        ActionButton(
            text = stringResource(R.string.food_save),
            onClick = {
                val (energy, proteinGrams, carbGrams, fatGrams) = numbers.map { it ?: 0 }
                onSave(energy, proteinGrams, carbGrams, fatGrams)
                close()
            },
            height = 64.dp,
            enabled = numbers.all { it != null } && numbers.first() != 0,
        )
    }
}

/**
 * Makes or completes an own food. [start] fills the fields in; the result is saved under [id], which is
 * the barcode when there is one, so the next scan finds it.
 */
@Composable
internal fun OwnFoodSheet(start: Food?, id: String, onSave: (Food) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(start?.name.orEmpty()) }
    var kcal by rememberSaveable { mutableStateOf(start?.per100g?.kcal.typed()) }
    var protein by rememberSaveable { mutableStateOf(start?.per100g?.protein.typed()) }
    var carbs by rememberSaveable { mutableStateOf(start?.per100g?.carbs.typed()) }
    var fat by rememberSaveable { mutableStateOf(start?.per100g?.fat.typed()) }
    var serving by rememberSaveable { mutableStateOf(start?.servingGrams?.toString().orEmpty()) }
    val fields = listOf(kcal, protein, carbs, fat, serving)
    Sheet(title = stringResource(R.string.food_own), onDismiss = onDismiss) { close ->
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(MAX_NAME) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.food_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        Text(stringResource(R.string.food_per_100))
        AmountField(kcal, { kcal = it }, stringResource(R.string.food_calories), R.string.food_kcal_unit)
        AmountField(protein, { protein = it }, stringResource(R.string.food_protein))
        AmountField(carbs, { carbs = it }, stringResource(R.string.food_carbs))
        AmountField(fat, { fat = it }, stringResource(R.string.food_fat))
        AmountField(serving, { serving = it }, stringResource(R.string.food_serving), isLast = true)
        ActionButton(
            text = stringResource(R.string.food_save),
            onClick = {
                val nutrients = Nutrients(parseAmount(kcal), parseAmount(protein), parseAmount(carbs), parseAmount(fat))
                val servingGrams = parseAmount(serving)?.roundToInt()?.takeIf { it > 0 }
                onSave(Food(id, FoodSource.Custom, name.trim(), start?.brand, nutrients, servingGrams))
                close()
            },
            height = 64.dp,
            enabled = name.isNotBlank() && kcal.isNotBlank() && fields.all { it.isBlank() || parseAmount(it) != null },
        )
    }
}

@Composable
private fun AmountField(
    text: String,
    onChange: (String) -> Unit,
    label: String,
    unit: Int = R.string.food_gram_unit,
    isLast: Boolean = false,
) {
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        suffix = { Text(stringResource(unit)) },
        isError = text.isNotBlank() && parseAmount(text) == null,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        ),
        singleLine = true,
    )
}

private fun Double?.typed(): String {
    if (this == null) return ""
    return BigDecimal.valueOf(this).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}
