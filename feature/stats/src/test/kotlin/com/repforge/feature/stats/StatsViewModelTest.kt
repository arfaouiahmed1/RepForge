package com.repforge.feature.stats

import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.training.Forecast
import com.repforge.core.training.ForecastPoint
import com.repforge.core.training.Plateau
import com.repforge.core.training.StrengthPoint
import com.repforge.core.training.WeekCount
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {
    private val plan = FakePlan()
    private val workouts = FakeWorkouts()
    private val bodyWeights = FakeBodyWeights()
    private val settings = FakeSettings()
    private val diary = FakeFoodDiary()
    private val clock = TestClock()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun TestScope.open(): StatsViewModel {
        val viewModel = StatsViewModel(plan, workouts, bodyWeights, settings, diary, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.food.collect {} }
        return viewModel
    }

    private fun StatsViewModel.current() = checkNotNull(state.value)

    private fun StatsViewModel.currentFood() = checkNotNull(food.value)

    private fun benchSingle(date: LocalDate, kilograms: Double) = workout(
        "bench-$date",
        "Push",
        date.atTime(10, 0).toInstant(ZoneOffset.UTC),
        workoutLift(
            BENCH,
            workoutSet("set-$date", kilograms, reps = 1, at = date.atTime(10, 10).toInstant(ZoneOffset.UTC)),
        ),
    )

    @Test
    fun `without finished history strength, tonnage, weeks and muscles are empty`() = runTest {
        plan.days.value = listOf(planDay("push", "Push", DayOfWeek.MONDAY, planned(BENCH)))
        val viewModel = open()

        val state = viewModel.current()
        assertTrue(state.lifts.isEmpty())
        assertNull(state.strength)
        assertTrue(state.tonnage.isEmpty())
        assertTrue(state.weeks.isEmpty())
        assertTrue(state.muscles.isEmpty())
        assertEquals(WeightUnit.Kilograms, state.unit)
    }

    @Test
    fun `computes strength, lift order, tonnage, consistency and weekly muscles from history`() = runTest {
        plan.days.value = listOf(
            planDay("push", "Push", DayOfWeek.MONDAY, planned(BENCH)),
            planDay("pull", "Pull", DayOfWeek.WEDNESDAY, planned(CURL)),
            planDay("rest", "Rest", DayOfWeek.FRIDAY),
        )
        val march10 = Instant.parse("2026-03-10T10:00:00Z")
        val march24 = Instant.parse("2026-03-24T10:00:00Z")
        val bestBenchSet = workoutSet("w3-b1", 100.0, 6, at = march24.plusSeconds(600))
        val bestCurlSet = workoutSet("w3-c1", 15.0, 10, at = march24.plusSeconds(1_500))
        workouts.history.value = listOf(
            workout(
                "w3",
                "Push",
                march24,
                workoutLift(
                    BENCH,
                    workoutSet("w3-warm", 60.0, 8, at = march24.plusSeconds(300), type = SetType.WarmUp),
                    bestBenchSet,
                    workoutSet("w3-b2", 100.0, 5, at = march24.plusSeconds(900)),
                    workoutSet("w3-b3", 90.0, 5, at = march24.plusSeconds(1_200)),
                ),
                workoutLift(
                    CURL,
                    bestCurlSet,
                    workoutSet("w3-c2", 15.0, 9, at = march24.plusSeconds(1_800)),
                ),
            ),
            workout(
                "w2",
                "Full",
                march10,
                workoutLift(BENCH, workoutSet("w2-b1", 90.0, 6, at = march10.plusSeconds(600))),
                workoutLift(SQUAT, workoutSet("w2-s1", 120.0, 20, at = march10.plusSeconds(1_200))),
            ),
        )
        val viewModel = open()

        val state = viewModel.current()
        assertEquals(listOf(BENCH, CURL), state.lifts)
        val benchStrength = checkNotNull(state.strength)
        assertEquals(BENCH, benchStrength.exercise)
        assertEquals(
            listOf(
                StrengthPoint(LocalDate.of(2026, 3, 10), Weight.kg(108.0)),
                StrengthPoint(LocalDate.of(2026, 3, 24), Weight.kg(120.0)),
            ),
            benchStrength.points,
        )
        assertEquals(bestBenchSet, benchStrength.best)
        assertNull(benchStrength.forecast)
        assertNull(benchStrength.plateau)

        assertEquals(
            listOf(
                WeekCount(LocalDate.of(2026, 3, 9), done = 1, planned = 2),
                WeekCount(LocalDate.of(2026, 3, 16), done = 0, planned = 2),
                WeekCount(LocalDate.of(2026, 3, 23), done = 1, planned = 2),
            ),
            state.weeks,
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 3, 9) to Weight.kg(2_940.0),
                LocalDate.of(2026, 3, 16) to Weight.Zero,
                LocalDate.of(2026, 3, 23) to Weight.kg(2_120.0),
            ),
            state.tonnage,
        )
        assertEquals(
            listOf(
                MuscleSets(Muscle.Chest, 3.0, usual = null),
                MuscleSets(Muscle.Biceps, 2.0, usual = null),
                MuscleSets(Muscle.Triceps, 1.5, usual = null),
                MuscleSets(Muscle.Forearms, 1.0, usual = null),
            ),
            state.muscles,
        )

        viewModel.selectLift(CURL.id)

        val curlStrength = checkNotNull(viewModel.current().strength)
        assertEquals(CURL, curlStrength.exercise)
        assertEquals(listOf(StrengthPoint(LocalDate.of(2026, 3, 24), Weight.kg(20.0))), curlStrength.points)
        assertEquals(bestCurlSet, curlStrength.best)
    }

    @Test
    fun `forecasts four damped weeks ahead for a steady weekly climb`() = runTest {
        workouts.history.value = listOf(
            benchSingle(LocalDate.of(2026, 3, 25), 100.0),
            benchSingle(LocalDate.of(2026, 3, 18), 98.0),
            benchSingle(LocalDate.of(2026, 3, 11), 96.0),
            benchSingle(LocalDate.of(2026, 3, 4), 94.0),
            benchSingle(LocalDate.of(2026, 2, 25), 92.0),
            benchSingle(LocalDate.of(2026, 2, 18), 90.0),
        )
        val viewModel = open()

        val strength = checkNotNull(viewModel.current().strength)
        assertNull(strength.plateau)
        assertEquals(
            Forecast(
                perWeek = 2_000,
                points = listOf(
                    ForecastPoint(LocalDate.of(2026, 4, 1), Weight(102_000), Weight(102_000), Weight(102_000)),
                    ForecastPoint(LocalDate.of(2026, 4, 8), Weight(103_840), Weight(103_840), Weight(103_840)),
                    ForecastPoint(LocalDate.of(2026, 4, 15), Weight(105_533), Weight(105_533), Weight(105_533)),
                    ForecastPoint(LocalDate.of(2026, 4, 22), Weight(107_090), Weight(107_090), Weight(107_090)),
                ),
                start = ForecastPoint(LocalDate.of(2026, 3, 25), Weight.kg(100.0), Weight.kg(100.0), Weight.kg(100.0)),
            ),
            strength.forecast,
        )
    }

    @Test
    fun `detects a plateau after four weeks and four tries, and clears it on a new best`() = runTest {
        val stalled = listOf(
            benchSingle(LocalDate.of(2026, 3, 18), 97.5),
            benchSingle(LocalDate.of(2026, 3, 11), 100.0),
            benchSingle(LocalDate.of(2026, 3, 4), 99.0),
            benchSingle(LocalDate.of(2026, 2, 25), 98.0),
            benchSingle(LocalDate.of(2026, 2, 18), 100.0),
            benchSingle(LocalDate.of(2026, 2, 11), 95.0),
        )
        workouts.history.value = stalled
        val viewModel = open()

        assertEquals(Plateau(weeks = 5, sessions = 4), viewModel.current().strength?.plateau)

        workouts.history.value = listOf(benchSingle(TODAY, 102.5)) + stalled

        assertNull(viewModel.current().strength?.plateau)
    }

    @Test
    fun `food stats summarise the last seven days, excluding today from averages`() = runTest {
        val oldTarget = foodTarget(LocalDate.of(2026, 3, 20), kcal = 2_400, protein = 150)
        val currentTarget = foodTarget(LocalDate.of(2026, 3, 24), kcal = 2_600, protein = 170)
        diary.targets.value = listOf(oldTarget, currentTarget)
        diary.logged.value = listOf(
            mealEntry("too-old", LocalDate.of(2026, 3, 18), kcal = 3_000.0, protein = 200.0),
            mealEntry("d1", LocalDate.of(2026, 3, 19), kcal = 2_100.0, protein = 140.0),
            mealEntry("d3-a", LocalDate.of(2026, 3, 21), kcal = 1_100.0, protein = 80.0),
            mealEntry("d3-b", LocalDate.of(2026, 3, 21), kcal = 1_300.0, protein = 100.0),
            mealEntry("d6", LocalDate.of(2026, 3, 24), kcal = 2_700.0, protein = 160.0),
            mealEntry("today", TODAY, kcal = 500.0, protein = 30.0),
        )
        bodyWeights.entries.value = listOf(
            bodyWeight("bw-1", Instant.parse("2026-03-18T07:00:00Z"), 82.0),
            bodyWeight("bw-2", Instant.parse("2026-03-24T07:00:00Z"), 80.0),
        )
        val viewModel = open()

        val food = viewModel.currentFood()
        assertEquals(
            listOf(
                FoodDay(LocalDate.of(2026, 3, 19), 2_100.0, 140.0),
                FoodDay(LocalDate.of(2026, 3, 20), null, null),
                FoodDay(LocalDate.of(2026, 3, 21), 2_400.0, 180.0),
                FoodDay(LocalDate.of(2026, 3, 22), null, null),
                FoodDay(LocalDate.of(2026, 3, 23), null, null),
                FoodDay(LocalDate.of(2026, 3, 24), 2_700.0, 160.0),
                FoodDay(LocalDate.of(2026, 3, 25), 500.0, 30.0),
            ),
            food.days,
        )
        assertEquals(currentTarget, food.target)
        assertEquals(2_400.0, checkNotNull(food.averageKcal), 0.001)
        assertEquals(2, food.daysWithTarget)
        assertEquals(1, food.daysOnProtein)
        assertEquals(2.0, checkNotNull(food.proteinPerKg), 0.001)

        bodyWeights.entries.value = emptyList()
        assertNull(viewModel.currentFood().proteinPerKg)
    }

    @Test
    fun `weight unit follows settings`() = runTest {
        val viewModel = open()

        assertEquals(WeightUnit.Kilograms, viewModel.current().unit)

        settings.update { it.copy(unit = WeightUnit.Pounds) }

        assertEquals(WeightUnit.Pounds, viewModel.current().unit)
    }

    @Test
    fun `empty plan uses daysPerWeek setting for weekly consistency target`() = runTest {
        settings.update { it.copy(daysPerWeek = 5) }
        workouts.history.value = listOf(benchSingle(TODAY, 100.0))

        val week = open().current().weeks.single()

        assertEquals(WeekCount(LocalDate.of(2026, 3, 23), done = 1, planned = 5), week)
    }
}
