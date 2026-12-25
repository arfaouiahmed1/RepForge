package com.repforge.feature.session

import androidx.lifecycle.SavedStateHandle
import com.repforge.core.model.SetType
import com.repforge.core.model.Weight
import com.repforge.core.sound.GymSound
import com.repforge.core.training.SuggestionReason
import java.time.Duration
import kotlinx.coroutines.CompletableDeferred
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
    private val settings = FakeSettings()
    private val feedback = FakeFeedback()
    private val setNotice = FakeSetNotice()
    private val clock = TestClock()

    @Before
    fun setMainDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMainDispatcher() = Dispatchers.resetMain()

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        SessionViewModel(FakeExercises(), FakeGym(), workouts, settings, feedback, setNotice, savedState, clock)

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
    fun `rest survives recreation, with and without saved state`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val saved = SavedStateHandle()
        val viewModel = viewModel(saved)
        viewModel.doSet()
        val endsAt = viewModel.resting().endsAt

        clock.advance(30)

        assertEquals(endsAt, viewModel(saved).resting().endsAt)
        assertEquals(endsAt, viewModel(SavedStateHandle()).resting().endsAt)
        clock.advance(120)
        assertTrue(viewModel(SavedStateHandle()).state.value is SessionUiState.Load)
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
    fun `the end of rest sounds once, and silently when sounds are off`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()
        viewModel.toggleSound()

        viewModel.endRest(byClock = true)
        viewModel.endRest(byClock = true)

        val restOver = feedback.played.filter { it.sound == GymSound.RestOver }
        assertEquals(1, restOver.size)
        assertFalse(restOver.single().audible)
        assertTrue(restOver.single().vibrate)
    }

    @Test
    fun `a rest that ended while the app was away stays quiet`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()
        viewModel.doSet()
        clock.advance(600)

        viewModel.endRest(byClock = true)

        assertTrue(feedback.played.none { it.sound == GymSound.RestOver })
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
    fun `the last set of the workout leads to the summary, then saving closes`() = runTest {
        val warmUp = set("warm", 20.0, 5, type = SetType.WarmUp)
        workouts.active.value = workout(lift(BENCH, plannedSets = 2, sets = listOf(warmUp)))
        clock.advance(600)
        val viewModel = viewModel()

        viewModel.doSet()

        val summary = viewModel.state.value as SessionUiState.Summary
        assertEquals(1, summary.setCount)
        assertFalse(summary.canContinue)
        assertEquals(listOf("lift-bench"), summary.lifts.map { it.id })
        viewModel.saveWorkout("good")
        assertEquals(SessionUiState.Closed, viewModel.state.value)
        assertEquals("good", workouts.history.value.first().note)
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
    fun `discarding closes the screen`() = runTest {
        workouts.active.value = workout(lift(BENCH))
        val viewModel = viewModel()

        viewModel.discardWorkout()

        assertEquals(SessionUiState.Closed, viewModel.state.value)
    }
}
