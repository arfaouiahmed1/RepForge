package com.repforge.feature.food

import com.repforge.core.model.Meal
import java.time.LocalTime

private val LunchFrom = LocalTime.of(11, 0)
private val SnackFrom = LocalTime.of(15, 0)
private val DinnerFrom = LocalTime.of(18, 0)
private val NightFrom = LocalTime.of(22, 0)

/** The meal most likely meant when food is added at [time] without saying which. */
internal fun mealAt(time: LocalTime): Meal = when {
    time < LunchFrom -> Meal.Breakfast
    time < SnackFrom -> Meal.Lunch
    time < DinnerFrom -> Meal.Snacks
    time < NightFrom -> Meal.Dinner
    else -> Meal.Snacks
}
