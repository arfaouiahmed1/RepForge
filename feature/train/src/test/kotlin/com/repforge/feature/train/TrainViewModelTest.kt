package com.repforge.feature.train

import java.time.DayOfWeek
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrainViewModelTest {
    private val plan = FakePlan()
    private val workouts = FakeWorkouts()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun TestScope.open(): TrainViewModel {
        val viewModel = TrainViewModel(plan, workouts)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    private fun TrainViewModel.current() = checkNotNull(state.value)

    @Test
    fun `an empty plan has no selected day, can add one, and ignores start`() = runTest {
        val viewModel = open()
        var started = false

        val state = viewModel.current()
        assertTrue(state.days.isEmpty())
        assertNull(state.selected)
        assertTrue(state.canAddDay)
        assertFalse(state.isWorkoutRunning)
        assertNull(state.removed)

        viewModel.start { started = true }

        assertFalse(started)
        assertTrue(workouts.startedDays.isEmpty())
    }

    @Test
    fun `selecting a day switches the active day and falls back to the first when missing`() = runTest {
        plan.days.value = listOf(
            planDay("push", "Push", DayOfWeek.MONDAY, planned(BENCH)),
            planDay("pull", "Pull", DayOfWeek.WEDNESDAY, planned(ROW)),
        )
        val viewModel = open()

        assertEquals("push", viewModel.current().selected?.id)

        viewModel.select("pull")
        assertEquals("pull", viewModel.current().selected?.id)

        viewModel.select("missing")
        assertEquals("push", viewModel.current().selected?.id)
    }

    @Test
    fun `adding a day selects it and stops allowing more at seven days`() = runTest {
        plan.days.value = DayOfWeek.entries.take(6).mapIndexed { index, weekday ->
            planDay("d$index", "Day ${index + 1}", weekday)
        }
        val viewModel = open()
        assertTrue(viewModel.current().canAddDay)

        viewModel.addDay("Arms", DayOfWeek.SUNDAY)

        val state = viewModel.current()
        assertEquals(7, state.days.size)
        assertFalse(state.canAddDay)
        assertEquals("day-1", state.selected?.id)
        assertEquals("Arms", state.selected?.name)
        assertEquals(DayOfWeek.SUNDAY, state.selected?.weekday)
    }

    @Test
    fun `renaming a day and changing its weekday keeps its lifts`() = runTest {
        val lifts = arrayOf(planned(BENCH), planned(CURL))
        plan.days.value = listOf(planDay("push", "Push", DayOfWeek.MONDAY, *lifts))
        val viewModel = open()

        viewModel.updateDay("push", "Upper A", DayOfWeek.TUESDAY)

        assertEquals("Upper A", viewModel.current().selected?.name)
        assertEquals(DayOfWeek.TUESDAY, viewModel.current().selected?.weekday)
        assertEquals(listOf("planned-bench", "planned-curl"), viewModel.current().selected?.exercises?.map { it.id })

        viewModel.updateDay("push", "Upper A", null)

        assertNull(viewModel.current().selected?.weekday)
    }

    @Test
    fun `removing the selected day falls back to the first remaining day or null`() = runTest {
        plan.days.value = listOf(
            planDay("push", "Push", DayOfWeek.MONDAY, planned(BENCH)),
            planDay("pull", "Pull", DayOfWeek.WEDNESDAY, planned(ROW)),
            planDay("legs", "Legs", DayOfWeek.FRIDAY, planned(SQUAT)),
        )
        val viewModel = open()
        viewModel.select("pull")

        viewModel.removeDay("pull")

        assertEquals(listOf("push", "legs"), viewModel.current().days.map { it.id })
        assertEquals("push", viewModel.current().selected?.id)

        viewModel.removeDay("push")
        viewModel.removeDay("legs")

        assertTrue(viewModel.current().days.isEmpty())
        assertNull(viewModel.current().selected)
    }

    @Test
    fun `moving a lift up swaps it with the one above and ignores the first or unknown`() = runTest {
        plan.days.value = listOf(
            planDay("push", "Push", DayOfWeek.MONDAY, planned(BENCH), planned(ROW), planned(CURL)),
        )
        val viewModel = open()

        viewModel.moveUp("planned-bench")
        viewModel.moveUp("unknown")
        assertEquals(
            listOf("planned-bench", "planned-row", "planned-curl"),
            viewModel.current().selected?.exercises?.map { it.id },
        )

        viewModel.moveUp("planned-curl")
        assertEquals(
            listOf("planned-bench", "planned-curl", "planned-row"),
            viewModel.current().selected?.exercises?.map { it.id },
        )

        viewModel.moveUp("planned-curl")
        assertEquals(
            listOf("planned-curl", "planned-bench", "planned-row"),
            viewModel.current().selected?.exercises?.map { it.id },
        )
    }

    @Test
    fun `saving a lift edits an existing one in place or appends a new one`() = runTest {
        plan.days.value = listOf(planDay("push", "Push", DayOfWeek.MONDAY, planned(BENCH, sets = 3, reps = 5..8)))
        val viewModel = open()

        val edited = planned(BENCH, sets = 4, reps = 6..10, restSeconds = 120, targetRepsLeft = 0..1)
        viewModel.save(edited)

        assertEquals(listOf(edited), viewModel.current().selected?.exercises)

        val added = planned(CURL, sets = 3, reps = 10..12)
        viewModel.save(added)

        assertEquals(listOf(edited, added), viewModel.current().selected?.exercises)
    }

    @Test
    fun `removing a lift offers undo that puts it back in its original slot`() = runTest {
        val bench = planned(BENCH)
        val row = planned(ROW)
        val curl = planned(CURL)
        plan.days.value = listOf(planDay("push", "Push", DayOfWeek.MONDAY, bench, row, curl))
        val viewModel = open()

        viewModel.remove(row)

        assertEquals(listOf("planned-bench", "planned-curl"), viewModel.current().selected?.exercises?.map { it.id })
        assertEquals(
            RemovedLift("push", row, listOf("planned-bench", "planned-row", "planned-curl")),
            viewModel.current().removed,
        )

        viewModel.undoRemove()

        assertNull(viewModel.current().removed)
        assertEquals(
            listOf("planned-bench", "planned-row", "planned-curl"),
            viewModel.current().selected?.exercises?.map { it.id },
        )
    }

    @Test
    fun `forgetting an older removed lift leaves a newer removal in place`() = runTest {
        val bench = planned(BENCH)
        val row = planned(ROW)
        plan.days.value = listOf(planDay("push", "Push", DayOfWeek.MONDAY, bench, row))
        val viewModel = open()

        viewModel.remove(bench)
        val first = checkNotNull(viewModel.current().removed)
        viewModel.remove(row)
        val second = checkNotNull(viewModel.current().removed)

        viewModel.forgetRemoved(first)
        assertEquals(second, viewModel.current().removed)

        viewModel.forgetRemoved(second)
        assertNull(viewModel.current().removed)
    }

    @Test
    fun `a workout starts without a plan`() = runTest {
        val viewModel = open()
        var started = false

        viewModel.startUnplanned("Workout") { started = true }

        assertTrue(started)
        assertEquals("Workout", workouts.active.value?.name)
        assertTrue(viewModel.current().isWorkoutRunning)
    }

    @Test
    fun `start begins the selected day and resumes an already running workout`() = runTest {
        plan.days.value = listOf(
            planDay("push", "Push", DayOfWeek.MONDAY, planned(BENCH)),
            planDay("pull", "Pull", DayOfWeek.WEDNESDAY, planned(ROW)),
        )
        val viewModel = open()
        var startedCount = 0

        viewModel.select("pull")
        viewModel.start { startedCount++ }

        assertEquals(1, startedCount)
        assertEquals(listOf("pull"), workouts.startedDays.map { it.id })
        assertTrue(viewModel.current().isWorkoutRunning)

        viewModel.select("push")
        viewModel.start { startedCount++ }

        assertEquals(2, startedCount)
        assertEquals(listOf("pull"), workouts.startedDays.map { it.id })
    }

    @Test
    fun `estimateDayMinutes sums set work and rest and rounds up to whole minutes`() {
        val empty = planDay("empty", "Rest", null)
        val push = planDay(
            "push",
            "Push",
            DayOfWeek.MONDAY,
            planned(BENCH, sets = 4, restSeconds = 150),
            planned(CURL, sets = 3, restSeconds = 60),
        )

        assertEquals(0, estimateDayMinutes(empty))
        // 4 * (150 + 45) + 3 * (60 + 45) = 780 + 315 = 1095 s -> 19 min.
        assertEquals(19, estimateDayMinutes(push))
    }
}
