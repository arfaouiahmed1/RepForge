package com.repforge.feature.food

import com.repforge.core.model.Weight
import kotlin.math.roundToInt

private const val KCAL_PER_GRAM_PROTEIN = 4
private const val KCAL_PER_GRAM_CARBS = 4
private const val KCAL_PER_GRAM_FAT = 9

/** What the lifter aims for in grams. A number that is not set yet counts as nothing. */
internal data class MacroGrams(val protein: Int, val carbs: Int, val fat: Int) {
    val proteinKcal: Int get() = protein * KCAL_PER_GRAM_PROTEIN
    val carbsKcal: Int get() = carbs * KCAL_PER_GRAM_CARBS
    val fatKcal: Int get() = fat * KCAL_PER_GRAM_FAT
    val kcal: Int get() = proteinKcal + carbsKcal + fatKcal
}

/** The carbs that fill [kcal] up after protein and fat, or none when those are too much already. */
internal fun carbsFor(kcal: Int, protein: Int, fat: Int): Int {
    val left = kcal - MacroGrams(protein, carbs = 0, fat).kcal
    return (left.coerceAtLeast(0) / KCAL_PER_GRAM_CARBS.toDouble()).roundToInt()
}

/** Whole grams cannot meet every calorie number exactly. */
internal fun isFilledBy(kcal: Int, macros: MacroGrams): Boolean =
    kcal - macros.kcal in -KCAL_PER_GRAM_CARBS..KCAL_PER_GRAM_CARBS

internal fun perKilogram(grams: Int, bodyWeight: Weight): Double = grams / bodyWeight.kilograms

/** Where the plus button starts for a lifter of [bodyWeight], in steps of [step]. */
internal fun startingGrams(perKilogram: Double, bodyWeight: Weight?, step: Int): Int {
    val kilograms = bodyWeight?.kilograms ?: TYPICAL_KILOGRAMS
    return (perKilogram * kilograms / step).roundToInt() * step
}

private const val TYPICAL_KILOGRAMS = 75.0
private val Weight.kilograms: Double get() = grams / 1000.0
