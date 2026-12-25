package com.repforge.feature.food

import com.repforge.core.model.Meal
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class MealTimeTest {
    @Test
    fun `breakfast runs from midnight until eleven`() {
        assertEquals(Meal.Breakfast, mealAt(LocalTime.MIDNIGHT))
        assertEquals(Meal.Breakfast, mealAt(LocalTime.of(10, 59, 59)))
    }

    @Test
    fun `lunch runs from eleven until three`() {
        assertEquals(Meal.Lunch, mealAt(LocalTime.of(11, 0)))
        assertEquals(Meal.Lunch, mealAt(LocalTime.of(14, 59, 59)))
    }

    @Test
    fun `afternoon snacks run from three until six`() {
        assertEquals(Meal.Snacks, mealAt(LocalTime.of(15, 0)))
        assertEquals(Meal.Snacks, mealAt(LocalTime.of(17, 59, 59)))
    }

    @Test
    fun `dinner runs from six until ten`() {
        assertEquals(Meal.Dinner, mealAt(LocalTime.of(18, 0)))
        assertEquals(Meal.Dinner, mealAt(LocalTime.of(21, 59, 59)))
    }

    @Test
    fun `late night food is logged as snacks from ten until midnight`() {
        assertEquals(Meal.Snacks, mealAt(LocalTime.of(22, 0)))
        assertEquals(Meal.Snacks, mealAt(LocalTime.of(23, 59, 59)))
        assertEquals(Meal.Snacks, mealAt(LocalTime.MAX))
    }
}
