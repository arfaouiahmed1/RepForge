package com.repforge.feature.food

import com.repforge.core.data.BodyWeightRepository
import com.repforge.core.data.FoodDiaryRepository
import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Food
import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Meal
import com.repforge.core.model.MealEntry
import com.repforge.core.model.Weight
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private val TODAY: LocalDate = LocalDate.of(2026, 3, 25)

@OptIn(ExperimentalCoroutinesApi::class)
class FoodViewModelTest {
    private val clock = Clock.fixed(Instant.parse("2026-03-25T12:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    @Test
    fun `each day is marked as fully logged on its own`() = runTest {
        val viewModel = FoodViewModel(FakeDiary(), FakeBodyWeights, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        fun shown() = viewModel.state.value?.let { it.date to it.isFullyLogged }

        viewModel.setFullyLogged(TODAY, isFullyLogged = true)
        assertEquals(TODAY to true, shown())

        viewModel.showEarlierDay()
        assertEquals(TODAY.minusDays(1) to false, shown())

        viewModel.showLaterDay()
        viewModel.setFullyLogged(TODAY, isFullyLogged = false)
        assertEquals(TODAY to false, shown())
    }
}

private object FakeBodyWeights : BodyWeightRepository {
    override val entries = flowOf(emptyList<BodyWeightEntry>())

    override suspend fun log(weight: Weight) = error("Not used by the diary")

    override suspend fun remove(entryId: String) = error("Not used by the diary")

    override suspend fun restore(entry: BodyWeightEntry) = error("Not used by the diary")
}

private class FakeDiary : FoodDiaryRepository {
    override val ownFoods = flowOf(emptyList<Food>())
    override val target = flowOf<FoodTarget?>(null)
    override val targets = flowOf(emptyList<FoodTarget>())
    override val completeDays = MutableStateFlow<Set<LocalDate>>(emptySet())

    override suspend fun setComplete(date: LocalDate, isComplete: Boolean) =
        completeDays.update { if (isComplete) it + date else it - date }

    override fun entries(from: LocalDate, to: LocalDate): Flow<List<MealEntry>> = flowOf(emptyList())

    override fun recent(limit: Int): Flow<List<Food>> = error("Not used by the diary")

    override suspend fun log(date: LocalDate, meal: Meal, food: Food, grams: Int) = error("Not used by this test")

    override suspend fun setGrams(entryId: String, grams: Int) = error("Not used by this test")

    override suspend fun remove(entryId: String) = error("Not used by this test")

    override suspend fun copyMeal(meal: Meal, from: LocalDate, to: LocalDate) = error("Not used by this test")

    override suspend fun saveOwnFood(food: Food) = error("Not used by this test")

    override suspend fun deleteOwnFood(foodId: String) = error("Not used by this test")

    override suspend fun setTarget(target: FoodTarget) = error("Not used by this test")
}
