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

/** Pure fat has the most energy, 9 kcal a gram. */
internal const val MAX_KCAL_PER_100G = 900
internal const val GRAMS_PER_100G = 100.0

/** Labels round each number up on its own, so their sum may pass 100 a little. */
internal const val MAX_MACROS_PER_100G = 102.0

/** False for numbers that no label can say, such as those of a whole packet. */
internal fun Nutrients.isPossiblePer100g(): Boolean = (kcal ?: 0.0) <= MAX_KCAL_PER_100G &&
    listOfNotNull(protein, carbs, fat).all { it <= GRAMS_PER_100G } &&
    macroGrams() <= MAX_MACROS_PER_100G

internal fun Nutrients.macroGrams(): Double = listOfNotNull(protein, carbs, fat).sum()
