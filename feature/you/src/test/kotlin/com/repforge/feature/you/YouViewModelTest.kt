package com.repforge.feature.you

import com.repforge.core.model.BodyWeightEntry
import com.repforge.core.model.Goal
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.training.BodyWeightPoint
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
class YouViewModelTest {
    private val plan = FakePlan()
    private val workouts = FakeWorkouts()
    private val clock = TestClock()
    private val bodyWeights = FakeBodyWeight(clock)
    private val settings = FakeSettings()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun TestScope.open(): YouViewModel {
        val viewModel = YouViewModel(plan, workouts, bodyWeights, settings, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    private fun YouViewModel.current() = checkNotNull(state.value)

    private fun weeklyWeighIns(end: LocalDate, vararg kilos: Double): List<BodyWeightEntry> =
        kilos.mapIndexed { index, kg ->
            val date = end.minusWeeks(kilos.lastIndex - index.toLong())
            BodyWeightEntry("w-$index", date.atTime(8, 0).toInstant(ZoneOffset.UTC), Weight.kg(kg))
        }

    @Test
    fun `empty state exposes a twenty-week empty grid and nothing logged`() = runTest {
        val unsubscribed = YouViewModel(plan, workouts, bodyWeights, settings, clock)
        assertNull(unsubscribed.state.value)

        val state = open().current()

        assertEquals(LocalDate.of(2025, 11, 3), state.grid.first().date)
        assertEquals(TODAY, state.grid.last().date)
        assertEquals(136, state.grid.size)
        assertTrue(state.grid.all { it.level == 0 && !it.isBest })
        assertEquals(0, state.workouts)
        assertEquals(0, state.weeksOnPlan)
        assertTrue(state.bests.isEmpty())
        assertTrue(state.bodyWeight.isEmpty())
        assertNull(state.bodyForecast)
        assertNull(state.lastWeighIn)
        assertEquals(WeightUnit.Kilograms, state.unit)
    }

    @Test
    fun `body weight trend keeps each day's last reading and seven-day rolling average`() = runTest {
        val latest = weighIn("2026-03-08T07:00:00Z", 84.0)
        bodyWeights.entries.value = listOf(
            weighIn("2026-03-01T07:00:00Z", 90.0),
            weighIn("2026-03-01T20:00:00Z", 80.0),
            weighIn("2026-03-07T07:00:00Z", 82.0),
            latest,
        )

        val state = open().current()

        assertEquals(
            listOf(
                BodyWeightPoint(LocalDate.of(2026, 3, 1), Weight.kg(80.0), Weight.kg(80.0)),
                BodyWeightPoint(LocalDate.of(2026, 3, 7), Weight.kg(82.0), Weight.kg(81.0)),
                BodyWeightPoint(LocalDate.of(2026, 3, 8), Weight.kg(84.0), Weight.kg(83.0)),
            ),
            state.bodyWeight,
        )
        assertEquals(latest, state.lastWeighIn)
        assertNull(state.bodyForecast)
    }

    @Test
    fun `saving and removing a weigh-in updates the last reading and trend`() = runTest {
        val earlier = weighIn("2026-03-17T08:00:00Z", 80.0)
        bodyWeights.entries.value = listOf(earlier)
        val viewModel = open()

        viewModel.logBodyWeight(Weight.kg(82.0))

        val saved = checkNotNull(viewModel.current().lastWeighIn)
        assertEquals(Weight.kg(82.0), saved.weight)
        assertEquals(TODAY_TIME, saved.measuredAt)
        assertEquals(
            listOf(
                BodyWeightPoint(LocalDate.of(2026, 3, 17), Weight.kg(80.0), Weight.kg(80.0)),
                BodyWeightPoint(TODAY, Weight.kg(82.0), Weight.kg(81.0)),
            ),
            viewModel.current().bodyWeight,
        )

        viewModel.removeBodyWeight(saved)

        assertEquals(earlier, viewModel.current().lastWeighIn)
        assertEquals(
            listOf(BodyWeightPoint(LocalDate.of(2026, 3, 17), Weight.kg(80.0), Weight.kg(80.0))),
            viewModel.current().bodyWeight,
        )
    }

    @Test
    fun `a removed weigh-in comes back as it was until it is forgotten`() = runTest {
        val entry = weighIn("2026-03-17T08:00:00Z", 80.0)
        bodyWeights.entries.value = listOf(entry)
        val viewModel = open()

        viewModel.removeBodyWeight(entry)
        assertEquals(entry, viewModel.current().removed)
        viewModel.undoRemove()

        assertEquals(entry, viewModel.current().lastWeighIn)
        assertNull(viewModel.current().removed)

        viewModel.removeBodyWeight(entry)
        viewModel.forgetRemoved(entry)
        viewModel.undoRemove()

        assertNull(viewModel.current().lastWeighIn)
    }

    @Test
    fun `training grid ranks tonnage, marks records, and counts workouts in the window`() = runTest {
        workouts.history.value = listOf(
            trained("2026-03-16", lift(BENCH, 102.5, reps = 5)),
            trained("2026-03-11", lift(BENCH, 60.0, reps = 5)),
            trained("2026-03-09", lift(BENCH, 50.0, reps = 5)),
            trained("2025-10-20", lift(BENCH, 100.0, reps = 5)),
        )

        val state = open().current()
        val byDate = state.grid.associateBy { it.date }

        assertEquals(3, state.workouts)
        assertEquals(1_062_500L, state.liftedGrams)
        assertEquals(1, byDate.getValue(LocalDate.of(2026, 3, 9)).level)
        assertEquals(0, byDate.getValue(LocalDate.of(2026, 3, 10)).level)
        assertEquals(2, byDate.getValue(LocalDate.of(2026, 3, 11)).level)
        assertEquals(3, byDate.getValue(LocalDate.of(2026, 3, 16)).level)
        assertEquals(listOf(LocalDate.of(2026, 3, 16)), state.grid.filter { it.isBest }.map { it.date })
    }

    @Test
    fun `weeks on plan counts consecutive complete weeks and ignores empty plan days`() = runTest {
        plan.days.value = listOf(planDay("push", BENCH), planDay("pull", ROW), planDay("rest"))
        val prior = listOf(
            trained("2026-03-16", lift(BENCH, 60.0)),
            trained("2026-03-11", lift(ROW, 60.0)),
            trained("2026-03-09", lift(BENCH, 60.0)),
            trained("2026-03-04", lift(ROW, 60.0)),
            trained("2026-03-02", lift(BENCH, 60.0)),
            trained("2026-02-24", lift(BENCH, 60.0)),
        )
        workouts.history.value = prior
        val viewModel = open()

        assertEquals(2, viewModel.current().weeksOnPlan)

        workouts.history.value = listOf(trained("2026-03-18", lift(ROW, 60.0))) + prior

        assertEquals(3, viewModel.current().weeksOnPlan)
    }

    @Test
    fun `bests shows the five most trained lifts with their highest estimated max`() = runTest {
        workouts.history.value = listOf(
            trained("2026-03-18", lift(BENCH, 90.0), lift(SQUAT, 130.0), lift(DEADLIFT, 150.0)),
            trained("2026-03-16", lift(BENCH, 100.0, reps = 6), lift(SQUAT, 140.0), lift(DEADLIFT, 160.0)),
            trained("2026-03-14", lift(BENCH, 85.0), lift(SQUAT, 125.0), lift(DEADLIFT, 145.0), lift(ROW, 70.0)),
            trained("2026-03-12", lift(BENCH, 80.0), lift(SQUAT, 120.0), lift(DEADLIFT, 140.0), lift(ROW, 65.0)),
            trained("2026-03-10", lift(BENCH, 80.0), lift(SQUAT, 120.0), lift(ROW, 60.0), lift(PRESS, 55.0)),
            trained("2026-03-08", lift(BENCH, 75.0), lift(PRESS, 50.0), lift(CURL, 30.0)),
        )

        val state = open().current()

        assertEquals(
            listOf(
                LiftBest(BENCH, Weight.kg(120.0)),
                LiftBest(SQUAT, Weight.kg(140.0)),
                LiftBest(DEADLIFT, Weight.kg(160.0)),
                LiftBest(ROW, Weight.kg(70.0)),
                LiftBest(PRESS, Weight.kg(55.0)),
            ),
            state.bests,
        )
    }

    @Test
    fun `forecast projects four damped weeks once six weigh-ins span at least three weeks`() = runTest {
        bodyWeights.entries.value = weeklyWeighIns(TODAY, 80.5, 81.0, 81.5, 82.0, 82.5)
        val viewModel = open()

        assertNull(viewModel.current().bodyForecast)

        bodyWeights.entries.value = weeklyWeighIns(TODAY, 80.0, 80.5, 81.0, 81.5, 82.0, 82.5)

        val forecast = checkNotNull(viewModel.current().bodyForecast)
        assertEquals(500, forecast.perWeek)
        assertEquals(listOf(1L, 2L, 3L, 4L).map { TODAY.plusWeeks(it) }, forecast.points.map { it.date })
        assertEquals(
            listOf(Weight.kg(83.0), Weight(83_460), Weight(83_883), Weight(84_273)),
            forecast.points.map { it.expected },
        )

        bodyWeights.entries.value = weeklyWeighIns(TODAY.minusWeeks(4), 80.0, 80.5, 81.0, 81.5, 82.0, 82.5)

        assertNull(viewModel.current().bodyForecast)
    }

    @Test
    fun `unit follows settings`() = runTest {
        val viewModel = open()

        assertEquals(WeightUnit.Kilograms, viewModel.current().unit)

        settings.update { it.copy(unit = WeightUnit.Pounds) }

        assertEquals(WeightUnit.Pounds, viewModel.current().unit)
    }

    @Test
    fun `empty plan falls back to daysPerWeek setting and exposes goal and weekly count`() = runTest {
        settings.update { it.copy(goal = Goal.Muscle, daysPerWeek = 4) }
        workouts.history.value = listOf(
            trained("2026-03-18", lift(BENCH, 80.0)),
            trained("2026-03-16", lift(SQUAT, 100.0)),
        )

        val state = open().current()

        assertEquals(Goal.Muscle, state.goal)
        assertEquals(4, state.daysPerWeek)
        assertEquals(2, state.trainedThisWeek)
    }
}
