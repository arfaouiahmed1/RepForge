package com.repforge.feature.food

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.repforge.core.model.Meal
import com.repforge.core.model.Nutrients
import java.text.NumberFormat
import kotlin.math.roundToInt

@Composable
internal fun mealName(meal: Meal): String = stringResource(
    when (meal) {
        Meal.Breakfast -> R.string.food_breakfast
        Meal.Lunch -> R.string.food_lunch
        Meal.Dinner -> R.string.food_dinner
        Meal.Snacks -> R.string.food_snacks
    },
)

/** Unknown is not zero, so it gets words instead of a number. */
@Composable
internal fun kcalText(kcal: Double?): String = when (kcal) {
    null -> stringResource(R.string.food_kcal_unknown)
    else -> stringResource(R.string.food_kcal, kcal.roundToInt())
}

@Composable
internal fun macrosText(nutrients: Nutrients): String = stringResource(
    R.string.food_macros,
    grams(nutrients.protein),
    grams(nutrients.carbs),
    grams(nutrients.fat),
)

@Composable
private fun grams(value: Double?): String {
    if (value == null) return stringResource(R.string.food_unknown)
    val format = NumberFormat.getNumberInstance(LocalLocale.current.platformLocale).apply { maximumFractionDigits = 1 }
    return format.format(value)
}

internal fun Nutrients.forGrams(grams: Int): Nutrients {
    fun scaled(per100g: Double?) = per100g?.let { it * grams / 100 }
    return Nutrients(scaled(kcal), scaled(protein), scaled(carbs), scaled(fat))
}

/** What was typed, with a comma or a point, or null when it is no usable amount. */
internal fun parseAmount(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 && it < MAX_AMOUNT }

private const val MAX_AMOUNT = 100_000.0
