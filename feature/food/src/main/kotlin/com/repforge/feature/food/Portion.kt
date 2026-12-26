package com.repforge.feature.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ChoiceRow
import com.repforge.core.designsystem.component.NumberStepper
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Nutrients

private const val DEFAULT_GRAMS = 100
private const val GRAMS_STEP = 10
private const val MAX_GRAMS = 9_999

/** The food about to be logged, with its numbers for the chosen weight. */
@Composable
internal fun PortionTile(
    food: Food,
    addLabel: String,
    onAdd: (grams: Int) -> Unit,
    modifier: Modifier = Modifier,
    onFillIn: (() -> Unit)? = null,
) {
    var text by rememberSaveable(food.source, food.id) {
        mutableStateOf((food.servingGrams ?: DEFAULT_GRAMS).toString())
    }
    val grams = text.toIntOrNull() ?: 0
    val nutrients = food.per100g.forGrams(grams)
    Tile(color = RepForgeTheme.colors.accent, modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = food.name, style = MaterialTheme.typography.titleLarge)
            food.brand?.let { Text(it) }
            Text(text = macrosText(nutrients), style = MaterialTheme.typography.bodyMedium)
            food.servingGrams?.takeIf { it != DEFAULT_GRAMS }?.let { serving ->
                ChoiceRow(
                    options = listOf(serving, DEFAULT_GRAMS),
                    selected = grams,
                    onSelect = { text = it.toString() },
                    label = {
                        if (it == serving) {
                            stringResource(R.string.food_one_serving, serving)
                        } else {
                            stringResource(R.string.food_grams, it)
                        }
                    },
                    selectedContainerColor = RepForgeTheme.colors.onBlock,
                    selectedContentColor = RepForgeTheme.colors.onHero,
                )
            }
            KcalAndGrams(nutrients.kcal, text, onChange = { text = it })
            if (food.source == FoodSource.OpenFoodFacts) {
                Text(stringResource(R.string.food_from_off), style = MaterialTheme.typography.bodySmall)
            }
            if (!food.per100g.isComplete && onFillIn != null) {
                TextButton(onClick = onFillIn) {
                    Text(stringResource(R.string.food_fill_in), color = LocalContentColor.current)
                }
            }
            ActionButton(
                text = addLabel,
                onClick = { onAdd(grams) },
                height = 64.dp,
                containerColor = RepForgeTheme.colors.onBlock,
                contentColor = RepForgeTheme.colors.onHero,
                enabled = grams > 0,
            )
        }
    }
}

/** On one line, or on two where that is too narrow. */
@Composable
private fun KcalAndGrams(kcal: Double?, grams: String, onChange: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = kcalText(kcal), style = MaterialTheme.typography.headlineMedium)
        NumberStepper(
            text = grams,
            onTextChange = onChange,
            label = stringResource(R.string.food_weight),
            lessLabel = stringResource(R.string.food_less),
            moreLabel = stringResource(R.string.food_more),
            step = GRAMS_STEP,
            range = 1..MAX_GRAMS,
            unit = stringResource(R.string.food_gram_unit),
        )
    }
}

@Composable
internal fun EntrySheet(entry: MealEntry, onSave: (Int) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable(entry.id) { mutableStateOf(entry.grams.toString()) }
    val grams = text.toIntOrNull() ?: 0
    val nutrients = entry.nutrients.rescaled(from = entry.grams, to = grams)
    Sheet(
        title = entry.name,
        onDismiss = onDismiss,
        action = { close ->
            ActionButton(
                text = stringResource(R.string.food_save),
                onClick = {
                    onSave(grams)
                    close()
                },
                height = 64.dp,
                enabled = grams > 0,
            )
        },
    ) { close ->
        KcalAndGrams(nutrients.kcal, text, onChange = { text = it })
        Text(macrosText(nutrients))
        TextButton(
            onClick = {
                onRemove()
                close()
            },
        ) { Text(stringResource(R.string.food_remove)) }
    }
}

private fun Nutrients.rescaled(from: Int, to: Int): Nutrients {
    fun scaled(value: Double?) = value?.let { it * to / from }
    return Nutrients(scaled(kcal), scaled(protein), scaled(carbs), scaled(fat))
}
