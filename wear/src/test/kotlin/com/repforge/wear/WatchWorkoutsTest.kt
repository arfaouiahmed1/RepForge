package com.repforge.wear

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.repforge.core.model.Weight
import com.repforge.core.watchlink.WatchLogFile
import java.io.File
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class WatchWorkoutsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = FakeClock()
    private val phone = FakePhone()
    private val signal = FakeSignal()

    private fun TestScope.workouts() = WatchWorkouts(
        file = WatchLogFile(File(folder.root, "log.json")),
        phone = phone,
        signal = signal,
        clock = clock,
        io = StandardTestDispatcher(testScheduler),
    ).also {
        it.start(backgroundScope)
        runCurrent()
    }

    private suspend fun WatchWorkouts.logNext() {
        val log = current()
        val next = checkNotNull(nextSet(checkNotNull(log.running), checkNotNull(log.plan), null, null))
        logSet(next.lift.id, next.weight, next.reps)
    }

    @Test
    fun aWorkoutRunsAndReachesThePhone() = runTest {
        val workouts = workouts()

        workouts.begin(Push)
        repeat(3) { workouts.logNext() }
        assertNull("Nothing left to rest for", workouts.current().restEndsAt)
        workouts.finish()

        val sent = phone.received.single()
        assertEquals(listOf(2, 1), sent.lifts.map { it.sets.size })
        assertEquals(Weight.kg(82.5), sent.lifts.first().sets.first().weight)
        assertNotNull(sent.endedAt)
        assertNull(workouts.current().running)
        assertEquals(emptyList<Any>(), workouts.current().unsent)
    }

    @Test
    fun aWorkoutWaitsWhileThePhoneIsAway() = runTest {
        val workouts = workouts()
        phone.isInReach = false
        workouts.begin(Push)
        workouts.logNext()
        workouts.finish()
        assertEquals(1, workouts.current().unsent.size)

        phone.isInReach = true
        workouts.sendWaiting()

        assertEquals(1, phone.received.size)
        assertEquals(0, workouts.current().unsent.size)
    }

    @Test
    fun aRunningWorkoutSurvivesARestart() = runTest {
        val first = workouts()
        first.begin(Push)
        first.logNext()
        phone.plan.value = null

        assertEquals(first.current(), workouts().current())
    }

    @Test
    fun aRestEndsWithOneSignal() = runTest {
        val workouts = workouts()
        workouts.begin(Push)
        workouts.logNext()
        runCurrent()

        clock.now += Duration.ofSeconds(120)
        advanceTimeBy(120_001)
        runCurrent()

        assertEquals(listOf("start Bench press", "over"), signal.events)
        assertNull(workouts.current().restEndsAt)
    }

    @Test
    fun anEmptyWorkoutIsNotSaved() = runTest {
        val workouts = workouts()
        workouts.begin(Push)
        workouts.finish()

        assertNull(workouts.current().lastFinished)
        assertEquals(0, phone.received.size)
    }

    @Test
    fun theNextDayMovesOnAfterTraining() = runTest {
        val workouts = workouts()
        val today = LocalDate.of(2026, 1, 9)
        assertEquals("push", workouts.current().nextDay(today, clock.zone)?.id)

        workouts.begin(Push)
        workouts.logNext()
        workouts.finish()

        assertEquals("pull", workouts.current().nextDay(today, clock.zone)?.id)
    }
}
