package com.repforge.feature.today

import com.repforge.core.model.FoodTarget
import com.repforge.core.model.Muscle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.model.WeightUnit
import com.repforge.core.training.SuggestionReason
import java.time.DayOfWeek
import java.time.Instant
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
class TodayViewModelTest {
    private val plan = FakePlan()
    private val workouts = FakeWorkouts()
    private val gym = FakeGym()
    private val settings = FakeSettings()
    private val diary = FakeFoodDiary()
    private val clock = TestClock()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun TestScope.open(): TodayViewModel {
        val viewModel = TodayViewModel(plan, workouts, gym, settings, diary, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    private fun TodayViewModel.ready() = state.value as TodayUiState.Ready

    @Test
    fun `an empty plan or days without lifts show no plan and ignore start`() = runTest {
        val viewModel = open()
        var started = false

        assertEquals(TodayUiState.NoPlan, viewModel.state.value)
        viewModel.start { started = true }
        assertFalse(started)
        assertTrue(workouts.startedDays.isEmpty())

        plan.days.value = listOf(planDay("rest", "Rest", DayOfWeek.WEDNESDAY))

        assertEquals(TodayUiState.NoPlan, viewModel.state.value)
        viewModel.start { started = true }
        assertFalse(started)

        viewModel.startUnplanned("Workout") { started = true }
        assertTrue(started)
        assertEquals("Workout", viewModel.ready().workoutName)
    }

    @Test
    fun `shows today's workout first and moves to the next day once today is trained`() = runTest {
        plan.days.value = listOf(
            planDay("legs", "Legs", DayOfWeek.MONDAY, planned(SQUAT)),
            planDay("push", "Push", DayOfWeek.WEDNESDAY, planned(BENCH)),
            planDay("pull", "Pull", DayOfWeek.FRIDAY, planned(CURL)),
        )
        val viewModel = open()

        assertEquals("Push", viewModel.ready().workoutName)
        assertEquals(0, viewModel.ready().daysAway)
        assertEquals(DayOfWeek.WEDNESDAY, viewModel.ready().weekday)
        assertFalse(viewModel.ready().isInProgress)

        workouts.history.value = listOf(workout("done", "Push", "push", Instant.parse("2026-03-18T08:00:00Z")))

        assertEquals("Pull", viewModel.ready().workoutName)
        assertEquals(2, viewModel.ready().daysAway)
        assertEquals(DayOfWeek.FRIDAY, viewModel.ready().weekday)

        plan.days.value = listOf(planDay("any", "Full body", null, planned(BENCH)))

        assertEquals("Full body", viewModel.ready().workoutName)
        assertNull(viewModel.ready().daysAway)
        assertNull(viewModel.ready().weekday)
    }

    @Test
    fun `the week strip marks trained, planned and today for this week only`() = runTest {
        plan.days.value = listOf(
            planDay("push", "Push", DayOfWeek.MONDAY, planned(BENCH)),
            planDay("pull", "Pull", DayOfWeek.WEDNESDAY, planned(CURL)),
            planDay("rest", "Rest", DayOfWeek.FRIDAY),
        )
        workouts.history.value = listOf(
            workout("tue", "Extra", null, Instant.parse("2026-03-17T18:00:00Z")),
            workout("mon", "Push", "push", Instant.parse("2026-03-16T09:00:00Z")),
            workout("old", "Old", null, Instant.parse("2026-03-12T10:00:00Z")),
        )
        val viewModel = open()

        assertEquals(
            listOf(
                WeekDay(DayOfWeek.MONDAY, isTrained = true, isPlanned = true, isToday = false),
                WeekDay(DayOfWeek.TUESDAY, isTrained = true, isPlanned = false, isToday = false),
                WeekDay(DayOfWeek.WEDNESDAY, isTrained = false, isPlanned = true, isToday = true),
                WeekDay(DayOfWeek.THURSDAY, isTrained = false, isPlanned = false, isToday = false),
                WeekDay(DayOfWeek.FRIDAY, isTrained = false, isPlanned = false, isToday = false),
                WeekDay(DayOfWeek.SATURDAY, isTrained = false, isPlanned = false, isToday = false),
                WeekDay(DayOfWeek.SUNDAY, isTrained = false, isPlanned = false, isToday = false),
            ),
            viewModel.ready().week,
        )
    }

    @Test
    fun `lifts start with no load and step up with barbell plates after reaching the top`() = runTest {
        plan.days.value = listOf(
            planDay(
                "push",
                "Push",
                DayOfWeek.WEDNESDAY,
                planned(BENCH, sets = 3, reps = 5..8),
                planned(CURL, sets = 3, reps = 8..12),
            ),
        )
        val viewModel = open()

        val initial = viewModel.ready().lifts.first()
        assertNull(initial.weight)
        assertEquals(SuggestionReason.NoHistory, initial.reason)
        assertTrue(initial.perSide.isEmpty())

        val past = Instant.parse("2026-03-11T10:00:00Z")
        workouts.history.value = listOf(
            workout(
                "last",
                "Push",
                "push",
                past,
                lifts = arrayOf(
                    workoutLift(
                        BENCH,
                        workingSet("w", 40.0, 8, at = past, type = SetType.WarmUp),
                        workingSet("b1", 60.0, 8, repsLeft = 2, at = past),
                        workingSet("b2", 60.0, 8, repsLeft = null, at = past),
                        workingSet("b3", 60.0, 8, repsLeft = 3, at = past),
                    ),
                    workoutLift(
                        CURL,
                        workingSet("c1", 12.0, 12, repsLeft = 2, at = past),
                        workingSet("c2", 12.0, 12, repsLeft = 2, at = past),
                        workingSet("c3", 12.0, 12, repsLeft = 2, at = past),
                        reps = 8..12,
                    ),
                ),
            ),
        )

        val (bench, curl) = viewModel.ready().lifts
        assertEquals(Weight.kg(62.5), bench.weight)
        assertEquals(SuggestionReason.ReachedTop, bench.reason)
        assertEquals(listOf(Weight.kg(20.0), Weight.kg(1.25)), bench.perSide)

        assertEquals(Weight.kg(14.0), curl.weight)
        assertEquals(SuggestionReason.ReachedTop, curl.reason)
        assertTrue(curl.perSide.isEmpty())
    }

    @Test
    fun `next weight holds, repeats after one miss, drops after two, and stops at the limit`() = runTest {
        plan.days.value = listOf(
            planDay(
                "push",
                "Push",
                DayOfWeek.WEDNESDAY,
                planned(BENCH, sets = 3, reps = 5..8),
                planned(CURL, sets = 3, reps = 5..8),
            ),
        )
        val viewModel = open()
        val lastWeek = Instant.parse("2026-03-11T10:00:00Z")
        val twoWeeksAgo = Instant.parse("2026-03-04T10:00:00Z")

        fun benchSession(id: String, at: Instant, kg: Double, vararg reps: Int) = workout(
            id,
            "Push",
            "push",
            at,
            lifts = arrayOf(
                workoutLift(
                    BENCH,
                    *reps.mapIndexed { i, count -> workingSet("$id-$i", kg, count, at = at) }.toTypedArray(),
                ),
            ),
        )

        workouts.history.value = listOf(benchSession("in", lastWeek, 100.0, 7, 6, 6))
        assertEquals(Weight.kg(100.0), viewModel.ready().lifts.first().weight)
        assertEquals(SuggestionReason.InsideRange, viewModel.ready().lifts.first().reason)
        assertEquals(listOf(Weight.kg(20.0), Weight.kg(20.0)), viewModel.ready().lifts.first().perSide)

        workouts.history.value = listOf(
            benchSession("miss-1", lastWeek, 100.0, 5, 4, 4),
            benchSession("ok", twoWeeksAgo, 97.5, 8, 8, 8),
        )
        assertEquals(Weight.kg(100.0), viewModel.ready().lifts.first().weight)
        assertEquals(SuggestionReason.MissedOnce, viewModel.ready().lifts.first().reason)

        workouts.history.value = listOf(
            benchSession("miss-2", lastWeek, 100.0, 5, 4, 4),
            benchSession("miss-1", twoWeeksAgo, 100.0, 4, 4, 3),
            workout(
                "top-db",
                "Push",
                "push",
                lastWeek,
                lifts = arrayOf(
                    workoutLift(
                        CURL,
                        workingSet("d1", 16.0, 8, at = lastWeek),
                        workingSet("d2", 16.0, 8, at = lastWeek),
                        workingSet("d3", 16.0, 8, at = lastWeek),
                    ),
                ),
            ),
        )
        val (bench, curl) = viewModel.ready().lifts
        assertEquals(Weight.kg(90.0), bench.weight)
        assertEquals(SuggestionReason.MissedTwice, bench.reason)
        assertEquals(listOf(Weight.kg(20.0), Weight.kg(10.0), Weight.kg(5.0)), bench.perSide)
        assertEquals(Weight.kg(16.0), curl.weight)
        assertEquals(SuggestionReason.AtEquipmentLimit, curl.reason)
    }

    @Test
    fun `food sums only today's calories and tracks whether a target is set`() = runTest {
        plan.days.value = listOf(planDay("push", "Push", DayOfWeek.WEDNESDAY, planned(BENCH)))
        diary.logged.value = listOf(
            mealEntry("yesterday", TODAY.minusDays(1), 600.0),
            mealEntry("breakfast", TODAY, 450.4),
            mealEntry("lunch", TODAY, 320.3),
            mealEntry("unknown", TODAY, null),
            mealEntry("tomorrow", TODAY.plusDays(1), 500.0),
        )
        val viewModel = open()

        assertEquals(FoodToday(eaten = 771, target = null), viewModel.ready().food)

        diary.target.value = FoodTarget(TODAY, kcal = 2_400, protein = 160, carbs = 250, fat = 70)

        assertEquals(FoodToday(eaten = 771, target = 2_400), viewModel.ready().food)
    }

    @Test
    fun `a workout in progress takes over and start resumes it instead of starting another`() = runTest {
        plan.days.value = listOf(
            planDay("push", "Push", DayOfWeek.WEDNESDAY, planned(BENCH)),
            planDay("pull", "Pull", DayOfWeek.FRIDAY, planned(CURL)),
        )
        workouts.active.value = workout("running", "Pull", "pull", TODAY_TIME, null, workoutLift(CURL))
        val viewModel = open()

        val activeState = viewModel.ready()
        assertTrue(activeState.isInProgress)
        assertEquals("Pull", activeState.workoutName)
        assertEquals(listOf("curl"), activeState.lifts.map { it.exerciseId })

        var started = false
        viewModel.start { started = true }

        assertTrue(started)
        assertTrue(workouts.startedDays.isEmpty())

        workouts.active.value = null
        started = false
        viewModel.start { started = true }

        assertTrue(started)
        assertEquals(listOf("push"), workouts.startedDays.map { it.id })
        assertTrue(viewModel.ready().isInProgress)
    }

    @Test
    fun `a workout in progress stays reachable after its plan was emptied`() = runTest {
        workouts.active.value = workout("running", "Pull", "pull", TODAY_TIME, null, workoutLift(CURL))

        val state = open().ready()

        assertTrue(state.isInProgress)
        assertEquals(listOf("curl"), state.lifts.map { it.exerciseId })
    }

    @Test
    fun `with suggestions off the last weight comes back without a reason`() = runTest {
        plan.days.value = listOf(planDay("pull", "Pull", DayOfWeek.WEDNESDAY, planned(CURL)))
        val past = Instant.parse("2026-03-11T10:00:00Z")
        val sets = List(3) { workingSet("set-$it", 12.0, 8, at = past) }.toTypedArray()
        workouts.history.value =
            listOf(workout("last", "Pull", "pull", past, lifts = arrayOf(workoutLift(CURL, *sets))))
        settings.update { it.copy(suggestWeights = false) }

        val curl = open().ready().lifts.single()

        assertEquals(Weight.kg(12.0), curl.weight)
        assertNull(curl.reason)
    }

    @Test
    fun `weight unit follows settings`() = runTest {
        plan.days.value = listOf(planDay("push", "Push", DayOfWeek.WEDNESDAY, planned(BENCH)))
        val viewModel = open()

        assertEquals(WeightUnit.Kilograms, viewModel.ready().unit)

        settings.update { it.copy(unit = WeightUnit.Pounds) }

        assertEquals(WeightUnit.Pounds, viewModel.ready().unit)
    }

    @Test
    fun `weekly summary, duration and muscles reflect plan and this week history`() = runTest {
        plan.days.value = listOf(
            planDay("push", "Push", DayOfWeek.WEDNESDAY, planned(BENCH, sets = 4), planned(CURL, sets = 3)),
            planDay("legs", "Legs", DayOfWeek.FRIDAY, planned(SQUAT, sets = 3)),
        )
        workouts.history.value = listOf(
            workout(
                "mon",
                "Legs",
                "legs",
                Instant.parse("2026-03-16T10:00:00Z"),
                Instant.parse("2026-03-16T11:00:00Z"),
                workoutLift(SQUAT, workingSet("s1", 100.0, 5)),
            ),
        )

        val state = open().ready()

        assertEquals(1, state.trainedThisWeek)
        assertEquals(2, state.targetPerWeek)
        assertEquals(500_000L, state.weekTonnageGrams)
        // (4 + 3) * (90 + 45) = 945 s -> 16 min.
        assertEquals(16, state.estimatedMinutes)
        assertEquals(listOf(Muscle.Chest, Muscle.Biceps), state.muscles)
    }
}
