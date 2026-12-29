package com.repforge.feature.stats

import com.repforge.core.model.WeightUnit
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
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
class HistoryViewModelTest {
    private val workouts = FakeWorkouts()
    private val settings = FakeSettings()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun TestScope.open(clock: TestClock = TestClock()): HistoryViewModel {
        val viewModel = HistoryViewModel(workouts, settings, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    private fun HistoryViewModel.current() = checkNotNull(state.value)

    @Test
    fun `empty history spans only the current month and tracks the unit`() = runTest {
        val viewModel = open()

        val state = viewModel.current()
        assertTrue(state.byDay.isEmpty())
        assertTrue(state.names.isEmpty())
        assertEquals(TODAY, state.today)
        assertEquals(YearMonth.of(2026, 3)..YearMonth.of(2026, 3), state.months)
        assertEquals(WeightUnit.Kilograms, state.unit)

        settings.update { it.copy(unit = WeightUnit.Pounds) }

        assertEquals(WeightUnit.Pounds, viewModel.current().unit)
    }

    @Test
    fun `groups workouts by day oldest first, keeps first-used names and spans from the earliest month`() = runTest {
        val legs = workout("w1", "Legs", Instant.parse("2026-01-15T10:00:00Z"))
        val earlyPush = workout("w2", "Push", Instant.parse("2026-02-10T10:00:00Z"))
        val morningPull = workout("w3", "Pull", Instant.parse("2026-03-24T08:00:00Z"))
        val eveningPush = workout("w4", "Push", Instant.parse("2026-03-24T18:00:00Z"))
        workouts.history.value = listOf(eveningPush, morningPull, earlyPush, legs)
        val viewModel = open()

        val state = viewModel.current()
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 15),
                LocalDate.of(2026, 2, 10),
                LocalDate.of(2026, 3, 24),
            ),
            state.byDay.keys.toList(),
        )
        assertEquals(listOf(morningPull, eveningPush), state.byDay[LocalDate.of(2026, 3, 24)])
        assertEquals(listOf("Legs", "Push", "Pull"), state.names)
        assertEquals(YearMonth.of(2026, 1)..YearMonth.of(2026, 3), state.months)
    }

    @Test
    fun `a set can be corrected or removed and put back`() = runTest {
        val first = workoutSet("a", 60.0, 8)
        val second = workoutSet("b", 60.0, 7, at = TODAY_TIME.plusSeconds(120))
        workouts.history.value = listOf(workout("w1", "Push", TODAY_TIME, workoutLift(BENCH, first, second)))
        val viewModel = open()
        fun sets() = viewModel.current().byDay.getValue(TODAY).single().lifts.single().sets

        viewModel.correctSet("lift-bench", before = first, after = first.copy(reps = 6))
        assertEquals(6, sets().first().reps)
        viewModel.undoSetChange()
        assertEquals(listOf(first, second), sets())
        assertNull(viewModel.current().undo)

        viewModel.removeSet("lift-bench", first)
        assertEquals(listOf(second), sets())
        viewModel.undoSetChange()
        assertEquals(listOf(first, second), sets())
    }

    @Test
    fun `removing the last set hides the empty workout, undo restores it, and forgetting deletes it`() = runTest {
        val onlySet = workoutSet("a", 60.0, 8)
        workouts.history.value = listOf(workout("w1", "Push", TODAY_TIME, workoutLift(BENCH, onlySet)))
        val viewModel = open()

        viewModel.removeSet("lift-bench", onlySet)
        assertTrue(viewModel.current().byDay.isEmpty())
        val undo = checkNotNull(viewModel.current().undo)

        viewModel.undoSetChange()
        assertEquals(listOf(onlySet), viewModel.current().byDay.getValue(TODAY).single().lifts.single().sets)
        assertNull(viewModel.current().undo)

        viewModel.removeSet("lift-bench", onlySet)
        assertTrue(viewModel.current().byDay.isEmpty())
        viewModel.forgetSetChange(undo)
        assertTrue(workouts.history.value.isEmpty())
    }

    @Test
    fun `places a workout on its local calendar day`() = runTest {
        val lateNightUtc = workout("w1", "Push", Instant.parse("2026-03-11T02:30:00Z"))
        workouts.history.value = listOf(lateNightUtc)
        val viewModel = open(TestClock(TODAY_TIME, ZoneId.of("America/New_York")))

        assertEquals(setOf(LocalDate.of(2026, 3, 10)), viewModel.current().byDay.keys)
    }

    @Test
    fun `deleting a past workout removes only it and updates days, names and month range`() = runTest {
        val janLegs = workout("w1", "Legs", Instant.parse("2026-01-15T10:00:00Z"))
        val marPull = workout("w2", "Pull", Instant.parse("2026-03-24T08:00:00Z"))
        val marPush = workout("w3", "Push", Instant.parse("2026-03-24T18:00:00Z"))
        workouts.history.value = listOf(marPush, marPull, janLegs)
        val viewModel = open()

        viewModel.delete(janLegs)

        val afterFirstDelete = viewModel.current()
        assertEquals(setOf(LocalDate.of(2026, 3, 24)), afterFirstDelete.byDay.keys)
        assertEquals(listOf("Pull", "Push"), afterFirstDelete.names)
        assertEquals(YearMonth.of(2026, 3)..YearMonth.of(2026, 3), afterFirstDelete.months)

        viewModel.delete(marPull)

        assertEquals(listOf(marPush), viewModel.current().byDay[LocalDate.of(2026, 3, 24)])
        assertEquals(listOf("Push"), viewModel.current().names)

        viewModel.delete(marPush)

        assertTrue(viewModel.current().byDay.isEmpty())
        assertTrue(viewModel.current().names.isEmpty())
        assertEquals(YearMonth.of(2026, 3)..YearMonth.of(2026, 3), viewModel.current().months)
    }
}
