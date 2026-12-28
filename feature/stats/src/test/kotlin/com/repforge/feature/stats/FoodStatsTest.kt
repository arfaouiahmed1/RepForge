package com.repforge.feature.stats

import com.repforge.core.model.FoodSource
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Nutrients
import com.repforge.core.model.Weight
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodStatsTest {
    private val today = LocalDate.of(2026, 12, 25)
    private val firstDay = today.minusDays(6)

    @Test
    fun `today and empty days stay out of the average`() {
        val entries = listOf(
            entry(today.minusDays(3), kcal = 2000.0, protein = 100.0),
            entry(today.minusDays(3), kcal = 500.0, protein = 60.0),
            entry(today.minusDays(1), kcal = 2300.0, protein = 120.0),
            entry(today, kcal = 300.0, protein = 10.0),
        )

        val stats = foodStats(entries, emptyList(), Weight.kg(70.0), firstDay, today)

        assertEquals(7, stats.days.size)
        assertEquals(today, stats.days.last().date)
        assertNull(stats.days.first().kcal)
        assertEquals(2400.0, checkNotNull(stats.averageKcal), 0.01)
        assertEquals(2.0, checkNotNull(stats.proteinPerKg), 0.01)
    }

    @Test
    fun `a day is compared with the target it had`() {
        val targets = listOf(target(today.minusDays(4), protein = 100), target(today.minusDays(1), protein = 150))
        val entries = listOf(
            entry(today.minusDays(5), kcal = 2000.0, protein = 300.0),
            entry(today.minusDays(3), kcal = 2000.0, protein = 120.0),
            entry(today.minusDays(1), kcal = 2000.0, protein = 120.0),
        )

        val stats = foodStats(entries, targets, bodyWeight = null, firstDay, today)

        assertEquals(2, stats.daysWithTarget)
        assertEquals(1, stats.daysOnProtein)
        assertEquals(150, stats.target?.protein)
        assertNull(stats.proteinPerKg)
    }

    @Test
    fun `a day inside the calorie band is on target`() {
        val targets = listOf(target(today.minusDays(6), protein = 0))
        val entries = listOf(2374.0, 2375.0, 2625.0, 2626.0).mapIndexed { index, kcal ->
            entry(today.minusDays(index + 1L), kcal, protein = 100.0)
        }

        val stats = foodStats(entries, targets, bodyWeight = null, firstDay, today)

        assertEquals(4, stats.daysWithTarget)
        assertEquals(2, stats.daysOnKcal)
        assertEquals("Protein is not tracked", 0, stats.daysWithProtein)
    }

    @Test
    fun `there is no average on the first day`() {
        val stats = foodStats(listOf(entry(today, 900.0, 40.0)), emptyList(), null, firstDay, today)

        assertNull(stats.averageKcal)
    }

    @Test
    fun `counts days with unknown calories`() {
        val unknown = MealEntry(
            id = "u",
            date = today.minusDays(1),
            meal = Meal.Lunch,
            foodId = "2",
            source = FoodSource.OpenFoodFacts,
            name = "Mystery bar",
            grams = 50,
            nutrients = Nutrients(kcal = null, protein = 10.0, carbs = null, fat = null),
        )

        val stats = foodStats(listOf(unknown), emptyList(), null, firstDay, today)

        assertEquals(1, stats.unknownKcalDays)
    }

    @Test
    fun `sums carbs and fat when present and keeps them null when missing`() {
        val entries = listOf(
            MealEntry(
                id = "m1",
                date = today,
                meal = Meal.Breakfast,
                foodId = "1",
                source = FoodSource.Usda,
                name = "Oats",
                grams = 50,
                nutrients = Nutrients(kcal = 190.0, protein = 6.0, carbs = 33.0, fat = 3.5),
            ),
            MealEntry(
                id = "m2",
                date = today,
                meal = Meal.Lunch,
                foodId = "2",
                source = FoodSource.Usda,
                name = "Rice",
                grams = 100,
                nutrients = Nutrients(kcal = 130.0, protein = 2.5, carbs = 28.0, fat = null),
            ),
            entry(today.minusDays(1), kcal = 400.0, protein = 30.0),
        )

        val stats = foodStats(entries, emptyList(), null, firstDay, today)
        val todayStats = stats.days.last()

        assertEquals(61.0, checkNotNull(todayStats.carbs), 0.01)
        assertEquals(3.5, checkNotNull(todayStats.fat), 0.01)
        assertNull(stats.days.first().carbs)
        assertNull(stats.days.first().fat)
    }

    private fun target(from: LocalDate, protein: Int) = FoodTarget(from, kcal = 2500, protein, carbs = 300, fat = 80)

    private fun entry(date: LocalDate, kcal: Double, protein: Double) = MealEntry(
        id = "$date-$kcal",
        date = date,
        meal = Meal.Lunch,
        foodId = "1",
        source = FoodSource.Usda,
        name = "Rice",
        grams = 100,
        nutrients = Nutrients(kcal, protein, carbs = 0.0, fat = 0.0),
    )
}
