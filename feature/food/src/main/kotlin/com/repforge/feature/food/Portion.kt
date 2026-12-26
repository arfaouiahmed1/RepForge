package com.repforge.feature.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.Sheet
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Nutrients

private const val DEFAULT_GRAMS = 100
private const val GRAMS_STEP = 10
private const val MAX_DIGITS = 4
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
        GramsField(grams, onChange)
    }
}

/** Minus, a weight that can also be typed, plus. */
@Composable
private fun GramsField(text: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    val label = stringResource(R.string.food_weight)
    val grams = text.toIntOrNull() ?: 0
    val ink = LocalContentColor.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RoundIconButton(
            icon = RepForgeIcons.Minus,
            contentDescription = stringResource(R.string.food_less),
            onClick = { onChange((grams - GRAMS_STEP).coerceAtLeast(1).toString()) },
            enabled = grams > 1,
        )
        BasicTextField(
            value = text,
            onValueChange = { typed -> onChange(typed.filter { it in '0'..'9' }.take(MAX_DIGITS)) },
            modifier = Modifier
                // Wide enough for four digits at every text size.
                .width(with(LocalDensity.current) { 72.sp.toDp() })
                .background(ink.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .heightIn(min = 48.dp)
                .wrapContentHeight()
                .semantics { contentDescription = label },
            textStyle = MaterialTheme.typography.titleLarge.copy(color = ink, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            singleLine = true,
            cursorBrush = SolidColor(ink),
        )
        Text(text = stringResource(R.string.food_gram_unit), style = MaterialTheme.typography.titleMedium)
        RoundIconButton(
            icon = RepForgeIcons.Plus,
            contentDescription = stringResource(R.string.food_more),
            onClick = { onChange(oneStepMore(grams).toString()) },
            enabled = grams < MAX_GRAMS,
        )
    }
}

@Composable
internal fun EntrySheet(entry: MealEntry, onSave: (Int) -> Unit, onRemove: () -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable(entry.id) { mutableStateOf(entry.grams.toString()) }
    val grams = text.toIntOrNull() ?: 0
    val nutrients = entry.nutrients.rescaled(from = entry.grams, to = grams)
    Sheet(title = entry.name, onDismiss = onDismiss) { close ->
        KcalAndGrams(nutrients.kcal, text, onChange = { text = it })
        Text(macrosText(nutrients))
        ActionButton(
            text = stringResource(R.string.food_save),
            onClick = {
                onSave(grams)
                close()
            },
            height = 64.dp,
            enabled = grams > 0,
        )
        TextButton(
            onClick = {
                onRemove()
                close()
            },
        ) { Text(stringResource(R.string.food_remove)) }
    }
}

internal fun oneStepMore(grams: Int): Int = (grams + GRAMS_STEP).coerceAtMost(MAX_GRAMS)

private fun Nutrients.rescaled(from: Int, to: Int): Nutrients {
    fun scaled(value: Double?) = value?.let { it * to / from }
    return Nutrients(scaled(kcal), scaled(protein), scaled(carbs), scaled(fat))
}
