package com.repforge.feature.session

import androidx.lifecycle.SavedStateHandle
import com.repforge.core.data.LiveSessionRepository
import com.repforge.core.model.ChangedSet
import com.repforge.core.model.LiveSession
import com.repforge.core.model.SessionPhase
import com.repforge.core.model.SetType
import com.repforge.core.model.SuggestedSet
import com.repforge.core.model.Weight
import com.repforge.core.model.WorkoutCondition
import com.repforge.core.sound.GymSound
import com.repforge.core.training.SuggestionReason
import com.repforge.core.training.setsDone
import java.io.IOException
import java.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
class SessionViewModelTest {
    private val workouts = FakeWorkouts()
    private val liveSession = FakeLiveSession()
    private val settings = FakeSettings()
    private val feedback = FakeFeedback()
    private val setNotice = FakeSetNotice()
    private val clock = TestClock()
    private val savedState = SavedStateHandle()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun viewModel(liveSession: LiveSessionRepository = this.liveSession): SessionViewModel {
        val scope = CoroutineScope(Dispatchers.Main)
        val control =
            SessionControl(FakeExercises(), FakeGym(), workouts, liveSession, settings, setNotice, scope, clock)
        return SessionViewModel(control, workouts, liveSession, settings, feedback, savedState, clock)
    }

    private fun SessionViewModel.loading() = state.value as SessionUiState.Load

    private fun SessionViewModel.resting() = state.value as SessionUiState.Resting

    private fun SessionViewModel.doSet() {
        clock.advance(60)
        startSet()
        completeSet()
    }

    private fun finished(vararg sets: Pair<Double, Int>) = workout(
        lift(BENCH, sets = sets.mapIndexed { index, (kg, reps) -> set("old-$index", kg, reps) }),
        id = "old",
        endedAt = START,
    )

    @Test
    fun `without a workout in progress the screen closes`() = runTest {
        assertEquals(SessionUiState.Closed, viewModel().state.value)
    }

    @Test
    fun `a first barbell set starts with the empty bar at the bottom of the range`() = runTest {
        workouts.active.value = workout(lift(BENCH))

        val load = viewModel().loading()

        assertEquals(Weight.kg(20.0), load.weight)
        assertEquals(4, load.reps)
        assertNull(load.reason)
        assertNull(load.lastTime)
    }

    @Test
    fun `the suggestion's reason goes away once the lifter changes it`() = runTest {
        workouts.history.value = listOf(finished(40.0 to 5))
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        assertEquals(SuggestionReason.InsideRange, viewModel.loading().reason)
        assertEquals(6, viewModel.loading().reps)
        assertEquals(PastSet(Weight.kg(40.0), 5), viewModel.loading().lastTime)

        viewModel.setReps(5)

        assertNull(viewModel.loading().reason)
    }

