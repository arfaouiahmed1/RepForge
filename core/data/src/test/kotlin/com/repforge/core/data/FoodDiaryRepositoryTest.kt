package com.repforge.core.data

import com.repforge.core.database.UserDatabase
import com.repforge.core.database.createUserDatabase
import com.repforge.core.model.Food
import com.repforge.core.model.FoodSource
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Meal
import com.repforge.core.model.Nutrients
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class FoodDiaryRepositoryTest {
    private val clock = TestClock()
    private val today = LocalDate.now(clock)
    private lateinit var database: UserDatabase

    private val diary get() = OfflineFoodDiaryRepository(database, clock)

    private val oats = Food("oats", FoodSource.Usda, "Oats", null, Nutrients(200.0, 10.0, null, 5.0), 40)
    private val skyr = Food("skyr", FoodSource.Custom, "Skyr", "Dairy", Nutrients(64.0, 11.0, 4.0, null), null)

    @Before
    fun open() {
        database = createUserDatabase(RuntimeEnvironment.getApplication(), SeedCallback(clock), "test.db")
    }

    @After
    fun close() {
        database.close()
    }

    private suspend fun entries(date: LocalDate = today) = diary.entries(date, date).first()

    @Test
    fun loggedNumbersScaleAndUnknownStaysUnknown() = runTest {
        diary.log(today, Meal.Breakfast, oats, 150)
        assertEquals(Nutrients(300.0, 15.0, null, 7.5), entries().single().nutrients)

        diary.setGrams(entries().single().id, 50)

        assertEquals(50, entries().single().grams)
        assertEquals(Nutrients(100.0, 5.0, null, 2.5), entries().single().nutrients)
    }

    @Test
    fun removedEntriesDisappear() = runTest {
        diary.log(today, Meal.Lunch, oats, 100)

        diary.remove(entries().single().id)

        assertTrue(entries().isEmpty())
    }

    @Test
    fun recentFoodsAreDistinctNewestFirstAndComplete() = runTest {
        diary.log(today, Meal.Breakfast, oats, 100)
        clock.advance(Duration.ofMinutes(1))
        diary.log(today, Meal.Lunch, skyr, 200)
        clock.advance(Duration.ofMinutes(1))
        diary.log(today, Meal.Dinner, oats, 60)

        assertEquals(listOf(oats, skyr), diary.recent(5).first())
        assertEquals(listOf(oats), diary.recent(1).first())
    }

    @Test
    fun copyMealCopiesOnlyThatMeal() = runTest {
        val yesterday = today.minusDays(1)
        diary.log(yesterday, Meal.Breakfast, oats, 100)
        diary.log(yesterday, Meal.Lunch, skyr, 200)

        diary.copyMeal(Meal.Breakfast, yesterday, today)

        assertEquals(listOf("Oats" to 100), entries().map { it.name to it.grams })
        assertEquals(2, entries(yesterday).size)
    }

    @Test
    fun ownFoodIsReplacedAndDeletedWithoutChangingTheDiary() = runTest {
        diary.saveOwnFood(skyr)
        diary.log(today, Meal.Snacks, skyr, 100)

        val corrected = skyr.copy(per100g = Nutrients(70.0, 11.0, 4.0, 0.2))
        diary.saveOwnFood(corrected)
        assertEquals(listOf(corrected), diary.ownFoods.first())

        diary.deleteOwnFood("skyr")
        assertTrue(diary.ownFoods.first().isEmpty())
        assertEquals(64.0, entries().single().nutrients.kcal)
    }

    @Test
    fun aDayIsCompleteUntilTheMarkIsTakenBack() = runTest {
        val yesterday = today.minusDays(1)
        diary.setComplete(yesterday, true)
        diary.setComplete(today, true)
        assertEquals(setOf(yesterday, today), diary.completeDays.first())

        diary.setComplete(today, false)

        assertEquals(setOf(yesterday), diary.completeDays.first())
    }

    @Test
    fun targetIsTheLatestThatHasStarted() = runTest {
        assertNull(diary.target.first())
        val old = FoodTarget(today.minusDays(30), 2000, 120, 200, 70)
        val future = FoodTarget(today.plusDays(1), 2500, 150, 300, 80)
        val current = FoodTarget(today, 2200, 140, 220, 70)

        diary.setTarget(old)
        diary.setTarget(future)
        diary.setTarget(current.copy(kcal = 1))
        diary.setTarget(current)

        assertEquals(current, diary.target.first())
        assertEquals(listOf(old, current, future), diary.targets.first())
    }
}
