package com.repforge.feature.food

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ForgeNumberField
import com.repforge.core.designsystem.component.ForgeTextField
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.parseAmount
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
        SegmentedColumn {
            GramsPer100g(0, stringResource(R.string.food_calories), kcal) { kcal = it }
            GramsPer100g(1, stringResource(R.string.food_protein), protein) { protein = it }
            GramsPer100g(2, stringResource(R.string.food_carbs), carbs) { carbs = it }
            GramsPer100g(3, stringResource(R.string.food_fat), fat) { fat = it }
        }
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
    val per100g = Nutrients(parseAmount(kcal), parseAmount(protein), parseAmount(carbs), parseAmount(fat))
    val isPossible = per100g.isPossiblePer100g()
    Sheet(
        title = stringResource(R.string.food_own),
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(
                text = stringResource(R.string.food_save),
                onClick = {
                    val servingGrams = parseAmount(serving)?.roundToInt()?.takeIf { it > 0 }
                    onSave(Food(id, FoodSource.Custom, name.trim(), start?.brand, per100g, servingGrams))
                    close()
                },
                height = 64.dp,
                enabled = name.isNotBlank() && per100g.kcal != null && isPossible,
            )
        },
    ) {
        ForgeTextField(
            value = name,
            onValueChange = { name = it.take(MAX_NAME) },
            label = stringResource(R.string.food_name),
            imeAction = ImeAction.Next,
        )
        Text(stringResource(R.string.food_per_100))
        SegmentedColumn {
            ForgeNumberField(
                text = kcal,
                onTextChange = { kcal = it },
                label = stringResource(R.string.food_calories),
                unit = stringResource(R.string.food_kcal_unit),
                index = 0,
                count = 4,
                problem = stringResource(R.string.food_too_much_energy, MAX_KCAL_PER_100G)
                    .takeIf { (per100g.kcal ?: 0.0) > MAX_KCAL_PER_100G },
                imeAction = ImeAction.Next,
            )
            GramsPer100g(1, stringResource(R.string.food_protein), protein) { protein = it }
            GramsPer100g(2, stringResource(R.string.food_carbs), carbs) { carbs = it }
            GramsPer100g(3, stringResource(R.string.food_fat), fat) { fat = it }
        }
        if (per100g.macroGrams() > MAX_MACROS_PER_100G) {
            Text(
                text = stringResource(R.string.food_macros_over_100),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ForgeNumberField(
            text = serving,
            onTextChange = { serving = it },
            label = stringResource(R.string.food_serving),
            unit = stringResource(R.string.food_gram_unit),
            supporting = stringResource(R.string.food_serving_hint),
        )
    }
}

@Composable
private fun GramsPer100g(index: Int, label: String, text: String, onChange: (String) -> Unit) {
    ForgeNumberField(
        text = text,
        onTextChange = onChange,
        label = label,
        unit = stringResource(R.string.food_gram_unit),
        index = index,
        count = 4,
        problem = stringResource(R.string.food_too_many_grams).takeIf { (parseAmount(text) ?: 0.0) > GRAMS_PER_100G },
        imeAction = ImeAction.Next,
    )
}

private fun Double?.typed(): String {
    if (this == null) return ""
    return BigDecimal.valueOf(this).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}
