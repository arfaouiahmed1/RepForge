package com.repforge.core.model

import kotlin.math.roundToInt

enum class WeightUnit(val grams: Double) {
    Kilograms(1000.0),
    Pounds(453.59237),
}

/** A load in whole grams, so sums of plates are exact. The unit is only a way to show it. */
@JvmInline
value class Weight(val grams: Int) : Comparable<Weight> {
    operator fun plus(other: Weight) = Weight(grams + other.grams)

    operator fun minus(other: Weight) = Weight(grams - other.grams)

    operator fun times(count: Int) = Weight(grams * count)

    override fun compareTo(other: Weight) = grams.compareTo(other.grams)

    /** The value in [unit], rounded to hundredths: 20,412 g is 45 lb, not 45.0008. */
    fun value(unit: WeightUnit): Double = (grams / unit.grams * 100).roundToInt() / 100.0

    companion object {
        val Zero = Weight(0)

        fun of(value: Double, unit: WeightUnit) = Weight((value * unit.grams).roundToInt())

        fun kg(value: Double) = of(value, WeightUnit.Kilograms)
    }
}