    @Test
    fun `reps stay between 1 and 99`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        viewModel.setReps(0)
        assertEquals(1, viewModel.loading().reps)
        viewModel.setReps(500)
        assertEquals(99, viewModel.loading().reps)
    }

    @Test
    fun `a new goal moves the reps into its range`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.setReps(5)

        viewModel.setGoal(reps = 8..12, repsLeft = 0..1)

        assertEquals(8, viewModel.loading().reps)
        assertEquals(0..1, viewModel.loading().lift.targetRepsLeft)
    }

    @Test
    fun `a rest with a minimum says when the next set may start`() = runTest {
        workouts.active.value = workout(lift(BENCH).copy(minRestSeconds = 60))
        val viewModel = viewModel()

        viewModel.doSet()

        assertEquals(clock.now.plusSeconds(60), viewModel.resting().readyAt)
        assertEquals(clock.now.plusSeconds(90), viewModel.resting().endsAt)
    }

    @Test
    fun `plates stop at the pairs the gym has and stay sorted`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        viewModel.addPlate(Weight.kg(10.0))
        viewModel.addPlate(Weight.kg(20.0))
        viewModel.addPlate(Weight.kg(20.0))
        viewModel.addPlate(Weight.kg(10.0))

        assertEquals(listOf(20.0, 10.0, 10.0).map { Weight.kg(it) }, viewModel.loading().perSide)
        assertEquals(Weight.kg(100.0), viewModel.loading().weight)

        viewModel.removePlate(0)

        assertEquals(Weight.kg(60.0), viewModel.loading().weight)
        assertEquals(GymSound.PlateOff(Weight.kg(20.0)), feedback.played.last().sound)
        assertEquals(4, feedback.played.size)
    }

    @Test
    fun `the pin keeps the add-on and stays inside the stack`() = runTest {
        workouts.active.value = workout(lift(FLY))
        val viewModel = viewModel()

        viewModel.toggleAddOn()
        viewModel.movePin(Weight.kg(500.0))
        assertEquals(Weight.kg(102.5), viewModel.loading().weight)

        viewModel.toggleAddOn()
        viewModel.movePin(Weight.Zero)
        assertEquals(Weight.kg(5.0), viewModel.loading().weight)
    }

    @Test
    fun `dumbbells offer two neighbours on each side`() = runTest {
        workouts.active.value = workout(lift(CURL))
        val viewModel = viewModel()

        viewModel.setWeight(Weight.kg(14.0))

        assertEquals(listOf(Weight.kg(10.0), Weight.kg(12.0)), viewModel.loading().lighter)
        assertEquals(listOf(Weight.kg(16.0), Weight.kg(18.0)), viewModel.loading().heavier)
    }

    @Test
    fun `tapping done twice saves one set`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        workouts.gate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.doSet()
        viewModel.completeSet()

        // Nothing is claimed until the save has returned.
        assertTrue(viewModel.state.value is SessionUiState.Lifting)
        workouts.gate?.complete(Unit)

        assertEquals(1, workouts.savedSets)
        assertEquals(Duration.ofSeconds(90), viewModel.resting().total)
        assertNull(viewModel.resting().next.exerciseName)
        assertEquals(Weight.kg(20.0), viewModel.resting().next.weight)
    }

    @Test
    fun `reps left are stored on the set just done`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()

        viewModel.setRepsLeft(3)

        assertEquals(3, viewModel.resting().repsLeft)
        assertEquals(1, workouts.active.value?.lifts?.first()?.sets?.size)
    }

    @Test
    fun `rest survives recreation, also when nothing was stored`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()
        val endsAt = viewModel.resting().endsAt

        clock.advance(30)

        assertEquals(endsAt, viewModel(liveSession.afterProcessDeath()).resting().endsAt)
        assertEquals(endsAt, viewModel(FakeLiveSession()).resting().endsAt)
        clock.advance(120)
        assertTrue(viewModel(FakeLiveSession()).state.value is SessionUiState.Load)
    }

    @Test
    fun `a session with a warm-up, a corrected set, an extra set and a rest survives process death`() = runTest {
        workouts.active.value = workout(lift(BENCH, plannedSets = 1))
        val viewModel = viewModel()
        viewModel.setType(SetType.WarmUp)
        viewModel.doSet()
        viewModel.endRest(byClock = false)
        viewModel.addSet("lift-bench")
        viewModel.addPlate(Weight.kg(20.0))
        viewModel.doSet()
        viewModel.adjustRest(15)
        val logged = workouts.active.value!!.lifts.single().sets.last()
        viewModel.correctSet("lift-bench", logged.copy(reps = 3))

        val resting = viewModel(liveSession.afterProcessDeath()).resting()

        assertEquals(clock.now.plusSeconds(105), resting.endsAt)
        assertEquals(Weight.kg(60.0), resting.next.weight)
        val lift = checkNotNull(resting.doneLift)
        assertEquals(listOf(SetType.WarmUp, SetType.Working), lift.sets.map { it.type })
        assertEquals(3, lift.sets.last().reps)
        assertEquals(2, lift.plannedSets)
    }

    @Test
    fun `a set that was saved right before the app died is not done again`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.startSet()
        val lifting = liveSession.session.value
        viewModel.completeSet()

        assertTrue(viewModel(FakeLiveSession(lifting)).state.value is SessionUiState.Resting)
    }

    @Test
    fun `a stored session of another workout is left behind`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val other = LiveSession("other", phase = SessionPhase.Summary)

        assertTrue(viewModel(FakeLiveSession(other)).state.value is SessionUiState.Load)
    }

    @Test
    fun `rest cannot end before now and its total grows with it`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()

        viewModel.adjustRest(15)
        assertEquals(Duration.ofSeconds(105), viewModel.resting().total)

        viewModel.adjustRest(-500)
        assertEquals(clock.now, viewModel.resting().endsAt)
        assertEquals(Duration.ofSeconds(105), viewModel.resting().total)
    }

    @Test
    fun `a rest that ends on time is left to the bell`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()
        clock.advance(90)

        viewModel.endRest(byClock = true)

        assertTrue(viewModel.state.value is SessionUiState.Resting)
    }

    @Test
    fun `a rest that ended while the app was away stays quiet`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()
        clock.advance(600)

        viewModel.endRest(byClock = true)

        assertTrue(viewModel.state.value is SessionUiState.Load)
        assertTrue(feedback.played.none { it.sound == GymSound.RestOver })
    }

    @Test
    fun `a drop set follows at once with less on the bar, even after the last set`() = runTest {
        workouts.active.value = workout(lift(BENCH, plannedSets = 1), lift(BENCH.copy(id = "other")))
        val viewModel = viewModel()
        viewModel.addPlate(Weight.kg(20.0))
        viewModel.doSet()

        viewModel.dropSet()

        val load = viewModel.loading()
        assertEquals(SetType.Drop, load.type)
        assertEquals("lift-bench", load.lift.id)
        assertTrue(load.weight < Weight.kg(60.0))
        assertEquals(2, load.lift.plannedSets)
        assertNull(setNotice.rest)
    }

    @Test
    fun `the notification follows the rest`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()
        assertEquals(viewModel.resting().endsAt, setNotice.rest?.first)
        assertEquals(BENCH.name, setNotice.rest?.second?.exercise)
        assertEquals(1, setNotice.rest?.second?.setsDone)

        viewModel.adjustRest(30)
        assertEquals(viewModel.resting().endsAt, setNotice.rest?.first)

        viewModel.endRest(byClock = false)
        assertNull(setNotice.rest)
    }

    @Test
    fun `the notification shows the set to do once the weight has settled`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.addPlate(Weight.kg(20.0))
        viewModel.addPlate(Weight.kg(10.0))
        assertNull(setNotice.set)

        advanceUntilIdle()

        assertEquals(Weight.kg(80.0), setNotice.set?.weight)
        assertEquals(0, setNotice.set?.setsDone)
    }

    @Test
    fun `turning the notification off takes it away`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        viewModel()
        advanceUntilIdle()

        settings.update { it.copy(restNotification = false) }

        assertNull(setNotice.set)
    }

    @Test
    fun `beating earlier history is celebrated and then rested`() = runTest {
        workouts.history.value = listOf(finished(20.0 to 1))
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        viewModel.doSet()

        val best = viewModel.state.value as SessionUiState.NewBest
        assertEquals(Weight.kg(20.0), best.previousMax)
        viewModel.dismissNewBest()
        assertEquals(Duration.ofSeconds(90), viewModel.resting().total)
    }

    @Test
    fun `an exercise without finished history is never celebrated`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()
        viewModel.endRest(byClock = false)
        viewModel.addPlate(Weight.kg(10.0))

        viewModel.doSet()

        assertTrue(viewModel.state.value is SessionUiState.Resting)
    }

    @Test
    fun `the last set asks for the reps left before the summary, then saving closes`() = runTest {
        val warmUp = set("warm", 20.0, 5, type = SetType.WarmUp)
        workouts.active.value = workout(lift(BENCH, plannedSets = 1, sets = listOf(warmUp)))
        clock.advance(600)
        val viewModel = viewModel()

        viewModel.doSet()
        viewModel.setRepsLeft(2)
        assertEquals(2, (viewModel.state.value as SessionUiState.LastSet).repsLeft)
        viewModel.reviewWorkout()

        val summary = viewModel.state.value as SessionUiState.Summary
        assertEquals(1, summary.setCount)
        assertFalse(summary.canContinue)
        assertEquals(listOf("lift-bench"), summary.lifts.map { it.id })
        viewModel.saveWorkout("good", WorkoutCondition.Deload)
        assertEquals(SessionUiState.Closed, viewModel.state.value)
        assertEquals("good", workouts.history.value.first().note)
        assertEquals(WorkoutCondition.Deload, workouts.history.value.first().condition)
        assertNull(liveSession.session.value)
    }

    @Test
    fun `a warm-up starts light, does not count, and gives way to a working set`() = runTest {
        workouts.history.value = listOf(finished(40.0 to 5))
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        viewModel.setType(SetType.WarmUp)
        assertEquals(Weight.kg(20.0), viewModel.loading().weight)
        viewModel.doSet()
        viewModel.endRest(byClock = false)

        val load = viewModel.loading()
        assertEquals(SetType.Working, load.type)
        assertEquals(0, load.lift.setsDone)
        assertEquals(Weight.kg(40.0), load.weight)
        assertEquals(SuggestionReason.InsideRange, load.reason)
    }

    @Test
    fun `a set keeps its type, its start and what was suggested`() = runTest {
        workouts.history.value = listOf(finished(40.0 to 5))
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.setType(SetType.Failure)
        viewModel.setReps(4)

        viewModel.startSet()
        val startedAt = clock.now
        clock.advance(30)
        viewModel.completeSet()

        val set = workouts.active.value!!.lifts.single().sets.single()
        assertEquals(SetType.Failure, set.type)
        assertEquals(startedAt, set.startedAt)
        assertEquals(4, set.reps)
        assertEquals(SuggestedSet(Weight.kg(40.0), 6), set.suggested)
    }

    @Test
    fun `a corrected and a removed set can be taken back`() = runTest {
        val sets = listOf(set("a", 40.0, 5), set("b", 40.0, 4))
        workouts.active.value = workout(lift(BENCH, sets = sets))
        clock.advance(600)
        val viewModel = viewModel()
        fun logged() = viewModel.loading().lift.sets

        viewModel.correctSet("lift-bench", sets[0].copy(reps = 6))
        assertEquals(6, logged().first().reps)
        viewModel.undoSetChange()
        assertEquals(sets, logged())
        assertNull(viewModel.loading().undo)

        viewModel.removeSet("lift-bench", sets[1])
        assertEquals(listOf(sets[0]), logged())
        assertEquals(ChangedSet("lift-bench", sets[1], isRemoved = true), viewModel.loading().undo)
        viewModel.undoSetChange()
        assertEquals(sets, logged())
    }

    @Test
    fun `one more set reopens a lift that was done`() = runTest {
        workouts.active.value = workout(lift(BENCH, plannedSets = 1, sets = listOf(set("a", 40.0, 5))))
        val viewModel = viewModel()
        assertTrue(viewModel.state.value is SessionUiState.Summary)

        viewModel.addSet("lift-bench")

        assertEquals(2, viewModel.loading().lift.plannedSets)
        assertEquals(Weight.kg(40.0), viewModel.loading().weight)
    }

    @Test
    fun `one more set during a rest does not cut the rest short`() = runTest {
        workouts.active.value = workout(lift(BENCH, plannedSets = 1), lift(CURL))
        val viewModel = viewModel()
        viewModel.doSet()
        val endsAt = viewModel.resting().endsAt

        viewModel.addSet("lift-bench")

        assertEquals(endsAt, viewModel.resting().endsAt)
        assertNull(viewModel.resting().next.exerciseName)
    }

    @Test
    fun `an unplanned workout starts empty and takes lifts`() = runTest {
        workouts.startUnplanned("Workout")
        val viewModel = viewModel()
        assertEquals("Workout", (viewModel.state.value as SessionUiState.Empty).workoutName)

        viewModel.addLift(CURL)

        assertEquals(CURL, viewModel.loading().exercise)
    }

    @Test
    fun `next exercise skips ahead and ends at the summary`() = runTest {
        workouts.active.value = workout(lift(BENCH), lift(CURL))
        val viewModel = viewModel()
        assertEquals("curl", viewModel.loading().nextExercise)

        viewModel.nextExercise()
        assertEquals(CURL, viewModel.loading().exercise)

        viewModel.nextExercise()
        assertTrue((viewModel.state.value as SessionUiState.Summary).canContinue)

        viewModel.continueWorkout()
        assertEquals(CURL, viewModel.loading().exercise)
    }

    @Test
    fun `swapping is offered only before the first set`() = runTest {
        workouts.active.value = workout(lift(BENCH), lift(CURL))
        val viewModel = viewModel()

        assertEquals(listOf(FLY, DIP), viewModel.loading().swapOptions)
        viewModel.swapExercise(FLY)
        assertEquals(FLY, viewModel.loading().exercise)

        viewModel.doSet()
        viewModel.endRest(byClock = false)

        assertTrue(viewModel.loading().swapOptions.isEmpty())
    }

    @Test
    fun `summary note and condition survive returning to the workout, adding a set, or adding a lift`() = runTest {
        workouts.active.value = workout(lift(BENCH, plannedSets = 2, sets = listOf(set("a", 60.0, 5))))
        val viewModel = viewModel()

        viewModel.reviewWorkout()
        viewModel.setSummaryNote("Left shoulder felt tight")
        viewModel.setSummaryCondition(WorkoutCondition.Deload)

        viewModel.continueWorkout()
        assertTrue(viewModel.state.value is SessionUiState.Load)
        viewModel.reviewWorkout()
        val afterContinue = viewModel.state.value as SessionUiState.Summary
        assertEquals("Left shoulder felt tight", afterContinue.note)
        assertEquals(WorkoutCondition.Deload, afterContinue.condition)

        viewModel.addLift(CURL)
        assertEquals(CURL, viewModel.loading().exercise)
        viewModel.reviewWorkout()
        val afterLift = viewModel.state.value as SessionUiState.Summary
        assertEquals("Left shoulder felt tight", afterLift.note)
        assertEquals(WorkoutCondition.Deload, afterLift.condition)

        viewModel.addSet("lift-bench")
        viewModel.reviewWorkout()
        val afterSet = viewModel.state.value as SessionUiState.Summary
        assertEquals("Left shoulder felt tight", afterSet.note)
        assertEquals(WorkoutCondition.Deload, afterSet.condition)

        viewModel.saveWorkout(afterSet.note.trim(), afterSet.condition)
        assertEquals("Left shoulder felt tight", workouts.history.value.first().note)
        assertEquals(WorkoutCondition.Deload, workouts.history.value.first().condition)
    }

    @Test
    fun `a summary note survives process death`() = runTest {
        workouts.active.value = workout(lift(BENCH, sets = listOf(set("a", 60.0, 5))))
        val before = viewModel()
        before.reviewWorkout()
        before.setSummaryNote("Slept badly")
        before.setSummaryCondition(WorkoutCondition.Illness)

        val after = viewModel(liveSession.afterProcessDeath()).state.value as SessionUiState.Summary

        assertEquals("Slept badly", after.note)
        assertEquals(WorkoutCondition.Illness, after.condition)
    }

    @Test
    fun `leaving summary via continue, addLift or addSet clears stale rest and enters load`() = runTest {
        workouts.active.value = workout(lift(BENCH, plannedSets = 4, sets = listOf(set("a", 60.0, 5))))
        val viewModel = viewModel()
        assertTrue(viewModel.state.value is SessionUiState.Resting)

        viewModel.reviewWorkout()
        assertTrue(viewModel.state.value is SessionUiState.Summary)

        viewModel.continueWorkout()
        assertEquals(BENCH, viewModel.loading().exercise)
        assertNull(liveSession.session.value?.rest)

        viewModel.doSet()
        assertTrue(viewModel.state.value is SessionUiState.Resting)
        viewModel.reviewWorkout()
        viewModel.addLift(CURL)
        assertEquals(CURL, viewModel.loading().exercise)
        assertNull(liveSession.session.value?.rest)

        viewModel.doSet()
        assertTrue(viewModel.state.value is SessionUiState.Resting)
        viewModel.reviewWorkout()
        viewModel.addSet("lift-bench")
        assertEquals(BENCH, viewModel.loading().exercise)
        assertNull(liveSession.session.value?.rest)
    }

    @Test
    fun `warm-up-only summary reports why save is disabled until a working set is logged`() = runTest {
        val warmUp = set("warm", 20.0, 8, type = SetType.WarmUp)
        workouts.active.value = workout(lift(BENCH, plannedSets = 2, sets = listOf(warmUp)))
        val viewModel = viewModel()

        viewModel.reviewWorkout()
        val warmOnly = viewModel.state.value as SessionUiState.Summary
        assertEquals(0, warmOnly.setCount)
        assertTrue(warmOnly.hasOnlyWarmUps)

        viewModel.continueWorkout()
        viewModel.doSet()
        viewModel.reviewWorkout()
        val withWorking = viewModel.state.value as SessionUiState.Summary
        assertEquals(1, withWorking.setCount)
        assertFalse(withWorking.hasOnlyWarmUps)
    }

    @Test
    fun `empty summary with no logged sets does not claim warm-ups only`() = runTest {
        workouts.active.value = workout(lift(BENCH, plannedSets = 2))
        val viewModel = viewModel()

        viewModel.reviewWorkout()
        val empty = viewModel.state.value as SessionUiState.Summary
        assertEquals(0, empty.setCount)
        assertTrue(empty.lifts.isEmpty())
        assertFalse(empty.hasOnlyWarmUps)
    }

    @Test
    fun `discarding closes the screen`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        viewModel.discardWorkout()

        assertEquals(SessionUiState.Closed, viewModel.state.value)
    }

    @Test
    fun `a failed set save surfaces an error without crashing and allows retry`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        viewModel.startSet()
        workouts.writeError = IOException("disk full")
        viewModel.completeSet()

        assertTrue(viewModel.state.value is SessionUiState.Lifting)
        assertTrue(viewModel.state.value.saveError)
        assertEquals(0, workouts.savedSets)

        viewModel.dismissSaveError()
        assertFalse(viewModel.state.value.saveError)

        workouts.writeError = null
        viewModel.completeSet()

        assertTrue(viewModel.state.value is SessionUiState.Resting)
        assertEquals(1, workouts.savedSets)
    }

    @Test
    fun `a failed live-session write surfaces a dismissible error`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        liveSession.writeError = IOException("disk full")
        viewModel.setReps(8)

        assertTrue(viewModel.state.value.saveError)

        viewModel.dismissSaveError()
        assertFalse(viewModel.state.value.saveError)
        assertEquals(8, viewModel.loading().reps)
    }

    @Test
    fun `undo is offered again when it could not be saved`() = runTest {
        val sets = listOf(set("a", 40.0, 5), set("b", 40.0, 4))
        workouts.active.value = workout(lift(BENCH, sets = sets))
        clock.advance(600)
        val viewModel = viewModel()
        viewModel.removeSet("lift-bench", sets[1])

        workouts.writeError = IOException("disk full")
        viewModel.undoSetChange()
        assertEquals(ChangedSet("lift-bench", sets[1], isRemoved = true), viewModel.loading().undo)

        workouts.writeError = null
        viewModel.undoSetChange()
        assertEquals(sets, viewModel.loading().lift.sets)
        assertNull(viewModel.loading().undo)
    }
}
