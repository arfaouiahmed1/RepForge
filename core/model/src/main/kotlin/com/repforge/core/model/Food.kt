package com.repforge.core.model

import java.time.LocalDate

/** Energy in kcal, the rest in grams. Null means the source does not say, which is not zero. */
data class Nutrients(val kcal: Double?, val protein: Double?, val carbs: Double?, val fat: Double?) {
    val isComplete: Boolean get() = kcal != null && protein != null && carbs != null && fat != null
}

enum class FoodSource { Usda, OpenFoodFacts, Custom }

data class Food(
    /** Unique within [source]; the barcode for Open Food Facts. */
    val id: String,
    val source: FoodSource,
    val name: String,
    val brand: String?,
    val per100g: Nutrients,
    val servingGrams: Int?,
)

enum class Meal { Breakfast, Lunch, Dinner, Snacks }

/** The name and numbers are copied from the food, so correcting a food leaves old days alone. */
data class MealEntry(
    val id: String,
    val date: LocalDate,
    val meal: Meal,
    val foodId: String,
    val source: FoodSource,
    val name: String,
    val grams: Int,
    /** For [grams], not per 100 g. */
    val nutrients: Nutrients,
)

data class FoodTarget(val validFrom: LocalDate, val kcal: Int, val protein: Int, val carbs: Int, val fat: Int)
